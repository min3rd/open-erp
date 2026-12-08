#!/usr/bin/env node
/**
 * Sprint 20 / FEAT-65 (TASK-584, TASK-585): one-command on-premise installer.
 *
 * State machine: preflight -> secrets -> render -> images -> start -> health ->
 * first-run -> plugins -> summary. Every step is idempotent; `--resume` skips
 * steps already recorded as DONE in `<out>/installer-state.json`.
 *
 * Local Windows 10 + Docker Desktop (documented D3 scope):
 *   node scripts/onprem/install.mjs --local --email=admin@example.com \
 *        --company="Open ERP" [--port=8080]
 *
 * Linux production:
 *   node scripts/onprem/install.mjs --domain=erp.example.com \
 *        --email=admin@example.com --company="Acme" [--admin-name="Acme Admin"]
 *
 * Other flags:
 *   --allow-http            explicit HTTP on a Linux host (warning)
 *   --tls                   force TLS profile in local mode (requires --domain)
 *   --fresh                 remove only the on-prem stack/volumes before install
 *   --rebuild               rebuild backend/web images even when they exist
 *   --bundle-dir=<dir>      load images from an offline image bundle
 *   --out=<dir>             runtime directory (default deployments/onprem/runtime)
 *   --skip-preflight        QA-only; never use on a supported host
 *
 * Exit codes: 0 OK, 10 PREFLIGHT, 15 SECRETS (admin password policy),
 * 20 IMAGE, 30 START, 40 HEALTH, 50 FIRST_RUN, 55 PLUGINS.
 */
import { spawnSync } from 'node:child_process';
import { createHash, generateKeyPairSync, randomBytes, randomUUID } from 'node:crypto';
import {
  chmodSync, chownSync, existsSync, mkdirSync, readFileSync, rmSync, statfsSync,
  writeFileSync,
} from 'node:fs';
import http from 'node:http';
import https from 'node:https';
import { createConnection } from 'node:net';
import { arch, platform, totalmem } from 'node:os';
import { dirname, join, resolve, sep } from 'node:path';
import { generateAdminPassword, validateAdminPassword } from './lib/admin-password.mjs';

const EXIT = {
  OK: 0,
  PREFLIGHT: 10,
  SECRETS: 15,
  IMAGE: 20,
  START: 30,
  HEALTH: 40,
  FIRST_RUN: 50,
  PLUGINS: 55,
};

const ROOT = process.cwd();
const COMPOSE_FILE = join(ROOT, 'deployments', 'onprem', 'docker-compose.onprem.yml');
const BACKEND_DOCKERFILE = join(ROOT, 'deployments', 'onprem', 'backend-bundle', 'Dockerfile');
const WEB_DOCKERFILE = join(ROOT, 'deployments', 'onprem', 'web-bundle', 'Dockerfile');
const OPTIONAL_PLUGINS = ['attendance', 'document-template', 'in-app-notification', 'office-webapp'];
const EXPECTED_PLUGIN_COUNT = 9;

const args = process.argv.slice(2);
const flag = (name) => args.find((arg) => arg === `--${name}`);
const value = (name, fallback) => {
  const found = args.find((arg) => arg.startsWith(`--${name}=`));
  return found ? found.slice(name.length + 3) : fallback;
};

const outDir = resolve(value('out', join('deployments', 'onprem', 'runtime')));
const skipPreflight = Boolean(flag('skip-preflight'));
const resume = Boolean(flag('resume'));
const localMode = Boolean(flag('local'));
const fresh = Boolean(flag('fresh'));
const rebuild = Boolean(flag('rebuild'));
const bundleDir = value('bundle-dir', '');
const domain = value('domain', '').trim();
const email = value('email', '').trim();
const company = value('company', 'Open ERP').trim();
const requestedPort = Number.parseInt(value('port', process.env.OPENERP_HTTP_PORT || '8080'), 10);
const httpPort = Number.isFinite(requestedPort) && requestedPort > 0 ? requestedPort : 8080;
const allowHttpFlag = Boolean(flag('allow-http'));
const tlsFlag = Boolean(flag('tls'));
// Local mode defaults to plain HTTP on localhost (D3 one-command scope). TLS is
// opt-in with `--tls --domain=...`; Linux keeps HTTPS-by-default unless the
// operator explicitly accepts HTTP.
const tlsMode = tlsFlag || (!localMode && !allowHttpFlag && Boolean(domain));
const allowHttp = !tlsMode;
const publicHost = domain || 'localhost';
const publicUrl = tlsMode
  ? `https://${publicHost}`
  : `http://${publicHost}${httpPort === 80 ? '' : `:${httpPort}`}`;
// Health/first-run probes always use the host-published web port over plain
// HTTP; TLS termination (profile `tls`) is a documented, untested-in-D3 layer
// and may use a self-signed certificate the installer must not validate.
const internalBaseUrl = `http://127.0.0.1:${httpPort}`;
const backendImage = process.env.OPENERP_BACKEND_IMAGE || 'openerp-backend-onprem:1.0.0';
const webImage = process.env.OPENERP_WEB_IMAGE || 'openerp-web-onprem:1.0.0';
const logPath = join(outDir, 'install.log');
const statePath = join(outDir, 'installer-state.json');
const envPath = join(outDir, '.env');
const secretsDir = join(outDir, 'secrets');
const composeArgs = ['compose', '-p', 'openerp-onprem', '--env-file', envPath, '-f', COMPOSE_FILE];

function slash(valueToConvert) {
  return String(valueToConvert).replaceAll('\\', '/');
}

function log(message, data = {}) {
  const entry = { at: new Date().toISOString(), level: 'INFO', message, ...redact(data) };
  mkdirSync(outDir, { recursive: true });
  writeFileSync(logPath, `${JSON.stringify(entry)}\n`, { flag: 'a', mode: 0o600 });
  console.log(message);
}

