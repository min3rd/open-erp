#!/usr/bin/env bash
# S-23 / S-24 runtime proof for DES-DB 0.7.
# Disposable database s21_arch07_seq; disposable roles s21a07_*; PostgreSQL 16.16.
# Does not touch openerp_dev/openerp_test.
set -u

CONTAINER=openerp-postgres-primary
DB=s21_arch07_seq

log() { printf '\n=== %s ===\n' "$*"; }

admin_psql() {
  docker exec -i "$CONTAINER" psql -U openerp -d postgres -v ON_ERROR_STOP=1 -At
}
db_psql() {
  docker exec -i "$CONTAINER" psql -U openerp -d "$DB" -v ON_ERROR_STOP=1 -At
}
app_psql() {
  docker exec -i "$CONTAINER" psql -U s21a07_app -d "$DB" -At
}
run_expect_rc() {
  local label="$1"; shift
  local rc
  set +e
  "$@" 2>&1
  rc=$?
  set -e
  printf '%s\n' "RC[$label]=$rc"
}

set -e

log "00 version"
docker exec "$CONTAINER" psql -U openerp -d postgres -Atc "select version();"

log "01 cleanup previous disposable objects"
admin_psql <<'SQL'
DROP DATABASE IF EXISTS s21_arch07_seq WITH (FORCE);
DROP ROLE IF EXISTS s21a07_app;
DROP ROLE IF EXISTS s21a07_verifier;
DROP ROLE IF EXISTS s21a07_migrator;
DROP ROLE IF EXISTS s21a07_meta;
DROP ROLE IF EXISTS s21a07_prs;
SQL

log "02 create disposable database and roles"
admin_psql <<'SQL'
CREATE DATABASE s21_arch07_seq OWNER openerp;
CREATE ROLE s21a07_meta      NOLOGIN NOSUPERUSER NOBYPASSRLS NOCREATEDB NOCREATEROLE;
CREATE ROLE s21a07_app       LOGIN   NOSUPERUSER NOBYPASSRLS NOCREATEDB NOCREATEROLE;
CREATE ROLE s21a07_migrator  NOLOGIN NOSUPERUSER NOBYPASSRLS NOCREATEDB NOCREATEROLE;
CREATE ROLE s21a07_verifier  NOLOGIN NOSUPERUSER NOBYPASSRLS NOCREATEDB NOCREATEROLE;
CREATE ROLE s21a07_prs       NOLOGIN NOSUPERUSER NOBYPASSRLS NOCREATEDB NOCREATEROLE;
GRANT s21a07_verifier TO s21a07_app WITH INHERIT FALSE, SET TRUE;
SQL

log "03 schema/table/RLS per DES-DB (baseline: sequence grant only app+migrator)"
db_psql <<'SQL'
CREATE SCHEMA core_meta AUTHORIZATION s21a07_meta;
SET ROLE s21a07_meta;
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
    FOR ALL TO s21a07_meta USING (true) WITH CHECK (true);
CREATE POLICY pol_audit_app_insert ON core_meta.plugin_db_audit
    FOR INSERT TO s21a07_app
    WITH CHECK (tenant_id = 'a1a1a1a1-1111-4111-8111-a1a1a1a1a1a1'::uuid);
CREATE POLICY pol_audit_app_select ON core_meta.plugin_db_audit
    FOR SELECT TO s21a07_app
    USING (tenant_id = 'a1a1a1a1-1111-4111-8111-a1a1a1a1a1a1'::uuid);
CREATE POLICY pol_audit_migrator_insert ON core_meta.plugin_db_audit
    FOR INSERT TO s21a07_migrator WITH CHECK (true);
CREATE POLICY pol_audit_migrator_select ON core_meta.plugin_db_audit
    FOR SELECT TO s21a07_migrator USING (true);
GRANT USAGE ON SCHEMA core_meta TO s21a07_app, s21a07_migrator, s21a07_verifier;
GRANT INSERT, SELECT ON core_meta.plugin_db_audit
    TO s21a07_app, s21a07_migrator, s21a07_verifier;
-- DES-DB 0.6 baseline: sequence grant exists for app/migrator only (S-23 open).
GRANT USAGE, SELECT ON SEQUENCE core_meta.plugin_db_audit_id_seq
    TO s21a07_app, s21a07_migrator;
SQL

