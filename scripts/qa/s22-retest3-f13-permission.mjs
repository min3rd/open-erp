#!/usr/bin/env node
/**
 * Sprint 22 QA retest round 3 (TR-S22-001 1.3) — F-13 / TC-S22-017
 * permission-negative (`core:module:manage`) on a temporary SAAS-mode backend
 * container (`openerp-s22-qa-saas`, http://localhost:8089, separate fresh DB
 * `openerp_qa_saas`), so the main SINGLE_COMPANY tenant `qa-s22-demo` is not
 * touched:
 *   1. POST /api/v1/auth/register/business creates a dedicated tenant + admin.
 *   2. Admin creates role QA_MODULE_VIEWER with only `core:module:read`,
 *      assigns it to the user, removes TENANT_ADMIN from the user.
 *   3. User login: GET /api/v1/tenant/modules 200 (read allowed);
 *      PUT /api/v1/tenant/modules/attendance -> 403 IAM_PERMISSION_DENIED_FUNCTIONAL;
 *      DB tenant_modules stays ACTIVE.
 *   4. UI via main web :8080 with Playwright route forwarding `/api/**` to
 *      http://localhost:8089: `/settings/modules` renders 10 rows with toggle
 *      buttons disabled and tooltip `MODULE_ADMIN_NO_PERMISSION`; drawer confirm
 *      disabled; Desktop 1440x1000 + Mobile 390x844, overflow=0, 0 console.error.
 * Credentials/tokens stay local in gitignored `.tmp/`.
 */
import { writeFileSync } from 'node:fs';
import { join } from 'node:path';
import {
  EVID, EVID_REL, ORIGIN, ROOT, attachTrackers, chromium, createLogger, duplicateIds, newBucket,
  nwCtx, overflow,
} from './s22-retest3-lib.mjs';

const SAAS = 'http://localhost:8089';
const SAAS_DB = 'openerp_qa_saas';
const LOG = join(EVID, 'qa-s22-retest3-f13-permission.log');
const { log, check, info, steps, summarize } = createLogger(LOG);
const evidence = [];
const SAAS_STATE = join(ROOT, '.tmp/qa-s22-r3-saas.json');

async function snap(page, name, caption) {
  const file = join(EVID, `${name}.png`);
  await page.screenshot({ path: file, fullPage: false });
  const rel = `${EVID_REL}/${name}.png`;
  evidence.push({ name, file: rel, caption });
  return rel;
}

async function fj(path, { method = 'GET', body, token, base = SAAS, headers = {} } = {}) {
  const h = { ...headers };
  if (token) h.Authorization = `Bearer ${token}`;
  if (body !== undefined) h['Content-Type'] = 'application/json';
  const res = await fetch(`${base}${path}`, { method, headers: h, body: body === undefined ? undefined : JSON.stringify(body) });
  const text = await res.text();
  let json = null;
  try { json = text ? JSON.parse(text) : null; } catch { /* non-json */ }
  return { status: res.status, json, text };
}

function psqlSaas(sql) {
  const { execFileSync } = require('node:child_process');
  return execFileSync('docker', ['exec', 'openerp-postgres-primary', 'psql', '-U', 'openerp', '-d', SAAS_DB, '-Atc', sql], { encoding: 'utf8' }).trim();
}

function jwtPayload(token) {
  try {
    const part = token.split('.')[1];
    return JSON.parse(Buffer.from(part.replace(/-/g, '+').replace(/_/g, '/'), 'base64').toString('utf8'));
  } catch { return null; }
}

