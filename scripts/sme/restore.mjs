#!/usr/bin/env node
/**
 * `npm run sme:restore -- <file.dump> [--yes]` — restore a pg_dump -Fc archive.
 *
 * Refuses to overwrite a non-empty target database unless `--force` and requires
 * explicit confirmation (`--yes` or an interactive TTY "yes") so the live stack
 * is never damaged without consent. Verifies the optional .sha256 sidecar and
 * the archive TOC before touching the database, then reports table/row counts.
 *
 * Usage:
 *   node scripts/sme/restore.mjs backups/openerp-<timestamp>.dump --yes [--force]
 *        [--database=openerp] [--skip-checksum] [--skip-doctor] [--help]
 */
import { createHash } from 'node:crypto';
import { existsSync, readFileSync } from 'node:fs';
import { basename, resolve } from 'node:path';
import { createInterface } from 'node:readline/promises';

import {
  argValue,
  capture,
  dbConfig,
  dockerHealth,
  ensureDocker,
  fail,
  hasFlag,
  hasHelp,
  log,
  redact,
  relToRoot,
  requireContainerRunning,
  ROOT,
  run,
  spawnRaw,
} from './lib/common.mjs';

const args = process.argv.slice(2);

function help() {
  console.log(`Usage: node scripts/sme/restore.mjs <file.dump> [options]

Options:
  --file <path>        Dump file (or pass it as the first positional argument)
  --database <name>    Target database (default: OPENERP_DB_NAME from .env or "openerp")
  --yes                Confirm restore without an interactive prompt (required in non-TTY)
  --force              Allow restoring into a non-empty target database
  --skip-checksum      Do not verify the adjacent .sha256 sidecar
  --skip-doctor        Do not run sme:doctor after a successful restore
  --help               Show this help

Safety: the target DB must be empty unless --force is given. Use sme:backup first.`);
}

function psql(pg, user, dbName, sql, extraArgs = []) {
  return capture('docker', ['exec', pg, 'psql', '-U', user, '-d', dbName, '-v', 'ON_ERROR_STOP=1', ...extraArgs, '-tA', '-c', sql]);
}

function quoteIdent(name) {
  return `"${name.replaceAll('"', '""')}"`;
}

async function confirmRestore(dumpFile, dbName, force) {
  if (hasFlag(args, 'yes') || args.includes('-y')) {
    return true;
  }
  if (!process.stdin.isTTY) {
    fail(
      'CONFIRMATION_REQUIRED',
      `Refusing to restore ${basename(dumpFile)} into "${dbName}" without confirmation. Pass --yes.`,
    );
  }
  const rl = createInterface({ input: process.stdin, output: process.stdout });
  try {
    const target = `database "${dbName}"${force ? ' (FORCE: existing objects will be replaced)' : ''}`;
    const answer = (await rl.question(
      `Restore ${basename(dumpFile)} into ${target}? Type "yes" to continue: `,
    )).trim().toLowerCase();
    return answer === 'yes' || answer === 'y';
  } finally {
    rl.close();
  }
}

