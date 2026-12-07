#!/usr/bin/env node
/**
 * Sprint 19 / G2 (TASK-559/560): operations for DEDICATED tenant databases.
 *
 * Usage:
 *   node scripts/ops/tenant-db-ops.mjs provision --database <name> [--dry-run]
 *   node scripts/ops/tenant-db-ops.mjs backup    --database <name> [--out <dir>]
 *   node scripts/ops/tenant-db-ops.mjs restore   --file <dump> --database <name> [--dry-run]
 *   node scripts/ops/tenant-db-ops.mjs health    --database <name>
 *
 * The physical database is created here; the Core Flyway migration set is run
 * by the backend TenantDatabaseProvisioner during the provisioning runbook step
 * (see ADR-S19-005). Every command is idempotent and never prints a password.
 *
 * Environment:
 *   PG_CONTAINER  PostgreSQL container (default openerp-postgres-primary)
 *   PG_USER       admin user inside the container (default openerp)
 *   PGPASSWORD    admin password (never logged)
 */
import { spawnSync } from 'node:child_process';
import { createHash } from 'node:crypto';
import { existsSync, mkdirSync, readFileSync, statSync, writeFileSync } from 'node:fs';
import { join, resolve } from 'node:path';

const CONTAINER = process.env.PG_CONTAINER || 'openerp-postgres-primary';
const PG_USER = process.env.PG_USER || 'openerp';
const PGPASSWORD = process.env.PGPASSWORD || 'openerp';
const DATABASE_PATTERN = /^[a-z][a-z0-9_]{0,62}$/;

const args = process.argv.slice(2);
const command = args[0];

function parseFlags(argv) {
  const out = {};
  for (let i = 0; i < argv.length; i += 1) {
    const token = argv[i];
    if (!token.startsWith('--')) continue;
    const key = token.slice(2);
    const next = argv[i + 1];
    if (next === undefined || next.startsWith('--')) {
      out[key] = true;
    } else {
      out[key] = next;
      i += 1;
    }
  }
  return out;
}

const flags = parseFlags(args.slice(1));

function fail(message) {
  console.error(`[tenant-db] ${message}`);
  process.exit(1);
}

function databaseName(raw) {
  if (!raw || typeof raw !== 'string' || !DATABASE_PATTERN.test(raw)) {
    fail('a valid --database <name> is required (lowercase identifier)');
  }
  return raw;
}

function run(toolArgs, input) {
  const result = spawnSync(
    'docker',
    ['exec', '-i', '-e', `PGPASSWORD=${PGPASSWORD}`, CONTAINER, ...toolArgs],
    { input, maxBuffer: 1024 * 1024 * 1024 },
  );
  if (result.error) {
    fail(`cannot run docker exec: ${result.error.message}`);
  }
  if (result.status !== 0) {
    fail(`${toolArgs[0]} failed: ${(result.stderr || result.stdout || '').toString().trim()}`);
  }
  return result.stdout;
}

function psql(sql, database = 'postgres') {
  return run(['psql', '-U', PG_USER, '-d', database, '-tAc', sql]).toString().trim();
}

function ensureDatabase(name) {
  const exists = psql(`SELECT 1 FROM pg_database WHERE datname = '${name}'`);
  if (exists === '1') {
    console.log(`[tenant-db] ${name} already exists`);
    return false;
  }
  psql(`CREATE DATABASE "${name}"`);
  console.log(`[tenant-db] created ${name}`);
  return true;
}

function provision() {
  const name = databaseName(flags.database);
  if (flags['dry-run']) {
    console.log(`[tenant-db] would ensure database ${name}`);
    return;
  }
  ensureDatabase(name);
  console.log('[tenant-db] Flyway migrations are applied by TenantDatabaseProvisioner during the runbook step');
  health(name);
}

function backup() {
  const name = databaseName(flags.database);
  const outDir = resolve(flags.out || `backups/${new Date().toISOString().slice(0, 10)}`);
  mkdirSync(outDir, { recursive: true });
  const file = join(outDir, `${name}.dump`);
  if (flags['dry-run']) {
    console.log(`[tenant-db] would back up ${name} to ${file}`);
    return;
  }
  const dump = run([
    'pg_dump', '--dbname', name, '--username', PG_USER,
    '--format', 'custom', '--no-owner', '--no-privileges',
  ]);
  if (!dump || dump.length === 0) {
    fail(`pg_dump produced an empty archive for ${name}`);
  }
  writeFileSync(file, dump);
  const digest = createHash('sha256').update(dump).digest('hex');
  console.log(`[tenant-db] ${name} -> ${file} (${dump.length} bytes, sha256=${digest})`);
}

function restore() {
  const name = databaseName(flags.database);
  const file = flags.file ? resolve(flags.file) : null;
  if (!file || !existsSync(file)) {
    fail('restore requires an existing --file <dump>');
  }
  if (statSync(file).size === 0) {
    fail(`restore archive is empty: ${file}`);
  }
  if (flags['dry-run']) {
    console.log(`[tenant-db] would restore ${file} into ${name}`);
    return;
  }
  ensureDatabase(name);
  run(
    ['pg_restore', '--dbname', name, '--username', PG_USER,
      '--clean', '--if-exists', '--no-owner', '--no-privileges'],
    readFileSync(file),
  );
  console.log(`[tenant-db] restored ${file} into ${name}`);
  health(name);
}

function health(nameArg) {
  const name = nameArg || databaseName(flags.database);
  const probe = psql('SELECT 1', name);
  if (probe !== '1') {
    fail(`database ${name} did not answer SELECT 1`);
  }
  const hasFlywayHistory = psql(
    "SELECT to_regclass('public.flyway_schema_history') IS NOT NULL",
    name,
  );
  const migrations = hasFlywayHistory === 't'
    ? psql("SELECT count(*) FROM flyway_schema_history WHERE success = true", name)
    : 'flyway history not initialized';
  console.log(`[tenant-db] ${name}: UP (successful migrations: ${migrations})`);
}

const handlers = { provision, backup, restore, health };
if (!handlers[command]) {
  fail('usage: tenant-db-ops.mjs provision|backup|restore|health --database <name> ...');
}
handlers[command]();
