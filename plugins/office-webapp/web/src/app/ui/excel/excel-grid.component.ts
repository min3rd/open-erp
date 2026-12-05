import {
  AfterViewInit,
  ChangeDetectionStrategy,
  Component,
  ElementRef,
  EventEmitter,
  Input,
  OnChanges,
  OnDestroy,
  Output,
  SimpleChanges,
  ViewChild,
  signal,
} from '@angular/core';
import type { CellStyle, ExcelCell, ExcelHyperlink, ExcelSheet } from '../../core/office/types';
import { parseCellRef, numberToColumn } from '../../core/office/xlsx';
import { cellDisplayValue, isDateOrTimeFormat, styleOfCell } from '../../core/office/excel-format';
import { parseConditionalRules, styleFor, type ConditionalRule, type ConditionalStyle, type IconSetName } from '../../core/office/conditional';
import { extractFormulaReferences, toggleRefAbsoluteAtCursor } from '../../core/office/formula';
import { rangeBounds } from '../../core/office/excel-data-tools';
import type { ExcelSparkline } from '../../core/office/excel-objects';

export interface ExcelGridEdit {
  ref: string;
  value: string;
  move: 'down' | 'right' | 'up' | 'left' | 'none';
  fillSelection?: boolean;
}

export interface ExcelGridResize {
  col?: number;
  row?: number;
  size: number;
}

export interface TraceArrow {
  from: string;
  to: string;
  kind: 'precedent' | 'dependent';
}

interface GridEditState {
  ref: string;
  row: number;
  col: number;
  text: string;
  left: number;
  top: number;
  width: number;
  height: number;
  fontSize: number;
  fontFamily: string;
  bold: boolean;
  italic: boolean;
  align: 'left' | 'center' | 'right';
}

interface Position {
  row: number;
  col: number;
}

const HEADER_W = 44;
const HEADER_H = 24;
const DEFAULT_COL = 84;
const DEFAULT_ROW = 21;

