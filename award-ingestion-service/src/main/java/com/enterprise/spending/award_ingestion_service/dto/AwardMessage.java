package com.enterprise.spending.award_ingestion_service.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;

// SUMMARY: The clean message we put on Kafka.
// The USAspending API uses keys like "Award ID" and "Recipient UEI".
// Translate them here into snake_case keys that match the processor's AwardEntity.
// This is the "contract" between the two services.
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class AwardMessage {
    @JsonProperty("award_id")
    private String awardId;            // USAspending's unique ID for the award

    @JsonProperty("recipient_uei")
    private String recipientUei;       // the vendor's unique ID

    @JsonProperty("recipient_name")
    private String recipientName;

    @JsonProperty("awarding_agency")
    private String awardingAgency;     // needed for the customer concentration signal

    @JsonProperty("award_amount")
    private BigDecimal awardAmount;

    @JsonProperty("start_date")
    private String startDate;          // yyyy-MM-dd
    
    @JsonProperty("last_modified_date")
    private String lastModifiedDate;   // yyyy-MM-dd
}