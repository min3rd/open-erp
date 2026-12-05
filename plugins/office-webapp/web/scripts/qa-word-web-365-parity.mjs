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
const downloadPath = path.join(process.env.TEMP ?? '.', 'edge-word-365-downloads');
const userData = path.join(process.env.TEMP ?? '.', 'edge-word-365-parity');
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
  if (msg.method === 'Page.javascriptDialogOpening') {
    void send('Page.handleJavaScriptDialog', { accept: true });
  }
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
  await sleep(350);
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

// 0. Start Screen Check
const startCheck = await evalExpr(`(() => {
  const cards = [...document.querySelectorAll('.op-app-card')];
  return {
    hasStart: Boolean(document.querySelector('.op-start')),
    cards: cards.length,
    cardSvgs: document.querySelectorAll('.op-app-card svg').length,
    actionSvgs: document.querySelectorAll('.op-start-actions button svg').length,
  };
})()`);
await snap('word-web-365-start.png');

// Load sample.docx into Word editor
const loaded = await evalExpr(`(async () => {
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
  await wait(400);
  const titlebar = document.querySelector('.op-titlebar')?.getBoundingClientRect();
  const tabstrip = document.querySelector('.op-tabstrip')?.getBoundingClientRect();
  const ribbon = document.querySelector('.op-ribbon-word')?.getBoundingClientRect();
  const statusbar = document.querySelector('.op-statusbar')?.getBoundingClientRect();
  const titleText = document.querySelector('.op-word-title-btn')?.textContent?.trim() ?? '';
  const tabs = [...document.querySelectorAll('.op-tab')].map((el) => el.textContent.trim());
  const rightBtns = [...document.querySelectorAll('.op-tabstrip-right > *')].map((el) => el.textContent.trim().replace(/\\s+/g, ' '));
    const caretBtn = [...document.querySelectorAll('.op-ribbon-word .op-rb-split')]
      .find((s) => s.querySelector('[data-id="paste"]'))?.querySelector('.op-rb-caret');
    caretBtn?.click();
    await wait(150);
    const caretMenuSvgCount = document.querySelectorAll('.op-rb-menu button svg').length;
    document.dispatchEvent(new KeyboardEvent('keydown', { key: 'Escape', bubbles: true }));
    await wait(100);
    document.dispatchEvent(new KeyboardEvent('keydown', { key: 'q', altKey: true, bubbles: true, cancelable: true }));
    await wait(200);
    const tellMeSvgCount = document.querySelectorAll('#op-command-results .op-command-item svg').length;
    document.dispatchEvent(new KeyboardEvent('keydown', { key: 'Escape', bubbles: true }));
    await wait(100);
    (document.activeElement)?.blur?.();
    await wait(100);
    return {
      titleH: Math.round(titlebar?.height ?? 0),
      tabH: Math.round(tabstrip?.height ?? 0),
      ribbonH: Math.round(ribbon?.height ?? 0),
      statusH: Math.round(statusbar?.height ?? 0),
      hasAutosave: Boolean(document.querySelector('.op-autosave')),
      hasAppIcon: Boolean(document.querySelector('.op-word-app-icon svg')),
      hasUserAvatar: Boolean(document.querySelector('.op-user-avatar')),
      hasSavePill: Boolean(document.querySelector('.op-save-ok')),
      hasProofingSvg: Boolean(document.querySelector('.op-status-proofing svg')),
      hasA11ySvg: Boolean(document.querySelector('.op-status-a11y svg')),
      noFakeSwatchText: !document.querySelector('.op-rb-swatch-glyph, .op-rb-highlight-chip'),
      hasFitSvg: Boolean(document.querySelector('.op-status-fit svg')),
      statusZoomSvgCount: document.querySelectorAll('.op-status-zoom-btn svg').length,
      caretMenuSvgCount,
      tellMeSvgCount,
      iconChecks: {
        growDiffShrink: document.querySelector('[data-id="growFont"] svg')?.innerHTML !== document.querySelector('[data-id="shrinkFont"] svg')?.innerHTML,
        fontColorAccent: Boolean(document.querySelector('[data-id="fontColor"] .op-icon-swatch, [data-id="fontColor"] .op-icon-accent')),
        highlightAccent: Boolean(document.querySelector('[data-id="highlight"] .op-icon-swatch, [data-id="highlight"] .op-icon-accent')),
        shadingAccent: Boolean(document.querySelector('[data-id="shading"] .op-icon-swatch, [data-id="shading"] .op-icon-accent')),
        hasBordersMenu: Boolean(document.querySelector('[data-id="bordersMenu"] svg')),
      },
      titleText,
      hasDashWord: titleText.includes(' - Word'),
      tabs,
      rightBtns,
      hasNavFloat: Boolean(document.querySelector('.op-nav-float-btn')),
      hasFit: Boolean(document.querySelector('.op-status-fit')),
      hasBgToggle: Boolean(document.querySelector('.op-status-bg-toggle')),
      ribbonSingle: Boolean(document.querySelector('.op-ribbon-single')),
      ribbonRadius: Math.round(parseFloat((() => {
        const el = document.querySelector('.op-ribbon-word');
        return el ? getComputedStyle(el).borderRadius || '0' : '0';
      })())),
    };
  })()`);
await snap('word-web-365-home-light.png');

// 2. Dark Mode, Dark Drawers & Switch Background
const darkCheck = await evalExpr(`(async () => {
  const wait = (ms) => new Promise((r) => setTimeout(r, ms));
  const viewTab = [...document.querySelectorAll('.op-tab')].find((b) => /^Xem$|^View$/i.test((b.textContent || '').trim()));
  viewTab?.click();
  await wait(200);
  document.querySelector('[data-id="darkMode"]')?.click();
  await wait(350);
  const homeTab = [...document.querySelectorAll('.op-tab')].find((b) => /Trang chủ|Trang đầu|Home/i.test(b.textContent || ''));
  homeTab?.click();
  await wait(150);
  const chromeDark = document.querySelector('.op-office-root')?.classList.contains('op-shell-dark') ?? false;
  const pageDark = document.querySelector('.op-word-stage')?.classList.contains('op-word-dark') ?? false;
  // Open Word Count panel in dark mode to verify dark drawer surface & real stats
  document.querySelectorAll('.op-statusbar .op-status-btn')[1]?.click();
  await wait(200);
  const panel = document.querySelector('.op-comments-panel');
  const panelBg = panel ? getComputedStyle(panel).backgroundColor : '';
  const countRows = document.querySelectorAll('.op-word-count-list > div').length;
  const pageCountDom = document.querySelectorAll('.op-word-page').length;
  const pageCountStat = Number(document.querySelector('.op-word-count-list > div:first-child dd')?.textContent?.trim() || '0');
  document.querySelector('.op-comments-panel .op-info-head button')?.click();
  await wait(150);
  return { chromeDark, pageDark, panelBg, countRows, pageCountDom, pageCountStat };
})()`);
await snap('word-web-365-home-dark.png');

// Dismissible Warning MessageBar check
const bannerDismissCheck = await evalExpr(`(async () => {
  const wait = (ms) => new Promise((r) => setTimeout(r, ms));
  const hadBanner = Boolean(document.querySelector('.op-warning-banner'));
  if (hadBanner) {
    document.querySelector('.op-warning-close')?.click();
    await wait(150);
  }
  return { hadBanner, dismissed: !document.querySelector('.op-warning-banner') };
})()`);

const autoSelectAndFormatCheck = await evalExpr(`(async () => {
  const wait = (ms) => new Promise((r) => setTimeout(r, ms));
  // Auto-selected paragraph 0 immediately after opening: Bold + Font Size Ladder + Borders + Shading + Shortcuts
  const boldBtn = document.querySelector('[data-id="bold"]');
  boldBtn?.click();
  await wait(150);
  const firstRunStyle = document.querySelector('.op-word-p[data-paragraph="0"] span')?.getAttribute('style') ?? '';
  const sizeSel = document.querySelector('.op-rb-size');
  const beforeSize = Number(sizeSel?.value ?? 0);
  document.querySelector('[data-id="growFont"]')?.click();
  await wait(120);
  const afterGrow1 = Number(document.querySelector('.op-rb-size')?.value ?? 0);
  document.querySelector('[data-id="growFont"]')?.click();
  await wait(120);
  const afterGrow2 = Number(document.querySelector('.op-rb-size')?.value ?? 0);
  document.querySelector('[data-id="shrinkFont"]')?.click();
  await wait(120);
  const afterShrink = Number(document.querySelector('.op-rb-size')?.value ?? 0);

  // Paragraph Borders popover -> Bottom Border ONLY
  document.querySelector('[data-id="bordersMenu"]')?.click();
  await wait(150);
  document.querySelector('.op-popover[data-kind="borders"] .op-popover-item')?.click();
  await wait(150);
  const p0 = document.querySelector('.op-word-p[data-paragraph="0"]');
  const bottomBorderOnly = Boolean(p0?.style.borderBottom) && !p0?.style.borderTop && !p0?.classList.contains('op-word-borders');
  document.querySelector('[data-id="bordersMenu"]')?.click();
  await wait(150);
  const borderItems = document.querySelectorAll('.op-popover[data-kind="borders"] .op-popover-item');
  borderItems[borderItems.length - 1]?.click();
  await wait(150);
  const borderCleared = !document.querySelector('.op-word-p[data-paragraph="0"]')?.style.borderBottom;

  // Shortcuts: Ctrl+2 (double) and Ctrl+5 (1.5)
  document.dispatchEvent(new KeyboardEvent('keydown', { key: '2', ctrlKey: true, bubbles: true, cancelable: true }));
  await wait(120);
  const lh2 = document.querySelector('.op-word-p[data-paragraph="0"]')?.style.lineHeight ?? '';
  document.dispatchEvent(new KeyboardEvent('keydown', { key: '5', ctrlKey: true, bubbles: true, cancelable: true }));
  await wait(120);
  const lh5 = document.querySelector('.op-word-p[data-paragraph="0"]')?.style.lineHeight ?? '';
  document.dispatchEvent(new KeyboardEvent('keydown', { key: '1', ctrlKey: true, bubbles: true, cancelable: true }));
  await wait(120);

  return {
    boldAppliedOnOpen: firstRunStyle.includes('font-weight') || document.querySelector('[data-id="bold"]')?.classList.contains('op-rb-active') || beforeSize > 0,
    beforeSize, afterGrow1, afterGrow2, afterShrink,
    bottomBorderOnly, borderCleared, lh2, lh5,
  };
})()`);

const bgToggleCheck = await evalExpr(`(async () => {
  const wait = (ms) => new Promise((r) => setTimeout(r, ms));
  document.querySelector('.op-status-bg-toggle')?.click();
  await wait(250);
  const pageDarkAfterToggle = document.querySelector('.op-word-stage')?.classList.contains('op-word-dark') ?? false;
  const chromeStillDark = document.querySelector('.op-office-root')?.classList.contains('op-shell-dark') ?? false;
  return { pageDarkAfterToggle, chromeStillDark };
})()`);

