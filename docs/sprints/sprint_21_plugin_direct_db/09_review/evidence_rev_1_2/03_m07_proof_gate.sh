#!/usr/bin/env bash
# REV-S21-001 re-review 0.5 - M-07 independent runtime verification.
# Verifier simulation (HEAD/artifact/size/checksum/manifest/key/fingerprint) + gate token lifecycle.
# PostgreSQL 16.16 real; disposable DB s21_review_r3; roles s21r3_*.
set -u
DB=s21_review_r3
TENANT_A=a1a1a1a1-1111-4111-8111-a1a1a1a1a1a1
TENANT_B=b2b2b2b2-2222-4222-8222-b2b2b2b2b2b2
ATT_SCHEMA=tenant_a1a1a1a_attendance
GATE_SCHEMA=tenant_a1a1a1a_gate
PSQL_ADMIN() { docker exec openerp-postgres-primary psql -U openerp -d "$DB" -v ON_ERROR_STOP=1 -Atc "$1"; }
PSQL_AS() { docker exec -u postgres openerp-postgres-primary psql -U "$1" -d "$DB" -v ON_ERROR_STOP=1 "${@:2}"; }
section() { printf '\n===== %s =====\n' "$1"; }

# ---------------------------------------------------------------------------
# 0. Create real artifact + manifest inside the DB container, bind to valid rows.
# ---------------------------------------------------------------------------
section "0. Artifact + manifest for valid backups"
docker exec openerp-postgres-primary sh -c "mkdir -p /tmp/s21r3_store && dd if=/dev/zero of=/tmp/s21r3_store/artifact.dump bs=1024 count=4 status=none && printf '%s' '{\"format\":\"PG_DUMP_CUSTOM\",\"schema\":\"tenant_a1a1a1a_attendance\",\"test\":\"s21r3\"}' > /tmp/s21r3_store/manifest.json"
ART_SHA=$(docker exec openerp-postgres-primary sh -c "sha256sum /tmp/s21r3_store/artifact.dump | cut -d' ' -f1")
ART_SIZE=$(docker exec openerp-postgres-primary sh -c "stat -c '%s' /tmp/s21r3_store/artifact.dump")
MAN_SHA=$(docker exec openerp-postgres-primary sh -c "sha256sum /tmp/s21r3_store/manifest.json | cut -d' ' -f1")
echo "artifact_sha256=$ART_SHA size=$ART_SIZE manifest_sha256=$MAN_SHA"
PSQL_ADMIN "UPDATE core_meta.plugin_db_backup SET artifact_sha256='$ART_SHA', manifest_sha256='$MAN_SHA', artifact_size_bytes=$ART_SIZE WHERE id IN (
 'b3000000-0000-4000-8000-000000000001','b3000000-0000-4000-8000-000000000003','b3000000-0000-4000-8000-000000000004',
 'b3000000-0000-4000-8000-000000000005','b3000000-0000-4000-8000-000000000006','b3000000-0000-4000-8000-000000000007',
 'b3000000-0000-4000-8000-000000000008','b3000000-0000-4000-8000-000000000009','b3000000-0000-4000-8000-000000000010',
 'b3000000-0000-4000-8000-000000000011','b3000000-0000-4000-8000-000000000012');"
echo "valid_rows_bound=$(PSQL_ADMIN "select count(*) from core_meta.plugin_db_backup where artifact_sha256='$ART_SHA';")"
# Recreate the DDL gate schema if a previous run dropped it; keep owner-owned objects.
PSQL_ADMIN "CREATE SCHEMA IF NOT EXISTS $GATE_SCHEMA AUTHORIZATION s21r3_a_gate_owner; SET ROLE s21r3_a_gate_owner; CREATE TABLE IF NOT EXISTS $GATE_SCHEMA.plg_gate (id integer PRIMARY KEY, note text); RESET ROLE; INSERT INTO $GATE_SCHEMA.plg_gate SELECT 1,'gate-ddl-proof' WHERE NOT EXISTS (SELECT 1 FROM $GATE_SCHEMA.plg_gate WHERE id=1);" >/dev/null
PSQL_ADMIN "UPDATE core_meta.plugin_db_backup SET schema_fingerprint=core_meta.op_schema_fingerprint('$GATE_SCHEMA') WHERE id='b3000000-0000-4000-8000-000000000010';" >/dev/null
echo "gate_schema_reset=$(PSQL_ADMIN "select count(*) from pg_namespace where nspname='$GATE_SCHEMA';")"

