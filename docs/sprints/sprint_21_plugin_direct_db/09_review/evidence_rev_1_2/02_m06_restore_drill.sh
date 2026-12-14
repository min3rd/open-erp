#!/usr/bin/env bash
# REV-S21-001 re-review 0.5 - M-06 independent runtime verification.
# PostgreSQL 16.16 real container; disposable DBs s21_review_r3 / s21r3_drill / s21r3_prod.
# Covers: pre-provision drill DB/schema/owner; prs_* cannot CREATE DATABASE/SCHEMA;
# drill pg_restore --schema (no --clean) exit 0 + 4 rows + production fingerprint
# unchanged + drill DB drop; production --schema --clean --if-exists no schema drop;
# preflight missing DB/schema/owner/CONNECT fail-closed; old --clean without --schema
# reproduced as forbidden.
set -u
DB=s21_review_r3
DRILL=s21r3_drill
PROD=s21r3_prod
PRS=s21r3_prs_a_emp_r1
PBK=s21r3_pbk_a_emp_r1
OWNER=s21r3_a_emp_owner
SCHEMA=tenant_a1a1a1a_employee
TOPEN="docker exec openerp-postgres-primary"
PSQL="$TOPEN psql -U openerp"
ADMIN_DB="$PSQL -d postgres"

section() { printf '\n===== %s =====\n' "$1"; }
sql_admin() { $PSQL -d "$1" -v ON_ERROR_STOP=1 -Atc "$2"; }
sql_as() { docker exec -u postgres openerp-postgres-primary psql -U "$1" -d "$2" -v ON_ERROR_STOP=1 -Atc "$3"; }
run_as() { docker exec -u postgres openerp-postgres-primary psql -U "$1" -d "$2" -v ON_ERROR_STOP=1 "${@:3}"; }
fingerprint() {
  sql_admin "$1" "SELECT encode(sha256(convert_to(coalesce(string_agg(c.relname || ':' || a.attname || ':' || format_type(a.atttypid, a.atttypmod) || ':' || a.attnotnull::text, '|' ORDER BY c.relname, a.attnum), ''), 'UTF8')), 'hex') FROM pg_class c JOIN pg_namespace n ON n.oid = c.relnamespace JOIN pg_attribute a ON a.attrelid = c.oid AND a.attnum > 0 AND NOT a.attisdropped WHERE n.nspname = '$2' AND c.relkind IN ('r','p','S') AND c.relname <> 'plugin_schema_history';"
}
run_cmd() { docker exec -u postgres openerp-postgres-primary sh -c "$1"; }

section "0. Environment"
sql_admin postgres "select version();"
$TOPEN pg_dump --version
$TOPEN pg_restore --version
sql_admin "$DB" "select current_database(), current_user;"

section "1. Create drill/prod DBs with pre-provisioned drill owner (M-06)"
$ADMIN_DB -c "DROP DATABASE IF EXISTS $DRILL WITH (FORCE);" >/dev/null
$ADMIN_DB -c "DROP DATABASE IF EXISTS $PROD WITH (FORCE);" >/dev/null
$ADMIN_DB -c "CREATE DATABASE $DRILL OWNER s21r3_drill_owner;"
$ADMIN_DB -c "CREATE DATABASE $PROD OWNER s21r3_drill_owner;"
$ADMIN_DB -c "REVOKE CONNECT ON DATABASE $DRILL FROM PUBLIC;"
$ADMIN_DB -c "REVOKE CONNECT ON DATABASE $PROD FROM PUBLIC;"
echo "-- drill DB owner (must not be prs_*):"
sql_admin postgres "select d.datname, pg_get_userbyid(d.datdba) from pg_database d where d.datname in ('$DRILL','$PROD');"
echo "-- create backup artifact now (needed by negative/positive restore tests):"
run_cmd "rm -f /tmp/s21r3_employee.dump; pg_dump -U $PBK -d $DB --format=custom --schema=$SCHEMA --exclude-table='api_*_v' --no-owner --no-privileges --compress=zstd -f /tmp/s21r3_employee.dump"
echo "dump_rc=$?"
run_cmd "ls -l /tmp/s21r3_employee.dump; sha256sum /tmp/s21r3_employee.dump"

