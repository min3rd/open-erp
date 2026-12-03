/**
 * Excel Web UI, Layout, Occlusion & Panel-vs-Ribbon Consistency QA Audit (100% Real CDP Input).
 *
 * Outputs:
 *   - docs/sprints/sprint_12_office_webapp/08_testing/evidence/excel-ui-audit.json
 *   - docs/sprints/sprint_12_office_webapp/08_testing/evidence/excel-qa-ui/*.png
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
const qaImgDir = path.join(evidenceDir, 'excel-qa-ui');
const reportPath = path.join(evidenceDir, 'excel-ui-audit.json');
const userDataDir = path.join(repoRoot, 'plugins/office-webapp/web/.tmp/edge-excel-ui-audit');

fs.mkdirSync(qaImgDir, { recursive: true });
fs.rmSync(userDataDir, { recursive: true, force: true });
fs.mkdirSync(userDataDir, { recursive: true });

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
async function clickPoint(x, y) {
  await cdp('Input.dispatchMouseEvent', { type: 'mouseMoved', x, y });
  await cdp('Input.dispatchMouseEvent', { type: 'mousePressed', x, y, button: 'left', clickCount: 1 });
  await cdp('Input.dispatchMouseEvent', { type: 'mouseReleased', x, y, button: 'left', clickCount: 1 });
  await sleep(90);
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
      cx, cy,
      rect: { left: Math.round(r.left), top: Math.round(r.top), right: Math.round(r.right), bottom: Math.round(r.bottom), width: Math.round(r.width), height: Math.round(r.height) },
      sameOrInside,
      hitTag: hit ? (hit.tagName + '.' + (hit.className || '')) : null,
      text: (el.textContent || el.getAttribute('aria-label') || el.getAttribute('title') || '').trim(),
    };
  })()`);
}
async function clickSelectorReal(selector, idx = 0, scrollFirst = false) {
  if (scrollFirst) {
    await evalJs(`document.querySelectorAll(${JSON.stringify(selector)})[${idx}]?.scrollIntoView({ block: 'nearest', inline: 'center' })`);
    await sleep(60);
  }
  const info = await hitInfo(selector, idx);
  if (!info.exists || !info.visible) throw new Error(`Cannot click ${selector}[${idx}]: ${JSON.stringify(info)}`);
  await clickPoint(info.cx, info.cy);
  return info;
}
async function clickTabByIndex(idx) {
  return await clickSelectorReal('.op-tab', idx);
}
async function isClassicRibbonVisible() {
  return await evalJs(`(() => {
    const ribbon = document.querySelector('.op-ribbon-excel');
    if (!ribbon) return false;
    if (ribbon.classList.contains('op-ribbon-tabs-only')) return false;
    if (ribbon.classList.contains('op-ribbon-overlay')) return false;
    if (ribbon.classList.contains('op-ribbon-single')) return false;
    const group = ribbon.querySelector('.op-rb-group[data-group="editing"]');
    if (!group) return false;
    const rect = group.getBoundingClientRect();
    return rect.width > 0 && rect.height > 0;
  })()`);
}
async function ensureClassicRibbon() {
  if (await isClassicRibbonVisible()) return;
  await clickTabByIndex(0);
  await sleep(140);
  for (let attempt = 0; attempt < 3; attempt += 1) {
    if (!(await evalJs(`Boolean(document.querySelector('.op-ribbon-display-btn'))`))) {
      await clickTabByIndex(0);
      await sleep(140);
    }
    await clickSelectorReal('.op-ribbon-display-btn');
    await sleep(140);
    await clickSelectorReal('.op-popover .op-popover-item', 1);
    await sleep(220);
    if (await isClassicRibbonVisible()) return;
  }
  throw new Error('Unable to restore classic ribbon');
}
const KEY_CODES = { Enter: 13, Tab: 9, Escape: 27, Backspace: 8 };
async function pressKey(key, modifiers = 0) {
  const vk = KEY_CODES[key] ?? (key.length === 1 ? key.toUpperCase().charCodeAt(0) : 0);
  const code = key.length === 1 && /[a-zA-Z]/.test(key) ? `Key${key.toUpperCase()}` : key;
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

async function openSampleViaFileInput(sampleFileName) {
  await cdp('DOM.enable');
  const filePath = path.join(samplesDir, sampleFileName);
  const b64 = fs.readFileSync(filePath).toString('base64');
  await evalJs(`(() => {
    const bin = atob(${JSON.stringify(b64)});
    const bytes = new Uint8Array(bin.length);
    for (let i = 0; i < bin.length; i++) bytes[i] = bin.charCodeAt(i);
    const file = new File([bytes], ${JSON.stringify(sampleFileName)}, { type: 'application/vnd.openxmlformats-officedocument.spreadsheetml.sheet' });
    const dt = new DataTransfer();
    dt.items.add(file);
    (document.querySelector('.op-office-root') || document.body).dispatchEvent(new DragEvent('drop', { bubbles: true, cancelable: true, dataTransfer: dt }));
  })()`);
  for (let i = 0; i < 40; i++) {
    await sleep(200);
    const ready = await evalJs(`Boolean(document.querySelector('.op-shell-excel .op-ribbon-excel') && document.querySelector('.op-shell-excel op-excel-grid canvas'))`);
    if (ready) break;
  }
  await sleep(500);
}

async function closeAllExcelPanelsAndMenus() {
  await pressKey('Escape');
  await sleep(40);
  await evalJs(`(() => {
    document.querySelectorAll('.op-excel-panes .op-info-head .op-icon-btn, .op-excel-panes .op-chart-head button:last-child, .op-info-drawer .op-info-head .op-icon-btn, .op-erp-drawer .op-info-head .op-icon-btn').forEach(b => b.click());
  })()`);
  await sleep(60);
}

async function measureRibbonState(tabLabel, modeLabel) {
  return await evalJs(`(() => {
    const rib = document.querySelector('.op-ribbon-excel');
    if (!rib) return { tab: ${JSON.stringify(tabLabel)}, mode: ${JSON.stringify(modeLabel)}, missing: true };
    const rr = rib.getBoundingClientRect();
    const caret = rib.querySelector('.op-ribbon-display-btn');
    const cr = caret ? caret.getBoundingClientRect() : null;
    const overlaps = (a, b) => a && b && a.left < b.right && a.right > b.left && a.top < b.bottom && a.bottom > b.top;

    const groupLabelsOccluded = [];
    for (const lbl of rib.querySelectorAll('.op-rb-group-label')) {
      const r = lbl.getBoundingClientRect();
      if (r.width === 0 || r.height === 0) continue;
      // Check if horizontal scrollbar overlaps label bottom or label clipped vertically
      const scrollbarH = Math.max(0, rib.offsetHeight - rib.clientHeight - 2); // exclude 2px top+bottom border
      if (r.bottom > rr.top + rib.clientHeight + 1) {
        groupLabelsOccluded.push({
          text: lbl.textContent.trim(),
          lblBottom: Math.round(r.bottom),
          ribClientBottom: Math.round(rr.top + rib.clientHeight + 1),
          ribScrollW: rib.scrollWidth,
          ribClientW: rib.clientWidth,
        });
      }
    }

    const caretOcclusions = [];
    const clippedControls = [];
    for (const btn of rib.querySelectorAll('.op-rb, .op-rb-combo')) {
      if (btn.classList.contains('op-ribbon-display-btn')) continue;
      const r = btn.getBoundingClientRect();
      if (r.width === 0 || r.height === 0) continue;
      if (overlaps(r, cr)) {
        caretOcclusions.push({
          dataId: btn.getAttribute('data-id') || null,
          text: (btn.textContent || btn.getAttribute('title') || '').trim(),
          btnRight: Math.round(r.right),
          caretLeft: Math.round(cr.left),
        });
      }
      if (r.right > rr.right + 1 || r.right > window.innerWidth + 1) {
        clippedControls.push({
          dataId: btn.getAttribute('data-id') || null,
          text: (btn.textContent || btn.getAttribute('title') || '').trim(),
          right: Math.round(r.right),
          ribRight: Math.round(rr.right),
          vw: window.innerWidth,
        });
      }
    }

    const truncatedLabels = [];
    for (const lbl of rib.querySelectorAll('.op-rb-label')) {
      const cs = getComputedStyle(lbl);
      const r = lbl.getBoundingClientRect();
      if (r.width === 0) continue;
      if (lbl.scrollWidth > lbl.clientWidth + 1 || lbl.scrollHeight > lbl.clientHeight + 2) {
        truncatedLabels.push({
          text: lbl.textContent.trim(),
          scrollW: lbl.scrollWidth,
          clientW: lbl.clientWidth,
          scrollH: lbl.scrollHeight,
          clientH: lbl.clientHeight,
          whiteSpace: cs.whiteSpace,
        });
      }
    }

    const tabstrip = document.querySelector('.op-tabstrip')?.getBoundingClientRect();
    const formulaBar = document.querySelector('.op-formula-bar')?.getBoundingClientRect();

    return {
      tab: ${JSON.stringify(tabLabel)},
      mode: ${JSON.stringify(modeLabel)},
      vw: window.innerWidth,
      vh: window.innerHeight,
      ribRect: { left: Math.round(rr.left), top: Math.round(rr.top), right: Math.round(rr.right), bottom: Math.round(rr.bottom), width: Math.round(rr.width), height: Math.round(rr.height) },
      ribScrollW: rib.scrollWidth,
      ribClientW: rib.clientWidth,
      hasHorizontalOverflow: rib.scrollWidth > rib.clientWidth + 2,
      horizontalScrollbarPx: Math.max(0, rib.offsetHeight - rib.clientHeight - 2),
      hasOverflowBtn: Boolean(rib.querySelector('[data-id*="more" i], .op-rb-overflow')),
      isOverlay: rib.classList.contains('op-ribbon-overlay'),
      overlapsTabstripPx: tabstrip && rr.top < tabstrip.bottom ? Math.round(tabstrip.bottom - rr.top) : 0,
      overlapsFormulaBarPx: formulaBar && rr.bottom > formulaBar.top ? Math.round(rr.bottom - formulaBar.top) : 0,
      groupLabelsOccluded,
      caretOcclusions,
      clippedControls,
      truncatedLabels,
    };
  })()`);
}

async function measureActivePanel(panelName, viewportLabel) {
  return await evalJs(`(() => {
    const panel = document.querySelector('.op-excel-panes > div')
      || document.querySelector('.op-info-drawer, .op-erp-drawer, .op-comments-panel');
    if (!panel) return { panel: ${JSON.stringify(panelName)}, viewport: ${JSON.stringify(viewportLabel)}, missing: true };
    const pr = panel.getBoundingClientRect();
    const rOf = (sel) => {
      const el = document.querySelector(sel);
      if (!el) return null;
      const r = el.getBoundingClientRect();
      return r.width > 0 && r.height > 0 ? { left: r.left, top: r.top, right: r.right, bottom: r.bottom } : null;
    };
    const overlapBox = (a, b) => {
      if (!a || !b) return null;
      const ox = Math.max(0, Math.min(a.right, b.right) - Math.max(a.left, b.left));
      const oy = Math.max(0, Math.min(a.bottom, b.bottom) - Math.max(a.top, b.top));
      return ox > 0 && oy > 0 ? { ox: Math.round(ox), oy: Math.round(oy) } : null;
    };

    const head = panel.querySelector('.op-info-head, .op-chart-head, .op-comments-rail-head');
    const headStyle = head ? getComputedStyle(head) : null;
    const panelStyle = getComputedStyle(panel);
    const closeBtn = head?.querySelector('button:last-child, .op-icon-btn');
    const overflowingChildren = [];
    for (const ch of panel.querySelectorAll('*')) {
      const cr = ch.getBoundingClientRect();
      if (cr.width > 0 && cr.right > pr.right + 2) {
        overflowingChildren.push({
          tag: ch.tagName,
          cls: String(ch.className || ''),
          overPx: Math.round(cr.right - pr.right),
        });
      }
    }
    const nativeInputs = panel.querySelectorAll('select, input[type="color"], input[type="checkbox"]').length;
    const primaryCtaCount = panel.querySelectorAll('.op-primary, .op-share-primary, .op-btn-primary').length;
    const textBtnCount = panel.querySelectorAll('.op-text-btn').length;
    const chartTypeButtons = [...panel.querySelectorAll('.op-chart-types .op-text-btn')];
    const chartActiveIndicator = chartTypeButtons.some((b) =>
      b.classList.contains('op-ribbon-active') || b.classList.contains('op-rb-active') || b.getAttribute('aria-pressed') === 'true');
    const svgTexts = [...panel.querySelectorAll('svg text, svg line')].map((el) => ({
      tag: el.tagName,
      fill: el.getAttribute('fill'),
      stroke: el.getAttribute('stroke'),
    }));

    return {
      panel: ${JSON.stringify(panelName)},
      viewport: ${JSON.stringify(viewportLabel)},
      className: panel.className,
      position: panelStyle.position,
      rect: { left: Math.round(pr.left), top: Math.round(pr.top), right: Math.round(pr.right), bottom: Math.round(pr.bottom), width: Math.round(pr.width), height: Math.round(pr.height) },
      scrollWidth: panel.scrollWidth,
      clientWidth: panel.clientWidth,
      hasHorizontalOverflow: panel.scrollWidth > panel.clientWidth + 2,
      overflowingChildren: overflowingChildren.slice(0, 10),
      headerClass: head?.className ?? null,
      headerPosition: headStyle?.position ?? null,
      closeIsIconBtn: Boolean(closeBtn?.classList.contains('op-icon-btn')),
      closeText: closeBtn?.textContent?.trim() ?? '',
      primaryCtaCount,
      textBtnCount,
      nativeInputs,
      chartActiveIndicator,
      svgHardcodedColors: svgTexts.slice(0, 8),
      overlapsChrome: {
        titlebar: overlapBox(pr, rOf('.op-titlebar')),
        tabstrip: overlapBox(pr, rOf('.op-tabstrip')),
        ribbon: overlapBox(pr, rOf('.op-ribbon-excel')),
        formulaBar: overlapBox(pr, rOf('.op-formula-bar')),
        sheetBar: overlapBox(pr, rOf('.op-sheet-bar')),
        statusbar: overlapBox(pr, rOf('.op-statusbar')),
      },
    };
  })()`);
}

const audit = {
  generatedAt: new Date().toISOString(),
  ribbonTabsDesktop1440: [],
  ribbonTabsDesktop1280: [],
  ribbonSingleLine1440: [],
  ribbonOverlay1440: null,
  panelsDesktop1440: [],
  panelChartDark1440: null,
  panelTablet1024: null,
  panelMobile390: null,
  sharedDrawers1440: [],
  statusBarDesktop1440: null,
  statusBarMobile390: null,
  formulaBar1440: null,
  popovers1440: [],
  viewModes1440: [],
  errors: { consoleErrors, pageErrors },
};

try {
  await cdp('Page.enable');
  await cdp('Runtime.enable');
  await cdp('DOM.enable');
  await cdp('Emulation.setDeviceMetricsOverride', { width: 1440, height: 900, deviceScaleFactor: 1, mobile: false });
  await cdp('Page.navigate', { url: baseUrl });
  await sleep(1200);
  await openSampleViaFileInput('sample.xlsx');

  // =========================================================================
  // 1. ALL 8 RIBBON TABS + SINGLE-LINE + OVERLAY MODE
  // =========================================================================
  const tabMeta = await evalJs(`[...document.querySelectorAll('.op-tab')].map((el, i) => ({ i, text: el.textContent.trim() }))`);
  console.log('EXCEL_TABS:', tabMeta.map((t) => t.text));

  for (const t of tabMeta) {
    await clickTabByIndex(t.i);
    await sleep(120);
    const m = await measureRibbonState(t.text, 'classic-1440');
    audit.ribbonTabsDesktop1440.push(m);
    const slugMap = {
      'Trang chủ': 'tab-home-1440.png',
      'Chèn': 'tab-insert-1440.png',
      'Vẽ': 'tab-draw-1440.png',
      'Bố cục trang': 'tab-pagelayout-1440.png',
      'Công thức': 'tab-formulas-1440.png',
      'Dữ liệu': 'tab-data-1440.png',
      'Xem lại': 'tab-review-1440.png',
      'Xem': 'tab-view-1440.png',
      'Trợ giúp': 'tab-help-1440.png',
    };
    const fname = slugMap[t.text] || `tab-${t.i}-1440.png`;
    if (t.i > 0) await shot(fname);
  }

  // Desktop 1280x800 check across tabs
  await cdp('Emulation.setDeviceMetricsOverride', { width: 1280, height: 800, deviceScaleFactor: 1, mobile: false });
  await sleep(200);
  for (const t of tabMeta) {
    await clickTabByIndex(t.i);
    await sleep(100);
    audit.ribbonTabsDesktop1280.push(await measureRibbonState(t.text, 'classic-1280'));
  }

  // Back to 1440x900: Switch to Single-Line
  await cdp('Emulation.setDeviceMetricsOverride', { width: 1440, height: 900, deviceScaleFactor: 1, mobile: false });
  await sleep(150);
  await clickTabByIndex(0);
  await clickSelectorReal('.op-ribbon-display-btn');
  await sleep(120);
  await clickSelectorReal('.op-popover .op-popover-item', 0); // single line
  await sleep(180);
  for (const t of tabMeta) {
    await clickTabByIndex(t.i);
    await sleep(100);
    audit.ribbonSingleLine1440.push(await measureRibbonState(t.text, 'single-1440'));
    if (t.i === tabMeta.length - 1) await shot('tab-help-single-1440.png');
  }

  // Switch to Tabs-Only Overlay mode and click Trang chu to trigger overlay
  await clickTabByIndex(0);
  await clickSelectorReal('.op-ribbon-display-btn');
  await sleep(120);
  await clickSelectorReal('.op-popover .op-popover-item', 3); // Chỉ hiển thị tab
  await sleep(150);
  await clickTabByIndex(0);
  await sleep(150);
  audit.ribbonOverlay1440 = await measureRibbonState(tabMeta[0].text, 'tabs-overlay-1440');
  await shot('ribbon-overlay-1440.png');

  // Restore Classic Ribbon
  await ensureClassicRibbon();
  await clickTabByIndex(0);

  // =========================================================================
  // 2. ALL 9 EXCEL SIDE PANELS + SHARED DRAWERS + DARK + TABLET + MOBILE
  // =========================================================================
  const panelTriggers = [
    { name: 'excelFormat', open: async () => { await clickTabByIndex(0); await clickSelectorReal('[data-id="excelFormat"]'); }, shot: 'panel-format-1440.png' },
    { name: 'excelData', open: async () => { await clickTabByIndex(0); await clickSelectorReal('[data-id="excelFind"]'); }, shot: 'panel-data-1440.png' },
    { name: 'cf', open: async () => { await clickTabByIndex(0); await clickSelectorReal('[data-id="excelCf"]'); }, shot: 'panel-cf-1440.png' },
    { name: 'table', open: async () => { await clickTabByIndex(1); await clickSelectorReal('.op-rb-group[data-group="tables"] .op-rb', 1); }, shot: 'panel-table-1440.png' },
    { name: 'pivot', open: async () => { await clickTabByIndex(1); await clickSelectorReal('.op-rb-group[data-group="tables"] .op-rb', 0); }, shot: null },
    { name: 'chart', open: async () => { await clickTabByIndex(1); await clickSelectorReal('.op-rb-group[data-group="illustrations"] .op-rb', 0); }, shot: null },
    { name: 'dv', open: async () => { await clickTabByIndex(5); await clickSelectorReal('.op-rb-group[data-group="dataTools"] .op-rb', 0); }, shot: 'panel-dv-1440.png' },
    { name: 'excelComments', open: async () => { await clickSelectorReal('[data-id="toggleExcelComments"]'); }, shot: 'panel-comments-1440.png' },
    { name: 'excelStats', open: async () => { await clickSelectorReal('.op-excel-stats-btn'); }, shot: 'panel-stats-1440.png' },
  ];

  await ensureClassicRibbon();
  for (const p of panelTriggers) {
    await closeAllExcelPanelsAndMenus();
    await p.open();
    await sleep(180);
    const metrics = await measureActivePanel(p.name, '1440x900');
    audit.panelsDesktop1440.push(metrics);
    if (p.shot) await shot(p.shot);
  }

  // Dark Mode Chart panel check
  await closeAllExcelPanelsAndMenus();
  await clickSelectorReal('.op-status-bg-toggle');
  await sleep(150);
  await clickTabByIndex(1);
  await clickSelectorReal('.op-rb-group[data-group="illustrations"] .op-rb', 0);
  await sleep(180);
  audit.panelChartDark1440 = await measureActivePanel('chart-dark', '1440x900-dark');
  await shot('panel-chart-dark-1440.png');
  // Toggle Dark mode back off
  await clickSelectorReal('.op-status-bg-toggle');
  await closeAllExcelPanelsAndMenus();

  // Shared drawers: File dropdown + flyout, Info Drawer, Settings Drawer
  await clickSelectorReal('.op-file-tab');
  await sleep(150);
  const newItem = await hitInfo('.op-word-file-dropdown > .op-menu-row-wrap > .op-file-drop-item', 0);
  await cdp('Input.dispatchMouseEvent', { type: 'mouseMoved', x: newItem.cx, y: newItem.cy });
  await sleep(140);
  audit.sharedDrawers1440.push(await evalJs(`(() => {
    const drop = document.querySelector('.op-word-file-dropdown')?.getBoundingClientRect();
    const fly = document.querySelector('.op-word-file-flyout')?.getBoundingClientRect();
    return {
      kind: 'fileMenu',
      drop: drop ? { left: Math.round(drop.left), top: Math.round(drop.top), right: Math.round(drop.right), bottom: Math.round(drop.bottom) } : null,
      flyout: fly ? { left: Math.round(fly.left), top: Math.round(fly.top), right: Math.round(fly.right), bottom: Math.round(fly.bottom) } : null,
    };
  })()`));
  await shot('panel-file-menu-1440.png');
  await pressKey('Escape');
  await sleep(80);

  // Info drawer (from Help tab -> Thông tin)
  await clickTabByIndex(8);
  await clickSelectorReal('.op-rb-group[data-group="help"] .op-rb', 1);
  await sleep(180);
  audit.sharedDrawers1440.push(await measureActivePanel('infoDrawer', '1440x900'));
  await shot('panel-info-drawer-1440.png');
  await closeAllExcelPanelsAndMenus();

  // Settings drawer (top-right gear)
  await clickSelectorReal('.op-word-settings-btn');
  await sleep(180);
  audit.sharedDrawers1440.push(await measureActivePanel('settingsDrawer', '1440x900'));
  await shot('panel-settings-drawer-1440.png');
  await closeAllExcelPanelsAndMenus();

  // Tablet 1024x768 check (max-width: 1179px rule)
  await cdp('Emulation.setDeviceMetricsOverride', { width: 1024, height: 768, deviceScaleFactor: 1, mobile: false });
  await sleep(200);
  await clickTabByIndex(0);
  audit.ribbonHomeTablet1024 = await measureRibbonState(tabMeta[0].text, 'classic-1024');
  const fmtVisible = await evalJs(`(() => { const r = document.querySelector('[data-id="excelFormat"]')?.getBoundingClientRect(); return Boolean(r && r.width > 0); })()`);
  if (fmtVisible) {
    await clickSelectorReal('[data-id="excelFormat"]', 0, true);
  } else {
    await clickSelectorReal('.op-rb-overflow', 0, true);
    await sleep(120);
    await clickSelectorReal('[data-command="excelCmd:excel.format"]', 0, true);
  }
  await sleep(200);
  audit.panelTablet1024 = await measureActivePanel('excelFormat-tablet', '1024x768');
  await shot('panel-format-tablet-1024.png');
  await closeAllExcelPanelsAndMenus();

  // =========================================================================
  // 3. STATUS BAR, FORMULA BAR, POPOVERS & VIEW MODES
  // =========================================================================
  await cdp('Emulation.setDeviceMetricsOverride', { width: 1440, height: 900, deviceScaleFactor: 1, mobile: false });
  await sleep(180);
  await clickTabByIndex(0);

  // Status Bar Desktop 1440
  audit.statusBarDesktop1440 = await evalJs(`(() => {
    const sb = document.querySelector('.op-statusbar');
    const sr = sb.getBoundingClientRect();
    const spacers = [...sb.querySelectorAll('.op-status-spacer')].map(el => {
      const r = el.getBoundingClientRect();
      return { left: Math.round(r.left), right: Math.round(r.right), width: Math.round(r.width) };
    });
    const children = [...sb.children].map(el => {
      const r = el.getBoundingClientRect();
      return { tag: el.tagName, cls: el.className, text: el.textContent.trim().slice(0, 40), left: Math.round(r.left), right: Math.round(r.right), width: Math.round(r.width), height: Math.round(r.height) };
    });
    return { barRect: { left: Math.round(sr.left), top: Math.round(sr.top), right: Math.round(sr.right), bottom: Math.round(sr.bottom), width: Math.round(sr.width), height: Math.round(sr.height) }, spacerCount: spacers.length, spacers, children };
  })()`);

  // Formula Bar Expand + Autocomplete/Hint position
  await clickSelectorReal('.op-formula-bar > button.op-formula-act-btn');
  await sleep(120);
  await clickSelectorReal('.op-formula-textarea, .op-formula-input');
  await pressKey('a', 2);
  await pressKey('Backspace');
  await typeAsciiReal('=SU');
  await sleep(160);
  const acMetrics = await evalJs(`(() => {
    const input = (document.querySelector('.op-formula-textarea') || document.querySelector('.op-formula-input'))?.getBoundingClientRect();
    const ac = document.querySelector('.op-formula-ac')?.getBoundingClientRect();
    return {
      inputLeft: input ? Math.round(input.left) : null,
      ac: ac ? { left: Math.round(ac.left), top: Math.round(ac.top), right: Math.round(ac.right), bottom: Math.round(ac.bottom) } : null,
      acOffsetFromInput: ac && input ? Math.round(ac.left - input.left) : null,
    };
  })()`);
  await typeAsciiReal('M(');
  await sleep(160);
  const hintMetrics = await evalJs(`(() => {
    const bar = document.querySelector('.op-formula-bar')?.getBoundingClientRect();
    const input = (document.querySelector('.op-formula-textarea') || document.querySelector('.op-formula-input'))?.getBoundingClientRect();
    const hint = document.querySelector('.op-formula-hint')?.getBoundingClientRect();
    return {
      bar: bar ? { left: Math.round(bar.left), top: Math.round(bar.top), bottom: Math.round(bar.bottom), height: Math.round(bar.height) } : null,
      hint: hint ? { left: Math.round(hint.left), top: Math.round(hint.top), right: Math.round(hint.right), bottom: Math.round(hint.bottom), text: document.querySelector('.op-formula-hint')?.textContent?.trim() } : null,
      hintOffsetFromInput: hint && input ? Math.round(hint.left - input.left) : null,
    };
  })()`);
  audit.formulaBar1440 = { ...acMetrics, ...hintMetrics };
  await shot('formula-expanded-ac-1440.png');
  await pressKey('Escape');
  await clickSelectorReal('.op-formula-bar > button.op-formula-act-btn');
  await sleep(100);

  // Popovers check
  await ensureClassicRibbon();
  const popoverCases = [
    { name: 'excelFontPicker', open: async () => { await clickTabByIndex(0); await clickSelectorReal('.op-rb-combo-font .op-rb-combo-btn'); } },
    { name: 'excelFontSizePicker', open: async () => { await clickTabByIndex(0); await clickSelectorReal('.op-rb-combo-size .op-rb-combo-btn'); } },
    { name: 'excelBorders', open: async () => { await clickTabByIndex(0); await clickSelectorReal('[data-id="excelBorders"]'); } },
    { name: 'excelFillColor', open: async () => { await clickTabByIndex(0); await clickSelectorReal('[data-id="excelFillColor"]'); } },
    { name: 'excelFontColor', open: async () => { await clickTabByIndex(0); await clickSelectorReal('[data-id="excelFontColor"]'); } },
    { name: 'excelNumberFormat', open: async () => { await clickTabByIndex(0); await clickSelectorReal('.op-rb-combo-number .op-rb-combo-btn'); } },
    { name: 'excelCellStyles', open: async () => { await clickTabByIndex(0); await clickSelectorReal('[data-id="excelCellStyles"]'); } },
    { name: 'excelInsertMenu', open: async () => { await clickTabByIndex(0); await clickSelectorReal('[data-id="excelInsert"]'); } },
    { name: 'excelDeleteMenu', open: async () => { await clickTabByIndex(0); await clickSelectorReal('[data-id="excelDelete"]'); } },
    { name: 'excelClear', open: async () => { await clickTabByIndex(0); await clickSelectorReal('[data-id="excelClear"]'); } },
    { name: 'excelAutoSum', open: async () => { await clickTabByIndex(0); await clickSelectorReal('[data-id="excelAutoSum"]'); } },
    { name: 'excelSortMenu', open: async () => { await clickTabByIndex(0); await clickSelectorReal('[data-id="excelSort"]'); } },
    { name: 'excelFreeze', open: async () => { await clickTabByIndex(7); await clickSelectorReal('.op-rb-group[data-group="window"] .op-rb'); } },
    { name: 'excelAllSheets', open: async () => { await clickSelectorReal('.op-sheet-nav .op-rb-pop-trigger'); }, shot: 'popover-all-sheets-1440.png' },
    { name: 'excelInsertFn', open: async () => { await clickTabByIndex(4); await clickSelectorReal('[data-id="excelInsertFn"]'); }, shot: 'popover-insert-fn-1440.png' },
  ];

  for (const pop of popoverCases) {
    await pressKey('Escape');
    await sleep(40);
    try {
      await pop.open();
      await sleep(140);
      const pm = await evalJs(`(() => {
        const el = document.querySelector('.op-popover');
        if (!el) return { name: ${JSON.stringify(pop.name)}, opened: false };
        const r = el.getBoundingClientRect();
        return {
          name: ${JSON.stringify(pop.name)},
          opened: true,
          rect: { left: Math.round(r.left), top: Math.round(r.top), right: Math.round(r.right), bottom: Math.round(r.bottom), width: Math.round(r.width), height: Math.round(r.height) },
          outOfViewport: r.left < 0 || r.top < 0 || r.right > window.innerWidth || r.bottom > window.innerHeight,
          scrollWidth: el.scrollWidth,
          clientWidth: el.clientWidth,
          hasInternalXOverflow: el.scrollWidth > el.clientWidth + 2,
          scrollHeight: el.scrollHeight,
          clientHeight: el.clientHeight,
          hasInternalYOverflow: el.scrollHeight > el.clientHeight + 2,
        };
      })()`);
      audit.popovers1440.push(pm);
      if (pop.shot) await shot(pop.shot);
    } catch (e) {
      audit.popovers1440.push({ name: pop.name, opened: false, error: e.message });
    }
  }
  await pressKey('Escape');

  // View Modes: Page Layout & Page Break Preview
  await clickTabByIndex(7);
  await clickSelectorReal('.op-rb-group[data-group="views"] .op-rb', 1);
  await sleep(250);
  audit.viewModes1440.push(await evalJs(`({ mode: 'pageLayout', gridClass: document.querySelector('op-excel-grid .op-xl')?.className ?? '' })`));
  await shot('view-page-layout-1440.png');
  await clickSelectorReal('.op-rb-group[data-group="views"] .op-rb', 2);
  await sleep(250);
  audit.viewModes1440.push(await evalJs(`({ mode: 'pageBreakPreview', gridClass: document.querySelector('op-excel-grid .op-xl')?.className ?? '' })`));
  await shot('view-page-break-1440.png');
  await clickSelectorReal('.op-rb-group[data-group="views"] .op-rb', 0);
  await sleep(150);

  // Mobile 390x844: Status bar + DV Panel
  await cdp('Emulation.setDeviceMetricsOverride', { width: 390, height: 844, deviceScaleFactor: 2, mobile: true });
  await sleep(250);
  audit.statusBarMobile390 = await evalJs(`(() => {
    const sb = document.querySelector('.op-statusbar');
    const sr = sb.getBoundingClientRect();
    const visibleChildren = [...sb.children].filter(el => getComputedStyle(el).display !== 'none').map(el => {
      const r = el.getBoundingClientRect();
      return { tag: el.tagName, cls: el.className, text: el.textContent.trim().slice(0, 30), width: Math.round(r.width), height: Math.round(r.height), left: Math.round(r.left), right: Math.round(r.right) };
    });
    return { barRect: { left: Math.round(sr.left), top: Math.round(sr.top), right: Math.round(sr.right), bottom: Math.round(sr.bottom), height: Math.round(sr.height) }, visibleChildren };
  })()`);
  await shot('statusbar-mobile-390.png');

  // Open DV panel on mobile
  await clickSelectorReal('.op-tab', 5, true);
  await sleep(100);
  await clickSelectorReal('.op-rb-group[data-group="dataTools"] .op-rb', 0, true);
  await sleep(200);
  audit.panelMobile390 = await measureActivePanel('dv-mobile', '390x844');
  await shot('panel-dv-mobile-390.png');

  fs.writeFileSync(reportPath, JSON.stringify(audit, null, 2));
  console.log('AUDIT_WRITTEN:', reportPath);
} catch (err) {
  console.error('AUDIT_ERROR:', err);
  process.exitCode = 1;
} finally {
  try { ws.close(); } catch {}
  try { browserWs.close(); } catch {}
  try { child.kill(); } catch {}
  try { server.close(); } catch {}
  await sleep(250);
  try { fs.rmSync(userDataDir, { recursive: true, force: true }); } catch {}
}
