package com.storysignal.article.controller;

import com.storysignal.ai.dto.AnalysisResponse;
import com.storysignal.ai.service.AiAnalysisService;
import com.storysignal.article.dto.ArticleResponse;
import com.storysignal.article.dto.RefreshResponse;
import com.storysignal.article.service.ArticleRefreshService;
import com.storysignal.article.service.ArticleService;
import com.storysignal.generation.dto.ReelResponse;
import com.storysignal.generation.service.ReelGenerationService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/articles")
@Tag(name = "Articles")
public class ArticleController {

    private final ArticleRefreshService articleRefreshService;
    private final ArticleService articleService;
    private final AiAnalysisService aiAnalysisService;
    private final ReelGenerationService reelGenerationService;

    public ArticleController(ArticleRefreshService articleRefreshService, ArticleService articleService,
                              AiAnalysisService aiAnalysisService, ReelGenerationService reelGenerationService) {
        this.articleRefreshService = articleRefreshService;
        this.articleService = articleService;
        this.aiAnalysisService = aiAnalysisService;
        this.reelGenerationService = reelGenerationService;
    }

    @Operation(summary = "Refresh articles", description = "Runs every configured RSS connector and stores new articles.")
    @PostMapping("/refresh")
    public RefreshResponse refresh() {
        return articleRefreshService.refresh();
    }

    @Operation(summary = "List articles", description = "Latest articles ordered by publish date.")
    @GetMapping
    public Page<ArticleResponse> list(@RequestParam(defaultValue = "0") int page,
                                       @RequestParam(defaultValue = "20") int size) {
        return articleService.list(page, size);
    }

    @Operation(summary = "Get article", description = "Returns the complete article.")
    @GetMapping("/{id}")
    public ArticleResponse get(@PathVariable UUID id) {
        return articleService.get(id);
    }

    @Operation(summary = "Analyze article", description = "Calls OpenAI to score and analyze the article, storing the result.")
    @PostMapping("/{id}/analyze")
    public AnalysisResponse analyze(@PathVariable UUID id,
                                     @RequestParam(defaultValue = "false") boolean regenerate) {
        return aiAnalysisService.analyze(id, regenerate);
    }

    @Operation(summary = "Generate reel", description = "Calls OpenAI to generate a complete Instagram Reel package, storing the result.")
    @PostMapping("/{id}/generate")
    public ReelResponse generate(@PathVariable UUID id,
                                  @RequestParam(defaultValue = "false") boolean regenerate) {
        return reelGenerationService.generate(id, regenerate);
    }
}
