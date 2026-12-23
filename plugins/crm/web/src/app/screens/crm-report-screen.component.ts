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
import {
  ApiErrorResponse,
  ContextMenuItem,
  I18nService,
  PageHeaderComponent,
  SelectOption,
  SharpButtonComponent,
  TranslatePipe,
} from '@shared';
import { AgingBucket, ReportCode } from '@shared/enums/crm.enum';
import { CrmApiService, CrmQueryValue } from '../core/crm-api.service';
import { CrmDataViewComponent } from '../components/crm-data-view.component';
import { CrmErrorMapper } from '../core/crm-error.mapper';
import { CrmListStateService, CrmStatePatch } from '../core/crm-list-state.service';
import { CrmColumn, CrmFilterDef, CrmFilterValues, CrmTabDef } from '../core/crm-list-config';
import { CrmFilterBinding, CrmListHydrationConfig, CrmWorkingContextService } from '../core/crm-working-context.service';
import { CrmExportResult } from '../core/crm.model';
import { CrmPermissionService } from '../core/crm-permission.service';
import { enumOptions } from '../core/crm-screen-configs';
import {
  formatCrmDateOnly,
  formatCrmNumber,
} from '../core/crm-display.util';
import { copyCrmText, downloadCrmBlob } from '../core/crm-ui.util';

const SAFE_TOKEN = /^[A-Za-z0-9_.:-]{1,64}$/;
const isToken = (value: string): boolean => SAFE_TOKEN.test(value);
const oneOf = (values: readonly string[]) => (value: string): boolean => values.includes(value);
const isIsoDateOnly = (value: string): boolean => /^\d{4}-\d{2}-\d{2}$/.test(value);

const REPORT_CODES = Object.values(ReportCode) as string[];

const REPORT_TABS: CrmTabDef[] = [
  { id: ReportCode.LEAD_FUNNEL, labelKey: 'crm.report.tab.lead_funnel' },
  { id: ReportCode.FORECAST, labelKey: 'crm.report.tab.forecast' },
  { id: ReportCode.WIN_LOSS, labelKey: 'crm.report.tab.win_loss' },
  { id: ReportCode.SALES_PERFORMANCE, labelKey: 'crm.report.tab.sales_performance' },
  { id: ReportCode.RECEIVABLES_AGING, labelKey: 'crm.report.tab.receivables_aging' },
  { id: ReportCode.CSAT, labelKey: 'crm.report.tab.csat' },
  { id: ReportCode.TICKETS_SLA, labelKey: 'crm.report.tab.tickets_sla' },
];

const FILTER_BINDINGS: CrmFilterBinding[] = [
  { urlKey: 'from', contextKey: 'from', validate: isIsoDateOnly },
  { urlKey: 'to', contextKey: 'to', validate: isIsoDateOnly },
  { urlKey: 'branch', contextKey: 'branch_id', validate: isToken },
  { urlKey: 'owner', contextKey: 'owner_employee_id', validate: isToken },
  { urlKey: 'pipelineId', contextKey: 'pipeline_id', validate: isToken },
  { urlKey: 'agingBucket', contextKey: 'aging_bucket', validate: oneOf(Object.values(AgingBucket)) },
];

interface CrmReportRow {
  id: string;
  [key: string]: unknown;
}

interface CrmReportMetric {
  key: string;
  labelKey: string;
  value: string;
}

interface CrmReportView {
  columns: CrmColumn[];
  rows: CrmReportRow[];
  metrics: CrmReportMetric[];
}

const NAMED_COLUMNS: CrmColumn[] = [
  { key: 'group', labelKey: 'crm.report.table.col.group', cellType: 'enum', enumPrefix: 'report_group', width: '9rem' },
  { key: 'name', labelKey: 'crm.report.table.col.name' },
  { key: 'count', labelKey: 'crm.report.table.col.count', cellType: 'number', align: 'right', width: '7rem' },
  { key: 'amount', labelKey: 'crm.report.table.col.amount', cellType: 'number', align: 'right', width: '9rem' },
];

const NAMED_COLUMNS_NO_GROUP: CrmColumn[] = NAMED_COLUMNS.filter((column) => column.key !== 'group');

function asRecord(value: unknown): Record<string, unknown> {
  return value && typeof value === 'object' ? (value as Record<string, unknown>) : {};
}

