import { spawn } from 'node:child_process';
import fs from 'node:fs';
import http from 'node:http';
import path from 'node:path';

const edge = 'C:\\Program Files (x86)\\Microsoft\\Edge\\Application\\msedge.exe';
const port = 9274;
const resourcesDir = path.resolve('plugins/office-webapp/src/main/resources/META-INF/resources');
const samplesDir = path.resolve('plugins/office-webapp/web/samples');
const mime = { '.html': 'text/html; charset=utf-8', '.js': 'text/javascript; charset=utf-8', '.css': 'text/css; charset=utf-8', '.json': 'application/json; charset=utf-8', '.svg': 'image/svg+xml', '.png': 'image/png', '.xlsx': 'application/vnd.openxmlformats-officedocument.spreadsheetml.sheet' };
const server = http.createServer((req, res) => {
  const clean = decodeURIComponent((req.url ?? '/').split('?')[0]);
  const file = clean.startsWith('/samples/') ? path.join(samplesDir, clean.slice(9)) : path.join(resourcesDir, clean === '/' ? 'index.html' : clean.replace(/^\/+/, ''));
  if (!fs.existsSync(file) || fs.statSync(file).isDirectory()) { res.statusCode = 404; res.end('not found'); return; }
  res.setHeader('Content-Type', mime[path.extname(file)] ?? 'application/octet-stream');
  fs.createReadStream(file).pipe(res);
});
await new Promise((r) => server.listen(0, '127.0.0.1', r));
const url = `http://127.0.0.1:${server.address().port}/index.html`;
const userData = path.join(process.env.TEMP, `edge-review-hit-${Date.now()}`);
const sleep = (ms) => new Promise((r) => setTimeout(r, ms));
const child = spawn(edge, ['--headless=new', '--disable-gpu', '--hide-scrollbars', '--no-first-run', '--disable-extensions', `--remote-debugging-port=${port}`, `--user-data-dir=${userData}`, '--window-size=1280,800', 'about:blank'], { stdio: 'ignore' });
let target;
for (let i = 0; i < 60; i++) { try { const l = await (await fetch(`http://127.0.0.1:${port}/json/list`)).json(); target = l.find((x) => x.type === 'page' && x.webSocketDebuggerUrl); if (target) break; } catch {} await sleep(300); }
const socket = new WebSocket(target.webSocketDebuggerUrl);
let seq = 0; const pending = new Map();
socket.addEventListener('message', (e) => { const m = JSON.parse(e.data); if (m.id && pending.has(m.id)) { const p = pending.get(m.id); pending.delete(m.id); m.error ? p.reject(new Error(m.error.message)) : p.resolve(m.result); } });
await new Promise((r, j) => { socket.addEventListener('open', r); socket.addEventListener('error', j); });
const send = (method, params = {}) => new Promise((resolve, reject) => { const id = ++seq; pending.set(id, { resolve, reject }); socket.send(JSON.stringify({ id, method, params })); });
const evalJs = async (expr) => { const r = await send('Runtime.evaluate', { expression: expr, awaitPromise: true, returnByValue: true }); if (r.exceptionDetails) throw new Error(JSON.stringify(r.exceptionDetails)); return r.result?.value; };
await send('Page.enable'); await send('Runtime.enable');
await send('Emulation.setDeviceMetricsOverride', { width: 1280, height: 800, deviceScaleFactor: 1, mobile: false });
await send('Page.navigate', { url });
await sleep(2200);
await evalJs(`(async () => {
  const wait = (ms) => new Promise((r) => setTimeout(r, ms));
  const res = await fetch('/samples/sample-cf-dv.xlsx');
  const dt = new DataTransfer(); dt.items.add(new File([await res.arrayBuffer()], 'sample-cf-dv.xlsx'));
  document.querySelector('.op-start')?.dispatchEvent(new DragEvent('drop', { dataTransfer: dt, bubbles: true, cancelable: true }));
  for (let i = 0; i < 120; i++) { if (document.querySelector('.op-excel-grid, canvas')) break; await wait(200); }
  await wait(1000);
})()`);
// single-line ribbon
await evalJs(`document.querySelector('.op-ribbon-display-btn')?.click(); true`);
await sleep(250);
await evalJs(`document.querySelector('.op-popover button')?.click(); true`);
await sleep(400);
// Review tab
await evalJs(`[...document.querySelectorAll('.op-tab')].find((t) => (t.textContent || '').trim() === 'Xem lại')?.click(); true`);
await sleep(250);
const before = await evalJs(`(() => {
  const btns = [...document.querySelectorAll('.op-ribbon-excel button')].filter((b) => b.offsetParent !== null && !b.classList.contains('op-ribbon-display-btn'));
  return btns.map((b, i) => ({ i, title: (b.getAttribute('title') || b.getAttribute('aria-label') || b.textContent || '').trim(), rect: b.getBoundingClientRect().toJSON() }));
})()`);
console.log('BUTTONS', JSON.stringify(before.slice(0, 5)));
const b0 = before.find((b) => b.title.includes('Hiện bình luận')) ?? before[0];
const b1 = before.find((b) => b.title.includes('Bình luận trước')) ?? before[1];
await send('Input.dispatchMouseEvent', { type: 'mousePressed', x: b0.rect.left + b0.rect.width / 2, y: b0.rect.top + b0.rect.height / 2, button: 'left', clickCount: 1 });
await send('Input.dispatchMouseEvent', { type: 'mouseReleased', x: b0.rect.left + b0.rect.width / 2, y: b0.rect.top + b0.rect.height / 2, button: 'left', clickCount: 1 });
await sleep(120);
const afterButtons = await evalJs(`(() => [...document.querySelectorAll('.op-ribbon-excel button')].filter((x) => x.offsetParent !== null && !x.classList.contains('op-ribbon-display-btn')).map((x) => ({ title: (x.getAttribute('title') || x.getAttribute('aria-label') || x.textContent || '').trim(), data: x.getAttribute('data-id'), rect: x.getBoundingClientRect().toJSON() })))()`);
console.log('AFTER_BUTTONS', JSON.stringify(afterButtons.slice(0,4)));
const duplicates = await evalJs(`(() => [...document.querySelectorAll('.op-ribbon-excel button')].filter((x) => ((x.getAttribute('title') || x.getAttribute('aria-label') || x.textContent || '').trim()) === 'Bình luận sau').map((x) => ({ rect: x.getBoundingClientRect().toJSON(), offsetParent: Boolean(x.offsetParent), display: getComputedStyle(x).display, visibility: getComputedStyle(x).visibility, opacity: getComputedStyle(x).opacity, cls: x.className, parent: x.parentElement?.className })))()`);
console.log('DUPLICATES', JSON.stringify(duplicates));
const html = await evalJs(`[...document.querySelectorAll('.op-ribbon-excel button')].find((x) => ((x.getAttribute('title') || x.getAttribute('aria-label') || x.textContent || '').trim()) === 'Bình luận sau')?.outerHTML`);
console.log('HTML', html);
const hit = await evalJs(`(() => {
  const btns = [...document.querySelectorAll('.op-ribbon-excel button')].filter((b) => b.offsetParent !== null && !b.classList.contains('op-ribbon-display-btn'));
  const b = btns.find((x) => ((x.getAttribute('title') || x.getAttribute('aria-label') || x.textContent || '').trim()).includes('Bình luận trước'));
  if (!b) return { missing: true, count: btns.length };
  const r = b.getBoundingClientRect(); const x = r.left + r.width / 2; const y = r.top + r.height / 2;
  const el = document.elementFromPoint(x, y);
  return { count: btns.length, rect: r.toJSON(), hit: el ? { tag: el.tagName, cls: el.className, title: el.getAttribute?.('title'), buttonRect: el.closest('button')?.getBoundingClientRect().toJSON(), svgRect: el.getBoundingClientRect().toJSON(), pointer: getComputedStyle(el).pointerEvents, spanRect: el.parentElement?.getBoundingClientRect().toJSON(), spanPos: el.parentElement ? getComputedStyle(el.parentElement).position : null, spanTransform: el.parentElement ? getComputedStyle(el.parentElement).transform : null, buttonPos: el.closest('button') ? getComputedStyle(el.closest('button')).position : null, buttonTransform: el.closest('button') ? getComputedStyle(el.closest('button')).transform : null, path: (() => { const out=[]; let n=el; while(n && n!==document.body){ out.push(n.tagName+'.'+(n.className?.baseVal ?? n.className ?? '')+'[title='+(n.getAttribute?.('title')??'')+',data='+(n.getAttribute?.('data-id')??'')+']'); n=n.parentElement; } return out.slice(0,5).join(' < '); })() } : null, ok: Boolean(el && (el === b || b.contains(el))), right: r.right <= innerWidth + 1 };
})()`);
console.log('HIT', JSON.stringify(hit));
await sleep(400);
const hit2 = await evalJs(`(() => {
  const b = [...document.querySelectorAll('.op-ribbon-excel button')].filter((x) => x.offsetParent !== null).find((x) => ((x.getAttribute('title') || x.getAttribute('aria-label') || x.textContent || '').trim()).includes('Bình luận trước'));
  const r = b.getBoundingClientRect(); const el = document.elementFromPoint(r.left + r.width / 2, r.top + r.height / 2);
  return { ok: Boolean(el && (el === b || b.contains(el))), hit: el ? el.tagName + '.' + el.className : null };
})()`);
console.log('HIT_AFTER_400', JSON.stringify(hit2));
socket.close(); child.kill(); server.close(); process.exit(0);
