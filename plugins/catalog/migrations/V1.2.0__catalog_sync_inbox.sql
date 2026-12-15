-- TASK-634 / ADR-S21-004 1.2 X13: Kafka catalog-sync reception inbox.
-- Additive, transactional, non-destructive. The inbox is owned by the catalog
-- plugin and keyed by (event_id, tenant_id); the idempotency key is
-- (tenant_id, snapshot_version). Core never reads or writes this table.

CREATE TABLE IF NOT EXISTS plg_catalog_catalog_sync_inbox (
    id uuid PRIMARY KEY DEFAULT gen_random_uuid(),
    event_id uuid NOT NULL,
    tenant_id uuid NOT NULL,
    event_type varchar(80) NOT NULL,
    snapshot_version varchar(80) NOT NULL,
    payload jsonb,
    applied_at timestamptz NOT NULL DEFAULT now(),
    CONSTRAINT uq_catalog_sync_event_tenant UNIQUE (event_id, tenant_id),
    CONSTRAINT uq_catalog_sync_idempotency UNIQUE (tenant_id, snapshot_version)
);

CREATE INDEX IF NOT EXISTS idx_catalog_sync_inbox_tenant_applied
    ON plg_catalog_catalog_sync_inbox (tenant_id, applied_at DESC);
