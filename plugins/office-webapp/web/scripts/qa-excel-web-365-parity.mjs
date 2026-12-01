import { spawn } from 'node:child_process';
import fs from 'node:fs';
import http from 'node:http';
import net from 'node:net';
import path from 'node:path';

const resourcesDir = path.resolve('plugins/office-webapp/src/main/resources/META-INF/resources');
const samplesDir = path.resolve('plugins/office-webapp/web/samples');
const evidenceDir = path.resolve('docs/sprints/sprint_12_office_webapp/08_testing/evidence');
fs.mkdirSync(evidenceDir, { recursive: true });

const edge = 'C:\\Program Files (x86)\\Microsoft\\Edge\\Application\\msedge.exe';
const downloadPath = path.join(process.env.TEMP ?? '.', 'edge-excel-365-downloads');
const userData = path.join(process.env.TEMP ?? '.', 'edge-excel-365-parity');
fs.rmSync(downloadPath, { recursive: true, force: true });
fs.mkdirSync(downloadPath, { recursive: true });
try { fs.rmSync(userData, { recursive: true, force: true }); } catch { /* locked */ }

const mimeTypes = {
  '.html': 'text/html; charset=utf-8',
  '.js': 'text/javascript; charset=utf-8',
  '.css': 'text/css; charset=utf-8',
  '.json': 'application/json; charset=utf-8',
  '.svg': 'image/svg+xml',
  '.png': 'image/png',
  '.jpeg': 'image/jpeg',
  '.jpg': 'image/jpeg',
  '.woff2': 'font/woff2',
  '.xlsx': 'application/vnd.openxmlformats-officedocument.spreadsheetml.sheet',
  '.csv': 'text/csv; charset=utf-8',
};

