#!/usr/bin/env node
/**
 * Sprint 13 QA REWORK 2 — real API contract verification on the QA tenant
 * (PostgreSQL/Redis real, gateway runtime, no mocks). Writes JSON + text log.
 * Contract is UNCHANGED in rework 2 (DES-UI 0.5 §12.4 / DES-API stays 0.4): this
 * re-runs the existing checks; it does NOT add new API cases.
 * Read-only except: clone a future period for unlock checks, PATCH/PUT a SKU
 * for audit-writer verification, and read-only DB queries for lineage/sum.
 *
 * All outputs are rework2-scoped (never overwrite rework 1 logs/json):
 *   state:   .tmp/s13-rework2-seed-state.json (falls back to the rework-1
 *            state file when rework2 seed has not run yet, so the contract can
 *            be verified before the UI rework is finished)
 *   backend: .tmp/s13-rework2-backend-test.log
 *   output:  .tmp/s13-rework2-api-check.json / .log
 */
import { readFileSync, writeFileSync, existsSync } from 'node:fs';
import { spawnSync } from 'node:child_process';
import { randomUUID } from 'node:crypto';

const BASE = 'http://localhost:8088';
const API = `${BASE}/api/v1/plugins/runtime/inventory/api/v1/inventory`;
const REWORK2_STATE = 'D:/Projects/open-erp/.tmp/s13-rework2-seed-state.json';
const FALLBACK_STATE = 'D:/Projects/open-erp/.tmp/s13-qa-rework-seed-state.json';
const STATE_FILE = existsSync(REWORK2_STATE) ? REWORK2_STATE : FALLBACK_STATE;
const BACKEND_LOG = 'D:/Projects/open-erp/.tmp/s13-rework2-backend-test.log';
const OUT_JSON = 'D:/Projects/open-erp/.tmp/s13-rework2-api-check.json';
const OUT_LOG = 'D:/Projects/open-erp/.tmp/s13-rework2-api-check.log';
const PG = 'openerp-postgres-primary';
const PGDB = 'openerp_qa_s13';
const SCHEMA = 'tenant_42b58388_inventory';

const LOG = [];
const log = (...a) => { const s = a.map((x) => typeof x === 'string' ? x : JSON.stringify(x)).join(' '); console.log(s); LOG.push(s); };

async function login(email, password = 'QaS13!2026') {
  const res = await fetch(`${BASE}/api/v1/auth/login`, {
    method: 'POST', headers: { 'Content-Type': 'application/json' },
    body: JSON.stringify({ email, password }),
  });
  const json = await res.json();
  if (res.status !== 200) throw new Error(`login failed ${email} ${res.status}`);
  return json.data;
}

function psql(sql) {
  const r = spawnSync('docker', ['exec', '-e', 'PGPASSWORD=openerp_dev_password', PG, 'psql', '-U', 'openerp', '-d', PGDB, '-tAc', sql], { encoding: 'utf8' });
  if (r.status !== 0) throw new Error('psql failed: ' + (r.stderr || r.stdout));
  return r.stdout.trim();
}

const results = {
  runAt: new Date().toISOString(),
  baseline: null,
  backendTest: null,
  envelope: {},
  issueLines: {},
  pagination: {},
  enrichment: {},
  unlock: {},
  export: {},
  auditPatchSku: {},
  lineage: {},
  auditSummary: {},
  limitationsObserved: {},
  failures: [],
};
function check(name, condition, detail) {
  if (!condition) results.failures.push({ name, detail });
  log(`${condition ? 'PASS' : 'FAIL'} ${name}${detail !== undefined ? ' :: ' + (typeof detail === 'string' ? detail : JSON.stringify(detail)).slice(0, 300) : ''}`);
  return condition;
}

const state = JSON.parse(readFileSync(STATE_FILE, 'utf8'));
const qa = await login('qa-s13-inventory@example.com');
const checker = await login('qa-s13-checker@example.com');
const QA = qa.access_token;
const CHECKER = checker.access_token;

