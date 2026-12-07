#!/usr/bin/env node
/**
 * Sprint 19 / G7 (BUG-307, AC-S19-27) real-stack server for the Playwright PDF
 * password test.
 *
 * It runs the actual office-webapp Quarkus artifact built for this sprint
 * (`plugins/office-webapp/target/quarkus-app/quarkus-run.jar`) and serves the
 * actual Angular bundle from
 * `plugins/office-webapp/src/main/resources/META-INF/resources`.
 *
 * Requests to `/api/**` are forwarded to the plugin container. The core runtime
 * gateway normally overwrites the tenant/user/permission headers before a
 * plugin sees them; this local relay performs exactly that gateway role with a
 * deterministic QA tenant so the browser exercises the real multipart decrypt
 * endpoint and the real `office:document:read` permission filter.
 *
 * This script is test infrastructure only: the product UI and the product
 * endpoint are unmodified.
 *
 * Usage:
 *   node scripts/office-pdf-e2e-server.mjs --port 4180 --backend-port 8098
 *
 * Environment:
 *   E2E_OFFICE_PDF_PORT           proxy/UI port (default 4180)
 *   E2E_OFFICE_BACKEND_PORT       Quarkus plugin port (default 8098)
 *   E2E_OFFICE_PDF_WORKER         "false" forces the main-thread PDF engine
 *   E2E_OFFICE_PDF_DECRYPT_URL    value exposed to the UI (default /api/v1/office/pdf/decrypt)
 *   E2E_OFFICE_PDF_DECRYPT_DELAY_MS
 *                                extra latency before proxying a decrypt request so
 *                                the QA suite can observe/cancel progress
 *                                (default 3000; 0 disables)
 *   E2E_OFFICE_TENANT_ID          QA tenant forwarded to the plugin
 *   E2E_OFFICE_USER_ID            QA user forwarded to the plugin
 */
import { spawn } from 'node:child_process';
import { readFile, stat } from 'node:fs/promises';
import { createServer } from 'node:http';
import { dirname, extname, join, normalize, resolve, sep } from 'node:path';
import { fileURLToPath } from 'node:url';

const scriptDir = dirname(fileURLToPath(import.meta.url));
const repoRoot = resolve(scriptDir, '..', '..');
const staticRoot = join(repoRoot, 'plugins/office-webapp/src/main/resources/META-INF/resources');
const samplesRoot = join(repoRoot, 'plugins/office-webapp/web/samples');
const backendJar = join(repoRoot, 'plugins/office-webapp/target/quarkus-app/quarkus-run.jar');

const proxyPort = Number(readOption('port', process.env.E2E_OFFICE_PDF_PORT || '4180'));
const backendPort = Number(readOption('backend-port', process.env.E2E_OFFICE_BACKEND_PORT || '8098'));
const backendUrl = `http://127.0.0.1:${backendPort}`;
const tenantId = process.env.E2E_OFFICE_TENANT_ID || '00000000-0000-4000-8000-000000000019';
const userId = process.env.E2E_OFFICE_USER_ID || '00000000-0000-4000-8000-000000000207';
const decryptUrl = process.env.E2E_OFFICE_PDF_DECRYPT_URL || '/api/v1/office/pdf/decrypt';
const decryptDelayMs = Math.max(0, Number(process.env.E2E_OFFICE_PDF_DECRYPT_DELAY_MS || '3000'));

const MIME_TYPES = {
  '.html': 'text/html; charset=utf-8',
  '.js': 'text/javascript; charset=utf-8',
  '.mjs': 'text/javascript; charset=utf-8',
  '.css': 'text/css; charset=utf-8',
  '.json': 'application/json; charset=utf-8',
  '.svg': 'image/svg+xml',
  '.png': 'image/png',
  '.jpg': 'image/jpeg',
  '.jpeg': 'image/jpeg',
  '.gif': 'image/gif',
  '.ico': 'image/x-icon',
  '.woff': 'font/woff',
  '.woff2': 'font/woff2',
  '.ttf': 'font/ttf',
  '.pdf': 'application/pdf',
  '.map': 'application/json; charset=utf-8',
  '.wasm': 'application/wasm',
  '.txt': 'text/plain; charset=utf-8',
};

let backend = null;
let shuttingDown = false;

function readOption(name, fallback) {
  const index = process.argv.indexOf(`--${name}`);
  return index === -1 || index + 1 >= process.argv.length ? fallback : process.argv[index + 1];
}

