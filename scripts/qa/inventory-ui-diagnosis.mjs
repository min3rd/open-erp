#!/usr/bin/env node
/**
 * Sprint 13 inventory — REAL browser diagnosis (Playwright / Chromium).
 *
 * Purpose: independently verify why the Owner judged the Sprint 13 inventory
 * UI "hoàn toàn chưa đạt", without trusting the TR-S13-001 self-Pass (196 images).
 * Read-only diagnosis: does not modify code, TR, items or docs. Only writes:
 *   - evidence screenshots  : docs/sprints/sprint_13_plugin_inventory/08_testing/evidence/diagnosis-2026-12-16/
 *   - measured metrics JSON : .tmp/s13-ui-diagnosis-metrics.json
 *
 * Usage: node scripts/qa/inventory-ui-diagnosis.mjs
 */
import { createRequire } from 'node:module';
import { writeFileSync, mkdirSync, existsSync } from 'node:fs';
import { join } from 'node:path';

const require = createRequire('D:/Projects/open-erp/e2e/package.json');
const { chromium } = require('playwright');

const ORIGIN = 'http://localhost:4200';
const BASE = 'http://localhost:8088';
const EVIDENCE = 'D:/Projects/open-erp/docs/sprints/sprint_13_plugin_inventory/08_testing/evidence/diagnosis-2026-12-16';
const METRICS_FILE = 'D:/Projects/open-erp/.tmp/s13-ui-diagnosis-metrics.json';
const QA_EMAIL = 'qa-s13-inventory@example.com';
const PASSWORD = 'QaS13!2026';

if (!existsSync(EVIDENCE)) mkdirSync(EVIDENCE, { recursive: true });
if (!existsSync('D:/Projects/open-erp/.tmp')) mkdirSync('D:/Projects/open-erp/.tmp', { recursive: true });

const sleep = (ms) => new Promise((r) => setTimeout(r, ms));

async function apiLogin(email) {
  const res = await fetch(`${BASE}/api/v1/auth/login`, {
    method: 'POST',
    headers: { 'Content-Type': 'application/json' },
    body: JSON.stringify({ email, password: PASSWORD }),
  });
  const json = await res.json();
  if (res.status !== 200) throw new Error(`login failed ${email}: ${res.status} ${JSON.stringify(json)}`);
  return json.data;
}

/* ------------------------------------------------------------------ *
 * In-page measurements. This function is serialized by Playwright and
 * MUST NOT close over any Node-side variable.
 * ------------------------------------------------------------------ */