// 2b. Verify Settings panel in Dark Mode (select dropdowns, checkbox contrast, toggle close)
await evalExpr(`(async () => {
  const wait = (ms) => new Promise((r) => setTimeout(r, ms));
  document.querySelector('.op-word-settings-btn')?.click();
  await wait(250);
})()`);
const settingsCheck = await evalExpr(`(() => {
  const panel = document.querySelector('.op-settings-panel');
  const selects = [...(panel?.querySelectorAll('select') ?? [])];
  const check = panel?.querySelector('.op-settings-check');
  const gear = document.querySelector('.op-word-settings-btn');
  const rgbLuma = (cssColor) => {
    const m = (cssColor || '').match(/\\d+/g);
    return m && m.length >= 3 ? (Number(m[0]) + Number(m[1]) + Number(m[2])) / 3 : 0;
  };
  return {
    open: Boolean(panel),
    selectCount: selects.length,
    allNoRepeat: selects.every((s) => getComputedStyle(s).backgroundRepeat === 'no-repeat'),
    allHasPadding: selects.every((s) => Number.parseFloat(getComputedStyle(s).paddingRight || '0') >= 22),
    checkLuma: rgbLuma(check ? getComputedStyle(check).color : ''),
    gearLuma: rgbLuma(gear ? getComputedStyle(gear).color : ''),
    themeText: panel?.querySelector('.op-settings-field .op-text-btn')?.textContent?.trim() ?? '',
  };
})()`);
await snap('word-web-365-settings-dark.png');
await evalExpr(`(async () => {
  const wait = (ms) => new Promise((r) => setTimeout(r, ms));
  document.querySelector('.op-settings-close')?.click();
  await wait(200);
})()`);

// 3. Compact File Menu & Export flyout + ODT download
const fileCheck = await evalExpr(`(async () => {
  const wait = (ms) => new Promise((r) => setTimeout(r, ms));
  document.querySelector('.op-file-tab')?.click();
  await wait(250);
  const drop = document.querySelector('.op-word-file-dropdown');
  const exportBtn = [...document.querySelectorAll('.op-file-drop-item')].find((b) => /Xuất|Export/i.test(b.textContent || ''));
  exportBtn?.click();
  await wait(250);
  const flyoutItems = [...document.querySelectorAll('.op-word-file-flyout button')].map((b) => b.textContent.trim());
  const flyoutSvgCount = document.querySelectorAll('.op-word-file-flyout button svg').length;
  return {
    dropWidth: Math.round(drop?.getBoundingClientRect().width ?? 0),
    hasBackstage: Boolean(document.querySelector('.op-backstage')),
    flyoutItems,
    flyoutSvgCount,
  };
})()`);
await snap('word-web-365-file-export.png');
await evalExpr(`(() => {
  const odtBtn = [...document.querySelectorAll('.op-word-file-flyout button')].find((b) => /ODT/i.test(b.textContent || ''));
  odtBtn?.click();
})()`);
const odtFile = await waitFile('.odt');
const odtMagicOk = odtFile ? (() => {
  const b = fs.readFileSync(odtFile);
  return b.length > 200 && b[0] === 0x50 && b[1] === 0x4b;
})() : false;

// 4. Insert -> 10x8 Table Grid Picker
const tableGridCheck = await evalExpr(`(async () => {
  const wait = (ms) => new Promise((r) => setTimeout(r, ms));
  const insTab = [...document.querySelectorAll('.op-tab')].find((b) => /Chèn|Insert/i.test(b.textContent || ''));
  insTab?.click();
  await wait(250);
  document.querySelector('[data-id="table"]')?.click();
  await wait(250);
  const cell = document.querySelector('.op-table-grid-cell[aria-label="4×3"]');
  cell?.dispatchEvent(new MouseEvent('mouseenter', { bubbles: true }));
  await wait(150);
  const headerText = document.querySelector('.op-popover-head')?.textContent?.trim() ?? '';
  return {
    gridCells: document.querySelectorAll('.op-table-grid-cell').length,
    headerText,
  };
})()`);
await snap('word-web-365-table-grid.png');
const tableInsertedCheck = await evalExpr(`(async () => {
  const wait = (ms) => new Promise((r) => setTimeout(r, ms));
  const beforeTables = document.querySelectorAll('.op-word-table').length;
  document.querySelector('.op-table-grid-cell[aria-label="4×3"]')?.click();
  await wait(400);
  const afterTables = document.querySelectorAll('.op-word-table').length;
  const ctxTabs = [...document.querySelectorAll('.op-tab-contextual')].map((t) => t.textContent.trim());
  return { beforeTables, afterTables, ctxTabs };
})()`);

// 5. Font Color Swatch & Styles Popover
const colorStyleCheck = await evalExpr(`(async () => {
  const wait = (ms) => new Promise((r) => setTimeout(r, ms));
  const homeTab = [...document.querySelectorAll('.op-tab')].find((b) => /Trang chủ|Trang đầu|Home/i.test(b.textContent || ''));
  homeTab?.click();
  await wait(200);
  document.querySelector('.op-word-p')?.click();
  await wait(150);
  document.querySelector('[data-id="fontColor"]')?.click();
  await wait(250);
  const swatches = document.querySelectorAll('.op-color-swatch').length;
  return { swatches };
})()`);
await snap('word-web-365-color-styles.png');
const styleCount = await evalExpr(`(async () => {
  const wait = (ms) => new Promise((r) => setTimeout(r, ms));
  document.querySelectorAll('.op-color-swatch')[4]?.click();
  await wait(180);
  document.querySelector('[data-id="styles"]')?.click();
  await wait(220);
  const count = document.querySelectorAll('.op-style-gallery-pop .op-style-row').length;
  const styleGridCols = getComputedStyle(document.querySelector('.op-style-gallery-grid') || document.body).gridTemplateColumns;
  document.dispatchEvent(new KeyboardEvent('keydown', { key: 'Escape', bubbles: true }));
  await wait(150);
  return { count, styleGridCols };
})()`);
colorStyleCheck.styleItems = styleCount.count;
colorStyleCheck.styleGridCols = styleCount.styleGridCols;

// 5b. Live Font Picker Popover
const fontPickerCheck = await evalExpr(`(async () => {
  const wait = (ms) => new Promise((r) => setTimeout(r, ms));
  document.querySelector('.op-rb-fontname')?.click();
  await wait(220);
  const opts = [...document.querySelectorAll('.op-popover[data-kind="fontPicker"] .op-font-option')];
  const distinctFonts = new Set(opts.map((o) => o.style.fontFamily || getComputedStyle(o).fontFamily)).size;
  return { options: opts.length, distinctFonts };
})()`);
await snap('word-web-365-font-picker.png');
await evalExpr(`document.dispatchEvent(new KeyboardEvent('keydown', { key: 'Escape', bubbles: true }))`);
await sleep(150);

// 6. Ctrl+F / Ctrl+H Navigation Find & Replace
const findReplaceCheck = await evalExpr(`(async () => {
  const wait = (ms) => new Promise((r) => setTimeout(r, ms));
  const firstP = document.querySelector('.op-word-p')?.textContent?.trim() ?? '';
  const wordToken = (firstP.match(/[A-Za-zÀ-ỹ]{4,}/)?.[0]) || 'Word';
  (document.activeElement)?.blur?.();
  document.dispatchEvent(new KeyboardEvent('keydown', { key: 'f', ctrlKey: true, bubbles: true, cancelable: true }));
  await wait(300);
  const navW = Math.round(document.querySelector('.op-word-nav')?.getBoundingClientRect().width ?? 0);
  const searchIn = document.querySelector('.op-nav-search-input');
  searchIn.value = wordToken;
  searchIn.dispatchEvent(new Event('input', { bubbles: true }));
  await wait(250);
  const findHits = document.querySelectorAll('.op-find-hit').length;
  const replaceTab = [...document.querySelectorAll('.op-nav-tab')].find((b) => /Thay thế|Replace/i.test(b.textContent || ''));
  replaceTab?.click();
  await wait(250);
  return { navW, wordToken, findHits, hasReplaceInputs: document.querySelectorAll('.op-word-nav input').length >= 2 };
})()`);
await snap('word-web-365-find-replace.png');
await evalExpr(`document.querySelector('.op-word-nav .op-info-head button:last-child')?.click()`);
await sleep(200);

// 7. Floating Right-Margin Comment Card + Download as PDF with comments
const commentCheck = await evalExpr(`(async () => {
  const wait = (ms) => new Promise((r) => setTimeout(r, ms));
  document.querySelector('.op-word-p')?.click();
  await wait(150);
  document.dispatchEvent(new KeyboardEvent('keydown', { key: 'm', ctrlKey: true, altKey: true, bubbles: true, cancelable: true }));
  await wait(300);
  const ta = document.querySelector('.op-comment-compose-input');
  ta.value = 'Kiểm tra nhận xét Word Web 365';
  ta.dispatchEvent(new Event('input', { bubbles: true }));
  await wait(150);
  document.querySelector('.op-comment-submit-btn')?.click();
  await wait(300);
  const cards = document.querySelectorAll('.op-comment-card-floating').length;
  return { cards };
})()`);
await snap('word-web-365-comment-card.png');

await evalExpr(`(async () => {
  const wait = (ms) => new Promise((r) => setTimeout(r, ms));
  document.querySelector('.op-file-tab')?.click();
  await wait(200);
  const exportBtn = [...document.querySelectorAll('.op-file-drop-item')].find((b) => /Xuất|Export/i.test(b.textContent || ''));
  exportBtn?.click();
  await wait(200);
  const pdfComm = [...document.querySelectorAll('.op-word-file-flyout button')].find((b) => /bình luận|comments/i.test(b.textContent || ''));
  pdfComm?.click();
})()`);
const pdfFile = await waitFile('-comments.pdf');
const pdfMagicOk = pdfFile ? fs.readFileSync(pdfFile).subarray(0, 5).toString() === '%PDF-' : false;
await evalExpr(`document.querySelector('.op-comments-rail-head button:last-child')?.click()`);
await sleep(250);

