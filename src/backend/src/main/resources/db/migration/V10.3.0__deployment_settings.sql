-- Sprint 20 / DES-DB-S20-001 §3.1 (TASK-588): singleton deployment mode/state.
-- Global table: no tenant_id, no RLS. First-run writes go through
-- FirstRunService/DeploymentStateService only.
CREATE TABLE IF NOT EXISTS deployment_settings (
    id                      smallint      PRIMARY KEY DEFAULT 1,
    mode                    varchar(20)   NOT NULL,
    company_name            varchar(200),
    company_slug            varchar(80),
    admin_email             varchar(320),
    installed_at            timestamptz,
    first_run_completed_at  timestamptz,
    schema_version          varchar(32),
    app_version             varchar(32),
    bundle_version          varchar(64),
    bundle_digest           varchar(80),
    setup_token_hash        varchar(128),
    setup_token_issued_at   timestamptz,
    created_at              timestamptz   NOT NULL DEFAULT now(),
    updated_at              timestamptz   NOT NULL DEFAULT now(),
    CONSTRAINT ck_deployment_settings_singleton CHECK (id = 1),
    CONSTRAINT ck_deployment_settings_mode CHECK (mode IN ('SAAS', 'SINGLE_COMPANY')),
    CONSTRAINT ck_deployment_settings_bundle_digest CHECK (
        bundle_digest IS NULL OR bundle_digest LIKE 'sha256:%'
    )
);

COMMENT ON TABLE deployment_settings IS
    'Singleton deployment mode/state for Sprint 20. Global; no tenant data.';
COMMENT ON COLUMN deployment_settings.setup_token_hash IS
    'SHA-256 of one-time setup token for the optional web wizard; never plaintext.';
COMMENT ON COLUMN deployment_settings.admin_email IS
    'First-run admin email (PII); public APIs must return masked value.';

-- Seed existing installations as SAAS. first_run_completed_at is only set when
-- a BUSINESS tenant already exists; the system tenant does not count (BUG-316).
INSERT INTO deployment_settings (id, mode, installed_at, first_run_completed_at)
SELECT 1, 'SAAS', now(),
       CASE WHEN EXISTS (SELECT 1 FROM tenants WHERE type = 'BUSINESS') THEN now() ELSE NULL END
WHERE NOT EXISTS (SELECT 1 FROM deployment_settings WHERE id = 1);
