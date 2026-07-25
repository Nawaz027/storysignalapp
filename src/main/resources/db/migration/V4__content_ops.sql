ALTER TABLE reel_package
    DROP COLUMN hook,
    ADD COLUMN hooks_json TEXT,
    ADD COLUMN format VARCHAR(50) NOT NULL DEFAULT 'NEWS_EXPLAINER';

CREATE TABLE reel_performance (
    id             UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    reel_package_id UUID NOT NULL REFERENCES reel_package (id) ON DELETE CASCADE,
    views          INTEGER,
    likes          INTEGER,
    comments       INTEGER,
    saves          INTEGER,
    shares         INTEGER,
    created_at     TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at     TIMESTAMPTZ NOT NULL DEFAULT now()
);

CREATE INDEX idx_reel_performance_reel_package_id ON reel_performance (reel_package_id);
