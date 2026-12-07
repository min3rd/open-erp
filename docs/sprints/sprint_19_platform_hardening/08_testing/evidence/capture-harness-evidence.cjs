#!/usr/bin/env node
/**
 * Sprint 19 QA — capture dual-mode evidence for TR-S19-001 (AC-S19-29).
 *
 * Runs the canonical `e2e/harness` journey (filter -> sort -> page ->
 * context menu -> drawer -> save) on Desktop 1440x900 and Mobile 390x844,
 * records overflow/console/touch-target measurements and writes full-viewport
 * PNG screenshots next to this script.
 *
 * Usage: node docs/sprints/sprint_19_platform_hardening/08_testing/evidence/capture-harness-evidence.cjs
 */
'use strict';

const { spawn } = require('node:child_process');
const fs = require('node:fs');
const path = require('node:path');
const { chromium } = require('D:/Projects/open-erp/e2e/node_modules/playwright');

const REPO_ROOT = 'D:/Projects/open-erp';
const EVIDENCE_DIR = __dirname;
const HARNESS_ROOT = path.join(REPO_ROOT, 'e2e', 'harness');
const SERVER_SCRIPT = path.join(REPO_ROOT, 'e2e', 'scripts', 'static-server.mjs');
const PORT = Number(process.env.S19_EVIDENCE_PORT || 4180);
const BASE_URL = `http://127.0.0.1:${PORT}`;

const measurements = {
  capturedAt: new Date().toISOString(),
  baselineCommit: 'e6be3e9d5b255e504a0aa05199a613f5a5a18881',
  harnessRoot: HARNESS_ROOT,
  baseUrl: BASE_URL,
  desktop: null,
  mobile: null,
};

function sleep(ms) {
  return new Promise((resolve) => setTimeout(resolve, ms));
}

async function waitForServer() {
  for (let attempt = 0; attempt < 60; attempt += 1) {
    try {
      const response = await fetch(`${BASE_URL}/index.html`, { cache: 'no-store' });
      if (response.ok) {
        return;
      }
    } catch {
      // server not ready yet
    }
    await sleep(200);
  }
  throw new Error('static server did not become ready');
}

function createDiagnostics(page) {
  const consoleErrors = [];
  const pageErrors = [];
  page.on('console', (message) => {
    if (message.type() === 'error') {
      consoleErrors.push(message.text());
    }
  });
  page.on('pageerror', (error) => pageErrors.push(error.message));
  return { consoleErrors, pageErrors };
}

async function measureOverflow(page) {
  return page.evaluate(() => {
    const doc = document.documentElement;
    const body = document.body;
    return {
      innerWidth: window.innerWidth,
      innerHeight: window.innerHeight,
      documentScrollWidth: doc.scrollWidth,
      bodyScrollWidth: body.scrollWidth,
      overflowPx: Math.max(doc.scrollWidth, body.scrollWidth) - window.innerWidth,
    };
  });
}

async function measureStickyTable(page) {
  return page.evaluate(() => {
    const scroll = document.querySelector('#s19-harness-table-scroll');
    const header = document.querySelector('#s19-harness-col-name');
    const footer = document.querySelector('#s19-harness-table-footer');
    return {
      scrollHeight: scroll.scrollHeight,
      clientHeight: scroll.clientHeight,
      headerTop: header.getBoundingClientRect().top,
      footerTop: footer.getBoundingClientRect().top,
      scrollTop: scroll.scrollTop,
    };
  });
}

async function measureTouchTargets(page, selectors) {
  const result = [];
  for (const selector of selectors) {
    const box = await page.locator(selector).boundingBox();
    result.push({
      selector,
      height: box ? Math.round(box.height * 100) / 100 : null,
      width: box ? Math.round(box.width * 100) / 100 : null,
    });
  }
  const rendered = result.filter((entry) => entry.height !== null);
  return {
    targets: result,
    minHeight: Math.min(...rendered.map((entry) => entry.height)),
    allAtLeast40: rendered.every((entry) => entry.height >= 40),
  };
}

async function waitForIdle(page) {
  await page.evaluate(() => new Promise((resolve) => requestAnimationFrame(() => resolve())));
}

