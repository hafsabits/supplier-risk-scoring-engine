package com.enterprise.spending.award_processor_service.service;

import com.enterprise.spending.award_processor_service.entity.AwardEntity;
import com.enterprise.spending.award_processor_service.repository.AwardRepository;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Service;

import java.util.List;

// This service will contain the core Kafka listener logic to consume the raw awards data published by the Award Harvester Service.
@Service
@Slf4j
public class AwardConsumerService {

    private final AwardRepository awardRepository;

    // Dependency Injection
    public AwardConsumerService(AwardRepository awardRepository) {
        this.awardRepository = awardRepository;
    }

    /**
     * Listens for messages on the raw-awards-topic.
     * The framework automatically handles deserialization of the JSON list.
     */
    @KafkaListener(
        topics = "${app.kafka.topic}", // reads the topic name from application.yml
        groupId = "${spring.kafka.consumer.group-id}",
        containerFactory = "kafkaListenerContainerFactory"
    )
    public void consumeAwards(List<AwardEntity> awards) {
        log.info("Received batch of {} awards from Kafka topic: {}", awards.size(), "${app.kafka.topic}");
        
        for (AwardEntity award : awards) {
            // do something interesting with the data
            log.info("Attempting to save Award Entity: {}", award);
            try {
                // save() will perform an INSERT if the ID is new, or an UPDATE if the ID exists in PostgreSQL db
                awardRepository.save(award);
                log.debug("Saved/Updated Award ID: {}", award.getAwardId());
            } catch (Exception e) {
                log.error("Failed to save Award ID: {}. Error: {}", award.getAwardId(), e.getMessage());
                // consider handling this
            }
        }
        log.info("Successfully processed and saved {} awards.", awards.size());
    }
}