-- =====================================================================
-- Sprint 21 Package A — V11.0.0 / V11.0.1 verification on real PostgreSQL.
--
-- Runs after: 00_fixture_baseline.sql -> V10.0.0 -> V11.0.0 -> V11.0.1
-- Database:   disposable openerp_test_s21 (never openerp_dev/openerp_test)
-- Roles:      prerequisite openerp_* from docker/postgres/init/04-*.sql,
--             dynamic test roles use the s21a_* prefix.
--
-- Every assertion raises on failure; the harness stops on the first error.
-- =====================================================================

\set ON_ERROR_STOP on
\pset pager off
\echo 'S21A01_BEGIN migration verification'

-- ---------------------------------------------------------------------
-- 1. Prerequisite role attributes
-- ---------------------------------------------------------------------
DO $$
DECLARE
    r record;
    v_bad text := '';
BEGIN
    FOR r IN
        SELECT rolname, rolsuper, rolbypassrls, rolcreatedb, rolcreaterole, rolcanlogin
          FROM pg_roles
         WHERE rolname IN ('openerp_meta', 'openerp_migrator', 'openerp_control',
                           'openerp_provisioner', 'openerp_verifier')
    LOOP
        IF r.rolsuper OR r.rolbypassrls OR r.rolcreatedb THEN
            v_bad := v_bad || r.rolname || ' has super/bypass/createdb; ';
        END IF;
        IF r.rolname = 'openerp_control' THEN
            IF NOT r.rolcreaterole THEN
                v_bad := v_bad || 'openerp_control missing CREATEROLE; ';
            END IF;
        ELSIF r.rolcreaterole THEN
            v_bad := v_bad || r.rolname || ' unexpectedly has CREATEROLE; ';
        END IF;
        IF r.rolname = 'openerp_provisioner' THEN
            IF NOT r.rolcanlogin THEN
                v_bad := v_bad || 'openerp_provisioner must be LOGIN; ';
            END IF;
        ELSIF r.rolcanlogin THEN
            v_bad := v_bad || r.rolname || ' must be NOLOGIN; ';
        END IF;
    END LOOP;

    IF NOT EXISTS (SELECT 1 FROM pg_roles
                    WHERE rolname = 'openerp_provisioner' AND rolconnlimit = 4) THEN
        v_bad := v_bad || 'openerp_provisioner CONNECTION LIMIT != 4; ';
    END IF;

    IF v_bad <> '' THEN
        RAISE EXCEPTION 'S21A01_ROLE_ATTRIBUTES_FAIL: %', v_bad;
    END IF;
END
$$;
\echo 'S21A01_ROLE_ATTRIBUTES=PASS'

DO $$
DECLARE
    v_cfg text[];
BEGIN
    SELECT rolconfig INTO v_cfg
      FROM pg_roles WHERE rolname = 'openerp_provisioner';
    IF v_cfg IS NULL
       OR NOT (v_cfg @> ARRAY['search_path=pg_catalog',
                              'log_statement=ddl',
                              'log_parameter_max_length=0',
                              'log_min_duration_statement=-1']::text[]) THEN
        RAISE EXCEPTION 'S21A02_PROVISIONER_SETTINGS_FAIL: %', v_cfg;
    END IF;

    IF NOT EXISTS (
        SELECT 1
          FROM pg_auth_members m
          JOIN pg_roles granted ON granted.oid = m.roleid
          JOIN pg_roles member ON member.oid = m.member
         WHERE granted.rolname = 'openerp_migrator'
           AND member.rolname = 'openerp_provisioner'
           AND m.set_option
           AND NOT m.inherit_option
    ) THEN
        RAISE EXCEPTION 'S21A02_PROVISIONER_MEMBERSHIP_FAIL: openerp_provisioner -> openerp_migrator needs SET TRUE, INHERIT FALSE';
    END IF;

    IF NOT pg_has_role('openerp_control', 'pg_signal_backend', 'MEMBER') THEN
        RAISE EXCEPTION 'S21A02_CONTROL_SIGNAL_FAIL: openerp_control is not member of pg_signal_backend';
    END IF;
END
$$;
\echo 'S21A02_PROVISIONER_AND_CONTROL=PASS'

-- ---------------------------------------------------------------------
-- 2. Schemas, ownership, tables, RLS
-- ---------------------------------------------------------------------
DO $$
DECLARE
    v_missing text;
    v_not_forced text;
    v_wrong_owner text;
