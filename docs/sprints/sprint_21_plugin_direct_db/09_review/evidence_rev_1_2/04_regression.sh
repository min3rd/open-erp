#!/usr/bin/env bash
# REV-S21-001 re-review 0.5 - regression of groups that PASSed in 1.1.
# Role attributes / provisioner / contract view grant stability / cross-tenant+plugin /
# GUC spoof / DDL denial / rotation-revoke / audit sequence append-only.
set -u
DB=s21_review_r3
TA=a1a1a1a1-1111-4111-8111-a1a1a1a1a1a1
TB=b2b2b2b2-2222-4222-8222-b2b2b2b2b2b2
EMP=tenant_a1a1a1a_employee
PASS=0; FAIL=0
section() { printf '\n===== %s =====\n' "$1"; }
assert_eq() { if [ "$2" = "$3" ]; then echo "PASS $1"; PASS=$((PASS+1)); else echo "FAIL $1 expected=[$2] actual=[$3]"; FAIL=$((FAIL+1)); fi; }
assert_contains() { if printf '%s' "$3" | grep -q "$2"; then echo "PASS $1"; PASS=$((PASS+1)); else echo "FAIL $1 (missing [$2]); output=[$3]"; FAIL=$((FAIL+1)); fi; }
ADMIN() { docker exec openerp-postgres-primary psql -U openerp -d "$DB" -qAt -v ON_ERROR_STOP=1 -c "$1"; }
AS() { docker exec -u postgres openerp-postgres-primary psql -U "$1" -d "$DB" -v ON_ERROR_STOP=1 -Atc "$2" 2>&1; }
AS_SU() { docker exec openerp-postgres-primary psql -U openerp -d "$DB" -qAt -v ON_ERROR_STOP=1 -c "SET ROLE $1; $2 RESET ROLE;" 2>&1; }
APP_AUDIT() { # action detail_sql
  docker exec -i -u postgres openerp-postgres-primary psql -U s21r3_app -d "$DB" -qAt -v ON_ERROR_STOP=1 <<SQL
BEGIN;
SET LOCAL app.current_tenant_id='$TA';
INSERT INTO core_meta.plugin_db_audit (tenant_id,plugin_key,action,actor,detail) VALUES ('$TA','employee','$1',current_user,$2) RETURNING 1;
COMMIT;
SQL
}

