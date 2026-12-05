/**
 * QA evidence capture: one screenshot per URL-addressable Word side panel.
 * Opens the shipped bundle in headless Edge, loads sample.docx, then uses the
 * shell's own ?drawer= state to capture every panel in word-panels.ts.
 *
 *   node plugins/office-webapp/web/scripts/qa-word-panel-screenshots.mjs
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
const panelSource = path.resolve(repoRoot, 'plugins/office-webapp/web/src/app/core/office/word-panels.ts');
fs.mkdirSync(evidenceDir, { recursive: true });

const edge = 'C:\\Program Files (x86)\\Microsoft\\Edge\\Application\\msedge.exe';
const userData = path.join(process.env.TEMP ?? '.', `edge-word-panel-shots-${Date.now()}`);
const mimeTypes = {
  '.html': 'text/html; charset=utf-8', '.js': 'text/javascript; charset=utf-8',
  '.css': 'text/css; charset=utf-8', '.json': 'application/json; charset=utf-8',
  '.svg': 'image/svg+xml', '.png': 'image/png', '.woff2': 'font/woff2',
  '.docx': 'application/vnd.openxmlformats-officedocument.wordprocessingml.document',
};

function readPanelRegistry() {
  const text = fs.readFileSync(panelSource, 'utf8');
  const defaultWidth = Number(/WORD_PANEL_WIDTH\s*=\s*(\d+)/.exec(text)?.[1] ?? 344);
  const panels = [];
  for (const match of text.matchAll(/\{\s*id:\s*'([^']+)',\s*width:\s*(WORD_PANEL_WIDTH|\d+),\s*(?:inset:\s*(\d+),\s*)?url:\s*(true|false)\s*\}/g)) {
    panels.push({ id: match[1], width: match[2] === 'WORD_PANEL_WIDTH' ? defaultWidth : Number(match[2]), url: match[4] === 'true' });
  }
  return panels;
}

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
const panels = readPanelRegistry();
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

const helpers = `
  window.__qa = {
    openDrawer(id) {
      history.replaceState(history.state, '', '/?ribbon=classic' + (id ? '&drawer=' + id : ''));
      window.dispatchEvent(new PopStateEvent('popstate'));
    },
    hasPanel() {
      return [...document.querySelectorAll('aside.op-comments-panel, .op-erp-drawer, .op-info-drawer')]
        .some((el) => { const r = el.getBoundingClientRect(); return r.width > 0 && r.height > 0; });
    },
  };
  true;
`;

await evaluate(`(async () => {
  const wait = (ms) => new Promise((r) => setTimeout(r, ms));
  const res = await fetch('/samples/sample.docx');
  const buf = await res.arrayBuffer();
  const dt = new DataTransfer();
  dt.items.add(new File([buf], 'sample.docx'));
  document.querySelector('.op-start')?.dispatchEvent(new DragEvent('drop', { dataTransfer: dt, bubbles: true, cancelable: true }));
  for (let i = 0; i < 120; i++) {
    if (document.querySelector('.op-word-stage')?.getAttribute('data-settled') === 'true') break;
    await wait(200);
  }
  await wait(500);
  return true;
})()`);
await evaluate(helpers);

const captured = [];
for (const panel of panels.filter((p) => p.url)) {
  await evaluate(`window.__qa.openDrawer(${JSON.stringify(panel.id)}); true`);
  await sleep(420);
  const rendered = await evaluate('window.__qa.hasPanel()');
  if (!rendered) {
    captured.push({ id: panel.id, file: null, rendered: false });
    continue;
  }
  const file = `screen-word-panel-${panel.id}.png`;
  await snap(file);
  captured.push({ id: panel.id, file, rendered: true });
}
await evaluate(`window.__qa.openDrawer(null); true`);
await snap('screen-word-start-1440.png');

fs.writeFileSync(path.join(evidenceDir, 'word-panel-screenshots.json'), JSON.stringify({
  generatedAt: new Date().toISOString(),
  viewport: '1440x900',
  captured,
}, null, 2) + '\n');
console.log(`captured ${captured.filter((c) => c.rendered).length}/${captured.length} panels`);
for (const c of captured.filter((x) => !x.rendered)) console.log(`NOT RENDERED ${c.id}`);

socket.close();
child.kill();
server.close();
process.exit(0);
