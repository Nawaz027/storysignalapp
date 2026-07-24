package com.storysignal.common.util;

/**
 * Defensive cleanup for LLM text output that was asked to return strict JSON but occasionally
 * wraps it in a markdown code fence anyway.
 */
public final class JsonTextUtils {

    private JsonTextUtils() {
    }

    public static String stripMarkdownFences(String text) {
        String trimmed = text.strip();
        if (trimmed.startsWith("```")) {
            int firstNewline = trimmed.indexOf('\n');
            int lastFence = trimmed.lastIndexOf("```");
            if (firstNewline != -1 && lastFence > firstNewline) {
                trimmed = trimmed.substring(firstNewline + 1, lastFence).strip();
            }
        }
        return trimmed;
    }
}