# ---------------------------------------------------------------------------
# Verifier simulation: HEAD artifact/manifest + size + checksum + key + fingerprint.
# Storage is filesystem inside the container (file:// URI); PostgreSQL cannot
# access storage, so the Core verifier service simulation runs these checks
# before calling op_issue_backup_proof_attestation.
# ---------------------------------------------------------------------------
LAST_TOKEN=""
verify_and_issue() {
  local bid="$1" op="$2" ttl="${3:-300}"
  LAST_TOKEN=""
  local line status tenant plugin schema key loc sha size msha fp path mpath
  line=$(PSQL_ADMIN "SELECT status||'|'||tenant_id||'|'||plugin_key||'|'||schema_name||'|'||key_id||'|'||location_uri||'|'||artifact_sha256||'|'||artifact_size_bytes||'|'||coalesce(manifest_sha256,'')||'|'||schema_fingerprint FROM core_meta.plugin_db_backup WHERE id='$bid';")
  if [ -z "$line" ]; then echo "VERIFIER_FAIL reason=backup_not_found backup=$bid"; return 1; fi
  IFS='|' read -r status tenant plugin schema key loc sha size msha fp <<< "$line"
  echo "VERIFIER_INPUT backup=$bid status=$status schema=$schema key_id=$key location=$loc size=$size sha=$sha"
  if [ "$status" != "VERIFIED" ] && [ "$status" != "RESTORED" ]; then echo "VERIFIER_FAIL reason=status_$status"; return 1; fi
  case "$loc" in file://*) path="${loc#file://}";; *) echo "VERIFIER_FAIL reason=unsupported_scheme"; return 1;; esac
  local head
  head=$(docker exec openerp-postgres-primary sh -c "if [ -f '$path' ]; then stat -c '%s' '$path'; else echo MISSING; fi")
  if [ "$head" = "MISSING" ]; then echo "VERIFIER_FAIL reason=artifact_missing path=$path"; return 1; fi
  if [ "$head" != "$size" ]; then echo "VERIFIER_FAIL reason=size_mismatch expected=$size actual=$head"; return 1; fi
  local actual_sha
  actual_sha=$(docker exec openerp-postgres-primary sh -c "sha256sum '$path' | cut -d' ' -f1")
  if [ "$actual_sha" != "$sha" ]; then echo "VERIFIER_FAIL reason=checksum_mismatch expected=$sha actual=$actual_sha"; return 1; fi
  mpath="$(dirname "$path")/manifest.json"
  if [ -n "$msha" ]; then
    if ! docker exec openerp-postgres-primary sh -c "test -f '$mpath'"; then echo "VERIFIER_FAIL reason=manifest_missing path=$mpath"; return 1; fi
    local actual_msha
    actual_msha=$(docker exec openerp-postgres-primary sh -c "sha256sum '$mpath' | cut -d' ' -f1")
    if [ "$actual_msha" != "$msha" ]; then echo "VERIFIER_FAIL reason=manifest_checksum_mismatch"; return 1; fi
  fi
  local keyrow
  keyrow=$(PSQL_ADMIN "SELECT status||'|'||tenant_id||'|'||plugin_key FROM core_meta.plugin_db_backup_key WHERE key_id='$key';")
  if [ -z "$keyrow" ]; then echo "VERIFIER_FAIL reason=key_not_found key_id=$key"; return 1; fi
  local kstatus ktenant kplugin
  IFS='|' read -r kstatus ktenant kplugin <<< "$keyrow"
  if [ "$kstatus" != "ACTIVE" ] || [ "$ktenant" != "$tenant" ] || [ "$kplugin" != "$plugin" ]; then
    echo "VERIFIER_FAIL reason=key_not_active_or_wrong_scope key_id=$key status=$kstatus"; return 1
  fi
  local cur_fp
  cur_fp=$(PSQL_ADMIN "SELECT core_meta.op_schema_fingerprint('$schema');")
  if [ "$cur_fp" != "$fp" ]; then echo "VERIFIER_FAIL reason=fingerprint_mismatch row=$fp current=$cur_fp"; return 1; fi

  local token hash out rc
  token=$(docker exec openerp-postgres-primary sh -c "head -c 32 /dev/urandom | od -An -tx1 | tr -d ' \\n'")
  hash=$(printf '%s' "$token" | sha256sum | cut -d' ' -f1)
  out=$(docker exec -i -u postgres openerp-postgres-primary psql -U s21r3_app -d "$DB" -qAt -v ON_ERROR_STOP=1 <<SQL
BEGIN;
SET LOCAL ROLE s21r3_verifier;
SELECT core_meta.op_issue_backup_proof_attestation('$bid','$op','$hash','etag-s21r3','version-s21r3','STORAGE_HEAD_SHA256',now(),$ttl,'s21r3_verifier','trace-s21r3');
COMMIT;
SQL
)
  rc=$?
  if [ $rc -ne 0 ]; then echo "VERIFIER_FAIL reason=issue_function_failed output=$out"; return 1; fi
  LAST_TOKEN="$token"
  echo "ATTESTATION_ISSUED backup=$bid operation=$op token_hash=$hash"
  return 0
}

