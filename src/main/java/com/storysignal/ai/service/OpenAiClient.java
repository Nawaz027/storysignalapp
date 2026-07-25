package com.storysignal.ai.service;

import com.fasterxml.jackson.databind.JsonNode;
import java.time.Duration;
import java.util.Map;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;
import org.springframework.web.reactive.function.client.WebClient;

/**
 * Calls OpenAI's Responses API directly (no SDK, per spec) and extracts the assistant's text
 * output. The raw JSON response has no "output_text" convenience field (that's SDK-side sugar) —
 * it must be assembled from output[].content[] items of type "output_text", mirroring what the
 * official SDKs do client-side.
 */
@Component
@ConditionalOnProperty(prefix = "ai", name = "provider", havingValue = "openai")
public class OpenAiClient implements AiClient {

    private static final Duration REQUEST_TIMEOUT = Duration.ofSeconds(60);

    private final WebClient openAiWebClient;

    public OpenAiClient(WebClient openAiWebClient) {
        this.openAiWebClient = openAiWebClient;
    }

    @Override
    public String complete(String model, String prompt) {
        JsonNode response = openAiWebClient.post()
                .uri("/responses")
                .bodyValue(Map.of("model", model, "input", prompt))
                .retrieve()
                .bodyToMono(JsonNode.class)
                .block(REQUEST_TIMEOUT);

        return extractOutputText(response);
    }

    private String extractOutputText(JsonNode response) {
        if (response == null || !response.has("output")) {
            throw new OpenAiResponseException("OpenAI response had no 'output' field");
        }
        StringBuilder text = new StringBuilder();
        for (JsonNode item : response.get("output")) {
            if (!"message".equals(item.path("type").asText())) {
                continue;
            }
            for (JsonNode content : item.path("content")) {
                if ("output_text".equals(content.path("type").asText())) {
                    text.append(content.path("text").asText());
                }
            }
        }
        if (text.isEmpty()) {
            throw new OpenAiResponseException("OpenAI response contained no output_text content");
        }
        return text.toString();
    }
}
