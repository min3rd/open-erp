#!/usr/bin/env node
/**
 * Sprint 22 QA retest round 2 (TR-S22-001 1.2) — F-05 platform admin UI attempt:
 * platform super admin qa-admin@example.com was granted via offline admin-cli
 * bootstrap and an audited support session was enabled (SINGLE_COMPANY).
 * This script changes the forced password, verifies platform APIs, then opens
 * /platform/modules and the tenant quota drawer module switch on Desktop and
 * Mobile with screenshots. Credentials stay local in gitignored .tmp/.
 */
import { readFileSync, writeFileSync } from 'node:fs';
import { join } from 'node:path';
import {
  EVID, ORIGIN, ROOT, attachTrackers, chromium, createLogger, loginUI, newBucket, nwCtx, overflow, readCreds,
} from './s22-retest2-lib.mjs';

const LOG = join(EVID, 'qa-s22-retest2-f05-platform.log');
const { log, check, info, steps, summarize } = createLogger(LOG);
const evidence = [];
const creds = readCreds();

async function snap(page, name, caption) {
  const file = join(EVID, `${name}.png`);
  await page.screenshot({ path: file, fullPage: false });
  const rel = `evidence/s22-qa-2026-12-18/${name}.png`;
  evidence.push({ name, file: rel, caption });
  return rel;
}

