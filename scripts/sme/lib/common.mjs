#!/usr/bin/env node
/**
 * Shared helpers for the Sprint 22 SME infrastructure scripts (scripts/sme/*).
 * Cross-platform (Windows/macOS/Linux), dependency-free Node 22 ESM.
 * Never prints secret values; reads local defaults from the gitignored .env.
 */
import { spawnSync } from 'node:child_process';
import { existsSync, readFileSync } from 'node:fs';
import { dirname, relative, resolve } from 'node:path';
import { fileURLToPath } from 'node:url';

export const ROOT = resolve(dirname(fileURLToPath(import.meta.url)), '..', '..', '..');
export const COMPOSE_FILE = resolve(ROOT, 'docker-compose.yml');
export const EXTRAS_FILE = resolve(ROOT, 'docker-compose.extras.yml');
export const ENV_FILE = resolve(ROOT, '.env');
export const SECRETS_DIR = resolve(ROOT, 'deployments', 'docker', 'secrets');
export const BACKUPS_DIR = resolve(ROOT, 'backups');

export const CONTAINERS = {
  'postgres-primary': 'openerp-postgres-primary',
  redis: 'openerp-redis',
  backend: 'openerp-backend',
  web: 'openerp-web',
};
export const SERVICES = Object.keys(CONTAINERS);

export function toPosix(value) {
  return String(value).replaceAll('\\', '/');
}

export function relToRoot(target) {
  const r = relative(ROOT, target);
  return toPosix(r && !r.startsWith('..') ? r : target);
}

export function fail(code, message, exitCode = 1) {
  console.error(`[sme] ${code}: ${message}`);
  process.exit(exitCode);
}

export function log(message) {
  console.log(`[sme] ${message}`);
}

export function sleep(ms) {
  return new Promise((resolvePromise) => setTimeout(resolvePromise, ms));
}

/** Returns a flag value for `--name=value` or `--name value`. */
export function argValue(args, name, fallback = undefined) {
  for (let i = 0; i < args.length; i += 1) {
    const arg = args[i];
    if (arg === `--${name}` && i + 1 < args.length) {
      return args[i + 1];
    }
    if (arg.startsWith(`--${name}=`)) {
      return arg.slice(name.length + 3);
    }
  }
  return fallback;
}

export function hasFlag(args, name) {
  return args.includes(`--${name}`) || args.includes(`-${name}`);
}

export function hasHelp(args) {
  return hasFlag(args, 'help') || args.includes('-h');
}

/** Parses the gitignored root .env used by docker compose interpolation. */
export function loadEnvFile() {
  const env = {};
  if (!existsSync(ENV_FILE)) {
    return env;
  }
  for (const rawLine of readFileSync(ENV_FILE, 'utf8').split(/\r?\n/)) {
    const line = rawLine.trim();
    if (!line || line.startsWith('#')) {
      continue;
    }
    const eq = line.indexOf('=');
    if (eq <= 0) {
      continue;
    }
    const key = line.slice(0, eq).trim();
    let value = line.slice(eq + 1).trim();
    if ((value.startsWith('"') && value.endsWith('"')) || (value.startsWith("'") && value.endsWith("'"))) {
      value = value.slice(1, -1);
    }
    env[key] = value;
  }
  return env;
}

/** process.env > .env > fallback. */
export function configValue(key, fallback = undefined) {
  if (process.env[key] !== undefined && process.env[key] !== '') {
    return process.env[key];
  }
  const fileEnv = loadEnvFile();
  if (fileEnv[key] !== undefined && fileEnv[key] !== '') {
    return fileEnv[key];
  }
  return fallback;
}

export function dbConfig() {
  return {
    user: configValue('OPENERP_DB_USER', 'openerp'),
    name: configValue('OPENERP_DB_NAME', 'openerp'),
    password: configValue('OPENERP_DB_PASSWORD', 'openerp_dev_password'),
  };
}

export function redisPassword() {
  return configValue('OPENERP_REDIS_PASSWORD', 'openerp_redis_password');
}

export function spawnRaw(tool, args, options = {}) {
  return spawnSync(tool, args, {
    cwd: options.cwd ?? ROOT,
    env: options.env ?? process.env,
    stdio: options.stdio ?? 'inherit',
    encoding: options.encoding ?? 'utf8',
    input: options.input,
    maxBuffer: options.maxBuffer ?? 1024 * 1024 * 512,
    shell: options.shell ?? false,
    windowsHide: true,
  });
}

