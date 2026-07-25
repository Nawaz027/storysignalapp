package com.storysignal.ai.repository;

import com.storysignal.ai.entity.AIAnalysis;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface AIAnalysisRepository extends JpaRepository<AIAnalysis, UUID> {

    /** Latest attempt regardless of outcome — used by {@code GET /analysis} to show failures too. */
    Optional<AIAnalysis> findFirstByArticleIdOrderByCreatedAtDesc(UUID articleId);

    /** Latest attempt with a specific status — used to find a prior successful analysis. */
    Optional<AIAnalysis> findFirstByArticleIdAndStatusOrderByCreatedAtDesc(UUID articleId, String status);
}
