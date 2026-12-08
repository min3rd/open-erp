#!/usr/bin/env node
/**
 * Sprint 20 / FEAT-69 (TASK-594, AC-S20-10): guarded upgrade + rollback.
 *
 *   node scripts/onprem/upgrade.mjs --bundle=<dir> --passphrase-file=<file> --confirm
 *        [--backup=<file.enc>] [--env-file=<runtime/.env>] [--rollback-bundle=<dir>]
 *
 * Sequence:
 *   1. migration guard (DB must not be newer than the target bundle);
 *   2. mandatory verified pre-upgrade backup (created when --backup is absent);
 *   3. maintenance mode (web + backend stopped);
 *   4. verify/load the new image bundle;
 *   5. start backend + web, health gate and business smoke;
 *   6. any failure restores the pre-upgrade backup, reloads the previous image
 *      bundle when provided and records an incident file.
 *
 * Exit codes: 60 = migration guard, 1 = other failures.
 */
import { spawnSync } from 'node:child_process';
import { existsSync, mkdirSync, readFileSync, writeFileSync } from 'node:fs';
import { join, resolve } from 'node:path';

const args = process.argv.slice(2);
const value = (name, fallback) => {
  const found = args.find((arg) => arg.startsWith(`--${name}=`));
  return found ? found.slice(name.length + 3) : fallback;
};
const bundleDir = resolve(value('bundle', 'dist/onprem-bundle'));
const passphraseFile = resolve(value('passphrase-file', ''));
const composeFile = resolve(value('compose-file', 'deployments/onprem/docker-compose.onprem.yml'));
const envFile = resolve(value('env-file', process.env.OPENERP_ENV_FILE || 'deployments/onprem/runtime/.env'));
const secretsDir = resolve(value('secrets-dir', 'deployments/onprem/runtime/secrets'));
const rollbackBundle = value('rollback-bundle', '');
const backupArg = value('backup', '');
const confirm = args.includes('--confirm');
const previousVersion = value('from-version', '1.0.0');
const baseUrl = value('base-url', 'http://127.0.0.1:8080');
const incidentDir = resolve(value('incident-dir', 'deployments/onprem/runtime/incidents'));
const dbContainer = value('db-container', 'openerp-onprem-postgres');

function fail(code, message, exitCode = 1) {
  console.error(`${code}: ${message}`);
  process.exit(exitCode);
}

function run(cmd, options = {}) {
  const result = spawnSync(cmd[0], cmd.slice(1), {
    encoding: 'utf8',
    env: { ...process.env, ...(options.env || {}) },
    maxBuffer: 1024 * 1024 * 128,
  });
  if (result.status !== 0 && !options.allowFailure) {
    fail(options.code || 'COMMAND_FAILED', `${cmd.join(' ')}: ${result.stderr || result.stdout}`);
  }
  return result;
}

function compose(...composeArgs) {
  const base = ['docker', 'compose'];
  if (existsSync(envFile)) {
    base.push('--env-file', envFile);
  }
  base.push('-f', composeFile, ...composeArgs);
  return base;
}

function manifest() {
  const path = join(bundleDir, 'manifest.json');
  if (!existsSync(path)) {
    fail('BUNDLE_MANIFEST_MISSING', path);
  }
  return JSON.parse(readFileSync(path, 'utf8'));
}

/** BUG-319: installed_rank is the Flyway ordering; version is a varchar. */
function dbFlywayMax() {
  const query = 'select version from flyway_schema_history where success = true '
    + 'order by installed_rank desc limit 1;';
  const result = run(['docker', 'exec', dbContainer, 'psql', '-U',
    process.env.OPENERP_DB_USER || 'openerp', '-d', process.env.OPENERP_DB_NAME || 'openerp',
    '-t', '-A', '-c', query], { allowFailure: true });
  return result.status === 0 ? result.stdout.trim() : '';
}

function versionParts(input) {
  return String(input)
    .split(/[^0-9]+/)
    .filter((part) => part !== '')
    .map((part) => Number.parseInt(part, 10) || 0);
}

function compare(left, right) {
  const a = versionParts(left);
  const b = versionParts(right);
  const length = Math.max(a.length, b.length);
  for (let index = 0; index < length; index += 1) {
    const delta = (a[index] || 0) - (b[index] || 0);
    if (delta !== 0) {
      return delta > 0 ? 1 : -1;
    }
  }
  return 0;
}

function healthGate(timeoutSeconds = 180) {
  for (let attempt = 0; attempt < timeoutSeconds / 2; attempt += 1) {
    const probe = spawnSync('curl', ['-fsS', '-o', '/dev/null', `${baseUrl}/q/health/ready`]);
    if (probe.status === 0) {
      return true;
    }
    spawnSync('sleep', ['2']);
  }
  return false;
}

