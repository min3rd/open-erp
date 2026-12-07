/// <reference lib="webworker" />
/**
 * PDF worker (Sprint 19, G7 / FEAT-63).
 *
 * Parses the document, decrypts when a decryptor is available, renders pages
 * into an OffscreenCanvas and transfers ready ImageBitmaps back to the main
 * thread. Passwords are only used for the requested operation and are never
 * stored, posted back, logged or persisted.
 */

import { PdfEngineErrorCode } from './pdf-engine';
import { PdfDocument } from './pdf-objects';
import { PdfPageRenderer } from './pdf-render';
import type { PdfTextPage } from './pdf-text';
import {
  PDF_WORKER_PROTOCOL_VERSION,
  type PdfWorkerCapabilities,
  type PdfWorkerRequest,
  type PdfWorkerResponse,
} from './pdf-worker-protocol';

const scope = self as unknown as DedicatedWorkerGlobalScope;

let pdfDocument: PdfDocument | null = null;
let renderer: PdfPageRenderer | null = null;
let pageSizes: ReturnType<PdfDocument['pageSize']>[] = [];
const cancelled = new Set<number>();

const capabilities: PdfWorkerCapabilities = {
  offscreenCanvas: typeof OffscreenCanvas !== 'undefined'
    && typeof OffscreenCanvas.prototype.transferToImageBitmap === 'function',
  imageBitmap: typeof createImageBitmap === 'function',
};

scope.onmessage = (event: MessageEvent<PdfWorkerRequest>): void => {
  const request = event.data;
  if (!request || typeof request.id !== 'number') return;
  if (request.type === 'PDF_CANCEL') {
    cancelled.add(request.targetId);
    return;
  }
  void handle(request);
};

async function handle(request: PdfWorkerRequest): Promise<void> {
  try {
    switch (request.type) {
      case 'PDF_PING':
        post({ type: 'PDF_PONG', id: request.id, protocol: PDF_WORKER_PROTOCOL_VERSION, capabilities });
        return;
      case 'PDF_OPEN':
        await open(request.id, request.bytes, request.password);
        return;
      case 'PDF_DECRYPT':
        // No decryptor is bundled in the client worker. The adapter answers
        // with the controlled code instead of pretending to unlock the file.
        throw encryptedRequiresEngine();
      case 'PDF_RENDER':
        await renderPage(request.id, request.pageIndex, request.cssWidth, request.dpr, request.rotationOffset);
        return;
      case 'PDF_THUMBNAIL':
        await renderThumbnail(request.id, request.pageIndex, request.width);
        return;
      case 'PDF_TEXT_RUNS':
        await collectText(request.id, request.pageIndex);
        return;
      case 'PDF_PAGE_TEXT':
        await pageText(request.id, request.pageIndex);
        return;
      case 'PDF_TEXT_PAGES':
        await textPages(request.id);
        return;
      case 'PDF_DISPOSE':
        dispose();
        post({ type: 'PDF_DISPOSED', id: request.id });
        return;
      default:
        return;
    }
  } catch (failure) {
    post({ type: 'PDF_ERROR', id: request.id, code: errorCode(failure), params: errorParams(failure) });
  }
}

async function open(id: number, bytes: ArrayBuffer, password?: string): Promise<void> {
  dispose();
  try {
    pdfDocument = await PdfDocument.open(bytes);
  } catch (failure) {
    const code = errorCode(failure);
    if (code === 'OFFICE_ENCRYPTED_FILE_UNSUPPORTED') {
      throw encryptedRequiresEngine(password ? PdfEngineErrorCode.InvalidPassword : PdfEngineErrorCode.EncryptedRequiresEngine);
    }
    throw failure;
  }
  if (!capabilities.offscreenCanvas) {
    throw new Error(PdfEngineErrorCode.EngineUnavailable);
  }
  renderer = new PdfPageRenderer(pdfDocument);
  pageSizes = [];
  for (let index = 0; index < pdfDocument.pageCount; index++) pageSizes.push(pdfDocument.pageSize(index));
  post({
    type: 'PDF_OPENED',
    id,
    pageCount: pdfDocument.pageCount,
    pageSizes,
    encrypted: false,
  });
}

