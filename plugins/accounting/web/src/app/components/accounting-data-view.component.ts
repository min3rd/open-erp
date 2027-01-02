import { CommonModule, DatePipe } from '@angular/common';
import { ChangeDetectionStrategy, Component, effect, inject, input, output, signal } from '@angular/core';
import {
  BadgeComponent,
  ColorVariant,
  I18nService,
  IconComponent,
  PaginationComponent,
  SelectOption,
  SharpButtonComponent,
  SharpInputComponent,
  SharpSelectComponent,
  SkeletonComponent,
  TranslatePipe,
} from '@shared';
import { AccColumnDef, AccScreenDef } from '../core/accounting-screen-configs';
import { formatMoney, statusBadgeVariant, statusLabel } from '../core/accounting-display.util';
import { openInOfficeWebApp } from '../core/accounting-office-helper';

@Component({
  selector: 'app-accounting-data-view',
  standalone: true,
  imports: [
    CommonModule,
    DatePipe,
    TranslatePipe,
    BadgeComponent,
    IconComponent,
    SharpButtonComponent,
    SharpInputComponent,
    SharpSelectComponent,
    SkeletonComponent,
    PaginationComponent,
  ],
  changeDetection: ChangeDetectionStrategy.OnPush,
  templateUrl: './accounting-data-view.component.html',
})
export class AccountingDataViewComponent {
  private i18n = inject(I18nService);

  readonly screen = input.required<AccScreenDef>();
  readonly rows = input<Record<string, any>[]>([]);
  readonly loading = input<boolean>(false);
  readonly totalItems = input<number>(0);
  readonly page = input<number>(0);
  readonly size = input<number>(100);
  readonly searchQuery = input<string>('');
  readonly statusFilter = input<string>('');
  readonly statusOptions = input<SelectOption[]>([]);
  readonly officeExportUrl = input<string>('');
  readonly officeExportFileName = input<string>('');
  readonly pageSizes = [20, 50, 100, 200];

  readonly pageChange = output<number>();
  readonly sizeChange = output<number>();
  readonly searchChange = output<string>();
  readonly statusChange = output<string>();
  readonly rowAction = output<{ row: Record<string, any>; action: string }>();
  readonly rowContext = output<{ event: MouseEvent; row: Record<string, any> }>();

  readonly hiddenCols = signal<Set<string>>(new Set());
  readonly colOrder = signal<string[]>([]);
  readonly showColPicker = signal(false);
  readonly sortKey = signal<string>('');
  readonly sortDir = signal<'asc' | 'desc'>('asc');

  constructor() {
    effect(() => {
      const def = this.screen();
      this.colOrder.set(def.columns.map((c) => c.key));
      this.hiddenCols.set(new Set());
      this.showColPicker.set(false);
    });
  }

  orderedCols(): AccColumnDef[] {
    const defCols = this.screen().columns;
    const byKey = new Map(defCols.map((c) => [c.key, c]));
    const order = this.colOrder();
    const out: AccColumnDef[] = [];
    for (const k of order) {
      const col = byKey.get(k);
      if (col) out.push(col);
    }
    for (const c of defCols) {
      if (!out.some((x) => x.key === c.key)) out.push(c);
    }
    return out;
  }

  visibleCols(): AccColumnDef[] {
    const hidden = this.hiddenCols();
    return this.orderedCols().filter((c) => !hidden.has(c.key));
  }

  toggleCol(key: string): void {
    const next = new Set(this.hiddenCols());
    if (next.has(key)) next.delete(key);
    else if (this.screen().columns.length - next.size > 1) next.add(key);
    this.hiddenCols.set(next);
  }

  moveCol(key: string, delta: -1 | 1): void {
    const order = this.orderedCols().map((c) => c.key);
    const idx = order.indexOf(key);
    const target = idx + delta;
    if (idx < 0 || target < 0 || target >= order.length) return;
    [order[idx], order[target]] = [order[target], order[idx]];
    this.colOrder.set(order);
  }

  sortedRows(): Record<string, any>[] {
    const q = this.searchQuery().trim().toLowerCase();
    const st = this.statusFilter().trim().toUpperCase();
    const statusField = this.screen().statusField;
    let list = [...this.rows()];
    if (st && statusField) {
      list = list.filter((row) => String(row[statusField] ?? '').toUpperCase() === st);
    }
    if (q) {
      list = list.filter((row) =>
        Object.values(row).some((val) => val !== null && val !== undefined && String(val).toLowerCase().includes(q)),
      );
    }
    const k = this.sortKey();
    if (!k) return list;
    const mul = this.sortDir() === 'asc' ? 1 : -1;
    return list.sort((a, b) => {
      const av = a[k] ?? '';
      const bv = b[k] ?? '';
      if (typeof av === 'number' && typeof bv === 'number') return (av - bv) * mul;
      return String(av).localeCompare(String(bv)) * mul;
    });
  }

  toggleSort(key: string): void {
    if (this.sortKey() === key) {
      this.sortDir.set(this.sortDir() === 'asc' ? 'desc' : 'asc');
    } else {
      this.sortKey.set(key);
      this.sortDir.set('asc');
    }
  }

  openOfficeExport(): void {
    const url = this.officeExportUrl();
    const name = this.officeExportFileName();
    if (url && name) openInOfficeWebApp(url, name);
  }

  money(v: unknown): string { return formatMoney(v); }
  totalPagesCount(): number { return Math.max(1, Math.ceil(this.totalItems() / Math.max(1, this.size()))); }
  badgeVariant(v: unknown): ColorVariant { return statusBadgeVariant(v); }
  label(v: unknown): string { return statusLabel(this.i18n, v); }
  onCtx(event: MouseEvent, row: Record<string, any>): void {
    event.preventDefault();
    this.rowContext.emit({ event, row });
  }
}