async function captureDesktop(browser) {
  const context = await browser.newContext({
    viewport: { width: 1440, height: 900 },
    deviceScaleFactor: 1,
    isMobile: false,
    hasTouch: false,
  });
  const page = await context.newPage();
  const diagnostics = createDiagnostics(page);
  const states = [];

  await page.goto(`${BASE_URL}/`);
  await page.locator('#s19-harness-root').waitFor({ state: 'visible' });
  await page.evaluate(() => document.fonts.ready);

  // Journey step 1: filter to active records, choose 5 rows/page and go to page 2.
  await page.locator('#s19-harness-filter-status').selectOption('active');
  await page.locator('#s19-harness-page-size').selectOption('5');
  await page.locator('#s19-harness-page-next').click();
  await page.locator('#s19-harness-page-label').waitFor();
  await waitForIdle(page);
  const overflowBefore = await measureOverflow(page);
  const stickyBefore = await measureStickyTable(page);
  states.push({
    name: 'filter-page',
    pageLabel: await page.locator('#s19-harness-page-label').textContent(),
    rowCount: await page.locator('#s19-harness-table-body > tr').count(),
    overflow: overflowBefore,
    stickyBefore,
  });
  await page.screenshot({ path: path.join(EVIDENCE_DIR, 'flow-g6-desktop-01-filter-page.png') });

  // Journey step 2: sticky header/footer proof after scrolling table content.
  await page.locator('#s19-harness-table-scroll').evaluate((element) => {
    element.scrollTop = element.scrollHeight;
  });
  await waitForIdle(page);
  const stickyAfter = await measureStickyTable(page);
  states.push({
    name: 'sticky-scrolled',
    stickyAfter,
    headerDeltaPx: Math.abs(stickyAfter.headerTop - stickyBefore.headerTop),
    footerDeltaPx: Math.abs(stickyAfter.footerTop - stickyBefore.footerTop),
  });

  // Journey step 3: right-click context menu on a visible row.
  await page.locator('#s19-harness-row-emp-009').click({ button: 'right' });
  await page.locator('#s19-harness-context-menu').waitFor({ state: 'visible' });
  await page.screenshot({ path: path.join(EVIDENCE_DIR, 'flow-g6-desktop-02-context-menu.png') });
  states.push({ name: 'context-menu', visible: true });

  // Journey step 4: edit from context menu -> drawer -> save -> toast.
  await page.locator('#s19-harness-context-edit').click();
  await page.locator('#s19-harness-drawer').waitFor({ state: 'visible' });
  const drawerValue = await page.locator('#s19-harness-drawer-input-name').inputValue();
  await page.screenshot({ path: path.join(EVIDENCE_DIR, 'flow-g6-desktop-03-drawer-edit.png') });
  states.push({ name: 'drawer-edit', drawerValue });

  await page.locator('#s19-harness-drawer-input-name').fill('Lan Pham QA');
  await page.locator('#s19-harness-drawer-save').click();
  await page.locator('#s19-harness-toast').waitFor({ state: 'visible' });
  await page.screenshot({ path: path.join(EVIDENCE_DIR, 'flow-g6-desktop-04-saved-toast.png') });
  states.push({
    name: 'saved-toast',
    toast: await page.locator('#s19-harness-toast').textContent(),
    firstRowName: await page.locator('#s19-harness-row-emp-009 td').first().textContent(),
  });

  // Journey step 5: 20-row page, scroll the table body to prove sticky header/footer.
  await page.locator('#s19-harness-page-size').selectOption('20');
  await waitForIdle(page);
  const stickyBeforeFull = await measureStickyTable(page);
  await page.locator('#s19-harness-table-scroll').evaluate((element) => {
    element.scrollTop = element.scrollHeight;
  });
  await waitForIdle(page);
  const stickyAfterFull = await measureStickyTable(page);
  await page.screenshot({ path: path.join(EVIDENCE_DIR, 'flow-g6-desktop-05-sticky-scrolled.png') });
  states.push({
    name: 'sticky-scrolled-full-page',
    rowCount: await page.locator('#s19-harness-table-body > tr').count(),
    stickyBefore: stickyBeforeFull,
    stickyAfter: stickyAfterFull,
    headerDeltaPx: Math.abs(stickyAfterFull.headerTop - stickyBeforeFull.headerTop),
    footerDeltaPx: Math.abs(stickyAfterFull.footerTop - stickyBeforeFull.footerTop),
  });

  // Journey step 6: sort toggles and URL-independent list state remains usable.
  await page.locator('#s19-harness-btn-sort-name').click();
  const firstRowDesc = await page.locator('#s19-harness-table-body > tr').first().getAttribute('id');

  const result = {
    viewport: { width: 1440, height: 900 },
    overflow: await measureOverflow(page),
    consoleErrors: diagnostics.consoleErrors,
    pageErrors: diagnostics.pageErrors,
    states,
    firstRowAfterSortDesc: firstRowDesc,
  };
  await context.close();
  return result;
}

