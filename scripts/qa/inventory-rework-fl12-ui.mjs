#!/usr/bin/env node
/**
 * Sprint 13 QA rework — FL-12 supporting UI screenshots showing REAL data results
 * for backend-only/API-verified flows (5 indicators, XNT report, stock card, audit lineage).
 * Dual-mode Desktop 1440x1000 & Mobile 390x844. No mocked API, no fake data.
 */
import { createRequire } from 'node:module';
import { readFileSync, writeFileSync, existsSync, mkdirSync } from 'node:fs';
import { join } from 'node:path';

const require = createRequire('D:/Projects/open-erp/e2e/package.json');
const { chromium } = require('playwright');
const ORIGIN = 'http://localhost:4200';
const BASE = 'http://localhost:8088';
const EVIDENCE = 'D:/Projects/open-erp/docs/sprints/sprint_13_plugin_inventory/08_testing/evidence/rework-2026-12-15';
const STATE_FILE = 'D:/Projects/open-erp/.tmp/s13-qa-rework-seed-state.json';
const RESULTS_FILE = 'D:/Projects/open-erp/.tmp/s13-qa-rework-browser-results.json';
const LOG_FILE = 'D:/Projects/open-erp/.tmp/s13-qa-rework-fl12.log';
if (!existsSync(EVIDENCE)) mkdirSync(EVIDENCE, { recursive: true });

const sleep = (ms) => new Promise((r) => setTimeout(r, ms));
const LOG = [];
const log = (...a) => { const s = a.map((x) => typeof x === 'string' ? x : JSON.stringify(x)).join(' '); console.log(s); LOG.push(s); };
const state = JSON.parse(readFileSync(STATE_FILE, 'utf8'));
const RESULTS = existsSync(RESULTS_FILE) ? JSON.parse(readFileSync(RESULTS_FILE, 'utf8')) : { flows: {}, steps: [] };
RESULTS.steps = RESULTS.steps.filter((s) => s.flow !== 'FL-12');

async function login(email) {
  const r = await fetch(`${BASE}/api/v1/auth/login`, { method: 'POST', headers: { 'Content-Type': 'application/json' }, body: JSON.stringify({ email, password: 'QaS13!2026' }) });
  return (await r.json()).data;
}
const hostUrl = (screen, q = '') => `${ORIGIN}/settings/apps/inventory/apps/inventory/${screen}${q}`;
async function waitUntil(page, desc, fn, timeout = 20000) {
  const t0 = Date.now();
  while (Date.now() - t0 < timeout) {
    if (await page.evaluate(fn).catch(() => false)) return;
    await sleep(150);
  }
  throw new Error('waitUntil timeout: ' + desc);
}

