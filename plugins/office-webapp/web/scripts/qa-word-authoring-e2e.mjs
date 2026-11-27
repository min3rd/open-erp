import { execFileSync, spawn } from 'node:child_process';
import fs from 'node:fs';
import http from 'node:http';
import net from 'node:net';
import path from 'node:path';

const resourcesDir = path.resolve('plugins/office-webapp/src/main/resources/META-INF/resources');
const samplesDir = path.resolve('plugins/office-webapp/web/samples');
const tmpDir = path.resolve('plugins/office-webapp/web/.tmp');
const evidenceDir = path.resolve('docs/sprints/sprint_12_office_webapp/08_testing/evidence');
fs.mkdirSync(tmpDir, { recursive: true });
fs.mkdirSync(evidenceDir, { recursive: true });

const edge = 'C:\\Program Files (x86)\\Microsoft\\Edge\\Application\\msedge.exe';
const downloadPath = path.join(process.env.TEMP ?? '.', 'edge-word-authoring-downloads');
const userData = path.join(process.env.TEMP ?? '.', `edge-word-authoring-${Date.now()}`);
fs.rmSync(downloadPath, { recursive: true, force: true });
fs.mkdirSync(downloadPath, { recursive: true });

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
    consoleErrors.push((msg.params.args ?? []).map((a) => a.value ?? a.description ?? '').join(' '));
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
  await sleep(300);
  const { data } = await send('Page.captureScreenshot', { format: 'png' });
  fs.writeFileSync(path.join(evidenceDir, name), Buffer.from(data, 'base64'));
};

const waitFile = async (ext) => {
  for (let i = 0; i < 40; i++) {
    const match = fs.readdirSync(downloadPath).find((n) => n.toLowerCase().endsWith(ext) && !n.endsWith('.crdownload'));
    if (match) return path.join(downloadPath, match);
    await sleep(250);
  }
  return null;
};

await send('Page.enable');
await send('Runtime.enable');
await send('Emulation.setFocusEmulationEnabled', { enabled: true });
await send('Browser.setDownloadBehavior', { behavior: 'allow', downloadPath, eventsEnabled: true });
await send('Emulation.setDeviceMetricsOverride', { width: 1440, height: 900, deviceScaleFactor: 1, mobile: false });
await send('Page.navigate', { url });
await sleep(1500);

