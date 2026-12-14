#!/usr/bin/env bash
# S-26 evidence — core_meta.plugin_db_audit action CHECK + varchar(64) migration
# PostgreSQL 16.16 that (container openerp-postgres-primary).
# Disposable database s21_arch08_audit / role prefix s21a08_*;
# does NOT touch/read-write openerp_dev or openerp_test.
set -uo pipefail

CONTAINER=openerp-postgres-primary
DB=s21_arch08_audit
PFX=s21a08

psql_admin() {
  docker exec -i "$CONTAINER" psql -X -v ON_ERROR_STOP=1 -U openerp -d postgres "$@"
}
psql_db() {
  docker exec -i "$CONTAINER" psql -X -v ON_ERROR_STOP="${ON_ERROR_STOP:-1}" -U openerp -d "$DB" "$@"
}

echo "===== 00. Version and reset ====="
docker exec -i "$CONTAINER" psql -X -U openerp -d postgres -tAc "select version();"
psql_admin <<SQL
DROP DATABASE IF EXISTS $DB WITH (FORCE);
DROP ROLE IF EXISTS ${PFX}_app;
DROP ROLE IF EXISTS ${PFX}_migrator;
DROP ROLE IF EXISTS ${PFX}_verifier;
DROP ROLE IF EXISTS ${PFX}_meta;
CREATE ROLE ${PFX}_meta NOLOGIN;
CREATE ROLE ${PFX}_app NOLOGIN;
CREATE ROLE ${PFX}_migrator NOLOGIN;
CREATE ROLE ${PFX}_verifier NOLOGIN;
CREATE DATABASE $DB OWNER openerp;
SQL
echo "db_created=YES"

echo
echo "===== 01. Pre-0.8 DDL (varchar(40) + old CHECK) and grants/RLS ====="
psql_db <<'SQL'
CREATE SCHEMA core_meta AUTHORIZATION s21a08_meta;
CREATE OR REPLACE FUNCTION public.op_current_tenant() RETURNS uuid
LANGUAGE sql STABLE AS $$
    SELECT current_setting('app.current_tenant_id', true)::uuid
$$;
SET ROLE s21a08_meta;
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
ALTER TABLE core_meta.plugin_db_audit ENABLE ROW LEVEL SECURITY;
ALTER TABLE core_meta.plugin_db_audit FORCE ROW LEVEL SECURITY;
CREATE POLICY pol_audit_meta ON core_meta.plugin_db_audit
    FOR ALL TO s21a08_meta USING (true) WITH CHECK (true);
CREATE POLICY pol_audit_app_sel ON core_meta.plugin_db_audit
    FOR SELECT TO s21a08_app USING (tenant_id = public.op_current_tenant());
CREATE POLICY pol_audit_app_ins ON core_meta.plugin_db_audit
    FOR INSERT TO s21a08_app WITH CHECK (tenant_id = public.op_current_tenant());
CREATE POLICY pol_audit_migrator ON core_meta.plugin_db_audit
    FOR ALL TO s21a08_migrator USING (true) WITH CHECK (true);
CREATE POLICY pol_audit_verifier_ins ON core_meta.plugin_db_audit
    FOR INSERT TO s21a08_verifier WITH CHECK (true);
CREATE POLICY pol_audit_verifier_sel ON core_meta.plugin_db_audit
    FOR SELECT TO s21a08_verifier USING (true);
RESET ROLE;
GRANT USAGE ON SCHEMA core_meta TO s21a08_app, s21a08_migrator, s21a08_verifier;
GRANT INSERT, SELECT ON core_meta.plugin_db_audit TO s21a08_app, s21a08_migrator, s21a08_verifier;
GRANT USAGE, SELECT ON SEQUENCE core_meta.plugin_db_audit_id_seq
    TO s21a08_app, s21a08_migrator, s21a08_verifier;
REVOKE UPDATE, DELETE ON core_meta.plugin_db_audit
    FROM s21a08_app, s21a08_migrator, s21a08_verifier;
GRANT EXECUTE ON FUNCTION public.op_current_tenant()
    TO s21a08_app, s21a08_migrator, s21a08_verifier;
SELECT character_maximum_length AS action_type_len
FROM information_schema.columns
WHERE table_schema='core_meta' AND table_name='plugin_db_audit' AND column_name='action';
SQL

