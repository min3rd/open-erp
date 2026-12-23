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
  TabItem,
  TranslatePipe,
} from '@shared';
import {
  AgingBucket,
  ReceivableEntryType,
} from '@shared/enums/crm.enum';
import { CrmApiService, CrmQueryValue } from '../core/crm-api.service';
import { CrmDataViewComponent } from '../components/crm-data-view.component';
import { CrmReceiptDrawerComponent } from '../components/crm-receipt-drawer.component';
import { CrmDrawerSaved } from '../core/crm-drawer.model';
import { CrmErrorMapper } from '../core/crm-error.mapper';
import { CrmListStateService, CrmStatePatch } from '../core/crm-list-state.service';
import { CrmColumn, CrmFilterDef, CrmFilterValues } from '../core/crm-list-config';
import { CrmFilterBinding, CrmListHydrationConfig, CrmWorkingContextService } from '../core/crm-working-context.service';
import { CrmAccount, CrmAgingBucketAmount, CrmAgingSummary, CrmCustomerAgingRow, CrmExportResult, CrmReceivableLedgerEntry } from '../core/crm.model';
import { CrmPermissionService } from '../core/crm-permission.service';
import { enumOptions } from '../core/crm-screen-configs';
import {
  crmBadgeVariant,
  crmEnumLabel,
  formatCrmDateOnly,
  formatCrmNumber,
} from '../core/crm-display.util';
import { copyCrmText, downloadCrmBlob } from '../core/crm-ui.util';

const SAFE_TOKEN = /^[A-Za-z0-9_.:-]{1,64}$/;
const isToken = (value: string): boolean => SAFE_TOKEN.test(value);
const oneOf = (values: readonly string[]) => (value: string): boolean => values.includes(value);
const isIsoDateOnly = (value: string): boolean => /^\d{4}-\d{2}-\d{2}$/.test(value);

const RECEIVABLE_TABS: TabItem[] = [
  { id: 'aging', labelKey: 'crm.receivable.tab.aging' },
  { id: 'ledger', labelKey: 'crm.receivable.tab.ledger' },
];

const AGING_COLUMNS: CrmColumn[] = [
  { key: 'account_code', labelKey: 'crm.receivable.table.col.account_code', cellType: 'code', sortable: true, width: '9rem' },
  { key: 'account_name', labelKey: 'crm.receivable.table.col.account', valueKeys: ['account_name', 'account_display'] },
  { key: 'current', labelKey: 'crm.receivable.table.col.current', cellType: 'number', align: 'right', width: '7rem' },
  { key: 'days_1_30', labelKey: 'crm.receivable.table.col.days_1_30', cellType: 'number', align: 'right', width: '7rem' },
  { key: 'days_31_60', labelKey: 'crm.receivable.table.col.days_31_60', cellType: 'number', align: 'right', width: '7rem' },
  { key: 'days_61_90', labelKey: 'crm.receivable.table.col.days_61_90', cellType: 'number', align: 'right', width: '7rem' },
  { key: 'over_90', labelKey: 'crm.receivable.table.col.over_90', cellType: 'number', align: 'right', width: '7rem' },
  { key: 'total_outstanding', labelKey: 'crm.receivable.table.col.total_outstanding', cellType: 'number', align: 'right', sortable: true, width: '8rem' },
  { key: 'overdue_amount', labelKey: 'crm.receivable.table.col.overdue_amount', cellType: 'number', align: 'right', sortable: true, width: '8rem' },
  { key: 'currency_code', labelKey: 'crm.receivable.table.col.currency', width: '5rem' },
];

