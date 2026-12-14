-- TASK-623 / DES-DB-S21-001 0.9 section 10.7
-- Idempotency inbox for the employee target applier. Additive, transactional,
-- non-destructive. The table lives in the employee schema; Core never reads or
-- writes it directly.

CREATE TABLE IF NOT EXISTS plg_employee_cross_plugin_inbox (
    event_id uuid PRIMARY KEY,
    tenant_id uuid NOT NULL,
    idempotency_key varchar(160) NOT NULL,
    target_entity varchar(120) NOT NULL,
    aggregate_id varchar(120),
    applied_at timestamptz NOT NULL DEFAULT now(),
    CONSTRAINT uq_employee_inbox_idempotency UNIQUE (tenant_id, idempotency_key)
);

CREATE INDEX IF NOT EXISTS idx_employee_inbox_tenant_applied
    ON plg_employee_cross_plugin_inbox (tenant_id, applied_at DESC);
