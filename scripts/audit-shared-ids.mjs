#!/usr/bin/env node
/**
 * Stable-ID audit for shared UI components (REFACTOR-3 / AC-S19-23).
 *
 * Checks that every component exposes a specialised id input
 * (`inputId`/`buttonId`/`panelId`/`hostId`/`tableId`/`paginationId`/...),
 * forwards it to a native element, and never falls back to random IDs.
 * It also reports consumers that mount a shared component without an id.
 *
 *   node scripts/audit-shared-ids.mjs           # report + fail on component API gaps
 *   node scripts/audit-shared-ids.mjs --strict  # also fail on missing consumer IDs
 */
import { readdirSync, readFileSync, statSync } from 'node:fs';
import { join, relative } from 'node:path';

const ROOT = process.cwd();
const SHARED_COMPONENTS = join(ROOT, 'src', 'frontend', 'shared', 'components');
const CONSUMER_ROOTS = [
  join(ROOT, 'src', 'frontend', 'web', 'src'),
  join(ROOT, 'src', 'frontend', 'mobile', 'src'),
];
const PLUGINS_ROOT = join(ROOT, 'plugins');
const strict = process.argv.includes('--strict');

const ID_INPUTS = [
  'inputId', 'buttonId', 'panelId', 'hostId', 'tableId', 'paginationId',
  'badgeId', 'idPrefix', 'itemIdPrefix', 'navId', 'tabsId', 'selectId',
  'formId', 'cardId', 'rowId', 'skeletonId', 'stepperId', 'menuId',
];

const INPUT_LIKE = /(input|select|textarea|date-field|month-field|pin-input|toggle)/;
const BUTTON_LIKE = /(button|toggle)/;
const PANEL_LIKE = /(drawer|context-menu|table-columns|table|pagination)/;

function walk(dir, predicate, out = []) {
  let entries;
  try {
    entries = readdirSync(dir);
  } catch {
    return out;
  }
  for (const name of entries) {
    if (name === 'node_modules' || name === '.angular' || name === 'dist' || name === 'target') {
      continue;
    }
    const path = join(dir, name);
    const stat = statSync(path);
    if (stat.isDirectory()) {
      walk(path, predicate, out);
    } else if (predicate(path)) {
      out.push(path);
    }
  }
  return out;
}

function componentDirectories() {
  const files = walk(SHARED_COMPONENTS, (path) => path.endsWith('.component.ts'));
  return files.map((ts) => {
    const base = ts.slice(0, -'.component.ts'.length);
    const htmlPath = `${base}.component.html`;
    let html = null;
    try {
      html = statSync(htmlPath).isFile() ? htmlPath : null;
    } catch {
      /* component without a template file */
    }
    const name = base.split(/[\/]/).pop();
    return { name, dir: base, ts, html };
  });
}

function read(path) {
  return readFileSync(path, 'utf8');
}

function idInputsIn(ts) {
  return ID_INPUTS.filter((input) =>
    new RegExp(`\\b${input}\\s*=\\s*input(?:\\.required)?<`).test(ts)
  );
}

function hasLegacyIdInput(ts) {
  return /\bid\s*=\s*input(?:\.required)?</.test(ts);
}

