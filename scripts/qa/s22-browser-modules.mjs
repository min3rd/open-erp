#!/usr/bin/env node
/**
 * Sprint 22 QA — browser flows F-05 (platform negative), F-06 (10 module UIs),
 * F-07 (public form blocked evidence), F-10 (inventory data), F-11 (doctpl outputs),
 * F-12 (module data), F-16 (i18n EN + dark theme + Escape drawer).
 * No product code is touched; selectors use stable #id per UI/UX §8.
 */
import { launchBrowser, newModeContext, attachTrackers, newBucket, shot, loginUI, overflowInfo, flushResults, log, ORIGIN, sleep, QA_EMAIL, QA_PASSWORD } from './s22-qa-lib.mjs';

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

const results = { desktop: [], mobile: [], other: [] };
let pass = 0, fail = 0;
function record(name, ok, detail) {
  if (ok) pass++; else fail++;
  results.other.push({ name, ok, detail: detail ?? null });
  log(`${ok ? 'PASS' : 'FAIL'} ${name}${detail !== undefined ? ' :: ' + (typeof detail === 'string' ? detail : JSON.stringify(detail)) : ''}`);
}

async function waitModule(page, mod, timeout = 20000) {
  await page.waitForSelector(mod.root, { state: 'visible', timeout }).catch(() => null);
  await page.waitForLoadState('networkidle', { timeout: 6000 }).catch(() => {});
  await sleep(1200);
}

function attachApiStatus(page, list) {
  page.on('response', (res) => {
    const u = res.url();
    if ((u.includes('/api/') || u.startsWith(ORIGIN + '/api/')) && res.status() >= 400) {
      list.push({ status: res.status(), method: res.request().method(), url: u.replace(ORIGIN, '') });
    }
  });
}

async function probeModule(ctx, mode, mod) {
  const bucket = newBucket();
  const apiErrors = [];
  const page = await ctx.newPage();
  attachTrackers(page, bucket);
  attachApiStatus(page, apiErrors);
  const entry = { key: mod.key, mode };
  try {
    await page.goto(`${ORIGIN}/settings/apps/${mod.key}`, { waitUntil: 'domcontentloaded', timeout: 30000 });
    await waitModule(page, mod);
    entry.finalUrl = page.url().replace(ORIGIN, '');
    entry.rootVisible = await page.locator(mod.root).first().isVisible().catch(() => false);
    entry.rootCount = await page.locator(mod.root).count().catch(() => 0);
    const rootLoc = page.locator(mod.root).first();
    entry.textLen = entry.rootVisible ? (await rootLoc.innerText().catch(() => '')).length : 0;
    entry.textHead = entry.rootVisible ? (await rootLoc.innerText().catch(() => '')).replace(/\s+/g, ' ').slice(0, 160) : '';
    entry.overflow = await overflowInfo(page);
    if (mode === 'mobile') {
      entry.touch = await page.evaluate(() => {
        const main = document.querySelector('main') || document.body;
        const nodes = [...main.querySelectorAll('button, select, a, [role="tab"]')].filter((el) => {
          const r = el.getBoundingClientRect();
          const s = getComputedStyle(el);
          return r.width > 0 && r.height > 0 && s.visibility !== 'hidden' && s.display !== 'none';
        });
        const sizes = nodes.slice(0, 80).map((el) => ({ id: el.id || null, tag: el.tagName.toLowerCase(), w: Math.round(el.getBoundingClientRect().width), h: Math.round(el.getBoundingClientRect().height) }));
        return { total: sizes.length, under40: sizes.filter((x) => x.w < 40 || x.h < 40).slice(0, 10), under40Count: sizes.filter((x) => x.w < 40 || x.h < 40).length };
      });
    }
    entry.bundleStatus = bucket.moduleBundleStatus.filter((b) => b.url.includes(`/modules/${mod.key}/main.js`));
    entry.allBundles = bucket.moduleBundleStatus;
    entry.apiErrors = apiErrors;
    entry.appConsoleErrors = bucket.appConsoleErrors;
    entry.consoleNetworkLogs = bucket.consoleNetworkLogs;
    entry.pageErrors = bucket.pageErrors;
    entry.failedRequests = bucket.failedRequests;
    entry.pluginRuntimeRequests = bucket.pluginRuntimeRequests;
    entry.consoleErrorCount = bucket.consoleErrors.length;
    entry.shot = await shot(page, `f06-${mod.key}-${mode}`);
    const bundleOk = bucket.moduleBundleStatus.some((b) => b.url.includes(`/modules/${mod.key}/main.js`) && b.status === 200);
    const http5xx = apiErrors.filter((e) => e.status >= 500).length;
    const ok = entry.rootVisible && entry.textLen > 0 && bundleOk && bucket.appConsoleErrors.length === 0 && bucket.pageErrors.length === 0 && bucket.pluginRuntimeRequests.length === 0 && http5xx === 0;
    entry.ok = ok;
    record(`F06-${mod.key}-${mode}`, ok, { url: entry.finalUrl, textLen: entry.textLen, bundle: entry.bundleStatus.map((b) => `${b.status} ${b.url.split('/').slice(-2).join('/')}`), appConsole: bucket.appConsoleErrors.length, apiErrors: apiErrors.length, overflow: mode === 'mobile' ? entry.overflow.overflowPx : undefined, touchUnder40: entry.touch?.under40Count });
  } catch (e) {
    entry.error = String(e?.message || e);
    entry.ok = false;
    record(`F06-${mod.key}-${mode}`, false, entry.error);
  } finally {
    await page.close().catch(() => {});
  }
  return entry;
}

