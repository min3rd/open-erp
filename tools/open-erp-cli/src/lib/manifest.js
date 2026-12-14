import { existsSync, readFileSync, writeFileSync } from 'node:fs';
import { join, posix, resolve, sep, win32 } from 'node:path';
import { isValidSemver } from './semver.js';
import {
  normalizeMigrationText,
  normalizedMigrationChecksum,
  normalizedMigrationChecksumFile,
} from './checksum.js';

export {
  normalizeMigrationText,
  normalizedMigrationChecksum,
  normalizedMigrationChecksumFile,
};

export const PLUGIN_KEY_PATTERN = /^[a-z][a-z0-9-]{2,49}$/;
export const PERMISSION_PATTERN = /^[a-z][a-z0-9-]*:[a-z][a-z0-9-]*:[a-z][a-z0-9-]*$/;
export const RESERVED_KEYS = new Set(['core', 'iam', 'platform', 'organization', 'plugins']);
export const RENDER_MODES = new Set(['WEB_COMPONENT', 'MODULE_FEDERATION']);
export const SCHEMA_VERSIONS = new Set(['2.0', '2.1']);
export const SUPPORTED_CONTRACT_VERSIONS = new Set(['1.0']);
export const CROSS_PLUGIN_CONTRACT_MISSING = 'PLUGIN_CROSS_PLUGIN_CONTRACT_MISSING';
export const MIGRATION_CHECKSUM_PATTERN = /^sha256:[a-f0-9]{64}$/;
export const MIGRATION_CHECKSUM_MISMATCH = 'PLUGIN_MIGRATION_CHECKSUM_MISMATCH';
export const MIGRATION_ROLLBACK_MISSING = 'PLUGIN_MIGRATION_ROLLBACK_MISSING';
export const MIGRATION_BACKUP_PROOF_REQUIRED = 'PLUGIN_DB_BACKUP_PROOF_REQUIRED';
export const MIGRATION_VERSION_DUPLICATE = 'PLUGIN_DATA_MIGRATION_VERSION_DUPLICATE';
export const MIGRATION_FILE_INVALID = 'PLUGIN_DATA_MIGRATION_FILE_INVALID';

export function readManifest(projectDir) {
  const path = join(projectDir, 'plugin.json');
  if (!existsSync(path)) {
    throw new Error(`plugin.json not found in ${projectDir}`);
  }
  return JSON.parse(readFileSync(path, 'utf8'));
}

export function writeManifest(projectDir, manifest) {
  writeFileSync(join(projectDir, 'plugin.json'), `${JSON.stringify(manifest, null, 2)}\n`, 'utf8');
}