function logLevel(level, message, data = {}) {
  const entry = { at: new Date().toISOString(), level, message, ...redact(data) };
  mkdirSync(outDir, { recursive: true });
  writeFileSync(logPath, `${JSON.stringify(entry)}\n`, { flag: 'a', mode: 0o600 });
  console.log(`${level === 'FAIL' ? 'FAIL' : level} ${message}`);
}

function redact(data) {
  const copy = {};
  for (const [key, item] of Object.entries(data)) {
    copy[key] = /secret|password|token|key/i.test(key) && typeof item === 'string'
      ? '<redacted>' : item;
  }
  return copy;
}

function state() {
  if (!existsSync(statePath)) {
    return { version: 2, created_at: new Date().toISOString(), steps: {} };
  }
  try {
    return JSON.parse(readFileSync(statePath, 'utf8'));
  } catch {
    return { version: 2, created_at: new Date().toISOString(), steps: {} };
  }
}

function saveState(current) {
  current.updated_at = new Date().toISOString();
  mkdirSync(outDir, { recursive: true });
  writeFileSync(statePath, `${JSON.stringify(current, null, 2)}\n`, { mode: 0o600 });
}

async function step(current, name, fn) {
  if (resume && current.steps[name] === 'DONE') {
    log(`resume: ${name} already done`);
    return;
  }
  log(`${name}: start`);
  await fn();
  current.steps[name] = 'DONE';
  saveState(current);
  log(`${name}: DONE`);
}

function run(command, commandArgs, options = {}) {
  return spawnSync(command, commandArgs, {
    cwd: options.cwd || ROOT,
    encoding: 'utf8',
    stdio: options.inherit ? 'inherit' : 'pipe',
    env: { ...process.env, ...(options.env || {}) },
    timeout: options.timeout,
  });
}