BEGIN
    IF (SELECT nspowner::regrole::text FROM pg_namespace WHERE nspname = 'core_meta') <> 'openerp_meta'
       OR (SELECT nspowner::regrole::text FROM pg_namespace WHERE nspname = 'core_read') <> 'openerp_meta' THEN
        RAISE EXCEPTION 'S21A03_SCHEMA_OWNER_FAIL';
    END IF;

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
        RAISE EXCEPTION 'S21A03_MISSING_TABLES_FAIL: %', v_missing;
    END IF;

    SELECT string_agg(c.relname, ', ' ORDER BY c.relname)
      INTO v_not_forced
      FROM pg_class c
      JOIN pg_namespace n ON n.oid = c.relnamespace
     WHERE n.nspname = 'core_meta'
       AND c.relkind = 'r'
       AND (NOT c.relrowsecurity OR NOT c.relforcerowsecurity);
    IF v_not_forced IS NOT NULL THEN
        RAISE EXCEPTION 'S21A03_RLS_NOT_FORCED_FAIL: %', v_not_forced;
    END IF;

    SELECT string_agg(c.relname, ', ' ORDER BY c.relname)
      INTO v_wrong_owner
      FROM pg_class c
      JOIN pg_namespace n ON n.oid = c.relnamespace
     WHERE n.nspname = 'core_meta'
       AND c.relkind = 'r'
       AND c.relowner <> 'openerp_meta'::regrole;
    IF v_wrong_owner IS NOT NULL THEN
        RAISE EXCEPTION 'S21A03_TABLE_OWNER_FAIL: %', v_wrong_owner;
    END IF;

    IF (SELECT proowner::regrole::text FROM pg_proc
         WHERE oid = 'public.op_plugin_tenant()'::regprocedure) <> 'openerp_meta'
       OR (SELECT proowner::regrole::text FROM pg_proc
            WHERE oid = 'core_meta.op_schema_fingerprint(text)'::regprocedure) <> 'openerp_meta'
       OR (SELECT proowner::regrole::text FROM pg_proc
            WHERE oid = 'core_meta.op_assert_backup_proof(uuid,text,text,text,text)'::regprocedure) <> 'openerp_meta'
       OR (SELECT proowner::regrole::text FROM pg_proc
            WHERE oid = 'core_meta.op_issue_backup_proof_attestation(uuid,text,text,text,text,text,timestamptz,integer,text,text)'::regprocedure) <> 'openerp_meta' THEN
        RAISE EXCEPTION 'S21A03_FUNCTION_OWNER_FAIL';
    END IF;
END
$$;
\echo 'S21A03_SCHEMA_TABLE_FUNCTION_OWNER=PASS'

-- S-23 verifier audit sequence + append-only grants
DO $$
BEGIN
    IF NOT has_sequence_privilege('openerp_verifier',
                                  'core_meta.plugin_db_audit_id_seq', 'USAGE')
       OR NOT has_sequence_privilege('openerp_verifier',
                                     'core_meta.plugin_db_audit_id_seq', 'SELECT') THEN
        RAISE EXCEPTION 'S21A04_VERIFIER_SEQUENCE_FAIL';
    END IF;
    IF NOT has_sequence_privilege('openerp_app',
                                  'core_meta.plugin_db_audit_id_seq', 'USAGE')
       OR NOT has_sequence_privilege('openerp_migrator',
                                     'core_meta.plugin_db_audit_id_seq', 'USAGE') THEN
        RAISE EXCEPTION 'S21A04_APP_MIGRATOR_SEQUENCE_FAIL';
    END IF;
    IF NOT has_table_privilege('openerp_verifier',
                               'core_meta.plugin_db_audit', 'INSERT')
       OR NOT has_table_privilege('openerp_verifier',
                                  'core_meta.plugin_db_audit', 'SELECT')
       OR has_table_privilege('openerp_verifier',
                              'core_meta.plugin_db_audit', 'UPDATE')
       OR has_table_privilege('openerp_verifier',
                              'core_meta.plugin_db_audit', 'DELETE') THEN
        RAISE EXCEPTION 'S21A04_VERIFIER_AUDIT_GRANTS_FAIL';
    END IF;
    IF has_table_privilege('openerp_verifier',
                           'core_meta.plugin_db_backup_attestation', 'INSERT')
       OR has_table_privilege('openerp_verifier',
                              'core_meta.plugin_db_backup', 'UPDATE') THEN
        RAISE EXCEPTION 'S21A04_VERIFIER_WRITE_BOUNDARY_FAIL';
    END IF;
