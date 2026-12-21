import {
  ChangeDetectionStrategy,
  Component,
  OnInit,
  computed,
  effect,
  inject,
  signal,
} from '@angular/core';
import { CommonModule } from '@angular/common';
import { ActivatedRoute, Router } from '@angular/router';
import { Observable } from 'rxjs';
import {
  ApiErrorResponse,
  ContextMenuItem,
  DetailItemComponent,
  DetailListComponent,
  DrawerComponent,
  IconComponent,
  IconName,
  I18nService,
  SelectOption,
  SharpButtonComponent,
  TranslatePipe,

  FilterFieldComponent,
  FilterToolbarComponent,
  FormActionsComponent,
  SharpSelectComponent
} from '@shared';
import {
  ApiQuery,
  InventoryApiService,
  LotDto,
  PeriodDto,
  SerialDto,
  StocktakeDto,
  WarehouseDto,
} from '../core/inventory-api.service';
import {
  INVENTORY_SCREEN_CONFIGS,
  InventoryColumn,
  InventoryScreenConfig,
} from '../core/inventory-screen-configs';
import { InventoryListStateService } from '../core/inventory-list-state.service';
import { InventoryRuntimeService } from '../core/inventory-runtime.service';
import { InventoryPermissionService } from '../core/inventory-permission.service';
import { InventoryWorkingContextService } from '../core/inventory-working-context.service';
import { InventoryContextBarComponent } from '../components/inventory-context-bar.component';
import { InventoryErrorMapper } from '../core/inventory-error.mapper';
import { InventoryToastService } from '../core/inventory-toast.service';
import {
  codeNameLabel,
  dateRangeInvalid,
  formatDate,
  formatDateOnly,
  formatQty,
  formatMonth,
  isUuid,
  toInstantRange,
  firstOfMonthIso,
  todayIso,
} from '../core/inventory-display.util';
import {
  InventoryDataViewComponent,
  InventoryFilterChange,
  RowPrimaryAction,
} from '../components/inventory-data-view.component';
import { InventoryAuditDrawerComponent } from '../components/inventory-audit-drawer.component';
import { InventoryCreateDrawerComponent, CreateKind } from '../components/inventory-create-drawer.component';
import { InventoryReceiptDrawerComponent } from '../components/inventory-receipt-drawer.component';
import { InventoryIssueDrawerComponent } from '../components/inventory-issue-drawer.component';
import { InventoryTransferDrawerComponent } from '../components/inventory-transfer-drawer.component';
import { InventoryStocktakeDrawerComponent } from '../components/inventory-stocktake-drawer.component';
import {
  InventoryWarehouseDrawerComponent,
  FreezeRequestEvent,
  LocationRequest,
} from '../components/inventory-warehouse-drawer.component';
import { InventorySkuDrawerComponent } from '../components/inventory-sku-drawer.component';
import { InventoryLotDrawerComponent } from '../components/inventory-lot-drawer.component';
import { InventoryLocationDrawerComponent } from '../components/inventory-location-drawer.component';
import { InventoryBinFreezeDrawerComponent } from '../components/inventory-bin-freeze-drawer.component';
import { InventoryPeriodDrawerComponent } from '../components/inventory-period-drawer.component';
import { InventoryReverseDrawerComponent } from '../components/inventory-reverse-drawer.component';
import { InventoryToastStackComponent } from '../components/inventory-toast-stack.component';

const SIZES = [20, 50, 100, 200];
const DATE_PATTERN = /^\d{4}-\d{2}-\d{2}$/;
const WAREHOUSE_CONTEXT_SCREENS = new Set(['receipts', 'issues', 'transfers', 'stocktakes', 'stock']);
/** Screens whose list data filters by warehouse (DES-UI-S13-005 §3.1). */
const WAREHOUSE_FILTER_SCREENS = new Set(['stock', 'receipts', 'issues', 'transfers', 'stocktakes', 'stock-card', 'reports']);
/** Screens that hydrate `?warehouse=<code>` from the working context. */
const WAREHOUSE_URL_SCREENS = new Set(['stock', 'receipts', 'issues', 'transfers', 'stocktakes', 'stock-card', 'reports']);
const SKU_SCREENS = new Set(['stock', 'stock-card', 'reports', 'lots']);
/** URL params that always affect list data on every screen (paging/sort). */
const LIST_PAGING_QUERY_KEYS = ['page', 'size', 'sort', 'direction'] as const;
/**
 * List-affecting filter params per screen (BUG-785). Drawer/location-grid owned
 * params (`tab` on screens other than lots, `view`, `zone`, `gridBin`,
 * `gridWizard`, `drawer`, `id`, `edit`, `auditTab`, `step`, `confirm`, ...) are
 * deliberately excluded so detail/tab interactions never reload the list.
 * `tab` stays list-affecting for `lots` because it switches lots ↔ serials data;
 * `report` stays list-affecting for `reports` (xnt ↔ aging).
 */
const SCREEN_LIST_QUERY_KEYS: Record<string, readonly string[]> = {
  warehouses: ['q', 'status', 'branch', 'missing_bins', 'has_frozen_bins'],
  skus: ['q', 'status', 'tracking_mode'],
  lots: ['tab', 'q', 'sku', 'sku_id', 'qc_status', 'serial_no', 'status'],
  stock: ['q', 'warehouse', 'warehouse_id', 'sku', 'sku_id', 'below_min', 'near_expiry'],
  receipts: ['status', 'voucher_type', 'warehouse', 'warehouse_id', 'parent', 'bo'],
  issues: ['status', 'voucher_type', 'warehouse', 'warehouse_id'],
  transfers: ['status', 'warehouse', 'warehouse_id'],
  stocktakes: ['status', 'warehouse', 'warehouse_id'],
  'stock-card': ['sku', 'sku_id', 'warehouse', 'warehouse_id', 'lot_id', 'from', 'to'],
  reports: ['report', 'from', 'to', 'warehouse', 'warehouse_id', 'sku', 'sku_id', 'bucket'],
  'period-locks': [],
};

interface PageLike<T> {
  items?: T[];
  total_items?: number;
  total_pages?: number;
}

/** DES-UI 0.2 §4 — one route-driven coordinator for the 11 data screens. */
@Component({
  selector: 'app-inventory-list-screen',
  standalone: true,
  imports: [
    CommonModule,
    InventoryDataViewComponent,
    InventoryAuditDrawerComponent,
    InventoryCreateDrawerComponent,
    InventoryReceiptDrawerComponent,
    InventoryIssueDrawerComponent,
    InventoryTransferDrawerComponent,
    InventoryStocktakeDrawerComponent,
    InventoryWarehouseDrawerComponent,
    InventorySkuDrawerComponent,
    InventoryLotDrawerComponent,
    InventoryLocationDrawerComponent,
    InventoryBinFreezeDrawerComponent,
    InventoryPeriodDrawerComponent,
    InventoryReverseDrawerComponent,
    InventoryToastStackComponent,
    InventoryContextBarComponent,
    DrawerComponent,
    DetailListComponent,
    DetailItemComponent,
    IconComponent,
    SharpButtonComponent,
    TranslatePipe,

    FilterFieldComponent,
    FilterToolbarComponent,
    FormActionsComponent,
    SharpSelectComponent
  ],
  providers: [InventoryListStateService],
  changeDetection: ChangeDetectionStrategy.OnPush,
  templateUrl: './inventory-list-screen.component.html',
})
export class InventoryListScreenComponent implements OnInit {
  private api = inject(InventoryApiService);
  private i18n = inject(I18nService);
  private route = inject(ActivatedRoute);
  private router = inject(Router);
  readonly state = inject(InventoryListStateService);
  private runtime = inject(InventoryRuntimeService);
  private perms = inject(InventoryPermissionService);
  private errors = inject(InventoryErrorMapper);
  private toast = inject(InventoryToastService);
  readonly ctx = inject(InventoryWorkingContextService);

  readonly config = signal<InventoryScreenConfig>(INVENTORY_SCREEN_CONFIGS['stock']);
  readonly screenKey = computed(() => this.config().key);
  readonly idPrefix = computed(() => this.config().idPrefix);
  readonly hostId = computed(() => `inventory-${this.idPrefix()}`);
  readonly tableId = computed(() => `inventory-${this.idPrefix()}-list-table`);
  readonly readOnly = signal(false);
  private readonly initialized = signal(false);

  /* ------------------------------ permissions ------------------------------ */

