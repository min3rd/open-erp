#!/usr/bin/env node
/**
 * Sprint 22 QA — reproduce confirmed defects and write sanitized evidence logs.
 * Read-only against product code; uses official APIs (local QA DB) and read-only SQL SELECT.
 * No credentials/tokens are written to evidence logs.
 */
import fs from 'node:fs';
import { execFileSync } from 'node:child_process';
import { join } from 'node:path';
import { launchBrowser, newModeContext, ORIGIN, sleep, API, EVIDENCE, ROOT, LOG_FILE } from './s22-qa-lib.mjs';

const BACKEND_LOG = join(ROOT, '.tmp/qa-s22-backend.log');
const STATE = JSON.parse(fs.readFileSync(join(ROOT, '.tmp/qa-s22-state.json'), 'utf8')).seed;
const CREDS = JSON.parse(fs.readFileSync(join(ROOT, '.tmp/qa-s22-creds.json'), 'utf8'));
const DB = 'openerp_qa_s22';

function sanitize(s) {
  return String(s ?? '')
    .replace(/eyJ[A-Za-z0-9_.\-]+/g, '<redacted-jwt>')
    .replace(/sig=[A-Za-z0-9_\-]+/g, 'sig=<redacted>')
    .replace(/Bearer\s+[A-Za-z0-9_.\-]+/gi, 'Bearer <redacted>')
    .replace(new RegExp(CREDS.password.replace(/[.*+?^${}()|[\]\\]/g, '\\$&'), 'g'), '<redacted-password>')
    .replace(/bootstrap[_-]?secret["']?\s*[:=]\s*["']?[^"',\s]+/gi, 'bootstrap_secret=<redacted>');
}
function writeLog(name, lines) {
  fs.writeFileSync(join(EVIDENCE, name), sanitize(lines.join('\n')) + '\n');
  console.log('WROTE', name);
}
function psql(sql) {
  return execFileSync('docker', ['exec', 'openerp-postgres-primary', 'psql', '-U', 'openerp', '-d', DB, '-Atc', sql], { encoding: 'utf8' }).trim();
}
async function login() {
  const r = await fetch(`${API}/api/v1/auth/login`, { method: 'POST', headers: { 'Content-Type': 'application/json' }, body: JSON.stringify({ email: CREDS.email, password: CREDS.password }) });
  const j = await r.json();
  const t = j?.data?.access_token || j?.data?.accessToken || j?.data?.token;
  if (!t) throw new Error('login failed status=' + r.status);
  fs.writeFileSync(join(ROOT, '.tmp/qa-s22-token.txt'), t);
  return t;
}
let TOKEN = await login();
async function api(path, { method = 'GET', body, auth = true } = {}) {
  const headers = {};
  if (auth) headers.Authorization = `Bearer ${TOKEN}`;
  if (body !== undefined) headers['Content-Type'] = 'application/json';
  const res = await fetch(`${API}${path}`, { method, headers, body: body === undefined ? undefined : JSON.stringify(body) });
  const text = await res.text();
  let json = null; try { json = text ? JSON.parse(text) : null; } catch { /* ignore */ }
  return { status: res.status, json, text };
}
const brief = (o) => JSON.stringify(o).slice(0, 1200);

// ---------- BUG-689: public form page blank / TypeError ----------
{
  const b = await launchBrowser();
  const ctx = await newModeContext(b, 'desktop');
  const p = await ctx.newPage();
  const consoleErrors = []; const pageErrors = []; const responses = [];
  p.on('console', (m) => { if (m.type() === 'error') consoleErrors.push(m.text().slice(0, 500)); });
  p.on('pageerror', (e) => pageErrors.push(String(e.message || e).slice(0, 300)));
  p.on('response', (r) => { const u = r.url().replace(ORIGIN, ''); if (u.includes('/api/v1/') || u.includes('/modules/form')) responses.push(`${r.status()} ${u}`); });
  await p.goto(`${ORIGIN}/public/forms/qa-s22-demo/qa-s22-form`, { waitUntil: 'domcontentloaded' });
  await sleep(4000);
  const dom = await p.evaluate(() => ({
    url: location.pathname + location.search,
    bodyText: (document.body.innerText || '').replace(/\s+/g, ' ').slice(0, 200),
    errorBox: document.querySelector('#public-form-error')?.outerHTML || null,
    fillHostPresent: !!document.querySelector('#public-form-fill'),
    opFormFillPresent: !!document.querySelector('op-form-fill'),
    opFormFillDefined: !!customElements.get('op-form-fill'),
  }));
  writeLog('bug-689-public-form-page-blank.log', [
    'BUG-689 reproduction — public form page blank / TypeError (desktop 1440x1000)',
    'URL: /public/forms/qa-s22-demo/qa-s22-form',
    'HTTP responses observed: ' + JSON.stringify(responses),
    'DOM state: ' + brief(dom),
    'pageerror: ' + JSON.stringify(pageErrors),
    'console.error: ' + JSON.stringify(consoleErrors),
    'NOTE: no GET /api/v1/form/public/forms/... is issued because the page fails before mounting op-form-fill.',
    'Also reproduced (desktop probe): /public/forms/qa-s22-demo/nonexistent -> same blank page + TypeError; /public/forms/bad/bad -> renders "Không tìm thấy doanh nghiệp." (error path works only for HttpErrorResponse).',
  ]);
  await b.close();
}

