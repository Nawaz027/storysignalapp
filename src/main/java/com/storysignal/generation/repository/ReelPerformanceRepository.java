package com.storysignal.generation.repository;

import com.storysignal.generation.entity.ReelPerformance;
import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ReelPerformanceRepository extends JpaRepository<ReelPerformance, UUID> {

    List<ReelPerformance> findByReelPackageIdOrderByCreatedAtDesc(UUID reelPackageId);
}
