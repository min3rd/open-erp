#!/usr/bin/env node
/**
 * Single web dist build for the Sprint 22 modular monolith (DES-UI-S22-001 §2.3).
 *
 * Builds the Angular web app and the 11 module UI bundles, then merges the
 * static module bundles into the web dist under `/modules/<key>/`:
 *
 *   src/frontend/web/dist/web/browser/
 *     index.html (+ <meta name="openerp-build-token" content="...">),
 *     main-*.js, styles-*.css, i18n/{vi,en}.json
 *     modules/<key>/main.js, styles.css, i18n/{vi,en}.json
 *
 * Module `outputPath` is configured in `src/frontend/web/angular.json` to
 * `dist/modules/<key>` so this pipeline never touches the legacy
 * `plugins/<plugin>/src/main/resources/META-INF/resources` directories.
 */
import { spawnSync } from 'node:child_process';
import { createHash } from 'node:crypto';
import {
  cpSync,
  existsSync,
  mkdirSync,
  readdirSync,
  readFileSync,
  rmSync,
  statSync,
  symlinkSync,
  writeFileSync,
} from 'node:fs';
import { dirname, join, resolve } from 'node:path';
import { fileURLToPath } from 'node:url';

const ROOT = resolve(dirname(fileURLToPath(import.meta.url)), '..');
const WEB_DIR = join(ROOT, 'src', 'frontend', 'web');
const WEB_DIST = join(WEB_DIR, 'dist');
const MODULE_OUT_ROOT = join(WEB_DIST, 'modules');
const WEB_BROWSER_DIST = join(WEB_DIST, 'web', 'browser');
const IS_WINDOWS = process.platform === 'win32';
const MODULE_REQUIRED_I18N = ['vi.json', 'en.json'];
const BUILD_TOKEN_META_NAME = 'openerp-build-token';

/** Module key contract (matching the backend ModuleRegistry). */
const MODULES = [
  { key: 'catalog', project: 'catalog-plugin', source: 'plugins/catalog/web' },
  { key: 'org-structure', project: 'organization-plugin', source: 'plugins/organization/web' },
  { key: 'employee', project: 'employee-plugin', source: 'plugins/employee/web' },
  { key: 'form', project: 'form-plugin', source: 'plugins/form/web' },
  { key: 'workflow', project: 'workflow-plugin', source: 'plugins/workflow/web' },
  { key: 'attendance', project: 'attendance-plugin', source: 'plugins/attendance/web' },
  { key: 'document-template', project: 'document-template-plugin', source: 'plugins/document-template/web' },
  { key: 'in-app-notification', project: 'notification-plugin', source: 'plugins/in-app-notification/web' },
  { key: 'office-webapp', project: 'office-webapp-plugin', source: 'plugins/office-webapp/web' },
  { key: 'inventory', project: 'inventory-plugin', source: 'plugins/inventory/web' },
  { key: 'crm', project: 'crm-plugin', source: 'plugins/crm/web' },
  { key: 'purchasing', project: 'purchasing-plugin', source: 'plugins/purchasing/web' },
  { key: 'accounting', project: 'accounting-plugin', source: 'plugins/accounting/web' },
];

function log(message) {
  console.log(`[build-web-sme] ${message}`);
}

function fail(message) {
  console.error(`[build-web-sme] ERROR: ${message}`);
  process.exit(1);
}

function runNodeScript(relativePath) {
  const result = spawnSync(process.execPath, [join(ROOT, relativePath)], {
    cwd: ROOT,
    stdio: 'inherit',
  });
  if (result.error) {
    fail(`Cannot run ${relativePath}: ${result.error.message}`);
  }
  if (result.status !== 0) {
    process.exit(result.status ?? 1);
  }
}

function runNpm(args) {
  const result = spawnSync('npm', args, {
    cwd: ROOT,
    stdio: 'inherit',
    shell: IS_WINDOWS,
  });
  if (result.error) {
    fail(`Cannot run npm ${args.join(' ')}: ${result.error.message}`);
  }
  if (result.status !== 0) {
    process.exit(result.status ?? 1);
  }
}

/**
 * BUG-708: shared components and module projects resolve @angular/* / tslib
 * from the repository root node_modules. Dev hosts keep a symlink there; a
 * clean checkout or Docker build context does not, so create the same link
 * when it is missing.
 */