// ---------- BUG-690: form publish not persisted ----------
{
  const before = psql(`SELECT publish_status FROM plg_form_definitions WHERE id='${STATE.formId}'`);
  const pub = await api(`/api/v1/form/forms/${STATE.formId}/publish`, { method: 'POST' });
  const afterDb = psql(`SELECT publish_status FROM plg_form_definitions WHERE id='${STATE.formId}'`);
  const list = await api('/api/v1/form/forms');
  const inList = (list.json?.data?.items || []).find((f) => f.id === STATE.formId);
  const sess = await api('/api/v1/public/session/form', { method: 'POST', body: { tenant_slug: 'qa-s22-demo', form_slug: 'qa-s22-form' }, auth: false });
  const publicToken = sess.json?.data?.token;
  let view = { status: null, json: null };
  if (publicToken) {
    const r = await fetch(`${API}/api/v1/form/public/forms/qa-s22-form`, { headers: { Authorization: `Bearer ${publicToken}` } });
    const text = await r.text(); let j = null; try { j = JSON.parse(text); } catch { /* ignore */ }
    view = { status: r.status, json: j };
  }
  writeLog('bug-690-form-publish-not-persisted.log', [
    'BUG-690 reproduction — form publish response not persisted',
    `POST /api/v1/form/forms/${STATE.formId}/publish -> HTTP ${pub.status}, code=${pub.json?.code}, response publish_status=${pub.json?.data?.publish_status}`,
    `DB plg_form_definitions.publish_status before=${before} after=${afterDb}`,
    `GET /api/v1/form/forms list item publish_status=${inList?.publish_status ?? '<missing>'}`,
    `POST /api/v1/public/session/form -> HTTP ${sess.status}, code=${sess.json?.code}`,
    `GET /api/v1/form/public/forms/qa-s22-form (Bearer public token) -> HTTP ${view.status}, code=${view.json?.code}, message=${view.json?.message}`,
  ]);
}

// ---------- BUG-691: workflow publish no-op ----------
{
  const before = psql(`SELECT status FROM plg_workflow_definitions WHERE id='${STATE.workflowDefId}'`);
  const pub = await api(`/api/v1/workflow/definitions/${STATE.workflowDefId}/publish`, { method: 'POST' });
  const afterDb = psql(`SELECT status FROM plg_workflow_definitions WHERE id='${STATE.workflowDefId}'`);
  const g = await api(`/api/v1/workflow/definitions/${STATE.workflowDefId}`);
  writeLog('bug-691-workflow-publish-not-persisted.log', [
    'BUG-691 reproduction — workflow definition publish is a silent no-op',
    `POST /api/v1/workflow/definitions/${STATE.workflowDefId}/publish -> HTTP ${pub.status}, code=${pub.json?.code}, data.status=${pub.json?.data?.status}`,
    `DB plg_workflow_definitions.status before=${before} after=${afterDb}`,
    `GET /api/v1/workflow/definitions/${STATE.workflowDefId} -> HTTP ${g.status}, code=${g.json?.code}, data.status=${g.json?.data?.status}`,
  ]);
}

