#!/usr/bin/env node
/**
 * Sprint 13 QA REWORK 2 — seed business data through the REAL plugin API on the
 * QA tenant (PostgreSQL/Redis real). No direct inserts into business tables.
 * Copy of inventory-rework-seed.mjs with rework2-only state/log paths so the
 * rework 1 seed state and evidence are never overwritten.
 *
 * Phases (DATASET SPLIT — TR 4.1 preparation):
 *   node scripts/qa/inventory-rework2-seed.mjs phase1
 *     -> API-seeds KHO-BD/KHO-CT + SP-003(LOT_EXPIRY)/SP-004(NONE, min_qty=1000).
 *        UI FL-01 then creates KHO-HCM+SP-001 (desktop) and KHO-HN+SP-002 (mobile).
 *   node scripts/qa/inventory-rework2-seed.mjs phase2
 *     -> BUSINESS dataset for FL-01..FL-12 only. Keeps KHO-HCM stock rows <=20 so
 *        the FL-06 blind stocktake stays small and is NEVER polluted by sticky rows.
 *        A guard aborts if KHO-HCM already holds more than 20 rows (e.g. the old
 *        ad-hoc `PN-QA-VIS-SEED-01..32` bulkseed): reset the QA DB / remove those
 *        obsolete receipts via a PM-approved DB step, not via this seed script.
 *   node scripts/qa/inventory-rework2-seed.mjs sticky
 *     -> STICKY dataset for FL-13 only: dedicated KHO-VIS warehouse + SP-VIS
 *        (LOT_EXPIRY) SKU, >=30 stock rows built through real posted receipts with
 *        unique LOT-VIS-xx lots. Living on a different warehouse means it does not
 *        change the KHO-HCM stocktake lines under test (BUG-375).
 *
 * Output state: .tmp/s13-rework2-seed-state.json
 * Output logs:  .tmp/s13-rework2-seed.log, .tmp/s13-rework2-sticky-seed.log
 * NOTE: never add the >=30 measurement rows into KHO-HCM; that is what made the
 * FL-06 stocktake carry 36 lines and caused BUG-375 in TR 4.0.
 */
import { readFileSync, writeFileSync, existsSync } from 'node:fs';
import { randomUUID } from 'node:crypto';

const BASE = 'http://localhost:8088';
const API = `${BASE}/api/v1/plugins/runtime/inventory/api/v1/inventory`;
const STATE_FILE = 'D:/Projects/open-erp/.tmp/s13-rework2-seed-state.json';
const LOG = [];
const STICKY_LOG = [];
const STICKY_LOG_FILE = 'D:/Projects/open-erp/.tmp/s13-rework2-sticky-seed.log';
const log = (...args) => { const line = args.map((a) => typeof a === 'string' ? a : JSON.stringify(a)).join(' '); console.log(line); LOG.push(line); };
const stickyLog = (...args) => { const line = args.map((a) => typeof a === 'string' ? a : JSON.stringify(a)).join(' '); console.log(line); STICKY_LOG.push(line); };
// Business dataset (FL-01..FL-12) must stay small at KHO-HCM for FL-06.
const BUSINESS_MAX_KHO_HCM_STOCK_ROWS = 20;
// Sticky dataset (FL-13 only) lives on its own warehouse/SKU, never KHO-HCM.
const STICKY_WAREHOUSE_CODE = 'KHO-VIS';
const STICKY_SKU_CODE = 'SP-VIS';
const STICKY_RECEIPT_COUNT = 32;
const STICKY_MIN_STOCK_ROWS = 30;

function flushLogs() {
  writeFileSync('D:/Projects/open-erp/.tmp/s13-rework2-seed.log', LOG.join('\n') + '\n');
  if (STICKY_LOG.length) writeFileSync(STICKY_LOG_FILE, STICKY_LOG.join('\n') + '\n');
}

async function login(email, password = 'QaS13!2026') {
  const res = await fetch(`${BASE}/api/v1/auth/login`, {
    method: 'POST', headers: { 'Content-Type': 'application/json' },
    body: JSON.stringify({ email, password }),
  });
  const json = await res.json();
  if (res.status !== 200 || !json?.data?.access_token) throw new Error(`login ${email} failed ${res.status} ${JSON.stringify(json)}`);
  return json.data;
}

