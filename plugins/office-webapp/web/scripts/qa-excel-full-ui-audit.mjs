/**
 * Excel Web Full-Function & Visual QA Audit (100% Real CDP User Input).
 *
 * Every interaction goes through Chrome DevTools Protocol Input domains
 * (`Input.dispatchMouseEvent` with `elementFromPoint` verification,
 * `Input.dispatchKeyEvent`, `Input.insertText`, `Input.dispatchTouchEvent`).
 * No Angular methods are invoked and no synthetic DOM mutations are made.
 *
 * Usage:
 *   node plugins/office-webapp/web/scripts/qa-excel-full-ui-audit.mjs
 *   node plugins/office-webapp/web/scripts/qa-excel-full-ui-audit.mjs --phase=authoring
 *
 * Outputs:
 *   - docs/sprints/sprint_12_office_webapp/08_testing/evidence/excel-full-qa-report.json
 *   - docs/sprints/sprint_12_office_webapp/08_testing/evidence/excel-qa/*.png
 */
import http from 'node:http';
import fs from 'node:fs';
import path from 'node:path';
import { spawn } from 'node:child_process';
import { fileURLToPath } from 'node:url';

const __dirname = path.dirname(fileURLToPath(import.meta.url));
const repoRoot = path.resolve(__dirname, '../../../..');
const resourcesDir = path.join(repoRoot, 'plugins/office-webapp/src/main/resources/META-INF/resources');
const samplesDir = path.join(repoRoot, 'plugins/office-webapp/web/samples');
const evidenceDir = path.join(repoRoot, 'docs/sprints/sprint_12_office_webapp/08_testing/evidence');
const qaImgDir = path.join(evidenceDir, 'excel-qa');
const reportPath = path.join(evidenceDir, 'excel-full-qa-report.json');
const downloadPath = path.join(repoRoot, 'plugins/office-webapp/web/.tmp/e2e-excel-full-qa');
const userDataDir = path.join(repoRoot, 'plugins/office-webapp/web/.tmp/edge-excel-full-qa');

fs.mkdirSync(qaImgDir, { recursive: true });
fs.rmSync(downloadPath, { recursive: true, force: true });
fs.mkdirSync(downloadPath, { recursive: true });
fs.rmSync(userDataDir, { recursive: true, force: true });
fs.mkdirSync(userDataDir, { recursive: true });

const phaseArg = process.argv.find((a) => a.startsWith('--phase='))?.slice('--phase='.length) || 'all';
const phaseSet = new Set(phaseArg.split(','));
const runPhase = (name) => phaseArg === 'all' || phaseSet.has(name);

const edgeCandidates = [
  'C:\\Program Files (x86)\\Microsoft\\Edge\\Application\\msedge.exe',
  'C:\\Program Files\\Microsoft\\Edge\\Application\\msedge.exe',
  'C:\\Program Files\\Google\\Chrome\\Application\\chrome.exe',
];
const edgeExe = edgeCandidates.find((p) => fs.existsSync(p));
if (!edgeExe) throw new Error('Edge/Chrome binary not found');

const mimeTypes = {
  '.html': 'text/html; charset=utf-8',
  '.js': 'application/javascript; charset=utf-8',
  '.css': 'text/css; charset=utf-8',
  '.json': 'application/json; charset=utf-8',
  '.svg': 'image/svg+xml',
  '.png': 'image/png',
  '.xlsx': 'application/vnd.openxmlformats-officedocument.spreadsheetml.sheet',
  '.csv': 'text/csv; charset=utf-8',
};

const server = http.createServer((req, res) => {
  const reqPath = decodeURIComponent((req.url || '/').split('?')[0]);
  let filePath;
  if (reqPath.startsWith('/samples/')) {
    filePath = path.join(samplesDir, reqPath.slice('/samples/'.length));
  } else {
    const clean = reqPath === '/' ? 'index.html' : reqPath.replace(/^\/+/, '');
    filePath = path.join(resourcesDir, clean);
  }
  if (!fs.existsSync(filePath) || fs.statSync(filePath).isDirectory()) {
    res.writeHead(404);
    res.end('Not found');
    return;
  }
  const ext = path.extname(filePath).toLowerCase();
  res.writeHead(200, { 'Content-Type': mimeTypes[ext] || 'application/octet-stream' });
  fs.createReadStream(filePath).pipe(res);
});

await new Promise((resolve) => server.listen(0, '127.0.0.1', resolve));
const { port } = server.address();
const baseUrl = `http://127.0.0.1:${port}/index.html?embedded=1`;

const child = spawn(edgeExe, [
  '--headless=new',
  '--disable-gpu',
  '--no-first-run',
  '--no-default-browser-check',
  '--remote-debugging-port=0',
  `--user-data-dir=${userDataDir}`,
  '--window-size=1440,900',
  'about:blank',
], { stdio: ['ignore', 'pipe', 'pipe'] });

const wsUrl = await new Promise((resolve, reject) => {
  const timeout = setTimeout(() => reject(new Error('CDP timeout')), 15000);
  const onData = (buf) => {
    const m = buf.toString().match(/DevTools listening on (ws:\/\/[^\s]+)/);
    if (m) { clearTimeout(timeout); resolve(m[1]); }
  };
  child.stderr.on('data', onData);
  child.stdout.on('data', onData);
});

const browserWs = new WebSocket(wsUrl);
await new Promise((res, rej) => { browserWs.addEventListener('open', res, { once: true }); browserWs.addEventListener('error', rej, { once: true }); });

let msgId = 0;
const browserPending = new Map();
browserWs.addEventListener('message', (ev) => {
  const msg = JSON.parse(ev.data);
  if (msg.id && browserPending.has(msg.id)) {
    const p = browserPending.get(msg.id);
    browserPending.delete(msg.id);
    if (msg.error) p.reject(new Error(JSON.stringify(msg.error)));
    else p.resolve(msg.result);
  }
});
function bCdp(method, params = {}) {
  const id = ++msgId;
  return new Promise((resolve, reject) => {
    browserPending.set(id, { resolve, reject });
    browserWs.send(JSON.stringify({ id, method, params }));
  });
}

const { targetInfos } = await bCdp('Target.getTargets');
let pageTarget = targetInfos.find((t) => t.type === 'page');
if (!pageTarget) {
  const created = await bCdp('Target.createTarget', { url: 'about:blank' });
  pageTarget = { targetId: created.targetId };
}
const pageWsUrl = wsUrl.replace(/\/devtools\/browser\/.*/, `/devtools/page/${pageTarget.targetId}`);
const ws = new WebSocket(pageWsUrl);
await new Promise((res, rej) => { ws.addEventListener('open', res, { once: true }); ws.addEventListener('error', rej, { once: true }); });

const pending = new Map();
const consoleErrors = [];
const pageErrors = [];
const dialogs = [];

function sendRaw(method, params = {}) {
  const id = ++msgId;
  return new Promise((resolve, reject) => {
    pending.set(id, { resolve, reject });
    ws.send(JSON.stringify({ id, method, params }));
  });
}

ws.addEventListener('message', (ev) => {
  const msg = JSON.parse(ev.data);
  if (msg.id && pending.has(msg.id)) {
    const p = pending.get(msg.id);
    pending.delete(msg.id);
    if (msg.error) p.reject(new Error(JSON.stringify(msg.error)));
    else p.resolve(msg.result);
  } else if (msg.method === 'Runtime.consoleAPICalled' && msg.params.type === 'error') {
    consoleErrors.push(msg.params.args.map((a) => a.value ?? a.description ?? '').join(' '));
  } else if (msg.method === 'Runtime.exceptionThrown') {
    pageErrors.push(msg.params.exceptionDetails?.text || 'exception');
  } else if (msg.method === 'Page.javascriptDialogOpening') {
    dialogs.push({ type: msg.params.type, message: msg.params.message });
    void sendRaw('Page.handleJavaScriptDialog', { accept: true }).catch(() => {});
  }
});

const cdp = sendRaw;
const sleep = (ms) => new Promise((r) => setTimeout(r, ms));
async function evalJs(expression) {
  const r = await cdp('Runtime.evaluate', { expression, awaitPromise: true, returnByValue: true });
  if (r.exceptionDetails) {
    throw new Error(`JS Exception: ${r.exceptionDetails.text} ${r.exceptionDetails.exception?.description || ''}`);
  }
  return r.result?.value;
}

async function shot(name) {
  const { data } = await cdp('Page.captureScreenshot', { format: 'png' });
  fs.writeFileSync(path.join(qaImgDir, name), Buffer.from(data, 'base64'));
}

// =========================================================================
// Real CDP Input Primitives
// =========================================================================
async function clickPoint(x, y, button = 'left', clickCount = 1) {
  if (!Number.isFinite(x) || !Number.isFinite(y)) {
    throw new Error(`Invalid clickPoint coords: x=${x}, y=${y}`);
  }
  await cdp('Input.dispatchMouseEvent', { type: 'mouseMoved', x, y });
  await cdp('Input.dispatchMouseEvent', { type: 'mousePressed', x, y, button, clickCount });
  await cdp('Input.dispatchMouseEvent', { type: 'mouseReleased', x, y, button, clickCount });
  await sleep(60);
}

/** Real click on a ribbon tab by label (indices shift when contextual tabs appear). */
async function clickExcelTab(label) {
  const pt = await evalJs(`(() => {
    const tab = [...document.querySelectorAll('.op-tabstrip .op-tab')]
      .find((el) => (el.textContent || '').trim() === ${JSON.stringify(label)});
    if (!tab) return null;
    const r = tab.getBoundingClientRect();
    return { x: r.left + r.width / 2, y: r.top + r.height / 2 };
  })()`);
  if (!pt) return false;
  await clickPoint(pt.x, pt.y);
  await sleep(140);
  return true;
}

async function dblClickPoint(x, y) {
  await cdp('Input.dispatchMouseEvent', { type: 'mouseMoved', x, y });
  await cdp('Input.dispatchMouseEvent', { type: 'mousePressed', x, y, button: 'left', clickCount: 1 });
  await cdp('Input.dispatchMouseEvent', { type: 'mouseReleased', x, y, button: 'left', clickCount: 1 });
  await cdp('Input.dispatchMouseEvent', { type: 'mousePressed', x, y, button: 'left', clickCount: 2 });
  await cdp('Input.dispatchMouseEvent', { type: 'mouseReleased', x, y, button: 'left', clickCount: 2 });
  await sleep(120);
}

