package com.storysignal.ai.service;

import com.fasterxml.jackson.databind.JsonNode;
import java.time.Duration;
import java.util.List;
import java.util.Map;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;
import org.springframework.web.reactive.function.client.WebClient;

/**
 * Calls Anthropic's Messages API directly (no SDK, per this project's convention) and extracts
 * the assistant's text output from the {@code content[]} array of blocks with type "text".
 */
@Component
@ConditionalOnProperty(prefix = "ai", name = "provider", havingValue = "anthropic", matchIfMissing = true)
public class AnthropicClient implements AiClient {

    private static final Duration REQUEST_TIMEOUT = Duration.ofSeconds(60);

    private final WebClient anthropicWebClient;
    private final AnthropicProperties properties;

    public AnthropicClient(WebClient anthropicWebClient, AnthropicProperties properties) {
        this.anthropicWebClient = anthropicWebClient;
        this.properties = properties;
    }

    @Override
    public String complete(String model, String prompt) {
        JsonNode response = anthropicWebClient.post()
                .uri("/messages")
                .bodyValue(Map.of(
                        "model", model,
                        "max_tokens", properties.maxTokens(),
                        "messages", List.of(Map.of("role", "user", "content", prompt))))
                .retrieve()
                .bodyToMono(JsonNode.class)
                .block(REQUEST_TIMEOUT);

        return extractText(response);
    }

    private String extractText(JsonNode response) {
        if (response == null || !response.has("content")) {
            throw new AnthropicResponseException("Anthropic response had no 'content' field");
        }
        StringBuilder text = new StringBuilder();
        for (JsonNode block : response.get("content")) {
            if ("text".equals(block.path("type").asText())) {
                text.append(block.path("text").asText());
            }
        }
        if (text.isEmpty()) {
            throw new AnthropicResponseException("Anthropic response contained no text content");
        }
        return text.toString();
    }
}