export function validateManifest(manifest, options = {}) {
  const errors = [];
  if (!manifest || typeof manifest !== 'object') {
    errors.push('manifest must be a JSON object');
    return errors;
  }
  const key = manifest.id || manifest.plugin_key;
  if (!key || !PLUGIN_KEY_PATTERN.test(key)) {
    errors.push('id/plugin_key must be lowercase kebab-case (3-50 chars)');
  } else if (RESERVED_KEYS.has(key)) {
    errors.push(`id/plugin_key "${key}" is reserved`);
  }
  if (!isValidSemver(manifest.version)) {
    errors.push('version must be SemVer MAJOR.MINOR.PATCH');
  }
  const schemaVersion = manifest.schema_version || '2.0';
  if (!SCHEMA_VERSIONS.has(schemaVersion)) {
    errors.push(`schema_version must be "2.0" or "2.1" (got ${schemaVersion})`);
  }
  if (schemaVersion === '2.1' && !manifest.database) {
    errors.push('PLUGIN_DATA_MANIFEST_INVALID: schema_version 2.1 requires a database block');
  }
  if (schemaVersion === '2.1' && !Array.isArray(manifest.cross_plugin_reads)) {
    errors.push(`${CROSS_PLUGIN_CONTRACT_MISSING}: schema_version 2.1 requires cross_plugin_reads array`);
  }
  if (manifest.database !== undefined) {
    errors.push(...validateDatabase(manifest.database));
  }
  if (manifest.cross_plugin_reads !== undefined) {
    errors.push(...validateCrossPluginReads(manifest.cross_plugin_reads));
  }
  if (!manifest.core_version_compatibility) {
    errors.push('core_version_compatibility is required');
  }
  for (const permission of manifest.permissions || []) {
    const code = typeof permission === 'string' ? permission : permission.code;
    if (!PERMISSION_PATTERN.test(code || '')) {
      errors.push(`invalid permission code: ${code}`);
    }
  }
  const entities = manifest.entities || [];
  const seenEntities = new Set();
  const seenTables = new Set();
  const fieldTypes = new Set(['string', 'text', 'int', 'integer', 'long', 'decimal', 'number',
    'bool', 'date', 'datetime', 'time', 'enum', 'json', 'uuid']);
  const fieldsByName = new Map();
  for (const entity of entities) {
    if (!entity || !entity.name) {
      errors.push('every entity needs a name');
      continue;
    }
    if (!/^[A-Z][A-Za-z0-9]{1,63}$/.test(entity.name)) {
      errors.push(`invalid entity name: ${entity.name}`);
    }
    if (seenEntities.has(entity.name)) {
      errors.push(`duplicate entity: ${entity.name}`);
    }
    seenEntities.add(entity.name);
    if (!entity.table || !/^[a-z][a-z0-9_]*$/.test(entity.table)) {
      errors.push(`entity ${entity.name}: table must be snake_case`);
    } else if (seenTables.has(entity.table)) {
      errors.push(`duplicate entity table: ${entity.table}`);
    }
    seenTables.add(entity.table);
    const seenFields = new Set();
    fieldsByName.set(entity.name, new Set());
    for (const field of entity.fields || []) {
      if (!field.name || !/^[a-z][a-z0-9_]*$/.test(field.name)) {
        errors.push(`entity ${entity.name}: field must be snake_case`);
      } else if (seenFields.has(field.name)) {
        errors.push(`duplicate field ${entity.name}.${field.name}`);
      }
      seenFields.add(field.name);
      fieldsByName.get(entity.name).add(field.name);
      if (field.type && !fieldTypes.has(field.type)) {
        errors.push(`entity ${entity.name}: invalid field type ${field.type}`);
      }
      if (field.type === 'enum' && (!Array.isArray(field.enum_values) || field.enum_values.length === 0)) {
        errors.push(`entity ${entity.name}.${field.name}: enum_values required`);
      }
    }
    for (const validator of entity.validators || []) {
      if (!validator.field || !seenFields.has(validator.field)) {
        errors.push(`entity ${entity.name}: validator references unknown field ${validator.field}`);
      }
      if (!validator.rule) {
        errors.push(`entity ${entity.name}: validator requires a rule`);
      }
    }
  }
  for (const relation of manifest.relations || []) {
    if (!relation.name || !relation.target || !relation.type || !relation.storage) {
      errors.push('relation requires name, type, target and storage');
      continue;
    }
    if (!/^[a-z][a-z0-9_]*$/.test(relation.name)) {
      errors.push(`invalid relation name: ${relation.name}`);
    }
    if (relation.owner_entity && !seenEntities.has(relation.owner_entity)) {
      errors.push(`relation ${relation.name}: unknown owner_entity ${relation.owner_entity}`);
    }
    if (!['self.', 'core.', 'plugin:'].some((prefix) => relation.target.startsWith(prefix))) {
      errors.push(`invalid relation target: ${relation.target}`);
    }
    if (relation.target.startsWith('self.')) {
      const target = relation.target.slice('self.'.length);
      if (!seenEntities.has(target)) {
        errors.push(`relation ${relation.name}: unknown self target ${target}`);
      }
    }
    if (relation.target.startsWith('self.') && relation.storage === 'SOFT_REF') {
      errors.push(`relation ${relation.name}: self target must use FK storage`);
    }
    if (!relation.target.startsWith('self.') && relation.storage === 'FK') {
      errors.push(`relation ${relation.name}: cross-plugin/core target must use SOFT_REF`);
    }
  }
  if (manifest.migrations !== undefined) {
    errors.push(...validateMigrations(manifest.migrations, options));
  }
  const screens = (manifest.ui_manifest || {}).screens || [];
  const seenRoutes = new Set();
  for (const screen of screens) {
    if (!screen.route || seenRoutes.has(screen.route)) {
      errors.push(`ui screen route is missing or duplicated: ${screen.route || '(empty)'}`);
    }
    seenRoutes.add(screen.route);
    const mode = (screen.render_mode || 'WEB_COMPONENT').toUpperCase();
    if (!RENDER_MODES.has(mode)) {
      errors.push(`ui screen ${screen.route}: invalid render_mode ${screen.render_mode}`);
    }
    if (mode === 'WEB_COMPONENT' && !screen.tag_name) {
      errors.push(`ui screen ${screen.route}: tag_name is required for WEB_COMPONENT`);
    }
  }
  for (const contribution of (manifest.ui_manifest || {}).contributions || []) {
    if (!contribution.slot) {
      errors.push('ui contribution requires a slot');
    } else if (!/^[a-z][a-z0-9-]*(\.[a-z][a-z0-9-]*)+$/.test(contribution.slot)) {
      errors.push(`invalid slot syntax: ${contribution.slot}`);
    }
    const mode = (contribution.render_mode || 'WEB_COMPONENT').toUpperCase();
    if (!RENDER_MODES.has(mode)) {
      errors.push(`invalid render_mode: ${contribution.render_mode}`);
    }
    if (mode === 'WEB_COMPONENT' && !contribution.tag_name) {
      errors.push(`ui contribution ${contribution.id || contribution.slot}: tag_name is required for WEB_COMPONENT`);
    }
  }
  for (const query of manifest.queries || []) {
    if (!query.id || !query.entity || !query.operation) {
      errors.push('query requires id, entity and operation');
      continue;
    }
    if (query.entity && !seenEntities.has(query.entity)) {
      errors.push(`query ${query.id}: unknown entity ${query.entity}`);
    }
    if (!['READ', 'WRITE'].includes(query.mode || 'READ')) {
      errors.push(`query ${query.id}: mode must be READ or WRITE`);
    }
    if (query.mode === 'WRITE' && ['INSERT', 'UPDATE'].includes(query.operation) && !query.values) {
      errors.push(`query ${query.id}: ${query.operation} query requires values`);
    }
    if (['UPDATE', 'DELETE'].includes(query.operation) && !(query.filters || []).length) {
      errors.push(`query ${query.id}: ${query.operation} requires filters`);
    }
  }
  for (const crud of (manifest.ui_manifest || {}).crud || []) {
    const fields = fieldsByName.get(crud.entity);
    if (!fields) {
      errors.push(`ui crud: unknown entity ${crud.entity}`);
      continue;
    }
    for (const column of crud.columns || []) {
      if (!fields.has(column)) {
        errors.push(`ui crud ${crud.entity}: unknown column ${column}`);
      }
    }
    for (const field of crud.form_fields || []) {
      if (!fields.has(field)) {
        errors.push(`ui crud ${crud.entity}: unknown form field ${field}`);
      }
    }
  }
  return errors;
}

