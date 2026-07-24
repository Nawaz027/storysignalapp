# StorySignal Backend

AI-powered backend that discovers the best consumer-tech stories and generates Instagram/YouTube
Shorts content packages. This repository currently contains **Task #1 — Backend Bootstrap** only:
a production-quality Spring Boot foundation. No business logic (RSS ingestion, AI scoring,
clustering, script generation, connectors, scheduling, auth) is implemented yet.

## Tech stack

- Java 21, Spring Boot 3.5
- PostgreSQL 16, Flyway, Spring Data JPA / Hibernate
- springdoc-openapi (Swagger UI)
- Logback with JSON logging (Logstash encoder) in non-local profiles
- Docker / Docker Compose
- Testcontainers, JUnit 5, Mockito

## Running it

```bash
docker compose up
```

(or `docker-compose up` if you don't have the Docker Compose v2 plugin). This starts PostgreSQL,
runs the Flyway migration, and starts the backend on port `8080`.

- Health: `GET http://localhost:8080/api/v1/health`
- Swagger UI: `http://localhost:8080/swagger-ui.html`
- Actuator: `http://localhost:8080/actuator/health`

### Running locally without Docker

```bash
./mvnw spring-boot:run
```

Uses the `local` profile by default, which defaults `DATABASE_URL`/`DATABASE_USERNAME`/
`DATABASE_PASSWORD` to a Postgres running at `localhost:5432` (database `storysignal`, user/pass
`storysignal`). Override with environment variables as needed.

## Configuration

All secrets/config come from environment variables — see `application.yml` and the profile files
(`application-local.yml`, `application-dev.yml`, `application-prod.yml`):

| Variable | Purpose |
|---|---|
| `DATABASE_URL` | JDBC URL for PostgreSQL |
| `DATABASE_USERNAME` | Database username |
| `DATABASE_PASSWORD` | Database password |
| `OPENAI_API_KEY` | Reserved for future AI integration |
| `SPRING_PROFILES_ACTIVE` | `local` \| `dev` \| `prod` (defaults to `local`) |

## Testing

```bash
./mvnw test
```

Tests spin up PostgreSQL via Testcontainers automatically:

- `StorySignalApplicationTests` — Spring context loads
- `ArticleRepositoryTest` — repository integration test
- `HealthControllerTest` — `/api/v1/health` returns `200` with status/version/timestamp

## Package structure

```
com.storysignal
├── common          # config, exception handling, shared utils
├── persistence      # BaseEntity, JPA auditing config
├── article          # Article entity + repository
├── story             # Story, StoryArticle entities + repositories
├── generation       # GeneratedContent entity + repository
├── connector         # ConnectorRun entity + repository (rss/official are stubs for later tasks)
├── scoring, scheduler, ai   # empty stubs reserved for future tasks
└── api               # REST controllers (health endpoint)
```

Modules only expose entities/repositories at this stage; future tasks will add service interfaces
so that no module depends on another module's implementation directly.

## Database schema

`src/main/resources/db/migration/V1__initial_schema.sql` creates `articles`, `stories`,
`story_articles`, `generated_content`, and `connector_runs`, all with UUID primary keys and
`created_at`/`updated_at` audit columns.

## Out of scope for this task

RSS ingestion, OpenAI integration, AI prompts, story clustering, viral scoring, dashboard,
authentication, scheduling jobs, content generation, Reddit/YouTube connectors.