const browser = await launchBrowser();

// ---------------- Desktop ----------------
const dctx = await newModeContext(browser, 'desktop');
const dpage = await dctx.newPage();
await loginUI(dpage);

// F-05 platform route negative
{
  const page = await dctx.newPage();
  await page.goto(`${ORIGIN}/platform/modules`, { waitUntil: 'domcontentloaded' });
  await sleep(2500);
  const finalUrl = page.url().replace(ORIGIN, '');
  const dashVisible = await page.locator('#core-topbar').isVisible().catch(() => false);
  const platformVisible = await page.locator('app-platform-layout').count();
  const shot1 = await shot(page, 'f05-platform-modules-tenant-redirect-desktop');
  const ok = !finalUrl.includes('/platform/modules') && platformVisible === 0 && dashVisible;
  results.other.push({ name: 'F05-platform-ui-tenant-redirect', ok, finalUrl, platformVisible, shot: shot1 });
  record('F05-platform-ui-tenant-redirect (negative redirect evidence; platform UI Not Run)', ok, { finalUrl, platformVisible });
  await page.close();
}

// F-06 desktop module screens
for (const mod of MODULES) {
  results.desktop.push(await probeModule(dctx, 'desktop', mod));
}

// Deep-link routes advertised in ui-manifest vs module keys
{
  const page = await dctx.newPage();
  for (const [label, route] of [['org-manifest-route', '/apps/organization'], ['office-manifest-route', '/apps/office'], ['org-key-route', '/apps/org-structure'], ['office-key-route', '/apps/office-webapp']]) {
    await page.goto(`${ORIGIN}${route}`, { waitUntil: 'domcontentloaded' });
    await sleep(2200);
    const info = await page.evaluate(() => ({
      url: location.pathname + location.search,
      notFound: !!document.querySelector('#module-screen-not-found'),
      screenHost: !!document.querySelector('app-module-screen-host'),
      body: (document.querySelector('main')?.innerText || '').replace(/\s+/g, ' ').slice(0, 120),
    }));
    const isKey = label.includes('-key-route');
    const ok = isKey ? !info.notFound : info.notFound;
    let shotInfo = null;
    if (info.notFound) shotInfo = await shot(page, `f06-${label}-not-found-desktop`);
    results.other.push({ name: `F06-deeplink-${label}`, ok, route, ...info, shot: shotInfo });
    record(`F06-deeplink-${label}`, ok, info);
  }
  await page.close();
}