log "04 S-23 reproduction: verifier INSERT without sequence grant"
run_expect_rc "S23_before_grant" bash -c "docker exec -i '$CONTAINER' psql -U s21a07_app -d '$DB' -v ON_ERROR_STOP=1 -At <<'SQL'
BEGIN;
SET LOCAL ROLE s21a07_verifier;
INSERT INTO core_meta.plugin_db_audit (tenant_id, plugin_key, action, actor, detail)
VALUES ('a1a1a1a1-1111-4111-8111-a1a1a1a1a1a1', 'attendance', 'VERIFIER_ROLE_USED', 's21a07_verifier', '{\"test\":\"S-23-before\"}'::jsonb)
RETURNING id;
ROLLBACK;
SQL"

log "05 S-23 fix phase A: sequence grant only, verifier RLS policy still absent"
db_psql <<'SQL'
GRANT USAGE, SELECT ON SEQUENCE core_meta.plugin_db_audit_id_seq TO s21a07_verifier;
SQL
run_expect_rc "S23_grant_no_rls_policy" bash -c "docker exec -i '$CONTAINER' psql -U s21a07_app -d '$DB' -v ON_ERROR_STOP=1 -At <<'SQL'
BEGIN;
SET LOCAL ROLE s21a07_verifier;
INSERT INTO core_meta.plugin_db_audit (tenant_id, plugin_key, action, actor, detail)
VALUES ('a1a1a1a1-1111-4111-8111-a1a1a1a1a1a1', 'attendance', 'VERIFIER_ROLE_USED', 's21a07_verifier', '{\"test\":\"S-23-grant-no-policy\"}'::jsonb)
RETURNING id;
ROLLBACK;
SQL"

log "06 S-23 fix phase B: add verifier audit RLS policy (INSERT/SELECT only)"
db_psql <<'SQL'
CREATE POLICY pol_audit_verifier_insert ON core_meta.plugin_db_audit
    FOR INSERT TO s21a07_verifier WITH CHECK (true);
CREATE POLICY pol_audit_verifier_select ON core_meta.plugin_db_audit
    FOR SELECT TO s21a07_verifier USING (true);
SQL

log "07 S-23 actual: verifier INSERT ... RETURNING id succeeds"
run_expect_rc "S23_after_grant" bash -c "docker exec -i '$CONTAINER' psql -U s21a07_app -d '$DB' -v ON_ERROR_STOP=1 -At <<'SQL'
BEGIN;
SET LOCAL ROLE s21a07_verifier;
INSERT INTO core_meta.plugin_db_audit (tenant_id, plugin_key, action, actor, detail)
VALUES ('a1a1a1a1-1111-4111-8111-a1a1a1a1a1a1', 'attendance', 'VERIFIER_ROLE_USED', 's21a07_verifier', '{\"test\":\"S-23-after\"}'::jsonb)
RETURNING id;
COMMIT;
SQL"

log "08 S-23 negative: verifier UPDATE/DELETE denied, SELECT allowed"
run_expect_rc "S23_update_denied" bash -c "docker exec -i '$CONTAINER' psql -U s21a07_app -d '$DB' -v ON_ERROR_STOP=1 -At <<'SQL'
BEGIN;
SET LOCAL ROLE s21a07_verifier;
UPDATE core_meta.plugin_db_audit SET actor = 'rogue' WHERE id IS NOT NULL;
ROLLBACK;
SQL"
run_expect_rc "S23_delete_denied" bash -c "docker exec -i '$CONTAINER' psql -U s21a07_app -d '$DB' -v ON_ERROR_STOP=1 -At <<'SQL'
BEGIN;
SET LOCAL ROLE s21a07_verifier;
DELETE FROM core_meta.plugin_db_audit WHERE id IS NOT NULL;
ROLLBACK;
SQL"
run_expect_rc "S23_select_allowed" bash -c "docker exec -i '$CONTAINER' psql -U s21a07_app -d '$DB' -v ON_ERROR_STOP=1 -At <<'SQL'
BEGIN;
SET LOCAL ROLE s21a07_verifier;
SELECT count(*) FROM core_meta.plugin_db_audit;
ROLLBACK;
SQL"

