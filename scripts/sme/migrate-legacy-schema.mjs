#!/usr/bin/env node
/**
 * `npm run sme:migrate-legacy -- --mode dry-run` — wrapper for the Java/JDBC
 * LegacySchemaMigrator CLI (DES-DB-S22-001 §9.1; TASK-688 / W1).
 *
 * Runs the migrator from the built backend image/container by default
 * (`docker compose run --rm --entrypoint java backend ...`), or from the local
 * fast-jar with `--local`.
 *
 * Safety:
 *  - `apply` requires a readable pre-migration backup: either pass
 *    `--backup-confirmed <dump>` or let the wrapper create one with
 *    scripts/sme/backup.mjs and mount it read-only into the container.
 *  - Password is read from OPENERP_MIGRATION_DB_PASSWORD or the gitignored
 *    root .env (OPENERP_DB_PASSWORD); it is never printed or passed as a CLI
 *    argument on the host.
 *  - Legacy schemas are never dropped; rollback removes only rows copied by a
 *    specific apply run (`--mode rollback --run <run_id>`).
 *
 * Usage:
 *   node scripts/sme/migrate-legacy-schema.mjs --mode dry-run
 *   node scripts/sme/migrate-legacy-schema.mjs --mode apply --tenant <uuid>
 *        [--module <key>] [--backup-confirmed <dump>] [--report-out <file>]
 *        [--jdbc-url <url>] [--user <migration_user>] [--local] [--help]
 */
import { existsSync, mkdirSync, writeFileSync } from 'node:fs';
import { basename, delimiter, dirname, join, resolve } from 'node:path';

import {
  argValue,
  configValue,
  dbConfig,
  ensureDocker,
  fail,
  hasFlag,
  hasHelp,
  log,
  redact,
  relToRoot,
  ROOT,
  spawnRaw,
  toPosix,
} from './lib/common.mjs';

const MAIN_CLASS = 'com.vn9melody.openerp.tools.legacy.LegacySchemaMigrator';
const CONTAINER_CLASSPATH = '/app/lib/main/*:/app/app/*:/app/quarkus-run.jar';
const MODES = ['dry-run', 'apply', 'verify', 'rollback'];
const args = process.argv.slice(2);

function help() {
  console.log(`Usage: node scripts/sme/migrate-legacy-schema.mjs [options]

Modes:
  --mode dry-run|apply|verify|rollback   Migrator mode (default: dry-run)
  --tenant <uuid>                        Restrict to one tenant
  --module <key>                         Restrict to one module key
  --backup-confirmed <dump>              Pre-migration backup (mandatory for apply; auto-created if omitted)
  --run <run_id>                         Apply run id (mandatory for rollback)
  --report-out <file>                    Write the JSON report to a host file
  --jdbc-url <url>                       Override JDBC URL (default: container/local host)
  --user <user>                          Migration DB role (never openerp_app; default OPENERP_DB_USER)
  --local                                Run the host fast-jar (java -cp src/backend/target/quarkus-app/...) instead of docker compose run
  --help                                 Show this help

Environment:
  OPENERP_MIGRATION_DB_PASSWORD         Migration role password (fallback: .env OPENERP_DB_PASSWORD)
  OPENERP_MIGRATION_JDBC_URL / OPENERP_DB_NAME / OPENERP_DB_USER

In container mode the pre-migration backup is mounted read-only at
/migration-backup/<file> so the Java CLI can verify it is readable.`);
}

function normalizeArgs() {
  const mode = argValue(args, 'mode', 'dry-run');
  if (!MODES.includes(mode)) {
    fail('USAGE', `Unsupported --mode "${mode}". Expected: ${MODES.join('|')}`);
  }
  const tenant = argValue(args, 'tenant');
  const moduleKey = argValue(args, 'module');
  const run = argValue(args, 'run');
  const reportOut = argValue(args, 'report-out');
  const local = hasFlag(args, 'local');
  const backupArg = argValue(args, 'backup-confirmed');
  const user = argValue(args, 'user', process.env.OPENERP_MIGRATION_DB_USER || dbConfig().user);
  return { mode, tenant, moduleKey, run, reportOut, local, backupArg, user };
}

function ensureBackup(options) {
  if (options.mode !== 'apply') {
    return options.backupArg ? resolve(options.backupArg) : null;
  }
  if (options.backupArg) {
    const backupPath = resolve(options.backupArg);
    if (!existsSync(backupPath)) {
      fail('BACKUP_CONFIRMED_MISSING', `Backup file not found or unreadable: ${options.backupArg}`);
    }
    return backupPath;
  }
  log('apply mode requires a pre-migration backup; running scripts/sme/backup.mjs first...');
  const backup = spawnRaw(process.execPath, [resolve(ROOT, 'scripts/sme/backup.mjs')], {
    stdio: ['ignore', 'pipe', 'pipe'],
  });
  const stdout = String(backup.stdout ?? '');
  const stderr = String(backup.stderr ?? '');
  if (backup.status !== 0) {
    fail('PRE_MIGRATION_BACKUP_FAILED', redact(stderr.trim() || stdout.trim() || `backup exited ${backup.status}`));
  }
  process.stdout.write(stdout);
  const match = stdout.match(/file=(\S+)/);
  if (!match) {
    fail('PRE_MIGRATION_BACKUP_FAILED', 'backup script did not report a dump file path');
  }
  const backupPath = resolve(ROOT, match[1]);
  if (!existsSync(backupPath)) {
    fail('PRE_MIGRATION_BACKUP_FAILED', `reported backup file is missing: ${match[1]}`);
  }
  return backupPath;
}

