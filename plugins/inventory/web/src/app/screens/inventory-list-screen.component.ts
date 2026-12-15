import { ChangeDetectionStrategy, Component, computed, effect, inject, signal } from '@angular/core';
import { CommonModule } from '@angular/common';
import { FormsModule } from '@angular/forms';
import { ActivatedRoute, Router } from '@angular/router';
import { Observable } from 'rxjs';
import {
  ApiErrorResponse,
  ApiResponse,
  ColorVariant,
  ContextMenuItem,
  DrawerComponent,
  I18nService,
  IconComponent,
  IconName,
  PagedData,
  PLUGIN_PERMISSION_CHECKER,
  SkeletonComponent,
  SizeVariant,
  TranslatePipe,
} from '@shared';
import {
  ApiQuery,
  AuditEventDto,
  BinDto,
  InventoryApiService,
  PickingSuggestionDto,
  StocktakeLineDto,
  VoucherDto,
  VoucherLineDto,
} from '../core/inventory-api.service';
import {
  INVENTORY_SCREEN_CONFIGS,
  InventoryScreenConfig,
} from '../core/inventory-screen-configs';
import { InventoryDataViewComponent, InventoryFilterChange } from '../components/inventory-data-view.component';
import { InventoryAuditDrawerComponent } from '../components/inventory-audit-drawer.component';
import { InventoryListStateService } from '../core/inventory-list-state.service';
import { InventoryRuntimeService } from '../core/inventory-runtime.service';
import { formatQty } from '../core/inventory-display.util';

interface RowDetail {
  id: string;
  title: string;
  value: string;
}

/** One route-driven data screen, configured by route data (DES-UI §2). */
@Component({
  selector: 'app-inventory-list-screen',
  standalone: true,
  imports: [
    CommonModule,
    FormsModule,
    InventoryDataViewComponent,
    InventoryAuditDrawerComponent,
    DrawerComponent,
    SkeletonComponent,
    IconComponent,
    TranslatePipe,
  ],
  providers: [InventoryListStateService],
  changeDetection: ChangeDetectionStrategy.OnPush,
  templateUrl: './inventory-list-screen.component.html',
})
export class InventoryListScreenComponent {
  private api = inject(InventoryApiService);
  private i18n = inject(I18nService);
  private route = inject(ActivatedRoute);
  private router = inject(Router);
  private state = inject(InventoryListStateService);
  private runtime = inject(InventoryRuntimeService);
  private permission = inject(PLUGIN_PERMISSION_CHECKER);

  readonly config = signal<InventoryScreenConfig>(
    INVENTORY_SCREEN_CONFIGS['stock'] ?? Object.values(INVENTORY_SCREEN_CONFIGS)[0],
  );
  readonly screenKey = computed(() => this.config().key);
  readonly idPrefix = computed(() => this.config().idPrefix);
  readonly hostId = computed(() => `inventory-${this.idPrefix()}-screen`);
  readonly tableId = computed(() => `inventory-${this.idPrefix()}-list-table`);
  readonly readOnly = signal(false);

  readonly rows = signal<any[]>([]);
  readonly loading = signal(false);
  readonly totalItems = signal(0);
  readonly totalPages = signal(0);
  readonly page = signal(0);
  readonly size = signal(20);
  readonly sortField = signal<string | null>(null);
  readonly sortDirection = signal<'asc' | 'desc'>('asc');
  readonly successText = signal('');
  readonly errorText = signal('');

  readonly columns = computed(() => {
    const cfg = this.config();
    const order = this.state.columnOrder(cfg.columns.map((column) => column.key));
    const hidden = new Set(this.state.hiddenColumns());
    const byKey = new Map(cfg.columns.map((column) => [column.key, column]));
    const visible = order
      .filter((key) => byKey.has(key) && !hidden.has(key))
      .map((key) => byKey.get(key)!);
    // Newly added columns (not yet in a stored order) remain visible.
    for (const column of cfg.columns) {
      if (!order.includes(column.key) && !hidden.has(column.key)) {
        visible.push(column);
      }
    }
    return visible;
  });

  readonly filterValues = computed(() => this.state.params());
  readonly activeView = computed(() => this.state.get(this.config().tabParam ?? 'view'));
  readonly columnOrder = computed(() => {
    const keys = this.config().columns.map((column) => column.key);
    return this.state.columnOrder(keys);
  });
  readonly hiddenColumns = computed(() => this.state.hiddenColumns());