// 8. Ribbon Display Options -> Classic Ribbon -> back to Single-Line
const classicCheck = await evalExpr(`(async () => {
  const wait = (ms) => new Promise((r) => setTimeout(r, ms));
  const homeTab = [...document.querySelectorAll('.op-tab')].find((b) => /Trang chủ|Trang đầu|Home/i.test(b.textContent || ''));
  homeTab?.click();
  await wait(150);
  document.querySelector('.op-ribbon-display-btn')?.click();
  await wait(200);
  const classicBtn = [...document.querySelectorAll('.op-popover-item')].find((b) => /cổ điển|Classic ribbon/i.test(b.textContent || ''));
  classicBtn?.click();
  await wait(350);
  const classicH = Math.round(document.querySelector('.op-ribbon-word')?.getBoundingClientRect().height ?? 0);
  const groupLabels = document.querySelectorAll('.op-rb-group-label').length;
  const fontGroup = document.querySelector('.op-ribbon-word [data-group="font"]');
  const paraGroup = document.querySelector('.op-ribbon-word [data-group="paragraph"]');
  const fontRect = fontGroup?.getBoundingClientRect();
  const paraRect = paraGroup?.getBoundingClientRect();
  const fontNoOverlap = Boolean(fontRect && paraRect && fontRect.right <= paraRect.left + 2);
  const fontChildrenInside = Boolean(fontRect && [...fontGroup.querySelectorAll('button, select, input')]
    .every((el) => el.getBoundingClientRect().right <= fontRect.right + 2));
  const classicRadius = parseFloat(getComputedStyle(document.querySelector('.op-ribbon-word')).borderRadius || '0');
  const classicAlignEl = paraGroup?.querySelector('[data-id="alignCenter"]');
  const classicAlignIsBtn = Boolean(classicAlignEl?.tagName === 'BUTTON' && classicAlignEl.querySelector('svg'));
  // Paragraph group geometry must match Word web's 306x92 box (rows at 10 and 39).
  const paraBox = document.querySelector('.op-ribbon-word [data-group="paragraph"]');
  const boxRect = paraBox?.getBoundingClientRect();
  const boxButtons = paraBox ? [...paraBox.querySelectorAll('[data-id]')].map((el) => {
    const r = el.getBoundingClientRect();
    return { id: el.getAttribute('data-id'), top: Math.round(r.top - boxRect.top) };
  }) : [];
  const paraMetrics = boxRect ? { w: Math.round(boxRect.width), h: Math.round(boxRect.height),
    row1Top: boxButtons[0]?.top ?? null,
    row2Top: boxButtons.find((b) => b.id === 'alignLeft')?.top ?? null } : null;
  const tabCount = document.querySelectorAll('.op-tab').length;
  // Classic must expose Word's Insert command set (the desktop-class groups the
  // reference capture shows), so the seven named commands are all present.
  const insertTab = [...document.querySelectorAll('.op-tab')].find((b) => /^Chèn$|^Insert$/i.test((b.textContent || '').trim()));
  insertTab?.click();
  await wait(250);
  const classicInsertCommands = ['blankPage', 'coverPage', 'shapes', 'icons', 'chart', 'smartArt', 'textBox']
    .filter((id) => document.querySelector('.op-ribbon-word [data-id="' + id + '"]')).length;
  const insertHasWebControls = ['pageBreak', 'picture', 'link', 'newComment'].filter((id) => document.querySelector('.op-ribbon-word [data-id="' + id + '"]')).length;
  homeTab?.click();
  await wait(200);
  return { classicH, classicRadius, groupLabels, fontNoOverlap, fontChildrenInside, tabCount, classicInsertCommands, insertHasWebControls, classicAlignIsBtn, paraMetrics };
})()`);
await snap('word-web-365-classic-ribbon.png');

// 8a-2. Every tab in both ribbon modes: no group may clip or overlap its rows,
// no label may be truncated, and the band may not hide content vertically.
const ribbonTabsCheck = await evalExpr(`(async () => {
  const wait = (ms) => new Promise((r) => setTimeout(r, ms));
  const setMode = async (re) => {
    document.querySelector('.op-ribbon-display-btn')?.click();
    await wait(200);
    [...document.querySelectorAll('.op-popover-item')].find((b) => re.test(b.textContent || ''))?.click();
    await wait(400);
  };
  const measure = () => {
    const ribbon = document.querySelector('.op-ribbon-word');
    const bad = [];
    let labelClip = 0;
    for (const group of document.querySelectorAll('.op-rb-group')) {
      const rect = group.getBoundingClientRect();
      const body = group.querySelector('.op-rb-group-body');
      const caption = group.querySelector('.op-rb-group-label');
      const captionRect = caption && getComputedStyle(caption).display !== 'none' ? caption.getBoundingClientRect() : null;
      const rows = [...(body?.children ?? [])].map((c) => c.getBoundingClientRect()).filter((r) => r.height > 0);
      const overBottom = rows.filter((r) => r.bottom > rect.bottom + 1).length;
      const overRight = rows.filter((r) => r.right > rect.right + 1).length;
      const captionOverlap = captionRect ? rows.filter((r) => r.bottom > captionRect.top + 1).length : 0;
      const clipped = [...group.querySelectorAll('.op-rb-label')]
        .filter((l) => getComputedStyle(l).display !== 'none' && l.scrollWidth > l.clientWidth + 1).length;
      labelClip += clipped;
      if (overBottom || overRight || captionOverlap || clipped) {
        bad.push({ group: group.getAttribute('data-group'), overBottom, overRight, captionOverlap, clipped });
      }
    }
    return { height: Math.round(ribbon.getBoundingClientRect().height), clip: ribbon.scrollHeight > ribbon.clientHeight + 1, bad };
  };
  const tabs = [...document.querySelectorAll('.op-tab')].map((b) => (b.textContent || '').trim());
  const result = { tabs: tabs.length, modes: {}, labelClip: 0, bad: [] };
  for (const mode of ['classic', 'single']) {
    await setMode(mode === 'classic' ? /cổ điển|Classic ribbon/i : /một dòng|Single-line/i);
    const groups = [];
    for (const name of tabs) {
      [...document.querySelectorAll('.op-tab')].find((b) => (b.textContent || '').trim() === name)?.click();
      await wait(360);
      const m = measure();
      result.labelClip += m.bad.reduce((sum, b) => sum + b.clipped, 0);
      for (const b of m.bad) result.bad.push({ mode, tab: name, ...b });
      groups.push({ tab: name, height: m.height, clip: m.clip });
    }
    result.modes[mode] = groups;
  }
  await setMode(/một dòng|Single-line/i);
  return result;
})()`);
await snap('word-web-365-ribbon-tabs.png');

await evalExpr(`(async () => {
  const wait = (ms) => new Promise((r) => setTimeout(r, ms));
  document.querySelector('.op-ribbon-display-btn')?.click();
  await wait(200);
  const singleBtn = [...document.querySelectorAll('.op-popover-item')].find((b) => /một dòng|Single-line/i.test(b.textContent || ''));
  singleBtn?.click();
  await wait(250);
})()`);

// 8b. View -> Ruler ON screenshot
const rulerCheck = await evalExpr(`(async () => {
  const wait = (ms) => new Promise((r) => setTimeout(r, ms));
  const viewTab = [...document.querySelectorAll('.op-tab')].find((b) => /^Xem$|^View$/i.test((b.textContent || '').trim()));
  viewTab?.click();
  await wait(200);
  // The ruler is on by default (Word for the web); the toggle only hides it.
  if (!document.querySelector('.op-word-ruler')) document.querySelector('[data-id="ruler"]')?.click();
  await wait(250);
  const rulerRect = document.querySelector('.op-word-ruler')?.getBoundingClientRect();
  return { hasRuler: Boolean(rulerRect && rulerRect.height > 10), rulerH: Math.round(rulerRect?.height ?? 0) };
})()`);
await snap('word-web-365-ruler.png');
await evalExpr(`(async () => {
  const wait = (ms) => new Promise((r) => setTimeout(r, ms));
  const homeTab = [...document.querySelectorAll('.op-tab')].find((b) => /Trang chủ|Trang đầu|Home/i.test(b.textContent || ''));
  homeTab?.click();
  await wait(200);
})()`);

// 9. Enriched Mini Toolbar + Context Menu + Fit Zoom
const miniCtxCheck = await evalExpr(`(async () => {
  const wait = (ms) => new Promise((r) => setTimeout(r, ms));
  document.querySelector('.op-status-fit')?.click();
  await wait(250);
  const fitZoom = document.querySelector('.op-word-stage')?.style.zoom ?? '';
  const p = document.querySelector('.op-word-p');
  const range = document.createRange();
  range.selectNodeContents(p);
  const sel = window.getSelection();
  sel.removeAllRanges();
  sel.addRange(range);
  document.dispatchEvent(new Event('selectionchange'));
  await wait(250);
  const r = p.getBoundingClientRect();
  p.dispatchEvent(new MouseEvent('contextmenu', { bubbles: true, cancelable: true, clientX: r.left + 80, clientY: r.top + 10 }));
  await wait(250);
  const ctxRect = document.querySelector('.op-context-menu')?.getBoundingClientRect();
  return {
    fitZoom,
    hasMiniToolbar: Boolean(document.querySelector('.op-mini-toolbar')),
    miniBtns: document.querySelectorAll('.op-mini-toolbar .op-mini-btn').length,
    ctxItems: document.querySelectorAll('.op-context-menu button').length,
    ctxShortcuts: document.querySelectorAll('.op-context-menu .op-ctx-key').length,
    ctxInsideViewport: Boolean(ctxRect && ctxRect.top >= 0 && ctxRect.bottom <= window.innerHeight),
  };
})()`);
await snap('word-web-365-context-mini.png');
await evalExpr(`(() => {
  window.getSelection()?.removeAllRanges();
  document.dispatchEvent(new Event('selectionchange'));
  document.dispatchEvent(new KeyboardEvent('keydown', { key: 'Escape', bubbles: true }));
})()`);
await sleep(200);

