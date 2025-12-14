package com.enterprise.spending.award_ingestion_service.config;

import com.springframework.context.annotation.Bean;
import com.springframework.context.annotation.Configuration;
import com.springframework.web.reactive.function.client.WebClient;

// using webclient for API calls

@Configuration
public class WebClientConfig {
    // this methods creates and configures webclient for the entire application
    public WebClient webClient() {
        return WebClient.builder()
                .baseUrl("URL to be injected later")
                .build()
    }
}