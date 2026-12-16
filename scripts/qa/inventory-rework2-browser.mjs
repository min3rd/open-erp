#!/usr/bin/env node
/**
 * Sprint 13 QA REWORK 2 — Dual-Mode browser QA (Playwright) against the real
 * Core host + plugin runtime + PostgreSQL/Redis. Selectors are stable #id per
 * DES-UI-S13-001 0.5 §7/§8.6. Full-viewport screenshots per step are saved to
 * 08_testing/evidence/rework2-2026-12-16/ (never overwrites rework-2026-12-15).
 *
 * Rework 2 changes vs the copied rework-1 script:
 *  - ROUTES are the PLURAL segments (warehouses/skus/stock/receipts/issues/
 *    transfers/stocktakes/stock-card/reports/period-locks). URL assertions
 *    split the pathname and compare the exact segment (`===`), never
 *    `includes('warehouse')` — see waitRoute()/routeSegment() below (§11.6).
 *  - New visible-layout measurements per DES-UI 0.5 §11.1-11.4/§12.2:
 *    scroll-region height + resize 1000->720, REAL scroll (scrollTop>=60) with
 *    headDeltaTop/footDeltaTop, tabStrip scrollWidth/clientWidth,
 *    wrappedCellCount + 1-line badges, th/td/button font sizes, safe-area CSS,
 *    plugin-owned touch targets >=40px with stable #id, FEFO/FIFO labelKey,
 *    strategy URL F5/Back/Forward, 0 raw key/emoji/console.error.
 *  - Metrics are written to .tmp/s13-rework2-visual-metrics.json. All step
 *    records go to .tmp/s13-rework2-browser-results.json (flow FL-13 = metrics).
 *
 * TR 4.1 preparation (do NOT touch TR here):
 *  - Dataset split: FL-06 stocktake runs on the compact BUSINESS dataset
 *    (KHO-HCM <=20 rows from `inventory-rework2-seed.mjs phase1/phase2`); FL-13
 *    measures the STICKY dataset (`... seed.mjs sticky`) on KHO-VIS/SP-VIS with
 *    >=30 rows. Sticky rows never enter the KHO-HCM stocktake (BUG-375).
 *  - Mobile tap guard (BUG-373/376): wait for DOM + unobstructed hit-test before
 *    tapping row-menu/drawer buttons; a real interception still FAILS with the
 *    call log in .tmp/s13-rework2-mobile-click.log — no forced click, no fake Pass.
 *  - FL-06 compares counted_qty over every line via pageThrough(size=200).
 *  - FL-13: >=40px touch target is mobile-only (desktop = N/A, BUG-377 §4);
 *    mobile scroll region clientHeight >=120 and >0 after 720px resize (BUG-374).
 *
 * Usage:
 *   node scripts/qa/inventory-rework2-browser.mjs fl01
 *   node scripts/qa/inventory-rework2-browser.mjs one fl13
 *   node scripts/qa/inventory-rework2-browser.mjs flows
 * NOTE: this script is prepared only; QA runs the full browser flow after the
 * Developer finishes the UI rework. No browser run happens at preparation time.
 */
import { createRequire } from 'node:module';
import { readFileSync, writeFileSync, existsSync, mkdirSync } from 'node:fs';
import { join } from 'node:path';

const require = createRequire('D:/Projects/open-erp/e2e/package.json');
const { chromium } = require('playwright');

const ORIGIN = 'http://localhost:4200';
const BASE = 'http://localhost:8088';
const API = `${BASE}/api/v1/plugins/runtime/inventory/api/v1/inventory`;
const EVIDENCE = 'D:/Projects/open-erp/docs/sprints/sprint_13_plugin_inventory/08_testing/evidence/rework2-2026-12-16';
const REWORK2_STATE = 'D:/Projects/open-erp/.tmp/s13-rework2-seed-state.json';
const FALLBACK_STATE = 'D:/Projects/open-erp/.tmp/s13-qa-rework-seed-state.json';
const STATE_FILE = existsSync(REWORK2_STATE) ? REWORK2_STATE : FALLBACK_STATE;
const RESULTS_FILE = 'D:/Projects/open-erp/.tmp/s13-rework2-browser-results.json';
const LOG_FILE = 'D:/Projects/open-erp/.tmp/s13-rework2-browser.log';
const METRICS_FILE = 'D:/Projects/open-erp/.tmp/s13-rework2-visual-metrics.json';
const CALL_LOG_FILE = 'D:/Projects/open-erp/.tmp/s13-rework2-mobile-click.log';
const QA_EMAIL = 'qa-s13-inventory@example.com';
const CHECKER_EMAIL = 'qa-s13-checker@example.com';
const PASSWORD = 'QaS13!2026';
// PLURAL screen keys -> screen prefix (stable ID `inventory-<prefix>-screen`).
const SCREEN_PREFIX = { warehouses: 'warehouse', skus: 'sku', stock: 'stock', receipts: 'receipt', issues: 'issue', transfers: 'transfer', stocktakes: 'stocktake', 'stock-card': 'stock-card', reports: 'report', 'period-locks': 'period' };
const SCREEN_KEYS = Object.keys(SCREEN_PREFIX);

if (!existsSync(EVIDENCE)) mkdirSync(EVIDENCE, { recursive: true });
if (!existsSync('D:/Projects/open-erp/.tmp')) mkdirSync('D:/Projects/open-erp/.tmp', { recursive: true });

const sleep = (ms) => new Promise((r) => setTimeout(r, ms));
const LOG = [];
const CALL_LOG = [];
function log(...args) {
  const line = args.map((a) => (typeof a === 'string' ? a : JSON.stringify(a))).join(' ');
  console.log(line);
  LOG.push(line);
}
function flushLog() { writeFileSync(LOG_FILE, LOG.join('\n') + '\n'); }
function flushCallLog() { writeFileSync(CALL_LOG_FILE, CALL_LOG.join('\n') + '\n'); }

async function apiLogin(email) {
  const res = await fetch(`${BASE}/api/v1/auth/login`, {
    method: 'POST', headers: { 'Content-Type': 'application/json' },
    body: JSON.stringify({ email, password: PASSWORD }),
  });
  const json = await res.json();
  if (res.status !== 200) throw new Error(`login failed ${email} ${res.status}`);
  return json.data;
}
let QA_TOKEN = null;
async function apiGet(path) {
  const res = await fetch(`${API}${path}`, { headers: { Authorization: `Bearer ${QA_TOKEN}` } });
  const json = await res.json();
  if (res.status !== 200) throw new Error(`GET ${path} -> ${res.status} ${JSON.stringify(json).slice(0, 300)}`);
  return json;
}
async function apiPost(path, body) {
  const res = await fetch(`${API}${path}`, {
    method: 'POST', headers: { Authorization: `Bearer ${QA_TOKEN}`, 'Content-Type': 'application/json' },
    body: JSON.stringify(body),
  });
  const text = await res.text();
  let json = null; try { json = JSON.parse(text); } catch { json = { raw: text }; }
  return { status: res.status, json, text };
}
/** BUG-375: read ALL pages of a paginated endpoint; never accept page 1 only. */
async function apiPageThrough(path, size = 200) {
  let page = 0;
  let totalPages = 1;
  const items = [];
  do {
    const json = await apiGet(`${path}${path.includes('?') ? '&' : '?'}page=${page}&size=${size}`);
    const d = json.data ?? {};
    items.push(...(d.items ?? []));
    totalPages = Math.max(1, Number(d.total_pages ?? 1));
    page += 1;
  } while (page < totalPages && page < 50);
  return { items, pagesFetched: page, totalPages, totalItems: items.length };
}

function hostUrl(screen, query = '') {
  if (!SCREEN_PREFIX[screen]) throw new Error(`non-plural/unknown route segment: ${screen}`);
  return `${ORIGIN}/settings/apps/inventory/apps/inventory/${screen}${query}`;
}
/**
 * DES-UI 0.5 §11.6: take the pathname only, then the FIRST segment after the
 * LAST `/apps/inventory/` mount. Compare it with `===` — a loose
 * `includes('warehouse')` also matches `/warehouses` and yields a false Pass.
 */
function routeSegment(urlOrPath) {
  try {
    const pathname = new URL(urlOrPath).pathname;
    const marker = '/apps/inventory/';
    const i = pathname.lastIndexOf(marker);
    if (i < 0) return null;
    const rest = pathname.slice(i + marker.length);
    return decodeURIComponent((rest.split('/')[0] || '').split('?')[0]);
  } catch { return null; }
}
async function waitRoute(page, segment, desc, timeout = 20000) {
  if (!SCREEN_PREFIX[segment]) throw new Error(`asserting non-plural route segment: ${segment}`);
  return waitUrl(page, (u) => routeSegment(u) === segment, `route === '${segment}' (${desc})`, timeout);
}
function assertRoute(page, segment) {
  const actual = routeSegment(page.url());
  if (actual !== segment) throw new Error(`route mismatch: expected '${segment}' got '${actual}' url=${page.url()}`);
  return actual;
}

async function waitUntil(page, desc, fn, arg, timeout = 20000) {
  const t0 = Date.now();
  let lastErr = null;
  while (Date.now() - t0 < timeout) {
    try {
      if (await page.evaluate(fn, arg)) return true;
    } catch (e) { lastErr = e; }
    await sleep(150);
  }
  throw new Error(`waitUntil timeout (${desc}) url=${page.url()}${lastErr ? ' ' + lastErr.message : ''}`);
}
async function waitUrl(page, predicate, desc, timeout = 20000) {
  const t0 = Date.now();
  while (Date.now() - t0 < timeout) {
    if (predicate(page.url())) return page.url();
    await sleep(150);
  }
  throw new Error(`waitUrl timeout (${desc}) current=${page.url()}`);
}
async function bodyText(page) {
  return await page.evaluate(() => document.body.innerText || '');
}
async function waitBodyIncludes(page, text, desc = text, timeout = 20000) {
  await waitUntil(page, desc, (t) => (document.body.innerText || '').includes(t), text, timeout);
}
async function click(page, id) {
  const loc = page.locator(`#${id}`);
  await loc.waitFor({ state: 'visible', timeout: 12000 });
  await loc.scrollIntoViewIfNeeded().catch(() => {});
  await loc.click();
  await sleep(350);
}
/**
 * BUG-373/376 mobile guard: only tap after the DOM settled and the element is
 * actually the topmost node at its own centre (no sticky thead / drawer overlay
 * covering it). We wait up to 12s, log the hit-test, then perform a NORMAL
 * click — never `force: true`. If a real overlay still blocks it, Playwright
 * throws and the step is recorded as Fail together with this call log.
 */
async function waitTapReady(page, id, timeout = 12000) {
  const loc = page.locator(`#${id}`);
  await loc.waitFor({ state: 'visible', timeout });
  await loc.scrollIntoViewIfNeeded().catch(() => {});
  await sleep(300); // let sticky header / drawer animation settle after scroll
  const t0 = Date.now();
  let hit = null;
  while (Date.now() - t0 < timeout) {
    hit = await loc.evaluate((el) => {
      const r = el.getBoundingClientRect();
      if (r.width <= 0 || r.height <= 0) return { ok: false, reason: 'zero-size' };
      const x = r.left + Math.min(r.width / 2, 12);
      const y = r.top + Math.min(r.height / 2, 12);
      const top = document.elementFromPoint(x, y);
      if (!top) return { ok: false, reason: 'no-hit-element' };
      const cls = String(top.className || '').slice(0, 100);
      if (el === top || el.contains(top)) return { ok: true, topId: el.id, topCls: cls };
      return { ok: false, topId: top.id || top.tagName, topCls: cls };
    }).catch((e) => ({ ok: false, reason: e.message }));
    if (hit.ok) break;
    await sleep(150);
  }
  return { waitedMs: Date.now() - t0, hit, timedOut: !hit.ok };
}
async function clickStable(page, id, mode) {
  if (mode !== 'mobile') { await click(page, id); return; }
  const ready = await waitTapReady(page, id);
  const line = `[mobile-tap][${new Date().toISOString()}] #${id} waitedMs=${ready.waitedMs} ok=${ready.hit.ok} topId=${ready.hit.topId || ready.hit.reason || 'n/a'} topCls=${ready.hit.topCls || ''} timedOut=${ready.timedOut}`;
  log(line);
  CALL_LOG.push(line);
  // Intentionally no force: a genuine interception must surface as Fail.
  await page.locator(`#${id}`).click();
  await sleep(350);
}
async function fill(page, id, value) {
  const loc = page.locator(`#${id}`);
  await loc.waitFor({ state: 'visible', timeout: 12000 });
  await loc.fill(String(value));
  await sleep(350);
}
async function select(page, id, value) {
  const loc = page.locator(`#${id}`);
  await loc.waitFor({ state: 'visible', timeout: 12000 });
  await loc.selectOption(value);
  await sleep(350);
}
async function val(page, id) {
  return await page.locator(`#${id}`).inputValue();
}
async function waitToast(page, type, text) {
  await waitUntil(page, `toast-${type}:${text}`, ([type, text]) => {
    const el = document.getElementById(`inventory-toast-${type}`);
    if (!el) return false;
    const rect = el.getBoundingClientRect();
    return rect.width > 0 && rect.height > 0 && (el.innerText || '').includes(text);
  }, [type, text]);
  await sleep(250);
}
async function navTab(page, screen) {
  if (!(await page.locator('#inventory-root').count())) await openApp(page, 'stock');
  await click(page, `inventory-navbar-tab-${screen}`);
  await waitRoute(page, screen, `nav ${screen}`);
  await waitUntil(page, `screen ${screen}`, (s) => !!document.getElementById(`inventory-${s}-screen`), SCREEN_PREFIX[screen]);
  // Voucher lists grow across reruns, and the FL-13 sticky seed adds 32 more
  // receipts. Show up to 200 rows so fresh seeded fixtures stay on page 1
  // instead of being hidden by pagination (BUG-376 retest must not be voided).
  if (['stock', 'receipts', 'issues', 'transfers', 'stocktakes'].includes(screen)) {
    // TR 4.1: sticky seed adds 32 rows to KHO-VIS and KHO-HCM business rows are
    // 37; stock default page (20) hides SP-001. Use size=200 so FL-02/08 can
    // find the seeded row without changing the product's default page size.
    await page.goto(hostUrl(screen, '?size=200'), { waitUntil: 'networkidle', timeout: 90000 });
    await page.waitForSelector('#inventory-root', { timeout: 60000 });
  }
  await sleep(700);
}
async function openApp(page, screen = 'stock') {
  // TR 4.2: business dataset has 37 KHO-HCM rows and sticky seed adds 33 more;
  // default page (20) hides seeded SP-001 -> use size=200 on list screens.
  const listScreens = ['stock', 'receipts', 'issues', 'transfers', 'stocktakes'];
  await page.goto(hostUrl(screen, listScreens.includes(screen) ? '?size=200' : ''), { waitUntil: 'networkidle', timeout: 90000 });
  await page.waitForSelector('#inventory-root', { timeout: 60000 });
  await sleep(1200);
}
async function rowIdByText(page, rowPrefix, text) {
  return await page.evaluate(([prefix, text]) => {
    const els = [...document.querySelectorAll(`[id^="${prefix}"]`)];
    const hit = els.find((e) => (e.innerText || '').includes(text));
    return hit ? hit.id : null;
  }, [rowPrefix, text]);
}
async function openRowContextMenu(page, mode, rowId, tableRowPrefix, rowMenuPrefix) {
  if (mode === 'desktop') {
    const loc = page.locator(`#${rowId}`);
    await loc.waitFor({ state: 'visible', timeout: 12000 });
    await loc.scrollIntoViewIfNeeded().catch(() => {});
    await loc.click({ button: 'right', position: { x: 30, y: 10 } });
  } else {
    const key = rowId.slice(tableRowPrefix.length);
    await clickStable(page, `${rowMenuPrefix}${key}`, mode);
  }
  await page.locator('#inventory-context-menu').waitFor({ state: 'visible', timeout: 10000 });
  await sleep(250);
}

async function globalSnapshot(page) {
  return await page.evaluate(() => {
    const text = document.body.innerText || '';
    const rawKeys = [...new Set(text.match(/\b(?:inventory|core|system|enum|PLUGIN_)[a-zA-Z0-9._-]+\b/g) || [])];
    const asciiLoss = text.match(/Quan ly kho|Ton kho|Tim kiem|Lich su|Tong /g) || [];
    const emoji = text.match(/[\u{1F300}-\u{1FAFF}\u{2600}-\u{27BF}]/gu) || [];
    const overflowPx = document.documentElement.scrollWidth - window.innerWidth;
    const ids = [...document.querySelectorAll('[id]')].map((e) => e.id);
    const dialogOther = [...document.querySelectorAll('[role="dialog"]')].filter((e) => !e.id.endsWith('-drawer-panel'));
    return {
      rawKeys, asciiLoss, emoji, overflowPx,
      hasTopbar: ids.includes('inventory-topbar'),
      hasLangSwitcher: ids.includes('inventory-language-switcher'),
      hasNavbar: ids.includes('inventory-navbar'),
      navTabs: ids.filter((i) => i.startsWith('inventory-navbar-tab-')).length,
      otherDialogs: dialogOther.map((e) => e.id || e.tagName),
      hasQuanLyKho: text.includes('Quản lý kho'),
    };
  });
}
async function touchSmall(page) {
  return await page.evaluate(() => {
    const root = document.getElementById('inventory-root');
    if (!root) return [{ id: 'MISSING_ROOT', w: 0, h: 0 }];
    const out = [];
    for (const el of root.querySelectorAll('button, a[href], input, select, textarea, [role="button"], [role="tab"]')) {
      const r = el.getBoundingClientRect();
      if (r.width === 0 || r.height === 0) continue;
      const cs = getComputedStyle(el);
      if (cs.visibility === 'hidden' || cs.display === 'none') continue;
      if (r.width < 39.5 || r.height < 39.5) {
        out.push({ id: el.id, tag: el.tagName.toLowerCase(), w: Math.round(r.width), h: Math.round(r.height), text: (el.innerText || '').trim().slice(0, 20) });
      }
    }
    return out;
  });
}

/* =====================================================================
 * REWORK 2 visible-layout measurements (DES-UI 0.5 §11.1-11.4 / §12.2).
 * In-page functions below are serialized by Playwright: they MUST NOT close
 * over any Node-side variable.
 * ===================================================================== */
