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
  IconComponent,
  PageHeaderComponent,
  SelectOption,
  SharpButtonComponent,
  SkeletonComponent,
  TranslatePipe,
} from '@shared';
import { CrmApiService, CrmQueryValue } from '../core/crm-api.service';
import { CrmDataViewComponent } from '../components/crm-data-view.component';
import { CrmLeadDrawerComponent } from '../components/crm-lead-drawer.component';
import { CrmLeadConvertDrawerComponent } from '../components/crm-lead-convert-drawer.component';
import { CrmCustomerDrawerComponent } from '../components/crm-customer-drawer.component';
import { CrmOpportunityDrawerComponent } from '../components/crm-opportunity-drawer.component';
import { CrmQuotationDrawerComponent } from '../components/crm-quotation-drawer.component';
import { CrmActivityDrawerComponent } from '../components/crm-activity-drawer.component';
import { CrmDrawerSaved } from '../core/crm-drawer.model';
import { CrmErrorMapper } from '../core/crm-error.mapper';
import { CrmListStateService, CrmStatePatch } from '../core/crm-list-state.service';
import { CrmFilterDef, CrmFilterValues } from '../core/crm-list-config';
import {
  CRM_SCREEN_CONFIGS,
  CRM_TASK_COLUMNS,
  CRM_TASK_DEFAULT_SORT,
  CRM_TASK_FILTERS,
  CRM_TASK_FILTER_BINDINGS,
  CRM_TASK_SORT,
  CrmListScreenKey,
  CrmScreenConfig,
} from '../core/crm-screen-configs';
import {
  CrmAccount,
  CrmActivity,
  CrmLead,
  CrmOpportunity,
  CrmOpportunityBoard,
  CrmQuotation,
  CrmTask,
} from '../core/crm.model';
import { CrmPermissionService } from '../core/crm-permission.service';
import {
  CrmWorkingContextService,
  CrmListHydrationConfig,
} from '../core/crm-working-context.service';
import {
  formatCrmDateOnly,
  formatCrmNumber,
} from '../core/crm-display.util';
import {
  copyCrmText,
  crmIdempotencyKey,
} from '../core/crm-ui.util';

interface CrmBoardColumn {
  id: string;
  name: string;
  items: CrmOpportunity[];
  totalItems: number;
  hasMore: boolean;
}

/**
 * Config-driven list screen for Leads, Customers, Opportunities (table +
 * Kanban), Quotations and Activities/Tasks. URL state is coordinated through
 * `CrmListStateService`; working context is URL-first via
 * `CrmWorkingContextService`; drawers are opened/closed by `?drawer=...`.
 */
@Component({
  selector: 'app-crm-list-screen',
  standalone: true,
  imports: [
    CommonModule,
    CrmDataViewComponent,
    CrmLeadDrawerComponent,
    CrmLeadConvertDrawerComponent,
    CrmCustomerDrawerComponent,
    CrmOpportunityDrawerComponent,
    CrmQuotationDrawerComponent,
    CrmActivityDrawerComponent,
    PageHeaderComponent,
    SharpButtonComponent,
    SkeletonComponent,
    IconComponent,
    TranslatePipe,
  ],
  providers: [CrmListStateService],
  changeDetection: ChangeDetectionStrategy.OnPush,
  templateUrl: './crm-list-screen.component.html',
  host: { class: 'flex min-h-0 min-w-0 flex-1 flex-col' },
})
export class CrmListScreenComponent implements OnInit {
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

  readonly screenKey = signal<CrmListScreenKey>('leads');
  readonly forbidden = signal(false);
  readonly contextReady = signal(false);

  readonly rows = signal<unknown[]>([]);
  readonly loading = signal(false);
  readonly errorText = signal('');
  readonly totalItems = signal(0);
  readonly totalPages = signal(0);
  readonly refreshTick = signal(0);

  readonly board = signal<CrmOpportunityBoard | null>(null);
  readonly boardLoading = signal(false);
  readonly boardError = signal('');
  readonly draggingId = signal('');

  readonly memoryApplied = signal<string[]>([]);
  private fallbackUsed = false;
  private lastLoadKey = '';
  private hydrationStarted = false;
  private filterTimer?: ReturnType<typeof setTimeout>;

  readonly toastKey = signal('');
  readonly toastParams = signal<Record<string, unknown>>({});
  readonly toastContinueDrawer = signal<string | null>(null);

  readonly config = computed<CrmScreenConfig>(() => CRM_SCREEN_CONFIGS[this.screenKey()]);
  readonly tab = computed<'activities' | 'tasks'>(() =>
    this.screenKey() === 'activities' && this.state.get('tab') === 'tasks' ? 'tasks' : 'activities',
  );
  readonly isTasksTab = computed(() => this.screenKey() === 'activities' && this.tab() === 'tasks');
  readonly headerPrefix = computed(() => this.config().headerPrefix);
  readonly entityPrefix = computed(() =>
    this.isTasksTab() ? 'crm-task' : this.config().entityPrefix,
  );
  readonly rootId = computed(() => this.config().rootId);
  readonly titleKey = computed(() => this.config().titleKey);
  readonly infoTooltipKey = computed(() => this.config().infoTooltipKey);
  readonly createLabelKey = computed(() =>
    this.isTasksTab() ? 'crm.task.header.btn_create' : this.config().createLabelKey,
  );
  readonly createPermission = computed(() =>
    this.isTasksTab() ? 'crm:task:manage' : this.config().createPermission,
  );
  readonly emptyKey = computed(() =>
    this.isTasksTab() ? 'crm.task.list.empty' : this.config().emptyKey,
  );
  readonly primaryActionLabelKey = computed(() => this.config().primaryActionLabelKey);
  readonly canCreate = computed(() => this.permissions.has(this.createPermission()));

