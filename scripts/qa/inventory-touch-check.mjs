// QA measurement script for TR-S13-001 v2.0 (gói D-13-QA2).
// Đo touch target >= 40px trên Mobile Ionic emulation 390x844 và kiểm tra
// overflow / console.error / raw i18n key trên cả Desktop 1440x1000.
// Không tạo ảnh nghiệm thu; chỉ in số liệu thật ra stdout / .tmp log.
import { createRequire } from 'node:module';
import { readFileSync, writeFileSync } from 'node:fs';

const require = createRequire('D:/Projects/open-erp/e2e/package.json');
const { chromium } = require('playwright');

const login = JSON.parse(readFileSync('D:/Projects/open-erp/.tmp/qa-s13-tenant-login.json', 'utf8')).data;
const lines = [];
const print = (s) => { console.log(s); lines.push(s); };

const browser = await chromium.launch({ headless: true });
for (const mode of [
  { name: 'desktop', width: 1440, height: 1000, mobile: false },
  { name: 'mobile', width: 390, height: 844, mobile: true },
]) {
  const context = await browser.newContext({
    viewport: { width: mode.width, height: mode.height },
    isMobile: mode.mobile,
    hasTouch: mode.mobile,
  });
  await context.addInitScript(({ token, sessionId, refreshToken, user }) => {
    localStorage.setItem('openerp_token', token);
    localStorage.setItem('openerp_session_id', sessionId);
    localStorage.setItem('openerp_refresh_token', refreshToken);
    localStorage.setItem('openerp_user', JSON.stringify(user));
    localStorage.setItem('openerp_lang', 'vi');
  }, {
    token: login.access_token,
    sessionId: login.session_id,
    refreshToken: login.refresh_token,
    user: login.user,
  });

  const page = await context.newPage();
  const errors = [];
  page.on('console', (m) => { if (m.type() === 'error') errors.push(m.text()); });
  page.on('pageerror', (e) => errors.push(e.message));
  page.on('requestfailed', (r) => errors.push(`requestfailed ${r.url()} ${r.failure()?.errorText}`));

  print(`=== ${mode.name} ${mode.width}x${mode.height} ===`);
  try {
    const res = await page.goto('http://localhost:4200/apps/inventory', { waitUntil: 'networkidle', timeout: 60000 });
    await page.waitForSelector('#inventory-root', { timeout: 45000 });
    print(`NAV status=${res?.status()} finalUrl=${page.url()}`);
    print('ROOT visible=' + await page.locator('#inventory-root').isVisible());
    print('LANG stored=' + await page.evaluate(() => localStorage.getItem('openerp_lang')));

    const overflow = await page.evaluate(() => document.documentElement.scrollWidth - window.innerWidth);
    print('OVERFLOW_PX=' + overflow);

    const rawKeys = await page.evaluate(() => {
      const re = /\b(?:inventory|core|system)\.[a-z0-9._-]+\b/gi;
      const found = new Set();
      const walk = document.createTreeWalker(document.body, NodeFilter.SHOW_TEXT);
      while (walk.nextNode()) {
        const t = (walk.currentNode.textContent || '').trim();
        for (const m of t.match(re) || []) found.add(m);
      }
      return [...found].sort();
    });
    print('RAW_I18N_KEYS=' + JSON.stringify(rawKeys));

    const labels = await page.evaluate(() => {
      const wanted = ['Quản lý kho', 'INVENTORY MANAGEMENT', 'Warehouses', 'Theo SKU', 'By SKU',
        'Stock balances', 'Lich su & truy vet', 'Audit and lineage'];
      const text = document.body.innerText;
      return wanted.map((w) => `${w}=${text.includes(w)}`).join(' | ');
    });
    print('LABELS ' + labels);

    const ids = await page.evaluate(() => [...document.querySelectorAll('[id]')]
      .map((e) => e.id).filter((x) => x.startsWith('inventory')).sort());
    print('INVENTORY_IDS=' + JSON.stringify(ids));

    const touch = await page.evaluate(() => {
      const sel = 'button, a[href], input, select, textarea, [role="button"], [role="tab"], label';
      const out = [];
      for (const el of document.querySelectorAll(sel)) {
        const r = el.getBoundingClientRect();
        if (r.width === 0 || r.height === 0) continue;
        const id = el.id || (el.getAttribute('aria-label') || el.textContent || '').trim().slice(0, 32);
        out.push({ id, tag: el.tagName.toLowerCase(), w: Math.round(r.width * 10) / 10, h: Math.round(r.height * 10) / 10 });
      }
      return out;
    });
    const small = touch.filter((t) => t.w < 40 || t.h < 40);
    print(`TOUCH total=${touch.length} under40=${small.length}`);
    for (const t of small.slice(0, 30)) print(`  SMALL ${t.tag} ${t.w}x${t.h} "${t.id}"`);
  } catch (e) {
    print('BROWSER_FAIL ' + e.message);
  }
  print('CONSOLE_ERRORS=' + errors.length);
  for (const e of errors.slice(0, 5)) print('  ' + e);
  await context.close();
}
writeFileSync('D:/Projects/open-erp/.tmp/s13-touch-check.log', lines.join('\n') + '\n');
await browser.close();
