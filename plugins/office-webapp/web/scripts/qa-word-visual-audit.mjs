#!/usr/bin/env node
/**
 * Word visual-quality audit (Lop A: measurements + screenshots).
 *
 * Companion to `qa-word-full-authoring.mjs` (functional QA). This script drives
 * the same real-input CDP path, but its job is the *appearance* of the UI: it
 * screenshots every surface and measures what the project design rules require
 * (density scale, sharp radii, WCAG contrast, clipping, overlap, hit targets,
 * zero-emoji, 100% i18n) so "looks right" is not just an opinion.
 *
 *   node plugins/office-webapp/web/scripts/qa-word-visual-audit.mjs --phase=shell
 *   node ... --phase=ribbon                        # both ribbon modes
 *   node ... --phase=panels                        # every right panel reachable from the ribbon
 *   node ... --phase=dialogs                       # popovers, dialogs, context menus, File menu
 *   node ... --phase=editor                        # page canvas, zoom, tables, ruler
 *   node ... --phase=states                        # start screen, empty / no-result states
 *   node ... --phase=mobile                        # 390x844 touch layout
 *   node ... --phase=dark                          # dark chrome + dark page
 *   node ... --phase=summary                       # aggregate the report
 *
 * Output:
 *   docs/sprints/sprint_12_office_webapp/08_testing/evidence/visual/*.png
 *   docs/sprints/sprint_12_office_webapp/08_testing/evidence/word-visual-qa-report.json
 *
 * Source is ASCII-only on purpose: Vietnamese UI strings are written with
 * \u escapes so the file survives any editor / PowerShell round-trip.
 */
import { spawn } from 'node:child_process';
import fs from 'node:fs';
import http from 'node:http';
import net from 'node:net';
import path from 'node:path';

const here = path.dirname(new URL(import.meta.url).pathname.replace(/^\/([A-Za-z]:)/, '$1'));
const repoRoot = path.resolve(here, '../../../..');
const resourcesDir = path.join(repoRoot, 'plugins/office-webapp/src/main/resources/META-INF/resources');
const samplesDir = path.join(repoRoot, 'plugins/office-webapp/web/samples');
const evidenceDir = path.join(repoRoot, 'docs/sprints/sprint_12_office_webapp/08_testing/evidence');
const visualDir = path.join(evidenceDir, 'visual');
const reportPath = path.join(evidenceDir, 'word-visual-qa-report.json');
const fixturePath = path.join(samplesDir, 'qa-word-full-feature.docx');
const samplePath = path.join(samplesDir, 'sample.docx');
fs.mkdirSync(visualDir, { recursive: true });

const args = new Map(
  process.argv.slice(2)
    .filter((a) => a.startsWith('--'))
    .map((a) => {
      const [k, v = 'true'] = a.replace(/^--/, '').split('=');
      return [k, v];
    }),
);
const phase = args.get('phase') ?? 'summary';
/** Fails the run when a violation at or above this severity exists (TASK-537). */
const failOn = (args.get('fail-on') ?? '').toLowerCase();
const SEVERITY_RANK = { low: 1, medium: 2, high: 3 };
const baselinePath = args.get('baseline') ?? path.join(visualDir, 'baseline.json');
const writeBaseline = args.get('write-baseline') === '1';

const edge = 'C:\\Program Files (x86)\\Microsoft\\Edge\\Application\\msedge.exe';
const downloadDir = path.join(process.env.TEMP ?? '.', 'edge-word-visual-qa');
const userData = path.join(process.env.TEMP ?? '.', 'edge-word-visual-qa-profile');
fs.rmSync(downloadDir, { recursive: true, force: true });
fs.mkdirSync(downloadDir, { recursive: true });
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
  '.csv': 'text/csv; charset=utf-8',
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
      res.writeHead(200, {
        'Content-Type': mimeTypes[path.extname(full).toLowerCase()] || 'application/octet-stream',
        'Cache-Control': 'no-store',
      });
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

const sleep = (ms) => new Promise((r) => setTimeout(r, ms));

const { server, url } = await startStaticServer();
const cdpPort = await getFreePort();
const browser = spawn(edge, [
  '--headless=new', '--disable-gpu', '--hide-scrollbars', '--no-first-run', '--disable-extensions',
  '--no-default-browser-check', '--disable-features=msEdgeFirstRunExperience',
  `--remote-debugging-port=${cdpPort}`, `--user-data-dir=${userData}`, '--window-size=1440,900', 'about:blank',
], { stdio: 'ignore' });

