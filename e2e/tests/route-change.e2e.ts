import { mkdir } from 'node:fs/promises';
import { join } from 'node:path';
import type { Page, TestInfo } from '@playwright/test';
import { expect, test } from './fixtures';

/**
 * Sprint 19 / AC-S19-21 real-app `op:route-change` contract.
 *
 * Runs against the live web deployment (E2E_BASE_URL) with an ACTIVE catalog
 * plugin. The mounted `op-catalog-app` custom element is the same event target
 * the production `PluginWebComponentLoaderComponent` listens on, so the test
 * proves the *host* validator/navigation path, not a unit mock:
 *
 * - v2 valid payload -> sanitized host URL under `/settings/apps/catalog`.
 * - v2 forbidden paths / invalid query -> URL unchanged + `#catalog-route-error`
 *   with the matching `PLUGIN_ROUTE_*` i18n code.
 * - v1 legacy `path?query` payload -> accepted and normalized.
 *
 * Both Playwright projects (desktop 1440x900, mobile 390x844) execute it, and
 * the shared fixture fails on any `console.error`/page error.
 */
const baseUrl = (process.env.E2E_BASE_URL || '').trim();
const credentials = {
  email: (process.env.E2E_EMAIL || '').trim(),
  password: process.env.E2E_PASSWORD || '',
};

const SHELL_ROOT = '#openerp-web-root';
const LOGIN_EMAIL = '#auth-login-email';
const LOGIN_PASSWORD = '#auth-login-password';
const LOGIN_SUBMIT = '#auth-login-submit';
const CATALOG_SCREEN = '#catalog-admin-screen';
const PLUGIN_ELEMENT = 'op-catalog-app';
const ROUTE_ERROR = '#catalog-route-error';

const VALID_ROUTE = '/settings/apps/catalog/types?page=2&sort=name-asc';
const LEGACY_ROUTE = '/settings/apps/catalog/types?page=2';

interface MutableWindow extends Window {
  __s19RouteMarker?: string;
}

async function captureEvidence(page: Page, testInfo: TestInfo, name: string): Promise<void> {
  const dir = (process.env.E2E_EVIDENCE_DIR || '').trim();
  if (!dir) {
    return;
  }
  await mkdir(dir, { recursive: true });
  await page.screenshot({ path: join(dir, `${name}-${testInfo.project.name}.png`) });
}

/** Dispatches on the real mounted element; bubbles+composed like the SDK. */
async function dispatchRouteChange(page: Page, detail: Record<string, unknown>): Promise<void> {
  const plugin = page.locator(PLUGIN_ELEMENT);
  await expect(plugin, `${PLUGIN_ELEMENT} must be mounted`).toHaveCount(1);
  await plugin.evaluate((element, payload) => {
    element.dispatchEvent(new CustomEvent('op:route-change', {
      detail: payload,
      bubbles: true,
      composed: true,
    }));
  }, detail);
}

async function expectRoute(
  page: Page,
  expectedPath: string,
  expectedQuery: Record<string, string>,
): Promise<void> {
  await expect.poll(() => {
    const url = new URL(page.url());
    return url.pathname;
  }, { timeout: 20_000 }).toBe(expectedPath);
  const url = new URL(page.url());
  expect(Object.fromEntries(url.searchParams.entries())).toEqual(expectedQuery);
}

/** Asserts the banner exposes the exact i18n code and its translation. */
async function expectRouteError(page: Page, code: string): Promise<void> {
  const banner = page.locator(ROUTE_ERROR);
  await expect(banner).toBeVisible();
  await expect(banner).toHaveAttribute('data-error-code', code);

  const expectedText = await page.evaluate(async (errorCode) => {
    const lang = document.documentElement.lang || 'vi';
    const response = await fetch(`/i18n/${lang}.json`);
    if (!response.ok) {
      return '';
    }
    const dictionary = (await response.json()) as Record<string, string>;
    return dictionary[errorCode] ?? '';
  }, code);
  if (expectedText) {
    await expect(banner.locator('span').first()).toHaveText(expectedText);
  }
}

async function login(page: Page): Promise<void> {
  await page.goto(new URL('/login', baseUrl).toString(), { waitUntil: 'domcontentloaded' });
  await expect(page.locator(LOGIN_EMAIL)).toBeVisible();
  await page.locator(LOGIN_EMAIL).fill(credentials.email);
  await page.locator(LOGIN_PASSWORD).fill(credentials.password);
  await page.locator(LOGIN_SUBMIT).click();
  await page.waitForURL((url) => !url.pathname.startsWith('/login'), { timeout: 20_000 });
  await expect(page.locator(SHELL_ROOT)).toBeVisible();
}

