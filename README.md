# StorySignal Backend

An internal AI-powered newsroom for a content creator. Every morning it answers one question:
*"If I only make one Instagram Reel today, what should it be?"* It ingests consumer-tech RSS
feeds, analyzes each article with an LLM (Claude or GPT, configurable), ranks them by creator
relevance, and generates a complete reel content package (hook, script, caption, thumbnail, CTA,
b-roll) — all through REST APIs, for a single user, no auth.

## Tech stack

- Java 21, Spring Boot 3.5
- PostgreSQL 16, Flyway, Spring Data JPA / Hibernate
- Spring WebClient (RSS fetching + direct calls to Anthropic's Messages API or OpenAI's Responses
  API, chosen via `ai.provider` — no vendor SDKs)
- ROME (RSS/Atom parsing), jsoup (og:description enrichment)
- springdoc-openapi (Swagger UI)
- Logback with JSON logging (Logstash encoder) in non-local profiles
- Docker / Docker Compose
- Testcontainers, JUnit 5, Mockito

## Running it

```bash
docker compose up
```

(or `docker-compose up` if you don't have the Docker Compose v2 plugin). This starts PostgreSQL,
runs the Flyway migrations, and starts the backend on port `8080`.

- Health: `GET http://localhost:8080/api/v1/health`
- Swagger UI: `http://localhost:8080/swagger-ui.html`
- Actuator: `http://localhost:8080/actuator/health`

### Running locally without Docker

```bash
./mvnw spring-boot:run
```

Uses the `local` profile by default, which defaults `DATABASE_URL`/`DATABASE_USERNAME`/
`DATABASE_PASSWORD` to a Postgres running at `localhost:5432` (database `storysignal`, user/pass
`storysignal`). Override with environment variables as needed. A real API key for whichever
provider is active (`ANTHROPIC_API_KEY` by default, or `OPENAI_API_KEY` if `AI_PROVIDER=openai`) is
only needed for `/analyze` and `/generate` to actually succeed — without one they still respond
`200` with a stored `FAILED` result (see Error handling below).

## Workflow

```
POST /api/v1/articles/refresh?analyze=      → pulls every configured RSS feed, stores new articles; analyze=true (default) also analyzes everything just ingested
GET  /api/v1/articles                      → paged, newest first
GET  /api/v1/articles/{id}                 → full article (includes status: PENDING | ANALYZED)
GET  /api/v1/articles/pending-count        → how many PENDING articles are in the freshness window right now (no LLM calls — just a count, shown next to Analyze Pending)
POST /api/v1/articles/{id}/analyze?regenerate= → editorial evaluation (is this worth a reel?), stores AIAnalysis
POST /api/v1/articles/analyze-pending?regenerate= → bulk catch-up/redo over articles already in the DB, scoped to the freshness window
GET  /api/v1/articles/{id}/analysis        → the stored editorial analysis
POST /api/v1/articles/{id}/generate        → the configured LLM writes the reel (3 hook options), stores ReelPackage
POST /api/v1/articles/batch-generate       → generate for several articles in one call
GET  /api/v1/dashboard?limit=5             → today's handful of reel suggestions, ranked by shouldCover, opportunityScore, publishedAt
POST /api/v1/reel-packages/{id}/performance → manually log a views/likes/saves/shares snapshot
GET  /api/v1/reel-packages/{id}/performance → snapshot history for one reel
GET  /api/v1/analytics/top-performing      → leaderboard by latest recorded views (now includes opportunityScore)
GET  /api/v1/analytics/scoring-calibration → is opportunityScore actually predicting real performance?
GET  /api/v1/connectors/health             → per-source RSS status (HEALTHY/DEGRADED/DOWN), updated on every refresh
```

**Analysis is never repeated by default.** `analyze` on an article that's already been
*successfully* analyzed just returns the stored result — no second LLM call. A failed attempt
doesn't count, so it's retried on the next call regardless. Pass `?regenerate=true` to bypass the
short-circuit and force a fresh call even on an already-successful analysis — e.g. after switching
AI providers/models (`AI_PROVIDER`/`OPENAI_MODEL_*`/`ANTHROPIC_*_MODEL`) and wanting a second
opinion on articles you weren't happy with the first time. On success, `article.status` flips from
`PENDING` to `ANALYZED`.

**Three ways to get from "new articles" to "today's suggestions"**, since one-size-fits-all
turned out not to fit every case:

- `POST /articles/refresh?analyze=false` — ingest only. For when you want to read what's new
  yourself before deciding anything's worth an LLM call.
- `POST /articles/refresh?analyze=true` (default) — ingest and analyze everything just ingested,
  in one call. The normal daily-use case.
- `POST /articles/analyze-pending?regenerate=false` (default) — bulk catch-up over articles
  already in the DB (within the freshness window) that were never successfully analyzed — covers
  articles ingested by a plain `refresh?analyze=false`, or from before this endpoint existed.
  `?regenerate=true` instead re-analyzes *every* in-window article regardless of prior status, for
  redoing recent analysis after switching models. Safe to call repeatedly — `regenerate=false`
  naturally converges to `candidateCount: 0` once nothing's left pending.

All three make one sequential LLM call per article analyzed — no parallelism, no async job queue —
so a bigger batch (many new articles, or a `regenerate=true` sweep) can take anywhere from seconds
to a couple of minutes depending on how many articles are in scope and provider latency.

**Background auto-refresh (ingest only, never analyzes)**: RSS feeds only serve a rolling window
of their N most recent items — a high-volume source (TechCrunch's feed holds just 20) can churn
through a full day's stories faster than that. If `refresh` isn't called often enough, an article
can disappear from the source's own feed before StorySignal ever sees it — a permanent miss no
amount of `RSS_MAX_AGE_HOURS` tuning can recover, since the age filter only applies to what's
already been fetched. `AutoRefreshScheduler` (`scheduler` package) runs `refresh(analyze=false)`
on a timer (`SCHEDULER_REFRESH_INTERVAL_MINUTES`, default every 30 minutes) so ingestion doesn't
depend on remembering to click a button — but it deliberately never auto-analyzes, so LLM spend
stays something you choose (`Refresh & Analyze` / `Analyze Pending`), never something that
happens unattended on a timer. Only runs while the backend process itself is running — it's not
a system-level cron job, so it doesn't help while your machine/process is off. Set
`SCHEDULER_REFRESH_ENABLED=false` to disable entirely.

**Reel generation** (a separate concern from analysis — it doesn't run automatically after
analyze, and analysis never generates scripts/captions/thumbnails itself) still takes an optional
`?regenerate=true`; without it, a prior result is reused. Results are never overwritten — each
call inserts a new row and reuse always looks at the latest. Every generation returns **3 hook
options** (`hooks`), not one — pick the strongest at posting time. `?format=` selects the content
pillar: `NEWS_EXPLAINER` (default, neutral explainer), `HOT_TAKE` (explicit personal opinion),
`QUICK_RECAP` (terse, ~15s, built for a multi-story roundup) — a starting set, easy to extend.
`batch-generate` runs the same logic over a list of `{articleId, fullContent}` pairs in one call
(for front-loading a week's worth in one sitting); an unknown `articleId` is logged and skipped,
the rest still run.

**Intended daily flow**: each morning, `refresh` (with or without `analyze`, your call) — this is
still manually triggered, not a background scheduler by design. Then `GET /dashboard` for today's
handful of suggestions (`shouldCover: true`, ranked by `opportunityScore`, capped by `?limit=`,
default 5) →
open the article's own link yourself (RSS only ever gives an excerpt, `article.content` is not the
full piece) → paste the full text you read into `generate`'s request body:
```json
POST /api/v1/articles/{id}/generate
{ "fullContent": "the full article text you copied from the link" }
```
That full text is used for that one generation call only — not persisted back to the article. If
omitted, `generate` falls back to the stored (excerpt) content, same as before.

Note: `/dashboard` doesn't currently hide articles you've already generated a reel for — a
deliberate call to keep it simple for now, revisit if the list starts feeling cluttered with
already-actioned suggestions.

## Configuration

All secrets/config come from environment variables — see `application.yml` and the profile files
(`application-local.yml`, `application-dev.yml`, `application-prod.yml`):

| Variable | Purpose |
|---|---|
| `DATABASE_URL` | JDBC URL for PostgreSQL |
| `DATABASE_USERNAME` | Database username |
| `DATABASE_PASSWORD` | Database password |
| `AI_PROVIDER` | Which AI provider `/analyze` and `/generate` call: `anthropic` (default) or `openai` — switching is just this env var + restart, no code change |
| `ANTHROPIC_API_KEY` | Anthropic API key (needed when `AI_PROVIDER=anthropic`) |
| `ANTHROPIC_ANALYSIS_MODEL` | Model for the analysis prompt (default `claude-haiku-4-5-20251001`) |
| `ANTHROPIC_GENERATION_MODEL` | Model for the reel-generation prompt (default `claude-sonnet-5`) |
| `ANTHROPIC_MAX_TOKENS` | Max tokens per Claude response (default `4096`) |
| `OPENAI_API_KEY` | OpenAI API key (needed when `AI_PROVIDER=openai`) |
| `OPENAI_MODEL_ANALYSIS` | Model for the analysis prompt (default `gpt-4.1-mini`) |
| `OPENAI_MODEL_GENERATION` | Model for the reel-generation prompt (default `gpt-5.5`) |
| `RSS_MAX_AGE_HOURS` | Ingest window for `/refresh` — articles published before this are skipped (default `72`, i.e. only the last 3 days) |
| `REEL_DISCLOSURE_ENABLED` | Include a suggested AI-disclosure line in `generate` responses (default `true`) |
| `REEL_DISCLOSURE_TEXT` | The disclosure line text (default `Script assisted by AI.`) |
| `SCHEDULER_REFRESH_ENABLED` | Background auto-refresh on a timer (default `true`) — see below |
| `SCHEDULER_REFRESH_INTERVAL_MINUTES` | How often the background refresh runs (default `30`) |
| `SPRING_PROFILES_ACTIVE` | `local` \| `dev` \| `prod` (defaults to `local`) |

RSS sources live in `application.yml` under `connectors.rss.feeds` (name + URL pairs) — add a
source by adding an entry there, no code change needed.

Only the latest news gets posted, so `connectors.rss.max-age-hours` filters ingest down to a
rolling window — also useful since some feeds (e.g. a blog that posts rarely) serve their entire
history rather than just recent items. An article with no publish date is kept (benefit of the
doubt) rather than dropped.

## Editorial analysis quality

**Audience framing**: the analysis prompt (`AnalysisPromptBuilder`) explicitly targets an Indian
consumer-tech audience — most configured sources are US/global outlets, so without this the model
had no signal to prefer, say, a story with India pricing/availability over a US-only carrier deal
that's irrelevant to this audience. `opportunityScore`/`shouldCover` weigh India-relevant and
globally-broad stories higher, and `whyPeopleCare`/`bestAudience`/`bestHook` are framed for that
audience rather than a generic international one. If this framing needs to shift (a different
region, a narrower demographic), it's a one-place edit in `AnalysisPromptBuilder`'s persona text.

**Content-type framing**: the same prompt also weighs *what kind* of story it is, not just who it's
for — the high-volume phone/gadget/deals sources (Android Authority, TechRadar, GSMArena,
Smartprix, TelecomTalk, etc.) numerically dominate ingestion, which was crowding `Suggestions` with
routine pricing/spec-comparison content. The prompt now explicitly prioritizes AI/agentic AI,
robotics/"physical AI", and genuinely futuristic technology — especially anything explainable
simply to a non-technical audience — gives consumer tech (phone/gadget launches with a real news
hook) secondary weight, and scores down routine phone pricing, spec-sheet comparisons, and
deal-only posts with no larger story behind them.

Two more things sharpen what the analysis step has to work with, since an RSS excerpt alone is a weak
signal for judging whether a story is worth covering:

- **`og:description` enrichment**: before building the analysis prompt, `analyze` makes one
  best-effort fetch of the article's own page and pulls its `og:description` (falling back to
  `<meta name="description">`) — publishers often write a punchier, more complete line there than
  what ends up in RSS. Any failure (blocked, timeout, no such tag) just falls back to the RSS
  summary; it never blocks or fails the analysis itself (`ArticleMetadataFetcher` /
  `JsoupArticleMetadataFetcher`, using jsoup for HTML parsing).
- **Plain-language instruction**: the reel-generation prompt explicitly asks for a general,
  non-technical audience — plain language, no unexplained jargon.

Worth noting honestly: even with this enrichment, a one-paragraph description is coarse triage,
not a verdict. `analyze` is built to cut a large daily volume of articles down to a shortlist
(`shouldCover: true`, ranked by `opportunityScore`) — the actual judgment on whether a specific
story is worth an hour of your time still happens when you open the link and read it yourself
before pasting the full text into `generate`.

- **Cross-source saturation signal**: `analyze` also checks our own already-ingested articles
  (within the same `max-age-hours` window) for other sources whose titles look like the same story
  (simple keyword-overlap heuristic — not real story clustering), and tells the model which other
  sources are covering it. The model factors that into `urgency`/`opportunityScore` — could mean a
  big story worth covering now, or one that's already saturated. This is **not** a scan of what
  other Instagram/YouTube creators have posted (that would mean scraping competitor social
  accounts, which isn't something this does) — it's purely a signal from our own configured feeds.
- **AI-disclosure line**: `generate` responses include a `disclosureNote` (configurable, see
  below) as a same-response reminder. It is **not** a substitute for actually toggling Instagram's
  own "AI-generated content" label at upload time — that's a platform setting only you can set.

## Performance capture and the feedback loop

There's no automatic pull from Instagram Insights here — that would need a Meta developer app,
OAuth consent, and a linked business account you'd have to set up yourself. What's here instead:
log a snapshot manually after checking your own Instagram Insights —
`POST /reel-packages/{id}/performance` with `{"views", "likes", "comments", "saves", "shares"}` —
as many times as you want (each call adds a new row, so you can log a 1-hour and a 24-hour reading
separately, `GET .../performance` shows the full history).

Two things read that data back, once there's enough of it:

- **`GET /analytics/scoring-calibration`** — is `opportunityScore` actually predicting real
  performance? Computes the Pearson correlation between the score and recorded views/saves, over
  reels that have both a successful analysis and at least one snapshot. Returns
  `insufficientData: true` with no correlation numbers below 5 data points — a correlation from 2–4
  reels is noise, not signal, and this says so honestly rather than showing a misleading number.
- **`analyze` itself** — once there are 3+ analyzed-and-performed reels, past predictions checked
  against what actually happened get fed back into the *next* analysis prompt as few-shot context.
  Deliberately surfaces **misses, not just wins**: "performed well" is relative to this channel's
  own median views (so it stays meaningful as the account grows), and the prompt is built to show
  up to one of each — an overconfident miss (score was high, it flopped), an underconfident miss
  (score was low, it actually did well), and one confirmed hit for balance — explicitly asking the
  model to correct its own overconfidence/underconfidence rather than just chase "more of what
  already got views." This is a real, if modest, closed loop — not auto-tuning or retraining, just
  giving the model a chance to notice its own mistakes, the way a human editor reviews past calls.

Both stay silent/inert until there's real data — no fabricated calibration numbers, no
few-shot noise from a sample size of one. This is still not model retraining: the underlying model
itself never changes, and nothing here connects a poor `scoring-calibration` correlation back into
how much weight the few-shot examples get — that number is for you to read and judge, not
something the system currently reacts to on its own.

### RSS source status

All 17 configured feeds are verified working: 9to5Google, TechCrunch, The Verge, Android Authority,
GSMArena, Apple Newsroom, Google Blog, OpenAI Blog, Engadget, The Hindu Technology, LiveMint
Technology, Smartprix, TelecomTalk, 9to5Mac, Ars Technica, TechRadar, Hacker News. (Reuters
Technology and the Nothing Blog were tried first but neither has a working public RSS feed —
Reuters killed public feeds and actively bot-blocks scraping, and Nothing's site has no blog/news
section at all — so they were swapped for 9to5Google and Engadget. Gadgets360, 91mobiles, NDTV,
Business Standard, Hindustan Times, and Android Police were also tried but either actively
bot-block RSS access (403) or fail to connect reliably. Inc42, YourStory, MediaNama, and Techmeme
have working feeds but skew startup-funding, tech-policy, or B2B/enterprise content rather than
consumer tech — not a good fit for reel material (Techmeme is also a meta-aggregator, so it would
mostly duplicate stories already covered by other configured sources). HackerNoon's feed works but
returns low-quality/spam content (crypto listicles, SEO filler), not real journalism. Digit.in,
MySmartPrice's news feed, AnalyticsIndiaMag, and Deccan Herald return dead/empty/wrong feeds. Note
that Hacker News (`news.ycombinator.com/rss`) is a developer-focused link aggregator, not a
consumer-tech publisher — included at the user's explicit request despite that mismatch, so expect
a meaningfully higher share of `shouldCover: false` results from it than the other sources.)

That history — 3 dead/blocked feeds discovered by manually noticing something was off — is exactly
why **connector health tracking** exists (`GET /api/v1/connectors/health`, `Sources` page in the
frontend): `ConnectorHealthService` records success/failure per source on every refresh
(`connector/rss` package). Status is derived from consecutive failures: `HEALTHY` (0),
`DEGRADED` (1-2), `DOWN` (3+) — so a feed silently dying gets caught within days instead of by
accident. One upsert-per-source row, not a full run history — this only needs to answer "is this
source healthy right now," not provide an audit log.

## Error handling

- A single RSS connector failing (bad feed, network error, oversized response) is logged and
  skipped; the refresh continues with the rest and reports accurate fetched/new/duplicate counts.
- If the configured LLM fails or the response can't be parsed as the expected strict JSON, the failure is
  logged and stored as a `FAILED` row (`status` + `errorMessage`) rather than crashing the
  request — `/analyze` and `/generate` always return `200` with whatever happened.

## Testing

```bash
./mvnw test
```

Repository/controller/context tests spin up PostgreSQL via Testcontainers automatically; AI and
RSS-connector logic is tested with Mockito/fixtures, no real network or LLM calls:

- `StorySignalApplicationTests`, `HealthControllerTest`, `ArticleControllerTest` — context/health/CRUD
- `ArticleRepositoryTest` — repository integration test
- `RssSourceConnectorTest` — feed parsing against a canned fixture
- `ArticleRefreshServiceTest` — continue-on-failure + URL dedup + age-window filtering,
  delegates analysis counts to `AiAnalysisService.analyzeAll`, `analyze=false` skips it entirely,
  records connector success/failure into `ConnectorHealthService` per source
- `ConnectorHealthServiceTest` — upsert-by-source-name (not duplicate rows), success resets
  consecutive failures and clears the last error, `HEALTHY`/`DEGRADED`/`DOWN` derivation
- `AiAnalysisServiceTest` — success (+ marks article `ANALYZED`), failure-stored, never-re-analyze
  by default, `regenerate=true` bypasses that short-circuit, `GET /analysis` returns latest
  attempt regardless of status, saturation signal reaches the prompt, AI/futuristic-tech content
  framing reaches the prompt, `analyzeAll`/`analyzePending` count correctly and continue past a
  per-item failure
- `CoverageSignalServiceTest` — keyword-overlap matching, cross-source only, excludes itself
- `ReelGenerationServiceTest` — success (3 hooks), failure-stored, reuse-vs-regenerate, format
  changes the prompt, pasted full content overrides the excerpt, batch skips unknown articles
- `ReelPerformanceServiceTest`, `AnalyticsServiceTest` — snapshot capture/history, leaderboard limit
- `ScoringCalibrationServiceTest` — insufficient-data guard, correlation math, ignores unscored reels
- `AiAnalysisServiceTest` also covers: historical context is omitted below the sample-size
  threshold; a confirmed hit is surfaced when all history agrees; overconfident and
  underconfident misses are both surfaced (not just winners) when the data has both

## Package structure

```
com.storysignal
├── common              # config, exception handling, shared utils
├── persistence          # BaseEntity, JPA auditing config
├── article               # entity, repository, dto, service, controller (+ ArticleMetadataFetcher)
├── connector/rss          # SourceConnector interface + generic ROME-based implementation,
│                           #   ConnectorHealth(Service/Controller) — per-source status tracking
├── ai                      # AiClient (Anthropic/OpenAI, switchable), analysis service/prompt/dto, CoverageSignalService
├── generation               # ReelPackage/ReelPerformance entities, generation + performance
│                             #   service/prompt/dto/controller, ReelDisclosureProperties
├── dashboard                 # ranked "today's suggestions" endpoint
├── analytics                  # top-performing-reels leaderboard
├── scheduler                   # AutoRefreshScheduler — timed ingest-only refresh, never analyzes
└── api                          # health endpoint
```

## Database schema

- `V1__initial_schema.sql` — original bootstrap schema
- `V2__mvp_schema.sql` — extends `articles` with `content`/`image_url`, drops the unused
  story/generated-content/connector-run tables from the bootstrap, and adds `ai_analysis` and
  `reel_package` (both FK'd to `articles`, never overwritten — regeneration inserts a new row)
- `V3__editorial_analysis.sql` — adds `articles.status`; replaces `ai_analysis`'s scoring columns
  (`consumer_score`/`viral_score`/`should_make_video`/`audience`/`hook`) with the editorial-analysis
  shape (`should_cover`, `opportunity_score`, `best_audience`, `urgency`, `shelf_life`, `best_hook`)
- `V4__content_ops.sql` — `reel_package.hook` → `hooks_json` (3 variants) + adds `format`; new
  `reel_performance` table (FK'd to `reel_package`, never overwritten — each check-in is a new row)
- `V5__connector_health.sql` — `connector_health` table, one row per source (`source_name`
  unique), upserted on every refresh rather than logging a full run history

## Out of scope for this MVP

Authentication, user accounts, Docker requirement, Redis, Kafka, story clustering, trend
prediction, YouTube/Reddit/X integration, multi-user/SaaS features. (A minimal
`storysignal-frontend` React app now exists as a sibling project — see its own README. Background
scheduling exists now, but only for ingestion — see "Background auto-refresh" above; analysis
scheduling was deliberately not built, so LLM spend never happens unattended.)
Also explicitly out of scope, discovered while building the content-ops features above: scraping
competitor Instagram/YouTube accounts to check saturation (ToS-violating, not built — the
saturation signal instead uses only our own multi-source RSS ingestion), and automatic pulling
from Instagram Insights (needs a Meta developer app + OAuth + linked business account the user
would have to set up themselves — performance capture here is manual entry only).