function asArray(value: unknown): Record<string, unknown>[] {
  if (!Array.isArray(value)) {
    return [];
  }
  return value.map((item) => asRecord(item));
}

function num(value: unknown): number | null {
  if (value === null || value === undefined || value === '') {
    return null;
  }
  const parsed = Number(value);
  return Number.isFinite(parsed) ? parsed : null;
}

function text(value: unknown): string {
  if (value === null || value === undefined) {
    return '';
  }
  return String(value);
}

function slug(value: string): string {
  return value.replace(/[^A-Za-z0-9_-]+/g, '-').replace(/^-+|-+$/g, '') || 'row';
}

function namedRows(
  list: Record<string, unknown>[],
  group: string,
  idPrefix = '',
): CrmReportRow[] {
  return list.map((item, index) => {
    const code = text(item['code']);
    const name = text(item['name']);
    const idRaw = code || name || text(item['id']) || `${index + 1}`;
    const id = idPrefix ? `${idPrefix}-${slug(idRaw)}` : slug(idRaw);
    return {
      id,
      group,
      name: name || code || text(item['id']),
      code,
      count: item['count'] ?? null,
      amount: item['amount'] ?? null,
    };
  });
}

function metricNumber(key: string, labelKey: string, value: unknown): CrmReportMetric {
  return { key, labelKey, value: formatCrmNumber(value) || '—' };
}

function metricRaw(key: string, labelKey: string, value: string): CrmReportMetric {
  return { key, labelKey, value: value || '—' };
}

/**
 * Reports screen (DES-UI §3 #14, §6.2): 7 report tabs, shared filters, KPI
 * metrics, detail tables and export. Tab / filters / pagination are URL state.
 */
@Component({
  selector: 'app-crm-report-screen',
  standalone: true,
  imports: [
    CommonModule,
    CrmDataViewComponent,
    PageHeaderComponent,
    SharpButtonComponent,
    TranslatePipe,
  ],
  providers: [CrmListStateService],
  changeDetection: ChangeDetectionStrategy.OnPush,
  templateUrl: './crm-report-screen.component.html',
  host: { class: 'flex min-h-0 min-w-0 flex-1 flex-col' },
})
export class CrmReportScreenComponent implements OnInit {
  private route = inject(ActivatedRoute);
  private router = inject(Router);
  private destroyRef = inject(DestroyRef);
  private api = inject(CrmApiService);
  private errors = inject(CrmErrorMapper);
  private i18n = inject(I18nService);
  readonly permissions = inject(CrmPermissionService);
  readonly state = inject(CrmListStateService);
  readonly workingContext = inject(CrmWorkingContextService);

  readonly tabs = REPORT_TABS;
  readonly forbidden = signal(false);
  readonly contextReady = signal(false);
  readonly result = signal<Record<string, unknown> | null>(null);
  readonly loading = signal(false);
  readonly errorText = signal('');
  readonly exporting = signal(false);
  readonly downloadingExport = signal(false);
  readonly exportError = signal('');
  readonly exportResult = signal<CrmExportResult | null>(null);
  readonly refreshTick = signal(0);
  readonly memoryApplied = signal<string[]>([]);

  private fallbackUsed = false;
  private lastLoadKey = '';
  private hydrationStarted = false;

  readonly tab = computed<string>(() => {
    const raw = this.state.get('tab');
    return REPORT_CODES.includes(raw) ? raw : ReportCode.LEAD_FUNNEL;
  });
  readonly from = computed(() => this.state.get('from').trim());
  readonly to = computed(() => this.state.get('to').trim());
  readonly branch = computed(() => this.state.get('branch').trim());
  readonly owner = computed(() => this.state.get('owner').trim());
  readonly pipelineId = computed(() => this.state.get('pipelineId').trim());
  readonly agingBucket = computed(() => this.state.get('agingBucket').trim());
  readonly filtersOpen = computed(() => this.state.get('filters') === '1');

  readonly page = computed(() => {
    const value = this.state.getNumber('page', 0);
    return Number.isInteger(value) && value >= 0 ? value : 0;
  });
  readonly size = computed(() => {
    const value = this.state.getNumber('size', 100);
    return [20, 50, 100, 200].includes(value) ? value : 100;
  });