// Baseline + test log summary
const git = spawnSync('git', ['rev-parse', '--short', 'HEAD'], { encoding: 'utf8' });
results.baseline = { head: (git.stdout || '').trim(), backendTestLog: BACKEND_LOG, stateFile: STATE_FILE, contract: 'DES-API 0.4 unchanged (DES-UI 0.5 §12.4)' };
if (existsSync(BACKEND_LOG)) {
  const t = readFileSync(BACKEND_LOG, 'utf8');
  const allRuns = [...t.matchAll(/Tests run: (\d+), Failures: (\d+), Errors: (\d+), Skipped: (\d+)/g)];
  const m = allRuns[allRuns.length - 1];
  results.backendTest = {
    tests: m ? Number(m[1]) : null,
    failures: m ? Number(m[2]) : null,
    errors: m ? Number(m[3]) : null,
    skipped: m ? Number(m[4]) : null,
    buildSuccess: t.includes('BUILD SUCCESS'),
    classes: [...t.matchAll(/Tests run: (\d+), Failures: (\d+), Errors: (\d+), Skipped: (\d+).*?-- in ([\w.]+)/g)].map((x) => ({ cls: x[5], tests: Number(x[1]), failures: Number(x[2]), errors: Number(x[3]) })),
  };
  check('backend suite 25 tests / 0 fail / BUILD SUCCESS', results.backendTest.tests === 25 && results.backendTest.failures === 0 && results.backendTest.errors === 0 && results.backendTest.buildSuccess, results.backendTest);
}

async function call(token, method, path, body, raw = false) {
  const headers = { Authorization: `Bearer ${token}` };
  if (body !== undefined) headers['Content-Type'] = 'application/json';
  const res = await fetch(`${API}${path}`, { method, headers, body: body === undefined ? undefined : JSON.stringify(body) });
  const text = await res.text();
  if (raw) return { status: res.status, headers: res.headers, text };
  let json = null; try { json = text ? JSON.parse(text) : null; } catch { json = { raw: text }; }
  return { status: res.status, json, text };
}

// ---------------------------------------------------------------------
// 1. Four response envelope templates
// ---------------------------------------------------------------------
{
  const single = await call(QA, 'GET', `/warehouses/${state.warehouses['KHO-HCM'].id}`);
  check('envelope single 200', single.status === 200 && single.json.success === true && single.json.code === 'INV_WAREHOUSE_GET_SUCCESS' && typeof single.json.message === 'string' && single.json.data && typeof single.json.data === 'object', { status: single.status, code: single.json?.code, keys: Object.keys(single.json || {}) });
  results.envelope.single = { status: single.status, code: single.json?.code, keys: Object.keys(single.json || {}), hasParams: 'params' in (single.json || {}) };

  const paged = await call(QA, 'GET', '/warehouses?page=0&size=2');
  const d = paged.json?.data || {};
  check('envelope paged fields', paged.status === 200 && paged.json.success === true && Array.isArray(d.items) && d.page === 0 && d.size === 2 && Number.isFinite(d.total_items) && Number.isFinite(d.total_pages), { code: paged.json?.code, data: { page: d.page, size: d.size, total_items: d.total_items, total_pages: d.total_pages, items: d.items?.length } });
  results.envelope.paged = { status: paged.status, code: paged.json?.code, page: d.page, size: d.size, total_items: d.total_items, total_pages: d.total_pages, items: d.items?.length };

  const issueId = state.pendingIssues.mobile.id;
  const list = await call(QA, 'GET', `/issues/${issueId}/lines`);
  check('envelope list {items}', list.status === 200 && list.json.success === true && Array.isArray(list.json.data?.items) && !('total_items' in (list.json.data || {})), { status: list.status, code: list.json?.code, keys: Object.keys(list.json?.data || {}) });
  results.envelope.list = { status: list.status, code: list.json?.code, dataKeys: Object.keys(list.json?.data || {}), items: list.json?.data?.items?.length };

  const fake = randomUUID();
  const err = await call(QA, 'GET', `/issues/${fake}/lines`);
  check('envelope error 404 ERR_VOUCHER_NOT_FOUND', err.status === 404 && err.json.success === false && err.json.code === 'ERR_VOUCHER_NOT_FOUND' && err.json.params?.voucher_id === fake && Array.isArray(err.json.errors) && typeof err.json.timestamp === 'string', { status: err.status, json: err.json });
  results.envelope.error = { status: err.status, code: err.json?.code, params: err.json?.params, errors: err.json?.errors, timestamp: err.json?.timestamp, keys: Object.keys(err.json || {}) };
}

