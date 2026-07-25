package com.storysignal.generation.dto;

import com.storysignal.generation.entity.ReelPerformance;
import java.time.Instant;
import java.util.UUID;

public record PerformanceResponse(
        UUID id,
        UUID reelPackageId,
        Integer views,
        Integer likes,
        Integer comments,
        Integer saves,
        Integer shares,
        Instant recordedAt) {

    public static PerformanceResponse from(ReelPerformance performance) {
        return new PerformanceResponse(
                performance.getId(),
                performance.getReelPackage().getId(),
                performance.getViews(),
                performance.getLikes(),
                performance.getComments(),
                performance.getSaves(),
                performance.getShares(),
                performance.getCreatedAt());
    }
}
