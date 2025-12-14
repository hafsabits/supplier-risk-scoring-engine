package com.enterprise.spring.award_ingestion_service.dto;

import java.util.List;
import java.util.Map;

// SUMMARY: This is the package we receive from the USAspending API.
// It contains the list of actual award results and the crucial information 
// needed to know if there is another page of data to fetch.
public class SpendingByAwardResponse {
    private List<Map<String, Object>> results; // The actual list of awards returned on this page. We use a Map to keep it flexible.
    private PageMetadataObject page_metadata; // Information about the current page, like the page number and if a next page exists.
}

// SUMMARY: This DTO contains the key metadata to control our looping.
// We look at 'hasNext' to determine if we need to send another request.
public class PageMetadataObject {
    private Integer page; // The page number we just received.
    private Boolean hasNext; // TRUE if there is another page of awards; FALSE if we have reached the end.
}