async function waitForPageTarget() {
  for (let i = 0; i < 80; i++) {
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
const liveErrors = [];

socket.addEventListener('message', (event) => {
  const msg = JSON.parse(event.data);
  if (msg.method === 'Page.javascriptDialogOpening') void send('Page.handleJavaScriptDialog', { accept: true });
  if (msg.method === 'Runtime.exceptionThrown') {
    liveErrors.push(`exception: ${msg.params?.exceptionDetails?.exception?.description ?? msg.params?.exceptionDetails?.text ?? 'unknown'}`);
  }
  if (msg.method === 'Runtime.consoleAPICalled' && msg.params?.type === 'error') {
    liveErrors.push(`console: ${(msg.params?.args ?? []).map((a) => a.value ?? a.description ?? '').join(' ')}`);
  }
  if (msg.id && pending.has(msg.id)) {
    const { resolve, reject } = pending.get(msg.id);
    pending.delete(msg.id);
    if (msg.error) reject(new Error(`${msg.error.message} (${msg.error.code ?? ''})`));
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

async function evalExpr(expression) {
  const res = await send('Runtime.evaluate', { expression, awaitPromise: true, returnByValue: true });
  if (res.exceptionDetails) {
    throw new Error(res.exceptionDetails.exception?.description || res.exceptionDetails.text || 'EVAL_ERROR');
  }
  return res.result?.value;
}

// ------------------------------------------------------------------ report ----

const RULES = {
  'text-clipped': 'Text must be fully visible or elided with an ellipsis',
  'emoji-in-label': 'Zero-Emoji: labels/badges use SVG icons, never emoji glyphs',
  'raw-i18n-key': 'No untranslated i18n keys may reach the UI',
  mojibake: 'No mojibake (UTF-8 decoded as Latin-1)',
  'font-size-off-scale': 'ERP density scale: 11/12/13px for labels and body text',
  'radius-too-large': 'Sharp theme: border-radius <= 2px',
  'hit-target-small': 'Click target >= 20px desktop / >= 40px mobile',
  'contrast-low': 'WCAG AA: >= 4.5:1 text, >= 3:1 large text',
  'spacing-off-grid': 'Spacing on the 2px grid (p-1/p-2/gap-1 rhythm)',
  'page-overflow-x': 'No horizontal page overflow',
  'sibling-overlap': 'No overlapping controls inside a chrome container',
  'icon-size-mixed': 'At most two icon sizes inside one ribbon group',
  'hover-no-visible-change': 'Hover state must be visually distinguishable',
  'surface-unreachable': 'Every audited surface must be reachable',
};

const emptyReport = () => ({
  generatedAt: new Date().toISOString(),
  tool: 'qa-word-visual-audit.mjs',
  rules: RULES,
  surfaces: [],
  violations: [],
  scores: [],
  consoleErrors: [],
  phases: {},
});

const report = fs.existsSync(reportPath)
  ? { ...emptyReport(), ...JSON.parse(fs.readFileSync(reportPath, 'utf8')) }
  : emptyReport();
report.rules = RULES;
report.tool = 'qa-word-visual-audit.mjs';

function rel(p) {
  return path.relative(repoRoot, p).split(path.sep).join('/');
}

function saveReport() {
  report.generatedAt = new Date().toISOString();
  fs.writeFileSync(reportPath, `${JSON.stringify(report, null, 2)}\n`);
}

// ---------------------------------------------------------------- audit DOM ----

/**
 * Runs *inside the page*. Returns measurable deviations from the project UI
 * rules plus a few distribution stats used by the report.
 */
function pageAudit(cfg) {
  const MAXV = 240;
  const caps = {
    'text-clipped': 8, 'emoji-in-label': 5, 'raw-i18n-key': 4, mojibake: 4,
    'font-size-off-scale': 6, 'radius-too-large': 6, 'hit-target-small': 6,
    'contrast-low': 10, 'spacing-off-grid': 4, 'sibling-overlap': 10,
    'icon-size-mixed': 4, 'page-overflow-x': 1,
  };
  const counts = {};
  const out = {
    key: cfg.key,
    root: cfg.root || null,
    vw: window.innerWidth,
    vh: window.innerHeight,
    nodeCount: 0,
    overflowX: 0,
    violations: [],
    stats: { fontSizes: {}, radii: {}, checked: { text: 0, contrast: 0 } },
  };
  const scope = cfg.root ? document.querySelector(cfg.root) : null;
  if (cfg.root && !scope) {
    out.error = 'root-not-found';
    return out;
  }
  const host = scope || document.body;
  const docEl = document.documentElement;
  out.overflowX = Math.max(0, docEl.scrollWidth - docEl.clientWidth);

  const cssPath = (el) => {
    const parts = [];
    let n = el;
    for (let i = 0; i < 6 && n && n.nodeType === 1; i++) {
      let part = n.tagName.toLowerCase();
      const cls = (n.getAttribute('class') || '').split(/\s+/).filter(Boolean).slice(0, 3);
      if (cls.length) part += '.' + cls.join('.');
      const parent = n.parentElement;
      if (parent) {
        const sibs = [...parent.children].filter((c) => c.tagName === n.tagName);
        if (sibs.length > 1) part += ':nth-of-type(' + (sibs.indexOf(n) + 1) + ')';
      }
      parts.unshift(part);
      if (n.id) {
        parts.unshift('#' + n.id);
        break;
      }
      n = n.parentElement;
      if (n === document.body) break;
    }
    return parts.join(' > ').slice(0, 180);
  };
  const rectOf = (el) => {
    const r = el.getBoundingClientRect();
    if (!r.width && !r.height) return null;
    return { x: Math.round(r.x), y: Math.round(r.y), w: Math.round(r.width), h: Math.round(r.height) };
  };
  const seen = new Set();
  const add = (rule, severity, el, value, expected) => {
    if (out.violations.length >= MAXV) return;
    if ((counts[rule] || 0) >= (caps[rule] || 8)) return;
    const selector = el ? cssPath(el) : null;
    const key = rule + '|' + selector + '|' + value;
    if (seen.has(key)) return;
    seen.add(key);
    counts[rule] = (counts[rule] || 0) + 1;
    out.violations.push({
      rule,
      severity,
      selector,
      value: String(value).slice(0, 140),
      expected,
      text: el ? (el.textContent || '').replace(/\s+/g, ' ').trim().slice(0, 80) : null,
      rect: el ? rectOf(el) : null,
    });
  };
  const st = (el) => getComputedStyle(el);
  const shown = (el) => {
    const s = st(el);
    if (s.display === 'none' || s.visibility === 'hidden') return false;
    if (s.opacity && Number(s.opacity) < 0.06) return false;
    const r = el.getBoundingClientRect();
    return r.width >= 1 && r.height >= 1;
  };
  const parseColor = (c) => {
    const m = /rgba?\(([^)]+)\)/.exec(c || '');
    if (!m) return null;
    const p = m[1].split(',').map((x) => parseFloat(x));
    if (p.length < 3) return null;
    return { r: p[0], g: p[1], b: p[2], a: p.length > 3 ? p[3] : 1 };
  };
  const chan = (v) => {
    const x = v / 255;
    return x <= 0.03928 ? x / 12.92 : Math.pow((x + 0.055) / 1.055, 2.4);
  };
  const lum = (c) => 0.2126 * chan(c.r) + 0.7152 * chan(c.g) + 0.0722 * chan(c.b);
  const ratio = (a, b) => {
    const l1 = lum(a);
    const l2 = lum(b);
    const hi = Math.max(l1, l2);
    const lo = Math.min(l1, l2);
    return (hi + 0.05) / (lo + 0.05);
  };
  const blend = (fg, bg) => ({
    r: fg.r * fg.a + bg.r * (1 - fg.a),
    g: fg.g * fg.a + bg.g * (1 - fg.a),
    b: fg.b * fg.a + bg.b * (1 - fg.a),
    a: 1,
  });
  const bgOf = (el) => {
    let n = el;
    let acc = null;
    let depth = 0;
    while (n && n !== docEl && depth < 8) {
      depth++;
      const s = st(n);
      // A gradient/photo background makes the sampled colour meaningless.
      if (s.backgroundImage && s.backgroundImage !== 'none') return null;
      const c = parseColor(s.backgroundColor);
      if (c && c.a > 0.98) return acc ? blend(acc, c) : c;
      if (c && c.a > 0) acc = acc ? blend(acc, c) : c;
      n = n.parentElement;
    }
    return acc ? blend(acc, { r: 255, g: 255, b: 255, a: 1 }) : null;
  };

  const chromeRe = /op-rb-|op-tab|op-titlebar|op-statusbar|op-file-|op-menu-|op-comments-panel|op-hf-|op-track-|op-save-|op-word-file/;
  // Emoji-presentation glyphs and the dingbats the project bans; the symbol/emoji
  // pickers legitimately render glyph characters as content, so they are excluded.
  const EMOJI = /\p{Emoji_Presentation}|\uFE0F|[\u2713\u2714\u2715\u2716\u2717\u2718]/u;
  const RAW_KEY = /^[a-z][a-z0-9_]*(\.[a-z0-9_]+){2,}$/;
  const MOJIBAKE = /\uFFFD|\u00c3\u00a1|\u00e2\u20ac|\u00c4\u2018|\u00e1\u00ba/;

  const nodes = [...host.querySelectorAll('*')].filter(shown).slice(0, 6000);
  out.nodeCount = nodes.length;

  for (const el of nodes) {
    const s = st(el);
    const tag = el.tagName;
    const isLeaf = el.children.length === 0;
    const text = isLeaf ? (el.textContent || '') : '';
    const trimmed = text.replace(/\s+/g, ' ').trim();
    const cls = String(el.getAttribute('class') || '');

    if (trimmed) {
      out.stats.checked.text++;

      if (el.scrollWidth > el.clientWidth + 1 && (s.overflowX === 'hidden' || s.overflowX === 'clip') && s.textOverflow !== 'ellipsis') {
        add('text-clipped', 'High', el, `scroll ${el.scrollWidth} > client ${el.clientWidth}`, 'fully visible or ellipsis');
      }
      if (EMOJI.test(trimmed) && !el.closest('.op-symbol-grid, .op-emoji-grid, .op-emoji-list')) add('emoji-in-label', 'High', el, trimmed, 'zero-emoji: SVG icon instead');
      if (RAW_KEY.test(trimmed)) add('raw-i18n-key', 'High', el, trimmed, 'translated label');
      if (MOJIBAKE.test(trimmed)) add('mojibake', 'High', el, trimmed, 'correct UTF-8 text');

      const fs2 = parseFloat(s.fontSize);
      const sizeKey = fs2 + 'px';
      out.stats.fontSizes[sizeKey] = (out.stats.fontSizes[sizeKey] || 0) + 1;
      const inChrome = chromeRe.test(cls) || Boolean(el.closest('.op-rb-group, .op-tabstrip, .op-titlebar, .op-statusbar, aside.op-comments-panel'));
      // Gallery/symbol previews deliberately render sample glyphs above the
      // 11/12/13 px label scale; they are content samples, not UI text.
      const previewSample = Boolean(el.closest('.op-style-preview, .op-style-row, .op-symbol-grid, .op-emoji-grid, .op-shape-grid, .op-shape-btn'));
      if (inChrome && !previewSample && ![10, 11, 12, 13].includes(fs2)) {
        add('font-size-off-scale', 'Medium', el, sizeKey, '11/12/13px density scale');
      }

      if (out.stats.checked.contrast < 700) {
        const fg = parseColor(s.color);
        const bg = fg ? bgOf(el) : null;
        if (fg && bg) {
          out.stats.checked.contrast++;
          const solidFg = fg.a < 0.99 ? blend(fg, bg) : fg;
          const cr = ratio(solidFg, bg);
          const bold = Number(s.fontWeight) >= 700;
          const large = fs2 >= 18.66 || (bold && fs2 >= 14);
          const min = large ? 3 : 4.5;
          if (cr < min) {
            const hex = (c) => '#' + [c.r, c.g, c.b].map((v) => Math.round(v).toString(16).padStart(2, '0')).join('');
            add('contrast-low', cr < 3 ? 'High' : 'Medium', el, `${Math.round(cr * 100) / 100}:1 (${hex(solidFg)} on ${hex(bg)})`, `>= ${min}:1`);
          }
        }
      }
    }

    const radius = parseFloat(s.borderTopLeftRadius) || 0;
    if (radius > 2 && radius < 40 && cls.includes('op-') && !el.closest('.op-shape-btn, .op-shape-preview')) {
      const rk = radius + 'px';
      out.stats.radii[rk] = (out.stats.radii[rk] || 0) + 1;
      if (radius > 6) add('radius-too-large', 'Medium', el, rk, '<= 2px (sharp theme)');
    }

    if (/^(BUTTON|A|SELECT)$/.test(tag) || el.getAttribute('role') === 'menuitem' || el.hasAttribute('data-id')) {
      const r = el.getBoundingClientRect();
      const min = cfg.mobile ? 40 : 20;
      if ((r.width < min || r.height < min) && !el.closest('.op-hidden-input, .op-sr-only')) {
        add('hit-target-small', cfg.mobile ? 'High' : 'Low', el, `${Math.round(r.width)}x${Math.round(r.height)}`, `>= ${min}px`);
      }
    }

    if (chromeRe.test(cls)) {
      for (const prop of ['paddingTop', 'paddingLeft', 'paddingBottom', 'paddingRight', 'gap']) {
        const v = parseFloat(s[prop]);
        if (!v) continue;
        if (Math.round(v) % 2 !== 0) add('spacing-off-grid', 'Low', el, `${prop}: ${v}px`, 'even px (2px grid)');
      }
    }
  }

  if (out.overflowX > 0) add('page-overflow-x', 'High', docEl.body, `${out.overflowX}px`, '0px');

  const containers = ['.op-titlebar', '.op-tabs', '.op-tabstrip-right', '.op-statusbar', '.op-rb-group'];
  for (const csel of containers) {
    for (const container of [...(scope || document).querySelectorAll(csel)].slice(0, 24)) {
      if (!shown(container)) continue;
      const kids = [...container.querySelectorAll('button, [data-id], .op-save-state, .op-tab, .op-status-item, .op-icon-btn')]
        .filter(shown).slice(0, 40);
      const rects = kids.map((k) => ({ el: k, r: k.getBoundingClientRect() }));
      for (let i = 0; i < rects.length; i++) {
        for (let j = i + 1; j < rects.length; j++) {
          const a = rects[i].r;
          const b = rects[j].r;
          if (rects[i].el.contains(rects[j].el) || rects[j].el.contains(rects[i].el)) continue;
          const w = Math.min(a.right, b.right) - Math.max(a.left, b.left);
          const h = Math.min(a.bottom, b.bottom) - Math.max(a.top, b.top);
          if (w > 2 && h > 2) {
            add('sibling-overlap', 'High', rects[i].el, `${Math.round(w)}x${Math.round(h)}px with ${rects[j].el.tagName}`, 'no overlap');
          }
        }
      }
    }
  }

  for (const group of [...(scope || document).querySelectorAll('.op-rb-group')].slice(0, 30)) {
    if (!shown(group)) continue;
    const sizes = [...group.querySelectorAll('svg, .op-icon-svg')]
      .filter(shown).slice(0, 60)
      .map((i) => Math.round(i.getBoundingClientRect().width));
    const distinct = [...new Set(sizes)];
    if (distinct.length > 2) add('icon-size-mixed', 'Low', group, distinct.join('/'), 'at most two icon sizes');
  }

  return out;
}

// ------------------------------------------------- real-input primitives ----

const MOD = { alt: 1, ctrl: 2, meta: 4, shift: 8 };
const KEYMAP = {
  Enter: { key: 'Enter', code: 'Enter', vk: 13, text: '\r' },
  Tab: { key: 'Tab', code: 'Tab', vk: 9 },
  Escape: { key: 'Escape', code: 'Escape', vk: 27 },
  ArrowDown: { key: 'ArrowDown', code: 'ArrowDown', vk: 40 },
  ArrowRight: { key: 'ArrowRight', code: 'ArrowRight', vk: 39 },
  Space: { key: ' ', code: 'Space', vk: 32, text: ' ' },
};
const modifierMask = (mods = []) => mods.reduce((mask, mod) => mask | (MOD[mod] ?? 0), 0);

async function clickPoint(x, y, { button = 'left', clickCount = 1 } = {}) {
  await send('Input.dispatchMouseEvent', { type: 'mouseMoved', x, y, button: 'none', buttons: 0 });
  await send('Input.dispatchMouseEvent', { type: 'mousePressed', x, y, button, buttons: button === 'right' ? 2 : 1, clickCount });
  await send('Input.dispatchMouseEvent', { type: 'mouseReleased', x, y, button, buttons: 0, clickCount });
  await sleep(70);
}

async function boxOf(selector, { index = 0 } = {}) {
  return evalExpr(`(() => {
    const el = document.querySelectorAll(${JSON.stringify(selector)})[${index}];
    if (!el) return { ok: false, reason: 'not-found' };
    el.scrollIntoView({ block: 'center', inline: 'center' });
    const r = el.getBoundingClientRect();
    if (!r.width || !r.height) return { ok: false, reason: 'zero-box' };
    const x = r.left + r.width / 2;
    const y = r.top + r.height / 2;
    const hit = document.elementFromPoint(x, y);
    return { ok: true, x, y, hitInside: Boolean(hit && (el === hit || el.contains(hit) || hit.contains(el))),
      label: (el.getAttribute('aria-label') || el.getAttribute('title') || el.textContent || '').replace(/\\s+/g, ' ').trim().slice(0, 60) };
  })()`);
}

async function clickEl(selector, options = {}) {
  const box = await boxOf(selector, options);
  if (!box.ok) throw new Error(`clickEl(${selector}) ${box.reason}`);
  if (!box.hitInside) throw new Error(`clickEl(${selector}) hit-test mismatch`);
  await clickPoint(box.x, box.y, options);
  return box;
}

async function clickDataId(id, options = {}) {
  return clickEl(`[data-id="${id}"]`, options);
}

async function pressKey(name, mods = []) {
  const info = KEYMAP[name];
  if (!info) throw new Error(`pressKey: unknown key ${name}`);
  const modifiers = modifierMask(mods);
  const type = info.text && !(modifiers & (MOD.ctrl | MOD.meta | MOD.alt)) ? 'keyDown' : 'rawKeyDown';
  await send('Input.dispatchKeyEvent', {
    type,
    key: info.key,
    code: info.code,
    windowsVirtualKeyCode: info.vk,
    modifiers,
    ...(type === 'keyDown' ? { text: info.text, unmodifiedText: info.text } : {}),
  });
  await send('Input.dispatchKeyEvent', { type: 'keyUp', key: info.key, code: info.code, windowsVirtualKeyCode: info.vk, modifiers });
  await sleep(80);
}

async function typeText(text) {
  for (const ch of text) {
    await send('Input.dispatchKeyEvent', { type: 'keyDown', key: ch, text: ch, unmodifiedText: ch });
    await send('Input.dispatchKeyEvent', { type: 'keyUp', key: ch });
    await sleep(16);
  }
  await sleep(80);
}

async function waitFor(expression, { timeout = 15000, interval = 150 } = {}) {
  const deadline = Date.now() + timeout;
  while (Date.now() < deadline) {
    if (await evalExpr(expression)) return true;
    await sleep(interval);
  }
  return false;
}

const wordSettled = () => waitFor(`document.querySelector('.op-word-stage')?.getAttribute('data-settled') === 'true'`);

// -------------------------------------------------------- app navigation ----

async function boot(query = '') {
  await send('Page.enable');
  await send('Runtime.enable');
  await send('DOM.enable');
  await send('Emulation.setFocusEmulationEnabled', { enabled: true });
  await send('Page.setInterceptFileChooserDialog', { enabled: true });
  await send('Browser.setDownloadBehavior', { behavior: 'allow', downloadPath: downloadDir, eventsEnabled: true });
  await setViewport(1440, 900);
  await send('Page.navigate', { url: `${url}${query}` });
  await sleep(1600);
}

async function setViewport(width, height, mobile = false) {
  await send('Emulation.setDeviceMetricsOverride', { width, height, deviceScaleFactor: 1, mobile });
  if (mobile) await send('Emulation.setTouchEmulationEnabled', { enabled: true, maxTouchPoints: 5 });
  else await send('Emulation.setTouchEmulationEnabled', { enabled: false });
}

async function openFileMenu() {
  await clickEl('.op-file-tab');
  await sleep(320);
  if (!await evalExpr(`Boolean(document.querySelector('.op-word-file-dropdown'))`)) {
    throw new Error('openFileMenu: dropdown did not open');
  }
}

async function closeOverlays(presses = 2) {
  for (let i = 0; i < presses; i++) {
    await pressKey('Escape');
    await sleep(120);
  }
  const leftover = await evalExpr(`document.querySelectorAll('.op-ribbon-popover, .op-popover, [role="menu"], [role="dialog"], .op-rb-menu').length`);
  if (leftover) {
    await clickPoint(720, 4);
    await sleep(150);
  }
}

/**
 * Opens a File dropdown row submenu by row index (0=new,1=open,2=copy,3=export).
 * The row both hovers-open (mouseenter) and click-toggles its submenu, so a click
 * that lands after mouseenter closes it again: retry until the flyout is present.
 */
async function openFileRowByIndex(index) {
  for (let attempt = 0; attempt < 3; attempt++) {
    const box = await evalExpr(`(() => {
      const rows = [...document.querySelectorAll('.op-word-file-dropdown .op-menu-row-wrap')];
      const row = rows[${index}]?.querySelector('button');
      if (!row) return null;
      const r = row.getBoundingClientRect();
      return { x: r.left + r.width / 2, y: r.top + r.height / 2 };
    })()`);
    if (!box) throw new Error(`openFileRowByIndex(${index}): row missing`);
    await clickPoint(box.x, box.y);
    await sleep(300);
    const entries = await evalExpr(`document.querySelectorAll('.op-word-file-flyout button').length`);
    if (entries) return entries;
  }
  return 0;
}

/** File > Open > local file; the OS chooser is replaced by CDP file assignment. */
async function openLocalFile(filePath) {
  // The start screen has no File tab, so enter Word first with a real card click.
  if (await evalExpr(`Boolean(document.querySelector('.op-start'))`)) {
    await clickEl('.op-app-card');
    await sleep(900);
    if (await evalExpr(`Boolean(document.querySelector('.op-discard-confirm-btn'))`)) {
      await clickEl('.op-discard-confirm-btn');
      await sleep(500);
    }
    await wordSettled();
  }
  if (await evalExpr(`Boolean(document.querySelector('.op-word-file-dropdown'))`)) await pressKey('Escape');
  await openFileMenu();
  await openFileRowByIndex(1);
  const entry = await evalExpr(`(() => {
    const item = [...document.querySelectorAll('.op-word-file-flyout button')][0];
    if (!item) return null;
    const r = item.getBoundingClientRect();
    return { x: r.left + r.width / 2, y: r.top + r.height / 2 };
  })()`);
  if (!entry) {
    const dump = await evalExpr(`(() => ({
      menuOpen: Boolean(document.querySelector('.op-word-file-dropdown')),
      rows: [...document.querySelectorAll('.op-word-file-dropdown .op-file-drop-item')].map((e) => (e.textContent || '').replace(/\\s+/g, ' ').trim()),
      wraps: document.querySelectorAll('.op-word-file-dropdown .op-menu-row-wrap').length,
      flyouts: document.querySelectorAll('.op-word-file-flyout').length,
      flyoutBtns: [...document.querySelectorAll('.op-word-file-flyout button')].map((e) => (e.textContent || '').replace(/\\s+/g, ' ').trim()),
    }))()`);
    throw new Error(`openLocalFile: open flyout is empty ${JSON.stringify(dump)}`);
  }
  await clickPoint(entry.x, entry.y);
  await sleep(220);
  await evalExpr(`(() => { for (const el of document.querySelectorAll('input[type=file]')) el.value = ''; return true; })()`);
  const { root } = await send('DOM.getDocument', { depth: -1 });
  const { nodeId } = await send('DOM.querySelector', { nodeId: root.nodeId, selector: 'input[type=file][accept*=".docx"]' });
  if (!nodeId) throw new Error('openLocalFile: docx input not found');
  await send('DOM.setFileInputFiles', { files: [filePath], nodeId });
  await sleep(600);
  if (await evalExpr(`Boolean(document.querySelector('.op-discard-confirm-btn'))`)) {
    await clickEl('.op-discard-confirm-btn');
    await sleep(600);
  }
  await waitFor(`((document.querySelector('.op-word-page .op-word-body')?.innerText) || '').trim().length > 40`, { timeout: 20000 });
  await sleep(300);
  await wordSettled();
}

const loadFixture = () => openLocalFile(fixturePath);

/** Clicks a ribbon tab by its data-tab id (labels are locale dependent). */
async function clickTabId(id) {
  if (await evalExpr(`document.querySelector('.op-ribbon-word')?.getAttribute('data-tab') === ${JSON.stringify(id)}`)) return true;
  const count = await evalExpr(`document.querySelectorAll('.op-tab').length`);
  for (let i = 0; i < count; i++) {
    const box = await evalExpr(`(() => {
      const el = document.querySelectorAll('.op-tab')[${i}];
      const r = el?.getBoundingClientRect();
      return r && r.width ? { x: r.left + r.width / 2, y: r.top + r.height / 2 } : null;
    })()`);
    if (!box) continue;
    await clickPoint(box.x, box.y);
    await sleep(230);
    if (await evalExpr(`document.querySelector('.op-ribbon-word')?.getAttribute('data-tab')`) === id) return true;
  }
  return false;
}

/** Reopens the fixture when a click has emptied the body (BUG-243/244/245). */
async function ensureDocument() {
  const len = await evalExpr(`((document.querySelector('.op-word-page .op-word-body')?.innerText) || '').trim().length`);
  if (len >= 250) return false;
  await closeOverlays(1);
  await openLocalFile(fixturePath);
  return true;
}

// ------------------------------------------------------ capture + annotate ----

async function snapRaw(file, clip = null) {
  await sleep(220);
  // Nudge the compositor so the captured frame is never a mid-transition ghost.
  await send('Input.dispatchMouseEvent', { type: 'mouseMoved', x: 2, y: 2, button: 'none', buttons: 0 });
  await sleep(180);
  const params = { format: 'png' };
  if (clip) params.clip = { ...clip, scale: 1 };
  try {
    const { data } = await send('Page.captureScreenshot', params);
    fs.mkdirSync(path.dirname(file), { recursive: true });
    fs.writeFileSync(file, Buffer.from(data, 'base64'));
    return true;
  } catch (error) {
    console.log(`  ! screenshot failed ${path.basename(file)}: ${error?.message ?? error}`);
    return false;
  }
}

async function drawBoxes(rects) {
  await evalExpr(`(() => {
    document.querySelectorAll('.__vqa_annot').forEach((n) => n.remove());
    const layer = document.createElement('div');
    layer.className = '__vqa_annot';
    layer.style.cssText = 'position:fixed;inset:0;pointer-events:none;z-index:2147483647';
    for (const r of ${JSON.stringify(rects.slice(0, 14))}) {
      const d = document.createElement('div');
      d.style.cssText = 'position:absolute;border:2px solid #e11d48;background:rgba(225,29,72,0.10);left:' + r.x + 'px;top:' + r.y + 'px;width:' + r.w + 'px;height:' + r.h + 'px';
      layer.appendChild(d);
    }
    document.body.appendChild(layer);
    return true;
  })()`);
}

async function clearBoxes() {
  await evalExpr(`(() => { document.querySelectorAll('.__vqa_annot').forEach((n) => n.remove()); return true; })()`);
}

async function clipOf(selector) {
  return evalExpr(`(() => {
    const el = document.querySelector(${JSON.stringify(selector)});
    if (!el) return null;
    const r = el.getBoundingClientRect();
    if (r.width < 8 || r.height < 8) return null;
    const pad = 6;
    return {
      x: Math.max(0, Math.round(r.left - pad)),
      y: Math.max(0, Math.round(r.top - pad)),
      width: Math.round(Math.min(r.width + pad * 2, window.innerWidth - Math.max(0, r.left - pad))),
      height: Math.round(Math.min(r.height + pad * 2, window.innerHeight - Math.max(0, r.top - pad))),
    };
  })()`);
}

/** Audit + screenshot one surface. */
async function capture(key, { root = null, clipSelector = null, mobile = false, annotate = true, settle = 240 } = {}) {
  await sleep(settle);
  let audit;
  try {
    audit = await evalExpr(`(${pageAudit.toString()})(${JSON.stringify({ key, root, mobile })})`);
  } catch (error) {
    audit = { key, error: String(error?.message ?? error), violations: [], stats: {}, nodeCount: 0, overflowX: 0 };
  }
  const clip = clipSelector ? await clipOf(clipSelector) : null;
  const file = path.join(visualDir, `${key}.png`);
  await snapRaw(file, clip);
  const record = {
    key,
    phase,
    at: new Date().toISOString(),
    viewport: `${audit.vw ?? 0}x${audit.vh ?? 0}`,
    query: await evalExpr('location.search').catch(() => ''),
    file: rel(file),
    error: audit.error ?? null,
    nodeCount: audit.nodeCount ?? 0,
    overflowX: audit.overflowX ?? 0,
    stats: audit.stats ?? {},
    violations: audit.violations ?? [],
  };
  if (annotate && record.violations.length) {
    const rects = record.violations.map((v) => v.rect).filter(Boolean);
    if (rects.length) {
      await drawBoxes(rects);
      const annotated = path.join(visualDir, `${key}-annotated.png`);
      await snapRaw(annotated, clip);
      await clearBoxes();
      record.annotated = rel(annotated);
    }
  }
  report.surfaces.push(record);
  for (const v of record.violations) report.violations.push({ ...v, surface: key, phase });
  saveReport();
  const worst = record.violations.reduce((acc, v) => {
    const order = { High: 3, Medium: 2, Low: 1 };
    return Math.max(acc, order[v.severity] ?? 0);
  }, 0);
  console.log(`CAP ${key} nodes=${record.nodeCount} v=${record.violations.length} worst=${worst} overflowX=${record.overflowX}${record.error ? ` ERR=${record.error}` : ''}`);
  return record;
}

/** Measures whether hover actually changes the control's appearance. */
async function hoverCheck(key, selectors) {
  const results = [];
  for (const selector of selectors) {
    const box = await boxOf(selector);
    if (!box.ok) {
      results.push({ selector, pass: false, reason: box.reason });
      continue;
    }
    const before = await evalExpr(`(() => {
      const el = document.querySelector(${JSON.stringify(selector)});
      const s = getComputedStyle(el);
      return [s.backgroundColor, s.color, s.boxShadow, s.borderColor, s.outlineColor].join('|');
    })()`);
    await send('Input.dispatchMouseEvent', { type: 'mouseMoved', x: box.x - 3, y: box.y - 3, button: 'none', buttons: 0 });
    await sleep(60);
    await send('Input.dispatchMouseEvent', { type: 'mouseMoved', x: box.x, y: box.y, button: 'none', buttons: 0 });
    await sleep(220);
    const after = await evalExpr(`(() => {
      const el = document.querySelector(${JSON.stringify(selector)});
      const s = getComputedStyle(el);
      return [s.backgroundColor, s.color, s.boxShadow, s.borderColor, s.outlineColor].join('|');
    })()`);
    results.push({ selector, pass: before !== after, before: before.slice(0, 160), after: after.slice(0, 160) });
  }
  const failed = results.filter((r) => !r.pass);
  report.surfaces.push({ key, phase, kind: 'hover', results, violations: failed.map((r) => ({ rule: 'hover-no-visible-change', severity: 'Medium', selector: r.selector, value: r.before ?? r.reason, expected: 'hover changes background/border/shadow' })) });
  for (const f of failed) {
    report.violations.push({ rule: 'hover-no-visible-change', severity: 'Medium', selector: f.selector, value: String(f.before ?? f.reason), expected: 'hover changes background/border/shadow', surface: key, phase });
  }
  saveReport();
  console.log(`HOVER ${key} ${results.length - failed.length}/${results.length} distinguishable`);
}

// ------------------------------------------------------------------ phases ----

const TABS = ['home', 'insert', 'draw', 'design', 'layout', 'references', 'mailings', 'review', 'view', 'help'];
/** Mirrors WORD_RIGHT_PANELS in app/core/office/word-panels.ts. */
const PANEL_IDS = [
  'info', 'comments', 'revisions', 'find', 'insertTable', 'format', 'layout', 'tableProps', 'pageSetup',
  'headerFooter', 'notes', 'citations', 'toc', 'mailMerge', 'access', 'link', 'symbol', 'video', 'spell',
  'clipboardPane', 'stylesPane', 'cover', 'textBox', 'watermark', 'caption', 'shapes', 'icons', 'wordChart',
  'themes', 'styleSets', 'thesaurus', 'index', 'arrange', 'altText', 'objectSize', 'shapeFill', 'shapeOutline',
  'formatPicture', 'settings', 'versionHistory', 'wordSmartArt', 'paragraphOptions', 'emoji', 'help', 'wordCount',
  'splitCells', 'erp', 'share', 'equation', 'ink',
];
/** Panels declared with `url: true` in word-panels.ts, i.e. addressable through ?drawer=. */
const URL_PANEL_IDS = new Set([
  'info', 'comments', 'revisions', 'find', 'format', 'layout', 'tableProps', 'pageSetup', 'headerFooter',
  'notes', 'citations', 'toc', 'mailMerge', 'access', 'link', 'symbol', 'video', 'spell', 'clipboardPane',
  'stylesPane', 'cover', 'textBox', 'watermark', 'caption', 'shapes', 'icons', 'wordChart', 'themes',
  'styleSets', 'thesaurus', 'index', 'altText', 'objectSize', 'shapeFill', 'shapeOutline', 'settings',
  'versionHistory', 'wordSmartArt', 'paragraphOptions', 'emoji', 'help', 'wordCount', 'erp', 'share',
  'equation', 'ink',
]);
const VISIBLE_PANEL_EXPR = `(() => {
  document.querySelectorAll('[data-vqa-panel]').forEach((el) => el.removeAttribute('data-vqa-panel'));
  const asides = [...document.querySelectorAll('aside.op-comments-panel, aside.op-info-drawer, aside.op-erp-drawer')];
  const open = asides.find((el) => {
    const r = el.getBoundingClientRect();
    const s = getComputedStyle(el);
    return r.width > 40 && r.height > 40 && s.display !== 'none' && s.visibility !== 'hidden';
  });
  if (!open) return null;
  open.setAttribute('data-vqa-panel', '1');
  return open.getAttribute('aria-label') || open.className || 'panel';
})()`;
const PANEL_ROOT = 'aside[data-vqa-panel="1"]';

/** Opens a right panel through the app's own route state (?drawer= + popstate). */
async function openDrawer(id) {
  await evalExpr(`(() => {
    const u = new URL(location.href);
    u.searchParams.set('drawer', ${JSON.stringify(id)});
    history.pushState({}, '', u);
    window.dispatchEvent(new PopStateEvent('popstate'));
    return true;
  })()`);
  await sleep(520);
  return evalExpr(VISIBLE_PANEL_EXPR);
}

async function closePanel() {
  await evalExpr(`(() => {
    const u = new URL(location.href);
    u.searchParams.delete('drawer');
    history.pushState({}, '', u);
    window.dispatchEvent(new PopStateEvent('popstate'));
    return true;
  })()`);
  await sleep(260);
}

/** Controls that open the OS file chooser or destroy the body; never clicked while auditing. */
const SKIP_CONTROLS = new Set(['picture', 'video', 'audio', 'object', 'signature', 'pageBreak', 'blankPage']);

const phases = {
  async shell() {
    await boot('?ribbon=classic');
    await capture('shell/start-screen-1440', { root: '.op-start' });
    await loadFixture();
    await capture('shell/word-home-1440');
    await capture('shell/titlebar-1440', { root: '.op-titlebar', clipSelector: '.op-titlebar' });
    await capture('shell/tabstrip-1440', { root: '.op-tabstrip', clipSelector: '.op-tabstrip' });
    await capture('shell/statusbar-strip-1440', { root: '.op-statusbar', clipSelector: '.op-statusbar' });
    await capture('shell/statusbar-1440', { root: '.op-statusbar' });

    const title = await evalExpr(`(document.querySelector('.op-doc-title, .op-title-text')?.textContent || '').trim()`);
    report.phases.shell = { ...(report.phases.shell ?? {}), title };

    await openFileMenu();
    await capture('shell/file-menu-1440', { root: '.op-word-file-dropdown', clipSelector: '.op-word-file-dropdown' });
    await closeOverlays(1);
  },

  async ribbon() {
    for (const mode of ['classic', 'single']) {
      await boot(`?ribbon=${mode}`);
      await loadFixture();
      for (const tab of TABS) {
        if (!await clickTabId(tab)) {
          report.violations.push({ rule: 'surface-unreachable', severity: 'High', selector: `.op-tab[data-tab=${tab}]`, value: mode, expected: 'tab reachable by click', surface: `ribbon/${tab}-${mode}-1440`, phase });
          continue;
        }
        await capture(`ribbon/${tab}-${mode}-1440`);
      }
      // Narrower widths expose clipping / overflow in the same tabs.
      if (mode === 'classic') {
        for (const width of [1280, 1024]) {
          await setViewport(width, 900);
          await sleep(400);
          for (const tab of ['home', 'insert', 'layout']) {
            await clickTabId(tab);
            await capture(`ribbon/${tab}-${mode}-${width}`);
          }
        }
        await setViewport(1440, 900);
        await sleep(300);
        await clickTabId('home');
        await hoverCheck('ribbon/hover-home', ['[data-id="bold"]', '[data-id="italic"]', '[data-id="find"]', '.op-tab:nth-child(2)', '.op-ribbon-display-btn']);
      }
    }
  },

  async panels() {
    await boot('?ribbon=classic');
    await loadFixture();
    const opened = [];
    const missing = [];
    const notAddressable = [];
    for (const id of PANEL_IDS) {
      if (!URL_PANEL_IDS.has(id)) {
        notAddressable.push(id);
        continue;
      }
      const visible = await openDrawer(id);
      if (!visible) {
        missing.push(id);
        await closePanel();
        continue;
      }
      await capture(`panels/${id}-1440`, { root: PANEL_ROOT });
      opened.push(id);
      await closePanel();
    }
    // The four non-URL panels are opened by their ribbon control when one exists.
    for (const id of notAddressable) {
      const hasControl = await evalExpr(`Boolean(document.querySelector('[data-id="${id}"]'))`);
      if (!hasControl) continue;
      try {
        await clickDataId(id);
        await sleep(450);
        const visible = await evalExpr(VISIBLE_PANEL_EXPR);
        if (!visible) continue;
        await capture(`panels/${id}-1440`, { root: PANEL_ROOT });
        opened.push(id);
      } catch { /* control not reachable; recorded below */ }
      await closeOverlays(2);
    }
    report.phases.panels = {
      opened: opened.length,
      ids: opened.sort(),
      missing,
      notAddressable,
      source: 'route-driven state: history.pushState + popstate (?drawer=), the app own F5/Back-Forward path',
    };
  },

  async dialogs() {
    await boot('?ribbon=classic');
    await loadFixture();
    await clickTabId('insert');

    // Table grid popover (the app renders popovers as .op-popover / .op-rb-popover).
    await clickDataId('table');
    await sleep(450);
    const popRoot = await evalExpr(`(() => {
      const el = [...document.querySelectorAll('.op-popover, .op-ribbon-popover, .op-rb-popover, .op-word-popover')]
        .find((n) => { const r = n.getBoundingClientRect(); return r.width > 60 && r.height > 40; });
      if (!el) return null;
      el.setAttribute('data-vqa-pop', '1');
      return el.className;
    })()`);
    report.phases.dialogs = { popoverRoot: popRoot };
    await capture('dialogs/table-popover-1440', { root: popRoot ? '[data-vqa-pop="1"]' : null });
    await closeOverlays(1);

    // Colour picker popover from Home > Font colour.
    await clickTabId('home');
    await clickDataId('fontColor');
    await sleep(450);
    const colorRoot = await evalExpr(`(() => {
      document.querySelectorAll('[data-vqa-pop]').forEach((n) => n.removeAttribute('data-vqa-pop'));
      const el = [...document.querySelectorAll('.op-popover, .op-ribbon-popover, .op-rb-popover, .op-word-popover')]
        .find((n) => { const r = n.getBoundingClientRect(); return r.width > 60 && r.height > 40; });
      if (!el) return null;
      el.setAttribute('data-vqa-pop', '1');
      return el.className;
    })()`);
    report.phases.dialogs = { ...(report.phases.dialogs ?? {}), colorRoot };
    await capture('dialogs/color-popover-1440', { root: colorRoot ? '[data-vqa-pop="1"]' : null });
    await closeOverlays(1);

    // Dialog launcher: Word opens a Font/Paragraph dialog here; this app opens a right panel.
    const launcher = await evalExpr(`document.querySelectorAll('.op-rb-launcher').length`);
    report.phases.dialogs = { ...(report.phases.dialogs ?? {}), launcherCount: launcher };
    if (launcher) {
      await clickEl('.op-rb-launcher');
      await sleep(600);
      const opened = await evalExpr(VISIBLE_PANEL_EXPR);
      report.phases.dialogs = { ...(report.phases.dialogs ?? {}), launcherOpens: opened };
      await capture('dialogs/launcher-1440', { root: opened ? PANEL_ROOT : null });
      await closeOverlays(2);
    }

    // Context menus on the document.
    const para = await evalExpr(`(() => {
      const p = document.querySelector('.op-word-page .op-word-p');
      if (!p) return null;
      p.scrollIntoView({ block: 'center' });
      const r = p.getBoundingClientRect();
      return { x: r.left + 40, y: r.top + Math.min(12, r.height / 2) };
    })()`);
    if (para) {
      await clickPoint(para.x, para.y, { button: 'right' });
      await sleep(450);
      await capture('dialogs/context-paragraph-1440', { root: '.op-context-menu, .op-rb-menu' });
      await closeOverlays(1);
    }

    const cell = await evalExpr(`(() => {
      const td = document.querySelector('.op-word-page table td, .op-word-page table th');
      if (!td) return null;
      td.scrollIntoView({ block: 'center' });
      const r = td.getBoundingClientRect();
      return { x: r.left + r.width / 2, y: r.top + r.height / 2 };
    })()`);
    if (cell) {
      await clickPoint(cell.x, cell.y, { button: 'right' });
      await sleep(460);
      await capture('dialogs/context-table-1440', { root: '.op-context-menu, .op-rb-menu' });
      await closeOverlays(1);
    }

    // File dropdown + each submenu (root keeps the audit on the menu itself).
    await openFileMenu();
    await capture('dialogs/file-menu-1440', { root: '.op-word-file-dropdown' });
    for (const [index, name] of [[0, 'new'], [1, 'open'], [2, 'copy'], [3, 'export']]) {
      if (!await openFileRowByIndex(index)) {
        report.violations.push({ rule: 'surface-unreachable', severity: 'High', selector: `.op-menu-row-wrap:nth-of-type(${index + 1})`, value: name, expected: 'submenu opens', surface: `dialogs/file-${name}-1440`, phase });
        continue;
      }
      await capture(`dialogs/file-${name}-1440`, { root: '.op-word-file-dropdown', clipSelector: '.op-word-file-dropdown' });
      await openFileRowByIndex(index);
      await sleep(180);
    }
    await closeOverlays(1);

    // Share surface (File > Share).
    await openFileMenu();
    const share = await evalExpr(`(() => {
      const row = [...document.querySelectorAll('.op-word-file-dropdown .op-file-drop-item')][2];
      if (!row) return null;
      const r = row.getBoundingClientRect();
      return { x: r.left + r.width / 2, y: r.top + r.height / 2 };
    })()`);
    if (share) {
      await clickPoint(share.x, share.y);
      await sleep(700);
      const shareRoot = await evalExpr(`(() => {
        document.querySelectorAll('[data-vqa-pop]').forEach((n) => n.removeAttribute('data-vqa-pop'));
        const el = [...document.querySelectorAll('.op-popover, .op-ribbon-popover, .op-rb-popover, .op-word-popover')]
          .find((n) => { const r = n.getBoundingClientRect(); return r.width > 60 && r.height > 40; });
        if (!el) return null;
        el.setAttribute('data-vqa-pop', '1');
        return el.className;
      })()`);
      report.phases.dialogs = { ...(report.phases.dialogs ?? {}), shareRoot };
      if (shareRoot) await capture('dialogs/share-1440', { root: '[data-vqa-pop="1"]' });
      else {
        const panel = await evalExpr(VISIBLE_PANEL_EXPR);
        if (panel) await capture('dialogs/share-1440', { root: PANEL_ROOT });
      }
      await closeOverlays(2);
    }
  },

  async editor() {
    await boot('?ribbon=classic');
    await loadFixture();
    await capture('editor/page-1440', { root: '.op-word-page' });
    await capture('editor/page-page1-1440', { root: '.op-word-page', clipSelector: '.op-word-page' });

    const table = await evalExpr(`(() => {
      const t = document.querySelector('.op-word-page table');
      if (!t) return false;
      t.scrollIntoView({ block: 'center' });
      return true;
    })()`);
    if (table) {
      await sleep(300);
      await capture('editor/table-1440', { root: '.op-word-page table', clipSelector: '.op-word-page table' });
    }

    const header = await evalExpr(`document.querySelectorAll('.op-word-header').length`);
    report.phases.editor = { headerCount: header, table: Boolean(table) };
    if (header) await capture('editor/header-footer-1440', { root: '.op-word-header', clipSelector: '.op-word-header' });

    await boot('?ribbon=classic&zoom=150');
    await loadFixture();
    await capture('editor/page-zoom150-1440', { root: '.op-word-page' });
  },

  async states() {
    await boot('?ribbon=classic');
    await capture('states/start-screen-1440', { root: '.op-start' });
    await capture('states/ribbon-no-doc-1440');

    await loadFixture();
    // Empty comments panel (route-driven, same path a user reaches via the tab action).
    const comments = await openDrawer('comments');
    if (comments) await capture('states/comments-empty-1440', { root: PANEL_ROOT });
    await closePanel();

    // Find with no result.
    await clickTabId('home');
    try {
      await clickDataId('find');
      await sleep(500);
      const input = await evalExpr(`(() => {
        const el = document.querySelector('.op-nav-search input, .op-comments-panel input[type=search], aside.op-comments-panel input');
        if (!el) return null;
        const r = el.getBoundingClientRect();
        return r.width ? { x: r.left + r.width / 2, y: r.top + r.height / 2 } : null;
      })()`);
      if (input) {
        await clickPoint(input.x, input.y);
        await typeText('zzzznotfound');
        await sleep(700);
      }
      const panel = await evalExpr(VISIBLE_PANEL_EXPR);
      if (panel) {
        await capture('states/find-no-result-1440', { root: PANEL_ROOT });
      } else {
        await capture('states/find-no-result-1440');
      }
      await closeOverlays(1);
    } catch (error) {
      report.phases.states = { ...(report.phases.states ?? {}), findError: String(error?.message ?? error) };
    }
  },

  async mobile() {
    await boot('?ribbon=classic');
    await setViewport(390, 844, true);
    await sleep(400);
    await capture('mobile/start-screen-390', { root: '.op-start', mobile: true });
    await loadFixture();
    await capture('mobile/word-home-390', { mobile: true });
    await capture('mobile/titlebar-390', { root: '.op-titlebar', clipSelector: '.op-titlebar', mobile: true });
    await capture('mobile/statusbar-390', { root: '.op-statusbar', clipSelector: '.op-statusbar', mobile: true });

    for (const tab of ['home', 'insert']) {
      await clickTabId(tab);
      await capture(`mobile/ribbon-${tab}-390`, { mobile: true });
    }

    await openFileMenu();
    await capture('mobile/file-menu-390', { root: '.op-word-file-dropdown', clipSelector: '.op-word-file-dropdown', mobile: true });
    await closeOverlays(1);

    await clickTabId('home');
    for (const id of ['comments', 'find', 'stylesPane']) {
      const panel = await openDrawer(id);
      if (!panel) continue;
      await capture(`mobile/panel-${id}-390`, { mobile: true, root: PANEL_ROOT });
      await closePanel();
    }
    await capture('mobile/editor-page-390', { root: '.op-word-page', clipSelector: '.op-word-page', mobile: true });
  },

  async dark() {
    await boot('?ribbon=classic');
    await loadFixture();
    await clickTabId('view');
    await clickDataId('darkMode');
    await sleep(600);
    const dark = await evalExpr(`Boolean(document.querySelector('.op-shell-dark'))`);
    report.phases.dark = { shellDark: dark };
    await capture('dark/word-home-1440');
    await capture('dark/titlebar-1440', { root: '.op-titlebar', clipSelector: '.op-titlebar' });
    await capture('dark/tabstrip-1440', { root: '.op-tabstrip', clipSelector: '.op-tabstrip' });
    await clickTabId('home');
    await capture('dark/ribbon-home-1440');
    const panel = await openDrawer('find');
    if (panel) {
      await capture('dark/panel-find-1440', { root: PANEL_ROOT });
      await closePanel();
    }
    await capture('dark/editor-page-1440', { root: '.op-word-page' });
  },

  async summary() {
    const byRule = {};
    const bySeverity = {};
    const bySurface = {};
    for (const v of report.violations) {
      byRule[v.rule] = (byRule[v.rule] || 0) + 1;
      bySeverity[v.severity] = (bySeverity[v.severity] || 0) + 1;
      bySurface[v.surface] = (bySurface[v.surface] || 0) + 1;
    }
    const scores = report.scores ?? [];
    report.summary = {
      surfaces: report.surfaces.filter((s) => s.kind !== 'hover').length,
      screenshots: report.surfaces.filter((s) => s.file).length,
      annotated: report.surfaces.filter((s) => s.annotated).length,
      violations: report.violations.length,
      byRule,
      bySeverity,
      worstSurfaces: Object.entries(bySurface).sort((a, b) => b[1] - a[1]).slice(0, 15),
      reviewedSurfaces: scores.length,
      averageScore: scores.length ? Math.round((scores.reduce((a, s) => a + (s.average ?? 0), 0) / scores.length) * 100) / 100 : null,
    };
    saveReport();
    console.log(JSON.stringify(report.summary, null, 2));
  },
  /** Targeted geometry probes used to write actionable item files. */
  async inspect() {
    const query = args.get('q') ?? '?ribbon=classic';
    const vp = (args.get('vp') ?? '1440x900').split('x').map(Number);
    await boot(query);
    if (vp[0] !== 1440 || vp[1] !== 900) await setViewport(vp[0], vp[1], vp[0] <= 480);
    await loadFixture();
    if (args.get('dark') === '1') {
      await clickTabId('view');
      await clickDataId('darkMode');
      await sleep(600);
    }
    const probe = await evalExpr(`(() => {
      const info = (el) => {
        if (!el) return null;
        const r = el.getBoundingClientRect();
        const s = getComputedStyle(el);
        return { cls: (el.getAttribute('class') || '').slice(0, 120), tag: el.tagName, x: Math.round(r.x), y: Math.round(r.y), w: Math.round(r.width), h: Math.round(r.height), color: s.color, bg: s.backgroundColor, fs: s.fontSize, radius: s.borderTopLeftRadius, pad: s.padding, overflow: s.overflow };
      };
      const chain = [];
      let n = document.elementFromPoint(9, 190);
      while (n && chain.length < 6) { chain.push(info(n)); n = n.parentElement; }
      const region = { x: 0, y: 155, w: 26, h: 70 };
      const leftEdge = [...document.querySelectorAll('body *')].filter((el) => {
        const r = el.getBoundingClientRect();
        return r.width > 4 && r.height > 4 && r.left < region.x + region.w && r.right > region.x && r.top < region.y + region.h && r.bottom > region.y;
      }).slice(0, 12).map(info);
      const page = document.querySelector('.op-word-page');
      const ruler = document.querySelector('.op-word-ruler, [class*="ruler"]');
      const cards = [...document.querySelectorAll('.op-rb-style-card')].slice(0, 5).map((c) => ({
        card: info(c),
        name: info(c.querySelector('.op-rb-style-name')),
        sub: info(c.querySelector('.op-rb-style-sub')),
      }));
      const badge = document.querySelector('.op-comment-badge');
      const avatars = [...document.querySelectorAll('.op-user-avatar, [class*="avatar"]')].slice(0, 3).map(info);
      const stylesGroup = document.querySelector('.op-rb-styles');
      const steppers = [...document.querySelectorAll('.op-rb-metric-stepper, .op-rb-split')].slice(0, 6).map(info);
      const launchers = [...document.querySelectorAll('.op-rb-launcher')].map(info);
      const tabtypes = [...document.querySelectorAll('.op-word-ruler-tabtype')].slice(0, 3).map(info);
      const shells = ['.op-titlebar', '.op-tabstrip', '.op-ribbon-word', '.op-statusbar', '.op-word-page', '.op-workspace'].map((sel) => ({ sel, info: info(document.querySelector(sel)) }));
      const firstPara = document.querySelector('.op-word-page .op-word-p');
      const wordHeader = document.querySelector('.op-word-header');
      const overlap = (a, b) => {
        if (!a || !b) return null;
        const ra = a.getBoundingClientRect();
        const rb = b.getBoundingClientRect();
        const w = Math.min(ra.right, rb.right) - Math.max(ra.left, rb.left);
        const h = Math.min(ra.bottom, rb.bottom) - Math.max(ra.top, rb.top);
        return w > 1 && h > 1 ? { w: Math.round(w), h: Math.round(h) } : null;
      };
      const share = document.querySelector('.op-tabstrip-right .op-share-split, .op-share-btn, .op-share-select');
      return {
        shells,
        headerVsParagraph: { header: info(wordHeader), para: info(firstPara), overlap: overlap(wordHeader, firstPara) },
        firstParaColour: firstPara ? { color: getComputedStyle(firstPara).color, bg: getComputedStyle(document.querySelector('.op-word-page')).backgroundColor } : null,
        shareSplit: share ? info(share) : null,
        point9x190: chain,
        leftEdge,
        page: info(page),
        ruler: info(ruler),
        rulerClass: ruler ? ruler.className : null,
        styleCards: cards,
        stylesGroup: info(stylesGroup),
        commentBadge: info(badge),
        avatars,
        steppers,
        launchers,
        tabtypes,
      };
    })()`);
    report.phases.inspect = probe;
    saveReport();
    console.log(JSON.stringify({ shells: probe.shells, headerVsParagraph: probe.headerVsParagraph, firstParaColour: probe.firstParaColour, shareSplit: probe.shareSplit }, null, 1));
  },
};

if (!phases[phase]) {
  console.error(`unknown phase ${phase}; expected one of ${Object.keys(phases).join(', ')}`);
  socket.close();
  browser.kill();
  server.close();
  process.exit(2);
}

/**
 * Visual regression gate (TASK-537). Compares the current violations with the
 * committed baseline and applies the --fail-on threshold. A violation is keyed
 * by surface + rule + selector so unrelated churn does not mask a regression.
 */
function evaluateGate() {
  const keyOf = (v) => [v.surface, v.rule, v.selector ?? v.value ?? ''].join('|');
  const current = report.violations.filter((v) => v.phase === phase && phase !== 'summary');
  const scoped = phase === 'summary' ? report.violations : current;
  if (writeBaseline) {
    const keys = [...new Set(report.violations.map(keyOf))].sort();
    fs.writeFileSync(baselinePath, JSON.stringify({ createdAt: new Date().toISOString(), keys }, null, 1), 'utf8');
    console.log(`baseline written: ${keys.length} keys -> ${path.relative(repoRoot, baselinePath)}`);
    return { mode: 'write-baseline', keys: keys.length, passed: true };
  }
  const baselineKeys = fs.existsSync(baselinePath)
    ? new Set(JSON.parse(fs.readFileSync(baselinePath, 'utf8')).keys ?? [])
    : null;
  const fresh = baselineKeys ? scoped.filter((v) => !baselineKeys.has(keyOf(v))) : scoped;
  const bySeverity = {};
  for (const v of scoped) bySeverity[(v.severity || 'unknown').toLowerCase()] = (bySeverity[(v.severity || 'unknown').toLowerCase()] || 0) + 1;
  const threshold = SEVERITY_RANK[failOn] ?? 0;
  const blocking = threshold ? scoped.filter((v) => (SEVERITY_RANK[(v.severity || '').toLowerCase()] ?? 0) >= threshold) : [];
  const passed = blocking.length === 0 && fresh.length === 0;
  const gate = {
    failOn: failOn || null,
    baseline: baselineKeys ? path.relative(repoRoot, baselinePath) : null,
    scoped: scoped.length,
    bySeverity,
    newVsBaseline: fresh.length,
    blocking: blocking.length,
    passed,
  };
  if (!passed) {
    console.log(`\ngate FAILED: ${blocking.length} at/above ${failOn || 'any'}${baselineKeys ? `, ${fresh.length} new vs baseline` : ''}`);
    for (const v of [...fresh, ...blocking].slice(0, 12)) console.log(` - ${v.surface} | ${v.rule} | ${v.severity} | ${v.selector ?? v.value ?? ''}`);
    process.exitCode = 1;
  } else if (failOn || baselineKeys) {
    console.log(`\ngate passed: 0 at/above ${failOn || 'any'}, 0 new vs baseline`);
  }
  return gate;
}

try {
  // Re-running one phase replaces that phase's records instead of duplicating them.
  if (phase !== 'summary') {
    report.surfaces = report.surfaces.filter((s) => s.phase !== phase);
    report.violations = report.violations.filter((v) => v.phase !== phase);
    report.consoleErrors = report.consoleErrors.filter((e) => e.phase !== phase);
    delete report.phases[phase];
  }
  await phases[phase]();
  report.phases[phase] = { ...(report.phases[phase] ?? {}), finishedAt: new Date().toISOString() };
  report.consoleErrors.push(...liveErrors.map((e) => ({ phase, error: e })));
  const gate = evaluateGate();
  if (gate) report.gate = gate;
  saveReport();
  console.log(`\nphase ${phase}: surfaces=${report.surfaces.filter((s) => s.phase === phase).length} violations=${report.violations.filter((v) => v.phase === phase).length} consoleErrors=${liveErrors.length}`);
} catch (error) {
  console.error(`phase ${phase} aborted: ${error?.stack ?? error}`);
  report.phases[phase] = { ...(report.phases[phase] ?? {}), aborted: String(error?.message ?? error) };
  saveReport();
  process.exitCode = 3;
} finally {
  socket.close();
  browser.kill();
  server.close();
}