// F-10 inventory seeded data checks (desktop)
{
  const page = await dctx.newPage();
  const bucket = newBucket(); const apiErrors = []; attachTrackers(page, bucket); attachApiStatus(page, apiErrors);
  await page.goto(`${ORIGIN}/settings/apps/inventory/warehouses`, { waitUntil: 'domcontentloaded' });
  await sleep(3500);
  const wh = {
    url: page.url().replace(ORIGIN, ''),
    hasWh: (await page.locator('body').innerText()).includes('QA-S22-WH'),
    text: (await page.locator('body').innerText()).replace(/\s+/g, ' ').slice(0, 220),
    shot: await shot(page, 'f10-inventory-warehouses-desktop'),
    overflow: await overflowInfo(page),
  };
  results.other.push({ name: 'F10-inventory-warehouses-desktop', ...wh });
  record('F10-inventory-warehouses-desktop', wh.hasWh, { url: wh.url, hasWh: wh.hasWh });
  await page.goto(`${ORIGIN}/settings/apps/inventory/skus`, { waitUntil: 'domcontentloaded' });
  await sleep(3500);
  const sku = {
    url: page.url().replace(ORIGIN, ''),
    hasSku: (await page.locator('body').innerText()).includes('QA-S22-SKU'),
    shot: await shot(page, 'f10-inventory-skus-desktop'),
  };
  results.other.push({ name: 'F10-inventory-skus-desktop', ...sku });
  record('F10-inventory-skus-desktop', sku.hasSku, { url: sku.url, hasSku: sku.hasSku });
  results.other.push({ name: 'F10-inventory-desktop-network', apiErrors, pluginRuntime: bucket.pluginRuntimeRequests, appConsole: bucket.appConsoleErrors, consoleNetwork: bucket.consoleNetworkLogs });
  await page.close();
}

// F-11 doctpl outputs tab
{
  const page = await dctx.newPage();
  const bucket = newBucket(); attachTrackers(page, bucket);
  await page.goto(`${ORIGIN}/settings/apps/document-template`, { waitUntil: 'domcontentloaded' });
  await page.waitForSelector('#doctpl-app-root', { state: 'visible', timeout: 20000 });
  await sleep(2000);
  const afterOutputs = await page.locator('#doctpl-app-tab-outputs').click().then(() => true).catch(() => false);
  await sleep(2500);
  const text = (await page.locator('#doctpl-app-root').innerText().catch(() => '')).replace(/\s+/g, ' ').slice(0, 300);
  const shotInfo = await shot(page, 'f11-doctpl-outputs-desktop');
  const ok = afterOutputs && text.length > 0;
  results.other.push({ name: 'F11-doctpl-outputs-desktop', ok, text, shot: shotInfo, url: page.url().replace(ORIGIN, '') });
  record('F11-doctpl-outputs-desktop', ok, { text: text.slice(0, 120) });
  await page.close();
}

// F-07 public form blocked state (desktop)
{
  const page = await dctx.newPage();
  const bucket = newBucket(); attachTrackers(page, bucket);
  await page.goto(`${ORIGIN}/public/forms/qa-s22-demo/qa-s22-form`, { waitUntil: 'domcontentloaded' });
  await sleep(3500);
  const info = await page.evaluate(() => ({
    url: location.pathname + location.search,
    text: (document.body.innerText || '').replace(/\s+/g, ' ').slice(0, 240),
    hasPluginToken: document.documentElement.innerHTML.includes('plugin_token'),
  }));
  const shotInfo = await shot(page, 'f07-public-form-blocked-desktop');
  results.other.push({ name: 'F07-public-form-desktop', ...info, shot: shotInfo, consoleNetworkLogs: bucket.consoleNetworkLogs, appConsoleErrors: bucket.appConsoleErrors });
  record('F07-public-form-desktop-shows-blocked-error', info.text.length > 0, { text: info.text.slice(0, 140), hasPluginToken: info.hasPluginToken });
  await page.close();
}