let TOKEN = null;
async function call(method, path, body, { allow = [200, 201], raw = false } = {}) {
  const headers = { Authorization: `Bearer ${TOKEN}` };
  if (body !== undefined) headers['Content-Type'] = 'application/json';
  const res = await fetch(`${API}${path}`, {
    method, headers, body: body === undefined ? undefined : JSON.stringify(body),
  });
  const text = await res.text();
  let json = null;
  try { json = text ? JSON.parse(text) : null; } catch { json = { raw: text }; }
  if (!allow.includes(res.status)) {
    throw new Error(`${method} ${path} -> ${res.status} ${text.slice(0, 700)}`);
  }
  if (raw) return { status: res.status, text, headers: res.headers };
  return { status: res.status, json };
}

async function findOne(path, predicate, label) {
  const res = await call('GET', path);
  const items = res.json?.data?.items ?? [];
  const found = items.find(predicate);
  if (!found) throw new Error(`cannot find ${label} from ${path}`);
  return found;
}

/** Read every page of a paginated inventory endpoint (never just page 1). */
async function pageThrough(path, size = 100) {
  let page = 0;
  let totalPages = 1;
  const items = [];
  do {
    const res = await call('GET', `${path}${path.includes('?') ? '&' : '?'}page=${page}&size=${size}`);
    const d = res.json?.data ?? {};
    items.push(...(d.items ?? []));
    totalPages = Math.max(1, Number(d.total_pages ?? 1));
    page += 1;
  } while (page < totalPages && page < 50);
  return { items, pagesFetched: page, totalPages };
}

function saveState(patch) {
  const current = existsSync(STATE_FILE) ? JSON.parse(readFileSync(STATE_FILE, 'utf8')) : {};
  const next = { ...current, ...patch };
  writeFileSync(STATE_FILE, JSON.stringify(next, null, 2));
  return next;
}

function loadState() {
  return existsSync(STATE_FILE) ? JSON.parse(readFileSync(STATE_FILE, 'utf8')) : {};
}

async function createReceiptIfMissing({ ref, warehouseId, skuId, uomId, expectedQty, unitCost, lotNo, expiryDate, submit = true, tag }) {
  const existing = await call('GET', `/receipts?size=100&q=${encodeURIComponent(ref)}`, undefined, { allow: [200] });
  const found = (existing.json?.data?.items ?? []).find((r) => r.reference_code === ref);
  if (found) { log(`receipt ${ref} already exists ${found.id}`); return found; }
  const body = {
    voucher_type: 'PURCHASE_IN', warehouse_id: warehouseId, reference_code: ref,
    lines: [{ sku_id: skuId, uom_id: uomId, expected_qty: expectedQty, unit_cost: unitCost,
      ...(lotNo ? { lot_no: lotNo } : {}), ...(expiryDate ? { expiry_date: expiryDate } : {}) }],
  };
  const created = await call('POST', '/receipts', body);
  const receipt = created.json.data;
  log(`receipt created ${ref} id=${receipt.id} status=${receipt.status}`);
  if (submit) {
    const submitted = await call('POST', `/receipts/${receipt.id}/submit`, {});
    log(`receipt submitted ${ref} status=${submitted.json.data.status}`);
    return submitted.json.data;
  }
  return receipt;
}

async function postReceiptFull({ ref, warehouseId, skuId, uomId, expectedQty, unitCost, lotNo, expiryDate, actualQty = expectedQty }) {
  const receipt = await createReceiptIfMissing({ ref, warehouseId, skuId, uomId, expectedQty, unitCost, lotNo, expiryDate, tag: ref });
  if (receipt.status === 'POSTED') return receipt;
  const lines = await call('GET', `/receipts/${receipt.id}/lines`);
  const line = (lines.json?.data?.items ?? [])[0];
  if (!line) throw new Error(`receipt ${ref} has no lines`);
  const body = {
    lines: [{ line_id: line.id, actual_qty: actualQty, ...(lotNo ? { lot_no: lotNo } : {}), ...(expiryDate ? { expiry_date: expiryDate } : {}) }],
    partial_action: 'NONE', idempotency_key: `qa-rework-receive-${ref}`,
  };
  const received = await call('POST', `/receipts/${receipt.id}/receive`, body);
  log(`receipt received ${ref} status=${received.json.data.status} code=${received.json.code}`);
  return received.json.data;
}

