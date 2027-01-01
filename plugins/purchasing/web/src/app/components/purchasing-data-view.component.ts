import {
  ChangeDetectionStrategy,
  Component,
  computed,
  effect,
  inject,
  input,
  output,
  signal,
} from '@angular/core';
import { CommonModule } from '@angular/common';
import {
  BadgeComponent,
  ContextMenuItem,
  ContextMenuService,
  FilterFieldComponent,
  FilterToolbarComponent,
  I18nService,
  IconComponent,
  PageHeaderComponent,
  PaginationComponent,
  SelectOption,
  SharpButtonComponent,
  SharpInputComponent,
  SharpSelectComponent,
  TabItem,
  TabStripComponent,
  TableColumn,
  TableColumnOption,
  TableColumnsComponent,
  TableComponent,
  TranslatePipe,
} from '@shared';
import {
  PurchasingColumnDef,
  PurchasingScreenDef,
  toSelectOptions,
} from '../core/purchasing-screen-configs';
import {
  formatDate,
  formatMoney,
  formatPct,
  statusBadgeVariant,
  statusLabel,
} from '../core/purchasing-display.util';

@Component({
  selector: 'app-purchasing-data-view',
  standalone: true,
  imports: [
    CommonModule,
    PageHeaderComponent,
    SharpButtonComponent,
    SharpInputComponent,
    SharpSelectComponent,
    FilterToolbarComponent,
    FilterFieldComponent,
    TabStripComponent,
    TableComponent,
    TableColumnsComponent,
    PaginationComponent,
    BadgeComponent,
    IconComponent,
    TranslatePipe,
  ],
  changeDetection: ChangeDetectionStrategy.OnPush,
  templateUrl: './purchasing-data-view.component.html',
})
export class PurchasingDataViewComponent {
  private i18n = inject(I18nService);
  private contextMenu = inject(ContextMenuService);

  readonly screen = input.required<PurchasingScreenDef>();
  readonly rows = input<any[]>([]);
  readonly loading = input(false);
  readonly errorText = input('');
  readonly toastText = input('');
  readonly activeTab = input('');
  readonly searchValue = input('');
  readonly statusValue = input('');
  readonly page = input(0);
  readonly size = input(100);
  readonly totalItems = input(0);
  readonly sortField = input<string | null>(null);
  readonly sortDirection = input<'asc' | 'desc'>('asc');
  readonly primaryActionLabelKey = input('');
  readonly contextMenuBuilder = input<((row: any) => ContextMenuItem[]) | null>(null);

  readonly tabChange = output<string>();
  readonly searchChange = output<string>();
  readonly statusChange = output<string>();
  readonly clearFilters = output<void>();
  readonly pageChange = output<number>();
  readonly sizeChange = output<number>();
  readonly sortChange = output<{ field: string; direction: 'asc' | 'desc' }>();
  readonly refreshClick = output<void>();
  readonly createClick = output<void>();
  readonly rowClick = output<any>();
  readonly primaryActionClick = output<any>();
  readonly toastClose = output<void>();

  readonly filtersOpen = signal(false);
  readonly columnOrder = signal<string[]>([]);
  readonly hiddenColumns = signal<string[]>([]);

  readonly activeColumns = computed<PurchasingColumnDef[]>(() => {
    const def = this.screen();
    const tab = this.activeTab();
    if (tab && def.tabColumns?.[tab]) {
      return def.tabColumns[tab];
    }
    return def.columns;
  });

  readonly orderedColumns = computed<PurchasingColumnDef[]>(() => {
    const cols = this.activeColumns();
    const order = this.columnOrder();
    if (!order.length) {
      return cols;
    }
    const map = new Map(cols.map((c) => [c.key, c]));
    const result: PurchasingColumnDef[] = [];
    for (const key of order) {
      const col = map.get(key);
      if (col) {
        result.push(col);
        map.delete(key);
      }
    }
    return [...result, ...map.values()];
  });

  readonly visibleColumns = computed<PurchasingColumnDef[]>(() => {
    const hidden = new Set(this.hiddenColumns());
    return this.orderedColumns().filter((c) => !hidden.has(c.key));
  });

  readonly columnOptions = computed<TableColumnOption[]>(() =>
    this.activeColumns().map((c) => ({
      key: c.key,
      labelKey: c.labelKey,
      required: c.key === this.screen().codeField,
    })),
  );

  readonly tableColumns = computed<TableColumn[]>(() => [
    ...this.visibleColumns().map((c) => ({
      key: c.key,
      labelKey: c.labelKey,
      align: c.align,
      sortable: c.sortable,
      mono: c.type === 'code',
    })),
    { key: 'actions', labelKey: 'PUR_COMMON_ACTIONS', align: 'right' as const },
  ]);

