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
const userData = path.join(process.env.TEMP ?? '.', `edge-word-table-props-${Date.now()}`);
fs.rmSync(userData, { recursive: true, force: true });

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
  '.docx': 'application/vnd.openxmlformats-officedocument.wordprocessingml.document',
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

const sleep = (ms) => new Promise((resolve) => setTimeout(resolve, ms));
const { server, url } = await startStaticServer();
const cdpPort = await getFreePort();
const child = spawn(edge, [
  '--headless=new', '--disable-gpu', '--hide-scrollbars', '--no-first-run', '--disable-extensions',
  '--no-default-browser-check', '--disable-features=msEdgeFirstRunExperience',
  `--remote-debugging-port=${cdpPort}`, `--user-data-dir=${userData}`, '--window-size=1920,1080', 'about:blank',
], { stdio: 'ignore' });

async function waitForPageTarget() {
  for (let attempt = 0; attempt < 80; attempt++) {
    try {
      const response = await fetch(`http://127.0.0.1:${cdpPort}/json/list`);
      const list = await response.json();
      const page = list.find((item) => item.type === 'page' && item.webSocketDebuggerUrl);
      if (page) return page;
    } catch { /* browser not ready */ }
    await sleep(300);
  }
  throw new Error('EDGE_CDP_NOT_READY');
}

