package com.enterprise.spending.award_processor_service.scoring;

import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.List;

// SUMMARY: Runs on a schedule. Loads metrics for every watchlist vendor,
// applies the rules in RiskScoringRules, and saves one score per vendor.
@Service
@Slf4j
public class VendorScoringService {

    private final VendorMetricsRepository metricsRepository;
    private final VendorScoreRepository scoreRepository;

    public VendorScoringService(VendorMetricsRepository metricsRepository,
                                VendorScoreRepository scoreRepository) {
        this.metricsRepository = metricsRepository;
        this.scoreRepository = scoreRepository;
    }

    @Scheduled(initialDelayString = "${app.scoring.initial-delay-ms}",
               fixedDelayString = "${app.scoring.delay-ms}")
    public void scoreAllVendors() {
        try {
            List<VendorMetrics> metrics = metricsRepository.findWatchlistMetrics();
            List<VendorScoreEntity> scores = metrics.stream().map(this::score).toList();
            scoreRepository.saveAll(scores); // insert new vendors, update existing ones
            log.info("Scored {} vendors", scores.size());
        } catch (Exception e) {
            // e.g. the watchlist table doesn't exist yet because the harvester hasn't started
            log.error("Scoring run failed: {}", e.getMessage());
        }
    }

    // Turns one vendor's raw metrics into a score, using only the rules class.
    VendorScoreEntity score(VendorMetrics m) {
        double topPct = RiskScoringRules.topAgencyPct(m.topAgencyDollars(), m.totalDollars());
        Double ratio = RiskScoringRules.growthRatio(m.recentDollars(), m.baselineDollars());

        int concentrationRisk = RiskScoringRules.concentrationRisk(topPct, m.dedicatedOperator());
        int growthRisk = RiskScoringRules.growthRisk(ratio, m.recentDollars());
        int riskScore = RiskScoringRules.overallScore(concentrationRisk, growthRisk);

        return VendorScoreEntity.builder()
                .recipientUei(m.recipientUei())
                .vendorName(m.vendorName())
                .dedicatedOperator(m.dedicatedOperator())
                .topAgency(m.topAgency())
                .topAgencyPct(topPct)
                .agencyCount(m.agencyCount())
                .totalDollars(m.totalDollars())
                .recentDollars(m.recentDollars())
                .baselineDollars(m.baselineDollars())
                .growthRatio(ratio)
                .concentrationRisk(concentrationRisk)
                .growthRisk(growthRisk)
                .riskScore(riskScore)
                .riskTier(RiskScoringRules.tier(riskScore))
                .reasons(String.join(" | ", RiskScoringRules.reasons(m, topPct, ratio)))
                .scoredAt(LocalDateTime.now())
                .build();
    }
}