import {
  ChangeDetectionStrategy,
  Component,
  DestroyRef,
  OnInit,
  computed,
  effect,
  inject,
  signal,
} from '@angular/core';
import { CommonModule } from '@angular/common';
import { ActivatedRoute, Router } from '@angular/router';
import { Observable, of } from 'rxjs';
import { catchError, map } from 'rxjs/operators';
import {
  ApiErrorResponse,
  ContextMenuItem,
  ContextMenuService,
  EntityPickerOption,
  I18nService,
  PageHeaderComponent,
  SelectOption,
  SharpButtonComponent,
  TranslatePipe,
} from '@shared';
import { CrmApiService, CrmQueryValue } from '../core/crm-api.service';
import { CrmDataViewComponent } from '../components/crm-data-view.component';
import { CrmPriceListDrawerComponent } from '../components/crm-price-list-drawer.component';
import { CrmOrderDrawerComponent } from '../components/crm-order-drawer.component';
import { CrmContractDrawerComponent } from '../components/crm-contract-drawer.component';
import { CrmRmaDrawerComponent } from '../components/crm-rma-drawer.component';
import { CrmTicketDrawerComponent } from '../components/crm-ticket-drawer.component';
import { CrmDrawerSaved } from '../core/crm-drawer.model';
import { CrmErrorMapper } from '../core/crm-error.mapper';
import { CrmListStateService, CrmStatePatch } from '../core/crm-list-state.service';
import { CrmFilterDef, CrmFilterValues } from '../core/crm-list-config';
import {
  CRM_EXTRA_SCREEN_CONFIGS,
  CrmExtraScreenConfig,
  CrmExtraScreenKey,
} from '../core/crm-extra-screen-configs';
import { CrmAccount } from '../core/crm.model';
import { CrmPermissionService } from '../core/crm-permission.service';
import {
  CrmListHydrationConfig,
  CrmWorkingContextService,
} from '../core/crm-working-context.service';
import {
  CrmContract,
  CrmPriceList,
  CrmSalesOrder,
  CrmSalesReturn,
  CrmTicket,
} from '../core/crm.model';
import { copyCrmText } from '../core/crm-ui.util';

const ENTITY_TYPES = [
  'LEAD',
  'ACCOUNT',
  'CONTACT',
  'OPPORTUNITY',
  'QUOTATION',
  'SALES_ORDER',
  'CONTRACT',
  'RMA',
  'TICKET',
];

/**
 * Config-driven list screen for Price Lists, Sales Orders, Contracts, Sales
 * Returns (RMA) and Tickets (DES-UI §3 #6, #8, #9, #11, #12). Shares
 * `CrmDataViewComponent`, `CrmListStateService` and `CrmWorkingContextService`
 * with the core list screen; supports stacked audit / document-output drawers.
 */
@Component({
  selector: 'app-crm-entity-list-screen',
  standalone: true,
  imports: [
    CommonModule,
    CrmDataViewComponent,
    CrmPriceListDrawerComponent,
    CrmOrderDrawerComponent,
    CrmContractDrawerComponent,
    CrmRmaDrawerComponent,
    CrmTicketDrawerComponent,
    PageHeaderComponent,
    SharpButtonComponent,
    TranslatePipe,
  ],
  providers: [CrmListStateService],
  changeDetection: ChangeDetectionStrategy.OnPush,
  templateUrl: './crm-entity-list-screen.component.html',
  host: { class: 'flex min-h-0 min-w-0 flex-1 flex-col' },
})
export class CrmEntityListScreenComponent implements OnInit {
  private route = inject(ActivatedRoute);
  private router = inject(Router);
  private destroyRef = inject(DestroyRef);
  private api = inject(CrmApiService);
  private errors = inject(CrmErrorMapper);
  private i18n = inject(I18nService);
  private contextMenu = inject(ContextMenuService);
  readonly permissions = inject(CrmPermissionService);
  readonly state = inject(CrmListStateService);
  readonly workingContext = inject(CrmWorkingContextService);

  readonly screenKey = signal<CrmExtraScreenKey>('orders');
  readonly forbidden = signal(false);
  readonly contextReady = signal(false);
  readonly rows = signal<unknown[]>([]);
  readonly loading = signal(false);
  readonly errorText = signal('');
  readonly totalItems = signal(0);
  readonly totalPages = signal(0);
  readonly refreshTick = signal(0);
  readonly memoryApplied = signal<string[]>([]);
  readonly toastKey = signal('');
  readonly toastParams = signal<Record<string, unknown>>({});
  readonly toastContinueDrawer = signal<string | null>(null);

  private fallbackUsed = false;
  private lastLoadKey = '';
  private hydrationStarted = false;
  private filterTimer?: ReturnType<typeof setTimeout>;

  readonly config = computed<CrmExtraScreenConfig>(() => CRM_EXTRA_SCREEN_CONFIGS[this.screenKey()]);
  readonly rootId = computed(() => this.config().rootId);
  readonly headerPrefix = computed(() => this.config().headerPrefix);
  readonly entityPrefix = computed(() => this.config().entityPrefix);
  readonly titleKey = computed(() => this.config().titleKey);
  readonly infoTooltipKey = computed(() => this.config().infoTooltipKey);
  readonly createLabelKey = computed(() => this.config().createLabelKey);
  readonly emptyKey = computed(() => this.config().emptyKey);
  readonly primaryActionLabelKey = computed(() => this.config().primaryActionLabelKey);
  readonly canCreate = computed(() => this.permissions.has(this.config().createPermission));
  readonly tableIdOverride = computed(() =>
    this.screenKey() === 'price-lists' ? 'crm-price-list-table' : '',
  );
  readonly columnIdPrefixOverride = computed(() =>
    this.screenKey() === 'price-lists' ? 'crm-price-list' : '',
  );
  readonly loadingIdOverride = computed(() =>
    this.screenKey() === 'price-lists' ? 'crm-price-list-loading' : '',
  );
  readonly emptyIdOverride = computed(() =>
    this.screenKey() === 'price-lists' ? 'crm-price-list-empty' : '',
  );
  readonly errorIdOverride = computed(() =>
    this.screenKey() === 'price-lists' ? 'crm-price-list-error' : '',
  );