const target = await waitForPageTarget();
const socket = new WebSocket(target.webSocketDebuggerUrl);
let seq = 0;
const pending = new Map();
const pageErrors = [];
const consoleErrors = [];
socket.addEventListener('message', (event) => {
  const msg = JSON.parse(event.data);
  if (msg.method === 'Runtime.exceptionThrown') {
    pageErrors.push(msg.params?.exceptionDetails?.exception?.description ?? msg.params?.exceptionDetails?.text ?? 'exception');
  }
  if (msg.method === 'Runtime.consoleAPICalled' && msg.params?.type === 'error') {
    consoleErrors.push((msg.params.args ?? []).map((arg) => arg.value ?? arg.description ?? '').join(' '));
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
const send = (method, params = {}) => new Promise((resolve, reject) => {
  const id = ++seq;
  pending.set(id, { resolve, reject });
  socket.send(JSON.stringify({ id, method, params }));
});
const evalExpr = async (expression) => {
  const res = await send('Runtime.evaluate', { expression, awaitPromise: true, returnByValue: true });
  if (res.exceptionDetails) {
    throw new Error(res.exceptionDetails.exception?.description || res.exceptionDetails.text || 'EVAL_ERROR');
  }
  return res.result?.value;
};
const snap = async (name) => {
  await sleep(250);
  const { data } = await send('Page.captureScreenshot', { format: 'png' });
  fs.writeFileSync(path.join(evidenceDir, name), Buffer.from(data, 'base64'));
};

await send('Page.enable');
await send('Runtime.enable');
await send('Emulation.setFocusEmulationEnabled', { enabled: true });
await send('Emulation.setDeviceMetricsOverride', { width: 1920, height: 1080, deviceScaleFactor: 1, mobile: false });

const loadSample = async (name) => {
  await send('Page.navigate', { url });
  await sleep(1200);
  await evalExpr(`(async () => {
    const wait = (ms) => new Promise((r) => setTimeout(r, ms));
    let host = document.querySelector('.op-start');
    for (let i = 0; i < 40 && !host; i++) { await wait(200); host = document.querySelector('.op-start'); }
    host = host ?? document.querySelector('.op-workspace');
    const res = await fetch('/samples/${name}');
    if (!res.ok) throw new Error('SAMPLE_FETCH_FAILED_' + res.status);
    const dt = new DataTransfer();
    dt.items.add(new File([await res.arrayBuffer()], '${name}'));
    host.dispatchEvent(new DragEvent('drop', { dataTransfer: dt, bubbles: true, cancelable: true }));
    for (let i = 0; i < 160; i++) {
      if (document.querySelector('.op-word-stage')?.getAttribute('data-settled') === 'true') break;
      await wait(200);
    }
    await wait(400);
  })()`);
};

const focusOuterCell = async (row = 0, cell = 0) => evalExpr(`(() => {
  const table = [...document.querySelectorAll('table.op-word-table')]
    .find((node) => node.getAttribute('data-block') !== null);
  const tr = table?.querySelectorAll(':scope > tbody > tr, :scope > tr')?.[${row}];
  const td = tr?.children?.[${cell}];
  td?.dispatchEvent(new MouseEvent('click', { bubbles: true, cancelable: true }));
  return Boolean(td);
})()`);

const shiftOuterCell = async (row = 0, cell = 0) => evalExpr(`(() => {
  const table = [...document.querySelectorAll('table.op-word-table')]
    .find((node) => node.getAttribute('data-block') !== null);
  const tr = table?.querySelectorAll(':scope > tbody > tr, :scope > tr')?.[${row}];
  const td = tr?.children?.[${cell}];
  td?.dispatchEvent(new MouseEvent('click', { bubbles: true, cancelable: true, shiftKey: true }));
  return Boolean(td);
})()`);

const openTableProperties = async () => {
  const ribbon = await clickId('tableProperties');
  if (ribbon) return 'ribbon';
  const menu = await evalExpr(`(() => {
    const table = [...document.querySelectorAll('table.op-word-table')]
      .find((node) => node.getAttribute('data-block') !== null);
    const tr = table?.querySelector(':scope > tbody > tr, :scope > tr');
    const td = tr?.children?.[0];
    td?.dispatchEvent(new MouseEvent('contextmenu', { bubbles: true, cancelable: true, clientX: 240, clientY: 320 }));
    return Boolean(td);
  })()`);
  if (!menu) return 'none';
  await sleep(250);
  const item = await clickId('tableProperties');
  return item ? 'context' : 'none';
};

const openTableTab = async () => {
  await sleep(200);
  return evalExpr(`(() => {
    const tab = [...document.querySelectorAll('.op-tab')].find((node) => /^(Bảng|Table)$/i.test((node.textContent || '').trim()));
    tab?.click();
    return Boolean(tab);
  })()`);
};

const setField = async (selector, value) => evalExpr(`(() => {
  const el = document.querySelector(${JSON.stringify(selector)});
  if (!el) return false;
  if (el.type === 'checkbox') {
    Object.getOwnPropertyDescriptor(HTMLInputElement.prototype, 'checked').set.call(el, ${JSON.stringify(value)});
    el.dispatchEvent(new Event('change', { bubbles: true }));
    return true;
  }
  if (el.tagName === 'SELECT') {
    Object.getOwnPropertyDescriptor(HTMLSelectElement.prototype, 'value').set.call(el, ${JSON.stringify(String(value))});
    el.dispatchEvent(new Event('change', { bubbles: true }));
    return true;
  }
  Object.getOwnPropertyDescriptor(HTMLInputElement.prototype, 'value').set.call(el, ${JSON.stringify(String(value))});
  el.dispatchEvent(new Event('input', { bubbles: true }));
  el.dispatchEvent(new Event('change', { bubbles: true }));
  return true;
})()`);

const clickId = async (id) => evalExpr(`(() => {
  const button = document.querySelector('[data-id="${id}"]');
  button?.click();
  return Boolean(button);
})()`);

const tableSnapshot = async () => evalExpr(`(() => {
  const tables = [...document.querySelectorAll('.op-word-stage table.op-word-table')]
    .filter((node) => node.getAttribute('data-block') !== null);
  return tables.map((table) => ({
    block: table.getAttribute('data-block'),
    styleWidth: table.style.width,
    rows: table.querySelectorAll('tr').length,
    cells: [...table.querySelectorAll(':scope > tbody > tr:first-child > td, :scope > tr:first-child > td')]
      .map((td) => ({ cell: td.getAttribute('data-cell'), colspan: td.getAttribute('colspan'), text: (td.innerText || '').trim() })),
  }));
})()`);

const panelSnapshot = async () => evalExpr(`(() => {
  const panel = document.querySelector('.op-table-props');
  if (!panel) return null;
  const read = (name) => {
    const el = panel.querySelector('[data-tp="' + name + '"]');
    if (!el) return null;
    return el.type === 'checkbox' ? el.checked : el.value;
  };
  return {
    widthMode: read('widthMode'), widthValue: read('widthValue'), align: read('align'),
    marginTop: read('marginTop'), marginBottom: read('marginBottom'),
    marginLeft: read('marginLeft'), marginRight: read('marginRight'),
    borderPreset: read('borderPreset'), borderWidth: read('borderWidth'), borderColor: read('borderColor'),
    allowBreak: read('allowBreak'),
    box: panel.getBoundingClientRect().toJSON(),
  };
})()`);

const cellDom = async () => evalExpr(`(() => {
  const table = [...document.querySelectorAll('table.op-word-table')]
    .find((node) => node.getAttribute('data-block') !== null);
  const td = table?.querySelector('td');
  return {
    tableWidth: table?.style.width ?? null,
    paddingTop: td?.style.paddingTop ?? null,
    paddingLeft: td?.style.paddingLeft ?? null,
    boxShadow: td?.style.boxShadow ?? null,
  };
})()`);

const report = {};

// 1. Table Properties panel: defaults -> apply -> model re-read -> DOM.
await loadSample('sample.docx');
const focused = await focusOuterCell(0, 0);
const tabOpened = await openTableTab();
await sleep(400);
const openedVia = await openTableProperties();
const opened = openedVia !== 'none';
await sleep(300);
report.diag = {
  focused,
  tabOpened,
  openedVia,
  dom: await evalExpr(`(() => ({
    hasTableProps: Boolean(document.querySelector('[data-id="tableProperties"]')),
    hasSplit: Boolean(document.querySelector('[data-id="tableSplit"]')),
    hasTableMerge: Boolean(document.querySelector('[data-id="tableMergeCells"]')),
    cells: [...document.querySelectorAll('table.op-word-table[data-block] td[data-cell]')].length,
  }))()`),
};
report.open = { opened, openedVia, panel: await panelSnapshot() };
await snap('word-table-props-open.png');
await setField('[data-tp="widthMode"]', 'px');
await sleep(150);
await setField('[data-tp="widthValue"]', 520);
await setField('[data-tp="align"]', 'center');
await setField('[data-tp="marginTop"]', 2);
await setField('[data-tp="marginBottom"]', 3);
await setField('[data-tp="marginLeft"]', 9);
await setField('[data-tp="marginRight"]', 10);
await setField('[data-tp="borderPreset"]', 'outside');
await setField('[data-tp="borderWidth"]', 1.5);
await setField('[data-tp="borderColor"]', '#1a2b3c');
await setField('[data-tp="allowBreak"]', false);
await evalExpr(`document.querySelector('[data-tp="apply"]')?.click()`);
await sleep(700);
const closed = await evalExpr(`!document.querySelector('.op-table-props')`);
const appliedDom = await cellDom();
await focusOuterCell(0, 0);
await openTableTab();
await openTableProperties();
await sleep(350);
const reopened = await panelSnapshot();
await snap('word-table-props-applied.png');
report.apply = { closed, dom: appliedDom, reopened };

// 2. Split Table above the second row.
await evalExpr(`document.querySelector('.op-table-props .op-icon-btn')?.click()`);
await focusOuterCell(1, 0);
await openTableTab();
await sleep(200);
const splitClicked = await clickId('tableSplit');
await sleep(800);
report.split = { clicked: splitClicked, tables: await tableSnapshot() };
await snap('word-table-split.png');

// 3. Merge cells that contain a nested table.
await loadSample('nested3.docx');
await focusOuterCell(0, 0);
await openTableTab();
await sleep(200);
const insertMenu = await clickId('tableInsertMenu');
await sleep(300);
const insertColumn = await evalExpr(`(() => {
  const item = [...document.querySelectorAll('.op-rb-menu [data-command="tableInsertColumnRight"]')][0];
  item?.click();
  return Boolean(item);
})()`);
await sleep(800);
const afterColumn = await tableSnapshot();
await shiftOuterCell(0, 1);
await sleep(300);
const mergeClicked = await clickId('tableMergeCells');
await sleep(900);
report.nestedMerge = {
  insertMenu, insertColumn, mergeClicked,
  tables: afterColumn,
  after: await tableSnapshot(),
  nestedText: await evalExpr(`(() => {
    const table = [...document.querySelectorAll('table.op-word-table')].find((node) => node.getAttribute('data-block') === '0');
    return table?.innerText?.includes('Level2') && table?.innerText?.includes('Level3');
  })()`),
};
await snap('word-table-nested-merge.png');

// 4. Real mouse Shift+Click must extend a cell range (BUG-284).
await loadSample('sample.docx');
const cellPoint = (row, cell) => evalExpr(`(() => {
  const table = [...document.querySelectorAll('table.op-word-table')].find((node) => node.getAttribute('data-block') !== null);
  const td = table?.querySelectorAll(':scope > tbody > tr, :scope > tr')?.item(${row})?.children?.item(${cell});
  if (!td) return null;
  const box = td.getBoundingClientRect();
  return { x: box.left + Math.min(20, box.width / 2), y: box.top + Math.min(10, box.height / 2) };
})()`);
const startPoint = await cellPoint(1, 0);
const endPoint = await cellPoint(2, 1);
const clickUntil = async (point, modifiers = 0) => {
  await send('Input.dispatchMouseEvent', { type: 'mousePressed', x: point.x, y: point.y, button: 'left', clickCount: 1, modifiers });
  await send('Input.dispatchMouseEvent', { type: 'mouseReleased', x: point.x, y: point.y, button: 'left', clickCount: 1, modifiers });
  await sleep(220);
};
await clickUntil(startPoint);
await clickUntil(endPoint, 8);
const realShiftClick = await evalExpr(`(() => ({
  selected: document.querySelectorAll('td.op-word-cell-selected').length,
  paragraphs: [...document.querySelectorAll('.op-word-p')].map((el) => el.getAttribute('data-paragraph')),
}))()`);
report.realShiftClick = realShiftClick;
await snap('word-table-shift-click.png');

report.pageErrors = pageErrors;
report.consoleErrors = consoleErrors;
const failed = pageErrors.length > 0 || consoleErrors.length > 0
  || !report.open?.opened || !report.open?.panel
  || !report.apply?.closed || report.apply?.dom?.tableWidth !== '520px'
  || !report.apply?.reopened || report.apply.reopened.widthValue !== '520'
  || report.apply.reopened.marginLeft !== '9' || report.apply.reopened.allowBreak !== false
  || report.apply.reopened.align !== 'center' || report.apply.reopened.borderPreset !== 'outside'
  || report.apply.reopened.borderColor !== '#1a2b3c'
  || report.split?.tables?.length !== 2
  || !report.nestedMerge?.mergeClicked || !report.nestedMerge?.nestedText
  || report.realShiftClick?.selected < 4 || (report.realShiftClick?.paragraphs?.length ?? 0) < 4;
fs.writeFileSync(path.join(evidenceDir, 'word-table-props-e2e-report.json'), JSON.stringify(report, null, 2));
console.log(JSON.stringify(report, null, 2));
console.log(failed ? 'WORD_TABLE_PROPS_E2E_FAILED' : 'WORD_TABLE_PROPS_E2E_PASS');

socket.close();
child.kill();
server.close();
process.exit(failed ? 1 : 0);
