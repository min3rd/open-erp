#!/usr/bin/env node
/**
 * Sprint 19 / AC-S19-31/32 evidence: one real browser trace through
 * Web -> Core HTTP -> Core plugin proxy -> plugin container -> gRPC data
 * gateway -> PostgreSQL/Redis, plus the outbox -> Kafka producer -> outbox
 * consumer spans of the same browser trace.
 *
 * The browser itself starts the W3C trace: the shared Angular
 * TraceContextService keeps one trace id per tab (sessionStorage) and emits a
 * fresh span id for every /api request. This script only observes the real
 * headers; it does not inject trace ids.
 *
 * Usage:
 *   node scripts/otel-web-fullchain.mjs
 * Env:
 *   OTEL_WEB_BASE_URL   default http://localhost:4200
 *   OTEL_EMAIL          default integration@example.com
 *   OTEL_PASSWORD       default Integration!2026
 *   OTEL_CATALOG_PATH   default /settings/apps/catalog
 *   OTEL_TRACES_FILE    default .tmp/s19-tr14/otel-out/traces.json
 *   OTEL_EVIDENCE_DIR   default docs/sprints/sprint_19_platform_hardening/08_testing/evidence
 */
import { createRequire } from 'node:module';
import fs from 'node:fs';
import path from 'node:path';

const require = createRequire(import.meta.url);
const { chromium } = require('../e2e/node_modules/playwright');

const baseUrl = (process.env.OTEL_WEB_BASE_URL || 'http://localhost:4200').replace(/\/$/, '');
const email = process.env.OTEL_EMAIL || 'integration@example.com';
const password = process.env.OTEL_PASSWORD || 'Integration!2026';
const catalogPath = process.env.OTEL_CATALOG_PATH || '/settings/apps/catalog';
const tracesFile = path.resolve(process.env.OTEL_TRACES_FILE || '.tmp/s19-tr14/otel-out/traces.json');
const evidenceDir = path.resolve(
  process.env.OTEL_EVIDENCE_DIR || 'docs/sprints/sprint_19_platform_hardening/08_testing/evidence',
);
const stamp = new Date().toISOString().replace(/[-:]/g, '').replace(/\..+$/, '').replace('T', '-');

const requests = [];
const logs = [];
function log(message) {
  const line = `[otel-web] ${message}`;
  logs.push(line);
  console.log(line);
}

function attrMap(attributes) {
  const result = {};
  for (const item of attributes || []) {
    const value = item.value || {};
    if (value.stringValue !== undefined) result[item.key] = value.stringValue;
    else if (value.intValue !== undefined) result[item.key] = String(value.intValue);
    else if (value.boolValue !== undefined) result[item.key] = String(value.boolValue);
    else if (value.doubleValue !== undefined) result[item.key] = String(value.doubleValue);
    else if (value.arrayValue?.values) {
      result[item.key] = value.arrayValue.values
        .map((entry) => entry.stringValue ?? entry.intValue ?? '')
        .join(',');
    }
  }
  return result;
}

function normaliseSpan(service, span) {
  return {
    service,
    name: span.name,
    kind: span.kind,
    span_id: span.spanId,
    parent_span_id: span.parentSpanId || '',
    trace_id: span.traceId,
    start_time_unix_nano: span.startTimeUnixNano,
    end_time_unix_nano: span.endTimeUnixNano,
    attributes: attrMap(span.attributes),
  };
}

function readCollector() {
  if (!fs.existsSync(tracesFile)) return { docs: [], spans: [] };
  const docs = [];
  const spans = [];
  for (const line of fs.readFileSync(tracesFile, 'utf8').split('\n')) {
    if (!line.trim()) continue;
    let doc;
    try {
      doc = JSON.parse(line);
    } catch {
      continue;
    }
    docs.push(doc);
    for (const resourceSpans of doc.resourceSpans || []) {
      const service =
        (resourceSpans.resource?.attributes || []).find((item) => item.key === 'service.name')
          ?.value?.stringValue || 'unknown';
      for (const scopeSpans of resourceSpans.scopeSpans || []) {
        for (const span of scopeSpans.spans || []) {
          spans.push(normaliseSpan(service, span));
        }
      }
    }
  }
  return { docs, spans };
}

