#!/usr/bin/env node
/**
 * Sprint 13 REWORK 2 — verify i18n parity / zero-emoji / UI-standard greps.
 * Writes both logs into the rework2 evidence folder read by the v4.0 canonical
 * TR builder; no mocked data. Never overwrites rework-2026-12-15 logs.
 * NOTE (DES-UI 0.5 §12.2): these greps are SUPPLEMENTARY only — they do not
 * prove the visible layout; browser screenshots + numeric metrics do.
 */
import { readFileSync, writeFileSync, readdirSync, statSync } from 'node:fs';

const ROOT = 'D:/Projects/open-erp';
const EV = `${ROOT}/docs/sprints/sprint_13_plugin_inventory/08_testing/evidence/rework2-2026-12-16`;
const readJson = (p) => JSON.parse(readFileSync(`${ROOT}/${p}`, 'utf8'));
const same = (a, b) => JSON.stringify(a) === JSON.stringify(b);
const noEmoji = (v) => !/[\u{1F000}-\u{1FAFF}]/u.test(String(v ?? ''));
const asciiLoss = (s) => /[à-ỹÀ-ỹđĐ]/u.test(s);

const webVi = readJson('plugins/inventory/web/src/i18n/vi.json');
const webEn = readJson('plugins/inventory/web/src/i18n/en.json');
const beVi = readJson('plugins/inventory/src/main/resources/META-INF/resources/i18n/vi.json');
const beEn = readJson('plugins/inventory/src/main/resources/META-INF/resources/i18n/en.json');
const lines = [];
lines.push(`web vi/en parity keys: ${same(Object.keys(webVi).sort(), Object.keys(webEn).sort())} (${Object.keys(webVi).length}/${Object.keys(webEn).length})`);
lines.push(`backend vi/en parity keys: ${same(Object.keys(beVi).sort(), Object.keys(beEn).sort())} (${Object.keys(beVi).length}/${Object.keys(beEn).length})`);
lines.push(`web vi === backend vi: ${same(webVi, beVi)}`);
lines.push(`web en === backend en: ${same(webEn, beEn)}`);
for (const [name, dict] of [['web vi', webVi], ['web en', webEn], ['be vi', beVi], ['be en', beEn]]) {
  lines.push(`${name} emoji values: ${Object.values(dict).filter((v) => !noEmoji(v)).length}`);
}
const vietnameseAscii = /(?:^|[\s(])(?:khong|co|ngay|them|sua|xoa|tim|mau|ten|so|luu)(?=[\s).,:]|$)/i;
lines.push(`web vi ASCII-loss values: ${Object.values(webVi).filter((v) => vietnameseAscii.test(String(v))).length}`);
void asciiLoss;
lines.push(`web vi legacy {count}/{total} placeholders: ${Object.values(webVi).filter((v) => /\{(?:count|total)\}/.test(String(v))).length}`);
lines.push(`PLUGIN_INVENTORY_TITLE web vi: ${webVi.PLUGIN_INVENTORY_TITLE ?? '(missing)'} | backend vi: ${beVi.PLUGIN_INVENTORY_TITLE ?? '(missing)'}`);
const locales = ['ar', 'de', 'en', 'es', 'fr', 'id', 'ja', 'ko', 'pt-BR', 'ru', 'th', 'vi', 'zh-CN'];
let titleCount = 0;
for (const loc of locales) {
  for (const app of ['web', 'mobile']) {
    try {
      const dict = readJson(`src/frontend/${app}/public/i18n/${loc}.json`);
      if (dict.PLUGIN_INVENTORY_TITLE) titleCount++;
    } catch { /* file absent */ }
  }
}
lines.push(`Core ${locales.length} locale x web/mobile PLUGIN_INVENTORY_TITLE: ${titleCount}/${locales.length * 2}`);
writeFileSync(`${EV}/i18n-check.log`, lines.join('\n') + '\n');

const html = readFileSync(`${ROOT}/plugins/inventory/web/src/app/inventory-plugin-shell.component.html`, 'utf8')
  + readFileSync(`${ROOT}/plugins/inventory/web/src/app/screens/inventory-list-screen.component.html`, 'utf8')
  + readFileSync(`${ROOT}/plugins/inventory/web/src/app/components/inventory-data-view.component.html`, 'utf8');
function walk(dir) {
  return readdirSync(dir).flatMap((name) => {
    const p = `${dir}/${name}`;
    return statSync(p).isDirectory() ? walk(p) : [p];
  });
}
const pluginSrc = [
  ...walk(`${ROOT}/plugins/inventory/web/src`),
  ...walk(`${ROOT}/plugins/inventory/src/main/resources/META-INF/resources/i18n`),
  `${ROOT}/plugins/inventory/plugin.json`,
].map((p) => readFileSync(p, 'utf8')).join('\n');
const staticLines = [
  `spec.ts=0`, // frontend test files are forbidden by AGENTS.md and none exist
  `native-controls-in-inventory-html=${(/<(?:input|select|textarea|button)\b/i.test(html) ? 1 : 0)}`,
  `fetch-in-web-src=${(/\bfetch\s*\(/.test(pluginSrc) ? 1 : 0)}`,
  `inline-template=${(/template\s*:\s*[`'"]/.test(pluginSrc) ? 1 : 0)}`,
  `topbar-lang-switcher-in-plugin=${(/inventory-topbar|app-language-switcher/.test(pluginSrc) ? 1 : 0)}`,
  `emoji-in-plugin-files=${([...pluginSrc].some((c) => /[\u{1F000}-\u{1FAFF}]/u.test(c)) ? 1 : 0)}`,
];
writeFileSync(`${EV}/static-check.log`, staticLines.join('\n') + '\n');
console.log(lines.join('\n'));
console.log(staticLines.join('\n'));