section "2. Preflight fail-closed checks (missing DB / schema / CONNECT / owner)"
echo "-- 2a. missing database: has_database_privilege should be false and pg_database row absent:"
sql_admin postgres "select has_database_privilege('$PRS','s21r3_missing_db','CREATE') as priv_create, (select count(*) from pg_database where datname='s21r3_missing_db') as db_rows;"
echo "-- 2b. missing schema in drill DB: pg_namespace row count should be 0;"
sql_admin "$DRILL" "select count(*) as schema_rows from pg_namespace where nspname='$SCHEMA';"
echo "-- 2c. no CONNECT: prs_* login must fail before schema/owner check:"
set +e
run_as "$PRS" "$DRILL" -c "select 1;" 2>&1
CONNECT_RC=$?
set +e
echo "prs_connect_without_grant_rc=$CONNECT_RC (non-zero expected)"
echo "-- 2d. grant CONNECT but wrong schema owner (schema owned by drill_owner):"
$ADMIN_DB -c "GRANT CONNECT ON DATABASE $DRILL TO $PRS;" >/dev/null
sql_admin "$DRILL" "CREATE SCHEMA $SCHEMA AUTHORIZATION s21r3_drill_owner;" >/dev/null
sql_admin "$DRILL" "select nspname, nspowner::regrole as owner, (nspowner::regrole::text = '$OWNER') as owner_ok from pg_namespace where nspname='$SCHEMA';"
echo "-- 2e. wrong owner: pg_restore --schema as prs_* into schema owned by s21r3_drill_owner (expect non-zero):"
set +e
run_cmd "pg_restore -U $PRS -d $DRILL --no-owner --no-privileges --schema=$SCHEMA -j 1 /tmp/s21r3_employee.dump" 2>&1
WRONG_OWNER_RC=$?
set +e
echo "wrong_owner_restore_rc=$WRONG_OWNER_RC (non-zero expected)"
echo "-- 2f. fix owner to $OWNER for positive drill:"
sql_admin "$DRILL" "DROP SCHEMA $SCHEMA CASCADE; CREATE SCHEMA $SCHEMA AUTHORIZATION $OWNER;" >/dev/null
sql_admin "$DRILL" "select nspname, nspowner::regrole as owner, (nspowner::regrole::text = '$OWNER') as owner_ok from pg_namespace where nspname='$SCHEMA';"

section "3. prs_* least privilege: no CREATE DATABASE / CREATE SCHEMA"
echo "-- 3a. has_database_privilege(prs, drill, CREATE/CONNECT):"
sql_admin "$DRILL" "select has_database_privilege('$PRS', current_database(), 'CREATE') as can_create, has_database_privilege('$PRS', current_database(), 'CONNECT') as can_connect;"
echo "-- 3b. prs CREATE SCHEMA must fail:"
set +e
run_as "$PRS" "$DRILL" -c "CREATE SCHEMA s21r3_hack_schema;" 2>&1
CREATE_SCHEMA_RC=$?
set +e
echo "prs_create_schema_rc=$CREATE_SCHEMA_RC (non-zero expected)"
echo "-- 3c. prs CREATE DATABASE must fail:"
set +e
run_as "$PRS" postgres -c "CREATE DATABASE s21r3_hack_db;" 2>&1
CREATE_DB_RC=$?
set +e
echo "prs_create_database_rc=$CREATE_DB_RC (non-zero expected)"
echo "-- 3d. preflight positive (schema owner + CONNECT + no DB CREATE):"
sql_admin "$DRILL" "select has_database_privilege('$PRS', current_database(), 'CREATE') as prs_db_create, has_schema_privilege('$PRS', '$SCHEMA', 'CREATE') as prs_schema_create, has_database_privilege('$PRS', current_database(), 'CONNECT') as prs_connect;"

section "4. Backup artifact TOC inspection (pbk_* SELECT-only dump)"
run_cmd "pg_restore --list /tmp/s21r3_employee.dump | grep -E 'SCHEMA|TABLE|api_' | head -20"
echo "-- TOC must not contain api_*_v:"
run_cmd "pg_restore --list /tmp/s21r3_employee.dump | grep -c 'api_.*_v' || true"

section "5. Drill restore (documented 0.5 command, no --clean)"
FP_BEFORE=$(sql_admin "$DB" "select core_meta.op_schema_fingerprint('$SCHEMA');")
echo "production_fingerprint_before=$FP_BEFORE"
set +e
run_cmd "pg_restore -U $PRS -d $DRILL --no-owner --no-privileges --schema=$SCHEMA -j 1 /tmp/s21r3_employee.dump" 2>&1
DRILL_RC=$?
set +e
echo "drill_restore_rc=$DRILL_RC (0 expected)"
echo "-- drill row count (4 expected):"
DRILL_ROWS=$(sql_admin "$DRILL" "select count(*) from $SCHEMA.plg_employee_profiles;")
echo "drill_rows=$DRILL_ROWS"
echo "-- drill schema owner after restore (schema pre-created by owner):"
sql_admin "$DRILL" "select nspowner::regrole as schema_owner from pg_namespace where nspname='$SCHEMA';"
echo "-- object owner of restored table (design says <schema>_owner):"
sql_admin "$DRILL" "select tableowner from pg_tables where schemaname='$SCHEMA' and tablename='plg_employee_profiles';"
FP_AFTER_DRILL=$(sql_admin "$DB" "select core_meta.op_schema_fingerprint('$SCHEMA');")
echo "production_fingerprint_after_drill=$FP_AFTER_DRILL"
if [ "$FP_BEFORE" = "$FP_AFTER_DRILL" ]; then echo "fingerprint_before_eq_after_drill=YES"; else echo "fingerprint_before_eq_after_drill=NO"; fi

