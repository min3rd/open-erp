import {
  ChangeDetectionStrategy,
  Component,
  DestroyRef,
  OnInit,
  computed,
  inject,
  signal,
} from '@angular/core';
import { CommonModule } from '@angular/common';
import { ActivatedRoute, Router } from '@angular/router';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import {
  ApiErrorResponse,
  IconComponent,
  PageHeaderComponent,
  SharpButtonComponent,
  SkeletonComponent,
  TranslatePipe,
} from '@shared';
import { CrmApiService } from '../core/crm-api.service';
import { CrmErrorMapper } from '../core/crm-error.mapper';
import { CrmOverviewDto } from '../core/crm.model';
import { CrmPermissionService } from '../core/crm-permission.service';
import { CrmRuntimeService } from '../core/crm-runtime.service';
import { CrmWorkingContextService } from '../core/crm-working-context.service';
import { CrmListHydrationConfig } from '../core/crm-working-context.service';
import { CrmNavigationService } from '../core/crm-navigation.service';
import { formatCrmDateOnly, formatCrmNumber } from '../core/crm-display.util';

interface HomeKpi {
  key: string;
  labelKey: string;
  value: string;
  hintKey: string;
  icon: string;
}

interface HomeQuickAction {
  key: string;
  buttonId: string;
  labelKey: string;
  icon: string;
  target: string;
}

interface HomeTaskItem {
  id: string;
  title: string;
  due: string;
}

const HOME_HYDRATION_CONFIG: CrmListHydrationConfig = {
  screenKey: 'home',
  urlParams: {},
  filterBindings: [],
  useContextBranch: true,
  useContextPipeline: true,
  sortAllowlist: [],
  columnKeys: [],
};

function readNumber(source: unknown, keys: string[]): number | null {
  if (typeof source === 'number' && Number.isFinite(source)) {
    return source;
  }
  if (!source || typeof source !== 'object') {
    return null;
  }
  const record = source as Record<string, unknown>;
  for (const key of keys) {
    const raw = record[key];
    if (raw !== null && raw !== undefined && raw !== '' && Number.isFinite(Number(raw))) {
      return Number(raw);
    }
  }
  return null;
}

function readAmount(source: unknown, keys: string[]): string | null {
  if (typeof source === 'string' || typeof source === 'number') {
    return formatCrmNumber(source);
  }
  if (!source || typeof source !== 'object') {
    return null;
  }
  const record = source as Record<string, unknown>;
  for (const key of keys) {
    const raw = record[key];
    if (raw !== null && raw !== undefined && String(raw).trim() !== '' && Number.isFinite(Number(raw))) {
      return formatCrmNumber(raw);
    }
  }
  return null;
}

function readList(source: unknown): unknown[] {
  if (Array.isArray(source)) {
    return source;
  }
  if (source && typeof source === 'object') {
    const items = (source as Record<string, unknown>)['items'];
    if (Array.isArray(items)) {
      return items;
    }
  }
  return [];
}

/** CRM Home / Overview (DES-UI-S14-001 §3 #1). */
@Component({
  selector: 'app-crm-home-screen',
  standalone: true,
  imports: [
    CommonModule,
    PageHeaderComponent,
    SharpButtonComponent,
    IconComponent,
    SkeletonComponent,
    TranslatePipe,
  ],
  changeDetection: ChangeDetectionStrategy.OnPush,
  templateUrl: './crm-home-screen.component.html',
  host: { class: 'flex min-h-0 min-w-0 flex-1 flex-col' },
})
export class CrmHomeScreenComponent implements OnInit {
  private api = inject(CrmApiService);
  private errors = inject(CrmErrorMapper);
  private router = inject(Router);
  private route = inject(ActivatedRoute);
  private destroyRef = inject(DestroyRef);
  private runtime = inject(CrmRuntimeService);
  private permissions = inject(CrmPermissionService);
  private navigation = inject(CrmNavigationService);
  readonly workingContext = inject(CrmWorkingContextService);

  readonly loading = signal(true);
  readonly errorText = signal('');
  readonly data = signal<CrmOverviewDto | null>(null);
  readonly contextReady = signal(false);

  private overviewRequested = false;
  private memoryApplied: string[] = [];
  private fallbackUsed = false;
  private hydrationConfig: CrmListHydrationConfig = {
    ...HOME_HYDRATION_CONFIG,
    urlParams: {},
  };