const LEDGER_COLUMNS: CrmColumn[] = [
  { key: 'entry_date', labelKey: 'crm.receivable.ledger.col.entry_date', cellType: 'dateOnly', sortable: true, width: '7rem' },
  { key: 'entry_type', labelKey: 'crm.receivable.ledger.col.entry_type', cellType: 'badge', enumPrefix: 'receivable_entry_type', width: '11rem' },
  { key: 'description', labelKey: 'crm.receivable.ledger.col.description' },
  { key: 'debit_amount', labelKey: 'crm.receivable.ledger.col.debit', cellType: 'number', align: 'right', width: '8rem' },
  { key: 'credit_amount', labelKey: 'crm.receivable.ledger.col.credit', cellType: 'number', align: 'right', width: '8rem' },
  { key: 'currency_code', labelKey: 'crm.receivable.ledger.col.currency', width: '5rem' },
  { key: 'due_date', labelKey: 'crm.receivable.ledger.col.due_date', cellType: 'dateOnly', width: '7rem' },
  { key: 'created_at', labelKey: 'crm.receivable.ledger.col.created_at', cellType: 'date', sortable: true, width: '8rem' },
];

const AGING_SORT = ['account_code', 'total_outstanding', 'overdue_amount'];
const LEDGER_SORT = ['entry_date', 'created_at'];

const FILTER_BINDINGS: CrmFilterBinding[] = [
  { urlKey: 'agingBucket', contextKey: 'aging_bucket', validate: oneOf(Object.values(AgingBucket)) },
  { urlKey: 'account', contextKey: 'account_id', validate: isToken },
  { urlKey: 'branch', contextKey: 'branch_id', validate: isToken },
  { urlKey: 'asOf', contextKey: 'as_of', validate: isIsoDateOnly },
  { urlKey: 'entryType', contextKey: 'entry_type', validate: oneOf(Object.values(ReceivableEntryType)) },
  { urlKey: 'from', contextKey: 'from', validate: isIsoDateOnly },
  { urlKey: 'to', contextKey: 'to', validate: isIsoDateOnly },
];

/**
 * Receivables / AR Aging screen (DES-UI §3 #10, §6.2): aging / ledger tabs,
 * 5 aging buckets, append-only ledger, CSV export, payment receipt drawer.
 */
@Component({
  selector: 'app-crm-receivable-screen',
  standalone: true,
  imports: [
    CommonModule,
    CrmDataViewComponent,
    CrmReceiptDrawerComponent,
    PageHeaderComponent,
    SharpButtonComponent,
    TranslatePipe,
  ],
  providers: [CrmListStateService],
  changeDetection: ChangeDetectionStrategy.OnPush,
  templateUrl: './crm-receivable-screen.component.html',
  host: { class: 'flex min-h-0 min-w-0 flex-1 flex-col' },
})
export class CrmReceivableScreenComponent implements OnInit {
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

  readonly tabs = RECEIVABLE_TABS;
  readonly forbidden = signal(false);
  readonly contextReady = signal(false);
  readonly rows = signal<unknown[]>([]);
  readonly loading = signal(false);
  readonly errorText = signal('');
  readonly totalItems = signal(0);
  readonly totalPages = signal(0);
  readonly summary = signal<CrmAgingSummary | null>(null);
  readonly summaryLoading = signal(false);
  readonly summaryError = signal('');
  readonly exporting = signal(false);
  readonly downloadingExport = signal(false);
  readonly exportError = signal('');
  readonly exportResult = signal<CrmExportResult | null>(null);
  readonly refreshTick = signal(0);
  readonly memoryApplied = signal<string[]>([]);
  readonly toastKey = signal('');
  readonly toastParams = signal<Record<string, unknown>>({});
  readonly toastContinueDrawer = signal<string | null>(null);

  private fallbackUsed = false;
  private lastLoadKey = '';
  private hydrationStarted = false;
  private filterTimer?: ReturnType<typeof setTimeout>;

  readonly tab = computed<'aging' | 'ledger'>(() =>
    this.state.get('tab') === 'ledger' ? 'ledger' : 'aging',
  );
  readonly agingBucket = computed(() => this.state.get('agingBucket').trim());
  readonly account = computed(() => this.state.get('account').trim());
  readonly branch = computed(() => this.state.get('branch').trim());
  readonly asOf = computed(() => this.state.get('asOf').trim());
  readonly q = computed(() => (this.state.get('q') ?? '').trim().slice(0, 200));
  readonly entryType = computed(() => this.state.get('entryType').trim());
  readonly from = computed(() => this.state.get('from').trim());
  readonly to = computed(() => this.state.get('to').trim());
  readonly filtersOpen = computed(() => this.state.get('filters') === '1');