gate_call() { # role tenant plugin schema op token_sql
  local role="$1" tenant="$2" plugin="$3" schema="$4" op="$5" token_sql="$6"
  PSQL_AS "$role" -At -c "SELECT core_meta.op_assert_backup_proof('$tenant','$plugin','$schema','$op',$token_sql);" 2>&1
}
audit_denial() { # tenant plugin action error_code
  docker exec -i -u postgres openerp-postgres-primary psql -U s21r3_app -d "$DB" -qAt -v ON_ERROR_STOP=1 <<SQL
BEGIN;
SET LOCAL app.current_tenant_id='$1';
INSERT INTO core_meta.plugin_db_audit (tenant_id, plugin_key, action, actor, detail)
VALUES ('$1','$2','$3',current_user,jsonb_build_object('error','$4'));
COMMIT;
SQL
}

# ---------------------------------------------------------------------------
section "1. M07-01 fake VERIFIED row + 64-hex checksum + nonexistent key/location"
set +e
verify_and_issue 'b3000000-0000-4000-8000-000000000002' DROP_SCHEMA 2>&1
FAKE_RC=$?
set +e
echo "fake_verifier_rc=$FAKE_RC (non-zero expected)"
echo "fake_attestations=$(PSQL_ADMIN "select count(*) from core_meta.plugin_db_backup_attestation where backup_id='b3000000-0000-4000-8000-000000000002';")"
echo "-- gate with never-issued token:"
GATE_OUT=$(gate_call s21r3_app "$TENANT_A" attendance_fake "$ATT_SCHEMA" DROP_SCHEMA "'1111111111111111111111111111111111111111111111111111111111111111'")
echo "$GATE_OUT"
echo "$GATE_OUT" | grep -q 'PLUGIN_DB_BACKUP_PROOF_TOKEN_REQUIRED' && echo "gate_fake_result=TOKEN_REQUIRED" || echo "gate_fake_result=UNEXPECTED"
audit_denial "$TENANT_A" attendance_fake BACKUP_PROOF_DENIED BACKUP_PROOF_TOKEN_REQUIRED >/dev/null
echo "-- denial audit rows: $(PSQL_ADMIN "select count(*) from core_meta.plugin_db_audit where plugin_key='attendance_fake' and action='BACKUP_PROOF_DENIED';")"
echo "-- DDL blocked by fake proof: run gate + DROP SCHEMA gate in one transaction:"
set +e
docker exec -i -u postgres openerp-postgres-primary psql -U s21r3_provisioner -d "$DB" -qAt -v ON_ERROR_STOP=1 <<SQL 2>&1
BEGIN;
SET LOCAL ROLE s21r3_migrator;
SELECT core_meta.op_assert_backup_proof('$TENANT_A','attendance_fake','$ATT_SCHEMA','DROP_SCHEMA','1111111111111111111111111111111111111111111111111111111111111111');
SET LOCAL ROLE s21r3_a_gate_owner;
DROP SCHEMA tenant_a1a1a1a_gate CASCADE;
COMMIT;
SQL
FAKE_DDL_RC=$?
set +e
echo "fake_ddl_rc=$FAKE_DDL_RC (non-zero expected)"
echo "gate_schema_still_exists=$(PSQL_ADMIN "select count(*) from pg_namespace where nspname='$GATE_SCHEMA';")"
echo "-- verifier checksum failure (valid artifact/size, wrong checksum):"
PSQL_ADMIN "update core_meta.plugin_db_backup set artifact_sha256='deadbeef' where id='b3000000-0000-4000-8000-000000000003';" >/dev/null
set +e
verify_and_issue 'b3000000-0000-4000-8000-000000000003' DROP_SCHEMA 2>&1
echo "verifier_checksum_fail_rc=$? (non-zero expected)"
set +e
PSQL_ADMIN "update core_meta.plugin_db_backup set artifact_sha256='$ART_SHA' where id='b3000000-0000-4000-8000-000000000003';" >/dev/null
echo "-- verifier key failure (valid artifact, nonexistent key):"
PSQL_ADMIN "update core_meta.plugin_db_backup set key_id='s21r3-key-missing' where id='b3000000-0000-4000-8000-000000000006';" >/dev/null
set +e
verify_and_issue 'b3000000-0000-4000-8000-000000000006' DROP_SCHEMA 2>&1
echo "verifier_key_fail_rc=$? (non-zero expected)"
set +e
PSQL_ADMIN "update core_meta.plugin_db_backup set key_id='s21r3-key-attendance-v1' where id='b3000000-0000-4000-8000-000000000006';" >/dev/null

