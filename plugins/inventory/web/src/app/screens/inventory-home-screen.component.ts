import {
  AfterViewInit,
  ChangeDetectionStrategy,
  Component,
  ElementRef,
  computed,
  effect,
  inject,
  signal,
} from '@angular/core';
import { CommonModule } from '@angular/common';
import { Router } from '@angular/router';
import {
  ApiErrorResponse,
  IconComponent,
  I18nService,
  SelectOption,
  SharpButtonComponent,
  SharpSelectComponent,
  SkeletonComponent,
  TranslatePipe,

  FilterFieldComponent,
  FilterToolbarComponent,
  PageHeaderComponent
} from '@shared';
import {
  AuditEventDto,
  InventoryApiService,
  WarehouseDto,
  WorkspaceOverviewDto,
} from '../core/inventory-api.service';
import {
  InventoryListStateService,
} from '../core/inventory-list-state.service';
import {
  EFFECTIVE_INVENTORY_PERMISSIONS,
  InventoryPermissionService,
} from '../core/inventory-permission.service';
import { InventoryErrorMapper } from '../core/inventory-error.mapper';
import { InventoryToastService } from '../core/inventory-toast.service';
import { InventoryWorkingContextService } from '../core/inventory-working-context.service';
import {
  formatDate,
  hasUuid,
  slugKey,
} from '../core/inventory-display.util';
import { InventoryScanBoxComponent } from '../components/inventory-scan-box.component';
import { InventoryToastStackComponent } from '../components/inventory-toast-stack.component';

interface HomeCheckItem {
  key: string;
  done: boolean;
  target: string;
  query: Record<string, string>;
}

type HomeVariant = 'action-first' | 'data-ops' | 'data-master' | 'data-admin';

type HomeBlock =
  | 'admin'
  | 'policy'
  | 'controls'
  | 'recent-audit'
  | 'setup'
  | 'task'
  | 'quick'
  | 'scan';

/** DES-UI 0.2 §2 — permission-driven landing / task inbox (F1). */
@Component({
  selector: 'app-inventory-home-screen',
  standalone: true,
  imports: [
    CommonModule,
    SharpButtonComponent,
    IconComponent,
    SkeletonComponent,
    TranslatePipe,
    InventoryScanBoxComponent,
    InventoryToastStackComponent,

    FilterFieldComponent,
    FilterToolbarComponent,
    PageHeaderComponent,
    SharpSelectComponent
  ],
  providers: [InventoryListStateService],
  changeDetection: ChangeDetectionStrategy.OnPush,
  templateUrl: './inventory-home-screen.component.html',
})
export class InventoryHomeScreenComponent implements AfterViewInit {
  private api = inject(InventoryApiService);
  private router = inject(Router);
  private i18n = inject(I18nService);
  private errors = inject(InventoryErrorMapper);
  private toast = inject(InventoryToastService);
  private perms = inject(InventoryPermissionService);
  private host = inject(ElementRef<HTMLElement>);
  readonly state = inject(InventoryListStateService);
  readonly ctx = inject(InventoryWorkingContextService);

  readonly overview = signal<WorkspaceOverviewDto | null>(null);
  readonly warehouses = computed(() => this.ctx.warehouses());
  readonly warehousesReady = computed(() => this.ctx.warehousesReady());
  readonly loading = signal(false);
  readonly errorText = signal('');
  readonly errorCode = signal('');
  readonly forbiddenWarehouse = signal('');
  readonly helpOpen = signal(false);

  private lastKey = '';

  readonly warehouseParam = computed(() => this.state.params()['warehouse'] ?? '');
  readonly selectedWarehouseCode = computed(() => this.ctx.effectiveCode());
  readonly selectedWarehouseId = computed(() => this.ctx.effectiveWarehouse()?.id ?? '');
  readonly contextValueText = computed(() => {
    const warehouse = this.ctx.effectiveWarehouse();
    return warehouse
      ? `${warehouse.code} - ${warehouse.name}`
      : this.i18n.t('inventory.context.warehouse.all');
  });
  readonly showForgetWarehouse = computed(
    () => this.ctx.hasStoredWarehouse() || Boolean(this.warehouseParam()),
  );
  readonly warehouseOptions = computed<SelectOption[]>(() => [
    { value: '', id: 'inventory-home-warehouse-picker-option-all', labelKey: 'inventory.home.warehouse.all' },
    ...this.warehouses().map((warehouse) => ({
      value: warehouse.code,
      id: `inventory-home-warehouse-picker-option-${warehouse.id}`,
      label: `${warehouse.code} - ${warehouse.name}`,
    })),
  ]);

