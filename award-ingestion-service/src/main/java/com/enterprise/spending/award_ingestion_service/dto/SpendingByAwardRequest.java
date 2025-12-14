package com.enterprise.spending.award_ingestion_service.dto;

import java.util.List;
import lombok.Builder;

// SUMMARY: This is the main package we send to the USAspending API.
// It tells the API what kind of data we want (fields), how to narrow the search (filters), 
// and which page of results to send back (page and limit).

@Builder
public class SpendingByAwardRequest {
    // the api will give back all the columns declared in fields parameter unfiltered (since existance)
    // and using filters we retrieve only relevant info
    private List<String> fields; // specific columns we want from USASpending db
    private AdvancedFilterObject filters; // criteria to filter the awards
    // do these two varaiable represent the number of records to filter through given a page number??
    private Integer limit; // number of records per page
    private Integer page; // current page we're requesting
}

// SUMMARY: This DTO contains the detailed rules for filtering the awards.
// We must always include the award types (Contracts, Grants, etc.) and the date range (time_period).
@Builder
public class AdvancedFilterObject {
    private List<String> award_type_codes;
    private List<TimePeriodObject> time_period;
}

// SUMMARY: This DTO defines the date range for the awards we are interested in.
// We will set a range (e.g., the last 30 days) to keep our data fresh.
@Builder
public class TimePeriodObject {
    private String start_date;
    private String end_date;
}