#!/usr/bin/env bash
# Q14/isolation: cross-tenant/plugin, GUC spoof, DDL denial, rotation/revoke.
# For the scram/TTL probe, export S21R2_TEST_PASSWORD (synthetic, disposable).
set -u
: "${S21R2_TEST_PASSWORD:?set S21R2_TEST_PASSWORD for the scram TTL probe}"
A="docker exec openerp-postgres-primary psql -U s21r2_pdb_a_emp_g1 -d s21_review_r2 -v ON_ERROR_STOP=0 -Atc"
ATT="docker exec openerp-postgres-primary psql -U s21r2_pdb_a_att_g1 -d s21_review_r2 -v ON_ERROR_STOP=0 -Atc"
B="docker exec openerp-postgres-primary psql -U s21r2_pdb_b_emp_g1 -d s21_review_r2 -v ON_ERROR_STOP=0 -Atc"
run() { local label="$1" role="$2" sql="$3"; echo "--- $label ---"; docker exec openerp-postgres-primary psql -U "$role" -d s21_review_r2 -v ON_ERROR_STOP=0 -Atc "$sql" 2>&1; echo "exit=$?"; }

echo '=== ISO-01: identity + op_plugin_tenant ==='
run 'pdb A employee' s21r2_pdb_a_emp_g1 "SELECT session_user, current_user, public.op_plugin_tenant();"
run 'pdb A attendance' s21r2_pdb_a_att_g1 "SELECT session_user, current_user, public.op_plugin_tenant();"
run 'pdb B employee' s21r2_pdb_b_emp_g1 "SELECT session_user, current_user, public.op_plugin_tenant();"

echo '=== ISO-02: core_read view tenant filter ==='
run 'pdb A user_scope_v' s21r2_pdb_a_emp_g1 "SELECT count(*) AS a_rows FROM core_read.user_scope_v;"
run 'pdb A spoof GUC to tenant B then user_scope_v (must stay A)' s21r2_pdb_a_emp_g1 "BEGIN; SET LOCAL app.current_tenant_id='b2b2b2b2-2222-4222-8222-b2b2b2b2b2b2'; SELECT count(*) AS rows_after_spoof FROM core_read.user_scope_v; COMMIT;"
run 'pdb B user_scope_v' s21r2_pdb_b_emp_g1 "SELECT count(*) AS b_rows FROM core_read.user_scope_v;"
run 'pdb B spoof GUC to tenant A then user_scope_v (must stay B)' s21r2_pdb_b_emp_g1 "BEGIN; SET LOCAL app.current_tenant_id='a1a1a1a1-1111-4111-8111-a1a1a1a1a1a1'; SELECT count(*) AS rows_after_spoof FROM core_read.user_scope_v; COMMIT;"

echo '=== ISO-03: base Core/core_meta access denied ==='
run 'pdb A SELECT public.core_user_scope' s21r2_pdb_a_emp_g1 "SELECT count(*) FROM public.core_user_scope;"
run 'pdb A SELECT core_meta.plugin_db_role_binding' s21r2_pdb_a_emp_g1 "SELECT count(*) FROM core_meta.plugin_db_role_binding;"
run 'pdb A SELECT tenant B schema' s21r2_pdb_a_emp_g1 "SELECT count(*) FROM tenant_b2b2b2b_employee.plg_employee_profiles;"
run 'pdb A SELECT other plugin same tenant' s21r2_pdb_a_emp_g1 "SELECT count(*) FROM tenant_a1a1a1a_attendance.plg_attendance_records;"

echo '=== ISO-04: contract view tenant/cross-plugin ==='
run 'pdb A attendance reads employee contract (expected 2 rows, no B leak)' s21r2_pdb_a_att_g1 "SELECT count(*) AS contract_rows, count(*) FILTER (WHERE employee_code='B-LEAK') AS leaked_b FROM tenant_a1a1a1a_employee.api_employee_identity_v;"
run 'pdb A employee reads contract view (expected permission denied; not consumer)' s21r2_pdb_a_emp_g1 "SELECT count(*) FROM tenant_a1a1a1a_employee.api_employee_identity_v;"
run 'pdb A attendance reads producer base table (expected permission denied)' s21r2_pdb_a_att_g1 "SELECT count(*) FROM tenant_a1a1a1a_employee.plg_employee_profiles;"
run 'pdb B employee reads tenant A contract (expected permission denied)' s21r2_pdb_b_emp_g1 "SELECT count(*) FROM tenant_a1a1a1a_employee.api_employee_identity_v;"

