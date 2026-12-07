#!/usr/bin/env node
/**
 * REFACTOR-3 / AC-S19-23 real DOM audit.
 *
 * Logs into the running application, walks the main screens at desktop and
 * mobile viewports, and records every element id to prove there is no
 * duplicate. Evidence (JSON + screenshots) is written under the sprint testing
 * folder so QA can embed it in TR-S19-001.
 *
 * Usage:
 *   node e2e/scripts/dom-id-audit.mjs \
 *     --base-url http://localhost:4200 \
 *     --out docs/sprints/sprint_19_platform_hardening/08_testing/evidence/s19-tr15-dom
 *
 * Credentials are read from E2E_EMAIL / E2E_PASSWORD and never written to the
 * evidence files.
 */
import { chromium } from 'playwright';
import { mkdirSync, writeFileSync } from 'node:fs';
import { join, resolve } from 'node:path';

function arg(name, fallback) {
  const index = process.argv.indexOf(`--${name}`);
  return index >= 0 && process.argv[index + 1] ? process.argv[index + 1] : fallback;
}

const baseUrl = arg('base-url', process.env.E2E_BASE_URL || 'http://localhost:4200').replace(/\/$/, '');
const outDir = resolve(arg('out', 'docs/sprints/sprint_19_platform_hardening/08_testing/evidence/s19-tr15-dom'));
const email = process.env.E2E_EMAIL || arg('email', 'integration@example.com');
const password = process.env.E2E_PASSWORD || arg('password', 'Integration!2026');
mkdirSync(outDir, { recursive: true });

const report = {
  generated_at: new Date().toISOString(),
  base_url: baseUrl,
  viewports: {},
  errors: [],
};

let sequence = 0;

async function capture(page, viewportName, screenName, url) {
  sequence++;
  const slug = `${String(sequence).padStart(2, '0')}-${viewportName}-${screenName}`;
  const expectedUrl = url ?? page.url();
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
          tags: withId
            .filter((element) => element.getAttribute('id') === id)
            .slice(0, 5)
            .map((element) => `${element.tagName.toLowerCase()}${element.className ? `.${String(element.className).split(/\s+/).slice(0, 2).join('.')}` : ''}`),
        }));
      roots.push({
        root: rootName,
        total_ids: withId.length,
        unique_ids: counts.size,
        duplicate_count: duplicates.length,
        duplicates,
      });
      for (const element of root.querySelectorAll('*')) {
        if (element.shadowRoot) {
          collect(element.shadowRoot, `${rootName} > ${element.tagName.toLowerCase()}#${element.id || '(no-id)'}`);
        }
      }
    };
    collect(document, 'document');
    const light = roots[0];
    const empty = Array.from(document.querySelectorAll('[id]')).filter((element) => !element.getAttribute('id')).length;
    const shadowDuplicate = roots.slice(1).reduce((sum, entry) => sum + entry.duplicate_count, 0);
    const shadowIds = roots.slice(1).reduce((sum, entry) => sum + entry.total_ids, 0);
    return {
      url: window.location.href,
      title: document.title,
      total_ids: light.total_ids,
      unique_ids: light.unique_ids,
      duplicate_count: light.duplicate_count,
      duplicates: light.duplicates,
      shadow_root_count: roots.length - 1,
      shadow_total_ids: shadowIds,
      shadow_duplicate_count: shadowDuplicate,
      shadow_roots: roots.slice(1),
      empty_id_attributes: empty,
      body_text_length: (document.body?.innerText ?? '').length,
    };
  });
  await page.screenshot({ path: join(outDir, `${slug}.png`), fullPage: false });
  writeFileSync(join(outDir, `${slug}.json`), `${JSON.stringify({ screen: screenName, viewport: viewportName, requested_url: expectedUrl, ...result }, null, 2)}\n`, 'utf8');
  report.viewports[viewportName] ??= [];
  report.viewports[viewportName].push({ screen: screenName, ...result });
  console.log(`[${viewportName}] ${screenName}: ids=${result.total_ids} duplicates=${result.duplicate_count}` +
    ` shadow_roots=${result.shadow_root_count} shadow_ids=${result.shadow_total_ids} shadow_duplicates=${result.shadow_duplicate_count}` +
    ` url=${result.url}`);
  return result;
}

