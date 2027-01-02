/**
 * TASK-477 QA — Cloud PDF viewer (desktop + mobile).
 *
 * Verifies the zero-dependency canvas renderer, positioned text layer, search,
 * rotation, annotations, thumbnails, encrypted/scan handling, download,
 * print/fullscreen hooks and the 390x844 / 844x390 mobile layout.
 */
import { spawn } from 'node:child_process';
import crypto from 'node:crypto';
import fs from 'node:fs';
import http from 'node:http';
import path from 'node:path';

const root = path.resolve(import.meta.dirname, '..', '..', '..', '..');
const desktopRoot = path.join(root, 'src/frontend/web/dist/modules/office-webapp');
const mobileRoot = path.join(root, 'src/frontend/mobile/dist/app/browser');
const samplesRoot = path.join(root, 'plugins/office-webapp/web/samples');
const evidenceDir = path.join(root, 'docs/sprints/sprint_12_office_webapp/08_testing/evidence');
const downloadDir = path.join(root, 'plugins/office-webapp/web/.tmp/qa-pdf-downloads');
fs.mkdirSync(evidenceDir, { recursive: true });
fs.rmSync(downloadDir, { recursive: true, force: true });
fs.mkdirSync(downloadDir, { recursive: true });

const MIME = {
  '.html': 'text/html; charset=utf-8', '.js': 'text/javascript; charset=utf-8',
  '.css': 'text/css; charset=utf-8', '.json': 'application/json; charset=utf-8',
  '.svg': 'image/svg+xml', '.png': 'image/png', '.jpg': 'image/jpeg', '.jpeg': 'image/jpeg',
  '.woff': 'font/woff', '.woff2': 'font/woff2', '.pdf': 'application/pdf', '.ico': 'image/x-icon',
};

function createStaticServer(docRoot, { spaFallback = false } = {}) {
  return http.createServer((req, res) => {
    let clean = decodeURIComponent((req.url ?? '/').split('?')[0]);
    if (clean.startsWith('/modules/office-webapp/')) {
      clean = '/' + clean.slice('/modules/office-webapp/'.length);
    }
    if (clean.startsWith('/samples/')) {
      const sample = path.resolve(samplesRoot, clean.slice('/samples/'.length));
      if (!sample.startsWith(samplesRoot) || !fs.existsSync(sample) || fs.statSync(sample).isDirectory()) {
        res.statusCode = 404; res.end('Not found'); return;
      }
      res.setHeader('Content-Type', MIME[path.extname(sample).toLowerCase()] ?? 'application/octet-stream');
      fs.createReadStream(sample).pipe(res);
      return;
    }
    const rel = clean === '/' ? 'index.html' : clean.replace(/^\/+/, '');
    let target = path.resolve(docRoot, rel);
    if (!target.startsWith(docRoot)) { res.statusCode = 403; res.end('Forbidden'); return; }
    if (!fs.existsSync(target) || fs.statSync(target).isDirectory()) {
      if (spaFallback && !path.extname(rel)) target = path.join(docRoot, 'index.html');
      else if (clean === '/favicon.ico') { res.statusCode = 204; res.end(); return; }
      else { res.statusCode = 404; res.end('Not found'); return; }
    }
    res.setHeader('Content-Type', MIME[path.extname(target).toLowerCase()] ?? 'application/octet-stream');
    fs.createReadStream(target).pipe(res);
  });
}

function listen(server) {
  return new Promise((resolve, reject) => {
    server.once('error', reject);
    server.listen(0, '127.0.0.1', () => resolve(server.address().port));
  });
}

const edgePath = 'C:\\Program Files (x86)\\Microsoft\\Edge\\Application\\msedge.exe';
const cdpPort = 9258;
const userData = path.join(process.env.TEMP ?? '.', `edge-qa-pdf-${Date.now()}`);
const sleep = (ms) => new Promise((resolve) => setTimeout(resolve, ms));

function assert(condition, message) {
  if (!condition) throw new Error(`ASSERTION_FAILED: ${message}`);
}

async function waitForPageTarget() {
  for (let index = 0; index < 60; index++) {
    try {
      const list = await (await fetch(`http://127.0.0.1:${cdpPort}/json/list`)).json();
      const page = list.find((item) => item.type === 'page' && item.webSocketDebuggerUrl);
      if (page) return page;
    } catch { /* retrying */ }
    await sleep(350);
  }
  throw new Error('EDGE_CDP_NOT_READY');
}

const desktopServer = createStaticServer(desktopRoot);
const mobileServer = createStaticServer(mobileRoot, { spaFallback: true });
let child;
let socket;