section "A. Role attributes / NOBYPASSRLS / login / control+provisioner+migrator+verifier"
assert_eq "A01 all s21r3 roles NOBYPASSRLS" "0" "$(ADMIN "select count(*) from pg_roles where rolname like 's21r3_%' and rolbypassrls;")"
assert_eq "A02 all s21r3 roles non-superuser" "0" "$(ADMIN "select count(*) from pg_roles where rolname like 's21r3_%' and rolsuper;")"
assert_eq "A03 no s21r3 role has CREATEDB" "0" "$(ADMIN "select count(*) from pg_roles where rolname like 's21r3_%' and rolcreatedb;")"
assert_eq "A04 only control has CREATEROLE" "s21r3_control" "$(ADMIN "select string_agg(rolname,',' order by rolname) from pg_roles where rolname like 's21r3_%' and rolcreaterole;")"
assert_eq "A05 meta/migrator/control/verifier NOLOGIN" "4" "$(ADMIN "select count(*) from pg_roles where rolname in ('s21r3_meta','s21r3_migrator','s21r3_control','s21r3_verifier') and not rolcanlogin;")"
assert_eq "A06 app/provisioner/platform LOGIN" "3" "$(ADMIN "select count(*) from pg_roles where rolname in ('s21r3_app','s21r3_provisioner','s21r3_platform') and rolcanlogin;")"
assert_eq "A07 control member of pg_signal_backend" "1" "$(ADMIN "select count(*) from pg_auth_members m join pg_roles r on r.oid=m.roleid join pg_roles g on g.oid=m.member where r.rolname='pg_signal_backend' and g.rolname='s21r3_control';")"
assert_eq "A08 control->app membership INHERIT FALSE SET TRUE" "1" "$(ADMIN "select count(*) from pg_auth_members m join pg_roles r on r.oid=m.roleid join pg_roles g on g.oid=m.member where r.rolname='s21r3_control' and g.rolname='s21r3_app' and not m.inherit_option and m.set_option;")"
assert_eq "A09 provisioner->migrator INHERIT FALSE SET TRUE" "1" "$(ADMIN "select count(*) from pg_auth_members m join pg_roles r on r.oid=m.roleid join pg_roles g on g.oid=m.member where r.rolname='s21r3_migrator' and g.rolname='s21r3_provisioner' and not m.inherit_option and m.set_option;")"
assert_eq "A10 migrator->owner SET TRUE" "4" "$(ADMIN "select count(*) from pg_auth_members m join pg_roles r on r.oid=m.roleid join pg_roles g on g.oid=m.member where r.rolname like 's21r3_%_owner' and g.rolname='s21r3_migrator' and m.set_option;")"
assert_eq "A11 app->verifier INHERIT FALSE SET TRUE" "1" "$(ADMIN "select count(*) from pg_auth_members m join pg_roles r on r.oid=m.roleid join pg_roles g on g.oid=m.member where r.rolname='s21r3_verifier' and g.rolname='s21r3_app' and not m.inherit_option and m.set_option;")"
assert_eq "A12 provisioner search_path=pg_catalog" "pg_catalog" "$(AS s21r3_provisioner 'show search_path;')"
assert_eq "A13 provisioner log_statement=ddl" "ddl" "$(AS s21r3_provisioner 'show log_statement;')"
assert_contains "A14 verifier cannot login (FATAL)" "FATAL" "$(docker exec -u postgres openerp-postgres-primary psql -U s21r3_verifier -d "$DB" -Atc 'select 1' 2>&1)"
assert_eq "A15 pbk/prs connection limit 1" "2" "$(ADMIN "select count(*) from pg_roles where rolname in ('s21r3_pbk_a_emp_r1','s21r3_prs_a_emp_r1') and rolconnlimit=1;")"

section "A2. Create attendance generation 2 (contract grant stability across generations)"
ADMIN "delete from core_meta.plugin_db_role_binding where role_name='s21r3_pdb_a_att_g2'; delete from core_meta.plugin_db_credential where role_name='s21r3_pdb_a_att_g2';" >/dev/null 2>&1
ADMIN "drop role if exists s21r3_pdb_a_att_g2;" >/dev/null 2>&1
docker exec -i openerp-postgres-primary psql -U openerp -d "$DB" -qAt -v ON_ERROR_STOP=1 >/dev/null 2>&1 <<'SQL'
SET ROLE s21r3_control;
CREATE ROLE s21r3_pdb_a_att_g2 NOLOGIN NOSUPERUSER NOBYPASSRLS NOCREATEDB NOCREATEROLE INHERIT CONNECTION LIMIT 5 VALID UNTIL '2030-01-01';
GRANT s21r3_a_att_app TO s21r3_pdb_a_att_g2;
GRANT s21r3_a_reader TO s21r3_pdb_a_att_g2;
ALTER ROLE s21r3_pdb_a_att_g2 SET search_path = tenant_a1a1a1a_attendance, pg_catalog;
ALTER ROLE s21r3_pdb_a_att_g2 SET application_name = 'openerp:a1a1a1a:attendance:g2';
RESET ROLE;
SQL
ADMIN "INSERT INTO core_meta.plugin_db_role_binding (role_name,tenant_id,plugin_key,schema_name,status,settings_status,settings_applied_at,settings_applied_by,valid_until) VALUES ('s21r3_pdb_a_att_g2','$TA','attendance','tenant_a1a1a1a_attendance','ACTIVE','APPLIED',now(),'openerp_dba_job','2030-01-01');" >/dev/null
ADMIN "INSERT INTO core_meta.plugin_db_credential (tenant_id,plugin_key,role_name,schema_name,generation,status,secret_ref,secret_fingerprint,expires_at,created_by) VALUES ('$TA','attendance','s21r3_pdb_a_att_g2','tenant_a1a1a1a_attendance',2,'ACTIVE','vault:s21-r3/placeholder-5','hmac-placeholder-5',now()+interval '1 hour','review-setup');" >/dev/null
ADMIN "ALTER ROLE s21r3_pdb_a_att_g2 SET log_statement='all'; ALTER ROLE s21r3_pdb_a_att_g2 SET log_parameter_max_length=0; ALTER ROLE s21r3_pdb_a_att_g2 SET log_min_duration_statement=-1;" >/dev/null
docker exec openerp-postgres-primary psql -U openerp -d "$DB" -qAt -v ON_ERROR_STOP=1 -c "SET ROLE s21r3_control; ALTER ROLE s21r3_pdb_a_att_g2 LOGIN; RESET ROLE;" >/dev/null
assert_eq "A16 attendance gen2 login works" "$TA" "$(AS s21r3_pdb_a_att_g2 'select public.op_plugin_tenant();')"
assert_eq "A17 pdb connection limits (5 roles)" "s21r3_pdb_a_att_g1=5,s21r3_pdb_a_att_g2=5,s21r3_pdb_a_emp_g1=5,s21r3_pdb_a_emp_g2=5,s21r3_pdb_b_emp_g1=5" "$(ADMIN "select string_agg(rolname||'='||rolconnlimit, ',' order by rolname) from pg_roles where rolname like 's21r3_pdb_%';")"

