package com.storysignal.ai.repository;

import com.storysignal.ai.entity.AIAnalysis;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface AIAnalysisRepository extends JpaRepository<AIAnalysis, UUID> {

    Optional<AIAnalysis> findFirstByArticleIdOrderByCreatedAtDesc(UUID articleId);
}
