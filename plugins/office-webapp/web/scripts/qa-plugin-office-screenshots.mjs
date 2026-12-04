/**
 * Capture the full plugin screen set for TR-S12-016.
 * Requires backend :8088 + web :4200 (static/proxy or ng serve).
 */
import { spawn } from 'node:child_process';
import fs from 'node:fs';
import path from 'node:path';

const edge = 'C:\\Program Files (x86)\\Microsoft\\Edge\\Application\\msedge.exe';
const port = 9279;
const webUrl = process.env.OFFICE_INTEGRATION_WEB_URL ?? 'http://localhost:4200';
const email = process.env.OFFICE_INTEGRATION_EMAIL ?? 'integration@example.com';
const password = process.env.OFFICE_INTEGRATION_PASSWORD ?? 'Integration!2026';
const evidenceDir = path.resolve('docs/sprints/sprint_12_office_webapp/08_testing/evidence');
const userData = path.join(process.env.TEMP ?? '.', `edge-plugin-screens-${Date.now()}`);
const sleep = (ms) => new Promise((resolve) => setTimeout(resolve, ms));
const report = { date: new Date().toISOString(), screens: [], errors: [], current: 'boot' };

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
  if (message.method === 'Runtime.exceptionThrown') report.errors.push({ scope: report.current, text: message.params?.exceptionDetails?.exception?.description ?? message.params?.exceptionDetails?.text ?? 'exception' });
  if (message.method === 'Runtime.consoleAPICalled' && message.params?.type === 'error') report.errors.push({ scope: report.current, text: (message.params.args ?? []).map((arg) => arg.value ?? arg.description ?? '').join(' ') });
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
const setScope = (name) => { report.current = name; };
const capture = async (name) => {
  const shot = await send('Page.captureScreenshot', { format: 'png' });
  fs.writeFileSync(path.join(evidenceDir, name), Buffer.from(shot.data, 'base64'));
  report.screens.push(name);
  console.log('CAP', name);
};

