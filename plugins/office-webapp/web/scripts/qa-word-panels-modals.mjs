/**
 * Word shell QA gate: docked panels, overlay behaviour, URL round-trip, stacking tokens.
 *
 * Run with the bundle already built:
 *   node plugins/office-webapp/web/scripts/qa-word-panels-modals.mjs
 *
 * The gate drives the real bundle in headless Edge over CDP (same harness as
 * qa-word-web-365-parity.mjs) and asserts:
 *  1. every registry panel opens, docks next to the canvas with an 8 px gap and
 *     reserves exactly its own width (`--op-word-panel-w`),
 *  2. `?drawer=` round-trips only for panels declared `url: true`,
 *  3. Escape closes the active panel and clears the URL,
 *  4. below the dock breakpoint a scrim appears and closes the panel on click,
 *  5. the panel is full width with 40 px touch targets on a 390x844 phone,
 *  6. overlay z-indexes follow the --op-z-* token ladder,
 *  7. ribbon popovers stay inside the viewport,
 *  8. the Mail Merge pane walks its 4 wizard steps and syncs `?mergeStep=`.
 */
import { spawn } from 'node:child_process';
import fs from 'node:fs';
import http from 'node:http';
import net from 'node:net';
import path from 'node:path';

const here = path.dirname(new URL(import.meta.url).pathname.replace(/^\/([A-Za-z]:)/, '$1'));
const repoRoot = path.resolve(here, '../../../..');
const resourcesDir = path.resolve(repoRoot, 'plugins/office-webapp/src/main/resources/META-INF/resources');
const samplesDir = path.resolve(repoRoot, 'plugins/office-webapp/web/samples');
const evidenceDir = path.resolve(repoRoot, 'docs/sprints/sprint_12_office_webapp/08_testing/evidence');
const panelSource = path.resolve(repoRoot, 'plugins/office-webapp/web/src/app/core/office/word-panels.ts');
fs.mkdirSync(evidenceDir, { recursive: true });

const edge = 'C:\\Program Files (x86)\\Microsoft\\Edge\\Application\\msedge.exe';
const userData = path.join(process.env.TEMP ?? '.', 'edge-word-panels');
try { fs.rmSync(userData, { recursive: true, force: true }); } catch { /* locked */ }

const mimeTypes = {
  '.html': 'text/html; charset=utf-8',
  '.js': 'text/javascript; charset=utf-8',
  '.css': 'text/css; charset=utf-8',
  '.json': 'application/json; charset=utf-8',
  '.svg': 'image/svg+xml',
  '.png': 'image/png',
  '.woff2': 'font/woff2',
  '.docx': 'application/vnd.openxmlformats-officedocument.wordprocessingml.document',
};

