package com.storysignal.ai.service;

public interface AiClient {

    /**
     * Sends {@code prompt} to the given model and returns the raw text output (expected to be
     * strict JSON per the prompt's own instructions). Exactly one implementation is active at
     * runtime, selected by the {@code ai.provider} property.
     */
    String complete(String model, String prompt);
}