  readonly drawer = computed(() => this.state.get('drawer'));
  readonly drawerId = computed(() => this.state.get('id'));
  readonly drawerKind = computed(() => this.config().drawerKind ?? this.drawer());
  readonly detailOpen = computed(() => {
    const drawer = this.drawer();
    return Boolean(drawer) && drawer !== 'list' && drawer !== 'audit' && drawer !== 'doc-output';
  });
  readonly auditOpen = computed(() => this.drawer() === 'audit');
  readonly auditTab = computed(() => this.state.get('auditTab', 'approval'));
  readonly blindMode = computed(() =>
    Boolean(this.config().blindCapable) && this.state.getBool('blind'),
  );

  readonly detailLoading = signal(false);
  readonly detailVoucher = signal<VoucherDto | null>(null);
  readonly detailLines = signal<VoucherLineDto[] | StocktakeLineDto[]>([]);
  readonly detailBins = signal<BinDto[]>([]);
  readonly suggestions = signal<PickingSuggestionDto[]>([]);
  readonly actualQty = signal<Record<string, string>>({});
  readonly countedQty = signal<Record<string, string>>({});
  readonly pickingStrategy = signal('FEFO');
  readonly formCode = signal('');
  readonly formName = signal('');
  readonly formType = signal('PHYSICAL');
  readonly formMonth = signal('');
  readonly formClosedUntil = signal('');

  private initialized = false;
  private lastParamKey = '';
  private lastDetailKey = '';
  private searchTimer?: ReturnType<typeof setTimeout>;

  readonly canManage = computed(() => !this.readOnly() && this.permission('inventory:voucher:manage'));

  constructor() {
    effect(() => {
      if (!this.initialized) {
        return;
      }
      const params = this.state.params();
      const key = JSON.stringify(params);
      if (key === this.lastParamKey) {
        return;
      }
      this.lastParamKey = key;
      this.applyParams();
      this.load();
    });
    effect(() => {
      const open = this.detailOpen();
      const kind = this.drawerKind();
      const id = this.drawerId();
      const strategy = this.pickingStrategy();
      const detailKey = `${open}|${kind}|${id}|${kind === 'issue' ? strategy : ''}`;
      if (detailKey === this.lastDetailKey) {
        return;
      }
      this.lastDetailKey = detailKey;
      if (open) {
        this.loadDetail(kind, id);
      } else {
        this.resetDetail();
      }
    });
  }

  ngOnInit(): void {
    const routeKey = String(this.route.snapshot.data['screenKey'] ?? '');
    const runtimeKey = this.runtime.screenKey();
    const key = routeKey || runtimeKey || 'stock';
    this.config.set(INVENTORY_SCREEN_CONFIGS[key] ?? INVENTORY_SCREEN_CONFIGS['stock']);
    this.readOnly.set(this.runtime.readOnly());
    this.state.bind(`inventory-${this.config().key}`);
    this.initialized = true;
    // The router may publish host route params after component creation.
    this.applyParams();
    this.load();
  }

  // ---------------------------------------------------------------------
  // Route state <-> screen state
  // ---------------------------------------------------------------------

  private applyParams(): void {
    const cfg = this.config();
    this.page.set(Math.max(0, this.state.getNumber('page', 0)));
    this.size.set(this.state.getNumber('size', 20));
    const sort = this.state.get('sort', '');
    if (sort) {
      const [field, direction] = sort.split(',');
      this.sortField.set(field || null);
      this.sortDirection.set(direction === 'desc' ? 'desc' : 'asc');
    } else {
      this.sortField.set(cfg.defaultSort?.field ?? null);
      this.sortDirection.set(cfg.defaultSort?.direction ?? 'asc');
    }
  }

  private buildQuery(): ApiQuery {
    const query: ApiQuery = { page: this.page(), size: this.size() };
    for (const filter of this.config().filters) {
      const value = this.state.get(filter.key);
      if (value) {
        query[filter.key] = value;
      }
    }
    const q = this.state.get('q');
    if (q) {
      query.q = q;
    }
    const viewParam = this.config().tabParam;
    if (viewParam) {
      const view = this.state.get(viewParam);
      if (view) {
        query['view'] = view;
      }
    }
    if (this.sortField()) {
      query.sort = this.sortField()!;
      query.direction = this.sortDirection();
    }
    return query;
  }

  private load(): void {
    const query = this.buildQuery();
    this.loading.set(true);
    this.errorText.set('');
    this.apiCall(query).subscribe({
      next: (res) => {
        this.rows.set(res.data?.items ?? []);
        this.totalItems.set(res.data?.total_items ?? 0);
        this.totalPages.set(res.data?.total_pages ?? 0);
        this.loading.set(false);
        // A deep-linked drawer restores its detail after the list is ready.
        if (this.detailOpen() && !this.detailVoucher() && !this.detailLines().length) {
          this.loadDetail(this.drawerKind(), this.drawerId());
        }
      },
      error: (err: ApiErrorResponse) => {
        this.rows.set([]);
        this.totalItems.set(0);
        this.totalPages.set(0);
        this.loading.set(false);
        this.showError(err);
      },
    });
  }

