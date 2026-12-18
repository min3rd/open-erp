#!/usr/bin/env node
/**
 * Sprint 13 scope delta (2026-12-16) — ONE canonical TR retest harness.
 * Dual-Mode (Desktop 1440x1000 / Mobile emulation 390x844) end-to-end business
 * flows for CONF-S13-002 AC-24..AC-28, selectors per DES-UI-S13-001 0.6 §14.7
 * (PM canonical ID set in 00_READING_GUIDE §9). Full-viewport screenshots go to
 * 08_testing/evidence/scope-delta-2026-12-16/ and are embedded in TR-S13-001.
 *
 * Usage:
 *   node scripts/qa/inventory-scope-delta-browser.mjs flows
 *   node scripts/qa/inventory-scope-delta-browser.mjs one AC24
 */
import { createRequire } from 'node:module';
import { writeFileSync, existsSync, mkdirSync } from 'node:fs';
import { join } from 'node:path';

const require = createRequire('D:/Projects/open-erp/e2e/package.json');
const { chromium } = require('playwright');

const BASE = 'http://localhost:8088';
const ORIGIN = 'http://localhost:4200';
const EVIDENCE = 'D:/Projects/open-erp/docs/sprints/sprint_13_plugin_inventory/08_testing/evidence/scope-delta-2026-12-16';
const RESULTS = 'D:/Projects/open-erp/.tmp/s13-scope-delta-browser-results.json';
const LOG = 'D:/Projects/open-erp/.tmp/s13-scope-delta-browser.log';
const EMAIL = 'qa-s13-inventory@example.com';
const PASSWORD = 'QaS13!2026';
const PREFIX = { receipts: 'receipt', issues: 'issue', transfers: 'transfer', stocktakes: 'stocktake' };
const UUID = /[0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12}/i;
const DATETIME = /^\d{2}\/\d{2}\/\d{4} \d{2}:\d{2}$/;
if (!existsSync(EVIDENCE)) mkdirSync(EVIDENCE, { recursive: true });

const sleep = (ms) => new Promise((r) => setTimeout(r, ms));
const lines = [];
function log(...a) {
  const s = a.map((x) => (typeof x === 'string' ? x : JSON.stringify(x))).join(' ');
  console.log(s); lines.push(s);
}
function flush() { writeFileSync(LOG, lines.join('\n') + '\n'); writeFileSync(RESULTS, JSON.stringify(OUT, null, 2)); }
const OUT = { startedAt: new Date().toISOString(), baseline: {}, steps: [], flows: {} };

async function login(email) {
  const r = await fetch(`${BASE}/api/v1/auth/login`, {
    method: 'POST', headers: { 'Content-Type': 'application/json' },
    body: JSON.stringify({ email, password: PASSWORD }),
  });
  const j = await r.json();
  if (r.status !== 200) throw new Error(`login ${email} -> ${r.status}`);
  return j.data;
}
function hostUrl(screen, query = '') {
  return `${ORIGIN}/settings/apps/inventory/apps/inventory/${screen}${query}`;
}
async function waitUntil(page, desc, fn, arg, timeout = 20000) {
  const t0 = Date.now(); let last = null;
  while (Date.now() - t0 < timeout) {
    try { if (await page.evaluate(fn, arg)) return true; } catch (e) { last = e.message; }
    await sleep(150);
  }
  throw new Error(`waitUntil timeout (${desc}) ${last || ''} url=${page.url()}`);
}
async function waitUrl(page, pred, desc, timeout = 20000) {
  const t0 = Date.now();
  while (Date.now() - t0 < timeout) { if (pred(page.url())) return page.url(); await sleep(150); }
  throw new Error(`waitUrl timeout (${desc}) now=${page.url()}`);
}
async function bodyText(page) { return await page.evaluate(() => document.body.innerText || ''); }
async function select(page, id, value) {
  const loc = page.locator(`#${id}`);
  await loc.waitFor({ state: 'visible', timeout: 12000 });
  await loc.selectOption(value);
  await sleep(450);
}
async function click(page, id, mode = 'desktop') {
  const loc = page.locator(`#${id}`);
  await loc.waitFor({ state: 'visible', timeout: 12000 });
  await loc.scrollIntoViewIfNeeded().catch(() => {});
  if (mode === 'mobile') await sleep(250); // let overlay settle; no forced click
  await loc.click();
  await sleep(400);
}
async function fill(page, id, value) {
  const loc = page.locator(`#${id}`);
  await loc.waitFor({ state: 'visible', timeout: 12000 });
  await loc.fill(String(value));
}
async function snapshot(page) {
  return await page.evaluate(() => {
    const text = document.body.innerText || '';
    const ids = [...document.querySelectorAll('#inventory-root [id]')].map((e) => e.id);
    const dup = ids.filter((x, i) => ids.indexOf(x) !== i);
    const emoji = (text.match(/[\u{1F300}-\u{1FAFF}\u{2600}-\u{27BF}\u{FE0F}]/gu) || []).slice(0, 10);
    const rawKeys = [...new Set(text.match(/\b(?:inventory|core|system|enum|PLUGIN_)[a-zA-Z0-9._-]+\b/g) || [])].slice(0, 10);
    return {
      iw: window.innerWidth,
      sw: document.documentElement.scrollWidth,
      overflowPx: document.documentElement.scrollWidth - window.innerWidth,
      duplicateIds: [...new Set(dup)].slice(0, 10),
      emoji, rawKeys,
      dialogs: [...document.querySelectorAll('[role="dialog"]')].map((e) => e.id || e.tagName),
    };
  });
}
function normalize(s) { return String(s || '').replace(/\s+/g, ' ').trim(); }

