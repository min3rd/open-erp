import { NgTemplateOutlet } from '@angular/common';
import { Component, ElementRef, HostListener, OnDestroy, OnInit, ViewChild, computed, effect, inject, signal, untracked } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { DomSanitizer, type SafeHtml, type SafeResourceUrl } from '@angular/platform-browser';
import { ActivatedRoute } from '@angular/router';
import { firstValueFrom } from 'rxjs';
import {
  IonBackButton, IonButtons, IonContent, IonHeader, IonTitle, IonToolbar,
} from '@ionic/angular/standalone';
import { API_BASE_URL, TranslatePipe } from '@shared';
import { openOfficeFile } from '@plugins/office-webapp/office/parser';
import { ClientPdfReader } from '@plugins/office-webapp/office/pdf';
import type { PdfTextRun } from '@plugins/office-webapp/office/pdf-render';
import { pdfSearchSummary, searchPdfPages, type PdfSearchHit, type PdfTextPage } from '@plugins/office-webapp/office/pdf-text';
import { mediaMimeType } from '@plugins/office-webapp/office/pptx';
import { sanitizeSvgBytes } from '@plugins/office-webapp/office/url-safety';
import { tableCellLayout } from '@plugins/office-webapp/office/word-tables';
import { numberToColumn } from '@plugins/office-webapp/office/xlsx';
import type {
  ExcelSheet, OfficeApp, OfficeDocument, PptShape, WordBlock, WordCellSpan, WordCellStyle,
  WordNestedTable, WordNote, WordParagraph, WordRun, WordTableBorders,
} from '@plugins/office-webapp/office/types';

interface Envelope<T> {
  success: boolean;
  code: string;
  data: T;
}

interface OfficeDocumentMeta {
  id: string;
  original_filename: string;
  mime_type: string;
  current_version: number;
}

@Component({
  selector: 'app-office-viewer',
  standalone: true,
  imports: [IonHeader, IonToolbar, IonTitle, IonContent, IonButtons, IonBackButton, TranslatePipe, NgTemplateOutlet],
  templateUrl: './office-viewer.page.html',
  styleUrl: './office-viewer.page.css',
})
export class OfficeViewerPage implements OnInit, OnDestroy {
  private readonly sanitizer = inject(DomSanitizer);
  private readonly http = inject(HttpClient);
  private readonly route = inject(ActivatedRoute);
  private readonly apiBase = (inject(API_BASE_URL) ?? '').replace(/\/$/, '');

  @ViewChild('fileInput') private fileInput?: ElementRef<HTMLInputElement>;
  @ViewChild('pdfCanvas') private pdfCanvasRef?: ElementRef<HTMLCanvasElement>;

  readonly doc = signal<OfficeDocument | null>(null);
  readonly error = signal<string | null>(null);
  readonly loading = signal(false);
  readonly erpDocId = signal<string | null>(null);
  readonly erpVersion = signal<number | null>(null);
  readonly zoom = signal(100);
  readonly sheetIndex = signal(0);
  readonly slideIndex = signal(0);
  readonly pdfPage = signal(1);
  readonly darkMode = signal(false);
  readonly activePanel = signal<'outline' | 'comments' | 'pdf-thumbs' | null>(null);
  readonly findOpen = signal(false);
  readonly findQuery = signal('');
  readonly findMatchIndex = signal(0);
  readonly currentWordPage = signal(1);
  readonly pdfUrl = signal<SafeResourceUrl | null>(null);
  readonly sourceBytes = signal<ArrayBuffer | null>(null);
  private pdfObjectUrl: string | null = null;
  private readonly wordMediaUrls = new Map<string, string>();
  private urlReady = false;
  private pendingViewParams: URLSearchParams | null = null;
  private loadSeq = 0;

  constructor() {
    effect(() => {
      const reader = this.pdfReader();
      this.pdfPage();
      this.zoom();
      if (!reader || this.doc()?.app !== 'pdf') return;
      untracked(() => this.schedulePdfRender());
    });
    effect(() => {
      this.zoom();
      this.sheetIndex();
      this.slideIndex();
      this.pdfPage();
      this.darkMode();
      this.activePanel();
      this.findQuery();
      if (this.urlReady) this.syncUrlState();
    });
  }