function collectMetrics() {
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
    if (!s) return null;
    return { fontFamily: s.fontFamily, fontSize: s.fontSize, fontWeight: s.fontWeight, lineHeight: s.lineHeight };
  };
  const boxOf = (el) => {
    const s = cs(el);
    if (!s) return null;
    return { padding: s.padding, paddingTop: s.paddingTop, paddingBottom: s.paddingBottom, gap: s.gap, rowGap: s.rowGap, columnGap: s.columnGap };
  };
  const bgOf = (el) => (cs(el) ? cs(el).backgroundColor : null);
  const brOf = (el) => (cs(el) ? cs(el).borderRadius : null);
  const idOf = (el) => (el ? (el.id || el.getAttribute('data-testid') || '') : '');

  // Wrapped-to-multiple-lines detection using Range over each text node.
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

  /* ---- viewport & overflow ---- */
  out.viewport = {
    innerWidth: window.innerWidth,
    innerHeight: window.innerHeight,
    outerWidth: window.outerWidth,
    devicePixelRatio: window.devicePixelRatio,
    visualViewportWidth: window.visualViewport ? Math.round(window.visualViewport.width) : null,
    visualViewportHeight: window.visualViewport ? Math.round(window.visualViewport.height) : null,
    screenWidth: window.screen ? window.screen.width : null,
    docScrollWidth: document.documentElement.scrollWidth,
    docScrollHeight: document.documentElement.scrollHeight,
    horizOverflowPx: document.documentElement.scrollWidth - window.innerWidth,
    viewportMeta: (document.querySelector('meta[name="viewport"]') || {}).content || null,
    documentTitle: document.title,
  };

  /* ---- fonts ---- */
  out.fonts = {
    body: fontOf(document.body),
    title: fontOf(firstVisible('h1,h2,h3,[id$="-title"],[class*="page-title"],[class*="screen-title"]')),
    input: fontOf(firstVisible('input,select,textarea')),
    button: fontOf(firstVisible('button')),
    th: fontOf(firstVisible('th')),
    td: fontOf(firstVisible('td')),
  };

  /* ---- border radius ---- */
  out.borderRadius = {
    input: brOf(firstVisible('input,select,textarea')),
    button: brOf(firstVisible('button')),
    badge: brOf(firstVisible('[class*="badge"],[class*="status"],[id*="badge"],[id*="status"]')),
    table: brOf(firstVisible('table')),
  };

  /* ---- spacing (toolbar / filter / table) ---- */
  out.spacing = {
    toolbar: boxOf(firstVisible('[class*="toolbar"],[id*="toolbar"]')),
    filter: boxOf(firstVisible('[class*="filter"],[id*="filter"]')),
    table: boxOf(firstVisible('table')),
    tableWrap: boxOf(firstVisible('[class*="table-wrap"],[id*="table-wrap"],[class*="table-container"],[id*="table-container"]')),
  };

  /* ---- backgrounds ---- */
  out.backgrounds = {
    body: bgOf(document.body),
    sidebar: bgOf(firstVisible('aside,[id*="sidebar"],[class*="sidebar"]')),
    content: bgOf(firstVisible('main,[id*="content"],[class*="content"],[class*="workspace"]')),
    tableHeader: bgOf(firstVisible('thead th,thead')),
    table: bgOf(firstVisible('table')),
  };

  /* ---- table structure ---- */
  const table = firstVisible('table');
  const headers = table ? [...table.querySelectorAll('thead th')].filter(visible) : [];
  const firstRowCells = table && table.querySelector('tbody tr') ? [...table.querySelector('tbody tr').children] : [];
  if (table) {
    const tRect = rect(table);
    // find nearest scrollable ancestor
    let sc = table.parentElement, scrollContainer = null;
    while (sc && sc !== document.body) {
      const s = getComputedStyle(sc);
      if ((/(auto|scroll)/.test(s.overflowY) || /(auto|scroll)/.test(s.overflow)) && sc.scrollHeight > sc.clientHeight + 4) {
        scrollContainer = sc;
        break;
      }
      sc = sc.parentElement;
    }
    out.table = {
      present: true,
      columnCount: headers.length || firstRowCells.length,
      rowCount: table.querySelectorAll('tbody tr').length,
      rect: tRect,
      bottomGapPx: out.viewport.innerHeight - tRect.bottom,
      heightRatioOfViewport: Math.round((tRect.h / out.viewport.innerHeight) * 1000) / 1000,
      scrollContainer: scrollContainer ? { tag: scrollContainer.tagName, id: scrollContainer.id, cls: String(scrollContainer.className).slice(0, 120), clientHeight: scrollContainer.clientHeight, scrollHeight: scrollContainer.scrollHeight } : null,
      contentWidthClippedPx: scrollContainer ? table.scrollWidth - scrollContainer.clientWidth : Math.max(0, table.scrollWidth - window.innerWidth),
      headers: headers.map((h) => ({ id: idOf(h), text: (h.innerText || '').trim().slice(0, 50), w: Math.round(h.getBoundingClientRect().width), wrapped: isWrapped(h) })),
      wrappedCellCount: [...table.querySelectorAll('tbody td')].filter(isWrapped).length,
      sampleWrappedCells: [...table.querySelectorAll('tbody td')].filter(isWrapped).slice(0, 6).map((c) => ({ id: idOf(c), text: (c.innerText || '').trim().slice(0, 40) })),
    };
  } else {
    out.table = { present: false };
  }

  /* ---- tabs ---- */
  const tabEls = [...document.querySelectorAll('[role="tab"],[class*="tab"],[id*="tab"]')].filter(visible);
  const tabStrip = tabEls.length ? tabEls[0].parentElement : null;
  out.tabs = {
    count: tabEls.length,
    stripRect: rect(tabStrip),
    stripScrollWidth: tabStrip ? tabStrip.scrollWidth : null,
    stripClientWidth: tabStrip ? tabStrip.clientWidth : null,
    horizontallyClipped: tabStrip ? tabStrip.scrollWidth - tabStrip.clientWidth > 2 : false,
    labels: tabEls.slice(0, 20).map((t) => ({ id: idOf(t), text: (t.innerText || '').trim().slice(0, 40) })),
  };

  /* ---- sidebar ---- */
  const sidebar = firstVisible('aside,[id*="sidebar"],[class*="sidebar"]');
  const sideRect = rect(sidebar);
  out.sidebar = {
    present: !!sidebar,
    rect: sideRect,
    widthRatioOfViewport: sideRect ? Math.round((sideRect.w / window.innerWidth) * 1000) / 1000 : null,
    expanded: sideRect ? sideRect.w / window.innerWidth > 0.25 : false,
    id: idOf(sidebar),
  };

  /* ---- touch targets (relevant on mobile) ---- */
  const candidates = [...document.querySelectorAll('button,a[href],input,select,textarea,label,[role="button"],[role="tab"],[role="checkbox"],[role="menuitem"]')].filter(visible);
  const small = [];
  for (const el of candidates) {
    const r = el.getBoundingClientRect();
    if (r.width < 40 || r.height < 40) {
      small.push({ id: idOf(el), tag: el.tagName, w: Math.round(r.width), h: Math.round(r.height), text: (el.innerText || el.getAttribute('aria-label') || '').trim().slice(0, 30) });
    }
  }
  out.touchTargets = { visibleInteractiveCount: candidates.length, under40Count: small.length, under40: small.slice(0, 60) };

  /* ---- safe-area ---- */
  let safeAreaCssHits = 0;
  try {
    for (const sheet of document.styleSheets) {
      for (const rule of sheet.cssRules || []) {
        if ((rule.cssText || '').includes('safe-area-inset-bottom')) safeAreaCssHits += 1;
      }
    }
  } catch (e) { /* cross-origin stylesheet */ }
  const bottomBars = [...document.querySelectorAll('[class*="footer"],[id*="footer"],[class*="bottom"],[id*="bottom"],nav')].filter(visible);
  out.safeArea = {
    cssRuleMentions: safeAreaCssHits,
    bottomBarPaddingBottom: bottomBars.slice(0, 5).map((b) => ({ id: idOf(b), paddingBottom: getComputedStyle(b).paddingBottom })),
  };

  /* ---- text / i18n / emoji ---- */
  const txt = document.body.innerText || '';
  const rawKeys = [...new Set((txt.match(/\b[A-Z][A-Z0-9_]{3,}\b/g) || []))].slice(0, 25);
  const emoji = [...new Set((txt.match(/[\u{1F300}-\u{1FAFF}\u{2600}-\u{27BF}\u{FE0F}]/gu) || []))].slice(0, 25);
  out.text = {
    sample: txt.slice(0, 900),
    length: txt.length,
    hasVietnameseDiacritics: /[\u00C0-\u024F\u0300-\u036F]/.test(txt),
    rawKeySamples: rawKeys,
    emojiSamples: emoji,
  };

  return out;
}

