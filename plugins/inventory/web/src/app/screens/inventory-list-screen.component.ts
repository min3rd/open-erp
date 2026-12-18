import {
  ChangeDetectionStrategy,
  Component,
  OnDestroy,
  computed,
  effect,
  inject,
  isDevMode,
  signal,
} from '@angular/core';
import { CommonModule } from '@angular/common';
import { ActivatedRoute, Router } from '@angular/router';
import { Observable } from 'rxjs';
import {
  ApiErrorResponse,
  ApiResponse,
  ContextMenuItem,
  DrawerComponent,
  I18nService,
  IconComponent,
  IconName,
  PagedData,
  PLUGIN_PERMISSION_CHECKER,
  SelectOption,
  SharpButtonComponent,
  SharpInputComponent,
  SharpSelectComponent,
  SkeletonComponent,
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
  WarehouseDto,
} from '../core/inventory-api.service';
import {
  INVENTORY_SCREEN_CONFIGS,
  InventoryScreenConfig,
} from '../core/inventory-screen-configs';
import { InventoryDataViewComponent, InventoryFilterChange } from '../components/inventory-data-view.component';
import { InventoryAuditDrawerComponent } from '../components/inventory-audit-drawer.component';
import { InventoryStepDef, InventoryStepperComponent } from '../components/inventory-stepper.component';
import { InventorySkuPickerComponent, SkuSelection } from '../components/inventory-sku-picker.component';
import { InventoryListStateService } from '../core/inventory-list-state.service';
import { InventoryRuntimeService } from '../core/inventory-runtime.service';
import { formatDate, formatQty } from '../core/inventory-display.util';
import { InventoryVoucherStatus, PickingStrategy } from '../core/inventory.enum';

interface RowDetail {
  id: string;
  title: string;
  value: string;
}

