// QA final verification for TR-S13-001 v2.1 (gói D-13-QA3).
// Chạy trên baseline cuối (PM rebuild 19:01): đo ownership của touch target <40px
// và raw i18n key — phân loại plugin-owned (#inventory-root) vs host/Core chrome.
// Không mock API, không tạo ảnh; in số liệu thật ra stdout + .tmp/s13-final-check.log.
import { createRequire } from 'node:module';
import { readFileSync, writeFileSync } from 'node:fs';

const require = createRequire('D:/Projects/open-erp/e2e/package.json');
const { chromium } = require('playwright');
const BASE = 'http://localhost:8088';
const login = JSON.parse(readFileSync('D:/Projects/open-erp/.tmp/qa-s13-tenant-login.json', 'utf8')).data;
const lines = [];
const print = (s) => { console.log(s); lines.push(s); };

// --- API envelope smoke (real gateway, token thật) ---
const endpoints = [
  '/api/v1/plugins/runtime/inventory/api/v1/inventory/warehouses?page=0&size=20',
  '/api/v1/plugins/runtime/inventory/api/v1/inventory/skus?page=0&size=20',
  '/api/v1/plugins/runtime/inventory/api/v1/inventory/stock-balances',
];
print('=== API envelope smoke ===');
for (const path of endpoints) {
  try {
    const res = await fetch(BASE + path, { headers: { Authorization: `Bearer ${login.access_token}` } });
    const json = await res.json();
    print(`API ${res.status} ${json.code} success=${json.success} ${path}`);
  } catch (e) {
    print(`API_FAIL ${path} ${e.message}`);
  }
}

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

    // Touch ownership: mọi phần tử tương tác visible có kích thước <40px, gắn nhãn owner.
    const small = await page.evaluate(() => {
      const root = document.querySelector('#inventory-root');
      const sel = 'button, a[href], input, select, textarea, [role="button"], [role="tab"], label';
      const out = [];
      for (const el of document.querySelectorAll(sel)) {
        const r = el.getBoundingClientRect();
        if (r.width === 0 || r.height === 0) continue;
        if (r.width >= 40 && r.height >= 40) continue;
        const id = el.id || (el.getAttribute('aria-label') || el.textContent || '').trim().slice(0, 32);
        const inRoot = !!root && root.contains(el);
        const nav = el.closest('nav[id]');
        const ancestorId = (() => {
          let p = el;
          while (p && p !== document.body) { if (p.id) return p.id; p = p.parentElement; }
          return '';
        })();
        out.push({ id, tag: el.tagName.toLowerCase(), w: Math.round(r.width * 10) / 10, h: Math.round(r.height * 10) / 10,
          owner: inRoot ? 'plugin' : 'host', navId: nav?.id || '', ancestorId });
      }
      return out;
    });
    const pluginSmall = small.filter((s) => s.owner === 'plugin');
    const hostSmall = small.filter((s) => s.owner === 'host');
    print(`TOUCH_SMALL total=${small.length} plugin=${pluginSmall.length} host=${hostSmall.length}`);
    for (const s of pluginSmall) print(`  PLUGIN_SMALL ${s.tag} ${s.w}x${s.h} "${s.id}" ancestor=${s.ancestorId}`);
    for (const s of hostSmall) print(`  HOST_SMALL ${s.tag} ${s.w}x${s.h} "${s.id}" nav=${s.navId} ancestor=${s.ancestorId}`);

    // Raw i18n key: trong root vs toàn document, kèm vị trí ancestor/nav.
    const raw = await page.evaluate(() => {
      const root = document.querySelector('#inventory-root');
      const re = /\b(?:inventory|core|system)\.[a-z0-9._-]+\b/gi;
      const scan = (scope) => {
        const found = [];
        const walker = document.createTreeWalker(scope, NodeFilter.SHOW_TEXT);
        while (walker.nextNode()) {
          const t = (walker.currentNode.textContent || '').trim();
          const m = t.match(re);
          if (!m) continue;
          const el = walker.currentNode.parentElement;
          const nav = el?.closest('nav[id]');
          let a = el, aid = '';
          while (a && a !== document.body) { if (a.id) { aid = a.id; break; } a = a.parentElement; }
          for (const k of m) found.push({ key: k, navId: nav?.id || '', ancestorId: aid });
        }
        return found;
      };
      return { inRoot: root ? scan(root) : [], wholeDoc: scan(document.body) };
    });
    print(`RAW_KEY inRoot=${raw.inRoot.length} wholeDoc=${raw.wholeDoc.length}`);
    for (const k of raw.inRoot) print(`  PLUGIN_RAW ${k.key}`);
    for (const k of raw.wholeDoc) print(`  HOST_RAW ${k.key} nav=${k.navId} ancestor=${k.ancestorId}`);

    const ids = await page.evaluate(() => [...document.querySelectorAll('[id]')]
      .map((e) => e.id).filter((x) => x.startsWith('inventory-')).sort());
    print(`STABLE_IDS inventory-* count=${ids.length}`);

    const labels = await page.evaluate(() => {
      const rootText = document.querySelector('#inventory-root')?.innerText || '';
      const wanted = ['Theo SKU', 'By SKU', 'Lich su & truy vet', 'Audit and lineage', 'Ton kho', 'Stock balances'];
      return wanted.map((w) => `${w}=${rootText.includes(w)}`).join(' | ');
    });
    print('ROOT_LABELS ' + labels);
  } catch (e) {
    print('BROWSER_FAIL ' + e.message);
  }
  print('CONSOLE_ERRORS=' + errors.length);
  for (const e of errors.slice(0, 5)) print('  ' + e);
  await context.close();
}
writeFileSync('D:/Projects/open-erp/.tmp/s13-final-check.log', lines.join('\n') + '\n');
await browser.close();