// 0. LibreOffice-style DOCX fidelity: phantom pBdr none/sz=0, Heading 2 styleName/outlineLvl, numbering bullet indent, Ruler sync
await evalExpr(`(async () => {
  const wait = (ms) => new Promise((r) => setTimeout(r, ms));
  const enc = new TextEncoder();
  const crcTable = new Uint32Array(256);
  for (let i = 0; i < 256; i++) {
    let c = i;
    for (let j = 0; j < 8; j++) c = (c & 1) ? (0xedb88320 ^ (c >>> 1)) : (c >>> 1);
    crcTable[i] = c >>> 0;
  }
  const crc32 = (bytes) => {
    let c = 0xffffffff;
    for (let i = 0; i < bytes.length; i++) c = crcTable[(c ^ bytes[i]) & 0xff] ^ (c >>> 8);
    return (c ^ 0xffffffff) >>> 0;
  };
  const makeZip = (files) => {
    const locals = [];
    const centrals = [];
    let offset = 0;
    for (const [name, content] of files) {
      const nb = enc.encode(name);
      const data = enc.encode(content);
      const crc = crc32(data);
      const lh = new ArrayBuffer(30 + nb.length);
      const lv = new DataView(lh);
      lv.setUint32(0, 0x04034b50, true);
      lv.setUint16(4, 20, true);
      lv.setUint16(8, 0, true);
      lv.setUint32(14, crc, true);
      lv.setUint32(18, data.length, true);
      lv.setUint32(22, data.length, true);
      lv.setUint16(26, nb.length, true);
      new Uint8Array(lh, 30).set(nb);
      locals.push(new Uint8Array(lh), data);
      const ch = new ArrayBuffer(46 + nb.length);
      const cv = new DataView(ch);
      cv.setUint32(0, 0x02014b50, true);
      cv.setUint16(4, 20, true);
      cv.setUint16(6, 20, true);
      cv.setUint32(16, crc, true);
      cv.setUint32(20, data.length, true);
      cv.setUint32(24, data.length, true);
      cv.setUint16(28, nb.length, true);
      cv.setUint32(42, offset, true);
      new Uint8Array(ch, 46).set(nb);
      centrals.push(new Uint8Array(ch));
      offset += 30 + nb.length + data.length;
    }
    const cdSize = centrals.reduce((s, a) => s + a.length, 0);
    const eocd = new ArrayBuffer(22);
    const ev = new DataView(eocd);
    ev.setUint32(0, 0x06054b50, true);
    ev.setUint16(8, files.length, true);
    ev.setUint16(10, files.length, true);
    ev.setUint32(12, cdSize, true);
    ev.setUint32(16, offset, true);
    const total = offset + cdSize + 22;
    const out = new Uint8Array(total);
    let pos = 0;
    for (const part of locals) { out.set(part, pos); pos += part.length; }
    for (const part of centrals) { out.set(part, pos); pos += part.length; }
    out.set(new Uint8Array(eocd), pos);
    return out;
  };
  const zipBytes = makeZip([
    ['[Content_Types].xml', '<?xml version="1.0" encoding="UTF-8"?><Types xmlns="http://schemas.openxmlformats.org/package/2006/content-types"><Default Extension="rels" ContentType="application/vnd.openxmlformats-package.relationships+xml"/><Default Extension="xml" ContentType="application/xml"/><Override PartName="/word/document.xml" ContentType="application/vnd.openxmlformats-officedocument.wordprocessingml.document.main+xml"/><Override PartName="/word/styles.xml" ContentType="application/vnd.openxmlformats-officedocument.wordprocessingml.styles+xml"/><Override PartName="/word/numbering.xml" ContentType="application/vnd.openxmlformats-officedocument.wordprocessingml.numbering+xml"/></Types>'],
    ['_rels/.rels', '<?xml version="1.0" encoding="UTF-8"?><Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships"><Relationship Id="rId1" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/officeDocument" Target="word/document.xml"/></Relationships>'],
    ['word/_rels/document.xml.rels', '<?xml version="1.0" encoding="UTF-8"?><Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships"><Relationship Id="rId1" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/styles" Target="styles.xml"/><Relationship Id="rId2" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/numbering" Target="numbering.xml"/></Relationships>'],
    ['word/styles.xml', '<w:styles xmlns:w="http://schemas.openxmlformats.org/wordprocessingml/2006/main"><w:style w:type="paragraph" w:styleId="TextBody"><w:name w:val="Text body"/><w:pPr><w:pBdr><w:top w:val="none" w:sz="0"/><w:left w:val="none" w:sz="0"/><w:bottom w:val="none" w:sz="0"/><w:right w:val="none" w:sz="0"/></w:pBdr></w:pPr><w:rPr><w:sz w:val="22"/></w:rPr></w:style><w:style w:type="paragraph" w:styleId="LO_H2"><w:name w:val="heading 2"/><w:pPr><w:outlineLvl w:val="1"/></w:pPr><w:rPr><w:b/><w:sz w:val="32"/></w:rPr></w:style></w:styles>'],
    ['word/numbering.xml', '<w:numbering xmlns:w="http://schemas.openxmlformats.org/wordprocessingml/2006/main"><w:abstractNum w:abstractNumId="1"><w:lvl w:ilvl="0"><w:numFmt w:val="bullet"/><w:pPr><w:ind w:left="720" w:hanging="360"/></w:pPr></w:lvl></w:abstractNum><w:num w:numId="1"><w:abstractNumId w:val="1"/></w:num></w:numbering>'],
    ['word/document.xml', '<w:document xmlns:w="http://schemas.openxmlformats.org/wordprocessingml/2006/main"><w:body><w:p><w:pPr><w:pStyle w:val="LO_H2"/></w:pPr><w:r><w:t>1. Lorem ipsum Heading 2</w:t></w:r></w:p><w:p><w:pPr><w:pStyle w:val="TextBody"/><w:pBdr><w:top w:val="none" w:sz="0"/><w:left w:val="none" w:sz="0"/><w:bottom w:val="none" w:sz="0"/><w:right w:val="none" w:sz="0"/></w:pBdr></w:pPr><w:r><w:t>Body text without phantom border boxes around paragraphs.</w:t></w:r></w:p><w:p><w:pPr><w:numPr><w:ilvl w:val="0"/><w:numId w:val="1"/></w:numPr></w:pPr><w:r><w:t>Indented bullet item from numbering.xml</w:t></w:r></w:p><w:p><w:pPr><w:pStyle w:val="TextBody"/></w:pPr><w:r><w:t></w:t></w:r></w:p></w:body></w:document>'],
  ]);
  const dt = new DataTransfer();
  dt.items.add(new File([zipBytes], 'libreoffice-check.docx'));
  document.querySelector('.op-start')?.dispatchEvent(new DragEvent('drop', { dataTransfer: dt, bubbles: true, cancelable: true }));
  for (let i = 0; i < 120; i++) {
    if (document.querySelector('.op-word-stage')?.getAttribute('data-settled') === 'true') break;
    await wait(150);
  }
  await wait(300);
})()`);

