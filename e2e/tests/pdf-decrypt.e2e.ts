import { expect, test } from '@playwright/test';
import type { Page } from '@playwright/test';
import fs from 'node:fs';
import path from 'node:path';

/**
 * Sprint 19 / G7 (BUG-307, AC-S19-27): encrypted PDF password flow end to end.
 *
 * The suite talks to the real office-webapp bundle and the real Quarkus
 * `POST /api/v1/office/pdf/decrypt` endpoint. It is skipped unless
 * `E2E_OFFICE_PDF_URL` points at a deployment (or at
 * `e2e/scripts/office-pdf-e2e-server.mjs`, which serves the product bundle and
 * relays the core-gateway identity headers to the plugin container).
 *
 * It proves, on Desktop 1440x900 and Mobile 390x844:
 * - the i18n password panel appears with stable ids;
 * - a wrong password produces the controlled i18n error and no render;
 * - the correct password decrypts through the server and renders the page;
 * - no password value reaches the URL/storage; 0 application console.error and
 *   page errors remain. Chromium logs the deliberate 400 response itself, so
 *   the test allows exactly that one network log (asserted by URL/status) and
 *   fails on any other console error.
 */
function findRepoRoot(start: string): string {
  let current = path.resolve(start);
  for (let depth = 0; depth < 6; depth += 1) {
    if (fs.existsSync(path.join(current, 'AGENTS.md'))) return current;
    const parent = path.dirname(current);
    if (parent === current) break;
    current = parent;
  }
  throw new Error(`repository root not found from ${start}`);
}

const repoRoot = findRepoRoot(process.cwd());
const officeUrl = (process.env.E2E_OFFICE_PDF_URL || '').trim();
const fixturePath = process.env.E2E_PDF_FIXTURE
  || path.join(repoRoot, 'plugins/office-webapp/web/samples/pdf-qa-encrypted.pdf');
const correctPassword = process.env.E2E_PDF_PASSWORD || 'secret';
const wrongPassword = 'e2e-wrong-password-not-real';
const evidenceDir = path.join(
  repoRoot,
  'docs/sprints/sprint_19_platform_hardening/08_testing/evidence/assets',
);
const DECRYPT_ROUTE = '/api/v1/office/pdf/decrypt';

const PASSWORD_PANEL = '#office-pdf-password';
const PASSWORD_INPUT = '#office-pdf-password-input';
const PASSWORD_SUBMIT = '#office-pdf-password-submit';
const PASSWORD_CANCEL = '#office-pdf-password-cancel';
const PASSWORD_ERROR = '#office-pdf-password-error';
const FILE_INPUT = '#office-file-input';
const PDF_BODY = '#office-pdf-body';
const PDF_CANVAS = '#office-pdf-canvas';
const PDF_TEXTLAYER = '#office-pdf-textlayer';
const PDF_RENDER_ERROR = '#office-pdf-error';

function projectImageSuffix(projectName: string): 'desktop' | 'mobile' {
  return projectName.includes('mobile') ? 'mobile' : 'desktop';
}

async function waitForAppRoot(page: Page): Promise<void> {
  await expect(page.locator('.op-office-root')).toBeVisible({ timeout: 30_000 });
}

async function canvasInk(page: Page): Promise<number> {
  return page.evaluate((selector: string) => {
    const canvas = document.querySelector(selector) as HTMLCanvasElement | null;
    if (!canvas) return 0;
    const width = Math.min(canvas.width, 420);
    const height = Math.min(canvas.height, 420);
    const context = canvas.getContext('2d');
    if (!context || width <= 0 || height <= 0) return 0;
    const data = context.getImageData(0, 0, width, height).data;
    let nonWhite = 0;
    for (let index = 0; index < data.length; index += 4) {
      if (data[index] < 238 || data[index + 1] < 238 || data[index + 2] < 238) nonWhite += 1;
    }
    return nonWhite;
  }, PDF_CANVAS);
}

async function horizontalOverflow(page: Page): Promise<number> {
  return page.evaluate(() => Math.max(document.documentElement.scrollWidth, document.body.scrollWidth) - window.innerWidth);
}

