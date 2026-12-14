-- =====================================================================
-- Sprint 21 — S-26 pre-0.8 control-plane shape.
--
-- Simulates a core_meta.plugin_db_audit table created by the earlier Wave 1
-- draft (action varchar(40) + the old CHECK without the contract-view
-- actions), so run_s26_db_checks.sh proves the V11.0.0 S-26 block upgrades an
-- existing table and stays idempotent. Applied to the disposable s21_dev_s26
-- database only, before V11.0.0.
-- =====================================================================

CREATE SCHEMA IF NOT EXISTS core_meta;

CREATE TABLE IF NOT EXISTS core_meta.plugin_db_audit (
    id bigserial PRIMARY KEY,
    tenant_id uuid NOT NULL,
    plugin_key varchar(100) NOT NULL,
    credential_id uuid,
    generation integer,
    action varchar(40) NOT NULL CHECK (action IN (
        'ISSUE', 'ROTATE', 'REVOKE', 'DENY', 'EXPIRE', 'LEAK_DETECTED',
        'POLICY_VIOLATION', 'MODE_CHANGE', 'VIEW_GRANT', 'VIEW_REVOKE',
        'BACKUP_STARTED', 'BACKUP_COMPLETED', 'BACKUP_VERIFIED', 'BACKUP_FAILED',
        'BACKUP_EXPIRED', 'BACKUP_PROOF_CHECK', 'BACKUP_PROOF_DENIED',
        'BACKUP_PROOF_ATTESTED', 'BACKUP_PROOF_TOKEN_REJECTED',
        'BACKUP_ROLE_ISSUED', 'BACKUP_ROLE_REVOKED',
        'RESTORE_STARTED', 'RESTORE_SUCCEEDED', 'RESTORE_FAILED',
        'RESTORE_DRILL_SUCCEEDED', 'RESTORE_DRILL_FAILED',
        'RESTORE_ROLE_ISSUED', 'RESTORE_ROLE_REVOKED',
        'HEALTH_REPORT', 'HEALTH_STALE',
        'CONTROL_ROLE_USED', 'MIGRATION_ROLE_USED', 'META_ROLE_USED',
        'VERIFIER_ROLE_USED',
        'LOG_SETTINGS_APPLIED', 'LOG_SETTINGS_PENDING', 'PROVISIONER_NOT_READY',
        'PLATFORM_ACCESS'
    )),
    actor varchar(128) NOT NULL,
    trace_id varchar(64),
    detail jsonb NOT NULL DEFAULT '{}'::jsonb,
    created_at timestamptz NOT NULL DEFAULT now()
);
