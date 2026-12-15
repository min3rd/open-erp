#!/usr/bin/env node
/**
 * Sprint 13 QA — register the inventory plugin on the dedicated QA database
 * (openerp_qa_s13) through the real platform/tenant APIs. No mocks.
 *
 * Prerequisites (already prepared by the integration run, see .tmp/s13-integration.log):
 *   - backend on BASE_URL pointed at openerp_qa_s13, runtime mode `inprocess`
 *   - a QA business account + platform_super_admins row for that account
 *   - inventory migrations under OPENERP_PLUGIN_MIGRATIONS_DIR/inventory
 *   - the composed backend bundle includes the inventory lib JAR and its
 *     `pu-inventory` entity package (in-process mode needs build-time indexing)
 *
 * Usage:
 *   node scripts/qa/inventory-register-qa.mjs              # register + install + verify
 *   node scripts/qa/inventory-register-qa.mjs --verify     # only read/verify state
 *
 * Env overrides: BASE_URL, QA_EMAIL, QA_PASSWORD, QA_TENANT_ID, PG_CONTAINER,
 * PG_DATABASE, PG_USER, JAR_PATH.
 */
import { spawnSync } from 'node:child_process';
import { readFileSync, readdirSync } from 'node:fs';
import { dirname, resolve } from 'node:path';
import { fileURLToPath } from 'node:url';

const ROOT = resolve(dirname(fileURLToPath(import.meta.url)), '../..');
const BASE = process.env.BASE_URL || 'http://localhost:8088';
const EMAIL = process.env.QA_EMAIL || 'qa-s13-inventory@example.com';
const PASSWORD = process.env.QA_PASSWORD || 'QaS13!2026';
const TENANT = process.env.QA_TENANT_ID || '42b58388-17a7-4258-8f57-e36d98477c09';
const JAR = process.env.JAR_PATH || `${ROOT}/plugins/inventory/target/plugin-inventory-1.0.0.jar`;
const PG = process.env.PG_CONTAINER || 'openerp-postgres-primary';
const PGDB = process.env.PG_DATABASE || 'openerp_qa_s13';
const PGUSER = process.env.PG_USER || 'openerp';
const KEY = 'inventory';
const VERSION = '1.0.0';
const verifyOnly = process.argv.includes('--verify');

async function api(method, path, { token, body, file } = {}) {
  const headers = {};
  if (token) headers.Authorization = `Bearer ${token}`;
  if (body !== undefined) headers['Content-Type'] = 'application/json';
  let payload = body === undefined ? undefined : JSON.stringify(body);
  if (file) {
    const form = new FormData();
    form.append('file', new Blob([readFileSync(file)]), file.split(/[\\/]/).pop());
    payload = form;
  }
  const res = await fetch(BASE + path, { method, headers, body: payload, signal: AbortSignal.timeout(300_000) });
  const text = await res.text();
  let json;
  try { json = text ? JSON.parse(text) : null; } catch { json = { raw: text }; }
  if (!res.ok && !verifyOnly) throw new Error(`${method} ${path} -> ${res.status} ${text.slice(0, 500)}`);
  return { status: res.status, json };
}

function psql(sql) {
  const r = spawnSync('docker', ['exec', '-e', 'PGPASSWORD=openerp_dev_password', PG,
    'psql', '-U', PGUSER, '-d', PGDB, '-tAc', sql], { encoding: 'utf8' });
  if (r.status !== 0) throw new Error(`psql failed: ${r.stderr || r.stdout}`);
  return r.stdout.trim();
}

/** QA-only manifest adaptation: PluginEntityRegistrar checks `table`/`storage_type`,
 *  while schema-2.2 manifests derive tables from @Table annotations. */
