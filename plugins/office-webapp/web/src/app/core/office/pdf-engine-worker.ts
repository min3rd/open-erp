/**
 * Web Worker PDF engine (Sprint 19, G7 / FEAT-63).
 *
 * Parsing, text extraction and page rendering run in `pdf.worker.ts`. Pages are
 * rasterised into an OffscreenCanvas inside the worker and transferred back as
 * ImageBitmap, so the main thread only performs a fast `drawImage`. This keeps
 * the UI responsive even for large or many-page documents.
 */

import {
  PdfEngineError,
  PdfEngineErrorCode,
  PdfEngineKind,
  throwIfAborted,
  type PdfEngine,
  type PdfEngineCapabilities,
  type PdfEngineOpenOptions,
  type PdfEngineTextPagesOptions,
} from './pdf-engine';
import type { PdfPageSize } from './pdf-objects';
import type { PdfRenderResult, PdfTextRun } from './pdf-render';
import type { PdfTextPage } from './pdf-text';
import type { PdfWorkerRequest, PdfWorkerResponse } from './pdf-worker-protocol';

interface PendingRequest {
  readonly resolve: (message: PdfWorkerResponse) => void;
  readonly reject: (error: unknown) => void;
  readonly onProgress?: (done: number, total: number) => void;
  readonly cleanup: () => void;
}

export class ClientWorkerPdfEngine implements PdfEngine {
  readonly kind = PdfEngineKind.ClientWorker;
  private worker: Worker | null = null;
  private nextRequestId = 0;
  private readonly pending = new Map<number, PendingRequest>();
  private pageSizes: PdfPageSize[] = [];
  private workerCapabilities: PdfEngineCapabilities = {
    worker: true,
    offscreenCanvas: false,
    decrypt: false,
    server: false,
    wasm: false,
    textLayer: true,
  };

  get pageCount(): number {
    return this.pageSizes.length;
  }

  capabilities(): PdfEngineCapabilities {
    return this.workerCapabilities;
  }

  async open(source: ArrayBuffer | Uint8Array, options: PdfEngineOpenOptions = {}): Promise<void> {
    throwIfAborted(options.signal);
    const worker = this.ensureWorker();
    // The viewer keeps the original bytes for export, so the worker receives a
    // copy instead of a transfer that would detach the caller's buffer.
    const copy = source instanceof Uint8Array ? source.slice() : new Uint8Array(source.slice(0));
    this.pageSizes = [];
    const response = await this.request(
      { type: 'PDF_OPEN', id: this.nextId(), bytes: copy.buffer, password: options.password },
      [copy.buffer],
      options.signal,
      worker,
    );
    if (response.type !== 'PDF_OPENED') throw new PdfEngineError(PdfEngineErrorCode.RenderFailed);
    this.pageSizes = response.pageSizes;
    this.workerCapabilities = { ...this.workerCapabilities, offscreenCanvas: true };
  }

  pageSize(pageIndex: number): PdfPageSize {
    const size = this.pageSizes[pageIndex];
    if (!size) throw new PdfEngineError(PdfEngineErrorCode.RenderFailed);
    return size;
  }

  async renderPage(
    pageIndex: number,
    canvas: HTMLCanvasElement,
    cssWidth: number,
    devicePixelRatio = 1,
    rotationOffset = 0,
    signal?: AbortSignal,
  ): Promise<PdfRenderResult> {
    throwIfAborted(signal);
    const response = await this.request(
      {
        type: 'PDF_RENDER',
        id: this.nextId(),
        pageIndex,
        cssWidth,
        dpr: Math.max(1, Math.min(4, devicePixelRatio || 1)),
        rotationOffset,
      },
      [],
      signal,
    );
    if (response.type !== 'PDF_RENDERED') throw new PdfEngineError(PdfEngineErrorCode.RenderFailed);
    const context = canvas.getContext('2d', { alpha: false });
    if (!context) {
      response.bitmap.close();
      throw new PdfEngineError(PdfEngineErrorCode.RenderFailed);
    }
    canvas.width = response.bitmap.width;
    canvas.height = response.bitmap.height;
    context.drawImage(response.bitmap, 0, 0);
    response.bitmap.close();
    return {
      widthPx: response.widthPx,
      heightPx: response.heightPx,
      textRuns: response.textRuns,
      hasText: response.hasText,
    };
  }

  async renderThumbnail(pageIndex: number, width = 96, signal?: AbortSignal): Promise<string> {
    throwIfAborted(signal);
    const response = await this.request(
      { type: 'PDF_THUMBNAIL', id: this.nextId(), pageIndex, width },
      [],
      signal,
    );
    if (response.type !== 'PDF_THUMBNAIL') throw new PdfEngineError(PdfEngineErrorCode.RenderFailed);
    const canvas = document.createElement('canvas');
    canvas.width = response.bitmap.width;
    canvas.height = response.bitmap.height;
    canvas.getContext('2d')?.drawImage(response.bitmap, 0, 0);
    response.bitmap.close();
    return canvas.toDataURL('image/png');
  }

