#!/usr/bin/env node
/**
 * Sprint 13 scope delta — API / IAM fixture / tenant-isolation / static checks.
 * Read-only against business tables. The only writes are QA fixture users in
 * users/user_credentials/user_tenants/user_roles (documented, logged), never
 * production and never inventory business data.
 */
import { execFileSync } from 'node:child_process';
import { writeFileSync, readFileSync, existsSync } from 'node:fs';

const BASE = 'http://localhost:8088';
const API = `${BASE}/api/v1/plugins/runtime/inventory/api/v1/inventory`;
const OUT = 'D:/Projects/open-erp/.tmp/s13-scope-delta-api-results.json';
const LOG = 'D:/Projects/open-erp/.tmp/s13-scope-delta-api.log';
const TENANT = '42b58388-17a7-4258-8f57-e36d98477c09';
const S13_ADMIN = 'qa-s13-inventory@example.com';
const S13_CHECKER = 'qa-s13-checker@example.com';
const STAFF_EMAIL = 'qa-s13-staff@example.com';
const PASSWORD = 'QaS13!2026';
const results = [];
const logs = [];
function rec(id, expected, actual, verdict, evidence = '') {
  results.push({ id, expected, actual, verdict, evidence });
  logs.push(`[${verdict}] ${id}: ${String(actual).slice(0, 300)}`);
}
function flush() { writeFileSync(OUT, JSON.stringify(results, null, 2)); writeFileSync(LOG, logs.join('\n') + '\n'); }
function sql(statement) {
  const cmd = ['exec', 'openerp-postgres-primary', 'psql', '-U', 'openerp', '-d', 'openerp_qa_s13', '-At', '-c', statement];
  logs.push('SQL: ' + statement);
  return execFileSync('docker', cmd, { encoding: 'utf8' }).trim();
}
async function login(email) {
  const r = await fetch(`${BASE}/api/v1/auth/login`, {
    method: 'POST', headers: { 'Content-Type': 'application/json' },
    body: JSON.stringify({ email, password: PASSWORD }),
  });
  const j = await r.json();
  return { status: r.status, body: j };
}
async function call(path, token, extra = {}) {
  const r = await fetch(`${API}${path}`, { headers: { Authorization: `Bearer ${token}`, ...extra } });
  const text = await r.text(); let json = null;
  try { json = JSON.parse(text); } catch { json = { raw: text.slice(0, 200) }; }
  return { status: r.status, json };
}

const health = await fetch(`${BASE}/q/health`);
rec('env.health', '/q/health = 200', `HTTP ${health.status}`, health.status === 200 ? 'Pass' : 'Fail');
const admin = await login(S13_ADMIN);
rec('env.login.admin', 'login 200 + access_token', `HTTP ${admin.status}, tokenLen=${admin.body?.data?.access_token?.length || 0}`,
  admin.status === 200 && admin.body?.data?.access_token ? 'Pass' : 'Fail');
const token = admin.body.data.access_token;

/* --- AC-24 enrichment additive in REAL API response (post-redeploy) --- */
const checks = [
  ['receipts', 'to_warehouse_name'],
  ['issues', 'from_warehouse_name'],
  ['transfers', 'from_warehouse_name'],
  ['stocktakes', 'warehouse_code'],
];
for (const [ep, field] of checks) {
  const r = await call(`/${ep}?page=0&size=3`, token);
  const items = r.json?.data?.items ?? [];
  const hit = items.find((x) => x[field] !== undefined && x[field] !== null);
  rec(`ac24.api.${ep}`, `${field} present, value is name/code not UUID`,
    `status=${r.status} items=${items.length} ${field}=${JSON.stringify(hit?.[field] ?? null)}`,
    r.status === 200 && hit && !(typeof hit[field] === 'string' && /^[0-9a-f-]{36}$/i.test(hit[field])) ? 'Pass' : 'Fail',
    `.tmp/s13-scope-delta-api-after.json`);
}
/* Transfer from/to distinct */
{
  const r = await call('/transfers?page=0&size=20', token);
  const rows = (r.json?.data?.items ?? []).filter((x) => x.from_warehouse_code && x.to_warehouse_code);
  const distinct = rows.filter((x) => x.from_warehouse_code !== x.to_warehouse_code);
  rec('ac24.transfer.distinct', 'from/to codes distinct and named', `rows=${rows.length} distinct=${distinct.length} sample=${distinct[0] ? distinct[0].from_warehouse_code + '->' + distinct[0].to_warehouse_code : 'none'}`,
    distinct.length > 0 ? 'Pass' : 'Fail');
}
/* warehouse_id filter + pageThrough: every row belongs to selected warehouse */
{
  const wh = await call('/warehouses?page=0&size=50', token);
  const hcm = (wh.json?.data?.items ?? []).find((w) => w.code === 'KHO-HCM');
  if (!hcm) rec('ac24.wh.lookup', 'KHO-HCM warehouse found', 'not found', 'Fail');
  else {
    let page = 0, pages = 1, seen = 0, wrong = 0;
    do {
      const r = await call(`/receipts?page=${page}&size=100&warehouse_id=${hcm.id}`, token);
      const d = r.json?.data ?? {};
      // System STOCKTAKE_GAIN vouchers carry from_warehouse_code only (no
      // warehouse_code column) — both forms must resolve to the chosen warehouse.
      for (const it of (d.items ?? [])) {
        seen += 1;
        const wh = it.warehouse_code || it.from_warehouse_code || it.to_warehouse_code;
        if (wh !== 'KHO-HCM') wrong += 1;
      }
      pages = Math.max(1, Number(d.total_pages ?? 1)); page += 1;
    } while (page < pages && page < 12);
    rec('ac24.pageThrough', 'pageThrough all pages, 0 wrong-warehouse rows', `pages=${pages} rows=${seen} wrong=${wrong}`,
      pages > 1 && seen > 100 && wrong === 0 ? 'Pass' : 'Fail');
  }
}

