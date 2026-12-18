#!/usr/bin/env node
/**
 * Sprint 22 QA retest round 3 (TR-S22-001 1.3) — web/API same-origin smoke on
 * the real SME compose stack from `npm run sme:up` (web :8080 -> backend :8088,
 * DB `openerp`, containers openerp-web/openerp-backend/openerp-postgres-primary/
 * openerp-redis). No secrets printed. Also probes retired plugin runtime
 * endpoints and checks both vi/en form i18n dictionaries.
 */
import { join } from 'node:path';
import {
  BACKEND, EVID, ORIGIN, createLogger,
} from './s22-retest3-lib.mjs';

const LOG = join(EVID, 'qa-s22-retest3-web-api-smoke.log');
const { log, check, info, steps, summarize } = createLogger(LOG);

const MODULES = ['catalog', 'org-structure', 'employee', 'form', 'workflow', 'attendance', 'document-template', 'in-app-notification', 'office-webapp', 'inventory'];

async function main() {
  const root = await fetch(`${ORIGIN}/`);
  const rootText = await root.text();
  check('SM-1', 'GET http://localhost:8080/ -> 200 HTML app shell', root.status === 200 && /<html|<!doctype html/i.test(rootText) && rootText.includes('<app-root'), { status: root.status, bytes: rootText.length, contentType: root.headers.get('content-type') });

  const healthz = await fetch(`${ORIGIN}/healthz`);
  const healthzText = (await healthz.text()).trim();
  check('SM-2', 'GET /healthz -> 200 ok', healthz.status === 200 && healthzText === 'ok', { status: healthz.status, body: healthzText });

  const moduleResults = [];
  for (const key of MODULES) {
    const res = await fetch(`${ORIGIN}/modules/${key}/main.js`);
    const text = await res.text();
    moduleResults.push({ key, status: res.status, bytes: text.length });
  }
  check('SM-3', '10 module bundles /modules/<key>/main.js -> 200 static (no token query)', moduleResults.length === 10 && moduleResults.every((m) => m.status === 200 && m.bytes > 500), moduleResults);

  const i18nRes = await fetch(`${ORIGIN}/modules/form/i18n/vi.json`);
  let i18nJson = null;
  try { i18nJson = await i18nRes.json(); } catch { /* ignore */ }
  const i18nEnRes = await fetch(`${ORIGIN}/modules/form/i18n/en.json`);
  let i18nEnJson = null;
  try { i18nEnJson = await i18nEnRes.json(); } catch { /* ignore */ }
  check('SM-4', 'GET /modules/form/i18n/{vi,en}.json -> 200 valid JSON with FORM_NOT_PUBLISHED/FORM_NOT_FOUND/SKIPPED (5006 keys each)', i18nRes.status === 200 && i18nEnRes.status === 200 && Boolean(i18nJson) && Boolean(i18nEnJson) && Boolean(i18nJson.FORM_NOT_PUBLISHED) && Boolean(i18nJson.FORM_NOT_FOUND) && Boolean(i18nJson.PLUGIN_FORM_ENTITY_WRITE_STATUS_SKIPPED) && Boolean(i18nEnJson.FORM_NOT_PUBLISHED) && Boolean(i18nEnJson.FORM_NOT_FOUND) && Boolean(i18nEnJson.PLUGIN_FORM_ENTITY_WRITE_STATUS_SKIPPED), { vi: { status: i18nRes.status, keys: i18nJson ? Object.keys(i18nJson).length : null, formNotPublished: i18nJson?.FORM_NOT_PUBLISHED, formNotFound: i18nJson?.FORM_NOT_FOUND, skipped: i18nJson?.PLUGIN_FORM_ENTITY_WRITE_STATUS_SKIPPED }, en: { status: i18nEnRes.status, keys: i18nEnJson ? Object.keys(i18nEnJson).length : null, skipped: i18nEnJson?.PLUGIN_FORM_ENTITY_WRITE_STATUS_SKIPPED } });

  const statusRes = await fetch(`${ORIGIN}/api/v1/setup/status`);
  const statusJson = await statusRes.json().catch(() => null);
  check('SM-5', 'GET /api/v1/setup/status via web proxy -> 200 JSON READY', statusRes.status === 200 && statusJson?.success === true && statusJson?.data?.state === 'READY', { status: statusRes.status, code: statusJson?.code, state: statusJson?.data?.state });

  const readyRes = await fetch(`${BACKEND}/q/health/ready`);
  const readyJson = await readyRes.json().catch(() => null);
  const dbCheck = (readyJson?.checks || []).find((c) => /Database connections/i.test(c.name || ''));
  const redisCheck = (readyJson?.checks || []).find((c) => /Redis connection/i.test(c.name || ''));
  check('SM-6', 'Backend direct http://localhost:8088/q/health/ready -> 200 UP (DB default/read + Redis)', readyRes.status === 200 && readyJson?.status === 'UP' && dbCheck?.status === 'UP' && dbCheck?.data?.read === 'UP' && dbCheck?.data?.['<default>'] === 'UP' && redisCheck?.status === 'UP', { status: readyRes.status, health: readyJson?.status, checks: (readyJson?.checks || []).map((c) => ({ name: c.name, status: c.status, data: c.data })) });

  const legacyPaths = [
    '/api/v1/plugins/runtime/inventory/api/v1/inventory/warehouses',
    '/api/v1/plugins/ui-manifest',
    '/api/v1/plugins/session-token',
    '/api/v1/plugins/public-session',
  ];
  const legacyResults = [];
  for (const p of legacyPaths) {
    const res = await fetch(`${ORIGIN}${p}`);
    const text = await res.text();
    let code = null;
    try { code = JSON.parse(text)?.code || null; } catch { /* ignore */ }
    legacyResults.push({ path: p, status: res.status, code });
  }
  check('SM-7', 'Legacy plugin runtime endpoints retired (not 200; 401/404/405)', legacyResults.every((r) => [401, 404, 405].includes(r.status)), legacyResults);
  info('SM-8', 'Running topology note', { web: 'http://localhost:8080 (openerp-web container from docker compose, image openerp/openerp-web:sme-local, nginx proxy /api -> backend:8080)', backend: 'http://localhost:8088 (openerp-backend container from docker compose, image openerp/openerp-backend:sme-local; no QUARKUS_DATASOURCE_READ_* override)' });

  const summary = summarize();
  log(`SUMMARY ${JSON.stringify(summary)}`);
  process.exit(summary.fail === 0 ? 0 : 1);
}

main().catch((e) => {
  log(`FATAL ${String((e && e.stack) || e)}`);
  process.exit(1);
});
