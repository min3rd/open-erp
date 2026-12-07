#!/bin/sh
# Sprint 19 / G2.5 — allow the dev streaming replica to connect.
# Runs only on first database initialization (empty PGDATA).
set -eu
echo "host replication openerp_repl 0.0.0.0/0 scram-sha-256" >> "$PGDATA/pg_hba.conf"
