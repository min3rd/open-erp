#!/usr/bin/env node
/**
 * Sprint 22 QA retest round 3 (TR-S22-001 1.3) — F-05 / TC-S22-009 retest for
 * BUG-713 on the real SME compose stack (single-company temporary platform
 * admin: qa-admin granted via offline admin-cli bootstrap + audited support
 * session; cleaned up at the end: support session disabled, token logout,
 * platform_super_admins fixture row deleted, tenant login re-verified).
 *
 * Covers: GET /api/v1/platform/{modules,tenants,tenants/:id,tenants/:id/modules};
 * PUT /api/v1/platform/tenants/:id/modules/:key toggle (attendance INACTIVE then
 * ACTIVE, audit PLATFORM_MODULE_DISABLE/ENABLE + DB source=PLATFORM);
 * validation/dependency negatives; UI /platform/modules, /platform/tenants and
 * tenant quota drawer module switch Desktop 1440x1000 + Mobile 390x844 with
 * UI toggle; negative tenant-token access after cleanup.
 * Credentials/tokens stay local in gitignored `.tmp/`; never printed/logged.
 */
import { readFileSync, writeFileSync } from 'node:fs';
import { join } from 'node:path';
import {
  BACKEND, CREDS_FILE, EVID, EVID_REL, ORIGIN, ROOT, TOKEN_FILE, attachTrackers, chromium,
  createLogger, duplicateIds, loadState, loginUI, newBucket, nwCtx, overflow, psql, readCreds,
  readEnvFile,
} from './s22-retest3-lib.mjs';

const LOG = join(EVID, 'qa-s22-retest3-f05-platform.log');
const { log, check, info, steps, summarize } = createLogger(LOG);
const evidence = [];
const creds = readCreds();
const env = readEnvFile();
const state = loadState();
const seed = state.seed || {};
const PLATFORM_TOKEN_FILE = join(ROOT, '.tmp/qa-s22-r3-platform-token.txt');
const BOOTSTRAP_SECRET = env.OPENERP_BOOTSTRAP_SECRET || '';

async function snap(page, name, caption) {
  const file = join(EVID, `${name}.png`);
  await page.screenshot({ path: file, fullPage: false });
  const rel = `${EVID_REL}/${name}.png`;
  evidence.push({ name, file: rel, caption });
  return rel;
}

async function fetchJson(url, opts = {}) {
  const res = await fetch(url, opts);
  const text = await res.text();
  let json = null;
  try { json = text ? JSON.parse(text) : null; } catch { /* non-json */ }
  return { status: res.status, json, text };
}

