ALTER TABLE articles
    ADD COLUMN content TEXT,
    ADD COLUMN image_url VARCHAR(2048),
    DROP COLUMN external_id;

DROP TABLE story_articles;
DROP TABLE generated_content;
DROP TABLE stories;
DROP TABLE connector_runs;

CREATE TABLE ai_analysis (
    id                 UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    article_id         UUID NOT NULL REFERENCES articles (id) ON DELETE CASCADE,
    consumer_score     INTEGER,
    viral_score        INTEGER,
    should_make_video  BOOLEAN,
    why_people_care    TEXT,
    audience           VARCHAR(255),
    emotion            VARCHAR(255),
    hook               TEXT,
    status             VARCHAR(50) NOT NULL,
    error_message      TEXT,
    created_at         TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at         TIMESTAMPTZ NOT NULL DEFAULT now()
);

CREATE TABLE reel_package (
    id               UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    article_id       UUID NOT NULL REFERENCES articles (id) ON DELETE CASCADE,
    hook             TEXT,
    script           TEXT,
    caption          TEXT,
    thumbnail        TEXT,
    call_to_action   TEXT,
    broll_json       TEXT,
    status           VARCHAR(50) NOT NULL,
    error_message    TEXT,
    created_at       TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at       TIMESTAMPTZ NOT NULL DEFAULT now()
);

CREATE INDEX idx_ai_analysis_article_id ON ai_analysis (article_id);
CREATE INDEX idx_reel_package_article_id ON reel_package (article_id);