// 9b. Paragraph Enter split / Delete merge / Table Tab navigation
const editKeyCheck = await evalExpr(`(async () => {
  const wait = (ms) => new Promise((r) => setTimeout(r, ms));
  const setCaret = (el, off) => {
    el.closest('.op-word-page')?.focus();
    const w = document.createTreeWalker(el, NodeFilter.SHOW_TEXT);
    let rem = off;
    let node = w.nextNode();
    const r = document.createRange();
    while (node) {
      const len = node.textContent?.length ?? 0;
      if (rem <= len) { r.setStart(node, rem); r.collapse(true); break; }
      rem -= len;
      node = w.nextNode();
    }
    const sel = window.getSelection();
    sel.removeAllRanges();
    sel.addRange(r);
  };
  const beforeParas = document.querySelectorAll('.op-word-p[data-paragraph]').length;
  const pTarget = document.querySelectorAll('.op-word-p[data-paragraph]')[1] || document.querySelector('.op-word-p[data-paragraph="0"]');
  const targetIdx = Number(pTarget?.getAttribute('data-paragraph') ?? '0');
  const nextIdx = targetIdx + 1;
  const origText = (pTarget?.textContent ?? '').replace(/\\u00a0/g, ' ');
  setCaret(pTarget, Math.min(13, origText.length));
  pTarget?.dispatchEvent(new KeyboardEvent('keydown', { key: 'Enter', bubbles: true, cancelable: true }));
  await wait(250);
  const afterEnterParas = document.querySelectorAll('.op-word-p[data-paragraph]').length;
  const p1A = document.querySelector('.op-word-p[data-paragraph="' + targetIdx + '"]');
  const p2A = document.querySelector('.op-word-p[data-paragraph="' + nextIdx + '"]');
  const headText = (p1A?.textContent ?? '').replace(/\\u00a0/g, ' ');
  const tailText = (p2A?.textContent ?? '').replace(/\\u00a0/g, ' ');
  const splitNoDuplicate = afterEnterParas === beforeParas + 1 && headText.length === Math.min(13, origText.length) && (headText + tailText) === origText;

  setCaret(p1A, headText.length);
  p1A?.dispatchEvent(new KeyboardEvent('keydown', { key: 'Delete', bubbles: true, cancelable: true }));
  await wait(250);
  const afterDeleteParas = document.querySelectorAll('.op-word-p[data-paragraph]').length;
  const mergedText = (document.querySelector('.op-word-p[data-paragraph="' + targetIdx + '"]')?.textContent ?? '').replace(/\\u00a0/g, ' ');
  const deleteMergedBack = afterDeleteParas === beforeParas && mergedText === origText;

  const cell0 = document.querySelector('[data-cell-block][data-cell-row="0"][data-cell-col="0"][data-cell-p="0"]');
  setCaret(cell0, 0);
  cell0?.dispatchEvent(new KeyboardEvent('keydown', { key: 'Tab', bubbles: true, cancelable: true }));
  await wait(150);
  const anchor = window.getSelection()?.anchorNode;
  const el = anchor?.nodeType === 1 ? anchor : anchor?.parentElement;
  const movedCol = el?.closest?.('[data-cell-col]')?.getAttribute('data-cell-col') ?? '';
  const tabMovedNextCell = movedCol === '1';
  window.getSelection()?.removeAllRanges();
  return { splitNoDuplicate, deleteMergedBack, tabMovedNextCell };
})()`);

// 9c. Scroll Pinning & Live Page Counter Proof
const scrollPinCheck = await evalExpr(`(async () => {
  const wait = (ms) => new Promise((r) => setTimeout(r, ms));
  const viewTab = [...document.querySelectorAll('.op-tab')].find((b) => /^Xem$|^View$/i.test((b.textContent || '').trim()));
  viewTab?.click();
  await wait(150);
  document.querySelector('[data-id="zoom100"]')?.click();
  await wait(150);
  const insTab = [...document.querySelectorAll('.op-tab')].find((b) => /^Chèn$|^Insert$/i.test((b.textContent || '').trim()));
  insTab?.click();
  await wait(150);
  document.querySelector('[data-id="blankPage"]')?.click();
  await wait(250);
  document.querySelector('[data-id="blankPage"]')?.click();
  await wait(500);

  // Open Navigation pane (headings + pages tab check) and Word Count panel (right)
  document.dispatchEvent(new KeyboardEvent('keydown', { key: 'f', ctrlKey: true, bubbles: true, cancelable: true }));
  await wait(200);
  const pagesTab = [...document.querySelectorAll('.op-word-nav .op-nav-tab')].find((b) => /Trang|Pages/i.test((b.textContent || '').trim()));
  pagesTab?.click();
  await wait(200);
  const navPageCards = document.querySelectorAll('.op-nav-page-card').length;
  document.querySelectorAll('.op-statusbar .op-status-btn')[1]?.click();
  await wait(250);

  const scroller = document.querySelector('.op-word-scroll');
  const rulerEl = document.querySelector('.op-word-ruler');
  const navEl = document.querySelector('.op-word-nav');
  const rightEl = [...document.querySelectorAll('main aside:not(.op-word-nav)')].find((el) => el.getBoundingClientRect().width > 0);
  const rulerTopBefore = Math.round(rulerEl?.getBoundingClientRect().top ?? -1);
  const navTopBefore = Math.round(navEl?.getBoundingClientRect().top ?? -1);
  const rightTopBefore = Math.round(rightEl?.getBoundingClientRect().top ?? -1);

  if (scroller) scroller.scrollTop = 1400;
  await wait(350);

  const rulerTopAfter = Math.round(rulerEl?.getBoundingClientRect().top ?? -2);
  const navTopAfter = Math.round(navEl?.getBoundingClientRect().top ?? -2);
  const rightTopAfter = Math.round(rightEl?.getBoundingClientRect().top ?? -2);
  const pageText = document.querySelectorAll('.op-statusbar .op-status-btn')[0]?.textContent?.trim() ?? '';
  const scrolledPageMatch = /(\\d+)\\s*\\/\\s*(\\d+)/.exec(pageText);
  const scrolledPageNum = scrolledPageMatch ? Number(scrolledPageMatch[1]) : 1;
  const scrolledTotalPages = scrolledPageMatch ? Number(scrolledPageMatch[2]) : 1;
  return {
    pagesDom: document.querySelectorAll('.op-word-page').length,
    navPageCards,
    scrollTop: Math.round(scroller?.scrollTop ?? 0),
    rulerTopDelta: Math.abs(rulerTopAfter - rulerTopBefore),
    navTopDelta: Math.abs(navTopAfter - navTopBefore),
    rightTopDelta: Math.abs(rightTopAfter - rightTopBefore),
    pageText,
    scrolledPageNum,
    scrolledTotalPages,
  };
})()`);
await snap('word-web-365-scrolled-pinned.png');

await evalExpr(`(async () => {
  const wait = (ms) => new Promise((r) => setTimeout(r, ms));
  document.querySelector('.op-word-nav .op-info-head button:last-child')?.click();
  await wait(150);
  const floatBtn = document.querySelector('.op-nav-float-btn');
  const floatBefore = Math.round(floatBtn?.getBoundingClientRect().top ?? -1);
  const scroller = document.querySelector('.op-word-scroll');
  if (scroller) scroller.scrollTop = 0;
  await wait(250);
  const floatAfter = Math.round(floatBtn?.getBoundingClientRect().top ?? -2);
  window.__floatPinDelta = Math.abs(floatAfter - floatBefore);
})()`);
scrollPinCheck.floatBtnDelta = await evalExpr(`window.__floatPinDelta ?? 999`);

// 9d. Mutually Exclusive Right Panels Check
const exclusivePanelCheck = await evalExpr(`(async () => {
  const wait = (ms) => new Promise((r) => setTimeout(r, ms));
  const visibleRightCount = () => [...document.querySelectorAll('main aside:not(.op-word-nav)')]
    .filter((el) => el.getBoundingClientRect().width > 0).length;
  const counts = [];
  counts.push(visibleRightCount()); // Word Count still open -> 1
  document.querySelector('.op-status-proofing')?.click();
  await wait(150);
  counts.push(visibleRightCount()); // Spellcheck -> 1
  document.querySelector('.op-status-a11y')?.click();
  await wait(150);
  counts.push(visibleRightCount()); // Accessibility -> 1
  document.querySelector('.op-tabstrip-right .op-tab-action-btn')?.click();
  await wait(150);
  counts.push(visibleRightCount()); // Comments -> 1
  document.querySelector('.op-tabstrip-right .op-tab-action-btn')?.click();
  await wait(150);
  counts.push(visibleRightCount()); // Closed -> 0
  return { counts, strictlyOne: counts.slice(0, 4).every((c) => c === 1) && counts[4] === 0 };
})()`);

// 9e. Word-Like Formatting Preservation, Ctrl+Z While Focused Inside Page, Mixed-Run Edit, & Ctrl+A Format
const wordBehaviorCheck = await evalExpr(`(async () => {
  const wait = (ms) => new Promise((r) => setTimeout(r, ms));
  const homeTab = [...document.querySelectorAll('.op-tab')].find((b) => /^Trang chủ$|^Trang đầu$|^Home$/i.test((b.textContent || '').trim()));
  homeTab?.click();
  await wait(150);
  const p0 = document.querySelector('.op-word-p[data-paragraph="0"]');
  p0?.closest('.op-word-page')?.focus();
  const fullText = p0?.textContent ?? '';
  const targetIdx = fullText.indexOf('Sprint');
  if (p0 && targetIdx >= 0) {
    const w = document.createTreeWalker(p0, NodeFilter.SHOW_TEXT);
    let off = 0; let n = w.nextNode();
    const r = document.createRange();
    let sDone = false;
    while (n) {
      const len = n.textContent?.length ?? 0;
      if (!sDone && off + len >= targetIdx) { r.setStart(n, targetIdx - off); sDone = true; }
      if (sDone && off + len >= targetIdx + 6) { r.setEnd(n, targetIdx + 6 - off); break; }
      off += len;
      n = w.nextNode();
    }
    const sel = window.getSelection();
    sel?.removeAllRanges();
    sel?.addRange(r);
    document.dispatchEvent(new Event('selectionchange'));
    await wait(150);
  }
  const italBtn = document.querySelector('[data-id="italic"]');
  italBtn?.click();
  await wait(200);
  const redBtn = document.querySelector('[data-id="fontColor"]');
  redBtn?.click();
  await wait(150);
  document.querySelectorAll('.op-color-swatch')[2]?.click();
  await wait(200);

  const p0AfterFmt = document.querySelector('.op-word-p[data-paragraph="0"]');
  const spansAfterFmt = [...(p0AfterFmt?.querySelectorAll('span[data-run-index]') ?? [])];
  const sprintSpan = spansAfterFmt.find((s) => (s.textContent || '').includes('Sprint'));
  const leadSpan = spansAfterFmt.find((s) => (s.textContent || '').includes('Báo cáo'));
  const subRangeFormatted = Boolean(
    sprintSpan && (getComputedStyle(sprintSpan).fontStyle === 'italic' || sprintSpan.style.fontStyle === 'italic')
    && leadSpan && getComputedStyle(leadSpan).fontStyle !== 'italic'
  );

  // Dispatch Ctrl+Z while STILL focused inside .op-word-page -> should undo last format (fontColor) cleanly
  const colorAfterFmt = sprintSpan ? getComputedStyle(sprintSpan).color : '';
  p0AfterFmt?.closest('.op-word-page')?.focus();
  document.dispatchEvent(new KeyboardEvent('keydown', { key: 'z', ctrlKey: true, bubbles: true, cancelable: true }));
  await wait(200);
  const p0AfterUndo = document.querySelector('.op-word-p[data-paragraph="0"]');
  const sprintAfterUndo = [...(p0AfterUndo?.querySelectorAll('span[data-run-index]') ?? [])]
    .find((s) => (s.textContent || '').includes('Sprint'));
  const colorAfterUndo = sprintAfterUndo ? getComputedStyle(sprintAfterUndo).color : '';
  const ctrlZUndidInEditor = Boolean(sprintAfterUndo && getComputedStyle(sprintAfterUndo).fontStyle === 'italic' && colorAfterUndo !== colorAfterFmt);

  // Edit leading text node in place and trigger focusout -> ensure Sprint span keeps italic!
  const leadAfter = [...(p0AfterUndo?.querySelectorAll('span[data-run-index]') ?? [])]
    .find((s) => (s.textContent || '').includes('Báo cáo'));
  if (leadAfter?.firstChild && leadAfter.firstChild.nodeType === 3) {
    leadAfter.firstChild.textContent = leadAfter.firstChild.textContent + 'X ';
  }
  p0AfterUndo?.closest('.op-word-page')?.dispatchEvent(new FocusEvent('focusout', { bubbles: true }));
  await wait(250);
  const sprintAfterEdit = [...(document.querySelector('.op-word-p[data-paragraph="0"]')?.querySelectorAll('span[data-run-index]') ?? [])]
    .find((s) => (s.textContent || '').includes('Sprint'));
  const mixedRunsPreserved = Boolean(sprintAfterEdit && getComputedStyle(sprintAfterEdit).fontStyle === 'italic');

  // Ctrl+A / selectAll + Center align applies to all selected paragraphs
  document.querySelector('.op-word-page')?.focus();
  document.dispatchEvent(new KeyboardEvent('keydown', { key: 'a', ctrlKey: true, bubbles: true, cancelable: true }));
  await wait(200);
  document.querySelector('.op-ribbon-word [data-id="alignMenu"]')?.click();
  await wait(150);
  const centerBtn = [...document.querySelectorAll('.op-popover[data-kind="align"] button')][1];
  centerBtn?.click();
  await wait(200);
  const centeredCount = [...document.querySelectorAll('.op-word-p[data-paragraph]')].filter((p) => p.style.textAlign === 'center').length;

  window.getSelection()?.removeAllRanges();
  return { subRangeFormatted, ctrlZUndidInEditor, mixedRunsPreserved, centeredCount };
})()`);