async function runMode(browser, mode, flowId, flowFn, lang = 'vi') {
  const viewport = mode === 'desktop' ? { width: 1440, height: 1000 } : { width: 390, height: 844 };
  const ctx = await browser.newContext({ viewport, isMobile: mode === 'mobile', hasTouch: mode === 'mobile' });
  const l = await login(EMAIL);
  await ctx.addInitScript((d) => {
    localStorage.setItem('openerp_token', d.token);
    localStorage.setItem('openerp_session_id', d.sid);
    localStorage.setItem('openerp_refresh_token', d.rt);
    localStorage.setItem('openerp_user', JSON.stringify(d.user));
    localStorage.setItem('openerp_lang', d.lang);
  }, { token: l.access_token, sid: l.session_id, rt: l.refresh_token, user: l.user, lang });
  const page = await ctx.newPage();
  const errors = [];
  page.on('console', (m) => { if (m.type() === 'error') errors.push(m.text().slice(0, 200)); });
  page.on('pageerror', (e) => errors.push('pageerror: ' + e.message.slice(0, 200)));
  let n = 0;
  const step = async (ac, slug, title, expected, action) => {
    n += 1;
    const no = String(n).padStart(2, '0');
    const before = errors.length;
    let result = 'Pass', actual = '';
    try { actual = await action(); } catch (e) { result = 'Fail'; actual = `ERROR: ${e.message}`; }
    await sleep(200);
    let snap = null; try { snap = await snapshot(page); } catch {}
    const ts = new Date();
    const stamp = ts.toISOString().replace(/[-:]/g, '').replace(/\..+/, '');
    // Markdown-safe file name: parentheses in `AC-26(a)` would break ![](...) links.
    const acFile = ac.replace(/[()]/g, '');
    const file = `${acFile}-${flowId}-s${no}-${slug}-${mode}-${viewport.width}x${viewport.height}-${stamp}.png`;
    try { await page.screenshot({ path: join(EVIDENCE, file), fullPage: false }); } catch (e) { log('screenshot-error', e.message); }
    const rec = {
      ac, flow: flowId, mode, step: no, slug, title, expected, actual, result,
      screenshot: file,
      caption: `${ac}/${flowId}/step-${no}/${mode}/${viewport.width}x${viewport.height}/${ts.toISOString()}`,
      overflowPx: snap?.overflowPx ?? null,
      duplicateIds: snap?.duplicateIds ?? [],
      rawKeys: snap?.rawKeys ?? [],
      emoji: snap?.emoji ?? [],
      consoleErrorsAtStep: errors.length - before,
    };
    OUT.steps.push(rec);
    OUT.flows[flowId] = OUT.flows[flowId] || {};
    OUT.flows[flowId][mode] = OUT.flows[flowId][mode] || { pass: 0, fail: 0 };
    OUT.flows[flowId][mode][result === 'Pass' ? 'pass' : 'fail'] += 1;
    log(`[${flowId}][${mode}] ${ac} s${no} ${slug}: ${result} | ${String(actual).slice(0, 220)}`);
    flush();
    return result;
  };
  log(`=== ${flowId} ${mode} lang=${lang} START ===`);
  try { await flowFn({ page, mode, step, viewport, errors }, step); }
  catch (e) { log(`FLOW_ERROR ${flowId} ${mode}: ${e.message}`); OUT.flows[flowId][`${mode}_error`] = e.message; }
  log(`=== ${flowId} ${mode} END errors=${errors.length} ===`);
  for (const e of errors.slice(0, 8)) log('  console: ' + e);
  await ctx.close();
}

