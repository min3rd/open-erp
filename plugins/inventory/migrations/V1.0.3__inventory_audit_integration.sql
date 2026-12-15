-- Sprint 13 / DES-DB-S13-001 §5 — 4-tier audit, outbox/inbox, form snapshot.
CREATE TABLE IF NOT EXISTS approval_history (
    id           BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    tenant_id    UUID NOT NULL,
    target_type  VARCHAR(32) NOT NULL,
    target_id    UUID NOT NULL,
    workflow_instance_id UUID,
    step_no      INT NOT NULL,
    actor_id     UUID NOT NULL,
    role_code    VARCHAR(80),
    decision     VARCHAR(16) NOT NULL,
    comment      TEXT,
    decided_at   TIMESTAMPTZ NOT NULL DEFAULT now()
);

CREATE TABLE IF NOT EXISTS inventory_audit_logs (
    id           BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    tenant_id    UUID NOT NULL,
    entity_type  VARCHAR(40) NOT NULL,
    entity_id    UUID NOT NULL,
    action       VARCHAR(40) NOT NULL,
    before_data  JSONB,
    after_data   JSONB,
    reason       TEXT,
    actor_id     UUID NOT NULL,
    created_at   TIMESTAMPTZ NOT NULL DEFAULT now()
);

CREATE TABLE IF NOT EXISTS inventory_lineage (
    id           BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    tenant_id    UUID NOT NULL,
    from_type    VARCHAR(32) NOT NULL,
    from_id      UUID,
    to_type      VARCHAR(32) NOT NULL,
    to_id        UUID,
    ledger_id    BIGINT,
    voucher_type VARCHAR(24),
    created_at   TIMESTAMPTZ NOT NULL DEFAULT now()
);

CREATE TABLE IF NOT EXISTS inventory_outbox (
    id               BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    tenant_id        UUID NOT NULL,
    event_id         UUID NOT NULL,
    event_type       VARCHAR(64) NOT NULL,
    aggregate_type   VARCHAR(32) NOT NULL,
    aggregate_id     UUID NOT NULL,
    idempotency_key  VARCHAR(160) NOT NULL,
    payload          JSONB NOT NULL,
    status           VARCHAR(16) NOT NULL DEFAULT 'PENDING',
    attempts         INT NOT NULL DEFAULT 0,
    available_at     TIMESTAMPTZ NOT NULL DEFAULT now(),
    published_at     TIMESTAMPTZ,
    created_at       TIMESTAMPTZ NOT NULL DEFAULT now(),
    CONSTRAINT uq_outbox_event UNIQUE (tenant_id, event_id),
    CONSTRAINT uq_outbox_idem UNIQUE (tenant_id, idempotency_key),
    CONSTRAINT chk_outbox_status CHECK (status IN ('PENDING','PUBLISHED','FAILED','DEAD'))
);

CREATE TABLE IF NOT EXISTS inventory_inbox (
    id              BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    tenant_id       UUID NOT NULL,
    event_id        UUID NOT NULL,
    source_plugin   VARCHAR(40) NOT NULL,
    event_type      VARCHAR(64) NOT NULL,
    idempotency_key VARCHAR(160) NOT NULL,
    payload         JSONB NOT NULL,
    status          VARCHAR(16) NOT NULL DEFAULT 'PENDING',
    processed_at    TIMESTAMPTZ,
    CONSTRAINT uq_inbox_event UNIQUE (tenant_id, event_id),
    CONSTRAINT uq_inbox_idem UNIQUE (tenant_id, source_plugin, idempotency_key)
);

CREATE TABLE IF NOT EXISTS inventory_form_snapshots (
    id            UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    tenant_id     UUID NOT NULL,
    entity_type   VARCHAR(40) NOT NULL,
    entity_id     UUID NOT NULL,
    form_key      VARCHAR(80) NOT NULL,
    form_version  VARCHAR(32) NOT NULL,
    schema_snapshot JSONB NOT NULL,
    data_snapshot  JSONB NOT NULL,
    created_at    TIMESTAMPTZ NOT NULL DEFAULT now(),
    CONSTRAINT uq_form_snapshot UNIQUE (tenant_id, entity_type, entity_id, form_version)
);

CREATE INDEX IF NOT EXISTS idx_audit_entity ON inventory_audit_logs (tenant_id, entity_type, entity_id, created_at DESC);
CREATE INDEX IF NOT EXISTS idx_lineage_from ON inventory_lineage (tenant_id, from_type, from_id);
CREATE INDEX IF NOT EXISTS idx_lineage_to ON inventory_lineage (tenant_id, to_type, to_id);
CREATE INDEX IF NOT EXISTS idx_outbox_pending ON inventory_outbox (status, available_at) WHERE status = 'PENDING';
CREATE INDEX IF NOT EXISTS idx_inbox_pending ON inventory_inbox (status) WHERE status = 'PENDING';