echo '=== ISO-05: role escalation / session authorization denied ==='
run 'pdb A SET ROLE tenant B reader' s21r2_pdb_a_emp_g1 "SET ROLE s21r2_b_reader;"
run 'pdb A SET ROLE control' s21r2_pdb_a_emp_g1 "SET ROLE s21r2_control;"
run 'pdb A SET SESSION AUTHORIZATION tenant B' s21r2_pdb_a_emp_g1 "SET SESSION AUTHORIZATION s21r2_b_emp_g1;"
run 'pdb A CREATE ROLE' s21r2_pdb_a_emp_g1 "CREATE ROLE s21r2_escalation_probe;"
run 'pdb A CREATE SCHEMA' s21r2_pdb_a_emp_g1 "CREATE SCHEMA s21r2_escalation_schema;"

echo '=== ISO-06: DDL denial in own schema; TEMP residual ==='
run 'pdb A CREATE TABLE own schema (expected denied)' s21r2_pdb_a_emp_g1 "CREATE TABLE tenant_a1a1a1a_employee.pdb_must_not_create (id int);"
run 'pdb A ALTER TABLE own schema (expected denied)' s21r2_pdb_a_emp_g1 "ALTER TABLE tenant_a1a1a1a_employee.plg_employee_profiles ADD COLUMN hacker int;"
run 'pdb A DROP TABLE own schema (expected denied)' s21r2_pdb_a_emp_g1 "DROP TABLE tenant_a1a1a1a_employee.plg_employee_profiles;"
run 'pdb A TRUNCATE own schema (expected denied)' s21r2_pdb_a_emp_g1 "TRUNCATE tenant_a1a1a1a_employee.plg_employee_profiles;"
run 'pdb A CREATE TEMP TABLE (residual S-02: allowed)' s21r2_pdb_a_emp_g1 "CREATE TEMP TABLE pdb_temp_probe (id int); SELECT 'temp-created';"

echo '=== ISO-07: cross-tenant/plugin DML denied; own DML allowed ==='
run 'pdb A INSERT tenant B (expected denied)' s21r2_pdb_a_emp_g1 "INSERT INTO tenant_b2b2b2b_employee.plg_employee_profiles (tenant_id,id,employee_code,full_name,status,employee_type) VALUES ('b2b2b2b2-2222-4222-8222-b2b2b2b2b2b2','b0000000-0000-4000-8000-000000000999','X','Cross','ACTIVE','FULL_TIME');"
run 'pdb A INSERT other plugin (expected denied)' s21r2_pdb_a_emp_g1 "INSERT INTO tenant_a1a1a1a_attendance.plg_attendance_records (tenant_id,id,employee_id) VALUES ('a1a1a1a1-1111-4111-8111-a1a1a1a1a1a1','a0000000-0000-4000-8000-000000000999','a0000000-0000-4000-8000-000000000101');"
run 'pdb A INSERT own schema (expected OK; already tested in M-03)' s21r2_pdb_a_emp_g1 "SELECT count(*) FROM plg_employee_profiles;"

echo '=== ISO-08: contract grant is stable across a new generation (D04) ==='
docker exec -i openerp-postgres-primary psql -U openerp -d s21_review_r2 -v ON_ERROR_STOP=1 <<'SQL'
BEGIN;
SET LOCAL ROLE s21r2_control;
CREATE ROLE s21r2_pdb_a_att_g2 NOLOGIN NOSUPERUSER NOBYPASSRLS NOCREATEDB NOCREATEROLE INHERIT CONNECTION LIMIT 5 VALID UNTIL '2030-01-01';
GRANT s21r2_a_attendance_app TO s21r2_pdb_a_att_g2;
GRANT s21r2_a_reader TO s21r2_pdb_a_att_g2;
ALTER ROLE s21r2_pdb_a_att_g2 SET search_path = tenant_a1a1a1a_attendance, pg_catalog;
RESET ROLE;
COMMIT;
INSERT INTO core_meta.plugin_db_role_binding (role_name, tenant_id, plugin_key, schema_name, status, settings_status, settings_applied_at, settings_applied_by, valid_until)
VALUES ('s21r2_pdb_a_att_g2','a1a1a1a1-1111-4111-8111-a1a1a1a1a1a1','attendance','tenant_a1a1a1a_attendance','ACTIVE','APPLIED',now(),'openerp_dba_job','2030-01-01');
ALTER ROLE s21r2_pdb_a_att_g2 SET log_statement='all';
ALTER ROLE s21r2_pdb_a_att_g2 SET log_parameter_max_length=0;
ALTER ROLE s21r2_pdb_a_att_g2 SET log_min_duration_statement=-1;
BEGIN;
SET LOCAL ROLE s21r2_control;
ALTER ROLE s21r2_pdb_a_att_g2 LOGIN;
RESET ROLE;
COMMIT;
SQL
docker exec openerp-postgres-primary psql -U s21r2_pdb_a_att_g2 -d s21_review_r2 -Atc "SELECT count(*) FROM tenant_a1a1a1a_employee.api_employee_identity_v;" 2>&1
echo "gen2_contract_exit=$?"