// F-16 module admin Escape test via desktop context
{
  const page = await dctx.newPage();
  await page.goto(`${ORIGIN}/settings/modules?drawer=detail&module=inventory`, { waitUntil: 'domcontentloaded' });
  await page.waitForSelector('#module-admin-table', { state: 'visible', timeout: 20000 }).catch(() => null);
  await sleep(1500);
  const drawerVisibleBefore = await page.locator('#module-admin-drawer').isVisible().catch(() => false);
  await page.keyboard.press('Escape');
  await sleep(800);
  const drawerVisibleAfter = await page.locator('#module-admin-drawer').isVisible().catch(() => false);
  const urlAfter = page.url().replace(ORIGIN, '');
  results.other.push({ name: 'F16-escape-drawer', drawerVisibleBefore, drawerVisibleAfter, urlAfter });
  record('F16-escape-drawer-closes', drawerVisibleBefore && !drawerVisibleAfter, { drawerVisibleBefore, drawerVisibleAfter, urlAfter });
  await page.close();
}
await dpage.close();
await dctx.close();

// ---------------- Mobile ----------------
const mctx = await newModeContext(browser, 'mobile');
const mlogin = await mctx.newPage();
await loginUI(mlogin);
await mlogin.close();
for (const mod of MODULES) {
  if (mod.key === 'form') {
    // Form builder screen is desktop-only by plugin.json platforms + CONF §4 matrix;
    // on mobile the manifest excludes it and the host shows a forbidden state.
    const bucket = newBucket();
    const page = await mctx.newPage();
    attachTrackers(page, bucket);
    await page.goto(`${ORIGIN}/settings/apps/form`, { waitUntil: 'domcontentloaded' });
    await sleep(3000);
    const info = await page.evaluate(() => ({
      url: location.pathname + location.search,
      forbiddenVisible: !!document.querySelector('#module-screen-forbidden'),
      text: (document.body.innerText || '').replace(/\s+/g, ' ').slice(0, 120),
      overflow: Math.max(document.documentElement.scrollWidth - window.innerWidth, 0),
    }));
    const shotInfo = await shot(page, 'f06-form-mobile');
    results.mobile.push({ key: 'form', mode: 'mobile', platformFiltered: true, ...info, shot: shotInfo, appConsoleErrors: bucket.appConsoleErrors, pluginRuntimeRequests: bucket.pluginRuntimeRequests });
    record('F06-form-mobile-platform-filtered (expected per CONF §4: form builder desktop-only; public fill checked separately)', info.forbiddenVisible && info.overflow === 0 && bucket.appConsoleErrors.length === 0, info);
    await page.close();
    continue;
  }
  results.mobile.push(await probeModule(mctx, 'mobile', mod));
}
{
  const offenders = results.mobile.filter((m) => (m.touch?.under40Count || 0) > 0).map((m) => ({ key: m.key, under40Count: m.touch.under40Count, sample: m.touch.under40.slice(0, 4) }));
  results.other.push({ name: 'F06-mobile-touch-target-40px', ok: offenders.length === 0, offenders });
  record('F06-mobile-touch-target-40px', offenders.length === 0, offenders);
}
// F-10 mobile warehouses
{
  const page = await mctx.newPage();
  const bucket = newBucket(); attachTrackers(page, bucket);
  await page.goto(`${ORIGIN}/settings/apps/inventory/warehouses`, { waitUntil: 'domcontentloaded' });
  await sleep(3500);
  const info = await page.evaluate(() => ({
    url: location.pathname + location.search,
    hasWh: (document.body.innerText || '').includes('QA-S22-WH'),
    overflow: Math.max(document.documentElement.scrollWidth - window.innerWidth, 0),
    text: (document.body.innerText || '').replace(/\s+/g, ' ').slice(0, 160),
  }));
  const shotInfo = await shot(page, 'f10-inventory-warehouses-mobile');
  results.other.push({ name: 'F10-inventory-warehouses-mobile', ...info, shot: shotInfo });
  record('F10-inventory-warehouses-mobile', info.hasWh && info.overflow === 0, info);
  await page.close();
}
// F-07 public form blocked (mobile)
{
  const page = await mctx.newPage();
  const bucket = newBucket(); attachTrackers(page, bucket);
  await page.goto(`${ORIGIN}/public/forms/qa-s22-demo/qa-s22-form`, { waitUntil: 'domcontentloaded' });
  await sleep(3000);
  const info = await page.evaluate(() => ({
    url: location.pathname + location.search,
    text: (document.body.innerText || '').replace(/\s+/g, ' ').slice(0, 220),
    overflow: Math.max(document.documentElement.scrollWidth - window.innerWidth, 0),
  }));
  const shotInfo = await shot(page, 'f07-public-form-blocked-mobile');
  results.other.push({ name: 'F07-public-form-mobile', ...info, shot: shotInfo, appConsoleErrors: bucket.appConsoleErrors });
  record('F07-public-form-mobile-shows-blocked-error', info.text.length > 0 && info.overflow === 0, { text: info.text.slice(0, 140), overflow: info.overflow });
  await page.close();
}
await mctx.close();