  readonly ov = computed(() => this.overview());
  readonly canReadStock = computed(() => this.perms.has('inventory:stock:read'));
  readonly canVoucherRead = computed(() => this.perms.has('inventory:voucher:read'));
  readonly canVoucherManage = computed(() => this.perms.has('inventory:voucher:manage'));
  readonly canStocktakeManage = computed(() => this.perms.has('inventory:stocktake:manage'));
  readonly canWarehouseManage = computed(() => this.perms.has('inventory:warehouse:manage'));
  readonly canSkuManage = computed(() => this.perms.has('inventory:sku:manage'));
  readonly isApprover = computed(() => this.perms.has('inventory:voucher:approve'));
  readonly isOperatorLike = computed(
    () =>
      this.perms.has('inventory:voucher:post') &&
      this.perms.has('inventory:stocktake:manage') &&
      !this.perms.has('inventory:voucher:approve'),
  );
  readonly homeVariant = computed<HomeVariant>(() => {
    if (
      this.perms.has('inventory:voucher:post') &&
      this.perms.has('inventory:stocktake:manage') &&
      !this.perms.has('inventory:voucher:approve')
    ) {
      return 'action-first';
    }
    if (this.perms.has('inventory:voucher:approve')) {
      return 'data-ops';
    }
    if (this.perms.has('inventory:warehouse:manage') || this.perms.has('inventory:sku:manage')) {
      return 'data-master';
    }
    if (
      this.perms.has('inventory:config:manage') ||
      this.perms.has('inventory:period:manage') ||
      this.perms.has('inventory:audit:read')
    ) {
      return 'data-admin';
    }
    return 'data-ops';
  });
  readonly isActionFirst = computed(() => this.homeVariant() === 'action-first');
  readonly isDataAdmin = computed(() => this.homeVariant() === 'data-admin');
  readonly canSetupChecklist = computed(
    () =>
      this.perms.has('inventory:config:manage') ||
      this.perms.has('inventory:warehouse:manage') ||
      this.perms.has('inventory:sku:manage') ||
      this.perms.has('inventory:period:manage'),
  );
  readonly showQuick = computed(
    () => this.canVoucherRead() || this.canReadStock() || this.canStocktakeManage(),
  );

  readonly hasTaskBlocks = computed(() => {
    const o = this.ov();
    return !!o && (!!o.receipts || !!o.issues || !!o.transfers || !!o.stocktakes);
  });

  readonly hasMasterData = computed(() => !!this.ov()?.master_data);
  readonly showSetupSection = computed(() => this.canSetupChecklist() || this.hasMasterData());
  /** V1 (data-admin) always renders the health/admin block from overview permissions. */
  readonly showAdmin = computed(() => this.isDataAdmin());
  readonly showRecentAudit = computed(() => this.ov()?.recent_audit != null);
  readonly recentAudit = computed<AuditEventDto[]>(() => this.ov()?.recent_audit ?? []);

  readonly isEmptyOverview = computed(() => {
    const o = this.ov();
    if (!o) {
      return false;
    }
    return (
      !this.hasTaskBlocks() &&
      !this.hasMasterData() &&
      o.policy == null &&
      o.controls == null &&
      o.recent_audit == null &&
      !this.showAdmin()
    );
  });

