#!/usr/bin/env bash
# REV-S21-001 1.3 - M-07 proof-gate regression on baseline docs 0.6/0.7.
# Reuses the reviewer's 1.2 harness (same M-07 design; 0.6/0.7 did not redesign M-07)
# with prefix translated s21r3_ -> s21r4_ and DB s21_review_r3 -> s21_review_r4.
# PostgreSQL 16.16 real; disposable DB/roles; no openerp_dev/openerp_test writes.
set -u
C=openerp-postgres-primary
E="D:/Projects/open-erp/docs/sprints/sprint_21_plugin_direct_db/09_review"
DB=s21_review_r4

sed -e 's/s21_review_r3/s21_review_r4/g' -e 's/s21r3_/s21r4_/g' -e 's/s21r3-/s21r4-/g' -e 's/pol_r3_/pol_r4_/g' \
  "$E/evidence_rev_1_2/01_setup.sql" > /tmp/s21r4_setup.sql
sed -e 's/s21_review_r3/s21_review_r4/g' -e 's/s21r3_/s21r4_/g' -e 's/s21r3-/s21r4-/g' -e 's/pol_r3_/pol_r4_/g' \
  "$E/evidence_rev_1_2/03_m07_proof_gate.sh" > /tmp/s21r4_m07_proof_gate.sh

echo "===== 0. Reset disposable DB/roles ====="
for attempt in 1 2 3; do
  docker exec "$C" psql -U openerp -d postgres -v ON_ERROR_STOP=1 -Atc "DROP DATABASE IF EXISTS $DB WITH (FORCE);" >/dev/null 2>&1 || true
  for r in $(docker exec "$C" psql -U openerp -d postgres -Atc "select rolname from pg_roles where rolname like 's21r4_%' order by 1;"); do
    docker exec "$C" psql -U openerp -d postgres -Atc "DROP ROLE IF EXISTS $r;" >/dev/null 2>&1 || true
  done
  remaining=$(docker exec "$C" psql -U openerp -d postgres -Atc "select count(*) from pg_roles where rolname like 's21r4_%';")
  [ "$remaining" = "0" ] && break
done
echo "roles_remaining=$(docker exec "$C" psql -U openerp -d postgres -Atc "select count(*) from pg_roles where rolname like 's21r4_%';")"
docker exec "$C" psql -U openerp -d postgres -v ON_ERROR_STOP=1 -Atc "CREATE DATABASE $DB OWNER openerp;" >/dev/null
echo "db_created=YES"

echo "===== 1. Apply baseline setup (DES-DB 0.5 concretization translated to r4 prefix) ====="
docker exec -i "$C" psql -U openerp -d "$DB" -v ON_ERROR_STOP=1 < /tmp/s21r4_setup.sql
SETUP_RC=$?
echo "setup_rc=$SETUP_RC"

echo "===== 2. Run M-07 proof-gate matrix ====="
bash /tmp/s21r4_m07_proof_gate.sh
M07_RC=$?
echo "m07_matrix_rc=$M07_RC"

echo "===== 3. Summary ====="
echo "SETUP_RC=$SETUP_RC"
echo "M07_MATRIX_RC=$M07_RC"