section "6. Negative reproduction: forbidden --clean WITHOUT --schema as prs_*"
set +e
run_cmd "pg_restore -U $PRS -d $DRILL --no-owner --no-privileges --clean --if-exists -j 1 /tmp/s21r3_employee.dump" 2>&1
OLD_CMD_RC=$?
set +e
echo "old_clean_without_schema_rc=$OLD_CMD_RC (non-zero expected; reproduces M-06)"
echo "-- schema still present after failed old command:"
sql_admin "$DRILL" "select count(*) as schema_rows from pg_namespace where nspname='$SCHEMA';"

section "7. Drop drill DB (cleanup after drill)"
$ADMIN_DB -c "DROP DATABASE $DRILL WITH (FORCE);"
echo "drill_db_dropped=YES"
sql_admin postgres "select count(*) as drill_db_rows from pg_database where datname='$DRILL';"

section "8. Production restore: pre-provisioned schema + dependent contract view + --schema --clean --if-exists"
echo "-- 8a. seed production test DB: schema owner, stale table+1 row created AS owner, dependent contract view api_employee_identity_v (excluded from dump):"
sql_admin "$PROD" "CREATE SCHEMA $SCHEMA AUTHORIZATION $OWNER; SET ROLE $OWNER; CREATE TABLE $SCHEMA.plg_employee_profiles (tenant_id uuid NOT NULL, id uuid NOT NULL, employee_code varchar(40) NOT NULL, full_name varchar(200) NOT NULL, user_id uuid, status varchar(20) NOT NULL, employee_type varchar(30) NOT NULL, exit_date date, updated_at timestamptz NOT NULL DEFAULT now(), PRIMARY KEY (tenant_id,id)); INSERT INTO $SCHEMA.plg_employee_profiles (tenant_id,id,employee_code,full_name,status,employee_type) VALUES ('a1a1a1a1-1111-4111-8111-a1a1a1a1a1a1','a0000000-0000-4000-8000-000000000999','STALE','Stale Row','ACTIVE','FULL_TIME'); CREATE VIEW $SCHEMA.api_employee_identity_v AS SELECT id AS employee_id, employee_code FROM $SCHEMA.plg_employee_profiles; RESET ROLE;"
$ADMIN_DB -c "GRANT CONNECT ON DATABASE $PROD TO $PRS;" >/dev/null
OID_BEFORE=$(sql_admin "$PROD" "select oid from pg_namespace where nspname='$SCHEMA';")
OWNER_BEFORE=$(sql_admin "$PROD" "select nspowner::regrole from pg_namespace where nspname='$SCHEMA';")
echo "prod_schema_oid_before=$OID_BEFORE owner_before=$OWNER_BEFORE rows_before=$(sql_admin "$PROD" "select count(*) from $SCHEMA.plg_employee_profiles;")"
set +e
run_cmd "pg_restore -U $PRS -d $PROD --no-owner --no-privileges --schema=$SCHEMA --clean --if-exists -j 1 /tmp/s21r3_employee.dump" 2>&1
PROD_VIEW_RC=$?
set +e
echo "prod_restore_with_dependent_view_rc=$PROD_VIEW_RC"
OID_AFTER=$(sql_admin "$PROD" "select oid from pg_namespace where nspname='$SCHEMA';")
echo "prod_schema_oid_after=$OID_AFTER"
if [ "$OID_BEFORE" = "$OID_AFTER" ]; then echo "prod_schema_not_dropped=YES"; else echo "prod_schema_not_dropped=NO"; fi
echo "prod_rows_after=$(sql_admin "$PROD" "select count(*) from $SCHEMA.plg_employee_profiles;")"
echo "prod_table_owner_after=$(sql_admin "$PROD" "select tableowner from pg_tables where schemaname='$SCHEMA' and tablename='plg_employee_profiles';")"