  readonly canRead = computed(() => this.perms.canReadScreen(this.screenKey()));
  readonly canVoucherManage = computed(() => !this.readOnly() && this.perms.has('inventory:voucher:manage'));
  readonly canVoucherPost = computed(() => !this.readOnly() && this.perms.has('inventory:voucher:post'));
  readonly canApprove = computed(() => !this.readOnly() && this.perms.has('inventory:voucher:approve'));
  readonly canStocktakeManage = computed(() => !this.readOnly() && this.perms.has('inventory:stocktake:manage'));
  readonly canPeriodManage = computed(() => !this.readOnly() && this.perms.has('inventory:period:manage'));
  readonly canAudit = computed(() => this.perms.has('inventory:audit:read'));
  readonly canWarehouseManage = computed(() => !this.readOnly() && this.perms.has('inventory:warehouse:manage'));
  readonly canSkuManage = computed(() => !this.readOnly() && this.perms.has('inventory:sku:manage'));
  readonly canViewCost = computed(() => this.perms.has('inventory:cost:view'));
  readonly canReadWarehouse = computed(() => this.perms.has('inventory:warehouse:read'));

  /* ------------------------------ data/query state ------------------------------ */

  readonly rows = signal<any[]>([]);
  readonly loading = signal(false);
  readonly errorText = signal('');
  readonly totalItems = signal(0);
  readonly totalPages = signal(0);
  readonly refreshTick = signal(0);
  readonly exportError = signal('');
  readonly exportBusy = signal(false);
  readonly actionBusy = signal(false);

  readonly warehouses = computed(() => this.ctx.warehouses());
  readonly warehousesReady = computed(() => this.ctx.warehousesReady());
  readonly branches = signal<Array<{ id: string; code: string; name: string }>>([]);
  readonly branchesAvailable = signal(false);

  readonly skuCache = signal<Record<string, string>>({});
  readonly skuMisses = signal<Record<string, boolean>>({});

  private lastListKey = '';
  private reportDefaultsTried = false;
  private readonly pendingSkuCodes = new Set<string>();

  readonly listTab = computed<'lots' | 'serials'>(() =>
    this.screenKey() === 'lots' && this.state.get('tab') === 'serials' ? 'serials' : 'lots',
  );
  readonly reportType = computed<'xnt' | 'aging'>(() =>
    this.screenKey() === 'reports' && this.state.get('report') === 'aging' ? 'aging' : 'xnt',
  );

  readonly page = computed(() => {
    const value = this.state.getNumber('page', 0);
    return Number.isInteger(value) && value >= 0 ? value : 0;
  });
  readonly size = computed(() => {
    const value = this.state.getNumber('size', 100);
    return SIZES.includes(value) ? value : 100;
  });
  readonly sortField = computed(() => {
    const raw = this.state.params()['sort'];
    if (raw) {
      return raw;
    }
    return this.config().defaultSort?.field ?? this.columnsForAlternate()[0]?.key ?? '';
  });
  readonly sortDirection = computed<'asc' | 'desc'>(() => {
    const raw = this.state.params()['direction'];
    if (raw === 'asc' || raw === 'desc') {
      return raw;
    }
    return this.config().defaultSort?.direction ?? 'asc';
  });
  readonly fromDate = computed(() => {
    const raw = (this.state.params()['from'] ?? '').trim();
    return DATE_PATTERN.test(raw) ? raw : '';
  });
  readonly toDate = computed(() => {
    const raw = (this.state.params()['to'] ?? '').trim();
    return DATE_PATTERN.test(raw) ? raw : '';
  });
  readonly rangeInvalid = computed(() => dateRangeInvalid(this.fromDate(), this.toDate()));

  readonly usesWarehouseFilter = computed(() => WAREHOUSE_FILTER_SCREENS.has(this.screenKey()));
  readonly warehouseCode = computed(() => this.ctx.effectiveCode());
  readonly selectedWarehouse = computed(() => this.ctx.effectiveWarehouse());
  readonly warehouseId = computed(() => this.selectedWarehouse()?.id ?? '');
  readonly warehouseForbidden = computed(() => this.ctx.urlForbidden());
  readonly warehouseGate = computed(() => this.ctx.resolved());

  readonly screenUsesSku = computed(() => SKU_SCREENS.has(this.screenKey()));
  readonly skuCode = computed(() =>
    this.screenUsesSku() ? (this.state.params()['sku'] ?? '').trim() : '',
  );
  readonly resolvedSkuId = computed(() => {
    if (!this.screenUsesSku()) {
      return '';
    }
    const code = this.skuCode();
    if (code) {
      return this.skuCache()[code] ?? '';
    }
    const legacy = (this.state.params()['sku_id'] ?? '').trim();
    return isUuid(legacy) ? legacy : '';
  });
  readonly skuMissing = computed(() => {
    const code = this.skuCode();
    return Boolean(code) && this.skuMisses()[code] === true;
  });
  readonly skuPending = computed(() => {
    const code = this.skuCode();
    return Boolean(code) && this.skuCache()[code] === undefined && !this.skuMisses()[code];
  });
  readonly resolvedBranchId = computed(() => {
    const code = this.state.params()['branch'] ?? '';
    if (!code) {
      return '';
    }
    return this.branches().find((branch) => branch.code === code)?.id ?? '';
  });
  readonly branchOptions = computed<SelectOption[]>(() => [
    { value: '', labelKey: 'COMMON_ALL' },
    ...this.branches().map((branch) => ({ value: branch.code, label: `${branch.code} - ${branch.name}` })),
  ]);
  readonly filterOptions = computed<Record<string, SelectOption[]>>(() => ({
    branch: this.branchOptions(),
  }));

  /* ------------------------------ config/computed view ------------------------------ */

  readonly effectiveConfig = computed<InventoryScreenConfig>(() => {
    const cfg = this.config();
    let filters = cfg.filters;
    let actions = cfg.actions;
    if (cfg.key === 'warehouses' && !this.branchesAvailable()) {
      filters = filters.filter((filter) => filter.key !== 'branch');
    }
    if (cfg.key === 'reports' && this.reportType() === 'aging') {
      actions = actions.filter((action) => action.key !== 'export');
    }
    return { ...cfg, filters, actions };
  });

  readonly columnsForAlternate = computed<InventoryColumn[]>(() => {
    const cfg = this.config();
    const param = cfg.alternateColumnsParam;
    if (!param || !cfg.alternateColumns) {
      return cfg.columns;
    }
    const value = param === 'tab' ? this.listTab() : param === 'report' ? this.reportType() : this.state.get(param);
    return cfg.alternateColumns[value] ?? cfg.columns;
  });

  readonly columns = computed<InventoryColumn[]>(() =>
    this.columnsForAlternate().filter(
      (column) => !column.requiresPermission || this.perms.has(column.requiresPermission),
    ),
  );
  readonly defaultColumnKeys = computed(() => this.columns().map((column) => column.key));
  readonly columnOrder = computed(() => this.state.columnOrder(this.defaultColumnKeys()));
  readonly hiddenColumns = computed(() => this.state.hiddenColumns());
  readonly activeTabView = computed(() => {
    if (this.screenKey() === 'lots') {
      return this.listTab();
    }
    if (this.screenKey() === 'reports') {
      return this.reportType();
    }
    return '';
  });

  readonly filterValues = computed<Record<string, string>>(() => {
    const params = this.state.params();
    const values: Record<string, string> = {};
    for (const filter of this.config().filters) {
      if (filter.key === 'from') {
        values[filter.key] = this.fromDate();
      } else if (filter.key === 'to') {
        values[filter.key] = this.toDate();
      } else if (filter.key === 'report') {
        values[filter.key] = this.reportType();
      } else if (filter.key === 'warehouse') {
        values[filter.key] = params[filter.key] ?? this.ctx.effectiveCode() ?? '';
      } else {
        values[filter.key] = params[filter.key] ?? '';
      }
    }
    values['tab'] = this.listTab();
    values['report'] = this.reportType();
    return values;
  });

  readonly sortedRows = computed(() =>
    this.sortRows(this.rows(), this.sortField(), this.sortDirection()),
  );

  readonly emptyKey = computed(() => {
    if (this.screenKey() === 'stock-card' && !this.resolvedSkuId()) {
      return 'inventory.stock_card.pick_sku';
    }
    return 'COMMON_NO_DATA';
  });

  readonly showBackorderChip = computed(
    () => this.screenKey() === 'receipts' && this.state.getBool('parent'),
  );
  readonly showMissingBinsChip = computed(
    () => this.screenKey() === 'warehouses' && this.state.getBool('missing_bins'),
  );
  readonly showFrozenBinsChip = computed(
    () => this.screenKey() === 'warehouses' && this.state.getBool('has_frozen_bins'),
  );
  readonly hasChips = computed(
    () => this.showBackorderChip() || this.showMissingBinsChip() || this.showFrozenBinsChip(),
  );
  readonly warehouseContextVisible = computed(() => WAREHOUSE_CONTEXT_SCREENS.has(this.screenKey()));

