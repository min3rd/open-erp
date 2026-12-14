-- =====================================================================
-- Sprint 21 / Package E — SQL assertions for TASK-602/603/604.
-- Executed by run_package_e_checks.sh on a disposable PostgreSQL 16.16 DB
-- after V11.0.0/V11.0.1/V11.0.2. It provisions the same objects
-- PluginDbContractViewService provisions in Java (owner openerp_meta,
-- consumer <schema>_app) so the SQL-level security properties are proven
-- independently of the JUnit suite.
-- =====================================================================

\set ON_ERROR_STOP on

-- ---------------------------------------------------------------------
-- 0. Roles/schemas used by the scenario (cluster-wide, cleaned by script)
-- ---------------------------------------------------------------------
DO $$
DECLARE
    role_name text;
BEGIN
    FOREACH role_name IN ARRAY ARRAY[
        'tenant_aaaaaaaa_reader', 'tenant_bbbbbbbb_reader',
        'tenant_aaaaaaaa_employee_owner', 'tenant_aaaaaaaa_employee_backup',
        'tenant_aaaaaaaa_employee_app', 'tenant_aaaaaaaa_attendance_owner',
        'tenant_aaaaaaaa_attendance_backup', 'tenant_aaaaaaaa_attendance_app',
        'tenant_bbbbbbbb_employee_owner', 'tenant_bbbbbbbb_employee_backup',
        'tenant_bbbbbbbb_employee_app', 'tenant_bbbbbbbb_attendance_owner',
        'tenant_bbbbbbbb_attendance_backup', 'tenant_bbbbbbbb_attendance_app',
        's21e_pdb_a', 's21e_pdb_b'
    ]
    LOOP
        IF NOT EXISTS (SELECT 1 FROM pg_roles WHERE rolname = role_name) THEN
            EXECUTE format('CREATE ROLE %I NOLOGIN NOSUPERUSER NOBYPASSRLS '
                           'NOCREATEDB NOCREATEROLE', role_name);
        END IF;
    END LOOP;
END
$$;

CREATE SCHEMA IF NOT EXISTS tenant_aaaaaaaa_employee
    AUTHORIZATION tenant_aaaaaaaa_employee_owner;
CREATE SCHEMA IF NOT EXISTS tenant_aaaaaaaa_attendance
    AUTHORIZATION tenant_aaaaaaaa_attendance_owner;
CREATE SCHEMA IF NOT EXISTS tenant_bbbbbbbb_employee
    AUTHORIZATION tenant_bbbbbbbb_employee_owner;
CREATE SCHEMA IF NOT EXISTS tenant_bbbbbbbb_attendance
    AUTHORIZATION tenant_bbbbbbbb_attendance_owner;

-- Lazy tenant-reader grants (TenantDatasourceService.ensureTenantReader).
GRANT USAGE ON SCHEMA core_read
    TO tenant_aaaaaaaa_reader, tenant_bbbbbbbb_reader;
GRANT SELECT ON core_read.user_scope_v, core_read.user_manager_edge_v,
                 core_read.department_closure_v
    TO tenant_aaaaaaaa_reader, tenant_bbbbbbbb_reader;
GRANT EXECUTE ON FUNCTION public.op_plugin_tenant()
    TO tenant_aaaaaaaa_reader, tenant_bbbbbbbb_reader;

GRANT tenant_aaaaaaaa_reader TO s21e_pdb_a;
GRANT tenant_aaaaaaaa_attendance_app TO s21e_pdb_a;
GRANT tenant_bbbbbbbb_reader TO s21e_pdb_b;
GRANT tenant_bbbbbbbb_attendance_app TO s21e_pdb_b;

-- Tenant reader contract from V11.0.2: USAGE core_read + SELECT views +
-- EXECUTE op_plugin_tenant(), no Core base table.
DO $$
BEGIN
    IF NOT has_schema_privilege('tenant_aaaaaaaa_reader', 'core_read', 'USAGE') THEN
        RAISE EXCEPTION 'S21E_READER_CORE_READ_USAGE_MISSING';
    END IF;
    IF NOT has_table_privilege('tenant_aaaaaaaa_reader',
                               'core_read.user_scope_v', 'SELECT') THEN
        RAISE EXCEPTION 'S21E_READER_VIEW_GRANT_MISSING';
    END IF;
    IF has_table_privilege('tenant_aaaaaaaa_reader',
                           'public.core_user_scope', 'SELECT') THEN
        RAISE EXCEPTION 'S21E_READER_HAS_CORE_BASE_TABLE';
    END IF;
