import {
  afterRenderEffect,
  ChangeDetectionStrategy,
  Component,
  computed,
  ElementRef,
  inject,
  input,
  output,
} from '@angular/core';
import { CommonModule } from '@angular/common';
import {
  BadgeComponent,
  ColorVariant,
  ContextMenuService,
  ContextMenuItem,
  DateFieldComponent,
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
  TabGroup,
  TabStripComponent,
  TableColumn,
  TableColumnsComponent,
  TableComponent,
  TranslatePipe,
  entityLabel,
  FilterFieldComponent,
  FilterToolbarComponent,
  PageHeaderComponent
} from '@shared';
import {
  InventoryActionDef,
  InventoryColumn,
  InventoryFilter,
  InventoryScreenConfig,
} from '../core/inventory-screen-configs';
import { InventoryPermissionService } from '../core/inventory-permission.service';
import {
  enumKey,
  formatDate,
  formatDateOnly,
  formatQty,
  hasUuid,
  statusVariant,
} from '../core/inventory-display.util';
import { InventoryWarehousePickerComponent } from './inventory-warehouse-picker.component';
import { InventorySkuPickerComponent } from './inventory-sku-picker.component';

export interface InventoryFilterChange {
  key: string;
  value: string;
}

export interface RowPrimaryAction {
  action: string;
  labelKey: string;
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
    DateFieldComponent,
    InventoryWarehousePickerComponent,
    InventorySkuPickerComponent,
    TranslatePipe,

    FilterFieldComponent,
    FilterToolbarComponent,
    PageHeaderComponent
  ],
  changeDetection: ChangeDetectionStrategy.OnPush,
  templateUrl: './inventory-data-view.component.html',
  // Single source of truth for the height chain (DES-UI 0.5 §11.1 #6):
  // the custom-element host itself must be a flex item that can shrink.
  host: { class: 'flex min-h-0 flex-1 flex-col' },
})
export class InventoryDataViewComponent {
  private i18n = inject(I18nService);
  private contextMenu = inject(ContextMenuService);
  private permission = inject(InventoryPermissionService);
  private readonly hostRef = inject(ElementRef<HTMLElement>);

  constructor() {
    afterRenderEffect(() => {
      this.config();
      this.page();
      this.size();
      this.totalItems();
      this.totalPages();
      const root = this.hostRef.nativeElement as HTMLElement;
      root.querySelectorAll<HTMLLabelElement>('app-pagination label:not([id])').forEach((label) => {
        const owner = label.closest('[id]') as HTMLElement | null;
        if (!owner?.id) {
          return;
        }
        label.id = `${owner.id}-size-label`;
        label.classList.add('inventory-filter-label');
      });
    });
  }

  readonly hostId = input.required<string>();
  readonly tableId = input.required<string>();
  readonly config = input.required<InventoryScreenConfig>();
  readonly columns = input<InventoryColumn[]>([]);
  readonly rows = input<unknown[]>([]);
  readonly loading = input(false);
  readonly emptyKey = input('COMMON_NO_DATA');
  readonly page = input(0);
  readonly size = input(100);
  readonly pageSizeOptions = input<number[]>([20, 50, 100, 200]);
  readonly totalItems = input(0);
  readonly totalPages = input(0);
  readonly sortField = input<string | null>(null);
  readonly sortDirection = input<'asc' | 'desc'>('asc');
  readonly filterValues = input<Record<string, string>>({});
  readonly filterOptions = input<Record<string, SelectOption[]>>({});
  readonly activeView = input('');
  readonly columnOrder = input<string[]>([]);
  readonly hiddenColumns = input<string[]>([]);
  readonly contextMenuResolver = input<((row: any, index: number) => ContextMenuItem[]) | null>(null);
  readonly rowPrimaryAction = input<((row: any) => RowPrimaryAction | null) | null>(null);
  /** Period drawer reuses the toolbar action ids for its submit buttons; hide the toolbar copies while open. */
  readonly hideActions = input(false);
  /** Mobile filter toolbar disclosure (default collapsed); mirrored to `?filters=1` by the host screen. */
  readonly filtersOpen = input(false);

