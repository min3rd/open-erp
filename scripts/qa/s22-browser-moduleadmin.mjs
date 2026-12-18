#!/usr/bin/env node
/**
 * Sprint 22 QA — F-02/F-03/F-04/F-13: login, module admin tenant UI (desktop + mobile),
 * URL state, context menu, drawers, dependency 409, toggle inventory, disabled route,
 * re-enable. Stable #id selectors only. No product code edits.
 */
import { execFileSync } from 'node:child_process';
import {
  ORIGIN, EVIDENCE, QA_EMAIL, QA_PASSWORD, launchBrowser, newModeContext, attachTrackers, newBucket,
  loginUI, shot, overflowInfo, touchAudit, assert, log, flushResults, apiFetch, saveState, loadState,
} from './s22-qa-lib.mjs';

const steps = [];
const evidence = [];
let currentFlow = 'F-02';

async function step(id, desc, fn) {
  const started = Date.now();
  try {
    const detail = await fn();
    const entry = { id, flow: currentFlow, desc, result: 'Pass', detail: detail ?? null, ms: Date.now() - started };
    steps.push(entry);
    log(`PASS ${id} ${desc}${detail ? ' :: ' + JSON.stringify(detail) : ''}`);
    return entry;
  } catch (e) {
    const entry = { id, flow: currentFlow, desc, result: 'Fail', error: String(e && e.message || e), ms: Date.now() - started };
    steps.push(entry);
    log(`FAIL ${id} ${desc} :: ${entry.error}`);
    return entry;
  }
}

async function snap(page, name, label) {
  const s = await shot(page, name);
  evidence.push({ ...s, caption: label });
  return s;
}

function psql(sql) {
  return execFileSync('docker', ['exec', 'openerp-postgres-primary', 'psql', '-U', 'openerp', '-d', 'openerp_qa_s22', '-Atc', sql], { encoding: 'utf8' }).trim();
}

