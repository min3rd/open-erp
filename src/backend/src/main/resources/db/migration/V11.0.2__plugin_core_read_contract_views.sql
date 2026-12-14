-- =====================================================================
-- V11.0.2 — Sprint 21 / Package E: Core-read views, contract-view
-- ownership invariants and audit action widening.
-- Source design: DES-DB-S21-001 0.8 §3.5, §4.1, §5.4, §5.5, §6, §7,
-- §8, §13, §14; ADR-S21-001 0.8 §2.6/§2.8; ADR-S21-002 0.8 §2.9/§2.10.
--
-- Scope:
--   * reassert core_read.user_scope_v / user_manager_edge_v /
--     department_closure_v as security-barrier views filtered by
--     public.op_plugin_tenant(), owned by openerp_meta;
--   * grant the views + op_plugin_tenant() EXECUTE to every existing
--     tenant_<id8>_reader role and revoke any direct Core base-table grant
--     from those reader roles (plugin must never read the base tables);
--   * widen core_meta.plugin_db_audit.action to varchar(64) and add the three
--     first-class contract-view restore actions (S-26) to the CHECK;
--   * fail-closed invariant checks for view ownership/security_barrier,
--     reader least privilege, platform boundary and audit CHECK.
--
-- Idempotency: CREATE OR REPLACE VIEW, repeatable grants, conditional column
-- widening and constraint recreation. The migration does not create
-- tenant/plugin-specific contract views: PluginDbContractViewService owns
-- that runtime provisioning path (DES-DB §7.5).
--
-- Not owning the work: PII columns are granted only by the contract service
-- after its fail-closed preflight; this migration never grants plugin tables
-- to plugin roles.
-- =====================================================================

-- ---------------------------------------------------------------------
-- 0. Fail-closed prerequisites (V11.0.0 must have run)
-- ---------------------------------------------------------------------
DO $$
BEGIN
    IF to_regclass('core_read.user_scope_v') IS NULL
       OR to_regclass('core_read.user_manager_edge_v') IS NULL
       OR to_regclass('core_read.department_closure_v') IS NULL THEN
        RAISE EXCEPTION 'PLUGIN_DB_CORE_READ_MISSING: V11.0.0 core_read views are required'
            USING ERRCODE = 'P0001';
    END IF;

    IF to_regclass('core_meta.plugin_db_audit') IS NULL THEN
        RAISE EXCEPTION 'PLUGIN_DB_CONTROL_PLANE_INCOMPLETE: core_meta.plugin_db_audit is required'
            USING ERRCODE = 'P0001';
    END IF;

    IF NOT EXISTS (SELECT 1 FROM pg_roles WHERE rolname = 'openerp_meta') THEN
        RAISE EXCEPTION 'PLUGIN_DB_CONTROL_ROLE_MISSING: openerp_meta is required'
            USING ERRCODE = 'P0001';
    END IF;

    IF to_regclass('public.core_user_scope') IS NULL
       OR to_regclass('public.core_user_manager_edge') IS NULL
       OR to_regclass('public.core_department_closure') IS NULL THEN
        RAISE EXCEPTION 'PLUGIN_DB_CORE_SCHEMA_MISSING: Core scope tables are required'
            USING ERRCODE = 'P0001';
    END IF;
END
$$;

-- ---------------------------------------------------------------------
-- 1. Core-read views (§6) — owner openerp_meta, security_barrier, tenant
--    filter through session_user mapping (never a client GUC).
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

-- Source columns for the view owner. openerp_meta is NOBYPASSRLS; the named
-- SELECT policies below are only needed when the source table already has RLS.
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
        DROP POLICY IF EXISTS pol_core_user_manager_edge_meta_read
            ON public.core_user_manager_edge;
        CREATE POLICY pol_core_user_manager_edge_meta_read
            ON public.core_user_manager_edge FOR SELECT TO openerp_meta USING (true);
    END IF;
    IF (SELECT relrowsecurity FROM pg_class
         WHERE oid = 'public.core_department_closure'::regclass) THEN
        DROP POLICY IF EXISTS pol_core_department_closure_meta_read
            ON public.core_department_closure;
        CREATE POLICY pol_core_department_closure_meta_read
            ON public.core_department_closure FOR SELECT TO openerp_meta USING (true);
    END IF;
END
$$;

-- ---------------------------------------------------------------------
-- 2. Tenant reader grants (§5.4) — lazily created per tenant; reassert for
--    every reader role that already exists. Direct Core base-table grants are
--    revoked: the only read path is the tenant-filtered view.
-- ---------------------------------------------------------------------
DO $$
DECLARE
    reader record;
