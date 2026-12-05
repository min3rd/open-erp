import http from 'node:http';
import fs from 'node:fs';
import path from 'node:path';
import { spawn } from 'node:child_process';
import { fileURLToPath } from 'node:url';

const __dirname = path.dirname(fileURLToPath(import.meta.url));
const repoRoot = path.resolve(__dirname, '../../../..');
const resourcesDir = path.join(repoRoot, 'plugins/office-webapp/src/main/resources/META-INF/resources');
const evidenceDir = path.join(repoRoot, 'docs/sprints/sprint_12_office_webapp/08_testing/evidence');
const downloadPath = path.join(repoRoot, 'plugins/office-webapp/web/.tmp/e2e-downloads-authoring');
fs.mkdirSync(evidenceDir, { recursive: true });
fs.rmSync(downloadPath, { recursive: true, force: true });
fs.mkdirSync(downloadPath, { recursive: true });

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
  '.docx': 'application/vnd.openxmlformats-officedocument.wordprocessingml.document',
};

const server = http.createServer((req, res) => {
  const reqPath = (req.url || '/').split('?')[0];
  let filePath;
  if (reqPath.startsWith('/samples/')) {
    filePath = path.join(repoRoot, 'plugins/office-webapp/web/samples', reqPath.slice('/samples/'.length));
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
const url = `http://127.0.0.1:${port}/index.html?embedded=1`;

const userDataDir = path.join(repoRoot, 'plugins/office-webapp/web/.tmp/edge-qa-excel-authoring');
fs.rmSync(userDataDir, { recursive: true, force: true });
fs.mkdirSync(userDataDir, { recursive: true });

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
  const timeout = setTimeout(() => reject(new Error('CDP DevTools URL timeout')), 15000);
  const onData = (buf) => {
    const text = buf.toString();
    const m = text.match(/DevTools listening on (ws:\/\/[^\s]+)/);
    if (m) {
      clearTimeout(timeout);
      resolve(m[1]);
    }
  };
  child.stderr.on('data', onData);
  child.stdout.on('data', onData);
});

const browserWs = new WebSocket(wsUrl);
await new Promise((res, rej) => {
  browserWs.addEventListener('open', res, { once: true });
  browserWs.addEventListener('error', rej, { once: true });
});

let msgId = 0;
const pending = new Map();
function sendRaw(ws, method, params = {}) {
  const id = ++msgId;
  return new Promise((resolve, reject) => {
    pending.set(id, { resolve, reject });
    ws.send(JSON.stringify({ id, method, params }));
  });
}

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
await new Promise((res, rej) => {
  ws.addEventListener('open', res, { once: true });
  ws.addEventListener('error', rej, { once: true });
});

const consoleErrors = [];
const pageErrors = [];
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
    void sendRaw(ws, 'Page.handleJavaScriptDialog', { accept: true }).catch(() => {});
  }
});

function cdp(method, params = {}) { return sendRaw(ws, method, params); }
async function evalJs(expression) {
  const r = await cdp('Runtime.evaluate', { expression, awaitPromise: true, returnByValue: true });
  if (r.exceptionDetails) {
    throw new Error(`JS Exception: ${r.exceptionDetails.text} ${r.exceptionDetails.exception?.description || ''}`);
  }
  return r.result?.value;
}
function sleep(ms) { return new Promise((r) => setTimeout(r, ms)); }
function assert(cond, msg) { if (!cond) throw new Error(`Assertion failed: ${msg}`); }

async function loadSample(sampleName) {
  await evalJs(`(async () => {
    const resp = await fetch('/samples/${sampleName}');
    if (!resp.ok) throw new Error('Sample HTTP ' + resp.status);
    const buf = await resp.arrayBuffer();
    const file = new File([buf], '${sampleName}', { type: 'application/vnd.openxmlformats-officedocument.spreadsheetml.sheet' });
    const dt = new DataTransfer();
    dt.items.add(file);
    const dropHost = document.querySelector('.op-office-root') || document.body;
    dropHost.dispatchEvent(new DragEvent('drop', { bubbles: true, cancelable: true, dataTransfer: dt }));
  })()`);
  let ready = false;
  for (let i = 0; i < 40; i++) {
    await sleep(200);
    ready = await evalJs(`Boolean(document.querySelector('.op-shell-excel .op-ribbon-excel') && document.querySelector('.op-shell-excel op-excel-grid canvas'))`);
    if (ready) break;
  }
  assert(ready, `Expected ${sampleName} to load Excel shell & canvas`);
  await sleep(500);
}

async function shot(name) {
  const { data } = await cdp('Page.captureScreenshot', { format: 'png' });
  fs.writeFileSync(path.join(evidenceDir, name), Buffer.from(data, 'base64'));
}

