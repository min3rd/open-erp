#!/bin/sh
# Sprint 19 / G2.5 — PostgreSQL 16 streaming replica bootstrap.
# Dev-only credentials; production replicas come from the managed PostgreSQL
# runbook, not from this script.
set -eu

if [ ! -s "$PGDATA/PG_VERSION" ]; then
    echo "replica-entrypoint: waiting for postgres-primary..."
    until pg_isready -h postgres-primary -p 5432 -U openerp_repl >/dev/null 2>&1; do
        sleep 2
    done

    mkdir -p "$PGDATA"
    chown postgres:postgres "$PGDATA"
    rm -rf "${PGDATA:?}"/*

    echo "replica-entrypoint: running pg_basebackup..."
    gosu postgres pg_basebackup \
        -h postgres-primary -p 5432 -U openerp_repl \
        -D "$PGDATA" -Fp -Xs -P -R
fi

exec docker-entrypoint.sh postgres