/** One route-driven data screen, configured by route data (DES-UI 0.2). */
@Component({
  selector: 'app-inventory-list-screen',
  standalone: true,
  imports: [
    CommonModule,
    InventoryDataViewComponent,
    InventoryAuditDrawerComponent,
    InventoryStepperComponent,
    InventorySkuPickerComponent,
    DrawerComponent,
    SkeletonComponent,
    IconComponent,
    SharpButtonComponent,
    SharpInputComponent,
    SharpSelectComponent,
    TranslatePipe,
  ],
  providers: [InventoryListStateService],
  changeDetection: ChangeDetectionStrategy.OnPush,
  templateUrl: './inventory-list-screen.component.html',
})
export class InventoryListScreenComponent implements OnDestroy {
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
  readonly readyToDispatchStatus = InventoryVoucherStatus.READY_TO_DISPATCH;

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
    // Some screens swap schemas in place (XNT vs. aging report); use the matching columns.
    const columns = cfg.alternateColumns?.[this.state.get('report') ?? ''] ?? cfg.columns;
    const order = this.state.columnOrder(columns.map((column) => column.key));
    const hidden = new Set(this.state.hiddenColumns());
    const byKey = new Map(columns.map((column) => [column.key, column]));
    const visible = order
      .filter((key) => byKey.has(key) && !hidden.has(key))
      .map((key) => byKey.get(key)!);
    // Newly added columns (not yet in a stored order) remain visible.
    for (const column of columns) {
      if (!order.includes(column.key) && !hidden.has(column.key)) {
        visible.push(column);
      }
    }
    return visible;
  });

  readonly filterValues = computed(() => this.state.params());
  readonly activeView = computed(() => this.state.get(this.config().tabParam ?? 'view'));
  readonly columnOrder = computed(() => {
    const cfg = this.config();
    const columns = cfg.alternateColumns?.[this.state.get('report') ?? ''] ?? cfg.columns;
    return this.state.columnOrder(columns.map((column) => column.key));
  });
  readonly hiddenColumns = computed(() => this.state.hiddenColumns());

  readonly drawer = computed(() => this.state.get('drawer'));
  readonly drawerId = computed(() => this.state.get('id'));
  readonly drawerKind = computed(() => this.config().drawerKind ?? this.drawer());
  readonly selectedRow = computed(() => {
    const id = this.drawerId();
    if (!id) {
      return null;
    }
    return this.rows().find((row) => String(row?.[this.config().rowIdKey]) === id) ?? null;
  });
  /** Master-data drawers with `?id=` are read-only details, not create forms. */
  readonly detailRecordMode = computed(() => {
    const key = this.config().key;
    return (key === 'warehouses' || key === 'skus') && Boolean(this.drawerId());
  });
  readonly periodCreateMode = computed(() =>
    this.config().key === 'period-locks' && !this.drawerId(),
  );
  readonly periodUnlockMode = computed(() =>
    this.config().key === 'period-locks' && this.isUuid(this.drawerId()),
  );
  readonly auditEntityType = computed(() => this.config().auditEntityType ?? '');
  readonly auditEntityId = computed(() => {
    const id = this.drawerId();
    return this.auditEntityType() && id && this.isUuid(id) ? id : '';
  });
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
  /** DES-UI §11.10.3: stocktake line page size is URL-derived so F5/Back/Forward
   *  restore the same fetch contract; pageThrough still walks every page. */
  readonly detailLineSize = computed(() => {
    const raw = this.state.getNumber('lineSize', 20);
    return Number.isFinite(raw) && raw >= 1 && raw <= 100 ? Math.floor(raw) : 20;
  });
  /** URL-derived (DES-UI 0.5 §11.7): ?strategy=FEFO|FIFO|SERIAL survives F5/Back/Forward. */
  readonly pickingStrategy = computed<PickingStrategy>(() => {
    const raw = this.state.get('strategy');
    const values = Object.values(PickingStrategy) as string[];
    if (values.includes(raw)) {
      return raw as PickingStrategy;
    }
    if (raw && isDevMode()) {
      console.warn('[inventory] unknown picking strategy in URL, falling back to FEFO:', raw);
    }
    return PickingStrategy.FEFO;
  });
  readonly formCode = signal('');
  readonly formName = signal('');
  readonly formType = signal('PHYSICAL');
  readonly formTracking = signal('NONE');
  readonly formBaseUom = signal('');
  readonly formMonth = signal('');
  readonly formClosedUntil = signal('');
  readonly unlockReason = signal('');
  readonly checkerUserId = signal('');
  private readonly skuBaseUomId = signal(this.newUuid());

  readonly warehouseTypeOptions: SelectOption[] = [
    { value: 'PHYSICAL', labelKey: 'enum.inventory.warehouse_type.PHYSICAL' },
    { value: 'QUARANTINE', labelKey: 'enum.inventory.warehouse_type.QUARANTINE' },
    { value: 'VIRTUAL_TRANSIT', labelKey: 'enum.inventory.warehouse_type.VIRTUAL_TRANSIT' },
    { value: 'CONSIGNMENT', labelKey: 'enum.inventory.warehouse_type.CONSIGNMENT' },
  ];

  readonly trackingModeOptions: SelectOption[] = [
    { value: 'NONE', labelKey: 'enum.inventory.tracking_mode.NONE' },
    { value: 'LOT_EXPIRY', labelKey: 'enum.inventory.tracking_mode.LOT_EXPIRY' },
    { value: 'SERIAL', labelKey: 'enum.inventory.tracking_mode.SERIAL' },
  ];

  readonly pickingStrategyOptions: SelectOption[] = [
    { value: PickingStrategy.FEFO, labelKey: 'inventory.enum.strategy.FEFO' },
    { value: PickingStrategy.FIFO, labelKey: 'inventory.enum.strategy.FIFO' },
    { value: PickingStrategy.SERIAL, labelKey: 'enum.inventory.tracking_mode.SERIAL' },
  ];

  private initialized = false;
  private lastParamKey = '';
  private lastDetailKey = '';

  readonly canManage = computed(() => !this.readOnly() && this.permission('inventory:voucher:manage'));

  // DES-UI 0.6 §14.2 — warehouse context; `?warehouse=<code>` is the single truth.
  readonly voucherScreen = computed(() =>
    ['receipts', 'issues', 'transfers', 'stocktakes'].includes(this.screenKey()));
  readonly warehouses = signal<WarehouseDto[]>([]);
  readonly warehouseCode = computed(() => this.state.get('warehouse'));
  readonly selectedWarehouse = computed(() =>
    this.warehouses().find((w) => w.code === this.warehouseCode()) ?? null);
  readonly warehouseContextText = computed(() => {
    const wh = this.selectedWarehouse();
    return wh ? `${wh.code} - ${wh.name}` : '';
  });
  /** Selected code not in the permitted/loaded list: never silently show all rows. */
  readonly warehouseUnresolved = computed(() =>
    Boolean(this.warehouseCode()) && this.warehouses().length > 0 && !this.selectedWarehouse());
  readonly warehouseOptions = computed<SelectOption[]>(() => [
    { value: '', labelKey: 'inventory.warehouse.picker.prompt' },
    ...this.warehouses().map((w) => ({ value: w.code, label: `${w.code} - ${w.name}` })),
  ]);

  // DES-UI 0.6 §14.3.3 — stepper state lives in ?step=, clamped to 1..3.
  readonly step = computed(() => {
    const raw = this.state.getNumber('step', 1);
    if (!Number.isInteger(raw) || raw < 1 || raw > 3) {
      if (isDevMode() && raw !== 1) {
        console.warn('[inventory] ?step= outside 1..3, falling back to 1:', raw);
      }
      return 1;
    }
    return raw;
  });
  readonly stepperSteps = computed<InventoryStepDef[]>(() =>
    [1, 2, 3].map((n) => ({ n, labelKey: `inventory.step.${this.idPrefix()}.${n}` })));
  readonly showStepper = computed(() =>
    this.voucherScreen() && this.detailOpen() && !this.detailRecordMode());

  // §14.6 — per-action gating with permissions that already exist in plugin.json.
  readonly canApproveVoucher = computed(() => this.permission('inventory:voucher:approve'));
  readonly canManageStocktake = computed(() => this.permission('inventory:stocktake:manage'));
  readonly canManagePeriod = computed(() => this.permission('inventory:period:manage'));
  readonly canReadAudit = computed(() => this.permission('inventory:audit:read'));
  readonly canViewCost = computed(() => this.permission('inventory:cost:view'));
  readonly canManageMaster = computed(() =>
    this.permission('inventory:warehouse:manage') || this.permission('inventory:sku:manage'));

  /** `code - name` from the loaded voucher/session DTO — never a UUID (AC-24). */
  voucherWarehouseText(kind: string): string {
    const source = this.detailVoucher() ?? (this.selectedRow() as Record<string, unknown> | null);
    if (!source) {
      return '';
    }
    const row = source as Record<string, unknown>;
    const label = (codeKey: string, nameKey: string): string =>
      [row[codeKey], row[nameKey]].filter((v) => v !== null && v !== undefined && v !== '')
        .map(String).join(' - ');
    if (kind === 'transfer') {
      return label('from_warehouse_code', 'from_warehouse_name');
    }
    if (kind === 'receipt' || kind === 'issue') {
      return label(kind === 'receipt' ? 'to_warehouse_code' : 'from_warehouse_code',
        kind === 'receipt' ? 'to_warehouse_name' : 'from_warehouse_name')
        || label('warehouse_code', 'warehouse_name');
    }
    return label('warehouse_code', 'warehouse_name');
  }

  readonly drawerWarehouseText = computed(() => this.voucherWarehouseText(this.drawerKind()));
  readonly lineWarehouseText = computed(() => this.drawerWarehouseText());
  readonly transferWarehouseFrom = computed(() => this.voucherWarehouseText('transfer'));
  readonly transferWarehouseTo = computed(() => {
    const source = this.detailVoucher() ?? (this.selectedRow() as Record<string, unknown> | null);
    if (!source) {
      return '';
    }
    const row = source as Record<string, unknown>;
    return [row['to_warehouse_code'], row['to_warehouse_name']]
      .filter((v) => v !== null && v !== undefined && v !== '').map(String).join(' - ');
  });

  /** Human-readable record identity for the drawer band (never the UUID). */
  readonly drawerLabel = computed(() => {
    const voucher = this.detailVoucher();
    if (voucher?.voucher_no) {
      return voucher.voucher_no;
    }
    const row = this.selectedRow() as Record<string, unknown> | null;
    if (!row) {
      return '';
    }
    return String(row['voucher_no'] ?? row['session_no'] ?? row['code'] ?? row['sku_code'] ?? '');
  });

  // DES-UI 0.6 §14.4 — plugin-owned toast state (fixed stack / inline drawer).
  readonly warningText = signal('');
  readonly toastTtlMs = { success: 3500, warning: 5000, error: 6000 } as const;
  readonly toastInline = computed(() => this.detailOpen());
  private readonly toastTimers = new Map<'success' | 'error' | 'warning', ReturnType<typeof setTimeout>>();

  /** SKU chosen per line via the plugin-owned autocomplete (typed, never free text). */
  readonly selectedSkus = signal<Record<string, SkuSelection>>({});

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
      const lineSize = kind === 'stocktake' ? String(this.detailLineSize()) : '';
      const detailKey = `${open}|${kind}|${id}|${kind === 'issue' ? strategy : ''}|${lineSize}`;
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
    // Warehouses are needed for the context picker AND for code -> id mapping on
    // the existing warehouse_id API param (DES-API stays 0.4).
    this.loadAllWarehouses();
    if (!this.warehouseCode()) {
      this.load();
    }
  }

  ngOnDestroy(): void {
    for (const timer of this.toastTimers.values()) {
      clearTimeout(timer);
    }
    this.toastTimers.clear();
  }

  /** pageThrough the plugin's own warehouse catalog: no hard-coded size=100. */
  private loadAllWarehouses(): void {
    const size = 20;
    const collected: WarehouseDto[] = [];
    const loadPage = (page: number): void => {
      this.api.listWarehouses({ page, size }).subscribe({
        next: (res) => {
          collected.push(...(res.data?.items ?? []));
          const totalPages = res.data?.total_pages ?? 0;
          if (page + 1 < totalPages) {
            loadPage(page + 1);
            return;
          }
          this.warehouses.set(collected);
          // Re-run the list so a deep-linked ?warehouse=<code> filters every row.
          this.load();
        },
        error: (err: ApiErrorResponse) => this.showError(err),
      });
    };
    loadPage(0);
  }

  changeWarehouse(code: string): void {
    this.state.patch({ warehouse: code || null, page: 0 });
  }

  changeStep(step: number): void {
    const clamped = Math.min(3, Math.max(1, Math.floor(step)));
    this.state.patch({ step: clamped });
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
    // DES-UI 0.6 §14.2: map the human-readable ?warehouse=<code> to the existing
    // `warehouse_id` UUID param (DES-API 0.4 unchanged). Never send a client tenant.
    const warehouseCode = this.warehouseCode();
    if (warehouseCode && !this.warehouseUnresolved()) {
      const warehouse = this.selectedWarehouse();
      if (warehouse) {
        query['warehouse_id'] = warehouse.id;
      }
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
    // A selected code that is not in the permitted catalog must not silently
    // fall back to an unfiltered list (AC-24).
    if (this.warehouseUnresolved()) {
      this.rows.set([]);
      this.totalItems.set(0);
      this.totalPages.set(0);
      this.notify('error', this.i18n.t('inventory.warehouse.forbidden'));
      return;
    }
    const query = this.buildQuery();
    this.loading.set(true);
    this.clearToast('error');
    // XNT requires a date range (DES-API §2.9); validate in UI so an empty
    // screen does not fire an avoidable 400 request on first render.
    if (this.config().key === 'reports' && query['report'] !== 'aging'
      && (!query['from'] || !query['to'])) {
      this.rows.set([]);
      this.totalItems.set(0);
      this.totalPages.set(0);
      this.loading.set(false);
      this.showErrorText(this.i18n.t('inventory.error.INV_VALIDATION_REQUIRED'));
      return;
    }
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
    // Reset to the active schema (XNT vs. aging), not the static config columns.
    this.state.resetColumns(this.columns().map((column) => column.key));
  }

  // ---------------------------------------------------------------------
  // Toolbar / row actions — everything writes to the URL (no modal)
  // ---------------------------------------------------------------------

  onToolbarAction(key: string): void {
    switch (key) {
      case 'create':
        if (!this.canManageMaster()) {
          this.notify('error', this.i18n.t('COMMON_PERMISSION_REQUIRED'));
          return;
        }
        if (this.config().key === 'warehouses') {
          this.formCode.set('');
          this.formName.set('');
          this.formType.set('PHYSICAL');
        } else if (this.config().key === 'skus') {
          this.formCode.set('');
          this.formName.set('');
          this.formBaseUom.set('');
          this.formTracking.set('NONE');
          this.skuBaseUomId.set(this.newUuid());
        }
        this.state.patch({ drawer: 'create', id: null });
        break;
      case 'audit':
        if (!this.canReadAudit()) {
          this.notify('error', this.i18n.t('COMMON_PERMISSION_REQUIRED'));
          return;
        }
        this.state.patch({ drawer: 'audit', id: null, auditTab: 'approval' });
        break;
      case 'close':
        if (!this.canManagePeriod()) {
          this.notify('error', this.i18n.t('COMMON_PERMISSION_REQUIRED'));
          return;
        }
        this.formMonth.set('');
        this.formClosedUntil.set('');
        this.unlockReason.set('');
        this.checkerUserId.set('');
        this.state.patch({ drawer: 'period-create', id: null });
        break;
      case 'unlock':
        this.openFirstRowDetail();
        break;
      case 'export':
        this.state.patch({ format: this.state.get('format') === 'csv' ? 'xlsx' : 'csv' });
        this.notify('success', this.i18n.t('inventory.action.export'));
        break;
      default:
        break;
    }
  }

  onRowAction(event: { action: string; row: any }): void {
    const row = event.row;
    switch (event.action) {
      case 'view_card':
        // Route param name must match the stock-card screen filter (`sku_id`).
        void this.router.navigate(['/stock-card'], { queryParams: { sku_id: row.sku_id ?? row.id } });
        break;
      case 'create_issue':
        this.state.patch({ drawer: 'issue', id: row.sku_id ?? row.id });
        break;
      case 'hold_lot':
      case 'print_label':
        this.notify('success', this.i18n.t('inventory.action.not_implemented'));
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
      this.notify('success', this.i18n.t('inventory.action.no_selection'));
    }
  }

  private openDetail(row: any): void {
    const id = String(row?.[this.config().rowIdKey] ?? row?.sku_id ?? '');
    this.state.patch({ drawer: this.config().drawerKind ?? this.drawerKind(), id: id || null });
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
            : action.key === 'edit'
              ? IconName.EDIT
              : action.key === 'filter_value'
                ? IconName.FILTER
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
            this.api.receiptLines(id).subscribe({
              next: (lines) => {
                this.detailLines.set(lines.data?.items ?? []);
                this.detailLoading.set(false);
              },
              error: (err: ApiErrorResponse) => this.detailError(err),
            });
          },
          error: (err: ApiErrorResponse) => this.detailError(err),
        });
        break;
      case 'stocktake':
        this.ensureStocktakeLineParams();
        this.loadAllStocktakeLines(id, (lines) => {
          this.detailLines.set(lines);
          this.detailLoading.set(false);
        });
        break;
      case 'issue':
        this.api.getIssue(id).subscribe({
          next: (res) => {
            this.detailVoucher.set(res.data ?? null);
            this.api.issueLines(id).subscribe({
              next: (lines) => {
                const items = lines.data?.items ?? [];
                this.detailLines.set(items);
                const prefilled: Record<string, string> = {};
                for (const line of items) {
                  if (line.actual_qty !== null && line.actual_qty !== undefined) {
                    prefilled[line.id] = String(line.actual_qty);
                  }
                }
                this.actualQty.set(prefilled);
                this.detailLoading.set(false);
                this.loadSuggestions(id);
              },
              error: (err: ApiErrorResponse) => this.detailError(err),
            });
          },
          error: (err: ApiErrorResponse) => this.detailError(err),
        });
        break;
      default:
        this.detailLoading.set(false);
        break;
    }
  }

  /** DES-UI §11.10.3: persist the drawer's line fetch contract in the URL.
   *  `linePage` is always 0 because the drawer deliberately walks all pages;
   *  `lineSize` is the page size used by pageThrough. Both survive F5/back. */
  private ensureStocktakeLineParams(): void {
    const patch: Record<string, string | number | null> = {};
    if (!this.state.get('lineSize')) {
      patch['lineSize'] = this.detailLineSize();
    }
    if (!this.state.get('linePage')) {
      patch['linePage'] = 0;
    }
    if (Object.keys(patch).length) {
      this.state.patch(patch, true);
    }
  }

  /** DES-UI §11.10.3: pageThrough `/stocktakes/{id}/lines` until total_pages is
   *  exhausted — never a hard-coded size=100 that silently reads page 1 only.
   *  Every fetched line gets an input and joins the counted_qty submit set. */
  private loadAllStocktakeLines(id: string, done: (lines: StocktakeLineDto[]) => void): void {
    const size = this.detailLineSize();
    const accumulated: StocktakeLineDto[] = [];
    const fetchPage = (page: number): void => {
      this.api.stocktakeLines(id, { page, size }).subscribe({
        next: (res) => {
          const items = res.data?.items ?? [];
          accumulated.push(...items);
          const totalPages = res.data?.total_pages ?? 1;
          const totalItems = res.data?.total_items ?? items.length;
          if (page + 1 < totalPages && accumulated.length < totalItems) {
            fetchPage(page + 1);
            return;
          }
          if (isDevMode() && accumulated.length !== totalItems) {
            console.warn('[inventory] stocktake line pageThrough count mismatch:', accumulated.length, totalItems);
          }
          done(accumulated);
        },
        error: (err: ApiErrorResponse) => this.detailError(err),
      });
    };
    fetchPage(0);
  }

  private loadSuggestions(id: string, strategy: PickingStrategy = this.pickingStrategy()): void {
    this.api.pickingSuggestions(id, strategy).subscribe({
      next: (res) => this.suggestions.set(res.data?.items ?? []),
      error: (err: ApiErrorResponse) => this.showError(err),
    });
  }

  /** Writes the query param only; the URL-derived signal reloads suggestions. */
  changeStrategy(strategy: string): void {
    if (!(Object.values(PickingStrategy) as string[]).includes(strategy)) {
      return;
    }
    this.state.patch({ strategy });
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

  dateText(value: unknown): string {
    return formatDate(value);
  }

  suggestionKey(suggestion: PickingSuggestionDto): string {
    const raw = String(suggestion.lot_id ?? suggestion.sku_id ?? '');
    return raw.replace(/[^A-Za-z0-9_-]+/g, '-') || 'unknown';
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

  // ---------------------------------------------------------------------
  // Mutations — typed payloads matching DES-API request records
  // ---------------------------------------------------------------------

  createWarehouse(): void {
    this.api.createWarehouse({
      code: this.formCode().trim(),
      name: (this.formName() || this.formCode()).trim(),
      warehouse_type: this.formType(),
      bin_mode: 'SIMPLE',
    }).subscribe({
      next: (res) => this.saved(res.code),
      error: (err: ApiErrorResponse) => this.showError(err),
    });
  }

  createSku(): void {
    const baseUomId = this.skuBaseUomId();
    const uomCode = (this.formBaseUom().trim() || 'BASE');
    this.api.createSku({
      sku_code: this.formCode().trim(),
      name: (this.formName() || this.formCode()).trim(),
      tracking_mode: this.formTracking(),
      base_uom_id: baseUomId,
      uoms: [
        {
          uom_id: baseUomId,
          uom_code: uomCode,
          conversion_factor: 1,
          is_base: true,
        },
      ],
    }).subscribe({
      next: (res) => {
        this.skuBaseUomId.set(this.newUuid());
        this.saved(res.code);
      },
      error: (err: ApiErrorResponse) => this.showError(err),
    });
  }

  closePeriod(): void {
    this.api.closePeriod({
      period_month: this.normalizeMonth(this.formMonth()),
      closed_until: this.toInstant(this.formClosedUntil()),
    }).subscribe({
      next: (res) => this.saved(res.code),
      error: (err: ApiErrorResponse) => this.showError(err),
    });
  }

  unlockPeriod(): void {
    const id = this.drawerId();
    if (!id) {
      return;
    }
    this.api.unlockPeriod(id, {
      reason: this.unlockReason().trim(),
      checker_user_id: this.checkerUserId().trim(),
    }).subscribe({
      next: (res) => {
        this.unlockReason.set('');
        this.checkerUserId.set('');
        this.saved(res.code);
      },
      error: (err: ApiErrorResponse) => this.showError(err),
    });
  }

  private saved(code: string): void {
    void code;
    this.notify('success', this.i18n.t('inventory.action.save_success'));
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
    this.api.receive(id, {
      lines,
      partial_action: partial,
      idempotency_key: this.newUuid(),
    }).subscribe({
      next: (res) => this.afterVoucher(res.code),
      error: (err: ApiErrorResponse) => this.showError(err),
    });
  }

  submitPick(): void {
    const id = this.drawerId();
    if (!id) {
      return;
    }
    const lines = this.detailLines()
      .map((line) => ({
        line_id: String((line as any).id),
        picked_qty: Number(this.actualQtyValue(String((line as any).id)) || 0),
      }))
      .filter((line) => line.line_id && line.picked_qty > 0);
    if (!lines.length) {
      this.showErrorText(this.i18n.t('inventory.error.INV_VALIDATION_REQUIRED'));
      return;
    }
    this.api.pick(id, {
      lines,
      idempotency_key: this.newUuid(),
    }).subscribe({
      next: (res) => this.afterVoucher(res.code),
      error: (err: ApiErrorResponse) => this.showError(err),
    });
  }

  /** Pick allocates stock; posting is the explicit ledger-writing step (DES-API §2.5). */
  postIssue(): void {
    const id = this.drawerId();
    if (!id) {
      return;
    }
    this.api.postIssue(id).subscribe({
      next: (res) => this.afterVoucher(res.code),
      error: (err: ApiErrorResponse) => this.showError(err),
    });
  }

  dispatchTransfer(): void {
    const id = this.drawerId();
    if (!id) {
      return;
    }
    // AC-24: a transfer must have distinct source and destination warehouses.
    const from = this.transferWarehouseFrom();
    const to = this.transferWarehouseTo();
    if (from && to && from === to) {
      this.notify('warning', this.i18n.t('inventory.notification.warning'));
      return;
    }
    this.api.dispatchTransfer(id, {
      lines: [],
      idempotency_key: this.newUuid(),
    }).subscribe({
      next: (res) => this.afterVoucher(res.code),
      error: (err: ApiErrorResponse) => this.showError(err),
    });
  }

  receiveTransfer(): void {
    const id = this.drawerId();
    if (!id) {
      return;
    }
    this.api.receiveTransfer(id, {
      lines: [],
      idempotency_key: this.newUuid(),
    }).subscribe({
      next: (res) => this.afterVoucher(res.code),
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
        void res;
        this.notify('success', this.i18n.t('inventory.action.save_success'));
        this.loadAllStocktakeLines(id, (lines) => this.detailLines.set(lines));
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
    this.api.saveCounts(id, {
      lines,
      idempotency_key: this.newUuid(),
    }).subscribe({
      next: (res) => this.afterVoucher(res.code),
      error: (err: ApiErrorResponse) => this.showError(err),
    });
  }

  private afterVoucher(code: string): void {
    void code;
    this.notify('success', this.i18n.t('inventory.action.save_success'));
    this.closeDrawer();
    this.load();
  }

  showError(err: ApiErrorResponse): void {
    const code = err?.code ?? 'INTERNAL_SERVER_ERROR';
    const key = `inventory.error.${code}`;
    const translated = this.i18n.t(key, err?.params);
    this.notify('error', translated === key
      ? this.i18n.t('inventory.error.INTERNAL_SERVER_ERROR')
      : translated);
  }

  /** One toast per type: stable IDs stay unique; TTL clears it automatically. */
  private notify(type: 'success' | 'error' | 'warning', text: string): void {
    const timer = this.toastTimers.get(type);
    if (timer) {
      clearTimeout(timer);
      this.toastTimers.delete(type);
    }
    this.successText.set(type === 'success' ? text : '');
    this.errorText.set(type === 'error' ? text : '');
    this.warningText.set(type === 'warning' ? text : '');
    if (text && this.toastTtlMs[type] > 0) {
      this.toastTimers.set(type, setTimeout(() => this.clearToast(type), this.toastTtlMs[type]));
    }
  }

  private clearToast(type: 'success' | 'error' | 'warning'): void {
    const timer = this.toastTimers.get(type);
    if (timer) {
      clearTimeout(timer);
      this.toastTimers.delete(type);
    }
    if (type === 'success') this.successText.set('');
    if (type === 'error') this.errorText.set('');
    if (type === 'warning') this.warningText.set('');
  }

  dismissToast(type: 'success' | 'error' | 'warning'): void {
    this.clearToast(type);
  }

  dismissError(): void {
    this.clearToast('error');
  }

  dismissSuccess(): void {
    this.clearToast('success');
  }

  onSkuRejected(_raw: string): void {
    this.notify('error', this.i18n.t('inventory.error.INV_SKU_NOT_FOUND'));
  }

  onSkuSelected(lineId: string, selection: SkuSelection): void {
    this.selectedSkus.set({ ...this.selectedSkus(), [lineId]: selection });
  }

  /** Template-safe shortcut: P1 operations stay honest instead of faked. */
  notImplemented(): void {
    this.notify('success', this.i18n.t('inventory.action.not_implemented'));
  }

  showErrorText(text: string): void {
    this.notify('error', text);
  }

  private normalizeMonth(value: string): string {
    const raw = value.trim();
    if (/^\d{4}-\d{2}$/.test(raw)) {
      return `${raw}-01`;
    }
    return raw;
  }

  private toInstant(value: string): string {
    const raw = value.trim();
    if (!raw) {
      return '';
    }
    if (/^\d{4}-\d{2}-\d{2}$/.test(raw)) {
      return new Date(`${raw}T23:59:59.999Z`).toISOString();
    }
    const parsed = new Date(raw);
    return Number.isNaN(parsed.getTime()) ? raw : parsed.toISOString();
  }

  private isUuid(value: string): boolean {
    return /^[0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12}$/i.test(value);
  }

  private newUuid(): string {
    if (typeof crypto !== 'undefined' && typeof crypto.randomUUID === 'function') {
      return crypto.randomUUID();
    }
    return 'xxxxxxxx-xxxx-4xxx-yxxx-xxxxxxxxxxxx'.replace(/[xy]/g, (char) => {
      const random = Math.floor(Math.random() * 16);
      const value = char === 'x' ? random : (random & 0x3) | 0x8;
      return value.toString(16);
    });
  }

}