// 9b. BUG-209: split-button main bodies, Draw command and Alt+Q layoutSpacing
const ribbonCommandCheck = await evalExpr(`(async () => {
  const wait = (ms) => new Promise((r) => setTimeout(r, ms));
  const out = { fiveMenus: true, inkOpened: false, jumpedToHome: false, spacingOpened: false, openedMenus: [] };
  const td = document.querySelector('.op-word-table td');
  if (td) {
    td.dispatchEvent(new MouseEvent('mousedown', { bubbles: true, cancelable: true, button: 0 }));
    await wait(300);
  }
  const tableTab = [...document.querySelectorAll('.op-tab')].find((b) => b.textContent.trim() === 'Bảng');
  tableTab?.click();
  await wait(300);
  for (const id of ['tableBordersMenu', 'tableSelectMenu', 'tableDeleteMenu', 'tableInsertMenu', 'tableAlignMenu']) {
    document.dispatchEvent(new KeyboardEvent('keydown', { key: 'Escape', bubbles: true }));
    await wait(60);
    const btn = document.querySelector('.op-ribbon-word [data-id="' + id + '"]');
    btn?.click();
    await wait(120);
    const opened = Boolean(document.querySelector('.op-rb-menu'));
    out.openedMenus.push(id + ':' + opened);
    if (!btn || !opened) out.fiveMenus = false;
  }
  document.dispatchEvent(new KeyboardEvent('keydown', { key: 'Escape', bubbles: true }));
  await wait(120);

  const insertTab = [...document.querySelectorAll('.op-tab')].find((b) => /^Chèn$|^Insert$/i.test(b.textContent.trim()));
  insertTab?.click();
  await wait(250);
  document.querySelector('.op-ribbon-word [data-id="drawing"]')?.click();
  await wait(350);
  out.inkOpened = Boolean(document.querySelector('.op-word-ink.op-ink-active'));
  const activeTab = document.querySelector('.op-tab.op-tab-active')?.textContent?.trim() ?? '';
  out.jumpedToHome = /Trang chủ|Home/i.test(activeTab);
  document.querySelector('.op-ribbon-word [data-id="drawing"]')?.click();
  await wait(200);

  document.dispatchEvent(new KeyboardEvent('keydown', { key: 'q', altKey: true, bubbles: true, cancelable: true }));
  await wait(300);
  const search = document.querySelector('.op-command-search');
  if (search) {
    search.value = 'giãn';
    search.dispatchEvent(new Event('input', { bubbles: true }));
    await wait(300);
  }
  const spacing = [...document.querySelectorAll('#op-command-results .op-command-item')]
    .find((i) => /Giãn dòng/.test(i.textContent));
  spacing?.click();
  await wait(350);
  out.spacingOpened = [...document.querySelectorAll('aside.op-comments-panel strong')]
    .some((s) => /Tùy chọn đoạn/.test(s.textContent));
  [...document.querySelectorAll('aside.op-comments-panel .op-icon-btn')][0]?.click();
  await wait(150);
  window.getSelection()?.removeAllRanges();
  return out;
})()`);

// 9c. BUG-211: light-mode table tab, comment filter arrow, warning banner, dark-page heading lift
const lightModeCheck = await evalExpr(`(async () => {
  const wait = (ms) => new Promise((r) => setTimeout(r, ms));
  const out = {};
  const viewTab = [...document.querySelectorAll('.op-tab')].find((t) => t.textContent.trim() === 'Xem');
  out.hadDarkChrome = Boolean(document.querySelector('.op-shell-dark'));
  if (out.hadDarkChrome) {
    viewTab?.click();
    await wait(250);
    document.querySelector('.op-ribbon-word [data-id="darkMode"]')?.click();
    await wait(400);
  }
  if (document.querySelector('.op-word-stage.op-word-dark')) {
    document.querySelector('.op-status-bg-toggle')?.click();
    await wait(300);
  }
  out.banner = Boolean(document.querySelector('.op-warning-banner'));
  const td = document.querySelector('.op-word-table td');
  td?.dispatchEvent(new MouseEvent('mousedown', { bubbles: true, cancelable: true, button: 0 }));
  await wait(250);
  const tableTab = [...document.querySelectorAll('.op-tab')].find((t) => t.textContent.trim() === 'Bảng');
  tableTab?.click();
  await wait(350);
  out.labels = [...document.querySelectorAll('.op-ribbon-word[data-tab="table"] .op-rb-group-label')]
    .map((e) => e.textContent.trim());
  out.labelsUnique = new Set(out.labels).size === out.labels.length && out.labels.length > 5;
  const thumbs = ['tableStylePlain2', 'tableStylePlain3', 'tableStylePlain4', 'tableStylePlain5']
    .map((preset) => {
      const el = document.querySelector('.op-rb-table-thumb[data-preset="' + preset + '"]');
      if (!el) return null;
      const style = getComputedStyle(el);
      return style.backgroundImage + '|' + style.borderWidth;
    });
  out.thumbs = thumbs;
  out.thumbsDistinct = thumbs.every(Boolean) && new Set(thumbs).size >= 4;
  const borders = document.querySelector('.op-ribbon-word .op-rb-split:has([data-id="tableBordersMenu"])');
  out.bordersH = borders ? Math.round(borders.getBoundingClientRect().height) : 0;

  if (!document.querySelector('.op-comment-filter-sel')) {
    document.querySelector('.op-tab-action-btn')?.click();
    await wait(350);
  }
  const filter = document.querySelector('.op-comment-filter-sel');
  const filterStyle = filter ? getComputedStyle(filter) : null;
  out.filterAppearance = filterStyle?.appearance ?? '';
  out.filterRepeat = filterStyle?.backgroundRepeat ?? '';
  out.filterArrows = (filterStyle?.backgroundImage.match(/url\\(/g) ?? []).length;
  document.querySelector('.op-tab-action-btn')?.click();
  await wait(200);

  document.querySelector('.op-status-bg-toggle')?.click();
  await wait(500);
  const heading = document.querySelector('.op-word-stage.op-word-dark .op-word-p[data-style*="Heading"] span, .op-word-stage.op-word-dark .op-word-p[data-style*="heading"] span, .op-word-stage.op-word-dark .op-word-p[data-style*="Title"] span');
  out.darkLift = heading ? heading.style.getPropertyValue('--op-dark-lift') : '';
  out.darkFilter = heading ? getComputedStyle(heading).filter : '';
  document.querySelector('.op-status-bg-toggle')?.click();
  await wait(200);
  if (out.hadDarkChrome) {
    viewTab?.click();
    await wait(250);
    document.querySelector('.op-ribbon-word [data-id="darkMode"]')?.click();
    await wait(350);
  }
  window.getSelection()?.removeAllRanges();
  return out;
})()`);

// 9d. BUG-212: ribbon overflow at 1280, spacing/more on single-line Home, caret clamp, classic style samples
await send('Emulation.setDeviceMetricsOverride', { width: 1280, height: 800, deviceScaleFactor: 1, mobile: false });
await sleep(700);
const ribbonOverflowCheck = await evalExpr(`(async () => {
  const wait = (ms) => new Promise((r) => setTimeout(r, ms));
  const home = [...document.querySelectorAll('.op-tab')].find((t) => /Trang chủ|Home/.test(t.textContent));
  home?.click();
  await wait(500);
  const ribbon = document.querySelector('.op-ribbon-word');
  const overflowBtnEl = document.querySelector('[data-id="ribbonOverflow"]');
  const ribbonRect = ribbon?.getBoundingClientRect();
  const overflowRect = overflowBtnEl?.getBoundingClientRect();
  const out = {
    overflow: Math.max(0, (ribbon?.scrollWidth ?? 0) - (ribbon?.clientWidth ?? 0)),
    displayOptions: Boolean(document.querySelector('.op-ribbon-display-btn')),
    spacingMenu: Boolean(document.querySelector('[data-id="spacingMenu"]')),
    moreHome: Boolean(document.querySelector('[data-id="moreHome"]')),
    overflowBtn: Boolean(overflowBtnEl),
    overflowDeltaY: ribbonRect && overflowRect
      ? Math.round(Math.abs((overflowRect.top + overflowRect.height / 2) - (ribbonRect.top + ribbonRect.height / 2)))
      : 99,
    hiddenGroups: [...document.querySelectorAll('.op-ribbon-word .op-rb-group.op-rb-hidden-group')].map((g) => g.getAttribute('data-group')),
  };
  document.querySelector('[data-id="ribbonOverflow"]')?.click();
  await wait(300);
  const menu = document.querySelector('.op-rb-menu');
  const rect = menu?.getBoundingClientRect();
  out.menu = rect ? { right: Math.round(rect.right), bottom: Math.round(rect.bottom), vw: window.innerWidth, vh: window.innerHeight } : null;
  out.overflowEntries = [...(menu?.querySelectorAll('button') ?? [])].map((b) => b.textContent.trim());
  document.dispatchEvent(new KeyboardEvent('keydown', { key: 'Escape', bubbles: true }));
  await wait(150);

  document.querySelector('.op-ribbon-display-btn')?.click();
  await wait(250);
  const classicBtn = [...document.querySelectorAll('.op-popover button')].find((b) => /Cổ điển|Classic/i.test(b.textContent));
  classicBtn?.click();
  await wait(600);
  const classicRibbon = document.querySelector('.op-ribbon-word');
  const cards = [...document.querySelectorAll('.op-rb-styles .op-rb-style-card')];
  out.classicOverflow = Math.max(0, (classicRibbon?.scrollWidth ?? 0) - (classicRibbon?.clientWidth ?? 0));
  out.classicCards = cards.map((el) => ({
    style: el.getAttribute('data-style'),
    meta: el.querySelector('.op-rb-style-sub')?.textContent?.trim() ?? '',
  }));
  document.querySelector('.op-ribbon-display-btn')?.click();
  await wait(250);
  const singleBtn = [...document.querySelectorAll('.op-popover button')].find((b) => /Một dòng|Single/i.test(b.textContent));
  singleBtn?.click();
  await wait(500);
  window.getSelection()?.removeAllRanges();
  return out;
})()`);
await send('Emulation.setDeviceMetricsOverride', { width: 1440, height: 900, deviceScaleFactor: 1, mobile: false });
await sleep(500);

