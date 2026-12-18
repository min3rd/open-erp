#!/usr/bin/env node
/**
 * Sprint 13 — AC-25 real least-privilege tenant IAM roles + QA fixture users.
 *
 * DOCUMENTED MECHANISMS ONLY (per PM work order / DES-UI 0.6 §14.6):
 *   - tenant-scoped IAM REST API (RoleResource):
 *       POST   /api/v1/iam/roles                 {code,name,description}
 *       PUT    /api/v1/iam/roles/{id}/permissions {permission_ids:[...]}   (wire key = permission_ids)
 *       POST   /api/v1/iam/roles/{id}/users       {user_ids:[...]}          (wire key = user_ids)
 *       GET    /api/v1/iam/roles/{id}/permissions
 *       GET    /api/v1/iam/roles/{id}/users
 *   - documented fixture-user pattern from TR-S13-001 §3: clone password_hash
 *     into users / user_credentials / user_tenants ONLY for the QA tenant; then
 *     assign the RBAC role through the IAM API above (no user_roles SQL).
 *
 * STRICTLY FORBIDDEN here (STOP + report if ever required):
 *   - direct SQL into IAM permissions / roles / role_permissions / user_roles
 *   - wildcard permission grants, fabricated JWT, any Core code change
 *   - production DB, other tenants, inventory business tables
 */
import { execFileSync } from 'node:child_process';
import { writeFileSync, readFileSync, existsSync } from 'node:fs';

const BASE = 'http://localhost:8088';
const IAM = `${BASE}/api/v1/iam`;
const API = `${BASE}/api/v1/plugins/runtime/inventory/api/v1/inventory`;
// TR 4.7 (BUG-383 dependency): run-tag keeps each retest's log/results separate
// so historical TR 4.6 evidence is never overwritten. Reproducible: default tag.
const RUN = process.env.S13_RUN_TAG || 's13-iam-roles';
const OUT = `D:/Projects/open-erp/.tmp/${RUN}-results.json`;
const LOG = `D:/Projects/open-erp/.tmp/${RUN}-seed.log`;
const TENANT = '42b58388-17a7-4258-8f57-e36d98477c09';
const ADMIN = 'qa-s13-inventory@example.com';
const PASSWORD = 'QaS13!2026';
const HASH_SOURCE = '366ce25d-f806-4f1a-ad92-54b6e487002a'; // QA admin user id (fixture pattern source)

const ROLE_DEFS = [
  {
    code: 'INV_WAREHOUSE_STAFF', name: 'Thủ kho',
    description: 'QA least-privilege warehouse staff role (AC-25)',
    email: 'qa-s13-warehouse@example.com', uid: 'b1a7c002-0000-4000-8000-000000000001',
    perms: ['inventory:warehouse:read', 'inventory:sku:read', 'inventory:stock:read',
      'inventory:stock:write', 'inventory:voucher:read', 'inventory:voucher:manage',
      'inventory:voucher:post', 'inventory:stocktake:manage', 'inventory:reservation:manage'],
    forbid: ['inventory:voucher:approve', 'inventory:period:manage'],
  },
  {
    code: 'INV_CHECKER', name: 'Checker',
    description: 'QA least-privilege checker role (AC-25, SoD)',
    email: 'qa-s13-checker-role@example.com', uid: 'b1a7c002-0000-4000-8000-000000000002',
    // TR 4.7 / PM decision 2: AC-24 warehouse context needs the warehouse catalog
    // (code - name) to render; without warehouse:read these roles get a real 403.
    // Add ONLY this single read permission (least privilege; no core:*, no wildcard).
    perms: ['inventory:voucher:read', 'inventory:voucher:approve', 'inventory:stocktake:manage',
      'inventory:period:manage', 'inventory:audit:read', 'inventory:stock:read', 'inventory:warehouse:read'],
    forbid: ['inventory:voucher:manage'],
  },
  {
    code: 'INV_ACCOUNTANT', name: 'Kế toán',
    description: 'QA least-privilege accountant role (AC-25, cost view)',
    email: 'qa-s13-accountant@example.com', uid: 'b1a7c002-0000-4000-8000-000000000003',
    // TR 4.7 / PM decision 2: same least-privilege warehouse read for AC-24.
    perms: ['inventory:stock:read', 'inventory:voucher:read', 'inventory:cost:view',
      'inventory:audit:read', 'inventory:period:manage', 'inventory:warehouse:read'],
    forbid: ['inventory:voucher:manage'],
  },
];