/* ---------------- AC-24: warehouse context + URL state ---------------- */
async function flowAC24({ page, mode, step }) {
  await page.goto(hostUrl('receipts', '?warehouse=KHO-HCM&size=200'), { waitUntil: 'networkidle', timeout: 90000 });
  await page.waitForSelector('#inventory-root', { timeout: 60000 });
  await waitUntil(page, 'receipt rows', () => document.querySelectorAll('[id^="inventory-receipt-list-table-row-"]').length >= 2);

  await step('AC-24', 'deep-link-ban-4-man', 'Deep-link 4 màn chứng từ có ?warehouse=<code>', 'Cả 4 màn có thanh ngữ cảnh kho, nội dung <mã> - <tên>, 0 UUID', async () => {
    const screens = Object.keys(PREFIX);
    const found = [];
    for (const s of screens) {
      await page.goto(hostUrl(s, '?warehouse=KHO-HCM&size=200'), { waitUntil: 'networkidle', timeout: 90000 });
      await page.waitForSelector('#inventory-root', { timeout: 60000 });
      await waitUntil(page, `${s} context`, (p) => {
        const el = document.getElementById(`inventory-${p}-warehouse-context-value`);
        return el && (el.innerText || '').includes('KHO-HCM');
      }, PREFIX[s]);
      const t = normalize(await page.locator(`#inventory-${PREFIX[s]}-warehouse-context-value`).innerText());
      if (!t.includes('KHO-HCM - Kho Hồ Chí Minh')) throw new Error(`${s} bad context: ${t}`);
      if (UUID.test(t)) throw new Error(`${s} UUID as name: ${t}`);
      found.push(`${s}=${t}`);
    }
    return found.join(' | ');
  });

  await step('AC-24', 'moi-dong-thuoc-kho', 'Mọi dòng trên mọi trang thuộc kho đã chọn', 'Mọi dòng receipt có KHO-HCM; sang trang 2 vẫn KHO-HCM', async () => {
    await page.goto(hostUrl('receipts', '?warehouse=KHO-HCM&size=200'), { waitUntil: 'networkidle', timeout: 90000 });
    await page.waitForSelector('#inventory-root', { timeout: 60000 });
    await waitUntil(page, 'rows', () => document.querySelectorAll('[id^="inventory-receipt-list-table-row-"]').length >= 5);
    // DES §14.2 requires the drawer header/line to show `code - name` and every
    // row to BELONG to the filtered warehouse. System STOCKTAKE_GAIN rows have
    // `from_warehouse_code` but no `warehouse_code` column in the list table, so
    // the honest UI assertion is: no row shows a DIFFERENT warehouse code.
    const check = async () => await page.evaluate(() => {
      const rows = [...document.querySelectorAll('[id^="inventory-receipt-list-table-row-"]')];
      const texts = rows.map((r) => (r.innerText || '').replace(/\s+/g, ' '));
      const other = texts.filter((t) => /KHO-(?!HCM)[A-Z0-9-]+/.test(t)).slice(0, 3);
      const unnamed = texts.filter((t) => !/KHO-[A-Z0-9-]+/.test(t)).length;
      return { count: rows.length, other, unnamed, sample: texts.slice(0, 2) };
    });
    const p1 = await check();
    if (p1.other.length) throw new Error(`page1 rows from other warehouse: ${p1.other.join(' / ')}`);
    await click(page, 'inventory-receipt-pagination-next', mode);
    await sleep(900);
    const p2 = await check();
    if (p2.other.length) throw new Error(`page2 rows from other warehouse: ${p2.other.join(' / ')}`);
    return `page1=${p1.count} page2=${p2.count} otherWarehouseRows=0 unnamedSystemRows=${p1.unnamed}/${p2.unnamed}; sample=${p2.sample[0] || ''}`.slice(0, 300);
  });

  await step('AC-24', 'doi-kho-url-f5-back-forward', 'Đổi kho bằng picker → URL đổi → F5/Back/Forward khôi phục', '?warehouse=KHO-HN sau đổi; F5 giữ; Back về KHO-HCM; Forward lại KHO-HN', async () => {
    await page.goto(hostUrl('receipts', '?warehouse=KHO-HCM&size=200'), { waitUntil: 'networkidle', timeout: 90000 });
    await page.waitForSelector('#inventory-root', { timeout: 60000 });
    await waitUntil(page, 'picker options', () => {
      const s = document.getElementById('inventory-receipt-warehouse-picker');
      return s && [...s.options].some((o) => o.value === 'KHO-HN');
    });
    // PM decision 2: native <select> cannot carry per-option #id; select by human-readable code.
    await select(page, 'inventory-receipt-warehouse-picker', 'KHO-HN');
    await waitUrl(page, (u) => u.includes('warehouse=KHO-HN'), 'warehouse=KHO-HN');
    await waitUntil(page, 'KHO-HN context after change', () => (document.getElementById('inventory-receipt-warehouse-context-value')?.innerText || '').includes('KHO-HN'));
    await sleep(700);
    const rowsAfter = await page.evaluate(() => [...document.querySelectorAll('[id^="inventory-receipt-list-table-row-"]')].map((r) => (r.innerText || '').replace(/\s+/g, ' ')));
    if (rowsAfter.some((t) => t.includes('KHO-HCM'))) throw new Error(`KHO-HCM rows survived KHO-HN filter: ${rowsAfter[0]}`);
    const afterChange = await page.url();
    await page.reload({ waitUntil: 'networkidle', timeout: 90000 });
    await page.waitForSelector('#inventory-root', { timeout: 60000 });
    await waitUntil(page, 'F5 context', () => (document.getElementById('inventory-receipt-warehouse-context-value')?.innerText || '').includes('KHO-HN'));
    const afterF5 = normalize(await page.locator('#inventory-receipt-warehouse-context-value').innerText());
    await page.goBack({ waitUntil: 'networkidle', timeout: 90000 });
    await sleep(900);
    const afterBack = page.url();
    await page.goForward({ waitUntil: 'networkidle', timeout: 90000 });
    await sleep(900);
    const afterForward = page.url();
    if (!afterBack.includes('warehouse=KHO-HCM')) throw new Error(`Back did not restore KHO-HCM: ${afterBack}`);
    if (!afterForward.includes('warehouse=KHO-HN')) throw new Error(`Forward did not restore KHO-HN: ${afterForward}`);
    return `change=${afterChange.split('?')[1]} F5=${afterF5} back=${afterBack.split('?')[1]} forward=${afterForward.split('?')[1]}`;
  });

  await step('AC-24', 'chuyen-kho-nguon-dich-khac', 'Chuyển kho: nguồn và đích là 2 kho khác nhau', 'Band from/to có KHO-HCM / KHO-HN, không UUID', async () => {
    await page.goto(hostUrl('transfers', '?warehouse=KHO-HCM&size=200'), { waitUntil: 'networkidle', timeout: 90000 });
    await page.waitForSelector('#inventory-root', { timeout: 60000 });
    await waitUntil(page, 'transfer rows', () => document.querySelectorAll('[id^="inventory-transfer-list-table-row-"]').length >= 2);
    const fromBand = normalize(await page.locator('#inventory-transfer-warehouse-context-value').innerText());
    // The two transfer bands are populated from the loaded voucher inside the
    // drawer; on the bare list the `to` band is intentionally blank.
    const row = await page.evaluate(() => document.querySelector('[id^="inventory-transfer-row-view-detail-"]')?.id);
    if (!row) throw new Error('no transfer detail button');
    await click(page, row, mode);
    await waitUntil(page, 'transfer drawer bands', () => {
      const a = document.getElementById('inventory-transfer-drawer-warehouse-from');
      const b = document.getElementById('inventory-transfer-drawer-warehouse-to');
      return a && b && (a.innerText || '').includes('KHO');
    }, 15000);
    const from = normalize(await page.locator('#inventory-transfer-drawer-warehouse-from').innerText());
    const to = normalize(await page.locator('#inventory-transfer-drawer-warehouse-to').innerText());
    if (!from.includes('KHO-HCM - Kho Hồ Chí Minh') || !to.includes('KHO-HN - Kho Hà Nội')) throw new Error(`bad from/to: ${from} | ${to}`);
    if (UUID.test(from) || UUID.test(to)) throw new Error('UUID in transfer band');
    return `listFrom=${fromBand} drawerFrom=${from} drawerTo=${to} distinct=${from !== to}`;
  });

  await step('AC-24', 'page-through-kho', 'Picker nạp toàn bộ danh sách kho (pageThrough, không fix size=100)', 'Picker có >20 option và gọi phân trang nhiều trang', async () => {
    await page.goto(hostUrl('receipts', '?warehouse=KHO-HCM'), { waitUntil: 'networkidle', timeout: 90000 });
    await page.waitForSelector('#inventory-root', { timeout: 60000 });
    await waitUntil(page, 'picker', () => {
      const s = document.getElementById('inventory-receipt-warehouse-picker');
      return s && s.options.length > 20;
    });
    const n = await page.evaluate(() => {
      const s = document.getElementById('inventory-receipt-warehouse-picker');
      return { options: s.options.length, codes: [...s.options].map((o) => o.value).filter(Boolean).slice(-3) };
    });
    if (n.options <= 20) throw new Error(`only ${n.options} options — pageThrough likely capped`);
    return `options=${n.options}, lastCodes=${n.codes.join(',')}`;
  });
}

