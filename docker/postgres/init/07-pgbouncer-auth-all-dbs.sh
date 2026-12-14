#!/bin/sh
# Sprint 21 / TASK-628 (S-39) — install pg_catalog.op_pgbouncer_lookup(text)
# into every local database and template1 so newly created disposable/dedicated
# databases inherit the auth_query lookup function automatically.
set -eu

SCRIPT="/docker-entrypoint-initdb.d/06-pgbouncer-auth.sql"
for db in postgres openerp_test openerp_read openerp_tenant_dedicated template1; do
    if psql -U "$POSTGRES_USER" -d postgres -tAc "SELECT 1 FROM pg_database WHERE datname = '$db'" | grep -q 1; then
        psql -U "$POSTGRES_USER" -d "$db" -v ON_ERROR_STOP=1 -f "$SCRIPT" >/dev/null
    fi
done