  readonly filterChange = output<InventoryFilterChange>();
  readonly filtersToggle = output<void>();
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
  readonly tabGroups = computed<TabGroup[] | null>(() => {
    const key = this.config().key;
    const tabs = this.tabItems();
    if (!tabs.length) {
      return null;
    }
    if (key === 'lots') {
      return [{ id: 'lots', labelKey: 'inventory.lot.tab.group_lots', tabs }];
    }
    if (key === 'reports') {
      return [{ id: 'reports', labelKey: 'inventory.report.tab.group_reports', tabs }];
    }
    return null;
  });
  readonly activeTabId = computed(() => this.activeView() || this.tabItems()[0]?.id || '');

  /**
   * BUG-737: apply the URL/localStorage persisted column order and visibility
   * to the rendered table (header, cells and rows). Unknown/stale keys are
   * ignored and newly available columns are appended so nothing is lost.
   */
  readonly visibleColumns = computed<InventoryColumn[]>(() => {
    const base = this.columns();
    const byKey = new Map(base.map((column) => [column.key, column]));
    const ordered: InventoryColumn[] = [];
    const seen = new Set<string>();
    for (const key of this.columnOrder()) {
      const column = byKey.get(key);
      if (column && !seen.has(key)) {
        ordered.push(column);
        seen.add(key);
      }
    }
    for (const column of base) {
      if (!seen.has(column.key)) {
        ordered.push(column);
        seen.add(column.key);
      }
    }
    const hidden = new Set(this.hiddenColumns());
    return ordered.filter((column) => !hidden.has(column.key));
  });

  readonly subtitleText = computed(() =>
    this.i18n.t('inventory.common.list_subtitle', { title: this.i18n.t(this.config().titleKey) }),
  );

  /** 5 indicators summed from the already-loaded rows (page scope, tooltip honest). */
  readonly stockStats = computed(() => {
    if (this.config().key !== 'stock') {
      return [];
    }
    const fields = [
      { key: 'on_hand_qty', labelKey: 'inventory.stock.col.on_hand' },
      { key: 'reserved_qty', labelKey: 'inventory.stock.col.reserved' },
      { key: 'available_qty', labelKey: 'inventory.stock.col.available' },
      { key: 'in_transit_qty', labelKey: 'inventory.stock.col.in_transit' },
      { key: 'incoming_qty', labelKey: 'inventory.stock.col.incoming' },
    ];
    return fields.map((field) => {
      let sum = 0;
      for (const row of this.rows()) {
        const raw = (row as Record<string, unknown> | null)?.[field.key];
        const value = Number(raw);
        if (raw !== null && raw !== undefined && Number.isFinite(value)) {
          sum += value;
        }
      }
      return { ...field, value: formatQty(sum) };
    });
  });

  filterValue(key: string): string {
    return this.filterValues()[key] ?? '';
  }

  isChecked(key: string): boolean {
    const value = this.filterValue(key);
    return value === 'true' || value === '1';
  }

  filterVisible(filter: InventoryFilter): boolean {
    const rule = filter.visibleWhen;
    if (!rule) {
      return true;
    }
    const current = this.filterValue(rule.param);
    return rule.values.includes(current);
  }

  /** Number of visible filters carrying an active value (shown on the collapsed mobile toggle). */
  readonly activeFilterCount = computed(() => {
    const values = this.filterValues();
    return this.config().filters.filter((filter) => {
      if (!this.filterVisible(filter)) {
        return false;
      }
      if (filter.type === 'toggle') {
        const raw = (values[filter.key] ?? '').trim();
        return raw === 'true' || raw === '1';
      }
      return (values[filter.key] ?? '').trim().length > 0;
    }).length;
  });

  canAction(action: InventoryActionDef): boolean {
    return !action.requiresPermission || this.permission.has(action.requiresPermission);
  }