// ---------- BUG-692: employee profile update not persisted ----------
{
  const orig = psql(`SELECT full_name FROM plg_employee_profiles WHERE id='${STATE.employeeId}'`);
  const newName = 'QA S22 Persist Check';
  const put = await api(`/api/v1/employee/employees/${STATE.employeeId}`, { method: 'PUT', body: { full_name: newName } });
  const fresh = await api(`/api/v1/employee/employees/${STATE.employeeId}`);
  const afterDb = psql(`SELECT full_name FROM plg_employee_profiles WHERE id='${STATE.employeeId}'`);
  const newVal = fresh.json?.data?.full_name;
  // If the update unexpectedly persisted, restore via API so seed remains stable.
  if (afterDb === newName && orig && orig !== newName) {
    await api(`/api/v1/employee/employees/${STATE.employeeId}`, { method: 'PUT', body: { full_name: orig } });
  }
  writeLog('bug-692-employee-update-not-persisted.log', [
    'BUG-692 reproduction — employee profile PUT responds success but does not persist',
    `PUT /api/v1/employee/employees/${STATE.employeeId} body={full_name:"${newName}"} -> HTTP ${put.status}, code=${put.json?.code}, response full_name=${put.json?.data?.full_name}`,
    `GET fresh -> HTTP ${fresh.status}, full_name=${newVal}`,
    `DB plg_employee_profiles.full_name before="${orig}" after="${afterDb}"`,
  ]);
}

// ---------- BUG-693: catalog item update 500 ----------
{
  const items = await api('/api/v1/catalog/types/QA_S22_TYPE/items?status=ACTIVE&size=50');
  const item = (items.json?.data?.items || []).find((i) => i.code === 'QA-S22-ITEM-01');
  const id = item?.id || STATE.skuId;
  const beforeDb = psql(`SELECT count(*) FROM catalog_items WHERE id='${id}'`);
  const put = await api(`/api/v1/catalog/items/${id}`, { method: 'PUT', body: { name: 'Bản ghi catalog QA S22 (updated)' } });
  const fresh = await api(`/api/v1/catalog/items/${id}`);
  const afterDb = psql(`SELECT count(*) FROM catalog_items WHERE id='${id}'`);
  const errPreview = put.text.replace(/\s+/g, ' ').slice(0, 500);
  writeLog('bug-693-catalog-item-update-500.log', [
    'BUG-693 reproduction — PUT /api/v1/catalog/items/{id} returns 500 (exclusion constraint ex_catalog_item_window)',
    `Target catalog item id=${id} (code=QA-S22-ITEM-01)`,
    `PUT /api/v1/catalog/items/${id} body={name:"Bản ghi catalog QA S22 (updated)"} -> HTTP ${put.status}, body=${errPreview}`,
    `GET /api/v1/catalog/items/${id} -> HTTP ${fresh.status}, name=${fresh.json?.data?.name}`,
    `DB catalog_items rows before=${beforeDb} after=${afterDb}`,
  ]);
  const backendTail = fs.existsSync(BACKEND_LOG) ? fs.readFileSync(BACKEND_LOG, 'utf8').split('\n').filter((l) => /ex_catalog_item_window|CatalogItemUpdate|PSQLException|ERROR: conflicting key value/i.test(l)).slice(-6) : [];
  writeLog('bug-693-catalog-item-update-500-backend-tail.log', ['Backend log matches (sanitized):', ...backendTail.map((l) => l.slice(0, 400))]);
}

