#!/usr/bin/env node
/**
 * Sprint 13 — BUG-383 / TR 4.7 QA retest of FL-09 s03 (Aging report).
 *
 * REAL served bundle (post PM decision 1 rebuild/restart) — NO route interception.
 * User: qa-s13-accountant@example.com (real least-privilege fixture role).
 * Modes: Desktop 1440x1000 + Mobile emulation 390x844.
 * Cases: ?report=aging (20 rows) and ?report=aging&size=200 (70 rows).
 * Asserts: rowCount == uniqueRowIds, 0 duplicate #id (rows + all table elements),
 *          console.error == 0, pageerror == 0, overflow == 0, 0 raw key / emoji.
 * Regression: XNT row ids stay <sku_id>; warehouse/stock/receipt keep legacy ids.
 * Full-viewport screenshots -> evidence/aging-fix-2026-12-16/.
 *
 * Usage: node scripts/qa/inventory-aging-retest.mjs
 */
import { createRequire } from 'node:module';
import { writeFileSync, existsSync, mkdirSync } from 'node:fs';
const require = createRequire('D:/Projects/open-erp/e2e/package.json');
const { chromium } = require('playwright');

const BASE = 'http://localhost:8088';
const ORIGIN = 'http://localhost:4200';
const EVIDENCE = 'D:/Projects/open-erp/docs/sprints/sprint_13_plugin_inventory/08_testing/evidence/aging-fix-2026-12-16';
const RESULTS = 'D:/Projects/open-erp/.tmp/s13-tr47-aging-retest-results.json';
const EMAIL = 'qa-s13-accountant@example.com';
const PASSWORD = 'QaS13!2026';
if (!existsSync(EVIDENCE)) mkdirSync(EVIDENCE, { recursive: true });
const sleep = (ms) => new Promise((r) => setTimeout(r, ms));

async function login() {
  const r = await fetch(`${BASE}/api/v1/auth/login`, { method: 'POST',
    headers: { 'Content-Type': 'application/json' }, body: JSON.stringify({ email: EMAIL, password: PASSWORD }) });
  const j = await r.json();
  if (r.status !== 200) throw new Error(`login ${EMAIL} -> ${r.status} ${JSON.stringify(j)}`);
  return j.data;
}
function jwtPayload(t) { return JSON.parse(Buffer.from(t.split('.')[1], 'base64url').toString('utf8')); }

const OUT = { runAt: new Date().toISOString(), user: EMAIL, note: 'REAL served bundle, no route interception', modes: {}, regression: {} };
const loginData = await login();
const jp = jwtPayload(loginData.access_token);
OUT.jwt = { email: jp.email, role: jp.role, inventoryPermissions: (jp.permissions || []).filter((x) => String(x).startsWith('inventory:')).sort() };
console.log(`login ok sub=${jp.sub} invPerms=${OUT.jwt.inventoryPermissions.join(',')}`);

const browser = await chromium.launch({ headless: true });