// ---------------------------------------------------------------------
// 2. BUG-352 issue lines real payload + fake 404
// ---------------------------------------------------------------------
{
  for (const key of ['desktop', 'mobile']) {
    const issue = state.pendingIssues[key];
    const res = await call(QA, 'GET', `/issues/${issue.id}/lines`);
    const items = res.json?.data?.items || [];
    check(`issue lines ${key} fields`, res.status === 200 && items.length >= 1 && items.every((l) => l.id && l.voucher_id === issue.id && l.sku_id && l.sku_code === 'SP-003' && ('actual_qty' in l || key === 'mobile')), items.map((l) => ({ id: l.id, sku_code: l.sku_code, actual_qty: l.actual_qty, lot_id: l.lot_id })));
    check(`issue lines ${key} no picked_qty key`, items.every((l) => !('picked_qty' in l)), items.map((l) => Object.keys(l)));
    results.issueLines[key] = { status: res.status, code: res.json?.code, items: items.map((l) => ({ id: l.id, line_no: l.line_no, sku_id: l.sku_id, sku_code: l.sku_code, qty: l.qty, actual_qty: l.actual_qty, lot_id: l.lot_id })) };
  }
  const fake = randomUUID();
  const nf = await call(QA, 'GET', `/issues/${fake}/lines`);
  check('issue lines fake id 404', nf.status === 404 && nf.json.code === 'ERR_VOUCHER_NOT_FOUND' && nf.json.params?.voucher_id === fake, nf.json);
  results.issueLines.fake404 = { status: nf.status, code: nf.json?.code, params: nf.json?.params };
}