  readonly app = computed<OfficeApp | null>(() => this.doc()?.app ?? null);
  readonly footnotes = computed<WordNote[]>(() => this.doc()?.word?.notes?.footnotes ?? []);
  readonly endnotes = computed<WordNote[]>(() => this.doc()?.word?.notes?.endnotes ?? []);
  readonly wordHeadings = computed(() => {
    const blocks = this.doc()?.word?.blocks ?? [];
    const list: Array<{ blockIndex: number; text: string; level: number }> = [];
    blocks.forEach((blk, idx) => {
      if (blk.kind === 'paragraph' && blk.paragraph.headingLevel) {
        const text = blk.paragraph.runs.map((r) => r.text).join('').trim();
        if (text) list.push({ blockIndex: idx, text, level: blk.paragraph.headingLevel });
      }
    });
    return list;
  });
  readonly wordComments = computed(() => this.doc()?.word?.comments ?? []);
  readonly findMatches = computed<number[]>(() => {
    const q = this.findQuery().trim().toLowerCase();
    const blocks = this.doc()?.word?.blocks ?? [];
    if (!q) return [];
    const hits: number[] = [];
    blocks.forEach((blk, idx) => {
      const text = blk.kind === 'paragraph'
        ? blk.paragraph.runs.map((r) => r.text).join('')
        : blk.rows.map((r) => r.map((c) => c.map((p) => p.runs.map((x) => x.text).join('')).join(' ')).join(' ')).join(' ');
      if (text.toLowerCase().includes(q)) hits.push(idx);
    });
    return hits;
  });
  readonly estimatedPageCount = computed(() => {
    const blocks = this.doc()?.word?.blocks ?? [];
    if (!blocks.length) return 1;
    const explicitBreaks = blocks.filter(
      (b) => b.kind === 'paragraph' && b.paragraph.runs.some((r) => r.pageBreak),
    ).length;
    return Math.max(explicitBreaks + 1, Math.ceil(blocks.length / 16));
  });
  readonly sheet = computed<ExcelSheet | null>(() => {
    const sheets = this.doc()?.excel?.sheets ?? [];
    return sheets[Math.min(this.sheetIndex(), Math.max(sheets.length - 1, 0))] ?? null;
  });
  readonly slide = computed(() => {
    const slides = this.doc()?.ppt?.slides ?? [];
    return slides[Math.min(this.slideIndex(), Math.max(slides.length - 1, 0))] ?? null;
  });
  readonly pdfPageUrl = computed(() => {
    const base = this.pdfBase();
    if (!base) return null;
    return this.sanitizer.bypassSecurityTrustResourceUrl(`${base}#page=${this.pdfPage()}&toolbar=0&navpanes=0`);
  });
  private readonly pdfBase = signal<string | null>(null);
  readonly pdfReader = signal<ClientPdfReader | null>(null);
  readonly pdfRuns = signal<PdfTextRun[]>([]);
  readonly pdfRendering = signal(false);
  readonly pdfRenderError = signal<string | null>(null);
  readonly pdfThumbs = signal<Record<number, string>>({});
  readonly pdfTextPages = signal<PdfTextPage[]>([]);
  readonly pdfHasText = signal(true);
  readonly pdfIndexing = signal(false);
  private pdfIndexStarted = false;
  private pdfRenderSeq = 0;
  private pdfThumbQueue: number[] = [];
  private pdfThumbBusy = false;
  private pdfTouchStart: { x: number; y: number } | null = null;

  readonly pdfBaseWidth = computed(() => {
    const reader = this.pdfReader();
    if (!reader) return 358;
    const size = reader.pageSize(this.pdfPage() - 1);
    return Math.max(180, Math.min(390 - 24, Math.round(size.widthPx)));
  });
  readonly pdfDisplayWidth = computed(() => Math.max(120, Math.round((this.pdfBaseWidth() * this.zoom()) / 100)));
  readonly pdfDisplayHeight = computed(() => {
    const reader = this.pdfReader();
    if (!reader) return 480;
    const size = reader.pageSize(this.pdfPage() - 1);
    return Math.max(120, Math.round((this.pdfDisplayWidth() * size.heightPt) / size.widthPt));
  });
  readonly pdfPageCount = computed(() => this.pdfReader()?.pageCount ?? this.doc()?.pdf?.pageCount ?? 1);
  readonly pdfFindHits = computed<PdfSearchHit[]>(() => searchPdfPages(this.pdfTextPages(), this.findQuery()));
  readonly pdfFindPosition = computed(() => pdfSearchSummary(this.pdfFindHits(), this.findMatchIndex()));

  ngOnInit(): void {
    this.route.queryParamMap.subscribe((params) => {
      this.applyViewParams(params);
      this.urlReady = true;
      const docId = params.get('docId');
      if (!docId) return;
      const version = Number(params.get('version'));
      this.pendingViewParams = new URLSearchParams(location.search);
      void this.openFromErp(docId, Number.isFinite(version) && version > 0 ? version : undefined);
    });
  }

  @HostListener('window:popstate')
  onPopState(): void {
    this.applyViewParams(new URLSearchParams(location.search));
  }