async function main() {
  // ---------- 0. SAAS backend ready ----------
  let ready = null;
  for (let i = 0; i < 40; i++) {
    const r = await fj('/q/health/ready');
    if (r.status === 200 && r.json?.status === 'UP') { ready = r.json; break; }
    await new Promise((res) => setTimeout(res, 4000));
  }
  check('F13-0', 'Temporary SAAS backend :8089 /q/health/ready 200 UP (separate DB openerp_qa_saas, OPENERP_DEPLOYMENT_MODE=SAAS)', Boolean(ready),
    { status: ready?.status || null, checks: (ready?.checks || []).map((c) => ({ name: c.name, status: c.status })) });
  if (!ready) process.exit(1);

  const st0 = await fj('/api/v1/setup/status');
  check('F13-1', 'SaaS setup status NOT_INSTALLED / mode SAAS (business registration open; main SINGLE_COMPANY tenant untouched)', st0.status === 200 && st0.json?.data?.mode === 'SAAS', { status: st0.status, code: st0.json?.code, mode: st0.json?.data?.mode, state: st0.json?.data?.state });

  // ---------- 1. register/business -> tenant + TENANT_ADMIN user ----------
  const stamp = Date.now().toString(36);
  const slug = `qa-s22-saas-${stamp}`;
  const email = `qa-s22-saas-admin-${stamp}@example.com`;
  const password = `Qa!Saas-${stamp}-X9z`;
  const reg = await fj('/api/v1/auth/register/business', {
    method: 'POST',
    body: {
      admin: { full_name: 'QA SaaS Admin', email, password },
      tenant: { name: `QA SaaS ${stamp}`, slug, currency: 'VND' },
    },
  });
  const regData = reg.json?.data || {};
  check('F13-2', 'POST /api/v1/auth/register/business -> 201 AUTH_BUSINESS_REGISTER_SUCCESS creates tenant + admin user', reg.status === 201 && reg.json?.code === 'AUTH_BUSINESS_REGISTER_SUCCESS' && Boolean(regData.tenant_id) && Boolean(regData.user_id) && regData.role === 'TENANT_ADMIN',
    { status: reg.status, code: reg.json?.code, tenantId: regData.tenant_id, tenantSlug: regData.tenant_slug, userId: regData.user_id, role: regData.role });
  if (reg.status !== 201) process.exit(1);
  const tenantId = regData.tenant_id;
  const userId = regData.user_id;

  const login0 = await fj('/api/v1/auth/login', { method: 'POST', body: { email, password } });
  const adminToken = login0.json?.data?.access_token;
  check('F13-3', 'New tenant admin login -> 200 AUTH_LOGIN_SUCCESS role TENANT_ADMIN tenant slug', login0.status === 200 && Boolean(adminToken) && login0.json?.data?.user?.role === 'TENANT_ADMIN' && login0.json?.data?.user?.tenant_slug === slug,
    { status: login0.status, code: login0.json?.code, role: login0.json?.data?.user?.role, tenantSlug: login0.json?.data?.user?.tenant_slug, hasToken: Boolean(adminToken) });
  if (!adminToken) process.exit(1);

  // ---------- 2. Roles: create viewer role (core:module:read only), assign, remove TENANT_ADMIN ----------
  const roles = await fj('/api/v1/iam/roles?page=0&size=100', { token: adminToken });
  const roleItems = roles.json?.data?.items || [];
  const tenantAdminRole = roleItems.find((r) => r.code === 'TENANT_ADMIN');
  check('F13-4', 'GET /api/v1/iam/roles lists seeded system roles incl. TENANT_ADMIN', roles.status === 200 && Boolean(tenantAdminRole?.id), { status: roles.status, count: roleItems.length, codes: roleItems.map((r) => r.code).slice(0, 20) });

  const roleCode = 'QA_MODULE_VIEWER';
  const roleCreate = await fj('/api/v1/iam/roles', { method: 'POST', token: adminToken, body: { code: roleCode, name: 'QA Module Viewer', description: 'QA S22 retest 1.3 viewer role (core:module:read only)' } });
  const viewerRoleId = roleCreate.json?.data?.id;
  check('F13-5', 'POST /api/v1/iam/roles creates QA_MODULE_VIEWER role', (roleCreate.status === 200 || roleCreate.status === 201) && Boolean(viewerRoleId), { status: roleCreate.status, code: roleCreate.json?.code, roleId: viewerRoleId });

  const perms = await fj('/api/v1/iam/permissions', { token: adminToken });
  const permItems = perms.json?.data?.items || perms.json?.data || [];
  const moduleReadPerm = permItems.find((p) => p.code === 'core:module:read');
  const moduleManagePerm = permItems.find((p) => p.code === 'core:module:manage');
  check('F13-6', 'GET /api/v1/iam/permissions exposes core:module:read and core:module:manage', perms.status === 200 && Boolean(moduleReadPerm?.id || moduleReadPerm?.code) && Boolean(moduleManagePerm?.id || moduleManagePerm?.code),
    { status: perms.status, count: permItems.length, readId: moduleReadPerm?.id, readCode: moduleReadPerm?.code, manageId: moduleManagePerm?.id, manageCode: moduleManagePerm?.code });

  const readEntry = moduleReadPerm?.id || moduleReadPerm?.code;
  const setPerms = await fj(`/api/v1/iam/roles/${viewerRoleId}/permissions`, { method: 'PUT', token: adminToken, body: { permission_ids: [readEntry] } });
  check('F13-7', 'PUT /api/v1/iam/roles/{viewer}/permissions grants only core:module:read', setPerms.status === 200 && setPerms.json?.data?.total_permissions_granted === 1, { status: setPerms.status, code: setPerms.json?.code, data: setPerms.json?.data });

  const assignViewer = await fj(`/api/v1/iam/users/${userId}/roles`, { method: 'POST', token: adminToken, body: { role_ids: [viewerRoleId] } });
  check('F13-8', 'POST /api/v1/iam/users/{userId}/roles assigns QA_MODULE_VIEWER', assignViewer.status === 200 && assignViewer.json?.data?.assigned_roles_count === 1, { status: assignViewer.status, code: assignViewer.json?.code, data: assignViewer.json?.data });

  const removeAdmin = await fj(`/api/v1/iam/users/${userId}/roles/${tenantAdminRole.id}`, { method: 'DELETE', token: adminToken });
  check('F13-9', 'DELETE /api/v1/iam/users/{userId}/roles/{TENANT_ADMIN} removes TENANT_ADMIN from test user', removeAdmin.status === 200, { status: removeAdmin.status, code: removeAdmin.json?.code });

  const urDb = psqlSaas(`select (select count(*) from user_roles where user_id='${userId}' and role_id='${tenantAdminRole.id}')||'|'||(select count(*) from user_roles where user_id='${userId}' and role_id='${viewerRoleId}')||'|'||(select count(*) from user_roles where user_id='${userId}')`);
  const [urAdminCount, urViewerCount, urTotal] = urDb.split('|');
  check('F13-10', 'User roles after change: TENANT_ADMIN removed (0), QA_MODULE_VIEWER assigned (1), total user_roles=1', urAdminCount === '0' && urViewerCount === '1' && urTotal === '1', { db: urDb, tenantAdminCount: urAdminCount, viewerCount: urViewerCount, total: urTotal });

  // ---------- 3. Login as restricted user; API negative ----------
  const login1 = await fj('/api/v1/auth/login', { method: 'POST', body: { email, password } });
  const userToken = login1.json?.data?.access_token;
  const claims = userToken ? jwtPayload(userToken) : null;
  const functional = claims?.functional_permissions || claims?.permissions || [];
  check('F13-11', 'Restricted user login -> 200; JWT functional_permissions has core:module:read but not core:module:manage', login1.status === 200 && Boolean(userToken) && Array.isArray(functional) && functional.includes('core:module:read') && !functional.includes('core:module:manage'),
    { status: login1.status, code: login1.json?.code, functionalPermissions: functional.slice(0, 12), hasModuleRead: functional.includes('core:module:read'), hasModuleManage: functional.includes('core:module:manage') });

  const tmList = await fj('/api/v1/tenant/modules', { token: userToken });
  check('F13-12', 'GET /api/v1/tenant/modules with core:module:read -> 200 (10 modules)', tmList.status === 200 && (tmList.json?.data?.items || []).length === 10, { status: tmList.status, code: tmList.json?.code, count: tmList.json?.data?.items?.length });

  const tmPut = await fj('/api/v1/tenant/modules/attendance', { method: 'PUT', token: userToken, body: { status: 'INACTIVE', expected_version: 0 } });
  check('F13-13', 'PUT /api/v1/tenant/modules/attendance without core:module:manage -> 403 IAM_PERMISSION_DENIED_FUNCTIONAL (no mutation)', tmPut.status === 403 && tmPut.json?.code === 'IAM_PERMISSION_DENIED_FUNCTIONAL',
    { status: tmPut.status, code: tmPut.json?.code, message: tmPut.json?.message, errors: tmPut.json?.errors });
  const dbRows = psqlSaas(`select string_agg(module_key||':'||status, ',' order by module_key) from tenant_modules where tenant_id='${tenantId}'`);
  check('F13-14', 'DB tenant_modules for SaaS tenant stays 10/10 ACTIVE after denied PUT', (dbRows.match(/:ACTIVE/g) || []).length === 10, { modules: dbRows });

  // ---------- 4. UI Desktop + Mobile (web :8080, /api/** forwarded to :8089) ----------
  async function setupRoute(page) {
    await page.route('**/api/**', async (route) => {
      const req = route.request();
      const u = new URL(req.url());
      if (!req.url().startsWith(`${ORIGIN}/api/`)) { await route.continue(); return; }
      const target = `${SAAS}${u.pathname}${u.search}`;
      try {
        const response = await route.fetch({ url: target });
        await route.fulfill({ response });
      } catch (e) {
        await route.abort('failed');
      }
    });
  }

  async function runUi(mode, namePrefix) {
    const ctx = await nwCtx(browser, mode);
    const page = await ctx.newPage();
    page.setDefaultTimeout(25000);
    const bucket = newBucket();
    attachTrackers(page, bucket);
    await setupRoute(page);
    await page.goto(`${ORIGIN}/login`, { waitUntil: 'domcontentloaded' });
    await page.waitForSelector('#auth-login-email', { timeout: 30000 });
    await page.fill('#auth-login-email', email);
    await page.fill('#auth-login-password', password);
    await page.click('#auth-login-submit');
    await page.waitForURL((u) => !u.pathname.startsWith('/login'), { timeout: 30000 });
    await page.waitForLoadState('networkidle', { timeout: 8000 }).catch(() => {});
    await page.goto(`${ORIGIN}/settings/modules`, { waitUntil: 'domcontentloaded' });
    await page.waitForSelector('#module-admin-screen', { state: 'visible', timeout: 30000 });
    await page.waitForSelector('tr[id^="module-admin-row-"]', { timeout: 20000 });
    await page.waitForTimeout(1500);
    const rows = await page.locator('tr[id^="module-admin-row-"]').evaluateAll((els) => els.map((e) => e.id));
    const toggle = await page.evaluate(() => {
      const el = document.querySelector('#module-admin-toggle-attendance');
      if (!el) return null;
      return { id: el.id, disabled: el.disabled === true || el.getAttribute('aria-disabled') === 'true', title: el.getAttribute('title'), text: (el.textContent || '').trim().replace(/\s+/g, ' '), tag: el.tagName.toLowerCase() };
    });
    const ov = await overflow(page);
    const dup = await duplicateIds(page);
    await page.screenshot({ path: join(EVID, `${namePrefix}-module-admin-no-permission-${mode === 'mobile' ? 'mobile' : 'desktop'}.png`), fullPage: false });
    evidence.push({ name: `${namePrefix}-module-admin-no-permission-${mode === 'mobile' ? 'mobile' : 'desktop'}`, file: `${EVID_REL}/${namePrefix}-module-admin-no-permission-${mode === 'mobile' ? 'mobile' : 'desktop'}.png`, caption: `F-13 restricted user: /settings/modules toggle disabled + tooltip (${mode === 'mobile' ? 'Mobile 390×844' : 'Desktop 1440×1000'})` });

    // drawer via URL state ?drawer=toggle&module=attendance -> confirm disabled + tooltip
    await page.goto(`${ORIGIN}/settings/modules?drawer=toggle&module=attendance`, { waitUntil: 'domcontentloaded' });
    await page.waitForSelector('#module-admin-screen', { state: 'visible', timeout: 30000 });
    await page.waitForSelector('#module-admin-drawer', { state: 'visible', timeout: 15000 });
    await page.waitForTimeout(900);
    const confirm = await page.evaluate(() => {
      const el = document.querySelector('#module-admin-drawer-confirm');
      if (!el) return null;
      return { disabled: el.disabled === true || el.getAttribute('aria-disabled') === 'true', title: el.getAttribute('title'), text: (el.textContent || '').trim().replace(/\s+/g, ' ') };
    });
    const ovDrawer = await overflow(page);
    const dupDrawer = await duplicateIds(page);
    await page.screenshot({ path: join(EVID, `${namePrefix}-drawer-confirm-disabled-${mode === 'mobile' ? 'mobile' : 'desktop'}.png`), fullPage: false });
    evidence.push({ name: `${namePrefix}-drawer-confirm-disabled-${mode === 'mobile' ? 'mobile' : 'desktop'}`, file: `${EVID_REL}/${namePrefix}-drawer-confirm-disabled-${mode === 'mobile' ? 'mobile' : 'desktop'}.png`, caption: `F-13 restricted user: drawer xác nhận toggle disabled + tooltip (${mode === 'mobile' ? 'Mobile 390×844' : 'Desktop 1440×1000'})` });
    const result = { rows: rows.length, toggle, confirm, overflow: ov.overflowPx, overflowDrawer: ovDrawer.overflowPx, duplicateIds: dup.duplicates, duplicateIdsDrawer: dupDrawer.duplicates, appConsole: bucket.appConsoleErrors.length, pageErrors: bucket.pageErrors.length, networkLogs: bucket.consoleNetworkLogs.length };
    await ctx.close();
    return result;
  }

  const browser = await chromium.launch({ headless: true });
  try {
    const d = await runUi('desktop', 'r3-f13');
    check('F13-15', 'UI Desktop 1440x1000 restricted user: /settings/modules renders 10 module rows; toggle attendance disabled + localized tooltip MODULE_ADMIN_NO_PERMISSION; drawer confirm disabled; 0 app console.error', d.rows === 10 && d.toggle?.disabled === true && Boolean(d.toggle?.title) && !/MODULE_ADMIN_[A-Z_]+/.test(d.toggle?.title || '') && d.confirm?.disabled === true && Boolean(d.confirm?.title) && !/MODULE_ADMIN_[A-Z_]+/.test(d.confirm?.title || '') && d.appConsole === 0 && d.pageErrors === 0,
      { rows: d.rows, toggle: d.toggle, confirm: d.confirm, appConsole: d.appConsole, pageErrors: d.pageErrors, duplicateIds: d.duplicateIds });
    const m = await runUi('mobile', 'r3-f13');
    check('F13-16', 'UI Mobile 390x844 restricted user: /settings/modules 10 rows, toggle disabled + tooltip, drawer confirm disabled, overflow=0, 0 app console.error', m.rows === 10 && m.toggle?.disabled === true && Boolean(m.toggle?.title) && m.confirm?.disabled === true && m.overflow === 0 && m.overflowDrawer === 0 && m.appConsole === 0 && m.pageErrors === 0,
      { rows: m.rows, toggle: m.toggle, confirm: m.confirm, overflow: m.overflow, overflowDrawer: m.overflowDrawer, appConsole: m.appConsole, pageErrors: m.pageErrors, duplicateIds: m.duplicateIds });
  } finally {
    await browser.close().catch(() => {});
  }

  // ---------- 5. record state locally (no secrets in logs/docs) ----------
  writeFileSync(SAAS_STATE, JSON.stringify({ tenantId, userId, slug, email }, null, 2), { mode: 0o600 });
  info('F13-17', 'Temporary SAAS backend/DB isolated from main SINGLE_COMPANY stack: container openerp-s22-qa-saas + DB openerp_qa_saas will be removed after this run; main tenant qa-s22-demo untouched', { tenantId, tenantSlug: slug, email });
  writeFileSync(join(ROOT, '.tmp/s22-retest3-f13-results.json'), JSON.stringify({ steps, evidence, summary: summarize() }, null, 2));
  log(`SUMMARY ${JSON.stringify(summarize())}`);
  process.exit(summarize().fail === 0 ? 0 : 1);
}

import { createRequire } from 'node:module';
const require = createRequire(import.meta.url);

main().catch((e) => {
  log(`FATAL ${String((e && e.stack) || e)}`);
  try { writeFileSync(join(ROOT, '.tmp/s22-retest3-f13-results.json'), JSON.stringify({ steps, evidence, fatal: String((e && e.stack) || e), summary: summarize() }, null, 2)); } catch { /* ignore */ }
  process.exit(1);
});
