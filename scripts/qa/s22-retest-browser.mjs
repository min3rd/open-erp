#!/usr/bin/env node
/**
 * Sprint 22 QA retest (TR-S22-001 1.1) — Playwright Chromium Desktop 1440x1000
 * + Mobile 390x844 verification for fixed BUG-689, 698..703 and UI regression
 * flows (module admin, deep links, inventory URLs, 10 module UIs, public form,
 * outbox/workflow instance, i18n/theme via stable IDs). No product code edits.
 */
import { execFileSync } from 'node:child_process';
import { createRequire } from 'node:module';
import { existsSync, mkdirSync, readFileSync, writeFileSync, appendFileSync } from 'node:fs';
import { join } from 'node:path';

const require = createRequire('D:/Projects/open-erp/e2e/package.json');
const { chromium } = require('playwright');

const ROOT = 'D:/Projects/open-erp';
const ORIGIN = 'http://localhost:4200';
const API = 'http://localhost:8090';
const EVID = join(ROOT, 'docs/sprints/sprint_22_modular_monolith/08_testing/evidence/s22-qa-2026-12-17/retest');
if (!existsSync(EVID)) mkdirSync(EVID, { recursive: true });
const LOG = join(EVID, 'qa-retest-browser.log');
writeFileSync(LOG, '');
let token = '';
const creds = JSON.parse(readFileSync(join(ROOT, '.tmp/qa-s22-creds.json'), 'utf8'));
const state = JSON.parse(readFileSync(join(ROOT, '.tmp/qa-s22-state.json'), 'utf8'));
const seed = state.seed || state;
const QA_EMAIL = creds.email;
const QA_PASSWORD = creds.password;

async function refreshToken() {
  const res = await fetch(`${API}/api/v1/auth/login`, {
    method: 'POST',
    headers: { 'Content-Type': 'application/json' },
    body: JSON.stringify({ email: QA_EMAIL, password: QA_PASSWORD }),
  });
  const json = await res.json().catch(() => null);
  if (res.status !== 200 || !json?.data?.access_token) throw new Error(`token refresh failed: ${res.status}`);
  token = json.data.access_token;
  writeFileSync(join(ROOT, '.tmp/qa-s22-token.txt'), token);
  log(`TOKEN_REFRESHED status=200 expires_in=${json.data.expires_in}`);
}

const sleep = (ms) => new Promise((r) => setTimeout(r, ms));
const steps = [];
const evidence = [];

function log(line) {
  console.log(line);
  appendFileSync(LOG, line + '\n');
}
function assert(cond, msg) { if (!cond) throw new Error(msg); }
function psql(sql) {
  return execFileSync('docker', ['exec', 'openerp-postgres-primary', 'psql', '-U', 'openerp', '-d', 'openerp_qa_s22', '-Atc', sql], { encoding: 'utf8' }).trim();
}
async function api(path, { method = 'GET', body, auth = true, headers = {} } = {}) {
  const h = { ...headers };
  if (auth) h.Authorization = `Bearer ${token}`;
  if (body !== undefined) h['Content-Type'] = 'application/json';
  const res = await fetch(`${API}${path}`, { method, headers: h, body: body === undefined ? undefined : JSON.stringify(body) });
  const text = await res.text();
  let json = null;
  try { json = text ? JSON.parse(text) : null; } catch { /* non json */ }
  return { status: res.status, json, text };
}
async function step(id, flow, desc, fn) {
  const started = Date.now();
  try {
    const detail = await fn();
    const entry = { id, flow, desc, result: 'Pass', detail: detail ?? null, ms: Date.now() - started };
    steps.push(entry);
    log(`PASS ${id} ${desc}${detail !== undefined ? ' :: ' + JSON.stringify(detail) : ''}`);
    return detail;
  } catch (e) {
    const entry = { id, flow, desc, result: 'Fail', error: String(e && e.message || e), ms: Date.now() - started };
    steps.push(entry);
    log(`FAIL ${id} ${desc} :: ${entry.error}`);
    return null;
  }
}
async function snap(page, name, caption) {
  const file = join(EVID, `${name}.png`);
  await page.screenshot({ path: file, fullPage: false });
  const rel = `evidence/s22-qa-2026-12-17/retest/${name}.png`;
  evidence.push({ name, file: rel, caption });
  return rel;
}

function newBucket() {
  return {
    consoleErrors: [], appConsoleErrors: [], consoleNetworkLogs: [], pageErrors: [], failedRequests: [],
    pluginRuntimeRequests: [], moduleBundles: [], moduleBundleStatus: [], apiCalls: [],
  };
}
function attach(page, bucket) {
  page.on('console', (msg) => {
    if (msg.type() !== 'error') return;
    const text = msg.text();
    const entry = { text, location: msg.location() };
    bucket.consoleErrors.push(entry);
    if (/^Failed to load resource:/i.test(text)) bucket.consoleNetworkLogs.push(entry);
    else bucket.appConsoleErrors.push(entry);
  });
  page.on('pageerror', (err) => bucket.pageErrors.push(String(err && err.stack || err)));
  page.on('requestfailed', (req) => {
    const u = req.url();
    if (u.startsWith(ORIGIN) || u.startsWith(API)) bucket.failedRequests.push({ url: u, error: req.failure()?.errorText || 'failed' });
  });
  page.on('request', (req) => {
    const u = req.url();
    if (u.includes('/api/v1/plugins/') || u.includes('plugin_token')) bucket.pluginRuntimeRequests.push(u);
    if (u.includes('/modules/') && new URL(u).pathname.endsWith('/main.js')) bucket.moduleBundles.push(u);
  });
  page.on('response', (res) => {
    const u = res.url();
    if (u.includes('/modules/') && new URL(u).pathname.endsWith('/main.js')) {
      bucket.moduleBundleStatus.push({ url: u, status: res.status() });
    }
    if (u.startsWith(ORIGIN + '/api/') || u.startsWith(API + '/api/')) {
      const path = u.replace(ORIGIN, '').replace(API, '');
      bucket.apiCalls.push({ method: res.request().method(), path, status: res.status() });
    }
  });
}

async function newCtx(browser, mode) {
  if (mode === 'mobile') {
    return browser.newContext({ viewport: { width: 390, height: 844 }, isMobile: true, hasTouch: true, deviceScaleFactor: 3, locale: 'vi-VN' });
  }
  return browser.newContext({ viewport: { width: 1440, height: 1000 }, locale: 'vi-VN' });
}
async function loginUI(page) {
  await page.goto(`${ORIGIN}/login`, { waitUntil: 'domcontentloaded' });
  await page.waitForSelector('#auth-login-email', { timeout: 30000 });
  await page.fill('#auth-login-email', QA_EMAIL);
  await page.fill('#auth-login-password', QA_PASSWORD);
  await page.click('#auth-login-submit');
  await page.waitForURL((u) => !u.pathname.startsWith('/login'), { timeout: 30000 });
  await page.waitForLoadState('networkidle', { timeout: 8000 }).catch(() => {});
}
async function overflow(page) {
  return page.evaluate(() => ({
    innerWidth: window.innerWidth,
    docScrollWidth: document.documentElement.scrollWidth,
    bodyScrollWidth: document.body.scrollWidth,
    overflowPx: Math.max(document.documentElement.scrollWidth - window.innerWidth, 0),
  }));
}
async function touchStats(page) {
  return page.evaluate(() => {
    const main = document.querySelector('main') || document.body;
    const nodes = [...main.querySelectorAll('button, select, a, [role="tab"]')].filter((el) => {
      const r = el.getBoundingClientRect();
      const s = getComputedStyle(el);
      return r.width > 0 && r.height > 0 && s.visibility !== 'hidden' && s.display !== 'none';
    });
    const items = nodes.map((el) => {
      const r = el.getBoundingClientRect();
      return { id: el.id || null, tag: el.tagName.toLowerCase(), w: Math.round(r.width), h: Math.round(r.height), text: (el.textContent || el.getAttribute('aria-label') || '').trim().replace(/\s+/g, ' ').slice(0, 50) };
    });
    const under = items.filter((x) => x.w < 40 || x.h < 40);
    return { total: items.length, under40Count: under.length, under40: under.slice(0, 20) };
  });
}
async function idAudit(page, rootSelector) {
  return page.evaluate((sel) => {
    const root = document.querySelector(sel) || document.querySelector('main') || document.body;
    const visible = (el) => {
      const r = el.getBoundingClientRect();
      const s = getComputedStyle(el);
      return r.width > 0 && r.height > 0 && s.visibility !== 'hidden' && s.display !== 'none';
    };
    const nodes = [...root.querySelectorAll('button, select, input, a, [role="tab"], [role="button"]')].filter(visible);
    const buttons = nodes.filter((el) => el.tagName.toLowerCase() === 'button');
    const missing = nodes.filter((el) => !el.id).map((el) => ({ tag: el.tagName.toLowerCase(), text: (el.textContent || el.getAttribute('aria-label') || '').trim().replace(/\s+/g, ' ').slice(0, 40) }));
    const missingButtons = buttons.filter((el) => !el.id).map((el) => ({ text: (el.textContent || el.getAttribute('aria-label') || '').trim().replace(/\s+/g, ' ').slice(0, 40) }));
    const ids = nodes.map((el) => el.id).filter(Boolean);
    const dupes = ids.filter((v, i, a) => a.indexOf(v) !== i);
    return { total: nodes.length, buttonTotal: buttons.length, missingCount: missing.length, missingButtonsCount: missingButtons.length, missing: missing.slice(0, 30), missingButtons: missingButtons.slice(0, 30), duplicateIds: [...new Set(dupes)] };
  }, rootSelector);
}
async function duplicateIds(page) {
  return page.evaluate(() => {
    const all = [...document.querySelectorAll('[id]')].map((el) => el.id);
    const seen = new Set();
    const dup = new Set();
    for (const id of all) { if (seen.has(id)) dup.add(id); else seen.add(id); }
    return { totalIds: all.length, duplicates: [...dup] };
  });
}

async function ensureInventoryActive() {
  try {
    const tm = await api('/api/v1/tenant/modules');
    const inv = (tm.json?.data?.items || []).find((m) => m.module_key === 'inventory');
    if (inv && inv.status !== 'ACTIVE') {
      const r = await api('/api/v1/tenant/modules/inventory', { method: 'PUT', body: { status: 'ACTIVE', expected_version: inv.row_version } });
      log(`CLEANUP inventory re-enable status=${r.status} code=${r.json?.code}`);
    }
  } catch (e) { log('CLEANUP_FAIL ' + (e?.message || e)); }
}

