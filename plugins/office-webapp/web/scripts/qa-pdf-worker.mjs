/**
 * G7 / FEAT-63 — PDF worker + OffscreenCanvas benchmark and contract QA.
 *
 * Stage 1 (Node): bundles `pdf-engine-check.mts` and verifies engine selection,
 * config limits, encrypted handling and adapter availability.
 * Stage 2 (Edge/CDP): opens real fixtures in the built plugin and measures
 * main-thread long tasks / frame gaps for the worker and main-thread engines,
 * then checks the encrypted-PDF controlled error, password-panel gating and the
 * configurable file limit.
 *
 * Usage: node plugins/office-webapp/web/scripts/qa-pdf-worker.mjs
 */
import { spawn, spawnSync } from 'node:child_process';
import fs from 'node:fs';
import http from 'node:http';
import path from 'node:path';

const root = process.cwd();
const pluginRoot = path.join(root, 'plugins/office-webapp');
const webRoot = path.join(pluginRoot, 'web');
const resourcesRoot = path.join(pluginRoot, 'src/main/resources/META-INF/resources');
const samplesRoot = path.join(webRoot, 'samples');
const evidenceFixtureRoot = path.join(root, 'docs/sprints/sprint_12_office_webapp/08_testing/evidence');
const largeFixture = path.join(evidenceFixtureRoot, 'word-real-proposal.pdf');
const outDir = path.join(webRoot, '.tmp/qa-pdf-worker');
const esbuildCandidates = [
  path.join(root, 'src/frontend/web/node_modules/@esbuild/win32-x64/esbuild.exe'),
  path.join(root, 'node_modules/@esbuild/win32-x64/esbuild.exe'),
  path.join(root, 'src/frontend/web/node_modules/esbuild/bin/esbuild'),
].filter((candidate) => fs.existsSync(candidate));
const bundle = path.join(webRoot, '.tmp/qa-pdf-engine-check.mjs');

function fail(message) {
  throw new Error(`QA_FAILED: ${message}`);
}

function assert(condition, message) {
  if (!condition) fail(message);
}

/* ------------------------- Stage 1: Node contract ------------------------- */

if (!esbuildCandidates.length) fail('Missing esbuild; run npm install in src/frontend/web');
fs.mkdirSync(outDir, { recursive: true });
const checkScript = path.join(webRoot, 'scripts/pdf-engine-check.mts');
const esbuildArgs = [checkScript, '--bundle', '--platform=node', '--format=esm', `--outfile=${bundle}`];
let esbuildStatus = 1;
let lastEsbuildError = null;
for (const [index, binary] of esbuildCandidates.entries()) {
  const result = spawnSync(binary, esbuildArgs, { stdio: 'inherit' });
  if (result.status === 0) {
    esbuildStatus = 0;
    break;
  }
  lastEsbuildError = result.error ?? new Error(`esbuild exit ${result.status}`);
  // Try the next copy only when the Windows executable is locked by a parallel
  // install/build; a real compile error should stop immediately.
  if (result.error?.code !== 'EBUSY' || index === esbuildCandidates.length - 1) {
    esbuildStatus = result.status ?? 1;
    break;
  }
}
if (esbuildStatus !== 0) {
  console.error(lastEsbuildError);
  process.exit(esbuildStatus);
}
const nodeRun = spawnSync(process.execPath, [bundle], { encoding: 'utf8' });
if (nodeRun.status !== 0) {
  console.error(nodeRun.stdout);
  console.error(nodeRun.stderr);
  process.exit(nodeRun.status ?? 1);
}
const nodeLine = nodeRun.stdout.split(/\r?\n/).find((line) => line.startsWith('__PDF_ENGINE_CHECK__'));
if (!nodeLine) fail(`Node engine check produced no result:\n${nodeRun.stdout}`);
const nodeCheck = JSON.parse(nodeLine.slice('__PDF_ENGINE_CHECK__'.length));
console.log('[node] engine contract PASS', {
  engine: nodeCheck.nodeEngineKind,
  encrypted: nodeCheck.encryptedCode,
  wasm: nodeCheck.wasmCode,
  server: nodeCheck.serverCode,
  openMs: nodeCheck.openMs,
  firstPageTextMs: nodeCheck.firstPageTextMs,
});

