#!/usr/bin/env node
/**
 * Sprint 20 / AC-S20-07 (BUG-311, BUG-312, BUG-318): distribution guard.
 *
 * Fails when an on-premise distribution contains signing keys or the dev
 * credentials listed in the sprint confirmation:
 *   - any `*.pem` / `*.key` file (JWT or TLS material) and any PEM private-key
 *     block inside a text file or JAR entry;
 *   - `openerp_dev_password`, `openerp_redis_password`, `changeit`,
 *     `dev-fanout-token`, `openerp/openerp`;
 *   - a non-environment literal for the AES key, plugin master key, MinIO
 *     credentials, datasource passwords or read-only datasource passwords.
 *
 * The guard reads JAR/ZIP central directories directly (deflate via zlib) so a
 * compressed `application.properties` cannot hide a secret.
 *
 * Usage:
 *   node scripts/onprem/check-distribution.mjs [dir ...]
 * Exit codes: 0 = OK, 1 = violation, 2 = usage/IO.
 */
import { createHash } from 'node:crypto';
import { readFileSync, readdirSync, statSync } from 'node:fs';
import { extname, join, relative, resolve } from 'node:path';
import { inflateRawSync } from 'node:zlib';

const DEFAULT_TARGETS = ['deployments/onprem/backend-bundle/target/quarkus-app'];

const DENYLIST = [
  'openerp_dev_password',
  'openerp_redis_password',
  'changeit',
  'dev-fanout-token',
  'openerp/openerp',
  'openerp_minio_secret',
];

const TEXT_EXTENSIONS = new Set([
  '.properties', '.json', '.xml', '.yml', '.yaml', '.txt', '.sh', '.conf',
  '.js', '.mjs', '.html', '.css', '.sql', '.env', '.pem', '.key',
]);

/**
 * Literal (non-placeholder) assignments for secrets that must come from a
 * mounted file or environment at runtime. A value starting with `${` is a
 * config expression and is allowed.
 */
