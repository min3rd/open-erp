import {
  ChangeDetectionStrategy,
  Component,
  DestroyRef,
  computed,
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
  DateFieldComponent,
  EntityPickerComponent,
  EntityPickerOption,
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
  SharpToggleComponent,
  TabItem,
  TabStripComponent,
  TableColumn,
  TableColumnsComponent,
  TableComponent,
  TranslatePipe,
} from '@shared';
import {
  CrmCellType,
  CrmColumn,
  CrmFilterDef,
  CrmFilterValues,
  CrmTabDef,
} from '../core/crm-list-config';
import {
  crmBadgeVariant,
  crmEnumLabel,
  entityDisplayText,
  formatCrmDate,
  formatCrmDateOnly,
  formatCrmNumber,
  hasUuid,
  referrerDisplay,
  referrerIsInactive,
  slugKey,
} from '../core/crm-display.util';

/**
 * Shared CRM data view: page header (one h1), filter toolbar, optional tabs,
 * sticky-header/footer table, column chooser (hide/reorder/reset), context
 * menu (right click + mobile button) and pagination. Every element carries a
 * stable id derived from `headerPrefix` / `entityPrefix` (DES-UI §6).
 */
@Component({
  selector: 'app-crm-data-view',
  standalone: true,
  imports: [
    CommonModule,
    PageHeaderComponent,
    FilterToolbarComponent,
    FilterFieldComponent,
    TableComponent,
    TableColumnsComponent,
    PaginationComponent,
    BadgeComponent,
    IconComponent,
    SharpButtonComponent,
    SharpInputComponent,
    SharpSelectComponent,
    SharpToggleComponent,
    DateFieldComponent,
    EntityPickerComponent,
    TabStripComponent,
    TranslatePipe,
  ],
  changeDetection: ChangeDetectionStrategy.OnPush,
  templateUrl: './crm-data-view.component.html',
  host: { class: 'crm-data-view-host flex min-h-0 flex-1 flex-col' },
})
export class CrmDataViewComponent {
  private i18n = inject(I18nService);
  private contextMenu = inject(ContextMenuService);
  private destroyRef = inject(DestroyRef);

  /** Short viewports move the filter toggle into the header actions so the
   * table keeps >=200px and the sticky footer stays inside the viewport.
   * Covers tablet/small-window heights up to 720px (e.g. 840x700) as well as
   * landscape phones (911x433, 840x560); desktop 1366x768+ keeps the full
   * filter toolbar. */
  readonly shortViewport = signal(
    typeof window !== 'undefined' &&
      typeof window.matchMedia === 'function' &&
      window.matchMedia('(max-height: 720px)').matches,
  );

  constructor() {
    if (typeof window !== 'undefined' && typeof window.matchMedia === 'function') {
      const query = window.matchMedia('(max-height: 720px)');
      const listener = (event: MediaQueryListEvent): void => this.shortViewport.set(event.matches);
      query.addEventListener('change', listener);
      this.destroyRef.onDestroy(() => query.removeEventListener('change', listener));
    }
  }

  /** Screen root id (e.g. `crm-lead-list-root`). */
  rootId = input.required<string>();
  /** Stable prefix for header/toolbar ids (e.g. `crm-lead`). */
  headerPrefix = input.required<string>();
  /** Stable prefix for table/context/pagination ids (e.g. `crm-lead`, `crm-task`). */
  entityPrefix = input.required<string>();
  /** Optional exact-id overrides (DES-UI §6.2 per-screen naming). */
  tableIdOverride = input('');
  columnIdPrefixOverride = input('');
  loadingIdOverride = input('');
  emptyIdOverride = input('');
  errorIdOverride = input('');

  titleKey = input.required<string>();
  infoTooltipKey = input('');
  /** False for child-tab data views nested under a page header (one h1 per screen). */
  showHeader = input(true);
  createLabelKey = input('');
  showCreate = input(false);
  emptyKey = input('COMMON_NO_DATA');