async function makePage(mode) {
  const viewport = mode === 'desktop' ? { width: 1440, height: 1000 } : { width: 390, height: 844 };
  const ctx = await browser.newContext({ viewport, isMobile: mode === 'mobile', hasTouch: mode === 'mobile' });
  await ctx.addInitScript((d) => {
    localStorage.setItem('openerp_token', d.token);
    localStorage.setItem('openerp_session_id', d.sid);
    localStorage.setItem('openerp_refresh_token', d.rt);
    localStorage.setItem('openerp_user', JSON.stringify(d.user));
    localStorage.setItem('openerp_lang', 'vi');
  }, { token: loginData.access_token, sid: loginData.session_id, rt: loginData.refresh_token, user: loginData.user });
  const page = await ctx.newPage();
  const consoleErrors = [], pageErrors = [];
  page.on('console', (m) => { if (m.type() === 'error') consoleErrors.push(m.text().slice(0, 220)); });
  page.on('pageerror', (e) => pageErrors.push(String(e.message || e).slice(0, 220)));
  return { ctx, page, viewport, consoleErrors, pageErrors };
}
async function waitRows(page, sel, min, timeout = 30000) {
  const t0 = Date.now();
  while (Date.now() - t0 < timeout) {
    try { const n = await page.evaluate((s) => document.querySelectorAll(s).length, sel); if (n >= min) return n; } catch {}
    await sleep(250);
  }
  return await page.evaluate((s) => document.querySelectorAll(s).length, sel).catch(() => 0);
}
async function metrics(page) {
  return await page.evaluate(() => {
    const rowSel = 'tr[id^="inventory-report-list-table-row-"]';
    const rows = [...document.querySelectorAll(rowSel)];
    const rowIds = rows.map((r) => r.id);
    const freq = new Map();
    for (const id of rowIds) freq.set(id, (freq.get(id) || 0) + 1);
    const dupRows = [...freq.entries()].filter(([, c]) => c > 1);
    const table = document.querySelector('#inventory-report-list-table');
    const allIds = table ? [...table.querySelectorAll('[id]')].map((e) => e.id) : [];
    const af = new Map();
    for (const id of allIds) af.set(id, (af.get(id) || 0) + 1);
    const dupAll = [...af.entries()].filter(([, c]) => c > 1);
    const text = document.body.innerText || '';
    return {
      rowCount: rowIds.length, uniqueRowIds: new Set(rowIds).size,
      duplicateRowKinds: dupRows.length, duplicateRowOccurrences: rowIds.length - new Set(rowIds).size,
      allIdsInTable: allIds.length, uniqueAllIdsInTable: new Set(allIds).size, duplicateAllIdKinds: dupAll.length,
      sampleDuplicateIds: dupAll.slice(0, 5).map(([id, c]) => `${id} x${c}`),
      sampleRowIds: rowIds.slice(0, 6),
      overflowPx: document.documentElement.scrollWidth - window.innerWidth,
      emoji: (text.match(/[\u{1F300}-\u{1FAFF}\u{2600}-\u{27BF}\u{FE0F}]/gu) || []).slice(0, 6),
      rawKeys: [...new Set(text.match(/\b(?:inventory|core|system|enum|PLUGIN_)[a-zA-Z0-9._-]+\b/g) || [])].slice(0, 6),
      url: location.href,
    };
  });
}
function verdict(m, ce, pe) {
  return m.rowCount > 0 && m.rowCount === m.uniqueRowIds && m.duplicateRowKinds === 0 &&
    m.allIdsInTable === m.uniqueAllIdsInTable && m.duplicateAllIdKinds === 0 &&
    ce.length === 0 && pe.length === 0 && m.overflowPx === 0 && m.emoji.length === 0 && m.rawKeys.length === 0;
}

