package com.storysignal.dashboard;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.util.List;
import org.junit.jupiter.api.Test;

class DashboardServiceTest {

    @Test
    void returnsOnlyTheRequestedHandfulEvenWhenMoreAreRanked() {
        DashboardRepository repository = mock(DashboardRepository.class);
        List<DashboardArticleProjection> ranked = List.of(
                projection("First"), projection("Second"), projection("Third"), projection("Fourth"));
        when(repository.findRanked()).thenReturn(ranked);

        DashboardService service = new DashboardService(repository);

        List<DashboardItem> top2 = service.topArticles(2);

        assertThat(top2).hasSize(2);
        assertThat(top2.get(0).title()).isEqualTo("First");
        assertThat(top2.get(1).title()).isEqualTo("Second");
    }

    @Test
    void returnsEverythingWhenLimitExceedsAvailableResults() {
        DashboardRepository repository = mock(DashboardRepository.class);
        List<DashboardArticleProjection> ranked = List.of(projection("Only"));
        when(repository.findRanked()).thenReturn(ranked);

        DashboardService service = new DashboardService(repository);

        assertThat(service.topArticles(5)).hasSize(1);
    }

    private static DashboardArticleProjection projection(String title) {
        DashboardArticleProjection projection = mock(DashboardArticleProjection.class);
        when(projection.getTitle()).thenReturn(title);
        return projection;
    }
}
