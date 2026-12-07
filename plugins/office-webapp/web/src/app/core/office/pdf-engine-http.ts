/**
 * Optional HTTP transport for `ServerPdfFallbackEngine` (Sprint 19, G7).
 *
 * No backend PDF renderer is deployed in this repository. The transport is
 * enabled only when the deployment sets `pdfServerFallbackUrl`; otherwise the
 * viewer keeps rendering locally. The endpoint contract:
 *
 *   POST   {endpoint}/sessions                        multipart file + optional password
 *   POST   {endpoint}/sessions/{id}/pages/{n}/render  { width, dpr, rotation }
 *   POST   {endpoint}/sessions/{id}/pages/{n}/thumbnail
 *   GET    {endpoint}/sessions/{id}/pages/{n}/text
 *   GET    {endpoint}/sessions/{id}/pages/{n}/text-runs
 *   DELETE {endpoint}/sessions/{id}
 *
 * Passwords travel only in the multipart body, never in a URL, log or storage.
 *
 * Sprint 19 / BUG-307 also ships a decrypt-only transport:
 *
 *   POST {pdfDecryptUrl}   multipart file + password -> application/pdf
 *
 * The viewer uses it as a last-resort fallback: local engines report
 * `OFFICE_PDF_ENCRYPTED_REQUIRES_ENGINE`, the server decrypts once, and the
 * decrypted bytes are opened again by the regular engine chain.
 */

import { HttpClient, HttpErrorResponse, HttpEventType, type HttpEvent, type HttpResponse } from '@angular/common/http';
import { Subject, filter, firstValueFrom, lastValueFrom, takeUntil, tap, type Observable } from 'rxjs';
import { PdfEngineError, PdfEngineErrorCode } from './pdf-engine';
import type { PdfRemoteDocument, PdfRemoteRender, PdfServerTransport } from './pdf-engine-adapters';
import type { PdfPageSize } from './pdf-objects';
import type { PdfTextRun } from './pdf-render';
import type { PdfTextPage } from './pdf-text';

interface HttpOpenResponse {
  readonly session_id: string;
  readonly page_count: number;
  readonly page_sizes: Array<{ width_pt: number; height_pt: number; width_px: number; height_px: number; rotate: number }>;
}

interface HttpRenderResponse {
  readonly width_px: number;
  readonly height_px: number;
  readonly text_runs: PdfTextRun[];
  readonly has_text: boolean;
  readonly image_base64: string;
}

/** Progress/cancellation delivered to the viewer while a decrypt request runs. */
export interface PdfDecryptOptions {
  readonly signal?: AbortSignal;
  /** Upload bytes observed so far; `total` is null when the browser omits it. */
  readonly onProgress?: (loaded: number, total: number | null) => void;
}

/** One-shot server-side decryptor: returns PDF bytes without encryption. */
export type PdfDecryptor = (
  bytes: ArrayBuffer,
  password: string,
  options?: PdfDecryptOptions,
) => Promise<ArrayBuffer>;

export function createHttpPdfServerTransport(http: HttpClient, endpoint: string | null): PdfServerTransport | null {
  const base = endpoint?.trim().replace(/\/+$/, '');
  return base ? new HttpPdfServerTransport(http, base) : null;
}

/**
 * Creates the optional decrypt-only fallback. The endpoint receives the PDF
 * and the password as multipart fields and answers with `application/pdf`; error
 * bodies are JSON envelopes whose `code` selects the i18n message.
 */
export function createHttpPdfDecryptor(http: HttpClient, url: string | null): PdfDecryptor | null {
  const endpoint = url?.trim();
  if (!endpoint) return null;
  return async (bytes: ArrayBuffer, password: string, options: PdfDecryptOptions = {}): Promise<ArrayBuffer> => {
    const signal = options.signal;
    if (signal?.aborted) throw new PdfEngineError(PdfEngineErrorCode.RenderCancelled);
    const form = new FormData();
    form.append('file', new Blob([bytes], { type: 'application/pdf' }), 'document.pdf');
    form.append('password', password);
    const abort$ = new Subject<void>();
    const onAbort = (): void => abort$.next();
    signal?.addEventListener('abort', onAbort, { once: true });
    try {
      // `observe: 'events'` + `reportProgress` keeps the upload observable so the
      // viewer can show real progress; `takeUntil` aborts the underlying XHR.
      const events = http.post(endpoint, form, {
        responseType: 'arraybuffer',
        observe: 'events',
        reportProgress: true,
      }) as Observable<HttpEvent<ArrayBuffer>>;
      const response = await lastValueFrom(events.pipe(
        tap((event) => {
          if (event.type === HttpEventType.UploadProgress) {
            options.onProgress?.(event.loaded, event.total ?? null);
          }
        }),
        filter((event): event is HttpResponse<ArrayBuffer> => event.type === HttpEventType.Response),
        takeUntil(abort$),
      ));
      if (!response.body?.byteLength) throw new PdfEngineError(PdfEngineErrorCode.RenderFailed);
      return response.body;
    } catch (failure) {
      if (signal?.aborted) throw new PdfEngineError(PdfEngineErrorCode.RenderCancelled);
      throw decryptFailure(failure);
    } finally {
      signal?.removeEventListener('abort', onAbort);
      abort$.complete();
    }
  };
}

