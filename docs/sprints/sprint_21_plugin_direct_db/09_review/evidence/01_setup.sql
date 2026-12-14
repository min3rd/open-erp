-- REV-S21-001 runtime evidence setup (disposable database s21_review_db)
-- Baseline: develop 86198b68 + design docs 0.2.
-- Role names are prefixed s21r_ to avoid touching the dev cluster roles
-- (openerp_meta/openerp_control/openerp_migrator do not exist in dev).
-- Mapping to DES-DB-S21-001 0.2:
--   s21r_meta       <-> openerp_meta
--   s21r_migrator   <-> openerp_migrator
--   s21r_control    <-> openerp_control
--   s21r_app        <-> openerp_app (disposable clone; real openerp_app is untouched)
--   s21r_platform   <-> openerp_platform (disposable clone)
--   tenant_<id8>_reader / <schema>_app keep the design names.

-- ---------------------------------------------------------------------------
-- 1. Roles
-- ---------------------------------------------------------------------------
CREATE ROLE s21r_meta NOLOGIN NOSUPERUSER NOBYPASSRLS NOCREATEDB NOCREATEROLE;
CREATE ROLE s21r_migrator NOLOGIN NOSUPERUSER NOBYPASSRLS NOCREATEDB NOCREATEROLE;
CREATE ROLE s21r_control NOLOGIN NOSUPERUSER NOBYPASSRLS NOCREATEDB CREATEROLE;
GRANT pg_signal_backend TO s21r_control;

CREATE ROLE s21r_app LOGIN NOSUPERUSER NOBYPASSRLS NOCREATEDB NOCREATEROLE;
CREATE ROLE s21r_platform LOGIN NOSUPERUSER NOBYPASSRLS NOCREATEDB NOCREATEROLE;
CREATE ROLE s21r_rogue LOGIN NOSUPERUSER NOBYPASSRLS NOCREATEDB NOCREATEROLE;

CREATE ROLE tenant_a1a1a1a_reader NOLOGIN NOSUPERUSER NOBYPASSRLS NOCREATEDB NOCREATEROLE;
CREATE ROLE tenant_b2b2b2b_reader NOLOGIN NOSUPERUSER NOBYPASSRLS NOCREATEDB NOCREATEROLE;
CREATE ROLE tenant_a1a1a1a_employee_app NOLOGIN NOSUPERUSER NOBYPASSRLS NOCREATEDB NOCREATEROLE;
CREATE ROLE tenant_a1a1a1a_attendance_app NOLOGIN NOSUPERUSER NOBYPASSRLS NOCREATEDB NOCREATEROLE;
CREATE ROLE tenant_b2b2b2b_employee_app NOLOGIN NOSUPERUSER NOBYPASSRLS NOCREATEDB NOCREATEROLE;
CREATE ROLE tenant_b2b2b2b_attendance_app NOLOGIN NOSUPERUSER NOBYPASSRLS NOCREATEDB NOCREATEROLE;

-- Control-plane memberships (PG16 options).
GRANT s21r_control TO s21r_app WITH INHERIT FALSE, SET TRUE;
GRANT s21r_meta TO s21r_migrator WITH INHERIT FALSE, SET TRUE;

-- openerp_control must be able to administer stable roles but not inherit DML.
GRANT tenant_a1a1a1a_employee_app TO s21r_control WITH ADMIN TRUE, INHERIT FALSE, SET FALSE;
GRANT tenant_a1a1a1a_attendance_app TO s21r_control WITH ADMIN TRUE, INHERIT FALSE, SET FALSE;
GRANT tenant_b2b2b2b_employee_app TO s21r_control WITH ADMIN TRUE, INHERIT FALSE, SET FALSE;
GRANT tenant_b2b2b2b_attendance_app TO s21r_control WITH ADMIN TRUE, INHERIT FALSE, SET FALSE;
GRANT tenant_a1a1a1a_reader TO s21r_control WITH ADMIN TRUE, INHERIT FALSE, SET FALSE;
GRANT tenant_b2b2b2b_reader TO s21r_control WITH ADMIN TRUE, INHERIT FALSE, SET FALSE;

