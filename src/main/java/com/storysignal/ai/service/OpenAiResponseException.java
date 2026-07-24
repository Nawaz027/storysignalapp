package com.storysignal.ai.service;

public class OpenAiResponseException extends RuntimeException {

    public OpenAiResponseException(String message) {
        super(message);
    }
}
