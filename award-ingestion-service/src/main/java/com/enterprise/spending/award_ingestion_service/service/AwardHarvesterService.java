package com.enterprise.spending.award_ingestion_service.service;

import com.enterprise.spending.award_ingestion_service.dto.*;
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

// this class holds logic for polling and producing data from USAspending
@Service
public class AwardHarvesterService {

    // Safety cap: 30 days of contract changes can be 100,000+ awards.
    // 20 pages x 100 awards = 2,000 awards per cycle, enough for a demo.
    private static final int MAX_PAGES = 20;
    private static final int PAGE_SIZE = 100; // the API's maximum

    @Value("${app.kafka-topic}")
    private String kafkaTopic;

    private final KafkaTemplate<String, String> kafkaTemplate;
    private final WebClient webClient;
    private final ObjectMapper objectMapper = new ObjectMapper(); // turns Java objects into real JSON

    public AwardHarvesterService(KafkaTemplate<String, String> kafkaTemplate, WebClient webClient) {
        this.kafkaTemplate = kafkaTemplate;
        this.webClient = webClient;
    }

    // SUMMARY: Runs on a schedule. Fetches pages of awards until there are no more
    // (or we hit MAX_PAGES) and sends each award to Kafka.
    @Scheduled(fixedDelayString = "${app.polling-delay-ms}")
    public void startAwardHarvesting() {
        System.out.println("Starting data harvesting cycle...");
        int currentPage = 1;
        boolean hasMorePages;
        do {
            SpendingByAwardResponse response = fetchPageOfAwards(buildRequestBody(currentPage));
            if (response == null || response.getPageMetadata() == null) {
                System.out.println("   -> Empty response from API, stopping this cycle.");
                break;
            }
            processAndProduceAwards(response);
            hasMorePages = Boolean.TRUE.equals(response.getPageMetadata().getHasNext());
            currentPage++;
        } while (hasMorePages && currentPage <= MAX_PAGES);
        System.out.println("Data harvesting cycle complete.");
    }

    // SUMMARY: Builds the JSON body the USAspending API expects.
    public SpendingByAwardRequest buildRequestBody(int page) {
        String startDate = LocalDate.now().minusDays(30).format(DateTimeFormatter.ISO_DATE);
        String endDate = LocalDate.now().format(DateTimeFormatter.ISO_DATE);

        TimePeriodObject timePeriod = TimePeriodObject.builder()
                .startDate(startDate)
                .endDate(endDate)
                .build();

        AdvancedFilterObject filters = AdvancedFilterObject.builder()
                .award_type_codes(List.of("A", "B", "C", "D")) // contract types
                .timePeriod(List.of(timePeriod))
                .dateType("last_modified_date")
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

    // SUMMARY: Translates each raw award into an AwardMessage and sends it to Kafka.
    private void processAndProduceAwards(SpendingByAwardResponse response) {
        if (response.getResults() == null) {
            return;
        }
        System.out.printf("   -> Processing %d awards from page %d...%n",
                response.getResults().size(), response.getPageMetadata().getPage());

        for (Map<String, Object> raw : response.getResults()) {
            AwardMessage message = toAwardMessage(raw);
            if (message.getAwardId() == null) {
                continue; // can't store an award without an ID
            }
            sendAwardToKafka(message);
        }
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