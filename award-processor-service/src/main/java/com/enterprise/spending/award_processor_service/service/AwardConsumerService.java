package com.enterprise.spending.award_processor_service.service;

import com.enterprise.spending.award_processor_service.entity.AwardEntity;
import com.enterprise.spending.award_processor_service.repository.AwardRepository;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Service;

// Reads awards from Kafka, one message at a time, and saves them to Postgres.
@Service
@Slf4j
public class AwardConsumerService {

    private final AwardRepository awardRepository;
    // findAndRegisterModules() lets Jackson read "2026-11-19" into a LocalDate
    private final ObjectMapper objectMapper = new ObjectMapper().findAndRegisterModules();

    public AwardConsumerService(AwardRepository awardRepository) {
        this.awardRepository = awardRepository;
    }

    // The harvester sends ONE award per message, so we receive ONE String, not a List.
    @KafkaListener(
            topics = "${app.kafka.topic}",
            groupId = "${spring.kafka.consumer.group-id}"
    )
    public void consumeAward(String message) {
        try {
            AwardEntity award = objectMapper.readValue(message, AwardEntity.class);
            // save() inserts if the ID is new, updates if it already exists
            awardRepository.save(award);
            log.debug("Saved award {}", award.getAwardId());
        } catch (Exception e) {
            log.error("Failed to process message: {}. Error: {}", message, e.getMessage());
        }
    }
}