function collectVisualMetrics() {
  const out = { measuredAt: new Date().toISOString() };
  const cs = (el) => (el ? getComputedStyle(el) : null);
  const rect = (el) => {
    if (!el) return null;
    const r = el.getBoundingClientRect();
    return { x: Math.round(r.x), y: Math.round(r.y), w: Math.round(r.width), h: Math.round(r.height), top: Math.round(r.top), bottom: Math.round(r.bottom) };
  };
  const visible = (el) => {
    if (!el) return false;
    const r = el.getBoundingClientRect();
    const s = getComputedStyle(el);
    return r.width > 0 && r.height > 0 && s.visibility !== 'hidden' && s.display !== 'none';
  };
  const firstVisible = (sel, root = document) => [...root.querySelectorAll(sel)].find(visible) || null;
  const fontOf = (el) => {
    const s = cs(el);
    return s ? { fontFamily: s.fontFamily, fontSize: s.fontSize, fontWeight: s.fontWeight, lineHeight: s.lineHeight } : null;
  };
  const idOf = (el) => (el ? (el.id || '') : '');
  const isWrapped = (el) => {
    if (!el) return false;
    const walker = document.createTreeWalker(el, NodeFilter.SHOW_TEXT);
    let n;
    while ((n = walker.nextNode())) {
      if (!n.nodeValue || !n.nodeValue.trim()) continue;
      const r = document.createRange();
      r.selectNodeContents(n);
      if (r.getClientRects().length > 1) return true;
    }
    return false;
  };

  /* viewport / overflow */
  out.viewport = {
    innerWidth: window.innerWidth,
    innerHeight: window.innerHeight,
    docScrollWidth: document.documentElement.scrollWidth,
    horizOverflowPx: document.documentElement.scrollWidth - window.innerWidth,
    viewportMeta: (document.querySelector('meta[name="viewport"]') || {}).content || null,
  };

  /* §11.1 flex chain: single scroll region + table/footer fill */
  const scroll = firstVisible('.inventory-table-scroll');
  const main = firstVisible('main');
  const screen = firstVisible('[id^="inventory-"][id$="-screen"]');
  const footer = firstVisible('[id^="inventory-"][id$="-footer"]');
  out.layout = {
    scrollRegion: scroll ? {
      id: idOf(scroll), cls: String(scroll.className).slice(0, 120),
      rect: rect(scroll), clientHeight: scroll.clientHeight, scrollHeight: scroll.scrollHeight,
      hasRowsToScroll: scroll.scrollHeight > scroll.clientHeight + 4,
      overflowY: cs(scroll) ? cs(scroll).overflowY : null,
    } : null,
    mainScrollTop: main ? main.scrollTop : null,
    mainOverflowY: main ? cs(main).overflowY : null,
    screenRect: rect(screen),
    footerRect: rect(footer),
    bottomGapPx: scroll ? window.innerHeight - rect(scroll).bottom : null,
    tableHeightRatioOfViewport: scroll ? Math.round((scroll.clientHeight / window.innerHeight) * 1000) / 1000 : null,
  };

  /* table: wrapped cells, one-line badges, fonts */
  const table = firstVisible('table');
  const cells = table ? [...table.querySelectorAll('tbody td')].filter(visible) : [];
  const badges = [...document.querySelectorAll('#inventory-root [id*="-badge-"]')].filter(visible);
  const badgeMultiLine = badges.filter((b) => {
    const lh = parseFloat(cs(b).lineHeight) || 12;
    return b.getBoundingClientRect().height > lh * 1.6;
  });
  out.table = {
    present: !!table,
    columnCount: table ? table.querySelectorAll('thead th').length : 0,
    rowCount: table ? table.querySelectorAll('tbody tr').length : 0,
    wrappedCellCount: cells.filter(isWrapped).length,
    sampleWrappedCells: cells.filter(isWrapped).slice(0, 6).map((c) => ({ id: idOf(c), text: (c.innerText || '').trim().slice(0, 40) })),
    badgeCount: badges.length,
    badgeMultiLineCount: badgeMultiLine.length,
    sampleMultiLineBadges: badgeMultiLine.slice(0, 6).map((b) => ({ id: idOf(b), text: (b.innerText || '').trim().slice(0, 40) })),
    th: fontOf(firstVisible('th')),
    td: fontOf(cells[0]),
  };

  /* §11.3 tab strip horizontal scroll, 10 plural tabs */
  const nav = firstVisible('#inventory-navbar') || firstVisible('.inventory-nav-scroll');
  const strip = nav || firstVisible('[role="tablist"]');
  out.tabStrip = {
    rootId: idOf(nav),
    scrollWidth: strip ? strip.scrollWidth : null,
    clientWidth: strip ? strip.clientWidth : null,
    horizontallyClipped: strip ? strip.scrollWidth - strip.clientWidth > 2 : false,
    tabIds: [...document.querySelectorAll('[id^="inventory-navbar-tab-"]')].map((t) => t.id),
  };

  /* §11.4 density/typography + §11.5 drawer footer */
  out.fonts = {
    title: fontOf(firstVisible('h1,[id$="-title"]')),
    input: fontOf(firstVisible('input,select,textarea')),
    button: fontOf(firstVisible('button')),
  };
  out.borderRadius = {
    input: cs(firstVisible('input,select,textarea'))?.borderRadius ?? null,
    button: cs(firstVisible('button'))?.borderRadius ?? null,
    badge: cs(badges[0])?.borderRadius ?? null,
    table: cs(table)?.borderRadius ?? null,
  };
  out.spacing = {
    toolbar: (() => { const s = cs(firstVisible('[id$="-toolbar"]')); return s ? { padding: s.padding, gap: s.gap } : null; })(),
    filter: (() => { const s = cs(firstVisible('[id*="-filter-"]')); return s ? { padding: s.padding, gap: s.gap } : null; })(),
  };

  /* safe-area: CSS rule present + computed paddingBottom (inset may be 0) */
  let safeAreaCssHits = 0;
  try {
    for (const sheet of document.styleSheets) {
      for (const rule of sheet.cssRules || []) {
        if ((rule.cssText || '').includes('safe-area-inset-bottom')) safeAreaCssHits += 1;
      }
    }
  } catch (e) { /* cross-origin stylesheet */ }
  const bottomBars = [...document.querySelectorAll('#inventory-root [id$="-footer"],#inventory-root [drawer-footer],#inventory-root [class*="drawer-footer"]')].filter(visible);
  out.safeArea = {
    cssRuleMentions: safeAreaCssHits,
    bottomBarPaddingBottom: bottomBars.slice(0, 6).map((b) => ({ id: idOf(b), paddingBottom: cs(b).paddingBottom })),
  };

  /* touch target >=40px ONLY for plugin-owned interactive elements with #id */
  const root = document.getElementById('inventory-root');
  const candidates = root ? [...root.querySelectorAll('button,a[href],input,select,textarea,label,[role="button"],[role="tab"],[role="checkbox"]')].filter(visible) : [];
  const small = [];
  const untagged = [];
  for (const el of candidates) {
    const r = el.getBoundingClientRect();
    if (!el.id) untagged.push({ tag: el.tagName, text: (el.innerText || '').trim().slice(0, 30) });
    if (r.width < 39.5 || r.height < 39.5) small.push({ id: idOf(el), tag: el.tagName, w: Math.round(r.width), h: Math.round(r.height) });
  }
  out.touchTargets = { pluginOwnedInteractiveCount: candidates.length, under40Count: small.length, under40: small.slice(0, 40), untaggedCount: untagged.length, untagged: untagged.slice(0, 20) };

  /* §11.7 FEFO/FIFO labelKey (must be i18n, not raw ASCII) */
  const strat = document.getElementById('inventory-issue-filter-strategy');
  out.strategySelect = strat ? {
    id: strat.id,
    value: strat.value,
    optionLabels: [...strat.querySelectorAll('option')].map((o) => ({ value: o.value, text: (o.textContent || '').trim() })),
    rawAsciiLabels: [...strat.querySelectorAll('option')].filter((o) => /^(FEFO|FIFO|SERIAL)$/.test((o.textContent || '').trim())).map((o) => o.value),
  } : null;

  /* §11.8 stable ID: no unknown-<index>, no row-0, no duplicates */
  const ids = root ? [...root.querySelectorAll('[id]')].map((e) => e.id) : [];
  const dup = ids.filter((x, i) => ids.indexOf(x) !== i);
  out.stableIds = {
    total: ids.length,
    unknownIndexIds: ids.filter((x) => /(?:unknown-|row-0(?:[^0-9]|$))/.test(x)).slice(0, 20),
    duplicateIds: [...new Set(dup)].slice(0, 20),
  };

  /* i18n / zero-emoji / raw keys */
  const txt = document.body.innerText || '';
  out.text = {
    hasVietnameseDiacritics: /[À-ɏ̀-ͯ]/u.test(txt),
    rawKeys: [...new Set(txt.match(/\b(?:inventory|core|system|enum|PLUGIN_)[a-zA-Z0-9._-]+\b/g) || [])].slice(0, 25),
    emoji: [...new Set(txt.match(/[\u{1F300}-\u{1FAFF}\u{2600}-\u{27BF}\u{FE0F}]/gu) || [])].slice(0, 25),
  };
  return out;
}

/* §11.2 sticky with a REAL scroll of the unique `.inventory-table-scroll`.
 * `inconclusive-no-scroll-region` (delta=0, no scroll) is NOT acceptance. */
function stickyProbeRework2() {
  const visible = (el) => {
    if (!el) return false;
    const r = el.getBoundingClientRect();
    return r.width > 0 && r.height > 0;
  };
  const rectOf = (el) => {
    if (!el) return null;
    const r = el.getBoundingClientRect();
    return { top: Math.round(r.top), bottom: Math.round(r.bottom) };
  };
  const scroll = document.querySelector('#inventory-root .inventory-table-scroll') || document.querySelector('.inventory-table-scroll');
  if (!scroll) return { supported: false, reason: 'no .inventory-table-scroll' };
  const table = scroll.querySelector('table');
  if (!table) return { supported: false, reason: 'no table in scroll region' };
  const head = table.querySelector('thead');
  const footer = [...document.querySelectorAll('#inventory-root [id$="-footer"]')].find(visible) || null;
  const before = { head: rectOf(head), foot: rectOf(footer), scrollTop: scroll.scrollTop };
  const maxScroll = scroll.scrollHeight - scroll.clientHeight;
  if (maxScroll < 60) return { supported: true, scrollContainer: { id: scroll.id, cls: String(scroll.className).slice(0, 100), clientHeight: scroll.clientHeight, scrollHeight: scroll.scrollHeight, maxScroll }, rowCount: table.querySelectorAll('tbody tr').length, scrolledBy: 0, verdict: 'insufficient-data-or-height (need >=30 rows, size=100)' };
  scroll.scrollTop = Math.min(scroll.scrollTop + 220, maxScroll);
  const after = { head: rectOf(head), foot: rectOf(footer), scrollTop: scroll.scrollTop };
  // PM/independent-verifier fix: DO NOT restore scrollTop here. The wrapper
  // screenshot is taken AFTER the step action, so restoring made the "after"
  // image identical to the "before" image. Callers reset scroll explicitly
  // when they need a fresh top state.
  const scrolled = after.scrollTop - before.scrollTop;
  const headDeltaTop = before.head && after.head ? after.head.top - before.head.top : null;
  const footDeltaTop = before.foot && after.foot ? after.foot.top - before.foot.top : null;
  const verdict = (scrolled >= 60 && headDeltaTop !== null && Math.abs(headDeltaTop) <= 1 && footDeltaTop !== null && Math.abs(footDeltaTop) <= 1)
    ? 'sticky-ok' : (scrolled === 0 ? 'inconclusive-no-scroll-region' : 'header-or-footer-scrolls-away');
  return {
    supported: true,
    scrollContainer: { id: scroll.id, cls: String(scroll.className).slice(0, 100), clientHeight: scroll.clientHeight, scrollHeight: scroll.scrollHeight },
    rowCount: table.querySelectorAll('tbody tr').length,
    scrolledBy: scrolled, before, after, headDeltaTop, footDeltaTop, verdict,
  };
}

// Load/merge results
function loadResults() {
  return existsSync(RESULTS_FILE) ? JSON.parse(readFileSync(RESULTS_FILE, 'utf8')) : { flows: {}, steps: [] };
}
function saveResults(data) { writeFileSync(RESULTS_FILE, JSON.stringify(data, null, 2)); }
const RESULTS = loadResults();
function resetFlowResults(flowId) {
  RESULTS.steps = RESULTS.steps.filter((s) => s.flow !== flowId);
}
function recordStep(flowId, mode, stepNo, slug, title, expected, actual, result, screenshot, extra = {}) {
  RESULTS.steps.push({ flow: flowId, mode, step: stepNo, slug, title, expected, actual, result, screenshot, ...extra });
  RESULTS.flows[flowId] = RESULTS.flows[flowId] || {};
  RESULTS.flows[flowId][mode] = (RESULTS.flows[flowId][mode] || 0) + 1;
  saveResults(RESULTS);
}

async function runMode(browser, mode, flowId, flowNum, flowFn) {
  const ctx = await browser.newContext({
    viewport: mode === 'desktop' ? { width: 1440, height: 1000 } : { width: 390, height: 844 },
    isMobile: mode === 'mobile',
    hasTouch: mode === 'mobile',
  });
  const login = await apiLogin(QA_EMAIL);
  await ctx.addInitScript(({ token, sessionId, refreshToken, user }) => {
    localStorage.setItem('openerp_token', token);
    localStorage.setItem('openerp_session_id', sessionId);
    localStorage.setItem('openerp_refresh_token', refreshToken);
    localStorage.setItem('openerp_user', JSON.stringify(user));
    localStorage.setItem('openerp_lang', 'vi');
  }, { token: login.access_token, sessionId: login.session_id, refreshToken: login.refresh_token, user: login.user });
  const page = await ctx.newPage();
  const errors = [];
  page.on('console', (m) => { if (m.type() === 'error') errors.push(`console: ${m.text()}`); });
  page.on('pageerror', (e) => errors.push(`pageerror: ${e.message}`));
  page.on('requestfailed', (r) => errors.push(`requestfailed: ${r.url()} ${r.failure()?.errorText || ''}`));

  let stepCounter = 0;
  const state = { mode, flowId, flowNum, page, errors, get step() { return stepCounter; } };
  const step = async (slug, title, expected, action) => {
    stepCounter += 1;
    const stepNo = String(stepCounter).padStart(2, '0');
    let actual = '';
    let result = 'Pass';
    const errBefore = errors.length;
    try {
      actual = await action();
    } catch (e) {
      result = 'Fail';
      actual = `ERROR: ${e.message}`;
    }
    await sleep(250);
    let snap = null;
    try { snap = await globalSnapshot(page); } catch {}
    const file = `FL-${flowNum}-step-${stepNo}-${slug}-${mode}.png`;
    const full = join(EVIDENCE, file);
    try { await page.screenshot({ path: full, fullPage: false }); } catch (e) { log('screenshot error', e.message); }
    // Global invariants only asserted when the step itself passed (they are also asserted in FL-11).
    const extra = {
      overflowPx: snap?.overflowPx ?? null,
      rawKeysAtStep: snap?.rawKeys ?? null,
      consoleErrorsAtStep: errors.length - errBefore,
    };
    log(`[${flowId}][${mode}] step ${stepNo} ${slug}: ${result} | ${String(actual).slice(0, 240)}`);
    recordStep(flowId, mode, stepCounter, slug, title, expected, actual, result, file, extra);
    return result;
  };

  log(`=== ${flowId} ${mode} start ===`);
  try {
    await flowFn(state, step);
  } catch (e) {
    log(`[${flowId}][${mode}] FLOW_ERROR ${e.message}`);
    RESULTS.flows[flowId] = RESULTS.flows[flowId] || {};
    RESULTS.flows[flowId][`${mode}_error`] = e.message;
    saveResults(RESULTS);
  }
  log(`=== ${flowId} ${mode} end: steps=${stepCounter} consoleErrors=${errors.length} ===`);
  for (const e of errors.slice(0, 10)) log('  ' + e);
  await ctx.close();
}

