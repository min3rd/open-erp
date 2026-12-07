#!/usr/bin/env node
/**
 * REFACTOR-3 / AC-S19-23 codemod.
 *
 * Adds the specialised stable-id input that each shared component declares to
 * consumer templates that mount it without one. The audit script stays the
 * source of truth: any tag that already carries an accepted id input or a
 * literal `id="..."` is left untouched.
 *
 * ID shape:
 *   static  -> '<file-scope>-<short>-<n>'
 *   in @for -> '<file-scope>-<short>-' + <track> [+ '-' + <inner track>] + '-<n>'
 *
 * `n` is the per-selector mount ordinal inside the file, so two loops over
 * similar data never produce the same literal. Track expressions are used only
 * when they are a simple property path (or `$index`); anything more complex
 * falls back to `$index`, which Angular exposes implicitly in every @for block.
 *
 * Usage:
 *   node scripts/codemod-shared-ids.mjs              # apply
 *   node scripts/codemod-shared-ids.mjs --dry-run    # report only
 */
import { readdirSync, readFileSync, statSync, writeFileSync } from 'node:fs';
import { join, relative } from 'node:path';

const ROOT = process.cwd();
const SHARED_COMPONENTS = join(ROOT, 'src', 'frontend', 'shared', 'components');
const CONSUMER_ROOTS = [
  join(ROOT, 'src', 'frontend', 'web', 'src'),
  join(ROOT, 'src', 'frontend', 'mobile', 'src'),
];
const PLUGINS_ROOT = join(ROOT, 'plugins');
const DRY_RUN = process.argv.includes('--dry-run');

/** Mirrors scripts/audit-shared-ids.mjs (single source of truth for the gate). */
const ID_INPUTS = [
  'inputId', 'buttonId', 'panelId', 'hostId', 'tableId', 'paginationId',
  'badgeId', 'idPrefix', 'itemIdPrefix', 'navId', 'tabsId', 'selectId',
  'formId', 'cardId', 'rowId', 'skeletonId', 'stepperId', 'menuId',
];

/**
 * Which declared input receives the stable id for each shared selector.
 * `short` feeds the generated id; several entries are used when a component
 * forwards more than one distinct id (trigger + panel + row prefix).
 */
const BINDINGS = {
  'app-attendance-status-badge': [{ input: 'hostId', short: 'status' }],
  'app-badge': [{ input: 'badgeId', short: 'badge' }],
  'app-catalog-picker': [{ input: 'inputId', short: 'picker' }],
  'app-context-menu': [{ input: 'panelId', short: 'ctx' }],
  'app-credential-form': [{ input: 'formId', short: 'cred' }],
  'app-date-field': [{ input: 'inputId', short: 'date' }],
  'app-drawer': [{ input: 'panelId', short: 'drw' }],
  'app-file-row': [{ input: 'hostId', short: 'file' }],
  'app-filter-strip': [{ input: 'idPrefix', short: 'filter' }],
  'app-gps-indicator': [{ input: 'hostId', short: 'gps' }],
  'app-icon': [{ input: 'hostId', short: 'icon' }],
  'app-language-switcher': [{ input: 'selectId', short: 'lang' }],
  'app-leave-balance-card': [{ input: 'hostId', short: 'leave' }],
  'app-mobile-nav-drawer': [{ input: 'panelId', short: 'mnav' }],
  'app-month-field': [{ input: 'inputId', short: 'month' }],
  'app-operation-progress': [{ input: 'hostId', short: 'prog' }],
  'app-pagination': [{ input: 'paginationId', short: 'pag' }],
  'app-period-stepper': [{ input: 'hostId', short: 'period' }],
  'app-pin-input': [{ input: 'inputId', short: 'pin' }],
  'app-plugin-card': [{ input: 'cardId', short: 'card' }],
  'app-request-timeline': [{ input: 'hostId', short: 'timeline' }],
  'app-section-nav': [{ input: 'hostId', short: 'nav' }],
  'app-sharp-button': [{ input: 'buttonId', short: 'btn' }],
  'app-sharp-input': [{ input: 'inputId', short: 'inp' }],
  'app-sharp-select': [{ input: 'inputId', short: 'sel' }],
  'app-sharp-textarea': [{ input: 'inputId', short: 'txt' }],
  'app-sharp-toggle': [{ input: 'buttonId', short: 'tgl' }],
  'app-skeleton': [{ input: 'skeletonId', short: 'skl' }],
  'app-skeleton-card': [{ input: 'hostId', short: 'sklc' }],
  'app-skeleton-table': [{ input: 'hostId', short: 'sklt' }],
  'app-tab-strip': [{ input: 'hostId', short: 'tabs' }],
  'app-table': [{ input: 'tableId', short: 'tbl' }],
  'app-table-columns': [
    { input: 'buttonId', short: 'cols-btn' },
    { input: 'panelId', short: 'cols-panel' },
    { input: 'itemIdPrefix', short: 'cols-item' },
  ],
  'app-tenant-switcher': [{ input: 'hostId', short: 'tenant' }],
  'app-theme-switcher': [{ input: 'hostId', short: 'theme' }],
  'app-top-progress-bar': [{ input: 'hostId', short: 'progress' }],
  'app-topbar': [{ input: 'hostId', short: 'topbar' }],
  'app-user-menu': [
    { input: 'buttonId', short: 'usermenu-btn' },
    { input: 'panelId', short: 'usermenu-panel' },
  ],
  'app-version-timeline': [{ input: 'hostId', short: 'version' }],
};