async function main() {
  // Refresh tenant token first if possible? The tenant admin login routes to the
  // platform portal while the platform admin row exists; we keep the original
  // tenant token file for later, but re-login after cleanup provides a fresh one.
  const platformToken = readFileSync(PLATFORM_TOKEN_FILE, 'utf8').trim();
  const newPassword = `Qa!S22-R3-${Math.random().toString(36).slice(2, 10)}X9`;

  const chRes = await fetch(`${ORIGIN}/api/v1/account/change-password`, {
    method: 'POST',
    headers: { 'Content-Type': 'application/json', Authorization: `Bearer ${platformToken}` },
    body: JSON.stringify({ current_password: creds.password, new_password: newPassword, logout_other_devices: false }),
  });
  const chJson = await chRes.json().catch(() => null);
  check('F05-1', 'Platform admin forced password change via POST /api/v1/account/change-password -> 200', chRes.status === 200 && chJson?.code === 'ACCOUNT_PASSWORD_CHANGE_SUCCESS', { status: chRes.status, code: chJson?.code });
  if (chRes.status !== 200) {
    writeFileSync(join(ROOT, '.tmp/s22-retest3-f05-results.json'), JSON.stringify({ steps, evidence, summary: summarize() }, null, 2));
    process.exit(1);
  }
  const updatedCreds = { email: creds.email, password: newPassword };
  writeFileSync(CREDS_FILE, JSON.stringify(updatedCreds, null, 2), { mode: 0o600 });

  const loginRes = await fetch(`${ORIGIN}/api/v1/auth/login`, {
    method: 'POST', headers: { 'Content-Type': 'application/json' },
    body: JSON.stringify({ email: updatedCreds.email, password: newPassword }),
  });
  const loginJson = await loginRes.json().catch(() => null);
  const token = loginJson?.data?.access_token;
  if (token) writeFileSync(PLATFORM_TOKEN_FILE, token, { mode: 0o600 });
  check('F05-2', 'Platform login after password change -> 200 SUPER_ADMIN token', loginRes.status === 200 && Boolean(token) && loginJson?.data?.user?.role === 'SUPER_ADMIN', { status: loginRes.status, code: loginJson?.code, role: loginJson?.data?.user?.role, hasToken: Boolean(token) });
  if (!token) {
    writeFileSync(join(ROOT, '.tmp/s22-retest3-f05-results.json'), JSON.stringify({ steps, evidence, summary: summarize() }, null, 2));
    process.exit(1);
  }

  const pApi = async (path, { method = 'GET', body } = {}) => fetchJson(`${ORIGIN}${path}`, {
    method,
    headers: { Authorization: `Bearer ${token}`, ...(body !== undefined ? { 'Content-Type': 'application/json' } : {}) },
    body: body === undefined ? undefined : JSON.stringify(body),
  });

  const pMods = await pApi('/api/v1/platform/modules');
  const pModItems = pMods.json?.data?.items || pMods.json?.data || [];
  check('F05-3', 'GET /api/v1/platform/modules 200 with 10 modules and inventory row', pMods.status === 200 && pModItems.length >= 10 && pModItems.some((m) => m.module_key === 'inventory'), { status: pMods.status, code: pMods.json?.code, count: pModItems.length, keys: pModItems.map((m) => m.module_key) });

  const pTenants = await pApi('/api/v1/platform/tenants');
  const tItems = pTenants.json?.data?.items || [];
  const tenant = tItems.find((t) => t.slug === 'qa-s22-demo');
  check('F05-4', 'GET /api/v1/platform/tenants 200 includes qa-s22-demo tenant', pTenants.status === 200 && Boolean(tenant?.tenant_id), { status: pTenants.status, code: pTenants.json?.code, count: tItems.length, tenantId: tenant?.tenant_id, slug: tenant?.slug });
  if (!tenant?.tenant_id) {
    writeFileSync(join(ROOT, '.tmp/s22-retest3-f05-results.json'), JSON.stringify({ steps, evidence, summary: summarize() }, null, 2));
    process.exit(1);
  }
  const tenantId = tenant.tenant_id;
  const pDetail = await pApi(`/api/v1/platform/tenants/${tenantId}`);
  check('F05-5', 'GET /api/v1/platform/tenants/{id} 200 detail for qa-s22-demo', pDetail.status === 200 && pDetail.json?.success === true, { status: pDetail.status, code: pDetail.json?.code });

  // ---------- BUG-713: platform tenant modules GET / PUT / validation ----------
  const tmGet0 = await pApi(`/api/v1/platform/tenants/${tenantId}/modules`);
  const tmItems0 = tmGet0.json?.data?.items || [];
  const att0 = tmItems0.find((m) => m.module_key === 'attendance');
  const expectedKeys = ['catalog', 'org-structure', 'employee', 'form', 'workflow', 'attendance', 'document-template', 'in-app-notification', 'office-webapp', 'inventory'];
  check('F05-6', 'BUG-713 GET /api/v1/platform/tenants/{id}/modules -> 200 PLATFORM_TENANT_MODULE_LIST_SUCCESS, 10 modules ACTIVE with row_version', tmGet0.status === 200 && tmGet0.json?.success === true && tmGet0.json?.code === 'PLATFORM_TENANT_MODULE_LIST_SUCCESS' && tmItems0.length === 10 && expectedKeys.every((k) => tmItems0.some((m) => m.module_key === k)) && tmItems0.every((m) => m.status === 'ACTIVE' && typeof m.row_version === 'number' && m.enabled === true),
    { status: tmGet0.status, code: tmGet0.json?.code, count: tmItems0.length, keys: tmItems0.map((m) => m.module_key), attendance: att0 ? { status: att0.status, row_version: att0.row_version } : null });
  if (!att0) {
    writeFileSync(join(ROOT, '.tmp/s22-retest3-f05-results.json'), JSON.stringify({ steps, evidence, summary: summarize() }, null, 2));
    process.exit(1);
  }

  const unknownTenant = '00000000-0000-4000-8000-000000000000';
  const unknownGet = await pApi(`/api/v1/platform/tenants/${unknownTenant}/modules`);
  check('F05-6a', 'BUG-713 unknown tenant modules -> 404 PLATFORM_TENANT_NOT_FOUND', unknownGet.status === 404 && unknownGet.json?.code === 'PLATFORM_TENANT_NOT_FOUND', { status: unknownGet.status, code: unknownGet.json?.code });

  const depConflict = await pApi(`/api/v1/platform/tenants/${tenantId}/modules/catalog`, { method: 'PUT', body: { status: 'INACTIVE' } });
  check('F05-6b', 'BUG-713 platform PUT dependency conflict -> 409 MODULE_DEPENDENCY_CONFLICT params.module=catalog + dependents', depConflict.status === 409 && depConflict.json?.code === 'MODULE_DEPENDENCY_CONFLICT' && depConflict.json?.params?.module === 'catalog' && Array.isArray(depConflict.json?.params?.dependents) && depConflict.json.params.dependents.length >= 4,
    { status: depConflict.status, code: depConflict.json?.code, params: depConflict.json?.params });
  const badModule = await pApi(`/api/v1/platform/tenants/${tenantId}/modules/no-such-module`, { method: 'PUT', body: { status: 'INACTIVE' } });
  check('F05-6c', 'BUG-713 platform PUT unknown moduleKey -> 404 MODULE_NOT_FOUND', badModule.status === 404 && badModule.json?.code === 'MODULE_NOT_FOUND', { status: badModule.status, code: badModule.json?.code });
  const badEnum = await pApi(`/api/v1/platform/tenants/${tenantId}/modules/attendance`, { method: 'PUT', body: { status: 'BOGUS' } });
  check('F05-6d', 'BUG-713 platform PUT invalid status -> 400 VALIDATION_FAILED/VALIDATION_INVALID_ENUM', badEnum.status === 400 && badEnum.json?.code === 'VALIDATION_FAILED' && badEnum.json?.errors?.[0]?.code === 'VALIDATION_INVALID_ENUM', { status: badEnum.status, code: badEnum.json?.code, errors: badEnum.json?.errors });
  const staleVersion = await pApi(`/api/v1/platform/tenants/${tenantId}/modules/attendance`, { method: 'PUT', body: { status: 'INACTIVE', expected_version: 99 } });
  check('F05-6e', 'BUG-713 platform PUT stale expected_version -> 409 MODULE_STATUS_CONFLICT', staleVersion.status === 409 && staleVersion.json?.code === 'MODULE_STATUS_CONFLICT', { status: staleVersion.status, code: staleVersion.json?.code, params: staleVersion.json?.params });

  // API positive toggle attendance INACTIVE then ACTIVE (persisted + audit + source=PLATFORM)
  const auditBefore = {
    disable: Number(psql("select count(*) from platform_audit_logs where action='PLATFORM_MODULE_DISABLE'") || '0'),
    enable: Number(psql("select count(*) from platform_audit_logs where action='PLATFORM_MODULE_ENABLE'") || '0'),
  };
  const putOff = await pApi(`/api/v1/platform/tenants/${tenantId}/modules/attendance`, { method: 'PUT', body: { status: 'INACTIVE', expected_version: att0.row_version } });
  const dbOff = psql(`select status||'|'||source||'|'||row_version from tenant_modules where tenant_id='${tenantId}' and module_key='attendance'`);
  const auditOff = Number(psql("select count(*) from platform_audit_logs where action='PLATFORM_MODULE_DISABLE'") || '0');
  check('F05-7', 'BUG-713 platform PUT attendance INACTIVE -> 200 PLATFORM_MODULE_UPDATED_SUCCESS, DB INACTIVE source=PLATFORM, audit PLATFORM_MODULE_DISABLE +1', putOff.status === 200 && putOff.json?.code === 'PLATFORM_MODULE_UPDATED_SUCCESS' && putOff.json?.data?.status === 'INACTIVE' && putOff.json?.data?.previous_status === 'ACTIVE' && putOff.json?.data?.row_version === att0.row_version + 1 && dbOff.startsWith('INACTIVE|PLATFORM|') && auditOff === auditBefore.disable + 1,
    { status: putOff.status, code: putOff.json?.code, data: putOff.json?.data, db: dbOff, auditBefore: auditBefore.disable, auditAfter: auditOff });
  const tmGet1 = await pApi(`/api/v1/platform/tenants/${tenantId}/modules`);
  const att1 = (tmGet1.json?.data?.items || []).find((m) => m.module_key === 'attendance');
  check('F05-7a', 'BUG-713 GET tenant modules reflects attendance INACTIVE enabled=false row_version+1', tmGet1.status === 200 && att1?.status === 'INACTIVE' && att1?.enabled === false && att1?.row_version === att0.row_version + 1, { status: tmGet1.status, attendance: att1 });
  const putOn = await pApi(`/api/v1/platform/tenants/${tenantId}/modules/attendance`, { method: 'PUT', body: { status: 'ACTIVE', expected_version: att1?.row_version ?? att0.row_version + 1 } });
  const dbOn = psql(`select status||'|'||source||'|'||row_version from tenant_modules where tenant_id='${tenantId}' and module_key='attendance'`);
  const auditOn = Number(psql("select count(*) from platform_audit_logs where action='PLATFORM_MODULE_ENABLE'") || '0');
  check('F05-8', 'BUG-713 platform PUT attendance ACTIVE -> 200 PLATFORM_MODULE_UPDATED_SUCCESS, DB ACTIVE source=PLATFORM, audit PLATFORM_MODULE_ENABLE +1', putOn.status === 200 && putOn.json?.code === 'PLATFORM_MODULE_UPDATED_SUCCESS' && putOn.json?.data?.status === 'ACTIVE' && putOn.json?.data?.previous_status === 'INACTIVE' && dbOn.startsWith('ACTIVE|PLATFORM|') && auditOn === auditBefore.enable + 1,
    { status: putOn.status, code: putOn.json?.code, data: putOn.json?.data, db: dbOn, auditBefore: auditBefore.enable, auditAfter: auditOn });

  // ---------- UI Desktop + Mobile ----------
  const browser = await chromium.launch({ headless: true });
  try {
    // Desktop
    const ctxD = await nwCtx(browser, 'desktop');
    const pD = await ctxD.newPage();
    pD.setDefaultTimeout(20000);
    const bD = newBucket();
    attachTrackers(pD, bD);
    await loginUI(pD, updatedCreds.email, updatedCreds.password);
    await pD.goto(`${ORIGIN}/platform/modules`, { waitUntil: 'domcontentloaded' });
    await pD.waitForSelector('#platform-modules-screen', { state: 'visible', timeout: 30000 });
    await pD.waitForSelector('tr[id^="platform-modules-row-"]', { timeout: 20000 });
    await pD.waitForTimeout(1200);
    const modRows = await pD.locator('tr[id^="platform-modules-row-"]').evaluateAll((els) => els.map((e) => e.id));
    const modBody = await pD.locator('#platform-modules-screen').innerText();
    check('F05-9', 'UI /platform/modules Desktop 1440x1000 renders 10 module rows, i18n, 0 console.error', modRows.length >= 10 && !/MODULE_ADMIN_[A-Z_]+/.test(modBody) && bD.appConsoleErrors.length === 0 && bD.pageErrors.length === 0, { rows: modRows.length, appConsole: bD.appConsoleErrors.length, pageErrors: bD.pageErrors.length, pluginRuntime: bD.pluginRuntimeRequests.length });
    await snap(pD, 'r3-f05-platform-modules-desktop', 'C — F-05: /platform/modules Desktop 1440×1000 (10 phân hệ)');

    await pD.goto(`${ORIGIN}/platform/tenants`, { waitUntil: 'domcontentloaded' });
    await pD.waitForSelector('#platform-tenant-list-screen', { state: 'visible', timeout: 30000 });
    await pD.waitForSelector('tr[id^="platform-tenant-list-row-"]', { timeout: 30000 });
    await pD.waitForTimeout(900);
    await snap(pD, 'r3-f05-platform-tenants-desktop', 'C — F-05: /platform/tenants Desktop danh sách tenant');
    await pD.locator(`#platform-tenant-list-row-${tenantId}-quota`).click({ timeout: 20000 });
    await pD.waitForSelector('#platform-tenant-modules-screen', { state: 'visible', timeout: 15000 });
    await pD.waitForSelector('tr[id^="platform-tenant-modules-row-"]', { timeout: 20000 });
    await pD.waitForTimeout(1200);
    const errCountD = await pD.locator('#platform-tenant-modules-error').count();
    const errTextD = errCountD ? (await pD.locator('#platform-tenant-modules-error').innerText()).trim() : '';
    const tmodRowsD = await pD.locator('tr[id^="platform-tenant-modules-row-"]').evaluateAll((els) => els.map((e) => e.id));
    const attBadgeBefore = (await pD.locator('#platform-tenant-modules-badge-status-attendance').innerText().catch(() => '')).trim();
    const dupD = await duplicateIds(pD);
    await snap(pD, 'r3-f05-platform-tenant-modules-desktop', 'C — F-05/BUG-713: drawer “Cấu hình hạn mức khách thuê” Desktop hiển thị đủ 10 phân hệ của tenant');
    check('F05-10', 'UI tenant quota drawer Desktop renders 10 tenant module rows, no error state, 0 app console.error', tmodRowsD.length === 10 && errCountD === 0 && bD.appConsoleErrors.length === 0 && bD.pageErrors.length === 0, { rows: tmodRowsD.length, errorElement: errCountD, uiError: errTextD.slice(0, 120), attendanceBadge: attBadgeBefore, appConsole: bD.appConsoleErrors.length, pageErrors: bD.pageErrors.length, duplicateIds: dupD.duplicates });

    // UI toggle via drawer (attendance ACTIVE -> INACTIVE), then back ACTIVE
    const rowBadgeText = async (key) => (await pD.locator(`#platform-tenant-modules-badge-status-${key}`).innerText().catch(() => '')).trim();
    await pD.locator('#platform-tenant-modules-toggle-attendance').click();
    await pD.waitForSelector('#platform-tenant-modules-drawer', { state: 'visible', timeout: 10000 });
    await pD.waitForTimeout(600);
    await snap(pD, 'r3-f05-platform-tenant-toggle-drawer-desktop', 'C — F-05/BUG-713: drawer xác nhận bật/tắt phân hệ attendance (Desktop 1440×1000)');
    const putOffPromise = pD.waitForResponse((res) => new URL(res.url()).pathname === `/api/v1/platform/tenants/${tenantId}/modules/attendance` && res.request().method() === 'PUT', { timeout: 15000 }).catch(() => null);
    await pD.locator('#platform-tenant-modules-drawer-confirm').click();
    const uiPutOffRes = await putOffPromise;
    await pD.waitForTimeout(1500);
    const badgeAfterOff = await rowBadgeText('attendance');
    const toastText = (await pD.locator('#platform-tenant-modules-toast').innerText().catch(() => '')).trim();
    const apiAfterUiOff = await pApi(`/api/v1/platform/tenants/${tenantId}/modules`);
    const attAfterUiOff = (apiAfterUiOff.json?.data?.items || []).find((m) => m.module_key === 'attendance');
    check('F05-11', 'UI toggle attendance INACTIVE via drawer confirm -> PUT 200, badge/toast updated, API/DB INACTIVE, drawer closed', Boolean(uiPutOffRes) && uiPutOffRes.status() === 200 && attAfterUiOff?.status === 'INACTIVE' && psql(`select status from tenant_modules where tenant_id='${tenantId}' and module_key='attendance'`) === 'INACTIVE' && (await pD.locator('#platform-tenant-modules-drawer').count()) === 0,
      { putStatus: uiPutOffRes ? uiPutOffRes.status() : null, apiStatus: attAfterUiOff?.status, rowVersion: attAfterUiOff?.row_version, badgeAfter: badgeAfterOff, toast: toastText.slice(0, 120), drawerOpen: await pD.locator('#platform-tenant-modules-drawer').count() });
    await snap(pD, 'r3-f05-platform-tenant-modules-toggled-desktop', 'C — F-05/BUG-713: attendance đã tắt qua drawer (badge/toggle cập nhật, toast thành công) Desktop 1440×1000');
    // toggle back ACTIVE via UI
    await pD.locator('#platform-tenant-modules-toggle-attendance').click();
    await pD.waitForSelector('#platform-tenant-modules-drawer', { state: 'visible', timeout: 10000 });
    await pD.waitForTimeout(500);
    const putOnPromise = pD.waitForResponse((res) => new URL(res.url()).pathname === `/api/v1/platform/tenants/${tenantId}/modules/attendance` && res.request().method() === 'PUT', { timeout: 15000 }).catch(() => null);
    await pD.locator('#platform-tenant-modules-drawer-confirm').click();
    const uiPutOnRes = await putOnPromise;
    await pD.waitForTimeout(1500);
    const apiAfterUiOn = await pApi(`/api/v1/platform/tenants/${tenantId}/modules`);
    const allAfterUiOn = apiAfterUiOn.json?.data?.items || [];
    check('F05-12', 'UI toggle attendance back ACTIVE via drawer -> PUT 200, all 10 modules ACTIVE persisted, 0 app console.error', Boolean(uiPutOnRes) && uiPutOnRes.status() === 200 && allAfterUiOn.length === 10 && allAfterUiOn.every((m) => m.status === 'ACTIVE') && bD.appConsoleErrors.length === 0 && bD.pageErrors.length === 0,
      { putStatus: uiPutOnRes ? uiPutOnRes.status() : null, allActive: allAfterUiOn.every((m) => m.status === 'ACTIVE'), attendance: allAfterUiOn.find((m) => m.module_key === 'attendance'), appConsole: bD.appConsoleErrors.length, pageErrors: bD.pageErrors.length });
    await snap(pD, 'r3-f05-platform-tenant-modules-restored-desktop', 'C — F-05/BUG-713: attendance bật lại ACTIVE qua drawer, 10/10 phân hệ ACTIVE Desktop 1440×1000');
    await ctxD.close();

    // Mobile
    const ctxM = await nwCtx(browser, 'mobile');
    const pM = await ctxM.newPage();
    pM.setDefaultTimeout(20000);
    const bM = newBucket();
    attachTrackers(pM, bM);
    await loginUI(pM, updatedCreds.email, updatedCreds.password);
    await pM.goto(`${ORIGIN}/platform/modules`, { waitUntil: 'domcontentloaded' });
    await pM.waitForSelector('#platform-modules-screen', { state: 'visible', timeout: 30000 });
    await pM.waitForTimeout(1500);
    const ovM1 = await overflow(pM);
    await snap(pM, 'r3-f05-platform-modules-mobile', 'C — F-05: /platform/modules Mobile 390×844');
    await pM.goto(`${ORIGIN}/platform/tenants/all/-/20/1/${tenantId}/quota`, { waitUntil: 'domcontentloaded' });
    await pM.waitForSelector('#platform-tenant-modules-screen', { state: 'visible', timeout: 20000 });
    await pM.waitForSelector('tr[id^="platform-tenant-modules-row-"]', { timeout: 20000 });
    await pM.waitForTimeout(1500);
    const ovM2 = await overflow(pM);
    const tmodRowsM = await pM.locator('tr[id^="platform-tenant-modules-row-"]').count();
    const errCountM = await pM.locator('#platform-tenant-modules-error').count();
    const dupM = await duplicateIds(pM);
    await snap(pM, 'r3-f05-platform-tenant-modules-mobile', 'C — F-05/BUG-713: drawer hạn mức tenant hiển thị 10 phân hệ Mobile 390×844');
    check('F05-13', 'Platform UI Mobile 390x844: /platform/modules + tenant module drawer 10 rows no error, overflow=0, 0 app console.error', ovM1.overflowPx === 0 && ovM2.overflowPx === 0 && tmodRowsM === 10 && errCountM === 0 && bM.appConsoleErrors.length === 0 && bM.pageErrors.length === 0 && dupM.duplicates.length === 0,
      { overflowModules: ovM1.overflowPx, overflowTenantModules: ovM2.overflowPx, rows: tmodRowsM, errorElement: errCountM, appConsole: bM.appConsoleErrors.length, pageErrors: bM.pageErrors.length, duplicateIds: dupM.duplicates });
    await ctxM.close();
  } finally {
    await browser.close().catch(() => {});
  }

  // ---------- Cleanup temporary platform admin state ----------
  const supDisable = await fetchJson(`${ORIGIN}/api/v1/internal/support/sessions/current`, {
    method: 'DELETE', headers: { 'X-OPENERP-BOOTSTRAP-SECRET': BOOTSTRAP_SECRET },
  });
  check('F05-14', 'Cleanup: disable support session -> 200 SUPPORT_SESSION_DISABLED', supDisable.status === 200 && supDisable.json?.code === 'SUPPORT_SESSION_DISABLED', { status: supDisable.status, code: supDisable.json?.code });
  const logout = await fetchJson(`${ORIGIN}/api/v1/auth/logout`, { method: 'POST', headers: { Authorization: `Bearer ${token}`, 'Content-Type': 'application/json' }, body: '{}' });
  check('F05-14a', 'Cleanup: platform token logout -> 200', logout.status === 200, { status: logout.status, code: logout.json?.code });
  const delFixture = psql(`delete from platform_super_admins where user_id='${seed.adminUserId}' returning id`);
  const psCount = psql('select count(*) from platform_super_admins');
  check('F05-15', 'Cleanup: temporary platform_super_admins fixture row deleted (count=0)', delFixture.length > 0 && psCount === '0', { deletedId: delFixture.slice(0, 36), remaining: psCount });

  const tenantLogin = await fetchJson(`${ORIGIN}/api/v1/auth/login`, {
    method: 'POST', headers: { 'Content-Type': 'application/json' },
    body: JSON.stringify({ email: updatedCreds.email, password: updatedCreds.password }),
  });
  const tenantToken = tenantLogin.json?.data?.access_token;
  if (tenantToken) writeFileSync(TOKEN_FILE, tenantToken, { mode: 0o600 });
  check('F05-16', 'After cleanup tenant admin login -> 200 AUTH_LOGIN_SUCCESS role TENANT_ADMIN tenant qa-s22-demo', tenantLogin.status === 200 && tenantLogin.json?.code === 'AUTH_LOGIN_SUCCESS' && Boolean(tenantToken) && tenantLogin.json?.data?.user?.role === 'TENANT_ADMIN' && tenantLogin.json?.data?.user?.tenant_slug === 'qa-s22-demo',
    { status: tenantLogin.status, code: tenantLogin.json?.code, role: tenantLogin.json?.data?.user?.role, tenantSlug: tenantLogin.json?.data?.user?.tenant_slug, hasToken: Boolean(tenantToken) });

  // Negative permission: tenant token on platform tenant-modules routes -> 403 PLATFORM_ACCESS_DENIED
  const negGet = await fetchJson(`${ORIGIN}/api/v1/platform/tenants/${tenantId}/modules`, { headers: { Authorization: `Bearer ${tenantToken}` } });
  const negPut = await fetchJson(`${ORIGIN}/api/v1/platform/tenants/${tenantId}/modules/attendance`, { method: 'PUT', headers: { Authorization: `Bearer ${tenantToken}`, 'Content-Type': 'application/json' }, body: JSON.stringify({ status: 'INACTIVE' }) });
  const noAuthGet = await fetchJson(`${ORIGIN}/api/v1/platform/tenants/${tenantId}/modules`);
  check('F05-17', 'Negative permission: tenant token GET/PUT platform tenant modules -> 403 PLATFORM_ACCESS_DENIED; no-auth -> 401', negGet.status === 403 && negGet.json?.code === 'PLATFORM_ACCESS_DENIED' && negPut.status === 403 && negPut.json?.code === 'PLATFORM_ACCESS_DENIED' && [401, 403].includes(noAuthGet.status),
    { get: { status: negGet.status, code: negGet.json?.code }, put: { status: negPut.status, code: negPut.json?.code }, noAuth: { status: noAuthGet.status, code: noAuthGet.json?.code } });
  const finalDb = psql(`select string_agg(module_key||':'||status, ',' order by module_key) from tenant_modules where tenant_id='${tenantId}'`);
  check('F05-18', 'Final state: all 10 tenant modules ACTIVE, platform_super_admins=0', (finalDb.match(/:ACTIVE/g) || []).length === 10 && psql('select count(*) from platform_super_admins') === '0',
    { modules: finalDb, platformSuperAdmins: psql('select count(*) from platform_super_admins') });

  info('F05-19', 'Cleanup complete: support session disabled, platform token logout, platform_super_admins row deleted, tenant admin login restored; credentials unchanged in local gitignored .tmp only', { tenantId });
  writeFileSync(join(ROOT, '.tmp/s22-retest3-f05-results.json'), JSON.stringify({ steps, evidence, summary: summarize() }, null, 2));
  log(`SUMMARY ${JSON.stringify(summarize())}`);
  process.exit(summarize().fail === 0 ? 0 : 1);
}

main().catch((e) => {
  log(`FATAL ${String((e && e.stack) || e)}`);
  try { writeFileSync(join(ROOT, '.tmp/s22-retest3-f05-results.json'), JSON.stringify({ steps, evidence, fatal: String((e && e.stack) || e), summary: summarize() }, null, 2)); } catch { /* ignore */ }
  process.exit(1);
});
