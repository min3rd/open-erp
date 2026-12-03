/**
 * Supplemental Word QA: sub-range formatting with a real mouse drag.
 *
 * The synthetic Range in qa-word-authoring-e2e is not stable because Angular's
 * selectionchange re-render replaces the selected text node and collapses a
 * programmatic range. This gate drives the browser's own selection path
 * (CDP mouse press/move/release) and applies Ctrl+B / Ctrl+I.
 *
 *   node scripts/qa-word-subrange-real.mjs
 * Starts its own static server (or uses OFFICE_QA_URL when supplied).
 */
import { spawn } from 'node:child_process';
import fs from 'node:fs';
import http from 'node:http';
import path from 'node:path';

const edge = 'C:\\Program Files (x86)\\Microsoft\\Edge\\Application\\msedge.exe';
const port = 9273;
const configuredUrl = process.env.OFFICE_QA_URL ?? '';
const evidenceDir = path.resolve('docs/sprints/sprint_12_office_webapp/08_testing/evidence');
const resourcesDir = path.resolve('plugins/office-webapp/src/main/resources/META-INF/resources');
const samplesDir = path.resolve('plugins/office-webapp/web/samples');
const mime = {
  '.html': 'text/html; charset=utf-8', '.js': 'text/javascript; charset=utf-8',
  '.css': 'text/css; charset=utf-8', '.json': 'application/json; charset=utf-8',
  '.svg': 'image/svg+xml', '.png': 'image/png', '.docx': 'application/vnd.openxmlformats-officedocument.wordprocessingml.document',
};
const server = http.createServer((req, res) => {
  const clean = decodeURIComponent((req.url ?? '/').split('?')[0]);
  const file = clean.startsWith('/samples/')
    ? path.join(samplesDir, clean.slice('/samples/'.length))
    : path.join(resourcesDir, clean === '/' ? 'index.html' : clean.replace(/^\/+/, ''));
  if (!fs.existsSync(file) || fs.statSync(file).isDirectory()) { res.statusCode = 404; res.end('not found'); return; }
  res.setHeader('Content-Type', mime[path.extname(file)] ?? 'application/octet-stream');
  fs.createReadStream(file).pipe(res);
});
await new Promise((resolve) => server.listen(0, '127.0.0.1', resolve));
const webPort = server.address().port;
const url = configuredUrl || `http://127.0.0.1:${webPort}/index.html`;
const userData = path.join(process.env.TEMP ?? '.', `edge-word-subrange-${Date.now()}`);
const sleep = (ms) => new Promise((resolve) => setTimeout(resolve, ms));
const errors = [];

const child = spawn(edge, [
  '--headless=new', '--disable-gpu', '--hide-scrollbars', '--no-first-run', '--disable-extensions',
  '--no-default-browser-check', `--remote-debugging-port=${port}`, `--user-data-dir=${userData}`,
  '--window-size=1440,1000', 'about:blank',
], { stdio: 'ignore' });

let target;
for (let attempt = 0; attempt < 60; attempt++) {
  try {
    const list = await (await fetch(`http://127.0.0.1:${port}/json/list`)).json();
    target = list.find((item) => item.type === 'page' && item.webSocketDebuggerUrl);
    if (target) break;
  } catch { /* wait */ }
  await sleep(300);
}
const socket = new WebSocket(target.webSocketDebuggerUrl);
let counter = 0;
const pending = new Map();
socket.addEventListener('message', (event) => {
  const message = JSON.parse(event.data);
  if (message.method === 'Runtime.exceptionThrown') errors.push(message.params?.exceptionDetails?.exception?.description ?? message.params?.exceptionDetails?.text ?? 'exception');
  if (message.method === 'Runtime.consoleAPICalled' && message.params?.type === 'error') errors.push((message.params.args ?? []).map((arg) => arg.value ?? arg.description ?? '').join(' '));
  if (message.id && pending.has(message.id)) {
    const { resolve, reject } = pending.get(message.id);
    pending.delete(message.id);
    if (message.error) reject(new Error(message.error.message));
    else resolve(message.result);
  }
});
await new Promise((resolve, reject) => { socket.addEventListener('open', resolve); socket.addEventListener('error', reject); });
const send = (method, params = {}) => new Promise((resolve, reject) => {
  const id = ++counter;
  pending.set(id, { resolve, reject });
  socket.send(JSON.stringify({ id, method, params }));
});
const evalJs = async (expression) => {
  const result = await send('Runtime.evaluate', { expression, awaitPromise: true, returnByValue: true });
  if (result.exceptionDetails) throw new Error(result.exceptionDetails.exception?.description ?? result.exceptionDetails.text ?? 'EVAL_ERROR');
  return result.result?.value;
};

