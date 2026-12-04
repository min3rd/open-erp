/**
 * Regression: a document picked in Office's File Hub must open in the CURRENT
 * editor tab, not navigate/new-tab to `/settings/apps/office-webapp`.
 * The explicit "open in a new tab" context-menu action must still work.
 *
 * Requires backend :8088 + web :4200 and at least one ERP document.
 *
 *   node scripts/qa-office-filehub-inplace.mjs
 */
import { spawn } from 'node:child_process';
import fs from 'node:fs';
import path from 'node:path';

const edge = 'C:\\Program Files (x86)\\Microsoft\\Edge\\Application\\msedge.exe';
const port = 9284;
const webUrl = process.env.OFFICE_INTEGRATION_WEB_URL ?? 'http://localhost:4200';
const email = process.env.OFFICE_INTEGRATION_EMAIL ?? 'integration@example.com';
const password = process.env.OFFICE_INTEGRATION_PASSWORD ?? 'Integration!2026';
const evidenceDir = path.resolve('docs/sprints/sprint_12_office_webapp/08_testing/evidence');
const userData = path.join(process.env.TEMP ?? '.', `edge-filehub-${Date.now()}`);
const sleep = (ms) => new Promise((resolve) => setTimeout(resolve, ms));
const report = { date: new Date().toISOString(), checks: {}, errors: [] };
const SAMPLE_DOCX_BASE64 = 'UEsDBBQAAAgIAAAAIVzmuHRrXgAAAGIAAAATAAAAW0NvbnRlbnRfVHlwZXNdLnhtbBXMyw2DMAwA0FVQ7sSBQw8VnyVYIIpcQMR2FFsobI/6BnjT2ih3N1Y9hWc3+ODWZdqegto1yqyzO8zKF0DTgRTVS0FulH9SKZp6qTuUmK64I4whfCAJG7L19j8cLC9QSwMEFAAACAgAAAAhXFvT/2ArAgAAmAQAABEAAAB3b3JkL2RvY3VtZW50LnhtbL2UQWvbMBTH7/sUD523OE7TNDWxywYtgW1kkGzd1ZEV20yWhKzU8U4rO+y0Q2CX3ZqVUSgbbNCTc+jBod/D+yRDtrOOrmGUwS5P8vN7//9PWM+9vVlE4YjIOOTMRmajiYAwzL2Q+TZ6Pjp40EUQK5d5LuWM2CglMdpz7vUSy+N4GhGmYBZRFluJjQKlhGUYMQ5I5MYNLgibRXTCZeSquMGlbyRcekJyTOI4ZH5EjVaz2TEiN2TI6SXWmHtpqS30k3gmy2WoUkogsY5caqM+cTWbiQynZ/yqqUK1Hxs6xq/XHVsdVGYwp1yuk+ZBe39ntxapG5XzKF9wwDoMhQyZArOl36uqqjK85qubBpNJiAkckvFDIWA1L5bvMShZLL9jUGGRXQpoeBzPQMn8nOn4hQXgTdNi+U7dh1dBfsF8mArKXQ9YsfwYgjdlPlBdHeWLFHBQLM8afyOpTxHeONNIIzAfXoTaz4LVW8g/QX4O+QVcLeDqG6zm8OPNB2iara32dmenu3u7kxrTaq2EsXOb+/iGe7/IFsyHqFh+xn/Klhl8B7mRrPRUkC/CzXpGSbkZVjmHXHogXBkTeRcs5fR5fsK0/wkL/gVgf4YJ/Q8ExvWH+13kcZFdKqDTIvvKLH3rjhmoIjtlPgwGL58+ARVMi+yMwSgVZIhlKBSs5vmpvovZIt1wGWOCVT20/lAPYGIjs9VqNxEkVmAjc7vbbtZDV9eWhOXc6836n+L8BFBLAQIUABQAAAgIAAAAIVzmuHRrXgAAAGIAAAATAAAAAAAAAAAAAAAAAAAAAABbQ29udGVudF9UeXBlc10ueG1sUEsBAhQAFAAACAgAAAAhXFvT/2ArAgAAmAQAABEAAAAAAAAAAAAAAAAAjwAAAHdvcmQvZG9jdW1lbnQueG1sUEsFBgAAAAACAAIAgAAAAOkCAAAAAA==';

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
  if (message.method === 'Runtime.consoleAPICalled' && message.params?.type === 'error') report.errors.push((message.params.args ?? []).map((arg) => arg.value ?? arg.description ?? 'error').join(' '));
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
  console.log('CAP', name);
};