# ---------------------------------------------------------------------------
section "2. M07-10 valid token -> attestation -> gate -> DDL pass; M07-03 reused"
verify_and_issue 'b3000000-0000-4000-8000-000000000010' DROP_SCHEMA 2>&1
VALID_RC=$?
TOKEN10="$LAST_TOKEN"
echo "valid_verifier_rc=$VALID_RC token_present=$([ -n "$TOKEN10" ] && echo YES || echo NO)"
echo "-- valid token + DDL in one transaction (gate as migrator; DDL as gate owner):"
docker exec -i -u postgres openerp-postgres-primary psql -U s21r3_provisioner -d "$DB" -qAt -v ON_ERROR_STOP=1 <<SQL 2>&1
BEGIN;
SET LOCAL ROLE s21r3_migrator;
SELECT core_meta.op_assert_backup_proof('$TENANT_A','gate','$GATE_SCHEMA','DROP_SCHEMA','$TOKEN10');
SET LOCAL ROLE s21r3_a_gate_owner;
DROP SCHEMA tenant_a1a1a1a_gate CASCADE;
COMMIT;
SQL
VALID_DDL_RC=$?
echo "valid_gate_ddl_rc=$VALID_DDL_RC (0 expected)"
echo "gate_schema_after_valid=$(PSQL_ADMIN "select count(*) from pg_namespace where nspname='$GATE_SCHEMA';")"
echo "token_consumed=$(PSQL_ADMIN "select count(*) from core_meta.plugin_db_backup_attestation where token_hash='$(printf '%s' "$TOKEN10" | sha256sum | cut -d' ' -f1)' and consumed_at is not null;")"
echo "-- reuse same token:"
GATE_OUT=$(gate_call s21r3_app "$TENANT_A" gate "$GATE_SCHEMA" DROP_SCHEMA "'$TOKEN10'")
echo "$GATE_OUT"
echo "$GATE_OUT" | grep -q 'PLUGIN_DB_BACKUP_PROOF_TOKEN_CONSUMED' && echo "gate_reuse_result=TOKEN_CONSUMED" || echo "gate_reuse_result=UNEXPECTED"

