#!/usr/bin/env bash
# REV-S21-001 1.3 independent re-check - S-23 (verifier sequence + audit RLS policy)
# and S-24 (catalog-first preflight, SQLSTATE 3D000) per DES-DB 0.7 / ADR-002 0.7.
# PostgreSQL 16.16 real; disposable DB s21r4_audit; roles s21r4_a*.
# Does not touch openerp_dev/openerp_test.
set -u

CONTAINER=openerp-postgres-primary
DB=s21r4_audit
TENANT=a1a1a1a1-1111-4111-8111-a1a1a1a1a1a1
section() { printf '\n===== %s =====\n' "$1"; }
ADMIN() { docker exec -i "$CONTAINER" psql -U openerp -d postgres -v ON_ERROR_STOP=1 -At <<< "$1"; }
DBSQL() { docker exec -i "$CONTAINER" psql -U openerp -d "$DB" -v ON_ERROR_STOP=1 -At <<< "$1"; }
AS_APP() { docker exec -i -u postgres "$CONTAINER" psql -U s21r4_aapp -d "$DB" -v ON_ERROR_STOP=1 -At; }
AS_SU() { docker exec -i -u postgres "$CONTAINER" psql -U openerp -d "$DB" -v ON_ERROR_STOP=1 -At; }
rc_of() { local rc; set +e; "$@" >/tmp/s21r4_s23_out 2>&1; rc=$?; set -u; cat /tmp/s21r4_s23_out; echo "RC=$rc"; }

section "00. Version and cleanup"
docker exec "$CONTAINER" psql -U openerp -d postgres -Atc "select version();"
ADMIN "DROP DATABASE IF EXISTS $DB WITH (FORCE);" >/dev/null
for r in s21r4_aapp s21r4_ameta s21r4_amigrator s21r4_averifier s21r4_aprs; do
  ADMIN "DROP ROLE IF EXISTS $r;" >/dev/null 2>&1 || true
done
echo "cleanup_previous=YES"

section "01. Create disposable DB/roles and audit table (0.6 baseline: no verifier sequence/policy)"
ADMIN "CREATE DATABASE $DB OWNER openerp;"
ADMIN "CREATE ROLE s21r4_ameta NOLOGIN NOSUPERUSER NOBYPASSRLS NOCREATEDB NOCREATEROLE;
CREATE ROLE s21r4_aapp LOGIN NOSUPERUSER NOBYPASSRLS NOCREATEDB NOCREATEROLE;
CREATE ROLE s21r4_amigrator NOLOGIN NOSUPERUSER NOBYPASSRLS NOCREATEDB NOCREATEROLE;
CREATE ROLE s21r4_averifier NOLOGIN NOSUPERUSER NOBYPASSRLS NOCREATEDB NOCREATEROLE;
CREATE ROLE s21r4_aprs NOLOGIN NOSUPERUSER NOBYPASSRLS NOCREATEDB NOCREATEROLE;
GRANT s21r4_averifier TO s21r4_aapp WITH INHERIT FALSE, SET TRUE;" >/dev/null
DBSQL "CREATE SCHEMA core_meta AUTHORIZATION s21r4_ameta;
SET ROLE s21r4_ameta;
CREATE TABLE core_meta.plugin_db_audit (
    id bigserial PRIMARY KEY,
    tenant_id uuid NOT NULL,
    plugin_key varchar(100) NOT NULL,
    credential_id uuid,
    generation integer,
    action varchar(40) NOT NULL CHECK (action IN (
        'ISSUE','ROTATE','REVOKE','DENY','EXPIRE','LEAK_DETECTED',
        'POLICY_VIOLATION','MODE_CHANGE','VIEW_GRANT','VIEW_REVOKE',
        'BACKUP_STARTED','BACKUP_COMPLETED','BACKUP_VERIFIED','BACKUP_FAILED',
        'BACKUP_EXPIRED','BACKUP_PROOF_CHECK','BACKUP_PROOF_DENIED',
        'BACKUP_PROOF_ATTESTED','BACKUP_PROOF_TOKEN_REJECTED',
        'BACKUP_ROLE_ISSUED','BACKUP_ROLE_REVOKED',
        'RESTORE_STARTED','RESTORE_SUCCEEDED','RESTORE_FAILED',
        'RESTORE_DRILL_SUCCEEDED','RESTORE_DRILL_FAILED',
        'RESTORE_ROLE_ISSUED','RESTORE_ROLE_REVOKED',
        'HEALTH_REPORT','HEALTH_STALE',
        'CONTROL_ROLE_USED','MIGRATION_ROLE_USED','META_ROLE_USED','VERIFIER_ROLE_USED',
        'LOG_SETTINGS_APPLIED','LOG_SETTINGS_PENDING','PROVISIONER_NOT_READY',
        'PLATFORM_ACCESS'
    )),
    actor varchar(128) NOT NULL,
    trace_id varchar(64),
    detail jsonb NOT NULL DEFAULT '{}'::jsonb,
    created_at timestamptz NOT NULL DEFAULT now()
);
RESET ROLE;
ALTER TABLE core_meta.plugin_db_audit ENABLE ROW LEVEL SECURITY;
ALTER TABLE core_meta.plugin_db_audit FORCE ROW LEVEL SECURITY;
CREATE POLICY pol_audit_meta ON core_meta.plugin_db_audit
    FOR ALL TO s21r4_ameta USING (true) WITH CHECK (true);