-- ---------------------------------------------------------------------------
-- 2. Core meta/read schemas
-- ---------------------------------------------------------------------------
CREATE SCHEMA core_meta AUTHORIZATION s21r_meta;
CREATE SCHEMA core_read AUTHORIZATION s21r_meta;
REVOKE ALL ON SCHEMA core_meta, core_read FROM PUBLIC;

-- Sprint 19 baseline GUC accessor (only used by core_meta app RLS in this test).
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
-- 3. Core source tables (columns verified against openerp_dev baseline)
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

-- Baseline-style GUC policy (does not protect the plugin path; kept for parity).
CREATE POLICY pol_core_user_scope_tenant ON public.core_user_scope
    FOR ALL TO PUBLIC USING (tenant_id = public.op_current_tenant())
    WITH CHECK (tenant_id = public.op_current_tenant());
CREATE POLICY pol_core_user_manager_edge_tenant ON public.core_user_manager_edge
    FOR ALL TO PUBLIC USING (tenant_id = public.op_current_tenant())
    WITH CHECK (tenant_id = public.op_current_tenant());
CREATE POLICY pol_core_department_closure_tenant ON public.core_department_closure
    FOR ALL TO PUBLIC USING (tenant_id = public.op_current_tenant())
    WITH CHECK (tenant_id = public.op_current_tenant());

-- Named policy for the view owner (DES-DB 6.4); no BYPASSRLS.
CREATE POLICY pol_core_user_scope_meta_read ON public.core_user_scope
    FOR SELECT TO s21r_meta USING (true);
CREATE POLICY pol_core_user_manager_edge_meta_read ON public.core_user_manager_edge
    FOR SELECT TO s21r_meta USING (true);
CREATE POLICY pol_core_department_closure_meta_read ON public.core_department_closure
    FOR SELECT TO s21r_meta USING (true);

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
    data_access_mode varchar(16) NOT NULL DEFAULT 'GATEWAY',
    UNIQUE (tenant_id, plugin_key)
);
INSERT INTO public.tenant_plugins (tenant_id, plugin_key, status, data_access_mode) VALUES
 ('a1a1a1a1-1111-4111-8111-a1a1a1a1a1a1','employee','ACTIVE','DIRECT'),
 ('a1a1a1a1-1111-4111-8111-a1a1a1a1a1a1','attendance','ACTIVE','DIRECT'),
 ('b2b2b2b2-2222-4222-8222-b2b2b2b2b2b2','employee','ACTIVE','DIRECT'),
 ('b2b2b2b2-2222-4222-8222-b2b2b2b2b2b2','attendance','ACTIVE','DIRECT');

-- ---------------------------------------------------------------------------
-- 4. core_meta control-plane tables (DES-DB 3.x)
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
    status varchar(16) NOT NULL CHECK (status IN ('ACTIVE','REVOKED')),
    valid_until timestamptz,
    created_at timestamptz NOT NULL DEFAULT now(),
    revoked_at timestamptz
);
CREATE INDEX idx_plugin_db_role_binding_tenant
    ON core_meta.plugin_db_role_binding (tenant_id, plugin_key, status);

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
    updated_at timestamptz NOT NULL DEFAULT now()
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
    action varchar(32) NOT NULL CHECK (action IN (
        'ISSUE','ROTATE','REVOKE','DENY','EXPIRE','LEAK_DETECTED',
        'POLICY_VIOLATION','MODE_CHANGE','VIEW_GRANT','VIEW_REVOKE')),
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
    id uuid PRIMARY KEY DEFAULT gen_random_uuid(),
    tenant_id uuid NOT NULL,
    plugin_key varchar(100) NOT NULL,
    schema_name varchar(63) NOT NULL,
    backup_ref varchar(255) NOT NULL,
    checksum varchar(80) NOT NULL,
    size_bytes bigint,
    status varchar(16) NOT NULL CHECK (status IN ('REQUESTED','RUNNING','VERIFIED','FAILED','RESTORED')),
    created_at timestamptz NOT NULL DEFAULT now(),
    verified_at timestamptz,
    restored_at timestamptz,
    created_by varchar(128) NOT NULL
);