END
$$;
\echo 'S21A04_SEQUENCE_AND_GRANTS=PASS'

-- ---------------------------------------------------------------------
-- 3. Disposable s21a_* roles, plugin schemas and data
-- ---------------------------------------------------------------------
DO $$
BEGIN
    IF NOT EXISTS (SELECT 1 FROM pg_roles WHERE rolname = 's21a_emp_owner') THEN
        CREATE ROLE s21a_emp_owner NOLOGIN NOSUPERUSER NOBYPASSRLS NOCREATEDB NOCREATEROLE;
    END IF;
    IF NOT EXISTS (SELECT 1 FROM pg_roles WHERE rolname = 's21a_emp_app') THEN
        CREATE ROLE s21a_emp_app NOLOGIN NOSUPERUSER NOBYPASSRLS NOCREATEDB NOCREATEROLE;
    END IF;
    IF NOT EXISTS (SELECT 1 FROM pg_roles WHERE rolname = 's21a_emp_backup') THEN
        CREATE ROLE s21a_emp_backup NOLOGIN NOSUPERUSER NOBYPASSRLS NOCREATEDB NOCREATEROLE;
    END IF;
    IF NOT EXISTS (SELECT 1 FROM pg_roles WHERE rolname = 's21a_reader_a') THEN
        CREATE ROLE s21a_reader_a NOLOGIN NOSUPERUSER NOBYPASSRLS NOCREATEDB NOCREATEROLE;
    END IF;
    IF NOT EXISTS (SELECT 1 FROM pg_roles WHERE rolname = 's21a_reader_b') THEN
        CREATE ROLE s21a_reader_b NOLOGIN NOSUPERUSER NOBYPASSRLS NOCREATEDB NOCREATEROLE;
    END IF;
    IF NOT EXISTS (SELECT 1 FROM pg_roles WHERE rolname = 's21a_pdb_a') THEN
        CREATE ROLE s21a_pdb_a NOLOGIN NOSUPERUSER NOBYPASSRLS NOCREATEDB NOCREATEROLE INHERIT;
    END IF;
    IF NOT EXISTS (SELECT 1 FROM pg_roles WHERE rolname = 's21a_pdb_b') THEN
        CREATE ROLE s21a_pdb_b NOLOGIN NOSUPERUSER NOBYPASSRLS NOCREATEDB NOCREATEROLE INHERIT;
    END IF;
END
$$;

CREATE SCHEMA IF NOT EXISTS tenant_a1a1a1a_attendance AUTHORIZATION s21a_emp_owner;
CREATE SCHEMA IF NOT EXISTS tenant_b2b2b2b_attendance AUTHORIZATION s21a_emp_owner;

CREATE TABLE IF NOT EXISTS tenant_a1a1a1a_attendance.plg_attendance_records (
    id uuid PRIMARY KEY DEFAULT gen_random_uuid(),
    tenant_id uuid NOT NULL,
    note text
);
CREATE TABLE IF NOT EXISTS tenant_b2b2b2b_attendance.plg_attendance_records (
    id uuid PRIMARY KEY DEFAULT gen_random_uuid(),
    tenant_id uuid NOT NULL,
    note text
);
ALTER TABLE tenant_a1a1a1a_attendance.plg_attendance_records OWNER TO s21a_emp_owner;
ALTER TABLE tenant_b2b2b2b_attendance.plg_attendance_records OWNER TO s21a_emp_owner;

GRANT USAGE ON SCHEMA tenant_a1a1a1a_attendance TO s21a_emp_app, s21a_emp_backup;
GRANT SELECT, INSERT, UPDATE, DELETE
    ON ALL TABLES IN SCHEMA tenant_a1a1a1a_attendance TO s21a_emp_app;
GRANT USAGE, SELECT
    ON ALL SEQUENCES IN SCHEMA tenant_a1a1a1a_attendance TO s21a_emp_app;
GRANT SELECT
    ON ALL TABLES IN SCHEMA tenant_a1a1a1a_attendance TO s21a_emp_backup;
GRANT SELECT
    ON ALL SEQUENCES IN SCHEMA tenant_a1a1a1a_attendance TO s21a_emp_backup;

GRANT s21a_emp_app TO s21a_pdb_a, s21a_pdb_b;
GRANT s21a_reader_a TO s21a_pdb_a;
GRANT s21a_reader_b TO s21a_pdb_b;
GRANT s21a_emp_owner TO openerp_migrator WITH INHERIT FALSE, SET TRUE;