try {
  for (const mode of ['desktop', 'mobile']) {
    const { ctx, page, viewport, consoleErrors, pageErrors } = await makePage(mode);
    OUT.modes[mode] = { viewport, cases: {} };
    for (const [tag, query, expectRows] of [['default', '?report=aging', 20], ['size200', '?report=aging&size=200', 70]]) {
      await page.goto(`${ORIGIN}/settings/apps/inventory/apps/inventory/reports${query}`, { waitUntil: 'domcontentloaded', timeout: 90000 });
      await page.waitForSelector('#inventory-root', { timeout: 60000 });
      const actualRows = await waitRows(page, 'tr[id^="inventory-report-list-table-row-"]', expectRows, 40000);
      await sleep(1000);
      const before = consoleErrors.length;
      const m = await metrics(page);
      // Scroll the sticky-table content to the bottom so 20-row vs 70-row states
      // are visually distinct (fixed viewport otherwise shows the same top rows).
      await page.evaluate(() => { const e = document.getElementById('inventory-report-scroll'); if (e) e.scrollTop = e.scrollHeight; });
      await sleep(500);
      const stamp = new Date().toISOString().replace(/[-:]/g, '').replace(/\..+/, '');
      const shot = `FL-09-AC-18-aging-${tag}-${mode}-${viewport.width}x${viewport.height}-${stamp}.png`;
      await page.screenshot({ path: `${EVIDENCE}/${shot}`, fullPage: false });
      const rec = { expectedRows: expectRows, actualRenderedRows: actualRows, ...m,
        consoleErrorCountAtStep: consoleErrors.length - before, consoleErrors: consoleErrors.slice(0, 6),
        pageErrorCount: pageErrors.length, pageErrors: pageErrors.slice(0, 6),
        expectedMatchesRendered: actualRows === expectRows, verdict: 'Fail' };
      rec.verdict = (verdict(m, consoleErrors.slice(before), pageErrors) && actualRows === expectRows) ? 'Pass' : 'Fail';
      OUT.modes[mode].cases[tag] = { ...rec, screenshot: `evidence/aging-fix-2026-12-16/${shot}` };
      console.log(`[${mode}/${tag}] rows=${m.rowCount}/${expectRows} unique=${m.uniqueRowIds} dupRow=${m.duplicateRowKinds} dupAll=${m.duplicateAllIdKinds} consoleErr=${rec.consoleErrorCountAtStep} overflow=${m.overflowPx} => ${rec.verdict}`);
    }
    // Regression spot-check on the SAME real served bundle: other screens keep legacy ids.
    await page.goto(`${ORIGIN}/settings/apps/inventory/apps/inventory/reports?report=xnt&from=2026-01-01T00:00:00Z&to=2026-12-31T23:59:59Z&size=200`, { waitUntil: 'domcontentloaded', timeout: 90000 });
    await page.waitForSelector('#inventory-root', { timeout: 60000 });
    await waitRows(page, 'tr[id^="inventory-report-list-table-row-"]', 1, 40000);
    await sleep(700);
    OUT.regression[`${mode}.xnt`] = await page.evaluate(() => {
      const ids = [...document.querySelectorAll('tr[id^="inventory-report-list-table-row-"]')].map((e) => e.id);
      const suffix = (s) => s.replace('inventory-report-list-table-row-', '');
      return { rowCount: ids.length, allSuffixAreSkuUuid: ids.length > 0 && ids.every((id) => /^[0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12}$/i.test(suffix(id))),
        hasCompositeBucketSuffix: ids.some((id) => /-(OVER|UNDER|NO_EXPIRY|EXPIR)/i.test(id)), sampleIds: ids.slice(0, 4) };
    });
    for (const [screen, prefix] of [['warehouses', 'warehouse'], ['stock', 'stock'], ['receipts', 'receipt']]) {
      await page.goto(`${ORIGIN}/settings/apps/inventory/apps/inventory/${screen}?size=200`, { waitUntil: 'domcontentloaded', timeout: 90000 });
      await page.waitForSelector('#inventory-root', { timeout: 60000 });
      await sleep(900);
      OUT.regression[`${mode}.${screen}`] = await page.evaluate((p) => {
        const ids = [...document.querySelectorAll(`tr[id^="inventory-${p}-list-table-row-"]`)].map((e) => e.id);
        const f = new Map(); for (const id of ids) f.set(id, (f.get(id) || 0) + 1);
        return { rowCount: ids.length, unique: new Set(ids).size, duplicates: [...f.values()].filter((c) => c > 1).length, sample: ids.slice(0, 2) };
      }, prefix);
    }
    await ctx.close();
  }
} catch (e) {
  OUT.error = e.stack || e.message;
  console.log('SCRIPT ERROR: ' + OUT.error);
} finally {
  await browser.close();
  writeFileSync(RESULTS, JSON.stringify(OUT, null, 2));
  const cases = Object.values(OUT.modes).flatMap((m) => Object.values(m.cases));
  console.log(`\nAging retest: cases=${cases.length} pass=${cases.filter((c) => c.verdict === 'Pass').length} fail=${cases.filter((c) => c.verdict === 'Fail').length} -> ${RESULTS}`);
}
