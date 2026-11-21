package com.enterprise.spending.award_processor_service.scoring;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

import java.math.BigDecimal;
import java.util.List;

// SUMMARY: Calculates the raw metrics for every watchlist vendor in ONE SQL query.
// We let Postgres do the grouping and summing because it's much faster than loading
// 12,000 awards into Java.
@Repository
public class VendorMetricsRepository {

    // Every join below is 1-to-1 per vendor, so there's no row multiplication (fan-out):
    //   ranked  -> filtered to rn = 1, so one row per vendor (its top agency)
    //   growth  -> grouped by recipient_uei, so one row per vendor
    private static final String METRICS_SQL = """
            WITH w AS (
                SELECT recipient_uei, vendor_name, dedicated_operator
                FROM watchlist
            ),
            by_agency AS (
                SELECT recipient_uei, awarding_agency, SUM(award_amount) AS agency_total
                FROM awards
                WHERE recipient_uei IN (SELECT recipient_uei FROM w)
                  AND award_amount IS NOT NULL
                GROUP BY recipient_uei, awarding_agency
            ),
            ranked AS (
                SELECT recipient_uei,
                       awarding_agency,
                       agency_total,
                       ROW_NUMBER() OVER (PARTITION BY recipient_uei ORDER BY agency_total DESC) AS rn,
                       SUM(agency_total) OVER (PARTITION BY recipient_uei)                       AS vendor_total,
                       COUNT(*)          OVER (PARTITION BY recipient_uei)                       AS agency_count
                FROM by_agency
            ),
            growth AS (
                SELECT recipient_uei,
                       COALESCE(SUM(award_amount) FILTER (
                           WHERE start_date >= CURRENT_DATE - INTERVAL '1 year'), 0)        AS recent_dollars,
                       COALESCE(SUM(award_amount) FILTER (
                           WHERE start_date <  CURRENT_DATE - INTERVAL '1 year'
                             AND start_date >= CURRENT_DATE - INTERVAL '5 years'), 0) / 4.0 AS baseline_dollars
                FROM awards
                WHERE recipient_uei IN (SELECT recipient_uei FROM w)
                GROUP BY recipient_uei
            )
            SELECT w.recipient_uei,
                   w.vendor_name,
                   w.dedicated_operator,
                   r.awarding_agency AS top_agency,
                   r.agency_total    AS top_agency_dollars,
                   r.vendor_total    AS total_dollars,
                   r.agency_count,
                   g.recent_dollars,
                   g.baseline_dollars
            FROM w
            JOIN ranked r      ON r.recipient_uei = w.recipient_uei AND r.rn = 1
            LEFT JOIN growth g ON g.recipient_uei = w.recipient_uei
            """;

    private final JdbcTemplate jdbcTemplate;

    public VendorMetricsRepository(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    public List<VendorMetrics> findWatchlistMetrics() {
        return jdbcTemplate.query(METRICS_SQL, (rs, rowNum) -> new VendorMetrics(
                rs.getString("recipient_uei"),
                rs.getString("vendor_name"),
                rs.getBoolean("dedicated_operator"),
                rs.getString("top_agency"),
                rs.getBigDecimal("top_agency_dollars"),
                rs.getBigDecimal("total_dollars"),
                rs.getInt("agency_count"),
                orZero(rs.getBigDecimal("recent_dollars")),
                orZero(rs.getBigDecimal("baseline_dollars"))));
    }

    private static BigDecimal orZero(BigDecimal value) {
        return value == null ? BigDecimal.ZERO : value;
    }
}