  columns = input<CrmColumn[]>([]);
  rows = input<unknown[]>([]);
  loading = input(false);
  errorText = input('');
  page = input(0);
  size = input(100);
  totalItems = input(0);
  totalPages = input(0);
  sortField = input<string | null>(null);
  sortDirection = input<'asc' | 'desc'>('asc');
  columnOrder = input<string[]>([]);
  hiddenColumns = input<string[]>([]);

  filters = input<CrmFilterDef[]>([]);
  filterValues = input<CrmFilterValues>({});
  filterOptions = input<Record<string, SelectOption[]>>({});
  filtersOpen = input(false);
  showFilters = input(true);
  showTable = input(true);

  tabs = input<CrmTabDef[]>([]);
  activeTab = input('');
  tabsHostId = input('');
  tabIdPrefix = input('');

  contextMenuResolver = input<((row: any, index: number) => ContextMenuItem[]) | null>(null);
  rowKey = input<(row: any) => string>((row) => String(row?.id ?? ''));
  primaryActionLabelKey = input('');
  toastMessage = input('');
  showToastContinue = input(false);
  toastContinueLabelKey = input('crm.common.continue_create');

  filterChange = output<{ key: string; value: string }>();
  filtersToggle = output<void>();
  clearFilters = output<void>();
  sortChange = output<{ field: string; direction: 'asc' | 'desc' }>();
  pageChange = output<number>();
  sizeChange = output<number>();
  orderChange = output<string[]>();
  hiddenChange = output<string[]>();
  columnsReset = output<void>();
  createClick = output<void>();
  refreshClick = output<void>();
  rowClick = output<any>();
  rowPrimary = output<any>();
  tabChange = output<string>();
  toastContinue = output<void>();
  toastClose = output<void>();
  retry = output<void>();
  errorReset = output<void>();

  /** Selected entity options for `entity` filters (label display). */
  readonly entitySelections = signal<Record<string, EntityPickerOption | null>>({});

  readonly resolvedTabsHostId = computed(() => this.tabsHostId() || `${this.headerPrefix()}-tabs`);
  readonly resolvedTabPrefix = computed(() => this.tabIdPrefix() || this.headerPrefix());
  readonly tabItems = computed<TabItem[]>(() =>
    this.tabs().map((tab) => ({ id: tab.id, labelKey: tab.labelKey })),
  );