BEGIN
    FOR reader IN
        SELECT rolname
          FROM pg_roles
         WHERE rolname ~ '^tenant_[0-9a-f]{8}_reader$'
    LOOP
        EXECUTE format('GRANT USAGE ON SCHEMA core_read TO %I', reader.rolname);
        EXECUTE format('GRANT SELECT ON core_read.user_scope_v,'
                       ' core_read.user_manager_edge_v,'
                       ' core_read.department_closure_v TO %I', reader.rolname);
        EXECUTE format('GRANT EXECUTE ON FUNCTION public.op_plugin_tenant() TO %I',
                       reader.rolname);
        EXECUTE format('REVOKE ALL ON TABLE public.core_user_scope,'
                       ' public.core_user_manager_edge,'
                       ' public.core_department_closure FROM %I', reader.rolname);
    END LOOP;
END
$$;

-- The mapping function is never executable by PUBLIC.
REVOKE ALL ON FUNCTION public.op_plugin_tenant() FROM PUBLIC;

-- ---------------------------------------------------------------------
-- 3. Audit action widening + contract-view restore actions (S-26, §3.5)
--    `RESTORE_CONTRACT_VIEW_REPROVISION_SKIPPED` is 41 characters, so the
--    column must be varchar(64). Existing CHECK constraints that reference
--    `action` are dropped and replaced by the canonical allowlist.
-- ---------------------------------------------------------------------
DO $$
BEGIN
    IF EXISTS (
        SELECT 1
          FROM information_schema.columns
         WHERE table_schema = 'core_meta'
           AND table_name = 'plugin_db_audit'
           AND column_name = 'action'
           AND (character_maximum_length IS NULL OR character_maximum_length < 64)
    ) THEN
        ALTER TABLE core_meta.plugin_db_audit
            ALTER COLUMN action TYPE varchar(64);
    END IF;
END
$$;

DO $$
DECLARE
    constraint_row record;
BEGIN
    FOR constraint_row IN
        SELECT conname
          FROM pg_constraint
         WHERE conrelid = 'core_meta.plugin_db_audit'::regclass
           AND contype = 'c'
           AND pg_get_constraintdef(oid) LIKE '%action%'
    LOOP
        EXECUTE format('ALTER TABLE core_meta.plugin_db_audit DROP CONSTRAINT %I',
                       constraint_row.conname);
    END LOOP;
END
$$;