  readonly visibleColumnDefs = computed(() =>
    this.config().columns.filter(
      (column) => !column.requiresPermission || this.permissions.has(column.requiresPermission),
    ),
  );
  readonly columnDefaults = computed(() => this.visibleColumnDefs().map((column) => column.key));
  readonly columnPrefs = computed(() => this.state.readColumns(this.columnDefaults()));
  readonly columnOrder = computed(() => this.columnPrefs().order);
  readonly hiddenColumns = computed(() => this.columnPrefs().hidden);

  readonly searchAccounts = (query: string): Observable<EntityPickerOption[]> => {
    if (!this.permissions.has('crm:account:read')) {
      return of([]);
    }
    return this.api
      .listAccounts({ q: query.trim() || undefined, page: 0, size: 20, sort: 'name', direction: 'asc' })
      .pipe(
        map((response) =>
          (response?.data?.items ?? []).map((account: CrmAccount) => ({
            id: account.id,
            code: account.account_code ?? '',
            name: account.name ?? '',
            inactive: (account.status ?? 'ACTIVE').toUpperCase() !== 'ACTIVE',
          })),
        ),
        catchError(() => of([])),
      );
  };

  readonly activeFilters = computed<CrmFilterDef[]>(() =>
    this.config().filters.map((filter) =>
      filter.key === 'account' && filter.type === 'entity'
        ? { ...filter, loadOptions: this.searchAccounts }
        : filter,
    ),
  );

  readonly page = computed(() => {
    const value = this.state.getNumber('page', 0);
    return Number.isInteger(value) && value >= 0 ? value : 0;
  });
  readonly size = computed(() => {
    const value = this.state.getNumber('size', 100);
    return [20, 50, 100, 200].includes(value) ? value : 100;
  });
  readonly sortField = computed(() => {
    const raw = this.state.get('sort');
    return raw && this.config().sortAllowlist.includes(raw) ? raw : this.config().defaultSort.field;
  });
  readonly sortDirection = computed<'asc' | 'desc'>(() => {
    const raw = this.state.get('direction');
    return raw === 'asc' || raw === 'desc' ? raw : this.config().defaultSort.direction;
  });
  readonly q = computed(() => (this.state.get('q') ?? '').trim().slice(0, 200));
  readonly filtersOpen = computed(() => this.state.get('filters') === '1');

  readonly filterValues = computed<CrmFilterValues>(() => {
    const values: CrmFilterValues = {};
    for (const filter of this.activeFilters()) {
      values[filter.key] = this.state.get(filter.key) ?? '';
    }
    return values;
  });

  readonly filterOptions = computed<Record<string, SelectOption[]>>(() => {
    const all: SelectOption = { value: '', labelKey: 'COMMON_ALL' };
    const employeeOptions: SelectOption[] = [
      all,
      ...this.workingContext.employees().map((employee) => ({
        value: employee.id,
        label: employee.code && employee.name ? `${employee.name} - ${employee.code}` : employee.name || employee.code,
      })),
    ];
    const branchOptions: SelectOption[] = [
      all,
      ...this.workingContext.branches().map((branch) => ({
        value: branch.id,
        label: branch.code && branch.name ? `${branch.code} - ${branch.name}` : branch.name || branch.code,
      })),
    ];
    return {
      owner: employeeOptions,
      assignee: employeeOptions,
      branch: branchOptions,
    };
  });

  readonly drawer = computed(() => this.state.get('drawer'));
  readonly drawerId = computed(() => this.state.get('id'));
  readonly drawerTab = computed(() => this.state.get('tab'));
  readonly drawerStep = computed(() => this.state.get('step'));
  readonly auditTab = computed(() => this.state.get('auditTab'));
  readonly subDrawer = computed(() => this.state.get('subDrawer'));
  readonly initialAccountId = computed(() => this.state.get('account_id'));
  readonly initialOrderId = computed(() => this.state.get('order_id'));
  readonly initialQuotationId = computed(() => this.state.get('quotation_id'));
  readonly entityParam = computed(() => {
    const raw = this.state.get('entity').toUpperCase();
    return ENTITY_TYPES.includes(raw) ? raw : '';
  });
  readonly templateId = computed(() => this.state.get('templateId'));
  readonly format = computed(() => this.state.get('format'));

  readonly primaryEntityType = computed(() => {
    switch (this.drawer()) {
      case 'order':
        return 'SALES_ORDER';
      case 'contract':
        return 'CONTRACT';
      case 'rma':
        return 'RMA';
      case 'ticket':
        return 'TICKET';
      default:
        return '';
    }
  });