const libreRenderCheck = await evalExpr(`(async () => {
  const wait = (ms) => new Promise((r) => setTimeout(r, ms));
  const viewTab = [...document.querySelectorAll('.op-tab')].find((b) => /^Xem$|^View$/i.test((b.textContent || '').trim()));
  viewTab?.click();
  await wait(200);
  if (!document.querySelector('.op-word-ruler')) {
    document.querySelector('[data-id="ruler"]')?.click();
    await wait(250);
  }
  const measureAlign = () => {
    const r = document.querySelector('.op-word-ruler')?.getBoundingClientRect();
    const p = document.querySelector('.op-word-page')?.getBoundingClientRect();
    return r && p ? Math.abs(r.left - p.left) : 999;
  };
  const rulerAlignNavClosed = measureAlign();
  const navAlreadyOpen = Boolean(document.querySelector('.op-word-nav'));
  if (!navAlreadyOpen) {
    (document.querySelector('[data-id="navPane"]') || document.querySelector('.op-nav-float-btn'))?.click();
    await wait(300);
  }
  const rulerAlignNavOpen = measureAlign();
  const borderBoxes = document.querySelectorAll('.op-word-borders').length;
  const h2 = document.querySelector('.op-word-p[data-heading="2"]');
  const h2Span = h2?.querySelector('span');
  const body = document.querySelector('.op-word-p[data-paragraph="1"] span');
  const bullet = document.querySelector('.op-word-p[data-list="bullet"]');
  const h2Weight = h2Span ? Number(getComputedStyle(h2Span).fontWeight) : 0;
  const h2Size = h2Span ? parseFloat(getComputedStyle(h2Span).fontSize) : 0;
  const bodySize = body ? parseFloat(getComputedStyle(body).fontSize) : 0;
  const bulletPad = bullet ? parseFloat(getComputedStyle(bullet).paddingLeft) : 0;
  return {
    borderBoxes,
    h2Ok: Boolean(h2) && h2Weight >= 600 && h2Size > bodySize,
    bulletOk: Boolean(bullet) && bulletPad > 0,
    rulerAlignNavClosed,
    rulerAlignNavOpen,
    rulerOk: rulerAlignNavClosed <= 2 && rulerAlignNavOpen <= 2,
  };
})()`);
await snap('word-libreoffice-render-clean.png');

// Reload clean app and open /samples/sample.docx for full authoring E2E
await send('Page.navigate', { url });
await sleep(1200);

// Open /samples/sample.docx
await evalExpr(`(async () => {
  const wait = (ms) => new Promise((r) => setTimeout(r, ms));
  const res = await fetch('/samples/sample.docx');
  if (!res.ok) throw new Error('SAMPLE_FETCH_FAILED_' + res.status);
  const buf = await res.arrayBuffer();
  const dt = new DataTransfer();
  dt.items.add(new File([buf], 'sample.docx'));
  document.querySelector('.op-start')?.dispatchEvent(new DragEvent('drop', { dataTransfer: dt, bubbles: true, cancelable: true }));
  for (let i = 0; i < 120; i++) {
    if (document.querySelector('.op-word-stage')?.getAttribute('data-settled') === 'true') break;
    await wait(200);
  }
  await wait(300);
})()`);

// 1. Live Vietnamese typing via CDP Input.insertText
await evalExpr(`(() => {
  const p1 = document.querySelector('.op-word-p[data-paragraph="1"]');
  p1.closest('.op-word-page')?.focus();
  const w = document.createTreeWalker(p1, NodeFilter.SHOW_TEXT);
  const node = w.nextNode();
  const r = document.createRange();
  r.setStart(node, 0);
  r.collapse(true);
  const sel = window.getSelection();
  sel.removeAllRanges();
  sel.addRange(r);
  document.dispatchEvent(new Event('selectionchange'));
})()`);
await send('Input.insertText', { text: 'Tiếng Việt mới ' });
await sleep(200);
const liveTypingText = await evalExpr(`(() => {
  const p1 = document.querySelector('.op-word-p[data-paragraph="1"]');
  p1.closest('.op-word-page')?.dispatchEvent(new FocusEvent('blur', { bubbles: true }));
  return (document.querySelector('.op-word-p[data-paragraph="1"]')?.textContent ?? '').replace(/\\u00a0/g, ' ');
})()`);

// 2. Sub-range Bold + Italic (multi-run check)
const subRangeCheck = await evalExpr(`(async () => {
  const wait = (ms) => new Promise((r) => setTimeout(r, ms));
  const p2 = document.querySelector('.op-word-p[data-paragraph="2"]');
  const w = document.createTreeWalker(p2, NodeFilter.SHOW_TEXT);
  const node = w.nextNode();
  const r = document.createRange();
  r.setStart(node, 0);
  r.setEnd(node, Math.min(5, node.textContent.length));
  const sel = window.getSelection();
  sel.removeAllRanges();
  sel.addRange(r);
  document.dispatchEvent(new Event('selectionchange'));
  await wait(120);
  document.querySelector('[data-id="bold"]')?.click();
  await wait(120);
  document.querySelector('[data-id="italic"]')?.click();
  await wait(200);
  const spans = [...document.querySelectorAll('.op-word-p[data-paragraph="2"] > span')].filter((s) => s.textContent.length > 0);
  return {
    spanCount: spans.length,
    firstBold: Number(getComputedStyle(spans[0]).fontWeight) >= 600,
    lastNotBold: spans.length >= 2 && Number(getComputedStyle(spans[spans.length - 1]).fontWeight) < 600,
  };
})()`);