// ---------------------------------------------------------------------
// 3. Pagination totals + pageThrough
// ---------------------------------------------------------------------
{
  const pg = {};
  // warehouses size=2
  const w0 = await call(QA, 'GET', '/warehouses?page=0&size=2');
  const w1 = await call(QA, 'GET', '/warehouses?page=1&size=2');
  pg.warehouses = { page0: { items: w0.json?.data?.items?.length, total_items: w0.json?.data?.total_items, total_pages: w0.json?.data?.total_pages }, page1: { items: w1.json?.data?.items?.length, total_items: w1.json?.data?.total_items, total_pages: w1.json?.data?.total_pages } };
  check('warehouses size=2 real totals', w0.json?.data?.total_items >= 4 && w0.json?.data?.total_pages >= 2 && w0.json?.data?.items?.length === 2 && w1.json?.data?.items?.length >= 1, pg.warehouses);
  // stock below_min / near_expiry reduce total
  const sbBase = await call(QA, 'GET', '/stock-balances?size=100');
  const sbMin = await call(QA, 'GET', '/stock-balances?below_min=true&size=100');
  const sbNear = await call(QA, 'GET', '/stock-balances?near_expiry=true&size=100');
  pg.stock = { base: sbBase.json?.data?.total_items, below_min: sbMin.json?.data?.total_items, near_expiry: sbNear.json?.data?.total_items };
  check('stock below_min filter reduces total', sbBase.json?.data?.total_items >= 4 && sbMin.json?.data?.total_items >= 1 && sbMin.json?.data?.total_items < sbBase.json?.data?.total_items, pg.stock);
  check('stock near_expiry filter reduces total', sbNear.json?.data?.total_items >= 1 && sbNear.json?.data?.total_items < sbBase.json?.data?.total_items, pg.stock);
  // receipts size=2
  const r0 = await call(QA, 'GET', '/receipts?page=0&size=2');
  const rStatus = await call(QA, 'GET', '/receipts?status=READY_TO_RECEIVE&size=100');
  pg.receipts = { total_items: r0.json?.data?.total_items, total_pages: r0.json?.data?.total_pages, items0: r0.json?.data?.items?.length, readyToReceive: rStatus.json?.data?.total_items };
  check('receipts size=2 total_pages>=2', r0.json?.data?.total_items >= 3 && r0.json?.data?.total_pages >= 2 && r0.json?.data?.items?.length === 2, pg.receipts);
  // issues, transfers, stocktakes, stock-card, xnt
  const i0 = await call(QA, 'GET', '/issues?size=2');
  const t0 = await call(QA, 'GET', '/transfers?size=2');
  const st0 = await call(QA, 'GET', '/stocktakes?size=2');
  const sc = await call(QA, 'GET', `/stock-card?sku_id=${state.skus['SP-003'].id}&size=1`);
  const xnt = await call(QA, 'GET', `/reports/xnt?from=2026-12-01T00:00:00Z&to=2026-12-31T23:59:59Z&size=2`);
  const xntSku = await call(QA, 'GET', `/reports/xnt?from=2026-12-01T00:00:00Z&to=2026-12-31T23:59:59Z&sku_id=${state.skus['SP-001'].id}&size=100`);
  pg.issues = { total_items: i0.json?.data?.total_items, total_pages: i0.json?.data?.total_pages, items0: i0.json?.data?.items?.length };
  pg.transfers = { total_items: t0.json?.data?.total_items, total_pages: t0.json?.data?.total_pages, items0: t0.json?.data?.items?.length };
  pg.stocktakes = { total_items: st0.json?.data?.total_items, total_pages: st0.json?.data?.total_pages, items0: st0.json?.data?.items?.length };
  pg.stockCard = { total_items: sc.json?.data?.total_items, total_pages: sc.json?.data?.total_pages, items0: sc.json?.data?.items?.length, error: sc.json?.code };
  pg.xnt = { total_items: xnt.json?.data?.total_items, total_pages: xnt.json?.data?.total_pages, items0: xnt.json?.data?.items?.length, filterSkuTotal: xntSku.json?.data?.total_items, filterSkuCode: xntSku.json?.data?.items?.[0]?.sku_code };
  check('issues size=2 total real', i0.json?.data?.total_items >= 3 && i0.json?.data?.total_pages >= 2 && i0.json?.data?.items?.length === 2, pg.issues);
  check('transfers size=2 total real', t0.json?.data?.total_items >= 2 && t0.json?.data?.items?.length === 2, pg.transfers);
  check('stocktakes size=2 total real', st0.json?.data?.total_items >= 3 && t0.json?.data?.total_pages >= 1 && st0.json?.data?.total_pages >= 2 && st0.json?.data?.items?.length === 2, pg.stocktakes);
  check('stock-card pagination real', sc.status === 200 && sc.json?.data?.total_items >= 1 && sc.json?.data?.total_pages >= 1 && sc.json?.data?.items?.length === 1, pg.stockCard);
  check('xnt pagination real + sku filter', xnt.status === 200 && xnt.json?.data?.total_items >= 3 && xnt.json?.data?.total_pages >= 2 && xntSku.json?.data?.total_items === 1 && xntSku.json?.data?.items?.[0]?.sku_code === 'SP-001', pg.xnt);

  // audit size=1 pageThrough
  const a0 = await call(QA, 'GET', '/audit?page=0&size=1');
  const auditTotal = a0.json?.data?.total_items ?? 0;
  const auditPages = a0.json?.data?.total_pages ?? 0;
  const collected = [];
  for (let p = 0; p < auditPages; p += 1) {
    const page = await call(QA, 'GET', `/audit?page=${p}&size=1`);
    collected.push(...(page.json?.data?.items || []));
  }
  pg.audit = { total_items: auditTotal, total_pages: auditPages, firstEventId: a0.json?.data?.items?.[0]?.event_id, pageThroughCount: collected.length, uniqueEventIds: new Set(collected.map((e) => e.event_id)).size };
  check('audit size=1 total_pages>=2', auditTotal >= 3 && auditPages >= 2, pg.audit);
  check('audit pageThrough reads all rows', collected.length === auditTotal && pg.audit.uniqueEventIds === auditTotal, pg.audit);
  // audit filter validation
  const badAudit = await call(QA, 'GET', '/audit?entity_id=not-a-uuid');
  check('audit invalid entity_id 400', badAudit.status === 400 && badAudit.json?.code === 'INV_VALIDATION_REQUIRED' && badAudit.json?.errors?.[0]?.field === 'entity_id', { status: badAudit.status, code: badAudit.json?.code, errors: badAudit.json?.errors });
  pg.audit.badEntityId = { status: badAudit.status, code: badAudit.json?.code, field: badAudit.json?.errors?.[0]?.field };
  const trimmed = await call(QA, 'GET', '/audit?entity_type=%20warehouse%20&size=100');
  pg.audit.trimmedType = { total_items: trimmed.json?.data?.total_items, allWarehouse: (trimmed.json?.data?.items || []).every((e) => e.entity_type === 'WAREHOUSE') };
  check('audit entity_type trim+uppercase', trimmed.status === 200 && (trimmed.json?.data?.items || []).every((e) => e.entity_type === 'WAREHOUSE'), pg.audit.trimmedType);
  results.pagination = pg;
}

