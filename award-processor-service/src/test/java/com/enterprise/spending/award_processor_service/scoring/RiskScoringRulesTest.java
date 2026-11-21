package com.enterprise.spending.award_processor_service.scoring;

import org.junit.jupiter.api.Test;

import java.math.BigDecimal;

import static org.junit.jupiter.api.Assertions.*;

// Unit tests for the business rules. No Spring, no database: they run in milliseconds.
class RiskScoringRulesTest {

    @Test
    void topAgencyPct_isShareOfTotal() {
        assertEquals(45.6, RiskScoringRules.topAgencyPct(new BigDecimal("456"), new BigDecimal("1000")));
    }

    @Test
    void topAgencyPct_isZeroWhenVendorHasNoDollars() {
        assertEquals(0.0, RiskScoringRules.topAgencyPct(BigDecimal.ZERO, BigDecimal.ZERO));
    }

    @Test
    void concentrationRisk_followsThresholds() {
        assertEquals(0, RiskScoringRules.concentrationRisk(30.0, false));
        assertEquals(50, RiskScoringRules.concentrationRisk(60.0, false));
        assertEquals(100, RiskScoringRules.concentrationRisk(100.0, false));
    }

    @Test
    void concentrationRisk_isZeroForDedicatedOperators() {
        // a national lab at 100% concentration is not risky: one customer by design
        assertEquals(0, RiskScoringRules.concentrationRisk(100.0, true));
    }

    @Test
    void growthRatio_isNullWithoutHistory() {
        assertNull(RiskScoringRules.growthRatio(new BigDecimal("500"), BigDecimal.ZERO));
    }

    @Test
    void growthRisk_followsThresholds() {
        assertEquals(0, RiskScoringRules.growthRisk(1.0, new BigDecimal("1")));
        assertEquals(100, RiskScoringRules.growthRisk(6.0, new BigDecimal("1")));
    }

    @Test
    void growthRisk_newVendorGetsMiddleScore() {
        assertEquals(50, RiskScoringRules.growthRisk(null, new BigDecimal("500")));
        assertEquals(0, RiskScoringRules.growthRisk(null, BigDecimal.ZERO));
    }

    @Test
    void overallScore_andTier() {
        assertEquals(60, RiskScoringRules.overallScore(100, 0));
        assertEquals("HIGH", RiskScoringRules.tier(70));
        assertEquals("MEDIUM", RiskScoringRules.tier(40));
        assertEquals("LOW", RiskScoringRules.tier(39));
    }

    @Test
    void singleProgramVendor_isMediumRiskEvenWithNormalGrowth() {
        // like Adams and Associates: 100% from one agency, not a dedicated operator
        int concentration = RiskScoringRules.concentrationRisk(100.0, false);
        int score = RiskScoringRules.overallScore(concentration, 0);
        assertEquals("MEDIUM", RiskScoringRules.tier(score));
    }
}