echo
echo "===== 02. S-26 idempotent migration (run twice on pre-0.8 table) ====="
for run in 1 2; do
  echo "-- migration run $run"
  psql_db <<'SQL'
BEGIN;
SET LOCAL lock_timeout = '5s';
ALTER TABLE core_meta.plugin_db_audit
    DROP CONSTRAINT IF EXISTS plugin_db_audit_action_check;
ALTER TABLE core_meta.plugin_db_audit
    ALTER COLUMN action TYPE varchar(64);
ALTER TABLE core_meta.plugin_db_audit
    ADD CONSTRAINT plugin_db_audit_action_check CHECK (action IN (
        'ISSUE','ROTATE','REVOKE','DENY','EXPIRE','LEAK_DETECTED',
        'POLICY_VIOLATION','MODE_CHANGE','VIEW_GRANT','VIEW_REVOKE',
        'BACKUP_STARTED','BACKUP_COMPLETED','BACKUP_VERIFIED','BACKUP_FAILED',
        'BACKUP_EXPIRED','BACKUP_PROOF_CHECK','BACKUP_PROOF_DENIED',
        'BACKUP_PROOF_ATTESTED','BACKUP_PROOF_TOKEN_REJECTED',
        'BACKUP_ROLE_ISSUED','BACKUP_ROLE_REVOKED',
        'RESTORE_STARTED','RESTORE_SUCCEEDED','RESTORE_FAILED',
        'RESTORE_DRILL_SUCCEEDED','RESTORE_DRILL_FAILED',
        'RESTORE_ROLE_ISSUED','RESTORE_ROLE_REVOKED',
        'RESTORE_CONTRACT_VIEW_DROP','RESTORE_CONTRACT_VIEW_REPROVISION',
        'RESTORE_CONTRACT_VIEW_REPROVISION_SKIPPED',
        'HEALTH_REPORT','HEALTH_STALE',
        'CONTROL_ROLE_USED','MIGRATION_ROLE_USED','META_ROLE_USED','VERIFIER_ROLE_USED',
        'LOG_SETTINGS_APPLIED','LOG_SETTINGS_PENDING','PROVISIONER_NOT_READY',
        'PLATFORM_ACCESS'
    ));
COMMIT;
SQL
  echo "-- migration run $run rc=$?"
done
psql_db -c "SELECT character_maximum_length AS action_type_len FROM information_schema.columns WHERE table_schema='core_meta' AND table_name='plugin_db_audit' AND column_name='action';"
psql_db -c "SELECT pg_get_constraintdef(oid) AS check_def FROM pg_constraint WHERE conrelid='core_meta.plugin_db_audit'::regclass AND conname='plugin_db_audit_action_check';"

echo
echo "===== 03. Insert the three S-26 actions as app (rc=0) ====="
psql_db -c "SELECT set_config('app.current_tenant_id','a1a1a1a1-1111-4111-8111-a1a1a1a1a1a1',false); SET ROLE s21a08_app; INSERT INTO core_meta.plugin_db_audit (tenant_id, plugin_key, action, actor, detail) VALUES ('a1a1a1a1-1111-4111-8111-a1a1a1a1a1a1','employee','RESTORE_CONTRACT_VIEW_DROP','core','{\"view\":\"api_employee_identity_v\"}'::jsonb), ('a1a1a1a1-1111-4111-8111-a1a1a1a1a1a1','employee','RESTORE_CONTRACT_VIEW_REPROVISION','core','{\"view\":\"api_employee_identity_v\"}'::jsonb), ('a1a1a1a1-1111-4111-8111-a1a1a1a1a1a1','employee','RESTORE_CONTRACT_VIEW_REPROVISION_SKIPPED','core','{\"error_code\":\"PLUGIN_DB_RESTORE_VERIFY_FAILED\"}'::jsonb) RETURNING id, action, length(action) AS action_len;"
echo "app_insert_three_rc=$?"