END
$$;

-- ---------------------------------------------------------------------
-- 1. Core-read: tenant A role sees only tenant A; GUC spoof is inert.
-- ---------------------------------------------------------------------
INSERT INTO public.core_user_scope
    (tenant_id, user_id, primary_branch_id, primary_department_id,
     member_branch_ids, managed_branch_ids, department_ids, version)
VALUES
    ('aaaaaaaa-aaaa-4aaa-8aaa-aaaaaaaaaaaa', '11111111-1111-4111-8111-111111111111',
     NULL, NULL, '{}', '{}', '{}', 1),
    ('bbbbbbbb-bbbb-4bbb-8bbb-bbbbbbbbbbbb', '22222222-2222-4222-8222-222222222222',
     NULL, NULL, '{}', '{}', '{}', 1)
ON CONFLICT (tenant_id, user_id) DO NOTHING;

INSERT INTO core_meta.plugin_db_role_binding
    (role_name, tenant_id, plugin_key, schema_name, status, settings_status, valid_until)
VALUES
    ('s21e_pdb_a', 'aaaaaaaa-aaaa-4aaa-8aaa-aaaaaaaaaaaa', 'attendance',
     'tenant_aaaaaaaa_attendance', 'ACTIVE', 'APPLIED', now() + interval '1 hour'),
    ('s21e_pdb_b', 'bbbbbbbb-bbbb-4bbb-8bbb-bbbbbbbbbbbb', 'attendance',
     'tenant_bbbbbbbb_attendance', 'ACTIVE', 'APPLIED', now() + interval '1 hour')
ON CONFLICT (role_name) DO UPDATE SET
    status = EXCLUDED.status, valid_until = EXCLUDED.valid_until;

SET SESSION AUTHORIZATION s21e_pdb_a;
DO $$
DECLARE
    v_count integer;
    v_tenant uuid;
BEGIN
    SELECT count(*) INTO v_count FROM core_read.user_scope_v;
    IF v_count <> 1 THEN
        RAISE EXCEPTION 'S21E_CORE_READ_TENANT_COUNT: expected 1, got %', v_count;
    END IF;
    SELECT DISTINCT user_id INTO v_tenant FROM core_read.user_scope_v;
    IF v_tenant <> '11111111-1111-4111-8111-111111111111' THEN
        RAISE EXCEPTION 'S21E_CORE_READ_WRONG_TENANT: %', v_tenant;
    END IF;
    -- Client GUC must not influence the session_user mapping.
    PERFORM set_config('app.current_tenant_id',
                       'bbbbbbbb-bbbb-4bbb-8bbb-bbbbbbbbbbbb', false);
    SELECT count(*) INTO v_count FROM core_read.user_scope_v;
    IF v_count <> 1 THEN
        RAISE EXCEPTION 'S21E_GUC_SPOOF_CHANGED_RESULT: %', v_count;
    END IF;
    SELECT DISTINCT user_id INTO v_tenant FROM core_read.user_scope_v;
    IF v_tenant <> '11111111-1111-4111-8111-111111111111' THEN
        RAISE EXCEPTION 'S21E_GUC_SPOOF_WRONG_TENANT: %', v_tenant;
    END IF;
END
$$;
RESET SESSION AUTHORIZATION;

-- Revoked mapping returns zero rows, not an error (fail-closed read).
UPDATE core_meta.plugin_db_role_binding
   SET status = 'REVOKED'
 WHERE role_name = 's21e_pdb_a';
SET SESSION AUTHORIZATION s21e_pdb_a;
DO $$
DECLARE
    v_count integer;
BEGIN
    SELECT count(*) INTO v_count FROM core_read.user_scope_v;
    IF v_count <> 0 THEN
        RAISE EXCEPTION 'S21E_REVOKED_MAPPING_STILL_READS: %', v_count;
    END IF;
END
$$;
RESET SESSION AUTHORIZATION;
UPDATE core_meta.plugin_db_role_binding
   SET status = 'ACTIVE'
 WHERE role_name = 's21e_pdb_a';