const EXISTING_ID = new RegExp(`\\[(?:${ID_INPUTS.join('|')})\\]|\\bid="`);
const STATIC_ID_INPUT = new RegExp(`(^|[\\s])(${ID_INPUTS.join('|')})\\s*=\\s*"([^"]*)"`, 'g');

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

function read(path) {
  return readFileSync(path, 'utf8');
}

function componentInputs() {
  const map = new Map();
  for (const ts of walk(SHARED_COMPONENTS, (path) => path.endsWith('.component.ts'))) {
    const source = read(ts);
    const selector = source.match(/selector:\s*'([^']+)'/)?.[1];
    if (!selector) {
      continue;
    }
    const inputs = new Set();
    for (const match of source.matchAll(/\b([A-Za-z_$][\w$]*)\s*=\s*input(?:\.required)?</g)) {
      if (ID_INPUTS.includes(match[1])) {
        inputs.add(match[1]);
      }
    }
    map.set(selector, inputs);
  }
  return map;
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
      /* plugin without web sources */
    }
  }
  return files;
}

function kebab(value) {
  return value
    .replace(/([a-z0-9])([A-Z])/g, '$1-$2')
    .toLowerCase()
    .replace(/[^a-z0-9]+/g, '-')
    .replace(/^-+|-+$/g, '');
}

function fileBaseAndDirs(relPath) {
  const parts = relPath.split('/');
  let base = parts.pop().replace(/\.component\.html$/, '').replace(/\.html$/, '');
  base = kebab(base.replace(/\.page$/, ''));
  let dirs = parts.map(kebab).filter(Boolean);
  // Route/component folder noise; the folder is already represented by the file name.
  const noise = new Set(['features', 'pages', 'components', 'dialogs', 'shared', 'app', 'tabs']);
  dirs = dirs.filter((dir) => !noise.has(dir));
  return { base, dirs };
}

function fileScope(file) {
  const rel = relative(ROOT, file).replaceAll('\\', '/');
  const pluginMatch = rel.match(/^plugins\/([^/]+)\/web\/src\/app\/(.*)$/);
  if (pluginMatch) {
    const plugin = kebab(pluginMatch[1]);
    const { base, dirs } = fileBaseAndDirs(pluginMatch[2]);
    while (dirs.length && (base === dirs[dirs.length - 1] || base.startsWith(`${dirs[dirs.length - 1]}-`))) {
      dirs.pop();
    }
    const head = base === plugin || base.startsWith(`${plugin}-`) ? [] : [plugin];
    return kebab([...head, ...dirs, base].join('-'));
  }
  const appMatch = rel.match(/^src\/frontend\/(web|mobile)\/src\/app\/(.*)$/);
  if (appMatch) {
    const app = appMatch[1];
    const { base, dirs } = fileBaseAndDirs(appMatch[2]);
    while (dirs.length && (base === dirs[dirs.length - 1] || base.startsWith(`${dirs[dirs.length - 1]}-`))) {
      dirs.pop();
    }
    const head = app === 'mobile' ? ['mobile'] : [];
    return kebab([...head, ...dirs, base].join('-'));
  }
  return kebab(rel.replace(/\.component\.html$/, '').replace(/\.html$/, ''));
}

