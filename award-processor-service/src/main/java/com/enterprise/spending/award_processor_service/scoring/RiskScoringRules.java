package com.enterprise.spending.award_processor_service.scoring;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.List;

// SUMMARY: The business logic. Every rule that turns numbers into risk lives here.
// These are pure functions: no database, no Spring, same input -> same output.
// That makes them easy to unit test and easy to explain in an interview.
public final class RiskScoringRules {

    // --- thresholds (judgment calls for v1, tune them as you learn) ---
    static final double CONCENTRATION_LOW_PCT = 30.0;   // at or below: no concentration risk
    static final double CONCENTRATION_HIGH_PCT = 90.0;  // at or above: maximum concentration risk
    static final double GROWTH_LOW_RATIO = 1.5;         // up to 1.5x normal: no growth risk
    static final double GROWTH_HIGH_RATIO = 5.0;        // 5x normal or more: maximum growth risk
    static final int NO_HISTORY_GROWTH_RISK = 50;       // new vendor, nothing to compare against

    static final double CONCENTRATION_WEIGHT = 0.6;
    static final double GROWTH_WEIGHT = 0.4;

    private RiskScoringRules() {
        // utility class, no instances
    }

    // Share of the vendor's dollars that come from its biggest agency, 0-100.
    public static double topAgencyPct(BigDecimal topAgencyDollars, BigDecimal totalDollars) {
        if (totalDollars == null || totalDollars.signum() <= 0 || topAgencyDollars == null) {
            return 0.0;
        }
        return topAgencyDollars
                .multiply(BigDecimal.valueOf(100))
                .divide(totalDollars, 1, RoundingMode.HALF_UP)
                .doubleValue();
    }

    // Concentration risk, 0-100. Dedicated operators (FFRDC / M&O) are exempt.
    public static int concentrationRisk(double topAgencyPct, boolean dedicatedOperator) {
        if (dedicatedOperator) {
            return 0;
        }
        return scale(topAgencyPct, CONCENTRATION_LOW_PCT, CONCENTRATION_HIGH_PCT);
    }

    // Recent dollars divided by normal yearly dollars. null means "no history to compare".
    public static Double growthRatio(BigDecimal recentDollars, BigDecimal baselineDollars) {
        if (baselineDollars == null || baselineDollars.signum() <= 0) {
            return null;
        }
        BigDecimal recent = recentDollars == null ? BigDecimal.ZERO : recentDollars;
        return recent.divide(baselineDollars, 2, RoundingMode.HALF_UP).doubleValue();
    }

    // Growth risk, 0-100.
    public static int growthRisk(Double growthRatio, BigDecimal recentDollars) {
        if (growthRatio == null) {
            boolean hasRecentWork = recentDollars != null && recentDollars.signum() > 0;
            return hasRecentWork ? NO_HISTORY_GROWTH_RISK : 0;
        }
        return scale(growthRatio, GROWTH_LOW_RATIO, GROWTH_HIGH_RATIO);
    }

    // Weighted overall score, 0-100.
    public static int overallScore(int concentrationRisk, int growthRisk) {
        return (int) Math.round(CONCENTRATION_WEIGHT * concentrationRisk + GROWTH_WEIGHT * growthRisk);
    }

    public static String tier(int score) {
        if (score >= 70) {
            return "HIGH";
        }
        if (score >= 40) {
            return "MEDIUM";
        }
        return "LOW";
    }

    // Plain-English explanation of the score. A score nobody can explain doesn't get trusted.
    public static List<String> reasons(VendorMetrics m, double topAgencyPct, Double growthRatio) {
        List<String> reasons = new ArrayList<>();

        if (m.dedicatedOperator()) {
            reasons.add(String.format("%.1f%% of dollars come from %s, expected for an FFRDC / M&O operator",
                    topAgencyPct, m.topAgency()));
        } else if (topAgencyPct >= CONCENTRATION_HIGH_PCT) {
            reasons.add(String.format("%.1f%% of dollars come from one agency (%s)", topAgencyPct, m.topAgency()));
        } else if (topAgencyPct > CONCENTRATION_LOW_PCT) {
            reasons.add(String.format("%.1f%% of dollars come from %s, across %d agencies",
                    topAgencyPct, m.topAgency(), m.agencyCount()));
        } else {
            reasons.add(String.format("Diversified: biggest agency is only %.1f%% of dollars", topAgencyPct));
        }

        if (growthRatio == null) {
            boolean hasRecentWork = m.recentDollars() != null && m.recentDollars().signum() > 0;
            reasons.add(hasRecentWork
                    ? "New work but no history in the previous 4 years"
                    : "No new awards in the last 12 months");
        } else if (growthRatio >= GROWTH_LOW_RATIO) {
            reasons.add(String.format("New awards this year are %.1fx the normal yearly amount", growthRatio));
        } else {
            reasons.add(String.format("Growth is normal (%.1fx the usual yearly amount)", growthRatio));
        }
        return reasons;
    }

    // Maps value onto 0-100: at or below low -> 0, at or above high -> 100, straight line between.
    static int scale(double value, double low, double high) {
        if (value <= low) {
            return 0;
        }
        if (value >= high) {
            return 100;
        }
        return (int) Math.round((value - low) / (high - low) * 100);
    }
}