ALTER SCHEMA core_meta OWNER TO s21r_meta;
ALTER SCHEMA core_read OWNER TO s21r_meta;
ALTER TABLE core_meta.plugin_db_credential OWNER TO s21r_meta;
ALTER TABLE core_meta.plugin_db_secret OWNER TO s21r_meta;
ALTER TABLE core_meta.plugin_db_role_binding OWNER TO s21r_meta;
ALTER TABLE core_meta.plugin_db_policy OWNER TO s21r_meta;
ALTER TABLE core_meta.plugin_db_audit OWNER TO s21r_meta;
ALTER SEQUENCE core_meta.plugin_db_audit_id_seq OWNER TO s21r_meta;
ALTER TABLE core_meta.plugin_migration_run OWNER TO s21r_meta;
ALTER TABLE core_meta.plugin_cross_plugin_grant OWNER TO s21r_meta;
ALTER TABLE core_meta.plugin_db_backup OWNER TO s21r_meta;

-- RLS on core_meta (DES-DB 8). FORCE so the owner is also subject.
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

-- openerp_meta owner policies (USING true) -- no BYPASSRLS.
CREATE POLICY pol_s21_credential_meta ON core_meta.plugin_db_credential
    FOR ALL TO s21r_meta USING (true) WITH CHECK (true);
CREATE POLICY pol_s21_secret_meta ON core_meta.plugin_db_secret
    FOR ALL TO s21r_meta USING (true) WITH CHECK (true);
CREATE POLICY pol_s21_binding_meta ON core_meta.plugin_db_role_binding
    FOR ALL TO s21r_meta USING (true) WITH CHECK (true);
CREATE POLICY pol_s21_policy_meta ON core_meta.plugin_db_policy
    FOR ALL TO s21r_meta USING (true) WITH CHECK (true);
CREATE POLICY pol_s21_audit_meta ON core_meta.plugin_db_audit
    FOR ALL TO s21r_meta USING (true) WITH CHECK (true);
CREATE POLICY pol_s21_migration_meta ON core_meta.plugin_migration_run
    FOR ALL TO s21r_meta USING (true) WITH CHECK (true);
CREATE POLICY pol_s21_cross_grant_meta ON core_meta.plugin_cross_plugin_grant
    FOR ALL TO s21r_meta USING (true) WITH CHECK (true);
CREATE POLICY pol_s21_backup_meta ON core_meta.plugin_db_backup
    FOR ALL TO s21r_meta USING (true) WITH CHECK (true);

-- openerp_app tenant policies.
CREATE POLICY pol_s21_credential_app ON core_meta.plugin_db_credential
    FOR ALL TO s21r_app USING (tenant_id = public.op_current_tenant())
    WITH CHECK (tenant_id = public.op_current_tenant());
CREATE POLICY pol_s21_secret_app ON core_meta.plugin_db_secret
    FOR ALL TO s21r_app USING (tenant_id = public.op_current_tenant())
    WITH CHECK (tenant_id = public.op_current_tenant());
CREATE POLICY pol_s21_binding_app ON core_meta.plugin_db_role_binding
    FOR ALL TO s21r_app USING (tenant_id = public.op_current_tenant())
    WITH CHECK (tenant_id = public.op_current_tenant());
CREATE POLICY pol_s21_policy_app_select ON core_meta.plugin_db_policy
    FOR SELECT TO s21r_app
    USING (tenant_id IS NULL OR tenant_id = public.op_current_tenant());
