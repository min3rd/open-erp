import { existsSync } from 'node:fs';
import { join, resolve } from 'node:path';
import {
  normalizedMigrationChecksumFile,
  readManifest,
  validateMigrationFilePath,
  writeManifest,
} from '../lib/manifest.js';

export async function checksumCommand(flags) {
  const fileArg = flags._?.[0];
  if (fileArg) {
    const target = resolve(fileArg);
    if (!existsSync(target)) {
      throw new Error(`migration file not found: ${fileArg}`);
    }
    const checksum = normalizedMigrationChecksumFile(target);
    if (flags.json) {
      console.log(JSON.stringify({ file: fileArg, checksum }, null, 2));
    } else {
      console.log(checksum);
    }
    return;
  }

  const dir = resolve(flags.dir || process.cwd());
  const manifest = readManifest(dir);
  const results = [];
  let updated = false;
  let failed = false;

  for (const migration of manifest.migrations || []) {
    if (!migration || typeof migration !== 'object') {
      continue;
    }
    const label = migration.version || migration.file || '(migration)';
    const upError = validateMigrationFilePath(migration.file, 'file', label);
    if (upError) {
      results.push({ version: migration.version, kind: 'up', file: migration.file, status: 'FAIL', message: upError });
      failed = true;
    } else {
      const upPath = join(dir, 'migrations', migration.file);
      if (!existsSync(upPath)) {
        results.push({ version: migration.version, kind: 'up', file: migration.file, status: 'MISSING' });
        failed = true;
      } else {
        const actual = normalizedMigrationChecksumFile(upPath);
        if (actual === migration.checksum) {
          results.push({ version: migration.version, kind: 'up', file: migration.file, status: 'OK', checksum: actual });
        } else if (flags.update) {
          migration.checksum = actual;
          updated = true;
          results.push({ version: migration.version, kind: 'up', file: migration.file, status: 'UPDATED', checksum: actual });
        } else {
          results.push({
            version: migration.version,
            kind: 'up',
            file: migration.file,
            status: 'MISMATCH',
            expected: migration.checksum,
            actual,
          });
          failed = true;
        }
      }
    }

    if (migration.rollback_file) {
      const downError = validateMigrationFilePath(migration.rollback_file, 'rollback_file', label);
      if (downError) {
        results.push({ version: migration.version, kind: 'down', file: migration.rollback_file, status: 'FAIL', message: downError });
        failed = true;
      } else {
        const downPath = join(dir, 'migrations', migration.rollback_file);
        if (!existsSync(downPath)) {
          results.push({ version: migration.version, kind: 'down', file: migration.rollback_file, status: 'MISSING' });
          failed = true;
        } else {
          const actual = normalizedMigrationChecksumFile(downPath);
          if (actual === migration.rollback_checksum) {
            results.push({ version: migration.version, kind: 'down', file: migration.rollback_file, status: 'OK', checksum: actual });
          } else if (flags.update) {
            migration.rollback_checksum = actual;
            updated = true;
            results.push({ version: migration.version, kind: 'down', file: migration.rollback_file, status: 'UPDATED', checksum: actual });
          } else {
            results.push({
              version: migration.version,
              kind: 'down',
              file: migration.rollback_file,
              status: 'MISMATCH',
              expected: migration.rollback_checksum,
              actual,
            });
            failed = true;
          }
        }
      }
    }
  }

  if (flags.update && updated && !failed) {
    writeManifest(dir, manifest);
  }

  if (flags.json) {
    console.log(JSON.stringify({ ok: !failed, updated: Boolean(flags.update && updated && !failed), results }, null, 2));
  } else {
    for (const item of results) {
      const detail = item.checksum || item.message || (item.actual ? `expected ${item.expected}, got ${item.actual}` : '');
      console.log(`  ${item.status} [${item.kind}] ${item.file}${detail ? ` ${detail}` : ''}`);
    }
    if (flags.update && updated && !failed) {
      console.log('Updated normalized migration checksums in plugin.json.');
    }
  }

  if (failed) {
    process.exitCode = 1;
  }
}