function decryptFailure(failure: unknown): PdfEngineError {
  switch (serverErrorCode(failure)) {
    case PdfEngineErrorCode.PasswordRequired:
      return new PdfEngineError(PdfEngineErrorCode.PasswordRequired);
    case PdfEngineErrorCode.InvalidPassword:
      return new PdfEngineError(PdfEngineErrorCode.InvalidPassword);
    default:
      return new PdfEngineError(PdfEngineErrorCode.EngineUnavailable);
  }
}

/** Reads the JSON error envelope carried as an ArrayBuffer response body. */
function serverErrorCode(failure: unknown): string | null {
  const body = failure instanceof HttpErrorResponse
    ? failure.error
    : (failure as { error?: unknown } | null)?.error;
  if (!(body instanceof ArrayBuffer)) return null;
  try {
    const parsed = JSON.parse(new TextDecoder().decode(body)) as { code?: unknown };
    return typeof parsed.code === 'string' ? parsed.code : null;
  } catch {
    return null;
  }
}

export class HttpPdfServerTransport implements PdfServerTransport {
  private sessionId: string | null = null;
  private readonly http: HttpClient;
  private readonly endpoint: string;

  constructor(http: HttpClient, endpoint: string) {
    this.http = http;
    this.endpoint = endpoint;
  }

  async open(bytes: ArrayBuffer, password?: string): Promise<PdfRemoteDocument> {
    const form = new FormData();
    form.append('file', new Blob([bytes], { type: 'application/pdf' }), 'document.pdf');
    if (password) form.append('password', password);
    try {
      const response = await firstValueFrom(this.http.post<HttpOpenResponse>(`${this.endpoint}/sessions`, form));
      this.sessionId = response.session_id;
      const sizes: PdfPageSize[] = response.page_sizes.map((size) => ({
        widthPt: size.width_pt,
        heightPt: size.height_pt,
        widthPx: size.width_px,
        heightPx: size.height_px,
        rotate: size.rotate,
      }));
      return new HttpPdfRemoteDocument(this.http, this.endpoint, response.session_id, sizes);
    } catch {
      throw new PdfEngineError(PdfEngineErrorCode.EngineUnavailable);
    }
  }

  dispose(): void {
    const id = this.sessionId;
    this.sessionId = null;
    if (!id) return;
    void firstValueFrom(this.http.delete(`${this.endpoint}/sessions/${encodeURIComponent(id)}`)).catch(() => undefined);
  }
}

class HttpPdfRemoteDocument implements PdfRemoteDocument {
  readonly pageCount: number;
  private readonly http: HttpClient;
  private readonly endpoint: string;
  private readonly sessionId: string;
  private readonly sizes: PdfPageSize[];

  constructor(http: HttpClient, endpoint: string, sessionId: string, sizes: PdfPageSize[]) {
    this.http = http;
    this.endpoint = endpoint;
    this.sessionId = sessionId;
    this.sizes = sizes;
    this.pageCount = sizes.length;
  }

  pageSize(pageIndex: number): PdfPageSize {
    const size = this.sizes[pageIndex];
    if (!size) throw new PdfEngineError(PdfEngineErrorCode.RenderFailed);
    return size;
  }

  async renderPage(
    pageIndex: number,
    cssWidth: number,
    devicePixelRatio: number,
    rotationOffset: number,
  ): Promise<PdfRemoteRender> {
    const page = this.pageUrl(pageIndex);
    try {
      const response = await firstValueFrom(this.http.post<HttpRenderResponse>(`${page}/render`, {
        width: cssWidth,
        dpr: devicePixelRatio,
        rotation: rotationOffset,
      }));
      return {
        widthPx: response.width_px,
        heightPx: response.height_px,
        textRuns: response.text_runs ?? [],
        hasText: response.has_text,
        image: `data:image/png;base64,${response.image_base64}`,
      };
    } catch {
      throw new PdfEngineError(PdfEngineErrorCode.RenderFailed);
    }
  }

  async renderThumbnail(pageIndex: number, width: number): Promise<string> {
    try {
      const response = await firstValueFrom(this.http.post<{ image_base64: string }>(
        `${this.pageUrl(pageIndex)}/thumbnail`,
        { width },
      ));
      return `data:image/png;base64,${response.image_base64}`;
    } catch {
      throw new PdfEngineError(PdfEngineErrorCode.RenderFailed);
    }
  }

  async textRuns(pageIndex: number): Promise<PdfTextRun[]> {
    try {
      const response = await firstValueFrom(this.http.get<{ runs: PdfTextRun[] }>(`${this.pageUrl(pageIndex)}/text-runs`));
      return response.runs ?? [];
    } catch {
      throw new PdfEngineError(PdfEngineErrorCode.RenderFailed);
    }
  }

  async pageText(pageIndex: number): Promise<string> {
    try {
      const response = await firstValueFrom(this.http.get<{ text: string }>(`${this.pageUrl(pageIndex)}/text`));
      return response.text ?? '';
    } catch {
      throw new PdfEngineError(PdfEngineErrorCode.RenderFailed);
    }
  }

  async textPages(): Promise<PdfTextPage[]> {
    const pages: PdfTextPage[] = [];
    for (let index = 0; index < this.pageCount; index++) {
      pages.push({ page: index + 1, text: await this.pageText(index) });
    }
    return pages;
  }

  dispose(): void {
    void firstValueFrom(this.http.delete(`${this.endpoint}/sessions/${encodeURIComponent(this.sessionId)}`)).catch(() => undefined);
  }

  private pageUrl(pageIndex: number): string {
    return `${this.endpoint}/sessions/${encodeURIComponent(this.sessionId)}/pages/${pageIndex + 1}`;
  }
}
