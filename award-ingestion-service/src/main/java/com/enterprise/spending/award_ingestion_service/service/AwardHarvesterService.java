package com.enterprise.spending.award_ingestion_service.service;

import com.enterprise.spending.award_ingestion_service.dto.*; // imports files SpendingByAwardRequest & SpendingByAwardResponse
import com.fasterxml.jackson.annotation.JsonProperty;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.http.MediaType;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.web.reactive.function.client.WebClient;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.Arrays;
import java.util.Map;
import java.util.List;

// this class holds logic for polling and producing data from USAspending

@Service
public class AwardHarvesterService {
    // injecting configurations defined in application.yml
    @Value("${app.usaspending-api-url}")
    private String apiUrl;

    @Value("${app.kafka-topic}")
    private String kafkaTopic;

    // injecting kafka and http objects
    private final KafkaTemplate<String, String> kafkaTemplate;
    private final WebClient webClient;
    
    // constructor injecting dependencies
    public AwardHarvesterService(KafkaTemplate<String, String> kafkaTemplate, WebClient webClient) {
        this.kafkaTemplate = kafkaTemplate;
        this.webClient = webClient;
    }
    
    // SUMMARY: This is the engine's main job. It runs on a schedule defined in application.yml
    // to check the USAspending API for new or updated contracts and grants.
    // It is designed to handle all pages of data one after the other until there are no more records.
    @Scheduled(fixedDelayString = "${app.polling-delay-ms}")
    public void startAwardHarvesting() {
        System.out.println("Starting data harvesting cycle...");
        int currentPage = 1;
        boolean hasMorePages;
        do {
            SpendingByAwardRequest requestBody = buildRequestBody(currentPage);
            SpendingByAwardResponse response = fetchPageOfAwards(requestBody);
            processAndProduceAwards(response);
            hasMorePages = response.getPageMetadata().getHasNext();
            currentPage++;
        } while (hasMorePages);
        System.out.println("Data harvesting cycle complete. All available pages processed.");
    }

    // SUMMARY: This function builds the specific JSON structure required by the USAspending API.
    // It sets the date range, the award types we care about (Contracts and IDVs), and the page number.
    public SpendingByAwardRequest buildRequestBody(int page) {
        // fetch the last 30 days of data
        String startDate = LocalDate.now().minusDays(30).format(DateTimeFormatter.ISO_DATE); 
        String endDate = LocalDate.now().format(DateTimeFormatter.ISO_DATE);
        TimePeriodObject timePeriod = TimePeriodObject.builder()
            .startDate(startDate)
            .endDate(endDate)
            .build();
        AdvancedFilterObject filters = AdvancedFilterObject.builder()
            .award_type_codes(Arrays.asList("A", "B", "C", "D"))
            .timePeriod(Arrays.asList(timePeriod))
            .dateType("last_modified_date")
            .build();
        List<String> fieldList = Arrays.asList("Award ID", "Recipient UEI", "Award Amount", "Last Modified Date");
        return SpendingByAwardRequest.builder()
            .filters(filters)
            .fields(fieldList)
            .limit(30)
            .page(page)
            .subawards(false)                 
            .order("desc")                    
            .sort(fieldList.get(0))           
            .spending_level("awards")     
            .build();
    }

    // SUMMARY: This function sends the prepared search package (requestBody) to the USAspending API.
    // It uses our injected WebClient to handle the POST request and automatically maps the 
    // received JSON data into our Java response DTOs.
    public SpendingByAwardResponse fetchPageOfAwards(SpendingByAwardRequest requestBody) {
        // use .block() here to make the scheduled task sequential.
        return webClient.post()
                .uri("/api/v2/search/spending_by_award/")
                .contentType(MediaType.APPLICATION_JSON) // Tells the API we are sending JSON data
                .bodyValue(requestBody) // Inserts our DTO object as the JSON request body
                .retrieve() // Execute the request
                .bodyToMono(SpendingByAwardResponse.class) // Expect the response to map to our DTO
                .block(); // Wait until the result is available before proceeding
    }

    // SUMMARY: Once we have a page of awards, this function loops through each award record 
    // and sends it to our Kafka stream for the next service (the Consumer) to process.
    private void processAndProduceAwards(SpendingByAwardResponse response) {
        if (response.getResults() != null) {
            System.out.printf("   -> Processing %d awards from page %d...%n", 
                    response.getResults().size(), response.getPageMetadata().getPage());

            for (Map<String, Object> award : response.getResults()) {
                // Award ID as the Kafka key for ordering/partitioning
                String awardId = (String) award.get("Award ID"); 
                
                // We send the entire JSON object as the value
                sendAwardToKafka(awardId, award.toString()); 
            }
        }
    }

    // SUMMARY: This function is the actual interface to Kafka. 
    // It takes the award data and reliably sends it to the designated topic.
    public void sendAwardToKafka(String awardId, String awardJSON) {
        kafkaTemplate.send(kafkaTopic, awardId, awardJSON);
    }

}