  /** Block order per DES-UI-S13-003 §3.2 (role variant matrix). */
  readonly homeBlocks = computed<HomeBlock[]>(() => {
    const variant = this.homeVariant();
    let order: HomeBlock[];
    switch (variant) {
      case 'data-admin':
        order = ['admin', 'policy', 'controls', 'recent-audit', 'setup', 'task', 'quick'];
        break;
      case 'data-master':
        order = ['setup', 'policy', 'controls', 'recent-audit', 'task', 'quick'];
        break;
      case 'action-first':
        order = ['quick', 'scan', 'task', 'policy', 'controls', 'recent-audit', 'setup'];
        break;
      case 'data-ops':
      default:
        order = ['task', 'policy', 'controls', 'setup', 'recent-audit', 'quick'];
        break;
    }
    const available: Record<HomeBlock, boolean> = {
      admin: this.showAdmin(),
      policy: this.ov()?.policy != null,
      controls: this.ov()?.controls != null,
      'recent-audit': this.showRecentAudit(),
      setup: this.showSetupSection(),
      task: this.hasTaskBlocks(),
      quick: this.showQuick(),
      scan: this.canReadStock(),
    };
    return order.filter((block) => available[block]);
  });

  readonly checklist = computed<HomeCheckItem[]>(() => {
    const o = this.ov();
    const md = o?.master_data;
    return [
      {
        key: 'warehouse',
        done: (md?.warehouses ?? 0) > 0,
        target: 'warehouses',
        query: {} as Record<string, string>,
      },
      {
        key: 'bins',
        done: (md?.bins ?? 0) > 0,
        target: 'warehouses',
        query: ((md?.warehouses_without_bins ?? 0) > 0 ? { missing_bins: '1' } : {}) as Record<string, string>,
      },
      {
        key: 'sku',
        done: (md?.skus ?? 0) > 0,
        target: 'skus',
        query: {} as Record<string, string>,
      },
      {
        key: 'policy',
        done: Boolean(o?.policy?.configured),
        target: 'policy',
        query: {} as Record<string, string>,
      },
      {
        key: 'period',
        done: (o?.controls?.active_periods ?? 0) > 0,
        target: 'period-locks',
        query: {} as Record<string, string>,
      },
    ];
  });

  readonly effectivePermissions = computed<string[]>(() => {
    const raw = this.ov()?.permissions ?? [];
    const unique = new Set<string>();
    for (const permission of raw) {
      if (EFFECTIVE_INVENTORY_PERMISSIONS.includes(permission)) {
        unique.add(permission);
      }
    }
    return [...unique];
  });

  readonly taskTitleKey = computed(() =>
    this.isActionFirst() ? 'inventory.home.section.tasks.mine' : 'inventory.home.section.tasks',
  );

  constructor() {
    this.state.bind('inventory-home');
    this.ctx.ensureWarehouses();
    effect(() => {
      this.ctx.resolveScreen({
        screenKey: 'home',
        urlCode: (this.state.params()['warehouse'] ?? '').trim(),
        usesWarehouseFilter: true,
        hydrateUrl: true,
        onHydrate: (code) => this.state.patch({ warehouse: code, warehouse_id: null }, true),
      });
    });
    effect(() => {
      this.ctx.resolved();
      this.syncFromContext();
    });
  }

  ngAfterViewInit(): void {
    if (typeof document === 'undefined') {
      return;
    }
    setTimeout(() => {
      const el = document.getElementById('inventory-home-scan-input') as HTMLInputElement | null;
      el?.focus();
    }, 0);
  }

  private syncFromContext(): void {
    if (!this.ctx.resolved()) {
      this.loading.set(true);
      return;
    }
    if (this.ctx.urlForbidden()) {
      const code = this.warehouseParam();
      const key = `forbidden:${code}`;
      if (key === this.lastKey) {
        return;
      }
      this.lastKey = key;
      this.overview.set(null);
      this.loading.set(false);
      this.errorText.set('');
      this.errorCode.set('');
      this.forbiddenWarehouse.set(this.i18n.t('inventory.error.INV_WAREHOUSE_FORBIDDEN'));
      return;
    }
    this.forbiddenWarehouse.set('');
    const warehouse = this.ctx.effectiveWarehouse();
    if (warehouse) {
      this.fetchOverview(warehouse.id, `id:${warehouse.id}`);
    } else {
      this.fetchOverview(null, 'all');
    }
  }