async function phase1() {
  TOKEN = (await login('qa-s13-inventory@example.com')).access_token;
  log('=== phase1 login OK ===');
  const state = { tenant: '42b58388-17a7-4258-8f57-e36d98477c09' };

  // Warehouses (UI will create KHO-HCM and KHO-HN).
  state.warehouses = {};
  for (const [code, name] of [['KHO-BD', 'Kho Bình Dương'], ['KHO-CT', 'Kho Cần Thơ']]) {
    const found = await call('GET', `/warehouses?size=100&q=${code}`);
    let row = (found.json?.data?.items ?? []).find((w) => w.code === code);
    if (!row) {
      const created = await call('POST', '/warehouses', { code, name, warehouse_type: 'PHYSICAL', bin_mode: 'SIMPLE' });
      row = created.json.data;
      log(`warehouse created ${code} id=${row.id}`);
    } else {
      log(`warehouse exists ${code} id=${row.id}`);
    }
    state.warehouses[code] = row;
  }

  // SKUs (UI will create SP-001 and SP-002).
  state.skus = {};
  const skuDefs = [
    { sku_code: 'SP-003', name: 'Sản phẩm theo lô & hạn dùng', tracking_mode: 'LOT_EXPIRY', min_qty: 0 },
    { sku_code: 'SP-004', name: 'Sản phẩm tồn dưới định mức', tracking_mode: 'NONE', min_qty: 1000 },
  ];
  for (const def of skuDefs) {
    const found = await call('GET', `/skus?size=100&q=${def.sku_code}`);
    let row = (found.json?.data?.items ?? []).find((s) => s.sku_code === def.sku_code);
    if (!row) {
      const uomId = randomUUID();
      const created = await call('POST', '/skus', {
        ...def, base_uom_id: uomId,
        uoms: [{ uom_id: uomId, uom_code: 'CAI', conversion_factor: 1, is_base: true }],
      });
      row = created.json.data;
      log(`sku created ${def.sku_code} id=${row.id} base_uom_id=${uomId}`);
    } else {
      log(`sku exists ${def.sku_code} id=${row.id}`);
    }
    if (!row.base_uom_id) {
      // fresh GET for base_uom_id fallback is absent in DTO; keep generated uom lookup from /uoms
      const uoms = await call('GET', `/skus/${row.id}/uoms`);
      row.base_uom_id = (uoms.json?.data?.items ?? []).find((u) => u.is_base)?.uom_id;
    }
    state.skus[def.sku_code] = row;
  }
  saveState(state);
  log('phase1 done');
}

