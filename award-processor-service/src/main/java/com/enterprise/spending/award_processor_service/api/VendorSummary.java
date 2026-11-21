package com.enterprise.spending.award_processor_service.api;

import com.enterprise.spending.award_processor_service.scoring.VendorScoreEntity;

import java.math.BigDecimal;
import java.time.LocalDateTime;

// SUMMARY: One row in the vendor list (GET /api/vendors).
// This is a DTO: the shape the API promises to clients. Keeping it separate from the
// database entity means we can change the table without breaking the UI, and vice versa.
public record VendorSummary(
        String recipientUei,
        String vendorName,
        int riskScore,
        String riskTier,
        String topAgency,
        double topAgencyPct,
        int agencyCount,
        BigDecimal totalDollars,
        boolean dedicatedOperator,
        LocalDateTime scoredAt
) {
    public static VendorSummary from(VendorScoreEntity e) {
        return new VendorSummary(
                e.getRecipientUei(),
                e.getVendorName(),
                e.getRiskScore(),
                e.getRiskTier(),
                e.getTopAgency(),
                e.getTopAgencyPct(),
                e.getAgencyCount(),
                e.getTotalDollars(),
                e.isDedicatedOperator(),
                e.getScoredAt());
    }
}