function ensureRootNodeModules() {
  const target = join(WEB_DIR, 'node_modules');
  if (!existsSync(target)) {
    fail('Missing src/frontend/web/node_modules; run npm install first.');
  }
  const link = join(ROOT, 'node_modules');
  if (existsSync(link)) {
    return;
  }
  try {
    symlinkSync(target, link, IS_WINDOWS ? 'junction' : 'dir');
    log('linked root node_modules -> src/frontend/web/node_modules');
  } catch (error) {
    log(`skip root node_modules link: ${error.message}`);
  }
}

/** Ensures every module UI resolves node_modules from the web workspace. */
function ensureModuleNodeModules() {
  const target = join(WEB_DIR, 'node_modules');
  if (!existsSync(target)) {
    fail('Missing src/frontend/web/node_modules; run npm install first.');
  }
  for (const module of MODULES) {
    const link = join(ROOT, module.source, 'node_modules');
    if (existsSync(link)) {
      continue;
    }
    try {
      symlinkSync(target, link, IS_WINDOWS ? 'junction' : 'dir');
      log(`linked ${module.source}/node_modules`);
    } catch (error) {
      log(`skip node_modules link for ${module.source}: ${error.message}`);
    }
  }
}

function formatBytes(bytes) {
  if (bytes >= 1024 * 1024) {
    return `${(bytes / (1024 * 1024)).toFixed(2)} MB`;
  }
  if (bytes >= 1024) {
    return `${(bytes / 1024).toFixed(1)} kB`;
  }
  return `${bytes} B`;
}

function assertFile(filePath, label) {
  if (!existsSync(filePath) || !statSync(filePath).isFile()) {
    fail(`Missing ${label}: ${filePath.replace(ROOT, '.')}`);
  }
}

/**
 * BUG-705: module bundles copy the host `public/i18n` dictionary through
 * angular.json assets, so keys added only to a module's `src/i18n` source were
 * missing from the served `/modules/<key>/i18n/*.json`. Merge the module
 * source dictionaries into the built module dictionaries (never removing host
 * keys) so the served dictionary always includes every module key.
 */
function mergeModuleSourceI18n() {
  for (const module of MODULES) {
    const sourceI18nDir = join(ROOT, module.source, 'src', 'i18n');
    if (!existsSync(sourceI18nDir) || !statSync(sourceI18nDir).isDirectory()) {
      continue;
    }
    const moduleI18nDir = join(WEB_BROWSER_DIST, 'modules', module.key, 'i18n');
    if (!existsSync(moduleI18nDir) || !statSync(moduleI18nDir).isDirectory()) {
      continue;
    }
    for (const file of readdirSync(sourceI18nDir).filter((name) => name.endsWith('.json'))) {
      const sourcePath = join(sourceI18nDir, file);
      const targetPath = join(moduleI18nDir, file);
      const sourceDict = JSON.parse(readFileSync(sourcePath, 'utf8'));
      const targetDict = existsSync(targetPath)
        ? JSON.parse(readFileSync(targetPath, 'utf8'))
        : {};
      const missingKeys = Object.keys(sourceDict).filter((key) => !(key in targetDict));
      if (missingKeys.length === 0) {
        continue;
      }
      const merged = { ...targetDict };
      for (const key of missingKeys) {
        merged[key] = sourceDict[key];
      }
      writeFileSync(targetPath, `${JSON.stringify(merged, null, 2)}\n`, 'utf8');
      log(`merged ${missingKeys.length} i18n keys from ${module.source}/src/i18n/${file} -> modules/${module.key}/i18n/${file}`);
    }
  }
}

function validateOutput() {
  assertFile(join(WEB_BROWSER_DIST, 'index.html'), 'web index.html');
  assertFile(join(WEB_BROWSER_DIST, 'i18n', 'vi.json'), 'web i18n/vi.json');
  assertFile(join(WEB_BROWSER_DIST, 'i18n', 'en.json'), 'web i18n/en.json');

  for (const module of MODULES) {
    const moduleDir = join(WEB_BROWSER_DIST, 'modules', module.key);
    assertFile(join(moduleDir, 'main.js'), `modules/${module.key}/main.js`);
    assertFile(join(moduleDir, 'styles.css'), `modules/${module.key}/styles.css`);
    const i18nDir = join(moduleDir, 'i18n');
    if (existsSync(i18nDir) && statSync(i18nDir).isDirectory()) {
      for (const file of MODULE_REQUIRED_I18N) {
        assertFile(join(i18nDir, file), `modules/${module.key}/i18n/${file}`);
      }
    }
  }
}

