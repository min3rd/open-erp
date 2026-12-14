import { cpSync, existsSync, mkdirSync, readFileSync } from 'node:fs';
import { join, resolve } from 'node:path';
import {
  normalizedMigrationChecksumFile,
  readManifest,
  validateMigrationFilePath,
  writeManifest,
} from '../lib/manifest.js';
import { projectFiles } from '../lib/templates.js';
import { writeFile } from '../lib/fsx.js';

const TEMPLATE_VERSION = '2.0.0';
const REQUIRED = [
  'plugin.json',
  'pom.xml',
  'src/main/resources/application.properties',
  'deploy/Dockerfile',
  '.gitignore',
];

export async function upgradeCommand(flags) {
  const dir = resolve(flags.dir || process.cwd());
  const manifest = readManifest(dir);
  const findings = inspect(dir, manifest);
  if (!flags.apply) {
    for (const item of findings) {
      console.log(`  ${item.status} ${item.file}${item.message ? `: ${item.message}` : ''}`);
    }
    if (findings.some((item) => item.status !== 'OK')) {
      console.log('upgrade --check found template work (use --apply to update the manifest/backup).');
      if (flags.check) {
        process.exitCode = 1;
      }
    } else {
      console.log(`Template ${TEMPLATE_VERSION} is up to date.`);
    }
    return;
  }

  const backup = join(dir, '.open-erp', `upgrade-${timestamp()}`);
  mkdirSync(backup, { recursive: true });
  cpSync(join(dir, 'plugin.json'), join(backup, 'plugin.json'));
  for (const item of findings) {
    if (item.status === 'MISSING') {
      continue;
    }
    const source = join(dir, item.file);
    if (existsSync(source)) {
      const target = join(backup, item.file);
      mkdirSync(join(target, '..'), { recursive: true });
      cpSync(source, target);
    }
  }
  manifest.schema_version = '2.1';
  if (!manifest.database) {
    manifest.database = {
      access: 'GATEWAY',
      schema: 'TENANT_PLUGIN',
      runtime_role: 'TENANT_PLUGIN',
      contract_version: '1.0',
      max_pool_size: 5,
      statement_timeout_ms: 3000,
      max_rows: 1000,
      read_replica: 'CONTROLLED',
    };
  }
  if (!Array.isArray(manifest.cross_plugin_reads)) {
    manifest.cross_plugin_reads = [];
  }
  upgradeMigrationMetadata(dir, manifest);
  manifest.template_version = TEMPLATE_VERSION;
  writeManifest(dir, manifest);
  const missing = findings.filter((entry) => entry.status === 'MISSING').map((entry) => entry.file);
  const template = projectFiles({
    id: manifest.id,
    name: manifest.name || manifest.id,
    description: manifest.description || manifest.name || manifest.id,
    packaging: manifest.packaging || 'image',
    platforms: Object.keys(manifest.platforms || {}).join(',') || 'desktop',
    withWeb: existsSync(join(dir, 'web')),
  });
  for (const file of missing) {
    if (template[file]) {
      writeFile(join(dir, file), template[file]);
      console.log(`  WROTE ${file} (from template 2.0)`);
    }
  }
  console.log(`Backup: ${backup}`);
  console.log(`Updated plugin.json template_version=${TEMPLATE_VERSION}; existing files were not overwritten.`);
  if (!flags.yes && process.stdin.isTTY) {
    console.log('Tip: pass --yes in automation.');
  }
}

