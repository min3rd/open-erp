#!/usr/bin/env bash
# M-04: core_meta.plugin_db_audit bigserial sequence grant and append-only.
set -u
PSQL_APP="docker exec -i openerp-postgres-primary psql -U s21r2_app -d s21_review_r2 -v ON_ERROR_STOP=0"
PSQL_PROV="docker exec -i openerp-postgres-primary psql -U s21r2_provisioner -d s21_review_r2 -v ON_ERROR_STOP=0"

echo '=== M-04a: sequence privileges ==='
docker exec openerp-postgres-primary psql -U openerp -d s21_review_r2 -Atc "SELECT has_sequence_privilege('s21r2_app','core_meta.plugin_db_audit_id_seq','USAGE') AS app_usage, has_sequence_privilege('s21r2_app','core_meta.plugin_db_audit_id_seq','SELECT') AS app_select, has_sequence_privilege('s21r2_migrator','core_meta.plugin_db_audit_id_seq','USAGE') AS migrator_usage, has_sequence_privilege('s21r2_migrator','core_meta.plugin_db_audit_id_seq','SELECT') AS migrator_select;"

echo '=== M-04b: app INSERT ... RETURNING id (expected success) ==='
$PSQL_APP <<'SQL'
BEGIN;
SET LOCAL app.current_tenant_id = 'a1a1a1a1-1111-4111-8111-a1a1a1a1a1a1';
INSERT INTO core_meta.plugin_db_audit (tenant_id, plugin_key, action, actor, detail)
VALUES ('a1a1a1a1-1111-4111-8111-a1a1a1a1a1a1','employee','ISSUE','s21r2_app','{"probe":"m04-app"}')
RETURNING id, action, actor;
COMMIT;
SQL
echo "exit=$?"

echo '=== M-04c: migrator INSERT ... RETURNING id (expected success, via provisioner) ==='
$PSQL_PROV <<'SQL'
BEGIN;
SET LOCAL ROLE s21r2_migrator;
INSERT INTO core_meta.plugin_db_audit (tenant_id, plugin_key, action, actor, detail)
VALUES ('a1a1a1a1-1111-4111-8111-a1a1a1a1a1a1','employee','MIGRATION_ROLE_USED','s21r2_migrator','{"probe":"m04-migrator"}')
RETURNING id, action, actor;
COMMIT;
SQL
echo "exit=$?"

echo '=== M-04d: app UPDATE audit (expected permission denied) ==='
$PSQL_APP <<'SQL'
BEGIN;
SET LOCAL app.current_tenant_id = 'a1a1a1a1-1111-4111-8111-a1a1a1a1a1a1';
UPDATE core_meta.plugin_db_audit SET actor = 'tampered' WHERE action = 'ISSUE';
COMMIT;
SQL
echo "exit=$?"

echo '=== M-04e: app DELETE audit (expected permission denied) ==='
$PSQL_APP <<'SQL'
BEGIN;
SET LOCAL app.current_tenant_id = 'a1a1a1a1-1111-4111-8111-a1a1a1a1a1a1';
DELETE FROM core_meta.plugin_db_audit WHERE action = 'ISSUE';
COMMIT;
SQL
echo "exit=$?"

echo '=== M-04f: migrator UPDATE/DELETE audit (expected permission denied) ==='
$PSQL_PROV <<'SQL'
BEGIN;
SET LOCAL ROLE s21r2_migrator;
UPDATE core_meta.plugin_db_audit SET actor = 'tampered' WHERE action = 'MIGRATION_ROLE_USED';
ROLLBACK;
BEGIN;
SET LOCAL ROLE s21r2_migrator;
DELETE FROM core_meta.plugin_db_audit WHERE action = 'MIGRATION_ROLE_USED';
ROLLBACK;
SQL
echo "exit=$?"

echo '=== M-04g: append-only check (rows still present, no tamper) ==='
docker exec openerp-postgres-primary psql -U openerp -d s21_review_r2 -Atc "SELECT action, actor, count(*) FROM core_meta.plugin_db_audit WHERE action IN ('ISSUE','MIGRATION_ROLE_USED') GROUP BY action, actor ORDER BY action;"