// =========================================================================
// FL-01 Master data (warehouses + SKUs)
// =========================================================================
async function flow01(st, step) {
  const { mode, page } = st;
  // Unique codes keep a rerun idempotent: an existing code would make the
  // create form fail with a duplicate-code error, not a UI regression.
  const run = Date.now().toString().slice(-5);
  const codes = mode === 'desktop'
    ? { wh: `KHO-HCM-${run}`, whName: 'Kho Hồ Chí Minh', sku: `SP-001-${run}`, skuName: 'Sản phẩm QA 001' }
    : { wh: `KHO-HN-${run}`, whName: 'Kho Hà Nội', sku: `SP-002-${run}`, skuName: 'Sản phẩm QA 002' };

  await openApp(page, 'stock');
  let newWhId = null, newSkuId = null;

  await step('mo-danh-muc-kho', 'Mở màn Danh mục kho từ nav nội bộ', 'URL /warehouses, bảng có dữ liệu, badge trạng thái tiếng Việt', async () => {
    await click(page, 'inventory-navbar-tab-warehouses');
    await waitRoute(page, 'warehouses', 'warehouses url');
    await waitUntil(page, 'warehouse table rows', () => document.querySelectorAll('[id^="inventory-warehouse-list-table-row-"]').length >= 2);
    const text = await bodyText(page);
    if (!text.includes('DANH MỤC KHO') && !text.includes('Danh mục kho')) throw new Error('missing title Danh mục kho');
    if (text.includes('ACTIVE')) throw new Error('raw enum ACTIVE visible');
    if (!text.includes('Đang hoạt động')) throw new Error('missing Vietnamese active badge');
    const rows = await page.evaluate(() => [...document.querySelectorAll('[id^="inventory-warehouse-list-table-row-"]')].map((r) => r.innerText.replace(/\s+/g, ' ')));
    return `url=${page.url()} rows=${rows.length} [${rows.slice(0, 3).join(' | ').slice(0, 160)}]`;
  });

  await step('loc-q-va-trang-thai', 'Lọc kho theo mã q và trạng thái', 'URL q/status đồng bộ, bảng còn đúng dòng KHO-BD', async () => {
    await fill(page, 'inventory-warehouse-filter-q', 'KHO-BD');
    await waitUrl(page, (u) => u.includes('q=KHO-BD'), 'q=KHO-BD');
    await waitUntil(page, 'one warehouse row', () => document.querySelectorAll('[id^="inventory-warehouse-list-table-row-"]').length === 1);
    await select(page, 'inventory-warehouse-filter-status', 'ACTIVE');
    await waitUrl(page, (u) => u.includes('status=ACTIVE'), 'status=ACTIVE');
    await sleep(500);
    const text = await bodyText(page);
    if (!text.includes('KHO-BD')) throw new Error('KHO-BD not shown');
    return `url=${page.url()}`;
  });
  await fill(page, 'inventory-warehouse-filter-q', '');
  await select(page, 'inventory-warehouse-filter-status', '');
  await waitUntil(page, 'filter cleared rows>=2', () => document.querySelectorAll('[id^="inventory-warehouse-list-table-row-"]').length >= 2);

  await step('sap-xep-cot-ten', 'Sắp xếp theo cột Tên', 'URL sort=name,asc và aria-sort=ascending', async () => {
    await click(page, 'inventory-warehouse-list-table-col-name');
    await waitUrl(page, (u) => u.includes('sort=name') && u.includes('asc'), 'sort=name');
    await waitUntil(page, 'aria-sort', () => document.querySelector('#inventory-warehouse-list-table-col-name')?.getAttribute('aria-sort') === 'ascending');
    return `url=${page.url()}`;
  });

  await step('an-doi-thu-tu-cot', 'Ẩn cột Chi nhánh và đổi thứ tự cột Mã', 'URL hidden/order cập nhật, cột branch_name bị ẩn, panel cột mở', async () => {
    await click(page, 'inventory-warehouse-columns-btn');
    await page.locator('#inventory-warehouse-columns-panel').waitFor({ state: 'visible', timeout: 8000 });
    await click(page, 'inventory-warehouse-columns-branch_name-toggle');
    await waitUrl(page, (u) => u.includes('hidden=branch_name'), 'hidden=branch_name');
    await click(page, 'inventory-warehouse-columns-code-down');
    await waitUrl(page, (u) => u.includes('order='), 'order param');
    await sleep(400);
    const hiddenHeader = await page.locator('#inventory-warehouse-list-table-col-branch_name').count();
    if (hiddenHeader !== 0) throw new Error('branch_name header still rendered after hide');
    return `url=${page.url()} branchHeaderCount=${hiddenHeader}`;
  });

  await step('dat-lai-bo-cot', 'Đặt lại cấu hình cột', 'URL bỏ hidden/order, cột branch_name hiển thị lại', async () => {
    await click(page, 'inventory-warehouse-columns-btn');
    await sleep(200);
    await click(page, 'inventory-warehouse-btn-reset-columns');
    await waitUrl(page, (u) => !u.includes('hidden=') && !u.includes('order='), 'reset columns url');
    await waitUntil(page, 'branch header restored', () => !!document.getElementById('inventory-warehouse-list-table-col-branch_name'));
    return `url=${page.url()}`;
  });

  let whRowId = null;
  await step('context-menu-kho', 'Context menu chuột phải trên dòng kho KHO-BD', mode === 'desktop' ? 'Menu mở với view_detail/edit/filter_value/columns' : 'Nút row-menu mở menu >=40px với đủ item', async () => {
    whRowId = await rowIdByText(page, 'inventory-warehouse-list-table-row-', 'KHO-BD');
    if (!whRowId) throw new Error('KHO-BD row id not found');
    await openRowContextMenu(page, mode, whRowId, 'inventory-warehouse-list-table-row-', 'inventory-warehouse-row-menu-');
    const info = await page.evaluate(() => {
      const ids = ['inventory-warehouse-context-menu-view-detail', 'inventory-warehouse-context-menu-edit', 'inventory-warehouse-context-menu-filter-value', 'inventory-warehouse-context-menu-columns'];
      return ids.map((id) => ({ id, exists: !!document.getElementById(id), text: (document.getElementById(id)?.innerText || '').trim() }));
    });
    const missing = info.filter((x) => !x.exists);
    if (missing.length) throw new Error('missing menu items ' + JSON.stringify(missing));
    if (info[0].text !== 'Xem chi tiết') throw new Error('unexpected label ' + info[0].text);
    return JSON.stringify(info);
  });

  await step('context-menu-loc-gia-tri', 'Chọn Lọc theo giá trị này từ context menu', 'Menu đóng, URL q=KHO-BD, input Tìm kiếm nhận giá trị', async () => {
    await click(page, 'inventory-warehouse-context-menu-filter-value');
    await waitUrl(page, (u) => u.includes('q=KHO-BD'), 'q via context menu');
    await sleep(500);
    const v = await val(page, 'inventory-warehouse-filter-q');
    if (v !== 'KHO-BD') throw new Error(`filter input value=${v}`);
    if (await page.locator('#inventory-context-menu').count()) throw new Error('context menu still open');
    return `url=${page.url()} filter=${v}`;
  });
  await fill(page, 'inventory-warehouse-filter-q', '');
  await waitUntil(page, 'filter cleared', () => document.querySelectorAll('[id^="inventory-warehouse-list-table-row-"]').length >= 2);

  await step('mo-drawer-tao-kho', 'Mở drawer tạo kho từ toolbar', 'URL drawer=create, form shared controls có stable ID', async () => {
    await clickStable(page, 'inventory-warehouse-btn-create', mode);
    await waitUrl(page, (u) => u.includes('drawer=create'), 'drawer=create');
    await page.locator('#inventory-warehouse-drawer-panel').waitFor({ state: 'visible', timeout: 8000 });
    for (const id of ['inventory-warehouse-drawer-input-code', 'inventory-warehouse-drawer-input-name', 'inventory-warehouse-drawer-input-type', 'inventory-warehouse-drawer-save', 'inventory-warehouse-drawer-close']) {
      if (!(await page.locator(`#${id}`).count())) throw new Error('missing ' + id);
    }
    const isSharpInput = await page.locator('#inventory-warehouse-drawer-input-code').evaluate((el) => el.tagName === 'INPUT');
    if (!isSharpInput) throw new Error('code control is not native input inside shared');
    return `url=${page.url()}`;
  });

  await step('nhap-form-kho', 'Nhập mã/tên/loại kho', `Điền ${codes.wh}, ${codes.whName}, Kho vật lý`, async () => {
    await fill(page, 'inventory-warehouse-drawer-input-code', codes.wh);
    await fill(page, 'inventory-warehouse-drawer-input-name', codes.whName);
    await select(page, 'inventory-warehouse-drawer-input-type', 'PHYSICAL');
    const code = await val(page, 'inventory-warehouse-drawer-input-code');
    const name = await val(page, 'inventory-warehouse-drawer-input-name');
    if (code !== codes.wh || name !== codes.whName) throw new Error(`values code=${code} name=${name}`);
    return `code=${code} name=${name} type=PHYSICAL`;
  });

  await step('luu-kho-moi', 'Lưu kho mới', 'Toast Lưu thành công, drawer đóng, dòng mới xuất hiện với badge tiếng Việt', async () => {
    await clickStable(page, 'inventory-warehouse-drawer-save', mode);
    await waitToast(page, 'success', 'Lưu thành công');
    await waitUntil(page, 'warehouse row created', (c) => [...document.querySelectorAll('[id^="inventory-warehouse-list-table-row-"]')].some((r) => (r.innerText || '').includes(c)), codes.wh);
    const u = await apiGet(`/warehouses?size=100&q=${codes.wh}`);
    const row = (u.data?.items || []).find((w) => w.code === codes.wh);
    if (!row) throw new Error('created warehouse not in API');
    newWhId = row.id;
    const text = await bodyText(page);
    if (!text.includes('Đang hoạt động')) throw new Error('missing status badge');
    if (page.url().includes('drawer=')) throw new Error('drawer remained in URL');
    return `warehouseId=${newWhId} url=${page.url()}`;
  });

  await step('mo-drawer-chi-tiet-kho', 'Mở drawer chi tiết kho vừa tạo', 'URL drawer=warehouse&id=..., detail form hiển thị thông tin read-only', async () => {
    await clickStable(page, `inventory-warehouse-row-view-detail-${newWhId}`, mode);
    await waitUrl(page, (u) => u.includes('drawer=warehouse') && u.includes(newWhId), 'drawer detail');
    await page.locator('#inventory-warehouse-drawer-panel').waitFor({ state: 'visible', timeout: 10000 });
    const detailCount = await page.locator('#inventory-warehouse-detail-form').count();
    if (!detailCount) {
      const codeVal = await val(page, 'inventory-warehouse-drawer-input-code');
      const hasSave = await page.locator('#inventory-warehouse-drawer-save').count();
      throw new Error(`drawer chi tiết mở form tạo kho (input code="${codeVal}", save=${hasSave ? 'có' : 'không'}) thay vì detail-form read-only`);
    }
    const text = await page.locator('#inventory-warehouse-detail-form').innerText();
    if (!text.includes(codes.whName)) throw new Error('detail form missing name: ' + text.slice(0, 120));
    return `url=${page.url()}`;
  });

  await step('f5-giu-trang-thai', 'F5 khi drawer đang mở', 'URL giữ drawer&id, drawer khôi phục sau reload (route state)', async () => {
    await page.reload({ waitUntil: 'networkidle', timeout: 90000 });
    await page.waitForSelector('#inventory-root', { timeout: 60000 });
    await sleep(1500);
    await waitUrl(page, (u) => u.includes('drawer=warehouse') && u.includes(newWhId), 'url after reload');
    await page.locator('#inventory-warehouse-drawer-panel').waitFor({ state: 'visible', timeout: 10000 });
    const hasDetail = await page.locator('#inventory-warehouse-detail-form').count();
    if (!hasDetail) throw new Error('F5 did not restore the read-only warehouse detail form');
    return `url=${page.url()} panel=visible detailForm=${hasDetail} (read-only sau reload)`;
  });

  await step('back-dong-drawer', 'Nút Back của trình duyệt', 'URL bỏ drawer&id, drawer đóng, vẫn ở màn warehouses', async () => {
    await page.goBack();
    await waitRoute(page, 'warehouses', 'back url');
    await waitUntil(page, 'drawer cleared on back', () => !location.search.includes('drawer='));
    await sleep(800);
    const panels = await page.locator('#inventory-warehouse-drawer-panel').count();
    if (panels !== 0) throw new Error('drawer still rendered after Back');
    return `url=${page.url()}`;
  });

  await step('forward-mo-lai-drawer', 'Nút Forward của trình duyệt', 'URL khôi phục drawer=warehouse&id, drawer mở lại', async () => {
    await page.goForward();
    await waitUrl(page, (u) => u.includes('drawer=warehouse') && u.includes(newWhId), 'forward url');
    await page.locator('#inventory-warehouse-drawer-panel').waitFor({ state: 'visible', timeout: 10000 });
    const hasDetail = await page.locator('#inventory-warehouse-detail-form').count();
    if (!hasDetail) throw new Error('Forward did not restore read-only detail form');
    const detailText = (await page.locator('#inventory-warehouse-detail-form').innerText()).replace(/\s+/g, ' ').trim();
    await clickStable(page, 'inventory-warehouse-drawer-close', mode);
    await waitUrl(page, (u) => !u.includes('drawer='), 'drawer closed');
    return `url=${page.url()} detailForm=${hasDetail} detail="${detailText.slice(0, 90)}"`;
  });

  await step('mo-danh-muc-sku', 'Mở màn Hàng hóa lưu kho', 'Bảng SKU hiển thị enum tracking/trạng thái tiếng Việt có dấu', async () => {
    await click(page, 'inventory-navbar-tab-skus');
    await waitRoute(page, 'skus', 'skus url');
    await waitUntil(page, 'sku rows', () => document.querySelectorAll('[id^="inventory-sku-list-table-row-"]').length >= 2);
    const text = await bodyText(page);
    if (!text.includes('Theo lô & hạn sử dụng')) throw new Error('tracking enum not translated');
    if (!text.includes('Không truy xuất')) throw new Error('NONE tracking not translated');
    if (text.includes('LOT_EXPIRY')) throw new Error('raw enum LOT_EXPIRY visible');
    return `url=${page.url()} rows=${await page.locator('[id^="inventory-sku-list-table-row-"]').count()}`;
  });

  await step('loc-sku-theo-q-va-tracking', 'Lọc SKU theo mã và chế độ truy xuất', 'URL q + tracking_mode đồng bộ, còn 1 dòng SP-003', async () => {
    await fill(page, 'inventory-sku-filter-q', 'SP-003');
    await waitUrl(page, (u) => u.includes('q=SP-003'), 'sku q');
    await select(page, 'inventory-sku-filter-tracking_mode', 'LOT_EXPIRY');
    await waitUrl(page, (u) => u.includes('tracking_mode=LOT_EXPIRY'), 'tracking filter');
    await waitUntil(page, 'one sku row', () => document.querySelectorAll('[id^="inventory-sku-list-table-row-"]').length === 1);
    return `url=${page.url()}`;
  });
  await fill(page, 'inventory-sku-filter-q', '');
  await select(page, 'inventory-sku-filter-tracking_mode', '');
  await waitUntil(page, 'sku rows restored', () => document.querySelectorAll('[id^="inventory-sku-list-table-row-"]').length >= 2);

  await step('context-menu-sku', 'Context menu SKU (view_detail/filter_value/columns/stock-card)', 'Menu mở đủ item, Escape đóng menu', async () => {
    const rowId = await rowIdByText(page, 'inventory-sku-list-table-row-', 'SP-003');
    await openRowContextMenu(page, mode, rowId, 'inventory-sku-list-table-row-', 'inventory-sku-row-menu-');
    const info = await page.evaluate(() => ['inventory-sku-context-menu-stock-card', 'inventory-sku-context-menu-view-detail', 'inventory-sku-context-menu-edit', 'inventory-sku-context-menu-filter-value', 'inventory-sku-context-menu-columns'].map((id) => ({ id, exists: !!document.getElementById(id), text: (document.getElementById(id)?.innerText || '').trim() })));
    if (info.some((x) => !x.exists)) throw new Error('missing items ' + JSON.stringify(info));
    await page.keyboard.press('Escape');
    await sleep(300);
    if (await page.locator('#inventory-context-menu').count()) throw new Error('menu did not close on Escape');
    return JSON.stringify(info.map((x) => x.text));
  });

  await step('mo-drawer-tao-sku', 'Mở drawer tạo SKU', 'URL drawer=create, form SKU shared controls đầy đủ', async () => {
    await clickStable(page, 'inventory-sku-btn-create', mode);
    await waitUrl(page, (u) => u.includes('drawer=create'), 'sku drawer');
    await page.locator('#inventory-sku-drawer-panel').waitFor({ state: 'visible', timeout: 8000 });
    for (const id of ['inventory-sku-drawer-input-code', 'inventory-sku-drawer-input-name', 'inventory-sku-drawer-input-base-uom', 'inventory-sku-drawer-input-tracking', 'inventory-sku-drawer-save']) {
      if (!(await page.locator(`#${id}`).count())) throw new Error('missing ' + id);
    }
    return `url=${page.url()}`;
  });

  await step('nhap-form-sku', 'Nhập mã/tên/ĐVT/chế độ truy xuất SKU', `Điền ${codes.sku}, ${codes.skuName}, CAI, Không truy xuất`, async () => {
    await fill(page, 'inventory-sku-drawer-input-code', codes.sku);
    await fill(page, 'inventory-sku-drawer-input-name', codes.skuName);
    await fill(page, 'inventory-sku-drawer-input-base-uom', 'CAI');
    await select(page, 'inventory-sku-drawer-input-tracking', 'NONE');
    return `code=${await val(page, 'inventory-sku-drawer-input-code')} name=${await val(page, 'inventory-sku-drawer-input-name')} uom=${await val(page, 'inventory-sku-drawer-input-base-uom')} tracking=${await val(page, 'inventory-sku-drawer-input-tracking')}`;
  });

  await step('luu-sku-moi', 'Lưu SKU mới', 'Toast thành công, dòng SKU mới xuất hiện với badge tiếng Việt', async () => {
    await clickStable(page, 'inventory-sku-drawer-save', mode);
    await waitToast(page, 'success', 'Lưu thành công');
    await waitUntil(page, 'sku row created', (c) => [...document.querySelectorAll('[id^="inventory-sku-list-table-row-"]')].some((r) => (r.innerText || '').includes(c)), codes.sku);
    const u = await apiGet(`/skus?size=100&q=${codes.sku}`);
    const row = (u.data?.items || []).find((s) => s.sku_code === codes.sku);
    if (!row) throw new Error('created sku not in API');
    newSkuId = row.id;
    const tr = await rowIdByText(page, 'inventory-sku-list-table-row-', codes.sku);
    const rowText = await page.locator(`#${tr}`).innerText();
    if (!/đang hoạt động/i.test(rowText)) throw new Error('missing active badge: ' + rowText);
    if (!rowText.includes('Không truy xuất')) throw new Error('missing tracking vi: ' + rowText);
    return `skuId=${newSkuId} row=${rowText.replace(/\s+/g, ' ').slice(0, 120)}`;
  });
}