// 3. Heading Enter split -> Normal (no data-heading) & Backspace at offset 0 merge back
const headingEnterBackspaceCheck = await evalExpr(`(async () => {
  const wait = (ms) => new Promise((r) => setTimeout(r, ms));
  const setCaret = (el, off) => {
    el.closest('.op-word-page')?.focus();
    const w = document.createTreeWalker(el, NodeFilter.SHOW_TEXT);
    let rem = off;
    let n = w.nextNode();
    const r = document.createRange();
    let placed = false;
    while (n) {
      const len = n.textContent?.length ?? 0;
      if (rem <= len) { r.setStart(n, rem); r.collapse(true); placed = true; break; }
      rem -= len;
      n = w.nextNode();
    }
    if (!placed) { r.setStart(el, 0); r.collapse(true); }
    const sel = window.getSelection();
    sel.removeAllRanges();
    sel.addRange(r);
  };
  const beforeParas = document.querySelectorAll('.op-word-p[data-paragraph]').length;
  const p0 = document.querySelector('.op-word-p[data-paragraph="0"]');
  const origHeadingText = (p0?.textContent ?? '').replace(/\\u00a0/g, ' ');
  setCaret(p0, origHeadingText.length);
  p0.dispatchEvent(new KeyboardEvent('keydown', { key: 'Enter', bubbles: true, cancelable: true }));
  await wait(250);
  const afterEnterParas = document.querySelectorAll('.op-word-p[data-paragraph]').length;
  const newP1 = document.querySelector('.op-word-p[data-paragraph="1"]');
  const splitToNormal = afterEnterParas === beforeParas + 1 && newP1?.getAttribute('data-heading') === null;
  setCaret(newP1, 0);
  newP1.dispatchEvent(new KeyboardEvent('keydown', { key: 'Backspace', bubbles: true, cancelable: true }));
  await wait(250);
  const afterBsParas = document.querySelectorAll('.op-word-p[data-paragraph]').length;
  const mergedHeadingText = (document.querySelector('.op-word-p[data-paragraph="0"]')?.textContent ?? '').replace(/\\u00a0/g, ' ');
  return { splitToNormal, mergedBack: afterBsParas === beforeParas && mergedHeadingText === origHeadingText };
})()`);

// 4. Table cell edit + Tab navigation + multi-cell Shift+Click + Delete clear
await evalExpr(`(() => {
  const c = document.querySelector('[data-cell-block][data-cell-row="1"][data-cell-col="0"][data-cell-p="0"]');
  c.closest('.op-word-page')?.focus();
  const w = document.createTreeWalker(c, NodeFilter.SHOW_TEXT);
  const n = w.nextNode();
  const r = document.createRange();
  r.setStart(n, 0);
  r.collapse(true);
  const sel = window.getSelection();
  sel.removeAllRanges();
  sel.addRange(r);
})()`);
await send('Input.insertText', { text: 'E2E-' });
await sleep(150);
const tableEditTabDeleteCheck = await evalExpr(`(async () => {
  const wait = (ms) => new Promise((r) => setTimeout(r, ms));
  const c0 = document.querySelector('[data-cell-block][data-cell-row="1"][data-cell-col="0"][data-cell-p="0"]');
  const editedOk = (c0?.textContent ?? '').includes('E2E-');
  c0?.dispatchEvent(new KeyboardEvent('keydown', { key: 'Tab', bubbles: true, cancelable: true }));
  await wait(200);
  const anchor = window.getSelection()?.anchorNode;
  const el = anchor?.nodeType === 1 ? anchor : anchor?.parentElement;
  const movedToCol1 = el?.closest?.('[data-cell-col]')?.getAttribute('data-cell-col') === '1';

  // Multi-cell select row 1..2 col 0..1 & Delete
  const cStart = document.querySelector('[data-cell-block][data-cell-row="1"][data-cell-col="0"]');
  const cEnd = document.querySelector('[data-cell-block][data-cell-row="2"][data-cell-col="1"]');
  const rowsBefore = document.querySelectorAll('.op-word-table tr').length;
  cStart?.click();
  await wait(100);
  cEnd?.dispatchEvent(new MouseEvent('click', { bubbles: true, shiftKey: true }));
  await wait(150);
  const selectedCount = document.querySelectorAll('td.op-word-cell-selected').length;
  cEnd?.closest('.op-word-page')?.dispatchEvent(new KeyboardEvent('keydown', { key: 'Delete', bubbles: true, cancelable: true }));
  await wait(200);
  const clearedText = (document.querySelector('[data-cell-block][data-cell-row="2"][data-cell-col="1"]')?.textContent ?? '').trim();
  const rowsAfter = document.querySelectorAll('.op-word-table tr').length;
  return { editedOk, movedToCol1, selectedCount, clearedOk: clearedText === '', tablePreserved: rowsAfter === rowsBefore };
})()`);

