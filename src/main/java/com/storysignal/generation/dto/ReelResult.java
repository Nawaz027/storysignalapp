package com.storysignal.generation.dto;

import java.util.List;

/**
 * Shape of the strict-JSON payload returned by OpenAI for the reel-generation prompt.
 */
public record ReelResult(
        List<String> hooks,
        String script,
        String caption,
        String thumbnail,
        String cta,
        List<String> broll) {
}
