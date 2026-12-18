#!/usr/bin/env node
/**
 * Sprint 22 QA retest round 3 (TR-S22-001 1.3) — shared helpers for the real
 * SME compose stack (`npm run sme:up`: web :8080 -> backend :8088, DB `openerp`).
 * Never prints secrets/tokens. State/credentials stay local in gitignored `.tmp/`.
 */
import { createRequire } from 'node:module';
import { existsSync, mkdirSync, readFileSync, appendFileSync, writeFileSync } from 'node:fs';
import { execFileSync } from 'node:child_process';
import { join } from 'node:path';

const require = createRequire('D:/Projects/open-erp/e2e/package.json');
export const chromium = require('playwright').chromium;

export const ROOT = 'D:/Projects/open-erp';
export const ORIGIN = 'http://localhost:8080';
export const BACKEND = 'http://localhost:8088';
export const EVID = join(ROOT, 'docs/sprints/sprint_22_modular_monolith/08_testing/evidence/s22-qa-2026-12-18-r3');
export const EVID_REL = 'evidence/s22-qa-2026-12-18-r3';
export const ENV_FILE = join(ROOT, '.env');
export const DB_NAME = 'openerp';
export const PG_CONTAINER = 'openerp-postgres-primary';
export const STATE_FILE = join(ROOT, '.tmp/qa-s22-r3-state.json');
export const LOGIN_FILE = join(ROOT, '.tmp/qa-s22-r3-login.json');
export const CREDS_FILE = join(ROOT, '.tmp/qa-s22-r3-creds.json');
export const TOKEN_FILE = join(ROOT, '.tmp/qa-s22-r3-token.txt');
export const QA_EMAIL = 'qa-admin@example.com';
export const QA_COMPANY = 'QA S22 Demo';
export const QA_SLUG = 'qa-s22-demo';

if (!existsSync(EVID)) mkdirSync(EVID, { recursive: true });

export const sleep = (ms) => new Promise((r) => setTimeout(r, ms));

export function readEnvFile() {
  const map = {};
  if (!existsSync(ENV_FILE)) return map;
  for (const rawLine of readFileSync(ENV_FILE, 'utf8').split(/\r?\n/)) {
    const line = rawLine.trim();
    if (!line || line.startsWith('#')) continue;
    const eq = line.indexOf('=');
    if (eq > 0) {
      map[line.slice(0, eq).trim()] = line.slice(eq + 1).trim();
    }
  }
  return map;
}

export function loadState() {
  if (!existsSync(STATE_FILE)) return {};
  try { return JSON.parse(readFileSync(STATE_FILE, 'utf8')); } catch { return {}; }
}
export function saveState(state) {
  writeFileSync(STATE_FILE, JSON.stringify(state, null, 2));
}
export function readCreds() {
  return JSON.parse(readFileSync(CREDS_FILE, 'utf8'));
}
export function readToken() {
  return readFileSync(TOKEN_FILE, 'utf8').trim();
}

export function psql(sql) {
  return execFileSync('docker', [
    'exec', PG_CONTAINER, 'psql', '-U', 'openerp', '-d', DB_NAME, '-Atc', sql,
  ], { encoding: 'utf8' }).trim();
}

export function psqlReadOnly(sql) {
  return execFileSync('docker', [
    'exec', PG_CONTAINER, 'psql', '-U', 'openerp', '-d', DB_NAME,
    '-v', 'default_transaction_read_only=on', '-Atc', sql,
  ], { encoding: 'utf8' }).trim();
}

export async function api(path, { method = 'GET', body, auth = true, headers = {}, base = ORIGIN } = {}) {
  const h = { ...headers };
  if (auth) h.Authorization = `Bearer ${readToken()}`;
  if (body !== undefined && !(body instanceof FormData)) h['Content-Type'] = 'application/json';
  const res = await fetch(`${base}${path}`, {
    method,
    headers: h,
    body: body === undefined ? undefined : (typeof body === 'string' || body instanceof FormData ? body : JSON.stringify(body)),
  });
  const text = await res.text();
  let json = null;
  try { json = text ? JSON.parse(text) : null; } catch { /* non-json */ }
  return { status: res.status, ok: res.ok, json, text, headers: res.headers };
}

export function newBucket() {
  return {
    consoleErrors: [],
    appConsoleErrors: [],
    consoleNetworkLogs: [],
    pageErrors: [],
    failedRequests: [],
    pluginRuntimeRequests: [],
    moduleBundles: new Set(),
    moduleBundleStatus: [],
    apiCalls: [],
  };
}