/** Windows `.cmd` shims (npm/mvn) must go through cmd.exe. */
function runTool(name, toolArgs, options = {}) {
  if (process.platform === 'win32' && (name === 'mvn' || name === 'npm')) {
    const quoted = toolArgs
      .map((item) => (/[\s"]/.test(item) ? `"${String(item).replace(/"/g, '""')}"` : item))
      .join(' ');
    return run('cmd.exe', ['/d', '/s', '/c', `${name} ${quoted}`], options);
  }
  return run(name, toolArgs, options);
}

function runOrFail(command, commandArgs, code, label, options = {}) {
  const result = options.tool
    ? runTool(command, commandArgs, options)
    : run(command, commandArgs, options);
  if (result.status !== 0) {
    const detail = result.error ? result.error.message : (result.stderr || result.stdout || '').trim();
    logLevel('FAIL', `${label}: ${detail}`);
    process.exit(code);
  }
  return result;
}

function commandOutput(command, commandArgs) {
  const result = run(command, commandArgs);
  return result.status === 0 ? String(result.stdout || '').trim() : '';
}

function isPortOwnedByOnprem(port) {
  const listing = commandOutput('docker', ['ps', '--format', '{{.Names}}\t{{.Ports}}']);
  return listing.split(/\r?\n/).some((line) => line.startsWith('openerp-onprem-web')
    && new RegExp(`:${port}->`).test(line));
}

function portOpen(port) {
  return new Promise((resolveOpen) => {
    const socket = createConnection({ host: '127.0.0.1', port });
    let settled = false;
    const done = (open) => {
      if (settled) {
        return;
      }
      settled = true;
      socket.destroy();
      resolveOpen(open);
    };
    socket.setTimeout(800);
    socket.once('connect', () => done(true));
    socket.once('timeout', () => done(false));
    socket.once('error', () => done(false));
  });
}

function freeDiskGb(target) {
  try {
    mkdirSync(target, { recursive: true });
    const stats = statfsSync(target);
    return (stats.bavail * stats.bsize) / (1024 ** 3);
  } catch {
    return null;
  }
}

function httpRequest(url, options = {}) {
  return new Promise((resolveRequest) => {
    let parsed;
    try {
      parsed = new URL(url);
    } catch (error) {
      resolveRequest({ status: 0, body: '', error: error.message });
      return;
    }
    const client = parsed.protocol === 'https:' ? https : http;
    const request = client.request(parsed, {
      method: options.method || 'GET',
      headers: options.headers || {},
      timeout: options.timeoutMs || 5000,
    }, (response) => {
      let body = '';
      response.setEncoding('utf8');
      response.on('data', (chunk) => { body += chunk; });
      response.on('end', () => resolveRequest({ status: response.statusCode, body }));
    });
    request.on('timeout', () => {
      request.destroy();
      resolveRequest({ status: 0, body: '', error: 'timeout' });
    });
    request.on('error', (error) => resolveRequest({ status: 0, body: '', error: error.message }));
    if (options.body) {
      request.write(options.body);
    }
    request.end();
  });
}

function httpDateSkewMs() {
  return new Promise((resolveSkew) => {
    const request = https.request({
      method: 'HEAD', host: 'www.cloudflare.com', path: '/', timeout: 5000,
    }, (response) => {
      const header = response.headers.date;
      response.resume();
      if (!header) {
        resolveSkew(null);
        return;
      }
      const remote = Date.parse(header);
      resolveSkew(Number.isFinite(remote) ? Date.now() - remote : null);
    });
    request.on('timeout', () => { request.destroy(); resolveSkew(null); });
    request.on('error', () => resolveSkew(null));
    request.end();
  });
}

async function clockSkewMs() {
  if (platform() === 'linux') {
    const timeSync = spawnSync('timedatectl', ['timesync-status'], { encoding: 'utf8' });
    if (timeSync.status === 0) {
      const offset = timeSync.stdout.match(/Offset:\s*([+-]?[\d.]+)(us|ms|s)\b/);
      if (offset) {
        const valueMs = Number.parseFloat(offset[1]);
        return offset[2] === 's' ? valueMs * 1000 : offset[2] === 'us' ? valueMs / 1000 : valueMs;
      }
    }
    const chrony = spawnSync('chronyc', ['tracking'], { encoding: 'utf8' });
    if (chrony.status === 0) {
      const systemTime = chrony.stdout.match(/System time\s*:\s*([+-]?[\d.]+)\s*seconds/);
      if (systemTime) {
        return Number.parseFloat(systemTime[1]) * 1000;
      }
    }
    return httpDateSkewMs();
  }
  if (platform() === 'win32') {
    const w32tm = spawnSync('w32tm', ['/stripchart', '/computer:time.windows.com', '/samples:1',
      '/dataonly'], { encoding: 'utf8', timeout: 8000 });
    if (w32tm.status === 0) {
      const offset = w32tm.stdout.match(/,\s*([+-][\d.]+)s/);
      if (offset) {
        return Number.parseFloat(offset[1]) * 1000;
      }
    }
    return httpDateSkewMs();
  }
  return httpDateSkewMs();
}

async function preflight() {
  const failures = [];
  const warn = (code, detail) => logLevel('WARN', `preflight: ${code} ${detail}`);
  const fail = (code, detail, remediation) => failures.push({ code, detail, remediation });

  if (platform() === 'linux') {
    // supported production host
  } else if (platform() === 'win32' && localMode) {
    log('preflight: local Windows 10 / Docker Desktop mode', {});
  } else {
    fail('UNSUPPORTED_OS', `expected linux${localMode ? ' or win32' : ''}, got ${platform()}`,
      'run on Linux, or pass --local on Windows 10 + Docker Desktop');
  }
  if (arch() !== 'x64') {
    fail('UNSUPPORTED_ARCH', `expected x86_64, got ${arch()}`, 'use an x86_64 host');
  }

  const dockerVersion = run('docker', ['--version']);
  if (dockerVersion.status !== 0) {
    fail('DOCKER_MISSING', 'docker CLI not found',
      'install Docker Engine/Desktop and make `docker` available on PATH');
  }
  const composeVersion = run('docker', ['compose', 'version']);
  if (composeVersion.status !== 0) {
    fail('COMPOSE_MISSING', 'docker compose plugin not found',
      'install the Docker Compose v2 plugin (`docker compose version`)');
  }
  let dockerOsType = '';
  if (dockerVersion.status === 0) {
    const info = run('docker', ['info', '--format', '{{.OSType}}'], { timeout: 20000 });
    if (info.status !== 0) {
      fail('DOCKER_UNAVAILABLE', 'Docker daemon is not reachable',
        'start Docker Desktop/Engine and rerun; `docker info` must succeed');
    } else {
      dockerOsType = String(info.stdout || '').trim().toLowerCase();
      if (dockerOsType !== 'linux') {
        fail('DOCKER_NOT_LINUX_CONTAINERS', `Docker daemon OSType=${dockerOsType || 'unknown'}`,
          'switch Docker Desktop to Linux containers (the on-prem images are Linux)');
      }
    }
  }

  const memoryGb = totalmem() / (1024 ** 3);
  if (localMode) {
    if (memoryGb < 8) {
      warn('RAM_LOW', `available ${memoryGb.toFixed(1)} GiB; 16 GiB recommended`);
    } else if (memoryGb < 16) {
      warn('RAM_RECOMMENDED', `available ${memoryGb.toFixed(1)} GiB; 16 GiB recommended`);
    }
  } else if (memoryGb < 8) {
    fail('RAM_TOO_LOW', `available ${memoryGb.toFixed(1)} GiB; minimum 8 GiB`,
      'add RAM or move to a larger host');
  } else if (memoryGb < 16) {
    warn('RAM_RECOMMENDED', `available ${memoryGb.toFixed(1)} GiB; 16 GiB recommended`);
  }

  const diskGb = freeDiskGb(outDir);
  if (diskGb === null) {
    if (localMode) {
      warn('DISK_UNKNOWN', `cannot determine free space for ${outDir}`);
    } else {
      fail('DISK_UNKNOWN', `cannot determine free space for ${outDir}`,
        'verify the runtime directory is on a writable filesystem with `df -h`');
    }
  } else if (localMode ? diskGb < 10 : diskGb < 40) {
    fail('DISK_LOW', `${diskGb.toFixed(1)} GiB free at ${outDir}; minimum ${localMode ? 10 : 40} GiB`,
      'free disk space or move --out to a larger volume');
  } else if (diskGb < 40) {
    warn('DISK_RECOMMENDED', `${diskGb.toFixed(1)} GiB free; 100 GiB recommended`);
  }

  if (email && !/^[^@\s]+@[^@\s]+\.[^@\s]+$/.test(email)) {
    fail('EMAIL_INVALID', 'admin email is not a valid address',
      'pass --email=admin@example.com');
  }
  if (!email) {
    fail('EMAIL_REQUIRED', 'admin email is required for first-run',
      'pass --email=admin@example.com');
  }
  if (!localMode && !domain && !allowHttpFlag) {
    fail('DOMAIN_REQUIRED', 'provide --domain or explicit --allow-http',
      'pass --domain=erp.example.com (HTTPS) or --allow-http for a lab install');
  }
  if (tlsFlag && !domain) {
    fail('DOMAIN_REQUIRED', '--tls requires --domain',
      'pass --domain=erp.example.com or omit --tls');
  }
  if (domain && !localMode) {
    try {
      const dns = await import('node:dns/promises');
      await dns.lookup(domain);
      log('preflight: DNS resolved', { domain });
    } catch {
      fail('DNS_UNRESOLVED', `cannot resolve ${domain}`,
        'create the A/AAAA record and wait for DNS propagation before installing HTTPS');
    }
  }

  const skew = await clockSkewMs();
  if (skew === null) {
    if (localMode) {
      warn('CLOCK_SKEW', 'cannot determine clock source; continuing in local mode');
    } else {
      fail('CLOCK_SKEW', 'cannot verify clock synchronization',
        'enable NTP/chrony (`timedatectl timesync-status`) and rerun');
    }
  } else if (Math.abs(skew) > 5 * 60 * 1000) {
    fail('CLOCK_SKEW', `clock differs from reference by ${Math.round(skew / 1000)}s (limit 300s)`,
      'synchronize the host clock (NTP/chrony/w32tm) and rerun');
  }

  const ports = localMode
    ? [httpPort, ...(tlsMode ? [80, 443] : [])]
    : Array.from(new Set([80, 443, httpPort, 8080, 5432, 6379, 9090]));
  for (const port of ports) {
    if (await portOpen(port)) {
      if (isPortOwnedByOnprem(port)) {
        log(`preflight: port ${port} already served by the existing on-prem stack (resume)`);
        continue;
      }
      fail('PORT_IN_USE', `TCP port ${port} is already in use`,
        port === httpPort
          ? `stop the process using ${port} or pass --port=<free port>`
          : `stop the service using port ${port} or use a dedicated host`);
    }
  }

  if (failures.length > 0) {
    for (const failure of failures) {
      logLevel('FAIL', `preflight: ${failure.code} ${failure.detail} | remediation: ${failure.remediation}`);
    }
    process.exit(EXIT.PREFLIGHT);
  }
  log('preflight: OK', { local: localMode, dockerOsType, ports, domain: publicHost, tls: tlsMode });
}

function ensureSecret(name, bytes = 32, encoding = 'base64url') {
  const path = join(secretsDir, name);
  if (existsSync(path)) {
    return path;
  }
  mkdirSync(dirname(path), { recursive: true });
  const secret = randomBytes(bytes).toString(encoding);
  writeFileSync(path, secret, { mode: 0o600 });
  chmodSync(path, 0o600);
  return path;
}

/**
 * BUG-320: generate a policy-compliant admin password and never silently
 * rewrite an existing one. An invalid pre-existing file means an older or
 * hand-edited install; the operator must rotate deliberately.
 */
function ensureAdminPassword() {
  const path = join(secretsDir, 'bootstrap/admin-password');
  if (existsSync(path)) {
    const existing = readFileSync(path, 'utf8').trim();
    const check = validateAdminPassword(existing);
    if (!check.valid) {
      logLevel('FAIL', `secrets: ADMIN_PASSWORD_POLICY_INVALID missing=${check.missing.join(',')}`
        + ` length=${check.length} | remediation: delete ${path} and rerun only if first-run has`
        + ' not completed; otherwise change the admin password in the UI/API and update the file',
      { path });
      process.exit(EXIT.SECRETS);
    }
    return path;
  }
  mkdirSync(dirname(path), { recursive: true });
  const generated = generateAdminPassword(24);
  const check = validateAdminPassword(generated);
  if (!check.valid) {
    logLevel('FAIL', `secrets: ADMIN_PASSWORD_GENERATION_FAILED missing=${check.missing.join(',')}`,
      {});
    process.exit(EXIT.SECRETS);
  }
  writeFileSync(path, generated, { mode: 0o600 });
  chmodSync(path, 0o600);
  log('secrets: admin password generated (value not logged)', { length: generated.length });
  return path;
}

function ensureJwtKeys() {
  const dir = join(secretsDir, 'jwt');
  const publicPath = join(dir, 'publicKey.pem');
  const privatePath = join(dir, 'privateKey.pem');
  if (existsSync(publicPath) && existsSync(privatePath)) {
    return;
  }
  mkdirSync(dir, { recursive: true });
  const { publicKey, privateKey } = generateKeyPairSync('rsa', { modulusLength: 2048 });
  writeFileSync(privatePath, privateKey.export({ type: 'pkcs8', format: 'pem' }), { mode: 0o600 });
  writeFileSync(publicPath, publicKey.export({ type: 'spki', format: 'pem' }), { mode: 0o600 });
  chmodSync(privatePath, 0o600);
  chmodSync(publicPath, 0o600);
}

function ensureMtls() {
  const dir = join(secretsDir, 'tls');
  if (existsSync(join(dir, 'ca.crt')) && existsSync(join(dir, 'server.crt'))
      && existsSync(join(dir, 'client.crt'))) {
    return;
  }
  mkdirSync(dir, { recursive: true });
  const openssl = run('openssl', ['version']);
  if (openssl.status !== 0) {
    log('secrets: WARN openssl not available; mTLS material NOT generated', {});
    return;
  }
  const opensslRun = (commandArgs) => {
    const result = run('openssl', commandArgs, { cwd: dir });
    if (result.status !== 0) {
      throw new Error(result.stderr || `openssl ${commandArgs[0]} failed`);
    }
  };
  opensslRun(['genrsa', '-out', 'ca.key', '2048']);
  opensslRun(['req', '-x509', '-new', '-key', 'ca.key', '-sha256', '-days', '3650',
    '-subj', '/CN=Open-ERP On-Prem CA', '-out', 'ca.crt']);
  opensslRun(['genrsa', '-out', 'server.key', '2048']);
  opensslRun(['req', '-new', '-key', 'server.key', '-subj', `/CN=${domain || 'localhost'}`,
    '-out', 'server.csr']);
  opensslRun(['x509', '-req', '-in', 'server.csr', '-CA', 'ca.crt', '-CAkey', 'ca.key',
    '-CAcreateserial', '-out', 'server.crt', '-days', '825', '-sha256']);
  opensslRun(['genrsa', '-out', 'client.key', '2048']);
  opensslRun(['req', '-new', '-key', 'client.key', '-subj', '/CN=openerp-plugin-client',
    '-out', 'client.csr']);
  opensslRun(['x509', '-req', '-in', 'client.csr', '-CA', 'ca.crt', '-CAkey', 'ca.key',
    '-CAcreateserial', '-out', 'client.crt', '-days', '825', '-sha256']);
  for (const file of ['ca.key', 'server.key', 'client.key']) {
    chmodSync(join(dir, file), 0o600);
  }
  for (const file of ['server.csr', 'client.csr', 'ca.srl']) {
    if (existsSync(join(dir, file))) {
      rmSync(join(dir, file), { force: true });
    }
  }
}

function slugify(input) {
  return String(input || '')
    .normalize('NFD').replace(/[̀-ͯ]/g, '')
    .toLowerCase().trim()
    .replace(/đ/g, 'd')
    .replace(/[^a-z0-9]+/g, '-')
    .replace(/^-+|-+$/g, '')
    .slice(0, 60) || 'openerp';
}

function secretStep() {
  ensureJwtKeys();
  ensureMtls();
  ensureAdminPassword();
  for (const [name, bytes, encoding] of [
    ['security/aes.key', 32, 'base64'],
    ['db/password', 32, 'base64url'],
    ['redis/password', 32, 'base64url'],
    ['bootstrap/bootstrap.secret', 48, 'base64url'],
    ['bootstrap/setup.token', 32, 'base64url'],
    ['plugin/fanout.token', 48, 'base64url'],
    ['plugin/master.key', 32, 'base64'],
    ['backup/passphrase', 48, 'base64url'],
    ['doctpl/signed.secret', 32, 'base64url'],
    ['doctpl/verify.secret', 32, 'base64url'],
    ['doctpl/data.secret', 32, 'base64url'],
  ]) {
    ensureSecret(name, bytes, encoding);
  }
  for (const [name] of [
    ['security/aes.key'], ['db/password'], ['redis/password'],
    ['bootstrap/bootstrap.secret'], ['bootstrap/setup.token'],
    ['plugin/fanout.token'], ['plugin/master.key'], ['backup/passphrase'],
    ['doctpl/signed.secret'], ['doctpl/verify.secret'], ['doctpl/data.secret'],
  ]) {
    chmodSync(join(secretsDir, name), 0o600);
  }
  // The Redis container runs as UID 999 and reads this one file directly.
  if (typeof process.getuid === 'function' && process.getuid() === 0) {
    try {
      chownSync(join(secretsDir, 'redis/password'), 999, 999);
      chmodSync(join(secretsDir, 'redis/password'), 0o640);
    } catch (error) {
      log('secrets: WARN cannot chown redis password for UID 999', { error: error.message });
    }
  }
}

function renderConfig() {
  // BUG-318 / AC-S20-07: every required secret is generated in place. DB and
  // Redis passwords stay in 0600 files; the .env never contains their value.
  const env = [
    '# Generated by scripts/onprem/install.mjs. Do not edit by hand; mode 0600.',
    '# Secret VALUES are not stored here; compose mounts the secrets directory.',
    `OPENERP_PUBLIC_URL=${publicUrl}`,
    `OPENERP_DOMAIN=${publicHost}`,
    `OPENERP_ADMIN_EMAIL=${email || 'admin@localhost'}`,
    `OPENERP_ADMIN_FULL_NAME=${value('admin-name', 'Administrator')}`,
    `OPENERP_COMPANY_NAME=${company || 'Open-ERP'}`,
    `OPENERP_COMPANY_SLUG=${slugify(company || 'openerp')}`,
    'OPENERP_DB_NAME=openerp',
    'OPENERP_DB_USER=openerp',
    `OPENERP_BACKEND_IMAGE=${backendImage}`,
    `OPENERP_WEB_IMAGE=${webImage}`,
    'OPENERP_BUNDLE_VERSION=1.0.0',
    `OPENERP_HTTP_PORT=${httpPort}`,
    `OPENERP_SECRETS_DIR=${slash(secretsDir)}`,
    `OPENERP_CERTS_DIR=${slash(join(secretsDir, 'tls'))}`,
    `OPENERP_PROXY_CONF=${slash(join(outDir, 'proxy/nginx.conf'))}`,
    `OPENERP_ENV_FILE=${slash(envPath)}`,
    `OPENERP_ALLOW_HTTP=${allowHttp ? 'true' : 'false'}`,
    `OPENERP_TLS_MODE=${tlsMode ? 'true' : 'false'}`,
    '',
  ].join('\n');
  writeFileSync(envPath, env, { mode: 0o600 });
  const proxyTemplate = join(ROOT, 'deployments', 'onprem', 'proxy', 'nginx.conf.template');
  if (existsSync(proxyTemplate)) {
    mkdirSync(join(outDir, 'proxy'), { recursive: true });
    const rendered = readFileSync(proxyTemplate, 'utf8')
      .replaceAll('${OPENERP_DOMAIN}', domain || 'localhost');
    writeFileSync(join(outDir, 'proxy/nginx.conf'), rendered, { mode: 0o600 });
  }
  chmodSync(envPath, 0o600);
  const secretFiles = [
    'jwt/publicKey.pem', 'jwt/privateKey.pem', 'security/aes.key', 'db/password',
    'redis/password', 'bootstrap/bootstrap.secret', 'bootstrap/admin-password',
    'bootstrap/setup.token', 'plugin/fanout.token', 'plugin/master.key',
    'backup/passphrase', 'doctpl/signed.secret', 'doctpl/verify.secret', 'doctpl/data.secret',
  ];
  const summary = {
    installer_id: randomUUID(),
    generated_at: new Date().toISOString(),
    mode: localMode ? 'LOCAL' : 'PRODUCTION',
    domain: publicHost,
    public_url: publicUrl,
    http_port: httpPort,
    admin_email: email,
    company: company || 'Open-ERP',
    profile: tlsMode ? 'https' : 'http',
    secret_files: secretFiles.filter((name) => existsSync(join(secretsDir, name))).map((name) => ({
      name,
      path: name,
      sha256: createHash('sha256').update(readFileSync(join(secretsDir, name))).digest('hex'),
    })),
  };
  writeFileSync(join(outDir, 'install-summary.json'), `${JSON.stringify(summary, null, 2)}\n`,
    { mode: 0o600 });
  log('render: configuration rendered', { env: envPath, publicUrl, tls: tlsMode });
}

function imageExists(ref) {
  return run('docker', ['image', 'inspect', ref]).status === 0;
}

function loadBundleImages() {
  if (!bundleDir) {
    return false;
  }
  const dir = resolve(bundleDir);
  if (!existsSync(dir)) {
    logLevel('FAIL', `images: bundle dir not found ${dir}`, {});
    return false;
  }
  log('images: loading offline bundle with checksum verification', { dir });
  runOrFail('node', ['scripts/onprem/bundle-images.mjs', `--load=${dir}`], EXIT.IMAGE,
    'images: bundle load failed', { inherit: true });
  return true;
}

function buildBackendImage() {
  log('images: building backend bundle (Core + 9 plugins + fast-jar)');
  runOrFail('node', ['scripts/onprem/build-backend-bundle.mjs'], EXIT.IMAGE,
    'images: backend bundle build failed', { inherit: true });
  log('images: building backend Docker image', { image: backendImage });
  runOrFail('docker', ['build', '-f', BACKEND_DOCKERFILE, '-t', backendImage, ROOT], EXIT.IMAGE,
    'images: backend docker build failed', { inherit: true });
}

function buildWebImage() {
  log('images: building web assets');
  runOrFail('npm', ['run', 'web:build'], EXIT.IMAGE,
    'images: web build failed', { inherit: true, tool: true });
  log('images: building web Docker image', { image: webImage });
  runOrFail('docker', ['build', '-f', WEB_DOCKERFILE, '-t', webImage, ROOT], EXIT.IMAGE,
    'images: web docker build failed', { inherit: true });
}

function imagesStep() {
  const backendPresent = imageExists(backendImage);
  const webPresent = imageExists(webImage);
  log('images: initial state', { backendPresent, webPresent, rebuild });
  if (rebuild) {
    buildBackendImage();
    buildWebImage();
  } else {
    if (!backendPresent || !webPresent) {
      if (bundleDir) {
        loadBundleImages();
      } else {
        if (!backendPresent) {
          buildBackendImage();
        }
        if (!webPresent) {
          buildWebImage();
        }
      }
    }
  }
  if (!imageExists(backendImage)) {
    logLevel('FAIL', `images: MISSING_IMAGE ${backendImage}`, {});
    process.exit(EXIT.IMAGE);
  }
  if (!imageExists(webImage)) {
    logLevel('FAIL', `images: MISSING_IMAGE ${webImage}`, {});
    process.exit(EXIT.IMAGE);
  }
  log('images: ready', { backendImage, webImage });
}

function compose(argsForCompose, options = {}) {
  return run('docker', [...composeArgs, ...argsForCompose], options);
}

function freshStack() {
  if (!fresh) {
    return;
  }
  log('start: --fresh requested; removing only the on-prem compose stack and volumes', {});
  const downArgs = ['down', '--volumes', '--remove-orphans'];
  const result = run('docker', existsSync(envPath)
    ? [...composeArgs, ...downArgs]
    : ['compose', '-p', 'openerp-onprem', '-f', COMPOSE_FILE, ...downArgs]);
  if (result.status !== 0) {
    log('start: WARN compose down returned non-zero (stack may not exist)', {
      detail: (result.stderr || result.stdout || '').trim(),
    });
  }
  for (const volume of ['openerp-onprem-pgdata', 'openerp-onprem-redisdata',
    'openerp-onprem-storage']) {
    const inspect = run('docker', ['volume', 'inspect', volume]);
    if (inspect.status === 0) {
      run('docker', ['volume', 'rm', '-f', volume]);
    }
  }
  if (existsSync(statePath)) {
    rmSync(statePath, { force: true });
  }
  log('start: on-prem stack and volumes removed (dev infrastructure untouched)', {});
}

function startStep() {
  freshStack();
  const upArgs = ['up', '-d'];
  if (tlsMode) {
    upArgs.unshift('--profile', 'tls');
  }
  log('start: docker compose up', { tls: tlsMode, port: httpPort });
  const result = compose(upArgs, { inherit: true, timeout: 15 * 60 * 1000 });
  if (result.status !== 0) {
    logLevel('FAIL', 'start: docker compose up failed; run without --resume and inspect the log',
      { exit: result.status });
    process.exit(EXIT.START);
  }
}

function containerHealth(name) {
  const result = run('docker', ['inspect', '--format', '{{if .State.Health}}{{.State.Health.Status}}{{else}}{{.State.Status}}{{end}}', name]);
  return result.status === 0 ? String(result.stdout || '').trim() : 'MISSING';
}

async function waitForHealth(maxSeconds = 300) {
  const deadline = Date.now() + maxSeconds * 1000;
  const containers = ['openerp-onprem-postgres', 'openerp-onprem-redis',
    'openerp-onprem-backend', 'openerp-onprem-web'];
  let lastReport = 0;
  while (Date.now() < deadline) {
    const health = Object.fromEntries(containers.map((name) => [name, containerHealth(name)]));
    const web = await httpRequest(internalBaseUrl + '/', { timeoutMs: 3000 });
    const setup = await httpRequest(internalBaseUrl + '/api/v1/setup/status', { timeoutMs: 5000 });
    const ready = containers.every((name) => health[name] === 'healthy')
      && web.status === 200 && setup.status === 200;
    if (ready) {
      log('health: stack ready', { health, web: web.status, setup: setup.status });
      return;
    }
    if (Date.now() - lastReport > 10000) {
      lastReport = Date.now();
      log('health: waiting', {
        health, web: web.status, setup: setup.status,
        remaining: Math.max(0, Math.round((deadline - Date.now()) / 1000)),
      });
    }
    await new Promise((done) => setTimeout(done, 5000));
  }
  logLevel('FAIL', 'health: HEALTH_GATE_FAILED within 300s', {});
  const ps = run('docker', ['ps', '-a', '--filter', 'name=openerp-onprem']);
  console.error(ps.stdout || '');
  const logs = compose(['logs', '--tail=120', 'backend', 'web', 'postgres', 'redis']);
  console.error(logs.stdout || logs.stderr || '');
  process.exit(EXIT.HEALTH);
}

function readSecret(name) {
  const path = join(secretsDir, name);
  return existsSync(path) ? readFileSync(path, 'utf8').replace(/\r/g, '').trim() : '';
}

async function waitForFirstRun(maxSeconds = 180) {
  const deadline = Date.now() + maxSeconds * 1000;
  let status = null;
  while (Date.now() < deadline) {
    const response = await httpRequest(internalBaseUrl + '/api/v1/setup/status', { timeoutMs: 5000 });
    if (response.status === 200) {
      try {
        const payload = JSON.parse(response.body);
        status = payload.data || payload;
        const state = String(status.state || '');
        if (state === 'TENANT_READY' || state === 'READY') {
          log('first-run: tenant ready', { state, company: status.company_name });
          return status;
        }
        if (state === 'FAILED') {
          logLevel('FAIL', 'first-run: setup state FAILED', { status });
          break;
        }
      } catch {
        // keep polling while the API is warming up
      }
    }
    await new Promise((done) => setTimeout(done, 3000));
  }
  const backendLogs = run('docker', ['logs', 'openerp-onprem-backend', '--tail=300']);
  const text = `${backendLogs.stdout || ''}${backendLogs.stderr || ''}`;
  const policy = /FIRST_RUN_BOOTSTRAP_PASSWORD_POLICY_INVALID|Password does not meet the policy/.test(text);
  const failure = text.match(/FIRST_RUN_BOOTSTRAP_FAILED[^\n]*/);
  logLevel('FAIL', policy
    ? 'first-run: FIRST_RUN_BOOTSTRAP_PASSWORD_POLICY_INVALID; rotate the admin password file deliberately'
    : `first-run: setup did not reach TENANT_READY${failure ? ` (${failure[0].trim()})` : ''}`,
  { state: status ? status.state : null });
  return null;
}

async function login() {
  const password = readSecret('bootstrap/admin-password');
  if (!password) {
    logLevel('FAIL', 'first-run: admin password file is missing or empty', {});
    process.exit(EXIT.FIRST_RUN);
  }
  const payload = JSON.stringify({ email, password });
  const response = await httpRequest(internalBaseUrl + '/api/v1/auth/login', {
    method: 'POST',
    headers: { 'Content-Type': 'application/json', 'Content-Length': Buffer.byteLength(payload) },
    body: payload,
    timeoutMs: 15000,
  });
  if (response.status !== 200) {
    logLevel('FAIL', `first-run: admin login failed HTTP ${response.status}; the on-disk password may`
      + ' differ from the installed admin password. Change it deliberately and update the file.', {});
    process.exit(EXIT.FIRST_RUN);
  }
  let body = {};
  try {
    body = JSON.parse(response.body);
  } catch {
    body = {};
  }
  const token = body?.data?.access_token;
  if (!token) {
    logLevel('FAIL', 'first-run: login response has no access token', {});
    process.exit(EXIT.FIRST_RUN);
  }
  log('first-run: admin login OK', { email });
  return token;
}

async function firstRunStep() {
  const status = await waitForFirstRun();
  if (!status) {
    process.exit(EXIT.FIRST_RUN);
  }
  return login();
}

async function authGet(path, token) {
  return httpRequest(internalBaseUrl + path, {
    headers: { Authorization: `Bearer ${token}` }, timeoutMs: 15000,
  });
}

async function pluginInventory(token) {
  const response = await authGet('/api/v1/plugins/inprocess/inventory', token);
  if (response.status !== 200) {
    return { response, items: [] };
  }
  let items = [];
  try {
    items = JSON.parse(response.body)?.data?.items || [];
  } catch {
    items = [];
  }
  return { response, items };
}

async function pluginStep(token) {
  const inventory = await pluginInventory(token);
  if (inventory.response.status !== 200) {
    logLevel('FAIL', `plugins: cannot read inventory HTTP ${inventory.response.status}`, {});
    process.exit(EXIT.PLUGINS);
  }
  let items = inventory.items;
  // Startup provisioning is best-effort; if a locked default is not ACTIVE,
  // ask the setup retry endpoint (bootstrap secret) before installing optionals.
  const lockedKeys = ['catalog', 'org-structure', 'employee', 'form', 'workflow'];
  if (items.some((item) => lockedKeys.includes(item.plugin_key) && item.status !== 'ACTIVE')) {
    log('plugins: retrying default plugin provisioning', {
      states: Object.fromEntries(items
        .filter((item) => lockedKeys.includes(item.plugin_key))
        .map((item) => [item.plugin_key, item.status])),
    });
    const secret = readSecret('bootstrap/bootstrap.secret');
    const retry = await httpRequest(internalBaseUrl + '/api/v1/setup/plugins/retry', {
      method: 'POST',
      headers: {
        'Content-Type': 'application/json',
        'Content-Length': 2,
        'X-OPENERP-BOOTSTRAP-SECRET': secret,
      },
      body: '{}',
      timeoutMs: 180000,
    });
    log('plugins: retry response', { status: retry.status });
    await new Promise((done) => setTimeout(done, 5000));
    items = (await pluginInventory(token)).items;
  }
  log('plugins: inventory', { count: items.length,
    states: Object.fromEntries(items.map((item) => [item.plugin_key, item.status])) });
  if (items.length < EXPECTED_PLUGIN_COUNT) {
    logLevel('FAIL', `plugins: expected ${EXPECTED_PLUGIN_COUNT} bundled plugins, got ${items.length}`,
      {});
    process.exit(EXIT.PLUGINS);
  }
  for (const key of OPTIONAL_PLUGINS) {
    const current = items.find((item) => item.plugin_key === key);
    if (current && current.status === 'ACTIVE') {
      continue;
    }
    log(`plugins: installing ${key}`, {});
    const payload = '{}';
    const response = await httpRequest(internalBaseUrl + `/api/v1/tenant/plugins/${key}/install`, {
      method: 'POST',
      headers: {
        Authorization: `Bearer ${token}`,
        'Content-Type': 'application/json',
        'Content-Length': Buffer.byteLength(payload),
      },
      body: payload,
      timeoutMs: 120000,
    });
    let status = '';
    let code = '';
    try {
      const body = JSON.parse(response.body);
      code = body.code || '';
      status = body?.data?.status || '';
    } catch {
      status = '';
    }
    if (response.status !== 200 || status !== 'ACTIVE') {
      logLevel('FAIL', `plugins: install ${key} failed HTTP ${response.status}`
        + `${code ? ` code=${code}` : ''}${status ? ` status=${status}` : ''}`, {});
      process.exit(EXIT.PLUGINS);
    }
    log(`plugins: ${key} ACTIVE`, {});
  }
  const finalResponse = await authGet('/api/v1/plugins/inprocess/inventory', token);
  let finalItems = [];
  try {
    finalItems = JSON.parse(finalResponse.body)?.data?.items || [];
  } catch {
    finalItems = [];
  }
  const notActive = finalItems.filter((item) => item.status !== 'ACTIVE');
  if (finalResponse.status !== 200 || finalItems.length !== EXPECTED_PLUGIN_COUNT
      || notActive.length > 0) {
    logLevel('FAIL', `plugins: expected ${EXPECTED_PLUGIN_COUNT}/${EXPECTED_PLUGIN_COUNT} ACTIVE,`
      + ` got ${finalItems.length - notActive.length}/${finalItems.length}`, {
        notActive: notActive.map((item) => `${item.plugin_key}:${item.status}`),
      });
    process.exit(EXIT.PLUGINS);
  }
  log(`plugins: ${EXPECTED_PLUGIN_COUNT}/${EXPECTED_PLUGIN_COUNT} ACTIVE`, {});
}

function summaryStep() {
  const passwordFile = join(secretsDir, 'bootstrap/admin-password');
  const lines = [
    '',
    '================ Open-ERP on-premise installed ================',
    `URL              : ${publicUrl}`,
    `Admin email      : ${email}`,
    `Admin password   : ${passwordFile} (value never printed)`,
    `Runtime dir      : ${outDir}`,
    `Install log      : ${logPath}`,
    `Containers       : ${['postgres', 'redis', 'backend', 'web'].map((s) => `openerp-onprem-${s}`).join(', ')}`,
    tlsMode ? 'TLS profile      : enabled (proxy on 80/443)' : 'TLS profile      : disabled (HTTP localhost)',
    '',
    'Change the admin password after first login:',
    '  UI: Account / Security -> Change password',
    '  API: POST /api/v1/account/change-password with Authorization: Bearer <token>',
    `  Then update ${passwordFile} only if you keep it as the operator reference.`,
    '',
    'Operate:',
    `  status : docker compose -p openerp-onprem --env-file "${envPath}" -f "${COMPOSE_FILE}" ps`,
    `  logs   : docker compose -p openerp-onprem --env-file "${envPath}" -f "${COMPOSE_FILE}" logs -f backend`,
    `  backup : node scripts/onprem/backup.mjs backup --out=<dir> --passphrase-file="${slash(join(secretsDir, 'backup/passphrase'))}" --secrets-dir="${slash(secretsDir)}"`,
    `  doctor : node scripts/onprem/doctor.mjs --out=logs/doctor.json --db-container=openerp-onprem-postgres`,
    `  stop   : docker compose -p openerp-onprem --env-file "${envPath}" -f "${COMPOSE_FILE}" down`,
    '===============================================================',
    '',
  ];
  for (const line of lines) {
    console.log(line);
    writeFileSync(logPath, `${JSON.stringify({ at: new Date().toISOString(), level: 'INFO', message: line })}\n`,
      { flag: 'a', mode: 0o600 });
  }
}

async function main() {
  const current = state();
  if (resume) {
    log('resume: state loaded', { steps: Object.keys(current.steps) });
  }
  if (!skipPreflight) {
    await step(current, 'preflight', preflight);
  } else {
    log('preflight: SKIPPED (QA-only --skip-preflight)', {});
    current.steps.preflight = 'SKIPPED';
    saveState(current);
  }
  await step(current, 'secrets', secretStep);
  await step(current, 'render', renderConfig);
  await step(current, 'images', imagesStep);
  await step(current, 'start', startStep);
  await step(current, 'health', () => waitForHealth());
  const token = await (async () => {
    if (resume && current.steps['first_run'] === 'DONE') {
      log('resume: first-run already done; re-authenticating');
      return login();
    }
    log('first_run: start');
    const authToken = await firstRunStep();
    current.steps['first_run'] = 'DONE';
    saveState(current);
    log('first_run: DONE');
    return authToken;
  })();
  await step(current, 'plugins', () => pluginStep(token));
  await step(current, 'summary', summaryStep);
  process.exit(EXIT.OK);
}

main().catch((error) => {
  logLevel('FAIL', `installer: UNEXPECTED_ERROR ${error?.message || error}`, {});
  process.exit(EXIT.START);
});