/* --- 4 response templates + tenant isolation --- */
{
  const single = await call('/warehouses?page=0&size=1', token);
  const j = single.json ?? {};
  const paged = j.data ?? {};
  const okSingle = j.success === true && typeof j.code === 'string' && /^[A-Z0-9_]+$/.test(j.code);
  const okPaged = ['items', 'page', 'size', 'total_items', 'total_pages'].every((k) => k in paged);
  rec('api.templates.single+paged', 'single/paginated envelopes have code/items/total_items', `code=${j.code} keys=${Object.keys(paged).join(',')}`,
    okSingle && okPaged ? 'Pass' : 'Fail');
  const list = await call('/warehouses?page=0&size=1', token);
  rec('api.code.upperSnake', 'code UPPER_SNAKE_CASE', String(list.json?.code), /^[A-Z][A-Z0-9_]*$/.test(String(list.json?.code)) ? 'Pass' : 'Fail');
  /* client-supplied tenant id must be ignored (no tenant data leak / override) */
  const normal = await call('/warehouses?page=0&size=3', token);
  const spoof = await call('/warehouses?page=0&size=3', token, { 'X-Tenant-Id': '00000000-0000-0000-0000-000000000000', 'X-TenantID': 'bogus' });
  const a = (normal.json?.data?.items ?? []).map((x) => x.id).sort().join(',');
  const b = (spoof.json?.data?.items ?? []).map((x) => x.id).sort().join(',');
  rec('ac01.tenantHeaderIgnored', 'spoofed tenant headers do not change data', `sameIds=${a === b} status=${spoof.status} items=${(spoof.json?.data?.items ?? []).length}`,
    spoof.status === 200 && a === b && a.length > 0 ? 'Pass' : 'Fail');
  const anon = await fetch(`${API}/warehouses?page=0&size=1`);
  rec('ac01.noToken', ' anonymous inventory call rejected', `HTTP ${anon.status}`, anon.status === 401 || anon.status === 403 ? 'Pass' : 'Fail');
}

/* --- AC-25: real permission inventory (no faking) --- */
{
  const permCodes = sql("SELECT code FROM permissions WHERE domain='inventory' ORDER BY code;").split('\n').filter(Boolean);
  const need = ['inventory:voucher:manage', 'inventory:voucher:post', 'inventory:voucher:approve', 'inventory:stocktake:manage',
    'inventory:cost:view', 'inventory:period:manage', 'inventory:audit:read'];
  const missing = need.filter((x) => !permCodes.includes(x));
  rec('ac25.perm.manifest', 'plugin.json permission codes exist in Core RBAC', `dbInventoryPerms=${permCodes.length} missing=${missing.join(',') || 'none'}`,
    missing.length === 0 && permCodes.length === 16 ? 'Pass' : 'Fail');
  const users = sql("SELECT u.email||':'||COALESCE(r.name,'NONE') FROM users u LEFT JOIN user_roles ur ON ur.user_id=u.id LEFT JOIN roles r ON r.id=ur.role_id WHERE u.email LIKE 'qa-s13-%' ORDER BY u.email;").split('\n').filter(Boolean);
  rec('ac25.fixture.users', 'existing QA users and real roles', users.join(' | '), 'Blocked');
  const rolesWithInv = sql("SELECT r.name||'='||count(*) FILTER (WHERE p.code LIKE 'inventory:%') FROM roles r LEFT JOIN role_permissions rp ON rp.role_id=r.id LEFT JOIN permissions p ON p.id=rp.permission_id GROUP BY r.name ORDER BY r.name;").split('\n').filter(Boolean);
  rec('ac25.roles.inventory', 'non-admin business roles with inventory permissions', rolesWithInv.join(' | '),
    rolesWithInv.some((x) => /^(Staff|Viewer|General Manager)=[1-9]/.test(x)) ? 'Pass' : 'Blocked');
}