section "B. Provisioner chain / MIGRATION_ROLE_USED audit / missing membership fail-closed"
assert_eq "B01 provisioner can SET ROLE migrator then owner and run DDL" "0" "$(docker exec -i -u postgres openerp-postgres-primary psql -U s21r3_provisioner -d "$DB" -qAt -v ON_ERROR_STOP=1 >/dev/null 2>&1 <<'SQL'
BEGIN;
SET LOCAL ROLE s21r3_migrator;
SET LOCAL ROLE s21r3_a_emp_owner;
CREATE TABLE tenant_a1a1a1a_employee.s21r3_prov_probe (id integer);
RESET ROLE;
COMMIT;
SQL
echo $?)"
assert_eq "B02 provisioned table owner a_emp_owner" "s21r3_a_emp_owner" "$(ADMIN "select tableowner from pg_tables where schemaname='$EMP' and tablename='s21r3_prov_probe';")"
assert_eq "B03 app audit MIGRATION_ROLE_USED insert" "1" "$(APP_AUDIT MIGRATION_ROLE_USED "'{}'::jsonb" | tail -1)"
assert_eq "B04 rogue cannot SET ROLE migrator" "1" "$(AS s21r3_rogue 'SET ROLE s21r3_migrator;' >/dev/null 2>&1; echo $?)"
ADMIN "drop table tenant_a1a1a1a_employee.s21r3_prov_probe;" >/dev/null

