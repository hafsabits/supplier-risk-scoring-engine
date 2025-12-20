package com.enterprise.spending.award_ingestion_service.dto;

import java.util.List;
import lombok.Builder;
import lombok.Data;
import com.fasterxml.jackson.annotation.JsonProperty;

// SUMMARY: This DTO contains the detailed rules for filtering the awards.
// We must always include the award types (Contracts, Grants, etc.) and the date range (time_period).
@Data
@Builder
public class AdvancedFilterObject {
    private List<String> award_type_codes;

    @JsonProperty("time_period")
    private List<TimePeriodObject> timePeriod;
    
    @JsonProperty("date_type") 
    private String dateType;
}