GRANT USAGE ON SCHEMA core_read TO s21a_reader_a, s21a_reader_b;
GRANT SELECT ON ALL TABLES IN SCHEMA core_read TO s21a_reader_a, s21a_reader_b;
GRANT EXECUTE ON FUNCTION public.op_plugin_tenant() TO s21a_reader_a, s21a_reader_b;

-- Tenant ledger rows (FK target for plugin_db_credential and the mode column)
INSERT INTO public.tenants (id) VALUES
    ('a1a1a1a1-1111-4111-8111-a1a1a1a1a1a1'),
    ('b2b2b2b2-2222-4222-8222-b2b2b2b2b2b2')
ON CONFLICT (id) DO NOTHING;
INSERT INTO public.plugin_catalog (id, plugin_key)
VALUES ('c0c0c0c0-0000-4000-8000-c0c0c0c0c0c0', 'attendance')
ON CONFLICT DO NOTHING;
INSERT INTO public.tenant_plugins (tenant_id, catalog_id, plugin_key)
VALUES ('a1a1a1a1-1111-4111-8111-a1a1a1a1a1a1',
        'c0c0c0c0-0000-4000-8000-c0c0c0c0c0c0', 'attendance')
ON CONFLICT (tenant_id, plugin_key) DO NOTHING;

INSERT INTO public.core_user_scope (tenant_id, user_id) VALUES
    ('a1a1a1a1-1111-4111-8111-a1a1a1a1a1a1',
     'a0000000-0000-4000-8000-000000000001'),
    ('a1a1a1a1-1111-4111-8111-a1a1a1a1a1a1',
     'a0000000-0000-4000-8000-000000000002'),
    ('b2b2b2b2-2222-4222-8222-b2b2b2b2b2b2',
     'b0000000-0000-4000-8000-000000000001'),
    ('b2b2b2b2-2222-4222-8222-b2b2b2b2b2b2',
     'b0000000-0000-4000-8000-000000000002'),
    ('b2b2b2b2-2222-4222-8222-b2b2b2b2b2b2',
     'b0000000-0000-4000-8000-000000000003')
ON CONFLICT DO NOTHING;

INSERT INTO tenant_a1a1a1a_attendance.plg_attendance_records (tenant_id, note)
VALUES ('a1a1a1a1-1111-4111-8111-a1a1a1a1a1a1', 'tenant-a-row');
INSERT INTO tenant_b2b2b2b_attendance.plg_attendance_records (tenant_id, note)
VALUES ('b2b2b2b2-2222-4222-8222-b2b2b2b2b2b2', 'tenant-b-row');

INSERT INTO core_meta.plugin_db_role_binding
    (role_name, tenant_id, plugin_key, schema_name, status, settings_status, valid_until)
VALUES
    ('s21a_reader_a', 'a1a1a1a1-1111-4111-8111-a1a1a1a1a1a1', 'attendance',
     'tenant_a1a1a1a_attendance', 'ACTIVE', 'APPLIED', now() + interval '1 day'),
    ('s21a_reader_b', 'b2b2b2b2-2222-4222-8222-b2b2b2b2b2b2', 'attendance',
     'tenant_b2b2b2b_attendance', 'ACTIVE', 'APPLIED', now() + interval '1 day')
ON CONFLICT (role_name) DO UPDATE
    SET tenant_id = EXCLUDED.tenant_id,
        plugin_key = EXCLUDED.plugin_key,
        schema_name = EXCLUDED.schema_name,
        status = 'ACTIVE',
        settings_status = 'APPLIED',
        valid_until = EXCLUDED.valid_until,
        revoked_at = NULL;

\echo 'S21A05_TEST_FIXTURE=PASS'

-- ---------------------------------------------------------------------
-- 4. RLS tenant A/B + GUC spoof + base-table/core_meta denial
-- ---------------------------------------------------------------------
SET SESSION AUTHORIZATION s21a_reader_a;
DO $$
DECLARE
    v_rows integer;
