# StorySignal Backend

An internal AI-powered newsroom for a content creator. Every morning it answers one question:
*"If I only make one Instagram Reel today, what should it be?"* It ingests consumer-tech RSS
feeds, analyzes each article with OpenAI, ranks them by creator relevance, and generates a
complete reel content package (hook, script, caption, thumbnail, CTA, b-roll) — all through REST
APIs, for a single user, no auth.

## Tech stack

- Java 21, Spring Boot 3.5
- PostgreSQL 16, Flyway, Spring Data JPA / Hibernate
- Spring WebClient (RSS fetching + direct calls to OpenAI's Responses API — no SDK)
- ROME (RSS/Atom parsing)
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
`storysignal`). Override with environment variables as needed. A real `OPENAI_API_KEY` is only
needed for `/analyze` and `/generate` to actually succeed — without one they still respond `200`
with a stored `FAILED` result (see Error handling below).

## Workflow

```
POST /api/v1/articles/refresh   → pulls every configured RSS feed, stores new articles
GET  /api/v1/articles           → paged, newest first
GET  /api/v1/articles/{id}      → full article
POST /api/v1/articles/{id}/analyze   → OpenAI scores it, stores AIAnalysis
POST /api/v1/articles/{id}/generate  → OpenAI writes the reel, stores ReelPackage
GET  /api/v1/dashboard          → analyzed articles ranked by shouldMakeVideo, viralScore, consumerScore, publishedAt
```

`analyze`/`generate` take an optional `?regenerate=true` query param. By default, a prior result
for the article is reused instead of calling OpenAI again; `regenerate=true` forces a fresh call.
Results are never overwritten — each call inserts a new row and reuse always looks at the latest.

## Configuration

All secrets/config come from environment variables — see `application.yml` and the profile files
(`application-local.yml`, `application-dev.yml`, `application-prod.yml`):

| Variable | Purpose |
|---|---|
| `DATABASE_URL` | JDBC URL for PostgreSQL |
| `DATABASE_USERNAME` | Database username |
| `DATABASE_PASSWORD` | Database password |
| `OPENAI_API_KEY` | OpenAI API key for `/analyze` and `/generate` |
| `OPENAI_MODEL_ANALYSIS` | Model for the analysis prompt (default `gpt-4.1-mini`) |
| `OPENAI_MODEL_GENERATION` | Model for the reel-generation prompt (default `gpt-4.1-mini`) |
| `RSS_MAX_AGE_DAYS` | Ingest window for `/refresh` — articles published before this are skipped (default `7`) |
| `SPRING_PROFILES_ACTIVE` | `local` \| `dev` \| `prod` (defaults to `local`) |

RSS sources live in `application.yml` under `connectors.rss.feeds` (name + URL pairs) — add a
source by adding an entry there, no code change needed.

Some feeds (e.g. a blog that posts rarely) serve their entire history rather than just recent
items — `connectors.rss.max-age-days` filters those down to a rolling window on ingest. An article
with no publish date is kept (benefit of the doubt) rather than dropped.

### RSS source status

All 9 configured feeds are verified working: 9to5Google, TechCrunch, The Verge, Android Authority,
GSMArena, Apple Newsroom, Google Blog, OpenAI Blog, Engadget. (Reuters Technology and the Nothing
Blog were tried first but neither has a working public RSS feed — Reuters killed public feeds and
actively bot-blocks scraping, and Nothing's site has no blog/news section at all — so they were
swapped for 9to5Google and Engadget.)

## Error handling

- A single RSS connector failing (bad feed, network error, oversized response) is logged and
  skipped; the refresh continues with the rest and reports accurate fetched/new/duplicate counts.
- If OpenAI fails or the response can't be parsed as the expected strict JSON, the failure is
  logged and stored as a `FAILED` row (`status` + `errorMessage`) rather than crashing the
  request — `/analyze` and `/generate` always return `200` with whatever happened.

## Testing

```bash
./mvnw test
```

Repository/controller/context tests spin up PostgreSQL via Testcontainers automatically; AI and
RSS-connector logic is tested with Mockito/fixtures, no real network or OpenAI calls:

- `StorySignalApplicationTests`, `HealthControllerTest`, `ArticleControllerTest` — context/health/CRUD
- `ArticleRepositoryTest` — repository integration test
- `RssSourceConnectorTest` — feed parsing against a canned fixture
- `ArticleRefreshServiceTest` — continue-on-failure + URL dedup
- `AiAnalysisServiceTest`, `ReelGenerationServiceTest` — success, failure-stored, reuse-vs-regenerate

## Package structure

```
com.storysignal
├── common              # config, exception handling, shared utils
├── persistence          # BaseEntity, JPA auditing config
├── article               # entity, repository, dto, service, controller
├── connector/rss          # SourceConnector interface + generic ROME-based implementation
├── ai                      # OpenAI client + analysis service/prompt/dto
├── generation               # ReelPackage entity/repository + generation service/prompt/dto
├── dashboard                 # ranked-articles endpoint
├── scheduler                  # empty stub (scheduling is out of scope for this MVP)
└── api                         # health endpoint
```

## Database schema

- `V1__initial_schema.sql` — original bootstrap schema
- `V2__mvp_schema.sql` — extends `articles` with `content`/`image_url`, drops the unused
  story/generated-content/connector-run tables from the bootstrap, and adds `ai_analysis` and
  `reel_package` (both FK'd to `articles`, never overwritten — regeneration inserts a new row)

## Out of scope for this MVP

Authentication, user accounts, Docker requirement, Redis, Kafka, story clustering, trend
prediction, YouTube/Reddit/X integration, frontend dashboard, scheduling, multi-user/SaaS features.