CREATE POLICY pol_audit_app_insert ON core_meta.plugin_db_audit
    FOR INSERT TO s21r4_aapp
    WITH CHECK (tenant_id = '$TENANT'::uuid);
CREATE POLICY pol_audit_app_select ON core_meta.plugin_db_audit
    FOR SELECT TO s21r4_aapp
    USING (tenant_id = '$TENANT'::uuid);
CREATE POLICY pol_audit_migrator_insert ON core_meta.plugin_db_audit
    FOR INSERT TO s21r4_amigrator WITH CHECK (true);
CREATE POLICY pol_audit_migrator_select ON core_meta.plugin_db_audit
    FOR SELECT TO s21r4_amigrator USING (true);
GRANT USAGE ON SCHEMA core_meta TO s21r4_aapp, s21r4_amigrator, s21r4_averifier;
GRANT INSERT, SELECT ON core_meta.plugin_db_audit TO s21r4_aapp, s21r4_amigrator, s21r4_averifier;
-- 0.6 baseline: sequence grant exists for app/migrator only; S-23 open for verifier.
GRANT USAGE, SELECT ON SEQUENCE core_meta.plugin_db_audit_id_seq TO s21r4_aapp, s21r4_amigrator;" >/dev/null
echo "setup_done=YES"
echo "baseline_verifier_seq=$(DBSQL "select has_sequence_privilege('s21r4_averifier','core_meta.plugin_db_audit_id_seq','USAGE');")"
echo "baseline_verifier_policy_count=$(DBSQL "select count(*) from pg_policies where schemaname='core_meta' and tablename='plugin_db_audit' and 's21r4_averifier' = any(roles);")"

section "02. S-23 reproduction A: verifier INSERT without sequence grant"
OUT=$(AS_APP <<'SQL'
BEGIN;
SET LOCAL ROLE s21r4_averifier;
INSERT INTO core_meta.plugin_db_audit (tenant_id, plugin_key, action, actor, detail)
VALUES ('a1a1a1a1-1111-4111-8111-a1a1a1a1a1a1','attendance','VERIFIER_ROLE_USED','s21r4_averifier','{"test":"S23-before"}'::jsonb)
RETURNING id;
ROLLBACK;
SQL
); S23_BEFORE_RC=$?
echo "$OUT"
echo "S23_BEFORE_GRANT_RC=$S23_BEFORE_RC (non-zero expected)"

section "03. S-23 reproduction B: sequence granted, verifier RLS policy still missing"
DBSQL "GRANT USAGE, SELECT ON SEQUENCE core_meta.plugin_db_audit_id_seq TO s21r4_averifier;" >/dev/null
OUT=$(AS_APP <<'SQL'
BEGIN;
SET LOCAL ROLE s21r4_averifier;
INSERT INTO core_meta.plugin_db_audit (tenant_id, plugin_key, action, actor, detail)
VALUES ('a1a1a1a1-1111-4111-8111-a1a1a1a1a1a1','attendance','VERIFIER_ROLE_USED','s21r4_averifier','{"test":"S23-grant-no-policy"}'::jsonb)
RETURNING id;
ROLLBACK;
SQL
); S23_NO_POLICY_RC=$?
echo "$OUT"
echo "S23_NO_POLICY_RC=$S23_NO_POLICY_RC (non-zero expected; RLS violation)"