// ---------------------------------------------------------------------
// 4. Enrichment fields
// ---------------------------------------------------------------------
{
  const wh = await call(QA, 'GET', `/warehouses/${state.warehouses['KHO-HCM'].id}`);
  const sku = await call(QA, 'GET', `/skus/${state.skus['SP-001'].id}`);
  const bal = await call(QA, 'GET', `/stock-balances?size=100&warehouse_id=${state.warehouses['KHO-HCM'].id}`);
  const tr = await call(QA, 'GET', '/transfers?size=100');
  const stk = await call(QA, 'GET', '/stocktakes?size=100');
  const sc = await call(QA, 'GET', `/stock-card?sku_id=${state.skus['SP-003'].id}&size=100`);
  const xnt = await call(QA, 'GET', `/reports/xnt?from=2026-12-01T00:00:00Z&to=2026-12-31T23:59:59Z&size=100`);
  const audit = await call(QA, 'GET', '/audit?size=100');
  const e = {
    warehouse: wh.json?.data,
    sku: sku.json?.data,
    stockSample: (bal.json?.data?.items || []).slice(0, 4),
    transferSample: (tr.json?.data?.items || [])[0],
    stocktakeSample: (stk.json?.data?.items || [])[0],
    stockCardSample: (sc.json?.data?.items || [])[0],
    xntSample: (xnt.json?.data?.items || [])[0],
  };
  check('warehouse enrichment status ACTIVE, branch_name omitted (documented limit)', wh.json?.data?.status === 'ACTIVE' && !('branch_name' in wh.json.data), { status: wh.json?.data?.status, hasBranchName: 'branch_name' in (wh.json?.data || {}) });
  check('sku enrichment base_uom/status, category_name omitted (documented limit)', sku.json?.data?.base_uom === 'CAI' && sku.json?.data?.status === 'ACTIVE' && !('category_name' in sku.json.data), { base_uom: sku.json?.data?.base_uom, status: sku.json?.data?.status, hasCategory: 'category_name' in (sku.json?.data || {}) });
  const balSample = e.stockSample;
  check('stock enrichment warehouse_code/sku_code/sku_name/lot_no', balSample.length >= 1 && balSample.some((b) => b.warehouse_code === 'KHO-HCM' && b.sku_code && b.sku_name) && balSample.some((b) => b.lot_no === 'LOT-NEAR'), balSample.map((b) => ({ w: b.warehouse_code, s: b.sku_code, n: b.sku_name, l: b.lot_no, oh: b.on_hand_qty })));
  check('transfer enrichment from/to codes + in_transit_qty', (tr.json?.data?.items || []).some((t) => t.from_warehouse_code && t.to_warehouse_code && t.in_transit_qty !== undefined && t.in_transit_qty !== null), { sample: e.transferSample && { from: e.transferSample.from_warehouse_code, to: e.transferSample.to_warehouse_code, status: e.transferSample.status, in_transit_qty: e.transferSample.in_transit_qty }, all: (tr.json?.data?.items || []).map((t) => ({ from: t.from_warehouse_code, to: t.to_warehouse_code, status: t.status, in_transit_qty: t.in_transit_qty })) });
  check('stocktake enrichment warehouse_name/snapshot_at', (stk.json?.data?.items || []).some((s) => s.warehouse_name === 'Kho Hồ Chí Minh' && s.snapshot_at), e.stocktakeSample && { warehouse_name: e.stocktakeSample.warehouse_name, snapshot_at: e.stocktakeSample.snapshot_at, status: e.stocktakeSample.status });
  check('stock-card balance_before/after', sc.json?.data?.items?.length >= 1 && sc.json.data.items.every((x) => x.balance_before !== undefined && x.balance_after !== undefined && Number(x.balance_before) + Number(x.qty_delta) === Number(x.balance_after)), (sc.json?.data?.items || []).slice(0, 3).map((x) => ({ b: x.balance_before, d: x.qty_delta, a: x.balance_after })));
  check('xnt sku_code present', (xnt.json?.data?.items || []).some((r) => r.sku_code === 'SP-001'), (xnt.json?.data?.items || []).map((r) => ({ sku_code: r.sku_code, o: r.opening_qty, r: r.received_qty, i: r.issued_qty, c: r.closing_qty })).slice(0, 4));
  const auditSample = (audit.json?.data?.items || []);
  check('audit DTO event_id/action/actor/created_at/field/before/after/lineage', auditSample.length >= 3 && auditSample.every((a) => a.event_id && a.action && a.created_at && a.lineage) && auditSample.some((a) => a.field && a.before_value !== undefined && a.after_value !== undefined), auditSample.slice(0, 4).map((a) => ({ event_id: a.event_id, action: a.action, entity: a.entity_type, actor: a.actor, field: a.field, before: a.before_value, after: a.after_value, lineage: a.lineage })));
  results.enrichment = {
    warehouse: { code: e.warehouse?.code, status: e.warehouse?.status, branch_name_present: 'branch_name' in (e.warehouse || {}) },
    sku: { sku_code: e.sku?.sku_code, base_uom: e.sku?.base_uom, status: e.sku?.status, category_name_present: 'category_name' in (e.sku || {}) },
    stock: balSample.map((b) => ({ warehouse_code: b.warehouse_code, sku_code: b.sku_code, sku_name: b.sku_name, lot_no: b.lot_no, on_hand_qty: b.on_hand_qty, reserved_qty: b.reserved_qty, available_qty: b.available_qty, in_transit_qty: b.in_transit_qty, incoming_qty: b.incoming_qty })),
    transfer: e.transferSample,
    stocktake: e.stocktakeSample,
    stockCard: e.stockCardSample,
    xnt: e.xntSample,
    audit: auditSample.slice(0, 6),
  };
}