const result = { steps, evidence, buckets: {} };
let browser;
try {
  browser = await launchBrowser();

  // ============================ F-02 Desktop login ============================
  const ctxD = await newModeContext(browser, 'desktop');
  await ctxD.grantPermissions(['clipboard-read', 'clipboard-write'], { origin: ORIGIN }).catch(() => {});
  const page = await ctxD.newPage();
  page.setDefaultTimeout(15000);
  const bucketD = newBucket();
  attachTrackers(page, bucketD);

  currentFlow = 'F-02';
  await step('F02-01', 'Login page renders with stable IDs', async () => {
    await page.goto(`${ORIGIN}/login`, { waitUntil: 'domcontentloaded' });
    await page.waitForSelector('#auth-login-form', { timeout: 30000 });
    assert(await page.locator('#auth-login-email').count() === 1, 'missing #auth-login-email');
    assert(await page.locator('#auth-login-password').count() === 1, 'missing #auth-login-password');
    assert(await page.locator('#auth-login-submit').count() === 1, 'missing #auth-login-submit');
    await snap(page, 'f02-login-page-desktop', 'F-02 — Trang đăng nhập Desktop');
    return { url: page.url() };
  });

  await step('F02-02', 'Login TENANT_ADMIN lands on dashboard', async () => {
    await loginUI(page, QA_EMAIL, QA_PASSWORD);
    await page.waitForTimeout(1500);
    assert(new URL(page.url()).pathname === '/dashboard', `expected /dashboard got ${page.url()}`);
    const text = await page.locator('body').innerText();
    assert(text.includes('QA S22 Demo'), 'tenant name missing on dashboard');
    assert(await page.locator('#core-topbar').count() === 1, 'missing #core-topbar');
    await snap(page, 'f02-dashboard-desktop', 'F-02 — Dashboard sau đăng nhập Desktop');
    return { url: page.url(), hasTenant: true };
  });

  await step('F02-03', 'Settings menu has Modules entry and navigates to /settings/modules', async () => {
    await page.goto(`${ORIGIN}/settings/modules`, { waitUntil: 'domcontentloaded' });
    await page.waitForSelector('#module-admin-menu-item', { state: 'visible', timeout: 30000 });
    const label = await page.locator('#module-admin-menu-item-label').innerText();
    assert(label && !label.startsWith('MODULE_ADMIN_MENU'), `menu label raw: ${label}`);
    await page.click('#module-admin-menu-item');
    await page.waitForURL((u) => u.pathname === '/settings/modules', { timeout: 15000 });
    await page.waitForSelector('#module-admin-screen', { timeout: 15000 });
    await page.waitForSelector('tr[id^="module-admin-row-"]', { timeout: 15000 });
    return { label, url: page.url() };
  });

  // ============================ F-03 Desktop module admin ============================
  currentFlow = 'F-03';
  const expectedKeys = ['in-app-notification', 'form', 'office-webapp', 'org-structure', 'workflow', 'attendance', 'employee', 'document-template', 'catalog', 'inventory'];

  await step('F03-01', 'List shows 10 modules with i18n names/descriptions (no raw keys)', async () => {
    await page.waitForTimeout(800);
    const keys = await page.locator('tr[id^="module-admin-row-"]').evaluateAll((els) => els.map((e) => e.id.replace('module-admin-row-', '')));
    assert(keys.length === 10, `expected 10 rows got ${keys.length}`);
    for (const k of expectedKeys) assert(keys.includes(k), `missing module row ${k}`);
    const body = await page.locator('#module-admin-screen').innerText();
    assert(!/MODULE_[A-Z_]+/.test(body), 'raw i18n key visible in list');
    assert(!/PLUGIN_[A-Z_]+/.test(body), 'raw PLUGIN_ key visible in list');
    const firstName = (await page.locator('#module-admin-cell-module-inventory').innerText()).replace(/\s+/g, ' ').trim();
    assert(firstName.length > 0 && firstName !== 'inventory', 'module display name empty/raw');
    const total = await page.locator('#module-admin-total').innerText();
    assert(total.includes('10'), `total label unexpected: ${total}`);
    await snap(page, 'f03-module-admin-list-desktop', 'F-03 — Danh sách 10 module ACTIVE Desktop');
    return { keys, total, firstName };
  });

  await step('F03-02', 'Help icon tooltip present', async () => {
    const title = await page.locator('h1').locator('xpath=..').locator('span').first().getAttribute('title').catch(() => null);
    assert(title && title.length > 0 && !title.startsWith('MODULE_ADMIN_'), `tooltip missing/raw: ${title}`);
    return { title };
  });

  await step('F03-03', 'Search q syncs URL and filters rows', async () => {
    await page.fill('#module-admin-search', 'inventory');
    await page.waitForTimeout(800);
    assert(new URL(page.url()).searchParams.get('q') === 'inventory', `q not in URL: ${page.url()}`);
    const rows = await page.locator('tr[id^="module-admin-row-"]').count();
    assert(rows === 1, `expected 1 row for q=inventory got ${rows}`);
    assert(await page.locator('#module-admin-row-inventory').count() === 1, 'inventory row missing');
    await snap(page, 'f03-search-filter-desktop', 'F-03 — Lọc tìm kiếm q=inventory Desktop');
    await page.fill('#module-admin-search', '');
    await page.waitForTimeout(800);
    assert(!new URL(page.url()).searchParams.has('q'), `q not cleared: ${page.url()}`);
    assert(await page.locator('tr[id^="module-admin-row-"]').count() === 10, 'rows not restored after clearing search');
    return { url: page.url() };
  });

  await step('F03-04', 'Status filter syncs URL; INACTIVE shows empty state', async () => {
    await page.selectOption('#module-admin-filter-status', 'INACTIVE');
    await page.waitForTimeout(500);
    assert(new URL(page.url()).searchParams.get('status') === 'INACTIVE', `status not in URL: ${page.url()}`);
    await page.waitForSelector('#module-admin-empty', { timeout: 5000 });
    await snap(page, 'f03-filter-inactive-empty-desktop', 'F-03 — Bộ lọc trạng thái INACTIVE rỗng (empty state) Desktop');
    await page.selectOption('#module-admin-filter-status', 'ACTIVE');
    await page.waitForTimeout(500);
    assert(new URL(page.url()).searchParams.get('status') === 'ACTIVE', `status ACTIVE missing: ${page.url()}`);
    assert(await page.locator('tr[id^="module-admin-row-"]').count() === 10, 'ACTIVE filter should show 10');
    await page.selectOption('#module-admin-filter-status', 'ALL');
    await page.waitForTimeout(500);
    assert(!new URL(page.url()).searchParams.has('status'), `status not cleared: ${page.url()}`);
    return { ok: true };
  });

  await step('F03-05', 'Platform filter syncs URL; rows remain 10 (all modules support mobile)', async () => {
    await page.selectOption('#module-admin-filter-platform', 'mobile');
    await page.waitForTimeout(500);
    assert(new URL(page.url()).searchParams.get('platform') === 'mobile', `platform not in URL: ${page.url()}`);
    assert(await page.locator('tr[id^="module-admin-row-"]').count() === 10, 'mobile filter should show 10');
    await page.selectOption('#module-admin-filter-platform', 'ALL');
    await page.waitForTimeout(400);
    assert(!new URL(page.url()).searchParams.has('platform'), `platform not cleared: ${page.url()}`);
    return { ok: true };
  });

  await step('F03-06', 'Sort header click toggles asc/desc and syncs URL', async () => {
    await page.click('#module-admin-table-col-module');
    await page.waitForTimeout(500);
    assert(new URL(page.url()).searchParams.get('sort') === 'module:asc', `sort asc missing: ${page.url()}`);
    const firstAsc = await page.locator('tr[id^="module-admin-row-"]').first().getAttribute('id');
    await page.click('#module-admin-table-col-module');
    await page.waitForTimeout(500);
    assert(new URL(page.url()).searchParams.get('sort') === 'module:desc', `sort desc missing: ${page.url()}`);
    const firstDesc = await page.locator('tr[id^="module-admin-row-"]').first().getAttribute('id');
    assert(firstAsc !== firstDesc, 'sort order did not change');
    await snap(page, 'f03-sort-desc-desktop', 'F-03 — Sắp xếp module giảm dần Desktop');
    return { firstAsc, firstDesc };
  });

  await step('F03-07', 'Page size select syncs URL size', async () => {
    await page.selectOption('#module-admin-page-size', '10');
    await page.waitForTimeout(500);
    assert(new URL(page.url()).searchParams.get('size') === '10', `size=10 missing: ${page.url()}`);
    assert(await page.locator('tr[id^="module-admin-row-"]').count() === 10, 'size=10 rows');
    await page.selectOption('#module-admin-page-size', '50');
    await page.waitForTimeout(500);
    assert(new URL(page.url()).searchParams.get('size') === '50', `size=50 missing: ${page.url()}`);
    await page.selectOption('#module-admin-page-size', '20');
    await page.waitForTimeout(400);
    assert(!new URL(page.url()).searchParams.has('size'), `size=20 default not removed: ${page.url()}`);
    return { ok: true };
  });

  await step('F03-08', 'Column visibility and order sync cols/colOrder and reorder header', async () => {
    await page.click('#module-admin-columns-toggle');
    await page.waitForSelector('#module-admin-columns-panel', { timeout: 5000 });
    await snap(page, 'f03-columns-panel-desktop', 'F-03 — Panel ẩn/hiện và thứ tự cột Desktop');
    await page.click('#module-admin-column-toggle-dependencies');
    await page.waitForTimeout(600);
    let url = new URL(page.url());
    const cols = url.searchParams.get('cols') || '';
    assert(cols && !cols.split(',').includes('dependencies'), `dependencies still in cols: ${cols}`);
    assert(await page.locator('#module-admin-table-col-dependencies').count() === 0, 'dependencies header still rendered');
    await page.click('#module-admin-column-toggle-dependencies');
    await page.waitForTimeout(600);
    assert(await page.locator('#module-admin-table-col-dependencies').count() === 1, 'dependencies header not restored');
    await page.click('#module-admin-column-move-down-module');
    await page.waitForTimeout(600);
    url = new URL(page.url());
    const colOrder = url.searchParams.get('colOrder') || '';
    assert(colOrder.startsWith('status,module'), `colOrder unexpected: ${colOrder}`);
    const firstTh = await page.locator('#module-admin-table thead th').first().getAttribute('id');
    assert(firstTh === 'module-admin-table-col-status', `first header expected status got ${firstTh}`);
    await page.click('#module-admin-column-move-up-module');
    await page.waitForTimeout(600);
    const restoredTh = await page.locator('#module-admin-table thead th').first().getAttribute('id');
    assert(restoredTh === 'module-admin-table-col-module', `order not restored: ${restoredTh}`);
    await page.click('#module-admin-columns-toggle'); // close panel
    return { colOrder, firstTh };
  });

  await step('F03-09', 'URL state survives F5 reload and Back/Forward', async () => {
    await page.selectOption('#module-admin-filter-platform', 'mobile');
    await page.click('#module-admin-table-col-module'); // sort module:asc (currently desc? toggles to asc if desc)
    await page.waitForTimeout(400);
    await page.selectOption('#module-admin-filter-status', 'ACTIVE');
    await page.selectOption('#module-admin-page-size', '10');
    await page.waitForTimeout(600);
    const before = new URL(page.url());
    assert(before.searchParams.get('status') === 'ACTIVE' && before.searchParams.get('platform') === 'mobile'
      && before.searchParams.get('size') === '10' && before.searchParams.get('sort')?.startsWith('module:'),
      `combined state missing: ${page.url()}`);
    await page.reload({ waitUntil: 'domcontentloaded' });
    await page.waitForSelector('tr[id^="module-admin-row-"]', { timeout: 30000 });
    await page.waitForTimeout(800);
    const after = new URL(page.url());
    assert(after.search === before.search, `URL changed after F5: ${before.search} -> ${after.search}`);
    assert(await page.locator('#module-admin-filter-status').inputValue() === 'ACTIVE', 'status select not restored');
    assert(await page.locator('#module-admin-filter-platform').inputValue() === 'mobile', 'platform select not restored');
    assert(await page.locator('#module-admin-page-size').inputValue() === '10', 'size select not restored');
    assert(await page.locator('tr[id^="module-admin-row-"]').count() === 10, 'rows not restored after F5');
    await snap(page, 'f03-url-state-f5-desktop', 'F-03 — Trạng thái URL giữ sau F5 Desktop');
    // Back/Forward: change status ACTIVE -> ALL, then back to ACTIVE, forward to ALL
    await page.selectOption('#module-admin-filter-status', 'ALL');
    await page.waitForTimeout(600);
    assert(!new URL(page.url()).searchParams.has('status'), 'status ALL not applied');
    await page.goBack();
    await page.waitForTimeout(800);
    assert(new URL(page.url()).searchParams.get('status') === 'ACTIVE', `Back did not restore ACTIVE: ${page.url()}`);
    assert(await page.locator('#module-admin-filter-status').inputValue() === 'ACTIVE', 'status select not restored on Back');
    await page.goForward();
    await page.waitForTimeout(800);
    assert(!new URL(page.url()).searchParams.has('status'), `Forward did not restore ALL: ${page.url()}`);
    // reset to clean list state for next steps
    await page.goto(`${ORIGIN}/settings/modules`, { waitUntil: 'domcontentloaded' });
    await page.waitForSelector('tr[id^="module-admin-row-"]', { timeout: 30000 });
    await page.waitForTimeout(600);
    return { before: before.search, backForward: true };
  });

  await step('F03-10', 'Context menu (right click) has all items and opens detail drawer', async () => {
    await page.locator('#module-admin-row-catalog').click({ button: 'right' });
    await page.waitForSelector('#module-admin-context-menu', { timeout: 5000 });
    const items = await page.locator('#module-admin-context-menu [role="menuitem"]').evaluateAll((els) => els.map((e) => e.id));
    for (const id of ['module-admin-context-menu-enable', 'module-admin-context-menu-disable', 'module-admin-context-menu-detail', 'module-admin-context-menu-copy', 'module-admin-context-menu-refresh']) {
      assert(items.includes(id), `missing context item ${id}`);
    }
    await snap(page, 'f03-context-menu-desktop', 'F-03 — Context menu chuột phải Desktop');
    await page.click('#module-admin-context-menu-detail');
    await page.waitForSelector('#module-admin-drawer-detail-status', { timeout: 5000 });
    const url = new URL(page.url());
    assert(url.searchParams.get('drawer') === 'detail' && url.searchParams.get('module') === 'catalog', `detail drawer URL wrong: ${page.url()}`);
    const drawerText = await page.locator('#module-admin-drawer').innerText();
    assert(drawerText.includes('Danh mục'), 'detail drawer name missing');
    assert(!/MODULE_ADMIN_[A-Z_]+/.test(drawerText), 'raw i18n key in detail drawer');
    await snap(page, 'f03-detail-drawer-desktop', 'F-03 — Drawer chi tiết module catalog Desktop');
    await page.keyboard.press('Escape');
    await page.waitForTimeout(500);
    assert(await page.locator('#module-admin-drawer').count() === 0, 'Escape did not close detail drawer');
    assert(!new URL(page.url()).searchParams.has('drawer'), 'drawer param not cleared after Escape');
    return { items };
  });

  await step('F03-11', 'Context menu copy key and refresh work', async () => {
    await page.locator('#module-admin-row-inventory').click({ button: 'right' });
    await page.waitForSelector('#module-admin-context-menu', { timeout: 5000 });
    await page.click('#module-admin-context-menu-copy');
    await page.waitForSelector('#module-admin-toast', { timeout: 5000 });
    const toast = await page.locator('#module-admin-toast').innerText();
    assert(toast.includes('inventory'), `copy toast unexpected: ${toast}`);
    await page.click('#module-admin-toast-dismiss').catch(() => {});
    await page.locator('#module-admin-row-inventory').click({ button: 'right' });
    await page.waitForSelector('#module-admin-context-menu', { timeout: 5000 });
    await page.click('#module-admin-context-menu-refresh');
    await page.waitForTimeout(1000);
    assert(await page.locator('#module-admin-context-menu').count() === 0, 'context menu did not close after refresh');
    return { toast };
  });

  let conflictMessage = '';
  await step('F03-12', 'Dependency conflict 409 when disabling org-structure via route drawer', async () => {
    await page.goto(`${ORIGIN}/settings/modules?drawer=toggle&module=org-structure`, { waitUntil: 'domcontentloaded' });
    await page.waitForSelector('#module-admin-drawer', { timeout: 30000 });
    await page.waitForSelector('#module-admin-drawer-confirm', { timeout: 5000 });
    await page.click('#module-admin-drawer-confirm');
    await page.waitForSelector('#module-admin-drawer-error', { timeout: 10000 });
    const err = (await page.locator('#module-admin-drawer-error').innerText()).trim();
    conflictMessage = err;
    assert(err.length > 5, 'drawer error empty');
    assert(!/MODULE_ADMIN_[A-Z_]+|MODULE_DEPENDENCY_[A-Z_]+/.test(err), `raw i18n key in error: ${err}`);
    assert(/không thể|phụ thuộc|được bật|dependency/i.test(err), `unexpected 409 message: ${err}`);
    await snap(page, 'f03-dependency-409-desktop', 'F-03 — Lỗi 409 phụ thuộc khi tắt org-structure Desktop');
    const api = await apiFetch('/api/v1/tenant/modules');
    const org = api.json.data.items.find((i) => i.module_key === 'org-structure');
    assert(org.status === 'ACTIVE', `org-structure status changed: ${org.status}`);
    const apiPut = await apiFetch('/api/v1/tenant/modules/org-structure', { method: 'PUT', body: { status: 'INACTIVE', expected_version: org.row_version } });
    assert(apiPut.status === 409, `expected API 409 got ${apiPut.status}`);
    const code = apiPut.json?.code;
    assert(code === 'MODULE_DEPENDENCY_CONFLICT' || code === 'MODULE_STATUS_CONFLICT', `unexpected 409 code: ${code}`);
    await page.keyboard.press('Escape');
    await page.waitForTimeout(400);
    return { uiError: err, apiStatus: apiPut.status, apiCode: code, apiMessage: apiPut.json?.message, apiParams: apiPut.json?.params };
  });

  await step('F03-12b', '409 dependency error message fully interpolated (no raw placeholder)', async () => {
    assert(conflictMessage.length > 0, 'no conflict message captured');
    const placeholders = conflictMessage.match(/\{[a-z_]+\}/g) || [];
    assert(placeholders.length === 0, `raw i18n placeholders: ${JSON.stringify(placeholders)} in "${conflictMessage}"`);
    return { message: conflictMessage };
  });

  let disableAuditBefore = 0;
  let disabledApiResponse = null;
  await step('F03-13', 'Toggle inventory OFF via UI confirm: toast, status INACTIVE, menu hidden, API 403', async () => {
    disableAuditBefore = Number(psql("select count(*) from platform_audit_logs where action='MODULE_DISABLE' and details->>'module_key'='inventory'") || '0');
    await page.goto(`${ORIGIN}/settings/modules`, { waitUntil: 'domcontentloaded' });
    await page.waitForSelector('#module-admin-toggle-inventory', { timeout: 30000 });
    await page.click('#module-admin-toggle-inventory');
    await page.waitForSelector('#module-admin-drawer-confirm', { timeout: 5000 });
    const drawerUrl = new URL(page.url());
    assert(drawerUrl.searchParams.get('drawer') === 'toggle' && drawerUrl.searchParams.get('module') === 'inventory', `toggle drawer URL wrong: ${page.url()}`);
    await snap(page, 'f03-toggle-drawer-desktop', 'F-03 — Drawer xác nhận tắt module inventory Desktop');
    await page.click('#module-admin-drawer-confirm');
    await page.waitForSelector('#module-admin-toast', { timeout: 10000 });
    const toast = (await page.locator('#module-admin-toast').innerText()).trim();
    assert(toast.length > 0 && !/MODULE_ADMIN_[A-Z_]+/.test(toast), `toast raw/empty: ${toast}`);
    await page.waitForTimeout(1200);
    assert(await page.locator('#module-admin-drawer').count() === 0, 'toggle drawer not closed after success');
    const badge = (await page.locator('#module-admin-badge-status-inventory').innerText()).trim();
    assert(/NGỪNG|TẮT|TẠM DỪNG|KHÔNG|INACTIVE/i.test(badge), `inventory status badge unexpected: ${badge}`);
    await snap(page, 'f03-inventory-disabled-list-desktop', 'F-03 — Module inventory đã chuyển INACTIVE trên danh sách Desktop');
    const api = await apiFetch('/api/v1/tenant/modules');
    const inv = api.json.data.items.find((i) => i.module_key === 'inventory');
    assert(inv.status === 'INACTIVE' && inv.enabled === false, `API status unexpected: ${JSON.stringify(inv)}`);
    const db = psql("select status||'|'||source||'|'||row_version from tenant_modules where module_key='inventory' and tenant_id=(select id from tenants where slug='qa-s22-demo')");
    assert(db.startsWith('INACTIVE|'), `DB tenant_modules unexpected: ${db}`);
    const auditAfter = Number(psql("select count(*) from platform_audit_logs where action='MODULE_DISABLE' and details->>'module_key'='inventory'") || '0');
    assert(auditAfter > disableAuditBefore, `audit row not added: ${disableAuditBefore} -> ${auditAfter}`);
    const apiInv = await apiFetch('/api/v1/inventory/warehouses');
    disabledApiResponse = apiInv;
    assert(apiInv.status === 403, `expected 403 for disabled module API got ${apiInv.status}`);
    assert(apiInv.json?.code === 'MODULE_DISABLED_FOR_TENANT', `unexpected code: ${apiInv.json?.code}`);
    // menu hidden after refreshManifest
    await page.waitForTimeout(1000);
    const menuCount = await page.locator('[id^="inventory-menu-"]').count();
    assert(menuCount === 0, `inventory menu items still present: ${menuCount}`);
    await snap(page, 'f03-menu-inventory-hidden-desktop', 'F-03 — Menu module inventory ẩn sau khi tắt Desktop');
    return { toast, badge, db, auditBefore: disableAuditBefore, auditAfter, apiStatus: apiInv.status, apiCode: apiInv.json?.code, apiParams: apiInv.json?.params };
  });

  await step('F03-13b', 'Disabled-module 403 params/errors use contract key params.module', async () => {
    assert(disabledApiResponse, 'no 403 response captured');
    const body = disabledApiResponse.json;
    assert(body?.params?.module === 'inventory', `params.module missing: ${JSON.stringify(body?.params)}`);
    return { params: body.params, errors: body.errors };
  });

  await step('F03-14', 'Disabled module route shows i18n disabled state', async () => {
    await page.goto(`${ORIGIN}/apps/inventory`, { waitUntil: 'domcontentloaded' });
    await page.waitForSelector('#module-screen-disabled', { timeout: 30000 });
    const text = (await page.locator('#module-screen-disabled').innerText()).trim();
    assert(text.length > 0 && !/MODULE_SCREEN_DISABLED/.test(text), `disabled text raw: ${text}`);
    await snap(page, 'f03-module-disabled-route-desktop', 'F-03 — Route module inventory bị tắt hiển thị trạng thái disabled Desktop');
    return { url: page.url(), text };
  });

  await step('F03-15', 'Re-enable inventory via UI: ACTIVE, toast, menu returns without reload, API 200', async () => {
    const auditBefore = Number(psql("select count(*) from platform_audit_logs where action='MODULE_ENABLE' and details->>'module_key'='inventory'") || '0');
    await page.goto(`${ORIGIN}/settings/modules`, { waitUntil: 'domcontentloaded' });
    await page.waitForSelector('#module-admin-toggle-inventory', { timeout: 30000 });
    await page.click('#module-admin-toggle-inventory');
    await page.waitForSelector('#module-admin-drawer-confirm', { timeout: 5000 });
    await page.click('#module-admin-drawer-confirm');
    await page.waitForSelector('#module-admin-toast', { timeout: 10000 });
    await page.waitForTimeout(1500);
    const badge = (await page.locator('#module-admin-badge-status-inventory').innerText()).trim();
    assert(/HOẠT ĐỘNG|ACTIVE/i.test(badge), `inventory not active after re-enable: ${badge}`);
    await snap(page, 'f03-inventory-reenabled-list-desktop', 'F-03 — Module inventory bật lại ACTIVE Desktop');
    const menuCount = await page.locator('[id^="inventory-menu-"]').count();
    assert(menuCount > 0, 'inventory menu items did not return after re-enable');
    await snap(page, 'f03-menu-inventory-restored-desktop', 'F-03 — Menu module inventory trở lại sau khi bật lại Desktop');
    const api = await apiFetch('/api/v1/inventory/warehouses');
    assert(api.status === 200, `expected 200 after re-enable got ${api.status}`);
    const auditAfter = Number(psql("select count(*) from platform_audit_logs where action='MODULE_ENABLE' and details->>'module_key'='inventory'") || '0');
    assert(auditAfter > auditBefore, `audit enable row not added: ${auditBefore} -> ${auditAfter}`);
    return { badge, menuCount, apiStatus: api.status, auditBefore, auditAfter };
  });

  await step('F03-16', 'Desktop app console/page errors clean across F-02/F-03', async () => {
    assert((bucketD.appConsoleErrors || []).length === 0, `app console.errors: ${JSON.stringify(bucketD.appConsoleErrors)}`);
    assert(bucketD.pageErrors.length === 0, `pageErrors: ${JSON.stringify(bucketD.pageErrors)}`);
    assert(bucketD.pluginRuntimeRequests.length === 0, `plugin runtime requests: ${JSON.stringify(bucketD.pluginRuntimeRequests)}`);
    return { appConsoleErrors: 0, networkErrorLogs: (bucketD.consoleNetworkLogs || []).length, pageErrors: 0, pluginRuntimeRequests: 0, failedRequests: bucketD.failedRequests };
  });

  const overflowD = await overflowInfo(page);
  result.buckets.desktop = { appConsoleErrors: bucketD.appConsoleErrors, networkErrorLogs: bucketD.consoleNetworkLogs, consoleErrors: bucketD.consoleErrors, pageErrors: bucketD.pageErrors, failedRequests: bucketD.failedRequests, pluginRuntimeRequests: bucketD.pluginRuntimeRequests };
  await ctxD.close();

  // ============================ F-04 Mobile module admin ============================
  currentFlow = 'F-04';
  const ctxM = await newModeContext(browser, 'mobile');
  const pageM = await ctxM.newPage();
  pageM.setDefaultTimeout(15000);
  const bucketM = newBucket();
  attachTrackers(pageM, bucketM);
  await loginUI(pageM, QA_EMAIL, QA_PASSWORD);

  await step('F04-01', 'Mobile list renders 10 modules with zero horizontal overflow', async () => {
    await pageM.goto(`${ORIGIN}/settings/modules`, { waitUntil: 'domcontentloaded' });
    await pageM.waitForSelector('tr[id^="module-admin-row-"]', { timeout: 30000 });
    await pageM.waitForTimeout(800);
    const rows = await pageM.locator('tr[id^="module-admin-row-"]').count();
    assert(rows === 10, `mobile rows expected 10 got ${rows}`);
    const ov = await overflowInfo(pageM);
    assert(ov.overflowPx === 0, `mobile overflow: ${JSON.stringify(ov)}`);
    await snap(pageM, 'f04-module-admin-list-mobile', 'F-04 — Danh sách module admin Mobile 390×844');
    return { rows, ov };
  });

  await step('F04-02', 'Mobile touch targets >= 40px for key controls', async () => {
    const audit = await touchAudit(pageM, [
      '#module-admin-toolbar-mobile', '#module-admin-refresh', '#module-admin-toggle-inventory',
      '#module-admin-row-menu-inventory', '#module-admin-pagination-prev', '#module-admin-pagination-next',
    ]);
    const visible = audit.filter((a) => a.width > 0 && a.height > 0);
    const under = visible.filter((a) => !a.ok);
    assert(visible.length >= 3, `not enough visible controls measured: ${JSON.stringify(audit)}`);
    assert(under.length === 0, `touch targets under 40px: ${JSON.stringify(under)}`);
    return { measured: visible };
  });

  await step('F04-03', 'Mobile filters drawer route state + apply', async () => {
    await pageM.click('#module-admin-toolbar-mobile');
    await pageM.waitForSelector('#module-admin-filters-desc', { timeout: 5000 });
    assert(new URL(pageM.url()).searchParams.get('drawer') === 'filters', `filters drawer URL missing: ${pageM.url()}`);
    const ov = await overflowInfo(pageM);
    assert(ov.overflowPx === 0, `overflow in filters drawer: ${JSON.stringify(ov)}`);
    await pageM.selectOption('#module-admin-filter-status', 'ACTIVE');
    await pageM.waitForTimeout(500);
    await snap(pageM, 'f04-filters-drawer-mobile', 'F-04 — Drawer bộ lọc Mobile');
    await pageM.click('#module-admin-filters-apply');
    await pageM.waitForTimeout(600);
    assert(!new URL(pageM.url()).searchParams.has('drawer'), `filters drawer URL not cleared: ${pageM.url()}`);
    assert(new URL(pageM.url()).searchParams.get('status') === 'ACTIVE', `status not applied: ${pageM.url()}`);
    await pageM.goto(`${ORIGIN}/settings/modules`, { waitUntil: 'domcontentloaded' });
    await pageM.waitForSelector('tr[id^="module-admin-row-"]', { timeout: 30000 });
    await pageM.waitForTimeout(600);
    return { url: pageM.url(), ov };
  });

  await step('F04-04', 'Mobile row action opens bottom-sheet context menu with items >= 40px', async () => {
    await pageM.click('#module-admin-row-menu-inventory');
    await pageM.waitForSelector('#module-admin-context-menu', { timeout: 5000 });
    await pageM.waitForTimeout(500); // allow op-pop-in animation to finish before measuring hit areas
    const box = await pageM.locator('#module-admin-context-menu').boundingBox();
    assert(box && box.y + box.height > 600, `menu does not appear anchored at bottom: ${JSON.stringify(box)}`);
    const itemAudit = [];
    for (const id of ['module-admin-context-menu-enable', 'module-admin-context-menu-disable', 'module-admin-context-menu-detail', 'module-admin-context-menu-copy', 'module-admin-context-menu-refresh']) {
      const bb = await pageM.locator(`#${id}`).boundingBox();
      assert(bb, `missing sheet item ${id}`);
      itemAudit.push({ id, h: Math.round(bb.height), w: Math.round(bb.width), ok: bb.height >= 40 });
    }
    assert(itemAudit.every((i) => i.ok), `sheet item <40px: ${JSON.stringify(itemAudit)}`);
    const ov = await overflowInfo(pageM);
    assert(ov.overflowPx === 0, `overflow with sheet: ${JSON.stringify(ov)}`);
    await snap(pageM, 'f04-bottom-sheet-context-mobile', 'F-04 — Context menu dạng bottom-sheet Mobile');
    await pageM.keyboard.press('Escape');
    await pageM.waitForTimeout(400);
    assert(await pageM.locator('#module-admin-context-menu').count() === 0, 'bottom sheet did not close on Escape');
    return { box, itemAudit };
  });

  await step('F04-05', 'Mobile detail drawer route, overflow=0, close', async () => {
    await pageM.goto(`${ORIGIN}/settings/modules?drawer=detail&module=document-template`, { waitUntil: 'domcontentloaded' });
    await pageM.waitForSelector('#module-admin-drawer-detail-status', { timeout: 30000 });
    await pageM.waitForTimeout(500);
    const ov = await overflowInfo(pageM);
    assert(ov.overflowPx === 0, `overflow in detail drawer: ${JSON.stringify(ov)}`);
    const text = await pageM.locator('#module-admin-drawer').innerText();
    assert(text.length > 20 && !/MODULE_ADMIN_[A-Z_]+/.test(text), 'mobile detail drawer raw/empty');
    await snap(pageM, 'f04-detail-drawer-mobile', 'F-04 — Drawer chi tiết module document-template Mobile');
    await pageM.click('#module-admin-drawer-detail-dismiss');
    await pageM.waitForTimeout(500);
    assert(await pageM.locator('#module-admin-drawer').count() === 0, 'mobile detail drawer not closed');
    return { ov };
  });

  await step('F04-06', 'Mobile toggle confirm drawer route + touch >= 40px', async () => {
    await pageM.goto(`${ORIGIN}/settings/modules?drawer=toggle&module=catalog`, { waitUntil: 'domcontentloaded' });
    await pageM.waitForSelector('#module-admin-drawer-confirm', { timeout: 30000 });
    await pageM.waitForTimeout(400);
    const ov = await overflowInfo(pageM);
    assert(ov.overflowPx === 0, `overflow in toggle drawer: ${JSON.stringify(ov)}`);
    const audit = await touchAudit(pageM, ['#module-admin-drawer-confirm', '#module-admin-drawer-cancel', '#module-admin-drawer-close']);
    const visible = audit.filter((a) => a.width > 0 && a.height > 0);
    assert(visible.length > 0 && visible.every((a) => a.ok), `drawer touch <40: ${JSON.stringify(audit)}`);
    await snap(pageM, 'f04-toggle-drawer-mobile', 'F-04 — Drawer xác nhận module catalog Mobile');
    await pageM.click('#module-admin-drawer-cancel');
    await pageM.waitForTimeout(500);
    assert(await pageM.locator('#module-admin-drawer').count() === 0, 'toggle drawer cancel failed');
    return { ov, audit: visible };
  });

  await step('F04-07', 'Mobile app console/page errors clean', async () => {
    assert((bucketM.appConsoleErrors || []).length === 0, `app console.errors: ${JSON.stringify(bucketM.appConsoleErrors)}`);
    assert(bucketM.pageErrors.length === 0, `pageErrors: ${JSON.stringify(bucketM.pageErrors)}`);
    assert(bucketM.pluginRuntimeRequests.length === 0, `plugin runtime requests: ${JSON.stringify(bucketM.pluginRuntimeRequests)}`);
    return { appConsoleErrors: 0, networkErrorLogs: (bucketM.consoleNetworkLogs || []).length, pageErrors: 0, pluginRuntimeRequests: 0, failedRequests: bucketM.failedRequests };
  });

  result.buckets.mobile = { appConsoleErrors: bucketM.appConsoleErrors, networkErrorLogs: bucketM.consoleNetworkLogs, consoleErrors: bucketM.consoleErrors, pageErrors: bucketM.pageErrors, failedRequests: bucketM.failedRequests, pluginRuntimeRequests: bucketM.pluginRuntimeRequests };
  result.overflowDesktop = overflowD;
  await ctxM.close();

  await browser.close();
  browser = null;
} catch (e) {
  log('FATAL', String(e && e.stack || e));
  result.fatal = String(e && e.stack || e);
  if (browser) await browser.close().catch(() => {});
}

result.summary = {
  total: steps.length,
  pass: steps.filter((s) => s.result === 'Pass').length,
  fail: steps.filter((s) => s.result === 'Fail').length,
};
flushResults('moduleadmin', result);
const st = loadState();
st.moduleAdmin = { summary: result.summary, evidence: evidence.length };
saveState(st);
log('SUMMARY', JSON.stringify(result.summary));
process.exit(result.summary.fail === 0 && !result.fatal ? 0 : 1);