function buildJavaFlags(options, { backupContainerPath, jdbcUrl, user }) {
  const flags = ['--mode', options.mode, '--jdbc-url', jdbcUrl, '--user', user];
  if (options.tenant) {
    flags.push('--tenant', options.tenant);
  }
  if (options.moduleKey) {
    flags.push('--module', options.moduleKey);
  }
  if (backupContainerPath) {
    flags.push('--backup-confirmed', backupContainerPath);
  }
  if (options.run) {
    flags.push('--run', options.run);
  }
  return flags;
}

function passwordForRun() {
  return process.env.OPENERP_MIGRATION_DB_PASSWORD
    || configValue('OPENERP_MIGRATION_DB_PASSWORD', configValue('OPENERP_DB_PASSWORD', dbConfig().password));
}

function writeReportAndExit(options, result) {
  const stdout = String(result.stdout ?? '');
  const stderr = String(result.stderr ?? '');
  if (options.reportOut) {
    const target = resolve(options.reportOut);
    mkdirSync(dirname(target), { recursive: true });
    if (result.status === 0 && stdout.trim()) {
      writeFileSync(target, `${stdout.trim()}\n`);
      log(`report written to ${relToRoot(target)}`);
    }
  } else if (stdout.trim()) {
    process.stdout.write(stdout.endsWith('\n') ? stdout : `${stdout}\n`);
  }
  if (stderr.trim()) {
    process.stderr.write(stderr.endsWith('\n') ? stderr : `${stderr}\n`);
  }
  if (result.error) {
    fail('MIGRATOR_EXEC_FAILED', result.error.message);
  }
  if (result.status !== 0) {
    process.exit(result.status ?? 1);
  }
  log(`migrate-legacy: ${options.mode} complete`);
}

function runContainer(options, backupPath, password) {
  ensureDocker();
  const { name: dbName } = dbConfig();
  const jdbcUrl = argValue(args, 'jdbc-url', configValue('OPENERP_MIGRATION_JDBC_URL',
    `jdbc:postgresql://postgres-primary:5432/${dbName}`));

  const dockerArgs = ['compose', '-f', resolve(ROOT, 'docker-compose.yml'), 'run', '--rm', '--entrypoint', 'java'];
  if (backupPath) {
    const hostParent = toPosix(dirname(backupPath));
    dockerArgs.push('-v', `${hostParent}:/migration-backup:ro`);
  }
  if (password) {
    dockerArgs.push('-e', 'OPENERP_MIGRATION_DB_PASSWORD');
  }
  const backupContainerPath = backupPath ? `/migration-backup/${basename(backupPath)}` : null;
  dockerArgs.push(
    'backend',
    '-cp', CONTAINER_CLASSPATH,
    MAIN_CLASS,
    ...buildJavaFlags(options, { backupContainerPath, jdbcUrl, user: options.user }),
  );

  const env = { ...process.env };
  if (password) {
    env.OPENERP_MIGRATION_DB_PASSWORD = password;
  }
  log(`running LegacySchemaMigrator in backend container (mode=${options.mode})...`);
  return spawnRaw('docker', dockerArgs, {
    stdio: ['ignore', 'pipe', 'pipe'],
    encoding: 'utf8',
    env,
    maxBuffer: 1024 * 1024 * 256,
  });
}

function localClasspath() {
  const quarkusApp = join(ROOT, 'src', 'backend', 'target', 'quarkus-app');
  const runJar = join(quarkusApp, 'quarkus-run.jar');
  if (!existsSync(runJar)) {
    fail(
      'BACKEND_ARTIFACT_MISSING',
      'src/backend/target/quarkus-app/quarkus-run.jar not found. Build first: '
        + 'mvn -f plugins/pom.xml -DskipTests install && mvn -f src/backend/pom.xml -DskipTests package',
    );
  }
  const entries = [
    join(quarkusApp, 'lib', 'main', '*'),
    join(quarkusApp, 'lib', 'boot', '*'),
    join(quarkusApp, 'app', '*'),
    runJar,
  ];
  return entries.join(delimiter);
}

function runLocal(options, backupPath, password) {
  const { name: dbName } = dbConfig();
  const jdbcUrl = argValue(args, 'jdbc-url', configValue('OPENERP_MIGRATION_JDBC_URL',
    `jdbc:postgresql://localhost:5432/${dbName}`));
  const javaBin = process.env.JAVA_HOME ? join(process.env.JAVA_HOME, 'bin', 'java') : 'java';
  const env = { ...process.env };
  if (password) {
    env.OPENERP_MIGRATION_DB_PASSWORD = password;
  }
  log(`running LegacySchemaMigrator locally (mode=${options.mode})...`);
  return spawnRaw(
    javaBin,
    [
      '-cp', localClasspath(),
      MAIN_CLASS,
      ...buildJavaFlags(options, { backupContainerPath: backupPath, jdbcUrl, user: options.user }),
    ],
    { stdio: ['ignore', 'pipe', 'pipe'], encoding: 'utf8', env, maxBuffer: 1024 * 1024 * 256 },
  );
}

function main() {
  if (hasHelp(args)) {
    help();
    process.exit(0);
  }
  const options = normalizeArgs();
  if (options.mode === 'rollback' && !options.run) {
    fail('USAGE', '--mode rollback requires --run <run_id> (apply run id).');
  }
  const backupPath = ensureBackup(options);
  const password = passwordForRun();
  if (!password) {
    fail('PASSWORD_REQUIRED', 'Set OPENERP_MIGRATION_DB_PASSWORD (or OPENERP_DB_PASSWORD in .env).');
  }
  const result = options.local
    ? runLocal(options, backupPath, password)
    : runContainer(options, backupPath, password);
  writeReportAndExit(options, result);
}

try {
  main();
} catch (error) {
  fail('UNEXPECTED', redact(error?.message ?? String(error)));
}