/**
 * BUG-789: deterministic cache-bust token for un-hashed module assets such as
 * `/modules/<key>/styles.css`. Hashing the built module stylesheets in module
 * key order changes the token whenever any module stylesheet changes and keeps
 * it stable across rebuilds of the same source.
 */
function computeModuleStylesToken() {
  const hash = createHash('sha256');
  for (const module of MODULES) {
    const stylesPath = join(WEB_BROWSER_DIST, 'modules', module.key, 'styles.css');
    assertFile(stylesPath, `modules/${module.key}/styles.css`);
    hash.update(`${module.key}\n`);
    hash.update(readFileSync(stylesPath));
    hash.update('\n');
  }
  return hash.digest('hex').slice(0, 16);
}

/**
 * Injects `<meta name="openerp-build-token" content="<token>">` into the built
 * `index.html` so the host (`@shared/module-host` versionModuleAssetUrl) can
 * version module stylesheet URLs. Fails the build if the tag cannot be verified.
 */
function injectBuildToken(token) {
  const indexPath = join(WEB_BROWSER_DIST, 'index.html');
  const html = readFileSync(indexPath, 'utf8');
  if (!html.includes('</head>')) {
    fail('web index.html is missing </head>; cannot inject build token');
  }
  const meta = `<meta name="${BUILD_TOKEN_META_NAME}" content="${token}">`;
  const existing = new RegExp(`<meta\\s+name="${BUILD_TOKEN_META_NAME}"[^>]*>`, 'i');
  const updated = existing.test(html)
    ? html.replace(existing, meta)
    : html.replace('</head>', `  ${meta}\n</head>`);
  writeFileSync(indexPath, updated, 'utf8');
  const verified = readFileSync(indexPath, 'utf8');
  if (!verified.includes(meta)) {
    fail(`failed to inject ${BUILD_TOKEN_META_NAME} meta tag into index.html`);
  }
  log(`injected ${BUILD_TOKEN_META_NAME}=${token} into index.html`);
}

function main() {
  const startedAt = Date.now();
  log('linking node_modules');
  ensureRootNodeModules();
  runNodeScript('scripts/link-plugin-node-modules.mjs');
  ensureModuleNodeModules();

  log('cleaning src/frontend/web/dist');
  rmSync(WEB_DIST, { recursive: true, force: true });

  log('building web app (production)');
  runNpm(['--prefix', 'src/frontend/web', 'run', 'build', '--', '--configuration', 'production']);
  assertFile(join(WEB_BROWSER_DIST, 'index.html'), 'web index.html');

  for (const module of MODULES) {
    log(`building ${module.project} -> dist/modules/${module.key}`);
    runNpm([
      '--prefix',
      'src/frontend/web',
      'exec',
      '--',
      'ng',
      'build',
      module.project,
      '--configuration',
      'production',
    ]);
    const builtDir = join(MODULE_OUT_ROOT, module.key);
    if (!existsSync(builtDir)) {
      fail(`Module build output missing: dist/modules/${module.key}`);
    }
    const mergedDir = join(WEB_BROWSER_DIST, 'modules', module.key);
    mkdirSync(mergedDir, { recursive: true });
    cpSync(builtDir, mergedDir, { recursive: true });
  }

  log('merging module i18n dictionaries');
  mergeModuleSourceI18n();

  log('validating dist output');
  validateOutput();

  log('injecting module styles build token');
  const buildToken = computeModuleStylesToken();
  injectBuildToken(buildToken);

  const lines = [];
  for (const module of MODULES) {
    const mainPath = join(WEB_BROWSER_DIST, 'modules', module.key, 'main.js');
    lines.push(`  modules/${module.key}/main.js — ${formatBytes(statSync(mainPath).size)}`);
  }
  const seconds = ((Date.now() - startedAt) / 1000).toFixed(1);
  console.log(`\n[build-web-sme] dist: ${WEB_BROWSER_DIST.replace(ROOT, '.')}`);
  console.log(lines.join('\n'));
  log(`done in ${seconds}s (${readdirSync(MODULE_OUT_ROOT).length} module bundles merged)`);
}

main();
