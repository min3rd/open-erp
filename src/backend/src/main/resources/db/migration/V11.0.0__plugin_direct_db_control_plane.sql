-- =====================================================================
-- V11.0.0 — Sprint 21: Plugin direct-DB control plane
-- Source design: DES-DB-S21-001 0.8 (§3.1–3.12, §4.1–4.5, §5.1–5.5,
-- §6, §8, §10.3), ADR-S21-001 0.8, ADR-S21-002 0.8.
--
-- Scope of this migration:
--   * core_meta / core_read schemas and the control-plane tables
--     (credential, secret, role binding, policy, audit, migration run,
--      cross-plugin grant, backup, restore, health, backup key, attestation);
--   * public.op_plugin_tenant(), core_meta.enforce_tenant_column(),
--     core_meta.op_schema_fingerprint(text), the backup proof gate and the
--     verifier attestation issuance function;
--   * ownership by openerp_meta, least-privilege grants and FORCE RLS
--     policies (including the S-23 verifier audit sequence + policy);
--   * core_read views owned by openerp_meta (tenant-filtered by
--     public.op_plugin_tenant()).
--
-- Idempotency: every object is created with IF NOT EXISTS / CREATE OR REPLACE;
-- policies are dropped and recreated; grants are repeatable.
--
-- DBA prerequisite (D02): openerp_app, openerp_meta, openerp_migrator,
-- openerp_control, openerp_provisioner and openerp_verifier must exist before
-- this migration runs. They are created by the bootstrap runbook
-- (docker/postgres/init/04-create-plugin-db-roles.sql for local/anonymous
-- deployments). The migration only verifies them and fails closed; it never
-- grants CREATEROLE to openerp_app and never stores a password.
--
-- Baseline: Flyway V10.3.3 (public.tenant_plugins, public.core_user_scope,
-- public.core_user_manager_edge, public.core_department_closure and
-- public.op_current_tenant() from V10.0.0 are required).
-- =====================================================================

-- ---------------------------------------------------------------------
-- 0. Fail-closed prerequisite checks (D02 / M-05 / S-15 / S-23)
-- ---------------------------------------------------------------------
DO $$
DECLARE
    v_missing text;
    v_bad_attr text;
    v_settings integer;
BEGIN
    SELECT string_agg(r, ', ' ORDER BY r)
      INTO v_missing
      FROM unnest(ARRAY[
               'openerp_app',
               'openerp_meta',
               'openerp_migrator',
               'openerp_control',
               'openerp_provisioner',
               'openerp_verifier'
           ]) AS u(r)
     WHERE NOT EXISTS (SELECT 1 FROM pg_roles pr WHERE pr.rolname = u.r);
    IF v_missing IS NOT NULL THEN
        RAISE EXCEPTION 'PLUGIN_DB_CONTROL_ROLE_MISSING: %', v_missing
            USING ERRCODE = 'P0001';
    END IF;

    SELECT string_agg(rolname, ', ' ORDER BY rolname)
      INTO v_bad_attr
      FROM pg_roles
     WHERE rolname IN ('openerp_meta', 'openerp_migrator', 'openerp_control',
                       'openerp_provisioner', 'openerp_verifier')
       AND (
            rolsuper
            OR rolbypassrls
            OR rolcreatedb
            OR (rolname <> 'openerp_control' AND rolcreaterole)
            OR (rolname IN ('openerp_meta', 'openerp_migrator', 'openerp_control',
                            'openerp_verifier') AND rolcanlogin)
       );
    IF v_bad_attr IS NOT NULL THEN
        RAISE EXCEPTION 'PLUGIN_DB_CONTROL_ROLE_MISSING: unexpected attributes for %', v_bad_attr
            USING ERRCODE = 'P0001';
    END IF;

    IF NOT EXISTS (SELECT 1 FROM pg_roles
                    WHERE rolname = 'openerp_control' AND rolcreaterole) THEN
        RAISE EXCEPTION 'PLUGIN_DB_CONTROL_ROLE_MISSING: openerp_control must have CREATEROLE'
            USING ERRCODE = 'P0001';
    END IF;

    IF NOT EXISTS (SELECT 1 FROM pg_roles
                    WHERE rolname = 'openerp_provisioner' AND rolcanlogin) THEN
        RAISE EXCEPTION 'PLUGIN_DB_PROVISIONER_NOT_READY: openerp_provisioner must be LOGIN'
            USING ERRCODE = 'P0001';
    END IF;

    IF NOT EXISTS (
        SELECT 1
          FROM pg_auth_members m
          JOIN pg_roles granted ON granted.oid = m.roleid
          JOIN pg_roles member ON member.oid = m.member
         WHERE granted.rolname = 'openerp_migrator'
           AND member.rolname = 'openerp_provisioner'
           AND m.set_option
    ) THEN
        RAISE EXCEPTION 'PLUGIN_DB_PROVISIONER_NOT_READY: openerp_provisioner cannot SET ROLE openerp_migrator'
            USING ERRCODE = 'P0001';
    END IF;

    -- S-15: search_path=pg_catalog; M-01/M-02: DDL logging defaults are set by
    -- the DBA bootstrap, not by the control plane.
    SELECT count(*)
      INTO v_settings
      FROM unnest(COALESCE(
               (SELECT rolconfig FROM pg_roles WHERE rolname = 'openerp_provisioner'),
               '{}'::text[])) AS c(setting)
     WHERE c.setting IN ('search_path=pg_catalog',
                         'log_statement=ddl',
                         'log_parameter_max_length=0',
                         'log_min_duration_statement=-1');
    IF v_settings < 4 THEN
        RAISE EXCEPTION 'PLUGIN_DB_PROVISIONER_NOT_READY: DBA role settings are incomplete (found %)', v_settings
            USING ERRCODE = 'P0001';
    END IF;

    IF to_regprocedure('public.op_current_tenant()') IS NULL THEN
        RAISE EXCEPTION 'PLUGIN_DB_CORE_SCHEMA_MISSING: public.op_current_tenant() is required (V10.0.0)'
            USING ERRCODE = 'P0001';
    END IF;

    IF to_regclass('public.tenant_plugins') IS NULL
       OR to_regclass('public.core_user_scope') IS NULL
       OR to_regclass('public.core_user_manager_edge') IS NULL
       OR to_regclass('public.core_department_closure') IS NULL THEN
        RAISE EXCEPTION 'PLUGIN_DB_CORE_SCHEMA_MISSING: baseline V10.3.3 tables are required'
            USING ERRCODE = 'P0001';
    END IF;
END
$$;

-- ---------------------------------------------------------------------
-- 1. Schemas (§3)
-- ---------------------------------------------------------------------
CREATE SCHEMA IF NOT EXISTS core_meta;
CREATE SCHEMA IF NOT EXISTS core_read;
REVOKE ALL ON SCHEMA core_meta, core_read FROM PUBLIC;

-- ---------------------------------------------------------------------
-- 2. Control-plane tables (§3.1–3.12)
-- ---------------------------------------------------------------------

-- §3.1 plugin_db_credential
CREATE TABLE IF NOT EXISTS core_meta.plugin_db_credential (
    id uuid PRIMARY KEY DEFAULT gen_random_uuid(),
    tenant_id uuid NOT NULL,
    plugin_key varchar(100) NOT NULL,
    role_name varchar(63) NOT NULL,
    schema_name varchar(63) NOT NULL,
    generation integer NOT NULL CHECK (generation > 0),
    status varchar(16) NOT NULL
        CHECK (status IN ('ACTIVE', 'ROTATING', 'REVOKED', 'EXPIRED')),
    secret_ref varchar(255) NOT NULL,
    secret_fingerprint varchar(128) NOT NULL,
    issued_at timestamptz NOT NULL DEFAULT now(),
    expires_at timestamptz NOT NULL,
    last_used_at timestamptz,
    revoked_at timestamptz,
    revoke_reason varchar(255),
    created_by varchar(128) NOT NULL,
    CONSTRAINT uq_plugin_db_credential_generation
        UNIQUE (tenant_id, plugin_key, generation),
    CONSTRAINT uq_plugin_db_credential_role UNIQUE (role_name),
    CONSTRAINT fk_plugin_db_credential_ledger
        FOREIGN KEY (tenant_id, plugin_key)
        REFERENCES public.tenant_plugins (tenant_id, plugin_key)
        ON DELETE RESTRICT
);

CREATE INDEX IF NOT EXISTS idx_plugin_db_credential_status
    ON core_meta.plugin_db_credential (tenant_id, plugin_key, status);
CREATE INDEX IF NOT EXISTS idx_plugin_db_credential_expiry
    ON core_meta.plugin_db_credential (expires_at)
    WHERE status IN ('ACTIVE', 'ROTATING');

-- §3.2 plugin_db_secret
CREATE TABLE IF NOT EXISTS core_meta.plugin_db_secret (
    credential_id uuid PRIMARY KEY
        REFERENCES core_meta.plugin_db_credential (id) ON DELETE CASCADE,
    tenant_id uuid NOT NULL,
    ciphertext bytea NOT NULL,
    nonce bytea NOT NULL,
    key_version integer NOT NULL DEFAULT 1 CHECK (key_version > 0),
    created_at timestamptz NOT NULL DEFAULT now(),
    rotated_at timestamptz
);

-- §3.3 plugin_db_role_binding
CREATE TABLE IF NOT EXISTS core_meta.plugin_db_role_binding (
    role_name varchar(63) PRIMARY KEY,
    tenant_id uuid NOT NULL,
    plugin_key varchar(100) NOT NULL,
    schema_name varchar(63) NOT NULL,
    credential_id uuid
        REFERENCES core_meta.plugin_db_credential (id) ON DELETE SET NULL,
    status varchar(16) NOT NULL CHECK (status IN ('PENDING', 'ACTIVE', 'REVOKED')),
    settings_status varchar(16) NOT NULL DEFAULT 'PENDING_DBA'
        CHECK (settings_status IN ('PENDING_DBA', 'APPLIED')),
    settings_applied_at timestamptz,
    settings_applied_by varchar(128),
    valid_until timestamptz,
    created_at timestamptz NOT NULL DEFAULT now(),
    revoked_at timestamptz
);