  async textRuns(pageIndex: number, signal?: AbortSignal): Promise<PdfTextRun[]> {
    throwIfAborted(signal);
    const response = await this.request({ type: 'PDF_TEXT_RUNS', id: this.nextId(), pageIndex }, [], signal);
    if (response.type !== 'PDF_TEXT_RUNS') throw new PdfEngineError(PdfEngineErrorCode.RenderFailed);
    return response.runs;
  }

  async pageText(pageIndex: number, signal?: AbortSignal): Promise<string> {
    throwIfAborted(signal);
    const response = await this.request({ type: 'PDF_PAGE_TEXT', id: this.nextId(), pageIndex }, [], signal);
    if (response.type !== 'PDF_PAGE_TEXT') throw new PdfEngineError(PdfEngineErrorCode.RenderFailed);
    return response.text;
  }

  async textPages(options: PdfEngineTextPagesOptions = {}): Promise<PdfTextPage[]> {
    throwIfAborted(options.signal);
    const response = await this.request(
      { type: 'PDF_TEXT_PAGES', id: this.nextId() },
      [],
      options.signal,
      undefined,
      options.onProgress,
    );
    if (response.type !== 'PDF_TEXT_PAGES') throw new PdfEngineError(PdfEngineErrorCode.RenderFailed);
    return response.pages;
  }

  decrypt(): Promise<void> {
    return Promise.reject(new PdfEngineError(PdfEngineErrorCode.EncryptedRequiresEngine));
  }

  dispose(): void {
    for (const pending of this.pending.values()) {
      pending.cleanup();
      pending.reject(new PdfEngineError(PdfEngineErrorCode.RenderCancelled));
    }
    this.pending.clear();
    this.pageSizes = [];
    const worker = this.worker;
    this.worker = null;
    if (!worker) return;
    try {
      worker.postMessage({ type: 'PDF_DISPOSE', id: this.nextId() } satisfies PdfWorkerRequest);
    } finally {
      worker.terminate();
    }
  }

  private ensureWorker(): Worker {
    if (this.worker) return this.worker;
    if (typeof Worker === 'undefined') throw new PdfEngineError(PdfEngineErrorCode.WorkerUnavailable);
    try {
      const worker = new Worker(new URL('./pdf.worker', import.meta.url), { type: 'module' });
      worker.onmessage = (event: MessageEvent<PdfWorkerResponse>) => this.onMessage(event.data);
      worker.onerror = () => this.failAll(new PdfEngineError(PdfEngineErrorCode.WorkerUnavailable));
      worker.onmessageerror = () => this.failAll(new PdfEngineError(PdfEngineErrorCode.RenderFailed));
      this.worker = worker;
      return worker;
    } catch {
      throw new PdfEngineError(PdfEngineErrorCode.WorkerUnavailable);
    }
  }

  private nextId(): number {
    this.nextRequestId += 1;
    return this.nextRequestId;
  }

  private request(
    request: PdfWorkerRequest,
    transfer: Transferable[],
    signal?: AbortSignal,
    worker = this.ensureWorker(),
    onProgress?: (done: number, total: number) => void,
  ): Promise<PdfWorkerResponse> {
    if (signal?.aborted) return Promise.reject(new PdfEngineError(PdfEngineErrorCode.RenderCancelled));
    return new Promise<PdfWorkerResponse>((resolve, reject) => {
      const cancel = (): void => {
        this.pending.delete(request.id);
        try {
          worker.postMessage({ type: 'PDF_CANCEL', id: this.nextId(), targetId: request.id } satisfies PdfWorkerRequest);
        } catch {
          /* worker already gone */
        }
        reject(new PdfEngineError(PdfEngineErrorCode.RenderCancelled));
      };
      const cleanup = (): void => signal?.removeEventListener('abort', cancel);
      this.pending.set(request.id, { resolve, reject, cleanup, onProgress });
      signal?.addEventListener('abort', cancel, { once: true });
      try {
        worker.postMessage(request, transfer);
      } catch (failure) {
        this.pending.delete(request.id);
        cleanup();
        reject(failure);
      }
    });
  }

  private onMessage(message: PdfWorkerResponse): void {
    if (message.type === 'PDF_PROGRESS') {
      this.pending.get(message.id)?.onProgress?.(message.done, message.total);
      return;
    }
    const pending = this.pending.get(message.id);
    if (!pending) {
      // A late bitmap for a cancelled render must be released explicitly.
      if (message.type === 'PDF_RENDERED' || message.type === 'PDF_THUMBNAIL') message.bitmap.close();
      return;
    }
    this.pending.delete(message.id);
    pending.cleanup();
    if (message.type === 'PDF_ERROR') {
      pending.reject(new PdfEngineError(message.code, message.params));
    } else {
      pending.resolve(message);
    }
  }

  private failAll(error: unknown): void {
    for (const pending of this.pending.values()) {
      pending.cleanup();
      pending.reject(error);
    }
    this.pending.clear();
    this.worker?.terminate();
    this.worker = null;
  }
}