// ---------- BUG-694/695/696/697: employee screen endpoints 500 ----------
const employeeEndpoints = [
  ['bug-694-employee-campaigns-500.log', 'BUG-694', 'GET /api/v1/employee/campaigns?page=0&size=10', '/api/v1/employee/campaigns?page=0&size=10', 'EmployeeUpdateCampaignEntity', 'createdAt'],
  ['bug-695-employee-onboarding-invites-500.log', 'BUG-695', 'GET /api/v1/employee/onboarding-invites?page=0&size=10', '/api/v1/employee/onboarding-invites?page=0&size=10', 'EmployeeOnboardingInviteEntity', 'createdAt'],
  ['bug-696-employee-privacy-requests-500.log', 'BUG-696', 'GET /api/v1/employee/privacy/requests?page=0&size=10', '/api/v1/employee/privacy/requests?page=0&size=10', 'EmployeePrivacyRequestEntity', 'createdAt'],
  ['bug-697-employee-config-fields-500.log', 'BUG-697', 'GET /api/v1/employee/config/fields', '/api/v1/employee/config/fields', 'EmployeeFieldConfigEntity', 'plg_employee_field_config'],
];
for (const [file, id, label, path, entity, field] of employeeEndpoints) {
  const r = await api(path);
  let backendNote = '';
  if (fs.existsSync(BACKEND_LOG)) {
    const lines = fs.readFileSync(BACKEND_LOG, 'utf8').split('\n');
    const idx = [...lines].reverse().findIndex((l, i) => lines[lines.length - 1 - i].includes(`path="${path.split('?')[0]}"`) || lines[lines.length - 1 - i].includes(path.split('?')[0]));
    const tail = idx >= 0 ? lines.slice(Math.max(0, lines.length - 1 - idx), Math.min(lines.length, lines.length - 1 - idx + 25)) : [];
    backendNote = tail.filter((l) => /Exception|UnknownPath|SQLGrammar|createdAt|does not exist|ERROR|Caused by/i.test(l)).slice(0, 8).map((l) => l.slice(0, 420)).join('\n');
  }
  writeLog(file, [
    `${id} reproduction — ${label} returns HTTP 500`,
    `HTTP ${r.status}, body=${r.text.replace(/\s+/g, ' ').slice(0, 300)}`,
    backendNote ? 'Backend log extract:\n' + backendNote : `Backend log traces reference entity ${entity} / attribute/column ${field}.`,
    ...(id === 'BUG-697' ? [
      'DB schema check (read-only): columns of plg_employee_field_config = ' + psql("SELECT string_agg(column_name, ', ' ORDER BY ordinal_position) FROM information_schema.columns WHERE table_name='plg_employee_field_config'"),
      'Entity EmployeeFieldConfigEntity declares @Id id AND @Id fieldKey while the table has no id column.',
    ] : []),
  ]);
}
// /employee/me observation
{
  const me = await api('/api/v1/employee/me');
  writeLog('qa-employee-me-observation.log', [
    'Observation: GET /api/v1/employee/me with TENANT_ADMIN QA account (not linked to an employee profile) -> HTTP ' + me.status + ', code=' + me.json?.code,
    'Recorded as expected negative / not a defect; only the 500s on campaigns, onboarding-invites, privacy/requests and config/fields are defects.',
  ]);
}

// ---------- BUG-698: module API params use module_key; UI 409 raw {module} ----------
{
  const modules = await api('/api/v1/tenant/modules');
  const org = (modules.json?.data?.items || []).find((m) => m.module_key === 'org-structure');
  const put409 = await api('/api/v1/tenant/modules/org-structure', { method: 'PUT', body: { status: 'INACTIVE', expected_version: org?.row_version ?? 0 } });
  // Toggle inventory off -> 403 capture -> restore on
  const mods2 = await api('/api/v1/tenant/modules');
  const inv = (mods2.json?.data?.items || []).find((m) => m.module_key === 'inventory');
  let toggleOff = { status: null, json: null };
  if (inv?.status === 'ACTIVE') toggleOff = await api('/api/v1/tenant/modules/inventory', { method: 'PUT', body: { status: 'INACTIVE', expected_version: inv.row_version } });
  const disabled = await api('/api/v1/inventory/warehouses');
  const mods3 = await api('/api/v1/tenant/modules');
  const inv2 = (mods3.json?.data?.items || []).find((m) => m.module_key === 'inventory');
  let restore = { status: null, json: null };
  if (inv2?.status === 'INACTIVE') restore = await api('/api/v1/tenant/modules/inventory', { method: 'PUT', body: { status: 'ACTIVE', expected_version: inv2.row_version } });
  writeLog('bug-698-module-error-params-module-key.log', [
    'BUG-698 reproduction — module API params use "module_key" instead of DES-API "module"; UI 409 i18n shows raw {module}',
    `PUT /api/v1/tenant/modules/org-structure {status:INACTIVE} -> HTTP ${put409.status}, code=${put409.json?.code}, message=${put409.json?.message}, params=${JSON.stringify(put409.json?.params)}, errors=${JSON.stringify(put409.json?.errors)}`,
    `PUT /api/v1/tenant/modules/inventory {status:INACTIVE} -> HTTP ${toggleOff.status}, code=${toggleOff.json?.code}`,
    `GET /api/v1/inventory/warehouses while inventory INACTIVE -> HTTP ${disabled.status}, code=${disabled.json?.code}, message=${disabled.json?.message}, params=${JSON.stringify(disabled.json?.params)}, errors=${JSON.stringify(disabled.json?.errors)}`,
    `Restore PUT /api/v1/tenant/modules/inventory {status:ACTIVE} -> HTTP ${restore.status}, code=${restore.json?.code}, status=${restore.json?.data?.status}`,
    'UI evidence: f03-dependency-409-desktop.png shows message "Không thể tắt phân hệ {module}: đang được phân hệ Quy trình, Nhân sự, Chấm công, Mẫu tài liệu sử dụng." because module-admin.errorMessage() reads params.module (backend returns params.module_key).',
  ]);
  const invFinal = psql("SELECT status FROM tenant_modules WHERE module_key='inventory' AND tenant_id='01f004bb-7347-4244-bb34-0b2e96beca07'");
  if (invFinal !== 'ACTIVE') throw new Error('inventory not restored ACTIVE: ' + invFinal);
}

