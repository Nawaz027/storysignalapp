package com.storysignal.ai.service;

public interface OpenAiClient {

    /**
     * Sends {@code prompt} to the given model via OpenAI's Responses API and returns the raw
     * text output (expected to be strict JSON per the prompt's own instructions).
     */
    String complete(String model, String prompt);
}
