#!/usr/bin/env bash
# M-02: openerp_control is NOSUPERUSER; only user-settable GUCs; no GRANT SET ON PARAMETER.
set -u
PSQL="docker exec -i openerp-postgres-primary psql -U s21r2_app -d s21_review_r2 -v ON_ERROR_STOP=0"
echo '=== M-02a: control sets user-settable GUC on a generation role (expected success) ==='
$PSQL <<'SQL'
BEGIN;
SET LOCAL ROLE s21r2_control;
ALTER ROLE s21r2_pdb_a_emp_g1 SET search_path = tenant_a1a1a1a_employee, pg_catalog;
ALTER ROLE s21r2_pdb_a_emp_g1 SET statement_timeout = '4000ms';
ALTER ROLE s21r2_pdb_a_emp_g1 SET lock_timeout = '2500ms';
ALTER ROLE s21r2_pdb_a_emp_g1 SET application_name = 'openerp:a1a1a1a:employee:control-set';
RESET ROLE;
COMMIT;
SQL
echo "exit=$?"
echo '=== M-02b: control sets log_statement (SUSET; expected permission denied) ==='
$PSQL <<'SQL'
BEGIN;
SET LOCAL ROLE s21r2_control;
ALTER ROLE s21r2_pdb_a_emp_g1 SET log_statement = 'all';
COMMIT;
SQL
echo "exit=$?"
echo '=== M-02c: control sets log_parameter_max_length (SUSET; expected permission denied) ==='
$PSQL <<'SQL'
BEGIN;
SET LOCAL ROLE s21r2_control;
ALTER ROLE s21r2_pdb_a_emp_g1 SET log_parameter_max_length = 0;
COMMIT;
SQL
echo "exit=$?"
echo '=== M-02d: control sets log_min_duration_statement (SUSET; expected permission denied) ==='
$PSQL <<'SQL'
BEGIN;
SET LOCAL ROLE s21r2_control;
ALTER ROLE s21r2_pdb_a_emp_g1 SET log_min_duration_statement = -1;
COMMIT;
SQL
echo "exit=$?"
echo '=== M-02e: no GRANT SET ON PARAMETER for control ==='
docker exec openerp-postgres-primary psql -U openerp -d s21_review_r2 -Atc "SELECT has_parameter_privilege('s21r2_control','log_statement','SET') AS can_set_log_statement, has_parameter_privilege('s21r2_control','log_parameter_max_length','SET') AS can_set_log_param, has_parameter_privilege('s21r2_control','log_min_duration_statement','SET') AS can_set_log_duration;"
docker exec openerp-postgres-primary psql -U openerp -d s21_review_r2 -Atc "SELECT parname, paracl FROM pg_parameter_acl WHERE parname IN ('log_statement','log_parameter_max_length','log_min_duration_statement');" 2>&1
echo '=== M-02f: superuser (DBA) can set SUSET (expected success) ==='
docker exec openerp-postgres-primary psql -U openerp -d s21_review_r2 -v ON_ERROR_STOP=1 -Atc "ALTER ROLE s21r2_pdb_a_emp_g1 SET log_statement = 'all'; ALTER ROLE s21r2_pdb_a_emp_g1 SET log_parameter_max_length = 0; ALTER ROLE s21r2_pdb_a_emp_g1 SET log_min_duration_statement = -1; SELECT 'dba-settings-ok';"
echo "exit=$?"
echo '=== M-02g: session values as pdb role after control-set user GUC and DBA SUSET ==='
docker exec openerp-postgres-primary psql -U s21r2_pdb_a_emp_g1 -d s21_review_r2 -Atc "SELECT current_setting('search_path'), current_setting('statement_timeout'), current_setting('lock_timeout'), current_setting('application_name'), current_setting('log_statement'), current_setting('log_parameter_max_length'), current_setting('log_min_duration_statement');"