export function run(tool, args, options = {}) {
  const result = spawnRaw(tool, args, options);
  if (result.error) {
    fail(options.code ?? 'COMMAND_FAILED', `Cannot run "${tool}": ${result.error.message}`);
  }
  if (result.status !== 0 && !options.allowFailure) {
    const stderr = typeof result.stderr === 'string' ? result.stderr.trim() : '';
    fail(
      options.code ?? 'COMMAND_FAILED',
      `"${tool} ${args.slice(0, 3).join(' ')}" exited with code ${result.status}${stderr ? `: ${redact(stderr)}` : ''}`,
    );
  }
  return result;
}

export function capture(tool, args, options = {}) {
  return spawnRaw(tool, args, { ...options, stdio: ['ignore', 'pipe', 'pipe'], encoding: 'utf8' });
}

export function composeArgs(extra = [], { extras = false } = {}) {
  const args = ['compose', '-f', COMPOSE_FILE];
  if (extras) {
    args.push('-f', EXTRAS_FILE);
  }
  return [...args, ...extra];
}

export function compose(extra = [], options = {}) {
  return run('docker', composeArgs(extra, options), options);
}

export function composeCapture(extra = [], options = {}) {
  return capture('docker', composeArgs(extra, options), options);
}

export function ensureDocker() {
  const result = capture('docker', ['version', '--format', '{{.Server.Version}}']);
  if (result.error || result.status !== 0) {
    fail('DOCKER_UNAVAILABLE', 'Docker daemon is not reachable. Start Docker Desktop / docker engine and retry.');
  }
  return (result.stdout || '').trim();
}

export function dockerHealth(container) {
  const result = capture('docker', [
    'inspect', '--format',
    '{{.State.Status}}|{{if .State.Health}}{{.State.Health.Status}}{{else}}none{{end}}',
    container,
  ]);
  if (result.error || result.status !== 0) {
    return { exists: false, status: 'missing', health: 'missing' };
  }
  const [status, health] = (result.stdout || '').trim().split('|');
  return { exists: true, status: status || 'unknown', health: health || 'none' };
}

export function requireContainerRunning(service) {
  const container = CONTAINERS[service];
  const state = dockerHealth(container);
  if (!state.exists || state.status !== 'running') {
    fail('CONTAINER_NOT_RUNNING', `${service} (${container}) is not running. Run "npm run sme:up" first.`);
  }
  return container;
}

export async function waitForHealthy({
  timeoutSeconds = 300,
  intervalSeconds = 4,
  services = SERVICES,
  onProgress = null,
} = {}) {
  const startedAt = Date.now();
  const deadline = startedAt + timeoutSeconds * 1000;
  let states = {};
  let lastReport = 0;
  while (Date.now() <= deadline) {
    states = {};
    let allHealthy = true;
    for (const service of services) {
      const state = dockerHealth(CONTAINERS[service]);
      states[service] = state;
      if (!(state.exists && state.status === 'running' && state.health === 'healthy')) {
        allHealthy = false;
      }
    }
    const elapsed = Math.round((Date.now() - startedAt) / 1000);
    if (onProgress && Date.now() - lastReport >= 10000) {
      lastReport = Date.now();
      onProgress({ elapsed, states });
    }
    if (allHealthy) {
      return { ok: true, states, elapsedSeconds: elapsed };
    }
    await sleep(intervalSeconds * 1000);
  }
  return { ok: false, states, elapsedSeconds: Math.round((Date.now() - startedAt) / 1000) };
}

export function formatStates(states) {
  return SERVICES.map((service) => {
    const state = states[service] ?? { status: 'missing', health: 'missing' };
    return `${service}: ${state.status}/${state.health}`;
  }).join(', ');
}

export function redact(text) {
  return String(text)
    .replace(/(password|passwd|secret|token|api[_-]?key|private[_-]?key|aes-key)\s*[:=]\s*[^\s,}"']+/gi, '$1=<redacted>')
    .replace(/-----BEGIN [A-Z ]+PRIVATE KEY-----[\s\S]*?-----END [A-Z ]+PRIVATE KEY-----/g, '<redacted-private-key>')
    .replace(/redis:\/\/:[^@\s]+@/gi, 'redis://:<redacted>@');
}

export function runNodeScript(relativePath, extraArgs = [], options = {}) {
  return spawnRaw(process.execPath, [resolve(ROOT, relativePath), ...extraArgs], options);
}