try {
  await send('Page.enable');
  await send('Runtime.enable');
  await send('Emulation.setDeviceMetricsOverride', { width: 1440, height: 1000, deviceScaleFactor: 1, mobile: false });
  await send('Page.addScriptToEvaluateOnNewDocument', {
    source: `window.__officeOpens = [];
      window.open = (url, name, features) => {
        const record = { url: String(url || ''), name: String(name || ''), features: String(features || '') };
        window.__officeOpens.push(record);
        return { opener: null, location: { replace: () => {} }, close: () => {} };
      };`,
  });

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

  // Seed a document with real bytes so the row has content to load.
  const seeded = await evalJs(`(async () => {
    const token = localStorage.getItem('openerp_token') || '';
    const binary = atob(${JSON.stringify(SAMPLE_DOCX_BASE64)});
    const bytes = Uint8Array.from(binary, (c) => c.charCodeAt(0));
    const base = '/api/v1/plugins/runtime/office-webapp/api/v1/office/documents';
    const create = await fetch(base, {
      method: 'POST',
      headers: { 'Content-Type': 'application/json', Authorization: 'Bearer ' + token },
      body: JSON.stringify({
        title: 'FileHub in-place test',
        original_filename: 'filehub-test.docx',
        file_extension: 'docx',
        doc_type: 'WORD',
        mime_type: 'application/vnd.openxmlformats-officedocument.wordprocessingml.document',
        size_bytes: bytes.length,
      }),
    });
    const created = await create.json();
    const id = created?.data?.id;
    if (!id) return { create: create.status, body: JSON.stringify(created).slice(0, 300) };
    const form = new FormData();
    form.append('file', new Blob([bytes]), 'filehub-test.docx');
    form.append('expected_version', '1');
    const put = await fetch(base + '/' + id + '/content', {
      method: 'PUT',
      headers: { Authorization: 'Bearer ' + token },
      body: form,
    });
    return { id, put: put.status, body: (await put.text()).slice(0, 300) };
  })()`);
  report.seeded = seeded;
  console.log('SEEDED', JSON.stringify(seeded));
  if (!seeded?.id) throw new Error(`SEED_FAILED: ${JSON.stringify(seeded)}`);

  // Open the File Hub through its URL state and wait for documents.
  await send('Page.navigate', { url: `${webUrl}/settings/apps/office-webapp?drawer=erp` });
  await waitFor(`Boolean(document.querySelector('.op-erp-drawer .op-data-table tbody tr'))`, 'file hub rows', 60000);
  await sleep(600);
  const before = await evalJs(`({
    url: location.href,
    opens: window.__officeOpens.length,
    rows: document.querySelectorAll('.op-erp-drawer .op-data-table tbody tr').length,
    first: [...document.querySelectorAll('.op-erp-drawer .op-data-table tbody tr')].find((row) => row.innerText.includes('FileHub in-place test'))?.innerText?.slice(0, 160) ?? null,
  })`);
  report.before = before;
  await capture('integration-office-filehub-before-open-1440.png');

  // Row click: must load the document in this tab and close the drawer.
  await evalJs(`(() => {
    const row = [...document.querySelectorAll('.op-erp-drawer .op-data-table tbody tr')]
      .find((item) => item.innerText.includes('FileHub in-place test'));
    row?.click();
    return Boolean(row);
  })()`);
  await waitFor(`!document.querySelector('.op-erp-drawer')`, 'file hub closes', 30000);
  await waitFor(`Boolean(document.querySelector('.op-word-page, .op-excel-grid, .op-ppt-canvas-wrap, .op-pdf-page'))`, 'document rendered', 60000);
  await sleep(500);
  const after = await evalJs(`({
    url: location.href,
    opens: window.__officeOpens.length,
    drawer: Boolean(document.querySelector('.op-erp-drawer')),
    doc: Boolean(document.querySelector('.op-word-page, .op-excel-grid, .op-ppt-canvas-wrap, .op-pdf-page')),
    text: document.body.innerText.slice(0, 160),
  })`);
  report.after = after;
  report.checks.inPlace = after.doc && !after.drawer && after.opens === before.opens && new URL(after.url).pathname === new URL(before.url).pathname;
  await capture('integration-office-filehub-opened-in-place-1440.png');

  // Context menu still exposes the explicit new-tab action.
  await send('Page.navigate', { url: `${webUrl}/settings/apps/office-webapp?drawer=erp` });
  await waitFor(`Boolean(document.querySelector('.op-erp-drawer .op-data-table tbody tr'))`, 'file hub rows again', 60000);
  await sleep(500);
  await evalJs(`(() => {
    const row = document.querySelector('.op-erp-drawer .op-data-table tbody tr');
    row?.dispatchEvent(new MouseEvent('contextmenu', { bubbles: true, cancelable: true, clientX: 640, clientY: 420 }));
    return true;
  })()`);
  const menuOpen = await waitFor(`Boolean(document.querySelector('.op-data-ctx, .op-context-menu'))`, 'row context menu', 10000).then(() => true).catch(() => false);
  if (menuOpen) {
    await evalJs(`(() => {
      const item = [...document.querySelectorAll('.op-data-ctx button, .op-context-menu button')]
        .find((el) => /tab mới|new tab/i.test(el.textContent || ''));
      item?.click();
      return Boolean(item);
    })()`);
    await sleep(400);
  }
  report.checks.newTabAction = menuOpen && await evalJs('window.__officeOpens.length > 0');
  report.newTabUrl = await evalJs('window.__officeOpens[0]?.url ?? null');

  report.result = report.checks.inPlace && report.checks.newTabAction && report.errors.length === 0 ? 'PASS' : 'FAIL';
  fs.writeFileSync(path.join(evidenceDir, 'office-filehub-inplace-report.json'), JSON.stringify(report, null, 2));
  console.log(JSON.stringify(report, null, 2));
  process.exitCode = report.result === 'PASS' ? 0 : 1;
} finally {
  socket.close();
  child.kill();
}