  readonly auditOpen = computed(
    () => this.drawer() === 'audit' || this.subDrawer() === 'audit',
  );
  readonly auditEntityType = computed(() =>
    this.drawer() === 'audit' ? this.entityParam() : this.primaryEntityType(),
  );
  readonly docOutputOpen = computed(
    () => this.drawer() === 'doc-output' || this.subDrawer() === 'doc-output',
  );
  readonly docOutputEntityType = computed(() =>
    this.drawer() === 'doc-output' ? this.entityParam() : this.primaryEntityType(),
  );

  readonly defaultBranchId = computed(() => {
    const context = this.workingContext.context();
    return this.workingContext.effectiveDefaults().branch_id || context.branch_id || '';
  });
  readonly defaultPriceListId = computed(() => {
    this.workingContext.context();
    return this.workingContext.effectiveDefaults().price_list_id || '';
  });

  readonly toastMessage = computed(() => {
    const key = this.toastKey();
    return key ? this.i18n.t(key, this.toastParams()) : '';
  });
  readonly showToastContinue = computed(() => Boolean(this.toastContinueDrawer()));

  readonly contextMenuResolver = computed(
    () => (row: any, index: number): ContextMenuItem[] => this.buildContextMenu(row, index),
  );

  readonly rowKeyFn = (row: any): string => String(row?.id ?? '');

  readonly listLoadKey = computed(() => {
    const filterPart = this.activeFilters()
      .map((filter) => `${filter.key}=${this.state.get(filter.key)}`)
      .join('&');
    return [
      this.screenKey(),
      this.page(),
      this.size(),
      this.sortField(),
      this.sortDirection(),
      this.q(),
      filterPart,
      this.refreshTick(),
    ].join('|');
  });

  constructor() {
    effect(() => {
      if (!this.contextReady()) {
        return;
      }
      const key = this.listLoadKey();
      if (key === this.lastLoadKey) {
        return;
      }
      this.loadData();
    });
  }

  ngOnInit(): void {
    const fromData = String(this.route.snapshot.data?.['screenKey'] ?? '').trim();
    const fromPath = String(this.route.snapshot.routeConfig?.path ?? '').trim();
    const candidate = (fromData || fromPath) as CrmExtraScreenKey;
    const screenKey: CrmExtraScreenKey = candidate in CRM_EXTRA_SCREEN_CONFIGS ? candidate : 'orders';
    this.screenKey.set(screenKey);
    const identity = this.workingContext.identity();
    const prefScope = identity ? `${identity.tenantId}.${identity.userId}` : 'anon';
    this.state.bind(`${prefScope}.${screenKey}`, {
      onPatch: (patch) => {
        this.workingContext.applyUrlPatch(patch, this.currentHydrationConfig());
      },
    });
    this.workingContext.refreshContext();
    this.workingContext.ensureOptions();

    if (!this.permissions.canReadScreen(screenKey)) {
      this.forbidden.set(true);
      return;
    }

    let resolved = false;
    let destroyed = false;
    this.destroyRef.onDestroy(() => {
      destroyed = true;
    });
    const finish = (): void => {
      if (resolved) {
        return;
      }
      resolved = true;
      this.workingContext.refreshContext();
      const hydrate = (): void => {
        if (destroyed) {
          return;
        }
        this.workingContext.refreshContext();
        this.hydrateAndLoad();
      };
      if (this.workingContext.hasRememberedContext() && !this.workingContext.optionsReady()) {
        void this.workingContext.whenOptionsReady().then(hydrate);
        return;
      }
      hydrate();
    };
    if (this.workingContext.identity()) {
      finish();
    } else {
      const timer = setTimeout(() => finish(), 250);
      const check = setInterval(() => {
        if (this.workingContext.identity()) {
          clearInterval(check);
          clearTimeout(timer);
          finish();
        }
      }, 20);
      this.destroyRef.onDestroy(() => {
        clearInterval(check);
        clearTimeout(timer);
        if (this.filterTimer) {
          clearTimeout(this.filterTimer);
        }
      });
    }
  }

  private readQuery(): Record<string, string> {
    const params: Record<string, string> = {};
    for (const key of this.route.snapshot.queryParamMap.keys) {
      const value = this.route.snapshot.queryParamMap.get(key);
      if (value !== null) {
        params[key] = value;
      }
    }
    return params;
  }

  private currentHydrationConfig(): CrmListHydrationConfig {
    const config = this.config();
    return {
      screenKey: config.screenKey,
      urlParams: this.readQuery(),
      filterBindings: config.filterBindings,
      useContextBranch: config.useContextBranch,
      useContextPipeline: config.useContextPipeline,
      sortAllowlist: config.sortAllowlist,
      columnKeys: this.columnDefaults(),
      allowView: false,
      tabValues: [],
    };
  }

  private hydrateAndLoad(): void {
    if (this.hydrationStarted) {
      return;
    }
    this.hydrationStarted = true;
    const config = this.currentHydrationConfig();
    const result = this.workingContext.hydrateList(config);
    const additions = Object.keys(result.additions);
    if (additions.length) {
      this.memoryApplied.set(result.memoryApplied);
      void this.state
        .patch(result.additions, true)
        .then(() => {
          this.workingContext.syncListFromUrl(this.currentHydrationConfig());
          this.contextReady.set(true);
        })
        .catch(() => {
          this.contextReady.set(true);
        });
      return;
    }
    this.memoryApplied.set([]);
    this.workingContext.syncListFromUrl(config);
    this.contextReady.set(true);
  }

  /* ------------------------------ loading -------------------------------- */

  private loadData(): void {
    this.lastLoadKey = this.listLoadKey();
    this.loadList();
  }