// 5. Undo / Redo check on paragraph 2
const undoRedoCheck = await evalExpr(`(async () => {
  const wait = (ms) => new Promise((r) => setTimeout(r, ms));
  const p2 = document.querySelector('.op-word-p[data-paragraph="2"]');
  p2.closest('.op-word-page')?.focus();
  p2.click();
  await wait(100);
  const beforeBold = document.querySelectorAll('.op-word-p[data-paragraph="2"] > span').length;
  document.dispatchEvent(new KeyboardEvent('keydown', { key: 'z', ctrlKey: true, bubbles: true, cancelable: true }));
  await wait(200);
  const afterUndoRows = (document.querySelector('[data-cell-block][data-cell-row="2"][data-cell-col="1"]')?.textContent ?? '').trim();
  document.dispatchEvent(new KeyboardEvent('keydown', { key: 'y', ctrlKey: true, bubbles: true, cancelable: true }));
  await wait(200);
  const afterRedoEmpty = (document.querySelector('[data-cell-block][data-cell-row="2"][data-cell-col="1"]')?.textContent ?? '').trim();
  // Undo once more so table content stays visible
  document.dispatchEvent(new KeyboardEvent('keydown', { key: 'z', ctrlKey: true, bubbles: true, cancelable: true }));
  await wait(200);
  return { beforeBold, undoRestoredCell: afterUndoRows.length > 0, redoClearedCell: afterRedoEmpty === '' };
})()`);

// 6. Track Changes toggle + edit + accept
const trackChangesCheck = await evalExpr(`(async () => {
  const wait = (ms) => new Promise((r) => setTimeout(r, ms));
  const revTab = [...document.querySelectorAll('.op-tab')].find((b) => /Xem lại|Review/i.test(b.textContent || ''));
  revTab?.click();
  await wait(200);
  document.querySelector('[data-id="trackChanges"]')?.click();
  await wait(200);
  const active = document.querySelector('[data-id="trackChanges"]')?.classList.contains('op-rb-active') ?? false;
  const p4 = document.querySelector('.op-word-p[data-paragraph="4"]');
  p4.closest('.op-word-page')?.focus();
  const w = document.createTreeWalker(p4, NodeFilter.SHOW_TEXT);
  const n = w.nextNode();
  const r = document.createRange();
  r.setStart(n, n.textContent.length);
  r.collapse(true);
  const sel = window.getSelection();
  sel.removeAllRanges();
  sel.addRange(r);
  document.dispatchEvent(new Event('selectionchange'));
  return { active };
})()`);
await send('Input.insertText', { text: ' [Đã duyệt]' });
await sleep(150);
const trackAcceptCheck = await evalExpr(`(async () => {
  const wait = (ms) => new Promise((r) => setTimeout(r, ms));
  const p4 = document.querySelector('.op-word-p[data-paragraph="4"]');
  p4.closest('.op-word-page')?.dispatchEvent(new FocusEvent('blur', { bubbles: true }));
  await wait(250);
  const insCount = document.querySelectorAll('[data-revision="true"], ins, del, .op-markup-bar').length;
  document.querySelector('[data-id="acceptAll"]')?.click();
  await wait(250);
  const insAfterAccept = document.querySelectorAll('[data-revision="true"], ins, del, .op-markup-bar').length;
  // Toggle Track Changes back off
  document.querySelector('[data-id="trackChanges"]')?.click();
  await wait(150);
  return { insCount, insAfterAccept, acceptedClean: insAfterAccept === 0 };
})()`);

// 7. Comments + Anchor Highlight
const commentE2E = await evalExpr(`(async () => {
  const wait = (ms) => new Promise((r) => setTimeout(r, ms));
  const p1 = document.querySelector('.op-word-p[data-paragraph="1"]');
  p1.click();
  await wait(150);
  document.dispatchEvent(new KeyboardEvent('keydown', { key: 'm', ctrlKey: true, altKey: true, bubbles: true, cancelable: true }));
  await wait(250);
  const ta = document.querySelector('.op-comment-compose-input');
  ta.value = 'Kiểm thử E2E bình luận';
  ta.dispatchEvent(new Event('input', { bubbles: true }));
  await wait(100);
  document.querySelector('.op-comment-submit-btn')?.click();
  await wait(250);
  const cards = document.querySelectorAll('.op-comment-card-floating').length;
  document.querySelector('.op-comment-card-floating .op-comment-head')?.click();
  await wait(150);
  const activeCardAfterHead = Boolean(document.querySelector('.op-comment-active'));
  document.querySelector('.op-word-p[data-paragraph="1"]')?.click();
  await wait(150);
  const hasAnchorClass = Boolean(document.querySelector('.op-word-p.op-word-comment-anchor'));
  const hasActiveHighlight = activeCardAfterHead && Boolean(document.querySelector('.op-comment-active')) && hasAnchorClass;
  document.querySelector('.op-comments-rail-head button:last-child')?.click();
  await wait(150);
  return { cards, activeCardAfterHead, hasAnchorClass, hasActiveHighlight };
})()`);

// 8. Cursor-positioned Insert (Insert -> Page Break at p1 splits document into 2 pages)
const cursorInsertCheck = await evalExpr(`(async () => {
  const wait = (ms) => new Promise((r) => setTimeout(r, ms));
  const p1 = document.querySelector('.op-word-p[data-paragraph="1"]');
  p1.click();
  await wait(150);
  const insTab = [...document.querySelectorAll('.op-tab')].find((b) => /^Chèn$|^Insert$/i.test((b.textContent || '').trim()));
  insTab?.click();
  await wait(200);
  document.querySelector('[data-id="pageBreak"]')?.click();
  await wait(350);
  const pbCount = document.querySelectorAll('.op-word-pagebreak').length;
  const pageCount = document.querySelectorAll('.op-word-page').length;
  return { pbCount, pageCount };
})()`);

