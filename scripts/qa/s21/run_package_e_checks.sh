#!/usr/bin/env bash
# =====================================================================
# Sprint 21 / Package E (TASK-602/603/604) — disposable database checks.
#
# Runs on the REAL PostgreSQL 16.16 container openerp-postgres-primary:
#   * creates a disposable database and applies the Sprint 21 baseline
#     fixture, the real V10.0.0 RLS migration and V11.0.0/V11.0.1/V11.0.2;
#   * verifies core_read views (session_user filter, security_barrier,
#     reader grants, no Core base-table access);
#   * provisions one contract view exactly as
#     PluginDbContractViewService does (owner openerp_meta, consumer
#     <schema>_app) and checks cross-tenant/revoke/DDL denial;
#   * verifies audit action widening (S-26), append-only behaviour and the
#     platform secret/key/attestation boundary.
#
# Java-level service/JUnit coverage lives in
# src/backend/src/test/java/.../plugin/db/view and .../plugin/db/security.
# Never uses or writes openerp_dev/openerp_test.
# =====================================================================
set -euo pipefail

SCRIPT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
REPO_ROOT="$(cd "${SCRIPT_DIR}/../../.." && pwd)"
DB="openerp_test_s21e"
CONTAINER="openerp-postgres-primary"
LOG_DIR="${REPO_ROOT}/logs/sprint21-dev"
LOG_FILE="${LOG_DIR}/package-e-db.log"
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

run_file_tx() { # run_file_tx <database> <sql-file>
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
        echo "S21E_EXPECTED_DENIED_BUT_ALLOWED: ${label}"
        echo "${out}"
        exit 1
    fi
    echo "EXPECTED_DENIED_OK: ${label} (rc=${status})"
    echo "${out}" | tail -n 2
}

cleanup() {
    set +e
    echo "--- cleanup: drop disposable database and s21e_* roles"
    psql_db postgres -c "DROP DATABASE IF EXISTS ${DB} WITH (FORCE);" >/dev/null 2>&1
    psql_db postgres -c "REVOKE CONNECT ON DATABASE ${DB} FROM s21e_pdb_login;" >/dev/null 2>&1
    psql_db postgres -c "DROP ROLE IF EXISTS s21e_pdb_login, s21e_pdb_a, s21e_pdb_a2, s21e_pdb_b;" >/dev/null 2>&1
    psql_db postgres -c "DROP ROLE IF EXISTS tenant_aaaaaaaa_reader, tenant_bbbbbbbb_reader;" >/dev/null 2>&1
    psql_db postgres -c "DROP ROLE IF EXISTS tenant_aaaaaaaa_employee_owner, tenant_aaaaaaaa_employee_app;" >/dev/null 2>&1
    psql_db postgres -c "DROP ROLE IF EXISTS tenant_aaaaaaaa_attendance_owner, tenant_aaaaaaaa_attendance_app;" >/dev/null 2>&1
    psql_db postgres -c "DROP ROLE IF EXISTS tenant_bbbbbbbb_employee_owner, tenant_bbbbbbbb_employee_app;" >/dev/null 2>&1
    psql_db postgres -c "DROP ROLE IF EXISTS tenant_bbbbbbbb_attendance_owner, tenant_bbbbbbbb_attendance_app;" >/dev/null 2>&1
    psql_db postgres -c "DROP ROLE IF EXISTS tenant_aaaaaaaa_employee_backup, tenant_aaaaaaaa_attendance_backup;" >/dev/null 2>&1
    psql_db postgres -c "DROP ROLE IF EXISTS tenant_bbbbbbbb_employee_backup, tenant_bbbbbbbb_attendance_backup;" >/dev/null 2>&1
    echo "S21E_CLEANUP_DONE"
    echo "PACKAGE_E_RESULT=${RESULT}"
}
trap cleanup EXIT

echo "=============================================================="
echo "Sprint 21 Package E — views/security/audit DB checks"
echo "repo=${REPO_ROOT}"
echo "container=${CONTAINER} db=${DB}"
echo "postgres=$(docker exec "${CONTAINER}" psql -U openerp -d postgres -Atc 'show server_version')"
echo "=============================================================="

# 1. DBA prerequisite / role bootstrap (idempotent)
run_file postgres "${REPO_ROOT}/docker/postgres/init/04-create-plugin-db-roles.sql"

