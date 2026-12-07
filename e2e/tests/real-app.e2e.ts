import { expect, test } from './fixtures';

/**
 * Real-application smoke checks.
 *
 * These tests only run when E2E_BASE_URL points at a running web deployment
 * (for example a staging URL or a local `npm --prefix src/frontend/web start`).
 * Every business-flow selector is a stable `#id` from the shared UI contract
 * (ui_ux_standards.md section 8); the harness suite remains the deterministic
 * AC-S19-29 proof.
 *
 * Optional environment for the authenticated journey:
 * - E2E_EMAIL / E2E_PASSWORD: test account credentials (never committed).
 * - E2E_PLUGIN_PATH: plugin screen path, e.g. `/apps/employee`.
 */
const baseUrl = (process.env.E2E_BASE_URL || '').trim();
const loginUrl = baseUrl ? new URL('/login', baseUrl).toString() : '';
const credentials = {
  email: (process.env.E2E_EMAIL || '').trim(),
  password: process.env.E2E_PASSWORD || '',
};
const pluginPath = (process.env.E2E_PLUGIN_PATH || '').trim();

const SHELL_ROOT = '#openerp-web-root';
const LOGIN_SCREEN = '#auth-login-screen';
const LOGIN_FORM = '#auth-login-form';
const LOGIN_EMAIL = '#auth-login-email';
const LOGIN_PASSWORD = '#auth-login-password';
const LOGIN_SUBMIT = '#auth-login-submit';
const LOGIN_LANGUAGE = '#auth-login-language';

async function gotoShell(page: import('@playwright/test').Page, url: string): Promise<void> {
  const response = await page.goto(url, { waitUntil: 'domcontentloaded' });
  expect(response, `no response from ${url}`).not.toBeNull();
  expect(response!.status()).toBeLessThan(400);
  await page.waitForFunction((selector) => document.querySelector(selector) !== null, SHELL_ROOT);
}

test.describe('Sprint 19 real application smoke', () => {
  test.skip(!baseUrl, 'Set E2E_BASE_URL to run real-app smoke tests against a deployed web app.');

  test('serves the Angular shell with the stable root id and no horizontal overflow', async ({ page }) => {
    await gotoShell(page, baseUrl);

    await expect(page.locator(SHELL_ROOT)).toBeVisible();

    const overflow = await page.evaluate(() => {
      return Math.max(document.documentElement.scrollWidth, document.body.scrollWidth) - window.innerWidth;
    });
    expect(overflow, 'real app must not overflow the viewport horizontally').toBeLessThanOrEqual(0);
  });

  test('exposes stable ids on the login form', async ({ page }) => {
    await gotoShell(page, loginUrl);

    await expect(page.locator(LOGIN_SCREEN)).toBeVisible();
    await expect(page.locator(LOGIN_FORM)).toBeVisible();
    await expect(page.locator(LOGIN_EMAIL)).toBeVisible();
    await expect(page.locator(LOGIN_PASSWORD)).toBeVisible();
    await expect(page.locator(LOGIN_SUBMIT)).toBeVisible();
    await expect(page.locator(LOGIN_LANGUAGE)).toBeVisible();

    // Dummy values only; they prove the native input is writable through #id.
    await page.locator(LOGIN_EMAIL).fill('e2e-smoke@example.invalid');
    await page.locator(LOGIN_PASSWORD).fill('e2e-smoke-not-a-secret');
    await expect(page.locator(LOGIN_EMAIL)).toHaveValue('e2e-smoke@example.invalid');
    await expect(page.locator(LOGIN_PASSWORD)).toHaveValue('e2e-smoke-not-a-secret');
  });

  test('logs in through stable ids and reaches the authenticated shell', async ({ page }) => {
    test.skip(
      !credentials.email || !credentials.password,
      'Set E2E_EMAIL and E2E_PASSWORD to run the authenticated journey.',
    );

    await gotoShell(page, loginUrl);
    await page.locator(LOGIN_EMAIL).fill(credentials.email);
    await page.locator(LOGIN_PASSWORD).fill(credentials.password);
    // Never attach the credential values to the report or logs.
    await page.locator(LOGIN_SUBMIT).click();

    try {
      await page.waitForURL((url) => !url.pathname.startsWith('/login'), { timeout: 20_000 });
    } catch {
      const errorVisible = await page.locator('#auth-login-error').isVisible();
      throw new Error(
        `Login did not leave /login (login error rendered: ${errorVisible}). `
        + 'Check E2E_EMAIL/E2E_PASSWORD and that the backend is reachable.',
      );
    }

    await expect(page.locator(SHELL_ROOT)).toBeVisible();
    await expect(page).not.toHaveURL(/\/login(?:$|[?#])/);

    if (pluginPath) {
      await gotoShell(page, new URL(pluginPath, baseUrl).toString());
      const pluginHost = page.locator('[id$="-root-mount"]').first();
      await expect(pluginHost, `plugin host root for ${pluginPath}`).toBeVisible({ timeout: 20_000 });
    }
  });
});