function smokeGate() {
  const context = spawnSync('curl', ['-fsS', `${baseUrl}/api/v1/deployment/context`], { encoding: 'utf8' });
  if (context.status !== 0) {
    return { ok: false, reason: 'DEPLOYMENT_CONTEXT_UNAVAILABLE' };
  }
  try {
    const body = JSON.parse(context.stdout);
    if (body.success !== true || body.data == null) {
      return { ok: false, reason: body.code || 'DEPLOYMENT_CONTEXT_INVALID' };
    }
  } catch {
    return { ok: false, reason: 'DEPLOYMENT_CONTEXT_INVALID_JSON' };
  }
  for (const path of ['/q/health/live', '/api/v1/setup/status']) {
    const probe = spawnSync('curl', ['-fsS', '-o', '/dev/null', `${baseUrl}${path}`]);
    if (probe.status !== 0) {
      return { ok: false, reason: `SMOKE_FAILED ${path}` };
    }
  }
  return { ok: true };
}

function createBackup() {
  mkdirSync(resolve('deployments/onprem/runtime/backups'), { recursive: true });
  const outDir = resolve('deployments/onprem/runtime/backups');
  const result = run(['node', 'scripts/onprem/backup.mjs', 'backup',
    `--out=${outDir}`, `--passphrase-file=${passphraseFile}`, `--secrets-dir=${secretsDir}`,
    `--compose-file=${composeFile}`], { code: 'PRE_UPGRADE_BACKUP_FAILED' });
  const match = String(result.stdout).match(/archive=(.+\.enc)/);
  if (!match) {
    fail('PRE_UPGRADE_BACKUP_FAILED', 'backup did not report an archive path');
  }
  return match[1].trim();
}

function recordIncident(details) {
  mkdirSync(incidentDir, { recursive: true });
  const file = join(incidentDir, `upgrade-incident-${new Date().toISOString().replace(/[:.]/g, '-')}.json`);
  writeFileSync(file, `${JSON.stringify({ created_at: new Date().toISOString(), ...details }, null, 2)}\n`, { mode: 0o600 });
  return file;
}

function rollback(backupFile, reason) {
  console.error(`upgrade: ${reason}; rolling back to ${previousVersion}`);
  const incident = recordIncident({ from_version: previousVersion, reason, backup: backupFile });
  if (rollbackBundle && existsSync(rollbackBundle)) {
    run(['node', 'scripts/onprem/bundle-images.mjs', `--load=${resolve(rollbackBundle)}`],
      { code: 'ROLLBACK_IMAGE_LOAD_FAILED', allowFailure: true });
  }
  run(['node', 'scripts/onprem/backup.mjs', 'restore', `--archive=${backupFile}`,
    `--passphrase-file=${passphraseFile}`, '--confirm', `--compose-file=${composeFile}`],
  { code: 'ROLLBACK_DB_RESTORE_FAILED' });
  if (!healthGate()) {
    fail('UPGRADE_ROLLBACK_UNHEALTHY', `incident=${incident}`);
  }
  fail('UPGRADE_ROLLED_BACK', `restored ${previousVersion}; incident=${incident}`);
}

function main() {
  if (!confirm) {
    fail('CONFIRMATION_REQUIRED', 'pass --confirm to run an upgrade');
  }
  if (!passphraseFile || !existsSync(passphraseFile)) {
    fail('PASSPHRASE_REQUIRED', 'passphrase file is required to verify/create the backup');
  }
  const bundle = manifest();
  const targetFlyway = bundle.flyway_max_version || '';
  const currentDb = dbFlywayMax();
  if (currentDb && targetFlyway && compare(currentDb, targetFlyway) > 0) {
    fail('MIGRATION_GUARD_DB_AHEAD_OF_APP',
      `database schema ${currentDb} is newer than target bundle ${targetFlyway}`, 60);
  }
  console.log(`upgrade: guard OK db=${currentDb || 'unknown'} target=${targetFlyway || 'unknown'}`);

  let backupFile = backupArg ? resolve(backupArg) : '';
  if (!backupFile) {
    console.log('upgrade: no --backup supplied; creating a mandatory PRE_UPGRADE backup');
    backupFile = createBackup();
  }
  if (!existsSync(backupFile)) {
    fail('BACKUP_REQUIRED', `backup not found: ${backupFile}`);
  }
  run(['node', 'scripts/onprem/backup.mjs', 'verify', `--archive=${backupFile}`,
    `--passphrase-file=${passphraseFile}`], { code: 'BACKUP_VERIFY_FAILED' });

  run(['node', 'scripts/onprem/bundle-images.mjs', `--verify=${bundleDir}`], { code: 'BUNDLE_VERIFY_FAILED' });
  run(compose('stop', 'web', 'backend'), { code: 'MAINTENANCE_FAILED' });
  run(['node', 'scripts/onprem/bundle-images.mjs', `--load=${bundleDir}`], { code: 'IMAGE_LOAD_FAILED' });
  run(compose('up', '-d', 'backend', 'web'), { code: 'START_FAILED' });

  if (!healthGate()) {
    rollback(backupFile, 'health gate failed after upgrade');
  }
  const smoke = smokeGate();
  if (!smoke.ok) {
    rollback(backupFile, `smoke gate failed: ${smoke.reason}`);
  }
  const finalDb = dbFlywayMax();
  console.log(`upgrade: OK from=${previousVersion} to=${bundle.bundle_version || targetFlyway} `
    + `db=${finalDb} backup=${backupFile}`);
}

main();