// 8b. Phase 2 UX checks: collapsed Ctrl+B + typing, immediate post-Enter typing, Shift+Enter, multi-para replace, Shift+ArrowRight guard, table cell Backspace merge
await evalExpr(`(async () => {
  const wait = (ms) => new Promise((r) => setTimeout(r, ms));
  const homeTab = [...document.querySelectorAll('.op-tab')].find((b) => /^Trang chủ$|^Home$/i.test((b.textContent || '').trim()));
  homeTab?.click();
  await wait(150);
  const targetP = [...document.querySelectorAll('.op-word-p[data-paragraph]')].find((el) =>
    Number(el.getAttribute('data-paragraph')) >= 2 && (el.textContent || '').trim().length > 5 && !el.querySelector('.op-word-pagebreak'));
  if (!targetP) throw new Error('NO_TARGET_PARAGRAPH_FOR_8B');
  window.__qaPIdx = Number(targetP.getAttribute('data-paragraph'));
  targetP.closest('.op-word-page')?.focus();
  const w = document.createTreeWalker(targetP, NodeFilter.SHOW_TEXT);
  let last = null;
  for (let cur = w.nextNode(); cur; cur = w.nextNode()) last = cur;
  const r = document.createRange();
  r.setStart(last, last.textContent?.length ?? 0);
  r.collapse(true);
  const sel = window.getSelection();
  sel.removeAllRanges();
  sel.addRange(r);
  document.dispatchEvent(new Event('selectionchange'));
  await wait(80);
  document.dispatchEvent(new KeyboardEvent('keydown', { key: 'b', ctrlKey: true, bubbles: true, cancelable: true }));
  await wait(50);
})()`);
await send('Input.insertText', { text: ' Đậm liền mạch' });
await sleep(150);
const collapsedBoldCheck = await evalExpr(`(() => {
  const idx = window.__qaPIdx;
  const boldBtnActive = document.querySelector('[data-id="bold"]')?.classList.contains('op-rb-active') ?? false;
  const p = document.querySelector('.op-word-p[data-paragraph="' + idx + '"]');
  const spans = [...(p?.querySelectorAll('span') ?? [])].filter((s) => s.textContent.length > 0);
  const target = spans.find((s) => (s.textContent || '').includes('Đậm liền mạch'));
  const textOk = (p?.textContent || '').includes('Đậm liền mạch');
  const noDuplicate = !(p?.textContent || '').includes('Đậm liền mạch Đậm liền mạch');
  const boldOk = Boolean(target) && Number(getComputedStyle(target).fontWeight) >= 600;
  return { boldBtnActive, textOk, noDuplicate, boldOk };
})()`);

// Immediate Enter + typing without wait
await evalExpr(`(() => {
  const idx = window.__qaPIdx;
  const p = document.querySelector('.op-word-p[data-paragraph="' + idx + '"]');
  p.closest('.op-word-page')?.focus();
  const w = document.createTreeWalker(p, NodeFilter.SHOW_TEXT);
  let last = null;
  for (let cur = w.nextNode(); cur; cur = w.nextNode()) last = cur;
  const r = document.createRange();
  r.setStart(last, last.textContent?.length ?? 0);
  r.collapse(true);
  const sel = window.getSelection();
  sel.removeAllRanges();
  sel.addRange(r);
  p.dispatchEvent(new KeyboardEvent('keydown', { key: 'Enter', bubbles: true, cancelable: true }));
})()`);
await send('Input.insertText', { text: 'Dòng sau Enter tức thì' });
await sleep(150);
const immediateEnterTypingCheck = await evalExpr(`(() => {
  const nextIdx = window.__qaPIdx + 1;
  const pNext = document.querySelector('.op-word-p[data-paragraph="' + nextIdx + '"]');
  const landed = (pNext?.textContent || '').includes('Dòng sau Enter tức thì');
  return { landed, text: pNext?.textContent ?? '' };
})()`);

