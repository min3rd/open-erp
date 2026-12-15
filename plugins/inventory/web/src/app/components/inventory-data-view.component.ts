import { ChangeDetectionStrategy, Component, inject, input, output } from '@angular/core';
import { CommonModule } from '@angular/common';
import { FormsModule } from '@angular/forms';
import {
  BadgeComponent,
  ColorVariant,
  ContextMenuItem,
  I18nService,
  IconComponent,
  IconName,
  PaginationComponent,
  TableColumn,
  TableColumnsComponent,
  TableComponent,
  TranslatePipe,
} from '@shared';
import { InventoryColumn, InventoryScreenConfig } from '../core/inventory-screen-configs';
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
 * One shared data view for every inventory screen: compact toolbar, sticky
 * header/footer table (only tbody scrolls), column chooser (hide/reorder),
 * context-menu resolver, pagination and route-bound filter/tab controls.
 */
@Component({
  selector: 'app-inventory-data-view',
  standalone: true,
  imports: [
    CommonModule,
    FormsModule,
    TableComponent,
    TableColumnsComponent,
    PaginationComponent,
    BadgeComponent,
    IconComponent,
    TranslatePipe,
  ],
  changeDetection: ChangeDetectionStrategy.OnPush,
  templateUrl: './inventory-data-view.component.html',
})
export class InventoryDataViewComponent {
  private i18n = inject(I18nService);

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

  readonly Icon = IconName;
  readonly pageSizeSelectId = '';

  filterValue(key: string): string {
    return this.filterValues()[key] ?? '';
  }

  isChecked(key: string): boolean {
    return this.filterValue(key) === 'true';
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

  rowElementId(row: any, index: number): string {
    const idKey = this.config().rowIdKey;
    const direct = row?.[idKey];
    const composite = direct ?? `${row?.['warehouse_id'] ?? ''}-${row?.['sku_id'] ?? ''}`;
    return `${this.tableId()}-row-${slug(String(composite || `empty-${index}`))}`;
  }

  rowActionId(row: any, suffix: string): string {
    const direct = row?.[this.config().rowIdKey];
    const key = direct ?? `${row?.['warehouse_id'] ?? ''}-${row?.['sku_id'] ?? ''}`;
    return `${this.hostId()}-row-${suffix}-${slug(String(key || 'unknown'))}`;
  }

  columnOptionId(key: string, role: string): string {
    return `${this.hostId()}-columns-${key}-${role}`;
  }

  tableColumns(): TableColumn[] {
    return [...this.columns(), { key: 'actions', labelKey: 'COMMON_ACTIONS', align: 'right', width: '5rem' }];
  }

  firstActionKey(): string | null {
    return this.config().actions[0]?.key ?? null;
  }

  firstActionLabel(): string {
    return this.config().actions[0]?.labelKey ?? 'COMMON_VIEW_DETAIL';
  }
}