echo
echo "===== 04. app/migrator/verifier still insert after migration ====="
psql_db -c "SELECT set_config('app.current_tenant_id','a1a1a1a1-1111-4111-8111-a1a1a1a1a1a1',false); SET ROLE s21a08_app; INSERT INTO core_meta.plugin_db_audit (tenant_id, plugin_key, action, actor) VALUES ('a1a1a1a1-1111-4111-8111-a1a1a1a1a1a1','attendance','ISSUE','core') RETURNING id, action;"
echo "app_insert_issue_rc=$?"
psql_db -c "SET ROLE s21a08_migrator; INSERT INTO core_meta.plugin_db_audit (tenant_id, plugin_key, action, actor) VALUES ('a1a1a1a1-1111-4111-8111-a1a1a1a1a1a1','attendance','MIGRATION_ROLE_USED','migrator') RETURNING id, action;"
echo "migrator_insert_rc=$?"
psql_db -c "SET ROLE s21a08_verifier; INSERT INTO core_meta.plugin_db_audit (tenant_id, plugin_key, action, actor) VALUES ('a1a1a1a1-1111-4111-8111-a1a1a1a1a1a1','attendance','VERIFIER_ROLE_USED','verifier') RETURNING id, action;"
echo "verifier_insert_rc=$?"

echo
echo "===== 05. Negative: unknown action rejected by CHECK; append-only preserved ====="
ON_ERROR_STOP=1
set +e
psql_db -c "SELECT set_config('app.current_tenant_id','a1a1a1a1-1111-4111-8111-a1a1a1a1a1a1',false); SET ROLE s21a08_app; INSERT INTO core_meta.plugin_db_audit (tenant_id, plugin_key, action, actor) VALUES ('a1a1a1a1-1111-4111-8111-a1a1a1a1a1a1','employee','NOT_A_REAL_ACTION','core');" >/tmp/s21a08_invalid_action.out 2>&1
rc_invalid=$?
echo "invalid_action_rc=$rc_invalid"
tail -2 /tmp/s21a08_invalid_action.out

for role in s21a08_app s21a08_migrator s21a08_verifier; do
  set +e
  psql_db -c "SET ROLE $role; UPDATE core_meta.plugin_db_audit SET actor='x' WHERE id=1;" >/tmp/s21a08_upd.out 2>&1
  rc_upd=$?
  psql_db -c "SET ROLE $role; DELETE FROM core_meta.plugin_db_audit WHERE id=1;" >/tmp/s21a08_del.out 2>&1
  rc_del=$?
  psql_db -c "SET ROLE $role; SELECT count(*) FROM core_meta.plugin_db_audit;" >/tmp/s21a08_sel.out 2>&1
  rc_sel=$?
  echo "${role}_update_rc=$rc_upd delete_rc=$rc_del select_rc=$rc_sel"
  tail -1 /tmp/s21a08_upd.out
  tail -1 /tmp/s21a08_del.out
done

echo
echo "===== 06. Privilege matrix and stored rows ====="
psql_db -c "SELECT r, has_table_privilege(r,'core_meta.plugin_db_audit','INSERT') AS ins, has_table_privilege(r,'core_meta.plugin_db_audit','UPDATE') AS upd, has_table_privilege(r,'core_meta.plugin_db_audit','DELETE') AS del, has_sequence_privilege(r,'core_meta.plugin_db_audit_id_seq','USAGE') AS seq_usage FROM unnest(ARRAY['s21a08_app','s21a08_migrator','s21a08_verifier']) AS r;"
psql_db -c "SELECT id, action, length(action) AS action_len FROM core_meta.plugin_db_audit ORDER BY id;"
psql_db -c "SELECT count(*) AS rows_total, count(*) FILTER (WHERE length(action) = 41) AS rows_len41 FROM core_meta.plugin_db_audit;"