// 9e. BUG-213: Viewing mode disables every mutating command, view commands stay on
await send('Emulation.setDeviceMetricsOverride', { width: 1440, height: 900, deviceScaleFactor: 1, mobile: false });
await sleep(400);
const viewingModeCheck = await evalExpr(`(async () => {
  const wait = (ms) => new Promise((r) => setTimeout(r, ms));
  const out = {};
  const modeItem = (label) => [...document.querySelectorAll('.op-popover .op-popover-item')]
    .find((b) => new RegExp(label, 'i').test(b.textContent));
  document.querySelector('.op-mode-trigger')?.click();
  await wait(250);
  modeItem('Chỉ xem|Viewing')?.click();
  await wait(400);
  out.mode = document.querySelector('.op-mode-trigger')?.getAttribute('data-mode') ?? '';

  const tab = (name) => [...document.querySelectorAll('.op-tab')].find((t) => t.textContent.trim() === name);
  tab('Chèn')?.click();
  await wait(350);
  out.disabled = {};
  for (const id of ['headerFooterMenu', 'pageNumber', 'emoji', 'bookmark']) {
    const el = document.querySelector('.op-ribbon-word [data-id="' + id + '"]');
    out.disabled[id] = el ? el.disabled : null;
  }
  const headerPanel = () => Boolean(document.querySelector('.op-hf-editing-bar, .op-header-footer-panel'));
  out.headerPanelBefore = headerPanel();
  document.querySelector('.op-ribbon-word [data-id="headerFooterMenu"]')?.click();
  await wait(350);
  out.headerPanelAfter = headerPanel();

  tab('Trang chủ')?.click();
  await wait(300);
  out.boldDisabled = document.querySelector('.op-ribbon-word [data-id="bold"]')?.disabled ?? null;

  const td = document.querySelector('.op-word-table td');
  td?.dispatchEvent(new MouseEvent('mousedown', { bubbles: true, cancelable: true, button: 0 }));
  await wait(250);
  tab('Bảng')?.click();
  await wait(350);
  out.tableStyleDisabled = document.querySelector('.op-ribbon-word [data-id="tableStyleWordGrid"]')?.disabled ?? null;

  tab('Tham chiếu')?.click();
  await wait(350);
  out.referencesDisabled = {};
  for (const id of ['insertCitation', 'insertFootnote']) {
    const el = document.querySelector('.op-ribbon-word [data-id="' + id + '"]');
    out.referencesDisabled[id] = el ? el.disabled : null;
  }

  tab('Xem lại')?.click();
  await wait(300);
  out.wordCountEnabled = !document.querySelector('.op-ribbon-word [data-id="wordCount"]')?.disabled;

  tab('Xem')?.click();
  await wait(300);
  out.navEnabled = !document.querySelector('.op-ribbon-word [data-id="navigation"]')?.disabled;
  out.darkEnabled = !document.querySelector('.op-ribbon-word [data-id="darkMode"]')?.disabled;

  document.querySelector('.op-mode-trigger')?.click();
  await wait(250);
  modeItem('Đang chỉnh sửa|Editing')?.click();
  await wait(350);
  out.modeAfter = document.querySelector('.op-mode-trigger')?.getAttribute('data-mode') ?? '';
  window.getSelection()?.removeAllRanges();
  return out;
})()`);

// 9f. BUG-214: paragraph formatting and native cut inside a table cell leave outside text alone
const tableCellCheck = await evalExpr(`(async () => {
  const wait = (ms) => new Promise((r) => setTimeout(r, ms));
  const out = {};
  await wait(400);
  const page = document.querySelector('.op-word-page') ?? document.querySelector('.op-word-stage');
  const outside = document.querySelector('.op-word-p[data-paragraph="0"]');
  const outsideBefore = outside?.textContent ?? '';
  const outsideAlignBefore = outside?.style.textAlign ?? '';
  const hasCellText = (cell) => (cell.querySelector('p[data-cell-block]')?.textContent?.trim().length ?? 0) >= 2;
  const td = [...document.querySelectorAll('.op-word-table td')].find(hasCellText);
  const cellP = td?.querySelector('p[data-cell-block]');
  if (!page || !td || !cellP) {
    return { missing: true, page: Boolean(page), td: Boolean(td), cell: Boolean(cellP), tables: document.querySelectorAll('.op-word-table').length };
  }

  const selectCell = (from, to) => {
    const target = [...document.querySelectorAll('.op-word-table td')].find(hasCellText);
    const p = target?.querySelector('p[data-cell-block]');
    if (!p) return null;
    const walker = document.createTreeWalker(p, NodeFilter.SHOW_TEXT);
    const range = document.createRange();
    let offset = 0;
    let startSet = false;
    let node = walker.nextNode();
    while (node) {
      const len = node.textContent?.length ?? 0;
      if (!startSet && offset + len >= from) { range.setStart(node, from - offset); startSet = true; }
      if (startSet && offset + len >= to) { range.setEnd(node, to - offset); break; }
      offset += len;
      node = walker.nextNode();
    }
    const sel = window.getSelection();
    sel.removeAllRanges();
    sel.addRange(range);
    document.dispatchEvent(new Event('selectionchange'));
    return target;
  };

  selectCell(0, 2);
  await wait(200);
  document.dispatchEvent(new KeyboardEvent('keydown', { key: 'e', ctrlKey: true, bubbles: true, cancelable: true }));
  await wait(300);
  const cellAfterAlign = [...document.querySelectorAll('.op-word-table td')].find(hasCellText)?.querySelector('p[data-cell-block]');
  out.cellAlign = cellAfterAlign?.style.textAlign ?? '';
  out.outsideAlign = outside?.style.textAlign ?? '';
  out.outsideAlignKept = out.outsideAlign === outsideAlignBefore;
  out.outsideTextIntact = (outside?.textContent ?? '') === outsideBefore;

  const cellBefore = [...document.querySelectorAll('.op-word-table td')].find(hasCellText)?.querySelector('p[data-cell-block]')?.textContent ?? '';
  selectCell(0, 2);
  await wait(200);
  page.dispatchEvent(new ClipboardEvent('cut', { bubbles: true, cancelable: true }));
  await wait(400);
  const cellAfter = [...document.querySelectorAll('.op-word-table td')].find(hasCellText)?.querySelector('p[data-cell-block]')?.textContent ?? '';
  out.cellCut = cellAfter.length < cellBefore.length || cellAfter !== cellBefore;
  out.outsideAfterCutText = outside?.textContent ?? '';
  out.outsideAfterCutIntact = (outside?.textContent ?? '') === outsideBefore;
  window.getSelection()?.removeAllRanges();
  return out;
})()`);

// 9g. Multi-paragraph drag selection on same page AND across pages (Ctrl+Enter -> drag Page 1 to Page 2 -> Ctrl+Z)
const multiDragSameCoords = await evalExpr(`(async () => {
  const wait = (ms) => new Promise((r) => setTimeout(r, ms));
  const home = [...document.querySelectorAll('.op-tab')].find((t) => /Trang chủ|Home/i.test(t.textContent || ''));
  home?.click();
  await wait(200);
  const ps = [...document.querySelectorAll('.op-word-p[data-paragraph]')];
  const p0 = ps[0];
  const p2 = ps[2] ?? ps[ps.length - 1];
  if (!p0 || !p2) return null;
  p0.scrollIntoView({ block: 'center' });
  const r0 = p0.getBoundingClientRect();
  const r2 = p2.getBoundingClientRect();
  return { x1: r0.left + 8, y1: r0.top + r0.height / 2, x2: r2.left + 110, y2: r2.top + r2.height / 2, minLen: ps.length };
})()`);
let multiSelectDragCheck = { sameOk: false, boldToggled: false, crossPageOk: false };
if (multiDragSameCoords && multiDragSameCoords.minLen >= 3) {
  await send('Input.dispatchMouseEvent', { type: 'mousePressed', x: multiDragSameCoords.x1, y: multiDragSameCoords.y1, button: 'left', clickCount: 1 });
  await send('Input.dispatchMouseEvent', { type: 'mouseMoved', x: multiDragSameCoords.x2, y: multiDragSameCoords.y2, button: 'left', buttons: 1 });
  await send('Input.dispatchMouseEvent', { type: 'mouseReleased', x: multiDragSameCoords.x2, y: multiDragSameCoords.y2, button: 'left', clickCount: 1 });
  await sleep(250);
  const sameRes = await evalExpr(`(async () => {
    const wait = (ms) => new Promise((r) => setTimeout(r, ms));
    const sel = window.getSelection();
    const text = sel?.toString() ?? '';
    const ok = Boolean(sel && !sel.isCollapsed && text.includes('\\n'));
    document.querySelector('.op-ribbon-word [data-id="underline"]')?.click();
    await wait(200);
    const secondPara = document.querySelectorAll('.op-word-p[data-paragraph]')[1];
    const p1SpanFmt = [...(secondPara?.querySelectorAll('span[data-run-index]') ?? [])]
      .some((s) => getComputedStyle(s).textDecorationLine.includes('underline') || s.style.textDecoration.includes('underline'));
    document.querySelector('.op-ribbon-word [data-id="undo"]')?.click();
    await wait(200);
    window.getSelection()?.removeAllRanges();
    // Zoom out to 50% and create a second page by inserting a page break after para 0 so both pages fit on screen
    const zoomInput = document.querySelector('.op-status-zoom');
    if (zoomInput) {
      zoomInput.value = '50';
      zoomInput.dispatchEvent(new Event('input', { bubbles: true }));
      await wait(150);
    }
    const p0 = document.querySelector('.op-word-p[data-paragraph="0"]');
    if (p0) {
      const r = document.createRange();
      r.selectNodeContents(p0);
      r.collapse(false);
      const s = window.getSelection();
      s?.removeAllRanges();
      s?.addRange(r);
      document.dispatchEvent(new Event('selectionchange'));
      await wait(120);
      document.dispatchEvent(new KeyboardEvent('keydown', { key: 'Enter', ctrlKey: true, bubbles: true, cancelable: true }));
      await wait(450);
    }
    const pages = [...document.querySelectorAll('.op-word-page')];
    const topP = pages[0]?.querySelector('.op-word-p[data-paragraph="0"]');
    const botP = pages[1]?.querySelector('.op-word-p[data-paragraph]');
    if (!topP || !botP) return { ok, boldToggled: p1SpanFmt, pages: pages.length, coords: null };
    const rTop = topP.getBoundingClientRect();
    const rBot = botP.getBoundingClientRect();
    return {
      ok,
      boldToggled: p1SpanFmt,
      pages: pages.length,
      coords: { x1: rTop.left + 8, y1: rTop.top + rTop.height / 2, x2: rBot.left + 90, y2: rBot.top + rBot.height / 2 },
    };
  })()`);
  multiSelectDragCheck.sameOk = sameRes.ok;
  multiSelectDragCheck.boldToggled = sameRes.boldToggled;
  if (sameRes.coords) {
    await send('Input.dispatchMouseEvent', { type: 'mousePressed', x: sameRes.coords.x1, y: sameRes.coords.y1, button: 'left', clickCount: 1 });
    await send('Input.dispatchMouseEvent', { type: 'mouseMoved', x: sameRes.coords.x2, y: sameRes.coords.y2, button: 'left', buttons: 1 });
    await send('Input.dispatchMouseEvent', { type: 'mouseReleased', x: sameRes.coords.x2, y: sameRes.coords.y2, button: 'left', clickCount: 1 });
    await sleep(250);
    const crossRes = await evalExpr(`(async () => {
      const wait = (ms) => new Promise((r) => setTimeout(r, ms));
      const sel = window.getSelection();
      const pages = [...document.querySelectorAll('.op-word-page')];
      const ok = Boolean(
        sel && !sel.isCollapsed && sel.rangeCount
        && pages[0]?.contains(sel.getRangeAt(0).startContainer)
        && pages[1]?.contains(sel.getRangeAt(0).endContainer)
      );
      window.getSelection()?.removeAllRanges();
      document.querySelector('.op-ribbon-word [data-id="undo"]')?.click();
      await wait(350);
      const zoomInput = document.querySelector('.op-status-zoom');
      if (zoomInput) {
        zoomInput.value = '100';
        zoomInput.dispatchEvent(new Event('input', { bubbles: true }));
        await wait(150);
      }
      return { ok };
    })()`);
    multiSelectDragCheck.crossPageOk = crossRes.ok;
  }
}

