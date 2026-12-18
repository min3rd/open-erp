#!/usr/bin/env node
/**
 * Sprint 22 QA retest round 2 (TR-S22-001 1.2) — Phase A first-run/onboarding
 * on the real stack (web :8080 same-origin proxy -> backend :8088):
 *   1. Setup wizard `/setup` screenshots Desktop + Mobile (before first-run).
 *   2. `.env` key presence/length audit (never logs secret values).
 *   3. Negative first-run with wrong bootstrap secret -> 401 SETUP_BOOTSTRAP_SECRET_INVALID.
 *   4. Real first-run via web proxy with OPENERP_BOOTSTRAP_SECRET header -> 200.
 *   5. Setup status READY + login + 10 modules ACTIVE.
 *   6. Login UI + dashboard Desktop 1440x1000 and Mobile 390x844 with screenshots.
 * Writes local credentials/token only to gitignored `.tmp/` (never docs/logs).
 */
import { randomBytes } from 'node:crypto';
import { writeFileSync } from 'node:fs';
import { join } from 'node:path';
import {
  BACKEND, EVID, ORIGIN, QA_COMPANY, QA_EMAIL, QA_SLUG, ROOT, STATE_FILE, CREDS_FILE,
  LOGIN_FILE, TOKEN_FILE, attachTrackers, chromium, createLogger, loginUI, newBucket, nwCtx,
  overflow, readEnvFile,
} from './s22-retest2-lib.mjs';

const LOG = join(EVID, 'qa-s22-retest2-setup-onboarding.log');
const { log, check, info, steps, summarize } = createLogger(LOG);
const evidence = [];
const buckets = {};

async function snap(page, name, caption) {
  const file = join(EVID, `${name}.png`);
  await page.screenshot({ path: file, fullPage: false });
  const rel = `evidence/s22-qa-2026-12-18/${name}.png`;
  evidence.push({ name, file: rel, caption });
  return rel;
}

