package com.enterprise.spending.award_processor_service.scoring;

import java.math.BigDecimal;

// SUMMARY: The raw numbers for one vendor, straight from SQL, before any scoring.
// A record is an immutable data holder: Java generates the constructor, getters, equals and toString.
public record VendorMetrics(
        String recipientUei,
        String vendorName,
        boolean dedicatedOperator,     // FFRDC / M&O operator: single customer by design
        String topAgency,              // the agency that pays this vendor the most
        BigDecimal topAgencyDollars,
        BigDecimal totalDollars,
        int agencyCount,
        BigDecimal recentDollars,      // awards that started in the last 12 months
        BigDecimal baselineDollars     // average yearly dollars over the 4 years before that
) {
}