section "C. Contract view: owner, grant, revoke, stable across generations, GUC spoof"
assert_eq "C01 contract view owner openerp_meta" "s21r3_meta" "$(ADMIN "select viewowner from pg_views where schemaname='$EMP' and viewname='api_employee_identity_v';")"
assert_eq "C02 source table owner a_emp_owner" "s21r3_a_emp_owner" "$(ADMIN "select tableowner from pg_tables where schemaname='$EMP' and tablename='plg_employee_profiles';")"
assert_eq "C03 consumer gen1 reads contract view (4 rows)" "4" "$(AS s21r3_pdb_a_att_g1 "select count(*) from $EMP.api_employee_identity_v;")"
assert_eq "C04 consumer gen2 reads contract view (4 rows)" "4" "$(AS s21r3_pdb_a_att_g2 "select count(*) from $EMP.api_employee_identity_v;")"
assert_eq "C05 non-consumer employee app denied contract view" "1" "$(AS s21r3_pdb_a_emp_g1 "select count(*) from $EMP.api_employee_identity_v;" >/dev/null 2>&1; echo $?)"
assert_eq "C06 tenant B denied contract view" "1" "$(AS s21r3_pdb_b_emp_g1 "select count(*) from $EMP.api_employee_identity_v;" >/dev/null 2>&1; echo $?)"
assert_eq "C07 GUC spoof tenant B does not change contract view" "4" "$(AS s21r3_pdb_a_att_g1 "SET app.current_tenant_id='$TB'; select count(*) from $EMP.api_employee_identity_v;" | tail -1)"
AS_SU s21r3_meta "REVOKE SELECT ON $EMP.api_employee_identity_v FROM s21r3_a_att_app;" >/dev/null
assert_eq "C08 revoke contract: gen1 denied" "1" "$(AS s21r3_pdb_a_att_g1 "select count(*) from $EMP.api_employee_identity_v;" >/dev/null 2>&1; echo $?)"
assert_eq "C09 revoke contract: stable consumer app denied" "1" "$(AS s21r3_app "select count(*) from $EMP.api_employee_identity_v;" >/dev/null 2>&1; echo $?)"
AS_SU s21r3_meta "GRANT SELECT ON $EMP.api_employee_identity_v TO s21r3_a_att_app;" >/dev/null
assert_eq "C10 re-grant contract: gen1 reads" "4" "$(AS s21r3_pdb_a_att_g1 "select count(*) from $EMP.api_employee_identity_v;")"
assert_eq "C11 re-grant contract: gen2 reads" "4" "$(AS s21r3_pdb_a_att_g2 "select count(*) from $EMP.api_employee_identity_v;")"
assert_eq "C12 meta denied CREATE view without schema CREATE" "1" "$(AS_SU s21r3_meta "CREATE VIEW $EMP.s21r3_preflight_v AS SELECT id FROM $EMP.plg_employee_profiles;" >/dev/null 2>&1; echo $?)"
AS_SU s21r3_a_emp_owner "GRANT CREATE ON SCHEMA $EMP TO s21r3_meta;" >/dev/null
assert_eq "C13 meta creates view with temporary CREATE grant" "0" "$(AS_SU s21r3_meta "CREATE VIEW $EMP.s21r3_preflight_v AS SELECT id FROM $EMP.plg_employee_profiles;" >/dev/null 2>&1; echo $?)"
AS_SU s21r3_a_emp_owner "REVOKE CREATE ON SCHEMA $EMP FROM s21r3_meta;" >/dev/null
AS_SU s21r3_meta "DROP VIEW $EMP.s21r3_preflight_v;" >/dev/null
assert_eq "C14 temporary CREATE grant removed" "f" "$(ADMIN "select has_schema_privilege('s21r3_meta','$EMP','CREATE');")"

section "D. Cross-tenant / cross-plugin / core_read / GUC spoof"
assert_eq "D01 pdb A employee reads own schema 4 rows" "4" "$(AS s21r3_pdb_a_emp_g1 "select count(*) from $EMP.plg_employee_profiles;")"
assert_eq "D02 pdb A cannot read tenant B schema" "1" "$(AS s21r3_pdb_a_emp_g1 "select count(*) from tenant_b2b2b2b_employee.plg_employee_profiles;" >/dev/null 2>&1; echo $?)"
assert_eq "D03 pdb B reads own schema 1 row" "1" "$(AS s21r3_pdb_b_emp_g1 "select count(*) from tenant_b2b2b2b_employee.plg_employee_profiles;")"
assert_eq "D04 pdb A cannot read producer base table from consumer plugin" "1" "$(AS s21r3_pdb_a_att_g1 "select count(*) from $EMP.plg_employee_profiles;" >/dev/null 2>&1; echo $?)"
assert_eq "D05 pdb A cannot read Core source table" "1" "$(AS s21r3_pdb_a_emp_g1 "select count(*) from public.core_user_scope;" >/dev/null 2>&1; echo $?)"
assert_eq "D06 pdb A core_read scope = 2 rows" "2" "$(AS s21r3_pdb_a_emp_g1 "select count(*) from core_read.user_scope_v;")"
assert_eq "D07 GUC spoof tenant B still returns A rows" "2" "$(AS s21r3_pdb_a_emp_g1 "SET app.current_tenant_id='$TB'; select count(*) from core_read.user_scope_v;" | tail -1)"
assert_eq "D08 pdb B core_read scope = 1 row" "1" "$(AS s21r3_pdb_b_emp_g1 "select count(*) from core_read.user_scope_v;")"
assert_eq "D09 pdb A cannot SET ROLE reader B" "1" "$(AS s21r3_pdb_a_emp_g1 'SET ROLE s21r3_b_reader;' >/dev/null 2>&1; echo $?)"