function hasRandomId(ts) {
  return /Math\.random\s*\(|\buuid\s*\(/.test(ts);
}

function forwardsId(html, inputs) {
  if (!html) {
    return false;
  }
  const source = read(html);
  return inputs.some((input) => new RegExp(`\\[${input}\\]|\\[attr\\.id\\].*${input}`, 'i').test(source))
    || /\[attr\.id\]|\[id\]=|id="/.test(source);
}

function componentStatus(component) {
  const ts = read(component.ts);
  const inputs = idInputsIn(ts);
  const legacy = hasLegacyIdInput(ts);
  const random = hasRandomId(ts);
  const forwarded = forwardsId(component.html, inputs);
  const lower = component.name;
  const required = INPUT_LIKE.test(lower)
    ? ['inputId', 'buttonId', 'idPrefix']
    : BUTTON_LIKE.test(lower)
      ? ['buttonId']
      : PANEL_LIKE.test(lower)
        ? ['panelId', 'tableId', 'paginationId', 'buttonId', 'idPrefix']
        : ['hostId'];
  const hasRequired = inputs.some((input) => required.includes(input)) || forwarded;
  const selector = ts.match(/selector:\s*'([^']+)'/);
  return {
    name: component.name,
    selector: selector ? selector[1] : `app-${component.name}`,
    inputs,
    legacy,
    random,
    forwarded,
    missing: !hasRequired || random,
  };
}

function consumerFiles() {
  const files = [];
  for (const root of CONSUMER_ROOTS) {
    walk(root, (path) => path.endsWith('.html'), files);
  }
  for (const name of readdirSync(PLUGINS_ROOT)) {
    const web = join(PLUGINS_ROOT, name, 'web', 'src');
    try {
      if (statSync(web).isDirectory()) {
        walk(web, (path) => path.endsWith('.html'), files);
      }
    } catch {
      /* plugin without web */
    }
  }
  return files;
}

function consumerReport(componentNames) {
  const files = consumerFiles();
  const usages = new Map();
  const missing = new Map();
  const tagPattern = new RegExp(`<(app-[a-z0-9-]+)\\b([^>]*)>`, 'gs');
  for (const file of files) {
    const source = read(file);
    for (const match of source.matchAll(tagPattern)) {
      const tag = match[1];
      if (!componentNames.has(tag)) {
        continue;
      }
      const attrs = match[2];
      usages.set(tag, (usages.get(tag) ?? 0) + 1);
      const hasId = ID_INPUTS.some((input) => new RegExp(`\\[${input}\\]`).test(attrs))
        || /\bid="/.test(attrs);
      if (!hasId) {
        if (!missing.has(tag)) {
          missing.set(tag, []);
        }
        const line = source.slice(0, match.index).split('\n').length;
        missing.get(tag).push(`${relative(ROOT, file).replaceAll('\\', '/')}:${line}`);
      }
    }
  }
  return { usages, missing };
}

const components = componentDirectories().map(componentStatus);
const componentNames = new Set(components.map((component) => component.selector));

console.log(`Shared components scanned: ${components.length}`);
console.log('');

let componentFailures = 0;
for (const component of components.sort((left, right) => left.name.localeCompare(right.name))) {
  const flags = [];
  if (component.missing) {
    flags.push('MISSING_ID_API');
  }
  if (component.random) {
    flags.push('RANDOM_ID');
  }
  if (component.legacy) {
    flags.push('LEGACY_ID_ALIAS');
  }
  if (!component.forwarded) {
    flags.push('NOT_FORWARDED');
  }
  const status = component.missing ? 'FAIL' : 'PASS';
  if (component.missing) {
    componentFailures++;
  }
  console.log(
    `${status.padEnd(4)} ${component.name.padEnd(28)} inputs=[${component.inputs.join(',')}]` +
    (flags.length ? ` flags=${flags.join(',')}` : '')
  );
}

const { usages, missing } = consumerReport(componentNames);
let missingCount = 0;
for (const count of missing.values()) {
  missingCount += count.length;
}
console.log('');
console.log(`Consumers: ${[...usages.values()].reduce((sum, value) => sum + value, 0)} mounts, ` +
  `${missingCount} without an explicit id input.`);
for (const [tag, locations] of [...missing].sort()) {
  console.log(`  ${tag}: ${locations.length} (e.g. ${locations.slice(0, 3).join(', ')})`);
}

if (componentFailures > 0) {
  console.error(`\nShared-ID audit FAILED: ${componentFailures} component(s) miss an id API or use random IDs.`);
  process.exit(1);
}
if (strict && missingCount > 0) {
  console.error(`\nShared-ID audit FAILED (strict): ${missingCount} consumer mount(s) miss an explicit id.`);
  process.exit(1);
}
console.log('\nShared-ID audit PASS (component API level).');
