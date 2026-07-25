ALTER TABLE articles
    ADD COLUMN status VARCHAR(50) NOT NULL DEFAULT 'PENDING';

ALTER TABLE ai_analysis
    DROP COLUMN consumer_score,
    DROP COLUMN viral_score,
    DROP COLUMN should_make_video,
    DROP COLUMN audience,
    DROP COLUMN hook,
    ADD COLUMN should_cover      BOOLEAN,
    ADD COLUMN opportunity_score INTEGER,
    ADD COLUMN best_audience     TEXT,
    ADD COLUMN urgency           VARCHAR(255),
    ADD COLUMN shelf_life        VARCHAR(255),
    ADD COLUMN best_hook         TEXT;