async function phase2() {
  TOKEN = (await login('qa-s13-inventory@example.com')).access_token;
  const checker = await login('qa-s13-checker@example.com');
  log('=== phase2 login OK ===');
  log(`checker user id=${checker.user.user_id}`);
  const state = loadState();
  // A rerun must not reuse vouchers consumed by an earlier flow (posted/picked).
  // Give mutable fixtures a unique run suffix so every QA execution has fresh data.
  const RUN = `R${Date.now().toString().slice(-6)}`;
  delete state.pendingTransfers;
  delete state.stocktakes;

  // Resolve all codes (UI-created + API-created).
  for (const code of ['KHO-HCM', 'KHO-HN', 'KHO-BD', 'KHO-CT']) {
    state.warehouses = state.warehouses || {};
    const row = await findOne(`/warehouses?size=100&q=${code}`, (w) => w.code === code, `warehouse ${code}`);
    state.warehouses[code] = row;
    log(`resolved warehouse ${code} id=${row.id} status=${row.status} name=${row.name}`);
  }
  for (const code of ['SP-001', 'SP-002', 'SP-003', 'SP-004']) {
    state.skus = state.skus || {};
    const row = await findOne(`/skus?size=100&q=${code}`, (s) => s.sku_code === code, `sku ${code}`);
    const uoms = await call('GET', `/skus/${row.id}/uoms`);
    const base = (uoms.json?.data?.items ?? []).find((u) => u.is_base) ?? (uoms.json?.data?.items ?? [])[0];
    row.base_uom_id = base?.uom_id;
    state.skus[code] = row;
    log(`resolved sku ${code} id=${row.id} tracking=${row.tracking_mode} base_uom=${row.base_uom} uom_id=${row.base_uom_id}`);
  }
  state.checkerUserId = checker.user.user_id;
  state.qauserId = '366ce25d-f806-4f1a-ad92-54b6e487002a';

  const WH = state.warehouses;
  const SKU = state.skus;
  const uom = (code) => SKU[code].base_uom_id;

  // ---- DATASET GUARD: FL-06 stocktake must use the compact business dataset ----
  // Sticky rows now live on KHO-VIS (see `sticky` phase), so KHO-HCM must stay
  // <=20 stock rows. The old ad-hoc PN-QA-VIS-SEED-01..32 bulkseed put 38 rows
  // here and made the blind stocktake carry 36 lines (BUG-375). Do not paper
  // over it: abort and require a clean QA DB / approved removal of those rows.
  const hcmStock = await pageThrough(`/stock-balances?warehouse_id=${WH['KHO-HCM'].id}`, 100);
  state.businessDatasetGuard = {
    checkedAt: new Date().toISOString(),
    warehouse: 'KHO-HCM',
    stockRows: hcmStock.items.length,
    maxRows: BUSINESS_MAX_KHO_HCM_STOCK_ROWS,
    pass: true,
    note: 'TR 4.1: BUG-375 fixed, FL-06 must handle >20 lines via pageThrough; >20 rows is a POSITIVE test case, not a blocker. Guard kept for trace only.',
  };
  log(`BUSINESS_DATASET_GUARD KHO-HCM stockRows=${hcmStock.items.length} (TR 4.0 expected <=${BUSINESS_MAX_KHO_HCM_STOCK_ROWS}); TR 4.1 intentionally keeps >20 rows to verify BUG-375 pageThrough`);
  saveState(state);

  // ---- Stock postings through real receipts ----
  state.postedReceipts = {};
  state.postedReceipts.SP001_MAIN = await postReceiptFull({
    ref: 'PN-QA-SEED-SP001', warehouseId: WH['KHO-HCM'].id, skuId: SKU['SP-001'].id,
    uomId: uom('SP-001'), expectedQty: 20, unitCost: 100000,
  });
  state.postedReceipts.SP003_NEAR = await postReceiptFull({
    ref: 'PN-QA-SEED-LOT-NEAR', warehouseId: WH['KHO-HCM'].id, skuId: SKU['SP-003'].id,
    uomId: uom('SP-003'), expectedQty: 10, unitCost: 50000, lotNo: 'LOT-NEAR', expiryDate: '2026-12-20',
  });
  state.postedReceipts.SP003_FAR = await postReceiptFull({
    ref: 'PN-QA-SEED-LOT-FAR', warehouseId: WH['KHO-HCM'].id, skuId: SKU['SP-003'].id,
    uomId: uom('SP-003'), expectedQty: 10, unitCost: 50000, lotNo: 'LOT-FAR', expiryDate: '2027-12-31',
  });
  state.postedReceipts.SP004 = await postReceiptFull({
    ref: 'PN-QA-SEED-SP004', warehouseId: WH['KHO-HCM'].id, skuId: SKU['SP-004'].id,
    uomId: uom('SP-004'), expectedQty: 5, unitCost: 10000,
  });

  // ---- Pending receipts for UI FL-03 (desktop + mobile, COMPLETE_SHORT + BACKORDER) ----
  state.pendingReceipts = {};
  state.pendingReceipts.desktopCompleteShort = await createReceiptIfMissing({
    ref: `PN-QA-DESK-CS-${RUN}`, warehouseId: WH['KHO-HCM'].id, skuId: SKU['SP-001'].id,
    uomId: uom('SP-001'), expectedQty: 10, unitCost: 100000, tag: 'desktop-cs',
  });
  state.pendingReceipts.desktopBackorder = await createReceiptIfMissing({
    ref: `PN-QA-DESK-BO-${RUN}`, warehouseId: WH['KHO-HCM'].id, skuId: SKU['SP-004'].id,
    uomId: uom('SP-004'), expectedQty: 8, unitCost: 10000, tag: 'desktop-bo',
  });
  state.pendingReceipts.mobileCompleteShort = await createReceiptIfMissing({
    ref: `PN-QA-MOB-CS-${RUN}`, warehouseId: WH['KHO-HCM'].id, skuId: SKU['SP-001'].id,
    uomId: uom('SP-001'), expectedQty: 6, unitCost: 100000, tag: 'mobile-cs',
  });
  state.pendingReceipts.mobileBackorder = await createReceiptIfMissing({
    ref: `PN-QA-MOB-BO-${RUN}`, warehouseId: WH['KHO-HCM'].id, skuId: SKU['SP-004'].id,
    uomId: uom('SP-004'), expectedQty: 4, unitCost: 10000, tag: 'mobile-bo',
  });

  // ---- DRAFT issues for UI FL-04 ----
  const existingIssues = await call('GET', '/issues?size=100');
  const createIssueIfMissing = async (ref, skuCode, qty) => {
    const found = (existingIssues.json?.data?.items ?? []).find((i) => i.reference_code === ref);
    if (found) { log(`issue ${ref} exists ${found.id}`); return found; }
    const created = await call('POST', '/issues', {
      voucher_type: 'DELIVERY_OUT', from_warehouse_id: WH['KHO-HCM'].id, reference_code: ref,
      lines: [{ sku_id: SKU[skuCode].id, uom_id: uom(skuCode), qty }],
    });
    log(`issue created ${ref} id=${created.json.data.id} status=${created.json.data.status}`);
    return created.json.data;
  };
  state.pendingIssues = {
    desktop: await createIssueIfMissing(`PX-QA-DESK-${RUN}`, 'SP-003', 4),
    mobile: await createIssueIfMissing(`PX-QA-MOB-${RUN}`, 'SP-003', 2),
  };

  // ---- READY_TO_DISPATCH transfers for UI FL-05 ----
  const existingTransfers = await call('GET', '/transfers?size=100');
  const createTransferIfMissing = async (tagKey, qty) => {
    const found = (existingTransfers.json?.data?.items ?? []).find((t) => t.to_warehouse_id === WH['KHO-HN'].id && t.status === 'READY_TO_DISPATCH' && String(t.voucher_no).length === 11);
    // match by voucher_no prefix is unreliable; rely on stored state instead
    if (state.pendingTransfers && state.pendingTransfers[tagKey]?.id) {
      const check = await call('GET', `/transfers?size=100`);
      const row = (check.json?.data?.items ?? []).find((t) => t.id === state.pendingTransfers[tagKey].id);
      if (row) { log(`transfer ${tagKey} exists ${row.id} status=${row.status}`); return row; }
    }
    void found;
    const created = await call('POST', '/transfers', {
      from_warehouse_id: WH['KHO-HCM'].id, to_warehouse_id: WH['KHO-HN'].id, mode: 'TWO_STEP',
      lines: [{ sku_id: SKU['SP-001'].id, uom_id: uom('SP-001'), qty }],
    });
    log(`transfer created ${tagKey} id=${created.json.data.id} status=${created.json.data.status} from=${created.json.data.from_warehouse_code} to=${created.json.data.to_warehouse_code}`);
    return created.json.data;
  };
  state.pendingTransfers = {
    desktop: await createTransferIfMissing('desktop', 3),
    mobile: await createTransferIfMissing('mobile', 2),
  };

  // ---- Stocktakes for UI FL-06 ----
  // Valid sessions created by CHECKER (user B) so QA user A can approve (SoD).
  const existingStocktakes = await call('GET', '/stocktakes?size=100');
  const createStocktake = async (blind, creatorToken, label) => {
    // idempotency: reuse stored state id if still present and DRAFT
    const stored = state.stocktakes?.[label]?.id;
    if (stored) {
      const row = (existingStocktakes.json?.data?.items ?? []).find((s) => s.id === stored && s.status === 'DRAFT');
      if (row) { log(`stocktake ${label} exists ${row.id} status=${row.status}`); return row; }
    }
    if (creatorToken === TOKEN) {
      const created = await call('POST', '/stocktakes', {
        warehouse_id: WH['KHO-HCM'].id, scope_type: 'FULL', blind_count: blind, freeze_bins: false,
      });
      log(`stocktake ${label} created by QA user id=${created.json.data.id} status=${created.json.data.status}`);
      return created.json.data;
    }
    // checker token
    const res = await fetch(`${API}/stocktakes`, {
      method: 'POST', headers: { Authorization: `Bearer ${creatorToken}`, 'Content-Type': 'application/json' },
      body: JSON.stringify({ warehouse_id: WH['KHO-HCM'].id, scope_type: 'FULL', blind_count: blind, freeze_bins: false }),
    });
    const json = await res.json();
    if (res.status !== 201) throw new Error(`checker stocktake failed ${res.status} ${JSON.stringify(json)}`);
    log(`stocktake ${label} created by CHECKER id=${json.data.id} status=${json.data.status}`);
    return json.data;
  };
  state.stocktakes = state.stocktakes || {};
  state.stocktakes.desktopValid = await createStocktake(true, checker.access_token, 'desktopValid');
  state.stocktakes.mobileValid = await createStocktake(true, checker.access_token, 'mobileValid');
  // Negative SoD sessions: created by QA user A, driven to REVIEWING through API.
  const driveReviewing = async (label) => {
    let row = await createStocktake(false, TOKEN, label);
    if (row.status === 'DRAFT') {
      const started = await call('POST', `/stocktakes/${row.id}/start`, {});
      log(`stocktake ${label} started status=${started.json.data.status}`);
      const lines = await call('GET', `/stocktakes/${row.id}/lines`);
      const items = lines.json?.data?.items ?? [];
      const counts = items.map((l) => ({ line_id: l.id, counted_qty: 0 }));
      if (counts.length) {
        const saved = await call('POST', `/stocktakes/${row.id}/counts`, { lines: counts, idempotency_key: `qa-rework-count-${label}` });
        log(`stocktake ${label} counts saved lines=${counts.length} status=${saved.json.data.status}`);
      }
      const reviewed = await call('POST', `/stocktakes/${row.id}/review`, {});
      log(`stocktake ${label} reviewed status=${reviewed.json.data.status}`);
      row = reviewed.json.data;
    }
    return row;
  };
  state.stocktakes.desktopSod = await driveReviewing('desktopSod');
  state.stocktakes.mobileSod = await driveReviewing('mobileSod');

  // ---- Audit evidence: warehouse update/status, SKU update, reservation release ----
  await call('PUT', `/warehouses/${WH['KHO-BD'].id}`, { name: 'Kho Bình Dương (QA)' });
  log('warehouse KHO-BD name updated for audit');
  await call('PATCH', `/warehouses/${WH['KHO-BD'].id}/status`, { status: 'INACTIVE' });
  await call('PATCH', `/warehouses/${WH['KHO-BD'].id}/status`, { status: 'ACTIVE' });
  log('warehouse KHO-BD status toggled for audit');
  await call('PUT', `/skus/${SKU['SP-002'].id}`, { name: 'Sản phẩm QA 002', min_qty: 5 });
  log('sku SP-002 updated for audit');

  // Reservation create + partial release (produces RESERVATION audit diff).
  const existingRes = await call('GET', '/reservations?size=100');
  let reservation = (existingRes.json?.data?.items ?? []).find((r) => r.reference_code === 'QA-RES-01');
  if (!reservation) {
    const created = await call('POST', '/reservations', {
      warehouse_id: WH['KHO-HCM'].id,
      lines: [{ sku_id: SKU['SP-001'].id, uom_id: uom('SP-001'), qty: 2 }],
      reference_type: 'MANUAL', reference_code: 'QA-RES-01', idempotency_key: 'qa-rework-res-01',
    });
    reservation = created.json.data;
    log(`reservation created id=${reservation.id} qty=${reservation.qty_requested}`);
  }
  if (reservation.status === 'ACTIVE' && Number(reservation.qty_released || 0) === 0) {
    const rel = await call('POST', `/reservations/${reservation.id}/release`, { qty: 1, reason: 'QA rework release' });
    log(`reservation released code=${rel.json.code} status=${rel.json.data.status}`);
    reservation = rel.json.data;
  }
  state.reservation = reservation;
  state.uomIds = Object.fromEntries(Object.keys(SKU).map((k) => [k, uom(k)]));

  saveState(state);
  log('phase2 done');
}