# 2. Disposable database
psql_db postgres -c "DROP DATABASE IF EXISTS ${DB} WITH (FORCE);"
psql_db postgres -c "CREATE DATABASE ${DB} OWNER openerp;"
psql_db postgres -c "REVOKE CREATE, CONNECT ON DATABASE ${DB} FROM PUBLIC;"
psql_db postgres -c "GRANT CONNECT ON DATABASE ${DB} TO openerp, openerp_app, openerp_provisioner;"

# 3. Baseline + real V10.0.0 + V11 migrations
run_file "${DB}" "${REPO_ROOT}/src/backend/src/test/resources/s21/00_fixture_baseline.sql"
run_file "${DB}" "${REPO_ROOT}/src/backend/src/main/resources/db/migration/V10.0.0__core_rls_tenant_isolation.sql"
run_file "${DB}" "${REPO_ROOT}/src/backend/src/main/resources/db/migration/V11.0.0__plugin_direct_db_control_plane.sql"
run_file "${DB}" "${REPO_ROOT}/src/backend/src/main/resources/db/migration/V11.0.1__plugin_data_access_mode.sql"
run_file "${DB}" "${REPO_ROOT}/src/backend/src/main/resources/db/migration/V11.0.2__plugin_core_read_contract_views.sql"
# Idempotency: re-apply V11.0.2 in a single transaction.
run_file_tx "${DB}" "${REPO_ROOT}/src/backend/src/main/resources/db/migration/V11.0.2__plugin_core_read_contract_views.sql"

# 4. SQL assertions (views, contract, audit, platform boundary)
run_file "${DB}" "${SCRIPT_DIR}/verify_views_security.sql"

# 5. Set-role / session-auth denial checks from real roles
echo "--- role/session denial checks"
LOGIN_PW="$(openssl rand -hex 16 2>/dev/null || date +%s%N)"
psql_db "${DB}" -c "CREATE ROLE s21e_pdb_login LOGIN PASSWORD '${LOGIN_PW}' NOSUPERUSER NOBYPASSRLS NOCREATEDB NOCREATEROLE;"
psql_db "${DB}" -c "GRANT CONNECT ON DATABASE ${DB} TO s21e_pdb_login;"
psql_db "${DB}" <<'SQL'
DO $$
BEGIN
    IF has_schema_privilege('tenant_aaaaaaaa_reader', 'tenant_aaaaaaaa_employee', 'USAGE') THEN
        RAISE EXCEPTION 'S21E_READER_HAS_PRODUCER_USAGE';
    END IF;
    IF has_table_privilege('tenant_aaaaaaaa_reader',
                           'tenant_aaaaaaaa_employee.plg_employee_profiles', 'SELECT') THEN
        RAISE EXCEPTION 'S21E_READER_HAS_BASE_TABLE';
    END IF;
    IF has_table_privilege('s21e_pdb_a', 'public.core_user_scope', 'SELECT') THEN
        RAISE EXCEPTION 'S21E_PLUGIN_HAS_CORE_BASE_TABLE';
    END IF;
    IF has_schema_privilege('s21e_pdb_a', 'tenant_aaaaaaaa_employee', 'CREATE') THEN
        RAISE EXCEPTION 'S21E_PLUGIN_HAS_CREATE';
    END IF;
END
$$;
SQL

expect_fail "plugin DDL in producer schema" \
    docker exec -i "${CONTAINER}" psql -U openerp -d "${DB}" -c \
    "SET SESSION AUTHORIZATION s21e_pdb_a; CREATE TABLE tenant_aaaaaaaa_employee.hack (id int);"
expect_fail "plugin SET ROLE other tenant reader" \
    docker exec -i "${CONTAINER}" psql -U openerp -d "${DB}" -c \
    "SET SESSION AUTHORIZATION s21e_pdb_a; SET ROLE tenant_bbbbbbbb_reader;"
expect_fail "plugin SET SESSION AUTHORIZATION" \
    docker exec -e PGPASSWORD="${LOGIN_PW}" -i "${CONTAINER}" \
    psql -h 127.0.0.1 -U s21e_pdb_login -d "${DB}" -c \
    "SET SESSION AUTHORIZATION openerp;"
expect_fail "plugin audit UPDATE" \
    docker exec -i "${CONTAINER}" psql -U openerp -d "${DB}" -c \
    "SET SESSION AUTHORIZATION s21e_pdb_a; UPDATE core_meta.plugin_db_audit SET actor='x';"

RESULT="PASS"
echo "S21E99_PACKAGE_E_DB_CHECKS=PASS"