section "E. DDL denial (persistent)"
assert_eq "E01 pdb CREATE TABLE denied" "1" "$(AS s21r3_pdb_a_emp_g1 "create table $EMP.s21r3_hack(id int);" >/dev/null 2>&1; echo $?)"
assert_eq "E02 pdb ALTER TABLE denied" "1" "$(AS s21r3_pdb_a_emp_g1 "alter table $EMP.plg_employee_profiles add column s21r3_hack int;" >/dev/null 2>&1; echo $?)"
assert_eq "E03 pdb CREATE SCHEMA denied" "1" "$(AS s21r3_pdb_a_emp_g1 'create schema s21r3_hack;' >/dev/null 2>&1; echo $?)"
assert_eq "E04 pdb CREATE TABLE public denied" "1" "$(AS s21r3_pdb_a_emp_g1 'create table public.s21r3_hack(id int);' >/dev/null 2>&1; echo $?)"

section "F. Rotation / revoke / generation stability"
assert_eq "F01 gen1 tenant mapping" "$TA" "$(AS s21r3_pdb_a_emp_g1 'select public.op_plugin_tenant();')"
assert_eq "F02 gen2 tenant mapping" "$TA" "$(AS s21r3_pdb_a_emp_g2 'select public.op_plugin_tenant();')"
ADMIN "update core_meta.plugin_db_role_binding set status='REVOKED', revoked_at=now() where role_name='s21r3_pdb_a_emp_g1'; update core_meta.plugin_db_credential set status='REVOKED', revoked_at=now() where role_name='s21r3_pdb_a_emp_g1';" >/dev/null
assert_eq "F03 gen1 op_plugin_tenant NULL after revoke" "t" "$(AS s21r3_pdb_a_emp_g1 'select public.op_plugin_tenant() is null;')"
assert_eq "F04 gen1 core_read 0 rows after revoke" "0" "$(AS s21r3_pdb_a_emp_g1 'select count(*) from core_read.user_scope_v;')"
assert_eq "F05 gen2 unaffected after gen1 revoke" "$TA" "$(AS s21r3_pdb_a_emp_g2 'select public.op_plugin_tenant();')"
assert_eq "F06 gen2 core_read still 2 rows" "2" "$(AS s21r3_pdb_a_emp_g2 'select count(*) from core_read.user_scope_v;')"
assert_eq "F07 gen2 attendance contract view still granted" "4" "$(AS s21r3_pdb_a_att_g2 "select count(*) from $EMP.api_employee_identity_v;")"
ADMIN "update core_meta.plugin_db_role_binding set status='ACTIVE', revoked_at=null where role_name='s21r3_pdb_a_emp_g1'; update core_meta.plugin_db_credential set status='ACTIVE', revoked_at=null where role_name='s21r3_pdb_a_emp_g1';" >/dev/null
assert_eq "F08 gen1 restored mapping" "$TA" "$(AS s21r3_pdb_a_emp_g1 'select public.op_plugin_tenant();')"
assert_eq "F09 revoke audit row insert" "1" "$(APP_AUDIT REVOKE "jsonb_build_object('role','s21r3_pdb_a_emp_g1')" | tail -1)"

