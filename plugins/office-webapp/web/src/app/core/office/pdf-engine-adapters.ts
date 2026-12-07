/**
 * WASM / server-side PDF engine adapters (Sprint 19, G7 / FEAT-63).
 *
 * No WASM binary or server renderer is shipped in this repository yet. These
 * classes are explicit integration points: they either delegate to a real
 * module/transport supplied by the deployment, or fail with the controlled
 * `OFFICE_PDF_ENGINE_UNAVAILABLE` / `OFFICE_PDF_ENCRYPTED_REQUIRES_ENGINE`
 * codes. They never pretend a decryptor or renderer is present.
 */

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

/** A renderer/decryptor hosted outside the main thread (WASM module or server). */
export interface PdfRemoteDocument {
  readonly pageCount: number;
  pageSize(pageIndex: number): PdfPageSize;
  renderPage(
    pageIndex: number,
    cssWidth: number,
    devicePixelRatio: number,
    rotationOffset: number,
    signal?: AbortSignal,
  ): Promise<PdfRemoteRender>;
  renderThumbnail(pageIndex: number, width: number, signal?: AbortSignal): Promise<string>;
  textRuns(pageIndex: number, signal?: AbortSignal): Promise<PdfTextRun[]>;
  pageText(pageIndex: number, signal?: AbortSignal): Promise<string>;
  textPages?(): Promise<PdfTextPage[]>;
  decrypt?(password: string): Promise<void>;
  dispose(): void;
}

/** Rendering payload returned by a remote engine (image is a data URL). */
export interface PdfRemoteRender extends PdfRenderResult {
  readonly image: string;
}

/** Server adapter contract. Implementations must enforce tenant/auth policy. */
export interface PdfServerTransport {
  open(bytes: ArrayBuffer, password?: string): Promise<PdfRemoteDocument>;
  dispose?(): void;
}

/** Injected WASM module contract; the module owns its own document lifecycle. */
export interface PdfWasmEngineModule {
  open(bytes: Uint8Array, password?: string): Promise<PdfRemoteDocument>;
}

export class ServerPdfFallbackEngine implements PdfEngine {
  readonly kind = PdfEngineKind.Server;
  private document: PdfRemoteDocument | null = null;

  constructor(private readonly transport: PdfServerTransport | null = null) {}

  get pageCount(): number {
    return this.document?.pageCount ?? 0;
  }

  capabilities(): PdfEngineCapabilities {
    return {
      worker: false,
      offscreenCanvas: false,
      decrypt: Boolean(this.transport),
      server: Boolean(this.transport),
      wasm: false,
      textLayer: true,
    };
  }

  async open(source: ArrayBuffer | Uint8Array, options: PdfEngineOpenOptions = {}): Promise<void> {
    throwIfAborted(options.signal);
    if (!this.transport) throw new PdfEngineError(PdfEngineErrorCode.EngineUnavailable);
    const bytes = source instanceof Uint8Array
      ? source.slice().buffer as ArrayBuffer
      : source.slice(0);
    try {
      this.document = await abortable(this.transport.open(bytes, options.password), options.signal);
    } catch (failure) {
      if (isEncryptedFailure(failure)) {
        throw new PdfEngineError(PdfEngineErrorCode.EncryptedRequiresEngine);
      }
      throw failure;
    }
  }

  pageSize(pageIndex: number): PdfPageSize {
    return this.requireDocument().pageSize(pageIndex);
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
    const remote = await this.requireDocument().renderPage(pageIndex, cssWidth, devicePixelRatio, rotationOffset, signal);
    const context = canvas.getContext('2d', { alpha: false });
    if (!context) throw new PdfEngineError(PdfEngineErrorCode.RenderFailed);
    const image = new Image();
    await new Promise<void>((resolve, reject) => {
      image.onload = () => resolve();
      image.onerror = () => reject(new PdfEngineError(PdfEngineErrorCode.RenderFailed));
      image.src = remote.image;
    });
    canvas.width = Math.max(1, Math.round(remote.widthPx * Math.max(1, devicePixelRatio)));
    canvas.height = Math.max(1, Math.round(remote.heightPx * Math.max(1, devicePixelRatio)));
    context.drawImage(image, 0, 0, canvas.width, canvas.height);
    return { widthPx: remote.widthPx, heightPx: remote.heightPx, textRuns: remote.textRuns, hasText: remote.hasText };
  }

  renderThumbnail(pageIndex: number, width = 96, signal?: AbortSignal): Promise<string> {
    throwIfAborted(signal);
    return this.requireDocument().renderThumbnail(pageIndex, width, signal);
  }

  textRuns(pageIndex: number, signal?: AbortSignal): Promise<PdfTextRun[]> {
    throwIfAborted(signal);
    return this.requireDocument().textRuns(pageIndex, signal);
  }

  pageText(pageIndex: number, signal?: AbortSignal): Promise<string> {
    throwIfAborted(signal);
    return this.requireDocument().pageText(pageIndex, signal);
  }