/* ------------------------------------------------------------------ *
 * Sticky table: scroll the inner container and compare header/footer
 * bounding rects before vs after.
 * ------------------------------------------------------------------ */
function stickyProbe() {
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
  const table = [...document.querySelectorAll('table')].find(visible);
  if (!table) return { supported: false, reason: 'no visible table' };
  let sc = table.parentElement, container = null;
  while (sc && sc !== document.body) {
    const s = getComputedStyle(sc);
    if ((/(auto|scroll)/.test(s.overflowY) || /(auto|scroll)/.test(s.overflow)) && sc.scrollHeight > sc.clientHeight + 4) { container = sc; break; }
    sc = sc.parentElement;
  }
  const head = table.querySelector('thead');
  const foot = table.querySelector('tfoot') || [...document.querySelectorAll('[id*="footer"],[class*="footer"]')].find(visible);
  const before = { head: rectOf(head), foot: rectOf(foot), scrollTop: container ? container.scrollTop : window.scrollY };
  if (container) container.scrollTop = Math.min(container.scrollTop + 220, container.scrollHeight - container.clientHeight);
  else window.scrollBy(0, 220);
  const after = { head: rectOf(head), foot: rectOf(foot), scrollTop: container ? container.scrollTop : window.scrollY };
  if (container) container.scrollTop = before.scrollTop;
  else window.scrollBy(0, -220);
  const scrolled = after.scrollTop - before.scrollTop;
  let verdict;
  if (!after.head || !before.head) verdict = 'no-header';
  else if (scrolled === 0) verdict = 'inconclusive-no-scroll-region';
  else verdict = Math.abs(after.head.top - before.head.top) <= 2 ? 'header-sticky' : 'header-scrolls-away';
  return {
    supported: true,
    scrollContainer: container ? { tag: container.tagName, id: container.id, cls: String(container.className).slice(0, 100) } : 'window/document',
    scrolledBy: scrolled,
    before,
    after,
    headDeltaTop: before.head && after.head ? after.head.top - before.head.top : null,
    footDeltaTop: before.foot && after.foot ? after.foot.top - before.foot.top : null,
    verdict,
  };
}