/* ------------------------- Stage 2: Edge benchmark ------------------------ */

const MIME = {
  '.html': 'text/html; charset=utf-8', '.js': 'text/javascript; charset=utf-8',
  '.css': 'text/css; charset=utf-8', '.json': 'application/json; charset=utf-8',
  '.svg': 'image/svg+xml', '.png': 'image/png', '.jpg': 'image/jpeg', '.jpeg': 'image/jpeg',
  '.woff': 'font/woff', '.woff2': 'font/woff2', '.pdf': 'application/pdf', '.ico': 'image/x-icon',
};

function createStaticServer() {
  return http.createServer((req, res) => {
    const clean = decodeURIComponent((req.url ?? '/').split('?')[0]);
    if (clean === '/favicon.ico') {
      res.statusCode = 204;
      res.end();
      return;
    }
    let target = null;
    if (clean.startsWith('/samples/')) {
      target = path.resolve(samplesRoot, clean.slice('/samples/'.length));
      if (!target.startsWith(samplesRoot)) target = null;
    } else if (clean.startsWith('/fixtures/')) {
      target = path.resolve(evidenceFixtureRoot, clean.slice('/fixtures/'.length));
      if (!target.startsWith(evidenceFixtureRoot)) target = null;
    } else {
      const rel = clean === '/' ? 'index.html' : clean.replace(/^\/+/, '');
      target = path.resolve(resourcesRoot, rel);
      if (!target.startsWith(resourcesRoot)) target = null;
    }
    if (!target || !fs.existsSync(target) || fs.statSync(target).isDirectory()) {
      res.statusCode = target ? 404 : 403;
      res.end('Not found');
      return;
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

const edgeCandidates = [
  'C:\\Program Files (x86)\\Microsoft\\Edge\\Application\\msedge.exe',
  'C:\\Program Files\\Microsoft\\Edge\\Application\\msedge.exe',
];
const edgePath = edgeCandidates.find((candidate) => fs.existsSync(candidate));
const cdpPort = 9259;
const userData = path.join(process.env.TEMP ?? '.', `edge-qa-pdf-worker-${Date.now()}`);
const sleep = (ms) => new Promise((resolve) => setTimeout(resolve, ms));

async function waitForPageTarget() {
  for (let index = 0; index < 80; index++) {
    try {
      const list = await (await fetch(`http://127.0.0.1:${cdpPort}/json/list`)).json();
      const page = list.find((item) => item.type === 'page' && item.webSocketDebuggerUrl);
      if (page) return page;
    } catch { /* retry */ }
    await sleep(300);
  }
  throw new Error('EDGE_CDP_NOT_READY');
}

const server = createStaticServer();
let child;
let socket;
let configScriptId = null;

try {
  if (!fs.existsSync(path.join(resourcesRoot, 'main.js'))) {
    fail(`Built plugin missing at ${resourcesRoot}; run npm run office:ui:build first`);
  }
  if (!edgePath) fail('Microsoft Edge not found; browser benchmark cannot run');

  const port = await listen(server);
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
      const text = (message.params.args ?? []).map((arg) => arg.value ?? arg.description ?? '').join(' ');
      consoleErrors.push({ scope: activeScope, kind: `console.${message.params.type}`, text });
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
    fs.writeFileSync(path.join(outDir, filename), Buffer.from(shot.data, 'base64'));
  };

  await send('Page.enable');
  await send('Runtime.enable');
  await send('Log.enable');
  await send('Emulation.setDeviceMetricsOverride', { width: 1440, height: 1000, deviceScaleFactor: 1, mobile: false });

  async function navigate(config) {
    if (configScriptId) {
      await send('Page.removeScriptToEvaluateOnNewDocument', { identifier: configScriptId }).catch(() => undefined);
      configScriptId = null;
    }
    const added = await send('Page.addScriptToEvaluateOnNewDocument', {
      source: `window.__OPEN_ERP_OFFICE_CONFIG__ = ${JSON.stringify(config)};`,
    });
    configScriptId = added.identifier;
    await send('Page.navigate', { url: `http://127.0.0.1:${port}/index.html` });
    for (let index = 0; index < 120; index++) {
      if (await evalJs(`Boolean(document.querySelector('.op-office-root'))`)) return;
      await sleep(200);
    }
    throw new Error('OFFICE_ROOT_NOT_READY');
  }

  async function openPdf(url, fileName) {
    return evalJs(`(async () => {
      const wait = (ms) => new Promise((resolve) => setTimeout(resolve, ms));
      // Let the initial Angular render finish so its long tasks are not
      // attributed to the PDF open.
      await wait(800);
      await new Promise((resolve) => requestAnimationFrame(() => requestAnimationFrame(resolve)));
      window.__pdfMetricsActive = false;
      window.__pdfObserver?.disconnect();
      window.__pdfMetrics = { startedAt: performance.now(), longTasks: [], frameGaps: [], dropAt: 0 };
      window.__pdfMetricsActive = true;
      try {
        window.__pdfObserver = new PerformanceObserver((list) => {
          for (const entry of list.getEntries()) {
            window.__pdfMetrics.longTasks.push({ start: entry.startTime, duration: entry.duration, name: entry.name });
          }
        });
        window.__pdfObserver.observe({ entryTypes: ['longtask'] });
      } catch { /* longtask unsupported */ }
      let last = performance.now();
      const tick = (time) => {
        if (window.__pdfMetricsActive && window.__pdfMetrics.frameGaps.length < 4000) {
          window.__pdfMetrics.frameGaps.push(time - last);
          last = time;
          requestAnimationFrame(tick);
        }
      };
      requestAnimationFrame(tick);
      const resp = await fetch(${JSON.stringify(url)});
      if (!resp.ok) throw new Error('HTTP_' + resp.status + ' ' + ${JSON.stringify(url)});
      const file = new File([await resp.arrayBuffer()], ${JSON.stringify(fileName)});
      const transfer = new DataTransfer();
      transfer.items.add(file);
      window.__pdfMetrics.dropAt = performance.now();
      document.querySelector('.op-office-root').dispatchEvent(new DragEvent('drop', {
        dataTransfer: transfer, bubbles: true, cancelable: true,
      }));
      await wait(300);
      const wants = ${JSON.stringify(fileName)};
      for (let index = 0; index < 400; index++) {
        const current = document.querySelector('#office-pdf-canvas');
        if ((current && current.getAttribute('aria-label') === wants)
          || document.querySelector('.op-error, #office-pdf-error')) break;
        await wait(100);
      }
      await wait(900);
      const canvas = document.querySelector('#office-pdf-canvas');
      let pixels = null;
      if (canvas && canvas.width && canvas.height) {
        try {
          const width = Math.min(canvas.width, 320);
          const height = Math.min(canvas.height, 320);
          const data = canvas.getContext('2d').getImageData(0, 0, width, height).data;
          let nonWhite = 0;
          for (let index = 0; index < data.length; index += 4) {
            if (data[index] < 238 || data[index + 1] < 238 || data[index + 2] < 238) nonWhite++;
          }
          pixels = { scanned: width * height, nonWhite };
        } catch { pixels = null; }
      }
      const longTasks = window.__pdfMetrics.longTasks;
      const gaps = window.__pdfMetrics.frameGaps;
      const errorBox = document.querySelector('#office-pdf-error, .op-error');
      return {
        engine: document.querySelector('#office-pdf-stage')?.getAttribute('data-pdf-engine') ?? null,
        decrypt: document.querySelector('#office-pdf-stage')?.getAttribute('data-pdf-decrypt') ?? null,
        readyMs: Math.round(performance.now() - window.__pdfMetrics.startedAt),
        pageCount: Number(document.querySelector('.op-pdf-page-input')?.max ?? 0),
        dropAt: Math.round(window.__pdfMetrics.dropAt),
        longTaskCount: longTasks.length,
        longTasks,
        maxLongTaskMs: Math.round(longTasks.reduce((max, entry) => Math.max(max, entry.duration), 0) * 10) / 10,
        maxFrameGapMs: Math.round(gaps.reduce((max, value) => Math.max(max, value), 0) * 10) / 10,
        textRuns: document.querySelectorAll('.op-pdf-textrun').length,
        canvasCount: document.querySelectorAll('#office-pdf-canvas').length,
        canvas: canvas ? { width: canvas.width, height: canvas.height } : null,
        pixels,
        errorCode: document.querySelector('#office-pdf-error code, .op-error code')?.textContent?.trim() ?? '',
        errorMessage: errorBox?.querySelector('span')?.textContent?.trim() ?? errorBox?.textContent?.trim() ?? '',
        passwordPanel: Boolean(document.querySelector('#office-pdf-password')),
        passwordInputs: document.querySelectorAll('input[type=password]').length,
        storedPasswords: Object.keys(localStorage).filter((key) => /pass/i.test(key)).length
          + Object.keys(sessionStorage).filter((key) => /pass/i.test(key)).length,
        url: location.search,
      };
    })()`);
  }

  async function searchPdf(query) {
    return evalJs(`(async () => {
      const wait = (ms) => new Promise((resolve) => setTimeout(resolve, ms));
      const button = [...document.querySelectorAll('button')].find((item) => {
        const title = item.getAttribute('title') || '';
        return title === 'Tìm kiếm' || title === 'Search';
      });
      button?.click();
      await wait(200);
      const input = document.querySelector('.op-pdf-search-input');
      if (!input) return { opened: false };
      input.value = ${JSON.stringify(query)};
      input.dispatchEvent(new Event('input', { bubbles: true }));
      for (let index = 0; index < 200; index++) {
        if (!document.querySelector('#office-pdf-index-progress')) break;
        await wait(100);
      }
      await wait(400);
      return {
        opened: true,
        position: document.querySelector('.op-pdf-search-count')?.textContent?.trim() ?? '',
        marks: document.querySelectorAll('.op-pdf-textrun mark').length,
        hits: document.querySelectorAll('.op-pdf-hit').length,
      };
    })()`);
  }

  const fixtureUrl = (name) => `/samples/${name}`;
  const largeAvailable = fs.existsSync(largeFixture);
  const largeUrl = largeAvailable ? '/fixtures/word-real-proposal.pdf' : fixtureUrl('pdf-qa-multipage.pdf');
  const largeName = largeAvailable ? 'word-real-proposal.pdf' : 'pdf-qa-multipage.pdf';
  const report = {
    generatedAt: new Date().toISOString(),
    node: nodeCheck,
    browser: { fixture: largeName, fixtureBytes: fs.statSync(largeAvailable ? largeFixture : path.join(samplesRoot, 'pdf-qa-multipage.pdf')).size },
    worker: null,
    mainThread: null,
    encrypted: null,
    sizeLimit: null,
    consoleErrors,
  };

  activeScope = 'worker:large';
  await navigate({ pdfWorker: true });
  await openPdf(fixtureUrl('pdf-qa-multipage.pdf'), 'warmup.pdf');
  report.workerSearch = await searchPdf('Báo cáo');
  assert(report.workerSearch.opened, 'worker PDF search bar did not open');
  assert(report.workerSearch.hits > 0 && report.workerSearch.marks > 0, `worker text extraction/search failed: ${JSON.stringify(report.workerSearch)}`);
  report.worker = await openPdf(largeUrl, largeName);
  console.log('[browser] worker raw', report.worker);
  assert(report.worker.engine === 'client-worker', `worker engine expected client-worker, got ${report.worker.engine}`);
  assert(report.worker.canvasCount === 1 && report.worker.pixels?.nonWhite > 50, `worker render produced no pixels: ${JSON.stringify(report.worker)}`);
  assert(report.worker.textRuns > 0, `worker text layer empty: ${report.worker.textRuns}`);
  assert(report.worker.maxFrameGapMs < 400, `worker main-thread frame gap too high: ${report.worker.maxFrameGapMs}ms`);
  await capture('pdf-worker-large.png');
  console.log('[browser] worker large PASS', {
    engine: report.worker.engine, readyMs: report.worker.readyMs, maxLongTaskMs: report.worker.maxLongTaskMs,
    maxFrameGapMs: report.worker.maxFrameGapMs, textRuns: report.worker.textRuns,
  });

  activeScope = 'main-thread:large';
  await navigate({ pdfWorker: false });
  await openPdf(fixtureUrl('pdf-qa-multipage.pdf'), 'warmup.pdf');
  report.mainThread = await openPdf(largeUrl, largeName);
  console.log('[browser] main-thread raw', report.mainThread);
  assert(report.mainThread.engine === 'main-thread', `fallback engine expected main-thread, got ${report.mainThread.engine}`);
  assert(report.mainThread.canvasCount === 1 && report.mainThread.pixels?.nonWhite > 50, `main-thread render produced no pixels`);
  await capture('pdf-main-thread-large.png');
  console.log('[browser] main-thread large PASS', {
    engine: report.mainThread.engine, readyMs: report.mainThread.readyMs,
    maxLongTaskMs: report.mainThread.maxLongTaskMs, maxFrameGapMs: report.mainThread.maxFrameGapMs,
  });

  activeScope = 'encrypted';
  await navigate({ pdfWorker: true });
  report.encrypted = await openPdf(fixtureUrl('pdf-qa-encrypted.pdf'), 'pdf-qa-encrypted.pdf');
  assert(report.encrypted.errorCode === 'OFFICE_PDF_ENCRYPTED_REQUIRES_ENGINE', `encrypted error code mismatch: ${JSON.stringify(report.encrypted)}`);
  assert(!report.encrypted.errorMessage.includes('office.error.'), `encrypted message is a raw i18n key: ${report.encrypted.errorMessage}`);
  assert(report.encrypted.passwordPanel === false, 'password panel must stay hidden when no decrypt engine exists');
  assert(report.encrypted.decrypt === 'false', `decrypt capability expected false, got ${report.encrypted.decrypt}`);
  await capture('pdf-encrypted-controlled.png');
  console.log('[browser] encrypted controlled error PASS', {
    code: report.encrypted.errorCode, message: report.encrypted.errorMessage.slice(0, 80), passwordPanel: report.encrypted.passwordPanel,
  });

  activeScope = 'size-limit';
  // 1 MB is the supported minimum; the 5.5 MB fixture must be rejected before
  // the bytes are read, proving the old hardcoded 25 MB limit is configurable.
  await navigate({ pdfWorker: true, pdfMaxBytes: 1048576 });
  report.sizeLimit = await openPdf(largeUrl, largeName);
  assert(report.sizeLimit.errorMessage.includes('OFFICE_FILE_TOO_LARGE') || report.sizeLimit.errorCode.includes('OFFICE_FILE_TOO_LARGE'), `size limit error missing: ${JSON.stringify(report.sizeLimit)}`);
  assert(report.sizeLimit.canvasCount === 0, 'over-limit PDF must not open a canvas');
  await capture('pdf-size-limit-config.png');
  console.log('[browser] configurable size limit PASS', { error: report.sizeLimit.errorMessage.slice(0, 80) });

  activeScope = 'summary';
  assert(consoleErrors.length === 0, `console errors: ${JSON.stringify(consoleErrors.slice(0, 5))}`);
  report.comparison = {
    maxLongTaskMs: { worker: report.worker.maxLongTaskMs, mainThread: report.mainThread.maxLongTaskMs },
    maxFrameGapMs: { worker: report.worker.maxFrameGapMs, mainThread: report.mainThread.maxFrameGapMs },
    readyMs: { worker: report.worker.readyMs, mainThread: report.mainThread.readyMs },
  };
  report.result = 'PASS';
  fs.writeFileSync(path.join(outDir, 'qa-pdf-worker.json'), JSON.stringify(report, null, 2));
  console.log('\nG7 PDF worker QA PASS');
  console.log(JSON.stringify({ result: report.result, comparison: report.comparison, consoleErrors: consoleErrors.length, evidence: path.join(outDir, 'qa-pdf-worker.json') }, null, 2));
} finally {
  socket?.close();
  child?.kill();
  server.close();
}
process.exit(0);
