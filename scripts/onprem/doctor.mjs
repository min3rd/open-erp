#!/usr/bin/env node
/**
 * Sprint 20 / FEAT-69 (AC-S20-12): `openerp doctor --bundle` diagnostics.
 *
 *   node scripts/onprem/doctor.mjs [--bundle=<dir>] [--out=<file>]
 *
 * Exports app/bundle version, health, container status, disk/RAM, Flyway max
 * version and the last errors. Secrets/PII are redacted; output is capped at
 * 10 MB. Never prints secret values.
 */
import { spawnSync } from 'node:child_process';
import { existsSync, readFileSync, writeFileSync } from 'node:fs';
import { join, resolve } from 'node:path';

const args = process.argv.slice(2);
const value = (name, fallback) => {
  const found = args.find((arg) => arg.startsWith(`--${name}=`));
  return found ? found.slice(name.length + 3) : fallback;
};
const bundleDir = resolve(value('bundle', 'dist/onprem-bundle'));
const outFile = resolve(value('out', `logs/sprint20-onprem/doctor-${Date.now()}.json`));
const composeFile = resolve(value('compose-file', 'deployments/onprem/docker-compose.onprem.yml'));
const dbContainer = value('db-container', 'openerp-onprem-postgres');
const backendContainer = value('backend-container', 'openerp-onprem-backend');
const envFile = value('env-file', '');

function run(cmd) {
  const result = spawnSync(cmd[0], cmd.slice(1), { encoding: 'utf8' });
  return result.status === 0 ? result.stdout.trim() : `ERROR(${result.status}): ${result.stderr || ''}`.trim();
}

function redact(text) {
  return String(text)
    .replace(/(password|passwd|secret|token|api[_-]?key|private[_-]?key)\s*[:=]\s*[^\s,}]+/gi, '$1=<redacted>')
    .replace(/-----BEGIN [A-Z ]+PRIVATE KEY-----[\s\S]*?-----END [A-Z ]+PRIVATE KEY-----/g, '<redacted-private-key>')
    .replace(/[A-Za-z0-9+/=_-]{40,}/g, (match) => (match.length > 64 ? '<redacted-token>' : match));
}

const bundle = existsSync(join(bundleDir, 'manifest.json'))
  ? JSON.parse(readFileSync(join(bundleDir, 'manifest.json'), 'utf8')) : null;
const report = {
  generated_at: new Date().toISOString(),
  bundle_version: bundle?.bundle_version || null,
  image_count: bundle?.image_count || null,
  // In the default compose the host 8080 port is the web container, whose SPA
  // fallback answers /q/** with HTML. Probe the backend container directly.
  health: run(['docker', 'exec', backendContainer, 'curl', '-fsS',
    'http://127.0.0.1:8080/q/health/ready']),
  containers: run(['docker', 'ps', '--format', '{{.Names}}\t{{.Status}}\t{{.Image}}']),
  resources: run(['docker', 'stats', '--no-stream', '--format', '{{.Name}}\t{{.MemUsage}}\t{{.CPUPerc}}']),
  disk: run(['df', '-h', '.']),
  memory: process.platform === 'linux'
    ? run(['free', '-m'])
    : `NOT_APPLICABLE_${process.platform.toUpperCase()}: operator runbook step`,
  // BUG-319: `version` is varchar(50); `max(version)` is lexicographic and
  // reports 9.1.0 for a 10.2.1 database. installed_rank is the Flyway ordering.
  flyway: run(['docker', 'exec', dbContainer, 'psql', '-U',
    process.env.OPENERP_DB_USER || 'openerp', '-d', process.env.OPENERP_DB_NAME || 'openerp',
    '-t', '-A', '-c',
    'select version from flyway_schema_history where success = true order by installed_rank desc limit 1;']),
  last_errors: run(['docker', 'compose', ...(envFile ? ['--env-file', resolve(envFile)] : []),
    '-f', composeFile, 'logs', '--tail=200', 'backend']),
};
const text = redact(JSON.stringify(report, null, 2));
if (Buffer.byteLength(text) > 10 * 1024 * 1024) {
  console.error('doctor: REPORT_TOO_LARGE');
  process.exit(1);
}
writeFileSync(outFile, `${text}\n`, { mode: 0o600 });
console.log(`doctor: OK ${outFile} bytes=${Buffer.byteLength(text)}`);
