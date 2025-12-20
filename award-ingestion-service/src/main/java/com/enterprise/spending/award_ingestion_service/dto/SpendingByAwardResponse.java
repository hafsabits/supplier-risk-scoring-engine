package com.enterprise.spending.award_ingestion_service.dto;

import java.util.List;
import java.util.Map;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.AllArgsConstructor;
import com.fasterxml.jackson.annotation.JsonProperty;

// SUMMARY: This is the package we receive from the USAspending API.
// It contains the list of actual award results and the crucial information 
// needed to know if there is another page of data to fetch.
@Data
@NoArgsConstructor
@AllArgsConstructor
public class SpendingByAwardResponse {
    private List<Map<String, Object>> results; // The actual list of awards returned on this page. We use a Map to keep it flexible.
    @JsonProperty("page_metadata")
    private PageMetadataObject pageMetadata; // Information about the current page, like the page number and if a next page exists.
}