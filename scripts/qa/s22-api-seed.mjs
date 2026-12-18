#!/usr/bin/env node
/**
 * Sprint 22 QA — API/boot surface verification + official-API seeding for E2E flows
 * (form/workflow, org+employee, attendance device/kiosk, inventory, catalog,
 * notification, office, document-template). Read-only SQL is used only to
 * cross-check tenant_modules/module_outbox_events/audit/RLS metadata.
 * No product code edits; no secrets printed or written to docs.
 */
import { execFileSync } from 'node:child_process';
import { randomUUID } from 'node:crypto';
import { readFileSync, writeFileSync } from 'node:fs';
import { join } from 'node:path';
import { ROOT, API, ORIGIN, apiFetch, loadState, saveState, flushResults, log, log as logLine } from './s22-qa-lib.mjs';

function psql(sql) {
  return execFileSync('docker', ['exec', 'openerp-postgres-primary', 'psql', '-U', 'openerp', '-d', 'openerp_qa_s22', '-Atc', sql], { encoding: 'utf8' }).trim();
}

const steps = [];
function check(id, desc, cond, detail) {
  const entry = { id, desc, result: cond ? 'Pass' : 'Fail', detail: detail === undefined ? null : detail };
  steps.push(entry);
  logLine(`${cond ? 'PASS' : 'FAIL'} ${id} ${desc}${detail !== undefined ? ' :: ' + JSON.stringify(detail) : ''}`);
  return cond;
}
function info(id, desc, detail) {
  const entry = { id, desc, result: 'Info', detail: detail === undefined ? null : detail };
  steps.push(entry);
  logLine(`INFO ${id} ${desc}${detail !== undefined ? ' :: ' + JSON.stringify(detail) : ''}`);
  return true;
}

function findItem(items, predicate) {
  return (items || []).find(predicate);
}