  private loadList(): void {
    this.loading.set(true);
    this.errorText.set('');
    const query: Record<string, CrmQueryValue> = {
      page: this.page(),
      size: this.size(),
      sort: this.sortField(),
      direction: this.sortDirection(),
    };
    if (this.q()) {
      query['q'] = this.q();
    }
    const value = (key: string): string => this.state.get(key).trim();
    let request: Observable<{ data: { items?: unknown[]; total_items?: number; total_pages?: number } }>;
    switch (this.screenKey()) {
      case 'price-lists':
        if (value('applies_to')) query['applies_to'] = value('applies_to');
        if (value('active')) query['is_active'] = value('active') === 'true';
        request = this.api.listPriceLists(query);
        break;
      case 'orders':
        if (value('status')) query['status'] = value('status');
        if (value('account')) query['account_id'] = value('account');
        if (value('owner')) query['owner_employee_id'] = value('owner');
        if (value('branch')) query['branch_id'] = value('branch');
        if (value('confirmationMode')) query['confirmation_mode'] = value('confirmationMode');
        request = this.api.listSalesOrders(query);
        break;
      case 'contracts':
        if (value('status')) query['status'] = value('status');
        if (value('account')) query['account_id'] = value('account');
        if (value('owner')) query['owner_employee_id'] = value('owner');
        if (value('branch')) query['branch_id'] = value('branch');
        request = this.api.listContracts(query);
        break;
      case 'returns':
        if (value('status')) query['status'] = value('status');
        if (value('account')) query['account_id'] = value('account');
        if (value('method')) query['method'] = value('method');
        request = this.api.listSalesReturns(query);
        break;
      case 'tickets':
        if (value('status')) query['status'] = value('status');
        if (value('priority')) query['priority'] = value('priority');
        if (value('slaStatus')) query['sla_state'] = value('slaStatus');
        if (value('assignee')) query['assignee_employee_id'] = value('assignee');
        if (value('branch')) query['branch_id'] = value('branch');
        request = this.api.listTickets(query);
        break;
      default:
        this.loading.set(false);
        return;
    }
    request.subscribe({
      next: (response) => {
        const data = response?.data;
        this.rows.set(data?.items ?? []);
        this.totalItems.set(Number(data?.total_items ?? 0));
        this.totalPages.set(Number(data?.total_pages ?? 0));
        this.loading.set(false);
      },
      error: (error: ApiErrorResponse) => this.handleListError(error),
    });
  }

  private handleListError(error: ApiErrorResponse): void {
    const mapped = this.errors.map(error);
    if (mapped.code === 'CRM_DATA_SCOPE_DENIED' && this.memoryApplied().length > 0 && !this.fallbackUsed) {
      this.fallbackUsed = true;
      this.handleMemoryFallback();
      return;
    }
    this.loading.set(false);
    this.rows.set([]);
    this.totalItems.set(0);
    this.totalPages.set(0);
    this.errorText.set(mapped.message);
  }

  private handleMemoryFallback(): void {
    this.workingContext.clearMemoryForFallback();
    const keys = new Set<string>(this.memoryApplied());
    for (const filter of this.activeFilters()) {
      if (filter.key !== 'q') {
        keys.add(filter.key);
      }
    }
    for (const key of ['branch', 'page', 'size', 'sort', 'direction', 'columns']) {
      keys.add(key);
    }
    this.memoryApplied.set([]);
    const patch: CrmStatePatch = {};
    for (const key of keys) {
      patch[key] = null;
    }
    this.resetUrlAndReload(patch);
  }

  private resetUrlAndReload(patch: CrmStatePatch): void {
    if (!Object.keys(patch).length) {
      this.loadData();
      return;
    }
    const oldKey = this.listLoadKey();
    void this.state
      .patch(patch, true)
      .then(() => {
        const key = this.listLoadKey();
        if (key === oldKey || key !== this.lastLoadKey) {
          this.loadData();
        }
      })
      .catch(() => this.loadData());
  }

  /* ------------------------------- outputs ------------------------------- */

  onFiltersToggle(): void {
    void this.state.patch({ filters: this.filtersOpen() ? null : '1' }, true);
  }

  onFilterChange(event: { key: string; value: string }): void {
    if (event.key === 'q') {
      if (this.filterTimer) {
        clearTimeout(this.filterTimer);
      }
      this.filterTimer = setTimeout(() => this.applyFilterChange(event.key, event.value), 300);
      return;
    }
    this.applyFilterChange(event.key, event.value);
  }

  private applyFilterChange(key: string, value: string): void {
    const patch: CrmStatePatch = { [key]: value || null, page: null };
    void this.state.patch(patch, false);
  }

  onClearFilters(): void {
    const patch: CrmStatePatch = { page: null };
    for (const filter of this.activeFilters()) {
      patch[filter.key] = null;
    }
    patch['branch'] = null;
    void this.state.patch(patch, false);
  }

  onSortChange(event: { field: string; direction: 'asc' | 'desc' }): void {
    void this.state.patch({ sort: event.field, direction: event.direction, page: null }, false);
  }

  onPageChange(page: number): void {
    void this.state.patch({ page: page > 0 ? page : null }, false);
  }

  onSizeChange(size: number): void {
    void this.state.patch({ size: size === 100 ? null : size, page: null }, false);
  }

  onOrderChange(order: string[]): void {
    this.state.setColumns(order, this.hiddenColumns());
  }

  onHiddenChange(hidden: string[]): void {
    this.state.setColumns(this.columnOrder(), hidden);
  }