  readonly activeFilters = computed<CrmFilterDef[]>(() => {
    const filters: CrmFilterDef[] = [
      { key: 'from', type: 'date', labelKey: 'crm.report.filter.from', controlId: 'crm-report-filter-from' },
      { key: 'to', type: 'date', labelKey: 'crm.report.filter.to', controlId: 'crm-report-filter-to' },
      { key: 'branch', type: 'select', labelKey: 'crm.report.filter.branch', controlId: 'crm-report-filter-branch' },
      { key: 'owner', type: 'select', labelKey: 'crm.report.filter.owner', controlId: 'crm-report-filter-owner' },
      { key: 'pipelineId', type: 'select', labelKey: 'crm.report.filter.pipeline', controlId: 'crm-report-filter-pipeline' },
    ];
    if (this.tab() === ReportCode.RECEIVABLES_AGING) {
      filters.push({
        key: 'agingBucket',
        type: 'select',
        labelKey: 'crm.report.filter.aging_bucket',
        options: enumOptions(Object.values(AgingBucket), 'aging_bucket'),
        controlId: 'crm-report-filter-aging-bucket',
      });
    }
    return filters;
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
      owner: [
        all,
        ...this.workingContext.employees().map((employee) => ({
          value: employee.id,
          label: employee.code && employee.name ? `${employee.name} - ${employee.code}` : employee.name || employee.code,
        })),
      ],
      pipelineId: [
        all,
        ...this.workingContext.pipelines().map((pipeline) => ({
          value: pipeline.id,
          label: pipeline.code && pipeline.name ? `${pipeline.code} - ${pipeline.name}` : pipeline.name || pipeline.code || '',
        })),
      ],
    };
  });

  readonly view = computed<CrmReportView>(() => this.buildView(this.tab(), this.result() ?? {}));

  readonly columnDefaults = computed(() => this.view().columns.map((column) => column.key));
  readonly columnPrefs = computed(() => this.state.readColumns(this.columnDefaults()));
  readonly columnOrder = computed(() => this.columnPrefs().order);
  readonly hiddenColumns = computed(() => this.columnPrefs().hidden);

  readonly totalItems = computed(() => this.view().rows.length);
  readonly totalPages = computed(() => {
    const size = this.size();
    return size > 0 ? Math.ceil(this.totalItems() / size) : 0;
  });
  readonly effectivePage = computed(() => {
    const max = Math.max(0, this.totalPages() - 1);
    return Math.min(this.page(), max);
  });
  readonly visibleRows = computed(() => {
    const size = this.size();
    const start = this.effectivePage() * size;
    return this.view().rows.slice(start, start + size);
  });

  readonly tableId = computed(() => `crm-report-table-${this.tab()}`);
  readonly metrics = computed(() => this.view().metrics);
  readonly canExport = computed(() => this.permissions.has('crm:report:export'));

  readonly rowKeyFn = (row: any): string => String(row?.id ?? '');

  readonly contextMenuResolver = computed(
    () => (row: any, _index: number): ContextMenuItem[] => this.buildRowMenu(row),
  );

  readonly listLoadKey = computed(() =>
    [
      this.tab(),
      this.from(),
      this.to(),
      this.branch(),
      this.owner(),
      this.pipelineId(),
      this.agingBucket(),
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
    this.state.bind('reports', {
      onPatch: (patch) => {
        this.workingContext.applyUrlPatch(patch, this.currentHydrationConfig());
      },
    });
    this.workingContext.refreshContext();
    this.workingContext.ensureOptions();

    if (!this.permissions.canReadScreen('reports')) {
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
      screenKey: 'reports',
      urlParams: this.readQuery(),
      filterBindings: FILTER_BINDINGS,
      useContextBranch: true,
      useContextPipeline: true,
      sortAllowlist: [],
      columnKeys: this.columnDefaults(),
      allowView: false,
      tabValues: REPORT_CODES,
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
    this.loading.set(true);
    this.errorText.set('');
    const query: Record<string, CrmQueryValue> = {};
    if (this.from()) query['date_from'] = this.from();
    if (this.to()) query['date_to'] = this.to();
    if (this.branch()) query['branch_id'] = this.branch();
    if (this.owner()) query['owner_employee_id'] = this.owner();
    if (this.pipelineId()) query['pipeline_id'] = this.pipelineId();
    if (this.tab() === ReportCode.RECEIVABLES_AGING) {
      if (this.agingBucket()) query['aging_bucket'] = this.agingBucket();
      if (this.to()) query['as_of'] = this.to();
    }
    this.api.report(this.tab(), query).subscribe({
      next: (response) => {
        this.result.set((response?.data ?? {}) as Record<string, unknown>);
        this.loading.set(false);
      },
      error: (error: ApiErrorResponse) => this.handleLoadError(error),
    });
  }

  private handleLoadError(error: ApiErrorResponse): void {
    const mapped = this.errors.map(error);
    if (mapped.code === 'CRM_DATA_SCOPE_DENIED' && this.memoryApplied().length > 0 && !this.fallbackUsed) {
      this.fallbackUsed = true;
      this.handleMemoryFallback();
      return;
    }
    this.loading.set(false);
    this.result.set(null);
    this.errorText.set(mapped.message);
  }

  private handleMemoryFallback(): void {
    this.workingContext.clearMemoryForFallback();
    this.memoryApplied.set([]);
    const patch: CrmStatePatch = {
      branch: null,
      owner: null,
      pipelineId: null,
      agingBucket: null,
      page: null,
      size: null,
      columns: null,
    };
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
    void this.state.patch({ [event.key]: event.value || null, page: null }, false);
  }

  onClearFilters(): void {
    void this.state.patch(
      {
        from: null,
        to: null,
        branch: null,
        owner: null,
        pipelineId: null,
        agingBucket: null,
        page: null,
      },
      false,
    );
  }

  onTabChange(tabId: string): void {
    if (!REPORT_CODES.includes(tabId) || tabId === this.tab()) {
      return;
    }
    void this.state.patch(
      {
        tab: tabId,
        page: null,
        columns: null,
        agingBucket: tabId === ReportCode.RECEIVABLES_AGING ? this.agingBucket() || null : null,
      },
      false,
    );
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

  onSortChange(_event: { field: string; direction: 'asc' | 'desc' }): void {
    /* Reports tables are server-ordered; sorting is not offered. */
  }

  onRetry(): void {
    this.loadData();
  }

  onErrorReset(): void {
    this.workingContext.clearMemoryForFallback();
    this.memoryApplied.set([]);
    this.onClearFilters();
  }

  onRefreshClick(): void {
    this.refreshTick.update((value) => value + 1);
  }

  /* ------------------------------- export -------------------------------- */

  exportReport(): void {
    if (this.exporting() || !this.canExport()) {
      return;
    }
    this.exporting.set(true);
    this.exportError.set('');
    this.exportResult.set(null);
    this.api
      .exportReport({
        report_code: this.tab(),
        date_from: this.from() || null,
        date_to: this.to() || null,
        branch_id: this.branch() || null,
        owner_employee_id: this.owner() || null,
        pipeline_id: this.pipelineId() || null,
        as_of: this.tab() === ReportCode.RECEIVABLES_AGING ? this.to() || null : null,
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

  downloadReportExport(): void {
    const result = this.exportResult();
    if (this.downloadingExport() || !result?.download_url) {
      return;
    }
    this.downloadingExport.set(true);
    this.exportError.set('');
    this.api.downloadExport(result.download_url).subscribe({
      next: (blob) => {
        this.downloadingExport.set(false);
        downloadCrmBlob(
          blob,
          `crm-report-${this.tab()}.${(result.format || 'csv').toLowerCase()}`,
        );
      },
      error: (error: ApiErrorResponse) => {
        this.downloadingExport.set(false);
        this.exportError.set(this.errors.map(error).message);
      },
    });
  }

  goFirstAllowed(): void {
    const target = this.permissions.firstAllowedScreen();
    void this.router.navigateByUrl(`/${target}`).catch(() => undefined);
  }

  /* ----------------------------- adapters -------------------------------- */

  private buildView(code: string, data: Record<string, unknown>): CrmReportView {
    const t = (key: string): string => this.i18n.t(key);
    switch (code) {
      case ReportCode.LEAD_FUNNEL: {
        let rows = namedRows(asArray(data['by_status']), 'STATUS').map((row) => ({
          ...row,
          status: String(row['code'] ?? row['name'] ?? '').toUpperCase(),
        }));
        if (rows.length === 0) {
          const statuses: Array<[string, string]> = [
            ['NEW', 'new'],
            ['CONTACTED', 'contacted'],
            ['QUALIFIED', 'qualified'],
            ['UNQUALIFIED', 'unqualified'],
            ['CONVERTED', 'converted'],
            ['RECLAIMED', 'reclaimed'],
          ];
          rows = statuses
            .filter(([, key]) => data[key] !== undefined)
            .map(([status, key]) => ({
              id: status.toLowerCase(),
              group: 'STATUS',
              status,
              name: status,
              code: status,
              count: data[key],
              amount: null,
            }));
        }
        return {
          columns: [
            { key: 'status', labelKey: 'crm.report.table.col.status', cellType: 'badge', enumPrefix: 'lead_status', width: '12rem' },
            { key: 'count', labelKey: 'crm.report.table.col.count', cellType: 'number', align: 'right', width: '7rem' },
            { key: 'amount', labelKey: 'crm.report.table.col.amount', cellType: 'number', align: 'right', width: '9rem' },
          ],
          rows,
          metrics: [
            metricNumber('total_leads', 'crm.report.metric.total_leads', data['total_leads']),
            metricRaw('conversion_rate', 'crm.report.metric.conversion_rate', formatCrmNumber(data['conversion_rate'])),
          ],
        };
      }
      case ReportCode.FORECAST: {
        const rows = [
          ...namedRows(asArray(data['by_stage']), 'STAGE', 'stage'),
          ...namedRows(asArray(data['by_owner']), 'OWNER', 'owner'),
          ...namedRows(asArray(data['by_branch']), 'BRANCH', 'branch'),
        ];
        return {
          columns: NAMED_COLUMNS,
          rows,
          metrics: [
            metricNumber('total_expected', 'crm.report.metric.total_expected', data['total_expected']),
            metricNumber('total_weighted', 'crm.report.metric.total_weighted', data['total_weighted']),
            metricNumber('open_count', 'crm.report.metric.open_count', data['open_count']),
          ],
        };
      }
      case ReportCode.WIN_LOSS: {
        const rows = namedRows(asArray(data['by_reason']), 'REASON').map((row) => ({
          ...row,
          reason: row['name'] || row['code'] || '—',
        }));
        return {
          columns: [
            { key: 'reason', labelKey: 'crm.report.table.col.reason' },
            { key: 'count', labelKey: 'crm.report.table.col.count', cellType: 'number', align: 'right', width: '7rem' },
            { key: 'amount', labelKey: 'crm.report.table.col.amount', cellType: 'number', align: 'right', width: '9rem' },
          ],
          rows,
          metrics: [
            metricNumber('won_count', 'crm.report.metric.won_count', data['won_count']),
            metricNumber('lost_count', 'crm.report.metric.lost_count', data['lost_count']),
            metricRaw('win_rate', 'crm.report.metric.win_rate', formatCrmNumber(data['win_rate'])),
            metricNumber('total_deal_value', 'crm.report.metric.total_deal_value', data['total_deal_value']),
          ],
        };
      }
      case ReportCode.SALES_PERFORMANCE: {
        const rows = [
          ...namedRows(asArray(data['by_employee']), 'EMPLOYEE', 'employee'),
          ...namedRows(asArray(data['by_branch']), 'BRANCH', 'branch'),
        ];
        return {
          columns: NAMED_COLUMNS,
          rows,
          metrics: [
            metricNumber('total_orders', 'crm.report.metric.total_orders', data['total_orders']),
            metricNumber('total_delivered_amount', 'crm.report.metric.total_delivered_amount', data['total_delivered_amount']),
            metricNumber('total_revenue', 'crm.report.metric.total_revenue', data['total_revenue']),
          ],
        };
      }
      case ReportCode.RECEIVABLES_AGING: {
        const rows = asArray(data['buckets']).map((item) => {
          const bucket = String(item['bucket'] ?? '').toUpperCase();
          return {
            id: slug(bucket || 'bucket'),
            bucket,
            amount: item['amount'] ?? null,
            count: item['count'] ?? null,
          };
        });
        return {
          columns: [
            { key: 'bucket', labelKey: 'crm.report.table.col.bucket', cellType: 'badge', enumPrefix: 'aging_bucket', width: '12rem' },
            { key: 'amount', labelKey: 'crm.report.table.col.amount', cellType: 'number', align: 'right', width: '9rem' },
            { key: 'count', labelKey: 'crm.report.table.col.count', cellType: 'number', align: 'right', width: '7rem' },
          ],
          rows,
          metrics: [
            metricRaw('as_of', 'crm.report.metric.as_of', formatCrmDateOnly(data['as_of'])),
            metricNumber('total_outstanding', 'crm.report.metric.total_outstanding', data['total_outstanding']),
            metricNumber('total_overdue', 'crm.report.metric.total_overdue', data['total_overdue']),
            metricNumber('total_customers', 'crm.report.metric.total_customers', data['total_customers']),
          ],
        };
      }
      case ReportCode.CSAT: {
        const rows = [
          ...namedRows(asArray(data['distribution']), 'DISTRIBUTION', 'distribution'),
          ...namedRows(asArray(data['by_employee']), 'EMPLOYEE', 'employee'),
          ...namedRows(asArray(data['by_branch']), 'BRANCH', 'branch'),
        ];
        const enabled = data['csat_enabled'];
        return {
          columns: NAMED_COLUMNS,
          rows,
          metrics: [
            metricRaw(
              'csat_enabled',
              'crm.report.metric.csat_enabled',
              enabled === null || enabled === undefined ? '' : t(enabled === true || enabled === 'true' ? 'COMMON_YES' : 'COMMON_NO'),
            ),
            metricNumber('responses_count', 'crm.report.metric.responses_count', data['responses_count']),
            metricNumber('responded_count', 'crm.report.metric.responded_count', data['responded_count']),
            metricRaw('average_score', 'crm.report.metric.average_score', formatCrmNumber(data['average_score'])),
            metricRaw('response_rate', 'crm.report.metric.response_rate', formatCrmNumber(data['response_rate'])),
          ],
        };
      }
      case ReportCode.TICKETS_SLA: {
        const rows = namedRows(asArray(data['by_priority']), 'PRIORITY').map((row) => ({
          ...row,
          priority: String(row['code'] ?? row['name'] ?? '').toUpperCase(),
        }));
        return {
          columns: [
            { key: 'priority', labelKey: 'crm.report.table.col.priority', cellType: 'badge', enumPrefix: 'ticket_priority', width: '9rem' },
            { key: 'count', labelKey: 'crm.report.table.col.count', cellType: 'number', align: 'right', width: '7rem' },
            { key: 'amount', labelKey: 'crm.report.table.col.amount', cellType: 'number', align: 'right', width: '9rem' },
          ],
          rows,
          metrics: [
            metricNumber('total_tickets', 'crm.report.metric.total_tickets', data['total_tickets']),
            metricNumber('first_response_breached', 'crm.report.metric.first_response_breached', data['first_response_breached']),
            metricNumber('resolution_breached', 'crm.report.metric.resolution_breached', data['resolution_breached']),
            metricNumber('avg_first_response_seconds', 'crm.report.metric.avg_first_response_seconds', data['avg_first_response_seconds']),
            metricNumber('avg_resolution_seconds', 'crm.report.metric.avg_resolution_seconds', data['avg_resolution_seconds']),
            metricNumber('total_paused_seconds', 'crm.report.metric.total_paused_seconds', data['total_paused_seconds']),
          ],
        };
      }
      default:
        return { columns: NAMED_COLUMNS_NO_GROUP, rows: [], metrics: [] };
    }
  }

  private buildRowMenu(row: any): ContextMenuItem[] {
    const p = 'crm-report-context-menu';
    const name = String(row?.name ?? row?.reason ?? row?.bucket ?? row?.status ?? row?.priority ?? '');
    return [
      {
        id: `${p}-copy`,
        labelKey: 'COMMON_COPY',
        icon: 'copy',
        action: () => copyCrmText(name),
        disabled: !name,
        disabledReasonKey: 'crm.common.no_value',
      },
      {
        id: `${p}-columns`,
        labelKey: 'COMMON_COLUMNS',
        icon: 'columns',
        action: () => {
          const button = document.getElementById('crm-report-columns-btn');
          if (button instanceof HTMLElement) {
            button.click();
          }
        },
      },
    ];
  }
}