@Component({
  selector: 'op-excel-grid',
  standalone: true,
  templateUrl: './excel-grid.component.html',
  styleUrl: './excel-grid.component.css',
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class ExcelGridComponent implements AfterViewInit, OnChanges, OnDestroy {
  @Input() sheet: ExcelSheet | null = null;
  @Input() selected = 'A1';
  @Input() zoom = 100;
  @Input() showGridLines = true;
  @Input() showHeadings = true;
  @Input() readOnly = false;
  @Input() dark = false;
  @Input() viewMode: 'normal' | 'pageLayout' | 'pageBreakPreview' = 'normal';
  @Input() focusCellMode = false;
  @Input() hiddenRows: Set<number> | null = null;
  @Input() findMatches: Set<string> = new Set();
  @Input() findCurrent = '';
  @Input() filterColumns = new Set<number>();
  /** Row that paints the AutoFilter funnel button; 0 disables it (headerless data). */
  @Input() filterRow = 1;
  @Input() showFormulas = false;
  @Input() formulaDraft: string | null = null;
  @Input() formulaPointMode = false;
  @Input() formulaAcOpen = false;
  @Input() traceArrows: TraceArrow[] = [];
  @Input() clipboardRange: string | null = null;
  @Input() validationItems: string[] = [];
  @Input() sparklines: ExcelSparkline[] = [];
  @Input() rightToLeft = false;

  @Output() selectionChange = new EventEmitter<string>();
  @Output() activeChange = new EventEmitter<string>();
  @Output() cellCommit = new EventEmitter<ExcelGridEdit>();
  @Output() cellClear = new EventEmitter<string[]>();
  @Output() cellsPaste = new EventEmitter<{ ref: string; rows: string[][] }>();
  @Output() columnResize = new EventEmitter<ExcelGridResize>();
  @Output() rowResize = new EventEmitter<ExcelGridResize>();
  @Output() gridContextMenu = new EventEmitter<{ ref: string; x: number; y: number }>();
  @Output() filterMenu = new EventEmitter<{ col: number; x: number; y: number }>();
  @Output() editStateChange = new EventEmitter<boolean>();
  @Output() editingTextChange = new EventEmitter<string>();
  @Output() formulaCursorChange = new EventEmitter<number>();
  @Output() clipboardAction = new EventEmitter<'copy' | 'cut' | 'paste'>();
  @Output() checkboxToggle = new EventEmitter<string>();
  @Output() hyperlinkOpen = new EventEmitter<{ ref: string; link: ExcelHyperlink }>();
  @Output() fillRange = new EventEmitter<{ source: string; target: string }>();
  @Output() moveRange = new EventEmitter<{ source: string; target: string }>();
  @Output() formulaRefPick = new EventEmitter<string>();
  @Output() validationPick = new EventEmitter<string>();
  @Output() fillShortcut = new EventEmitter<'down' | 'right'>();
  @Output() dateShortcut = new EventEmitter<'date' | 'time'>();
  @Output() clearClipboard = new EventEmitter<void>();
  @Output() autocompleteKey = new EventEmitter<'ArrowUp' | 'ArrowDown' | 'Tab' | 'Enter' | 'Escape'>();

  @ViewChild('gridCanvas', { static: true }) private gridCanvas!: ElementRef<HTMLCanvasElement>;
  @ViewChild('colHeader', { static: true }) private colHeader!: ElementRef<HTMLCanvasElement>;
  @ViewChild('rowHeader', { static: true }) private rowHeader!: ElementRef<HTMLCanvasElement>;
  @ViewChild('scroller', { static: true }) private scroller!: ElementRef<HTMLDivElement>;
  @ViewChild('spacer', { static: true }) private spacer!: ElementRef<HTMLDivElement>;

  readonly editing = signal<GridEditState | null>(null);
  readonly validationMenuOpen = signal(false);

  private anchor: Position = { row: 1, col: 1 };
  private focusCell: Position = { row: 1, col: 1 };
  private scrollLeft = 0;
  private scrollTop = 0;
  private colStarts: number[] = [0];
  private rowStarts: number[] = [0];
  private maxCol = 60;
  private maxRow = 200;
  private mergeAnchor = new Map<string, { rowSpan: number; colSpan: number }>();
  private mergeCovered = new Set<string>();
  private rules: ConditionalRule[] = [];
  private resizeObserver?: ResizeObserver;
  private pointerDown = false;
  private resizing: { kind: 'col' | 'row'; index: number; start: number; base: number } | null = null;
  private dragAnchor: Position | null = null;
  private moveCandidate: { startPos: Position; source: string; bounds: { row1: number; row2: number; col1: number; col2: number } } | null = null;
  private moveTarget: Position | null = null;
  private fillDragging: {
    source: string;
    sourceBounds: { row1: number; row2: number; col1: number; col2: number };
    targetBounds: { row1: number; row2: number; col1: number; col2: number };
  } | null = null;
  private pointDragging: { anchorPos: Position; focusPos: Position } | null = null;
  private composing = false;
  private suppressNextBlurCommit = false;
  private raf = 0;
  private viewportW = 0;
  private viewportH = 0;
  private destroyed = false;

  ngAfterViewInit(): void {
    this.resizeObserver = new ResizeObserver(() => this.onViewportResize());
    this.resizeObserver.observe(this.gridCanvas.nativeElement.parentElement!);
    this.onViewportResize();
    this.syncSelectionFromInput();
    this.rebuildMetrics();
    this.draw();
  }

  ngOnChanges(changes: SimpleChanges): void {
    if (changes['sheet'] || changes['hiddenRows'] || changes['zoom']) {
      this.rebuildMetrics();
    }
    if (changes['selected'] && !changes['selected'].firstChange) this.syncSelectionFromInput();
    if (changes['sheet'] && this.sheet) {
      this.rules = parseConditionalRules(this.sheet);
    }
    if (changes['showGridLines'] && !this.showGridLines) {
      // View toggle: force repaint even when gridlines are hidden.
    }
    if (changes['showHeadings']) {
      this.onViewportResize();
    }
    this.scheduleDraw();
  }

  ngOnDestroy(): void {
    this.destroyed = true;
    this.resizeObserver?.disconnect();
    if (this.raf) cancelAnimationFrame(this.raf);
  }

  focus(): void {
    this.scroller?.nativeElement?.focus();
  }

  setSelection(range: string): void {
    this.syncSelectionFromInput();
    this.scheduleDraw();
  }

  beginEdit(initial?: string): void {
    if (this.readOnly || !this.sheet) return;
    this.validationMenuOpen.set(false);
    const ref = this.activeRef();
    const cell = this.sheet.cells.get(ref);
    const style = styleOfCell(cell);
    const point = this.cellScreenRect(this.focusCell.row, this.focusCell.col);
    const formattedInitial = cell && !cell.formula && cell.type === 'number' && isDateOrTimeFormat(style.numberFormat)
      ? cellDisplayValue(cell)
      : (cell?.value ?? '');
    const text = initial ?? cell?.formula ?? formattedInitial;
    const fontSize = (style.sizePt ? style.sizePt * 1.333 : 12) * this.zoomFactor();
    const headW = this.showHeadings ? HEADER_W : 0;
    const headH = this.showHeadings ? HEADER_H : 0;
    this.editing.set({
      ref,
      row: this.focusCell.row,
      col: this.focusCell.col,
      text,
      left: headW + point.x,
      top: headH + point.y,
      width: Math.max(point.width, 40),
      height: Math.max(point.height, 22),
      fontSize,
      fontFamily: this.fontFamily(style),
      bold: !!style.bold,
      italic: !!style.italic,
      align: style.align ?? 'left',
    });
    this.editStateChange.emit(true);
    this.editingTextChange.emit(text);
    this.formulaCursorChange.emit(text.length);
    setTimeout(() => {
      const editor = this.scroller.nativeElement.parentElement?.querySelector<HTMLTextAreaElement>('.op-xl-editor');
      if (!editor) return;
      editor.value = text;
      this.syncEditorHeight(editor);
      editor.focus();
      editor.setSelectionRange(text.length, text.length);
    });
  }

  autofitColumn(col: number): void {
    if (!this.sheet) return;
    const measure = this.gridCanvas.nativeElement.getContext('2d');
    if (!measure) return;
    let widest = 24;
    for (let row = 1; row <= Math.max(this.sheet.maxRow, 20); row++) {
      const cell = this.sheet.cells.get(`${numberToColumn(col)}${row}`);
      if (!cell) continue;
      const style = styleOfCell(cell);
      const cf = styleFor(this.rules, cell.ref, this.numericValue(cell), this.sheet);
      measure.font = this.fontSpec(style, cf);
      for (const line of cellDisplayValue(cell).split(/\r?\n/)) {
        const width = measure.measureText(line).width + 14;
        if (width > widest) widest = width;
      }
    }
    this.columnResize.emit({ col, size: Math.min(600, Math.ceil(widest)) });
  }

  autofitRow(row: number): void {
    if (!this.sheet) return;
    const measure = this.gridCanvas.nativeElement.getContext('2d');
    let tallest = DEFAULT_ROW;
    const maxCol = Math.max(this.sheet.maxCol, 1);
    for (let col = 1; col <= maxCol; col++) {
      const cell = this.sheet.cells.get(`${numberToColumn(col)}${row}`);
      if (!cell || (cell.value === '' && !cell.formula)) continue;
      const style = styleOfCell(cell);
      const cf = styleFor(this.rules, cell.ref, this.numericValue(cell), this.sheet);
      const pt = style.sizePt ?? 10.5;
      const linePx = Math.max(15, pt * 1.45);
      const text = cellDisplayValue(cell);
      let lineCount = text.split(/\r?\n/).length;
      if (style.wrapText && measure) {
        measure.font = this.fontSpec(style, cf);
        const colW = Math.max(16, this.colWidth(col) - 8);
        lineCount = 0;
        for (const para of text.split(/\r?\n/)) {
          lineCount += Math.max(1, Math.ceil(measure.measureText(para).width / colW));
        }
      }
      tallest = Math.max(tallest, Math.ceil(lineCount * linePx + 6));
    }
    this.rowResize.emit({ row, size: Math.min(400, tallest) });
  }

  onScroll(): void {
    const el = this.scroller.nativeElement;
    this.scrollLeft = el.scrollLeft / this.zoomFactor();
    this.scrollTop = el.scrollTop / this.zoomFactor();
    this.scheduleDraw();
  }

  setEditorText(text: string, caretPos?: number): void {
    const edit = this.editing();
    const editor = this.scroller.nativeElement.parentElement?.querySelector<HTMLTextAreaElement>('.op-xl-editor');
    if (!edit || !editor) return;
    edit.text = text;
    editor.value = text;
    this.syncEditorHeight(editor);
    editor.focus();
    const target = Math.max(0, Math.min(text.length, caretPos ?? text.length));
    editor.setSelectionRange(target, target);
    this.formulaCursorChange.emit(target);
  }

  private syncEditorHeight(editor: HTMLTextAreaElement): void {
    const edit = this.editing();
    if (!edit) return;
    editor.style.height = 'auto';
    const nextH = Math.max(edit.height, Math.min(240, editor.scrollHeight + 4));
    editor.style.height = `${nextH}px`;
  }

  suppressBlurOnce(): void {
    this.suppressNextBlurCommit = true;
    setTimeout(() => { this.suppressNextBlurCommit = false; }, 120);
  }

  onCompositionStart(): void {
    this.composing = true;
  }

  onCompositionEnd(event: CompositionEvent): void {
    this.composing = false;
    this.onEditorInput(event);
  }

  onEditorCaretMove(): void {
    const editor = this.scroller.nativeElement.parentElement?.querySelector<HTMLTextAreaElement>('.op-xl-editor');
    if (editor) this.formulaCursorChange.emit(this.getEditorCaretOffset(editor));
  }

  onEditorBlur(): void {
    if (this.suppressNextBlurCommit || this.pointDragging) {
      this.suppressNextBlurCommit = false;
      return;
    }
    this.commitEditor('none');
  }

  toggleValidationMenu(): void {
    this.validationMenuOpen.update((v) => !v);
  }

  pickValidationItem(item: string): void {
    this.validationMenuOpen.set(false);
    this.validationPick.emit(item);
    this.focus();
  }

  validationAnchor(): { left: number; top: number; height: number; menuLeft: number; menuTop: number } | null {
    if (!this.validationItems.length || this.editing() || this.readOnly) return null;
    const headW = this.showHeadings ? HEADER_W : 0;
    const headH = this.showHeadings ? HEADER_H : 0;
    const rect = this.cellScreenRect(this.focusCell.row, this.focusCell.col);
    if (rect.x + rect.width < 0 || rect.y < 0 || rect.x > this.viewportW || rect.y > this.viewportH) return null;
    const left = Math.min(headW + this.viewportW - 20, headW + rect.x + rect.width + 1);
    const top = headH + rect.y;
    const menuLeft = Math.max(headW, Math.min(headW + this.viewportW - 160, headW + rect.x));
    const menuTop = Math.min(headH + this.viewportH - 180, top + rect.height + 2);
    return { left, top, height: Math.max(18, Math.min(26, rect.height)), menuLeft, menuTop };
  }

  private getEditorCaretOffset(editor: HTMLTextAreaElement): number {
    return editor.selectionStart ?? editor.value.length;
  }

  private isNearFillHandle(localX: number, localY: number): boolean {
    if (this.readOnly || this.formulaPointMode || this.editing()) return false;
    const z = this.zoomFactor();
    const bounds = this.selectionBounds();
    const x2 = this.screenX(bounds.col2 + 1, z);
    const y2 = this.screenY(bounds.row2 + 1, z);
    return Math.abs(localX - x2) <= 6 && Math.abs(localY - y2) <= 6;
  }

  private findAutoFillDoubleClickEndRow(bounds: { row1: number; row2: number; col1: number; col2: number }): number | null {
    const sheet = this.sheet;
    if (!sheet) return null;
    const refCol = bounds.col1 > 1 ? bounds.col1 - 1 : bounds.col2 + 1;
    let row = bounds.row2;
    const limit = Math.max(sheet.maxRow, bounds.row2 + 100);
    while (row < limit) {
      const next = sheet.cells.get(`${numberToColumn(refCol)}${row + 1}`);
      if (!next || (next.value === '' && !next.formula)) break;
      row++;
    }
    return row > bounds.row2 ? row : null;
  }

  private isOnSelectionBorder(localX: number, localY: number, bounds: { row1: number; row2: number; col1: number; col2: number }): boolean {
    const z = this.zoomFactor();
    const x1 = this.screenX(bounds.col1, z);
    const x2 = this.screenX(bounds.col2 + 1, z);
    const y1 = this.screenY(bounds.row1, z);
    const y2 = this.screenY(bounds.row2 + 1, z);
    const inside = localX >= x1 - 4 && localX <= x2 + 4 && localY >= y1 - 4 && localY <= y2 + 4;
    if (!inside) return false;
    return Math.abs(localX - x1) <= 4 || Math.abs(localX - x2) <= 4 || Math.abs(localY - y1) <= 4 || Math.abs(localY - y2) <= 4;
  }

  onPointerDown(event: PointerEvent): void {
    if (event.button === 2) return;
    this.validationMenuOpen.set(false);
    const el = this.scroller.nativeElement;
    const rect = el.getBoundingClientRect();
    const localX = event.clientX - rect.left;
    const localY = event.clientY - rect.top;
    const pos = this.positionAt(localX, localY);

    if (this.filterRow > 0 && pos.row === this.filterRow && this.filterColumns.has(pos.col)
      && this.isFilterButtonHit(localX, pos.col)) {
      event.preventDefault();
      // Keep the document-level "click outside" handler from dismissing the popover we open.
      event.stopPropagation();
      this.suppressBlurOnce();
      this.filterMenu.emit({ col: pos.col, x: event.clientX, y: event.clientY });
      return;
    }

    if (this.formulaPointMode) {
      event.preventDefault();
      this.suppressBlurOnce();
      el.setPointerCapture(event.pointerId);
      this.pointDragging = { anchorPos: pos, focusPos: pos };
      this.formulaRefPick.emit(`${numberToColumn(pos.col)}${pos.row}`);
      return;
    }

    if (this.isNearFillHandle(localX, localY)) {
      const bounds = this.selectionBounds();
      if (event.detail >= 2) {
        const endRow = this.findAutoFillDoubleClickEndRow(bounds);
        if (endRow) {
          const src = this.selectionRef();
          const tgt = `${numberToColumn(bounds.col1)}${bounds.row1}:${numberToColumn(bounds.col2)}${endRow}`;
          this.fillRange.emit({ source: src, target: tgt });
        }
        event.preventDefault();
        return;
      }
      el.setPointerCapture(event.pointerId);
      this.fillDragging = { source: this.selectionRef(), sourceBounds: bounds, targetBounds: { ...bounds } };
      this.scheduleDraw();
      event.preventDefault();
      return;
    }

    // Drag the selection border to move the range (Office cell drag-move).
    const selection = this.selectionBounds();
    if (event.detail < 2 && !event.shiftKey && !this.readOnly && this.isOnSelectionBorder(localX, localY, selection)) {
      el.setPointerCapture(event.pointerId);
      this.moveCandidate = { startPos: pos, source: this.selectionRef(), bounds: selection };
      this.moveTarget = null;
      el.style.cursor = 'move';
      event.preventDefault();
      return;
    }

    this.dragAnchor = pos;
    this.pointerDown = true;
    el.setPointerCapture(event.pointerId);
    if (event.shiftKey) {
      this.focusCell = pos;
    } else {
      this.anchor = pos;
      this.focusCell = pos;
    }
    this.emitSelection();
    if (!event.shiftKey && event.detail === 1) {
      const clickRef = `${numberToColumn(pos.col)}${pos.row}`;
      const clickedCell = this.sheet?.cells.get(clickRef);
      if (clickedCell?.checkbox && !this.readOnly) {
        this.checkboxToggle.emit(clickRef);
        this.scheduleDraw();
      } else if (clickedCell?.hyperlink && (event.ctrlKey || event.metaKey)) {
        this.hyperlinkOpen.emit({ ref: clickRef, link: clickedCell.hyperlink });
      }
    }
    if (event.detail >= 2) {
      this.beginEdit();
      return;
    }
    this.focus();
    this.scheduleDraw();
  }

  onScrollerDblClick(event: MouseEvent): void {
    if (this.readOnly || this.formulaPointMode || this.editing()) return;
    const el = this.scroller.nativeElement;
    const rect = el.getBoundingClientRect();
    const localX = event.clientX - rect.left;
    const localY = event.clientY - rect.top;
    if (this.isNearFillHandle(localX, localY)) {
      const bounds = this.selectionBounds();
      const endRow = this.findAutoFillDoubleClickEndRow(bounds);
      if (endRow) {
        const src = this.selectionRef();
        const tgt = `${numberToColumn(bounds.col1)}${bounds.row1}:${numberToColumn(bounds.col2)}${endRow}`;
        this.fillRange.emit({ source: src, target: tgt });
      }
      event.preventDefault();
      return;
    }
    const pos = this.positionAt(localX, localY);
    this.anchor = pos;
    this.focusCell = pos;
    this.emitSelection();
    this.beginEdit();
  }

  onPointerMove(event: PointerEvent): void {
    if (this.resizing) {
      const delta = this.resizing.kind === 'col'
        ? (event.clientX - this.resizing.start) / this.zoomFactor()
        : (event.clientY - this.resizing.start) / this.zoomFactor();
      const size = Math.max(8, this.resizing.base + delta);
      if (this.resizing.kind === 'col') this.liveColSizes.set(this.resizing.index, size);
      else this.liveRowSizes.set(this.resizing.index, size);
      this.rebuildMetrics();
      this.scheduleDraw();
      return;
    }
    const el = this.scroller.nativeElement;
    const rect = el.getBoundingClientRect();
    const localX = event.clientX - rect.left;
    const localY = event.clientY - rect.top;

    if (this.pointDragging) {
      const pos = this.positionAt(localX, localY);
      if (pos.row !== this.pointDragging.focusPos.row || pos.col !== this.pointDragging.focusPos.col) {
        this.pointDragging.focusPos = pos;
        const r1 = Math.min(this.pointDragging.anchorPos.row, pos.row);
        const r2 = Math.max(this.pointDragging.anchorPos.row, pos.row);
        const c1 = Math.min(this.pointDragging.anchorPos.col, pos.col);
        const c2 = Math.max(this.pointDragging.anchorPos.col, pos.col);
        const a = `${numberToColumn(c1)}${r1}`;
        const b = `${numberToColumn(c2)}${r2}`;
        this.formulaRefPick.emit(a === b ? a : `${a}:${b}`);
      }
      return;
    }

    if (this.fillDragging) {
      const pos = this.positionAt(localX, localY);
      const sb = this.fillDragging.sourceBounds;
      const dRow = pos.row > sb.row2 ? pos.row - sb.row2 : pos.row < sb.row1 ? sb.row1 - pos.row : 0;
      const dCol = pos.col > sb.col2 ? pos.col - sb.col2 : pos.col < sb.col1 ? sb.col1 - pos.col : 0;
      if (dRow >= dCol) {
        this.fillDragging.targetBounds = {
          row1: Math.min(sb.row1, pos.row),
          row2: Math.max(sb.row2, pos.row),
          col1: sb.col1,
          col2: sb.col2,
        };
      } else {
        this.fillDragging.targetBounds = {
          row1: sb.row1,
          row2: sb.row2,
          col1: Math.min(sb.col1, pos.col),
          col2: Math.max(sb.col2, pos.col),
        };
      }
      this.scheduleDraw();
      return;
    }

    if (this.moveCandidate) {
      this.moveTarget = this.positionAt(localX, localY);
      el.style.cursor = 'move';
      this.scheduleDraw();
      return;
    }
    if (!this.pointerDown || !this.dragAnchor) {
      el.style.cursor = this.isNearFillHandle(localX, localY) ? 'crosshair' : 'cell';
      return;
    }
    const pos = this.positionAt(localX, localY);
    if (pos.row !== this.focusCell.row || pos.col !== this.focusCell.col) {
      this.focusCell = pos;
      this.emitSelection();
      this.scheduleDraw();
    }
  }

  onPointerUp(event: PointerEvent): void {
    this.pointerDown = false;
    this.dragAnchor = null;
    try {
      this.scroller.nativeElement.releasePointerCapture?.(event.pointerId);
    } catch {
      // Pointer capture belongs to the scroller only; header resize drags never capture it.
    }
    if (this.moveCandidate) {
      const candidate = this.moveCandidate;
      const target = this.moveTarget;
      const el = this.scroller.nativeElement;
      const rect = el.getBoundingClientRect();
      const endPos = this.positionAt(event.clientX - rect.left, event.clientY - rect.top);
      this.moveCandidate = null;
      this.moveTarget = null;
      el.style.cursor = 'cell';
      this.scheduleDraw();
      if (target && (endPos.row !== candidate.startPos.row || endPos.col !== candidate.startPos.col)) {
        const row = Math.max(1, candidate.bounds.row1 + (endPos.row - candidate.startPos.row));
        const col = Math.max(1, candidate.bounds.col1 + (endPos.col - candidate.startPos.col));
        this.moveRange.emit({ source: candidate.source, target: `${numberToColumn(col)}${row}` });
      } else {
        this.anchor = endPos;
        this.focusCell = endPos;
        this.emitSelection();
      }
      return;
    }
    if (this.pointDragging) {
      this.pointDragging = null;
      return;
    }
    if (this.fillDragging) {
      const fd = this.fillDragging;
      this.fillDragging = null;
      const tb = fd.targetBounds;
      const sb = fd.sourceBounds;
      if (tb.row1 !== sb.row1 || tb.row2 !== sb.row2 || tb.col1 !== sb.col1 || tb.col2 !== sb.col2) {
        const tgt = `${numberToColumn(tb.col1)}${tb.row1}:${numberToColumn(tb.col2)}${tb.row2}`;
        this.fillRange.emit({ source: fd.source, target: tgt });
      }
      this.scheduleDraw();
      return;
    }
    if (!this.resizing) return;
    const target = this.resizing;
    this.resizing = null;
    const size = target.kind === 'col' ? this.liveColSizes.get(target.index) : this.liveRowSizes.get(target.index);
    if (!size) return;
    if (target.kind === 'col') this.columnResize.emit({ col: target.index, size });
    else this.rowResize.emit({ row: target.index, size });
  }

  onColHeaderHover(event: PointerEvent): void {
    const rect = this.colHeader.nativeElement.getBoundingClientRect();
    const edge = this.columnEdgeAt(event.clientX - rect.left);
    this.colHeader.nativeElement.style.cursor = edge != null ? 'col-resize' : 'default';
  }

  onRowHeaderHover(event: PointerEvent): void {
    const rect = this.rowHeader.nativeElement.getBoundingClientRect();
    const edge = this.rowEdgeAt(event.clientY - rect.top);
    this.rowHeader.nativeElement.style.cursor = edge != null ? 'row-resize' : 'default';
  }

  onEditorInput(event: Event): void {
    const target = event.target as HTMLTextAreaElement | null;
    const text = target?.value ?? '';
    const edit = this.editing();
    if (edit) edit.text = text;
    if (target) this.syncEditorHeight(target);
    this.editingTextChange.emit(text);
    if (target) this.formulaCursorChange.emit(this.getEditorCaretOffset(target));
  }

  onColHeaderDown(event: PointerEvent): void {
    const rect = this.colHeader.nativeElement.getBoundingClientRect();
    const x = event.clientX - rect.left;
    const edge = this.columnEdgeAt(x);
    if (edge != null) {
      if (event.detail >= 2) {
        this.autofitColumn(edge);
        event.preventDefault();
        return;
      }
      this.resizing = { kind: 'col', index: edge, start: event.clientX, base: this.colWidth(edge) };
      this.attachDrag();
      event.preventDefault();
      return;
    }
    const pos = this.positionAt(x, 0);
    this.selectColumn(pos.col, event.shiftKey);
  }

  onColHeaderDblClick(event: MouseEvent): void {
    const rect = this.colHeader.nativeElement.getBoundingClientRect();
    const edge = this.columnEdgeAt(event.clientX - rect.left);
    if (edge != null) {
      this.autofitColumn(edge);
      event.preventDefault();
    }
  }

  onRowHeaderDown(event: PointerEvent): void {
    const rect = this.rowHeader.nativeElement.getBoundingClientRect();
    const y = event.clientY - rect.top;
    const edge = this.rowEdgeAt(y);
    if (edge != null) {
      if (event.detail >= 2) {
        this.autofitRow(edge);
        event.preventDefault();
        return;
      }
      this.resizing = { kind: 'row', index: edge, start: event.clientY, base: this.rowHeight(edge) };
      this.attachDrag();
      event.preventDefault();
      return;
    }
    const pos = this.positionAt(0, y);
    this.selectRow(pos.row, event.shiftKey);
  }

  onRowHeaderDblClick(event: MouseEvent): void {
    const rect = this.rowHeader.nativeElement.getBoundingClientRect();
    const edge = this.rowEdgeAt(event.clientY - rect.top);
    if (edge != null) {
      this.autofitRow(edge);
      event.preventDefault();
    }
  }

  onCornerDown(): void {
    this.anchor = { row: 1, col: 1 };
    this.focusCell = { row: Math.max(1, this.sheet?.maxRow ?? 1), col: Math.max(1, this.sheet?.maxCol ?? 1) };
    this.emitSelection();
    this.scheduleDraw();
  }

  onKeydown(event: KeyboardEvent): void {
    if (this.editing()) return;
    const ctrl = event.ctrlKey || event.metaKey;
    if (ctrl && event.key.toLowerCase() === 'c') {
      event.preventDefault();
      this.clipboardAction.emit('copy');
      return;
    }
    if (ctrl && !this.readOnly && event.key.toLowerCase() === 'x') {
      event.preventDefault();
      this.clipboardAction.emit('cut');
      return;
    }
    if (ctrl && !this.readOnly && event.key.toLowerCase() === 'v') {
      event.preventDefault();
      this.clipboardAction.emit('paste');
      return;
    }
    if (ctrl && event.key.toLowerCase() === 'a') {
      event.preventDefault();
      this.anchor = { row: 1, col: 1 };
      this.focusCell = { row: Math.max(1, this.sheet?.maxRow ?? 1), col: Math.max(1, this.sheet?.maxCol ?? 1) };
      this.emitSelection();
      this.scheduleDraw();
      return;
    }
    if (ctrl && event.key === 'Home') {
      event.preventDefault();
      this.moveTo(1, 1, event.shiftKey);
      return;
    }
    if (ctrl && event.key === 'End') {
      event.preventDefault();
      this.moveTo(Math.max(1, this.sheet?.maxRow ?? 1), Math.max(1, this.sheet?.maxCol ?? 1), event.shiftKey);
      return;
    }
    if (ctrl && (event.key === 'ArrowDown' || event.key === 'ArrowUp' || event.key === 'ArrowLeft' || event.key === 'ArrowRight')) {
      event.preventDefault();
      const dRow = event.key === 'ArrowDown' ? 1 : event.key === 'ArrowUp' ? -1 : 0;
      const dCol = event.key === 'ArrowRight' ? 1 : event.key === 'ArrowLeft' ? -1 : 0;
      const dest = this.jumpBoundary(dRow, dCol);
      this.moveTo(dest.row, dest.col, event.shiftKey);
      return;
    }
    // Excel shortcuts: Ctrl+Space selects the column, Shift+Space the row.
    if (ctrl && event.key === ' ') {
      event.preventDefault();
      this.anchor = { row: 1, col: this.focusCell.col };
      this.focusCell = { row: Math.max(1, this.maxRow), col: this.focusCell.col };
      this.emitSelection();
      this.scheduleDraw();
      return;
    }
    if (!ctrl && event.shiftKey && event.key === ' ') {
      event.preventDefault();
      this.anchor = { row: this.focusCell.row, col: 1 };
      this.focusCell = { row: this.focusCell.row, col: Math.max(1, this.maxCol) };
      this.emitSelection();
      this.scheduleDraw();
      return;
    }
    if (ctrl && !this.readOnly && event.key.toLowerCase() === 'd') {
      event.preventDefault();
      this.fillShortcut.emit('down');
      return;
    }
    if (ctrl && !this.readOnly && event.key.toLowerCase() === 'r') {
      event.preventDefault();
      this.fillShortcut.emit('right');
      return;
    }
    if (ctrl && !this.readOnly && event.key === ';') {
      event.preventDefault();
      this.dateShortcut.emit(event.shiftKey ? 'time' : 'date');
      return;
    }
    switch (event.key) {
      case 'ArrowUp':
        event.preventDefault();
        this.moveSelection(-1, 0, event.shiftKey);
        return;
      case 'ArrowDown':
        event.preventDefault();
        this.moveSelection(1, 0, event.shiftKey);
        return;
      case 'ArrowLeft':
        event.preventDefault();
        this.moveSelection(0, -1, event.shiftKey);
        return;
      case 'ArrowRight':
        event.preventDefault();
        this.moveSelection(0, 1, event.shiftKey);
        return;
      case 'Tab':
        event.preventDefault();
        this.moveSelection(0, event.shiftKey ? -1 : 1, false);
        return;
      case 'Enter':
        event.preventDefault();
        if (!this.readOnly) this.beginEdit();
        return;
      case 'F2':
        event.preventDefault();
        this.beginEdit();
        return;
      case 'Escape':
        this.validationMenuOpen.set(false);
        this.clearClipboard.emit();
        return;
      case 'Delete':
      case 'Backspace':
        event.preventDefault();
        this.clearSelection();
        return;
      case 'PageDown':
        event.preventDefault();
        this.moveSelection(Math.max(1, Math.floor(this.viewportH / DEFAULT_ROW / 2)), 0, event.shiftKey);
        return;
      case 'PageUp':
        event.preventDefault();
        this.moveSelection(-Math.max(1, Math.floor(this.viewportH / DEFAULT_ROW / 2)), 0, event.shiftKey);
        return;
      default:
        break;
    }
    if (!this.readOnly && event.key.length === 1 && !ctrl && !event.altKey) {
      event.preventDefault();
      this.beginEdit(event.key);
    }
  }

  private jumpBoundary(dRow: number, dCol: number): Position {
    const sheet = this.sheet;
    const isNonEmpty = (r: number, c: number) => {
      const cell = sheet?.cells.get(`${numberToColumn(c)}${r}`);
      return Boolean(cell && (cell.value !== '' || cell.formula));
    };
    let r = this.focusCell.row;
    let c = this.focusCell.col;
    const maxR = Math.max(sheet?.maxRow ?? 1, this.maxRow);
    const maxC = Math.max(sheet?.maxCol ?? 1, this.maxCol);
    const nr = r + dRow;
    const nc = c + dCol;
    if (nr < 1 || nr > maxR || nc < 1 || nc > maxC) return { row: r, col: c };
    if (isNonEmpty(r, c) && isNonEmpty(nr, nc)) {
      while (r + dRow >= 1 && r + dRow <= maxR && c + dCol >= 1 && c + dCol <= maxC && isNonEmpty(r + dRow, c + dCol)) {
        r += dRow;
        c += dCol;
      }
      return { row: r, col: c };
    }
    r = nr;
    c = nc;
    while (r >= 1 && r <= maxR && c >= 1 && c <= maxC && !isNonEmpty(r, c)) {
      if (r + dRow < 1 || r + dRow > maxR || c + dCol < 1 || c + dCol > maxC) break;
      r += dRow;
      c += dCol;
    }
    return { row: r, col: c };
  }

  cancelEditor(): void {
    if (!this.editing()) return;
    this.editing.set(null);
    this.editStateChange.emit(false);
    this.focus();
    this.scheduleDraw();
  }

  onEditorKeydown(event: KeyboardEvent): void {
    if (event.isComposing || this.composing) return;
    if (this.formulaAcOpen && (event.key === 'ArrowUp' || event.key === 'ArrowDown' || event.key === 'Tab' || event.key === 'Enter' || event.key === 'Escape')) {
      event.preventDefault();
      event.stopPropagation();
      this.autocompleteKey.emit(event.key as 'ArrowUp' | 'ArrowDown' | 'Tab' | 'Enter' | 'Escape');
      return;
    }
    if (event.key === 'F4') {
      event.preventDefault();
      event.stopPropagation();
      const editor = event.target as HTMLTextAreaElement;
      const text = editor.value ?? '';
      if (text.startsWith('=')) {
        const caret = this.getEditorCaretOffset(editor);
        const cycled = toggleRefAbsoluteAtCursor(text, caret);
        this.setEditorText(cycled.formula, cycled.end);
        this.editingTextChange.emit(cycled.formula);
      }
      return;
    }
    if (event.altKey && event.key === 'Enter') {
      event.preventDefault();
      event.stopPropagation();
      const editor = event.target as HTMLTextAreaElement;
      const text = editor.value ?? '';
      const start = editor.selectionStart ?? text.length;
      const end = editor.selectionEnd ?? start;
      const next = `${text.slice(0, start)}\n${text.slice(end)}`;
      this.setEditorText(next, start + 1);
      this.editingTextChange.emit(next);
      return;
    }
    if (event.key === 'Escape') {
      event.preventDefault();
      event.stopPropagation();
      this.cancelEditor();
      return;
    }
    if (event.key === 'Enter' || event.key === 'Tab') {
      event.preventDefault();
      event.stopPropagation();
      const fillSel = (event.ctrlKey || event.metaKey) && event.key === 'Enter';
      const move = fillSel
        ? 'none'
        : event.key === 'Tab'
          ? (event.shiftKey ? 'left' : 'right')
          : (event.shiftKey ? 'up' : 'down');
      this.commitEditor(move, fillSel);
    }
  }

  commitEditor(move: 'down' | 'right' | 'up' | 'left' | 'none', fillSelection = false): void {
    const edit = this.editing();
    if (!edit) return;
    const editor = this.scroller.nativeElement.parentElement?.querySelector<HTMLTextAreaElement>('.op-xl-editor');
    const value = editor?.value ?? edit.text;
    this.editing.set(null);
    this.editStateChange.emit(false);
    this.cellCommit.emit({ ref: edit.ref, value, move, fillSelection });
    if (!fillSelection) this.applyMove(move);
    this.focus();
    this.scheduleDraw();
  }

  onContextMenu(event: MouseEvent): void {
    const rect = this.scroller.nativeElement.getBoundingClientRect();
    const pos = this.positionAt(event.clientX - rect.left, event.clientY - rect.top);
    if (!this.rangeHas(pos)) {
      this.anchor = pos;
      this.focusCell = pos;
      this.emitSelection();
      this.scheduleDraw();
    }
    event.preventDefault();
    this.gridContextMenu.emit({ ref: this.activeRef(), x: event.clientX, y: event.clientY });
  }

  private readonly liveColSizes = new Map<number, number>();
  private readonly liveRowSizes = new Map<number, number>();

  private zoomFactor(): number {
    return Math.max(0.25, Math.min(4, (this.zoom || 100) / 100));
  }

  private onViewportResize(): void {
    const host = this.gridCanvas.nativeElement.parentElement;
    if (!host) return;
    const headW = this.showHeadings ? HEADER_W : 0;
    const headH = this.showHeadings ? HEADER_H : 0;
    this.viewportW = Math.max(0, host.clientWidth - headW);
    this.viewportH = Math.max(0, host.clientHeight - headH);
    this.sizeCanvases();
    this.updateSpacer();
    this.scheduleDraw();
  }

  private sizeCanvases(): void {
    const dpr = window.devicePixelRatio || 1;
    for (const canvas of [this.gridCanvas.nativeElement, this.colHeader.nativeElement, this.rowHeader.nativeElement]) {
      const width = canvas === this.colHeader.nativeElement ? this.viewportW : canvas === this.rowHeader.nativeElement ? HEADER_W : this.viewportW;
      const height = canvas === this.rowHeader.nativeElement ? this.viewportH : canvas === this.colHeader.nativeElement ? HEADER_H : this.viewportH;
      canvas.style.width = `${width}px`;
      canvas.style.height = `${height}px`;
      canvas.width = Math.max(1, Math.round(width * dpr));
      canvas.height = Math.max(1, Math.round(height * dpr));
    }
  }

  private rebuildMetrics(): void {
    const sheet = this.sheet;
    this.maxCol = Math.min(16384, Math.max(sheet?.maxCol ?? 0, 26) + 30);
    this.maxRow = Math.min(20000, Math.max(sheet?.maxRow ?? 0, 100) + 60);
    this.colStarts = new Array(this.maxCol + 2);
    this.rowStarts = new Array(this.maxRow + 2);
    let x = 0;
    this.colStarts[0] = 0;
    for (let col = 1; col <= this.maxCol; col++) {
      this.colStarts[col] = x;
      x += this.colWidth(col);
    }
    this.colStarts[this.maxCol + 1] = x;
    let y = 0;
    this.rowStarts[0] = 0;
    for (let row = 1; row <= this.maxRow; row++) {
      this.rowStarts[row] = y;
      y += this.rowHeight(row);
    }
    this.rowStarts[this.maxRow + 1] = y;
    this.mergeAnchor = new Map();
    this.mergeCovered = new Set();
    for (const merge of sheet?.merges ?? []) {
      const [a, b] = merge.split(':');
      const start = a ? parseCellRef(a) : null;
      const end = b ? parseCellRef(b) : start;
      if (!start || !end) continue;
      this.mergeAnchor.set(`${start.row}:${start.col}`, {
        rowSpan: Math.max(1, end.row - start.row + 1),
        colSpan: Math.max(1, end.col - start.col + 1),
      });
      for (let row = start.row; row <= end.row; row++) {
        for (let col = start.col; col <= end.col; col++) {
          if (row !== start.row || col !== start.col) this.mergeCovered.add(`${row}:${col}`);
        }
      }
    }
    if (this.sheet) this.rules = parseConditionalRules(this.sheet);
    this.updateSpacer();
  }

  private updateSpacer(): void {
    if (!this.spacer) return;
    const zoom = this.zoomFactor();
    const width = this.colStarts[this.maxCol + 1] ?? 0;
    const height = this.rowStarts[this.maxRow + 1] ?? 0;
    this.spacer.nativeElement.style.width = `${Math.ceil(width * zoom)}px`;
    this.spacer.nativeElement.style.height = `${Math.ceil(height * zoom)}px`;
  }

  private scheduleDraw(): void {
    if (this.destroyed || this.raf) return;
    this.raf = requestAnimationFrame(() => {
      this.raf = 0;
      this.draw();
    });
  }

  private draw(): void {
    const sheet = this.sheet;
    const grid = this.gridCanvas.nativeElement;
    const ctx = grid.getContext('2d');
    if (!ctx) return;
    const dpr = window.devicePixelRatio || 1;
    const surfaceBg = this.dark ? '#1e1e1e' : '#ffffff';
    ctx.setTransform(dpr, 0, 0, dpr, 0, 0);
    ctx.clearRect(0, 0, this.viewportW, this.viewportH);
    ctx.fillStyle = surfaceBg;
    ctx.fillRect(0, 0, this.viewportW, this.viewportH);
    if (!sheet) return;
    if (!this.rules.length) this.rules = parseConditionalRules(sheet);

    const z = this.zoomFactor();
    const frozenCols = Math.max(0, sheet.freeze?.col ?? 0);
    const frozenRows = Math.max(0, sheet.freeze?.row ?? 0);
    const frozenW = (this.colStarts[frozenCols + 1] ?? 0) * z;
    const frozenH = (this.rowStarts[frozenRows + 1] ?? 0) * z;

    const firstBodyCol = Math.max(frozenCols + 1, this.colAt(this.scrollLeft));
    const lastCol = Math.min(this.maxCol, this.colAt(this.scrollLeft + this.viewportW / z) + 1);
    const firstBodyRow = Math.max(frozenRows + 1, this.rowAt(this.scrollTop));
    const lastRow = Math.min(this.maxRow, this.rowAt(this.scrollTop + this.viewportH / z) + 1);

    const paint = (colFrom: number, colTo: number, rowFrom: number, rowTo: number, clip: { x: number; y: number; w: number; h: number }) => {
      ctx.save();
      ctx.beginPath();
      ctx.rect(clip.x, clip.y, Math.max(0, clip.w), Math.max(0, clip.h));
      ctx.clip();
      for (let row = rowFrom; row <= rowTo; row++) {
        if (row < 1) continue;
        for (let col = colFrom; col <= colTo; col++) {
          if (col < 1) continue;
          this.paintCell(ctx, row, col, z);
        }
      }
      ctx.restore();
    };

    const gridlines = this.showGridLines && sheet.view?.showGridLines !== false;
    if (gridlines) this.paintGridLines(ctx, firstBodyCol, lastCol, firstBodyRow, lastRow, z);

    paint(firstBodyCol, lastCol, firstBodyRow, lastRow, { x: frozenW, y: frozenH, w: this.viewportW - frozenW, h: this.viewportH - frozenH });
    if (frozenRows > 0) {
      paint(Math.max(frozenCols + 1, firstBodyCol), lastCol, 1, frozenRows, { x: frozenW, y: 0, w: this.viewportW - frozenW, h: frozenH });
      paint(1, frozenCols, 1, frozenRows, { x: 0, y: 0, w: frozenW, h: frozenH });
    }
    if (frozenCols > 0) {
      paint(1, frozenCols, Math.max(frozenRows + 1, firstBodyRow), lastRow, { x: 0, y: frozenH, w: frozenW, h: this.viewportH - frozenH });
      paint(1, frozenCols, 1, frozenRows, { x: 0, y: 0, w: frozenW, h: frozenH });
    }

    if (this.viewMode === 'pageBreakPreview' || this.viewMode === 'pageLayout') {
      this.paintPageGuides(ctx, firstBodyCol, lastCol, firstBodyRow, lastRow, z);
    }
    this.paintSpillRanges(ctx, z);
    if (this.focusCellMode) this.paintFocusCrosshair(ctx, z);
    this.paintSelection(ctx, z);
    this.paintClipboardOutline(ctx, z);
    this.paintFormulaHighlights(ctx, z);
    this.paintFillPreview(ctx, z);
    this.paintTraceArrows(ctx, z);
    this.paintFreezeLines(ctx, frozenW, frozenH);
    if (this.showHeadings) {
      this.paintColHeader(z, frozenCols, frozenW);
      this.paintRowHeader(z, frozenRows, frozenH);
    }
  }

  private paintPageGuides(ctx: CanvasRenderingContext2D, c0: number, c1: number, r0: number, r1: number, z: number): void {
    const pageCols = 8;
    const pageRows = 36;
    ctx.save();
    if (this.viewMode === 'pageLayout') {
      // Draw Page Layout tile margins, paper shadows, and page header/footer guides
      const startPageC = Math.max(0, Math.floor((c0 - 1) / pageCols));
      const endPageC = Math.floor(Math.max(1, c1 - 1) / pageCols);
      const startPageR = Math.max(0, Math.floor((r0 - 1) / pageRows));
      const endPageR = Math.floor(Math.max(1, r1 - 1) / pageRows);
      const gutter = this.dark ? '#111827' : '#e5e7eb';
      const borderCol = this.dark ? '#52525b' : '#cbd5e1';
      const headerTxt = this.dark ? '#94a3b8' : '#64748b';
      for (let pr = startPageR; pr <= endPageR; pr++) {
        for (let pc = startPageC; pc <= endPageC; pc++) {
          const fc = pc * pageCols + 1;
          const lc = Math.min(this.maxCol + 1, (pc + 1) * pageCols + 1);
          const fr = pr * pageRows + 1;
          const lr = Math.min(this.maxRow + 1, (pr + 1) * pageRows + 1);
          const x1 = this.screenX(fc, z);
          const x2 = this.screenX(lc, z);
          const y1 = this.screenY(fr, z);
          const y2 = this.screenY(lr, z);
          const w = Math.max(0, x2 - x1);
          const h = Math.max(0, y2 - y1);
          if (w <= 0 || h <= 0) continue;
          ctx.strokeStyle = gutter;
          ctx.lineWidth = 4;
          ctx.strokeRect(x1, y1, w, h);
          ctx.strokeStyle = borderCol;
          ctx.lineWidth = 1;
          ctx.strokeRect(x1 + 2, y1 + 2, Math.max(0, w - 4), Math.max(0, h - 4));
          ctx.fillStyle = headerTxt;
          ctx.font = '10px "Segoe UI", system-ui, sans-serif';
          ctx.textAlign = 'right';
          ctx.textBaseline = 'top';
          ctx.fillText(`${pr * (endPageC + 1) + pc + 1}`, x1 + w - 8, y1 + 5);
        }
      }
      ctx.restore();
      return;
    }

    // Page Break Preview: shade inactive print area, draw dashed blue page breaks, and watermark pages
    const usedMaxRow = Math.max(1, this.sheet?.maxRow ?? 1);
    const usedMaxCol = Math.max(1, this.sheet?.maxCol ?? 1);
    const inactiveX = this.screenX(usedMaxCol + 1, z);
    const inactiveY = this.screenY(usedMaxRow + 1, z);
    ctx.fillStyle = this.dark ? 'rgba(0, 0, 0, 0.35)' : 'rgba(148, 163, 184, 0.22)';
    if (inactiveX < this.viewportW) {
      ctx.fillRect(inactiveX, 0, this.viewportW - inactiveX, this.viewportH);
    }
    if (inactiveY < this.viewportH) {
      ctx.fillRect(0, inactiveY, Math.min(inactiveX, this.viewportW), this.viewportH - inactiveY);
    }

    ctx.strokeStyle = this.dark ? '#60a5fa' : '#2563eb';
    ctx.lineWidth = 2;
    ctx.setLineDash([6, 4]);
    ctx.beginPath();
    for (let col = c0; col <= c1; col++) {
      if (col > 1 && (col - 1) % pageCols === 0) {
        const x = Math.round(this.screenX(col, z)) + 0.5;
        ctx.moveTo(x, 0);
        ctx.lineTo(x, this.viewportH);
      }
    }
    for (let row = r0; row <= r1; row++) {
      if (row > 1 && (row - 1) % pageRows === 0) {
        const y = Math.round(this.screenY(row, z)) + 0.5;
        ctx.moveTo(0, y);
        ctx.lineTo(this.viewportW, y);
      }
    }
    ctx.stroke();

    ctx.setLineDash([]);
    ctx.fillStyle = this.dark ? 'rgba(148, 163, 184, 0.22)' : 'rgba(100, 116, 139, 0.24)';
    ctx.font = 'bold 20px "Segoe UI", system-ui, sans-serif';
    ctx.textAlign = 'center';
    ctx.textBaseline = 'middle';
    const px = Math.min(this.viewportW / 2, Math.max(80, inactiveX / 2));
    const py = Math.min(this.viewportH / 2, Math.max(48, inactiveY / 2));
    ctx.fillText('Page 1', px, py);
    ctx.restore();
  }

  private paintGridLines(ctx: CanvasRenderingContext2D, c0: number, c1: number, r0: number, r1: number, z: number): void {
    ctx.strokeStyle = this.dark ? '#333333' : '#e6e6e6';
    ctx.lineWidth = 1;
    ctx.beginPath();
    for (let col = c0; col <= c1 + 1; col++) {
      const x = Math.round(this.screenX(col, z)) + 0.5;
      ctx.moveTo(x, 0);
      ctx.lineTo(x, this.viewportH);
    }
    for (let row = r0; row <= r1 + 1; row++) {
      const y = Math.round(this.screenY(row, z)) + 0.5;
      ctx.moveTo(0, y);
      ctx.lineTo(this.viewportW, y);
    }
    ctx.stroke();
  }

  private paintCell(ctx: CanvasRenderingContext2D, row: number, col: number, z: number): void {
    const sheet = this.sheet!;
    if (this.mergeCovered.has(`${row}:${col}`)) return;
    if (this.colWidth(col) <= 0 || this.rowHeight(row) <= 0) return;
    const ref = `${numberToColumn(col)}${row}`;
    const cell = sheet.cells.get(ref);
    const style = styleOfCell(cell);
    const cfInput = cell ? (this.numericValue(cell) ?? cell.value) : null;
    const cf = cell ? styleFor(this.rules, ref, cfInput, sheet) : {};
    const x = this.screenX(col, z);
    const y = this.screenY(row, z);
    const span = this.mergeAnchor.get(`${row}:${col}`);
    const width = (this.spanWidth(col, span?.colSpan ?? 1)) * z;
    const height = (this.spanHeight(row, span?.rowSpan ?? 1)) * z;
    if (x + width < 0 || y + height < 0 || x > this.viewportW || y > this.viewportH) return;

    const fill = cf.background ?? style.fill;
    if (fill && fill !== '#ffffff') {
      ctx.fillStyle = fill;
      ctx.fillRect(x, y, width, height);
    }
    if (cf.barColor && cf.barRatio !== undefined && cf.barRatio > 0) {
      const barW = Math.max(2, (width - 4) * Math.min(1, cf.barRatio));
      const barH = Math.max(2, height - 4);
      if (cf.barGradient) {
        const grad = ctx.createLinearGradient(x + 2, y + 2, x + 2 + barW, y + 2);
        grad.addColorStop(0, cf.barColor);
        grad.addColorStop(1, `${cf.barColor}22`);
        ctx.fillStyle = grad;
      } else {
        ctx.fillStyle = cf.barColor;
        ctx.globalAlpha = 0.6;
      }
      ctx.fillRect(x + 2, y + 2, barW, barH);
      ctx.globalAlpha = 1;
    }
    this.paintCellBorders(ctx, style, x, y, width, height);
    if (cf.icon) {
      this.paintCfIcon(ctx, cf.icon, x, y, height, z);
    }
    if (this.findMatches.has(ref)) {
      ctx.fillStyle = ref === this.findCurrent ? '#fb923c' : '#fde68a';
      ctx.globalAlpha = 0.55;
      ctx.fillRect(x, y, width, height);
      ctx.globalAlpha = 1;
    }
    const sp = this.sparklines.find((s) => s.ref.toUpperCase() === ref);
    if (sp) {
      this.paintSparkline(ctx, sheet, sp, x, y, width, height, z);
    }
    if (cell) {
      if (cell.checkbox) {
        this.paintCellCheckbox(ctx, cell.value.toUpperCase() === 'TRUE', x, y, width, height, z);
      } else {
        this.paintCellText(ctx, cell, style, cf, x, y, width, height, z);
      }
      if (cell.hyperlink) {
        ctx.strokeStyle = this.dark ? '#60a5fa' : '#1d4ed8';
        ctx.beginPath();
        ctx.moveTo(x + 2, y + height - 1.5);
        ctx.lineTo(x + Math.min(width - 2, 2 + this.measure(ctx, cellDisplayValue(cell), style, cf)), y + height - 1.5);
        ctx.stroke();
      }
      if (cell.note || sheet.comments?.has(ref)) this.paintNoteMarker(ctx, x, y, width);
      if (cell.type === 'error') this.paintErrorMarker(ctx, x, y);
    }
    if (this.filterRow > 0 && this.filterColumns.has(col) && row === this.filterRow) this.paintFilterButton(ctx, x, y, width, height);
  }

  private paintCellCheckbox(
    ctx: CanvasRenderingContext2D,
    checked: boolean,
    x: number,
    y: number,
    width: number,
    height: number,
    z: number,
  ): void {
    const size = Math.max(10, Math.min(15, height - 6) * Math.min(1.2, z));
    const bx = Math.round(x + (width - size) / 2);
    const by = Math.round(y + (height - size) / 2);
    ctx.save();
    ctx.beginPath();
    ctx.rect(bx, by, size, size);
    if (checked) {
      ctx.fillStyle = '#107c41';
      ctx.fill();
      ctx.strokeStyle = '#ffffff';
      ctx.lineWidth = Math.max(1.5, 1.8 * z);
      ctx.beginPath();
      ctx.moveTo(bx + size * 0.22, by + size * 0.52);
      ctx.lineTo(bx + size * 0.44, by + size * 0.75);
      ctx.lineTo(bx + size * 0.8, by + size * 0.28);
      ctx.stroke();
    } else {
      ctx.fillStyle = this.dark ? '#1f2937' : '#ffffff';
      ctx.fill();
      ctx.strokeStyle = this.dark ? '#9ca3af' : '#6b7280';
      ctx.lineWidth = 1.25;
      ctx.strokeRect(bx + 0.5, by + 0.5, size - 1, size - 1);
    }
    ctx.restore();
  }

  private paintSparkline(
    ctx: CanvasRenderingContext2D,
    sheet: ExcelSheet,
    sp: ExcelSparkline,
    x: number,
    y: number,
    width: number,
    height: number,
    z: number,
  ): void {
    const b = rangeBounds(sp.dataRange);
    if (!b) return;
    const vals: number[] = [];
    for (let r = b.r1; r <= b.r2; r++) {
      for (let c = b.c1; c <= b.c2; c++) {
        const cell = sheet.cells.get(`${numberToColumn(c)}${r}`);
        if (!cell) continue;
        const n = Number(cell.value.replace(/,/g, ''));
        if (Number.isFinite(n)) vals.push(n);
      }
    }
    if (!vals.length) return;
    const padX = 4 * z;
    const padY = 3 * z;
    const w = Math.max(8, width - padX * 2);
    const h = Math.max(6, height - padY * 2);
    const ox = x + padX;
    const oy = y + padY;
    const min = Math.min(...vals, 0);
    const max = Math.max(...vals, 0);
    const span = max - min || 1;
    ctx.save();
    ctx.fillStyle = sp.color || '#107c41';
    ctx.strokeStyle = sp.color || '#107c41';
    ctx.lineWidth = Math.max(1.2, 1.4 * z);

    if (sp.kind === 'column' || sp.kind === 'winloss') {
      const slot = w / vals.length;
      const bw = Math.max(2, slot * 0.72);
      const zeroY = oy + ((max - 0) / span) * h;
      vals.forEach((v, i) => {
        const bx = ox + i * slot + (slot - bw) / 2;
        if (sp.kind === 'winloss') {
          const pos = v >= 0;
          ctx.fillStyle = pos ? (sp.color || '#107c41') : '#c50f1f';
          ctx.fillRect(bx, pos ? oy : oy + h / 2, bw, Math.max(2, h / 2 - 1));
        } else {
          const valY = oy + ((max - v) / span) * h;
          ctx.fillStyle = v < 0 ? '#c50f1f' : (sp.color || '#107c41');
          ctx.fillRect(bx, Math.min(zeroY, valY), bw, Math.max(2, Math.abs(zeroY - valY)));
        }
      });
    } else {
      ctx.beginPath();
      vals.forEach((v, i) => {
        const px = ox + (vals.length === 1 ? w / 2 : (i / (vals.length - 1)) * w);
        const py = oy + ((max - v) / span) * h;
        if (i === 0) ctx.moveTo(px, py);
        else ctx.lineTo(px, py);
      });
      ctx.stroke();
    }
    ctx.restore();
  }

  private paintCellText(
    ctx: CanvasRenderingContext2D,
    cell: ExcelCell,
    style: CellStyle,
    cf: ConditionalStyle,
    x: number,
    y: number,
    width: number,
    height: number,
    z: number,
  ): void {
    const text = this.showFormulas && cell?.formula ? cell.formula : cellDisplayValue(cell);
    if (!text) return;
    ctx.save();
    ctx.beginPath();
    ctx.rect(x + 1, y, Math.max(0, width - 3), height);
    ctx.clip();
    ctx.font = this.fontSpec(style, cf, z);
    const hasLightFill = Boolean(cf.background ?? (style.fill && style.fill !== '#ffffff'));
    const defaultInk = this.dark && !hasLightFill ? '#f3f4f6' : '#111827';
    const ink = cf.color ?? (cell.type === 'error' ? (this.dark ? '#f87171' : '#b91c1c') : style.color ?? defaultInk);
    ctx.fillStyle = ink;
    const align = style.align ?? (cell.type === 'number' ? 'right' : (cell.type === 'boolean' || cell.type === 'error') ? 'center' : 'left');
    const vAlign = style.verticalAlign ?? 'bottom';
    const iconOffset = cf.icon ? 14 * z : 0;
    const padding = 4 * z + (style.indent ?? 0) * 6 * z + (align === 'left' ? iconOffset : 0);
    const fontPx = Math.round((style.sizePt ?? 11) * 1.25 * z);
    const lineHeight = Math.max(12, Math.round(fontPx * 1.2));

    const lines = style.wrapText
      ? this.wrapCellLines(ctx, text, Math.max(12, width - padding - 4 * z))
      : text.split(/\r?\n/);
    const totalH = lines.length * lineHeight;
    let startY = vAlign === 'top'
      ? y + 3 * z + lineHeight / 2
      : vAlign === 'middle'
        ? y + (height - totalH) / 2 + lineHeight / 2
        : Math.max(y + lineHeight / 2, y + height - totalH - 2 * z + lineHeight / 2);

    ctx.textBaseline = 'middle';
    const textX = align === 'right' ? x + width - (4 * z + (style.indent ?? 0) * 6 * z) : align === 'center' ? x + width / 2 + iconOffset / 2 : x + padding;
    ctx.textAlign = align;

    if (style.rotation) {
      ctx.translate(x + width / 2, y + height / 2);
      ctx.rotate((-style.rotation * Math.PI) / 180);
      ctx.textAlign = 'center';
      ctx.fillText(lines[0] ?? '', 0, 0);
      ctx.restore();
      return;
    }

    for (const line of lines) {
      ctx.fillText(line, textX, startY);
      if (style.underline || style.doubleUnderline || style.strike) {
        const w = ctx.measureText(line).width;
        const leftX = align === 'right' ? textX - w : align === 'center' ? textX - w / 2 : textX;
        ctx.strokeStyle = ink;
        ctx.lineWidth = Math.max(1, z);
        if (style.underline || style.doubleUnderline) {
          const uy = Math.round(startY + fontPx * 0.42) + 0.5;
          ctx.beginPath();
          ctx.moveTo(leftX, uy);
          ctx.lineTo(leftX + w, uy);
          if (style.doubleUnderline) {
            ctx.moveTo(leftX, uy + 2);
            ctx.lineTo(leftX + w, uy + 2);
          }
          ctx.stroke();
        }
        if (style.strike) {
          const sy = Math.round(startY) + 0.5;
          ctx.beginPath();
          ctx.moveTo(leftX, sy);
          ctx.lineTo(leftX + w, sy);
          ctx.stroke();
        }
      }
      startY += lineHeight;
    }
    ctx.restore();
  }

  private paintCellBorders(ctx: CanvasRenderingContext2D, style: CellStyle, x: number, y: number, width: number, height: number): void {
    const hasAny = style.border || style.borderTop || style.borderRight || style.borderBottom || style.borderLeft || style.borderDoubleBottom;
    if (!hasAny) return;
    ctx.save();
    ctx.strokeStyle = style.borderColor ?? (this.dark ? '#9ca3af' : '#374151');
    ctx.lineWidth = style.borderThick || style.borderStyle === 'medium' ? 2 : 1;
    if (style.borderStyle === 'dashed') ctx.setLineDash([4, 2]);
    else if (style.borderStyle === 'dotted') ctx.setLineDash([1.5, 1.5]);
    const rx = Math.round(x) + 0.5;
    const ry = Math.round(y) + 0.5;
    const rw = Math.round(width) - 1;
    const rh = Math.round(height) - 1;
    if (style.border && !style.borderTop && !style.borderRight && !style.borderBottom && !style.borderLeft) {
      ctx.strokeRect(rx, ry, rw, rh);
    } else {
      ctx.beginPath();
      if (style.borderTop || style.border) { ctx.moveTo(rx, ry); ctx.lineTo(rx + rw, ry); }
      if (style.borderRight || style.border) { ctx.moveTo(rx + rw, ry); ctx.lineTo(rx + rw, ry + rh); }
      if (style.borderBottom || style.border) { ctx.moveTo(rx, ry + rh); ctx.lineTo(rx + rw, ry + rh); }
      if (style.borderLeft || style.border) { ctx.moveTo(rx, ry); ctx.lineTo(rx, ry + rh); }
      ctx.stroke();
      if (style.borderDoubleBottom) {
        ctx.beginPath();
        ctx.moveTo(rx, ry + rh - 2);
        ctx.lineTo(rx + rw, ry + rh - 2);
        ctx.stroke();
      }
    }
    ctx.restore();
  }

  private paintCfIcon(ctx: CanvasRenderingContext2D, icon: { set: IconSetName; level: 0 | 1 | 2 }, x: number, y: number, height: number, z: number): void {
    const cx = x + 8 * z;
    const cy = y + height / 2;
    const r = Math.max(3, 4 * z);
    const palette = ['#dc2626', '#d97706', '#16a34a'];
    const color = palette[icon.level];
    ctx.save();
    ctx.fillStyle = color;
    ctx.strokeStyle = color;
    ctx.lineWidth = Math.max(1.2, 1.5 * z);
    if (icon.set === '3Arrows') {
      ctx.beginPath();
      if (icon.level === 2) {
        ctx.moveTo(cx, cy - r); ctx.lineTo(cx + r, cy + r * 0.6); ctx.lineTo(cx - r, cy + r * 0.6);
      } else if (icon.level === 0) {
        ctx.moveTo(cx, cy + r); ctx.lineTo(cx + r, cy - r * 0.6); ctx.lineTo(cx - r, cy - r * 0.6);
      } else {
        ctx.moveTo(cx + r, cy); ctx.lineTo(cx - r * 0.6, cy - r * 0.8); ctx.lineTo(cx - r * 0.6, cy + r * 0.8);
      }
      ctx.closePath();
      ctx.fill();
    } else if (icon.set === '3Flags') {
      ctx.beginPath();
      ctx.moveTo(cx - r * 0.6, cy + r);
      ctx.lineTo(cx - r * 0.6, cy - r);
      ctx.stroke();
      ctx.beginPath();
      ctx.moveTo(cx - r * 0.5, cy - r);
      ctx.lineTo(cx + r, cy - r * 0.4);
      ctx.lineTo(cx - r * 0.5, cy + r * 0.2);
      ctx.closePath();
      ctx.fill();
    } else if (icon.set === '3Symbols') {
      ctx.beginPath();
      ctx.arc(cx, cy, r, 0, Math.PI * 2);
      ctx.fill();
      ctx.strokeStyle = '#ffffff';
      ctx.beginPath();
      if (icon.level === 2) {
        ctx.moveTo(cx - r * 0.45, cy); ctx.lineTo(cx - r * 0.1, cy + r * 0.4); ctx.lineTo(cx + r * 0.5, cy - r * 0.4);
      } else if (icon.level === 0) {
        ctx.moveTo(cx - r * 0.4, cy - r * 0.4); ctx.lineTo(cx + r * 0.4, cy + r * 0.4);
        ctx.moveTo(cx + r * 0.4, cy - r * 0.4); ctx.lineTo(cx - r * 0.4, cy + r * 0.4);
      } else {
        ctx.moveTo(cx, cy - r * 0.5); ctx.lineTo(cx, cy + r * 0.15);
        ctx.moveTo(cx, cy + r * 0.45); ctx.lineTo(cx, cy + r * 0.55);
      }
      ctx.stroke();
    } else {
      ctx.beginPath();
      ctx.arc(cx, cy, r, 0, Math.PI * 2);
      ctx.fill();
    }
    ctx.restore();
  }

  private wrapCellLines(ctx: CanvasRenderingContext2D, text: string, maxWidth: number): string[] {
    const paragraphs = text.split(/\r?\n/);
    const lines: string[] = [];
    for (const para of paragraphs) {
      const words = para.split(/\s+/);
      let current = '';
      for (const word of words) {
        const candidate = current ? `${current} ${word}` : word;
        if (ctx.measureText(candidate).width <= maxWidth || !current) {
          current = candidate;
        } else {
          lines.push(current);
          current = word;
        }
      }
      if (current || paragraphs.length > 1) lines.push(current);
    }
    return lines.length ? lines : [''];
  }

  private paintErrorMarker(ctx: CanvasRenderingContext2D, x: number, y: number): void {
    ctx.fillStyle = '#16a34a';
    ctx.beginPath();
    ctx.moveTo(x, y);
    ctx.lineTo(x + 6, y);
    ctx.lineTo(x, y + 6);
    ctx.closePath();
    ctx.fill();
  }

  private paintSpillRanges(ctx: CanvasRenderingContext2D, z: number): void {
    const active = this.sheet?.cells.get(this.activeRef());
    const targetRef = active?.spillParent ?? (active?.spillRange ? active.ref : null);
    const spillCell = targetRef ? this.sheet?.cells.get(targetRef) : null;
    if (!spillCell?.spillRange?.includes(':')) return;
    const [sa, sb] = spillCell.spillRange.split(':');
    const a = parseCellRef(sa);
    const b = parseCellRef(sb);
    if (!a || !b) return;
    const x1 = this.screenX(a.col, z);
    const y1 = this.screenY(a.row, z);
    const x2 = this.screenX(b.col + 1, z);
    const y2 = this.screenY(b.row + 1, z);
    ctx.save();
    ctx.strokeStyle = this.dark ? 'rgba(96,165,250,0.75)' : 'rgba(37,99,235,0.65)';
    ctx.lineWidth = 1.5;
    ctx.strokeRect(Math.round(x1) + 0.5, Math.round(y1) + 0.5, Math.max(0, Math.round(x2 - x1) - 1), Math.max(0, Math.round(y2 - y1) - 1));
    ctx.restore();
  }

  private paintFormulaHighlights(ctx: CanvasRenderingContext2D, z: number): void {
    if (!this.formulaDraft || !this.formulaDraft.startsWith('=')) return;
    const spans = extractFormulaReferences(this.formulaDraft);
    const curSheet = (this.sheet?.name ?? '').toLowerCase();
    for (const span of spans) {
      if (span.sheet && span.sheet.toLowerCase() !== curSheet) continue;
      const x1 = this.screenX(span.startCol, z);
      const y1 = this.screenY(span.startRow, z);
      const x2 = this.screenX(span.endCol + 1, z);
      const y2 = this.screenY(span.endRow + 1, z);
      ctx.save();
      ctx.strokeStyle = span.color;
      ctx.lineWidth = 1.5;
      ctx.setLineDash([4, 2]);
      ctx.strokeRect(Math.round(x1) + 0.5, Math.round(y1) + 0.5, Math.max(0, Math.round(x2 - x1) - 1), Math.max(0, Math.round(y2 - y1) - 1));
      ctx.fillStyle = span.color;
      ctx.globalAlpha = 0.08;
      ctx.fillRect(x1, y1, x2 - x1, y2 - y1);
      ctx.restore();
    }
  }

  private paintFillPreview(ctx: CanvasRenderingContext2D, z: number): void {
    if (!this.fillDragging) return;
    const tb = this.fillDragging.targetBounds;
    const x1 = this.screenX(tb.col1, z);
    const y1 = this.screenY(tb.row1, z);
    const x2 = this.screenX(tb.col2 + 1, z);
    const y2 = this.screenY(tb.row2 + 1, z);
    ctx.save();
    ctx.strokeStyle = this.dark ? '#3ec47c' : '#107c41';
    ctx.lineWidth = 2;
    ctx.setLineDash([5, 3]);
    ctx.strokeRect(Math.round(x1) + 1, Math.round(y1) + 1, Math.max(0, Math.round(x2 - x1) - 2), Math.max(0, Math.round(y2 - y1) - 2));
    ctx.restore();
  }

  private paintClipboardOutline(ctx: CanvasRenderingContext2D, z: number): void {
    if (!this.clipboardRange) return;
    const parts = this.clipboardRange.split(':');
    const a = parseCellRef(parts[0] ?? '');
    const b = parts[1] ? parseCellRef(parts[1]) : a;
    if (!a || !b) return;
    const x1 = this.screenX(Math.min(a.col, b.col), z);
    const y1 = this.screenY(Math.min(a.row, b.row), z);
    const x2 = this.screenX(Math.max(a.col, b.col) + 1, z);
    const y2 = this.screenY(Math.max(a.row, b.row) + 1, z);
    ctx.save();
    ctx.strokeStyle = this.dark ? '#3ec47c' : '#107c41';
    ctx.lineWidth = 2;
    ctx.setLineDash([4, 3]);
    ctx.strokeRect(Math.round(x1) + 1, Math.round(y1) + 1, Math.max(0, Math.round(x2 - x1) - 2), Math.max(0, Math.round(y2 - y1) - 2));
    ctx.restore();
  }

  private paintTraceArrows(ctx: CanvasRenderingContext2D, z: number): void {
    if (!this.traceArrows.length) return;
    ctx.save();
    for (const arrow of this.traceArrows) {
      const fromPos = parseCellRef(arrow.from);
      const toPos = parseCellRef(arrow.to);
      if (!fromPos || !toPos) continue;
      const fx = this.screenX(fromPos.col, z) + (this.colWidth(fromPos.col) * z) / 2;
      const fy = this.screenY(fromPos.row, z) + (this.rowHeight(fromPos.row) * z) / 2;
      const tx = this.screenX(toPos.col, z) + (this.colWidth(toPos.col) * z) / 2;
      const ty = this.screenY(toPos.row, z) + (this.rowHeight(toPos.row) * z) / 2;
      ctx.strokeStyle = arrow.kind === 'precedent' ? '#2563eb' : '#0284c7';
      ctx.fillStyle = ctx.strokeStyle;
      ctx.lineWidth = 1.5;
      ctx.beginPath();
      ctx.moveTo(fx, fy);
      ctx.lineTo(tx, ty);
      ctx.stroke();
      ctx.beginPath();
      ctx.arc(fx, fy, 3, 0, Math.PI * 2);
      ctx.fill();
      const angle = Math.atan2(ty - fy, tx - fx);
      ctx.beginPath();
      ctx.moveTo(tx, ty);
      ctx.lineTo(tx - 7 * Math.cos(angle - Math.PI / 6), ty - 7 * Math.sin(angle - Math.PI / 6));
      ctx.lineTo(tx - 7 * Math.cos(angle + Math.PI / 6), ty - 7 * Math.sin(angle + Math.PI / 6));
      ctx.closePath();
      ctx.fill();
    }
    ctx.restore();
  }

  private paintNoteMarker(ctx: CanvasRenderingContext2D, x: number, y: number, width: number): void {
    ctx.fillStyle = '#dc2626';
    ctx.beginPath();
    ctx.moveTo(x + width - 6, y);
    ctx.lineTo(x + width, y);
    ctx.lineTo(x + width, y + 6);
    ctx.closePath();
    ctx.fill();
  }

  private paintFilterButton(ctx: CanvasRenderingContext2D, x: number, y: number, width: number, height: number): void {
    const cx = x + width - 9;
    const cy = y + height / 2;
    ctx.fillStyle = this.dark ? '#9ca3af' : '#4b5563';
    ctx.beginPath();
    ctx.moveTo(cx - 4, cy - 3);
    ctx.lineTo(cx + 4, cy - 3);
    ctx.lineTo(cx + 1, cy + 1);
    ctx.lineTo(cx + 1, cy + 4);
    ctx.lineTo(cx - 1, cy + 3);
    ctx.lineTo(cx - 1, cy + 1);
    ctx.closePath();
    ctx.fill();
  }

  private paintFocusCrosshair(ctx: CanvasRenderingContext2D, z: number): void {
    const row = this.focusCell.row;
    const col = this.focusCell.col;
    const x = this.screenX(col, z);
    const y = this.screenY(row, z);
    const width = this.spanWidth(col, 1) * z;
    const height = this.spanHeight(row, 1) * z;
    const band = this.dark ? 'rgba(96, 165, 250, 0.16)' : 'rgba(16, 124, 65, 0.10)';
    ctx.save();
    ctx.fillStyle = band;
    ctx.fillRect(0, y, this.viewportW, height);
    ctx.fillRect(x, 0, width, this.viewportH);
    ctx.strokeStyle = this.dark ? 'rgba(96, 165, 250, 0.65)' : 'rgba(16, 124, 65, 0.55)';
    ctx.lineWidth = 1;
    ctx.strokeRect(x + 0.5, y + 0.5, Math.max(0, width - 1), Math.max(0, height - 1));
    ctx.restore();
  }

  private paintSelection(ctx: CanvasRenderingContext2D, z: number): void {
    const accent = this.dark ? '#3ec47c' : '#107c41';
    const bounds = this.selectionBounds();
    const x1 = this.screenX(bounds.col1, z);
    const y1 = this.screenY(bounds.row1, z);
    const x2 = this.screenX(bounds.col2 + 1, z);
    const y2 = this.screenY(bounds.row2 + 1, z);
    const activeX = this.screenX(this.focusCell.col, z);
    const activeY = this.screenY(this.focusCell.row, z);
    const activeW = this.spanWidth(this.focusCell.col, this.mergeAnchor.get(`${this.focusCell.row}:${this.focusCell.col}`)?.colSpan ?? 1) * z;
    const activeH = this.spanHeight(this.focusCell.row, this.mergeAnchor.get(`${this.focusCell.row}:${this.focusCell.col}`)?.rowSpan ?? 1) * z;
    const multi = bounds.col1 !== bounds.col2 || bounds.row1 !== bounds.row2;

    if (multi) {
      ctx.fillStyle = this.dark ? 'rgba(62,196,124,0.14)' : 'rgba(16,124,65,0.09)';
      const activeR = activeX + activeW;
      const activeB = activeY + activeH;
      if (activeY > y1) ctx.fillRect(x1, y1, x2 - x1, activeY - y1);
      if (y2 > activeB) ctx.fillRect(x1, activeB, x2 - x1, y2 - activeB);
      if (activeX > x1) ctx.fillRect(x1, activeY, activeX - x1, activeH);
      if (x2 > activeR) ctx.fillRect(activeR, activeY, x2 - activeR, activeH);
      ctx.strokeStyle = accent;
      ctx.lineWidth = 2;
      ctx.strokeRect(Math.round(x1) + 1, Math.round(y1) + 1, Math.max(0, Math.round(x2 - x1) - 2), Math.max(0, Math.round(y2 - y1) - 2));
    }

    ctx.strokeStyle = accent;
    ctx.lineWidth = 2;
    ctx.strokeRect(Math.round(activeX) + 1, Math.round(activeY) + 1, Math.max(0, Math.round(activeW) - 2), Math.max(0, Math.round(activeH) - 2));

    const handleX = Math.round(x2) - 4;
    const handleY = Math.round(y2) - 4;
    ctx.fillStyle = accent;
    ctx.fillRect(handleX, handleY, 6, 6);
    ctx.strokeStyle = this.dark ? '#1e1e1e' : '#ffffff';
    ctx.lineWidth = 1;
    ctx.strokeRect(handleX + 0.5, handleY + 0.5, 5, 5);
  }

  private paintFreezeLines(ctx: CanvasRenderingContext2D, frozenW: number, frozenH: number): void {
    ctx.strokeStyle = this.dark ? '#71717a' : '#9ca3af';
    ctx.lineWidth = 1;
    if (frozenW > 0) {
      ctx.beginPath();
      ctx.moveTo(Math.round(frozenW) + 0.5, 0);
      ctx.lineTo(Math.round(frozenW) + 0.5, this.viewportH);
      ctx.stroke();
    }
    if (frozenH > 0) {
      ctx.beginPath();
      ctx.moveTo(0, Math.round(frozenH) + 0.5);
      ctx.lineTo(this.viewportW, Math.round(frozenH) + 0.5);
      ctx.stroke();
    }
  }

  private paintColHeader(z: number, frozenCols: number, frozenW: number): void {
    const canvas = this.colHeader.nativeElement;
    const ctx = canvas.getContext('2d');
    if (!ctx) return;
    const dpr = window.devicePixelRatio || 1;
    const bg = this.dark ? '#292929' : '#f3f3f3';
    const border = this.dark ? '#3f3f46' : '#d1d1d1';
    const ink = this.dark ? '#d4d4d8' : '#424242';
    const activeBg = this.dark ? '#1b3a29' : '#e7f3ec';
    const accent = this.dark ? '#3ec47c' : '#107c41';

    ctx.setTransform(dpr, 0, 0, dpr, 0, 0);
    ctx.clearRect(0, 0, this.viewportW, HEADER_H);
    ctx.fillStyle = bg;
    ctx.fillRect(0, 0, this.viewportW, HEADER_H);
    ctx.textAlign = 'center';
    ctx.textBaseline = 'middle';

    const drawCol = (col: number) => {
      if (this.colWidth(col) <= 0) return;
      const x = this.screenX(col, z);
      const width = this.colWidth(col) * z;
      if (x + width < 0 || x > this.viewportW) return;
      const selected = this.rangeHasColumn(col);
      if (selected) {
        ctx.fillStyle = activeBg;
        ctx.fillRect(x, 0, width, HEADER_H);
        ctx.fillStyle = accent;
        ctx.fillRect(x, HEADER_H - 2, width, 2);
      }
      ctx.strokeStyle = border;
      ctx.lineWidth = 1;
      ctx.beginPath();
      ctx.moveTo(Math.round(x) + 0.5, 0);
      ctx.lineTo(Math.round(x) + 0.5, HEADER_H);
      ctx.stroke();
      ctx.font = selected ? '600 11px "Segoe UI", system-ui, sans-serif' : '11px "Segoe UI", system-ui, sans-serif';
      ctx.fillStyle = selected ? accent : ink;
      ctx.fillText(numberToColumn(col), x + width / 2, HEADER_H / 2);
    };

    const first = Math.max(frozenCols + 1, this.colAt(this.scrollLeft));
    const last = Math.min(this.maxCol, this.colAt(this.scrollLeft + this.viewportW / z) + 1);
    for (let col = first; col <= last; col++) drawCol(col);

    ctx.save();
    ctx.beginPath();
    ctx.rect(0, 0, frozenW, HEADER_H);
    ctx.clip();
    for (let col = 1; col <= frozenCols; col++) drawCol(col);
    ctx.restore();

    ctx.strokeStyle = this.dark ? '#52525b' : '#b7b7b7';
    ctx.beginPath();
    ctx.moveTo(0, HEADER_H - 0.5);
    ctx.lineTo(this.viewportW, HEADER_H - 0.5);
    if (frozenW > 0) {
      ctx.moveTo(Math.round(frozenW) + 0.5, 0);
      ctx.lineTo(Math.round(frozenW) + 0.5, HEADER_H);
    }
    ctx.stroke();
  }

  private paintRowHeader(z: number, frozenRows: number, frozenH: number): void {
    const ctx = this.rowHeader.nativeElement.getContext('2d');
    if (!ctx) return;
    const dpr = window.devicePixelRatio || 1;
    const bg = this.dark ? '#292929' : '#f3f3f3';
    const border = this.dark ? '#3f3f46' : '#d1d1d1';
    const ink = this.dark ? '#d4d4d8' : '#424242';
    const activeBg = this.dark ? '#1b3a29' : '#e7f3ec';
    const accent = this.dark ? '#3ec47c' : '#107c41';

    ctx.setTransform(dpr, 0, 0, dpr, 0, 0);
    ctx.clearRect(0, 0, HEADER_W, this.viewportH);
    ctx.fillStyle = bg;
    ctx.fillRect(0, 0, HEADER_W, this.viewportH);
    ctx.textAlign = 'center';
    ctx.textBaseline = 'middle';

    const first = Math.max(frozenRows + 1, this.rowAt(this.scrollTop));
    const last = Math.min(this.maxRow, this.rowAt(this.scrollTop + this.viewportH / z) + 1);
    const drawRow = (row: number) => {
      if (this.rowHeight(row) <= 0) return;
      const y = this.screenY(row, z);
      const height = this.rowHeight(row) * z;
      if (y + height < 0 || y > this.viewportH) return;
      const selected = this.rangeHasRow(row);
      if (selected) {
        ctx.fillStyle = activeBg;
        ctx.fillRect(0, y, HEADER_W, height);
        ctx.fillStyle = accent;
        ctx.fillRect(HEADER_W - 2, y, 2, height);
      }
      ctx.strokeStyle = border;
      ctx.lineWidth = 1;
      ctx.beginPath();
      ctx.moveTo(0, Math.round(y) + 0.5);
      ctx.lineTo(HEADER_W, Math.round(y) + 0.5);
      ctx.stroke();
      ctx.font = selected ? '600 11px "Segoe UI", system-ui, sans-serif' : '11px "Segoe UI", system-ui, sans-serif';
      ctx.fillStyle = selected ? accent : ink;
      ctx.fillText(String(row), HEADER_W / 2, y + height / 2);
    };
    for (let row = first; row <= last; row++) drawRow(row);
    ctx.save();
    ctx.beginPath();
    ctx.rect(0, 0, HEADER_W, frozenH);
    ctx.clip();
    for (let row = 1; row <= frozenRows; row++) drawRow(row);
    ctx.restore();
    ctx.strokeStyle = this.dark ? '#52525b' : '#b7b7b7';
    ctx.beginPath();
    ctx.moveTo(HEADER_W - 0.5, 0);
    ctx.lineTo(HEADER_W - 0.5, this.viewportH);
    if (frozenH > 0) {
      ctx.moveTo(0, Math.round(frozenH) + 0.5);
      ctx.lineTo(HEADER_W, Math.round(frozenH) + 0.5);
    }
    ctx.stroke();
  }

  private moveSelection(dRow: number, dCol: number, extend: boolean): void {
    const next = {
      row: Math.max(1, Math.min(this.maxRow, this.focusCell.row + dRow)),
      col: Math.max(1, Math.min(this.maxCol, this.focusCell.col + dCol)),
    };
    this.focusCell = next;
    if (!extend) this.anchor = next;
    this.ensureVisible(next);
    this.emitSelection();
    this.scheduleDraw();
  }

  private moveTo(row: number, col: number, extend: boolean): void {
    this.focusCell = {
      row: Math.max(1, Math.min(this.maxRow, row)),
      col: Math.max(1, Math.min(this.maxCol, col)),
    };
    if (!extend) this.anchor = { ...this.focusCell };
    this.ensureVisible(this.focusCell);
    this.emitSelection();
    this.scheduleDraw();
  }

  private applyMove(move: 'down' | 'right' | 'up' | 'left' | 'none'): void {
    if (move === 'none') return;
    const delta = move === 'down' ? [1, 0] : move === 'up' ? [-1, 0] : move === 'right' ? [0, 1] : [0, -1];
    this.moveSelection(delta[0], delta[1], false);
  }

  private ensureVisible(pos: Position): void {
    const el = this.scroller.nativeElement;
    const z = this.zoomFactor();
    const x1 = (this.colStarts[pos.col] ?? 0) * z;
    const x2 = (this.colStarts[pos.col + 1] ?? 0) * z;
    const y1 = (this.rowStarts[pos.row] ?? 0) * z;
    const y2 = (this.rowStarts[pos.row + 1] ?? 0) * z;
    if (x1 < el.scrollLeft || x2 > el.scrollLeft + this.viewportW) {
      el.scrollLeft = Math.max(0, x1 - (x2 - x1 > this.viewportW ? 0 : this.viewportW - (x2 - x1)));
    }
    if (y1 < el.scrollTop || y2 > el.scrollTop + this.viewportH) {
      el.scrollTop = Math.max(0, y1 - (y2 - y1 > this.viewportH ? 0 : this.viewportH - (y2 - y1)));
    }
    this.scrollLeft = el.scrollLeft / z;
    this.scrollTop = el.scrollTop / z;
  }

  private selectColumn(col: number, extend: boolean): void {
    const next = { row: 1, col };
    this.focusCell = { row: Math.max(this.maxRow, this.sheet?.maxRow ?? 1), col };
    if (!extend) this.anchor = next;
    this.emitSelection();
    this.scheduleDraw();
  }

  private selectRow(row: number, extend: boolean): void {
    const next = { row, col: 1 };
    this.focusCell = { row, col: Math.max(this.maxCol, this.sheet?.maxCol ?? 1) };
    if (!extend) this.anchor = next;
    this.emitSelection();
    this.scheduleDraw();
  }

  private clearSelection(): void {
    if (this.readOnly) return;
    const refs: string[] = [];
    const bounds = this.selectionBounds();
    for (let row = bounds.row1; row <= bounds.row2; row++) {
      for (let col = bounds.col1; col <= bounds.col2; col++) {
        const ref = `${numberToColumn(col)}${row}`;
        if (this.sheet?.cells.has(ref)) refs.push(ref);
      }
    }
    if (refs.length) this.cellClear.emit(refs);
  }

  async copySelection(): Promise<void> {
    if (!this.sheet) return;
    const bounds = this.selectionBounds();
    const lines: string[] = [];
    for (let row = bounds.row1; row <= bounds.row2; row++) {
      const cells: string[] = [];
      for (let col = bounds.col1; col <= bounds.col2; col++) {
        const cell = this.sheet.cells.get(`${numberToColumn(col)}${row}`);
        cells.push(cell ? (cell.formula ?? cell.value) : '');
      }
      lines.push(cells.join('\t'));
    }
    try {
      await navigator.clipboard.writeText(lines.join('\r\n'));
    } catch {
      // Clipboard permission can be denied outside a user gesture; the grid stays usable.
    }
  }

  private async pasteClipboard(): Promise<void> {
    if (this.readOnly) return;
    try {
      const text = await navigator.clipboard.readText();
      this.emitPaste(text);
    } catch {
      // Paste is also available through the ribbon dialog when the clipboard API is blocked.
    }
  }

  emitPaste(text: string): void {
    if (this.readOnly || !text) return;
    const rows = text.replace(/\r\n/g, '\n').replace(/\r/g, '\n').split('\n').map((line) => line.split('\t'));
    while (rows.length > 1 && rows[rows.length - 1].every((value) => value === '')) rows.pop();
    this.cellsPaste.emit({ ref: this.activeRef(), rows });
  }

  private syncSelectionFromInput(): void {
    const range = (this.selected || 'A1').split(':');
    const a = parseCellRef(range[0]);
    const b = range[1] ? parseCellRef(range[1]) : a;
    if (!a) return;
    this.anchor = a;
    this.focusCell = b ?? a;
  }

  activeRef(): string {
    return `${numberToColumn(this.focusCell.col)}${this.focusCell.row}`;
  }

  selectionRef(): string {
    const bounds = this.selectionBounds();
    const a = `${numberToColumn(bounds.col1)}${bounds.row1}`;
    const b = `${numberToColumn(bounds.col2)}${bounds.row2}`;
    return a === b ? a : `${a}:${b}`;
  }

  private emitSelection(): void {
    this.selectionChange.emit(this.selectionRef());
    this.activeChange.emit(this.activeRef());
  }

  redraw(): void {
    this.rules = this.sheet ? parseConditionalRules(this.sheet) : [];
    this.rebuildMetrics();
    this.scheduleDraw();
  }

  private selectionBounds(): { row1: number; row2: number; col1: number; col2: number } {
    return {
      row1: Math.min(this.anchor.row, this.focusCell.row),
      row2: Math.max(this.anchor.row, this.focusCell.row),
      col1: Math.min(this.anchor.col, this.focusCell.col),
      col2: Math.max(this.anchor.col, this.focusCell.col),
    };
  }

  private rangeHas(pos: Position): boolean {
    const bounds = this.selectionBounds();
    return pos.row >= bounds.row1 && pos.row <= bounds.row2 && pos.col >= bounds.col1 && pos.col <= bounds.col2;
  }

  private rangeHasColumn(col: number): boolean {
    const bounds = this.selectionBounds();
    return col >= bounds.col1 && col <= bounds.col2;
  }

  private rangeHasRow(row: number): boolean {
    const bounds = this.selectionBounds();
    return row >= bounds.row1 && row <= bounds.row2;
  }

  private positionAt(localX: number, localY: number): Position {
    const z = this.zoomFactor();
    return { row: this.rowAt(this.localToSheet(localY, z, this.scrollTop, this.frozenHeight())), col: this.colAt(this.localToSheet(localX, z, this.scrollLeft, this.frozenWidth())) };
  }

  private localToSheet(local: number, z: number, scroll: number, frozen: number): number {
    const sheet = local / z;
    return sheet < frozen ? sheet : sheet + scroll;
  }

  private frozenWidth(): number {
    const cols = Math.max(0, this.sheet?.freeze?.col ?? 0);
    return cols > 0 ? (this.colStarts[cols + 1] ?? 0) : 0;
  }

  private frozenHeight(): number {
    const rows = Math.max(0, this.sheet?.freeze?.row ?? 0);
    return rows > 0 ? (this.rowStarts[rows + 1] ?? 0) : 0;
  }

  private colAt(sheetX: number): number {
    let low = 1;
    let high = this.maxCol;
    let result = 1;
    while (low <= high) {
      const mid = (low + high) >> 1;
      if ((this.colStarts[mid] ?? 0) <= sheetX) {
        result = mid;
        low = mid + 1;
      } else {
        high = mid - 1;
      }
    }
    return Math.max(1, Math.min(this.maxCol, result));
  }

  private rowAt(sheetY: number): number {
    let low = 1;
    let high = this.maxRow;
    let result = 1;
    while (low <= high) {
      const mid = (low + high) >> 1;
      if ((this.rowStarts[mid] ?? 0) <= sheetY) {
        result = mid;
        low = mid + 1;
      } else {
        high = mid - 1;
      }
    }
    return Math.max(1, Math.min(this.maxRow, result));
  }

  private screenX(col: number, z: number): number {
    const offset = this.colStarts[col] ?? 0;
    const frozen = this.frozenWidth();
    return (offset < frozen ? offset : offset - this.scrollLeft) * z;
  }

  private screenY(row: number, z: number): number {
    const offset = this.rowStarts[row] ?? 0;
    const frozen = this.frozenHeight();
    return (offset < frozen ? offset : offset - this.scrollTop) * z;
  }

  private isFilterButtonHit(localX: number, col: number): boolean {
    const z = this.zoomFactor();
    const rect = this.cellScreenRect(this.filterRow, col);
    const right = rect.x + rect.width;
    return localX >= right - Math.max(14, 18 * z) && localX <= right;
  }

  private cellScreenRect(row: number, col: number): { x: number; y: number; width: number; height: number } {
    const z = this.zoomFactor();
    return {
      x: this.screenX(col, z),
      y: this.screenY(row, z),
      width: this.spanWidth(col, this.mergeAnchor.get(`${row}:${col}`)?.colSpan ?? 1) * z,
      height: this.spanHeight(row, this.mergeAnchor.get(`${row}:${col}`)?.rowSpan ?? 1) * z,
    };
  }

  private spanWidth(col: number, span: number): number {
    let width = 0;
    for (let index = 0; index < span; index++) width += this.colWidth(col + index);
    return width;
  }

  private spanHeight(row: number, span: number): number {
    let height = 0;
    for (let index = 0; index < span; index++) height += this.rowHeight(row + index);
    return height;
  }

  private colWidth(col: number): number {
    if (this.sheet?.hiddenCols?.has(col)) return 0;
    return this.liveColSizes.get(col) ?? this.sheet?.colWidths?.get(col) ?? DEFAULT_COL;
  }

  private rowHeight(row: number): number {
    if (this.sheet?.hiddenRows?.has(row) || this.hiddenRows?.has(row)) return 0;
    return this.liveRowSizes.get(row) ?? this.sheet?.rowHeights?.get(row) ?? DEFAULT_ROW;
  }

  private columnEdgeAt(localX: number): number | null {
    const z = this.zoomFactor();
    const sheetX = this.localToSheet(localX, z, this.scrollLeft, this.frozenWidth());
    const col = this.colAt(sheetX);
    const edge = this.colStarts[col + 1] ?? 0;
    const screenRight = edge <= this.frozenWidth() ? edge * z : (edge - this.scrollLeft) * z;
    if (Math.abs(localX - screenRight) <= 4) return col;
    return null;
  }

  private rowEdgeAt(localY: number): number | null {
    const z = this.zoomFactor();
    const sheetY = this.localToSheet(localY, z, this.scrollTop, this.frozenHeight());
    const row = this.rowAt(sheetY);
    const edge = this.rowStarts[row + 1] ?? 0;
    const screenBottom = edge <= this.frozenHeight() ? edge * z : (edge - this.scrollTop) * z;
    if (Math.abs(localY - screenBottom) <= 4) return row;
    return null;
  }

  private attachDrag(): void {
    const move = (event: PointerEvent) => this.onPointerMove(event);
    const up = (event: PointerEvent) => {
      this.onPointerUp(event);
      window.removeEventListener('pointermove', move);
      window.removeEventListener('pointerup', up);
    };
    window.addEventListener('pointermove', move);
    window.addEventListener('pointerup', up);
  }

  private numericValue(cell: ExcelCell): string | number | null {
    if (cell.type === 'number') {
      const parsed = Number(cell.value);
      return Number.isFinite(parsed) ? parsed : cell.value;
    }
    if (cell.type === 'boolean') return cell.value === 'true' ? 1 : 0;
    return cell.value || null;
  }

  private fontFamily(style: CellStyle): string {
    return style.font ?? 'Segoe UI, Inter, system-ui, sans-serif';
  }

  private fontSpec(style: CellStyle, cf?: { bold?: boolean; fontWeight?: string }, z = 1): string {
    const size = (style.sizePt ? style.sizePt * 1.333 : 12) * z;
    const weight = style.bold || cf?.bold || cf?.fontWeight === 'bold' ? 700 : 400;
    const italic = style.italic ? 'italic ' : '';
    return `${italic}${weight} ${Math.max(8, size)}px ${this.fontFamily(style)}`;
  }

  private measure(ctx: CanvasRenderingContext2D, text: string, style: CellStyle, cf?: { bold?: boolean; fontWeight?: string }): number {
    ctx.save();
    ctx.font = this.fontSpec(style, cf);
    const width = ctx.measureText(text).width + 6;
    ctx.restore();
    return width;
  }
}
