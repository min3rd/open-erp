#!/usr/bin/env node
/**
 * Sprint 16 document-template UI audit (TASK-551 / BUG-292).
 *
 * Static gate for the readable-content, i18n and stable-id invariants:
 *  - key parity across the 4 dictionaries (plugin + Core, vi + en)
 *  - `en` values free of Vietnamese characters, duplicate keys or padded keys
 *  - every literal `doctpl.*`/`enum.*`/`PLUGIN_DOCTPL_*`/`COMMON_*` key used in
 *    the plugin source exists in the dictionaries (no raw key on screen)
 *  - enum coverage for every closed enum array in `doctpl.model.ts`
 *  - no hardcoded Vietnamese text in `.ts`/`.html` (num2words data excepted)
 *  - no emoji / text sort arrows in templates
 *  - every screen template declares a `*-root` id and no legacy plugin prefix
 */
import { readFileSync, readdirSync, statSync } from 'node:fs';
import { join, relative } from 'node:path';

const ROOT = process.cwd();
const PLUGIN_DIR = 'plugins/document-template/web/src/app';
const DICTS = {
  'plugin.vi': 'plugins/document-template/web/src/i18n/vi.json',
  'plugin.en': 'plugins/document-template/web/src/i18n/en.json',
  'core.vi': 'src/frontend/web/public/i18n/vi.json',
  'core.en': 'src/frontend/web/public/i18n/en.json',
};

const errors = [];
const warnings = [];
const fail = (message) => errors.push(message);
const warn = (message) => warnings.push(message);

function readJson(path) {
  return JSON.parse(readFileSync(join(ROOT, path), 'utf8'));
}

function rawDuplicateKeys(path) {
  const raw = readFileSync(join(ROOT, path), 'utf8');
  const seen = new Map();
  for (const line of raw.split(/\r?\n/)) {
    const match = line.match(/^\s*"((?:[^"\\]|\\.)*)"\s*:/);
    if (!match) continue;
    const key = match[1];
    seen.set(key, (seen.get(key) ?? 0) + 1);
  }
  return [...seen.entries()].filter(([, count]) => count > 1).map(([key]) => key);
}

// ---------------------------------------------------------------- dictionaries
const dictionaries = Object.fromEntries(Object.entries(DICTS).map(([name, path]) => [name, readJson(path)]));
const pluginVi = Object.keys(dictionaries['plugin.vi']);
const pluginEn = Object.keys(dictionaries['plugin.en']);
const coreVi = dictionaries['core.vi'];
const coreEn = dictionaries['core.en'];

for (const path of Object.values(DICTS)) {
  for (const key of rawDuplicateKeys(path)) {
    fail(`${path}: duplicate key ${JSON.stringify(key)}`);
  }
}
for (const [name, dict] of Object.entries(dictionaries)) {
  for (const key of Object.keys(dict)) {
    if (key !== key.trim()) fail(`${name}: key has leading/trailing whitespace: ${JSON.stringify(key)}`);
  }
}
const missingInPluginEn = pluginVi.filter((key) => !(key in dictionaries['plugin.en']));
const missingInPluginVi = pluginEn.filter((key) => !(key in dictionaries['plugin.vi']));
for (const key of missingInPluginEn) fail(`plugin.en missing key from plugin.vi: ${key}`);
for (const key of missingInPluginVi) fail(`plugin.vi missing key from plugin.en: ${key}`);
for (const key of pluginVi) {
  if (!(key in coreVi)) fail(`core.vi missing plugin key: ${key}`);
  if (!(key in coreEn)) fail(`core.en missing plugin key: ${key}`);
}
const VIETNAMESE = /[àáảãạăằắẳẵặâầấẩẫậđèéẻẽẹêềếểễệìíỉĩịòóỏõọôồốổỗộơờớởỡợùúủũụưừứửữựỳýỷỹỵ]/iu;
for (const [name, dict] of Object.entries(dictionaries)) {
  if (!name.endsWith('.en')) continue;
  for (const [key, value] of Object.entries(dict)) {
    if (VIETNAMESE.test(value)) fail(`${name}: Vietnamese text in ${key}: ${JSON.stringify(value)}`);
  }
}
for (const key of Object.keys(coreEn)) {
  if (key !== key.trim()) fail(`core.en padded key: ${JSON.stringify(key)}`);
}