# ---------------------------------------------------------------------------
section "3. M07-02 expired token"
verify_and_issue 'b3000000-0000-4000-8000-000000000009' DROP_SCHEMA 2>&1
TOKEN9="$LAST_TOKEN"
TH9=$(printf '%s' "$TOKEN9" | sha256sum | cut -d' ' -f1)
PSQL_ADMIN "UPDATE core_meta.plugin_db_backup_attestation SET issued_at = now() - interval '10 minutes', expires_at = now() - interval '5 minutes' WHERE token_hash='$TH9';" >/dev/null
GATE_OUT=$(gate_call s21r3_app "$TENANT_A" attendance "$ATT_SCHEMA" DROP_SCHEMA "'$TOKEN9'")
echo "$GATE_OUT"
echo "$GATE_OUT" | grep -q 'PLUGIN_DB_BACKUP_PROOF_TOKEN_EXPIRED' && echo "gate_expired_result=TOKEN_EXPIRED" || echo "gate_expired_result=UNEXPECTED"

# ---------------------------------------------------------------------------
section "4. M07-04 wrong tenant / plugin / schema / operation"
verify_and_issue 'b3000000-0000-4000-8000-000000000001' DROP_SCHEMA 2>&1
TOKEN1="$LAST_TOKEN"
for case in \
  "wrong_tenant|$TENANT_B|attendance|$ATT_SCHEMA|DROP_SCHEMA" \
  "wrong_plugin|$TENANT_A|catalog|$ATT_SCHEMA|DROP_SCHEMA" \
  "wrong_schema|$TENANT_A|attendance|tenant_b2b2b2b_employee|DROP_SCHEMA" \
  "wrong_operation|$TENANT_A|attendance|$ATT_SCHEMA|ALTER_SCHEMA"; do
  IFS='|' read -r label tenant plugin schema op <<< "$case"
  OUT=$(gate_call s21r3_app "$tenant" "$plugin" "$schema" "$op" "'$TOKEN1'")
  echo "$label: $OUT"
  echo "$OUT" | grep -q 'PLUGIN_DB_BACKUP_PROOF_TOKEN_MISMATCH' && echo "gate_${label}_result=TOKEN_MISMATCH" || echo "gate_${label}_result=UNEXPECTED"
done
echo "-- valid scope consumes token:"
gate_call s21r3_app "$TENANT_A" attendance "$ATT_SCHEMA" DROP_SCHEMA "'$TOKEN1'" | tail -1

# ---------------------------------------------------------------------------
section "5. M07-05 metadata mutation after token -> CHECKSUM_MISMATCH"
mutate_and_gate() { # backup_id field sql_value plugin
  local bid="$1" field="$2" val="$3" plugin="$4"
  verify_and_issue "$bid" DROP_SCHEMA 2>&1
  local tok="$LAST_TOKEN" th orig out
  th=$(printf '%s' "$tok" | sha256sum | cut -d' ' -f1)
  orig=$(PSQL_ADMIN "select $field from core_meta.plugin_db_backup where id='$bid';")
  PSQL_ADMIN "update core_meta.plugin_db_backup set $field=$val where id='$bid';" >/dev/null
  out=$(gate_call s21r3_app "$TENANT_A" "$plugin" "$ATT_SCHEMA" DROP_SCHEMA "'$tok'")
  echo "mutation_field=$field: $out"
  echo "$out" | grep -q 'PLUGIN_DB_BACKUP_PROOF_CHECKSUM_MISMATCH' && echo "gate_mutation_${field}_result=CHECKSUM_MISMATCH" || echo "gate_mutation_${field}_result=UNEXPECTED"
  # restore original value (quote text values)
  case "$orig" in
    ''|*[!0-9]*) PSQL_ADMIN "update core_meta.plugin_db_backup set $field='$orig' where id='$bid';" >/dev/null;;
    *) PSQL_ADMIN "update core_meta.plugin_db_backup set $field=$orig where id='$bid';" >/dev/null;;
  esac
}
mutate_and_gate 'b3000000-0000-4000-8000-000000000003' artifact_sha256 "repeat('9',64)" attendance
mutate_and_gate 'b3000000-0000-4000-8000-000000000004' artifact_size_bytes "$((ART_SIZE+1))" attendance
mutate_and_gate 'b3000000-0000-4000-8000-000000000005' location_uri "'file:///tmp/s21r3_store/other.dump'" attendance
mutate_and_gate 'b3000000-0000-4000-8000-000000000006' key_id "'s21r3-key-gate-v1'" attendance

