package com.storysignal.generation.prompt;

import com.storysignal.ai.entity.AIAnalysis;
import com.storysignal.article.entity.Article;
import org.springframework.stereotype.Component;

@Component
public class ReelPromptBuilder {

    public String build(Article article, AIAnalysis analysis) {
        String body = article.getContent() != null ? article.getContent() : article.getSummary();
        String analysisContext = analysis != null
                ? "Audience: %s | Emotion: %s | Why people care: %s".formatted(
                        analysis.getAudience(), analysis.getEmotion(), analysis.getWhyPeopleCare())
                : "No prior analysis available.";

        return """
                Generate a complete Instagram Reel content package for this consumer tech article.

                Title: %s
                Source: %s
                Content: %s
                Analysis context: %s

                Return STRICT JSON in exactly this shape:
                {
                  "hook": "",
                  "script": "",
                  "caption": "",
                  "thumbnail": "",
                  "cta": "",
                  "broll": []
                }

                No markdown.
                No explanation.
                JSON only.
                """.formatted(article.getTitle(), article.getSource(), body, analysisContext);
    }
}
