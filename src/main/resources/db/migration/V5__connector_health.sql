CREATE TABLE connector_health (
    id                    UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    source_name           VARCHAR(255) NOT NULL UNIQUE,
    last_attempt_at       TIMESTAMPTZ NOT NULL,
    last_success_at       TIMESTAMPTZ,
    last_failure_at       TIMESTAMPTZ,
    consecutive_failures  INTEGER NOT NULL DEFAULT 0,
    last_error_message    TEXT,
    last_fetched_count    INTEGER,
    created_at            TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at            TIMESTAMPTZ NOT NULL DEFAULT now()
);