ALTER TABLE core_meta.plugin_db_audit
    ADD CONSTRAINT chk_plugin_db_audit_action CHECK (action IN (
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

-- Audit remains append-only for application roles: app/migrator/verifier only
-- INSERT/SELECT (V11.0.0 grants); no UPDATE/DELETE is added here.

-- ---------------------------------------------------------------------
-- 4. Final invariant checks (fail closed)
-- ---------------------------------------------------------------------
DO $$
DECLARE
    v_bad_owner text;
    v_missing_barrier text;
    v_reader_bad_priv text;
    v_action_type text;
    v_action_check text;
    v_platform_bad text;
    v_meta_bad text;
BEGIN
    SELECT string_agg(c.relname, ', ' ORDER BY c.relname)
      INTO v_bad_owner
      FROM pg_class c
      JOIN pg_namespace n ON n.oid = c.relnamespace
     WHERE n.nspname = 'core_read'
       AND c.relkind = 'v'
       AND c.relname IN ('user_scope_v', 'user_manager_edge_v', 'department_closure_v')
       AND pg_get_userbyid(c.relowner) <> 'openerp_meta';
    IF v_bad_owner IS NOT NULL THEN
        RAISE EXCEPTION 'PLUGIN_DB_CORE_READ_INCOMPLETE: view owner mismatch %', v_bad_owner
            USING ERRCODE = 'P0001';
    END IF;

    SELECT string_agg(c.relname, ', ' ORDER BY c.relname)
      INTO v_missing_barrier
      FROM pg_class c
      JOIN pg_namespace n ON n.oid = c.relnamespace
     WHERE n.nspname = 'core_read'
       AND c.relkind = 'v'
       AND c.relname IN ('user_scope_v', 'user_manager_edge_v', 'department_closure_v')
       AND COALESCE(array_to_string(c.reloptions, ','), '') NOT LIKE '%security_barrier=true%';
    IF v_missing_barrier IS NOT NULL THEN
        RAISE EXCEPTION 'PLUGIN_DB_CORE_READ_INCOMPLETE: security_barrier missing on %',
            v_missing_barrier USING ERRCODE = 'P0001';
    END IF;

    IF position('op_plugin_tenant' IN pg_get_viewdef('core_read.user_scope_v'::regclass))
           = 0
       OR position('op_plugin_tenant' IN pg_get_viewdef('core_read.user_manager_edge_v'::regclass))
           = 0
       OR position('op_plugin_tenant' IN pg_get_viewdef('core_read.department_closure_v'::regclass))
           = 0 THEN
        RAISE EXCEPTION 'PLUGIN_DB_CORE_READ_INCOMPLETE: tenant mapping filter missing'
            USING ERRCODE = 'P0001';
    END IF;

    SELECT string_agg(r.rolname, ', ' ORDER BY r.rolname)
      INTO v_reader_bad_priv
      FROM pg_roles r
     WHERE r.rolname ~ '^tenant_[0-9a-f]{8}_reader$'
       AND (
            NOT has_schema_privilege(r.rolname, 'core_read', 'USAGE')
            OR NOT has_table_privilege(r.rolname, 'core_read.user_scope_v', 'SELECT')
            OR NOT has_table_privilege(r.rolname, 'core_read.user_manager_edge_v', 'SELECT')
            OR NOT has_table_privilege(r.rolname, 'core_read.department_closure_v', 'SELECT')
            OR has_table_privilege(r.rolname, 'public.core_user_scope', 'SELECT')
            OR has_table_privilege(r.rolname, 'public.core_user_manager_edge', 'SELECT')
            OR has_table_privilege(r.rolname, 'public.core_department_closure', 'SELECT')
       );
    IF v_reader_bad_priv IS NOT NULL THEN
        RAISE EXCEPTION 'PLUGIN_DB_CORE_READ_INCOMPLETE: reader grants invalid for %',
            v_reader_bad_priv USING ERRCODE = 'P0001';
    END IF;

    SELECT data_type || '(' || COALESCE(character_maximum_length::text, 'unbounded') || ')'
      INTO v_action_type
      FROM information_schema.columns
     WHERE table_schema = 'core_meta'
       AND table_name = 'plugin_db_audit'
       AND column_name = 'action';
    IF v_action_type IS DISTINCT FROM 'character varying(64)' THEN
        RAISE EXCEPTION 'PLUGIN_DB_AUDIT_ACTION_INVALID: action type is %, expected character varying(64)',
            v_action_type USING ERRCODE = 'P0001';
    END IF;

    SELECT pg_get_constraintdef(oid)
      INTO v_action_check
      FROM pg_constraint
     WHERE conrelid = 'core_meta.plugin_db_audit'::regclass
       AND conname = 'chk_plugin_db_audit_action';
    IF v_action_check IS NULL
       OR v_action_check NOT LIKE '%RESTORE_CONTRACT_VIEW_DROP%'
       OR v_action_check NOT LIKE '%RESTORE_CONTRACT_VIEW_REPROVISION%'
       OR v_action_check NOT LIKE '%RESTORE_CONTRACT_VIEW_REPROVISION_SKIPPED%' THEN
        RAISE EXCEPTION 'PLUGIN_DB_AUDIT_ACTION_INVALID: contract-view actions missing'
            USING ERRCODE = 'P0001';
    END IF;

    -- Platform boundary: no secret/key/attestation read, no BYPASSRLS.
    -- openerp_platform is optional on older deployments.
    IF EXISTS (SELECT 1 FROM pg_roles WHERE rolname = 'openerp_platform' AND rolbypassrls) THEN
        RAISE EXCEPTION 'PLUGIN_DB_PLATFORM_BOUNDARY_INVALID: openerp_platform must be NOBYPASSRLS'
            USING ERRCODE = 'P0001';
    END IF;
    IF EXISTS (SELECT 1 FROM pg_roles WHERE rolname = 'openerp_platform') THEN
        SELECT string_agg(t, ', ' ORDER BY t)
          INTO v_platform_bad
          FROM unnest(ARRAY[
                   'plugin_db_secret',
                   'plugin_db_backup_key',
                   'plugin_db_backup_attestation'
               ]) AS u(t)
         WHERE to_regclass('core_meta.' || u.t) IS NOT NULL
           AND has_table_privilege('openerp_platform', 'core_meta.' || u.t, 'SELECT');
        IF v_platform_bad IS NOT NULL THEN
            RAISE EXCEPTION 'PLUGIN_DB_PLATFORM_BOUNDARY_INVALID: platform can read %',
                v_platform_bad USING ERRCODE = 'P0001';
        END IF;
    END IF;

    -- View owner must keep the allowlisted source columns.
    SELECT string_agg(col, ', ' ORDER BY col)
      INTO v_meta_bad
      FROM unnest(ARRAY[
               'tenant_id', 'user_id', 'version'
           ]) AS u(col)
     WHERE NOT has_column_privilege('openerp_meta', 'public.core_user_scope', u.col, 'SELECT');
    IF v_meta_bad IS NOT NULL THEN
        RAISE EXCEPTION 'PLUGIN_DB_CORE_READ_INCOMPLETE: openerp_meta source grants missing %',
            v_meta_bad USING ERRCODE = 'P0001';
    END IF;
END
$$;

COMMENT ON VIEW core_read.user_scope_v IS
    'Sprint 21 Core-read: tenant-filtered by public.op_plugin_tenant() (session_user mapping)';
COMMENT ON VIEW core_read.user_manager_edge_v IS
    'Sprint 21 Core-read: tenant-filtered by public.op_plugin_tenant() (session_user mapping)';
COMMENT ON VIEW core_read.department_closure_v IS
    'Sprint 21 Core-read: tenant-filtered by public.op_plugin_tenant() (session_user mapping)';
COMMENT ON CONSTRAINT chk_plugin_db_audit_action ON core_meta.plugin_db_audit IS
    'Sprint 21 audit actions incl. RESTORE_CONTRACT_VIEW_* (DES-DB 0.8 S-26)';
