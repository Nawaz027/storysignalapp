package com.storysignal.ai.prompt;

import com.storysignal.article.entity.Article;
import java.util.List;
import org.springframework.stereotype.Component;

@Component
public class AnalysisPromptBuilder {

    /**
     * @param enrichedDescription an {@code og:description}/meta description fetched from the
     *                            article's own page, when available — often punchier and more
     *                            complete than the RSS summary. Falls back to the RSS summary
     *                            when null/blank.
     * @param otherSourcesCovering distinct source names whose recent articles look like the same
     *                             story (keyword-overlap heuristic over our own ingested articles
     *                             — not a scan of what other creators have posted).
     * @param historicalCalibrationExamples short descriptions of past predictions checked against
     *                                      what actually happened — including misses (score was
     *                                      wrong), not just wins, so the model can correct its own
     *                                      overconfidence/underconfidence rather than only being
     *                                      shown "more of what already got views." Empty until
     *                                      there's enough logged performance data to be signal,
     *                                      not noise.
     */
    public String build(Article article, String enrichedDescription, List<String> otherSourcesCovering,
                         List<String> historicalCalibrationExamples) {
        String summary = enrichedDescription != null && !enrichedDescription.isBlank()
                ? enrichedDescription
                : article.getSummary();

        String coverageContext = otherSourcesCovering != null && !otherSourcesCovering.isEmpty()
                ? ("%d other configured source(s) also covered a similar story recently: %s. Factor this into "
                        + "urgency and opportunityScore — it could mean this is a big story worth covering now, "
                        + "or that it's already saturated and less of an opportunity for a smaller channel.")
                        .formatted(otherSourcesCovering.size(), String.join(", ", otherSourcesCovering))
                : "No other configured source appears to be covering a similar story right now.";

        String historicalContext = historicalCalibrationExamples != null && !historicalCalibrationExamples.isEmpty()
                ? ("Past predictions for this channel checked against what actually happened: %s. Pay special "
                        + "attention to any MISS entries — those are cases where the score was wrong — and adjust "
                        + "your calibration accordingly rather than repeating the same mistake.")
                        .formatted(String.join(" | ", historicalCalibrationExamples))
                : "Not enough logged performance history yet to calibrate against real outcomes.";

        return """
                You are the Editor-in-Chief of a consumer technology Instagram page whose audience is \
                primarily Indian tech enthusiasts — urban, English-speaking, mobile-first, and price-conscious.

                Evaluate whether this news story is worth making into a short-form video for THIS audience \
                specifically, not a generic global one. When scoring opportunityScore and shouldCover: stories \
                with clear India pricing/availability/launch relevance, or globally-relevant stories with broad \
                appeal (major Apple/Google/Samsung/OnePlus launches, widely-used apps/platforms), should score \
                well. Stories that are narrowly US- or EU-market-specific — US-only carrier deals, US-specific \
                antitrust/regulatory rulings, region-locked features with no India angle — should score lower, \
                since this audience can't act on or relate to them even if the story is well-covered elsewhere. \
                whyPeopleCare, bestAudience, and bestHook should all be framed for an Indian audience, not a \
                generic international one.

                Beyond audience fit, weigh content type too. This channel's mission is to simplify complex or \
                forward-looking technology for people who don't follow it closely — not to be a phone review and \
                deals aggregator. Prioritize stories about AI and agentic AI, robotics and "physical AI", emerging \
                computing paradigms, and genuinely futuristic technology — especially ones with a clear "here's \
                how this actually works, explained simply" angle. Give real but secondary weight to consumer tech \
                (phone/gadget launches, notable new features) when there's an actual news hook behind it. Score \
                DOWN routine phone pricing, spec-sheet comparisons, "best X under ₹Y" listicles, and deal-only \
                posts with no larger story — unless the pricing/deal itself signals a genuine trend (e.g. an \
                industry-wide price hike from tariffs or a supply shortage, not just today's discount).

                Title: %s
                Summary: %s
                Source: %s
                Coverage context: %s
                Historical performance context: %s

                Respond ONLY as valid JSON in exactly this shape:
                {
                  "shouldCover": true,
                  "opportunityScore": 0-100,
                  "whyPeopleCare": "",
                  "bestAudience": [],
                  "emotion": "",
                  "urgency": "",
                  "shelfLife": "",
                  "bestHook": ""
                }

                No markdown.
                No explanation.
                JSON only.
                """.formatted(article.getTitle(), summary, article.getSource(), coverageContext, historicalContext);
    }
}