  private apiCall(query: ApiQuery): Observable<ApiResponse<PagedData<any>>> {
    switch (this.config().key) {
      case 'warehouses': return this.api.listWarehouses(query);
      case 'skus': return this.api.listSkus(query);
      case 'stock': return this.api.listStockBalances(query);
      case 'receipts': return this.api.listReceipts(query);
      case 'issues': return this.api.listIssues(query);
      case 'transfers': return this.api.listTransfers(query);
      case 'stocktakes': return this.api.listStocktakes(query);
      case 'stock-card': return this.api.stockCard(query);
      case 'reports': return query['report'] === 'aging' ? this.api.agingReport(query) : this.api.xntReport(query);
      case 'period-locks': return this.api.listPeriods(query);
      default: return this.api.listStockBalances(query);
    }
  }

  refresh(): void {
    this.load();
  }

  onFilterChange(change: InventoryFilterChange): void {
    if (change.key === 'q') {
      this.state.patch({ q: change.value || null }, true);
      return;
    }
    this.state.patch({ [change.key]: change.value || null, page: 0 });
  }

  onSortChange(event: { field: string; direction: 'asc' | 'desc' }): void {
    this.state.patch({ sort: `${event.field},${event.direction}`, page: 0 });
  }

  onPageChange(page: number): void {
    this.state.patch({ page: page === 0 ? null : page });
  }

  onSizeChange(size: number): void {
    this.state.patch({ size, page: null });
  }

  onViewChange(view: string): void {
    this.state.patch({ [this.config().tabParam ?? 'view']: view || null, page: 0 });
  }

  onOrderChange(order: string[]): void {
    this.state.setColumnOrder(order);
  }

  onHiddenChange(hidden: string[]): void {
    this.state.setHiddenColumns(hidden);
  }

  onColumnsReset(): void {
    this.state.resetColumns(this.config().columns.map((column) => column.key));
  }

  // ---------------------------------------------------------------------
  // Toolbar / row actions — everything writes to the URL (no modal)
  // ---------------------------------------------------------------------

  onToolbarAction(key: string): void {
    switch (key) {
      case 'create':
        this.state.patch({ drawer: 'create', id: null });
        break;
      case 'audit':
        this.state.patch({ drawer: 'audit' });
        break;
      case 'close':
        this.state.patch({ drawer: 'period-create', id: null });
        break;
      case 'unlock':
        this.openFirstRowDetail();
        break;
      case 'export':
        this.state.patch({ format: this.state.get('format') === 'csv' ? 'xlsx' : 'csv' });
        this.successText.set(this.i18n.t('inventory.action.export'));
        break;
      default:
        break;
    }
  }

  onRowAction(event: { action: string; row: any }): void {
    const row = event.row;
    switch (event.action) {
      case 'view_card':
        void this.router.navigate(['/stock-card'], { queryParams: { skuId: row.sku_id ?? row.id } });
        break;
      case 'create_issue':
        this.state.patch({ drawer: 'issue', id: row.sku_id ?? row.id });
        break;
      case 'hold_lot':
      case 'print_label':
        this.successText.set(this.i18n.t('inventory.action.not_implemented'));
        break;
      case 'filter_value': {
        const value = row.sku_code ?? row.voucher_no ?? row.code ?? row.session_no ?? '';
        this.state.patch({ q: value || null, page: 0 });
        break;
      }
      case 'columns':
        document.getElementById(`${this.hostId()}-columns-btn`)?.click();
        break;
      case 'edit':
      case 'view_detail':
      default:
        this.openDetail(row);
        break;
    }
  }

  private openFirstRowDetail(): void {
    const row = this.rows()[0];
    if (row) {
      this.openDetail(row);
    } else {
      this.successText.set(this.i18n.t('inventory.action.no_selection'));
    }
  }

  private openDetail(row: any): void {
    const id = String(row?.[this.config().rowIdKey] ?? row?.sku_id ?? '');
    this.state.patch({ drawer: this.drawerKind(), id: id || null });
  }