  /** Route-driven viewer state: zoom, sheet, slide and PDF page live in the URL. */
  private applyViewParams(params: { get(name: string): string | null }): void {
    const read = (name: string, fallback: number, min: number, max: number): number => {
      const raw = params.get(name);
      if (raw === null) return fallback;
      const value = Number(raw);
      return Number.isFinite(value) ? Math.min(max, Math.max(min, Math.round(value))) : fallback;
    };
    if (params.get('zoom') !== null) this.zoom.set(read('zoom', 100, 50, 200));
    if (params.get('sheet') !== null) this.sheetIndex.set(read('sheet', 0, 0, 9999));
    if (params.get('slide') !== null) this.slideIndex.set(read('slide', 0, 0, 9999));
    if (params.get('page') !== null) this.pdfPage.set(read('page', 1, 1, 99999));
    if (params.get('dark') !== null) this.darkMode.set(params.get('dark') === '1');
    const panel = params.get('panel');
    if (panel === 'outline' || panel === 'comments' || panel === 'pdf-thumbs') this.activePanel.set(panel);
    if (params.get('find') !== null) {
      const q = params.get('find') ?? '';
      this.findQuery.set(q);
      if (q) this.findOpen.set(true);
    }
  }

  private syncUrlState(): void {
    try {
      const url = new URL(location.href);
      const set = (name: string, value: string | null): void => {
        if (value === null) url.searchParams.delete(name);
        else url.searchParams.set(name, value);
      };
      set('zoom', this.zoom() === 100 ? null : String(this.zoom()));
      set('sheet', this.sheetIndex() ? String(this.sheetIndex()) : null);
      set('slide', this.slideIndex() ? String(this.slideIndex()) : null);
      set('page', this.pdfPage() > 1 ? String(this.pdfPage()) : null);
      set('dark', this.darkMode() ? '1' : null);
      set('panel', this.activePanel());
      set('find', this.findQuery() || null);
      if (url.href !== location.href) history.replaceState(history.state, '', url.toString());
    } catch {
      // URL sync is best-effort (sandboxed embeds may block history)
    }
  }

  toggleDarkMode(): void {
    this.darkMode.update((v) => !v);
  }

  toggleFind(): void {
    this.findOpen.update((value) => !value);
    if (this.findOpen()) {
      this.findMatchIndex.set(0);
      this.ensurePdfTextIndex();
    }
  }

  private ensurePdfTextIndex(): void {
    const reader = this.pdfReader();
    if (!reader || this.pdfIndexStarted || this.doc()?.app !== 'pdf') return;
    this.pdfIndexStarted = true;
    this.pdfIndexing.set(true);
    void (async () => {
      const pages: PdfTextPage[] = [];
      for (let index = 0; index < reader.pageCount; index++) {
        pages.push({ page: index + 1, text: await reader.pageText(index) });
        if (index % 8 === 0) this.pdfTextPages.set([...pages]);
        if (index % 16 === 15) await new Promise((resolve) => setTimeout(resolve, 0));
      }
      this.pdfTextPages.set(pages);
      this.pdfHasText.set(pages.some((page) => page.text.trim().length > 0));
      const hits = this.pdfFindHits();
      this.findMatchIndex.set(0);
      if (hits.length) this.pdfPage.set(hits[0].page);
    })().finally(() => this.pdfIndexing.set(false));
  }

  togglePanel(panel: 'outline' | 'comments' | 'pdf-thumbs'): void {
    this.activePanel.update((curr) => curr === panel ? null : panel);
    if (panel === 'pdf-thumbs' && this.activePanel() === 'pdf-thumbs') this.enqueuePdfThumbsAround(this.pdfPage(), 4);
  }

  nextFindMatch(): void {
    if (this.doc()?.app === 'pdf') {
      const hits = this.pdfFindHits();
      if (!hits.length) return;
      const next = (this.findMatchIndex() + 1) % hits.length;
      this.findMatchIndex.set(next);
      this.pdfPage.set(hits[next].page);
      return;
    }
    const hits = this.findMatches();
    if (!hits.length) return;
    const next = (this.findMatchIndex() + 1) % hits.length;
    this.findMatchIndex.set(next);
    this.scrollToBlock(hits[next]);
  }

  prevFindMatch(): void {
    if (this.doc()?.app === 'pdf') {
      const hits = this.pdfFindHits();
      if (!hits.length) return;
      const prev = (this.findMatchIndex() - 1 + hits.length) % hits.length;
      this.findMatchIndex.set(prev);
      this.pdfPage.set(hits[prev].page);
      return;
    }
    const hits = this.findMatches();
    if (!hits.length) return;
    const prev = (this.findMatchIndex() - 1 + hits.length) % hits.length;
    this.findMatchIndex.set(prev);
    this.scrollToBlock(hits[prev]);
  }

  scrollToBlock(blockIndex: number): void {
    const el = document.querySelector<HTMLElement>(`[data-mv-block="${blockIndex}"]`);
    el?.scrollIntoView({ behavior: 'smooth', block: 'center' });
    this.activePanel.set(null);
  }

  onWordScroll(event: Event): void {
    const el = event.target as HTMLElement | null;
    if (!el) return;
    const maxScroll = Math.max(1, el.scrollHeight - el.clientHeight);
    const ratio = Math.min(1, Math.max(0, el.scrollTop / maxScroll));
    const total = this.estimatedPageCount();
    this.currentWordPage.set(Math.min(total, Math.max(1, Math.floor(ratio * total) + 1)));
  }

