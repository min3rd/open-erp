import { expect, test } from './fixtures';

/**
 * Sprint 19 / G8 real-app catalog journey.
 *
 * Runs only against a live backend + web deployment (E2E_BASE_URL) with a
 * tenant where the catalog plugin is ACTIVE. It proves the full business flow
 * through stable `#id` contracts: login -> plugin route -> list -> filter ->
 * sort (URL + aria-sort + row order) -> F5/Back/Forward -> detail drawer, on
 * both configured viewports. It also proves the browser starts a W3C trace
 * (`traceparent`) that is propagated on Core and plugin-runtime API calls
 * (AC-S19-31 / BUG-309).
 */
const baseUrl = (process.env.E2E_BASE_URL || '').trim();
const credentials = {
  email: (process.env.E2E_EMAIL || '').trim(),
  password: process.env.E2E_PASSWORD || '',
};
const catalogPath = (process.env.E2E_CATALOG_PATH || '/settings/apps/catalog').trim();

const SHELL_ROOT = '#openerp-web-root';
const LOGIN_EMAIL = '#auth-login-email';
const LOGIN_PASSWORD = '#auth-login-password';
const LOGIN_SUBMIT = '#auth-login-submit';

const TRACEPARENT_PATTERN = /^00-[0-9a-f]{32}-[0-9a-f]{16}-01$/;

interface TracedRequest {
  url: string;
  traceparent: string;
  queryId: string;
  pluginKey: string;
}

