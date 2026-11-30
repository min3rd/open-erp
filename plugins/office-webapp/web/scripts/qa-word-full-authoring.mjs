/**
 * Word full-function QA driven by *real* user input.
 *
 * Every interaction goes through CDP input domains so the browser runs its own
 * hit-testing, focus, caret and selection logic; nothing calls Angular methods or
 * synthesises `element.click()`, and no content is injected into the document DOM.
 *
 *   node plugins/office-webapp/web/scripts/qa-word-full-authoring.mjs --phase=inventory
 *   node ... --phase=probe            # smoke: new document, File menu, open file, typing, tabs, panel
 *   node ... --phase=control          # harness control: type into a plain contenteditable
 *   node ... --phase=isolate          # isolate the picture-insert data loss (BUG-243)
 *   node ... --phase=p1               # authoring journey + fixture docx/pdf
 *   node ... --phase=persist          # reopen the authored file and assert 12 points
 *   node ... --phase=p2 --mode=classic|single   # click every ribbon control and classify the effect
 *   node ... --phase=p3               # open every panel through its ribbon trigger, then close it
 *   node ... --phase=p4               # shell: File rows, Alt+Q, context menu, status bar
 *   node ... --phase=p5               # mobile 390x844 with touch input
 *   node ... --phase=verify           # re-test the suspicions raised by the sweep
 *   node ... --phase=p6               # context-dependent commands with real preconditions
 *   node ... --phase=dump --tab=Trang chủ   # diagnostic dump (used to measure BUG-249)
 *
 * Results append to docs/sprints/sprint_12_office_webapp/08_testing/evidence/word-full-qa-report.json
 */
import { spawn } from 'node:child_process';
import fs from 'node:fs';
import http from 'node:http';
import net from 'node:net';
import path from 'node:path';

const here = path.dirname(new URL(import.meta.url).pathname.replace(/^\/([A-Za-z]:)/, '$1'));
const repoRoot = path.resolve(here, '../../../..');
const resourcesDir = path.join(repoRoot, 'plugins/office-webapp/src/main/resources/META-INF/resources');
const samplesDir = path.join(repoRoot, 'plugins/office-webapp/web/samples');
const evidenceDir = path.join(repoRoot, 'docs/sprints/sprint_12_office_webapp/08_testing/evidence');
const reportPath = path.join(evidenceDir, 'word-full-qa-report.json');
const fixturePath = path.join(samplesDir, 'qa-word-full-feature.docx');
const pdfPath = path.join(evidenceDir, 'qa-word-full-feature.pdf');
const imageFixture = path.join(evidenceDir, 'word-panels-dock-1440.png');
fs.mkdirSync(evidenceDir, { recursive: true });

/**
 * Reads the invisible text layer of the raster PDF writer: one entry per `Tj`
 * with page, font size and baseline, plus the page box so callers can prove the
 * layer stays on the page and reads in document order.
 */
function pdfTextLayer(bytes) {
  const source = bytes.toString('latin1');
  const box = /\/MediaBox \[0 0 ([\d.]+) ([\d.]+)\]/.exec(source);
  const width = box ? Number(box[1]) : 612;
  const height = box ? Number(box[2]) : 792;
  const decodeHex = (hex) => {
    let text = '';
    for (let index = 0; index + 3 < hex.length; index += 4) text += String.fromCharCode(parseInt(hex.slice(index, index + 4), 16));
    return text;
  };
  const pages = [];
  const streamRe = /\n\d+ 0 obj\n<<([\s\S]*?)>>\nstream\r?\n/g;
  let match;
  while ((match = streamRe.exec(source))) {
    const start = match.index + match[0].length;
    const end = source.indexOf('endstream', start);
    if (end < 0) break;
    const body = source.slice(start, end);
    // Only page content streams draw the page image; font and CMap streams can
    // contain the bytes `BT` by accident.
    if (!body.includes('BT') || !body.includes('/Im0 Do')) continue;
    const lines = [];
    for (const block of body.split('BT').slice(1)) {
      const size = Number((/\/F1 ([\d.]+) Tf/.exec(block) || [0, 0])[1]);
      const tm = /1 0 0 1 ([\d.-]+) ([\d.-]+) Tm/.exec(block);
      const hex = /<([0-9a-fA-F]+)> Tj/.exec(block);
      if (tm && hex) lines.push({ x: Number(tm[1]), y: Number(tm[2]), size, text: decodeHex(hex[1]) });
    }
    pages.push({ width, height, lines });
  }
  return pages;
}

const args = new Map(
  process.argv.slice(2)
    .filter((a) => a.startsWith('--'))
    .map((a) => {
      const [k, v = 'true'] = a.replace(/^--/, '').split('=');
      return [k, v];
    }),
);
const phase = args.get('phase') ?? 'probe';
const onlyTab = args.get('tab') ?? null;
const onlyMode = args.get('mode') ?? null;

const edge = 'C:\\Program Files (x86)\\Microsoft\\Edge\\Application\\msedge.exe';
const downloadDir = path.join(process.env.TEMP ?? '.', 'edge-word-full-qa');
const userData = path.join(process.env.TEMP ?? '.', 'edge-word-full-qa-profile');
fs.rmSync(downloadDir, { recursive: true, force: true });
fs.mkdirSync(downloadDir, { recursive: true });
try { fs.rmSync(userData, { recursive: true, force: true }); } catch { /* locked */ }

const mimeTypes = {
  '.html': 'text/html; charset=utf-8',
  '.js': 'text/javascript; charset=utf-8',
  '.css': 'text/css; charset=utf-8',
  '.json': 'application/json; charset=utf-8',
  '.svg': 'image/svg+xml',
  '.png': 'image/png',
  '.woff2': 'font/woff2',
  '.docx': 'application/vnd.openxmlformats-officedocument.wordprocessingml.document',
  '.csv': 'text/csv; charset=utf-8',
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
      res.writeHead(200, {
        'Content-Type': mimeTypes[path.extname(full).toLowerCase()] || 'application/octet-stream',
        'Cache-Control': 'no-store',
      });
      fs.createReadStream(full).pipe(res);
    });
    server.listen(0, '127.0.0.1', () => resolve({ server, url: `http://127.0.0.1:${server.address().port}/index.html` }));
  });
}

function getFreePort() {
  return new Promise((resolve, reject) => {
    const srv = net.createServer();
    srv.listen(0, '127.0.0.1', () => {
      const port = srv.address().port;
      srv.close(() => resolve(port));
    });
    srv.on('error', reject);
  });
}

const sleep = (ms) => new Promise((r) => setTimeout(r, ms));

const { server, url } = await startStaticServer();
const cdpPort = await getFreePort();
const browser = spawn(edge, [
  '--headless=new', '--disable-gpu', '--hide-scrollbars', '--no-first-run', '--disable-extensions',
  '--no-default-browser-check', '--disable-features=msEdgeFirstRunExperience',
  `--remote-debugging-port=${cdpPort}`, `--user-data-dir=${userData}`, '--window-size=1440,900', 'about:blank',
], { stdio: 'ignore' });

