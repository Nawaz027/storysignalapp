package com.storysignal.ai.service;

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpHeaders;
import org.springframework.web.reactive.function.client.WebClient;

@Configuration
@EnableConfigurationProperties(AnthropicProperties.class)
@ConditionalOnProperty(prefix = "ai", name = "provider", havingValue = "anthropic", matchIfMissing = true)
public class AnthropicConfig {

    private static final String ANTHROPIC_VERSION = "2023-06-01";

    @Bean
    public WebClient anthropicWebClient(AnthropicProperties properties) {
        return WebClient.builder()
                .baseUrl("https://api.anthropic.com/v1")
                .defaultHeader("x-api-key", properties.apiKey())
                .defaultHeader("anthropic-version", ANTHROPIC_VERSION)
                .defaultHeader(HttpHeaders.CONTENT_TYPE, "application/json")
                .build();
    }
}