async function main() {
  const platformToken = readFileSync(join(ROOT, '.tmp/qa-s22-platform-token.txt'), 'utf8').trim();
  const newPassword = `Qa!S22-New-${Math.random().toString(36).slice(2, 10)}X9`;
  const chRes = await fetch(`${ORIGIN}/api/v1/account/change-password`, {
    method: 'POST',
    headers: { 'Content-Type': 'application/json', Authorization: `Bearer ${platformToken}` },
    body: JSON.stringify({ current_password: creds.password, new_password: newPassword, logout_other_devices: false }),
  });
  const chJson = await chRes.json().catch(() => null);
  check('F05-1', 'Platform admin forced password change via POST /api/v1/account/change-password -> 200', chRes.status === 200 && chJson?.code === 'ACCOUNT_PASSWORD_CHANGE_SUCCESS', { status: chRes.status, code: chJson?.code });
  if (chRes.status !== 200) {
    writeFileSync(join(ROOT, '.tmp/s22-retest2-f05-results.json'), JSON.stringify({ steps, evidence, summary: summarize() }, null, 2));
    process.exit(1);
  }
  const updatedCreds = { email: creds.email, password: newPassword };
  writeFileSync(join(ROOT, '.tmp/qa-s22-creds.json'), JSON.stringify(updatedCreds, null, 2), { mode: 0o600 });

  const loginRes = await fetch(`${ORIGIN}/api/v1/auth/login`, {
    method: 'POST', headers: { 'Content-Type': 'application/json' },
    body: JSON.stringify({ email: updatedCreds.email, password: newPassword }),
  });
  const loginJson = await loginRes.json().catch(() => null);
  const token = loginJson?.data?.access_token;
  if (token) writeFileSync(join(ROOT, '.tmp/qa-s22-platform-token.txt'), token, { mode: 0o600 });
  check('F05-2', 'Platform login after password change -> 200 SUPER_ADMIN token', loginRes.status === 200 && Boolean(token) && loginJson?.data?.user?.role === 'SUPER_ADMIN', { status: loginRes.status, code: loginJson?.code, role: loginJson?.data?.user?.role, hasToken: Boolean(token) });

  const pApi = async (path) => {
    const r = await fetch(`${ORIGIN}${path}`, { headers: { Authorization: `Bearer ${token}` } });
    const text = await r.text();
    let json = null; try { json = JSON.parse(text); } catch { /* ignore */ }
    return { status: r.status, json, text };
  };
  const pMods = await pApi('/api/v1/platform/modules');
  const pModItems = pMods.json?.data?.items || pMods.json?.data || [];
  check('F05-3', 'GET /api/v1/platform/modules 200 with 10 modules and inventory row', pMods.status === 200 && pModItems.length >= 10 && pModItems.some((m) => m.module_key === 'inventory'), { status: pMods.status, code: pMods.json?.code, count: pModItems.length, keys: pModItems.map((m) => m.module_key) });
  const pTenants = await pApi('/api/v1/platform/tenants');
  const tItems = pTenants.json?.data?.items || [];
  const tenant = tItems.find((t) => t.slug === 'qa-s22-demo');
  check('F05-4', 'GET /api/v1/platform/tenants 200 includes qa-s22-demo tenant', pTenants.status === 200 && Boolean(tenant?.tenant_id), { status: pTenants.status, code: pTenants.json?.code, count: tItems.length, tenantId: tenant?.tenant_id, slug: tenant?.slug });
  if (!tenant?.tenant_id) {
    writeFileSync(join(ROOT, '.tmp/s22-retest2-f05-results.json'), JSON.stringify({ steps, evidence, summary: summarize() }, null, 2));
    process.exit(1);
  }
  const tenantId = tenant.tenant_id;
  const pDetail = await pApi(`/api/v1/platform/tenants/${tenantId}`);
  check('F05-5', 'GET /api/v1/platform/tenants/{id} 200 detail for qa-s22-demo', pDetail.status === 200 && pDetail.json?.success === true, { status: pDetail.status, code: pDetail.json?.code });

  const browser = await chromium.launch({ headless: true });
  try {
    // ---------- Desktop ----------
    const ctxD = await nwCtx(browser, 'desktop');
    const pD = await ctxD.newPage();
    pD.setDefaultTimeout(20000);
    const bD = newBucket();
    attachTrackers(pD, bD);
    await loginUI(pD, updatedCreds.email, updatedCreds.password);
    await pD.goto(`${ORIGIN}/platform/modules`, { waitUntil: 'domcontentloaded' });
    await pD.waitForSelector('#platform-modules-screen', { state: 'visible', timeout: 30000 });
    await pD.waitForSelector('tr[id^="platform-modules-row-"]', { timeout: 20000 });
    await pD.waitForTimeout(1300);
    const modRows = await pD.locator('tr[id^="platform-modules-row-"]').evaluateAll((els) => els.map((e) => e.id));
    const modBody = await pD.locator('#platform-modules-screen').innerText();
    check('F05-6', 'UI /platform/modules Desktop 1440x1000 renders 10 module rows, i18n, 0 console.error', modRows.length >= 10 && !/MODULE_ADMIN_[A-Z_]+/.test(modBody) && bD.appConsoleErrors.length === 0 && bD.pageErrors.length === 0, { rows: modRows.length, rowIds: modRows.slice(0, 12), appConsole: bD.appConsoleErrors.length, pageErrors: bD.pageErrors.length, pluginRuntime: bD.pluginRuntimeRequests.length });
    await snap(pD, 'retest2-f05-platform-modules-desktop', 'C — F-05: /platform/modules Desktop 1440×1000 (10 phân hệ)');

    await pD.goto(`${ORIGIN}/platform/tenants`, { waitUntil: 'domcontentloaded' });
    await pD.waitForSelector('#platform-tenant-list-screen', { state: 'visible', timeout: 30000 });
    await pD.waitForSelector('tr[id^="platform-tenant-list-row-"]', { timeout: 30000 });
    await pD.waitForTimeout(900);
    await snap(pD, 'retest2-f05-platform-tenants-desktop', 'C — F-05: /platform/tenants Desktop danh sách tenant');
    await pD.locator(`#platform-tenant-list-row-${tenantId}-quota`).click({ timeout: 20000 });
    await pD.waitForSelector('#platform-tenant-modules-screen', { state: 'visible', timeout: 15000 });
    await pD.waitForTimeout(2400);
    const errCount = await pD.locator('#platform-tenant-modules-error').count();
    const errText = errCount ? (await pD.locator('#platform-tenant-modules-error').innerText()).trim() : '';
    const bodyExcerpt = (await pD.locator('#platform-tenant-modules-screen').innerText()).replace(/\s+/g, ' ').slice(0, 200);
    const tmodRows = await pD.locator('tr[id^="platform-tenant-modules-row-"]').count();
    const urlAfter = pD.url();
    const directApi = await fetch(`${ORIGIN}/api/v1/platform/tenants/${tenantId}/modules`, { headers: { Authorization: `Bearer ${token}` } });
    const directText = await directApi.text();
    let directCode = null; try { directCode = JSON.parse(directText).code; } catch { /* ignore */ }
    await snap(pD, 'retest2-f05-platform-tenant-modules-error-desktop', 'C — F-05: module switch tenant trả lỗi 404 (GET /api/v1/platform/tenants/{id}/modules) Desktop 1440×1000');
    check('F05-7', 'UI tenant quota drawer module switch Desktop renders 10 tenant module rows (defect: API 404 / error state)', tmodRows >= 10 && directApi.status === 200 && bD.appConsoleErrors.length === 0, { rows: tmodRows, apiStatus: directApi.status, apiCode: directCode, uiError: errText.slice(0, 160), bodyExcerpt, url: urlAfter.replace(/tenant=[^&]+/, 'tenant=<id>'), appConsole: bD.appConsoleErrors.length, pageErrors: bD.pageErrors.length });
    info('F05-8', 'Tenant module toggle drawer not reachable because tenant modules list API returns 404 (tracked as new bug); no data mutation performed', { rows: tmodRows, apiStatus: directApi.status });
    await ctxD.close();

    // ---------- Mobile ----------
    const ctxM = await nwCtx(browser, 'mobile');
    const pM = await ctxM.newPage();
    pM.setDefaultTimeout(20000);
    const bM = newBucket();
    attachTrackers(pM, bM);
    await loginUI(pM, updatedCreds.email, updatedCreds.password);
    await pM.goto(`${ORIGIN}/platform/modules`, { waitUntil: 'domcontentloaded' });
    await pM.waitForSelector('#platform-modules-screen', { state: 'visible', timeout: 30000 });
    await pM.waitForTimeout(1600);
    const ovM1 = await overflow(pM);
    await snap(pM, 'retest2-f05-platform-modules-mobile', 'C — F-05: /platform/modules Mobile 390×844');
    await pM.goto(`${ORIGIN}/platform/tenants/all/-/20/1/${tenantId}/quota`, { waitUntil: 'domcontentloaded' });
    await pM.waitForSelector('#platform-tenant-modules-screen', { state: 'visible', timeout: 20000 });
    await pM.waitForTimeout(2200);
    const ovM2 = await overflow(pM);
    await snap(pM, 'retest2-f05-platform-tenant-modules-error-mobile', 'C — F-05: module switch tenant lỗi 404 Mobile 390×844');
    check('F05-9', 'Platform UI Mobile 390x844: /platform/modules renders + tenant module switch error state (API 404), overflow=0, 0 app console.error', ovM1.overflowPx === 0 && ovM2.overflowPx === 0 && bM.appConsoleErrors.length === 0 && bM.pageErrors.length === 0, { overflowModules: ovM1.overflowPx, overflowTenantModules: ovM2.overflowPx, appConsole: bM.appConsoleErrors.length, pageErrors: bM.pageErrors.length });
    await ctxM.close();
  } finally {
    await browser.close().catch(() => {});
  }

  info('F05-10', 'Temporary platform admin state (qa-admin upgraded, support session) must be revoked/disabled after F-05; route used is /platform/tenants?drawer=quota&tenant=<id> (no dedicated /platform/tenants/:id detail route in web app)', { tenantId });
  writeFileSync(join(ROOT, '.tmp/s22-retest2-f05-results.json'), JSON.stringify({ steps, evidence, summary: summarize() }, null, 2));
  log(`SUMMARY ${JSON.stringify(summarize())}`);
  process.exit(summarize().fail === 0 ? 0 : 1);
}

main().catch((e) => {
  log(`FATAL ${String((e && e.stack) || e)}`);
  try { writeFileSync(join(ROOT, '.tmp/s22-retest2-f05-results.json'), JSON.stringify({ steps, evidence, fatal: String((e && e.stack) || e), summary: summarize() }, null, 2)); } catch { /* ignore */ }
  process.exit(1);
});