section "04. S-23 fix: verifier audit INSERT/SELECT policy"
DBSQL "CREATE POLICY pol_audit_verifier_insert ON core_meta.plugin_db_audit
    FOR INSERT TO s21r4_averifier WITH CHECK (true);
CREATE POLICY pol_audit_verifier_select ON core_meta.plugin_db_audit
    FOR SELECT TO s21r4_averifier USING (true);" >/dev/null
echo "verifier_policy_count=$(DBSQL "select count(*) from pg_policies where schemaname='core_meta' and tablename='plugin_db_audit' and 's21r4_averifier' = any(roles);")"

section "05. S-23 actual: verifier INSERT ... RETURNING id succeeds (action VERIFIER_ROLE_USED)"
OUT=$(AS_APP <<'SQL'
BEGIN;
SET LOCAL ROLE s21r4_averifier;
INSERT INTO core_meta.plugin_db_audit (tenant_id, plugin_key, action, actor, detail)
VALUES ('a1a1a1a1-1111-4111-8111-a1a1a1a1a1a1','attendance','VERIFIER_ROLE_USED','s21r4_averifier','{"test":"S23-after"}'::jsonb)
RETURNING id;
COMMIT;
SQL
); S23_AFTER_RC=$?
echo "$OUT"
echo "S23_AFTER_GRANT_RC=$S23_AFTER_RC (0 expected)"
echo "verifier_row_action=$(DBSQL "select action from core_meta.plugin_db_audit where actor='s21r4_averifier' order by id desc limit 1;")"

section "06. S-23 negative: verifier UPDATE/DELETE denied, SELECT allowed"
set +e
AS_APP <<'SQL' >/tmp/s21r4_s23_out 2>&1
BEGIN;
SET LOCAL ROLE s21r4_averifier;
UPDATE core_meta.plugin_db_audit SET actor='rogue' WHERE id IS NOT NULL;
ROLLBACK;
SQL
S23_UPDATE_RC=$?
cat /tmp/s21r4_s23_out
echo "S23_UPDATE_RC=$S23_UPDATE_RC (non-zero expected)"
set +e
AS_APP <<'SQL' >/tmp/s21r4_s23_out 2>&1
BEGIN;
SET LOCAL ROLE s21r4_averifier;
DELETE FROM core_meta.plugin_db_audit WHERE id IS NOT NULL;
ROLLBACK;
SQL
S23_DELETE_RC=$?
cat /tmp/s21r4_s23_out
echo "S23_DELETE_RC=$S23_DELETE_RC (non-zero expected)"
set +e
OUT=$(AS_APP <<'SQL'
BEGIN;
SET LOCAL ROLE s21r4_averifier;
SELECT count(*) FROM core_meta.plugin_db_audit;
ROLLBACK;
SQL
); S23_SELECT_RC=$?
echo "$OUT"
echo "S23_SELECT_RC=$S23_SELECT_RC (0 expected)"

section "07. S-23 regression: app and migrator inserts unaffected"
OUT=$(AS_APP <<'SQL'
INSERT INTO core_meta.plugin_db_audit (tenant_id, plugin_key, action, actor, detail)
VALUES ('a1a1a1a1-1111-4111-8111-a1a1a1a1a1a1','attendance','ISSUE','s21r4_aapp','{"test":"app"}'::jsonb)
RETURNING id;
SQL
); S23_APP_RC=$?
echo "$OUT"; echo "S23_APP_INSERT_RC=$S23_APP_RC (0 expected)"
OUT=$(AS_SU <<'SQL'
BEGIN;
SET LOCAL ROLE s21r4_amigrator;
INSERT INTO core_meta.plugin_db_audit (tenant_id, plugin_key, action, actor, detail)
VALUES ('a1a1a1a1-1111-4111-8111-a1a1a1a1a1a1','attendance','MIGRATION_ROLE_USED','s21r4_amigrator','{"test":"migrator"}'::jsonb)
RETURNING id;
COMMIT;
SQL
); S23_MIGRATOR_RC=$?
echo "$OUT"; echo "S23_MIGRATOR_INSERT_RC=$S23_MIGRATOR_RC (0 expected)"

