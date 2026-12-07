-- =====================================================================
-- Sprint 19 / FEAT-58 / TASK-563
-- Transactional outbox + consumer idempotency checkpoint.
-- PostgreSQL 16+. Every statement is idempotent.
--
-- Rollback (manual, after relay stopped):
--   DROP TABLE IF EXISTS event_consumer_checkpoint;
--   DROP TABLE IF EXISTS event_outbox;
-- =====================================================================

CREATE TABLE IF NOT EXISTS event_outbox (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    tenant_id UUID,
    event_type VARCHAR(80) NOT NULL,
    aggregate_type VARCHAR(80),
    aggregate_id VARCHAR(120),
    payload JSONB NOT NULL DEFAULT '{}'::jsonb,
    idempotency_key VARCHAR(160) NOT NULL,
    status VARCHAR(16) NOT NULL DEFAULT 'PENDING',
    attempts INT NOT NULL DEFAULT 0,
    next_attempt_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
    created_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
    published_at TIMESTAMP WITH TIME ZONE,
    last_error TEXT,
    trace_id VARCHAR(64),
    CONSTRAINT chk_event_outbox_status CHECK (status IN ('PENDING', 'PUBLISHED', 'DLQ'))
);

-- One idempotency key = one business event. Auth emails use a random key.
CREATE UNIQUE INDEX IF NOT EXISTS uq_event_outbox_idempotency
    ON event_outbox (idempotency_key);

-- Relay scans only due pending rows.
CREATE INDEX IF NOT EXISTS idx_event_outbox_relay
    ON event_outbox (status, next_attempt_at, created_at);

CREATE INDEX IF NOT EXISTS idx_event_outbox_tenant
    ON event_outbox (tenant_id, created_at DESC);

CREATE INDEX IF NOT EXISTS idx_event_outbox_type
    ON event_outbox (event_type, created_at DESC);

-- Consumer-side idempotency (at-least-once delivery). Each named consumer
-- records the event id it has processed; re-delivery is a no-op.
CREATE TABLE IF NOT EXISTS event_consumer_checkpoint (
    consumer_group VARCHAR(80) NOT NULL,
    event_id UUID NOT NULL,
    processed_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (consumer_group, event_id)
);

CREATE INDEX IF NOT EXISTS idx_event_consumer_checkpoint_processed
    ON event_consumer_checkpoint (processed_at);

COMMENT ON TABLE event_outbox IS
    'Transactional outbox: rows are written in the same transaction as business data; the relay publishes them at-least-once.';
COMMENT ON COLUMN event_outbox.payload IS
    'Event payload. Never put passwords or tokens in logs; payload at rest is protected by database access controls.';