function startStaticServer() {
  return new Promise((resolve) => {
    const server = http.createServer((req, res) => {
      const reqPath = decodeURIComponent((req.url || '/').split('?')[0]);
      const rel = reqPath === '/' ? 'index.html' : reqPath.replace(/^\/+/, '');
      const base = rel.startsWith('samples/') ? samplesDir : resourcesDir;
      const inner = rel.startsWith('samples/') ? rel.slice('samples/'.length) : rel;
      let full = path.join(base, inner);
      if (!full.startsWith(base) || !fs.existsSync(full) || fs.statSync(full).isDirectory()) {
        full = path.join(resourcesDir, 'index.html');
      }
      const ext = path.extname(full).toLowerCase();
      res.writeHead(200, { 'Content-Type': mimeTypes[ext] || 'application/octet-stream', 'Cache-Control': 'no-store' });
      fs.createReadStream(full).pipe(res);
    });
    server.listen(0, '127.0.0.1', () => resolve({ server, url: `http://127.0.0.1:${server.address().port}/index.html` }));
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

/** Parses the panel registry so the gate can never drift from the shipped shell. */
function readPanelRegistry() {
  const text = fs.readFileSync(panelSource, 'utf8');
  const defaultWidth = Number(/WORD_PANEL_WIDTH\s*=\s*(\d+)/.exec(text)?.[1] ?? 344);
  const panels = [];
  for (const match of text.matchAll(/\{\s*id:\s*'([^']+)',\s*width:\s*(WORD_PANEL_WIDTH|\d+),\s*(?:inset:\s*(\d+),\s*)?url:\s*(true|false)\s*\}/g)) {
    const width = match[2] === 'WORD_PANEL_WIDTH' ? defaultWidth : Number(match[2]);
    const inset = match[3] ? Number(match[3]) : 0;
    panels.push({ id: match[1], width, inset, reserve: width + inset, url: match[4] === 'true' });
  }
  return { defaultWidth, panels };
}

const sleep = (ms) => new Promise((resolve) => setTimeout(resolve, ms));
const { defaultWidth, panels } = readPanelRegistry();
const failures = [];
const check = (name, ok, detail = '') => {
  if (!ok) failures.push(`${name}${detail ? ` :: ${detail}` : ''}`);
  return ok;
};

const { server, url } = await startStaticServer();
const cdpPort = await getFreePort();
const child = spawn(edge, [
  '--headless=new', '--disable-gpu', '--hide-scrollbars', '--no-first-run', '--disable-extensions',
  '--no-default-browser-check', '--disable-features=msEdgeFirstRunExperience',
  `--remote-debugging-port=${cdpPort}`, `--user-data-dir=${userData}`, '--window-size=1440,900', 'about:blank',
], { stdio: 'ignore' });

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
  if (msg.method === 'Page.javascriptDialogOpening') void send('Page.handleJavaScriptDialog', { accept: true });
  if (msg.method === 'Runtime.exceptionThrown') {
    pageErrors.push(msg.params?.exceptionDetails?.exception?.description ?? msg.params?.exceptionDetails?.text ?? 'exception');
  }
  if (msg.method === 'Runtime.consoleAPICalled' && msg.params?.type === 'error') {
    consoleErrors.push((msg.params?.args ?? []).map((a) => a.value ?? a.description ?? '').join(' '));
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

function send(method, params = {}) {
  return new Promise((resolve, reject) => {
    const id = ++seq;
    pending.set(id, { resolve, reject });
    socket.send(JSON.stringify({ id, method, params }));
  });
}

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

const setViewport = (width, height, mobile = false) =>
  send('Emulation.setDeviceMetricsOverride', { width, height, deviceScaleFactor: 1, mobile });

await send('Page.enable');
await send('Runtime.enable');
await send('Emulation.setFocusEmulationEnabled', { enabled: true });
await setViewport(1440, 900);
await send('Page.navigate', { url });
await sleep(1500);

const helpers = `
  window.__qa = {
    openDrawer(id) {
      history.replaceState(history.state, '', '/?ribbon=classic' + (id ? '&drawer=' + id : ''));
      window.dispatchEvent(new PopStateEvent('popstate'));
    },
    panel() {
      const nodes = [...document.querySelectorAll('aside.op-comments-panel, .op-erp-drawer, .op-info-drawer')]
        .map((el) => ({ el, r: el.getBoundingClientRect() }))
        .filter((x) => x.r.width > 0 && x.r.height > 0);
      return nodes.length ? nodes[nodes.length - 1] : null;
    },
    main() { return document.querySelector('main.op-workspace'); },
    stage() { return document.querySelector('.op-word-stage'); },
    hasCloseAffordance(panel) {
      return [...panel.querySelectorAll('button')].some((b) =>
        (b.textContent || '').trim().length > 0 || b.getAttribute('aria-label') || b.getAttribute('title') || b.querySelector('svg'));
    },
  };
  true;
`;

const loadDoc = async () => {
  await evalExpr(`(async () => {
    const wait = (ms) => new Promise((r) => setTimeout(r, ms));
    const res = await fetch('/samples/sample.docx');
    const buf = await res.arrayBuffer();
    const dt = new DataTransfer();
    dt.items.add(new File([buf], 'sample.docx'));
    document.querySelector('.op-start')?.dispatchEvent(new DragEvent('drop', { dataTransfer: dt, bubbles: true, cancelable: true }));
    for (let i = 0; i < 120; i++) {
      if (document.querySelector('.op-word-stage')?.getAttribute('data-settled') === 'true') break;
      await wait(200);
    }
    await wait(400);
    return true;
  })()`);
  await evalExpr(helpers);
};

await loadDoc();

// 1 + 2. Docked geometry and ?drawer= round-trip for every URL-addressable panel.
// Selection-only panes (arrange / insertTable / splitCells / formatPicture) are asserted to stay
// out of the URL instead of being opened, because they close themselves without a target object.
const geometry = await evalExpr(`(async () => {
  const wait = (ms) => new Promise((r) => setTimeout(r, ms));
  const specs = ${JSON.stringify(panels)};
  const rows = [];
  for (const spec of specs) {
    window.__qa.openDrawer(spec.id);
    await wait(280);
    const main = window.__qa.main();
    const panel = window.__qa.panel();
    const stage = window.__qa.stage();
    const padRight = main ? parseFloat(getComputedStyle(main).paddingRight) || 0 : 0;
    rows.push({
      id: spec.id,
      url: spec.url,
      rendered: Boolean(panel),
      panelW: panel ? Math.round(panel.r.width) : 0,
      padRight: Math.round(padRight),
      flushRight: panel && main ? Math.abs(panel.r.right - main.getBoundingClientRect().right) <= 1 : null,
      canvasGap: panel && stage ? Math.round(panel.r.left - stage.getBoundingClientRect().right) : null,
      stageRight: stage ? Math.round(stage.getBoundingClientRect().right) : null,
      stageClass: stage ? stage.className : null,
      mainRight: main ? Math.round(main.getBoundingClientRect().right) : null,
      drawer: new URL(location.href).searchParams.get('drawer'),
      activeId: main ? main.getAttribute('data-panel') : null,
      cssVar: main ? getComputedStyle(main).getPropertyValue('--op-word-panel-w').trim() : '',
      hasClose: panel ? window.__qa.hasCloseAffordance(panel.el) : false,
    });
  }
  return rows;
})()`);

for (const row of geometry) {
  const spec = panels.find((p) => p.id === row.id);
  const expected = spec?.width ?? defaultWidth;
  const expectedReserve = spec?.reserve ?? defaultWidth;
  if (!row.url) {
    check(`panel ${row.id} stays out of url state`, !row.rendered && row.drawer === null, JSON.stringify(row));
    continue;
  }
  check(`panel ${row.id} renders`, row.rendered, `panelW=${row.panelW}`);
  if (!row.rendered) continue;
  check(`panel ${row.id} width`, Math.abs(row.panelW - expected) <= 1, `got ${row.panelW} want ${expected}`);
  check(`panel ${row.id} reserve follows registry`, Math.abs(row.padRight - (expectedReserve + 8)) <= 1, `padding ${row.padRight} want ${expectedReserve + 8}`);
  if (!spec?.inset) check(`panel ${row.id} docked flush right`, row.flushRight === true, `flushRight ${row.flushRight}`);
  check(`panel ${row.id} 8px canvas gutter`, row.canvasGap !== null && Math.abs(row.canvasGap - 8) <= 1, `gap ${row.canvasGap}`);
  check(`panel ${row.id} css var`, row.cssVar === `${expectedReserve}px`, `var ${row.cssVar} want ${expectedReserve}px`);
  check(`panel ${row.id} active id`, row.activeId === row.id, `data-panel ${row.activeId}`);
  check(`panel ${row.id} close affordance`, row.hasClose, 'no labelled close button');
  check(`panel ${row.id} url round-trip`, row.drawer === row.id, `drawer ${row.drawer}`);
}

await evalExpr(`(async () => { window.__qa.openDrawer('settings'); await new Promise((r) => setTimeout(r, 300)); return true; })()`);
await snap('word-panels-dock-1440.png');

// 3. Escape closes the panel and clears the URL.
const escapeResult = await evalExpr(`(async () => {
  const wait = (ms) => new Promise((r) => setTimeout(r, ms));
  window.__qa.openDrawer('comments');
  await wait(320);
  const before = new URL(location.href).searchParams.get('drawer');
  document.dispatchEvent(new KeyboardEvent('keydown', { key: 'Escape', bubbles: true, cancelable: true }));
  await wait(320);
  const main = window.__qa.main();
  return {
    before,
    drawer: new URL(location.href).searchParams.get('drawer'),
    activeId: main ? main.getAttribute('data-panel') : null,
    visible: Boolean(window.__qa.panel()),
  };
})()`);
check('escape closes panel', !escapeResult.visible && escapeResult.activeId === null, JSON.stringify(escapeResult));
check('escape clears drawer url', escapeResult.drawer === null, `drawer ${escapeResult.drawer}`);

// 4. Overlay mode below the dock breakpoint: scrim + outside click.
await setViewport(1024, 800);
await sleep(400);
const overlay = await evalExpr(`(async () => {
  const wait = (ms) => new Promise((r) => setTimeout(r, ms));
  window.__qa.openDrawer('stylesPane');
  await wait(340);
  const scrim = document.querySelector('.op-panel-scrim');
  const panel = window.__qa.panel();
  const scrimZ = scrim ? Number(getComputedStyle(scrim).zIndex) : -1;
  const panelZ = panel ? Number(getComputedStyle(panel.el).zIndex) : -1;
  const shot = { hasScrim: Boolean(scrim), scrimZ, panelZ };
  scrim?.dispatchEvent(new PointerEvent('pointerdown', { bubbles: true }));
  scrim?.click();
  await wait(340);
  return {
    ...shot,
    closedByScrim: !window.__qa.panel(),
    drawer: new URL(location.href).searchParams.get('drawer'),
  };
})()`);
check('overlay scrim present', overlay.hasScrim, JSON.stringify(overlay));
check('scrim below panel', overlay.hasScrim && overlay.scrimZ < overlay.panelZ, `scrim ${overlay.scrimZ} panel ${overlay.panelZ}`);
check('scrim click closes panel', overlay.closedByScrim && overlay.drawer === null, JSON.stringify(overlay));
await evalExpr(`(async () => { window.__qa.openDrawer('settings'); await new Promise((r) => setTimeout(r, 300)); return true; })()`);
await snap('word-panels-overlay-1024.png');

// 5. Phone: full-width pane, no horizontal overflow, 40 px touch targets.
await setViewport(390, 844, true);
await sleep(450);
const phone = await evalExpr(`(async () => {
  const wait = (ms) => new Promise((r) => setTimeout(r, ms));
  window.__qa.openDrawer('settings');
  await wait(420);
  const panel = window.__qa.panel();
  const buttons = panel ? [...panel.el.querySelectorAll('button')].map((b) => Math.round(b.getBoundingClientRect().height)) : [];
  const main = window.__qa.main();
  return {
    panelW: panel ? Math.round(panel.r.width) : 0,
    viewport: window.innerWidth,
    scrollW: document.documentElement.scrollWidth,
    hasScrim: Boolean(document.querySelector('.op-panel-scrim')),
    minButtonH: buttons.length ? Math.min(...buttons) : 0,
    buttons: buttons.length,
    reserve: main ? Math.round(parseFloat(getComputedStyle(main).paddingRight) || 0) : -1,
  };
})()`);
check('phone panel full width', Math.abs(phone.panelW - phone.viewport) <= 1, `panel ${phone.panelW} viewport ${phone.viewport}`);
check('phone no horizontal overflow', phone.scrollW <= phone.viewport + 1, `scrollW ${phone.scrollW}`);
check('phone scrim', phone.hasScrim, 'missing scrim');
check('phone touch targets', phone.minButtonH >= 40, `min ${phone.minButtonH} of ${phone.buttons}`);
await snap('word-panels-mobile-390x844.png');
await setViewport(1440, 900);
await sleep(400);

// 6. z-index ladder from the token declarations.
const stacking = await evalExpr(`(() => {
  const root = document.querySelector('.op-office-root') || document.documentElement;
  const style = getComputedStyle(root);
  const token = (name) => Number((style.getPropertyValue(name) || '').trim() || NaN);
  const order = ['--op-z-scrim', '--op-z-panel', '--op-z-nav', '--op-z-mini-toolbar', '--op-z-context', '--op-z-ribbon-overlay',
    '--op-z-backstage', '--op-z-menu', '--op-z-popover', '--op-z-toast', '--op-z-present'];
  const values = order.map((name) => [name, token(name)]);
  const monotonic = values.every(([, v], i) => Number.isFinite(v) && (i === 0 || v > values[i - 1][1]));
  return { values, monotonic };
})()`);
check('z-index token ladder', stacking.monotonic, JSON.stringify(stacking.values));
check('toast above popover', (stacking.values.find(([n]) => n === '--op-z-toast')?.[1] ?? 0) > (stacking.values.find(([n]) => n === '--op-z-popover')?.[1] ?? 0), JSON.stringify(stacking.values));

// 7. Ribbon popover stays inside the viewport and scrolls instead of clipping.
const popover = await evalExpr(`(async () => {
  const wait = (ms) => new Promise((r) => setTimeout(r, ms));
  const button = document.querySelector('[data-id="bordersMenu"], [data-id="fontColor"], [data-id="highlight"]');
  button?.click();
  await wait(320);
  const pop = document.querySelector('.op-popover');
  if (!pop) return { opened: false };
  const r = pop.getBoundingClientRect();
  const style = getComputedStyle(pop);
  const result = {
    opened: true,
    top: Math.round(r.top),
    bottom: Math.round(r.bottom),
    left: Math.round(r.left),
    right: Math.round(r.right),
    vh: window.innerHeight,
    vw: window.innerWidth,
    overflowY: style.maxHeight !== 'none' ? style.overflowY : 'auto',
  };
  document.dispatchEvent(new KeyboardEvent('keydown', { key: 'Escape', bubbles: true }));
  await wait(150);
  return result;
})()`);
if (popover.opened) {
  check('popover fits viewport vertically', popover.top >= -1 && popover.bottom <= popover.vh + 1, JSON.stringify(popover));
  check('popover fits viewport horizontally', popover.left >= -1 && popover.right <= popover.vw + 1, JSON.stringify(popover));
  check('popover scrollable', popover.overflowY === 'auto' || popover.overflowY === 'scroll', JSON.stringify(popover));
}

// 8. Mail Merge wizard steps and ?mergeStep= round-trip.
const merge = await evalExpr(`(async () => {
  const wait = (ms) => new Promise((r) => setTimeout(r, ms));
  window.__qa.openDrawer('mailMerge');
  await wait(400);
  const panel = [...document.querySelectorAll('aside')].find((el) => el.querySelector('.op-merge-steps'));
  if (!panel) return { opened: false };
  const steps = [...panel.querySelectorAll('.op-merge-step')].length;
  const visited = [];
  for (let i = 0; i < 3; i++) {
    panel.querySelector('.op-merge-nav button:last-child')?.click();
    await wait(300);
    visited.push({
      url: new URL(location.href).searchParams.get('mergeStep'),
      active: panel.querySelector('.op-merge-step-active')?.getAttribute('aria-selected'),
      rawKey: /office\\./.test(panel.textContent || ''),
      navLabel: (panel.querySelector('.op-merge-nav')?.textContent || '').replace(/\\s+/g, ' ').trim(),
    });
  }
  const nextDisabled = panel.querySelector('.op-merge-nav button:last-child')?.disabled;
  return { opened: true, steps, visited, nextDisabled };
})()`);
check('mail merge wizard renders 4 steps', merge.opened && merge.steps === 4, JSON.stringify(merge));
if (merge.opened) {
  check('mail merge step url sync', merge.visited.map((v) => v.url).join(',') === '2,3,4', JSON.stringify(merge.visited));
  check('mail merge single active step', merge.visited.every((v) => v.active === 'true'), JSON.stringify(merge.visited));
  check('mail merge no raw i18n keys', merge.visited.every((v) => !v.rawKey), JSON.stringify(merge.visited));
  check('mail merge next disabled at end', merge.nextDisabled === true, `disabled ${merge.nextDisabled}`);
}
await snap('word-mailmerge-wizard.png');

// 9. Ribbon tabs keep their full command sets with Draw/Design depth.
const ribbon = await evalExpr(`(async () => {
  const wait = (ms) => new Promise((r) => setTimeout(r, ms));
  window.__qa.openDrawer(null);
  await wait(260);
  const tab = (name) => [...document.querySelectorAll('.op-tab')].find((el) => el.textContent.trim() === name);
  const read = () => [...document.querySelectorAll('.op-ribbon-word .op-rb-group')].map((g) => ({
    ids: [...g.querySelectorAll('[data-id]')].map((el) => el.getAttribute('data-id')),
    clip: g.scrollWidth > g.clientWidth + 1,
  }));
  const out = {};
  for (const name of ['Vẽ', 'Thiết kế']) {
    tab(name)?.click();
    await wait(360);
    out[name] = read();
  }
  return out;
})()`);
check('draw tab groups', Array.isArray(ribbon['Vẽ']) && ribbon['Vẽ'].length === 3, `groups ${ribbon['Vẽ']?.length}`);
check('draw selection group', (ribbon['Vẽ']?.[1]?.ids ?? []).join(',') === 'drawSelect,lassoSelect', JSON.stringify(ribbon['Vẽ']?.[1]?.ids));
check('design tab groups', Array.isArray(ribbon['Thiết kế']) && ribbon['Thiết kế'].length === 3, `groups ${ribbon['Thiết kế']?.length}`);
check('design style gallery', JSON.stringify(ribbon['Thiết kế']?.[1]?.ids ?? []) === '["styles"]', JSON.stringify(ribbon['Thiết kế']?.[1]?.ids));
check('ribbon groups not clipped', [...(ribbon['Vẽ'] ?? []), ...(ribbon['Thiết kế'] ?? [])].every((g) => !g.clip), 'a group clips its content');

check('no page errors', pageErrors.length === 0, pageErrors.join(' | '));
check('no console errors', consoleErrors.length === 0, consoleErrors.join(' | '));

const report = {
  generatedAt: new Date().toISOString(),
  viewport: 1440,
  panels: panels.length,
  geometry,
  escape: escapeResult,
  overlay,
  phone,
  stacking,
  popover,
  merge,
  ribbon,
  pageErrors,
  consoleErrors,
  failures,
  pass: failures.length === 0,
};
fs.writeFileSync(path.join(evidenceDir, 'word-panels-modals-report.json'), JSON.stringify(report, null, 2) + '\n');

console.log(`panels checked: ${geometry.length}`);
console.log(`overlay: ${JSON.stringify(overlay)}`);
console.log(`phone: ${JSON.stringify(phone)}`);
console.log(`stacking: ${JSON.stringify(stacking.values)}`);
console.log(`merge: steps=${merge.steps} urls=${(merge.visited ?? []).map((v) => v.url).join(',')}`);
if (failures.length) {
  console.error('\nword panel gate FAILED:');
  for (const failure of failures) console.error(` - ${failure}`);
} else {
  console.log('\nword panel gate PASS');
}

socket.close();
child.kill();
server.close();
process.exit(failures.length ? 1 : 0);