function patchEntityTables() {
  const dir = `${ROOT}/plugins/inventory/src/main/java/com/vn9melody/openerp/plugins/inventory/entity`;
  const manifest = JSON.parse(readFileSync(`${ROOT}/plugins/inventory/plugin.json`, 'utf8'));
  const tables = {};
  for (const name of readdirSync(dir).filter((f) => f.endsWith('.java'))) {
    const src = readFileSync(`${dir}/${name}`, 'utf8');
    const cls = src.match(/public\s+class\s+(\w+)/)?.[1];
    const table = src.match(/@Table\(name\s*=\s*"([^"]+)"\)/)?.[1];
    if (cls && table) tables[cls] = table;
  }
  const entities = manifest.entities.map((e) => ({ ...e, storage_type: 'postgres', table: tables[e.name] || '' }));
  const literal = JSON.stringify(entities).replace(/'/g, "''");
  psql(`UPDATE plugin_versions SET entities='${literal}'::jsonb, `
    + `manifest=jsonb_set(manifest,'{entities}','${literal}'::jsonb) `
    + `WHERE id=(SELECT v.id FROM plugin_versions v JOIN plugin_catalog c ON c.id=v.catalog_id `
    + `WHERE c.plugin_key='${KEY}' AND v.version='${VERSION}');`);
  console.log('QA manifest entity table mappings patched from @Table annotations');
}

const platform = await api('POST', '/api/v1/auth/login', { body: { email: EMAIL, password: PASSWORD } });
const platformToken = platform.json?.data?.access_token;
if (!platformToken) throw new Error(`login failed: ${JSON.stringify(platform.json)}`);

// In-process/SINGLE_COMPANY deployments return a tenant-scoped token at login;
// container/dev SaaS deployments return a platform token that must switch tenant.
const loginTenantId = platform.json?.data?.user?.tenant_id;
let tenantToken = loginTenantId ? platformToken : null;
if (!tenantToken) {
  const tenantRes = await api('POST', '/api/v1/auth/switch-tenant', {
    token: platformToken, body: { tenant_id: TENANT },
  });
  tenantToken = tenantRes.json?.data?.access_token;
  if (!tenantToken) throw new Error(`tenant switch failed: ${JSON.stringify(tenantRes.json)}`);
}

const health = await api('GET', '/q/health');
console.log(`health=${health.json?.status} (${health.status})`);

if (verifyOnly) {
  const manifest = await api('GET', '/api/v1/plugins/ui-manifest', { token: tenantToken });
  const screens = manifest.json?.data?.screens?.filter((s) => s.plugin_key === KEY) || [];
  console.log('inventory screens:', JSON.stringify(screens));
  const ledger = psql(`SELECT plugin_key,status,installed_version,deploy_ref->>'runtime' `
    + `FROM tenant_plugins WHERE tenant_id='${TENANT}' AND plugin_key='${KEY}';`);
  console.log('ledger:', ledger);
  const gateway = await api('GET', `/api/v1/plugins/runtime/${KEY}/api/v1/inventory/stock-balances`, { token: tenantToken });
  console.log('gateway stock-balances:', gateway.status, JSON.stringify(gateway.json).slice(0, 400));
} else {

// Registration steps below need the QA account to be a platform_super_admin
// while the backend runs with the dev/SaaS login policy. After switching the
// runtime to the on-premise in-process bundle (SINGLE_COMPANY login policy),
// the super-admin row was removed and only --verify applies to that runtime.

// 1. Artifact upload (real JAR built from plugins/inventory).
const upload = await api('POST', '/api/v1/platform/plugins/artifacts/upload', { token: platformToken, file: JAR });
console.log('artifact:', upload.json?.data?.artifact_ref, upload.json?.data?.checksum);

// 2. Version registration (idempotent: 409 means it is already registered).
const manifest = JSON.parse(readFileSync(`${ROOT}/plugins/inventory/plugin.json`, 'utf8'));
const register = await api('POST', `/api/v1/platform/plugins/${KEY}/versions`, {
  token: platformToken,
  body: {
    source: 'JAR_BUNDLE', version: VERSION, manifest,
    artifact_ref: upload.json?.data?.artifact_ref,
    checksum: upload.json?.data?.checksum,
    template_version: manifest.template_version,
  },
});
console.log('version:', register.status, register.json?.code);

// 3. Publish, then adapt QA manifest entities (see function doc).
const publish = await api('PATCH', `/api/v1/platform/plugins/${KEY}/versions/${VERSION}`, {
  token: platformToken, body: { action: 'PUBLISH', reason: 'Sprint 13 QA integration' },
});
console.log('publish:', publish.json?.code);
patchEntityTables();

// 4. Entitlement + install.
const grant = await api('PUT', `/api/v1/platform/tenants/${TENANT}/plugins/${KEY}/entitlement`, { token: platformToken });
console.log('entitlement:', grant.json?.code);
const install = await api('POST', `/api/v1/platform/plugins/${KEY}/tenants/${TENANT}/install`, {
  token: platformToken, body: { version: VERSION },
});
console.log('install:', install.json?.code, install.json?.data?.status);
const opId = install.json?.data?.operation_id;
if (opId) {
  for (let i = 0; i < 60; i += 1) {
    const op = await api('GET', `/api/v1/plugins/operations/${opId}`, { token: tenantToken });
    const status = op.json?.data?.status;
    if (status === 'ACTIVE' || status === 'FAILED') {
      console.log('operation:', status, JSON.stringify(op.json?.data?.steps || []).slice(0, 500));
      break;
    }
    await new Promise((r) => setTimeout(r, 1000));
  }
}

const final = await api('GET', '/api/v1/plugins/ui-manifest', { token: tenantToken });
console.log('inventory screens:', JSON.stringify(final.json?.data?.screens?.filter((s) => s.plugin_key === KEY) || []));
console.log('ledger:', psql(`SELECT plugin_key,status,installed_version,deploy_ref->>'runtime' `
  + `FROM tenant_plugins WHERE tenant_id='${TENANT}' AND plugin_key='${KEY}';`));
}