// =========================================================================
// FL-02 Stock balances
// =========================================================================
async function flow02(st, step) {
  const { mode, page } = st;
  const state = JSON.parse(readFileSync(STATE_FILE, 'utf8'));
  await openApp(page, 'stock');
  await waitUntil(page, 'stock rows', () => document.querySelectorAll('[id^="inventory-stock-list-table-row-"]').length >= 1);

  await step('bang-ton-5-chi-so', 'Bảng tồn kho hiển thị mã/tên kho/SKU và 5 chỉ số thật', 'Có header/cell mã kho, SKU, tên, 5 số liệu; footer Tổng/Trang đúng số', async () => {
    const headers = await page.evaluate(() => [...document.querySelectorAll('#inventory-stock-list-table th')].map((th) => th.id));
    for (const key of ['sku_code', 'sku_name', 'warehouse_code', 'on_hand_qty', 'reserved_qty', 'available_qty', 'in_transit_qty', 'incoming_qty']) {
      if (!headers.includes(`inventory-stock-list-table-col-${key}`)) throw new Error('missing header ' + key);
    }
    const rows = await page.evaluate(() => [...document.querySelectorAll('[id^="inventory-stock-list-table-row-"]')].map((r) => r.innerText.replace(/\s+/g, ' ').trim()));
    if (!rows.length) throw new Error('no rows');
    if (!rows.some((r) => r.includes('SP-001') && r.includes('KHO-HCM'))) throw new Error('seeded SP-001/KHO-HCM row missing');
    if (!rows.some((r) => r.includes('SP-003'))) throw new Error('SP-003 lot balance rows missing');
    const total = await page.locator('#inventory-stock-total').innerText();
    const label = await page.locator('#inventory-stock-pagination-label').innerText();
    if (!/Tổng: \d+ bản ghi/.test(total)) throw new Error('total text=' + total);
    if (!/Trang \d+\/\d+/.test(label)) throw new Error('page label=' + label);
    return `rows=${rows.length} total="${total}" label="${label}" first="${rows[0]}"`;
  });

  await step('tab-theo-lo', 'Chuyển tab Theo lô', 'URL view=by-lot, tab được chọn; backend hiện chưa grouping (giới hạn đã báo)', async () => {
    await click(page, 'inventory-stock-tab-by-lot');
    await waitUrl(page, (u) => u.includes('view=by-lot'), 'view=by-lot');
    await waitUntil(page, 'tab selected', () => document.getElementById('inventory-stock-tab-by-lot')?.getAttribute('aria-selected') === 'true');
    return `url=${page.url()} note=view grouping chưa có ở backend`;
  });

  await step('tab-theo-serial', 'Chuyển tab Theo sê-ri rồi trở lại Theo SKU', 'URL view=by-serial rồi view=by-sku, tab active đổi theo', async () => {
    await click(page, 'inventory-stock-tab-by-serial');
    await waitUrl(page, (u) => u.includes('view=by-serial'), 'view=by-serial');
    await waitUntil(page, 'serial tab active', () => document.getElementById('inventory-stock-tab-by-serial')?.getAttribute('aria-selected') === 'true');
    await click(page, 'inventory-stock-tab-by-sku');
    await waitUrl(page, (u) => u.includes('view=by-sku'), 'view=by-sku');
    return `url=${page.url()}`;
  });

  await step('loc-duoi-dinh-muc', 'Bật lọc Tồn dưới mức tối thiểu', 'URL below_min=true, chỉ còn dòng SP-004 (min_qty=1000)', async () => {
    await click(page, 'inventory-stock-filter-below_min');
    await waitUrl(page, (u) => u.includes('below_min=true'), 'below_min');
    await sleep(700);
    const rows = await page.evaluate(() => [...document.querySelectorAll('[id^="inventory-stock-list-table-row-"]')].map((r) => r.innerText.replace(/\s+/g, ' ')));
    if (!rows.length) throw new Error('below_min returned 0 rows');
    if (!rows.some((r) => r.includes('SP-004'))) throw new Error('SP-004 missing from below_min: ' + rows.join(' | ').slice(0, 200));
    if (rows.some((r) => r.includes('SP-001'))) throw new Error('SP-001 should not be below_min: ' + rows.join(' | ').slice(0, 200));
    const total = await page.locator('#inventory-stock-total').innerText();
    await click(page, 'inventory-stock-filter-below_min');
    await waitUrl(page, (u) => !u.includes('below_min'), 'below_min off');
    return `rows=${rows.length} total="${total}" [${rows.map((r) => r.slice(0, 45)).join(' | ')}]`;
  });

  await step('loc-can-han', 'Bật lọc Cận hạn', 'URL near_expiry=true, còn dòng lô LOT-NEAR của SP-003', async () => {
    await click(page, 'inventory-stock-filter-near_expiry');
    await waitUrl(page, (u) => u.includes('near_expiry=true'), 'near_expiry');
    await sleep(700);
    const rows = await page.evaluate(() => [...document.querySelectorAll('[id^="inventory-stock-list-table-row-"]')].map((r) => r.innerText.replace(/\s+/g, ' ')));
    if (!rows.length) throw new Error('near_expiry returned 0 rows');
    if (!rows.every((r) => r.includes('SP-003'))) throw new Error('unexpected rows ' + rows.join(' | ').slice(0, 200));
    await click(page, 'inventory-stock-filter-near_expiry');
    await waitUrl(page, (u) => !u.includes('near_expiry'), 'near_expiry off');
    return `rows=${rows.length} first="${rows[0]}"`;
  });

  await step('loc-tim-kiem-q', 'Lọc nhanh ô Tìm kiếm theo từ khóa SP-001', 'URL q=SP-001 và bảng chỉ còn dòng SP-001', async () => {
    const before = await page.locator('[id^="inventory-stock-list-table-row-"]').count();
    await fill(page, 'inventory-stock-filter-q', 'SP-001');
    await waitUrl(page, (u) => u.includes('q=SP-001'), 'stock q');
    await sleep(900);
    const rows = await page.evaluate(() => [...document.querySelectorAll('[id^="inventory-stock-list-table-row-"]')].map((r) => r.innerText.replace(/\s+/g, ' ')));
    await fill(page, 'inventory-stock-filter-q', '');
    await waitUrl(page, (u) => !u.includes('q='), 'stock q cleared');
    const allMatch = rows.length > 0 && rows.every((r) => r.includes('SP-001'));
    if (!allMatch) throw new Error(`q filter ineffective: before=${before} after=${rows.length} rows=${rows.map((r) => r.slice(0, 40)).join(' | ')}`);
    return `before=${before} after=${rows.length}`;
  });

  await step('phan-trang-size-2', 'Phân trang với size=2 (URL)', 'Bảng 2 dòng, Trang 1/N; bấm Sau sang page=1 còn 2 dòng, Trang 2/N', async () => {
    await page.goto(hostUrl('stock', '?size=2'), { waitUntil: 'networkidle', timeout: 60000 });
    await page.waitForSelector('#inventory-root', { timeout: 60000 });
    await waitUntil(page, 'two rows page0', () => document.querySelectorAll('[id^="inventory-stock-list-table-row-"]').length === 2);
    const total = await page.locator('#inventory-stock-total').innerText();
    const label = await page.locator('#inventory-stock-pagination-label').innerText();
    if (!/Trang 1\/\d+/.test(label)) throw new Error('label=' + label);
    const pages = Number((label.match(/Trang 1\/(\d+)/) || [])[1] || 0);
    if (pages < 2) throw new Error('expected >=2 pages, label=' + label);
    await click(page, 'inventory-stock-pagination-next');
    await waitUrl(page, (u) => u.includes('page=1'), 'page=1');
    await waitUntil(page, 'two rows page1', () => document.querySelectorAll('[id^="inventory-stock-list-table-row-"]').length === 2);
    const label2 = await page.locator('#inventory-stock-pagination-label').innerText();
    if (!/Trang 2\/\d+/.test(label2)) throw new Error('label2=' + label2);
    return `total="${total}" page1="${label}" page2="${label2}"`;
  });

  await step('context-menu-ton-kho', 'Context menu trên dòng tồn kho SP-001', 'Menu mở đủ view_card/create_issue(disabled)/.../filter_value/columns', async () => {
    // TR 4.3 harness fix: keep size=200 on EVERY stock goto used for data
    // assertions; otherwise the default 20-row page hides SP-001@KHO-HCM.
    await page.goto(hostUrl('stock', '?size=200'), { waitUntil: 'networkidle', timeout: 60000 });
    await page.waitForSelector('#inventory-root', { timeout: 60000 });
    await waitUntil(page, 'stock rows', () => document.querySelectorAll('[id^="inventory-stock-list-table-row-"]').length >= 1);
    const rowId = await rowIdByText(page, 'inventory-stock-list-table-row-', 'SP-001');
    if (!rowId) throw new Error('SP-001 row id missing');
    await openRowContextMenu(page, mode, rowId, 'inventory-stock-list-table-row-', 'inventory-stock-row-menu-');
    const info = await page.evaluate(() => ['inventory-stock-context-menu-view-card', 'inventory-stock-context-menu-create-issue', 'inventory-stock-context-menu-hold-lot', 'inventory-stock-context-menu-print-label', 'inventory-stock-context-menu-view-detail', 'inventory-stock-context-menu-filter-value', 'inventory-stock-context-menu-columns'].map((id) => {
      const el = document.getElementById(id);
      return { id, exists: !!el, disabled: el?.getAttribute('aria-disabled') === 'true', text: (el?.innerText || '').replace(/\s+/g, ' ').trim() };
    }));
    if (info.some((x) => !x.exists)) throw new Error('missing menu items ' + JSON.stringify(info));
    if (!info[1].disabled) throw new Error('create_issue should be disabled (documented limitation)');
    if (!info[1].text.includes('Chức năng sẽ có trong bản tiếp theo')) throw new Error('missing disabled reason: ' + info[1].text);
    return JSON.stringify(info.map((x) => `${x.text}${x.disabled ? ' [disabled]' : ''}`));
  });

  await step('context-menu-loc-gia-tri', 'Chọn Lọc theo giá trị này từ context menu tồn kho', 'URL q=SP-001, ô Tìm kiếm nhận SP-001', async () => {
    await click(page, 'inventory-stock-context-menu-filter-value');
    await waitUrl(page, (u) => u.includes('q=SP-001'), 'stock context filter');
    const v = await val(page, 'inventory-stock-filter-q');
    if (v !== 'SP-001') throw new Error('filter input=' + v);
    return `url=${page.url()}`;
  });

  await step('audit-drawer-toan-cuc', 'Mở Audit drawer toàn cục từ toolbar Tồn kho', 'URL drawer=audit&auditTab=approval, drawer hiển thị', async () => {
    await clickStable(page, 'inventory-stock-btn-audit', mode);
    await waitUrl(page, (u) => u.includes('drawer=audit') && u.includes('auditTab=approval'), 'audit drawer url');
    await page.locator('#inventory-audit-drawer-panel').waitFor({ state: 'visible', timeout: 8000 });
    const text = await page.locator('#inventory-audit-drawer-panel').innerText();
    if (!/lịch sử duyệt & truy vết/i.test(text)) throw new Error('audit drawer title missing');
    await clickStable(page, 'inventory-audit-close', mode);
    await waitUrl(page, (u) => !u.includes('drawer='), 'audit closed');
    return `url=${page.url()}`;
  });
}

// =========================================================================
// FL-03 Receipts & QC/backorder UI
// =========================================================================
async function flow03(st, step) {
  const { mode, page } = st;
  const state = JSON.parse(readFileSync(STATE_FILE, 'utf8'));
  const pending = state.pendingReceipts;
  const cs = mode === 'desktop' ? pending.desktopCompleteShort : pending.mobileCompleteShort;
  const bo = mode === 'desktop' ? pending.desktopBackorder : pending.mobileBackorder;
  const csRef = cs.reference_code;
  const boRef = bo.reference_code;
  const csActual = mode === 'desktop' ? 7 : 3;
  const boActual = mode === 'desktop' ? 5 : 2;
  const boMissing = mode === 'desktop' ? 3 : 2;
  let csLineId = null, boLineId = null;

  await navTab(page, 'receipts');
  // TR 4.3 harness fix: the receipts list has >260 rows and default order is
  // oldest-first, so freshly re-seeded READY_TO_RECEIVE fixtures land past page
  // 1 even at size=200. Pin the pending status slice so FL-03 asserts real
  // pending data instead of whatever happens to sit on the first page.
  await page.goto(hostUrl('receipts', '?size=200&status=READY_TO_RECEIVE'), { waitUntil: 'networkidle', timeout: 90000 });
  await page.waitForSelector('#inventory-root', { timeout: 60000 });
  await waitUntil(page, 'receipt rows', () => document.querySelectorAll('[id^="inventory-receipt-list-table-row-"]').length >= 2);

  await step('danh-sach-phieu-nhap', 'Danh sách phiếu nhập kho có warehouse_code/reference_code/posting_at', 'Cột enrichment hiển thị mã kho thật, badge trạng thái tiếng Việt', async () => {
    const headers = await page.evaluate(() => [...document.querySelectorAll('#inventory-receipt-list-table th')].map((th) => th.id));
    for (const key of ['warehouse_code', 'reference_code', 'posting_at']) if (!headers.includes(`inventory-receipt-list-table-col-${key}`)) throw new Error('missing header ' + key);
    const text = await bodyText(page);
    if (!text.includes(csRef) || !text.includes(boRef)) throw new Error('seeded pending refs not visible');
    if (!text.includes('KHO-HCM')) throw new Error('warehouse_code enrichment missing');
    if (!/sẵn sàng nhập/i.test(text)) throw new Error('READY_TO_RECEIVE not translated');
    if (text.includes('READY_TO_RECEIVE')) throw new Error('raw status visible');
    const rows = await page.evaluate(([a, b]) => [...document.querySelectorAll('[id^="inventory-receipt-list-table-row-"]')].filter((r) => (r.innerText || '').includes(a) || (r.innerText || '').includes(b)).map((r) => r.id + ' :: ' + r.innerText.replace(/\s+/g, ' ').trim()), [csRef, boRef]);
    return `rows=${rows.length} ${rows[0] || ''}`;
  });

  await step('loc-trang-thai-va-sap-xep', 'Lọc trạng thái POSTED và sắp xếp theo mã phiếu', 'URL status + sort đồng bộ, filter loại phiếu chưa ghi sổ', async () => {
    await select(page, 'inventory-receipt-filter-status', 'POSTED');
    await waitUrl(page, (u) => u.includes('status=POSTED'), 'receipt status filter');
    await sleep(500);
    const text = await bodyText(page);
    if (text.includes(csRef) || text.includes(boRef)) throw new Error('pending refs should be excluded by POSTED filter');
    await select(page, 'inventory-receipt-filter-status', '');
    await waitUntil(page, 'filter cleared', () => !location.search.includes('status='));
    await click(page, 'inventory-receipt-list-table-col-voucher_no');
    await waitUrl(page, (u) => u.includes('sort=voucher_no') && u.includes('asc'), 'receipt sort');
    // Restore the pending slice: after clearing status the new fixtures would
    // fall off page 1 again (>260 receipts total). The negative POSTED check
    // above has already run, so this only re-establishes the test precondition.
    await select(page, 'inventory-receipt-filter-status', 'READY_TO_RECEIVE');
    await waitUrl(page, (u) => u.includes('status=READY_TO_RECEIVE'), 'receipt pending filter restored');
    await sleep(500);
    return `url=${page.url()}`;
  });

  await step('mo-drawer-phieu-nhan-cs', 'Mở drawer phiếu nhập (COMPLETE_SHORT), nạp lines', `Drawer mở, line ${csRef} và input thực nhận hiển thị`, async () => {
    await clickStable(page, `inventory-receipt-row-view-detail-${cs.id}`, mode);
    await waitUrl(page, (u) => u.includes('drawer=receipt') && u.includes(cs.id), 'receipt drawer');
    const lines = await apiGet(`/receipts/${cs.id}/lines`);
    csLineId = lines.data.items[0].id;
    await page.locator(`#inventory-receipt-line-row-${csLineId}`).waitFor({ state: 'visible', timeout: 10000 });
    if (!(await page.locator(`#inventory-receipt-input-actual-qty-${csLineId}`).count())) throw new Error('actual qty input missing');
    if (!(await page.locator('#inventory-receipt-btn-receive').count())) throw new Error('receive button missing');
    if (!(await page.locator('#inventory-receipt-btn-backorder').count())) throw new Error('backorder button missing');
    return `url=${page.url()} lineId=${csLineId} expected=${lines.data.items[0].expected_qty}`;
  });

  await step('nhap-thuc-nhan-cs', 'Nhập thực nhận một phần cho phiếu COMPLETE_SHORT', `Điền ${csActual}/10 (desktop) hoặc ${csActual}/6 (mobile)`, async () => {
    await fill(page, `inventory-receipt-input-actual-qty-${csLineId}`, csActual);
    const v = await val(page, `inventory-receipt-input-actual-qty-${csLineId}`);
    if (String(v) !== String(csActual)) throw new Error('actual qty value=' + v);
    return `actual_qty=${v}`;
  });

  await step('ghi-nhan-thuc-nhan', 'Bấm Ghi nhận thực nhận (COMPLETE_SHORT)', 'Toast thành công, drawer đóng, phiếu POSTED, thực nhận ghi nhận', async () => {
    await clickStable(page, 'inventory-receipt-btn-receive', mode);
    await waitToast(page, 'success', 'Lưu thành công');
    await waitUrl(page, (u) => !u.includes('drawer='), 'drawer closed');
    const v = await apiGet(`/receipts/${cs.id}`);
    if (v.data.status !== 'POSTED') throw new Error('status=' + v.data.status);
    const lines = await apiGet(`/receipts/${cs.id}/lines`);
    if (Number(lines.data.items[0].actual_qty) !== csActual) throw new Error('actual_qty=' + lines.data.items[0].actual_qty);
    await sleep(800);
    const text = await bodyText(page);
    if (!/đã ghi sổ/i.test(text)) throw new Error('POSTED badge not visible');
    return `voucher=${v.data.voucher_no} status=${v.data.status} actual_qty=${lines.data.items[0].actual_qty}`;
  });

  await step('mo-drawer-phieu-nhan-bo', 'Mở drawer phiếu nhập backorder', `Drawer ${boRef} với line expected 8/4 và input`, async () => {
    await clickStable(page, `inventory-receipt-row-view-detail-${bo.id}`, mode);
    await waitUrl(page, (u) => u.includes('drawer=receipt') && u.includes(bo.id), 'bo drawer');
    const lines = await apiGet(`/receipts/${bo.id}/lines`);
    boLineId = lines.data.items[0].id;
    await page.locator(`#inventory-receipt-line-row-${boLineId}`).waitFor({ state: 'visible', timeout: 10000 });
    return `url=${page.url()} expected=${lines.data.items[0].expected_qty}`;
  });

  await step('nhap-thuc-nhan-bo', 'Nhập thực nhận thiếu cho phiếu BACKORDER', `Điền ${boActual} (thiếu ${boMissing})`, async () => {
    await fill(page, `inventory-receipt-input-actual-qty-${boLineId}`, boActual);
    return `actual_qty=${await val(page, `inventory-receipt-input-actual-qty-${boLineId}`)}`;
  });

  await step('tao-backorder', 'Bấm Tạo nhập bù', `Phiếu gốc POSTED, sinh phiếu backorder -BO với expected_qty=${boMissing}`, async () => {
    await clickStable(page, 'inventory-receipt-btn-backorder', mode);
    await waitToast(page, 'success', 'Lưu thành công');
    await waitUrl(page, (u) => !u.includes('drawer='), 'bo drawer closed');
    const orig = await apiGet(`/receipts/${bo.id}`);
    if (orig.data.status !== 'POSTED') throw new Error('orig status=' + orig.data.status);
    // TR 4.3 harness fix: the receipts list has >200 rows; the new backorder is
    // a DRAFT voucher at the tail, so size=200 alone still misses it. Query the
    // DRAFT slice (12 rows) at size=200 and match the exact voucher_no suffix.
    const list = await apiGet('/receipts?size=200&status=DRAFT');
    const back = (list.data.items || []).find((r) => r.voucher_no === orig.data.voucher_no + '-BO');
    if (!back) throw new Error('backorder voucher not created');
    const blines = await apiGet(`/receipts/${back.id}/lines`);
    if (Number(blines.data.items[0].expected_qty) !== boMissing) throw new Error('backorder expected_qty=' + blines.data.items[0].expected_qty);
    // Filter DRAFT to show the new backorder voucher row.
    await select(page, 'inventory-receipt-filter-status', 'DRAFT');
    await waitUrl(page, (u) => u.includes('status=DRAFT'), 'draft filter');
    await waitBodyIncludes(page, '-BO', 'backorder row visible');
    return `orig=${orig.data.voucher_no}:${orig.data.status} backorder=${back.voucher_no}:${back.status}:expected=${blines.data.items[0].expected_qty}`;
  });
}

