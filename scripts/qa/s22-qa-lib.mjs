#!/usr/bin/env node
/**
 * Sprint 22 QA — shared Playwright/API helpers for the modular monolith run.
 * Selectors use stable #id per UI/UX standards §8. No product code is touched.
 */
import { createRequire } from 'node:module';
import { existsSync, mkdirSync, writeFileSync, readFileSync, appendFileSync } from 'node:fs';
import { createHash } from 'node:crypto';
import { join } from 'node:path';

const require = createRequire('D:/Projects/open-erp/e2e/package.json');
const { chromium } = require('playwright');

export const ROOT = 'D:/Projects/open-erp';
export const ORIGIN = 'http://localhost:4200';
export const API = 'http://localhost:8090';
export const EVIDENCE = join(ROOT, 'docs/sprints/sprint_22_modular_monolith/08_testing/evidence/s22-qa-2026-12-17');
export const STATE_FILE = join(ROOT, '.tmp/qa-s22-state.json');
export const LOG_FILE = join(ROOT, '.tmp/qa-s22-browser.log');
export const RESULTS_FILE = join(ROOT, '.tmp/qa-s22-browser-results.json');
export const QA_EMAIL = 'qa-admin@example.com';
export const QA_PASSWORD = (() => {
  const credsPath = join(ROOT, '.tmp/qa-s22-creds.json');
  if (existsSync(credsPath)) {
    try { return JSON.parse(readFileSync(credsPath, 'utf8')).password || ''; } catch { /* ignore */ }
  }
  return process.env.QA_S22_PASSWORD || '';
})();

if (!existsSync(EVIDENCE)) mkdirSync(EVIDENCE, { recursive: true });

export const sleep = (ms) => new Promise((r) => setTimeout(r, ms));

export function log(...args) {
  const line = args.map((a) => (typeof a === 'string' ? a : JSON.stringify(a))).join(' ');
  console.log(line);
  appendFileSync(LOG_FILE, line + '\n');
}

export function loadState() {
  if (!existsSync(STATE_FILE)) return {};
  try { return JSON.parse(readFileSync(STATE_FILE, 'utf8')); } catch { return {}; }
}
export function saveState(state) {
  writeFileSync(STATE_FILE, JSON.stringify(state, null, 2));
}
export function token() {
  return readFileSync(join(ROOT, '.tmp/qa-s22-token.txt'), 'utf8').trim();
}

export async function apiFetch(path, { method = 'GET', body, auth = true, headers = {}, raw = false } = {}) {
  const h = { ...headers };
  if (auth) h.Authorization = `Bearer ${token()}`;
  if (body !== undefined && !(body instanceof FormData)) h['Content-Type'] = 'application/json';
  const res = await fetch(`${API}${path}`, {
    method,
    headers: h,
    body: body === undefined ? undefined : (typeof body === 'string' || body instanceof FormData ? body : JSON.stringify(body)),
  });
  const text = await res.text();
  let json = null;
  try { json = text ? JSON.parse(text) : null; } catch { /* non-json */ }
  return { status: res.status, ok: res.ok, json, text, headers: res.headers };
}

export async function launchBrowser() {
  return chromium.launch({ headless: true });
}

export async function newModeContext(browser, mode) {
  if (mode === 'mobile') {
    return browser.newContext({
      viewport: { width: 390, height: 844 },
      isMobile: true,
      hasTouch: true,
      deviceScaleFactor: 3,
      locale: 'vi-VN',
    });
  }
  return browser.newContext({
    viewport: { width: 1440, height: 1000 },
    locale: 'vi-VN',
  });
}

export function attachTrackers(page, bucket) {
  page.on('console', (msg) => {
    if (msg.type() === 'error') {
      const text = msg.text();
      const entry = { text, location: msg.location() };
      bucket.consoleErrors.push(entry);
      if (/^Failed to load resource:/i.test(text)) {
        bucket.consoleNetworkLogs = bucket.consoleNetworkLogs || [];
        bucket.consoleNetworkLogs.push(entry);
      } else {
        bucket.appConsoleErrors = bucket.appConsoleErrors || [];
        bucket.appConsoleErrors.push(entry);
      }
    }
  });
  page.on('pageerror', (err) => {
    bucket.pageErrors.push(String(err && err.stack || err));
  });
  page.on('requestfailed', (req) => {
    const u = req.url();
    if (u.startsWith(ORIGIN) || u.startsWith(API)) {
      bucket.failedRequests.push({ url: u, error: req.failure()?.errorText || 'failed' });
    }
  });
  page.on('request', (req) => {
    const u = req.url();
    if (u.includes('/api/v1/plugins/') || u.includes('plugin_token')) {
      bucket.pluginRuntimeRequests.push(u);
    }
    if (u.includes('/modules/') && new URL(u).pathname.endsWith('/main.js')) {
      bucket.moduleBundles.add(u);
    }
  });
  page.on('response', (res) => {
    const u = res.url();
    if (u.includes('/modules/') && new URL(u).pathname.endsWith('/main.js')) {
      bucket.moduleBundleStatus.push({ url: u, status: res.status() });
    }
  });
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
  };
}

export async function shot(page, name) {
  const file = join(EVIDENCE, `${name}.png`);
  const buf = await page.screenshot({ path: file, fullPage: false });
  const sha = createHash('sha256').update(buf).digest('hex').slice(0, 12);
  return { file: `evidence/s22-qa-2026-12-17/${name}.png`, name, sha };
}

export async function loginUI(page, email = QA_EMAIL, password = QA_PASSWORD) {
  await page.goto(`${ORIGIN}/login`, { waitUntil: 'domcontentloaded' });
  await page.waitForSelector('#auth-login-email', { timeout: 30000 });
  await page.fill('#auth-login-email', email);
  await page.fill('#auth-login-password', password);
  await page.click('#auth-login-submit');
  await page.waitForURL((u) => !u.pathname.startsWith('/login'), { timeout: 30000 });
  await page.waitForLoadState('networkidle').catch(() => {});
}

export async function overflowInfo(page) {
  return page.evaluate(() => ({
    innerWidth: window.innerWidth,
    docClientWidth: document.documentElement.clientWidth,
    docScrollWidth: document.documentElement.scrollWidth,
    bodyScrollWidth: document.body.scrollWidth,
    overflowPx: Math.max(document.documentElement.scrollWidth - window.innerWidth, 0),
  }));
}

export async function touchAudit(page, selectors) {
  const out = [];
  for (const sel of selectors) {
    const loc = page.locator(sel);
    const count = await loc.count();
    for (let i = 0; i < Math.min(count, 6); i++) {
      const el = loc.nth(i);
      if (!(await el.isVisible().catch(() => false))) continue;
      const box = await el.boundingBox().catch(() => null);
      if (!box) continue;
      out.push({ selector: sel, width: Math.round(box.width), height: Math.round(box.height), ok: box.width >= 40 && box.height >= 40 });
    }
  }
  return out;
}

export function assert(cond, message) {
  if (!cond) throw new Error(`ASSERT: ${message}`);
}

export function flushResults(section, data) {
  let all = {};
  if (existsSync(RESULTS_FILE)) {
    try { all = JSON.parse(readFileSync(RESULTS_FILE, 'utf8')); } catch { all = {}; }
  }
  all[section] = data;
  writeFileSync(RESULTS_FILE, JSON.stringify(all, null, 2));
}