  contextMenuItems = (row: any): ContextMenuItem[] =>
    this.config().contextActions.map((action) => ({
      id: `inventory-${this.idPrefix()}-context-menu-${action.idSuffix}`,
      labelKey: action.labelKey,
      disabled: action.unavailable,
      disabledReasonKey: action.unavailable ? 'inventory.action.not_implemented' : undefined,
      icon: action.key === 'columns'
        ? IconName.COLUMNS
        : action.key === 'view_card'
          ? IconName.FILE_TEXT
          : action.key === 'create_issue'
            ? IconName.PLUS
            : IconName.EYE,
      action: () => this.onRowAction({ action: action.key, row }),
    }));

  // ---------------------------------------------------------------------
  // Route-addressable detail drawer (stacked with Audit & Lineage)
  // ---------------------------------------------------------------------

  closeDrawer(): void {
    this.state.patch({ drawer: null, id: null, auditTab: null });
  }

  changeAuditTab(tab: string): void {
    this.state.patch({ auditTab: tab });
  }

  closeAudit(): void {
    this.state.patch({ drawer: null, auditTab: null });
  }

  private resetDetail(): void {
    this.detailVoucher.set(null);
    this.detailLines.set([]);
    this.detailBins.set([]);
    this.suggestions.set([]);
    this.actualQty.set({});
    this.countedQty.set({});
  }

  private loadDetail(kind: string, id: string): void {
    if (!id) {
      this.resetDetail();
      return;
    }
    this.detailLoading.set(true);
    switch (kind) {
      case 'receipt':
        this.api.getReceipt(id).subscribe({
          next: (res) => {
            this.detailVoucher.set(res.data ?? null);
            this.detailLines.set(res.data?.lines ?? []);
            this.detailLoading.set(false);
          },
          error: (err: ApiErrorResponse) => this.detailError(err),
        });
        break;
      case 'stocktake':
        this.api.stocktakeLines(id).subscribe({
          next: (res) => {
            this.detailLines.set(res.data?.items ?? []);
            this.detailLoading.set(false);
          },
          error: (err: ApiErrorResponse) => this.detailError(err),
        });
        break;
      case 'issue':
        this.api.getIssue(id).subscribe({
          next: (res) => {
            this.detailVoucher.set(res.data ?? null);
            this.detailLines.set(res.data?.lines ?? []);
            this.detailLoading.set(false);
            this.loadSuggestions(id);
          },
          error: (err: ApiErrorResponse) => this.detailError(err),
        });
        break;
      default:
        this.detailLoading.set(false);
        break;
    }
  }

  private loadSuggestions(id: string): void {
    this.api.pickingSuggestions(id, this.pickingStrategy()).subscribe({
      next: (res) => this.suggestions.set(res.data?.items ?? []),
      error: (err: ApiErrorResponse) => this.showError(err),
    });
  }

  changeStrategy(strategy: string): void {
    this.pickingStrategy.set(strategy);
    const id = this.drawerId();
    if (id) {
      this.loadSuggestions(id);
    }
  }

  private detailError(err: ApiErrorResponse): void {
    this.detailLoading.set(false);
    this.showError(err);
  }

  actualQtyValue(lineId: string): string {
    return this.actualQty()[lineId] ?? '';
  }

  setActualQty(lineId: string, value: string): void {
    this.actualQty.set({ ...this.actualQty(), [lineId]: value });
  }

  countedQtyValue(lineId: string): string {
    return this.countedQty()[lineId] ?? '';
  }

  setCountedQty(lineId: string, value: string): void {
    this.countedQty.set({ ...this.countedQty(), [lineId]: value });
  }

  qtyText(value: unknown): string {
    return formatQty(value);
  }

  detailFields(): RowDetail[] {
    const row = this.rows().find((item) =>
      String(item?.[this.config().rowIdKey]) === this.drawerId(),
    );
    if (!row) {
      return [];
    }
    return this.config().columns
      .filter((column) => column.cellType !== 'badge')
      .map((column) => ({
        id: column.key,
        title: this.i18n.t(column.labelKey),
        value: this.cellText(row, column),
      }));
  }

  cellText(row: any, column: { key: string; cellType?: string; enumPrefix?: string; valueKey?: string }): string {
    const raw = row?.[column.valueKey ?? column.key];
    if (raw === null || raw === undefined || raw === '') {
      return '';
    }
    if (column.enumPrefix) {
      return this.i18n.t(`${column.enumPrefix}${String(raw)}`);
    }
    if (column.cellType === 'number') {
      return formatQty(raw);
    }
    return String(raw);
  }

  createWarehouse(): void {
    this.api.createWarehouse({
      code: this.formCode(),
      name: this.formName() || this.formCode(),
      warehouse_type: this.formType(),
      bin_mode: 'SIMPLE',
    }).subscribe({
      next: (res) => this.saved(res.code),
      error: (err: ApiErrorResponse) => this.showError(err),
    });
  }