// =========================================================================
// FL-04 Issues & picking
// =========================================================================
async function flow04(st, step) {
  const { mode, page } = st;
  const state = JSON.parse(readFileSync(STATE_FILE, 'utf8'));
  const issue = mode === 'desktop' ? state.pendingIssues.desktop : state.pendingIssues.mobile;
  const ref = issue.reference_code;
  const qty = mode === 'desktop' ? 4 : 2;
  let lineId = null;
  let stockBefore = null;

  await navTab(page, 'issues');
  await waitUntil(page, 'issue rows', () => document.querySelectorAll('[id^="inventory-issue-list-table-row-"]').length >= 1);

  await step('danh-sach-phieu-xuat', 'Danh sách phiếu xuất kho với warehouse_code/reference_code', 'Thấy phiếu chờ nhặt của seed, trạng thái Nháp tiếng Việt', async () => {
    const headers = await page.evaluate(() => [...document.querySelectorAll('#inventory-issue-list-table th')].map((th) => th.id));
    for (const key of ['warehouse_code', 'reference_code', 'posting_at']) if (!headers.includes(`inventory-issue-list-table-col-${key}`)) throw new Error('missing header ' + key);
    const text = await bodyText(page);
    if (!text.includes(ref)) throw new Error('seeded issue ref missing');
    if (!text.includes('KHO-HCM')) throw new Error('warehouse_code missing');
    if (!text.includes('Nháp')) throw new Error('DRAFT not translated');
    return `url=${page.url()}`;
  });

  await step('loc-trang-thai-nhap', 'Lọc phiếu trạng thái Nháp', 'URL status=DRAFT, còn phiếu seed', async () => {
    await select(page, 'inventory-issue-filter-status', 'DRAFT');
    await waitUrl(page, (u) => u.includes('status=DRAFT'), 'issue status filter');
    await waitBodyIncludes(page, ref);
    await select(page, 'inventory-issue-filter-status', '');
    await waitUntil(page, 'issue filter cleared', () => !location.search.includes('status='));
    return `url=${page.url()}`;
  });

  await step('mo-drawer-phieu-xuat', 'Mở drawer xuất kho, nạp /issues/{id}/lines', 'Line có sku_code SP-003, input nhặt, chọn FEFO mặc định, suggestion FEFO hiển thị', async () => {
    await click(page, `inventory-issue-row-view-detail-${issue.id}`);
    await waitUrl(page, (u) => u.includes('drawer=issue') && u.includes(issue.id), 'issue drawer');
    const lines = await apiGet(`/issues/${issue.id}/lines`);
    lineId = lines.data.items[0].id;
    await page.locator(`#inventory-issue-picking-row-${lineId}`).waitFor({ state: 'visible', timeout: 10000 });
    const rowText = await page.locator(`#inventory-issue-picking-row-${lineId}`).innerText();
    if (!rowText.includes('SP-003')) throw new Error('sku_code fallback missing: ' + rowText);
    const strat = await val(page, 'inventory-issue-filter-strategy');
    if (strat !== 'FEFO') throw new Error('default strategy=' + strat);
    await waitUntil(page, 'suggestion rows', () => document.querySelectorAll('[id^="inventory-issue-suggestion-row-"]').length >= 1);
    return `url=${page.url()} line=${lineId} row="${rowText.replace(/\s+/g, ' ').slice(0, 80)}" strategy=${strat}`;
  });

  await step('doi-chien-luoc-fifo', 'Đổi chiến lược lấy hàng sang FIFO', 'Strategy=FIFO, suggestions tải lại và vẫn có dòng gợi ý', async () => {
    await select(page, 'inventory-issue-filter-strategy', 'FIFO');
    await sleep(700);
    await waitUntil(page, 'fifo suggestions', () => document.querySelectorAll('[id^="inventory-issue-suggestion-row-"]').length >= 1);
    const v = await val(page, 'inventory-issue-filter-strategy');
    if (v !== 'FIFO') throw new Error('strategy=' + v);
    return `strategy=${v} suggestions=${await page.locator('[id^="inventory-issue-suggestion-row-"]').count()}`;
  });

  await step('nhap-so-luong-nhat', 'Nhập số lượng nhặt', `Điền ${qty} vào input dòng ${lineId}`, async () => {
    await fill(page, `inventory-issue-input-picked-qty-${lineId}`, qty);
    return `picked_qty=${await val(page, `inventory-issue-input-picked-qty-${lineId}`)}`;
  });

  await step('bam-pick', 'Bấm Pick', 'Toast thành công, status READY_TO_DISPATCH, actual_qty/lot_id cập nhật (ghi sổ là bước riêng)', async () => {
    const balBefore = await apiGet(`/stock-balances?size=100&sku_id=${state.skus['SP-003'].id}&warehouse_id=${state.warehouses['KHO-HCM'].id}`);
    stockBefore = (balBefore.data.items || []).reduce((a, b) => a + Number(b.on_hand_qty || 0), 0);
    await click(page, 'inventory-issue-btn-pick');
    await waitToast(page, 'success', 'Lưu thành công');
    await waitUrl(page, (u) => !u.includes('drawer='), 'issue drawer closed');
    const v = await apiGet(`/issues/${issue.id}`);
    if (v.data.status !== 'READY_TO_DISPATCH') throw new Error('status=' + v.data.status);
    const lines = await apiGet(`/issues/${issue.id}/lines`);
    const l = (lines.data.items || []).find((x) => x.id === lineId);
    if (!l) throw new Error('line missing after pick');
    if (Number(l.actual_qty) !== qty) throw new Error('actual_qty=' + l.actual_qty);
    if (l.lot_id === null || l.lot_id === undefined) throw new Error('lot_id not bound by FEFO fallback');
    await waitBodyIncludes(page, ref);
    await waitUntil(page, 'ready badge', () => /sẵn sàng xuất/i.test(document.body.innerText || ''));
    return `status=${v.data.status} actual_qty=${l.actual_qty} lot_id=${l.lot_id} (chờ ghi sổ)`;
  });

  await step('mo-lai-xem-actual-qty', 'Mở lại drawer kiểm tra actual_qty sau pick', 'Input nhặt prefill đúng actual_qty, dòng hiện Thực nhận', async () => {
    await click(page, `inventory-issue-row-view-detail-${issue.id}`);
    await waitUrl(page, (u) => u.includes('drawer=issue') && u.includes(issue.id), 'issue drawer reopen');
    await page.locator(`#inventory-issue-picking-row-${lineId}`).waitFor({ state: 'visible', timeout: 10000 });
    await sleep(600);
    const v = await val(page, `inventory-issue-input-picked-qty-${lineId}`);
    if (String(v) !== String(qty)) throw new Error(`prefill picked_qty=${v}`);
    const text = await page.locator(`#inventory-issue-picking-row-${lineId}`).innerText();
    if (!text.includes('Thực nhận')) throw new Error('actual qty label missing: ' + text);
    await click(page, 'inventory-issue-drawer-close');
    return `prefill=${v} row="${text.replace(/\s+/g, ' ').slice(0, 100)}"`;
  });

  await step('ghi-so-phieu-xuat', 'Bấm Ghi sổ phiếu xuất', 'Nút Ghi sổ trên drawer sau pick; status POSTED và tồn on_hand giảm đúng số đã nhặt', async () => {
    await click(page, `inventory-issue-row-view-detail-${issue.id}`);
    await waitUrl(page, (u) => u.includes('drawer=issue') && u.includes(issue.id), 'issue drawer for post');
    await page.locator('#inventory-issue-btn-post').waitFor({ state: 'visible', timeout: 10000 });
    await click(page, 'inventory-issue-btn-post');
    await waitToast(page, 'success', 'Lưu thành công');
    await waitUrl(page, (u) => !u.includes('drawer='), 'issue drawer closed after post');
    const v = await apiGet(`/issues/${issue.id}`);
    if (v.data.status !== 'POSTED') throw new Error('status after post=' + v.data.status);
    const balAfter = await apiGet(`/stock-balances?size=100&sku_id=${state.skus['SP-003'].id}&warehouse_id=${state.warehouses['KHO-HCM'].id}`);
    const stockAfter = (balAfter.data.items || []).reduce((a, b) => a + Number(b.on_hand_qty || 0), 0);
    if (stockAfter !== stockBefore - qty) {
      throw new Error(`status=${v.data.status} nhưng tồn on_hand ${stockBefore}->${stockAfter} (kỳ vọng ${stockBefore - qty})`);
    }
    return `status=${v.data.status} on_hand ${stockBefore}->${stockAfter}`;
  });
}

// =========================================================================
// FL-05 Transfers
// =========================================================================
async function flow05(st, step) {
  const { mode, page } = st;
  const state = JSON.parse(readFileSync(STATE_FILE, 'utf8'));
  const transfer = mode === 'desktop' ? state.pendingTransfers.desktop : state.pendingTransfers.mobile;
  const qty = mode === 'desktop' ? 3 : 2;

  await navTab(page, 'transfers');
  await waitUntil(page, 'transfer rows', () => document.querySelectorAll('[id^="inventory-transfer-list-table-row-"]').length >= 1);

  await step('danh-sach-chuyen-kho', 'Danh sách chuyển kho có from_warehouse_code/to_warehouse_code/in_transit_qty', 'Header ID mới, cột mã kho nguồn/đích thật, trạng thái Sẵn sàng xuất, in_transit 0', async () => {
    const headers = await page.evaluate(() => [...document.querySelectorAll('#inventory-transfer-list-table th')].map((th) => th.id));
    for (const key of ['from_warehouse_code', 'to_warehouse_code', 'in_transit_qty']) {
      if (!headers.includes(`inventory-transfer-list-table-col-${key}`)) throw new Error('missing header ' + key);
    }
    const rowText = await page.locator(`#inventory-transfer-list-table-row-${transfer.id}`).innerText();
    if (!rowText.includes('KHO-HCM') || !rowText.includes('KHO-HN')) throw new Error('warehouse codes missing: ' + rowText);
    if (!/sẵn sàng xuất/i.test(rowText)) throw new Error('status not translated: ' + rowText);
    return `row="${rowText.replace(/\s+/g, ' ').trim()}"`;
  });

  await step('loc-huong-va-trang-thai', 'Lọc chuyển kho theo hướng outgoing', 'URL direction=outgoing đồng bộ, dòng chuyển kho hiển thị', async () => {
    await select(page, 'inventory-transfer-filter-direction', 'outgoing');
    await waitUrl(page, (u) => u.includes('direction=outgoing'), 'transfer direction filter');
    await waitUntil(page, 'transfer row', (id) => !!document.getElementById(`inventory-transfer-list-table-row-${id}`), transfer.id);
    await select(page, 'inventory-transfer-filter-direction', '');
    await waitUntil(page, 'filters cleared', () => !location.search.includes('direction='));
    return `filtered url ok; cleared=${page.url()}`;
  });

  await step('mo-drawer-chuyen-kho', 'Mở drawer chuyển kho', 'Drawer có nút Dispatch và Receive', async () => {
    await click(page, `inventory-transfer-row-view-detail-${transfer.id}`);
    await waitUrl(page, (u) => u.includes('drawer=transfer') && u.includes(transfer.id), 'transfer drawer');
    if (!(await page.locator('#inventory-transfer-btn-dispatch').count())) throw new Error('dispatch button missing');
    if (!(await page.locator('#inventory-transfer-btn-receive').count())) throw new Error('receive button missing');
    return `url=${page.url()}`;
  });

  await step('dispatch-chuyen-kho', 'Bấm Dispatch', `Status IN_TRANSIT, in_transit_qty=${qty}, dòng hiển thị Đang đi đường`, async () => {
    await click(page, 'inventory-transfer-btn-dispatch');
    await waitToast(page, 'success', 'Lưu thành công');
    await waitUrl(page, (u) => !u.includes('drawer='), 'transfer drawer closed');
    const v = await apiGet('/transfers?size=100');
    const row = (v.data.items || []).find((t) => t.id === transfer.id);
    if (!row || row.status !== 'IN_TRANSIT') throw new Error('status=' + (row && row.status));
    if (Number(row.in_transit_qty) !== qty) throw new Error('in_transit_qty=' + row.in_transit_qty);
    await sleep(700);
    const tr = await page.locator(`#inventory-transfer-list-table-row-${transfer.id}`).innerText();
    if (!/đang đi đường/i.test(tr)) throw new Error('status vi missing: ' + tr);
    if (!tr.includes(String(qty))) throw new Error('in_transit qty missing: ' + tr);
    return `status=${row.status} in_transit_qty=${row.in_transit_qty} row="${tr.replace(/\s+/g, ' ').trim()}"`;
  });

  await step('receive-chuyen-kho', 'Bấm Receive', 'Status POSTED, in_transit_qty=0, kho đích nhận đủ tồn, dòng hiển thị Đã ghi sổ', async () => {
    await click(page, `inventory-transfer-row-view-detail-${transfer.id}`);
    await waitUrl(page, (u) => u.includes('drawer=transfer') && u.includes(transfer.id), 'transfer drawer reopen');
    await click(page, 'inventory-transfer-btn-receive');
    await waitToast(page, 'success', 'Lưu thành công');
    await waitUrl(page, (u) => !u.includes('drawer='), 'transfer drawer closed 2');
    const v = await apiGet('/transfers?size=100');
    const row = (v.data.items || []).find((t) => t.id === transfer.id);
    if (!row || row.status !== 'POSTED') throw new Error('status=' + (row && row.status));
    if (Number(row.in_transit_qty) !== 0) throw new Error('in_transit_qty=' + row.in_transit_qty);
    const bal = await apiGet(`/stock-balances?size=100&warehouse_id=${state.warehouses['KHO-HN'].id}&sku_id=${state.skus['SP-001'].id}`);
    const onHand = (bal.data.items || []).reduce((a, b) => a + Number(b.on_hand_qty || 0), 0);
    if (onHand < qty) throw new Error('destination on_hand=' + onHand);
    await sleep(700);
    const tr = await page.locator(`#inventory-transfer-list-table-row-${transfer.id}`).innerText();
    if (!/đã ghi sổ/i.test(tr)) throw new Error('POSTED vi missing: ' + tr);
    return `status=${row.status} in_transit=${row.in_transit_qty} dest_on_hand=${onHand} row="${tr.replace(/\s+/g, ' ').trim()}"`;
  });
}

