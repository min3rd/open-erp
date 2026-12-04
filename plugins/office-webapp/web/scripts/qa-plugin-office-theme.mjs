/**
 * Verifies the Office plugin mirrors the Core layout light/dark theme:
 *   1. start screen follows the shell theme,
 *   2. toggling the shell theme repaints an OPEN Word document without reload.
 *
 * Requires backend :8088 + web :4200. Uses the Employee document deep link
 * recorded by qa-plugin-office-integration.mjs when present.
 *
 *   node scripts/qa-plugin-office-theme.mjs
 */
import { spawn } from 'node:child_process';
import fs from 'node:fs';
import path from 'node:path';

const edge = 'C:\\Program Files (x86)\\Microsoft\\Edge\\Application\\msedge.exe';
const port = 9281;
const webUrl = process.env.OFFICE_INTEGRATION_WEB_URL ?? 'http://localhost:4200';
const email = process.env.OFFICE_INTEGRATION_EMAIL ?? 'integration@example.com';
const password = process.env.OFFICE_INTEGRATION_PASSWORD ?? 'Integration!2026';
const evidenceDir = path.resolve('docs/sprints/sprint_12_office_webapp/08_testing/evidence');
const reportPath = path.join(evidenceDir, 'plugin-office-integration-report.json');
const userData = path.join(process.env.TEMP ?? '.', `edge-office-theme-${Date.now()}`);
const sleep = (ms) => new Promise((resolve) => setTimeout(resolve, ms));
const report = { date: new Date().toISOString(), checks: {}, screens: [], errors: [] };

const child = spawn(edge, [
  '--headless=new', '--disable-gpu', '--hide-scrollbars', '--no-first-run', '--disable-extensions',
  '--no-default-browser-check', `--remote-debugging-port=${port}`, `--user-data-dir=${userData}`,
  '--window-size=1440,1000', 'about:blank',
], { stdio: 'ignore' });

let target;
for (let attempt = 0; attempt < 60; attempt++) {
  try {
    const list = await (await fetch(`http://127.0.0.1:${port}/json/list`)).json();
    target = list.find((item) => item.type === 'page' && item.webSocketDebuggerUrl);
    if (target) break;
  } catch { /* wait */ }
  await sleep(300);
}
const socket = new WebSocket(target.webSocketDebuggerUrl);
let counter = 0;
const pending = new Map();
socket.addEventListener('message', (event) => {
  const message = JSON.parse(event.data);
  if (message.method === 'Runtime.exceptionThrown') report.errors.push(message.params?.exceptionDetails?.exception?.description ?? message.params?.exceptionDetails?.text ?? 'exception');
  if (message.method === 'Runtime.consoleAPICalled' && message.params?.type === 'error') report.errors.push((message.params.args ?? []).map((arg) => arg.value ?? arg.description ?? '').join(' '));
  if (message.id && pending.has(message.id)) {
    const { resolve, reject } = pending.get(message.id);
    pending.delete(message.id);
    if (message.error) reject(new Error(message.error.message));
    else resolve(message.result);
  }
});
await new Promise((resolve, reject) => { socket.addEventListener('open', resolve); socket.addEventListener('error', reject); });
const send = (method, params = {}) => new Promise((resolve, reject) => {
  const id = ++counter;
  pending.set(id, { resolve, reject });
  socket.send(JSON.stringify({ id, method, params }));
});
const evalJs = async (expression) => {
  const result = await send('Runtime.evaluate', { expression, awaitPromise: true, returnByValue: true });
  if (result.exceptionDetails) throw new Error(result.exceptionDetails.exception?.description ?? result.exceptionDetails.text ?? 'EVAL_ERROR');
  return result.result?.value;
};
const waitFor = async (expression, label, timeoutMs = 45000) => {
  const started = Date.now();
  while (Date.now() - started < timeoutMs) {
    if (await evalJs(expression)) return;
    await sleep(250);
  }
  throw new Error(`WAIT_TIMEOUT: ${label}`);
};
const capture = async (name) => {
  const shot = await send('Page.captureScreenshot', { format: 'png' });
  fs.writeFileSync(path.join(evidenceDir, name), Buffer.from(shot.data, 'base64'));
  report.screens.push(name);
  console.log('CAP', name);
};
/** Opens the Core user menu and clicks the light/dark mode button. */
const setCoreMode = async (mode) => {
  await evalJs(`(() => {
    if (!document.querySelector('app-theme-switcher')) {
      document.querySelector('button[aria-haspopup="menu"]')?.click();
    }
    return true;
  })()`);
  await waitFor(`Boolean(document.querySelector('app-theme-switcher'))`, 'theme switcher');
  const clicked = await evalJs(`(() => {
    const pattern = ${JSON.stringify(mode === 'dark' ? '^(Tối|Dark)$' : '^(Sáng|Light)$')};
    const button = [...document.querySelectorAll('app-theme-switcher button')]
      .find((el) => new RegExp(pattern, 'i').test((el.getAttribute('title') || el.textContent || '').trim()));
    button?.click();
    return Boolean(button);
  })()`);
  if (!clicked) throw new Error(`THEME_BUTTON_MISSING: ${mode}`);
  await waitFor(`document.documentElement.classList.contains('dark') === ${mode === 'dark'}`, `${mode} mode applied`);
  // Close the menu so it does not cover the plugin surface.
  await evalJs(`document.querySelector('button[aria-haspopup="menu"]')?.click(); true`);
  await sleep(700);
};
/** Reads the plugin surface state: host class + whether any built-in dark rule is active. */
const officeState = () => evalJs(`(() => {
  const root = document.querySelector('.op-office-root');
  const doc = document.querySelector('.op-word-page');
  const stage = document.querySelector('.op-word-stage') ?? document.querySelector('.op-start');
  return {
    shellDark: document.documentElement.classList.contains('dark'),
    hostDark: Boolean(root?.classList.contains('op-host-dark')),
    shellClassDark: Boolean(root?.classList.contains('op-shell-dark')),
    wordPage: doc ? getComputedStyle(doc).backgroundColor : null,
    surface: stage ? getComputedStyle(stage).backgroundColor : null,
  };
})()`);

