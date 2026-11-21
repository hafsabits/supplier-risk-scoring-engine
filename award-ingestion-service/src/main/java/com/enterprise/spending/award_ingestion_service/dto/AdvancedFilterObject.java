package com.enterprise.spending.award_ingestion_service.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.Builder;
import lombok.Data;

import java.util.List;

// SUMMARY: The rules for filtering awards.
// We always send award types and a date range. recipient_search_text narrows it to one vendor.
@Data
@Builder
public class AdvancedFilterObject {
    @JsonProperty("award_type_codes")
    private List<String> awardTypeCodes;

    @JsonProperty("time_period")
    private List<TimePeriodObject> timePeriod;

    @JsonProperty("date_type")
    private String dateType;

    // The API searches recipient name, UEI and DUNS for this text. We pass a UEI.
    @JsonProperty("recipient_search_text")
    private List<String> recipientSearchText;
}