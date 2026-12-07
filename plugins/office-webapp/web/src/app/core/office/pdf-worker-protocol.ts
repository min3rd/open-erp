/** Message contract between the PDF viewer and `pdf.worker.ts`. */

import type { PdfPageSize } from './pdf-objects';
import type { PdfTextRun } from './pdf-render';
import type { PdfTextPage } from './pdf-text';

export const PDF_WORKER_PROTOCOL_VERSION = 1;

export type PdfWorkerRequest =
  | { type: 'PDF_PING'; id: number }
  | { type: 'PDF_OPEN'; id: number; bytes: ArrayBuffer; password?: string }
  | { type: 'PDF_DECRYPT'; id: number; password: string }
  | { type: 'PDF_RENDER'; id: number; pageIndex: number; cssWidth: number; dpr: number; rotationOffset: number }
  | { type: 'PDF_THUMBNAIL'; id: number; pageIndex: number; width: number }
  | { type: 'PDF_TEXT_RUNS'; id: number; pageIndex: number }
  | { type: 'PDF_PAGE_TEXT'; id: number; pageIndex: number }
  | { type: 'PDF_TEXT_PAGES'; id: number }
  | { type: 'PDF_CANCEL'; id: number; targetId: number }
  | { type: 'PDF_DISPOSE'; id: number };

export interface PdfWorkerCapabilities {
  readonly offscreenCanvas: boolean;
  readonly imageBitmap: boolean;
}

export type PdfWorkerResponse =
  | { type: 'PDF_PONG'; id: number; protocol: number; capabilities: PdfWorkerCapabilities }
  | { type: 'PDF_OPENED'; id: number; pageCount: number; pageSizes: PdfPageSize[]; encrypted: boolean }
  | { type: 'PDF_DECRYPTED'; id: number }
  | {
    type: 'PDF_RENDERED';
    id: number;
    widthPx: number;
    heightPx: number;
    textRuns: PdfTextRun[];
    hasText: boolean;
    bitmap: ImageBitmap;
  }
  | { type: 'PDF_THUMBNAIL'; id: number; bitmap: ImageBitmap }
  | { type: 'PDF_TEXT_RUNS'; id: number; runs: PdfTextRun[] }
  | { type: 'PDF_PAGE_TEXT'; id: number; text: string }
  | { type: 'PDF_TEXT_PAGES'; id: number; pages: PdfTextPage[] }
  | { type: 'PDF_PROGRESS'; id: number; operation: string; done: number; total: number }
  | { type: 'PDF_DISPOSED'; id: number }
  | { type: 'PDF_ERROR'; id: number; code: string; params?: Record<string, string | number> };
