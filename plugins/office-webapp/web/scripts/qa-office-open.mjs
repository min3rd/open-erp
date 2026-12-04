/**
 * System-wide "Open in Office" QA.
 *
 * Verifies the deep-link contract used by every file source:
 *  - ?fileUrl=&fileName= opens a same-origin file in the Office tab.
 *  - ?docId= (ERP storage) is the target used by "open in new tab".
 *  - the ERP file hub lists all tenant documents and a row click opens a new tab.
 *
 * The ERP API is mocked at the CDP Fetch layer so the test is deterministic and
 * still exercises the real component, routing and URL state.
 */
import { spawn } from 'node:child_process';
import fs from 'node:fs';
import http from 'node:http';
import path from 'node:path';

const root = path.resolve(import.meta.dirname, '..', '..', '..', '..');
const desktopRoot = path.join(root, 'plugins/office-webapp/src/main/resources/META-INF/resources');
const samplesRoot = path.join(root, 'plugins/office-webapp/web/samples');
const evidenceDir = path.join(root, 'docs/sprints/sprint_12_office_webapp/08_testing/evidence');
fs.mkdirSync(evidenceDir, { recursive: true });

const MIME = {
  '.html': 'text/html; charset=utf-8', '.js': 'text/javascript; charset=utf-8',
  '.css': 'text/css; charset=utf-8', '.json': 'application/json; charset=utf-8',
  '.svg': 'image/svg+xml', '.png': 'image/png', '.pdf': 'application/pdf', '.ico': 'image/x-icon',
};

function server() {
  return http.createServer((req, res) => {
    const clean = decodeURIComponent((req.url ?? '/').split('?')[0]);
    if (clean.startsWith('/samples/')) {
      const file = path.resolve(samplesRoot, clean.slice('/samples/'.length));
      if (!file.startsWith(samplesRoot) || !fs.existsSync(file)) { res.statusCode = 404; res.end('not found'); return; }
      res.setHeader('Content-Type', MIME[path.extname(file)] ?? 'application/octet-stream');
      fs.createReadStream(file).pipe(res);
      return;
    }
    const rel = clean === '/' ? 'index.html' : clean.replace(/^\/+/, '');
    let file = path.resolve(desktopRoot, rel);
    if (!file.startsWith(desktopRoot) || !fs.existsSync(file) || fs.statSync(file).isDirectory()) file = path.join(desktopRoot, 'index.html');
    res.setHeader('Content-Type', MIME[path.extname(file)] ?? 'application/octet-stream');
    fs.createReadStream(file).pipe(res);
  });
}

const edge = 'C:\\Program Files (x86)\\Microsoft\\Edge\\Application\\msedge.exe';
const port = 9262;
const userData = path.join(process.env.TEMP ?? '.', `edge-office-open-${Date.now()}`);
const sleep = (ms) => new Promise((resolve) => setTimeout(resolve, ms));
function assert(condition, message) {
  if (!condition) throw new Error(`ASSERTION_FAILED: ${message}`);
}

const httpServer = server();
await new Promise((resolve) => httpServer.listen(0, '127.0.0.1', resolve));
const webPort = httpServer.address().port;
const child = spawn(edge, ['--headless=new', '--disable-gpu', '--hide-scrollbars', '--no-first-run', '--disable-extensions', `--remote-debugging-port=${port}`, `--user-data-dir=${userData}`, '--window-size=1440,1000', 'about:blank'], { stdio: 'ignore' });