BEGIN
    SELECT count(*) INTO v_rows FROM core_read.user_scope_v;
    IF v_rows <> 2 THEN
        RAISE EXCEPTION 'S21A06_READER_A_ROWS_FAIL: expected 2, got %', v_rows;
    END IF;

    PERFORM set_config('app.current_tenant_id',
                       'b2b2b2b2-2222-4222-8222-b2b2b2b2b2b2', false);
    SELECT count(*) INTO v_rows FROM core_read.user_scope_v;
    IF v_rows <> 2 THEN
        RAISE EXCEPTION 'S21A06_GUC_SPOOF_FAIL: reader A saw % rows after spoof', v_rows;
    END IF;
    PERFORM set_config('app.current_tenant_id', '', false);

    BEGIN
        PERFORM count(*) FROM public.core_user_scope;
        RAISE EXCEPTION 'S21A06_BASE_TABLE_LEAK: reader A can read public.core_user_scope';
    EXCEPTION WHEN insufficient_privilege THEN
        NULL;
    END;

    BEGIN
        PERFORM count(*) FROM core_meta.plugin_db_role_binding;
        RAISE EXCEPTION 'S21A06_CORE_META_LEAK: reader A can read core_meta';
    EXCEPTION WHEN insufficient_privilege THEN
        NULL;
    END;

    BEGIN
        PERFORM count(*) FROM tenant_b2b2b2b_attendance.plg_attendance_records;
        RAISE EXCEPTION 'S21A06_CROSS_TENANT_LEAK: reader A can read tenant B schema';
    EXCEPTION WHEN insufficient_privilege THEN
        NULL;
    END;
END
$$;
RESET SESSION AUTHORIZATION;

SET SESSION AUTHORIZATION s21a_reader_b;
DO $$
DECLARE
    v_rows integer;
BEGIN
    SELECT count(*) INTO v_rows FROM core_read.user_scope_v;
    IF v_rows <> 3 THEN
        RAISE EXCEPTION 'S21A06_READER_B_ROWS_FAIL: expected 3, got %', v_rows;
    END IF;
    PERFORM set_config('app.current_tenant_id',
                       'a1a1a1a1-1111-4111-8111-a1a1a1a1a1a1', false);
    SELECT count(*) INTO v_rows FROM core_read.user_scope_v;
    IF v_rows <> 3 THEN
        RAISE EXCEPTION 'S21A06_GUC_SPOOF_B_FAIL: reader B saw % rows after spoof', v_rows;
    END IF;
    PERFORM set_config('app.current_tenant_id', '', false);
END
$$;
RESET SESSION AUTHORIZATION;

-- Revoked binding must fail closed (view returns 0 rows).
UPDATE core_meta.plugin_db_role_binding
   SET status = 'REVOKED'
 WHERE role_name = 's21a_reader_a';
SET SESSION AUTHORIZATION s21a_reader_a;
DO $$
DECLARE
    v_rows integer;
BEGIN
    SELECT count(*) INTO v_rows FROM core_read.user_scope_v;
    IF v_rows <> 0 THEN
        RAISE EXCEPTION 'S21A06_REVOKED_MAPPING_FAIL: expected 0 rows, got %', v_rows;
    END IF;
END
$$;
RESET SESSION AUTHORIZATION;
UPDATE core_meta.plugin_db_role_binding
   SET status = 'ACTIVE'
 WHERE role_name = 's21a_reader_a';
\echo 'S21A06_RLS_TENANT_ISOLATION=PASS'

-- ---------------------------------------------------------------------
-- 5. Plugin role cannot DDL / read other schema / SET ROLE to control roles
-- ---------------------------------------------------------------------
SET SESSION AUTHORIZATION s21a_pdb_a;
DO $$
BEGIN
    BEGIN
        EXECUTE 'CREATE TABLE tenant_a1a1a1a_attendance.s21a_hack (id int)';
        RAISE EXCEPTION 'S21A07_DDL_LEAK: CREATE TABLE allowed';
    EXCEPTION WHEN insufficient_privilege THEN
        NULL;
    END;

    BEGIN
        EXECUTE 'CREATE SCHEMA s21a_hack_schema';
        RAISE EXCEPTION 'S21A07_CREATE_SCHEMA_LEAK: CREATE SCHEMA allowed';
    EXCEPTION WHEN insufficient_privilege THEN
        NULL;
    END;

    BEGIN
        PERFORM count(*) FROM tenant_b2b2b2b_attendance.plg_attendance_records;
        RAISE EXCEPTION 'S21A07_CROSS_TENANT_SCHEMA_LEAK';
    EXCEPTION WHEN insufficient_privilege THEN
        NULL;
    END;

    BEGIN
        PERFORM core_meta.op_schema_fingerprint('tenant_a1a1a1a_attendance');
        RAISE EXCEPTION 'S21A07_FINGERPRINT_LEAK: plugin role executed fingerprint';
    EXCEPTION WHEN insufficient_privilege THEN
        NULL;
    END;

    -- Positive: DML on its own schema still works.
    INSERT INTO tenant_a1a1a1a_attendance.plg_attendance_records (tenant_id, note)
    VALUES ('a1a1a1a1-1111-4111-8111-a1a1a1a1a1a1', 'pdb-insert');
