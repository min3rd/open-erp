/**
 * Checks that every i18n key referenced by the Word UI exists in the dictionary
 * served to the app (public/i18n). Catches a half-broken dictionary after edits.
 *
 *   node scripts/qa-i18n-keys.mjs
 */
import fs from 'node:fs';
import path from 'node:path';
import url from 'node:url';

const here = path.dirname(url.fileURLToPath(import.meta.url));
const appDir = path.resolve(here, '../src/app');
const ribbonDir = path.resolve(appDir, 'core/office');
const mobileViewerDir = 'D:/Projects/open-erp/src/frontend/mobile/src/app/pages/office-viewer';
const publicDictDir = 'D:/Projects/open-erp/src/frontend/web/public/i18n';
const mobilePublicDictDir = 'D:/Projects/open-erp/src/frontend/mobile/public/i18n';
const pluginDictDir = path.resolve(here, '../src/i18n');

const files = [
  path.join(appDir, 'office-webapp.component.html'),
  path.join(appDir, 'office-webapp.component.ts'),
  path.join(mobileViewerDir, 'office-viewer.page.html'),
  path.join(mobileViewerDir, 'office-viewer.page.ts'),
  ...fs.readdirSync(ribbonDir).filter((name) => name.endsWith('.ts')).map((name) => path.join(ribbonDir, name)),
];
const keys = new Set();
for (const file of files) {
  const text = fs.readFileSync(file, 'utf8');
  for (const match of text.matchAll(/'(office\.[a-zA-Z0-9_.]+)'/g)) {
    // Keys ending with '.' are prefixes concatenated at runtime (e.g. 'office.app.' + app()).
    if (!match[1].endsWith('.')) keys.add(match[1]);
  }
}

const report = { public: {}, mobilePublic: {}, standalone: {} };
let missingTotal = 0;
for (const name of fs.readdirSync(publicDictDir).filter((f) => f.endsWith('.json')).sort()) {
  const lang = name.replace(/\.json$/, '');
  const dict = JSON.parse(fs.readFileSync(path.join(publicDictDir, name), 'utf8').replace(/^\uFEFF/, ''));
  const missing = [...keys].filter((key) => dict[key] === undefined).sort();
  missingTotal += missing.length;
  report.public[lang] = { keys: keys.size, missing: missing.length, sample: missing.slice(0, 10) };
}
for (const name of fs.readdirSync(mobilePublicDictDir).filter((f) => f.endsWith('.json')).sort()) {
  const lang = name.replace(/\.json$/, '');
  const dict = JSON.parse(fs.readFileSync(path.join(mobilePublicDictDir, name), 'utf8').replace(/^\uFEFF/, ''));
  const missing = [...keys].filter((key) => dict[key] === undefined).sort();
  missingTotal += missing.length;
  report.mobilePublic[lang] = { keys: keys.size, missing: missing.length, sample: missing.slice(0, 10) };
}
for (const lang of ['vi', 'en']) {
  const dict = JSON.parse(fs.readFileSync(path.join(pluginDictDir, `${lang}.json`), 'utf8').replace(/^\uFEFF/, ''));
  const missing = [...keys].filter((key) => dict[key] === undefined).sort();
  missingTotal += missing.length;
  report.standalone[lang] = { keys: keys.size, missing: missing.length, sample: missing.slice(0, 10) };
}
console.log(JSON.stringify(report, null, 1));
process.exit(missingTotal > 0 ? 1 : 0);
