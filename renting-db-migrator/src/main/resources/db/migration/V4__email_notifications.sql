CREATE TABLE notification_outbox (
    event_id          UUID PRIMARY KEY,
    source_service    VARCHAR(64)  NOT NULL,
    event_type        VARCHAR(64)  NOT NULL,
    payload           JSONB        NOT NULL,
    created_at        TIMESTAMPTZ  NOT NULL DEFAULT NOW(),
    next_attempt_at   TIMESTAMPTZ  NOT NULL DEFAULT NOW(),
    published_at      TIMESTAMPTZ,
    publish_attempts  INT          NOT NULL DEFAULT 0,
    last_error        TEXT
);

CREATE INDEX idx_notification_outbox_pending
    ON notification_outbox (source_service, next_attempt_at, created_at)
    WHERE published_at IS NULL;

CREATE TABLE notification_inbox (
    event_id      UUID PRIMARY KEY,
    processed_at  TIMESTAMPTZ NOT NULL DEFAULT NOW()
);