  onColumnsReset(): void {
    this.state.resetColumns(this.columnDefaults());
  }

  onRetry(): void {
    this.loadData();
  }

  onErrorReset(): void {
    this.workingContext.clearMemoryForFallback();
    this.memoryApplied.set([]);
    const patch: CrmStatePatch = {
      page: null,
      branch: null,
    };
    for (const filter of this.activeFilters()) {
      patch[filter.key] = null;
    }
    this.resetUrlAndReload(patch);
  }

  onRefreshClick(): void {
    this.refreshTick.update((value) => value + 1);
  }

  onCreateClick(): void {
    if (!this.canCreate()) {
      return;
    }
    this.openDrawer(this.config().createDrawer, '', { tab: this.defaultTab(this.config().createDrawer) });
  }

  onRowClick(row: any): void {
    this.onRowPrimary(row);
  }

  onRowPrimary(row: any): void {
    const id = String(row?.id ?? '');
    if (!id) {
      return;
    }
    this.openDrawer(this.config().rowDrawer, id, { tab: this.defaultTab(this.config().rowDrawer) });
  }

  private defaultTab(drawerName: string): string | null {
    switch (drawerName) {
      case 'order':
        return 'lines';
      case 'contract':
      case 'rma':
      case 'ticket':
        return 'info';
      default:
        return null;
    }
  }

  private openDrawer(name: string, id: string, extra?: CrmStatePatch): void {
    const patch: CrmStatePatch = {
      drawer: name,
      id: id || null,
      step: null,
      subDrawer: null,
      entity: null,
      auditTab: null,
      templateId: null,
      format: null,
      ...(extra ?? {}),
    };
    void this.state.patch(patch, false);
  }

  private closeAllDrawers(): void {
    void this.state.patch(
      {
        drawer: null,
        id: null,
        tab: null,
        step: null,
        subDrawer: null,
        entity: null,
        auditTab: null,
        templateId: null,
        format: null,
        account_id: null,
        order_id: null,
        quotation_id: null,
      },
      true,
    );
  }

  onDrawerClosed(): void {
    this.closeAllDrawers();
  }

  onSubDrawerClosed(): void {
    const direct = this.drawer() === 'audit' || this.drawer() === 'doc-output';
    const patch: CrmStatePatch = {
      subDrawer: null,
      entity: null,
      auditTab: null,
      templateId: null,
      format: null,
    };
    if (direct) {
      patch['drawer'] = null;
      patch['id'] = null;
      patch['tab'] = null;
      patch['step'] = null;
    }
    void this.state.patch(patch, true);
  }

  onDrawerTabChange(tab: string): void {
    void this.state.patch({ tab: tab || null }, false);
  }

  onDrawerStepChange(step: string): void {
    void this.state.patch({ step: step || null }, false);
  }

  onDrawerAuditTabChange(tab: string): void {
    void this.state.patch({ auditTab: tab || null }, false);
  }

  onOpenSubDrawer(kind: 'doc-output' | 'audit'): void {
    void this.state.patch(
      {
        subDrawer: kind,
        auditTab: kind === 'audit' ? 'approval' : null,
        templateId: null,
        format: kind === 'doc-output' ? 'pdf' : null,
      },
      false,
    );
  }

  onSubAuditTabChange(tab: string): void {
    void this.state.patch({ auditTab: tab || null }, false);
  }

  onNotified(event: { messageKey: string; params?: Record<string, unknown> }): void {
    this.toastKey.set(event.messageKey);
    this.toastParams.set(event.params ?? {});
    this.toastContinueDrawer.set(null);
  }

  onSaved(event: CrmDrawerSaved): void {
    this.toastKey.set(event.messageKey);
    this.toastParams.set(event.params ?? {});
    this.toastContinueDrawer.set(null);
    this.refreshTick.update((value) => value + 1);
    if (event.keepOpen) {
      return;
    }
    const continueDrawer = event.created && event.createDrawer && this.canManageDrawer(event.createDrawer)
      ? event.createDrawer
      : null;
    this.toastContinueDrawer.set(continueDrawer);
    this.closeAllDrawers();
  }

  private canManageDrawer(drawerKey: string): boolean {
    switch (drawerKey) {
      case 'price-list':
        return this.permissions.has('crm:price-list:manage');
      case 'order':
        return this.permissions.has('crm:sales-order:manage');
      case 'contract':
        return this.permissions.has('crm:contract:manage');
      case 'rma':
        return this.permissions.has('crm:rma:manage');
      case 'ticket':
        return this.permissions.has('crm:ticket:manage');
      default:
        return false;
    }
  }

  onToastContinue(): void {
    const drawerKey = this.toastContinueDrawer();
    if (!drawerKey) {
      return;
    }
    this.clearToast();
    this.openDrawer(drawerKey, '', { tab: this.defaultTab(drawerKey) });
  }

  onToastClose(): void {
    this.clearToast();
  }

  private clearToast(): void {
    this.toastKey.set('');
    this.toastParams.set({});
    this.toastContinueDrawer.set(null);
  }

  goFirstAllowed(): void {
    const target = this.permissions.firstAllowedScreen();
    void this.router.navigateByUrl(`/${target}`).catch(() => undefined);
  }

  /* --------------------------- context menu ------------------------------ */

  private menuItem(
    id: string,
    labelKey: string,
    icon: string,
    action: () => void,
    extra?: Partial<ContextMenuItem>,
  ): ContextMenuItem {
    return {
      id,
      labelKey,
      icon: icon as ContextMenuItem['icon'],
      action,
      ...(extra ?? {}),
    };
  }