test.describe('Sprint 19 real catalog journey', () => {
  test.skip(!baseUrl || !credentials.email || !credentials.password,
    'Set E2E_BASE_URL, E2E_EMAIL and E2E_PASSWORD to run the catalog journey.');

  test('lists, filters, sorts (state/F5/Back/Forward) and propagates a W3C trace', async ({ page }) => {
    // Real backend + plugin runtime + F5/Back/Forward: the default 30s is tight.
    test.setTimeout(120_000);

    const tracedRequests: TracedRequest[] = [];
    page.on('request', (request) => {
      const headers = request.headers();
      const traceparent = headers['traceparent'];
      if (!traceparent || !request.url().includes('/api/')) {
        return;
      }
      tracedRequests.push({
        url: request.url(),
        traceparent,
        queryId: headers['x-query-id'] ?? '',
        pluginKey: headers['x-plugin-key'] ?? '',
      });
    });

    await page.goto(new URL('/login', baseUrl).toString(), { waitUntil: 'domcontentloaded' });
    await page.locator(LOGIN_EMAIL).fill(credentials.email);
    await page.locator(LOGIN_PASSWORD).fill(credentials.password);
    await page.locator(LOGIN_SUBMIT).click();
    await page.waitForURL((url) => !url.pathname.startsWith('/login'), { timeout: 20_000 });

    await page.goto(new URL(catalogPath, baseUrl).toString(), { waitUntil: 'domcontentloaded' });
    await expect(page.locator(SHELL_ROOT)).toBeVisible();
    await expect(page.locator('#catalog-admin-screen')).toBeVisible({ timeout: 30_000 });

    const typeRows = page.locator('[id^="catalog-admin-type-row-"]:not([id*="-actions-"])');
    await expect(typeRows.first()).toBeVisible({ timeout: 20_000 });
    await typeRows.first().click();

    const table = page.locator('#catalog-admin-table');
    await expect(table).toBeVisible({ timeout: 20_000 });
    const itemRows = page.locator('[id^="catalog-admin-row-"]:not([id*="-actions-"]):not([id*="-status"])');
    await expect(itemRows.first()).toBeVisible({ timeout: 20_000 });
    const initialCount = await itemRows.count();
    expect(initialCount).toBeGreaterThanOrEqual(3);

    // --- Filter by name through the stable input id -----------------------
    const search = page.locator('#catalog-admin-search');
    await expect(search).toBeVisible();
    await search.fill('Alpha');
    await expect(itemRows).toHaveCount(1, { timeout: 20_000 });
    await search.fill('');
    await expect(itemRows).toHaveCount(initialCount, { timeout: 20_000 });

    // --- Sort: URL + aria-sort + row order, then F5/Back/Forward ----------
    const nameHeader = page.locator('#catalog-admin-table-col-name');
    const readRowTexts = async (): Promise<string[]> => itemRows.allTextContents();
    const readRowNames = async (): Promise<string[]> =>
      itemRows.evaluateAll((rows) =>
        rows.map((row) => (row.querySelectorAll('td')[1]?.textContent ?? '').trim()),
      );

    await nameHeader.click();
    await expect(page).toHaveURL(/\/name-asc\//);
    await expect(nameHeader).toHaveAttribute('aria-sort', 'ascending');
    await expect(itemRows.first()).toContainText('Alpha');
    const ascendingRows = await readRowTexts();
    const ascendingNames = await readRowNames();
    expect(ascendingRows.length).toBe(initialCount);

    await nameHeader.click();
    await expect(page).toHaveURL(/\/name-desc\//);
    await expect(nameHeader).toHaveAttribute('aria-sort', 'descending');
    // The first descending row is the previous last ascending row.
    const descendingNames = await readRowNames();
    expect(descendingNames[0], 'descending order flips the name order')
      .toBe(ascendingNames[ascendingNames.length - 1]);
    const descendingRows = await readRowTexts();

    const sortedUrl = page.url();
    expect(sortedUrl).toMatch(/\/name-desc\//);

    // F5 must restore filter/sort/page from the URL (no default-state reset).
    await page.reload({ waitUntil: 'domcontentloaded' });
    await expect(page.locator('#catalog-admin-screen')).toBeVisible({ timeout: 30_000 });
    await expect(itemRows.first()).toBeVisible({ timeout: 20_000 });
    expect(page.url()).toBe(sortedUrl);
    await expect(nameHeader).toHaveAttribute('aria-sort', 'descending');
    await expect.poll(readRowTexts).toEqual(descendingRows);

    // Back returns to the ascending state...
    await page.goBack();
    await expect(page).toHaveURL(/\/name-asc\//);
    await expect(nameHeader).toHaveAttribute('aria-sort', 'ascending');
    await expect.poll(readRowTexts).toEqual(ascendingRows);

    // ...and Forward returns to the descending state.
    await page.goForward();
    await expect(page).toHaveURL(/\/name-desc\//);
    await expect(nameHeader).toHaveAttribute('aria-sort', 'descending');
    await expect.poll(readRowTexts).toEqual(descendingRows);

    // --- Stacked detail drawer -------------------------------------------
    await itemRows.first().click();
    const drawer = page.locator('#catalog-admin-drawer-item-detail');
    await expect(drawer).toBeVisible({ timeout: 20_000 });
    await expect(page.locator('#catalog-admin-drawer-item-detail-close')).toBeVisible();
    await page.locator('#catalog-admin-drawer-item-detail-close').click();
    await expect(drawer).toBeHidden();

    // --- W3C trace context (AC-S19-31, Web -> plugin runtime) ------------
    expect(tracedRequests.length, 'expected traced API requests').toBeGreaterThan(0);
    for (const request of tracedRequests) {
      expect(request.traceparent, request.url).toMatch(TRACEPARENT_PATTERN);
      expect(request.queryId, request.url).toMatch(/^ui-[0-9a-f]{16}$/);
    }
    const traceIds = new Set(tracedRequests.map((request) => request.traceparent.split('-')[1]));
    expect(traceIds.size, 'one trace id per browser flow').toBe(1);
    const spanIds = tracedRequests.map((request) => request.traceparent.split('-')[2]);
    expect(new Set(spanIds).size, 'a new span id per request').toBe(spanIds.length);
    expect(
      tracedRequests.some((request) => request.url.includes('/plugins/runtime/')),
      'plugin runtime API calls must carry traceparent',
    ).toBe(true);
    expect(
      tracedRequests.some((request) => request.pluginKey === 'catalog'),
      'plugin runtime calls must carry X-Plugin-Key',
    ).toBe(true);

    const overflow = await page.evaluate(() => {
      return Math.max(document.documentElement.scrollWidth, document.body.scrollWidth) - window.innerWidth;
    });
    expect(overflow, 'catalog screen must not overflow horizontally').toBeLessThanOrEqual(0);
  });
});
