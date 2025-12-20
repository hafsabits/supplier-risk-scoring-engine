package com.enterprise.spending.award_ingestion_service.dto;

import java.util.List;
import java.util.Map;
import lombok.Data;

// SUMMARY: This DTO contains the key metadata to control our looping.
// We look at 'hasNext' to determine if we need to send another request.
@Data
public class PageMetadataObject {
    private Integer page; // The page number we just received.
    private Boolean hasNext; // TRUE if there is another page of awards; FALSE if we have reached the end.
}