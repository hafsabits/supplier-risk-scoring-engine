package com.enterprise.spending.award_ingestion_service.repository;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

import java.util.List;

// SUMMARY: Reads the list of vendors (UEIs) we want to harvest.
// We use plain JDBC because the harvester only needs one simple read, not a full JPA entity.
@Repository
public class WatchlistRepository {

    private final JdbcTemplate jdbcTemplate;

    public WatchlistRepository(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    public List<String> findAllUeis() {
        return jdbcTemplate.queryForList(
                "SELECT recipient_uei FROM watchlist ORDER BY added_at", String.class);
    }
}