/**
 * QA evidence capture for Word's four context-only panels that are not
 * addressable through ?drawer=: insertTable, splitCells, formatPicture, arrange.
 *
 *   node plugins/office-webapp/web/scripts/qa-word-context-panel-screenshots.mjs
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
const userData = path.join(process.env.TEMP ?? '.', `edge-word-context-shots-${Date.now()}`);
const mimeTypes = {
  '.html': 'text/html; charset=utf-8', '.js': 'text/javascript; charset=utf-8',
  '.css': 'text/css; charset=utf-8', '.json': 'application/json; charset=utf-8',
  '.svg': 'image/svg+xml', '.png': 'image/png', '.woff2': 'font/woff2',
  '.docx': 'application/vnd.openxmlformats-officedocument.wordprocessingml.document',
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
  `--remote-debugging-port=${cdpPort}`, `--user-data-dir=${userData}`, '--window-size=1440,900', 'about:blank',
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
await new Promise((resolve, reject) => {
  socket.addEventListener('open', resolve);
  socket.addEventListener('error', reject);
});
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
const loadDoc = async (fileName) => {
  await send('Page.navigate', { url });
  await sleep(1600);
  await evaluate(`(async () => {
    const wait = (ms) => new Promise((r) => setTimeout(r, ms));
    const res = await fetch('/samples/${fileName}');
    const buf = await res.arrayBuffer();
    const dt = new DataTransfer();
    dt.items.add(new File([buf], ${JSON.stringify(fileName)}));
    document.querySelector('.op-start')?.dispatchEvent(new DragEvent('drop', { dataTransfer: dt, bubbles: true, cancelable: true }));
    for (let i = 0; i < 150; i++) {
      if (document.querySelector('.op-word-stage')?.getAttribute('data-settled') === 'true') break;
      await wait(200);
    }
    await wait(500);
    return true;
  })()`);
};
const click = (selector, index = 0) => evaluate(`(() => {
  const nodes = [...document.querySelectorAll(${JSON.stringify(selector)})];
  nodes[${index}]?.click();
  return nodes.length;
})()`);
const clickTab = (label) => evaluate(`(() => {
  const tab = [...document.querySelectorAll('.op-tab')].find((el) => el.textContent.trim() === ${JSON.stringify(label)});
  tab?.click();
  return Boolean(tab);
})()`);
const hasPanel = () => evaluate(`(() => [...document.querySelectorAll('aside.op-comments-panel')].some((el) => { const r = el.getBoundingClientRect(); return r.width > 0 && r.height > 0; }))()`);

await send('Page.enable');
await send('Runtime.enable');
await send('Emulation.setDeviceMetricsOverride', { width: 1440, height: 900, deviceScaleFactor: 1, mobile: false });

const captured = [];

// 1. Insert Table dialog: Insert tab -> Table grid -> "Custom insert" item.
await loadDoc('sample.docx');
await clickTab('Chèn');
await click('[data-id="table"]');
await sleep(250);
const popoverItems = await evaluate(`document.querySelectorAll('.op-popover .op-popover-item').length`);
await click('.op-popover .op-popover-item', Math.max(0, popoverItems - 1));
await sleep(400);
let visible = await hasPanel();
if (visible) await snap('screen-word-panel-insertTable.png');
captured.push({ id: 'insertTable', file: visible ? 'screen-word-panel-insertTable.png' : null, rendered: visible });

// 2. Split Cells dialog: click a table cell -> Table tab -> Split Cells.
await loadDoc('sample.docx');
const cellClicked = await evaluate(`(() => {
  const cell = document.querySelector('.op-word-page table.op-word-table td') || document.querySelector('.op-word-page table td');
  cell?.click();
  return Boolean(cell);
})()`);
await sleep(500);
await clickTab('Bảng');
await sleep(350);
const splitClicked = await click('[data-id="tableSplitCells"]');
await sleep(400);
visible = await hasPanel();
if (visible) await snap('screen-word-panel-splitCells.png');
captured.push({ id: 'splitCells', file: visible ? 'screen-word-panel-splitCells.png' : null, rendered: visible, cellClicked, splitClicked });

// 3 + 4. Picture context panels.
await loadDoc('qa-formats-real.docx');
const imageClicked = await evaluate(`(() => {
  const img = document.querySelector('.op-word-page img');
  img?.click();
  return { clicked: Boolean(img), src: img?.getAttribute('src')?.slice(0, 40) ?? null };
})()`);
await sleep(700);
const pictureTabState = await evaluate(`({ tabs: [...document.querySelectorAll('.op-tab')].map((el) => el.textContent.trim()), hasFormat: Boolean(document.querySelector('[data-id="formatPicture"]')), hasPosition: Boolean(document.querySelector('[data-id="position"]')) })`);
console.log('PICTURE_DEBUG', JSON.stringify({ imageClicked, pictureTabState }));
await clickTab('Ảnh');
await sleep(500);
await click('[data-id="formatPicture"]');
await sleep(400);
visible = await hasPanel();
if (visible) await snap('screen-word-panel-formatPicture.png');
captured.push({ id: 'formatPicture', file: visible ? 'screen-word-panel-formatPicture.png' : null, rendered: visible, imageClicked });

await evaluate(`document.dispatchEvent(new KeyboardEvent('keydown', { key: 'Escape', bubbles: true, cancelable: true })); true`);
await sleep(300);
await clickTab('Bố cục');
await sleep(350);
await evaluate(`document.querySelector('.op-word-page img')?.click(); true`);
await sleep(500);
const arrangeState = await evaluate(`({ hasPosition: Boolean(document.querySelector('[data-id="position"]')), tabs: [...document.querySelectorAll('.op-tab')].map((el) => el.textContent.trim()) })`);
console.log('ARRANGE_DEBUG', JSON.stringify(arrangeState));
if (arrangeState.hasPosition) {
  await click('[data-id="position"]');
} else {
  await evaluate(`(async () => {
    const wait = (ms) => new Promise((r) => setTimeout(r, ms));
    document.dispatchEvent(new KeyboardEvent('keydown', { key: 'q', altKey: true, bubbles: true, cancelable: true }));
    await wait(250);
    const input = document.querySelector('.op-command-search');
    if (!input) return false;
    const setter = Object.getOwnPropertyDescriptor(HTMLInputElement.prototype, 'value').set;
    setter.call(input, 'Vị trí');
    input.dispatchEvent(new Event('input', { bubbles: true }));
    await wait(300);
    const hit = [...document.querySelectorAll('.op-command-item')].find((el) => (el.textContent || '').includes('Vị trí'));
    hit?.click();
    return Boolean(hit);
  })()`);
}
await sleep(400);
visible = await hasPanel();
if (visible) await snap('screen-word-panel-arrange.png');
captured.push({ id: 'arrange', file: visible ? 'screen-word-panel-arrange.png' : null, rendered: visible });

fs.writeFileSync(path.join(evidenceDir, 'word-context-panel-screenshots.json'), JSON.stringify({
  generatedAt: new Date().toISOString(), viewport: '1440x900', captured,
}, null, 2) + '\n');
console.log(`captured ${captured.filter((c) => c.rendered).length}/${captured.length} context panels`);
for (const c of captured) console.log(`${c.id}: ${c.rendered ? c.file : 'NOT RENDERED'}`);

socket.close();
child.kill();
server.close();
process.exit(0);
