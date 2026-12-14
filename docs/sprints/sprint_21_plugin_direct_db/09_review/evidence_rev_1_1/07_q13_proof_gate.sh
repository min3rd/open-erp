#!/usr/bin/env bash
# Q13: op_schema_fingerprint and op_assert_backup_proof fail-closed behavior.
set -u
PSQL_APP="docker exec -i openerp-postgres-primary psql -U s21r2_app -d s21_review_r2 -v ON_ERROR_STOP=0"
PSQL_PROV="docker exec -i openerp-postgres-primary psql -U s21r2_provisioner -d s21_review_r2 -v ON_ERROR_STOP=0"

call_proof() {
  local tenant="$1" plugin="$2" schema="$3" op="$4"
  echo "--- proof tenant=$tenant plugin=$plugin schema=$schema op=$op ---"
  $PSQL_APP <<SQL
BEGIN;
SET LOCAL app.current_tenant_id = 'a1a1a1a1-1111-4111-8111-a1a1a1a1a1a1';
SELECT core_meta.op_assert_backup_proof('$tenant','$plugin','$schema','$op');
COMMIT;
SQL
  echo "exit=$?"
}

audit_denial() {
  local plugin="$1" code="$2"
  $PSQL_APP <<SQL
BEGIN;
SET LOCAL app.current_tenant_id = 'a1a1a1a1-1111-4111-8111-a1a1a1a1a1a1';
INSERT INTO core_meta.plugin_db_audit (tenant_id, plugin_key, action, actor, detail)
VALUES ('a1a1a1a1-1111-4111-8111-a1a1a1a1a1a1','$plugin','BACKUP_PROOF_DENIED','s21r2_app',
        jsonb_build_object('code','$code','operation','MIGRATION_DESTRUCTIVE'));
COMMIT;
SQL
}

echo '=== Q13-01: schema fingerprint (before/after column change) ==='
docker exec openerp-postgres-primary psql -U openerp -d s21_review_r2 -Atc "SELECT core_meta.op_schema_fingerprint('tenant_a1a1a1a_dropme') AS fp_before;"
docker exec openerp-postgres-primary psql -U openerp -d s21_review_r2 -v ON_ERROR_STOP=1 -Atc "ALTER TABLE tenant_a1a1a1a_dropme.plg_dropme ADD COLUMN note text;"
docker exec openerp-postgres-primary psql -U openerp -d s21_review_r2 -Atc "SELECT core_meta.op_schema_fingerprint('tenant_a1a1a1a_dropme') AS fp_after, (SELECT core_meta.op_schema_fingerprint('tenant_a1a1a1a_dropme') <> (SELECT core_meta.op_schema_fingerprint('tenant_a1a1a1a_attendance'))) AS differs_from_other_schema;"

echo '=== Q13-02: valid proof -> returns backup id ==='
call_proof 'a1a1a1a1-1111-4111-8111-a1a1a1a1a1a1' 'attendance' 'tenant_a1a1a1a_attendance' 'MIGRATION_DESTRUCTIVE'

echo '=== Q13-03: missing proof -> PLUGIN_DB_BACKUP_PROOF_REQUIRED ==='
call_proof 'a1a1a1a1-1111-4111-8111-a1a1a1a1a1a1' 'employee' 'tenant_a1a1a1a_employee' 'MIGRATION_DESTRUCTIVE'
audit_denial 'employee' 'PLUGIN_DB_BACKUP_PROOF_REQUIRED'

echo '=== Q13-04: stale proof (> 24h) -> PLUGIN_DB_BACKUP_PROOF_STALE ==='
call_proof 'a1a1a1a1-1111-4111-8111-a1a1a1a1a1a1' 'attendance_stale' 'tenant_a1a1a1a_attendance' 'DROP_SCHEMA'
audit_denial 'attendance_stale' 'PLUGIN_DB_BACKUP_PROOF_STALE'

echo '=== Q13-05: fingerprint mismatch -> PLUGIN_DB_BACKUP_PROOF_MISMATCH ==='
call_proof 'a1a1a1a1-1111-4111-8111-a1a1a1a1a1a1' 'attendance_mismatch' 'tenant_a1a1a1a_attendance' 'ALTER_SCHEMA'
audit_denial 'attendance_mismatch' 'PLUGIN_DB_BACKUP_PROOF_MISMATCH'

echo '=== Q13-06: unverifiable checksum/verified metadata -> PLUGIN_DB_BACKUP_PROOF_UNVERIFIABLE ==='
call_proof 'a1a1a1a1-1111-4111-8111-a1a1a1a1a1a1' 'attendance_unverifiable' 'tenant_a1a1a1a_attendance' 'UNINSTALL'
audit_denial 'attendance_unverifiable' 'PLUGIN_DB_BACKUP_PROOF_UNVERIFIABLE'

echo '=== Q13-07: retention expired -> PLUGIN_DB_BACKUP_PROOF_EXPIRED ==='
call_proof 'a1a1a1a1-1111-4111-8111-a1a1a1a1a1a1' 'attendance_expired' 'tenant_a1a1a1a_attendance' 'UNINSTALL'
audit_denial 'attendance_expired' 'PLUGIN_DB_BACKUP_PROOF_EXPIRED'