CREATE POLICY pol_s21_policy_app_insert ON core_meta.plugin_db_policy
    FOR INSERT TO s21r_app
    WITH CHECK (tenant_id = public.op_current_tenant());
CREATE POLICY pol_s21_policy_app_update ON core_meta.plugin_db_policy
    FOR UPDATE TO s21r_app
    USING (tenant_id = public.op_current_tenant())
    WITH CHECK (tenant_id = public.op_current_tenant());
CREATE POLICY pol_s21_audit_app_insert ON core_meta.plugin_db_audit
    FOR INSERT TO s21r_app WITH CHECK (tenant_id = public.op_current_tenant());
CREATE POLICY pol_s21_audit_app_select ON core_meta.plugin_db_audit
    FOR SELECT TO s21r_app USING (tenant_id = public.op_current_tenant());
CREATE POLICY pol_s21_migration_app ON core_meta.plugin_migration_run
    FOR ALL TO s21r_app USING (tenant_id = public.op_current_tenant())
    WITH CHECK (tenant_id = public.op_current_tenant());
CREATE POLICY pol_s21_cross_grant_app ON core_meta.plugin_cross_plugin_grant
    FOR ALL TO s21r_app USING (tenant_id = public.op_current_tenant())
    WITH CHECK (tenant_id = public.op_current_tenant());
CREATE POLICY pol_s21_backup_app ON core_meta.plugin_db_backup
    FOR ALL TO s21r_app USING (tenant_id = public.op_current_tenant())
    WITH CHECK (tenant_id = public.op_current_tenant());

-- openerp_platform named policies (no BYPASSRLS).
CREATE POLICY pol_s21_credential_platform ON core_meta.plugin_db_credential
    FOR SELECT TO s21r_platform USING (true);
CREATE POLICY pol_s21_binding_platform ON core_meta.plugin_db_role_binding
    FOR SELECT TO s21r_platform USING (true);
CREATE POLICY pol_s21_policy_platform ON core_meta.plugin_db_policy
    FOR ALL TO s21r_platform USING (true) WITH CHECK (true);
CREATE POLICY pol_s21_audit_platform ON core_meta.plugin_db_audit
    FOR SELECT TO s21r_platform USING (true);
CREATE POLICY pol_s21_migration_platform ON core_meta.plugin_migration_run
    FOR SELECT TO s21r_platform USING (true);
CREATE POLICY pol_s21_cross_grant_platform ON core_meta.plugin_cross_plugin_grant
    FOR SELECT TO s21r_platform USING (true);
CREATE POLICY pol_s21_backup_platform ON core_meta.plugin_db_backup
    FOR SELECT TO s21r_platform USING (true);

-- openerp_migrator policies for migration/contract provisioning.
CREATE POLICY pol_s21_migration_migrator ON core_meta.plugin_migration_run
    FOR ALL TO s21r_migrator USING (true) WITH CHECK (true);
CREATE POLICY pol_s21_cross_grant_migrator ON core_meta.plugin_cross_plugin_grant
    FOR ALL TO s21r_migrator USING (true) WITH CHECK (true);

-- ---------------------------------------------------------------------------
-- 5. Grants core_meta/core_read (DES-DB 5.4/5.5)
-- ---------------------------------------------------------------------------
GRANT USAGE ON SCHEMA core_meta TO s21r_app, s21r_platform, s21r_migrator;
GRANT SELECT, INSERT, UPDATE, DELETE
    ON core_meta.plugin_db_credential,
       core_meta.plugin_db_secret,
       core_meta.plugin_db_role_binding,
       core_meta.plugin_db_policy,
       core_meta.plugin_cross_plugin_grant,
       core_meta.plugin_migration_run,
       core_meta.plugin_db_backup
    TO s21r_app;
