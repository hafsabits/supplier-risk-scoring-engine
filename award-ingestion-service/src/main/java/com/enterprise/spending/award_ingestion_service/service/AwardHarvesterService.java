package com.enterprise.spending.award_ingestion_service.service;

import com.enterprise.spending.award_ingestion_service.dto.*; // imports files SpendingByAwardRequest & SpendingByAwardResponse
import org.springframework.http.MediaType;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.sterotype.Service;
import org.springframework.web.reactive.function.client.WebClient;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.Arrays;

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
    // Spring @Scheduled (fixedDelayString): Understand why we used fixedDelayString instead of a static number,
    // and how Spring interprets the property.
    
    // SUMMARY: This is the engine's main job. It runs on a schedule defined in application.yml
    // to check the USAspending API for new or updated contracts and grants.
    // It is designed to handle all pages of data one after the other until there are no more records.
    @Scheduled(FixedDelayString = "${app.polling-delay-ms}") // FixedDelayString will read value from application.yml
    public void startAwardHarvesting() {
        System.out.println("Starting data harvesting cycle...");
        int currentPage = 1;
        boolean hasMorePages;
        do {
            SpendingByAwardRequest requestBody = buildRequestBody(currentPage);
            SpendingByAwardResponse response = fetchPageOfAwards(requestBody);
        } while (hasMorePages);
         
    }

    // SUMMARY: This function builds the specific JSON structure required by the USAspending API.
    // It sets the date range, the award types we care about (Contracts and IDVs), and the page number.
    public SpendingByAwardRequest buildRequestBody(int page) {
        // fetch the last 30 days of data
        String startDate = LocalDate.now().format(DateTimeFormatter.ISO_DATE);
        String endDate = LocalDate.now().minusDays(30).format(DateTimeFormatter.ISO_DATE);
        TimePeriodObject timePeriod = TimePeriodObject.builder()
            .start_date(startDate)
            .end_date(endDate)
            .build();
        AdvancedFilterObject filters = AdvancedFilterObject.build()
            .award_type_codes(Arrays.asList("A", "B", "C", "D", "IDV_A", "IDV_B", "IDV_C", "IDV_D", "IDV_E"))
            .time_period(Arrays.asList(timePeriod))
            .build();
        return SpendingByAwardRequest.builder()
            .filters(filters)
            .fields(Arrays.asList("Award ID", "Recipient UEI", "Award Amount", "Last Modified Date"))
            .limit(100)
            .page(page)
            .build();
    }

    // SUMMARY: This function sends the prepared search package (requestBody) to the USAspending API.
    // It uses our injected WebClient to handle the POST request and automatically maps the 
    // received JSON data into our Java response DTOs.
    public SpendingByAwardResponse fetchPageOfAwards(SpendingByAwardRequest requestBody) {
        // The WebClient is a non-blocking client, but we use .block() here to make the scheduled task sequential.
        return WebClient.post()
                .uri(apiUrl)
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
                // We use the Award ID as the Kafka key for ordering/partitioning
                String awardId = (String) award.get("Award ID"); 
                
                // We send the entire JSON object (converted to a string) as the value
                sendAwardToKafka(awardId, award.toString()); 
            }
        }
    }

    // SUMMARY: This function is the actual interface to Kafka. 
    // It takes the award data and reliably sends it to the designated topic.
    public void sendAwardToKafka(String awardId, String awardJSON) {
        // send raw json to kafka topic
        kafkaTemplate.send(kafkaTopic, awardId, awardJSON);
    }

}