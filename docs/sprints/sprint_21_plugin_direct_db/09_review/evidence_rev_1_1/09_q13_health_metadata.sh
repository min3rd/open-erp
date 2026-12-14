#!/usr/bin/env bash
# Q13: health tenant isolation/staleness, audit metadata, no backup content in DB.
set -u
PSQL_APP="docker exec -i openerp-postgres-primary psql -U s21r2_app -d s21_review_r2 -v ON_ERROR_STOP=0"

echo '=== Q13-29: health upsert A/B (tenant A must not overwrite B) ==='
$PSQL_APP <<'SQL'
BEGIN;
SET LOCAL app.current_tenant_id = 'a1a1a1a1-1111-4111-8111-a1a1a1a1a1a1';
INSERT INTO core_meta.plugin_db_health
 (tenant_id, plugin_key, status, mode, db_reachable, pool_active, pool_max,
  last_backup_status, restore_drill_status, reported_at, stale_after, trace_id)
VALUES ('a1a1a1a1-1111-4111-8111-a1a1a1a1a1a1','attendance','UP','DIRECT',true,2,5,
        'VERIFIED','PASS',now(),now()+interval '180 seconds','trace-a')
ON CONFLICT (tenant_id, plugin_key) DO UPDATE SET status=EXCLUDED.status, reported_at=EXCLUDED.reported_at, stale_after=EXCLUDED.stale_after, trace_id=EXCLUDED.trace_id;
COMMIT;

BEGIN;
SET LOCAL app.current_tenant_id = 'b2b2b2b2-2222-4222-8222-b2b2b2b2b2b2';
INSERT INTO core_meta.plugin_db_health
 (tenant_id, plugin_key, status, mode, db_reachable, pool_active, pool_max,
  last_backup_status, restore_drill_status, reported_at, stale_after, trace_id)
VALUES ('b2b2b2b2-2222-4222-8222-b2b2b2b2b2b2','attendance','DEGRADED','GATEWAY',false,0,5,
        'FAILED','FAIL',now(),now()+interval '180 seconds','trace-b')
ON CONFLICT (tenant_id, plugin_key) DO UPDATE SET status=EXCLUDED.status, reported_at=EXCLUDED.reported_at, stale_after=EXCLUDED.stale_after, trace_id=EXCLUDED.trace_id;
COMMIT;
SQL
echo "exit=$?"
docker exec openerp-postgres-primary psql -U openerp -d s21_review_r2 -Atc "SELECT tenant_id, plugin_key, status, trace_id FROM core_meta.plugin_db_health ORDER BY tenant_id;"

echo '=== Q13-30: health tenant spoof (tenant A GUC writing tenant B -> RLS violation) ==='
$PSQL_APP <<'SQL'
BEGIN;
SET LOCAL app.current_tenant_id = 'a1a1a1a1-1111-4111-8111-a1a1a1a1a1a1';
INSERT INTO core_meta.plugin_db_health
 (tenant_id, plugin_key, status, mode, reported_at, stale_after, trace_id)
VALUES ('b2b2b2b2-2222-4222-8222-b2b2b2b2b2b2','attendance','UP','DIRECT',now(),now()+interval '180 seconds','spoof')
ON CONFLICT (tenant_id, plugin_key) DO UPDATE SET status=EXCLUDED.status;
COMMIT;
SQL
echo "exit=$?"

echo '=== Q13-31: stale aggregate is UNKNOWN/DEGRADED (pure SQL aggregation; Core service Not Run) ==='
docker exec openerp-postgres-primary psql -U openerp -d s21_review_r2 -Atc "UPDATE core_meta.plugin_db_health SET stale_after = now() - interval '1 minute' WHERE tenant_id='a1a1a1a1-1111-4111-8111-a1a1a1a1a1a1' AND plugin_key='attendance'; SELECT tenant_id, status AS reported_status, (now() > stale_after) AS stale, CASE WHEN now() > stale_after THEN 'UNKNOWN' ELSE status END AS aggregated_status FROM core_meta.plugin_db_health ORDER BY tenant_id;"

echo '=== Q13-32: audit metadata rows for backup/restore/health/proof (no secret/PII fields) ==='
$PSQL_APP <<'SQL'
BEGIN;
SET LOCAL app.current_tenant_id = 'a1a1a1a1-1111-4111-8111-a1a1a1a1a1a1';
INSERT INTO core_meta.plugin_db_audit (tenant_id, plugin_key, action, actor, detail)
VALUES
 ('a1a1a1a1-1111-4111-8111-a1a1a1a1a1a1','attendance','BACKUP_VERIFIED','s21r2_verifier','{"backup_id":"b1000000-0000-4000-8000-000000000001","status":"VERIFIED","fingerprint":"ok"}'),
 ('a1a1a1a1-1111-4111-8111-a1a1a1a1a1a1','attendance','RESTORE_DRILL_SUCCEEDED','s21r2_restore','{"restore_run_id":"c2000000-0000-4000-8000-000000000001","mode":"DRILL","status":"SUCCEEDED"}'),
 ('a1a1a1a1-1111-4111-8111-a1a1a1a1a1a1','attendance','HEALTH_REPORT','s21r2_plugin','{"status":"UP","mode":"DIRECT"}'),
 ('a1a1a1a1-1111-4111-8111-a1a1a1a1a1a1','attendance','BACKUP_PROOF_CHECK','s21r2_migrator','{"backup_id":"b1000000-0000-4000-8000-000000000001","result":"ALLOWED"}');
COMMIT;
SQL
echo "exit=$?"
docker exec openerp-postgres-primary psql -U openerp -d s21_review_r2 -Atc "SELECT action, actor, detail FROM core_meta.plugin_db_audit WHERE action IN ('BACKUP_VERIFIED','RESTORE_DRILL_SUCCEEDED','HEALTH_REPORT','BACKUP_PROOF_CHECK') ORDER BY id DESC LIMIT 8;"

echo '=== Q13-33: backup metadata has no dump/content column; artifact lives outside DB ==='
docker exec openerp-postgres-primary psql -U openerp -d s21_review_r2 -Atc "SELECT column_name, data_type FROM information_schema.columns WHERE table_schema='core_meta' AND table_name='plugin_db_backup' ORDER BY ordinal_position;"
docker exec openerp-postgres-primary psql -U openerp -d s21_review_r2 -Atc "SELECT count(*) AS backup_rows, count(*) FILTER (WHERE location_uri LIKE 's3://%') AS s3_metadata_rows, max(octet_length(location_uri)) AS max_location_len FROM core_meta.plugin_db_backup;"
MSYS_NO_PATHCONV=1 docker exec openerp-postgres-primary sh -c 'ls -l /tmp/s21r2_employee.dump && echo "artifact is a file outside PostgreSQL data tables"'

echo '=== Q13-34: backup/restore/health tables are not writable by plugin role ==='
docker exec openerp-postgres-primary psql -U s21r2_pdb_a_emp_g1 -d s21_review_r2 -Atc "INSERT INTO core_meta.plugin_db_backup (id,tenant_id,plugin_key,schema_name,encryption,key_id,location_uri,backup_role_name,artifact_sha256,artifact_size_bytes,schema_fingerprint,taken_at,deadline_at,retention_until,status,created_by) VALUES (gen_random_uuid(),'a1a1a1a1-1111-4111-8111-a1a1a1a1a1a1','attendance','tenant_a1a1a1a_attendance','AGE_X25519','k','s3://x','r',repeat('a',64),1,'fp',now(),now(),now()+interval '1 day','VERIFIED','x');" 2>&1
echo "exit=$?"