function startStaticServer() {
  return new Promise((resolve) => {
    const server = http.createServer((req, res) => {
      const reqPath = decodeURIComponent((req.url || '/').split('?')[0]);
      const rel = reqPath === '/' ? 'index.html' : reqPath.replace(/^\/+/, '');
      let full;
      if (rel.startsWith('samples/')) {
        full = path.join(samplesDir, rel.slice('samples/'.length));
        if (!full.startsWith(samplesDir) || !fs.existsSync(full) || fs.statSync(full).isDirectory()) {
          res.writeHead(404, { 'Content-Type': 'text/plain; charset=utf-8' });
          res.end('Sample not found');
          return;
        }
      } else {
        full = path.join(resourcesDir, rel);
        if (!full.startsWith(resourcesDir) || !fs.existsSync(full) || fs.statSync(full).isDirectory()) {
          full = path.join(resourcesDir, 'index.html');
        }
      }
      const ext = path.extname(full).toLowerCase();
      res.writeHead(200, { 'Content-Type': mimeTypes[ext] || 'application/octet-stream' });
      fs.createReadStream(full).pipe(res);
    });
    server.listen(0, '127.0.0.1', () => {
      const addr = server.address();
      resolve({ server, url: `http://127.0.0.1:${addr.port}/index.html` });
    });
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

const { server, url } = await startStaticServer();
const cdpPort = await getFreePort();
const child = spawn(edge, [
  '--headless=new', '--disable-gpu', '--hide-scrollbars', '--no-first-run', '--disable-extensions',
  '--no-default-browser-check', '--disable-features=msEdgeFirstRunExperience',
  `--remote-debugging-port=${cdpPort}`, `--user-data-dir=${userData}`, '--window-size=1440,900', 'about:blank',
], { stdio: 'ignore' });

const sleep = (ms) => new Promise((resolve) => setTimeout(resolve, ms));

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
const ws = new WebSocket(target.webSocketDebuggerUrl);
await new Promise((resolve) => ws.addEventListener('open', resolve, { once: true }));

let msgId = 0;
const pending = new Map();
const consoleErrors = [];
const pageErrors = [];

ws.addEventListener('message', (event) => {
  const data = JSON.parse(event.data);
  if (data.id && pending.has(data.id)) {
    const { resolve, reject } = pending.get(data.id);
    pending.delete(data.id);
    if (data.error) reject(new Error(data.error.message));
    else resolve(data.result);
  } else if (data.method === 'Runtime.consoleAPICalled' && data.params?.type === 'error') {
    consoleErrors.push(data.params.args?.map((a) => a.value ?? a.description).join(' '));
  } else if (data.method === 'Runtime.exceptionThrown') {
    pageErrors.push(data.params.exceptionDetails?.text ?? 'exception');
  }
});

function cdp(method, params = {}) {
  return new Promise((resolve, reject) => {
    const id = ++msgId;
    pending.set(id, { resolve, reject });
    ws.send(JSON.stringify({ id, method, params }));
  });
}

async function evalJs(expression) {
  const res = await cdp('Runtime.evaluate', { expression, awaitPromise: true, returnByValue: true });
  if (res.exceptionDetails) {
    throw new Error(`JS Exception: ${res.exceptionDetails.text} ${res.exceptionDetails.exception?.description ?? ''}`);
  }
  return res.result?.value;
}

async function shot(name) {
  const res = await cdp('Page.captureScreenshot', { format: 'png' });
  const filePath = path.join(evidenceDir, name);
  fs.writeFileSync(filePath, Buffer.from(res.data, 'base64'));
  return filePath;
}

function assert(cond, msg) {
  if (!cond) throw new Error(`ASSERTION FAILED: ${msg}`);
}

async function loadSample(fileName) {
  await evalJs(`(async () => {
    const res = await fetch('/samples/${fileName}');
    if (!res.ok) throw new Error('SAMPLE_FETCH_FAILED_' + res.status);
    const buf = await res.arrayBuffer();
    const dt = new DataTransfer();
    dt.items.add(new File([buf], '${fileName}'));
    document.querySelector('.op-office-root')?.dispatchEvent(new DragEvent('drop', { dataTransfer: dt, bubbles: true, cancelable: true }));
  })()`);
  for (let i = 0; i < 40; i++) {
    const ready = await evalJs(`Boolean(document.querySelector('.op-shell-excel .op-ribbon-excel') && document.querySelector('op-excel-grid canvas'))`);
    if (ready) break;
    await sleep(250);
  }
  await sleep(400);
}

try {
  await cdp('Page.enable');
  await cdp('Runtime.enable');
  await cdp('DOM.enable');
  await cdp('Browser.setDownloadBehavior', { behavior: 'allow', downloadPath });

  await cdp('Emulation.setDeviceMetricsOverride', {
    width: 1440, height: 900, deviceScaleFactor: 1, mobile: false,
  });

  await cdp('Page.navigate', { url });
  await sleep(1400);
  await loadSample('sample.xlsx');

  const initial = await evalJs(`(() => {
    const root = document.querySelector('.op-shell-excel');
    const title = root?.querySelector('.op-titlebar')?.getBoundingClientRect();
    const tabstrip = root?.querySelector('.op-tabstrip')?.getBoundingClientRect();
    const ribbon = root?.querySelector('.op-ribbon-excel')?.getBoundingClientRect();
    const formulaBar = root?.querySelector('.op-formula-bar')?.getBoundingClientRect();
    const sheetBar = root?.querySelector('.op-sheet-bar')?.getBoundingClientRect();
    const status = root?.querySelector('.op-statusbar')?.getBoundingClientRect();
    const tabs = [...root.querySelectorAll('.op-tab')].map(el => el.textContent.trim());
    const bodyText = document.body.innerText;
    const rawKeys = bodyText.match(/office\\.[a-zA-Z0-9_.]+/g) || [];
    const svgs = root?.querySelectorAll('.op-ribbon-excel svg').length ?? 0;
    const ribbonStyle = ribbon ? getComputedStyle(root.querySelector('.op-ribbon-excel')) : null;
    const shareBg = getComputedStyle(root.querySelector('.op-share-primary')).backgroundColor;
    const isClassic = !root.querySelector('.op-ribbon-excel').classList.contains('op-ribbon-single');
    return {
      hasRoot: Boolean(root),
      hasExcelIcon: Boolean(root?.querySelector('.op-excel-app-icon svg')),
      titleH: Math.round(title?.height ?? 0),
      tabH: Math.round(tabstrip?.height ?? 0),
      ribbonH: Math.round(ribbon?.height ?? 0),
      ribbonRadius: ribbonStyle?.borderRadius,
      formulaH: Math.round(formulaBar?.height ?? 0),
      sheetBarH: Math.round(sheetBar?.height ?? 0),
      statusH: Math.round(status?.height ?? 0),
      tabCount: tabs.length,
      tabs,
      svgs,
      shareBg,
      isClassic,
      rawKeys,
      overflowX: document.documentElement.scrollWidth - window.innerWidth,
    };
  })()`);

  console.log('INITIAL_EXCEL:', JSON.stringify(initial));
  assert(initial.hasRoot, 'Expected .op-shell-excel root');
  assert(initial.hasExcelIcon, 'Expected green Excel SVG app icon');
  assert(initial.titleH === 48, `Expected titleH 48, got ${initial.titleH}`);
  assert(initial.tabH === 31, `Expected tabH 31, got ${initial.tabH}`);
  assert(initial.isClassic && initial.ribbonH >= 96 && initial.ribbonH <= 116, `Expected classic floating ribbon height 96-116, got ${initial.ribbonH}`);
  assert(initial.ribbonRadius === '8px', `Expected 8px floating card radius, got ${initial.ribbonRadius}`);
  assert(initial.formulaH === 32, `Expected 32px formula bar, got ${initial.formulaH}`);
  assert(initial.sheetBarH === 32, `Expected 32px sheet bar, got ${initial.sheetBarH}`);
  assert(initial.statusH >= 24 && initial.statusH <= 28, `Expected status bar height 24-28, got ${initial.statusH}`);
  assert(initial.tabCount === 8, `Expected 8 tabs, got ${initial.tabCount} (${initial.tabs.join(', ')})`);
  assert(initial.svgs >= 20, `Expected Fluent SVG icons in Home ribbon, got ${initial.svgs}`);
  assert(initial.rawKeys.length === 0, `Raw i18n keys leaked: ${initial.rawKeys.join(', ')}`);
  assert(initial.overflowX <= 0, `Horizontal overflow on desktop: ${initial.overflowX}`);
  await shot('excel-365-home-desktop.png');

  // 2. Test Ribbon Single-Line switch + URL sync
  await evalJs(`document.querySelector('.op-ribbon-display-btn')?.click()`);
  await sleep(200);
  await evalJs(`document.querySelector('.op-popover button')?.click()`); // single line is 1st option
  await sleep(300);
  const singleCheck = await evalJs(`(() => {
    const r = document.querySelector('.op-ribbon-excel');
    return { isSingle: r?.classList.contains('op-ribbon-single'), h: Math.round(r?.getBoundingClientRect().height ?? 0), url: location.search };
  })()`);
  console.log('SINGLE_RIBBON:', JSON.stringify(singleCheck));
  assert(singleCheck.isSingle && singleCheck.h === 44, `Expected 44px single-line ribbon, got ${singleCheck.h}`);
  assert(singleCheck.url.includes('ribbon=single'), `Expected ribbon=single in URL, got ${singleCheck.url}`);
  await shot('excel-365-single-line.png');

  // Restore classic ribbon for rest of tests
  await evalJs(`document.querySelector('.op-ribbon-display-btn')?.click()`);
  await sleep(150);
  await evalJs(`document.querySelectorAll('.op-popover button')[1]?.click()`);
  await sleep(200);

  // 3. Cycle through all 8 tabs & check raw keys
  for (let i = 1; i < initial.tabCount; i++) {
    await evalJs(`document.querySelectorAll('.op-tab')[${i}]?.click()`);
    await sleep(120);
    const leaked = await evalJs(`document.body.innerText.match(/office\\.[a-zA-Z0-9_.]+/g) || []`);
    assert(leaked.length === 0, `Raw keys on tab ${i}: ${leaked.join(', ')}`);
  }
  await evalJs(`document.querySelectorAll('.op-tab')[0]?.click()`);
  await sleep(200);

  // 4. Multi-cell Name Box selection, Formula Bar commit, Bold, Undo/Redo
  await evalJs(`(() => {
    const nb = document.querySelector('.op-name-box');
    nb.value = 'B2:C3';
    nb.dispatchEvent(new KeyboardEvent('keydown', { key: 'Enter', bubbles: true }));
  })()`);
  await sleep(150);
  await evalJs(`document.querySelector('[data-id="excelBold"]')?.click()`);
  await sleep(150);
  const boldState = await evalJs(`document.querySelector('[data-id="excelBold"]')?.getAttribute('aria-pressed')`);
  assert(boldState === 'true', 'Expected B2:C3 bold toggled true');
  const aggregates = await evalJs(`document.querySelector('.op-excel-aggregates')?.textContent?.trim() ?? ''`);
  console.log('SELECTION_AGGREGATES:', aggregates);
  // Undo
  await evalJs(`document.querySelector('[data-id="excelUndo"]')?.click()`);
  await sleep(150);
  const afterUndo = await evalJs(`document.querySelector('[data-id="excelBold"]')?.getAttribute('aria-pressed')`);
  assert(afterUndo === 'false', 'Expected undo to revert bold state');
  await evalJs(`document.querySelector('[data-id="excelRedo"]')?.click()`);
  await sleep(150);
  // Write formula via Formula Bar
  await evalJs(`(() => {
    const nb = document.querySelector('.op-name-box');
    nb.value = 'E2';
    nb.dispatchEvent(new KeyboardEvent('keydown', { key: 'Enter', bubbles: true }));
  })()`);
  await sleep(120);
  await evalJs(`(() => {
    const fi = document.querySelector('.op-formula-input');
    fi.value = '=SUM(B2:B3)';
    fi.dispatchEvent(new Event('input', { bubbles: true }));
    fi.dispatchEvent(new KeyboardEvent('keydown', { key: 'Enter', bubbles: true }));
  })()`);
  await sleep(200);

  // 5. Open Format Cells right docked pane & verify mutually exclusive docking
  await evalJs(`document.querySelector('[data-id="excelFormat"]')?.click()`);
  await sleep(250);
  const paneLayout = await evalJs(`(() => {
    const gridW = document.querySelector('.op-excel-grid-wrap')?.getBoundingClientRect().width ?? 0;
    const pane = document.querySelector('.op-excel-panes > div')?.getBoundingClientRect();
    return { gridW: Math.round(gridW), paneW: Math.round(pane?.width ?? 0), paneH: Math.round(pane?.height ?? 0), search: location.search };
  })()`);
  console.log('DOCKED_PANE:', JSON.stringify(paneLayout));
  assert(paneLayout.paneW === 320, `Expected 320px docked right pane, got ${paneLayout.paneW}`);
  assert(paneLayout.gridW > 900, `Expected grid side-by-side >900px, got ${paneLayout.gridW}`);
  assert(paneLayout.search.includes('drawer=excelFormat'), `Expected ?drawer=excelFormat in URL`);
  await shot('excel-365-format-pane.png');

  // 6. Workbook Statistics & Insert Chart panes (mutually exclusive)
  await evalJs(`document.querySelector('.op-excel-stats-btn')?.click()`);
  await sleep(200);
  const statsCheck = await evalJs(`(() => ({ panes: document.querySelectorAll('.op-excel-panes > div').length, statsText: document.querySelector('.op-excel-stats-dl')?.textContent?.trim() ?? '' }))()`);
  assert(statsCheck.panes === 1 && statsCheck.statsText.length > 5, 'Expected single Workbook Statistics pane');
  await evalJs(`document.querySelectorAll('.op-tab')[1]?.click()`);
  await sleep(150);
  await evalJs(`document.querySelectorAll('.op-rb-group[data-group="illustrations"] .op-rb')[0]?.click()`);
  await sleep(250);
  const chartPaneCount = await evalJs(`document.querySelectorAll('.op-excel-panes > div').length`);
  assert(chartPaneCount === 1, `Expected Chart pane to close Stats pane, got ${chartPaneCount}`);
  await shot('excel-365-chart-pane.png');
  // Close chart pane
  await evalJs(`document.querySelector('.op-excel-panes .op-chart-head button:last-child')?.click()`);
  await sleep(150);
  await evalJs(`document.querySelectorAll('.op-tab')[0]?.click()`);
  await sleep(150);

  // 7. Sheet Tabs CRUD (Add Sheet, Rename inline, All Sheets popover, Sheet Tab context menu)
  await evalJs(`document.querySelector('.op-sheet-add-btn')?.click()`);
  await sleep(200);
  const sheetCountAfterAdd = await evalJs(`document.querySelectorAll('.op-sheet-tab').length`);
  assert(sheetCountAfterAdd >= 2, `Expected new sheet added, got ${sheetCountAfterAdd}`);
  await evalJs(`(() => {
    const active = document.querySelector('.op-sheet-tab.op-sheet-active');
    active.dispatchEvent(new MouseEvent('dblclick', { bubbles: true }));
  })()`);
  await sleep(150);
  await evalJs(`(() => {
    const inp = document.querySelector('.op-sheet-rename-input');
    if (inp) {
      inp.value = 'BaoCaoQ4';
      inp.dispatchEvent(new Event('input', { bubbles: true }));
      inp.dispatchEvent(new KeyboardEvent('keydown', { key: 'Enter', bubbles: true }));
    }
  })()`);
  await sleep(200);
  const renamedName = await evalJs(`document.querySelector('.op-sheet-tab.op-sheet-active')?.textContent?.trim()`);
  console.log('RENAMED_SHEET:', renamedName);
  assert(renamedName === 'BaoCaoQ4', `Expected sheet renamed to BaoCaoQ4, got ${renamedName}`);
  const sheetUrl = await evalJs(`location.search`);
  console.log('SHEET_URL:', sheetUrl, 'sheetCountAfterAdd:', sheetCountAfterAdd);
  assert(sheetUrl.includes(`sheet=${sheetCountAfterAdd}`), `Expected ?sheet=${sheetCountAfterAdd} in URL, got ${sheetUrl}`);
  await evalJs(`document.querySelectorAll('.op-sheet-tab')[0]?.click()`);
  await sleep(200);

  // 8. Dark Mode parity check
  await evalJs(`document.querySelector('.op-status-bg-toggle')?.click()`);
  await sleep(300);
  const darkCheck = await evalJs(`({ darkClass: document.querySelector('.op-shell-excel')?.classList.contains('op-shell-dark'), url: location.search })`);
  assert(darkCheck.darkClass && darkCheck.url.includes('dark=1'), 'Expected dark mode class & ?dark=1');
  await shot('excel-365-dark.png');
  // Toggle back to light for File & Context menu shots
  await evalJs(`document.querySelector('.op-status-bg-toggle')?.click()`);
  await sleep(250);

  // 9. File compact dropdown & Export submenu + Cell Context Menu
  await evalJs(`document.querySelector('.op-file-tab')?.click()`);
  await sleep(200);
  await evalJs(`(() => {
    const rows = [...document.querySelectorAll('.op-word-file-dropdown > .op-menu-row-wrap > .op-file-drop-item')];
    rows[3]?.click(); // export submenu row (new, open, copy, export)
  })()`);
  await sleep(200);
  const fileMenuVisible = await evalJs(`Boolean(document.querySelector('.op-word-file-dropdown') && document.querySelector('.op-word-file-flyout'))`);
  assert(fileMenuVisible, 'Expected compact File dropdown & Export flyout on Excel');
  await shot('excel-365-file-menu.png');
  await evalJs(`document.querySelector('.op-file-tab')?.click()`);
  await sleep(150);

  // Context menu on grid cell
  await evalJs(`(() => {
    const scroller = document.querySelector('.op-xl-scroller');
    const r = scroller.getBoundingClientRect();
    scroller.dispatchEvent(new MouseEvent('contextmenu', { bubbles: true, clientX: r.left + 120, clientY: r.top + 60 }));
  })()`);
  await sleep(200);
  const ctxCount = await evalJs(`document.querySelectorAll('.op-excel-ctx button').length`);
  assert(ctxCount >= 10, `Expected enriched Excel context menu with Cut/Copy/Paste/..., got ${ctxCount}`);
  await shot('excel-365-context-menu.png');
  await evalJs(`document.dispatchEvent(new KeyboardEvent('keydown', { key: 'Escape', bubbles: true }))`);
  await sleep(150);

  // 10. Mobile 390x844 Emulation check
  await cdp('Emulation.setDeviceMetricsOverride', {
    width: 390, height: 844, deviceScaleFactor: 2, mobile: true,
  });
  await sleep(400);
  const mobileCheck = await evalJs(`(() => {
    const overflow = document.documentElement.scrollWidth - window.innerWidth;
    const touchBtns = [...document.querySelectorAll('.op-mobile-quick-actions button, .op-tab, .op-file-tab, .op-sheet-tab, .op-sheet-add-btn')].filter(el => el.offsetParent !== null);
    const minH = Math.min(...touchBtns.map(el => el.getBoundingClientRect().height));
    return { overflow, count: touchBtns.length, minH: Math.round(minH) };
  })()`);
  console.log('MOBILE_EXCEL:', JSON.stringify(mobileCheck));
  assert(mobileCheck.overflow <= 0, `Mobile horizontal overflow: ${mobileCheck.overflow}`);
  assert(mobileCheck.minH >= 40, `Expected mobile touch targets >= 40px, got ${mobileCheck.minH}`);
  await shot('excel-365-mobile.png');

  // 11. Load sample-cf-dv.xlsx at desktop to verify second workbook renders cleanly
  await cdp('Emulation.setDeviceMetricsOverride', {
    width: 1440, height: 900, deviceScaleFactor: 1, mobile: false,
  });
  await cdp('Page.navigate', { url });
  await sleep(1200);
  await loadSample('sample-cf-dv.xlsx');
  const cfDvReady = await evalJs(`Boolean(document.querySelector('.op-shell-excel op-excel-grid canvas'))`);
  assert(cfDvReady, 'Expected sample-cf-dv.xlsx to render');
  await shot('excel-365-cf-dv.png');

  assert(consoleErrors.length === 0, `Console errors observed: ${consoleErrors.join(' | ')}`);
  assert(pageErrors.length === 0, `Page exceptions observed: ${pageErrors.join(' | ')}`);
  console.log('ALL_EXCEL_PARITY_ASSERTIONS_PASSED');
} finally {
  ws.close();
  child.kill();
  server.close();
}
