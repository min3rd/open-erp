#!/usr/bin/env bash
# REV-S21-001 1.3 - design consistency check: DES-DB 0.7 / ADR-002 0.7 name audit actions
# RESTORE_CONTRACT_VIEW_DROP / _REPROVISION / _REPROVISION_SKIPPED (M-08 contract view),
# but the plugin_db_audit CHECK list and DES-API PluginDbCredentialAction enum do not
# contain them; REPROVISION_SKIPPED is also 41 chars vs varchar(40).
# Disposable DB s21r4_action; PostgreSQL 16.16 real; no openerp_dev/openerp_test writes.
set -u
C=openerp-postgres-primary
DB=s21r4_action
section() { printf '\n===== %s =====\n' "$1"; }
ADMIN() { docker exec -i "$C" psql -U openerp -d postgres -v ON_ERROR_STOP=1 -At <<< "$1"; }
DBSQL() { docker exec -i "$C" psql -U openerp -d "$DB" -v ON_ERROR_STOP=1 -At; }
section "00. Version and reset"
docker exec "$C" psql -U openerp -d postgres -Atc "select version();"
ADMIN "DROP DATABASE IF EXISTS $DB WITH (FORCE);" >/dev/null 2>&1 || true
ADMIN "CREATE DATABASE $DB OWNER openerp;" >/dev/null
echo "db_created=YES"

section "01. Exact DES-DB 0.7 plugin_db_audit DDL (CHECK list + varchar(40))"
DBSQL <<'SQL'
CREATE SCHEMA core_meta;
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
SQL
echo "ddl_created=YES"
echo "action_type=$(DBSQL <<'SQL'
SELECT data_type || '(' || character_maximum_length || ')' FROM information_schema.columns
WHERE table_schema='core_meta' AND table_name='plugin_db_audit' AND column_name='action';
SQL
)"

section "02. Runtime: insert the three audit actions named by M-08/ADR-002 0.7"
for action in RESTORE_CONTRACT_VIEW_DROP RESTORE_CONTRACT_VIEW_REPROVISION RESTORE_CONTRACT_VIEW_REPROVISION_SKIPPED; do
  echo "action_length[$action]=${#action}"
  set +e
  OUT=$(DBSQL <<SQL
INSERT INTO core_meta.plugin_db_audit (tenant_id, plugin_key, action, actor, detail)
VALUES ('a1a1a1a1-1111-4111-8111-a1a1a1a1a1a1','employee','$action','core', '{"test":"audit-action-gap"}'::jsonb)
RETURNING id;
SQL
)
  RC=$?
  set -u
  echo "action=$action rc=$RC out=${OUT:-<empty>}"
done

section "03. Static: DES-API 0.6 PluginDbCredentialAction enum / DES-DB 0.7 action list"
API="D:/Projects/open-erp/docs/sprints/sprint_21_plugin_direct_db/06_designs/api/01_DES-API-S21-001_plugin_connection_contract.md"
DBD="D:/Projects/open-erp/docs/sprints/sprint_21_plugin_direct_db/06_designs/db/01_DES-DB-S21-001_plugin_connection_schema_rls.md"
ADR="D:/Projects/open-erp/docs/sprints/sprint_21_plugin_direct_db/05_solutions/03_ADR-S21-002_credential_migration_ownership.md"
echo "-- DES-API 0.6 enum contains RESTORE_CONTRACT_VIEW_*: $(grep -c "RESTORE_CONTRACT_VIEW" "$API" || true)"
echo "-- DES-DB 0.7 occurrences total: $(grep -c "RESTORE_CONTRACT_VIEW" "$DBD" || true)"
echo "-- DES-DB 0.7 occurrences inside plugin_db_audit CREATE TABLE block: $(sed -n '/CREATE TABLE IF NOT EXISTS core_meta.plugin_db_audit/,/^);/p' "$DBD" | grep -c "RESTORE_CONTRACT_VIEW" || true)"
echo "-- M-08/ADR-002 name the actions (usage lines):"
grep -rn "RESTORE_CONTRACT_VIEW" "$ADR" "$DBD" | cut -c1-240

section "04. Cleanup"
ADMIN "DROP DATABASE IF EXISTS $DB WITH (FORCE);" >/dev/null
echo "leftover_db=$(docker exec "$C" psql -U openerp -d postgres -Atc "select count(*) from pg_database where datname='$DB';")"
echo "dev_db=$(docker exec "$C" psql -U openerp -d postgres -Atc "select count(*) from pg_database where datname='openerp_dev';")"
echo "test_db=$(docker exec "$C" psql -U openerp -d postgres -Atc "select count(*) from pg_database where datname='openerp_test';")"