function parseTraceparent(value) {
  const match = /^00-([0-9a-f]{32})-([0-9a-f]{16})-([0-9a-f]{2})$/.exec(value || '');
  return match ? { traceId: match[1], spanId: match[2], flags: match[3] } : null;
}

function findByParent(spans, traceId, parentId, predicate) {
  return spans.find(
    (span) => span.trace_id === traceId && span.parent_span_id === parentId && predicate(span),
  );
}

function outboxSpans(spans, traceId) {
  const producer = spans.find(
    (span) =>
      span.trace_id === traceId &&
      (span.kind === 4 || span.attributes['messaging.system'] === 'kafka') &&
      /kafka|publish/i.test(span.name),
  );
  const consumer = spans.find(
    (span) => span.trace_id === traceId && span.kind === 5 && span.name === 'outbox.consume',
  );
  return { producer, consumer };
}

async function pollForOutbox(traceId, timeoutMs = 45_000) {
  const deadline = Date.now() + timeoutMs;
  let snapshot = { docs: [], spans: [] };
  while (Date.now() < deadline) {
    snapshot = readCollector();
    const { producer, consumer } = outboxSpans(snapshot.spans, traceId);
    if (producer && consumer) return { ...snapshot, producer, consumer };
    await new Promise((resolve) => setTimeout(resolve, 2_000));
  }
  snapshot = readCollector();
  const { producer, consumer } = outboxSpans(snapshot.spans, traceId);
  return { ...snapshot, producer, consumer };
}