  private fetchOverview(warehouseId: string | null, key: string): void {
    if (key === this.lastKey) {
      return;
    }
    this.lastKey = key;
    this.forbiddenWarehouse.set('');
    this.errorText.set('');
    this.errorCode.set('');
    this.loading.set(true);
    this.overview.set(null);
    this.api.getWorkspaceOverview(warehouseId).subscribe({
      next: (res) => {
        this.loading.set(false);
        this.overview.set(res.data ?? null);
      },
      error: (err: ApiErrorResponse) => {
        this.loading.set(false);
        this.overview.set(null);
        if (this.ctx.handleMemoryForbidden(err?.code, {
          resetUrl: () => this.state.patch({ warehouse: null, warehouse_id: null, page: null }, true),
          retry: () => {
            this.lastKey = '';
            this.syncFromContext();
          },
        })) {
          return;
        }
        if (err?.code === 'INV_WAREHOUSE_FORBIDDEN') {
          this.forbiddenWarehouse.set(this.errors.text(err));
          return;
        }
        this.errorCode.set(String(err?.code ?? ''));
        this.errorText.set(this.errors.text(err));
      },
    });
  }

  retry(): void {
    this.lastKey = '';
    this.syncFromContext();
  }

  refresh(): void {
    if (this.loading()) {
      return;
    }
    this.lastKey = '';
    this.syncFromContext();
  }

  clearWarehouse(): void {
    this.ctx.clearStoredWarehouseForForbiddenReset();
    this.state.patch({ warehouse: null, warehouse_id: null, page: null }, true);
  }

  forgetWarehouse(): void {
    this.ctx.forgetWarehouse();
    this.state.patch({ warehouse: null, warehouse_id: null, page: null });
  }

  onWarehouseChange(event: Event): void {
    const code = (event.target as HTMLSelectElement).value;
    this.onWarehouseSelect(code);
  }

  onWarehouseSelect(code: string): void {
    if (code) {
      this.ctx.selectWarehouse(code);
    } else {
      this.ctx.selectAll();
    }
    this.state.patch({ warehouse: code || null, warehouse_id: null, page: null });
  }

  toggleHelp(): void {
    this.helpOpen.set(!this.helpOpen());
  }

  /* ------------------------------ navigation ------------------------------ */

  go(screen: string, query: Record<string, string> = {}, keepWarehouse = true): void {
    const params: Record<string, string> = {};
    if (keepWarehouse) {
      const code = this.ctx.effectiveCode();
      if (code) {
        params['warehouse'] = code;
      }
    }
    for (const [key, value] of Object.entries(query)) {
      if (value !== '' && value != null) {
        params[key] = value;
      }
    }
    void this.router.navigate([`/${screen}`], { queryParams: params });
  }

  navigateCore(path: string): void {
    this.host.nativeElement.dispatchEvent(
      new CustomEvent('op:navigate', {
        bubbles: true,
        composed: true,
        detail: { path },
      }),
    );
  }

  quickReceipt(): void {
    if (this.canVoucherManage()) {
      this.go('receipts', { drawer: 'create', kind: 'receipt' });
    } else {
      this.go('receipts', { status: 'READY_TO_RECEIVE' });
    }
  }

  quickIssue(): void {
    if (this.canVoucherManage()) {
      this.go('issues', { drawer: 'create', kind: 'issue' });
    } else {
      this.go('issues', { status: 'READY_TO_DISPATCH' });
    }
  }

  quickTransfer(): void {
    if (this.canVoucherManage()) {
      this.go('transfers', { drawer: 'create', kind: 'transfer' });
    } else {
      this.go('transfers', { status: 'READY_TO_DISPATCH' });
    }
  }

  quickStocktake(): void {
    if (this.canStocktakeManage()) {
      this.go('stocktakes', { drawer: 'create', kind: 'stocktake' });
    } else {
      this.go('stocktakes', { status: 'COUNTING' });
    }
  }

