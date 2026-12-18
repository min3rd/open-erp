#!/usr/bin/env node
/**
 * `npm run sme:backup` — logical PostgreSQL backup (pg_dump -Fc) + sha256.
 *
 * Writes backups/openerp-<UTC timestamp>.dump and .dump.sha256, then verifies
 * the archive with `pg_restore --list` inside the postgres container.
 * Never prints database passwords.
 *
 * Usage: node scripts/sme/backup.mjs [--out-dir=backups] [--help]
 */
import { createHash } from 'node:crypto';
import { mkdirSync, writeFileSync } from 'node:fs';
import { basename, join, resolve } from 'node:path';

import {
  argValue,
  BACKUPS_DIR,
  dbConfig,
  ensureDocker,
  fail,
  hasHelp,
  log,
  redact,
  relToRoot,
  requireContainerRunning,
  spawnRaw,
} from './lib/common.mjs';

const args = process.argv.slice(2);

if (hasHelp(args)) {
  console.log(`Usage: node scripts/sme/backup.mjs [options]

Options:
  --out-dir <dir>   Output directory (default: backups/)
  --help            Show this help

Creates an uncompressed-format custom pg_dump (-Fc), writes a .sha256 sidecar
and verifies the archive is readable with pg_restore --list.`);
  process.exit(0);
}

function main() {
  ensureDocker();
  const pg = requireContainerRunning('postgres-primary');
  const { user, name: dbName } = dbConfig();
  const outDir = resolve(argValue(args, 'out-dir', BACKUPS_DIR));
  mkdirSync(outDir, { recursive: true });

  const stamp = new Date().toISOString().replace(/[:.]/g, '-');
  const dumpPath = join(outDir, `openerp-${stamp}.dump`);
  const checksumPath = `${dumpPath}.sha256`;

  log(`dumping database "${dbName}" (user "${user}")...`);
  const dump = spawnRaw('docker', ['exec', pg, 'pg_dump', '-U', user, '-d', dbName, '-Fc'], {
    stdio: ['ignore', 'pipe', 'pipe'],
    encoding: 'buffer',
    maxBuffer: 1024 * 1024 * 1024,
  });
  if (dump.error) {
    fail('DATABASE_DUMP_FAILED', `Cannot run pg_dump: ${dump.error.message}`);
  }
  if (dump.status !== 0) {
    const stderr = Buffer.isBuffer(dump.stderr) ? dump.stderr.toString('utf8') : String(dump.stderr ?? '');
    fail('DATABASE_DUMP_FAILED', redact(stderr.trim() || `pg_dump exited with code ${dump.status}`));
  }
  if (!dump.stdout || dump.stdout.length === 0) {
    fail('DATABASE_DUMP_FAILED', 'pg_dump produced an empty archive');
  }

  writeFileSync(dumpPath, dump.stdout, { mode: 0o600 });
  const sha256 = createHash('sha256').update(dump.stdout).digest('hex');
  writeFileSync(checksumPath, `${sha256}  ${basename(dumpPath)}\n`);

  // Verify the archive is readable by pg_restore before reporting success.
  const verify = spawnRaw('docker', ['exec', '-i', pg, 'pg_restore', '--list'], {
    stdio: ['pipe', 'pipe', 'pipe'],
    encoding: 'utf8',
    input: dump.stdout,
    maxBuffer: 1024 * 1024 * 256,
  });
  if (verify.error || verify.status !== 0 || !(verify.stdout || '').trim()) {
    fail(
      'ARCHIVE_VERIFY_FAILED',
      redact(String(verify.stderr || verify.error?.message || 'pg_restore --list could not read the dump').trim()),
    );
  }

  const fileForUser = relToRoot(dumpPath);
  console.log(`backup: OK file=${fileForUser} sha256=${sha256} bytes=${dump.stdout.length}`);
  log(`checksum written: ${relToRoot(checksumPath)}`);
  log(`archive verified with pg_restore --list (${verify.stdout.split('\n').length} lines)`);
}

try {
  main();
} catch (error) {
  if (error?.code === 'ERR_SCRIPT_EXIT') {
    throw error;
  }
  fail('UNEXPECTED', redact(error?.message ?? String(error)));
}