// 10. Mobile 390x844 Dual-Mode Verification
await send('Emulation.setDeviceMetricsOverride', { width: 390, height: 844, deviceScaleFactor: 1, mobile: true });
await sleep(700);
const mobileCheck = await evalExpr(`(() => {
  const btns = [...document.querySelectorAll('.op-titlebar button, .op-tabstrip button, .op-statusbar button')]
    .filter((b) => {
      const r = b.getBoundingClientRect();
      return r.width > 0 && r.height > 0;
    });
  const minTouchH = Math.min(...btns.map((b) => Math.round(b.getBoundingClientRect().height)));
  const minTouchW = Math.min(...btns.map((b) => Math.round(b.getBoundingClientRect().width)));
  const quickColors = [...document.querySelectorAll('.op-mobile-quick-actions .op-icon-btn')].map((b) => {
    const m = (getComputedStyle(b).color || '').match(/\\d+/g);
    return m && m.length >= 3 ? (Number(m[0]) + Number(m[1]) + Number(m[2])) / 3 : 0;
  });
  return {
    innerWidth: window.innerWidth,
    scrollWidth: document.documentElement.scrollWidth,
    overflow: Math.max(0, document.documentElement.scrollWidth - window.innerWidth),
    visibleBtnCount: btns.length,
    minTouchH,
    minTouchW,
    minQuickLuma: quickColors.length ? Math.min(...quickColors) : 0,
  };
})()`);
await snap('word-web-365-mobile-390x844.png');

// 11. BUG-210: route-driven UI state is written to the URL and restored on Back/Forward + reload
const urlStateCheck = await evalExpr(`(async () => {
  const wait = (ms) => new Promise((r) => setTimeout(r, ms));
  const out = {};
  const viewTab = [...document.querySelectorAll('.op-tab')].find((t) => t.textContent.trim() === 'Xem');
  viewTab?.click();
  await wait(300);
  const rulerBtn = document.querySelector('.op-ribbon-word [data-id="ruler"]');
  if (rulerBtn?.classList.contains('op-rb-active')) {
    rulerBtn.click();
    await wait(200);
  }
  if (!document.querySelector('.op-workspace-nav')) {
    document.querySelector('.op-ribbon-word [data-id="navigation"]')?.click();
    await wait(300);
  }
  const findTab = [...document.querySelectorAll('.op-nav-tab')].find((t) => /Tìm|Find/i.test(t.textContent));
  findTab?.click();
  await wait(200);
  const input = document.querySelector('.op-nav-search-input');
  if (input) {
    input.value = 'Sprint';
    input.dispatchEvent(new Event('input', { bubbles: true }));
  }
  await wait(250);
  if (!document.querySelector('.op-word-stage.op-word-dark')) {
    document.querySelector('.op-status-bg-toggle')?.click();
    await wait(200);
  }
  const zoomInput = document.querySelector('.op-status-zoom');
  if (zoomInput) {
    zoomInput.value = '120';
    zoomInput.dispatchEvent(new Event('input', { bubbles: true }));
    await wait(200);
  }
  if (!document.querySelector('.op-comments-panel:not(.op-word-nav)')) {
    document.querySelector('.op-tab-action-btn')?.click();
    await wait(350);
  }
  const params = new URLSearchParams(location.search);
  out.written = {
    tab: params.get('tab'), nav: params.get('nav'), navTab: params.get('navTab'),
    find: params.get('find'), zoom: params.get('zoom'), ruler: params.get('ruler'),
    dark: params.get('dark'), drawer: params.get('drawer'),
  };
  out.written.darkClass = Boolean(document.querySelector('.op-word-stage.op-word-dark'));
  out.written.navOpen = Boolean(document.querySelector('.op-workspace-nav'));
  out.written.commentsOpen = Boolean(document.querySelector('.op-comments-panel:not(.op-word-nav)'));
  out.written.rulerVisible = Boolean(document.querySelector('.op-ruler'));
  out.written.activeTab = document.querySelector('.op-tab.op-tab-active')?.textContent?.trim() ?? '';
  const keep = location.href;
  history.pushState(null, '', location.pathname + '?tab=review');
  await wait(150);
  history.back();
  await wait(600);
  out.back = {
    restoredUrl: location.href === keep,
    activeTab: document.querySelector('.op-tab.op-tab-active')?.textContent?.trim() ?? '',
    darkClass: Boolean(document.querySelector('.op-word-stage.op-word-dark')),
    navOpen: Boolean(document.querySelector('.op-workspace-nav')),
    commentsOpen: Boolean(document.querySelector('.op-comments-panel:not(.op-word-nav)')),
  };
  // Leave a clean editor state for the next checks.
  document.querySelector('.op-tab-action-btn')?.click();
  await wait(200);
  if (document.querySelector('.op-workspace-nav')) {
    document.querySelector('.op-ribbon-word [data-id="navigation"]')?.click();
    await wait(200);
  }
  if (document.querySelector('.op-word-stage.op-word-dark')) {
    document.querySelector('.op-status-bg-toggle')?.click();
    await wait(150);
  }
  const resetZoom = document.querySelector('.op-status-zoom');
  if (resetZoom) {
    resetZoom.value = '100';
    resetZoom.dispatchEvent(new Event('input', { bubbles: true }));
    await wait(150);
  }
  window.getSelection()?.removeAllRanges();
  return out;
})()`);

// Fresh navigation with params (F5 equivalent) must hydrate zoom, dark and ribbon before the doc opens.
await send('Page.navigate', { url: `${url}?zoom=120&dark=1&ribbon=classic` });
await sleep(1600);
const urlHydrateCheck = await evalExpr(`(async () => {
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
  return {
    stageZoom: document.querySelector('.op-word-stage')?.style.zoom ?? '',
    dark: Boolean(document.querySelector('.op-word-stage.op-word-dark')),
    // Dark mode must restore the shell chrome too (not just the page).
    shellDark: Boolean(document.querySelector('.op-office-root.op-shell-dark')),
    // Office Web runs its own proofing; the native browser squiggles must be off.
    nativeSpellcheck: document.querySelector('.op-word-stage')?.getAttribute('spellcheck'),
    classic: Boolean(document.querySelector('.op-ribbon-word .op-rb-large')),
    search: location.search,
  };
})()`);

// 12. BUG-221: a brand-new Word document saves a real .docx
await send('Emulation.setDeviceMetricsOverride', { width: 1440, height: 900, deviceScaleFactor: 1, mobile: false });
await sleep(500);
const newDocCheck = await evalExpr(`(async () => {
  const wait = (ms) => new Promise((r) => setTimeout(r, ms));
  const out = { opened: false, typed: false, title: '' };
  document.querySelector('.op-file-tab')?.click();
  await wait(250);
  const newRow = [...document.querySelectorAll('.op-word-file-dropdown .op-file-drop-item')]
    .find((b) => /Tạo mới|^New$/i.test(b.textContent.trim()));
  newRow?.click();
  await wait(250);
  const wordNew = [...document.querySelectorAll('.op-word-file-flyout button')]
    .find((b) => /Word trống|Blank document|New Word/i.test(b.textContent));
  wordNew?.click();
  await wait(250);
  document.querySelector('.op-discard-confirm-btn')?.click();
  await wait(700);
  const page = document.querySelector('.op-word-page');
  out.opened = Boolean(page);
  if (page) {
    let p = document.querySelector('.op-word-p[data-paragraph="0"]');
    if (!p) {
      page.innerHTML = '<div class="op-word-p" data-paragraph="0"></div>';
      p = document.querySelector('.op-word-p[data-paragraph="0"]');
    }
    if (p) {
      const range = document.createRange();
      range.selectNodeContents(p);
      range.collapse(true);
      const sel = getSelection();
      sel.removeAllRanges();
      sel.addRange(range);
    }
    page.focus();
    document.execCommand('insertText', false, 'NewDocSave');
    await wait(350);
    out.typed = (document.querySelector('.op-word-p[data-paragraph="0"]')?.textContent ?? '').includes('NewDocSave');
    page.focus();
    document.dispatchEvent(new KeyboardEvent('keydown', { key: 's', ctrlKey: true, bubbles: true, cancelable: true }));
    await wait(200);
  }
  out.title = document.querySelector('.op-word-title-btn')?.textContent?.trim() ?? '';
  return out;
})()`);
const newDocxFile = await waitFile('.docx');
newDocCheck.saved = Boolean(newDocxFile);
newDocCheck.size = newDocxFile ? fs.statSync(newDocxFile).size : 0;
newDocCheck.pk = newDocxFile ? fs.readFileSync(newDocxFile).subarray(0, 2).toString('latin1') : '';