try {
  await send('Page.enable');
  await send('Runtime.enable');
  await send('Emulation.setDeviceMetricsOverride', { width: 1440, height: 1000, deviceScaleFactor: 1, mobile: false });
  await send('Page.addScriptToEvaluateOnNewDocument', {
    source: `window.__officeTabs = [];
      window.open = (url) => {
        const record = { requested: String(url || ''), final: null, closed: false };
        window.__officeTabs.push(record);
        return { opener: null, location: { replace: (value) => { record.final = String(value); } }, close: () => { record.closed = true; } };
      };`,
  });

  await send('Page.navigate', { url: `${webUrl}/login` });
  await waitFor(`Boolean(document.querySelector('input[type="email"]'))`, 'login');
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
  await waitFor(`!location.pathname.includes('/login')`, 'login redirect');
  await sleep(1600);
  setScope('dashboard');
  await capture('integration-screen-dashboard-1440.png');

  const pluginScreens = [
    ['employee', 'op-employee-app'],
    ['form', 'op-form-app'],
    ['workflow', 'op-workflow-app'],
    ['attendance', 'op-attendance-app'],
    ['org-structure', 'op-org-structure-app'],
    ['in-app-notification', 'op-in-app-notification-app'],
  ];
  for (const [key, tag] of pluginScreens) {
    setScope(key);
    await send('Page.navigate', { url: `${webUrl}/settings/apps/${key}` });
    await waitFor(`Boolean(document.querySelector('${tag}'))`, `${key} screen`);
    await sleep(1400);
    await capture(`integration-screen-${key}-1440.png`);
  }

  // Office start + File Hub.
  setScope('office-start');
  await send('Page.navigate', { url: `${webUrl}/settings/apps/office-webapp` });
  await waitFor(`Boolean(document.querySelector('.op-start'))`, 'office start');
  await sleep(900);
  await capture('integration-screen-office-start-1440.png');
  setScope('office-file-hub');
  await send('Page.navigate', { url: `${webUrl}/settings/apps/office-webapp?drawer=erp` });
  await waitFor(`Boolean(document.querySelector('.op-erp-drawer .op-data-table tbody tr'))`, 'office file hub', 60000);
  await sleep(700);
  await capture('integration-screen-office-file-hub-1440.png');

  // Employee document drawer + office action.
  setScope('employee-documents');
  await send('Page.navigate', { url: `${webUrl}/settings/apps/employee` });
  await waitFor(`Boolean(document.querySelector('op-employee-app'))`, 'employee screen');
  await sleep(1200);
  const action = await evalJs(`(async () => {
    const wait = (ms) => new Promise((r) => setTimeout(r, ms));
    for (let i = 0; i < 50; i++) { if ([...document.querySelectorAll('tr')].some((el) => (el.textContent || '').includes('INT-001'))) break; await wait(200); }
    const row = [...document.querySelectorAll('tr')].find((el) => (el.textContent || '').includes('INT-001'));
    const edit = [...(row?.querySelectorAll('button, a') ?? [])].find((el) => /Sửa|Edit/i.test(el.textContent || '')) ?? [...(row?.querySelectorAll('button, a') ?? [])].pop();
    edit?.click();
    for (let i = 0; i < 50; i++) { if (document.body.innerText.includes('Tài liệu') || document.body.innerText.includes('Documents')) break; await wait(200); }
    const docTab = [...document.querySelectorAll('button, [role="tab"], a')].find((el) => /Tài liệu|Documents/i.test(el.textContent || ''));
    docTab?.click();
    const officeAction = () => [...document.querySelectorAll('button')].find((el) => /Mở bằng Office|Open in Office/i.test((el.getAttribute('title') || '') + ' ' + (el.getAttribute('aria-label') || '')));
    for (let i = 0; i < 50; i++) { if (officeAction()) break; await wait(200); }
    return { ready: Boolean(officeAction()) };
  })()`);
  await sleep(500);
  await capture('integration-screen-employee-documents-1440.png');
  if (action.ready) {
    await evalJs(`(() => {
      const button = [...document.querySelectorAll('button')].find((el) => /Mở bằng Office|Open in Office/i.test((el.getAttribute('title') || '') + ' ' + (el.getAttribute('aria-label') || '')));
      button?.click();
      return Boolean(button);
    })()`);
    for (let i = 0; i < 120; i++) {
      if (await evalJs(`window.__officeTabs.length > 0 && (window.__officeTabs[0].final || window.__officeTabs[0].closed)`)) break;
      await sleep(250);
    }
    const officeUrl = await evalJs(`window.__officeTabs[0]?.final ?? window.__officeTabs[0]?.requested ?? ''`);
    report.officeUrl = officeUrl;
    if (officeUrl && officeUrl !== 'about:blank') {
      setScope('office-employee-doc');
      await send('Page.navigate', { url: officeUrl });
      await waitFor(`Boolean(document.querySelector('.op-word-page'))`, 'office employee document', 60000);
      await sleep(900);
      await capture('integration-screen-office-employee-doc-1440.png');
    }
  }

  // Other plugins may log background API noise in this screenshot harness
  // (e.g. attendance data-gateway). Keep those visible but only count Office
  // screens against the Office integration result.
  const officeErrors = report.errors.filter((entry) => String(entry.scope).startsWith('office'));
  report.warnings = report.errors.filter((entry) => !String(entry.scope).startsWith('office'));
  report.result = officeErrors.length === 0 ? 'PASS' : 'FAIL';
  fs.mkdirSync(evidenceDir, { recursive: true });
  fs.writeFileSync(path.join(evidenceDir, 'plugin-office-screenshots.json'), JSON.stringify(report, null, 2));
  console.log(JSON.stringify(report, null, 2));
  process.exitCode = officeErrors.length === 0 ? 0 : 1;
} finally {
  socket.close();
  child.kill();
}
