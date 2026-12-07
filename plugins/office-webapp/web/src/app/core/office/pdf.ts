import { OfficeBinaryError } from '../binary/magic-bytes';
import type { PdfPageInfo } from './types';
import { PdfDocument, type PdfPageSize } from './pdf-objects';
import { PdfPageRenderer, type PdfRenderResult, type PdfTextRun } from './pdf-render';
import type { PdfTextPage } from './pdf-text';

/**
 * Cheap metadata probe used before the parse/render engine starts.
 *
 * The previous implementation decoded the whole file to a Latin-1 string on the
 * main thread, which blocked the UI for multi-second spans on large PDFs. The
 * byte scanner below only walks the buffer and decodes a small MediaBox slice.
 */
export function parsePdfInfo(buffer: ArrayBuffer | Uint8Array): PdfPageInfo {
  const bytes = buffer instanceof Uint8Array ? buffer : new Uint8Array(buffer);
  if (bytes.length < 5 || String.fromCharCode(bytes[0], bytes[1], bytes[2], bytes[3], bytes[4]) !== '%PDF-') {
    throw new OfficeBinaryError('OFFICE_INVALID_MAGIC_BYTES', { extension: 'pdf' });
  }
  // Encrypted documents still open in the viewer shell so the UI can ask for a
  // password (engine-dependent) or show the controlled "requires engine" error.
  const encrypted = indexOfAscii(bytes, '/Encrypt', 0) >= 0;
  const pageCount = countPageObjects(bytes);
  const mediaBoxAt = indexOfAscii(bytes, '/MediaBox', 0);
  let widthPt = 612;
  let heightPt = 792;
  if (mediaBoxAt >= 0) {
    const slice = new TextDecoder('latin1').decode(bytes.subarray(mediaBoxAt, Math.min(bytes.length, mediaBoxAt + 256)));
    const mediaBox = /\/MediaBox\s*\[\s*([-+\d.]+)\s+([-+\d.]+)\s+([-+\d.]+)\s+([-+\d.]+)\s*\]/.exec(slice);
    if (mediaBox) {
      widthPt = Number(mediaBox[3]) - Number(mediaBox[1]);
      heightPt = Number(mediaBox[4]) - Number(mediaBox[2]);
    }
  }
  return {
    pageCount: Math.max(pageCount, 1),
    width: Math.round((widthPt * 96) / 72),
    height: Math.round((heightPt * 96) / 72),
    encrypted,
  };
}

function indexOfAscii(bytes: Uint8Array, text: string, from: number): number {
  const first = text.charCodeAt(0);
  const end = bytes.length - text.length;
  for (let index = Math.max(0, from); index <= end; index++) {
    if (bytes[index] !== first) continue;
    let match = true;
    for (let offset = 1; offset < text.length; offset++) {
      if (bytes[index + offset] !== text.charCodeAt(offset)) { match = false; break; }
    }
    if (match) return index;
  }
  return -1;
}

function countPageObjects(bytes: Uint8Array): number {
  let count = 0;
  let cursor = 0;
  for (;;) {
    const at = indexOfAscii(bytes, '/Type', cursor);
    if (at < 0) return count;
    let index = at + 5;
    while (index < bytes.length && isPdfWhitespaceByte(bytes[index])) index++;
    if (matchesAsciiAt(bytes, index, '/Page')) {
      const next = bytes[index + 5];
      // `/Pages` and `/PageLabels` must not be counted as page objects.
      if (next === undefined || isPdfWhitespaceByte(next) || isPdfDelimiterByte(next)) count++;
    }
    cursor = at + 5;
  }
}

function matchesAsciiAt(bytes: Uint8Array, index: number, text: string): boolean {
  if (index < 0 || index + text.length > bytes.length) return false;
  for (let offset = 0; offset < text.length; offset++) {
    if (bytes[index + offset] !== text.charCodeAt(offset)) return false;
  }
  return true;
}

function isPdfWhitespaceByte(byte: number): boolean {
  return byte === 0 || byte === 9 || byte === 10 || byte === 12 || byte === 13 || byte === 32;
}

function isPdfDelimiterByte(byte: number): boolean {
  return byte === 0x28 || byte === 0x29 || byte === 0x3c || byte === 0x3e || byte === 0x5b
    || byte === 0x5d || byte === 0x7b || byte === 0x7d || byte === 0x2f || byte === 0x25;
}

/**
 * Client-side PDF document façade used by the desktop and mobile viewers.
 * Parsing is shared, rendering is canvas based and text runs are exposed for
 * the selectable text layer and search.
 */
export class ClientPdfReader {
  private readonly textCache = new Map<number, string>();

  private constructor(
    readonly document: PdfDocument,
    private readonly renderer: PdfPageRenderer,
  ) {}

  static async open(buffer: ArrayBuffer | Uint8Array): Promise<ClientPdfReader> {
    const document = await PdfDocument.open(buffer);
    return new ClientPdfReader(document, new PdfPageRenderer(document));
  }

  get pageCount(): number {
    return this.document.pageCount;
  }

  pageSize(pageIndex: number): PdfPageSize {
    return this.document.pageSize(pageIndex);
  }

  renderPage(pageIndex: number, canvas: HTMLCanvasElement, cssWidth: number, dpr = 1, rotationOffset = 0): Promise<PdfRenderResult> {
    return this.renderer.render(pageIndex, canvas, cssWidth, dpr, rotationOffset);
  }

  renderThumbnail(pageIndex: number, width = 96): Promise<string> {
    return this.renderer.renderThumbnail(pageIndex, width);
  }

  textRuns(pageIndex: number): Promise<PdfTextRun[]> {
    return this.renderer.collectText(pageIndex);
  }

  async textPages(): Promise<PdfTextPage[]> {
    const pages: PdfTextPage[] = [];
    for (let index = 0; index < this.pageCount; index++) {
      pages.push({ page: index + 1, text: await this.pageText(index) });
    }
    return pages;
  }

  async pageText(pageIndex: number): Promise<string> {
    const cached = this.textCache.get(pageIndex);
    if (cached !== undefined) return cached;
    const text = await this.renderer.pageText(pageIndex);
    this.textCache.set(pageIndex, text);
    return text;
  }
}