async function main() {
  const env = readEnvFile();
  // ---------- 1. .env audit (keys/lengths only, no values) ----------
  const requiredKeys = [
    'OPENERP_DEPLOYMENT_MODE', 'OPENERP_BOOTSTRAP_SECRET', 'OPENERP_DB_NAME', 'OPENERP_DB_USER',
    'OPENERP_DB_PASSWORD', 'OPENERP_REDIS_PASSWORD', 'OPENERP_SECURITY_AES_KEY',
    'OPENERP_HTTP_PORT', 'OPENERP_FRONTEND_URL',
  ];
  const envReport = {
    exists: Object.keys(env).length > 0,
    keys: Object.keys(env).sort(),
    missing: requiredKeys.filter((k) => !env[k]),
    deployment_mode: env.OPENERP_DEPLOYMENT_MODE || null,
    bootstrap_secret_hex48: /^[0-9a-f]{48}$/.test(env.OPENERP_BOOTSTRAP_SECRET || ''),
    bootstrap_secret_length: (env.OPENERP_BOOTSTRAP_SECRET || '').length,
    frontend_url: env.OPENERP_FRONTEND_URL || null,
    http_port: env.OPENERP_HTTP_PORT || null,
    db_name: env.OPENERP_DB_NAME || null,
    db_user: env.OPENERP_DB_USER || null,
    redis_password_length: (env.OPENERP_REDIS_PASSWORD || '').length,
    aes_key_length: (env.OPENERP_SECURITY_AES_KEY || '').length,
  };
  check('A1-1', '.env auto-generated with required keys (values redacted)', envReport.exists && envReport.missing.length === 0, envReport);
  check('A1-2', '.env OPENERP_DEPLOYMENT_MODE=SINGLE_COMPANY', env.OPENERP_DEPLOYMENT_MODE === 'SINGLE_COMPANY', { deployment_mode: envReport.deployment_mode });
  check('A1-3', '.env OPENERP_BOOTSTRAP_SECRET is 48-char hex (value not printed)', envReport.bootstrap_secret_hex48, { length: envReport.bootstrap_secret_length, hex48: envReport.bootstrap_secret_hex48 });
  check('A1-4', '.env OPENERP_FRONTEND_URL=http://localhost:8080', env.OPENERP_FRONTEND_URL === 'http://localhost:8080', { frontend_url: envReport.frontend_url });

  // ---------- 2. Fetch pre-first-run status + backend health ----------
  const status0Res = await fetch(`${ORIGIN}/api/v1/setup/status`);
  const status0 = await status0Res.json().catch(() => null);
  check('A2-1', 'Pre-first-run GET /api/v1/setup/status via web proxy -> 200 NOT_INSTALLED',
    status0Res.status === 200 && status0?.success === true && status0?.data?.state === 'NOT_INSTALLED',
    { status: status0Res.status, code: status0?.code, state: status0?.data?.state, mode: status0?.data?.mode, first_run_completed: status0?.data?.first_run_completed });
  const healthRes = await fetch(`${BACKEND}/q/health/ready`);
  const healthJson = await healthRes.json().catch(() => null);
  check('A2-2', 'Backend direct http://localhost:8088/q/health/ready -> 200 UP',
    healthRes.status === 200 && healthJson?.status === 'UP',
    { status: healthRes.status, health: healthJson?.status, checks: (healthJson?.checks || []).map((c) => `${c.name}:${c.status}`) });

  // ---------- 3. Setup wizard screenshots BEFORE first-run ----------
  const browser = await chromium.launch({ headless: true });
  try {
    const ctxD = await nwCtx(browser, 'desktop');
    const pD = await ctxD.newPage();
    pD.setDefaultTimeout(20000);
    const bD = newBucket();
    attachTrackers(pD, bD);
    await pD.goto(`${ORIGIN}/setup`, { waitUntil: 'domcontentloaded' });
    await pD.waitForSelector('#core-setup-screen', { state: 'visible', timeout: 30000 });
    await pD.waitForSelector('#core-setup-wizard', { state: 'visible', timeout: 30000 });
    await pD.waitForTimeout(900);
    const setupIds = await pD.evaluate(() => ({
      path: location.pathname + location.search,
      screen: !!document.querySelector('#core-setup-screen'),
      wizard: !!document.querySelector('#core-setup-wizard'),
      inputCompanyName: !!document.querySelector('#core-setup-input-company-name'),
      inputCompanySlug: !!document.querySelector('#core-setup-input-company-slug'),
      btnNext: !!document.querySelector('#core-setup-btn-next-company'),
      stepIndicator: !!document.querySelector('#core-setup-step-indicator'),
      stepMode: document.querySelector('#core-setup-status-mode')?.textContent?.trim().slice(0, 80) || null,
      rawKeyVisible: /SETUP_[A-Z_]{3,}/.test(document.body.innerText),
    }));
    check('A3-1', 'Setup wizard /setup renders before first-run with stable IDs and i18n (Desktop)', setupIds.screen && setupIds.wizard && setupIds.inputCompanyName && setupIds.inputCompanySlug && setupIds.btnNext && setupIds.stepIndicator && !setupIds.rawKeyVisible, setupIds);
    await snap(pD, 'retest2-first-run-setup-desktop', 'A — Màn hình first-run /setup trước khi khởi tạo (Desktop 1440×1000)');
    buckets.setupDesktop = { appConsoleErrors: bD.appConsoleErrors, pageErrors: bD.pageErrors, pluginRuntimeRequests: bD.pluginRuntimeRequests, consoleNetworkLogs: bD.consoleNetworkLogs };

    const ctxM = await nwCtx(browser, 'mobile');
    const pM = await ctxM.newPage();
    pM.setDefaultTimeout(20000);
    const bM = newBucket();
    attachTrackers(pM, bM);
    await pM.goto(`${ORIGIN}/setup`, { waitUntil: 'domcontentloaded' });
    await pM.waitForSelector('#core-setup-wizard', { state: 'visible', timeout: 30000 });
    await pM.waitForTimeout(900);
    const ovSetup = await overflow(pM);
    check('A3-2', 'Setup wizard Mobile 390x844: renders, overflow=0, 0 app console errors', ovSetup.overflowPx === 0 && bM.appConsoleErrors.length === 0 && bM.pageErrors.length === 0, { overflow: ovSetup, appConsole: bM.appConsoleErrors.length, pageErrors: bM.pageErrors.length });
    await snap(pM, 'retest2-first-run-setup-mobile', 'A — Màn hình first-run /setup trước khi khởi tạo (Mobile 390×844)');
    buckets.setupMobile = { appConsoleErrors: bM.appConsoleErrors, pageErrors: bM.pageErrors, pluginRuntimeRequests: bM.pluginRuntimeRequests, overflow: ovSetup.overflowPx };
    await ctxD.close();
    await ctxM.close();
  } catch (e) {
    log(`FATAL setup wizard screenshots: ${String((e && e.stack) || e)}`);
    check('A3-0', 'Setup wizard screenshots', false, { error: String((e && e.message) || e) });
    await browser.close().catch(() => {});
    throw e;
  }
  await browser.close().catch(() => {});

  // ---------- 4. Negative first-run with wrong bootstrap secret ----------
  const password = `Qa!S22-${randomBytes(8).toString('hex')}`;
  writeFileSync(CREDS_FILE, JSON.stringify({ email: QA_EMAIL, password }, null, 2), { mode: 0o600 });
  const payload = {
    company_name: QA_COMPANY,
    company_slug: QA_SLUG,
    admin_email: QA_EMAIL,
    admin_full_name: 'QA Admin',
    admin_password: password,
  };
  const wrongSecret = `wrong-${randomBytes(8).toString('hex')}`;
  const negRes = await fetch(`${ORIGIN}/api/v1/setup/first-run`, {
    method: 'POST',
    headers: { 'Content-Type': 'application/json', 'X-OPENERP-BOOTSTRAP-SECRET': wrongSecret },
    body: JSON.stringify(payload),
  });
  const negJson = await negRes.json().catch(() => null);
  check('A4-1', 'POST first-run with wrong bootstrap secret -> 401 SETUP_BOOTSTRAP_SECRET_INVALID',
    negRes.status === 401 && negJson?.success === false && negJson?.code === 'SETUP_BOOTSTRAP_SECRET_INVALID',
    { status: negRes.status, code: negJson?.code, success: negJson?.success });

  // ---------- 5. Real first-run via web proxy with configured bootstrap secret ----------
  const posRes = await fetch(`${ORIGIN}/api/v1/setup/first-run`, {
    method: 'POST',
    headers: { 'Content-Type': 'application/json', 'X-OPENERP-BOOTSTRAP-SECRET': env.OPENERP_BOOTSTRAP_SECRET },
    body: JSON.stringify(payload),
  });
  const posJson = await posRes.json().catch(() => null);
  const posData = posJson?.data || {};
  check('A5-1', 'POST first-run via web proxy with bootstrap secret -> 200 SETUP_FIRST_RUN_SUCCESS',
    posRes.status === 200 && posJson?.success === true && posJson?.code === 'SETUP_FIRST_RUN_SUCCESS' && posData.state === 'TENANT_READY' && posData.already_completed === false && Boolean(posData.tenant_id),
    { status: posRes.status, success: posJson?.success, code: posJson?.code, state: posData.state, already_completed: posData.already_completed, plugins_pending: posData.plugins_pending, tenant_id: posData.tenant_id, tenant_slug: posData.tenant_slug });
  if (posRes.status !== 200) {
    log('FATAL first-run failed; stopping onboarding script.');
    writeFileSync(join(ROOT, '.tmp/s22-retest2-setup-results.json'), JSON.stringify({ steps, evidence, buckets, summary: summarize() }, null, 2));
    process.exit(1);
  }

  // ---------- 6. Status READY + login + modules ----------
  const statusRes = await fetch(`${ORIGIN}/api/v1/setup/status`);
  const statusJson = await statusRes.json().catch(() => null);
  const st = statusJson?.data || {};
  check('A6-1', 'GET /api/v1/setup/status after first-run -> 200 READY, first_run_completed, plugins 10/10 active',
    statusRes.status === 200 && st.state === 'READY' && st.first_run_completed === true && st.installed === true && st.mode === 'SINGLE_COMPANY' && st.plugins?.active === 10,
    { status: statusRes.status, code: statusJson?.code, state: st.state, installed: st.installed, first_run_completed: st.first_run_completed, mode: st.mode, plugins: st.plugins, company_slug: st.company_slug });

  const loginRes = await fetch(`${ORIGIN}/api/v1/auth/login`, {
    method: 'POST',
    headers: { 'Content-Type': 'application/json' },
    body: JSON.stringify({ email: QA_EMAIL, password }),
  });
  const loginJson = await loginRes.json().catch(() => null);
  const accessToken = loginJson?.data?.access_token;
  const user = loginJson?.data?.user || {};
  writeFileSync(LOGIN_FILE, JSON.stringify(loginJson, null, 2));
  if (accessToken) writeFileSync(TOKEN_FILE, accessToken, { mode: 0o600 });
  check('A6-2', 'Login API via web proxy -> 200 with access_token, TENANT_ADMIN, tenant qa-s22-demo',
    loginRes.status === 200 && Boolean(accessToken) && user.email === QA_EMAIL && user.tenant_slug === QA_SLUG && user.role === 'TENANT_ADMIN',
    { status: loginRes.status, code: loginJson?.code, email: user.email, tenant_slug: user.tenant_slug, tenant_id: user.tenant_id, role: user.role, has_token: Boolean(accessToken) });

  const state = {
    seed: {
      tenantId: user.tenant_id,
      tenantSlug: user.tenant_slug,
      adminUserId: user.user_id,
      adminEmail: user.email,
    },
  };
  writeFileSync(STATE_FILE, JSON.stringify(state, null, 2));

  const modulesRes = await fetch(`${ORIGIN}/api/v1/modules`, { headers: { Authorization: `Bearer ${accessToken}` } });
  const modulesJson = await modulesRes.json().catch(() => null);
  const modItems = modulesJson?.data?.items || [];
  check('A6-3', 'GET /api/v1/modules -> 10 modules ACTIVE', modulesRes.status === 200 && modItems.length === 10 && modItems.every((m) => m.status === 'ACTIVE' && m.enabled === true),
    { status: modulesRes.status, count: modItems.length, keys: modItems.map((m) => m.module_key) });
  const tmRes = await fetch(`${ORIGIN}/api/v1/tenant/modules`, { headers: { Authorization: `Bearer ${accessToken}` } });
  const tmJson = await tmRes.json().catch(() => null);
  check('A6-4', 'GET /api/v1/tenant/modules -> 10 modules ACTIVE', tmRes.status === 200 && (tmJson?.data?.items || []).length === 10 && (tmJson.data.items || []).every((m) => m.status === 'ACTIVE'),
    { status: tmRes.status, count: (tmJson?.data?.items || []).length });

  // ---------- 7. Login UI + dashboard Desktop + Mobile ----------
  const browser2 = await chromium.launch({ headless: true });
  try {
    const ctxD = await nwCtx(browser2, 'desktop');
    const pD = await ctxD.newPage();
    pD.setDefaultTimeout(20000);
    const bD = newBucket();
    attachTrackers(pD, bD);
    await pD.goto(`${ORIGIN}/login`, { waitUntil: 'domcontentloaded' });
    await pD.waitForSelector('#auth-login-email', { timeout: 30000 });
    await pD.waitForTimeout(700);
    await snap(pD, 'retest2-onboarding-login-desktop', 'A — Trang đăng nhập sau first-run (Desktop 1440×1000)');
    await pD.fill('#auth-login-email', QA_EMAIL);
    await pD.fill('#auth-login-password', password);
    await pD.click('#auth-login-submit');
    await pD.waitForURL((u) => !u.pathname.startsWith('/login'), { timeout: 30000 });
    await pD.waitForLoadState('networkidle', { timeout: 8000 }).catch(() => {});
    await pD.waitForTimeout(1500);
    const dashD = await pD.evaluate(() => ({
      path: location.pathname,
      hasTenant: (document.body.innerText || '').includes('QA S22 Demo'),
      topbar: !!document.querySelector('#core-topbar'),
      rawKey: /PLUGIN_[A-Z_]{3,}|MODULE_[A-Z_]{3,}/.test(document.body.innerText),
    }));
    check('A7-1', 'Desktop login UI -> /dashboard shows tenant QA S22 Demo, topbar, 0 app console errors', dashD.path === '/dashboard' && dashD.hasTenant && dashD.topbar && bD.appConsoleErrors.length === 0 && bD.pageErrors.length === 0,
      { ...dashD, appConsole: bD.appConsoleErrors.length, pageErrors: bD.pageErrors.length, pluginRuntimeRequests: bD.pluginRuntimeRequests.length });
    await snap(pD, 'retest2-onboarding-dashboard-desktop', 'A — Dashboard sau đăng nhập lần đầu (Desktop 1440×1000)');
    buckets.onboardingDesktop = { appConsoleErrors: bD.appConsoleErrors, pageErrors: bD.pageErrors, pluginRuntimeRequests: bD.pluginRuntimeRequests };
    await ctxD.close();

    const ctxM = await nwCtx(browser2, 'mobile');
    const pM = await ctxM.newPage();
    pM.setDefaultTimeout(20000);
    const bM = newBucket();
    attachTrackers(pM, bM);
    await pM.goto(`${ORIGIN}/login`, { waitUntil: 'domcontentloaded' });
    await pM.waitForSelector('#auth-login-email', { timeout: 30000 });
    await pM.waitForTimeout(700);
    await snap(pM, 'retest2-onboarding-login-mobile', 'A — Trang đăng nhập sau first-run (Mobile 390×844)');
    await loginUI(pM, QA_EMAIL, password);
    await pM.waitForTimeout(1400);
    const ovM = await overflow(pM);
    const dashM = await pM.evaluate(() => ({
      path: location.pathname,
      hasTenant: (document.body.innerText || '').includes('QA S22 Demo'),
      topbar: !!document.querySelector('#core-topbar'),
      hamburger: !!document.querySelector('#core-topbar-mobile-menu-btn'),
    }));
    check('A7-2', 'Mobile 390x844 login UI -> /dashboard, overflow=0, hamburger stable ID, 0 app console errors', dashM.path === '/dashboard' && dashM.hasTenant && dashM.topbar && dashM.hamburger && ovM.overflowPx === 0 && bM.appConsoleErrors.length === 0 && bM.pageErrors.length === 0,
      { ...dashM, overflowPx: ovM.overflowPx, appConsole: bM.appConsoleErrors.length, pageErrors: bM.pageErrors.length, pluginRuntimeRequests: bM.pluginRuntimeRequests.length });
    await snap(pM, 'retest2-onboarding-dashboard-mobile', 'A — Dashboard sau đăng nhập lần đầu (Mobile 390×844)');
    buckets.onboardingMobile = { appConsoleErrors: bM.appConsoleErrors, pageErrors: bM.pageErrors, pluginRuntimeRequests: bM.pluginRuntimeRequests, overflow: ovM.overflowPx };
    await ctxM.close();
  } finally {
    await browser2.close().catch(() => {});
  }

  const summary = summarize();
  writeFileSync(join(ROOT, '.tmp/s22-retest2-setup-results.json'), JSON.stringify({ steps, evidence, buckets, summary }, null, 2));
  log(`SUMMARY ${JSON.stringify(summary)}`);
  process.exit(summary.fail === 0 ? 0 : 1);
}

main().catch((e) => {
  log(`FATAL ${String((e && e.stack) || e)}`);
  try {
    writeFileSync(join(ROOT, '.tmp/s22-retest2-setup-results.json'), JSON.stringify({ steps, evidence, buckets, fatal: String((e && e.stack) || e), summary: summarize() }, null, 2));
  } catch { /* ignore */ }
  process.exit(1);
});