  readonly drawer = computed(() => this.state.get('drawer'));
  readonly drawerId = computed(() => this.state.get('id'));
  readonly initialAccountId = computed(() => this.state.get('account_id'));

  readonly page = computed(() => {
    const value = this.state.getNumber('page', 0);
    return Number.isInteger(value) && value >= 0 ? value : 0;
  });
  readonly size = computed(() => {
    const value = this.state.getNumber('size', 100);
    return [20, 50, 100, 200].includes(value) ? value : 100;
  });
  readonly sortAllowlist = computed(() => (this.tab() === 'aging' ? AGING_SORT : LEDGER_SORT));
  readonly defaultSort = computed(() =>
    this.tab() === 'aging'
      ? { field: 'account_code', direction: 'asc' as const }
      : { field: 'entry_date', direction: 'desc' as const },
  );
  readonly sortField = computed(() => {
    const raw = this.state.get('sort');
    return raw && this.sortAllowlist().includes(raw) ? raw : this.defaultSort().field;
  });
  readonly sortDirection = computed<'asc' | 'desc'>(() => {
    const raw = this.state.get('direction');
    return raw === 'asc' || raw === 'desc' ? raw : this.defaultSort().direction;
  });

  readonly activeColumns = computed(() => (this.tab() === 'aging' ? AGING_COLUMNS : LEDGER_COLUMNS));
  readonly columnDefaults = computed(() => this.activeColumns().map((column) => column.key));
  readonly columnPrefs = computed(() => this.state.readColumns(this.columnDefaults()));
  readonly columnOrder = computed(() => this.columnPrefs().order);
  readonly hiddenColumns = computed(() => this.columnPrefs().hidden);

  readonly tableId = computed(() =>
    this.tab() === 'aging' ? 'crm-receivable-aging-table' : 'crm-receivable-ledger-table',
  );
  readonly columnIdPrefix = computed(() =>
    this.tab() === 'aging' ? 'crm-receivable-aging' : 'crm-receivable-ledger',
  );
  readonly emptyKey = computed(() =>
    this.tab() === 'aging' ? 'crm.receivable.aging.empty' : 'crm.receivable.ledger.empty',
  );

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

  readonly activeFilters = computed<CrmFilterDef[]>(() => {
    if (this.tab() === 'aging') {
      return [
        {
          key: 'agingBucket',
          type: 'select',
          labelKey: 'crm.receivable.filter.aging_bucket',
          options: enumOptions(Object.values(AgingBucket), 'aging_bucket'),
          controlId: 'crm-receivable-filter-aging-bucket',
        },
        {
          key: 'account',
          type: 'entity',
          labelKey: 'crm.receivable.filter.account',
          placeholderKey: 'crm.common.search_placeholder',
          controlId: 'crm-receivable-filter-account',
          loadOptions: this.searchAccounts,
        },
        {
          key: 'branch',
          type: 'select',
          labelKey: 'crm.receivable.filter.branch',
          controlId: 'crm-receivable-filter-branch',
        },
        {
          key: 'asOf',
          type: 'date',
          labelKey: 'crm.receivable.filter.as_of',
          controlId: 'crm-receivable-filter-as-of',
        },
      ];
    }
    return [
      {
        key: 'q',
        type: 'text',
        labelKey: 'COMMON_SEARCH',
        placeholderKey: 'crm.common.search_placeholder',
        controlId: 'crm-receivable-filter-search',
      },
      {
        key: 'account',
        type: 'entity',
        labelKey: 'crm.receivable.filter.account',
        placeholderKey: 'crm.common.search_placeholder',
        controlId: 'crm-receivable-filter-account',
        loadOptions: this.searchAccounts,
      },
      {
        key: 'entryType',
        type: 'select',
        labelKey: 'crm.receivable.filter.entry_type',
        options: enumOptions(Object.values(ReceivableEntryType), 'receivable_entry_type'),
        controlId: 'crm-receivable-filter-entry-type',
      },
      {
        key: 'from',
        type: 'date',
        labelKey: 'crm.receivable.filter.from',
        controlId: 'crm-receivable-filter-from',
      },
      {
        key: 'to',
        type: 'date',
        labelKey: 'crm.receivable.filter.to',
        controlId: 'crm-receivable-filter-to',
      },
    ];
  });