  quickScan(): void {
    if (typeof document === 'undefined') {
      return;
    }
    const el = document.getElementById('inventory-home-scan-input') as HTMLInputElement | null;
    if (el) {
      el.scrollIntoView({ block: 'center' });
      el.focus();
    }
  }

  openAuditRow(event: AuditEventDto): void {
    const params: Record<string, string> = {};
    if (event.entity_type) {
      params['entity_type'] = event.entity_type;
    }
    if (event.entity_id) {
      params['entity_id'] = event.entity_id;
    }
    const code = this.ctx.effectiveCode();
    if (code) {
      params['warehouse'] = code;
    }
    void this.router.navigate(['/audit'], { queryParams: params });
  }

  goCheck(item: HomeCheckItem): void {
    this.go(item.target, item.query);
  }

  /* ------------------------------ display ------------------------------ */

  count(value: unknown): string {
    return String(value ?? 0);
  }

  yesNo(value: unknown): string {
    return value ? this.i18n.t('COMMON_YES') : this.i18n.t('COMMON_NO');
  }

  costingLabel(method: string | null | undefined): string {
    if (method === 'AVCO') {
      return this.i18n.t('inventory.costing.AVCO');
    }
    return this.i18n.t('inventory.value.unknown');
  }

  generatedAtText(): string {
    const value = this.ov()?.generated_at;
    return value ? formatDate(value) : '';
  }

  nearestClosedText(value: string | null | undefined): string {
    return value ? formatDate(value) : this.i18n.t('inventory.value.unknown');
  }

  setupTaskLabel(value: unknown): string {
    return value ? this.i18n.t('COMMON_YES') : this.i18n.t('COMMON_NO');
  }

  auditActionLabel(value: unknown): string {
    const raw = String(value ?? '');
    return raw ? this.i18n.t(`enum.inventory.audit_event.${raw}`) : '';
  }

  auditActorText(event: AuditEventDto): string {
    const actor = event.actor;
    return actor && !hasUuid(actor) ? actor : this.i18n.t('inventory.actor.unknown');
  }

  auditTimeText(event: AuditEventDto): string {
    return event.created_at ? formatDate(event.created_at) : '';
  }

  auditRowId(event: AuditEventDto): string {
    const key = event.event_id || (event.id !== undefined ? String(event.id) : 'event');
    return `inventory-home-recent-audit-row-${slugKey(String(key))}`;
  }

  auditEntityText(event: AuditEventDto): string {
    const type = String(event.entity_type ?? '').trim();
    if (!type) {
      return this.i18n.t('inventory.entity.UNKNOWN');
    }
    const key = `inventory.entity.${type}`;
    const label = this.i18n.t(key);
    return label === key ? this.i18n.t('inventory.entity.UNKNOWN') : label;
  }

  permKey(permission: string): string {
    return permission.replace(/[^a-zA-Z0-9]+/g, '_').toLowerCase();
  }

  permLabelKey(permission: string): string {
    const parts = permission.split(':');
    return `inventory.permission.${parts.slice(1).join('.')}`;
  }

  emphasize(key: string): boolean {
    const variant = this.homeVariant();
    if (variant === 'data-ops') {
      return (
        this.isApprover() &&
        ['reviewing', 'open_discrepancies', 'counting'].includes(key)
      );
    }
    if (variant === 'action-first') {
      return ['ready_to_receive', 'in_qc', 'ready_to_dispatch', 'in_transit_incoming', 'counting'].includes(key);
    }
    return false;
  }

  cardClass(key: string): string {
    const base =
      'flex min-h-14 flex-col items-start justify-between gap-0.5 border bg-surface p-1.5 text-start text-xs hover:bg-surface-muted';
    return this.emphasize(key) ? `${base} border-accent ring-1 ring-accent` : `${base} border-default`;
  }

  warningCardClass(warn: boolean): string {
    const base =
      'flex min-h-14 flex-col items-start justify-between gap-0.5 border bg-surface p-1.5 text-start text-xs hover:bg-surface-muted';
    return warn ? `${base} border-warning` : `${base} border-default`;
  }
}