async function goToRef(ref) {
  await evalJs(`(() => {
    const nb = document.querySelector('.op-name-box');
    nb.value = ${JSON.stringify(ref)};
    nb.dispatchEvent(new KeyboardEvent('keydown', { key: 'Enter', bubbles: true }));
  })()`);
  await sleep(100);
}

async function getFormulaBarValue() {
  return await evalJs(`(document.querySelector('.op-formula-textarea') || document.querySelector('.op-formula-input'))?.value ?? ''`);
}

async function getNameBoxValue() {
  return await evalJs(`document.querySelector('.op-name-box')?.value?.trim() ?? ''`);
}

async function setFormulaBar(val, commitKey = 'Enter') {
  await evalJs(`(() => {
    const el = document.querySelector('.op-formula-textarea') || document.querySelector('.op-formula-input');
    el.focus();
    el.value = ${JSON.stringify(val)};
    el.dispatchEvent(new Event('input', { bubbles: true }));
    if (${JSON.stringify(commitKey)}) {
      el.dispatchEvent(new KeyboardEvent('keydown', { key: ${JSON.stringify(commitKey)}, bubbles: true }));
    }
  })()`);
  await sleep(140);
}

async function clickCellCoords(row, col) {
  const pt = await evalJs(`(() => {
    const scroller = document.querySelector('.op-xl-scroller');
    const r = scroller.getBoundingClientRect();
    return { x: r.left + (${col} - 0.5) * 84, y: r.top + (${row} - 0.5) * 21 };
  })()`);
  await cdp('Input.dispatchMouseEvent', { type: 'mousePressed', x: pt.x, y: pt.y, button: 'left', clickCount: 1 });
  await cdp('Input.dispatchMouseEvent', { type: 'mouseReleased', x: pt.x, y: pt.y, button: 'left', clickCount: 1 });
  await sleep(120);
}

async function dblClickCellCoords(row, col) {
  const pt = await evalJs(`(() => {
    const scroller = document.querySelector('.op-xl-scroller');
    const r = scroller.getBoundingClientRect();
    return { x: r.left + (${col} - 0.5) * 84, y: r.top + (${row} - 0.5) * 21 };
  })()`);
  await cdp('Input.dispatchMouseEvent', { type: 'mousePressed', x: pt.x, y: pt.y, button: 'left', clickCount: 1 });
  await cdp('Input.dispatchMouseEvent', { type: 'mouseReleased', x: pt.x, y: pt.y, button: 'left', clickCount: 1 });
  await cdp('Input.dispatchMouseEvent', { type: 'mousePressed', x: pt.x, y: pt.y, button: 'left', clickCount: 2 });
  await cdp('Input.dispatchMouseEvent', { type: 'mouseReleased', x: pt.x, y: pt.y, button: 'left', clickCount: 2 });
  await sleep(150);
}

async function pressKey(key, code, windowsVirtualKeyCode, modifiers = 0) {
  await cdp('Input.dispatchKeyEvent', { type: 'keyDown', key, code, windowsVirtualKeyCode, modifiers });
  await cdp('Input.dispatchKeyEvent', { type: 'keyUp', key, code, windowsVirtualKeyCode, modifiers });
  await sleep(80);
}