CREATE INDEX IF NOT EXISTS idx_plugin_db_role_binding_tenant
    ON core_meta.plugin_db_role_binding (tenant_id, plugin_key, status);
CREATE INDEX IF NOT EXISTS idx_plugin_db_role_binding_settings
    ON core_meta.plugin_db_role_binding (settings_status, created_at)
    WHERE status = 'PENDING';

-- §3.4 plugin_db_policy (including §3.4.1 backup/restore/health columns)
CREATE TABLE IF NOT EXISTS core_meta.plugin_db_policy (
    id uuid PRIMARY KEY DEFAULT gen_random_uuid(),
    tenant_id uuid,
    plugin_key varchar(100),
    max_connections integer NOT NULL DEFAULT 5 CHECK (max_connections > 0),
    max_pool_size integer NOT NULL DEFAULT 5 CHECK (max_pool_size > 0),
    statement_timeout_ms integer NOT NULL DEFAULT 3000 CHECK (statement_timeout_ms > 0),
    lock_timeout_ms integer NOT NULL DEFAULT 2000 CHECK (lock_timeout_ms > 0),
    idle_in_transaction_timeout_ms integer NOT NULL DEFAULT 10000
        CHECK (idle_in_transaction_timeout_ms > 0),
    max_rows integer NOT NULL DEFAULT 1000 CHECK (max_rows > 0),
    credential_ttl_seconds integer NOT NULL DEFAULT 900
        CHECK (credential_ttl_seconds BETWEEN 60 AND 3600),
    read_replica_enabled boolean NOT NULL DEFAULT false,
    strict_replica boolean NOT NULL DEFAULT false,
    read_after_write_window_ms integer NOT NULL DEFAULT 2000
        CHECK (read_after_write_window_ms >= 0),
    enabled boolean NOT NULL DEFAULT true,
    backup_enabled boolean NOT NULL DEFAULT true,
    backup_provider varchar(16) NOT NULL DEFAULT 'FILESYSTEM'
        CHECK (backup_provider IN ('S3', 'MINIO', 'FILESYSTEM')),
    backup_root varchar(512),
    backup_key_id varchar(128),
    backup_retention_days integer NOT NULL DEFAULT 30
        CHECK (backup_retention_days BETWEEN 7 AND 365),
    backup_proof_max_age_hours integer NOT NULL DEFAULT 24
        CHECK (backup_proof_max_age_hours BETWEEN 1 AND 168),
    restore_drill_interval_days integer NOT NULL DEFAULT 90
        CHECK (restore_drill_interval_days BETWEEN 7 AND 365),
    restore_drill_max_age_days integer NOT NULL DEFAULT 180
        CHECK (restore_drill_max_age_days BETWEEN 30 AND 730),
    backup_deadline_minutes integer NOT NULL DEFAULT 60
        CHECK (backup_deadline_minutes BETWEEN 5 AND 240),
    restore_window_days integer NOT NULL DEFAULT 7
        CHECK (restore_window_days BETWEEN 1 AND 90),
    backup_immutable_retention boolean NOT NULL DEFAULT true,
    created_at timestamptz NOT NULL DEFAULT now(),
    updated_at timestamptz NOT NULL DEFAULT now()
);

-- The design comments/test matrix require exactly one default per scope:
-- global (tenant NULL/plugin NULL), per plugin (tenant NULL), per tenant
-- (plugin NULL) and one specific (tenant, plugin) row.
CREATE UNIQUE INDEX IF NOT EXISTS uq_plugin_db_policy_global_default
    ON core_meta.plugin_db_policy ((1))
    WHERE tenant_id IS NULL AND plugin_key IS NULL;
CREATE UNIQUE INDEX IF NOT EXISTS uq_plugin_db_policy_global_plugin
    ON core_meta.plugin_db_policy (plugin_key)
    WHERE tenant_id IS NULL AND plugin_key IS NOT NULL;
CREATE UNIQUE INDEX IF NOT EXISTS uq_plugin_db_policy_tenant_default
    ON core_meta.plugin_db_policy (tenant_id)
    WHERE tenant_id IS NOT NULL AND plugin_key IS NULL;
CREATE UNIQUE INDEX IF NOT EXISTS uq_plugin_db_policy_tenant
    ON core_meta.plugin_db_policy (tenant_id, plugin_key)
    WHERE tenant_id IS NOT NULL AND plugin_key IS NOT NULL;

