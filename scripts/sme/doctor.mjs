#!/usr/bin/env node
/**
 * `npm run sme:doctor` — diagnostic checks for the SME topology.
 *
 * Verifies: Docker engine, 4 containers healthy, PostgreSQL ready, Redis PING,
 * backend /q/health/ready, web /healthz, web SPA root, /api/ proxy (setup
 * status), and named data volumes. Never prints secrets.
 *
 * Usage: node scripts/sme/doctor.mjs [--json] [--help]
 */
import {
  capture,
  CONTAINERS,
  configValue,
  dbConfig,
  dockerHealth,
  fail,
  hasHelp,
  log,
  redact,
  SERVICES,
} from './lib/common.mjs';

const args = process.argv.slice(2);

if (hasHelp(args)) {
  console.log(`Usage: node scripts/sme/doctor.mjs [options]

Options:
  --json    Print machine-readable report
  --help    Show this help`);
  process.exit(0);
}

const checks = [];

function add(name, ok, detail = '') {
  checks.push({ name, ok: Boolean(ok), detail: redact(detail).replace(/\s+/g, ' ').trim().slice(0, 400) });
}

function execCapture(container, commandArgs) {
  return capture('docker', ['exec', container, ...commandArgs]);
}

async function httpProbe(url) {
  try {
    const response = await fetch(url, { signal: AbortSignal.timeout(5000), redirect: 'manual' });
    const text = await response.text();
    return { ok: response.ok, status: response.status, text };
  } catch (error) {
    return { ok: false, status: 0, text: error?.message ?? String(error) };
  }
}

async function main() {
  const dockerProbe = capture('docker', ['version', '--format', '{{.Server.Version}}']);
  add(
    'docker.engine',
    !dockerProbe.error && dockerProbe.status === 0,
    dockerProbe.status === 0 ? `server ${(dockerProbe.stdout || '').trim()}` : 'Docker daemon is not reachable',
  );

  const states = {};
  for (const service of SERVICES) {
    const state = dockerHealth(CONTAINERS[service]);
    states[service] = state;
    const ok = state.exists && state.status === 'running' && state.health === 'healthy';
    add(`container.${service}`, ok, `${CONTAINERS[service]} status=${state.status} health=${state.health}`);
  }

  const { user, name: dbName } = dbConfig();
  const pg = CONTAINERS['postgres-primary'];

  const pgReady = execCapture(pg, ['pg_isready', '-U', user, '-d', dbName]);
  add('postgres.ready', pgReady.status === 0, (pgReady.stdout || pgReady.stderr || '').trim() || 'pg_isready failed');

  const pgQuery = execCapture(pg, ['psql', '-U', user, '-d', dbName, '-tAc', 'SELECT current_database()']);
  add('postgres.query', pgQuery.status === 0 && (pgQuery.stdout || '').trim() === dbName, (pgQuery.stdout || pgQuery.stderr || '').trim());

  const redis = CONTAINERS.redis;
  const redisPing = execCapture(redis, ['sh', '-c', 'redis-cli --no-auth-warning -a "$REDIS_PASSWORD" ping']);
  add('redis.ping', redisPing.status === 0 && (redisPing.stdout || '').includes('PONG'), (redisPing.stdout || redisPing.stderr || '').trim());

  const backend = CONTAINERS.backend;
  const backendReady = execCapture(backend, ['curl', '-fsS', 'http://127.0.0.1:8080/q/health/ready']);
  let backendUp = false;
  let backendDetail = (backendReady.stderr || '').trim();
  if (backendReady.status === 0) {
    try {
      const parsed = JSON.parse(backendReady.stdout || '{}');
      backendUp = parsed.status === 'UP';
      backendDetail = `status=${parsed.status ?? 'unknown'} checks=${Array.isArray(parsed.checks) ? parsed.checks.length : 0}`;
    } catch {
      backendUp = false;
      backendDetail = 'invalid JSON from /q/health/ready';
    }
  }
  add('backend.ready', backendUp, backendDetail || 'backend readiness probe failed');

  const web = CONTAINERS.web;
  const webHealth = execCapture(web, ['wget', '-qO-', 'http://127.0.0.1:8080/healthz']);
  add('web.healthz', webHealth.status === 0 && (webHealth.stdout || '').includes('ok'), (webHealth.stdout || webHealth.stderr || '').trim());

  const httpPort = configValue('OPENERP_HTTP_PORT', '8080');
  const webRoot = await httpProbe(`http://127.0.0.1:${httpPort}/`);
  add(
    'web.spa',
    webRoot.ok && /<html/i.test(webRoot.text),
    `GET / status=${webRoot.status} bytes=${webRoot.text.length}`,
  );

  const apiProbe = await httpProbe(`http://127.0.0.1:${httpPort}/api/v1/setup/status`);
  let apiOk = apiProbe.ok;
  let apiDetail = `GET /api/v1/setup/status status=${apiProbe.status}`;
  if (apiProbe.ok) {
    try {
      const parsed = JSON.parse(apiProbe.text);
      apiOk = parsed.success === true && parsed.code != null;
      apiDetail = `status=${apiProbe.status} code=${parsed.code ?? 'unknown'}`;
    } catch {
      apiOk = false;
      apiDetail = `status=${apiProbe.status} non-JSON response`;
    }
  }
  add('api.proxy', apiOk, apiDetail);

  const volumesResult = capture('docker', ['volume', 'ls', '--format', '{{.Name}}']);
  const volumes = (volumesResult.stdout || '').split(/\r?\n/).map((v) => v.trim()).filter(Boolean);
  const expectedVolumes = ['openerp-pgdata', 'openerp-redisdata', 'openerp-storage'];
  const missingVolumes = expectedVolumes.filter((name) => !volumes.includes(name));
  add('volumes.named', volumesResult.status === 0 && missingVolumes.length === 0,
    missingVolumes.length === 0 ? expectedVolumes.join(', ') : `missing: ${missingVolumes.join(', ')}`);

  const passed = checks.filter((c) => c.ok).length;
  const failed = checks.length - passed;
  const ok = failed === 0;

  if (args.includes('--json')) {
    console.log(JSON.stringify({
      status: ok ? 'PASS' : 'FAIL',
      checks,
      summary: { passed, failed, total: checks.length },
    }, null, 2));
  } else {
    for (const check of checks) {
      console.log(`[${check.ok ? 'PASS' : 'FAIL'}] ${check.name}${check.detail ? ` — ${check.detail}` : ''}`);
    }
    console.log('');
    if (ok) {
      log(`doctor: PASS (${passed}/${checks.length} checks)`);
    } else {
      loggerFail(failed, checks.length);
    }
  }
  process.exit(ok ? 0 : 1);
}

function loggerFail(failed, total) {
  console.error(`[sme] doctor: FAIL (${failed} of ${total} checks failed)`);
}

main().catch((error) => fail('UNEXPECTED', redact(error?.message ?? String(error))));