-- ---------------------------------------------------------------------
-- 2. Contract view exactly as PluginDbContractViewService provisions it.
-- ---------------------------------------------------------------------
BEGIN;
SET LOCAL ROLE tenant_aaaaaaaa_employee_owner;
CREATE TABLE IF NOT EXISTS tenant_aaaaaaaa_employee.plg_employee_profiles (
    id uuid PRIMARY KEY,
    tenant_id uuid NOT NULL,
    employee_code varchar(32) NOT NULL,
    full_name varchar(255) NOT NULL,
    user_id uuid,
    status varchar(32) NOT NULL DEFAULT 'ACTIVE',
    employee_type varchar(32) NOT NULL DEFAULT 'EMPLOYEE',
    exit_date date,
    updated_at timestamptz NOT NULL DEFAULT now()
);
INSERT INTO tenant_aaaaaaaa_employee.plg_employee_profiles
    (id, tenant_id, employee_code, full_name, user_id, status, employee_type)
VALUES
    ('33333333-3333-4333-8333-333333333333',
     'aaaaaaaa-aaaa-4aaa-8aaa-aaaaaaaaaaaa', 'A-001', 'Tenant A Employee',
     '11111111-1111-4111-8111-111111111111', 'ACTIVE', 'EMPLOYEE'),
    ('44444444-4444-4444-8444-444444444444',
     'bbbbbbbb-bbbb-4bbb-8bbb-bbbbbbbbbbbb', 'B-001', 'Mislabeled Tenant B Employee',
     '22222222-2222-4222-8222-222222222222', 'ACTIVE', 'EMPLOYEE')
ON CONFLICT (id) DO NOTHING;
COMMIT;

BEGIN;
SET LOCAL ROLE tenant_aaaaaaaa_employee_owner;
GRANT USAGE ON SCHEMA tenant_aaaaaaaa_employee TO openerp_meta;
GRANT CREATE ON SCHEMA tenant_aaaaaaaa_employee TO openerp_meta;
GRANT SELECT (tenant_id, id, employee_code, full_name, user_id, status,
              employee_type, exit_date, updated_at)
    ON tenant_aaaaaaaa_employee.plg_employee_profiles TO openerp_meta;
COMMIT;

BEGIN;
SET LOCAL ROLE openerp_meta;
CREATE OR REPLACE VIEW tenant_aaaaaaaa_employee.api_employee_identity_v
WITH (security_barrier = true)
AS
SELECT s.id AS employee_id,
       s.employee_code,
       s.full_name,
       s.user_id,
       s.status,
       s.employee_type,
       s.exit_date,
       s.updated_at
  FROM tenant_aaaaaaaa_employee.plg_employee_profiles s
 WHERE s.tenant_id = public.op_plugin_tenant();
REVOKE ALL ON tenant_aaaaaaaa_employee.api_employee_identity_v FROM PUBLIC;
COMMIT;

BEGIN;
SET LOCAL ROLE tenant_aaaaaaaa_employee_owner;
REVOKE CREATE ON SCHEMA tenant_aaaaaaaa_employee FROM openerp_meta;
COMMIT;

BEGIN;
SET LOCAL ROLE tenant_aaaaaaaa_employee_owner;
GRANT USAGE ON SCHEMA tenant_aaaaaaaa_employee TO tenant_aaaaaaaa_attendance_app;
COMMIT;

BEGIN;
SET LOCAL ROLE openerp_meta;
GRANT SELECT ON tenant_aaaaaaaa_employee.api_employee_identity_v
    TO tenant_aaaaaaaa_attendance_app;
COMMIT;

INSERT INTO core_meta.plugin_cross_plugin_grant
    (tenant_id, consumer_plugin, producer_plugin, contract_name, contract_version,
     view_name, columns, status, granted_by)
VALUES
    ('aaaaaaaa-aaaa-4aaa-8aaa-aaaaaaaaaaaa', 'attendance', 'employee',
     'employee.identity', '1.0', 'api_employee_identity_v',
     '["employee_id","employee_code","full_name","user_id","status","employee_type","exit_date","updated_at"]'::jsonb,
     'ACTIVE', 'openerp_migrator')
ON CONFLICT (tenant_id, consumer_plugin, producer_plugin, contract_name, contract_version)
DO UPDATE SET status = 'ACTIVE', revoked_at = NULL;