// ---------------------------------------------------------------- source scan
function walk(dir) {
  const out = [];
  for (const entry of readdirSync(join(ROOT, dir))) {
    const rel = join(dir, entry);
    const stat = statSync(join(ROOT, rel));
    if (stat.isDirectory()) out.push(...walk(rel));
    else if (/\.(ts|html)$/.test(entry)) out.push(rel);
  }
  return out;
}

const ALL_KEYS = new Set([...pluginVi, ...Object.keys(coreVi), ...Object.keys(coreEn)]);
const KEY_PATTERN = /['"`]((?:doctpl|enum\.doctpl|PLUGIN_DOCTPL|COMMON)[A-Za-z0-9_.]*)['"`]/g;

for (const file of walk(PLUGIN_DIR)) {
  const content = readFileSync(join(ROOT, file), 'utf8');
  for (const match of content.matchAll(KEY_PATTERN)) {
    const key = match[1];
    if (!key.includes('.') || key.endsWith('.')) {
      if (key.endsWith('.') && ![...ALL_KEYS].some((candidate) => candidate.startsWith(key))) {
        fail(`${file}: key prefix ${key} has no dictionary member`);
      }
      continue;
    }
    if (key.includes('$')) continue;
    if (!ALL_KEYS.has(key) && ![...ALL_KEYS].some((candidate) => candidate.startsWith(key))) {
      fail(`${file}: i18n key not found in dictionaries: ${key}`);
    }
  }
  // Legacy absolute plugin route in components/pages/drawers (BUG-290).
  if (!file.endsWith('doctpl-route.service.ts') && /['"`]\/apps\/document-template/.test(content)) {
    fail(`${file}: legacy absolute plugin route '/apps/document-template' (emit relative segments)`);
  }
}

// ---------------------------------------------------------------- enum coverage
const modelPath = join(PLUGIN_DIR, 'models/doctpl.model.ts');
const model = readFileSync(join(ROOT, modelPath), 'utf8');
const enumGroups = {
  TEMPLATE_SCOPE_LEVELS: 'enum.doctpl_scope',
  TEMPLATE_DESIGNER_MODES: 'enum.doctpl_designer',
  TEMPLATE_VERSION_STATUSES: 'enum.doctpl_status',
  PAPER_PRESETS: 'enum.doctpl_paper',
  DOCUMENT_FORMATS: 'enum.doctpl_format',
  MERGE_SOURCE_KINDS: 'enum.doctpl_source_kind',
  MERGE_CARDINALITIES: 'enum.doctpl_cardinality',
  MERGE_JOIN_TYPES: 'enum.doctpl_join',
  MERGE_MISSING_POLICIES: 'enum.doctpl_missing',
  MERGE_DATA_SOURCE_STATUSES: 'doctpl.source.status',
  MERGE_FIELD_TYPES: 'enum.doctpl_field_type',
  MERGE_SENSITIVITY_LEVELS: 'doctpl.sensitivity',
  EMAIL_DELIVERY_STATUSES: 'enum.doctpl_email_status',
  BATCH_JOB_STATUSES: 'enum.doctpl_batch_status',
  BATCH_JOB_TYPES: 'enum.doctpl_batch_type',
  MAIL_PROVIDER_TYPES: 'enum.doctpl_mail_provider',
  WATERMARK_TYPES: 'enum.doctpl_watermark',
};
for (const [arrayName, prefix] of Object.entries(enumGroups)) {
  const arrayMatch = model.match(new RegExp(`export const ${arrayName} = \\[([\\s\\S]*?)\\] as const;`));
  if (!arrayMatch) {
    fail(`model: enum array ${arrayName} not found`);
    continue;
  }
  const values = [...arrayMatch[1].matchAll(/'([A-Z0-9_]+)'/g)].map((match) => match[1]);
  for (const value of values) {
    const key = `${prefix}.${value}`;
    for (const name of ['plugin.vi', 'plugin.en', 'core.vi', 'core.en']) {
      if (!(key in dictionaries[name])) fail(`${name}: missing enum key ${key}`);
    }
  }
}
const manualEnums = [
  ['enum.doctpl_sod_mode', ['ENFORCED', 'RELAXED_SINGLE_APPROVER']],
  ['enum.doctpl_verify', ['VALID', 'STALE_MODIFIED', 'SOURCE_CANCELLED', 'REVOKED', 'INVALID_TOKEN']],
  ['enum.doctpl_asset_type', ['LOGO', 'STAMP', 'SIGNATURE']],
  ['enum.doctpl_bounce', ['HARD', 'SOFT', 'UNKNOWN']],
  ['enum.doctpl_sort', ['ASC', 'DESC']],
  ['doctpl.severity', ['FAIL', 'WARN']],
  ['doctpl.verify.sourceStatus', ['ACTIVE', 'CANCELLED', 'UNKNOWN']],
  ['doctpl.audit.event', ['APPROVAL_SUBMIT', 'APPROVAL_APPROVE', 'APPROVAL_REJECT', 'APPROVAL_REPRINT_OVERRIDE', 'OUTPUT_EXPORT', 'OUTPUT_PRINT', 'OUTPUT_EMAIL_ATTACHMENT', 'OUTPUT_BATCH', 'TEMPLATE_DIFF', 'PRINT_ORIGINAL', 'PRINT_COPY', 'PREVIEW_EXPORT', 'DOWNLOAD', 'EMAIL_SENT', 'EMAIL_FAILED', 'BATCH_GENERATED', 'QR_VERIFIED', 'OTHER']],
];
for (const [prefix, values] of manualEnums) {
  for (const value of values) {
    const key = `${prefix}.${value}`;
    for (const name of ['plugin.vi', 'plugin.en', 'core.vi', 'core.en']) {
      if (!(key in dictionaries[name])) fail(`${name}: missing enum key ${key}`);
    }
  }
}

// ---------------------------------------------------------------- hardcoded text
const stripComments = (text) => text
  .replace(/\/\*[\s\S]*?\*\//g, '')
  .replace(/(^|[^:])\/\/[^\n]*/g, '$1');

for (const file of walk(PLUGIN_DIR)) {
  if (file.includes('merge.util.ts')) {
    continue; // num2words Vietnamese data is intentional and unchanged.
  }
  const content = stripComments(readFileSync(join(ROOT, file), 'utf8'));
  const lines = content.split(/\r?\n/);
  lines.forEach((line, index) => {
    if (VIETNAMESE.test(line) && !/doctpl\.common\.none/.test(line)) {
      fail(`${file}:${index + 1}: hardcoded Vietnamese text: ${line.trim().slice(0, 120)}`);
    }
  });
}

// ---------------------------------------------------------------- templates
const EMOJI = /[\u{1F300}-\u{1FAFF}\u{2600}-\u{27BF}]/u;
for (const file of walk(PLUGIN_DIR)) {
  if (!file.endsWith('.html')) continue;
  const content = readFileSync(join(ROOT, file), 'utf8');
  if (EMOJI.test(content)) fail(`${file}: emoji character in template`);
  if (/[↑↓]/.test(content)) fail(`${file}: text sort arrow in template (use chevron icons)`);
  if (/min-w-\[820px\]/.test(content)) fail(`${file}: min-w-[820px] causes mobile overflow`);
}

const rootScreens = {
  'document-template-app.component.html': 'doctpl-app-root',
  'pages/template-registry.component.html': 'doctpl-templates-root',
  'pages/studio.component.html': 'doctpl-studio-root',
  'pages/output-history.component.html': 'doctpl-outputs-root',
  'pages/mail-log.component.html': 'doctpl-emails-root',
  'pages/batch-jobs.component.html': 'doctpl-batch-root',
  'pages/settings.component.html': 'doctpl-settings-root',
  'pages/verify.component.html': 'doctpl-verify-root',
  'components/visual-canvas.component.html': 'doctpl-canvas-root',
  'components/preview-renderer.component.html': 'doctpl-preview-root',
};
for (const [file, rootId] of Object.entries(rootScreens)) {
  const content = readFileSync(join(ROOT, join(PLUGIN_DIR, file)), 'utf8');
  if (!content.includes(`id="${rootId}"`)) fail(`${file}: missing root id ${rootId}`);
}

// ---------------------------------------------------------------- report
console.log('document-template UI audit');
console.log(`  dictionaries: plugin ${pluginVi.length} keys, core ${Object.keys(coreVi).length} keys`);
for (const message of warnings) console.log(`  WARN ${message}`);
if (errors.length) {
  for (const message of errors) console.log(`  ERROR ${message}`);
  console.error(`\nAudit FAILED with ${errors.length} error(s).`);
  process.exit(1);
}
console.log('\nAudit PASS (0 errors).');
