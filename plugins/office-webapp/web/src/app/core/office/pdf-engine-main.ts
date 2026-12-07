/**
 * Legacy main-thread PDF engine. It keeps the previous rendering behaviour as a
 * guaranteed fallback for browsers without dedicated-worker support, and it is
 * also used by Node harnesses where `Worker`/`OffscreenCanvas` are unavailable.
 */

import { ClientPdfReader } from './pdf';
import {
  PdfEngineError,
  PdfEngineErrorCode,
  PdfEngineKind,
  abortable,
  throwIfAborted,
  type PdfEngine,
  type PdfEngineCapabilities,
  type PdfEngineOpenOptions,
  type PdfEngineTextPagesOptions,
} from './pdf-engine';
import type { PdfPageSize } from './pdf-objects';
import type { PdfRenderResult, PdfTextRun } from './pdf-render';
import type { PdfTextPage } from './pdf-text';

export class MainThreadPdfEngine implements PdfEngine {
  readonly kind = PdfEngineKind.MainThread;
  private reader: ClientPdfReader | null = null;

  get pageCount(): number {
    return this.reader?.pageCount ?? 0;
  }

  capabilities(): PdfEngineCapabilities {
    return {
      worker: false,
      offscreenCanvas: false,
      decrypt: false,
      server: false,
      wasm: false,
      textLayer: true,
    };
  }

  async open(source: ArrayBuffer | Uint8Array, options: PdfEngineOpenOptions = {}): Promise<void> {
    throwIfAborted(options.signal);
    try {
      this.reader = await abortable(ClientPdfReader.open(source), options.signal);
    } catch (failure) {
      if (isEncryptedFailure(failure)) {
        throw new PdfEngineError(PdfEngineErrorCode.EncryptedRequiresEngine);
      }
      throw failure;
    }
  }

  pageSize(pageIndex: number): PdfPageSize {
    return this.requireReader().pageSize(pageIndex);
  }

  renderPage(
    pageIndex: number,
    canvas: HTMLCanvasElement,
    cssWidth: number,
    devicePixelRatio = 1,
    rotationOffset = 0,
    signal?: AbortSignal,
  ): Promise<PdfRenderResult> {
    throwIfAborted(signal);
    return abortable(this.requireReader().renderPage(pageIndex, canvas, cssWidth, devicePixelRatio, rotationOffset), signal);
  }

  renderThumbnail(pageIndex: number, width = 96, signal?: AbortSignal): Promise<string> {
    throwIfAborted(signal);
    return abortable(this.requireReader().renderThumbnail(pageIndex, width), signal);
  }

  textRuns(pageIndex: number, signal?: AbortSignal): Promise<PdfTextRun[]> {
    throwIfAborted(signal);
    return abortable(this.requireReader().textRuns(pageIndex), signal);
  }

  pageText(pageIndex: number, signal?: AbortSignal): Promise<string> {
    throwIfAborted(signal);
    return abortable(this.requireReader().pageText(pageIndex), signal);
  }

  async textPages(options: PdfEngineTextPagesOptions = {}): Promise<PdfTextPage[]> {
    const reader = this.requireReader();
    const pages: PdfTextPage[] = [];
    for (let index = 0; index < reader.pageCount; index++) {
      throwIfAborted(options.signal);
      pages.push({ page: index + 1, text: await reader.pageText(index) });
      options.onProgress?.(index + 1, reader.pageCount);
    }
    return pages;
  }

  decrypt(): Promise<void> {
    return Promise.reject(new PdfEngineError(PdfEngineErrorCode.EncryptedRequiresEngine));
  }

  dispose(): void {
    this.reader = null;
  }

  private requireReader(): ClientPdfReader {
    if (!this.reader) throw new PdfEngineError(PdfEngineErrorCode.RenderFailed);
    return this.reader;
  }
}

function isEncryptedFailure(failure: unknown): boolean {
  return Boolean(failure && typeof failure === 'object'
    && (failure as { code?: unknown }).code === 'OFFICE_ENCRYPTED_FILE_UNSUPPORTED');
}
