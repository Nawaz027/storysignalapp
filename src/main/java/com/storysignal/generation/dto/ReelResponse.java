package com.storysignal.generation.dto;

import com.fasterxml.jackson.annotation.JsonRawValue;
import com.storysignal.generation.entity.ReelPackage;
import java.time.Instant;
import java.util.UUID;

public record ReelResponse(
        UUID id,
        UUID articleId,
        String hook,
        String script,
        String caption,
        String thumbnail,
        String callToAction,
        @JsonRawValue String broll,
        String status,
        String errorMessage,
        Instant createdAt) {

    public static ReelResponse from(ReelPackage reelPackage) {
        return new ReelResponse(
                reelPackage.getId(),
                reelPackage.getArticle().getId(),
                reelPackage.getHook(),
                reelPackage.getScript(),
                reelPackage.getCaption(),
                reelPackage.getThumbnail(),
                reelPackage.getCallToAction(),
                reelPackage.getBrollJson() != null ? reelPackage.getBrollJson() : "[]",
                reelPackage.getStatus(),
                reelPackage.getErrorMessage(),
                reelPackage.getCreatedAt());
    }
}