async function captureMobile(browser) {
  const context = await browser.newContext({
    viewport: { width: 390, height: 844 },
    deviceScaleFactor: 2,
    isMobile: true,
    hasTouch: true,
  });
  const page = await context.newPage();
  const diagnostics = createDiagnostics(page);
  const states = [];

  await page.goto(`${BASE_URL}/`);
  await page.locator('#s19-harness-root').waitFor({ state: 'visible' });
  await page.evaluate(() => document.fonts.ready);

  // Journey step 1: mobile navigation.
  await page.locator('#s19-harness-btn-mobile-nav').click();
  await page.locator('#s19-harness-mobile-nav').waitFor({ state: 'visible' });
  const overflowNav = await measureOverflow(page);
  await page.screenshot({ path: path.join(EVIDENCE_DIR, 'flow-g6-mobile-01-mobile-nav.png') });
  states.push({ name: 'mobile-nav', overflow: overflowNav });
  await page.locator('#s19-harness-btn-mobile-nav').click();

  // Journey step 2: filter + paging on mobile.
  await page.locator('#s19-harness-filter-status').selectOption('active');
  await page.locator('#s19-harness-page-size').selectOption('5');
  await page.locator('#s19-harness-page-next').click();
  await waitForIdle(page);
  const overflowFilter = await measureOverflow(page);
  const touchTargets = await measureTouchTargets(page, [
    '#s19-harness-btn-open-drawer',
    '#s19-harness-filter-status',
    '#s19-harness-search',
    '#s19-harness-page-size',
    '#s19-harness-btn-sort-name',
    '#s19-harness-page-prev',
    '#s19-harness-page-next',
    '#s19-harness-row-actions-emp-009',
  ]);
  await page.screenshot({ path: path.join(EVIDENCE_DIR, 'flow-g6-mobile-02-filter-page.png') });
  states.push({
    name: 'filter-page',
    pageLabel: await page.locator('#s19-harness-page-label').textContent(),
    rowCount: await page.locator('#s19-harness-table-body > tr').count(),
    overflow: overflowFilter,
    touchTargets,
  });

  // Journey step 3: row action -> context menu -> drawer on touch.
  await page.locator('#s19-harness-row-actions-emp-009').click();
  await page.locator('#s19-harness-context-menu').waitFor({ state: 'visible' });
  await page.screenshot({ path: path.join(EVIDENCE_DIR, 'flow-g6-mobile-03-context-menu.png') });
  await page.locator('#s19-harness-context-edit').click();
  await page.locator('#s19-harness-drawer').waitFor({ state: 'visible' });
  const drawerValue = await page.locator('#s19-harness-drawer-input-name').inputValue();
  const overflowDrawer = await measureOverflow(page);
  await page.screenshot({ path: path.join(EVIDENCE_DIR, 'flow-g6-mobile-04-drawer-edit.png') });
  states.push({ name: 'drawer-edit', drawerValue, overflow: overflowDrawer });

  const result = {
    viewport: { width: 390, height: 844 },
    overflow: await measureOverflow(page),
    consoleErrors: diagnostics.consoleErrors,
    pageErrors: diagnostics.pageErrors,
    states,
  };
  await context.close();
  return result;
}

async function main() {
  const server = spawn(process.execPath, [SERVER_SCRIPT, '--root', HARNESS_ROOT, '--port', String(PORT)], {
    cwd: REPO_ROOT,
    env: { ...process.env, S19_EVIDENCE: '1' },
    stdio: ['ignore', 'pipe', 'pipe'],
  });
  let serverLog = '';
  server.stdout.on('data', (chunk) => { serverLog += chunk.toString(); });
  server.stderr.on('data', (chunk) => { serverLog += chunk.toString(); });

  try {
    await waitForServer();
    const browser = await chromium.launch({ headless: true });
    try {
      measurements.desktop = await captureDesktop(browser);
      measurements.mobile = await captureMobile(browser);
    } finally {
      await browser.close();
    }
  } finally {
    server.kill();
  }

  measurements.serverLog = serverLog.trim();
  fs.writeFileSync(
    path.join(EVIDENCE_DIR, 's19-harness-measurements.json'),
    `${JSON.stringify(measurements, null, 2)}\n`,
    'utf8',
  );

  const consoleTotal =
    measurements.desktop.consoleErrors.length +
    measurements.mobile.consoleErrors.length;
  const pageErrorTotal =
    measurements.desktop.pageErrors.length +
    measurements.mobile.pageErrors.length;
  const overflowTotal = [measurements.desktop.overflow.overflowPx, measurements.mobile.overflow.overflowPx];
  const touchOk = measurements.mobile.states
    .filter((state) => state.touchTargets)
    .every((state) => state.touchTargets.allAtLeast40);

  console.log(JSON.stringify({
    desktopOverflowPx: measurements.desktop.overflow.overflowPx,
    mobileOverflowPx: measurements.mobile.overflow.overflowPx,
    consoleErrors: consoleTotal,
    pageErrors: pageErrorTotal,
    mobileTouchTargetsAtLeast40: touchOk,
  }, null, 2));

  if (consoleTotal > 0 || pageErrorTotal > 0 || overflowTotal.some((value) => value > 0) || !touchOk) {
    process.exitCode = 1;
  }
}

main().catch((error) => {
  console.error(error);
  process.exitCode = 1;
});
