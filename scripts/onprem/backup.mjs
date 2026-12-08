#!/usr/bin/env node
/**
 * Sprint 20 / FEAT-69 (TASK-593, AC-S20-09): encrypted on-prem backup/restore.
 *
 *   node scripts/onprem/backup.mjs backup --out=<dir> --passphrase-file=<file>
 *   node scripts/onprem/backup.mjs verify --archive=<file> --passphrase-file=<file>
 *   node scripts/onprem/backup.mjs restore --archive=<file> --passphrase-file=<file> --confirm
 *
 * Archive contents: consistent PostgreSQL dump, object storage volume, secret
 * files (encrypted inside the outer archive), manifest.json with SHA-256 and
 * the app/Flyway versions. The outer archive is AES-256-CBC (PBKDF2) encrypted;
 * the passphrase is never printed or stored in the manifest.
 */
import { spawnSync } from 'node:child_process';
import { createHash } from 'node:crypto';
import {
  existsSync, mkdirSync, mkdtempSync, readFileSync, readdirSync, rmSync, statSync, writeFileSync,
} from 'node:fs';
import { tmpdir } from 'node:os';
import { basename, dirname, join, resolve } from 'node:path';

const args = process.argv.slice(2);
const command = args[0];
const value = (name, fallback) => {
  const found = args.find((arg) => arg.startsWith(`--${name}=`));
  return found ? found.slice(name.length + 3) : fallback;
};
const passphraseFile = resolve(value('passphrase-file', ''));
const composeFile = resolve(value('compose-file', 'deployments/onprem/docker-compose.onprem.yml'));
const dbContainer = value('db-container', 'openerp-onprem-postgres');
const volumes = value('volumes', 'openerp-onprem-storage').split(',').map((v) => v.trim()).filter(Boolean);
const targetDb = value('target-db', '');
const allowVersionMismatch = args.includes('--allow-version-mismatch');
const outDir = resolve(value('out', join('dist', 'onprem-backup')));
const archive = value('archive', '');
const confirm = args.includes('--confirm');
const APP_VERSION = process.env.OPENERP_APP_VERSION || '1.0.0';

function fail(code, message) {
  console.error(`${code}: ${message}`);
  process.exit(1);
}

function flywayMaxVersion() {
  const result = run(['docker', 'exec', dbContainer, 'psql', '-U',
    process.env.OPENERP_DB_USER || 'openerp', '-d', process.env.OPENERP_DB_NAME || 'openerp',
    '-t', '-A', '-c',
    'select version from flyway_schema_history where success = true order by installed_rank desc limit 1;'],
  { allowFailure: true });
  return result.status === 0 && result.stdout.trim() ? result.stdout.trim() : 'unknown';
}

function requirePassphrase() {
  if (!passphraseFile || !existsSync(passphraseFile)) {
    fail('PASSPHRASE_REQUIRED', 'provide --passphrase-file=<root-only file>');
  }
}

function run(commandArgs, options = {}) {
  const result = spawnSync(commandArgs[0], commandArgs.slice(1), {
    encoding: options.binary ? 'buffer' : 'utf8',
    maxBuffer: 1024 * 1024 * 1024,
  });
  if (result.status !== 0 && !options.allowFailure) {
    fail(options.code || 'COMMAND_FAILED', `${commandArgs.join(' ')}: ${result.stderr || result.stdout}`);
  }
  return result;
}

function sha256(file) {
  return createHash('sha256').update(readFileSync(file)).digest('hex');
}

function volumeTar(volume, target) {
  run(['docker', 'run', '--rm', '-v', `${volume}:/data:ro`, '-v', `${join(target, '..')}:/backup`,
    'postgres:16-alpine', 'tar', 'czf', `/backup/${target.split(/[\\/]/).pop()}`, '-C', '/data', '.'],
  { code: 'VOLUME_BACKUP_FAILED' });
}

function dumpDatabase(target) {
  const user = process.env.OPENERP_DB_USER || 'openerp';
  const db = process.env.OPENERP_DB_NAME || 'openerp';
  const result = run(['docker', 'exec', dbContainer, 'pg_dump', '-U', user, '-d', db],
    { allowFailure: true, binary: true });
  if (result.status !== 0) {
    fail('DATABASE_DUMP_FAILED', String(result.stderr || ''));
  }
  writeFileSync(target, result.stdout);
}

