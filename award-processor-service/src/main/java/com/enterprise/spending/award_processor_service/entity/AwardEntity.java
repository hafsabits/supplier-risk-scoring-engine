package com.enterprise.spending.award_processor_service.entity;

import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import com.fasterxml.jackson.annotation.JsonProperty;

import java.math.BigDecimal;
import java.time.LocalDate;

@Entity
@Table(name = "awards")
@Data
@NoArgsConstructor
@AllArgsConstructor
public class AwardEntity {

    // Primary Key (Maps JSON 'award_id' to Java 'awardId')
    @Id
    @JsonProperty("award_id")
    private String awardId; 
    
    @JsonProperty("recipient_uei")
    private String recipientUei;
    
    @JsonProperty("award_amount")
    private BigDecimal awardAmount;
    
    @JsonProperty("last_modified_date")
    private LocalDate lastModifiedDate;
    
    @JsonProperty("processed")
    private boolean processed = false; 
}