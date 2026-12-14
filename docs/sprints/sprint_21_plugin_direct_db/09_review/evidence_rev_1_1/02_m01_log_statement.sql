-- M-01: log_statement valid values and settings gate (review 0.4)
-- Run as openerp (superuser/DBA equivalent) on s21_review_r2.

\echo '=== M-01a: invalid value ddl,mod must fail ==='
ALTER ROLE s21r2_pdb_a_emp_g1 SET log_statement = 'ddl,mod';

\echo '=== M-01b: DBA/superuser applies valid SUSET values (already applied in setup) ==='
SHOW log_statement;
SELECT rolname, rolconfig FROM pg_roles
 WHERE rolname IN ('s21r2_pdb_a_emp_g1','s21r2_pdb_a_att_g1','s21r2_pdb_a_emp_g2','s21r2_pdb_b_emp_g1','s21r2_pbk_a_emp_r1','s21r2_prs_a_emp_r1','s21r2_provisioner')
 ORDER BY rolname;
SELECT setconfig FROM pg_db_role_setting s JOIN pg_roles r ON r.oid=s.setrole
 WHERE r.rolname='s21r2_provisioner';

\echo '=== M-01c: PENDING/NOLOGIN role cannot log in ==='
CREATE ROLE s21r2_pdb_pending NOLOGIN NOSUPERUSER NOBYPASSRLS NOCREATEDB NOCREATEROLE
    INHERIT CONNECTION LIMIT 5 VALID UNTIL '2030-01-01';
GRANT s21r2_a_employee_app TO s21r2_pdb_pending;
GRANT s21r2_a_reader TO s21r2_pdb_pending;
ALTER ROLE s21r2_pdb_pending SET search_path = tenant_a1a1a1a_employee, pg_catalog;
INSERT INTO core_meta.plugin_db_role_binding
    (role_name, tenant_id, plugin_key, schema_name, status, settings_status,
     settings_applied_at, settings_applied_by, valid_until)
VALUES ('s21r2_pdb_pending','a1a1a1a1-1111-4111-8111-a1a1a1a1a1a1','employee',
        'tenant_a1a1a1a_employee','PENDING','PENDING_DBA',NULL,NULL,'2030-01-01');
GRANT s21r2_pdb_pending TO s21r2_control WITH ADMIN TRUE, INHERIT FALSE, SET FALSE;

\echo '=== M-01d: overdue settings deadline -> fail-closed (simulated DBA job) ==='
CREATE ROLE s21r2_pdb_overdue NOLOGIN NOSUPERUSER NOBYPASSRLS NOCREATEDB NOCREATEROLE
    INHERIT CONNECTION LIMIT 5 VALID UNTIL '2030-01-01';
GRANT s21r2_a_employee_app TO s21r2_pdb_overdue;
GRANT s21r2_a_reader TO s21r2_pdb_overdue;
ALTER ROLE s21r2_pdb_overdue SET search_path = tenant_a1a1a1a_employee, pg_catalog;
INSERT INTO core_meta.plugin_db_role_binding
    (role_name, tenant_id, plugin_key, schema_name, status, settings_status,
     settings_applied_at, settings_applied_by, valid_until, created_at)
VALUES ('s21r2_pdb_overdue','a1a1a1a1-1111-4111-8111-a1a1a1a1a1a1','employee',
        'tenant_a1a1a1a_employee','PENDING','PENDING_DBA',NULL,NULL,'2030-01-01', now() - interval '10 minutes');
GRANT s21r2_pdb_overdue TO s21r2_control WITH ADMIN TRUE, INHERIT FALSE, SET FALSE;

DO $$
DECLARE
    v_deadline timestamptz;
BEGIN
    SELECT created_at + interval '120 seconds' INTO v_deadline
      FROM core_meta.plugin_db_role_binding
     WHERE role_name = 's21r2_pdb_overdue';
    IF v_deadline IS NULL THEN
        RAISE EXCEPTION 'PLUGIN_DB_LOG_SETTINGS_PENDING: binding missing';
    END IF;
    IF now() > v_deadline THEN
        RAISE EXCEPTION 'PLUGIN_DB_LOG_SETTINGS_PENDING: deadline exceeded at %', v_deadline;
    END IF;
    RAISE NOTICE 'settings deadline still valid';
END $$;

\echo '=== M-01e: audit LOG_SETTINGS_PENDING and drop overdue role (simulated DBA job) ==='
INSERT INTO core_meta.plugin_db_audit (tenant_id, plugin_key, action, actor, detail)
VALUES ('a1a1a1a1-1111-4111-8111-a1a1a1a1a1a1','employee','LOG_SETTINGS_PENDING','openerp_dba_job',
        jsonb_build_object('role','s21r2_pdb_overdue','reason','settings deadline exceeded'));
BEGIN;
SET LOCAL ROLE s21r2_control;
DROP ROLE s21r2_pdb_overdue;
RESET ROLE;
COMMIT;

\echo '=== M-01f: DBA applies settings then control LOGIN for pending role ==='
ALTER ROLE s21r2_pdb_pending SET log_statement = 'all';
ALTER ROLE s21r2_pdb_pending SET log_parameter_max_length = 0;
ALTER ROLE s21r2_pdb_pending SET log_min_duration_statement = -1;
UPDATE core_meta.plugin_db_role_binding
   SET settings_status = 'APPLIED', settings_applied_at = now(), settings_applied_by = 'openerp_dba_job',
       status = 'ACTIVE'
 WHERE role_name = 's21r2_pdb_pending' AND settings_status = 'PENDING_DBA';
BEGIN;
SET LOCAL ROLE s21r2_control;
ALTER ROLE s21r2_pdb_pending LOGIN;
RESET ROLE;
COMMIT;

\echo '=== M-01g: final role settings ==='
SELECT r.rolname, s.setconfig
  FROM pg_db_role_setting s JOIN pg_roles r ON r.oid=s.setrole
 WHERE r.rolname IN ('s21r2_pdb_a_emp_g1','s21r2_pdb_a_att_g1','s21r2_pdb_a_emp_g2','s21r2_pdb_b_emp_g1','s21r2_pbk_a_emp_r1','s21r2_prs_a_emp_r1','s21r2_pdb_pending','s21r2_provisioner')
 ORDER BY r.rolname;
