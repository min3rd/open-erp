import {
  ChangeDetectionStrategy,
  Component,
  ElementRef,
  HostListener,
  Input,
  Output,
  EventEmitter,
  type OnDestroy,
  ViewChild,
  signal,
} from '@angular/core';
import {
  boxesIntersect,
  computeRotationDeg,
  normalizeBox,
  resizeBoxByHandle,
  toStagePoint,
  type PptRectBox,
  type PptResizeHandle,
} from '../../core/office/ppt-geometry';
import { computeMorphPairs, transitionCss, animationCss, type PptMorphPair } from '../../core/office/ppt-effects';
import { mediaMimeType } from '../../core/office/pptx';
import type { PptDocument, PptInkStroke, PptShape, PptSlide } from '../../core/office/types';

export type PptViewMode = 'normal' | 'sorter' | 'master';
export type PptInkTool = 'none' | 'pen' | 'highlighter' | 'eraser';

export interface PptShapeGeomEvent {
  shapeId: string;
  x: number;
  y: number;
  width: number;
  height: number;
  rotation?: number;
}

export interface PptShapeTextEvent {
  shapeId: string;
  text: string;
}

export interface PptTableCellEvent {
  shapeId: string;
  row: number;
  col: number;
  value: string;
}

export interface PptSlideActionEvent {
  action: 'add' | 'duplicate' | 'delete' | 'toggleHide';
  index: number;
}

export interface PptShapeActionEvent {
  action: 'duplicate' | 'delete' | 'front' | 'back' | 'forward' | 'backward' | 'group' | 'ungroup';
  shapeIds: string[];
}

export interface PptInkEvent {
  type: 'add' | 'erase';
  stroke?: PptInkStroke;
  x?: number;
  y?: number;
}

export const PPT_HANDLE_DEFS: ReadonlyArray<{ id: PptResizeHandle; fx: number; fy: number; cursor: string }> = [
  { id: 'nw', fx: 0, fy: 0, cursor: 'nwse-resize' },
  { id: 'n', fx: 0.5, fy: 0, cursor: 'ns-resize' },
  { id: 'ne', fx: 1, fy: 0, cursor: 'nesw-resize' },
  { id: 'e', fx: 1, fy: 0.5, cursor: 'ew-resize' },
  { id: 'se', fx: 1, fy: 1, cursor: 'nwse-resize' },
  { id: 's', fx: 0.5, fy: 1, cursor: 'ns-resize' },
  { id: 'sw', fx: 0, fy: 1, cursor: 'nesw-resize' },
  { id: 'w', fx: 0, fy: 0.5, cursor: 'ew-resize' },
];

type DragMode =
  | { kind: 'move'; startPt: { x: number; y: number }; origins: Array<{ id: string; box: PptRectBox }> }
  | { kind: 'resize'; handle: PptResizeHandle; startPt: { x: number; y: number }; origin: PptRectBox; shapeId: string }
  | { kind: 'rotate'; shapeId: string; center: { x: number; y: number } }
  | { kind: 'marquee'; startPt: { x: number; y: number } }
  | { kind: 'pane'; startX: number; startWidth: number }
  | { kind: 'ink'; points: Array<{ x: number; y: number }> };