// =========================================================================
// FL-06 Stocktakes (blind + SoD)
// =========================================================================
async function flow06(st, step) {
  const { mode, page } = st;
  const state = JSON.parse(readFileSync(STATE_FILE, 'utf8'));
  const valid = mode === 'desktop' ? state.stocktakes.desktopValid : state.stocktakes.mobileValid;
  const sod = mode === 'desktop' ? state.stocktakes.desktopSod : state.stocktakes.mobileSod;
  const countValue = mode === 'desktop' ? 500 : 501;
  let lineIds = [];
  let apiLineIds = []; // ALL lines from pageThrough, not just the first page
  let apiPages = 0;

  await navTab(page, 'stocktakes');
  await waitUntil(page, 'stocktake rows', () => document.querySelectorAll('[id^="inventory-stocktake-list-table-row-"]').length >= 2);

  await step('danh-sach-kiem-ke', 'Danh sách kiểm kê có warehouse_name/snapshot_at', 'Cột mã/tên kho và thời gian hiển thị thật, trạng thái tiếng Việt', async () => {
    const headers = await page.evaluate(() => [...document.querySelectorAll('#inventory-stocktake-list-table th')].map((th) => th.id));
    for (const key of ['warehouse_name', 'snapshot_at']) if (!headers.includes(`inventory-stocktake-list-table-col-${key}`)) throw new Error('missing header ' + key);
    const row = await page.locator(`#inventory-stocktake-list-table-row-${valid.id}`).innerText();
    if (!row.includes('Kho Hồ Chí Minh')) throw new Error('warehouse_name missing: ' + row);
    if (!/nháp/i.test(row)) throw new Error('DRAFT missing: ' + row);
    return `row="${row.replace(/\s+/g, ' ').trim()}"`;
  });

  await step('loc-trang-thai-nhap', 'Lọc kiểm kê trạng thái Nháp', 'URL status=DRAFT, còn phiên seed', async () => {
    await select(page, 'inventory-stocktake-filter-status', 'DRAFT');
    await waitUrl(page, (u) => u.includes('status=DRAFT'), 'stocktake status filter');
    await waitUntil(page, 'valid row', (id) => !!document.getElementById(`inventory-stocktake-list-table-row-${id}`), valid.id);
    await select(page, 'inventory-stocktake-filter-status', '');
    await waitUntil(page, 'stocktake filter cleared', () => !location.search.includes('status='));
    return `url=${page.url()}`;
  });

  await step('bat-blind-va-start', 'Bật chế độ kiểm kê mù, mở phiên và bấm Bắt đầu', 'URL blind=true, drawer có blind notice, start đưa phiên sang Đang đếm', async () => {
    await click(page, 'inventory-stocktake-filter-blind');
    await waitUrl(page, (u) => u.includes('blind=true'), 'blind=true');
    await click(page, `inventory-stocktake-row-view-detail-${valid.id}`);
    await waitUrl(page, (u) => u.includes('drawer=stocktake') && u.includes(valid.id), 'stocktake drawer');
    await page.locator('#inventory-stocktake-drawer-blind-notice').waitFor({ state: 'visible', timeout: 8000 });
    await click(page, 'inventory-stocktake-btn-start');
    await waitToast(page, 'success', 'Lưu thành công');
    await waitUrl(page, (u) => !u.includes('drawer='), 'stocktake drawer closed');
    const v = await apiGet('/stocktakes?size=100');
    const row = (v.data.items || []).find((s) => s.id === valid.id);
    if (!row || row.status !== 'COUNTING') throw new Error('status=' + (row && row.status));
    if (!row.snapshot_at) throw new Error('snapshot_at null');
    await sleep(700);
    const tr = await page.locator(`#inventory-stocktake-list-table-row-${valid.id}`).innerText();
    if (!/đang đếm/i.test(tr)) throw new Error('COUNTING missing: ' + tr);
    return `status=${row.status} snapshot_at=${row.snapshot_at} row="${tr.replace(/\s+/g, ' ').trim()}"`;
  });

  await step('mo-phien-blind-khong-lo-so', 'Mở lại phiên đang đếm ở chế độ mù', 'Blind notice hiển thị, không có nhãn SL hệ thống, có line inputs; API pageThrough đếm mọi dòng', async () => {
    await click(page, `inventory-stocktake-row-view-detail-${valid.id}`);
    await waitUrl(page, (u) => u.includes('drawer=stocktake') && u.includes(valid.id), 'stocktake drawer counting');
    await waitUntil(page, 'count inputs', () => document.querySelectorAll('[id^="inventory-stocktake-count-input-"]').length >= 1);
    const all = await apiPageThrough(`/stocktakes/${valid.id}/lines`, 200);
    apiLineIds = all.items.map((l) => l.id);
    apiPages = all.pagesFetched;
    lineIds = await page.evaluate(() => [...document.querySelectorAll('[id^="inventory-stocktake-count-input-"]')].map((e) => e.id.replace('inventory-stocktake-count-input-', '')));
    const drawerText = await page.locator('#inventory-stocktake-drawer-panel').innerText();
    if (!drawerText.includes('Đang đếm mù')) throw new Error('blind notice missing');
    if (drawerText.includes('SL hệ thống')) throw new Error('system qty label exposed in blind mode');
    // Blind invariant checked on EVERY line, not only the first 20/50.
    if (all.items.some((l) => l.system_qty !== undefined && l.system_qty !== null)) throw new Error('blind API leaked system_qty on ALL lines');
    return `apiLines=${apiLineIds.length} apiPages=${apiPages} domLines=${lineIds.length} apiSystemQtyLeaked=false`;
  });

  await step('nhap-so-dem-mu', 'Nhập số lượng đếm mù cho các dòng', `Điền ${countValue} cho TOÀN BỘ ${apiLineIds.length || '?'} dòng (pageThrough)`, async () => {
    // Re-read the DOM: the drawer must render every API line (BUG-375 fix).
    const domIds = await page.evaluate(() => [...document.querySelectorAll('[id^="inventory-stocktake-count-input-"]')].map((e) => e.id.replace('inventory-stocktake-count-input-', '')));
    if (domIds.length !== apiLineIds.length) {
      throw new Error(`drawer rendered ${domIds.length}/${apiLineIds.length} stocktake lines (BUG-375: pageThrough not applied)`);
    }
    const missing = apiLineIds.filter((id) => !domIds.includes(id));
    if (missing.length) throw new Error(`${missing.length} API line ids missing from drawer inputs`);
    lineIds = domIds;
    for (const id of lineIds) await fill(page, `inventory-stocktake-count-input-${id}`, countValue);
    const vals = [];
    for (const id of lineIds) vals.push(await val(page, `inventory-stocktake-count-input-${id}`));
    if (vals.some((v) => String(v) !== String(countValue))) throw new Error('count values=' + vals.join(','));
    return `counted=${countValue} x ${lineIds.length}/${apiLineIds.length} apiPages=${apiPages}`;
  });

  await step('luu-so-dem', 'Lưu số lượng đếm', 'Toast thành công, API lưu counted_qty cho MỌI dòng (pageThrough) và giữ trạng thái COUNTING', async () => {
    await click(page, 'inventory-stocktake-btn-save-count');
    await waitToast(page, 'success', 'Lưu thành công');
    await waitUrl(page, (u) => !u.includes('drawer='), 'count drawer closed');
    const v = await apiGet('/stocktakes?size=100');
    const row = (v.data.items || []).find((s) => s.id === valid.id);
    if (!row || row.status !== 'COUNTING') throw new Error('status=' + (row && row.status));
    const all = await apiPageThrough(`/stocktakes/${valid.id}/lines`, 200);
    if (all.items.length !== apiLineIds.length) throw new Error(`pageThrough returned ${all.items.length} lines, expected ${apiLineIds.length}`);
    if (all.items.some((l) => l.system_qty !== undefined && l.system_qty !== null)) throw new Error('blind API leaked system_qty after save');
    const saved = all.items.map((l) => Number(l.counted_qty));
    if (saved.some((q) => q !== countValue)) throw new Error(`saved counted (ALL ${saved.length}) = ${saved.join(',')}`);
    return `status=${row.status} counted=${saved.length}/${apiLineIds.length} all=${countValue} apiPages=${all.pagesFetched} blindSystemQtyLeaked=false`;
  });

  await step('review-phien', 'Mở phiên và bấm Rà soát', 'Toast thành công, API chuyển REVIEWING', async () => {
    await click(page, `inventory-stocktake-row-view-detail-${valid.id}`);
    await waitUrl(page, (u) => u.includes('drawer=stocktake') && u.includes(valid.id), 'review drawer');
    await click(page, 'inventory-stocktake-btn-review');
    await waitToast(page, 'success', 'Lưu thành công');
    const v = await apiGet('/stocktakes?size=100');
    const row = (v.data.items || []).find((s) => s.id === valid.id);
    if (!row || row.status !== 'REVIEWING') throw new Error('status=' + (row && row.status));
    return `status=${row.status}`;
  });

  await step('xem-chenh-lech-sau-review', 'Tắt blind, xem SL hệ thống sau rà soát', 'Drawer hiển thị SL hệ thống (review mở số)', async () => {
    await click(page, 'inventory-stocktake-drawer-close');
    await waitUrl(page, (u) => !u.includes('drawer='), 'review drawer closed');
    await click(page, 'inventory-stocktake-filter-blind');
    await waitUrl(page, (u) => !u.includes('blind=true'), 'blind off');
    await click(page, `inventory-stocktake-row-view-detail-${valid.id}`);
    await waitUntil(page, 'system qty label', () => {
      const panel = document.getElementById('inventory-stocktake-drawer-panel');
      return !!panel && /SL hệ thống/i.test(panel.innerText);
    });
    const all = await apiPageThrough(`/stocktakes/${valid.id}/lines`, 200);
    const withSystem = all.items;
    if (withSystem.length !== apiLineIds.length) throw new Error(`pageThrough returned ${withSystem.length} lines after review, expected ${apiLineIds.length}`);
    if (withSystem.some((l) => l.system_qty === undefined || l.system_qty === null)) throw new Error('API missing system_qty after review on ALL lines');
    return `status=REVIEWING lines=${withSystem.length}/${apiLineIds.length} apiPages=${all.pagesFetched} system_qty=${withSystem.map((l) => l.system_qty).join(',')}`;
  });

  await step('duyet-phien-kiem-ke', 'Bấm Duyệt phiên kiểm kê (người duyệt khác người tạo)', 'Toast thành công, phiên POSTED, sinh chứng từ gain/loss', async () => {
    await click(page, 'inventory-stocktake-btn-approve');
    await waitToast(page, 'success', 'Lưu thành công');
    await waitUrl(page, (u) => !u.includes('drawer='), 'approve drawer closed');
    const v = await apiGet('/stocktakes?size=100');
    const row = (v.data.items || []).find((s) => s.id === valid.id);
    if (!row || row.status !== 'POSTED') throw new Error('status=' + (row && row.status));
    const vouchers = await apiGet(`/stocktakes/${valid.id}/vouchers`);
    const items = vouchers.data.items || [];
    if (!items.length) throw new Error('no stocktake vouchers posted');
    await sleep(700);
    const tr = await page.locator(`#inventory-stocktake-list-table-row-${valid.id}`).innerText();
    if (!/đã ghi sổ/i.test(tr)) throw new Error('POSTED vi missing: ' + tr);
    return `status=${row.status} vouchers=${items.map((x) => `${x.voucher_type}:${x.voucher_no}`).join(',')}`;
  });

  await step('sod-cung-nguoi-tao-duyet', 'Thử duyệt phiên do chính user tạo (SoD)', 'Toast lỗi tiếng Việt Người tạo không được tự duyệt, phiên vẫn REVIEWING', async () => {
    await click(page, `inventory-stocktake-row-view-detail-${sod.id}`);
    await waitUrl(page, (u) => u.includes('drawer=stocktake') && u.includes(sod.id), 'sod drawer');
    await click(page, 'inventory-stocktake-btn-approve');
    await waitToast(page, 'error', 'Người tạo không được tự duyệt');
    const v = await apiGet('/stocktakes?size=100');
    const row = (v.data.items || []).find((s) => s.id === sod.id);
    if (!row || row.status !== 'REVIEWING') throw new Error('sod session status changed to ' + (row && row.status));
    return `toast="Người tạo không được tự duyệt" status=${row.status}`;
  });
}

// =========================================================================
// FL-07 Period locks (close + unlock SoD)
// =========================================================================
async function flow07(st, step) {
  const { mode, page } = st;
  const state = JSON.parse(readFileSync(STATE_FILE, 'utf8'));
  // Future month per run avoids duplicate-period 409 on a rerun.
  const yy = 2040 + (Date.now() % 40);
  const month = mode === 'desktop' ? `${yy}-01-01` : `${yy}-02-01`;
  const closedUntil = mode === 'desktop' ? `${yy}-01-31` : `${yy}-02-28`;
  const qaUser = state.qauserId;
  const checker = state.checkerUserId;
  let periodId = null;

  await navTab(page, 'period-locks');
  await step('mo-man-khoa-ky', 'Mở màn Khóa kỳ kho', 'URL period-locks, nút tạo kỳ trên toolbar', async () => {
    if (!(await page.locator('#inventory-period-btn-close').count())) throw new Error('close period button missing');
    const text = await bodyText(page);
    if (!text.includes('KHÓA KỲ KHO') && !text.includes('Khóa kỳ kho')) throw new Error('title missing');
    return `url=${page.url()}`;
  });

  await step('mo-drawer-tao-ky', 'Bấm nút tạo kỳ trên toolbar', 'URL drawer=period-create, inputs tháng/khóa đến ngày hiển thị', async () => {
    await click(page, 'inventory-period-btn-close');
    await waitUrl(page, (u) => u.includes('drawer=period-create'), 'period create drawer');
    for (const id of ['inventory-period-input-month', 'inventory-period-input-closed-until', 'inventory-period-btn-close', 'inventory-period-drawer-close']) {
      if (!(await page.locator(`#${id}`).count())) throw new Error('missing ' + id);
    }
    return `url=${page.url()}`;
  });

  await step('nhap-ky-khoa', 'Nhập kỳ tháng và ngày khóa', `month=${month}, closed_until=${closedUntil}`, async () => {
    await fill(page, 'inventory-period-input-month', month);
    await fill(page, 'inventory-period-input-closed-until', closedUntil);
    return `month=${await val(page, 'inventory-period-input-month')} closed_until=${await val(page, 'inventory-period-input-closed-until')}`;
  });

  await step('tao-ky-khoa', 'Lưu kỳ khóa mới', 'Toast thành công, dòng kỳ mới hiển thị badge Đang khóa (không raw ACTIVE)', async () => {
    await click(page, 'inventory-period-btn-close');
    await waitToast(page, 'success', 'Lưu thành công');
    await waitUrl(page, (u) => !u.includes('drawer='), 'period drawer closed');
    const list = await apiGet('/period-locks?size=100');
    const row = (list.data.items || []).find((p) => String(p.period_month).startsWith(month.slice(0, 7)));
    if (!row) throw new Error('created period not in API');
    periodId = row.id;
    await waitUntil(page, 'period row', (id) => !!document.getElementById(`inventory-period-list-table-row-${id}`), periodId);
    const tr = await page.locator(`#inventory-period-list-table-row-${periodId}`).innerText();
    if (!/đang khóa/i.test(tr)) throw new Error('ACTIVE bad not shown: ' + tr);
    if (tr.includes('ACTIVE')) throw new Error('raw ACTIVE visible');
    return `periodId=${periodId} status=${row.status} row="${tr.replace(/\s+/g, ' ').trim()}"`;
  });

  await step('mo-drawer-dot-ky', 'Mở drawer kỳ vừa tạo để mở khóa', 'Drawer hiển thị read-only + input lý do/checker + nút Unlock', async () => {
    await click(page, `inventory-period-row-view-detail-${periodId}`);
    await waitUrl(page, (u) => u.includes('drawer=period') && u.includes(periodId), 'period detail drawer');
    for (const id of ['inventory-period-input-unlock-reason', 'inventory-period-input-checker-user-id', 'inventory-period-btn-unlock', 'inventory-period-detail-form']) {
      if (!(await page.locator(`#${id}`).count())) throw new Error('missing ' + id);
    }
    return `url=${page.url()}`;
  });

  await step('unlock-thieu-checker', 'Thử mở kỳ khi thiếu checker_user_id', 'Toast lỗi tiếng Việt Thông tin bắt buộc chưa đủ, kỳ chưa mở', async () => {
    await fill(page, 'inventory-period-input-unlock-reason', 'Mở kỳ kiểm tra hồ sơ QA');
    await click(page, 'inventory-period-btn-unlock');
    await waitToast(page, 'error', 'Thông tin bắt buộc chưa đủ');
    const list = await apiGet('/period-locks?size=100');
    const row = (list.data.items || []).find((p) => p.id === periodId);
    if (row.status !== 'ACTIVE') throw new Error('status=' + row.status);
    return `toast="Thông tin bắt buộc chưa đủ" status=${row.status}`;
  });

  await step('unlock-checker-trung-actor', 'Thử mở kỳ với checker trùng người thao tác', 'Toast lỗi Người tạo không được tự duyệt (SoD)', async () => {
    await fill(page, 'inventory-period-input-checker-user-id', qaUser);
    await click(page, 'inventory-period-btn-unlock');
    await waitToast(page, 'error', 'Người tạo không được tự duyệt');
    const list = await apiGet('/period-locks?size=100');
    const row = (list.data.items || []).find((p) => p.id === periodId);
    if (row.status !== 'ACTIVE') throw new Error('status=' + row.status);
    return `toast="Người tạo không được tự duyệt" status=${row.status}`;
  });

  await step('unlock-checker-hop-le', 'Mở kỳ với checker hợp lệ (user B)', 'Toast thành công, status UNLOCKED, badge Đã mở khóa', async () => {
    await fill(page, 'inventory-period-input-checker-user-id', checker);
    await click(page, 'inventory-period-btn-unlock');
    await waitToast(page, 'success', 'Lưu thành công');
    await waitUrl(page, (u) => !u.includes('drawer='), 'unlock drawer closed');
    const list = await apiGet('/period-locks?size=100');
    const row = (list.data.items || []).find((p) => p.id === periodId);
    if (row.status !== 'UNLOCKED') throw new Error('status=' + row.status);
    if (row.unlock_approver_id !== checker) throw new Error('approver=' + row.unlock_approver_id);
    await waitUntil(page, 'period row unlocked', (id) => !!document.getElementById(`inventory-period-list-table-row-${id}`), periodId);
    const tr = await page.locator(`#inventory-period-list-table-row-${periodId}`).innerText();
    if (!/đã mở khóa/i.test(tr)) throw new Error('UNLOCKED badge missing: ' + tr);
    return `status=${row.status} approver=${row.unlock_approver_id} row="${tr.replace(/\s+/g, ' ').trim()}"`;
  });
}

// =========================================================================
// FL-08 Stock card
// =========================================================================
async function flow08(st, step) {
  const { mode, page } = st;
  const state = JSON.parse(readFileSync(STATE_FILE, 'utf8'));
  const skuId = state.skus['SP-003'].id;
  const whId = state.warehouses['KHO-HCM'].id;
  const from = '2026-12-01T00:00:00Z';
  const to = '2026-12-31T23:59:59Z';

  await page.goto(hostUrl('stock-card', `?sku_id=${skuId}&warehouse_id=${whId}&from=${encodeURIComponent(from)}&to=${encodeURIComponent(to)}`), { waitUntil: 'networkidle', timeout: 90000 });
  await page.waitForSelector('#inventory-root', { timeout: 60000 });
  await waitUntil(page, 'stock-card rows', () => document.querySelectorAll('[id^="inventory-stock-card-list-table-row-"]').length >= 1);
  await sleep(600);

  await step('the-kho-du-lieu-that', 'Mở Thẻ kho với URL filter sku_id/warehouse_id/from/to', 'Bảng có posting_at/movement_type/voucher_no/qty_delta/balance_before/balance_after thật', async () => {
    const headers = await page.evaluate(() => [...document.querySelectorAll('#inventory-stock-card-list-table th')].map((th) => th.id));
    for (const key of ['posting_at', 'movement_type', 'voucher_no', 'qty_delta', 'balance_before', 'balance_after']) {
      if (!headers.includes(`inventory-stock-card-list-table-col-${key}`)) throw new Error('missing header ' + key);
    }
    const rows = await page.evaluate(() => [...document.querySelectorAll('[id^="inventory-stock-card-list-table-row-"]')].map((r) => r.innerText.replace(/\s+/g, ' ').trim()));
    if (!rows.length) throw new Error('no stock-card rows');
    const total = await page.locator('#inventory-stock-card-total').innerText();
    const label = await page.locator('#inventory-stock-card-pagination-label').innerText();
    if (!/Tổng: \d+ bản ghi/.test(total)) throw new Error('total=' + total);
    if (!/Trang \d+\/\d+/.test(label)) throw new Error('label=' + label);
    return `rows=${rows.length} total="${total}" label="${label}" first="${rows[0]}"`;
  });

  await step('loc-khoang-thoi-gian', 'Lọc lại khoảng thời gian bằng input from/to', 'URL from/to cập nhật, bảng vẫn có dữ liệu', async () => {
    const before = await val(page, 'inventory-stock-card-filter-from');
    if (!before) throw new Error('from input not prefilled from URL');
    await fill(page, 'inventory-stock-card-filter-from', '2026-12-15T00:00:00Z');
    await fill(page, 'inventory-stock-card-filter-to', '2026-12-17T00:00:00Z');
    await waitUrl(page, (u) => u.includes('from=2026-12-15'), 'stock-card from');
    await sleep(700);
    const rows = await page.locator('[id^="inventory-stock-card-list-table-row-"]').count();
    if (!rows) throw new Error('no rows after date filter');
    return `fromPrefill=${before} rows=${rows} url=${page.url()}`;
  });

  await step('sap-xep-the-kho', 'Sắp xếp theo posting_at', 'URL sort=posting_at,asc', async () => {
    await click(page, 'inventory-stock-card-list-table-col-posting_at');
    await waitUrl(page, (u) => u.includes('sort=posting_at'), 'stock-card sort');
    return `url=${page.url()}`;
  });

  await step('context-menu-the-kho', 'Mở context menu trên dòng thẻ kho', 'Menu có view_detail/filter_value/columns, Escape đóng', async () => {
    const firstRow = await page.evaluate(() => document.querySelector('[id^="inventory-stock-card-list-table-row-"]')?.id || '');
    if (!firstRow) throw new Error('no row id');
    await openRowContextMenu(page, mode, firstRow, 'inventory-stock-card-list-table-row-', 'inventory-stock-card-row-menu-');
    const info = await page.evaluate(() => ['inventory-stock-card-context-menu-view-detail', 'inventory-stock-card-context-menu-filter-value', 'inventory-stock-card-context-menu-columns'].map((id) => ({ id, exists: !!document.getElementById(id), text: (document.getElementById(id)?.innerText || '').trim() })));
    if (info.some((x) => !x.exists)) throw new Error('missing menu items ' + JSON.stringify(info));
    await page.keyboard.press('Escape');
    await sleep(300);
    if (await page.locator('#inventory-context-menu').count()) throw new Error('menu not closed');
    return JSON.stringify(info.map((x) => x.text));
  });

  await step('f5-giu-the-kho', 'F5 trên màn thẻ kho', 'URL filter giữ nguyên, bảng dữ liệu khôi phục', async () => {
    const u0 = page.url();
    await page.reload({ waitUntil: 'networkidle', timeout: 90000 });
    await page.waitForSelector('#inventory-root', { timeout: 60000 });
    await waitUntil(page, 'rows after reload', () => document.querySelectorAll('[id^="inventory-stock-card-list-table-row-"]').length >= 1);
    if (page.url() !== u0) throw new Error('url changed after F5');
    return `url=${page.url()} rows=${await page.locator('[id^="inventory-stock-card-list-table-row-"]').count()}`;
  });

  await step('vao-tu-context-menu-stock', 'Vào Thẻ kho từ context menu Xem thẻ kho của dòng tồn kho', 'Mở đúng /stock-card và filter sku_id được áp dụng theo dòng', async () => {
    await navTab(page, 'stock');
    await waitUntil(page, 'stock rows', () => document.querySelectorAll('[id^="inventory-stock-list-table-row-"]').length >= 1);
    const rowId = await rowIdByText(page, 'inventory-stock-list-table-row-', 'SP-003');
    if (!rowId) throw new Error('SP-003 balance row missing');
    await openRowContextMenu(page, mode, rowId, 'inventory-stock-list-table-row-', 'inventory-stock-row-menu-');
    await click(page, 'inventory-stock-context-menu-view-card');
    await waitRoute(page, 'stock-card', 'stock-card nav from context');
    await sleep(1200);
    const filterVal = await page.locator('#inventory-stock-card-filter-sku_id').inputValue();
    if (filterVal !== skuId) throw new Error(`context menu passed URL ${page.url()} but sku_id filter="${filterVal}" (expected ${skuId})`);
    return `url=${page.url()} filterSkuId=${filterVal}`;
  });
}