GRANT SELECT, INSERT ON core_meta.plugin_db_audit TO s21r_app;
-- NOTE: DES-DB 5.5 does not grant the bigserial sequence; tested as-is below.
GRANT SELECT
    ON core_meta.plugin_db_credential,
       core_meta.plugin_db_role_binding,
       core_meta.plugin_db_audit,
       core_meta.plugin_cross_plugin_grant,
       core_meta.plugin_migration_run,
       core_meta.plugin_db_backup
    TO s21r_platform;
GRANT SELECT, INSERT, UPDATE ON core_meta.plugin_db_policy TO s21r_platform;
GRANT SELECT, INSERT ON core_meta.plugin_migration_run TO s21r_migrator;
GRANT SELECT, INSERT, UPDATE ON core_meta.plugin_cross_plugin_grant TO s21r_migrator;

GRANT USAGE ON SCHEMA core_read TO tenant_a1a1a1a_reader, tenant_b2b2b2b_reader;
GRANT USAGE ON SCHEMA public TO s21r_meta;
GRANT SELECT (tenant_id, user_id, primary_branch_id, primary_department_id,
              member_branch_ids, managed_branch_ids, department_ids, version, updated_at)
    ON public.core_user_scope TO s21r_meta;
GRANT SELECT (tenant_id, manager_user_id, subordinate_user_id, source, updated_at)
    ON public.core_user_manager_edge TO s21r_meta;
GRANT SELECT (tenant_id, ancestor_id, descendant_id, depth)
    ON public.core_department_closure TO s21r_meta;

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
ALTER FUNCTION public.op_plugin_tenant() OWNER TO s21r_meta;
REVOKE ALL ON FUNCTION public.op_plugin_tenant() FROM PUBLIC;
GRANT EXECUTE ON FUNCTION public.op_plugin_tenant()
    TO tenant_a1a1a1a_reader, tenant_b2b2b2b_reader;

CREATE VIEW core_read.user_scope_v WITH (security_barrier = true) AS
SELECT s.user_id, s.primary_branch_id, s.primary_department_id,
       s.member_branch_ids, s.managed_branch_ids, s.department_ids,
       s.version, s.updated_at
FROM public.core_user_scope s
WHERE s.tenant_id = public.op_plugin_tenant();
ALTER VIEW core_read.user_scope_v OWNER TO s21r_meta;
REVOKE ALL ON core_read.user_scope_v FROM PUBLIC;
GRANT SELECT ON core_read.user_scope_v TO tenant_a1a1a1a_reader, tenant_b2b2b2b_reader;

CREATE VIEW core_read.user_manager_edge_v WITH (security_barrier = true) AS
SELECT e.manager_user_id, e.subordinate_user_id, e.source, e.updated_at
FROM public.core_user_manager_edge e
WHERE e.tenant_id = public.op_plugin_tenant();
ALTER VIEW core_read.user_manager_edge_v OWNER TO s21r_meta;
REVOKE ALL ON core_read.user_manager_edge_v FROM PUBLIC;
GRANT SELECT ON core_read.user_manager_edge_v TO tenant_a1a1a1a_reader, tenant_b2b2b2b_reader;

CREATE VIEW core_read.department_closure_v WITH (security_barrier = true) AS
SELECT c.ancestor_id, c.descendant_id, c.depth
FROM public.core_department_closure c
WHERE c.tenant_id = public.op_plugin_tenant();
ALTER VIEW core_read.department_closure_v OWNER TO s21r_meta;
REVOKE ALL ON core_read.department_closure_v FROM PUBLIC;
GRANT SELECT ON core_read.department_closure_v TO tenant_a1a1a1a_reader, tenant_b2b2b2b_reader;

-- ---------------------------------------------------------------------------
-- 6. Plugin schemas / tables
-- ---------------------------------------------------------------------------
CREATE SCHEMA tenant_a1a1a1a_employee AUTHORIZATION s21r_migrator;
CREATE SCHEMA tenant_a1a1a1a_attendance AUTHORIZATION s21r_migrator;
CREATE SCHEMA tenant_b2b2b2b_employee AUTHORIZATION s21r_migrator;
CREATE SCHEMA tenant_b2b2b2b_attendance AUTHORIZATION s21r_migrator;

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

