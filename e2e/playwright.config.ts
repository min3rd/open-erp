import { defineConfig } from '@playwright/test';

/**
 * Sprint 19 dual-mode E2E configuration.
 *
 * The harness project boots a dependency-free static server. It proves the
 * mandatory viewport matrix (Desktop 1440x900 and Mobile 390x844), stable `#id`
 * selectors, zero console errors and zero horizontal page overflow.
 *
 * Real-application checks live in tests/real-app.e2e.ts and only execute when
 * E2E_BASE_URL points at a running web deployment.
 */
const harnessPort = Number(process.env.E2E_HARNESS_PORT || 4173);
const harnessUrl = `http://127.0.0.1:${harnessPort}`;

// G7 real-stack suite: when E2E_OFFICE_PDF_URL points at the local relay, this
// starts the actual office Quarkus artifact plus the gateway-header relay. A
// remote URL never auto-starts a local process.
const officePdfUrl = (process.env.E2E_OFFICE_PDF_URL || '').trim();
const officeAutoStart = process.env.E2E_OFFICE_PDF_AUTOSTART === '1';
const officeBackendPort = Number(process.env.E2E_OFFICE_BACKEND_PORT || 8098);
let officeProxyPort = Number(process.env.E2E_OFFICE_PDF_PORT || 4180);
if (officePdfUrl) {
  try {
    const parsed = new URL(officePdfUrl);
    if (parsed.port) officeProxyPort = Number(parsed.port);
  } catch {
    // The test itself reports an invalid URL; do not break every other suite.
  }
}
const officeLocal = officePdfUrl.startsWith('http://127.0.0.1') || officePdfUrl.startsWith('http://localhost');
const webServers = [
  {
    // Build the G5 runtime bundle from the real shared sources before serving
    // the harness. `harness/runtime.bundle.js` is a generated, git-ignored file.
    command: `node scripts/build-runtime-harness.mjs && node scripts/static-server.mjs --root harness --port ${harnessPort}`,
    url: harnessUrl,
    reuseExistingServer: !process.env.CI,
    timeout: 15_000,
  },
];
if (officeAutoStart && officeLocal) {
  webServers.push({
    command: `node scripts/office-pdf-e2e-server.mjs --port ${officeProxyPort} --backend-port ${officeBackendPort}`,
    url: `http://127.0.0.1:${officeProxyPort}/__e2e/health`,
    reuseExistingServer: true,
    timeout: 180_000,
  });
}

export default defineConfig({
  testDir: './tests',
  // Playwright files use `.e2e.ts` on purpose: the project forbids Angular
  // unit tests (`.spec.ts`), and this suite is infrastructure E2E only.
  testMatch: '**/*.e2e.ts',
  outputDir: 'test-results',
  timeout: 30_000,
  expect: { timeout: 5_000 },
  fullyParallel: true,
  forbidOnly: Boolean(process.env.CI),
  retries: process.env.CI ? 2 : 0,
  workers: process.env.CI ? 2 : undefined,
  reporter: [
    ['list'],
    ['html', { outputFolder: 'reports/playwright-report', open: 'never' }],
    ['json', { outputFile: 'reports/results.json' }],
  ],
  use: {
    baseURL: harnessUrl,
    actionTimeout: 10_000,
    navigationTimeout: 20_000,
    trace: 'retain-on-failure',
    screenshot: 'only-on-failure',
    video: 'off',
  },
  webServer: webServers,
  projects: [
    {
      name: 'desktop-chromium',
      use: {
        browserName: 'chromium',
        viewport: { width: 1440, height: 900 },
        isMobile: false,
        hasTouch: false,
        deviceScaleFactor: 1,
      },
    },
    {
      name: 'mobile-chromium',
      use: {
        browserName: 'chromium',
        viewport: { width: 390, height: 844 },
        // `isMobile` is a Chromium-only Playwright option; the mobile project
        // stays on Chromium so the Ionic 390x844 emulation matches QA.
        isMobile: true,
        hasTouch: true,
        deviceScaleFactor: 2,
      },
    },
  ],
});