@Component({
  selector: 'op-ppt-stage',
  standalone: true,
  templateUrl: './ppt-stage.component.html',
  styleUrl: './ppt-stage.component.css',
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class PptStageComponent implements OnDestroy {
  @Input({ required: true }) ppt!: PptDocument;
  @Input() tick = 0;
  @Input() selectedSlide = 0;
  @Input() selectedShapeIds: string[] = [];
  @Input() zoom = 100;
  @Input() paneWidth = 256;
  @Input() notesOpen = false;
  @Input() notesDraft = '';
  @Input() viewMode: PptViewMode = 'normal';
  @Input() inkTool: PptInkTool = 'none';
  @Input() inkColor = '#dc2626';
  @Input() inkWidth = 3;
  @Input() showRuler = false;
  @Input() presenting = false;
  @Input() previewActive = false;
  @Input() presentStep = 0;
  @Input() readOnly = false;
  @Input() tr: (key: string) => string = (k) => k;

  @Output() slideSelect = new EventEmitter<number>();
  @Output() slideReorder = new EventEmitter<{ from: number; to: number }>();
  @Output() slideAction = new EventEmitter<PptSlideActionEvent>();
  @Output() paneWidthChange = new EventEmitter<number>();
  @Output() notesToggle = new EventEmitter<void>();
  @Output() notesChange = new EventEmitter<string>();
  @Output() viewModeChange = new EventEmitter<PptViewMode>();
  @Output() selectionChange = new EventEmitter<string[]>();
  @Output() shapeGeomChange = new EventEmitter<PptShapeGeomEvent>();
  @Output() shapeGeomCommit = new EventEmitter<void>();
  @Output() shapeTextCommit = new EventEmitter<PptShapeTextEvent>();
  @Output() tableCellCommit = new EventEmitter<PptTableCellEvent>();
  @Output() shapeAction = new EventEmitter<PptShapeActionEvent>();
  @Output() inkEvent = new EventEmitter<PptInkEvent>();
  @Output() presentAdvance = new EventEmitter<1 | -1>();
  @Output() presentExit = new EventEmitter<void>();

  @ViewChild('stageEl') stageEl?: ElementRef<HTMLDivElement>;
  @ViewChild('canvasWrap') canvasWrap?: ElementRef<HTMLDivElement>;

  readonly handles = PPT_HANDLE_DEFS;
  readonly editingShapeId = signal<string | null>(null);
  readonly marqueeBox = signal<PptRectBox | null>(null);
  readonly dragSlideIndex = signal<number | null>(null);
  readonly dropSlideIndex = signal<number | null>(null);
  readonly thumbMenu = signal<{ x: number; y: number; index: number } | null>(null);
  readonly shapeMenu = signal<{ x: number; y: number; shapeId: string } | null>(null);
  readonly liveInkPoints = signal<Array<{ x: number; y: number }>>([]);
  readonly cursorHidden = signal(false);
  readonly morphPairs = signal<PptMorphPair[]>([]);
  readonly viewportWidth = signal(typeof window !== 'undefined' ? window.innerWidth : 1280);

  private drag: DragMode | null = null;
  private dragMoved = false;
  private cursorTimer: ReturnType<typeof setTimeout> | null = null;
  private mediaUrlCache = new Map<string, string>();
  private lastSlideForMorph = -1;

  @HostListener('window:resize')
  onWindowResize(): void {
    if (typeof window !== 'undefined') this.viewportWidth.set(window.innerWidth);
  }

  get slideWidth(): number {
    return this.ppt?.width || 1280;
  }

  get slideHeight(): number {
    return this.ppt?.height || 720;
  }

  get currentSlide(): PptSlide | null {
    return this.ppt?.slides[this.selectedSlide] ?? null;
  }

  get visibleSlideShapes(): PptShape[] {
    return (this.currentSlide?.shapes ?? []).filter((s) => !s.hidden);
  }

  get stageDisplayWidth(): number {
    const vw = this.viewportWidth();
    const maxW = vw < 768 ? Math.max(240, vw - 40) : 960;
    const base = Math.min(maxW, Math.max(240, this.slideWidth * 0.72));
    return Math.round((base * Math.max(50, Math.min(200, this.zoom))) / 100);
  }

  get stageDisplayHeight(): number {
    return Math.round(this.stageDisplayWidth * (this.slideHeight / this.slideWidth));
  }

  get primarySelectedShape(): PptShape | null {
    if (!this.selectedShapeIds.length) return null;
    return this.currentSlide?.shapes.find((s) => s.id === this.selectedShapeIds[0]) ?? null;
  }

  get selectionBounds(): PptRectBox | null {
    const shapes = (this.currentSlide?.shapes ?? []).filter((s) => this.selectedShapeIds.includes(s.id));
    if (!shapes.length) return null;
    if (shapes.length === 1) {
      const s = shapes[0];
      return { x: s.x, y: s.y, width: s.width, height: s.height };
    }
    const minX = Math.min(...shapes.map((s) => s.x));
    const minY = Math.min(...shapes.map((s) => s.y));
    const maxX = Math.max(...shapes.map((s) => s.x + s.width));
    const maxY = Math.max(...shapes.map((s) => s.y + s.height));
    return { x: minX, y: minY, width: maxX - minX, height: maxY - minY };
  }

  get activeTransitionClass(): string {
    if (!this.presenting && !this.previewActive) return '';
    const t = this.currentSlide?.transition;
    return t ? transitionCss(t.type) : '';
  }

  get activeTransitionDuration(): string {
    return `${this.currentSlide?.transition?.durationMs ?? 500}ms`;
  }

  get currentSlideBackground(): string {
    const slide = this.currentSlide;
    if (!slide) return '#ffffff';
    if (slide.backgroundGradient) return slide.backgroundGradient;
    return slide.background ?? this.ppt?.theme?.background ?? '#ffffff';
  }

  get headerFooterActive(): boolean {
    const slide = this.currentSlide;
    const hf = slide?.headerFooter ?? this.ppt?.headerFooter;
    if (!hf) return false;
    if (hf.hideOnTitle && this.selectedSlide === 0) return false;
    return Boolean(hf.showDate || hf.showFooter || hf.showSlideNumber);
  }

  get activeHeaderFooter() {
    return this.currentSlide?.headerFooter ?? this.ppt?.headerFooter ?? null;
  }

  slideBg(slide: PptSlide): string {
    if (slide.backgroundGradient) return slide.backgroundGradient;
    return slide.background ?? this.ppt?.theme?.background ?? '#ffffff';
  }

  label(key: string, fallback: string): string {
    const res = this.tr(key);
    return !res || res === key ? fallback : res;
  }

  mediaUrl(path: string | undefined): string | null {
    if (!path) return null;
    const cached = this.mediaUrlCache.get(path);
    if (cached) return cached;
    const bytes = this.ppt?.packageEntries?.get(path);
    if (!bytes) return null;
    const url = URL.createObjectURL(new Blob([bytes as BlobPart], { type: mediaMimeType(path) }));
    this.mediaUrlCache.set(path, url);
    return url;
  }

  shapeBoxStyle(shape: PptShape, parent?: PptShape): Record<string, string> {
    const pw = parent ? Math.max(1, parent.width) : this.slideWidth;
    const ph = parent ? Math.max(1, parent.height) : this.slideHeight;
    const style: Record<string, string> = {
      left: `${(shape.x / pw) * 100}%`,
      top: `${(shape.y / ph) * 100}%`,
      width: `${(Math.max(4, shape.width) / pw) * 100}%`,
      height: `${(Math.max(4, shape.height) / ph) * 100}%`,
    };
    if (shape.rotation) style['transform'] = `rotate(${shape.rotation}deg)`;
    if (shape.opacity !== undefined) style['opacity'] = String(shape.opacity);
    if (shape.zIndex !== undefined) style['z-index'] = String(shape.zIndex + 1);
    if (shape.kind === 'text' || shape.kind === 'shape') {
      if (shape.fill) style['background'] = shape.fill;
      if (shape.stroke && (shape.strokeWidth ?? 0) > 0) {
        style['border'] = `${shape.strokeWidth}px solid ${shape.stroke}`;
      }
      if (shape.shapeType === 'roundRect') style['border-radius'] = '12px';
      if (shape.shapeType === 'ellipse') style['border-radius'] = '50%';
      if (shape.shapeType === 'triangle') style['clip-path'] = 'polygon(50% 0%, 100% 100%, 0% 100%)';
      if (shape.shapeType === 'diamond') style['clip-path'] = 'polygon(50% 0%, 100% 50%, 50% 100%, 0% 50%)';
      if (shape.shapeType === 'arrowRight') {
        style['clip-path'] = 'polygon(0% 25%, 65% 25%, 65% 0%, 100% 50%, 65% 100%, 65% 75%, 0% 75%)';
      }
      if (shape.color) style['color'] = shape.color;
      if (shape.fontFamily) style['font-family'] = shape.fontFamily;
      if (shape.fontSizePt) {
        const scale = this.presenting ? 1 : this.stageDisplayWidth / this.slideWidth;
        style['font-size'] = `${Math.max(8, ((shape.fontSizePt * 96) / 72) * scale)}px`;
      }
      if (shape.bold) style['font-weight'] = '700';
      if (shape.italic) style['font-style'] = 'italic';
      if (shape.underline) style['text-decoration'] = 'underline';
      if (shape.align) style['text-align'] = shape.align;
    }
    if (this.presenting && this.currentSlide?.transition?.type === 'morph') {
      if (this.lastSlideForMorph !== this.selectedSlide) {
        this.lastSlideForMorph = this.selectedSlide;
        const prev = this.ppt.slides[Math.max(0, this.selectedSlide - 1)];
        this.morphPairs.set(computeMorphPairs(prev, this.currentSlide ?? undefined));
      }
      const pair = this.morphPairs().find((p) => p.shapeId === shape.id);
      if (pair) {
        style['transition'] = `all ${this.currentSlide.transition.durationMs}ms ease`;
      }
    }
    return style;
  }

  shapeAnimationClass(shapeId: string): string {
    if (!this.presenting && !this.previewActive) return '';
    const anims = this.currentSlide?.animations ?? [];
    const idx = anims.findIndex((a) => a.targetId === shapeId);
    if (idx < 0) return '';
    if (this.presenting && anims[idx].trigger === 'click' && idx >= this.presentStep) {
      return 'op-ppt-anim-hidden';
    }
    return animationCss(anims[idx].effect);
  }

  inkPathD(points: Array<{ x: number; y: number }>): string {
    if (!points.length) return '';
    return points.map((p, i) => `${i === 0 ? 'M' : 'L'}${p.x.toFixed(1)},${p.y.toFixed(1)}`).join(' ');
  }

  // --- Thumbnail pane resize & drag-reorder ---

  onPaneResizeStart(event: PointerEvent): void {
    event.preventDefault();
    this.drag = { kind: 'pane', startX: event.clientX, startWidth: this.paneWidth || 256 };
    (event.target as HTMLElement)?.setPointerCapture?.(event.pointerId);
  }

  onPaneResizeDoubleClick(): void {
    this.paneWidthChange.emit(this.paneWidth > 0 ? 0 : 256);
  }

  toggleThumbsPane(): void {
    this.paneWidthChange.emit(this.paneWidth > 0 ? 0 : 256);
  }

  thumbFontSize(shape: PptShape, sorter = false): number {
    const pt = shape.fontSizePt ?? 16;
    const scale = sorter ? 0.2 : 0.17;
    return Math.max(4.5, Math.min(14, Number((pt * scale).toFixed(1))));
  }

  onThumbDragStart(event: DragEvent, index: number): void {
    if (this.readOnly) return;
    this.dragSlideIndex.set(index);
    event.dataTransfer?.setData('text/plain', String(index));
    if (event.dataTransfer) event.dataTransfer.effectAllowed = 'move';
  }

  onThumbDragOver(event: DragEvent, index: number): void {
    if (this.readOnly) return;
    event.preventDefault();
    this.dropSlideIndex.set(index);
  }

  onThumbDrop(event: DragEvent, targetIndex: number): void {
    event.preventDefault();
    const from = this.dragSlideIndex();
    this.dragSlideIndex.set(null);
    this.dropSlideIndex.set(null);
    if (from !== null && from !== targetIndex) {
      this.slideReorder.emit({ from, to: targetIndex });
    }
  }

  onThumbDragEnd(): void {
    this.dragSlideIndex.set(null);
    this.dropSlideIndex.set(null);
  }

  onThumbContextMenu(event: MouseEvent, index: number): void {
    event.preventDefault();
    this.shapeMenu.set(null);
    const x = Math.max(8, Math.min(window.innerWidth - 180, Math.round(event.clientX)));
    const y = Math.max(8, Math.min(window.innerHeight - 160, Math.round(event.clientY)));
    this.thumbMenu.set({ x, y, index });
    this.clampCtxMenu(event.clientX, event.clientY, (cx, cy) => {
      const cur = this.thumbMenu();
      if (cur?.index === index) this.thumbMenu.set({ ...cur, x: cx, y: cy });
    }, () => this.thumbMenu());
  }

  private clampCtxMenu(
    clientX: number,
    clientY: number,
    apply: (x: number, y: number) => void,
    getCur: () => { x: number; y: number } | null,
  ): void {
    requestAnimationFrame(() => {
      const el = document.querySelector<HTMLElement>('.op-ppt-ctx');
      const cur = getCur();
      if (!el || !cur) return;
      const prevLeft = el.style.left;
      const prevTop = el.style.top;
      el.style.left = '0px';
      el.style.top = '0px';
      const originRect = el.getBoundingClientRect();
      el.style.left = prevLeft;
      el.style.top = prevTop;
      const offsetX = Math.round(originRect.left);
      const offsetY = Math.round(originRect.top);
      const vx = Math.round(Math.max(8, Math.min(clientX, window.innerWidth - originRect.width - 8)));
      const vy = Math.round(Math.max(8, Math.min(clientY, window.innerHeight - originRect.height - 8)));
      apply(vx - offsetX, vy - offsetY);
    });
  }

  runThumbMenu(action: PptSlideActionEvent['action']): void {
    const menu = this.thumbMenu();
    this.thumbMenu.set(null);
    if (!menu) return;
    this.slideAction.emit({ action, index: menu.index });
  }

  // --- Stage pointer interactions (single canonical toStagePoint) ---

  private stagePoint(clientX: number, clientY: number): { x: number; y: number } {
    const el = this.stageEl?.nativeElement;
    if (!el) return { x: 0, y: 0 };
    const rect = el.getBoundingClientRect();
    return toStagePoint(clientX, clientY, rect, this.slideWidth, this.slideHeight);
  }

  onStagePointerDown(event: PointerEvent): void {
    if (this.presenting) return;
    this.thumbMenu.set(null);
    this.shapeMenu.set(null);
    if (event.button !== 0) return;
    const target = event.target as HTMLElement;
    if (target.isContentEditable && this.editingShapeId()) return;

    const pt = this.stagePoint(event.clientX, event.clientY);

    if (this.inkTool !== 'none' && !this.readOnly) {
      event.preventDefault();
      if (this.inkTool === 'eraser') {
        this.inkEvent.emit({ type: 'erase', x: pt.x, y: pt.y });
        return;
      }
      this.drag = { kind: 'ink', points: [pt] };
      this.liveInkPoints.set([pt]);
      this.stageEl?.nativeElement?.setPointerCapture?.(event.pointerId);
      return;
    }

    // Clicked on empty stage background -> deselect & begin marquee selection
    if (!target.closest('.op-ppt-shape-node') && !target.closest('.op-ppt-handle')) {
      this.editingShapeId.set(null);
      if (!event.shiftKey) this.selectionChange.emit([]);
      this.drag = { kind: 'marquee', startPt: pt };
      this.marqueeBox.set({ x: pt.x, y: pt.y, width: 0, height: 0 });
      this.stageEl?.nativeElement?.setPointerCapture?.(event.pointerId);
    }
  }

  onShapePointerDown(event: PointerEvent, shape: PptShape): void {
    if (this.presenting || this.inkTool !== 'none') return;
    this.thumbMenu.set(null);
    this.shapeMenu.set(null);
    if (event.button !== 0) return;
    if (this.editingShapeId() === shape.id) return;
    event.stopPropagation();

    let nextSelection: string[];
    if (event.shiftKey) {
      nextSelection = this.selectedShapeIds.includes(shape.id)
        ? this.selectedShapeIds.filter((id) => id !== shape.id)
        : [...this.selectedShapeIds, shape.id];
    } else if (this.selectedShapeIds.includes(shape.id)) {
      nextSelection = [...this.selectedShapeIds];
    } else {
      nextSelection = [shape.id];
    }
    this.selectionChange.emit(nextSelection);

    if (this.readOnly) return;
    const pt = this.stagePoint(event.clientX, event.clientY);
    const origins = (this.currentSlide?.shapes ?? [])
      .filter((s) => nextSelection.includes(s.id))
      .map((s) => ({ id: s.id, box: { x: s.x, y: s.y, width: s.width, height: s.height } }));
    this.dragMoved = false;
    this.drag = { kind: 'move', startPt: pt, origins };
    this.stageEl?.nativeElement?.setPointerCapture?.(event.pointerId);
  }

  onHandlePointerDown(event: PointerEvent, handle: PptResizeHandle): void {
    if (this.readOnly || this.presenting) return;
    event.stopPropagation();
    event.preventDefault();
    const shape = this.primarySelectedShape;
    if (!shape) return;
    this.dragMoved = false;
    this.drag = {
      kind: 'resize',
      handle,
      startPt: this.stagePoint(event.clientX, event.clientY),
      origin: { x: shape.x, y: shape.y, width: shape.width, height: shape.height },
      shapeId: shape.id,
    };
    this.stageEl?.nativeElement?.setPointerCapture?.(event.pointerId);
  }

  onRotatePointerDown(event: PointerEvent): void {
    if (this.readOnly || this.presenting) return;
    event.stopPropagation();
    event.preventDefault();
    const shape = this.primarySelectedShape;
    if (!shape) return;
    this.dragMoved = false;
    this.drag = {
      kind: 'rotate',
      shapeId: shape.id,
      center: { x: shape.x + shape.width / 2, y: shape.y + shape.height / 2 },
    };
    this.stageEl?.nativeElement?.setPointerCapture?.(event.pointerId);
  }

  @HostListener('window:pointermove', ['$event'])
  onWindowPointerMove(event: PointerEvent): void {
    if (!this.drag) return;
    if (this.drag.kind === 'pane') {
      const next = Math.max(176, Math.min(336, this.drag.startWidth + (event.clientX - this.drag.startX)));
      this.paneWidthChange.emit(Math.round(next));
      return;
    }
    const pt = this.stagePoint(event.clientX, event.clientY);
    if (this.drag.kind === 'ink') {
      this.drag.points.push(pt);
      this.liveInkPoints.set([...this.drag.points]);
      return;
    }
    if (this.drag.kind === 'marquee') {
      this.marqueeBox.set(normalizeBox(this.drag.startPt, pt));
      return;
    }
    if (this.drag.kind === 'move') {
      const dx = pt.x - this.drag.startPt.x;
      const dy = pt.y - this.drag.startPt.y;
      if (Math.abs(dx) > 1 || Math.abs(dy) > 1) this.dragMoved = true;
      for (const item of this.drag.origins) {
        this.shapeGeomChange.emit({
          shapeId: item.id,
          x: Math.round(item.box.x + dx),
          y: Math.round(item.box.y + dy),
          width: item.box.width,
          height: item.box.height,
        });
      }
      return;
    }
    if (this.drag.kind === 'resize') {
      const dx = pt.x - this.drag.startPt.x;
      const dy = pt.y - this.drag.startPt.y;
      this.dragMoved = true;
      const next = resizeBoxByHandle(this.drag.origin, this.drag.handle, dx, dy, event.shiftKey);
      this.shapeGeomChange.emit({ shapeId: this.drag.shapeId, ...next });
      return;
    }
    if (this.drag.kind === 'rotate') {
      this.dragMoved = true;
      const rotateId = this.drag.shapeId;
      const rotateCenter = this.drag.center;
      const shape = this.currentSlide?.shapes.find((s) => s.id === rotateId);
      if (!shape) return;
      const rotation = computeRotationDeg(rotateCenter, pt, event.shiftKey);
      this.shapeGeomChange.emit({
        shapeId: shape.id,
        x: shape.x,
        y: shape.y,
        width: shape.width,
        height: shape.height,
        rotation,
      });
    }
  }

  @HostListener('window:pointerup')
  onWindowPointerUp(): void {
    const active = this.drag;
    if (!active) return;
    this.drag = null;

    if (active.kind === 'ink') {
      const pts = active.points;
      this.liveInkPoints.set([]);
      if (pts.length >= 2) {
        this.inkEvent.emit({
          type: 'add',
          stroke: {
            id: `ink-${Date.now()}-${Math.floor(Math.random() * 1000)}`,
            tool: this.inkTool === 'highlighter' ? 'highlighter' : 'pen',
            color: this.inkColor,
            width: this.inkWidth,
            points: pts,
          },
        });
      }
      return;
    }
    if (active.kind === 'marquee') {
      const box = this.marqueeBox();
      this.marqueeBox.set(null);
      if (box && (box.width > 6 || box.height > 6)) {
        const hits = (this.currentSlide?.shapes ?? [])
          .filter((s) => !s.hidden && boxesIntersect(box, { x: s.x, y: s.y, width: s.width, height: s.height }))
          .map((s) => s.id);
        this.selectionChange.emit(hits);
      }
      return;
    }
    if ((active.kind === 'move' || active.kind === 'resize' || active.kind === 'rotate') && this.dragMoved) {
      this.shapeGeomCommit.emit();
    }
  }

  onShapeDoubleClick(event: MouseEvent, shape: PptShape): void {
    if (this.readOnly || this.presenting) return;
    if ((shape.kind ?? 'text') !== 'text' && shape.kind !== 'shape') return;
    event.stopPropagation();
    this.editingShapeId.set(shape.id);
    setTimeout(() => {
      const el = this.stageEl?.nativeElement?.querySelector(`[data-shape-id="${shape.id}"] .op-ppt-shape-text`) as HTMLElement | null;
      el?.focus();
    });
  }

  onShapeTextBlur(shape: PptShape, event: FocusEvent): void {
    const text = (event.target as HTMLElement).innerText ?? '';
    this.editingShapeId.set(null);
    if (text !== shape.text) {
      this.shapeTextCommit.emit({ shapeId: shape.id, text });
    }
  }

  onShapeTextKeydown(event: KeyboardEvent): void {
    if (event.key === 'Escape') {
      event.preventDefault();
      event.stopPropagation();
      (event.target as HTMLElement).blur();
    }
  }

  onTableCellBlur(shape: PptShape, row: number, col: number, event: FocusEvent): void {
    const val = (event.target as HTMLElement).innerText.trim();
    if (shape.tableRows?.[row]?.[col] !== val) {
      this.tableCellCommit.emit({ shapeId: shape.id, row, col, value: val });
    }
  }

  onShapeContextMenu(event: MouseEvent, shape: PptShape): void {
    if (this.presenting) return;
    event.preventDefault();
    event.stopPropagation();
    this.thumbMenu.set(null);
    if (!this.selectedShapeIds.includes(shape.id)) {
      this.selectionChange.emit([shape.id]);
    }
    const x = Math.max(8, Math.min(window.innerWidth - 190, Math.round(event.clientX)));
    const y = Math.max(8, Math.min(window.innerHeight - 230, Math.round(event.clientY)));
    this.shapeMenu.set({ x, y, shapeId: shape.id });
    this.clampCtxMenu(event.clientX, event.clientY, (cx, cy) => {
      const cur = this.shapeMenu();
      if (cur?.shapeId === shape.id) this.shapeMenu.set({ ...cur, x: cx, y: cy });
    }, () => this.shapeMenu());
  }

  runShapeMenu(action: PptShapeActionEvent['action']): void {
    const menu = this.shapeMenu();
    this.shapeMenu.set(null);
    if (!menu) return;
    this.shapeAction.emit({ action, shapeIds: [...this.selectedShapeIds] });
  }

  onPresentMouseMove(): void {
    this.cursorHidden.set(false);
    if (this.cursorTimer) clearTimeout(this.cursorTimer);
    this.cursorTimer = setTimeout(() => this.cursorHidden.set(true), 2000);
  }

  onPresentClick(event: MouseEvent): void {
    const target = event.target as HTMLElement;
    if (target.closest('.op-ppt-present-hud') || target.closest('video') || target.closest('audio')) return;
    this.presentAdvance.emit(1);
  }

  closeMenus(): void {
    this.thumbMenu.set(null);
    this.shapeMenu.set(null);
  }

  chartBars(shape: PptShape): Array<{ x: number; y: number; w: number; h: number; color: string; label: string }> {
    const data = shape.chartData;
    if (!data?.series?.length) return [];
    const maxVal = Math.max(1, ...data.series.flatMap((s) => s.values), 0);
    const catCount = Math.max(1, data.categories.length);
    const serCount = Math.max(1, data.series.length);
    const groupW = 100 / catCount;
    const barW = (groupW * 0.72) / serCount;
    const out: Array<{ x: number; y: number; w: number; h: number; color: string; label: string }> = [];
    data.series.forEach((s, sIdx) => {
      data.categories.forEach((cat, cIdx) => {
        const val = Math.max(0, s.values[cIdx] ?? 0);
        const h = (val / maxVal) * 76;
        out.push({
          x: cIdx * groupW + groupW * 0.14 + sIdx * barW,
          y: 86 - h,
          w: Math.max(1, barW - 0.8),
          h,
          color: s.color || '#2563eb',
          label: `${cat}: ${val}`,
        });
      });
    });
    return out;
  }

  ngOnDestroy(): void {
    this.mediaUrlCache.forEach((u) => URL.revokeObjectURL(u));
    this.mediaUrlCache.clear();
    if (this.cursorTimer) clearTimeout(this.cursorTimer);
  }
}
