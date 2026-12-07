/**
 * PDF engine abstraction (Sprint 19, G7 / FEAT-63).
 *
 * The viewer talks to an engine instead of the concrete canvas renderer so the
 * same page can be rendered by a Web Worker with OffscreenCanvas, by the legacy
 * main-thread renderer, or by an optional WASM/server adapter. Engines never
 * receive or keep passwords beyond the lifetime of an open/decrypt call.
 */

import type { PdfPageSize } from './pdf-objects';
import type { PdfRenderResult, PdfTextRun } from './pdf-render';
import type { PdfTextPage } from './pdf-text';

export enum PdfEngineKind {
  ClientWorker = 'client-worker',
  MainThread = 'main-thread',
  Server = 'server',
  Wasm = 'wasm',
}

export enum PdfEngineErrorCode {
  /** The document is encrypted and the selected engine has no decryptor. */
  EncryptedRequiresEngine = 'OFFICE_PDF_ENCRYPTED_REQUIRES_ENGINE',
  /** A decrypt-capable engine needs a password before parsing. */
  PasswordRequired = 'OFFICE_PDF_PASSWORD_REQUIRED',
  /** A password was supplied but the engine rejected it. */
  InvalidPassword = 'OFFICE_PDF_INVALID_PASSWORD',
  /** WASM/server adapter is configured but not usable in this deployment. */
  EngineUnavailable = 'OFFICE_PDF_ENGINE_UNAVAILABLE',
  /** Worker creation/init failed; caller may fall back to the main thread. */
  WorkerUnavailable = 'OFFICE_PDF_WORKER_UNAVAILABLE',
  /** A render/decrypt operation failed for any other reason. */
  RenderFailed = 'OFFICE_PDF_RENDER_FAILED',
  /** The caller aborted the operation (page/zoom changed, user cancelled). */
  RenderCancelled = 'OFFICE_PDF_RENDER_CANCELLED',
}

export interface PdfEngineCapabilities {
  readonly worker: boolean;
  readonly offscreenCanvas: boolean;
  readonly decrypt: boolean;
  readonly server: boolean;
  readonly wasm: boolean;
  readonly textLayer: boolean;
}

export interface PdfEngineOpenOptions {
  /** Password is forwarded once and must never be stored or logged. */
  readonly password?: string;
  readonly signal?: AbortSignal;
}

export interface PdfEngineTextPagesOptions {
  readonly signal?: AbortSignal;
  readonly onProgress?: (done: number, total: number) => void;
}

/** Establishes the contract used by the PDF viewer. */
export interface PdfEngine {
  readonly kind: PdfEngineKind;
  /** Synchronous metadata: the engine preloads page sizes during open(). */
  readonly pageCount: number;
  capabilities(): PdfEngineCapabilities;
  open(source: ArrayBuffer | Uint8Array, options?: PdfEngineOpenOptions): Promise<void>;
  pageSize(pageIndex: number): PdfPageSize;
  renderPage(
    pageIndex: number,
    canvas: HTMLCanvasElement,
    cssWidth: number,
    devicePixelRatio?: number,
    rotationOffset?: number,
    signal?: AbortSignal,
  ): Promise<PdfRenderResult>;
  renderThumbnail(pageIndex: number, width?: number, signal?: AbortSignal): Promise<string>;
  textRuns(pageIndex: number, signal?: AbortSignal): Promise<PdfTextRun[]>;
  pageText(pageIndex: number, signal?: AbortSignal): Promise<string>;
  textPages(options?: PdfEngineTextPagesOptions): Promise<PdfTextPage[]>;
  /** Decrypts an already opened encrypted document; never retains the password. */
  decrypt(password: string, options?: PdfEngineOpenOptions): Promise<void>;
  dispose(): void;
}

export class PdfEngineError extends Error {
  readonly code: string;
  readonly params: Record<string, string | number>;

  constructor(code: PdfEngineErrorCode | string, params: Record<string, string | number> = {}) {
    super(code);
    this.name = 'PdfEngineError';
    this.code = code;
    this.params = params;
  }
}

export function pdfErrorCode(error: unknown, fallback = PdfEngineErrorCode.RenderFailed): string {
  if (error && typeof error === 'object') {
    const candidate = (error as { code?: unknown }).code;
    if (typeof candidate === 'string' && candidate.length) return candidate;
  }
  return fallback;
}

export function isPdfEngineError(error: unknown, code?: PdfEngineErrorCode): boolean {
  if (!(error instanceof PdfEngineError)) return false;
  return code ? error.code === code : true;
}

/** Cancellation-aware helpers shared by the engine implementations. */
export function throwIfAborted(signal?: AbortSignal): void {
  if (signal?.aborted) throw new PdfEngineError(PdfEngineErrorCode.RenderCancelled);
}

export function abortable<T>(operation: Promise<T>, signal?: AbortSignal): Promise<T> {
  if (!signal) return operation;
  if (signal.aborted) return Promise.reject(new PdfEngineError(PdfEngineErrorCode.RenderCancelled));
  return new Promise<T>((resolve, reject) => {
    const onAbort = (): void => reject(new PdfEngineError(PdfEngineErrorCode.RenderCancelled));
    signal.addEventListener('abort', onAbort, { once: true });
    operation.then(
      (value) => {
        signal.removeEventListener('abort', onAbort);
        resolve(value);
      },
      (error) => {
        signal.removeEventListener('abort', onAbort);
        reject(error);
      },
    );
  });
}