  isFindMatch(blockIndex: number): boolean {
    const hits = this.findMatches();
    return hits.includes(blockIndex);
  }

  isCurrentFindMatch(blockIndex: number): boolean {
    const hits = this.findMatches();
    return hits[this.findMatchIndex()] === blockIndex;
  }

  async openFromErp(docId: string, version?: number): Promise<void> {
    const seq = ++this.loadSeq;
    this.error.set(null);
    this.loading.set(true);
    try {
      const encodedId = encodeURIComponent(docId);
      const meta = await firstValueFrom(
        this.http.get<Envelope<OfficeDocumentMeta>>(`${this.apiBase}/api/v1/office/documents/${encodedId}`),
      );
      if (seq !== this.loadSeq) return;
      const url = `${this.apiBase}/api/v1/office/documents/${encodedId}/content${version ? `?version=${version}` : ''}`;
      const response = await firstValueFrom(this.http.get(url, {
        observe: 'response',
        responseType: 'arraybuffer',
      }));
      if (seq !== this.loadSeq) return;
      const buffer = response.body ?? new ArrayBuffer(0);
      const parsed = await openOfficeFile(meta.data.original_filename, buffer);
      if (seq !== this.loadSeq) return;
      this.applyBuffer(parsed, buffer, meta.data.original_filename);
      this.erpDocId.set(docId);
      this.erpVersion.set(Number(response.headers.get('x-document-version')) || meta.data.current_version);
    } catch (failure) {
      if (seq === this.loadSeq) this.error.set(this.describeErpError(failure));
    } finally {
      if (seq === this.loadSeq) this.loading.set(false);
    }
  }

  pickFile(): void {
    this.fileInput?.nativeElement.click();
  }

  async onFileInput(event: Event): Promise<void> {
    const input = event.target as HTMLInputElement;
    const file = input.files?.[0];
    input.value = '';
    if (file) await this.open(file);
  }

  async onDrop(event: DragEvent): Promise<void> {
    event.preventDefault();
    const file = event.dataTransfer?.files?.[0];
    if (file) await this.open(file);
  }

  onDragOver(event: DragEvent): void {
    event.preventDefault();
  }

  async open(file: File): Promise<void> {
    const seq = ++this.loadSeq;
    this.error.set(null);
    try {
      const buffer = await file.arrayBuffer();
      if (seq !== this.loadSeq) return;
      const parsed = await openOfficeFile(file.name, buffer);
      if (seq !== this.loadSeq) return;
      this.applyBuffer(parsed, buffer, file.name);
      this.erpDocId.set(null);
      this.erpVersion.set(null);
    } catch (failure) {
      if (seq === this.loadSeq) this.error.set(this.describeError(failure));
    }
  }

  ngOnDestroy(): void {
    this.revokePdf();
    this.revokeMedia();
  }

  close(): void {
    this.loadSeq++;
    this.revokePdf();
    this.revokeMedia();
    this.doc.set(null);
    this.sourceBytes.set(null);
    this.error.set(null);
    this.erpDocId.set(null);
  }

  zoomBy(delta: number): void {
    this.zoom.update((value) => Math.min(200, Math.max(50, value + delta)));
  }

  nextSheet(): void {
    const count = this.doc()?.excel?.sheets.length ?? 0;
    this.sheetIndex.update((value) => Math.min(count - 1, value + 1));
  }

  prevSheet(): void {
    this.sheetIndex.update((value) => Math.max(0, value - 1));
  }

  nextSlide(): void {
    const count = this.doc()?.ppt?.slides.length ?? 0;
    this.slideIndex.update((value) => Math.min(count - 1, value + 1));
  }

  prevSlide(): void {
    this.slideIndex.update((value) => Math.max(0, value - 1));
  }

  nextPdfPage(): void {
    const count = this.pdfPageCount();
    this.pdfPage.update((value) => Math.min(count, value + 1));
  }

  prevPdfPage(): void {
    this.pdfPage.update((value) => Math.max(1, value - 1));
  }

  pdfPageNumbers(): number[] {
    const count = this.pdfPageCount();
    return Array.from({ length: Math.max(1, count) }, (_, index) => index + 1);
  }

  pdfThumbImage(page: number): string | null {
    return this.pdfThumbs()[page] ?? null;
  }

  pdfRunSegments(run: PdfTextRun): Array<{ text: string; match: boolean }> {
    const query = this.findQuery().trim();
    if (!query) return [{ text: run.text, match: false }];
    const lower = run.text.toLowerCase();
    const needle = query.toLowerCase();
    const segments: Array<{ text: string; match: boolean }> = [];
    let from = 0;
    while (from < run.text.length) {
      const at = lower.indexOf(needle, from);
      if (at < 0) break;
      if (at > from) segments.push({ text: run.text.slice(from, at), match: false });
      segments.push({ text: run.text.slice(at, at + needle.length), match: true });
      from = at + needle.length;
    }
    if (from < run.text.length) segments.push({ text: run.text.slice(from), match: false });
    return segments.length ? segments : [{ text: run.text, match: false }];
  }