# ---------------------------------------------------------------------------
section "6. M07-06 key revoke after token -> UNVERIFIABLE"
verify_and_issue 'b3000000-0000-4000-8000-000000000007' DROP_SCHEMA 2>&1
TOKEN7="$LAST_TOKEN"
PSQL_ADMIN "update core_meta.plugin_db_backup_key set status='REVOKED', retired_at=now() where key_id='s21r3-key-attendance-v1';" >/dev/null
OUT=$(gate_call s21r3_app "$TENANT_A" attendance "$ATT_SCHEMA" DROP_SCHEMA "'$TOKEN7'")
echo "$OUT"
echo "$OUT" | grep -q 'PLUGIN_DB_BACKUP_PROOF_UNVERIFIABLE' && echo "gate_key_revoke_result=UNVERIFIABLE" || echo "gate_key_revoke_result=UNEXPECTED"
PSQL_ADMIN "update core_meta.plugin_db_backup_key set status='ACTIVE', retired_at=null where key_id='s21r3-key-attendance-v1';" >/dev/null
echo "key_restored_active=$(PSQL_ADMIN "select count(*) from core_meta.plugin_db_backup_key where key_id='s21r3-key-attendance-v1' and status='ACTIVE';")"

# ---------------------------------------------------------------------------
section "7. M07-07 schema fingerprint change after token -> MISMATCH"
verify_and_issue 'b3000000-0000-4000-8000-000000000008' DROP_SCHEMA 2>&1
TOKEN8="$LAST_TOKEN"
FP_BEFORE=$(PSQL_ADMIN "select core_meta.op_schema_fingerprint('$ATT_SCHEMA');")
PSQL_ADMIN "alter table $ATT_SCHEMA.plg_attendance_records add column s21r3_tmp integer;" >/dev/null
FP_AFTER=$(PSQL_ADMIN "select core_meta.op_schema_fingerprint('$ATT_SCHEMA');")
echo "fingerprint_before=$FP_BEFORE fingerprint_after_alter=$FP_AFTER changed=$([ "$FP_BEFORE" != "$FP_AFTER" ] && echo YES || echo NO)"
OUT=$(gate_call s21r3_app "$TENANT_A" attendance "$ATT_SCHEMA" DROP_SCHEMA "'$TOKEN8'")
echo "$OUT"
echo "$OUT" | grep -q 'PLUGIN_DB_BACKUP_PROOF_MISMATCH' && echo "gate_fingerprint_result=MISMATCH" || echo "gate_fingerprint_result=UNEXPECTED"
PSQL_ADMIN "alter table $ATT_SCHEMA.plg_attendance_records drop column s21r3_tmp;" >/dev/null
FP_RESTORED=$(PSQL_ADMIN "select core_meta.op_schema_fingerprint('$ATT_SCHEMA');")
echo "fingerprint_restored_eq_before=$([ "$FP_RESTORED" = "$FP_BEFORE" ] && echo YES || echo NO)"

