import http from 'node:http';
import fs from 'node:fs';
import os from 'node:os';
import path from 'node:path';
import { spawn } from 'node:child_process';
import { fileURLToPath } from 'node:url';

const __dirname = path.dirname(fileURLToPath(import.meta.url));
const repoRoot = path.resolve(__dirname, '../../../..');
const distDir = path.join(repoRoot, 'src/frontend/web/dist/modules/office-webapp');
const samplesDir = path.join(__dirname, '../samples');
const evidenceDir = path.join(repoRoot, 'docs/sprints/sprint_12_office_webapp/08_testing/evidence');
fs.mkdirSync(evidenceDir, { recursive: true });

const edgePath = [
  'C:\\Program Files (x86)\\Microsoft\\Edge\\Application\\msedge.exe',
  'C:\\Program Files\\Microsoft\\Edge\\Application\\msedge.exe',
].find((p) => fs.existsSync(p));
if (!edgePath) throw new Error('Microsoft Edge not found');

const MIME = {
  '.html': 'text/html; charset=utf-8',
  '.js': 'application/javascript; charset=utf-8',
  '.mjs': 'application/javascript; charset=utf-8',
  '.css': 'text/css; charset=utf-8',
  '.json': 'application/json; charset=utf-8',
  '.svg': 'image/svg+xml',
  '.png': 'image/png',
  '.pptx': 'application/vnd.openxmlformats-officedocument.presentationml.presentation',
  '.woff2': 'font/woff2',
};

function startServer() {
  return new Promise((resolve) => {
    const server = http.createServer((req, res) => {
      const reqUrl = new URL(req.url || '/', 'http://127.0.0.1');
      let pathname = decodeURIComponent(reqUrl.pathname);
      if (pathname.startsWith('/modules/office-webapp/')) {
        pathname = pathname.slice('/modules/office-webapp'.length);
      }
      if (pathname === '/samples/sample.pptx') {
        res.writeHead(200, { 'Content-Type': MIME['.pptx'] });
        fs.createReadStream(path.join(samplesDir, 'sample.pptx')).pipe(res);
        return;
      }
      let filePath = path.join(distDir, pathname === '/' ? 'index.html' : pathname);
      if (!fs.existsSync(filePath) || fs.statSync(filePath).isDirectory()) {
        filePath = path.join(distDir, 'index.html');
      }
      const ext = path.extname(filePath);
      res.writeHead(200, { 'Content-Type': MIME[ext] || 'application/octet-stream' });
      fs.createReadStream(filePath).pipe(res);
    });
    server.listen(0, '127.0.0.1', () => resolve({ server, port: server.address().port }));
  });
}

function sleep(ms) { return new Promise((r) => setTimeout(r, ms)); }

function assert(cond, msg) {
  if (!cond) throw new Error(`ASSERT FAIL: ${msg}`);
}

class CdpClient {
  constructor(ws) {
    this.ws = ws;
    this.id = 0;
    this.pending = new Map();
    this.consoleErrors = [];
    this.uploads = [];
    ws.addEventListener('message', (ev) => {
      const msg = JSON.parse(String(ev.data));
      if (msg.id && this.pending.has(msg.id)) {
        const { resolve, reject } = this.pending.get(msg.id);
        this.pending.delete(msg.id);
        if (msg.error) reject(new Error(JSON.stringify(msg.error)));
        else resolve(msg.result);
      } else if (msg.method === 'Runtime.consoleAPICalled' && msg.params?.type === 'error') {
        this.consoleErrors.push(msg.params.args?.map((a) => a.value ?? a.description).join(' '));
      } else if (msg.method === 'Runtime.exceptionThrown') {
        this.consoleErrors.push(msg.params?.exceptionDetails?.text || 'exceptionThrown');
      } else if (msg.method === 'Network.requestWillBeSent') {
        const u = msg.params?.request?.url || '';
        const m = msg.params?.request?.method || '';
        if (m !== 'GET' && !u.startsWith('blob:') && !u.startsWith('data:')) this.uploads.push(`${m} ${u}`);
      }
    });
  }
  send(method, params = {}) {
    return new Promise((resolve, reject) => {
      const id = ++this.id;
      this.pending.set(id, { resolve, reject });
      this.ws.send(JSON.stringify({ id, method, params }));
    });
  }
  async evalJs(expression) {
    const res = await this.send('Runtime.evaluate', { expression, awaitPromise: true, returnByValue: true });
    if (res.exceptionDetails) throw new Error(res.exceptionDetails.text + ': ' + JSON.stringify(res.exceptionDetails.exception));
    return res.result?.value;
  }
  async screenshot(fileName) {
    const { data } = await this.send('Page.captureScreenshot', { format: 'png' });
    fs.writeFileSync(path.join(evidenceDir, fileName), Buffer.from(data, 'base64'));
  }
}