function safeJoin(root, relative) {
  const absolute = normalize(join(root, relative));
  return absolute === root || absolute.startsWith(`${root}${sep}`) ? absolute : null;
}

function runtimeConfig() {
  return {
    pdfMaxBytes: 104_857_600,
    fileMaxBytes: 104_857_600,
    pdfWorker: process.env.E2E_OFFICE_PDF_WORKER !== 'false',
    pdfDecryptUrl: decryptUrl,
  };
}

async function readStatic(urlPath) {
  const decoded = decodeURIComponent((urlPath || '/').split('?')[0]);
  if (decoded === '/favicon.ico') return { empty: true };
  if (decoded.startsWith('/samples/')) {
    const sample = safeJoin(samplesRoot, decoded.slice('/samples/'.length));
    if (!sample) return null;
    return readFile(sample).then((body) => ({ body, type: MIME_TYPES[extname(sample).toLowerCase()] }));
  }
  const relative = decoded === '/' ? 'index.html' : decoded.replace(/^\/+/, '');
  let target = safeJoin(staticRoot, relative);
  if (!target) return null;
  const info = await stat(target).catch(() => null);
  if (!info || !info.isFile()) {
    // Angular is mounted at the plugin root; unknown extension-less routes fall
    // back to the shell. A missing asset stays a 404 so the E2E can catch it.
    if (extname(relative)) return null;
    target = join(staticRoot, 'index.html');
  }
  let body = await readFile(target);
  if (extname(target).toLowerCase() === '.html') {
    const injection = `<script>window.__OPEN_ERP_OFFICE_CONFIG__=${JSON.stringify(runtimeConfig())};</script>`;
    const html = body.toString('utf8');
    body = Buffer.from(html.includes('</head>') ? html.replace('</head>', `${injection}</head>`) : `${injection}${html}`);
  }
  return { body, type: MIME_TYPES[extname(target).toLowerCase()] || 'application/octet-stream' };
}

async function proxyApi(request, response) {
  const chunks = [];
  for await (const chunk of request) chunks.push(chunk);
  const payload = Buffer.concat(chunks);
  const started = Date.now();
  // Decrypt progress/cancel QA needs a window where the browser request is in
  // flight. The latency lives only in this relay; the product endpoint is real.
  const isDecrypt = request.method === 'POST' && (request.url || '').includes('/pdf/decrypt');
  if (isDecrypt && decryptDelayMs > 0) {
    await new Promise((resolveDelay) => setTimeout(resolveDelay, decryptDelayMs));
    // `request.destroyed` turns true once the body is fully read, so the client
    // abort signal is `request.aborted` / a closed response instead.
    if (request.aborted || response.destroyed || response.writableEnded) {
      console.log(`[office-e2e] ${request.method} ${request.url} -> client cancelled during decrypt delay`);
      response.destroy();
      return;
    }
  }
  try {
    const upstream = await fetch(`${backendUrl}${request.url}`, {
      method: request.method,
      headers: {
        'content-type': request.headers['content-type'] || 'application/octet-stream',
        accept: request.headers.accept || '*/*',
        // Core-runtime gateway identity for the QA tenant. Never client supplied.
        'x-tenant-id': tenantId,
        'x-user-id': userId,
        'x-user-permissions': 'office:document:read',
        'x-user-roles': 'tenant-admin',
      },
      body: request.method === 'GET' || request.method === 'HEAD' ? undefined : payload,
    });
    const body = Buffer.from(await upstream.arrayBuffer());
    response.writeHead(upstream.status, {
      'Content-Type': upstream.headers.get('content-type') || 'application/octet-stream',
      'Cache-Control': upstream.headers.get('cache-control') || 'no-store',
      'X-Content-Type-Options': upstream.headers.get('x-content-type-options') || 'nosniff',
    });
    response.end(body);
    console.log(`[office-e2e] ${request.method} ${request.url} -> ${upstream.status} ${body.length}B ${Date.now() - started}ms`);
  } catch (failure) {
    if (response.destroyed) {
      console.log(`[office-e2e] ${request.method} ${request.url} -> client cancelled during proxy`);
      return;
    }
    response.writeHead(502, { 'Content-Type': 'application/json; charset=utf-8' });
    response.end(JSON.stringify({ success: false, code: 'E2E_OFFICE_BACKEND_UNREACHABLE' }));
    console.log(`[office-e2e] ${request.method} ${request.url} -> 502 ${Date.now() - started}ms (${failure instanceof Error ? failure.message : String(failure)})`);
  }
}