section "G. Audit sequence append-only / verifier/app table boundaries"
assert_eq "G01 app audit INSERT RETURNING id" "1" "$(APP_AUDIT ISSUE "'{}'::jsonb" | tail -1)"
assert_eq "G02 app audit UPDATE denied" "1" "$(AS s21r3_app "update core_meta.plugin_db_audit set actor='x' where action='ISSUE';" >/dev/null 2>&1; echo $?)"
assert_eq "G03 app audit DELETE denied" "1" "$(AS s21r3_app "delete from core_meta.plugin_db_audit where action='ISSUE';" >/dev/null 2>&1; echo $?)"
assert_eq "G04 migrator audit INSERT RETURNING id" "1" "$(AS_SU s21r3_migrator "insert into core_meta.plugin_db_audit (tenant_id,plugin_key,action,actor) values ('$TA','employee','MIGRATION_ROLE_USED',current_user) returning 1;" | tail -1)"
assert_eq "G05 migrator audit UPDATE denied" "1" "$(AS_SU s21r3_migrator "update core_meta.plugin_db_audit set actor='x';" >/dev/null 2>&1; echo $?)"
assert_eq "G06 app can SELECT attestation (RLS tenant A)" "t" "$(AS s21r3_app "SET app.current_tenant_id='$TA'; select count(*)>0 from core_meta.plugin_db_backup_attestation;" | tail -1)"
assert_eq "G07 app cannot INSERT attestation directly" "1" "$(AS s21r3_app "insert into core_meta.plugin_db_backup_attestation (token_hash) values ('x');" >/dev/null 2>&1; echo $?)"
assert_eq "G08 verifier cannot INSERT attestation directly" "3" "$(docker exec -i -u postgres openerp-postgres-primary psql -U s21r3_app -d "$DB" -qAt -v ON_ERROR_STOP=1 >/dev/null 2>&1 <<'SQL'
BEGIN;
SET LOCAL ROLE s21r3_verifier;
INSERT INTO core_meta.plugin_db_backup_attestation (token_hash) VALUES ('x');
COMMIT;
SQL
echo $?)"
G09_OUT=$(docker exec -i -u postgres openerp-postgres-primary psql -U s21r3_app -d "$DB" -qAt -v ON_ERROR_STOP=1 2>&1 <<SQL
BEGIN;
SET LOCAL ROLE s21r3_verifier;
INSERT INTO core_meta.plugin_db_audit (tenant_id,plugin_key,action,actor) VALUES ('$TA','employee','VERIFIER_ROLE_USED',current_user);
COMMIT;
SQL
)
echo "G09 detail: $G09_OUT"
assert_contains "G09 verifier audit insert blocked by missing sequence grant (design gap)" "permission denied for sequence plugin_db_audit_id_seq" "$G09_OUT"

section "H. Platform NOBYPASSRLS / named policy / no secret-key-attestation"
assert_eq "H01 platform NOBYPASSRLS" "f" "$(ADMIN "select rolbypassrls from pg_roles where rolname='s21r3_platform';")"
assert_eq "H02 platform reads policy via named policy" "t" "$(AS s21r3_platform 'select count(*)>=0 from core_meta.plugin_db_policy;' | tail -1)"
assert_eq "H03 platform cannot read secret" "1" "$(AS s21r3_platform 'select count(*) from core_meta.plugin_db_secret;' >/dev/null 2>&1; echo $?)"
assert_eq "H04 platform cannot read backup_key" "1" "$(AS s21r3_platform 'select count(*) from core_meta.plugin_db_backup_key;' >/dev/null 2>&1; echo $?)"
assert_eq "H05 platform cannot read attestation" "1" "$(AS s21r3_platform 'select count(*) from core_meta.plugin_db_backup_attestation;' >/dev/null 2>&1; echo $?)"
assert_eq "H06 platform cannot SET ROLE tenant direct role" "1" "$(AS s21r3_platform 'SET ROLE s21r3_pdb_a_emp_g1;' >/dev/null 2>&1; echo $?)"

section "I. Regression summary"
echo "REGRESSION_PASS=$PASS"
echo "REGRESSION_FAIL=$FAIL"