async function openSamplePptx(cdp, baseUrl, extraQuery = '') {
  const target = `${baseUrl}/?app=ppt${extraQuery ? '&' + extraQuery : ''}`;
  await cdp.send('Page.navigate', { url: target });
  await sleep(900);
  await cdp.evalJs(`(async () => {
    const r = await fetch('/samples/sample.pptx');
    const b = new Uint8Array(await r.arrayBuffer());
    const file = new File([b], 'sample.pptx', { type: '${MIME['.pptx']}' });
    const dt = new DataTransfer(); dt.items.add(file);
    const input = document.querySelector('#office-file-input');
    input.files = dt.files;
    input.dispatchEvent(new Event('change', { bubbles: true }));
  })()`);
  for (let i = 0; i < 60; i++) {
    const ok = await cdp.evalJs(`Boolean(document.querySelector('#office-ppt-stage'))`);
    if (ok) break;
    await sleep(100);
  }
  assert(await cdp.evalJs(`Boolean(document.querySelector('#office-ppt-stage'))`), 'PPT stage did not render');
  await sleep(250);
}

function parseRgb(str) {
  const m = /rgba?\((\d+),\s*(\d+),\s*(\d+)(?:,\s*([0-9.]+))?\)/.exec(str || '');
  if (!m) return null;
  return { r: Number(m[1]), g: Number(m[2]), b: Number(m[3]), a: m[4] === undefined ? 1 : Number(m[4]) };
}

function isDarkColor(rgb) {
  return rgb && rgb.a >= 0.8 && rgb.r <= 85 && rgb.g <= 85 && rgb.b <= 85;
}

function isLightColor(rgb) {
  return rgb && rgb.r >= 165 && rgb.g >= 165 && rgb.b >= 165;
}

const { server, port } = await startServer();
const baseUrl = `http://127.0.0.1:${port}`;
const userData = fs.mkdtempSync(path.join(os.tmpdir(), 'qa-ppt-'));
let child;
let ws;