log "09 S-23 regression: app and migrator audit inserts unaffected"
run_expect_rc "S23_app_insert" bash -c "docker exec -i '$CONTAINER' psql -U s21a07_app -d '$DB' -v ON_ERROR_STOP=1 -At <<'SQL'
INSERT INTO core_meta.plugin_db_audit (tenant_id, plugin_key, action, actor, detail)
VALUES ('a1a1a1a1-1111-4111-8111-a1a1a1a1a1a1', 'attendance', 'ISSUE', 's21a07_app', '{\"test\":\"app\"}'::jsonb)
RETURNING id;
SQL"
run_expect_rc "S23_migrator_insert" bash -c "docker exec -i '$CONTAINER' psql -U openerp -d '$DB' -v ON_ERROR_STOP=1 -At <<'SQL'
BEGIN;
SET LOCAL ROLE s21a07_migrator;
INSERT INTO core_meta.plugin_db_audit (tenant_id, plugin_key, action, actor, detail)
VALUES ('a1a1a1a1-1111-4111-8111-a1a1a1a1a1a1', 'attendance', 'MIGRATION_ROLE_USED', 's21a07_migrator', '{\"test\":\"migrator\"}'::jsonb)
RETURNING id;
COMMIT;
SQL"

log "10 S-23 post-state: grants, sequence, audit rows"
db_psql <<'SQL'
SELECT 'verifier_seq_privileges=' || has_sequence_privilege('s21a07_verifier', 'core_meta.plugin_db_audit_id_seq', 'USAGE')::text
       || ',' || has_sequence_privilege('s21a07_verifier', 'core_meta.plugin_db_audit_id_seq', 'SELECT')::text;
SELECT 'verifier_table=' || has_table_privilege('s21a07_verifier', 'core_meta.plugin_db_audit', 'INSERT')::text
       || ',' || has_table_privilege('s21a07_verifier', 'core_meta.plugin_db_audit', 'UPDATE')::text
       || ',' || has_table_privilege('s21a07_verifier', 'core_meta.plugin_db_audit', 'DELETE')::text;
SELECT 'audit_rows=' || count(*) || ', last_value=' || (SELECT last_value FROM core_meta.plugin_db_audit_id_seq)
  FROM core_meta.plugin_db_audit;
SELECT 'actions=' || string_agg(action, ',' ORDER BY id) FROM core_meta.plugin_db_audit;
SQL

log "11 S-24: catalog-first, missing DB must raise 3D000 (not f)"
run_expect_rc "S24_missing_db" bash -c "docker exec -i '$CONTAINER' psql -U openerp -d '$DB' -v ON_ERROR_STOP=1 -At <<'SQL'
DO \$\$
BEGIN
    BEGIN
        PERFORM has_database_privilege('s21a07_prs', 's21_arch07_missing_db', 'CREATE');
        RAISE NOTICE 'S24_UNEXPECTED_NO_ERROR';
    EXCEPTION WHEN OTHERS THEN
        RAISE NOTICE 'S24_MISSING_DB_SQLSTATE=% MESSAGE=%', SQLSTATE, SQLERRM;
    END;
    IF (SELECT count(*) FROM pg_database WHERE datname = 's21_arch07_missing_db') = 0 THEN
        RAISE NOTICE 'S24_CATALOG_FIRST=0 -> PLUGIN_DB_RESTORE_DRILL_UNAVAILABLE (no has_database_privilege call)';
    END IF;
END \$\$;
SQL"
run_expect_rc "S24_existing_db_privilege" bash -c "docker exec -i '$CONTAINER' psql -U openerp -d '$DB' -v ON_ERROR_STOP=1 -At <<'SQL'
SELECT 's24_db_exists=' || count(*) FROM pg_database WHERE datname = 's21_arch07_seq';
SELECT 's24_db_owner=' || pg_get_userbyid(datdba) FROM pg_database WHERE datname = 's21_arch07_seq';
SELECT 's24_prs_create=' || has_database_privilege('s21a07_prs', 's21_arch07_seq', 'CREATE')::text;
SQL"

log "12 cleanup disposable DB/roles"
admin_psql <<'SQL'
DROP DATABASE IF EXISTS s21_arch07_seq WITH (FORCE);
DROP ROLE IF EXISTS s21a07_app;
DROP ROLE IF EXISTS s21a07_verifier;
DROP ROLE IF EXISTS s21a07_migrator;
DROP ROLE IF EXISTS s21a07_meta;
DROP ROLE IF EXISTS s21a07_prs;
SQL

log "13 post-cleanup check (openerp_dev/openerp_test untouched)"
admin_psql <<'SQL'
SELECT 'dev_db=' || count(*) FROM pg_database WHERE datname = 'openerp_dev';
SELECT 'test_db=' || count(*) FROM pg_database WHERE datname = 'openerp_test';
SELECT 'disposable_db=' || count(*) FROM pg_database WHERE datname = 's21_arch07_seq';
SELECT 'disposable_roles=' || count(*) FROM pg_roles WHERE rolname LIKE 's21a07_%';
SQL