/* Seed ONLY fixture user (no business tables), then verify real 403 gate. */
try {
  const exists = sql(`SELECT id FROM users WHERE email='${STAFF_EMAIL}';`);
  let staffId = exists;
  if (!staffId) {
    staffId = 'c0a1b2d3-4e5f-4a6b-8c9d-0e1f2a3b4c5d';
    const hash = sql("SELECT password_hash FROM user_credentials WHERE user_id='366ce25d-f806-4f1a-ad92-54b6e487002a';");
    const stmts = [
      `INSERT INTO users(id,email,status,email_verified_at,created_at) VALUES ('${staffId}','${STAFF_EMAIL}','ACTIVE',now(),now()) ON CONFLICT (email) DO NOTHING;`,
      `INSERT INTO user_credentials(user_id,password_hash) VALUES ('${staffId}','${hash}') ON CONFLICT DO NOTHING;`,
      `INSERT INTO user_tenants(user_id,tenant_id,role,is_default) VALUES ('${staffId}','${TENANT}','MEMBER',true) ON CONFLICT DO NOTHING;`,
      `INSERT INTO user_roles(user_id,tenant_id,role_id) VALUES ('${staffId}','${TENANT}','7faafeb5-3042-4f62-9533-1e6bcceed5fe') ON CONFLICT DO NOTHING;`,
    ];
    for (const s of stmts) sql(s);
  }
  rec('ac25.seed.fixture', 'fixture-only seed (users/credentials/tenants/roles)', `userId=${staffId} role=Staff (no inventory permission)`, 'Pass');
  const staffLogin = await login(STAFF_EMAIL);
  const perms = staffLogin.body?.data?.user?.permissions ?? staffLogin.body?.data?.permissions ?? [];
  const invPerms = Array.isArray(perms) ? perms.filter((p) => String(p).includes('inventory:')) : [];
  rec('ac25.staff.jwt', 'real non-inventory user JWT has 0 inventory permission', `login=${staffLogin.status} permissions=${Array.isArray(perms) ? perms.length : 'n/a'} inventory=${invPerms.length}`,
    staffLogin.status === 200 && Array.isArray(perms) && invPerms.length === 0 ? 'Pass' : 'Fail');
  const denied = await call('/receipts?page=0&size=1', staffLogin.body.data.access_token);
  rec('ac25.staff.api403', 'real Staff user blocked at API (not by UI label)', `HTTP ${denied.status} code=${denied.json?.code}`,
    denied.status === 403 ? 'Pass' : 'Fail');
} catch (e) {
  rec('ac25.seed.fixture', 'fixture seed', 'ERROR ' + e.message, 'Blocked');
}

/* Checker SoD already covered by backend tests + TR 4.4; record dependency honestly. */
const checker = await login(S13_CHECKER);
rec('ac25.checker.fixture', 'checker fixture is a TENANT_ADMIN clone, not a business Checker role',
  `login=${checker.status}`, 'Blocked');

/* --- static: no cross-plugin REST / SQL string / size=100 / H2 --- */
{
  const root = 'D:/Projects/open-erp/plugins/inventory';
  const read = (p) => existsSync(p) ? readFileSync(p, 'utf8') : '';
  const stripComments = (s) => s.replace(/\/\*[\s\S]*?\*\//g, '').replace(/(^|[^:])\/\/.*$/gm, '$1');
  const web = stripComments(read(`${root}/web/src/app/core/inventory-api.service.ts`) + read(`${root}/web/src/app/screens/inventory-list-screen.component.ts`) + read(`${root}/web/src/app/components/inventory-sku-picker.component.ts`));
  const java = stripComments(read(`${root}/src/main/java/com/vn9melody/openerp/plugins/inventory/api/InventoryApiResource.java`) + read(`${root}/src/main/java/com/vn9melody/openerp/plugins/inventory/service/InventoryDtoEnricher.java`));
  const badRest = /\/api\/v1\/internal|catalog-service|CatalogService|app-catalog-picker|fetch\(/.test(web + java);
  const badSql = /PluginSqlQuery|createNativeQuery|"SELECT\s|size\s*=\s*100/.test(web + java);
  rec('ac28.static.noCrossPlugin', '0 cross-plugin REST / SQL string / size=100', `badRest=${badRest} badSql=${badSql}`,
    !badRest && !badSql ? 'Pass' : 'Fail');
  const pom = read(`${root}/pom.xml`);
  const h2Dependency = /<artifactId>\s*h2\s*<\/artifactId>/i.test(pom);
  rec('global.noH2', 'no H2 / in-memory mock DB dependency', `h2Dependency=${h2Dependency} (comment-only mentions ignored)`, h2Dependency ? 'Fail' : 'Pass');
}

flush();
const pass = results.filter((r) => r.verdict === 'Pass').length;
const fail = results.filter((r) => r.verdict === 'Fail').length;
const blocked = results.filter((r) => r.verdict === 'Blocked').length;
console.log(`API results pass=${pass} fail=${fail} blocked=${blocked} total=${results.length}`);
for (const r of results.filter((r) => r.verdict !== 'Pass')) console.log(`${r.verdict} ${r.id}: ${r.actual}`);