try {
  const dbgPort = 9335;
  child = spawn(edgePath, [
    `--remote-debugging-port=${dbgPort}`,
    `--user-data-dir=${userData}`,
    '--headless=new',
    '--disable-gpu',
    '--window-size=1440,900',
    'about:blank',
  ], { stdio: 'ignore' });

  let targets;
  for (let i = 0; i < 50; i++) {
    try {
      const r = await fetch(`http://127.0.0.1:${dbgPort}/json/list`);
      targets = await r.json();
      if (targets.length) break;
    } catch { /* wait */ }
    await sleep(150);
  }
  const pageTarget = targets.find((t) => t.type === 'page') || targets[0];
  ws = new WebSocket(pageTarget.webSocketDebuggerUrl);
  await new Promise((res, rej) => { ws.onopen = res; ws.onerror = rej; });
  const cdp = new CdpClient(ws);
  await cdp.send('Runtime.enable');
  await cdp.send('Page.enable');
  await cdp.send('Network.enable');
  await cdp.send('Emulation.setDeviceMetricsOverride', { width: 1440, height: 900, deviceScaleFactor: 1, mobile: false });

  // ==================== LIGHT MODE SUITE ====================
  await openSamplePptx(cdp, baseUrl);
  const lightShellOk = await cdp.evalJs(`Boolean(document.querySelector('.op-office-root.op-shell-ppt')) && !document.querySelector('.op-office-root.op-shell-dark')`);
  assert(lightShellOk, 'Light mode shell class mismatch');

  const stageMetrics = await cdp.evalJs(`(() => {
    const thumb = document.querySelector('#office-ppt-thumbs')?.getBoundingClientRect();
    const stage = document.querySelector('#office-ppt-stage')?.getBoundingClientRect();
    const notes = document.querySelector('#office-ppt-notes-bar')?.getBoundingClientRect();
    return {
      thumbW: Math.round(thumb?.width || 0),
      stageW: Math.round(stage?.width || 0),
      stageH: Math.round(stage?.height || 0),
      ratio: stage ? Number((stage.width / stage.height).toFixed(2)) : 0,
      notesH: Math.round(notes?.height || 0),
      thumbs: document.querySelectorAll('.op-ppt-thumb').length,
      undoDisabledInitially: Boolean(document.querySelector('#office-ppt-btn-undo')?.disabled),
    };
  })()`);
  assert(stageMetrics.thumbW === 256, `Expected thumbnail pane 256px, got ${stageMetrics.thumbW}`);
  assert(Math.abs(stageMetrics.ratio - 1.78) <= 0.05, `Expected 16:9 ratio, got ${stageMetrics.ratio}`);
  assert(Math.abs(stageMetrics.notesH - 32) <= 1, `Expected collapsed notes bar ~32px, got ${stageMetrics.notesH}`);
  assert(stageMetrics.undoDisabledInitially, 'Expected Undo button disabled initially');
  await cdp.screenshot('task-476-stage.png');

  // Add slide -> Undo enabled -> Undo -> Redo
  const initialSlides = stageMetrics.thumbs;
  await cdp.evalJs(`document.querySelector('#office-ppt-btn-new-slide')?.click();`);
  await sleep(200);
  const afterAdd = await cdp.evalJs(`({
    slides: document.querySelectorAll('.op-ppt-thumb').length,
    undoEnabled: !document.querySelector('#office-ppt-btn-undo')?.disabled,
    statusText: document.querySelector('.op-statusbar')?.textContent || '',
  })`);
  assert(afterAdd.slides === initialSlides + 1, `Slide add failed: ${JSON.stringify(afterAdd)}`);
  assert(afterAdd.undoEnabled, 'Undo should be enabled after add slide');
  await cdp.evalJs(`document.querySelector('#office-ppt-btn-undo')?.click();`);
  await sleep(200);
  assert(await cdp.evalJs(`document.querySelectorAll('.op-ppt-thumb').length`) === initialSlides, 'Undo did not revert add slide');
  await cdp.evalJs(`document.querySelector('#office-ppt-btn-redo')?.click();`);
  await sleep(200);
  assert(await cdp.evalJs(`document.querySelectorAll('.op-ppt-thumb').length`) === initialSlides + 1, 'Redo did not reapply add slide');

  // Insert rectangle -> verify 8 x 10px handles + rotate + Bold button enabled
  await cdp.evalJs(`Array.from(document.querySelectorAll('.op-tab')).find(b => { const t = (b.textContent || '').trim().toLowerCase(); return t === 'chèn' || t === 'insert'; })?.click();`);
  await sleep(200);
  await cdp.evalJs(`document.querySelector('#office-ppt-btn-add-rect')?.click();`);
  await sleep(250);
  const selectionMetrics = await cdp.evalJs(`(() => {
    const hs = Array.from(document.querySelectorAll('.op-ppt-handle:not(.op-ppt-handle-rotate)'));
    const rot = document.querySelector('#office-ppt-handle-rotate');
    return { handleCount: hs.length, hasRotate: Boolean(rot), hRects: hs.map(h => { const r = h.getBoundingClientRect(); return { id: h.id, w: Math.round(r.width), h: Math.round(r.height) }; }) };
  })()`);
  assert(selectionMetrics.handleCount === 8 && selectionMetrics.hasRotate, `Bad handles: ${JSON.stringify(selectionMetrics)}`);
  assert(selectionMetrics.hRects.every((h) => h.w === 10 && h.h === 10), `Handles not 10x10: ${JSON.stringify(selectionMetrics.hRects)}`);
  await cdp.screenshot('task-476-selection.png');

  // Toggle Bold on Home tab
  await cdp.evalJs(`Array.from(document.querySelectorAll('.op-tab')).find(b => { const t = (b.textContent || '').trim().toLowerCase(); return t === 'trang chủ' || t === 'home'; })?.click();`);
  await sleep(150);
  assert(await cdp.evalJs(`!document.querySelector('#office-ppt-btn-bold')?.disabled`), 'Bold button should be enabled when shape selected');
  await cdp.evalJs(`document.querySelector('#office-ppt-btn-bold')?.click();`);
  await sleep(150);
  assert(await cdp.evalJs(`document.querySelector('#office-ppt-btn-bold')?.classList.contains('op-ppt-rb-active')`), 'Bold button did not activate');

  // Zoom geometry accuracy check @ 50%, 100%, 150%
  const geometry = [];
  for (const targetZoom of [50, 100, 150]) {
    for (let step = 0; step < 12; step++) {
      const cur = await cdp.evalJs(`parseInt(document.querySelector('#office-ppt-zoom-value')?.textContent || '100', 10)`);
      if (cur === targetZoom) break;
      await cdp.evalJs(`document.querySelector('${cur < targetZoom ? '#office-ppt-zoom-in' : '#office-ppt-zoom-out'}')?.click();`);
      await sleep(60);
    }
    await sleep(120);
    const g = await cdp.evalJs(`(() => {
      const st = document.querySelector('#office-ppt-stage')?.getBoundingClientRect();
      const sh = document.querySelector('.op-ppt-shape-node.op-ppt-selected')?.getBoundingClientRect();
      const h = document.querySelector('#office-ppt-handle-se')?.getBoundingClientRect();
      return { zoom: ${targetZoom}, stageW: Math.round(st.width), shapeW: Math.round(sh.width), seOffsetDx: Math.round((h.left + h.width / 2) - sh.right), seOffsetDy: Math.round((h.top + h.height / 2) - sh.bottom) };
    })()`);
    assert(Math.abs(g.seOffsetDx) <= 1 && Math.abs(g.seOffsetDy) <= 1, `Zoom ${targetZoom}% handle drift: ${JSON.stringify(g)}`);
    geometry.push(g);
  }
  await cdp.evalJs(`document.querySelector('#office-ppt-zoom-fit')?.click();`);
  await sleep(150);

  // Effects drawer
  await cdp.evalJs(`Array.from(document.querySelectorAll('.op-tab')).find(b => b.textContent.toLowerCase().includes('chuyển tiếp') || b.textContent.toLowerCase().includes('transition'))?.click();`);
  await sleep(150);
  await cdp.evalJs(`document.querySelector('#office-ppt-btn-effects')?.click();`);
  await sleep(200);
  assert(await cdp.evalJs(`Boolean(document.querySelector('#office-ppt-drawer-effects'))`), 'Effects drawer missing');
  await cdp.evalJs(`document.querySelector('#office-ppt-anim-add')?.click();`);
  await sleep(150);
  await cdp.screenshot('task-476-effects.png');
  await cdp.evalJs(`document.querySelector('#office-ppt-drawer-close')?.click();`);

  // Slide Sorter
  await cdp.evalJs(`Array.from(document.querySelectorAll('.op-tab')).find(b => { const t = (b.textContent || '').trim().toLowerCase(); return t === 'xem' || t === 'view'; })?.click();`);
  await sleep(150);
  await cdp.evalJs(`document.querySelector('#office-ppt-view-sorter')?.click();`);
  await sleep(200);
  assert(await cdp.evalJs(`Boolean(document.querySelector('#office-ppt-sorter'))`), 'Slide Sorter missing');
  await cdp.screenshot('task-476-sorter.png');
  await cdp.evalJs(`document.querySelector('#office-ppt-sorter-close')?.click();`);
  await sleep(150);

  // Slideshow single-overlay assertion
  await cdp.evalJs(`Array.from(document.querySelectorAll('.op-tab')).find(b => { const t = (b.textContent || '').trim().toLowerCase(); return t.includes('trình chiếu') || t.includes('slide show') || t.includes('slideshow'); })?.click();`);
  await sleep(150);
  await cdp.evalJs(`document.querySelector('#office-ppt-btn-present')?.click();`);
  await sleep(250);
  assert(await cdp.evalJs(`Boolean(document.querySelector('#office-ppt-present-hud'))`), 'Slideshow HUD missing');
  assert(await cdp.evalJs(`!document.querySelector('.op-present-overlay')`), 'Duplicate legacy .op-present-overlay found!');
  await cdp.screenshot('task-476-slideshow.png');
  await cdp.evalJs(`document.querySelector('#office-ppt-present-exit')?.click();`);
  await sleep(150);

  // Mobile Light 390x844 + 844x390
  await cdp.send('Emulation.setDeviceMetricsOverride', { width: 390, height: 844, deviceScaleFactor: 2, mobile: true });
  await sleep(300);
  const mobile390 = await cdp.evalJs(`({ scrollW: document.documentElement.scrollWidth, innerW: window.innerWidth, overflow: document.documentElement.scrollWidth - window.innerWidth })`);
  assert(mobile390.overflow <= 1, `Mobile 390 overflow: ${JSON.stringify(mobile390)}`);
  await cdp.screenshot('task-476-mobile-390.png');

  await cdp.send('Emulation.setDeviceMetricsOverride', { width: 844, height: 390, deviceScaleFactor: 2, mobile: true });
  await sleep(250);
  const mobile844 = await cdp.evalJs(`({ scrollW: document.documentElement.scrollWidth, innerW: window.innerWidth, overflow: document.documentElement.scrollWidth - window.innerWidth })`);
  assert(mobile844.overflow <= 1, `Mobile 844 overflow: ${JSON.stringify(mobile844)}`);

  // ==================== DARK MODE SUITE ====================
  await cdp.send('Emulation.setDeviceMetricsOverride', { width: 1440, height: 900, deviceScaleFactor: 1, mobile: false });
  await openSamplePptx(cdp, baseUrl, 'dark=1');
  await cdp.evalJs(`document.querySelector('#office-ppt-notes-toggle')?.click();`);
  await sleep(200);
  const darkCheck = await cdp.evalJs(`(() => {
    const pick = (sel) => {
      const el = document.querySelector(sel);
      if (!el) return null;
      const cs = getComputedStyle(el);
      return { bg: cs.backgroundColor, color: cs.color };
    };
    return {
      hasShellPpt: Boolean(document.querySelector('.op-office-root.op-shell-ppt')),
      hasShellDark: Boolean(document.querySelector('.op-office-root.op-shell-dark')),
      titlebar: pick('.op-titlebar'),
      tabstrip: pick('.op-tabstrip'),
      ribbon: pick('#office-ppt-ribbon'),
      rbBtn: pick('#office-ppt-btn-new-slide'),
      thumbs: pick('#office-ppt-thumbs'),
      canvasWrap: pick('#office-ppt-canvas-wrap'),
      stage: pick('#office-ppt-stage'),
      notesBar: pick('#office-ppt-notes-bar'),
      notesInput: pick('#office-ppt-notes-input'),
      statusbar: pick('.op-statusbar'),
    };
  })()`);
  assert(darkCheck.hasShellPpt && darkCheck.hasShellDark, `Dark shell classes missing: ${JSON.stringify(darkCheck)}`);
  for (const key of ['titlebar', 'tabstrip', 'ribbon', 'thumbs', 'canvasWrap', 'notesBar', 'notesInput', 'statusbar']) {
    const bg = parseRgb(darkCheck[key]?.bg);
    assert(isDarkColor(bg), `Dark surface "${key}" is not dark: ${JSON.stringify(darkCheck[key])}`);
  }
  const rbText = parseRgb(darkCheck.rbBtn?.color);
  assert(isLightColor(rbText), `Ribbon button text low contrast in dark mode: ${JSON.stringify(darkCheck.rbBtn)}`);
  const stageBg = parseRgb(darkCheck.stage?.bg);
  assert(stageBg && stageBg.r >= 240 && stageBg.g >= 240 && stageBg.b >= 240, `Slide stage should stay white paper in dark mode, got: ${JSON.stringify(darkCheck.stage)}`);
  await cdp.screenshot('task-476-dark-stage.png');

  // Dark Design drawer
  await cdp.evalJs(`Array.from(document.querySelectorAll('.op-tab')).find(b => { const t = (b.textContent || '').trim().toLowerCase(); return t.includes('thiết kế') || t === 'design'; })?.click();`);
  await sleep(150);
  await cdp.evalJs(`document.querySelector('#office-ppt-btn-design')?.click();`);
  await sleep(200);
  const darkDesign = await cdp.evalJs(`(() => {
    const d = document.querySelector('#office-ppt-drawer-design');
    const c = document.querySelector('.op-ppt-theme-card');
    return {
      drawerBg: d ? getComputedStyle(d).backgroundColor : null,
      cardBg: c ? getComputedStyle(c).backgroundColor : null,
      cardColor: c ? getComputedStyle(c).color : null,
    };
  })()`);
  assert(isDarkColor(parseRgb(darkDesign.drawerBg)), `Dark design drawer not dark: ${JSON.stringify(darkDesign)}`);
  assert(isDarkColor(parseRgb(darkDesign.cardBg)), `Dark theme card not dark: ${JSON.stringify(darkDesign)}`);
  assert(isLightColor(parseRgb(darkDesign.cardColor)), `Dark theme card text low contrast: ${JSON.stringify(darkDesign)}`);
  await cdp.screenshot('task-476-dark-design.png');
  await cdp.evalJs(`document.querySelector('#office-ppt-drawer-close')?.click();`);

  // Dark Effects drawer
  await cdp.evalJs(`Array.from(document.querySelectorAll('.op-tab')).find(b => b.textContent.toLowerCase().includes('chuyển tiếp') || b.textContent.toLowerCase().includes('transition'))?.click();`);
  await sleep(150);
  await cdp.evalJs(`document.querySelector('#office-ppt-btn-effects')?.click();`);
  await sleep(200);
  const darkEffects = await cdp.evalJs(`(() => {
    const d = document.querySelector('#office-ppt-drawer-effects');
    const sel = document.querySelector('#office-ppt-trans-type');
    return { drawerBg: d ? getComputedStyle(d).backgroundColor : null, selBg: sel ? getComputedStyle(sel).backgroundColor : null, selColor: sel ? getComputedStyle(sel).color : null };
  })()`);
  assert(isDarkColor(parseRgb(darkEffects.drawerBg)) && isDarkColor(parseRgb(darkEffects.selBg)) && isLightColor(parseRgb(darkEffects.selColor)), `Dark effects drawer check failed: ${JSON.stringify(darkEffects)}`);
  await cdp.screenshot('task-476-dark-effects.png');
  await cdp.evalJs(`document.querySelector('#office-ppt-drawer-close')?.click();`);

  // Dark Slide Sorter
  await cdp.evalJs(`Array.from(document.querySelectorAll('.op-tab')).find(b => { const t = (b.textContent || '').trim().toLowerCase(); return t === 'xem' || t === 'view'; })?.click();`);
  await sleep(150);
  await cdp.evalJs(`document.querySelector('#office-ppt-view-sorter')?.click();`);
  await sleep(200);
  const darkSorterBg = await cdp.evalJs(`getComputedStyle(document.querySelector('#office-ppt-sorter')).backgroundColor`);
  assert(isDarkColor(parseRgb(darkSorterBg)), `Dark sorter not dark: ${darkSorterBg}`);
  await cdp.screenshot('task-476-dark-sorter.png');
  await cdp.evalJs(`document.querySelector('#office-ppt-sorter-close')?.click();`);
  await sleep(150);

  // Dark Mobile 390x844
  await cdp.send('Emulation.setDeviceMetricsOverride', { width: 390, height: 844, deviceScaleFactor: 2, mobile: true });
  await sleep(300);
  const darkMobile390 = await cdp.evalJs(`({ scrollW: document.documentElement.scrollWidth, innerW: window.innerWidth, overflow: document.documentElement.scrollWidth - window.innerWidth })`);
  assert(darkMobile390.overflow <= 1, `Dark Mobile 390 overflow: ${JSON.stringify(darkMobile390)}`);
  await cdp.screenshot('task-476-dark-mobile-390.png');

  // Viewing Mode lock test
  await cdp.send('Emulation.setDeviceMetricsOverride', { width: 1440, height: 900, deviceScaleFactor: 1, mobile: false });
  await openSamplePptx(cdp, baseUrl, 'mode=view');
  assert(await cdp.evalJs(`Boolean(document.querySelector('#office-ppt-btn-new-slide')?.disabled)`), 'New Slide should be disabled in Viewing Mode');

  const fatalErrors = cdp.consoleErrors.filter((e) => !/Fullscreen|favicon/i.test(e));
  assert(fatalErrors.length === 0, `Console errors: ${JSON.stringify(fatalErrors)}`);
  assert(cdp.uploads.length === 0, `Unexpected upload requests: ${JSON.stringify(cdp.uploads)}`);

  fs.writeFileSync(path.join(evidenceDir, 'task-476-geometry.json'), JSON.stringify({ generatedAt: new Date().toISOString(), geometry }, null, 2) + '\n');
  fs.writeFileSync(path.join(evidenceDir, 'task-476-ppt-qa.json'), JSON.stringify({
    generatedAt: new Date().toISOString(),
    status: 'PASS',
    stageMetrics,
    selectionMetrics,
    geometry,
    mobile390,
    mobile844,
    darkCheck: { hasShellPpt: darkCheck.hasShellPpt, hasShellDark: darkCheck.hasShellDark, ribbonBg: darkCheck.ribbon?.bg, canvasWrapBg: darkCheck.canvasWrap?.bg, stageBg: darkCheck.stage?.bg, notesBg: darkCheck.notesBar?.bg, statusBg: darkCheck.statusbar?.bg },
    darkDesign,
    darkEffects,
    darkSorterBg,
    darkMobile390,
    viewingModeLocked: true,
    singleSlideshowOverlay: true,
    consoleErrors: fatalErrors,
    uploadRequests: cdp.uploads,
    screenshots: [
      'task-476-stage.png', 'task-476-selection.png', 'task-476-effects.png',
      'task-476-sorter.png', 'task-476-slideshow.png', 'task-476-mobile-390.png',
      'task-476-dark-stage.png', 'task-476-dark-design.png', 'task-476-dark-effects.png',
      'task-476-dark-sorter.png', 'task-476-dark-mobile-390.png',
    ],
  }, null, 2) + '\n');

  console.log('PASS qa-ppt-full.mjs — Light + Dark + Geometry + Viewing + Slideshow + Mobile all passed!');
} finally {
  try { ws?.close(); } catch { /* ignore */ }
  try { child?.kill(); } catch { /* ignore */ }
  try { server.close(); } catch { /* ignore */ }
  try { fs.rmSync(userData, { recursive: true, force: true }); } catch { /* ignore */ }
}