function writeManifest(payload) {
  const files = [];
  const walk = (dir) => {
    for (const entry of readdirSync(dir, { withFileTypes: true })) {
      const full = join(dir, entry.name);
      if (entry.isDirectory()) {
        walk(full);
      } else if (!entry.name.endsWith('.enc')) {
        files.push({
          file: full.slice(payload.length + 1).replaceAll('\\', '/'),
          sha256: sha256(full),
          bytes: statSync(full).size,
        });
      }
    }
  };
  walk(payload);
  const manifest = {
    app_version: APP_VERSION,
    flyway_max_version: flywayMaxVersion(),
    created_at: new Date().toISOString(),
    files,
  };
  writeFileSync(join(payload, 'manifest.json'), `${JSON.stringify(manifest, null, 2)}\n`);
  writeFileSync(join(payload, 'SHA256SUMS'),
    files.map((file) => `${file.sha256}  ${file.file}`).join('\n') + '\n');
  return manifest;
}

function backup() {
  requirePassphrase();
  mkdirSync(outDir, { recursive: true });
  const payload = mkdtempSync(join(tmpdir(), 'openerp-backup-'));
  try {
    dumpDatabase(join(payload, 'database.sql'));
    mkdirSync(join(payload, 'volumes'), { recursive: true });
    for (const volume of volumes) {
      volumeTar(volume, join(payload, 'volumes', `${volume}.tar.gz`));
    }
    const secretsDir = resolve(value('secrets-dir', 'deployments/onprem/runtime/secrets'));
    if (existsSync(secretsDir)) {
      run(['tar', ...(process.platform === 'win32' ? ['--force-local'] : []), '-czf',
        join(payload, 'secrets.tar.gz'), '-C', secretsDir, '.'], { code: 'SECRETS_ARCHIVE_FAILED' });
    }
    writeManifest(payload);
    const tarPath = join(dirname(payload), `${basename(payload)}.payload.tar.gz`);
    run(['tar', ...(process.platform === 'win32' ? ['--force-local'] : []), '-czf', tarPath, '-C', payload, '.'], { code: 'ARCHIVE_FAILED' });
    if (!existsSync(passphraseFile)) {
      fail('PASSPHRASE_REQUIRED', 'passphrase file disappeared');
    }
    const stamp = new Date().toISOString().replace(/[:.]/g, '-');
    const target = join(outDir, `openerp-backup-${stamp}.enc`);
    run(['openssl', 'enc', '-aes-256-cbc', '-pbkdf2', '-salt', '-in', tarPath, '-out', target,
      '-pass', `file:${passphraseFile}`], { code: 'ENCRYPTION_FAILED' });
    console.log(`backup: OK archive=${target} sha256=${sha256(target)}`);
  } finally {
    rmSync(payload, { recursive: true, force: true });
  }
}

function decrypt(archivePath, targetDir) {
  requirePassphrase();
  if (!existsSync(archivePath)) {
    fail('ARCHIVE_MISSING', archivePath);
  }
  mkdirSync(targetDir, { recursive: true });
  run(['openssl', 'enc', '-d', '-aes-256-cbc', '-pbkdf2', '-in', archivePath, '-out',
    join(targetDir, 'payload.tar.gz'), '-pass', `file:${passphraseFile}`], { code: 'DECRYPTION_FAILED' });
  run(['tar', ...(process.platform === 'win32' ? ['--force-local'] : []), '-xzf',
    join(targetDir, 'payload.tar.gz'), '-C', targetDir], { code: 'ARCHIVE_INVALID' });
  const manifestPath = join(targetDir, 'manifest.json');
  if (!existsSync(manifestPath)) {
    fail('MANIFEST_MISSING', 'archive has no manifest.json');
  }
  const manifest = JSON.parse(readFileSync(manifestPath, 'utf8'));
  for (const file of manifest.files) {
    const target = join(targetDir, file.file);
    if (!existsSync(target) || sha256(target) !== file.sha256) {
      fail('CHECKSUM_MISMATCH', file.file);
    }
  }
  return { dir: targetDir, manifest };
}

