import { CommonModule } from '@angular/common';
import { Component, computed, effect, input, signal } from '@angular/core';
import QRCode from 'qrcode';
import { TranslatePipe } from '@shared';
import { VisualBand, VisualElement, VisualLayout } from '../models/doctpl.model';
import { renderTemplate } from '../services/merge.util';

@Component({
  selector: 'app-doctpl-preview',
  standalone: true,
  imports: [CommonModule, TranslatePipe],
  templateUrl: './preview-renderer.component.html',
})
export class PreviewRendererComponent {
  layout = input<VisualLayout | null>(null);
  context = input<Record<string, unknown>>({});
  zoom = input<number>(75);
  watermark = input<string>('');

  readonly qrImages = signal<Record<string, string>>({});

  readonly page = computed(() => this.layout()?.page ?? {
    preset: 'A4', widthMm: 210, heightMm: 297, orientation: 'portrait',
    marginMm: { top: 14, right: 14, bottom: 14, left: 14 },
  });

  readonly header = computed(() => this.band('HEADER'));
  readonly body = computed(() => this.band('BODY'));
  readonly footer = computed(() => this.band('FOOTER'));
  readonly bodyTopMm = computed(() =>
    this.page().marginMm.top + (this.header()?.heightMm ?? 0));
  readonly footerBottomMm = computed(() =>
    this.page().marginMm.bottom);
  readonly contentHeightMm = computed(() =>
    this.page().heightMm - this.bodyTopMm() - this.page().marginMm.bottom - (this.footer()?.heightMm ?? 0));
  readonly scaledWidthMm = computed(() => this.page().widthMm * this.zoom() / 100);
  readonly scaledHeightMm = computed(() => this.page().heightMm * this.zoom() / 100);

  constructor() {
    effect(() => {
      const layout = this.layout();
      const context = this.context();
      if (!layout) return;
      const codes = this.barcodeElements(layout);
      codes.forEach((element) => {
        const value = renderTemplate(element.binding ?? '', context, 1, 1);
        if (!value) return;
        void QRCode.toDataURL(value, { margin: 1, width: 220 })
          .then((url) => {
            this.qrImages.update((map) => ({ ...map, [element.id]: url }));
          })
          .catch(() => undefined);
      });
    });
  }

  band(type: VisualBand['type']): VisualBand | null {
    return this.layout()?.bands?.find((band) => band.type === type) ?? null;
  }

  elements(band: VisualBand | null): VisualElement[] {
    return [...(band?.elements ?? [])].sort((left, right) => left.yMm - right.yMm);
  }

  render(element: VisualElement): string {
    const context = this.context();
    if (element.type === 'FIELD') {
      return renderTemplate(element.binding ?? '', context, 1, 1);
    }
    return renderTemplate(element.text ?? '', context, 1, 1);
  }

  styleFor(element: VisualElement): Record<string, string> {
    const color = element.color || '#111827';
    return {
      left: `${element.xMm}mm`,
      top: `${element.yMm}mm`,
      width: `${Math.max(element.widthMm, 4)}mm`,
      height: `${Math.max(element.heightMm, 2)}mm`,
      'font-size': `${element.fontSizePt ?? 10}pt`,
      color,
      'font-weight': element.bold ? '700' : '400',
      'font-style': element.italic ? 'italic' : 'normal',
      'text-align': element.align ?? 'left',
    };
  }

  tableStyle(element: VisualElement): Record<string, string> {
    return {
      left: `${element.xMm}mm`,
      top: `${element.yMm}mm`,
      width: `${element.widthMm}mm`,
    };
  }

  columnWidth(element: VisualElement, column: Record<string, unknown>): string {
    return `${Number(column['widthMm'] ?? 30)}mm`;
  }

  tableRows(element: VisualElement): Record<string, unknown>[] {
    const value = (this.context() as Record<string, unknown>)[element.binding ?? ''];
    return Array.isArray(value) ? value as Record<string, unknown>[] : [];
  }

  cellValue(element: VisualElement, row: Record<string, unknown>, column: Record<string, unknown>): string {
    const field = String(column['field'] ?? '');
    const format = String(column['format'] ?? '');
    return renderTemplate(`{{${field}${format ? ` | ${format}` : ''}}}`, row, 1, 1);
  }

  signatureColumns(element: VisualElement): Array<{ title: string; subtitle: string }> {
    const columns = element.columns;
    if (!Array.isArray(columns)) return [];
    return (columns as unknown as Array<Record<string, unknown>>).map((column) => ({
      title: renderTemplate(String(column['title'] ?? ''), this.context(), 1, 1),
      subtitle: renderTemplate(String(column['subtitle'] ?? ''), this.context(), 1, 1),
    }));
  }

  qrFor(element: VisualElement): string | null {
    return this.qrImages()[element.id] ?? null;
  }

  private barcodeElements(layout: VisualLayout): VisualElement[] {
    const result: VisualElement[] = [];
    for (const band of layout.bands ?? []) {
      for (const element of band.elements ?? []) {
        if (element.type === 'BARCODE' && (element.symbology === 'QR' || element.symbology === 'VIETQR')) {
          result.push(element);
        }
      }
    }
    return result;
  }
}