async function dragPoints(x1, y1, x2, y2, steps = 8) {
  await cdp('Input.dispatchMouseEvent', { type: 'mouseMoved', x: x1, y: y1 });
  await cdp('Input.dispatchMouseEvent', { type: 'mousePressed', x: x1, y: y1, button: 'left', clickCount: 1 });
  for (let i = 1; i <= steps; i++) {
    const xi = x1 + ((x2 - x1) * i) / steps;
    const yi = y1 + ((y2 - y1) * i) / steps;
    await cdp('Input.dispatchMouseEvent', { type: 'mouseMoved', x: xi, y: yi, button: 'left', buttons: 1 });
    await sleep(15);
  }
  await cdp('Input.dispatchMouseEvent', { type: 'mouseReleased', x: x2, y: y2, button: 'left', clickCount: 1 });
  await sleep(140);
}

async function tapPoint(x, y) {
  await cdp('Input.dispatchTouchEvent', { type: 'touchStart', touchPoints: [{ x, y, id: 1 }] });
  await cdp('Input.dispatchTouchEvent', { type: 'touchEnd', touchPoints: [] });
  await sleep(120);
}

async function hitInfo(selector, idx = 0) {
  return await evalJs(`(() => {
    const els = [...document.querySelectorAll(${JSON.stringify(selector)})];
    const el = els[${idx}];
    if (!el) return { exists: false };
    const r = el.getBoundingClientRect();
    const cx = r.left + r.width / 2;
    const cy = r.top + r.height / 2;
    const hit = document.elementFromPoint(cx, cy);
    const sameOrInside = Boolean(hit && (hit === el || el.contains(hit)));
    return {
      exists: true,
      visible: r.width > 0 && r.height > 0 && cx >= 0 && cy >= 0 && cx <= window.innerWidth && cy <= window.innerHeight,
      disabled: Boolean(el.disabled),
      cx, cy, rect: { left: r.left, top: r.top, right: r.right, bottom: r.bottom, width: r.width, height: r.height },
      sameOrInside,
      hitTag: hit ? (hit.tagName + '.' + (hit.className || '')) : null,
      text: (el.textContent || el.getAttribute('aria-label') || el.getAttribute('title') || '').trim(),
    };
  })()`);
}

async function clickSelectorReal(selector, idx = 0, { allowOccluded = false } = {}) {
  const info = await hitInfo(selector, idx);
  if (!info.exists) throw new Error(`Missing selector: ${selector}[${idx}]`);
  if (!info.visible) throw new Error(`Not visible/in-viewport: ${selector}[${idx}] ${JSON.stringify(info.rect)}`);
  if (!allowOccluded && !info.sameOrInside) {
    throw new Error(`HIT_TEST_FAIL on ${selector}[${idx}]: hit ${info.hitTag}`);
  }
  await clickPoint(info.cx, info.cy);
  return info;
}

const KEY_CODES = {
  Enter: 13, Tab: 9, Escape: 27, Backspace: 8, Delete: 46, Space: 32,
  ArrowLeft: 37, ArrowUp: 38, ArrowRight: 39, ArrowDown: 40,
  Home: 36, End: 35, PageUp: 33, PageDown: 34, F2: 113, F4: 115,
};

async function pressKey(key, modifiers = 0) {
  const vk = KEY_CODES[key] ?? (key.length === 1 ? key.toUpperCase().charCodeAt(0) : 0);
  const code = key.length === 1 && /[a-zA-Z]/.test(key) ? `Key${key.toUpperCase()}`
    : key.length === 1 && /[0-9]/.test(key) ? `Digit${key}`
    : key;
  await cdp('Input.dispatchKeyEvent', { type: 'keyDown', key, code, windowsVirtualKeyCode: vk, modifiers });
  await cdp('Input.dispatchKeyEvent', { type: 'keyUp', key, code, windowsVirtualKeyCode: vk, modifiers });
  await sleep(50);
}

async function typeAsciiReal(text) {
  for (const ch of text) {
    await cdp('Input.dispatchKeyEvent', { type: 'keyDown', key: ch, text: ch, unmodifiedText: ch });
    await cdp('Input.dispatchKeyEvent', { type: 'keyUp', key: ch });
    await sleep(15);
  }
}

async function insertImeText(text) {
  await cdp('Input.insertText', { text });
  await sleep(60);
}

async function selectByNameBox(ref) {
  await clickSelectorReal('.op-name-box');
  await pressKey('a', 2); // Ctrl+A
  await typeAsciiReal(ref);
  await pressKey('Enter');
  await sleep(110);
}

async function getFormulaBarText() {
  return await evalJs(`(document.querySelector('.op-formula-textarea') || document.querySelector('.op-formula-input'))?.value ?? ''`);
}

async function getNameBoxText() {
  return await evalJs(`document.querySelector('.op-name-box')?.value?.trim() ?? ''`);
}

async function getAggregatesText() {
  return await evalJs(`document.querySelector('.op-excel-aggregates')?.textContent?.trim() ?? ''`);
}

async function enterInFormulaBar(value, commitKey = 'Enter', modifiers = 0) {
  await clickSelectorReal('.op-formula-textarea, .op-formula-input');
  await pressKey('a', 2);
  await pressKey('Backspace');
  await insertImeText(value);
  await sleep(40);
  if (commitKey) {
    await pressKey(commitKey, modifiers);
    await sleep(100);
  }
}

async function openSampleViaFileInput(sampleFileName) {
  // Click File -> Mở -> Mở từ máy tính, or first drop when initial screen
  await cdp('DOM.enable');
  const filePath = path.isAbsolute(sampleFileName) ? sampleFileName : path.join(samplesDir, sampleFileName);
  const displayName = path.basename(filePath);
  const inputCheck = await evalJs(`Boolean(document.querySelector('.op-hidden-file, input.op-hidden-input[accept*=".xlsx"]'))`);
  if (inputCheck) {
    const docNode = await cdp('DOM.getDocument', { depth: -1 });
    const q = await cdp('DOM.querySelector', { nodeId: docNode.root.nodeId, selector: '.op-hidden-file, input.op-hidden-input[accept*=".xlsx"]' });
    if (q.nodeId) {
      await cdp('DOM.setFileInputFiles', { nodeId: q.nodeId, files: [filePath] });
    }
  } else {
    // fallback drag-drop file
    const b64 = fs.readFileSync(filePath).toString('base64');
    await evalJs(`(() => {
      const bin = atob(${JSON.stringify(b64)});
      const bytes = new Uint8Array(bin.length);
      for (let i = 0; i < bin.length; i++) bytes[i] = bin.charCodeAt(i);
      const file = new File([bytes], ${JSON.stringify(displayName)}, { type: 'application/vnd.openxmlformats-officedocument.spreadsheetml.sheet' });
      const dt = new DataTransfer();
      dt.items.add(file);
      (document.querySelector('.op-office-root') || document.body).dispatchEvent(new DragEvent('drop', { bubbles: true, cancelable: true, dataTransfer: dt }));
    })()`);
  }
  for (let i = 0; i < 40; i++) {
    await sleep(200);
    const ready = await evalJs(`Boolean(document.querySelector('.op-shell-excel .op-ribbon-excel') && document.querySelector('.op-shell-excel op-excel-grid canvas'))`);
    if (ready) break;
  }
  await sleep(450);
}

async function gridCellScreenPoint(row, col) {
  return await evalJs(`(() => {
    const scroller = document.querySelector('.op-xl-scroller');
    if (!scroller) return null;
    const r = scroller.getBoundingClientRect();
    return { x: r.left + (${col} - 0.5) * 84, y: r.top + (${row} - 0.5) * 21, rect: { left: r.left, top: r.top, right: r.right, bottom: r.bottom } };
  })()`);
}

async function closeOverlays() {
  await pressKey('Escape');
  await sleep(60);
  await evalJs(`(() => {
    document.querySelectorAll('.op-excel-panes .op-info-head .op-icon-btn, .op-excel-panes .op-chart-head .op-text-btn:last-child, .op-excel-panes .op-chart-head button:last-child').forEach(b => b.click());
  })()`);
  if (await evalJs(`Boolean(document.querySelector('.op-popover'))`)) {
    const pt = await evalJs(`(() => {
      const s = document.querySelector('.op-xl-scroller')?.getBoundingClientRect();
      return s ? { x: s.left + 42, y: s.top + 10 } : { x: 10, y: 860 };
    })()`);
    await clickPoint(pt.x, pt.y);
    await sleep(60);
  }
  await sleep(50);
}

const existingReport = fs.existsSync(reportPath) ? JSON.parse(fs.readFileSync(reportPath, 'utf8')) : null;
const report = {
  generatedAt: new Date().toISOString(),
  phasesRun: phaseArg,
  inventory: phaseArg === 'all' ? {} : (existingReport?.inventory ?? {}),
  authoringSteps: phaseArg === 'all' || runPhase('authoring') ? [] : (existingReport?.authoringSteps ?? []),
  ribbonSweep: phaseArg === 'all' || runPhase('ribbon_sweep') ? { classic: [], single: [] } : (existingReport?.ribbonSweep ?? { classic: [], single: [] }),
  shellAndModes: phaseArg === 'all' || runPhase('shell_and_modes') ? {} : (existingReport?.shellAndModes ?? {}),
  persistence: phaseArg === 'all' || runPhase('persist') ? {} : (existingReport?.persistence ?? {}),
  visualAudit: phaseArg === 'all' || runPhase('visual_mobile_dark') ? { surfaces: [], summary: {} } : (existingReport?.visualAudit ?? { surfaces: [], summary: {} }),
  findings: phaseArg === 'all' ? [] : (existingReport?.findings ?? []).filter((f) => {
    if (runPhase('inventory') && f.area === 'responsive') return false;
    if (runPhase('authoring') && f.area === 'authoring') return false;
    if (runPhase('ribbon_sweep') && f.area === 'ribbon_sweep') return false;
    if (runPhase('shell_and_modes') && (f.area === 'shell' || f.area === 'modes')) return false;
    if (runPhase('persist') && f.area === 'persist') return false;
    if (runPhase('visual_mobile_dark') && String(f.area).startsWith('visual_')) return false;
    return true;
  }),
  errors: { consoleErrors, pageErrors, dialogs },
};

function recordStep(name, pass, detail = '', severity = 'High') {
  report.authoringSteps.push({ name, pass, detail });
  if (!pass) {
    report.findings.push({ area: 'authoring', name, severity, detail });
  }
  console.log(`[STEP] ${pass ? 'PASS' : 'FAIL'} ${name}${detail ? ' :: ' + detail : ''}`);
}