// ---------------------------------------------------------------------
// 5. Unlock period validation + SoD (BUG-355)
// ---------------------------------------------------------------------
{
  // create a dedicated active period 2026-03-01 by QA user (idempotent)
  let list = await call(QA, 'GET', '/period-locks?size=100');
  const existingMonths = new Set((list.json?.data?.items || []).map((p) => String(p.period_month).slice(0, 7)));
  const monthCandidates = ['2026-03-01', '2026-04-01', '2026-05-01', '2026-06-01'];
  const chosenMonth = monthCandidates.find((m) => !existingMonths.has(m.slice(0, 7))) || '2026-07-01';
  const created = await call(QA, 'POST', '/period-locks', { period_month: chosenMonth, closed_until: chosenMonth.slice(0, 8) + '28T23:59:59Z' });
  const period = created.status === 201 ? created.json.data : ((await call(QA, 'GET', '/period-locks?size=100')).json?.data?.items || []).find((p) => String(p.period_month).startsWith(chosenMonth.slice(0, 7)));
  check('period created for unlock checks', !!period, period && { id: period.id, status: period.status, month: period.period_month });
  const pid = period.id;
  const qaId = qa.user.user_id;
  const checkerId = checker.user.user_id;
  const u = {};

  const missingReason = await call(QA, 'POST', `/period-locks/${pid}/unlock`, { checker_user_id: checkerId });
  u.missingReason = { status: missingReason.status, code: missingReason.json?.code, errors: missingReason.json?.errors };
  check('unlock missing reason 400', missingReason.status === 400 && missingReason.json?.code === 'INV_PERIOD_UNLOCK_REASON_REQUIRED' && missingReason.json?.errors?.[0]?.field === 'reason', u.missingReason);

  const missingChecker = await call(QA, 'POST', `/period-locks/${pid}/unlock`, { reason: 'QA unlock check' });
  u.missingChecker = { status: missingChecker.status, code: missingChecker.json?.code, errors: missingChecker.json?.errors };
  check('unlock missing checker 400 INV_VALIDATION_REQUIRED field checker_user_id', missingChecker.status === 400 && missingChecker.json?.code === 'INV_VALIDATION_REQUIRED' && missingChecker.json?.errors?.[0]?.field === 'checker_user_id', u.missingChecker);

  const badChecker = await call(QA, 'POST', `/period-locks/${pid}/unlock`, { reason: 'QA unlock check', checker_user_id: 'not-a-uuid' });
  u.badChecker = { status: badChecker.status, code: badChecker.json?.code, errors: badChecker.json?.errors };
  check('unlock malformed checker 400 field checker_user_id', badChecker.status === 400 && badChecker.json?.code === 'INV_VALIDATION_REQUIRED' && badChecker.json?.errors?.[0]?.field === 'checker_user_id', u.badChecker);

  const sameActor = await call(QA, 'POST', `/period-locks/${pid}/unlock`, { reason: 'QA unlock check', checker_user_id: qaId });
  u.sameActor = { status: sameActor.status, code: sameActor.json?.code, params: sameActor.json?.params };
  check('unlock checker == actor 403 SOD_VIOLATION', sameActor.status === 403 && sameActor.json?.code === 'SOD_VIOLATION' && sameActor.json?.params?.action === 'UNLOCK_PERIOD' && sameActor.json?.params?.actor_id === qaId && sameActor.json?.params?.checker_user_id === qaId, u.sameActor);

  const valid = await call(QA, 'POST', `/period-locks/${pid}/unlock`, { reason: 'QA unlock check', checker_user_id: checkerId });
  u.valid = { status: valid.status, code: valid.json?.code, data: valid.json?.data };
  check('unlock valid checker 200 UNLOCKED', valid.status === 200 && valid.json?.code === 'INV_PERIOD_UNLOCKED' && valid.json?.data?.status === 'UNLOCKED' && valid.json?.data?.unlock_approver_id === checkerId && !!valid.json?.data?.unlocked_at, u.valid);
  results.unlock = u;
}