const DATABASE_ACCESS = new Set(['DIRECT', 'GATEWAY']);
const READ_REPLICA_MODES = new Set(['CONTROLLED', 'DISABLED']);
const DATA_CLASSIFICATIONS = new Set(['PUBLIC', 'INTERNAL', 'PII', 'SENSITIVE']);
const CONTRACT_PATTERN = /^[a-z][a-z0-9_]{1,119}$/;
const CONTRACT_VIEW_PATTERN = /^api_[a-z0-9_]+_v$/;
const COLUMN_PATTERN = /^[a-z][a-z0-9_]*$/;

/** Manifest 2.1 database demand: pool/quota/replica only, never credentials. */
export function validateDatabase(database) {
  const errors = [];
  if (!database || typeof database !== 'object' || Array.isArray(database)) {
    return ['PLUGIN_DATA_MANIFEST_INVALID: database must be an object'];
  }
  const access = String(database.access || 'GATEWAY').toUpperCase();
  if (!DATABASE_ACCESS.has(access)) {
    errors.push('PLUGIN_DATA_MANIFEST_INVALID: database.access must be DIRECT or GATEWAY');
  }
  if (String(database.schema || 'TENANT_PLUGIN').toUpperCase() !== 'TENANT_PLUGIN') {
    errors.push('PLUGIN_DATA_MANIFEST_INVALID: database.schema must be TENANT_PLUGIN');
  }
  if (String(database.runtime_role || 'TENANT_PLUGIN').toUpperCase() !== 'TENANT_PLUGIN') {
    errors.push('PLUGIN_DATA_MANIFEST_INVALID: database.runtime_role must be TENANT_PLUGIN');
  }
  if (!SUPPORTED_CONTRACT_VERSIONS.has(String(database.contract_version || '1.0'))) {
    errors.push('PLUGIN_DB_CONTRACT_UNSUPPORTED: database.contract_version must be 1.0');
  }
  const maxPool = database.max_pool_size ?? 5;
  if (!Number.isInteger(maxPool) || maxPool < 1 || maxPool > 100) {
    errors.push('PLUGIN_DATA_MANIFEST_INVALID: database.max_pool_size must be an integer 1..100');
  }
  const timeout = database.statement_timeout_ms ?? 3000;
  if (!Number.isInteger(timeout) || timeout < 1 || timeout > 600000) {
    errors.push('PLUGIN_DATA_MANIFEST_INVALID: database.statement_timeout_ms must be 1..600000');
  }
  const maxRows = database.max_rows ?? 1000;
  if (!Number.isInteger(maxRows) || maxRows < 1 || maxRows > 1000000) {
    errors.push('PLUGIN_DATA_MANIFEST_INVALID: database.max_rows must be between 1 and 1000000');
  }
  if (!READ_REPLICA_MODES.has(String(database.read_replica || 'CONTROLLED').toUpperCase())) {
    errors.push('PLUGIN_DATA_MANIFEST_INVALID: database.read_replica must be CONTROLLED or DISABLED');
  }
  for (const key of ['password', 'secret', 'credential', 'username', 'dsn', 'url']) {
    if (Object.hasOwn(database, key)) {
      errors.push(`PLUGIN_DATA_MANIFEST_INVALID: database.${key} is forbidden; credentials are issued at runtime`);
    }
  }
  return errors;
}