try {
  const desktopPort = await listen(desktopServer);
  const mobilePort = await listen(mobileServer);
  child = spawn(edgePath, [
    '--headless=new', '--disable-gpu', '--hide-scrollbars', '--no-first-run', '--disable-extensions',
    '--no-default-browser-check', '--disable-features=msEdgeFirstRunExperience',
    `--remote-debugging-port=${cdpPort}`, `--user-data-dir=${userData}`, '--window-size=1440,1000', 'about:blank',
  ], { stdio: 'ignore' });

  const target = await waitForPageTarget();
  socket = new WebSocket(target.webSocketDebuggerUrl);
  let counter = 0;
  const pending = new Map();
  const consoleErrors = [];
  let activeScope = 'boot';

  socket.addEventListener('message', (event) => {
    const message = JSON.parse(event.data);
    if (message.method === 'Runtime.exceptionThrown') {
      consoleErrors.push({ scope: activeScope, kind: 'exception', text: message.params?.exceptionDetails?.exception?.description ?? message.params?.exceptionDetails?.text ?? 'exception' });
    } else if (message.method === 'Runtime.consoleAPICalled' && (message.params?.type === 'error' || message.params?.type === 'assert')) {
      const args = (message.params.args ?? []).map((arg) => arg.value ?? arg.description ?? '').join(' ');
      consoleErrors.push({ scope: activeScope, kind: `console.${message.params.type}`, text: args });
    } else if (message.method === 'Log.entryAdded' && message.params?.entry?.level === 'error') {
      consoleErrors.push({ scope: activeScope, kind: 'log.error', text: `${message.params.entry.text} (${message.params.entry.url ?? ''})` });
    }
    if (message.id && pending.has(message.id)) {
      const { resolve, reject } = pending.get(message.id);
      pending.delete(message.id);
      if (message.error) reject(new Error(message.error.message));
      else resolve(message.result);
    }
  });

  await new Promise((resolve, reject) => {
    socket.addEventListener('open', resolve);
    socket.addEventListener('error', reject);
  });

  const send = (method, params = {}) => new Promise((resolve, reject) => {
    const id = ++counter;
    pending.set(id, { resolve, reject });
    socket.send(JSON.stringify({ id, method, params }));
  });
  const evalJs = async (expression) => {
    const result = await send('Runtime.evaluate', { expression, awaitPromise: true, returnByValue: true });
    if (result.exceptionDetails) throw new Error(`EVAL_EXCEPTION: ${result.exceptionDetails.text ?? JSON.stringify(result.exceptionDetails)}`);
    return result.result?.value;
  };
  const capture = async (filename) => {
    const shot = await send('Page.captureScreenshot', { format: 'png' });
    fs.writeFileSync(path.join(evidenceDir, filename), Buffer.from(shot.data, 'base64'));
  };

  await send('Page.enable');
  await send('Runtime.enable');
  await send('Log.enable');
  await send('Browser.setDownloadBehavior', { behavior: 'allow', downloadPath: downloadDir, eventsEnabled: true });

  const report = { date: new Date().toISOString(), desktop: {}, mobile: {}, consoleErrors };

  async function openDesktop(sample) {
    await send('Page.navigate', { url: `http://127.0.0.1:${desktopPort}/index.html` });
    for (let index = 0; index < 80; index++) {
      if (await evalJs(`Boolean(document.querySelector('.op-office-root'))`)) break;
      await sleep(250);
    }
    return evalJs(`(async () => {
      const wait = (ms) => new Promise((resolve) => setTimeout(resolve, ms));
      const resp = await fetch('/samples/${sample}');
      if (!resp.ok) throw new Error('HTTP_' + resp.status + ' ${sample}');
      const file = new File([await resp.arrayBuffer()], '${sample}');
      const dataTransfer = new DataTransfer();
      dataTransfer.items.add(file);
      document.querySelector('.op-office-root').dispatchEvent(new DragEvent('drop', { dataTransfer, bubbles: true, cancelable: true }));
      for (let index = 0; index < 150; index++) {
        if (document.querySelector('.op-pdf-canvas') && document.querySelectorAll('.op-pdf-textrun').length) break;
        if (document.querySelector('.op-error, .op-pdf-error')) break;
        await wait(200);
      }
      await wait(700);
      return document.querySelector('.op-error, .op-pdf-error')?.textContent?.trim() ?? '';
    })()`);
  }

  async function desktopState() {
    return evalJs(`(() => {
      const canvas = document.querySelector('.op-pdf-canvas');
      const page = canvas?.closest('.op-pdf-page');
      const runs = [...document.querySelectorAll('.op-pdf-textrun')];
      let nonWhite = 0;
      let sample = null;
      if (canvas) {
        const width = Math.min(canvas.width, 320);
        const height = Math.min(canvas.height, 320);
        const data = canvas.getContext('2d').getImageData(0, 0, width, height).data;
        for (let index = 0; index < data.length; index += 4) {
          if (data[index] < 238 || data[index + 1] < 238 || data[index + 2] < 238) nonWhite++;
        }
        sample = { scanned: width * height, nonWhite };
      }
      const scroll = document.querySelector('.op-pdf-page-scroll');
      return {
        pageCount: Number(document.querySelector('.op-pdf-page-input')?.max ?? 0),
        page: Number(document.querySelector('.op-pdf-page-input')?.value ?? 0),
        canvas: canvas ? { width: canvas.width, height: canvas.height, cssWidth: parseFloat(canvas.style.width), cssHeight: parseFloat(canvas.style.height) } : null,
        canvases: document.querySelectorAll('.op-pdf-canvas').length,
        pageBox: page ? { width: page.getBoundingClientRect().width, height: page.getBoundingClientRect().height } : null,
        runs: runs.length,
        text: runs.map((run) => run.textContent).join(' ').replace(/\\s+/g, ' ').trim(),
        fonts: runs.slice(0, 3).map((run) => ({ text: run.textContent.slice(0, 30), size: parseFloat(run.style.fontSize), angle: run.style.transform })),
        marks: document.querySelectorAll('.op-pdf-textrun mark').length,
        thumbs: document.querySelectorAll('.op-pdf-thumb img').length,
        scrollWidth: document.documentElement.scrollWidth,
        innerWidth: window.innerWidth,
        scrollClientWidth: scroll?.clientWidth ?? 0,
        pixels: sample,
        url: location.search,
        error: document.querySelector('.op-error, .op-pdf-error')?.textContent?.trim() ?? '',
        hasTextLayerMessage: document.body.textContent.includes('lớp văn bản'),
      };
    })()`);
  }

  async function clickButton(text, scope = 'document') {
    return evalJs(`(() => {
      const buttons = [...${scope}.querySelectorAll('button')];
      const target = buttons.find((button) => (button.textContent || '').trim() === ${JSON.stringify(text)}
        || (button.getAttribute('aria-label') || '') === ${JSON.stringify(text)}
        || (button.getAttribute('title') || '') === ${JSON.stringify(text)});
      if (!target) return false;
      target.click();
      return true;
    })()`);
  }

  /* ----------------------------- DESKTOP ------------------------------ */
  await send('Emulation.setDeviceMetricsOverride', { width: 1440, height: 1000, deviceScaleFactor: 1, mobile: false });

  activeScope = 'desktop:text';
  await openDesktop('pdf-qa-text.pdf');
  let state = await desktopState();
  assert(state.canvas, 'text PDF canvas missing');
  assert(state.pageCount === 2, `text PDF page count expected 2, got ${state.pageCount}`);
  assert(state.runs >= 1 && /Open-ERP Office WebApp - Page 1/.test(state.text), `text layer mismatch: ${state.text}`);
  assert(state.canvases <= 3, `canvas count exceeds lazy budget: ${state.canvases}`);
  assert(state.pixels && state.pixels.nonWhite > 50, `canvas does not draw text: ${JSON.stringify(state.pixels)}`);
  assert(state.thumbs >= 1, `thumbnails missing: ${state.thumbs}`);
  assert(state.scrollWidth <= state.innerWidth, `desktop horizontal overflow: ${state.scrollWidth} > ${state.innerWidth}`);
  await capture('pdf-desktop-text-1440.png');
  report.desktop.text = state;
  console.log('[desktop] text fixture PASS', { runs: state.runs, bytes: state.canvas.width + 'x' + state.canvas.height });

  activeScope = 'desktop:next-page';
  await clickButton('Trang sau', 'document');
  await sleep(700);
  const page2 = await desktopState();
  assert(page2.page === 2 && /Page 2/.test(page2.text), `next page failed: ${JSON.stringify({ page: page2.page, text: page2.text })}`);
  assert(page2.url.includes('page=2'), `URL did not sync PDF page: ${page2.url}`);
  report.desktop.nextPage = page2;
  console.log('[desktop] next page PASS');

  activeScope = 'desktop:search';
  await clickButton('Tìm kiếm', 'document');
  const searchOpened = await evalJs(`Boolean(document.querySelector('.op-pdf-search-input'))`);
  assert(searchOpened, 'PDF search bar did not open');
  await evalJs(`(() => { const input = document.querySelector('.op-pdf-search-input'); input.value = 'Page'; input.dispatchEvent(new Event('input', { bubbles: true })); return true; })()`);
  await sleep(500);
  const searched = await desktopState();
  const hitCount = await evalJs(`document.querySelector('.op-pdf-search-count')?.textContent?.trim()`);
  assert(hitCount === '1 / 2', `search hit count expected 1 / 2, got ${hitCount}`);
  assert(searched.marks >= 1, `search did not highlight text: ${searched.marks}`);
  await capture('pdf-desktop-search-1440.png');
  await clickButton('Kết quả sau', 'document');
  await sleep(500);
  const afterNextHit = await desktopState();
  assert(afterNextHit.page === 2 && (await evalJs(`document.querySelector('.op-pdf-search-count')?.textContent?.trim()`)) === '2 / 2', 'next hit did not jump to page 2');
  report.desktop.search = { hitCount, pages: [searched.page, afterNextHit.page], marks: searched.marks };
  await evalJs(`(() => { const input = document.querySelector('.op-pdf-search-input'); input.value = 'zzz'; input.dispatchEvent(new Event('input', { bubbles: true })); return true; })()`);
  await sleep(300);
  const noResult = await evalJs(`document.querySelector('.op-pdf-noresult')?.textContent?.trim()`);
  assert(noResult && noResult.includes('0'), `no-result message missing: ${noResult}`);
  console.log('[desktop] search PASS', { hitCount, nextPage: afterNextHit.page, noResult });

  activeScope = 'desktop:zoom';
  await clickButton('Đóng', 'document');
  await sleep(200);
  const beforeZoom = await desktopState();
  await evalJs(`(() => { const target = document.querySelector('.op-zoom-btn:last-of-type') || [...document.querySelectorAll('.op-zoom-btn')].pop(); for (let index = 0; index < 10; index++) target.click(); return true; })()`);
  await sleep(900);
  const zoomed = await desktopState();
  assert(zoomed.canvas.cssWidth > beforeZoom.canvas.cssWidth * 1.6, `zoom did not scale canvas: ${beforeZoom.canvas.cssWidth} -> ${zoomed.canvas.cssWidth}`);
  assert(zoomed.canvas.width >= Math.round(zoomed.canvas.cssWidth), 'canvas backing store not sharp at 200%');
  assert(zoomed.fonts[0]?.size > beforeZoom.fonts[0]?.size, 'text layer font did not scale with zoom');
  await clickButton('Vừa chiều rộng', 'document');
  await sleep(800);
  const fitted = await desktopState();
  assert(fitted.canvas.cssWidth <= fitted.scrollClientWidth, `fit width overflow: ${fitted.canvas.cssWidth} > ${fitted.scrollClientWidth}`);
  report.desktop.zoom = { before: beforeZoom.canvas.cssWidth, zoom200: zoomed.canvas.cssWidth, fit: fitted.canvas.cssWidth };
  console.log('[desktop] zoom + fit width PASS', report.desktop.zoom);

  activeScope = 'desktop:rotate';
  await clickButton('Xoay', 'document');
  await sleep(800);
  const rotated = await desktopState();
  assert(rotated.canvas.width > rotated.canvas.height, `rotate 90 did not swap orientation: ${JSON.stringify(rotated.canvas)}`);
  assert(rotated.fonts.some((font) => (font.angle || '').includes('1.57')), `rotated text layer missing 90 degree transform: ${JSON.stringify(rotated.fonts)}`);
  await capture('pdf-desktop-rotate-1440.png');
  await clickButton('Xoay', 'document');
  await clickButton('Xoay', 'document');
  await clickButton('Xoay', 'document');
  await sleep(500);
  report.desktop.rotate = rotated.canvas;
  console.log('[desktop] rotate PASS');

  activeScope = 'desktop:annotation';
  await evalJs(`(() => {
    const buttons = [...document.querySelectorAll('button')];
    const highlight = buttons.find((button) => (button.textContent || '').trim() === 'Highlight');
    highlight?.click();
    return Boolean(highlight);
  })()`);
  await sleep(200);
  await evalJs(`(() => {
    const svg = document.querySelector('.op-pdf-annotations');
    const rect = svg.getBoundingClientRect();
    const start = { clientX: rect.left + rect.width * 0.2, clientY: rect.top + rect.height * 0.2 };
    const end = { clientX: rect.left + rect.width * 0.6, clientY: rect.top + rect.height * 0.3 };
    svg.dispatchEvent(new PointerEvent('pointerdown', { ...start, bubbles: true, pointerId: 1 }));
    svg.dispatchEvent(new PointerEvent('pointermove', { ...end, bubbles: true, pointerId: 1 }));
    svg.dispatchEvent(new PointerEvent('pointerup', { ...end, bubbles: true, pointerId: 1 }));
    return true;
  })()`);
  await sleep(400);
  const annotationCount = await evalJs(`document.querySelectorAll('.op-pdf-annotations rect[fill-opacity="0.35"]').length`);
  const storedAnnotations = await evalJs(`Object.keys(localStorage).filter((key) => key.startsWith('office.pdf.annotations.')).length`);
  assert(annotationCount >= 1, `highlight annotation not created: ${annotationCount}`);
  assert(storedAnnotations >= 1, 'annotations were not persisted to localStorage');
  await sleep(1400);
  const draftCount = await evalJs(`(async () => {
    const db = await new Promise((resolve, reject) => {
      const request = indexedDB.open('open_erp_office_drafts', 1);
      request.onsuccess = () => resolve(request.result);
      request.onerror = () => reject(request.error);
    });
    if (!db.objectStoreNames.contains('drafts')) return 0;
    return await new Promise((resolve, reject) => {
      const request = db.transaction('drafts', 'readonly').objectStore('drafts').getAll();
      request.onsuccess = () => resolve((request.result || []).length);
      request.onerror = () => reject(request.error);
    });
  })()`);
  assert(draftCount >= 1, `IndexedDB draft missing: ${draftCount}`);
  await capture('pdf-desktop-annotation-1440.png');
  const fileTabClicked = await evalJs(`(() => {
    const fileTab = [...document.querySelectorAll('button')].find((item) => (item.textContent || '').trim() === 'Tệp');
    fileTab?.click();
    return Boolean(fileTab);
  })()`);
  await sleep(400);
  const draftEntryClicked = await evalJs(`(() => {
    const entry = [...document.querySelectorAll('button')].find((item) => (item.textContent || '').trim() === 'Bản nháp trên máy');
    entry?.click();
    return Boolean(entry);
  })()`);
  await sleep(500);
  const draftDrawerOpened = fileTabClicked && draftEntryClicked;
  const draftRows = await evalJs(`document.querySelectorAll('.op-draft-drawer .op-draft-item').length`);
  assert(draftDrawerOpened && draftRows >= 1, `draft recovery drawer missing: fileTab=${fileTabClicked} entry=${draftEntryClicked} rows=${draftRows}`);
  const draftDeleted = await evalJs(`(() => {
    const button = [...document.querySelectorAll('.op-draft-drawer button')].find((item) => (item.getAttribute('title') || '') === 'Xóa bản nháp');
    button?.click();
    return Boolean(button);
  })()`);
  await sleep(400);
  const draftRowsAfter = await evalJs(`document.querySelectorAll('.op-draft-drawer .op-draft-item').length`);
  assert(draftDeleted && draftRowsAfter === 0, `draft delete failed: ${draftDeleted}/${draftRowsAfter}`);
  const annotatedBytes = await evalJs(`(() => { const button = [...document.querySelectorAll('button')].find((item) => (item.textContent || '').trim() === 'Xuất kèm chú thích'); return Boolean(button && !button.disabled); })()`);
  assert(annotatedBytes, 'export-with-annotations button missing or disabled');
  report.desktop.annotation = { shapes: annotationCount, storedAnnotations, drafts: draftCount, drawer: draftRows, deleted: draftRowsAfter };
  console.log('[desktop] annotation PASS', report.desktop.annotation);

  activeScope = 'desktop:print-fullscreen';
  await evalJs(`window.__printed = false; const original = window.print; window.print = () => { window.__printed = true; }; window.__originalPrint = original; true`);
  await clickButton('In', 'document');
  assert(await evalJs('window.__printed === true'), 'print button did not call window.print');
  await evalJs(`(() => { window.__fs = false; const stage = document.querySelector('.op-pdf-stage'); if (stage) stage.requestFullscreen = async () => { window.__fs = true; }; return true; })()`);
  await clickButton('Toàn màn hình', 'document');
  await sleep(200);
  assert(await evalJs('window.__fs === true'), 'fullscreen button did not request fullscreen');
  console.log('[desktop] print + fullscreen PASS');

  activeScope = 'desktop:download';
  const beforeFiles = new Set(fs.readdirSync(downloadDir));
  await evalJs(`(() => {
    const buttons = [...document.querySelectorAll('button')];
    const exportButton = buttons.find((button) => (button.textContent || '').trim() === 'Xuất' && !button.disabled);
    exportButton?.click();
    return Boolean(exportButton);
  })()`);
  for (let index = 0; index < 40; index++) {
    const now = fs.readdirSync(downloadDir).filter((name) => !beforeFiles.has(name) && !name.endsWith('.crdownload'));
    if (now.length) break;
    await sleep(200);
  }
  const downloaded = fs.readdirSync(downloadDir).filter((name) => !beforeFiles.has(name) && !name.endsWith('.crdownload'));
  assert(downloaded.length >= 1, `PDF download missing: ${downloaded.join(',')}`);
  const downloadedBytes = fs.readFileSync(path.join(downloadDir, downloaded[0]));
  const originalBytes = fs.readFileSync(path.join(samplesRoot, 'pdf-qa-text.pdf'));
  const digest = (value) => crypto.createHash('sha256').update(value).digest('hex');
  assert(digest(downloadedBytes) === digest(originalBytes), 'downloaded PDF bytes differ from the source (must not re-encode)');
  report.desktop.download = { file: downloaded[0], bytes: downloadedBytes.length, sha256: digest(downloadedBytes) };
  console.log('[desktop] download original bytes PASS', report.desktop.download);

  activeScope = 'desktop:image';
  await openDesktop('pdf-qa-image.pdf');
  const imageState = await desktopState();
  assert(imageState.canvas && imageState.pixels.nonWhite > 500, `image PDF not rendered: ${JSON.stringify(imageState.pixels)}`);
  assert(imageState.text.includes('Ảnh') && imageState.text.includes('Đoạn văn bản'), `image PDF Vietnamese text layer broken: ${imageState.text}`);
  await capture('pdf-desktop-image-1440.png');
  report.desktop.image = imageState;
  console.log('[desktop] image fixture PASS', { text: imageState.text.slice(0, 80) });

  activeScope = 'desktop:multipage';
  await openDesktop('pdf-qa-multipage.pdf');
  const multiState = await desktopState();
  assert(multiState.pageCount === 2 && multiState.runs >= 5, `multipage fixture failed: ${JSON.stringify({ pages: multiState.pageCount, runs: multiState.runs })}`);
  assert(multiState.text.includes('Báo cáo Sprint 12'), `multipage Vietnamese text missing: ${multiState.text.slice(0, 120)}`);
  await capture('pdf-desktop-multipage-1440.png');
  report.desktop.multipage = multiState;
  console.log('[desktop] multipage fixture PASS', { pages: multiState.pageCount, runs: multiState.runs });

  activeScope = 'desktop:encrypted';
  const encryptedError = await openDesktop('pdf-qa-encrypted.pdf');
  assert(encryptedError.includes('OFFICE_PDF_ENCRYPTED_REQUIRES_ENGINE'), `encrypted PDF error missing: ${encryptedError}`);
  await capture('pdf-desktop-encrypted-1440.png');
  report.desktop.encrypted = encryptedError;
  console.log('[desktop] encrypted rejection PASS');

  activeScope = 'desktop:scan';
  await openDesktop('pdf-qa-scan.pdf');
  await sleep(600);
  const scanState = await desktopState();
  assert(scanState.canvas && scanState.pixels.nonWhite > 0, `scan PDF image not rendered: ${JSON.stringify(scanState.pixels)}`);
  await clickButton('Tìm kiếm', 'document');
  await evalJs(`(() => { const input = document.querySelector('.op-pdf-search-input'); input.value = 'anything'; input.dispatchEvent(new Event('input', { bubbles: true })); return true; })()`);
  await sleep(400);
  const scanMessage = await evalJs(`document.querySelector('.op-pdf-noresult')?.textContent?.trim() ?? ''`);
  assert(scanMessage.includes('lớp văn bản'), `scan PDF missing no-text-layer message: ${scanMessage}`);
  await capture('pdf-desktop-scan-1440.png');
  report.desktop.scan = { message: scanMessage, pixels: scanState.pixels };
  console.log('[desktop] scan PDF message PASS');

  /* ------------------------------ MOBILE ------------------------------ */
  async function openMobile(sample) {
    await send('Emulation.setDeviceMetricsOverride', { width: 390, height: 844, deviceScaleFactor: 2, mobile: true, screenWidth: 390, screenHeight: 844 });
    await send('Page.navigate', { url: `http://127.0.0.1:${mobilePort}/office/viewer` });
    for (let index = 0; index < 80; index++) {
      if (await evalJs(`Boolean(document.querySelector('.op-mv-start'))`)) break;
      await sleep(250);
    }
    return evalJs(`(async () => {
      const wait = (ms) => new Promise((resolve) => setTimeout(resolve, ms));
      const resp = await fetch('/samples/${sample}');
      const file = new File([await resp.arrayBuffer()], '${sample}');
      const input = document.querySelector('input[type=file]');
      const dataTransfer = new DataTransfer();
      dataTransfer.items.add(file);
      input.files = dataTransfer.files;
      input.dispatchEvent(new Event('change', { bubbles: true }));
      for (let index = 0; index < 150; index++) {
        if (document.querySelector('.op-mv-pdf-canvas')) break;
        if (document.querySelector('.op-mv-error')) break;
        await wait(200);
      }
      await wait(700);
      return document.querySelector('.op-mv-error')?.textContent?.trim() ?? '';
    })()`);
  }

  async function mobileState() {
    return evalJs(`(() => {
      const canvas = document.querySelector('.op-mv-pdf-canvas');
      const runs = [...document.querySelectorAll('.op-mv-pdf-textrun')];
      const buttons = [...document.querySelectorAll('button')].filter((button) => {
        const rect = button.getBoundingClientRect();
        return rect.width > 0 && rect.height > 0;
      });
      const small = buttons.map((button) => {
        const rect = button.getBoundingClientRect();
        return { label: button.getAttribute('aria-label') || (button.textContent || '').trim().slice(0, 24), width: Math.round(rect.width), height: Math.round(rect.height) };
      }).filter((item) => item.width < 40 || item.height < 40);
      const pager = [...document.querySelectorAll('.op-mv-toolbar2 span')].map((item) => item.textContent.trim());
      return {
        title: document.querySelector('.op-mv-title')?.textContent?.trim(),
        canvas: canvas ? { width: canvas.width, height: canvas.height, cssWidth: parseFloat(canvas.style.width), cssHeight: parseFloat(canvas.style.height) } : null,
        runs: runs.length,
        text: runs.map((run) => run.textContent).join(' ').replace(/\\s+/g, ' ').trim(),
        marks: document.querySelectorAll('.op-mv-pdf-textrun mark').length,
        thumbs: document.querySelectorAll('.op-mv-pdf-thumb img').length,
        scrollWidth: document.documentElement.scrollWidth,
        innerWidth: window.innerWidth,
        overflowX: document.documentElement.scrollWidth - window.innerWidth,
        smallTouchTargets: small.slice(0, 10),
        smallTouchCount: small.length,
        pager,
        url: location.search,
        error: document.querySelector('.op-mv-error')?.textContent?.trim() ?? '',
      };
    })()`);
  }

  activeScope = 'mobile:portrait';
  await openMobile('pdf-qa-multipage.pdf');
  let mobile = await mobileState();
  assert(mobile.canvas, 'mobile PDF canvas missing');
  assert(mobile.runs >= 5 && mobile.text.includes('Báo cáo Sprint 12'), `mobile text layer broken: ${mobile.text.slice(0, 100)}`);
  assert(mobile.overflowX === 0, `mobile horizontal overflow: ${mobile.overflowX}`);
  assert(mobile.smallTouchCount === 0, `mobile touch targets below 40px: ${JSON.stringify(mobile.smallTouchTargets)}`);
  assert(mobile.pager.includes('1 / 2'), `mobile pager wrong: ${JSON.stringify(mobile.pager)}`);
  await capture('pdf-mobile-390x844.png');
  report.mobile.portrait = mobile;
  console.log('[mobile] portrait PASS', { overflow: mobile.overflowX, small: mobile.smallTouchCount, pager: mobile.pager });

  activeScope = 'mobile:next-zoom';
  await clickButton('Tiếp theo', 'document');
  await sleep(500);
  let mobileNext = await mobileState();
  assert(mobileNext.pager.includes('2 / 2') && mobileNext.url.includes('page=2'), `mobile next page failed: ${JSON.stringify({ pager: mobileNext.pager, url: mobileNext.url })}`);
  const beforeWidth = mobileNext.canvas.cssWidth;
  await evalJs(`(() => { const button = [...document.querySelectorAll('button')].find((item) => (item.getAttribute('aria-label') || '') === 'Phóng to'); for (let index = 0; index < 5; index++) button?.click(); return true; })()`);
  await sleep(700);
  mobileNext = await mobileState();
  assert(mobileNext.canvas.cssWidth > beforeWidth * 1.3, `mobile zoom did not scale canvas: ${beforeWidth} -> ${mobileNext.canvas.cssWidth}`);
  assert(mobileNext.overflowX === 0, `mobile zoom breaks document overflow: ${mobileNext.overflowX}`);
  report.mobile.nextZoom = { page: mobileNext.pager, beforeWidth, afterWidth: mobileNext.canvas.cssWidth, overflowX: mobileNext.overflowX };
  console.log('[mobile] page + zoom PASS', report.mobile.nextZoom);

  activeScope = 'mobile:search';
  await clickButton('Tìm', 'document');
  const findOpened = await evalJs(`Boolean(document.querySelector('.op-mv-find-input'))`);
  assert(findOpened, 'mobile PDF find bar missing');
  await evalJs(`(() => { const input = document.querySelector('.op-mv-find-input'); input.value = 'Báo cáo'; input.dispatchEvent(new Event('input', { bubbles: true })); return true; })()`);
  await sleep(500);
  const mobileSearch = await mobileState();
  const mobileCount = await evalJs(`document.querySelector('.op-mv-find-count')?.textContent?.trim()`);
  assert(mobileCount && mobileCount !== '0/0', `mobile PDF search returned no hits: ${mobileCount}`);
  assert(mobileSearch.marks >= 1, 'mobile PDF search did not highlight text');
  await capture('pdf-mobile-search-390x844.png');
  report.mobile.search = { count: mobileCount, marks: mobileSearch.marks };
  console.log('[mobile] search PASS', report.mobile.search);

  activeScope = 'mobile:thumbnails';
  await evalJs(`(() => { const button = [...document.querySelectorAll('button')].find((item) => (item.getAttribute('aria-label') || '') === 'Hình thu nhỏ'); button?.click(); return Boolean(button); })()`);
  await sleep(1200);
  const thumbState = await mobileState();
  assert(thumbState.thumbs >= 2, `mobile thumbnails missing: ${thumbState.thumbs}`);
  await capture('pdf-mobile-thumbs-390x844.png');
  await evalJs(`(() => { const button = [...document.querySelectorAll('button')].find((item) => (item.getAttribute('aria-label') || '') === 'Đóng'); button?.click(); return true; })()`);
  report.mobile.thumbnails = thumbState.thumbs;
  console.log('[mobile] thumbnail drawer PASS');

  activeScope = 'mobile:swipe';
  const swipeFrom = (await mobileState()).pager;
  await evalJs(`(() => {
    const element = document.querySelector('.op-mv-pdf');
    const make = (x) => new Touch({ identifier: 7, target: element, clientX: x, clientY: 320 });
    element.dispatchEvent(new TouchEvent('touchstart', { touches: [make(320)], changedTouches: [make(320)], bubbles: true }));
    element.dispatchEvent(new TouchEvent('touchend', { touches: [], changedTouches: [make(80)], bubbles: true }));
    return true;
  })()`);
  await sleep(600);
  const swipeTo = (await mobileState()).pager;
  assert(JSON.stringify(swipeTo) !== JSON.stringify(swipeFrom), `swipe did not change page: ${JSON.stringify({ swipeFrom, swipeTo })}`);
  report.mobile.swipe = { from: swipeFrom, to: swipeTo };
  console.log('[mobile] swipe PASS', report.mobile.swipe);

  activeScope = 'mobile:download';
  const mobileBeforeFiles = new Set(fs.readdirSync(downloadDir));
  await clickButton('Tải xuống', 'document');
  for (let index = 0; index < 40; index++) {
    const now = fs.readdirSync(downloadDir).filter((name) => !mobileBeforeFiles.has(name) && !name.endsWith('.crdownload'));
    if (now.length) break;
    await sleep(200);
  }
  const mobileDownloaded = fs.readdirSync(downloadDir).filter((name) => !mobileBeforeFiles.has(name) && !name.endsWith('.crdownload'));
  assert(mobileDownloaded.length >= 1, 'mobile download did not produce a file');
  const mobileBytes = fs.readFileSync(path.join(downloadDir, mobileDownloaded[0]));
  const mobileSource = fs.readFileSync(path.join(samplesRoot, 'pdf-qa-multipage.pdf'));
  assert(crypto.createHash('sha256').update(mobileBytes).digest('hex') === crypto.createHash('sha256').update(mobileSource).digest('hex'), 'mobile download bytes differ from source');
  report.mobile.download = { file: mobileDownloaded[0], bytes: mobileBytes.length };
  console.log('[mobile] download PASS', report.mobile.download);

  activeScope = 'mobile:landscape';
  await send('Emulation.setDeviceMetricsOverride', { width: 844, height: 390, deviceScaleFactor: 2, mobile: true, screenWidth: 844, screenHeight: 390 });
  await sleep(600);
  const landscape = await mobileState();
  assert(landscape.overflowX === 0, `landscape overflow: ${landscape.overflowX}`);
  assert(landscape.canvas, 'landscape PDF canvas missing');
  await capture('pdf-mobile-landscape-844x390.png');
  report.mobile.landscape = landscape;
  console.log('[mobile] landscape PASS', { overflow: landscape.overflowX });

  activeScope = 'mobile:encrypted-scan';
  const mobileEncrypted = await openMobile('pdf-qa-encrypted.pdf');
  assert(mobileEncrypted.includes('OFFICE_ENCRYPTED_FILE_UNSUPPORTED'), `mobile encrypted error missing: ${mobileEncrypted}`);
  report.mobile.encrypted = mobileEncrypted;
  await openMobile('pdf-qa-scan.pdf');
  await clickButton('Tìm', 'document');
  await evalJs(`(() => { const input = document.querySelector('.op-mv-find-input'); input.value = 'abc'; input.dispatchEvent(new Event('input', { bubbles: true })); return true; })()`);
  await sleep(400);
  const mobileScanMessage = await evalJs(`document.body.textContent.includes('lớp văn bản')`);
  assert(mobileScanMessage, 'mobile scan PDF no-text-layer message missing');
  report.mobile.scan = true;
  console.log('[mobile] encrypted + scan PASS');

  await send('Emulation.setDeviceMetricsOverride', { width: 1440, height: 1000, deviceScaleFactor: 1, mobile: false });
  activeScope = 'summary';
  assert(consoleErrors.length === 0, `console errors: ${JSON.stringify(consoleErrors.slice(0, 5))}`);
  report.result = 'PASS';
  fs.writeFileSync(path.join(evidenceDir, 'task-477-pdf-qa.json'), JSON.stringify(report, null, 2));
  fs.writeFileSync(path.join(evidenceDir, 'task-477-pdf-search.md'), [
    '# TASK-477 — PDF text layer, search & Vietnamese copy',
    '',
    `- Desktop search “Page”: ${report.desktop.search.hitCount}, next hit → page ${report.desktop.search.pages[1]}, marks ${report.desktop.search.marks}.`,
    `- Text layer sample: ${report.desktop.text.text.slice(0, 160)}`,
    `- Multipage Vietnamese text: ${report.desktop.multipage.text.slice(0, 160)}`,
    `- Mobile search: ${report.mobile.search.count}, marks ${report.mobile.search.marks}.`,
    `- Scan PDF message: ${report.desktop.scan.message}`,
    `- Console errors: ${consoleErrors.length}`,
  ].join('\n'));
  console.log('\nTASK-477 PDF QA PASS');
  console.log(JSON.stringify({ desktop: Object.keys(report.desktop), mobile: Object.keys(report.mobile), consoleErrors: consoleErrors.length }, null, 2));
} finally {
  socket?.close();
  child?.kill();
  desktopServer.close();
  mobileServer.close();
}
process.exit(0);