async function renderPage(id: number, pageIndex: number, cssWidth: number, dpr: number, rotationOffset: number): Promise<void> {
  const canvas = new OffscreenCanvas(1, 1);
  const result = await requireRenderer().render(pageIndex, canvas, cssWidth, dpr, rotationOffset);
  if (cancelled.delete(id)) return;
  const bitmap = canvas.transferToImageBitmap();
  post({
    type: 'PDF_RENDERED',
    id,
    widthPx: result.widthPx,
    heightPx: result.heightPx,
    textRuns: result.textRuns,
    hasText: result.hasText,
    bitmap,
  }, [bitmap]);
}

async function renderThumbnail(id: number, pageIndex: number, width: number): Promise<void> {
  const canvas = new OffscreenCanvas(1, 1);
  await requireRenderer().render(pageIndex, canvas, Math.max(16, width), 1);
  if (cancelled.delete(id)) return;
  const blob = await canvas.convertToBlob({ type: 'image/png' });
  const bitmap = await createImageBitmap(blob);
  post({ type: 'PDF_THUMBNAIL', id, bitmap }, [bitmap]);
}

async function collectText(id: number, pageIndex: number): Promise<void> {
  const runs = await requireRenderer().collectText(pageIndex);
  if (cancelled.delete(id)) return;
  post({ type: 'PDF_TEXT_RUNS', id, runs });
}

async function pageText(id: number, pageIndex: number): Promise<void> {
  const text = await requireRenderer().pageText(pageIndex);
  if (cancelled.delete(id)) return;
  post({ type: 'PDF_PAGE_TEXT', id, text });
}

async function textPages(id: number): Promise<void> {
  const engineRenderer = requireRenderer();
  const total = pdfDocument?.pageCount ?? 0;
  const pages: PdfTextPage[] = [];
  for (let index = 0; index < total; index++) {
    if (cancelled.delete(id)) return;
    pages.push({ page: index + 1, text: await engineRenderer.pageText(index) });
    if (index % 8 === 0 || index === total - 1) {
      post({ type: 'PDF_PROGRESS', id, operation: 'textPages', done: index + 1, total });
    }
  }
  post({ type: 'PDF_TEXT_PAGES', id, pages });
}

function requireRenderer(): PdfPageRenderer {
  if (!renderer) throw new Error('OFFICE_PDF_RENDER_FAILED');
  return renderer;
}

function dispose(): void {
  pdfDocument = null;
  renderer = null;
  pageSizes = [];
  cancelled.clear();
}

function encryptedRequiresEngine(code: string = PdfEngineErrorCode.EncryptedRequiresEngine): Error {
  const error = new Error(code) as Error & { code: string };
  error.code = code;
  return error;
}

function errorCode(failure: unknown): string {
  if (failure && typeof failure === 'object') {
    const code = (failure as { code?: unknown }).code;
    if (typeof code === 'string' && code.length) {
      return code === 'OFFICE_ENCRYPTED_FILE_UNSUPPORTED'
        ? PdfEngineErrorCode.EncryptedRequiresEngine
        : code;
    }
    const message = (failure as { message?: unknown }).message;
    if (typeof message === 'string' && message.startsWith('OFFICE_')) return message;
  }
  return PdfEngineErrorCode.RenderFailed;
}

function errorParams(failure: unknown): Record<string, string | number> | undefined {
  if (failure && typeof failure === 'object') {
    const params = (failure as { params?: unknown }).params;
    if (params && typeof params === 'object') return params as Record<string, string | number>;
  }
  return undefined;
}

function post(message: PdfWorkerResponse, transfer: Transferable[] = []): void {
  scope.postMessage(message, transfer);
}
