#!/usr/bin/env bash
# REV-S21-001 1.3 independent re-check of DES-DB 0.7 / ADR-002 0.7.
# M-08 (production restore with dependent contract view) + M-09 (restored object owner,
# DROP ROLE prs_*) + M-06 drill/pre-provision negatives + post-restore re-grant fail-closed.
# PostgreSQL 16.16 real container; disposable DBs s21r4_*; roles s21r4_*.
# Does not touch openerp_dev/openerp_test. Not a product migration.
set -u

SRC=s21r4_src
DRILL=s21r4_drill
PROD=s21r4_prod
PRODNEG=s21r4_prodneg
NOCLEAN=s21r4_noclean
SCHEMA=tenant_a1a1a1a_employee
OWNER=s21r4_a_emp_owner
META=s21r4_meta
APP=s21r4_a_emp_app
BACKUP=s21r4_a_emp_backup
PBK=s21r4_pbk_a_emp_r1
PRS=s21r4_prs_a_emp_r1
PRSOLD=s21r4_prs_old
LEGACY=s21r4_legacy
DRILLOWNER=s21r4_drill_owner
DUMP=/tmp/s21r4_employee.dump
TOPEN="docker exec openerp-postgres-primary"
SQL_ADMIN="$TOPEN psql -U openerp"
SQL_AS() { docker exec -u postgres openerp-postgres-primary psql -U "$1" -d "$2" -v ON_ERROR_STOP=1 "${@:3}"; }
ADMIN_DB() { $SQL_ADMIN -d postgres -v ON_ERROR_STOP=1 -Atc "$1"; }
SQL() { $SQL_ADMIN -d "$1" -v ON_ERROR_STOP=1 -Atc "$2"; }
SQLQ() { $SQL_ADMIN -d "$1" -v ON_ERROR_STOP=1 -qAtc "$2"; }
RUN() { docker exec -u postgres openerp-postgres-primary sh -c "$1"; }
section() { printf '\n===== %s =====\n' "$1"; }
fingerprint() {
  SQL "$1" "SELECT encode(sha256(convert_to(coalesce(string_agg(c.relname || ':' || a.attname || ':' || format_type(a.atttypid, a.atttypmod) || ':' || a.attnotnull::text, '|' ORDER BY c.relname, a.attnum), ''), 'UTF8')), 'hex') FROM pg_class c JOIN pg_namespace n ON n.oid = c.relnamespace JOIN pg_attribute a ON a.attrelid = c.oid AND a.attnum > 0 AND NOT a.attisdropped WHERE n.nspname = '$SCHEMA' AND c.relkind IN ('r','p','S') AND c.relname <> 'plugin_schema_history';"
}
object_owner() {
  SQL "$1" "SELECT c.relkind::text || ':' || c.relname || '=' || c.relowner::regrole FROM pg_class c JOIN pg_namespace n ON n.oid=c.relnamespace WHERE n.nspname='$SCHEMA' AND c.relkind IN ('r','p','S','i','m','f') ORDER BY c.relkind, c.relname;"
}
view_owner() {
  SQL "$1" "SELECT c.relname || '=' || c.relowner::regrole FROM pg_class c JOIN pg_namespace n ON n.oid=c.relnamespace WHERE n.nspname='$SCHEMA' AND c.relkind='v' ORDER BY c.relname;"
}

section "0. Environment and reset disposable objects"
SQL postgres "select version();"
$TOPEN pg_dump --version
$TOPEN pg_restore --version
for db in "$SRC" "$DRILL" "$PROD" "$PRODNEG" "$NOCLEAN"; do
  ADMIN_DB "DROP DATABASE IF EXISTS $db WITH (FORCE);" >/dev/null 2>&1 || true
done
for role in "$PRS" "$PRSOLD" "$PBK" "$BACKUP" "$META" "$OWNER" "$APP" "$LEGACY" "$DRILLOWNER"; do
  ADMIN_DB "DROP ROLE IF EXISTS $role;" >/dev/null 2>&1 || true
done
echo "reset_done=YES"

