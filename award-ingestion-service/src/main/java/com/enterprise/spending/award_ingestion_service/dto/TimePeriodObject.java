package com.enterprise.spending.award_ingestion_service.dto;

import java.util.List;
import lombok.Builder;
import com.fasterxml.jackson.annotation.JsonProperty;

// SUMMARY: This DTO defines the date range for the awards we are interested in.
// We will set a range (e.g., the last 30 days) to keep our data fresh.
@Builder
public class TimePeriodObject {
    @JsonProperty("start_date")
    private String startDate;
    
    @JsonProperty("end_date")
    private String endDate;
}