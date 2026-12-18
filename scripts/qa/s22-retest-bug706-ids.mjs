#!/usr/bin/env node
/**
 * Sprint 22 QA retest (TR-S22-001 1.1) — evidence for BUG-706 (Low):
 * residual stable-ID gaps outside BUG-702/703 scope:
 *  - mobile topbar hamburger button has no id (aria-controls fallback needed);
 *  - mobile nav drawer nav links have no id;
 *  - workflow module tab buttons have no id;
 *  - form screen row action buttons reuse static ids across rows (duplicate ids).
 * Also records the verified negative: employee module controls (shadow DOM) all have ids.
 * Read-only browser audit (Playwright Chromium); no credentials printed.
 */
import { createRequire } from 'node:module';
import { existsSync, mkdirSync, readFileSync, writeFileSync } from 'node:fs';
import { join } from 'node:path';

const require = createRequire('D:/Projects/open-erp/e2e/package.json');
const { chromium } = require('playwright');
const ROOT = 'D:/Projects/open-erp';
const ORIGIN = 'http://localhost:4200';
const EVID = join(ROOT, 'docs/sprints/sprint_22_modular_monolith/08_testing/evidence/s22-qa-2026-12-17/retest');
if (!existsSync(EVID)) mkdirSync(EVID, { recursive: true });
const creds = JSON.parse(readFileSync(join(ROOT, '.tmp/qa-s22-creds.json'), 'utf8'));

const out = [];
out.push('# BUG-706 evidence — Sprint 22 QA retest (TR-S22-001 1.1) — 2026-12-17');
out.push('# Read-only DOM audit on :4200 (rebuilt web dist); no credentials/tokens included.');

const browser = await chromium.launch({ headless: true });

async function login(page) {
  await page.goto(`${ORIGIN}/login`, { waitUntil: 'domcontentloaded' });
  await page.fill('#auth-login-email', creds.email);
  await page.fill('#auth-login-password', creds.password);
  await page.click('#auth-login-submit');
  await page.waitForURL((u) => !u.pathname.startsWith('/login'), { timeout: 30000 });
}

// --- Desktop audit ---
{
  const ctx = await browser.newContext({ viewport: { width: 1440, height: 1000 }, locale: 'vi-VN' });
  const page = await ctx.newPage();
  page.setDefaultTimeout(15000);
  await login(page);

  await page.goto(`${ORIGIN}/settings/apps/workflow`, { waitUntil: 'domcontentloaded' });
  await page.waitForSelector('op-workflow-app', { state: 'visible', timeout: 30000 });
  await page.waitForTimeout(3000);
  const wfTabs = await page.evaluate(() => [...document.querySelectorAll('op-workflow-app nav button')]
    .filter((b) => b.getBoundingClientRect().width > 0)
    .map((b) => ({ id: b.id || null, text: (b.textContent || '').trim().replace(/\s+/g, ' ').slice(0, 30) })));
  out.push('## Workflow module (/settings/apps/workflow)');
  out.push(`navButtons=${JSON.stringify(wfTabs)}`);
  out.push(`navButtonsTotal=${wfTabs.length} missingId=${wfTabs.filter((b) => !b.id).length}`);

  await page.goto(`${ORIGIN}/settings/apps/form`, { waitUntil: 'domcontentloaded' });
  await page.waitForSelector('op-form-app', { state: 'visible', timeout: 30000 });
  await page.waitForTimeout(3000);
  const formBtnIds = await page.evaluate(() => {
    const all = [...document.querySelectorAll('button')].filter((b) => b.id && b.id.startsWith('form-screen-'));
    const byId = {};
    for (const b of all) byId[b.id] = (byId[b.id] || 0) + 1;
    return { duplicates: Object.entries(byId).filter(([, n]) => n > 1).map(([id, n]) => `${id}x${n}`), sample: all.slice(0, 8).map((b) => ({ id: b.id, text: (b.textContent || '').trim().replace(/\s+/g, ' ').slice(0, 25) })) };
  });
  out.push('## Form module (/settings/apps/form)');
  out.push(`formScreenStaticIdDuplicates=${JSON.stringify(formBtnIds.duplicates)}`);
  out.push(`formScreenButtonSample=${JSON.stringify(formBtnIds.sample)}`);

  // Employee module renders inside a shadow root; Playwright locator pierces shadow DOM.
  await page.goto(`${ORIGIN}/settings/apps/employee`, { waitUntil: 'domcontentloaded' });
  await page.waitForSelector('#employee-screen-root', { state: 'visible', timeout: 30000 });
  await page.waitForTimeout(3000);
  const emp = await page.locator('#employee-screen-root').evaluate((el) => {
    const nodes = [...el.querySelectorAll('button, a, input, select, textarea')]
      .filter((x) => x.getBoundingClientRect().width > 0);
    return { total: nodes.length, missingCount: nodes.filter((x) => !x.id).length, withIds: nodes.map((x) => x.id) };
  });
  out.push('## Employee module (/settings/apps/employee, shadow DOM #employee-screen-root) — verified negative');
  out.push(`controlAudit=${JSON.stringify(emp)}`);
  await ctx.close();
}

// --- Mobile audit ---
{
  const ctx = await browser.newContext({ viewport: { width: 390, height: 844 }, isMobile: true, hasTouch: true, deviceScaleFactor: 3, locale: 'vi-VN' });
  const page = await ctx.newPage();
  page.setDefaultTimeout(15000);
  await login(page);
  await page.goto(`${ORIGIN}/settings/modules`, { waitUntil: 'domcontentloaded' });
  await page.waitForSelector('#module-admin-screen', { state: 'visible', timeout: 30000 });
  await page.waitForTimeout(1500);
  const hamburger = await page.evaluate(() => {
    const btn = document.querySelector('button[aria-controls="mobile-nav-drawer"]');
    if (!btn) return { exists: false };
    const r = btn.getBoundingClientRect();
    return { exists: true, id: btn.id || null, ariaLabel: btn.getAttribute('aria-label'), ariaControls: btn.getAttribute('aria-controls'), w: Math.round(r.width), h: Math.round(r.height) };
  });
  out.push('## Mobile 390x844 topbar');
  out.push(`hamburger=${JSON.stringify(hamburger)}`);
  if (hamburger.exists) {
    await page.click('button[aria-controls="mobile-nav-drawer"]');
    await page.waitForTimeout(600);
    const drawer = await page.evaluate(() => {
      const panel = document.querySelector('#mobile-nav-drawer-panel') || document.querySelector('[id*="mobile-nav-drawer"]') || document.body;
      const nodes = [...panel.querySelectorAll('button, select, a')].filter((el) => el.getBoundingClientRect().width > 0);
      return nodes.map((el) => ({ tag: el.tagName.toLowerCase(), id: el.id || null, text: (el.textContent || el.getAttribute('aria-label') || '').trim().replace(/\s+/g, ' ').slice(0, 30) }));
    });
    out.push(`drawerControls=${JSON.stringify(drawer)}`);
    out.push(`drawerControlsMissingId=${drawer.filter((x) => !x.id).length}`);
  }
  await ctx.close();
}
await browser.close();
writeFileSync(join(EVID, 'bug-706-residual-stable-id-gaps.log'), out.join('\n') + '\n');
console.log(out.join('\n'));