  readonly rangeErrorText = computed(() =>
    this.rangeInvalid() ? this.i18n.t('inventory.error.INV_DATE_RANGE_INVALID') : '',
  );
  readonly showReportEmptyFilter = computed(
    () =>
      this.screenKey() === 'reports' &&
      this.reportType() === 'xnt' &&
      (!this.fromDate() || !this.toDate()) &&
      !this.loading(),
  );

  /* ------------------------------ drawer state ------------------------------ */

  readonly drawer = computed(() => this.state.get('drawer'));
  readonly drawerId = computed(() => this.state.get('id'));
  readonly createKind = computed<CreateKind>(() => {
    const raw = this.state.get('kind');
    return raw === 'receipt' || raw === 'issue' || raw === 'transfer' || raw === 'stocktake' ? raw : 'receipt';
  });
  readonly canCreateByKind = computed(() =>
    this.createKind() === 'stocktake' ? this.canStocktakeManage() : this.canVoucherManage(),
  );
  readonly reverseKind = computed<'receipt' | 'issue' | 'transfer'>(() => {
    const raw = this.state.get('kind');
    return raw === 'issue' || raw === 'transfer' ? raw : 'receipt';
  });
  readonly locationKind = computed<'zone' | 'rack' | 'bin'>(() => {
    const raw = this.state.get('kind');
    return raw === 'rack' || raw === 'bin' ? raw : 'zone';
  });
  readonly locationWarehouseId = computed(() => {
    const wid = this.state.get('wid');
    if (wid) {
      return wid;
    }
    const warehouseParam = this.state.get('warehouse');
    return warehouseParam && isUuid(warehouseParam) ? warehouseParam : '';
  });
  readonly auditTab = computed(() => this.state.get('auditTab') || 'approval');
  readonly auditEntityType = computed(() => this.state.get('auditEntityType') || this.config().auditEntityType || '');
  readonly auditEntityId = computed(() => (this.auditEntityType() ? this.drawerId() : ''));
  readonly auditParent = computed(() => this.state.get('auditParent'));
  readonly hideToolbarActions = computed(
    () => this.drawer() === 'period-create' || this.drawer() === 'period',
  );
  /** Mobile filter disclosure is route-backed (`?filters=1`) so F5/Back keep the panel open. */
  readonly filtersOpen = computed(() => this.state.get('filters') === '1');

  readonly selectedRow = computed<any | null>(() => {
    const id = this.drawerId();
    if (!id) {
      return null;
    }
    return this.rows().find((row) => this.rowIdentifier(row) === id) ?? null;
  });
  readonly stocktakeRow = computed<StocktakeDto | null>(() =>
    this.drawer() === 'stocktake' ? (this.selectedRow() as StocktakeDto | null) : null,
  );
  readonly periodRow = computed<PeriodDto | null>(() =>
    this.drawer() === 'period' ? (this.selectedRow() as PeriodDto | null) : null,
  );
  readonly lotDrawerLot = computed<LotDto | null>(() => {
    if (this.drawer() !== 'lot' && this.drawer() !== 'lot-hold') {
      return null;
    }
    const id = this.drawerId();
    if (!id) {
      return null;
    }
    return (this.rows() as LotDto[]).find((row) => String(row.id) === id) ?? null;
  });
  readonly lotDrawerSerial = computed<SerialDto | null>(() => {
    if (this.drawer() !== 'lot') {
      return null;
    }
    const serialId = this.state.get('serial');
    if (!serialId) {
      return null;
    }
    return (this.rows() as SerialDto[]).find((row) => String(row.id) === serialId) ?? null;
  });
  readonly stockDrawerRow = computed<any | null>(() =>
    this.drawer() === 'stock' ? this.selectedRow() : null,
  );
  readonly entryDrawerRow = computed<any | null>(() =>
    this.drawer() === 'entry' ? this.selectedRow() : null,
  );

  readonly contextMenuResolver = (row: any, _index: number): ContextMenuItem[] =>
    this.buildContextMenu(row);
  readonly rowPrimaryAction = (row: any): RowPrimaryAction | null => this.buildPrimaryAction(row);

  /* ------------------------------ lifecycle ------------------------------ */

  constructor() {
    effect(() => {
      if (!this.initialized()) {
        return;
      }
      if (!this.canRead()) {
        return;
      }
      const screen = this.screenKey();
      this.ctx.resolveScreen({
        screenKey: screen,
        urlCode: (this.state.params()['warehouse'] ?? '').trim(),
        usesWarehouseFilter: WAREHOUSE_FILTER_SCREENS.has(screen),
        hydrateUrl: WAREHOUSE_URL_SCREENS.has(screen),
        onHydrate: (code) => this.state.patch({ warehouse: code, warehouse_id: null }, true),
      });
      if (!this.ctx.resolved()) {
        this.loading.set(true);
        return;
      }
      if (this.prepareReportDefaults()) {
        return;
      }
      this.requestSkuResolutionIfNeeded();
      const key = this.listKeyValue();
      if (key === this.lastListKey) {
        return;
      }
      this.lastListKey = key;
      this.load();
    });
  }

  ngOnInit(): void {
    const routeKey = String(this.route.snapshot.data['screenKey'] ?? '');
    const key = routeKey || this.runtime.screenKey() || 'stock';
    const cfg = INVENTORY_SCREEN_CONFIGS[key] ?? INVENTORY_SCREEN_CONFIGS['stock'];
    this.config.set(cfg);
    this.readOnly.set(this.runtime.readOnly());
    this.state.bind(`inventory-${cfg.key}`);
    this.ctx.ensureWarehouses();
    this.loadBranches(cfg.key);
    this.initialized.set(true);
  }

  private loadBranches(screenKey: string): void {
    if (screenKey !== 'warehouses' || !this.perms.has('inventory:warehouse:read')) {
      this.branches.set([]);
      this.branchesAvailable.set(false);
      return;
    }
    this.api.getWorkspaceBranches().subscribe({
      next: (res) => {
        this.branches.set(res.data?.items ?? []);
        this.branchesAvailable.set(Boolean(res.data?.available));
      },
      error: () => {
        this.branches.set([]);
        this.branchesAvailable.set(false);
      },
    });
  }

  private prepareReportDefaults(): boolean {
    if (this.screenKey() !== 'reports' || this.reportType() !== 'xnt') {
      return false;
    }
    if (!this.state.has('from') && !this.state.has('to')) {
      if (this.reportDefaultsTried) {
        return false;
      }
      this.reportDefaultsTried = true;
      this.loading.set(true);
      const stored = this.ctx.readReportPeriod();
      this.state.patch(
        stored ? { from: stored.from, to: stored.to } : { from: firstOfMonthIso(), to: todayIso() },
        true,
      );
      return true;
    }
    if (this.fromDate() && this.toDate() && !this.rangeInvalid()) {
      this.ctx.recordReportPeriod(this.fromDate(), this.toDate());
    }
    return false;
  }

  private requestSkuResolutionIfNeeded(): void {
    if (!this.screenUsesSku()) {
      return;
    }
    const code = this.skuCode();
    if (!code || this.skuCache()[code] !== undefined || this.skuMisses()[code] || this.pendingSkuCodes.has(code)) {
      return;
    }
    this.pendingSkuCodes.add(code);
    this.api.listSkus({ q: code, size: 20 }).subscribe({
      next: (res) => {
        this.pendingSkuCodes.delete(code);
        const match = (res.data?.items ?? []).find((item) => String(item.sku_code ?? '').trim() === code);
        if (match?.id) {
          this.skuCache.set({ ...this.skuCache(), [code]: match.id });
        } else {
          this.skuMisses.set({ ...this.skuMisses(), [code]: true });
        }
      },
      error: () => {
        this.pendingSkuCodes.delete(code);
        this.skuMisses.set({ ...this.skuMisses(), [code]: true });
      },
    });
  }

  private listQueryKeys(): readonly string[] {
    return [
      ...LIST_PAGING_QUERY_KEYS,
      ...(SCREEN_LIST_QUERY_KEYS[this.screenKey()] ?? []),
    ];
  }

  private listParamKey(): string {
    const params = this.state.params();
    const picked: Record<string, string> = {};
    for (const key of this.listQueryKeys()) {
      if (params[key] !== undefined) {
        picked[key] = params[key];
      }
    }
    return JSON.stringify(picked);
  }

  private listKeyValue(): string {
    return [
      this.screenKey(),
      this.listParamKey(),
      this.ctx.resolved() ? '1' : '0',
      this.usesWarehouseFilter() ? this.warehouseId() : '',
      this.warehouseForbidden() ? '1' : '0',
      this.resolvedSkuId(),
      this.skuMissing() ? '1' : '0',
      this.skuPending() ? '1' : '0',
      this.resolvedBranchId(),
      this.refreshTick(),
    ].join('|');
  }