/** Manifest 2.1 cross-plugin allowlist; any gap fails closed. */
export function validateCrossPluginReads(reads) {
  const errors = [];
  if (!Array.isArray(reads)) {
    return [`${CROSS_PLUGIN_CONTRACT_MISSING}: cross_plugin_reads must be an array`];
  }
  const seen = new Set();
  for (const [index, read] of reads.entries()) {
    const ref = `cross_plugin_reads[${index}]`;
    if (!read || typeof read !== 'object' || Array.isArray(read)) {
      errors.push(`${CROSS_PLUGIN_CONTRACT_MISSING}: ${ref} must be an object`);
      continue;
    }
    const producer = typeof read.producer === 'string' ? read.producer.trim() : '';
    if (!PLUGIN_KEY_PATTERN.test(producer) || producer === 'core') {
      errors.push(`${CROSS_PLUGIN_CONTRACT_MISSING}: ${ref}.producer is required and must be a plugin key`);
    }
    const contract = typeof read.contract === 'string' ? read.contract.trim() : '';
    if (!CONTRACT_PATTERN.test(contract)) {
      errors.push(`${CROSS_PLUGIN_CONTRACT_MISSING}: ${ref}.contract is required (snake_case)`);
    }
    const view = typeof read.view === 'string' ? read.view.trim() : '';
    if (!CONTRACT_VIEW_PATTERN.test(view)) {
      errors.push(`${CROSS_PLUGIN_CONTRACT_MISSING}: ${ref}.view is required (api_<name>_v)`);
    }
    const version = typeof read.version === 'string' ? read.version.trim() : '';
    if (!SUPPORTED_CONTRACT_VERSIONS.has(version)) {
      errors.push(`${CROSS_PLUGIN_CONTRACT_MISSING}: ${ref}.version is required and must be 1.0`);
    }
    const columns = read.columns;
    if (!Array.isArray(columns) || columns.length === 0) {
      errors.push(`${CROSS_PLUGIN_CONTRACT_MISSING}: ${ref}.columns is required`);
    } else {
      const seenColumns = new Set();
      for (const column of columns) {
        if (typeof column !== 'string' || column === '*' || !COLUMN_PATTERN.test(column)) {
          errors.push(`${CROSS_PLUGIN_CONTRACT_MISSING}: ${ref}.columns has invalid column ${column}`);
        } else if (seenColumns.has(column)) {
          errors.push(`${CROSS_PLUGIN_CONTRACT_MISSING}: ${ref}.columns has duplicate column ${column}`);
        }
        seenColumns.add(column);
      }
    }
    if (read.data_classification !== undefined
        && !DATA_CLASSIFICATIONS.has(String(read.data_classification).toUpperCase())) {
      errors.push(`${CROSS_PLUGIN_CONTRACT_MISSING}: ${ref}.data_classification is invalid`);
    }
    const key = `${producer}/${contract}`;
    if (seen.has(key)) {
      errors.push(`${CROSS_PLUGIN_CONTRACT_MISSING}: duplicate contract ${key}`);
    }
    seen.add(key);
  }
  return errors;
}

