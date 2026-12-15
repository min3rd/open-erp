// QA-only environment probe for Sprint 13 inventory Dual-Mode testing.
// NOT acceptance evidence: records the real state of the dev stack so TR can
// report Blocked/Not Run truthfully. No mock API, no fabricated data.
import { createRequire } from 'node:module';
import path from 'node:path';

const require = createRequire(import.meta.url);
const { chromium } = require(path.resolve('D:/Projects/open-erp/e2e/node_modules/playwright'));

const URL = 'http://localhost:4200/apps/inventory';
const OUT = 'D:/Projects/open-erp/docs/sprints/sprint_13_plugin_inventory/08_testing/evidence';

const results = [];
for (const mode of [
  { name: 'desktop', viewport: { width: 1440, height: 1000 } },
  { name: 'mobile', viewport: { width: 390, height: 844 } },
]) {
  const browser = await chromium.launch({ headless: true });
  const context = await browser.newContext({ viewport: mode.viewport });
  const page = await context.newPage();
  const consoleErrors = [];
  page.on('console', (m) => {
    if (m.type() === 'error') consoleErrors.push(m.text());
  });
  let httpStatus = 'n/a';
  try {
    const resp = await page.goto(URL, { waitUntil: 'domcontentloaded', timeout: 30000 });
    httpStatus = resp ? resp.status() : 'no-response';
    await page.waitForTimeout(4000);
  } catch (e) {
    consoleErrors.push('goto-failed: ' + e.message);
  }
  const probe = await page.evaluate(() => ({
    title: document.title,
    url: location.href,
    hasInventoryRoot: !!document.getElementById('inventory-root'),
    bodyText: (document.body?.innerText || '').slice(0, 400),
    scrollWidth: document.documentElement.scrollWidth,
    innerWidth: window.innerWidth,
  }));
  await page.screenshot({ path: path.join(OUT, `env-blocker-${mode.name}.png`), fullPage: false });
  results.push({ mode: mode.name, viewport: mode.viewport, httpStatus, probe, consoleErrors });
  await browser.close();
}
console.log(JSON.stringify(results, null, 2));