END
$$;
RESET SESSION AUTHORIZATION;
DO $$
BEGIN
    IF pg_has_role('s21a_pdb_a', 'openerp_meta', 'MEMBER')
       OR pg_has_role('s21a_pdb_a', 'openerp_control', 'MEMBER')
       OR pg_has_role('s21a_pdb_a', 'openerp_migrator', 'MEMBER') THEN
        RAISE EXCEPTION 'S21A07_PLUGIN_ROLE_MEMBERSHIP_FAIL';
    END IF;
    IF has_database_privilege('s21a_pdb_a', current_database(), 'CREATE')
       OR has_schema_privilege('s21a_pdb_a',
                               'tenant_a1a1a1a_attendance', 'CREATE') THEN
        RAISE EXCEPTION 'S21A07_PLUGIN_CREATE_PRIVILEGE_FAIL';
    END IF;
END
$$;
\echo 'S21A07_PLUGIN_ROLE_DENIAL=PASS'

-- ---------------------------------------------------------------------
-- 6. openerp_control: CREATEROLE works, SUSET denied, user GUC allowed
-- ---------------------------------------------------------------------
BEGIN;
SET LOCAL ROLE openerp_control;
CREATE ROLE s21a_control_probe NOLOGIN;
ALTER ROLE s21a_control_probe SET search_path = tenant_a1a1a1a_attendance, pg_catalog;
DO $$
BEGIN
    BEGIN
        EXECUTE 'ALTER ROLE s21a_pdb_a SET log_statement = ''all''';
        RAISE EXCEPTION 'S21A08_CONTROL_SUSET_LEAK: control set log_statement';
    EXCEPTION WHEN insufficient_privilege THEN
        NULL;
    END;

    -- The design grants EXECUTE on the fingerprint/gate functions to control;
    -- schema USAGE must accompany it.
    IF core_meta.op_schema_fingerprint('tenant_a1a1a1a_attendance') IS NULL THEN
        RAISE EXCEPTION 'S21A08_CONTROL_FUNCTION_EXECUTE_FAIL';
    END IF;

    -- Schema USAGE must not leak table data to the control role.
    BEGIN
        PERFORM count(*) FROM core_meta.plugin_db_audit;
        RAISE EXCEPTION 'S21A08_CONTROL_TABLE_READ_LEAK';
    EXCEPTION WHEN insufficient_privilege THEN
        NULL;
    END;
END
$$;
DROP ROLE s21a_control_probe;
RESET ROLE;
COMMIT;
\echo 'S21A08_CONTROL_ROLE_BOUNDARY=PASS'

-- ---------------------------------------------------------------------
-- 7. Audit INSERT ... RETURNING id + append-only for app/migrator/verifier
-- ---------------------------------------------------------------------
BEGIN;
SET LOCAL ROLE openerp_app;
SELECT set_config('app.current_tenant_id',
                  'a1a1a1a1-1111-4111-8111-a1a1a1a1a1a1', true);
INSERT INTO core_meta.plugin_db_audit
    (tenant_id, plugin_key, action, actor, trace_id, detail)
VALUES
    ('a1a1a1a1-1111-4111-8111-a1a1a1a1a1a1', 'attendance', 'ISSUE',
     's21a_app', 's21a-trace-app', '{"source":"s21a-check"}'::jsonb)
RETURNING id AS app_audit_id \gset
DO $$
BEGIN
    BEGIN
        UPDATE core_meta.plugin_db_audit SET actor = 'hacked' WHERE action = 'ISSUE';
        RAISE EXCEPTION 'S21A09_APP_UPDATE_LEAK';
    EXCEPTION WHEN insufficient_privilege THEN
        NULL;
    END;
    BEGIN
        DELETE FROM core_meta.plugin_db_audit WHERE action = 'ISSUE';
        RAISE EXCEPTION 'S21A09_APP_DELETE_LEAK';
    EXCEPTION WHEN insufficient_privilege THEN
        NULL;
    END;
END
$$;
COMMIT;

BEGIN;
SET LOCAL ROLE openerp_migrator;
INSERT INTO core_meta.plugin_db_audit
    (tenant_id, plugin_key, action, actor, trace_id)
VALUES
    ('a1a1a1a1-1111-4111-8111-a1a1a1a1a1a1', 'attendance', 'MIGRATION_ROLE_USED',
     's21a_migrator', 's21a-trace-migrator')
