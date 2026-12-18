#!/usr/bin/env node
/**
 * Sprint 22 QA retest (TR-S22-001 1.1) — API/DB verification for BUG-689..698
 * fixes, module surface, and form -> outbox -> workflow instance E2E.
 * Read-only SQL cross-checks (SELECT only). No product code edits, no secrets
 * printed or written to docs.
 */
import { execFileSync } from 'node:child_process';
import { randomUUID } from 'node:crypto';
import { existsSync, mkdirSync, readFileSync, writeFileSync, appendFileSync } from 'node:fs';
import { join } from 'node:path';

const ROOT = 'D:/Projects/open-erp';
const API = 'http://localhost:8080';
const BACKEND = 'http://localhost:8088';
const EVID = join(ROOT, 'docs/sprints/sprint_22_modular_monolith/08_testing/evidence/s22-qa-2026-12-18-r3');
if (!existsSync(EVID)) mkdirSync(EVID, { recursive: true });
const LOG = join(EVID, 'qa-s22-retest3-api.log');
writeFileSync(LOG, '');

const token = readFileSync(join(ROOT, '.tmp/qa-s22-r3-token.txt'), 'utf8').trim();
const state = JSON.parse(readFileSync(join(ROOT, '.tmp/qa-s22-r3-state.json'), 'utf8'));
const seed = state.seed || state;
const tenantId = seed.tenantId;

const steps = [];
function log(line) {
  console.log(line);
  appendFileSync(LOG, line + '\n');
}
function check(id, desc, cond, detail) {
  const entry = { id, desc, result: cond ? 'Pass' : 'Fail', detail: detail === undefined ? null : detail };
  steps.push(entry);
  log(`${cond ? 'PASS' : 'FAIL'} ${id} ${desc}${detail !== undefined ? ' :: ' + JSON.stringify(detail) : ''}`);
  return cond;
}
function info(id, desc, detail) {
  const entry = { id, desc, result: 'Info', detail: detail === undefined ? null : detail };
  steps.push(entry);
  log(`INFO ${id} ${desc}${detail !== undefined ? ' :: ' + JSON.stringify(detail) : ''}`);
  return true;
}
function psql(sql) {
  return execFileSync('docker', ['exec', 'openerp-postgres-primary', 'psql', '-U', 'openerp', '-d', 'openerp', '-Atc', sql], { encoding: 'utf8' }).trim();
}
async function api(path, { method = 'GET', body, auth = true, headers = {}, raw = false } = {}) {
  const h = { ...headers };
  if (auth) h.Authorization = `Bearer ${token}`;
  if (body !== undefined) h['Content-Type'] = 'application/json';
  const res = await fetch(`${API}${path}`, { method, headers: h, body: body === undefined ? undefined : JSON.stringify(body) });
  const text = await res.text();
  let json = null;
  try { json = text ? JSON.parse(text) : null; } catch { /* non json */ }
  return { status: res.status, json, text };
}
const sleep = (ms) => new Promise((r) => setTimeout(r, ms));

