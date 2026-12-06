import { CommonModule } from '@angular/common';
import {
  Component,
  ElementRef,
  EventEmitter,
  Input,
  Output,
  computed,
  inject,
  signal,
} from '@angular/core';
import { IconComponent, TranslatePipe } from '@shared';
import {
  VisualBand,
  VisualElement,
  VisualElementType,
  VisualLayout,
} from '../models/doctpl.model';

interface DragState {
  elementId: string;
  mode: 'move' | 'resize';
  startX: number;
  startY: number;
  originX: number;
  originY: number;
  originW: number;
  originH: number;
  pageWidthPx: number;
  pageWidthMm: number;
}

@Component({
  selector: 'app-doctpl-canvas',
  standalone: true,
  imports: [CommonModule, TranslatePipe, IconComponent],
  templateUrl: './visual-canvas.component.html',
})
export class VisualCanvasComponent {
  private host = inject<ElementRef<HTMLElement>>(ElementRef);

  @Input() set layout(value: VisualLayout | null) {
    if (!this.dragging) {
      this.working.set(value ? structuredClone(value) : null);
    }
  }
  @Input() set selectedId(value: string | null) {
    this.selected.set(value);
  }
  private readonly zoomSignal = signal(100);

  @Input()
  set zoom(value: number) {
    this.zoomSignal.set(value || 100);
  }
  get zoom(): number {
    return this.zoomSignal();
  }
  @Input() readOnly = false;

  readonly working = signal<VisualLayout | null>(null);
  readonly selected = signal<string | null>(null);
  @Output() layoutChange = new EventEmitter<VisualLayout>();
  @Output() selectionChange = new EventEmitter<string | null>();

  readonly page = computed(() => this.working()?.page);
  readonly header = computed(() => this.band('HEADER'));
  readonly body = computed(() => this.band('BODY'));
  readonly footer = computed(() => this.band('FOOTER'));
  readonly scale = computed(() => this.zoomSignal() / 100);
  readonly scaledWidthMm = computed(() => (this.page()?.widthMm ?? 210) * this.scale());
  readonly scaledHeightMm = computed(() => (this.page()?.heightMm ?? 297) * this.scale());
  readonly bodyTopMm = computed(() =>
    (this.page()?.marginMm.top ?? 14) + (this.header()?.heightMm ?? 0));
  readonly contentHeightMm = computed(() => {
    const page = this.page();
    if (!page) return 250;
    return page.heightMm - this.bodyTopMm() - page.marginMm.bottom - (this.footer()?.heightMm ?? 0);
  });
  private dragging: DragState | null = null;

  bands(): VisualBand[] {
    return [this.header(), this.body(), this.footer()].filter((band): band is VisualBand => !!band);
  }

  band(type: VisualBand['type']): VisualBand | null {
    return this.working()?.bands?.find((band) => band.type === type) ?? null;
  }

  elements(band: VisualBand | null): VisualElement[] {
    return [...(band?.elements ?? [])].sort((left, right) => left.yMm - right.yMm);
  }

  elementStyle(element: VisualElement): Record<string, string> {
    return {
      left: `${element.xMm}mm`,
      top: `${element.yMm}mm`,
      width: `${Math.max(element.widthMm, 4)}mm`,
      height: `${Math.max(element.heightMm, 2)}mm`,
      'font-size': `${element.fontSizePt ?? 10}pt`,
      'font-weight': element.bold ? '700' : '400',
      'text-align': element.align ?? 'left',
      color: element.color ?? '#111827',
    };
  }

  onDragStart(event: DragEvent, type: VisualElementType): void {
    if (this.readOnly) return;
    event.dataTransfer?.setData('application/x-doctpl-element', type);
    event.dataTransfer?.setData('text/plain', type);
    if (event.dataTransfer) {
      event.dataTransfer.effectAllowed = 'copy';
    }
  }

  onDragOver(event: DragEvent): void {
    if (this.readOnly) return;
    event.preventDefault();
    if (event.dataTransfer) event.dataTransfer.dropEffect = 'copy';
    this.host.nativeElement.classList.add('doctpl-drop-active');
  }

  onDragLeave(): void {
    this.host.nativeElement.classList.remove('doctpl-drop-active');
  }

  onDrop(event: DragEvent): void {
    if (this.readOnly) return;
    event.preventDefault();
    this.host.nativeElement.classList.remove('doctpl-drop-active');
    const type = (event.dataTransfer?.getData('application/x-doctpl-element')
      || event.dataTransfer?.getData('text/plain') || 'TEXT') as VisualElementType;
    const layout = this.working();
    if (!layout) return;
    const pageElement = this.host.nativeElement.querySelector<HTMLElement>('.doctpl-canvas-page');
    if (!pageElement) return;
    const rect = pageElement.getBoundingClientRect();
    const mmPerPx = layout.page.widthMm / rect.width;
    const xMm = (event.clientX - rect.left) * mmPerPx - layout.page.marginMm.left;
    const yMm = (event.clientY - rect.top) * mmPerPx - this.bodyTopMm();
    const element = this.createElement(type, xMm, yMm);
    const bodyIndex = layout.bands.findIndex((band) => band.type === 'BODY');
    if (bodyIndex < 0) return;
    layout.bands[bodyIndex].elements.push(element);
    this.working.set({ ...layout, bands: [...layout.bands] });
    this.selected.set(element.id);
    this.selectionChange.emit(element.id);
    this.layoutChange.emit(structuredClone(this.working()!));
  }

  selectElement(event: MouseEvent, element: VisualElement): void {
    event.stopPropagation();
    this.selected.set(element.id);
    this.selectionChange.emit(element.id);
  }

  clearSelection(): void {
    this.selected.set(null);
    this.selectionChange.emit(null);
  }