  readonly activeColumns = computed(() =>
    this.isTasksTab() ? CRM_TASK_COLUMNS : this.config().columns,
  );
  readonly visibleColumnDefs = computed(() =>
    this.activeColumns().filter(
      (column) => !column.requiresPermission || this.permissions.has(column.requiresPermission),
    ),
  );
  readonly columnDefaults = computed(() => this.visibleColumnDefs().map((column) => column.key));
  readonly columnPrefs = computed(() => this.state.readColumns(this.columnDefaults()));
  readonly columnOrder = computed(() => this.columnPrefs().order);
  readonly hiddenColumns = computed(() => this.columnPrefs().hidden);

  readonly activeFilters = computed<CrmFilterDef[]>(() => {
    const base = this.isTasksTab() ? CRM_TASK_FILTERS : this.config().filters;
    return base.map((filter) =>
      filter.key === 'account' && filter.type === 'entity'
        ? { ...filter, loadOptions: this.searchAccounts }
        : filter,
    );
  });
  readonly activeFilterBindings = computed(() =>
    this.isTasksTab() ? CRM_TASK_FILTER_BINDINGS : this.config().filterBindings,
  );
  readonly activeSortAllowlist = computed(() =>
    this.isTasksTab() ? CRM_TASK_SORT : this.config().sortAllowlist,
  );
  readonly activeDefaultSort = computed(() =>
    this.isTasksTab() ? CRM_TASK_DEFAULT_SORT : this.config().defaultSort,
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
    return raw && this.activeSortAllowlist().includes(raw) ? raw : this.activeDefaultSort().field;
  });
  readonly sortDirection = computed<'asc' | 'desc'>(() => {
    const raw = this.state.get('direction');
    return raw === 'asc' || raw === 'desc' ? raw : this.activeDefaultSort().direction;
  });
  readonly q = computed(() => (this.state.get('q') ?? '').trim().slice(0, 200));
  readonly filtersOpen = computed(() => this.state.get('filters') === '1');
  readonly viewMode = computed<'table' | 'kanban'>(() =>
    this.screenKey() === 'opportunities' && this.state.get('view') === 'kanban' ? 'kanban' : 'table',
  );
  readonly drawer = computed(() => this.state.get('drawer') ?? '');
  readonly drawerId = computed(() => this.state.get('id') ?? '');
  readonly drawerStep = computed(() => this.state.get('step') ?? '');
  readonly drawerTab = computed(() => this.state.get('tab') ?? '');
  readonly targetStageId = computed(() => this.state.get('targetStage') ?? '');
  readonly initialAccountId = computed(() => this.state.get('account_id') ?? '');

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
    const pipelines = this.workingContext.pipelines();
    const pipelineOptions: SelectOption[] = [
      all,
      ...pipelines.map((pipeline) => ({
        value: pipeline.id,
        label: pipeline.code && pipeline.name ? `${pipeline.code} - ${pipeline.name}` : pipeline.name || pipeline.code || '',
      })),
    ];
    const selectedPipeline = this.state.get('pipelineId');
    const stageSource = selectedPipeline
      ? pipelines.filter((pipeline) => pipeline.id === selectedPipeline)
      : pipelines;
    const seenStages = new Set<string>();
    const stageOptions: SelectOption[] = [all];
    for (const pipeline of stageSource) {
      for (const stage of pipeline.stages ?? []) {
        if (seenStages.has(stage.id)) {
          continue;
        }
        seenStages.add(stage.id);
        stageOptions.push({
          value: stage.id,
          label: stage.stage_name ?? stage.name ?? stage.code ?? '',
        });
      }
    }
    return {
      owner: employeeOptions,
      assignee: employeeOptions,
      branch: branchOptions,
      pipelineId: pipelineOptions,
      stage: stageOptions,
    };
  });

  readonly defaultBranchId = computed(() => {
    const context = this.workingContext.context();
    return this.workingContext.effectiveDefaults().branch_id || context.branch_id || '';
  });
  readonly defaultPipelineId = computed(() => {
    const context = this.workingContext.context();
    return this.workingContext.effectiveDefaults().pipeline_id || context.pipeline_id || '';
  });
  readonly defaultPriceListId = computed(() => {
    this.workingContext.context();
    return this.workingContext.effectiveDefaults().price_list_id || '';
  });

  readonly canManageLeadDrawer = computed(() =>
    this.permissions.has('crm:lead:manage')
    || (this.drawerStep() === 'assign' && this.permissions.has('crm:lead:assign')),
  );

  readonly toastMessage = computed(() => {
    const key = this.toastKey();
    return key ? this.i18n.t(key, this.toastParams()) : '';
  });
  readonly showToastContinue = computed(() => Boolean(this.toastContinueDrawer()));

  readonly activityRecord = computed<CrmActivity | null>(() => {
    const id = this.drawerId();
    if (!id) {
      return null;
    }
    const found = this.rows().find((row) => String((row as { id?: string })?.id ?? '') === id);
    return (found as CrmActivity | undefined) ?? null;
  });
  readonly taskRecord = computed<CrmTask | null>(() => {
    const id = this.drawerId();
    if (!id) {
      return null;
    }
    const found = this.rows().find((row) => String((row as { id?: string })?.id ?? '') === id);
    return (found as CrmTask | undefined) ?? null;
  });

  readonly listLoadKey = computed(() => {
    const filterPart = this.activeFilters()
      .map((filter) => `${filter.key}=${this.state.get(filter.key)}`)
      .join('&');
    return [
      this.screenKey(),
      this.tab(),
      this.viewMode(),
      this.page(),
      this.size(),
      this.sortField(),
      this.sortDirection(),
      this.q(),
      filterPart,
      this.screenKey() === 'opportunities' ? this.state.get('pipelineId') : '',
      this.refreshTick(),
    ].join('|');
  });

  readonly boardStages = computed<CrmBoardColumn[]>(() => {
    const data = this.board();
    if (!data) {
      return [];
    }
    let columns: CrmBoardColumn[] = [];
    const rawStages = data.stages ?? [];
    if (rawStages.length) {
      columns = rawStages
        .map((stage) => {
          const id = stage.stage_id ?? stage.id ?? '';
          const items = stage.items ?? stage.opportunities ?? [];
          return {
            id,
            name: stage.stage_name ?? stage.name ?? stage.stage_code ?? stage.code ?? '',
            items,
            totalItems: Number(stage.total_items ?? items.length),
            hasMore: stage.has_more === true,
          };
        })
        .filter((column) => Boolean(column.id));
    } else if (Array.isArray(data.items) && data.items.length) {
      const pipeline = this.workingContext.findPipeline(this.state.get('pipelineId'));
      const stageDefs = pipeline?.stages ?? [];
      const groups = new Map<string, CrmOpportunity[]>();
      for (const opportunity of data.items) {
        const key = opportunity.stage_id ?? '';
        if (!key) {
          continue;
        }
        const list = groups.get(key) ?? [];
        list.push(opportunity);
        groups.set(key, list);
      }
      columns = stageDefs.map((stage) => {
        const items = groups.get(stage.id) ?? [];
        return {
          id: stage.id,
          name: stage.stage_name ?? stage.name ?? stage.code ?? '',
          items,
          totalItems: items.length,
          hasMore: false,
        };
      });
    }
    const stageFilter = this.state.get('stage');
    return stageFilter ? columns.filter((column) => column.id === stageFilter) : columns;
  });

  readonly contextMenuResolver = computed(
    () => (row: any, index: number): ContextMenuItem[] => this.buildContextMenu(row, index),
  );

  readonly rowKeyFn = (row: any): string => String(row?.id ?? '');

  constructor() {
    effect(() => {
      if (!this.contextReady()) {
        return;
      }
      const key = this.listLoadKey();
      if (this.screenKey() === 'opportunities' && this.viewMode() === 'kanban') {
        if (!this.workingContext.optionsReady()) {
          return;
        }
      }
      if (key === this.lastLoadKey) {
        return;
      }
      this.loadData();
    });
  }

  ngOnInit(): void {
    const fromData = String(this.route.snapshot.data?.['screenKey'] ?? '').trim();
    const fromPath = String(this.route.snapshot.routeConfig?.path ?? '').trim();
    const candidate = (fromData || fromPath) as CrmListScreenKey;
    const screenKey: CrmListScreenKey = candidate in CRM_SCREEN_CONFIGS ? candidate : 'leads';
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
      filterBindings: this.activeFilterBindings(),
      useContextBranch: config.useContextBranch,
      useContextPipeline: config.useContextPipeline,
      sortAllowlist: this.activeSortAllowlist(),
      columnKeys: this.columnDefaults(),
      allowView: config.allowView,
      tabValues: config.screenKey === 'activities' ? config.tabValues : [],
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
    if (this.screenKey() === 'opportunities' && this.viewMode() === 'kanban') {
      this.loadBoard();
      return;
    }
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
      case 'leads':
        if (value('status')) query['status'] = value('status');
        if (value('owner')) query['owner_employee_id'] = value('owner');
        if (value('branch')) query['branch_id'] = value('branch');
        if (value('referrer_type')) query['referrer_type'] = value('referrer_type');
        request = this.api.listLeads(query);
        break;
      case 'customers':
        if (value('customer_type')) query['customer_type'] = value('customer_type');
        if (value('status')) query['status'] = value('status');
        if (value('owner')) query['owner_employee_id'] = value('owner');
        if (value('branch')) query['branch_id'] = value('branch');
        if (value('referrer_type')) query['referrer_type'] = value('referrer_type');
        request = this.api.listAccounts(query);
        break;
      case 'opportunities':
        if (value('pipelineId')) query['pipeline_id'] = value('pipelineId');
        if (value('stage')) query['stage_id'] = value('stage');
        if (value('status')) query['status'] = value('status');
        if (value('owner')) query['owner_employee_id'] = value('owner');
        if (value('branch')) query['branch_id'] = value('branch');
        request = this.api.listOpportunities(query);
        break;
      case 'quotations':
        if (value('status')) query['status'] = value('status');
        if (value('account')) query['account_id'] = value('account');
        if (value('owner')) query['owner_employee_id'] = value('owner');
        if (value('branch')) query['branch_id'] = value('branch');
        request = this.api.listQuotations(query);
        break;
      case 'activities':
        if (this.isTasksTab()) {
          if (value('status')) query['status'] = value('status');
          if (value('priority')) query['priority'] = value('priority');
          if (value('assignee')) query['assignee_employee_id'] = value('assignee');
          if (value('from')) query['date_from'] = value('from');
          if (value('to')) query['date_to'] = value('to');
          request = this.api.listTasks(query);
        } else {
          if (value('activityType')) query['activity_type'] = value('activityType');
          if (value('entityType')) query['entity_type'] = value('entityType');
          if (value('assignee')) query['owner_employee_id'] = value('assignee');
          if (value('from')) query['date_from'] = value('from');
          if (value('to')) query['date_to'] = value('to');
          request = this.api.listActivities(query);
        }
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
    for (const key of ['branch', 'pipelineId', 'page', 'size', 'sort', 'direction', 'columns', 'view']) {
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

  private resolveBoardPipelineId(): string {
    const fromUrl = this.state.get('pipelineId').trim();
    if (fromUrl) {
      return fromUrl;
    }
    const fromContext = (this.workingContext.context().pipeline_id ?? '').trim();
    if (fromContext) {
      return fromContext;
    }
    const pipelines = this.workingContext.pipelines();
    const fallback = pipelines.find((pipeline) => pipeline.is_default) ?? pipelines[0];
    return fallback?.id ?? '';
  }

  private loadBoard(): void {
    const pipelineId = this.resolveBoardPipelineId();
    if (!pipelineId) {
      const pipelines = this.workingContext.pipelines();
      const fallback = pipelines.find((pipeline) => pipeline.is_default) ?? pipelines[0];
      if (fallback) {
        void this.state.patch({ pipelineId: fallback.id }, true);
        return;
      }
      this.boardLoading.set(false);
      this.boardError.set('');
      this.board.set(null);
      return;
    }
    this.boardLoading.set(true);
    this.boardError.set('');
    const query: Record<string, CrmQueryValue> = {
      pipeline_id: pipelineId,
      size: this.size(),
    };
    if (this.state.get('owner')) {
      query['owner_employee_id'] = this.state.get('owner');
    }
    if (this.state.get('branch')) {
      query['branch_id'] = this.state.get('branch');
    }
    if (this.q()) {
      query['q'] = this.q();
    }
    this.api.opportunityBoard(query).subscribe({
      next: (response) => {
        this.board.set(response?.data ?? null);
        this.boardLoading.set(false);
      },
      error: (error: ApiErrorResponse) => {
        const mapped = this.errors.map(error);
        if (mapped.code === 'CRM_DATA_SCOPE_DENIED' && this.memoryApplied().length > 0 && !this.fallbackUsed) {
          this.fallbackUsed = true;
          this.boardLoading.set(false);
          this.handleMemoryFallback();
          return;
        }
        this.board.set(null);
        this.boardLoading.set(false);
        this.boardError.set(mapped.message);
      },
    });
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
    if (key === 'pipelineId') {
      patch['stage'] = null;
    }
    void this.state.patch(patch, false);
  }

  onClearFilters(): void {
    const patch: CrmStatePatch = { page: null };
    for (const filter of this.activeFilters()) {
      patch[filter.key] = null;
    }
    patch['branch'] = null;
    patch['pipelineId'] = null;
    patch['stage'] = null;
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

  onTabChange(tabId: string): void {
    if (tabId !== 'activities' && tabId !== 'tasks') {
      return;
    }
    void this.state.patch(
      {
        tab: tabId,
        page: null,
        drawer: null,
        id: null,
        step: null,
        targetStage: null,
        activityType: null,
        entityType: null,
        status: null,
        priority: null,
      },
      false,
    );
  }

  setViewMode(mode: 'table' | 'kanban'): void {
    if (this.viewMode() === mode) {
      return;
    }
    void this.state.patch({ view: mode, page: null, drawer: null, id: null, step: null, targetStage: null }, false);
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
      pipelineId: null,
      stage: null,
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
    switch (this.screenKey()) {
      case 'leads':
        this.openDrawer('lead', '');
        break;
      case 'customers':
        this.openDrawer('account', '');
        break;
      case 'opportunities':
        this.openDrawer('opportunity', '');
        break;
      case 'quotations':
        this.openDrawer('quotation', '', { tab: 'lines' });
        break;
      case 'activities':
        this.openDrawer(this.isTasksTab() ? 'task' : 'activity', '');
        break;
    }
  }

  onRowClick(row: any): void {
    this.openRow(row);
  }

  onRowPrimary(row: any): void {
    this.openRow(row);
  }

  private openRow(row: any): void {
    const id = String(row?.id ?? '');
    if (!id) {
      return;
    }
    switch (this.screenKey()) {
      case 'leads':
        this.openDrawer('lead', id);
        break;
      case 'customers':
        this.navigateCustomer(id);
        break;
      case 'opportunities':
        this.openDrawer('opportunity', id);
        break;
      case 'quotations':
        this.openDrawer('quotation', id, { tab: 'lines' });
        break;
      case 'activities':
        this.openDrawer(this.isTasksTab() ? 'task' : 'activity', id);
        break;
    }
  }

  private navigateCustomer(id: string): void {
    const branch = this.state.get('branch');
    void this.router
      .navigate(['/customers', id, 'overview'], { queryParams: branch ? { branch } : {} })
      .catch(() => undefined);
  }

  private openDrawer(name: string, id: string, extra?: CrmStatePatch): void {
    const patch: CrmStatePatch = {
      drawer: name,
      id: id || null,
      step: null,
      targetStage: null,
      ...(extra ?? {}),
    };
    void this.state.patch(patch, false);
  }

  onDrawerClosed(): void {
    this.closeDrawer();
  }

  private closeDrawer(): void {
    const patch: CrmStatePatch = {
      drawer: null,
      id: null,
      step: null,
      targetStage: null,
      account_id: null,
    };
    if (this.screenKey() === 'quotations') {
      patch['tab'] = null;
    }
    void this.state.patch(patch, true);
  }

  onDrawerStepChange(step: string): void {
    void this.state.patch({ step: step || null }, false);
  }

  onDrawerTabChange(tab: string): void {
    void this.state.patch({ tab: tab || null }, false);
  }

  onConvertRequested(leadId: string): void {
    void this.state.patch({ drawer: 'lead-convert', id: leadId, step: null }, false);
  }

  onSaved(event: CrmDrawerSaved): void {
    this.toastKey.set(event.messageKey);
    this.toastParams.set(event.params ?? {});
    this.toastContinueDrawer.set(null);
    this.refreshTick.update((value) => value + 1);
    if (event.keepOpen) {
      return;
    }
    this.closeDrawer();
    const continueDrawer = event.created && event.createDrawer && this.canManageDrawer(event.createDrawer)
      ? event.createDrawer
      : null;
    this.toastContinueDrawer.set(continueDrawer);
  }

  private canManageDrawer(drawerKey: string): boolean {
    switch (drawerKey) {
      case 'lead':
        return this.permissions.has('crm:lead:manage');
      case 'account':
        return this.permissions.has('crm:account:manage');
      case 'opportunity':
        return this.permissions.has('crm:opportunity:manage');
      case 'quotation':
        return this.permissions.has('crm:quotation:manage');
      case 'activity':
        return this.permissions.has('crm:activity:manage');
      case 'task':
        return this.permissions.has('crm:task:manage');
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
    this.openDrawer(drawerKey, '', drawerKey === 'quotation' ? { tab: 'lines' } : undefined);
  }

  onToastClose(): void {
    this.clearToast();
  }

  private clearToast(): void {
    this.toastKey.set('');
    this.toastParams.set({});
    this.toastContinueDrawer.set(null);
  }

  private setToast(messageKey: string): void {
    this.toastKey.set(messageKey);
    this.toastParams.set({});
    this.toastContinueDrawer.set(null);
  }

  goFirstAllowed(): void {
    const target = this.permissions.firstAllowedScreen();
    void this.router.navigateByUrl(`/${target}`).catch(() => undefined);
  }

  /* ------------------------------- board --------------------------------- */

  onBoardDragStart(event: DragEvent, opportunity: CrmOpportunity): void {
    this.draggingId.set(opportunity.id);
    if (event.dataTransfer) {
      event.dataTransfer.setData('text/plain', opportunity.id);
      event.dataTransfer.effectAllowed = 'move';
    }
  }

  onBoardDragOver(event: DragEvent): void {
    event.preventDefault();
    if (event.dataTransfer) {
      event.dataTransfer.dropEffect = 'move';
    }
  }

  onBoardDragEnd(): void {
    this.draggingId.set('');
  }

  onBoardDrop(event: DragEvent, stageId: string): void {
    event.preventDefault();
    const opportunityId = this.draggingId() || event.dataTransfer?.getData('text/plain') || '';
    this.draggingId.set('');
    if (!opportunityId) {
      return;
    }
    const opportunity = this.findBoardOpportunity(opportunityId);
    if (!opportunity || opportunity.stage_id === stageId) {
      return;
    }
    this.moveBoardCard(opportunity, stageId);
  }

  private findBoardOpportunity(id: string): CrmOpportunity | null {
    const data = this.board();
    if (!data) {
      return null;
    }
    for (const stage of data.stages ?? []) {
      for (const item of stage.items ?? stage.opportunities ?? []) {
        if (item.id === id) {
          return item;
        }
      }
    }
    return (data.items ?? []).find((item) => item.id === id) ?? null;
  }

  private moveBoardCard(opportunity: CrmOpportunity, stageId: string): void {
    this.boardLoading.set(true);
    this.boardError.set('');
    this.api
      .moveOpportunityStage(opportunity.id, {
        stage_id: stageId,
        idempotency_key: crmIdempotencyKey('crm-opportunity-move'),
      })
      .subscribe({
        next: () => {
          this.boardLoading.set(false);
          this.setToast('crm.success.opportunity_stage_moved');
          this.loadBoard();
        },
        error: (error: ApiErrorResponse) => {
          this.boardLoading.set(false);
          const mapped = this.errors.map(error);
          if (mapped.code === 'CRM_LOST_REASON_REQUIRED' || mapped.code === 'CRM_STAGE_GUARDRAIL_VIOLATION') {
            void this.state.patch(
              { drawer: 'opportunity', id: opportunity.id, step: 'move', targetStage: stageId },
              false,
            );
            return;
          }
          this.boardError.set(mapped.message);
        },
      });
  }

  openBoardCard(opportunity: CrmOpportunity): void {
    this.openDrawer('opportunity', opportunity.id);
  }

  onBoardCardMenu(event: MouseEvent, opportunity: CrmOpportunity): void {
    event.preventDefault();
    event.stopPropagation();
    const target = (event.currentTarget as HTMLElement | null) ?? null;
    const rect = target?.getBoundingClientRect();
    const x = Math.min(event.clientX || (rect?.left ?? 8), Math.max(8, window.innerWidth - 16));
    const y = Math.min(event.clientY || (rect?.bottom ?? 8), Math.max(8, window.innerHeight - 16));
    const items = this.buildContextMenu(opportunity, 0);
    setTimeout(() => {
      this.contextMenu.open({
        x,
        y,
        items,
        ariaLabelKey: 'COMMON_CONTEXT_MENU',
        panelId: 'crm-opportunity-context-menu',
        trigger: target,
      });
    }, 0);
  }

  boardAmount(value: unknown): string {
    return formatCrmNumber(value) || '—';
  }

  boardDate(value: unknown): string {
    return formatCrmDateOnly(value) || '—';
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
      case 'leads':
        return this.leadMenu(raw as CrmLead);
      case 'customers':
        return this.customerMenu(raw as CrmAccount);
      case 'opportunities':
        return this.opportunityMenu(raw as CrmOpportunity);
      case 'quotations':
        return this.quotationMenu(raw as CrmQuotation);
      case 'activities':
        return this.isTasksTab() ? this.taskMenu(raw as CrmTask) : this.activityMenu(raw as CrmActivity);
      default:
        return [];
    }
  }

  private leadMenu(lead: CrmLead): ContextMenuItem[] {
    const p = this.entityPrefix();
    const id = String(lead.id);
    const status = (lead.status ?? '').toUpperCase();
    const converted = status === 'CONVERTED';
    const items: ContextMenuItem[] = [
      this.menuItem(`${p}-context-menu-view`, 'COMMON_VIEW_DETAIL', 'eye', () => this.openDrawer('lead', id)),
    ];
    if (this.permissions.has('crm:lead:manage') && !converted) {
      items.push(this.menuItem(`${p}-context-menu-edit`, 'COMMON_EDIT', 'edit-2', () => this.openDrawer('lead', id)));
    }
    if (this.permissions.has('crm:lead:convert') && !converted) {
      items.push(
        this.menuItem(`${p}-context-menu-convert`, 'crm.lead.context.convert', 'git-branch', () =>
          this.openDrawer('lead-convert', id),
        ),
      );
    }
    if (this.permissions.has('crm:lead:assign') && !converted) {
      items.push(
        this.menuItem(`${p}-context-menu-assign`, 'crm.lead.context.assign', 'user', () =>
          this.openDrawer('lead', id, { step: 'assign' }),
        ),
      );
    }
    if (this.permissions.has('crm:lead:manage') && !converted && status !== 'UNQUALIFIED') {
      items.push(
        this.menuItem(`${p}-context-menu-disqualify`, 'crm.lead.context.disqualify', 'x', () =>
          this.openDrawer('lead', id, { step: 'disqualify' }),
        ),
      );
    }
    items.push(
      this.menuItem(`${p}-context-menu-copy`, 'crm.common.copy_code', 'copy', () => copyCrmText(lead.lead_code), {
        disabled: !lead.lead_code,
        disabledReasonKey: 'crm.common.no_value',
      }),
    );
    items.push(
      this.menuItem(`${p}-context-menu-filter`, 'crm.common.filter_by_status', 'filter', () =>
        void this.state.patch({ status: lead.status || null, page: null }, false),
      {
        disabled: !lead.status,
        disabledReasonKey: 'crm.common.no_value',
      }),
    );
    items.push(
      this.menuItem(`${p}-context-menu-sort`, 'crm.common.sort_by_code', 'sliders', () =>
        this.applySortToggle('lead_code'),
      ),
    );
    items.push(this.columnsMenuItem());
    return items;
  }

  private customerMenu(account: CrmAccount): ContextMenuItem[] {
    const p = this.entityPrefix();
    const id = String(account.id);
    const items: ContextMenuItem[] = [
      this.menuItem(`${p}-context-menu-open-360`, 'crm.customer.action.open_360', 'eye', () =>
        this.navigateCustomer(id),
      ),
    ];
    if (this.permissions.has('crm:account:manage')) {
      items.push(this.menuItem(`${p}-context-menu-edit`, 'COMMON_EDIT', 'edit-2', () => this.openDrawer('account', id)));
    }
    if (this.permissions.has('crm:opportunity:manage')) {
      items.push(
        this.menuItem(`${p}-context-menu-create-opportunity`, 'crm.customer.action.create_opportunity', 'layers', () =>
          void this.router
            .navigateByUrl(`/opportunities?drawer=opportunity&account_id=${encodeURIComponent(id)}`)
            .catch(() => undefined),
        ),
      );
    }
    if (this.permissions.has('crm:quotation:manage')) {
      items.push(
        this.menuItem(`${p}-context-menu-create-quotation`, 'crm.customer.action.create_quotation', 'file-text', () =>
          void this.router
            .navigateByUrl(
              `/quotations?drawer=quotation&tab=lines&account_id=${encodeURIComponent(id)}`,
            )
            .catch(() => undefined),
        ),
      );
    }
    if (this.permissions.has('crm:sales-order:manage')) {
      items.push(
        this.menuItem(`${p}-context-menu-create-order`, 'crm.customer.action.create_order', 'package', () =>
          void this.router
            .navigateByUrl(`/orders?drawer=order&tab=lines&account_id=${encodeURIComponent(id)}`)
            .catch(() => undefined),
        ),
      );
    }
    if (this.permissions.has('crm:payment:record')) {
      items.push(
        this.menuItem(`${p}-context-menu-record-receipt`, 'crm.customer.action.record_receipt', 'dollar-sign', () =>
          void this.router
            .navigateByUrl(`/receivables?drawer=receipt&account_id=${encodeURIComponent(id)}`)
            .catch(() => undefined),
        ),
      );
    }
    if (this.permissions.has('crm:ticket:manage')) {
      items.push(
        this.menuItem(`${p}-context-menu-create-ticket`, 'crm.customer.action.create_ticket', 'help-circle', () =>
          void this.router
            .navigateByUrl(`/tickets?drawer=ticket&tab=info&account_id=${encodeURIComponent(id)}`)
            .catch(() => undefined),
        ),
      );
    }
    if (this.permissions.has('crm:audit:read')) {
      items.push(
        this.menuItem(`${p}-context-menu-audit`, 'crm.audit.drawer.title', 'shield', () =>
          this.openAuditDrawer('ACCOUNT', id),
        ),
      );
    }
    items.push(
      this.menuItem(`${p}-context-menu-copy`, 'crm.common.copy_code', 'copy', () => copyCrmText(account.account_code), {
        disabled: !account.account_code,
        disabledReasonKey: 'crm.common.no_value',
      }),
    );
    items.push(
      this.menuItem(`${p}-context-menu-filter`, 'crm.common.filter_by_status', 'filter', () =>
        void this.state.patch({ status: account.status || null, page: null }, false),
      {
        disabled: !account.status,
        disabledReasonKey: 'crm.common.no_value',
      }),
    );
    items.push(
      this.menuItem(`${p}-context-menu-sort`, 'crm.common.sort_by_name', 'sliders', () => this.applySortToggle('name')),
    );
    items.push(this.columnsMenuItem());
    return items;
  }

  private opportunityMenu(opportunity: CrmOpportunity): ContextMenuItem[] {
    const p = this.entityPrefix();
    const id = String(opportunity.id);
    const status = (opportunity.status ?? 'OPEN').toUpperCase();
    const isOpen = status === 'OPEN';
    const items: ContextMenuItem[] = [
      this.menuItem(`${p}-context-menu-view`, 'COMMON_VIEW_DETAIL', 'eye', () => this.openDrawer('opportunity', id)),
    ];
    if (this.permissions.has('crm:opportunity:manage') && isOpen) {
      items.push(
        this.menuItem(`${p}-context-menu-edit`, 'COMMON_EDIT', 'edit-2', () => this.openDrawer('opportunity', id)),
      );
      items.push(
        this.menuItem(`${p}-context-menu-close-won`, 'crm.opportunity.context.close_won', 'check', () =>
          this.closeOpportunityDirect(opportunity, 'WON'),
        ),
      );
      items.push(
        this.menuItem(`${p}-context-menu-close-lost`, 'crm.opportunity.context.close_lost', 'x', () =>
          this.openDrawer('opportunity', id, { step: 'close-lost' }),
        ),
      );
    }
    items.push(
      this.menuItem(`${p}-context-menu-copy`, 'crm.common.copy_code', 'copy', () => copyCrmText(opportunity.opportunity_code), {
        disabled: !opportunity.opportunity_code,
        disabledReasonKey: 'crm.common.no_value',
      }),
    );
    if (this.permissions.has('crm:audit:read')) {
      items.push(
        this.menuItem(`${p}-context-menu-audit`, 'crm.audit.drawer.title', 'shield', () =>
          this.openAuditDrawer('OPPORTUNITY', id),
        ),
      );
    }
    items.push(
      this.menuItem(`${p}-context-menu-filter`, 'crm.common.filter_by_stage', 'filter', () =>
        void this.state.patch({ stage: opportunity.stage_id || null, page: null }, false),
      {
        disabled: !opportunity.stage_id,
        disabledReasonKey: 'crm.common.no_value',
      }),
    );
    items.push(
      this.menuItem(`${p}-context-menu-sort`, 'crm.common.sort_by_close_date', 'sliders', () =>
        this.applySortToggle('expected_close_date'),
      ),
    );
    items.push(this.columnsMenuItem());
    return items;
  }

  private quotationMenu(quotation: CrmQuotation): ContextMenuItem[] {
    const p = this.entityPrefix();
    const id = String(quotation.id);
    const status = (quotation.status ?? '').toUpperCase();
    const items: ContextMenuItem[] = [
      this.menuItem(`${p}-context-menu-view`, 'COMMON_VIEW_DETAIL', 'eye', () =>
        this.openDrawer('quotation', id, { tab: 'lines' }),
      ),
    ];
    if (
      this.permissions.has('crm:quotation:revise')
      && !['DRAFT', 'ACCEPTED', 'CANCELLED', 'CONVERTED'].includes(status)
    ) {
      items.push(
        this.menuItem(`${p}-context-menu-new-revision`, 'crm.quotation.context.new_revision', 'copy', () =>
          this.reviseQuotationDirect(quotation),
        ),
      );
    }
    if (this.permissions.has('crm:document:output')) {
      items.push(
        this.menuItem(`${p}-context-menu-print-email`, 'crm.common.action.print_email', 'printer', () =>
          this.openDocOutputDrawer('QUOTATION', id),
        ),
      );
    }
    if (status === 'ACCEPTED' && this.permissions.has('crm:sales-order:manage')) {
      items.push(
        this.menuItem(`${p}-context-menu-convert-order`, 'crm.quotation.context.convert_order', 'package', () =>
          this.convertQuotationDirect(quotation),
        ),
      );
    }
    if (this.permissions.has('crm:audit:read')) {
      items.push(
        this.menuItem(`${p}-context-menu-audit`, 'crm.audit.drawer.title', 'shield', () =>
          this.openAuditDrawer('QUOTATION', id),
        ),
      );
    }
    items.push(
      this.menuItem(`${p}-context-menu-copy`, 'crm.common.copy_code', 'copy', () => copyCrmText(quotation.quotation_no), {
        disabled: !quotation.quotation_no,
        disabledReasonKey: 'crm.common.no_value',
      }),
    );
    items.push(
      this.menuItem(`${p}-context-menu-filter`, 'crm.common.filter_by_status', 'filter', () =>
        void this.state.patch({ status: quotation.status || null, page: null }, false),
      {
        disabled: !quotation.status,
        disabledReasonKey: 'crm.common.no_value',
      }),
    );
    items.push(
      this.menuItem(`${p}-context-menu-sort`, 'crm.common.sort_by_created', 'sliders', () =>
        this.applySortToggle('created_at'),
      ),
    );
    items.push(this.columnsMenuItem());
    return items;
  }

  private activityMenu(activity: CrmActivity): ContextMenuItem[] {
    const p = this.entityPrefix();
    const id = String(activity.id);
    const items: ContextMenuItem[] = [
      this.menuItem(`${p}-context-menu-view`, 'COMMON_VIEW_DETAIL', 'eye', () => this.openDrawer('activity', id)),
    ];
    if (this.permissions.has('crm:activity:manage')) {
      items.push(
        this.menuItem(`${p}-context-menu-edit`, 'COMMON_EDIT', 'edit-2', () => this.openDrawer('activity', id)),
      );
    }
    items.push(
      this.menuItem(`${p}-context-menu-copy`, 'crm.common.copy_subject', 'copy', () => copyCrmText(activity.subject), {
        disabled: !activity.subject,
        disabledReasonKey: 'crm.common.no_value',
      }),
    );
    items.push(
      this.menuItem(`${p}-context-menu-filter`, 'crm.common.filter_by_type', 'filter', () =>
        void this.state.patch({ activityType: activity.activity_type || null, page: null }, false),
      {
        disabled: !activity.activity_type,
        disabledReasonKey: 'crm.common.no_value',
      }),
    );
    items.push(
      this.menuItem(`${p}-context-menu-sort`, 'crm.common.sort_by_happened_at', 'sliders', () =>
        this.applySortToggle('happened_at'),
      ),
    );
    items.push(this.columnsMenuItem());
    if (this.permissions.has('crm:activity:manage')) {
      items.push(
        this.menuItem(
          `${p}-context-menu-delete`,
          'COMMON_DELETE',
          'trash-2',
          () => this.openDrawer('activity', id, { step: 'delete' }),
          { danger: true },
        ),
      );
    }
    return items;
  }

  private taskMenu(task: CrmTask): ContextMenuItem[] {
    const p = this.entityPrefix();
    const id = String(task.id);
    const status = (task.status ?? '').toUpperCase();
    const done = status === 'DONE' || status === 'CANCELLED';
    const items: ContextMenuItem[] = [
      this.menuItem(`${p}-context-menu-view`, 'COMMON_VIEW_DETAIL', 'eye', () => this.openDrawer('task', id)),
    ];
    if (this.permissions.has('crm:task:manage')) {
      items.push(
        this.menuItem(`${p}-context-menu-edit`, 'COMMON_EDIT', 'edit-2', () => this.openDrawer('task', id)),
      );
      if (!done) {
        items.push(
          this.menuItem(`${p}-context-menu-complete`, 'crm.task.action.complete', 'check', () =>
            this.completeTaskDirect(task),
          ),
        );
      }
    }
    items.push(
      this.menuItem(`${p}-context-menu-copy`, 'crm.common.copy_subject', 'copy', () =>
        copyCrmText(task.title ?? task.name ?? task.subject),
      {
        disabled: !(task.title ?? task.name ?? task.subject),
        disabledReasonKey: 'crm.common.no_value',
      }),
    );
    items.push(
      this.menuItem(`${p}-context-menu-filter`, 'crm.common.filter_by_status', 'filter', () =>
        void this.state.patch({ status: task.status || null, page: null }, false),
      {
        disabled: !task.status,
        disabledReasonKey: 'crm.common.no_value',
      }),
    );
    items.push(
      this.menuItem(`${p}-context-menu-sort`, 'crm.common.sort_by_due_date', 'sliders', () =>
        this.applySortToggle('due_at'),
      ),
    );
    items.push(this.columnsMenuItem());
    if (this.permissions.has('crm:task:manage')) {
      items.push(
        this.menuItem(
          `${p}-context-menu-delete`,
          'COMMON_DELETE',
          'trash-2',
          () => this.openDrawer('task', id, { step: 'delete' }),
          { danger: true },
        ),
      );
    }
    return items;
  }

  private columnsMenuItem(): ContextMenuItem {
    const p = this.entityPrefix();
    return this.menuItem(`${p}-context-menu-columns`, 'COMMON_COLUMNS', 'columns', () => {
      const button = document.getElementById(`${this.headerPrefix()}-columns-btn`);
      if (button instanceof HTMLElement) {
        button.click();
      }
    });
  }

  private applySortToggle(field: string): void {
    const direction: 'asc' | 'desc' =
      this.sortField() === field && this.sortDirection() === 'asc' ? 'desc' : 'asc';
    void this.state.patch({ sort: field, direction, page: null }, false);
  }

  private closeOpportunityDirect(opportunity: CrmOpportunity, outcome: 'WON'): void {
    this.api.closeOpportunity(opportunity.id, { outcome, note: null }).subscribe({
      next: () => {
        this.setToast(outcome === 'WON' ? 'crm.success.opportunity_closed_won' : 'crm.success.opportunity_closed_lost');
        this.refreshTick.update((value) => value + 1);
      },
      error: (error: ApiErrorResponse) => {
        const mapped = this.errors.map(error);
        if (mapped.code === 'CRM_LOST_REASON_REQUIRED' || mapped.code === 'CRM_STAGE_GUARDRAIL_VIOLATION') {
          void this.state.patch(
            { drawer: 'opportunity', id: opportunity.id, step: 'close-lost' },
            false,
          );
          return;
        }
        this.showActionError(mapped.message);
      },
    });
  }

  private reviseQuotationDirect(quotation: CrmQuotation): void {
    this.api
      .createQuotationRevision(quotation.id, { idempotency_key: crmIdempotencyKey('crm-quotation-revision') })
      .subscribe({
        next: () => {
          this.setToast('crm.success.quotation_revised');
          this.refreshTick.update((value) => value + 1);
        },
        error: (error: ApiErrorResponse) => this.showActionError(this.errors.map(error).message),
      });
  }

  private convertQuotationDirect(quotation: CrmQuotation): void {
    this.api
      .convertQuotationToOrder(quotation.id, {
        idempotency_key: crmIdempotencyKey('crm-quotation-convert'),
      })
      .subscribe({
        next: (response) => {
          const orderId = response?.data?.id ?? '';
          this.setToast('crm.success.quotation_converted');
          this.refreshTick.update((value) => value + 1);
          if (orderId) {
            void this.router
              .navigateByUrl(`/orders?drawer=order&id=${encodeURIComponent(orderId)}&tab=lines`)
              .catch(() => undefined);
          }
        },
        error: (error: ApiErrorResponse) => this.showActionError(this.errors.map(error).message),
      });
  }

  private openAuditDrawer(entityType: string, id: string): void {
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

  private openDocOutputDrawer(entityType: string, id: string): void {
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

  private completeTaskDirect(task: CrmTask): void {
    this.api.completeTask(task.id, { note: null }).subscribe({
      next: () => {
        this.setToast('crm.success.task_completed');
        this.refreshTick.update((value) => value + 1);
      },
      error: (error: ApiErrorResponse) => this.showActionError(this.errors.map(error).message),
    });
  }

  private showActionError(message: string): void {
    if (this.screenKey() === 'opportunities' && this.viewMode() === 'kanban') {
      this.boardError.set(message);
    } else {
      this.errorText.set(message);
    }
  }

  private searchAccounts = (query: string): Observable<EntityPickerOption[]> => {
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
}
