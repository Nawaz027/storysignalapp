CREATE EXTENSION IF NOT EXISTS pgcrypto;

CREATE TABLE articles (
    id             UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    title          VARCHAR(1024) NOT NULL,
    url            VARCHAR(2048) NOT NULL,
    source         VARCHAR(255),
    external_id    VARCHAR(255),
    published_at   TIMESTAMPTZ,
    summary        TEXT,
    created_at     TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at     TIMESTAMPTZ NOT NULL DEFAULT now(),
    CONSTRAINT uq_articles_url UNIQUE (url)
);

CREATE TABLE stories (
    id             UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    title          VARCHAR(1024) NOT NULL,
    summary        TEXT,
    status         VARCHAR(50) NOT NULL,
    viral_score    DOUBLE PRECISION,
    created_at     TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at     TIMESTAMPTZ NOT NULL DEFAULT now()
);

CREATE TABLE story_articles (
    id             UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    story_id       UUID NOT NULL REFERENCES stories (id) ON DELETE CASCADE,
    article_id     UUID NOT NULL REFERENCES articles (id) ON DELETE CASCADE,
    created_at     TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at     TIMESTAMPTZ NOT NULL DEFAULT now(),
    CONSTRAINT uq_story_articles_story_article UNIQUE (story_id, article_id)
);

CREATE TABLE generated_content (
    id             UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    story_id       UUID NOT NULL REFERENCES stories (id) ON DELETE CASCADE,
    platform       VARCHAR(50) NOT NULL,
    content_type   VARCHAR(50) NOT NULL,
    body           TEXT,
    status         VARCHAR(50) NOT NULL,
    created_at     TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at     TIMESTAMPTZ NOT NULL DEFAULT now()
);

CREATE TABLE connector_runs (
    id             UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    connector_type VARCHAR(50) NOT NULL,
    status         VARCHAR(50) NOT NULL,
    started_at     TIMESTAMPTZ,
    completed_at   TIMESTAMPTZ,
    items_fetched  INTEGER,
    error_message  TEXT,
    created_at     TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at     TIMESTAMPTZ NOT NULL DEFAULT now()
);

CREATE INDEX idx_story_articles_story_id ON story_articles (story_id);
CREATE INDEX idx_story_articles_article_id ON story_articles (article_id);
CREATE INDEX idx_generated_content_story_id ON generated_content (story_id);