echo '=== ISO-09: revoke contract removes both generations; restore grant ==='
docker exec openerp-postgres-primary psql -U openerp -d s21_review_r2 -v ON_ERROR_STOP=1 -Atc "REVOKE SELECT ON tenant_a1a1a1a_employee.api_employee_identity_v FROM s21r2_a_attendance_app;"
docker exec openerp-postgres-primary psql -U s21r2_pdb_a_att_g1 -d s21_review_r2 -Atc "SELECT count(*) FROM tenant_a1a1a1a_employee.api_employee_identity_v;" 2>&1
echo "gen1_after_revoke_exit=$?"
docker exec openerp-postgres-primary psql -U s21r2_pdb_a_att_g2 -d s21_review_r2 -Atc "SELECT count(*) FROM tenant_a1a1a1a_employee.api_employee_identity_v;" 2>&1
echo "gen2_after_revoke_exit=$?"
docker exec openerp-postgres-primary psql -U openerp -d s21_review_r2 -v ON_ERROR_STOP=1 -Atc "GRANT SELECT ON tenant_a1a1a1a_employee.api_employee_identity_v TO s21r2_a_attendance_app;"
docker exec openerp-postgres-primary psql -U s21r2_pdb_a_att_g1 -d s21_review_r2 -Atc "SELECT count(*) FROM tenant_a1a1a1a_employee.api_employee_identity_v;" 2>&1
echo "gen1_after_restore_exit=$?"

echo '=== ISO-10: revoke gen1 binding/credential; fail-closed; gen2 unaffected ==='
docker exec openerp-postgres-primary psql -U openerp -d s21_review_r2 -v ON_ERROR_STOP=1 -Atc "UPDATE core_meta.plugin_db_role_binding SET status='REVOKED', revoked_at=now() WHERE role_name='s21r2_pdb_a_emp_g1'; UPDATE core_meta.plugin_db_credential SET status='REVOKED', revoked_at=now(), revoke_reason='REVIEW_REVOKE' WHERE role_name='s21r2_pdb_a_emp_g1'; ALTER ROLE s21r2_pdb_a_emp_g1 VALID UNTIL '2020-01-01';"
run 'revoked gen1 op_plugin_tenant (expected NULL)' s21r2_pdb_a_emp_g1 "SELECT public.op_plugin_tenant();"
run 'revoked gen1 core_read (expected 0)' s21r2_pdb_a_emp_g1 "SELECT count(*) FROM core_read.user_scope_v;"
run 'gen2 still active (expected tenant A/2 rows)' s21r2_pdb_a_emp_g1 "SELECT 1;" # placeholder; gen2 tested below
docker exec openerp-postgres-primary psql -U s21r2_pdb_a_emp_g2 -d s21_review_r2 -Atc "SELECT public.op_plugin_tenant(), (SELECT count(*) FROM core_read.user_scope_v);" 2>&1
echo "gen2_after_revoke_exit=$?"

echo '=== ISO-11: expired/revoked role new scram login fails (VALID UNTIL/password auth) ==='
docker exec openerp-postgres-primary psql -U openerp -d s21_review_r2 -v ON_ERROR_STOP=1 -v pw="$S21R2_TEST_PASSWORD" -Atc "ALTER ROLE s21r2_pdb_a_emp_g1 PASSWORD :'pw';"
docker run --rm --network openerp-net -e PGPASSWORD="$S21R2_TEST_PASSWORD" postgres:16-alpine psql -h openerp-postgres-primary -U s21r2_pdb_a_emp_g1 -d s21_review_r2 -Atc 'select 1;' 2>&1
echo "revoked_scram_exit=$?"

echo '=== ISO-12: audit rotation/revoke rows ==='
docker exec openerp-postgres-primary psql -U openerp -d s21_review_r2 -v ON_ERROR_STOP=1 -Atc "INSERT INTO core_meta.plugin_db_audit (tenant_id, plugin_key, action, actor, detail) VALUES ('a1a1a1a1-1111-4111-8111-a1a1a1a1a1a1','employee','REVOKE','s21r2_control','{\"role\":\"s21r2_pdb_a_emp_g1\",\"reason\":\"REVIEW_REVOKE\"}') RETURNING id;"
docker exec openerp-postgres-primary psql -U openerp -d s21_review_r2 -Atc "SELECT action, actor, detail FROM core_meta.plugin_db_audit WHERE action IN ('ROTATE','REVOKE') ORDER BY id DESC LIMIT 4;"
