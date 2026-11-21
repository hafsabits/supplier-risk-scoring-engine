package com.enterprise.spending.award_processor_service.api;

import com.enterprise.spending.award_processor_service.scoring.VendorScoreRepository;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Optional;

// SUMMARY: Read-only logic behind the API. The controller handles HTTP;
// this class decides what data to load and how to combine it.
@Service
public class VendorQueryService {

    private final VendorScoreRepository scoreRepository;
    private final AgencyBreakdownRepository breakdownRepository;

    public VendorQueryService(VendorScoreRepository scoreRepository,
                              AgencyBreakdownRepository breakdownRepository) {
        this.scoreRepository = scoreRepository;
        this.breakdownRepository = breakdownRepository;
    }

    public List<VendorSummary> listVendors() {
        return scoreRepository.findAllByOrderByRiskScoreDesc().stream()
                .map(VendorSummary::from)
                .toList();
    }

    // Optional = "maybe a vendor, maybe nothing". The controller turns "nothing" into a 404.
    public Optional<VendorDetail> findVendor(String recipientUei) {
        return scoreRepository.findById(recipientUei)
                .map(score -> VendorDetail.from(score, breakdownRepository.findByVendor(recipientUei)));
    }
}