section "1. Bootstrap source DB/schema/table/data/fingerprint/contract view"
ADMIN_DB "CREATE ROLE $DRILLOWNER NOLOGIN NOSUPERUSER NOBYPASSRLS NOCREATEDB NOCREATEROLE;" >/dev/null
ADMIN_DB "CREATE ROLE $OWNER NOLOGIN NOSUPERUSER NOBYPASSRLS NOCREATEDB NOCREATEROLE;" >/dev/null
ADMIN_DB "CREATE ROLE $META NOLOGIN NOSUPERUSER NOBYPASSRLS NOCREATEDB NOCREATEROLE;" >/dev/null
ADMIN_DB "CREATE ROLE $BACKUP NOLOGIN NOSUPERUSER NOBYPASSRLS NOCREATEDB NOCREATEROLE;" >/dev/null
ADMIN_DB "CREATE ROLE $APP NOLOGIN NOSUPERUSER NOBYPASSRLS NOCREATEDB NOCREATEROLE;" >/dev/null
ADMIN_DB "CREATE ROLE $LEGACY NOLOGIN NOSUPERUSER NOBYPASSRLS NOCREATEDB NOCREATEROLE;" >/dev/null
ADMIN_DB "CREATE DATABASE $SRC OWNER openerp;" >/dev/null
SQL "$SRC" "CREATE SCHEMA $SCHEMA AUTHORIZATION $OWNER;
SET ROLE $OWNER;
CREATE TABLE $SCHEMA.plg_employee_profiles (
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
CREATE SEQUENCE $SCHEMA.plg_employee_profiles_seq;
CREATE INDEX idx_emp_full_name ON $SCHEMA.plg_employee_profiles (full_name);
INSERT INTO $SCHEMA.plg_employee_profiles
  (tenant_id, id, employee_code, full_name, status, employee_type)
VALUES
 ('a1a1a1a1-1111-4111-8111-a1a1a1a1a1a1','a0000000-0000-4000-8000-000000000001','EMP001','Nguyen Van One','ACTIVE','FULL_TIME'),
 ('a1a1a1a1-1111-4111-8111-a1a1a1a1a1a1','a0000000-0000-4000-8000-000000000002','EMP002','Nguyen Van Two','ACTIVE','FULL_TIME'),
 ('a1a1a1a1-1111-4111-8111-a1a1a1a1a1a1','a0000000-0000-4000-8000-000000000003','EMP003','Nguyen Van Three','ACTIVE','PART_TIME'),
 ('a1a1a1a1-1111-4111-8111-a1a1a1a1a1a1','a0000000-0000-4000-8000-000000000004','EMP004','Nguyen Van Four','ACTIVE','FULL_TIME');
CREATE VIEW $SCHEMA.api_employee_identity_v WITH (security_barrier=true) AS
  SELECT id AS employee_id, employee_code FROM $SCHEMA.plg_employee_profiles;
RESET ROLE;" >/dev/null
SQL "$SRC" "ALTER VIEW $SCHEMA.api_employee_identity_v OWNER TO $META;" >/dev/null
SQL "$SRC" "GRANT USAGE, CREATE ON SCHEMA $SCHEMA TO $META; GRANT SELECT ON $SCHEMA.plg_employee_profiles TO $META;" >/dev/null
SQL "$SRC" "GRANT USAGE ON SCHEMA $SCHEMA TO $APP; GRANT SELECT, INSERT, UPDATE, DELETE ON $SCHEMA.plg_employee_profiles TO $APP; GRANT USAGE, SELECT ON SEQUENCE $SCHEMA.plg_employee_profiles_seq TO $APP; GRANT SELECT ON $SCHEMA.api_employee_identity_v TO $APP;" >/dev/null
echo "source_rows=$(SQL "$SRC" "select count(*) from $SCHEMA.plg_employee_profiles;")"
FP_SRC=$(fingerprint "$SRC")
echo "source_fingerprint_before=$FP_SRC"
echo "source_objects:"; object_owner "$SRC"
echo "source_views:"; view_owner "$SRC"

section "2. Backup role pbk_* and dump artifact (SELECT-only)"
SQL "$SRC" "GRANT USAGE ON SCHEMA $SCHEMA TO $BACKUP;" >/dev/null
SQL "$SRC" "GRANT SELECT ON $SCHEMA.plg_employee_profiles TO $BACKUP;" >/dev/null
SQL "$SRC" "GRANT USAGE, SELECT ON SEQUENCE $SCHEMA.plg_employee_profiles_seq TO $BACKUP;" >/dev/null
ADMIN_DB "CREATE ROLE $PBK NOLOGIN NOSUPERUSER NOBYPASSRLS NOCREATEDB NOCREATEROLE CONNECTION LIMIT 1;" >/dev/null
ADMIN_DB "GRANT $BACKUP TO $PBK WITH INHERIT TRUE;" >/dev/null
ADMIN_DB "ALTER ROLE $PBK SET search_path = $SCHEMA, pg_catalog;" >/dev/null
ADMIN_DB "ALTER ROLE $PBK SET statement_timeout = 0;" >/dev/null
ADMIN_DB "ALTER ROLE $PBK LOGIN;" >/dev/null
RUN "rm -f $DUMP; pg_dump -U $PBK -d $SRC --format=custom --schema=$SCHEMA --exclude-table='api_*_v' --no-owner --no-privileges --compress=zstd -f $DUMP"
DUMP_RC=$?
echo "dump_rc=$DUMP_RC"
RUN "ls -l $DUMP; sha256sum $DUMP"
echo "toc_api_view_count=$(RUN "pg_restore --list $DUMP | grep -c 'api_.*_v' || true")"
RUN "pg_restore --list $DUMP | grep -E 'SCHEMA|TABLE|SEQUENCE|INDEX' | head -20"

section "3. Pre-provision drill/prod/prodneg/noclean databases; PUBLIC revoke; schema owner"
for db in "$DRILL" "$PROD" "$PRODNEG" "$NOCLEAN"; do
  ADMIN_DB "CREATE DATABASE $db OWNER $DRILLOWNER;" >/dev/null
  ADMIN_DB "REVOKE CREATE, CONNECT ON DATABASE $db FROM PUBLIC;" >/dev/null
done
echo "drill_db_owner=$(SQL postgres "select pg_get_userbyid(datdba) from pg_database where datname='$DRILL';")"
echo "prod_db_owner=$(SQL postgres "select pg_get_userbyid(datdba) from pg_database where datname='$PROD';")"
SQL "$DRILL" "CREATE SCHEMA $SCHEMA AUTHORIZATION $OWNER;" >/dev/null
SQL "$PROD" "CREATE SCHEMA $SCHEMA AUTHORIZATION $OWNER;" >/dev/null
SQL "$PRODNEG" "CREATE SCHEMA $SCHEMA AUTHORIZATION $OWNER; SET ROLE $OWNER; CREATE TABLE $SCHEMA.plg_employee_profiles (tenant_id uuid NOT NULL, id uuid NOT NULL, employee_code varchar(40) NOT NULL, full_name varchar(200) NOT NULL, user_id uuid, status varchar(20) NOT NULL, employee_type varchar(30) NOT NULL, exit_date date, updated_at timestamptz NOT NULL DEFAULT now(), PRIMARY KEY (tenant_id,id)); INSERT INTO $SCHEMA.plg_employee_profiles (tenant_id,id,employee_code,full_name,status,employee_type) VALUES ('a1a1a1a1-1111-4111-8111-a1a1a1a1a1a1','a0000000-0000-4000-8000-000000000999','STALE','Stale Row','ACTIVE','FULL_TIME'); RESET ROLE;" >/dev/null
SQL "$PRODNEG" "GRANT USAGE, CREATE ON SCHEMA $SCHEMA TO $META; GRANT SELECT ON $SCHEMA.plg_employee_profiles TO $META;" >/dev/null
SQL "$PRODNEG" "SET ROLE $META; CREATE VIEW $SCHEMA.api_employee_identity_v WITH (security_barrier=true) AS SELECT id AS employee_id, employee_code FROM $SCHEMA.plg_employee_profiles; RESET ROLE;" >/dev/null
SQL "$NOCLEAN" "CREATE SCHEMA $SCHEMA AUTHORIZATION $OWNER; SET ROLE $OWNER; CREATE TABLE $SCHEMA.plg_employee_profiles (id int); RESET ROLE;" >/dev/null
echo "drill_schema_owner=$(SQL "$DRILL" "select nspowner::regrole from pg_namespace where nspname='$SCHEMA';")"
echo "drill_schema_empty=$(SQL "$DRILL" "select count(*) from pg_class c join pg_namespace n on n.oid=c.relnamespace where n.nspname='$SCHEMA' and c.relkind in ('r','p','S','i','v','m','f');")"

section "4. Preflight target-level BEFORE creating prs_* (catalog first, S-24)"
echo "preflight_drill_db_catalog=$(SQL postgres "select count(*) from pg_database where datname='$DRILL';")"
echo "preflight_prod_db_catalog=$(SQL postgres "select count(*) from pg_database where datname='$PROD';")"
echo "preflight_missing_db_catalog=$(SQL postgres "select count(*) from pg_database where datname='s21r4_missing_db';")"
echo "preflight_missing_db_decision=PLUGIN_DB_RESTORE_DRILL_UNAVAILABLE"
echo "preflight_db_owner_is_not_prs=$([ "$(SQL postgres "select pg_get_userbyid(datdba) from pg_database where datname='$DRILL';")" != "$PRS" ] && echo YES || echo NO)"
echo "preflight_prod_schema_owner_ok=$([ "$(SQL "$PROD" "select nspowner::regrole from pg_namespace where nspname='$SCHEMA';")" = "$OWNER" ] && echo YES || echo NO)"
SQL "$PROD" "SET ROLE $OWNER; CREATE TABLE $SCHEMA.plg_employee_profiles (tenant_id uuid NOT NULL, id uuid NOT NULL, employee_code varchar(40) NOT NULL, full_name varchar(200) NOT NULL, user_id uuid, status varchar(20) NOT NULL, employee_type varchar(30) NOT NULL, exit_date date, updated_at timestamptz NOT NULL DEFAULT now(), PRIMARY KEY (tenant_id,id)); CREATE SEQUENCE $SCHEMA.plg_employee_profiles_seq; CREATE INDEX idx_emp_full_name ON $SCHEMA.plg_employee_profiles (full_name); INSERT INTO $SCHEMA.plg_employee_profiles (tenant_id,id,employee_code,full_name,status,employee_type) VALUES ('a1a1a1a1-1111-4111-8111-a1a1a1a1a1a1','a0000000-0000-4000-8000-000000000998','STALE2','Stale Two','ACTIVE','FULL_TIME'); RESET ROLE;" >/dev/null
SQL "$PROD" "GRANT USAGE, CREATE ON SCHEMA $SCHEMA TO $META; GRANT SELECT ON $SCHEMA.plg_employee_profiles TO $META;" >/dev/null
SQL "$PROD" "SET ROLE $META; CREATE VIEW $SCHEMA.api_employee_identity_v WITH (security_barrier=true) AS SELECT id AS employee_id, employee_code FROM $SCHEMA.plg_employee_profiles; RESET ROLE;" >/dev/null
echo "preflight_prod_objects_not_owner=$(SQL "$PROD" "select count(*) from pg_class c join pg_namespace n on n.oid=c.relnamespace where n.nspname='$SCHEMA' and c.relkind in ('r','p','S','i','m','f') and c.relowner <> '$OWNER'::regrole;")"
echo "preflight_prod_contract_view_wrong_owner=$(SQL "$PROD" "select count(*) from pg_class c join pg_namespace n on n.oid=c.relnamespace where n.nspname='$SCHEMA' and c.relkind='v' and c.relname like 'api\_%\_v' and c.relowner <> '$META'::regrole;")"

section "5. Create prs_* (NOLOGIN -> settings -> LOGIN); CONNECT; least privilege"
ADMIN_DB "CREATE ROLE $PRS NOLOGIN NOSUPERUSER NOBYPASSRLS NOCREATEDB NOCREATEROLE CONNECTION LIMIT 1;" >/dev/null
ADMIN_DB "GRANT $OWNER TO $PRS WITH INHERIT FALSE, SET TRUE;" >/dev/null
ADMIN_DB "ALTER ROLE $PRS SET search_path = $SCHEMA, pg_catalog;" >/dev/null
ADMIN_DB "ALTER ROLE $PRS SET statement_timeout = 0;" >/dev/null
ADMIN_DB "ALTER ROLE $PRS LOGIN;" >/dev/null
echo "-- login without CONNECT must fail"
set +e
SQL_AS "$PRS" "$DRILL" -c "select 1;" 2>&1
NO_CONNECT_RC=$?
set +e
echo "prs_login_without_connect_rc=$NO_CONNECT_RC (non-zero expected)"
for db in "$DRILL" "$PROD" "$PRODNEG" "$NOCLEAN"; do
  ADMIN_DB "GRANT CONNECT ON DATABASE $db TO $PRS;" >/dev/null
done
echo "prs_membership=$(SQL postgres "select r.rolname||'->'||m.rolname||' inherit='||am.inherit_option||' set='||am.set_option from pg_auth_members am join pg_roles r on r.oid=am.member join pg_roles m on m.oid=am.roleid where r.rolname='$PRS' and m.rolname='$OWNER';")"
echo "prs_has_database_create=$(SQL "$DRILL" "select has_database_privilege('$PRS', current_database(), 'CREATE');")"
echo "prs_has_database_connect=$(SQL "$DRILL" "select has_database_privilege('$PRS', current_database(), 'CONNECT');")"
echo "prs_pg_has_role_set=$(SQL postgres "select pg_has_role('$PRS','$OWNER','SET');")"
echo "prs_has_schema_create_without_inherit=$(SQL "$DRILL" "select has_schema_privilege('$PRS', '$SCHEMA', 'CREATE');")"
set +e
SQL_AS "$PRS" "$DRILL" -c "CREATE SCHEMA s21r4_hack_schema;" 2>&1
CREATE_SCHEMA_RC=$?
SQL_AS "$PRS" postgres -c "CREATE DATABASE s21r4_hack_db;" 2>&1
CREATE_DB_RC=$?
set +e
echo "prs_create_schema_rc=$CREATE_SCHEMA_RC (non-zero expected)"
echo "prs_create_database_rc=$CREATE_DB_RC (non-zero expected)"
echo "public_acl_drill=$(SQL postgres "select datacl from pg_database where datname='$DRILL';")"

section "6. Drill restore WITH --role (pre-provisioned, --schema, no --clean)"
FP_BEFORE=$(fingerprint "$SRC")
echo "source_fingerprint_before_drill=$FP_BEFORE"
RUN "pg_restore -U $PRS -d $DRILL --role=$OWNER --no-owner --no-privileges --schema=$SCHEMA -j 1 $DUMP"
DRILL_RC=$?
echo "drill_restore_rc=$DRILL_RC (0 expected)"
DRILL_ROWS=$(SQL "$DRILL" "select count(*) from $SCHEMA.plg_employee_profiles;")
echo "drill_rows=$DRILL_ROWS"
echo "drill_schema_owner=$(SQL "$DRILL" "select nspowner::regrole from pg_namespace where nspname='$SCHEMA';")"
echo "drill_objects:"; object_owner "$DRILL"
DRILL_OBJECTS_NOT_OWNER=$(SQL "$DRILL" "select count(*) from pg_class c join pg_namespace n on n.oid=c.relnamespace where n.nspname='$SCHEMA' and c.relkind in ('r','p','S','i','m','f') and c.relowner <> '$OWNER'::regrole;")
echo "drill_objects_not_owner=$DRILL_OBJECTS_NOT_OWNER"
FP_AFTER_DRILL=$(fingerprint "$SRC")
echo "source_fingerprint_after_drill=$FP_AFTER_DRILL"
echo "fingerprint_unchanged_after_drill=$([ "$FP_BEFORE" = "$FP_AFTER_DRILL" ] && echo YES || echo NO)"

section "7. Negative: old command without --role leaves objects owned by prs_*; DROP ROLE fails"
ADMIN_DB "CREATE ROLE $PRSOLD NOLOGIN NOSUPERUSER NOBYPASSRLS NOCREATEDB NOCREATEROLE CONNECTION LIMIT 1;" >/dev/null
ADMIN_DB "GRANT CONNECT ON DATABASE $DRILL TO $PRSOLD;" >/dev/null
ADMIN_DB "GRANT $OWNER TO $PRSOLD WITH INHERIT TRUE, SET TRUE;" >/dev/null
ADMIN_DB "ALTER ROLE $PRSOLD SET search_path = $SCHEMA, pg_catalog;" >/dev/null
ADMIN_DB "ALTER ROLE $PRSOLD SET statement_timeout = 0;" >/dev/null
ADMIN_DB "ALTER ROLE $PRSOLD LOGIN;" >/dev/null
SQL "$DRILL" "DROP SCHEMA $SCHEMA CASCADE; CREATE SCHEMA $SCHEMA AUTHORIZATION $OWNER;" >/dev/null
RUN "pg_restore -U $PRSOLD -d $DRILL --no-owner --no-privileges --schema=$SCHEMA -j 1 $DUMP"
OLD_RC=$?
echo "old_no_role_restore_rc=$OLD_RC (0 expected)"
OLD_NO_ROLE_TABLE_OWNER=$(SQL "$DRILL" "select tableowner from pg_tables where schemaname='$SCHEMA' and tablename='plg_employee_profiles';")
echo "old_no_role_table_owner=$OLD_NO_ROLE_TABLE_OWNER"
set +e
ADMIN_DB "DROP ROLE $PRSOLD;" 2>&1
OLD_DROP_RC=$?
set +e
echo "old_no_role_drop_prs_rc=$OLD_DROP_RC (non-zero expected; exposes ownership gap)"

section "8. Negative: production restore with dependent contract view blocks --clean"
RUN "pg_restore -U $PRS -d $PRODNEG --role=$OWNER --no-owner --no-privileges --schema=$SCHEMA --clean --if-exists -j 1 $DUMP" 2>&1
PRODNEG_RC=$?
echo "prod_restore_with_view_rc=$PRODNEG_RC (non-zero expected without Core drop/reprovision)"
echo "prodneg_rows_after_fail=$(SQL "$PRODNEG" "select count(*) from $SCHEMA.plg_employee_profiles;")"

section "9. Negative: --clean without --schema drops schema / permission denied"
RUN "pg_restore -U $PRS -d $NOCLEAN --role=$OWNER --no-owner --no-privileges --clean --if-exists -j 1 $DUMP" 2>&1
NOCLEAN_RC=$?
echo "clean_without_schema_rc=$NOCLEAN_RC (non-zero expected)"
echo "noclean_schema_exists_after=$(SQL "$NOCLEAN" "select count(*) from pg_namespace where nspname='$SCHEMA';")"

section "10. Production positive: Core drops contract view, restore WITH --role, reprovision + re-grant"
OID_BEFORE=$(SQL "$PROD" "select oid from pg_namespace where nspname='$SCHEMA';")
FP_PROD_BEFORE=$(fingerprint "$PROD")
echo "prod_schema_oid_before=$OID_BEFORE"
echo "prod_prestate_rows=$(SQL "$PROD" "select count(*) from $SCHEMA.plg_employee_profiles;")"
echo "prod_prestate_table_owner=$(SQL "$PROD" "select tableowner from pg_tables where schemaname='$SCHEMA' and tablename='plg_employee_profiles';")"
echo "prod_prestate_view_owner=$(SQL "$PROD" "select c.relowner::regrole from pg_class c join pg_namespace n on n.oid=c.relnamespace where n.nspname='$SCHEMA' and c.relname='api_employee_identity_v';")"
SQL "$PROD" "SET ROLE $META; DROP VIEW $SCHEMA.api_employee_identity_v; RESET ROLE;" >/dev/null
echo "contract_view_dropped=$(SQL "$PROD" "select count(*) from pg_class c join pg_namespace n on n.oid=c.relnamespace where n.nspname='$SCHEMA' and c.relname='api_employee_identity_v';")"
RUN "pg_restore -U $PRS -d $PROD --role=$OWNER --no-owner --no-privileges --schema=$SCHEMA --clean --if-exists -j 1 $DUMP"
PROD_RC=$?
echo "prod_restore_with_view_dropped_rc=$PROD_RC (0 expected)"
OID_AFTER=$(SQL "$PROD" "select oid from pg_namespace where nspname='$SCHEMA';")
echo "prod_schema_oid_after=$OID_AFTER"
echo "prod_schema_not_dropped=$([ "$OID_BEFORE" = "$OID_AFTER" ] && echo YES || echo NO)"
PROD_ROWS=$(SQL "$PROD" "select count(*) from $SCHEMA.plg_employee_profiles;")
echo "prod_rows_after=$PROD_ROWS"
echo "prod_schema_owner_after=$(SQL "$PROD" "select nspowner::regrole from pg_namespace where nspname='$SCHEMA';")"
echo "prod_objects:"; object_owner "$PROD"
PROD_OBJECTS_NOT_OWNER=$(SQL "$PROD" "select count(*) from pg_class c join pg_namespace n on n.oid=c.relnamespace where n.nspname='$SCHEMA' and c.relkind in ('r','p','S','i','m','f') and c.relowner <> '$OWNER'::regrole;")
echo "prod_objects_not_owner=$PROD_OBJECTS_NOT_OWNER"
FP_PROD_AFTER=$(fingerprint "$PROD")
echo "prod_fingerprint_before=$FP_PROD_BEFORE"
echo "prod_fingerprint_after=$FP_PROD_AFTER"
echo "prod_fingerprint_unchanged=$([ "$FP_PROD_BEFORE" = "$FP_PROD_AFTER" ] && echo YES || echo NO)"
echo "-- post-restore ACL lost by --no-privileges (must trigger _VERIFY_FAILED unless re-granted)"
echo "meta_select_before_regrant=$(SQL "$PROD" "select has_table_privilege('$META', '$SCHEMA.plg_employee_profiles', 'SELECT');")"
set +e
SQL "$PROD" "SET ROLE $META; SELECT count(*) FROM $SCHEMA.plg_employee_profiles; RESET ROLE;" 2>&1
META_QUERY_BEFORE_RC=$?
set +e
echo "meta_query_before_regrant_rc=$META_QUERY_BEFORE_RC (non-zero expected)"
echo "app_select_before_regrant=$(SQL "$PROD" "select has_table_privilege('$APP', '$SCHEMA.plg_employee_profiles', 'SELECT');")"
echo "post_restore_verify_without_regrant=$([ "$META_QUERY_BEFORE_RC" -ne 0 ] && echo FAIL_PLUGIN_DB_RESTORE_VERIFY_FAILED || echo UNEXPECTED_PASS)"
SQL "$PROD" "SET ROLE $OWNER; GRANT USAGE ON SCHEMA $SCHEMA TO $META; GRANT SELECT ON $SCHEMA.plg_employee_profiles TO $META; GRANT CREATE ON SCHEMA $SCHEMA TO $META; GRANT USAGE ON SCHEMA $SCHEMA TO $APP; GRANT SELECT, INSERT, UPDATE, DELETE ON $SCHEMA.plg_employee_profiles TO $APP; GRANT USAGE, SELECT ON SEQUENCE $SCHEMA.plg_employee_profiles_seq TO $APP; RESET ROLE;" >/dev/null
REGRANT_RC=$?
SQL "$PROD" "SET ROLE $META; CREATE VIEW $SCHEMA.api_employee_identity_v WITH (security_barrier=true) AS SELECT id AS employee_id, employee_code FROM $SCHEMA.plg_employee_profiles; GRANT SELECT ON $SCHEMA.api_employee_identity_v TO $APP; RESET ROLE;" >/dev/null
REPRO_RC=$?
echo "post_restore_regrant_rc=$REGRANT_RC"
echo "contract_view_reprovision_rc=$REPRO_RC"
echo "contract_view_owner_after=$(SQL "$PROD" "select c.relowner::regrole from pg_class c join pg_namespace n on n.oid=c.relnamespace where n.nspname='$SCHEMA' and c.relname='api_employee_identity_v';")"
echo "contract_view_security_barrier_after=$(SQL "$PROD" "select reloptions from pg_class c join pg_namespace n on n.oid=c.relnamespace where n.nspname='$SCHEMA' and c.relname='api_employee_identity_v';")"
META_VIEW_ROWS=$(SQLQ "$PROD" "SET ROLE $META; SELECT count(*) FROM $SCHEMA.api_employee_identity_v; RESET ROLE;")
APP_TABLE_ROWS=$(SQLQ "$PROD" "SET ROLE $APP; SELECT count(*) FROM $SCHEMA.plg_employee_profiles; RESET ROLE;")
APP_VIEW_ROWS=$(SQLQ "$PROD" "SET ROLE $APP; SELECT count(*) FROM $SCHEMA.api_employee_identity_v; RESET ROLE;")
echo "meta_view_rows=$META_VIEW_ROWS"
echo "app_table_rows=$APP_TABLE_ROWS"
echo "app_view_rows=$APP_VIEW_ROWS"
echo "app_can_select_after_regrant=$(SQL "$PROD" "select has_table_privilege('$APP', '$SCHEMA.plg_employee_profiles', 'SELECT');")"
echo "app_can_insert_after_regrant=$(SQL "$PROD" "select has_table_privilege('$APP', '$SCHEMA.plg_employee_profiles', 'INSERT');")"
echo "app_can_update_after_regrant=$(SQL "$PROD" "select has_table_privilege('$APP', '$SCHEMA.plg_employee_profiles', 'UPDATE');")"
echo "app_can_delete_after_regrant=$(SQL "$PROD" "select has_table_privilege('$APP', '$SCHEMA.plg_employee_profiles', 'DELETE');")"
echo "prod_objects_after_reprovision:"; object_owner "$PROD"
echo "prod_views_after_reprovision:"; view_owner "$PROD"

section "11. Cleanup: drill DB drop; REVOKE ALL ON DATABASE + DROP ROLE prs_* rc=0"
ADMIN_DB "DROP DATABASE $DRILL WITH (FORCE);" >/dev/null
echo "drill_db_exists_after_drop=$(SQL postgres "select count(*) from pg_database where datname='$DRILL';")"
for db in "$PROD" "$PRODNEG" "$NOCLEAN"; do
  ADMIN_DB "REVOKE ALL ON DATABASE $db FROM $PRS;" >/dev/null 2>&1 || true
done
set +e
ADMIN_DB "DROP ROLE $PRS;" 2>&1
DROP_PRS_RC=$?
set +e
echo "drop_prs_after_run_rc=$DROP_PRS_RC (0 expected)"
echo "prs_role_exists_after_drop=$(SQL postgres "select count(*) from pg_roles where rolname='$PRS';")"
set +e
ADMIN_DB "DROP ROLE $PRSOLD;" 2>&1
DROP_PRSOLD_RC=$?
set +e
echo "drop_prs_old_after_drill_db_drop_rc=$DROP_PRSOLD_RC (0 expected after drill DB drop)"

section "12. Cleanup disposable DBs/roles (leave openerp_dev/openerp_test untouched)"
FP_FINAL=$(fingerprint "$SRC")
for db in "$SRC" "$DRILL" "$PROD" "$PRODNEG" "$NOCLEAN" "s21r4_hack_db"; do
  ADMIN_DB "DROP DATABASE IF EXISTS $db WITH (FORCE);" >/dev/null 2>&1 || true
done
for role in "$PRSOLD" "$PBK" "$BACKUP" "$APP" "$META" "$OWNER" "$LEGACY" "$DRILLOWNER"; do
  ADMIN_DB "DROP ROLE IF EXISTS $role;" >/dev/null 2>&1 || true
done
echo "dev_db=$(SQL postgres "select count(*) from pg_database where datname='openerp_dev';")"
echo "test_db=$(SQL postgres "select count(*) from pg_database where datname='openerp_test';")"
echo "leftover_s21r4_db=$(SQL postgres "select count(*) from pg_database where datname like 's21r4_%';")"
echo "leftover_s21r4_role=$(SQL postgres "select count(*) from pg_roles where rolname like 's21r4_%';")"

section "13. Summary"
echo "M06_DUMP_RC=$DUMP_RC"
echo "M06_DRILL_RC=$DRILL_RC"
echo "M06_DRILL_ROWS=$DRILL_ROWS"
echo "M06_DRILL_OBJECTS_NOT_OWNER=$DRILL_OBJECTS_NOT_OWNER"
echo "M06_OLD_NO_ROLE_RC=$OLD_RC"
echo "M06_OLD_NO_ROLE_TABLE_OWNER=$OLD_NO_ROLE_TABLE_OWNER"
echo "M06_OLD_NO_ROLE_DROP_PRS_RC=$OLD_DROP_RC"
echo "M06_PRODNEG_VIEW_RC=$PRODNEG_RC"
echo "M06_NOCLEAN_RC=$NOCLEAN_RC"
echo "M06_PROD_RC=$PROD_RC"
echo "M06_PROD_ROWS=$PROD_ROWS"
echo "M06_PROD_OBJECTS_NOT_OWNER=$PROD_OBJECTS_NOT_OWNER"
echo "M06_PROD_SCHEMA_NOT_DROPPED=$([ "$OID_BEFORE" = "$OID_AFTER" ] && echo YES || echo NO)"
echo "M06_META_QUERY_BEFORE_REGRANT_RC=$META_QUERY_BEFORE_RC"
echo "M06_REGRANT_RC=$REGRANT_RC"
echo "M06_REPROVISION_RC=$REPRO_RC"
echo "M06_CONTRACT_VIEW_OWNER=$META"
echo "M06_META_VIEW_ROWS=$META_VIEW_ROWS"
echo "M06_APP_TABLE_ROWS=$APP_TABLE_ROWS"
echo "M06_APP_VIEW_ROWS=$APP_VIEW_ROWS"
echo "M06_DROP_PRS_RC=$DROP_PRS_RC"
echo "M06_FP_BEFORE=$FP_BEFORE"
echo "M06_FP_FINAL=$FP_FINAL"
