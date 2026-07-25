package com.storysignal.analytics;

import java.util.Arrays;
import java.util.List;
import org.springframework.stereotype.Service;

/**
 * Answers "is the AI's opportunityScore actually any good?" with a real number, computed from
 * reels that have both an editorial score and at least one recorded performance snapshot — the
 * only honest way to check calibration without pretending to auto-tune the model on sparse data.
 */
@Service
public class ScoringCalibrationService {

    /** Below this many scored+performed reels, a correlation number is more noise than signal. */
    private static final int MIN_SAMPLE_SIZE = 5;

    private final AnalyticsRepository analyticsRepository;

    public ScoringCalibrationService(AnalyticsRepository analyticsRepository) {
        this.analyticsRepository = analyticsRepository;
    }

    public ScoringCalibrationResponse calibration() {
        List<TopPerformingProjection> scored = analyticsRepository.findTopPerforming().stream()
                .filter(p -> p.getOpportunityScore() != null)
                .toList();
        int sampleSize = scored.size();

        if (sampleSize < MIN_SAMPLE_SIZE) {
            return new ScoringCalibrationResponse(sampleSize, true, null, null,
                    "Log performance for at least %d analyzed-and-posted reels to see calibration stats (have %d so far)."
                            .formatted(MIN_SAMPLE_SIZE, sampleSize));
        }

        double[] scores = scored.stream().mapToDouble(TopPerformingProjection::getOpportunityScore).toArray();
        double[] views = scored.stream().mapToDouble(p -> nullToZero(p.getViews())).toArray();
        double[] saves = scored.stream().mapToDouble(p -> nullToZero(p.getSaves())).toArray();

        double correlationWithViews = pearson(scores, views);
        double correlationWithSaves = pearson(scores, saves);

        return new ScoringCalibrationResponse(sampleSize, false, correlationWithViews, correlationWithSaves,
                "Correlation runs from -1 (score predicts the opposite of what happened) to 1 (score tracks "
                        + "performance closely). Near 0 means opportunityScore isn't a useful predictor yet — "
                        + "trust your own judgment over the score until this improves with more data.");
    }

    private static double nullToZero(Integer value) {
        return value != null ? value : 0;
    }

    private static double pearson(double[] x, double[] y) {
        int n = x.length;
        double meanX = Arrays.stream(x).average().orElse(0);
        double meanY = Arrays.stream(y).average().orElse(0);
        double numerator = 0;
        double sumSquaresX = 0;
        double sumSquaresY = 0;
        for (int i = 0; i < n; i++) {
            double dx = x[i] - meanX;
            double dy = y[i] - meanY;
            numerator += dx * dy;
            sumSquaresX += dx * dx;
            sumSquaresY += dy * dy;
        }
        double denominator = Math.sqrt(sumSquaresX * sumSquaresY);
        return denominator == 0 ? 0.0 : numerator / denominator;
    }
}