  onPointerDown(event: PointerEvent, element: VisualElement, mode: 'move' | 'resize'): void {
    if (this.readOnly) return;
    event.preventDefault();
    event.stopPropagation();
    const pageElement = this.host.nativeElement.querySelector<HTMLElement>('.doctpl-canvas-page');
    if (!pageElement) return;
    this.selected.set(element.id);
    this.selectionChange.emit(element.id);
    this.dragging = {
      elementId: element.id,
      mode,
      startX: event.clientX,
      startY: event.clientY,
      originX: element.xMm,
      originY: element.yMm,
      originW: element.widthMm,
      originH: element.heightMm,
      pageWidthPx: pageElement.getBoundingClientRect().width,
      pageWidthMm: this.page()?.widthMm ?? 210,
    };
    (event.target as HTMLElement).setPointerCapture?.(event.pointerId);
    const move = (moveEvent: PointerEvent) => this.onPointerMove(moveEvent);
    const up = (upEvent: PointerEvent) => {
      document.removeEventListener('pointermove', move);
      document.removeEventListener('pointerup', up);
      this.onPointerUp(upEvent);
    };
    document.addEventListener('pointermove', move);
    document.addEventListener('pointerup', up);
  }

  private onPointerMove(event: PointerEvent): void {
    const drag = this.dragging;
    const layout = this.working();
    if (!drag || !layout) return;
    const mmPerPx = drag.pageWidthMm / drag.pageWidthPx;
    const dx = (event.clientX - drag.startX) * mmPerPx;
    const dy = (event.clientY - drag.startY) * mmPerPx;
    const element = this.findElement(layout, drag.elementId);
    if (!element) return;
    if (drag.mode === 'move') {
      element.xMm = Math.max(0, this.round(drag.originX + dx));
      element.yMm = Math.max(0, this.round(drag.originY + dy));
    } else {
      element.widthMm = Math.max(10, this.round(drag.originW + dx));
      element.heightMm = Math.max(4, this.round(drag.originH + dy));
    }
    this.working.set({ ...layout, bands: [...layout.bands] });
  }

  private onPointerUp(event: PointerEvent): void {
    if (!this.dragging) return;
    this.dragging = null;
    if (this.working()) {
      this.layoutChange.emit(structuredClone(this.working()!));
    }
  }

  deleteSelected(): void {
    const layout = this.working();
    const id = this.selected();
    if (!layout || !id) return;
    for (const band of layout.bands) {
      band.elements = band.elements.filter((element) => element.id !== id);
    }
    this.working.set({ ...layout, bands: [...layout.bands] });
    this.selected.set(null);
    this.selectionChange.emit(null);
    this.layoutChange.emit(structuredClone(this.working()!));
  }

  updateSelected(patch: Partial<VisualElement>): void {
    const layout = this.working();
    const id = this.selected();
    if (!layout || !id) return;
    const element = this.findElement(layout, id);
    if (!element) return;
    Object.assign(element, patch);
    this.working.set({ ...layout, bands: [...layout.bands] });
    this.layoutChange.emit(structuredClone(this.working()!));
  }

  selectedElement(): VisualElement | null {
    const layout = this.working();
    return layout && this.selected() ? this.findElement(layout, this.selected()!) : null;
  }

  private findElement(layout: VisualLayout, id: string): VisualElement | null {
    for (const band of layout.bands) {
      const found = band.elements.find((element) => element.id === id);
      if (found) return found;
    }
    return null;
  }

  private createElement(type: VisualElementType, x: number, y: number): VisualElement {
    const id = `el-${Date.now()}-${Math.round(Math.random() * 9999)}`;
    const base: VisualElement = {
      id,
      type,
      xMm: this.round(Math.max(0, x)),
      yMm: this.round(Math.max(0, y)),
      widthMm: 60,
      heightMm: 10,
      fontSizePt: 11,
      align: 'left',
    };
    switch (type) {
      case 'TEXT':
        return { ...base, text: 'Nội dung văn bản', widthMm: 100, heightMm: 10, fontSizePt: 11 };
      case 'FIELD':
        return { ...base, label: 'Trường dữ liệu', binding: '{{employee.full_name}}', widthMm: 90, heightMm: 12 };
      case 'TABLE':
        return {
          ...base,
          binding: '',
          widthMm: 182,
          heightMm: 40,
          headerRepeat: true,
          showHeader: true,
          rowHeightMm: 7,
          columns: [
            { field: 'item', label: 'Nội dung', widthMm: 92, align: 'left' },
            { field: 'qty', label: 'SL', widthMm: 30, align: 'center' },
            { field: 'amount', label: 'Thành tiền', widthMm: 60, align: 'right', format: 'formatCurrency' },
          ],
        };
      case 'SIGNATURE':
        return {
          ...base,
          widthMm: 182,
          heightMm: 34,
          keepTogether: true,
          columns: [
            { title: 'NGƯỜI LẬP', subtitle: 'Ký, ghi rõ họ tên' },
            { title: 'NGƯỜI DUYỆT', subtitle: 'Ký, ghi rõ họ tên' },
          ],
        };
      case 'BARCODE':
        return { ...base, binding: '{{doc.code}}', symbology: 'QR', widthMm: 24, heightMm: 24 };
      case 'IMAGE':
        return { ...base, binding: '{{org.logo_url}}', widthMm: 32, heightMm: 20 };
      case 'LINE':
        return { ...base, widthMm: 182, heightMm: 1 };
      case 'PAGE_BREAK':
        return { ...base, widthMm: 182, heightMm: 2 };
      default:
        return { ...base, text: 'Nội dung' };
    }
  }

  private round(value: number): number {
    return Math.round(value * 10) / 10;
  }
}
