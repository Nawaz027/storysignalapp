package com.storysignal.ai.service;

public class AnthropicResponseException extends RuntimeException {

    public AnthropicResponseException(String message) {
        super(message);
    }
}