// Shift+Enter soft line break stays in same paragraph + Shift+ArrowRight keeps non-collapsed selection
const shiftEnterAndArrowCheck = await evalExpr(`(async () => {
  const wait = (ms) => new Promise((r) => setTimeout(r, ms));
  const nextIdx = window.__qaPIdx + 1;
  const beforeCount = document.querySelectorAll('.op-word-p[data-paragraph]').length;
  const pNext = document.querySelector('.op-word-p[data-paragraph="' + nextIdx + '"]');
  pNext.closest('.op-word-page')?.focus();
  const w = document.createTreeWalker(pNext, NodeFilter.SHOW_TEXT);
  let last = null;
  for (let cur = w.nextNode(); cur; cur = w.nextNode()) last = cur;
  const r = document.createRange();
  r.setStart(last, last.textContent?.length ?? 0);
  r.collapse(true);
  const sel = window.getSelection();
  sel.removeAllRanges();
  sel.addRange(r);
  pNext.dispatchEvent(new KeyboardEvent('keydown', { key: 'Enter', shiftKey: true, bubbles: true, cancelable: true }));
  await wait(120);
  const pNextFresh = document.querySelector('.op-word-p[data-paragraph="' + nextIdx + '"]');
  const afterCount = document.querySelectorAll('.op-word-p[data-paragraph]').length;
  const brPresent = Boolean(pNextFresh?.querySelector('br:not(.op-word-empty-br)'))
    || (pNextFresh?.textContent || '').includes('\\n');
  const w2 = document.createTreeWalker(pNextFresh, NodeFilter.SHOW_TEXT);
  const firstNode = w2.nextNode();
  const selRange = document.createRange();
  selRange.setStart(firstNode, 0);
  selRange.setEnd(firstNode, Math.min(4, firstNode.textContent?.length ?? 0));
  sel.removeAllRanges();
  sel.addRange(selRange);
  document.dispatchEvent(new Event('selectionchange'));
  pNextFresh.dispatchEvent(
    new KeyboardEvent('keydown', { key: 'ArrowRight', shiftKey: true, bubbles: true, cancelable: true }),
  );
  await wait(80);
  const stillSelected = !window.getSelection()?.isCollapsed;
  return { sameParagraphCount: afterCount === beforeCount, brPresent, stillSelected };
})()`);

// Multi-paragraph selection + printable replace + table cell Enter -> Backspace merge
const multiParaAndCellMergeCheck = await evalExpr(`(async () => {
  const wait = (ms) => new Promise((r) => setTimeout(r, ms));
  const idx = window.__qaPIdx;
  const pA = document.querySelector('.op-word-p[data-paragraph="' + idx + '"]');
  const pB = document.querySelector('.op-word-p[data-paragraph="' + (idx + 1) + '"]');
  const beforeCount = document.querySelectorAll('.op-word-p[data-paragraph]').length;
  const wA = document.createTreeWalker(pA, NodeFilter.SHOW_TEXT);
  let lastA = null;
  for (let cur = wA.nextNode(); cur; cur = wA.nextNode()) lastA = cur;
  const wB = document.createTreeWalker(pB, NodeFilter.SHOW_TEXT);
  let lastB = null;
  for (let cur = wB.nextNode(); cur; cur = wB.nextNode()) lastB = cur;
  const r = document.createRange();
  r.setStart(lastA, Math.max(0, (lastA.textContent?.length ?? 0) - 4));
  r.setEnd(lastB, lastB.textContent?.length ?? 0);
  const sel = window.getSelection();
  sel.removeAllRanges();
  sel.addRange(r);
  document.dispatchEvent(new Event('selectionchange'));
  await wait(100);
  pA.dispatchEvent(new KeyboardEvent('keydown', { key: 'X', bubbles: true, cancelable: true }));
  await wait(150);
  const afterMultiReplaceCount = document.querySelectorAll('.op-word-p[data-paragraph]').length;
  const multiReplaced = afterMultiReplaceCount < beforeCount
    && (document.querySelector('.op-word-p[data-paragraph="' + idx + '"]')?.textContent || '').includes('X');

  // Table cell Enter split & Backspace merge back
  const c0 = document.querySelector('[data-cell-block][data-cell-row="1"][data-cell-col="0"][data-cell-p="0"]');
  c0?.closest('.op-word-page')?.focus();
  const cw = document.createTreeWalker(c0, NodeFilter.SHOW_TEXT);
  const cn = cw.nextNode();
  const cr = document.createRange();
  cr.setStart(cn, cn.textContent?.length ?? 0);
  cr.collapse(true);
  sel.removeAllRanges();
  sel.addRange(cr);
  c0?.dispatchEvent(new KeyboardEvent('keydown', { key: 'Enter', bubbles: true, cancelable: true }));
  await wait(150);
  const c1 = document.querySelector('[data-cell-block][data-cell-row="1"][data-cell-col="0"][data-cell-p="1"]');
  const splitCellOk = Boolean(c1);
  if (c1) {
    const cr2 = document.createRange();
    cr2.setStart(c1, 0);
    cr2.collapse(true);
    sel.removeAllRanges();
    sel.addRange(cr2);
    c1.dispatchEvent(new KeyboardEvent('keydown', { key: 'Backspace', bubbles: true, cancelable: true }));
    await wait(150);
  }
  const mergedCellOk = !document.querySelector('[data-cell-block][data-cell-row="1"][data-cell-col="0"][data-cell-p="1"]');
  return { multiReplaced, splitCellOk, mergedCellOk };
})()`);

await snap('word-authoring-e2e.png');

