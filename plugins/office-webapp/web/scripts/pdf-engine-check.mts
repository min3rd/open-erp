/**
 * Node contract check for the PDF engine abstraction (Sprint 19, G7).
 * Bundled by `qa-pdf-worker.mjs`; does not replace browser E2E coverage.
 */
import fs from 'node:fs';
import path from 'node:path';
import { PdfEngineErrorCode, PdfEngineKind } from '../src/app/core/office/pdf-engine.ts';
import { MainThreadPdfEngine } from '../src/app/core/office/pdf-engine-main.ts';
import { ServerPdfFallbackEngine, WasmPdfEngine } from '../src/app/core/office/pdf-engine-adapters.ts';
import { openPdfEngine, selectPdfEngine } from '../src/app/core/office/pdf-engine-factory.ts';
import { isPdfFileName, resolveOfficeRuntimeConfig, DEFAULT_OFFICE_PDF_MAX_BYTES } from '../src/app/core/office/office-runtime-config.ts';

const root = process.cwd();
const samples = path.join(root, 'plugins/office-webapp/web/samples');

function assert(condition: unknown, message: string): asserts condition {
  if (!condition) throw new Error(`ASSERTION_FAILED: ${message}`);
}

async function errorCode(run: () => Promise<unknown>): Promise<string> {
  try {
    await run();
    return 'NO_ERROR';
  } catch (error) {
    return error && typeof error === 'object' && 'code' in error ? String((error as { code: unknown }).code) : 'UNKNOWN';
  }
}

const bytesOf = (name: string): Uint8Array => new Uint8Array(fs.readFileSync(path.join(samples, name)));

const multipageBytes = bytesOf('pdf-qa-multipage.pdf');
const encryptedBytes = bytesOf('pdf-qa-encrypted.pdf');

assert(isPdfFileName('Report.PDF'), 'isPdfFileName must be case-insensitive');
assert(!isPdfFileName('report.pdfx'), 'isPdfFileName must reject non-pdf extensions');

const defaults = resolveOfficeRuntimeConfig({ globalScope: {}, env: {}, meta: () => null });
assert(defaults.pdfMaxBytes === DEFAULT_OFFICE_PDF_MAX_BYTES, 'default PDF limit');
assert(defaults.pdfWorkerEnabled, 'worker enabled by default');
assert(defaults.pdfServerFallbackUrl === null, 'server fallback off by default');

const envConfig = resolveOfficeRuntimeConfig({
  globalScope: {},
  env: { OFFICE_PDF_MAX_BYTES: '31457280', OFFICE_FILE_MAX_BYTES: '41943040' },
  meta: () => null,
});
assert(envConfig.pdfMaxBytes === 30 * 1024 * 1024, 'env PDF limit must be parsed as bytes');

const metaConfig = resolveOfficeRuntimeConfig({
  globalScope: {},
  env: {},
  meta: (name) => (name === 'open-erp-office-pdf-max-bytes' ? '52428800' : name === 'open-erp-office-pdf-worker' ? 'false' : null),
});
assert(metaConfig.pdfMaxBytes === 50 * 1024 * 1024, 'meta PDF limit');
assert(!metaConfig.pdfWorkerEnabled, 'meta worker switch');

const globalConfig = resolveOfficeRuntimeConfig({
  globalScope: { __OPEN_ERP_OFFICE_CONFIG__: { pdfMaxBytes: 73400320, pdfWorker: false } },
  env: { OFFICE_PDF_MAX_BYTES: '10' },
  meta: () => null,
});
assert(globalConfig.pdfMaxBytes === 70 * 1024 * 1024, 'global config wins over env');
assert(!globalConfig.pdfWorkerEnabled, 'global worker switch');

assert(selectPdfEngine({ preferWorker: false }).kind === PdfEngineKind.MainThread, 'no Worker -> main thread');
const openedAt = performance.now();
const engine = await openPdfEngine(multipageBytes, { preferWorker: true });
const openMs = Math.round((performance.now() - openedAt) * 10) / 10;
assert(engine.kind === PdfEngineKind.MainThread, `Node engine expected main-thread, got ${engine.kind}`);
assert(engine.pageCount === 2, `multipage pageCount expected 2, got ${engine.pageCount}`);
const textAt = performance.now();
const firstPageText = await engine.pageText(0);
const textMs = Math.round((performance.now() - textAt) * 10) / 10;
assert(firstPageText.includes('Báo cáo Sprint 12') || firstPageText.includes('Open-ERP'), `unexpected page text: ${firstPageText.slice(0, 80)}`);
const capabilities = engine.capabilities();
assert(!capabilities.worker && !capabilities.offscreenCanvas && !capabilities.decrypt, 'main-thread capabilities');
engine.dispose();

const encryptedCode = await errorCode(() => openPdfEngine(encryptedBytes, { preferWorker: true }));
assert(encryptedCode === PdfEngineErrorCode.EncryptedRequiresEngine, `encrypted code expected ${PdfEngineErrorCode.EncryptedRequiresEngine}, got ${encryptedCode}`);

const mainEncrypted = new MainThreadPdfEngine();
const mainEncryptedCode = await errorCode(() => mainEncrypted.open(encryptedBytes));
mainEncrypted.dispose();
assert(mainEncryptedCode === PdfEngineErrorCode.EncryptedRequiresEngine, `main-thread encrypted code ${mainEncryptedCode}`);

const wasmCode = await errorCode(() => new WasmPdfEngine(null).open(multipageBytes));
assert(wasmCode === PdfEngineErrorCode.EngineUnavailable, `wasm adapter must stay unavailable, got ${wasmCode}`);

const serverCode = await errorCode(() => new ServerPdfFallbackEngine(null).open(multipageBytes));
assert(serverCode === PdfEngineErrorCode.EngineUnavailable, `server adapter must stay unavailable, got ${serverCode}`);

console.log(`__PDF_ENGINE_CHECK__${JSON.stringify({
  defaults: { pdfMaxBytes: defaults.pdfMaxBytes, fileMaxBytes: defaults.fileMaxBytes, worker: defaults.pdfWorkerEnabled },
  envPdfMaxBytes: envConfig.pdfMaxBytes,
  meta: { pdfMaxBytes: metaConfig.pdfMaxBytes, worker: metaConfig.pdfWorkerEnabled },
  global: { pdfMaxBytes: globalConfig.pdfMaxBytes, worker: globalConfig.pdfWorkerEnabled },
  nodeEngineKind: engine.kind,
  pageCount: 2,
  openMs,
  firstPageTextMs: textMs,
  firstPageText: firstPageText.slice(0, 120),
  encryptedCode,
  wasmCode,
  serverCode,
})}`);
