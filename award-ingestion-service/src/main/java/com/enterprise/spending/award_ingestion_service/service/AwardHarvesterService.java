package com.enterprise.spending.award_ingestion_service.service;

import com.enterprise.spending.award_ingestion_service.dto.*;
import com.enterprise.spending.award_ingestion_service.repository.WatchlistRepository;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.web.reactive.function.client.WebClient;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Map;

// SUMMARY: Vendor-centric harvester.
// For every vendor on the watchlist, fetch all of its contract awards from the last N years
// and send each one to Kafka. The processor saves them; the scoring service scores them.
@Service
public class AwardHarvesterService {

    private static final int PAGE_SIZE = 100; // the API's maximum

    @Value("${app.kafka-topic}")
    private String kafkaTopic;

    @Value("${app.lookback-years}")
    private int lookbackYears;

    @Value("${app.max-pages-per-vendor}")
    private int maxPagesPerVendor;

    private final KafkaTemplate<String, String> kafkaTemplate;
    private final WebClient webClient;
    private final WatchlistRepository watchlistRepository;
    private final ObjectMapper objectMapper = new ObjectMapper(); // turns Java objects into real JSON

    public AwardHarvesterService(KafkaTemplate<String, String> kafkaTemplate,
                                 WebClient webClient,
                                 WatchlistRepository watchlistRepository) {
        this.kafkaTemplate = kafkaTemplate;
        this.webClient = webClient;
        this.watchlistRepository = watchlistRepository;
    }

    // SUMMARY: One harvest cycle = loop over the watchlist, harvest each vendor.
    @Scheduled(fixedDelayString = "${app.polling-delay-ms}")
    public void startAwardHarvesting() {
        List<String> ueis = watchlistRepository.findAllUeis();
        if (ueis.isEmpty()) {
            System.out.println("Watchlist is empty. Add vendors to the watchlist table, then restart the harvester.");
            return;
        }
        System.out.printf("Starting harvest cycle for %d vendors...%n", ueis.size());
        for (String uei : ueis) {
            try {
                harvestVendor(uei);
            } catch (Exception e) {
                // one bad vendor (API error, timeout) shouldn't stop the whole cycle
                System.out.println("   -> Failed to harvest " + uei + ": " + e.getMessage());
            }
        }
        System.out.println("Harvest cycle complete.");
    }

    // SUMMARY: Page through one vendor's awards, biggest first, up to maxPagesPerVendor.
    private void harvestVendor(String uei) {
        int currentPage = 1;
        int sent = 0;
        boolean hasMorePages;
        do {
            SpendingByAwardResponse response = fetchPageOfAwards(buildRequestBody(uei, currentPage));
            if (response == null || response.getPageMetadata() == null) {
                break;
            }
            sent += processAndProduceAwards(uei, response);
            hasMorePages = Boolean.TRUE.equals(response.getPageMetadata().getHasNext());
            currentPage++;
        } while (hasMorePages && currentPage <= maxPagesPerVendor);
        System.out.printf("   -> %s: sent %d awards%n", uei, sent);
    }

    // SUMMARY: Builds the API request for one vendor and one page.
    public SpendingByAwardRequest buildRequestBody(String uei, int page) {
        String startDate = LocalDate.now().minusYears(lookbackYears).format(DateTimeFormatter.ISO_DATE);
        String endDate = LocalDate.now().format(DateTimeFormatter.ISO_DATE);

        TimePeriodObject timePeriod = TimePeriodObject.builder()
                .startDate(startDate)
                .endDate(endDate)
                .build();

        AdvancedFilterObject filters = AdvancedFilterObject.builder()
                .awardTypeCodes(List.of("A", "B", "C", "D")) // contract types
                .timePeriod(List.of(timePeriod))
                .dateType("action_date")                     // any activity on the award in the window
                .recipientSearchText(List.of(uei))           // only this vendor
                .build();

        List<String> fieldList = List.of(
                "Award ID",
                "Recipient Name",
                "Recipient UEI",
                "Awarding Agency",
                "Award Amount",
                "Start Date",
                "Last Modified Date");

        return SpendingByAwardRequest.builder()
                .filters(filters)
                .fields(fieldList)
                .limit(PAGE_SIZE)
                .page(page)
                .subawards(false)
                .order("desc")
                .sort("Award Amount")
                .spending_level("awards")
                .build();
    }

    // SUMMARY: Sends the request to USAspending and maps the JSON reply into our response DTO.
    public SpendingByAwardResponse fetchPageOfAwards(SpendingByAwardRequest requestBody) {
        return webClient.post()
                .uri("/api/v2/search/spending_by_award/")
                .contentType(MediaType.APPLICATION_JSON)
                .bodyValue(requestBody)
                .retrieve()
                .bodyToMono(SpendingByAwardResponse.class)
                .block();
    }

    // SUMMARY: Translates each raw award and sends it to Kafka. Returns how many were sent.
    private int processAndProduceAwards(String watchedUei, SpendingByAwardResponse response) {
        if (response.getResults() == null) {
            return 0;
        }
        int sent = 0;
        for (Map<String, Object> raw : response.getResults()) {
            AwardMessage message = toAwardMessage(raw);
            // Text search can match more than we asked for. Keep only the exact vendor.
            if (message.getAwardId() == null || !watchedUei.equals(message.getRecipientUei())) {
                continue;
            }
            sendAwardToKafka(message);
            sent++;
        }
        return sent;
    }

    // SUMMARY: The translation step. API keys ("Award ID") -> our fields (awardId).
    private AwardMessage toAwardMessage(Map<String, Object> raw) {
        // "Award ID" (the PIID) can repeat across agencies.
        // "generated_internal_id" is always unique, so we use it as the primary key.
        String id = asString(raw.get("generated_internal_id"));
        if (id == null) {
            id = asString(raw.get("Award ID"));
        }
        return AwardMessage.builder()
                .awardId(id)
                .recipientUei(asString(raw.get("Recipient UEI")))
                .recipientName(asString(raw.get("Recipient Name")))
                .awardingAgency(asString(raw.get("Awarding Agency")))
                .awardAmount(asBigDecimal(raw.get("Award Amount")))
                .startDate(asDate(raw.get("Start Date")))
                .lastModifiedDate(asDate(raw.get("Last Modified Date")))
                .build();
    }

    // SUMMARY: Converts the message to real JSON and sends it to Kafka, keyed by award ID.
    public void sendAwardToKafka(AwardMessage message) {
        try {
            String json = objectMapper.writeValueAsString(message);
            kafkaTemplate.send(kafkaTopic, message.getAwardId(), json);
        } catch (JsonProcessingException e) {
            System.out.println("   -> Could not convert award " + message.getAwardId() + " to JSON: " + e.getMessage());
        }
    }

    // --- small helpers for messy API values ---

    private String asString(Object value) {
        return value == null ? null : value.toString();
    }

    private BigDecimal asBigDecimal(Object value) {
        return value == null ? null : new BigDecimal(value.toString());
    }

    // The API sometimes sends "2026-11-19" and sometimes "2026-11-19 14:03:22". Keep just the date.
    private String asDate(Object value) {
        String s = asString(value);
        return (s == null || s.length() < 10) ? null : s.substring(0, 10);
    }
}