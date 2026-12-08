#!/usr/bin/env node
/**
 * Sprint 20 / FEAT-65 (TASK-584): one-command on-premise installer state machine.
 *
 * Scope of this task: preflight, secret generation, config render, resume and
 * idempotent state tracking. It does NOT pull/load images or start containers
 * (TASK-585 owns those steps and reuses this state file).
 *
 * Usage:
 *   node scripts/onprem/install.mjs --domain=erp.example.com --email=admin@example.com \
 *        --company="Acme" [--allow-http] [--resume] [--offline-bundle=/path/bundle.tar] \
 *        [--out=deployments/onprem/runtime]
 *
 * QA-only flags (never on a supported Linux host):
 *   --skip-preflight   render secrets/config on a non-Linux development host
 */
import { spawnSync } from 'node:child_process';
import { createHash, generateKeyPairSync, randomBytes, randomUUID } from 'node:crypto';
import {
  chmodSync, chownSync, existsSync, mkdirSync, readFileSync, rmSync, statSync, writeFileSync,
} from 'node:fs';
import { createConnection } from 'node:net';
import { arch, platform, totalmem } from 'node:os';
import { dirname, join, resolve, sep } from 'node:path';

const EXIT = {
  OK: 0,
  PREFLIGHT: 10,
  IMAGE: 20,
  START: 30,
  HEALTH: 40,
  FIRST_RUN: 50,
};

const args = process.argv.slice(2);
const flag = (name) => args.find((arg) => arg === `--${name}`);
const value = (name, fallback) => {
  const found = args.find((arg) => arg.startsWith(`--${name}=`));
  return found ? found.slice(name.length + 3) : fallback;
};

const outDir = resolve(value('out', join('deployments', 'onprem', 'runtime')));
const skipPreflight = Boolean(flag('skip-preflight'));
const resume = Boolean(flag('resume'));
const domain = value('domain', '');
const email = value('email', '');
const company = value('company', '');
const allowHttp = Boolean(flag('allow-http'));
const logPath = join(outDir, 'install.log');
const statePath = join(outDir, 'installer-state.json');

function log(message, data = {}) {
  const entry = { at: new Date().toISOString(), level: 'INFO', message, ...redact(data) };
  mkdirSync(outDir, { recursive: true });
  writeFileSync(logPath, `${JSON.stringify(entry)}\n`, { flag: 'a', mode: 0o600 });
  console.log(message);
}

function redact(data) {
  const copy = {};
  for (const [key, value] of Object.entries(data)) {
    copy[key] = /secret|password|token|key/i.test(key) && typeof value === 'string'
      ? '<redacted>' : value;
  }
  return copy;
}

function state() {
  if (!existsSync(statePath)) {
    return { version: 1, created_at: new Date().toISOString(), steps: {} };
  }
  try {
    return JSON.parse(readFileSync(statePath, 'utf8'));
  } catch {
    return { version: 1, created_at: new Date().toISOString(), steps: {} };
  }
}

function saveState(current) {
  current.updated_at = new Date().toISOString();
  mkdirSync(outDir, { recursive: true });
  writeFileSync(statePath, `${JSON.stringify(current, null, 2)}\n`, { mode: 0o600 });
}

function step(current, name, fn) {
  if (resume && current.steps[name] === 'DONE') {
    log(`resume: ${name} already done`);
    return;
  }
  log(`${name}: start`);
  fn();
  current.steps[name] = 'DONE';
  saveState(current);
  log(`${name}: DONE`);
}

function preflight() {
  const failures = [];
  if (platform() !== 'linux') {
    failures.push({ code: 'UNSUPPORTED_OS', detail: `expected linux, got ${platform()}` });
  }
  if (arch() !== 'x64') {
    failures.push({ code: 'UNSUPPORTED_ARCH', detail: `expected x86_64, got ${arch()}` });
  }
  const docker = spawnSync('docker', ['--version'], { encoding: 'utf8' });
  if (docker.status !== 0) {
    failures.push({ code: 'DOCKER_MISSING', detail: 'docker CLI not found' });
  }
  const compose = spawnSync('docker', ['compose', 'version'], { encoding: 'utf8' });
  if (compose.status !== 0) {
    failures.push({ code: 'COMPOSE_MISSING', detail: 'docker compose plugin not found' });
  }
  const memoryGb = totalmem() / (1024 ** 3);
  if (memoryGb < 8) {
    failures.push({ code: 'RAM_TOO_LOW', detail: `available ${memoryGb.toFixed(1)} GiB; minimum 8 GiB` });
  } else if (memoryGb < 16) {
    log('preflight: WARN RAM below recommended 16 GiB', { memoryGb });
  }
  if (docker.status === 0) {
    const info = spawnSync('docker', ['info', '--format', '{{.DockerRootDir}}'], { encoding: 'utf8' });
    if (info.status === 0) {
      try {
        const stat = statSync(info.stdout.trim());
        // statfs is not available on all Node platforms; warn only.
        if (stat) {
          log('preflight: docker root located', { dockerRoot: info.stdout.trim() });
        }
      } catch (error) {
        log('preflight: WARN cannot stat docker root', { error: error.message });
      }
    }
  }
  if (!domain && !allowHttp) {
    failures.push({ code: 'DOMAIN_REQUIRED', detail: 'provide --domain or explicit --allow-http' });
  }
  if (!allowHttp && email && !/^[^@\s]+@[^@\s]+\.[^@\s]+$/.test(email)) {
    failures.push({ code: 'EMAIL_INVALID', detail: 'admin email is not a valid address' });
  }
  if (failures.length > 0) {
    for (const failure of failures) {
      log(`preflight: FAIL ${failure.code}`, failure);
    }
    process.exit(EXIT.PREFLIGHT);
  }
  log('preflight: OK', { domain, email });
}

