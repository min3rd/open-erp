import { CommonModule, DatePipe } from '@angular/common';
import { ChangeDetectionStrategy, Component, inject, input, output, signal } from '@angular/core';
import {
  BadgeComponent,
  ColorVariant,
  I18nService,
  IconComponent,
  PaginationComponent,
  SharpButtonComponent,
  SharpInputComponent,
  SkeletonComponent,
  TranslatePipe,
} from '@shared';
import { AccColumnDef, AccScreenDef } from '../core/accounting-screen-configs';
import { formatMoney, statusBadgeVariant, statusLabel } from '../core/accounting-display.util';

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
  readonly pageSizes = [20, 50, 100, 200];

  readonly pageChange = output<number>();
  readonly sizeChange = output<number>();
  readonly searchChange = output<string>();
  readonly rowAction = output<{ row: Record<string, any>; action: string }>();
  readonly rowContext = output<{ event: MouseEvent; row: Record<string, any> }>();

  readonly hiddenCols = signal<Set<string>>(new Set());
  readonly showColPicker = signal(false);
  readonly sortKey = signal<string>('');
  readonly sortDir = signal<'asc' | 'desc'>('asc');

  visibleCols(): AccColumnDef[] {
    const hidden = this.hiddenCols();
    return this.screen().columns.filter((c) => !hidden.has(c.key));
  }

  toggleCol(key: string): void {
    const next = new Set(this.hiddenCols());
    if (next.has(key)) next.delete(key);
    else if (this.screen().columns.length - next.size > 1) next.add(key);
    this.hiddenCols.set(next);
  }

  sortedRows(): Record<string, any>[] {
    const q = this.searchQuery().trim().toLowerCase();
    let list = [...this.rows()];
    if (q) {
      list = list.filter((row) =>
        Object.values(row).some((val) => val !== null && val !== undefined && String(val).toLowerCase().includes(q)),
      );
    }
    const k = this.sortKey();
    if (!k) return list;
    const mul = this.sortDir() === 'asc' ? 1 : -1;
    return list.sort((a, b) => String(a[k] ?? '').localeCompare(String(b[k] ?? '')) * mul);
  }

  toggleSort(key: string): void {
    if (this.sortKey() === key) {
      this.sortDir.set(this.sortDir() === 'asc' ? 'desc' : 'asc');
    } else {
      this.sortKey.set(key);
      this.sortDir.set('asc');
    }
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