echo '=== Q13-08: future taken_at -> PLUGIN_DB_BACKUP_PROOF_UNVERIFIABLE ==='
call_proof 'a1a1a1a1-1111-4111-8111-a1a1a1a1a1a1' 'attendance_future' 'tenant_a1a1a1a_attendance' 'DROP_SCHEMA'
audit_denial 'attendance_future' 'PLUGIN_DB_BACKUP_PROOF_UNVERIFIABLE'

echo '=== Q13-09: wrong tenant (tenant B + tenant A schema) -> REQUIRED ==='
call_proof 'b2b2b2b2-2222-4222-8222-b2b2b2b2b2b2' 'attendance' 'tenant_a1a1a1a_attendance' 'DROP_SCHEMA'

echo '=== Q13-10: wrong schema -> REQUIRED ==='
call_proof 'a1a1a1a1-1111-4111-8111-a1a1a1a1a1a1' 'attendance' 'tenant_a1a1a1a_employee' 'DROP_SCHEMA'

echo '=== Q13-11: policy proof_max_age_hours override (workflow policy=1h, backup 2h) -> STALE ==='
call_proof 'a1a1a1a1-1111-4111-8111-a1a1a1a1a1a1' 'workflow' 'tenant_a1a1a1a_attendance' 'MIGRATION_DESTRUCTIVE'

echo '=== Q13-12: gate trusts metadata; fake checksum/artifact/key still returns id (limitation) ==='
call_proof 'a1a1a1a1-1111-4111-8111-a1a1a1a1a1a1' 'attendance_checksum_fake' 'tenant_a1a1a1a_attendance' 'DROP_SCHEMA'

echo '=== Q13-13: plugin role cannot execute fingerprint/gate functions ==='
docker exec openerp-postgres-primary psql -U s21r2_pdb_a_emp_g1 -d s21_review_r2 -Atc "SELECT core_meta.op_schema_fingerprint('tenant_a1a1a1a_employee');" 2>&1
docker exec openerp-postgres-primary psql -U s21r2_pdb_a_emp_g1 -d s21_review_r2 -Atc "SELECT core_meta.op_assert_backup_proof('a1a1a1a1-1111-4111-8111-a1a1a1a1a1a1','employee','tenant_a1a1a1a_employee','DROP_SCHEMA');" 2>&1

echo '=== Q13-14: denial audit rows present (separate transaction) ==='
docker exec openerp-postgres-primary psql -U openerp -d s21_review_r2 -Atc "SELECT plugin_key, detail->>'code' AS code, count(*) FROM core_meta.plugin_db_audit WHERE action='BACKUP_PROOF_DENIED' GROUP BY plugin_key, detail->>'code' ORDER BY plugin_key;"

echo '=== Q13-15: gate blocks DROP SCHEMA when proof missing (schema remains) ==='
$PSQL_PROV <<'SQL'
BEGIN;
SET LOCAL ROLE s21r2_migrator;
SELECT core_meta.op_assert_backup_proof('a1a1a1a1-1111-4111-8111-a1a1a1a1a1a1','attendance_dropme','tenant_a1a1a1a_dropme','DROP_SCHEMA');
SET LOCAL ROLE s21r2_a_employee_owner;
DROP SCHEMA tenant_a1a1a1a_dropme CASCADE;
RESET ROLE;
COMMIT;
SQL
echo "exit=$?"
docker exec openerp-postgres-primary psql -U openerp -d s21_review_r2 -Atc "SELECT to_regnamespace('tenant_a1a1a1a_dropme') IS NOT NULL AS schema_still_exists;"

echo '=== Q13-16: gate allows DROP SCHEMA with valid proof ==='
docker exec openerp-postgres-primary psql -U openerp -d s21_review_r2 -v ON_ERROR_STOP=1 -Atc "INSERT INTO core_meta.plugin_db_backup (id, tenant_id, plugin_key, schema_name, encryption, key_id, location_uri, backup_role_name, role_settings_status, artifact_sha256, artifact_size_bytes, schema_fingerprint, table_count, taken_at, deadline_at, retention_until, status, verification_method, verified_at, verified_by, restore_test_status, created_by) VALUES ('b1000000-0000-4000-8000-000000000009','a1a1a1a1-1111-4111-8111-a1a1a1a1a1a1','attendance_dropme','tenant_a1a1a1a_dropme','AGE_X25519','backup-key-dropme','s3://s21-r2/dropme/','s21r2_pbk_a_emp_r1','APPLIED',repeat('a',64),1048576,core_meta.op_schema_fingerprint('tenant_a1a1a1a_dropme'),1,now(),now()+interval '60 minutes',now()+interval '30 days','VERIFIED','CHECKSUM_RECOMPUTE',now(),'verifier','PASS','review-setup');"
$PSQL_PROV <<'SQL'
BEGIN;
SET LOCAL ROLE s21r2_migrator;
SELECT core_meta.op_assert_backup_proof('a1a1a1a1-1111-4111-8111-a1a1a1a1a1a1','attendance_dropme','tenant_a1a1a1a_dropme','DROP_SCHEMA') AS proof_id;
SET LOCAL ROLE s21r2_a_employee_owner;
DROP SCHEMA tenant_a1a1a1a_dropme CASCADE;
RESET ROLE;
COMMIT;
SQL
echo "exit=$?"
docker exec openerp-postgres-primary psql -U openerp -d s21_review_r2 -Atc "SELECT to_regnamespace('tenant_a1a1a1a_dropme') IS NULL AS schema_dropped;"
