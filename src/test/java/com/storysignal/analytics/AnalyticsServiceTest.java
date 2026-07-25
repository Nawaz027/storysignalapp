package com.storysignal.analytics;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.util.List;
import org.junit.jupiter.api.Test;

class AnalyticsServiceTest {

    @Test
    void returnsOnlyTheRequestedLimit() {
        AnalyticsRepository repository = mock(AnalyticsRepository.class);
        List<TopPerformingProjection> ranked = List.of(
                projection("First", 1000), projection("Second", 500), projection("Third", 100));
        when(repository.findTopPerforming()).thenReturn(ranked);

        AnalyticsService service = new AnalyticsService(repository);

        List<TopPerformingItem> top2 = service.topPerforming(2);

        assertThat(top2).hasSize(2);
        assertThat(top2.get(0).articleTitle()).isEqualTo("First");
        assertThat(top2.get(0).views()).isEqualTo(1000);
    }

    private static TopPerformingProjection projection(String title, int views) {
        TopPerformingProjection projection = mock(TopPerformingProjection.class);
        when(projection.getArticleTitle()).thenReturn(title);
        when(projection.getViews()).thenReturn(views);
        return projection;
    }
}
