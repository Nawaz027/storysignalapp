package com.storysignal.generation.dto;

import com.fasterxml.jackson.annotation.JsonRawValue;
import com.storysignal.generation.entity.ReelPackage;
import java.time.Instant;
import java.util.UUID;

public record ReelResponse(
        UUID id,
        UUID articleId,
        String format,
        @JsonRawValue String hooks,
        String script,
        String caption,
        String thumbnail,
        String callToAction,
        @JsonRawValue String broll,
        String status,
        String errorMessage,
        /** Suggested disclosure line (see {@code reel.disclosure.*} config) — not a substitute for
         *  Instagram's own "AI-generated content" upload toggle, just a same-response reminder. */
        String disclosureNote,
        Instant createdAt) {

    public static ReelResponse from(ReelPackage reelPackage, String disclosureNote) {
        return new ReelResponse(
                reelPackage.getId(),
                reelPackage.getArticle().getId(),
                reelPackage.getFormat(),
                reelPackage.getHooksJson() != null ? reelPackage.getHooksJson() : "[]",
                reelPackage.getScript(),
                reelPackage.getCaption(),
                reelPackage.getThumbnail(),
                reelPackage.getCallToAction(),
                reelPackage.getBrollJson() != null ? reelPackage.getBrollJson() : "[]",
                reelPackage.getStatus(),
                reelPackage.getErrorMessage(),
                disclosureNote,
                reelPackage.getCreatedAt());
    }
}