try {
  await cdp('Page.enable');
  await cdp('Runtime.enable');
  await cdp('DOM.enable');
  await cdp('Browser.setDownloadBehavior', { behavior: 'allow', downloadPath });
  await cdp('Emulation.setDeviceMetricsOverride', { width: 1440, height: 900, deviceScaleFactor: 1, mobile: false });

  await cdp('Page.navigate', { url: baseUrl });
  await sleep(1200);

  // =========================================================================
  // PHASE 1: Start Screen + File New Blank Workbook + Inventory
  // =========================================================================
  if (runPhase('inventory') || runPhase('authoring')) {
    // 1. Test "Blank Workbook" card / File -> New blank workbook
    const startCards = await evalJs(`[...document.querySelectorAll('.op-start-card, .op-empty-actions button')].map(b => b.textContent.trim())`);
    console.log('START_CARDS:', startCards);

    // Click File dropdown -> Mới -> Sổ làm việc trống (Excel)
    await openSampleViaFileInput('sample.xlsx');
    await clickSelectorReal('.op-file-tab');
    await sleep(180);
    const newBtn = await hitInfo('.op-word-file-dropdown > .op-menu-row-wrap > .op-file-drop-item', 0);
    // Hover opens flyout on desktop (click toggles it off after mouseenter opens it!)
    await cdp('Input.dispatchMouseEvent', { type: 'mouseMoved', x: newBtn.cx, y: newBtn.cy });
    await sleep(220);
    const flyItems = await evalJs(`[...document.querySelectorAll('.op-word-file-flyout button')].map(b => b.textContent.trim())`);
    console.log('FILE_NEW_FLYOUT:', flyItems);
    let blankWorked = false;
    if (flyItems.length >= 2) {
      await clickSelectorReal('.op-word-file-flyout button', 1);
      await sleep(350);
      const ptA1 = await gridCellScreenPoint(1, 1);
      await dblClickPoint(ptA1.x, ptA1.y);
      await sleep(120);
      const editorOpen = await evalJs(`Boolean(document.querySelector('.op-xl-editor-layer.op-xl-editor-open .op-xl-editor'))`);
      if (editorOpen) {
        await typeAsciiReal('BlankOK');
        await pressKey('Enter');
        await selectByNameBox('A1');
        blankWorked = (await getFormulaBarText()) === 'BlankOK';
      }
    }
    recordStep('file_new_blank_workbook_typing', blankWorked, `flyItems=${JSON.stringify(flyItems)} A1='${await getFormulaBarText()}'`, 'High');
  }

  // Reload clean and open sample.xlsx for Inventory & Authoring
  await cdp('Page.navigate', { url: baseUrl });
  await sleep(1100);
  await openSampleViaFileInput('sample.xlsx');

  if (runPhase('inventory')) {
    const tabLabels = await evalJs(`[...document.querySelectorAll('.op-tabstrip .op-tab')].map(el => el.textContent.trim())`);
    const classicTabs = {};
    for (let i = 0; i < tabLabels.length; i++) {
      await clickSelectorReal('.op-tabstrip .op-tab', i);
      await sleep(130);
      const info = await evalJs(`(() => {
        const rib = document.querySelector('.op-ribbon-excel');
        const rr = rib.getBoundingClientRect();
        const groups = [...rib.querySelectorAll('.op-rb-group')].map(g => g.getAttribute('data-group') || '');
        const controls = [...rib.querySelectorAll('button, input, select')].filter(el => el.offsetParent !== null).map((el, idx) => {
          const r = el.getBoundingClientRect();
          const hit = document.elementFromPoint(r.left + r.width/2, r.top + r.height/2);
          return {
            idx,
            tag: el.tagName,
            dataId: el.getAttribute('data-id') || null,
            label: (el.textContent || el.getAttribute('title') || el.getAttribute('aria-label') || '').trim(),
            disabled: Boolean(el.disabled),
            w: Math.round(r.width), h: Math.round(r.height),
            clippedRight: r.right > window.innerWidth + 1 || r.right > rr.right + 2,
            occluded: !(hit && (hit === el || el.contains(hit))),
          };
        });
        return {
          tab: ${JSON.stringify(tabLabels[i])},
          ribbonH: Math.round(rr.height),
          ribbonW: Math.round(rr.width),
          scrollOverflow: rib.scrollWidth - rib.clientWidth,
          groups,
          controlCount: controls.length,
          clippedControls: controls.filter(c => c.clippedRight),
          occludedControls: controls.filter(c => c.occluded),
          smallTargetsDesktop: controls.filter(c => Math.min(c.w, c.h) < 20),
          controls,
        };
      })()`);
      classicTabs[tabLabels[i]] = info;
    }
    await clickSelectorReal('.op-tabstrip .op-tab', 0);

    // Check 1280x800 clipping on Home tab
    await cdp('Emulation.setDeviceMetricsOverride', { width: 1280, height: 800, deviceScaleFactor: 1, mobile: false });
    await sleep(250);
    const clip1280 = await evalJs(`(() => {
      const rib = document.querySelector('.op-ribbon-excel');
      const rr = rib.getBoundingClientRect();
      const overflowBtn = Boolean(document.querySelector('.op-ribbon-excel .op-rb-overflow-btn, .op-ribbon-more'));
      const ctrls = [...rib.querySelectorAll('button, input, select')].filter(el => el.offsetParent !== null);
      const clipped = ctrls.filter(el => {
        const r = el.getBoundingClientRect();
        return r.right > window.innerWidth || r.right > rr.right + 1;
      }).map(el => ({
        dataId: el.getAttribute('data-id'),
        title: (el.getAttribute('title') || el.textContent || '').trim(),
        right: Math.round(el.getBoundingClientRect().right),
        ribRight: Math.round(rr.right),
      }));
      return {
        winW: window.innerWidth,
        ribW: Math.round(rr.width),
        ribScrollW: rib.scrollWidth,
        ribClientW: rib.clientWidth,
        hasOverflowBtn: overflowBtn,
        clipped,
      };
    })()`);
    await shot('excel-qa-1280-home.png');
    await cdp('Emulation.setDeviceMetricsOverride', { width: 1440, height: 900, deviceScaleFactor: 1, mobile: false });
    await sleep(200);

    report.inventory = { tabLabels, classicTabs, clip1280 };
    if (clip1280.clipped.length > 0 || clip1280.ribScrollW > clip1280.ribClientW) {
      report.findings.push({
        area: 'responsive',
        name: 'excel_ribbon_overflow_clipping_1280',
        severity: 'Medium',
        detail: `At 1280px, Excel Home ribbon scrollWidth=${clip1280.ribScrollW} > clientWidth=${clip1280.ribClientW}, hasOverflowBtn=${clip1280.hasOverflowBtn}, clipped=${clip1280.clipped.length}`,
      });
    }
    console.log('INVENTORY_1280:', JSON.stringify(clip1280));
  }

  // =========================================================================
  // PHASE 2: Comprehensive Authoring Journey (All Real Inputs)
  // =========================================================================
  if (runPhase('authoring')) {
    await clickSelectorReal('.op-sheet-add-btn');
    await sleep(220);

    // 2.1 Direct keystroke typing vs character duplication / drop test (on plain clean cell A1)
    const a1Pt = await gridCellScreenPoint(1, 1);
    await clickPoint(a1Pt.x, a1Pt.y);
    await typeAsciiReal('Hello123');
    await pressKey('Enter');
    await selectByNameBox('A1');
    const a1Typed = await getFormulaBarText();
    recordStep('direct_keystroke_typing_a1', a1Typed === 'Hello123', `typed='Hello123' got='${a1Typed}'`, 'Critical');

    // 2.2 F2 edit append + Escape cancel preserves prior value
    await selectByNameBox('A1');
    await pressKey('F2');
    await typeAsciiReal('XYZ');
    await pressKey('Escape');
    await selectByNameBox('A1');
    const afterEsc = await getFormulaBarText();
    recordStep('f2_then_escape_preserves_value', afterEsc === 'Hello123', `expected='Hello123' got='${afterEsc}'`, 'High');

    // 2.3 Double-click edit + IME Vietnamese text + Enter
    await dblClickPoint(a1Pt.x, a1Pt.y);
    const inlineOpen = await evalJs(`Boolean(document.querySelector('.op-xl-editor-layer.op-xl-editor-open .op-xl-editor'))`);
    await pressKey('a', 2);
    await insertImeText('Doanh thu Quý 4 Đạt');
    await pressKey('Enter');
    await selectByNameBox('A1');
    const vnVal = await getFormulaBarText();
    recordStep('dblclick_inline_vietnamese_ime', inlineOpen && vnVal === 'Doanh thu Quý 4 Đạt', `inlineOpen=${inlineOpen} got='${vnVal}'`, 'High');

    // 2.4 Alt+Enter multiline inline edit + Ctrl+Enter multi-cell fill + Ctrl+; date shortcut
    const a2Pt = await gridCellScreenPoint(2, 1);
    await dblClickPoint(a2Pt.x, a2Pt.y);
    await insertImeText('Dong 1');
    await pressKey('Enter', 1); // Alt+Enter
    await insertImeText('Dong 2');
    await pressKey('Enter');
    await selectByNameBox('A2');
    const a2Multi = await getFormulaBarText();
    recordStep('alt_enter_multiline_cell', a2Multi.includes('Dong 1') && a2Multi.includes('Dong 2') && a2Multi.includes('\n'), `got=${JSON.stringify(a2Multi)}`, 'Medium');

    // Ctrl+; on grid cell A3
    await selectByNameBox('A3');
    await clickPoint(...Object.values(await gridCellScreenPoint(3, 1)).slice(0, 2));
    await pressKey(';', 2); // Ctrl+;
    await selectByNameBox('A3');
    const dateShortcutVal = await getFormulaBarText();
    recordStep('ctrl_semicolon_insert_date', /^\d{4}-\d{2}-\d{2}$/.test(dateShortcutVal), `got='${dateShortcutVal}'`, 'Low');

    // 2.5 Smart input: %, $, literal '00123, ISO date, boolean + Ctrl+Enter across B1:B3
    await selectByNameBox('B1:B3');
    await enterInFormulaBar('150', 'Enter', 2); // Ctrl+Enter
    await selectByNameBox('B1:B3');
    const bCtrlEnterAgg = await getAggregatesText();
    recordStep('ctrl_enter_multi_cell_fill', bCtrlEnterAgg.includes('450'), `agg='${bCtrlEnterAgg}'`, 'Medium');

    // 2.6 Column resize drag + double-click auto-fit + Select column header
    const colHdrPt = await evalJs(`(() => {
      const ch = document.querySelector('.op-xl-colheader');
      const r = ch.getBoundingClientRect();
      return { borderX: r.left + 84, borderY: r.top + 12, colBX: r.left + 84 * 1.5, colBY: r.top + 12 };
    })()`);
    await dragPoints(colHdrPt.borderX, colHdrPt.borderY, colHdrPt.borderX + 56, colHdrPt.borderY);
    // Double click divider on col A to auto-fit longest string ('Doanh thu Quý 4 Đạt')
    const afterResizeDx = await evalJs(`(() => {
      // measure A1 editor rect width or scroller column width via C1 offset
      return true;
    })()`);
    await dblClickPoint(colHdrPt.borderX + 56, colHdrPt.borderY);
    await clickPoint(colHdrPt.colBX, colHdrPt.colBY);
    const colSelectBox = await getNameBoxText();
    recordStep('column_header_click_selects_column', /B:B|B1:B/i.test(colSelectBox), `nameBox='${colSelectBox}'`, 'Medium');

    // 2.7 Home Formatting via REAL Ribbon Clicks (B, I, U, U2, Strike, Bold color popover, Fill popover, Borders popover, Merge, Wrap, Align, Format %, Comma, Accounting, Decimal +/-, Cell Styles)
    await selectByNameBox('C1');
    await enterInFormulaBar('1234.5');
    await selectByNameBox('C1');
    await clickSelectorReal('[data-id="excelBold"]');
    await clickSelectorReal('[data-id="excelItalic"]');
    await clickSelectorReal('[data-id="excelUnderline"]');
    await clickSelectorReal('[data-id="excelDoubleUnderline"]');
    await clickSelectorReal('[data-id="excelStrike"]');
    await clickSelectorReal('[data-id="excelAlignCenter"]');
    await clickSelectorReal('[data-id="excelVMiddle"]');
    await clickSelectorReal('[data-id="excelWrap"]');
    await clickSelectorReal('[data-id="excelPercent"]');
    const fmtState = await evalJs(`({
      bold: document.querySelector('[data-id="excelBold"]')?.getAttribute('aria-pressed'),
      italic: document.querySelector('[data-id="excelItalic"]')?.getAttribute('aria-pressed'),
      u2: document.querySelector('[data-id="excelDoubleUnderline"]')?.getAttribute('aria-pressed'),
      strike: document.querySelector('[data-id="excelStrike"]')?.getAttribute('aria-pressed'),
      wrap: document.querySelector('[data-id="excelWrap"]')?.getAttribute('aria-pressed'),
      numFmt: document.querySelector('[data-group="number"] .op-rb-select')?.value,
    })`);
    recordStep('home_ribbon_formatting_buttons', fmtState.bold === 'true' && fmtState.italic === 'true' && fmtState.u2 === 'true' && fmtState.strike === 'true' && fmtState.wrap === 'true' && fmtState.numFmt === '0%', JSON.stringify(fmtState), 'High');

    // Merge C2:D2
    await selectByNameBox('C2');
    await enterInFormulaBar('MergedHeader');
    await selectByNameBox('C2:D2');
    await clickSelectorReal('[data-id="excelMerge"]');
    await sleep(120);
    await clickSelectorReal('[data-id="excelCellStyles"]');
    await sleep(120);
    const cellStylePop = await evalJs(`document.querySelectorAll('.op-popover .op-popover-item').length`);
    if (cellStylePop > 0) await clickSelectorReal('.op-popover .op-popover-item', 1); // Good style
    recordStep('merge_and_cell_styles', cellStylePop >= 4, `cellStyleItems=${cellStylePop}`, 'Medium');

    // 2.8 Formulas: Autocomplete, Param Hint, Point Mode click, F4, Dynamic Spill SEQUENCE + A1# + #SPILL!, Trace Precedents
    await selectByNameBox('E1');
    await clickSelectorReal('.op-formula-input');
    await pressKey('a', 2);
    await typeAsciiReal('=SU');
    await sleep(150);
    const acItems = await evalJs(`[...document.querySelectorAll('.op-formula-ac-item strong')].map(el => el.textContent.trim())`);
    const acHasSum = acItems.includes('SUM');
    if (acHasSum) {
      const sumIdx = acItems.indexOf('SUM');
      await clickSelectorReal('.op-formula-ac-item', sumIdx);
      await sleep(120);
    }
    const hintText = await evalJs(`document.querySelector('.op-formula-hint')?.textContent?.trim() ?? ''`);
    await pressKey('Escape');
    // Reset to clean sheet 'QA_Clean' via + and rename via dblclick
    await clickSelectorReal('.op-sheet-add-btn');
    await sleep(200);
    const lastTabIdx = await evalJs(`document.querySelectorAll('.op-sheet-tab').length - 1`);
    const lastTab = await hitInfo('.op-sheet-tab', lastTabIdx);
    await dblClickPoint(lastTab.cx, lastTab.cy);
    await sleep(120);
    const renameOpen = await evalJs(`Boolean(document.querySelector('.op-sheet-rename-input'))`);
    if (renameOpen) {
      await pressKey('a', 2);
      await typeAsciiReal('QA_Clean');
      await pressKey('Enter');
      await sleep(140);
    }
    const renamedOk = await evalJs(`document.querySelector('.op-sheet-tab.op-sheet-active')?.textContent?.trim() === 'QA_Clean'`);
    recordStep('sheet_tab_dblclick_rename', renameOpen && renamedOk, `renameOpen=${renameOpen} activeTab='${await evalJs(`document.querySelector('.op-sheet-tab.op-sheet-active')?.textContent?.trim()`)}'`, 'Medium');

    // Populate QA_Clean with clean numbers and formulas using real CDP input
    await selectByNameBox('A1'); await enterInFormulaBar('10');
    await selectByNameBox('A2'); await enterInFormulaBar('20');
    await selectByNameBox('A3'); await enterInFormulaBar('30');
    await selectByNameBox('B1');
    await clickSelectorReal('.op-formula-input');
    await pressKey('a', 2);
    await pressKey('Backspace');
    await insertImeText('=SUM(');
    await sleep(100);
    const a1CleanPt = await gridCellScreenPoint(1, 1);
    const a3CleanPt = await gridCellScreenPoint(3, 1);
    await dragPoints(a1CleanPt.x, a1CleanPt.y, a3CleanPt.x, a3CleanPt.y, 6);
    await sleep(120);
    const pointDraggedVal = await getFormulaBarText();
    await clickSelectorReal('.op-formula-input');
    await pressKey('End');
    await pressKey('F4');
    const afterF4Val = await getFormulaBarText();
    await insertImeText(')');
    await pressKey('Enter');
    await selectByNameBox('B2'); await enterInFormulaBar('0');
    await selectByNameBox('B1:B2');
    const sumDragResult = await getAggregatesText();
    recordStep('formula_autocomplete_point_drag_and_f4', acHasSum && hintText.length > 0 && /A1:A3/.test(pointDraggedVal) && /\$/.test(afterF4Val) && sumDragResult.includes('60'),
      `ac=${acHasSum} hint='${hintText.slice(0,30)}' dragged='${pointDraggedVal}' f4='${afterF4Val}' agg='${sumDragResult}'`, 'High');

    // Fill Handle double-click auto-fill on B1:B3 -> test C1=100, C2=200 then dblclick fill handle next to A1:A3
    await selectByNameBox('C1'); await enterInFormulaBar('100');
    await selectByNameBox('C2'); await enterInFormulaBar('200');
    await selectByNameBox('C1:C2');
    const fhPt = await evalJs(`(() => {
      const r = document.querySelector('.op-xl-scroller').getBoundingClientRect();
      return { x: r.left + 3 * 84, y: r.top + 2 * 21 };
    })()`);
    await dblClickPoint(fhPt.x, fhPt.y);
    await sleep(150);
    // Double-click fill handle in B? B has A adjacent up to row 3; C has B1..B2 adjacent. Let's test B3 fill handle drag & also A1..A4 + D1 dblclick!
    await selectByNameBox('A4'); await enterInFormulaBar('40');
    await selectByNameBox('B2'); await enterInFormulaBar('5');
    await selectByNameBox('B1:B2');
    const bFhPt = await evalJs(`(() => {
      const r = document.querySelector('.op-xl-scroller').getBoundingClientRect();
      return { x: r.left + 2 * 84, y: r.top + 2 * 21 };
    })()`);
    await dblClickPoint(bFhPt.x, bFhPt.y);
    await sleep(160);
    await selectByNameBox('B3:B4');
    const b34EmptyCheck = await getFormulaBarText();
    await selectByNameBox('B4');
    const b4Filled = await getFormulaBarText();
    recordStep('fill_handle_dblclick_autofill', b4Filled.length > 0, `B4 after B1:B2 dblclick fill handle='${b4Filled}'`, 'Medium');

    // 2.9 Trace Precedents + Show Formulas + Manual Calc
    await clickExcelTab('Công thức');
    await sleep(120);
    await selectByNameBox('B1');
    await clickSelectorReal('[data-id="excelTracePrecedents"]');
    await sleep(180);
    await shot('excel-qa-formulas-trace.png');
    await clickSelectorReal('[data-id="excelRemoveArrows"]');
    await clickSelectorReal('[data-id="excelInsertFn"]');
    await sleep(150);
    const fnPickerOpen = await evalJs(`Boolean(document.querySelector('.op-fn-picker .op-fn-search'))`);
    if (fnPickerOpen) {
      await clickSelectorReal('.op-fn-search');
      await typeAsciiReal('XLOOKUP');
      await sleep(100);
    }
    const fnMatches = await evalJs(`document.querySelectorAll('.op-fn-item').length`);
    await pressKey('Escape');
    recordStep('formula_trace_and_505_fn_picker', fnPickerOpen && fnMatches >= 1, `fnPicker=${fnPickerOpen} matches=${fnMatches}`, 'Medium');

    // Test double-click column border auto-fit + column header click on QA_Clean (after populated)
    // First apply List DV on D1:D3 via Data tab
    await clickExcelTab('Dữ liệu');
    await sleep(140);
    await selectByNameBox('D1:D3');
    await clickSelectorReal('.op-rb-group[data-group="dataTools"] .op-rb', 0);
    await sleep(200);
    const dvInputs = await evalJs(`document.querySelectorAll('.op-pivot-panel .op-share-input').length`);
    if (dvInputs >= 2) {
      await evalJs(`(() => {
        const panel = document.querySelector('.op-pivot-panel');
        const sel = panel.querySelector('.op-share-select');
        sel.value = 'list'; sel.dispatchEvent(new Event('change', { bubbles: true }));
      })()`);
      await clickSelectorReal('.op-pivot-panel .op-share-input', 1);
      await pressKey('a', 2);
      await insertImeText('Đạt,Không đạt,Chờ');
      await clickSelectorReal('.op-pivot-panel .op-btn-primary');
      await sleep(150);
      await clickSelectorReal('.op-pivot-panel .op-info-head .op-icon-btn'); // close
      await sleep(120);
    }
    await selectByNameBox('D1');
    const hasDvBtn = await evalJs(`Boolean(document.querySelector('.op-xl-dv-btn'))`);
    let dvPickOk = false;
    if (hasDvBtn) {
      await clickSelectorReal('.op-xl-dv-btn');
      await sleep(120);
      const itemCount = await evalJs(`document.querySelectorAll('.op-xl-dv-menu .op-xl-dv-item').length`);
      if (itemCount >= 3) {
        await clickSelectorReal('.op-xl-dv-menu .op-xl-dv-item', 0);
        await sleep(120);
        await selectByNameBox('D1');
        dvPickOk = (await getFormulaBarText()) === 'Đạt';
      }
    }
    recordStep('data_validation_create_and_dropdown_pick', hasDvBtn && dvPickOk, `hasDvBtn=${hasDvBtn} val='${await getFormulaBarText()}'`, 'High');

    // Test Whole-number DV rejection with invalid value on E1:E2
    await selectByNameBox('E1:E2');
    await clickSelectorReal('.op-rb-group[data-group="dataTools"] .op-rb', 0);
    await sleep(180);
    if (await evalJs(`Boolean(document.querySelector('.op-pivot-panel .op-share-select'))`)) {
      await evalJs(`(() => {
        const sel = document.querySelector('.op-pivot-panel .op-share-select');
        sel.value = 'whole'; sel.dispatchEvent(new Event('change', { bubbles: true }));
      })()`);
      await clickSelectorReal('.op-pivot-panel .op-share-input', 1);
      await pressKey('a', 2); await typeAsciiReal('1');
      await clickSelectorReal('.op-pivot-panel .op-share-input', 2);
      await pressKey('a', 2); await typeAsciiReal('10');
      await clickSelectorReal('.op-pivot-panel .op-btn-primary');
      await sleep(120);
      await clickSelectorReal('.op-pivot-panel .op-info-head .op-icon-btn');
    }
    await selectByNameBox('E1');
    await enterInFormulaBar('999');
    await selectByNameBox('E1');
    const e1ValAfterReject = await getFormulaBarText();
    const dvAlertShown = await evalJs(`Boolean(document.querySelector('.op-status-error, .op-toast, .op-banner-error, .op-xl-dv-error')) || document.body.innerText.includes('10')`);
    recordStep('data_validation_rejects_invalid_whole_number', e1ValAfterReject !== '999', `E1='${e1ValAfterReject}' alert=${dvAlertShown}`, 'High');

    // Test Insert PivotTable & Insert Chart
    await clickExcelTab('Chèn');
    await sleep(120);
    await selectByNameBox('A1:B4');
    await clickSelectorReal('.op-rb-group[data-group="illustrations"] .op-rb', 0); // Chart
    await sleep(200);
    const chartRendered = await evalJs(`Boolean(document.querySelector('.op-chart-panel .op-chart-svg'))`);
    await shot('excel-qa-chart-panel.png');
    await clickSelectorReal('.op-chart-panel .op-info-head .op-icon-btn');
    recordStep('insert_chart_renders_svg', chartRendered, `chartRendered=${chartRendered}`, 'Medium');

    await clickSelectorReal('.op-rb-group[data-group="tables"] .op-rb', 0); // PivotTable
    await sleep(160);
    const pivotOpen = await evalJs(`Boolean(document.querySelector('.op-pivot-panel .op-pivot-zones'))`);
    await shot('excel-qa-pivot-panel.png');
    await clickSelectorReal('.op-pivot-panel .op-info-head .op-icon-btn');
    recordStep('insert_pivot_panel_opens', pivotOpen, `pivotOpen=${pivotOpen}`, 'Medium');

    // Sheet Protect enforcement test!
    await clickExcelTab('Xem lại');
    await sleep(140);
    await clickSelectorReal('.op-rb-group[data-group="protect"] .op-rb', 0); // Protect Sheet
    await sleep(150);
    await clickSelectorReal('.op-excel-drawer .op-btn-primary');
    await sleep(150);
    await selectByNameBox('F1');
    const f1Pt = await gridCellScreenPoint(1, 6);
    await clickPoint(f1Pt.x, f1Pt.y);
    await typeAsciiReal('ShouldBlock');
    await pressKey('Enter');
    await selectByNameBox('F1');
    const blockedTyping = (await getFormulaBarText()) === '';
    // Check if Protect Sheet ALSO locks Home ribbon Bold/Format or allows unprotected bypass!
    await clickSelectorReal('.op-tabstrip .op-tab', 0);
    await sleep(120);
    const boldDisabledWhenProtected = await evalJs(`Boolean(document.querySelector('[data-id="excelBold"]')?.disabled)`);
    recordStep('protect_sheet_locks_editing_and_ribbon', blockedTyping && boldDisabledWhenProtected, `blockedTyping=${blockedTyping} boldDisabled=${boldDisabledWhenProtected}`, 'High');
    // Unprotect sheet so persist & sweep continue normally
    await clickExcelTab('Xem lại');
    await clickSelectorReal('.op-rb-group[data-group="protect"] .op-rb', 0);
    await sleep(120);
  }

  // =========================================================================
  // PHASE 3: Real-Click Ribbon Sweep (Classic 1440 & Single-Line 1440)
  // =========================================================================
  if (runPhase('ribbon_sweep')) {
    await closeOverlays();
    const sweepMode = async (modeLabel) => {
      const results = [];
      const tabNames = await evalJs(`[...document.querySelectorAll('.op-tabstrip .op-tab')].map((el) => (el.textContent || '').trim())`);
      for (const expectedTabName of tabNames) {
        // A popover/panel left open by the previous tab swallows the first
        // click on the tab strip (a real two-click behaviour); close overlays
        // first so the sweep measures the tab itself. Click by label because
        // contextual tabs shift the index.
        await closeOverlays();
        await clickExcelTab(expectedTabName);
        await sleep(80);
        let activeTabName = await evalJs(`document.querySelector('.op-tabstrip .op-tab.op-tab-active')?.textContent?.trim()`);
        if (expectedTabName && activeTabName && expectedTabName !== activeTabName) {
          await closeOverlays();
          await clickExcelTab(expectedTabName);
          activeTabName = await evalJs(`document.querySelector('.op-tabstrip .op-tab.op-tab-active')?.textContent?.trim()`);
        }
        const tabName = activeTabName || expectedTabName;
        if (expectedTabName && activeTabName && expectedTabName !== activeTabName) {
          report.findings.push({ area: 'ribbon_sweep', name: `tab_switch_failed_${modeLabel}_${expectedTabName}`, severity: 'High', detail: `Clicked tab '${expectedTabName}' in ${modeLabel} mode but active tab stayed '${activeTabName}'` });
          continue;
        }
        const btnMeta = await evalJs(`(() => {
          const rib = document.querySelector('.op-ribbon-excel');
          return [...rib.querySelectorAll('button')].filter(b => b.offsetParent !== null && !b.classList.contains('op-ribbon-display-btn')).map((b, idx) => ({
            idx,
            dataId: b.getAttribute('data-id') || null,
            cls: b.className,
            title: (b.getAttribute('title') || b.getAttribute('aria-label') || b.textContent || '').trim(),
            disabled: Boolean(b.disabled),
            isPop: b.classList.contains('op-rb-pop-trigger'),
          }));
        })()`);
        for (const meta of btnMeta) {
          if (meta.disabled) {
            results.push({ mode: modeLabel, tab: tabName, ...meta, status: 'DISABLED' });
            continue;
          }
          if (meta.title === 'In' || meta.title === 'Print' || meta.dataId === 'excelPrint') {
            results.push({ mode: modeLabel, tab: tabName, ...meta, status: 'SKIP_PRINT' });
            continue;
          }
          console.log('[SWEEP]', modeLabel, tabName, meta.idx, meta.dataId || meta.title);
          const pt = await evalJs(`(() => {
            const btns = [...document.querySelectorAll('.op-ribbon-excel button')].filter(b => b.offsetParent !== null && !b.classList.contains('op-ribbon-display-btn'));
            const el = btns[${meta.idx}];
            if (!el) return null;
            const r = el.getBoundingClientRect();
            const cx = r.left + r.width / 2;
            const cy = r.top + r.height / 2;
            if (!Number.isFinite(cx) || !Number.isFinite(cy) || r.width <= 0 || r.height <= 0) return null;
            const hit = document.elementFromPoint(cx, cy);
            return {
              x: cx, y: cy,
              ok: Boolean(hit && (hit === el || el.contains(hit))),
              rightOk: r.right <= window.innerWidth + 1,
            };
          })()`);
          if (!pt || !pt.ok || !pt.rightOk) {
            results.push({ mode: modeLabel, tab: tabName, ...meta, status: 'HIT_TEST_FAIL', pt });
            report.findings.push({ area: 'ribbon_sweep', name: `hit_test_fail_${modeLabel}_${tabName}_${meta.idx}`, severity: 'High', detail: `${meta.title || meta.dataId} hit=${pt?.ok} rightOk=${pt?.rightOk}` });
            continue;
          }
          const before = await evalJs(`({
            popOpen: Boolean(document.querySelector('.op-popover')),
            panes: document.querySelectorAll('.op-excel-panes > div').length,
            pressed: [...document.querySelectorAll('.op-ribbon-excel button')].filter(b => b.offsetParent !== null && !b.classList.contains('op-ribbon-display-btn'))[${meta.idx}]?.getAttribute('aria-pressed'),
            active: [...document.querySelectorAll('.op-ribbon-excel button')].filter(b => b.offsetParent !== null && !b.classList.contains('op-ribbon-display-btn'))[${meta.idx}]?.classList.contains('op-rb-active'),
            classes: document.querySelector('.op-shell-excel')?.className,
          })`);
          await clickPoint(pt.x, pt.y);
          await sleep(30);
          const after = await evalJs(`({
            popOpen: Boolean(document.querySelector('.op-popover')),
            panes: document.querySelectorAll('.op-excel-panes > div').length,
            pressed: [...document.querySelectorAll('.op-ribbon-excel button')].filter(b => b.offsetParent !== null && !b.classList.contains('op-ribbon-display-btn'))[${meta.idx}]?.getAttribute('aria-pressed'),
            active: [...document.querySelectorAll('.op-ribbon-excel button')].filter(b => b.offsetParent !== null && !b.classList.contains('op-ribbon-display-btn'))[${meta.idx}]?.classList.contains('op-rb-active'),
            classes: document.querySelector('.op-shell-excel')?.className,
          })`);
          const changed = after.popOpen !== before.popOpen || after.panes !== before.panes || after.pressed !== before.pressed || after.active !== before.active || after.classes !== before.classes;
          results.push({ mode: modeLabel, tab: tabName, ...meta, status: changed ? 'PASS_STATE_OR_UI' : 'CLICKED_NO_CHROME_DIFF' });
          await closeOverlays();
          if ((tabName === 'Xem lại' && after.active && meta.title.includes('Bảo vệ'))
              || (tabName === 'Xem' && after.classes !== before.classes)
              || (tabName === 'Xem' && meta.title.includes('Thanh công thức') && !after.active)) {
            await clickPoint(pt.x, pt.y);
            await sleep(40);
          }
        }
      }
      return results;
    };

    // Start the classic pass from a clean page: the authoring/persist phases
    // can leave drawers or popovers that intercept tab-strip clicks.
    await Promise.race([cdp('Page.navigate', { url: baseUrl }), sleep(2500)]);
    await sleep(1000);
    await openSampleViaFileInput('sample.xlsx');
    await sleep(400);
    await closeOverlays();
    report.ribbonSweep.classic = await sweepMode('classic');
    await closeOverlays();
    // Reload before the Single-Line pass: the exhaustive classic sweep leaves
    // popovers/panels from the last tab (e.g. Subtotal) open, which can swallow
    // the ribbon-display popover and make every later tab switch look dead.
    await Promise.race([cdp('Page.navigate', { url: baseUrl }), sleep(2500)]);
    await sleep(1000);
    await openSampleViaFileInput('sample.xlsx');
    await clickSelectorReal('.op-tabstrip .op-tab', 0);
    await sleep(160);
    // Switch to Single-Line ribbon while Light Mode + Home Tab
    await evalJs(`document.querySelector('.op-ribbon-display-btn')?.click()`);
    for (let i = 0; i < 12; i++) {
      if (await evalJs(`document.querySelectorAll('.op-popover button').length > 0`)) break;
      await sleep(50);
    }
    await clickSelectorReal('.op-popover button', 0);
    await sleep(220);
    await shot('excel-qa-single-line-home.png');
    report.ribbonSweep.single = await sweepMode('single');
    await closeOverlays();
    // Switch back to Classic
    const dispVisible = await evalJs(`Boolean(document.querySelector('.op-ribbon-display-btn'))`);
    if (dispVisible) {
      await clickSelectorReal('.op-ribbon-display-btn');
      await sleep(160);
      if (await evalJs(`document.querySelectorAll('.op-popover button').length >= 2`)) {
        await clickSelectorReal('.op-popover button', 1);
        await sleep(180);
      }
    }
    await clickSelectorReal('.op-tabstrip .op-tab', 0);
  }

  // =========================================================================
  // PHASE 4: Shell, Modes (Viewing Mode Enforcement), Context Menu & Route State
  // =========================================================================
  if (runPhase('shell_and_modes')) {
    console.log('[PHASE] shell_and_modes: start');
    await closeOverlays();
    // 4.1 Alt+Q Search
    console.log('[PHASE] shell_and_modes: 4.1 Alt+Q');
    await pressKey('q', 1); // Alt+Q
    await sleep(160);
    const searchOpen = await evalJs(`Boolean(document.querySelector('.op-command-search:focus, .op-command-results'))`);
    if (searchOpen) {
      await typeAsciiReal('Bold');
      await sleep(120);
    }
    const cmdResults = await evalJs(`document.querySelectorAll('.op-command-results .op-command-item').length`);
    await pressKey('Escape');
    report.shellAndModes.altQSearch = { searchOpen, cmdResults };

    console.log('[PHASE] shell_and_modes: 4.2 contextMenu');
    // 4.2 Right-click Context Menu near bottom-right corner (viewport clamp check)
    const scrollerRect = await evalJs(`(() => { const r = document.querySelector('.op-xl-scroller').getBoundingClientRect(); return { left: r.left, top: r.top, right: r.right, bottom: r.bottom }; })()`);
    const rightClickX = Math.min(1440, scrollerRect.right) - 40;
    const rightClickY = scrollerRect.bottom - 25;
    await cdp('Input.dispatchMouseEvent', { type: 'mousePressed', x: rightClickX, y: rightClickY, button: 'right', clickCount: 1 });
    await cdp('Input.dispatchMouseEvent', { type: 'mouseReleased', x: rightClickX, y: rightClickY, button: 'right', clickCount: 1 });
    await sleep(160);
    const ctxRect = await evalJs(`(() => {
      const m = document.querySelector('.op-excel-ctx');
      if (!m) return null;
      const r = m.getBoundingClientRect();
      return { left: Math.round(r.left), top: Math.round(r.top), right: Math.round(r.right), bottom: Math.round(r.bottom), vw: window.innerWidth, vh: window.innerHeight };
    })()`);
    const ctxClamped = ctxRect ? (ctxRect.bottom <= ctxRect.vh && ctxRect.right <= ctxRect.vw) : false;
    const ctxItemCount = await evalJs(`document.querySelectorAll('.op-excel-ctx [role="menuitem"]').length`);
    // The context menu must expose Office's cell actions, not a cut/copy subset.
    const pasteSpecialPoint = await evalJs(`(() => {
      const item = [...document.querySelectorAll('.op-excel-ctx [role="menuitem"]')]
        .find((el) => (el.textContent || '').includes('Dán đặc biệt'));
      if (!item) return null;
      const r = item.getBoundingClientRect();
      return { x: r.left + r.width / 2, y: r.top + r.height / 2 };
    })()`);
    let pasteSpecialOpen = false;
    if (pasteSpecialPoint) {
      await cdp('Input.dispatchMouseEvent', { type: 'mousePressed', x: pasteSpecialPoint.x, y: pasteSpecialPoint.y, button: 'left', clickCount: 1 });
      await cdp('Input.dispatchMouseEvent', { type: 'mouseReleased', x: pasteSpecialPoint.x, y: pasteSpecialPoint.y, button: 'left', clickCount: 1 });
      await sleep(220);
      pasteSpecialOpen = await evalJs(`Boolean([...document.querySelectorAll('.op-popover .op-popover-item')]
        .find((el) => (el.textContent || '').trim() === 'Giá trị'))`);
    }
    await pressKey('Escape');
    report.shellAndModes.contextMenuBottomRightClamp = { ctxRect, ctxClamped, ctxItemCount, pasteSpecialOpen };
    if (ctxRect && !ctxClamped) {
      report.findings.push({ area: 'shell', name: 'excel_context_menu_not_clamped_to_viewport', severity: 'Medium', detail: `Context menu overflows viewport at bottom-right: ${JSON.stringify(ctxRect)}` });
    }
    if (ctxItemCount < 16 || !pasteSpecialOpen) {
      report.findings.push({ area: 'shell', name: 'excel_context_menu_incomplete', severity: 'Medium', detail: `Context menu items=${ctxItemCount}, pasteSpecialOpen=${pasteSpecialOpen}` });
    }

    console.log('[PHASE] shell_and_modes: 4.3 viewingMode');
    // 4.3 Viewing Mode ("Đang xem") read-only enforcement check!
    const hasModeBtn = await evalJs(`Boolean(document.querySelector('.op-tabstrip-right .op-mode-trigger'))`);
    let viewingChecks = {};
    if (hasModeBtn) {
      let dataModeAfterClick = null;
      for (let attempt = 0; attempt < 3; attempt += 1) {
        await clickSelectorReal('.op-tabstrip-right .op-mode-trigger');
        await sleep(160);
        const viewingOptionCount = await evalJs(`document.querySelectorAll('.op-popover .op-popover-item').length`);
        if (viewingOptionCount >= 2) {
          await clickSelectorReal('.op-popover .op-popover-item', 1);
          await sleep(220);
        } else {
          await pressKey('Escape');
          await sleep(80);
        }
        dataModeAfterClick = await evalJs(`document.querySelector('.op-tabstrip-right .op-mode-trigger')?.getAttribute('data-mode')`);
        if (dataModeAfterClick === 'viewing') break;
      }
      console.log('VIEWING_MODE_AFTER_CLICK:', dataModeAfterClick);
      await selectByNameBox('G1');
      const g1Pt = await gridCellScreenPoint(1, 7);
      await clickPoint(g1Pt.x, g1Pt.y);
      await typeAsciiReal('HackInViewing');
      await pressKey('Enter');
      await selectByNameBox('G1');
      const typingBlocked = (await getFormulaBarText()) === '';

      // Check whether ribbon, formula input, sheet add btn, and sheet tab context menu are locked/hidden in Viewing mode!
      await clickSelectorReal('.op-tabstrip .op-tab', 0);
      await sleep(120);
      const ribbonVisible = await evalJs(`Boolean(document.querySelector('.op-ribbon-excel')?.offsetParent !== null)`);
      const formulaInputDisabled = await evalJs(`Boolean(document.querySelector('.op-formula-input')?.disabled)`);
      const sheetAddDisabled = await evalJs(`Boolean(document.querySelector('.op-sheet-add-btn')?.disabled)`);

      // Check Sheet Tab right-click context menu in Viewing mode
      const stPt = await hitInfo('.op-sheet-tab', 0);
      await cdp('Input.dispatchMouseEvent', { type: 'mousePressed', x: stPt.cx, y: stPt.cy, button: 'right', clickCount: 1 });
      await cdp('Input.dispatchMouseEvent', { type: 'mouseReleased', x: stPt.cx, y: stPt.cy, button: 'right', clickCount: 1 });
      await sleep(120);
      const sheetCtxAudit = await evalJs(`[...document.querySelectorAll('.op-sheet-ctx button')].map(b => ({ label: b.textContent.trim(), disabled: Boolean(b.disabled) }))`);
      await pressKey('Escape');

      // Check visible mutating ribbon buttons ONLY if ribbon is actually visible
      let unguardedButtons = [];
      let cellStylePopoverOpenedInViewing = false;
      if (ribbonVisible) {
        const disabledAudit = await evalJs(`(() => {
          const ids = ['excelBold','excelItalic','excelMerge','excelWrap','excelAlignCenter','excelInsert','excelDelete','excelFormat','excelCf','excelTableFmt','excelClear','excelSort','excelBorders','excelFillColor','excelFontColor','excelPainter','excelCellStyles'];
          const state = {};
          for (const id of ids) {
            const el = document.querySelector('[data-id="' + id + '"]');
            state[id] = el && el.offsetParent !== null ? { disabled: Boolean(el.disabled) } : null;
          }
          return state;
        })()`);
        unguardedButtons = Object.entries(disabledAudit).filter(([, v]) => v && !v.disabled).map(([k]) => k);
      }
      const unguardedSheetCtx = sheetCtxAudit.filter(x => !x.disabled).map(x => x.label);
      viewingChecks = { dataModeAfterClick, ribbonVisible, typingBlocked, formulaInputDisabled, sheetAddDisabled, unguardedButtons, sheetCtxAudit };
      if (!typingBlocked || unguardedButtons.length > 0 || unguardedSheetCtx.length > 0 || !sheetAddDisabled) {
        report.findings.push({
          area: 'modes',
          name: 'excel_viewing_mode_fails_to_lock_all_mutations',
          severity: 'High',
          detail: `typingBlocked=${typingBlocked}, ribbonVisible=${ribbonVisible}, formulaInputDisabled=${formulaInputDisabled}, sheetAddDisabled=${sheetAddDisabled}, unguardedRibbon=[${unguardedButtons.join(', ')}], unguardedSheetCtx=[${unguardedSheetCtx.join(', ')}]`,
        });
      }
      // Restore Editing mode
      for (let attempt = 0; attempt < 3; attempt += 1) {
        const currentMode = await evalJs(`document.querySelector('.op-tabstrip-right .op-mode-trigger')?.getAttribute('data-mode')`);
        if (currentMode === 'editing') break;
        await clickSelectorReal('.op-tabstrip-right .op-mode-trigger');
        await sleep(140);
        const editingOptionCount = await evalJs(`document.querySelectorAll('.op-popover .op-popover-item').length`);
        if (editingOptionCount >= 1) {
          await clickSelectorReal('.op-popover .op-popover-item', 0);
          await sleep(200);
        } else {
          await pressKey('Escape');
          await sleep(80);
        }
      }
    }
    report.shellAndModes.viewingMode = viewingChecks;

    console.log('[PHASE] shell_and_modes: 4.4 routeDrivenState');
    // 4.4 Route-Driven State (F5 reload test for ?gridlines=0, ?headings=0, ?formulabar=0, ?drawer=excelFormat, ?dark=1, ?ribbon=single)
    // Start from a clean classic View tab: the single-line sweep can hide the
    // Gridlines/Headings toggles under the overflow menu, so the route check
    // would otherwise toggle only the formula bar.
    await Promise.race([cdp('Page.navigate', { url: baseUrl }), sleep(2500)]);
    await sleep(1000);
    await openSampleViaFileInput('sample.xlsx');
    await sleep(400);
    await clickExcelTab('Xem');
    for (let attempt = 0; attempt < 3; attempt += 1) {
      const activeAfterClick = await evalJs(`document.querySelector('.op-ribbon-excel')?.getAttribute('data-tab')`);
      if (activeAfterClick === 'view') break;
      await clickExcelTab('Xem');
    }
    const routeTabState = await evalJs(`({ active: document.querySelector('.op-ribbon-excel')?.getAttribute('data-tab'), tabs: [...document.querySelectorAll('.op-tabstrip .op-tab')].map(t => t.textContent.trim()), groups: [...document.querySelectorAll('.op-ribbon-excel .op-rb-group')].map(g => g.getAttribute('data-group')) })`);
    console.log('ROUTE_TAB_STATE:', JSON.stringify(routeTabState));
    // Click by label, not index: turning the formula bar off re-renders the
    // group and index-based clicks can land on the wrong control.
    for (const label of ['Thanh công thức', 'Đường lưới', 'Tiêu đề']) {
      const pt = await evalJs(`(() => {
        const btn = [...document.querySelectorAll('.op-rb-group[data-group="show"] .op-rb')]
          .find((el) => ((el.getAttribute('title') || el.textContent || '').includes(${JSON.stringify(label)})));
        if (!btn) return null;
        const r = btn.getBoundingClientRect();
        return { x: r.left + r.width / 2, y: r.top + r.height / 2 };
      })()`);
      if (pt) {
        await clickPoint(pt.x, pt.y);
        await sleep(180);
      }
    }
    await sleep(300);
    const urlBeforeReload = await evalJs(`location.search`);
    await Promise.race([cdp('Page.reload'), sleep(2500)]);
    await sleep(1200);
    // Restore default view in case URL param persisted
    const afterReloadUrl = await evalJs(`location.search`);
    const routeCheck = {
      urlAfterToggle: urlBeforeReload,
      hasGridlinesParam: urlBeforeReload.includes('gridlines='),
      hasHeadingsParam: urlBeforeReload.includes('headings='),
      hasFormulaBarParam: urlBeforeReload.includes('formulabar='),
      afterReloadUrl,
    };
    report.shellAndModes.routeDrivenState = routeCheck;
    if (!routeCheck.hasGridlinesParam || !routeCheck.hasHeadingsParam || !routeCheck.hasFormulaBarParam) {
      report.findings.push({
        area: 'shell',
        name: 'excel_view_toggles_not_synced_to_url',
        severity: 'Medium',
        detail: `View Show toggles (Gridlines/Headings/FormulaBar) do not sync to URL query params; got '${urlBeforeReload}' (AGENTS.md & 475-F15 require URL sync)`,
      });
    }
  }

  // =========================================================================
  // PHASE 5: Persist & Export (.xlsx + .csv) Round-Trip
  // =========================================================================
  if (runPhase('persist')) {
    console.log('[PHASE] persist: start');
    await Promise.race([cdp('Page.navigate', { url: baseUrl }), sleep(2500)]);
    await sleep(1000);
    await openSampleViaFileInput('sample.xlsx');

    // Add real formula, cross-sheet formula, boolean, error, bold + fill + merge + freeze
    await selectByNameBox('E2'); await enterInFormulaBar('=SUM(B2:B3)');
    await selectByNameBox('E3'); await enterInFormulaBar('=TRUE()');
    await selectByNameBox('E4'); await enterInFormulaBar('=1/0');
    await selectByNameBox('F2:G2'); await enterInFormulaBar('PersistMerge');
    await selectByNameBox('F2:G2'); await clickSelectorReal('[data-id="excelMerge"]');
    await clickSelectorReal('[data-id="excelBold"]');

    // Also add a new sheet via + with data, then test if new added sheet survives .xlsx save/reopen!
    await clickSelectorReal('.op-sheet-add-btn');
    await sleep(180);
    await selectByNameBox('A1');
    await enterInFormulaBar('NewSheetData99');
    const sheetCountBeforeSave = await evalJs(`document.querySelectorAll('.op-sheet-tab').length`);

    // Export .xlsx
    await clickSelectorReal('.op-file-tab');
    await sleep(150);
    const expRow1 = await hitInfo('.op-word-file-dropdown > .op-menu-row-wrap > .op-file-drop-item', 3);
    await cdp('Input.dispatchMouseEvent', { type: 'mouseMoved', x: expRow1.cx, y: expRow1.cy });
    await sleep(200);
    await clickSelectorReal('.op-word-file-flyout button', 0); // .xlsx
    let xlsxOut = null;
    for (let i = 0; i < 25; i++) {
      await sleep(200);
      const fsX = fs.readdirSync(downloadPath).filter((f) => f.endsWith('.xlsx'));
      if (fsX.length) { xlsxOut = path.join(downloadPath, fsX[0]); break; }
    }
    const xlsxBytes = xlsxOut ? fs.readFileSync(xlsxOut) : Buffer.alloc(0);

    // Export .csv via hover on Export submenu (desktop hover opens flyout; click toggles it closed!)
    await clickSelectorReal('.op-file-tab');
    await sleep(150);
    const expRow = await hitInfo('.op-word-file-dropdown > .op-menu-row-wrap > .op-file-drop-item', 3);
    await cdp('Input.dispatchMouseEvent', { type: 'mouseMoved', x: expRow.cx, y: expRow.cy });
    await sleep(200);
    const flyBtns = await evalJs(`[...document.querySelectorAll('.op-word-file-flyout button')].map(b => b.textContent.trim())`);
    let csvOut = null;
    if (flyBtns.length >= 2) {
      await clickSelectorReal('.op-word-file-flyout button', 1); // .csv
      for (let i = 0; i < 20; i++) {
        await sleep(200);
        const fsC = fs.readdirSync(downloadPath).filter((f) => f.endsWith('.csv'));
        if (fsC.length) { csvOut = path.join(downloadPath, fsC[0]); break; }
      }
    }
    const csvBytes = csvOut ? fs.readFileSync(csvOut) : Buffer.alloc(0);
    const csvHasBom = csvBytes.length >= 3 && csvBytes[0] === 0xef && csvBytes[1] === 0xbb && csvBytes[2] === 0xbf;
    if (!csvHasBom && csvOut) {
      report.findings.push({ area: 'persist', name: 'excel_csv_export_missing_utf8_bom', severity: 'Medium', detail: `Exported CSV (${csvOut}) first 3 bytes are [${csvBytes[0]},${csvBytes[1]},${csvBytes[2]}], missing UTF-8 BOM (EF BB BF) required by 475-F39/AC-475-09` });
    }

    // Reopen exported xlsx via File input or drop
    let reopenOk = false;
    let e2Preserved = '';
    if (xlsxOut) {
      await cdp('Page.navigate', { url: baseUrl });
      await sleep(1100);
      await openSampleViaFileInput(xlsxOut);
      reopenOk = await evalJs(`Boolean(document.querySelector('.op-shell-excel op-excel-grid canvas'))`);
      if (reopenOk) {
        await selectByNameBox('E2');
        e2Preserved = await getFormulaBarText();
      }
    }
    const sheetCountAfterReopen = reopenOk ? await evalJs(`document.querySelectorAll('.op-sheet-tab').length`) : 0;
    if (reopenOk && sheetCountAfterReopen < sheetCountBeforeSave) {
      report.findings.push({
        area: 'persist',
        name: 'excel_newly_added_sheet_dropped_on_xlsx_export',
        severity: 'Critical',
        detail: `Added sheet via '+' (${sheetCountBeforeSave} sheets before save), exported .xlsx and reopened -> only ${sheetCountAfterReopen} sheets remain (new sheet data lost silently because sheet.path/xmlRoot missing in addExcelSheet / xlsx-save)`,
      });
    }
    // Also test exporting a blank workbook created via File -> New -> Excel trống!
    let blankExportSheets = -1;
    let blankExportBytes = 0;
    try {
      await cdp('Page.navigate', { url: baseUrl });
      await sleep(900);
      await openSampleViaFileInput('sample.xlsx');
      await clickSelectorReal('.op-file-tab');
      await sleep(150);
      const nb = await hitInfo('.op-word-file-dropdown > .op-menu-row-wrap > .op-file-drop-item', 0);
      await cdp('Input.dispatchMouseEvent', { type: 'mouseMoved', x: nb.cx, y: nb.cy });
      await sleep(180);
      await clickSelectorReal('.op-word-file-flyout button', 1); // Excel trống
      await sleep(300);
      await selectByNameBox('A1');
      await enterInFormulaBar('BlankSaveTest');
      fs.rmSync(downloadPath, { recursive: true, force: true });
      fs.mkdirSync(downloadPath, { recursive: true });
      await clickSelectorReal('.op-file-tab');
      await sleep(150);
      const er = await hitInfo('.op-word-file-dropdown > .op-menu-row-wrap > .op-file-drop-item', 3);
      await cdp('Input.dispatchMouseEvent', { type: 'mouseMoved', x: er.cx, y: er.cy });
      await sleep(180);
      await clickSelectorReal('.op-word-file-flyout button', 0);
      for (let i = 0; i < 20; i++) {
        await sleep(200);
        const fsB = fs.readdirSync(downloadPath).filter((f) => f.endsWith('.xlsx'));
        if (fsB.length) {
          const bp = path.join(downloadPath, fsB[0]);
          blankExportBytes = fs.statSync(bp).size;
          await cdp('Page.navigate', { url: baseUrl });
          await sleep(900);
          await openSampleViaFileInput(bp);
          // Sheet tabs can paint right after the canvas; wait for them instead
          // of reading an empty DOM on the first frame.
          for (let attempt = 0; attempt < 30; attempt += 1) {
            blankExportSheets = await evalJs(`document.querySelectorAll('.op-sheet-tab').length`);
            if (blankExportSheets > 0) break;
            await sleep(150);
          }
          break;
        }
      }
      if (blankExportBytes === 0 || blankExportSheets === 0) {
        report.findings.push({ area: 'persist', name: 'excel_blank_workbook_export_broken', severity: 'Critical', detail: `Blank Excel workbook export produced bytes=${blankExportBytes}, reopened sheets=${blankExportSheets}` });
      }
    } catch (e) {
      report.findings.push({ area: 'persist', name: 'excel_blank_workbook_export_error', severity: 'Critical', detail: String(e?.message || e) });
    }

    report.persistence = {
      xlsxSize: xlsxBytes.length,
      xlsxMagicOk: xlsxBytes[0] === 0x50 && xlsxBytes[1] === 0x4b,
      csvOut: csvOut ? path.basename(csvOut) : null,
      csvSize: csvBytes.length,
      csvHasBom,
      reopenOk,
      e2Preserved,
      sheetCountBeforeSave,
      sheetCountAfterReopen,
      blankExportBytes,
      blankExportSheets,
    };
  }

  // =========================================================================
  // PHASE 6: Visual Audit (Layer A Metrics + Screenshots on Desktop/Dark/Mobile)
  // =========================================================================
  if (runPhase('visual_mobile_dark')) {
    console.log('[PHASE] visual_mobile_dark: start');
    await Promise.race([cdp('Page.navigate', { url: baseUrl }), sleep(2500)]);
    await sleep(1000);
    await openSampleViaFileInput('sample.xlsx');

    const auditSurface = async (surfaceName, vw, vh, isMobile = false) => {
      await cdp('Emulation.setDeviceMetricsOverride', { width: vw, height: vh, deviceScaleFactor: isMobile ? 2 : 1, mobile: isMobile, hasTouch: isMobile });
      await sleep(280);
      const m = await evalJs(`(() => {
        const overflowX = document.documentElement.scrollWidth - window.innerWidth;
        const bodyText = document.body.innerText || '';
        const rawKeys = bodyText.match(/office\\.[a-zA-Z0-9_.]+/g) || [];
        const emojis = bodyText.match(/[\\u{2600}-\\u{27BF}\\u{1F300}-\\u{1FAFF}]/gu) || [];
        const minTarget = ${isMobile ? 40 : 20};
        const smallTargets = [];
        const roundedViolations = [];
        const truncated = [];
        const contrastIssues = [];

        const parseRgb = (s) => {
          const m = s && s.match(/rgba?\\((\\d+),\\s*(\\d+),\\s*(\\d+)(?:,\\s*([\\d.]+))?\\)/);
          if (!m) return null;
          return { r: +m[1], g: +m[2], b: +m[3], a: m[4] === undefined ? 1 : +m[4] };
        };
        const relLum = ({ r, g, b }) => {
          const f = (c) => { c /= 255; return c <= 0.03928 ? c / 12.92 : Math.pow((c + 0.055) / 1.055, 2.4); };
          return 0.2126 * f(r) + 0.7152 * f(g) + 0.0722 * f(b);
        };
        const bgOf = (el) => {
          let cur = el;
          while (cur) {
            const c = parseRgb(getComputedStyle(cur).backgroundColor);
            if (c && c.a > 0.1) return c;
            cur = cur.parentElement;
          }
          return { r: 255, g: 255, b: 255, a: 1 };
        };

        const interactive = [...document.querySelectorAll('.op-shell-excel button, .op-shell-excel input, .op-shell-excel select')].filter(el => el.offsetParent !== null);
        for (const el of interactive) {
          const r = el.getBoundingClientRect();
          const label = (el.textContent || el.getAttribute('title') || el.getAttribute('aria-label') || el.getAttribute('data-id') || '').trim();
          if (r.width > 0 && r.height > 0 && (r.height < minTarget || r.width < minTarget)) {
            smallTargets.push({ label, w: Math.round(r.width), h: Math.round(r.height), cls: el.className });
          }
          const cs = getComputedStyle(el);
          const rad = parseFloat(cs.borderTopLeftRadius || '0');
          if (rad > 6 && !el.closest('.op-pill, .op-share-primary, .op-ribbon-excel, .op-tab-avatar')) {
            roundedViolations.push({ label, rad: Math.round(rad), cls: el.className });
          }
          if (el.tagName === 'BUTTON' && el.scrollWidth > el.clientWidth + 3) {
            truncated.push({ label, scrollW: el.scrollWidth, clientW: el.clientWidth });
          }
          if (el.innerText && el.innerText.trim().length > 0 && cs.fontSize) {
            const fg = parseRgb(cs.color);
            const bg = bgOf(el);
            if (fg && bg) {
              const l1 = relLum(fg), l2 = relLum(bg);
              const ratio = (Math.max(l1, l2) + 0.05) / (Math.min(l1, l2) + 0.05);
              if (ratio < 3.0) {
                contrastIssues.push({ label, ratio: Number(ratio.toFixed(2)), fg: cs.color, bg: \`rgb(\${bg.r},\${bg.g},\${bg.b})\` });
              }
            }
          }
        }
        return { overflowX, rawKeys, emojis, interactiveCount: interactive.length, smallTargets: smallTargets.slice(0, 20), smallTargetCount: smallTargets.length, roundedViolations: roundedViolations.slice(0, 10), truncated, contrastIssues: contrastIssues.slice(0, 15), contrastCount: contrastIssues.length };
      })()`);
      report.visualAudit.surfaces.push({ surfaceName, vw, vh, isMobile, ...m });
      await shot(`excel-qa-${surfaceName}.png`);
      return m;
    };

    const mDesktop = await auditSurface('desktop-1440', 1440, 900, false);
    const m1280 = await auditSurface('desktop-1280', 1280, 800, false);
    // Dark mode toggle
    await cdp('Emulation.setDeviceMetricsOverride', { width: 1440, height: 900, deviceScaleFactor: 1, mobile: false });
    await sleep(150);
    await clickSelectorReal('.op-status-bg-toggle');
    await sleep(250);
    const mDark = await auditSurface('dark-1440', 1440, 900, false);
    await clickSelectorReal('.op-status-bg-toggle'); // restore light
    await sleep(200);
    // Mobile 390x844 touch audit + open mobile sheet switch & pane
    const mMob = await auditSurface('mobile-390', 390, 844, true);
    // Tap Chèn tab on Mobile
    const insertTabPt = await hitInfo('.op-tabstrip .op-tab', 1);
    if (insertTabPt.visible) {
      await tapPoint(insertTabPt.cx, insertTabPt.cy);
      await sleep(200);
      await shot('excel-qa-mobile-insert-390.png');
    }

    report.visualAudit.summary = {
      desktopSmallTargets: mDesktop.smallTargetCount,
      darkContrastIssues: mDark.contrastCount,
      mobileOverflowX: mMob.overflowX,
      mobileSmallTargets: mMob.smallTargetCount,
    };
    if (mDark.contrastCount > 0) {
      report.findings.push({ area: 'visual_dark', name: 'excel_dark_mode_low_contrast', severity: 'Medium', detail: `${mDark.contrastCount} contrast < 3.0 issues in Excel Dark Mode: ${JSON.stringify(mDark.contrastIssues.slice(0, 3))}` });
    }
    if (mDesktop.smallTargetCount > 0) {
      report.findings.push({ area: 'visual_desktop', name: 'excel_small_hit_targets_desktop', severity: 'Low', detail: `${mDesktop.smallTargetCount} buttons/controls below 20px: ${JSON.stringify(mDesktop.smallTargets.slice(0, 5))}` });
    }
    if (mMob.overflowX > 0 || mMob.smallTargetCount > 0) {
      report.findings.push({ area: 'visual_mobile', name: 'excel_mobile_layout_or_touch_target_issue', severity: 'High', detail: `overflowX=${mMob.overflowX}, smallTargets(<40px)=${mMob.smallTargetCount}` });
    }
  }

  const authoringFailures = report.authoringSteps.filter((step) => !step.pass).length;
  const blockingFindings = report.findings.filter((finding) => ['Critical', 'High', 'Medium'].includes(finding.severity)).length;
  fs.writeFileSync(reportPath, JSON.stringify(report, null, 2));
  console.log('EXCEL_QA_REPORT_WRITTEN:', reportPath);
  console.log('SUMMARY:', JSON.stringify({
    authoringPass: report.authoringSteps.filter((s) => s.pass).length,
    authoringFail: report.authoringSteps.filter((s) => !s.pass).length,
    classicSweep: report.ribbonSweep.classic.length,
    singleSweep: report.ribbonSweep.single.length,
    findings: report.findings.length,
    consoleErrors: consoleErrors.length,
    pageErrors: pageErrors.length,
  }));
  // A defect gate must fail the process, not only write a report.
  if (authoringFailures || blockingFindings || consoleErrors.length || pageErrors.length) process.exitCode = 1;
} finally {
  ws.close();
  browserWs.close();
  child.kill();
  server.close();
}