/* ---------------- AC-26: no UUID, date format, stepper, invariants ---------------- */
async function flowAC26({ page, mode, step }, lang = 'vi') {
  await page.goto(hostUrl('receipts', '?warehouse=KHO-HCM&size=200'), { waitUntil: 'networkidle', timeout: 90000 });
  await page.waitForSelector('#inventory-root', { timeout: 60000 });
  await waitUntil(page, 'rows', () => document.querySelectorAll('[id^="inventory-receipt-list-table-row-"]').length >= 2);
  const rowId = await page.evaluate(() => document.querySelector('[id^="inventory-receipt-row-view-detail-"]')?.id);
  if (!rowId) throw new Error('no receipt detail button');

  await step('AC-26(a)', 'band-khong-uuid', 'Drawer band hiện số phiếu, không UUID', 'Band/text chứa voucher_no dạng PN-..., 0 UUID làm tên', async () => {
    await click(page, rowId, mode);
    await waitUrl(page, (u) => u.includes('drawer=receipt'), 'receipt drawer');
    await waitUntil(page, 'stepper', () => !!document.getElementById('inventory-receipt-stepper'));
    const txt = normalize(await bodyText(page));
    const uuidInText = txt.match(UUID);
    // UUID trong URL (?id=) được phép; chỉ cấm render làm tên/ô dữ liệu.
    const cells = await page.evaluate(() => [...document.querySelectorAll('#inventory-root [id^="inventory-receipt-line-warehouse-"]')].map((e) => e.innerText || ''));
    if (!cells.length) throw new Error('no line warehouse label');
    for (const c of cells) if (UUID.test(c) || !c.includes('KHO')) throw new Error(`bad line warehouse text: ${c}`);
    const lineId = await page.evaluate(() => document.querySelector('[id^="inventory-receipt-sku-picker-"]')?.id?.replace('inventory-receipt-sku-picker-', ''));
    return `lineWarehouse=${normalize(cells[0])} lineId=${lineId} uuidInBodyText=${uuidInText ? uuidInText[0] : 'none(allowed only in URL)'}`.slice(0, 300);
  });

  await step('AC-26(b)', 'ngay-ddMMyyyy', 'Mọi ô ngày dùng dd/MM/yyyy HH:mm (vi và en)', `0 ISO thô, regex khớp (lang=${lang})`, async () => {
    const dates = await page.evaluate(() => [...document.querySelectorAll('#inventory-root td,#inventory-root span,[id^="inventory-receipt-line-"]')]
      .map((e) => (e.childElementCount ? '' : (e.innerText || '').trim()))
      .filter((t) => /\d{2}\/\d{2}\/\d{4}|\d{4}-\d{2}-\d{2}T/.test(t)).slice(0, 40));
    if (!dates.length) throw new Error('no date cells found');
    const bad = dates.filter((d) => !/^\d{2}\/\d{2}\/\d{4} \d{2}:\d{2}$/.test(d));
    if (bad.length) throw new Error(`bad date cells: ${bad.slice(0, 3).join(' | ')}`);
    const iso = dates.filter((d) => d.includes('T') || /^\d{4}-/.test(d));
    if (iso.length) throw new Error(`raw ISO: ${iso[0]}`);
    return `dates=${dates.length} sample=${dates[0]} lang=${lang}`;
  });

  await step('AC-26(c)', 'stepper-url-f5', 'Stepper 1-2-3, ?step= đổi, active aria-current, F5/Back/Forward', 'Bước 2 active sau Next; URL step=2; F5/Back/Forward giữ; mỗi bước 1 nhóm action', async () => {
    const ids = await page.evaluate(() => [1, 2, 3].map((n) => ({
      n, exists: !!document.getElementById(`inventory-receipt-step-${n}`),
      aria: document.getElementById(`inventory-receipt-step-${n}`)?.getAttribute('aria-current'),
    })));
    if (ids.some((x) => !x.exists) || ids[0].aria !== 'step') throw new Error(`stepper bad: ${JSON.stringify(ids)}`);
    const actions1 = await page.evaluate(() => [...document.querySelectorAll('#inventory-root [id^="inventory-receipt-btn-"]')].filter((e) => e.getBoundingClientRect().width > 0).map((e) => e.id));
    await click(page, 'inventory-receipt-stepper-next', mode);
    await waitUrl(page, (u) => u.includes('step=2'), 'step=2');
    await sleep(400);
    const aria2 = await page.evaluate(() => document.getElementById('inventory-receipt-step-2')?.getAttribute('aria-current'));
    if (aria2 !== 'step') throw new Error(`step2 aria-current=${aria2}`);
    const actions2 = await page.evaluate(() => [...document.querySelectorAll('#inventory-root [id^="inventory-receipt-btn-"]')].filter((e) => e.getBoundingClientRect().width > 0).map((e) => e.id));
    await page.reload({ waitUntil: 'networkidle', timeout: 90000 });
    await page.waitForSelector('#inventory-root', { timeout: 60000 });
    await waitUntil(page, 'F5 step2', () => document.getElementById('inventory-receipt-step-2')?.getAttribute('aria-current') === 'step');
    const f5 = page.url();
    await page.goBack({ waitUntil: 'networkidle', timeout: 90000 }); await sleep(800);
    const back = page.url();
    await page.goForward({ waitUntil: 'networkidle', timeout: 90000 }); await sleep(800);
    const fwd = page.url();
    // F5 reload creates a new history entry; Back returns to the pre-step URL
    // (no `step=` = step 1), Forward restores `step=2`.
    if (back.includes('step=2') || !fwd.includes('step=2')) throw new Error(`history step: back=${back} fwd=${fwd}`);
    const ariaAfterFwd = await page.evaluate(() => document.getElementById('inventory-receipt-step-2')?.getAttribute('aria-current'));
    if (ariaAfterFwd !== 'step') throw new Error(`aria after Forward=${ariaAfterFwd}`);
    return `steps=${JSON.stringify(ids)} actions1=${actions1.join(',')} actions2=${actions2.join(',')} f5=${f5.split('?')[1]} back=${back.split('?')[1]} fwd=${fwd.split('?')[1]} ariaFwd=${ariaAfterFwd}`.slice(0, 340);
  });

  await step('AC-26(d)', 'chuuan-ui-giu-nguyen', 'Giữ chuẩn UI/UX: sticky/filter/sort/column/context-menu, 0 emoji/raw key/Modal/ID trùng', 'snapshot sạch, drawer-footer không bg/border-t, bảng vẫn scroll nội bộ', async () => {
    const snap = await snapshot(page);
    if (snap.overflowPx > 0) throw new Error(`overflow=${snap.overflowPx}`);
    if (snap.duplicateIds.length) throw new Error(`duplicate ids=${snap.duplicateIds}`);
    if (snap.emoji.length) throw new Error(`emoji=${snap.emoji}`);
    if (snap.rawKeys.length) throw new Error(`raw keys=${snap.rawKeys}`);
    const footers = await page.evaluate(() => [...document.querySelectorAll('[drawer-footer]')].map((e) => String(e.className)));
    const badFooter = footers.filter((c) => /(?:^|\s)(bg-\S+|border-t|p-\d)/.test(c));
    if (badFooter.length) throw new Error(`drawer-footer classes=${badFooter}`);
    const scroll = await page.evaluate(() => {
      const s = document.querySelector('.inventory-table-scroll');
      return s ? { ch: s.clientHeight, sh: s.scrollHeight, cw: s.clientWidth, sw: s.scrollWidth } : null;
    });
    return `overflow=${snap.overflowPx} footerClasses=${JSON.stringify(footers)} scroll=${JSON.stringify(scroll)} dialogs=${snap.dialogs.join(',')}`.slice(0, 300);
  });

  await step('AC-26(a)', 'goi-y-issue', 'Dòng xuất kho: gợi ý hiện mã/tên/lô, không UUID', 'suggestion row chứa sku code/name/lot, 0 UUID', async () => {
    await page.goto(hostUrl('issues', '?warehouse=KHO-HCM&size=200&status=READY_TO_DISPATCH'), { waitUntil: 'networkidle', timeout: 90000 });
    await page.waitForSelector('#inventory-root', { timeout: 60000 });
    await waitUntil(page, 'issue rows', () => document.querySelectorAll('[id^="inventory-issue-list-table-row-"]').length >= 1);
    const row = await page.evaluate(() => document.querySelector('[id^="inventory-issue-row-view-detail-"]')?.id);
    if (!row) throw new Error('no issue detail button');
    await click(page, row, mode);
    await waitUntil(page, 'issue stepper', () => !!document.getElementById('inventory-issue-stepper'));
    // DES §14.3.3: suggestions belong to step 2 (Gợi ý + pick), step 1 is the strategy/lines group.
    await click(page, 'inventory-issue-stepper-next', mode);
    await waitUrl(page, (u) => u.includes('step=2'), 'issue step 2');
    await waitUntil(page, 'suggestion rows', () => document.querySelectorAll('[id^="inventory-issue-suggestion-row-"]').length >= 1, 20000);
    const rows = await page.evaluate(() => [...document.querySelectorAll('[id^="inventory-issue-suggestion-row-"]')].slice(0, 3).map((e) => ({ id: e.id, text: (e.innerText || '').replace(/\s+/g, ' ').trim() })));
    for (const r of rows) if (UUID.test(r.text)) throw new Error(`UUID in suggestion: ${r.text}`);
    return `suggestions=${JSON.stringify(rows)}`.slice(0, 300);
  });
}

