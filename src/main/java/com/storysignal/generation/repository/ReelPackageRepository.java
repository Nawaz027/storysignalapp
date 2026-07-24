package com.storysignal.generation.repository;

import com.storysignal.generation.entity.ReelPackage;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ReelPackageRepository extends JpaRepository<ReelPackage, UUID> {

    Optional<ReelPackage> findFirstByArticleIdOrderByCreatedAtDesc(UUID articleId);
}