  readonly filterValues = computed<CrmFilterValues>(() => {
    const values: CrmFilterValues = {};
    for (const filter of this.activeFilters()) {
      values[filter.key] = this.state.get(filter.key) ?? '';
    }
    return values;
  });

  readonly filterOptions = computed<Record<string, SelectOption[]>>(() => {
    const all: SelectOption = { value: '', labelKey: 'COMMON_ALL' };
    return {
      branch: [
        all,
        ...this.workingContext.branches().map((branch) => ({
          value: branch.id,
          label: branch.code && branch.name ? `${branch.code} - ${branch.name}` : branch.name || branch.code,
        })),
      ],
    };
  });

  readonly bucketCards = computed(() => {
    const buckets = this.summary()?.buckets ?? [];
    return Object.values(AgingBucket).map((bucket) => {
      const found: CrmAgingBucketAmount | undefined = buckets.find(
        (item) => String(item.bucket ?? '').toUpperCase() === bucket,
      );
      return {
        bucket,
        amount: found?.amount ?? null,
        count: found?.count ?? null,
        key: String(bucket).toLowerCase(),
      };
    });
  });

  readonly rowKeyFn = computed<(row: any) => string>(() =>
    this.tab() === 'aging'
      ? (row: any) => String(row?.account_id ?? '')
      : (row: any) => String(row?.id ?? ''),
  );

  readonly contextMenuResolver = computed(
    () => (row: any, index: number): ContextMenuItem[] => this.buildContextMenu(row, index),
  );

  readonly toastMessage = computed(() => {
    const key = this.toastKey();
    return key ? this.i18n.t(key, this.toastParams()) : '';
  });
  readonly showToastContinue = computed(() => Boolean(this.toastContinueDrawer()));
  readonly canExport = computed(() => this.permissions.has('crm:receivable:export'));
  readonly canRecord = computed(() => this.permissions.has('crm:payment:record'));

  readonly listLoadKey = computed(() =>
    [
      this.tab(),
      this.agingBucket(),
      this.account(),
      this.branch(),
      this.asOf(),
      this.q(),
      this.entryType(),
      this.from(),
      this.to(),
      this.page(),
      this.size(),
      this.sortField(),
      this.sortDirection(),
      this.refreshTick(),
    ].join('|'),
  );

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
    this.state.bind('receivables', {
      onPatch: (patch) => {
        this.workingContext.applyUrlPatch(patch, this.currentHydrationConfig());
      },
    });
    this.workingContext.refreshContext();
    this.workingContext.ensureOptions();