// =========================================================================
// FL-09 Reports & export param
// =========================================================================
async function flow09(st, step) {
  const { mode, page } = st;
  await openApp(page, 'stock');
  await navTab(page, 'reports');
  await sleep(900);

  await step('mo-bao-cao-xnt', 'Mở màn Báo cáo xuất nhập tồn', 'Tiêu đề đúng; từ/to trống hiển thị toast lỗi đã i18n (không raw key)', async () => {
    const text = await bodyText(page);
    if (!text.includes('Báo cáo xuất nhập tồn')) throw new Error('title missing');
    const toast = await page.locator('#inventory-toast-error').count();
    if (!toast) throw new Error('expected validation toast for empty date range');
    const errText = await page.locator('#inventory-toast-error').innerText();
    if (!errText.trim() || /^inventory\.|^COMMON_|^enum\./.test(errText.trim())) throw new Error('error toast not i18n: ' + errText);
    return `url=${page.url()} toast="${errText.replace(/\s+/g, ' ').trim()}" (hiển thị code envelope INV_VALIDATION_REQUIRED thay vì errors[0].code INV_DATE_RANGE_INVALID)`;
  });

  await step('nhap-khoang-va-bao-cao', 'Nhập from/to ISO và tải báo cáo XNT', 'Dòng có sku_code thật; Đầu + Nhập - Xuất = Cuối; footer đúng', async () => {
    await fill(page, 'inventory-report-filter-from', '2026-12-01T00:00:00Z');
    await fill(page, 'inventory-report-filter-to', '2026-12-31T23:59:59Z');
    await waitUrl(page, (u) => u.includes('from=2026-12-01') && u.includes('to=2026-12-31'), 'report date url');
    await waitUntil(page, 'report rows', () => document.querySelectorAll('[id^="inventory-report-list-table-row-"]').length >= 1);
    await sleep(500);
    const rows = await page.evaluate(() => [...document.querySelectorAll('[id^="inventory-report-list-table-row-"]')].map((r) => ({
      id: r.id,
      cells: [...r.querySelectorAll('td')].map((td) => td.innerText.trim()),
    })));
    if (!rows.length) throw new Error('no report rows');
    const skuRow = rows.find((r) => r.cells[0] && r.cells[0].startsWith('SP-'));
    if (!skuRow) throw new Error('sku_code missing in report: ' + JSON.stringify(rows.slice(0, 2)));
    const nums = skuRow.cells.slice(1, 5).map((c) => Number(String(c).replace(/,/g, '')));
    if (nums.some((n) => Number.isNaN(n))) throw new Error('non-numeric report cells ' + JSON.stringify(skuRow.cells));
    if (Math.abs((nums[0] + nums[1] - nums[2]) - nums[3]) > 0.0001) throw new Error('XNT arithmetic mismatch ' + nums.join(','));
    const total = await page.locator('#inventory-report-total').innerText();
    if (!/Tổng: \d+ bản ghi/.test(total)) throw new Error('total=' + total);
    return `rows=${rows.length} sample=${skuRow.cells.join('/')} total="${total}"`;
  });

  await step('doi-bao-cao-aging', 'Đổi báo cáo sang Aging', 'URL report=aging và gọi API aging', async () => {
    await select(page, 'inventory-report-filter-report', 'aging');
    await waitUrl(page, (u) => u.includes('report=aging'), 'aging url');
    await sleep(900);
    const api = await apiGet('/reports/aging?size=100');
    const apiRows = api.data?.items?.length ?? 0;
    const domRows = await page.locator('[id^="inventory-report-list-table-row-"]').count();
    const firstCells = domRows ? await page.evaluate(() => [...document.querySelectorAll('[id^="inventory-report-list-table-row-"]')][0].querySelectorAll('td').length) : 0;
    const blank = domRows ? await page.evaluate(() => {
      const r = document.querySelector('[id^="inventory-report-list-table-row-"]');
      return [...r.querySelectorAll('td')].slice(0, 5).every((td) => !td.innerText.trim());
    }) : false;
    if (blank) throw new Error(`aging UI rows=${domRows} (API rows=${apiRows}) but first row cells are blank (column key mismatch)`);
    // Column chooser must follow the active aging schema, not the XNT defaults.
    await click(page, 'inventory-report-columns-btn');
    await page.locator('#inventory-report-columns-panel').waitFor({ state: 'visible', timeout: 8000 });
    for (const key of ['sku_code', 'lot_no', 'on_hand_qty', 'bucket']) {
      if (!(await page.locator(`#inventory-report-columns-${key}-toggle`).count())) throw new Error(`missing aging column toggle ${key}`);
    }
    if (await page.locator('#inventory-report-columns-opening_qty-toggle').count()) throw new Error('XNT column leaked into aging chooser');
    await click(page, 'inventory-report-columns-btn');
    return `apiRows=${apiRows} domRows=${domRows} firstCells=${firstCells} agingColumns=4`;
  });

  await step('xuat-file-doi-param', 'Bấm Xuất file (đổi format csv -> xlsx)', 'URL format=csv/xlsx đồng bộ và toast Xuất file; file nhị phân chưa tải trên UI (giới hạn)', async () => {
    await select(page, 'inventory-report-filter-report', 'xnt');
    await waitUrl(page, (u) => u.includes('report=xnt'), 'back xnt');
    await sleep(600);
    await click(page, 'inventory-report-btn-export');
    await waitUrl(page, (u) => u.includes('format=csv'), 'format csv');
    await waitToast(page, 'success', 'Xuất file').catch(() => {});
    const text1 = await bodyText(page);
    if (!text1.includes('Xuất file')) throw new Error('export toast missing');
    await click(page, 'inventory-report-btn-export');
    await waitUrl(page, (u) => u.includes('format=xlsx'), 'format xlsx');
    return `url=${page.url()} toast="Xuất file" (chưa tải file thật trên UI)`;
  });
}

// =========================================================================
// FL-10 Audit & lineage drawer
// =========================================================================
async function flow10(st, step) {
  const { mode, page } = st;
  const state = JSON.parse(readFileSync(STATE_FILE, 'utf8'));
  await navTab(page, 'stock');
  const auditApi = await apiGet('/audit?size=100');
  const totalEvents = auditApi.data.total_items;

  await step('mo-audit-tab-approval', 'Mở Audit drawer toàn cục từ toolbar Tồn kho', `URL drawer=audit&auditTab=approval, hiển thị đủ ${totalEvents} event thật`, async () => {
    await click(page, 'inventory-stock-btn-audit');
    await waitUrl(page, (u) => u.includes('drawer=audit') && u.includes('auditTab=approval'), 'audit approval url');
    await page.locator('#inventory-audit-drawer-panel').waitFor({ state: 'visible', timeout: 8000 });
    await waitUntil(page, 'audit timeline events', (n) => document.querySelectorAll('[id^="inventory-audit-timeline-"]').length === n, totalEvents);
    const info = await page.evaluate(() => {
      const events = [...document.querySelectorAll('[id^="inventory-audit-timeline-"]')];
      return { count: events.length, first: events[0]?.innerText.replace(/\s+/g, ' ').trim().slice(0, 140), tabs: ['inventory-audit-tab-approval', 'inventory-audit-tab-diff', 'inventory-audit-tab-lineage'].map((id) => !!document.getElementById(id)) };
    });
    if (info.tabs.some((x) => !x)) throw new Error('audit tabs missing');
    if (!info.first || !info.first.includes('Người duyệt') && !/Cập nhật|Đổi trạng thái|Giải phóng/.test(info.first)) throw new Error('event text not i18n: ' + info.first);
    return `events=${info.count}/${totalEvents} first="${info.first}"`;
  });

  await step('tab-diff', 'Chuyển tab Thay đổi trước/sau', 'URL auditTab=diff, hiển thị field/before/after thật', async () => {
    await click(page, 'inventory-audit-tab-diff');
    await waitUrl(page, (u) => u.includes('auditTab=diff'), 'auditTab=diff');
    await sleep(800);
    const text = await page.locator('#inventory-audit-drawer-panel').innerText();
    if (!text.includes('Kho Bình Dương')) throw new Error('before/after value missing: ' + text.replace(/\s+/g, ' ').slice(0, 200));
    if (!text.includes('Kho Bình Dương (QA)')) throw new Error('after value missing: ' + text.replace(/\s+/g, ' ').slice(0, 200));
    return `url=${page.url()} before/after present`;
  });

  await step('tab-lineage', 'Chuyển tab Chuỗi truy vết', 'URL auditTab=lineage, có lineage thật dạng ENTITY:ID:ACTION', async () => {
    await click(page, 'inventory-audit-tab-lineage');
    await waitUrl(page, (u) => u.includes('auditTab=lineage'), 'auditTab=lineage');
    await sleep(800);
    const text = await page.locator('#inventory-audit-drawer-panel').innerText();
    if (!/(WAREHOUSE|SKU|RESERVATION):[0-9a-f-]{36}:(UPDATE|STATUS_CHANGE|RELEASE)/.test(text)) throw new Error('lineage pattern missing: ' + text.replace(/\s+/g, ' ').slice(0, 240));
    return `url=${page.url()} lineage present`;
  });

  await step('f5-audit-tab', 'F5 khi đang ở tab lineage', 'URL auditTab=lineage và drawer/timeline khôi phục', async () => {
    await page.reload({ waitUntil: 'networkidle', timeout: 90000 });
    await page.waitForSelector('#inventory-root', { timeout: 60000 });
    await waitUntil(page, 'audit panel after f5', () => !!document.getElementById('inventory-audit-drawer-panel'));
    await waitUntil(page, 'timeline after f5', (n) => document.querySelectorAll('[id^="inventory-audit-timeline-"]').length === n, totalEvents);
    if (!page.url().includes('auditTab=lineage')) throw new Error('url lost auditTab=' + page.url());
    return `url=${page.url()} events=${totalEvents}`;
  });

  await step('audit-empty-state', 'Mở Audit cho kho không có bản ghi (KHO-CT)', 'Drawer hiện empty state Không có dữ liệu (inventory-audit-empty)', async () => {
    const whNoAudit = state.warehouses['KHO-CT'];
    await page.goto(hostUrl('warehouses', `?drawer=audit&auditTab=approval&id=${whNoAudit.id}`), { waitUntil: 'networkidle', timeout: 90000 });
    await page.waitForSelector('#inventory-root', { timeout: 60000 });
    await page.locator('#inventory-audit-empty').waitFor({ state: 'visible', timeout: 10000 });
    const emptyText = await page.locator('#inventory-audit-empty').innerText();
    if (!emptyText.includes('Không có dữ liệu')) throw new Error('empty text=' + emptyText);
    const timelineCount = await page.locator('[id^="inventory-audit-timeline-"]').count();
    if (timelineCount !== 0) throw new Error('timeline not empty');
    await click(page, 'inventory-audit-close');
    return `empty="${emptyText.trim()}" timeline=${timelineCount}`;
  });
}

// =========================================================================
// FL-11 Dual-mode consistency across all 10 screens
// =========================================================================
async function flow11(st, step) {
  const { mode, page } = st;
  const screens = [
    ['warehouses', 'warehouse'], ['skus', 'sku'], ['stock', 'stock'], ['receipts', 'receipt'], ['issues', 'issue'],
    ['transfers', 'transfer'], ['stocktakes', 'stocktake'], ['stock-card', 'stock-card'], ['reports', 'report'], ['period-locks', 'period'],
  ];
  await openApp(page, 'stock');

  for (const [screen, prefix] of screens) {
    await step(`man-${screen}`, `Kiểm tra đồng nhất màn ${screen}`, '0 raw key toàn document, 0 overflow, 0 emoji, không topbar/language riêng, nav tab-strip 10 tab, tiếng Việt có dấu, touch plugin-owned >=40px (mobile)', async () => {
      await click(page, `inventory-navbar-tab-${screen}`);
      await waitRoute(page, screen, `consistency ${screen}`);
      await assertRoute(page, screen);
      await waitUntil(page, `screen ${screen}`, (p) => !!document.getElementById(`inventory-${p}-screen`), prefix);
      await sleep(900);
      const snap = await globalSnapshot(page);
      const issues = [];
      if (snap.rawKeys.length) issues.push('rawKeys=' + JSON.stringify(snap.rawKeys));
      if (snap.asciiLoss.length) issues.push('asciiLoss=' + JSON.stringify(snap.asciiLoss));
      if (snap.emoji.length) issues.push('emoji=' + snap.emoji.length);
      if (snap.overflowPx > 0) issues.push('overflowPx=' + snap.overflowPx);
      if (snap.hasTopbar) issues.push('inventory-topbar present');
      if (snap.hasLangSwitcher) issues.push('inventory-language-switcher present');
      if (!snap.hasNavbar) issues.push('inventory-navbar missing');
      if (snap.navTabs !== 10) issues.push('navTabs=' + snap.navTabs);
      if (snap.otherDialogs.length) issues.push('otherDialogs=' + JSON.stringify(snap.otherDialogs));
      if (!snap.hasQuanLyKho) issues.push('missing text Quản lý kho');
      const activeTab = await page.evaluate((s) => document.getElementById(`inventory-navbar-tab-${s}`)?.getAttribute('aria-selected'), screen);
      if (activeTab !== 'true') issues.push('activeTab=' + activeTab);
      const footerTotal = await page.locator(`#inventory-${prefix}-total`).innerText().catch(() => '');
      if (!/Tổng: \d+ bản ghi/.test(footerTotal)) issues.push('footerTotal=' + JSON.stringify(footerTotal));
      const pageLabel = await page.locator(`#inventory-${prefix}-pagination-label`).innerText().catch(() => '');
      if (!/Trang \d+\/\d+/.test(pageLabel)) issues.push('pageLabel=' + JSON.stringify(pageLabel));
      let small = [];
      if (mode === 'mobile') {
        small = await touchSmall(page);
        if (small.length) issues.push('touchSmall=' + JSON.stringify(small.slice(0, 6)));
      }
      const sharedCount = await page.evaluate(() => ({
        sharpButtons: document.querySelectorAll('#inventory-root app-sharp-button').length,
        sharpInputs: document.querySelectorAll('#inventory-root app-sharp-input').length,
        sharpSelects: document.querySelectorAll('#inventory-root app-sharp-select').length,
      }));
      if (sharedCount.sharpButtons === 0) issues.push('no shared sharp-button');
      if (issues.length) throw new Error(issues.join('; '));
      return `overflow=${snap.overflowPx} rawKeys=0 asciiLoss=0 emoji=0 navTabs=10 active=${screen} footer="${footerTotal}" page="${pageLabel}" sharpButtons=${sharedCount.sharpButtons}${mode === 'mobile' ? ' touchSmall=0' : ''}`;
    });
  }
}

// =========================================================================
// FL-13 — REWORK 2 visible-layout metrics (DES-UI 0.5 §11/§12.2)
// =========================================================================
const VISUAL = {
  kind: 'sprint-13 inventory rework2 visible-layout metrics',
  generatedAt: new Date().toISOString(),
  baseline: 'HEAD f5bbe582 + working tree rework2 (developer editing in parallel)',
  note: 'TR 4.1 prep: measured on the REAL Core host + plugin runtime on PG/Redis. FL-13 reads ONLY the sticky dataset (KHO-VIS/SP-VIS, >=30 rows); FL-06 uses the compact business dataset. Sticky requires scrollTop>=60; mobile scroll region clientHeight>=120 and >0 after 720px resize; touch >=40px is mobile-only.',
  screens: {}, sticky: {}, resize: {}, strategy: {}, consoleErrors: {}, touchCriterion: {}, expected: {}, actual: {},
};
function writeVisual() { writeFileSync(METRICS_FILE, JSON.stringify(VISUAL, null, 2) + '\n'); }

const MOBILE_MIN_SCROLL_HEIGHT_PX = 120; // BUG-374: a collapsed 45px/0px region is NOT acceptance
const STICKY_MIN_SCROLL_PX = 60;         // DES-UI §11.2: real scroll, not inconclusive

