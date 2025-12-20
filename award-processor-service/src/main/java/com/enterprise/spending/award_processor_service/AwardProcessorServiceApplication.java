package com.enterprise.spending.award_processor_service;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.kafka.annotation.EnableKafka;

@SpringBootApplication
@EnableKafka
public class AwardProcessorServiceApplication {

	public static void main(String[] args) {
		SpringApplication.run(AwardProcessorServiceApplication.class, args);
	}

}
