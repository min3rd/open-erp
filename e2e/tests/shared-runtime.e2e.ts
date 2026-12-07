import { mkdir } from 'node:fs/promises';
import { join } from 'node:path';
import { expect, test } from './fixtures';

/**
 * Sprint 19 G5 browser runtime proof (FEAT-59 / TASK-566..567).
 *
 * The page loads `harness/runtime.bundle.js`, an esbuild bundle of the real
 * `PluginSharedRuntimeService` and plugin theme-token helpers. Assertions cover
 * the shared Angular singleton, Open Shadow DOM mount + CSS variables, the
 * Light DOM feature-flag rollback, stable `#id` lookup inside shadow roots, and
 * zero viewport overflow in both configured projects.
 */

const RUNTIME_PAGE = '/runtime.html';
const PROOF_STATUS = '#s19-runtime-proof-status';

interface RuntimeProof {
  status: 'done' | 'failed';
  error?: { message: string };
  viewport?: { width: number; height: number };
  sharedRuntime?: {
    hostMajor: string;
    firstVersion: string;
    secondVersion: string;
    negotiateVersion: string;
    sameEntryVersion: boolean;
    sameRuntimeModule: boolean;
    coreApiAvailable: boolean;
    sameMajorAccepted: boolean;
    sameMajorRejected: string[];
    mismatchAccepted: boolean;
    mismatchRejected: string[];
    scopePackageCount: number;
  };
  shadow?: {
    plugins: Array<{
      pluginKey: string;
      isolation: string;
      shadowMode: string | null;
      hostFound: boolean;
      actionFound: boolean;
      actionClicks: number;
      themeTokenApplied: string;
      rootWidth: number;
    }>;
    documentOverflow: number;
  };
  rollback?: {
    flagDisabledIsolation: string;
    flagDisabledRootInLightDom: boolean;
    flagDisabledShadowRoot: boolean;
    isolationLightIsolation: string;
    isolationLightRootInLightDom: boolean;
    routeBefore: string;
    routeAfter: string;
    routeAfterLight: string;
    routeAfterShadow: string;
    queryBefore: string;
    queryAfter: string;
    dataBefore: string;
    dataAfter: string;
    dataAfterLight: string;
    dataAfterShadow: string;
    dataRowsBefore: number;
    dataRowsAfter: number;
    markerBefore: string;
    markerAfter: string;
    reloadCount: number;
    flagBefore: boolean;
    flagAfterLight: boolean;
    flagAfterShadow: boolean;
    shadowBefore: boolean;
    shadowAfterLight: boolean;
    shadowAfterShadow: boolean;
    lightBefore: boolean;
    lightAfterLight: boolean;
    lightAfterShadow: boolean;
    lightRootCountBefore: number;
    lightRootCountAfterLight: number;
    lightRootCountAfterShadow: number;
  };
  overflow?: {
    documentOverflow: number;
    widestShadowRoot: number;
    viewportWidth: number;
  };
}

/** Optional QA evidence capture; no-op unless E2E_EVIDENCE_DIR is set. */
async function captureEvidence(
  page: import('@playwright/test').Page,
  testInfo: import('@playwright/test').TestInfo,
  name: string,
): Promise<void> {
  const dir = (process.env.E2E_EVIDENCE_DIR || '').trim();
  if (!dir) {
    return;
  }
  await mkdir(dir, { recursive: true });
  await page.screenshot({ path: join(dir, `${name}-${testInfo.project.name}.png`) });
}

async function readProof(page: import('@playwright/test').Page): Promise<RuntimeProof> {
  await page.goto(RUNTIME_PAGE, { waitUntil: 'domcontentloaded' });
  await expect(page.locator(PROOF_STATUS)).toHaveAttribute('data-status', 'done');
  const proof = await page.evaluate(() => {
    const value = (window as unknown as { __s19RuntimeProof?: RuntimeProof }).__s19RuntimeProof;
    return value ?? null;
  });
  expect(proof, 'runtime proof result must be exposed on window').not.toBeNull();
  expect(proof!.status).toBe('done');
  return proof!;
}