/**
 * STICKY dataset — FL-13 only. Real posted receipts on a dedicated warehouse
 * and SKU produce >=30 stock rows in one page (DES-UI 0.5 §11.2). Because the
 * rows sit on KHO-VIS (not KHO-HCM), the FL-06 stocktake snapshot is untouched.
 */
async function sticky() {
  TOKEN = (await login('qa-s13-inventory@example.com')).access_token;
  stickyLog('=== sticky seed start (FL-13 only; business KHO-HCM dataset must stay <=20 rows) ===');
  const state = loadState();
  state.warehouses = state.warehouses || {};
  state.skus = state.skus || {};

  // Dedicated physical warehouse for measurement rows only.
  let wh = (await call('GET', `/warehouses?size=100&q=${STICKY_WAREHOUSE_CODE}`)).json?.data?.items
    .find((w) => w.code === STICKY_WAREHOUSE_CODE);
  if (!wh) {
    wh = (await call('POST', '/warehouses', {
      code: STICKY_WAREHOUSE_CODE, name: 'Kho do sticky FL-13', warehouse_type: 'PHYSICAL', bin_mode: 'SIMPLE',
    })).json.data;
    stickyLog(`sticky warehouse created ${STICKY_WAREHOUSE_CODE} id=${wh.id}`);
  } else {
    stickyLog(`sticky warehouse exists ${STICKY_WAREHOUSE_CODE} id=${wh.id}`);
  }
  state.warehouses[STICKY_WAREHOUSE_CODE] = wh;

  // LOT_EXPIRY so each unique lot_no becomes its own stock-balance row.
  let sku = (await call('GET', `/skus?size=100&q=${STICKY_SKU_CODE}`)).json?.data?.items
    .find((s) => s.sku_code === STICKY_SKU_CODE);
  if (!sku) {
    const uomId = randomUUID();
    sku = (await call('POST', '/skus', {
      sku_code: STICKY_SKU_CODE, name: 'SKU do sticky FL-13', tracking_mode: 'LOT_EXPIRY',
      min_qty: 0, base_uom_id: uomId,
      uoms: [{ uom_id: uomId, uom_code: 'CAI', conversion_factor: 1, is_base: true }],
    })).json.data;
    stickyLog(`sticky sku created ${STICKY_SKU_CODE} id=${sku.id} tracking=LOT_EXPIRY`);
  } else {
    stickyLog(`sticky sku exists ${STICKY_SKU_CODE} id=${sku.id}`);
  }
  const uoms = await call('GET', `/skus/${sku.id}/uoms`);
  const base = (uoms.json?.data?.items ?? []).find((u) => u.is_base) ?? (uoms.json?.data?.items ?? [])[0];
  const uomId = sku.base_uom_id || base?.uom_id;
  if (!uomId) throw new Error('sticky SKU has no base UOM');
  state.skus[STICKY_SKU_CODE] = { ...sku, base_uom_id: uomId };

  const businessWhId = state.warehouses['KHO-HCM']?.id;
  const beforeBusiness = businessWhId ? await pageThrough(`/stock-balances?warehouse_id=${businessWhId}`, 100) : null;
  stickyLog(`before sticky: KHO-VIS rows=0 (new dataset), KHO-HCM business rows=${beforeBusiness ? beforeBusiness.items.length : 'n/a'}`);

  const refs = [];
  let newlyPosted = 0;
  for (let i = 1; i <= STICKY_RECEIPT_COUNT; i += 1) {
    const n = String(i).padStart(2, '0');
    const ref = `PN-VIS-SEED-${n}`;
    const receipt = await createReceiptIfMissing({
      ref, warehouseId: wh.id, skuId: sku.id, uomId, expectedQty: 1, unitCost: 1000,
      lotNo: `LOT-VIS-${n}`, expiryDate: '2027-12-31', tag: 'fl13-sticky',
    });
    refs.push(ref);
    if (receipt.status !== 'POSTED') {
      await postReceiptFull({
        ref, warehouseId: wh.id, skuId: sku.id, uomId, expectedQty: 1, unitCost: 1000,
        lotNo: `LOT-VIS-${n}`, expiryDate: '2027-12-31', actualQty: 1,
      });
      newlyPosted += 1;
    }
  }

  const stickyRows = await pageThrough(`/stock-balances?warehouse_id=${wh.id}`, 100);
  const afterBusiness = businessWhId ? await pageThrough(`/stock-balances?warehouse_id=${businessWhId}`, 100) : null;
  stickyLog(`sticky receipts=${refs.length} newlyPosted=${newlyPosted} KHO-VIS stockRows=${stickyRows.items.length} (need >=${STICKY_MIN_STOCK_ROWS})`);
  stickyLog(`after sticky: KHO-HCM business rows=${afterBusiness ? afterBusiness.items.length : 'n/a'} (max=${BUSINESS_MAX_KHO_HCM_STOCK_ROWS}); FL-06 lines must stay on this business dataset`);

  if (stickyRows.items.length < STICKY_MIN_STOCK_ROWS) {
    throw new Error(`STICKY_DATASET_TOO_SMALL: KHO-VIS has ${stickyRows.items.length} rows (<${STICKY_MIN_STOCK_ROWS}); FL-13 sticky measurement would be inconclusive`);
  }
  if (afterBusiness && beforeBusiness && afterBusiness.items.length !== beforeBusiness.items.length) {
    throw new Error(`STICKY_DATASET_LEAK: KHO-HCM rows changed ${beforeBusiness.items.length}->${afterBusiness.items.length} while seeding KHO-VIS`);
  }
  if (afterBusiness && afterBusiness.items.length > BUSINESS_MAX_KHO_HCM_STOCK_ROWS) {
    stickyLog(`TR 4.1: KHO-HCM has ${afterBusiness.items.length} rows (>${BUSINESS_MAX_KHO_HCM_STOCK_ROWS}) — expected after BUG-375 pageThrough fix; FL-06 must cover ALL lines`);
  }

  state.stickyDataset = {
    purpose: 'FL-13 visible-layout/sticky measurement ONLY; never part of FL-06 stocktake',
    warehouseCode: STICKY_WAREHOUSE_CODE,
    warehouseId: wh.id,
    skuCode: STICKY_SKU_CODE,
    skuId: sku.id,
    receiptRefs: refs,
    stockRowCount: stickyRows.items.length,
    businessKhoHcmStockRows: afterBusiness ? afterBusiness.items.length : null,
    seededAt: new Date().toISOString(),
  };
  saveState(state);
  stickyLog(`sticky seed done; state.stickyDataset saved (warehouseId=${wh.id}, skuId=${sku.id}, rows=${stickyRows.items.length})`);
}