-- §3.5 plugin_db_audit (bigserial sequence name: plugin_db_audit_id_seq)
-- S-26 (DES-DB 0.8): action is varchar(64) because the longest action
-- RESTORE_CONTRACT_VIEW_REPROVISION_SKIPPED is 41 characters.
CREATE TABLE IF NOT EXISTS core_meta.plugin_db_audit (
    id bigserial PRIMARY KEY,
    tenant_id uuid NOT NULL,
    plugin_key varchar(100) NOT NULL,
    credential_id uuid,
    generation integer,
    action varchar(64) NOT NULL CHECK (action IN (
        'ISSUE', 'ROTATE', 'REVOKE', 'DENY', 'EXPIRE', 'LEAK_DETECTED',
        'POLICY_VIOLATION', 'MODE_CHANGE', 'VIEW_GRANT', 'VIEW_REVOKE',
        'BACKUP_STARTED', 'BACKUP_COMPLETED', 'BACKUP_VERIFIED', 'BACKUP_FAILED',
        'BACKUP_EXPIRED', 'BACKUP_PROOF_CHECK', 'BACKUP_PROOF_DENIED',
        'BACKUP_PROOF_ATTESTED', 'BACKUP_PROOF_TOKEN_REJECTED',
        'BACKUP_ROLE_ISSUED', 'BACKUP_ROLE_REVOKED',
        'RESTORE_STARTED', 'RESTORE_SUCCEEDED', 'RESTORE_FAILED',
        'RESTORE_DRILL_SUCCEEDED', 'RESTORE_DRILL_FAILED',
        'RESTORE_ROLE_ISSUED', 'RESTORE_ROLE_REVOKED',
        'RESTORE_CONTRACT_VIEW_DROP', 'RESTORE_CONTRACT_VIEW_REPROVISION',
        'RESTORE_CONTRACT_VIEW_REPROVISION_SKIPPED',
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

-- S-26 idempotent upgrade for control planes created from an earlier draft
-- (varchar(40) + the old CHECK, e.g. Wave 1 volumes). Widening varchar(40) to
-- varchar(64) is metadata-only and does not rewrite the table; do not wrap
-- this block in BEGIN/COMMIT because Flyway already runs the migration in a
-- single transaction. Rollback of the width is forward-only once an audit row
-- with a 41-character action exists (DES-DB 0.8 §3.5).
ALTER TABLE core_meta.plugin_db_audit
    DROP CONSTRAINT IF EXISTS plugin_db_audit_action_check;
ALTER TABLE core_meta.plugin_db_audit
    ALTER COLUMN action TYPE varchar(64);
ALTER TABLE core_meta.plugin_db_audit
    ADD CONSTRAINT plugin_db_audit_action_check CHECK (action IN (
        'ISSUE', 'ROTATE', 'REVOKE', 'DENY', 'EXPIRE', 'LEAK_DETECTED',
        'POLICY_VIOLATION', 'MODE_CHANGE', 'VIEW_GRANT', 'VIEW_REVOKE',
        'BACKUP_STARTED', 'BACKUP_COMPLETED', 'BACKUP_VERIFIED', 'BACKUP_FAILED',
        'BACKUP_EXPIRED', 'BACKUP_PROOF_CHECK', 'BACKUP_PROOF_DENIED',
        'BACKUP_PROOF_ATTESTED', 'BACKUP_PROOF_TOKEN_REJECTED',
        'BACKUP_ROLE_ISSUED', 'BACKUP_ROLE_REVOKED',
        'RESTORE_STARTED', 'RESTORE_SUCCEEDED', 'RESTORE_FAILED',
        'RESTORE_DRILL_SUCCEEDED', 'RESTORE_DRILL_FAILED',
        'RESTORE_ROLE_ISSUED', 'RESTORE_ROLE_REVOKED',
        'RESTORE_CONTRACT_VIEW_DROP', 'RESTORE_CONTRACT_VIEW_REPROVISION',
        'RESTORE_CONTRACT_VIEW_REPROVISION_SKIPPED',
        'HEALTH_REPORT', 'HEALTH_STALE',
        'CONTROL_ROLE_USED', 'MIGRATION_ROLE_USED', 'META_ROLE_USED',
        'VERIFIER_ROLE_USED',
        'LOG_SETTINGS_APPLIED', 'LOG_SETTINGS_PENDING', 'PROVISIONER_NOT_READY',
        'PLATFORM_ACCESS'
    ));

CREATE INDEX IF NOT EXISTS idx_plugin_db_audit_tenant_time
    ON core_meta.plugin_db_audit (tenant_id, plugin_key, created_at DESC);
CREATE INDEX IF NOT EXISTS idx_plugin_db_audit_brin
    ON core_meta.plugin_db_audit USING brin (created_at);

-- §3.6 plugin_migration_run
CREATE TABLE IF NOT EXISTS core_meta.plugin_migration_run (
    id uuid PRIMARY KEY DEFAULT gen_random_uuid(),
    tenant_id uuid NOT NULL,
    plugin_key varchar(100) NOT NULL,
    schema_name varchar(63) NOT NULL,
    version varchar(32) NOT NULL,
    direction varchar(8) NOT NULL CHECK (direction IN ('UP', 'DOWN')),
    checksum varchar(80) NOT NULL,
    status varchar(16) NOT NULL
        CHECK (status IN ('STARTED', 'SUCCEEDED', 'FAILED', 'ROLLED_BACK')),
    started_at timestamptz NOT NULL DEFAULT now(),
    finished_at timestamptz,
    execution_ms bigint,
    applied_by varchar(63) NOT NULL,
    backup_ref varchar(255),
    error_code varchar(80),
    error_detail text,
    trace_id varchar(64)
);

CREATE UNIQUE INDEX IF NOT EXISTS uq_plugin_migration_run_success
    ON core_meta.plugin_migration_run (tenant_id, plugin_key, version, direction)
    WHERE status = 'SUCCEEDED';
CREATE INDEX IF NOT EXISTS idx_plugin_migration_run_tenant
    ON core_meta.plugin_migration_run (tenant_id, plugin_key, started_at DESC);

-- §3.7 plugin_cross_plugin_grant
CREATE TABLE IF NOT EXISTS core_meta.plugin_cross_plugin_grant (
    id uuid PRIMARY KEY DEFAULT gen_random_uuid(),
    tenant_id uuid NOT NULL,
    consumer_plugin varchar(100) NOT NULL,
    producer_plugin varchar(100) NOT NULL,
    contract_name varchar(120) NOT NULL,
    contract_version varchar(16) NOT NULL,
    view_name varchar(63) NOT NULL,
    columns jsonb NOT NULL,
    status varchar(16) NOT NULL CHECK (status IN ('ACTIVE', 'REVOKED')),
    granted_at timestamptz NOT NULL DEFAULT now(),
    granted_by varchar(128) NOT NULL,
    revoked_at timestamptz
);

CREATE UNIQUE INDEX IF NOT EXISTS uq_plugin_cross_plugin_grant
    ON core_meta.plugin_cross_plugin_grant
       (tenant_id, consumer_plugin, producer_plugin, contract_name, contract_version);

-- §3.8 plugin_db_backup
CREATE TABLE IF NOT EXISTS core_meta.plugin_db_backup (
    id uuid PRIMARY KEY,
    tenant_id uuid NOT NULL,
    plugin_key varchar(100) NOT NULL,
    schema_name varchar(63) NOT NULL,
    scope varchar(16) NOT NULL DEFAULT 'SCHEMA'
        CHECK (scope IN ('SCHEMA')),
    format varchar(32) NOT NULL DEFAULT 'PG_DUMP_CUSTOM'
        CHECK (format IN ('PG_DUMP_CUSTOM')),
    compression varchar(16) NOT NULL DEFAULT 'ZSTD'
        CHECK (compression IN ('ZSTD', 'GZIP', 'NONE')),
    encryption varchar(32) NOT NULL
        CHECK (encryption IN ('AGE_X25519', 'AES_256_GCM')),
    key_id varchar(128) NOT NULL,
    location_uri varchar(512) NOT NULL,
    backup_role_name varchar(63) NOT NULL,
    role_settings_status varchar(16) NOT NULL DEFAULT 'PENDING_DBA'
        CHECK (role_settings_status IN ('PENDING_DBA', 'APPLIED', 'FAILED')),
    role_settings_applied_at timestamptz,
    artifact_sha256 varchar(64) NOT NULL,
    manifest_sha256 varchar(64),
    artifact_size_bytes bigint NOT NULL CHECK (artifact_size_bytes >= 0),
    storage_etag varchar(256),
    storage_version_id varchar(256),
    artifact_checked_at timestamptz,
    schema_fingerprint varchar(80) NOT NULL,
    table_count integer NOT NULL DEFAULT 0 CHECK (table_count >= 0),
    taken_at timestamptz NOT NULL,
    deadline_at timestamptz NOT NULL,
    retention_days integer NOT NULL DEFAULT 30
        CHECK (retention_days BETWEEN 7 AND 365),
    retention_until timestamptz NOT NULL,
    status varchar(16) NOT NULL
        CHECK (status IN ('REQUESTED', 'RUNNING', 'VERIFIED', 'FAILED', 'EXPIRED', 'RESTORED')),
    verification_method varchar(32)
        CHECK (verification_method IN ('CHECKSUM_RECOMPUTE', 'STORAGE_DIGEST')),
    verified_at timestamptz,
    verified_by varchar(128),
    restore_tested_at timestamptz,
    restore_test_status varchar(16)
        CHECK (restore_test_status IN ('PASS', 'FAIL', 'SKIPPED')),
    created_by varchar(128) NOT NULL,
    created_at timestamptz NOT NULL DEFAULT now(),
    error_code varchar(80),
    trace_id varchar(64),
    -- S-18: DB backstop; Core/service enforces the retention formula.
    CONSTRAINT ck_plugin_db_backup_retention_until
        CHECK (retention_until > taken_at)
);

CREATE INDEX IF NOT EXISTS idx_plugin_db_backup_tenant_time
    ON core_meta.plugin_db_backup (tenant_id, plugin_key, taken_at DESC);
CREATE INDEX IF NOT EXISTS idx_plugin_db_backup_proof
    ON core_meta.plugin_db_backup (tenant_id, plugin_key, schema_name, status, taken_at DESC)
    WHERE status IN ('VERIFIED', 'RESTORED');
CREATE INDEX IF NOT EXISTS idx_plugin_db_backup_retention
    ON core_meta.plugin_db_backup (retention_until)
    WHERE status IN ('VERIFIED', 'RESTORED');

-- §3.9 plugin_db_restore_run
CREATE TABLE IF NOT EXISTS core_meta.plugin_db_restore_run (
    id uuid PRIMARY KEY DEFAULT gen_random_uuid(),
    backup_id uuid NOT NULL REFERENCES core_meta.plugin_db_backup (id) ON DELETE RESTRICT,
    tenant_id uuid NOT NULL,
    plugin_key varchar(100) NOT NULL,
    schema_name varchar(63) NOT NULL,
    mode varchar(8) NOT NULL CHECK (mode IN ('RESTORE', 'DRILL')),
    target_database varchar(128) NOT NULL,
    target_schema varchar(63) NOT NULL,
    restore_role_name varchar(63) NOT NULL,
    role_settings_status varchar(16) NOT NULL DEFAULT 'PENDING_DBA'
        CHECK (role_settings_status IN ('PENDING_DBA', 'APPLIED', 'FAILED')),
    role_settings_applied_at timestamptz,
    status varchar(16) NOT NULL
        CHECK (status IN ('REQUESTED', 'RUNNING', 'SUCCEEDED', 'FAILED', 'ABORTED', 'VERIFIED')),
    requested_at timestamptz NOT NULL DEFAULT now(),
    started_at timestamptz,
    finished_at timestamptz,
    restored_at timestamptz,
    restored_by varchar(63),
    schema_fingerprint_before varchar(80),
    schema_fingerprint_after varchar(80),
    error_code varchar(80),
    trace_id varchar(64),
    requested_by varchar(128) NOT NULL
);

CREATE INDEX IF NOT EXISTS idx_plugin_db_restore_run_backup
    ON core_meta.plugin_db_restore_run (backup_id, requested_at DESC);
CREATE INDEX IF NOT EXISTS idx_plugin_db_restore_run_tenant
    ON core_meta.plugin_db_restore_run (tenant_id, plugin_key, requested_at DESC);

-- §3.10 plugin_db_health
CREATE TABLE IF NOT EXISTS core_meta.plugin_db_health (
    tenant_id uuid NOT NULL,
    plugin_key varchar(100) NOT NULL,
    status varchar(16) NOT NULL
        CHECK (status IN ('UP', 'DEGRADED', 'DOWN', 'UNKNOWN')),
    mode varchar(16) NOT NULL
        CHECK (mode IN ('GATEWAY', 'DIRECT', 'SHADOW_READ')),
    db_reachable boolean,
    pool_active integer,
    pool_max integer,
    last_query_at timestamptz,
    last_error_code varchar(80),
    last_backup_id uuid,
    last_backup_at timestamptz,
    last_backup_status varchar(16),
    backup_age_hours numeric(10, 2),
    last_restore_drill_at timestamptz,
    restore_drill_status varchar(16),
    schema_fingerprint varchar(80),
    source varchar(16) NOT NULL DEFAULT 'PLUGIN'
        CHECK (source IN ('PLUGIN', 'CORE')),
    reported_at timestamptz NOT NULL,
    stale_after timestamptz NOT NULL,
    trace_id varchar(64),
    PRIMARY KEY (tenant_id, plugin_key)
);

-- §3.11 plugin_db_backup_key
CREATE TABLE IF NOT EXISTS core_meta.plugin_db_backup_key (
    key_id varchar(128) PRIMARY KEY,
    tenant_id uuid NOT NULL,
    plugin_key varchar(100) NOT NULL,
    encryption varchar(32) NOT NULL
        CHECK (encryption IN ('AGE_X25519', 'AES_256_GCM')),
    status varchar(16) NOT NULL
        CHECK (status IN ('ACTIVE', 'ROTATED', 'REVOKED')),
    kms_ref varchar(255) NOT NULL,
    key_version integer NOT NULL DEFAULT 1 CHECK (key_version > 0),
    created_at timestamptz NOT NULL DEFAULT now(),
    retired_at timestamptz,
    created_by varchar(128) NOT NULL
);

CREATE INDEX IF NOT EXISTS idx_plugin_db_backup_key_scope
    ON core_meta.plugin_db_backup_key (tenant_id, plugin_key, status);

-- §3.12 plugin_db_backup_attestation
CREATE TABLE IF NOT EXISTS core_meta.plugin_db_backup_attestation (
    id uuid PRIMARY KEY DEFAULT gen_random_uuid(),
    token_hash char(64) NOT NULL UNIQUE,
    backup_id uuid NOT NULL
        REFERENCES core_meta.plugin_db_backup (id) ON DELETE CASCADE,
    tenant_id uuid NOT NULL,
    plugin_key varchar(100) NOT NULL,
    schema_name varchar(63) NOT NULL,
    operation varchar(32) NOT NULL
        CHECK (operation IN ('DROP_SCHEMA', 'ALTER_SCHEMA', 'UNINSTALL', 'MIGRATION_DESTRUCTIVE')),
    artifact_sha256 char(64) NOT NULL,
    artifact_size_bytes bigint NOT NULL CHECK (artifact_size_bytes >= 0),
    location_uri varchar(512) NOT NULL,
    key_id varchar(128) NOT NULL,
    storage_etag varchar(256),
    storage_version_id varchar(256),
    schema_fingerprint varchar(80) NOT NULL,
    verification_method varchar(32) NOT NULL
        CHECK (verification_method IN ('STORAGE_HEAD_SHA256', 'STORAGE_DIGEST_HEAD')),
    checked_at timestamptz NOT NULL,
    issued_at timestamptz NOT NULL DEFAULT now(),
    expires_at timestamptz NOT NULL,
    consumed_at timestamptz,
    consumed_by varchar(128),
    issued_by varchar(128) NOT NULL,
    trace_id varchar(64),
    CONSTRAINT ck_plugin_db_backup_attestation_ttl
        CHECK (expires_at > issued_at)
);

CREATE INDEX IF NOT EXISTS idx_plugin_db_backup_attestation_expiry
    ON core_meta.plugin_db_backup_attestation (expires_at)
    WHERE consumed_at IS NULL;
CREATE INDEX IF NOT EXISTS idx_plugin_db_backup_attestation_backup
    ON core_meta.plugin_db_backup_attestation (backup_id, issued_at DESC);

-- ---------------------------------------------------------------------
-- 3. Functions (§4)
-- ---------------------------------------------------------------------

-- §4.1 public.op_plugin_tenant()
CREATE OR REPLACE FUNCTION public.op_plugin_tenant()
RETURNS uuid
LANGUAGE sql
STABLE
SECURITY DEFINER
SET search_path = pg_catalog, core_meta
AS $$
    SELECT b.tenant_id
      FROM core_meta.plugin_db_role_binding b
     WHERE b.role_name = session_user::text
       AND b.status = 'ACTIVE'
       AND (b.valid_until IS NULL OR b.valid_until > now())
$$;

-- §4.2 core_meta.enforce_tenant_column() (defense-in-depth trigger function)
CREATE OR REPLACE FUNCTION core_meta.enforce_tenant_column()
RETURNS trigger
LANGUAGE plpgsql
SECURITY INVOKER
SET search_path = pg_catalog, public, core_meta
AS $$
DECLARE
    expected uuid;
BEGIN
    IF pg_has_role(session_user, 'openerp_migrator', 'MEMBER') THEN
        RETURN NEW;
    END IF;

    expected := public.op_plugin_tenant();
    IF expected IS NULL OR NEW.tenant_id IS DISTINCT FROM expected THEN
        RAISE EXCEPTION 'PLUGIN_DB_TENANT_COLUMN_MISMATCH' USING ERRCODE = '42501';
    END IF;
    RETURN NEW;
END;
$$;

-- §4.3 core_meta.op_schema_fingerprint(text)
CREATE OR REPLACE FUNCTION core_meta.op_schema_fingerprint(p_schema text)
RETURNS text
LANGUAGE sql
STABLE
SECURITY DEFINER
SET search_path = pg_catalog, core_meta
AS $$
    SELECT encode(
               sha256(convert_to(
                   coalesce(string_agg(
                       c.relname || ':' || a.attname || ':' ||
                       format_type(a.atttypid, a.atttypmod) || ':' || a.attnotnull::text,
                       '|' ORDER BY c.relname, a.attnum),
                   ''),
                   'UTF8')),
               'hex')
      FROM pg_class c
      JOIN pg_namespace n ON n.oid = c.relnamespace
      JOIN pg_attribute a ON a.attrelid = c.oid
                         AND a.attnum > 0
                         AND NOT a.attisdropped
     WHERE n.nspname = p_schema
       AND c.relkind IN ('r', 'p', 'S')
       AND c.relname <> 'plugin_schema_history'
$$;

-- §4.4 core_meta.op_assert_backup_proof(uuid, text, text, text, text)
CREATE OR REPLACE FUNCTION core_meta.op_assert_backup_proof(
    p_tenant uuid,
    p_plugin text,
    p_schema text,
    p_operation text,
    p_proof_token text
)
RETURNS uuid
LANGUAGE plpgsql
SECURITY DEFINER
SET search_path = pg_catalog, core_meta
AS $$
DECLARE
    v_att record;
    v_backup record;
    v_max_age integer := 24;
    v_restore_window integer := 7;
    v_token_hash text;
BEGIN
    SELECT coalesce(p.backup_proof_max_age_hours, v_max_age),
           coalesce(p.restore_window_days, v_restore_window)
      INTO v_max_age, v_restore_window
      FROM core_meta.plugin_db_policy p
     WHERE (p.tenant_id = p_tenant AND p.plugin_key = p_plugin)
        OR (p.tenant_id = p_tenant AND p.plugin_key IS NULL)
        OR (p.tenant_id IS NULL AND p.plugin_key = p_plugin)
        OR (p.tenant_id IS NULL AND p.plugin_key IS NULL)
     ORDER BY (p.tenant_id IS NOT NULL) DESC, (p.plugin_key IS NOT NULL) DESC
     LIMIT 1;
    IF NOT FOUND THEN
        v_max_age := 24;
        v_restore_window := 7;
    END IF;

    -- M-07: an attestation issued by the verifier is mandatory; backup
    -- metadata alone is never sufficient.
    v_token_hash := encode(sha256(convert_to(coalesce(p_proof_token, ''), 'UTF8')), 'hex');
    SELECT * INTO v_att
      FROM core_meta.plugin_db_backup_attestation a
     WHERE a.token_hash = v_token_hash
     FOR UPDATE;

    IF NOT FOUND THEN
        RAISE EXCEPTION 'PLUGIN_DB_BACKUP_PROOF_TOKEN_REQUIRED'
            USING ERRCODE = 'P0001',
                  DETAIL = format('operation=%s tenant=%s plugin=%s schema=%s',
                                  p_operation, p_tenant, p_plugin, p_schema);
    END IF;
    IF v_att.consumed_at IS NOT NULL THEN
        RAISE EXCEPTION 'PLUGIN_DB_BACKUP_PROOF_TOKEN_CONSUMED'
            USING ERRCODE = 'P0001', DETAIL = format('attestation_id=%s', v_att.id);
    END IF;
    IF v_att.expires_at <= now() THEN
        RAISE EXCEPTION 'PLUGIN_DB_BACKUP_PROOF_TOKEN_EXPIRED'
            USING ERRCODE = 'P0001',
                  DETAIL = format('attestation_id=%s expires_at=%s', v_att.id, v_att.expires_at);
    END IF;
    IF v_att.tenant_id IS DISTINCT FROM p_tenant
       OR v_att.plugin_key IS DISTINCT FROM p_plugin
       OR v_att.schema_name IS DISTINCT FROM p_schema
       OR v_att.operation IS DISTINCT FROM p_operation THEN
        RAISE EXCEPTION 'PLUGIN_DB_BACKUP_PROOF_TOKEN_MISMATCH'
            USING ERRCODE = 'P0001', DETAIL = format('attestation_id=%s', v_att.id);
    END IF;

    SELECT * INTO v_backup
      FROM core_meta.plugin_db_backup b
     WHERE b.id = v_att.backup_id;

    IF NOT FOUND OR v_backup.status NOT IN ('VERIFIED', 'RESTORED') THEN
        RAISE EXCEPTION 'PLUGIN_DB_BACKUP_PROOF_UNVERIFIABLE'
            USING ERRCODE = 'P0001',
                  DETAIL = format('attestation_id=%s backup_id=%s', v_att.id, v_att.backup_id);
    END IF;
    IF v_backup.tenant_id IS DISTINCT FROM p_tenant
       OR v_backup.plugin_key IS DISTINCT FROM p_plugin
       OR v_backup.schema_name IS DISTINCT FROM p_schema THEN
        RAISE EXCEPTION 'PLUGIN_DB_BACKUP_PROOF_MISMATCH'
            USING ERRCODE = 'P0001', DETAIL = format('backup_id=%s', v_backup.id);
    END IF;
    -- Mutating backup metadata after attestation must invalidate the proof.
    IF v_backup.artifact_sha256 IS DISTINCT FROM v_att.artifact_sha256
       OR v_backup.artifact_size_bytes IS DISTINCT FROM v_att.artifact_size_bytes
       OR v_backup.location_uri IS DISTINCT FROM v_att.location_uri
       OR v_backup.key_id IS DISTINCT FROM v_att.key_id THEN
        RAISE EXCEPTION 'PLUGIN_DB_BACKUP_PROOF_CHECKSUM_MISMATCH'
            USING ERRCODE = 'P0001', DETAIL = format('backup_id=%s', v_backup.id);
    END IF;
    IF v_backup.artifact_sha256 !~ '^[0-9a-f]{64}$'
       OR v_backup.verified_at IS NULL
       OR v_backup.verification_method IS NULL THEN
        RAISE EXCEPTION 'PLUGIN_DB_BACKUP_PROOF_UNVERIFIABLE'
            USING ERRCODE = 'P0001', DETAIL = format('backup_id=%s', v_backup.id);
    END IF;
    -- M-07: key must still be ACTIVE for this tenant/plugin at gate time.
    IF NOT EXISTS (
        SELECT 1
          FROM core_meta.plugin_db_backup_key k
         WHERE k.key_id = v_backup.key_id
           AND k.tenant_id = p_tenant
           AND k.plugin_key = p_plugin
           AND k.status = 'ACTIVE'
    ) THEN
        RAISE EXCEPTION 'PLUGIN_DB_BACKUP_PROOF_UNVERIFIABLE'
            USING ERRCODE = 'P0001',
                  DETAIL = format('backup_id=%s key_id=%s not_active', v_backup.id, v_backup.key_id);
    END IF;
    IF v_backup.taken_at < now() - make_interval(hours => v_max_age) THEN
        RAISE EXCEPTION 'PLUGIN_DB_BACKUP_PROOF_STALE'
            USING ERRCODE = 'P0001', DETAIL = format('backup_id=%s', v_backup.id);
    END IF;
    IF v_backup.taken_at > now() + interval '5 minutes' THEN
        RAISE EXCEPTION 'PLUGIN_DB_BACKUP_PROOF_UNVERIFIABLE'
            USING ERRCODE = 'P0001', DETAIL = format('backup_id=%s future_taken_at', v_backup.id);
    END IF;
    IF v_backup.retention_until <= now() + make_interval(days => v_restore_window) THEN
        RAISE EXCEPTION 'PLUGIN_DB_BACKUP_PROOF_EXPIRED'
            USING ERRCODE = 'P0001', DETAIL = format('backup_id=%s', v_backup.id);
    END IF;
    IF v_backup.schema_fingerprint IS DISTINCT FROM v_att.schema_fingerprint
       OR v_backup.schema_fingerprint IS DISTINCT FROM
          core_meta.op_schema_fingerprint(p_schema) THEN
        RAISE EXCEPTION 'PLUGIN_DB_BACKUP_PROOF_MISMATCH'
            USING ERRCODE = 'P0001', DETAIL = format('backup_id=%s', v_backup.id);
    END IF;

    UPDATE core_meta.plugin_db_backup_attestation
       SET consumed_at = now(), consumed_by = session_user::text
     WHERE id = v_att.id;

    RETURN v_backup.id;
END;
$$;

-- §4.5 core_meta.op_issue_backup_proof_attestation(...)
CREATE OR REPLACE FUNCTION core_meta.op_issue_backup_proof_attestation(
    p_backup_id uuid,
    p_operation text,
    p_token_hash text,
    p_storage_etag text,
    p_storage_version_id text,
    p_verification_method text,
    p_checked_at timestamptz,
    p_ttl_seconds integer,
    p_issued_by text,
    p_trace_id text
)
RETURNS uuid
LANGUAGE plpgsql
SECURITY DEFINER
SET search_path = pg_catalog, core_meta
AS $$
DECLARE
    v_backup record;
    v_max_age integer := 24;
    v_restore_window integer := 7;
    v_att_id uuid;
BEGIN
    IF p_token_hash IS NULL OR p_token_hash !~ '^[0-9a-f]{64}$' THEN
        RAISE EXCEPTION 'PLUGIN_DB_BACKUP_PROOF_TOKEN_INVALID' USING ERRCODE = 'P0001';
    END IF;
    IF p_ttl_seconds IS NULL OR p_ttl_seconds NOT BETWEEN 60 AND 900 THEN
        RAISE EXCEPTION 'PLUGIN_DB_BACKUP_PROOF_TOKEN_INVALID'
            USING ERRCODE = 'P0001', DETAIL = 'ttl_seconds out of range';
    END IF;
    IF p_operation IS NULL
       OR p_operation NOT IN ('DROP_SCHEMA', 'ALTER_SCHEMA', 'UNINSTALL',
                              'MIGRATION_DESTRUCTIVE') THEN
        RAISE EXCEPTION 'PLUGIN_DB_BACKUP_PROOF_TOKEN_INVALID'
            USING ERRCODE = 'P0001', DETAIL = 'operation invalid';
    END IF;
    IF p_verification_method IS NULL
       OR p_verification_method NOT IN ('STORAGE_HEAD_SHA256', 'STORAGE_DIGEST_HEAD') THEN
        RAISE EXCEPTION 'PLUGIN_DB_BACKUP_PROOF_TOKEN_INVALID'
            USING ERRCODE = 'P0001', DETAIL = 'verification_method invalid';
    END IF;
    IF p_checked_at IS NULL
       OR p_checked_at < now() - interval '5 minutes'
       OR p_checked_at > now() + interval '1 minute' THEN
        RAISE EXCEPTION 'PLUGIN_DB_BACKUP_PROOF_UNVERIFIABLE'
            USING ERRCODE = 'P0001', DETAIL = 'storage check timestamp invalid';
    END IF;

    SELECT * INTO v_backup
      FROM core_meta.plugin_db_backup b
     WHERE b.id = p_backup_id;
    IF NOT FOUND THEN
        RAISE EXCEPTION 'PLUGIN_DB_BACKUP_PROOF_UNVERIFIABLE'
            USING ERRCODE = 'P0001', DETAIL = format('backup_id=%s missing', p_backup_id);
    END IF;

    SELECT coalesce(p.backup_proof_max_age_hours, v_max_age),
           coalesce(p.restore_window_days, v_restore_window)
      INTO v_max_age, v_restore_window
      FROM core_meta.plugin_db_policy p
     WHERE (p.tenant_id = v_backup.tenant_id AND p.plugin_key = v_backup.plugin_key)
        OR (p.tenant_id = v_backup.tenant_id AND p.plugin_key IS NULL)
        OR (p.tenant_id IS NULL AND p.plugin_key = v_backup.plugin_key)
        OR (p.tenant_id IS NULL AND p.plugin_key IS NULL)
     ORDER BY (p.tenant_id IS NOT NULL) DESC, (p.plugin_key IS NOT NULL) DESC
     LIMIT 1;
    IF NOT FOUND THEN
        v_max_age := 24;
        v_restore_window := 7;
    END IF;

    IF v_backup.status NOT IN ('VERIFIED', 'RESTORED') THEN
        RAISE EXCEPTION 'PLUGIN_DB_BACKUP_PROOF_UNVERIFIABLE'
            USING ERRCODE = 'P0001', DETAIL = format('backup_id=%s not_verified', p_backup_id);
    END IF;
    IF v_backup.taken_at < now() - make_interval(hours => v_max_age)
       OR v_backup.taken_at > now() + interval '5 minutes' THEN
        RAISE EXCEPTION 'PLUGIN_DB_BACKUP_PROOF_STALE'
            USING ERRCODE = 'P0001', DETAIL = format('backup_id=%s', p_backup_id);
    END IF;
    IF v_backup.retention_until <= now() + make_interval(days => v_restore_window) THEN
        RAISE EXCEPTION 'PLUGIN_DB_BACKUP_PROOF_EXPIRED'
            USING ERRCODE = 'P0001', DETAIL = format('backup_id=%s', p_backup_id);
    END IF;
    IF v_backup.schema_fingerprint IS DISTINCT FROM
       core_meta.op_schema_fingerprint(v_backup.schema_name) THEN
        RAISE EXCEPTION 'PLUGIN_DB_BACKUP_PROOF_MISMATCH'
            USING ERRCODE = 'P0001', DETAIL = format('backup_id=%s', p_backup_id);
    END IF;
    IF NOT EXISTS (
        SELECT 1
          FROM core_meta.plugin_db_backup_key k
         WHERE k.key_id = v_backup.key_id
           AND k.tenant_id = v_backup.tenant_id
           AND k.plugin_key = v_backup.plugin_key
           AND k.status = 'ACTIVE'
    ) THEN
        RAISE EXCEPTION 'PLUGIN_DB_BACKUP_PROOF_UNVERIFIABLE'
            USING ERRCODE = 'P0001', DETAIL = format('backup_id=%s key not active', p_backup_id);
    END IF;

    INSERT INTO core_meta.plugin_db_backup_attestation (
        token_hash, backup_id, tenant_id, plugin_key, schema_name, operation,
        artifact_sha256, artifact_size_bytes, location_uri, key_id,
        storage_etag, storage_version_id, schema_fingerprint,
        verification_method, checked_at, expires_at, issued_by, trace_id
    ) VALUES (
        p_token_hash, v_backup.id, v_backup.tenant_id, v_backup.plugin_key,
        v_backup.schema_name, p_operation, v_backup.artifact_sha256,
        v_backup.artifact_size_bytes, v_backup.location_uri, v_backup.key_id,
        p_storage_etag, p_storage_version_id, v_backup.schema_fingerprint,
        p_verification_method, p_checked_at,
        now() + make_interval(secs => p_ttl_seconds), p_issued_by, p_trace_id
    ) RETURNING id INTO v_att_id;

    INSERT INTO core_meta.plugin_db_audit
        (tenant_id, plugin_key, action, actor, trace_id, detail)
    VALUES
        (v_backup.tenant_id, v_backup.plugin_key, 'BACKUP_PROOF_ATTESTED',
         session_user::text, p_trace_id,
         jsonb_build_object('backup_id', v_backup.id,
                            'attestation_id', v_att_id,
                            'operation', p_operation,
                            'verification_method', p_verification_method));
    RETURN v_att_id;
END;
$$;

-- ---------------------------------------------------------------------
-- 4. Ownership (§5.1)
-- ---------------------------------------------------------------------
ALTER SCHEMA core_meta OWNER TO openerp_meta;
ALTER SCHEMA core_read OWNER TO openerp_meta;

ALTER TABLE core_meta.plugin_db_credential OWNER TO openerp_meta;
ALTER TABLE core_meta.plugin_db_secret OWNER TO openerp_meta;
ALTER TABLE core_meta.plugin_db_role_binding OWNER TO openerp_meta;
ALTER TABLE core_meta.plugin_db_policy OWNER TO openerp_meta;
ALTER TABLE core_meta.plugin_db_audit OWNER TO openerp_meta;
ALTER TABLE core_meta.plugin_migration_run OWNER TO openerp_meta;
ALTER TABLE core_meta.plugin_cross_plugin_grant OWNER TO openerp_meta;
ALTER TABLE core_meta.plugin_db_backup OWNER TO openerp_meta;
ALTER TABLE core_meta.plugin_db_restore_run OWNER TO openerp_meta;
ALTER TABLE core_meta.plugin_db_health OWNER TO openerp_meta;
ALTER TABLE core_meta.plugin_db_backup_key OWNER TO openerp_meta;
ALTER TABLE core_meta.plugin_db_backup_attestation OWNER TO openerp_meta;
ALTER SEQUENCE core_meta.plugin_db_audit_id_seq OWNER TO openerp_meta;

-- The public function must be owned by openerp_meta (security definer owner).
-- PostgreSQL requires the new owner to have CREATE on the containing schema,
-- so grant it only for the ownership change and revoke immediately.
GRANT USAGE ON SCHEMA public TO openerp_meta;
GRANT CREATE ON SCHEMA public TO openerp_meta;
ALTER FUNCTION public.op_plugin_tenant() OWNER TO openerp_meta;
REVOKE CREATE ON SCHEMA public FROM openerp_meta;

ALTER FUNCTION core_meta.enforce_tenant_column() OWNER TO openerp_meta;
ALTER FUNCTION core_meta.op_schema_fingerprint(text) OWNER TO openerp_meta;
ALTER FUNCTION core_meta.op_assert_backup_proof(uuid, text, text, text, text)
    OWNER TO openerp_meta;
ALTER FUNCTION core_meta.op_issue_backup_proof_attestation(
    uuid, text, text, text, text, text, timestamptz, integer, text, text
) OWNER TO openerp_meta;

-- ---------------------------------------------------------------------
-- 5. Least-privilege grants (§5.5)
-- ---------------------------------------------------------------------
-- PostgreSQL grants EXECUTE on new functions to PUBLIC by default. Every
-- security-definer function must be revoked before the explicit grants.
REVOKE ALL ON FUNCTION public.op_plugin_tenant() FROM PUBLIC;
REVOKE ALL ON FUNCTION core_meta.enforce_tenant_column() FROM PUBLIC;
REVOKE ALL ON FUNCTION core_meta.op_schema_fingerprint(text) FROM PUBLIC;
REVOKE ALL ON FUNCTION core_meta.op_assert_backup_proof(uuid, text, text, text, text)
    FROM PUBLIC;
REVOKE ALL ON FUNCTION core_meta.op_issue_backup_proof_attestation(
    uuid, text, text, text, text, text, timestamptz, integer, text, text
) FROM PUBLIC;

-- openerp_control needs schema USAGE to invoke the fingerprint/proof-gate
-- functions granted below; it receives no table privileges.
GRANT USAGE ON SCHEMA core_meta
    TO openerp_app, openerp_migrator, openerp_verifier, openerp_control;

-- openerp_app: control-plane DML for its own tenant; audit append-only.
GRANT SELECT, INSERT, UPDATE, DELETE
    ON core_meta.plugin_db_credential,
       core_meta.plugin_db_secret,
       core_meta.plugin_db_role_binding,
       core_meta.plugin_db_policy,
       core_meta.plugin_cross_plugin_grant,
       core_meta.plugin_migration_run,
       core_meta.plugin_db_backup,
       core_meta.plugin_db_restore_run,
       core_meta.plugin_db_health,
       core_meta.plugin_db_backup_key
    TO openerp_app;
GRANT SELECT ON core_meta.plugin_db_backup_attestation TO openerp_app;
GRANT SELECT, INSERT ON core_meta.plugin_db_audit TO openerp_app;

-- M-04 / S-23: every role that inserts into plugin_db_audit needs the sequence.
GRANT USAGE, SELECT ON SEQUENCE core_meta.plugin_db_audit_id_seq
    TO openerp_app, openerp_migrator, openerp_verifier;

-- openerp_migrator: migration ledger, cross-plugin grants and denial audit.
GRANT INSERT, SELECT ON core_meta.plugin_migration_run TO openerp_migrator;
GRANT SELECT, INSERT, UPDATE ON core_meta.plugin_cross_plugin_grant TO openerp_migrator;
GRANT SELECT ON core_meta.plugin_db_backup,
                 core_meta.plugin_db_restore_run
    TO openerp_migrator;
GRANT INSERT, SELECT ON core_meta.plugin_db_audit TO openerp_migrator;

-- M-07 / S-23: verifier reads proof metadata, writes VERIFIER_ROLE_USED
-- directly (sequence + RLS policy below) and issues attestations only through
-- the SECURITY DEFINER function.
GRANT SELECT ON core_meta.plugin_db_backup,
                 core_meta.plugin_db_policy,
                 core_meta.plugin_db_backup_key
    TO openerp_verifier;
GRANT INSERT, SELECT ON core_meta.plugin_db_audit TO openerp_verifier;

-- Function execution.
GRANT EXECUTE ON FUNCTION core_meta.op_schema_fingerprint(text)
    TO openerp_app, openerp_migrator, openerp_control;
GRANT EXECUTE ON FUNCTION core_meta.op_assert_backup_proof(uuid, text, text, text, text)
    TO openerp_app, openerp_migrator, openerp_control;
GRANT EXECUTE ON FUNCTION core_meta.op_issue_backup_proof_attestation(
    uuid, text, text, text, text, text, timestamptz, integer, text, text
) TO openerp_verifier;

-- openerp_platform may not exist on older deployments; grant conditionally.
DO $$
BEGIN
    IF EXISTS (SELECT 1 FROM pg_roles WHERE rolname = 'openerp_platform') THEN
        GRANT USAGE ON SCHEMA core_meta TO openerp_platform;
        GRANT SELECT ON core_meta.plugin_db_credential,
                         core_meta.plugin_db_role_binding,
                         core_meta.plugin_db_audit,
                         core_meta.plugin_cross_plugin_grant,
                         core_meta.plugin_migration_run,
                         core_meta.plugin_db_backup,
                         core_meta.plugin_db_restore_run,
                         core_meta.plugin_db_health
            TO openerp_platform;
        GRANT SELECT, INSERT, UPDATE ON core_meta.plugin_db_policy TO openerp_platform;
    END IF;
END
$$;

REVOKE ALL ON SCHEMA core_meta FROM PUBLIC;

-- ---------------------------------------------------------------------
-- 6. Row-level security (§8)
-- ---------------------------------------------------------------------
ALTER TABLE core_meta.plugin_db_credential ENABLE ROW LEVEL SECURITY;
ALTER TABLE core_meta.plugin_db_credential FORCE ROW LEVEL SECURITY;
ALTER TABLE core_meta.plugin_db_secret ENABLE ROW LEVEL SECURITY;
ALTER TABLE core_meta.plugin_db_secret FORCE ROW LEVEL SECURITY;
ALTER TABLE core_meta.plugin_db_role_binding ENABLE ROW LEVEL SECURITY;
ALTER TABLE core_meta.plugin_db_role_binding FORCE ROW LEVEL SECURITY;
ALTER TABLE core_meta.plugin_db_policy ENABLE ROW LEVEL SECURITY;
ALTER TABLE core_meta.plugin_db_policy FORCE ROW LEVEL SECURITY;
ALTER TABLE core_meta.plugin_db_audit ENABLE ROW LEVEL SECURITY;
ALTER TABLE core_meta.plugin_db_audit FORCE ROW LEVEL SECURITY;
ALTER TABLE core_meta.plugin_migration_run ENABLE ROW LEVEL SECURITY;
ALTER TABLE core_meta.plugin_migration_run FORCE ROW LEVEL SECURITY;
ALTER TABLE core_meta.plugin_cross_plugin_grant ENABLE ROW LEVEL SECURITY;
ALTER TABLE core_meta.plugin_cross_plugin_grant FORCE ROW LEVEL SECURITY;
ALTER TABLE core_meta.plugin_db_backup ENABLE ROW LEVEL SECURITY;
ALTER TABLE core_meta.plugin_db_backup FORCE ROW LEVEL SECURITY;
ALTER TABLE core_meta.plugin_db_restore_run ENABLE ROW LEVEL SECURITY;
ALTER TABLE core_meta.plugin_db_restore_run FORCE ROW LEVEL SECURITY;
ALTER TABLE core_meta.plugin_db_health ENABLE ROW LEVEL SECURITY;
ALTER TABLE core_meta.plugin_db_health FORCE ROW LEVEL SECURITY;
ALTER TABLE core_meta.plugin_db_backup_key ENABLE ROW LEVEL SECURITY;
ALTER TABLE core_meta.plugin_db_backup_key FORCE ROW LEVEL SECURITY;
ALTER TABLE core_meta.plugin_db_backup_attestation ENABLE ROW LEVEL SECURITY;
ALTER TABLE core_meta.plugin_db_backup_attestation FORCE ROW LEVEL SECURITY;

-- 6.1 openerp_meta (owner, NOBYPASSRLS + FORCE RLS => needs explicit policy)
DROP POLICY IF EXISTS pol_plugin_db_credential_meta ON core_meta.plugin_db_credential;
CREATE POLICY pol_plugin_db_credential_meta ON core_meta.plugin_db_credential
    FOR ALL TO openerp_meta USING (true) WITH CHECK (true);
DROP POLICY IF EXISTS pol_plugin_db_secret_meta ON core_meta.plugin_db_secret;
CREATE POLICY pol_plugin_db_secret_meta ON core_meta.plugin_db_secret
    FOR ALL TO openerp_meta USING (true) WITH CHECK (true);
DROP POLICY IF EXISTS pol_plugin_db_role_binding_meta ON core_meta.plugin_db_role_binding;
CREATE POLICY pol_plugin_db_role_binding_meta ON core_meta.plugin_db_role_binding
    FOR ALL TO openerp_meta USING (true) WITH CHECK (true);
DROP POLICY IF EXISTS pol_plugin_db_policy_meta ON core_meta.plugin_db_policy;
CREATE POLICY pol_plugin_db_policy_meta ON core_meta.plugin_db_policy
    FOR ALL TO openerp_meta USING (true) WITH CHECK (true);
DROP POLICY IF EXISTS pol_plugin_db_audit_meta ON core_meta.plugin_db_audit;
CREATE POLICY pol_plugin_db_audit_meta ON core_meta.plugin_db_audit
    FOR ALL TO openerp_meta USING (true) WITH CHECK (true);
DROP POLICY IF EXISTS pol_plugin_migration_run_meta ON core_meta.plugin_migration_run;
CREATE POLICY pol_plugin_migration_run_meta ON core_meta.plugin_migration_run
    FOR ALL TO openerp_meta USING (true) WITH CHECK (true);
DROP POLICY IF EXISTS pol_plugin_cross_plugin_grant_meta ON core_meta.plugin_cross_plugin_grant;
CREATE POLICY pol_plugin_cross_plugin_grant_meta ON core_meta.plugin_cross_plugin_grant
    FOR ALL TO openerp_meta USING (true) WITH CHECK (true);
DROP POLICY IF EXISTS pol_plugin_db_backup_meta ON core_meta.plugin_db_backup;
CREATE POLICY pol_plugin_db_backup_meta ON core_meta.plugin_db_backup
    FOR ALL TO openerp_meta USING (true) WITH CHECK (true);
DROP POLICY IF EXISTS pol_plugin_db_restore_run_meta ON core_meta.plugin_db_restore_run;
CREATE POLICY pol_plugin_db_restore_run_meta ON core_meta.plugin_db_restore_run
    FOR ALL TO openerp_meta USING (true) WITH CHECK (true);
DROP POLICY IF EXISTS pol_plugin_db_health_meta ON core_meta.plugin_db_health;
CREATE POLICY pol_plugin_db_health_meta ON core_meta.plugin_db_health
    FOR ALL TO openerp_meta USING (true) WITH CHECK (true);
DROP POLICY IF EXISTS pol_plugin_db_backup_key_meta ON core_meta.plugin_db_backup_key;
CREATE POLICY pol_plugin_db_backup_key_meta ON core_meta.plugin_db_backup_key
    FOR ALL TO openerp_meta USING (true) WITH CHECK (true);
DROP POLICY IF EXISTS pol_plugin_db_backup_attestation_meta ON core_meta.plugin_db_backup_attestation;
CREATE POLICY pol_plugin_db_backup_attestation_meta ON core_meta.plugin_db_backup_attestation
    FOR ALL TO openerp_meta USING (true) WITH CHECK (true);

-- 6.2 openerp_app tenant policies (tenant_id from validated GUC only)
DROP POLICY IF EXISTS pol_plugin_db_credential_app ON core_meta.plugin_db_credential;
CREATE POLICY pol_plugin_db_credential_app ON core_meta.plugin_db_credential
    FOR ALL TO openerp_app
    USING (tenant_id = public.op_current_tenant())
    WITH CHECK (tenant_id = public.op_current_tenant());
DROP POLICY IF EXISTS pol_plugin_db_secret_app ON core_meta.plugin_db_secret;
CREATE POLICY pol_plugin_db_secret_app ON core_meta.plugin_db_secret
    FOR ALL TO openerp_app
    USING (tenant_id = public.op_current_tenant())
    WITH CHECK (tenant_id = public.op_current_tenant());
DROP POLICY IF EXISTS pol_plugin_db_role_binding_app ON core_meta.plugin_db_role_binding;
CREATE POLICY pol_plugin_db_role_binding_app ON core_meta.plugin_db_role_binding
    FOR ALL TO openerp_app
    USING (tenant_id = public.op_current_tenant())
    WITH CHECK (tenant_id = public.op_current_tenant());
-- Policy: read includes the global default; writes are tenant-only.
DROP POLICY IF EXISTS pol_plugin_db_policy_app_read ON core_meta.plugin_db_policy;
CREATE POLICY pol_plugin_db_policy_app_read ON core_meta.plugin_db_policy
    FOR SELECT TO openerp_app
    USING (tenant_id = public.op_current_tenant() OR tenant_id IS NULL);
DROP POLICY IF EXISTS pol_plugin_db_policy_app_write ON core_meta.plugin_db_policy;
CREATE POLICY pol_plugin_db_policy_app_write ON core_meta.plugin_db_policy
    FOR ALL TO openerp_app
    USING (tenant_id = public.op_current_tenant())
    WITH CHECK (tenant_id = public.op_current_tenant());
DROP POLICY IF EXISTS pol_plugin_db_audit_app ON core_meta.plugin_db_audit;
CREATE POLICY pol_plugin_db_audit_app ON core_meta.plugin_db_audit
    FOR ALL TO openerp_app
    USING (tenant_id = public.op_current_tenant())
    WITH CHECK (tenant_id = public.op_current_tenant());
DROP POLICY IF EXISTS pol_plugin_migration_run_app ON core_meta.plugin_migration_run;
CREATE POLICY pol_plugin_migration_run_app ON core_meta.plugin_migration_run
    FOR ALL TO openerp_app
    USING (tenant_id = public.op_current_tenant())
    WITH CHECK (tenant_id = public.op_current_tenant());
DROP POLICY IF EXISTS pol_plugin_cross_plugin_grant_app ON core_meta.plugin_cross_plugin_grant;
CREATE POLICY pol_plugin_cross_plugin_grant_app ON core_meta.plugin_cross_plugin_grant
    FOR ALL TO openerp_app
    USING (tenant_id = public.op_current_tenant())
    WITH CHECK (tenant_id = public.op_current_tenant());
DROP POLICY IF EXISTS pol_plugin_db_backup_app ON core_meta.plugin_db_backup;
CREATE POLICY pol_plugin_db_backup_app ON core_meta.plugin_db_backup
    FOR ALL TO openerp_app
    USING (tenant_id = public.op_current_tenant())
    WITH CHECK (tenant_id = public.op_current_tenant());
DROP POLICY IF EXISTS pol_plugin_db_restore_run_app ON core_meta.plugin_db_restore_run;
CREATE POLICY pol_plugin_db_restore_run_app ON core_meta.plugin_db_restore_run
    FOR ALL TO openerp_app
    USING (tenant_id = public.op_current_tenant())
    WITH CHECK (tenant_id = public.op_current_tenant());
DROP POLICY IF EXISTS pol_plugin_db_health_app ON core_meta.plugin_db_health;
CREATE POLICY pol_plugin_db_health_app ON core_meta.plugin_db_health
    FOR ALL TO openerp_app
    USING (tenant_id = public.op_current_tenant())
    WITH CHECK (tenant_id = public.op_current_tenant());
DROP POLICY IF EXISTS pol_plugin_db_backup_key_app ON core_meta.plugin_db_backup_key;
CREATE POLICY pol_plugin_db_backup_key_app ON core_meta.plugin_db_backup_key
    FOR ALL TO openerp_app
    USING (tenant_id = public.op_current_tenant())
    WITH CHECK (tenant_id = public.op_current_tenant());
DROP POLICY IF EXISTS pol_plugin_db_backup_attestation_app ON core_meta.plugin_db_backup_attestation;
CREATE POLICY pol_plugin_db_backup_attestation_app ON core_meta.plugin_db_backup_attestation
    FOR SELECT TO openerp_app
    USING (tenant_id = public.op_current_tenant());

-- 6.3 openerp_migrator (migration/provisioning, cross-tenant by design)
DROP POLICY IF EXISTS pol_plugin_db_audit_migrator_insert ON core_meta.plugin_db_audit;
CREATE POLICY pol_plugin_db_audit_migrator_insert ON core_meta.plugin_db_audit
    FOR INSERT TO openerp_migrator WITH CHECK (true);
DROP POLICY IF EXISTS pol_plugin_db_audit_migrator_select ON core_meta.plugin_db_audit;
CREATE POLICY pol_plugin_db_audit_migrator_select ON core_meta.plugin_db_audit
    FOR SELECT TO openerp_migrator USING (true);
DROP POLICY IF EXISTS pol_plugin_migration_run_migrator ON core_meta.plugin_migration_run;
CREATE POLICY pol_plugin_migration_run_migrator ON core_meta.plugin_migration_run
    FOR ALL TO openerp_migrator USING (true) WITH CHECK (true);
DROP POLICY IF EXISTS pol_plugin_cross_plugin_grant_migrator ON core_meta.plugin_cross_plugin_grant;
CREATE POLICY pol_plugin_cross_plugin_grant_migrator ON core_meta.plugin_cross_plugin_grant
    FOR ALL TO openerp_migrator USING (true) WITH CHECK (true);
DROP POLICY IF EXISTS pol_plugin_db_backup_migrator ON core_meta.plugin_db_backup;
CREATE POLICY pol_plugin_db_backup_migrator ON core_meta.plugin_db_backup
    FOR SELECT TO openerp_migrator USING (true);
DROP POLICY IF EXISTS pol_plugin_db_restore_run_migrator ON core_meta.plugin_db_restore_run;
CREATE POLICY pol_plugin_db_restore_run_migrator ON core_meta.plugin_db_restore_run
    FOR SELECT TO openerp_migrator USING (true);

-- 6.4 openerp_verifier (S-23: INSERT/SELECT audit only; no UPDATE/DELETE)
DROP POLICY IF EXISTS pol_plugin_db_audit_verifier_insert ON core_meta.plugin_db_audit;
CREATE POLICY pol_plugin_db_audit_verifier_insert ON core_meta.plugin_db_audit
    FOR INSERT TO openerp_verifier WITH CHECK (true);
DROP POLICY IF EXISTS pol_plugin_db_audit_verifier_select ON core_meta.plugin_db_audit;
CREATE POLICY pol_plugin_db_audit_verifier_select ON core_meta.plugin_db_audit
    FOR SELECT TO openerp_verifier USING (true);
DROP POLICY IF EXISTS pol_plugin_db_backup_verifier ON core_meta.plugin_db_backup;
CREATE POLICY pol_plugin_db_backup_verifier ON core_meta.plugin_db_backup
    FOR SELECT TO openerp_verifier USING (true);
DROP POLICY IF EXISTS pol_plugin_db_policy_verifier ON core_meta.plugin_db_policy;
CREATE POLICY pol_plugin_db_policy_verifier ON core_meta.plugin_db_policy
    FOR SELECT TO openerp_verifier USING (true);
DROP POLICY IF EXISTS pol_plugin_db_backup_key_verifier ON core_meta.plugin_db_backup_key;
CREATE POLICY pol_plugin_db_backup_key_verifier ON core_meta.plugin_db_backup_key
    FOR SELECT TO openerp_verifier USING (true);
DROP POLICY IF EXISTS pol_plugin_db_backup_attestation_verifier ON core_meta.plugin_db_backup_attestation;
CREATE POLICY pol_plugin_db_backup_attestation_verifier ON core_meta.plugin_db_backup_attestation
    FOR ALL TO openerp_verifier USING (true) WITH CHECK (true);

-- 6.5 openerp_platform (global admin, named policies only; no secret/key/attestation)
DO $$
BEGIN
    IF EXISTS (SELECT 1 FROM pg_roles WHERE rolname = 'openerp_platform') THEN
        DROP POLICY IF EXISTS pol_plugin_db_credential_platform ON core_meta.plugin_db_credential;
        CREATE POLICY pol_plugin_db_credential_platform ON core_meta.plugin_db_credential
            FOR SELECT TO openerp_platform USING (true);
        DROP POLICY IF EXISTS pol_plugin_db_role_binding_platform ON core_meta.plugin_db_role_binding;
        CREATE POLICY pol_plugin_db_role_binding_platform ON core_meta.plugin_db_role_binding
            FOR SELECT TO openerp_platform USING (true);
        DROP POLICY IF EXISTS pol_plugin_db_policy_platform ON core_meta.plugin_db_policy;
        CREATE POLICY pol_plugin_db_policy_platform ON core_meta.plugin_db_policy
            FOR ALL TO openerp_platform USING (true) WITH CHECK (true);
        DROP POLICY IF EXISTS pol_plugin_db_audit_platform ON core_meta.plugin_db_audit;
        CREATE POLICY pol_plugin_db_audit_platform ON core_meta.plugin_db_audit
            FOR SELECT TO openerp_platform USING (true);
        DROP POLICY IF EXISTS pol_plugin_migration_run_platform ON core_meta.plugin_migration_run;
        CREATE POLICY pol_plugin_migration_run_platform ON core_meta.plugin_migration_run
            FOR SELECT TO openerp_platform USING (true);
        DROP POLICY IF EXISTS pol_plugin_cross_plugin_grant_platform ON core_meta.plugin_cross_plugin_grant;
        CREATE POLICY pol_plugin_cross_plugin_grant_platform ON core_meta.plugin_cross_plugin_grant
            FOR SELECT TO openerp_platform USING (true);
        DROP POLICY IF EXISTS pol_plugin_db_backup_platform ON core_meta.plugin_db_backup;
        CREATE POLICY pol_plugin_db_backup_platform ON core_meta.plugin_db_backup
            FOR SELECT TO openerp_platform USING (true);
        DROP POLICY IF EXISTS pol_plugin_db_restore_run_platform ON core_meta.plugin_db_restore_run;
        CREATE POLICY pol_plugin_db_restore_run_platform ON core_meta.plugin_db_restore_run
            FOR SELECT TO openerp_platform USING (true);
        DROP POLICY IF EXISTS pol_plugin_db_health_platform ON core_meta.plugin_db_health;
        CREATE POLICY pol_plugin_db_health_platform ON core_meta.plugin_db_health
            FOR SELECT TO openerp_platform USING (true);
    END IF;
END
$$;

-- ---------------------------------------------------------------------
-- 7. Core-read views (§6)
-- ---------------------------------------------------------------------
CREATE OR REPLACE VIEW core_read.user_scope_v
WITH (security_barrier = true)
AS
SELECT s.user_id,
       s.primary_branch_id,
       s.primary_department_id,
       s.member_branch_ids,
       s.managed_branch_ids,
       s.department_ids,
       s.version,
       s.updated_at
  FROM public.core_user_scope s
 WHERE s.tenant_id = public.op_plugin_tenant();

ALTER VIEW core_read.user_scope_v OWNER TO openerp_meta;
REVOKE ALL ON core_read.user_scope_v FROM PUBLIC;

CREATE OR REPLACE VIEW core_read.user_manager_edge_v
WITH (security_barrier = true)
AS
SELECT e.manager_user_id,
       e.subordinate_user_id,
       e.source,
       e.updated_at
  FROM public.core_user_manager_edge e
 WHERE e.tenant_id = public.op_plugin_tenant();

ALTER VIEW core_read.user_manager_edge_v OWNER TO openerp_meta;
REVOKE ALL ON core_read.user_manager_edge_v FROM PUBLIC;

CREATE OR REPLACE VIEW core_read.department_closure_v
WITH (security_barrier = true)
AS
SELECT c.ancestor_id,
       c.descendant_id,
       c.depth
  FROM public.core_department_closure c
 WHERE c.tenant_id = public.op_plugin_tenant();

ALTER VIEW core_read.department_closure_v OWNER TO openerp_meta;
REVOKE ALL ON core_read.department_closure_v FROM PUBLIC;

-- openerp_meta reads only the allowlisted Core columns; on tables that have
-- RLS enabled, a named meta-read policy is required (openerp_meta is
-- NOBYPASSRLS). Do not enable RLS on Core tables from this migration.
GRANT SELECT (tenant_id, user_id, primary_branch_id, primary_department_id,
              member_branch_ids, managed_branch_ids, department_ids, version, updated_at)
    ON public.core_user_scope TO openerp_meta;
GRANT SELECT (tenant_id, manager_user_id, subordinate_user_id, source, updated_at)
    ON public.core_user_manager_edge TO openerp_meta;
GRANT SELECT (tenant_id, ancestor_id, descendant_id, depth)
    ON public.core_department_closure TO openerp_meta;

DO $$
BEGIN
    IF (SELECT relrowsecurity FROM pg_class
         WHERE oid = 'public.core_user_scope'::regclass) THEN
        DROP POLICY IF EXISTS pol_core_user_scope_meta_read ON public.core_user_scope;
        CREATE POLICY pol_core_user_scope_meta_read ON public.core_user_scope
            FOR SELECT TO openerp_meta USING (true);
    END IF;
    IF (SELECT relrowsecurity FROM pg_class
         WHERE oid = 'public.core_user_manager_edge'::regclass) THEN
        DROP POLICY IF EXISTS pol_core_user_manager_edge_meta_read ON public.core_user_manager_edge;
        CREATE POLICY pol_core_user_manager_edge_meta_read ON public.core_user_manager_edge
            FOR SELECT TO openerp_meta USING (true);
    END IF;
    IF (SELECT relrowsecurity FROM pg_class
         WHERE oid = 'public.core_department_closure'::regclass) THEN
        DROP POLICY IF EXISTS pol_core_department_closure_meta_read ON public.core_department_closure;
        CREATE POLICY pol_core_department_closure_meta_read ON public.core_department_closure
            FOR SELECT TO openerp_meta USING (true);
    END IF;
END
$$;

-- Public execution of Core-read mapping is never allowed; tenant reader roles
-- receive EXECUTE when they are provisioned (lazily, per tenant).
REVOKE ALL ON FUNCTION public.op_plugin_tenant() FROM PUBLIC;

-- ---------------------------------------------------------------------
-- 8. Final invariant checks (fail closed)
-- ---------------------------------------------------------------------
DO $$
DECLARE
    v_missing text;
    v_not_forced text;
    v_missing_policy text;
BEGIN
    SELECT string_agg(t, ', ' ORDER BY t)
      INTO v_missing
      FROM unnest(ARRAY[
               'plugin_db_credential', 'plugin_db_secret', 'plugin_db_role_binding',
               'plugin_db_policy', 'plugin_db_audit', 'plugin_migration_run',
               'plugin_cross_plugin_grant', 'plugin_db_backup',
               'plugin_db_restore_run', 'plugin_db_health', 'plugin_db_backup_key',
               'plugin_db_backup_attestation'
           ]) AS u(t)
     WHERE to_regclass('core_meta.' || u.t) IS NULL;
    IF v_missing IS NOT NULL THEN
        RAISE EXCEPTION 'PLUGIN_DB_CONTROL_PLANE_INCOMPLETE: missing tables %', v_missing
            USING ERRCODE = 'P0001';
    END IF;

    SELECT string_agg(c.relname, ', ' ORDER BY c.relname)
      INTO v_not_forced
      FROM pg_class c
      JOIN pg_namespace n ON n.oid = c.relnamespace
     WHERE n.nspname = 'core_meta'
       AND c.relkind = 'r'
       AND (NOT c.relrowsecurity OR NOT c.relforcerowsecurity);
    IF v_not_forced IS NOT NULL THEN
        RAISE EXCEPTION 'PLUGIN_DB_CONTROL_PLANE_INCOMPLETE: RLS not forced on %', v_not_forced
            USING ERRCODE = 'P0001';
    END IF;

    -- S-23: the verifier must be able to write VERIFIER_ROLE_USED directly.
    IF NOT has_sequence_privilege('openerp_verifier',
                                  'core_meta.plugin_db_audit_id_seq', 'USAGE')
       OR NOT has_sequence_privilege('openerp_verifier',
                                     'core_meta.plugin_db_audit_id_seq', 'SELECT') THEN
        RAISE EXCEPTION 'PLUGIN_DB_CONTROL_PLANE_INCOMPLETE: verifier sequence grants missing'
            USING ERRCODE = 'P0001';
    END IF;
    IF NOT has_table_privilege('openerp_verifier',
                               'core_meta.plugin_db_audit', 'INSERT')
       OR NOT has_table_privilege('openerp_verifier',
                                  'core_meta.plugin_db_audit', 'SELECT') THEN
        RAISE EXCEPTION 'PLUGIN_DB_CONTROL_PLANE_INCOMPLETE: verifier audit grants missing'
            USING ERRCODE = 'P0001';
    END IF;
    SELECT string_agg(p, ', ' ORDER BY p)
      INTO v_missing_policy
      FROM unnest(ARRAY[
               'pol_plugin_db_audit_verifier_insert',
               'pol_plugin_db_audit_verifier_select'
           ]) AS u(p)
     WHERE NOT EXISTS (
         SELECT 1 FROM pg_policies
          WHERE schemaname = 'core_meta'
            AND tablename = 'plugin_db_audit'
            AND policyname = u.p
     );
    IF v_missing_policy IS NOT NULL THEN
        RAISE EXCEPTION 'PLUGIN_DB_CONTROL_PLANE_INCOMPLETE: verifier audit policies missing %',
            v_missing_policy USING ERRCODE = 'P0001';
    END IF;
END
$$;