/* ------------------------------------------------------------------ *
 * Route-state probe: does a direct URL load show the screen named in
 * the URL, and is that state preserved after F5?
 * ------------------------------------------------------------------ */
function routeStateSnapshot() {
  const tabs = [...document.querySelectorAll('[id^="inventory-navbar-tab-"]')];
  const active = tabs.filter((t) => {
    const a = t.getAttribute('aria-selected');
    const c = String(t.className || '');
    return a === 'true' || /active|selected|border-primary/i.test(c);
  }).map((t) => ({ id: t.id, text: (t.innerText || '').trim() }));
  const headings = [...document.querySelectorAll('h1,h2,h3,[id$="-title"],[class*="screen-title"]')]
    .filter((e) => { const r = e.getBoundingClientRect(); return r.width > 0 && r.height > 0 && (e.innerText || '').trim(); })
    .slice(0, 8).map((e) => ({ id: e.id, text: (e.innerText || '').trim().slice(0, 60) }));
  const table = [...document.querySelectorAll('table')].find((e) => e.getBoundingClientRect().width > 0);
  const headers = table ? [...table.querySelectorAll('thead th')].slice(0, 12).map((h) => (h.innerText || '').trim()) : [];
  return { url: location.href, activeTabs: active, headings, firstTableHeaders: headers, bodyTop: (document.body.innerText || '').slice(0, 300) };
}

/* ------------------------------------------------------------------ *
 * Targets. Routes are the Core host URL: /settings/apps/<key>/<plugin route>
 * ------------------------------------------------------------------ */
const INV = '/settings/apps/inventory/apps/inventory';
const targets = [
  { key: 'inventory-warehouse-desktop', group: 'inventory', mode: 'desktop', route: `${INV}/warehouse`, file: 'inventory-warehouse-desktop.png', extraFile: 'compare-current-warehouse-desktop.png' },
  { key: 'inventory-warehouse-mobile', group: 'inventory', mode: 'mobile', route: `${INV}/warehouse`, file: 'inventory-warehouse-mobile.png' },
  { key: 'inventory-stock-desktop', group: 'inventory', mode: 'desktop', route: `${INV}/stock`, file: 'inventory-stock-desktop.png' },
  { key: 'inventory-stock-mobile', group: 'inventory', mode: 'mobile', route: `${INV}/stock`, file: 'inventory-stock-mobile.png' },
  // The REAL active warehouse route (plural). /warehouse silently falls back to stock.
  { key: 'inventory-warehouses-real-desktop', group: 'inventory-real-route', mode: 'desktop', route: `${INV}/warehouses`, file: 'inventory-warehouses-real-desktop.png' },
  { key: 'inventory-warehouses-real-mobile', group: 'inventory-real-route', mode: 'mobile', route: `${INV}/warehouses`, file: 'inventory-warehouses-real-mobile.png' },
  { key: 'catalog-desktop', group: 'comparison', sprint: 'S05', mode: 'desktop', route: '/settings/apps/catalog/apps/catalog', file: 'comparison-catalog-desktop.png', historical: 'D:/Projects/open-erp/docs/sprints/sprint_05_catalog_plugin/08_testing/evidence/screenshots/desktop-catalog-1400px.png' },
  { key: 'catalog-mobile', group: 'comparison', sprint: 'S05', mode: 'mobile', route: '/settings/apps/catalog/apps/catalog', file: 'comparison-catalog-mobile.png', historical: 'D:/Projects/open-erp/docs/sprints/sprint_05_catalog_plugin/08_testing/evidence/mobile-plugin-390x844.png' },
  { key: 'employee-desktop', group: 'comparison', sprint: 'S07', mode: 'desktop', route: '/settings/apps/employee/apps/employee', file: 'comparison-employee-desktop.png', historical: 'D:/Projects/open-erp/docs/sprints/sprint_07_plugin_employee/08_testing/evidence/s07_qa/desktop_list.png' },
  { key: 'employee-mobile', group: 'comparison', sprint: 'S07', mode: 'mobile', route: '/settings/apps/employee/apps/employee', file: 'comparison-employee-mobile.png', historical: 'D:/Projects/open-erp/docs/sprints/sprint_07_plugin_employee/08_testing/evidence/s07_qa_full/admin_approval_flow_mobile.png' },
  { key: 'office-desktop', group: 'comparison', sprint: 'S12', mode: 'desktop', route: '/settings/apps/office/apps/office', file: 'comparison-office-desktop.png', historical: 'D:/Projects/open-erp/docs/sprints/sprint_12_office_webapp/08_testing/evidence/excel-365-home-desktop.png' },
  { key: 'office-mobile', group: 'comparison', sprint: 'S12', mode: 'mobile', route: '/settings/apps/office/apps/office', file: 'comparison-office-mobile.png', historical: 'D:/Projects/open-erp/docs/sprints/sprint_12_office_webapp/08_testing/evidence/excel-365-mobile.png' },
  // Live Core-host screens (accepted UI, plugin not required) for a real runtime comparison.
  { key: 'core-roles-desktop', group: 'comparison-core-live', sprint: 'S02', mode: 'desktop', route: '/settings/roles', file: 'comparison-core-roles-desktop.png' },
  { key: 'core-roles-mobile', group: 'comparison-core-live', sprint: 'S02', mode: 'mobile', route: '/settings/roles', file: 'comparison-core-roles-mobile.png' },
  { key: 'core-plugins-desktop', group: 'comparison-core-live', sprint: 'S03', mode: 'desktop', route: '/settings/plugins', file: 'comparison-core-plugins-desktop.png' },
  { key: 'core-plugins-mobile', group: 'comparison-core-live', sprint: 'S03', mode: 'mobile', route: '/settings/plugins', file: 'comparison-core-plugins-mobile.png' },
];