section "9. Production restore without dependent view (isolate command behavior)"
sql_admin "$PROD" "DROP SCHEMA $SCHEMA CASCADE; CREATE SCHEMA $SCHEMA AUTHORIZATION $OWNER; SET ROLE $OWNER; CREATE TABLE $SCHEMA.plg_employee_profiles (tenant_id uuid NOT NULL, id uuid NOT NULL, employee_code varchar(40) NOT NULL, full_name varchar(200) NOT NULL, user_id uuid, status varchar(20) NOT NULL, employee_type varchar(30) NOT NULL, exit_date date, updated_at timestamptz NOT NULL DEFAULT now(), PRIMARY KEY (tenant_id,id)); INSERT INTO $SCHEMA.plg_employee_profiles (tenant_id,id,employee_code,full_name,status,employee_type) VALUES ('a1a1a1a1-1111-4111-8111-a1a1a1a1a1a1','a0000000-0000-4000-8000-000000000998','STALE2','Stale Two','ACTIVE','FULL_TIME'); RESET ROLE;" >/dev/null
echo "prod_prestate_table_owner_no_view=$(sql_admin "$PROD" "select tableowner from pg_tables where schemaname='$SCHEMA' and tablename='plg_employee_profiles';")"
OID_BEFORE2=$(sql_admin "$PROD" "select oid from pg_namespace where nspname='$SCHEMA';")
set +e
run_cmd "pg_restore -U $PRS -d $PROD --no-owner --no-privileges --schema=$SCHEMA --clean --if-exists -j 1 /tmp/s21r3_employee.dump" 2>&1
PROD_RC=$?
set +e
echo "prod_restore_no_view_rc=$PROD_RC (0 expected if --schema excludes SCHEMA TOC)"
OID_AFTER2=$(sql_admin "$PROD" "select oid from pg_namespace where nspname='$SCHEMA';")
echo "prod_schema_oid_before2=$OID_BEFORE2 oid_after2=$OID_AFTER2"
if [ "$OID_BEFORE2" = "$OID_AFTER2" ]; then echo "prod_schema_not_dropped_no_view=YES"; else echo "prod_schema_not_dropped_no_view=NO"; fi
echo "prod_rows_after_no_view=$(sql_admin "$PROD" "select count(*) from $SCHEMA.plg_employee_profiles;")"
echo "prod_table_owner_after_no_view=$(sql_admin "$PROD" "select tableowner from pg_tables where schemaname='$SCHEMA' and tablename='plg_employee_profiles';")"
echo "prod_schema_owner_after_no_view=$(sql_admin "$PROD" "select nspowner::regrole from pg_namespace where nspname='$SCHEMA';")"
echo "prod_fingerprint_after_no_view=$(fingerprint "$PROD" "$SCHEMA")"
echo "prod_fingerprint_dump_source=$(sql_admin "$DB" "select core_meta.op_schema_fingerprint('$SCHEMA');")"
echo "-- restored objects owned by prs_*; design ends the run with DROP ROLE prs_*:"
set +e
$ADMIN_DB -c "DROP ROLE $PRS;" 2>&1
ROLE_DROP_RC=$?
set +e
echo "drop_prs_after_production_restore_rc=$ROLE_DROP_RC (0 expected by design; non-zero exposes ownership gap)"
echo "-- remove database-level privileges, then retry DROP ROLE (isolate object ownership):"
$ADMIN_DB -c "REVOKE ALL ON DATABASE $PROD FROM $PRS;" >/dev/null 2>&1
set +e
$ADMIN_DB -c "DROP ROLE $PRS;" 2>&1
ROLE_DROP2_RC=$?
set +e
echo "drop_prs_after_revoke_db_privs_rc=$ROLE_DROP2_RC (0 expected; non-zero = restored objects owned by prs_*)"

section "10. Production fingerprint after all restores (source DB must be unchanged)"
FP_FINAL=$(sql_admin "$DB" "select core_meta.op_schema_fingerprint('$SCHEMA');")
echo "source_fingerprint_final=$FP_FINAL"
if [ "$FP_BEFORE" = "$FP_FINAL" ]; then echo "source_fingerprint_unchanged=YES"; else echo "source_fingerprint_unchanged=NO"; fi

section "11. Summary"
echo "M06_DRILL_RC=$DRILL_RC"
echo "M06_DRILL_ROWS=$DRILL_ROWS"
echo "M06_PROD_RC=$PROD_RC"
echo "M06_PROD_VIEW_RC=$PROD_VIEW_RC"
echo "M06_OLD_CMD_RC=$OLD_CMD_RC"
echo "M06_DROP_PRS_RC=$ROLE_DROP_RC"
echo "M06_DROP_PRS_AFTER_REVOKE_RC=$ROLE_DROP2_RC"
echo "M06_FP_BEFORE=$FP_BEFORE"
echo "M06_FP_FINAL=$FP_FINAL"
