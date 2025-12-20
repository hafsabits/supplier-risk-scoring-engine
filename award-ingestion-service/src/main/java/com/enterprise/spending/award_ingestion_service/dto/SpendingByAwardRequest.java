package com.enterprise.spending.award_ingestion_service.dto;

import java.util.List;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.AllArgsConstructor;

// SUMMARY: This is the main package we send to the USAspending API.
// It tells the API what kind of data we want (fields), how to narrow the search (filters), 
// and which page of results to send back (page and limit).
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class SpendingByAwardRequest {
    // the api will give back all the columns declared in fields parameter unfiltered (since existance)
    // and using filters we retrieve only relevant info
    private List<String> fields; // specific columns we want from USASpending db
    private AdvancedFilterObject filters; // criteria to filter the awards
    // do these two varaiable represent the number of records to filter through given a page number??
    private Integer limit; // number of records per page
    private Integer page; // current page we're requesting
    private Boolean subawards;           // Default: false
    private String order;                // Default: desc
    private String sort;                 // Default: first field in 'fields' list
    private String spending_level;       // Default: awards
}