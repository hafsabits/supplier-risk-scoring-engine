package com.enterprise.spending.award_processor_service.repository;

import com.enterprise.spending.award_processor_service.entity.AwardEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

// We extend JpaRepository, which takes two generics:
// 1. The Entity class it manages (AwardEntity)
// 2. The data type of the Entity's primary key (String, which is awardId)
@Repository
public interface AwardRepository extends JpaRepository<AwardEntity, String> {
    
    // using methods provided by Spring Data JPA
}