  readonly kpis = computed<HomeKpi[]>(() => {
    const data = this.data() ?? {};
    const leadsTotal = readNumber(data.lead_counts, ['total', 'count', 'total_count', 'new'])
      ?? readNumber(data.leads, ['total', 'count', 'total_count', 'new']) ?? readNumber(data, ['lead_count']) ?? 0;
    const leadsNew = readNumber(data.lead_counts, ['new_count', 'new'])
      ?? readNumber(data.leads, ['new', 'new_count']) ?? readNumber(data, ['new_lead_count']) ?? 0;
    const opportunitiesOpen = readNumber(data.opportunities, ['open', 'open_count', 'count', 'total'])
      ?? readNumber(data, ['open_opportunity_count']) ?? 0;
    const ordersPending = readNumber(data.orders, ['pending', 'pending_count', 'count', 'total'])
      ?? readNumber(data, ['pending_orders', 'pending_order_count']) ?? 0;
    const arDue = readAmount(data.receivables, ['due_amount', 'open_amount', 'open', 'total_outstanding', 'remaining'])
      ?? readAmount(data, ['ar_due_amount']);
    const ticketsOpen = readNumber(data.tickets, ['open', 'open_count', 'sla_breached', 'breached', 'count', 'total'])
      ?? readNumber(data, ['tickets_sla', 'ticket_sla_breach_count']) ?? 0;
    const tasksOpen = readNumber(data.my_tasks, ['open', 'open_count', 'count', 'total'])
      ?? readNumber(data, ['count', 'my_task_count']) ?? 0;
    return [
      {
        key: 'leads',
        labelKey: 'crm.home.kpi.leads',
        value: formatCrmNumber(leadsTotal),
        hintKey: 'crm.home.kpi.leads_hint',
        icon: 'tag',
      },
      {
        key: 'leads-new',
        labelKey: 'crm.home.kpi.leads_new',
        value: formatCrmNumber(leadsNew),
        hintKey: 'crm.home.kpi.leads_new_hint',
        icon: 'plus',
      },
      {
        key: 'opportunities',
        labelKey: 'crm.home.kpi.opportunities',
        value: formatCrmNumber(opportunitiesOpen),
        hintKey: 'crm.home.kpi.opportunities_hint',
        icon: 'layers',
      },
      {
        key: 'orders',
        labelKey: 'crm.home.kpi.orders',
        value: formatCrmNumber(ordersPending),
        hintKey: 'crm.home.kpi.orders_hint',
        icon: 'file-text',
      },
      {
        key: 'receivables',
        labelKey: 'crm.home.kpi.receivables',
        value: arDue ?? '0',
        hintKey: 'crm.home.kpi.receivables_hint',
        icon: 'dollar-sign',
      },
      {
        key: 'tickets',
        labelKey: 'crm.home.kpi.tickets',
        value: formatCrmNumber(ticketsOpen),
        hintKey: 'crm.home.kpi.tickets_hint',
        icon: 'help-circle',
      },
      {
        key: 'tasks',
        labelKey: 'crm.home.kpi.tasks',
        value: formatCrmNumber(tasksOpen),
        hintKey: 'crm.home.kpi.tasks_hint',
        icon: 'check-square',
      },
    ];
  });

  readonly quickActions = computed<HomeQuickAction[]>(() => {
    const actions: HomeQuickAction[] = [];
    if (this.permissions.has('crm:lead:manage')) {
      actions.push({
        key: 'lead',
        buttonId: 'crm-home-btn-create-lead',
        labelKey: 'crm.lead.header.btn_create',
        icon: 'plus',
        target: '/leads?drawer=lead',
      });
    }
    if (this.permissions.has('crm:account:manage')) {
      actions.push({
        key: 'customer',
        buttonId: 'crm-home-btn-create-customer',
        labelKey: 'crm.customer.header.btn_create',
        icon: 'plus',
        target: '/customers?drawer=account',
      });
    }
    if (this.permissions.has('crm:opportunity:manage')) {
      actions.push({
        key: 'opportunity',
        buttonId: 'crm-home-btn-create-opportunity',
        labelKey: 'crm.opportunity.header.btn_create',
        icon: 'plus',
        target: '/opportunities?drawer=opportunity',
      });
    }
    if (this.permissions.has('crm:quotation:manage')) {
      actions.push({
        key: 'quotation',
        buttonId: 'crm-home-btn-create-quotation',
        labelKey: 'crm.quotation.header.btn_create',
        icon: 'plus',
        target: '/quotations?drawer=quotation',
      });
    }
    return actions;
  });