  /* ------------------------------ list loading ------------------------------ */

  private load(): void {
    this.exportError.set('');
    if (!this.ctx.resolved() || this.skuPending()) {
      this.loading.set(true);
      return;
    }
    if (this.skuMissing()) {
      this.rows.set([]);
      this.totalItems.set(0);
      this.totalPages.set(0);
      this.loading.set(false);
      this.errorText.set(this.i18n.t('inventory.error.INV_SKU_NOT_FOUND'));
      return;
    }
    if (this.warehouseForbidden()) {
      this.rows.set([]);
      this.totalItems.set(0);
      this.totalPages.set(0);
      this.loading.set(false);
      return;
    }
    this.errorText.set('');

    const key = this.screenKey();
    const page = this.page();
    const size = this.size();
    const direction = this.sortDirection();
    const params = this.state.params();
    const q = (params['q'] ?? '').trim();
    const onSuccess = (data: PageLike<any> | null | undefined, transform?: (items: any[]) => any[]): void => {
      const items = data?.items ?? [];
      this.rows.set(transform ? transform(items) : items);
      this.totalItems.set(Number(data?.total_items ?? 0));
      this.totalPages.set(Number(data?.total_pages ?? 0));
      this.loading.set(false);
    };
    const onError = (err: ApiErrorResponse): void => {
      this.loading.set(false);
      if (this.ctx.handleMemoryForbidden(err?.code, {
        resetUrl: () => this.state.patch({ warehouse: null, warehouse_id: null, page: null }, true),
        retry: () => this.retry(),
      })) {
        this.rows.set([]);
        this.totalItems.set(0);
        this.totalPages.set(0);
        this.errorText.set('');
        return;
      }
      this.rows.set([]);
      this.totalItems.set(0);
      this.totalPages.set(0);
      this.errorText.set(this.errors.text(err));
    };
    const run = (request$: Observable<any>, transform?: (items: any[]) => any[]): void => {
      this.loading.set(true);
      request$.subscribe({
        next: (res) => onSuccess(res.data as PageLike<any> | null | undefined, transform),
        error: (err: ApiErrorResponse) => onError(err),
      });
    };

    switch (key) {
      case 'warehouses': {
        const query: ApiQuery = {
          page, size, sort: this.sortField(), direction,
          q: q || undefined,
          status: params['status'] || undefined,
          branch_id: this.resolvedBranchId() || undefined,
          missing_bins: this.state.getBool('missing_bins') ? true : undefined,
          has_frozen_bins: this.state.getBool('has_frozen_bins') ? true : undefined,
        };
        run(this.api.listWarehouses(query));
        return;
      }
      case 'skus': {
        const query: ApiQuery = {
          page, size, sort: this.sortField(), direction,
          q: q || undefined,
          tracking_mode: params['tracking_mode'] || undefined,
          status: params['status'] || undefined,
        };
        run(this.api.listSkus(query));
        return;
      }
      case 'lots': {
        if (this.listTab() === 'serials') {
          const query: ApiQuery = {
            page, size, sort: this.sortField(), direction,
            sku_id: this.resolvedSkuId() || undefined,
            status: params['status'] || undefined,
            serial_no: (params['serial_no'] ?? '').trim() || undefined,
          };
          run(this.api.listSerials(query));
        } else {
          const query: ApiQuery = {
            page, size, sort: this.sortField(), direction,
            q: q || undefined,
            sku_id: this.resolvedSkuId() || undefined,
            qc_status: params['qc_status'] || undefined,
          };
          run(this.api.listLots(query));
        }
        return;
      }
      case 'stock': {
        const query: ApiQuery = {
          page, size, sort: this.sortField(), direction,
          q: q || undefined,
          warehouse_id: this.warehouseId() || undefined,
          sku_id: this.resolvedSkuId() || undefined,
          below_min: this.state.getBool('below_min') ? true : undefined,
          near_expiry: this.state.getBool('near_expiry') ? true : undefined,
        };
        run(this.api.listStockBalances(query));
        return;
      }
      case 'receipts': {
        const query: ApiQuery = {
          page, size, sort: this.sortField(), direction,
          status: params['status'] || undefined,
          voucher_type: params['voucher_type'] || undefined,
          warehouse_id: this.warehouseId() || undefined,
          parent: this.state.getBool('parent') ? true : undefined,
        };
        run(this.api.listReceipts(query));
        return;
      }
      case 'issues': {
        const query: ApiQuery = {
          page, size, sort: this.sortField(), direction,
          status: params['status'] || undefined,
          voucher_type: params['voucher_type'] || undefined,
          warehouse_id: this.warehouseId() || undefined,
        };
        run(this.api.listIssues(query));
        return;
      }
      case 'transfers': {
        const query: ApiQuery = {
          page, size, sort: this.sortField(), direction,
          status: params['status'] || undefined,
          warehouse_id: this.warehouseId() || undefined,
        };
        run(this.api.listTransfers(query));
        return;
      }
      case 'stocktakes': {
        const query: ApiQuery = {
          page, size, sort: this.sortField(), direction,
          status: params['status'] || undefined,
          warehouse_id: this.warehouseId() || undefined,
        };
        run(this.api.listStocktakes(query), (items) =>
          items.map((item: any) => ({
            ...item,
            warehouse_name: this.stocktakeWarehouseText(item),
          })),
        );
        return;
      }
      case 'stock-card': {
        if (!this.resolvedSkuId()) {
          this.rows.set([]);
          this.totalItems.set(0);
          this.totalPages.set(0);
          this.loading.set(false);
          return;
        }
        if (this.rangeInvalid()) {
          this.rows.set([]);
          this.totalItems.set(0);
          this.totalPages.set(0);
          this.loading.set(false);
          return;
        }
        const range = toInstantRange(this.fromDate(), this.toDate());
        const query: ApiQuery = {
          page, size, sort: this.sortField(), direction,
          sku_id: this.resolvedSkuId(),
          warehouse_id: this.warehouseId() || undefined,
          lot_id: params['lot_id'] || undefined,
          from: range.from,
          to: range.to,
        };
        run(this.api.stockCard(query));
        return;
      }
      case 'reports': {
        if (this.reportType() === 'aging') {
          const query: ApiQuery = {
            page, size, sort: this.sortField(), direction,
            warehouse_id: this.warehouseId() || undefined,
            bucket: params['bucket'] || undefined,
          };
          run(this.api.agingReport(query));
          return;
        }
        if (!this.fromDate() || !this.toDate() || this.rangeInvalid()) {
          this.rows.set([]);
          this.totalItems.set(0);
          this.totalPages.set(0);
          this.loading.set(false);
          return;
        }
        const range = toInstantRange(this.fromDate(), this.toDate());
        const query: ApiQuery = {
          page, size, sort: this.sortField(), direction,
          warehouse_id: this.warehouseId() || undefined,
          sku_id: this.resolvedSkuId() || undefined,
          from: range.from,
          to: range.to,
        };
        run(this.api.xntReport(query));
        return;
      }
      case 'period-locks': {
        const query: ApiQuery = { page, size, sort: this.sortField(), direction };
        run(this.api.listPeriods(query));
        return;
      }
      default:
        this.loading.set(false);
        return;
    }
  }

  private stocktakeWarehouseText(item: any): string {
    const code = String(item?.warehouse_code ?? '').trim();
    const name = String(item?.warehouse_name ?? '').trim();
    if (code && name) {
      return `${code} - ${name}`;
    }
    return name || code;
  }

  rowSkuText(row: any): string {
    return codeNameLabel(row?.sku_code, row?.sku_name);
  }

  rowWarehouseText(row: any): string {
    return codeNameLabel(row?.warehouse_code, row?.warehouse_name);
  }

  rowBinText(row: any): string {
    return codeNameLabel(row?.bin_code, row?.bin_name) || this.i18n.t('inventory.bin.unassigned');
  }

  rowLotText(row: any): string {
    return String(row?.lot_no ?? '').trim() || this.i18n.t('inventory.lot.no_lot');
  }