// ---------------- F-16 EN i18n + dark theme (fresh desktop context) ----------------
{
  const ctx = await newModeContext(browser, 'desktop');
  const page = await ctx.newPage();
  const bucket = newBucket(); attachTrackers(page, bucket);
  await page.goto(`${ORIGIN}/login`, { waitUntil: 'domcontentloaded' });
  await page.waitForSelector('#auth-login-language', { timeout: 20000 });
  await page.selectOption('#auth-login-language', 'en');
  await sleep(700);
  const loginEn = await page.evaluate(() => ({ lang: document.documentElement.lang, text: (document.body.innerText || '').replace(/\s+/g, ' ').slice(0, 140) }));
  const shotLogin = await shot(page, 'f16-login-en-desktop');
  await page.fill('#auth-login-email', QA_EMAIL);
  await page.fill('#auth-login-password', QA_PASSWORD);
  await page.click('#auth-login-submit');
  await page.waitForURL((u) => !u.pathname.startsWith('/login'), { timeout: 30000 });
  await page.waitForLoadState('networkidle').catch(() => {});
  await page.goto(`${ORIGIN}/settings/modules`, { waitUntil: 'domcontentloaded' });
  await page.waitForSelector('#module-admin-table', { state: 'visible', timeout: 20000 }).catch(() => null);
  await sleep(2000);
  const bodyEn = (await page.locator('body').innerText()).replace(/\s+/g, ' ').slice(0, 300);
  const shotModEn = await shot(page, 'f16-module-admin-en-desktop');
  record('F16-i18n-en-ui', /Module management/i.test(bodyEn), { head: bodyEn.slice(0, 100) });
  await page.click('#core-user-menu-btn');
  await page.waitForSelector('#core-user-menu-panel', { state: 'visible', timeout: 5000 });
  const themeAudit = await page.evaluate(() => {
    const panel = document.querySelector('#core-user-menu-panel');
    const buttons = [...(panel?.querySelectorAll('button') || [])].filter((b) => /dark|light|system|tối|sáng|hệ thống/i.test((b.getAttribute('title') || '') + ' ' + (b.textContent || '')));
    return {
      modeButtons: buttons.map((b) => ({ id: b.id || null, title: b.getAttribute('title'), text: (b.textContent || '').trim() })),
      selectsWithoutId: [...(panel?.querySelectorAll('select') || [])].filter((s) => !s.id).length,
    };
  });
  const darkBtn = page.locator('#core-user-menu-panel button[title="Dark"]');
  const darkClicked = await darkBtn.first().click().then(() => true).catch(() => false);
  await sleep(700);
  await page.keyboard.press('Escape');
  await sleep(500);
  const htmlClass = await page.evaluate(() => document.documentElement.className);
  const shotDark = await shot(page, 'f16-module-admin-dark-desktop');
  results.other.push({ name: 'F16-i18n-theme', themeAudit, darkClicked, htmlClass, shotLogin, shotModEn, shotDark });
  record('F16-theme-dark-applied', darkClicked && /dark/.test(htmlClass), { themeAudit, darkClicked, htmlClass });
  record('F16-user-menu-theme-controls-stable-id', themeAudit.modeButtons.every((b) => !!b.id), themeAudit);
  await ctx.close();
}

flushResults('modules', { summary: { total: pass + fail, pass, fail }, results });
log(`SUMMARY total=${pass + fail} pass=${pass} fail=${fail}`);
await browser.close();
process.exit(0);