  readonly visibleColumns = computed<CrmColumn[]>(() => {
    const base = this.columns();
    const byKey = new Map(base.map((column) => [column.key, column]));
    const ordered: CrmColumn[] = [];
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

  readonly tableColumns = computed<TableColumn[]>(() => [
    ...this.visibleColumns().map((column) => ({
      key: column.key,
      labelKey: column.labelKey,
      align: column.align,
      width: column.width,
      mono: column.mono,
      sortable: column.sortable,
    })),
    { key: 'actions', labelKey: 'COMMON_ACTIONS', align: 'right' as const, width: '6.5rem' },
  ]);

  readonly columnOptions = computed(() =>
    this.columns().map((column) => ({ key: column.key, labelKey: column.labelKey })),
  );

  readonly activeFilterCount = computed(() => {
    const values = this.filterValues();
    return this.filters().filter((filter) => this.filterVisible(filter) && (values[filter.key] ?? '').trim().length > 0).length;
  });

  /* ------------------------------- ids ---------------------------------- */

  headerId(): string {
    return `${this.headerPrefix()}-header`;
  }

  titleId(): string {
    return `${this.headerPrefix()}-header-title`;
  }

  infoTooltipId(): string {
    return `${this.headerPrefix()}-header-info`;
  }

  createButtonId(): string {
    return `${this.headerPrefix()}-header-btn-create`;
  }

  filtersToggleId(): string {
    return `${this.headerPrefix()}-filters-toggle`;
  }

  filtersHostId(): string {
    return `${this.headerPrefix()}-filters`;
  }

  filterToolbarId(): string {
    return `${this.headerPrefix()}-filter-toolbar`;
  }

  clearFiltersButtonId(): string {
    return `${this.headerPrefix()}-filter-clear`;
  }

  columnsButtonId(): string {
    return `${this.headerPrefix()}-columns-btn`;
  }

  columnsPanelId(): string {
    return `${this.headerPrefix()}-columns-panel`;
  }

  columnsItemPrefix(): string {
    return `${this.headerPrefix()}-columns`;
  }

  resetColumnsButtonId(): string {
    return `${this.headerPrefix()}-btn-reset-columns`;
  }

  refreshButtonId(): string {
    return `${this.headerPrefix()}-btn-refresh`;
  }

  tableId(): string {
    return this.tableIdOverride() || `${this.entityPrefix()}-list-table`;
  }

  columnIdPrefix(): string {
    return this.columnIdPrefixOverride() || `${this.entityPrefix()}-list`;
  }

  scrollId(): string {
    return `${this.entityPrefix()}-list-scroll`;
  }

  footerId(): string {
    return `${this.entityPrefix()}-list-footer`;
  }

  loadingId(): string {
    return this.loadingIdOverride() || `${this.entityPrefix()}-list-loading`;
  }

  emptyId(): string {
    return this.emptyIdOverride() || `${this.entityPrefix()}-list-empty`;
  }

  errorId(): string {
    return this.errorIdOverride() || `${this.entityPrefix()}-list-error`;
  }

  errorRetryId(): string {
    return `${this.entityPrefix()}-list-error-retry`;
  }

  errorResetId(): string {
    return `${this.entityPrefix()}-list-error-reset`;
  }

  paginationId(): string {
    return `${this.entityPrefix()}-list-pagination`;
  }

  totalId(): string {
    return `${this.entityPrefix()}-list-total`;
  }

  toastId(): string {
    return `${this.entityPrefix()}-toast`;
  }

  toastContinueId(): string {
    return `${this.entityPrefix()}-toast-continue`;
  }

  toastCloseId(): string {
    return `${this.entityPrefix()}-toast-close`;
  }

  /* ------------------------------ filters -------------------------------- */

  controlId(filter: CrmFilterDef): string {
    return filter.controlId || `${this.headerPrefix()}-filter-${filter.key.replace(/_/g, '-')}`;
  }

  fieldId(filter: CrmFilterDef): string {
    return `${this.controlId(filter)}-field`;
  }

  filterLabelId(filter: CrmFilterDef): string {
    return `${this.controlId(filter)}-label`;
  }

  filterValue(key: string): string {
    return this.filterValues()[key] ?? '';
  }

  isChecked(key: string): boolean {
    const value = this.filterValue(key);
    return value === 'true' || value === '1';
  }

  filterVisible(filter: CrmFilterDef): boolean {
    const rule = filter.visibleWhen;
    if (!rule) {
      return true;
    }
    return rule.values.includes(this.filterValue(rule.key));
  }

  optionsFor(filter: CrmFilterDef): SelectOption[] {
    const configured = filter.options;
    if (configured?.length) {
      return configured;
    }
    const dynamic = this.filterOptions()[filter.key] ?? this.filterOptions()[filter.optionsKey ?? ''] ?? [];
    if (dynamic.length) {
      return dynamic;
    }
    return [{ value: '', labelKey: 'COMMON_ALL' }];
  }

  entitySelection(key: string): EntityPickerOption | null {
    return this.entitySelections()[key] ?? null;
  }

  onText(key: string, value: string): void {
    this.filterChange.emit({ key, value });
  }

  onSelect(key: string, value: string): void {
    this.filterChange.emit({ key, value });
  }

  onToggle(key: string, checked: boolean): void {
    this.filterChange.emit({ key, value: checked ? 'true' : '' });
  }

  onEntity(key: string, option: EntityPickerOption | null): void {
    this.entitySelections.update((current) => ({ ...current, [key]: option }));
    this.filterChange.emit({ key, value: option?.id ?? '' });
  }

  /* ------------------------------- table --------------------------------- */

  rawValue(row: any, column: CrmColumn): unknown {
    if (column.valueKey) {
      return row?.[column.valueKey];
    }
    if (column.valueKeys?.length) {
      for (const key of column.valueKeys) {
        const value = row?.[key];
        if (value !== null && value !== undefined && String(value).trim() !== '') {
          return value;
        }
      }
      return '';
    }
    return row?.[column.key];
  }

  cellText(row: any, column: CrmColumn): string {
    const type = column.cellType ?? 'text';
    if (type === 'referrer') {
      return referrerDisplay(row, this.i18n.t('COMMON_EMPTY_VALUE'));
    }
    if (type === 'entity') {
      return entityDisplayText(row, this.i18n) || this.i18n.t('COMMON_EMPTY_VALUE');
    }
    if (column.unlimitedKey && (row?.[column.unlimitedKey] === true || row?.[column.unlimitedKey] === 'true')) {
      return column.unlimitedLabelKey ? this.i18n.t(column.unlimitedLabelKey) : this.i18n.t('COMMON_EMPTY_VALUE');
    }
    const raw = this.rawValue(row, column);
    if (raw === null || raw === undefined || String(raw).trim() === '') {
      return column.emptyKey ? this.i18n.t(column.emptyKey) : this.i18n.t('COMMON_EMPTY_VALUE');
    }
    switch (type) {
      case 'number':
        return formatCrmNumber(raw);
      case 'date':
        return formatCrmDate(raw);
      case 'dateOnly':
        return formatCrmDateOnly(raw);
      case 'bool':
        return this.i18n.t(raw === true || raw === 'true' ? 'COMMON_YES' : 'COMMON_NO');
      case 'badge':
      case 'enum':
        return column.enumPrefix ? crmEnumLabel(this.i18n, column.enumPrefix, raw) : String(raw);
      case 'code':
        return hasUuid(raw) ? this.i18n.t('crm.common.hidden_value') : String(raw);
      default:
        return hasUuid(raw) ? this.i18n.t('crm.common.hidden_value') : String(raw);
    }
  }

  isBadgeColumn(column: CrmColumn): boolean {
    const type: CrmCellType | undefined = column.cellType;
    return type === 'badge';
  }

  isReferrerColumn(column: CrmColumn): boolean {
    return column.cellType === 'referrer';
  }

  referrerInactive(row: any): boolean {
    return referrerIsInactive(row);
  }

  badgeVariant(row: any, column: CrmColumn): 'success' | 'warning' | 'danger' | 'info' | 'default' {
    return crmBadgeVariant(this.rawValue(row, column));
  }

  rowKeyValue(row: any): string {
    const raw = this.rowKey()(row);
    return raw ? slugKey(String(raw)) : '';
  }

  rowElementId(row: any): string | null {
    const key = this.rowKeyValue(row);
    return key ? `${this.columnIdPrefix()}-row-${key}` : null;
  }

  cellId(row: any, columnKey: string): string | null {
    const key = this.rowKeyValue(row);
    return key ? `${this.columnIdPrefix()}-cell-${key}-${columnKey}` : null;
  }

  badgeId(row: any, columnKey: string): string {
    const key = this.rowKeyValue(row);
    return key ? `${this.columnIdPrefix()}-badge-${key}-${columnKey}` : '';
  }

  referrerInactiveId(row: any): string {
    const key = this.rowKeyValue(row);
    return key ? `${this.columnIdPrefix()}-badge-${key}-referrer-inactive` : '';
  }

  rowViewButtonId(row: any): string {
    const key = this.rowKeyValue(row);
    return key ? `${this.columnIdPrefix()}-row-${key}-view` : '';
  }

  rowActionsButtonId(row: any): string {
    const key = this.rowKeyValue(row);
    return key ? `${this.columnIdPrefix()}-row-${key}-actions` : '';
  }

  onRowClick(row: any): void {
    this.rowClick.emit(row);
  }

  onRowPrimary(event: MouseEvent, row: any): void {
    event.stopPropagation();
    this.rowPrimary.emit(row);
  }

  /** Mobile/desktop fallback for right click: opens the same context menu. */
  openRowMenu(event: MouseEvent, row: any, index: number): void {
    const resolver = this.contextMenuResolver();
    if (!resolver) {
      return;
    }
    event.preventDefault();
    event.stopPropagation();
    const target = ((event.target as HTMLElement | null)?.closest('button')
      ?? event.currentTarget
      ?? event.target) as HTMLElement | null;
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
        panelId: `${this.entityPrefix()}-context-menu`,
        trigger: target,
      });
    }, 0);
  }
}
