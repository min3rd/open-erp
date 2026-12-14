#!/usr/bin/env bash
# =====================================================================
# Sprint 21 Package A — TASK-601/TASK-620 disposable database checks.
#
# Runs on the REAL PostgreSQL 16.16 container openerp-postgres-primary:
#   * applies docker/postgres/init/04-create-plugin-db-roles.sql;
#   * creates the disposable database openerp_test_s21;
#   * applies the baseline fixture, the real V10.0.0 RLS migration, then the
#     new V11.0.0 / V11.0.1 migrations and the verification SQL;
#   * checks provisioner login/chain, NOLOGIN roles, CREATE DATABASE denial;
#   * drops the database and all s21a_* roles afterwards.
#
# Never uses or writes openerp_dev/openerp_test.
# =====================================================================
set -euo pipefail

SCRIPT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
REPO_ROOT="$(cd "${SCRIPT_DIR}/../../../../../.." && pwd)"
DB="openerp_test_s21"
CONTAINER="openerp-postgres-primary"
LOG_DIR="${REPO_ROOT}/logs/sprint21-dev"
LOG_FILE="${LOG_DIR}/wave1-a.log"
PROVISIONER_PW="$(openssl rand -hex 24 2>/dev/null || date +%s%N)"
RESULT="FAIL"

mkdir -p "${LOG_DIR}"
exec > >(tee -a "${LOG_FILE}") 2>&1

psql_db() { # psql_db <database> [extra args...]
    local database="$1"
    shift
    docker exec -i "${CONTAINER}" psql -U openerp -d "${database}" -v ON_ERROR_STOP=1 "$@"
}