// ---------------------------------------------------------------------
// 6. Export CSV real
// ---------------------------------------------------------------------
{
  const qs = 'from=2026-12-01T00:00:00Z&to=2026-12-31T23:59:59Z&warehouse_id=' + state.warehouses['KHO-HCM'].id;
  const res = await call(QA, 'GET', `/reports/xnt/export?format=csv&${qs}`, undefined, true);
  const lines = res.text.trim().split(/\r?\n/);
  const ct = res.headers.get('content-type') || '';
  const cd = res.headers.get('content-disposition') || '';
  const xcto = res.headers.get('x-content-type-options') || '';
  const e = { status: res.status, contentType: ct, contentDisposition: cd, xContentTypeOptions: xcto, header: lines[0], lineCount: lines.length, bodySample: lines.slice(0, 4) };
  check('export csv 200 headers + content', res.status === 200 && ct.includes('text/csv') && cd.includes('inventory-xnt.csv') && xcto === 'nosniff' && lines[0] === 'sku_id,opening_qty,received_qty,issued_qty,closing_qty' && lines.length >= 2, e);
  const skuRes = await call(QA, 'GET', `/reports/xnt/export?format=csv&${qs}&sku_id=${state.skus['SP-003'].id}`, undefined, true);
  e.filteredSkuLineCount = skuRes.text.trim().split(/\r?\n/).length;
  check('export csv sku filter reduces rows', skuRes.status === 200 && e.filteredSkuLineCount === 2, { filteredSkuLineCount: e.filteredSkuLineCount, text: skuRes.text.slice(0, 200) });
  results.export = e;
}

// ---------------------------------------------------------------------
// 7. PATCH SKU status audit writer observation + PUT SKU audit
// ---------------------------------------------------------------------
{
  const skuId = state.skus['SP-002'].id;
  const before = await call(QA, 'GET', '/audit?entity_type=SKU&size=100');
  const beforeTotal = before.json?.data?.total_items ?? 0;
  const p1 = await call(QA, 'PATCH', `/skus/${skuId}/status`, { status: 'INACTIVE' });
  const p2 = await call(QA, 'PATCH', `/skus/${skuId}/status`, { status: 'ACTIVE' });
  const afterPatch = await call(QA, 'GET', '/audit?entity_type=SKU&size=100');
  const afterPatchTotal = afterPatch.json?.data?.total_items ?? 0;
  const put = await call(QA, 'PUT', `/skus/${skuId}`, { name: 'Sản phẩm QA 002 - cập nhật QA' });
  const afterPut = await call(QA, 'GET', '/audit?entity_type=SKU&size=100');
  const afterPutTotal = afterPut.json?.data?.total_items ?? 0;
  results.auditPatchSku = {
    skuId,
    patchInactive: { status: p1.status, code: p1.json?.code, dataStatus: p1.json?.data?.status },
    patchActive: { status: p2.status, code: p2.json?.code, dataStatus: p2.json?.data?.status },
    auditSkuBefore: beforeTotal,
    auditSkuAfterPatch: afterPatchTotal,
    auditDeltaFromPatch: afterPatchTotal - beforeTotal,
    putUpdate: { status: put.status, code: put.json?.code },
    auditSkuAfterPut: afterPutTotal,
    auditDeltaFromPut: afterPutTotal - afterPatchTotal,
    latestSkuAudit: (afterPut.json?.data?.items || [])[0],
  };
  check('PATCH SKU status changes status AND writes audit rows (DEF-RW-08 fixed)', p1.status === 200 && p1.json?.data?.status === 'INACTIVE' && p2.status === 200 && p2.json?.data?.status === 'ACTIVE' && (afterPatchTotal - beforeTotal) >= 2, { deltaPatch: afterPatchTotal - beforeTotal, afterPatchTotal });
  check('PUT SKU update writes audit row', put.status === 200 && (afterPutTotal - afterPatchTotal) >= 1, { deltaPut: afterPutTotal - afterPatchTotal });
}

