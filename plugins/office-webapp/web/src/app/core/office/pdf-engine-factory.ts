/**
 * PDF engine selection (Sprint 19, G7 / FEAT-63).
 *
 * Order of preference: configured WASM module, configured server fallback,
 * Web Worker + OffscreenCanvas, then the legacy main-thread renderer. Engines
 * that are merely configured (no real module/transport) fail with
 * `OFFICE_PDF_ENGINE_UNAVAILABLE`, so the next candidate takes over.
 */

import { PdfEngineError, PdfEngineErrorCode, throwIfAborted, type PdfEngine, type PdfEngineOpenOptions } from './pdf-engine';
import { ServerPdfFallbackEngine, WasmPdfEngine, type PdfServerTransport, type PdfWasmEngineModule } from './pdf-engine-adapters';
import type { PdfDecryptOptions, PdfDecryptor } from './pdf-engine-http';
import { MainThreadPdfEngine } from './pdf-engine-main';
import { ClientWorkerPdfEngine } from './pdf-engine-worker';

export interface PdfEnginePreferences {
  /** Set false (deploy config or QA) to force the main-thread renderer. */
  readonly preferWorker?: boolean;
  readonly server?: PdfServerTransport | null;
  readonly wasm?: PdfWasmEngineModule | null;
  /**
   * Optional one-shot server decryptor (BUG-307). It is used only after every
   * local/server engine rejected the file as encrypted; the decrypted bytes are
   * then opened again by the normal engine chain.
   */
  readonly decrypt?: PdfDecryptor;
  /** Progress/cancel wiring for the one-shot server decrypt call. */
  readonly decryptOptions?: PdfDecryptOptions;
}

export function selectPdfEngine(preferences: PdfEnginePreferences = {}): PdfEngine {
  if (preferences.wasm) return new WasmPdfEngine(preferences.wasm);
  if (preferences.server) return new ServerPdfFallbackEngine(preferences.server);
  if (preferences.preferWorker !== false && typeof Worker !== 'undefined') return new ClientWorkerPdfEngine();
  return new MainThreadPdfEngine();
}

/**
 * Tries candidates in order and returns the first engine that opens the file.
 * The caller owns the returned engine and must `dispose()` it.
 */
export async function openPdfEngine(
  source: ArrayBuffer | Uint8Array,
  preferences: PdfEnginePreferences = {},
  options: PdfEngineOpenOptions = {},
): Promise<PdfEngine> {
  const candidates = candidateEngines(preferences);
  let lastError: unknown = new PdfEngineError(PdfEngineErrorCode.EngineUnavailable);
  for (const engine of candidates) {
    try {
      await engine.open(source, options);
      return engine;
    } catch (failure) {
      lastError = failure;
      engine.dispose();
      if (!canFallback(failure, preferences, options)) throw failure;
    }
  }
  if (preferences.decrypt && isEncryptedRequiresEngine(lastError)) {
    return openWithServerDecrypt(source, preferences, options);
  }
  throw lastError;
}

/**
 * Last-resort chain for encrypted PDFs: ask the server to decrypt once, then
 * reopen the plain bytes with the regular engines (the decryptor is removed to
 * keep the retry a single shot).
 */
async function openWithServerDecrypt(
  source: ArrayBuffer | Uint8Array,
  preferences: PdfEnginePreferences,
  options: PdfEngineOpenOptions,
): Promise<PdfEngine> {
  const decrypt = preferences.decrypt;
  if (!decrypt) throw new PdfEngineError(PdfEngineErrorCode.EngineUnavailable);
  throwIfAborted(options.signal);
  if (!options.password) throw new PdfEngineError(PdfEngineErrorCode.PasswordRequired);
  let decrypted: ArrayBuffer;
  try {
    decrypted = await decrypt(toArrayBuffer(source), options.password, preferences.decryptOptions);
  } catch (failure) {
    if (failure instanceof PdfEngineError) throw failure;
    throw new PdfEngineError(PdfEngineErrorCode.RenderFailed);
  }
  throwIfAborted(options.signal);
  return openPdfEngine(decrypted, { ...preferences, decrypt: undefined }, { signal: options.signal });
}

function isEncryptedRequiresEngine(failure: unknown): boolean {
  return failure instanceof PdfEngineError && failure.code === PdfEngineErrorCode.EncryptedRequiresEngine;
}

function toArrayBuffer(source: ArrayBuffer | Uint8Array): ArrayBuffer {
  return source instanceof Uint8Array ? source.slice().buffer as ArrayBuffer : source.slice(0);
}

function candidateEngines(preferences: PdfEnginePreferences): PdfEngine[] {
  const candidates: PdfEngine[] = [];
  if (preferences.wasm) candidates.push(new WasmPdfEngine(preferences.wasm));
  if (preferences.server) candidates.push(new ServerPdfFallbackEngine(preferences.server));
  if (preferences.preferWorker !== false && typeof Worker !== 'undefined') candidates.push(new ClientWorkerPdfEngine());
  candidates.push(new MainThreadPdfEngine());
  return candidates;
}

function canFallback(failure: unknown, preferences: PdfEnginePreferences, options: PdfEngineOpenOptions): boolean {
  if (!(failure instanceof PdfEngineError)) return false;
  if (failure.code === PdfEngineErrorCode.EngineUnavailable
    || failure.code === PdfEngineErrorCode.WorkerUnavailable
    || failure.code === PdfEngineErrorCode.EncryptedRequiresEngine) {
    return true;
  }
  // The worker's local parser cannot decrypt and reports InvalidPassword for
  // every encrypted file once a password is supplied. Let the chain continue to
  // the server decryptor so a correct password can still open the document;
  // the decryptor is the component that actually validates the password.
  return failure.code === PdfEngineErrorCode.InvalidPassword
    && Boolean(preferences.decrypt)
    && Boolean(options.password);
}