RETURNING id AS migrator_audit_id \gset
COMMIT;

BEGIN;
SET LOCAL ROLE openerp_verifier;
INSERT INTO core_meta.plugin_db_audit
    (tenant_id, plugin_key, action, actor, trace_id, detail)
VALUES
    ('a1a1a1a1-1111-4111-8111-a1a1a1a1a1a1', 'attendance', 'VERIFIER_ROLE_USED',
     's21a_verifier', 's21a-trace-verifier', '{"phase":"S21A"}'::jsonb)
RETURNING id AS verifier_audit_id \gset
DO $$
BEGIN
    BEGIN
        UPDATE core_meta.plugin_db_audit SET actor = 'hacked'
         WHERE action = 'VERIFIER_ROLE_USED';
        RAISE EXCEPTION 'S21A09_VERIFIER_UPDATE_LEAK';
    EXCEPTION WHEN insufficient_privilege THEN
        NULL;
    END;
    BEGIN
        DELETE FROM core_meta.plugin_db_audit WHERE action = 'VERIFIER_ROLE_USED';
        RAISE EXCEPTION 'S21A09_VERIFIER_DELETE_LEAK';
    EXCEPTION WHEN insufficient_privilege THEN
        NULL;
    END;
END
$$;
COMMIT;

DO $$
BEGIN
    IF NOT EXISTS (SELECT 1 FROM core_meta.plugin_db_audit
                    WHERE action = 'ISSUE' AND actor = 's21a_app')
       OR NOT EXISTS (SELECT 1 FROM core_meta.plugin_db_audit
                       WHERE action = 'MIGRATION_ROLE_USED' AND actor = 's21a_migrator')
       OR NOT EXISTS (SELECT 1 FROM core_meta.plugin_db_audit
                       WHERE action = 'VERIFIER_ROLE_USED' AND actor = 's21a_verifier') THEN
        RAISE EXCEPTION 'S21A09_AUDIT_ROWS_MISSING';
    END IF;
END
$$;
\echo 'S21A09_AUDIT_APPEND_ONLY=PASS'

-- ---------------------------------------------------------------------
-- 8. Functions: fingerprint, proof gate, attestation issuance boundary
-- ---------------------------------------------------------------------
DO $$
DECLARE
    v_fp_before text;
    v_fp_after text;
BEGIN
    v_fp_before := core_meta.op_schema_fingerprint('tenant_a1a1a1a_attendance');
    EXECUTE 'ALTER TABLE tenant_a1a1a1a_attendance.plg_attendance_records ADD COLUMN s21a_probe text';
    v_fp_after := core_meta.op_schema_fingerprint('tenant_a1a1a1a_attendance');
    IF v_fp_before IS NULL OR v_fp_after IS NULL OR v_fp_before = v_fp_after THEN
        RAISE EXCEPTION 'S21A10_FINGERPRINT_CHANGE_FAIL';
    END IF;
    EXECUTE 'ALTER TABLE tenant_a1a1a1a_attendance.plg_attendance_records DROP COLUMN s21a_probe';
END
$$;

BEGIN;
SET LOCAL ROLE openerp_app;
DO $$
BEGIN
    BEGIN
        PERFORM core_meta.op_assert_backup_proof(
            'a1a1a1a1-1111-4111-8111-a1a1a1a1a1a1',
            'attendance', 'tenant_a1a1a1a_attendance',
            'MIGRATION_DESTRUCTIVE', NULL);
        RAISE EXCEPTION 'S21A10_GATE_WITHOUT_TOKEN_LEAK';
    EXCEPTION WHEN raise_exception THEN
        IF SQLERRM NOT LIKE 'PLUGIN_DB_BACKUP_PROOF_TOKEN_REQUIRED%' THEN
            RAISE EXCEPTION 'S21A10_GATE_WRONG_ERROR: %', SQLERRM;
        END IF;
    END;

    BEGIN
        PERFORM core_meta.op_issue_backup_proof_attestation(
            gen_random_uuid(), 'DROP_SCHEMA', repeat('a', 64),
            NULL, NULL, NULL, now(), 300, 's21a_app', NULL);
        RAISE EXCEPTION 'S21A10_APP_ISSUE_LEAK: openerp_app executed issuance';
    EXCEPTION WHEN insufficient_privilege THEN
        NULL;
    END;
END
$$;
COMMIT;