const SECRET_ASSIGNMENTS = [
  /^\s*quarkus\.datasource\.password\s*=\s*(?!\$\{)(\S+)\s*$/m,
  /^\s*quarkus\.datasource\.read\.password\s*=\s*(?!\$\{)(\S+)\s*$/m,
  /^\s*openerp\.security\.aes-key\s*=\s*(?!\$\{)(\S+)\s*$/m,
  /^\s*openerp\.plugin\.credentials\.master-key\s*=\s*(?!\$\{)(\S+)\s*$/m,
  /^\s*openerp\.storage\.minio\.(access-key|secret-key)\s*=\s*(?!\$\{)(\S+)\s*$/m,
  /^\s*openerp\.datasource\.dedicated\.(username|password)\s*=\s*(?!\$\{)(\S+)\s*$/m,
  /^\s*openerp\.datasource\.dedicated\.admin-(username|password)\s*=\s*(?!\$\{)(\S+)\s*$/m,
  /^\s*openerp\.plugin\.runtime\.redis-hosts\s*=\s*(?!\$\{)(\S+:\S+@\S+)\s*$/m,
  /^\s*quarkus\.redis\.hosts\s*=\s*(?!\$\{)(\S+:\S+@\S+)\s*$/m,
];

const PEM_PRIVATE = /-----BEGIN (?:RSA |EC |ENCRYPTED )?PRIVATE KEY-----/;
const PEM_PUBLIC = /-----BEGIN PUBLIC KEY-----/;

function fail(code, message, file) {
  const location = file ? ` [${file}]` : '';
  console.error(`check-distribution: FAIL ${code}${location}: ${message}`);
  process.exitCode = 1;
}

function scanText(text, label) {
  for (const literal of DENYLIST) {
    if (text.includes(literal)) {
      fail('SECRET_LITERAL', `denylisted dev credential "${literal}"`, label);
    }
  }
  if (PEM_PRIVATE.test(text)) {
    fail('PRIVATE_KEY', 'PEM private key block', label);
  }
  if (PEM_PUBLIC.test(text)) {
    fail('SIGNING_KEY', 'PEM public key block', label);
  }
  if (label.endsWith('.properties')) {
    for (const pattern of SECRET_ASSIGNMENTS) {
      if (pattern.test(text)) {
        fail('SECRET_LITERAL', `literal secret assignment (${pattern.source})`, label);
      }
    }
  }
}

function textLike(name) {
  return TEXT_EXTENSIONS.has(extname(name).toLowerCase()) || name.endsWith('application.properties');
}

/* ------------------------------------------------------------------ */
/* Minimal ZIP reader (stored/deflated) - no third-party dependency.   */
/* ------------------------------------------------------------------ */

function readZipEntries(buffer, label) {
  const eocd = findEndOfCentralDirectory(buffer);
  if (eocd < 0) {
    return null;
  }
  const entryCount = buffer.readUInt16LE(eocd + 10);
  const centralOffset = buffer.readUInt32LE(eocd + 16);
  const entries = [];
  let pointer = centralOffset;
  for (let index = 0; index < entryCount; index += 1) {
    if (buffer.readUInt32LE(pointer) !== 0x02014b50) {
      break;
    }
    const method = buffer.readUInt16LE(pointer + 10);
    const compressedSize = buffer.readUInt32LE(pointer + 20);
    const uncompressedSize = buffer.readUInt32LE(pointer + 24);
    const nameLength = buffer.readUInt16LE(pointer + 28);
    const extraLength = buffer.readUInt16LE(pointer + 30);
    const commentLength = buffer.readUInt16LE(pointer + 32);
    const localOffset = buffer.readUInt32LE(pointer + 42);
    const name = buffer.toString('utf8', pointer + 46, pointer + 46 + nameLength);
    entries.push({ name, method, compressedSize, uncompressedSize, localOffset, label });
    pointer += 46 + nameLength + extraLength + commentLength;
  }
  return entries;
}

function findEndOfCentralDirectory(buffer) {
  const minimum = Math.max(0, buffer.length - 66_000);
  for (let offset = buffer.length - 22; offset >= minimum; offset -= 1) {
    if (buffer.readUInt32LE(offset) === 0x06054b50) {
      return offset;
    }
  }
  return -1;
}

function entryData(buffer, entry) {
  const pointer = entry.localOffset;
  if (buffer.readUInt32LE(pointer) !== 0x04034b50) {
    return null;
  }
  const nameLength = buffer.readUInt16LE(pointer + 26);
  const extraLength = buffer.readUInt16LE(pointer + 28);
  const start = pointer + 30 + nameLength + extraLength;
  const raw = buffer.subarray(start, start + entry.compressedSize);
  if (entry.method === 0) {
    return raw;
  }
  if (entry.method === 8) {
    try {
      return inflateRawSync(raw);
    } catch {
      return null;
    }
  }
  return null;
}

function scanJar(buffer, file) {
  const entries = readZipEntries(buffer, file);
  if (!entries) {
    fail('ZIP_INVALID', 'cannot read archive central directory', file);
    return;
  }
  for (const entry of entries) {
    const name = entry.name;
    if (/\.(pem|key)$/i.test(name) || /(privateKey|publicKey)\.pem$/i.test(name)) {
      fail('KEY_ENTRY', `key material inside archive entry "${name}"`, file);
      continue;
    }
    const data = textLike(name) || name === 'application.properties' ? entryData(buffer, entry) : null;
    if (!data) {
      continue;
    }
    scanText(data.toString('utf8'), `${file}!/${name}`);
  }
}

function walk(target, root) {
  const stat = statSync(target);
  if (stat.isDirectory()) {
    for (const entry of readdirSync(target)) {
      walk(join(target, entry), root);
    }
    return;
  }
  const label = relative(root || target, target) || target;
  const lower = target.toLowerCase();
  if (lower.endsWith('.pem') || lower.endsWith('.key')) {
    fail('KEY_FILE', 'PEM/key material file', label);
    return;
  }
  if (lower.endsWith('.jar') || lower.endsWith('.zip') || lower.endsWith('.war')) {
    scanJar(readFileSync(target), label);
    return;
  }
  if (textLike(target) && stat.size <= 8 * 1024 * 1024) {
    scanText(readFileSync(target, 'utf8'), label);
  }
}

const targets = process.argv.slice(2).length > 0
  ? process.argv.slice(2).map((value) => resolve(value))
  : DEFAULT_TARGETS.map((value) => resolve(value));

if (targets.length === 0) {
  console.error('check-distribution: USAGE <dir|jar> [...]');
  process.exit(2);
}

for (const target of targets) {
  if (!statSync(target, { throwIfNoEntry: false })) {
    console.error(`check-distribution: MISSING ${target}`);
    process.exitCode = 2;
    continue;
  }
  walk(target, target);
}

if (process.exitCode === 1) {
  console.error('check-distribution: FAILED (AC-S20-07)');
} else if (!process.exitCode) {
  console.log(`check-distribution: OK sha256=${createHash('sha256').update(targets.join('|')).digest('hex').slice(0, 16)} targets=${targets.length}`);
}