ALTER TABLE tenant_a1a1a1a_employee.plg_employee_profiles OWNER TO s21r_migrator;
ALTER TABLE tenant_a1a1a1a_attendance.plg_attendance_records OWNER TO s21r_migrator;
ALTER TABLE tenant_b2b2b2b_employee.plg_employee_profiles OWNER TO s21r_migrator;
ALTER TABLE tenant_b2b2b2b_attendance.plg_attendance_records OWNER TO s21r_migrator;

-- Data: schema A also contains one mislabeled tenant B row to prove the view filter.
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

-- Plugin schema grants: USAGE only, no CREATE; DML to own app role.
GRANT USAGE ON SCHEMA tenant_a1a1a1a_employee TO tenant_a1a1a1a_employee_app, tenant_a1a1a1a_attendance_app;
GRANT USAGE ON SCHEMA tenant_a1a1a1a_attendance TO tenant_a1a1a1a_attendance_app;
GRANT USAGE ON SCHEMA tenant_b2b2b2b_employee TO tenant_b2b2b2b_employee_app, tenant_b2b2b2b_attendance_app;
GRANT USAGE ON SCHEMA tenant_b2b2b2b_attendance TO tenant_b2b2b2b_attendance_app;
REVOKE CREATE ON SCHEMA tenant_a1a1a1a_employee, tenant_a1a1a1a_attendance,
    tenant_b2b2b2b_employee, tenant_b2b2b2b_attendance FROM PUBLIC;

GRANT SELECT, INSERT, UPDATE, DELETE
    ON ALL TABLES IN SCHEMA tenant_a1a1a1a_employee TO tenant_a1a1a1a_employee_app;
GRANT SELECT, INSERT, UPDATE, DELETE
    ON ALL TABLES IN SCHEMA tenant_a1a1a1a_attendance TO tenant_a1a1a1a_attendance_app;
GRANT SELECT, INSERT, UPDATE, DELETE
    ON ALL TABLES IN SCHEMA tenant_b2b2b2b_employee TO tenant_b2b2b2b_employee_app;
GRANT SELECT, INSERT, UPDATE, DELETE
    ON ALL TABLES IN SCHEMA tenant_b2b2b2b_attendance TO tenant_b2b2b2b_attendance_app;

-- Source column grants needed for contract view provisioning (section 7.5).
GRANT USAGE ON SCHEMA tenant_a1a1a1a_employee TO s21r_meta;
GRANT SELECT (tenant_id, id, employee_code, full_name, user_id, status,
              employee_type, exit_date, updated_at)
    ON tenant_a1a1a1a_employee.plg_employee_profiles TO s21r_meta;

-- Cross-tenant bindings / credential row (inserted as superuser for setup).
INSERT INTO core_meta.plugin_db_credential
    (tenant_id, plugin_key, role_name, schema_name, generation, status,
     secret_ref, secret_fingerprint, expires_at, created_by)
VALUES
 ('a1a1a1a1-1111-4111-8111-a1a1a1a1a1a1','employee','pdb_a1a1a1a_e1e2e3e4_g00000001',
  'tenant_a1a1a1a_employee',1,'ACTIVE','vault:s21-review/placeholder',
  'hmac-placeholder-fingerprint', now() + interval '1 hour','review-setup'),
 ('b2b2b2b2-2222-4222-8222-b2b2b2b2b2b2','employee','pdb_b2b2b2b_e1e2e3e4_g00000001',
  'tenant_b2b2b2b_employee',1,'ACTIVE','vault:s21-review/placeholder',
  'hmac-placeholder-fingerprint', now() + interval '1 hour','review-setup');