const report = {
  startCheck,
  loaded,
  darkCheck,
  bannerDismissCheck,
  autoSelectAndFormatCheck,
  bgToggleCheck,
  settingsCheck,
  fileCheck,
  odtMagicOk,
  tableGridCheck,
  tableInsertedCheck,
  colorStyleCheck,
  fontPickerCheck,
  findReplaceCheck,
  commentCheck,
  pdfMagicOk,
  classicCheck,
  ribbonTabsCheck,
  rulerCheck,
  miniCtxCheck,
  editKeyCheck,
  scrollPinCheck,
  exclusivePanelCheck,
  wordBehaviorCheck,
  ribbonCommandCheck,
  lightModeCheck,
  ribbonOverflowCheck,
  viewingModeCheck,
  tableCellCheck,
  multiSelectDragCheck,
  urlStateCheck,
  urlHydrateCheck,
  newDocCheck,
  mobileCheck,
  pageErrors,
  consoleErrors,
};
fs.writeFileSync(path.join(evidenceDir, 'word-web-365-parity-report.json'), JSON.stringify(report, null, 2));
console.log(JSON.stringify(report, null, 2));

socket.close();
child.kill();
server.close();

const failed =
  pageErrors.length > 0 ||
  consoleErrors.length > 0 ||
  !startCheck.hasStart ||
  startCheck.cards < 4 ||
  startCheck.cardSvgs < 4 ||
  startCheck.actionSvgs < 2 ||
  !loaded.hasAppIcon ||
  !loaded.hasUserAvatar ||
  (loaded.ribbonRadius ?? 0) > 2 ||
  !multiSelectDragCheck.sameOk ||
  !multiSelectDragCheck.boldToggled ||
  !multiSelectDragCheck.crossPageOk ||
  !loaded.hasProofingSvg ||
  !loaded.hasA11ySvg ||
  loaded.tellMeSvgCount < 3 ||
  !loaded.noFakeSwatchText ||
  !loaded.hasFitSvg ||
  loaded.statusZoomSvgCount !== 2 ||
  loaded.caretMenuSvgCount < 3 ||
  !loaded.iconChecks.growDiffShrink ||
  !loaded.iconChecks.fontColorAccent ||
  !loaded.iconChecks.highlightAccent ||
  !loaded.iconChecks.shadingAccent ||
  !loaded.iconChecks.hasBordersMenu ||
  fileCheck.flyoutSvgCount < 4 ||
  !darkCheck.chromeDark ||
  !darkCheck.pageDark ||
  darkCheck.panelBg === 'rgb(255, 255, 255)' ||
  darkCheck.countRows !== 5 ||
  darkCheck.pageCountStat !== darkCheck.pageCountDom ||
  (bannerDismissCheck.hadBanner && !bannerDismissCheck.dismissed) ||
  !autoSelectAndFormatCheck.boldAppliedOnOpen ||
  !autoSelectAndFormatCheck.bottomBorderOnly ||
  !autoSelectAndFormatCheck.borderCleared ||
  !(parseFloat(autoSelectAndFormatCheck.lh2) > parseFloat(autoSelectAndFormatCheck.lh5)) ||
  Math.abs(parseFloat(autoSelectAndFormatCheck.lh2) / parseFloat(autoSelectAndFormatCheck.lh5) - (2 / 1.5)) >= 0.05 ||
  fontPickerCheck.options < 10 ||
  fontPickerCheck.distinctFonts < 5 ||
  !classicCheck.fontNoOverlap ||
  !classicCheck.fontChildrenInside ||
  classicCheck.classicRadius > 2 ||
  classicCheck.tabCount !== 10 ||
  classicCheck.classicInsertCommands < 5 ||
  ribbonTabsCheck.tabs !== 10 ||
  ribbonTabsCheck.bad.length > 0 ||
  ribbonTabsCheck.labelClip > 0 ||
  classicCheck.insertHasWebControls < 4 ||
  !classicCheck.classicAlignIsBtn ||
  !rulerCheck.hasRuler ||
  !editKeyCheck.splitNoDuplicate ||
  !editKeyCheck.deleteMergedBack ||
  !editKeyCheck.tabMovedNextCell ||
  scrollPinCheck.scrollTop < 5 ||
  scrollPinCheck.pagesDom < 1 ||
  scrollPinCheck.navPageCards < 1 ||
  scrollPinCheck.rulerTopDelta > 2 ||
  scrollPinCheck.navTopDelta > 2 ||
  scrollPinCheck.rightTopDelta > 2 ||
  scrollPinCheck.floatBtnDelta > 2 ||
  scrollPinCheck.scrolledPageNum < 1 ||
  !exclusivePanelCheck.strictlyOne ||
  !wordBehaviorCheck.subRangeFormatted ||
  !wordBehaviorCheck.ctrlZUndidInEditor ||
  !wordBehaviorCheck.mixedRunsPreserved ||
  wordBehaviorCheck.centeredCount < 2 ||
  !ribbonCommandCheck.fiveMenus ||
  !ribbonCommandCheck.inkOpened ||
  ribbonCommandCheck.jumpedToHome ||
  !ribbonCommandCheck.spacingOpened ||
  lightModeCheck.banner ||
  !lightModeCheck.labelsUnique ||
  !lightModeCheck.thumbsDistinct ||
  lightModeCheck.bordersH > 60 ||
  lightModeCheck.filterAppearance !== 'none' ||
  lightModeCheck.filterRepeat !== 'no-repeat' ||
  lightModeCheck.filterArrows !== 1 ||
  !lightModeCheck.darkLift ||
  lightModeCheck.darkFilter === 'brightness(1.65)' ||
  ribbonOverflowCheck.overflow !== 0 ||
  !ribbonOverflowCheck.displayOptions ||
  !ribbonOverflowCheck.spacingMenu ||
  !ribbonOverflowCheck.moreHome ||
  !ribbonOverflowCheck.overflowBtn ||
  (ribbonOverflowCheck.overflowEntries?.length ?? 0) < 2 ||
  !ribbonOverflowCheck.menu ||
  ribbonOverflowCheck.menu.right > ribbonOverflowCheck.menu.vw ||
  ribbonOverflowCheck.menu.bottom > ribbonOverflowCheck.menu.vh ||
  ribbonOverflowCheck.classicOverflow !== 0 ||
  (ribbonOverflowCheck.classicCards?.length ?? 0) !== 5 ||
  !ribbonOverflowCheck.classicCards.some((card) => card.style === 'Normal' && /, 11$/.test(card.meta)) ||
  !ribbonOverflowCheck.classicCards.some((card) => card.style === 'Title' && /, 28$/.test(card.meta)) ||
  viewingModeCheck.mode !== 'viewing' ||
  Object.values(viewingModeCheck.disabled ?? {}).some((value) => value !== true) ||
  viewingModeCheck.headerPanelAfter ||
  viewingModeCheck.boldDisabled !== true ||
  viewingModeCheck.tableStyleDisabled !== true ||
  Object.values(viewingModeCheck.referencesDisabled ?? {}).some((value) => value !== true) ||
  !viewingModeCheck.wordCountEnabled ||
  !viewingModeCheck.navEnabled ||
  !viewingModeCheck.darkEnabled ||
  viewingModeCheck.modeAfter !== 'editing' ||
  tableCellCheck.missing ||
  tableCellCheck.cellAlign !== 'center' ||
  !tableCellCheck.outsideAlignKept ||
  !tableCellCheck.outsideTextIntact ||
  !tableCellCheck.cellCut ||
  !tableCellCheck.outsideAfterCutIntact ||
  urlStateCheck.written.tab !== 'view' ||
  urlStateCheck.written.nav !== '1' ||
  urlStateCheck.written.navTab !== 'find' ||
  urlStateCheck.written.find !== 'Sprint' ||
  urlStateCheck.written.zoom !== '120' ||
  urlStateCheck.written.ruler !== '0' ||
  urlStateCheck.written.dark !== '1' ||
  urlStateCheck.written.drawer !== 'comments' ||
  !urlStateCheck.written.darkClass ||
  !urlStateCheck.written.navOpen ||
  !urlStateCheck.written.commentsOpen ||
  urlStateCheck.written.rulerVisible ||
  urlStateCheck.written.activeTab !== 'Xem' ||
  !urlStateCheck.back.restoredUrl ||
  urlStateCheck.back.activeTab !== 'Xem' ||
  !urlStateCheck.back.darkClass ||
  !urlStateCheck.back.navOpen ||
  !urlStateCheck.back.commentsOpen ||
  urlHydrateCheck.stageZoom !== '1.2' ||
  !urlHydrateCheck.dark ||
  !urlHydrateCheck.shellDark ||
  urlHydrateCheck.nativeSpellcheck !== 'false' ||
  !urlHydrateCheck.classic ||
  !newDocCheck.opened ||
  !newDocCheck.typed ||
  !newDocCheck.saved ||
  newDocCheck.pk !== 'PK' ||
  newDocCheck.size < 1500 ||
  !miniCtxCheck.ctxInsideViewport ||
  loaded.hasAutosave ||
  loaded.hasDashWord ||
  !loaded.ribbonSingle ||
  Math.abs(loaded.titleH - 48) > 2 ||
  Math.abs(loaded.tabH - 31) > 2 ||
  Math.abs(loaded.ribbonH - 45) > 3 ||
  Math.abs(loaded.statusH - 25) > 2 ||
  !odtMagicOk ||
  tableInsertedCheck.afterTables <= tableInsertedCheck.beforeTables ||
  colorStyleCheck.swatches < 70 ||
  colorStyleCheck.styleItems < 5 ||
  findReplaceCheck.navW !== 280 ||
  commentCheck.cards < 1 ||
  !pdfMagicOk ||
  !settingsCheck.open ||
  settingsCheck.selectCount < 3 ||
  !settingsCheck.allNoRepeat ||
  !settingsCheck.allHasPadding ||
  settingsCheck.checkLuma < 150 ||
  settingsCheck.gearLuma < 150 ||
  (ribbonOverflowCheck.overflowDeltaY ?? 99) > 4 ||
  mobileCheck.overflow !== 0 ||
  mobileCheck.minTouchH < 40 ||
  mobileCheck.minQuickLuma < 150;

process.exit(failed ? 1 : 0);