BEGIN;
SET LOCAL ROLE openerp_verifier;
DO $$
BEGIN
    BEGIN
        PERFORM core_meta.op_issue_backup_proof_attestation(
            gen_random_uuid(), 'DROP_SCHEMA', 'not-a-valid-hash',
            NULL, NULL, NULL, now(), 300, 's21a_verifier', NULL);
        RAISE EXCEPTION 'S21A10_INVALID_TOKEN_LEAK';
    EXCEPTION WHEN raise_exception THEN
        IF SQLERRM NOT LIKE 'PLUGIN_DB_BACKUP_PROOF_TOKEN_INVALID%' THEN
            RAISE EXCEPTION 'S21A10_ISSUE_WRONG_ERROR: %', SQLERRM;
        END IF;
    END;
END
$$;
COMMIT;
\echo 'S21A10_FUNCTIONS_FAIL_CLOSED=PASS'

-- ---------------------------------------------------------------------
-- 9. Policy uniqueness and V11.0.1 data_access_mode
-- ---------------------------------------------------------------------
BEGIN;
INSERT INTO core_meta.plugin_db_policy (tenant_id, plugin_key)
VALUES (NULL, NULL);
DO $$
BEGIN
    BEGIN
        INSERT INTO core_meta.plugin_db_policy (tenant_id, plugin_key)
        VALUES (NULL, NULL);
        RAISE EXCEPTION 'S21A11_GLOBAL_POLICY_UNIQUE_LEAK';
    EXCEPTION WHEN unique_violation THEN
        NULL;
    END;
END
$$;
ROLLBACK;

DO $$
DECLARE
    v_mode text;
BEGIN
    SELECT data_access_mode INTO v_mode
      FROM public.tenant_plugins
     WHERE tenant_id = 'a1a1a1a1-1111-4111-8111-a1a1a1a1a1a1'
       AND plugin_key = 'attendance';
    IF v_mode IS DISTINCT FROM 'GATEWAY' THEN
        RAISE EXCEPTION 'S21A11_DATA_ACCESS_DEFAULT_FAIL: %', v_mode;
    END IF;

    IF NOT EXISTS (
        SELECT 1 FROM pg_constraint
         WHERE conname = 'chk_tenant_plugin_data_access_mode'
           AND conrelid = 'public.tenant_plugins'::regclass
    ) THEN
        RAISE EXCEPTION 'S21A11_DATA_ACCESS_CHECK_FAIL';
    END IF;

    UPDATE public.tenant_plugins
       SET data_access_mode = 'DIRECT'
     WHERE tenant_id = 'a1a1a1a1-1111-4111-8111-a1a1a1a1a1a1'
       AND plugin_key = 'attendance';
    BEGIN
        UPDATE public.tenant_plugins
           SET data_access_mode = 'INVALID_MODE'
         WHERE tenant_id = 'a1a1a1a1-1111-4111-8111-a1a1a1a1a1a1'
           AND plugin_key = 'attendance';
        RAISE EXCEPTION 'S21A11_DATA_ACCESS_BAD_MODE_LEAK';
    EXCEPTION WHEN check_violation THEN
        NULL;
    END;
    UPDATE public.tenant_plugins
       SET data_access_mode = 'GATEWAY'
     WHERE tenant_id = 'a1a1a1a1-1111-4111-8111-a1a1a1a1a1a1'
       AND plugin_key = 'attendance';
END
$$;
\echo 'S21A11_POLICY_AND_ACCESS_MODE=PASS'

-- ---------------------------------------------------------------------
-- 10. PUBLIC database privileges (set by bootstrap/test harness)
-- ---------------------------------------------------------------------
DO $$
DECLARE
    v_acl text[];
BEGIN
    SELECT datacl INTO v_acl FROM pg_database WHERE datname = current_database();
    IF v_acl IS NULL THEN
        RAISE EXCEPTION 'S21A12_PUBLIC_PRIVILEGE_FAIL: database ACL is default (PUBLIC has CONNECT/CREATE)';
    END IF;
    IF EXISTS (
        SELECT 1 FROM unnest(v_acl) AS a(entry)
         WHERE entry LIKE '=%'
           AND (entry LIKE '%=c/%' OR entry LIKE '%=C/%' OR entry LIKE '%=c%'
                OR entry LIKE '%=C%')
    ) THEN
        RAISE EXCEPTION 'S21A12_PUBLIC_PRIVILEGE_FAIL: PUBLIC retains CREATE/CONNECT (%)',
            array_to_string(v_acl, ',');
    END IF;
END
$$;
\echo 'S21A12_PUBLIC_DATABASE_PRIVILEGE=PASS'

\echo 'S21A99_VERIFICATION=PASS'
