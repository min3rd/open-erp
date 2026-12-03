import { OfficeBinaryError } from '../binary/magic-bytes';
import type { PdfPageInfo } from './types';
import { PdfDocument, type PdfPageSize } from './pdf-objects';
import { PdfPageRenderer, type PdfRenderResult, type PdfTextRun } from './pdf-render';
import type { PdfTextPage } from './pdf-text';

export function parsePdfInfo(buffer: ArrayBuffer | Uint8Array): PdfPageInfo {
  const bytes = buffer instanceof Uint8Array ? buffer : new Uint8Array(buffer);
  const text = new TextDecoder('latin1').decode(bytes);
  if (!text.startsWith('%PDF-')) {
    throw new OfficeBinaryError('OFFICE_INVALID_MAGIC_BYTES', { extension: 'pdf' });
  }
  if (/\/Encrypt\b/.test(text)) {
    throw new OfficeBinaryError('OFFICE_ENCRYPTED_FILE_UNSUPPORTED', { extension: 'pdf' });
  }
  const pageMatches = text.match(/\/Type\s*\/Page\b/g);
  const pageCount = pageMatches ? pageMatches.length : 0;
  const mediaBox = /\/MediaBox\s*\[\s*([\d.]+)\s+([\d.]+)\s+([\d.]+)\s+([\d.]+)\s*\]/.exec(text);
  const widthPt = mediaBox ? Number(mediaBox[3]) - Number(mediaBox[1]) : 612;
  const heightPt = mediaBox ? Number(mediaBox[4]) - Number(mediaBox[2]) : 792;
  return {
    pageCount: Math.max(pageCount, 1),
    width: Math.round((widthPt * 96) / 72),
    height: Math.round((heightPt * 96) / 72),
  };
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
