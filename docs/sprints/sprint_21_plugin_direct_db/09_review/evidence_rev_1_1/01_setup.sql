-- REV-S21-001 re-review 0.4 runtime evidence setup
-- Disposable database: s21_review_r2 (created separately).
-- Baseline: develop 86198b68 + Sprint 21 docs 0.4 (working tree).
-- All disposable roles use s21r2_* prefix; tenant/plugin stable roles are
-- disposable equivalents of the DES-DB names to avoid touching dev roles.
-- Mapping:
--   s21r2_meta          <-> openerp_meta
--   s21r2_migrator      <-> openerp_migrator
--   s21r2_control       <-> openerp_control
--   s21r2_provisioner   <-> openerp_provisioner (M-05)
--   s21r2_app           <-> openerp_app (disposable clone)
--   s21r2_platform      <-> openerp_platform (disposable clone)
-- Tenant/plugin roles are prefixed s21r2_ so the names fit and are isolated.

-- ---------------------------------------------------------------------------
-- 1. Roles
-- ---------------------------------------------------------------------------
CREATE ROLE s21r2_meta NOLOGIN NOSUPERUSER NOBYPASSRLS NOCREATEDB NOCREATEROLE;
CREATE ROLE s21r2_migrator NOLOGIN NOSUPERUSER NOBYPASSRLS NOCREATEDB NOCREATEROLE;
CREATE ROLE s21r2_control NOLOGIN NOSUPERUSER NOBYPASSRLS NOCREATEDB CREATEROLE;
GRANT pg_signal_backend TO s21r2_control;

CREATE ROLE s21r2_provisioner LOGIN NOSUPERUSER NOBYPASSRLS NOCREATEDB NOCREATEROLE CONNECTION LIMIT 4;
CREATE ROLE s21r2_provisioner_bad LOGIN NOSUPERUSER NOBYPASSRLS NOCREATEDB NOCREATEROLE CONNECTION LIMIT 2;
CREATE ROLE s21r2_app LOGIN NOSUPERUSER NOBYPASSRLS NOCREATEDB NOCREATEROLE;
CREATE ROLE s21r2_platform LOGIN NOSUPERUSER NOBYPASSRLS NOCREATEDB NOCREATEROLE;
CREATE ROLE s21r2_rogue LOGIN NOSUPERUSER NOBYPASSRLS NOCREATEDB NOCREATEROLE;

CREATE ROLE s21r2_a_reader NOLOGIN NOSUPERUSER NOBYPASSRLS NOCREATEDB NOCREATEROLE;
CREATE ROLE s21r2_b_reader NOLOGIN NOSUPERUSER NOBYPASSRLS NOCREATEDB NOCREATEROLE;
CREATE ROLE s21r2_a_employee_app NOLOGIN NOSUPERUSER NOBYPASSRLS NOCREATEDB NOCREATEROLE;
CREATE ROLE s21r2_a_attendance_app NOLOGIN NOSUPERUSER NOBYPASSRLS NOCREATEDB NOCREATEROLE;
CREATE ROLE s21r2_b_employee_app NOLOGIN NOSUPERUSER NOBYPASSRLS NOCREATEDB NOCREATEROLE;
CREATE ROLE s21r2_b_attendance_app NOLOGIN NOSUPERUSER NOBYPASSRLS NOCREATEDB NOCREATEROLE;
CREATE ROLE s21r2_a_employee_owner NOLOGIN NOSUPERUSER NOBYPASSRLS NOCREATEDB NOCREATEROLE;
CREATE ROLE s21r2_a_attendance_owner NOLOGIN NOSUPERUSER NOBYPASSRLS NOCREATEDB NOCREATEROLE;
CREATE ROLE s21r2_b_employee_owner NOLOGIN NOSUPERUSER NOBYPASSRLS NOCREATEDB NOCREATEROLE;
CREATE ROLE s21r2_b_attendance_owner NOLOGIN NOSUPERUSER NOBYPASSRLS NOCREATEDB NOCREATEROLE;
CREATE ROLE s21r2_a_employee_backup NOLOGIN NOSUPERUSER NOBYPASSRLS NOCREATEDB NOCREATEROLE;
CREATE ROLE s21r2_a_attendance_backup NOLOGIN NOSUPERUSER NOBYPASSRLS NOCREATEDB NOCREATEROLE;

-- Control-plane memberships (PostgreSQL 16 options).
GRANT s21r2_control TO s21r2_app WITH INHERIT FALSE, SET TRUE;
GRANT s21r2_migrator TO s21r2_provisioner WITH INHERIT FALSE, SET TRUE;
GRANT s21r2_meta TO s21r2_migrator WITH INHERIT FALSE, SET TRUE;

-- openerp_control must be able to administer stable roles, without inheriting DML.
GRANT s21r2_a_employee_app TO s21r2_control WITH ADMIN TRUE, INHERIT FALSE, SET FALSE;
GRANT s21r2_a_attendance_app TO s21r2_control WITH ADMIN TRUE, INHERIT FALSE, SET FALSE;
GRANT s21r2_b_employee_app TO s21r2_control WITH ADMIN TRUE, INHERIT FALSE, SET FALSE;
GRANT s21r2_b_attendance_app TO s21r2_control WITH ADMIN TRUE, INHERIT FALSE, SET FALSE;
GRANT s21r2_a_reader TO s21r2_control WITH ADMIN TRUE, INHERIT FALSE, SET FALSE;
GRANT s21r2_b_reader TO s21r2_control WITH ADMIN TRUE, INHERIT FALSE, SET FALSE;
GRANT s21r2_a_employee_owner TO s21r2_control WITH ADMIN TRUE, INHERIT FALSE, SET FALSE;
GRANT s21r2_a_attendance_owner TO s21r2_control WITH ADMIN TRUE, INHERIT FALSE, SET FALSE;
GRANT s21r2_b_employee_owner TO s21r2_control WITH ADMIN TRUE, INHERIT FALSE, SET FALSE;
GRANT s21r2_b_attendance_owner TO s21r2_control WITH ADMIN TRUE, INHERIT FALSE, SET FALSE;
GRANT s21r2_a_employee_backup TO s21r2_control WITH ADMIN TRUE, INHERIT FALSE, SET FALSE;
GRANT s21r2_a_attendance_backup TO s21r2_control WITH ADMIN TRUE, INHERIT FALSE, SET FALSE;

-- Migration ownership: migrator can SET ROLE owner; prs_* is granted later by control.
GRANT s21r2_a_employee_owner TO s21r2_migrator WITH INHERIT FALSE, SET TRUE;
GRANT s21r2_a_attendance_owner TO s21r2_migrator WITH INHERIT FALSE, SET TRUE;
GRANT s21r2_b_employee_owner TO s21r2_migrator WITH INHERIT FALSE, SET TRUE;
GRANT s21r2_b_attendance_owner TO s21r2_migrator WITH INHERIT FALSE, SET TRUE;

-- ---------------------------------------------------------------------------
-- 2. Core meta/read schemas
-- ---------------------------------------------------------------------------
CREATE SCHEMA core_meta AUTHORIZATION s21r2_meta;
CREATE SCHEMA core_read AUTHORIZATION s21r2_meta;
REVOKE ALL ON SCHEMA core_meta, core_read FROM PUBLIC;

CREATE OR REPLACE FUNCTION public.op_current_tenant()
RETURNS uuid
LANGUAGE plpgsql
STABLE
PARALLEL SAFE
AS $$
DECLARE
    raw text;
BEGIN
    raw := current_setting('app.current_tenant_id', true);
    IF raw IS NULL OR btrim(raw) = '' THEN
        raw := current_setting('app.tenant_id', true);
    END IF;
    IF raw IS NULL OR btrim(raw) = '' THEN
        RETURN NULL;
    END IF;
    RETURN raw::uuid;
EXCEPTION WHEN invalid_text_representation THEN
    RETURN NULL;
END;
$$;

-- ---------------------------------------------------------------------------
-- 3. Core source tables (same shape as Sprint 19 baseline evidence)
-- ---------------------------------------------------------------------------
CREATE TABLE public.core_user_scope (
    tenant_id uuid NOT NULL,
    user_id uuid NOT NULL,
    primary_branch_id uuid,
    primary_department_id uuid,
    member_branch_ids uuid[],
    managed_branch_ids uuid[],
    department_ids uuid[],
    version bigint NOT NULL DEFAULT 1,
    updated_at timestamptz NOT NULL DEFAULT now(),
    PRIMARY KEY (tenant_id, user_id)
);
CREATE TABLE public.core_user_manager_edge (
    tenant_id uuid NOT NULL,
    manager_user_id uuid NOT NULL,
    subordinate_user_id uuid NOT NULL,
    source varchar(32) NOT NULL,
    updated_at timestamptz NOT NULL DEFAULT now(),
    PRIMARY KEY (tenant_id, manager_user_id, subordinate_user_id)
);
CREATE TABLE public.core_department_closure (
    tenant_id uuid NOT NULL,
    ancestor_id uuid NOT NULL,
    descendant_id uuid NOT NULL,
    depth integer NOT NULL,
    updated_at timestamptz NOT NULL DEFAULT now(),
    PRIMARY KEY (tenant_id, ancestor_id, descendant_id)
);

