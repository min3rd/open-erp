import { ChangeDetectionStrategy, Component, computed, inject, input, output } from '@angular/core';
import { CommonModule } from '@angular/common';
import {
  BadgeComponent,
  ColorVariant,
  ContextMenuService,
  ContextMenuItem,
  I18nService,
  IconComponent,
  IconName,
  PaginationComponent,
  SelectOption,
  SharpButtonComponent,
  SharpInputComponent,
  SharpSelectComponent,
  SharpToggleComponent,
  TabItem,
  TabStripComponent,
  TableColumn,
  TableColumnsComponent,
  TableComponent,
  TranslatePipe,
} from '@shared';
import {
  InventoryActionDef,
  InventoryColumn,
  InventoryFilter,
  InventoryScreenConfig,
} from '../core/inventory-screen-configs';
import { enumKey, formatDate, formatQty, statusVariant } from '../core/inventory-display.util';

export interface InventoryFilterChange {
  key: string;
  value: string;
}

/** ASCII kebab-case key for a stable DOM id (never uses display text). */
function slug(value: string): string {
  return value.replace(/[^A-Za-z0-9_-]+/g, '-').replace(/^-+|-+$/g, '') || 'unknown';
}

/**
 * One shared data view for every inventory screen: compact header, shared
 * filter controls, route-backed tabs, sticky header/footer table (only tbody
 * scrolls), column chooser (hide/reorder), context menu, and pagination.
 */
@Component({
  selector: 'app-inventory-data-view',
  standalone: true,
  imports: [
    CommonModule,
    TableComponent,
    TableColumnsComponent,
    PaginationComponent,
    BadgeComponent,
    IconComponent,
    SharpButtonComponent,
    SharpInputComponent,
    SharpSelectComponent,
    SharpToggleComponent,
    TabStripComponent,
    TranslatePipe,
  ],
  changeDetection: ChangeDetectionStrategy.OnPush,
  templateUrl: './inventory-data-view.component.html',
})
export class InventoryDataViewComponent {
  private i18n = inject(I18nService);
  private contextMenu = inject(ContextMenuService);

  readonly hostId = input.required<string>();
  readonly tableId = input.required<string>();
  readonly config = input.required<InventoryScreenConfig>();
  readonly columns = input<InventoryColumn[]>([]);
  readonly rows = input<unknown[]>([]);
  readonly loading = input(false);
  readonly emptyKey = input('COMMON_NO_DATA');
  readonly page = input(0);
  readonly size = input(20);
  readonly pageSizeOptions = input<number[]>([20, 50, 100, 200]);
  readonly totalItems = input(0);
  readonly totalPages = input(0);
  readonly sortField = input<string | null>(null);
  readonly sortDirection = input<'asc' | 'desc'>('asc');
  readonly filterValues = input<Record<string, string>>({});
  readonly activeView = input('');
  readonly columnOrder = input<string[]>([]);
  readonly hiddenColumns = input<string[]>([]);
  readonly contextMenuResolver = input<((row: any, index: number) => ContextMenuItem[]) | null>(null);
  /** Period drawer reuses the toolbar action ids for its submit buttons; hide the toolbar copies while open. */
  readonly hideActions = input(false);

  readonly filterChange = output<InventoryFilterChange>();
  readonly sortChange = output<{ field: string; direction: 'asc' | 'desc' }>();
  readonly pageChange = output<number>();
  readonly sizeChange = output<number>();
  readonly orderChange = output<string[]>();
  readonly hiddenChange = output<string[]>();
  readonly columnsReset = output<void>();
  readonly actionClick = output<string>();
  readonly rowActionClick = output<{ action: string; row: any }>();
  readonly viewChange = output<string>();
  readonly refresh = output<void>();

  readonly tabItems = computed<TabItem[]>(() =>
    (this.config().tabs ?? []).map((tab) => ({ id: tab.value || tab.key, labelKey: tab.labelKey })),
  );
  readonly activeTabId = computed(() => this.activeView() || this.tabItems()[0]?.id || '');

  filterValue(key: string): string {
    return this.filterValues()[key] ?? '';
  }

  isChecked(key: string): boolean {
    return this.filterValue(key) === 'true';
  }

  optionsFor(filter: InventoryFilter): SelectOption[] {
    return (filter.options ?? []).map((option) => ({ value: option.value, labelKey: option.labelKey }));
  }