  async textPages(options: PdfEngineTextPagesOptions = {}): Promise<PdfTextPage[]> {
    const document = this.requireDocument();
    if (document.textPages) return abortable(document.textPages(), options.signal);
    const pages: PdfTextPage[] = [];
    for (let index = 0; index < document.pageCount; index++) {
      throwIfAborted(options.signal);
      pages.push({ page: index + 1, text: await document.pageText(index) });
      options.onProgress?.(index + 1, document.pageCount);
    }
    return pages;
  }

  async decrypt(password: string): Promise<void> {
    const document = this.requireDocument();
    if (!document.decrypt) throw new PdfEngineError(PdfEngineErrorCode.EncryptedRequiresEngine);
    await document.decrypt(password);
  }

  dispose(): void {
    this.document?.dispose();
    this.document = null;
    this.transport?.dispose?.();
  }

  private requireDocument(): PdfRemoteDocument {
    if (!this.document) throw new PdfEngineError(PdfEngineErrorCode.EngineUnavailable);
    return this.document;
  }
}

export class WasmPdfEngine implements PdfEngine {
  readonly kind = PdfEngineKind.Wasm;
  private document: PdfRemoteDocument | null = null;

  constructor(private readonly module: PdfWasmEngineModule | null = null) {}

  get pageCount(): number {
    return this.document?.pageCount ?? 0;
  }

  capabilities(): PdfEngineCapabilities {
    return {
      worker: false,
      offscreenCanvas: false,
      decrypt: Boolean(this.module),
      server: false,
      wasm: Boolean(this.module),
      textLayer: true,
    };
  }

  async open(source: ArrayBuffer | Uint8Array, options: PdfEngineOpenOptions = {}): Promise<void> {
    throwIfAborted(options.signal);
    if (!this.module) throw new PdfEngineError(PdfEngineErrorCode.EngineUnavailable);
    const bytes = source instanceof Uint8Array ? source.slice() : new Uint8Array(source);
    try {
      this.document = await abortable(this.module.open(bytes, options.password), options.signal);
    } catch (failure) {
      if (isEncryptedFailure(failure)) {
        throw new PdfEngineError(PdfEngineErrorCode.EncryptedRequiresEngine);
      }
      throw failure;
    }
  }

  pageSize(pageIndex: number): PdfPageSize {
    return this.requireDocument().pageSize(pageIndex);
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
    const remote = await this.requireDocument().renderPage(pageIndex, cssWidth, devicePixelRatio, rotationOffset, signal);
    const context = canvas.getContext('2d', { alpha: false });
    if (!context) throw new PdfEngineError(PdfEngineErrorCode.RenderFailed);
    const image = new Image();
    await new Promise<void>((resolve, reject) => {
      image.onload = () => resolve();
      image.onerror = () => reject(new PdfEngineError(PdfEngineErrorCode.RenderFailed));
      image.src = remote.image;
    });
    canvas.width = Math.max(1, Math.round(remote.widthPx * Math.max(1, devicePixelRatio)));
    canvas.height = Math.max(1, Math.round(remote.heightPx * Math.max(1, devicePixelRatio)));
    context.drawImage(image, 0, 0, canvas.width, canvas.height);
    return { widthPx: remote.widthPx, heightPx: remote.heightPx, textRuns: remote.textRuns, hasText: remote.hasText };
  }

  renderThumbnail(pageIndex: number, width = 96, signal?: AbortSignal): Promise<string> {
    throwIfAborted(signal);
    return this.requireDocument().renderThumbnail(pageIndex, width, signal);
  }

  textRuns(pageIndex: number, signal?: AbortSignal): Promise<PdfTextRun[]> {
    throwIfAborted(signal);
    return this.requireDocument().textRuns(pageIndex, signal);
  }

  pageText(pageIndex: number, signal?: AbortSignal): Promise<string> {
    throwIfAborted(signal);
    return this.requireDocument().pageText(pageIndex, signal);
  }

  async textPages(options: PdfEngineTextPagesOptions = {}): Promise<PdfTextPage[]> {
    const document = this.requireDocument();
    if (document.textPages) return abortable(document.textPages(), options.signal);
    const pages: PdfTextPage[] = [];
    for (let index = 0; index < document.pageCount; index++) {
      throwIfAborted(options.signal);
      pages.push({ page: index + 1, text: await document.pageText(index) });
      options.onProgress?.(index + 1, document.pageCount);
    }
    return pages;
  }

  async decrypt(password: string): Promise<void> {
    const document = this.requireDocument();
    if (!document.decrypt) throw new PdfEngineError(PdfEngineErrorCode.EncryptedRequiresEngine);
    await document.decrypt(password);
  }

  dispose(): void {
    this.document?.dispose();
    this.document = null;
  }

  private requireDocument(): PdfRemoteDocument {
    if (!this.document) throw new PdfEngineError(PdfEngineErrorCode.EngineUnavailable);
    return this.document;
  }
}

function isEncryptedFailure(failure: unknown): boolean {
  return Boolean(failure && typeof failure === 'object'
    && (failure as { code?: unknown }).code === 'OFFICE_ENCRYPTED_FILE_UNSUPPORTED');
}