  createSku(): void {
    this.api.createSku({
      sku_code: this.formCode(),
      name: this.formName() || this.formCode(),
      tracking_mode: this.formType(),
    }).subscribe({
      next: (res) => this.saved(res.code),
      error: (err: ApiErrorResponse) => this.showError(err),
    });
  }

  closePeriod(): void {
    this.api.closePeriod({ period_month: this.formMonth(), closed_until: this.formClosedUntil() }).subscribe({
      next: (res) => this.saved(res.code),
      error: (err: ApiErrorResponse) => this.showError(err),
    });
  }

  unlockPeriod(): void {
    const id = this.drawerId();
    if (!id) {
      return;
    }
    this.api.unlockPeriod(id, { reason: this.formName() || this.i18n.t('inventory.action.unlock') }).subscribe({
      next: (res) => this.saved(res.code),
      error: (err: ApiErrorResponse) => this.showError(err),
    });
  }

  private saved(code: string): void {
    this.successText.set(this.i18n.t(code));
    this.errorText.set('');
    this.closeDrawer();
    this.load();
  }

  submitReceipt(partial: 'BACKORDER' | 'COMPLETE_SHORT'): void {
    const id = this.drawerId();
    if (!id) {
      return;
    }
    const lines = this.detailLines().map((line) => ({
      line_id: String((line as any).id),
      actual_qty: Number(this.actualQtyValue(String((line as any).id)) || 0),
    }));
    this.api.receive(id, { lines, partial_action: partial }).subscribe({
      next: (res) => {
        this.successText.set(this.i18n.t(res.code));
        this.closeDrawer();
        this.load();
      },
      error: (err: ApiErrorResponse) => this.showError(err),
    });
  }

  submitPick(): void {
    const id = this.drawerId();
    if (!id) {
      return;
    }
    const lines = this.detailLines().map((line) => ({
      line_id: String((line as any).id),
      picked_qty: Number(this.actualQtyValue(String((line as any).id)) || 0),
    }));
    this.api.pick(id, { lines }).subscribe({
      next: (res) => {
        this.successText.set(this.i18n.t(res.code));
        this.closeDrawer();
        this.load();
      },
      error: (err: ApiErrorResponse) => this.showError(err),
    });
  }

  startStocktake(): void {
    const id = this.drawerId();
    if (!id) return;
    this.api.startStocktake(id).subscribe({
      next: (res) => this.saved(res.code),
      error: (err: ApiErrorResponse) => this.showError(err),
    });
  }

  reviewStocktake(): void {
    const id = this.drawerId();
    if (!id) return;
    this.api.reviewStocktake(id).subscribe({
      next: (res) => {
        this.successText.set(this.i18n.t(res.code));
        this.errorText.set('');
        this.api.stocktakeLines(id).subscribe({
          next: (lines) => this.detailLines.set(lines.data?.items ?? []),
          error: (err: ApiErrorResponse) => this.showError(err),
        });
      },
      error: (err: ApiErrorResponse) => this.showError(err),
    });
  }

  approveStocktake(): void {
    const id = this.drawerId();
    if (!id) return;
    this.api.approveStocktake(id).subscribe({
      next: (res) => this.saved(res.code),
      error: (err: ApiErrorResponse) => this.showError(err),
    });
  }

  submitCount(): void {
    const id = this.drawerId();
    if (!id) {
      return;
    }
    const lines = this.detailLines().map((line) => ({
      line_id: String((line as any).id),
      counted_qty: Number(this.countedQtyValue(String((line as any).id)) || 0),
    }));
    this.api.saveCounts(id, { lines }).subscribe({
      next: (res) => {
        this.successText.set(this.i18n.t(res.code));
        this.closeDrawer();
        this.load();
      },
      error: (err: ApiErrorResponse) => this.showError(err),
    });
  }

  showError(err: ApiErrorResponse): void {
    this.errorText.set(this.i18n.t(`inventory.error.${err?.code ?? 'INTERNAL_SERVER_ERROR'}`, err?.params));
    this.successText.set('');
  }

  /** Template-safe shortcut: P1 operations stay honest instead of faked. */
  notImplemented(): void {
    this.successText.set(this.i18n.t('inventory.action.not_implemented'));
  }

  showErrorText(text: string): void {
    this.errorText.set(text);
    this.successText.set('');
  }

  readonly ColorVariantToken = ColorVariant;
  readonly SizeToken = SizeVariant;
  readonly IconRef = IconName;
}
