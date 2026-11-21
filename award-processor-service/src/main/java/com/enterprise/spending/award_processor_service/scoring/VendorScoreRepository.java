package com.enterprise.spending.award_processor_service.scoring;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

// Save and read vendor scores. JpaRepository gives us save, saveAll, findAll, findById for free.
@Repository
public interface VendorScoreRepository extends JpaRepository<VendorScoreEntity, String> {

    // Spring Data reads the method name and writes the SQL for us:
    // SELECT * FROM vendor_scores ORDER BY risk_score DESC
    List<VendorScoreEntity> findAllByOrderByRiskScoreDesc();
}