function uniqueScopes(files) {
  const map = new Map();
  const taken = new Set();
  for (const file of [...files].sort()) {
    const base = fileScope(file);
    let candidate = base;
    let suffix = 1;
    while (taken.has(candidate)) {
      suffix++;
      candidate = `${base}-${suffix}`;
    }
    taken.add(candidate);
    map.set(file, candidate);
  }
  return map;
}

function skipComment(source, index) {
  const end = source.indexOf('-->', index + 4);
  return end < 0 ? source.length : end + 3;
}

function matchBalanced(source, openIndex, open = '(', close = ')') {
  let depth = 0;
  let quote = null;
  for (let i = openIndex; i < source.length; i++) {
    const char = source[i];
    if (quote) {
      if (char === quote && source[i - 1] !== '\\') {
        quote = null;
      }
      continue;
    }
    if (char === "'" || char === '"') {
      quote = char;
      continue;
    }
    if (char === open) {
      depth++;
    } else if (char === close) {
      depth--;
      if (depth === 0) {
        return i;
      }
    }
  }
  return -1;
}

function splitTopLevel(input, separator) {
  const parts = [];
  let start = 0;
  let depth = 0;
  let quote = null;
  for (let i = 0; i < input.length; i++) {
    const char = input[i];
    if (quote) {
      if (char === quote && input[i - 1] !== '\\') {
        quote = null;
      }
      continue;
    }
    if (char === "'" || char === '"') {
      quote = char;
    } else if ('([{'.includes(char)) {
      depth++;
    } else if (')]}'.includes(char)) {
      depth--;
    } else if (char === separator && depth === 0) {
      parts.push(input.slice(start, i));
      start = i + 1;
    }
  }
  parts.push(input.slice(start));
  return parts;
}

function trackComponent(track) {
  const value = (track ?? '').trim();
  if (!value) {
    return '$index';
  }
  if (value === '$index') {
    return '$index';
  }
  // Only dotted property paths are safe to concatenate: a bare track variable
  // may hold an object (`track item` over ApprovalConfig[]), which would turn
  // every generated id into `[object Object]`. Calls/operators also fall back.
  if (/^[A-Za-z_$][\w$]*(?:\.[A-Za-z_$][\w$]*)+$/.test(value)) {
    return value;
  }
  return '$index';
}

function forRanges(source) {
  const ranges = [];
  for (let i = 0; i < source.length; i++) {
    if (source.startsWith('<!--', i)) {
      i = skipComment(source, i) - 1;
      continue;
    }
    if (!source.startsWith('@for', i)) {
      continue;
    }
    const after = source[i + 4];
    if (after && /[A-Za-z0-9_]/.test(after)) {
      continue;
    }
    let openParen = i + 4;
    while (openParen < source.length && /\s/.test(source[openParen])) {
      openParen++;
    }
    if (source[openParen] !== '(') {
      continue;
    }
    const closeParen = matchBalanced(source, openParen);
    if (closeParen < 0) {
      continue;
    }
    let openBrace = closeParen + 1;
    while (openBrace < source.length && /\s/.test(source[openBrace])) {
      openBrace++;
    }
    if (source[openBrace] !== '{') {
      continue;
    }
    const header = source.slice(openParen + 1, closeParen);
    const headerMatch = header.match(/^\s*([A-Za-z_$][\w$]*)\s+of\s+([\s\S]+)$/);
    if (!headerMatch) {
      continue;
    }
    let track = '';
    const modifiers = splitTopLevel(headerMatch[2], ';').slice(1);
    for (const modifier of modifiers) {
      const match = modifier.match(/^\s*track\s+([\s\S]+)$/);
      if (match) {
        track = match[1];
      }
    }
    let depth = 1;
    let closeBrace = -1;
    for (let j = openBrace + 1; j < source.length; j++) {
      if (source.startsWith('<!--', j)) {
        j = skipComment(source, j) - 1;
        continue;
      }
      const char = source[j];
      if (char === '{') {
        depth++;
      } else if (char === '}') {
        depth--;
        if (depth === 0) {
          closeBrace = j;
          break;
        }
      }
    }
    if (closeBrace < 0) {
      continue;
    }
    ranges.push({ open: openBrace, close: closeBrace, track: trackComponent(track) });
  }
  return ranges;
}

