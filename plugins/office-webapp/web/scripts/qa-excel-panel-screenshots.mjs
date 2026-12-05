/**
 * QA evidence capture: one screenshot per Excel side panel.
 * Loads sample.xlsx in headless Edge and clicks the real Ribbon triggers.
 *
 *   node plugins/office-webapp/web/scripts/qa-excel-panel-screenshots.mjs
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
fs.mkdirSync(evidenceDir, { recursive: true });

const edge = 'C:\\Program Files (x86)\\Microsoft\\Edge\\Application\\msedge.exe';
const userData = path.join(process.env.TEMP ?? '.', `edge-excel-panel-shots-${Date.now()}`);
const mimeTypes = {
  '.html': 'text/html; charset=utf-8', '.js': 'text/javascript; charset=utf-8',
  '.css': 'text/css; charset=utf-8', '.json': 'application/json; charset=utf-8',
  '.svg': 'image/svg+xml', '.png': 'image/png', '.woff2': 'font/woff2',
  '.xlsx': 'application/vnd.openxmlformats-officedocument.spreadsheetml.sheet',
};

function startStaticServer() {
  return new Promise((resolve) => {
    const server = http.createServer((req, res) => {
      const reqPath = decodeURIComponent((req.url || '/').split('?')[0]);
      const rel = reqPath === '/' ? 'index.html' : reqPath.replace(/^\/+/, '');
      const base = rel.startsWith('samples/') ? samplesDir : resourcesDir;
      const inner = rel.startsWith('samples/') ? rel.slice('samples/'.length) : rel;
      let full = path.join(base, inner);
      if (!full.startsWith(base) || !fs.existsSync(full) || fs.statSync(full).isDirectory()) {
        full = path.join(resourcesDir, 'index.html');
      }
      const ext = path.extname(full).toLowerCase();
      res.writeHead(200, { 'Content-Type': mimeTypes[ext] || 'application/octet-stream', 'Cache-Control': 'no-store' });
      fs.createReadStream(full).pipe(res);
    });
    server.listen(0, '127.0.0.1', () => resolve({ server, url: `http://127.0.0.1:${server.address().port}/index.html` }));
  });
}

const getFreePort = () => new Promise((resolve, reject) => {
  const srv = net.createServer();
  srv.listen(0, '127.0.0.1', () => {
    const port = srv.address().port;
    srv.close(() => resolve(port));
  });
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
    if (msg.error) reject(new Error(msg.error.message));
    else resolve(msg.result);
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

await send('Page.enable');
await send('Runtime.enable');
await send('Emulation.setDeviceMetricsOverride', { width: 1440, height: 900, deviceScaleFactor: 1, mobile: false });
await send('Page.navigate', { url });
await sleep(1800);

await evaluate(`(async () => {
  const wait = (ms) => new Promise((r) => setTimeout(r, ms));
  const res = await fetch('/samples/sample.xlsx');
  const buf = await res.arrayBuffer();
  const dt = new DataTransfer();
  dt.items.add(new File([buf], 'sample.xlsx'));
  document.querySelector('.op-start')?.dispatchEvent(new DragEvent('drop', { dataTransfer: dt, bubbles: true, cancelable: true }));
  for (let i = 0; i < 120; i++) {
    if (document.querySelector('.op-excel-stage')) break;
    await wait(200);
  }
  await wait(800);
  return true;
})()`);

const clickTab = (label) => evaluate(`(() => {
  const tab = [...document.querySelectorAll('.op-tab')].find((el) => el.textContent.trim() === ${JSON.stringify(label)});
  tab?.click();
  return Boolean(tab);
})()`);
const clickButton = (selector, index = 0) => evaluate(`(() => {
  const nodes = [...document.querySelectorAll(${JSON.stringify(selector)})];
  nodes[${index}]?.click();
  return nodes.length;
})()`);
const clickText = (text) => evaluate(`(() => {
  const node = [...document.querySelectorAll('.op-rb, .op-excel-ribbon .op-rb')]
    .find((el) => ((el.textContent || '') + ' ' + (el.title || '')).includes(${JSON.stringify(text)}));
  node?.click();
  return Boolean(node);
})()`);
const closePanels = () => evaluate(`(() => {
  document.dispatchEvent(new KeyboardEvent('keydown', { key: 'Escape', bubbles: true, cancelable: true }));
  return true;
})()`);

const captured = [];
const cases = [
  { name: 'format', open: async () => { await clickTab('Trang chủ'); await clickButton('[data-id="excelFormat"]'); } },
  { name: 'data', open: async () => { await clickTab('Trang chủ'); await clickButton('[data-id="excelFind"]'); } },
  { name: 'cf', open: async () => { await clickTab('Trang chủ'); await clickButton('[data-id="excelCf"]'); } },
  { name: 'table', open: async () => { await clickTab('Chèn'); await clickButton('.op-rb-group[data-group="tables"] .op-rb', 1); } },
  { name: 'pivot', open: async () => { await clickTab('Chèn'); await clickButton('.op-rb-group[data-group="tables"] .op-rb', 0); } },
  { name: 'chart', open: async () => { await clickTab('Chèn'); await clickButton('.op-rb-group[data-group="illustrations"] .op-rb', 0); } },
  { name: 'dv', open: async () => { await clickTab('Dữ liệu'); await clickButton('.op-rb-group[data-group="dataTools"] .op-rb', 0); } },
  { name: 'comments', open: async () => { await clickButton('[data-id="toggleExcelComments"]'); } },
  { name: 'stats', open: async () => { await clickButton('.op-excel-stats-btn'); } },
  { name: 'review-spelling', open: async () => { await clickTab('Xem lại'); await clickButton('.op-rb-group[data-group="proofing"] .op-rb', 0); } },
  { name: 'review-a11y', open: async () => { await clickTab('Xem lại'); await clickButton('.op-rb-group[data-group="proofing"] .op-rb', 1); } },
  { name: 'review-perf', open: async () => { await clickTab('Xem lại'); await clickButton('.op-rb-group[data-group="proofing"] .op-rb', 2); } },
  { name: 'protect', open: async () => { await clickTab('Xem lại'); await clickButton('.op-rb-group[data-group="protect"] .op-rb', 0); } },
  { name: 'nav', open: async () => { await clickTab('Xem'); await clickButton('.op-rb-group[data-group="window"] .op-rb', 1); } },
  { name: 'immersive', open: async () => { await clickTab('Xem'); await clickText('Trình đọc'); } },
  { name: 'eval', open: async () => { await clickTab('Công thức'); await clickText('Đánh giá công thức'); } },
  { name: 'watch', open: async () => { await clickTab('Công thức'); await clickText('Cửa sổ theo dõi'); } },
];

for (const item of cases) {
  await closePanels();
  await sleep(250);
  await item.open();
  await sleep(450);
  const visible = await evaluate(`(() => [...document.querySelectorAll('.op-excel-panes > div, .op-info-drawer, .op-erp-drawer')].some((el) => { const r = el.getBoundingClientRect(); return r.width > 0 && r.height > 0; }))()`);
  const file = visible ? `screen-excel-panel-${item.name}.png` : null;
  if (file) await snap(file);
  captured.push({ name: item.name, file, rendered: visible });
}

await closePanels();
await snap('screen-excel-start-1440.png');
fs.writeFileSync(path.join(evidenceDir, 'excel-panel-screenshots.json'), JSON.stringify({
  generatedAt: new Date().toISOString(),
  viewport: '1440x900',
  captured,
}, null, 2) + '\n');
console.log(`captured ${captured.filter((c) => c.rendered).length}/${captured.length} panels`);
for (const c of captured.filter((x) => !x.rendered)) console.log(`NOT RENDERED ${c.name}`);

socket.close();
child.kill();
server.close();
process.exit(0);