  onPdfFindInput(value: string): void {
    this.findQuery.set(value);
    this.ensurePdfTextIndex();
    const hits = this.pdfFindHits();
    this.findMatchIndex.set(0);
    if (hits.length) this.pdfPage.set(hits[0].page);
  }

  onPdfTouchStart(event: TouchEvent): void {
    const touch = event.touches[0];
    if (touch) this.pdfTouchStart = { x: touch.clientX, y: touch.clientY };
  }

  onPdfTouchEnd(event: TouchEvent): void {
    const start = this.pdfTouchStart;
    this.pdfTouchStart = null;
    const touch = event.changedTouches[0];
    if (!start || !touch) return;
    const dx = touch.clientX - start.x;
    const dy = touch.clientY - start.y;
    if (Math.abs(dx) < 48 || Math.abs(dx) < Math.abs(dy) * 1.5) return;
    if (dx < 0) this.nextPdfPage();
    else this.prevPdfPage();
  }

  private schedulePdfRender(): void {
    const seq = ++this.pdfRenderSeq;
    setTimeout(async () => {
      if (seq !== this.pdfRenderSeq) return;
      const reader = this.pdfReader();
      const canvas = this.pdfCanvasRef?.nativeElement;
      if (!reader || !canvas) {
        if (reader && seq === this.pdfRenderSeq) setTimeout(() => this.schedulePdfRender(), 60);
        return;
      }
      this.pdfRendering.set(true);
      try {
        const result = await reader.renderPage(
          this.pdfPage() - 1,
          canvas,
          this.pdfDisplayWidth(),
          window.devicePixelRatio || 1,
        );
        if (seq !== this.pdfRenderSeq) return;
        this.pdfRuns.set(result.textRuns);
        this.pdfRenderError.set(null);
        this.enqueuePdfThumbsAround(this.pdfPage(), 1);
      } catch (failure) {
        if (seq !== this.pdfRenderSeq) return;
        const code = failure && typeof failure === 'object' && 'code' in failure
          ? String((failure as { code: unknown }).code)
          : 'OFFICE_PDF_RENDER_FAILED';
        this.pdfRenderError.set(code);
        this.pdfRuns.set([]);
      } finally {
        if (seq === this.pdfRenderSeq) this.pdfRendering.set(false);
      }
    }, 0);
  }

  private enqueuePdfThumbsAround(page: number, radius: number): void {
    const reader = this.pdfReader();
    if (!reader) return;
    const first = Math.max(1, page - radius);
    const last = Math.min(reader.pageCount, page + radius);
    for (let index = first; index <= last; index++) {
      if (!this.pdfThumbs()[index] && !this.pdfThumbQueue.includes(index)) this.pdfThumbQueue.push(index);
    }
    this.pumpPdfThumbs();
  }

  onPdfThumbsScroll(event: Event): void {
    const element = event.target as HTMLElement;
    const perItem = 140;
    const first = Math.max(1, Math.floor(element.scrollTop / perItem) - 2);
    const last = Math.min(this.pdfPageCount(), first + Math.ceil(element.clientHeight / perItem) + 4);
    for (let page = first; page <= last; page++) {
      if (!this.pdfThumbs()[page] && !this.pdfThumbQueue.includes(page)) this.pdfThumbQueue.push(page);
    }
    this.pumpPdfThumbs();
  }

  private pumpPdfThumbs(): void {
    if (this.pdfThumbBusy) return;
    const page = this.pdfThumbQueue.shift();
    if (!page) return;
    const reader = this.pdfReader();
    if (!reader) return;
    this.pdfThumbBusy = true;
    void reader.renderThumbnail(page - 1, 64)
      .then((url) => this.pdfThumbs.update((current) => ({ ...current, [page]: url })))
      .catch(() => undefined)
      .finally(() => {
        this.pdfThumbBusy = false;
        if (this.pdfThumbQueue.length) setTimeout(() => this.pumpPdfThumbs(), 0);
      });
  }

  download(): void {
    const doc = this.doc();
    const buffer = this.sourceBytes();
    if (!doc || !buffer) return;
    const url = URL.createObjectURL(new Blob([buffer], { type: 'application/octet-stream' }));
    const anchor = document.createElement('a');
    anchor.href = url;
    anchor.download = doc.fileName;
    anchor.click();
    setTimeout(() => URL.revokeObjectURL(url), 1000);
  }

  cellValue(ref: string): string {
    return this.sheet()?.cells.get(ref)?.value ?? '';
  }

  cellRef(row: number, col: number): string {
    return `${numberToColumn(col)}${row}`;
  }