/**
 * Validates a single migration filename (`file` or `rollback_file`).
 * Rejects path traversal (`..`), absolute paths, NUL bytes, and nested directories.
 */
export function validateMigrationFilePath(value, fieldName, label) {
  if (typeof value !== 'string' || !value.trim()) {
    return `${MIGRATION_FILE_INVALID}: migration ${label} ${fieldName} must be a non-empty string`;
  }
  if (value.includes('\0')) {
    return `${MIGRATION_FILE_INVALID}: migration ${label} ${fieldName} contains invalid NUL character`;
  }
  if (posix.isAbsolute(value) || win32.isAbsolute(value) || /^[A-Za-z]:/.test(value)) {
    return `${MIGRATION_FILE_INVALID}: migration ${label} ${fieldName} "${value}" must not be an absolute path`;
  }
  const segments = value.split(/[/\\]/);
  if (value === '.' || value === '..' || segments.includes('..')) {
    return `${MIGRATION_FILE_INVALID}: migration ${label} ${fieldName} "${value}" contains path traversal`;
  }
  if (value.includes('/') || value.includes('\\')) {
    return `${MIGRATION_FILE_INVALID}: migration ${label} ${fieldName} "${value}" must be a basename`;
  }
  return null;
}

/**
 * Validates manifest 2.1 migration metadata (DES-DB-S21-001 §10.1-§10.4 & TASK-606):
 * - Unique SemVer versions
 * - Safe basename paths (no traversal / absolute path)
 * - Normalized SHA-256 `checksum` format and on-disk match (when projectDir is given)
 * - Fail-closed `rollback_file` + `rollback_checksum` pairing and on-disk match
 * - Boolean `destructive`, `requires_backup`, `transactional` and backup proof invariants
 */
