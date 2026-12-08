#!/usr/bin/env node
/**
 * TASK-592 (D-02): reject plugin library JARs that leak global Quarkus config.
 *
 * Rules enforced on every JAR passed on the command line:
 *   1. No root `application.properties`.
 *   2. No `META-INF/microprofile-config.properties`.
 *   3. Any `META-INF/openerp/plugin-config/<pluginKey>.properties` file may only
 *      carry plugin-namespaced keys (`<pluginKey>.*` or `openerp.plugin.<pluginKey>.*`).
 *   4. Forbidden shared keys anywhere: `plugin.key`, `plugin.scope`,
 *      `plugin.tenant-id`, and every `quarkus.*` key.
 *
 * Usage: node scripts/onprem/check-plugin-jar.mjs <jar> [<jar>...]
 * Exit code 0 = all clean, 1 = violations, 2 = usage/IO error.
 */
import { readFileSync, statSync } from 'node:fs';
import { basename } from 'node:path';
import { inflateRawSync } from 'node:zlib';

const FORBIDDEN_SHARED_KEYS = new Set(['plugin.key', 'plugin.scope', 'plugin.tenant-id']);

function fail(message) {
  console.error(`check-plugin-jar: ${message}`);
  process.exit(2);
}

/** Minimal ZIP reader (stored + deflated entries) so the guard needs no extra dependency. */
function readZipEntries(buffer) {
  const eocd = findEocd(buffer);
  if (eocd < 0) {
    throw new Error('end-of-central-directory record not found');
  }
  const totalEntries = buffer.readUInt16LE(eocd + 10);
  let offset = buffer.readUInt32LE(eocd + 16);
  const entries = [];
  for (let index = 0; index < totalEntries; index += 1) {
    if (buffer.readUInt32LE(offset) !== 0x02014b50) {
      throw new Error('invalid central directory header');
    }
    const method = buffer.readUInt16LE(offset + 10);
    const compressedSize = buffer.readUInt32LE(offset + 20);
    const uncompressedSize = buffer.readUInt32LE(offset + 24);
    const nameLength = buffer.readUInt16LE(offset + 28);
    const extraLength = buffer.readUInt16LE(offset + 30);
    const commentLength = buffer.readUInt16LE(offset + 32);
    const localHeaderOffset = buffer.readUInt32LE(offset + 42);
    const name = buffer.toString('utf8', offset + 46, offset + 46 + nameLength);
    entries.push({ name, method, compressedSize, uncompressedSize, localHeaderOffset });
    offset += 46 + nameLength + extraLength + commentLength;
  }
  return entries;
}

function findEocd(buffer) {
  const minimum = Math.max(0, buffer.length - 0xffff - 22);
  for (let index = buffer.length - 22; index >= minimum; index -= 1) {
    if (buffer.readUInt32LE(index) === 0x06054b50) {
      return index;
    }
  }
  return -1;
}

function entryContent(buffer, entry) {
  const local = entry.localHeaderOffset;
  if (buffer.readUInt32LE(local) !== 0x04034b50) {
    throw new Error(`invalid local header for ${entry.name}`);
  }
  const nameLength = buffer.readUInt16LE(local + 26);
  const extraLength = buffer.readUInt16LE(local + 28);
  const start = local + 30 + nameLength + extraLength;
  const raw = buffer.subarray(start, start + entry.compressedSize);
  if (entry.method === 0) {
    return raw;
  }
  if (entry.method === 8) {
    return inflateRawSync(raw);
  }
  throw new Error(`unsupported compression method ${entry.method} for ${entry.name}`);
}

function pluginKeyFromEntry(name) {
  const match = name.match(/^META-INF\/openerp\/plugin-config\/([a-z0-9-]+)\.properties$/);
  return match ? match[1] : null;
}

function checkProperties(entryName, text, pluginKey) {
  const violations = [];
  text.split(/\r?\n/).forEach((line, index) => {
    const trimmed = line.trim();
    if (!trimmed || trimmed.startsWith('#') || trimmed.startsWith('!')) {
      return;
    }
    const separator = trimmed.indexOf('=');
    const key = (separator >= 0 ? trimmed.slice(0, separator) : trimmed).trim();
    if (!key) {
      return;
    }
    if (key.startsWith('quarkus.')) {
      violations.push(`${entryName}:${index + 1} forbidden global key '${key}'`);
      return;
    }
    if (FORBIDDEN_SHARED_KEYS.has(key)) {
      violations.push(`${entryName}:${index + 1} forbidden shared key '${key}'`);
      return;
    }
    if (pluginKey) {
      const allowed = key.startsWith(`${pluginKey}.`)
        || key.startsWith(`openerp.plugin.${pluginKey}.`);
      if (!allowed) {
        violations.push(`${entryName}:${index + 1} key '${key}' is not namespaced under '${pluginKey}.*' or 'openerp.plugin.${pluginKey}.*'`);
      }
    }
  });
  return violations;
}

function checkJar(jarPath) {
  const violations = [];
  let buffer;
  try {
    buffer = readFileSync(jarPath);
  } catch (error) {
    fail(`cannot read ${jarPath}: ${error.message}`);
  }
  let entries;
  try {
    entries = readZipEntries(buffer);
  } catch (error) {
    fail(`cannot parse ${jarPath}: ${error.message}`);
  }
  const names = new Set(entries.map((entry) => entry.name));
  if (names.has('application.properties')) {
    violations.push(`${basename(jarPath)}: root application.properties must not be packaged in a plugin library JAR`);
  }
  if (names.has('META-INF/microprofile-config.properties')) {
    violations.push(`${basename(jarPath)}: META-INF/microprofile-config.properties must not be packaged in a plugin library JAR`);
  }
  for (const entry of entries) {
    if (!entry.name.endsWith('.properties')) {
      continue;
    }
    const pluginKey = pluginKeyFromEntry(entry.name);
    if (entry.name === 'application.properties'
      || entry.name === 'META-INF/microprofile-config.properties'
      || pluginKey) {
      let text;
      try {
        text = entryContent(buffer, entry).toString('utf8');
      } catch (error) {
        violations.push(`${basename(jarPath)}: cannot read ${entry.name}: ${error.message}`);
        continue;
      }
      violations.push(...checkProperties(`${basename(jarPath)}!${entry.name}`, text, pluginKey));
    }
  }
  return violations;
}

const jars = process.argv.slice(2);
if (jars.length === 0) {
  fail('pass at least one plugin library JAR path');
}
let violations = [];
for (const jar of jars) {
  try {
    const stat = statSync(jar);
    if (!stat.isFile()) {
      fail(`${jar} is not a file`);
    }
  } catch (error) {
    fail(`cannot stat ${jar}: ${error.message}`);
  }
  violations = violations.concat(checkJar(jar));
}
if (violations.length > 0) {
  console.error('check-plugin-jar: FAILED');
  for (const violation of violations) {
    console.error(`  - ${violation}`);
  }
  process.exit(1);
}
console.log(`check-plugin-jar: OK (${jars.length} JAR${jars.length === 1 ? '' : 's'})`);