  readonly tabItems = computed<TabItem[]>(() =>
    (this.screen().tabs ?? []).map((t) => ({ id: t.id, labelKey: t.labelKey })),
  );

  readonly statusSelectOptions = computed<SelectOption[]>(() => {
    const opts = this.screen().statusOptions;
    if (!opts?.length) {
      return [];
    }
    return toSelectOptions(opts, (k) => this.i18n.t(k), this.i18n.t('PUR_COMMON_ALL'));
  });

  readonly activeFilterCount = computed(() => {
    let count = 0;
    if (this.searchValue().trim()) {
      count += 1;
    }
    if (this.statusValue().trim()) {
      count += 1;
    }
    return count;
  });

  readonly hasFilters = computed(
    () => Boolean(this.screen().showSearch || (this.screen().statusOptions?.length ?? 0) > 0),
  );

  readonly totalPages = computed(() => {
    const total = this.totalItems();
    const s = Math.max(this.size(), 1);
    return Math.max(1, Math.ceil(total / s));
  });

  constructor() {
    effect(() => {
      // Reset column overrides when switching screens or tabs.
      this.screen().key;
      this.activeTab();
      this.columnOrder.set([]);
      this.hiddenColumns.set([]);
    });
  }

  rowKey(row: any, index: number): string {
    return String(row?.id ?? row?.[this.screen().codeField] ?? index);
  }

  cellText(row: any, col: PurchasingColumnDef): string {
    if (col.format === 'serial_no') {
      const serial = row?.invoice_series ?? row?.invoice_serial ?? '';
      const no = row?.invoice_number ?? row?.invoice_no ?? '';
      return serial || no ? `${serial} / ${no}` : '—';
    }
    if (col.format === 'score_grade') {
      const score = row?.latest_score;
      const grade = row?.score_grade ?? row?.latest_grade;
      if (score == null && !grade) {
        return '—';
      }
      return grade ? `${score ?? '—'} (${grade})` : String(score);
    }
    if (col.format === 'effective_range') {
      return `${formatDate(row?.valid_from ?? row?.effective_from)} → ${formatDate(row?.valid_to ?? row?.effective_to)}`;
    }
    if (col.format === 'tiers_count') {
      return String(row?.tiers?.length ?? 0);
    }
    if (col.format === 'lines_count') {
      return String(row?.lines?.length ?? 0);
    }
    if (col.format === 'code_name_dept') {
      return String(row?.department_name ?? row?.department_code ?? row?.department_id ?? '—');
    }

    const val = row?.[col.key];
    if (col.type === 'money') {
      return formatMoney(val);
    }
    if (col.type === 'pct') {
      return formatPct(val);
    }
    if (col.type === 'date') {
      return formatDate(val);
    }
    if (col.type === 'enum' || col.type === 'badge') {
      return statusLabel(this.i18n, val);
    }
    if (col.type === 'bool-hold') {
      return val ? this.i18n.t('PUR_SUP_HOLD_BADGE') : '';
    }
    if (val == null || val === '') {
      return '—';
    }
    return String(val);
  }

  badgeVariantFor(row: any, col: PurchasingColumnDef) {
    if (col.type === 'bool-hold') {
      return statusBadgeVariant(row?.[col.key] ? 'PENDING_APPROVAL' : '');
    }
    return statusBadgeVariant(row?.[col.key]);
  }

  resetColumns(): void {
    this.columnOrder.set([]);
    this.hiddenColumns.set([]);
  }

  contextMenuResolver(): ((row: any, index: number) => ContextMenuItem[]) | null {
    const builder = this.contextMenuBuilder();
    if (!builder) {
      return null;
    }
    return (row: any) => builder(row);
  }

  onRowPrimaryClick(event: MouseEvent, row: any): void {
    event.stopPropagation();
    this.primaryActionClick.emit(row);
  }

  openRowMenu(event: MouseEvent, row: any): void {
    event.stopPropagation();
    const builder = this.contextMenuBuilder();
    if (!builder) {
      return;
    }
    const items = builder(row);
    if (!items.length) {
      return;
    }
    const trigger = event.currentTarget as HTMLElement;
    const rect = trigger.getBoundingClientRect();
    this.contextMenu.open({
      x: rect.left,
      y: rect.bottom,
      items,
      ariaLabelKey: 'COMMON_CONTEXT_MENU',
      trigger,
      panelId: `${this.screen().entityPrefix}-context-menu`,
    });
  }
}