  private sortRows(rows: any[], field: string, direction: 'asc' | 'desc'): any[] {
    if (!field) {
      return rows;
    }
    const factor = direction === 'asc' ? 1 : -1;
    const column = this.columnsForAlternate().find((item) => item.key === field);
    const type = column?.cellType ?? 'text';
    const list = [...rows];
    list.sort((left, right) => {
      const a = left?.[field];
      const b = right?.[field];
      const aEmpty = a === null || a === undefined || a === '';
      const bEmpty = b === null || b === undefined || b === '';
      if (aEmpty && bEmpty) {
        return this.tieBreak(left, right);
      }
      if (aEmpty) {
        return 1;
      }
      if (bEmpty) {
        return -1;
      }
      let comparison: number;
      if (type === 'number') {
        comparison = Number(a) - Number(b);
      } else if (type === 'date' || type === 'dateOnly') {
        comparison = this.timeValue(a) - this.timeValue(b);
      } else if (type === 'bool') {
        comparison = (a === true || a === 'true' ? 1 : 0) - (b === true || b === 'true' ? 1 : 0);
      } else if (type === 'enum' || type === 'badge') {
        comparison = String(a).localeCompare(String(b), undefined, { sensitivity: 'base' });
      } else {
        comparison = String(a).localeCompare(String(b), undefined, { sensitivity: 'base', numeric: true });
      }
      if (comparison !== 0 && Number.isFinite(comparison)) {
        return comparison * factor;
      }
      return this.tieBreak(left, right);
    });
    return list;
  }

  private timeValue(value: unknown): number {
    const parsed = new Date(String(value)).getTime();
    return Number.isNaN(parsed) ? 0 : parsed;
  }

  private tieBreak(left: any, right: any): number {
    return this.rowIdentifier(left).localeCompare(this.rowIdentifier(right));
  }

  private rowIdentifier(row: any): string {
    const cfg = this.config();
    const direct = row?.[cfg.rowIdKey];
    if (direct !== null && direct !== undefined && String(direct).trim() !== '') {
      return String(direct);
    }
    if (cfg.rowKeyFields?.length) {
      return cfg.rowKeyFields
        .map((field) => row?.[field])
        .filter((part) => part !== null && part !== undefined && String(part).trim() !== '')
        .map((part) => String(part))
        .join('-');
    }
    return '';
  }

  retry(): void {
    this.lastListKey = '';
    this.refreshTick.update((value) => value + 1);
  }

  refreshList(): void {
    this.refreshTick.update((value) => value + 1);
  }

  goHome(): void {
    void this.router.navigate(['/home']);
  }

  /* ------------------------------ filters / table events ------------------------------ */

  onFilterChange(change: InventoryFilterChange): void {
    const key = change.key;
    let value = change.value ?? '';
    const patch: Record<string, string | number | null> = { page: null };
    if (key === 'report') {
      patch['report'] = value === 'aging' ? 'aging' : null;
    } else if (key === 'from' || key === 'to') {
      const raw = value.trim();
      patch[key] = raw && DATE_PATTERN.test(raw) ? raw : null;
    } else if (key === 'warehouse') {
      if (value) {
        this.ctx.selectWarehouse(value);
      } else {
        this.ctx.selectAll();
      }
      patch['warehouse'] = value || null;
      patch['warehouse_id'] = null;
    } else if (key === 'sku') {
      patch['sku'] = value || null;
      patch['sku_id'] = null;
    } else if (['missing_bins', 'has_frozen_bins', 'below_min', 'near_expiry'].includes(key)) {
      patch[key] = value ? 'true' : null;
    } else {
      patch[key] = value || null;
    }
    this.state.patch(patch);
  }

  onSortChange(event: { field: string; direction: 'asc' | 'desc' }): void {
    const direction = event.direction === 'asc' ? 'asc' : 'desc';
    this.state.patch({
      sort: event.field || null,
      direction,
      page: null,
    });
  }

  onPageChange(page: number): void {
    this.state.patch({ page: page > 0 ? page : null });
  }

  onSizeChange(size: number): void {
    const next = SIZES.includes(size) ? size : 100;
    this.state.patch({ size: next === 100 ? null : next, page: null });
  }

  onOrderChange(keys: string[]): void {
    this.state.setColumnOrder(keys);
  }

  onHiddenChange(keys: string[]): void {
    this.state.setHiddenColumns(keys);
  }

  onColumnsReset(): void {
    this.state.resetColumns(this.defaultColumnKeys());
  }

  onRefresh(): void {
    if (this.loading()) {
      return;
    }
    this.lastListKey = '';
    this.refreshTick.update((value) => value + 1);
  }

  toggleFilters(): void {
    this.state.patch({ filters: this.filtersOpen() ? null : '1' });
  }

  onViewChange(view: string): void {
    if (this.screenKey() === 'lots') {
      this.state.patch({ tab: view === 'serials' ? 'serials' : null, page: null });
      return;
    }
    if (this.screenKey() === 'reports') {
      this.state.patch({ report: view === 'aging' ? 'aging' : null, page: null });
    }
  }

  onAction(actionKey: string): void {
    if (actionKey === 'create') {
      this.openCreate();
      return;
    }
    if (actionKey === 'close' && this.screenKey() === 'period-locks') {
      this.state.patch({ drawer: 'period-create', id: null, confirm: null, unlock: null });
      return;
    }
    if (actionKey === 'export' && this.screenKey() === 'reports') {
      this.exportXnt();
    }
  }

  private openCreate(): void {
    const key = this.screenKey();
    if (key === 'receipts' || key === 'issues' || key === 'transfers' || key === 'stocktakes') {
      const kind = key === 'receipts' ? 'receipt' : key === 'issues' ? 'issue' : key === 'transfers' ? 'transfer' : 'stocktake';
      this.state.patch({ drawer: 'create', kind, id: null, step: null, confirm: null });
      return;
    }
    if (key === 'warehouses' || key === 'skus') {
      this.state.patch({ drawer: 'create', kind: null, id: null, step: null, confirm: null, edit: null });
    }
  }

  private exportXnt(): void {
    if (this.screenKey() !== 'reports' || this.reportType() !== 'xnt' || this.exportBusy()) {
      return;
    }
    this.exportError.set('');
    const from = this.fromDate();
    const to = this.toDate();
    if (!from || !to || this.rangeInvalid()) {
      this.exportError.set(this.i18n.t('inventory.error.INV_DATE_RANGE_INVALID'));
      return;
    }
    const range = toInstantRange(from, to);
    this.exportBusy.set(true);
    this.api.exportXntCsv({
      from: range.from,
      to: range.to,
      warehouse_id: this.warehouseId() || undefined,
      sku_id: this.resolvedSkuId() || undefined,
      format: 'csv',
    }).subscribe({
      next: (result) => {
        this.exportBusy.set(false);
        this.downloadBlob(result.blob, result.filename || 'inventory-xnt.csv');
        this.toast.notify('success', 'inventory.report.export.success');
      },
      error: (err: ApiErrorResponse) => {
        this.exportBusy.set(false);
        const mapped = this.errors.map(err);
        this.exportError.set(mapped.message);
      },
    });
  }

  private downloadBlob(blob: Blob, filename: string): void {
    if (typeof document === 'undefined' || typeof URL === 'undefined') {
      return;
    }
    const url = URL.createObjectURL(blob);
    const link = document.createElement('a');
    link.href = url;
    link.download = filename || 'inventory-xnt.csv';
    link.style.display = 'none';
    document.body.appendChild(link);
    link.click();
    link.remove();
    setTimeout(() => URL.revokeObjectURL(url), 1000);
  }

  clearParam(key: string): void {
    this.state.patch({ [key]: null, page: null });
  }

  onContextWarehouseChange(event: Event): void {
    const code = (event.target as HTMLSelectElement).value;
    this.onContextWarehouseSelect(code);
  }

  onContextWarehouseSelect(code: string): void {
    if (code) {
      this.ctx.selectWarehouse(code);
    } else {
      this.ctx.selectAll();
    }
    this.state.patch({ warehouse: code || null, warehouse_id: null, page: null });
  }

  onWarehousePickerChange(code: string): void {
    this.onContextWarehouseSelect(code);
  }

  onForgetWarehouse(): void {
    this.ctx.forgetWarehouse();
    this.state.patch({ warehouse: null, warehouse_id: null, page: null });
  }

  readonly contextValueText = computed(() => {
    const warehouse = this.selectedWarehouse();
    return warehouse
      ? `${warehouse.code} - ${warehouse.name}`
      : this.i18n.t('inventory.context.warehouse.all');
  });

  readonly showForgetWarehouse = computed(
    () => this.ctx.hasStoredWarehouse() || Boolean(this.state.params()['warehouse']),
  );

  readonly contextWarehouseOptions = computed<SelectOption[]>(() => [
    { value: '', id: `${this.hostId()}-warehouse-picker-option-all`, labelKey: 'inventory.context.warehouse.all' },
    ...this.warehouses().map((warehouse) => ({
      value: warehouse.code,
      id: `${this.hostId()}-warehouse-picker-option-${warehouse.id}`,
      label: `${warehouse.code} - ${warehouse.name}`,
    })),
  ]);

  clearWarehouseContext(): void {
    this.ctx.clearStoredWarehouseForForbiddenReset();
    this.state.patch({ warehouse: null, warehouse_id: null, page: null }, true);
  }