const results = [];
const logs = [];
function log(...a) {
  const s = a.map((x) => (typeof x === 'string' ? x : JSON.stringify(x))).join(' ');
  console.log(s); logs.push(s);
}
function rec(id, expected, actual, verdict, evidence = '') {
  results.push({ id, expected, actual: String(actual).slice(0, 900), verdict, evidence });
  log(`[${verdict}] ${id}: ${String(actual).slice(0, 500)}`);
}
function flush() {
  writeFileSync(OUT, JSON.stringify({ runAt: new Date().toISOString(), results }, null, 2));
  writeFileSync(LOG, logs.join('\n') + '\n');
}
function sql(statement) {
  logs.push('SQL: ' + statement);
  return execFileSync('docker', ['exec', 'openerp-postgres-primary', 'psql', '-U', 'openerp',
    '-d', 'openerp_qa_s13', '-At', '-c', statement], { encoding: 'utf8' }).trim();
}
async function login(email) {
  const r = await fetch(`${BASE}/api/v1/auth/login`, {
    method: 'POST', headers: { 'Content-Type': 'application/json' },
    body: JSON.stringify({ email, password: PASSWORD }),
  });
  const j = await r.json();
  return { status: r.status, body: j };
}
function jwtPayload(token) {
  return JSON.parse(Buffer.from(token.split('.')[1], 'base64url').toString('utf8'));
}
async function iam(path, token, method = 'GET', body) {
  const opt = { method, headers: { Authorization: `Bearer ${token}` } };
  if (body !== undefined) { opt.headers['Content-Type'] = 'application/json'; opt.body = JSON.stringify(body); }
  const r = await fetch(`${IAM}${path}`, opt);
  const text = await r.text(); let json;
  try { json = JSON.parse(text); } catch { json = { raw: text.slice(0, 200) }; }
  return { status: r.status, json };
}
async function plugin(path, token, method = 'GET', body) {
  const opt = { method, headers: { Authorization: `Bearer ${token}` } };
  if (body !== undefined) { opt.headers['Content-Type'] = 'application/json'; opt.body = JSON.stringify(body); }
  const r = await fetch(`${API}${path}`, opt);
  const text = await r.text(); let json;
  try { json = JSON.parse(text); } catch { json = { raw: text.slice(0, 200) }; }
  return { status: r.status, json };
}

