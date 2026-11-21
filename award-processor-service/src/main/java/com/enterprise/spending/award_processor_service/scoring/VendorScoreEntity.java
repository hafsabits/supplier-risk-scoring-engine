package com.enterprise.spending.award_processor_service.scoring;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDateTime;

// SUMMARY: One row per vendor in the "vendor_scores" table: the result of scoring.
// We store the inputs next to the score so anyone can see WHY a vendor got its score.
@Entity
@Table(name = "vendor_scores")
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class VendorScoreEntity {

    @Id
    private String recipientUei;

    private String vendorName;
    private boolean dedicatedOperator;

    // concentration inputs
    private String topAgency;
    private double topAgencyPct;
    private int agencyCount;
    private BigDecimal totalDollars;

    // growth inputs
    private BigDecimal recentDollars;
    private BigDecimal baselineDollars;
    private Double growthRatio; // null = no history to compare against

    // results
    private int concentrationRisk;
    private int growthRisk;
    private int riskScore;
    private String riskTier;

    @Column(columnDefinition = "TEXT")
    private String reasons; // reasons joined with " | "

    private LocalDateTime scoredAt;
}