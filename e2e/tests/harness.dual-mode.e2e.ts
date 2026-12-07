import { expect, test } from './fixtures';

/**
 * Dual-mode harness proof for AC-S19-29.
 *
 * Every selector below is a stable `#id` following the Sprint 19 pattern
 * `s19-harness-<element>[-<key>]`. The harness mimics the ERP data-screen
 * invariants: filter, sort, page size, sticky table header/footer, drawer,
 * context menu and touch targets.
 */

const ROOT = '#s19-harness-root';
const TABLE = '#s19-harness-list-table';
const SCROLL = '#s19-harness-table-scroll';
const HEADER_CELL = '#s19-harness-col-name';
const FOOTER = '#s19-harness-table-footer';
const ROW = '#s19-harness-table-body > tr';

test.describe('Sprint 19 harness dual-mode', () => {
  test.beforeEach(async ({ page }) => {
    await page.goto('/');
    await expect(page.locator(ROOT)).toBeVisible();
  });

  test('matches the configured viewport and has no horizontal page overflow', async ({ page }, testInfo) => {
    const expected =
      testInfo.project.name === 'mobile-chromium'
        ? { width: 390, height: 844 }
        : { width: 1440, height: 900 };

    const viewport = await page.evaluate(() => ({
      width: window.innerWidth,
      height: window.innerHeight,
    }));
    expect(viewport.width).toBe(expected.width);
    expect(viewport.height).toBe(expected.height);

    const touchPoints = await page.evaluate(() => navigator.maxTouchPoints);
    if (testInfo.project.name === 'mobile-chromium') {
      expect(touchPoints, 'mobile project must expose touch input').toBeGreaterThan(0);
    } else {
      expect(touchPoints, 'desktop project must not expose touch input').toBe(0);
    }

    const overflow = await page.evaluate(() => {
      return Math.max(document.documentElement.scrollWidth, document.body.scrollWidth) - window.innerWidth;
    });
    expect(overflow, 'document/body scrollWidth must not exceed window.innerWidth').toBeLessThanOrEqual(0);

    const rootBox = await page.locator(ROOT).boundingBox();
    expect(rootBox).not.toBeNull();
    expect(rootBox!.width).toBeLessThanOrEqual(expected.width);
  });

  test('keeps table header and footer fixed while only the content scrolls', async ({ page }) => {
    await expect(page.locator(TABLE)).toBeVisible();
    await expect(page.locator(FOOTER)).toBeVisible();

    const before = await page.evaluate(({ scrollSelector, headerSelector, footerSelector }) => {
      const scroll = document.querySelector(scrollSelector) as HTMLElement;
      const header = document.querySelector(headerSelector) as HTMLElement;
      const footer = document.querySelector(footerSelector) as HTMLElement;
      return {
        scrollHeight: scroll.scrollHeight,
        clientHeight: scroll.clientHeight,
        headerTop: header.getBoundingClientRect().top,
        footerTop: footer.getBoundingClientRect().top,
      };
    }, { scrollSelector: SCROLL, headerSelector: HEADER_CELL, footerSelector: FOOTER });

    expect(before.scrollHeight).toBeGreaterThan(before.clientHeight);

    await page.locator(SCROLL).evaluate((element) => {
      element.scrollTop = element.scrollHeight;
    });
    await page.evaluate(() => new Promise<void>((resolve) => {
      requestAnimationFrame(() => resolve());
    }));

    const after = await page.evaluate(({ scrollSelector, headerSelector, footerSelector }) => {
      const scroll = document.querySelector(scrollSelector) as HTMLElement;
      const header = document.querySelector(headerSelector) as HTMLElement;
      const footer = document.querySelector(footerSelector) as HTMLElement;
      return {
        scrollTop: scroll.scrollTop,
        headerTop: header.getBoundingClientRect().top,
        footerTop: footer.getBoundingClientRect().top,
      };
    }, { scrollSelector: SCROLL, headerSelector: HEADER_CELL, footerSelector: FOOTER });

    expect(after.scrollTop).toBeGreaterThan(0);
    expect(Math.abs(after.headerTop - before.headerTop)).toBeLessThanOrEqual(1);
    expect(Math.abs(after.footerTop - before.footerTop)).toBeLessThanOrEqual(1);
  });

  test('filters, searches, sorts, pages and saves through stable #id selectors', async ({ page }) => {
    await page.locator('#s19-harness-filter-status').selectOption('active');
    await expect(page.locator(ROW)).toHaveCount(12);
    await expect(page.locator('#s19-harness-row-emp-002')).toHaveCount(0);

    await page.locator('#s19-harness-filter-status').selectOption('all');
    await page.locator('#s19-harness-search').fill('Yen Vo');
    await expect(page.locator(ROW)).toHaveCount(1);
    await expect(page.locator('#s19-harness-row-emp-020')).toBeVisible();
    await expect(page.locator('#s19-harness-row-emp-001')).toHaveCount(0);

    await page.locator('#s19-harness-search').fill('');
    await expect(page.locator(ROW).first()).toHaveAttribute('id', 's19-harness-row-emp-001');

    await page.locator('#s19-harness-btn-sort-name').click();
    await expect(page.locator(ROW).first()).toHaveAttribute('id', 's19-harness-row-emp-020');

    await page.locator('#s19-harness-page-size').selectOption('5');
    await expect(page.locator(ROW)).toHaveCount(5);
    await expect(page.locator('#s19-harness-page-label')).toHaveText('Page 1 / 4');
    await page.locator('#s19-harness-page-next').click();
    await expect(page.locator('#s19-harness-page-label')).toHaveText('Page 2 / 4');

    await page.locator('#s19-harness-btn-open-drawer').click();
    await expect(page.locator('#s19-harness-drawer')).toBeVisible();
    await page.locator('#s19-harness-drawer-input-name').fill('Renamed record');
    await page.locator('#s19-harness-drawer-save').click();
    await expect(page.locator('#s19-harness-drawer')).toBeHidden();
    await expect(page.locator('#s19-harness-toast')).toBeVisible();
    await expect(page.locator('#s19-harness-toast')).toHaveText('Saved');
  });

  test('opens the context menu and drawer with #id selectors', async ({ page }, testInfo) => {
    await expect(page.locator('#s19-harness-row-emp-001')).toBeVisible();

    if (testInfo.project.name === 'mobile-chromium') {
      await page.locator('#s19-harness-row-actions-emp-001').click();
    } else {
      await page.locator('#s19-harness-row-emp-001').click({ button: 'right' });
    }

    await expect(page.locator('#s19-harness-context-menu')).toBeVisible();
    await page.locator('#s19-harness-context-edit').click();
    await expect(page.locator('#s19-harness-drawer')).toBeVisible();
    await expect(page.locator('#s19-harness-drawer-input-name')).toHaveValue('An Pham');
  });

  test('opens the mobile navigation only in the mobile project', async ({ page }, testInfo) => {
    test.skip(testInfo.project.name !== 'mobile-chromium', 'Mobile navigation is a mobile-only control');

    await expect(page.locator('#s19-harness-btn-mobile-nav')).toBeVisible();
    await page.locator('#s19-harness-btn-mobile-nav').click();
    await expect(page.locator('#s19-harness-mobile-nav')).toBeVisible();
    await expect(page.locator('#s19-harness-mobile-nav-records')).toBeVisible();
  });

  test('keeps every DOM id unique and kebab-case', async ({ page }) => {
    const ids = await page.evaluate(() =>
      Array.from(document.querySelectorAll('[id]')).map((element) => element.id),
    );

    expect(ids.length).toBeGreaterThan(20);
    const duplicates = ids.filter((id, index) => ids.indexOf(id) !== index);
    expect(duplicates, 'duplicate ids').toEqual([]);

    const invalid = ids.filter((id) => !/^[a-z][a-z0-9]*(?:-[a-z0-9]+)+$/.test(id));
    expect(invalid, 'ids must be ASCII kebab-case').toEqual([]);
  });

  test('keeps mobile touch targets at least 40px', async ({ page }, testInfo) => {
    test.skip(testInfo.project.name !== 'mobile-chromium', 'Touch target rule applies to the mobile project');

    const selectors = [
      '#s19-harness-btn-open-drawer',
      '#s19-harness-filter-status',
      '#s19-harness-search',
      '#s19-harness-page-size',
      '#s19-harness-btn-sort-name',
      '#s19-harness-page-prev',
      '#s19-harness-page-next',
      '#s19-harness-row-actions-emp-001',
    ];

    for (const selector of selectors) {
      const box = await page.locator(selector).boundingBox();
      expect(box, `${selector} must be rendered`).not.toBeNull();
      expect(box!.height, `${selector} height`).toBeGreaterThanOrEqual(40);
    }
  });
});