test.describe('Sprint 19 shared MFE runtime proof', () => {
  test('negotiates one shared Angular runtime for two plugins', async ({ page }) => {
    const proof = await readProof(page);
    const shared = proof.sharedRuntime;
    expect(shared, 'shared runtime proof must be present').toBeDefined();

    expect(shared!.firstVersion).toMatch(/^\d+\.\d+\.\d+/);
    expect(shared!.secondVersion).toBe(shared!.firstVersion);
    expect(shared!.negotiateVersion).toBe(shared!.firstVersion);
    expect(shared!.sameEntryVersion, 'both scope() calls and negotiate() must expose the same entry version').toBe(true);
    expect(
      shared!.sameRuntimeModule,
      'both plugins must receive the exact same @angular/core module instance',
    ).toBe(true);
    expect(shared!.coreApiAvailable, 'the shared module must expose the Angular core API').toBe(true);
    expect(shared!.sameMajorAccepted, 'same-major plugin must be accepted').toBe(true);
    expect(shared!.sameMajorRejected).toEqual([]);
    expect(shared!.mismatchAccepted, 'different-major plugin must be rejected').toBe(false);
    expect(shared!.mismatchRejected).toContain('@angular/core');
    expect(shared!.scopePackageCount).toBeGreaterThanOrEqual(8);
  });

  test('mounts two plugins into Open Shadow DOM with theme tokens and stable ids', async ({ page }) => {
    const proof = await readProof(page);
    const shadow = proof.shadow;
    expect(shadow, 'shadow proof must be present').toBeDefined();
    expect(shadow!.plugins).toHaveLength(2);

    for (const plugin of shadow!.plugins) {
      expect(plugin.shadowMode, `${plugin.pluginKey} must use an open shadow root`).toBe('open');
      expect(plugin.isolation, `${plugin.pluginKey} mount mode`).toBe('shadow');
      expect(plugin.hostFound, `#${plugin.pluginKey}-root must be queryable inside the shadow root`).toBe(true);
      expect(
        plugin.actionFound,
        `#${plugin.pluginKey}-action must be queryable inside the shadow root`,
      ).toBe(true);
      expect(plugin.actionClicks, 'button inside shadow DOM must receive the click').toBe(1);
      expect(
        plugin.themeTokenApplied,
        'copyPluginThemeTokens() must copy the live --op-surface value onto the shadow wrapper',
      ).toBe('#123456');
      expect(plugin.rootWidth).toBeGreaterThan(0);
    }

    // Playwright CSS locators must pierce the open shadow root, so QA can drive
    // the mounted plugin through stable #ids exactly like the harness does.
    await expect(page.locator('#s19-runtime-plugin-a-root')).toBeVisible();
    await expect(page.locator('#s19-runtime-plugin-b-action')).toBeVisible();
    await page.locator('#s19-runtime-plugin-a-action').click();
    await expect(page.locator('#s19-runtime-plugin-a-action')).toHaveAttribute('data-clicks', '2');
  });

  test('rolls back to Light DOM through the feature flag', async ({ page }) => {
    const proof = await readProof(page);
    const rollback = proof.rollback;
    expect(rollback, 'rollback proof must be present').toBeDefined();

    expect(rollback!.flagDisabledIsolation, 'shadowDomEnabled=false must force light isolation').toBe('light');
    expect(rollback!.flagDisabledRootInLightDom).toBe(true);
    expect(rollback!.flagDisabledShadowRoot, 'rollback must not attach a shadow root').toBe(false);
    expect(rollback!.isolationLightIsolation, 'isolation=light must stay light').toBe('light');
    expect(rollback!.isolationLightRootInLightDom).toBe(true);
  });

  test('preserves route and displayed data across shadow -> light -> shadow rollback', async ({ page }, testInfo) => {
    const proof = await readProof(page);
    const rollback = proof.rollback;
    expect(rollback, 'rollback proof must be present').toBeDefined();

    // Route with filter/sort/page/drawer is set before the first mount and must
    // survive both remounts on the same host without a page reload.
    expect(rollback!.routeBefore).toBe(
      '/runtime.html?filter=active&sort=name&page=2&drawer=details',
    );
    expect(rollback!.routeAfter).toBe(rollback!.routeBefore);
    expect(rollback!.routeAfterLight).toBe(rollback!.routeBefore);
    expect(rollback!.routeAfterShadow).toBe(rollback!.routeBefore);
    expect(rollback!.queryBefore).toBe('?filter=active&sort=name&page=2&drawer=details');
    expect(rollback!.queryAfter).toBe(rollback!.queryBefore);

    const query = new URLSearchParams(rollback!.queryAfter);
    expect(query.get('filter')).toBe('active');
    expect(query.get('sort')).toBe('name');
    expect(query.get('page')).toBe('2');
    expect(query.get('drawer')).toBe('details');

    // The plugin-rendered data element keeps its stable id, text and row count.
    expect(rollback!.dataBefore).toBe('3 rows');
    expect(rollback!.dataAfter).toBe(rollback!.dataBefore);
    expect(rollback!.dataAfterLight).toBe(rollback!.dataBefore);
    expect(rollback!.dataAfterShadow).toBe(rollback!.dataBefore);
    expect(rollback!.dataRowsBefore).toBe(3);
    expect(rollback!.dataRowsAfter).toBe(3);
    await expect(page.locator('#s19-runtime-data')).toHaveText('3 rows');

    // A JS marker set before the cycle proves no reload happened.
    expect(rollback!.markerBefore).toBe('s19-rollback-marker');
    expect(rollback!.markerAfter).toBe(rollback!.markerBefore);
    expect(rollback!.reloadCount, 'the rollback cycle must not navigate/reload').toBe(0);

    // The real localStorage flag decides the mount mode at each stage.
    expect(rollback!.flagBefore).toBe(true);
    expect(rollback!.flagAfterLight).toBe(false);
    expect(rollback!.flagAfterShadow).toBe(true);
    expect(rollback!.shadowBefore).toBe(true);
    expect(rollback!.lightBefore).toBe(false);
    expect(rollback!.shadowAfterLight).toBe(false);
    expect(rollback!.lightAfterLight).toBe(true);
    expect(rollback!.shadowAfterShadow).toBe(true);
    expect(rollback!.lightAfterShadow).toBe(false);

    // Remounting must not leave duplicate light-DOM roots behind.
    expect(rollback!.lightRootCountBefore).toBe(0);
    expect(rollback!.lightRootCountAfterLight).toBe(1);
    expect(rollback!.lightRootCountAfterShadow).toBe(0);

    // The page itself still shows the rollback host in shadow mode.
    await expect(page.locator('#s19-runtime-plugin-rollback-root')).toBeVisible();
    const pageUrl = new URL(page.url());
    expect(pageUrl.pathname).toBe('/runtime.html');
    expect(pageUrl.search).toBe('?filter=active&sort=name&page=2&drawer=details');

    await captureEvidence(page, testInfo, 's19-ac19-lightdom-rollback');
  });

  test('keeps zero horizontal overflow at the configured viewport', async ({ page }, testInfo) => {
    const proof = await readProof(page);
    const expected =
      testInfo.project.name === 'mobile-chromium'
        ? { width: 390, height: 844 }
        : { width: 1440, height: 900 };

    expect(proof.viewport).toEqual(expected);
    expect(proof.overflow, 'overflow proof must be present').toBeDefined();
    expect(proof.overflow!.documentOverflow).toBeLessThanOrEqual(0);
    expect(proof.shadow!.documentOverflow).toBeLessThanOrEqual(0);
    expect(
      proof.overflow!.widestShadowRoot,
      'mounted plugin width must not exceed the viewport',
    ).toBeLessThanOrEqual(expected.width);
  });

  test('keeps every proof id unique and kebab-case', async ({ page }) => {
    await readProof(page);
    const ids = await page.evaluate(() => {
      const collect = (root: ParentNode): string[] => {
        const found = Array.from(root.querySelectorAll('[id]')).map((element) => element.id);
        const shadowIds = Array.from(root.querySelectorAll('*'))
          .map((element) => (element as HTMLElement).shadowRoot)
          .filter((shadowRoot): shadowRoot is ShadowRoot => shadowRoot !== null)
          .flatMap((shadowRoot) => collect(shadowRoot));
        return [...found, ...shadowIds];
      };
      return collect(document);
    });

    expect(ids.length).toBeGreaterThanOrEqual(10);
    const duplicates = ids.filter((id, index) => ids.indexOf(id) !== index);
    expect(duplicates, 'duplicate ids across light DOM and shadow roots').toEqual([]);
    const invalid = ids.filter((id) => !/^[a-z][a-z0-9]*(?:-[a-z0-9]+)+$/.test(id));
    expect(invalid, 'ids must be ASCII kebab-case').toEqual([]);
  });
});