try {
  await send('Page.enable');
  await send('Runtime.enable');
  await send('Emulation.setDeviceMetricsOverride', { width: 1440, height: 1000, deviceScaleFactor: 1, mobile: false });
  await send('Page.navigate', { url });
  await sleep(2200);
  await evalJs(`(async () => {
    const wait = (ms) => new Promise((resolve) => setTimeout(resolve, ms));
    const response = await fetch('/samples/sample.docx');
    if (!response.ok) throw new Error('SAMPLE_FETCH_FAILED_' + response.status);
    const transfer = new DataTransfer();
    transfer.items.add(new File([await response.arrayBuffer()], 'sample.docx'));
    document.querySelector('.op-start')?.dispatchEvent(new DragEvent('drop', { dataTransfer: transfer, bubbles: true, cancelable: true }));
    for (let i = 0; i < 150; i++) {
      if (document.querySelector('.op-word-stage')?.getAttribute('data-settled') === 'true') break;
      await wait(200);
    }
    await wait(400);
  })()`);

  const rect = await evalJs(`(() => {
    const r = document.querySelector('.op-word-p[data-paragraph="2"]').getBoundingClientRect();
    return { x: r.left + 1, y: r.top + Math.min(18, r.height / 2), x2: r.left + Math.min(110, r.width - 4) };
  })()`);
  await send('Input.dispatchMouseEvent', { type: 'mousePressed', x: rect.x, y: rect.y, button: 'left', clickCount: 1 });
  for (let step = 1; step <= 10; step++) {
    await send('Input.dispatchMouseEvent', { type: 'mouseMoved', x: rect.x + ((rect.x2 - rect.x) * step) / 10, y: rect.y, button: 'left', buttons: 1 });
    await sleep(15);
  }
  await send('Input.dispatchMouseEvent', { type: 'mouseReleased', x: rect.x2, y: rect.y, button: 'left', clickCount: 1 });
  await sleep(250);
  const selected = await evalJs(`window.getSelection()?.toString() ?? ''`);
  if (!selected.trim()) throw new Error('SELECTION_EMPTY');

  for (const key of [{ key: 'b', code: 'KeyB', vk: 66 }, { key: 'i', code: 'KeyI', vk: 73 }]) {
    await send('Input.dispatchKeyEvent', { type: 'keyDown', modifiers: 2, key: key.key, code: key.code, windowsVirtualKeyCode: key.vk });
    await send('Input.dispatchKeyEvent', { type: 'keyUp', modifiers: 2, key: key.key, code: key.code, windowsVirtualKeyCode: key.vk });
    await sleep(150);
  }

  const check = await evalJs(`(() => {
    const spans = [...document.querySelectorAll('.op-word-p[data-paragraph="2"] span')].filter((s) => (s.textContent || '').length > 0);
    const weights = spans.map((s) => Number(getComputedStyle(s).fontWeight));
    const styles = spans.map((s) => getComputedStyle(s).fontStyle);
    return {
      spanCount: spans.length,
      boldCount: weights.filter((w) => w >= 600).length,
      plainCount: weights.filter((w) => w < 600).length,
      italicCount: styles.filter((s) => s === 'italic').length,
      spans: spans.map((s) => ({ text: s.textContent.slice(0, 18), weight: getComputedStyle(s).fontWeight, style: getComputedStyle(s).fontStyle })),
    };
  })()`);
  const passed = check.spanCount >= 2 && check.boldCount >= 1 && check.plainCount >= 1 && check.italicCount >= 1 && errors.length === 0;
  const report = { date: new Date().toISOString(), url, selected, check, errors, result: passed ? 'PASS' : 'FAIL' };
  fs.mkdirSync(evidenceDir, { recursive: true });
  fs.writeFileSync(path.join(evidenceDir, 'word-subrange-real-input.json'), JSON.stringify(report, null, 2));
  const shot = await send('Page.captureScreenshot', { format: 'png' });
  fs.writeFileSync(path.join(evidenceDir, 'word-subrange-real-input.png'), Buffer.from(shot.data, 'base64'));
  console.log(JSON.stringify(report, null, 2));
  process.exitCode = passed ? 0 : 1;
} finally {
  socket.close();
  child.kill();
  server.close();
}