  selectedWarehouseText(): string {
    return this.contextValueText();
  }

  /* ------------------------------ row actions / context menu ------------------------------ */

  private buildPrimaryAction(row: any): RowPrimaryAction | null {
    const status = String(row?.status ?? '');
    switch (this.screenKey()) {
      case 'receipts':
        if (status === 'READY_TO_RECEIVE' && this.canVoucherPost()) {
          return { action: 'receive', labelKey: 'inventory.action.receive' };
        }
        if (status === 'IN_QC' && this.canVoucherPost()) {
          return { action: 'qc', labelKey: 'inventory.action.qc' };
        }
        return null;
      case 'issues':
        if (status === 'DRAFT' && this.canVoucherPost()) {
          return { action: 'pick', labelKey: 'inventory.action.pick' };
        }
        if (status === 'READY_TO_DISPATCH' && this.canVoucherPost()) {
          return { action: 'post', labelKey: 'inventory.action.post' };
        }
        return null;
      case 'transfers':
        if (status === 'READY_TO_DISPATCH' && this.canVoucherPost()) {
          return { action: 'dispatch', labelKey: 'inventory.action.dispatch' };
        }
        if (status === 'IN_TRANSIT' && this.canVoucherPost()) {
          return { action: 'receive', labelKey: 'inventory.action.receive' };
        }
        if (status === 'RECEIVED_WITH_DISCREPANCY' && this.canApprove()) {
          return { action: 'resolve', labelKey: 'inventory.action.resolve' };
        }
        return null;
      case 'stocktakes':
        if (status === 'DRAFT' && this.canStocktakeManage()) {
          return { action: 'start', labelKey: 'inventory.action.start' };
        }
        if (status === 'COUNTING' && this.canStocktakeManage()) {
          return { action: 'review', labelKey: 'inventory.action.review' };
        }
        if (status === 'REVIEWING' && this.canApprove()) {
          return { action: 'approve', labelKey: 'inventory.action.approve' };
        }
        return null;
      default:
        return null;
    }
  }

  onRowAction(payload: { action: string; row: any }): void {
    const { action, row } = payload;
    if (action === 'view_detail') {
      this.openRowDetail(row);
      return;
    }
    if (action === 'receive') {
      if (this.screenKey() === 'receipts') {
        this.openReceipt(row);
      } else if (this.screenKey() === 'transfers') {
        this.openTransfer(row);
      }
      return;
    }
    if (action === 'qc') {
      this.openReceipt(row);
      return;
    }
    if (action === 'pick' || action === 'post') {
      this.openIssue(row);
      return;
    }
    if (action === 'dispatch' || action === 'resolve') {
      this.openTransfer(row);
      return;
    }
    if (action === 'start' || action === 'review' || action === 'approve') {
      this.openStocktake(row);
    }
  }

  private openRowDetail(row: any): void {
    const key = this.screenKey();
    const id = String(row?.id ?? '');
    switch (key) {
      case 'warehouses':
        this.state.patch({
          drawer: 'warehouse', id, tab: 'info', edit: null, confirm: null, highlight: null,
        });
        return;
      case 'skus':
        this.state.patch({ drawer: 'sku', id, edit: null, confirm: null });
        return;
      case 'lots':
        if (this.listTab() === 'serials') {
          this.state.patch({ drawer: 'lot', serial: id, id: null, hold: null });
        } else {
          this.state.patch({ drawer: 'lot', id, serial: null, hold: null });
        }
        return;
      case 'stock':
        this.state.patch({ drawer: 'stock', id: this.rowIdentifier(row) });
        return;
      case 'stock-card':
        this.state.patch({ drawer: 'entry', id: this.rowIdentifier(row) });
        return;
      case 'receipts':
        this.openReceipt(row);
        return;
      case 'issues':
        this.openIssue(row);
        return;
      case 'transfers':
        this.openTransfer(row);
        return;
      case 'stocktakes':
        this.openStocktake(row);
        return;
      case 'period-locks':
        this.state.patch({ drawer: 'period', id, unlock: null, confirm: null });
        return;
      default:
        return;
    }
  }

  private openReceipt(row: any): void {
    this.state.patch({ drawer: 'receipt', id: String(row?.id ?? ''), step: 1, confirm: null });
  }

  private openIssue(row: any): void {
    const step = String(row?.status ?? '') === 'READY_TO_DISPATCH' ? 3 : 1;
    this.state.patch({ drawer: 'issue', id: String(row?.id ?? ''), step, confirm: null });
  }

  private openTransfer(row: any): void {
    const status = String(row?.status ?? '');
    const step = status === 'RECEIVED_WITH_DISCREPANCY' || status === 'POSTED' ? 3 : 1;
    this.state.patch({
      drawer: 'transfer', id: String(row?.id ?? ''), step, confirm: null, resolveLine: null,
    });
  }

  private openStocktake(row: any): void {
    const status = String(row?.status ?? '');
    const step = status === 'REVIEWING' ? 2 : status === 'POSTED' ? 3 : 1;
    this.state.patch({ drawer: 'stocktake', id: String(row?.id ?? ''), step, confirm: null });
  }

  private openEdit(row: any): void {
    const key = this.screenKey();
    if (key === 'warehouses') {
      this.state.patch({ drawer: 'warehouse', id: String(row?.id ?? ''), edit: '1', tab: 'info', confirm: null });
      return;
    }
    if (key === 'skus') {
      this.state.patch({ drawer: 'sku', id: String(row?.id ?? ''), edit: '1', confirm: null });
    }
  }

  private openWarehouseStatus(row: any): void {
    this.state.patch({
      drawer: 'warehouse', id: String(row?.id ?? ''), confirm: 'status', edit: null, tab: 'info',
    });
  }

  private applyFilterQ(value: string): void {
    this.state.patch({ q: value || null, page: null });
  }

  private openLotHold(lotId: string, hold: boolean): void {
    this.state.patch({
      drawer: 'lot-hold', id: lotId, hold: hold ? '1' : '0', serial: null,
    });
  }

  private openReverse(kind: 'receipt' | 'issue' | 'transfer', id: string): void {
    this.state.patch({
      drawer: 'reverse', id, kind, confirm: null, step: null, resolveLine: null,
    });
  }

  private openAuditFor(entityType: string, entityId: string, parent: string): void {
    this.state.patch({
      drawer: 'audit',
      id: entityId,
      auditTab: 'approval',
      auditEntityType: entityType || null,
      auditParent: parent || null,
      confirm: null,
    });
  }

  private submitReceipt(row: any): void {
    if (this.actionBusy() || !this.canVoucherManage()) {
      return;
    }
    this.actionBusy.set(true);
    this.errorText.set('');
    this.api.submitReceipt(String(row.id)).subscribe({
      next: () => {
        this.actionBusy.set(false);
        this.toast.notify('success', 'inventory.toast.receipt_submitted', {
          voucher_no: row.voucher_no ?? '',
        });
        this.refreshList();
      },
      error: (err: ApiErrorResponse) => {
        this.actionBusy.set(false);
        this.errorText.set(this.errors.text(err));
        if (err?.code === 'ERR_VOUCHER_INVALID_STATE') {
          this.refreshList();
        }
      },
    });
  }

  private goStockCard(skuCode: string, warehouseCode: string): void {
    if (!skuCode) {
      return;
    }
    const queryParams: Record<string, string> = { sku: skuCode };
    if (warehouseCode) {
      queryParams['warehouse'] = warehouseCode;
    }
    void this.router.navigate(['/stock-card'], { queryParams });
  }

  private clickColumns(): void {
    if (typeof document === 'undefined') {
      return;
    }
    const button = document.getElementById(`${this.hostId()}-columns-btn`) as HTMLButtonElement | null;
    button?.click();
  }