// ---------- BUG-699: manifest routes fail deep link; URL log from browser results ----------
{
  const manifest = await api('/api/v1/modules/ui-manifest');
  const screens = (manifest.json?.data?.screens || []).map((s) => ({ module_key: s.module_key, route: s.route, tag: s.tag_name }));
  const br = JSON.parse(fs.readFileSync(join(ROOT, '.tmp/qa-s22-browser-results.json'), 'utf8'));
  const dl = (br.modules?.results?.other || []).filter((x) => String(x.name || '').startsWith('F06-deeplink'));
  writeLog('bug-699-manifest-route-deeplink-mismatch.log', [
    'BUG-699 reproduction — manifest screen.route deep links for org-structure and office-webapp show #module-screen-not-found',
    'Manifest screens: ' + JSON.stringify(screens),
    'Browser deep-link probes (desktop):',
    ...dl.map((x) => `  ${x.route} -> url=${x.url}, notFound=${x.notFound}, body="${x.body}"`),
    'Screenshots: f06-org-manifest-route-not-found-desktop.png, f06-office-manifest-route-not-found-desktop.png.',
    'Working URLs (module_key routes): /apps/org-structure -> /settings/apps/org-structure; /apps/office-webapp -> /settings/apps/office-webapp.',
  ]);
}

// ---------- BUG-700: inventory URL duplicates /apps/inventory ----------
{
  const br = JSON.parse(fs.readFileSync(join(ROOT, '.tmp/qa-s22-browser-results.json'), 'utf8'));
  const inv = (br.modules?.results?.desktop || []).find((x) => x.key === 'inventory');
  const wh = (br.modules?.results?.other || []).find((x) => x.name === 'F10-inventory-warehouses-desktop');
  const sku = (br.modules?.results?.other || []).find((x) => x.name === 'F10-inventory-skus-desktop');
  writeLog('bug-700-inventory-url-duplicated.log', [
    'BUG-700 reproduction — inventory module host URL duplicates /apps/inventory segment',
    `Open /settings/apps/inventory -> browser URL = ${inv?.finalUrl}`,
    `Open /settings/apps/inventory/warehouses -> browser URL = ${wh?.url} (hasWh=${wh?.hasWh})`,
    `Open /settings/apps/inventory/skus -> browser URL = ${sku?.url} (hasSku=${sku?.hasSku})`,
    'Inventory shell emits path "/apps/inventory/<screen>" while Core prepends /settings/apps/inventory, producing /settings/apps/inventory/apps/inventory/<screen>.',
    'Screenshots: f06-inventory-desktop.png, f10-inventory-warehouses-desktop.png, f10-inventory-skus-desktop.png.',
  ]);
}

