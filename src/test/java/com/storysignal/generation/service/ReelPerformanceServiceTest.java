package com.storysignal.generation.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import com.storysignal.common.exception.ResourceNotFoundException;
import com.storysignal.generation.dto.PerformanceRequest;
import com.storysignal.generation.dto.PerformanceResponse;
import com.storysignal.generation.entity.ReelPackage;
import com.storysignal.generation.entity.ReelPerformance;
import com.storysignal.generation.repository.ReelPackageRepository;
import com.storysignal.generation.repository.ReelPerformanceRepository;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class ReelPerformanceServiceTest {

    private final ReelPackageRepository reelPackageRepository = mock(ReelPackageRepository.class);
    private final ReelPerformanceRepository reelPerformanceRepository = mock(ReelPerformanceRepository.class);
    private final ReelPerformanceService service =
            new ReelPerformanceService(reelPackageRepository, reelPerformanceRepository);

    private final UUID reelPackageId = UUID.randomUUID();

    @Test
    void recordsASnapshotForAnExistingReelPackage() {
        ReelPackage reelPackage = mock(ReelPackage.class);
        when(reelPackageRepository.findById(reelPackageId)).thenReturn(Optional.of(reelPackage));

        PerformanceResponse response = service.record(reelPackageId, new PerformanceRequest(100, 10, 2, 5, 1));

        assertThat(response.views()).isEqualTo(100);
        assertThat(response.likes()).isEqualTo(10);
    }

    @Test
    void throwsNotFoundWhenReelPackageDoesNotExist() {
        when(reelPackageRepository.findById(reelPackageId)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.record(reelPackageId, new PerformanceRequest(1, 1, 1, 1, 1)))
                .isInstanceOf(ResourceNotFoundException.class);
    }

    @Test
    void historyReturnsSnapshotsNewestFirst() {
        when(reelPackageRepository.existsById(reelPackageId)).thenReturn(true);
        ReelPerformance snapshot = mock(ReelPerformance.class);
        when(snapshot.getReelPackage()).thenReturn(mock(ReelPackage.class));
        when(reelPerformanceRepository.findByReelPackageIdOrderByCreatedAtDesc(reelPackageId))
                .thenReturn(List.of(snapshot));

        assertThat(service.history(reelPackageId)).hasSize(1);
    }

    @Test
    void historyThrowsNotFoundWhenReelPackageDoesNotExist() {
        when(reelPackageRepository.existsById(reelPackageId)).thenReturn(false);

        assertThatThrownBy(() -> service.history(reelPackageId))
                .isInstanceOf(ResourceNotFoundException.class);
    }
}