  onTextInput(key: string, value: string): void {
    this.filterChange.emit({ key, value });
  }

  onToggle(key: string, checked: boolean): void {
    this.filterChange.emit({ key, value: checked ? 'true' : '' });
  }

  onSelect(key: string, value: string): void {
    this.filterChange.emit({ key, value });
  }

  /** Rendered value is always i18n-backed for enums and interpolated params. */
  cellText(row: any, column: TableColumn): string {
    const key = (column as { valueKey?: string }).valueKey ?? column.key;
    const raw = row?.[key];
    if (raw === null || raw === undefined || raw === '') {
      return '';
    }
    const hint = (column as { cellType?: string }).cellType ?? 'text';
    if (hint === 'number') {
      return formatQty(raw);
    }
    if (hint === 'date') {
      return formatDate(raw);
    }
    if (hint === 'bool') {
      return this.i18n.t(raw === true || raw === 'true' ? 'COMMON_YES' : 'COMMON_NO');
    }
    const prefix = (column as { enumPrefix?: string }).enumPrefix;
    if (prefix) {
      return this.i18n.t(enumKey(prefix, raw) || String(raw));
    }
    return String(raw);
  }

  badgeVariant(row: any, column: TableColumn): ColorVariant {
    return statusVariant(row?.[column.key]);
  }

  /** Business-key slug shared by row/cell/action IDs (no index when a key exists). */
  rowKey(row: any, index: number): string {
    const idKey = this.config().rowIdKey;
    const direct = row?.[idKey];
    const composite = direct ?? `${row?.['warehouse_id'] ?? ''}-${row?.['sku_id'] ?? ''}`;
    const key = String(composite ?? '');
    return key && key !== '-' ? slug(key) : `unknown-${index}`;
  }

  rowElementId(row: any, index: number): string {
    return `${this.tableId()}-row-${this.rowKey(row, index)}`;
  }

  cellId(row: any, index: number, columnKey: string): string {
    return `${this.tableId()}-cell-${columnKey}-${this.rowKey(row, index)}`;
  }

  badgeId(row: any, index: number, columnKey: string): string {
    return `${this.tableId()}-badge-${columnKey}-${this.rowKey(row, index)}`;
  }

  rowActionId(row: any, index: number, suffix: string): string {
    return `${this.hostId()}-row-${suffix}-${this.rowKey(row, index)}`;
  }

  tableColumns(): TableColumn[] {
    return [...this.columns(), { key: 'actions', labelKey: 'COMMON_ACTIONS', align: 'right', width: '7rem' }];
  }

  firstActionKey(): string | null {
    return this.config().actions[0]?.key ?? null;
  }

  firstActionLabel(): string {
    return this.config().actions[0]?.labelKey ?? 'COMMON_VIEW_DETAIL';
  }

  actionVariant(action: InventoryActionDef): ColorVariant {
    if (action.key === 'create' || action.key === 'close') {
      return ColorVariant.PRIMARY;
    }
    return ColorVariant.OUTLINE;
  }

  actionIcon(action: InventoryActionDef): string {
    switch (action.key) {
      case 'create':
        return IconName.PLUS;
      case 'audit':
        return IconName.CLOCK;
      case 'export':
        return IconName.DOWNLOAD;
      case 'close':
      case 'unlock':
        return IconName.LOCK;
      default:
        return IconName.LIST;
    }
  }

  /** Mobile/desktop fallback for right-click: opens the same resolved menu. */
  openRowMenu(event: MouseEvent, row: any, index: number): void {
    const resolver = this.contextMenuResolver();
    if (!resolver) {
      return;
    }
    event.preventDefault();
    event.stopPropagation();
    const target = ((event.target as HTMLElement | null)?.closest('button')
      ?? event.currentTarget ?? event.target) as HTMLElement | null;
    const rect = target?.getBoundingClientRect();
    const x = Math.min(rect?.left ?? 8, Math.max(8, window.innerWidth - 16));
    const y = Math.min(rect?.bottom ?? 8, Math.max(8, window.innerHeight - 16));
    this.contextMenu.open({
      x,
      y,
      items: resolver(row, index),
      ariaLabelKey: 'COMMON_CONTEXT_MENU',
      trigger: target,
    });
  }
}