function inspect(dir, manifest) {
  const findings = [];
  if (!['2.0', '2.1'].includes(manifest.schema_version)) {
    findings.push({ file: 'plugin.json', status: 'OUTDATED', message: 'schema_version must be 2.1 (or legacy 2.0)' });
  } else if (manifest.schema_version !== '2.1') {
    findings.push({ file: 'plugin.json', status: 'OUTDATED', message: 'schema_version 2.0 -> 2.1 (database/cross_plugin_reads)' });
  }
  if (!manifest.template_version) {
    findings.push({ file: 'plugin.json', status: 'OUTDATED', message: 'template_version is missing' });
  } else if (manifest.template_version !== TEMPLATE_VERSION) {
    findings.push({
      file: 'plugin.json',
      status: 'OUTDATED',
      message: `template_version ${manifest.template_version} -> ${TEMPLATE_VERSION}`,
    });
  }
  for (const file of REQUIRED) {
    if (!existsSync(join(dir, file))) {
      findings.push({ file, status: 'MISSING' });
    }
  }
  const pom = join(dir, 'pom.xml');
  if (existsSync(pom)) {
    const text = readFileSync(pom, 'utf8');
    for (const forbidden of ['hibernate-orm-panache', 'quarkus-jdbc-postgresql', 'quarkus-flyway', 'quarkus.datasource']) {
      if (text.includes(forbidden)) {
        findings.push({ file: 'pom.xml', status: 'CUSTOMIZED', message: `${forbidden} must be removed (zero-DB template)` });
      }
    }
  }
  for (const migration of manifest.migrations || []) {
    if (!migration || typeof migration !== 'object') {
      continue;
    }
    const label = migration.version || migration.file || '(migration)';
    if (typeof migration.destructive !== 'boolean' || typeof migration.requires_backup !== 'boolean') {
      findings.push({
        file: 'plugin.json',
        status: 'OUTDATED',
        message: `migration ${label}: missing destructive/requires_backup boolean metadata`,
      });
    } else if (migration.destructive === true && migration.requires_backup !== true) {
      findings.push({
        file: 'plugin.json',
        status: 'OUTDATED',
        message: `migration ${label}: destructive=true requires requires_backup=true`,
      });
    }
    if (migration.file && !validateMigrationFilePath(migration.file, 'file', label)) {
      const upPath = join(dir, 'migrations', migration.file);
      if (existsSync(upPath)) {
        const expected = normalizedMigrationChecksumFile(upPath);
        if (migration.checksum !== expected) {
          findings.push({
            file: `migrations/${migration.file}`,
            status: 'OUTDATED',
            message: 'checksum does not match normalized SHA-256 (UTF-8, BOM stripped, LF)',
          });
        }
      }
      if (!migration.rollback_file) {
        const sibling = siblingDownFile(migration.file);
        if (sibling && existsSync(join(dir, 'migrations', sibling))) {
          findings.push({
            file: `migrations/${sibling}`,
            status: 'OUTDATED',
            message: `rollback_file not linked in plugin.json for ${label}`,
          });
        }
      }
    }
    if (migration.rollback_file && !validateMigrationFilePath(migration.rollback_file, 'rollback_file', label)) {
      const downPath = join(dir, 'migrations', migration.rollback_file);
      if (existsSync(downPath)) {
        const expectedDown = normalizedMigrationChecksumFile(downPath);
        if (migration.rollback_checksum !== expectedDown) {
          findings.push({
            file: `migrations/${migration.rollback_file}`,
            status: 'OUTDATED',
            message: 'rollback_checksum does not match normalized SHA-256',
          });
        }
      }
    }
  }
  return findings;
}

function upgradeMigrationMetadata(dir, manifest) {
  if (!Array.isArray(manifest.migrations)) {
    return;
  }
  for (const migration of manifest.migrations) {
    if (!migration || typeof migration !== 'object') {
      continue;
    }
    const label = migration.version || migration.file || '(migration)';
    if (migration.file && !validateMigrationFilePath(migration.file, 'file', label)) {
      const upPath = join(dir, 'migrations', migration.file);
      if (existsSync(upPath)) {
        migration.checksum = normalizedMigrationChecksumFile(upPath);
      }
      if (!migration.rollback_file) {
        const sibling = siblingDownFile(migration.file);
        if (sibling && existsSync(join(dir, 'migrations', sibling))) {
          migration.rollback_file = sibling;
        }
      }
    }
    if (migration.rollback_file && !validateMigrationFilePath(migration.rollback_file, 'rollback_file', label)) {
      const downPath = join(dir, 'migrations', migration.rollback_file);
      if (existsSync(downPath)) {
        migration.rollback_checksum = normalizedMigrationChecksumFile(downPath);
      }
    }
    const destructive = migration.destructive === true;
    migration.destructive = destructive;
    migration.requires_backup = destructive ? true : migration.requires_backup === true;
  }
}

function siblingDownFile(fileName) {
  if (typeof fileName !== 'string' || !fileName.endsWith('.sql') || fileName.endsWith('.down.sql')) {
    return null;
  }
  return `${fileName.slice(0, -4)}.down.sql`;
}

function timestamp() {
  return new Date().toISOString().replace(/[:.]/g, '-');
}
