package com.storysignal.generation.prompt;

import com.storysignal.ai.entity.AIAnalysis;
import com.storysignal.article.entity.Article;
import com.storysignal.generation.dto.ReelFormat;
import org.springframework.stereotype.Component;

@Component
public class ReelPromptBuilder {

    public String build(Article article, AIAnalysis analysis, String fullContentOverride, ReelFormat format) {
        String body = fullContentOverride != null && !fullContentOverride.isBlank()
                ? fullContentOverride
                : article.getContent() != null ? article.getContent() : article.getSummary();
        String analysisContext = analysis != null
                ? "Best audience: %s | Emotion: %s | Best hook: %s | Why people care: %s".formatted(
                        analysis.getBestAudience(), analysis.getEmotion(), analysis.getBestHook(),
                        analysis.getWhyPeopleCare())
                : "No prior analysis available.";

        return """
                Generate a complete Instagram Reel content package for this consumer tech article.

                Write for a general, non-technical audience. Explain it the way you'd explain it to \
                a smart friend who doesn't follow tech news — plain language, short sentences, no \
                jargon. If a technical term is unavoidable, define it in a few plain words the \
                moment you use it.

                %s

                Title: %s
                Source: %s
                Content: %s
                Analysis context: %s

                Return STRICT JSON in exactly this shape:
                {
                  "hooks": ["", "", ""],
                  "script": "",
                  "caption": "",
                  "thumbnail": "",
                  "cta": "",
                  "broll": []
                }

                "hooks" must be 3 genuinely different opening lines (different angle each, not \
                reworded restatements of one idea) — the strongest one gets picked at posting time.

                No markdown.
                No explanation.
                JSON only.
                """.formatted(formatInstruction(format), article.getTitle(), article.getSource(), body, analysisContext);
    }

    private String formatInstruction(ReelFormat format) {
        return switch (format) {
            case NEWS_EXPLAINER -> "Format: neutral explainer. Cover what happened and why it matters.";
            case HOT_TAKE -> "Format: hot take. Lead with a clear personal opinion/POV on the story — "
                    + "agree, disagree, or call out what everyone's missing. Not a neutral recap.";
            case QUICK_RECAP -> "Format: quick recap. Keep it terse (~15 seconds spoken) — this reel is "
                    + "one item inside a multi-story roundup, not a standalone deep dive.";
        };
    }
}