ALTER TABLE public.core_user_scope ENABLE ROW LEVEL SECURITY;
ALTER TABLE public.core_user_scope FORCE ROW LEVEL SECURITY;
ALTER TABLE public.core_user_manager_edge ENABLE ROW LEVEL SECURITY;
ALTER TABLE public.core_user_manager_edge FORCE ROW LEVEL SECURITY;
ALTER TABLE public.core_department_closure ENABLE ROW LEVEL SECURITY;
ALTER TABLE public.core_department_closure FORCE ROW LEVEL SECURITY;

CREATE POLICY pol_core_user_scope_meta_read ON public.core_user_scope
    FOR SELECT TO s21r2_meta USING (true);
CREATE POLICY pol_core_user_manager_edge_meta_read ON public.core_user_manager_edge
    FOR SELECT TO s21r2_meta USING (true);
CREATE POLICY pol_core_department_closure_meta_read ON public.core_department_closure
    FOR SELECT TO s21r2_meta USING (true);

INSERT INTO public.core_user_scope (tenant_id, user_id, primary_branch_id)
VALUES
 ('a1a1a1a1-1111-4111-8111-a1a1a1a1a1a1','a0000000-0000-4000-8000-000000000001','a0000000-0000-4000-8000-0000000000b1'),
 ('a1a1a1a1-1111-4111-8111-a1a1a1a1a1a1','a0000000-0000-4000-8000-000000000002','a0000000-0000-4000-8000-0000000000b2'),
 ('b2b2b2b2-2222-4222-8222-b2b2b2b2b2b2','b0000000-0000-4000-8000-000000000001','b0000000-0000-4000-8000-0000000000b1');
INSERT INTO public.core_user_manager_edge (tenant_id, manager_user_id, subordinate_user_id, source)
VALUES
 ('a1a1a1a1-1111-4111-8111-a1a1a1a1a1a1','a0000000-0000-4000-8000-000000000001','a0000000-0000-4000-8000-000000000002','HR'),
 ('b2b2b2b2-2222-4222-8222-b2b2b2b2b2b2','b0000000-0000-4000-8000-000000000001','b0000000-0000-4000-8000-000000000001','HR');
INSERT INTO public.core_department_closure (tenant_id, ancestor_id, descendant_id, depth)
VALUES
 ('a1a1a1a1-1111-4111-8111-a1a1a1a1a1a1','a0000000-0000-4000-8000-0000000000d1','a0000000-0000-4000-8000-0000000000d2',1),
 ('b2b2b2b2-2222-4222-8222-b2b2b2b2b2b2','b0000000-0000-4000-8000-0000000000d1','b0000000-0000-4000-8000-0000000000d2',1);

CREATE TABLE public.tenant_plugins (
    id uuid PRIMARY KEY DEFAULT gen_random_uuid(),
    tenant_id uuid NOT NULL,
    plugin_key varchar(100) NOT NULL,
    status varchar(20) NOT NULL DEFAULT 'ACTIVE',
    data_access_mode varchar(16) NOT NULL DEFAULT 'GATEWAY'
        CHECK (data_access_mode IN ('GATEWAY','DIRECT','SHADOW_READ')),
    UNIQUE (tenant_id, plugin_key)
);
INSERT INTO public.tenant_plugins (tenant_id, plugin_key, status, data_access_mode) VALUES
 ('a1a1a1a1-1111-4111-8111-a1a1a1a1a1a1','employee','ACTIVE','DIRECT'),
 ('a1a1a1a1-1111-4111-8111-a1a1a1a1a1a1','attendance','ACTIVE','DIRECT'),
 ('a1a1a1a1-1111-4111-8111-a1a1a1a1a1a1','catalog','ACTIVE','GATEWAY'),
 ('a1a1a1a1-1111-4111-8111-a1a1a1a1a1a1','form','ACTIVE','GATEWAY'),
 ('a1a1a1a1-1111-4111-8111-a1a1a1a1a1a1','workflow','ACTIVE','GATEWAY'),
 ('a1a1a1a1-1111-4111-8111-a1a1a1a1a1a1','document_template','ACTIVE','GATEWAY'),
 ('b2b2b2b2-2222-4222-8222-b2b2b2b2b2b2','employee','ACTIVE','DIRECT'),
 ('b2b2b2b2-2222-4222-8222-b2b2b2b2b2b2','attendance','ACTIVE','DIRECT');

-- ---------------------------------------------------------------------------
-- 4. core_meta control-plane tables (DES-DB 0.4 sections 3.x)
-- ---------------------------------------------------------------------------
CREATE TABLE core_meta.plugin_db_credential (
    id uuid PRIMARY KEY DEFAULT gen_random_uuid(),
    tenant_id uuid NOT NULL,
    plugin_key varchar(100) NOT NULL,
    role_name varchar(63) NOT NULL,
    schema_name varchar(63) NOT NULL,
    generation integer NOT NULL CHECK (generation > 0),
    status varchar(16) NOT NULL CHECK (status IN ('ACTIVE','ROTATING','REVOKED','EXPIRED')),
    secret_ref varchar(255) NOT NULL,
    secret_fingerprint varchar(128) NOT NULL,
    issued_at timestamptz NOT NULL DEFAULT now(),
    expires_at timestamptz NOT NULL,
    last_used_at timestamptz,
    revoked_at timestamptz,
    revoke_reason varchar(255),
    created_by varchar(128) NOT NULL,
    CONSTRAINT uq_plugin_db_credential_generation UNIQUE (tenant_id, plugin_key, generation),
    CONSTRAINT uq_plugin_db_credential_role UNIQUE (role_name),
    CONSTRAINT fk_plugin_db_credential_ledger FOREIGN KEY (tenant_id, plugin_key)
        REFERENCES public.tenant_plugins (tenant_id, plugin_key) ON DELETE RESTRICT
);
CREATE INDEX idx_plugin_db_credential_status
    ON core_meta.plugin_db_credential (tenant_id, plugin_key, status);
CREATE INDEX idx_plugin_db_credential_expiry
    ON core_meta.plugin_db_credential (expires_at) WHERE status IN ('ACTIVE','ROTATING');

CREATE TABLE core_meta.plugin_db_secret (
    credential_id uuid PRIMARY KEY REFERENCES core_meta.plugin_db_credential (id) ON DELETE CASCADE,
    tenant_id uuid NOT NULL,
    ciphertext bytea NOT NULL,
    nonce bytea NOT NULL,
    key_version integer NOT NULL DEFAULT 1 CHECK (key_version > 0),
    created_at timestamptz NOT NULL DEFAULT now(),
    rotated_at timestamptz
);

CREATE TABLE core_meta.plugin_db_role_binding (
    role_name varchar(63) PRIMARY KEY,
    tenant_id uuid NOT NULL,
    plugin_key varchar(100) NOT NULL,
    schema_name varchar(63) NOT NULL,
    credential_id uuid REFERENCES core_meta.plugin_db_credential (id) ON DELETE SET NULL,
    status varchar(16) NOT NULL CHECK (status IN ('PENDING','ACTIVE','REVOKED')),
    settings_status varchar(16) NOT NULL DEFAULT 'PENDING_DBA'
        CHECK (settings_status IN ('PENDING_DBA','APPLIED')),
    settings_applied_at timestamptz,
    settings_applied_by varchar(128),
    valid_until timestamptz,
    created_at timestamptz NOT NULL DEFAULT now(),
    revoked_at timestamptz
);
CREATE INDEX idx_plugin_db_role_binding_tenant
    ON core_meta.plugin_db_role_binding (tenant_id, plugin_key, status);
CREATE INDEX idx_plugin_db_role_binding_settings
    ON core_meta.plugin_db_role_binding (settings_status, created_at) WHERE status = 'PENDING';

CREATE TABLE core_meta.plugin_db_policy (
    id uuid PRIMARY KEY DEFAULT gen_random_uuid(),
    tenant_id uuid,
    plugin_key varchar(100),
    max_connections integer NOT NULL DEFAULT 5 CHECK (max_connections > 0),
    max_pool_size integer NOT NULL DEFAULT 5 CHECK (max_pool_size > 0),
    statement_timeout_ms integer NOT NULL DEFAULT 3000 CHECK (statement_timeout_ms > 0),
    lock_timeout_ms integer NOT NULL DEFAULT 2000 CHECK (lock_timeout_ms > 0),
    idle_in_transaction_timeout_ms integer NOT NULL DEFAULT 10000 CHECK (idle_in_transaction_timeout_ms > 0),
    max_rows integer NOT NULL DEFAULT 1000 CHECK (max_rows > 0),
    credential_ttl_seconds integer NOT NULL DEFAULT 900 CHECK (credential_ttl_seconds BETWEEN 60 AND 3600),
    read_replica_enabled boolean NOT NULL DEFAULT false,
    strict_replica boolean NOT NULL DEFAULT false,
    read_after_write_window_ms integer NOT NULL DEFAULT 2000 CHECK (read_after_write_window_ms >= 0),
    enabled boolean NOT NULL DEFAULT true,
    created_at timestamptz NOT NULL DEFAULT now(),
    updated_at timestamptz NOT NULL DEFAULT now(),
    backup_enabled boolean NOT NULL DEFAULT true,
    backup_provider varchar(16) NOT NULL DEFAULT 'FILESYSTEM' CHECK (backup_provider IN ('S3','MINIO','FILESYSTEM')),
    backup_root varchar(512),
    backup_key_id varchar(128),
    backup_retention_days integer NOT NULL DEFAULT 30 CHECK (backup_retention_days BETWEEN 7 AND 365),
    backup_proof_max_age_hours integer NOT NULL DEFAULT 24 CHECK (backup_proof_max_age_hours BETWEEN 1 AND 168),
    restore_drill_interval_days integer NOT NULL DEFAULT 90 CHECK (restore_drill_interval_days BETWEEN 7 AND 365),
    restore_drill_max_age_days integer NOT NULL DEFAULT 180 CHECK (restore_drill_max_age_days BETWEEN 30 AND 730),
    backup_deadline_minutes integer NOT NULL DEFAULT 60 CHECK (backup_deadline_minutes BETWEEN 5 AND 240),
    restore_window_days integer NOT NULL DEFAULT 7 CHECK (restore_window_days BETWEEN 1 AND 90),
    backup_immutable_retention boolean NOT NULL DEFAULT true
);
CREATE UNIQUE INDEX uq_plugin_db_policy_global_default
    ON core_meta.plugin_db_policy ((1)) WHERE tenant_id IS NULL AND plugin_key IS NULL;
