package com.enterprise.spending.award_processor_service.api;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

import java.util.List;

// SUMMARY: For one vendor, dollars per agency, biggest first.
@Repository
public class AgencyBreakdownRepository {

    // SUM(SUM(award_amount)) OVER () is a window function on top of the GROUP BY:
    // the inner SUM is per agency, the outer SUM adds up all agencies -> the vendor's total.
    // That lets us calculate each agency's % in the same query.
    private static final String BREAKDOWN_SQL = """
            SELECT awarding_agency,
                   SUM(award_amount) AS dollars,
                   ROUND(100.0 * SUM(award_amount) / NULLIF(SUM(SUM(award_amount)) OVER (), 0), 1) AS pct
            FROM awards
            WHERE recipient_uei = ?
              AND award_amount IS NOT NULL
            GROUP BY awarding_agency
            ORDER BY dollars DESC
            """;

    private final JdbcTemplate jdbcTemplate;

    public AgencyBreakdownRepository(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    public List<AgencyShare> findByVendor(String recipientUei) {
        // the ? placeholder is filled in safely by JDBC, which prevents SQL injection
        return jdbcTemplate.query(BREAKDOWN_SQL,
                (rs, rowNum) -> new AgencyShare(
                        rs.getString("awarding_agency"),
                        rs.getBigDecimal("dollars"),
                        rs.getDouble("pct")),
                recipientUei);
    }
}