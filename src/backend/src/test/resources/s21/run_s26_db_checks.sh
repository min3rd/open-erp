#!/usr/bin/env bash
# =====================================================================
# Sprint 21 — S-26 audit action verification on the REAL PostgreSQL 16.16
# container (openerp-postgres-primary).
#
#   * applies the DBA prerequisite bootstrap (idempotent);
#   * creates the disposable database s21_dev_s26 (never openerp_dev /
#     openerp_test) and disposable roles s21s26_*;
#   * applies the baseline fixture, V10.0.0 and the real V11.0.0 twice
#     (second run Flyway-style in a single transaction) to prove the S-26
#     migration is idempotent;
#   * runs 02_s26_audit_action.sql: varchar(64), 3 new actions (41-char
#     _REPROVISION_SKIPPED), unknown action rejected by CHECK, append-only
#     for app/migrator/verifier, migration grants vs harness replica roles;
#   * drops the database and the s21s26_* roles afterwards.
# =====================================================================
set -euo pipefail

SCRIPT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
REPO_ROOT="$(cd "${SCRIPT_DIR}/../../../../../.." && pwd)"
DB="s21_dev_s26"
CONTAINER="openerp-postgres-primary"
LOG_DIR="${REPO_ROOT}/logs/sprint21-dev"
LOG_FILE="${LOG_DIR}/s26-a.log"
RESULT="FAIL"

mkdir -p "${LOG_DIR}"
exec > >(tee -a "${LOG_FILE}") 2>&1

psql_db() { # psql_db <database> [extra args...]
    local database="$1"
    shift
    docker exec -i "${CONTAINER}" psql -U openerp -d "${database}" -v ON_ERROR_STOP=1 "$@"
}

run_file() { # run_file <database> <sql-file> — autocommit statements
    local database="$1"
    local file="$2"
    echo "--- apply $(basename "${file}") -> ${database}"
    psql_db "${database}" -f - < "${file}"
}

run_file_tx() { # run_file_tx <database> <sql-file> — Flyway-style single transaction
    local database="$1"
    local file="$2"
    echo "--- apply (single transaction, Flyway-style) $(basename "${file}") -> ${database}"
    psql_db "${database}" -1 -f - < "${file}"
}

cleanup() {
    set +e
    echo "--- cleanup: drop database ${DB} and s21s26_* roles"
    psql_db postgres -c "DROP DATABASE IF EXISTS ${DB} WITH (FORCE);" >/dev/null 2>&1
    psql_db postgres -c "DROP ROLE IF EXISTS s21s26_app, s21s26_migrator, s21s26_verifier;" >/dev/null 2>&1
    echo "leftover_db=$(psql_db postgres -Atc "SELECT count(*) FROM pg_database WHERE datname = '${DB}';" 2>/dev/null)"
    echo "leftover_role=$(psql_db postgres -Atc "SELECT count(*) FROM pg_roles WHERE rolname LIKE 's21s26_%';" 2>/dev/null)"
    echo "S26_CLEANUP_DONE"
    echo "S26_RESULT=${RESULT}"
}
trap cleanup EXIT

echo "=============================================================="
echo "Sprint 21 — S-26 audit action checks"
echo "repo=${REPO_ROOT}"
echo "container=${CONTAINER} db=${DB}"
echo "postgres=$(docker exec "${CONTAINER}" psql -U openerp -d postgres -Atc 'show server_version')"
echo "=============================================================="

# 1. DBA prerequisite roles (idempotent; openerp_* already exist on this host)
run_file postgres "${REPO_ROOT}/docker/postgres/init/04-create-plugin-db-roles.sql"

# 2. Disposable database and database-level least privilege
psql_db postgres -c "DROP DATABASE IF EXISTS ${DB} WITH (FORCE);"
psql_db postgres -c "CREATE DATABASE ${DB} OWNER openerp;"
psql_db postgres -c "REVOKE CREATE, CONNECT ON DATABASE ${DB} FROM PUBLIC;"
psql_db postgres -c "GRANT CONNECT ON DATABASE ${DB} TO openerp, openerp_app, openerp_provisioner;"

# 3. Disposable S-26 test roles (production-equivalent grants are applied by
#    02_s26_audit_action.sql; roles stay NOLOGIN like the control roles)
psql_db postgres -c "DROP ROLE IF EXISTS s21s26_app, s21s26_migrator, s21s26_verifier;"
psql_db postgres -c "CREATE ROLE s21s26_app NOLOGIN NOSUPERUSER NOBYPASSRLS NOCREATEDB NOCREATEROLE;"
psql_db postgres -c "CREATE ROLE s21s26_migrator NOLOGIN NOSUPERUSER NOBYPASSRLS NOCREATEDB NOCREATEROLE;"
psql_db postgres -c "CREATE ROLE s21s26_verifier NOLOGIN NOSUPERUSER NOBYPASSRLS NOCREATEDB NOCREATEROLE;"

# 4. Baseline fixture + real V10.0.0 + pre-0.8 audit shape, then the real
#    V11.0.0 (first run) must upgrade varchar(40) -> varchar(64) and add the
#    3 contract-view actions
run_file "${DB}" "${SCRIPT_DIR}/00_fixture_baseline.sql"
run_file "${DB}" "${REPO_ROOT}/src/backend/src/main/resources/db/migration/V10.0.0__core_rls_tenant_isolation.sql"
run_file "${DB}" "${SCRIPT_DIR}/00b_pre_s26_audit_table.sql"
PRE_LEN="$(psql_db "${DB}" -Atc "
    SELECT character_maximum_length
      FROM information_schema.columns
     WHERE table_schema = 'core_meta' AND table_name = 'plugin_db_audit'
       AND column_name = 'action';")"
echo "pre_s26_action_type_len=${PRE_LEN}"
if [ "${PRE_LEN}" != "40" ]; then
    echo "S26_PRE_0_8_SHAPE_FAIL: expected 40, got ${PRE_LEN}"
    exit 1
fi
run_file "${DB}" "${REPO_ROOT}/src/backend/src/main/resources/db/migration/V11.0.0__plugin_direct_db_control_plane.sql"
echo "-- s26 migration run 1 rc=0"

# 5. Idempotency: re-apply V11.0.0 in one transaction on the migrated schema
run_file_tx "${DB}" "${REPO_ROOT}/src/backend/src/main/resources/db/migration/V11.0.0__plugin_direct_db_control_plane.sql"
echo "-- s26 migration run 2 rc=0"

# 6. S-26 assertions: action width, CHECK, inserts, append-only, grants
run_file "${DB}" "${SCRIPT_DIR}/02_s26_audit_action.sql"

RESULT="PASS"
echo "S26_DB_CHECKS=PASS"