  optionsFor(filter: InventoryFilter): SelectOption[] {
    if (filter.type === 'select' && filter.key === 'branch') {
      return this.filterOptions()['branch'] ?? [{ value: '', labelKey: 'COMMON_ALL' }];
    }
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

  onWarehouseSelected(key: string, selection: { code: string }): void {
    this.filterChange.emit({ key, value: selection.code || '' });
  }

  onSkuSelected(key: string, selection: { skuCode: string }): void {
    this.filterChange.emit({ key, value: selection.skuCode || '' });
  }

  /** Rendered value is always i18n-backed for enums and interpolated params. */
  cellText(row: any, column: TableColumn): string {
    const typed = column as InventoryColumn;
    const key = typed.valueKey ?? column.key;
    const raw = row?.[key];
    if (raw === null || raw === undefined || raw === '') {
      if (typed.emptyKey) {
        return this.i18n.t(typed.emptyKey);
      }
      return '';
    }
    const hint = typed.cellType ?? 'text';
    if (hint === 'number') {
      return formatQty(raw);
    }
    if (hint === 'date') {
      return formatDate(raw);
    }
    if (hint === 'dateOnly') {
      return formatDateOnly(raw);
    }
    if (hint === 'bool') {
      return this.i18n.t(raw === true || raw === 'true' ? 'COMMON_YES' : 'COMMON_NO');
    }
    const prefix = typed.enumPrefix;
    if (prefix) {
      const translated = this.i18n.t(enumKey(prefix, raw));
      return translated === enumKey(prefix, raw) ? String(raw) : translated;
    }
    if (typeof raw === 'string' && hasUuid(raw)) {
      return this.i18n.t('inventory.audit.uuid_hidden');
    }
    return String(raw);
  }

  badgeVariant(row: any, column: TableColumn): ColorVariant {
    return statusVariant(row?.[column.key]);
  }

  /** `code_name` cell: code (mono) + optional name on a second line (BUG-763). */
  cellCodeText(row: any, column: TableColumn): string {
    const raw = row?.[column.key];
    if (raw === null || raw === undefined || String(raw).trim() === '') {
      return this.i18n.t('COMMON_EMPTY_VALUE');
    }
    return String(raw);
  }

  cellNameText(row: any, column: TableColumn): string {
    const typed = column as InventoryColumn;
    const nameKey = typed.nameKey;
    if (!nameKey) {
      return '';
    }
    const code = String(row?.[column.key] ?? '').trim();
    const name = String(row?.[nameKey] ?? '').trim();
    return name && name !== code ? name : '';
  }

  codeNameTitle(row: any, column: TableColumn): string {
    const typed = column as InventoryColumn;
    const code = row?.[column.key] as string | null | undefined;
    const name = typed.nameKey ? (row?.[typed.nameKey] as string | null | undefined) : null;
    return entityLabel(code, name) || this.i18n.t('COMMON_EMPTY_VALUE');
  }

  rowValue(row: any, column: TableColumn): unknown {
    return row?.[column.key];
  }

  private baseRowKey(row: any): string {
    const config = this.config();
    const fields = config.rowKeyFields;
    let key: string;
    if (fields?.length) {
      key = fields
        .map((field) => row?.[field])
        .filter((part) => part !== null && part !== undefined && String(part).trim() !== '')
        .map((part) => slug(String(part)))
        .filter((part) => part && part !== 'unknown')
        .join('-');
    } else {
      const direct = row?.[config.rowIdKey];
      const composite = direct ?? `${row?.['warehouse_id'] ?? ''}-${row?.['sku_id'] ?? ''}`;
      key = String(composite ?? '');
    }
    if (!key || key === '-') {
      return '';
    }
    const safe = slug(key);
    return safe === 'unknown' ? '' : safe;
  }

  /**
   * BUG-744: rows can share the whole payload (e.g. Aging rows for the same
   * SKU/lot/bucket/qty in different warehouses; the Aging API currently exposes
   * no warehouse field). For each colliding base key, rows are grouped by their
   * content fingerprint in a deterministic order (sorted fingerprint, never the
   * UI sort order), so F5/Back/Forward and column sorting keep the same ids. The
   * first content group keeps the canonical base id for its first row (BUG-383
   * rule); further content groups use `base-fingerprint`, and identical-content
   * duplicates get a deterministic ordinal suffix (`-2`, `-3`, ...). Every final
   * key is checked against all keys claimed on the page, so no two rows — hence
   * no cell, badge, action or row-menu id — can ever collide. Unique rows keep
   * their canonical `base` id byte-for-byte (XNT stays `<sku_id>` etc.).
   */
  private readonly compositeRowKeys = computed<WeakMap<object, string>>(() => {
    const map = new WeakMap<object, string>();
    if (!this.config().rowKeyFields?.length) {
      return map;
    }
    const rows: any[] = this.rows().filter((row) => Boolean(row) && typeof row === 'object');
    const baseRows = new Map<string, any[]>();
    for (const row of rows) {
      const base = this.baseRowKey(row);
      if (!base) {
        map.set(row, '');
        continue;
      }
      if (!baseRows.has(base)) {
        baseRows.set(base, []);
      }
      baseRows.get(base)!.push(row);
    }
    const assigned = new Set<string>();
    const claim = (candidate: string): string => {
      let key = candidate;
      let suffix = 2;
      while (assigned.has(key)) {
        key = `${candidate}-${suffix}`;
        suffix += 1;
      }
      assigned.add(key);
      return key;
    };
    // Sort base keys so collision fallbacks are independent of row order too.
    const bases = [...baseRows.keys()].sort((a, b) => (a < b ? -1 : a > b ? 1 : 0));
    for (const base of bases) {
      const list = baseRows.get(base)!;
      if (list.length === 1) {
        map.set(list[0], claim(base));
        continue;
      }
      const fingerprintGroups = new Map<string, any[]>();
      for (const row of list) {
        const fingerprint = this.rowFingerprint(row);
        if (!fingerprintGroups.has(fingerprint)) {
          fingerprintGroups.set(fingerprint, []);
        }
        fingerprintGroups.get(fingerprint)!.push(row);
      }
      const fingerprints = [...fingerprintGroups.keys()].sort((a, b) => (a < b ? -1 : a > b ? 1 : 0));
      for (let groupIndex = 0; groupIndex < fingerprints.length; groupIndex += 1) {
        const fingerprint = fingerprints[groupIndex];
        const groupRows = fingerprintGroups.get(fingerprint)!;
        const stem = `${base}-${fingerprint}`;
        let start = 0;
        if (groupIndex === 0) {
          // Keep the canonical base key for the first row of the first content group.
          map.set(groupRows[0], claim(base));
          start = 1;
        }
        for (let i = start; i < groupRows.length; i += 1) {
          const ordinal = i - start;
          map.set(groupRows[i], claim(ordinal === 0 ? stem : `${stem}-${ordinal + 1}`));
        }
      }
    }
    return map;
  });

  private rowFingerprint(row: any): string {
    const text = Object.keys(row)
      .sort()
      .map((key) => `${key}:${String(row[key])}`)
      .join('|');
    let hash = 2166136261;
    for (let i = 0; i < text.length; i++) {
      hash ^= text.charCodeAt(i);
      hash = Math.imul(hash, 16777619);
    }
    return (hash >>> 0).toString(36);
  }

  rowKey(row: any): string {
    if (this.config().rowKeyFields?.length && row && typeof row === 'object') {
      const cached = this.compositeRowKeys().get(row);
      if (cached !== undefined) {
        return cached;
      }
    }
    return this.baseRowKey(row);
  }

  rowElementId(row: any): string {
    return `${this.tableId()}-row-${this.rowKey(row)}`;
  }

  cellId(row: any, columnKey: string): string {
    return `${this.tableId()}-cell-${columnKey}-${this.rowKey(row)}`;
  }

  badgeId(row: any, columnKey: string): string {
    return `${this.tableId()}-badge-${columnKey}-${this.rowKey(row)}`;
  }

  rowActionId(row: any, suffix: string): string {
    return `${this.hostId()}-row-${suffix}-${this.rowKey(row)}`;
  }

  rowPrimary(row: any): RowPrimaryAction | null {
    return this.rowPrimaryAction()?.(row) ?? null;
  }

  /** Clicking anywhere on a record opens the read-only detail drawer. */
  onRowClick(row: any): void {
    this.rowActionClick.emit({ action: 'view_detail', row });
  }

  /** Action buttons keep their own behaviour: stop the row click. */
  onRowAction(event: MouseEvent, action: string, row: any): void {
    event.stopPropagation();
    this.rowActionClick.emit({ action, row });
  }

  tableColumns(): TableColumn[] {
    return [
      ...this.visibleColumns().map((column) => ({
        key: column.key,
        labelKey: column.labelKey,
        align: column.align,
        width: column.width,
        mono: column.mono,
        sortable: column.sortable,
      })),
      { key: 'actions', labelKey: 'COMMON_ACTIONS', align: 'right' as const, width: '7rem' },
    ];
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
    const items = resolver(row, index);
    setTimeout(() => {
      this.contextMenu.open({
        x,
        y,
        items,
        ariaLabelKey: 'COMMON_CONTEXT_MENU',
        trigger: target,
      });
    }, 0);
  }
}