try {
  await send('Page.enable');
  await send('Runtime.enable');
  await send('Emulation.setDeviceMetricsOverride', { width: 1440, height: 1000, deviceScaleFactor: 1, mobile: false });

  await send('Page.navigate', { url: `${webUrl}/login` });
  await waitFor(`Boolean(document.querySelector('input[type="email"]'))`, 'login form');
  await evalJs(`(() => {
    const set = (el, value) => {
      const setter = Object.getOwnPropertyDescriptor(HTMLInputElement.prototype, 'value').set;
      setter.call(el, value);
      el.dispatchEvent(new Event('input', { bubbles: true }));
      el.dispatchEvent(new Event('change', { bubbles: true }));
    };
    set(document.querySelector('input[type="email"]'), ${JSON.stringify(email)});
    set(document.querySelector('input[type="password"]'), ${JSON.stringify(password)});
    document.querySelector('form button[type="submit"], button[type="submit"]')?.click();
    return true;
  })()`);
  await waitFor(`!location.pathname.includes('/login')`, 'post-login navigation', 45000);
  await sleep(1200);

  // 1. Office start screen follows the shell.
  await send('Page.navigate', { url: `${webUrl}/settings/apps/office-webapp` });
  await waitFor(`Boolean(document.querySelector('.op-office-root'))`, 'office root');
  await sleep(900);
  await setCoreMode('light');
  await waitFor(`document.querySelector('.op-office-root')?.classList.contains('op-host-dark') === false`, 'office start light');
  report.checks.startLight = await officeState();
  await capture('integration-office-theme-start-light-1440.png');
  await setCoreMode('dark');
  await waitFor(`document.querySelector('.op-office-root')?.classList.contains('op-host-dark') === true`, 'office start dark');
  report.checks.startDark = await officeState();
  await capture('integration-office-theme-start-dark-1440.png');

  // 1b. File Hub drawer is a themed surface too.
  await evalJs(`(() => {
    const button = [...document.querySelectorAll('.op-start-secondary')]
      .find((el) => /Tất cả tệp|All files/i.test(el.textContent || ''));
    button?.click();
    return Boolean(button);
  })()`);
  await waitFor(`Boolean(document.querySelector('.op-erp-drawer'))`, 'file hub drawer', 30000);
  await sleep(1200);
  report.checks.fileHubDark = await evalJs(`(() => {
    const drawer = document.querySelector('.op-erp-drawer');
    return {
      shellDark: document.documentElement.classList.contains('dark'),
      background: drawer ? getComputedStyle(drawer).backgroundColor : null,
      color: drawer ? getComputedStyle(drawer).color : null,
    };
  })()`);
  await capture('integration-office-theme-file-hub-dark-1440.png');

  // 2. Live toggle with an OPEN Word document (no reload, no navigation).
  // Signed document links expire quickly, so mint a fresh one in the page.
  const integration = fs.existsSync(reportPath) ? JSON.parse(fs.readFileSync(reportPath, 'utf8')) : {};
  const documentId = process.env.OFFICE_THEME_DOCUMENT_ID ?? 'd7602732-86bd-496b-b076-07d6f122b0e6';
  const officeUrl = await evalJs(`(async () => {
    const token = localStorage.getItem('openerp_token') || '';
    try {
      const response = await fetch('/api/v1/plugins/runtime/employee/api/v1/employee/documents/${documentId}/signed-url', {
        method: 'POST',
        headers: { Authorization: 'Bearer ' + token },
      });
      const payload = await response.json();
      const url = payload?.data?.url ?? payload?.data?.signed_url;
      if (url) {
        return '/settings/apps/office-webapp?fileUrl=' + encodeURIComponent(url) + '&fileName=sample.docx';
      }
      return ${JSON.stringify(integration.officeUrl ?? integration.officeTabUrl ?? '')};
    } catch {
      return ${JSON.stringify(integration.officeUrl ?? integration.officeTabUrl ?? '')};
    }
  })()`);
  if (officeUrl) {
    const targetUrl = officeUrl.startsWith('http') ? officeUrl : `${webUrl}${officeUrl}`;
    await send('Page.navigate', { url: targetUrl });
    await waitFor(`Boolean(document.querySelector('.op-word-page'))`, 'word document', 60000);
    await sleep(1200);
    await setCoreMode('dark');
    await waitFor(`document.querySelector('.op-office-root')?.classList.contains('op-host-dark') === true`, 'word dark host');
    report.checks.wordDark = await officeState();
    // Marks the live DOM node so we can prove the toggle did not reload it.
    await evalJs(`document.querySelector('.op-word-page')?.setAttribute('data-theme-probe', 'kept'); true`);
    await capture('integration-office-theme-word-dark-1440.png');
    await setCoreMode('light');
    await waitFor(`document.querySelector('.op-office-root')?.classList.contains('op-host-dark') === false`, 'word light host');
    report.checks.wordLight = await officeState();
    report.checks.sameDocument = await evalJs(`Boolean(document.querySelector('.op-word-page[data-theme-probe="kept"]'))
      && document.body.innerText.includes('Báo cáo Sprint 12')`);
    await capture('integration-office-theme-word-light-1440.png');
    await setCoreMode('dark');
    await waitFor(`document.querySelector('.op-office-root')?.classList.contains('op-host-dark') === true`, 'word dark host again');
    report.checks.wordDarkAgain = await officeState();
    await capture('integration-office-theme-word-dark-again-1440.png');
  } else {
    report.checks.skippedWord = 'no officeUrl in integration report';
  }

  const rgb = (value) => (value ?? '').match(/\d+/g)?.map(Number) ?? [];
  const drawerDark = rgb(report.checks.fileHubDark?.background)[0] < 80;
  const ok = report.checks.startLight?.hostDark === false
    && report.checks.startDark?.hostDark === true
    && drawerDark
    && (!report.checks.wordDark || (report.checks.wordDark.hostDark && report.checks.wordDark.shellClassDark))
    && (!report.checks.wordLight || (!report.checks.wordLight.hostDark && !report.checks.wordLight.shellClassDark))
    && (!report.checks.wordDark || report.checks.sameDocument !== false);
  report.result = ok && report.errors.length === 0 ? 'PASS' : 'FAIL';
  fs.writeFileSync(path.join(evidenceDir, 'plugin-office-theme-report.json'), JSON.stringify(report, null, 2));
  console.log(JSON.stringify(report, null, 2));
  process.exitCode = report.result === 'PASS' ? 0 : 1;
} finally {
  socket.close();
  child.kill();
}
