package com.enterprise.spending.award_ingestion_service.config;

import org.springframework.context.annotation.Bean;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.reactive.function.client.WebClient;

// using webclient for API calls
// this methods creates and configures webclient for the entire application

@Configuration
public class WebClientConfig {
    @Value("${app.usaspending-api-url}")
    private String apiUrl;
    
    @Bean
    public WebClient webClient() {
        return WebClient.builder()
                .baseUrl(apiUrl)
                .build();
    }
}