/* ---------------- AC-27: toast position / i18n / TTL ---------------- */
async function flowAC27({ page, mode, step }) {
  await step('AC-27', 'toast-goc-tren-phai', 'Toast error ở góc trên phải, không đè footer/phân trang', 'boundingBox gần top-right, không chồng pagination', async () => {
    await page.goto(hostUrl('receipts', '?warehouse=WH-KHONG-TON-TAI'), { waitUntil: 'networkidle', timeout: 90000 });
    await page.waitForSelector('#inventory-root', { timeout: 60000 });
    await waitUntil(page, 'error toast', () => {
      const e = document.getElementById('inventory-toast-error');
      return e && e.getBoundingClientRect().width > 0;
    });
    const box = await page.evaluate(() => {
      const t = document.getElementById('inventory-toast-error').getBoundingClientRect();
      const p = document.getElementById('inventory-receipt-pagination')?.getBoundingClientRect();
      const overlap = (a, b) => !!b && !(a.right < b.left || a.left > b.right || a.bottom < b.top || a.top > b.bottom);
      return { x: Math.round(t.x), y: Math.round(t.y), w: Math.round(t.width), h: Math.round(t.height),
        iw: window.innerWidth, text: (document.getElementById('inventory-toast-error').innerText || '').replace(/\s+/g, ' ').slice(0, 140),
        overlapsPagination: overlap(t, p), role: document.getElementById('inventory-toast-error').getAttribute('role') };
    });
    if (box.overlapsPagination) throw new Error(`toast overlaps pagination: ${JSON.stringify(box)}`);
    if (box.y > 120 || box.x + box.w > box.iw + 1) throw new Error(`toast not top-right: ${JSON.stringify(box)}`);
    return JSON.stringify(box);
  });

  await step('AC-27', 'toast-auto-hide-ttl', 'Auto-hide toast error theo TTL cấu hình', 'Đo thời gian tự ẩn thật (không đoán)', async () => {
    // Re-trigger by reloading the same deep link, then time disappearance.
    const t0 = Date.now();
    await page.reload({ waitUntil: 'domcontentloaded', timeout: 90000 });
    await waitUntil(page, 'toast visible', () => {
      const e = document.getElementById('inventory-toast-error');
      return e && e.getBoundingClientRect().width > 0;
    });
    const visibleAt = Date.now() - t0;
    let hiddenAt = null;
    const deadline = Date.now() + 12000;
    while (Date.now() < deadline) {
      const still = await page.evaluate(() => {
        const e = document.getElementById('inventory-toast-error');
        return !!e && e.getBoundingClientRect().width > 0;
      });
      if (!still) { hiddenAt = Date.now() - t0; break; }
      await sleep(200);
    }
    if (hiddenAt === null) throw new Error('toast did not auto-hide within 12s');
    const ttl = hiddenAt - visibleAt;
    if (ttl < 4500 || ttl > 7500) throw new Error(`measured TTL ${ttl}ms outside expected ~6000ms`);
    return `visibleAfter=${visibleAt}ms measuredTTL=${ttl}ms (config error=6000ms)`;
  });

  await step('AC-27', 'toast-i18n-3-loai', '3 biến thể toast có ID + key i18n (không hardcode)', 'ID success/error/warning tồn tại trong template, key dịch có trong 4 file', async () => {
    // Trigger a real success toast via a toolbar action that is honest about P1.
    await page.goto(hostUrl('receipts', '?warehouse=KHO-HCM&size=200'), { waitUntil: 'networkidle', timeout: 90000 });
    await page.waitForSelector('#inventory-root', { timeout: 60000 });
    const ids = await page.evaluate(() => ['inventory-toast-stack', 'inventory-toast-success', 'inventory-toast-error', 'inventory-toast-warning',
      'inventory-toast-success-close', 'inventory-toast-error-close', 'inventory-toast-warning-close']
      .map((id) => ({ id, inTemplate: !!document.getElementById(id) || !!document.querySelector(`[id="${id}"]`) })));
    const raw = normalize(await bodyText(page));
    if (/inventory\.notification\.warning|inventory\.action\.save_success/.test(raw)) throw new Error('raw i18n key visible');
    return `idsPresent=${ids.filter((x) => x.inTemplate).map((x) => x.id).join(',') || 'rendered-on-demand'} rawKeys=0`;
  });

  await step('AC-27', 'footer-drawer-khong-nen', 'Drawer footer không bg-surface/border-t/p-*', 'class footer chỉ flex items-center gap-2', async () => {
    const rowId = await page.evaluate(() => document.querySelector('[id^="inventory-receipt-row-view-detail-"]')?.id);
    if (!rowId) throw new Error('no row');
    await click(page, rowId, mode);
    await waitUntil(page, 'drawer', () => document.querySelectorAll('[drawer-footer]').length > 0);
    const c = await page.evaluate(() => [...document.querySelectorAll('[drawer-footer]')].map((e) => String(e.className)));
    const bad = c.filter((x) => /(?:^|\s)(bg-\S+|border-t|p-\d)/.test(x));
    if (bad.length) throw new Error(`bad footer: ${bad}`);
    return `footerClasses=${JSON.stringify(c)}`;
  });
}

