#!/usr/bin/env node
/**
 * Sprint 22 QA retest (TR-S22-001 1.1) — supplementary evidence for newly
 * observed defects BUG-704 (workflow raw-entity JSON corruption) and BUG-705
 * (served form i18n dictionaries missing FORM_NOT_* keys). Sanitized logs.
 */
import { createRequire } from 'node:module';
import { existsSync, mkdirSync, readFileSync, writeFileSync } from 'node:fs';
import { join } from 'node:path';

const require = createRequire('D:/Projects/open-erp/e2e/package.json');
const { chromium } = require('playwright');
const ROOT = 'D:/Projects/open-erp';
const API = 'http://localhost:8090';
const ORIGIN = 'http://localhost:4200';
const EVID = join(ROOT, 'docs/sprints/sprint_22_modular_monolith/08_testing/evidence/s22-qa-2026-12-17/retest');
if (!existsSync(EVID)) mkdirSync(EVID, { recursive: true });
const creds = JSON.parse(readFileSync(join(ROOT, '.tmp/qa-s22-creds.json'), 'utf8'));

const loginRes = await fetch(`${API}/api/v1/auth/login`, {
  method: 'POST', headers: { 'Content-Type': 'application/json' },
  body: JSON.stringify({ email: creds.email, password: creds.password }),
});
const login = await loginRes.json();
const token = login.data.access_token;
writeFileSync(join(ROOT, '.tmp/qa-s22-token.txt'), token);
const auth = { Authorization: `Bearer ${token}` };

const b704 = [];
b704.push(`# BUG-704 evidence — Sprint 22 QA retest (TR-S22-001 1.1) — 2026-12-17`);
b704.push(`# Sanitized: no token/cookie/secret included.`);
b704.push(`GET /api/v1/workflow/triggers`);
const trigRes = await fetch(`${API}/api/v1/workflow/triggers`, { headers: auth });
const trigText = await trigRes.text();
let trigParse = 'OK';
try { JSON.parse(trigText); } catch (e) { trigParse = String(e.message); }
b704.push(`  status=${trigRes.status} bytes=${trigText.length} contentType=${trigRes.headers.get('content-type')}`);
b704.push(`  jsonParse=${trigParse}`);
b704.push(`  containsHibernateHolder=${trigText.includes('$$_hibernate_entity_entry_holder')} containsINTERNAL_SERVER_ERROR=${trigText.includes('INTERNAL_SERVER_ERROR')}`);
b704.push(`  tail=${JSON.stringify(trigText.slice(-220))}`);

const instRes = await fetch(`${API}/api/v1/workflow/instances`, { headers: auth });
const instText = await instRes.text();
let instJson = null;
try { instJson = JSON.parse(instText); } catch { /* ignore */ }
const firstInst = instJson?.data?.items?.[0];
b704.push(`GET /api/v1/workflow/instances status=${instRes.status} items=${instJson?.data?.items?.length ?? 'n/a'} firstId=${firstInst?.id ?? 'n/a'}`);
if (firstInst?.id) {
  b704.push(`GET /api/v1/workflow/instances/${firstInst.id}`);
  const progRes = await fetch(`${API}/api/v1/workflow/instances/${firstInst.id}`, { headers: auth });
  const progText = await progRes.text();
  let progParse = 'OK';
  try { JSON.parse(progText); } catch (e) { progParse = String(e.message); }
  b704.push(`  status=${progRes.status} bytes=${progText.length} contentType=${progRes.headers.get('content-type')}`);
  b704.push(`  jsonParse=${progParse}`);
  b704.push(`  containsHibernateHolder=${progText.includes('$$_hibernate_entity_entry_holder')} containsHibernatePrevious=${progText.includes('$$_hibernate_previous_managed_entity')} startsWithProgress=${progText.startsWith('{"success":true,"code":"WORKFLOW_INSTANCE_PROGRESS"')}`);
  b704.push(`  tail=${JSON.stringify(progText.slice(-220))}`);
}