// ---------------------------------------------------------------------
// 8. Lineage from posted voucher + ledger sum vs balance + audit summary (read-only SQL)
// ---------------------------------------------------------------------
{
  const postedReceipt = state.postedReceipts.SP001_MAIN;
  const lin = psql(`select from_type||','||to_type||','||voucher_type||','||c from (select from_type,to_type,voucher_type,count(*) as c from ${SCHEMA}.inventory_lineage where from_id='${postedReceipt.id}' group by from_type,to_type,voucher_type) x`);
  const ledgerSum = psql(`select coalesce(sum(qty_delta),0) from ${SCHEMA}.stock_ledger_entries where warehouse_id='${state.warehouses['KHO-HCM'].id}' and sku_id='${state.skus['SP-001'].id}'`);
  const bal = await call(QA, 'GET', `/stock-balances/available?warehouse_id=${state.warehouses['KHO-HCM'].id}&sku_id=${state.skus['SP-001'].id}`);
  const auditSummary = psql(`select entity_type||','||action||','||c from (select entity_type,action,count(*) as c from ${SCHEMA}.inventory_audit_logs group by entity_type,action) x order by 1`);
  results.lineage = {
    postedReceipt: { id: postedReceipt.id, voucher_no: postedReceipt.voucher_no, status: postedReceipt.status },
    inventoryLineageRows: lin,
    ledgerSumForSp001AtKhoHcm: ledgerSum,
    balanceOnHandSp001AtKhoHcm: bal.json?.data?.on_hand_qty,
    balanceAvailable: bal.json?.data?.available_qty,
  };
  check('posted voucher has inventory_lineage VOUCHER->LEDGER', lin.includes('VOUCHER,LEDGER'), lin);
  check('ledger SUM(qty_delta) == balance on_hand for SP-001@KHO-HCM', Number(ledgerSum) === Number(bal.json?.data?.on_hand_qty), { ledgerSum, onHand: bal.json?.data?.on_hand_qty });
  results.auditSummary = { byEntityAction: auditSummary.split('\n').filter(Boolean) };
  check('audit logs contain WAREHOUSE/SKU/RESERVATION writers', /WAREHOUSE,UPDATE/.test(auditSummary) && /SKU,UPDATE/.test(auditSummary) && /RESERVATION,RELEASE/.test(auditSummary), results.auditSummary.byEntityAction);
}

// ---------------------------------------------------------------------
// 9. Observed limitations from developer handoff
// ---------------------------------------------------------------------
{
  const base = await call(QA, 'GET', '/stock-balances?size=100');
  const q = await call(QA, 'GET', '/stock-balances?q=SP-001&size=100');
  const byLot = await call(QA, 'GET', '/stock-balances?view=by-lot&size=100');
  const bySerial = await call(QA, 'GET', '/stock-balances?view=by-serial&size=100');
  const cardNoSku = await call(QA, 'GET', '/stock-card?size=100');
  const lim = {
    stockQParam: { base: base.json?.data?.total_items, withQ: q.json?.data?.total_items, filterEffective: base.json?.data?.total_items !== q.json?.data?.total_items },
    stockViewGrouping: { baseRows: base.json?.data?.total_items, byLotRows: byLot.json?.data?.total_items, bySerialRows: bySerial.json?.data?.total_items, grouped: byLot.json?.data?.total_items !== base.json?.data?.total_items },
    stockCardWithoutSkuId: { total_items: cardNoSku.json?.data?.total_items, items: cardNoSku.json?.data?.items?.length, code: cardNoSku.json?.code },
    branchNameCategoryName: 'branch_name (Warehouse) and category_name (SKU) omitted by backend (no Sprint 13 source)',
    exportUi: 'UI only toggles format param and shows toast; binary download not wired (verified via API)',
    createIssueAction: 'context create_issue disabled with i18n reason',
  };
  results.limitationsObserved = lim;
  check('stock q param filters balances (DEF-RW-05 fixed)', lim.stockQParam.filterEffective === true && Number(lim.stockQParam.withQ) > 0, lim.stockQParam);
  check('limitation confirmed: stock view param not grouping', lim.stockViewGrouping.grouped === false, lim.stockViewGrouping);
}

writeFileSync(OUT_JSON, JSON.stringify(results, null, 2));
log(`DONE failures=${results.failures.length}`);
writeFileSync(OUT_LOG, LOG.join('\n') + '\n');
process.exitCode = results.failures.length ? 2 : 0;