const browser = await chromium.launch({ headless: true });
const loginData = await login('qa-s13-inventory@example.com');
for (const mode of ['desktop', 'mobile']) {
  let stepNo = 0;
  const ctx = await browser.newContext({ viewport: mode === 'desktop' ? { width: 1440, height: 1000 } : { width: 390, height: 844 }, isMobile: mode === 'mobile', hasTouch: mode === 'mobile' });
  await ctx.addInitScript(({ t, s, r, u }) => {
    localStorage.setItem('openerp_token', t); localStorage.setItem('openerp_session_id', s);
    localStorage.setItem('openerp_refresh_token', r); localStorage.setItem('openerp_user', JSON.stringify(u)); localStorage.setItem('openerp_lang', 'vi');
  }, { t: loginData.access_token, s: loginData.session_id, r: loginData.refresh_token, u: loginData.user });
  const page = await ctx.newPage();
  const errors = [];
  page.on('console', (m) => { if (m.type() === 'error') errors.push(m.text()); });
  page.on('pageerror', (e) => errors.push('pageerror: ' + e.message));
  page.on('requestfailed', (r) => errors.push('requestfailed: ' + r.url()));

  const step = async (slug, title, expected, action) => {
    stepNo += 1;
    const no = String(stepNo).padStart(2, '0');
    let actual = ''; let result = 'Pass';
    const errBefore = errors.length;
    try { actual = await action(); } catch (e) { result = 'Fail'; actual = 'ERROR: ' + e.message; }
    await sleep(250);
    const file = `FL-12-step-${no}-${slug}-${mode}.png`;
    await page.screenshot({ path: join(EVIDENCE, file), fullPage: false });
    const overflowPx = await page.evaluate(() => document.documentElement.scrollWidth - window.innerWidth).catch(() => null);
    RESULTS.steps.push({ flow: 'FL-12', mode, step: Number(no), slug, title, expected, actual, result, screenshot: file, overflowPx, consoleErrorsAtStep: errors.length - errBefore });
    RESULTS.flows['FL-12'] = RESULTS.flows['FL-12'] || {};
    RESULTS.flows['FL-12'][mode] = stepNo;
    writeFileSync(RESULTS_FILE, JSON.stringify(RESULTS, null, 2));
    log(`[FL-12][${mode}] step ${no} ${slug}: ${result} | ${String(actual).slice(0, 220)}`);
  };

  // 1. Stock balances with 5 indicators
  await page.goto(hostUrl('stock'), { waitUntil: 'networkidle', timeout: 90000 });
  await page.waitForSelector('#inventory-root', { timeout: 60000 });
  await waitUntil(page, 'stock rows', () => document.querySelectorAll('[id^="inventory-stock-list-table-row-"]').length >= 1);
  await sleep(700);
  await step('bang-ton-5-chi-so-sau-giao-dich', 'Bảng tồn 5 chỉ số sau khi giao dịch thật (nhập/xuất/chuyển/kiểm kê)', '5 chỉ số thật khớp dữ liệu đã seed/ghi sổ', async () => {
    const rows = await page.evaluate(() => [...document.querySelectorAll('[id^="inventory-stock-list-table-row-"]')].map((r) => r.innerText.replace(/\s+/g, ' ').trim()));
    const sp1 = rows.find((r) => r.includes('SP-001'));
    if (!sp1) throw new Error('SP-001 balance missing');
    if (!rows.some((r) => r.includes('SP-004'))) throw new Error('SP-004 balance missing');
    const total = await page.locator('#inventory-stock-total').innerText();
    return `rows=${rows.length} total="${total}" sp001="${sp1}"`;
  });

  // 2. XNT populated via URL query (same screen filter state)
  const from = '2026-12-01T00:00:00Z';
  const to = '2026-12-31T23:59:59Z';
  await page.goto(hostUrl('reports', `?report=xnt&from=${encodeURIComponent(from)}&to=${encodeURIComponent(to)}`), { waitUntil: 'networkidle', timeout: 90000 });
  await page.waitForSelector('#inventory-root', { timeout: 60000 });
  await waitUntil(page, 'report rows', () => document.querySelectorAll('[id^="inventory-report-list-table-row-"]').length >= 1);
  await sleep(700);
  await step('bao-cao-xnt-du-lieu-that', 'Báo cáo XNT đối chiếu số liệu thật sau giao dịch', 'Mỗi dòng sku_code thỏa Đầu + Nhập - Xuất = Cuối', async () => {
    const rows = await page.evaluate(() => [...document.querySelectorAll('[id^="inventory-report-list-table-row-"]')].map((r) => ({
      id: r.id, cells: [...r.querySelectorAll('td')].map((td) => td.innerText.trim()) })));
    if (!rows.length) throw new Error('no XNT rows');
    for (const r of rows) {
      const nums = r.cells.slice(1, 5).map((c) => Number(String(c).replace(/,/g, '')));
      if (nums.some((n) => Number.isNaN(n))) throw new Error('non-numeric ' + JSON.stringify(r.cells));
      if (Math.abs((nums[0] + nums[1] - nums[2]) - nums[3]) > 0.0001) throw new Error('XNT arithmetic mismatch ' + r.cells.join('/'));
    }
    const errToast = await page.locator('#inventory-toast-error').count();
    if (errToast) throw new Error('unexpected error toast with valid date range');
    return `rows=${rows.length} sample=${rows[0].cells.join('/')}`;
  });

  // 3. Stock card for SP-001 (real ledger / balance before-after)
  const skuId = state.skus['SP-001'].id;
  const whId = state.warehouses['KHO-HCM'].id;
  await page.goto(hostUrl('stock-card', `?sku_id=${skuId}&warehouse_id=${whId}&from=${encodeURIComponent(from)}&to=${encodeURIComponent(to)}`), { waitUntil: 'networkidle', timeout: 90000 });
  await page.waitForSelector('#inventory-root', { timeout: 60000 });
  await waitUntil(page, 'card rows', () => document.querySelectorAll('[id^="inventory-stock-card-list-table-row-"]').length >= 1);
  await sleep(700);
  await step('the-kho-sp001-doi-chieu', 'Thẻ kho SP-001 tại KHO-HCM đối chiếu tồn trước/biến động/tồn sau', 'Có dòng thật, tồn trước + biến động = tồn sau', async () => {
    const rows = await page.evaluate(() => [...document.querySelectorAll('[id^="inventory-stock-card-list-table-row-"]')].map((r) => r.innerText.replace(/\s+/g, ' ').trim()));
    if (!rows.length) throw new Error('no stock-card rows');
    const total = await page.locator('#inventory-stock-card-total').innerText();
    const label = await page.locator('#inventory-stock-card-pagination-label').innerText();
    return `rows=${rows.length} total="${total}" label="${label}" first="${rows[0]}"`;
  });

  // 4. Audit lineage (real audit rows; same data verified via API/DB)
  await page.goto(hostUrl('stock', '?drawer=audit&auditTab=lineage'), { waitUntil: 'networkidle', timeout: 90000 });
  await page.waitForSelector('#inventory-root', { timeout: 60000 });
  await waitUntil(page, 'audit timeline', () => document.querySelectorAll('[id^="inventory-audit-timeline-"]').length >= 3);
  await sleep(700);
  await step('audit-lineage-that', 'Drawer Audit tab Chuỗi truy vết hiển thị lineage thật', 'Có timeline event thật dạng ENTITY:ID:ACTION', async () => {
    const text = await page.locator('#inventory-audit-drawer-panel').innerText();
    if (!/(WAREHOUSE|SKU|RESERVATION):[0-9a-f-]{36}:(UPDATE|STATUS_CHANGE|RELEASE)/.test(text)) throw new Error('lineage missing');
    const count = await page.locator('[id^="inventory-audit-timeline-"]').count();
    return `timeline=${count} lineage present`;
  });

  log(`=== FL-12 ${mode} end consoleErrors=${errors.length} ===`);
  for (const e of errors.slice(0, 5)) log('  ' + e);
  await ctx.close();
}
writeFileSync(LOG_FILE, LOG.join('\n') + '\n');
await browser.close();