// 9. Export DOCX download + Word 16 COM open verification
await evalExpr(`(async () => {
  const wait = (ms) => new Promise((r) => setTimeout(r, ms));
  document.querySelector('.op-file-tab')?.click();
  await wait(200);
  const copyRow = [...document.querySelectorAll('.op-file-drop-item')].find((b) => /Tạo bản sao|Create a copy/i.test(b.textContent || ''));
  copyRow?.click();
  await wait(200);
  const saveBtn = document.querySelector('.op-word-file-flyout button');
  saveBtn?.click();
})()`);
const docxFile = await waitFile('.docx');
const exportedPath = path.join(tmpDir, 'e2e-authored.docx');
let docxMagicOk = false;
let wordComOk = false;
let wordComOutput = '';
if (docxFile) {
  const buf = fs.readFileSync(docxFile);
  docxMagicOk = buf.length > 500 && buf[0] === 0x50 && buf[1] === 0x4b;
  fs.writeFileSync(exportedPath, buf);
  try {
    const psScriptPath = path.join(tmpDir, 'e2e-word-com-check.ps1');
    const psBody = [
      '$ErrorActionPreference = "Stop"',
      '$word = $null; $doc = $null',
      'try {',
      '  $word = New-Object -ComObject Word.Application',
      '  $word.Visible = $false',
      '  $word.DisplayAlerts = 0',
      `  $doc = $word.Documents.Open('${exportedPath.replace(/'/g, "''")}', $false, $true)`,
      '  $txt = $doc.Content.Text',
      "  $ok = $txt.Contains('Tiếng Việt mới') -and $txt.Contains('Sprint 12')",
      '  Write-Output ("COM_OK=" + $ok + " paras=" + $doc.Paragraphs.Count + " tables=" + $doc.Tables.Count)',
      "  if (-not $ok) { throw 'MISSING_AUTHORED_TEXT' }",
      '} finally {',
      '  if ($doc) { try { $doc.Close($false) } catch {} }',
      '  if ($word) { try { $word.Quit() } catch {} }',
      '}',
    ].join('\r\n');
    fs.writeFileSync(psScriptPath, '\uFEFF' + psBody, 'utf8');
    wordComOutput = execFileSync('powershell', ['-NoProfile', '-ExecutionPolicy', 'Bypass', '-File', psScriptPath], { encoding: 'utf8' }).trim();
    wordComOk = wordComOutput.includes('COM_OK=True');
  } catch (err) {
    wordComOutput = String(err?.message ?? err);
  }
}

const report = {
  libreRenderCheck,
  liveTypingContainsVn: liveTypingText.includes('Tiếng Việt mới'),
  subRangeCheck,
  headingEnterBackspaceCheck,
  tableEditTabDeleteCheck,
  undoRedoCheck,
  trackChangesCheck,
  trackAcceptCheck,
  commentE2E,
  cursorInsertCheck,
  collapsedBoldCheck,
  immediateEnterTypingCheck,
  shiftEnterAndArrowCheck,
  multiParaAndCellMergeCheck,
  docxMagicOk,
  wordComOk,
  wordComOutput,
  pageErrors,
  consoleErrors,
};
fs.writeFileSync(path.join(evidenceDir, 'word-authoring-e2e-report.json'), JSON.stringify(report, null, 2));
console.log(JSON.stringify(report, null, 2));

socket.close();
child.kill();
server.close();
try { fs.rmSync(userData, { recursive: true, force: true }); } catch { /* ignore */ }

const failed =
  pageErrors.length > 0 ||
  consoleErrors.length > 0 ||
  report.libreRenderCheck.borderBoxes !== 0 ||
  !report.libreRenderCheck.h2Ok ||
  !report.libreRenderCheck.bulletOk ||
  !report.libreRenderCheck.rulerOk ||
  !report.liveTypingContainsVn ||
  report.subRangeCheck.spanCount < 2 ||
  !report.subRangeCheck.firstBold ||
  !report.subRangeCheck.lastNotBold ||
  !report.headingEnterBackspaceCheck.splitToNormal ||
  !report.headingEnterBackspaceCheck.mergedBack ||
  !report.tableEditTabDeleteCheck.editedOk ||
  !report.tableEditTabDeleteCheck.movedToCol1 ||
  !report.tableEditTabDeleteCheck.clearedOk ||
  !report.tableEditTabDeleteCheck.tablePreserved ||
  !report.undoRedoCheck.undoRestoredCell ||
  !report.undoRedoCheck.redoClearedCell ||
  !report.trackChangesCheck.active ||
  report.trackAcceptCheck.insCount < 1 ||
  !report.trackAcceptCheck.acceptedClean ||
  report.commentE2E.cards < 1 ||
  !report.commentE2E.hasActiveHighlight ||
  report.cursorInsertCheck.pageCount < 2 ||
  !report.collapsedBoldCheck.boldBtnActive ||
  !report.collapsedBoldCheck.textOk ||
  !report.collapsedBoldCheck.noDuplicate ||
  !report.collapsedBoldCheck.boldOk ||
  !report.immediateEnterTypingCheck.landed ||
  !report.shiftEnterAndArrowCheck.sameParagraphCount ||
  !report.shiftEnterAndArrowCheck.brPresent ||
  !report.shiftEnterAndArrowCheck.stillSelected ||
  !report.multiParaAndCellMergeCheck.multiReplaced ||
  !report.multiParaAndCellMergeCheck.splitCellOk ||
  !report.multiParaAndCellMergeCheck.mergedCellOk ||
  !report.docxMagicOk ||
  !report.wordComOk;

process.exit(failed ? 1 : 0);