run_file() { # run_file <database> <sql-file>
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

expect_fail() { # expect_fail <label> <command...>
    local label="$1"
    shift
    local out status
    set +e
    out="$("$@" 2>&1)"
    status=$?
    set -e
    if [ "${status}" -eq 0 ]; then
        echo "S21A_EXPECTED_FAIL_BUT_PASSED: ${label}"
        echo "${out}"
        exit 1
    fi
    echo "EXPECTED_DENIED_OK: ${label} (rc=${status})"
    echo "${out}" | tail -n 3
}

cleanup() {
    set +e
    echo "--- cleanup: reset provisioner password, drop DB and s21a_* roles"
    psql_db postgres -c "ALTER ROLE openerp_provisioner PASSWORD NULL;" >/dev/null 2>&1
    psql_db postgres -c "DROP DATABASE IF EXISTS ${DB} WITH (FORCE);" >/dev/null 2>&1
    psql_db postgres -c "DROP ROLE IF EXISTS s21a_pdb_a, s21a_pdb_b, s21a_reader_a, s21a_reader_b, s21a_emp_app, s21a_emp_backup, s21a_control_probe, s21a_emp_owner;" >/dev/null 2>&1
    echo "S21A_CLEANUP_DONE"
    echo "WAVE1_RESULT=${RESULT}"
}
trap cleanup EXIT

echo "=============================================================="
echo "Sprint 21 Package A — Wave 1 DB checks"
echo "repo=${REPO_ROOT}"
echo "container=${CONTAINER} db=${DB}"
echo "postgres=$(docker exec "${CONTAINER}" psql -U openerp -d postgres -Atc 'show server_version')"
echo "=============================================================="

# 1. DBA prerequisite / role bootstrap (idempotent)
run_file postgres "${REPO_ROOT}/docker/postgres/init/04-create-plugin-db-roles.sql"

# 2. Disposable database + database-level least privilege
psql_db postgres -c "DROP DATABASE IF EXISTS ${DB} WITH (FORCE);"
psql_db postgres -c "CREATE DATABASE ${DB} OWNER openerp;"
psql_db postgres -c "REVOKE CREATE, CONNECT ON DATABASE ${DB} FROM PUBLIC;"
psql_db postgres -c "GRANT CONNECT ON DATABASE ${DB} TO openerp, openerp_app, openerp_provisioner;"

# 3. Baseline fixture + real V10.0.0 RLS + V11 migrations
run_file "${DB}" "${SCRIPT_DIR}/00_fixture_baseline.sql"
run_file "${DB}" "${REPO_ROOT}/src/backend/src/main/resources/db/migration/V10.0.0__core_rls_tenant_isolation.sql"
run_file "${DB}" "${REPO_ROOT}/src/backend/src/main/resources/db/migration/V11.0.0__plugin_direct_db_control_plane.sql"
run_file "${DB}" "${REPO_ROOT}/src/backend/src/main/resources/db/migration/V11.0.1__plugin_data_access_mode.sql"
# Idempotency + Flyway transaction: re-apply both migrations in a single
# transaction on the already-migrated schema (Flyway runs PostgreSQL
# migrations transactionally).
run_file_tx "${DB}" "${REPO_ROOT}/src/backend/src/main/resources/db/migration/V11.0.0__plugin_direct_db_control_plane.sql"
run_file_tx "${DB}" "${REPO_ROOT}/src/backend/src/main/resources/db/migration/V11.0.1__plugin_data_access_mode.sql"

# 4. SQL assertions (RLS, audit sequence/policy, functions, roles, mode)
run_file "${DB}" "${SCRIPT_DIR}/01_migration_verification.sql"

# 5. Provisioner login + migration chain (real host/scram connection)
echo "--- provisioner login and chain"
psql_db postgres -c "ALTER ROLE openerp_provisioner PASSWORD '${PROVISIONER_PW}';"
PROVISIONER_OUT="$(docker exec -e PGPASSWORD="${PROVISIONER_PW}" -i "${CONTAINER}" \
    psql -h 127.0.0.1 -U openerp_provisioner -d "${DB}" -v ON_ERROR_STOP=1 -Atc \
    "SELECT current_user || '|' || current_setting('search_path');")"
echo "provisioner_identity=${PROVISIONER_OUT}"
if [ "${PROVISIONER_OUT}" != "openerp_provisioner|pg_catalog" ]; then
    echo "S21A13_PROVISIONER_LOGIN_FAIL"
    exit 1
fi

docker exec -e PGPASSWORD="${PROVISIONER_PW}" -i "${CONTAINER}" \
    psql -h 127.0.0.1 -U openerp_provisioner -d "${DB}" -v ON_ERROR_STOP=1 <<'SQL'
BEGIN;
SET LOCAL ROLE openerp_migrator;
SET LOCAL ROLE s21a_emp_owner;
CREATE TABLE IF NOT EXISTS tenant_a1a1a1a_attendance.s21a_chain_probe (id integer);
RESET ROLE;
COMMIT;
BEGIN;
SET LOCAL ROLE openerp_migrator;
INSERT INTO core_meta.plugin_db_audit
    (tenant_id, plugin_key, action, actor, trace_id)
VALUES
    ('a1a1a1a1-1111-4111-8111-a1a1a1a1a1a1', 'attendance',
     'MIGRATION_ROLE_USED', 'openerp_provisioner', 's21a-chain');
RESET ROLE;
COMMIT;
SQL

CHAIN_CHECK="$(psql_db "${DB}" -Atc "
    SELECT relowner::regrole::text
      FROM pg_class c
      JOIN pg_namespace n ON n.oid = c.relnamespace
     WHERE n.nspname = 'tenant_a1a1a1a_attendance'
       AND c.relname = 's21a_chain_probe';")"
echo "chain_table_owner=${CHAIN_CHECK}"
if [ "${CHAIN_CHECK}" != "s21a_emp_owner" ]; then
    echo "S21A13_PROVISIONER_CHAIN_OWNER_FAIL"
    exit 1
fi
AUDIT_CHECK="$(psql_db "${DB}" -Atc "
    SELECT count(*) FROM core_meta.plugin_db_audit
     WHERE action = 'MIGRATION_ROLE_USED' AND actor = 'openerp_provisioner';")"
echo "chain_audit_rows=${AUDIT_CHECK}"
if [ "${AUDIT_CHECK}" -lt 1 ]; then
    echo "S21A13_PROVISIONER_AUDIT_FAIL"
    exit 1
fi
echo "S21A13_PROVISIONER_LOGIN_CHAIN=PASS"

# 6. NOLOGIN control roles cannot authenticate (local socket, FATAL check)
expect_fail "openerp_migrator login" \
    docker exec -i "${CONTAINER}" psql -U openerp_migrator -d "${DB}" -c "SELECT 1;"
expect_fail "openerp_meta login" \
    docker exec -i "${CONTAINER}" psql -U openerp_meta -d "${DB}" -c "SELECT 1;"
expect_fail "openerp_control login" \
    docker exec -i "${CONTAINER}" psql -U openerp_control -d "${DB}" -c "SELECT 1;"
expect_fail "openerp_verifier login" \
    docker exec -i "${CONTAINER}" psql -U openerp_verifier -d "${DB}" -c "SELECT 1;"
echo "S21A14_NOLOGIN_ROLES=PASS"

# 7. Plugin role cannot create schema/database; cannot SET ROLE control chain
expect_fail "plugin CREATE SCHEMA" \
    docker exec -i "${CONTAINER}" psql -U openerp -d "${DB}" -c \
    "SET ROLE s21a_pdb_a; CREATE SCHEMA s21a_hack_schema;"
expect_fail "plugin CREATE DATABASE" \
    docker exec -i "${CONTAINER}" psql -U openerp -d "${DB}" \
    -c "SET ROLE s21a_pdb_a;" -c "CREATE DATABASE s21a_hack_db;"
expect_fail "provisioner SET ROLE openerp_control" \
    docker exec -e PGPASSWORD="${PROVISIONER_PW}" -i "${CONTAINER}" \
    psql -h 127.0.0.1 -U openerp_provisioner -d "${DB}" -c \
    "SET ROLE openerp_control;"
expect_fail "app CREATE ROLE" \
    docker exec -i "${CONTAINER}" psql -U openerp_app -d "${DB}" -c \
    "CREATE ROLE s21a_hack_role NOLOGIN;"
echo "S21A15_DDL_AND_ROLE_DENIAL=PASS"

# 8. Database ACL: PUBLIC has no CREATE/CONNECT
ACL_OUT="$(psql_db "${DB}" -Atc "
    SELECT coalesce(array_to_string(datacl, ','), '<default>')
      FROM pg_database WHERE datname = current_database();")"
echo "database_acl=${ACL_OUT}"
if [ "${ACL_OUT}" = "<default>" ] || echo "${ACL_OUT}" | grep -Eq '(^|,)=[^/]*[cC][^/]*/'; then
    echo "S21A16_PUBLIC_DATABASE_ACL_FAIL"
    exit 1
fi
echo "S21A16_PUBLIC_DATABASE_ACL=PASS"

RESULT="PASS"
echo "S21A99_WAVE1_DB_CHECKS=PASS"