  rowCount(): number[] {
    return Array.from({ length: 20 }, (_, index) => index + 1);
  }

  columnCount(): number[] {
    return Array.from({ length: 8 }, (_, index) => index + 1);
  }

  shapeStyle(shape: PptShape): Record<string, string> {
    const ppt = this.doc()?.ppt;
    if (!ppt || !ppt.width || !ppt.height) return {};
    return {
      left: `${(shape.x / ppt.width) * 100}%`,
      top: `${(shape.y / ppt.height) * 100}%`,
      width: `${Math.max(2, (shape.width / ppt.width) * 100)}%`,
      height: `${Math.max(2, (shape.height / ppt.height) * 100)}%`,
      'font-size': `${Math.max(9, (shape.fontSizePt ?? 18) * 0.75)}px`,
      color: shape.color ?? '#111827',
      'font-weight': shape.bold ? '700' : '400',
    };
  }

  blockClass(block: WordBlock): string {
    if (block.kind !== 'paragraph') return '';
    return block.paragraph.headingLevel ? `op-mv-h${block.paragraph.headingLevel}` : '';
  }

  errorMessageKey(code: string): string {
    const known = new Set([
      'OFFICE_UNSUPPORTED_EXTENSION', 'OFFICE_ENCRYPTED_FILE_UNSUPPORTED', 'OFFICE_MACRO_FILE_UNSUPPORTED',
      'OFFICE_CORRUPT_ARCHIVE', 'OFFICE_ZIP_SLIP', 'OFFICE_ZIP_UNSAFE_PATH', 'OFFICE_ZIP_UNSUPPORTED',
      'OFFICE_ZIP_TOO_LARGE', 'OFFICE_XML_UNSAFE', 'OFFICE_MAGIC_MISMATCH', 'OFFICE_INVALID_MAGIC_BYTES',
      'OFFICE_FILE_TOO_LARGE', 'OFFICE_OLE2_CORRUPT', 'OFFICE_OLE2_TOO_LARGE', 'OFFICE_DOC_CORRUPT',
      'OFFICE_RTF_CORRUPT', 'OFFICE_ODT_CORRUPT', 'OFFICE_WORD_XML_CORRUPT', 'OFFICE_OPEN_FAILED',
    ]);
    return known.has(code) ? `office.error.${code}` : 'office.viewer.openFailed';
  }

  warningMessageKey(code: string): string {
    const known = new Set([
      'OFFICE_LEGACY_FORMAT_READONLY', 'OFFICE_TEMPLATE_OPENED_AS_DOCX', 'OFFICE_DOC_TABLE_HEURISTIC',
      'OFFICE_OLE2_DUPLICATE_ENTRY', 'DUPLICATE_ENTRY', 'OFFICE_VECTOR_IMAGE_UNSUPPORTED',
      'OFFICE_LEGACY_EXPORT_AS_OOXML', 'OFFICE_DOC_PARTIAL_RECOVERY',
    ]);
    return known.has(code) ? `office.warning.${code}` : 'office.warning.generic';
  }

  wordImageUrl(path: string | undefined): string | null {
    if (!path) return null;
    const cached = this.wordMediaUrls.get(path);
    if (cached) return cached;
    const bytes = this.doc()?.word?.packageEntries?.get(path);
    if (!bytes) return null;
    const mime = mediaMimeType(path);
    const payload = mime === 'image/svg+xml' ? sanitizeSvgBytes(bytes) : bytes;
    const url = URL.createObjectURL(new Blob([payload as BlobPart], { type: mime }));
    this.wordMediaUrls.set(path, url);
    return url;
  }

  mathMlHtml(mathMl: string): SafeHtml {
    return this.sanitizer.bypassSecurityTrustHtml(mathMl);
  }

  polyline(points: Array<{ x: number; y: number }>): string {
    return points.map((pt) => `${pt.x},${pt.y}`).join(' ');
  }