DO $$
BEGIN
    IF pg_get_userbyid((SELECT relowner FROM pg_class
                         WHERE oid = 'tenant_aaaaaaaa_employee.api_employee_identity_v'::regclass))
       <> 'openerp_meta' THEN
        RAISE EXCEPTION 'S21E_CONTRACT_VIEW_OWNER_WRONG';
    END IF;
    IF COALESCE((SELECT array_to_string(reloptions, ',') FROM pg_class
                  WHERE oid = 'tenant_aaaaaaaa_employee.api_employee_identity_v'::regclass),
                '') NOT LIKE '%security_barrier=true%' THEN
        RAISE EXCEPTION 'S21E_CONTRACT_VIEW_NO_BARRIER';
    END IF;
    IF has_table_privilege('tenant_aaaaaaaa_attendance_app',
                           'tenant_aaaaaaaa_employee.api_employee_identity_v', 'INSERT')
       OR has_table_privilege('tenant_aaaaaaaa_attendance_app',
                              'tenant_aaaaaaaa_employee.api_employee_identity_v', 'UPDATE')
       OR has_table_privilege('tenant_aaaaaaaa_attendance_app',
                              'tenant_aaaaaaaa_employee.api_employee_identity_v', 'DELETE') THEN
        RAISE EXCEPTION 'S21E_CONTRACT_VIEW_WRITABLE';
    END IF;
    IF has_schema_privilege('tenant_aaaaaaaa_attendance_app',
                            'tenant_aaaaaaaa_employee', 'CREATE') THEN
        RAISE EXCEPTION 'S21E_CONSUMER_HAS_CREATE';
    END IF;
END
$$;

-- Consumer A sees only tenant A (the schema deliberately contains a
-- mislabeled tenant B row to prove the view filter, not schema isolation).
SET SESSION AUTHORIZATION s21e_pdb_a;
DO $$
DECLARE
    v_count integer;
    v_codes text;
BEGIN
    SELECT count(*), string_agg(employee_code, ',') INTO v_count, v_codes
      FROM tenant_aaaaaaaa_employee.api_employee_identity_v;
    IF v_count <> 1 OR v_codes <> 'A-001' THEN
        RAISE EXCEPTION 'S21E_CONTRACT_VIEW_TENANT_LEAK: count=% codes=%',
            v_count, v_codes;
    END IF;
END
$$;
RESET SESSION AUTHORIZATION;

-- Tenant B has no USAGE/SELECT on tenant A's producer schema. The actual
-- permission-denied command is asserted by the shell script.
DO $$
BEGIN
    IF has_schema_privilege('tenant_bbbbbbbb_attendance_app',
                            'tenant_aaaaaaaa_employee', 'USAGE') THEN
        RAISE EXCEPTION 'S21E_CROSS_TENANT_SCHEMA_USAGE_GRANTED';
    END IF;
    IF has_table_privilege('tenant_bbbbbbbb_attendance_app',
                           'tenant_aaaaaaaa_employee.api_employee_identity_v', 'SELECT') THEN
        RAISE EXCEPTION 'S21E_CROSS_TENANT_VIEW_GRANTED';
    END IF;
END
$$;

-- Stable grant: a new generation role inherits the consumer app grant.
DO $$
BEGIN
    IF NOT EXISTS (SELECT 1 FROM pg_roles WHERE rolname = 's21e_pdb_a2') THEN
        CREATE ROLE s21e_pdb_a2 NOLOGIN NOSUPERUSER NOBYPASSRLS NOCREATEDB NOCREATEROLE;
    END IF;
END
$$;
GRANT tenant_aaaaaaaa_reader TO s21e_pdb_a2;
GRANT tenant_aaaaaaaa_attendance_app TO s21e_pdb_a2;
INSERT INTO core_meta.plugin_db_role_binding
    (role_name, tenant_id, plugin_key, schema_name, status, settings_status, valid_until)
VALUES
    ('s21e_pdb_a2', 'aaaaaaaa-aaaa-4aaa-8aaa-aaaaaaaaaaaa', 'attendance',
     'tenant_aaaaaaaa_attendance', 'ACTIVE', 'APPLIED', now() + interval '1 hour')
ON CONFLICT (role_name) DO UPDATE SET
    status = EXCLUDED.status, valid_until = EXCLUDED.valid_until;
SET SESSION AUTHORIZATION s21e_pdb_a2;
DO $$
DECLARE
    v_count integer;
BEGIN
    SELECT count(*) INTO v_count
      FROM tenant_aaaaaaaa_employee.api_employee_identity_v;
    IF v_count <> 1 THEN
        RAISE EXCEPTION 'S21E_ROTATED_GENERATION_READ_FAILED: %', v_count;
    END IF;
END
$$;
RESET SESSION AUTHORIZATION;

-- Revoke: both the current and the rotated generation lose the grant.
BEGIN;
SET LOCAL ROLE openerp_meta;
REVOKE ALL ON tenant_aaaaaaaa_employee.api_employee_identity_v
    FROM tenant_aaaaaaaa_attendance_app;
