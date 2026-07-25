package com.storysignal.connector.rss;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

class ConnectorHealthServiceTest {

    private ConnectorHealthRepository repository;
    private ConnectorHealthService service;

    @BeforeEach
    void setUp() {
        repository = mock(ConnectorHealthRepository.class);
        service = new ConnectorHealthService(repository);
    }

    @Test
    void recordSuccessCreatesARowWhenNoneExistsAndResetsFailures() {
        when(repository.findBySourceName("NewSource")).thenReturn(Optional.empty());

        service.recordSuccess("NewSource", 20);

        ArgumentCaptor<ConnectorHealth> captor = ArgumentCaptor.forClass(ConnectorHealth.class);
        verify(repository).save(captor.capture());
        ConnectorHealth saved = captor.getValue();
        assertThat(saved.getSourceName()).isEqualTo("NewSource");
        assertThat(saved.getConsecutiveFailures()).isZero();
        assertThat(saved.getLastFetchedCount()).isEqualTo(20);
        assertThat(saved.getLastSuccessAt()).isNotNull();
    }

    @Test
    void recordSuccessOnAnExistingRowResetsConsecutiveFailuresAndClearsError() {
        ConnectorHealth existing = new ConnectorHealth("Flaky");
        existing.recordFailure("boom");
        existing.recordFailure("boom again");
        when(repository.findBySourceName("Flaky")).thenReturn(Optional.of(existing));

        service.recordSuccess("Flaky", 15);

        ArgumentCaptor<ConnectorHealth> captor = ArgumentCaptor.forClass(ConnectorHealth.class);
        verify(repository).save(captor.capture());
        ConnectorHealth saved = captor.getValue();
        assertThat(saved.getConsecutiveFailures()).isZero();
        assertThat(saved.getLastErrorMessage()).isNull();
    }

    @Test
    void recordFailureIncrementsConsecutiveFailuresOnTheSameRow() {
        ConnectorHealth existing = new ConnectorHealth("Dying");
        when(repository.findBySourceName("Dying")).thenReturn(Optional.of(existing));

        service.recordFailure("Dying", "timeout");
        service.recordFailure("Dying", "timeout again");

        ArgumentCaptor<ConnectorHealth> captor = ArgumentCaptor.forClass(ConnectorHealth.class);
        verify(repository, org.mockito.Mockito.times(2)).save(captor.capture());
        ConnectorHealth lastSaved = captor.getValue();
        assertThat(lastSaved.getConsecutiveFailures()).isEqualTo(2);
        assertThat(lastSaved.getLastErrorMessage()).isEqualTo("timeout again");
    }

    @Test
    void getAllMapsToResponsesSortedBySourceNameWithDerivedStatus() {
        ConnectorHealth healthy = new ConnectorHealth("Healthy");
        healthy.recordSuccess(10);
        ConnectorHealth down = new ConnectorHealth("Broken");
        down.recordFailure("e1");
        down.recordFailure("e2");
        down.recordFailure("e3");
        when(repository.findAll()).thenReturn(List.of(healthy, down));

        var responses = service.getAll();

        assertThat(responses).hasSize(2);
        assertThat(responses.get(0).sourceName()).isEqualTo("Broken");
        assertThat(responses.get(0).status()).isEqualTo("DOWN");
        assertThat(responses.get(1).sourceName()).isEqualTo("Healthy");
        assertThat(responses.get(1).status()).isEqualTo("HEALTHY");
    }
}