test.describe('G7 encrypted PDF password decrypt (real UI + real endpoint)', () => {
  test.skip(!officeUrl, 'Set E2E_OFFICE_PDF_URL to run the real PDF password E2E.');
  test.skip(!fs.existsSync(fixturePath), `Encrypted PDF fixture missing: ${fixturePath}`);

  test('desktop/mobile: password panel, invalid password, server decrypt and render', async ({ page }, testInfo) => {
    test.setTimeout(120_000);
    fs.mkdirSync(evidenceDir, { recursive: true });
    const suffix = projectImageSuffix(testInfo.project.name);
    const consoleErrors: string[] = [];
    const pageErrors: string[] = [];
    const failedResponses: Array<{ url: string; status: number }> = [];

    page.on('console', (message) => {
      if (message.type() === 'error') consoleErrors.push(message.text());
    });
    page.on('pageerror', (error) => pageErrors.push(error.message));
    page.on('response', (response) => {
      if (response.status() >= 400) failedResponses.push({ url: response.url(), status: response.status() });
    });

    const navigation = await page.goto(officeUrl, { waitUntil: 'domcontentloaded' });
    expect(navigation, `no response from ${officeUrl}`).not.toBeNull();
    expect(navigation!.status()).toBeLessThan(400);
    await waitForAppRoot(page);

    // 1. Open the encrypted fixture through the stable file input id.
    await page.locator(FILE_INPUT).setInputFiles(fixturePath);
    await expect(page.locator(PASSWORD_PANEL), 'password panel must appear for an encrypted PDF').toBeVisible({ timeout: 30_000 });
    await expect(page.locator(PASSWORD_INPUT)).toBeVisible();
    await expect(page.locator(PASSWORD_SUBMIT)).toBeVisible();
    await expect(page.locator(PASSWORD_CANCEL)).toBeVisible();
    await expect(page.locator(PDF_BODY)).toHaveCount(0);

    const panelTitle = (await page.locator('#office-pdf-password-title').innerText()).trim();
    const panelHint = (await page.locator(PASSWORD_PANEL).innerText()).trim();
    expect(panelTitle.length, 'password panel title must be translated').toBeGreaterThan(0);
    expect(panelHint).not.toContain('office.pdf.password');
    const submitBox = await page.locator(PASSWORD_SUBMIT).boundingBox();
    const cancelBox = await page.locator(PASSWORD_CANCEL).boundingBox();
    if (suffix === 'mobile') {
      for (const [name, box] of [['submit', submitBox], ['cancel', cancelBox]] as const) {
        expect(box, `${name} button must have a box`).not.toBeNull();
        expect(box!.width, `${name} touch target width`).toBeGreaterThanOrEqual(40);
        expect(box!.height, `${name} touch target height`).toBeGreaterThanOrEqual(40);
      }
    }
    await page.screenshot({
      path: path.join(evidenceDir, `s19-g7-pdf-${suffix}-password-panel.png`),
      fullPage: false,
    });

    // 2. Wrong password: the real endpoint answers 400 with a coded envelope,
    //    the UI keeps the panel and shows the translated error.
    const wrongResponse = page.waitForResponse(
      (response) => response.url().includes(DECRYPT_ROUTE) && response.request().method() === 'POST',
      { timeout: 30_000 },
    );
    await page.locator(PASSWORD_INPUT).fill(wrongPassword);
    await page.locator(PASSWORD_SUBMIT).click();
    const wrong = await wrongResponse;
    expect(wrong.status(), 'wrong password must be rejected by the server').toBe(400);
    const wrongBody = await wrong.text();
    expect(wrongBody).toContain('OFFICE_PDF_INVALID_PASSWORD');
    await expect(page.locator(PASSWORD_ERROR), 'translated invalid-password error').toBeVisible({ timeout: 20_000 });
    const errorText = (await page.locator(PASSWORD_ERROR).innerText()).trim();
    expect(errorText.length).toBeGreaterThan(0);
    expect(errorText).not.toContain('OFFICE_PDF_');
    expect(errorText).toMatch(/mật khẩu|password/i);
    await expect(page.locator(PDF_BODY), 'wrong password must not render a document').toHaveCount(0);
    await page.screenshot({
      path: path.join(evidenceDir, `s19-g7-pdf-${suffix}-invalid-password.png`),
      fullPage: false,
    });

    // 3. Correct password: the server returns application/pdf and the viewer
    //    renders real canvas ink plus the selectable text layer.
    const correctResponse = page.waitForResponse(
      (response) => response.url().includes(DECRYPT_ROUTE) && response.request().method() === 'POST',
      { timeout: 30_000 },
    );
    await page.locator(PASSWORD_INPUT).fill(correctPassword);
    await page.locator(PASSWORD_SUBMIT).click();
    const correct = await correctResponse;
    expect(correct.status(), 'correct password must be accepted').toBe(200);
    expect(correct.headers()['content-type'] || '').toContain('application/pdf');

    await expect(page.locator(PDF_BODY), 'decrypted PDF must mount the viewer').toBeVisible({ timeout: 30_000 });
    await expect(page.locator(PDF_CANVAS)).toBeVisible();
    await expect(page.locator(PASSWORD_PANEL), 'password panel must close after success').toHaveCount(0);
    await expect(page.locator(PDF_RENDER_ERROR), 'no controlled render error after decrypt').toHaveCount(0);
    await expect(page.locator(PDF_TEXTLAYER)).toContainText('Open-ERP encrypted PDF QA fixture', { timeout: 30_000 });

    await expect.poll(() => canvasInk(page), {
      message: 'canvas must paint the decrypted page',
      timeout: 30_000,
    }).toBeGreaterThan(50);

    // 4. Password hygiene: never in the URL or browser storage.
    expect(page.url()).not.toContain(correctPassword);
    const storageLeak = await page.evaluate((password) => {
      const values: string[] = [];
      for (let index = 0; index < localStorage.length; index += 1) {
        const key = localStorage.key(index);
        if (key) values.push(key, localStorage.getItem(key) ?? '');
      }
      for (let index = 0; index < sessionStorage.length; index += 1) {
        const key = sessionStorage.key(index);
        if (key) values.push(key, sessionStorage.getItem(key) ?? '');
      }
      return values.some((value) => value.includes(password));
    }, correctPassword);
    expect(storageLeak, 'PDF password must not be persisted').toBe(false);

    // 5. Ergonomics and runtime hygiene for the QA acceptance criteria.
    expect(await horizontalOverflow(page)).toBeLessThanOrEqual(0);
    await page.screenshot({
      path: path.join(evidenceDir, `s19-g7-pdf-${suffix}-unlocked.png`),
      fullPage: false,
    });

    // Chromium itself logs any HTTP 4xx as "Failed to load resource". The
    // invalid-password step deliberately asks the server for a 400, so the test
    // proves that this is the only network failure and filters exactly that one
    // browser-level log; every application console.error still fails the run.
    const expectedNetworkLog = /Failed to load resource: the server responded with a status of 400/;
    const expected400Logs = consoleErrors.filter((text) => expectedNetworkLog.test(text));
    const unexpectedConsoleErrors = consoleErrors.filter((text) => !expectedNetworkLog.test(text));
    expect(failedResponses, 'only the intentional invalid-password 400 may fail').toEqual([
      expect.objectContaining({ status: 400, url: expect.stringContaining(DECRYPT_ROUTE) }),
    ]);
    expect(expected400Logs, 'the intentional 400 is logged once by the browser').toHaveLength(1);
    expect(unexpectedConsoleErrors, unexpectedConsoleErrors.join('\n')).toHaveLength(0);
    expect(pageErrors, pageErrors.join('\n')).toHaveLength(0);

    await testInfo.attach('pdf-decrypt-flow', {
      body: JSON.stringify({
        project: testInfo.project.name,
        viewport: page.viewportSize(),
        officeUrl,
        fixturePath,
        wrongStatus: wrong.status(),
        correctStatus: correct.status(),
        panelTitle,
        errorText,
        canvasInk: await canvasInk(page),
        overflow: await horizontalOverflow(page),
        applicationConsoleErrors: unexpectedConsoleErrors.length,
        expectedNetworkLogs: expected400Logs.length,
        failedHttpResponses: failedResponses,
        pageErrors: pageErrors.length,
        screenshots: [
          `s19-g7-pdf-${suffix}-password-panel.png`,
          `s19-g7-pdf-${suffix}-invalid-password.png`,
          `s19-g7-pdf-${suffix}-unlocked.png`,
        ],
      }, null, 2),
      contentType: 'application/json',
    });
  });
});