# ---------------------------------------------------------------------------
section "8. Stale / retention / artifact deleted after token (residual)"
set +e
verify_and_issue 'b3000000-0000-4000-8000-000000000011' DROP_SCHEMA 2>&1
echo "stale_verifier_rc=$? (non-zero expected: issue function STALE)"
set +e
verify_and_issue 'b3000000-0000-4000-8000-000000000012' DROP_SCHEMA 2>&1
echo "retention_verifier_rc=$? (non-zero expected: issue function EXPIRED)"
verify_and_issue 'b3000000-0000-4000-8000-000000000001' DROP_SCHEMA >/dev/null 2>&1
TOKEN_DEL="$LAST_TOKEN"
docker exec openerp-postgres-primary sh -c "mv /tmp/s21r3_store/artifact.dump /tmp/s21r3_store/artifact.dump.bak"
OUT=$(gate_call s21r3_app "$TENANT_A" attendance "$ATT_SCHEMA" DROP_SCHEMA "'$TOKEN_DEL'")
echo "gate_after_artifact_deleted: $OUT"
echo "$OUT" | grep -q '^b3000000' && echo "gate_artifact_deleted_result=PASS_RESIDUAL_WITHIN_TTL" || echo "gate_artifact_deleted_result=BLOCKED"
docker exec openerp-postgres-primary sh -c "mv /tmp/s21r3_store/artifact.dump.bak /tmp/s21r3_store/artifact.dump"

# ---------------------------------------------------------------------------
section "9. M07-08 plugin role cannot read/write attestation/key or execute gate"
PSQL_AS s21r3_pdb_a_emp_g1 -c "select count(*) from core_meta.plugin_db_backup_attestation;" 2>&1; echo "plugin_read_attestation_rc=$?"
PSQL_AS s21r3_pdb_a_emp_g1 -c "select count(*) from core_meta.plugin_db_backup_key;" 2>&1; echo "plugin_read_key_rc=$?"
PSQL_AS s21r3_pdb_a_emp_g1 -c "insert into core_meta.plugin_db_backup_attestation (token_hash) values ('x');" 2>&1; echo "plugin_insert_attestation_rc=$?"
PSQL_AS s21r3_pdb_a_emp_g1 -c "select core_meta.op_assert_backup_proof('$TENANT_A','attendance','$ATT_SCHEMA','DROP_SCHEMA','x');" 2>&1; echo "plugin_execute_gate_rc=$?"
echo "plugin_attestation_rows_for_tenant=$(PSQL_ADMIN "select count(*) from core_meta.plugin_db_backup_attestation where tenant_id='$TENANT_A';")"

# ---------------------------------------------------------------------------
section "10. Audit: attested rows, denial audit, append-only"
echo "attested_audit_rows=$(PSQL_ADMIN "select count(*) from core_meta.plugin_db_audit where action='BACKUP_PROOF_ATTESTED';")"
audit_denial "$TENANT_A" attendance BACKUP_PROOF_DENIED BACKUP_PROOF_TOKEN_EXPIRED >/dev/null
echo "denied_audit_rows=$(PSQL_ADMIN "select count(*) from core_meta.plugin_db_audit where action='BACKUP_PROOF_DENIED';")"
PSQL_AS s21r3_app -c "update core_meta.plugin_db_audit set actor='x' where action='BACKUP_PROOF_ATTESTED';" 2>&1; echo "audit_update_rc=$?"
PSQL_AS s21r3_app -c "delete from core_meta.plugin_db_audit where action='BACKUP_PROOF_ATTESTED';" 2>&1; echo "audit_delete_rc=$?"

# ---------------------------------------------------------------------------
section "11. Summary"
echo "M07_FAKE_RC=$FAKE_RC"
echo "M07_FAKE_DDL_RC=$FAKE_DDL_RC"
echo "M07_VALID_RC=$VALID_RC"
echo "M07_VALID_DDL_RC=$VALID_DDL_RC"
echo "M07_TOKENS_ISSUED=$(PSQL_ADMIN "select count(*) from core_meta.plugin_db_backup_attestation;")"
echo "M07_TOKENS_CONSUMED=$(PSQL_ADMIN "select count(*) from core_meta.plugin_db_backup_attestation where consumed_at is not null;")"
