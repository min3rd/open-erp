#!/usr/bin/env node
/**
 * Sprint 13 scope delta (2026-12-16) — read-only DOM probe used to calibrate
 * the canonical QA script inventory-scope-delta-browser.mjs. No evidence.
 */
import { createRequire } from 'node:module';
const require = createRequire('D:/Projects/open-erp/e2e/package.json');
const { chromium } = require('playwright');
const BASE = 'http://localhost:8088';
const ORIGIN = 'http://localhost:4200';
const PASSWORD = 'QaS13!2026';
const email = 'qa-s13-inventory@example.com';
const login = await (await fetch(`${BASE}/api/v1/auth/login`, {
  method: 'POST', headers: { 'Content-Type': 'application/json' },
  body: JSON.stringify({ email, password: PASSWORD }),
})).json();
const browser = await chromium.launch({ headless: true });
for (const mode of ['desktop', 'mobile']) {
  const ctx = await browser.newContext({
    viewport: mode === 'desktop' ? { width: 1440, height: 1000 } : { width: 390, height: 844 },
    isMobile: mode === 'mobile', hasTouch: mode === 'mobile',
  });
  await ctx.addInitScript((l) => {
    localStorage.setItem('openerp_token', l.data.access_token);
    localStorage.setItem('openerp_session_id', l.data.session_id);
    localStorage.setItem('openerp_refresh_token', l.data.refresh_token);
    localStorage.setItem('openerp_user', JSON.stringify(l.data.user));
    localStorage.setItem('openerp_lang', 'vi');
  }, login);
  const page = await ctx.newPage();
  const errors = [];
  page.on('console', (m) => { if (m.type() === 'error') errors.push(m.text().slice(0, 180)); });
  page.on('pageerror', (e) => errors.push('pageerror: ' + e.message.slice(0, 180)));
  await page.goto(`${ORIGIN}/settings/apps/inventory/apps/inventory/receipts?warehouse=KHO-HCM&size=200`, { waitUntil: 'networkidle', timeout: 90000 });
  await page.waitForSelector('#inventory-root', { timeout: 60000 });
  await page.waitForTimeout(1500);
  const list = await page.evaluate(() => {
    const ctxv = document.getElementById('inventory-receipt-warehouse-context-value');
    const picker = document.getElementById('inventory-receipt-warehouse-picker');
    const rows = [...document.querySelectorAll('[id^="inventory-receipt-list-table-row-"]')].slice(0, 3).map((r) => ({ id: r.id, text: (r.innerText || '').replace(/\s+/g, ' ').slice(0, 220) }));
    const detailBtns = [...document.querySelectorAll('[id^="inventory-receipt-row-view-detail-"]')].slice(0, 3).map((b) => b.id);
    const dates = [...document.querySelectorAll('#inventory-receipt-list-table td')].map((t) => (t.innerText || '').trim()).filter((t) => /\d{2}\/\d{2}\/\d{4}|\d{4}-\d{2}-\d{2}/.test(t)).slice(0, 5);
    return {
      url: location.href,
      context: ctxv?.innerText || null,
      picker: picker ? { tag: picker.tagName, value: picker.value, options: [...picker.querySelectorAll('option')].map((o) => ({ value: o.value, text: o.textContent.trim() })).slice(0, 6) } : null,
      rows, detailBtns, dates,
      viewport: { iw: window.innerWidth, sw: document.documentElement.scrollWidth },
    };
  });
  console.log(`\n=== ${mode} LIST ===\n` + JSON.stringify(list, null, 2));
  if (list.detailBtns.length) {
    await page.locator(`#${list.detailBtns[0]}`).click();
    await page.waitForTimeout(1500);
    const drawer = await page.evaluate(() => {
      const pickText = (id) => document.getElementById(id)?.innerText?.replace(/\s+/g, ' ').slice(0, 200) || null;
      const ids = [...document.querySelectorAll('#inventory-root [id]')].map((e) => e.id);
      return {
        url: location.href,
        stepper: pickText('inventory-receipt-stepper'),
        steps: ['inventory-receipt-step-1', 'inventory-receipt-step-2', 'inventory-receipt-step-3'].map((id) => ({ id, exists: !!document.getElementById(id), aria: document.getElementById(id)?.getAttribute('aria-current'), text: pickText(id) })),
        lineWh: ids.filter((x) => x.startsWith('inventory-receipt-line-warehouse-')).map((x) => ({ id: x, text: pickText(x) })),
        skuPickers: ids.filter((x) => x.startsWith('inventory-receipt-sku-picker-') && !x.includes('-list') && !x.includes('-option') && !x.includes('-more') && !x.includes('-loading')).map((x) => ({ id: x, value: document.getElementById(x)?.value })),
        buttons: ids.filter((x) => /^inventory-receipt-(btn|input)-/.test(x)).slice(0, 20),
        dateCells: [...document.querySelectorAll('#inventory-root td,[id^="inventory-receipt-detail-"]')].map((e) => (e.innerText || '').trim()).filter((t) => /\d{2}\/\d{2}\/\d{4}|\d{4}-\d{2}-\d{2}/.test(t)).slice(0, 6),
        drawerFooter: [...document.querySelectorAll('[drawer-footer]')].map((e) => ({ id: e.id, cls: String(e.className).slice(0, 160) })),
      };
    });
    console.log(`=== ${mode} DRAWER ===\n` + JSON.stringify(drawer, null, 2));
  }
  console.log(`=== ${mode} ERRORS === ` + JSON.stringify(errors));
  await ctx.close();
}
await browser.close();
