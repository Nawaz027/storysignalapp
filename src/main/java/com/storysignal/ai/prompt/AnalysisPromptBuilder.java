package com.storysignal.ai.prompt;

import com.storysignal.article.entity.Article;
import org.springframework.stereotype.Component;

@Component
public class AnalysisPromptBuilder {

    public String build(Article article) {
        String body = article.getContent() != null ? article.getContent() : article.getSummary();
        return """
                Analyze this consumer tech article for a content creator deciding whether to make an \
                Instagram Reel about it today.

                Title: %s
                Source: %s
                Content: %s

                Return STRICT JSON in exactly this shape:
                {
                  "consumerScore": 0-100,
                  "viralScore": 0-100,
                  "shouldMakeVideo": true,
                  "whyPeopleCare": "",
                  "audience": "",
                  "emotion": "",
                  "hook": ""
                }

                No markdown.
                No explanation.
                JSON only.
                """.formatted(article.getTitle(), article.getSource(), body);
    }
}
