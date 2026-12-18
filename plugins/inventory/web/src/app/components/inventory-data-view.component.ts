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
  // Single source of truth for the height chain (DES-UI 0.5 §11.1 #6):
  // the custom-element host itself must be a flex item that can shrink.
  host: { class: 'flex min-h-0 flex-1 flex-col' },
})
export class InventoryDataViewComponent {
  private i18n = inject(I18nService);
  private contextMenu = inject(ContextMenuService);
  private readonly hostRef = inject(ElementRef<HTMLElement>);

  constructor() {
    // DES-UI §11.10.5: shared `app-pagination` renders one <label> with no id.
    // Plugin scope cannot edit @shared, so stamp a stable id on that label after
    // render (the filter labels are plugin-owned in the template). This keeps
    // untaggedCount=0 without touching shared or targeting #id in CSS.
    afterRenderEffect(() => {
      // Re-evaluate whenever the footer content can change.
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

  /** §11.9(a)/(c): one short, fully translated subtitle (with i18n params). */
  readonly subtitleText = computed(() =>
    this.i18n.t('inventory.common.list_subtitle', { title: this.i18n.t(this.config().titleKey) }),
  );

  /** DES-UI 0.5 §11.9(c): five indicators summed from the already-loaded DTO
   *  rows — no extra API call, no new contract. Plain divs (no native control,
   *  no third-party stat-card library). */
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
        const value = Number((row as any)?.[field.key]);
        if (Number.isFinite(value)) {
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

  /**
   * Business-key slug shared by row/cell/action IDs (DES-UI 0.5 §11.8).
   * Never derives an ID from the array index: a row without a usable business
   * key returns '' and the template does not render it (no index-derived id).
   *
   * BUG-383: when the screen config declares `rowKeyFields`, build a
   * deterministic composite from those fields in order, skipping empty parts
   * and slug-normalizing each part. The aging report declares
   * `['sku_id', 'lot_id', 'bucket']` so its many rows per SKU get unique IDs;
   * XNT rows have no lot/bucket so empty parts drop out and their IDs stay
   * exactly `<sku_id>`. Screens without `rowKeyFields` keep the legacy
   * `rowIdKey` / `warehouse_id-sku_id` behaviour byte-for-byte.
   */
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
   * BUG-383: two aging rows can share sku_id/lot_id/bucket (e.g. same SKU with
   * no lot, same bucket, different quantity). When a composite is configured,
   * give the later colliding rows a deterministic suffix derived from that
   * row's own business values — never the array index, never Math.random().
   * Non-colliding rows keep the exact `<parts>` key; screens without
   * `rowKeyFields` keep their legacy IDs byte-for-byte.
   */
  private readonly compositeRowKeys = computed<WeakMap<object, string>>(() => {
    const map = new WeakMap<object, string>();
    if (!this.config().rowKeyFields?.length) {
      return map;
    }
    const used = new Map<string, number>();
    for (const row of this.rows()) {
      if (!row || typeof row !== 'object') {
        continue;
      }
      const base = this.baseRowKey(row);
      if (!base) {
        map.set(row, '');
        continue;
      }
      const seen = used.get(base) ?? 0;
      used.set(base, seen + 1);
      map.set(row, seen === 0 ? base : `${base}-${this.rowFingerprint(row)}`);
    }
    return map;
  });

  /** Deterministic FNV-1a over the row's own field values (sorted keys). */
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

  /** BUG-385: clicking anywhere on a record opens the same read-only detail
   *  drawer as the view-detail action. No mutation is triggered from the row. */
  onRowClick(row: any): void {
    this.rowActionClick.emit({ action: 'view_detail', row });
  }

  /** Action buttons keep their own behaviour: stop the row click (so e.g. the
   *  primary business action does not also open the detail drawer) and dispatch
   *  the explicit action instead. */
  onRowAction(event: MouseEvent, action: string, row: any): void {
    event.stopPropagation();
    this.rowActionClick.emit({ action, row });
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
    const items = resolver(row, index);
    // DES-UI §11.10.1: the shared ContextMenuComponent closes on any capture-
    // phase `scroll`. A tap that scrolls the row into view dispatches that
    // scroll one task late; opening in this task would let it kill the menu
    // immediately (FL-01 mobile 06). Defer by one macrotask so the in-flight
    // scroll lands while the menu is still closed. The shared listener itself
    // (scroll capture → pointerdown outside/Esc) stays a C1 dependency for PM:
    // it lives in @shared and is not editable from plugin scope.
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