async function main() {
  const state = loadState();
  state.seed = state.seed || {};
  const seed = state.seed;
  const login = JSON.parse(readFileSync(join(ROOT, '.tmp/qa-s22-login.json'), 'utf8'));
  seed.tenantId = login.data.user.tenant_id;
  seed.tenantSlug = login.data.user.tenant_slug;
  seed.adminUserId = login.data.user.user_id;
  seed.adminEmail = login.data.user.email;
  const runSuffix = seed.runSuffix || 'S22';

  // ============================ F-01 boot & API surface ============================
  const health = await fetch(`${API}/q/health/ready`);
  const healthJson = await health.json().catch(() => null);
  check('A-01', 'GET /q/health/ready 200 and status UP (DB + Redis)', health.status === 200 && healthJson?.status === 'UP',
    { status: health.status, health: healthJson?.status, checks: healthJson?.checks?.map((c) => c.name + ':' + c.status) });
  const bootLine = readFileSync(join(ROOT, '.tmp/qa-s22-backend.log'), 'utf8').split('\n').find((l) => l.includes('started in ') && l.includes('Listening on'));
  const bootMs = bootLine ? Number((bootLine.match(/started in ([0-9.]+)s/) || [])[1]) : null;
  info('A-02', 'Backend startup time from boot log (fresh DB, 79 migrations)', { bootSeconds: bootMs, bootLine: bootLine ? bootLine.trim().slice(0, 200) : null });

  const noAuth = await apiFetch('/api/v1/modules', { auth: false });
  check('A-03', 'GET /api/v1/modules without auth -> 401 UNAUTHORIZED', noAuth.status === 401 && noAuth.json?.code === 'UNAUTHORIZED', { status: noAuth.status, code: noAuth.json?.code });

  const legacy = [
    '/api/v1/plugins/runtime/inventory/api/v1/inventory/warehouses',
    '/api/v1/plugins/ui-manifest',
    '/api/v1/plugins/session-token',
    '/api/v1/plugins/public-session',
  ];
  const legacyResults = [];
  for (const p of legacy) {
    const r = await apiFetch(p, { auth: false });
    legacyResults.push({ path: p, status: r.status, code: r.json?.code || null });
    check(`A-04-${legacy.indexOf(p) + 1}`, `Legacy endpoint retired (not 200): ${p}`, r.status !== 200 && [401, 404, 405].includes(r.status), { status: r.status, code: r.json?.code });
  }

  const modules = await apiFetch('/api/v1/modules');
  check('A-05', 'GET /api/v1/modules 200 with 10 ACTIVE modules', modules.status === 200 && modules.json?.data?.items?.length === 10
    && modules.json.data.items.every((m) => m.status === 'ACTIVE' && m.enabled === true),
    { status: modules.status, count: modules.json?.data?.items?.length, keys: modules.json?.data?.items?.map((m) => m.module_key) });
  const tenantModules = await apiFetch('/api/v1/tenant/modules');
  check('A-06', 'GET /api/v1/tenant/modules 200 with 10 modules + dependents/can_disable', tenantModules.status === 200
    && tenantModules.json?.data?.items?.length === 10
    && tenantModules.json.data.items.every((m) => m.status === 'ACTIVE' && Array.isArray(m.dependents) && typeof m.can_disable === 'boolean'),
    { count: tenantModules.json?.data?.items?.length, orgDependents: findItem(tenantModules.json?.data?.items, (i) => i.module_key === 'org-structure')?.dependents, inventoryCanDisable: findItem(tenantModules.json?.data?.items, (i) => i.module_key === 'inventory')?.can_disable });
  const manifest = await apiFetch('/api/v1/modules/ui-manifest');
  const manifestEntries = (manifest.json?.data?.screens || []).map((s) => s.entry);
  check('A-07', 'GET /api/v1/modules/ui-manifest 200 contract 1.0, static entries /modules/<key>/main.js without token', manifest.status === 200
    && manifest.json?.data?.contract_version === '1.0'
    && manifestEntries.length >= 10
    && manifestEntries.every((e) => /^\/modules\/[a-z-]+\/main\.js(\?isolation=shadow)?$/.test(e)),
    { status: manifest.status, contract: manifest.json?.data?.contract_version, screens: manifestEntries.length, entries: [...new Set(manifestEntries)] });
  const platformTenantToken = await apiFetch('/api/v1/platform/modules');
  check('A-08', 'Tenant token cannot access platform module API -> 403 PLATFORM_ACCESS_DENIED', platformTenantToken.status === 403 && platformTenantToken.json?.code === 'PLATFORM_ACCESS_DENIED',
    { status: platformTenantToken.status, code: platformTenantToken.json?.code });
  const platformAdmins = Number(psql('select count(*) from platform_super_admins'));
  info('A-09', 'Platform super admin accounts in SINGLE_COMPANY QA DB', { platform_super_admins: platformAdmins });
  const schemasLegacy = psql("select count(*) from information_schema.schemata where schema_name like 'tenant_%'");
  const schemasLegacyNonSystem = psql("select count(*) from information_schema.schemata where schema_name like 'tenant_%' and schema_name <> 'tenant_00000000_catalog'");
  const legacySystemSchema = psql("select schema_name from information_schema.schemata where schema_name like 'tenant_%'");
  info('A-10-legacy', 'Legacy schemas on fresh DB (V5 historical chain; not used at runtime)', { schemas: schemasLegacy, names: legacySystemSchema });
  check('A-10', 'No tenant runtime schema beyond V5 historical tenant_00000000_catalog (runtime code reads public)', schemasLegacyNonSystem === '0', { legacySchemas: Number(schemasLegacy), names: legacySystemSchema });
  const appRole = psql("select rolsuper||'|'||rolbypassrls from pg_roles where rolname='openerp_app'");
  check('A-11', 'openerp_app role is NOSUPERUSER and NOBYPASSRLS', appRole === 'false|false', { roleFlags: appRole });
  const rlsCounts = psql("select count(*) filter (where c.relrowsecurity and c.relforcerowsecurity)||'|'||count(*) filter (where c.relrowsecurity) from pg_class c join pg_namespace n on n.oid=c.relnamespace where n.nspname='public' and c.relkind='r'");
  info('A-12', 'Public tables with RLS enabled/forced (read-only metadata)', { enabled_forced_total: rlsCounts });
  const entityReg = psql("select count(*)||'|'||count(distinct module_key) from sys_entity_registry where module_key is not null");
  info('A-13', 'Entity registry rows / distinct module_key', { rows_and_modules: entityReg });
  const tenantModulesDb = psql(`select count(*)||'|'||count(*) filter (where status='ACTIVE') from tenant_modules where tenant_id='${seed.tenantId}'`);
  check('A-14', 'DB tenant_modules has 10 ACTIVE rows for QA tenant', tenantModulesDb === '10|10', { countAndActive: tenantModulesDb });

  writeFileSync(join(ROOT, '.tmp/qa-s22-f01.json'), JSON.stringify({ health: healthJson, bootMs, legacyResults, moduleCount: 10, manifestScreens: manifestEntries.length }, null, 2));

  // ============================ F-09 seed org + employee + kiosk ============================
  const branches0 = await apiFetch('/api/v1/org/branches');
  let branch = findItem(branches0.json?.data?.items, (b) => b.code === 'QA-S22-BR');
  if (!branch) {
    const created = await apiFetch('/api/v1/org/branches', { method: 'POST', body: { code: 'QA-S22-BR', name: 'Chi nhánh QA S22', phone: '0900000000', address: 'Hà Nội', is_default: false, status: 'ACTIVE' } });
    branch = created.json?.data;
    check('B-01', 'Create org branch via POST /api/v1/org/branches', created.status === 200 || created.status === 201, { status: created.status, code: created.json?.code, id: branch?.id });
    if (!branch?.id) info('B-01-err', 'Branch create response', created.json);
  } else {
    check('B-01', 'Org branch QA-S22-BR reusable', true, { id: branch.id });
  }
  seed.branchId = branch?.id;
  const depts0 = await apiFetch('/api/v1/org/departments');
  let dept = findItem(depts0.json?.data?.items, (d) => d.code === 'QA-S22-DEPT');
  if (!dept && seed.branchId) {
    const created = await apiFetch('/api/v1/org/departments', { method: 'POST', body: { branch_id: seed.branchId, code: 'QA-S22-DEPT', name: 'Phòng Nhân sự QA S22', status: 'ACTIVE' } });
    dept = created.json?.data;
    check('B-02', 'Create org department via POST /api/v1/org/departments', created.status === 200 || created.status === 201, { status: created.status, code: created.json?.code, id: dept?.id });
    if (!dept?.id) info('B-02-err', 'Department create response', created.json);
  } else if (dept) {
    check('B-02', 'Org department QA-S22-DEPT reusable', true, { id: dept.id });
  }
  seed.departmentId = dept?.id;

  const emps0 = await apiFetch('/api/v1/employee/employees?page=0&size=50');
  let emp = findItem(emps0.json?.data?.items, (e) => e.employee_code === 'S22EMP001');
  if (!emp) {
    const created = await apiFetch('/api/v1/employee/employees', { method: 'POST', body: { employee_code: 'S22EMP001', full_name: 'Nguyễn Văn QA S22', status: 'ACTIVE', employee_type: 'EMPLOYEE', work_email: 'qa-s22-emp@example.com', personal_email: 'qa-s22-emp@example.com', phone: '0911111111' } });
    emp = created.json?.data;
    check('B-03', 'Create employee via POST /api/v1/employee/employees', created.status === 200 || created.status === 201, { status: created.status, code: created.json?.code, id: emp?.id });
    if (!emp?.id) info('B-03-err', 'Employee create response', created.json);
  } else {
    check('B-03', 'Employee S22EMP001 reusable', true, { id: emp.id });
  }
  seed.employeeId = emp?.id;
  if (seed.employeeId && seed.branchId && seed.departmentId) {
    const existingAssign = await apiFetch(`/api/v1/employee/employees/${seed.employeeId}/assignments`);
    let assign = (existingAssign.json?.data?.items || [])[0];
    if (!assign) {
      const created = await apiFetch(`/api/v1/employee/employees/${seed.employeeId}/assignments`, { method: 'POST', body: { branch_id: seed.branchId, department_id: seed.departmentId, job_title: 'Chuyên viên QA S22', is_primary: true, valid_from: '2026-01-01', status: 'ACTIVE' } });
      assign = created.json?.data;
      check('B-04', 'Create employee primary assignment with branch/department', created.status === 200 || created.status === 201, { status: created.status, code: created.json?.code, id: assign?.id, branch_id: assign?.branch_id, department_id: assign?.department_id });
      if (!assign?.id) info('B-04-err', 'Assignment create response', created.json);
    } else {
      check('B-04', 'Employee assignment reusable', true, { id: assign.id });
    }
    seed.assignmentId = assign?.id;
  }
  const empList = await apiFetch('/api/v1/employee/employees?page=0&size=50');
  check('B-05', 'GET /api/v1/employee/employees lists created employee', empList.status === 200 && (empList.json?.data?.items || []).some((e) => e.employee_code === 'S22EMP001'),
    { status: empList.status, code: empList.json?.code, count: empList.json?.data?.items?.length });
  const orgBranches = await apiFetch('/api/v1/org/branches');
  const orgDepartments = await apiFetch('/api/v1/org/departments');
  check('B-06', 'GET org branches/departments include seeded records', orgBranches.status === 200 && orgDepartments.status === 200
    && (orgBranches.json?.data?.items || []).some((b) => b.code === 'QA-S22-BR')
    && (orgDepartments.json?.data?.items || []).some((d) => d.code === 'QA-S22-DEPT'),
    { branches: orgBranches.json?.data?.items?.length, departments: orgDepartments.json?.data?.items?.length });

  // attendance device + kiosk public session
  const devices0 = await apiFetch('/api/v1/attendance/admin/devices?page=1&size=50');
  let device = findItem(devices0.json?.data?.items, (d) => d.device_code === 'KIOSK-S22-01');
  let deviceToken = null;
  if (!device) {
    const created = await apiFetch('/api/v1/attendance/admin/devices', { method: 'POST', body: { name: 'Kiosk QA S22', device_type: 'KIOSK', branch_id: seed.branchId, device_code: 'KIOSK-S22-01', pin: '246810' } });
    device = created.json?.data;
    deviceToken = device?.device_token || device?.public_token || null;
    check('B-07', 'Create attendance kiosk device via POST /api/v1/attendance/admin/devices', created.status === 200 || created.status === 201, { status: created.status, code: created.json?.code, id: device?.id, device_code: device?.device_code, has_token: Boolean(deviceToken) });
    if (!device?.id) info('B-07-err', 'Device create response', created.json);
  } else {
    const rotated = await apiFetch(`/api/v1/attendance/admin/devices/${device.id}/rotate`, { method: 'POST', body: {} });
    deviceToken = rotated.json?.data?.device_token || rotated.json?.data?.public_token || null;
    check('B-07', 'Kiosk device reusable; token rotated for QA session', rotated.status === 200, { status: rotated.status, id: device.id, has_token: Boolean(deviceToken) });
  }
  seed.deviceId = device?.id;
  seed.deviceCode = device?.device_code || 'KIOSK-S22-01';
  seed.deviceToken = deviceToken;
  if (deviceToken) {
    const ks = await apiFetch('/api/v1/public/session/kiosk', { method: 'POST', auth: false, body: { tenant_slug: seed.tenantSlug, device_code: seed.deviceCode, device_token: deviceToken } });
    const kioskToken = ks.json?.data?.token;
    seed.kioskPublicToken = kioskToken;
    check('B-08', 'POST /api/v1/public/session/kiosk issues PUBLIC_SURFACE Bearer scope=device_code', ks.status === 200 && ks.json?.code === 'PUBLIC_SESSION_ISSUED'
      && Boolean(kioskToken) && ks.json?.data?.module_key === 'attendance' && ks.json?.data?.scope_ref === seed.deviceCode && ks.json?.data?.token_type === 'Bearer',
      { status: ks.status, code: ks.json?.code, module_key: ks.json?.data?.module_key, scope_ref: ks.json?.data?.scope_ref, expires_in_seconds: ks.json?.data?.expires_in_seconds });
    if (kioskToken) {
      const empRes = await apiFetch(`/api/v1/attendance/kiosks/${seed.deviceCode}/employees?token=${encodeURIComponent(deviceToken)}`, { auth: false, headers: { Authorization: `Bearer ${kioskToken}` } });
      const empCount = empRes.json?.data?.items?.length ?? null;
      check('B-09', 'Kiosk public employees endpoint accepts Bearer token + device token (200)', empRes.status === 200 && empRes.json?.code === 'KIOSK_EMPLOYEES_LIST_SUCCESS', { status: empRes.status, code: empRes.json?.code, items: empCount });
      const refCount = Number(psql(`select count(*) from plg_attendance_employee_refs where tenant_id='${seed.tenantId}'`));
      info('B-09-note', 'attendance employee_refs projection rows (pre-existing baseline BUG-186 no sync job)', { employeeRefs: refCount, kioskItems: empCount });
      const wrongScope = await apiFetch('/api/v1/attendance/kiosks/OTHER-KIOSK-XYZ/employees?token=' + encodeURIComponent(deviceToken), { auth: false, headers: { Authorization: `Bearer ${kioskToken}` } });
      check('B-10', 'Kiosk token scope mismatch -> 403 PUBLIC_SURFACE_SCOPE_FORBIDDEN params.module=attendance', wrongScope.status === 403
        && wrongScope.json?.code === 'PUBLIC_SURFACE_SCOPE_FORBIDDEN' && wrongScope.json?.params?.module === 'attendance',
        { status: wrongScope.status, code: wrongScope.json?.code, params: wrongScope.json?.params });
      const badDeviceToken = await apiFetch(`/api/v1/attendance/kiosks/${seed.deviceCode}/employees?token=wrong-device-token`, { auth: false, headers: { Authorization: `Bearer ${kioskToken}` } });
      check('B-11', 'Kiosk wrong device token -> 401 KIOSK_DEVICE_TOKEN_INVALID', badDeviceToken.status === 401 && badDeviceToken.json?.code === 'KIOSK_DEVICE_TOKEN_INVALID',
        { status: badDeviceToken.status, code: badDeviceToken.json?.code });
      seed.kioskData = { empCount, wrongScopeStatus: wrongScope.status, wrongScopeCode: wrongScope.json?.code, badDeviceTokenStatus: badDeviceToken.status };
    }
  }
  // attendance admin endpoints load (for UI)
  const attEmp = await apiFetch('/api/v1/attendance/admin/employees');
  const attShifts = await apiFetch('/api/v1/attendance/admin/shifts');
  const attSettings = await apiFetch('/api/v1/attendance/admin/settings');
  check('B-12', 'Attendance admin endpoints load (employees/shifts/settings)', attEmp.status === 200 && attShifts.status === 200 && attSettings.status === 200,
    { employees: { status: attEmp.status, count: attEmp.json?.data?.items?.length }, shifts: { status: attShifts.status, count: attShifts.json?.data?.items?.length }, settings: { status: attSettings.status } });

  // ============================ F-10 inventory seed ============================
  const whList0 = await apiFetch('/api/v1/inventory/warehouses?q=QA-S22-WH&size=50');
  let wh = findItem(whList0.json?.data?.items, (w) => w.code === 'QA-S22-WH');
  if (!wh) {
    const created = await apiFetch('/api/v1/inventory/warehouses', { method: 'POST', body: { code: 'QA-S22-WH', name: 'Kho QA S22', branch_id: seed.branchId, warehouse_type: 'PHYSICAL', bin_mode: 'SIMPLE' } });
    wh = created.json?.data;
    check('C-01', 'Create inventory warehouse via POST /api/v1/inventory/warehouses', created.status === 200 || created.status === 201, { status: created.status, code: created.json?.code, id: wh?.id });
    if (!wh?.id) info('C-01-err', 'Warehouse create response', created.json);
  } else {
    check('C-01', 'Warehouse QA-S22-WH reusable', true, { id: wh.id });
  }
  seed.warehouseId = wh?.id;
  let sku = findItem((await apiFetch('/api/v1/inventory/skus?q=QA-S22-SKU&size=50')).json?.data?.items, (s) => s.sku_code === 'QA-S22-SKU');
  if (!sku) {
    const uomId = randomUUID();
    const created = await apiFetch('/api/v1/inventory/skus', { method: 'POST', body: { sku_code: 'QA-S22-SKU', name: 'Sản phẩm QA S22', tracking_mode: 'NONE', min_qty: 0, base_uom_id: uomId, uoms: [{ uom_id: uomId, uom_code: 'CAI', conversion_factor: 1, is_base: true }] } });
    sku = created.json?.data;
    check('C-02', 'Create inventory SKU via POST /api/v1/inventory/skus', created.status === 200 || created.status === 201, { status: created.status, code: created.json?.code, id: sku?.id });
    if (!sku?.id) info('C-02-err', 'SKU create response', created.json);
  } else {
    check('C-02', 'SKU QA-S22-SKU reusable', true, { id: sku.id });
  }
  seed.skuId = sku?.id;
  const whList = await apiFetch('/api/v1/inventory/warehouses?q=QA-S22-WH&size=50');
  const skuList = await apiFetch('/api/v1/inventory/skus?q=QA-S22-SKU&size=50');
  const stockList = await apiFetch('/api/v1/inventory/stock-balances?size=50');
  check('C-03', 'Inventory list endpoints return seeded warehouse/SKU (stock endpoint reachable)', whList.status === 200 && skuList.status === 200 && stockList.status === 200
    && (whList.json?.data?.items || []).some((w) => w.code === 'QA-S22-WH')
    && (skuList.json?.data?.items || []).some((s) => s.sku_code === 'QA-S22-SKU'),
    { warehouses: whList.json?.data?.items?.length, skus: skuList.json?.data?.items?.length, stockStatus: stockList.status });

  // ============================ F-12 catalog/notification/office seed ============================
  let catType = findItem((await apiFetch('/api/v1/catalog/types?include_inactive=true')).json?.data?.items, (t) => t.code === 'QA_S22_TYPE');
  if (!catType) {
    const created = await apiFetch('/api/v1/catalog/types', { method: 'POST', body: { code: 'QA_S22_TYPE', name_key: 'QA_S22_TYPE_NAME', description_key: 'QA_S22_TYPE_DESC', hierarchy_mode: 'FLAT', allowed_relations: [], allowed_parent_types: [], max_depth: 1, min_parents: 0, allow_free_text: true, versioned: false, effective_dated: false, attributes_schema: {}, status: 'ACTIVE' } });
    catType = created.json?.data;
    check('D-01', 'Create catalog type via POST /api/v1/catalog/types', created.status === 200 || created.status === 201, { status: created.status, code: created.json?.code, id: catType?.id || catType?.code });
    if (!catType) info('D-01-err', 'Catalog type create response', created.json);
  } else {
    check('D-01', 'Catalog type QA_S22_TYPE reusable', true, { code: catType.code });
  }
  let catItem = findItem((await apiFetch('/api/v1/catalog/types/QA_S22_TYPE/items?status=ACTIVE&size=50')).json?.data?.items, (i) => i.code === 'QA-S22-ITEM-01');
  if (!catItem && catType) {
    const created = await apiFetch('/api/v1/catalog/types/QA_S22_TYPE/items', { method: 'POST', body: { code: 'QA-S22-ITEM-01', name: 'Bản ghi catalog QA S22', description: 'Kiểm thử monolith', attributes: {}, sort_order: 1, status: 'ACTIVE' } });
    catItem = created.json?.data;
    check('D-02', 'Create catalog item via POST /api/v1/catalog/types/{code}/items', created.status === 200 || created.status === 201, { status: created.status, code: created.json?.code, id: catItem?.id });
    if (!catItem) info('D-02-err', 'Catalog item create response', created.json);
  } else if (catItem) {
    check('D-02', 'Catalog item QA-S22-ITEM-01 reusable', true, { id: catItem.id });
  }
  seed.catalogTypeCode = 'QA_S22_TYPE';
  seed.catalogItemCode = 'QA-S22-ITEM-01';

  let notif = null;
  {
    const created = await apiFetch('/api/v1/in-app-notification/notifications', { method: 'POST', body: { recipient_id: seed.adminUserId, title: 'Thông báo QA S22', body: 'Kiểm thử thông báo in-process', level: 'INFO' } });
    notif = created.json?.data;
    check('D-03', 'Create in-app notification via POST /api/v1/in-app-notification/notifications', created.status === 200 || created.status === 201, { status: created.status, code: created.json?.code, id: notif?.id });
    if (!notif) info('D-03-err', 'Notification create response', created.json);
  }
  const notifList = await apiFetch('/api/v1/in-app-notification/notifications');
  check('D-04', 'GET /api/v1/in-app-notification/notifications lists notification', notifList.status === 200 && (notifList.json?.data?.items || []).length >= 1,
    { status: notifList.status, count: notifList.json?.data?.items?.length });

  let officeDoc = null;
  {
    const created = await apiFetch('/api/v1/office/documents', { method: 'POST', body: { title: 'Tài liệu QA S22', original_filename: 'qa-s22.docx', file_extension: 'docx', doc_type: 'WORD', mime_type: 'application/vnd.openxmlformats-officedocument.wordprocessingml.document', size_bytes: 12 } });
    officeDoc = created.json?.data;
    check('D-05', 'Create office document metadata via POST /api/v1/office/documents', created.status === 200 || created.status === 201, { status: created.status, code: created.json?.code, id: officeDoc?.id });
    if (!officeDoc) info('D-05-err', 'Office create response', created.json);
  }
  const officeList = await apiFetch('/api/v1/office/documents?page=0&size=20');
  check('D-06', 'GET /api/v1/office/documents reachable', officeList.status === 200, { status: officeList.status, code: officeList.json?.code, count: officeList.json?.data?.items?.length ?? officeList.json?.data?.total_items ?? null });
  if (officeDoc?.id) seed.officeDocId = officeDoc.id;

  // ============================ F-07 form seed + HTML checks ============================
  const forms0 = await apiFetch('/api/v1/form/forms');
  let form = findItem(forms0.json?.data?.items, (f) => f.slug === 'qa-s22-form');
  if (!form) {
    const created = await apiFetch('/api/v1/form/forms', { method: 'POST', body: {
      slug: 'qa-s22-form',
      title: 'Biểu mẫu QA S22',
      description: 'Biểu mẫu kiểm thử end-to-end modular monolith',
      document: {
        layout: { mode: 'SECTION', columns: 1 },
        items: [
          { type: 'SECTION', title: 'Thông tin người gửi' },
          { type: 'SHORT_TEXT', ref: 'full_name', label: 'Họ và tên', required: true, placeholder: 'Nhập họ tên' },
          { type: 'SHORT_TEXT', ref: 'note', label: 'Ghi chú', required: false, placeholder: 'Nội dung bổ sung' },
        ],
      },
      entity_mapping: null,
    } });
    form = created.json?.data;
    check('E-01', 'Create form definition via POST /api/v1/form/forms', created.status === 200 || created.status === 201, { status: created.status, code: created.json?.code, id: form?.id });
    if (!form?.id) info('E-01-err', 'Form create response', created.json);
  } else {
    check('E-01', 'Form qa-s22-form reusable', true, { id: form.id });
  }
  seed.formId = form?.id;
  seed.formSlug = 'qa-s22-form';
  if (seed.formId && form?.publish_status !== 'PUBLISHED') {
    const published = await apiFetch(`/api/v1/form/forms/${seed.formId}/publish`, { method: 'POST' });
    check('E-02', 'Publish form via POST /api/v1/form/forms/{id}/publish', published.status === 200 && published.json?.data?.publish_status === 'PUBLISHED', { status: published.status, code: published.json?.code, publish_status: published.json?.data?.publish_status });
    if (published.status !== 200) info('E-02-err', 'Publish response', published.json);
  } else if (form?.publish_status === 'PUBLISHED') {
    check('E-02', 'Form already PUBLISHED', true, { publish_status: form.publish_status });
  }
  const publicHtmlRes = await fetch(`${API}/public/forms/${seed.tenantSlug}/${seed.formSlug}`);
  const publicHtml = await publicHtmlRes.text();
  check('E-03', 'Public form HTML bootstrap 200 references static /modules/form/main.js + /api/v1/public/session/form, no plugin_token/runtime', publicHtmlRes.status === 200
    && publicHtml.includes('/modules/form/main.js') && publicHtml.includes('/api/v1/public/session/form')
    && !publicHtml.includes('plugin_token') && !publicHtml.includes('/api/v1/plugins/runtime'),
    { status: publicHtmlRes.status, length: publicHtml.length });
  const formSession = await apiFetch('/api/v1/public/session/form', { method: 'POST', auth: false, body: { tenant_slug: seed.tenantSlug, form_slug: seed.formSlug } });
  seed.formPublicToken = formSession.json?.data?.token;
  check('E-04', 'POST /api/v1/public/session/form issues PUBLIC_SURFACE Bearer scope=form slug', formSession.status === 200 && formSession.json?.code === 'PUBLIC_SESSION_ISSUED'
    && Boolean(seed.formPublicToken) && formSession.json?.data?.module_key === 'form' && formSession.json?.data?.scope_ref === seed.formSlug,
    { status: formSession.status, code: formSession.json?.code, module_key: formSession.json?.data?.module_key, scope_ref: formSession.json?.data?.scope_ref });
  if (seed.formPublicToken) {
    const view = await apiFetch(`/api/v1/form/public/forms/${seed.formSlug}`, { auth: false, headers: { Authorization: `Bearer ${seed.formPublicToken}` } });
    check('E-05', 'GET public form view with Bearer token returns published document', view.status === 200 && view.json?.data?.slug === seed.formSlug && Array.isArray(view.json?.data?.document?.items), { status: view.status, code: view.json?.code, items: view.json?.data?.document?.items?.length });
    const wrongScope = await apiFetch('/api/v1/form/public/forms/not-this-form', { auth: false, headers: { Authorization: `Bearer ${seed.formPublicToken}` } });
    check('E-06', 'Form public token scope mismatch -> 403 PUBLIC_SURFACE_SCOPE_FORBIDDEN', wrongScope.status === 403 && wrongScope.json?.code === 'PUBLIC_SURFACE_SCOPE_FORBIDDEN', { status: wrongScope.status, code: wrongScope.json?.code });
  }

  // ============================ F-08 workflow seed (trigger before browser submits) ============================
  const defs0 = await apiFetch('/api/v1/workflow/definitions');
  let wfDef = findItem(defs0.json?.data?.items, (d) => d.key === 'qa-s22-form-flow');
  if (!wfDef) {
    const created = await apiFetch('/api/v1/workflow/definitions', { method: 'POST', body: { key: 'qa-s22-form-flow', document: { nodes: [
      { id: 'start', type: 'START', next: 'end' },
      { id: 'end', type: 'END', outcome: 'APPROVED' },
    ] } } });
    wfDef = created.json?.data;
    check('F-01', 'Create workflow definition via POST /api/v1/workflow/definitions', created.status === 200 || created.status === 201, { status: created.status, code: created.json?.code, id: wfDef?.id, key: wfDef?.key });
    if (!wfDef) info('F-01-err', 'Workflow definition create response', created.json);
  } else {
    check('F-01', 'Workflow definition qa-s22-form-flow reusable', true, { id: wfDef.id });
  }
  seed.workflowDefId = wfDef?.id;
  if (seed.workflowDefId && wfDef?.status !== 'PUBLISHED') {
    const published = await apiFetch(`/api/v1/workflow/definitions/${seed.workflowDefId}/publish`, { method: 'POST' });
    check('F-02', 'Publish workflow definition', published.status === 200 && published.json?.data?.status === 'PUBLISHED', { status: published.status, code: published.json?.code, statusField: published.json?.data?.status });
  } else if (wfDef?.status === 'PUBLISHED') {
    check('F-02', 'Workflow definition already PUBLISHED', true, { status: wfDef.status });
  }
  if (seed.workflowDefId) {
    const triggers = await apiFetch('/api/v1/workflow/triggers');
    let trig = findItem(triggers.json?.data?.items, (t) => t.definition_id === seed.workflowDefId && t.event_type === 'form.response.submitted');
    if (!trig) {
      const created = await apiFetch('/api/v1/workflow/triggers', { method: 'POST', body: { definition_id: seed.workflowDefId, source_plugin: 'form', entity: 'FormResponse', event_type: 'form.response.submitted' } });
      trig = created.json?.data;
      check('F-03', 'Create workflow trigger form.response.submitted -> definition', created.status === 200 || created.status === 201, { status: created.status, code: created.json?.code, id: trig?.id });
      if (!trig) info('F-03-err', 'Trigger create response', created.json);
    } else {
      check('F-03', 'Workflow trigger reusable', true, { id: trig.id });
    }
    seed.workflowTriggerId = trig?.id;
  }

  // ============================ F-11 document-template seed + render ============================
  const tplList = await apiFetch('/api/v1/doctpl/templates?page=0&size=20&q=QA_S22_TEMPLATE');
  let tplDetail = null;
  let tpl = findItem(tplList.json?.data?.items, (t) => (t.templateCode || t.template_code) === 'QA_S22_TEMPLATE');
  if (!tpl) {
    const created = await apiFetch('/api/v1/doctpl/templates', { method: 'POST', body: { templateCode: 'QA_S22_TEMPLATE', name: 'Mẫu QA S22', moduleCode: 'custom', entityType: 'custom_record', scopeLevel: 'TENANT', lang: 'vi', designerMode: 'VISUAL_PRINT', paperPreset: 'A4' } });
    tplDetail = created.json?.data;
    tpl = tplDetail?.summary;
    check('G-01', 'Create document template via POST /api/v1/doctpl/templates', created.status === 200 || created.status === 201, { status: created.status, code: created.json?.code, id: tpl?.templateId || tpl?.template_id || tpl?.id });
    if (!tpl) info('G-01-err', 'Template create response', created.json);
  } else {
    check('G-01', 'Template QA_S22_TEMPLATE reusable', true, { code: tpl.templateCode || tpl.template_code });
  }
  const templateId = tpl?.templateId || tpl?.template_id || tpl?.id;
  seed.templateId = templateId;
  let relaxedSodForQa = false;
  if (templateId) {
    const detail = await apiFetch(`/api/v1/doctpl/templates/${templateId}`);
    const versions = detail.json?.data?.versions || [];
    let versionStatus = versions[0]?.versionStatus || versions[0]?.version_status || null;
    seed.templateVersionId = versions[0]?.versionId || versions[0]?.version_id || null;
    check('G-02', 'Template detail has initial version', detail.status === 200 && versions.length >= 1, { status: detail.status, versions: versions.length, version_id: seed.templateVersionId, version_status: versionStatus });
    const policyNow = await apiFetch('/api/v1/doctpl/settings/policy');
    if (policyNow.json?.data?.sodMode === 'RELAXED_SINGLE_APPROVER') relaxedSodForQa = true;
    if (seed.templateVersionId && versionStatus !== 'PUBLISHED') {
      const policy = policyNow;
      if (policy.json?.data?.sodMode !== 'RELAXED_SINGLE_APPROVER') {
        const upd = await apiFetch('/api/v1/doctpl/settings/policy/sod', { method: 'PUT', body: { sodMode: 'RELAXED_SINGLE_APPROVER', reason: 'QA S22 single approver template publish', maskPublicVerify: false } });
        relaxedSodForQa = upd.status === 200;
        check('G-02a', 'Relax doctpl SoD policy for single-admin QA approval', upd.status === 200 && upd.json?.data?.sodMode === 'RELAXED_SINGLE_APPROVER', { status: upd.status, code: upd.json?.code, sodMode: upd.json?.data?.sodMode });
      }
      const submitted = await apiFetch(`/api/v1/doctpl/templates/${templateId}/versions/${seed.templateVersionId}/submit`, { method: 'POST', body: { comment: 'QA S22 submit' } });
      check('G-02b', 'Submit template version for approval', submitted.status === 200, { status: submitted.status, code: submitted.json?.code });
      const decided = await apiFetch(`/api/v1/doctpl/approvals/template-version/${seed.templateVersionId}/decide`, { method: 'POST', body: { decision: 'APPROVE', comment: 'QA S22 approve' } });
      check('G-02c', 'Approve template version (PUBLISHED)', decided.status === 200 && decided.json?.data?.action === 'APPROVE', { status: decided.status, code: decided.json?.code, action: decided.json?.data?.action });
      const detail2 = await apiFetch(`/api/v1/doctpl/templates/${templateId}`);
      versionStatus = detail2.json?.data?.versions?.[0]?.versionStatus || detail2.json?.data?.versions?.[0]?.version_status || null;
      check('G-02d', 'Template version persists as PUBLISHED', versionStatus === 'PUBLISHED', { versionStatus });
    }
    const recordId = seed.doctplRecordId || randomUUID();
    seed.doctplRecordId = recordId;
    const rendered = await apiFetch('/api/v1/doctpl/outputs/render', { method: 'POST', body: { entityType: 'custom_record', recordId, templateId, lang: 'vi', format: 'HTML', actionMode: 'EXPORT', runtimeParams: {}, idempotencyKey: 'qa-s22-render-export-1' } });
    const out = rendered.json?.data;
    seed.outputSnapshotId = out?.snapshotId || out?.snapshot_id;
    seed.signedDownloadUrl = out?.signedDownloadUrl || out?.signed_download_url;
    check('G-03', 'Render document-template output snapshot via POST /api/v1/doctpl/outputs/render', (rendered.status === 200 || rendered.status === 201) && Boolean(seed.outputSnapshotId) && Boolean(seed.signedDownloadUrl), { status: rendered.status, code: rendered.json?.code, snapshot_id: seed.outputSnapshotId, format: out?.outputFormat || out?.output_format, sha256: (out?.sha256Hash || out?.sha256_hash || '').slice(0, 12) });
    if (!out) info('G-03-err', 'Render response', rendered.json);
  }

  // signed download separate (avoid syntax complexity above)
  if (seed.signedDownloadUrl) {
    const tokenVal = readFileSync(join(ROOT, '.tmp/qa-s22-token.txt'), 'utf8').trim();
    const url = `${API}${seed.signedDownloadUrl.startsWith('/') ? '' : '/'}${seed.signedDownloadUrl}`;
    const dl = await fetch(url, { headers: { Authorization: `Bearer ${tokenVal}` } });
    const buf = Buffer.from(await dl.arrayBuffer());
    check('G-04', 'Signed document download valid token -> 200 bytes + no-store/nosniff', dl.status === 200 && buf.length > 0
      && (dl.headers.get('cache-control') || '').includes('no-store') && (dl.headers.get('x-content-type-options') || '') === 'nosniff',
      { status: dl.status, bytes: buf.length, cacheControl: dl.headers.get('cache-control'), nosniff: dl.headers.get('x-content-type-options') });
  }
  if (relaxedSodForQa) {
    const restored = await apiFetch('/api/v1/doctpl/settings/policy/sod', { method: 'PUT', body: { sodMode: 'ENFORCED', reason: 'Restore QA default after template approval', maskPublicVerify: false } });
    check('G-04b', 'Restore doctpl SoD policy to ENFORCED after QA approval', restored.status === 200 && restored.json?.data?.sodMode === 'ENFORCED', { status: restored.status, sodMode: restored.json?.data?.sodMode });
  }
  const verifyBad = await apiFetch('/api/v1/public/document-verify/dtv1.invalid.signature', { auth: false });
  check('G-05', 'Public document-verify invalid token -> 404 DOCTPL_QR_TOKEN_INVALID (endpoint wired)', verifyBad.status === 404 && verifyBad.json?.code === 'DOCTPL_QR_TOKEN_INVALID', { status: verifyBad.status, code: verifyBad.json?.code });
  // verify token availability check (not exposed by API/HTML render) — recorded limitation
  info('G-06', 'Valid dtv1 QR verify token is not exposed by output API or rendered HTML; valid-token path covered by W10 PublicSurfaceGapIntegrationTest (seeded token)', { accessibleViaProductApi: false });

  // ============================ persist ============================
  saveState(state);
  writeFileSync(join(ROOT, '.tmp/qa-s22-api-seed-results.json'), JSON.stringify({ steps, seed: sanitizeSeed(seed) }, null, 2));
  flushResults('apiSeed', { summary: summarize(steps), steps, seed: sanitizeSeed(seed) });
  const summary = summarize(steps);
  logLine('SUMMARY', JSON.stringify(summary));
  process.exit(summary.fail === 0 ? 0 : 1);
}

function sanitizeSeed(seed) {
  const copy = { ...seed };
  delete copy.formPublicToken;
  delete copy.kioskPublicToken;
  delete copy.deviceToken;
  return copy;
}
function summarize(steps) {
  return { total: steps.filter((s) => s.result !== 'Info').length, pass: steps.filter((s) => s.result === 'Pass').length, fail: steps.filter((s) => s.result === 'Fail').length, info: steps.filter((s) => s.result === 'Info').length };
}

main().catch((e) => {
  logLine('FATAL', String(e && e.stack || e));
  try {
    writeFileSync(join(ROOT, '.tmp/qa-s22-api-seed-results.json'), JSON.stringify({ steps, fatal: String(e && e.stack || e) }, null, 2));
  } catch { /* ignore */ }
  process.exit(1);
});
