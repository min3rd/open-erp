/**
 * QA evidence capture: every visible Ribbon popover trigger in Word and Excel.
 * Full-page screenshots are saved as screen-{app}-popover-{tab}-{id}.png.
 *
 *   node plugins/office-webapp/web/scripts/qa-popover-screenshots.mjs
 */
import { spawn } from 'node:child_process';
import fs from 'node:fs';
import http from 'node:http';
import net from 'node:net';
import path from 'node:path';

const here = path.dirname(new URL(import.meta.url).pathname.replace(/^\/([A-Za-z]:)/, '$1'));
const repoRoot = path.resolve(here, '../../../..');
const resourcesDir = path.resolve(repoRoot, 'plugins/office-webapp/src/main/resources/META-INF/resources');
const samplesDir = path.resolve(repoRoot, 'plugins/office-webapp/web/samples');
const evidenceDir = path.resolve(repoRoot, 'docs/sprints/sprint_12_office_webapp/08_testing/evidence');
const edge = 'C:\\Program Files (x86)\\Microsoft\\Edge\\Application\\msedge.exe';
const userData = path.join(process.env.TEMP ?? '.', `edge-popover-shots-${Date.now()}`);
const mimeTypes = {
  '.html': 'text/html; charset=utf-8', '.js': 'text/javascript; charset=utf-8',
  '.css': 'text/css; charset=utf-8', '.json': 'application/json; charset=utf-8',
  '.svg': 'image/svg+xml', '.png': 'image/png', '.woff2': 'font/woff2',
  '.docx': 'application/vnd.openxmlformats-officedocument.wordprocessingml.document',
  '.xlsx': 'application/vnd.openxmlformats-officedocument.spreadsheetml.sheet',
};

const startStaticServer = () => new Promise((resolve) => {
  const server = http.createServer((req, res) => {
    const reqPath = decodeURIComponent((req.url || '/').split('?')[0]);
    const rel = reqPath === '/' ? 'index.html' : reqPath.replace(/^\/+/, '');
    const base = rel.startsWith('samples/') ? samplesDir : resourcesDir;
    const inner = rel.startsWith('samples/') ? rel.slice('samples/'.length) : rel;
    let full = path.join(base, inner);
    if (!full.startsWith(base) || !fs.existsSync(full) || fs.statSync(full).isDirectory()) full = path.join(resourcesDir, 'index.html');
    res.writeHead(200, { 'Content-Type': mimeTypes[path.extname(full).toLowerCase()] || 'application/octet-stream', 'Cache-Control': 'no-store' });
    fs.createReadStream(full).pipe(res);
  });
  server.listen(0, '127.0.0.1', () => resolve({ server, url: `http://127.0.0.1:${server.address().port}/index.html` }));
});

const getFreePort = () => new Promise((resolve, reject) => {
  const srv = net.createServer();
  srv.listen(0, '127.0.0.1', () => { const port = srv.address().port; srv.close(() => resolve(port)); });
  srv.on('error', reject);
});

const sleep = (ms) => new Promise((r) => setTimeout(r, ms));
const { server, url } = await startStaticServer();
const cdpPort = await getFreePort();
const child = spawn(edge, [
  '--headless=new', '--disable-gpu', '--hide-scrollbars', '--no-first-run', '--disable-extensions',
  '--no-default-browser-check', '--disable-features=msEdgeFirstRunExperience',
  `--remote-debugging-port=${cdpPort}`, '--user-data-dir=' + userData, '--window-size=1440,900', 'about:blank',
], { stdio: 'ignore' });

async function waitForPageTarget() {
  for (let i = 0; i < 60; i++) {
    try {
      const list = await (await fetch(`http://127.0.0.1:${cdpPort}/json/list`)).json();
      const page = list.find((t) => t.type === 'page' && t.webSocketDebuggerUrl);
      if (page) return page;
    } catch { /* wait */ }
    await sleep(300);
  }
  throw new Error('EDGE_CDP_NOT_READY');
}

