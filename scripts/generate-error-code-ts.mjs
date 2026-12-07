#!/usr/bin/env node
/**
 * Sprint 19 / G6 — ErrorCode Java → TypeScript parity.
 *
 * Usage:
 *   node scripts/generate-error-code-ts.mjs          # rewrite the TS enum
 *   node scripts/generate-error-code-ts.mjs --check  # exit != 0 when out of sync
 *
 * The Java enum is the single source of truth. The script only compares the
 * Core enum (plugin-defined String codes are intentionally out of scope).
 */
import { readFileSync, writeFileSync } from 'node:fs';
import { dirname, resolve } from 'node:path';
import { fileURLToPath } from 'node:url';

const repoRoot = resolve(dirname(fileURLToPath(import.meta.url)), '..');
const javaPath = resolve(
  repoRoot,
  'src/backend/src/main/java/com/vn9melody/openerp/core/api/ErrorCode.java'
);
const tsPath = resolve(repoRoot, 'src/frontend/shared/enums/error-code.enum.ts');
const checkOnly = process.argv.includes('--check');

function parseJavaEnum(source) {
  const bodyMatch = source.match(/public\s+enum\s+ErrorCode\s*\{([\s\S]*?);/);
  if (!bodyMatch) {
    throw new Error('Cannot find the ErrorCode enum body in ' + javaPath);
  }
  const withoutComments = bodyMatch[1]
    .replace(/\/\*[\s\S]*?\*\//g, '')
    .replace(/\/\/[^\n]*/g, '');
  const names = [];
  for (const line of withoutComments.split(/\r?\n/)) {
    const match = line.match(/^\s*([A-Z][A-Z0-9_]*)\s*(?:,|$)/);
    if (match) {
      names.push(match[1]);
    }
  }
  if (names.length === 0) {
    throw new Error('No enum constants parsed from ' + javaPath);
  }
  return names;
}

function parseTsEnum(source) {
  const bodyMatch = source.match(/export\s+enum\s+ErrorCode\s*\{([\s\S]*?)\}/);
  if (!bodyMatch) {
    throw new Error('Cannot find the ErrorCode enum body in ' + tsPath);
  }
  const names = [];
  for (const line of bodyMatch[1].split(/\r?\n/)) {
    const match = line.match(/^\s*([A-Z][A-Z0-9_]*)\s*=\s*'[^']*'\s*,?/);
    if (match) {
      names.push(match[1]);
    }
  }
  return names;
}

function render(names) {
  return [
    '// Generated from src/backend/src/main/java/com/vn9melody/openerp/core/api/ErrorCode.java',
    '// by scripts/generate-error-code-ts.mjs. Do not edit manually.',
    'export enum ErrorCode {',
    ...names.map((name) => `  ${name} = '${name}',`),
    '}',
    ''
  ].join('\n');
}

function diff(expected, actual) {
  const expectedSet = new Set(expected);
  const actualSet = new Set(actual);
  return {
    missing: expected.filter((name) => !actualSet.has(name)),
    extra: actual.filter((name) => !expectedSet.has(name))
  };
}

const javaNames = parseJavaEnum(readFileSync(javaPath, 'utf8'));

if (checkOnly) {
  const tsNames = parseTsEnum(readFileSync(tsPath, 'utf8'));
  const { missing, extra } = diff(javaNames, tsNames);
  const duplicates = tsNames.filter((name, index) => tsNames.indexOf(name) !== index);
  if (missing.length || extra.length || duplicates.length) {
    console.error('ErrorCode Java/TypeScript parity failure');
    if (missing.length) console.error('  missing in TS: ' + missing.join(', '));
    if (extra.length) console.error('  extra in TS: ' + extra.join(', '));
    if (duplicates.length) console.error('  duplicate in TS: ' + [...new Set(duplicates)].join(', '));
    process.exit(1);
  }
  console.log(`ErrorCode parity OK (${javaNames.length} codes)`);
} else {
  writeFileSync(tsPath, render(javaNames), 'utf8');
  console.log(`Wrote ${javaNames.length} ErrorCode values to ${tsPath}`);
}
