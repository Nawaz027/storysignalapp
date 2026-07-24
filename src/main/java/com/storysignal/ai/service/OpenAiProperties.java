package com.storysignal.ai.service;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "openai")
public record OpenAiProperties(String apiKey, Model model) {

    public record Model(String analysis, String generation) {
    }
}