test.describe('Sprint 19 real plugin route-change contract', () => {
  test.skip(
    !baseUrl || !credentials.email || !credentials.password,
    'Set E2E_BASE_URL, E2E_EMAIL and E2E_PASSWORD to run the route-change contract.',
  );

  test('sanitizes v2, rejects malicious payloads and accepts v1 on the real catalog host', async ({ page }, testInfo) => {
    // Real backend + plugin runtime + several client-side route changes.
    test.setTimeout(180_000);

    await login(page);

    await page.goto(new URL('/settings/apps/catalog', baseUrl).toString(), { waitUntil: 'domcontentloaded' });
    await expect(page.locator(SHELL_ROOT)).toBeVisible();
    await expect(page.locator(CATALOG_SCREEN)).toBeVisible({ timeout: 30_000 });
    await expect(page.locator(PLUGIN_ELEMENT)).toBeVisible({ timeout: 30_000 });

    // The URL/route is the state; keep the displayed list data visible through
    // every route change so a state reset would be observable.
    const dataRows = page.locator(
      '[id^="catalog-admin-row-"]:not([id*="-actions-"]):not([id*="-status"])',
    );
    await expect(dataRows.first()).toBeVisible({ timeout: 30_000 });
    const initialRowCount = await dataRows.count();
    expect(initialRowCount).toBeGreaterThan(0);

    // Marker proves every later step stays on the same document (no reload).
    await page.evaluate(() => {
      (window as MutableWindow).__s19RouteMarker = 's19-ac21-route-change';
    });

    // --- v2 valid payload -------------------------------------------------
    await dispatchRouteChange(page, {
      version: 2,
      pluginKey: 'catalog',
      path: '/types',
      queryParams: { page: '2', sort: 'name-asc' },
      replaceQuery: true,
    });
    await expectRoute(page, '/settings/apps/catalog/types', { page: '2', sort: 'name-asc' });
    expect(
      `${new URL(page.url()).pathname}${new URL(page.url()).search}`,
      'host must prefix the plugin base route exactly once',
    ).toBe(VALID_ROUTE);
    await expect(page.locator(CATALOG_SCREEN)).toBeVisible({ timeout: 30_000 });
    await expect(dataRows.first()).toBeVisible({ timeout: 30_000 });
    await expect.poll(() => dataRows.count()).toBe(initialRowCount);
    await captureEvidence(page, testInfo, 's19-ac21-route-change-valid');

    // Let any post-mount plugin route emission settle before asserting errors.
    await page.waitForTimeout(750);
    const stableUrl = page.url();

    // --- v2 malicious: javascript: scheme --------------------------------
    await dispatchRouteChange(page, {
      version: 2,
      pluginKey: 'catalog',
      path: 'javascript:alert(1)',
    });
    await expectRouteError(page, 'PLUGIN_ROUTE_PATH_FORBIDDEN');
    await expect.poll(() => page.url()).toBe(stableUrl);
    await captureEvidence(page, testInfo, 's19-ac21-route-change-forbidden');

    // --- v2 malicious: traversal ------------------------------------------
    await dispatchRouteChange(page, {
      version: 2,
      pluginKey: 'catalog',
      path: '/../../admin',
    });
    await expectRouteError(page, 'PLUGIN_ROUTE_PATH_FORBIDDEN');
    await expect.poll(() => page.url()).toBe(stableUrl);

    // --- v2 malicious: invalid query key ---------------------------------
    await dispatchRouteChange(page, {
      version: 2,
      pluginKey: 'catalog',
      path: '/types',
      queryParams: { 'bad key': 'x' },
    });
    await expectRouteError(page, 'PLUGIN_ROUTE_PAYLOAD_INVALID');
    await expect.poll(() => page.url()).toBe(stableUrl);

    // --- v1 legacy payload ------------------------------------------------
    await dispatchRouteChange(page, { path: '/types?page=2' });
    await expectRoute(page, '/settings/apps/catalog/types', { page: '2' });
    expect(
      `${new URL(page.url()).pathname}${new URL(page.url()).search}`,
      'legacy v1 query must be normalized under the plugin base route',
    ).toBe(LEGACY_ROUTE);
    await expect(page.locator(ROUTE_ERROR)).toBeHidden();
    await expect(page.locator(CATALOG_SCREEN)).toBeVisible({ timeout: 30_000 });
    await expect(dataRows.first()).toBeVisible({ timeout: 30_000 });
    await captureEvidence(page, testInfo, 's19-ac21-route-change-legacy');

    expect(
      await page.evaluate(() => (window as MutableWindow).__s19RouteMarker),
      'route changes must not reload the document',
    ).toBe('s19-ac21-route-change');
    expect(
      await page.evaluate(() => performance.getEntriesByType('navigation').length),
      'route changes must use history navigation, not a document reload',
    ).toBe(1);
  });
});