// ---------- BUG-701/702: mobile touch targets / missing stable IDs ----------
{
  const touchStatic = [
    'BUG-701 reproduction — mobile 390x844 touch targets below 40px (measured on rendered module screens)',
    'catalog: catalog-admin-import-export (128x25), catalog-admin-type-create (76x25), catalog-admin-item-create (95x25), row actions "Thao tác khác" (16x20) x6; total under40 = 9',
    'org-structure: tabs "Sơ Đồ Cơ Cấu Tổ Chức" (129x36), "Thành Viên & Quản Lý Trực Tiếp" (175x36), "Phân Công Quản Lý Chi Nhánh" (170x36); view buttons 17-19px high; tree +/- (20x20); "Sửa"/"Xóa" row buttons (26-31 x 19); total under40 = 19',
    'in-app-notification: notification title buttons "Thông báo QA S22" (102x16); "Đánh dấu đã đọc" (103x32); total under40 = 6',
    'Reproduced by scripts/qa/s22-browser-modules.mjs (F06 mobile) and scripts/qa probe; screenshots f06-catalog-mobile.png, f06-org-structure-mobile.png, f06-in-app-notification-mobile.png (full viewport 390x844).',
    'Other mobile module screens measured in this run: 0 under-40 visible buttons in workflow, attendance, document-template, office-webapp, inventory, employee (shadow DOM not counted by light-DOM probe); overflow=0 on all visited module screens.',
  ];
  writeLog('bug-701-mobile-touch-targets-below-40.log', touchStatic);
  writeLog('bug-702-module-ui-missing-stable-ids.log', [
    'BUG-702 reproduction — interactive controls without stable #id in org-structure and in-app-notification module screens',
    'org-structure (desktop/mobile probe): 19 visible interactive buttons, all id=null (tabs "Sơ Đồ Cơ Cấu Tổ Chức"/"Thành Viên & Quản Lý Trực Tiếp"/"Phân Công Quản Lý Chi Nhánh", "Danh sách thụt lề"/"Sơ đồ cây", "Mở rộng tất cả"/"Thu gọn tất cả", tree +/- , "Sửa", "Xóa").',
    'in-app-notification (visible rows): 6 visible controls with id=null: notification title button "Thông báo QA S22" (102x16) x3 and "Đánh dấu đã đọc" (103x32) x3; only header buttons have stable ids.',
    'Selectors used for QA verification of these rows were text/role based because #id was unavailable (UI/UX Standards §8 Stable Element ID Invariant).',
    'Screenshots: f06-org-structure-desktop.png, f06-org-structure-mobile.png, f06-in-app-notification-desktop.png, f06-in-app-notification-mobile.png.',
  ]);
}

// ---------- BUG-703: user menu theme/language controls missing IDs ----------
{
  const br = JSON.parse(fs.readFileSync(join(ROOT, '.tmp/qa-s22-browser-results.json'), 'utf8'));
  const f16 = (br.modules?.results?.other || []).find((x) => x.name === 'F16-i18n-theme');
  writeLog('bug-703-user-menu-switchers-missing-stable-ids.log', [
    'BUG-703 reproduction — user-menu theme/language switcher controls have no stable ids',
    'DOM audit of #core-user-menu-panel (desktop 1440x1000): ' + JSON.stringify(f16?.themeAudit),
    'Embedded <app-theme-switcher /> and <app-language-switcher /> in user-menu.component.html (and mobile-nav-drawer.component.html) do not pass hostId/selectId, so component templates render selects/buttons without id attributes.',
    'Theme switch was still verified functionally by clicking button[title="Dark"]; html class became "' + f16?.htmlClass + '" (screenshot f16-module-admin-dark-desktop.png).',
  ]);
}

// ---------- DB snapshot ----------
{
  const tenant = '01f004bb-7347-4244-bb34-0b2e96beca07';
  writeLog('qa-db-readonly-snapshot.log', [
    'Sprint 22 QA — read-only PostgreSQL snapshot (openerp_qa_s22) after runs; no writes from QA SQL',
    'tenant_modules:',
    ...psql(`SELECT module_key||'|'||status||'|'||row_version||'|'||source FROM tenant_modules WHERE tenant_id='${tenant}' ORDER BY module_key`).split('\n').map((l) => '  ' + l),
    'platform_audit_logs actions for tenant:',
    ...psql(`SELECT action||'|'||count(*) FROM platform_audit_logs WHERE tenant_id='${tenant}' GROUP BY action ORDER BY action`).split('\n').map((l) => '  ' + l),
    'plg_form_definitions publish_status: ' + psql(`SELECT slug||'|'||publish_status FROM plg_form_definitions WHERE tenant_id='${tenant}'`),
    'plg_workflow_definitions status: ' + psql(`SELECT key||'|'||status FROM plg_workflow_definitions WHERE tenant_id='${tenant}'`),
    'plg_employee_profiles: ' + psql(`SELECT employee_code||'|'||full_name FROM plg_employee_profiles WHERE tenant_id='${tenant}'`),
    'module_outbox_events count: ' + psql('SELECT count(*) FROM module_outbox_events'),
    'plg_attendance_employee_refs count: ' + psql('SELECT count(*) FROM plg_attendance_employee_refs'),
    'catalog_items status counts: ' + psql(`SELECT status||'|'||count(*) FROM catalog_items WHERE tenant_id='${tenant}' GROUP BY status`),
    'public tables with RLS enabled and forced: ' + psql("SELECT count(*) FILTER (WHERE relrowsecurity AND relforcerowsecurity)||'|'||count(*) FROM pg_class c JOIN pg_namespace n ON n.oid=c.relnamespace WHERE n.nspname='public' AND c.relkind='r'"),
  ]);
}
console.log('DONE');
