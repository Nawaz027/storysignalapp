package com.storysignal.article.controller;

import com.storysignal.ai.dto.AnalysisResponse;
import com.storysignal.ai.dto.AnalyzePendingResponse;
import com.storysignal.ai.service.AiAnalysisService;
import com.storysignal.article.dto.ArticleResponse;
import com.storysignal.article.dto.PendingCountResponse;
import com.storysignal.article.dto.RefreshResponse;
import com.storysignal.article.service.ArticleRefreshService;
import com.storysignal.article.service.ArticleService;
import com.storysignal.generation.dto.BatchGenerateItem;
import com.storysignal.generation.dto.GenerateRequest;
import com.storysignal.generation.dto.ReelFormat;
import com.storysignal.generation.dto.ReelResponse;
import com.storysignal.generation.service.ReelGenerationService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.util.List;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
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

    @Operation(summary = "Refresh articles",
            description = "Runs every configured RSS connector and stores new articles. When "
                    + "analyze=true (default), also analyzes every newly-ingested article as part of "
                    + "this same call; pass analyze=false to just ingest, e.g. when you want to read "
                    + "new articles yourself before deciding anything's worth an LLM call.")
    @PostMapping("/refresh")
    public RefreshResponse refresh(@RequestParam(defaultValue = "true") boolean analyze) {
        return articleRefreshService.refresh(analyze);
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

    @Operation(summary = "Pending count",
            description = "How many not-yet-analyzed articles are within the ingest freshness window "
                    + "right now — the same set analyze-pending (regenerate=false) would act on, without "
                    + "triggering any LLM calls. Meant to be shown next to the Analyze Pending action so "
                    + "you know what you're about to spend on before clicking it.")
    @GetMapping("/pending-count")
    public PendingCountResponse pendingCount() {
        return articleService.pendingCount();
    }

    @Operation(summary = "Analyze article",
            description = "Editorial evaluation of whether the article is worth a reel. By default never "
                    + "re-analyzes an already-successfully-analyzed article, returning the stored result "
                    + "instead; pass regenerate=true to force a fresh call (e.g. after switching AI "
                    + "providers/models).")
    @PostMapping("/{id}/analyze")
    public AnalysisResponse analyze(@PathVariable UUID id, @RequestParam(defaultValue = "false") boolean regenerate) {
        return aiAnalysisService.analyze(id, regenerate);
    }

    @Operation(summary = "Get analysis", description = "Returns the stored editorial analysis for this article.")
    @GetMapping("/{id}/analysis")
    public AnalysisResponse getAnalysis(@PathVariable UUID id) {
        return aiAnalysisService.getAnalysis(id);
    }

    @Operation(summary = "Analyze pending backlog",
            description = "Bulk catch-up/redo action over articles already in the DB, scoped to the "
                    + "ingest freshness window (connectors.rss.max-age-hours). regenerate=false (default) "
                    + "only analyzes articles never successfully analyzed (e.g. ones ingested before "
                    + "refresh's auto-analyze existed); regenerate=true re-analyzes every in-window "
                    + "article regardless of prior status (e.g. after switching AI providers/models).")
    @PostMapping("/analyze-pending")
    public AnalyzePendingResponse analyzePending(@RequestParam(defaultValue = "false") boolean regenerate) {
        return aiAnalysisService.analyzePending(regenerate);
    }

    @Operation(summary = "Generate reel",
            description = "Calls OpenAI to generate a complete Instagram Reel package, storing the result. "
                    + "RSS only stores an excerpt, so optionally pass the full article text (read from the "
                    + "article's own link) in the request body to generate from the real thing instead.")
    @PostMapping("/{id}/generate")
    public ReelResponse generate(@PathVariable UUID id,
                                  @RequestParam(defaultValue = "false") boolean regenerate,
                                  @RequestParam(defaultValue = "NEWS_EXPLAINER") ReelFormat format,
                                  @RequestBody(required = false) GenerateRequest request) {
        String fullContent = request != null ? request.fullContent() : null;
        return reelGenerationService.generate(id, regenerate, fullContent, format);
    }

    @Operation(summary = "Batch-generate reels",
            description = "Generates a reel for each article in one call — for front-loading a batch of "
                    + "suggestions in one sitting instead of one at a time. An item with an unknown "
                    + "articleId is skipped (logged), the rest still run; the response list may be shorter "
                    + "than the request if that happens.")
    @PostMapping("/batch-generate")
    public List<ReelResponse> batchGenerate(@RequestBody List<BatchGenerateItem> items,
                                             @RequestParam(defaultValue = "false") boolean regenerate,
                                             @RequestParam(defaultValue = "NEWS_EXPLAINER") ReelFormat format) {
        return reelGenerationService.batchGenerate(items, regenerate, format);
    }
}