const result = { steps, evidence, buckets: {} };
let browser;
try {
  await refreshToken();
  browser = await chromium.launch({ headless: true });
  const MODULES = [
    { key: 'catalog', root: '#catalog-admin-screen' },
    { key: 'org-structure', root: 'app-org-structure' },
    { key: 'employee', root: '#employee-screen-root' },
    { key: 'form', root: 'op-form-app' },
    { key: 'workflow', root: 'op-workflow-app' },
    { key: 'attendance', root: 'op-attendance-app' },
    { key: 'document-template', root: '#doctpl-app-root' },
    { key: 'in-app-notification', root: 'op-in-app-notification-app' },
    { key: 'office-webapp', root: 'op-office-webapp-app' },
    { key: 'inventory', root: 'op-inventory-app' },
  ];

  // ==================== Desktop main context ====================
  const ctxD = await newCtx(browser, 'desktop');
  await ctxD.grantPermissions(['clipboard-read', 'clipboard-write'], { origin: ORIGIN }).catch(() => {});
  const pD = await ctxD.newPage();
  pD.setDefaultTimeout(15000);
  const bD = newBucket();
  attach(pD, bD);

  await step('F02-01', 'F-02', 'Login page renders stable IDs', async () => {
    await pD.goto(`${ORIGIN}/login`, { waitUntil: 'domcontentloaded' });
    await pD.waitForSelector('#auth-login-form', { timeout: 30000 });
    assert(await pD.locator('#auth-login-email').count() === 1, 'missing #auth-login-email');
    assert(await pD.locator('#auth-login-password').count() === 1, 'missing #auth-login-password');
    assert(await pD.locator('#auth-login-submit').count() === 1, 'missing #auth-login-submit');
    await snap(pD, 'retest-f02-login-desktop', 'F-02 — Trang đăng nhập Desktop (TR 1.1 retest)');
    return { url: pD.url() };
  });
  await step('F02-02', 'F-02', 'Login TENANT_ADMIN lands on dashboard', async () => {
    await pD.fill('#auth-login-email', QA_EMAIL);
    await pD.fill('#auth-login-password', QA_PASSWORD);
    await pD.click('#auth-login-submit');
    await pD.waitForURL((u) => !u.pathname.startsWith('/login'), { timeout: 30000 });
    await pD.waitForLoadState('networkidle', { timeout: 8000 }).catch(() => {});
    await pD.waitForTimeout(1200);
    assert(new URL(pD.url()).pathname === '/dashboard', `expected /dashboard got ${pD.url()}`);
    const text = await pD.locator('body').innerText();
    assert(text.includes('QA S22 Demo'), 'tenant name missing on dashboard');
    assert(await pD.locator('#core-topbar').count() === 1, 'missing #core-topbar');
    await snap(pD, 'retest-f02-dashboard-desktop', 'F-02 — Dashboard sau đăng nhập Desktop (TR 1.1 retest)');
    return { url: pD.url(), hasTenant: true };
  });

  await step('F03-01', 'F-03', 'Module admin list 10 modules i18n + data-view URL state + context menu/Escape (regression)', async () => {
    await pD.goto(`${ORIGIN}/settings/modules`, { waitUntil: 'domcontentloaded' });
    await pD.waitForSelector('tr[id^="module-admin-row-"]', { timeout: 30000 });
    await pD.waitForTimeout(800);
    const keys = await pD.locator('tr[id^="module-admin-row-"]').evaluateAll((els) => els.map((e) => e.id.replace('module-admin-row-', '')));
    assert(keys.length === 10, `expected 10 module rows got ${keys.length}`);
    const body = await pD.locator('#module-admin-screen').innerText();
    assert(!/MODULE_[A-Z_]+|PLUGIN_[A-Z_]+/.test(body), 'raw i18n key visible in module admin list');
    await snap(pD, 'retest-f03-module-admin-list-desktop', 'F-03 — Danh sách 10 phân hệ Desktop (TR 1.1 retest)');
    // search q sync URL
    await pD.fill('#module-admin-search', 'inventory');
    await pD.waitForTimeout(800);
    assert(new URL(pD.url()).searchParams.get('q') === 'inventory', `q not in URL: ${pD.url()}`);
    assert(await pD.locator('tr[id^="module-admin-row-"]').count() === 1, 'search filter expected 1 row');
    await pD.fill('#module-admin-search', '');
    await pD.waitForTimeout(800);
    assert(await pD.locator('tr[id^="module-admin-row-"]').count() === 10, 'rows not restored after clearing search');
    // sort header
    await pD.click('#module-admin-table-col-module');
    await pD.waitForTimeout(500);
    assert((new URL(pD.url()).searchParams.get('sort') || '').startsWith('module:'), `sort not in URL: ${pD.url()}`);
    await pD.goto(`${ORIGIN}/settings/modules`, { waitUntil: 'domcontentloaded' });
    await pD.waitForSelector('tr[id^="module-admin-row-"]', { timeout: 30000 });
    await pD.waitForTimeout(700);
    // context menu + detail drawer + Escape
    await pD.locator('#module-admin-row-catalog').click({ button: 'right' });
    await pD.waitForSelector('#module-admin-context-menu', { timeout: 5000 });
    const items = await pD.locator('#module-admin-context-menu [role="menuitem"]').evaluateAll((els) => els.map((e) => e.id));
    for (const id of ['module-admin-context-menu-enable', 'module-admin-context-menu-disable', 'module-admin-context-menu-detail', 'module-admin-context-menu-copy', 'module-admin-context-menu-refresh']) {
      assert(items.includes(id), `missing context item ${id}`);
    }
    await pD.click('#module-admin-context-menu-detail');
    await pD.waitForSelector('#module-admin-drawer-detail-status', { timeout: 5000 });
    assert(new URL(pD.url()).searchParams.get('drawer') === 'detail', 'detail drawer URL missing');
    await pD.keyboard.press('Escape');
    await pD.waitForTimeout(500);
    assert(await pD.locator('#module-admin-drawer').count() === 0, 'Escape did not close detail drawer');
    assert(!new URL(pD.url()).searchParams.has('drawer'), 'drawer param not cleared after Escape');
    return { keys, sortUrl: true, contextItems: items.length, escapeClosed: true };
  });

  await step('F03-02', 'F-03', 'Dependency 409 drawer shows fully interpolated i18n message + API params.module/errors (BUG-698)', async () => {
    await pD.goto(`${ORIGIN}/settings/modules?drawer=toggle&module=org-structure`, { waitUntil: 'domcontentloaded' });
    await pD.waitForSelector('#module-admin-drawer', { timeout: 30000 });
    await pD.waitForSelector('#module-admin-drawer-confirm', { timeout: 5000 });
    await pD.click('#module-admin-drawer-confirm');
    await pD.waitForSelector('#module-admin-drawer-error', { timeout: 10000 });
    const err = (await pD.locator('#module-admin-drawer-error').innerText()).trim();
    assert(err.length > 5, 'drawer error empty');
    assert(!/[{}]/.test(err), `raw placeholder braces in UI 409 message: ${err}`);
    assert(!/MODULE_[A-Z_]+|MODULE_DEPENDENCY_[A-Z_]+/.test(err), `raw i18n key in error: ${err}`);
    assert(/phụ thuộc|Không thể|Quy trình|Nhân sự|Chấm công|Mẫu tài liệu/i.test(err), `unexpected 409 message: ${err}`);
    await snap(pD, 'retest-f03-dependency-409-desktop', 'F-03 — Lỗi 409 phụ thuộc org-structure đã nội suy tên phân hệ (BUG-698 retest)');
    const tm = await api('/api/v1/tenant/modules');
    const org = (tm.json?.data?.items || []).find((m) => m.module_key === 'org-structure');
    assert(org?.status === 'ACTIVE', `org-structure status changed: ${org?.status}`);
    const apiPut = await api('/api/v1/tenant/modules/org-structure', { method: 'PUT', body: { status: 'INACTIVE', expected_version: org.row_version } });
    assert(apiPut.status === 409, `expected API 409 got ${apiPut.status}`);
    assert(apiPut.json?.code === 'MODULE_DEPENDENCY_CONFLICT', `unexpected 409 code: ${apiPut.json?.code}`);
    assert(apiPut.json?.params?.module === 'org-structure', `params.module missing: ${JSON.stringify(apiPut.json?.params)}`);
    assert(Array.isArray(apiPut.json?.params?.dependents) && apiPut.json.params.dependents.length >= 4, 'params.dependents missing');
    assert(apiPut.json?.errors?.[0]?.params?.module === 'org-structure', `errors[0].params.module missing: ${JSON.stringify(apiPut.json?.errors)}`);
    const dbStatus = psql(`select status from tenant_modules where tenant_id='${seed.tenantId}' and module_key='org-structure'`);
    assert(dbStatus === 'ACTIVE', `DB org-structure not ACTIVE: ${dbStatus}`);
    await pD.keyboard.press('Escape');
    await pD.waitForTimeout(400);
    return { uiError: err, apiCode: apiPut.json?.code, apiParams: apiPut.json?.params, apiError0: apiPut.json?.errors?.[0], dbStatus };
  });

  await step('F03-03', 'F-03', 'Toggle inventory OFF via UI: 403 params.module/errors, disabled route i18n, audit, then re-enable (BUG-698)', async () => {
    const disableAuditBefore = Number(psql("select count(*) from platform_audit_logs where action='MODULE_DISABLE' and details->>'module_key'='inventory'") || '0');
    await pD.goto(`${ORIGIN}/settings/modules`, { waitUntil: 'domcontentloaded' });
    await pD.waitForSelector('#module-admin-toggle-inventory', { timeout: 30000 });
    await pD.click('#module-admin-toggle-inventory');
    await pD.waitForSelector('#module-admin-drawer-confirm', { timeout: 5000 });
    assert(new URL(pD.url()).searchParams.get('drawer') === 'toggle', 'toggle drawer URL missing');
    await pD.click('#module-admin-drawer-confirm');
    await pD.waitForSelector('#module-admin-toast', { timeout: 10000 });
    const toast = (await pD.locator('#module-admin-toast').innerText()).trim();
    await pD.waitForTimeout(1300);
    const badge = (await pD.locator('#module-admin-badge-status-inventory').innerText()).trim();
    assert(/NGỪNG|TẮT|TẠM DỪNG|INACTIVE/i.test(badge), `inventory badge unexpected: ${badge}`);
    const apiInv = await api('/api/v1/inventory/warehouses');
    assert(apiInv.status === 403 && apiInv.json?.code === 'MODULE_DISABLED_FOR_TENANT', `expected 403 got ${apiInv.status}/${apiInv.json?.code}`);
    assert(apiInv.json?.params?.module === 'inventory', `params.module missing: ${JSON.stringify(apiInv.json?.params)}`);
    assert(apiInv.json?.errors?.[0]?.params?.module === 'inventory', `errors[0].params.module missing: ${JSON.stringify(apiInv.json?.errors)}`);
    assert(psql(`select status from tenant_modules where tenant_id='${seed.tenantId}' and module_key='inventory'`) === 'INACTIVE', 'DB inventory not INACTIVE');
    assert(Number(psql("select count(*) from platform_audit_logs where action='MODULE_DISABLE' and details->>'module_key'='inventory'") || '0') > disableAuditBefore, 'MODULE_DISABLE audit missing');
    await pD.waitForTimeout(800);
    const menuHidden = await pD.locator('[id^="inventory-menu-"]').count();
    assert(menuHidden === 0, `inventory menu items still present: ${menuHidden}`);
    await snap(pD, 'retest-f03-inventory-disabled-list-desktop', 'F-03 — Module inventory chuyển INACTIVE sau khi tắt qua UI (TR 1.1 retest)');
    await pD.goto(`${ORIGIN}/apps/inventory`, { waitUntil: 'domcontentloaded' });
    await pD.waitForSelector('#module-screen-disabled', { timeout: 30000 });
    const disabledText = (await pD.locator('#module-screen-disabled').innerText()).trim();
    assert(disabledText.length > 0 && !/MODULE_SCREEN_DISABLED/.test(disabledText), `disabled route text raw/empty: ${disabledText}`);
    await snap(pD, 'retest-f03-module-disabled-route-desktop', 'F-03 — Route module inventory bị tắt hiển thị trạng thái disabled i18n (TR 1.1 retest)');
    // re-enable
    const enableAuditBefore = Number(psql("select count(*) from platform_audit_logs where action='MODULE_ENABLE' and details->>'module_key'='inventory'") || '0');
    await pD.goto(`${ORIGIN}/settings/modules`, { waitUntil: 'domcontentloaded' });
    await pD.waitForSelector('#module-admin-toggle-inventory', { timeout: 30000 });
    await pD.click('#module-admin-toggle-inventory');
    await pD.waitForSelector('#module-admin-drawer-confirm', { timeout: 5000 });
    await pD.click('#module-admin-drawer-confirm');
    await pD.waitForSelector('#module-admin-toast', { timeout: 10000 });
    await pD.waitForTimeout(1600);
    const badgeAfter = (await pD.locator('#module-admin-badge-status-inventory').innerText()).trim();
    assert(/HOẠT ĐỘNG|ACTIVE/i.test(badgeAfter), `inventory not ACTIVE after re-enable: ${badgeAfter}`);
    const menuAfter = await pD.locator('[id^="inventory-menu-"]').count();
    assert(menuAfter > 0, 'inventory menu did not return after re-enable');
    const apiInvAfter = await api('/api/v1/inventory/warehouses');
    assert(apiInvAfter.status === 200, `expected 200 after re-enable got ${apiInvAfter.status}`);
    assert(psql(`select status from tenant_modules where tenant_id='${seed.tenantId}' and module_key='inventory'`) === 'ACTIVE', 'DB inventory not ACTIVE after re-enable');
    assert(Number(psql("select count(*) from platform_audit_logs where action='MODULE_ENABLE' and details->>'module_key'='inventory'") || '0') > enableAuditBefore, 'MODULE_ENABLE audit missing');
    await snap(pD, 'retest-f03-inventory-reenabled-desktop', 'F-03 — Module inventory bật lại ACTIVE, menu phục hồi (TR 1.1 retest)');
    return { toast, badge, badgeAfter, disabledText, disabledApi: apiInv.json, menuHidden, menuAfter, apiAfter: apiInvAfter.status };
  });

  // ==================== F-06 deep links (BUG-699) ====================
  const pDeep = await ctxD.newPage();
  pDeep.setDefaultTimeout(15000);
  const bDeep = newBucket();
  attach(pDeep, bDeep);
  await step('F06-699-1', 'F-06', 'Deep link /apps/org-structure opens org-structure module (no not-found)', async () => {
    await pDeep.goto(`${ORIGIN}/apps/org-structure`, { waitUntil: 'domcontentloaded' });
    await pDeep.waitForSelector('app-org-structure', { state: 'visible', timeout: 30000 });
    await pDeep.waitForFunction(() => /QA-S22-BR|QA-S22-DEPT|Chi nhánh QA S22|Phòng Nhân sự QA S22/.test(document.body.innerText), { timeout: 15000 }).catch(() => {});
    await pDeep.waitForTimeout(1000);
    const info = await pDeep.evaluate(() => ({
      path: location.pathname + location.search,
      notFound: !!document.querySelector('#module-screen-not-found'),
      text: ((document.querySelector('app-org-structure')?.innerText || document.body.innerText || '') || '').replace(/\s+/g, ' ').slice(0, 240),
    }));
    assert(info.path === '/settings/apps/org-structure', `unexpected final path: ${info.path}`);
    assert(!info.notFound, 'module-screen-not-found rendered');
    assert(/QA-S22-BR|QA-S22-DEPT|Chi nhánh QA S22|Phòng Nhân sự QA S22/.test(info.text), `org data missing: ${info.text}`);
    await snap(pDeep, 'retest-f06-org-structure-deeplink-desktop', 'F-06 — Deep link /apps/org-structure mở đúng phân hệ (BUG-699 retest)');
    return info;
  });
  await step('F06-699-2', 'F-06', 'Legacy /apps/organization redirects /settings/apps/org-structure; F5 keeps screen', async () => {
    await pDeep.goto(`${ORIGIN}/apps/organization`, { waitUntil: 'domcontentloaded' });
    await pDeep.waitForSelector('app-org-structure', { state: 'visible', timeout: 30000 });
    await pDeep.waitForTimeout(1800);
    let path = new URL(pDeep.url()).pathname;
    assert(path === '/settings/apps/org-structure', `legacy org redirect unexpected path: ${path}`);
    let notFound = await pDeep.locator('#module-screen-not-found').count();
    assert(notFound === 0, 'not-found shown after legacy redirect');
    await snap(pDeep, 'retest-f06-org-legacy-redirect-desktop', 'F-06 — Redirect /apps/organization → /settings/apps/org-structure (BUG-699 retest)');
    await pDeep.reload({ waitUntil: 'domcontentloaded' });
    await pDeep.waitForSelector('app-org-structure', { state: 'visible', timeout: 30000 });
    await pDeep.waitForTimeout(1500);
    path = new URL(pDeep.url()).pathname;
    notFound = await pDeep.locator('#module-screen-not-found').count();
    assert(path === '/settings/apps/org-structure' && notFound === 0, `after F5 path=${path} notFound=${notFound}`);
    return { path, notFound, reloadOk: true };
  });
  await step('F06-699-3', 'F-06', 'Deep link /apps/office-webapp opens office-webapp module (no not-found)', async () => {
    await pDeep.goto(`${ORIGIN}/apps/office-webapp`, { waitUntil: 'domcontentloaded' });
    await pDeep.waitForSelector('op-office-webapp-app', { state: 'visible', timeout: 30000 });
    await pDeep.waitForTimeout(2200);
    const info = await pDeep.evaluate(() => ({
      path: location.pathname + location.search,
      notFound: !!document.querySelector('#module-screen-not-found'),
      textLen: (document.querySelector('main')?.innerText || '').length,
    }));
    assert(info.path === '/settings/apps/office-webapp', `unexpected final path: ${info.path}`);
    assert(!info.notFound, 'module-screen-not-found rendered');
    assert(info.textLen > 0, 'office screen empty');
    await snap(pDeep, 'retest-f06-office-webapp-deeplink-desktop', 'F-06 — Deep link /apps/office-webapp mở đúng phân hệ (BUG-699 retest)');
    return info;
  });
  await step('F06-699-4', 'F-06', 'Legacy /apps/office redirects /settings/apps/office-webapp', async () => {
    await pDeep.goto(`${ORIGIN}/apps/office`, { waitUntil: 'domcontentloaded' });
    await pDeep.waitForSelector('op-office-webapp-app', { state: 'visible', timeout: 30000 });
    await pDeep.waitForTimeout(1800);
    const path = new URL(pDeep.url()).pathname;
    const notFound = await pDeep.locator('#module-screen-not-found').count();
    assert(path === '/settings/apps/office-webapp', `legacy office redirect unexpected path: ${path}`);
    assert(notFound === 0, 'not-found shown after legacy office redirect');
    await snap(pDeep, 'retest-f06-office-legacy-redirect-desktop', 'F-06 — Redirect /apps/office → /settings/apps/office-webapp (BUG-699 retest)');
    return { path, notFound };
  });
  await pDeep.close();

  // ==================== F-06 Inventory URLs (BUG-700) ====================
  const pInv = await ctxD.newPage();
  pInv.setDefaultTimeout(15000);
  const bInv = newBucket();
  attach(pInv, bInv);
  await step('F06-700-1', 'F-06', 'Inventory default route URL clean + stock screen renders (BUG-700)', async () => {
    await pInv.goto(`${ORIGIN}/settings/apps/inventory`, { waitUntil: 'domcontentloaded' });
    await pInv.waitForSelector('op-inventory-app', { state: 'visible', timeout: 30000 });
    await pInv.waitForTimeout(3200);
    const info = await pInv.evaluate(() => ({
      path: location.pathname + location.search,
      textLen: (document.querySelector('main')?.innerText || '').length,
      shell: !!document.querySelector('#inventory-shell'),
    }));
    assert(!/\/apps\/inventory\/apps\/inventory/.test(info.path), `duplicated apps/inventory in URL: ${info.path}`);
    assert(info.path.startsWith('/settings/apps/inventory'), `unexpected inventory path: ${info.path}`);
    assert(info.shell && info.textLen > 0, `inventory shell/text missing: ${JSON.stringify(info)}`);
    const http5xx = bInv.apiCalls.filter((c) => c.status >= 500);
    assert(http5xx.length === 0, `inventory API 5xx: ${JSON.stringify(http5xx)}`);
    await snap(pInv, 'retest-f06-inventory-stock-desktop', 'F-06 — Inventory mặc định (stock) URL sạch không nhân đôi (BUG-700 retest)');
    return info;
  });
  await step('F06-700-2', 'F-06', 'Inventory /warehouses URL clean, QA-S22-WH shown, F5 keeps URL/data (BUG-700)', async () => {
    await pInv.goto(`${ORIGIN}/settings/apps/inventory/warehouses`, { waitUntil: 'domcontentloaded' });
    await pInv.waitForSelector('op-inventory-app', { state: 'visible', timeout: 30000 });
    await pInv.waitForTimeout(3400);
    const path = new URL(pInv.url()).pathname;
    assert(path === '/settings/apps/inventory/warehouses', `unexpected warehouses path: ${path}`);
    let body = await pInv.locator('body').innerText();
    assert(body.includes('QA-S22-WH'), 'warehouse QA-S22-WH not shown');
    await snap(pInv, 'retest-f06-inventory-warehouses-desktop', 'F-06 — Inventory warehouses URL sạch, hiển thị QA-S22-WH (BUG-700 retest)');
    await pInv.reload({ waitUntil: 'domcontentloaded' });
    await pInv.waitForSelector('op-inventory-app', { state: 'visible', timeout: 30000 });
    await pInv.waitForTimeout(3000);
    const pathAfter = new URL(pInv.url()).pathname;
    body = await pInv.locator('body').innerText();
    assert(pathAfter === '/settings/apps/inventory/warehouses', `F5 warehouses path changed: ${pathAfter}`);
    assert(body.includes('QA-S22-WH'), 'warehouse QA-S22-WH missing after F5');
    return { path, pathAfter };
  });
  await step('F06-700-3', 'F-06', 'Inventory navbar tabs (ids) navigate warehouses/skus with clean URLs + Back (BUG-700)', async () => {
    await pInv.waitForSelector('#inventory-navbar-tab-skus', { timeout: 10000 });
    await pInv.click('#inventory-navbar-tab-skus');
    await pInv.waitForTimeout(2800);
    let path = new URL(pInv.url()).pathname;
    assert(path === '/settings/apps/inventory/skus', `unexpected skus path: ${path}`);
    let body = await pInv.locator('body').innerText();
    assert(body.includes('QA-S22-SKU'), 'SKU QA-S22-SKU not shown');
    await snap(pInv, 'retest-f06-inventory-skus-desktop', 'F-06 — Inventory SKUs URL sạch, hiển thị QA-S22-SKU (BUG-700 retest)');
    await pInv.click('#inventory-navbar-tab-warehouses');
    await pInv.waitForTimeout(2500);
    const whPath = new URL(pInv.url()).pathname;
    assert(whPath === '/settings/apps/inventory/warehouses', `tab warehouses path: ${whPath}`);
    assert((await pInv.locator('body').innerText()).includes('QA-S22-WH'), 'QA-S22-WH missing after tab navigation');
    await pInv.goBack();
    await pInv.waitForTimeout(2200);
    const backPath = new URL(pInv.url()).pathname;
    assert(!/\/apps\/inventory\/apps\/inventory/.test(backPath), `Back URL duplicated: ${backPath}`);
    return { skusPath: path, whPath, backPath };
  });
  await step('F06-700-4', 'F-06', 'Inventory /stock deep link URL clean + data shell renders (BUG-700)', async () => {
    await pInv.goto(`${ORIGIN}/settings/apps/inventory/stock`, { waitUntil: 'domcontentloaded' });
    await pInv.waitForSelector('op-inventory-app', { state: 'visible', timeout: 30000 });
    await pInv.waitForTimeout(2200);
    const info = await pInv.evaluate(() => ({ path: location.pathname + location.search, textLen: (document.querySelector('main')?.innerText || '').length }));
    assert(info.path === '/settings/apps/inventory/stock', `stock path unexpected: ${info.path}`);
    assert(info.textLen > 0, 'stock screen empty');
    return info;
  });
  await step('F06-700-5', 'F-06', 'Inventory desktop page console/network clean', async () => {
    assert((bInv.appConsoleErrors || []).length === 0, `app console errors: ${JSON.stringify(bInv.appConsoleErrors)}`);
    assert(bInv.pageErrors.length === 0, `page errors: ${JSON.stringify(bInv.pageErrors)}`);
    assert(bInv.pluginRuntimeRequests.length === 0, `plugin runtime requests: ${JSON.stringify(bInv.pluginRuntimeRequests)}`);
    const http5xx = bInv.apiCalls.filter((c) => c.status >= 500);
    assert(http5xx.length === 0, `API 5xx: ${JSON.stringify(http5xx)}`);
    return { appConsoleErrors: 0, pageErrors: 0, pluginRuntime: 0, api5xx: 0, networkLogs: bInv.consoleNetworkLogs.length };
  });
  await pInv.close();

  // ==================== F-06 Employee (BUG-692/694..697 + UI config save) ====================
  await step('F06-694-1', 'F-06', 'Employee UI loads with no 500 on campaigns/onboarding-invites/config-fields/privacy; updated name shown (BUG-694..697)', async () => {
    const page = await ctxD.newPage();
    page.setDefaultTimeout(15000);
    const bucket = newBucket();
    attach(page, bucket);
    try {
      await page.goto(`${ORIGIN}/settings/apps/employee`, { waitUntil: 'domcontentloaded' });
      await page.waitForSelector('#employee-screen-root', { state: 'visible', timeout: 30000 });
      await page.waitForLoadState('networkidle', { timeout: 8000 }).catch(() => {});
      let body = '';
      for (let i = 0; i < 12; i++) {
        body = await page.locator('#employee-screen-root').innerText().catch(() => '');
        if (body.includes('Nguyễn Văn QA S22 Đã Cập Nhật')) break;
        await page.waitForTimeout(700);
      }
      await page.waitForTimeout(1000);
      body = await page.locator('#employee-screen-root').innerText().catch(() => '');
      assert(body.includes('Nguyễn Văn QA S22 Đã Cập Nhật'), `updated employee full_name not shown: ${body.slice(0, 180)}`);
      const empCalls = bucket.apiCalls.filter((c) => c.path.startsWith('/api/v1/employee/'));
      const status500 = empCalls.filter((c) => c.status >= 500);
      assert(status500.length === 0, `employee API 500: ${JSON.stringify(status500)}`);
      for (const pathPart of ['/api/v1/employee/campaigns', '/api/v1/employee/onboarding-invites', '/api/v1/employee/config/fields', '/api/v1/employee/privacy/requests']) {
        const hit = empCalls.find((c) => c.path.startsWith(pathPart));
        assert(hit && hit.status === 200, `expected 200 for ${pathPart}, got ${JSON.stringify(hit)}`);
      }
      const meCall = empCalls.find((c) => c.path === '/api/v1/employee/me');
      assert(bucket.appConsoleErrors.length === 0, `app console errors: ${JSON.stringify(bucket.appConsoleErrors)}`);
      assert(bucket.pageErrors.length === 0, `page errors: ${JSON.stringify(bucket.pageErrors)}`);
      assert(bucket.pluginRuntimeRequests.length === 0, 'plugin runtime requests present');
      assert(bucket.moduleBundleStatus.some((b) => b.url.includes('/modules/employee/main.js') && b.status === 200), 'employee bundle not 200');
      await snap(page, 'retest-f06-employee-desktop', 'F-06 — Employee Desktop tải sạch, không còn 500; hiển thị tên đã cập nhật (BUG-692/694..697 retest)');
      const unique = [...new Set(empCalls.map((c) => `${c.method} ${c.path.split('?')[0]} ${c.status}`))];
      return { empCalls: unique.slice(0, 20), meStatus: meCall?.status ?? null, status500: 0, bundle: 200 };
    } finally { await page.close().catch(() => {}); }
  });

  await step('F06-697-1', 'F-06', 'Employee field config UI toggle + Save + F5 persists (BUG-697 UI)', async () => {
    const page = await ctxD.newPage();
    page.setDefaultTimeout(15000);
    const bucket = newBucket();
    attach(page, bucket);
    try {
      await page.goto(`${ORIGIN}/settings/apps/employee`, { waitUntil: 'domcontentloaded' });
      await page.waitForSelector('#employee-screen-root', { state: 'visible', timeout: 30000 });
      await page.waitForTimeout(2000);
      await page.click('#employee-tab-tools');
      await page.waitForSelector('#employee-screen-tgl-phone-2', { state: 'visible', timeout: 15000 });
      await page.waitForTimeout(800);
      const before = await page.locator('#employee-screen-tgl-phone-2').getAttribute('aria-checked');
      await page.click('#employee-screen-tgl-phone-2');
      await page.waitForTimeout(400);
      const flipped = await page.locator('#employee-screen-tgl-phone-2').getAttribute('aria-checked');
      assert(flipped !== before, `toggle did not flip: before=${before} after=${flipped}`);
      const putPromise = page.waitForResponse((res) => res.url().includes('/api/v1/employee/config/fields') && res.request().method() === 'PUT' && res.status() === 200, { timeout: 15000 });
      await page.click('#employee-screen-btn-3');
      const putRes = await putPromise;
      await page.waitForTimeout(800);
      await snap(page, 'retest-f06-employee-field-config-desktop', 'F-06 — Cấu hình trường Employee: lưu sau khi đổi toggle (BUG-697 UI retest)');
      await page.reload({ waitUntil: 'domcontentloaded' });
      await page.waitForSelector('#employee-screen-root', { state: 'visible', timeout: 30000 });
      await page.waitForTimeout(1800);
      await page.click('#employee-tab-tools');
      await page.waitForSelector('#employee-screen-tgl-phone-2', { state: 'visible', timeout: 15000 });
      await page.waitForTimeout(800);
      const afterReload = await page.locator('#employee-screen-tgl-phone-2').getAttribute('aria-checked');
      assert(afterReload === flipped, `requires_approval not persisted after F5: flipped=${flipped} reload=${afterReload}`);
      const cfg = await api('/api/v1/employee/config/fields');
      const phone = (cfg.json?.data?.items || []).find((f) => f.field_key === 'phone');
      assert(phone?.requires_approval === (flipped === 'true'), `GET config mismatch: ${JSON.stringify(phone)}`);
      assert(bucket.appConsoleErrors.length === 0, `app console errors: ${JSON.stringify(bucket.appConsoleErrors)}`);
      assert(bucket.pageErrors.length === 0, `page errors: ${JSON.stringify(bucket.pageErrors)}`);
      return { before, flipped, afterReload, putStatus: putRes.status(), apiPhone: phone };
    } finally { await page.close().catch(() => {}); }
  });

  // ==================== F-06 Catalog / Form / Workflow UI ====================
  await step('F06-693-1', 'F-06', 'Catalog UI lists updated item version after API update (BUG-693)', async () => {
    const types = await api('/api/v1/catalog/types?include_inactive=true');
    const type = (types.json?.data?.items || []).find((t) => t.code === 'QA_S22_TYPE');
    assert(type?.id, 'catalog type QA_S22_TYPE not found');
    const items = await api('/api/v1/catalog/types/QA_S22_TYPE/items?status=ACTIVE&size=50');
    const active = (items.json?.data?.items || items.json?.data || []).find((i) => i.code === seed.catalogItemCode);
    assert(active?.id && active?.version >= 2, `updated catalog item not active: ${JSON.stringify(active)}`);
    const page = await ctxD.newPage();
    page.setDefaultTimeout(15000);
    const bucket = newBucket();
    attach(page, bucket);
    try {
      await page.goto(`${ORIGIN}/settings/apps/catalog`, { waitUntil: 'domcontentloaded' });
      await page.waitForSelector('#catalog-admin-screen', { state: 'visible', timeout: 30000 });
      await page.waitForTimeout(2000);
      await page.waitForSelector(`#catalog-admin-type-row-${type.id}`, { state: 'visible', timeout: 15000 });
      await page.click(`#catalog-admin-type-row-${type.id}`);
      await page.waitForTimeout(2500);
      const body = await page.locator('body').innerText();
      assert(body.includes(active.name), `catalog UI missing updated item name: ${active.name}`);
      assert(body.includes('QA-S22-ITEM-01') || body.includes(seed.catalogItemCode), 'catalog item code missing in UI');
      assert(bucket.appConsoleErrors.length === 0, `app console errors: ${JSON.stringify(bucket.appConsoleErrors)}`);
      assert(bucket.pageErrors.length === 0, `page errors: ${JSON.stringify(bucket.pageErrors)}`);
      const http5xx = bucket.apiCalls.filter((c) => c.status >= 500);
      assert(http5xx.length === 0, `catalog API 5xx: ${JSON.stringify(http5xx)}`);
      await snap(page, 'retest-f06-catalog-desktop', 'F-06 — Catalog Desktop hiển thị item đã cập nhật version mới (BUG-693 retest)');
      return { itemId: active.id, version: active.version, name: active.name, url: page.url().replace(ORIGIN, '') };
    } finally { await page.close().catch(() => {}); }
  });

  await step('F06-690-1', 'F-06', 'Form UI shows qa-s22-form as PUBLISHED (BUG-690 UI)', async () => {
    const page = await ctxD.newPage();
    page.setDefaultTimeout(15000);
    const bucket = newBucket();
    attach(page, bucket);
    try {
      await page.goto(`${ORIGIN}/settings/apps/form`, { waitUntil: 'domcontentloaded' });
      await page.waitForSelector('op-form-app', { state: 'visible', timeout: 30000 });
      await page.waitForLoadState('networkidle', { timeout: 8000 }).catch(() => {});
      await page.waitForTimeout(2200);
      const body = await page.locator('body').innerText();
      assert(body.includes('qa-s22-form'), 'qa-s22-form not visible in form UI');
      assert(/Đã phát hành|PUBLISHED/.test(body), 'PUBLISHED status not visible in form UI');
      assert(bucket.appConsoleErrors.length === 0, `app console errors: ${JSON.stringify(bucket.appConsoleErrors)}`);
      assert(bucket.pageErrors.length === 0, `page errors: ${JSON.stringify(bucket.pageErrors)}`);
      const http5xx = bucket.apiCalls.filter((c) => c.status >= 500);
      assert(http5xx.length === 0, `form API 5xx: ${JSON.stringify(http5xx)}`);
      await snap(page, 'retest-f06-form-desktop', 'F-06 — Form Desktop: qa-s22-form đã PUBLISHED (BUG-690 retest)');
      return { url: page.url().replace(ORIGIN, ''), hasPublishedBadge: true };
    } finally { await page.close().catch(() => {}); }
  });

  await step('F06-691-1', 'F-06', 'Workflow UI renders; flows tab shows qa-s22-form-flow PUBLISHED (BUG-691 UI)', async () => {
    const page = await ctxD.newPage();
    page.setDefaultTimeout(15000);
    const bucket = newBucket();
    attach(page, bucket);
    try {
      await page.goto(`${ORIGIN}/settings/apps/workflow`, { waitUntil: 'domcontentloaded' });
      await page.waitForSelector('op-workflow-app', { state: 'visible', timeout: 30000 });
      await page.waitForLoadState('networkidle', { timeout: 8000 }).catch(() => {});
      await page.waitForTimeout(2000);
      await page.locator('op-workflow-app nav button', { hasText: 'Luồng' }).first().click();
      await page.waitForFunction(() => /qa-s22-form-flow/.test(document.body.innerText), { timeout: 12000 }).catch(() => {});
      await page.waitForTimeout(1200);
      const body = await page.locator('op-workflow-app').innerText();
      assert(body.includes('qa-s22-form-flow'), 'qa-s22-form-flow definition not shown in workflow UI');
      assert(/Đã phát hành|PUBLISHED/.test(body), 'PUBLISHED status not shown in workflow UI');
      assert(bucket.appConsoleErrors.length === 0, `app console errors: ${JSON.stringify(bucket.appConsoleErrors)}`);
      assert(bucket.pageErrors.length === 0, `page errors: ${JSON.stringify(bucket.pageErrors)}`);
      const http5xx = bucket.apiCalls.filter((c) => c.status >= 500);
      assert(http5xx.length === 0, `workflow API 5xx: ${JSON.stringify(http5xx)}`);
      await snap(page, 'retest-f06-workflow-desktop', 'F-06 — Workflow Desktop: luồng qa-s22-form-flow đã PUBLISHED (BUG-691 retest)');
      // Note: workflow tab buttons have no stable id; text/role used as exploratory selector.
      return { url: page.url().replace(ORIGIN, ''), tabSelector: 'text:Luồng (no stable id on workflow tab buttons)' };
    } finally { await page.close().catch(() => {}); }
  });

  // ==================== F-06 Org-structure & notification stable IDs (BUG-702) ====================
  await step('F06-702-org', 'F-06', 'Org-structure interactive controls have stable IDs; real #id interactions (tab, view, row action) work (BUG-702)', async () => {
    const page = await ctxD.newPage();
    page.setDefaultTimeout(15000);
    const bucket = newBucket();
    attach(page, bucket);
    try {
      await page.goto(`${ORIGIN}/settings/apps/org-structure`, { waitUntil: 'domcontentloaded' });
      await page.waitForSelector('app-org-structure', { state: 'visible', timeout: 30000 });
      await page.waitForLoadState('networkidle', { timeout: 8000 }).catch(() => {});
      await page.waitForTimeout(2600);
      const audit = await idAudit(page, 'app-org-structure');
      // real #id interactions
      await page.click('#organization-org-screen-tab-members');
      await page.waitForTimeout(900);
      await page.click('#organization-org-screen-tab-structure');
      await page.waitForTimeout(900);
      await page.click('#organization-org-structure-view-graph');
      await page.waitForTimeout(1000);
      const graphZoom = await page.locator('#organization-org-structure-graph-zoom-in').count();
      await page.click('#organization-org-structure-view-list');
      await page.waitForTimeout(900);
      const branchEditId = `organization-org-structure-branch-row-edit-${seed.branchId}`;
      await page.waitForSelector(`#${branchEditId}`, { state: 'visible', timeout: 10000 });
      await page.click(`#${branchEditId}`);
      await page.waitForSelector('#organization-branch-form-drawer-drw-1', { state: 'visible', timeout: 8000 });
      await page.click('#organization-branch-form-drawer-btn-1');
      await page.waitForTimeout(500);
      const body = await page.locator('body').innerText();
      assert(/QA-S22-BR|QA-S22-DEPT|Chi nhánh QA S22|Phòng Nhân sự QA S22/.test(body), 'org data missing after interactions');
      assert(bucket.appConsoleErrors.length === 0, `app console errors: ${JSON.stringify(bucket.appConsoleErrors)}`);
      assert(bucket.pageErrors.length === 0, `page errors: ${JSON.stringify(bucket.pageErrors)}`);
      assert(audit.missingCount === 0, `org interactive controls missing id: ${audit.missingCount} :: ${JSON.stringify(audit.missing.slice(0, 8))}`);
      assert(audit.duplicateIds.length === 0, `org duplicate ids: ${JSON.stringify(audit.duplicateIds)}`);
      await snap(page, 'retest-f06-org-structure-desktop', 'F-06 — Cơ cấu tổ chức Desktop: stable ID đầy đủ, tab/view/row-action dùng #id (BUG-702 retest)');
      return { audit, graphZoom, branchEditId, drawerOpened: true };
    } finally { await page.close().catch(() => {}); }
  });

  await step('F06-702-notif', 'F-06', 'In-app-notification controls have stable IDs; mark-read via #id works (BUG-702)', async () => {
    const created = await api('/api/v1/in-app-notification/notifications', {
      method: 'POST',
      body: { recipient_id: seed.adminUserId, title: 'Thông báo QA S22 Retest', body: 'Kiểm thử mark-read bằng stable id', level: 'INFO' },
    });
    const createdNotifId = created.json?.data?.id;
    assert(created.status === 200 && Boolean(createdNotifId), `create unread notification failed: ${created.status}/${created.json?.code}`);
    const page = await ctxD.newPage();
    page.setDefaultTimeout(15000);
    const bucket = newBucket();
    attach(page, bucket);
    try {
      await page.goto(`${ORIGIN}/settings/apps/in-app-notification`, { waitUntil: 'domcontentloaded' });
      await page.waitForSelector('op-in-app-notification-app', { state: 'visible', timeout: 30000 });
      await page.waitForLoadState('networkidle', { timeout: 8000 }).catch(() => {});
      await page.waitForTimeout(2200);
      await page.waitForSelector(`#in-app-notification-notification-screen-item-${createdNotifId}-mark-read`, { state: 'visible', timeout: 10000 });
      const audit = await idAudit(page, 'op-in-app-notification-app');
      const markRead = await page.locator('[id^="in-app-notification-notification-screen-item-"][id$="-mark-read"]').evaluateAll((els) => els.map((e) => e.id));
      const titles = await page.locator('[id^="in-app-notification-notification-screen-item-"][id$="-title"]').evaluateAll((els) => els.map((e) => e.id));
      assert(markRead.length > 0, 'no unread notification mark-read button with stable id');
      const targetId = markRead.find((id) => id.includes(createdNotifId)) || markRead[0];
      const respPromise = page.waitForResponse((res) => res.url().includes('/api/v1/in-app-notification/notifications/') && res.url().endsWith('/read') && res.request().method() === 'POST', { timeout: 10000 });
      await page.click(`#${targetId}`);
      const resp = await respPromise;
      const readStatus = resp.status();
      await page.waitForTimeout(900);
      const stillThere = await page.locator(`#${targetId}`).count();
      assert(stillThere === 0, `mark-read button still present after click: ${targetId}`);
      assert(readStatus === 200, `mark-read response status ${readStatus}`);
      assert(audit.missingCount === 0, `notification controls missing id: ${audit.missingCount} :: ${JSON.stringify(audit.missing.slice(0, 8))}`);
      assert(audit.duplicateIds.length === 0, `notification duplicate ids: ${JSON.stringify(audit.duplicateIds)}`);
      assert(titles.length > 0, 'no notification title buttons with stable id');
      assert(bucket.appConsoleErrors.length === 0, `app console errors: ${JSON.stringify(bucket.appConsoleErrors)}`);
      assert(bucket.pageErrors.length === 0, `page errors: ${JSON.stringify(bucket.pageErrors)}`);
      const http5xx = bucket.apiCalls.filter((c) => c.status >= 500);
      assert(http5xx.length === 0, `notification API 5xx: ${JSON.stringify(http5xx)}`);
      await snap(page, 'retest-f06-in-app-notification-desktop', 'F-06 — Thông báo Desktop: control có stable ID, đánh dấu đã đọc bằng #id (BUG-702 retest)');
      return { audit, titlesCount: titles.length, markReadCount: markRead.length, markReadClicked: targetId, readStatus };
    } finally { await page.close().catch(() => {}); }
  });

  // ==================== F-06 10 module UI Desktop regression ====================
  await step('F06-010-desktop', 'F-06', 'Desktop module entry render check: 10 modules root/bundle/no 5xx/no app console/no plugin runtime', async () => {
    const page = await ctxD.newPage();
    page.setDefaultTimeout(15000);
    const out = [];
    try {
      for (const mod of MODULES) {
        const bucket = newBucket();
        attach(page, bucket);
        await page.goto(`${ORIGIN}/settings/apps/${mod.key}`, { waitUntil: 'domcontentloaded' });
        const root = page.locator(mod.root).first();
        const visible = await root.waitFor({ state: 'visible', timeout: 25000 }).then(() => true).catch(() => false);
        await page.waitForLoadState('networkidle', { timeout: 7000 }).catch(() => {});
        await page.waitForTimeout(1300);
        const textLen = visible ? (await root.innerText().catch(() => '')).length : 0;
        const bundleOk = bucket.moduleBundleStatus.some((b) => b.url.includes(`/modules/${mod.key}/main.js`) && [200, 304].includes(b.status));
        const http5xx = bucket.apiCalls.filter((c) => c.status >= 500).map((c) => `${c.method} ${c.path} ${c.status}`);
        const ok = visible && textLen > 0 && bundleOk && bucket.appConsoleErrors.length === 0 && bucket.pageErrors.length === 0 && bucket.pluginRuntimeRequests.length === 0 && http5xx.length === 0;
        out.push({ key: mod.key, ok, visible, textLen, bundleOk, appConsole: bucket.appConsoleErrors.length, pageErrors: bucket.pageErrors.length, pluginRuntime: bucket.pluginRuntimeRequests.length, http5xx });
        bucket.apiCalls.length = 0;
      }
      const failed = out.filter((o) => !o.ok);
      assert(failed.length === 0, `module desktop checks failed: ${JSON.stringify(failed)}`);
      return out;
    } finally { await page.close().catch(() => {}); }
  });

  // ==================== F-16 Desktop user menu / theme / language / Escape ====================
  await step('F16-703-desktop', 'F-16', 'User menu theme modes + selects have stable IDs; dark/light + language switch by #id work; no duplicate IDs (BUG-703)', async () => {
    const ctx = await newCtx(browser, 'desktop');
    const page = await ctx.newPage();
    page.setDefaultTimeout(15000);
    const bucket = newBucket();
    attach(page, bucket);
    try {
      await loginUI(page);
      await page.goto(`${ORIGIN}/settings/modules`, { waitUntil: 'domcontentloaded' });
      await page.waitForSelector('#module-admin-screen', { timeout: 30000 });
      await page.waitForTimeout(1400);
      await page.click('#core-user-menu-btn');
      await page.waitForSelector('#core-user-menu-panel', { state: 'visible', timeout: 5000 });
      const ids = await page.evaluate(() => {
        const panel = document.querySelector('#core-user-menu-panel');
        const modeButtons = [...panel.querySelectorAll('button')].filter((b) => /dark|light|system|tối|sáng|hệ thống/i.test((b.getAttribute('title') || '') + ' ' + (b.textContent || ''))).map((b) => ({ id: b.id || null, title: b.getAttribute('title') }));
        const selects = [...panel.querySelectorAll('select')].map((s) => s.id || null);
        return { modeButtons, selects };
      });
      const required = [
        'core-user-menu-theme-select', 'core-user-menu-theme-shape-select', 'core-user-menu-theme-layout-select',
        'core-user-menu-language', 'core-user-menu-theme-mode-system', 'core-user-menu-theme-mode-light', 'core-user-menu-theme-mode-dark',
      ];
      for (const id of required) assert(await page.locator(`#${id}`).count() === 1, `missing stable id #${id}`);
      assert(ids.selects.every((s) => !!s), `select without id in panel: ${JSON.stringify(ids.selects)}`);
      assert(ids.modeButtons.every((b) => !!b.id), `mode button without id: ${JSON.stringify(ids.modeButtons)}`);
      const dupBefore = await duplicateIds(page);
      assert(dupBefore.duplicates.length === 0, `duplicate ids in DOM: ${JSON.stringify(dupBefore.duplicates)}`);
      await snap(page, 'retest-f16-user-menu-ids-desktop', 'F-16 — User menu Desktop: 3 nút mode + 4 select có stable ID (BUG-703 retest)');
      // dark -> light via #id
      await page.click('#core-user-menu-theme-mode-dark');
      await page.waitForTimeout(700);
      const htmlDark = await page.evaluate(() => document.documentElement.className);
      assert(/dark/.test(htmlDark), `dark theme not applied via #id: ${htmlDark}`);
      await snap(page, 'retest-f16-theme-dark-desktop', 'F-16 — Theme tối áp dụng bằng #core-user-menu-theme-mode-dark (BUG-703 retest)');
      await page.click('#core-user-menu-theme-mode-light');
      await page.waitForTimeout(700);
      const htmlLight = await page.evaluate(() => document.documentElement.className);
      assert(!/dark/.test(htmlLight), `light theme not applied after switching: ${htmlLight}`);
      // language switch via #id
      await page.selectOption('#core-user-menu-language', 'en');
      await page.waitForTimeout(900);
      await page.keyboard.press('Escape');
      await page.waitForTimeout(500);
      await page.goto(`${ORIGIN}/settings/modules`, { waitUntil: 'domcontentloaded' });
      await page.waitForSelector('#module-admin-screen', { timeout: 30000 });
      await page.waitForTimeout(1600);
      const bodyEn = (await page.locator('body').innerText()).replace(/\s+/g, ' ');
      assert(/Module management/i.test(bodyEn), `EN UI not applied via #core-user-menu-language: ${bodyEn.slice(0, 160)}`);
      await snap(page, 'retest-f16-module-admin-en-desktop', 'F-16 — Màn hình quản trị phân hệ tiếng Anh sau khi đổi #core-user-menu-language (BUG-703 retest)');
      // switch back vi
      await page.click('#core-user-menu-btn');
      await page.waitForSelector('#core-user-menu-panel', { state: 'visible', timeout: 5000 });
      await page.selectOption('#core-user-menu-language', 'vi');
      await page.waitForTimeout(700);
      await page.keyboard.press('Escape');
      await page.waitForTimeout(400);
      // Escape drawer
      await page.goto(`${ORIGIN}/settings/modules?drawer=detail&module=inventory`, { waitUntil: 'domcontentloaded' });
      await page.waitForSelector('#module-admin-table', { state: 'visible', timeout: 20000 });
      await page.waitForTimeout(1200);
      const drawerVisibleBefore = await page.locator('#module-admin-drawer').isVisible().catch(() => false);
      await page.keyboard.press('Escape');
      await page.waitForTimeout(700);
      const drawerVisibleAfter = await page.locator('#module-admin-drawer').isVisible().catch(() => false);
      const urlAfter = page.url().replace(ORIGIN, '');
      assert(drawerVisibleBefore && !drawerVisibleAfter && !urlAfter.includes('drawer='), `Escape drawer failed: before=${drawerVisibleBefore} after=${drawerVisibleAfter} url=${urlAfter}`);
      assert(bucket.appConsoleErrors.length === 0, `app console errors: ${JSON.stringify(bucket.appConsoleErrors)}`);
      assert(bucket.pageErrors.length === 0, `page errors: ${JSON.stringify(bucket.pageErrors)}`);
      return { ids, requiredCount: required.length, htmlDark, htmlLight, enApplied: true, escapeDrawer: { drawerVisibleBefore, drawerVisibleAfter, urlAfter } };
    } finally { await ctx.close().catch(() => {}); }
  });

  // ==================== F-07 Public form Desktop + E2E ====================
  const respBefore = await api(`/api/v1/form/forms/${seed.formId}/responses`);
  const respIdsBefore = new Set((respBefore.json?.data?.items || []).map((r) => r.id));
  const instBefore = await api('/api/v1/workflow/instances');
  const instIdsBefore = new Set((instBefore.json?.data?.items || []).map((i) => i.id));

  const ctxPub = await newCtx(browser, 'desktop');
  const pPub = await ctxPub.newPage();
  pPub.setDefaultTimeout(15000);
  const bPub = newBucket();
  attach(pPub, bPub);
  let browserResponseId = null;

  await step('F07-689-1', 'F-07', 'Public form Desktop: op-form-fill mounts, GET public view 200, fill + submit succeeds, 0 console.error (BUG-689)', async () => {
    const responses = [];
    const onResp = async (res) => {
      const u = res.url();
      const path = new URL(u).pathname;
      if (path.startsWith('/api/v1/form/public/forms/qa-s22-form')) {
        let json = null;
        try { json = await res.json(); } catch { /* ignore */ }
        responses.push({ path, method: res.request().method(), status: res.status(), code: json?.code || null, id: json?.data?.id || null });
      }
    };
    pPub.on('response', onResp);
    await pPub.goto(`${ORIGIN}/public/forms/qa-s22-demo/qa-s22-form`, { waitUntil: 'domcontentloaded' });
    await pPub.waitForSelector('#public-form-element', { state: 'visible', timeout: 30000 });
    await pPub.waitForSelector('#input-full_name', { state: 'visible', timeout: 15000 });
    await pPub.waitForTimeout(1200);
    const mount = await pPub.evaluate(() => ({
      url: location.pathname + location.search,
      host: !!document.querySelector('#public-form-fill'),
      element: !!document.querySelector('#public-form-element'),
      tag: document.querySelector('#public-form-element')?.tagName?.toLowerCase() || null,
      title: (document.body.innerText || '').includes('Biểu mẫu QA S22'),
      pageError: !!document.querySelector('#public-form-error'),
    }));
    assert(mount.host && mount.element && mount.tag === 'op-form-fill', `form-fill not mounted: ${JSON.stringify(mount)}`);
    assert(!mount.pageError, 'page-level error shown for published form');
    assert(mount.title, 'form title not rendered');
    assert(!mount.url.includes('plugin_token') && !mount.url.includes('token='), `token in URL: ${mount.url}`);
    const viewCall = responses.find((r) => r.path === '/api/v1/form/public/forms/qa-s22-form' && r.status === 200);
    assert(viewCall && viewCall.code === 'FORM_PUBLIC_VIEW_SUCCESS', `public view 200 missing: ${JSON.stringify(responses)}`);
    await snap(pPub, 'retest-f07-public-form-desktop', 'F-07 — Public form Desktop render từ op-form-fill, GET public view 200 (BUG-689 retest)');
    await pPub.fill('#input-full_name', 'Người Điền QA Retest Desktop');
    await pPub.fill('#input-note', 'Submit public form Desktop TR 1.1');
    const [postRes] = await Promise.all([
      pPub.waitForResponse((res) => new URL(res.url()).pathname === '/api/v1/form/public/forms/qa-s22-form/responses' && res.request().method() === 'POST', { timeout: 15000 }),
      pPub.click('#form-fill-btn-4'),
    ]);
    const postStatus = postRes.status();
    const postJson = await postRes.json().catch(() => null);
    browserResponseId = postJson?.data?.id || null;
    const postCall = { path: new URL(postRes.url()).pathname, status: postStatus, code: postJson?.code || null, id: postJson?.data?.id || null };
    assert(postStatus === 200 && postCall.code === 'FORM_PUBLIC_SUBMIT_SUCCESS' && Boolean(browserResponseId), `public submit unexpected: ${JSON.stringify(postCall)}`);
    await pPub.waitForSelector('#form-fill-btn-1', { state: 'visible', timeout: 15000 });
    await pPub.waitForTimeout(600);
    const refText = (await pPub.locator('#public-form-element code').first().innerText().catch(() => '')).trim();
    const successText = await pPub.locator('#public-form-element').innerText();
    assert(/Cảm ơn|Thank you/i.test(successText), `success view not shown: ${successText.slice(0, 120)}`);
    assert(bPub.appConsoleErrors.length === 0, `app console errors: ${JSON.stringify(bPub.appConsoleErrors)}`);
    assert(bPub.pageErrors.length === 0, `page errors: ${JSON.stringify(bPub.pageErrors)}`);
    assert(bPub.pluginRuntimeRequests.length === 0, 'plugin runtime requests present');
    await snap(pPub, 'retest-f07-public-form-success-desktop', 'F-07 — Public form Desktop submit thành công, mã tham chiếu (BUG-689 retest)');
    return { mount, viewCall, postCall, refText, responseId: browserResponseId };
  });

  let negCapture = null;
  await step('F07-689-2', 'F-07', 'Public form Desktop negative: unpublished + nonexistent pages mount without blank/crash (BUG-689)', async () => {
    const page = await ctxPub.newPage();
    page.setDefaultTimeout(15000);
    const bucket = newBucket();
    attach(page, bucket);
    try {
      const draftSlug = seed.draftFormSlug || 'qa-s22-draft-not-found';
      await page.goto(`${ORIGIN}/public/forms/qa-s22-demo/${draftSlug}`, { waitUntil: 'domcontentloaded' });
      await page.waitForSelector('#public-form-element', { state: 'visible', timeout: 30000 });
      await page.waitForTimeout(2800);
      const draftText = (await page.locator('body').innerText()).replace(/\s+/g, ' ').trim();
      assert(draftText.length > 0, 'unpublished form page blank');
      assert(bucket.appConsoleErrors.length === 0, `app console errors (unpublished): ${JSON.stringify(bucket.appConsoleErrors)}`);
      assert(bucket.pageErrors.length === 0, `page errors (unpublished): ${JSON.stringify(bucket.pageErrors)}`);
      assert(bucket.pluginRuntimeRequests.length === 0, 'plugin runtime requests present (unpublished)');
      await snap(page, 'retest-f07-public-form-unpublished-error-desktop', 'F-07 — Public form cho biểu mẫu chưa publish: không crash/trắng trang, banner lỗi hiện raw key FORM_NOT_PUBLISHED (BUG-689 retest / BUG-705)');
      const missing = await ctxPub.newPage();
      const bucket2 = newBucket();
      attach(missing, bucket2);
      try {
        await missing.goto(`${ORIGIN}/public/forms/qa-s22-demo/qa-s22-no-such-form`, { waitUntil: 'domcontentloaded' });
        await missing.waitForSelector('#public-form-element', { state: 'visible', timeout: 30000 });
        await missing.waitForTimeout(2800);
        const notFoundText = (await missing.locator('body').innerText()).replace(/\s+/g, ' ').trim();
        assert(notFoundText.length > 0, 'nonexistent form page blank');
        assert(bucket2.appConsoleErrors.length === 0, `app console errors (missing): ${JSON.stringify(bucket2.appConsoleErrors)}`);
        assert(bucket2.pageErrors.length === 0, `page errors (missing): ${JSON.stringify(bucket2.pageErrors)}`);
        await snap(missing, 'retest-f07-public-form-notfound-error-desktop', 'F-07 — Public form không tồn tại: không crash/trắng trang, banner lỗi hiện raw key FORM_NOT_FOUND (BUG-689 retest / BUG-705)');
        negCapture = { draftText, notFoundText, networkLogsDraft: bucket.consoleNetworkLogs.length, networkLogsMissing: bucket2.consoleNetworkLogs.length };
        return { draftText: draftText.slice(0, 160), notFoundText: notFoundText.slice(0, 160), networkLogsDraft: bucket.consoleNetworkLogs.length, networkLogsMissing: bucket2.consoleNetworkLogs.length };
      } finally { await missing.close().catch(() => {}); }
    } finally { await page.close().catch(() => {}); }
  });
  await step('F07-689-2b', 'F-07', 'Public form negative error message is localized i18n (not raw key) (BUG-689 acceptance / BUG-705)', async () => {
    assert(negCapture, 'negative capture missing');
    const fails = [];
    if (!/chưa được phát hành|không khả dụng|not published|unavailable/i.test(negCapture.draftText) || /FORM_NOT_PUBLISHED/.test(negCapture.draftText)) {
      fails.push(`unpublished shows: ${negCapture.draftText.slice(0, 100)}`);
    }
    if (!/Không tìm thấy biểu mẫu|Form was not found|not found/i.test(negCapture.notFoundText) || /FORM_NOT_FOUND/.test(negCapture.notFoundText)) {
      fails.push(`nonexistent shows: ${negCapture.notFoundText.slice(0, 100)}`);
    }
    assert(fails.length === 0, `raw i18n keys shown instead of localized messages: ${JSON.stringify(fails)}`);
    return { draftMessage: negCapture.draftText.slice(0, 120), notFoundMessage: negCapture.notFoundText.slice(0, 120) };
  });
  await ctxPub.close();

  await step('F08-E2E-1', 'F-08', 'Browser public submit -> outbox form.response.submitted DELIVERED -> workflow instance created', async () => {
    assert(browserResponseId, 'no browser response id captured from public form submit');
    let row = '';
    for (let i = 0; i < 15; i++) {
      row = psql(`select status||'|'||attempts||'|'||coalesce(last_error_code,'')||'|'||(processed_at is not null)::text from module_outbox_events where tenant_id='${seed.tenantId}' and event_type='form.response.submitted' and aggregate_id='${browserResponseId}'`);
      if (row.startsWith('DELIVERED|') || row.startsWith('SKIPPED|') || row.startsWith('FAILED|')) break;
      await sleep(2000);
    }
    assert(row.startsWith('DELIVERED|'), `browser submit outbox row not DELIVERED: ${row}`);
    const afterResp = await api(`/api/v1/form/forms/${seed.formId}/responses`);
    const afterRespIds = (afterResp.json?.data?.items || []).map((r) => r.id);
    assert(afterRespIds.includes(browserResponseId), 'browser response not in admin responses list');
    const afterInst = await api('/api/v1/workflow/instances');
    const newInstances = (afterInst.json?.data?.items || []).filter((i) => !instIdsBefore.has(i.id));
    const matched = newInstances.find((i) => JSON.stringify(i).includes(browserResponseId));
    assert(newInstances.length >= 1 && matched, `new workflow instance for browser response not found: ${JSON.stringify(newInstances.map((i) => i.id))}`);
    const instDbRef = psql(`select count(*) from plg_workflow_instances where tenant_id='${seed.tenantId}' and (source_ref::text like '%${browserResponseId}%')`);
    assert(instDbRef !== '0', 'DB workflow instance source_ref missing browser response id');
    return { browserResponseId, outboxRow: row, newInstanceId: matched?.id, newInstancesCount: newInstances.length, instDbRef };
  });

  await step('F08-E2E-2', 'F-08', 'Workflow UI runs tab shows created instances; Form UI responses shows submitted responses', async () => {
    const page = await ctxD.newPage();
    page.setDefaultTimeout(15000);
    const bucket = newBucket();
    attach(page, bucket);
    try {
      await page.goto(`${ORIGIN}/settings/apps/workflow`, { waitUntil: 'domcontentloaded' });
      await page.waitForSelector('op-workflow-app', { state: 'visible', timeout: 30000 });
      await page.waitForLoadState('networkidle', { timeout: 8000 }).catch(() => {});
      await page.waitForTimeout(1800);
      await page.locator('op-workflow-app nav button', { hasText: 'Lượt chạy' }).first().click();
      await page.waitForFunction(() => /qa-s22-form-flow/.test(document.body.innerText), { timeout: 12000 }).catch(() => {});
      await page.waitForTimeout(1400);
      const wfBody = await page.locator('op-workflow-app').innerText();
      assert(wfBody.includes('qa-s22-form-flow'), `workflow runs tab missing definition label: ${wfBody.slice(0, 200)}`);
      await snap(page, 'retest-f06-workflow-runs-desktop', 'F-08 — Workflow Desktop tab Lượt chạy hiển thị instance tạo từ form public submit (TR 1.1 retest)');
      // form responses UI
      await page.goto(`${ORIGIN}/settings/apps/form`, { waitUntil: 'domcontentloaded' });
      await page.waitForSelector('op-form-app', { state: 'visible', timeout: 30000 });
      await page.waitForTimeout(2200);
      const row = page.locator('tr', { hasText: 'qa-s22-form' }).first();
      await row.locator('#form-screen-btn-5').click();
      await page.waitForTimeout(2600);
      const formBody = await page.locator('op-form-app').innerText();
      const respOk = /qa-s22-public@example\.com|Người Điền QA Retest|API Retest S22/.test(formBody);
      const respRows = await page.locator('[id^="form-responses-row-"]').count();
      await snap(page, 'retest-f06-form-responses-desktop', 'F-08 — Form Desktop tab Câu trả lời hiển thị response public submit (TR 1.1 retest)');
      assert(respOk && respRows >= 3, `form responses UI missing submitted responses (rows=${respRows}): ${formBody.slice(0, 220)}`);
      assert(bucket.appConsoleErrors.length === 0, `app console errors: ${JSON.stringify(bucket.appConsoleErrors)}`);
      assert(bucket.pageErrors.length === 0, `page errors: ${JSON.stringify(bucket.pageErrors)}`);
      return { workflowRunsShowsDefinition: true, formResponsesShowsResponses: respOk };
    } finally { await page.close().catch(() => {}); }
  });

  // Desktop main bucket clean (app-level; dependency 409 is expected Chrome network log)
  result.buckets.desktopMain = { appConsoleErrors: bD.appConsoleErrors, pageErrors: bD.pageErrors, consoleNetworkLogs: bD.consoleNetworkLogs, pluginRuntimeRequests: bD.pluginRuntimeRequests, failedRequests: bD.failedRequests };
  result.buckets.deep = { appConsoleErrors: bDeep.appConsoleErrors, pageErrors: bDeep.pageErrors, pluginRuntimeRequests: bDeep.pluginRuntimeRequests };
  await ctxD.close();

  // ==================== Mobile 390x844 ====================
  await step('F04-701-mobile', 'F-04', 'Mobile 390x844: overflow=0, touch targets >=40px on all module UIs (BUG-701)', async () => {
    const ctxM = await newCtx(browser, 'mobile');
    const login = await ctxM.newPage();
    await loginUI(login);
    await login.close();
    const out = [];
    try {
      for (const mod of MODULES) {
        const page = await ctxM.newPage();
        page.setDefaultTimeout(15000);
        const bucket = newBucket();
        attach(page, bucket);
        try {
          await page.goto(`${ORIGIN}/settings/apps/${mod.key}`, { waitUntil: 'domcontentloaded' });
          if (mod.key === 'form') {
            await page.waitForTimeout(2800);
            const info = await page.evaluate(() => ({
              path: location.pathname + location.search,
              forbidden: !!document.querySelector('#module-screen-forbidden'),
              overflow: Math.max(document.documentElement.scrollWidth - window.innerWidth, 0),
              textLen: (document.querySelector('main')?.innerText || '').length,
            }));
            const ok = info.forbidden && info.overflow === 0 && bucket.appConsoleErrors.length === 0 && bucket.pageErrors.length === 0;
            out.push({ key: 'form', platformFiltered: true, ok, ...info, appConsole: bucket.appConsoleErrors.length, pageErrors: bucket.pageErrors.length });
            continue;
          }
          const root = page.locator(mod.root).first();
          const visible = await root.waitFor({ state: 'visible', timeout: 28000 }).then(() => true).catch(() => false);
          await page.waitForLoadState('networkidle', { timeout: 7000 }).catch(() => {});
          await page.waitForTimeout(2200);
          const ov = await overflow(page);
          const touch = await touchStats(page);
          const http5xx = bucket.apiCalls.filter((c) => c.status >= 500).map((c) => `${c.method} ${c.path} ${c.status}`);
          const ok = visible && ov.overflowPx === 0 && touch.under40Count === 0 && bucket.appConsoleErrors.length === 0 && bucket.pageErrors.length === 0 && bucket.pluginRuntimeRequests.length === 0 && http5xx.length === 0;
          out.push({ key: mod.key, ok, visible, overflowPx: ov.overflowPx, touchTotal: touch.total, under40Count: touch.under40Count, under40: touch.under40.slice(0, 6), appConsole: bucket.appConsoleErrors.length, pageErrors: bucket.pageErrors.length, http5xx });
          if (['catalog', 'org-structure', 'in-app-notification', 'employee', 'inventory'].includes(mod.key)) {
            await snap(page, `retest-f06-${mod.key}-mobile`, `F-06 — ${mod.key} Mobile 390×844: overflow=${ov.overflowPx}, touch <40px=${touch.under40Count} (TR 1.1 retest)`);
          }
        } finally {
          await page.close().catch(() => {});
        }
      }
      const badOverflow = out.filter((o) => o.overflowPx !== undefined && o.overflowPx !== 0);
      assert(badOverflow.length === 0, `mobile overflow offenders: ${JSON.stringify(out)}`);
      const badTouch = out.filter((o) => !o.platformFiltered && !o.ok);
      assert(badTouch.length === 0, `mobile touch/console offenders: ${JSON.stringify(badTouch)}`);
      return out;
    } finally { await ctxM.close().catch(() => {}); }
  });

  await step('F16-703-mobile-nav', 'F-16', 'Mobile nav drawer theme/language controls have stable IDs, switch works, no duplicate ids; hamburger id observation (BUG-703)', async () => {
    const ctxM = await newCtx(browser, 'mobile');
    const page = await ctxM.newPage();
    page.setDefaultTimeout(15000);
    const bucket = newBucket();
    attach(page, bucket);
    try {
      await loginUI(page);
      await page.goto(`${ORIGIN}/dashboard`, { waitUntil: 'domcontentloaded' });
      await page.waitForSelector('#core-topbar', { timeout: 20000 });
      await page.waitForTimeout(1000);
      const hamburger = await page.evaluate(() => {
        const btn = document.querySelector('button[aria-controls="mobile-nav-drawer"]');
        return { exists: !!btn, id: btn?.id || null };
      });
      await page.locator('button[aria-controls="mobile-nav-drawer"]').click();
      await page.waitForSelector('#mobile-nav-drawer-panel', { state: 'visible', timeout: 8000 });
      await page.waitForTimeout(600);
      const ids = {
        panel: await page.locator('#mobile-nav-drawer-panel').count(),
        language: await page.locator('#core-mobile-nav-language').count(),
        theme: await page.locator('#core-mobile-nav-theme-select').count(),
        shape: await page.locator('#core-mobile-nav-theme-shape-select').count(),
        layout: await page.locator('#core-mobile-nav-theme-layout-select').count(),
        modeLight: await page.locator('#core-mobile-nav-theme-mode-light').count(),
        modeDark: await page.locator('#core-mobile-nav-theme-mode-dark').count(),
      };
      for (const [k, v] of Object.entries(ids)) assert(v === 1, `mobile nav drawer id missing: ${k}=${v}`);
      const dup = await duplicateIds(page);
      assert(dup.duplicates.length === 0, `duplicate ids in mobile DOM: ${JSON.stringify(dup.duplicates)}`);
      // theme dark by #id
      await page.click('#core-mobile-nav-theme-mode-dark');
      await page.waitForTimeout(700);
      const cls = await page.evaluate(() => document.documentElement.className);
      assert(/dark/.test(cls), `mobile dark mode not applied: ${cls}`);
      await page.click('#core-mobile-nav-theme-mode-light');
      await page.waitForTimeout(500);
      // language switch by #id
      await page.selectOption('#core-mobile-nav-language', 'en');
      await page.waitForTimeout(700);
      const enText = (await page.locator('#mobile-nav-drawer-panel').innerText()).replace(/\s+/g, ' ');
      await page.selectOption('#core-mobile-nav-language', 'vi');
      await page.waitForTimeout(500);
      await snap(page, 'retest-f16-mobile-nav-drawer-mobile', 'F-16 — Mobile nav drawer: control theme/ngôn ngữ có stable ID (BUG-703 retest)');
      const closeBtn = page.locator('#mobile-nav-drawer-panel button').first();
      await closeBtn.click().catch(() => {});
      await page.waitForTimeout(500);
      assert(bucket.appConsoleErrors.length === 0, `app console errors: ${JSON.stringify(bucket.appConsoleErrors)}`);
      assert(bucket.pageErrors.length === 0, `page errors: ${JSON.stringify(bucket.pageErrors)}`);
      return { hamburger, ids, duplicateIds: dup.duplicates, darkApplied: /dark/.test(cls), languageSwitched: enText.length > 0 };
    } finally { await ctxM.close().catch(() => {}); }
  });

  // ==================== Public form Mobile ====================
  await step('F07-689-3', 'F-07', 'Public form Mobile 390x844: render + fill + submit success, overflow=0, 0 console.error (BUG-689)', async () => {
    const ctxM = await newCtx(browser, 'mobile');
    const page = await ctxM.newPage();
    page.setDefaultTimeout(15000);
    const bucket = newBucket();
    attach(page, bucket);
    try {
      await page.goto(`${ORIGIN}/public/forms/qa-s22-demo/qa-s22-form`, { waitUntil: 'domcontentloaded' });
      await page.waitForSelector('#public-form-element', { state: 'visible', timeout: 30000 });
      await page.waitForSelector('#input-full_name', { state: 'visible', timeout: 15000 });
      await page.waitForTimeout(800);
      const ov0 = await overflow(page);
      assert(ov0.overflowPx === 0, `mobile public form overflow before fill: ${JSON.stringify(ov0)}`);
      await snap(page, 'retest-f07-public-form-mobile', 'F-07 — Public form Mobile 390×844 render op-form-fill, overflow 0 (BUG-689 retest)');
      await page.fill('#input-full_name', 'Người Điền QA Retest Mobile');
      await page.fill('#input-note', 'Submit public form Mobile TR 1.1');
      await page.click('#form-fill-btn-4');
      await page.waitForSelector('#form-fill-btn-1', { state: 'visible', timeout: 15000 });
      await page.waitForTimeout(500);
      const successText = await page.locator('#public-form-element').innerText();
      assert(/Cảm ơn|Thank you/i.test(successText), `mobile success not shown: ${successText.slice(0, 120)}`);
      const ov1 = await overflow(page);
      assert(ov1.overflowPx === 0, `mobile public form overflow after submit: ${JSON.stringify(ov1)}`);
      assert(bucket.appConsoleErrors.length === 0, `app console errors: ${JSON.stringify(bucket.appConsoleErrors)}`);
      assert(bucket.pageErrors.length === 0, `page errors: ${JSON.stringify(bucket.pageErrors)}`);
      assert(bucket.pluginRuntimeRequests.length === 0, 'plugin runtime requests present');
      assert(bucket.apiCalls.some((c) => c.path === '/api/v1/form/public/forms/qa-s22-form' && c.status === 200), 'public view 200 missing');
      assert(bucket.apiCalls.some((c) => c.path === '/api/v1/form/public/forms/qa-s22-form/responses' && c.status === 200), 'public submit 200 missing');
      await snap(page, 'retest-f07-public-form-success-mobile', 'F-07 — Public form Mobile submit thành công, overflow 0 (BUG-689 retest)');
      return { overflowBefore: ov0.overflowPx, overflowAfter: ov1.overflowPx, success: true };
    } finally { await ctxM.close().catch(() => {}); }
  });

} catch (e) {
  log('FATAL ' + String(e && e.stack || e));
  result.fatal = String(e && e.stack || e);
} finally {
  await ensureInventoryActive();
  if (browser) await browser.close().catch(() => {});
}

result.summary = {
  total: steps.length,
  pass: steps.filter((s) => s.result === 'Pass').length,
  fail: steps.filter((s) => s.result === 'Fail').length,
};
writeFileSync(join(ROOT, '.tmp/qa-s22-retest-browser-results.json'), JSON.stringify(result, null, 2));
log('SUMMARY ' + JSON.stringify(result.summary));
process.exit(result.summary.fail === 0 && !result.fatal ? 0 : 1);