async function main() {
  // ===================== 1. Surface / manifest =====================
  const healthRaw = await fetch(`${BACKEND}/q/health/ready`);
  const healthJson = await healthRaw.json().catch(() => null);
  const health = { status: healthRaw.status, json: healthJson };
  check('S-01', 'GET backend /q/health/ready 200 status UP', health.status === 200 && health.json?.status === 'UP', { status: health.status, health: health.json?.status });
  const noAuth = await api('/api/v1/modules', { auth: false });
  check('S-02', 'GET /api/v1/modules no auth -> 401 UNAUTHORIZED', noAuth.status === 401 && noAuth.json?.code === 'UNAUTHORIZED', { status: noAuth.status, code: noAuth.json?.code });
  const modules = await api('/api/v1/modules');
  check('S-03', 'GET /api/v1/modules -> 200, 10 ACTIVE modules', modules.status === 200 && modules.json?.data?.items?.length === 10
    && modules.json.data.items.every((m) => m.status === 'ACTIVE' && m.enabled === true),
    { status: modules.status, count: modules.json?.data?.items?.length });
  const manifest = await api('/api/v1/modules/ui-manifest');
  const screens = manifest.json?.data?.screens || [];
  const orgScreen = screens.find((s) => (s.module_key || s.moduleKey) === 'org-structure');
  const officeScreen = screens.find((s) => (s.module_key || s.moduleKey) === 'office-webapp');
  const entries = screens.map((s) => s.entry);
  check('S-04', 'ui-manifest contract 1.0, static entries without token, canonical routes org-structure/office-webapp (BUG-699)', manifest.status === 200
    && manifest.json?.data?.contract_version === '1.0'
    && entries.every((e) => /^\/modules\/[a-z-]+\/main\.js(\?isolation=shadow)?$/.test(e))
    && orgScreen?.route === '/apps/org-structure' && officeScreen?.route === '/apps/office-webapp'
    && !screens.some((s) => s.route === '/apps/organization' || s.route === '/apps/office'),
    { status: manifest.status, contract: manifest.json?.data?.contract_version, orgRoute: orgScreen?.route, officeRoute: officeScreen?.route, totalScreens: screens.length });
  const legacyResults = [];
  for (const p of ['/api/v1/plugins/runtime/inventory/api/v1/inventory/warehouses', '/api/v1/plugins/ui-manifest', '/api/v1/plugins/session-token', '/api/v1/plugins/public-session']) {
    const r = await api(p, { auth: false });
    legacyResults.push({ path: p, status: r.status, code: r.json?.code || null });
  }
  check('S-05', 'Legacy plugin runtime/endpoints retired (404/401/405, no 200)', legacyResults.every((r) => [401, 404, 405].includes(r.status)), legacyResults);
  const platform = await api('/api/v1/platform/modules');
  check('S-06', 'Tenant token on /api/v1/platform/modules -> 403 PLATFORM_ACCESS_DENIED', platform.status === 403 && platform.json?.code === 'PLATFORM_ACCESS_DENIED', { status: platform.status, code: platform.json?.code });

  // ===================== 1b. BUG-705 served form dictionary keys =====================
  const FORM_REQUIRED_KEYS = ['FORM_NOT_PUBLISHED', 'FORM_NOT_FOUND', 'PLUGIN_FORM_RESPONSE_ENTITY_EVENT', 'PLUGIN_FORM_ENTITY_WRITE_STATUS_PENDING', 'PLUGIN_FORM_ENTITY_WRITE_STATUS_OK', 'PLUGIN_FORM_ENTITY_WRITE_STATUS_FAILED', 'PLUGIN_FORM_ENTITY_WRITE_STATUS_SKIPPED', 'PLUGIN_FORM_ENTITY_WRITE_STATUS_UNKNOWN', 'PLUGIN_FORM_ENTITY_WRITE_STATUS_PENDING_HINT', 'PLUGIN_FORM_ENTITY_WRITE_STATUS_OK_HINT', 'PLUGIN_FORM_ENTITY_WRITE_STATUS_FAILED_HINT', 'PLUGIN_FORM_ENTITY_WRITE_STATUS_SKIPPED_HINT', 'PLUGIN_FORM_ENTITY_WRITE_STATUS_UNKNOWN_HINT'];
  for (const locale of ['vi', 'en']) {
    const res = await fetch(`${API}/modules/form/i18n/${locale}.json`);
    const text = await res.text();
    let dict = null; let parseOk = false;
    try { dict = JSON.parse(text); parseOk = true; } catch { /* invalid */ }
    const missing = parseOk ? FORM_REQUIRED_KEYS.filter((k) => typeof dict[k] !== 'string' || dict[k].trim() === '') : FORM_REQUIRED_KEYS;
    const srcDict = JSON.parse(readFileSync(join(ROOT, 'plugins/form/web/src/i18n', `${locale}.json`), 'utf8'));
    const srcMissing = parseOk ? Object.keys(srcDict).filter((k) => typeof dict[k] !== 'string') : Object.keys(srcDict);
    check(`B705-dict-${locale}`, `/modules/form/i18n/${locale}.json 200 valid JSON, 13 required keys present, matches source (BUG-705)`,
      res.status === 200 && parseOk && missing.length === 0 && srcMissing.length === 0,
      { status: res.status, bytes: text.length, keys: parseOk ? Object.keys(dict).length : null, missingRequired: missing, missingVsSource: srcMissing.length, skippedValue: parseOk ? dict.PLUGIN_FORM_ENTITY_WRITE_STATUS_SKIPPED : null });
    const hostRes = await fetch(`${API}/i18n/${locale}.json`);
    const hostText = await hostRes.text();
    let hostDict = null; let hostParse = false;
    try { hostDict = JSON.parse(hostText); hostParse = true; } catch { /* invalid */ }
    const hostMissing = hostParse ? FORM_REQUIRED_KEYS.filter((k) => typeof hostDict[k] !== 'string' || hostDict[k].trim() === '') : FORM_REQUIRED_KEYS;
    check(`B705-host-${locale}`, `/i18n/${locale}.json 200 valid JSON with 13 required keys (BUG-705)`,
      hostRes.status === 200 && hostParse && hostMissing.length === 0,
      { status: hostRes.status, bytes: hostText.length, keys: hostParse ? Object.keys(hostDict).length : null, missingRequired: hostMissing });
  }

  // ===================== 2. BUG-690 form publish =====================
  const mainForm = await api(`/api/v1/form/forms/${seed.formId}`);
  check('B690-1', 'Main form GET -> 200 publish_status PUBLISHED', mainForm.status === 200 && mainForm.json?.data?.publish_status === 'PUBLISHED', { status: mainForm.status, publish_status: mainForm.json?.data?.publish_status });
  const formList = await api('/api/v1/form/forms');
  const listedForm = (formList.json?.data?.items || []).find((f) => f.id === seed.formId);
  check('B690-2', 'Form list contains qa-s22-form with PUBLISHED', formList.status === 200 && listedForm?.publish_status === 'PUBLISHED', { status: formList.status, total: formList.json?.data?.total_items ?? formList.json?.data?.items?.length, publish_status: listedForm?.publish_status });
  const formDb = psql(`select publish_status from plg_form_definitions where id='${seed.formId}'`);
  check('B690-3', 'DB plg_form_definitions.publish_status = PUBLISHED', formDb === 'PUBLISHED', { db: formDb });

  const htmlRes = await fetch(`${BACKEND}/public/forms/${seed.tenantSlug}/${seed.formSlug}`);
  const html = await htmlRes.text();
  check('B690-4', 'Backend public form HTML bootstrap 200 refs /modules/form/main.js + /api/v1/public/session/form, no plugin_token/runtime', htmlRes.status === 200
    && html.includes('/modules/form/main.js') && html.includes('/api/v1/public/session/form')
    && !html.includes('plugin_token') && !html.includes('/api/v1/plugins/runtime'), { status: htmlRes.status, length: html.length, via: 'backend direct :8088' });
  const session = await api('/api/v1/public/session/form', { method: 'POST', auth: false, body: { tenant_slug: seed.tenantSlug, form_slug: seed.formSlug } });
  const publicToken = session.json?.data?.token;
  check('B690-5', 'POST public session form -> 200 PUBLIC_SESSION_ISSUED scope form/slug TTL 900', session.status === 200 && session.json?.code === 'PUBLIC_SESSION_ISSUED'
    && Boolean(publicToken) && session.json?.data?.module_key === 'form' && session.json?.data?.scope_ref === seed.formSlug && session.json?.data?.expires_in_seconds === 900,
    { status: session.status, code: session.json?.code, module_key: session.json?.data?.module_key, scope_ref: session.json?.data?.scope_ref, expires_in_seconds: session.json?.data?.expires_in_seconds });
  const view = await api(`/api/v1/form/public/forms/${seed.formSlug}`, { auth: false, headers: { Authorization: `Bearer ${publicToken}` } });
  check('B690-6', 'GET public form view with Bearer token -> 200 FORM_PUBLIC_VIEW_SUCCESS with document', view.status === 200 && view.json?.code === 'FORM_PUBLIC_VIEW_SUCCESS'
    && view.json?.data?.slug === seed.formSlug && Array.isArray(view.json?.data?.document?.items) && view.json.data.document.items.length === 3,
    { status: view.status, code: view.json?.code, items: view.json?.data?.document?.items?.length });
  const wrongScope = await api('/api/v1/form/public/forms/not-this-form', { auth: false, headers: { Authorization: `Bearer ${publicToken}` } });
  check('B690-7', 'Public token scope mismatch -> 403 PUBLIC_SURFACE_SCOPE_FORBIDDEN params.module=form', wrongScope.status === 403 && wrongScope.json?.code === 'PUBLIC_SURFACE_SCOPE_FORBIDDEN'
    && wrongScope.json?.params?.module === 'form', { status: wrongScope.status, code: wrongScope.json?.code, params: wrongScope.json?.params });

  // temp form publish lifecycle: DRAFT -> PUBLISHED -> CLOSED -> republish 409
  const tempSlug = `qa-s22-pub-${Date.now().toString(36)}`;
  const doc = { layout: { mode: 'SECTION', columns: 1 }, items: [{ type: 'SHORT_TEXT', ref: 'full_name', label: 'Họ và tên', required: true }] };
  const tempCreate = await api('/api/v1/form/forms', { method: 'POST', body: { slug: tempSlug, title: 'Form QA publish retest', description: 'temp', document: doc } });
  const tempId = tempCreate.json?.data?.id;
  check('B690-8', 'Create temp form -> DRAFT', tempCreate.status === 200 && tempCreate.json?.data?.publish_status === 'DRAFT', { status: tempCreate.status, id: tempId, code: tempCreate.json?.code });
  const tempPub = await api(`/api/v1/form/forms/${tempId}/publish`, { method: 'POST' });
  const tempDbPub = psql(`select publish_status from plg_form_definitions where id='${tempId}'`);
  check('B690-9', 'Publish temp form -> 200 FORM_PUBLISHED + GET/DB PUBLISHED', tempPub.status === 200 && tempPub.json?.code === 'FORM_PUBLISHED'
    && tempPub.json?.data?.publish_status === 'PUBLISHED' && tempDbPub === 'PUBLISHED', { status: tempPub.status, code: tempPub.json?.code, publish_status: tempPub.json?.data?.publish_status, db: tempDbPub });
  const tempClose = await api(`/api/v1/form/forms/${tempId}/close`, { method: 'POST' });
  check('B690-10', 'Close temp form -> 200 CLOSED in response/DB', tempClose.status === 200 && tempClose.json?.data?.publish_status === 'CLOSED'
    && psql(`select publish_status from plg_form_definitions where id='${tempId}'`) === 'CLOSED', { status: tempClose.status, code: tempClose.json?.code, publish_status: tempClose.json?.data?.publish_status });
  const tempRepub = await api(`/api/v1/form/forms/${tempId}/publish`, { method: 'POST' });
  check('B690-11', 'Publish CLOSED form rejected -> 409 FORM_DOCUMENT_INVALID, DB stays CLOSED', tempRepub.status === 409 && tempRepub.json?.code === 'FORM_DOCUMENT_INVALID'
    && psql(`select publish_status from plg_form_definitions where id='${tempId}'`) === 'CLOSED', { status: tempRepub.status, code: tempRepub.json?.code });
  const missingPub = await api(`/api/v1/form/forms/${randomUUID()}/publish`, { method: 'POST' });
  check('B690-12', 'Publish nonexistent form -> 404 FORM_NOT_FOUND', missingPub.status === 404 && missingPub.json?.code === 'FORM_NOT_FOUND', { status: missingPub.status, code: missingPub.json?.code });

  // draft-only form for public view error path
  const draftSlug = `qa-s22-draft-${Date.now().toString(36)}`;
  const draftCreate = await api('/api/v1/form/forms', { method: 'POST', body: { slug: draftSlug, title: 'Form QA draft only', description: 'draft', document: doc } });
  check('B690-13', 'Create draft-only form (not published)', draftCreate.status === 200 && draftCreate.json?.data?.publish_status === 'DRAFT', { status: draftCreate.status, slug: draftSlug, id: draftCreate.json?.data?.id });
  const draftSession = await api('/api/v1/public/session/form', { method: 'POST', auth: false, body: { tenant_slug: seed.tenantSlug, form_slug: draftSlug } });
  const draftView = await api(`/api/v1/form/public/forms/${draftSlug}`, { auth: false, headers: { Authorization: `Bearer ${draftSession.json?.data?.token}` } });
  check('B690-14', 'Draft-only form public view -> 404 FORM_NOT_PUBLISHED', draftView.status === 404 && draftView.json?.code === 'FORM_NOT_PUBLISHED', { status: draftView.status, code: draftView.json?.code, sessionStatus: draftSession.status });
  seed.draftFormSlug = draftSlug;
  seed.publishedTempFormSlug = tempSlug;

  // ===================== 3. BUG-691 workflow publish =====================
  const wfDef = await api(`/api/v1/workflow/definitions/${seed.workflowDefId}`);
  const wfStatus = wfDef.json?.data?.status;
  const wfPublishedAt = wfDef.json?.data?.published_at ?? wfDef.json?.data?.publishedAt ?? null;
  check('B691-1', 'Workflow definition GET -> PUBLISHED + published_at', wfDef.status === 200 && wfStatus === 'PUBLISHED' && Boolean(wfPublishedAt), { status: wfDef.status, statusField: wfStatus, published_at: wfPublishedAt });
  const wfDb = psql(`select status||'|'||(published_at is not null) from plg_workflow_definitions where id='${seed.workflowDefId}'`);
  check('B691-2', 'DB plg_workflow_definitions status PUBLISHED + published_at not null', wfDb === 'PUBLISHED|true', { db: wfDb });
  const wfRepub = await api(`/api/v1/workflow/definitions/${seed.workflowDefId}/publish`, { method: 'POST' });
  check('B691-3', 'Publish again rejected -> 409 WORKFLOW_DEFINITION_INVALID, DB stays PUBLISHED', wfRepub.status === 409 && wfRepub.json?.code === 'WORKFLOW_DEFINITION_INVALID'
    && psql(`select status from plg_workflow_definitions where id='${seed.workflowDefId}'`) === 'PUBLISHED', { status: wfRepub.status, code: wfRepub.json?.code });
  const trigDb = psql(`select id||'|'||source_plugin||'|'||entity||'|'||enabled from plg_workflow_triggers where definition_id='${seed.workflowDefId}' and event_type='form.response.submitted'`);
  const trigParts = trigDb.split('|');
  check('B691-4', 'Trigger form.response.submitted exists in DB for definition (enabled)', trigDb.length > 0 && trigParts[1] === 'form' && trigParts[2] === 'FormResponse' && (trigParts[3] === 'true' || trigParts[3] === 't'),
    { db: trigDb });
  // BUG-704: workflow triggers list must be valid JSON with business fields only.
  const trigListRes = await fetch(`${API}/api/v1/workflow/triggers`, { headers: { Authorization: `Bearer ${token}` } });
  const trigListText = await trigListRes.text();
  let trigListJson = null; let trigListJsonOk = false;
  try { trigListJson = JSON.parse(trigListText); trigListJsonOk = true; } catch { /* corrupt */ }
  const trigItems = trigListJson?.data?.items || [];
  const trigItemKeys = trigItems[0] ? Object.keys(trigItems[0]) : [];
  const trigLeaks = /\$\$_hibernate_|hibernate_entity_entry_holder|hibernate_previous_managed_entity|INTERNAL_SERVER_ERROR/.test(trigListText);
  const trigBusinessOk = trigItems.length >= 1 && trigItems.every((t) => typeof t.id === 'string' && typeof t.definition_id === 'string' && typeof t.event_type === 'string' && typeof t.source_plugin === 'string' && t.entity === 'FormResponse' && t.event_type === 'form.response.submitted' && 'enabled' in t && 'created_at' in t);
  check('B704-1', 'GET /api/v1/workflow/triggers -> 200 valid JSON envelope, business fields only, no Hibernate/internal leak (BUG-704)',
    trigListRes.status === 200 && trigListJsonOk && trigListJson?.success === true && Boolean(trigListJson?.code) && trigBusinessOk && !trigLeaks,
    { status: trigListRes.status, bytes: trigListText.length, jsonParseOk: trigListJsonOk, code: trigListJson?.code, items: trigItems.length, itemKeys: trigItemKeys, leaksHibernateOrInternal: trigLeaks });
  // second definition independent publish lifecycle
  const wf2Key = `qa-s22-retest-flow-${Date.now().toString(36)}`;
  const wf2Create = await api('/api/v1/workflow/definitions', { method: 'POST', body: { key: wf2Key, document: { nodes: [{ id: 'start', type: 'START', next: 'end' }, { id: 'end', type: 'END', outcome: 'APPROVED' }] } } });
  const wf2Id = wf2Create.json?.data?.id;
  check('B691-5', 'Create second workflow definition -> DRAFT', wf2Create.status === 200 && wf2Create.json?.data?.status === 'DRAFT', { status: wf2Create.status, id: wf2Id });
  const wf2Pub = await api(`/api/v1/workflow/definitions/${wf2Id}/publish`, { method: 'POST' });
  check('B691-6', 'Publish second definition -> PUBLISHED in response/GET/DB', wf2Pub.status === 200 && wf2Pub.json?.data?.status === 'PUBLISHED'
    && (await api(`/api/v1/workflow/definitions/${wf2Id}`)).json?.data?.status === 'PUBLISHED'
    && psql(`select status from plg_workflow_definitions where id='${wf2Id}'`) === 'PUBLISHED', { status: wf2Pub.status, code: wf2Pub.json?.code, statusField: wf2Pub.json?.data?.status });
  const wf2Repub = await api(`/api/v1/workflow/definitions/${wf2Id}/publish`, { method: 'POST' });
  check('B691-7', 'Publish second definition again -> 409 WORKFLOW_DEFINITION_INVALID', wf2Repub.status === 409 && wf2Repub.json?.code === 'WORKFLOW_DEFINITION_INVALID', { status: wf2Repub.status, code: wf2Repub.json?.code });

  // ===================== 4. BUG-692 employee update =====================
  const empBefore = await api(`/api/v1/employee/employees/${seed.employeeId}`);
  const eb = empBefore.json?.data || {};
  const beforeName = eb.full_name;
  const newName = 'Nguyễn Văn QA S22 Đã Cập Nhật';
  const empPut = await api(`/api/v1/employee/employees/${seed.employeeId}`, {
    method: 'PUT',
    body: {
      employee_code: eb.employee_code || 'S22EMP001',
      full_name: newName,
      status: eb.status || 'ACTIVE',
      employee_type: eb.employee_type || 'EMPLOYEE',
      work_email: eb.work_email || 'qa-s22-emp@example.com',
      personal_email: eb.personal_email || 'qa-s22-emp@example.com',
      phone: eb.phone || '0911111111',
    },
  });
  const empAfter = await api(`/api/v1/employee/employees/${seed.employeeId}`);
  const empDb = psql(`select full_name from plg_employee_profiles where id='${seed.employeeId}'`);
  const empListAfter = await api('/api/v1/employee/employees?page=0&size=50');
  const listName = (empListAfter.json?.data?.items || []).find((e) => e.id === seed.employeeId)?.full_name;
  check('B692-1', 'PUT employee -> 200 EMPLOYEE_UPDATED with new full_name', empPut.status === 200 && empPut.json?.code === 'EMPLOYEE_UPDATED' && empPut.json?.data?.full_name === newName,
    { status: empPut.status, code: empPut.json?.code, beforeName, responseName: empPut.json?.data?.full_name });
  check('B692-2', 'GET employee after PUT returns new full_name (persisted)', empAfter.status === 200 && empAfter.json?.data?.full_name === newName,
    { status: empAfter.status, getFullName: empAfter.json?.data?.full_name });
  check('B692-3', 'DB plg_employee_profiles.full_name matches new value', empDb === newName, { db: empDb });
  check('B692-4', 'Employee list reflects new full_name', listName === newName, { listName });

  // ===================== 5. BUG-693 catalog item update =====================
  const catItems = await api('/api/v1/catalog/types/QA_S22_TYPE/items?status=ACTIVE&size=50');
  const itemsArr = catItems.json?.data?.items || catItems.json?.data || [];
  const oldItem = itemsArr.find((i) => i.code === seed.catalogItemCode) || itemsArr[0];
  const oldItemId = oldItem?.id;
  const oldItemVersion = Number(oldItem?.version || 1);
  const newItemName = `Bản ghi catalog QA S22 (đã cập nhật ${Date.now().toString(36)})`;
  const catPut = await api(`/api/v1/catalog/items/${oldItemId}`, { method: 'PUT', body: { name: newItemName, description: 'Kiểm thử retest S22 — versioned update' } });
  const catData = catPut.json?.data;
  check('B693-1', 'PUT catalog item -> 200 CATALOG_ITEM_UPDATED_SUCCESS, next version, new id, ACTIVE (no 500)', catPut.status === 200
    && catPut.json?.code === 'CATALOG_ITEM_UPDATED_SUCCESS' && catData?.version === oldItemVersion + 1 && catData?.id && catData.id !== oldItemId && catData?.status === 'ACTIVE' && catData?.name === newItemName,
    { status: catPut.status, code: catPut.json?.code, oldId: oldItemId, oldVersion: oldItemVersion, newId: catData?.id, version: catData?.version, statusField: catData?.status, name: catData?.name });
  const catGetNew = await api(`/api/v1/catalog/items/${catData?.id}`);
  check('B693-2', 'GET new catalog item version -> 200 name/version updated', catGetNew.status === 200 && catGetNew.json?.data?.name === newItemName && catGetNew.json?.data?.version === oldItemVersion + 1,
    { status: catGetNew.status, name: catGetNew.json?.data?.name, version: catGetNew.json?.data?.version });
  const catVersions = await api(`/api/v1/catalog/items/${catData?.id}/versions`);
  check('B693-3', 'Catalog item versions endpoint lists all versions (>=2)', catVersions.status === 200 && (catVersions.json?.data?.items || catVersions.json?.data || []).length === oldItemVersion + 1,
    { status: catVersions.status, count: (catVersions.json?.data?.items || catVersions.json?.data || []).length });
  const catDb = psql(`select string_agg(version||':'||(valid_to is null)::text||':'||name, ' || ' order by version) from catalog_items where code='${seed.catalogItemCode}' and type_id=(select id from catalog_types where code='QA_S22_TYPE')`);
  const catRows = psql(`select count(*) from catalog_items where code='${seed.catalogItemCode}' and type_id=(select id from catalog_types where code='QA_S22_TYPE')`);
  const oldClosed = psql(`select (valid_to is not null)::text from catalog_items where id='${oldItemId}'`);
  const newOpen = psql(`select (valid_to is null)::text||'|'||version from catalog_items where id='${catData?.id}'`);
  check('B693-4', 'DB: old version closed (valid_to not null), new version open with next version, total rows match', oldClosed === 'true' && newOpen === `true|${oldItemVersion + 1}` && catRows === String(oldItemVersion + 1),
    { oldClosed, newOpen, catRows, catDb });
  seed.catalogNewItemId = catData?.id;

  // ===================== 6. BUG-694..697 employee endpoints + field config =====================
  const campList0 = await api('/api/v1/employee/campaigns?page=0&size=10');
  check('B694-1', 'GET /api/v1/employee/campaigns -> 200 EMPLOYEE_CAMPAIGN_LIST_SUCCESS (no 500)', campList0.status === 200 && campList0.json?.code === 'EMPLOYEE_CAMPAIGN_LIST_SUCCESS' && Array.isArray(campList0.json?.data?.items),
    { status: campList0.status, code: campList0.json?.code, count: campList0.json?.data?.items?.length });
  const campCreate = await api('/api/v1/employee/campaigns', { method: 'POST', body: { name: 'Chiến dịch QA S22 Retest', filter: {}, employee_ids: [seed.employeeId], deadline: '2026-12-31', status: 'ACTIVE' } });
  const campList1 = await api('/api/v1/employee/campaigns?page=0&size=10');
  const campRow = (campList1.json?.data?.items || []).find((c) => c.id === campCreate.json?.data?.id);
  check('B694-2', 'Create campaign then list -> contains campaign with created_at not null', campCreate.status === 200 && campList1.status === 200 && Boolean(campRow) && Boolean(campRow?.created_at),
    { createStatus: campCreate.status, code: campCreate.json?.code, id: campCreate.json?.data?.id, listCount: campList1.json?.data?.items?.length, createdAt: campRow?.created_at });

  const inviteList0 = await api('/api/v1/employee/onboarding-invites?page=0&size=10');
  check('B695-1', 'GET /api/v1/employee/onboarding-invites -> 200 EMPLOYEE_ONBOARDING_INVITE_LIST_SUCCESS (no 500)', inviteList0.status === 200 && inviteList0.json?.code === 'EMPLOYEE_ONBOARDING_INVITE_LIST_SUCCESS'
    && Array.isArray(inviteList0.json?.data?.items), { status: inviteList0.status, code: inviteList0.json?.code, count: inviteList0.json?.data?.items?.length });
  const inviteCreate = await api('/api/v1/employee/onboarding-invites', { method: 'POST', body: { email: 'qa-s22-onboard@example.com', employee_id: seed.employeeId, expires_in_hours: 72 } });
  const inviteList1 = await api('/api/v1/employee/onboarding-invites?page=0&size=10');
  const inviteRow = (inviteList1.json?.data?.items || []).find((i) => i.id === inviteCreate.json?.data?.id);
  check('B695-2', 'Create onboarding invite then list -> contains invite with created_at not null', inviteCreate.status === 200 && inviteList1.status === 200 && Boolean(inviteRow) && Boolean(inviteRow?.created_at),
    { createStatus: inviteCreate.status, code: inviteCreate.json?.code, id: inviteCreate.json?.data?.id, listCount: inviteList1.json?.data?.items?.length, createdAt: inviteRow?.created_at, inAppNotified: inviteCreate.json?.data?.in_app_notified });
  const inviteLink = inviteCreate.json?.data?.link || '';
  const inviteLinkSanitized = inviteLink.replace(/token=[^&]+/, 'token=<redacted>');
  check('B707-1', 'OPENERP_FRONTEND_URL effective in prod: employee onboarding link uses http://localhost:8080 (not production domain)',
    inviteLink.startsWith('http://localhost:8080/apps/employee/onboarding?token=') && !inviteLink.includes('openerp.9ms.io.vn'),
    { linkPrefix: inviteLinkSanitized.slice(0, 80), usesLocalFrontendUrl: inviteLink.startsWith('http://localhost:8080/') });

  const privacyList0 = await api('/api/v1/employee/privacy/requests?page=0&size=10');
  check('B696-1', 'GET /api/v1/employee/privacy/requests -> 200 EMPLOYEE_PRIVACY_REQUEST_LIST_SUCCESS (no 500)', privacyList0.status === 200 && privacyList0.json?.code === 'EMPLOYEE_PRIVACY_REQUEST_LIST_SUCCESS'
    && Array.isArray(privacyList0.json?.data?.items), { status: privacyList0.status, code: privacyList0.json?.code, count: privacyList0.json?.data?.items?.length });
  const privacyCreate = await api('/api/v1/employee/privacy/requests', { method: 'POST', body: { employee_id: seed.employeeId, request_type: 'ACCESS', payload: { note: 'QA S22 retest' } } });
  const privacyList1 = await api('/api/v1/employee/privacy/requests?page=0&size=10');
  const privacyRow = (privacyList1.json?.data?.items || []).find((p) => p.id === privacyCreate.json?.data?.id);
  check('B696-2', 'Create privacy request then list -> contains request with created_at not null', privacyCreate.status === 200 && privacyList1.status === 200 && Boolean(privacyRow) && Boolean(privacyRow?.created_at),
    { createStatus: privacyCreate.status, code: privacyCreate.json?.code, id: privacyCreate.json?.data?.id, listCount: privacyList1.json?.data?.items?.length, createdAt: privacyRow?.created_at });

  const cfgGet0 = await api('/api/v1/employee/config/fields');
  check('B697-1', 'GET /api/v1/employee/config/fields -> 200 EMPLOYEE_FIELD_CONFIG_LIST_SUCCESS (no 500)', cfgGet0.status === 200 && cfgGet0.json?.code === 'EMPLOYEE_FIELD_CONFIG_LIST_SUCCESS'
    && Array.isArray(cfgGet0.json?.data?.items), { status: cfgGet0.status, code: cfgGet0.json?.code, count: cfgGet0.json?.data?.items?.length });
  const cfgPut1 = await api('/api/v1/employee/config/fields', { method: 'PUT', body: [{ field_key: 'phone', editable_by_employee: true, requires_approval: false, sort_order: 7 }] });
  const cfgGet1 = await api('/api/v1/employee/config/fields');
  const phone1 = (cfgGet1.json?.data?.items || []).find((f) => f.field_key === 'phone');
  check('B697-2', 'PUT field config phone (insert) -> 200 EMPLOYEE_FIELD_CONFIG_UPDATED, GET shows phone sort 7 editable true approval false', cfgPut1.status === 200 && cfgPut1.json?.code === 'EMPLOYEE_FIELD_CONFIG_UPDATED'
    && phone1?.sort_order === 7 && phone1?.editable_by_employee === true && phone1?.requires_approval === false,
    { status: cfgPut1.status, code: cfgPut1.json?.code, phone: phone1 });
  const cfgPut2 = await api('/api/v1/employee/config/fields', { method: 'PUT', body: [{ field_key: 'phone', editable_by_employee: true, requires_approval: true, sort_order: 9 }] });
  const cfgGet2 = await api('/api/v1/employee/config/fields');
  const phone2 = (cfgGet2.json?.data?.items || []).find((f) => f.field_key === 'phone');
  const cfgDb = psql(`select count(*)||'|'||coalesce(max(sort_order),-1)||'|'||coalesce(bool_or(requires_approval),false)::text||'|'||coalesce(bool_or(editable_by_employee),false)::text from plg_employee_field_config where tenant_id='${tenantId}' and field_key='phone'`);
  check('B697-3', 'PUT field config phone (update) persists sort 9 requires_approval true, 1 row DB', cfgPut2.status === 200 && phone2?.sort_order === 9 && phone2?.requires_approval === true
    && cfgDb === '1|9|true|true', { status: cfgPut2.status, code: cfgPut2.json?.code, phone: phone2, db: cfgDb });

  // ===================== 7. BUG-698 params.module + errors[] =====================
  const tm0 = await api('/api/v1/tenant/modules');
  const orgMod = (tm0.json?.data?.items || []).find((m) => m.module_key === 'org-structure');
  const orgDisable = await api('/api/v1/tenant/modules/org-structure', { method: 'PUT', body: { status: 'INACTIVE', expected_version: orgMod?.row_version } });
  const orgErr = orgDisable.json?.errors?.[0];
  check('B698-1', 'Disable org-structure -> 409 MODULE_DEPENDENCY_CONFLICT with params.module + dependents + errors[0].params.module', orgDisable.status === 409
    && orgDisable.json?.code === 'MODULE_DEPENDENCY_CONFLICT'
    && orgDisable.json?.params?.module === 'org-structure'
    && Array.isArray(orgDisable.json?.params?.dependents) && orgDisable.json.params.dependents.length >= 4
    && orgErr?.params?.module === 'org-structure' && Array.isArray(orgErr?.params?.dependents),
    { status: orgDisable.status, code: orgDisable.json?.code, params: orgDisable.json?.params, error0: orgErr });
  check('B698-2', 'org-structure stays ACTIVE in DB after 409', psql(`select status from tenant_modules where tenant_id='${tenantId}' and module_key='org-structure'`) === 'ACTIVE',
    { db: psql(`select status||'|'||row_version from tenant_modules where tenant_id='${tenantId}' and module_key='org-structure'`) });

  const invMod = (tm0.json?.data?.items || []).find((m) => m.module_key === 'inventory');
  const disableAuditBefore = Number(psql("select count(*) from platform_audit_logs where action='MODULE_DISABLE' and details->>'module_key'='inventory'") || '0');
  const invDisable = await api('/api/v1/tenant/modules/inventory', { method: 'PUT', body: { status: 'INACTIVE', expected_version: invMod?.row_version } });
  check('B698-3', 'Disable inventory leaf -> 200, DB INACTIVE', invDisable.status === 200 && psql(`select status from tenant_modules where tenant_id='${tenantId}' and module_key='inventory'`) === 'INACTIVE',
    { status: invDisable.status, code: invDisable.json?.code, db: psql(`select status||'|'||source||'|'||row_version from tenant_modules where tenant_id='${tenantId}' and module_key='inventory'`) });
  const invApiOff = await api('/api/v1/inventory/warehouses');
  const invErr = invApiOff.json?.errors?.[0];
  check('B698-4', 'Disabled module API -> 403 MODULE_DISABLED_FOR_TENANT params.module=inventory + errors[0].params.module=inventory', invApiOff.status === 403
    && invApiOff.json?.code === 'MODULE_DISABLED_FOR_TENANT'
    && invApiOff.json?.params?.module === 'inventory'
    && invErr?.params?.module === 'inventory',
    { status: invApiOff.status, code: invApiOff.json?.code, params: invApiOff.json?.params, errors: invApiOff.json?.errors });
  const disableAuditAfter = Number(psql("select count(*) from platform_audit_logs where action='MODULE_DISABLE' and details->>'module_key'='inventory'") || '0');
  info('B698-4a', 'Audit MODULE_DISABLE count after disabling inventory', { before: disableAuditBefore, after: disableAuditAfter, increased: disableAuditAfter > disableAuditBefore });
  const tm1 = await api('/api/v1/tenant/modules');
  const invMod2 = (tm1.json?.data?.items || []).find((m) => m.module_key === 'inventory');
  const enableAuditBefore = Number(psql("select count(*) from platform_audit_logs where action='MODULE_ENABLE' and details->>'module_key'='inventory'") || '0');
  const invEnable = await api('/api/v1/tenant/modules/inventory', { method: 'PUT', body: { status: 'ACTIVE', expected_version: invMod2?.row_version } });
  const enableAuditAfter = Number(psql("select count(*) from platform_audit_logs where action='MODULE_ENABLE' and details->>'module_key'='inventory'") || '0');
  const invApiOn = await api('/api/v1/inventory/warehouses');
  check('B698-5', 'Re-enable inventory -> 200, DB ACTIVE, audit MODULE_ENABLE increases, API 200', invEnable.status === 200
    && psql(`select status from tenant_modules where tenant_id='${tenantId}' and module_key='inventory'`) === 'ACTIVE'
    && enableAuditAfter > enableAuditBefore && invApiOn.status === 200,
    { status: invEnable.status, db: psql(`select status||'|'||source||'|'||row_version from tenant_modules where tenant_id='${tenantId}' and module_key='inventory'`), enableAuditBefore, enableAuditAfter, apiStatus: invApiOn.status });

  // kiosk public session negative still uses params.module
  const kioskRes = await api('/api/v1/public/session/kiosk', { method: 'POST', auth: false, body: { tenant_slug: seed.tenantSlug, device_code: seed.deviceCode, device_token: seed.deviceToken } });
  const kioskScopeBad = await api('/api/v1/attendance/kiosks/OTHER-KIOSK-XYZ/employees?token=' + encodeURIComponent(seed.deviceToken || 'x'), { auth: false, headers: { Authorization: `Bearer ${kioskRes.json?.data?.token}` } });
  check('B698-6', 'Kiosk session 200 + scope mismatch 403 PUBLIC_SURFACE_SCOPE_FORBIDDEN params.module=attendance', kioskRes.status === 200 && kioskScopeBad.status === 403
    && kioskScopeBad.json?.code === 'PUBLIC_SURFACE_SCOPE_FORBIDDEN' && kioskScopeBad.json?.params?.module === 'attendance',
    { sessionStatus: kioskRes.status, scopeStatus: kioskScopeBad.status, code: kioskScopeBad.json?.code, params: kioskScopeBad.json?.params });

  // ===================== 8. E2E: public form submit -> outbox -> workflow instance =====================
  const freshSession = await api('/api/v1/public/session/form', { method: 'POST', auth: false, body: { tenant_slug: seed.tenantSlug, form_slug: seed.formSlug } });
  const submitToken = freshSession.json?.data?.token;
  const idemKey = `qa-s22-retest-api-${randomUUID()}`;
  const submit = await api(`/api/v1/form/public/forms/${seed.formSlug}/responses`, {
    method: 'POST', auth: false, headers: { Authorization: `Bearer ${submitToken}` },
    body: { answers: { full_name: 'API Retest S22', note: 'Public API submit retest TR 1.1' }, responder_email: 'qa-s22-public@example.com', idempotency_key: idemKey },
  });
  const responseId = submit.json?.data?.id;
  check('E2E-1', 'POST public form submit via Bearer token -> 200 FORM_PUBLIC_SUBMIT_SUCCESS with response id', submit.status === 200 && submit.json?.code === 'FORM_PUBLIC_SUBMIT_SUCCESS' && Boolean(responseId),
    { status: submit.status, code: submit.json?.code, responseId, formVersion: submit.json?.data?.form_version });
  const dup = await api(`/api/v1/form/public/forms/${seed.formSlug}/responses`, {
    method: 'POST', auth: false, headers: { Authorization: `Bearer ${submitToken}` },
    body: { answers: { full_name: 'API Retest S22', note: 'duplicate' }, responder_email: 'qa-s22-public@example.com', idempotency_key: idemKey },
  });
  const respCount = await api(`/api/v1/form/forms/${seed.formId}/responses`);
  const respDbRows = psql(`select count(*) from plg_form_responses where form_id='${seed.formId}' and id='${responseId}'`);
  check('E2E-2', 'Idempotent repeat submit returns same response id, no duplicate response row', dup.status === 200 && dup.json?.data?.id === responseId && respDbRows === '1',
    { dupStatus: dup.status, dupId: dup.json?.data?.id, dbRows: respDbRows, adminResponsesCount: (respCount.json?.data?.items || []).length });

  // wait for relay (default 5s) and inspect outbox + workflow instance
  let outbox = null;
  for (let i = 0; i < 12; i++) {
    outbox = await api(`/api/v1/workflow/instances`).then((r) => r); // keep poll timing alongside SQL below
    const row = psql(`select status||'|'||attempts||'|'||coalesce(last_error_code,'') from module_outbox_events where tenant_id='${tenantId}' and event_type='form.response.submitted' and aggregate_id='${responseId}'`);
    if (row.startsWith('DELIVERED|') || row.startsWith('SKIPPED|') || row.startsWith('FAILED|')) {
      info('E2E-3a', 'Outbox row terminal state observed', { poll: i, row });
      break;
    }
    await sleep(2000);
  }
  const outboxRow = psql(`select status||'|'||attempts||'|'||coalesce(last_error_code,'')||'|'||(processed_at is not null)::text from module_outbox_events where tenant_id='${tenantId}' and event_type='form.response.submitted' and aggregate_id='${responseId}'`);
  const outboxParts = outboxRow.split('|');
  check('E2E-3', 'module_outbox_events has form.response.submitted for response with status DELIVERED', outboxParts[0] === 'DELIVERED', { row: outboxRow });
  const outboxCount = psql(`select count(*) from module_outbox_events where tenant_id='${tenantId}' and event_type='form.response.submitted'`);
  info('E2E-3b', 'Outbox form.response.submitted total rows for tenant', { count: outboxCount });

  const wfInstances = await api('/api/v1/workflow/instances');
  const instList = wfInstances.json?.data?.items || [];
  const keys = instList[0] ? Object.keys(instList[0]) : [];
  const matchInst = instList.find((i) => JSON.stringify(i).includes(responseId)) || instList.find((i) => (i.definition_id || i.definitionId) === seed.workflowDefId);
  const instDb = psql(`select count(*)||'|'||max(status) from plg_workflow_instances where tenant_id='${tenantId}' and definition_id='${seed.workflowDefId}'`);
  const instDbRef = psql(`select count(*) from plg_workflow_instances where tenant_id='${tenantId}' and (source_ref::text like '%${responseId}%')`);
  check('E2E-4', 'Workflow instance created for tenant/definition after form submit (API + DB)', wfInstances.status === 200 && instList.length >= 1 && Boolean(matchInst) && instDbRef !== '0',
    { status: wfInstances.status, apiCount: instList.length, instanceKeys: keys, matchedId: matchInst?.id, definitionId: matchInst?.definition_id || matchInst?.definitionId, instDb, instDbRef });
  const instDetail = matchInst ? await api(`/api/v1/workflow/instances/${matchInst.id}`) : { status: 0, text: '' };
  const instDetailJson = instDetail.json || null; const instDetailParseOk = instDetail.json != null;
  const instLeaks = /\$\$_hibernate_|hibernate_entity_entry_holder|hibernate_previous_managed_entity|INTERNAL_SERVER_ERROR/.test(instDetail.text || '');
  const instData = instDetailJson?.data || {};
  const instFields = instData.instance ? Object.keys(instData.instance) : [];
  const instBusinessOk = Boolean(instData.instance?.id) && instData.instance.id === matchInst?.id && instData.instance.definition_id === seed.workflowDefId && Array.isArray(instData.tasks) && Array.isArray(instData.events) && instData.events.length >= 1;
  check('E2E-5', 'Workflow instance progress endpoint -> 200 valid JSON WORKFLOW_INSTANCE_PROGRESS with instance/tasks/events business fields, no Hibernate/internal leak (BUG-704)',
    instDetail.status === 200 && instDetailParseOk && instDetailJson?.success === true && instDetailJson?.code === 'WORKFLOW_INSTANCE_PROGRESS' && instBusinessOk && !instLeaks,
    { status: instDetail.status, bytes: (instDetail.text || '').length, code: instDetailJson?.code, instanceFields: instFields, tasks: instData.tasks?.length, events: instData.events?.length, leaksHibernateOrInternal: instLeaks });

  seed.apiResponseId = responseId;
  seed.workflowInstanceId = matchInst?.id;

  // persist state (local .tmp only)
  state.seed = seed;
  writeFileSync(join(ROOT, '.tmp/qa-s22-r3-state.json'), JSON.stringify(state, null, 2));
  writeFileSync(join(ROOT, '.tmp/qa-s22-retest3-api-results.json'), JSON.stringify({ steps, summary: summarize() }, null, 2));
  log('SUMMARY ' + JSON.stringify(summarize()));
  process.exit(summarize().fail === 0 ? 0 : 1);
}

function summarize() {
  return {
    total: steps.filter((s) => s.result !== 'Info').length,
    pass: steps.filter((s) => s.result === 'Pass').length,
    fail: steps.filter((s) => s.result === 'Fail').length,
    info: steps.filter((s) => s.result === 'Info').length,
  };
}

main().catch((e) => {
  log('FATAL ' + String(e && e.stack || e));
  try { writeFileSync(join(ROOT, '.tmp/s22-retest3-api-results.json'), JSON.stringify({ steps, fatal: String(e && e.stack || e) }, null, 2)); } catch { /* ignore */ }
  process.exit(1);
});