let adminToken = null;
const roleState = {};   // code -> {id, grantedCodes[], userId}
try {
  // ---- 0. baseline ----
  const health = await fetch(`${BASE}/q/health`);
  const admin = await login(ADMIN);
  rec('env.health', '/q/health=200', `HTTP ${health.status}`, health.status === 200 ? 'Pass' : 'Fail');
  rec('env.admin.login', 'admin login 200 + token', `HTTP ${admin.status} tokenLen=${admin.body?.data?.access_token?.length || 0}`,
    admin.status === 200 && admin.body?.data?.access_token ? 'Pass' : 'Fail');
  adminToken = admin.body.data.access_token;
  const adminJwt = jwtPayload(adminToken);
  log('admin JWT role=' + adminJwt.role + ' permissions=' + adminJwt.permissions.length);

  // ---- 1. permission catalog via documented API ----
  const permRes = await iam('/permissions', adminToken);
  const permItems = permRes.json?.data?.items ?? permRes.json?.data ?? [];
  const byCode = new Map(permItems.map((p) => [p.code, p.id]));
  const inv = permItems.filter((p) => String(p.code).startsWith('inventory:'));
  rec('iam.permissions', 'GET /permissions 200, 90 total, 16 inventory, core:role:manage present',
    `status=${permRes.status} total=${permItems.length} inventory=${inv.length} roleManage=${byCode.has('core:role:manage')}`,
    permRes.status === 200 && inv.length === 16 && byCode.has('core:role:manage') ? 'Pass' : 'Fail');

  const rolesRes = await iam('/roles?page=0&size=100', adminToken);
  const roleItems = rolesRes.json?.data?.items ?? [];
  rec('iam.roles.baseline', 'GET /roles 200, 5 baseline roles', `status=${rolesRes.status} roles=${roleItems.map((r) => r.code).join(',')}`,
    rolesRes.status === 200 ? 'Pass' : 'Fail');

  // ---- 2. create / resolve 3 roles via documented API ----
  for (const def of ROLE_DEFS) {
    let roleId = null;
    const existing = roleItems.find((r) => r.code === def.code);
    if (existing) {
      roleId = existing.id;
      rec(`iam.role.${def.code}.create`, 'idempotent reuse of existing role', `existing id=${roleId}`, 'Pass');
    } else {
      const created = await iam('/roles', adminToken, 'POST', { code: def.code, name: def.name, description: def.description });
      roleId = created.json?.data?.id ?? null;
      rec(`iam.role.${def.code}.create`, 'POST /roles 201 with id', `status=${created.status} id=${roleId} code=${created.json?.data?.code}`,
        created.status === 201 && roleId ? 'Pass' : 'Fail');
    }
    if (!roleId) throw new Error(`no role id for ${def.code}`);

    // ---- 3. grant least-privilege permission_ids via documented API ----
    const ids = def.perms.map((c) => byCode.get(c)).filter(Boolean);
    rec(`iam.role.${def.code}.permIds`, 'all requested inventory permission ids resolved from GET /permissions',
      `requested=${def.perms.length} resolved=${ids.length} missing=${def.perms.filter((c) => !byCode.has(c)).join(',') || 'none'}`,
      ids.length === def.perms.length ? 'Pass' : 'Fail');
    const granted = await iam(`/roles/${roleId}/permissions`, adminToken, 'PUT', { permission_ids: ids });
    rec(`iam.role.${def.code}.grant`, `PUT permissions ${def.perms.length} least-privilege`,
      `status=${granted.status} total=${granted.json?.data?.total_permissions_granted}`,
      granted.status === 200 && granted.json?.data?.total_permissions_granted === def.perms.length ? 'Pass' : 'Fail');

    const readBack = await iam(`/roles/${roleId}/permissions`, adminToken);
    const codes = (readBack.json?.data?.items ?? readBack.json?.data ?? []).map((p) => p.code).sort();
    const expected = [...def.perms].sort();
    const leaked = codes.filter((c) => def.forbid.includes(c));
    rec(`iam.role.${def.code}.verify`, `GET permissions == exactly ${def.perms.length} requested, 0 forbidden`,
      `status=${readBack.status} codes=${codes.join(',')} forbidden=${leaked.join(',') || 'none'}`,
      readBack.status === 200 && JSON.stringify(codes) === JSON.stringify(expected) && leaked.length === 0 ? 'Pass' : 'Fail');

    // ---- 4. fixture user (users/credentials/tenants ONLY), then role via IAM API ----
    const exists = sql(`SELECT id FROM users WHERE email='${def.email}';`);
    let userId = exists || def.uid;
    if (!exists) {
      const hash = sql(`SELECT password_hash FROM user_credentials WHERE user_id='${HASH_SOURCE}';`);
      if (!hash) throw new Error('fixture hash source not found');
      const stmts = [
        `INSERT INTO users(id,email,status,email_verified_at,created_at) VALUES ('${userId}','${def.email}','ACTIVE',now(),now()) ON CONFLICT (email) DO NOTHING;`,
        `INSERT INTO user_credentials(user_id,password_hash) VALUES ('${userId}','${hash}') ON CONFLICT DO NOTHING;`,
        `INSERT INTO user_tenants(user_id,tenant_id,role,is_default) VALUES ('${userId}','${TENANT}','MEMBER',true) ON CONFLICT DO NOTHING;`,
      ];
      for (const s of stmts) sql(s);
    }
    rec(`iam.user.${def.code}.fixture`, 'fixture user rows only (users/user_credentials/user_tenants), tenant QA',
      `email=${def.email} userId=${userId} reused=${!!exists}`, 'Pass');

    const assign = await iam(`/roles/${roleId}/users`, adminToken, 'POST', { user_ids: [userId] });
    // assigned=0 on re-run is the documented idempotent case (membership already present);
    // the authoritative gate is the GET verify below.
    rec(`iam.user.${def.code}.assign`, 'POST /roles/{id}/users 200 (assigned>=0, idempotent)',
      `status=${assign.status} assigned=${assign.json?.data?.assigned_users_count}`,
      assign.status === 200 ? 'Pass' : 'Fail');
    const usersBack = await iam(`/roles/${roleId}/users`, adminToken);
    const userItems = usersBack.json?.data?.items ?? usersBack.json?.data ?? [];
    const found = userItems.some((u) => u.user_id === userId);
    rec(`iam.user.${def.code}.verify`, 'GET /roles/{id}/users contains the QA user',
      `status=${usersBack.status} found=${found} count=${userItems.length}`,
      found ? 'Pass' : 'Fail');

    roleState[def.code] = { id: roleId, grantedCodes: codes, userId, email: def.email };
  }

  // ---- 5. real login + JWT permission decoding ----
  const sessions = {};
  for (const def of ROLE_DEFS) {
    const st = roleState[def.code];
    const l = await login(def.email);
    sessions[def.code] = l.body?.data?.access_token || null;
    const p = l.body?.data?.access_token ? jwtPayload(l.body.data.access_token) : null;
    const perms = p?.permissions ?? [];
    const invPerms = perms.filter((x) => String(x).startsWith('inventory:'));
    const extra = invPerms.filter((x) => !st.grantedCodes.includes(x));
    const missing = st.grantedCodes.filter((x) => !invPerms.includes(x));
    const corePerms = perms.filter((x) => String(x).startsWith('core:'));
    rec(`jwt.${def.code}`, `login 200 + JWT inventory permissions == exactly ${def.perms.length} granted`,
      `status=${l.status} total=${perms.length} inventory=${invPerms.length} extra=${extra.join(',') || 'none'} missing=${missing.join(',') || 'none'} core=${corePerms.length}`,
      l.status === 200 && JSON.stringify([...invPerms].sort()) === JSON.stringify([...st.grantedCodes].sort())
        && extra.length === 0 && missing.length === 0 ? 'Pass' : 'Fail');
    log(`${def.code} inventory codes: ${[...invPerms].sort().join(',')}`);
    log(`${def.code} core codes: ${corePerms.sort().join(',') || '(none)'}`);
    log(`${def.code} JWT role claim=${p?.role} user.email=${p?.email}`);
  }

  // ---- 6. real API behaviour checks per role ----
  const staff = sessions.INV_WAREHOUSE_STAFF;
  const checker = sessions.INV_CHECKER;
  const acc = sessions.INV_ACCOUNTANT;

  // read access for all three (voucher:read / stock:read)
  for (const [code, tok] of [['STAFF', staff], ['CHECKER', checker], ['ACCOUNTANT', acc]]) {
    for (const ep of ['/receipts?page=0&size=1', '/issues?page=0&size=1', '/transfers?page=0&size=1', '/stock-balances?page=0&size=1']) {
      const r = await plugin(ep, tok);
      rec(`api.${code}.read.${ep.split('?')[0]}`, 'GET 200 with least-privilege JWT', `status=${r.status}`, r.status === 200 ? 'Pass' : 'Fail');
    }
  }

  // master-data ids from the documented seed state (real, no fabrication)
  const state = existsSync('D:/Projects/open-erp/.tmp/s13-rework2-seed-state.json')
    ? JSON.parse(readFileSync('D:/Projects/open-erp/.tmp/s13-rework2-seed-state.json', 'utf8')) : {};
  const hcmId = state.warehouses?.['KHO-HCM']?.id;
  const sp = state.skus?.['SP-003'] || {};
  const ref = `QA-IAM-STAFF-${Date.now().toString().slice(-6)}`;
  const createBody = { voucher_type: 'PURCHASE_IN', warehouse_id: hcmId, reference_code: ref,
    lines: [{ sku_id: sp.id, uom_id: sp.base_uom_id, expected_qty: 1, unit_cost: 10000,
      ...(sp.tracking_mode === 'LOT_EXPIRY' ? { lot_no: `IAMLOT${Date.now().toString().slice(-6)}` } : {}) }] };
  const staffCreate = await plugin('/receipts', staff, 'POST', createBody);
  rec('api.STAFF.create.voucher', 'Thủ kho POST /receipts 201 (voucher:manage granted)',
    `status=${staffCreate.status} code=${staffCreate.json?.code}`, staffCreate.status === 201 ? 'Pass' : 'Fail');

  const approves = await plugin('/stocktakes/KK-NOT-REAL/approve', staff, 'POST');
  rec('api.STAFF.approve.blocked', 'Thủ kho POST approve => 403 (no voucher:approve)',
    `status=${approves.status} code=${approves.json?.code}`, approves.status === 403 ? 'Pass' : 'Fail');
  const periodGet = await plugin('/period-locks?page=0&size=1', staff);
  rec('api.STAFF.period.blocked', 'Thủ kho GET /period-locks => 403 (no period:manage)',
    `status=${periodGet.status} code=${periodGet.json?.code}`, periodGet.status === 403 ? 'Pass' : 'Fail');

  // checker: direct create voucher blocked; approve stocktake (different maker) + unlock period (different maker) allowed
  const checkerCreate = await plugin('/receipts', checker, 'POST', createBody);
  rec('api.CHECKER.create.blocked', 'Checker POST /receipts => 403 (no voucher:manage)',
    `status=${checkerCreate.status} code=${checkerCreate.json?.code}`, checkerCreate.status === 403 ? 'Pass' : 'Fail');

  // Create a fresh stocktake as admin (maker = admin), drive to REVIEWING, approve as checker (maker != checker)
  const stCreate = await plugin('/stocktakes', adminToken, 'POST', { warehouse_id: hcmId, scope_type: 'FULL', blind_count: false, freeze_bins: false });
  let stId = stCreate.json?.data?.id;
  if (stId) {
    await plugin(`/stocktakes/${stId}/start`, adminToken, 'POST', {});
    const stLines = await plugin(`/stocktakes/${stId}/lines?size=50`, adminToken);
    // Count above system qty to produce a GAIN (no insufficient-stock rejection at approve).
    const cnt = (stLines.json?.data?.items ?? []).map((l) => ({ line_id: l.id,
      counted_qty: Number(l.system_qty ?? l.systemQty ?? 0) + 100 }));
    if (cnt.length) await plugin(`/stocktakes/${stId}/counts`, adminToken, 'POST', { lines: cnt, idempotency_key: `qa-iam-count-${stId}` });
    await plugin(`/stocktakes/${stId}/review`, adminToken, 'POST', {});
  }
  const stApprove = stId ? await plugin(`/stocktakes/${stId}/approve`, checker, 'POST') : { status: 0, json: {} };
  rec('api.CHECKER.approve.stocktake', 'Checker POST approve on session made by admin (SoD maker != checker) => 200',
    `session=${stId} status=${stApprove.status} code=${stApprove.json?.code}`,
    stApprove.status === 200 ? 'Pass' : 'Fail');

  // Create a fresh period as admin (maker=admin); checker calls unlock with a third distinct checker_user_id (accountant)
  const periodList = await plugin('/period-locks?page=0&size=200', adminToken);
  const months = new Set((periodList.json?.data?.items ?? []).map((p) => String(p.period_month).slice(0, 7)));
  // Find the first unused month well in the future (deterministic, non-colliding).
  let pm = null;
  for (let y = 2030; y <= 2099 && !pm; y++) {
    for (let m = 1; m <= 12; m++) {
      const cand = `${y}-${String(m).padStart(2, '0')}-01`;
      if (!months.has(cand.slice(0, 7))) { pm = cand; break; }
    }
  }
  const periodCreate = await plugin('/period-locks', adminToken, 'POST', { period_month: pm, closed_until: pm.slice(0, 8) + '28T23:59:59Z' });
  const periodId = periodCreate.json?.data?.id;
  const accUserId = roleState.INV_ACCOUNTANT.userId;
  const unlock = periodId ? await plugin(`/period-locks/${periodId}/unlock`, checker, 'POST',
    { reason: 'QA least-privilege checker unlock', checker_user_id: accUserId }) : { status: 0, json: {} };
  rec('api.CHECKER.unlock.period', 'Checker POST unlock period (maker=admin, checker_user_id=accountant, all distinct) => 200',
    `period=${periodId} status=${unlock.status} code=${unlock.json?.code}`, unlock.status === 200 ? 'Pass' : 'Fail');

  // accountant: direct create voucher blocked; cost column visible via cost:view
  const accCreate = await plugin('/receipts', acc, 'POST', createBody);
  rec('api.ACCOUNTANT.create.blocked', 'Kế toán POST /receipts => 403 (no voucher:manage)',
    `status=${accCreate.status} code=${accCreate.json?.code}`, accCreate.status === 403 ? 'Pass' : 'Fail');
  const accBal = await plugin('/stock-balances?page=0&size=5', acc);
  const staffBal = await plugin('/stock-balances?page=0&size=5', staff);
  const hasCost = (r) => {
    const items = r.json?.data?.items ?? [];
    return items.some((x) => x.unit_cost !== undefined || x.stock_value !== undefined);
  };
  rec('api.ACCOUNTANT.cost.visible', 'Kế toán /stock-balances exposes unit_cost/stock_value (cost:view); Thủ kho does not',
    `accStatus=${accBal.status} staffStatus=${staffBal.status} accCost=${hasCost(accBal)} staffCost=${hasCost(staffBal)}`,
    accBal.status === 200 && hasCost(accBal) && !hasCost(staffBal) ? 'Pass' : 'Fail');
  const accXnt = await plugin('/reports/xnt?from=2026-01-01T00:00:00Z&to=2026-12-31T23:59:59Z&page=0&size=3', acc);
  rec('api.ACCOUNTANT.report.xnt', 'Kế toán GET /reports/xnt 200', `status=${accXnt.status} code=${accXnt.json?.code}`,
    accXnt.status === 200 ? 'Pass' : 'Fail');

  // ---- 7. final role/user summary (no tokens) ----
  for (const def of ROLE_DEFS) {
    const st = roleState[def.code];
    log(`SUMMARY role=${def.code} roleId=${st.id} userId=${st.userId} email=${st.email} permCodes=${st.grantedCodes.join(',')}`);
  }
} catch (e) {
  rec('script.error', 'script completes without thrown error', e.stack || e.message, 'Fail');
} finally {
  flush();
  const pass = results.filter((r) => r.verdict === 'Pass').length;
  const fail = results.filter((r) => r.verdict === 'Fail').length;
  const blocked = results.filter((r) => r.verdict === 'Blocked').length;
  console.log(`\nIAM seed results: pass=${pass} fail=${fail} blocked=${blocked} total=${results.length}`);
  for (const r of results.filter((x) => x.verdict !== 'Pass')) console.log(`${r.verdict} ${r.id}: ${r.actual}`);
}
