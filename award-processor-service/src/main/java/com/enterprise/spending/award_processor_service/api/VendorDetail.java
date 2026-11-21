package com.enterprise.spending.award_processor_service.api;

import com.enterprise.spending.award_processor_service.scoring.VendorScoreEntity;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Arrays;
import java.util.List;

// SUMMARY: Everything about one vendor (GET /api/vendors/{uei}):
// the score, the inputs behind it, the reasons, and the agency breakdown.
public record VendorDetail(
        String recipientUei,
        String vendorName,
        boolean dedicatedOperator,
        int riskScore,
        String riskTier,
        int concentrationRisk,
        int growthRisk,
        String topAgency,
        double topAgencyPct,
        int agencyCount,
        BigDecimal totalDollars,
        BigDecimal recentDollars,
        BigDecimal baselineDollars,
        Double growthRatio,
        List<String> reasons,
        List<AgencyShare> agencies,
        LocalDateTime scoredAt
) {
    public static VendorDetail from(VendorScoreEntity e, List<AgencyShare> agencies) {
        // reasons are stored as one string joined with " | "; split them back into a list
        List<String> reasons = e.getReasons() == null
                ? List.of()
                : Arrays.asList(e.getReasons().split(" \\| "));

        return new VendorDetail(
                e.getRecipientUei(),
                e.getVendorName(),
                e.isDedicatedOperator(),
                e.getRiskScore(),
                e.getRiskTier(),
                e.getConcentrationRisk(),
                e.getGrowthRisk(),
                e.getTopAgency(),
                e.getTopAgencyPct(),
                e.getAgencyCount(),
                e.getTotalDollars(),
                e.getRecentDollars(),
                e.getBaselineDollars(),
                e.getGrowthRatio(),
                reasons,
                agencies,
                e.getScoredAt());
    }
}