COMMIT;
DO $$
BEGIN
    IF has_table_privilege('tenant_aaaaaaaa_attendance_app',
                           'tenant_aaaaaaaa_employee.api_employee_identity_v', 'SELECT')
       OR has_table_privilege('s21e_pdb_a',
                              'tenant_aaaaaaaa_employee.api_employee_identity_v', 'SELECT')
       OR has_table_privilege('s21e_pdb_a2',
                              'tenant_aaaaaaaa_employee.api_employee_identity_v', 'SELECT') THEN
        RAISE EXCEPTION 'S21E_REVOKE_LEFT_SELECT';
    END IF;
END
$$;
UPDATE core_meta.plugin_cross_plugin_grant
   SET status = 'REVOKED', revoked_at = now()
 WHERE tenant_id = 'aaaaaaaa-aaaa-4aaa-8aaa-aaaaaaaaaaaa'
   AND consumer_plugin = 'attendance'
   AND producer_plugin = 'employee'
   AND contract_name = 'employee.identity'
   AND contract_version = '1.0';

-- ---------------------------------------------------------------------
-- 3. Audit action widening/append-only and S-26 actions.
-- ---------------------------------------------------------------------
DO $$
BEGIN
    IF (SELECT character_maximum_length FROM information_schema.columns
         WHERE table_schema = 'core_meta' AND table_name = 'plugin_db_audit'
           AND column_name = 'action') <> 64 THEN
        RAISE EXCEPTION 'S21E_AUDIT_ACTION_NOT_VARCHAR64';
    END IF;
    IF NOT EXISTS (
        SELECT 1 FROM pg_constraint
         WHERE conrelid = 'core_meta.plugin_db_audit'::regclass
           AND conname = 'chk_plugin_db_audit_action'
           AND pg_get_constraintdef(oid) LIKE '%RESTORE_CONTRACT_VIEW_REPROVISION_SKIPPED%'
    ) THEN
        RAISE EXCEPTION 'S21E_AUDIT_CHECK_MISSING_S26';
    END IF;
    IF has_table_privilege('openerp_migrator',
                           'core_meta.plugin_db_audit', 'UPDATE')
       OR has_table_privilege('openerp_migrator',
                              'core_meta.plugin_db_audit', 'DELETE')
       OR has_table_privilege('openerp_app',
                              'core_meta.plugin_db_audit', 'UPDATE')
       OR has_table_privilege('openerp_app',
                              'core_meta.plugin_db_audit', 'DELETE') THEN
        RAISE EXCEPTION 'S21E_AUDIT_NOT_APPEND_ONLY';
    END IF;
END
$$;

BEGIN;
SET LOCAL ROLE openerp_migrator;
INSERT INTO core_meta.plugin_db_audit
    (tenant_id, plugin_key, action, actor, trace_id, detail)
VALUES
    ('aaaaaaaa-aaaa-4aaa-8aaa-aaaaaaaaaaaa', 'employee',
     'RESTORE_CONTRACT_VIEW_DROP', 's21e', 's21e-audit-1', '{}'::jsonb),
    ('aaaaaaaa-aaaa-4aaa-8aaa-aaaaaaaaaaaa', 'employee',
     'RESTORE_CONTRACT_VIEW_REPROVISION', 's21e', 's21e-audit-2', '{}'::jsonb),
    ('aaaaaaaa-aaaa-4aaa-8aaa-aaaaaaaaaaaa', 'employee',
     'RESTORE_CONTRACT_VIEW_REPROVISION_SKIPPED', 's21e', 's21e-audit-3',
     '{"error_code":"PLUGIN_DB_RESTORE_CONTRACT_VIEW_SKIPPED"}'::jsonb);
COMMIT;

DO $$
DECLARE
    v_count integer;
BEGIN
    SELECT count(*) INTO v_count
      FROM core_meta.plugin_db_audit
     WHERE trace_id LIKE 's21e-audit-%';
    IF v_count <> 3 THEN
        RAISE EXCEPTION 'S21E_S26_AUDIT_INSERT_FAILED: %', v_count;
    END IF;
    IF NOT EXISTS (
        SELECT 1 FROM core_meta.plugin_db_audit
         WHERE action = 'RESTORE_CONTRACT_VIEW_REPROVISION_SKIPPED'
           AND length(action) = 41
    ) THEN
        RAISE EXCEPTION 'S21E_S26_LONGEST_ACTION_MISSING';
    END IF;