CREATE UNIQUE INDEX uq_plugin_db_policy_global_plugin
    ON core_meta.plugin_db_policy (plugin_key) WHERE tenant_id IS NULL AND plugin_key IS NOT NULL;
CREATE UNIQUE INDEX uq_plugin_db_policy_tenant_default
    ON core_meta.plugin_db_policy ((1)) WHERE tenant_id IS NOT NULL AND plugin_key IS NULL;
CREATE UNIQUE INDEX uq_plugin_db_policy_tenant
    ON core_meta.plugin_db_policy (tenant_id, plugin_key)
    WHERE tenant_id IS NOT NULL AND plugin_key IS NOT NULL;

CREATE TABLE core_meta.plugin_db_audit (
    id bigserial PRIMARY KEY,
    tenant_id uuid NOT NULL,
    plugin_key varchar(100) NOT NULL,
    credential_id uuid,
    generation integer,
    action varchar(40) NOT NULL CHECK (action IN (
        'ISSUE','ROTATE','REVOKE','DENY','EXPIRE','LEAK_DETECTED',
        'POLICY_VIOLATION','MODE_CHANGE','VIEW_GRANT','VIEW_REVOKE',
        'BACKUP_STARTED','BACKUP_COMPLETED','BACKUP_VERIFIED','BACKUP_FAILED',
        'BACKUP_EXPIRED','BACKUP_PROOF_CHECK','BACKUP_PROOF_DENIED',
        'BACKUP_ROLE_ISSUED','BACKUP_ROLE_REVOKED',
        'RESTORE_STARTED','RESTORE_SUCCEEDED','RESTORE_FAILED',
        'RESTORE_DRILL_SUCCEEDED','RESTORE_DRILL_FAILED',
        'RESTORE_ROLE_ISSUED','RESTORE_ROLE_REVOKED',
        'HEALTH_REPORT','HEALTH_STALE',
        'CONTROL_ROLE_USED','MIGRATION_ROLE_USED','META_ROLE_USED',
        'LOG_SETTINGS_APPLIED','LOG_SETTINGS_PENDING','PROVISIONER_NOT_READY',
        'PLATFORM_ACCESS')),
    actor varchar(128) NOT NULL,
    trace_id varchar(64),
    detail jsonb NOT NULL DEFAULT '{}'::jsonb,
    created_at timestamptz NOT NULL DEFAULT now()
);
CREATE INDEX idx_plugin_db_audit_tenant_time
    ON core_meta.plugin_db_audit (tenant_id, plugin_key, created_at DESC);
CREATE INDEX idx_plugin_db_audit_brin
    ON core_meta.plugin_db_audit USING brin (created_at);

CREATE TABLE core_meta.plugin_migration_run (
    id uuid PRIMARY KEY DEFAULT gen_random_uuid(),
    tenant_id uuid NOT NULL,
    plugin_key varchar(100) NOT NULL,
    schema_name varchar(63) NOT NULL,
    version varchar(32) NOT NULL,
    direction varchar(8) NOT NULL CHECK (direction IN ('UP','DOWN')),
    checksum varchar(80) NOT NULL,
    status varchar(16) NOT NULL CHECK (status IN ('STARTED','SUCCEEDED','FAILED','ROLLED_BACK')),
    started_at timestamptz NOT NULL DEFAULT now(),
    finished_at timestamptz,
    execution_ms bigint,
    applied_by varchar(63) NOT NULL,
    backup_ref varchar(255),
    error_code varchar(80),
    error_detail text,
    trace_id varchar(64)
);
CREATE UNIQUE INDEX uq_plugin_migration_run_success
    ON core_meta.plugin_migration_run (tenant_id, plugin_key, version, direction)
    WHERE status = 'SUCCEEDED';
CREATE INDEX idx_plugin_migration_run_tenant
    ON core_meta.plugin_migration_run (tenant_id, plugin_key, started_at DESC);

CREATE TABLE core_meta.plugin_cross_plugin_grant (
    id uuid PRIMARY KEY DEFAULT gen_random_uuid(),
    tenant_id uuid NOT NULL,
    consumer_plugin varchar(100) NOT NULL,
    producer_plugin varchar(100) NOT NULL,
    contract_name varchar(120) NOT NULL,
    contract_version varchar(16) NOT NULL,
    view_name varchar(63) NOT NULL,
    columns jsonb NOT NULL,
    status varchar(16) NOT NULL CHECK (status IN ('ACTIVE','REVOKED')),
    granted_at timestamptz NOT NULL DEFAULT now(),
    granted_by varchar(128) NOT NULL,
    revoked_at timestamptz
);
CREATE UNIQUE INDEX uq_plugin_cross_plugin_grant
    ON core_meta.plugin_cross_plugin_grant
       (tenant_id, consumer_plugin, producer_plugin, contract_name, contract_version);

CREATE TABLE core_meta.plugin_db_backup (
    id uuid PRIMARY KEY,
    tenant_id uuid NOT NULL,
    plugin_key varchar(100) NOT NULL,
    schema_name varchar(63) NOT NULL,
    scope varchar(16) NOT NULL DEFAULT 'SCHEMA' CHECK (scope IN ('SCHEMA')),
    format varchar(32) NOT NULL DEFAULT 'PG_DUMP_CUSTOM' CHECK (format IN ('PG_DUMP_CUSTOM')),
    compression varchar(16) NOT NULL DEFAULT 'ZSTD' CHECK (compression IN ('ZSTD','GZIP','NONE')),
    encryption varchar(32) NOT NULL CHECK (encryption IN ('AGE_X25519','AES_256_GCM')),
    key_id varchar(128) NOT NULL,
    location_uri varchar(512) NOT NULL,
    backup_role_name varchar(63) NOT NULL,
    role_settings_status varchar(16) NOT NULL DEFAULT 'PENDING_DBA'
        CHECK (role_settings_status IN ('PENDING_DBA','APPLIED','FAILED')),
    role_settings_applied_at timestamptz,
    artifact_sha256 varchar(64) NOT NULL,
    manifest_sha256 varchar(64),
    artifact_size_bytes bigint NOT NULL CHECK (artifact_size_bytes >= 0),
    schema_fingerprint varchar(80) NOT NULL,
    table_count integer NOT NULL DEFAULT 0 CHECK (table_count >= 0),
    taken_at timestamptz NOT NULL,
    deadline_at timestamptz NOT NULL,
    retention_until timestamptz NOT NULL,
    status varchar(16) NOT NULL CHECK (status IN ('REQUESTED','RUNNING','VERIFIED','FAILED','EXPIRED','RESTORED')),
    verification_method varchar(32) CHECK (verification_method IN ('CHECKSUM_RECOMPUTE','STORAGE_DIGEST')),
    verified_at timestamptz,
    verified_by varchar(128),
    restore_tested_at timestamptz,
    restore_test_status varchar(16) CHECK (restore_test_status IN ('PASS','FAIL','SKIPPED')),
    created_by varchar(128) NOT NULL,
    created_at timestamptz NOT NULL DEFAULT now(),
    error_code varchar(80),
    trace_id varchar(64)
);
CREATE INDEX idx_plugin_db_backup_tenant_time
    ON core_meta.plugin_db_backup (tenant_id, plugin_key, taken_at DESC);
CREATE INDEX idx_plugin_db_backup_proof
    ON core_meta.plugin_db_backup (tenant_id, plugin_key, schema_name, status, taken_at DESC)
    WHERE status IN ('VERIFIED','RESTORED');
CREATE INDEX idx_plugin_db_backup_retention
    ON core_meta.plugin_db_backup (retention_until)
    WHERE status IN ('VERIFIED','RESTORED');