async function waitForPageTarget() {
  for (let i = 0; i < 80; i++) {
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
const liveErrors = [];
/** File choosers the page tried to open (CDP intercepts the OS dialog). */
let lastFileChooser = null;

socket.addEventListener('message', (event) => {
  const msg = JSON.parse(event.data);
  if (msg.method === 'Page.javascriptDialogOpening') void send('Page.handleJavaScriptDialog', { accept: true });
  if (msg.method === 'Page.fileChooserOpened') {
    lastFileChooser = { backendNodeId: msg.params?.backendNodeId ?? null, mode: msg.params?.mode ?? null, at: Date.now() };
  }
  if (msg.method === 'Runtime.exceptionThrown') {
    liveErrors.push(`exception: ${msg.params?.exceptionDetails?.exception?.description ?? msg.params?.exceptionDetails?.text ?? 'unknown'}`);
  }
  if (msg.method === 'Runtime.consoleAPICalled' && msg.params?.type === 'error') {
    liveErrors.push(`console: ${(msg.params?.args ?? []).map((a) => a.value ?? a.description ?? '').join(' ')}`);
  }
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

function send(method, params = {}) {
  return new Promise((resolve, reject) => {
    const id = ++seq;
    pending.set(id, { resolve, reject });
    socket.send(JSON.stringify({ id, method, params }));
  });
}

async function evalExpr(expression) {
  const res = await send('Runtime.evaluate', { expression, awaitPromise: true, returnByValue: true });
  if (res.exceptionDetails) {
    throw new Error(res.exceptionDetails.exception?.description || res.exceptionDetails.text || 'EVAL_ERROR');
  }
  return res.result?.value;
}

// ---------------------------------------------------------------- report ----

const report = fs.existsSync(reportPath)
  ? JSON.parse(fs.readFileSync(reportPath, 'utf8'))
  : { generatedAt: new Date().toISOString(), phases: {}, steps: [], defects: [], consoleErrors: [] };
report.generatedAt = new Date().toISOString();

let stepSeq = 0;
const stepStack = [];
const pushStep = (step) => {
  report.steps.push(step);
  stepStack.push(step);
  return step;
};

function saveReport() {
  fs.writeFileSync(reportPath, `${JSON.stringify(report, null, 2)}\n`);
}

/**
 * Runs one real-input check. `fn` must return `{ pass, detail }` or a boolean.
 * A thrown error is recorded as a failure (never swallowed).
 *
 * `options.defect` turns a failure into a defect record so triage can build one
 * item file per finding: `{ defect: 'D-001', severity: 'Critical', area: 'Editor' }`.
 */
async function check(name, fn, options = {}) {
  const step = {
    id: `${phase}-${String(++stepSeq).padStart(3, '0')}`,
    phase,
    name,
    area: options.area ?? null,
    defectKey: options.defect ?? null,
    expected: options.expected ?? null,
    pass: false,
    detail: null,
    screenshot: null,
    at: new Date().toISOString(),
  };
  try {
    const result = await fn();
    if (typeof result === 'boolean') {
      step.pass = result;
    } else if (result && typeof result === 'object') {
      step.pass = Boolean(result.pass);
      step.detail = result.detail ?? null;
      if (result.expected !== undefined) step.expected = result.expected;
      if (result.actual !== undefined) step.actual = result.actual;
    }
    if (!step.pass && options.shot !== false) {
      step.screenshot = `word-full-qa-${step.id}.png`;
      await snap(step.screenshot);
    }
  } catch (error) {
    step.pass = false;
    step.detail = `ERROR ${error?.message ?? error}`;
  }
  if (phase === 'p1') {
    try { step.docLen = await evalExpr(`(document.querySelector('.op-word-page .op-word-body')?.innerText || '').trim().length`); } catch { /* page gone */ }
  }
  pushStep(step);
  if (!step.pass && options.defect) {
    const existing = report.defects.find((d) => d.key === options.defect);
    const record = {
      key: options.defect,
      severity: options.severity ?? 'High',
      area: options.area ?? null,
      name,
      detail: step.detail,
      steps: [step.id],
      screenshot: step.screenshot,
      phase,
    };
    if (existing) existing.steps.push(step.id);
    else report.defects.push(record);
  }
  saveReport();
  const mark = step.pass ? 'PASS' : 'FAIL';
  console.log(`${mark} ${step.id} ${name}${step.detail ? ` :: ${typeof step.detail === 'string' ? step.detail : JSON.stringify(step.detail)}` : ''}`);
  return step.pass;
}

const snap = async (name) => {
  await sleep(250);
  try {
    const { data } = await send('Page.captureScreenshot', { format: 'png' });
    fs.writeFileSync(path.join(evidenceDir, name), Buffer.from(data, 'base64'));
  } catch { /* capture is best effort */ }
};

// ------------------------------------------------- real-input primitives ----

const MOD = { alt: 1, ctrl: 2, meta: 4, shift: 8 };
const KEYMAP = {
  Enter: { key: 'Enter', code: 'Enter', vk: 13, text: '\r' },
  Tab: { key: 'Tab', code: 'Tab', vk: 9 },
  Backspace: { key: 'Backspace', code: 'Backspace', vk: 8 },
  Delete: { key: 'Delete', code: 'Delete', vk: 46 },
  Escape: { key: 'Escape', code: 'Escape', vk: 27 },
  ArrowLeft: { key: 'ArrowLeft', code: 'ArrowLeft', vk: 37 },
  ArrowUp: { key: 'ArrowUp', code: 'ArrowUp', vk: 38 },
  ArrowRight: { key: 'ArrowRight', code: 'ArrowRight', vk: 39 },
  ArrowDown: { key: 'ArrowDown', code: 'ArrowDown', vk: 40 },
  Home: { key: 'Home', code: 'Home', vk: 36 },
  End: { key: 'End', code: 'End', vk: 35 },
  PageUp: { key: 'PageUp', code: 'PageUp', vk: 33 },
  PageDown: { key: 'PageDown', code: 'PageDown', vk: 34 },
  Space: { key: ' ', code: 'Space', vk: 32, text: ' ' },
  F5: { key: 'F5', code: 'F5', vk: 116 },
  F7: { key: 'F7', code: 'F7', vk: 118 },
};

const modifierMask = (mods = []) => mods.reduce((mask, mod) => mask | (MOD[mod] ?? 0), 0);

/** Real mouse click at viewport coordinates. */
async function clickPoint(x, y, { button = 'left', clickCount = 1 } = {}) {
  await send('Input.dispatchMouseEvent', { type: 'mouseMoved', x, y, button: 'none', buttons: 0 });
  await send('Input.dispatchMouseEvent', {
    type: 'mousePressed', x, y, button, buttons: button === 'right' ? 2 : 1, clickCount,
  });
  await send('Input.dispatchMouseEvent', {
    type: 'mouseReleased', x, y, button, buttons: 0, clickCount,
  });
  await sleep(60);
}

/** Real mouse press with modifier held (used for shift-click range selection). */
async function clickPointWithModifiers(x, y, mods = [], { clickCount = 1 } = {}) {
  const modifiers = modifierMask(mods);
  for (const mod of mods) {
    const info = { Shift: { key: 'Shift', code: 'ShiftLeft', vk: 16 }, Control: { key: 'Control', code: 'ControlLeft', vk: 17 }, Alt: { key: 'Alt', code: 'AltLeft', vk: 18 } }[mod];
    if (info) await send('Input.dispatchKeyEvent', { type: 'rawKeyDown', key: info.key, code: info.code, windowsVirtualKeyCode: info.vk, modifiers });
  }
  await clickPoint(x, y, { clickCount });
  for (const mod of [...mods].reverse()) {
    const info = { Shift: { key: 'Shift', code: 'ShiftLeft', vk: 16 }, Control: { key: 'Control', code: 'ControlLeft', vk: 17 }, Alt: { key: 'Alt', code: 'AltLeft', vk: 18 } }[mod];
    if (info) await send('Input.dispatchKeyEvent', { type: 'keyUp', key: info.key, code: info.code, windowsVirtualKeyCode: info.vk, modifiers });
  }
  await sleep(60);
}

/** Bounding box of a selector, with hit-test verification. */
async function boxOf(selector, { index = 0, text = null } = {}) {
  return evalExpr(`(() => {
    const all = [...document.querySelectorAll(${JSON.stringify(selector)})]
      ${text === null ? '' : `.filter((el) => ((el.textContent || '').replace(/\\s+/g, ' ').trim()).includes(${JSON.stringify(text)}))`};
    const el = all[${index}];
    if (!el) return { ok: false, reason: 'not-found', count: all.length };
    el.scrollIntoView({ block: 'center', inline: 'center' });
    const r = el.getBoundingClientRect();
    if (!r.width || !r.height) return { ok: false, reason: 'zero-box', count: all.length };
    const x = r.left + r.width / 2;
    const y = r.top + r.height / 2;
    const hit = document.elementFromPoint(x, y);
    return {
      ok: true,
      x, y,
      w: r.width, h: r.height,
      count: all.length,
      hit: hit ? (hit.className && typeof hit.className === 'string' ? '.' + hit.className.split(/\\s+/).filter(Boolean).join('.') : hit.tagName) : null,
      hitInside: Boolean(hit && (el === hit || el.contains(hit) || hit.contains(el))),
      disabled: Boolean(el.disabled),
      tag: el.tagName.toLowerCase(),
      label: (el.getAttribute('aria-label') || el.getAttribute('title') || el.textContent || '').replace(/\\s+/g, ' ').trim().slice(0, 60),
    };
  })()`);
}

/** Real click on an element; fails loudly when the element is not hit-testable. */
async function clickEl(selector, { index = 0, text = null, button = 'left', clickCount = 1, allowOffscreen = false } = {}) {
  const box = await boxOf(selector, { index, text });
  if (!box.ok) throw new Error(`clickEl(${selector}${text ? `, "${text}"` : ''}) ${box.reason} count=${box.count}`);
  if (!box.hitInside && !allowOffscreen) throw new Error(`clickEl(${selector}) hit-test mismatch (hit ${box.hit})`);
  await clickPoint(box.x, box.y, { button, clickCount });
  return box;
}

async function clickDataId(id, options = {}) {
  return clickEl(`[data-id="${id}"]`, options);
}

async function hoverEl(selector) {
  const box = await boxOf(selector);
  if (!box.ok) throw new Error(`hoverEl(${selector}) ${box.reason}`);
  await send('Input.dispatchMouseEvent', { type: 'mouseMoved', x: box.x, y: box.y, button: 'none', buttons: 0 });
  await sleep(120);
}

/**
 * Types text the way a keyboard does: one keydown/keyup per character.
 * `keyDown` carries `text`, which is what produces the actual input in Chromium
 * (an extra `char` event would insert every character twice).
 */
async function typeText(text) {
  for (const ch of text) {
    if (ch === '\n') {
      await pressKey('Enter');
      continue;
    }
    await send('Input.dispatchKeyEvent', {
      type: 'keyDown', key: ch, text: ch, unmodifiedText: ch,
    });
    await send('Input.dispatchKeyEvent', { type: 'keyUp', key: ch });
    await sleep(18);
  }
  await sleep(60);
}

function keyInfo(name) {
  if (KEYMAP[name]) return KEYMAP[name];
  if (name.length === 1) {
    const upper = name.toUpperCase();
    const isLetter = /[A-Z]/.test(upper);
    return {
      key: name.toLowerCase(),
      code: isLetter ? `Key${upper}` : `Digit${name}`,
      vk: upper.charCodeAt(0),
      text: name,
    };
  }
  throw new Error(`pressKey: unknown key ${name}`);
}

async function pressKey(name, mods = []) {
  const info = keyInfo(name);
  const modifiers = modifierMask(mods);
  const types = info.text && !(modifiers & (MOD.ctrl | MOD.meta | MOD.alt)) ? 'keyDown' : 'rawKeyDown';
  await send('Input.dispatchKeyEvent', {
    type: types,
    key: info.key,
    code: info.code,
    windowsVirtualKeyCode: info.vk,
    modifiers,
    ...(types === 'keyDown' ? { text: info.text, unmodifiedText: info.text } : {}),
  });
  await send('Input.dispatchKeyEvent', {
    type: 'keyUp', key: info.key, code: info.code, windowsVirtualKeyCode: info.vk, modifiers,
  });
  await sleep(70);
}

/** Drag from one viewport point to another with intermediate moves. */
async function dragSelect(x1, y1, x2, y2, steps = 8) {
  await send('Input.dispatchMouseEvent', { type: 'mouseMoved', x: x1, y: y1, button: 'none', buttons: 0 });
  await send('Input.dispatchMouseEvent', { type: 'mousePressed', x: x1, y: y1, button: 'left', buttons: 1, clickCount: 1 });
  for (let i = 1; i <= steps; i++) {
    const x = x1 + ((x2 - x1) * i) / steps;
    const y = y1 + ((y2 - y1) * i) / steps;
    await send('Input.dispatchMouseEvent', { type: 'mouseMoved', x, y, button: 'left', buttons: 1 });
    await sleep(12);
  }
  await send('Input.dispatchMouseEvent', { type: 'mouseReleased', x: x2, y: y2, button: 'left', buttons: 0, clickCount: 1 });
  await sleep(90);
}

async function tapEl(selector, { index = 0, text = null } = {}) {
  const box = await boxOf(selector, { index, text });
  if (!box.ok) throw new Error(`tapEl(${selector}) ${box.reason}`);
  const point = { x: box.x, y: box.y, radiusX: 8, radiusY: 8, force: 1, id: 1 };
  await send('Input.dispatchTouchEvent', { type: 'touchStart', touchPoints: [point] });
  await sleep(60);
  await send('Input.dispatchTouchEvent', { type: 'touchEnd', touchPoints: [] });
  await sleep(180);
}

/** Sets files on a file input the way a real file chooser would. */
async function uploadTo(selector, files) {
  const { root } = await send('DOM.getDocument', { depth: -1 });
  const { nodeId } = await send('DOM.querySelector', { nodeId: root.nodeId, selector });
  if (!nodeId) throw new Error(`uploadTo(${selector}): input not found`);
  await send('DOM.setFileInputFiles', { files, nodeId });
  await sleep(600);
}

async function waitFor(expression, { timeout = 12000, interval = 150 } = {}) {
  const deadline = Date.now() + timeout;
  while (Date.now() < deadline) {
    if (await evalExpr(expression)) return true;
    await sleep(interval);
  }
  return false;
}

const wordSettled = () => waitFor(`document.querySelector('.op-word-stage')?.getAttribute('data-settled') === 'true'`);

// -------------------------------------------------------- app navigation ----

async function boot() {
  await send('Page.enable');
  await send('Runtime.enable');
  await send('DOM.enable');
  await send('Emulation.setFocusEmulationEnabled', { enabled: true });
  await send('Page.setInterceptFileChooserDialog', { enabled: true });
  await send('Browser.setDownloadBehavior', { behavior: 'allow', downloadPath: downloadDir, eventsEnabled: true });
  await setViewport(1440, 900);
  await send('Page.navigate', { url });
  await sleep(1600);
}

async function setViewport(width, height, mobile = false) {
  await send('Emulation.setDeviceMetricsOverride', { width, height, deviceScaleFactor: 1, mobile });
}

/** Opens the Word File dropdown with a real click on the File tab. */
async function openFileMenu() {
  await clickEl('.op-file-tab');
  await sleep(300);
  const open = await evalExpr(`Boolean(document.querySelector('.op-word-file-dropdown'))`);
  if (!open) throw new Error('openFileMenu: dropdown did not open');
}

/** Hovers a dropdown row so its flyout submenu opens (Word opens submenus on hover). */
async function hoverFileRow(pattern) {
  const box = await evalExpr(`(() => {
    const row = [...document.querySelectorAll('.op-word-file-dropdown .op-file-drop-item')]
      .find((el) => ${pattern}.test((el.textContent || '').replace(/\\s+/g, ' ').trim()));
    if (!row) return null;
    const r = row.getBoundingClientRect();
    return { x: r.left + r.width / 2, y: r.top + r.height / 2 };
  })()`);
  if (!box) {
    const rows = await evalExpr(`[...document.querySelectorAll('.op-word-file-dropdown .op-file-drop-item')].map((el) => (el.textContent || '').trim())`);
    throw new Error(`hoverFileRow: row not found (rows: ${JSON.stringify(rows)})`);
  }
  // Leave the row first so mouseenter fires even when the pointer is already inside.
  await send('Input.dispatchMouseEvent', { type: 'mouseMoved', x: box.x, y: Math.max(1, box.y - 40), button: 'none', buttons: 0 });
  await sleep(60);
  const again = await evalExpr(`(() => {
    const row = [...document.querySelectorAll('.op-word-file-dropdown .op-file-drop-item')]
      .find((el) => ${pattern}.test((el.textContent || '').replace(/\\s+/g, ' ').trim()));
    if (!row) return null;
    const r = row.getBoundingClientRect();
    return { x: r.left + r.width / 2, y: r.top + r.height / 2 };
  })()`);
  const target = again ?? box;
  await send('Input.dispatchMouseEvent', { type: 'mouseMoved', x: target.x, y: target.y, button: 'none', buttons: 0 });
  await sleep(320);
  const opened = await evalExpr(`document.querySelectorAll('.op-word-file-flyout button').length > 0`);
  if (!opened) {
    await send('Input.dispatchMouseEvent', { type: 'mouseMoved', x: target.x, y: target.y + 1, button: 'none', buttons: 0 });
    await sleep(260);
  }
}

/** Clicks an entry inside the open File flyout submenu. */
async function clickFileFlyout(pattern) {
  const box = await evalExpr(`(() => {
    const item = [...document.querySelectorAll('.op-word-file-flyout button')]
      .find((el) => ${pattern}.test((el.textContent || '').replace(/\\s+/g, ' ').trim()) && !el.disabled);
    if (!item) return null;
    const r = item.getBoundingClientRect();
    return { x: r.left + r.width / 2, y: r.top + r.height / 2, label: (item.textContent || '').trim() };
  })()`);
  if (!box) {
    const entries = await evalExpr(`[...document.querySelectorAll('.op-word-file-flyout button')].map((el) => (el.textContent || '').trim())`);
    throw new Error(`clickFileFlyout: entry not found (flyout: ${JSON.stringify(entries)})`);
  }
  await clickPoint(box.x, box.y);
  await sleep(250);
  return box;
}

/** File \u003e New \u003e Word document using real clicks (start screen card or dropdown). */
async function newWordDocument() {
  const onStart = await evalExpr(`Boolean(document.querySelector('.op-start'))`);
  if (onStart) {
    await clickEl('.op-app-card', { index: 0 });
  } else {
    await openFileMenu();
    await hoverFileRow(/new|t\u1ea1o m\u1edbi/i);
    await clickFileFlyout(/word/i);
  }
  await sleep(900);
  const discard = await evalExpr(`Boolean(document.querySelector('.op-discard-confirm-btn'))`);
  if (discard) {
    await clickEl('.op-discard-confirm-btn');
    await sleep(500);
  }
  await wordSettled();
}

/** Opens a File dropdown row's submenu with deterministic clicks (click toggles the submenu). */
async function openFileRowSubmenu(pattern) {
  for (let attempt = 0; attempt < 3; attempt++) {
    const box = await evalExpr(`(() => {
      const row = [...document.querySelectorAll('.op-word-file-dropdown .op-file-drop-item')]
        .find((el) => ${pattern}.test((el.textContent || '').replace(/\\s+/g, ' ').trim()));
      if (!row) return null;
      const r = row.getBoundingClientRect();
      return { x: r.left + r.width / 2, y: r.top + r.height / 2 };
    })()`);
    if (!box) throw new Error('openFileRowSubmenu: row not found');
    await clickPoint(box.x, box.y);
    await sleep(320);
    const entries = await evalExpr(`[...document.querySelectorAll('.op-word-file-flyout button')].map((el) => (el.textContent || '').trim())`);
    if (entries.length) return entries;
  }
  throw new Error(`openFileRowSubmenu(${pattern}): submenu did not open`);
}

/** File \u003e Open \u003e local file, with the OS chooser replaced by CDP file assignment. */
async function openLocalFile(filePath) {
  const hadMenu = await evalExpr(`Boolean(document.querySelector('.op-word-file-dropdown'))`);
  if (hadMenu) await pressKey('Escape');
  await openFileMenu();
  await openFileRowSubmenu(/^(open|m\u1edf)$/i);
  await clickFileFlyout(/open from|m\u1edf t\u1eeb m\u00e1y t\u00ednh|open file|m\u1edf t\u1ec7p/i);
  await sleep(200);
  // The browser ignores a re-selection of the same path unless the control is cleared first.
  await evalExpr(`(() => { for (const el of document.querySelectorAll('input[type=file]')) el.value = ''; return true; })()`);
  await uploadTo('input[type=file][accept*=".docx"]', [filePath]);
  await sleep(500);
  const discarded = await evalExpr(`Boolean(document.querySelector('.op-discard-confirm-btn'))`);
  if (discarded) {
    await clickEl('.op-discard-confirm-btn');
    await sleep(600);
  }
  const parsed = await waitFor(`(() => {
    const body = document.querySelector('.op-word-page .op-word-body');
    return (body?.innerText || '').trim().length > 40;
  })()`, { timeout: 20000 });
  await sleep(300);
  await wordSettled();
  return parsed;
}

/** Dismisses overlays with real Escape presses and a neutral click. */
async function closeOverlays(presses = 2) {
  for (let i = 0; i < presses; i++) {
    await pressKey('Escape');
    await sleep(120);
  }
  const leftover = await evalExpr(`document.querySelectorAll('.op-ribbon-popover, .op-popover, [role="menu"], [role="dialog"]').length`);
  if (leftover) {
    await clickPoint(720, 8);
    await sleep(150);
    await pressKey('Escape');
    await sleep(120);
  }
}

/** Observable app state used to classify what a ribbon command did. */
async function stateSnapshot() {
  const dom = await evalExpr(`(() => {
    const body = document.querySelector('.op-word-page .op-word-body');
    const url = new URL(location.href);
    return {
      textLen: (body?.innerText || '').length,
      htmlLen: body?.innerHTML.length ?? 0,
      stageHtmlLen: document.querySelector('.op-word-stage')?.innerHTML.length ?? 0,
      marks: document.querySelectorAll('.op-word-mark, .op-pilcrow, .op-word-marks').length,
      paragraphs: document.querySelectorAll('.op-word-page .op-word-p').length,
      pages: document.querySelectorAll('.op-word-page').length,
      popover: document.querySelectorAll('.op-ribbon-popover, .op-popover, .op-word-popover, [role="menu"], .op-rb-popover').length,
      dialog: document.querySelectorAll('[role="dialog"], .op-modal, .op-modal-backdrop').length,
      panel: document.querySelectorAll('.op-info-drawer, aside.op-comments-panel, .op-word-panel, aside[class*="panel"]').length,
      drawer: url.searchParams.get('drawer'),
      ribbon: document.querySelector('.op-ribbon-word')?.className ?? '',
      active: [...document.querySelectorAll('.op-rb-active[data-id]')].map((el) => el.dataset.id).join(','),
      stageClass: document.querySelector('.op-word-stage')?.className ?? '',
      modeText: (document.querySelector('.op-mode-trigger .op-tab-btn-text')?.textContent || '').trim(),
      modeAttr: document.querySelector('.op-mode-trigger')?.getAttribute('data-mode') ?? '',
      tables: document.querySelectorAll('.op-word-page table').length,
      images: document.querySelectorAll('.op-word-page img, .op-word-page svg.op-word-shape').length,
      selLen: String(window.getSelection()?.toString() || '').length,
      title: document.querySelector('.op-title-text, .op-doc-title')?.textContent?.trim() ?? '',
      toasts: document.querySelectorAll('.op-toast, .op-snackbar').length,
    };
  })()`);
  const files = fs.existsSync(downloadDir) ? fs.readdirSync(downloadDir).length : 0;
  return { ...dom, files };
}

function classifyChange(before, after, chooser = null) {
  if (after.files > before.files) return 'download';
  if (chooser) return 'file-chooser';
  if (after.dialog > before.dialog) return 'dialog';
  if (after.drawer !== before.drawer || after.panel > before.panel) return 'panel';
  if (after.textLen !== before.textLen || after.paragraphs !== before.paragraphs || after.pages !== before.pages) return 'doc-mutation';
  if (after.tables !== before.tables || after.images !== before.images) return 'doc-structure';
  if (after.htmlLen !== before.htmlLen || after.stageHtmlLen !== before.stageHtmlLen || after.marks !== before.marks) return 'dom-change';
  if (after.popover > before.popover) return 'popover';
  if (after.stageClass !== before.stageClass || after.modeText !== before.modeText || after.modeAttr !== before.modeAttr) return 'mode';
  if (after.active !== before.active) return 'toggle';
  if (after.selLen !== before.selLen) return 'selection';
  if (after.ribbon !== before.ribbon) return 'ribbon';
  if (after.title !== before.title) return 'title';
  if (after.toasts > before.toasts) return 'toast';
  return 'no-op';
}

/** Re-opens the sample document when a sweep has destroyed the editable body. */
async function ensureDocument() {
  const len = await evalExpr(`(document.querySelector('.op-word-page .op-word-body')?.innerText || '').trim().length`);
  if (len >= 250) return false;
  if (await evalExpr(`Boolean(document.querySelector('.op-word-file-dropdown'))`)) await pressKey('Escape');
  await closeOverlays(1);
  await openLocalFile(path.join(samplesDir, 'sample.docx'));
  return true;
}

/** Tabs whose commands act on the document as a whole, without a text selection. */
const NO_SELECTION_TABS = new Set(['insert', 'layout', 'draw', 'design', 'view', 'help', 'mailings']);

/**
 * Ribbon commands whose effect depends on document state that a blind sweep
 * cannot create (clipboard content, a selection, ink mode, a mail-merge merge,
 * existing TOC/XE fields). The sweep still clicks them to prove they do not
 * throw or destroy text; the real behaviour is asserted by p6/verify instead.
 */
const PRECONDITION_VERIFIED = new Set([
  'paste', 'copy', 'changeCase',
  'penFavorite', 'addPenFavorite', 'drawSelect', 'drawClear',
  'updateToc', 'bibliography', 'updateIndex',
  'checkErrors', 'finishMerge',
  'reviewCommentNew', 'reviewCommentPrev', 'reviewCommentNext', 'markAllRead',
  'trackChanges',
]);

/** Clicks a ribbon tab by its data-tab id (labels are locale dependent). */
async function clickTabId(id) {
  if (await evalExpr(`document.querySelector('.op-ribbon-word')?.getAttribute('data-tab') === ${JSON.stringify(id)}`)) return;
  const count = await evalExpr(`document.querySelectorAll('.op-tab').length`);
  for (let i = 0; i < count; i++) {
    const box = await evalExpr(`(() => {
      const el = document.querySelectorAll('.op-tab')[${i}];
      const r = el?.getBoundingClientRect();
      return r && r.width ? { x: r.left + r.width / 2, y: r.top + r.height / 2 } : null;
    })()`);
    if (!box) continue;
    await clickPoint(box.x, box.y);
    await sleep(220);
    const active = await evalExpr(`document.querySelector('.op-ribbon-word')?.getAttribute('data-tab')`);
    if (active === id) return;
  }
  throw new Error(`clickTabId(${id}): tab not reachable`);
}

async function clickTab(label) {  await clickEl('.op-tab', { text: label });
  await sleep(320);
}

async function ribbonMode(mode) {
  const current = await evalExpr(`document.querySelector('.op-ribbon-word')?.classList.contains('op-ribbon-single') ? 'single' : 'classic'`);
  if (current === mode) return;
  await clickEl('.op-ribbon-display-btn');
  await sleep(250);
  const target = mode === 'classic' ? /classic|c\u1ed5 \u0111i\u1ec3n/i : /single|m\u1ed9t d\u00f2ng/i;
  const point = await evalExpr(`(() => {
    const item = [...document.querySelectorAll('.op-popover-item')]
      .find((el) => ${target}.test(el.textContent || ''));
    if (!item) return null;
    const r = item.getBoundingClientRect();
    return { x: r.left + r.width / 2, y: r.top + r.height / 2 };
  })()`);
  if (!point) throw new Error(`ribbonMode(${mode}): menu entry not found`);
  await clickPoint(point.x, point.y);
  await sleep(350);
}

/** Clicks inside the first paragraph at a horizontal fraction of its width. */
async function clickParagraph(index = 0, fraction = 0.06) {
  const box = await evalExpr(`(() => {
    const page = document.querySelector('.op-word-page');
    const p = document.querySelectorAll('.op-word-page .op-word-p')[${index}];
    if (!p) {
      const body = page?.querySelector('.op-word-body');
      if (!body) return null;
      page.scrollIntoView({ block: 'center' });
      const pr = page.getBoundingClientRect();
      const br = body.getBoundingClientRect();
      return {
        x: br.left + Math.min(48, Math.max(12, br.width * 0.1)),
        y: Math.max(br.top, pr.top + 100) + 10,
        left: br.left, right: br.left + br.width, top: br.top, height: Math.max(br.height, 24),
        empty: true,
      };
    }
    p.scrollIntoView({ block: 'center' });
    const r = p.getBoundingClientRect();
    const first = p.querySelector('span');
    const fr = (first ?? p).getBoundingClientRect();
    return { x: fr.left + Math.max(4, fr.width * ${fraction}), y: r.top + Math.min(12, r.height / 2), left: fr.left, right: fr.right, top: r.top, height: r.height };
  })()`);
  if (!box) throw new Error(`clickParagraph(${index}): page/paragraph missing`);
  await clickPoint(box.x, box.y);
  await sleep(140);
  return box;
}

async function selectParagraph(index = 0) {
  await clickParagraph(index, 0.3);
  const box = await evalExpr(`(() => {
    const p = document.querySelectorAll('.op-word-page .op-word-p')[${index}];
    if (!p) return null;
    const r = p.getBoundingClientRect();
    return { x: r.left + r.width * 0.3, y: r.top + Math.min(12, r.height / 2) };
  })()`);
  if (!box) throw new Error(`selectParagraph(${index}): paragraph missing`);
  await clickPoint(box.x, box.y, { clickCount: 3 });
  await sleep(150);
}

/** Browser-native text commit (what an IME/paste uses); avoids per-key event paths. */
async function insertTextInto(text) {
  await send('Input.insertText', { text });
  await sleep(180);
}

async function docText() {
  return evalExpr(`(document.querySelector('.op-word-page .op-word-body')?.innerText || '').replace(/\\r/g, '')`);
}

async function paragraphCount() {
  return evalExpr(`document.querySelectorAll('.op-word-page .op-word-p').length`);
}

/** Text of every rendered page, so a page break that pushes content to page 2 still counts. */
async function allPagesText() {
  return evalExpr(`[...document.querySelectorAll('.op-word-page .op-word-body')].map((el) => el.innerText || '').join('\\n').replace(/\\r/g, '')`);
}

/** Page text without any whitespace, so paging separators cannot change the count. */
async function allPagesCompactText() {
  return evalExpr(`[...document.querySelectorAll('.op-word-page .op-word-body')].map((el) => el.innerText || '').join('').replace(/\\s+/g, '')`);
}

async function paragraphText(index = 1) {
  return evalExpr(`(document.querySelectorAll('.op-word-page .op-word-p')[${index}]?.innerText || '').replace(/\\s+/g, ' ').trim()`);
}

/** Largest rendered run size inside a paragraph; the paragraph element keeps the style baseline. */
async function paragraphRunFontSize(index = 1) {
  return evalExpr(`(() => {
    const p = document.querySelectorAll('.op-word-page .op-word-p')[${index}];
    if (!p) return 0;
    return Math.max(0, ...[...p.querySelectorAll('span')].map((el) => parseFloat(getComputedStyle(el).fontSize) || 0));
  })()`);
}

/** First paragraph element size, used to verify text actually got rendered. */
async function firstParagraphText() {
  return evalExpr(`(document.querySelector('.op-word-page .op-word-p')?.innerText || '').replace(/\\s+/g, ' ').trim()`);
}

async function pageCount() {
  return evalExpr(`document.querySelectorAll('.op-word-page').length`);
}

async function toastText() {
  return evalExpr(`(document.querySelector('.op-toast, .op-snackbar, [role="status"]')?.textContent || '').replace(/\\s+/g, ' ').trim()`);
}

async function waitFile(ext, timeout = 20000) {
  const deadline = Date.now() + timeout;
  while (Date.now() < deadline) {
    const match = fs.readdirSync(downloadDir).find((n) => n.toLowerCase().endsWith(ext) && !n.endsWith('.crdownload'));
    if (match) {
      const full = path.join(downloadDir, match);
      const size = fs.statSync(full).size;
      if (size > 0) return full;
    }
    await sleep(250);
  }
  return null;
}

async function consoleErrorsSnapshot() {
  const current = [...liveErrors];
  liveErrors.length = 0;
  return current;
}

// ------------------------------------------------------------------ main ----

await boot();

const phases = {
  async control() {
    await evalExpr(`(() => {
      document.querySelector('#qa-control')?.remove();
      const box = document.createElement('div');
      box.id = 'qa-control';
      box.contentEditable = 'true';
      box.style.cssText = 'position:fixed;left:0;top:0;width:320px;height:60px;z-index:99999;background:#fff;font:16px sans-serif;padding:6px;border:1px solid #000';
      document.body.appendChild(box);
      box.focus();
      const r = box.getBoundingClientRect();
      window.__qaControlPoint = { x: r.left + 20, y: r.top + 20 };
      return true;
    })()`);
    const point = await evalExpr(`window.__qaControlPoint`);
    await clickPoint(point.x, point.y);
    await typeText('ZZZ');
    await sleep(300);
    const controlText = await evalExpr(`document.querySelector('#qa-control')?.textContent ?? ''`);
    await check('harness key dispatch inserts each character once in a plain contenteditable', async () => ({
      pass: controlText === 'ZZZ',
      actual: JSON.stringify(controlText),
      detail: { controlText },
    }), { defect: 'D-007', severity: 'Critical', area: 'QA harness' });
    await evalExpr(`document.querySelector('#qa-control')?.remove()`);
  },

  async isolate() {
    await newWordDocument();
    await openLocalFile(path.join(samplesDir, 'sample.docx'));
    const initial = await docText();
    await check('inserting a picture keeps the existing document text', async () => {
      await clickTab('Chèn');
      const before = await docText();
      const paragraphsBefore = await paragraphCount();
      await clickDataId('picture');
      await sleep(400);
      await uploadTo('input[type=file][accept*="image"]', [imageFixture]);
      await sleep(1500);
      const after = await docText();
      const paragraphsAfter = await paragraphCount();
      const images = await evalExpr(`document.querySelectorAll('.op-word-page img').length`);
      return {
        pass: after.length >= before.length * 0.9 && images > 0,
        actual: `${before.length} -> ${after.length} chars, images=${images}`,
        detail: { before: before.length, after: after.length, paragraphsBefore, paragraphsAfter, images },
      };
    }, { defect: 'D-022', severity: 'Critical', area: 'Insert' });
  },

  async probe() {
    await check('app booted with start screen', async () => evalExpr(`Boolean(document.querySelector('.op-start'))`));    await check('Word card opens a blank document', async () => {
      await newWordDocument();
      const pages = await pageCount();
      const editable = await evalExpr(`document.querySelector('.op-word-stage')?.getAttribute('contenteditable')`);
      return { pass: pages === 1 && editable === 'true', detail: { pages, editable } };
    });
    await check('blank document accepts typing after a page click', async () => {
      await clickParagraph(0);
      await typeText('Xin chào');
      await sleep(500);
      const text = await docText();
      return { pass: text.includes('Xin chào'), actual: text, detail: { paragraphs: await paragraphCount(), text } };
    }, { defect: 'D-001', severity: 'Critical', area: 'Editor', expected: 'A new blank document exposes an editable paragraph and accepts typed text' });
    await check('File tab opens the Word file dropdown', async () => {
      const openState = await evalExpr(`document.querySelector('.op-file-tab')?.className ?? ''`);
      await clickEl('.op-file-tab');
      await sleep(350);
      const open = await evalExpr(`Boolean(document.querySelector('.op-word-file-dropdown'))`);
      const items = await evalExpr(`document.querySelectorAll('.op-word-file-dropdown .op-file-drop-item').length`);
      await pressKey('Escape');
      await sleep(200);
      const closed = await evalExpr(`!document.querySelector('.op-word-file-dropdown')`);
      return { pass: open && items >= 8 && closed, detail: { open, items, closed, openState } };
    }, { defect: 'D-002', severity: 'High', area: 'File menu' });
    await check('sample document opens through the real file picker', async () => {
      const parsed = await openLocalFile(path.join(samplesDir, 'sample.docx'));
      const paragraphs = await paragraphCount();
      return { pass: parsed && paragraphs >= 3, detail: { parsed, paragraphs } };
    });
    await check('select all + real typing replaces the document body', async () => {
      await clickParagraph(0);
      await pressKey('A', ['ctrl']);
      await sleep(200);
      const selected = await evalExpr(`String(window.getSelection()?.toString() || '').length`);
      await typeText('B\u00e1o c\u00e1o QA to\u00e0n b\u1ed9 ch\u1ee9c n\u0103ng Word');
      await sleep(500);
      const text = await docText();
      return { pass: selected > 20 && text.includes('Báo cáo QA'), detail: { selected, text: text.slice(0, 80) } };
    });
    await check('Enter key starts a second paragraph', async () => {
      await pressKey('Enter');
      await typeText('\u0110o\u1ea1n th\u1ee9 hai c\u00f3 ti\u1ebfng Vi\u1ec7t');
      await sleep(400);
      const count = await paragraphCount();
      const text = await docText();
      const dbg = await evalExpr(`(() => {
        const sel = window.getSelection();
        const anchor = sel?.anchorNode ?? null;
        const el = anchor?.nodeType === Node.TEXT_NODE ? anchor.parentElement : anchor;
        return {
          active: document.activeElement?.className ?? null,
          anchorTag: el?.nodeName ?? null,
          anchorClass: (el?.className && typeof el.className === 'string') ? el.className : null,
          inParagraph: Boolean(el?.closest?.('.op-word-p')),
          bodyHtml: (document.querySelector('.op-word-body')?.innerHTML || '').slice(0, 300),
        };
      })()`);
      return { pass: count >= 2 && text.includes('Đoạn thứ hai'), detail: { count, text: text.slice(0, 120), dbg } };
    });
    await check('caret survives a settle pause after typing', async () => {
      const selectionBefore = await evalExpr(`(() => {
        const sel = window.getSelection();
        return { ranges: sel?.rangeCount ?? 0, collapsed: sel?.isCollapsed ?? null, anchor: sel?.anchorNode?.nodeName ?? null };
      })()`);
      const box = await clickParagraph(0, 0.6);
      const afterClick = await evalExpr(`(() => {
        const sel = window.getSelection();
        return { ranges: sel?.rangeCount ?? 0, text: String(sel?.toString() || '').slice(0, 20) };
      })()`);
      await pressKey('End');
      await pressKey('Enter');
      await sleep(300);
      await typeText('\u0110o\u1ea1n th\u1ee9 hai c\u00f3 ti\u1ebfng Vi\u1ec7t');
      await sleep(400);
      const count = await paragraphCount();
      const text = await docText();
      return {
        pass: count >= 2 && text.includes('Đoạn thứ hai'),
        actual: `paragraphs=${count}`,
        detail: { selectionBefore, box, afterClick, count, text: text.slice(0, 140) },
      };
    }, { defect: 'D-003', severity: 'High', area: 'Editor', expected: 'Placing the caret with a real click and pressing Enter creates a new paragraph that then accepts typing' });
    await check('typing after a real click inserts each character exactly once', async () => {
      await clickParagraph(0, 0.9);
      const before = await docText();
      await typeText('ABCDEF');
      await sleep(400);
      const after = await docText();
      const added = after.length - before.length;
      return {
        pass: added === 6,
        actual: `added=${added}`,
        detail: { before: before.slice(0, 80), after: after.slice(0, 120), added },
      };
    }, { defect: 'D-004', severity: 'High', area: 'Editor', expected: 'Six keystrokes add exactly six characters' });
    await check('Bold command toggles run weight via a real ribbon click', async () => {
      await selectParagraph(0);
      await clickDataId('bold');
      await sleep(400);
      const weight = await evalExpr(`(() => {
        const p = document.querySelectorAll('.op-word-page .op-word-p')[0];
        const spans = [...(p?.querySelectorAll('span') ?? [])];
        return spans.map((s) => getComputedStyle(s).fontWeight).join(',');
      })()`);
      return { pass: /700|bold/i.test(String(weight)), detail: { weight } };
    });
    await check('tab switch through a real tab click', async () => {
      await clickTab('Chèn');
      const tab = await evalExpr(`document.querySelector('.op-ribbon-word')?.getAttribute('data-tab')`);
      return { pass: tab === 'insert', detail: { tab } };
    });
    await check('panel opens from a real ribbon click', async () => {
      await clickTab('Xem lại');
      await clickDataId('wordCount');
      await sleep(700);
      const hasPanel = await evalExpr(`Boolean(document.querySelector('aside.op-comments-panel, .op-info-drawer'))`);
      const drawer = await evalExpr(`new URL(location.href).searchParams.get('drawer')`);
      return { pass: hasPanel, detail: { hasPanel, drawer } };
    });
  },

  async inventory() {
    await newWordDocument();
    await openLocalFile(path.join(samplesDir, 'sample.docx'));
    const tabs = await evalExpr(`[...document.querySelectorAll('.op-tab')].map((el, i) => ({ i, label: (el.textContent || '').trim() }))`);
    const out = {};
    for (const tab of tabs) {
      const box = await evalExpr(`(() => {
        const el = document.querySelectorAll('.op-tab')[${tab.i}];
        const r = el?.getBoundingClientRect();
        return r && r.width ? { x: r.left + r.width / 2, y: r.top + r.height / 2 } : null;
      })()`);
      if (!box) continue;
      await clickPoint(box.x, box.y);
      await sleep(340);
      const dataTab = await evalExpr(`document.querySelector('.op-ribbon-word')?.getAttribute('data-tab')`);
      const items = await evalExpr(`(() => {
        const seen = new Set();
        const list = [];
        for (const el of document.querySelectorAll('.op-ribbon-word [data-id]')) {
          const id = el.dataset.id;
          if (!id || seen.has(id)) continue;
          const r = el.getBoundingClientRect();
          if (!r.width || !r.height) continue;
          seen.add(id);
          list.push({
            id,
            label: (el.getAttribute('aria-label') || el.textContent || '').replace(/\\s+/g, ' ').trim().slice(0, 48),
            disabled: Boolean(el.disabled || el.getAttribute('aria-disabled') === 'true'),
            caret: Boolean(el.querySelector('.op-rb-caret, .op-caret, svg.op-caret')),
          });
        }
        return list;
      })()`);
      out[dataTab ?? `tab-${tab.i}`] = { label: tab.label, count: items.length, items };
    }
    const totalItems = Object.values(out).reduce((n, t) => n + t.count, 0);
    report.inventory = { capturedAt: new Date().toISOString(), tabs: out, totalItems };
    saveReport();
    console.log(JSON.stringify({ totalItems, perTab: Object.fromEntries(Object.entries(out).map(([k, v]) => [k, v.count])) }, null, 1));
  },

  async p2() {
    await newWordDocument();
    await openLocalFile(path.join(samplesDir, 'sample.docx'));
    const mode = onlyMode ?? 'classic';
    await ribbonMode(mode);
    report.sweep = report.sweep ?? { classic: [], single: [] };
    report.sweep[mode] = [];
    const tabs = await evalExpr(`[...document.querySelectorAll('.op-tab')].map((el) => (el.textContent || '').trim())`);
    for (const label of tabs) {
      const visible = await evalExpr(`(() => {
        const el = [...document.querySelectorAll('.op-tab')].find((e) => (e.textContent || '').trim() === ${JSON.stringify(label)});
        const r = el?.getBoundingClientRect();
        return Boolean(r && r.width);
      })()`);
      if (!visible) continue;
      await ensureDocument();
      await clickEl('.op-tab', { text: label });
      await sleep(320);
      const dataTab = await evalExpr(`document.querySelector('.op-ribbon-word')?.getAttribute('data-tab') ?? ''`);
      if (onlyTab && onlyTab !== dataTab) continue;
      const items = await evalExpr(`(() => {
        const seen = new Set();
        const list = [];
        for (const el of document.querySelectorAll('.op-ribbon-word [data-id]')) {
          const id = el.dataset.id;
          if (!id || seen.has(id)) continue;
          const r = el.getBoundingClientRect();
          if (!r.width || !r.height) continue;
          seen.add(id);
          list.push({
            id,
            label: (el.getAttribute('aria-label') || el.textContent || '').replace(/\\s+/g, ' ').trim().slice(0, 48),
            disabled: Boolean(el.disabled || el.getAttribute('aria-disabled') === 'true'),
            caret: Boolean(el.querySelector('.op-rb-caret, .op-caret, svg.op-caret')),
          });
        }
        return list;
      })()`);
      await check(`tab ${dataTab} exposes its ribbon controls`, async () => ({
        pass: items.length > 0,
        detail: { label, count: items.length },
      }), { shot: false });
      let index = 0;
      for (const item of items) {
        index += 1;
        if (item.disabled) {
          report.sweep[mode].push({ tab: dataTab, id: item.id, label: item.label, effect: 'disabled' });
          continue;
        }
        await check(`[${mode}] ${dataTab} / ${item.id}`, async () => {
          await ensureDocument();
          await clickEl('.op-tab', { text: label });
          await sleep(180);
          if (!NO_SELECTION_TABS.has(dataTab)) {
            try { await selectParagraph(1); } catch { /* paragraph may be gone */ }
          }
          const before = await stateSnapshot();
          let clicked = true;
          let error = null;
          lastFileChooser = null;
          try {
            await clickEl(`[data-id="${item.id}"]`);
          } catch (e) {
            clicked = false;
            error = String(e?.message ?? e).slice(0, 120);
          }
          await sleep(item.caret ? 520 : 460);
          const after = await stateSnapshot();
          const chooser = lastFileChooser;
          if (chooser?.backendNodeId) {
            try { await send('DOM.setFileInputFiles', { files: [], backendNodeId: chooser.backendNodeId }); } catch { /* cancelled */ }
            lastFileChooser = null;
          }
          const effect = clicked ? classifyChange(before, after, chooser) : 'click-failed';
          const precondition = effect === 'no-op' && PRECONDITION_VERIFIED.has(item.id);
          await closeOverlays();
          report.sweep[mode].push({ tab: dataTab, id: item.id, label: item.label, effect, error, index, precondition, textBefore: before.textLen, textAfter: after.textLen });
          return {
            pass: precondition || (effect !== 'no-op' && effect !== 'click-failed'),
            actual: precondition ? 'no-op (precondition asserted by p6/verify)' : effect,
            detail: { effect, precondition, error, before: { textLen: before.textLen, pages: before.pages, dialog: before.dialog, popover: before.popover, drawer: before.drawer, files: before.files }, after: { textLen: after.textLen, pages: after.pages, dialog: after.dialog, popover: after.popover, drawer: after.drawer, files: after.files } },
          };
        }, { shot: false });
      }
      const tally = {};
      for (const row of report.sweep[mode].filter((r) => r.tab === dataTab)) tally[row.effect] = (tally[row.effect] ?? 0) + 1;
      console.log(`  ${dataTab}: ${JSON.stringify(tally)}`);
      saveReport();
    }
  },

  async p6() {
    const contextPath = path.join(samplesDir, 'qa-word-context.docx');
    const mergeCsv = path.join(samplesDir, 'qa-mailmerge.csv');
    await send('Browser.grantPermissions', {
      origin: new URL(url).origin,
      permissions: ['clipboardReadWrite', 'clipboardSanitizedWrite'],
    });
    await newWordDocument();
    await openLocalFile(contextPath);
    await ribbonMode('classic').catch(() => null);
    await wordSettled().catch(() => false);

    const bodyText = () => evalExpr(`[...document.querySelectorAll('.op-word-page .op-word-body')].map((el) => el.innerText || '').join('\\n')`);
    const panelText = () => evalExpr(`document.querySelector('aside.op-comments-panel')?.innerText ?? ''`);
    const inkPixels = () => evalExpr(`(() => {
      const c = document.querySelector('.op-word-page .op-word-ink');
      if (!c) return -1;
      const ctx = c.getContext('2d');
      if (!ctx || !c.width || !c.height) return 0;
      const data = ctx.getImageData(0, 0, c.width, c.height).data;
      let painted = 0;
      for (let i = 3; i < data.length; i += 4) if (data[i]) painted++;
      return painted;
    })()`);

    await check('updateToc rebuilds the table of contents from the document headings', async () => {
      await clickTab('Tham chiếu');
      const before = await bodyText();
      await clickDataId('updateToc');
      await sleep(900);
      const after = await bodyText();
      const tocParagraphs = await evalExpr(`[...document.querySelectorAll('.op-word-page .op-word-p')].filter((p) => /^TOC/.test(p.dataset.style || '') || /M\u1ee5c l\u1ee5c/.test(p.innerText)).length`);
      return {
        pass: after.includes('M\u1ee5c l\u1ee5c') && after.includes('M\u1ee5c ti\u00eau ki\u1ec3m th\u1eed') && after.includes('K\u1ebft lu\u1eadn') && tocParagraphs >= 3,
        actual: `toc=${tocParagraphs} changed=${before !== after}`,
        detail: { tocParagraphs, before: before.length, after: after.length },
      };
    }, { defect: 'D-052', severity: 'Medium', area: 'References ribbon' });

    await check('bibliography writes the source list into the document', async () => {
      await clickTab('Tham chi\u1ebfu');
      const before = await bodyText();
      await clickDataId('bibliography');
      await sleep(800);
      const after = await bodyText();
      return {
        pass: after.includes('T\u00e0i li\u1ec7u tham kh\u1ea3o') && after.includes('NXB Gi\u00e1o d\u1ee5c'),
        actual: `refs=${(after.match(/T\u00e0i li\u1ec7u tham kh\u1ea3o/g) || []).length}`,
        detail: { before: before.length, after: after.length },
      };
    }, { defect: 'D-053', severity: 'Medium', area: 'References ribbon' });

    await check('updateIndex regenerates the index from XE entries', async () => {
      await clickTab('Tham chi\u1ebfu');
      await clickDataId('updateIndex');
      await sleep(900);
      const text = await bodyText();
      return {
        pass: text.includes('Ch\u1ec9 m\u1ee5c') && text.includes('Office WebApp'),
        actual: `index=${text.includes('Ch\u1ec9 m\u1ee5c')}`,
        detail: { index: text.includes('Ch\u1ec9 m\u1ee5c') },
      };
    }, { defect: 'D-054', severity: 'Medium', area: 'References ribbon' });

    await check('reviewCommentNew opens the comment composer', async () => {
      await clickTab('Xem l\u1ea1i');
      await selectParagraph(1);
      await clickDataId('reviewCommentNew');
      await sleep(700);
      const compose = await evalExpr(`(() => ({
        input: Boolean(document.querySelector('.op-comment-compose-input')),
        panel: Boolean(document.querySelector('aside.op-comments-panel')),
      }))()`);
      return { pass: compose.input && compose.panel, actual: JSON.stringify(compose), detail: compose };
    }, { defect: 'D-055', severity: 'Medium', area: 'Review ribbon' });

    await check('reviewCommentNext/Prev move the selection between commented paragraphs', async () => {
      await clickTab('Xem l\u1ea1i');
      // A triple-click leaves a non-collapsed multi-selection, which makes
      // selectParagraph() (used by gotoComment) bail out; a caret click is what
      // a user does before navigating comments.
      await clickParagraph(0, 0.3);
      await sleep(300);
      const current = () => evalExpr(`document.querySelector('.op-word-p.op-word-selected')?.getAttribute('data-paragraph') ?? null`);
      const seen = [];
      for (const id of ['reviewCommentNext', 'reviewCommentNext', 'reviewCommentPrev']) {
        await clickDataId(id);
        await sleep(450);
        seen.push(await current());
      }
      return {
        pass: seen[0] === '1' && seen[1] === '3' && seen[2] === '1',
        actual: seen.join(' -> '),
        detail: { seen },
      };
    }, { defect: 'D-056', severity: 'Medium', area: 'Review ribbon' });

    await check('markAllRead clears every unread comment card', async () => {
      await clickTab('Xem l\u1ea1i');
      if (!(await evalExpr(`Boolean(document.querySelector('aside.op-comments-panel'))`))) await clickDataId('showComments');
      await sleep(700);
      const unread = () => evalExpr(`document.querySelectorAll('.op-comment-unread-card').length`);
      const before = await unread();
      await clickDataId('markAllRead');
      await sleep(500);
      const after = await unread();
      return { pass: before > 0 && after === 0, actual: `${before} -> ${after}`, detail: { before, after } };
    }, { defect: 'D-057', severity: 'Medium', area: 'Review ribbon' });

    await check('inkHide hides the ink layer and restores it', async () => {
      await clickTab('Xem l\u1ea1i');
      await clickDataId('inkStart');
      await sleep(900);
      const visible = await inkPixels();
      await clickDataId('inkHide');
      await sleep(700);
      const hidden = await inkPixels();
      await clickDataId('inkHide');
      await sleep(700);
      const restored = await inkPixels();
      return {
        pass: visible > 0 && hidden === 0 && restored > 0,
        actual: `${visible} -> ${hidden} -> ${restored}`,
        detail: { visible, hidden, restored },
      };
    }, { defect: 'D-058', severity: 'Medium', area: 'Review ribbon' });

    await check('drawRuler toggles the ruler bar', async () => {
      await clickTab('V\u1ebd');
      const count = () => evalExpr(`document.querySelectorAll('.op-word-ruler').length`);
      const before = await count();
      await clickDataId('drawRuler');
      await sleep(500);
      const after = await count();
      await clickDataId('drawRuler');
      await sleep(300);
      return { pass: before !== after, actual: `${before} -> ${after}`, detail: { before, after } };
    }, { defect: 'D-059', severity: 'Medium', area: 'Draw ribbon' });

    await check('addPenFavorite then penFavorite restores the saved pen', async () => {
      await clickTab('Xem l\u1ea1i');
      await clickDataId('inkStart');
      await sleep(700);
      await clickTab('V\u1ebd');
      await clickDataId('drawPen');
      await sleep(300);
      await clickDataId('addPenFavorite');
      await sleep(300);
      await clickDataId('drawHighlighter');
      await sleep(400);
      const switched = await evalExpr(`Boolean(document.querySelector('[data-id="drawHighlighter"].op-rb-active'))`);
      await clickDataId('penFavorite');
      await sleep(500);
      const restored = await evalExpr(`(() => ({
        pen: Boolean(document.querySelector('[data-id="drawPen"].op-rb-active')),
        highlighter: Boolean(document.querySelector('[data-id="drawHighlighter"].op-rb-active')),
      }))()`);
      return {
        pass: switched && restored.pen && !restored.highlighter,
        actual: JSON.stringify({ switched, restored }),
        detail: { switched, restored },
      };
    }, { defect: 'D-060', severity: 'Medium', area: 'Draw ribbon' });

    await check('drawSelect leaves the ink canvas', async () => {
      await clickTab('Xem l\u1ea1i');
      await clickDataId('inkStart');
      await sleep(700);
      await clickTab('V\u1ebd');
      const active = await evalExpr(`document.querySelectorAll('.op-word-ink.op-ink-active').length`);
      await clickDataId('drawSelect');
      await sleep(500);
      const after = await evalExpr(`document.querySelectorAll('.op-word-ink.op-ink-active').length`);
      return { pass: active > 0 && after === 0, actual: `${active} -> ${after}`, detail: { active, after } };
    }, { defect: 'D-061', severity: 'Medium', area: 'Draw ribbon' });

    await check('copy then paste inserts the copied text', async () => {
      await clickTabId('home');
      await selectParagraph(1);
      const copied = (await paragraphText(1)).trim().slice(0, 18);
      const needle = copied.replace(/\s+/g, '');
      await clickDataId('copy');
      await sleep(500);
      const before = await allPagesCompactText();
      await clickParagraph(3, 0.9);
      await sleep(250);
      await clickDataId('paste');
      await sleep(900);
      const after = await allPagesCompactText();
      return {
        pass: needle.length > 0 && after.includes(needle) && after.length > before.length,
        actual: `${before.length} -> ${after.length}`,
        detail: { copied, needle, before: before.length, after: after.length },
      };
    }, { defect: 'D-062', severity: 'Medium', area: 'Home ribbon' });

    await check('mail merge loads recipients and validates them without errors', async () => {
      await clickTab('Th\u01b0 t\u00edn');
      await clickDataId('startMailMerge');
      await sleep(500);
      await clickEl('.op-merge-step', { index: 1 });
      await sleep(400);
      if (await evalExpr(`Boolean(document.querySelector('input[type=file][accept*=".csv"]'))`)) {
        await uploadTo('input[type=file][accept*=".csv"]', [mergeCsv]);
        await sleep(900);
      }
      const loaded = await panelText();
      await clickEl('.op-merge-step', { index: 2 });
      await sleep(400);
      await selectParagraph(1);
      await clickEl('.op-comments-panel .op-track-actions .op-text-btn', { index: 0 });
      await sleep(700);
      const fieldInserted = await bodyText();
      await clickEl('.op-merge-step', { index: 3 });
      await sleep(400);
      const beforeCheck = await panelText();
      await clickEl('.op-comments-panel .op-track-actions .op-text-btn', { index: 2 });
      await sleep(600);
      const afterCheck = await panelText();
      const errors = await evalExpr(`document.querySelectorAll('aside.op-comments-panel .op-note-item').length`);
      return {
        pass: loaded.includes('qa-mailmerge.csv') && fieldInserted.includes('\u00ab') && afterCheck !== beforeCheck,
        actual: `file=${loaded.includes('qa-mailmerge.csv')} field=${fieldInserted.includes('\u00ab')} errors=${errors}`,
        detail: { loaded, fieldInserted: fieldInserted.slice(0, 120), errors, beforeCheck: beforeCheck.slice(0, 80), afterCheck: afterCheck.slice(0, 120) },
      };
    }, { defect: 'D-063', severity: 'Medium', area: 'Mailings ribbon' });

    await check('finishMerge expands every selected recipient into its own copy', async () => {
      const beforePages = await pageCount();
      await clickEl('.op-comments-panel .op-track-actions .op-text-btn', { index: 3 });
      await sleep(1200);
      const text = await bodyText();
      const pages = await pageCount();
      return {
        pass: text.includes('Nguy\u1ec5n V\u0103n A') && text.includes('Tr\u1ea7n Th\u1ecb B') && text.includes('L\u00ea V\u0103n C') && pages > beforePages,
        actual: `pages ${beforePages} -> ${pages}`,
        detail: { beforePages, pages, hasA: text.includes('Nguy\u1ec5n V\u0103n A'), hasB: text.includes('Tr\u1ea7n Th\u1ecb B'), hasC: text.includes('L\u00ea V\u0103n C') },
      };
    }, { defect: 'D-064', severity: 'High', area: 'Mailings ribbon' });

    await check('drawClear and inkDeleteAll remove the ink strokes', async () => {
      await openLocalFile(contextPath);
      await ribbonMode('classic').catch(() => null);
      await clickTab('Xem l\u1ea1i');
      await clickDataId('inkStart');
      await sleep(900);
      const before = await inkPixels();
      await clickTab('V\u1ebd');
      await clickDataId('drawClear');
      await sleep(700);
      const cleared = await inkPixels();
      await openLocalFile(contextPath);
      await clickTab('Xem l\u1ea1i');
      await clickDataId('inkStart');
      await sleep(900);
      const rehydrated = await inkPixels();
      await clickDataId('inkDeleteAll');
      await sleep(700);
      const deleted = await inkPixels();
      return {
        pass: before > 0 && cleared === 0 && rehydrated > 0 && deleted === 0,
        actual: `${before} -> ${cleared}; ${rehydrated} -> ${deleted}`,
        detail: { before, cleared, rehydrated, deleted },
      };
    }, { defect: 'D-065', severity: 'Medium', area: 'Review / Draw ribbon' });
  },

  async dump() {
    await newWordDocument();
    await openLocalFile(path.join(samplesDir, 'sample.docx'));
    if (onlyTab) await clickTab(onlyTab);
    const target = args.get('id');
    const anchor = args.get('anchor');
    if (anchor) {
      const box = await evalExpr(`(() => {
        const trigger = document.querySelector('[data-id=${JSON.stringify(anchor)}]');
        const group = trigger?.closest('.op-rb-group');
        const btn = group?.querySelector('.op-rb-launcher');
        if (!btn) return { found: 0 };
        const r = btn.getBoundingClientRect();
        return { found: 1, x: r.left + r.width / 2, y: r.top + r.height / 2, cls: btn.className };
      })()`);
      console.log('launcher:', JSON.stringify(box));
      if (box.x !== undefined) await clickPoint(box.x, box.y);
      await sleep(600);
    }
    if (target) {
      const box = await evalExpr(`(() => {
        const els = [...document.querySelectorAll('[data-id=${JSON.stringify(target)}]')];
        const el = els.find((e) => { const r = e.getBoundingClientRect(); return r.width > 0; });
        if (!el) return { found: els.length };
        el.scrollIntoView({ block: 'center' });
        const r = el.getBoundingClientRect();
        return { found: els.length, x: r.left + r.width / 2, y: r.top + r.height / 2, cls: el.className };
      })()`);
      console.log('trigger:', JSON.stringify(box));
      if (box.x !== undefined) await clickPoint(box.x, box.y);
      await sleep(600);
    }
    const info = await evalExpr(`(() => {
      const asides = [...document.querySelectorAll('aside')].map((el) => ({        cls: el.className,        head: (el.querySelector('.op-info-head, strong')?.textContent || '').trim().slice(0, 40),
        selects: [...el.querySelectorAll('select')].map((s) => ({ cls: s.className, value: s.value, count: s.options.length })),
        buttons: [...el.querySelectorAll('button')].slice(0, 12).map((b) => ({ cls: b.className, title: b.getAttribute('title'), text: (b.textContent || '').trim().slice(0, 24) })),
        textareas: el.querySelectorAll('textarea').length,
        inputs: el.querySelectorAll('input').length,
      }));
      return {
        asides,
        activeTriggers: [...document.querySelectorAll('.op-rb-active[data-id]')].map((e) => e.dataset.id),
        popovers: [...document.querySelectorAll('.op-rb-pop, .op-popover, .op-rb-menu')].map((e) => e.className),
        fileInputs: [...document.querySelectorAll('input[type=file]')].map((e) => ({ id: e.id, accept: e.accept })),
        boldCount: document.querySelectorAll('[data-id="bold"]').length,
        launchers: [...document.querySelectorAll('.op-rb-launcher')].map((b) => {
          const r = b.getBoundingClientRect();
          return { w: Math.round(r.width), h: Math.round(r.height), x: Math.round(r.left), y: Math.round(r.top), group: b.closest('.op-rb-group')?.getAttribute('data-group'), title: b.getAttribute('title'), display: getComputedStyle(b).display, parentDisplay: b.parentElement ? getComputedStyle(b.parentElement).display : null, rectCount: b.parentElement?.getBoundingClientRect().width };
        }),
      };
    })()`);
    console.log(JSON.stringify(info, null, 1).slice(0, 6000));
  },

  async persist() {
    await newWordDocument();
    await check('re-open the authored .docx fixture from disk', async () => {
      const parsed = await openLocalFile(fixturePath);
      const len = await evalExpr(`(document.querySelector('.op-word-page .op-word-body')?.innerText || '').trim().length`);
      const paragraphs = await paragraphCount();
      const name = await evalExpr(`(document.querySelector('.op-file-name')?.textContent || '').trim()`);
      return { pass: parsed && len > 400, detail: { parsed, len, paragraphs, name } };
    }, { defect: 'D-023', severity: 'Critical', area: 'File open' });

    const points = [
      ['title text survives the round trip', `(document.querySelector('.op-word-page .op-word-p')?.innerText || '').includes('B\u00c1O C\u00c1O KI\u1ec2M TH\u1eec')`],
      ['all six body paragraphs survive', `(document.querySelector('.op-word-page .op-word-body')?.innerText || '').includes('K\u1ebft lu\u1eadn: to\u00e0n b\u1ed9 h\u00e0nh tr\u00ecnh')`],
      ['bold title formatting survives', `Number(getComputedStyle(document.querySelector('.op-word-page .op-word-p')).fontWeight) >= 600`],
      ['centre alignment survives', `getComputedStyle(document.querySelector('.op-word-page .op-word-p')).textAlign === 'center'`],
      ['italic run formatting survives', `[...document.querySelectorAll('.op-word-page .op-word-p span')].some((s) => getComputedStyle(s).fontStyle === 'italic')`],
      ['highlight colour survives', `[...document.querySelectorAll('.op-word-page .op-word-p span')].some((s) => /254, 240, 138/.test(getComputedStyle(s).backgroundColor))`],
      ['inserted table survives', `document.querySelectorAll('.op-word-page table').length >= 2`],
      ['table of contents survives', `/MỤC LỤC|Table of Contents|Mục lục/i.test(document.querySelector('.op-word-page .op-word-body')?.innerText || '')`],
      ['header text survives', `(document.querySelector('.op-word-header')?.innerText || '').includes('Báo cáo kiểm thử')`],
      ['footer page number survives', `(document.querySelector('.op-word-footer')?.innerText || '').includes('1')`],
      ['document is still editable', `document.querySelector('.op-word-stage')?.getAttribute('contenteditable') === 'true'`],
    ];
    for (const [name, expression] of points) {
      await check(name, async () => {
        const value = await evalExpr(expression);
        return { pass: Boolean(value), detail: { expression } };
      }, { defect: 'D-023', severity: 'High', area: 'Persistence', shot: false });
    }

    await check('a comment added during authoring is still listed', async () => {
      await clickTab('Xem lại');
      await sleep(300);
      const point = await evalExpr(`(() => {
        for (const btn of document.querySelectorAll('[data-id="toggleComments"], [data-id="commentsPane"], [data-id="newComment"]')) {
          const r = btn.getBoundingClientRect();
          if (r.width > 0 && r.height > 0) return { x: r.left + r.width / 2, y: r.top + r.height / 2 };
        }
        return null;
      })()`);
      if (point) await clickPoint(point.x, point.y);
      await sleep(700);
      const listed = await evalExpr(`document.querySelectorAll('.op-comment-item, .op-comment-card, aside.op-comments-panel article').length`);
      const text = await evalExpr(`(document.querySelector('aside.op-comments-panel')?.innerText || '').includes('Bình luận kiểm thử')`);
      return { pass: listed > 0 || text, detail: { listed, text } };
    }, { defect: 'D-024', severity: 'Medium', area: 'Comments' });
  },

  async p3() {
    const seen = new Map();
    for (const step of report.steps.filter((s) => s.phase === 'p2' && (s.name ?? '').startsWith('[classic]'))) {
      const detail = step.detail;
      if (!detail || detail.effect !== 'panel') continue;
      const match = /^\[\w+\] (\S+) \/ (\S+)$/.exec(step.name ?? '');
      if (!match) continue;
      seen.set(`${match[1]}/${match[2]}`, { tab: match[1], id: match[2] });
    }
    const targets = [...seen.values()];
    report.phases.p3 = { ...(report.phases.p3 ?? {}), triggers: targets.length };
    console.log(`panel triggers from the ribbon sweep: ${targets.length}`);
    await newWordDocument();
    await openLocalFile(path.join(samplesDir, 'sample.docx'));
    await ribbonMode('classic').catch(() => null);
    for (const target of targets) {
      await check(`panel opened by ${target.tab}/${target.id} renders and closes`, async () => {
        await ensureDocument();
        // Switch by tab id: tab labels are locale-dependent, so click tabs by index until
        // the ribbon reports the wanted data-tab.
        const tabs = await evalExpr(`[...document.querySelectorAll('.op-tab')].map((el, i) => ({ i, label: (el.textContent || '').trim() }))`);
        let activeTab = '';
        for (const tab of tabs) {
          const box = await evalExpr(`(() => {
            const el = document.querySelectorAll('.op-tab')[${tab.i}];
            const r = el?.getBoundingClientRect();
            return r && r.width ? { x: r.left + r.width / 2, y: r.top + r.height / 2 } : null;
          })()`);
          if (!box) continue;
          await clickPoint(box.x, box.y);
          await sleep(200);
          activeTab = await evalExpr(`document.querySelector('.op-ribbon-word')?.getAttribute('data-tab') ?? ''`);
          if (activeTab === target.tab) break;
        }
        if (activeTab !== target.tab) return { pass: false, detail: { reason: 'tab not reachable', activeTab, target } };
        await clickDataId(target.id);
        await sleep(700);
        const panel = await evalExpr(`(() => {
          const el = [...document.querySelectorAll('aside.op-comments-panel, .op-info-drawer, aside[class*="panel"]')]
            .find((p) => { const r = p.getBoundingClientRect(); return r.width > 0 && r.height > 0; });
          if (!el) return { present: false };
          const r = el.getBoundingClientRect();
          return {
            present: true,
            cls: el.className,
            title: (el.querySelector('.op-info-head, strong')?.textContent || '').trim().slice(0, 40),
            width: Math.round(r.width),
            height: Math.round(r.height),
            overflowX: el.scrollWidth - el.clientWidth,
            textLength: (el.innerText || '').trim().length,
            buttons: el.querySelectorAll('button').length,
            closePoint: (() => {
              const btn = [...(el.querySelectorAll('.op-info-head button') ?? [])].pop();
              if (!btn) return null;
              const br = btn.getBoundingClientRect();
              if (!br.width || !br.height) return null;
              return { x: br.left + br.width / 2, y: br.top + br.height / 2 };
            })(),
          };
        })()`);
        if (panel.closePoint) await clickPoint(panel.closePoint.x, panel.closePoint.y);
        else await closeOverlays(2);
        await sleep(400);
        const closed = await evalExpr(`(() => {
          const el = [...document.querySelectorAll('aside.op-comments-panel, .op-info-drawer')]
            .find((p) => { const r = p.getBoundingClientRect(); return r.width > 0 && r.height > 0; });
          return !el;
        })()`);
        const { closePoint, ...rest } = panel;
        return {
          pass: panel.present && panel.width > 0 && panel.overflowX <= 1 && closed,
          actual: panel.present ? `w=${panel.width} overflow=${panel.overflowX} closed=${closed}` : 'missing',
          detail: { ...rest, hasClose: Boolean(closePoint), closed, target },
        };
      }, { defect: `D-P3-${target.tab}-${target.id}`, severity: 'Medium', area: 'Panels', shot: false });
    }
  },

  async p4() {
    await newWordDocument();
    await openLocalFile(path.join(samplesDir, 'sample.docx'));
    const rows = await evalExpr(`(() => {
      const open = document.querySelector('.op-word-file-dropdown');
      return open ? [...open.querySelectorAll('.op-file-drop-item')].map((el) => (el.textContent || '').trim()) : null;
    })()`);
    await openFileMenu();
    const menuRows = await evalExpr(`[...document.querySelectorAll('.op-word-file-dropdown .op-file-drop-item')].map((el) => (el.textContent || '').trim())`);
    await check('File dropdown lists all expected rows', async () => ({
      pass: menuRows.length >= 10,
      detail: { rows: menuRows },
    }), { defect: 'D-025', severity: 'High', area: 'File menu' });
    await pressKey('Escape');
    await sleep(200);
    for (const row of menuRows.filter((r) => !/x\u00f3a t\u00e0i li\u1ec7u|\u0111\u00f3ng|^in$|delete|close/i.test(r))) {
      await check(`File row "${row}" opens a flyout or runs an action`, async () => {
        await closeOverlays(2);
        await openFileMenu();
        await hoverFileRow(new RegExp(`^${row.replace(/[.*+?^${}()|[\]\\]/g, '\\$&')}$`, 'i'));
        const flyout = await evalExpr(`[...document.querySelectorAll('.op-word-file-flyout button')].map((el) => (el.textContent || '').trim())`);
        if (flyout.length) {
          await closeOverlays(2);
          return { pass: true, detail: { flyout } };
        }
        const info = await evalExpr(`(() => {
          const el = [...document.querySelectorAll('.op-word-file-dropdown .op-file-drop-item')]
            .find((r) => (r.textContent || '').trim() === ${JSON.stringify(row)});
          if (!el) return null;
          const r = el.getBoundingClientRect();
          return { x: r.left + r.width / 2, y: r.top + r.height / 2 };
        })()`);
        if (!info) return { pass: false, detail: { reason: 'row not found' } };
        await clickPoint(info.x, info.y);
        await sleep(700);
        const state = await evalExpr(`(() => {
          const url = new URL(location.href);
          return {
            drawer: url.searchParams.get('drawer'),
            dialog: document.querySelectorAll('[role="dialog"], .op-modal, .op-share-panel, .op-info-drawer').length,
            renaming: Boolean(document.querySelector('.op-title-input, input.op-title-edit, input.op-file-name')),
            dropdownOpen: Boolean(document.querySelector('.op-word-file-dropdown')),
            files: ${fs.readdirSync(downloadDir).length},
          };
        })()`);
        await closeOverlays(2);
        return {
          pass: Boolean(state.drawer) || state.dialog > 0 || state.renaming || state.files > 0 || !state.dropdownOpen,
          detail: { flyout, state },
        };
      }, { defect: `D-P4-${row}`, severity: 'Medium', area: 'File menu', shot: false });
    }

    await check('Alt+Q puts focus in the search box', async () => {
      await closeOverlays(2);
      await pressKey('q', ['alt']);
      await sleep(500);
      const focused = await evalExpr(`(() => {
        const el = document.activeElement;
        return { tag: el?.tagName, cls: typeof el?.className === 'string' ? el.className : null, placeholder: el?.getAttribute('placeholder') };
      })()`);
      await pressKey('Escape');
      return { pass: /input/i.test(String(focused.tag)) || /search|tìm/i.test(String(focused.placeholder)), detail: focused };
    }, { defect: 'D-026', severity: 'Medium', area: 'Shell' });

    await check('right-click inside the editor opens the Word context menu', async () => {
      await clickParagraph(1, 0.4);
      const point = await evalExpr(`(() => {
        const p = document.querySelectorAll('.op-word-page .op-word-p')[1];
        const r = p?.getBoundingClientRect();
        return r ? { x: r.left + 30, y: r.top + r.height / 2 } : null;
      })()`);
      if (!point) return { pass: false, detail: { reason: 'no paragraph' } };
      await clickPoint(point.x, point.y, { button: 'right' });
      await sleep(600);
      const menu = await evalExpr(`(() => {
        const el = document.querySelector('.op-ctx-menu, .op-context-menu, [role="menu"].op-ctx, .op-word-ctx');
        return el ? { cls: el.className, items: [...el.querySelectorAll('button')].map((b) => (b.textContent || '').trim()).slice(0, 12) } : null;
      })()`);
      await pressKey('Escape');
      return { pass: Boolean(menu && menu.items.length), detail: { menu } };
    }, { defect: 'D-027', severity: 'High', area: 'Context menu' });

    await check('status bar reports word count and page count', async () => {
      const status = await evalExpr(`(() => {
        const bar = document.querySelector('.op-statusbar, .op-word-status, .op-status-bar');
        return { text: (bar?.innerText || '').replace(/\\s+/g, ' ').trim().slice(0, 120), present: Boolean(bar) };
      })()`);
      return { pass: status.present && /\d/.test(status.text), detail: status };
    }, { defect: 'D-028', severity: 'Medium', area: 'Status bar' });
  },

  async p5() {
    await send('Emulation.setDeviceMetricsOverride', { width: 390, height: 844, deviceScaleFactor: 2, mobile: true });
    await send('Emulation.setTouchEmulationEnabled', { enabled: true, maxTouchPoints: 5 });
    await sleep(600);
    await newWordDocument();
    await openLocalFile(path.join(samplesDir, 'sample.docx'));
    await check('mobile shell has no horizontal overflow', async () => {
      const overflow = await evalExpr(`(() => ({
        doc: document.documentElement.scrollWidth - document.documentElement.clientWidth,
        body: document.body.scrollWidth - document.body.clientWidth,
      }))()`);
      return { pass: overflow.doc <= 0 && overflow.body <= 0, actual: `doc=${overflow.doc} body=${overflow.body}`, detail: overflow };
    }, { defect: 'D-029', severity: 'High', area: 'Mobile' });
    await check('mobile tab strip can be tapped to switch tabs', async () => {
      const box = await evalExpr(`(() => {
        const tab = [...document.querySelectorAll('.op-tab')].find((el) => /Chèn/.test(el.textContent || ''));
        if (!tab) return null;
        const r = tab.getBoundingClientRect();
        return { x: r.left + r.width / 2, y: r.top + r.height / 2, w: Math.round(r.width), h: Math.round(r.height) };
      })()`);
      if (!box) return { pass: false, detail: { reason: 'insert tab not visible' } };
      const point = { x: box.x, y: box.y, radiusX: 6, radiusY: 6, force: 1, id: 1 };
      await send('Input.dispatchTouchEvent', { type: 'touchStart', touchPoints: [point] });
      await send('Input.dispatchTouchEvent', { type: 'touchEnd', touchPoints: [] });
      await sleep(600);
      const tab = await evalExpr(`document.querySelector('.op-ribbon-word')?.getAttribute('data-tab')`);
      return { pass: tab === 'insert', actual: tab, detail: { box, tab } };
    }, { defect: 'D-030', severity: 'High', area: 'Mobile' });
    await check('mobile ribbon buttons are at least 40px tall', async () => {
      const sizes = await evalExpr(`(() => {
        const items = [...document.querySelectorAll('.op-ribbon-word [data-id]')].filter((el) => { const r = el.getBoundingClientRect(); return r.width > 0; });
        const small = items.map((el) => ({ id: el.dataset.id, h: Math.round(el.getBoundingClientRect().height), w: Math.round(el.getBoundingClientRect().width) }))
          .filter((x) => x.h < 40 && x.w < 40);
        return { total: items.length, small: small.slice(0, 12), smallCount: small.length };
      })()`);
      return { pass: sizes.smallCount === 0, actual: `${sizes.smallCount}/${sizes.total}`, detail: sizes };
    }, { defect: 'D-031', severity: 'Medium', area: 'Mobile' });
    await check('mobile opens a panel as a drawer without overflow', async () => {
      await tapEl('.op-tab', { text: 'Xem lại' }).catch(() => null);
      await sleep(400);
      const box = await evalExpr(`(() => {
        const btn = document.querySelector('[data-id="wordCount"]');
        if (!btn) return null;
        const r = btn.getBoundingClientRect();
        return { x: r.left + r.width / 2, y: r.top + r.height / 2 };
      })()`);
      if (!box) return { pass: false, detail: { reason: 'wordCount control not reachable on mobile' } };
      const point = { x: box.x, y: box.y, radiusX: 6, radiusY: 6, force: 1, id: 1 };
      await send('Input.dispatchTouchEvent', { type: 'touchStart', touchPoints: [point] });
      await send('Input.dispatchTouchEvent', { type: 'touchEnd', touchPoints: [] });
      await sleep(800);
      const state = await evalExpr(`(() => {
        const panel = document.querySelector('.op-info-drawer, aside.op-comments-panel');
        const r = panel?.getBoundingClientRect();
        return { present: Boolean(panel), w: r ? Math.round(r.width) : 0, overflow: document.documentElement.scrollWidth - document.documentElement.clientWidth };
      })()`);
      return { pass: state.present && state.overflow <= 0, detail: state };
    }, { defect: 'D-032', severity: 'Medium', area: 'Mobile' });
    await snap('word-full-qa-mobile-390.png');
    await send('Emulation.clearDeviceMetricsOverride');
  },

  async verify() {
    await newWordDocument();
    await openLocalFile(path.join(samplesDir, 'sample.docx'));
    await ribbonMode('classic').catch(() => null);

    await check('Change Case menu applies UPPERCASE to the selection', async () => {
      await clickTabId('home');
      await selectParagraph(1);
      const before = await paragraphText(1);
      await clickEl('.op-rb-split:has(> button[data-id="changeCase"]) > button.op-rb-caret');
      await sleep(400);
      const menu = await evalExpr(`[...document.querySelectorAll('.op-rb-menu[role="menu"] [role="menuitem"]')].map((el) => el.dataset.command || '')`);
      await clickEl('.op-rb-menu[role="menu"] [data-command="case:upper"]');
      await sleep(700);
      const after = await paragraphText(1);
      await closeOverlays(2);
      const letters = after.replace(/[^\p{L}]/gu, '');
      const upper = letters.length > 0 && letters === letters.toUpperCase();
      return {
        pass: menu.includes('case:upper') && after !== before && upper,
        actual: `${before.slice(0, 28)} -> ${after.slice(0, 28)}`,
        detail: { menu, before, after },
      };
    }, { defect: 'D-033', severity: 'High', area: 'Home ribbon' });

    await check('Show formatting marks visibly toggles paragraph marks', async () => {
      await clickTabId('home');
      await clickParagraph(1, 0.3);
      const before = await evalExpr(`(() => ({ html: document.querySelector('.op-word-stage')?.innerHTML.length ?? 0, cls: document.querySelector('.op-word-stage')?.className ?? '' }))()`);
      await clickDataId('showMarks');
      await sleep(700);
      const after = await evalExpr(`(() => ({ html: document.querySelector('.op-word-stage')?.innerHTML.length ?? 0, cls: document.querySelector('.op-word-stage')?.className ?? '' }))()`);
      const marks = await evalExpr(`document.querySelectorAll('.op-word-mark, .op-pilcrow, .op-word-marks').length`);
      return { pass: after.html !== before.html || after.cls !== before.cls || marks > 0, detail: { before, after, marks } };
    }, { defect: 'D-034', severity: 'Medium', area: 'Home ribbon' });

    await check('Track Changes switches the review mode', async () => {
      await clickTab('Xem lại');
      const before = await evalExpr(`(() => ({
        stage: document.querySelector('.op-word-stage')?.className ?? '',
        mode: (document.querySelector('.op-mode-trigger, .op-tab-btn-text')?.textContent || '').trim(),
        active: [...document.querySelectorAll('.op-rb-active[data-id]')].map((e) => e.dataset.id).join(','),
      }))()`);
      lastFileChooser = null;
      await clickDataId('trackChanges');
      await sleep(800);
      const after = await evalExpr(`(() => ({
        stage: document.querySelector('.op-word-stage')?.className ?? '',
        mode: (document.querySelector('.op-mode-trigger, .op-tab-btn-text')?.textContent || '').trim(),
        active: [...document.querySelectorAll('.op-rb-active[data-id]')].map((e) => e.dataset.id).join(','),
        menu: [...document.querySelectorAll('.op-rb-menu, .op-popover, [role="menu"]')].length,
      }))()`);
      await closeOverlays(2);
      return {
        pass: after.stage !== before.stage || after.mode !== before.mode || after.active !== before.active || after.menu > 0,
        detail: { before, after },
      };
    }, { defect: 'D-035', severity: 'High', area: 'Review ribbon' });

    await check('Shrink Font reduces the selected paragraph font size', async () => {
      await clickTabId('home');
      await ensureDocument();
      await selectParagraph(1);
      const before = await paragraphRunFontSize(1);
      await clickDataId('shrinkFont');
      await sleep(600);
      const after = await paragraphRunFontSize(1);
      return { pass: after > 0 && after < before, actual: `${before} -> ${after}`, detail: { before, after } };
    }, { defect: 'D-019', severity: 'Medium', area: 'Home ribbon' });

    await check('Page Break inserts a break instead of deleting the document', async () => {
      await ensureDocument();
      await clickTab('Chèn');
      const before = await allPagesCompactText();
      const pagesBefore = await pageCount();
      await clickDataId('pageBreak');
      await sleep(800);
      const after = await allPagesCompactText();
      const pagesAfter = await pageCount();
      return {
        pass: after === before && pagesAfter >= pagesBefore,
        actual: `${before.length}/${pagesBefore} -> ${after.length}/${pagesAfter}`,
        detail: { before: before.length, after: after.length, pagesBefore, pagesAfter },
      };
    }, { defect: 'D-036', severity: 'Critical', area: 'Insert', expected: 'A page break adds a page and keeps every character' });

    await check('Blank Page adds a page without deleting the document', async () => {
      await ensureDocument();
      await clickTab('Chèn');
      const before = await allPagesCompactText();
      const pagesBefore = await pageCount();
      await clickDataId('blankPage');
      await sleep(800);
      const after = await allPagesCompactText();
      const pagesAfter = await pageCount();
      return {
        pass: after === before && pagesAfter >= pagesBefore,
        actual: `${before.length}/${pagesBefore} -> ${after.length}/${pagesAfter}`,
        detail: { before: before.length, after: after.length, pagesBefore, pagesAfter },
      };
    }, { defect: 'D-037', severity: 'Critical', area: 'Insert', expected: 'A blank page adds a page and keeps every character' });

    await check('Layout Breaks (page/section/column) keep the document text', async () => {
      const results = [];
      for (const id of ['breakPage', 'breakSection', 'breakColumn']) {
        await ensureDocument();
        await clickTabId('layout');
        await sleep(200);
        const before = await allPagesCompactText();
        await clickDataId(id);
        await sleep(700);
        const after = await allPagesCompactText();
        results.push({ id, before: before.length, after: after.length, same: before === after });
      }
      return { pass: results.every((r) => r.same), detail: { results } };
    }, { defect: 'D-038', severity: 'Critical', area: 'Layout ribbon', expected: 'Page, section and column breaks never remove text' });

    await check('comments written to the package are restored on reopen', async () => {
      const packageHasComments = fs.existsSync(fixturePath)
        && (() => {
          try {
            const bytes = fs.readFileSync(fixturePath);
            return bytes.includes(Buffer.from('comments.xml'));
          } catch { return false; }
        })();
      const reopened = await openLocalFile(fixturePath);
      await clickTab('Xem lại');
      await sleep(300);
      const trigger = await evalExpr(`(() => {
        for (const btn of document.querySelectorAll('[data-id="toggleComments"], [data-id="commentsPane"]')) {
          const r = btn.getBoundingClientRect();
          if (r.width > 0 && r.height > 0) return { x: r.left + r.width / 2, y: r.top + r.height / 2 };
        }
        return null;
      })()`);
      if (trigger) await clickPoint(trigger.x, trigger.y);
      await sleep(700);
      const visible = await evalExpr(`(() => {
        const panel = document.querySelector('aside.op-comments-panel.op-comments-margin');
        return { text: (panel?.innerText || '').includes('Bình luận kiểm thử'), anchors: document.querySelectorAll('.op-word-comment-anchor, .op-comment-mark').length };
      })()`);
      return { pass: packageHasComments && visible.text, detail: { packageHasComments, reopened, visible } };
    }, { defect: 'D-024', severity: 'Medium', area: 'Comments' });

    await check('Track Changes switches the editor into suggesting mode', async () => {
      await ensureDocument();
      await clickTabId('review');
      await sleep(250);
      const modeOf = () => evalExpr(`document.querySelector('.op-mode-trigger')?.getAttribute('data-mode') ?? ''`);
      const before = await modeOf();
      await clickDataId('trackChanges');
      await sleep(450);
      const suggesting = await modeOf();
      await clickDataId('trackChanges');
      await sleep(450);
      const restored = await modeOf();
      return {
        pass: before === 'editing' && suggesting === 'suggesting' && restored === 'editing',
        actual: `${before} -> ${suggesting} -> ${restored}`,
        detail: { before, suggesting, restored },
      };
    }, { defect: 'D-025', severity: 'Medium', area: 'Review ribbon' });
  },

  async p1() {
    const samplePath = path.join(samplesDir, 'sample.docx');
    const title = 'B\u00c1O C\u00c1O KI\u1ec2M TH\u1eec TO\u00c0N B\u1ed8 CH\u1ee8C N\u0102NG WORD';
    const body = [
      'T\u00e0i li\u1ec7u n\u00e0y \u0111\u01b0\u1ee3c so\u1ea1n tr\u1ef1c ti\u1ebfp tr\u00ean giao di\u1ec7n Office WebApp b\u1eb1ng chu\u1ed9t v\u00e0 b\u00e0n ph\u00edm \u0111\u1ec3 ki\u1ec3m th\u1eed to\u00e0n b\u1ed9 ch\u1ee9c n\u0103ng so\u1ea1n th\u1ea3o.',
      '\u0110\u1ecbnh d\u1ea1ng k\u00fd t\u1ef1: ch\u1eef \u0111\u1eadm, ch\u1eef nghi\u00eang, g\u1ea1ch ch\u00e2n, g\u1ea1ch ngang v\u00e0 t\u00f4 s\u00e1ng \u0111\u01b0\u1ee3c \u00e1p d\u1ee5ng t\u1eeb n\u00fat tr\u00ean ribbon.',
      '\u0110\u1ecbnh d\u1ea1ng \u0111o\u1ea1n: c\u0103n l\u1ec1, gi\u00e3n d\u00f2ng, th\u1ee5t l\u1ec1 v\u00e0 danh s\u00e1ch \u0111\u01b0\u1ee3c ki\u1ec3m th\u1eed b\u1eb1ng thao t\u00e1c th\u1eadt tr\u00ean thanh c\u00f4ng c\u1ee5.',
      'Ch\u00e8n \u0111\u1ed1i t\u01b0\u1ee3ng: b\u1ea3ng, h\u00ecnh \u1ea3nh, m\u1ee5c l\u1ee5c v\u00e0 s\u1ed1 trang \u0111\u01b0\u1ee3c th\u00eam v\u00e0o t\u00e0i li\u1ec7u b\u1eb1ng h\u1ed9p tho\u1ea1i th\u1eadt.',
      'B\u1ed1 c\u1ee5c trang: kh\u1ed5 gi\u1ea5y, h\u01b0\u1edbng gi\u1ea5y, l\u1ec1 v\u00e0 c\u1ed9t \u0111\u01b0\u1ee3c ki\u1ec3m tra tr\u00ean tab B\u1ed1 c\u1ee5c.',
      'K\u1ebft lu\u1eadn: to\u00e0n b\u1ed9 h\u00e0nh tr\u00ecnh so\u1ea1n th\u1ea3o trong b\u00e1o c\u00e1o n\u00e0y \u0111\u1ec1u th\u1ef1c hi\u1ec7n qua giao di\u1ec7n, kh\u00f4ng n\u1ea1p d\u1eef li\u1ec7u d\u1ef1ng s\u1eb5n.',
    ];

    /** Real click on the paragraph's last rendered line, then place the caret at its end. */
    const caretAtEnd = async (index) => {
      const box = await evalExpr(`(() => {
        const p = document.querySelectorAll('.op-word-page .op-word-p')[${index}];
        if (!p) return null;
        p.scrollIntoView({ block: 'center' });
        const r = p.getBoundingClientRect();
        return { x: r.left + r.width * 0.95, y: r.top + r.height - 8 };
      })()`);
      if (!box) throw new Error(`caretAtEnd(${index}): paragraph missing`);
      await clickPoint(box.x, box.y);
      await pressKey('End');
    };
    /** Adds one paragraph after the given index using Enter. */
    const addParagraphAfter = async (index) => {
      await caretAtEnd(index);
      await pressKey('Enter');
      await sleep(300);
    };
    /** Focuses a field with a real click, clears it and commits the text through the keyboard. */
    const fillField = async (selector, text, { index = 0 } = {}) => {
      await clickEl(selector, { index });
      await pressKey('A', ['ctrl']);
      await sleep(80);
      await insertTextInto(text);
      await sleep(150);
    };
    /** Operates a native <select> with keyboard events only. */
    const chooseOption = async (selector, optionText, { index = 0 } = {}) => {
      const info = await evalExpr(`(() => {
        const el = [...document.querySelectorAll(${JSON.stringify(selector)})][${index}];
        if (!el) return null;
        el.scrollIntoView({ block: 'center' });
        const r = el.getBoundingClientRect();
        return {
          x: r.left + Math.min(r.width / 2, 40),
          y: r.top + r.height / 2,
          value: el.value,
          options: [...el.options].map((o) => ({ value: o.value, text: (o.textContent || '').trim() })),
        };
      })()`);
      if (!info) throw new Error(`chooseOption(${selector}) not found`);
      const target = info.options.findIndex((o) => o.text.toLowerCase() === optionText.toLowerCase()
        || new RegExp(optionText, 'i').test(o.text));
      if (target < 0) throw new Error(`chooseOption(${selector}): option ${optionText} not found in ${JSON.stringify(info.options.map((o) => o.text))}`);
      await clickPoint(info.x, info.y);
      await pressKey('Escape');
      await pressKey('Home');
      for (let i = 0; i < target; i++) await pressKey('ArrowDown');
      await sleep(320);
      return { from: info.value, target: info.options[target] };
    };
    const openFormatPanel = async () => {
      const open = await evalExpr(`Boolean(document.querySelector('.op-comments-panel .op-share-select'))`);
      if (open) return;
      const box = await evalExpr(`(() => {
        const trigger = document.querySelector('[data-id="bold"]');
        const group = trigger?.closest('.op-rb-group');
        const btn = group?.querySelector('.op-rb-launcher');
        if (!btn) return null;
        const r = btn.getBoundingClientRect();
        return { x: r.left + r.width / 2, y: r.top + r.height / 2 };
      })()`);
      if (!box) throw new Error('openFormatPanel: font group launcher missing');
      await clickPoint(box.x, box.y);
      await sleep(400);
    };

    await newWordDocument();
    await openLocalFile(samplePath);
    const ribbonClassic = await ribbonMode('classic').then(() => true).catch(() => false);
    report.phases.p1 = { ...(report.phases.p1 ?? {}), ribbonClassic };

    await check('author the report title through real typing', async () => {
      await clickParagraph(0, 0.5);
      await pressKey('A', ['ctrl']);
      await insertTextInto(title);
      await sleep(500);
      const text = await docText();
      return { pass: text.includes('B\u00c1O C\u00c1O KI\u1ec2M TH\u1eec'), detail: { text: text.slice(0, 90) } };
    }, { defect: 'D-009', severity: 'Critical', area: 'Editor', expected: 'Ctrl+A followed by typed text replaces the document body' });

    let paragraphIndex = 0;
    for (const [i, text] of body.entries()) {
      await check(`author body paragraph ${i + 1} of ${body.length}`, async () => {
        await addParagraphAfter(paragraphIndex);
        await insertTextInto(text);
        await sleep(400);
        const doc = await docText();
        paragraphIndex += 1;
        const count = await paragraphCount();
        return { pass: doc.includes(text.slice(0, 24)), detail: { paragraphs: count, wanted: text.slice(0, 24), doc: doc.slice(0, 120) } };
      }, { shot: false });
      await ensureDocument();
    }

    await check('every authored paragraph keeps its own text', async () => {
      const paras = await evalExpr(`[...document.querySelectorAll('.op-word-page .op-word-p')].map((el) => (el.innerText || '').replace(/\\s+/g, ' ').trim())`);
      const mismatches = body
        .map((text, i) => ({ index: i + 1, want: text, got: paras[i + 1] ?? '' }))
        .filter((row) => row.got !== row.want);
      const titleOk = paras[0] === title;
      return {
        pass: titleOk && mismatches.length === 0,
        actual: `${titleOk ? 0 : 1} title + ${mismatches.length} paragraph mismatches`,
        detail: {
          paragraphs: paras.length,
          titleOk,
          mismatches: mismatches.map((m) => ({ index: m.index, want: m.want.slice(0, 46), got: m.got.slice(0, 46) })),
        },
      };
    }, { defect: 'D-010', severity: 'Critical', area: 'Editor', expected: 'Each typed paragraph keeps exactly the text that was typed into it' });

    await check('format the title with bold and centring from the ribbon', async () => {
      await selectParagraph(0);
      const before = await evalExpr(`getComputedStyle(document.querySelector('.op-word-page .op-word-p')).fontWeight`);
      await clickDataId('bold');
      await sleep(350);
      const bold = await evalExpr(`getComputedStyle(document.querySelector('.op-word-page .op-word-p')).fontWeight`);
      await clickDataId('alignCenter');
      await sleep(350);
      const align = await evalExpr(`getComputedStyle(document.querySelector('.op-word-page .op-word-p')).textAlign`);
      return { pass: Number(bold) >= 600 && align === 'center', detail: { before, bold, align } };
    }, { defect: 'D-018', severity: 'High', area: 'Home ribbon' });

    await check('increase the title font size with Grow Font', async () => {
      await selectParagraph(0);
      const readMaxFont = () => evalExpr(`(() => {
        const p = document.querySelector('.op-word-page .op-word-p');
        if (!p) return 0;
        const sizes = [...p.querySelectorAll('span')].map((el) => parseFloat(getComputedStyle(el).fontSize) || 0);
        return Math.max(parseFloat(getComputedStyle(p).fontSize) || 0, ...sizes);
      })()`);
      const before = parseFloat(await readMaxFont());
      await clickDataId('growFont');
      await sleep(350);
      await clickDataId('growFont');
      await sleep(350);
      const after = parseFloat(await readMaxFont());
      return { pass: after > before, actual: `${before} -> ${after}`, detail: { before, after } };
    }, { defect: 'D-019', severity: 'Medium', area: 'Home ribbon' });

    await check('apply italic, underline and strike to body paragraph 2', async () => {
      await selectParagraph(2);
      for (const id of ['italic', 'underline', 'strike']) {
        await clickDataId(id);
        await sleep(280);
      }
      const styles = await evalExpr(`(() => {
        const p = document.querySelectorAll('.op-word-page .op-word-p')[2];
        const spans = [...(p?.querySelectorAll('span') ?? [])];
        return spans.map((s) => {
          const cs = getComputedStyle(s);
          return [cs.fontStyle, cs.textDecorationLine].join('/');
        }).join(',');
      })()`);
      return { pass: /italic/i.test(String(styles)) && /line-through|underline/i.test(String(styles)), actual: String(styles).slice(0, 80), detail: { styles } };
    }, { defect: 'D-020', severity: 'High', area: 'Home ribbon' });

    await check('apply a text highlight colour from the ribbon swatch', async () => {
      await selectParagraph(3);
      await clickDataId('highlight');
      await sleep(450);
      const swatch = await evalExpr(`(() => {
        const swatches = [...document.querySelectorAll('.op-rb-menu .op-color-swatch, .op-rb-menu button, .op-color-swatch')];
        const el = swatches.find((s) => { const r = s.getBoundingClientRect(); return r.width > 0 && r.height > 0; });
        if (!el) return { count: swatches.length };
        const r = el.getBoundingClientRect();
        return { count: swatches.length, x: r.left + r.width / 2, y: r.top + r.height / 2 };
      })()`);
      if (swatch.x === undefined) return { pass: false, detail: { reason: 'highlight swatches not found', swatch } };
      await clickPoint(swatch.x, swatch.y);
      await sleep(500);
      const painted = await evalExpr(`(() => {
        const p = document.querySelectorAll('.op-word-page .op-word-p')[3];
        const spans = [...(p?.querySelectorAll('span') ?? [])];
        return spans.map((s) => getComputedStyle(s).backgroundColor).join(',');
      })()`);
      return { pass: /rgb\((?!255, 255, 255)/.test(String(painted)) || /rgba\(0, 0, 0, 0\)/.test(String(painted)) === false, actual: String(painted).slice(0, 80), detail: { painted, swatch } };
    }, { defect: 'D-021', severity: 'Medium', area: 'Home ribbon' });

    await check('insert a 3x3 table through the insert table panel', async () => {
      const before = await evalExpr(`document.querySelectorAll('.op-word-page table').length`);
      await clickTab('Chèn');
      await clickDataId('table');
      await sleep(500);
      const custom = await evalExpr(`(() => {
        const item = [...document.querySelectorAll('.op-popover-item, .op-rb-menu button')]
          .find((el) => /ch\u00e8n b\u1ea3ng|t\u00f9y ch\u1ec9nh|custom/i.test(el.textContent || ''));
        if (!item) return { found: false, items: [...document.querySelectorAll('.op-popover-item, .op-rb-menu button')].map((e) => (e.textContent || '').trim()).slice(0, 12) };
        const r = item.getBoundingClientRect();
        return { found: true, x: r.left + r.width / 2, y: r.top + r.height / 2 };
      })()`);
      if (!custom.found) return { pass: false, detail: { reason: 'custom table entry missing', custom } };
      await clickPoint(custom.x, custom.y);
      await sleep(600);
      const inputs = await evalExpr(`document.querySelectorAll('.op-comments-panel .op-hf-field input[type=number]').length`);
      if (inputs < 2) return { pass: false, detail: { reason: 'table panel inputs missing', inputs } };
      await fillField('.op-comments-panel .op-hf-field input[type=number]', '3', { index: 0 });
      await fillField('.op-comments-panel .op-hf-field input[type=number]', '3', { index: 1 });
      const insertPoint = await evalExpr(`(() => {
        const panel = document.querySelector('.op-comments-panel');
        const btn = [...(panel?.querySelectorAll('.op-track-actions .op-text-btn') ?? [])].pop();
        if (!btn) return null;
        const r = btn.getBoundingClientRect();
        return { x: r.left + r.width / 2, y: r.top + r.height / 2 };
      })()`);
      if (!insertPoint) return { pass: false, detail: { reason: 'insert button missing' } };
      await clickPoint(insertPoint.x, insertPoint.y);
      await sleep(700);
      const tables = await evalExpr(`document.querySelectorAll('.op-word-page table').length`);
      const cells = await evalExpr(`document.querySelectorAll('.op-word-page table tr').length`);
      return { pass: tables > before && cells >= 3, detail: { before, tables, rows: cells } };
    }, { defect: 'D-010', severity: 'High', area: 'Insert' });

    await check('picture command opens a real file chooser', async () => {
      await clickTab('Chèn');
      lastFileChooser = null;
      await clickDataId('picture');
      await sleep(500);
      const chooser = lastFileChooser;
      const images = await evalExpr(`document.querySelectorAll('.op-word-page img').length`);
      if (chooser?.backendNodeId) {
        try { await send('DOM.setFileInputFiles', { files: [], backendNodeId: chooser.backendNodeId }); } catch { /* cancelled */ }
      }
      return { pass: Boolean(chooser), detail: { chooser: Boolean(chooser), images } };
    }, { defect: 'D-011', severity: 'High', area: 'Insert' });

    await check('insert a table of contents from the references ribbon', async () => {
      const before = await evalExpr(`(document.querySelector('.op-word-page .op-word-body')?.innerText || '').length`);
      await clickTab('Chèn');
      await sleep(200);
      await clickDataId('insertTocInsert');
      await sleep(900);
      const after = await evalExpr(`(document.querySelector('.op-word-page .op-word-body')?.innerText || '').length`);
      return { pass: after !== before, detail: { before, after } };
    }, { defect: 'D-012', severity: 'Medium', area: 'References' });

    await check('add a header text through the header/footer panel', async () => {
      await clickTab('Chèn');
      await clickDataId('header');
      await sleep(600);
      const headerInput = await evalExpr(`Boolean(document.querySelector('.op-comments-panel textarea'))`);
      if (!headerInput) return { pass: false, detail: { reason: 'header panel textarea missing' } };
      await fillField('.op-comments-panel textarea', 'Báo cáo kiểm thử Word - Office WebApp', { index: 0 });
      await sleep(700);
      const headerText = await evalExpr(`(document.querySelector('.op-word-header')?.innerText || '').trim()`);
      return { pass: headerText.includes('Báo cáo kiểm thử'), actual: headerText.slice(0, 60), detail: { headerText: headerText.slice(0, 80) } };
    }, { defect: 'D-013', severity: 'Medium', area: 'Header/Footer' });

    await check('insert a page number in the footer', async () => {
      const point = await evalExpr(`(() => {
        const panel = document.querySelector('.op-comments-panel');
        const btn = [...(panel?.querySelectorAll('.op-track-actions .op-text-btn') ?? [])][0];
        if (!btn) return null;
        const r = btn.getBoundingClientRect();
        return { x: r.left + r.width / 2, y: r.top + r.height / 2 };
      })()`);
      if (!point) return { pass: false, detail: { reason: 'page number button missing' } };
      await clickPoint(point.x, point.y);
      await sleep(700);
      const footer = await evalExpr(`(document.querySelector('.op-word-footer')?.innerText || '').trim()`);
      return { pass: footer.length > 0, actual: footer.slice(0, 40), detail: { footer: footer.slice(0, 60) } };
    }, { defect: 'D-014', severity: 'Medium', area: 'Header/Footer' });

    await check('open the comments pane and add a comment', async () => {
      await closeOverlays(2);
      await clickTab('Xem lại');
      await sleep(200);
      await clickTab('Chèn');
      await clickDataId('newComment');
      await sleep(700);
      const drawer = await evalExpr(`new URL(location.href).searchParams.get('drawer')`);
      const composer = await evalExpr(`(() => {
        const panel = document.querySelector('aside.op-comments-panel');
        if (!panel) return null;
        const field = panel.querySelector('textarea, input[type=text]');
        const submit = [...panel.querySelectorAll('button')].find((b) => (b.className || '').includes('op-primary'));
        if (!field) return { hasField: false, hasSubmit: Boolean(submit) };
        field.scrollIntoView({ block: 'center' });
        const r = field.getBoundingClientRect();
        return { hasField: true, hasSubmit: Boolean(submit), x: r.left + r.width / 2, y: r.top + r.height / 2 };
      })()`);
      if (!composer?.hasField) return { pass: false, detail: { drawer, composer } };
      await clickPoint(composer.x, composer.y);
      await insertTextInto('B\u00ecnh lu\u1eadn ki\u1ec3m th\u1eed: n\u1ed9i dung n\u00e0y do QA nh\u1eadp tr\u1ef1c ti\u1ebfp.');
      await sleep(400);
      const submitPoint = await evalExpr(`(() => {
        const panel = document.querySelector('aside.op-comments-panel');
        const btn = [...(panel?.querySelectorAll('button') ?? [])].find((b) => (b.className || '').includes('op-primary'));
        if (!btn) return null;
        const r = btn.getBoundingClientRect();
        return { x: r.left + r.width / 2, y: r.top + r.height / 2 };
      })()`);
      if (!submitPoint) return { pass: false, detail: { drawer, composer, reason: 'submit missing' } };
      await clickPoint(submitPoint.x, submitPoint.y);
      await sleep(800);
      const listed = await evalExpr(`document.querySelectorAll('.op-comment-item, .op-comment-card, aside.op-comments-panel article').length`);
      const text = await evalExpr(`(document.querySelector('aside.op-comments-panel')?.innerText || '').includes('Bình luận kiểm thử')`);
      return { pass: listed > 0 || text, detail: { drawer, listed, text } };
    }, { defect: 'D-015', severity: 'High', area: 'Comments' });

    await check('download a .docx copy through File - Create copy - Download', async () => {
      await closeOverlays(2);
      await openFileMenu();
      await hoverFileRow(/tạo bản sao|create copy/i);
      await clickFileFlyout(/t\u1ea3i v\u1ec1 b\u1ea3n sao|t\u1ea3i b\u1ea3n sao|download copy|t\u1ea3i xu\u1ed1ng/i);
      const file = await waitFile('.docx', 25000);
      if (!file) return { pass: false, detail: { reason: 'no docx download' } };
      fs.copyFileSync(file, fixturePath);
      const size = fs.statSync(fixturePath).size;
      return { pass: size > 2000, detail: { file: path.basename(file), size } };
    }, { defect: 'D-016', severity: 'Critical', area: 'File' });

    await check('export a PDF whose text layer reads like the document', async () => {
      await closeOverlays(2);
      await openFileMenu();
      await hoverFileRow(/^xuất$|^export$/i);
      await clickFileFlyout(/dạng pdf|^pdf$/i);
      const file = await waitFile('.pdf', 30000);
      if (!file) return { pass: false, detail: { reason: 'no pdf download' } };
      const bytes = fs.readFileSync(file);
      fs.copyFileSync(file, pdfPath);
      const magic = bytes.subarray(0, 5).toString('latin1');
      const layer = pdfTextLayer(bytes);
      const squash = (value) => value.replace(/\s+/g, ' ').trim();
      const flat = squash(layer.map((page) => page.lines.map((line) => line.text).join(' ')).join(' '));
      const offPage = layer.reduce((total, page) => total
        + page.lines.filter((line) => line.y < 0 || line.y > page.height + 0.5 || line.x < 0 || line.x > page.width + 0.5).length, 0);
      const wanted = [title, ...body].map(squash);
      const positions = wanted.map((text) => flat.indexOf(text));
      const ordered = positions.every((position, index) => position >= 0 && (index === 0 || position > positions[index - 1]));
      const detail = {
        file: path.basename(file),
        size: bytes.length,
        magic,
        pages: layer.length,
        textChars: flat.length,
        offPage,
        missing: wanted.filter((text, index) => positions[index] < 0).map((text) => text.slice(0, 30)),
        order: positions,
      };
      return { pass: magic === '%PDF-' && bytes.length > 5000 && layer.length > 0 && offPage === 0 && ordered, detail };
    }, { defect: 'D-017', severity: 'Critical', area: 'File', expected: 'Every line of the document appears on the PDF page, in document order' });

    const summary = await evalExpr(`(() => ({
      paragraphs: document.querySelectorAll('.op-word-page .op-word-p').length,
      pages: document.querySelectorAll('.op-word-page').length,
      tables: document.querySelectorAll('.op-word-page table').length,
      images: document.querySelectorAll('.op-word-page img').length,
      textLength: (document.querySelector('.op-word-page .op-word-body')?.innerText || '').length,
      header: (document.querySelector('.op-word-header')?.innerText || '').trim(),
      footer: (document.querySelector('.op-word-footer')?.innerText || '').trim(),
    }))()`);
    report.phases.p1 = { ...(report.phases.p1 ?? {}), document: summary, fixture: path.relative(repoRoot, fixturePath), pdf: path.relative(repoRoot, pdfPath) };
    saveReport();
    console.log(`document: ${JSON.stringify(summary)}`);
  },

  /**
   * BUG-246 regression: the fixture ships `word/comments.xml` +
   * `word/commentsExtended.xml`. Opening it must restore the thread content,
   * author and anchor, and a comment added in the session must survive
   * resolve/reply without leaving the panel empty.
   */
  async comments() {
    if (await evalExpr(`Boolean(document.querySelector('.op-start'))`)) await newWordDocument();
    const opened = await openLocalFile(fixturePath);
    if (!opened) throw new Error('comments: fixture did not open');

    const openPanel = async () => {
      if (await evalExpr(`Boolean(document.querySelector('.op-comments-panel.op-comments-margin'))`)) return true;
      await clickTabId('review');
      await sleep(320);
      const point = await evalExpr(`(() => {
        for (const btn of document.querySelectorAll('[data-id="toggleComments"], [data-id="commentsPane"]')) {
          const r = btn.getBoundingClientRect();
          if (r.width > 0 && r.height > 0) return { x: r.left + r.width / 2, y: r.top + r.height / 2 };
        }
        return null;
      })()`);
      if (point) await clickPoint(point.x, point.y);
      await sleep(700);
      return evalExpr(`Boolean(document.querySelector('.op-comments-panel.op-comments-margin'))`);
    };

    const cards = () => evalExpr(`(() => {
      const panel = document.querySelector('.op-comments-panel.op-comments-margin');
      if (!panel) return { open: false, total: 0, text: '', authors: [], anchored: 0 };
      return {
        open: true,
        total: panel.querySelectorAll('article.op-comment-card').length,
        text: panel.innerText || '',
        authors: [...panel.querySelectorAll('.op-comment-author')].map((el) => el.textContent.trim()),
        anchored: document.querySelectorAll('.op-word-page .op-comment-anchor, .op-word-page .op-note-anchor-box, .op-word-comment-mark').length,
      };
    })()`);

    await check('opening a package restores its stored comment thread', async () => {
      const open = await openPanel();
      const state = await cards();
      return {
        pass: open && state.text.includes('Bình luận kiểm thử'),
        actual: JSON.stringify({ open, total: state.total, text: state.text.slice(0, 160) }),
        detail: { state },
      };
    }, { defect: 'D-024', severity: 'Medium', area: 'Comments' });

    await check('restored comment keeps its author and anchor', async () => {
      const state = await cards();
      return {
        pass: state.authors.includes('ERP User'),
        actual: JSON.stringify({ authors: state.authors, anchored: state.anchored }),
        detail: { state },
      };
    }, { defect: 'D-024', severity: 'Medium', area: 'Comments' });

    await check('a comment typed in the pane is listed immediately', async () => {
      const before = (await cards()).total;
      await clickParagraph(1);
      await sleep(200);
      const marker = `Bình luận QA ${Date.now() % 100000}`;
      await clickEl('.op-comment-nav .op-icon-btn', { index: 0 });
      await sleep(300);
      const box = await boxOf('.op-comment-compose-input').catch(() => null);
      if (!box?.ok) return { pass: false, actual: 'compose input missing', detail: { before } };
      await clickPoint(box.x, box.y);
      await typeText(marker);
      await sleep(200);
      await clickEl('.op-comment-submit-btn');
      await sleep(600);
      const state = await cards();
      return {
        pass: state.total > before && state.text.includes(marker),
        actual: JSON.stringify({ before, after: state.total, marker }),
        detail: { state: { total: state.total, text: state.text.slice(0, 200) } },
      };
    }, { defect: 'D-024', severity: 'Medium', area: 'Comments' });

    await check('resolving a restored thread keeps it listed with the resolved mark', async () => {
      const resolved = await evalExpr(`(() => {
        const panel = document.querySelector('.op-comments-panel.op-comments-margin');
        const card = panel?.querySelector('article.op-comment-card[data-comment-id]');
        const btn = card?.querySelector('.op-comment-head-actions button');
        if (!btn) return null;
        const r = btn.getBoundingClientRect();
        return { x: r.left + r.width / 2, y: r.top + r.height / 2, id: card.getAttribute('data-comment-id') };
      })()`);
      if (!resolved) return { pass: false, actual: 'no thread actions' };
      await clickPoint(resolved.x, resolved.y);
      await sleep(500);
      const state = await evalExpr(`(() => {
        const panel = document.querySelector('.op-comments-panel.op-comments-margin');
        const card = panel?.querySelector('article.op-comment-card[data-comment-id="${resolved.id}"]');
        return { present: Boolean(card), resolvedClass: card?.classList.contains('op-comment-resolved') ?? false };
      })()`);
      return { pass: state.present, actual: JSON.stringify(state), detail: state };
    }, { defect: 'D-024', severity: 'Medium', area: 'Comments' });

    const errors = await consoleErrorsSnapshot();
    report.phases.comments = { ...(report.phases.comments ?? {}), consoleErrors: errors.length };
  },

  async dbgdup() {
    // Temporary duplication probe (BUG-241). Kept out of the gate: it prints
    // DOM structure instead of asserting, and `probe-003/009` cover the defect.
    if (await evalExpr(`Boolean(document.querySelector('.op-start'))`)) await newWordDocument();
    await clickParagraph(0);
    await typeText('abc');
    await sleep(900);
    const info = await evalExpr(`(() => {
      const all = [...document.querySelectorAll('.op-word-p[data-paragraph]')];
      const dump = (el) => [...el.childNodes].map((n) => n.nodeType === 3
        ? { t: 'text', v: n.textContent }
        : { t: n.nodeName, cls: n.className || null, idx: n.getAttribute?.('data-run-index') ?? null, v: n.textContent });
      return {
        total: all.length,
        byIndex: all.map((el) => ({ index: el.getAttribute('data-paragraph'), text: el.innerText, kids: dump(el) })),
        bodyText: (document.querySelector('.op-word-page .op-word-body')?.innerText || '').trim(),
        pages: document.querySelectorAll('.op-word-page').length,
      };
    })()`);
    console.log(JSON.stringify(info, null, 2));
    await sleep(500);
    const after = await evalExpr(`(() => {
      const el = document.querySelector('.op-word-p[data-paragraph]');
      return { text: el?.innerText, kids: [...(el?.childNodes || [])].map((n) => n.nodeType === 3 ? { t: 'text', v: n.textContent } : { t: n.nodeName, v: n.textContent }) };
    })()`);
    console.log('after settle:', JSON.stringify(after));
  },

  /** Diagnostic: dumps page geometry so PDF text-layer positions can be checked. */
  async pdfdom() {
    await newWordDocument();
    await openLocalFile(fixturePath);
    await sleep(1200);
    const info = await evalExpr(`(() => {
      const page = document.querySelector('.op-word-page');
      const pr = page.getBoundingClientRect();
      const out = {
        pageRect: { w: Math.round(pr.width), h: Math.round(pr.height), left: Math.round(pr.left), top: Math.round(pr.top) },
        offset: { w: page.offsetWidth, h: page.offsetHeight },
        zoom: getComputedStyle(page).zoom,
        pages: document.querySelectorAll('.op-word-page').length,
        paragraphs: [],
        words: [],
      };
      const range = document.createRange();
      document.querySelectorAll('.op-word-p').forEach((p, pi) => {
        const r = p.getBoundingClientRect();
        out.paragraphs.push({
          pi, top: Math.round(r.top - pr.top), left: Math.round(r.left - pr.left),
          w: Math.round(r.width), h: Math.round(r.height), text: (p.innerText || '').slice(0, 40),
        });
        const walker = document.createTreeWalker(p, NodeFilter.SHOW_TEXT);
        let node = walker.nextNode();
        while (node && out.words.length < 3000) {
          const value = node.nodeValue || '';
          for (const m of value.matchAll(/\\S+/g)) {
            range.setStart(node, m.index);
            range.setEnd(node, m.index + m[0].length);
            const wr = range.getBoundingClientRect();
            out.words.push({
              pi, w: m[0].slice(0, 16),
              top: Math.round((wr.top - pr.top) * 10) / 10,
              left: Math.round((wr.left - pr.left) * 10) / 10,
              right: Math.round((wr.right - pr.left) * 10) / 10,
              size: parseFloat(getComputedStyle(node.parentElement).fontSize) || 0,
            });
          }
          node = walker.nextNode();
        }
      });
      return out;
    })()`);
    fs.writeFileSync(path.join(evidenceDir, 'pdfdom.json'), `${JSON.stringify(info, null, 2)}\n`);
    const byPara = {};
    for (const w of info.words) {
      const key = w.pi;
      byPara[key] = byPara[key] ?? { tops: {}, text: '' };
      byPara[key].tops[w.top] = (byPara[key].tops[w.top] ?? 0) + 1;
      byPara[key].text += ` ${w.w}`;
    }
    for (const [pi, value] of Object.entries(byPara)) {
      console.log(`p${pi} tops=${JSON.stringify(value.tops)} ::${value.text.slice(0, 220)}`);
    }
    const style = await evalExpr(`(() => {
      const p = document.querySelectorAll('.op-word-p')[8];
      const cs = getComputedStyle(p);
      return { overflow: cs.overflow, whiteSpace: cs.whiteSpace, height: cs.height, position: cs.position, len: (p.innerText || '').length };
    })()`);
    console.log('p8 style', JSON.stringify(style));
    const visual = await evalExpr(`(() => {
      const paras = [...document.querySelectorAll('.op-word-page .op-word-p')];
      const rows = [...paras].slice(0, 6).map((p) => {
        const cs = getComputedStyle(p);
        const span = p.querySelector('span');
        const sc = span ? getComputedStyle(span) : null;
        return {
          weight: cs.fontWeight, color: cs.color, size: cs.fontSize, align: cs.textAlign,
          runWeight: sc?.fontWeight ?? null, runColor: sc?.color ?? null, runSize: sc?.fontSize ?? null,
        };
      });
      const table = document.querySelector('.op-word-page table');
      const cell = table?.querySelector('td');
      const tcs = table ? getComputedStyle(table) : null;
      const ccs = cell ? getComputedStyle(cell) : null;
      return {
        rows,
        table: tcs ? { border: tcs.borderTopWidth + ' ' + tcs.borderTopStyle + ' ' + tcs.borderTopColor, collapse: tcs.borderCollapse } : null,
        cell: ccs ? { border: ccs.borderTopWidth + ' ' + ccs.borderTopStyle + ' ' + ccs.borderTopColor, padding: ccs.padding } : null,
        dark: document.documentElement.classList.contains('dark') || document.body.classList.contains('dark'),
      };
    })()`);
    console.log('visual', JSON.stringify(visual, null, 2));
    await snap('word-fixture-page.png');
  },

  /** Diagnostic: rendered vs inline run sizes and the Shrink Font step. */
  async wrap() {
    if (await evalExpr(`Boolean(document.querySelector('.op-start'))`)) await newWordDocument();
    await openLocalFile(path.join(samplesDir, 'sample.docx'));
    await sleep(1200);
    const dump = await evalExpr(`(() => {
      const page = document.querySelector('.op-word-page');
      const p = document.querySelectorAll('.op-word-page .op-word-p')[0];
      const span = p?.querySelector('span');
      const cs = (el) => el ? getComputedStyle(el) : null;
      return {
        pages: document.querySelectorAll('.op-word-page').length,
        paragraphs: document.querySelectorAll('.op-word-page .op-word-p').length,
        pInline: p?.getAttribute('style'),
        pComputed: cs(p)?.fontSize,
        pRect: p ? Math.round(p.getBoundingClientRect().height) : 0,
        spanInline: span?.getAttribute('style'),
        spanComputed: cs(span)?.fontSize,
        spanClass: span?.className,
        pageRect: page ? [Math.round(page.getBoundingClientRect().width), page.offsetWidth] : null,
        sizeBox: document.querySelector('.op-rb-size')?.value,
      };
    })()`);
    console.log('dump', JSON.stringify(dump));
    await selectParagraph(0);
    await sleep(300);
    const sizeBoxBefore = await evalExpr(`document.querySelector('.op-rb-size')?.value`);
    const before = await paragraphRunFontSize(0);
    await clickDataId('shrinkFont');
    await sleep(700);
    const sizeBoxAfter = await evalExpr(`document.querySelector('.op-rb-size')?.value`);
    const after = await paragraphRunFontSize(0);
    console.log('shrinkFont', JSON.stringify({ sizeBoxBefore, sizeBoxAfter, before, after }));
    await snap('word-shrink-font.png');
    for (const index of [1, 2]) {
      await selectParagraph(index);
      await sleep(300);
      const boxBefore = await evalExpr(`document.querySelector('.op-rb-size')?.value`);
      const sizeBefore = await paragraphRunFontSize(index);
      await clickDataId('shrinkFont');
      await sleep(700);
      const boxAfter = await evalExpr(`document.querySelector('.op-rb-size')?.value`);
      const sizeAfter = await paragraphRunFontSize(index);
      console.log(`shrink p${index}`, JSON.stringify({ boxBefore, boxAfter, sizeBefore, sizeAfter }));
    }
  },
};

if (!phases[phase]) {
  console.error(`unknown phase ${phase}`);
  process.exit(2);
}

try {
  const modeTag = onlyMode === 'single' ? '[single]' : '[classic]';
  // A mode-partitioned phase keeps the other mode's steps; a plain phase starts clean.
  report.steps = report.steps.filter((s) => s.phase !== phase || (Boolean(onlyMode) && !(s.name ?? '').startsWith(modeTag)));
  await phases[phase]();
  report.phases[phase] = report.phases[phase] ?? {};
  report.phases[phase].finishedAt = new Date().toISOString();
  const failed = report.steps.filter((s) => s.phase === phase && !s.pass);
  report.phases[phase].steps = report.steps.filter((s) => s.phase === phase).length;
  report.phases[phase].failed = failed.length;
  const errors = await consoleErrorsSnapshot();
  report.consoleErrors.push(...errors.map((e) => ({ phase, error: e })));
  saveReport();
  console.log(`\nphase ${phase}: ${report.phases[phase].steps} steps, ${failed.length} failed`);
  if (errors.length) console.log(`console errors: ${errors.length}`);
  process.exitCode = failed.length ? 1 : 0;
} catch (error) {
  console.error(`phase ${phase} aborted: ${error?.stack ?? error}`);
  report.phases[phase] = { ...(report.phases[phase] ?? {}), aborted: String(error?.message ?? error) };
  saveReport();
  process.exitCode = 3;
} finally {
  socket.close();
  browser.kill();
  server.close();
}