async function login(page) {
  await page.goto(`${baseUrl}/login`, { waitUntil: 'domcontentloaded' });
  await page.waitForSelector('#auth-login-email', { timeout: 20_000 });
  await page.fill('#auth-login-email', email);
  await page.fill('#auth-login-password', password);
  await Promise.all([
    page.waitForURL((url) => !url.pathname.startsWith('/login'), { timeout: 30_000 }),
    page.click('#auth-login-submit'),
  ]);
  if (new URL(page.url()).pathname.startsWith('/select-tenant')) {
    const tenantButton = page.locator('button.w-full').first();
    if (await tenantButton.count()) {
      await tenantButton.click();
      await page.waitForURL((url) => !url.pathname.startsWith('/select-tenant'), { timeout: 30_000 });
    }
  }
}

async function runViewport(browser, name, viewport) {
  const context = await browser.newContext({ viewport, isMobile: viewport.width <= 500, hasTouch: viewport.width <= 500, deviceScaleFactor: viewport.width <= 500 ? 2 : 1 });
  const page = await context.newPage();
  const consoleErrors = [];
  page.on('console', (message) => {
    if (message.type() === 'error') {
      consoleErrors.push(message.text());
    }
  });
  page.on('pageerror', (error) => consoleErrors.push(`pageerror: ${error.message}`));
  try {
    await page.goto(`${baseUrl}/login`, { waitUntil: 'domcontentloaded' });
    await page.waitForSelector('#auth-login-email', { timeout: 20_000 });
    await capture(page, name, 'login', `${baseUrl}/login`);
    await login(page);
    await page.goto(`${baseUrl}/dashboard`, { waitUntil: 'domcontentloaded' });
    await page.waitForTimeout(1_500);
    await capture(page, name, 'dashboard', `${baseUrl}/dashboard`);
    await page.goto(`${baseUrl}/settings/apps/catalog/all/-/20/1/-/list`, { waitUntil: 'domcontentloaded' });
    await page.waitForSelector('#catalog-root-mount', { timeout: 15_000 }).catch(() => {});
    await page.waitForFunction(() => {
      const mount = document.querySelector('#catalog-root-mount');
      const app = mount?.shadowRoot?.querySelector('op-catalog-app');
      return Boolean(app && app.querySelector('#catalog-admin-screen'));
    }, { timeout: 30_000 }).catch(() => {});
    await page.waitForTimeout(500);
    await capture(page, name, 'catalog', `${baseUrl}/settings/apps/catalog/all/-/20/1/-/list`);
    await page.goto(`${baseUrl}/settings/roles/all/-/20/1/-/list`, { waitUntil: 'domcontentloaded' });
    await page.waitForSelector('#settings-roles-screen', { timeout: 15_000 }).catch(() => {});
    await page.waitForFunction(() => {
      const screen = document.querySelector('#settings-roles-screen');
      return Boolean(screen && !screen.querySelector('app-skeleton-table'));
    }, { timeout: 20_000 }).catch(() => {});
    await page.waitForTimeout(500);
    await capture(page, name, 'settings', `${baseUrl}/settings/roles/all/-/20/1/-/list`);
  } catch (error) {
    report.errors.push(`[${name}] ${error.message}`);
    try {
      await capture(page, name, 'failure', page.url());
    } catch {
      /* page may be closed */
    }
  } finally {
    report.viewports[name] ??= [];
    report.viewports[name].console_errors = consoleErrors;
    await context.close();
  }
}

const browser = await chromium.launch();
try {
  await runViewport(browser, 'desktop-1440x900', { width: 1440, height: 900 });
  await runViewport(browser, 'mobile-390x844', { width: 390, height: 844 });
} finally {
  await browser.close();
}

const screens = Object.values(report.viewports)
  .flat()
  .filter((entry) => entry && typeof entry === 'object' && 'duplicate_count' in entry);
const duplicates = screens.reduce((sum, entry) => sum + entry.duplicate_count, 0);
const shadowDuplicates = screens.reduce((sum, entry) => sum + (entry.shadow_duplicate_count ?? 0), 0);
report.summary = {
  duplicate_id_count: duplicates,
  shadow_duplicate_id_count: shadowDuplicates,
  screens: screens.length,
  shadow_roots: screens.reduce((sum, entry) => sum + (entry.shadow_root_count ?? 0), 0),
};
writeFileSync(join(outDir, 'summary.json'), `${JSON.stringify(report, null, 2)}\n`, 'utf8');
console.log(`\nDOM id audit: ${report.summary.screens} screen(s), duplicate ids=${duplicates}, shadow duplicate ids=${shadowDuplicates}`);
if (report.errors.length) {
  console.error(report.errors.join('\n'));
  process.exit(1);
}
process.exit(duplicates > 0 || shadowDuplicates > 0 ? 1 : 0);