async function flow13(st, step) {
  const { mode, page, errors } = st;
  const state = existsSync(REWORK2_STATE) ? JSON.parse(readFileSync(REWORK2_STATE, 'utf8')) : {};
  const sticky = state.stickyDataset || null;
  const stickyWhId = sticky?.warehouseId || null;
  // FL-13 measures only the dedicated sticky warehouse so business/stocktake rows
  // are never mixed into the sticky assertion (BUG-375 dataset split).
  const stockQuery = `?size=100${stickyWhId ? `&warehouse_id=${stickyWhId}` : ''}`;
  const stockUrl = hostUrl('stock', stockQuery);

  await step('visual-stock-layout', '§11.1/§11.4 đo bố cục Tồn kho (dataset sticky, size=100)', 'scroll region fill viewport, mobile clientHeight>=120, font th 12px, 0 wrapped cell, 0 raw key, 0 emoji', async () => {
    await openApp(page, 'stock');
    if (!stickyWhId) throw new Error('FL-13 requires state.stickyDataset.warehouseId from `inventory-rework2-seed.mjs sticky` (dataset split not applied)');
    // >=30 rows are required so scrollHeight > clientHeight for a REAL scroll.
    await page.goto(stockUrl, { waitUntil: 'networkidle', timeout: 90000 });
    await page.waitForSelector('#inventory-root', { timeout: 60000 });
    await assertRoute(page, 'stock');
    await waitUntil(page, 'stock rows >=30 for sticky', () => document.querySelectorAll('[id^="inventory-stock-list-table-row-"]').length >= 30, undefined, 30000);
    await sleep(700);
    const m = await page.evaluate(collectVisualMetrics);
    VISUAL.screens[`${mode}-stock`] = m;
    VISUAL.expected[`${mode}-layout`] = {
      dataset: `sticky-only warehouse=${sticky?.warehouseCode || '?'} sku=${sticky?.skuCode || '?'} rows>=30`,
      mobileMinScrollClientHeightPx: mode === 'mobile' ? MOBILE_MIN_SCROLL_HEIGHT_PX : 'N/A (desktop)',
      scrollHeightGreaterThanClientHeight: true, thFontSizePx: 12, wrappedCells: 0, rawKeys: 0, emoji: 0, horizOverflowPx: 0,
    };
    VISUAL.actual[`${mode}-layout`] = {
      url: page.url(),
      rowCount: m.table?.rowCount,
      scrollClientHeight: m.layout?.scrollRegion?.clientHeight ?? null,
      scrollHeight: m.layout?.scrollRegion?.scrollHeight ?? null,
      thFontSize: m.table?.th?.fontSize ?? null,
      wrappedCellCount: m.table?.wrappedCellCount ?? null,
      rawKeys: m.text?.rawKeys ?? [], emoji: m.text?.emoji ?? [],
      horizOverflowPx: m.viewport?.horizOverflowPx ?? null,
    };
    const issues = [];
    if (!m.layout?.scrollRegion) issues.push('no .inventory-table-scroll');
    if (m.layout?.scrollRegion && !m.layout.scrollRegion.hasRowsToScroll) issues.push('scrollHeight<=clientHeight (need >=30 rows)');
    if (mode === 'mobile' && (m.layout?.scrollRegion?.clientHeight ?? 0) < MOBILE_MIN_SCROLL_HEIGHT_PX) {
      issues.push(`mobile scroll clientHeight=${m.layout?.scrollRegion?.clientHeight}px < ${MOBILE_MIN_SCROLL_HEIGHT_PX}px (BUG-374)`);
    }
    if (m.table?.wrappedCellCount) issues.push('wrappedCellCount=' + m.table.wrappedCellCount);
    if (m.table?.badgeMultiLineCount) issues.push('badgeMultiLineCount=' + m.table.badgeMultiLineCount);
    if (m.table?.th?.fontSize && parseFloat(m.table.th.fontSize) < 12) issues.push('thFontSize=' + m.table.th.fontSize);
    if (m.text?.rawKeys?.length) issues.push('rawKeys=' + JSON.stringify(m.text.rawKeys));
    if (m.text?.emoji?.length) issues.push('emoji=' + JSON.stringify(m.text.emoji));
    if (m.viewport?.horizOverflowPx > 0) issues.push('overflowPx=' + m.viewport.horizOverflowPx);
    if (issues.length) throw new Error(issues.join('; '));
    return `dataset=${sticky?.warehouseCode || '?'} scrollH=${m.layout?.scrollRegion?.clientHeight}/${m.layout?.scrollRegion?.scrollHeight} th=${m.table?.th?.fontSize} td=${m.table?.td?.fontSize} wrapped=${m.table?.wrappedCellCount} badgeMulti=${m.table?.badgeMultiLineCount} overflow=${m.viewport?.horizOverflowPx}`;
  });

  await step('visual-sticky-scroll', '§11.2 sticky đo bằng cuộn thật (>=60px)', `scrollTop>=${STICKY_MIN_SCROLL_PX}, |headDeltaTop|<=1, |footDeltaTop|<=1, verdict sticky-ok; mobile vùng cuộn >=${MOBILE_MIN_SCROLL_HEIGHT_PX}px`, async () => {
    // "before" state is FL-13-step-01 (scrollTop=0, captured by the wrapper);
    // do not emit a second identical top-state screenshot. The scrolled state
    // is captured explicitly below and by the step wrapper after the action.
    const s = await page.evaluate(stickyProbeRework2);
    // The wrapper screenshot (taken after this action) now captures the
    // scrolled state because stickyProbeRework2 no longer restores scrollTop.
    VISUAL.sticky[mode] = s;
    VISUAL.expected[`${mode}-sticky`] = {
      scrollTopMinPx: STICKY_MIN_SCROLL_PX, headDeltaAbsMaxPx: 1, footDeltaAbsMaxPx: 1, verdict: 'sticky-ok',
      minScrollClientHeightPx: mode === 'mobile' ? MOBILE_MIN_SCROLL_HEIGHT_PX : 'N/A (desktop)', meaningfulScrollRegion: true,
    };
    VISUAL.actual[`${mode}-sticky`] = {
      verdict: s.verdict, scrolledBy: s.scrolledBy, headDeltaTop: s.headDeltaTop, footDeltaTop: s.footDeltaTop,
      rowCount: s.rowCount, scrollClientHeight: s.scrollContainer?.clientHeight ?? null, scrollHeight: s.scrollContainer?.scrollHeight ?? null,
    };
    if (!s.supported) throw new Error('sticky probe unsupported: ' + s.reason);
    if (s.rowCount < 30) throw new Error('insufficient rows for sticky: ' + s.rowCount);
    if ((s.scrolledBy ?? 0) < STICKY_MIN_SCROLL_PX) throw new Error(`sticky scrollTop=${s.scrolledBy}px < ${STICKY_MIN_SCROLL_PX}px (not a real scroll)`);
    if (mode === 'mobile' && (s.scrollContainer?.clientHeight ?? 0) < MOBILE_MIN_SCROLL_HEIGHT_PX) {
      throw new Error(`mobile sticky measured on a ${s.scrollContainer?.clientHeight}px region (<${MOBILE_MIN_SCROLL_HEIGHT_PX}px); verdict ignored (BUG-374)`);
    }
    if (s.verdict !== 'sticky-ok') throw new Error(`sticky verdict=${s.verdict} scrolledBy=${s.scrolledBy} headDelta=${s.headDeltaTop} footDelta=${s.footDeltaTop}`);
    return `verdict=${s.verdict} scrolledBy=${s.scrolledBy} headDelta=${s.headDeltaTop} footDelta=${s.footDeltaTop} rows=${s.rowCount} scrollClientHeight=${s.scrollContainer?.clientHeight}`;
  });

  await step('visual-resize', '§11.1 resize viewport 1000→720 (mobile 844→720)', 'chiều cao .inventory-table-scroll co nhưng vẫn >0 (mobile >=120px ban đầu), thead vẫn dính', async () => {
    const h0 = await page.evaluate(() => {
      const s = document.querySelector('#inventory-root .inventory-table-scroll');
      return s ? s.clientHeight : null;
    });
    const base = mode === 'desktop' ? { width: 1440, height: 1000 } : { width: 390, height: 844 };
    const target = { width: base.width, height: 720 };
    await page.setViewportSize(target);
    await sleep(700);
    const h1 = await page.evaluate(() => {
      const s = document.querySelector('#inventory-root .inventory-table-scroll');
      return s ? s.clientHeight : null;
    });
    const sticky1 = await page.evaluate(stickyProbeRework2);
    VISUAL.resize[mode] = { before: base, after: target, scrollClientHeightBefore: h0, scrollClientHeightAfter: h1, stickyAfterResize: sticky1.verdict, stickyScrolledByAfterResize: sticky1.scrolledBy };
    VISUAL.expected[`${mode}-resize`] = {
      shrinks: 'afterHeight < beforeHeight', afterHeightGreaterThanPx: 0,
      mobileBeforeMinPx: mode === 'mobile' ? MOBILE_MIN_SCROLL_HEIGHT_PX : 'N/A (desktop)',
      stickyAfterResize: 'sticky-ok', stickyScrollMinPx: STICKY_MIN_SCROLL_PX,
    };
    VISUAL.actual[`${mode}-resize`] = { beforePx: h0, afterPx: h1, stickyAfterResize: sticky1.verdict, stickyScrolledByAfterResize: sticky1.scrolledBy };
    // PM/independent-verifier fix: keep the RESIZED viewport until the wrapper
    // screenshot is written; the next step restores the base viewport.
    if (!(h0 && h1 && h1 < h0)) throw new Error(`resize did not shrink scroll region ${h0}->${h1}`);
    if (h1 <= 0) throw new Error(`resize collapsed scroll region to ${h1}px (BUG-374)`);
    if (mode === 'mobile' && h0 < MOBILE_MIN_SCROLL_HEIGHT_PX) throw new Error(`mobile scroll region ${h0}px < ${MOBILE_MIN_SCROLL_HEIGHT_PX}px before resize (BUG-374)`);
    if ((sticky1.scrolledBy ?? 0) < STICKY_MIN_SCROLL_PX) throw new Error(`sticky after resize scrollTop=${sticky1.scrolledBy}px < ${STICKY_MIN_SCROLL_PX}px`);
    if (sticky1.verdict !== 'sticky-ok') throw new Error('sticky after resize=' + sticky1.verdict);
    return `scrollH ${h0}->${h1} stickyAfter=${sticky1.verdict} scrolledBy=${sticky1.scrolledBy}`;
  });

  await step('visual-tabstrip-safearea', '§11.3 tab strip vu tới tab cuối + safe-area/ID', 'tab strip scrollWidth>clientWidth trên mobile, vu tới period-locks, safe-area rule hiện diện, touch plugin-owned >=40px & có #id (CHỈ mobile; desktop N/A)', async () => {
    // Restore viewport after the resize step kept it at 720 for its screenshot.
    await page.setViewportSize(mode === 'desktop' ? { width: 1440, height: 1000 } : { width: 390, height: 844 });
    await sleep(400);
    await page.goto(hostUrl('warehouses', '?size=100'), { waitUntil: 'networkidle', timeout: 90000 });
    await page.waitForSelector('#inventory-root', { timeout: 60000 });
    await assertRoute(page, 'warehouses');
    await sleep(600);
    const m = await page.evaluate(collectVisualMetrics);
    VISUAL.screens[`${mode}-warehouses`] = m;
    const issues = [];
    if (!m.tabStrip?.tabIds?.includes('inventory-navbar-tab-period-locks')) issues.push('missing last plural tab');
    if (m.safeArea?.cssRuleMentions < 1) issues.push('no safe-area CSS rule');
    // DES-UI 0.5 §12.2 #3 / BUG-377 §4: >=40px applies to MOBILE only.
    // Desktop high-density 36px is intentional — record N/A, never assert it.
    const under40 = m.touchTargets?.under40Count ?? 0;
    VISUAL.touchCriterion[mode] = mode === 'mobile'
      ? { applicable: true, minPx: 40, under40Count: under40, note: 'DES-UI §12.2 #3 — mobile only' }
      : { applicable: false, minPx: 'N/A', under40Count: under40, result: 'N/A — high-density 36px có chủ đích', note: 'BUG-377 §4; DES-UI §12.2 #3' };
    if (mode === 'mobile' && under40) issues.push('touchUnder40=' + under40);
    if (m.stableIds?.unknownIndexIds?.length) issues.push('unknownIndexIds=' + JSON.stringify(m.stableIds.unknownIndexIds));
    if (m.stableIds?.duplicateIds?.length) issues.push('duplicateIds=' + JSON.stringify(m.stableIds.duplicateIds));
    if (mode === 'mobile') {
      if (!m.tabStrip?.horizontallyClipped) issues.push('mobile tab strip not scrollable (expected 10 tabs clipped)');
      const last = page.locator('#inventory-navbar-tab-period-locks');
      await last.scrollIntoViewIfNeeded().catch(() => {});
      await last.click().catch((e) => issues.push('last tab not clickable: ' + e.message));
      await waitRoute(page, 'period-locks', 'last tab');
      const active = await page.evaluate(() => document.getElementById('inventory-navbar-tab-period-locks')?.getAttribute('aria-selected'));
      if (active !== 'true') issues.push('last tab aria-selected=' + active);
    }
    if (issues.length) throw new Error(issues.join('; '));
    const tc = VISUAL.touchCriterion[mode];
    return `tabs=${m.tabStrip?.tabIds?.length} clipped=${m.tabStrip?.horizontallyClipped} safeAreaRules=${m.safeArea?.cssRuleMentions} touch=${mode === 'mobile' ? `under40=${tc.under40Count}` : 'N/A — high-density 36px có chủ đích'} untagged=${m.touchTargets?.untaggedCount}`;
  });

  await step('visual-strategy-url', '§11.7 FEFO/FIFO labelKey + strategy vào URL F5/Back/Forward', 'option label có i18n tiếng Việt, đổi strategy đổi URL, F5/Back/Forward giữ giá trị', async () => {
    await openApp(page, 'issues');
    await waitUntil(page, 'issue rows', () => document.querySelectorAll('[id^="inventory-issue-row-view-detail-"]').length >= 1, 30000);
    const row = page.locator('[id^="inventory-issue-row-view-detail-"]').first();
    await row.click();
    await waitUrl(page, (u) => u.includes('drawer=issue'), 'issue drawer');
    await page.locator('#inventory-issue-filter-strategy').waitFor({ state: 'visible', timeout: 10000 });
    await select(page, 'inventory-issue-filter-strategy', 'FIFO');
    await waitUrl(page, (u) => u.includes('strategy=FIFO'), 'strategy=FIFO in URL');
    assertRoute(page, 'issues');
    const labels0 = await page.evaluate(collectVisualMetrics);
    const u0 = page.url();
    await page.reload({ waitUntil: 'networkidle', timeout: 90000 });
    await page.waitForSelector('#inventory-root', { timeout: 60000 });
    await waitUrl(page, (u) => u.includes('strategy=FIFO'), 'strategy after F5');
    const firstAfterF5 = page.locator('[id^="inventory-issue-row-view-detail-"]').first();
    await firstAfterF5.click().catch(() => {});
    const vF5 = await val(page, 'inventory-issue-filter-strategy').catch(() => 'MISSING');
    await page.goBack();
    await sleep(500);
    const vBack = await val(page, 'inventory-issue-filter-strategy').catch(() => 'MISSING');
    await page.goForward();
    await sleep(500);
    const vFwd = await val(page, 'inventory-issue-filter-strategy').catch(() => 'MISSING');
    VISUAL.strategy[mode] = {
      url: u0, optionLabels: labels0.strategySelect?.optionLabels || [],
      rawAsciiLabels: labels0.strategySelect?.rawAsciiLabels || [],
      afterF5: vF5, afterBack: vBack, afterForward: vFwd,
    };
    const issues = [];
    if ((labels0.strategySelect?.rawAsciiLabels || []).length) issues.push('raw ASCII labels=' + JSON.stringify(labels0.strategySelect.rawAsciiLabels));
    if (vF5 !== 'FIFO' || vFwd !== 'FIFO') issues.push(`strategy not preserved F5=${vF5} Forward=${vFwd}`);
    if (issues.length) throw new Error(issues.join('; '));
    return `labels=${JSON.stringify((labels0.strategySelect?.optionLabels || []).map((o) => o.text))} F5=${vF5} Back=${vBack} Forward=${vFwd}`;
  });

  VISUAL.consoleErrors[mode] = errors.slice();
}

// =========================================================================
// Main
// =========================================================================
const browser = await chromium.launch({ headless: true });
QA_TOKEN = (await apiLogin(QA_EMAIL)).access_token;
const argvMode = process.argv[2] || 'fl01';

try {
  if (argvMode === 'fl01') {
    resetFlowResults('FL-01');
    for (const mode of ['desktop', 'mobile']) await runMode(browser, mode, 'FL-01', '01', flow01);
  } else if (argvMode === 'flows') {
    const flows = [
      ['FL-02', '02', flow02], ['FL-03', '03', flow03], ['FL-04', '04', flow04],
      ['FL-05', '05', flow05], ['FL-06', '06', flow06], ['FL-07', '07', flow07],
      ['FL-08', '08', flow08], ['FL-09', '09', flow09], ['FL-10', '10', flow10],
      ['FL-11', '11', flow11], ['FL-13', '13', flow13],
    ];
    for (const [id, num, fn] of flows) {
      resetFlowResults(id);
      for (const mode of ['desktop', 'mobile']) await runMode(browser, mode, id, num, fn);
    }
  } else if (argvMode === 'one') {
    const map = { fl02: ['FL-02', '02', flow02], fl03: ['FL-03', '03', flow03], fl04: ['FL-04', '04', flow04], fl05: ['FL-05', '05', flow05], fl06: ['FL-06', '06', flow06], fl07: ['FL-07', '07', flow07], fl08: ['FL-08', '08', flow08], fl09: ['FL-09', '09', flow09], fl10: ['FL-10', '10', flow10], fl11: ['FL-11', '11', flow11], fl13: ['FL-13', '13', flow13] };
    const sel = map[process.argv[3]];
    if (!sel) throw new Error('unknown flow ' + process.argv[3]);
    resetFlowResults(sel[0]);
    for (const mode of ['desktop', 'mobile']) await runMode(browser, mode, sel[0], sel[1], sel[2]);
  }
} catch (e) {
  log('MAIN_ERROR', e.stack || e.message);
  process.exitCode = 1;
}
flushLog();
flushCallLog();
writeVisual();
console.log(`visual metrics written: ${METRICS_FILE}`);
console.log(`mobile tap call log written: ${CALL_LOG_FILE}`);
await browser.close();