try {
  await cdp('Page.enable');
  await cdp('Runtime.enable');
  await cdp('DOM.enable');
  await cdp('Browser.setDownloadBehavior', { behavior: 'allow', downloadPath });
  await cdp('Emulation.setDeviceMetricsOverride', { width: 1440, height: 900, deviceScaleFactor: 1, mobile: false });

  await cdp('Page.navigate', { url });
  await sleep(1400);
  await loadSample('sample.xlsx');

  const firstSheetTitle = await evalJs(`document.querySelector('.op-sheet-tab.op-sheet-active')?.textContent?.trim() ?? ''`);
  console.log('FIRST_SHEET:', firstSheetTitle);

  // Add a fresh clean sheet (uniform 84x21 geometry, zero scroll) to test authoring, smart input, formulas, spill & fill handle cleanly
  await evalJs(`document.querySelector('.op-sheet-add-btn')?.click()`);
  await sleep(250);
  const sheetCount = await evalJs(`document.querySelectorAll('.op-sheet-tab').length`);
  assert(sheetCount >= 2, `Expected new sheet added, got ${sheetCount}`);

  // Excel range shortcuts: Ctrl+Space selects the column, Shift+Space the row.
  await clickCellCoords(2, 2);
  await pressKey(' ', 'Space', 32, 2);
  const columnRange = await getNameBoxValue();
  await clickCellCoords(2, 2);
  await pressKey(' ', 'Space', 32, 8);
  const rowRange = await getNameBoxValue();
  console.log('RANGE_SHORTCUTS:', JSON.stringify({ columnRange, rowRange }));
  assert(/^B1:B\d+$/.test(columnRange), `Ctrl+Space should select column B, got '${columnRange}'`);
  assert(/^A2:[A-Z]+2$/.test(rowRange), `Shift+Space should select row 2, got '${rowRange}'`);

  // Drag-move: select A1:B2 and drag its border 3x3 cells to D4:E5.
  await goToRef('A1'); await setFormulaBar('11');
  await goToRef('B1'); await setFormulaBar('22');
  await goToRef('A2'); await setFormulaBar('33');
  await goToRef('B2'); await setFormulaBar('44');
  await goToRef('A1:B2');
  const moveStart = await evalJs(`(() => {
    const s = document.querySelector('.op-xl-scroller').getBoundingClientRect();
    return { x: s.left + 2 * 84 - 2, y: s.top + 21 };
  })()`);
  const moveEnd = await evalJs(`(() => {
    const s = document.querySelector('.op-xl-scroller').getBoundingClientRect();
    return { x: s.left + (5 - 0.5) * 84, y: s.top + (5 - 0.5) * 21 };
  })()`);
  await cdp('Input.dispatchMouseEvent', { type: 'mouseMoved', x: moveStart.x, y: moveStart.y });
  await cdp('Input.dispatchMouseEvent', { type: 'mousePressed', x: moveStart.x, y: moveStart.y, button: 'left', clickCount: 1 });
  for (let step = 1; step <= 10; step += 1) {
    await cdp('Input.dispatchMouseEvent', {
      type: 'mouseMoved',
      x: moveStart.x + ((moveEnd.x - moveStart.x) * step) / 10,
      y: moveStart.y + ((moveEnd.y - moveStart.y) * step) / 10,
      button: 'left',
      buttons: 1,
    });
    await sleep(20);
  }
  await cdp('Input.dispatchMouseEvent', { type: 'mouseReleased', x: moveEnd.x, y: moveEnd.y, button: 'left', clickCount: 1 });
  await sleep(400);
  await goToRef('D4'); const movedD4 = await getFormulaBarValue();
  await goToRef('E4'); const movedE4 = await getFormulaBarValue();
  await goToRef('D5'); const movedD5 = await getFormulaBarValue();
  await goToRef('E5'); const movedE5 = await getFormulaBarValue();
  await goToRef('A1'); const movedA1 = await getFormulaBarValue();
  console.log('DRAG_MOVE:', JSON.stringify({ movedD4, movedE4, movedD5, movedE5, movedA1 }));
  assert(movedD4 === '11' && movedE4 === '22' && movedD5 === '33' && movedE5 === '44' && movedA1 === '',
    `Drag-move failed: ${JSON.stringify({ movedD4, movedE4, movedD5, movedE5, movedA1 })}`);

  // Drag-move must follow formulas that referenced the moved cell (Excel: =D1+1).
  await goToRef('A1'); await setFormulaBar('1');
  await goToRef('B1'); await setFormulaBar('=A1*2');
  await goToRef('C1'); await setFormulaBar('=B1+1');
  await goToRef('B1');
  const formulaStart = await evalJs(`(() => { const s=document.querySelector('.op-xl-scroller').getBoundingClientRect(); return { x: s.left + 2*84 - 2, y: s.top + 10.5 }; })()`);
  const formulaEnd = await evalJs(`(() => { const s=document.querySelector('.op-xl-scroller').getBoundingClientRect(); return { x: s.left + (4-0.5)*84, y: s.top + 10.5 }; })()`);
  await cdp('Input.dispatchMouseEvent', { type: 'mouseMoved', x: formulaStart.x, y: formulaStart.y });
  await cdp('Input.dispatchMouseEvent', { type: 'mousePressed', x: formulaStart.x, y: formulaStart.y, button: 'left', clickCount: 1 });
  for (let step = 1; step <= 8; step += 1) {
    await cdp('Input.dispatchMouseEvent', { type: 'mouseMoved', x: formulaStart.x + ((formulaEnd.x - formulaStart.x) * step) / 8, y: formulaStart.y, button: 'left', buttons: 1 });
    await sleep(20);
  }
  await cdp('Input.dispatchMouseEvent', { type: 'mouseReleased', x: formulaEnd.x, y: formulaEnd.y, button: 'left', clickCount: 1 });
  await sleep(400);
  await goToRef('D1'); const movedFormula = await getFormulaBarValue();
  await goToRef('C1'); const followedFormula = await getFormulaBarValue();
  console.log('DRAG_MOVE_FORMULA:', JSON.stringify({ movedFormula, followedFormula }));
  assert(movedFormula === '=A1*2' && followedFormula === '=D1+1',
    `Drag-move formula refs failed: ${JSON.stringify({ movedFormula, followedFormula })}`);
  for (const ref of ['A1', 'B1', 'C1', 'D1']) { await goToRef(ref); await setFormulaBar(''); }

  // ==========================================================
  // TEST 1: Smart Input Parser + Vietnamese IME/Text + Shortcuts
  // ==========================================================
  // 1a. Inline editor with Vietnamese text on A1
  await dblClickCellCoords(1, 1);
  const hasEditor = await evalJs(`Boolean(document.querySelector('.op-xl-editor-layer.op-xl-editor-open .op-xl-editor'))`);
  assert(hasEditor, 'Expected inline .op-xl-editor on double click');
  await cdp('Input.insertText', { text: 'Ghi chú Đạt' });
  await pressKey('Enter', 'Enter', 13);
  await goToRef('A1');
  const a1Val = await getFormulaBarValue();
  assert(a1Val === 'Ghi chú Đạt', `Expected A1 = 'Ghi chú Đạt', got '${a1Val}'`);

  // 1b. Percentage '15%' -> stored/numeric 0.15 or normalized numeric, check aggregates when paired
  await goToRef('A2');
  await setFormulaBar('15%');
  await goToRef('A3');
  await setFormulaBar('25%');
  await goToRef('A4');
  await setFormulaBar('=SUM(A2:A3)');
  await goToRef('A4');
  await setFormulaBar('=A2+A3'); // test numeric evaluation
  await goToRef('A2:A3');
  const pctAgg = await evalJs(`document.querySelector('.op-excel-aggregates')?.textContent?.trim() ?? ''`);
  console.log('PCT_AGG:', pctAgg);
  assert(pctAgg.includes('0.4') || pctAgg.includes('0,4'), `Expected percentage sum 0.4 in aggregates, got '${pctAgg}'`);

  // 1c. Currency '$1,200.50', Date '2026-12-01', Leading-zero literal "'00123", Boolean 'true'
  await goToRef('B1');
  await setFormulaBar('$1,200.50');
  await goToRef('B2');
  await setFormulaBar('2026-12-01');
  await goToRef('B3');
  await setFormulaBar("'00123");
  await goToRef('B4');
  await setFormulaBar('true');

  // Verify stored values via formula references on C1:C4
  await goToRef('C1');
  await setFormulaBar('=B1*2');
  await goToRef('C2');
  await setFormulaBar('=YEAR(B2)');
  await goToRef('C3');
  await setFormulaBar('=B3');
  await goToRef('C4');
  await setFormulaBar('=IF(B4,1,0)');

  await goToRef('C1');
  await evalJs(`document.querySelector('.op-name-box').value='C1';`);
  // Check computed values via aggregates on individual formula cells or SUM
  await goToRef('C5');
  await setFormulaBar('=C1+C2+C4'); // 2401 + 2026 + 1 = 4428
  await goToRef('C5:C5');
  // Put C5 next to 0 so aggregate Sum computes numeric value of C5!
  await goToRef('D5');
  await setFormulaBar('0');
  await goToRef('C5:D5');
  const smartAgg = await evalJs(`document.querySelector('.op-excel-aggregates')?.textContent?.trim() ?? ''`);
  console.log('SMART_INPUT_AGG:', smartAgg);
  assert(smartAgg.includes('4428') || smartAgg.includes('4,428'), `Expected 4428 from currency+date+bool formulas, got '${smartAgg}'`);

  // Check B3 kept leading zeros ('00123')
  await goToRef('B3');
  const b3Raw = await getFormulaBarValue();
  assert(b3Raw === '00123', `Expected leading zero string '00123', got '${b3Raw}'`);

  // 1d. Ctrl+Enter multi-cell fill across D1:D3
  await goToRef('D1:D3');
  await clickCellCoords(1, 4); // focus grid on D1, then reselect D1:D3 via Name Box + Ctrl+Enter in formula bar or inline
  await goToRef('D1:D3');
  await evalJs(`(() => {
    const inp = document.querySelector('.op-formula-input');
    inp.focus();
    inp.value = '100';
    inp.dispatchEvent(new Event('input', { bubbles: true }));
    inp.dispatchEvent(new KeyboardEvent('keydown', { key: 'Enter', ctrlKey: true, bubbles: true }));
  })()`);
  await sleep(160);
  await goToRef('D1:D3');
  const multiFillAgg = await evalJs(`document.querySelector('.op-excel-aggregates')?.textContent?.trim() ?? ''`);
  console.log('CTRL_ENTER_AGG:', multiFillAgg);
  assert(multiFillAgg.includes('300'), `Expected Ctrl+Enter D1:D3=100 -> Sum 300, got '${multiFillAgg}'`);

  // ==========================================================
  // TEST 2: Formula UX (Autocomplete, Param Hint, Point Mode, F4, Dynamic Spill, fx Picker, Trace)
  // ==========================================================
  // 2a. Formula Autocomplete & Argument Signature Hint
  await goToRef('E1');
  await evalJs(`(() => {
    const inp = document.querySelector('.op-formula-input');
    inp.focus();
    inp.value = '=SU';
    inp.setSelectionRange(3, 3);
    inp.dispatchEvent(new Event('input', { bubbles: true }));
  })()`);
  await sleep(150);
  const acInfo = await evalJs(`(() => ({
    acOpen: Boolean(document.querySelector('.op-formula-ac')),
    items: [...document.querySelectorAll('.op-formula-ac-item')].map(el => el.querySelector('.op-formula-ac-name')?.textContent?.trim() || el.textContent.trim()).slice(0, 6),
  }))()`);
  console.log('AUTOCOMPLETE:', JSON.stringify(acInfo));
  assert(acInfo.acOpen && acInfo.items.some((t) => t === 'SUM' || t.includes('SUM(')), `Expected SUM in autocomplete, got ${JSON.stringify(acInfo)}`);

  // Click SUM item in autocomplete -> check parameter hint renders!
  await evalJs(`(() => {
    const items = [...document.querySelectorAll('.op-formula-ac-item')];
    const sumBtn = items.find(el => (el.querySelector('.op-formula-ac-name')?.textContent?.trim() === 'SUM') || el.textContent.includes('SUM(')) || items[0];
    sumBtn.click();
  })()`);
  await sleep(150);
  const hintInfo = await evalJs(`(() => ({
    val: document.querySelector('.op-formula-input')?.value ?? '',
    hintOpen: Boolean(document.querySelector('.op-formula-hint')),
    activeParam: document.querySelector('.op-formula-param-active')?.textContent?.trim() ?? '',
  }))()`);
  console.log('PARAM_HINT:', JSON.stringify(hintInfo));
  assert(hintInfo.val.startsWith('=SUM(') && hintInfo.hintOpen, `Expected =SUM( & param hint, got ${JSON.stringify(hintInfo)}`);

  // 2b. Point-and-Click inside grid while editing '=SUM(' -> inserts 'D1' -> press F4 -> cycles to '$D$1' -> type ') ' & Enter
  await clickCellCoords(1, 4); // D1
  await sleep(120);
  const afterPoint = await getFormulaBarValue();
  console.log('AFTER_POINT:', afterPoint);
  assert(afterPoint.includes('D1'), `Expected Point Mode click to insert D1, got '${afterPoint}'`);

  // Press F4 inside formula bar to cycle $D$1
  await evalJs(`(() => {
    const inp = document.querySelector('.op-formula-input');
    inp.focus();
    inp.setSelectionRange(inp.value.length, inp.value.length);
    inp.dispatchEvent(new KeyboardEvent('keydown', { key: 'F4', bubbles: true }));
  })()`);
  await sleep(120);
  const afterF4 = await getFormulaBarValue();
  console.log('AFTER_F4:', afterF4);
  assert(afterF4.includes('$D$1'), `Expected F4 to toggle $D$1, got '${afterF4}'`);

  await setFormulaBar(afterF4.replace('$D$1', 'D1:D3') + ')');

  // 2c. Dynamic Array Spill =SEQUENCE(3,1,10,5) in F1 & =SUM(F1#) in G1, plus #SPILL! on F5
  await goToRef('F1');
  await setFormulaBar('=SEQUENCE(3,1,10,5)');
  await goToRef('F1:F3');
  const spillAgg = await evalJs(`document.querySelector('.op-excel-aggregates')?.textContent?.trim() ?? ''`);
  console.log('SPILL_F1_F3_AGG:', spillAgg);
  assert(spillAgg.includes('45'), `Expected spilled F1:F3 (10,15,20) sum 45, got '${spillAgg}'`);

  await goToRef('G1');
  await setFormulaBar('=SUM(F1#)');
  await goToRef('G2');
  await setFormulaBar('0');
  await goToRef('G1:G2');
  const spillRefAgg = await evalJs(`document.querySelector('.op-excel-aggregates')?.textContent?.trim() ?? ''`);
  console.log('SPILL_HASH_REF_AGG:', spillRefAgg);
  assert(spillRefAgg.includes('45'), `Expected SUM(F1#) = 45, got '${spillRefAgg}'`);

  // Test #SPILL! obstruction when target cell F6 contains a blocker
  await goToRef('F6');
  await setFormulaBar('BLOCK');
  await goToRef('F5');
  await setFormulaBar('=SEQUENCE(3,1,1,1)');
  await goToRef('G5');
  await setFormulaBar('=ISERR(F5)');
  await goToRef('G6');
  await setFormulaBar('=IF(ISERROR(F5),1,0)');
  await goToRef('G6:G7'); // G7 blank -> sum must be 1 confirming F5 evaluated to an error (#SPILL!)
  await goToRef('G7');
  await setFormulaBar('0');
  await goToRef('G6:G7');
  const spillErrAgg = await evalJs(`document.querySelector('.op-excel-aggregates')?.textContent?.trim() ?? ''`);
  console.log('SPILL_OBSTRUCT_AGG:', spillErrAgg);
  assert(spillErrAgg.includes('1'), `Expected F5 #SPILL! error detected by IF(ISERROR(F5),1,0) -> Sum 1, got '${spillErrAgg}'`);

  // Cross-sheet formula referencing first sheet (`A1:A1`)
  const safeSheetRef = /^[A-Za-z0-9_]+$/.test(firstSheetTitle) ? firstSheetTitle : `'${firstSheetTitle.replace(/'/g, "''")}'`;
  await goToRef('G3');
  await setFormulaBar(`=LEN(${safeSheetRef}!A1)`);

  // 2d. Searchable 505+ Function Picker via fx button
  await evalJs(`document.querySelector('.op-formula-fx-btn')?.click()`);
  await sleep(180);
  const fnPickerCount = await evalJs(`(() => {
    const inp = document.querySelector('.op-fn-search');
    if (!inp) return -1;
    inp.value = 'XLOOKUP';
    inp.dispatchEvent(new Event('input', { bubbles: true }));
    return document.querySelectorAll('.op-fn-item').length;
  })()`);
  await sleep(150);
  const fnPickerFiltered = await evalJs(`document.querySelectorAll('.op-fn-item').length`);
  console.log('FN_PICKER_XLOOKUP_COUNT:', fnPickerFiltered);
  assert(fnPickerFiltered >= 1, `Expected searchable fx picker to find XLOOKUP, got ${fnPickerFiltered}`);
  // Close picker via Escape
  await evalJs(`document.dispatchEvent(new KeyboardEvent('keydown', { key: 'Escape', bubbles: true }))`);
  await sleep(120);

  // ==========================================================
  // TEST 3: Fill Handle Drag, Copy/Paste Formula Shift, Ctrl+D, Trace Arrows, Undo/Redo, Screenshot
  // ==========================================================
  // 3a. Fill Handle drag on H1 (=10), H2 (=20) down to H4 -> H3=30, H4=40 -> sum 100
  await goToRef('H1');
  await setFormulaBar('10');
  await goToRef('H2');
  await setFormulaBar('20');
  await goToRef('H1:H2');
  await sleep(120);
  const dragCoords = await evalJs(`(() => {
    const scroller = document.querySelector('.op-xl-scroller');
    const r = scroller.getBoundingClientRect();
    return {
      startX: r.left + 8 * 84,
      startY: r.top + 2 * 21,
      endX: r.left + 8 * 84 - 12,
      endY: r.top + 4 * 21 - 8,
    };
  })()`);
  await cdp('Input.dispatchMouseEvent', { type: 'mousePressed', x: dragCoords.startX, y: dragCoords.startY, button: 'left', clickCount: 1 });
  await sleep(40);
  await cdp('Input.dispatchMouseEvent', { type: 'mouseMoved', x: dragCoords.endX, y: dragCoords.endY, button: 'left', buttons: 1 });
  await sleep(60);
  await cdp('Input.dispatchMouseEvent', { type: 'mouseReleased', x: dragCoords.endX, y: dragCoords.endY, button: 'left', clickCount: 1 });
  await sleep(180);
  await goToRef('H1:H4');
  const fillHandleAgg = await evalJs(`document.querySelector('.op-excel-aggregates')?.textContent?.trim() ?? ''`);
  console.log('FILL_HANDLE_H1_H4_AGG:', fillHandleAgg);
  assert(fillHandleAgg.includes('100'), `Expected Fill Handle H1:H4 = 10,20,30,40 (Sum 100), got '${fillHandleAgg}'`);

  // 3b. Copy formula cell & Paste shifted formula: E5 '=H1*2', copy E5 -> paste to E6 -> becomes '=H2*2'
  await goToRef('E5');
  await setFormulaBar('=H1*2');
  await goToRef('E5');
  await clickCellCoords(5, 5); // ensure grid focused at E5
  await pressKey('c', 'KeyC', 67, 2); // Ctrl+C
  await clickCellCoords(6, 5); // E6
  await pressKey('v', 'KeyV', 86, 2); // Ctrl+V
  await sleep(160);
  await goToRef('E6');
  const pastedFormula = await getFormulaBarValue();
  console.log('PASTED_FORMULA_E6:', pastedFormula);
  assert(pastedFormula === '=H2*2', `Expected relative shifted formula '=H2*2', got '${pastedFormula}'`);

  // 3c. Ctrl+D Fill Down on E7
  await clickCellCoords(7, 5); // E7
  await pressKey('d', 'KeyD', 68, 2); // Ctrl+D
  await sleep(140);
  await goToRef('E7');
  const ctrlDFormula = await getFormulaBarValue();
  console.log('CTRL_D_FORMULA_E7:', ctrlDFormula);
  assert(ctrlDFormula === '=H3*2', `Expected Ctrl+D to copy/shift formula '=H3*2', got '${ctrlDFormula}'`);

  // 3d. Trace Precedents & Remove Arrows on Formulas ribbon tab (tab index 3 = Công thức)
  await goToRef('C5'); // C5 = =C1+C2+C4
  await evalJs(`document.querySelectorAll('.op-tab')[3]?.click()`);
  await sleep(150);
  await evalJs(`document.querySelector('[data-id="excelTracePrecedents"]')?.click()`);
  await sleep(220);
  await shot('excel-authoring-formula.png');
  await evalJs(`document.querySelector('[data-id="excelRemoveArrows"]')?.click()`);
  await sleep(120);
  await evalJs(`document.querySelectorAll('.op-tab')[0]?.click()`);
  await sleep(150);

  // 3e. Undo / Redo check after editing A5
  await goToRef('A5');
  await setFormulaBar('TempUndoTest');
  await goToRef('A5');
  assert((await getFormulaBarValue()) === 'TempUndoTest', 'Expected TempUndoTest in A5');
  await evalJs(`document.querySelector('[data-id="excelUndo"]')?.click()`);
  await sleep(150);
  await goToRef('A5');
  assert((await getFormulaBarValue()) === '', 'Expected Undo to clear A5');
  await evalJs(`document.querySelector('[data-id="excelRedo"]')?.click()`);
  await sleep(150);
  await goToRef('A5');
  assert((await getFormulaBarValue()) === 'TempUndoTest', 'Expected Redo to restore TempUndoTest in A5');

  // 3f. Export / Save .xlsx & verify ZIP PK header + reload round-trip
  await evalJs(`document.querySelector('.op-file-tab')?.click()`);
  await sleep(180);
  await evalJs(`(() => {
    const rows = [...document.querySelectorAll('.op-word-file-dropdown > .op-menu-row-wrap > .op-file-drop-item')];
    rows[3]?.click(); // Export submenu
  })()`);
  await sleep(180);
  await evalJs(`document.querySelector('.op-word-file-flyout button')?.click()`);
  let exportedFile = null;
  for (let i = 0; i < 30; i++) {
    await sleep(200);
    const files = fs.readdirSync(downloadPath).filter((f) => f.endsWith('.xlsx'));
    if (files.length > 0) {
      exportedFile = path.join(downloadPath, files[0]);
      if (fs.statSync(exportedFile).size > 500) break;
    }
  }
  assert(exportedFile && fs.existsSync(exportedFile), 'Expected exported .xlsx file in download folder');
  const zipBytes = fs.readFileSync(exportedFile);
  assert(zipBytes[0] === 0x50 && zipBytes[1] === 0x4b, `Expected ZIP PK header in ${exportedFile}`);
  console.log('EXPORTED_XLSX:', path.basename(exportedFile), zipBytes.length, 'bytes');

  // Re-drop exported file back into app to confirm round-trip loads cleanly
  const b64 = zipBytes.toString('base64');
  await evalJs(`(() => {
    const bin = atob(${JSON.stringify(b64)});
    const bytes = new Uint8Array(bin.length);
    for (let i = 0; i < bin.length; i++) bytes[i] = bin.charCodeAt(i);
    const file = new File([bytes], 'roundtrip.xlsx', { type: 'application/vnd.openxmlformats-officedocument.spreadsheetml.sheet' });
    const dt = new DataTransfer();
    dt.items.add(file);
    (document.querySelector('.op-office-root') || document.body).dispatchEvent(new DragEvent('drop', { bubbles: true, cancelable: true, dataTransfer: dt }));
  })()`);
  await sleep(700);
  const rtReady = await evalJs(`Boolean(document.querySelector('.op-shell-excel op-excel-grid canvas'))`);
  assert(rtReady, 'Expected exported roundtrip.xlsx to re-open cleanly');

  // ==========================================================
  // TEST 4: Data Validation Creation & Dropdown UI on sample-cf-dv.xlsx
  // ==========================================================
  await cdp('Page.navigate', { url });
  await sleep(1200);
  await loadSample('sample-cf-dv.xlsx');

  // Switch to the Data tab by label (Draw tab was added, so index is not stable), open Data Validation pane, apply list rule to B2:B5
  await goToRef('B2:B5');
  await evalJs(`[...document.querySelectorAll('.op-tab')].find((tab) => (tab.textContent || '').trim() === 'Dữ liệu')?.click()`);
  await sleep(150);
  await evalJs(`document.querySelector('.op-rb-group[data-group="dataTools"] .op-rb')?.click()`);
  await sleep(200);
  const dvPanelOpen = await evalJs(`Boolean(document.querySelector('.op-pivot-panel .op-share-select'))`);
  assert(dvPanelOpen, 'Expected Data Validation pane to open from Data tab');
  await evalJs(`(() => {
    const panel = document.querySelector('.op-pivot-panel');
    const inputs = [...panel.querySelectorAll('.op-share-input')];
    const sel = panel.querySelector('.op-share-select');
    if (inputs[0]) { inputs[0].value = 'B2:B5'; inputs[0].dispatchEvent(new Event('input', { bubbles: true })); }
    if (sel) { sel.value = 'list'; sel.dispatchEvent(new Event('change', { bubbles: true })); }
    if (inputs[1]) { inputs[1].value = 'Đạt,Chưa đạt,Đang duyệt'; inputs[1].dispatchEvent(new Event('input', { bubbles: true })); }
    const btns = [...panel.querySelectorAll('.op-text-btn')];
    btns[btns.length - 1]?.click();
  })()`);
  await sleep(160);
  await evalJs(`document.querySelector('.op-pivot-panel .op-info-head .op-icon-btn')?.click()`);
  await sleep(160);

  await goToRef('B2');
  const dvFoundAt = (await evalJs(`Boolean(document.querySelector('.op-xl-dv-btn'))`)) ? 'B2' : null;
  console.log('DV_CELL_FOUND:', dvFoundAt);
  assert(Boolean(dvFoundAt), 'Expected Data Validation dropdown button (.op-xl-dv-btn) on B2');

  const dvBtnPt = await evalJs(`(() => {
    const r = document.querySelector('.op-xl-dv-btn')?.getBoundingClientRect();
    return r ? { x: r.left + r.width / 2, y: r.top + r.height / 2 } : null;
  })()`);
  assert(Boolean(dvBtnPt), 'Expected .op-xl-dv-btn bounding box');
  await cdp('Input.dispatchMouseEvent', { type: 'mousePressed', x: dvBtnPt.x, y: dvBtnPt.y, button: 'left', clickCount: 1 });
  await cdp('Input.dispatchMouseEvent', { type: 'mouseReleased', x: dvBtnPt.x, y: dvBtnPt.y, button: 'left', clickCount: 1 });
  await sleep(160);
  const dvItems = await evalJs(`[...document.querySelectorAll('.op-xl-dv-menu .op-xl-dv-item')].map(el => el.textContent.trim())`);
  console.log('DV_MENU_ITEMS:', JSON.stringify(dvItems));
  assert(dvItems.length >= 2, `Expected Data Validation dropdown options, got ${JSON.stringify(dvItems)}`);
  await shot('excel-authoring-dv.png');

  const chosenItem = dvItems[dvItems.length - 1];
  await evalJs(`(() => {
    const items = [...document.querySelectorAll('.op-xl-dv-menu .op-xl-dv-item')];
    items[items.length - 1]?.click();
  })()`);
  await sleep(160);
  await goToRef(dvFoundAt);
  const dvCommitted = await getFormulaBarValue();
  console.log('DV_COMMITTED:', dvCommitted);
  assert(dvCommitted === chosenItem, `Expected DV cell ${dvFoundAt} = '${chosenItem}', got '${dvCommitted}'`);

  assert(consoleErrors.length === 0, `Console errors observed: ${consoleErrors.join(' | ')}`);
  assert(pageErrors.length === 0, `Page exceptions observed: ${pageErrors.join(' | ')}`);
  console.log('ALL_EXCEL_AUTHORING_E2E_PASSED');
} finally {
  ws.close();
  browserWs.close();
  child.kill();
  server.close();
}
