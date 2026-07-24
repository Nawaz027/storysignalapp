package com.storysignal.generation.dto;

import java.util.List;

/**
 * Shape of the strict-JSON payload returned by OpenAI for the reel-generation prompt.
 */
public record ReelResult(
        String hook,
        String script,
        String caption,
        String thumbnail,
        String cta,
        List<String> broll) {
}