// UI evidence: clicking a run in the Runs tab fails because progress endpoint body is corrupt.
const browser = await chromium.launch({ headless: true });
const ctx = await browser.newContext({ viewport: { width: 1440, height: 1000 }, locale: 'vi-VN' });
const page = await ctx.newPage();
page.setDefaultTimeout(15000);
const uiResp = [];
page.on('response', (r) => {
  const u = r.url();
  if (u.includes('/api/v1/workflow/instances/')) uiResp.push(`${r.request().method()} ${new URL(u).pathname} ${r.status()}`);
});
await page.goto(`${ORIGIN}/login`, { waitUntil: 'domcontentloaded' });
await page.fill('#auth-login-email', creds.email);
await page.fill('#auth-login-password', creds.password);
await page.click('#auth-login-submit');
await page.waitForURL((u) => !u.pathname.startsWith('/login'), { timeout: 30000 });
await page.goto(`${ORIGIN}/settings/apps/workflow`, { waitUntil: 'domcontentloaded' });
await page.waitForSelector('op-workflow-app', { state: 'visible', timeout: 30000 });
await page.waitForTimeout(2600);
await page.locator('op-workflow-app nav button', { hasText: 'Lượt chạy' }).first().click();
await page.waitForTimeout(2200);
const openBtn = page.locator('#workflow-screen-btn-23').first();
const openCount = await openBtn.count();
b704.push(`UI runs tab open-run button count=${openCount}`);
if (openCount > 0) {
  await openBtn.click();
  await page.waitForTimeout(2200);
  const body = (await page.locator('op-workflow-app').innerText()).replace(/\s+/g, ' ');
  const errText = body.includes('PLUGIN_WORKFLOW_ERROR_RUN') ? 'PLUGIN_WORKFLOW_ERROR_RUN' : (body.includes('Không thể') || body.includes('lỗi') ? 'error-banner' : 'none-detected');
  b704.push(`UI after open run: errorText=${errText}`);
  b704.push(`UI body excerpt=${JSON.stringify(body.slice(0, 420))}`);
  await page.screenshot({ path: join(EVID, 'retest-bug704-workflow-run-detail-error-desktop.png'), fullPage: false });
  b704.push('screenshot=evidence/s22-qa-2026-12-17/retest/retest-bug704-workflow-run-detail-error-desktop.png');
}
b704.push(`UI responses=${JSON.stringify(uiResp)}`);
await ctx.close();
await browser.close();
writeFileSync(join(EVID, 'bug-704-workflow-serialization-corrupt.log'), b704.join('\n') + '\n');

// BUG-705: served module dictionary vs plugin source dictionary
const b705 = [];
b705.push('# BUG-705 evidence — Sprint 22 QA retest (TR-S22-001 1.1) — 2026-12-17');
b705.push('# Served module i18n dictionaries (/modules/form/i18n/{vi,en}.json) come from src/frontend/web/public/i18n; plugin source keys were not merged/rebuilt.');
for (const lang of ['vi', 'en']) {
  const src = JSON.parse(readFileSync(join(ROOT, `plugins/form/web/src/i18n/${lang}.json`), 'utf8'));
  const pub = JSON.parse(readFileSync(join(ROOT, `src/frontend/web/public/i18n/${lang}.json`), 'utf8'));
  const missing = Object.keys(src).filter((k) => !(k in pub));
  const servedRes = await fetch(`${ORIGIN}/modules/form/i18n/${lang}.json`);
  const servedText = await servedRes.text();
  let served = null;
  try { served = JSON.parse(servedText); } catch { /* ignore */ }
  b705.push(`lang=${lang} sourceKeys=${Object.keys(src).length} publicKeys=${Object.keys(pub).length} missingCount=${missing.length}`);
  b705.push(`  missingKeys=${JSON.stringify(missing)}`);
  b705.push(`  served status=${servedRes.status} bytes=${servedText.length} has_FORM_NOT_PUBLISHED=${Boolean(served && 'FORM_NOT_PUBLISHED' in served)} has_FORM_NOT_FOUND=${Boolean(served && 'FORM_NOT_FOUND' in served)} has_ENTITY_WRITE_STATUS_SKIPPED=${Boolean(served && 'PLUGIN_FORM_ENTITY_WRITE_STATUS_SKIPPED' in served)}`);
}
writeFileSync(join(EVID, 'bug-705-form-i18n-dictionary-missing-keys.log'), b705.join('\n') + '\n');

console.log(b704.join('\n'));
console.log('---');
console.log(b705.join('\n'));
