import { expect, test as base, type Page, type TestInfo } from '@playwright/test';

export interface Diagnostics {
  consoleErrors: string[];
  pageErrors: string[];
}

function collectDiagnostics(page: Page): Diagnostics {
  const consoleErrors: string[] = [];
  const pageErrors: string[] = [];

  page.on('console', (message) => {
    if (message.type() === 'error') {
      consoleErrors.push(`console.error: ${message.text()}`);
    }
  });
  page.on('pageerror', (error) => {
    pageErrors.push(`pageerror: ${error.message}`);
  });

  return { consoleErrors, pageErrors };
}

async function attachScreenshot(page: Page, testInfo: TestInfo): Promise<void> {
  try {
    const body = await page.screenshot({ fullPage: false });
    await testInfo.attach(`final-${testInfo.project.name}.png`, {
      body,
      contentType: 'image/png',
    });
  } catch {
    // The page may already be closed after a hard failure; trace/screenshot
    // artifacts from Playwright remain available in test-results/.
  }
}

/**
 * Shared E2E test with an automatic console guard.
 *
 * AC-S19-29 requires 0 `console.error`. The guard fails the test if the page
 * emitted a console error or an uncaught page error, and attaches the final
 * viewport screenshot for TR-S19-001 evidence.
 */
export const test = base.extend<{ diagnostics: Diagnostics }>({
  diagnostics: [
    async ({ page }, use, testInfo) => {
      const diagnostics = collectDiagnostics(page);
      await use(diagnostics);
      if (testInfo.status !== 'skipped') {
        await attachScreenshot(page, testInfo);
      }

      expect(
        diagnostics.pageErrors,
        `Uncaught page errors:\n${diagnostics.pageErrors.join('\n')}`,
      ).toEqual([]);
      expect(
        diagnostics.consoleErrors,
        `console.error output:\n${diagnostics.consoleErrors.join('\n')}`,
      ).toEqual([]);
    },
    { auto: true },
  ],
});

export { expect };