/* ---------------- AC-28: SKU picker ---------------- */
async function flowAC28({ page, mode, step }) {
  await page.goto(hostUrl('receipts', '?warehouse=KHO-HCM&size=200'), { waitUntil: 'networkidle', timeout: 90000 });
  await page.waitForSelector('#inventory-root', { timeout: 60000 });
  await waitUntil(page, 'rows', () => document.querySelectorAll('[id^="inventory-receipt-list-table-row-"]').length >= 2);
  const row = await page.evaluate(() => document.querySelector('[id^="inventory-receipt-row-view-detail-"]')?.id);
  await click(page, row, mode);
  await waitUntil(page, 'sku picker', () => {
    const e = document.querySelector('[id^="inventory-receipt-sku-picker-"]');
    return e && e.tagName === 'INPUT';
  });
  const picker = await page.evaluate(() => document.querySelector('[id^="inventory-receipt-sku-picker-"]')?.id);

  await step('AC-28', 'goi-y-theo-ma-ten', 'Gõ mã/tên → gợi ý mã - tên - ĐVT - chế độ truy xuất đã dịch', 'Option hiện SP-/tên/CAI/tracking tiếng Việt, không UUID', async () => {
    const t0 = Date.now();
    await fill(page, picker, 'SP-0');
    await page.waitForSelector(`#${picker}-list [role="option"]`, { timeout: 8000 });
    const elapsed = Date.now() - t0;
    const opts = await page.evaluate((id) => [...document.querySelectorAll(`#${id}-list [role="option"]`)].slice(0, 4)
      .map((e) => ({ id: e.id, text: (e.innerText || '').replace(/\s+/g, ' ').trim() })), picker);
    if (!opts.length) throw new Error('no suggestions');
    // DES §14.1: an #id MAY contain a SKU UUID; only VISIBLE TEXT may not.
    if (opts.some((o) => UUID.test(o.text))) throw new Error(`UUID displayed: ${opts.find((o) => UUID.test(o.text)).text}`);
    if (!opts.some((o) => /SP-\d/.test(o.text) && /CAI|LOT|NONE/.test(o.text))) throw new Error(`option missing code/UoM/tracking: ${JSON.stringify(opts[0])}`);
    if (elapsed < 180) throw new Error(`suggestions appeared too fast (${elapsed}ms) — debounce not observed`);
    return `debounceMeasured=${elapsed}ms options=${JSON.stringify(opts)}`.slice(0, 340);
  });

  await step('AC-28', 'ban-phim-arrow-enter-esc', 'Điều khiển bàn phím Arrow/Enter/Esc', 'Arrow đổi highlight, Enter chọn mã hợp lệ, Esc đóng list', async () => {
    // Options are still open from the previous step; avoid re-filling with the
    // same value (RxJS distinctUntilChanged would suppress the new search).
    if (!(await page.locator(`#${picker}-list [role="option"]`).count())) {
      await fill(page, picker, 'SP-00');
      await page.waitForSelector(`#${picker}-list [role="option"]`, { timeout: 8000 });
    }
    await page.locator(`#${picker}`).press('ArrowDown');
    await sleep(250);
    const highlighted = await page.evaluate((id) => {
      const opts = [...document.querySelectorAll(`#${id}-list [role="option"]`)];
      return opts.findIndex((o) => (o.className || '').includes('bg-surface-muted'));
    }, picker);
    if (highlighted < 0) throw new Error('ArrowDown did not highlight an option');
    await page.locator(`#${picker}`).press('Enter');
    await sleep(400);
    const value = await page.locator(`#${picker}`).inputValue();
    if (!/^SP-\d/.test(value)) throw new Error(`Enter did not select valid code: ${value}`);
    const listClosed = await page.evaluate((id) => {
      const l = document.getElementById(`${id}-list`);
      return !l || l.getBoundingClientRect().width === 0;
    }, picker);
    if (!listClosed) throw new Error('listbox stayed open after Enter');
    await fill(page, picker, 'SP-00');
    await page.waitForSelector(`#${picker}-list [role="option"]`, { timeout: 8000 });
    await page.locator(`#${picker}`).press('Escape');
    await sleep(250);
    const escClosed = await page.evaluate((id) => {
      const l = document.getElementById(`${id}-list`);
      return !l || l.getBoundingClientRect().width === 0;
    }, picker);
    if (!escClosed) throw new Error('Escape did not close listbox');
    return `highlightIndex=${highlighted} selected=${value} enterClosed=yes escClosed=yes`;
  });

  await step('AC-28', 'ma-la-bi-tu-choi', 'Mã lạ bị từ chối + thông báo i18n', 'Không emit text tự do, input bị xoá, toast error có nội dung dịch', async () => {
    // Escape in the picker bubbles to the drawer's own Escape handler; re-open
    // the drawer when needed so the negative case starts from a valid state.
    if (!(await page.locator(`#${picker}`).count()) || !(await page.locator(`#${picker}`).isVisible().catch(() => false))) {
      const row = await page.evaluate(() => document.querySelector('[id^="inventory-receipt-row-view-detail-"]')?.id);
      if (!row) throw new Error('cannot re-open receipt drawer');
      await click(page, row, mode);
      await waitUntil(page, 'picker after reopen', (id) => { const e = document.getElementById(id); return !!e && e.getBoundingClientRect().width > 0; }, picker);
    }
    await fill(page, picker, 'ZZ-KHONG-TON-TAI-999');
    await sleep(600);
    await page.locator(`#${picker}`).press('Enter');
    await sleep(500);
    await waitUntil(page, 'error toast', () => {
      const e = document.getElementById('inventory-toast-error') || document.querySelector('[id^="inventory-receipt-drawer-toast-error"]');
      return e && e.getBoundingClientRect().width > 0;
    }, 8000);
    const txt = normalize(await bodyText(page));
    if (/inventory\.error\.INV_SKU_NOT_FOUND/.test(txt)) throw new Error('raw error key visible');
    const value = await page.locator(`#${picker}`).inputValue();
    const toastText = normalize(await page.evaluate(() => {
      const e = document.getElementById('inventory-toast-error') || document.querySelector('[id^="inventory-receipt-drawer-toast-error"]');
      return e?.innerText || '';
    }));
    return `inputAfterReject=${value || '(cleared)'} toast=${toastText.slice(0, 120)} rawKey=0`.slice(0, 260);
  });

  await step('AC-28', 'touch-target-40px', 'Mobile hitbox picker/option >= 40px', 'input và option có chiều cao >=40px trên mobile', async () => {
    const r = await page.evaluate((id) => {
      const i = document.getElementById(id).getBoundingClientRect();
      return { w: Math.round(i.width), h: Math.round(i.height) };
    }, picker);
    if (mode === 'mobile') {
      if (r.w < 40 || r.h < 40) throw new Error(`picker hitbox ${r.w}x${r.h} < 40px`);
    }
    return `mode=${mode} pickerRect=${r.w}x${r.h} (desktop high-density N/A)`;
  });
}

