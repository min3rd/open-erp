#!/usr/bin/env node
/**
 * REFACTOR-3 / AC-S19-23 Ionic mobile DOM audit.
 *
 * Logs into the running Ionic app (390x844 touch emulation) and records every
 * element id in the light DOM plus each open shadow root. Evidence is written
 * next to the web audit so QA can embed both in TR-S19-001.
 *
 * Usage:
 *   node e2e/scripts/dom-id-audit-mobile.mjs --base-url http://localhost:8100 \
 *     --out docs/sprints/sprint_19_platform_hardening/08_testing/evidence/s19-tr15-dom-mobile-app
 */
import { chromium } from 'playwright';
import { mkdirSync, writeFileSync } from 'node:fs';
import { join, resolve } from 'node:path';

function arg(name, fallback) {
  const index = process.argv.indexOf(`--${name}`);
  return index >= 0 && process.argv[index + 1] ? process.argv[index + 1] : fallback;
}

const baseUrl = arg('base-url', process.env.E2E_MOBILE_BASE_URL || 'http://localhost:8100').replace(/\/$/, '');
const outDir = resolve(arg('out', 'docs/sprints/sprint_19_platform_hardening/08_testing/evidence/s19-tr15-dom-mobile-app'));
const email = process.env.E2E_EMAIL || arg('email', 'integration@example.com');
const password = process.env.E2E_PASSWORD || arg('password', 'Integration!2026');
mkdirSync(outDir, { recursive: true });

const report = { generated_at: new Date().toISOString(), base_url: baseUrl, screens: [], errors: [], console_errors: [] };
let sequence = 0;

async function capture(page, screenName, requestedUrl) {
  sequence++;
  const slug = `${String(sequence).padStart(2, '0')}-mobile-390x844-${screenName}`;
  await page.waitForTimeout(750);
  const result = await page.evaluate(() => {
    const roots = [];
    const collect = (root, rootName) => {
      const withId = Array.from(root.querySelectorAll('[id]'));
      const counts = new Map();
      for (const element of withId) {
        const id = element.getAttribute('id');
        counts.set(id, (counts.get(id) ?? 0) + 1);
      }
      const duplicates = [...counts.entries()]
        .filter(([, count]) => count > 1)
        .map(([id, count]) => ({
          id,
          count,
          tags: withId.filter((element) => element.getAttribute('id') === id).slice(0, 5).map((element) => element.tagName.toLowerCase()),
        }));
      roots.push({ root: rootName, total_ids: withId.length, unique_ids: counts.size, duplicate_count: duplicates.length, duplicates });
      for (const element of root.querySelectorAll('*')) {
        if (element.shadowRoot) {
          collect(element.shadowRoot, `${rootName} > ${element.tagName.toLowerCase()}#${element.id || '(no-id)'}`);
        }
      }
    };
    collect(document, 'document');
    const light = roots[0];
    return {
      url: window.location.href,
      title: document.title,
      total_ids: light.total_ids,
      unique_ids: light.unique_ids,
      duplicate_count: light.duplicate_count,
      duplicates: light.duplicates,
      shadow_root_count: roots.length - 1,
      shadow_total_ids: roots.slice(1).reduce((sum, entry) => sum + entry.total_ids, 0),
      shadow_duplicate_count: roots.slice(1).reduce((sum, entry) => sum + entry.duplicate_count, 0),
      shadow_roots: roots.slice(1),
      body_text_length: (document.body?.innerText ?? '').length,
    };
  });
  await page.screenshot({ path: join(outDir, `${slug}.png`), fullPage: false });
  writeFileSync(join(outDir, `${slug}.json`), `${JSON.stringify({ screen: screenName, requested_url: requestedUrl, ...result }, null, 2)}\n`, 'utf8');
  report.screens.push({ screen: screenName, ...result });
  console.log(`[mobile-390x844] ${screenName}: ids=${result.total_ids} duplicates=${result.duplicate_count}` +
    ` shadow_roots=${result.shadow_root_count} shadow_ids=${result.shadow_total_ids} shadow_duplicates=${result.shadow_duplicate_count}` +
    ` url=${result.url}`);
}

const browser = await chromium.launch();
const context = await browser.newContext({ viewport: { width: 390, height: 844 }, isMobile: true, hasTouch: true, deviceScaleFactor: 2 });
const page = await context.newPage();
page.on('console', (message) => {
  if (message.type() === 'error') {
    report.console_errors.push(message.text());
  }
});
page.on('pageerror', (error) => report.console_errors.push(`pageerror: ${error.message}`));

try {
  await page.goto(`${baseUrl}/login`, { waitUntil: 'domcontentloaded' });
  await page.waitForSelector('#mobile-login-inp-1', { timeout: 30_000 });
  await capture(page, 'login', `${baseUrl}/login`);
  await page.fill('#mobile-login-inp-1', email);
  await page.fill('#mobile-login-inp-2', password);
  await Promise.all([
    page.waitForURL((url) => !url.pathname.startsWith('/login'), { timeout: 30_000 }),
    page.click('#mobile-login-btn-1'),
  ]);
  if (new URL(page.url()).pathname.startsWith('/select-tenant')) {
    const tenant = page.locator('button.w-full').first();
    if (await tenant.count()) {
      await tenant.click();
      await page.waitForURL((url) => !url.pathname.startsWith('/select-tenant'), { timeout: 30_000 });
    }
  }
  await page.goto(`${baseUrl}/dashboard`, { waitUntil: 'domcontentloaded' });
  await page.waitForTimeout(1_500);
  await capture(page, 'dashboard', `${baseUrl}/dashboard`);
  await page.goto(`${baseUrl}/account/detail`, { waitUntil: 'domcontentloaded' });
  await page.waitForTimeout(1_000);
  await capture(page, 'account-detail', `${baseUrl}/account/detail`);
} catch (error) {
  report.errors.push(error.message);
  try {
    await capture(page, 'failure', page.url());
  } catch {
    /* page closed */
  }
} finally {
  await context.close();
  await browser.close();
}

const duplicates = report.screens.reduce((sum, entry) => sum + entry.duplicate_count, 0);
const shadowDuplicates = report.screens.reduce((sum, entry) => sum + entry.shadow_duplicate_count, 0);
report.summary = { duplicate_id_count: duplicates, shadow_duplicate_id_count: shadowDuplicates, screens: report.screens.length };
writeFileSync(join(outDir, 'summary.json'), `${JSON.stringify(report, null, 2)}\n`, 'utf8');
console.log(`\nMobile DOM id audit: ${report.screens.length} screen(s), duplicate ids=${duplicates}, shadow duplicate ids=${shadowDuplicates}`);
if (report.errors.length) {
  console.error(report.errors.join('\n'));
  process.exit(1);
}
process.exit(duplicates > 0 || shadowDuplicates > 0 ? 1 : 0);
