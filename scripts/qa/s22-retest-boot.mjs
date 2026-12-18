#!/usr/bin/env node
/**
 * Sprint 22 QA retest (TR-S22-001 1.1) — reset login/first-run bootstrap on the
 * clean QA DB, write local credential token files under .tmp (never docs), and
 * log a sanitized bootstrap summary into evidence/.../retest/.
 */
import { existsSync, mkdirSync, readFileSync, writeFileSync, appendFileSync } from 'node:fs';
import { join } from 'node:path';

const ROOT = 'D:/Projects/open-erp';
const API = 'http://localhost:8090';
const EVID = join(ROOT, 'docs/sprints/sprint_22_modular_monolith/08_testing/evidence/s22-qa-2026-12-17/retest');
if (!existsSync(EVID)) mkdirSync(EVID, { recursive: true });
const LOG = join(EVID, 'qa-retest-boot.log');
writeFileSync(LOG, '');

function log(line) {
  console.log(line);
  appendFileSync(LOG, line + '\n');
}
const sleep = (ms) => new Promise((r) => setTimeout(r, ms));

const creds = JSON.parse(readFileSync(join(ROOT, '.tmp/qa-s22-creds.json'), 'utf8'));
const password = creds.password;
const bootstrapSecret = creds.bootstrap_secret || process.env.OPENERP_BOOTSTRAP_SECRET || '';

async function jsonFetch(path, opts = {}) {
  const res = await fetch(`${API}${path}`, opts);
  const text = await res.text();
  let json = null;
  try { json = text ? JSON.parse(text) : null; } catch { /* ignore */ }
  return { status: res.status, json, text, headers: res.headers };
}

async function main() {
  const health = await jsonFetch('/q/health/ready');
  log(`HEALTH status=${health.status} health=${health.json?.status}`);

  const bootLine = readFileSync(join(ROOT, '.tmp/qa-s22-backend.log'), 'utf8')
    .split('\n').find((l) => l.includes('started in ') && l.includes('Listening on'));
  const bootSec = bootLine ? (bootLine.match(/started in ([0-9.]+)s/) || [])[1] : null;
  log(`BOOT_SECONDS=${bootSec}`);

  const status0 = await jsonFetch('/api/v1/setup/status');
  log(`SETUP_STATUS_BEFORE state=${status0.json?.data?.state} code=${status0.json?.code}`);

  const firstRun = await jsonFetch('/api/v1/setup/first-run', {
    method: 'POST',
    headers: { 'Content-Type': 'application/json', 'X-OPENERP-BOOTSTRAP-SECRET': bootstrapSecret },
    body: JSON.stringify({
      company_name: 'QA S22 Demo',
      company_slug: 'qa-s22-demo',
      admin_email: creds.email,
      admin_full_name: 'QA Admin',
      admin_password: password,
    }),
  });
  log(`FIRST_RUN status=${firstRun.status} code=${firstRun.json?.code} tenant_slug=${firstRun.json?.data?.tenant_slug} state=${firstRun.json?.data?.state}`);

  let ready = null;
  for (let i = 0; i < 30; i++) {
    const st = await jsonFetch('/api/v1/setup/status');
    const d = st.json?.data;
    if (d?.state === 'READY') {
      ready = d;
      log(`SETUP_READY after=${i} state=${d.state} plugins=${d.plugins?.active}/${d.plugins?.total}`);
      break;
    }
    await sleep(1000);
  }
  if (!ready) throw new Error('setup did not reach READY');

  const login = await jsonFetch('/api/v1/auth/login', {
    method: 'POST',
    headers: { 'Content-Type': 'application/json' },
    body: JSON.stringify({ email: creds.email, password }),
  });
  log(`LOGIN status=${login.status} code=${login.json?.code} user_email=${login.json?.data?.user?.email} role=${login.json?.data?.user?.role}`);
  if (login.status !== 200 || !login.json?.data?.access_token) throw new Error('login failed');

  writeFileSync(join(ROOT, '.tmp/qa-s22-token.txt'), login.json.data.access_token);
  writeFileSync(join(ROOT, '.tmp/qa-s22-login.json'), JSON.stringify(login.json));
  writeFileSync(join(ROOT, '.tmp/qa-s22-state.json'), JSON.stringify({}, null, 2));
  writeFileSync(join(ROOT, '.tmp/qa-s22-browser.log'), '');
  writeFileSync(join(ROOT, '.tmp/qa-s22-browser-results.json'), '{}');

  const auth = { Authorization: `Bearer ${login.json.data.access_token}` };
  const mods = await jsonFetch('/api/v1/modules', { headers: auth });
  log(`MODULES status=${mods.status} count=${mods.json?.data?.items?.length} active=${mods.json?.data?.items?.filter((m) => m.status === 'ACTIVE').length}`);
  const manifest = await jsonFetch('/api/v1/modules/ui-manifest', { headers: auth });
  const screens = (manifest.json?.data?.screens || []).map((s) => `${s.module_key || s.moduleKey}:${s.route || ''}`);
  log(`UI_MANIFEST status=${manifest.status} contract=${manifest.json?.data?.contract_version} screens=${screens.length}`);
  log(`UI_MANIFEST_ROUTES ${JSON.stringify(screens)}`);

  for (const p of ['/api/v1/plugins/ui-manifest', '/api/v1/plugins/runtime/inventory/api/v1/inventory/warehouses', '/api/v1/plugins/session-token', '/api/v1/plugins/public-session']) {
    const r = await jsonFetch(p);
    log(`LEGACY ${p} status=${r.status} code=${r.json?.code}`);
  }
  log('BOOTSTRAP_OK');
}
main().catch((e) => { log('FATAL ' + (e && e.stack || e)); process.exit(1); });
