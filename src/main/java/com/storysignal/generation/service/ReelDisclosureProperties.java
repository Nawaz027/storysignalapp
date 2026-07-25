package com.storysignal.generation.service;

import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * Suggested AI-disclosure line surfaced alongside a generated reel. This is a same-response
 * reminder only — it does not substitute for actually toggling Instagram's own "AI-generated
 * content" label at upload time, which only the creator can set on-platform.
 */
@ConfigurationProperties(prefix = "reel.disclosure")
public record ReelDisclosureProperties(boolean enabled, String text) {
}