section "08. S-23 post-state grants/rows"
DBSQL "SELECT 'verifier_seq=' || has_sequence_privilege('s21r4_averifier','core_meta.plugin_db_audit_id_seq','USAGE')::text || ',' || has_sequence_privilege('s21r4_averifier','core_meta.plugin_db_audit_id_seq','SELECT')::text;
SELECT 'verifier_table=' || has_table_privilege('s21r4_averifier','core_meta.plugin_db_audit','INSERT')::text || ',' || has_table_privilege('s21r4_averifier','core_meta.plugin_db_audit','UPDATE')::text || ',' || has_table_privilege('s21r4_averifier','core_meta.plugin_db_audit','DELETE')::text;
SELECT 'audit_rows=' || count(*) || ', last_value=' || (SELECT last_value FROM core_meta.plugin_db_audit_id_seq) FROM core_meta.plugin_db_audit;
SELECT 'actions=' || string_agg(action, ',' ORDER BY id) FROM core_meta.plugin_db_audit;"

section "09. S-24: catalog first before has_database_privilege; missing DB raises 3D000"
echo "s24_missing_db_catalog=$(DBSQL "select count(*) from pg_database where datname='s21r4_missing_db';") (0 => PLUGIN_DB_RESTORE_DRILL_UNAVAILABLE)"
AS_SU <<'SQL'
DO $$
BEGIN
    BEGIN
        PERFORM has_database_privilege('s21r4_aprs', 's21r4_missing_db', 'CREATE');
        RAISE NOTICE 'S24_UNEXPECTED_NO_ERROR';
    EXCEPTION WHEN OTHERS THEN
        RAISE NOTICE 'S24_MISSING_DB_SQLSTATE=% MESSAGE=%', SQLSTATE, SQLERRM;
    END;
    IF (SELECT count(*) FROM pg_database WHERE datname = 's21r4_missing_db') = 0 THEN
        RAISE NOTICE 'S24_CATALOG_FIRST=0 -> PLUGIN_DB_RESTORE_DRILL_UNAVAILABLE (no has_database_privilege call)';
    END IF;
END $$;
SQL
echo "s24_existing_db_catalog=$(DBSQL "select count(*) from pg_database where datname='$DB';")"
echo "s24_existing_db_owner=$(DBSQL "select pg_get_userbyid(datdba) from pg_database where datname='$DB';")"
echo "s24_prs_has_create=$(DBSQL "select has_database_privilege('s21r4_aprs','$DB','CREATE');")"
echo "s24_role_not_created_on_missing_db_check=$(DBSQL "select count(*) from pg_roles where rolname='s21r4_aprs' and rolcanlogin;") (NOLOGIN expected)"

section "10. Cleanup"
ADMIN "DROP DATABASE IF EXISTS $DB WITH (FORCE);" >/dev/null
for r in s21r4_aapp s21r4_ameta s21r4_amigrator s21r4_averifier s21r4_aprs; do
  ADMIN "DROP ROLE IF EXISTS $r;" >/dev/null 2>&1 || true
done
echo "dev_db=$(docker exec "$CONTAINER" psql -U openerp -d postgres -v ON_ERROR_STOP=1 -Atc "select count(*) from pg_database where datname='openerp_dev';")"
echo "test_db=$(docker exec "$CONTAINER" psql -U openerp -d postgres -v ON_ERROR_STOP=1 -Atc "select count(*) from pg_database where datname='openerp_test';")"
echo "leftover_audit_db=$(docker exec "$CONTAINER" psql -U openerp -d postgres -v ON_ERROR_STOP=1 -Atc "select count(*) from pg_database where datname='$DB';")"
echo "leftover_audit_roles=$(docker exec "$CONTAINER" psql -U openerp -d postgres -v ON_ERROR_STOP=1 -Atc "select count(*) from pg_roles where rolname like 's21r4_a%';")"

section "11. Summary"
echo "S23_BEFORE_GRANT_RC=$S23_BEFORE_RC"
echo "S23_NO_POLICY_RC=$S23_NO_POLICY_RC"
echo "S23_AFTER_GRANT_RC=$S23_AFTER_RC"
echo "S23_UPDATE_RC=$S23_UPDATE_RC"
echo "S23_DELETE_RC=$S23_DELETE_RC"
echo "S23_SELECT_RC=$S23_SELECT_RC"
echo "S23_APP_INSERT_RC=$S23_APP_RC"
echo "S23_MIGRATOR_INSERT_RC=$S23_MIGRATOR_RC"
echo "S24_MISSING_DB_CATALOG=0"
echo "S24_MAPPING=PLUGIN_DB_RESTORE_DRILL_UNAVAILABLE"