echo
echo "===== 07. Fresh 0.8 DDL + migration idempotence on already-migrated shape ====="
psql_db <<'SQL'
SET ROLE s21a08_meta;
CREATE TABLE core_meta.plugin_db_audit_fresh (
    id bigserial PRIMARY KEY,
    tenant_id uuid NOT NULL,
    plugin_key varchar(100) NOT NULL,
    credential_id uuid,
    generation integer,
    action varchar(64) NOT NULL CHECK (action IN (
        'ISSUE','ROTATE','REVOKE','DENY','EXPIRE','LEAK_DETECTED',
        'POLICY_VIOLATION','MODE_CHANGE','VIEW_GRANT','VIEW_REVOKE',
        'BACKUP_STARTED','BACKUP_COMPLETED','BACKUP_VERIFIED','BACKUP_FAILED',
        'BACKUP_EXPIRED','BACKUP_PROOF_CHECK','BACKUP_PROOF_DENIED',
        'BACKUP_PROOF_ATTESTED','BACKUP_PROOF_TOKEN_REJECTED',
        'BACKUP_ROLE_ISSUED','BACKUP_ROLE_REVOKED',
        'RESTORE_STARTED','RESTORE_SUCCEEDED','RESTORE_FAILED',
        'RESTORE_DRILL_SUCCEEDED','RESTORE_DRILL_FAILED',
        'RESTORE_ROLE_ISSUED','RESTORE_ROLE_REVOKED',
        'RESTORE_CONTRACT_VIEW_DROP','RESTORE_CONTRACT_VIEW_REPROVISION',
        'RESTORE_CONTRACT_VIEW_REPROVISION_SKIPPED',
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
SQL
for run in 1 2; do
  echo "-- fresh migration run $run"
  psql_db -c "BEGIN; ALTER TABLE core_meta.plugin_db_audit_fresh DROP CONSTRAINT IF EXISTS plugin_db_audit_action_check; ALTER TABLE core_meta.plugin_db_audit_fresh ALTER COLUMN action TYPE varchar(64); ALTER TABLE core_meta.plugin_db_audit_fresh ADD CONSTRAINT plugin_db_audit_action_check CHECK (action IN ('ISSUE','ROTATE','REVOKE','DENY','EXPIRE','LEAK_DETECTED','POLICY_VIOLATION','MODE_CHANGE','VIEW_GRANT','VIEW_REVOKE','BACKUP_STARTED','BACKUP_COMPLETED','BACKUP_VERIFIED','BACKUP_FAILED','BACKUP_EXPIRED','BACKUP_PROOF_CHECK','BACKUP_PROOF_DENIED','BACKUP_PROOF_ATTESTED','BACKUP_PROOF_TOKEN_REJECTED','BACKUP_ROLE_ISSUED','BACKUP_ROLE_REVOKED','RESTORE_STARTED','RESTORE_SUCCEEDED','RESTORE_FAILED','RESTORE_DRILL_SUCCEEDED','RESTORE_DRILL_FAILED','RESTORE_ROLE_ISSUED','RESTORE_ROLE_REVOKED','RESTORE_CONTRACT_VIEW_DROP','RESTORE_CONTRACT_VIEW_REPROVISION','RESTORE_CONTRACT_VIEW_REPROVISION_SKIPPED','HEALTH_REPORT','HEALTH_STALE','CONTROL_ROLE_USED','MIGRATION_ROLE_USED','META_ROLE_USED','VERIFIER_ROLE_USED','LOG_SETTINGS_APPLIED','LOG_SETTINGS_PENDING','PROVISIONER_NOT_READY','PLATFORM_ACCESS')); COMMIT;"
  echo "-- fresh migration run $run rc=$?"
done
psql_db -c "INSERT INTO core_meta.plugin_db_audit_fresh (tenant_id, plugin_key, action, actor) VALUES ('a1a1a1a1-1111-4111-8111-a1a1a1a1a1a1','employee','RESTORE_CONTRACT_VIEW_REPROVISION_SKIPPED','core') RETURNING id, action, length(action) AS action_len;"
echo "fresh_insert_len41_rc=$?"

echo
echo "===== 08. Cleanup ====="
psql_admin <<SQL
DROP DATABASE IF EXISTS $DB WITH (FORCE);
DROP ROLE IF EXISTS ${PFX}_app;
DROP ROLE IF EXISTS ${PFX}_migrator;
DROP ROLE IF EXISTS ${PFX}_verifier;
DROP ROLE IF EXISTS ${PFX}_meta;
SQL
echo "leftover_db=$(docker exec -i "$CONTAINER" psql -X -U openerp -d postgres -tAc "select count(*) from pg_database where datname='$DB';")"
echo "leftover_role=$(docker exec -i "$CONTAINER" psql -X -U openerp -d postgres -tAc "select count(*) from pg_roles where rolname like '${PFX}_%';")"
echo "dev_db=$(docker exec -i "$CONTAINER" psql -X -U openerp -d postgres -tAc "select count(*) from pg_database where datname='openerp_dev';")"
echo "test_db=$(docker exec -i "$CONTAINER" psql -X -U openerp -d postgres -tAc "select count(*) from pg_database where datname='openerp_test';")"
