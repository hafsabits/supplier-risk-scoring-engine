package com.enterprise.spending.award_processor_service.scoring;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

// Save and read vendor scores. JpaRepository gives us save, saveAll, findAll, findById for free.
@Repository
public interface VendorScoreRepository extends JpaRepository<VendorScoreEntity, String> {
}