  private buildContextMenu(raw: any, _index: number): ContextMenuItem[] {
    switch (this.screenKey()) {
      case 'price-lists':
        return this.priceListMenu(raw as CrmPriceList);
      case 'orders':
        return this.orderMenu(raw as CrmSalesOrder);
      case 'contracts':
        return this.contractMenu(raw as CrmContract);
      case 'returns':
        return this.returnsMenu(raw as CrmSalesReturn);
      case 'tickets':
        return this.ticketMenu(raw as CrmTicket);
      default:
        return [];
    }
  }

  private commonTail(
    p: string,
    code: string | undefined,
    filterField: string | null,
    filterValue: string | undefined,
    sortField: string,
  ): ContextMenuItem[] {
    const items: ContextMenuItem[] = [];
    items.push(
      this.menuItem(`${p}-context-menu-copy`, 'crm.common.copy_code', 'copy', () => copyCrmText(code), {
        disabled: !code,
        disabledReasonKey: 'crm.common.no_value',
      }),
    );
    if (filterField) {
      items.push(
        this.menuItem(`${p}-context-menu-filter`, 'crm.common.filter_by_status', 'filter', () =>
          void this.state.patch({ [filterField]: filterValue || null, page: null }, false),
        {
          disabled: !filterValue,
          disabledReasonKey: 'crm.common.no_value',
        }),
      );
    }
    items.push(
      this.menuItem(`${p}-context-menu-sort`, 'crm.common.sort_by_created', 'sliders', () =>
        this.applySortToggle(sortField),
      ),
    );
    items.push(
      this.menuItem(`${p}-context-menu-columns`, 'COMMON_COLUMNS', 'columns', () => {
        const button = document.getElementById(`${this.headerPrefix()}-columns-btn`);
        if (button instanceof HTMLElement) {
          button.click();
        }
      }),
    );
    return items;
  }

  private applySortToggle(field: string): void {
    const direction: 'asc' | 'desc' =
      this.sortField() === field && this.sortDirection() === 'asc' ? 'desc' : 'asc';
    void this.state.patch({ sort: field, direction, page: null }, false);
  }

  private priceListMenu(priceList: CrmPriceList): ContextMenuItem[] {
    const p = this.entityPrefix();
    const id = String(priceList.id);
    const items: ContextMenuItem[] = [
      this.menuItem(`${p}-context-menu-view`, 'COMMON_VIEW_DETAIL', 'eye', () =>
        this.openDrawer('price-list', id),
      ),
    ];
    if (this.permissions.has('crm:price-list:manage')) {
      items.push(
        this.menuItem(`${p}-context-menu-edit`, 'COMMON_EDIT', 'edit-2', () =>
          this.openDrawer('price-list', id),
        ),
      );
      items.push(
        this.menuItem(`${p}-context-menu-archive`, 'COMMON_DELETE', 'trash-2', () => this.archivePriceList(priceList), {
          danger: true,
        }),
      );
    }
    items.push(
      this.menuItem(`${p}-context-menu-copy`, 'crm.common.copy_code', 'copy', () => copyCrmText(priceList.code), {
        disabled: !priceList.code,
        disabledReasonKey: 'crm.common.no_value',
      }),
    );
    items.push(
      this.menuItem(`${p}-context-menu-filter`, 'crm.common.filter_by_status', 'filter', () =>
        void this.state.patch({ applies_to: priceList.applies_to || null, page: null }, false),
      {
        disabled: !priceList.applies_to,
        disabledReasonKey: 'crm.common.no_value',
      }),
    );
    items.push(
      this.menuItem(`${p}-context-menu-sort`, 'crm.common.sort_by_priority', 'sliders', () =>
        this.applySortToggle('priority'),
      ),
    );
    items.push(
      this.menuItem(`${p}-context-menu-columns`, 'COMMON_COLUMNS', 'columns', () => {
        const button = document.getElementById(`${this.headerPrefix()}-columns-btn`);
        if (button instanceof HTMLElement) {
          button.click();
        }
      }),
    );
    return items;
  }

  private archivePriceList(priceList: CrmPriceList): void {
    this.api.deletePriceList(priceList.id).subscribe({
      next: () => {
        this.toastKey.set('crm.success.price_list_archived');
        this.toastParams.set({});
        this.refreshTick.update((value) => value + 1);
      },
      error: (error: ApiErrorResponse) => this.errorText.set(this.errors.map(error).message),
    });
  }