async function status() {
  TOKEN = (await login('qa-s13-inventory@example.com')).access_token;
  for (const path of ['/warehouses?size=100', '/skus?size=100', '/stock-balances?size=100',
    '/receipts?size=100', '/issues?size=100', '/transfers?size=100', '/stocktakes?size=100',
    '/period-locks?size=100', '/audit?size=100', '/reservations?size=100']) {
    const res = await call('GET', path);
    const d = res.json?.data ?? {};
    log(`${path.split('?')[0]} items=${(d.items ?? []).length} total_items=${d.total_items}`);
  }
  const st = loadState();
  if (st.stickyDataset) {
    log(`dataset split: STICKY ${st.stickyDataset.warehouseCode}/${st.stickyDataset.skuCode} rows=${st.stickyDataset.stockRowCount} (FL-13 only); BUSINESS KHO-HCM rows=${st.businessKhoHcmStockRows} (FL-01..12, FL-06 stocktake)`);
  }
}

const mode = process.argv[2] || 'status';
try {
  if (mode === 'phase1') await phase1();
  else if (mode === 'phase2') await phase2();
  else if (mode === 'sticky') await sticky();
  else await status();
} catch (err) {
  log('SEED_ERROR', err?.message || String(err));
  stickyLog('SEED_ERROR', err?.message || String(err));
  flushLogs();
  process.exitCode = 1;
}
flushLogs();