function loopComponents(tagStart, ranges) {
  return ranges
    .filter((range) => range.open < tagStart && tagStart < range.close)
    .sort((left, right) => left.open - right.open)
    .map((range) => range.track);
}

function scanTags(source) {
  const tags = [];
  for (let i = 0; i < source.length; i++) {
    if (source.startsWith('<!--', i)) {
      i = skipComment(source, i) - 1;
      continue;
    }
    if (source[i] !== '<') {
      continue;
    }
    const nameMatch = /^<([A-Za-z][\w-]*)/.exec(source.slice(i));
    if (!nameMatch) {
      continue;
    }
    const name = nameMatch[1];
    const tagNameEnd = i + nameMatch[0].length;
    let quote = null;
    let end = -1;
    for (let j = tagNameEnd; j < source.length; j++) {
      const char = source[j];
      if (quote) {
        if (char === quote) {
          quote = null;
        }
        continue;
      }
      if (char === '"' || char === "'") {
        quote = char;
        continue;
      }
      if (char === '>') {
        end = j;
        break;
      }
    }
    if (end < 0) {
      break;
    }
    tags.push({
      name,
      start: i,
      tagNameEnd,
      end,
      attrs: source.slice(tagNameEnd, end),
      multiline: source.slice(i, end).includes('\n'),
    });
    i = end;
  }
  return tags;
}

function lineIndentAt(source, index) {
  const lineStart = source.lastIndexOf('\n', index - 1) + 1;
  return source.slice(lineStart, index).match(/^[ \t]*/)?.[0] ?? '';
}

function collectUsedIds(source) {
  const used = new Set();
  for (const match of source.matchAll(/\bid="([^"]*)"/g)) {
    used.add(match[1]);
  }
  const literalBinding = new RegExp(`\\[(?:${ID_INPUTS.join('|')})\\]="'([^']*)'"`, 'g');
  for (const match of source.matchAll(literalBinding)) {
    used.add(match[1]);
  }
  return used;
}

function quoteExpression(parts) {
  // parts: ['literal', expr, 'literal', expr, ...]
  return parts.join('');
}

function buildBindingValue(scope, short, ordinal, loops) {
  let parts = [`'${scope}-${short}-'`];
  loops.forEach((component, index) => {
    if (index > 0) {
      parts.push(` + '-'`);
    }
    parts.push(` + ${component}`);
  });
  parts.push(` + '-${ordinal}'`);
  return quoteExpression(parts);
}

function buildLiteralValue(scope, short, ordinal) {
  return `'${scope}-${short}-${ordinal}'`;
}