  private orderMenu(order: CrmSalesOrder): ContextMenuItem[] {
    const p = this.entityPrefix();
    const id = String(order.id);
    const status = (order.status ?? '').toUpperCase();
    const items: ContextMenuItem[] = [
      this.menuItem(`${p}-context-menu-view`, 'COMMON_VIEW_DETAIL', 'eye', () =>
        this.openDrawer('order', id, { tab: 'lines' }),
      ),
    ];
    if (this.permissions.has('crm:sales-order:manage') && status === 'DRAFT') {
      items.push(
        this.menuItem(`${p}-context-menu-edit`, 'COMMON_EDIT', 'edit-2', () =>
          this.openDrawer('order', id, { tab: 'lines' }),
        ),
      );
    }
    if (this.permissions.has('crm:sales-order:confirm') && ['DRAFT', 'PENDING_APPROVAL', 'APPROVED', 'CONFIRMED_BACKORDER'].includes(status)) {
      items.push(
        this.menuItem(`${p}-context-menu-confirm`, 'crm.order.drawer.btn.confirm', 'check', () =>
          this.openDrawer('order', id, { tab: 'lines', step: 'confirm' }),
        ),
      );
    }
    if (this.permissions.has('crm:sales-order:cancel') && !['CANCELLED', 'CLOSED', 'CLOSED_REMAINING'].includes(status)) {
      items.push(
        this.menuItem(`${p}-context-menu-cancel`, 'crm.order.drawer.btn.cancel', 'x', () =>
          this.openDrawer('order', id, { tab: 'lines', step: 'cancel' }),
        ),
      );
    }
    if (this.permissions.has('crm:sales-order:close-remaining') && ['PARTIAL_DELIVERED', 'CONFIRMED_BACKORDER', 'CONFIRMED'].includes(status)) {
      items.push(
        this.menuItem(`${p}-context-menu-close-remaining`, 'crm.order.drawer.btn.close_remaining', 'minus', () =>
          this.openDrawer('order', id, { tab: 'lines', step: 'close-remaining' }),
        ),
      );
    }
    if (this.permissions.has('crm:document:output')) {
      items.push(
        this.menuItem(`${p}-context-menu-print-email`, 'crm.common.action.print_email', 'file-text', () =>
          this.openDocOutput('SALES_ORDER', id),
        ),
      );
    }
    if (this.permissions.has('crm:rma:manage') && ['PARTIAL_DELIVERED', 'DELIVERED'].includes(status)) {
      items.push(
        this.menuItem(`${p}-context-menu-create-rma`, 'crm.rma.header.btn_create', 'rotate-ccw', () => {
          void this.router
            .navigateByUrl(`/returns?drawer=rma&order_id=${encodeURIComponent(id)}&tab=info`)
            .catch(() => undefined);
        }),
      );
    }
    if (order.account_id && this.permissions.has('crm:payment:record')) {
      items.push(
        this.menuItem(`${p}-context-menu-record-payment`, 'crm.receivable.btn.record_receipt', 'dollar-sign', () => {
          void this.router
            .navigateByUrl(`/receivables?drawer=receipt&account_id=${encodeURIComponent(String(order.account_id))}`)
            .catch(() => undefined);
        }),
      );
    }
    if (this.permissions.has('crm:audit:read')) {
      items.push(
        this.menuItem(`${p}-context-menu-audit`, 'crm.audit.drawer.title', 'shield', () =>
          this.openAudit('SALES_ORDER', id),
        ),
      );
    }
    items.push(...this.commonTail(p, order.order_no, 'status', order.status, 'created_at'));
    return items;
  }

  private contractMenu(contract: CrmContract): ContextMenuItem[] {
    const p = this.entityPrefix();
    const id = String(contract.id);
    const status = (contract.status ?? '').toUpperCase();
    const items: ContextMenuItem[] = [
      this.menuItem(`${p}-context-menu-view`, 'COMMON_VIEW_DETAIL', 'eye', () =>
        this.openDrawer('contract', id, { tab: 'info' }),
      ),
    ];
    if (this.permissions.has('crm:contract:manage') && status === 'DRAFT') {
      items.push(
        this.menuItem(`${p}-context-menu-edit`, 'COMMON_EDIT', 'edit-2', () =>
          this.openDrawer('contract', id, { tab: 'info' }),
        ),
      );
      items.push(
        this.menuItem(`${p}-context-menu-submit`, 'crm.contract.drawer.btn.submit', 'send', () =>
          this.openDrawer('contract', id, { tab: 'info' }),
        ),
      );
    }
    if (this.permissions.has('crm:contract:approve') && status === 'PENDING_APPROVAL') {
      items.push(
        this.menuItem(`${p}-context-menu-approve`, 'crm.contract.drawer.btn.approve', 'check', () =>
          this.openDrawer('contract', id, { tab: 'info', step: 'approve' }),
        ),
      );
      items.push(
        this.menuItem(`${p}-context-menu-reject`, 'crm.contract.drawer.btn.reject', 'x', () =>
          this.openDrawer('contract', id, { tab: 'info', step: 'reject' }),
        ),
      );
    }
    if (this.permissions.has('crm:contract:manage') && ['ACTIVE', 'EXPIRING_SOON'].includes(status)) {
      items.push(
        this.menuItem(`${p}-context-menu-terminate`, 'crm.contract.drawer.btn.terminate', 'minus', () =>
          this.openDrawer('contract', id, { tab: 'info', step: 'terminate' }),
        ),
      );
    }
    if (this.permissions.has('crm:document:output')) {
      items.push(
        this.menuItem(`${p}-context-menu-print-email`, 'crm.common.action.print_email', 'file-text', () =>
          this.openDocOutput('CONTRACT', id),
        ),
      );
    }
    if (this.permissions.has('crm:audit:read')) {
      items.push(
        this.menuItem(`${p}-context-menu-audit`, 'crm.audit.drawer.title', 'shield', () =>
          this.openAudit('CONTRACT', id),
        ),
      );
    }
    items.push(...this.commonTail(p, contract.contract_no, 'status', contract.status, 'created_at'));
    return items;
  }