async function waitForBackend(timeoutMs = 120_000) {
  const deadline = Date.now() + timeoutMs;
  while (Date.now() < deadline) {
    if (backend && backend.exitCode !== null) {
      throw new Error(`office backend exited with code ${backend.exitCode}`);
    }
    try {
      const response = await fetch(`${backendUrl}/q/health`);
      if (response.ok) return;
    } catch {
      // still starting
    }
    await new Promise((resolveDelay) => setTimeout(resolveDelay, 750));
  }
  throw new Error(`office backend did not become healthy at ${backendUrl}/q/health within ${timeoutMs}ms`);
}

function startBackend() {
  console.log(`[office-e2e] starting ${backendJar} on ${backendUrl}`);
  backend = spawn(
    process.env.JAVA_HOME ? join(process.env.JAVA_HOME, 'bin', 'java') : 'java',
    [`-Dquarkus.http.port=${backendPort}`, '-Dquarkus.http.host=127.0.0.1', '-jar', backendJar],
    { cwd: repoRoot, stdio: ['ignore', 'pipe', 'pipe'] },
  );
  const forward = (stream, prefix) => {
    stream.setEncoding('utf8');
    let buffer = '';
    stream.on('data', (chunk) => {
      buffer += chunk;
      const lines = buffer.split(/\r?\n/);
      buffer = lines.pop() ?? '';
      for (const line of lines) if (line.trim()) console.log(`${prefix} ${line}`);
    });
  };
  forward(backend.stdout, '[office-backend]');
  forward(backend.stderr, '[office-backend]');
  backend.on('exit', (code, signal) => {
    console.log(`[office-e2e] backend exited code=${code} signal=${signal}`);
    if (!shuttingDown) shutdown(1);
  });
}

const server = createServer(async (request, response) => {
  try {
    const urlPath = request.url || '/';
    if (urlPath.startsWith('/__e2e/health')) {
      response.writeHead(200, { 'Content-Type': 'application/json; charset=utf-8', 'Cache-Control': 'no-store' });
      response.end(JSON.stringify({ ok: true, backend: backendUrl, staticRoot, decryptUrl, decryptDelayMs, tenantId, userId }));
      return;
    }
    if (urlPath.startsWith('/api/')) {
      await proxyApi(request, response);
      return;
    }
    if (request.method !== 'GET' && request.method !== 'HEAD') {
      response.writeHead(405, { 'Content-Type': 'text/plain; charset=utf-8' });
      response.end('Method Not Allowed');
      return;
    }
    const asset = await readStatic(urlPath);
    if (!asset) {
      response.writeHead(404, { 'Content-Type': 'text/plain; charset=utf-8', 'Cache-Control': 'no-store' });
      response.end('Not Found');
      return;
    }
    if (asset.empty) {
      response.writeHead(204, { 'Cache-Control': 'no-store' });
      response.end();
      return;
    }
    response.writeHead(200, {
      'Content-Type': asset.type || 'application/octet-stream',
      'Cache-Control': 'no-store',
    });
    response.end(asset.body);
  } catch (failure) {
    response.writeHead(500, { 'Content-Type': 'text/plain; charset=utf-8' });
    response.end(`office e2e server error: ${failure instanceof Error ? failure.message : String(failure)}`);
  }
});

function killBackend() {
  if (!backend || backend.exitCode !== null) return;
  backend.kill();
  setTimeout(() => {
    if (backend && backend.exitCode === null) backend.kill('SIGKILL');
  }, 3_000).unref();
}

function shutdown(exitCode = 0) {
  if (shuttingDown) return;
  shuttingDown = true;
  killBackend();
  server.close(() => process.exit(exitCode));
  setTimeout(() => process.exit(exitCode), 10_000).unref();
}

process.on('SIGINT', () => shutdown(0));
process.on('SIGTERM', () => shutdown(0));

startBackend();
waitForBackend()
  .then(() => {
    server.listen(proxyPort, '127.0.0.1', () => {
      console.log(`[office-e2e] serving product UI ${staticRoot}`);
      console.log(`[office-e2e] proxy http://127.0.0.1:${proxyPort} -> ${backendUrl} (tenant ${tenantId})`);
      console.log(`[office-e2e] pdfDecryptUrl=${decryptUrl} worker=${runtimeConfig().pdfWorker} decryptDelayMs=${decryptDelayMs}`);
    });
  })
  .catch((failure) => {
    console.error(`[office-e2e] failed: ${failure instanceof Error ? failure.message : String(failure)}`);
    shutdown(1);
  });
