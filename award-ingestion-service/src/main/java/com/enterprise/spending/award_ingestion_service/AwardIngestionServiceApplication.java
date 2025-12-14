package com.enterprise.spending.award_ingestion_service;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling; // enables scheduling. why is this needed?

@SpringBootApplication
@EnableScheduling
public class AwardIngestionServiceApplication {

	public static void main(String[] args) {
		SpringApplication.run(AwardIngestionServiceApplication.class, args);
	}

}