  private buildContextMenu(row: any): ContextMenuItem[] {
    const key = this.screenKey();
    const status = String(row?.status ?? '');
    const items: ContextMenuItem[] = [];
    const add = (suffix: string, labelKey: string, icon: IconName, action: () => void): void => {
      items.push({
        id: `${this.hostId()}-context-menu-${suffix}`,
        labelKey,
        icon,
        action,
      });
    };

    if (key !== 'reports') {
      add('view-detail', 'inventory.context.view_detail', IconName.LIST, () => this.openRowDetail(row));
    }

    switch (key) {
      case 'warehouses':
        if (this.canWarehouseManage()) {
          add('edit', 'COMMON_EDIT', IconName.EDIT, () => this.openEdit(row));
          add('toggle-status', 'inventory.context.status_toggle', IconName.CHECK_CIRCLE, () => this.openWarehouseStatus(row));
        }
        if (row?.code) {
          add('filter-value', 'inventory.context.filter_value', IconName.FILTER, () => this.applyFilterQ(String(row.code)));
        }
        if (this.canAudit() && row?.id) {
          add('audit', 'inventory.action.audit', IconName.CLOCK, () => this.openAuditFor('WAREHOUSE', String(row.id), 'warehouse'));
        }
        break;
      case 'skus':
        if (this.canSkuManage()) {
          add('edit', 'COMMON_EDIT', IconName.EDIT, () => this.openEdit(row));
          add('status-toggle', 'inventory.context.status_toggle', IconName.CHECK_CIRCLE, () => this.openSkuStatus(row));
        }
        if (row?.sku_code) {
          add('filter-value', 'inventory.context.filter_value', IconName.FILTER, () => this.applyFilterQ(String(row.sku_code)));
          add('view-card', 'inventory.context.view_card', IconName.TABLE, () =>
            this.goStockCard(String(row.sku_code), this.ctx.effectiveCode()),
          );
        }
        if (this.canAudit() && row?.id) {
          add('audit', 'inventory.action.audit', IconName.CLOCK, () => this.openAuditFor('SKU', String(row.id), 'sku'));
        }
        break;
      case 'lots':
        if (this.listTab() === 'serials') {
          if (row?.sku_code) {
            add('view-card', 'inventory.context.view_card', IconName.TABLE, () =>
              this.goStockCard(
                String(row.sku_code),
                String(row.current_warehouse_code || this.ctx.effectiveCode() || ''),
              ),
            );
          }
          if (row?.serial_no) {
            const serialNo = String(row.serial_no);
            add('filter-value', 'inventory.context.filter_value', IconName.FILTER, () =>
              this.state.patch({ tab: 'serials', serial_no: serialNo, page: null }),
            );
          }
        } else {
          if (row?.sku_code) {
            add('view-card', 'inventory.context.view_card', IconName.TABLE, () =>
              this.goStockCard(String(row.sku_code), this.ctx.effectiveCode()),
            );
          }
          if (this.canSkuManage() && row?.id) {
            const blocked = row.qc_status === 'BLOCKED' || row.qc_status === 'FAIL';
            if (!blocked) {
              add('hold-lot', 'inventory.context.hold_lot', IconName.LOCK, () => this.openLotHold(String(row.id), true));
            } else {
              add('unhold-lot', 'inventory.context.unhold_lot', IconName.ROTATE_CCW, () => this.openLotHold(String(row.id), false));
            }
          }
          if (row?.lot_no) {
            add('filter-value', 'inventory.context.filter_value', IconName.FILTER, () => this.applyFilterQ(String(row.lot_no)));
          }
          if (this.canAudit() && row?.id) {
            add('audit', 'inventory.action.audit', IconName.CLOCK, () => this.openAuditFor('LOT', String(row.id), 'lot'));
          }
        }
        break;
      case 'stock':
        if (row?.sku_code) {
          add('view-card', 'inventory.context.view_card', IconName.TABLE, () =>
            this.goStockCard(String(row.sku_code), String(row.warehouse_code ?? '')),
          );
          if (this.canVoucherManage()) {
            add('create-receipt', 'inventory.context.create_receipt', IconName.FILE_PLUS, () => {
              const queryParams: Record<string, string> = {
                drawer: 'create', kind: 'receipt', sku: String(row.sku_code),
              };
              if (row.warehouse_code) {
                queryParams['warehouse'] = String(row.warehouse_code);
              }
              void this.router.navigate(['/receipts'], { queryParams });
            });
            add('create-issue', 'inventory.context.create_issue', IconName.FILE_PLUS, () => {
              const queryParams: Record<string, string> = {
                drawer: 'create', kind: 'issue', sku: String(row.sku_code),
              };
              if (row.warehouse_code) {
                queryParams['warehouse'] = String(row.warehouse_code);
              }
              void this.router.navigate(['/issues'], { queryParams });
            });
          }
          if (this.canSkuManage() && row?.lot_id) {
            add('hold-lot', 'inventory.context.hold_lot', IconName.LOCK, () => this.openLotHold(String(row.lot_id), true));
          }
          add('filter-value', 'inventory.context.filter_value', IconName.FILTER, () => this.applyFilterQ(String(row.sku_code)));
        }
        break;
      case 'stock-card':
        break;
      case 'receipts':
        if (status === 'DRAFT' && this.canVoucherManage()) {
          add('submit', 'inventory.context.submit', IconName.SEND, () => this.submitReceipt(row));
        }
        if (status === 'READY_TO_RECEIVE' && this.canVoucherPost()) {
          add('receive', 'inventory.action.receive', IconName.DOWNLOAD, () => this.openReceipt(row));
        }
        if (status === 'IN_QC' && this.canVoucherPost()) {
          add('qc', 'inventory.action.qc', IconName.CHECK_SQUARE, () => this.openReceipt(row));
        }
        if (status === 'POSTED' && this.canApprove()) {
          add('reverse', 'inventory.reverse.title', IconName.ROTATE_CCW, () => this.openReverse('receipt', String(row.id)));
        }
        if (this.canAudit() && row?.id) {
          add('audit', 'inventory.action.audit', IconName.CLOCK, () => this.openAuditFor('VOUCHER', String(row.id), 'receipt'));
        }
        break;
      case 'issues':
        if (status === 'DRAFT' && this.canVoucherPost()) {
          add('pick', 'inventory.action.pick', IconName.PACKAGE, () => this.openIssue(row));
        }
        if (status === 'READY_TO_DISPATCH' && this.canVoucherPost()) {
          add('post', 'inventory.action.post', IconName.SEND, () => this.openIssue(row));
        }
        if (status === 'POSTED' && this.canApprove()) {
          add('reverse', 'inventory.reverse.title', IconName.ROTATE_CCW, () => this.openReverse('issue', String(row.id)));
        }
        if (this.canAudit() && row?.id) {
          add('audit', 'inventory.action.audit', IconName.CLOCK, () => this.openAuditFor('VOUCHER', String(row.id), 'issue'));
        }
        break;
      case 'transfers':
        if (status === 'READY_TO_DISPATCH' && this.canVoucherPost()) {
          add('dispatch', 'inventory.action.dispatch', IconName.SEND, () => this.openTransfer(row));
        }
        if (status === 'IN_TRANSIT' && this.canVoucherPost()) {
          add('receive', 'inventory.action.receive', IconName.DOWNLOAD, () => this.openTransfer(row));
        }
        if (status === 'RECEIVED_WITH_DISCREPANCY' && this.canApprove()) {
          add('resolve', 'inventory.action.resolve', IconName.CHECK_CIRCLE, () => this.openTransfer(row));
        }
        if (status === 'POSTED' && this.canApprove()) {
          add('reverse', 'inventory.reverse.title', IconName.ROTATE_CCW, () => this.openReverse('transfer', String(row.id)));
        }
        if (this.canAudit() && row?.id) {
          add('audit', 'inventory.action.audit', IconName.CLOCK, () => this.openAuditFor('VOUCHER', String(row.id), 'transfer'));
        }
        break;
      case 'stocktakes':
        if (status === 'DRAFT' && this.canStocktakeManage()) {
          add('start', 'inventory.action.start', IconName.CHECK_SQUARE, () => this.openStocktake(row));
        }
        if (status === 'COUNTING' && this.canStocktakeManage()) {
          add('count', 'inventory.action.count', IconName.LIST, () => this.openStocktake(row));
          add('review', 'inventory.action.review', IconName.SEND, () => this.openStocktake(row));
        }
        if (status === 'REVIEWING' && this.canApprove()) {
          add('approve', 'inventory.action.approve', IconName.CHECK_CIRCLE, () => this.openStocktake(row));
        }
        if (this.canAudit() && row?.id) {
          add('audit', 'inventory.action.audit', IconName.CLOCK, () => this.openAuditFor('STOCKTAKE_SESSION', String(row.id), 'stocktake'));
        }
        break;
      case 'period-locks':
        if (status === 'ACTIVE' && this.canPeriodManage()) {
          add('unlock', 'inventory.action.unlock', IconName.KEY, () =>
            this.state.patch({ drawer: 'period', id: String(row.id), unlock: '1', confirm: null }),
          );
        }
        if (this.canAudit() && row?.id) {
          add('audit', 'inventory.action.audit', IconName.CLOCK, () => this.openAuditFor('PERIOD_LOCK', String(row.id), 'period'));
        }
        break;
      default:
        break;
    }

    add('columns', 'COMMON_COLUMNS', IconName.COLUMNS, () => this.clickColumns());
    return items;
  }

  /* ------------------------------ drawer events ------------------------------ */