function verify() {
  if (!archive) {
    fail('ARCHIVE_REQUIRED', 'provide --archive=<file.enc>');
  }
  const work = mkdtempSync(join(tmpdir(), 'openerp-verify-'));
  try {
    const { manifest } = decrypt(resolve(archive), work);
    console.log(`verify: OK files=${manifest.files.length} app=${manifest.app_version} flyway=${manifest.flyway_max_version}`);
  } finally {
    rmSync(work, { recursive: true, force: true });
  }
}

function restore() {
  if (!confirm) {
    fail('CONFIRMATION_REQUIRED', 'restore overwrites live data; pass --confirm');
  }
  if (!archive) {
    fail('ARCHIVE_REQUIRED', 'provide --archive=<file.enc>');
  }
  const work = mkdtempSync(join(tmpdir(), 'openerp-restore-'));
  try {
    const { manifest } = decrypt(resolve(archive), work);
    if (manifest.app_version !== APP_VERSION && !allowVersionMismatch) {
      fail('VERSION_MISMATCH', `archive ${manifest.app_version} != app ${APP_VERSION}; pass --allow-version-mismatch`);
    }
    const user = process.env.OPENERP_DB_USER || 'openerp';
    const db = targetDb || process.env.OPENERP_DB_NAME || 'openerp';
    const liveRestore = db === (process.env.OPENERP_DB_NAME || 'openerp');
    if (liveRestore) {
      run(['docker', 'compose', '-f', composeFile, 'stop', 'backend', 'web'], { code: 'STOP_FAILED' });
    } else {
      // Separate clean database: create it (idempotent) without touching live data.
      run(['docker', 'exec', dbContainer, 'psql', '-U', user, '-d', 'postgres', '-c',
        `CREATE DATABASE "${db}"`], { allowFailure: true });
    }
    const restoreDb = spawnSync('docker', ['exec', '-i', dbContainer, 'psql', '-U', user, '-d', db],
      { input: readFileSync(join(work, 'database.sql')), encoding: 'utf8' });
    if (restoreDb.status !== 0) {
      fail('DATABASE_RESTORE_FAILED', restoreDb.stderr || '');
    }
    for (const volume of volumes) {
      const file = join(work, 'volumes', `${volume}.tar.gz`);
      if (existsSync(file)) {
        run(['docker', 'run', '--rm', '-v', `${volume}:/data`, '-v', `${join(work, 'volumes')}:/backup:ro`,
          'postgres:16-alpine', 'tar', 'xzf', `/backup/${volume}.tar.gz`, '-C', '/data'],
        { code: 'VOLUME_RESTORE_FAILED' });
      }
    }
    if (liveRestore) {
      run(['docker', 'compose', '-f', composeFile, 'start', 'backend', 'web'], { code: 'START_FAILED' });
      let healthy = false;
      for (let attempt = 0; attempt < 60; attempt += 1) {
        const probe = spawnSync('curl', ['-fsS', '-o', '/dev/null',
          `${process.env.OPENERP_BASE_URL || 'http://127.0.0.1:8080'}/q/health/ready`]);
        if (probe.status === 0) {
          healthy = true;
          break;
        }
        spawnSync('sleep', ['2']);
      }
      if (!healthy) {
        fail('HEALTH_GATE_FAILED', 'backend did not become ready after restore');
      }
    } else {
      const counts = spawnSync('docker', ['exec', dbContainer, 'psql', '-U', user, '-d', db, '-t', '-A', '-c',
        "select (select count(*) from tenants)||'/'||(select count(*) from users)||'/'||(select count(*) from flyway_schema_history)"],
      { encoding: 'utf8' });
      if (counts.status !== 0) {
        fail('RESTORE_VERIFY_FAILED', String(counts.stderr || ''));
      }
      console.log(`restore: target_db=${db} counts(tenants/users/flyway)=${counts.stdout.trim()}`);
    }
    console.log(`restore: OK files=${manifest.files.length}`);
  } finally {
    rmSync(work, { recursive: true, force: true });
  }
}

if (command === 'backup') {
  backup();
} else if (command === 'verify') {
  verify();
} else if (command === 'restore') {
  restore();
} else {
  fail('USAGE', 'backup|verify|restore');
}