  runStyle(run: WordRun): Record<string, string> {
    const highlight: Record<string, string> = {
      yellow: '#fef08a', green: '#bbf7d0', cyan: '#bae6fd', magenta: '#fbcfe8', red: '#fecaca', blue: '#bfdbfe',
    };
    const style: Record<string, string> = {
      'font-weight': run.bold ? '700' : '400',
      'font-style': run.italic ? 'italic' : 'normal',
      'text-decoration': [run.underline ? 'underline' : '', run.strike ? 'line-through' : ''].filter(Boolean).join(' ') || 'none',
      color: run.color && !(this.darkMode() && /^#000000$|^#111827$/i.test(run.color))
        ? run.color
        : (this.darkMode() ? '#e5e7eb' : '#111827'),
      'font-size': run.sizePt ? `${Math.round(run.sizePt * 1.333)}px` : run.vertAlign ? '0.65em' : 'inherit',
      'font-family': run.font ? `'${run.font}', sans-serif` : 'inherit',
      'text-transform': run.caps ? 'uppercase' : 'none',
      'font-variant': run.smallCaps ? 'small-caps' : 'normal',
      'vertical-align': run.vertAlign === 'superscript' ? 'super' : run.vertAlign === 'subscript' ? 'sub' : 'baseline',
      background: run.highlight ? highlight[run.highlight] ?? run.highlight : (run.shading ?? 'transparent'),
    };
    if (run.underline && run.underlineStyle && run.underlineStyle !== 'single') {
      style['text-decoration-style'] = run.underlineStyle;
    }
    return style;
  }

  iconSvg(name: 'plus' | 'minus' | 'download' | 'chevronLeft' | 'chevronRight' | 'search' | 'list' | 'comment' | 'moon' | 'sun' | 'close'): SafeHtml {
    const paths: Record<string, string> = {
      plus: '<path d="M12 5v14M5 12h14"/>',
      minus: '<path d="M5 12h14"/>',
      download: '<path d="M12 4v12m0 0l-4-4m4 4l4-4M5 19h14"/>',
      chevronLeft: '<path d="M15 6l-6 6 6 6"/>',
      chevronRight: '<path d="M9 6l6 6-6 6"/>',
      search: '<circle cx="11" cy="11" r="7"/><path d="m21 21-4.3-4.3"/>',
      list: '<path d="M8 6h13M8 12h13M8 18h13M3 6h.01M3 12h.01M3 18h.01"/>',
      comment: '<path d="M21 15a2 2 0 0 1-2 2H7l-4 4V5a2 2 0 0 1 2-2h14a2 2 0 0 1 2 2z"/>',
      moon: '<path d="M21 12.79A9 9 0 1 1 11.21 3 7 7 0 0 0 21 12.79z"/>',
      sun: '<circle cx="12" cy="12" r="4"/><path d="M12 2v2M12 20v2M4.93 4.93l1.41 1.41M17.66 17.66l1.41 1.41M2 12h2M20 12h2M4.93 19.07l1.41-1.41M17.66 6.34l1.41-1.41"/>',
      close: '<path d="M18 6 6 18M6 6l12 12"/>',
    };
    return this.sanitizer.bypassSecurityTrustHtml(
      `<svg viewBox="0 0 24 24" width="16" height="16" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true">${paths[name]}</svg>`,
    );
  }

  paragraphStyle(p: WordParagraph): Record<string, string> {
    const style: Record<string, string> = {};
    if (p.align) style['text-align'] = p.align;
    if (p.indent) style['padding-left'] = `${Math.min(48, Math.round(p.indent / 15))}px`;
    if (p.indentRight) style['padding-right'] = `${Math.min(32, Math.round(p.indentRight / 15))}px`;
    if (p.firstLineIndent) style['text-indent'] = `${Math.min(32, Math.round(p.firstLineIndent / 15))}px`;
    if (p.fontSizePt) style['font-size'] = `${Math.round(p.fontSizePt * 1.333)}px`;
    if (p.fontFamily) style['font-family'] = p.fontFamily;
    if (p.lineSpacing) style['line-height'] = String(p.lineSpacing);
    if (p.spaceBeforePx !== undefined) style['margin-top'] = `${p.spaceBeforePx}px`;
    if (p.spaceAfterPx !== undefined) style['margin-bottom'] = `${p.spaceAfterPx}px`;
    if (p.rtl) style['direction'] = 'rtl';
    if (p.shading) style['background'] = p.shading;
    if (p.borderSides?.top) style['border-top'] = p.borderSides.top;
    if (p.borderSides?.bottom) style['border-bottom'] = p.borderSides.bottom;
    if (p.borderSides?.left) style['border-left'] = p.borderSides.left;
    if (p.borderSides?.right) style['border-right'] = p.borderSides.right;
    if (p.borderSides) style['padding'] = '4px 6px';
    return style;
  }

  cellCovered(spans: (WordCellSpan | undefined)[][] | undefined, rowIndex: number, cellIndex: number): boolean {
    return tableCellLayout(spans, rowIndex, cellIndex).covered;
  }

  cellColSpan(spans: (WordCellSpan | undefined)[][] | undefined, rowIndex: number, cellIndex: number): number | null {
    const span = tableCellLayout(spans, rowIndex, cellIndex).colSpan;
    return span > 1 ? span : null;
  }

  cellRowSpan(spans: (WordCellSpan | undefined)[][] | undefined, rowIndex: number, cellIndex: number): number | null {
    const span = tableCellLayout(spans, rowIndex, cellIndex).rowSpan;
    return span > 1 ? span : null;
  }

  cellStyle(cell: WordCellStyle | undefined): Record<string, string> | null {
    if (!cell) return null;
    const style: Record<string, string> = {};
    if (cell.fill) style['background-color'] = cell.fill;
    if (cell.valign) style['vertical-align'] = cell.valign === 'center' ? 'middle' : cell.valign;
    if (cell.borderColor) style['border-color'] = cell.borderColor;
    if (cell.hasExplicitBorders) {
      if (cell.borderTop === false) style['border-top-style'] = 'none';
      if (cell.borderBottom === false) style['border-bottom-style'] = 'none';
      if (cell.borderLeft === false) style['border-left-style'] = 'none';
      if (cell.borderRight === false) style['border-right-style'] = 'none';
    }
    return Object.keys(style).length ? style : null;
  }

  tableCellStyle(
    cell: WordCellStyle | undefined,
    tableBorders: WordTableBorders | undefined,
    rowIndex: number,
    colIndex: number,
    rowCount: number,
    colCount: number,
    borderless?: boolean,
  ): Record<string, string> | null {
    const style = { ...(this.cellStyle(cell) ?? {}) };
    if (borderless) {
      style['border-style'] = 'none';
      return style;
    }
    if (tableBorders && !cell?.hasExplicitBorders) {
      const top = rowIndex === 0 ? (tableBorders.top ?? tableBorders.insideH) : tableBorders.insideH;
      const bottom = rowIndex === rowCount - 1 ? (tableBorders.bottom ?? tableBorders.insideH) : tableBorders.insideH;
      const left = colIndex === 0 ? (tableBorders.left ?? tableBorders.insideV) : tableBorders.insideV;
      const right = colIndex === colCount - 1 ? (tableBorders.right ?? tableBorders.insideV) : tableBorders.insideV;
      if (top) style['border-top'] = top === 'none' ? '0 none transparent' : top;
      if (bottom) style['border-bottom'] = bottom === 'none' ? '0 none transparent' : bottom;
      if (left) style['border-left'] = left === 'none' ? '0 none transparent' : left;
      if (right) style['border-right'] = right === 'none' ? '0 none transparent' : right;
    }
    return Object.keys(style).length ? style : null;
  }

  nestedIn(nested: WordNestedTable[] | undefined, row: number, cell: number): WordNestedTable[] {
    return (nested ?? []).filter((entry) => entry.row === row && entry.cell === cell);
  }

  private applyBuffer(parsed: OfficeDocument, buffer: ArrayBuffer, fileName: string): void {
    this.revokePdf();
    this.revokeMedia();
    parsed.fileName = fileName;
    this.doc.set(parsed);
    this.sourceBytes.set(buffer);
    this.sheetIndex.set(0);
    this.slideIndex.set(0);
    this.zoom.set(100);
    if (parsed.app === 'pdf') {
      this.pdfReader.set(null);
      this.pdfRuns.set([]);
      this.pdfThumbs.set({});
      this.pdfTextPages.set([]);
      this.pdfIndexStarted = false;
      this.pdfIndexing.set(false);
      this.pdfRenderError.set(null);
      this.pdfPage.set(1);
      this.pdfUrl.set(null);
      void ClientPdfReader.open(buffer)
        .then((reader) => {
          this.pdfReader.set(reader);
          this.schedulePdfRender();
          // Index text only when the user opens Find, so a 500-page PDF opens
          // without a blocking extraction pass.
        })
        .catch((failure: unknown) => {
          const code = failure && typeof failure === 'object' && 'code' in failure
            ? String((failure as { code: unknown }).code)
            : 'OFFICE_PDF_RENDER_FAILED';
          this.pdfRenderError.set(code);
        });
    }
    if (this.pendingViewParams) {
      const params = this.pendingViewParams;
      this.pendingViewParams = null;
      this.applyViewParams(params);
    }
  }

  private describeError(failure: unknown): string {
    if (failure && typeof failure === 'object' && 'code' in failure) return String((failure as { code: unknown }).code);
    return failure instanceof Error ? failure.message : 'OFFICE_OPEN_FAILED';
  }

  private describeErpError(failure: unknown): string {
    if (failure && typeof failure === 'object' && 'status' in failure) {
      const status = Number((failure as { status: unknown }).status);
      if (status === 401 || status === 403) return 'OFFICE_ERP_UNAUTHORIZED';
      if (status === 404) return 'OFFICE_ERP_NOT_FOUND';
    }
    return 'OFFICE_ERP_LOAD_FAILED';
  }

  private revokePdf(): void {
    if (this.pdfObjectUrl) {
      URL.revokeObjectURL(this.pdfObjectUrl);
      this.pdfObjectUrl = null;
    }
    this.pdfBase.set(null);
    this.pdfUrl.set(null);
    this.pdfReader.set(null);
    this.pdfRuns.set([]);
    this.pdfIndexStarted = false;
    this.pdfIndexing.set(false);
    this.pdfThumbs.set({});
    this.pdfTextPages.set([]);
    this.pdfRenderError.set(null);
    this.pdfThumbQueue = [];
    this.pdfThumbBusy = false;
  }

  private revokeMedia(): void {
    this.wordMediaUrls.forEach((url) => URL.revokeObjectURL(url));
    this.wordMediaUrls.clear();
  }
}

