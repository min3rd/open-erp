-- Sprint 20 / DES-DB-S20-001 §3.2: time-boxed platform support sessions.
-- Global table (no tenant_id, no RLS). Writes only via SupportSessionService.
CREATE TABLE IF NOT EXISTS support_sessions (
    id              uuid          PRIMARY KEY DEFAULT gen_random_uuid(),
    enabled_by      varchar(320)  NOT NULL,
    reason          varchar(500)  NOT NULL,
    expires_at      timestamptz   NOT NULL,
    revoked_at      timestamptz,
    created_at      timestamptz   NOT NULL DEFAULT now(),
    last_seen_at    timestamptz,
    audit_ref       uuid,
    CONSTRAINT ck_support_sessions_expiry CHECK (expires_at > created_at),
    CONSTRAINT ck_support_sessions_reason CHECK (length(btrim(reason)) >= 3)
);

CREATE INDEX IF NOT EXISTS idx_support_sessions_active
    ON support_sessions (expires_at)
    WHERE revoked_at IS NULL;

CREATE INDEX IF NOT EXISTS idx_support_sessions_created
    ON support_sessions (created_at DESC);

COMMENT ON TABLE support_sessions IS
    'Time-boxed platform support sessions for SINGLE_COMPANY. Global; audited.';