  onWarehouseCreated(id: string): void {
    this.refreshList();
    this.api.getWarehouse(id).subscribe({
      next: (res) => {
        const binMode = String(res.data?.bin_mode ?? 'NONE');
        this.state.patch({
          drawer: 'warehouse',
          id,
          tab: binMode !== 'NONE' ? 'locations' : 'info',
          kind: null,
          confirm: null,
          edit: null,
          wid: null,
          zone: null,
          rack: null,
          binCode: null,
          freeze: null,
          highlight: null,
        });
      },
      error: () => {
        this.state.patch({ drawer: 'warehouse', id, tab: 'info', kind: null, confirm: null, edit: null });
      },
    });
  }

  onSkuCreated(id: string): void {
    this.refreshList();
    this.state.patch({ drawer: 'sku', id, edit: null, confirm: null, kind: null });
  }

  onOpenLocation(event: LocationRequest): void {
    this.state.patch({
      drawer: 'location',
      kind: event.kind,
      wid: this.drawerId() || null,
      zone: event.zoneId ?? null,
      rack: event.rackId ?? null,
      confirm: null,
      edit: null,
    });
  }

  onOpenFreeze(event: FreezeRequestEvent): void {
    const wid = this.drawerId();
    this.state.patch({
      drawer: 'bin-freeze',
      id: event.binId,
      wid: wid || null,
      binCode: event.binCode,
      freeze: event.freeze ? '1' : '0',
      confirm: null,
      edit: null,
    });
  }

  onWarehouseAudit(entityId: string): void {
    this.openAuditFor('WAREHOUSE', entityId, 'warehouse');
  }

  onDrawerAudit(parent: 'receipt' | 'issue' | 'transfer' | 'stocktake', entityId: string): void {
    const entityType = parent === 'stocktake' ? 'STOCKTAKE_SESSION' : 'VOUCHER';
    this.openAuditFor(entityType, entityId, parent);
  }

  onDrawerReverse(event: { kind: string; id: string }): void {
    const kind = event.kind === 'issue' || event.kind === 'transfer' ? event.kind : 'receipt';
    this.openReverse(kind, event.id);
  }

  onStocktakeVoucherOpen(event: { voucherType: string; id: string }): void {
    const isLoss = event.voucherType.includes('LOSS');
    const queryParams: Record<string, string> = {
      drawer: isLoss ? 'issue' : 'receipt',
      id: event.id,
      step: '1',
    };
    const code = this.ctx.effectiveCode();
    if (code) {
      queryParams['warehouse'] = code;
    }
    void this.router.navigate([isLoss ? '/issues' : '/receipts'], { queryParams });
  }

  onLocationSaved(): void {
    this.refreshList();
  }

  onLocationClosed(): void {
    const warehouseId = this.state.get('id') || this.locationWarehouseId();
    if (warehouseId && this.screenKey() === 'warehouses') {
      this.state.patch({
        drawer: 'warehouse',
        id: warehouseId,
        tab: 'locations',
        kind: null,
        wid: null,
        zone: null,
        rack: null,
        confirm: null,
        edit: null,
      });
    } else {
      this.state.patch({
        drawer: null, id: null, kind: null, wid: null, zone: null, rack: null, confirm: null,
      });
    }
  }

  onBinFreezeSaved(): void {
    this.refreshList();
  }

  onBinFreezeClosed(): void {
    const wid = this.state.get('wid');
    if (wid) {
      this.state.patch({
        drawer: 'warehouse',
        id: wid,
        tab: 'locations',
        wid: null,
        binCode: null,
        freeze: null,
        confirm: null,
      });
    } else {
      this.state.patch({
        drawer: null, id: null, wid: null, binCode: null, freeze: null, confirm: null,
      });
    }
  }

  onLotSaved(): void {
    this.refreshList();
  }

  onLotRequestHold(hold: boolean): void {
    this.state.patch({ drawer: 'lot-hold', hold: hold ? '1' : '0' });
  }

  onLotClosed(): void {
    if (this.state.get('drawer') === 'lot-hold') {
      this.state.patch({ drawer: 'lot', hold: null });
    } else {
      this.state.patch({ drawer: null, id: null, serial: null, hold: null });
    }
  }

  onPeriodSaved(): void {
    this.refreshList();
  }

  onPeriodClosed(): void {
    this.state.patch({ drawer: null, id: null, confirm: null, unlock: null });
  }

  onAuditClose(): void {
    const parent = this.auditParent();
    const id = this.drawerId();
    if (!parent) {
      this.state.patch({
        drawer: null, id: null, auditTab: null, auditEntityType: null, auditParent: null, confirm: null,
      });
      return;
    }
    const row = this.rows().find((item) => this.rowIdentifier(item) === id);
    const status = String(row?.status ?? '');
    const step =
      parent === 'stocktake'
        ? status === 'REVIEWING' ? 2 : status === 'POSTED' ? 3 : 1
        : parent === 'issue' && status === 'READY_TO_DISPATCH'
          ? 3
          : parent === 'transfer' && (status === 'RECEIVED_WITH_DISCREPANCY' || status === 'POSTED')
            ? 3
            : 1;
    const patch: Record<string, string | number | null> = {
      drawer: parent,
      id,
      auditTab: null,
      auditEntityType: null,
      auditParent: null,
      confirm: null,
      step,
    };
    if (parent === 'warehouse') {
      patch['tab'] = 'info';
      patch['edit'] = null;
    }
    this.state.patch(patch);
  }

  onAuditTabChange(tab: string): void {
    this.state.patch({ auditTab: tab === 'approval' ? null : tab });
  }

  closeStockDrawer(): void {
    this.state.patch({ drawer: null, id: null });
  }

  closeEntryDrawer(): void {
    this.state.patch({ drawer: null, id: null });
  }

  stockCardFromStock(): void {
    const row = this.stockDrawerRow();
    if (!row) {
      return;
    }
    const queryParams: Record<string, string> = {};
    if (row.sku_code) {
      queryParams['sku'] = String(row.sku_code);
    }
    if (row.warehouse_code) {
      queryParams['warehouse'] = String(row.warehouse_code);
    }
    void this.router.navigate(['/stock-card'], { queryParams });
  }

  private navigateVoucherCreate(kind: 'receipt' | 'issue', row: any): void {
    if (!row?.sku_code || !this.canVoucherManage()) {
      return;
    }
    const queryParams: Record<string, string> = {
      drawer: 'create',
      kind,
      sku: String(row.sku_code),
    };
    if (row.warehouse_code) {
      queryParams['warehouse'] = String(row.warehouse_code);
    }
    void this.router.navigate([kind === 'receipt' ? '/receipts' : '/issues'], { queryParams });
  }

  createReceiptFromStock(): void {
    this.navigateVoucherCreate('receipt', this.stockDrawerRow());
  }

  createIssueFromStock(): void {
    this.navigateVoucherCreate('issue', this.stockDrawerRow());
  }

  /** DES-UI-S13-005 §4.4 — one-click "new voucher for the same warehouse". */
  onCreateNext(event: { kind: 'receipt' | 'issue' | 'transfer' | 'stocktake'; warehouseCode: string }): void {
    if (this.drawer() === 'create') {
      return;
    }
    const code = String(event.warehouseCode ?? '').trim();
    if (!code) {
      return;
    }
    if (this.ctx.warehouses().some((item) => item.code === code)) {
      this.ctx.selectWarehouse(code);
    }
    this.state.patch({
      drawer: 'create',
      kind: event.kind,
      id: null,
      step: null,
      confirm: null,
      edit: null,
      warehouse: code,
      warehouse_id: null,
    });
  }

  private openSkuStatus(row: any): void {
    this.state.patch({
      drawer: 'sku', id: String(row?.id ?? ''), confirm: 'status', edit: null,
    });
  }

  /* ------------------------------ display helpers ------------------------------ */

  qty(value: unknown): string {
    return formatQty(value);
  }

  date(value: unknown): string {
    return formatDate(value);
  }

  dateOnly(value: unknown): string {
    return formatDateOnly(value);
  }

  month(value: unknown): string {
    return formatMonth(value);
  }

  movementTypeLabel(value: unknown): string {
    const raw = String(value ?? '');
    if (!raw) {
      return '';
    }
    const key = `enum.inventory.movement_type.${raw}`;
    const text = this.i18n.t(key);
    return text === key ? raw : text;
  }

  voucherTypeLabel(value: unknown): string {
    const raw = String(value ?? '');
    if (!raw) {
      return '';
    }
    const key = `enum.inventory.voucher_type.${raw}`;
    const text = this.i18n.t(key);
    return text === key ? raw : text;
  }

  voucherStatusLabel(value: unknown): string {
    const raw = String(value ?? '');
    if (!raw) {
      return '';
    }
    const key = `enum.inventory.voucher_status.${raw}`;
    const text = this.i18n.t(key);
    return text === key ? raw : text;
  }
}