function ensureSecret(name, bytes = 32, encoding = 'base64url') {
  const path = join(outDir, 'secrets', name);
  if (existsSync(path)) {
    return path;
  }
  mkdirSync(dirname(path), { recursive: true });
  const secret = randomBytes(bytes).toString(encoding);
  writeFileSync(path, secret, { mode: 0o600 });
  chmodSync(path, 0o600);
  return path;
}

function ensureJwtKeys() {
  const dir = join(outDir, 'secrets', 'jwt');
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
  const dir = join(outDir, 'secrets', 'tls');
  if (existsSync(join(dir, 'ca.crt')) && existsSync(join(dir, 'server.crt'))
      && existsSync(join(dir, 'client.crt'))) {
    return;
  }
  mkdirSync(dir, { recursive: true });
  const openssl = spawnSync('openssl', ['version'], { encoding: 'utf8' });
  if (openssl.status !== 0) {
    log('secrets: WARN openssl not available; mTLS material NOT generated', {});
    return;
  }
  const run = (commandArgs) => {
    const result = spawnSync('openssl', commandArgs, { cwd: dir, encoding: 'utf8' });
    if (result.status !== 0) {
      throw new Error(result.stderr || `openssl ${commandArgs[0]} failed`);
    }
  };
  run(['genrsa', '-out', 'ca.key', '2048']);
  run(['req', '-x509', '-new', '-key', 'ca.key', '-sha256', '-days', '3650',
    '-subj', '/CN=Open-ERP On-Prem CA', '-out', 'ca.crt']);
  run(['genrsa', '-out', 'server.key', '2048']);
  run(['req', '-new', '-key', 'server.key', '-subj', `/CN=${domain || 'localhost'}`, '-out', 'server.csr']);
  run(['x509', '-req', '-in', 'server.csr', '-CA', 'ca.crt', '-CAkey', 'ca.key',
    '-CAcreateserial', '-out', 'server.crt', '-days', '825', '-sha256']);
  run(['genrsa', '-out', 'client.key', '2048']);
  run(['req', '-new', '-key', 'client.key', '-subj', '/CN=openerp-plugin-client', '-out', 'client.csr']);
  run(['x509', '-req', '-in', 'client.csr', '-CA', 'ca.crt', '-CAkey', 'ca.key',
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

function slugify(value) {
  return String(value || '')
    .normalize('NFD').replace(/[̀-ͯ]/g, '')
    .toLowerCase().trim()
    .replace(/đ/g, 'd')
    .replace(/[^a-z0-9]+/g, '-')
    .replace(/^-+|-+$/g, '')
    .slice(0, 60) || 'openerp';
}

function renderConfig() {
  // BUG-318 / AC-S20-07: every required secret is generated in place. DB and
  // Redis passwords stay in 0600 files; the .env never contains their value.
  const paths = {
    jwtPublic: join(outDir, 'secrets/jwt/publicKey.pem'),
    jwtPrivate: join(outDir, 'secrets/jwt/privateKey.pem'),
    aes: ensureSecret('security/aes.key', 32, 'base64'),
    dbPassword: ensureSecret('db/password', 32, 'base64url'),
    redisPassword: ensureSecret('redis/password', 32, 'base64url'),
    bootstrapSecret: ensureSecret('bootstrap/bootstrap.secret', 48, 'base64url'),
    adminPassword: ensureSecret('bootstrap/admin-password', 32, 'base64url'),
    fanout: ensureSecret('plugin/fanout.token', 48, 'base64url'),
    pluginMasterKey: ensureSecret('plugin/master.key', 32, 'base64'),
    setupToken: ensureSecret('bootstrap/setup.token', 32, 'base64url'),
    backupKey: ensureSecret('backup/passphrase', 48, 'base64url'),
    doctplSigned: ensureSecret('doctpl/signed.secret', 32, 'base64url'),
    doctplVerify: ensureSecret('doctpl/verify.secret', 32, 'base64url'),
    doctplData: ensureSecret('doctpl/data.secret', 32, 'base64url'),
  };
  for (const path of Object.values(paths)) {
    chmodSync(path, 0o600);
  }
  // The Redis container runs as UID 999 and reads this one file directly.
  // The backend entrypoint stages its own root-owned files and drops to 10001.
  if (typeof process.getuid === 'function' && process.getuid() === 0) {
    try {
      chownSync(paths.redisPassword, 999, 999);
      chmodSync(paths.redisPassword, 0o640);
    } catch (error) {
      log('secrets: WARN cannot chown redis password for UID 999', { error: error.message });
    }
  }
  const env = [
    '# Generated by scripts/onprem/install.mjs. Do not edit by hand; mode 0600.',
    '# Secret VALUES are not stored here; compose mounts the secrets directory.',
    `OPENERP_PUBLIC_URL=${allowHttp ? 'http' : 'https'}://${domain || 'localhost'}`,
    `OPENERP_DOMAIN=${domain || 'localhost'}`,
    `OPENERP_ADMIN_EMAIL=${email || 'admin@localhost'}`,
    `OPENERP_ADMIN_FULL_NAME=${value('admin-name', 'Administrator')}`,
    `OPENERP_COMPANY_NAME=${company || 'Open-ERP'}`,
    `OPENERP_COMPANY_SLUG=${slugify(company || 'openerp')}`,
    `OPENERP_DB_NAME=openerp`,
    `OPENERP_DB_USER=openerp`,
    `OPENERP_BACKEND_IMAGE=openerp-backend-onprem:1.0.0`,
    `OPENERP_WEB_IMAGE=openerp-web-onprem:1.0.0`,
    `OPENERP_BUNDLE_VERSION=1.0.0`,
    `OPENERP_SECRETS_DIR=${join(outDir, 'secrets')}`,
    `OPENERP_CERTS_DIR=${join(outDir, 'secrets/tls')}`,
    `OPENERP_PROXY_CONF=${join(outDir, 'proxy/nginx.conf')}`,
    `OPENERP_ENV_FILE=${join(outDir, '.env')}`,
    `OPENERP_ALLOW_HTTP=${allowHttp ? 'true' : 'false'}`,
    '',
  ].join('\n');
  writeFileSync(join(outDir, '.env'), env, { mode: 0o600 });
  const proxyTemplate = resolve('deployments/onprem/proxy/nginx.conf.template');
  if (existsSync(proxyTemplate)) {
    mkdirSync(join(outDir, 'proxy'), { recursive: true });
    const rendered = readFileSync(proxyTemplate, 'utf8')
      .replaceAll('${OPENERP_DOMAIN}', domain || 'localhost');
    writeFileSync(join(outDir, 'proxy/nginx.conf'), rendered, { mode: 0o600 });
  }
  chmodSync(join(outDir, '.env'), 0o600);
  const summary = {
    installer_id: randomUUID(),
    generated_at: new Date().toISOString(),
    domain: domain || 'localhost',
    admin_email: email,
    company: company || 'Open-ERP',
    profile: allowHttp ? 'http' : 'https',
    secret_files: Object.entries(paths).map(([name, path]) => ({
      name, path: path.replace(`${outDir}${sep}`, ''), sha256: createHash('sha256').update(readFileSync(path)).digest('hex'),
    })),
  };
  writeFileSync(join(outDir, 'install-summary.json'),
    `${JSON.stringify(summary, null, 2)}\n`, { mode: 0o600 });
}

function main() {
  const current = state();
  if (resume) {
    log('resume: state loaded', { steps: Object.keys(current.steps) });
  }
  if (!skipPreflight) {
    step(current, 'preflight', preflight);
  } else {
    log('preflight: SKIPPED (QA-only --skip-preflight)', {});
    current.steps.preflight = 'SKIPPED';
    saveState(current);
  }
  step(current, 'secrets', () => {
    ensureJwtKeys();
    ensureMtls();
    // Force every secret file through ensureSecret for idempotency.
    for (const [name, bytes, encoding] of [
      ['security/aes.key', 32, 'base64'],
      ['db/password', 32, 'base64url'],
      ['redis/password', 32, 'base64url'],
      ['bootstrap/bootstrap.secret', 48, 'base64url'],
      ['bootstrap/admin-password', 32, 'base64url'],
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
  });
  step(current, 'render', renderConfig);
  log('install: configuration rendered; images/containers are started by TASK-585', { outDir });
  process.exit(EXIT.OK);
}

main();
