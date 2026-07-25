package com.storysignal.generation.service;

import com.storysignal.common.exception.ResourceNotFoundException;
import com.storysignal.generation.dto.PerformanceRequest;
import com.storysignal.generation.dto.PerformanceResponse;
import com.storysignal.generation.entity.ReelPackage;
import com.storysignal.generation.entity.ReelPerformance;
import com.storysignal.generation.repository.ReelPackageRepository;
import com.storysignal.generation.repository.ReelPerformanceRepository;
import java.util.List;
import java.util.UUID;
import org.springframework.stereotype.Service;

@Service
public class ReelPerformanceService {

    private final ReelPackageRepository reelPackageRepository;
    private final ReelPerformanceRepository reelPerformanceRepository;

    public ReelPerformanceService(ReelPackageRepository reelPackageRepository,
                                   ReelPerformanceRepository reelPerformanceRepository) {
        this.reelPackageRepository = reelPackageRepository;
        this.reelPerformanceRepository = reelPerformanceRepository;
    }

    public PerformanceResponse record(UUID reelPackageId, PerformanceRequest request) {
        ReelPackage reelPackage = reelPackageRepository.findById(reelPackageId)
                .orElseThrow(() -> new ResourceNotFoundException("Reel package not found: " + reelPackageId));

        ReelPerformance performance = new ReelPerformance(reelPackage, request.views(), request.likes(),
                request.comments(), request.saves(), request.shares());
        reelPerformanceRepository.save(performance);
        return PerformanceResponse.from(performance);
    }

    public List<PerformanceResponse> history(UUID reelPackageId) {
        if (!reelPackageRepository.existsById(reelPackageId)) {
            throw new ResourceNotFoundException("Reel package not found: " + reelPackageId);
        }
        return reelPerformanceRepository.findByReelPackageIdOrderByCreatedAtDesc(reelPackageId).stream()
                .map(PerformanceResponse::from)
                .toList();
    }
}