async function main() {
  if (hasHelp(args)) {
    help();
    process.exit(0);
  }

  const positional = args.find((arg, index) => !arg.startsWith('-') && !['database', 'file'].includes(args[index - 1]));
  const dumpArg = argValue(args, 'file', positional);
  if (!dumpArg) {
    help();
    fail('USAGE', 'Missing dump file path');
  }
  const dumpFile = resolve(dumpArg);
  if (!existsSync(dumpFile)) {
    fail('ARCHIVE_MISSING', `Dump file not found: ${dumpArg}`);
  }

  const db = dbConfig();
  const dbName = argValue(args, 'database', db.name);
  const user = db.user;
  if (!/^[A-Za-z0-9_]+$/.test(dbName)) {
    fail('INVALID_DATABASE', `Unsafe database name: ${dbName}`);
  }

  ensureDocker();
  const pg = requireContainerRunning('postgres-primary');

  const dump = readFileSync(dumpFile);
  if (dump.length === 0) {
    fail('ARCHIVE_INVALID', `Dump file is empty: ${dumpFile}`);
  }

  if (!hasFlag(args, 'skip-checksum')) {
    const sidecar = `${dumpFile}.sha256`;
    if (existsSync(sidecar)) {
      const expected = readFileSync(sidecar, 'utf8').trim().split(/\s+/)[0];
      const actual = createHash('sha256').update(dump).digest('hex');
      if (expected && expected.toLowerCase() !== actual) {
        fail('CHECKSUM_MISMATCH', `sha256 mismatch for ${basename(dumpFile)} (expected ${expected}, got ${actual})`);
      }
      log(`checksum OK (${actual.slice(0, 12)}…)`);
    } else {
      log('no .sha256 sidecar found; skipping checksum verification');
    }
  }

  const toc = spawnRaw('docker', ['exec', '-i', pg, 'pg_restore', '--list'], {
    stdio: ['pipe', 'pipe', 'pipe'],
    encoding: 'utf8',
    input: dump,
    maxBuffer: 1024 * 1024 * 256,
  });
  if (toc.error || toc.status !== 0 || !(toc.stdout || '').trim()) {
    fail('ARCHIVE_INVALID', redact(String(toc.stderr || toc.error?.message || 'pg_restore --list failed').trim()));
  }

  if (!(await confirmRestore(dumpFile, dbName, hasFlag(args, 'force')))) {
    console.log('restore: cancelled (no changes made)');
    process.exit(2);
  }

  // Ensure target database exists.
  const existsCheck = psql(pg, user, 'postgres', `SELECT 1 FROM pg_database WHERE datname = '${dbName}'`);
  if (existsCheck.status !== 0) {
    fail('DATABASE_CHECK_FAILED', redact((existsCheck.stderr || '').trim()));
  }
  if ((existsCheck.stdout || '').trim() !== '1') {
    log(`creating target database "${dbName}"...`);
    const created = psql(pg, user, 'postgres', `CREATE DATABASE ${quoteIdent(dbName)}`);
    if (created.status !== 0) {
      fail('DATABASE_CREATE_FAILED', redact((created.stderr || '').trim()));
    }
  }

  // Refuse to overwrite a non-empty target unless --force.
  const countCheck = psql(
    pg,
    user,
    dbName,
    "SELECT count(*) FROM information_schema.tables WHERE table_schema = 'public' AND table_type = 'BASE TABLE'",
  );
  if (countCheck.status !== 0) {
    fail('DATABASE_CHECK_FAILED', redact((countCheck.stderr || '').trim()));
  }
  const existingTables = Number.parseInt((countCheck.stdout || '0').trim(), 10) || 0;
  const force = hasFlag(args, 'force');
  if (existingTables > 0 && !force) {
    fail(
      'TARGET_NOT_EMPTY',
      `Database "${dbName}" already has ${existingTables} table(s) in schema public. `
        + 'Restore into an empty database or pass --force to overwrite.',
    );
  }
  if (existingTables > 0) {
    log(`--force set: overwriting ${existingTables} existing table(s) in "${dbName}"`);
  }

  log(`restoring ${relToRoot(dumpFile)} into database "${dbName}"...`);
  const restore = spawnRaw(
    'docker',
    ['exec', '-i', pg, 'pg_restore', '--clean', '--if-exists', '--no-owner', '-U', user, '-d', dbName],
    {
      stdio: ['pipe', 'pipe', 'pipe'],
      encoding: 'utf8',
      input: dump,
      maxBuffer: 1024 * 1024 * 256,
    },
  );
  if (restore.error || restore.status !== 0) {
    const detail = String(restore.stderr || restore.stdout || restore.error?.message || '').trim();
    fail('RESTORE_FAILED', redact(detail.split(/\r?\n/).slice(-12).join('\n')));
  }

  // Verify tables + row counts after restore.
  const verifySql = "SELECT tablename || '|' || (xpath('/row/c/text()', query_to_xml(format('SELECT count(*) AS c FROM public.%I', tablename), false, true, '')))[1]::text "
    + "FROM pg_tables WHERE schemaname = 'public' ORDER BY tablename";
  const verify = psql(pg, user, dbName, verifySql);
  if (verify.status !== 0) {
    fail('RESTORE_VERIFY_FAILED', redact((verify.stderr || '').trim()));
  }
  const rows = (verify.stdout || '').split(/\r?\n/).filter(Boolean).map((line) => {
    const pipe = line.lastIndexOf('|');
    return { table: line.slice(0, pipe), count: Number.parseInt(line.slice(pipe + 1), 10) || 0 };
  });
  const totalRows = rows.reduce((sum, row) => sum + row.count, 0);
  if (rows.length === 0) {
    fail('RESTORE_VERIFY_FAILED', `No tables found in public schema after restore of ${basename(dumpFile)}`);
  }

  console.log(`restore: OK database=${dbName} tables=${rows.length} rows=${totalRows} file=${relToRoot(dumpFile)}`);

  const backendRunning = dockerHealth('openerp-backend').status === 'running';
  if (!hasFlag(args, 'skip-doctor') && backendRunning) {
    log('running sme:doctor after restore...');
    const doctor = run(process.execPath, [resolve(ROOT, 'scripts/sme/doctor.mjs')], {
      cwd: ROOT,
      allowFailure: true,
    });
    if (doctor.status !== 0) {
      console.error('[sme] doctor reported failures after restore; inspect "npm run sme:doctor".');
      process.exit(doctor.status ?? 1);
    }
  } else if (!hasFlag(args, 'skip-doctor')) {
    log('backend container not running; skipping doctor (start the stack and run npm run sme:doctor)');
  }
}

main().catch((error) => fail('UNEXPECTED', redact(error?.message ?? String(error))));
