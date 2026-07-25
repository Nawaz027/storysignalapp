package com.storysignal.ai.service;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "anthropic")
public record AnthropicProperties(String apiKey, Integer maxTokens, Model model) implements AiModelProperties {

    public record Model(String analysis, String generation) {
    }

    @Override
    public String analysisModel() {
        return model().analysis();
    }

    @Override
    public String generationModel() {
        return model().generation();
    }
}