CREATE TABLE core_meta.plugin_db_restore_run (
    id uuid PRIMARY KEY DEFAULT gen_random_uuid(),
    backup_id uuid NOT NULL REFERENCES core_meta.plugin_db_backup (id) ON DELETE RESTRICT,
    tenant_id uuid NOT NULL,
    plugin_key varchar(100) NOT NULL,
    schema_name varchar(63) NOT NULL,
    mode varchar(8) NOT NULL CHECK (mode IN ('RESTORE','DRILL')),
    target_database varchar(128) NOT NULL,
    target_schema varchar(63) NOT NULL,
    restore_role_name varchar(63) NOT NULL,
    role_settings_status varchar(16) NOT NULL DEFAULT 'PENDING_DBA'
        CHECK (role_settings_status IN ('PENDING_DBA','APPLIED','FAILED')),
    role_settings_applied_at timestamptz,
    status varchar(16) NOT NULL
        CHECK (status IN ('REQUESTED','RUNNING','SUCCEEDED','FAILED','ABORTED','VERIFIED')),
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
CREATE INDEX idx_plugin_db_restore_run_backup
    ON core_meta.plugin_db_restore_run (backup_id, requested_at DESC);
CREATE INDEX idx_plugin_db_restore_run_tenant
    ON core_meta.plugin_db_restore_run (tenant_id, plugin_key, requested_at DESC);

CREATE TABLE core_meta.plugin_db_health (
    tenant_id uuid NOT NULL,
    plugin_key varchar(100) NOT NULL,
    status varchar(16) NOT NULL CHECK (status IN ('UP','DEGRADED','DOWN','UNKNOWN')),
    mode varchar(16) NOT NULL CHECK (mode IN ('GATEWAY','DIRECT','SHADOW_READ')),
    db_reachable boolean,
    pool_active integer,
    pool_max integer,
    last_query_at timestamptz,
    last_error_code varchar(80),
    last_backup_id uuid,
    last_backup_at timestamptz,
    last_backup_status varchar(16),
    backup_age_hours numeric(10,2),
    last_restore_drill_at timestamptz,
    restore_drill_status varchar(16),
    schema_fingerprint varchar(80),
    source varchar(16) NOT NULL DEFAULT 'PLUGIN' CHECK (source IN ('PLUGIN','CORE')),
    reported_at timestamptz NOT NULL,
    stale_after timestamptz NOT NULL,
    trace_id varchar(64),
    PRIMARY KEY (tenant_id, plugin_key)
);

-- Ownership
ALTER SCHEMA core_meta OWNER TO s21r2_meta;
ALTER SCHEMA core_read OWNER TO s21r2_meta;
ALTER TABLE core_meta.plugin_db_credential OWNER TO s21r2_meta;
ALTER TABLE core_meta.plugin_db_secret OWNER TO s21r2_meta;
ALTER TABLE core_meta.plugin_db_role_binding OWNER TO s21r2_meta;
ALTER TABLE core_meta.plugin_db_policy OWNER TO s21r2_meta;
ALTER TABLE core_meta.plugin_db_audit OWNER TO s21r2_meta;
ALTER SEQUENCE core_meta.plugin_db_audit_id_seq OWNER TO s21r2_meta;
ALTER TABLE core_meta.plugin_migration_run OWNER TO s21r2_meta;
ALTER TABLE core_meta.plugin_cross_plugin_grant OWNER TO s21r2_meta;
ALTER TABLE core_meta.plugin_db_backup OWNER TO s21r2_meta;
ALTER TABLE core_meta.plugin_db_restore_run OWNER TO s21r2_meta;
ALTER TABLE core_meta.plugin_db_health OWNER TO s21r2_meta;

-- RLS (DES-DB 0.4 section 8), FORCE so owner is subject too.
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

-- Owner policies (openerp_meta has NOBYPASSRLS; policy name needed).
CREATE POLICY pol_r2_credential_meta ON core_meta.plugin_db_credential FOR ALL TO s21r2_meta USING (true) WITH CHECK (true);
CREATE POLICY pol_r2_secret_meta ON core_meta.plugin_db_secret FOR ALL TO s21r2_meta USING (true) WITH CHECK (true);
CREATE POLICY pol_r2_binding_meta ON core_meta.plugin_db_role_binding FOR ALL TO s21r2_meta USING (true) WITH CHECK (true);
CREATE POLICY pol_r2_policy_meta ON core_meta.plugin_db_policy FOR ALL TO s21r2_meta USING (true) WITH CHECK (true);
CREATE POLICY pol_r2_audit_meta ON core_meta.plugin_db_audit FOR ALL TO s21r2_meta USING (true) WITH CHECK (true);
CREATE POLICY pol_r2_migration_meta ON core_meta.plugin_migration_run FOR ALL TO s21r2_meta USING (true) WITH CHECK (true);
CREATE POLICY pol_r2_cross_grant_meta ON core_meta.plugin_cross_plugin_grant FOR ALL TO s21r2_meta USING (true) WITH CHECK (true);
CREATE POLICY pol_r2_backup_meta ON core_meta.plugin_db_backup FOR ALL TO s21r2_meta USING (true) WITH CHECK (true);
CREATE POLICY pol_r2_restore_meta ON core_meta.plugin_db_restore_run FOR ALL TO s21r2_meta USING (true) WITH CHECK (true);
CREATE POLICY pol_r2_health_meta ON core_meta.plugin_db_health FOR ALL TO s21r2_meta USING (true) WITH CHECK (true);

-- Application tenant policies.
CREATE POLICY pol_r2_credential_app ON core_meta.plugin_db_credential FOR ALL TO s21r2_app USING (tenant_id = public.op_current_tenant()) WITH CHECK (tenant_id = public.op_current_tenant());
CREATE POLICY pol_r2_secret_app ON core_meta.plugin_db_secret FOR ALL TO s21r2_app USING (tenant_id = public.op_current_tenant()) WITH CHECK (tenant_id = public.op_current_tenant());
CREATE POLICY pol_r2_binding_app ON core_meta.plugin_db_role_binding FOR ALL TO s21r2_app USING (tenant_id = public.op_current_tenant()) WITH CHECK (tenant_id = public.op_current_tenant());
CREATE POLICY pol_r2_policy_app_select ON core_meta.plugin_db_policy FOR SELECT TO s21r2_app USING (tenant_id IS NULL OR tenant_id = public.op_current_tenant());
CREATE POLICY pol_r2_policy_app_insert ON core_meta.plugin_db_policy FOR INSERT TO s21r2_app WITH CHECK (tenant_id = public.op_current_tenant());
CREATE POLICY pol_r2_policy_app_update ON core_meta.plugin_db_policy FOR UPDATE TO s21r2_app USING (tenant_id = public.op_current_tenant()) WITH CHECK (tenant_id = public.op_current_tenant());
CREATE POLICY pol_r2_audit_app_insert ON core_meta.plugin_db_audit FOR INSERT TO s21r2_app WITH CHECK (tenant_id = public.op_current_tenant());
CREATE POLICY pol_r2_audit_app_select ON core_meta.plugin_db_audit FOR SELECT TO s21r2_app USING (tenant_id = public.op_current_tenant());
CREATE POLICY pol_r2_migration_app ON core_meta.plugin_migration_run FOR ALL TO s21r2_app USING (tenant_id = public.op_current_tenant()) WITH CHECK (tenant_id = public.op_current_tenant());
CREATE POLICY pol_r2_cross_grant_app ON core_meta.plugin_cross_plugin_grant FOR ALL TO s21r2_app USING (tenant_id = public.op_current_tenant()) WITH CHECK (tenant_id = public.op_current_tenant());
CREATE POLICY pol_r2_backup_app ON core_meta.plugin_db_backup FOR ALL TO s21r2_app USING (tenant_id = public.op_current_tenant()) WITH CHECK (tenant_id = public.op_current_tenant());
CREATE POLICY pol_r2_restore_app ON core_meta.plugin_db_restore_run FOR ALL TO s21r2_app USING (tenant_id = public.op_current_tenant()) WITH CHECK (tenant_id = public.op_current_tenant());
CREATE POLICY pol_r2_health_app ON core_meta.plugin_db_health FOR ALL TO s21r2_app USING (tenant_id = public.op_current_tenant()) WITH CHECK (tenant_id = public.op_current_tenant());

-- Platform named policies (NOBYPASSRLS); no secret access.
CREATE POLICY pol_r2_credential_platform ON core_meta.plugin_db_credential FOR SELECT TO s21r2_platform USING (true);
CREATE POLICY pol_r2_binding_platform ON core_meta.plugin_db_role_binding FOR SELECT TO s21r2_platform USING (true);
CREATE POLICY pol_r2_policy_platform ON core_meta.plugin_db_policy FOR ALL TO s21r2_platform USING (true) WITH CHECK (true);
CREATE POLICY pol_r2_audit_platform ON core_meta.plugin_db_audit FOR SELECT TO s21r2_platform USING (true);
CREATE POLICY pol_r2_migration_platform ON core_meta.plugin_migration_run FOR SELECT TO s21r2_platform USING (true);
CREATE POLICY pol_r2_cross_grant_platform ON core_meta.plugin_cross_plugin_grant FOR SELECT TO s21r2_platform USING (true);
CREATE POLICY pol_r2_backup_platform ON core_meta.plugin_db_backup FOR SELECT TO s21r2_platform USING (true);
CREATE POLICY pol_r2_restore_platform ON core_meta.plugin_db_restore_run FOR SELECT TO s21r2_platform USING (true);
CREATE POLICY pol_r2_health_platform ON core_meta.plugin_db_health FOR SELECT TO s21r2_platform USING (true);

-- Migrator policies for migration/proof/contract/audit.
CREATE POLICY pol_r2_migration_migrator ON core_meta.plugin_migration_run FOR ALL TO s21r2_migrator USING (true) WITH CHECK (true);
CREATE POLICY pol_r2_cross_grant_migrator ON core_meta.plugin_cross_plugin_grant FOR ALL TO s21r2_migrator USING (true) WITH CHECK (true);
CREATE POLICY pol_r2_backup_migrator ON core_meta.plugin_db_backup FOR SELECT TO s21r2_migrator USING (true);
CREATE POLICY pol_r2_restore_migrator ON core_meta.plugin_db_restore_run FOR SELECT TO s21r2_migrator USING (true);
CREATE POLICY pol_r2_audit_migrator ON core_meta.plugin_db_audit FOR INSERT TO s21r2_migrator WITH CHECK (true);
CREATE POLICY pol_r2_audit_migrator_select ON core_meta.plugin_db_audit FOR SELECT TO s21r2_migrator USING (true);

-- ---------------------------------------------------------------------------
-- 5. Grants core_meta/core_read (DES-DB 0.4 section 5.5)
-- ---------------------------------------------------------------------------
GRANT USAGE ON SCHEMA core_meta TO s21r2_app, s21r2_platform, s21r2_migrator;
GRANT SELECT, INSERT, UPDATE, DELETE
    ON core_meta.plugin_db_credential,
       core_meta.plugin_db_secret,
       core_meta.plugin_db_role_binding,
       core_meta.plugin_db_policy,
       core_meta.plugin_cross_plugin_grant,
       core_meta.plugin_migration_run,
       core_meta.plugin_db_backup,
       core_meta.plugin_db_restore_run,
       core_meta.plugin_db_health
    TO s21r2_app;
GRANT SELECT, INSERT ON core_meta.plugin_db_audit TO s21r2_app;

-- M-04: bigserial sequence grant is mandatory for audit insert.
GRANT USAGE, SELECT ON SEQUENCE core_meta.plugin_db_audit_id_seq
    TO s21r2_app, s21r2_migrator;

GRANT SELECT
    ON core_meta.plugin_db_credential,
       core_meta.plugin_db_role_binding,
       core_meta.plugin_db_audit,
       core_meta.plugin_cross_plugin_grant,
       core_meta.plugin_migration_run,
       core_meta.plugin_db_backup,
       core_meta.plugin_db_restore_run,
       core_meta.plugin_db_health
    TO s21r2_platform;
GRANT SELECT, INSERT, UPDATE ON core_meta.plugin_db_policy TO s21r2_platform;
GRANT SELECT, INSERT ON core_meta.plugin_migration_run TO s21r2_migrator;
GRANT SELECT, INSERT, UPDATE ON core_meta.plugin_cross_plugin_grant TO s21r2_migrator;
GRANT SELECT ON core_meta.plugin_db_backup, core_meta.plugin_db_restore_run TO s21r2_migrator;
GRANT INSERT, SELECT ON core_meta.plugin_db_audit TO s21r2_migrator;
REVOKE ALL ON SCHEMA core_meta FROM PUBLIC;

GRANT USAGE ON SCHEMA core_read TO s21r2_a_reader, s21r2_b_reader;
GRANT USAGE ON SCHEMA public TO s21r2_meta;
GRANT SELECT (tenant_id, user_id, primary_branch_id, primary_department_id,
              member_branch_ids, managed_branch_ids, department_ids, version, updated_at)
    ON public.core_user_scope TO s21r2_meta;
GRANT SELECT (tenant_id, manager_user_id, subordinate_user_id, source, updated_at)
    ON public.core_user_manager_edge TO s21r2_meta;
GRANT SELECT (tenant_id, ancestor_id, descendant_id, depth)
    ON public.core_department_closure TO s21r2_meta;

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
ALTER FUNCTION public.op_plugin_tenant() OWNER TO s21r2_meta;
REVOKE ALL ON FUNCTION public.op_plugin_tenant() FROM PUBLIC;
GRANT EXECUTE ON FUNCTION public.op_plugin_tenant() TO s21r2_a_reader, s21r2_b_reader;

CREATE VIEW core_read.user_scope_v WITH (security_barrier = true) AS
SELECT s.user_id, s.primary_branch_id, s.primary_department_id,
       s.member_branch_ids, s.managed_branch_ids, s.department_ids,
       s.version, s.updated_at
FROM public.core_user_scope s
WHERE s.tenant_id = public.op_plugin_tenant();
ALTER VIEW core_read.user_scope_v OWNER TO s21r2_meta;
REVOKE ALL ON core_read.user_scope_v FROM PUBLIC;
GRANT SELECT ON core_read.user_scope_v TO s21r2_a_reader, s21r2_b_reader;

CREATE VIEW core_read.user_manager_edge_v WITH (security_barrier = true) AS
SELECT e.manager_user_id, e.subordinate_user_id, e.source, e.updated_at
FROM public.core_user_manager_edge e
WHERE e.tenant_id = public.op_plugin_tenant();
ALTER VIEW core_read.user_manager_edge_v OWNER TO s21r2_meta;
REVOKE ALL ON core_read.user_manager_edge_v FROM PUBLIC;
GRANT SELECT ON core_read.user_manager_edge_v TO s21r2_a_reader, s21r2_b_reader;

CREATE VIEW core_read.department_closure_v WITH (security_barrier = true) AS
SELECT c.ancestor_id, c.descendant_id, c.depth
FROM public.core_department_closure c
WHERE c.tenant_id = public.op_plugin_tenant();
ALTER VIEW core_read.department_closure_v OWNER TO s21r2_meta;
REVOKE ALL ON core_read.department_closure_v FROM PUBLIC;
GRANT SELECT ON core_read.department_closure_v TO s21r2_a_reader, s21r2_b_reader;

-- ---------------------------------------------------------------------------
-- 6. Plugin schemas / tables / grants
-- ---------------------------------------------------------------------------
CREATE SCHEMA tenant_a1a1a1a_employee AUTHORIZATION s21r2_a_employee_owner;
CREATE SCHEMA tenant_a1a1a1a_attendance AUTHORIZATION s21r2_a_attendance_owner;
CREATE SCHEMA tenant_b2b2b2b_employee AUTHORIZATION s21r2_b_employee_owner;
CREATE SCHEMA tenant_b2b2b2b_attendance AUTHORIZATION s21r2_b_attendance_owner;
CREATE SCHEMA tenant_a1a1a1a_dropme AUTHORIZATION s21r2_a_employee_owner;

CREATE TABLE tenant_a1a1a1a_employee.plg_employee_profiles (
    tenant_id uuid NOT NULL,
    id uuid NOT NULL,
    employee_code varchar(40) NOT NULL,
    full_name varchar(200) NOT NULL,
    user_id uuid,
    status varchar(20) NOT NULL,
    employee_type varchar(30) NOT NULL,
    exit_date date,
    updated_at timestamptz NOT NULL DEFAULT now(),
    PRIMARY KEY (tenant_id, id)
);
CREATE TABLE tenant_a1a1a1a_attendance.plg_attendance_records (
    tenant_id uuid NOT NULL,
    id uuid NOT NULL,
    employee_id uuid NOT NULL,
    check_in timestamptz,
    PRIMARY KEY (tenant_id, id)
);
CREATE TABLE tenant_b2b2b2b_employee.plg_employee_profiles (
    tenant_id uuid NOT NULL,
    id uuid NOT NULL,
    employee_code varchar(40) NOT NULL,
    full_name varchar(200) NOT NULL,
    user_id uuid,
    status varchar(20) NOT NULL,
    employee_type varchar(30) NOT NULL,
    exit_date date,
    updated_at timestamptz NOT NULL DEFAULT now(),
    PRIMARY KEY (tenant_id, id)
);
CREATE TABLE tenant_b2b2b2b_attendance.plg_attendance_records (
    tenant_id uuid NOT NULL,
    id uuid NOT NULL,
    employee_id uuid NOT NULL,
    check_in timestamptz,
    PRIMARY KEY (tenant_id, id)
);
CREATE TABLE tenant_a1a1a1a_dropme.plg_dropme (id integer PRIMARY KEY);

ALTER TABLE tenant_a1a1a1a_employee.plg_employee_profiles OWNER TO s21r2_a_employee_owner;
ALTER TABLE tenant_a1a1a1a_attendance.plg_attendance_records OWNER TO s21r2_a_attendance_owner;
ALTER TABLE tenant_b2b2b2b_employee.plg_employee_profiles OWNER TO s21r2_b_employee_owner;
ALTER TABLE tenant_b2b2b2b_attendance.plg_attendance_records OWNER TO s21r2_b_attendance_owner;
ALTER TABLE tenant_a1a1a1a_dropme.plg_dropme OWNER TO s21r2_a_employee_owner;

INSERT INTO tenant_a1a1a1a_employee.plg_employee_profiles
    (tenant_id, id, employee_code, full_name, user_id, status, employee_type)
VALUES
 ('a1a1a1a1-1111-4111-8111-a1a1a1a1a1a1','a0000000-0000-4000-8000-000000000101','A-001','Tran A One','a0000000-0000-4000-8000-000000000001','ACTIVE','FULL_TIME'),
 ('a1a1a1a1-1111-4111-8111-a1a1a1a1a1a1','a0000000-0000-4000-8000-000000000102','A-002','Tran A Two','a0000000-0000-4000-8000-000000000002','ACTIVE','FULL_TIME'),
 ('b2b2b2b2-2222-4222-8222-b2b2b2b2b2b2','b0000000-0000-4000-8000-000000000101','B-LEAK','Mislabeled B Row',NULL,'ACTIVE','FULL_TIME');
INSERT INTO tenant_a1a1a1a_attendance.plg_attendance_records
    (tenant_id, id, employee_id, check_in)
VALUES
 ('a1a1a1a1-1111-4111-8111-a1a1a1a1a1a1','a0000000-0000-4000-8000-000000000201','a0000000-0000-4000-8000-000000000101', now());
INSERT INTO tenant_b2b2b2b_employee.plg_employee_profiles
    (tenant_id, id, employee_code, full_name, user_id, status, employee_type)
VALUES
 ('b2b2b2b2-2222-4222-8222-b2b2b2b2b2b2','b0000000-0000-4000-8000-000000000101','B-001','Le B One','b0000000-0000-4000-8000-000000000001','ACTIVE','FULL_TIME');
INSERT INTO tenant_b2b2b2b_attendance.plg_attendance_records
    (tenant_id, id, employee_id, check_in)
VALUES
 ('b2b2b2b2-2222-4222-8222-b2b2b2b2b2b2','b0000000-0000-4000-8000-000000000201','b0000000-0000-4000-8000-000000000101', now());
INSERT INTO tenant_a1a1a1a_dropme.plg_dropme (id) VALUES (1);

-- Plugin app grants: USAGE + DML only, no CREATE.
GRANT USAGE ON SCHEMA tenant_a1a1a1a_employee TO s21r2_a_employee_app, s21r2_a_attendance_app, s21r2_a_employee_backup;
GRANT USAGE ON SCHEMA tenant_a1a1a1a_attendance TO s21r2_a_attendance_app, s21r2_a_attendance_backup;
GRANT USAGE ON SCHEMA tenant_b2b2b2b_employee TO s21r2_b_employee_app, s21r2_b_attendance_app;
GRANT USAGE ON SCHEMA tenant_b2b2b2b_attendance TO s21r2_b_attendance_app;
REVOKE CREATE ON SCHEMA tenant_a1a1a1a_employee, tenant_a1a1a1a_attendance,
    tenant_b2b2b2b_employee, tenant_b2b2b2b_attendance, tenant_a1a1a1a_dropme FROM PUBLIC;

GRANT SELECT, INSERT, UPDATE, DELETE
    ON ALL TABLES IN SCHEMA tenant_a1a1a1a_employee TO s21r2_a_employee_app;
GRANT SELECT, INSERT, UPDATE, DELETE
    ON ALL TABLES IN SCHEMA tenant_a1a1a1a_attendance TO s21r2_a_attendance_app;
GRANT SELECT, INSERT, UPDATE, DELETE
    ON ALL TABLES IN SCHEMA tenant_b2b2b2b_employee TO s21r2_b_employee_app;
GRANT SELECT, INSERT, UPDATE, DELETE
    ON ALL TABLES IN SCHEMA tenant_b2b2b2b_attendance TO s21r2_b_attendance_app;

-- Backup role: SELECT only.
GRANT SELECT ON ALL TABLES IN SCHEMA tenant_a1a1a1a_employee TO s21r2_a_employee_backup;
GRANT SELECT ON ALL TABLES IN SCHEMA tenant_a1a1a1a_attendance TO s21r2_a_attendance_backup;

-- Source column grants for the contract view owner (DES-DB section 7.5 Phase 0).
GRANT USAGE ON SCHEMA tenant_a1a1a1a_employee TO s21r2_meta;
GRANT SELECT (tenant_id, id, employee_code, full_name, user_id, status,
              employee_type, exit_date, updated_at)
    ON tenant_a1a1a1a_employee.plg_employee_profiles TO s21r2_meta;

-- ---------------------------------------------------------------------------
-- 7. Q13 functions: schema fingerprint + backup proof gate
-- ---------------------------------------------------------------------------
CREATE OR REPLACE FUNCTION core_meta.op_schema_fingerprint(p_schema text)
RETURNS text
LANGUAGE sql
STABLE
SECURITY DEFINER
SET search_path = pg_catalog, core_meta
AS $$
    SELECT encode(sha256(convert_to(coalesce(string_agg(
        c.relname || ':' || a.attname || ':' ||
        format_type(a.atttypid, a.atttypmod) || ':' || a.attnotnull::text,
        '|' ORDER BY c.relname, a.attnum), ''), 'UTF8')), 'hex')
    FROM pg_class c
    JOIN pg_namespace n ON n.oid = c.relnamespace
    JOIN pg_attribute a ON a.attrelid = c.oid AND a.attnum > 0 AND NOT a.attisdropped
    WHERE n.nspname = p_schema
      AND c.relkind IN ('r','p','S')
      AND c.relname <> 'plugin_schema_history';
$$;
ALTER FUNCTION core_meta.op_schema_fingerprint(text) OWNER TO s21r2_meta;
REVOKE ALL ON FUNCTION core_meta.op_schema_fingerprint(text) FROM PUBLIC;
GRANT EXECUTE ON FUNCTION core_meta.op_schema_fingerprint(text)
    TO s21r2_app, s21r2_migrator, s21r2_control;

CREATE OR REPLACE FUNCTION core_meta.op_assert_backup_proof(
    p_tenant uuid,
    p_plugin text,
    p_schema text,
    p_operation text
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

    SELECT * INTO v_backup
      FROM core_meta.plugin_db_backup b
     WHERE b.tenant_id = p_tenant
       AND b.plugin_key = p_plugin
       AND b.schema_name = p_schema
       AND b.status IN ('VERIFIED','RESTORED')
     ORDER BY b.taken_at DESC
     LIMIT 1;

    IF NOT FOUND THEN
        RAISE EXCEPTION 'PLUGIN_DB_BACKUP_PROOF_REQUIRED'
            USING ERRCODE = 'P0001',
                  DETAIL = format('operation=%s tenant=%s plugin=%s schema=%s',
                                  p_operation, p_tenant, p_plugin, p_schema);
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
    IF v_backup.artifact_sha256 !~ '^[0-9a-f]{64}$'
       OR v_backup.verified_at IS NULL
       OR v_backup.verification_method IS NULL THEN
        RAISE EXCEPTION 'PLUGIN_DB_BACKUP_PROOF_UNVERIFIABLE'
            USING ERRCODE = 'P0001', DETAIL = format('backup_id=%s', v_backup.id);
    END IF;
    IF v_backup.schema_fingerprint IS DISTINCT FROM
       core_meta.op_schema_fingerprint(p_schema) THEN
        RAISE EXCEPTION 'PLUGIN_DB_BACKUP_PROOF_MISMATCH'
            USING ERRCODE = 'P0001', DETAIL = format('backup_id=%s', v_backup.id);
    END IF;
    RETURN v_backup.id;
END;
$$;
ALTER FUNCTION core_meta.op_assert_backup_proof(uuid, text, text, text) OWNER TO s21r2_meta;
REVOKE ALL ON FUNCTION core_meta.op_assert_backup_proof(uuid, text, text, text) FROM PUBLIC;
GRANT EXECUTE ON FUNCTION core_meta.op_assert_backup_proof(uuid, text, text, text)
    TO s21r2_app, s21r2_migrator, s21r2_control;

-- ---------------------------------------------------------------------------
-- 8. Provision contract view via provisioner -> migrator -> owner/meta (M-05)
-- ---------------------------------------------------------------------------
BEGIN;
SET LOCAL ROLE s21r2_provisioner;
SET LOCAL ROLE s21r2_migrator;
SET LOCAL ROLE s21r2_a_employee_owner;
GRANT USAGE ON SCHEMA tenant_a1a1a1a_employee TO s21r2_meta;
GRANT CREATE ON SCHEMA tenant_a1a1a1a_employee TO s21r2_meta;
RESET ROLE;
SET LOCAL ROLE s21r2_migrator;
SET LOCAL ROLE s21r2_meta;
CREATE OR REPLACE VIEW tenant_a1a1a1a_employee.api_employee_identity_v
WITH (security_barrier = true)
AS
SELECT p.id AS employee_id,
       p.employee_code,
       p.full_name,
       p.user_id,
       p.status,
       p.employee_type,
       p.exit_date,
       p.updated_at
FROM tenant_a1a1a1a_employee.plg_employee_profiles p
WHERE p.tenant_id = public.op_plugin_tenant();
RESET ROLE;
SET LOCAL ROLE s21r2_migrator;
SET LOCAL ROLE s21r2_a_employee_owner;
REVOKE CREATE ON SCHEMA tenant_a1a1a1a_employee FROM s21r2_meta;
GRANT USAGE ON SCHEMA tenant_a1a1a1a_employee TO s21r2_a_attendance_app;
RESET ROLE;
SET LOCAL ROLE s21r2_migrator;
SET LOCAL ROLE s21r2_meta;
GRANT SELECT ON tenant_a1a1a1a_employee.api_employee_identity_v TO s21r2_a_attendance_app;
RESET ROLE;
SET LOCAL ROLE s21r2_migrator;
INSERT INTO core_meta.plugin_cross_plugin_grant
    (tenant_id, consumer_plugin, producer_plugin, contract_name, contract_version,
     view_name, columns, status, granted_by)
VALUES
    ('a1a1a1a1-1111-4111-8111-a1a1a1a1a1a1', 'attendance', 'employee', 'employee.identity', '1.0',
     'api_employee_identity_v',
     '["employee_id","employee_code","full_name","user_id","status","employee_type","exit_date","updated_at"]'::jsonb,
     'ACTIVE', current_user)
ON CONFLICT (tenant_id, consumer_plugin, producer_plugin, contract_name, contract_version)
DO UPDATE SET status = 'ACTIVE', revoked_at = NULL, granted_at = now(), granted_by = current_user;
RESET ROLE;
COMMIT;

-- ---------------------------------------------------------------------------
-- 9. Dynamic direct roles: created NOLOGIN by control, DBA settings, then LOGIN
-- ---------------------------------------------------------------------------
-- Openerp_app already has SET ROLE control; control has admin on stable roles.
BEGIN;
SET LOCAL ROLE s21r2_control;
CREATE ROLE s21r2_pdb_a_emp_g1 NOLOGIN NOSUPERUSER NOBYPASSRLS NOCREATEDB NOCREATEROLE
    INHERIT CONNECTION LIMIT 5 VALID UNTIL '2030-01-01';
GRANT s21r2_a_employee_app TO s21r2_pdb_a_emp_g1;
GRANT s21r2_a_reader TO s21r2_pdb_a_emp_g1;
ALTER ROLE s21r2_pdb_a_emp_g1 SET search_path = tenant_a1a1a1a_employee, pg_catalog;
ALTER ROLE s21r2_pdb_a_emp_g1 SET statement_timeout = '3000ms';
ALTER ROLE s21r2_pdb_a_emp_g1 SET lock_timeout = '2000ms';
ALTER ROLE s21r2_pdb_a_emp_g1 SET idle_in_transaction_session_timeout = '10000ms';
ALTER ROLE s21r2_pdb_a_emp_g1 SET application_name = 'openerp:a1a1a1a:employee';

CREATE ROLE s21r2_pdb_a_att_g1 NOLOGIN NOSUPERUSER NOBYPASSRLS NOCREATEDB NOCREATEROLE
    INHERIT CONNECTION LIMIT 5 VALID UNTIL '2030-01-01';
GRANT s21r2_a_attendance_app TO s21r2_pdb_a_att_g1;
GRANT s21r2_a_reader TO s21r2_pdb_a_att_g1;
ALTER ROLE s21r2_pdb_a_att_g1 SET search_path = tenant_a1a1a1a_attendance, pg_catalog;
ALTER ROLE s21r2_pdb_a_att_g1 SET statement_timeout = '3000ms';
ALTER ROLE s21r2_pdb_a_att_g1 SET lock_timeout = '2000ms';
ALTER ROLE s21r2_pdb_a_att_g1 SET idle_in_transaction_session_timeout = '10000ms';
ALTER ROLE s21r2_pdb_a_att_g1 SET application_name = 'openerp:a1a1a1a:attendance';

CREATE ROLE s21r2_pdb_a_emp_g2 NOLOGIN NOSUPERUSER NOBYPASSRLS NOCREATEDB NOCREATEROLE
    INHERIT CONNECTION LIMIT 5 VALID UNTIL '2030-01-01';
GRANT s21r2_a_employee_app TO s21r2_pdb_a_emp_g2;
GRANT s21r2_a_reader TO s21r2_pdb_a_emp_g2;
ALTER ROLE s21r2_pdb_a_emp_g2 SET search_path = tenant_a1a1a1a_employee, pg_catalog;
ALTER ROLE s21r2_pdb_a_emp_g2 SET statement_timeout = '3000ms';
ALTER ROLE s21r2_pdb_a_emp_g2 SET lock_timeout = '2000ms';
ALTER ROLE s21r2_pdb_a_emp_g2 SET idle_in_transaction_session_timeout = '10000ms';
ALTER ROLE s21r2_pdb_a_emp_g2 SET application_name = 'openerp:a1a1a1a:employee:g2';

CREATE ROLE s21r2_pdb_b_emp_g1 NOLOGIN NOSUPERUSER NOBYPASSRLS NOCREATEDB NOCREATEROLE
    INHERIT CONNECTION LIMIT 5 VALID UNTIL '2030-01-01';
GRANT s21r2_b_employee_app TO s21r2_pdb_b_emp_g1;
GRANT s21r2_b_reader TO s21r2_pdb_b_emp_g1;
ALTER ROLE s21r2_pdb_b_emp_g1 SET search_path = tenant_b2b2b2b_employee, pg_catalog;
ALTER ROLE s21r2_pdb_b_emp_g1 SET statement_timeout = '3000ms';
ALTER ROLE s21r2_pdb_b_emp_g1 SET lock_timeout = '2000ms';
ALTER ROLE s21r2_pdb_b_emp_g1 SET idle_in_transaction_session_timeout = '10000ms';
ALTER ROLE s21r2_pdb_b_emp_g1 SET application_name = 'openerp:b2b2b2b:employee';

CREATE ROLE s21r2_pbk_a_emp_r1 NOLOGIN NOSUPERUSER NOBYPASSRLS NOCREATEDB NOCREATEROLE
    CONNECTION LIMIT 1 VALID UNTIL '2030-01-01';
GRANT s21r2_a_employee_backup TO s21r2_pbk_a_emp_r1;
ALTER ROLE s21r2_pbk_a_emp_r1 SET search_path = tenant_a1a1a1a_employee, pg_catalog;
ALTER ROLE s21r2_pbk_a_emp_r1 SET statement_timeout = '0';
ALTER ROLE s21r2_pbk_a_emp_r1 SET application_name = 'openerp-backup:a1a1a1a:employee:r0000001';

CREATE ROLE s21r2_pbk_a_emp_expired NOLOGIN NOSUPERUSER NOBYPASSRLS NOCREATEDB NOCREATEROLE
    CONNECTION LIMIT 1 VALID UNTIL '2020-01-01';
GRANT s21r2_a_employee_backup TO s21r2_pbk_a_emp_expired;
ALTER ROLE s21r2_pbk_a_emp_expired SET search_path = tenant_a1a1a1a_employee, pg_catalog;

CREATE ROLE s21r2_prs_a_emp_r1 NOLOGIN NOSUPERUSER NOBYPASSRLS NOCREATEDB NOCREATEROLE
    INHERIT CONNECTION LIMIT 1 VALID UNTIL '2030-01-01';
GRANT s21r2_a_employee_owner TO s21r2_prs_a_emp_r1 WITH INHERIT TRUE;
ALTER ROLE s21r2_prs_a_emp_r1 SET search_path = tenant_a1a1a1a_employee, pg_catalog;
ALTER ROLE s21r2_prs_a_emp_r1 SET statement_timeout = '0';
ALTER ROLE s21r2_prs_a_emp_r1 SET application_name = 'openerp-restore:a1a1a1a:employee:r0000001';
RESET ROLE;
COMMIT;

-- DBA/superuser settings job (M-01/M-02): SUSET values applied while role is NOLOGIN.
ALTER ROLE s21r2_pdb_a_emp_g1 SET log_statement = 'all';
ALTER ROLE s21r2_pdb_a_emp_g1 SET log_parameter_max_length = 0;
ALTER ROLE s21r2_pdb_a_emp_g1 SET log_min_duration_statement = -1;
ALTER ROLE s21r2_pdb_a_att_g1 SET log_statement = 'all';
ALTER ROLE s21r2_pdb_a_att_g1 SET log_parameter_max_length = 0;
ALTER ROLE s21r2_pdb_a_att_g1 SET log_min_duration_statement = -1;
ALTER ROLE s21r2_pdb_a_emp_g2 SET log_statement = 'all';
ALTER ROLE s21r2_pdb_a_emp_g2 SET log_parameter_max_length = 0;
ALTER ROLE s21r2_pdb_a_emp_g2 SET log_min_duration_statement = -1;
ALTER ROLE s21r2_pdb_b_emp_g1 SET log_statement = 'all';
ALTER ROLE s21r2_pdb_b_emp_g1 SET log_parameter_max_length = 0;
ALTER ROLE s21r2_pdb_b_emp_g1 SET log_min_duration_statement = -1;
ALTER ROLE s21r2_pbk_a_emp_r1 SET log_statement = 'all';
ALTER ROLE s21r2_pbk_a_emp_r1 SET log_parameter_max_length = 0;
ALTER ROLE s21r2_pbk_a_emp_r1 SET log_min_duration_statement = -1;
ALTER ROLE s21r2_pbk_a_emp_expired SET log_statement = 'all';
ALTER ROLE s21r2_pbk_a_emp_expired SET log_parameter_max_length = 0;
ALTER ROLE s21r2_pbk_a_emp_expired SET log_min_duration_statement = -1;
ALTER ROLE s21r2_prs_a_emp_r1 SET log_statement = 'all';
ALTER ROLE s21r2_prs_a_emp_r1 SET log_parameter_max_length = 0;
ALTER ROLE s21r2_prs_a_emp_r1 SET log_min_duration_statement = -1;
ALTER ROLE s21r2_provisioner SET log_statement = 'ddl';
ALTER ROLE s21r2_provisioner SET log_parameter_max_length = 0;
ALTER ROLE s21r2_provisioner SET log_min_duration_statement = -1;
ALTER ROLE s21r2_provisioner SET statement_timeout = 0;

-- Bindings: settings APPLIED, then control makes LOGIN.
INSERT INTO core_meta.plugin_db_role_binding
    (role_name, tenant_id, plugin_key, schema_name, status, settings_status,
     settings_applied_at, settings_applied_by, valid_until)
VALUES
 ('s21r2_pdb_a_emp_g1','a1a1a1a1-1111-4111-8111-a1a1a1a1a1a1','employee','tenant_a1a1a1a_employee','ACTIVE','APPLIED',now(),'openerp_dba_job','2030-01-01'),
 ('s21r2_pdb_a_att_g1','a1a1a1a1-1111-4111-8111-a1a1a1a1a1a1','attendance','tenant_a1a1a1a_attendance','ACTIVE','APPLIED',now(),'openerp_dba_job','2030-01-01'),
 ('s21r2_pdb_a_emp_g2','a1a1a1a1-1111-4111-8111-a1a1a1a1a1a1','employee','tenant_a1a1a1a_employee','ACTIVE','APPLIED',now(),'openerp_dba_job','2030-01-01'),
 ('s21r2_pdb_b_emp_g1','b2b2b2b2-2222-4222-8222-b2b2b2b2b2b2','employee','tenant_b2b2b2b_employee','ACTIVE','APPLIED',now(),'openerp_dba_job','2030-01-01');

BEGIN;
SET LOCAL ROLE s21r2_control;
ALTER ROLE s21r2_pdb_a_emp_g1 LOGIN;
ALTER ROLE s21r2_pdb_a_att_g1 LOGIN;
ALTER ROLE s21r2_pdb_a_emp_g2 LOGIN;
ALTER ROLE s21r2_pdb_b_emp_g1 LOGIN;
ALTER ROLE s21r2_pbk_a_emp_r1 LOGIN;
ALTER ROLE s21r2_prs_a_emp_r1 LOGIN;
-- Expired backup role is intentionally NOT made LOGIN: TTL fail-closed.
RESET ROLE;
COMMIT;

-- Credential rows (metadata only; no real secret).
INSERT INTO core_meta.plugin_db_credential
    (tenant_id, plugin_key, role_name, schema_name, generation, status,
     secret_ref, secret_fingerprint, expires_at, created_by)
VALUES
 ('a1a1a1a1-1111-4111-8111-a1a1a1a1a1a1','employee','s21r2_pdb_a_emp_g1','tenant_a1a1a1a_employee',1,'ACTIVE','vault:s21-r2/placeholder-1','hmac-placeholder-1',now() + interval '1 hour','review-setup'),
 ('a1a1a1a1-1111-4111-8111-a1a1a1a1a1a1','attendance','s21r2_pdb_a_att_g1','tenant_a1a1a1a_attendance',1,'ACTIVE','vault:s21-r2/placeholder-2','hmac-placeholder-2',now() + interval '1 hour','review-setup'),
 ('a1a1a1a1-1111-4111-8111-a1a1a1a1a1a1','employee','s21r2_pdb_a_emp_g2','tenant_a1a1a1a_employee',2,'ACTIVE','vault:s21-r2/placeholder-3','hmac-placeholder-3',now() + interval '1 hour','review-setup'),
 ('b2b2b2b2-2222-4222-8222-b2b2b2b2b2b2','employee','s21r2_pdb_b_emp_g1','tenant_b2b2b2b_employee',1,'ACTIVE','vault:s21-r2/placeholder-4','hmac-placeholder-4',now() + interval '1 hour','review-setup');

-- ---------------------------------------------------------------------------
-- 10. Probes: quoted search_path (M-03 contrast), rogue (no binding),
--     bad provisioner (M-05 negative), and Q13 test schemas/data.
-- ---------------------------------------------------------------------------
CREATE ROLE s21r2_sp_quoted LOGIN NOSUPERUSER NOBYPASSRLS NOCREATEDB NOCREATEROLE;
ALTER ROLE s21r2_sp_quoted SET search_path = 'tenant_a1a1a1a_employee, pg_catalog';
GRANT USAGE ON SCHEMA tenant_a1a1a1a_employee TO s21r2_sp_quoted;
GRANT SELECT ON tenant_a1a1a1a_employee.plg_employee_profiles TO s21r2_sp_quoted;

GRANT s21r2_a_reader TO s21r2_rogue;

-- Backup policy default and plugin policy for max-age override test.
INSERT INTO core_meta.plugin_db_policy (tenant_id, plugin_key, backup_proof_max_age_hours)
VALUES (NULL, NULL, 24);
INSERT INTO core_meta.plugin_db_policy (tenant_id, plugin_key, backup_proof_max_age_hours)
VALUES ('a1a1a1a1-1111-4111-8111-a1a1a1a1a1a1','workflow',1);

-- Backup proofs for Q13. All use the attendance schema fingerprint except mismatch.
INSERT INTO core_meta.plugin_db_backup
    (id, tenant_id, plugin_key, schema_name, encryption, key_id, location_uri,
     backup_role_name, role_settings_status, artifact_sha256, manifest_sha256,
     artifact_size_bytes, schema_fingerprint, table_count, taken_at, deadline_at,
     retention_until, status, verification_method, verified_at, verified_by,
     restore_tested_at, restore_test_status, created_by)
VALUES
 ('b1000000-0000-4000-8000-000000000001','a1a1a1a1-1111-4111-8111-a1a1a1a1a1a1','attendance','tenant_a1a1a1a_attendance','AGE_X25519','backup-key-attendance-v1','s3://s21-r2/attendance/valid/','s21r2_pbk_a_emp_r1','APPLIED',
  repeat('a',64), repeat('b',64), 1048576, core_meta.op_schema_fingerprint('tenant_a1a1a1a_attendance'), 1, now(), now() + interval '60 minutes', now() + interval '30 days', 'VERIFIED','CHECKSUM_RECOMPUTE',now(),'verifier',now(),'PASS','review-setup'),
 ('b1000000-0000-4000-8000-000000000002','a1a1a1a1-1111-4111-8111-a1a1a1a1a1a1','attendance_stale','tenant_a1a1a1a_attendance','AGE_X25519','backup-key-attendance-v1','s3://s21-r2/attendance/stale/','s21r2_pbk_a_emp_r1','APPLIED',
  repeat('a',64), repeat('b',64), 1048576, core_meta.op_schema_fingerprint('tenant_a1a1a1a_attendance'), 1, now() - interval '48 hours', now() + interval '60 minutes', now() + interval '30 days', 'VERIFIED','CHECKSUM_RECOMPUTE',now(),'verifier',now(),'PASS','review-setup'),
 ('b1000000-0000-4000-8000-000000000003','a1a1a1a1-1111-4111-8111-a1a1a1a1a1a1','attendance_mismatch','tenant_a1a1a1a_attendance','AGE_X25519','backup-key-attendance-v1','s3://s21-r2/attendance/mismatch/','s21r2_pbk_a_emp_r1','APPLIED',
  repeat('a',64), repeat('b',64), 1048576, core_meta.op_schema_fingerprint('tenant_a1a1a1a_employee'), 1, now(), now() + interval '60 minutes', now() + interval '30 days', 'VERIFIED','CHECKSUM_RECOMPUTE',now(),'verifier',now(),'PASS','review-setup'),
 ('b1000000-0000-4000-8000-000000000004','a1a1a1a1-1111-4111-8111-a1a1a1a1a1a1','attendance_unverifiable','tenant_a1a1a1a_attendance','AGE_X25519','backup-key-attendance-v1','s3://s21-r2/attendance/unverifiable/','s21r2_pbk_a_emp_r1','APPLIED',
  'deadbeef', NULL, 1048576, core_meta.op_schema_fingerprint('tenant_a1a1a1a_attendance'), 1, now(), now() + interval '60 minutes', now() + interval '30 days', 'VERIFIED','CHECKSUM_RECOMPUTE',NULL,'verifier',now(),'PASS','review-setup'),
 ('b1000000-0000-4000-8000-000000000005','a1a1a1a1-1111-4111-8111-a1a1a1a1a1a1','attendance_expired','tenant_a1a1a1a_attendance','AGE_X25519','backup-key-attendance-v1','s3://s21-r2/attendance/expired/','s21r2_pbk_a_emp_r1','APPLIED',
  repeat('a',64), repeat('b',64), 1048576, core_meta.op_schema_fingerprint('tenant_a1a1a1a_attendance'), 1, now(), now() + interval '60 minutes', now() + interval '1 day', 'VERIFIED','CHECKSUM_RECOMPUTE',now(),'verifier',now(),'PASS','review-setup'),
 ('b1000000-0000-4000-8000-000000000006','a1a1a1a1-1111-4111-8111-a1a1a1a1a1a1','attendance_future','tenant_a1a1a1a_attendance','AGE_X25519','backup-key-attendance-v1','s3://s21-r2/attendance/future/','s21r2_pbk_a_emp_r1','APPLIED',
  repeat('a',64), repeat('b',64), 1048576, core_meta.op_schema_fingerprint('tenant_a1a1a1a_attendance'), 1, now() + interval '1 hour', now() + interval '60 minutes', now() + interval '30 days', 'VERIFIED','CHECKSUM_RECOMPUTE',now(),'verifier',now(),'PASS','review-setup'),
 -- Deliberately fake "verified" checksum with no real artifact: tests whether gate re-verifies.
 ('b1000000-0000-4000-8000-000000000007','a1a1a1a1-1111-4111-8111-a1a1a1a1a1a1','attendance_checksum_fake','tenant_a1a1a1a_attendance','AGE_X25519','backup-key-attendance-v1','s3://s21-r2/attendance/checksum-fake/','s21r2_pbk_a_emp_r1','APPLIED',
  repeat('f',64), repeat('e',64), 1048576, core_meta.op_schema_fingerprint('tenant_a1a1a1a_attendance'), 1, now(), now() + interval '60 minutes', now() + interval '30 days', 'VERIFIED','CHECKSUM_RECOMPUTE',now(),'verifier',now(),'PASS','review-setup'),
 ('b1000000-0000-4000-8000-000000000008','a1a1a1a1-1111-4111-8111-a1a1a1a1a1a1','workflow','tenant_a1a1a1a_attendance','AGE_X25519','backup-key-attendance-v1','s3://s21-r2/attendance/policy-stale/','s21r2_pbk_a_emp_r1','APPLIED',
  repeat('a',64), repeat('b',64), 1048576, core_meta.op_schema_fingerprint('tenant_a1a1a1a_attendance'), 1, now() - interval '2 hours', now() + interval '60 minutes', now() + interval '30 days', 'VERIFIED','CHECKSUM_RECOMPUTE',now(),'verifier',now(),'PASS','review-setup');