  readonly taskItems = computed<HomeTaskItem[]>(() => {
    const data = this.data() ?? {};
    const source = readList(data.my_tasks).length ? readList(data.my_tasks) : readList(data.tasks);
    return source.slice(0, 8).map((item, index) => {
      const record = (item && typeof item === 'object' ? item : {}) as Record<string, unknown>;
      const id = String(record['id'] ?? `task-${index + 1}`);
      const title = String(record['title'] ?? record['name'] ?? record['subject'] ?? '');
      const dueRaw = record['due_at'] ?? record['due_date'] ?? null;
      return { id, title, due: formatCrmDateOnly(dueRaw) };
    });
  });

  ngOnInit(): void {
    this.hydrationConfig = {
      ...HOME_HYDRATION_CONFIG,
      urlParams: this.readQuery(),
    };
    this.workingContext.refreshContext();
    this.workingContext.ensureOptions();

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
      this.contextReady.set(true);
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
    if (this.runtime.identityReady()) {
      finish();
    } else {
      const sub = this.runtime.identityReady;
      const timer = setTimeout(() => finish(), 250);
      const check = setInterval(() => {
        if (this.runtime.identityReady()) {
          clearInterval(check);
          clearTimeout(timer);
          finish();
        }
      }, 20);
      this.destroyRef.onDestroy(() => {
        clearInterval(check);
        clearTimeout(timer);
        void sub;
      });
    }

    this.route.queryParamMap.pipe(takeUntilDestroyed(this.destroyRef)).subscribe((query) => {
      const params: Record<string, string> = {};
      for (const key of query.keys) {
        const value = query.get(key);
        if (value !== null) {
          params[key] = value;
        }
      }
      this.hydrationConfig = { ...this.hydrationConfig, urlParams: params };
      if (this.contextReady()) {
        this.workingContext.syncListFromUrl(this.hydrationConfig);
      }
    });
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

  private hydrateAndLoad(): void {
    const config = { ...this.hydrationConfig, urlParams: this.readQuery() };
    this.hydrationConfig = config;
    const result = this.workingContext.hydrateList(config);
    const additions = Object.keys(result.additions);
    if (additions.length) {
      this.memoryApplied = result.memoryApplied;
      this.navigation.markNext('replace');
      void this.router
        .navigate([], {
          relativeTo: this.route,
          queryParams: result.additions,
          queryParamsHandling: 'merge',
          replaceUrl: true,
        })
        .then(() => {
          this.workingContext.syncListFromUrl({ ...this.hydrationConfig, urlParams: this.readQuery() });
          this.loadOverview();
        })
        .catch(() => this.loadOverview());
      return;
    }
    this.memoryApplied = [];
    this.workingContext.syncListFromUrl(config);
    this.loadOverview();
  }

  private loadOverview(): void {
    if (this.overviewRequested) {
      return;
    }
    this.overviewRequested = true;
    this.loading.set(true);
    this.errorText.set('');
    this.api.overview().subscribe({
      next: (response) => {
        this.data.set(response?.data ?? {});
        this.loading.set(false);
      },
      error: (error: ApiErrorResponse) => {
        const mapped = this.errors.map(error);
        if (mapped.code === 'CRM_DATA_SCOPE_DENIED' && this.memoryApplied.length && !this.fallbackUsed) {
          this.fallbackUsed = true;
          this.overviewRequested = false;
          this.workingContext.clearMemoryForFallback();
          this.memoryApplied = [];
          const remove: Record<string, null> = {};
          for (const key of ['branch', 'pipelineId']) {
            remove[key] = null;
          }
          void this.router
            .navigate([], {
              relativeTo: this.route,
              queryParams: remove,
              queryParamsHandling: 'merge',
              replaceUrl: true,
            })
            .then(() => this.loadOverview())
            .catch(() => this.loadOverview());
          return;
        }
        this.errorText.set(mapped.message);
        this.loading.set(false);
      },
    });
  }

  retry(): void {
    this.overviewRequested = false;
    this.loadOverview();
  }

  errorReset(): void {
    this.workingContext.clearMemoryForFallback();
    this.overviewRequested = false;
    void this.router
      .navigate([], {
        relativeTo: this.route,
        queryParams: { branch: null, pipelineId: null },
        queryParamsHandling: 'merge',
        replaceUrl: true,
      })
      .then(() => this.loadOverview())
      .catch(() => this.loadOverview());
  }

  openAction(action: HomeQuickAction): void {
    void this.router.navigateByUrl(action.target).catch(() => undefined);
  }
}