export function validateMigrations(migrations, options = {}) {
  const errors = [];
  if (!Array.isArray(migrations)) {
    return ['PLUGIN_DATA_MIGRATION_INVALID: migrations must be an array'];
  }
  const projectDir = options?.projectDir ? resolve(options.projectDir) : null;
  const migrationsRoot = projectDir ? resolve(projectDir, 'migrations') : null;
  const seenVersions = new Set();

  for (const [index, migration] of migrations.entries()) {
    const fallbackLabel = `#${index}`;
    if (!migration || typeof migration !== 'object' || Array.isArray(migration)) {
      errors.push(`PLUGIN_DATA_MIGRATION_INVALID: migration ${fallbackLabel} must be an object`);
      continue;
    }
    const label = migration.version || migration.file || fallbackLabel;

    if (typeof migration.version !== 'string' || !isValidSemver(migration.version)) {
      errors.push(`PLUGIN_DATA_MIGRATION_VERSION_INVALID: migration ${label} version must be SemVer MAJOR.MINOR.PATCH`);
    } else {
      const version = migration.version.trim();
      if (seenVersions.has(version)) {
        errors.push(`${MIGRATION_VERSION_DUPLICATE}: duplicate migration version ${version}`);
      }
      seenVersions.add(version);
    }

    let validUpFile = false;
    if (!migration.file || !migration.checksum) {
      errors.push(`migration ${label}: requires file and checksum`);
    }
    if (migration.file !== undefined && migration.file !== null && migration.file !== '') {
      const fileError = validateMigrationFilePath(migration.file, 'file', label);
      if (fileError) {
        errors.push(fileError);
      } else {
        validUpFile = true;
      }
    }

    let validUpChecksum = false;
    if (migration.checksum !== undefined && migration.checksum !== null && migration.checksum !== '') {
      if (typeof migration.checksum !== 'string' || !MIGRATION_CHECKSUM_PATTERN.test(migration.checksum)) {
        errors.push(`migration ${migration.file || label}: checksum must be sha256:<64 hex>`);
      } else {
        validUpChecksum = true;
      }
    }

    const hasRollbackFile = migration.rollback_file !== undefined && migration.rollback_file !== null;
    const hasRollbackChecksum = migration.rollback_checksum !== undefined && migration.rollback_checksum !== null;
    let validRollbackFile = false;
    let validRollbackChecksum = false;

    if (hasRollbackFile) {
      const rollbackError = validateMigrationFilePath(migration.rollback_file, 'rollback_file', label);
      if (rollbackError) {
        errors.push(rollbackError);
      } else if (validUpFile && migration.rollback_file === migration.file) {
        errors.push(`${MIGRATION_FILE_INVALID}: migration ${label} rollback_file must differ from file`);
      } else {
        validRollbackFile = true;
      }
      if (!hasRollbackChecksum) {
        errors.push(`${MIGRATION_ROLLBACK_MISSING}: migration ${label} declares rollback_file without rollback_checksum`);
      }
    }

    if (hasRollbackChecksum) {
      if (typeof migration.rollback_checksum !== 'string' || !MIGRATION_CHECKSUM_PATTERN.test(migration.rollback_checksum)) {
        errors.push(`migration ${migration.rollback_file || label}: rollback_checksum must be sha256:<64 hex>`);
      } else {
        validRollbackChecksum = true;
      }
      if (!hasRollbackFile) {
        errors.push(`${MIGRATION_ROLLBACK_MISSING}: migration ${label} declares rollback_checksum without rollback_file`);
      }
    }

    if (migration.destructive !== undefined && typeof migration.destructive !== 'boolean') {
      errors.push(`migration ${label}: destructive must be a boolean`);
    }
    if (migration.requires_backup !== undefined && typeof migration.requires_backup !== 'boolean') {
      errors.push(`migration ${label}: requires_backup must be a boolean`);
    }
    if (migration.transactional !== undefined && typeof migration.transactional !== 'boolean') {
      errors.push(`migration ${label}: transactional must be a boolean`);
    }
    if (migration.destructive === true && migration.requires_backup !== true) {
      errors.push(`${MIGRATION_BACKUP_PROOF_REQUIRED}: migration ${label} sets destructive=true and requires requires_backup=true`);
    }
    if (migration.transactional === false && migration.requires_backup !== true) {
      errors.push(`${MIGRATION_BACKUP_PROOF_REQUIRED}: migration ${label} sets transactional=false and requires requires_backup=true`);
    }

    if (migrationsRoot && validUpFile) {
      const fullPath = resolve(migrationsRoot, migration.file);
      if (!fullPath.startsWith(`${migrationsRoot}${sep}`)) {
        errors.push(`${MIGRATION_FILE_INVALID}: migration ${label} file escapes migrations directory`);
      } else if (!existsSync(fullPath)) {
        errors.push(`migration file missing: migrations/${migration.file}`);
      } else if (validUpChecksum) {
        const actual = normalizedMigrationChecksumFile(fullPath);
        if (actual !== migration.checksum) {
          errors.push(`${MIGRATION_CHECKSUM_MISMATCH}: migration ${migration.file}: checksum mismatch`);
        }
      }
    }

    if (migrationsRoot && validRollbackFile) {
      const rollbackPath = resolve(migrationsRoot, migration.rollback_file);
      if (!rollbackPath.startsWith(`${migrationsRoot}${sep}`)) {
        errors.push(`${MIGRATION_FILE_INVALID}: migration ${label} rollback_file escapes migrations directory`);
      } else if (!existsSync(rollbackPath)) {
        errors.push(`${MIGRATION_ROLLBACK_MISSING}: rollback file missing: migrations/${migration.rollback_file}`);
      } else if (validRollbackChecksum) {
        const actualRollback = normalizedMigrationChecksumFile(rollbackPath);
        if (actualRollback !== migration.rollback_checksum) {
          errors.push(`${MIGRATION_CHECKSUM_MISMATCH}: migration ${migration.rollback_file}: rollback_checksum mismatch`);
        }
      }
    }
  }

  return errors;
}