async function run() {
  fs.mkdirSync(evidenceDir, { recursive: true });
  log(`base=${baseUrl} catalog=${catalogPath} traces=${tracesFile}`);

  const browser = await chromium.launch({ headless: true });
  const context = await browser.newContext({ viewport: { width: 1440, height: 900 } });
  const page = await context.newPage();
  page.on('console', (message) => {
    if (message.type() === 'error') log(`browser console.error: ${message.text()}`);
  });
  page.on('request', (request) => {
    const url = request.url();
    if (!url.includes('/api/')) return;
    const headers = request.headers();
    if (!headers.traceparent) return;
    requests.push({
      method: request.method(),
      url,
      traceparent: headers.traceparent,
      query_id: headers['x-query-id'] || '',
      plugin_key: headers['x-plugin-key'] || '',
      timestamp: new Date().toISOString(),
    });
  });

  log('login through the real Web UI');
  await page.goto(`${baseUrl}/login`, { waitUntil: 'domcontentloaded' });
  await page.locator('#auth-login-email').fill(email);
  await page.locator('#auth-login-password').fill(password);
  await page.locator('#auth-login-submit').click();
  await page.waitForURL((url) => !url.pathname.startsWith('/login'), { timeout: 30_000 });
  log(`login landed on ${page.url()}`);

  log('open catalog plugin route');
  await page.goto(`${baseUrl}${catalogPath}`, { waitUntil: 'domcontentloaded' });
  await page.locator('#openerp-web-root').waitFor({ state: 'visible', timeout: 30_000 });
  await page.locator('#catalog-admin-screen').waitFor({ state: 'visible', timeout: 30_000 });
  const typeRow = page.locator('[id^="catalog-admin-type-row-"]:not([id*="-actions-"])').first();
  await typeRow.waitFor({ state: 'visible', timeout: 30_000 });
  await typeRow.click();
  await page.locator('#catalog-admin-table').waitFor({ state: 'visible', timeout: 30_000 });
  log('catalog screen and items rendered');

  log('trigger the real forgot-password flow (outbox email event) in the same tab');
  const forgotResponse = page.waitForResponse(
    (response) =>
      response.url().includes('/api/v1/auth/forgot-password') && response.request().method() === 'POST',
    { timeout: 30_000 },
  );
  await page.goto(`${baseUrl}/forgot-password`, { waitUntil: 'domcontentloaded' });
  await page.locator('#auth-forgot-password-inp-1').fill(email);
  await page.locator('#auth-forgot-password-btn-1').click();
  const response = await forgotResponse;
  log(`forgot-password HTTP ${response.status()}`);
  await page.waitForTimeout(500);

  await context.close();
  await browser.close();

  if (!requests.length) throw new Error('The browser emitted no traced API requests');

  const traceIds = new Set(requests.map((item) => parseTraceparent(item.traceparent)?.traceId));
  if (traceIds.size !== 1 || traceIds.has(undefined)) {
    throw new Error(`Expected one browser trace id, saw ${[...traceIds].join(',')}`);
  }
  const traceId = [...traceIds][0];

  const runtimeRequest = requests.find((item) =>
    item.url.includes('/api/v1/plugins/runtime/catalog/api/v1/catalog/types'),
  );
  if (!runtimeRequest) throw new Error('No catalog plugin-runtime request was traced');
  const browserSpan = parseTraceparent(runtimeRequest.traceparent);

  log(`web trace=${traceId} catalog browser span=${browserSpan.spanId}`);

  const snapshot = await pollForOutbox(traceId);
  const spans = snapshot.spans.filter((span) => span.trace_id === traceId);
  log(`collector spans in trace=${spans.length}`);

  const coreServer = findByParent(spans, traceId, browserSpan.spanId, (span) =>
    span.service === 'openerp-backend' &&
    span.kind === 2 &&
    (span.attributes['url.path'] || '').includes('/api/v1/plugins/runtime/catalog/'),
  );
  const pluginServer = coreServer
    ? findByParent(spans, traceId, coreServer.span_id, (span) =>
        span.kind === 2 && (span.attributes['url.path'] || '').includes('/api/v1/catalog/types'))
    : undefined;
  const pluginGrpcClient = pluginServer
    ? findByParent(spans, traceId, pluginServer.span_id, (span) =>
        span.kind === 3 && span.attributes['rpc.system'] === 'grpc')
    : undefined;
  const gatewayServer = pluginGrpcClient
    ? findByParent(spans, traceId, pluginGrpcClient.span_id, (span) =>
        span.kind === 2 && span.attributes['rpc.service'] === 'openerp.plugin.data.v1.PluginDataService')
    : undefined;
  const gatewayPostgres = gatewayServer
    ? findByParent(spans, traceId, gatewayServer.span_id, (span) =>
        span.attributes['db.system'] === 'postgresql')
    : undefined;
  const redisSpan =
    (pluginServer &&
      findByParent(spans, traceId, pluginServer.span_id, (span) => span.attributes['db.system'] === 'redis')) ||
    (coreServer &&
      findByParent(spans, traceId, coreServer.span_id, (span) => span.attributes['db.system'] === 'redis')) ||
    spans.find((span) => span.attributes['db.system'] === 'redis');

  const checks = [
    ['browser traceparent on catalog runtime request', Boolean(runtimeRequest), runtimeRequest?.traceparent],
    ['Core HTTP server span parented by browser span', Boolean(coreServer), coreServer?.span_id],
    ['plugin HTTP server span parented by Core span', Boolean(pluginServer), pluginServer?.span_id],
    ['plugin gRPC client span parented by plugin span', Boolean(pluginGrpcClient), pluginGrpcClient?.span_id],
    ['gateway gRPC server span parented by plugin client', Boolean(gatewayServer), gatewayServer?.span_id],
    ['gateway PostgreSQL span parented by gateway server', Boolean(gatewayPostgres), gatewayPostgres?.span_id],
    ['Redis span in the same trace', Boolean(redisSpan), redisSpan?.span_id],
    ['outbox Kafka producer span in the same trace', Boolean(snapshot.producer), snapshot.producer?.span_id],
    ['outbox consumer span in the same trace', Boolean(snapshot.consumer), snapshot.consumer?.span_id],
    [
      'outbox consumer parented by Kafka producer span',
      Boolean(snapshot.producer && snapshot.consumer &&
        snapshot.consumer.parent_span_id === snapshot.producer.span_id),
      `${snapshot.consumer?.parent_span_id} <- ${snapshot.producer?.span_id}`,
    ],
  ].map(([name, passed, detail]) => ({ name, status: passed ? 'PASS' : 'FAIL', detail }));

  const rawSubset = [];
  for (const doc of snapshot.docs) {
    const matching = (doc.resourceSpans || []).filter((resourceSpans) =>
      (resourceSpans.scopeSpans || []).some((scopeSpans) =>
        (scopeSpans.spans || []).some((span) => span.traceId === traceId)));
    if (matching.length) rawSubset.push({ resourceSpans: matching });
  }

  const evidence = {
    generated_at: new Date().toISOString(),
    trace_id: traceId,
    browser: {
      base_url: baseUrl,
      catalog_path: catalogPath,
      requests,
      catalog_request: runtimeRequest,
      catalog_browser_span: browserSpan,
    },
    chain: {
      browser: browserSpan,
      core_http_server: coreServer || null,
      plugin_http_server: pluginServer || null,
      plugin_grpc_client: pluginGrpcClient || null,
      gateway_grpc_server: gatewayServer || null,
      gateway_postgresql: gatewayPostgres || null,
      redis: redisSpan || null,
    },
    outbox: {
      producer: snapshot.producer || null,
      consumer: snapshot.consumer || null,
      consumer_parent_is_producer:
        Boolean(snapshot.producer && snapshot.consumer &&
          snapshot.consumer.parent_span_id === snapshot.producer.span_id),
    },
    checks,
    spans,
  };

  const browserHeaderLines = requests.map((request) => {
    const parsed = parseTraceparent(request.traceparent);
    const core = spans.find(
      (span) =>
        span.trace_id === parsed?.traceId &&
        span.parent_span_id === parsed?.spanId &&
        span.service === 'openerp-backend' &&
        span.kind === 2,
    );
    return [
      `browser traceparent=${request.traceparent}`,
      `query_id=${request.query_id}`,
      `plugin_key=${request.plugin_key || '-'}`,
      `url=${request.url}`,
      `core_span=${core?.span_id || 'n/a'}`,
      `core_parent=${core?.parent_span_id || 'n/a'}`,
    ].join(' ');
  });

  const evidenceFile = path.join(evidenceDir, `s19-tr15-otel-web-core-${stamp}.json`);
  const rawFile = path.join(evidenceDir, `s19-tr15-otel-collector-subset-${stamp}.json`);
  const logFile = path.join(evidenceDir, `s19-tr15-otel-web-core-${stamp}.log`);
  const browserHeaderFile = path.join(evidenceDir, `s19-tr15-otel-browser-headers-${stamp}.log`);
  fs.writeFileSync(evidenceFile, `${JSON.stringify(evidence, null, 2)}\n`);
  fs.writeFileSync(rawFile, `${JSON.stringify(rawSubset, null, 2)}\n`);
  fs.writeFileSync(browserHeaderFile, `${browserHeaderLines.join('\n')}\n`);

  for (const check of checks) log(`${check.status} ${check.name} (${check.detail ?? ''})`);
  for (const line of browserHeaderLines) log(line);
  log(`evidence=${evidenceFile}`);
  log(`raw_subset=${rawFile}`);
  log(`browser_headers=${browserHeaderFile}`);
  fs.writeFileSync(logFile, `${logs.join('\n')}\n`);

  const failed = checks.filter((check) => check.status === 'FAIL');
  if (failed.length) {
    console.error(`[otel-web] ${failed.length} chain check(s) failed`);
    process.exitCode = 1;
  }
}

run().catch((error) => {
  console.error(`[otel-web] FAILED: ${error.stack || error.message}`);
  process.exitCode = 1;
});