function main() {
  const inputsBySelector = componentInputs();
  const files = consumerFiles().sort();
  const scopes = uniqueScopes(files);

  const missingSpec = [];
  const missingInput = [];
  for (const [selector, bindings] of Object.entries(BINDINGS)) {
    const declared = inputsBySelector.get(selector);
    if (!declared) {
      missingSpec.push(selector);
      continue;
    }
    for (const binding of bindings) {
      if (!declared.has(binding.input)) {
        missingInput.push(`${selector} -> ${binding.input}`);
      }
    }
  }
  if (missingSpec.length || missingInput.length) {
    if (missingSpec.length) {
      console.error(`Unknown shared selectors: ${missingSpec.join(', ')}`);
    }
    if (missingInput.length) {
      console.error(`Declared id inputs not found in component TS: ${missingInput.join(', ')}`);
    }
    process.exit(1);
  }

  const perTag = new Map();
  const convertedTags = new Map();
  const skipped = new Map();
  const changedFiles = [];
  const insertionCount = { value: 0 };
  const conversionCount = { value: 0 };
  const conversionErrors = [];

  for (const file of files) {
    const source = read(file);
    const allTags = scanTags(source);
    for (const tag of allTags) {
      if (inputsBySelector.has(tag.name) && !BINDINGS[tag.name]) {
        skipped.set(tag.name, (skipped.get(tag.name) ?? 0) + 1);
      }
    }
    const tags = allTags.filter((tag) => BINDINGS[tag.name]);
    if (!tags.length) {
      continue;
    }
    const ranges = forRanges(source);
    const scope = scopes.get(file);
    const usedIds = collectUsedIds(source);
    const counters = new Map();
    const insertions = [];
    const replacements = [];
    const eol = source.includes('\r\n') ? '\r\n' : '\n';

    for (const tag of tags) {
      // A static id input (e.g. hostId="core-topbar") is already a deliberate
      // stable id. Convert it to a binding so the strict audit sees it and the
      // generated id never overrides it.
      let converted = 0;
      for (const match of tag.attrs.matchAll(STATIC_ID_INPUT)) {
        const value = match[3];
        if (value.includes("'") || value.includes('{{')) {
          conversionErrors.push(`${relative(ROOT, file)}: cannot convert ${match[2]}="${value}"`);
          continue;
        }
        const start = tag.tagNameEnd + match.index + match[1].length;
        const end = tag.tagNameEnd + match.index + match[0].length;
        replacements.push({ start, end, text: `[${match[2]}]="'${value}'"` });
        converted++;
        conversionCount.value++;
        convertedTags.set(tag.name, (convertedTags.get(tag.name) ?? 0) + 1);
      }
      if (EXISTING_ID.test(tag.attrs) || converted > 0) {
        continue;
      }
      const bindings = BINDINGS[tag.name];
      let ordinal = (counters.get(tag.name) ?? 0) + 1;
      counters.set(tag.name, ordinal);
      const loops = loopComponents(tag.start, ranges);

      const attrs = bindings.map((binding) => {
        if (loops.length) {
          return `[${binding.input}]="${buildBindingValue(scope, binding.short, ordinal, loops)}"`;
        }
        let candidate = ordinal;
        let id = `${scope}-${binding.short}-${candidate}`;
        while (usedIds.has(id)) {
          candidate++;
          id = `${scope}-${binding.short}-${candidate}`;
        }
        usedIds.add(id);
        if (candidate > (counters.get(tag.name) ?? 0)) {
          counters.set(tag.name, candidate);
        }
        return `[${binding.input}]="${buildLiteralValue(scope, binding.short, candidate)}"`;
      });

      const indent = lineIndentAt(source, tag.start);
      const text = tag.multiline
        ? attrs.map((attr) => `${eol}${indent}  ${attr}`).join('')
        : attrs.map((attr) => ` ${attr}`).join('');
      insertions.push({ index: tag.tagNameEnd, text });
      insertionCount.value += attrs.length;
      perTag.set(tag.name, (perTag.get(tag.name) ?? 0) + 1);
    }

    if (!insertions.length && !replacements.length) {
      continue;
    }
    changedFiles.push(file);
    if (DRY_RUN) {
      continue;
    }
    let output = source;
    const edits = [
      ...insertions.map((insertion) => ({ start: insertion.index, end: insertion.index, text: insertion.text })),
      ...replacements,
    ].sort((left, right) => right.start - left.start);
    for (const edit of edits) {
      output = output.slice(0, edit.start) + edit.text + output.slice(edit.end);
    }
    writeFileSync(file, output, 'utf8');
  }

  if (conversionErrors.length) {
    console.error('\nStatic id conversion errors:');
    console.error(conversionErrors.join('\n'));
    process.exit(1);
  }

  const totalMounts = [...perTag.values()].reduce((sum, count) => sum + count, 0);
  const totalConversions = [...convertedTags.values()].reduce((sum, count) => sum + count, 0);
  console.log(DRY_RUN ? 'Mode: dry-run (no files written)' : 'Mode: apply');
  console.log(`Consumer files with missing ids: ${changedFiles.length}`);
  console.log(`Mounts to fix: ${totalMounts}; attributes inserted: ${insertionCount.value}`);
  console.log(`Static id inputs preserved as bindings: ${totalConversions}`);
  console.log('');
  console.log('tag -> mounts');
  for (const [tag, count] of [...perTag].sort()) {
    console.log(`  ${tag.padEnd(32)} ${count}`);
  }
  if (convertedTags.size) {
    console.log('');
    console.log('static id inputs converted to bindings');
    for (const [tag, count] of [...convertedTags].sort()) {
      console.log(`  ${tag.padEnd(32)} ${count}`);
    }
  }
  if (skipped.size) {
    console.log('');
    console.log('Skipped selectors without an id input:');
    for (const [tag, count] of [...skipped].sort()) {
      console.log(`  ${tag.padEnd(32)} ${count}`);
    }
  }
  console.log('');
  console.log('files:');
  for (const file of changedFiles) {
    console.log(`  ${relative(ROOT, file).replaceAll('\\', '/')}`);
  }
}

main();