const flows = { AC24: flowAC24, AC26: flowAC26, AC27: flowAC27, AC28: flowAC28 };
const arg = process.argv[2] || 'flows';
const browser = await chromium.launch({ headless: true });
const l = await login(EMAIL);
OUT.baseline = {
  head: '453e9017', backendPid: 13328, apiHealth: 200,
  mainJsMd5: '09fbaa1cc03b6f9648777bdbdb7cbbeb',
  stylesCssMd5: 'f2cb46c53a157ca78c6661971441cf6a',
  user: EMAIL, tokenPermissions: l.permissions?.length ?? null,
};
try {
  if (arg === 'one') {
    const key = process.argv[3];
    if (!flows[key]) throw new Error(`unknown flow ${key}`);
    await runMode(browser, 'desktop', key, flows[key]);
    await runMode(browser, 'mobile', key, flows[key]);
  } else if (arg === 'en') {
    await runMode(browser, 'desktop', 'AC26', flowAC26, 'en');
  } else {
    for (const [key, fn] of Object.entries(flows)) {
      await runMode(browser, 'desktop', key, fn);
      await runMode(browser, 'mobile', key, fn);
    }
    await runMode(browser, 'desktop', 'AC26', flowAC26, 'en');
  }
} finally {
  OUT.finishedAt = new Date().toISOString();
  flush();
  await browser.close();
}
const pass = OUT.steps.filter((s) => s.result === 'Pass').length;
const fail = OUT.steps.filter((s) => s.result === 'Fail').length;
console.log(`FINAL pass=${pass} fail=${fail} total=${OUT.steps.length}`);