  private returnsMenu(rma: CrmSalesReturn): ContextMenuItem[] {
    const p = this.entityPrefix();
    const id = String(rma.id);
    const status = (rma.status ?? '').toUpperCase();
    const items: ContextMenuItem[] = [
      this.menuItem(`${p}-context-menu-view`, 'COMMON_VIEW_DETAIL', 'eye', () =>
        this.openDrawer('rma', id, { tab: 'info' }),
      ),
    ];
    if (this.permissions.has('crm:rma:manage') && ['DRAFT', 'REJECTED'].includes(status)) {
      items.push(
        this.menuItem(`${p}-context-menu-edit`, 'COMMON_EDIT', 'edit-2', () =>
          this.openDrawer('rma', id, { tab: 'info' }),
        ),
      );
      items.push(
        this.menuItem(`${p}-context-menu-submit`, 'crm.rma.drawer.btn.submit', 'send', () =>
          this.openDrawer('rma', id, { tab: 'info', step: 'submit' }),
        ),
      );
    }
    if (this.permissions.has('crm:rma:approve') && status === 'PENDING_APPROVAL') {
      items.push(
        this.menuItem(`${p}-context-menu-approve`, 'crm.rma.drawer.btn.approve', 'check', () =>
          this.openDrawer('rma', id, { tab: 'info', step: 'approve' }),
        ),
      );
      items.push(
        this.menuItem(`${p}-context-menu-reject`, 'crm.rma.drawer.btn.reject', 'x', () =>
          this.openDrawer('rma', id, { tab: 'info', step: 'reject' }),
        ),
      );
    }
    if (this.permissions.has('crm:rma:settle') && status === 'STOCK_RECEIVED') {
      items.push(
        this.menuItem(`${p}-context-menu-settle`, 'crm.rma.drawer.btn.settle', 'dollar-sign', () =>
          this.openDrawer('rma', id, { tab: 'settlements', step: 'settle' }),
        ),
      );
    }
    if (this.permissions.has('crm:rma:manage') && ['DRAFT', 'PENDING_APPROVAL'].includes(status)) {
      items.push(
        this.menuItem(`${p}-context-menu-cancel`, 'crm.rma.drawer.btn.cancel', 'x', () =>
          this.openDrawer('rma', id, { tab: 'info', step: 'cancel' }),
        ),
      );
    }
    if (this.permissions.has('crm:document:output')) {
      items.push(
        this.menuItem(`${p}-context-menu-print-email`, 'crm.common.action.print_email', 'file-text', () =>
          this.openDocOutput('RMA', id),
        ),
      );
    }
    if (this.permissions.has('crm:audit:read')) {
      items.push(
        this.menuItem(`${p}-context-menu-audit`, 'crm.audit.drawer.title', 'shield', () =>
          this.openAudit('RMA', id),
        ),
      );
    }
    items.push(...this.commonTail(p, rma.rma_no, 'status', rma.status, 'created_at'));
    return items;
  }

  private ticketMenu(ticket: CrmTicket): ContextMenuItem[] {
    const p = this.entityPrefix();
    const id = String(ticket.id);
    const status = (ticket.status ?? '').toUpperCase();
    const closed = status === 'CLOSED' || status === 'CANCELLED';
    const items: ContextMenuItem[] = [
      this.menuItem(`${p}-context-menu-view`, 'COMMON_VIEW_DETAIL', 'eye', () =>
        this.openDrawer('ticket', id, { tab: 'info' }),
      ),
    ];
    if (this.permissions.has('crm:ticket:manage') && !closed) {
      items.push(
        this.menuItem(`${p}-context-menu-edit`, 'COMMON_EDIT', 'edit-2', () =>
          this.openDrawer('ticket', id, { tab: 'info' }),
        ),
      );
      items.push(
        this.menuItem(`${p}-context-menu-status`, 'crm.ticket.drawer.btn.status', 'sliders', () =>
          this.openDrawer('ticket', id, { tab: 'info', step: 'status' }),
        ),
      );
    }
    if (this.permissions.has('crm:ticket:assign') && !closed) {
      items.push(
        this.menuItem(`${p}-context-menu-assign`, 'crm.ticket.drawer.btn.assign', 'user', () =>
          this.openDrawer('ticket', id, { tab: 'info', step: 'assign' }),
        ),
      );
    }
    if (this.permissions.has('crm:csat:manage')) {
      items.push(
        this.menuItem(`${p}-context-menu-send-csat`, 'crm.ticket.drawer.btn.send_csat', 'mail', () =>
          this.openDrawer('ticket', id, { tab: 'csat', step: 'send-csat' }),
        ),
      );
    }
    if (this.permissions.has('crm:ticket:close') && !closed) {
      items.push(
        this.menuItem(`${p}-context-menu-close`, 'crm.ticket.drawer.btn.close', 'check', () =>
          this.openDrawer('ticket', id, { tab: 'info', step: 'close' }),
        ),
      );
    }
    if (this.permissions.has('crm:audit:read')) {
      items.push(
        this.menuItem(`${p}-context-menu-audit`, 'crm.audit.drawer.title', 'shield', () =>
          this.openAudit('TICKET', id),
        ),
      );
    }
    items.push(...this.commonTail(p, ticket.ticket_code, 'status', ticket.status, 'created_at'));
    return items;
  }

  private openAudit(entityType: string, id: string): void {
    void this.state.patch(
      {
        drawer: 'audit',
        entity: entityType,
        id,
        auditTab: 'approval',
        subDrawer: null,
        templateId: null,
        format: null,
        tab: null,
        step: null,
      },
      false,
    );
  }

  private openDocOutput(entityType: string, id: string): void {
    void this.state.patch(
      {
        drawer: 'doc-output',
        entity: entityType,
        id,
        format: 'pdf',
        templateId: null,
        auditTab: null,
        subDrawer: null,
        tab: null,
        step: null,
      },
      false,
    );
  }
}