END
$$;

-- Application-layer platform access audit is written by openerp_app with the
-- authenticated tenant GUC; the audit stays tenant-scoped.
BEGIN;
SET LOCAL ROLE openerp_app;
SELECT set_config('app.current_tenant_id',
                  'aaaaaaaa-aaaa-4aaa-8aaa-aaaaaaaaaaaa', true);
INSERT INTO core_meta.plugin_db_audit
    (tenant_id, plugin_key, action, actor, trace_id, detail)
VALUES
    ('aaaaaaaa-aaaa-4aaa-8aaa-aaaaaaaaaaaa', 'employee', 'PLATFORM_ACCESS',
     'openerp_platform', 's21e-platform', '{"endpoint":"db-health"}'::jsonb);
COMMIT;

DO $$
BEGIN
    IF NOT EXISTS (SELECT 1 FROM core_meta.plugin_db_audit
                    WHERE action = 'PLATFORM_ACCESS' AND trace_id = 's21e-platform') THEN
        RAISE EXCEPTION 'S21E_PLATFORM_ACCESS_AUDIT_MISSING';
    END IF;
END
$$;

-- ---------------------------------------------------------------------
-- 4. Platform boundary and leak scan.
-- ---------------------------------------------------------------------
DO $$
BEGIN
    IF EXISTS (SELECT 1 FROM pg_roles
                WHERE rolname = 'openerp_platform' AND rolbypassrls) THEN
        RAISE EXCEPTION 'S21E_PLATFORM_BYPASSRLS';
    END IF;
    IF has_table_privilege('openerp_platform', 'core_meta.plugin_db_secret', 'SELECT')
       OR has_table_privilege('openerp_platform',
                              'core_meta.plugin_db_backup_key', 'SELECT')
       OR has_table_privilege('openerp_platform',
                              'core_meta.plugin_db_backup_attestation', 'SELECT') THEN
        RAISE EXCEPTION 'S21E_PLATFORM_CAN_READ_SECRET_KEY_ATTESTATION';
    END IF;
    IF pg_has_role('openerp_platform', 'tenant_aaaaaaaa_reader', 'MEMBER') THEN
        RAISE EXCEPTION 'S21E_PLATFORM_IS_TENANT_READER';
    END IF;
END
$$;

-- Contract view must not expose forbidden PII/financial/system columns.
DO $$
DECLARE
    v_def text;
    forbidden text;
BEGIN
    v_def := pg_get_viewdef('tenant_aaaaaaaa_employee.api_employee_identity_v'::regclass);
    FOREACH forbidden IN ARRAY ARRAY[
        'national_id', 'tax_code', 'social_insurance_no', 'health_insurance_no',
        'personal_email', 'work_email', 'phone', 'current_address',
        'permanent_address', 'date_of_birth'
    ]
    LOOP
        IF position(forbidden IN v_def) > 0 THEN
            RAISE EXCEPTION 'S21E_IDENTITY_VIEW_LEAKS_COLUMN: %', forbidden;
        END IF;
    END LOOP;
END
$$;

-- Audit rows must not contain secret/PII markers. (S-19 / TASK-604 leak scan.)
DO $$
DECLARE
    v_bad integer;
BEGIN
    SELECT count(*) INTO v_bad
      FROM core_meta.plugin_db_audit
     WHERE detail::text ~* ('(password|secret|token|ciphertext|private_key|'
           || 'national_id|tax_code|social_insurance_no|health_insurance_no|'
           || 'ip_hash|responder_email)');
    IF v_bad <> 0 THEN
        RAISE EXCEPTION 'S21E_AUDIT_LEAK_MARKERS: %', v_bad;
    END IF;
END
$$;

-- ---------------------------------------------------------------------
-- 5. Platform/tenant cannot read control-plane secrets at DB level.
-- ---------------------------------------------------------------------
DO $$
BEGIN
    IF has_schema_privilege('s21e_pdb_a', 'core_meta', 'USAGE') THEN
        RAISE EXCEPTION 'S21E_PLUGIN_HAS_CORE_META_USAGE';
    END IF;
    IF has_table_privilege('s21e_pdb_a',
                           'core_meta.plugin_db_role_binding', 'SELECT') THEN
        RAISE EXCEPTION 'S21E_PLUGIN_HAS_CONTROL_PLANE_READ';
    END IF;
END
$$;

SELECT 'S21E_VIEWS_SECURITY_AUDIT=PASS' AS result;