const target = await waitForPageTarget();
const socket = new WebSocket(target.webSocketDebuggerUrl);
let seq = 0;
const pending = new Map();
socket.addEventListener('message', (event) => {
  const msg = JSON.parse(event.data);
  if (msg.id && pending.has(msg.id)) {
    const { resolve, reject } = pending.get(msg.id);
    pending.delete(msg.id);
    if (msg.error) reject(new Error(msg.error.message)); else resolve(msg.result);
  }
});
await new Promise((resolve, reject) => { socket.addEventListener('open', resolve); socket.addEventListener('error', reject); });
const send = (method, params = {}) => new Promise((resolve, reject) => {
  const id = ++seq;
  pending.set(id, { resolve, reject });
  socket.send(JSON.stringify({ id, method, params }));
});
const evaluate = async (expression) => {
  const res = await send('Runtime.evaluate', { expression, awaitPromise: true, returnByValue: true });
  if (res.exceptionDetails) throw new Error(res.exceptionDetails.exception?.description || res.exceptionDetails.text || 'EVAL_ERROR');
  return res.result?.value;
};
const snap = async (name) => {
  const { data } = await send('Page.captureScreenshot', { format: 'png' });
  fs.writeFileSync(path.join(evidenceDir, name), Buffer.from(data, 'base64'));
};
const loadDoc = async (fileName, marker) => {
  await send('Page.navigate', { url });
  await sleep(1500);
  await evaluate(`(async () => {
    const wait = (ms) => new Promise((r) => setTimeout(r, ms));
    const res = await fetch('/samples/${fileName}');
    const buf = await res.arrayBuffer();
    const dt = new DataTransfer();
    dt.items.add(new File([buf], ${JSON.stringify(fileName)}));
    document.querySelector('.op-start')?.dispatchEvent(new DragEvent('drop', { dataTransfer: dt, bubbles: true, cancelable: true }));
    for (let i = 0; i < 150; i++) { if (document.querySelector('${marker}')) break; await wait(200); }
    await wait(600);
    return true;
  })()`);
};

const captureApp = async (app, fileName, marker, tabs, slugPrefix) => {
  await loadDoc(fileName, marker);
  const captured = [];
  for (const [tabIndex, [tabLabel, tabSlug]] of tabs.entries()) {
    await evaluate(`(() => { const t = [...document.querySelectorAll('.op-tab')].find((el) => el.textContent.trim() === ${JSON.stringify(tabLabel)}); t?.click(); return Boolean(t); })()`);
    await sleep(350);
    const triggers = await evaluate(`(() => [...document.querySelectorAll('.op-ribbon .op-rb-pop-trigger, .op-ribbon .op-rb-combo-btn, .op-ribbon .op-rb-drop')]
      .map((el, i) => ({ i, id: el.getAttribute('data-id') || el.getAttribute('aria-label') || el.getAttribute('title') || '', title: el.getAttribute('title') || el.textContent.trim().slice(0, 30), visible: (() => { const r = el.getBoundingClientRect(); return r.width > 0 && r.height > 0; })() }))
      .filter((x) => x.visible))()`);
    for (const trigger of triggers) {
      const opened = await evaluate(`(async () => {
        const wait = (ms) => new Promise((r) => setTimeout(r, ms));
        const nodes = [...document.querySelectorAll('.op-ribbon .op-rb-pop-trigger, .op-ribbon .op-rb-combo-btn, .op-ribbon .op-rb-drop')];
        const el = nodes[${trigger.i}];
        if (!el) return false;
        el.click();
        await wait(260);
        return Boolean(document.querySelector('.op-popover'));
      })()`);
      if (!opened) continue;
      const slug = String(trigger.id || trigger.title || 'item').toLowerCase().replace(/[^a-z0-9._-]+/g, '-').replace(/^-|-$/g, '').slice(0, 40) || `item-${trigger.i}`;
      const file = `screen-${app}-popover-${tabSlug}-${slug}.png`;
      await snap(file);
      captured.push({ app, tab: tabLabel, id: trigger.id, title: trigger.title, file });
      await evaluate(`(() => { document.dispatchEvent(new KeyboardEvent('keydown', { key: 'Escape', bubbles: true, cancelable: true })); document.body.click(); return true; })()`);
      await sleep(180);
    }
  }
  return captured;
};

await send('Page.enable');
await send('Runtime.enable');
await send('Emulation.setDeviceMetricsOverride', { width: 1440, height: 900, deviceScaleFactor: 1, mobile: false });

const wordTabs = [['Trang chủ','home'],['Chèn','insert'],['Vẽ','draw'],['Thiết kế','design'],['Bố cục','layout'],['Tham chiếu','references'],['Thư tín','mailings'],['Xem lại','review'],['Xem','view'],['Trợ giúp','help']];
const excelTabs = [['Trang chủ','home'],['Chèn','insert'],['Vẽ','draw'],['Bố cục trang','page-layout'],['Công thức','formulas'],['Dữ liệu','data'],['Xem lại','review'],['Xem','view'],['Trợ giúp','help']];

const wordCaptured = await captureApp('word', 'sample.docx', '.op-word-stage', wordTabs, 'word');
const excelCaptured = await captureApp('excel', 'sample.xlsx', '.op-excel-stage', excelTabs, 'excel');

fs.writeFileSync(path.join(evidenceDir, 'popover-screenshots.json'), JSON.stringify({
  generatedAt: new Date().toISOString(), viewport: '1440x900', word: wordCaptured, excel: excelCaptured,
}, null, 2) + '\n');
console.log(`captured word=${wordCaptured.length} excel=${excelCaptured.length}`);

socket.close();
child.kill();
server.close();
process.exit(0);
