package com.storysignal.analytics;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.util.List;
import org.junit.jupiter.api.Test;

class ScoringCalibrationServiceTest {

    private final AnalyticsRepository analyticsRepository = mock(AnalyticsRepository.class);
    private final ScoringCalibrationService service = new ScoringCalibrationService(analyticsRepository);

    @Test
    void reportsInsufficientDataBelowTheMinimumSampleSize() {
        List<TopPerformingProjection> data = List.of(scored(80, 1000), scored(50, 200));
        when(analyticsRepository.findTopPerforming()).thenReturn(data);

        ScoringCalibrationResponse response = service.calibration();

        assertThat(response.insufficientData()).isTrue();
        assertThat(response.sampleSize()).isEqualTo(2);
        assertThat(response.correlationWithViews()).isNull();
    }

    @Test
    void computesStrongPositiveCorrelationWhenScoreTracksViews() {
        List<TopPerformingProjection> data = List.of(
                scored(10, 100), scored(30, 300), scored(50, 500), scored(70, 700), scored(90, 900));
        when(analyticsRepository.findTopPerforming()).thenReturn(data);

        ScoringCalibrationResponse response = service.calibration();

        assertThat(response.insufficientData()).isFalse();
        assertThat(response.sampleSize()).isEqualTo(5);
        assertThat(response.correlationWithViews()).isCloseTo(1.0, org.assertj.core.data.Offset.offset(0.01));
    }

    @Test
    void ignoresReelsWithoutAnOpportunityScore() {
        TopPerformingProjection unscored = mock(TopPerformingProjection.class);
        when(unscored.getOpportunityScore()).thenReturn(null);
        when(unscored.getViews()).thenReturn(9999);
        List<TopPerformingProjection> data = List.of(
                unscored, scored(10, 100), scored(30, 300), scored(50, 500), scored(70, 700), scored(90, 900));
        when(analyticsRepository.findTopPerforming()).thenReturn(data);

        ScoringCalibrationResponse response = service.calibration();

        assertThat(response.sampleSize()).isEqualTo(5);
    }

    private static TopPerformingProjection scored(int opportunityScore, int views) {
        TopPerformingProjection projection = mock(TopPerformingProjection.class);
        when(projection.getOpportunityScore()).thenReturn(opportunityScore);
        when(projection.getViews()).thenReturn(views);
        when(projection.getSaves()).thenReturn(views / 10);
        return projection;
    }
}
