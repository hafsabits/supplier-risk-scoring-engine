package com.enterprise.spending.award_ingestion_service.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

// SUMMARY: This DTO defines the date range for the awards we are interested in.
// @Data adds getters. Without getters, Jackson can't see the private fields,
// so the API would receive an empty time_period.
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class TimePeriodObject {
    @JsonProperty("start_date")
    private String startDate;

    @JsonProperty("end_date")
    private String endDate;
}