function pngSize(p) {
  try {
    const fs = require('node:fs');
    const b = fs.readFileSync(p);
    return { w: b.readUInt32BE(16), h: b.readUInt32BE(20), path: p };
  } catch (e) { return { path: p, error: e.message }; }
}

async function capture(browser, login, target) {
  const ctx = await browser.newContext({
    viewport: target.mode === 'desktop' ? { width: 1440, height: 1000 } : { width: 390, height: 844 },
    isMobile: target.mode === 'mobile',
    hasTouch: target.mode === 'mobile',
    deviceScaleFactor: 1,
  });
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

  let navStatus = null, navError = null;
  try {
    const resp = await page.goto(ORIGIN + target.route, { waitUntil: 'networkidle', timeout: 90000 });
    navStatus = resp ? resp.status() : null;
  } catch (e) { navError = e.message; }
  await sleep(1800);

  let metrics = null, sticky = null;
  try { metrics = await page.evaluate(collectMetrics); } catch (e) { errors.push(`metrics: ${e.message}`); }
  try { sticky = await page.evaluate(stickyProbe); } catch (e) { errors.push(`sticky: ${e.message}`); }

  const shot = join(EVIDENCE, target.file);
  try { await page.screenshot({ path: shot, fullPage: false }); } catch (e) { errors.push(`screenshot: ${e.message}`); }
  if (target.extraFile) {
    try { await page.screenshot({ path: join(EVIDENCE, target.extraFile), fullPage: false }); } catch (e) { errors.push(`screenshot-extra: ${e.message}`); }
  }

  const result = {
    key: target.key,
    group: target.group,
    sprint: target.sprint || null,
    mode: target.mode,
    routeRequested: target.route,
    urlFinal: page.url(),
    navStatus,
    navError,
    screenshot: shot,
    extraScreenshot: target.extraFile ? join(EVIDENCE, target.extraFile) : null,
    historicalReference: target.historical ? pngSize(target.historical) : null,
    renderedOnExpectedRoute: page.url().includes(target.route),
    rootPresent: metrics ? await page.locator('#inventory-root').count().catch(() => 0) : 0,
    metrics,
    sticky,
    consoleErrors: errors,
    consoleErrorCount: errors.length,
  };
  await ctx.close();
  console.log(`[${target.key}] url=${result.urlFinal} nav=${navStatus} overflow=${metrics?.viewport?.horizOverflowPx} consoleErrors=${errors.length} sticky=${sticky?.verdict || 'n/a'}`);
  return result;
}