    if (!this.permissions.canReadScreen('receivables')) {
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
    return {
      screenKey: 'receivables',
      urlParams: this.readQuery(),
      filterBindings: FILTER_BINDINGS,
      useContextBranch: true,
      useContextPipeline: false,
      sortAllowlist: this.sortAllowlist(),
      columnKeys: this.columnDefaults(),
      allowView: false,
      tabValues: ['aging', 'ledger'],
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
    if (this.tab() === 'aging') {
      this.loadSummary();
      this.loadAging();
      return;
    }
    this.loadLedger();
  }

  private loadSummary(): void {
    this.summaryLoading.set(true);
    this.summaryError.set('');
    const query: Record<string, CrmQueryValue> = {};
    if (this.asOf()) {
      query['as_of'] = this.asOf();
    }
    if (this.branch()) {
      query['branch_id'] = this.branch();
    }
    this.api.receivablesAgingSummary(query).subscribe({
      next: (response) => {
        this.summary.set(response?.data ?? null);
        this.summaryLoading.set(false);
      },
      error: (error: ApiErrorResponse) => {
        this.summary.set(null);
        this.summaryError.set(this.errors.map(error).message);
        this.summaryLoading.set(false);
      },
    });
  }

  private loadAging(): void {
    this.loading.set(true);
    this.errorText.set('');
    const query: Record<string, CrmQueryValue> = {
      page: this.page(),
      size: this.size(),
      sort: this.sortField(),
      direction: this.sortDirection(),
    };
    if (this.agingBucket()) query['aging_bucket'] = this.agingBucket();
    if (this.asOf()) query['as_of'] = this.asOf();
    if (this.branch()) query['branch_id'] = this.branch();
    if (this.account()) query['account_id'] = this.account();
    this.api.receivablesAgingCustomers(query).subscribe({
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

  private loadLedger(): void {
    this.loading.set(true);
    this.errorText.set('');
    const query: Record<string, CrmQueryValue> = {
      page: this.page(),
      size: this.size(),
      sort: this.sortField(),
      direction: this.sortDirection(),
    };
    if (this.q()) query['q'] = this.q();
    if (this.account()) query['account_id'] = this.account();
    if (this.entryType()) query['entry_type'] = this.entryType();
    if (this.from()) query['entry_date_from'] = this.from();
    if (this.to()) query['entry_date_to'] = this.to();
    this.api.listReceivableLedger(query).subscribe({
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
    for (const key of ['agingBucket', 'account', 'branch', 'asOf', 'entryType', 'from', 'to', 'page', 'size', 'sort', 'direction', 'columns', 'tab']) {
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
    void this.state.patch({ [key]: value || null, page: null }, false);
  }

  onClearFilters(): void {
    const patch: CrmStatePatch = { page: null };
    for (const filter of this.activeFilters()) {
      patch[filter.key] = null;
    }
    patch['branch'] = null;
    void this.state.patch(patch, false);
  }

  onTabChange(tabId: string): void {
    if (tabId !== 'aging' && tabId !== 'ledger') {
      return;
    }
    if (tabId === this.tab()) {
      return;
    }
    if (tabId === 'ledger') {
      void this.state.patch(
        {
          tab: 'ledger',
          page: null,
          sort: null,
          direction: null,
          columns: null,
          agingBucket: null,
        },
        false,
      );
      return;
    }
    void this.state.patch(
      {
        tab: null,
        page: null,
        sort: null,
        direction: null,
        columns: null,
        q: null,
        entryType: null,
        from: null,
        to: null,
      },
      false,
    );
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
    const patch: CrmStatePatch = { page: null, branch: null };
    for (const filter of this.activeFilters()) {
      patch[filter.key] = null;
    }
    this.resetUrlAndReload(patch);
  }

  onRefreshClick(): void {
    this.refreshTick.update((value) => value + 1);
  }

  onRowClick(row: any): void {
    this.onRowPrimary(row);
  }

  onRowPrimary(row: any): void {
    if (this.tab() === 'aging') {
      const accountId = String((row as CrmCustomerAgingRow)?.account_id ?? '');
      if (!accountId) {
        return;
      }
      void this.state.patch(
        {
          tab: 'ledger',
          account: accountId,
          page: null,
          sort: null,
          direction: null,
          columns: null,
          agingBucket: null,
        },
        false,
      );
      return;
    }
    const entry = row as CrmReceivableLedgerEntry;
    if (entry?.receipt_id && this.permissions.has('crm:payment:read')) {
      this.openReceipt(String(entry.receipt_id), '');
    }
  }

  openRecordReceipt(): void {
    if (!this.canRecord()) {
      return;
    }
    this.openReceipt('', this.account());
  }

  private openReceipt(id: string, accountId: string): void {
    void this.state.patch(
      {
        drawer: 'receipt',
        id: id || null,
        account_id: accountId || null,
      },
      false,
    );
  }

  onDrawerClosed(): void {
    void this.state.patch({ drawer: null, id: null, account_id: null }, true);
  }

  onSaved(event: CrmDrawerSaved): void {
    this.toastKey.set(event.messageKey);
    this.toastParams.set(event.params ?? {});
    const continueDrawer = event.created && event.createDrawer === 'receipt' && this.canRecord()
      ? 'receipt'
      : null;
    this.toastContinueDrawer.set(continueDrawer);
    this.refreshTick.update((value) => value + 1);
    this.onDrawerClosed();
  }

  onToastContinue(): void {
    const drawerKey = this.toastContinueDrawer();
    if (!drawerKey) {
      return;
    }
    this.clearToast();
    this.openReceipt('', '');
  }

  onToastClose(): void {
    this.clearToast();
  }

  private clearToast(): void {
    this.toastKey.set('');
    this.toastParams.set({});
    this.toastContinueDrawer.set(null);
  }

  /* ------------------------------- export -------------------------------- */

  exportAging(): void {
    if (this.exporting() || !this.canExport()) {
      return;
    }
    this.exporting.set(true);
    this.exportError.set('');
    this.exportResult.set(null);
    this.api
      .exportReceivablesAging({
        as_of: this.asOf() || null,
        branch_id: this.branch() || null,
        aging_bucket: this.agingBucket() || null,
        account_id: this.account() || null,
        format: 'CSV',
      })
      .subscribe({
        next: (response) => {
          this.exporting.set(false);
          this.exportResult.set(response?.data ?? null);
        },
        error: (error: ApiErrorResponse) => {
          this.exporting.set(false);
          this.exportError.set(this.errors.map(error).message);
        },
      });
  }

  downloadAgingExport(): void {
    const result = this.exportResult();
    if (this.downloadingExport() || !result?.download_url) {
      return;
    }
    this.downloadingExport.set(true);
    this.exportError.set('');
    this.api.downloadExport(result.download_url).subscribe({
      next: (blob) => {
        this.downloadingExport.set(false);
        downloadCrmBlob(blob, `ar-aging.${(result.format || 'csv').toLowerCase()}`);
      },
      error: (error: ApiErrorResponse) => {
        this.downloadingExport.set(false);
        this.exportError.set(this.errors.map(error).message);
      },
    });
  }

  bucketLabel(bucket: string): string {
    return crmEnumLabel(this.i18n, 'aging_bucket', bucket);
  }

  moneyText(value: unknown): string {
    return formatCrmNumber(value) || '—';
  }

  countText(value: unknown): string {
    if (value === null || value === undefined) {
      return '—';
    }
    return formatCrmNumber(value);
  }

  dateOnlyText(value: unknown): string {
    return formatCrmDateOnly(value) || '—';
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

  private columnsMenuItem(): ContextMenuItem {
    return this.menuItem('crm-receivable-context-menu-columns', 'COMMON_COLUMNS', 'columns', () => {
      const button = document.getElementById('crm-receivable-columns-btn');
      if (button instanceof HTMLElement) {
        button.click();
      }
    });
  }

  private buildContextMenu(raw: any, _index: number): ContextMenuItem[] {
    if (this.tab() === 'aging') {
      return this.agingMenu(raw as CrmCustomerAgingRow);
    }
    return this.ledgerMenu(raw as CrmReceivableLedgerEntry);
  }

  private agingMenu(row: CrmCustomerAgingRow): ContextMenuItem[] {
    const p = 'crm-receivable-context-menu';
    const accountId = String(row.account_id ?? '');
    const items: ContextMenuItem[] = [
      this.menuItem(`${p}-view-ledger`, 'crm.receivable.action.view_ledger', 'file-text', () => {
        if (!accountId) {
          return;
        }
        void this.state.patch(
          {
            tab: 'ledger',
            account: accountId,
            page: null,
            sort: null,
            direction: null,
            columns: null,
            agingBucket: null,
          },
          false,
        );
      }, { disabled: !accountId, disabledReasonKey: 'crm.common.no_value' }),
    ];
    if (this.canRecord()) {
      items.push(
        this.menuItem(`${p}-record-receipt`, 'crm.receivable.btn.record_receipt', 'dollar-sign', () =>
          this.openReceipt('', accountId),
        { disabled: !accountId, disabledReasonKey: 'crm.common.no_value' }),
      );
    }
    items.push(
      this.menuItem(`${p}-copy`, 'crm.common.copy_code', 'copy', () => copyCrmText(row.account_code), {
        disabled: !row.account_code,
        disabledReasonKey: 'crm.common.no_value',
      }),
    );
    items.push(
      this.menuItem(`${p}-filter-bucket`, 'crm.common.filter_by_bucket', 'filter', () => {
        const bucket = this.bucketForRow(row);
        void this.state.patch({ agingBucket: bucket || null, page: null }, false);
      }, {
        disabled: !this.bucketForRow(row),
        disabledReasonKey: 'crm.common.no_value',
      }),
    );
    items.push(
      this.menuItem(`${p}-sort`, 'crm.common.sort_by_outstanding', 'sliders', () => {
        const direction: 'asc' | 'desc' =
          this.sortField() === 'total_outstanding' && this.sortDirection() === 'asc' ? 'desc' : 'asc';
        void this.state.patch({ sort: 'total_outstanding', direction, page: null }, false);
      }),
    );
    items.push(this.columnsMenuItem());
    return items;
  }

  private ledgerMenu(entry: CrmReceivableLedgerEntry): ContextMenuItem[] {
    const p = 'crm-receivable-context-menu';
    const items: ContextMenuItem[] = [];
    if (entry.receipt_id && this.permissions.has('crm:payment:read')) {
      items.push(
        this.menuItem(`${p}-view-receipt`, 'crm.receipt.drawer.title', 'eye', () =>
          this.openReceipt(String(entry.receipt_id), ''),
        ),
      );
    }
    items.push(
      this.menuItem(`${p}-copy`, 'crm.common.copy_description', 'copy', () => copyCrmText(entry.description), {
        disabled: !entry.description,
        disabledReasonKey: 'crm.common.no_value',
      }),
    );
    items.push(
      this.menuItem(`${p}-filter-entry-type`, 'crm.common.filter_by_type', 'filter', () =>
        void this.state.patch({ entryType: entry.entry_type || null, page: null }, false),
      {
        disabled: !entry.entry_type,
        disabledReasonKey: 'crm.common.no_value',
      }),
    );
    items.push(
      this.menuItem(`${p}-sort`, 'crm.common.sort_by_entry_date', 'sliders', () => {
        const direction: 'asc' | 'desc' =
          this.sortField() === 'entry_date' && this.sortDirection() === 'asc' ? 'desc' : 'asc';
        void this.state.patch({ sort: 'entry_date', direction, page: null }, false);
      }),
    );
    items.push(this.columnsMenuItem());
    return items;
  }

  private bucketForRow(row: CrmCustomerAgingRow): string {
    const amountOf = (value: unknown): number => {
      const parsed = Number(value ?? 0);
      return Number.isFinite(parsed) ? parsed : 0;
    };
    const candidates: Array<{ bucket: AgingBucket; value: number }> = [
      { bucket: AgingBucket.OVER_90, value: amountOf(row.over_90) },
      { bucket: AgingBucket.DAYS_61_90, value: amountOf(row.days_61_90) },
      { bucket: AgingBucket.DAYS_31_60, value: amountOf(row.days_31_60) },
      { bucket: AgingBucket.DAYS_1_30, value: amountOf(row.days_1_30) },
      { bucket: AgingBucket.CURRENT, value: amountOf(row.current) },
    ];
    const positive = candidates.filter((item) => item.value > 0);
    return positive.length ? positive[0].bucket : '';
  }
}