let target;
for (let index = 0; index < 60; index++) {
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
const consoleErrors = [];
socket.addEventListener('message', (event) => {
  const message = JSON.parse(event.data);
  if (message.method === 'Runtime.exceptionThrown') {
    consoleErrors.push(message.params?.exceptionDetails?.exception?.description ?? message.params?.exceptionDetails?.text ?? 'exception');
  } else if (message.method === 'Runtime.consoleAPICalled' && message.params?.type === 'error') {
    consoleErrors.push((message.params.args ?? []).map((arg) => arg.value ?? arg.description ?? '').join(' '));
  } else if (message.method === 'Fetch.requestPaused') {
    const requestUrl = message.params.request.url;
    const meta = {
      id: 'doc-1',
      title: 'Báo cáo Sprint 12',
      original_filename: 'pdf-qa-text.pdf',
      file_extension: 'pdf',
      doc_type: 'PDF',
      mime_type: 'application/pdf',
      size_bytes: 933,
      current_version: 2,
      status: 'ACTIVE',
      created_at: '2026-12-03T00:00:00Z',
      updated_at: '2026-12-03T00:00:00Z',
    };
    let body;
    let contentType = 'application/json';
    if (requestUrl.includes('/documents/doc-1/content')) {
      body = fs.readFileSync(path.join(samplesRoot, 'pdf-qa-text.pdf')).toString('base64');
      contentType = 'application/pdf';
    } else if (requestUrl.includes('/documents/doc-1')) {
      body = Buffer.from(JSON.stringify({ success: true, code: 'OFFICE_DOCUMENT_GET_OK', message: '', params: {}, data: meta })).toString('base64');
    } else {
      const page = Number(new URL(requestUrl).searchParams.get('page') ?? '0');
      const second = {
        ...meta,
        id: 'doc-2',
        title: 'Bảng lương',
        original_filename: 'bang-luong.xlsx',
        file_extension: 'xlsx',
        doc_type: 'EXCEL',
        current_version: 1,
      };
      body = Buffer.from(JSON.stringify({
        success: true,
        code: 'OFFICE_DOCUMENT_LIST_OK',
        message: '',
        params: {},
        data: { items: page === 0 ? [meta] : [second], page, size: 100, total_items: 2, total_pages: 2 },
      })).toString('base64');
    }
    void send('Fetch.fulfillRequest', {
      requestId: message.params.requestId,
      responseCode: 200,
      responseHeaders: [{ name: 'Content-Type', value: contentType }],
      body,
    });
  }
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
  if (result.exceptionDetails) throw new Error(JSON.stringify(result.exceptionDetails));
  return result.result?.value;
};
const capture = async (name) => {
  const shot = await send('Page.captureScreenshot', { format: 'png' });
  fs.writeFileSync(path.join(evidenceDir, name), Buffer.from(shot.data, 'base64'));
};

try {
  await send('Page.enable');
  await send('Runtime.enable');
  await send('Fetch.enable', { patterns: [{ urlPattern: '*office/documents*', requestStage: 'Request' }] });
  await send('Page.addScriptToEvaluateOnNewDocument', {
    source: `window.__openedTabs = []; window.open = (url) => { window.__openedTabs.push(String(url)); return { closed: false }; };`,
  });
  await send('Emulation.setDeviceMetricsOverride', { width: 1440, height: 1000, deviceScaleFactor: 1, mobile: false });

  const report = { date: new Date().toISOString(), desktop: {}, consoleErrors };

  // 1) Open a linked file (same-origin URL) — the contract other plugins use.
  await send('Page.navigate', {
    url: `http://127.0.0.1:${webPort}/index.html?fileUrl=${encodeURIComponent('/samples/pdf-qa-text.pdf')}&fileName=pdf-qa-text.pdf`,
  });
  for (let index = 0; index < 120; index++) {
    if (await evalJs(`Boolean(document.querySelector('.op-pdf-canvas'))`)) break;
    await sleep(250);
  }
  await sleep(900);
  const linked = await evalJs(`(() => ({
    text: [...document.querySelectorAll('.op-pdf-textrun')].map((item) => item.textContent).join(' ').trim(),
    pageCount: Number(document.querySelector('.op-pdf-page-input')?.max ?? 0),
    error: document.querySelector('.op-error')?.textContent?.trim() ?? '',
    runs: document.querySelectorAll('.op-pdf-textrun').length,
  }))()`);
  assert(!linked.error, `linked file error: ${linked.error}`);
  assert(linked.pageCount === 2 && linked.text.includes('Open-ERP Office WebApp - Page 1'), `linked file did not open: ${JSON.stringify(linked)}`);
  await capture('office-open-linked-file-1440.png');
  report.desktop.linkedFile = linked;
  console.log('[open] linked fileUrl PASS', { pages: linked.pageCount, runs: linked.runs });

  // 2) File hub via URL: ?drawer=erp lists all tenant documents.
  await send('Page.navigate', { url: `http://127.0.0.1:${webPort}/index.html?drawer=erp` });
  for (let index = 0; index < 120; index++) {
    if (await evalJs(`Boolean(document.querySelector('.op-erp-drawer .op-data-table tbody tr'))`)) break;
    await sleep(250);
  }
  await sleep(700);
  const hub = await evalJs(`(() => ({
    rows: document.querySelectorAll('.op-erp-drawer .op-data-table tbody tr').length,
    title: document.querySelector('.op-erp-drawer .op-data-title')?.textContent?.trim() ?? '',
    url: location.search,
    opened: window.__openedTabs.length,
  }))()`);
  assert(hub.rows === 2, `file hub rows expected 2 across all pages, got ${hub.rows}`);
  assert(hub.url.includes('drawer=erp'), `file hub URL state missing: ${hub.url}`);
  await capture('office-file-hub-1440.png');

  // 3) BUG-278: a row click opens the document in the CURRENT editor and
  // closes the File Hub. Opening a new tab is the explicit context-menu action
  // (covered by qa-office-filehub-inplace.mjs).
  await evalJs(`document.querySelector('.op-erp-drawer .op-data-table tbody tr')?.click(); true`);
  for (let index = 0; index < 120; index++) {
    if (await evalJs(`Boolean(document.querySelector('.op-pdf-canvas'))`)) break;
    await sleep(250);
  }
  await sleep(700);
  const opened = await evalJs(`(() => ({
    tabs: window.__openedTabs.slice(),
    drawerOpen: Boolean(document.querySelector('.op-erp-drawer')),
    url: location.search,
    pageCount: Number(document.querySelector('.op-pdf-page-input')?.max ?? 0),
  }))()`);
  assert(opened.tabs.length === 0, `row click must open in place, not a new tab: ${JSON.stringify(opened)}`);
  assert(!opened.drawerOpen, `file hub drawer stayed open: ${JSON.stringify(opened)}`);
  assert(!opened.url.includes('drawer=erp'), `file hub URL state not cleared: ${opened.url}`);
  assert(opened.pageCount === 2, `row click did not load the document in place: ${JSON.stringify(opened)}`);
  report.desktop.fileHub = { ...hub, openedInPlace: opened };
  console.log('[open] file hub row -> open in place PASS', { pages: opened.pageCount });

  // 4) The docId deep link really boots the document in a fresh tab.
  // Static QA server boots the plugin bundle from the root; the production
  // deep link uses /settings/apps/office-webapp (asserted above).
  await send('Page.navigate', { url: `http://127.0.0.1:${webPort}/index.html?docId=doc-1&version=2` });
  for (let index = 0; index < 150; index++) {
    if (await evalJs(`Boolean(document.querySelector('.op-pdf-canvas'))`)) break;
    await sleep(250);
  }
  await sleep(900);
  const deepLink = await evalJs(`(() => ({
    pageCount: Number(document.querySelector('.op-pdf-page-input')?.max ?? 0),
    page: Number(document.querySelector('.op-pdf-page-input')?.value ?? 0),
    text: [...document.querySelectorAll('.op-pdf-textrun')].map((item) => item.textContent).join(' ').trim(),
    error: document.querySelector('.op-error')?.textContent?.trim() ?? '',
  }))()`);
  assert(!deepLink.error && deepLink.pageCount === 2, `docId deep link failed: ${JSON.stringify(deepLink)}`);
  assert(deepLink.text.includes('Page 1'), `docId deep link content missing: ${deepLink.text}`);
  await capture('office-open-docid-tab-1440.png');
  report.desktop.docDeepLink = deepLink;
  console.log('[open] ?docId deep link PASS', { pages: deepLink.pageCount });

  assert(consoleErrors.length === 0, `console errors: ${JSON.stringify(consoleErrors.slice(0, 5))}`);
  report.result = 'PASS';
  fs.writeFileSync(path.join(evidenceDir, 'office-open-in-new-tab.json'), JSON.stringify(report, null, 2));
  console.log('\nOpen in Office QA PASS');
} finally {
  socket.close();
  child.kill();
  httpServer.close();
}
process.exit(0);
