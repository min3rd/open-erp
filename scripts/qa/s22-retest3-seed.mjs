#!/usr/bin/env node
/**
 * Sprint 22 QA retest round 2 (TR-S22-001 1.2) — official-API seeding on the
 * real stack (web :8080 same-origin proxy, DB `openerp`). Seeds org/employee,
 * kiosk device, inventory, catalog, notification, office, form (published +
 * draft), workflow definition/trigger, and document-template flows.
 * Read-only SQL is used only to cross-check seeded records.
 */
import { randomUUID } from 'node:crypto';
import { readFileSync, writeFileSync } from 'node:fs';
import { join } from 'node:path';
import {
  BACKEND, EVID, LOGIN_FILE, ORIGIN, ROOT, api, createLogger, loadState, psql, saveState,
} from './s22-retest3-lib.mjs';

const LOG = join(EVID, 'qa-s22-retest3-seed.log');
const { log, check, info, steps, summarize } = createLogger(LOG);

function findItem(items, predicate) { return (items || []).find(predicate); }

async function main() {
  const state = loadState();
  state.seed = state.seed || {};
  const seed = state.seed;
  const login = JSON.parse(readFileSync(LOGIN_FILE, 'utf8'));
  seed.tenantId = login.data.user.tenant_id;
  seed.tenantSlug = login.data.user.tenant_slug;
  seed.adminUserId = login.data.user.user_id;
  seed.adminEmail = login.data.user.email;

  // ---------------- Org + Employee ----------------
  const branches0 = await api('/api/v1/org/branches');
  let branch = findItem(branches0.json?.data?.items, (b) => b.code === 'QA-S22-BR');
  if (!branch) {
    const created = await api('/api/v1/org/branches', { method: 'POST', body: { code: 'QA-S22-BR', name: 'Chi nhánh QA S22', phone: '0900000000', address: 'Hà Nội', is_default: false, status: 'ACTIVE' } });
    branch = created.json?.data;
    check('B-01', 'Create org branch via POST /api/v1/org/branches', created.status === 200 || created.status === 201, { status: created.status, code: created.json?.code, id: branch?.id });
  } else {
    check('B-01', 'Org branch QA-S22-BR reusable', true, { id: branch.id });
  }
  seed.branchId = branch?.id;
  const depts0 = await api('/api/v1/org/departments');
  let dept = findItem(depts0.json?.data?.items, (d) => d.code === 'QA-S22-DEPT');
  if (!dept && seed.branchId) {
    const created = await api('/api/v1/org/departments', { method: 'POST', body: { branch_id: seed.branchId, code: 'QA-S22-DEPT', name: 'Phòng Nhân sự QA S22', status: 'ACTIVE' } });
    dept = created.json?.data;
    check('B-02', 'Create org department via POST /api/v1/org/departments', created.status === 200 || created.status === 201, { status: created.status, code: created.json?.code, id: dept?.id });
  } else if (dept) {
    check('B-02', 'Org department QA-S22-DEPT reusable', true, { id: dept.id });
  }
  seed.departmentId = dept?.id;

  const emps0 = await api('/api/v1/employee/employees?page=0&size=50');
  let emp = findItem(emps0.json?.data?.items, (e) => e.employee_code === 'S22EMP001');
  if (!emp) {
    const created = await api('/api/v1/employee/employees', { method: 'POST', body: { employee_code: 'S22EMP001', full_name: 'Nguyễn Văn QA S22', status: 'ACTIVE', employee_type: 'EMPLOYEE', work_email: 'qa-s22-emp@example.com', personal_email: 'qa-s22-emp@example.com', phone: '0911111111' } });
    emp = created.json?.data;
    check('B-03', 'Create employee via POST /api/v1/employee/employees', created.status === 200 || created.status === 201, { status: created.status, code: created.json?.code, id: emp?.id });
  } else {
    check('B-03', 'Employee S22EMP001 reusable', true, { id: emp.id });
  }
  seed.employeeId = emp?.id;
  if (seed.employeeId && seed.branchId && seed.departmentId) {
    const existingAssign = await api(`/api/v1/employee/employees/${seed.employeeId}/assignments`);
    let assign = (existingAssign.json?.data?.items || [])[0];
    if (!assign) {
      const created = await api(`/api/v1/employee/employees/${seed.employeeId}/assignments`, { method: 'POST', body: { branch_id: seed.branchId, department_id: seed.departmentId, job_title: 'Chuyên viên QA S22', is_primary: true, valid_from: '2026-01-01', status: 'ACTIVE' } });
      assign = created.json?.data;
      check('B-04', 'Create employee primary assignment with branch/department', created.status === 200 || created.status === 201, { status: created.status, code: created.json?.code, id: assign?.id, branch_id: assign?.branch_id, department_id: assign?.department_id });
    } else {
      check('B-04', 'Employee assignment reusable', true, { id: assign.id });
    }
    seed.assignmentId = assign?.id;
  }
  const empList = await api('/api/v1/employee/employees?page=0&size=50');
  check('B-05', 'GET /api/v1/employee/employees lists created employee', empList.status === 200 && (empList.json?.data?.items || []).some((e) => e.employee_code === 'S22EMP001'), { status: empList.status, code: empList.json?.code, count: empList.json?.data?.items?.length });
  const orgBranches = await api('/api/v1/org/branches');
  const orgDepartments = await api('/api/v1/org/departments');
  check('B-06', 'GET org branches/departments include seeded records', orgBranches.status === 200 && orgDepartments.status === 200
    && (orgBranches.json?.data?.items || []).some((b) => b.code === 'QA-S22-BR')
    && (orgDepartments.json?.data?.items || []).some((d) => d.code === 'QA-S22-DEPT'),
  { branches: orgBranches.json?.data?.items?.length, departments: orgDepartments.json?.data?.items?.length });

  // ---------------- Attendance kiosk ----------------
  const devices0 = await api('/api/v1/attendance/admin/devices?page=1&size=50');
  let device = findItem(devices0.json?.data?.items, (d) => d.device_code === 'KIOSK-S22-01');
  let deviceToken = null;
  if (!device) {
    const created = await api('/api/v1/attendance/admin/devices', { method: 'POST', body: { name: 'Kiosk QA S22', device_type: 'KIOSK', branch_id: seed.branchId, device_code: 'KIOSK-S22-01', pin: '246810' } });
    device = created.json?.data;
    deviceToken = device?.device_token || device?.public_token || null;
    check('B-07', 'Create attendance kiosk device via POST /api/v1/attendance/admin/devices', created.status === 200 || created.status === 201, { status: created.status, code: created.json?.code, id: device?.id, device_code: device?.device_code, has_token: Boolean(deviceToken) });
  } else {
    const rotated = await api(`/api/v1/attendance/admin/devices/${device.id}/rotate`, { method: 'POST', body: {} });
    deviceToken = rotated.json?.data?.device_token || rotated.json?.data?.public_token || null;
    check('B-07', 'Kiosk device reusable; token rotated for QA session', rotated.status === 200, { status: rotated.status, id: device.id, has_token: Boolean(deviceToken) });
  }
  seed.deviceId = device?.id;
  seed.deviceCode = device?.device_code || 'KIOSK-S22-01';
  seed.deviceToken = deviceToken;
  if (deviceToken) {
    const ks = await api('/api/v1/public/session/kiosk', { method: 'POST', auth: false, body: { tenant_slug: seed.tenantSlug, device_code: seed.deviceCode, device_token: deviceToken } });
    const kioskToken = ks.json?.data?.token;
    seed.kioskPublicToken = kioskToken;
    check('B-08', 'POST /api/v1/public/session/kiosk issues PUBLIC_SURFACE Bearer scope=device_code', ks.status === 200 && ks.json?.code === 'PUBLIC_SESSION_ISSUED'
      && Boolean(kioskToken) && ks.json?.data?.module_key === 'attendance' && ks.json?.data?.scope_ref === seed.deviceCode && ks.json?.data?.token_type === 'Bearer',
    { status: ks.status, code: ks.json?.code, module_key: ks.json?.data?.module_key, scope_ref: ks.json?.data?.scope_ref, expires_in_seconds: ks.json?.data?.expires_in_seconds });
    if (kioskToken) {
      const empRes = await api(`/api/v1/attendance/kiosks/${seed.deviceCode}/employees?token=${encodeURIComponent(deviceToken)}`, { auth: false, headers: { Authorization: `Bearer ${kioskToken}` } });
      const empCount = empRes.json?.data?.items?.length ?? null;
      check('B-09', 'Kiosk public employees endpoint accepts Bearer token + device token (200)', empRes.status === 200 && empRes.json?.code === 'KIOSK_EMPLOYEES_LIST_SUCCESS', { status: empRes.status, code: empRes.json?.code, items: empCount });
      const refCount = Number(psql(`select count(*) from plg_attendance_employee_refs where tenant_id='${seed.tenantId}'`));
      info('B-09-note', 'attendance employee_refs projection rows (baseline BUG-186 no sync job)', { employeeRefs: refCount, kioskItems: empCount });
      const wrongScope = await api('/api/v1/attendance/kiosks/OTHER-KIOSK-XYZ/employees?token=' + encodeURIComponent(deviceToken), { auth: false, headers: { Authorization: `Bearer ${kioskToken}` } });
      check('B-10', 'Kiosk token scope mismatch -> 403 PUBLIC_SURFACE_SCOPE_FORBIDDEN params.module=attendance', wrongScope.status === 403
        && wrongScope.json?.code === 'PUBLIC_SURFACE_SCOPE_FORBIDDEN' && wrongScope.json?.params?.module === 'attendance',
      { status: wrongScope.status, code: wrongScope.json?.code, params: wrongScope.json?.params });
      const badDeviceToken = await api(`/api/v1/attendance/kiosks/${seed.deviceCode}/employees?token=wrong-device-token`, { auth: false, headers: { Authorization: `Bearer ${kioskToken}` } });
      check('B-11', 'Kiosk wrong device token -> 401 KIOSK_DEVICE_TOKEN_INVALID', badDeviceToken.status === 401 && badDeviceToken.json?.code === 'KIOSK_DEVICE_TOKEN_INVALID', { status: badDeviceToken.status, code: badDeviceToken.json?.code });
    }
  }
  const attEmp = await api('/api/v1/attendance/admin/employees');
  const attShifts = await api('/api/v1/attendance/admin/shifts');
  const attSettings = await api('/api/v1/attendance/admin/settings');
  check('B-12', 'Attendance admin endpoints load (employees/shifts/settings)', attEmp.status === 200 && attShifts.status === 200 && attSettings.status === 200,
    { employees: { status: attEmp.status, count: attEmp.json?.data?.items?.length }, shifts: { status: attShifts.status, count: attShifts.json?.data?.items?.length }, settings: { status: attSettings.status } });

  // ---------------- Inventory ----------------
  const whList0 = await api('/api/v1/inventory/warehouses?q=QA-S22-WH&size=50');
  let wh = findItem(whList0.json?.data?.items, (w) => w.code === 'QA-S22-WH');
  if (!wh) {
    const created = await api('/api/v1/inventory/warehouses', { method: 'POST', body: { code: 'QA-S22-WH', name: 'Kho QA S22', branch_id: seed.branchId, warehouse_type: 'PHYSICAL', bin_mode: 'SIMPLE' } });
    wh = created.json?.data;
    check('C-01', 'Create inventory warehouse via POST /api/v1/inventory/warehouses', created.status === 200 || created.status === 201, { status: created.status, code: created.json?.code, id: wh?.id });
  } else {
    check('C-01', 'Warehouse QA-S22-WH reusable', true, { id: wh.id });
  }
  seed.warehouseId = wh?.id;
  let sku = findItem((await api('/api/v1/inventory/skus?q=QA-S22-SKU&size=50')).json?.data?.items, (s) => s.sku_code === 'QA-S22-SKU');
  if (!sku) {
    const uomId = randomUUID();
    const created = await api('/api/v1/inventory/skus', { method: 'POST', body: { sku_code: 'QA-S22-SKU', name: 'Sản phẩm QA S22', tracking_mode: 'NONE', min_qty: 0, base_uom_id: uomId, uoms: [{ uom_id: uomId, uom_code: 'CAI', conversion_factor: 1, is_base: true }] } });
    sku = created.json?.data;
    check('C-02', 'Create inventory SKU via POST /api/v1/inventory/skus', created.status === 200 || created.status === 201, { status: created.status, code: created.json?.code, id: sku?.id });
  } else {
    check('C-02', 'SKU QA-S22-SKU reusable', true, { id: sku.id });
  }
  seed.skuId = sku?.id;
  const whList = await api('/api/v1/inventory/warehouses?q=QA-S22-WH&size=50');
  const skuList = await api('/api/v1/inventory/skus?q=QA-S22-SKU&size=50');
  const stockList = await api('/api/v1/inventory/stock-balances?size=50');
  check('C-03', 'Inventory list endpoints return seeded warehouse/SKU (stock endpoint reachable)', whList.status === 200 && skuList.status === 200 && stockList.status === 200
    && (whList.json?.data?.items || []).some((w) => w.code === 'QA-S22-WH')
    && (skuList.json?.data?.items || []).some((s) => s.sku_code === 'QA-S22-SKU'),
  { warehouses: whList.json?.data?.items?.length, skus: skuList.json?.data?.items?.length, stockStatus: stockList.status });

  // ---------------- Catalog / Notification / Office ----------------
  let catType = findItem((await api('/api/v1/catalog/types?include_inactive=true')).json?.data?.items, (t) => t.code === 'QA_S22_TYPE');
  if (!catType) {
    const created = await api('/api/v1/catalog/types', { method: 'POST', body: { code: 'QA_S22_TYPE', name_key: 'QA_S22_TYPE_NAME', description_key: 'QA_S22_TYPE_DESC', hierarchy_mode: 'FLAT', allowed_relations: [], allowed_parent_types: [], max_depth: 1, min_parents: 0, allow_free_text: true, versioned: false, effective_dated: false, attributes_schema: {}, status: 'ACTIVE' } });
    catType = created.json?.data;
    check('D-01', 'Create catalog type via POST /api/v1/catalog/types', created.status === 200 || created.status === 201, { status: created.status, code: created.json?.code, id: catType?.id || catType?.code });
  } else {
    check('D-01', 'Catalog type QA_S22_TYPE reusable', true, { code: catType.code });
  }
  let catItem = findItem((await api('/api/v1/catalog/types/QA_S22_TYPE/items?status=ACTIVE&size=50')).json?.data?.items, (i) => i.code === 'QA-S22-ITEM-01');
  if (!catItem && catType) {
    const created = await api('/api/v1/catalog/types/QA_S22_TYPE/items', { method: 'POST', body: { code: 'QA-S22-ITEM-01', name: 'Bản ghi catalog QA S22', description: 'Kiểm thử monolith', attributes: {}, sort_order: 1, status: 'ACTIVE' } });
    catItem = created.json?.data;
    check('D-02', 'Create catalog item via POST /api/v1/catalog/types/{code}/items', created.status === 200 || created.status === 201, { status: created.status, code: created.json?.code, id: catItem?.id });
  } else if (catItem) {
    check('D-02', 'Catalog item QA-S22-ITEM-01 reusable', true, { id: catItem.id });
  }
  seed.catalogTypeCode = 'QA_S22_TYPE';
  seed.catalogItemCode = 'QA-S22-ITEM-01';

  const notifCreate = await api('/api/v1/in-app-notification/notifications', { method: 'POST', body: { recipient_id: seed.adminUserId, title: 'Thông báo QA S22', body: 'Kiểm thử thông báo in-process', level: 'INFO' } });
  check('D-03', 'Create in-app notification via POST /api/v1/in-app-notification/notifications', notifCreate.status === 200 || notifCreate.status === 201, { status: notifCreate.status, code: notifCreate.json?.code, id: notifCreate.json?.data?.id });
  const notifList = await api('/api/v1/in-app-notification/notifications');
  check('D-04', 'GET /api/v1/in-app-notification/notifications lists notification', notifList.status === 200 && (notifList.json?.data?.items || []).length >= 1, { status: notifList.status, count: notifList.json?.data?.items?.length });

  const officeCreate = await api('/api/v1/office/documents', { method: 'POST', body: { title: 'Tài liệu QA S22', original_filename: 'qa-s22.docx', file_extension: 'docx', doc_type: 'WORD', mime_type: 'application/vnd.openxmlformats-officedocument.wordprocessingml.document', size_bytes: 12 } });
  check('D-05', 'Create office document metadata via POST /api/v1/office/documents', officeCreate.status === 200 || officeCreate.status === 201, { status: officeCreate.status, code: officeCreate.json?.code, id: officeCreate.json?.data?.id });
  const officeList = await api('/api/v1/office/documents?page=0&size=20');
  check('D-06', 'GET /api/v1/office/documents reachable', officeList.status === 200, { status: officeList.status, code: officeList.json?.code });
  if (officeCreate.json?.data?.id) seed.officeDocId = officeCreate.json.data.id;

  // ---------------- Form (published + draft) ----------------
  const forms0 = await api('/api/v1/form/forms');
  let form = findItem(forms0.json?.data?.items, (f) => f.slug === 'qa-s22-form');
  if (!form) {
    const created = await api('/api/v1/form/forms', { method: 'POST', body: {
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
  } else {
    check('E-01', 'Form qa-s22-form reusable', true, { id: form.id });
  }
  seed.formId = form?.id;
  seed.formSlug = 'qa-s22-form';
  if (seed.formId && form?.publish_status !== 'PUBLISHED') {
    const published = await api(`/api/v1/form/forms/${seed.formId}/publish`, { method: 'POST' });
    check('E-02', 'Publish form via POST /api/v1/form/forms/{id}/publish', published.status === 200 && published.json?.data?.publish_status === 'PUBLISHED', { status: published.status, code: published.json?.code, publish_status: published.json?.data?.publish_status });
  } else if (form?.publish_status === 'PUBLISHED') {
    check('E-02', 'Form already PUBLISHED', true, { publish_status: form.publish_status });
  }

  // Draft-only form for BUG-705 public error i18n verification
  const draftSlug = `qa-s22-draft-${Date.now().toString(36)}`;
  const draftCreate = await api('/api/v1/form/forms', { method: 'POST', body: {
    slug: draftSlug,
    title: 'Biểu mẫu QA S22 nháp',
    description: 'Form nháp kiểm thử BUG-705',
    document: { layout: { mode: 'SECTION', columns: 1 }, items: [{ type: 'SHORT_TEXT', ref: 'full_name', label: 'Họ và tên', required: true }] },
  } });
  seed.draftFormId = draftCreate.json?.data?.id;
  seed.draftFormSlug = draftSlug;
  check('E-02b', 'Create draft-only form (DRAFT) for public error i18n', draftCreate.status === 200 && draftCreate.json?.data?.publish_status === 'DRAFT', { status: draftCreate.status, id: seed.draftFormId, slug: draftSlug, publish_status: draftCreate.json?.data?.publish_status });

  const publicHtmlRes = await fetch(`${BACKEND}/public/forms/${seed.tenantSlug}/${seed.formSlug}`);
  const publicHtml = await publicHtmlRes.text();
  check('E-03', 'Backend public form HTML bootstrap 200 references static /modules/form/main.js + /api/v1/public/session/form, no plugin_token/runtime', publicHtmlRes.status === 200
    && publicHtml.includes('/modules/form/main.js') && publicHtml.includes('/api/v1/public/session/form')
    && !publicHtml.includes('plugin_token') && !publicHtml.includes('/api/v1/plugins/runtime'),
  { status: publicHtmlRes.status, length: publicHtml.length, via: 'backend direct :8088' });
  const spaPublicRes = await fetch(`${ORIGIN}/public/forms/${seed.tenantSlug}/${seed.formSlug}`);
  const spaPublicHtml = await spaPublicRes.text();
  check('E-03b', 'Web same-origin /public/forms/<tenant>/<slug> 200 serves SPA shell (Angular PublicFormPageComponent uses /api/v1/public/session/form + /modules/form/main.js)', spaPublicRes.status === 200 && spaPublicHtml.includes('<app-root') && !spaPublicHtml.includes('plugin_token'), { status: spaPublicRes.status, length: spaPublicHtml.length, via: 'web proxy :8080' });
  const formSession = await api('/api/v1/public/session/form', { method: 'POST', auth: false, body: { tenant_slug: seed.tenantSlug, form_slug: seed.formSlug } });
  seed.formPublicToken = formSession.json?.data?.token;
  check('E-04', 'POST /api/v1/public/session/form issues PUBLIC_SURFACE Bearer scope=form slug', formSession.status === 200 && formSession.json?.code === 'PUBLIC_SESSION_ISSUED'
    && Boolean(seed.formPublicToken) && formSession.json?.data?.module_key === 'form' && formSession.json?.data?.scope_ref === seed.formSlug,
  { status: formSession.status, code: formSession.json?.code, module_key: formSession.json?.data?.module_key, scope_ref: formSession.json?.data?.scope_ref });
  if (seed.formPublicToken) {
    const view = await api(`/api/v1/form/public/forms/${seed.formSlug}`, { auth: false, headers: { Authorization: `Bearer ${seed.formPublicToken}` } });
    check('E-05', 'GET public form view with Bearer token returns published document', view.status === 200 && view.json?.data?.slug === seed.formSlug && Array.isArray(view.json?.data?.document?.items), { status: view.status, code: view.json?.code, items: view.json?.data?.document?.items?.length });
    const wrongScope = await api('/api/v1/form/public/forms/not-this-form', { auth: false, headers: { Authorization: `Bearer ${seed.formPublicToken}` } });
    check('E-06', 'Form public token scope mismatch -> 403 PUBLIC_SURFACE_SCOPE_FORBIDDEN', wrongScope.status === 403 && wrongScope.json?.code === 'PUBLIC_SURFACE_SCOPE_FORBIDDEN', { status: wrongScope.status, code: wrongScope.json?.code });
  }

  // ---------------- Workflow definition + trigger ----------------
  const defs0 = await api('/api/v1/workflow/definitions');
  let wfDef = findItem(defs0.json?.data?.items, (d) => d.key === 'qa-s22-form-flow');
  if (!wfDef) {
    const created = await api('/api/v1/workflow/definitions', { method: 'POST', body: { key: 'qa-s22-form-flow', document: { nodes: [
      { id: 'start', type: 'START', next: 'end' },
      { id: 'end', type: 'END', outcome: 'APPROVED' },
    ] } } });
    wfDef = created.json?.data;
    check('F-01', 'Create workflow definition via POST /api/v1/workflow/definitions', created.status === 200 || created.status === 201, { status: created.status, code: created.json?.code, id: wfDef?.id, key: wfDef?.key });
  } else {
    check('F-01', 'Workflow definition qa-s22-form-flow reusable', true, { id: wfDef.id });
  }
  seed.workflowDefId = wfDef?.id;
  if (seed.workflowDefId && wfDef?.status !== 'PUBLISHED') {
    const published = await api(`/api/v1/workflow/definitions/${seed.workflowDefId}/publish`, { method: 'POST' });
    check('F-02', 'Publish workflow definition', published.status === 200 && published.json?.data?.status === 'PUBLISHED', { status: published.status, code: published.json?.code, statusField: published.json?.data?.status });
  } else if (wfDef?.status === 'PUBLISHED') {
    check('F-02', 'Workflow definition already PUBLISHED', true, { status: wfDef.status });
  }
  if (seed.workflowDefId) {
    const triggers = await api('/api/v1/workflow/triggers');
    let trig = findItem(triggers.json?.data?.items, (t) => t.definition_id === seed.workflowDefId && t.event_type === 'form.response.submitted');
    if (!trig) {
      const created = await api('/api/v1/workflow/triggers', { method: 'POST', body: { definition_id: seed.workflowDefId, source_plugin: 'form', entity: 'FormResponse', event_type: 'form.response.submitted' } });
      trig = created.json?.data;
      check('F-03', 'Create workflow trigger form.response.submitted -> definition', created.status === 200 || created.status === 201, { status: created.status, code: created.json?.code, id: trig?.id });
    } else {
      check('F-03', 'Workflow trigger reusable', true, { id: trig.id });
    }
    seed.workflowTriggerId = trig?.id;
  }

  // ---------------- Document template ----------------
  const tplList = await api('/api/v1/doctpl/templates?page=0&size=20&q=QA_S22_TEMPLATE');
  let tplDetail = null;
  let tpl = findItem(tplList.json?.data?.items, (t) => (t.templateCode || t.template_code) === 'QA_S22_TEMPLATE');
  if (!tpl) {
    const created = await api('/api/v1/doctpl/templates', { method: 'POST', body: { templateCode: 'QA_S22_TEMPLATE', name: 'Mẫu QA S22', moduleCode: 'custom', entityType: 'custom_record', scopeLevel: 'TENANT', lang: 'vi', designerMode: 'VISUAL_PRINT', paperPreset: 'A4' } });
    tplDetail = created.json?.data;
    tpl = tplDetail?.summary;
    check('G-01', 'Create document template via POST /api/v1/doctpl/templates', created.status === 200 || created.status === 201, { status: created.status, code: created.json?.code, id: tpl?.templateId || tpl?.template_id || tpl?.id });
  } else {
    check('G-01', 'Template QA_S22_TEMPLATE reusable', true, { code: tpl.templateCode || tpl.template_code });
  }
  const templateId = tpl?.templateId || tpl?.template_id || tpl?.id;
  seed.templateId = templateId;
  let relaxedSodForQa = false;
  if (templateId) {
    const detail = await api(`/api/v1/doctpl/templates/${templateId}`);
    const versions = detail.json?.data?.versions || [];
    let versionStatus = versions[0]?.versionStatus || versions[0]?.version_status || null;
    seed.templateVersionId = versions[0]?.versionId || versions[0]?.version_id || null;
    check('G-02', 'Template detail has initial version', detail.status === 200 && versions.length >= 1, { status: detail.status, versions: versions.length, version_id: seed.templateVersionId, version_status: versionStatus });
    const policyNow = await api('/api/v1/doctpl/settings/policy');
    if (policyNow.json?.data?.sodMode === 'RELAXED_SINGLE_APPROVER') relaxedSodForQa = true;
    if (seed.templateVersionId && versionStatus !== 'PUBLISHED') {
      if (policyNow.json?.data?.sodMode !== 'RELAXED_SINGLE_APPROVER') {
        const upd = await api('/api/v1/doctpl/settings/policy/sod', { method: 'PUT', body: { sodMode: 'RELAXED_SINGLE_APPROVER', reason: 'QA S22 single approver template publish', maskPublicVerify: false } });
        relaxedSodForQa = upd.status === 200;
        check('G-02a', 'Relax doctpl SoD policy for single-admin QA approval', upd.status === 200 && upd.json?.data?.sodMode === 'RELAXED_SINGLE_APPROVER', { status: upd.status, code: upd.json?.code, sodMode: upd.json?.data?.sodMode });
      }
      const submitted = await api(`/api/v1/doctpl/templates/${templateId}/versions/${seed.templateVersionId}/submit`, { method: 'POST', body: { comment: 'QA S22 submit' } });
      check('G-02b', 'Submit template version for approval', submitted.status === 200, { status: submitted.status, code: submitted.json?.code });
      const decided = await api(`/api/v1/doctpl/approvals/template-version/${seed.templateVersionId}/decide`, { method: 'POST', body: { decision: 'APPROVE', comment: 'QA S22 approve' } });
      check('G-02c', 'Approve template version (PUBLISHED)', decided.status === 200 && decided.json?.data?.action === 'APPROVE', { status: decided.status, code: decided.json?.code, action: decided.json?.data?.action });
      const detail2 = await api(`/api/v1/doctpl/templates/${templateId}`);
      versionStatus = detail2.json?.data?.versions?.[0]?.versionStatus || detail2.json?.data?.versions?.[0]?.version_status || null;
      check('G-02d', 'Template version persists as PUBLISHED', versionStatus === 'PUBLISHED', { versionStatus });
    }
    const recordId = seed.doctplRecordId || randomUUID();
    seed.doctplRecordId = recordId;
    const rendered = await api('/api/v1/doctpl/outputs/render', { method: 'POST', body: { entityType: 'custom_record', recordId, templateId, lang: 'vi', format: 'HTML', actionMode: 'EXPORT', runtimeParams: {}, idempotencyKey: 'qa-s22-render-export-1' } });
    const out = rendered.json?.data;
    seed.outputSnapshotId = out?.snapshotId || out?.snapshot_id;
    seed.signedDownloadUrl = out?.signedDownloadUrl || out?.signed_download_url;
    check('G-03', 'Render document-template output snapshot via POST /api/v1/doctpl/outputs/render', (rendered.status === 200 || rendered.status === 201) && Boolean(seed.outputSnapshotId) && Boolean(seed.signedDownloadUrl), { status: rendered.status, code: rendered.json?.code, snapshot_id: seed.outputSnapshotId, format: out?.outputFormat || out?.output_format, sha256: (out?.sha256Hash || out?.sha256_hash || '').slice(0, 12) });
  }
  if (seed.signedDownloadUrl) {
    const tokenVal = readFileSync(join(ROOT, '.tmp/qa-s22-r3-token.txt'), 'utf8').trim();
    const url = `${ORIGIN}${seed.signedDownloadUrl.startsWith('/') ? '' : '/'}${seed.signedDownloadUrl}`;
    const dl = await fetch(url, { headers: { Authorization: `Bearer ${tokenVal}` } });
    const buf = Buffer.from(await dl.arrayBuffer());
    check('G-04', 'Signed document download valid token -> 200 bytes + no-store/nosniff', dl.status === 200 && buf.length > 0
      && (dl.headers.get('cache-control') || '').includes('no-store') && (dl.headers.get('x-content-type-options') || '') === 'nosniff',
    { status: dl.status, bytes: buf.length, cacheControl: dl.headers.get('cache-control'), nosniff: dl.headers.get('x-content-type-options') });
  }
  if (relaxedSodForQa) {
    const restored = await api('/api/v1/doctpl/settings/policy/sod', { method: 'PUT', body: { sodMode: 'ENFORCED', reason: 'Restore QA default after template approval', maskPublicVerify: false } });
    check('G-04b', 'Restore doctpl SoD policy to ENFORCED after QA approval', restored.status === 200 && restored.json?.data?.sodMode === 'ENFORCED', { status: restored.status, sodMode: restored.json?.data?.sodMode });
  }
  const verifyBad = await api('/api/v1/public/document-verify/dtv1.invalid.signature', { auth: false });
  check('G-05', 'Public document-verify invalid token -> 404 DOCTPL_QR_TOKEN_INVALID (endpoint wired)', verifyBad.status === 404 && verifyBad.json?.code === 'DOCTPL_QR_TOKEN_INVALID', { status: verifyBad.status, code: verifyBad.json?.code });
  info('G-06', 'Valid dtv1 QR verify token is not exposed by output API or rendered HTML; valid-token path covered by W10 PublicSurfaceGapIntegrationTest (seeded token)', { accessibleViaProductApi: false });

  saveState(state);
  const summary = summarize();
  writeFileSync(join(ROOT, '.tmp/s22-retest3-seed-results.json'), JSON.stringify({ steps, summary }, null, 2));
  log(`SUMMARY ${JSON.stringify(summary)}`);
  process.exit(summary.fail === 0 ? 0 : 1);
}

main().catch((e) => {
  log(`FATAL ${String((e && e.stack) || e)}`);
  try {
    writeFileSync(join(ROOT, '.tmp/s22-retest3-seed-results.json'), JSON.stringify({ steps, fatal: String((e && e.stack) || e), summary: summarize() }, null, 2));
  } catch { /* ignore */ }
  process.exit(1);
});