export function attachTrackers(page, bucket, origin = ORIGIN) {
  page.on('console', (msg) => {
    if (msg.type() !== 'error') return;
    const text = msg.text();
    const entry = { text, location: msg.location() };
    bucket.consoleErrors.push(entry);
    if (/^Failed to load resource:/i.test(text)) bucket.consoleNetworkLogs.push(entry);
    else bucket.appConsoleErrors.push(entry);
  });
  page.on('pageerror', (err) => bucket.pageErrors.push(String((err && err.stack) || err)));
  page.on('requestfailed', (req) => {
    const u = req.url();
    if (u.startsWith(origin) || u.startsWith(BACKEND) || u.startsWith('http://localhost:8089')) {
      bucket.failedRequests.push({ url: u, error: req.failure()?.errorText || 'failed' });
    }
  });
  page.on('request', (req) => {
    const u = req.url();
    if (u.includes('/api/v1/plugins/') || u.includes('plugin_token')) bucket.pluginRuntimeRequests.push(u);
    if (u.includes('/modules/') && new URL(u).pathname.endsWith('/main.js')) bucket.moduleBundles.add(u);
  });
  page.on('response', (res) => {
    const u = res.url();
    if (u.includes('/modules/') && new URL(u).pathname.endsWith('/main.js')) {
      bucket.moduleBundleStatus.push({ url: u, status: res.status() });
    }
    if (u.startsWith(`${origin}/api/`) || u.startsWith(`${BACKEND}/api/`)) {
      const path = u.replace(origin, '').replace(BACKEND, '');
      bucket.apiCalls.push({ method: res.request().method(), path, status: res.status() });
    }
  });
}

export async function nwCtx(browser, mode) {
  if (mode === 'mobile') {
    return browser.newContext({
      viewport: { width: 390, height: 844 },
      isMobile: true, hasTouch: true, deviceScaleFactor: 3, locale: 'vi-VN',
    });
  }
  return browser.newContext({ viewport: { width: 1440, height: 1000 }, locale: 'vi-VN' });
}

export async function loginUI(page, email, password, origin = ORIGIN) {
  await page.goto(`${origin}/login`, { waitUntil: 'domcontentloaded' });
  await page.waitForSelector('#auth-login-email', { timeout: 30000 });
  await page.fill('#auth-login-email', email);
  await page.fill('#auth-login-password', password);
  await page.click('#auth-login-submit');
  await page.waitForURL((u) => !u.pathname.startsWith('/login'), { timeout: 30000 });
  await page.waitForLoadState('networkidle', { timeout: 8000 }).catch(() => {});
}

export async function overflow(page) {
  return page.evaluate(() => ({
    innerWidth: window.innerWidth,
    docScrollWidth: document.documentElement.scrollWidth,
    bodyScrollWidth: document.body.scrollWidth,
    overflowPx: Math.max(document.documentElement.scrollWidth - window.innerWidth, 0),
  }));
}

export async function touchStats(page) {
  return page.evaluate(() => {
    const main = document.querySelector('main') || document.body;
    const nodes = [...main.querySelectorAll('button, select, a, [role="tab"]')].filter((el) => {
      const r = el.getBoundingClientRect();
      const s = getComputedStyle(el);
      return r.width > 0 && r.height > 0 && s.visibility !== 'hidden' && s.display !== 'none';
    });
    const items = nodes.map((el) => {
      const r = el.getBoundingClientRect();
      return {
        id: el.id || null,
        tag: el.tagName.toLowerCase(),
        w: Math.round(r.width),
        h: Math.round(r.height),
        text: (el.textContent || el.getAttribute('aria-label') || '').trim().replace(/\s+/g, ' ').slice(0, 50),
      };
    });
    const under = items.filter((x) => x.w < 40 || x.h < 40);
    return { total: items.length, under40Count: under.length, under40: under.slice(0, 20) };
  });
}

export async function duplicateIds(page) {
  return page.evaluate(() => {
    const all = [...document.querySelectorAll('[id]')].map((el) => el.id);
    const seen = new Set();
    const dup = new Set();
    for (const id of all) { if (seen.has(id)) dup.add(id); else seen.add(id); }
    return { totalIds: all.length, duplicates: [...dup] };
  });
}

export function createLogger(logPath) {
  writeFileSync(logPath, '');
  const steps = [];
  function log(line) {
    console.log(line);
    appendFileSync(logPath, `${line}\n`);
  }
  function check(id, desc, cond, detail) {
    const entry = { id, desc, result: cond ? 'Pass' : 'Fail', detail: detail === undefined ? null : detail };
    steps.push(entry);
    log(`${cond ? 'PASS' : 'FAIL'} ${id} ${desc}${detail !== undefined ? ` :: ${JSON.stringify(detail)}` : ''}`);
    return cond;
  }
  function info(id, desc, detail) {
    const entry = { id, desc, result: 'Info', detail: detail === undefined ? null : detail };
    steps.push(entry);
    log(`INFO ${id} ${desc}${detail !== undefined ? ` :: ${JSON.stringify(detail)}` : ''}`);
    return true;
  }
  function summarize() {
    return {
      total: steps.filter((s) => s.result !== 'Info').length,
      pass: steps.filter((s) => s.result === 'Pass').length,
      fail: steps.filter((s) => s.result === 'Fail').length,
      info: steps.filter((s) => s.result === 'Info').length,
    };
  }
  return { log, check, info, steps, summarize };
}