async function routeProbe(browser, login) {
  const results = [];
  const ctx = await browser.newContext({ viewport: { width: 1440, height: 1000 }, deviceScaleFactor: 1 });
  await ctx.addInitScript(({ token, sessionId, refreshToken, user }) => {
    localStorage.setItem('openerp_token', token);
    localStorage.setItem('openerp_session_id', sessionId);
    localStorage.setItem('openerp_refresh_token', refreshToken);
    localStorage.setItem('openerp_user', JSON.stringify(user));
    localStorage.setItem('openerp_lang', 'vi');
  }, { token: login.access_token, sessionId: login.session_id, refreshToken: login.refresh_token, user: login.user });
  const page = await ctx.newPage();
  for (const route of ['warehouse', 'stock']) {
    const url = `${ORIGIN}${INV}/${route}`;
    try {
      await page.goto(url, { waitUntil: 'networkidle', timeout: 90000 });
      await sleep(1600);
      const direct = await page.evaluate(routeStateSnapshot);
      if (route === 'warehouse') {
        await page.screenshot({ path: join(EVIDENCE, 'route-warehouse-direct-load-desktop.png'), fullPage: false });
        const tab = page.locator('#inventory-navbar-tab-warehouses');
        if (await tab.count()) {
          await tab.click();
          await sleep(1200);
        }
        const afterClick = await page.evaluate(routeStateSnapshot);
        await page.screenshot({ path: join(EVIDENCE, 'route-warehouse-after-tab-click-desktop.png'), fullPage: false });
        await page.reload({ waitUntil: 'networkidle', timeout: 90000 });
        await sleep(1600);
        const afterF5 = await page.evaluate(routeStateSnapshot);
        await page.screenshot({ path: join(EVIDENCE, 'route-warehouse-after-f5-desktop.png'), fullPage: false });
        results.push({ route, direct, afterClick, afterF5 });
      } else {
        results.push({ route, direct });
      }
    } catch (e) {
      results.push({ route, error: e.message });
    }
  }
  await ctx.close();
  console.log('routeProbe done: ' + JSON.stringify(results.map((r) => ({ route: r.route, directHeadings: r.direct?.headings, afterF5Headings: r.afterF5?.headings }))));
  return results;
}

(async () => {
  const metricsDoc = {
    diagnosis: 'sprint-13 inventory UI — independent browser diagnosis',
    generatedAt: new Date().toISOString(),
    baseline: { head: 'f5bbe582d7072e052ab9459ab25c9b02f4bd2d04', branch: 'feat/sprint-13-plugin-inventory' },
    environment: { web: ORIGIN, backend: BASE, db: 'openerp_qa_s13 (PostgreSQL, real)', redis: 'localhost:6379 (real)', qaAccount: QA_EMAIL },
    oldTrImage: pngSize('D:/Projects/open-erp/docs/sprints/sprint_13_plugin_inventory/08_testing/evidence/rework-2026-12-15/FL-01-step-01-mo-danh-muc-kho-desktop.png'),
    note: 'Comparison screenshots are LIVE captures from the running host where declared; where a plugin is not installed in the QA tenant the live capture shows that state, and the historicalReference field points to an image taken in a different sprint (clearly labelled, NOT presented as current runtime). comparison-core-live entries are real live Core-host screens.',
    screens: [],
    routeStateProbe: [],
    loginError: null,
  };
  let browser = null;
  try {
    const login = await apiLogin(QA_EMAIL);
    browser = await chromium.launch({ headless: true });
    for (const t of targets) {
      try { metricsDoc.screens.push(await capture(browser, login, t)); }
      catch (e) {
        console.log(`[${t.key}] CAPTURE FAILED: ${e.message}`);
        metricsDoc.screens.push({ key: t.key, group: t.group, mode: t.mode, routeRequested: t.route, captureError: e.message });
      }
    }
    metricsDoc.routeStateProbe = await routeProbe(browser, login);
  } catch (e) {
    metricsDoc.loginError = e.message;
    console.log('FATAL: ' + e.message);
  } finally {
    if (browser) await browser.close().catch(() => {});
    writeFileSync(METRICS_FILE, JSON.stringify(metricsDoc, null, 2) + '\n');
    console.log('WROTE ' + METRICS_FILE);
  }
})();
