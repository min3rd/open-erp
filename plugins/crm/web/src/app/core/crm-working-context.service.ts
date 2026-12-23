import { Injectable, computed, inject, signal } from '@angular/core';
import { firstValueFrom } from 'rxjs';
import { isIsoDateOnly } from '@shared';
import { CrmApiService } from './crm-api.service';
import { CrmContextDto, CrmOptionItem, CrmPipeline, CrmPipelineStage } from './crm.model';
import { CrmRuntimeService } from './crm-runtime.service';
import {
  CrmContextValues,
  CrmDefaultsState,
  CrmFiltersState,
  CrmTableState,
  CrmViewState,
  CrmWorkingContextIdentity,
  clearCrmSections,
  makeCrmIdentity,
  patchCrmSection,
  readCrmContextValues,
  readCrmDefaults,
  readCrmFilters,
  readCrmTable,
  readCrmView,
  sanitizeCrmContextValues,
  sanitizeCrmDefaults,
  sanitizeCrmFilters,
  sanitizeCrmTable,
  sanitizeCrmView,
} from './crm-working-context';

export interface CrmFilterBinding {
  /** URL query param key (e.g. `owner`, `status`, `customer_type`). */
  urlKey: string;
  /** Working-context filters key (e.g. `owner_employee_id`, `status`). */
  contextKey: string;
  validate?: (value: string) => boolean;
}

export interface CrmListHydrationConfig {
  screenKey: string;
  urlParams: Record<string, string>;
  filterBindings: readonly CrmFilterBinding[];
  useContextBranch: boolean;
  useContextPipeline: boolean;
  sortAllowlist: readonly string[];
  columnKeys: readonly string[];
  allowView?: boolean;
  tabValues?: readonly string[];
}

export interface CrmListHydrationResult {
  additions: Record<string, string>;
  memoryApplied: string[];
}

const SIZE_VALUES = [20, 50, 100, 200];
const VIEW_VALUES = ['table', 'kanban'];
const SAFE_TOKEN = /^[A-Za-z0-9_.:-]{1,64}$/;
const SORT_TOKEN = /^[a-z][a-z0-9_]{0,48}$/;
const COLUMN_TOKEN = /^[a-z][a-z0-9_]{0,40}$/;

function safeToken(value: string | undefined | null): string {
  const text = (value ?? '').trim();
  return text && SAFE_TOKEN.test(text) ? text : '';
}

function safeSort(value: string | undefined | null, allowlist: readonly string[]): string {
  const text = (value ?? '').trim();
  return text && SORT_TOKEN.test(text) && allowlist.includes(text) ? text : '';
}

function safeColumns(value: string | undefined | null, columnKeys: readonly string[]): string[] {
  if (!value) {
    return [];
  }
  const keys = value
    .split(',')
    .map((item) => item.trim())
    .filter((item) => COLUMN_TOKEN.test(item) && columnKeys.includes(item));
  return [...new Set(keys)].slice(0, 40);
}

function optionFromRaw(raw: unknown, kind: 'branch' | 'employee' | 'pipeline'): CrmOptionItem | null {
  if (!raw || typeof raw !== 'object') {
    return null;
  }
  const item = raw as Record<string, unknown>;
  const idRaw = item['id'] ?? item['branch_id'] ?? item['employee_id'] ?? item['pipeline_id'] ?? item['value'];
  const id = typeof idRaw === 'string' ? idRaw.trim() : '';
  if (!id) {
    return null;
  }
  const codeRaw = kind === 'branch'
    ? item['code'] ?? item['branch_code']
    : kind === 'employee'
      ? item['code'] ?? item['employee_code'] ?? item['employee_no']
      : item['code'] ?? item['pipeline_code'];
  const nameRaw = kind === 'branch'
    ? item['name'] ?? item['branch_name']
    : kind === 'employee'
      ? item['name'] ?? item['full_name'] ?? item['employee_name']
      : item['name'] ?? item['pipeline_name'];
  const statusRaw = String(item['status'] ?? '').toUpperCase();
  const inactive = item['inactive'] === true
    || item['is_active'] === false
    || statusRaw === 'INACTIVE'
    || statusRaw === 'TERMINATED';
  return {
    id,
    code: typeof codeRaw === 'string' ? codeRaw : '',
    name: typeof nameRaw === 'string' ? nameRaw : '',
    inactive,
  };
}

function stageFromRaw(raw: unknown): CrmPipelineStage | null {
  if (!raw || typeof raw !== 'object') {
    return null;
  }
  const item = raw as Record<string, unknown>;
  const idRaw = item['id'] ?? item['stage_id'];
  const id = typeof idRaw === 'string' ? idRaw.trim() : '';
  if (!id) {
    return null;
  }
  return {
    id,
    code: typeof item['code'] === 'string' ? item['code'] : undefined,
    name: typeof item['name'] === 'string' ? item['name'] : undefined,
    stage_name: typeof item['stage_name'] === 'string' ? item['stage_name'] : undefined,
    sort_order: typeof item['sort_order'] === 'number' ? item['sort_order'] : undefined,
    win_probability: (item['win_probability'] ?? item['probability'] ?? null) as number | string | null,
    probability: (item['probability'] ?? item['win_probability'] ?? null) as number | string | null,
    stage_type: typeof item['stage_type'] === 'string' ? item['stage_type'] : undefined,
    is_active: typeof item['is_active'] === 'boolean' ? item['is_active'] : undefined,
  };
}

function pipelineFromRaw(raw: unknown): CrmPipeline | null {
  if (!raw || typeof raw !== 'object') {
    return null;
  }
  const item = raw as Record<string, unknown>;
  const idRaw = item['id'] ?? item['pipeline_id'];
  const id = typeof idRaw === 'string' ? idRaw.trim() : '';
  if (!id) {
    return null;
  }
  const stagesRaw = Array.isArray(item['stages']) ? item['stages'] : [];
  const stages = stagesRaw
    .map((stage) => stageFromRaw(stage))
    .filter((stage): stage is CrmPipelineStage => stage !== null)
    .sort((left, right) => (left.sort_order ?? 0) - (right.sort_order ?? 0));
  return {
    id,
    code: typeof item['code'] === 'string' ? item['code'] : undefined,
    name: typeof item['name'] === 'string' ? item['name'] : undefined,
    is_default: item['is_default'] === true,
    is_active: item['is_active'] !== false,
    stages,
  };
}

/**
 * CRM working-context coordinator (DES-UI-S14-001 §5): safe context/option
 * loading, URL-first hydration, whitelist memory sync and fallback cleanup.
 */
@Injectable({ providedIn: 'root' })
export class CrmWorkingContextService {
  private api = inject(CrmApiService);
  private runtime = inject(CrmRuntimeService);

  readonly branches = signal<CrmOptionItem[]>([]);
  readonly employees = signal<CrmOptionItem[]>([]);
  readonly pipelines = signal<CrmPipeline[]>([]);
  readonly optionsReady = signal(false);
  readonly optionsFailed = signal(false);
  readonly serverDefaults = signal<CrmDefaultsState>({});
  readonly context = signal<CrmContextValues>({});

  readonly contextBranch = computed(() => {
    const id = this.context().branch_id;
    if (!id) {
      return null;
    }
    return this.branches().find((item) => item.id === id) ?? null;
  });

  readonly contextPipeline = computed(() => {
    const id = this.context().pipeline_id;
    if (!id) {
      return null;
    }
    return this.pipelines().find((item) => item.id === id) ?? null;
  });

  private optionsRequested = false;
  private pipelinesRequested = false;
  private contextLoadedFor = '';
  private optionsWaiters: Array<() => void> = [];

  identity(): CrmWorkingContextIdentity | null {
    return makeCrmIdentity(this.runtime.tenantId(), this.runtime.userId());
  }

  /** Resolves once the context options request has settled (success or failure). */
  whenOptionsReady(timeoutMs = 5000): Promise<void> {
    if (this.optionsReady()) {
      return Promise.resolve();
    }
    if (!this.optionsRequested) {
      this.ensureOptions();
    }
    if (this.optionsReady()) {
      return Promise.resolve();
    }
    return new Promise<void>((resolve) => {
      let settled = false;
      const done = (): void => {
        if (settled) {
          return;
        }
        settled = true;
        clearTimeout(timer);
        resolve();
      };
      const timer = setTimeout(done, timeoutMs);
      this.optionsWaiters.push(done);
    });
  }

  private markOptionsReady(failed: boolean): void {
    this.optionsFailed.set(failed);
    this.optionsReady.set(true);
    const waiters = this.optionsWaiters;
    this.optionsWaiters = [];
    for (const resolve of waiters) {
      resolve();
    }
  }

  /** True when remembered state carries a branch/pipeline that needs validation. */
  hasRememberedContext(): boolean {
    const identity = this.identity();
    if (!identity) {
      return false;
    }
    const filters = readCrmFilters(identity);
    const ctx = readCrmContextValues(identity);
    return Boolean(
      safeToken(filters.branch_id)
        || safeToken(ctx.branch_id)
        || safeToken(filters.pipeline_id)
        || safeToken(ctx.pipeline_id),
    );
  }

  /** Loads branch/employee/pipeline options from `GET /api/v1/crm/context`. */
  ensureOptions(): void {
    if (this.optionsRequested) {
      return;
    }
    this.optionsRequested = true;
    this.api.context().subscribe({
      next: (response) => {
        this.applyContextDto(response?.data ?? {});
        this.markOptionsReady(false);
        if (!this.hasPipelineStages()) {
          this.loadPipelines();
        }
      },
      error: () => {
        // Gap 808↔810 (a): context failed — still try the pipelines endpoint for stages.
        this.markOptionsReady(true);
        this.loadPipelines();
      },
    });
  }

  /** Re-reads the pipeline list through the CRM API (own module endpoint). */
  loadPipelines(): void {
    if (this.pipelinesRequested) {
      return;
    }
    this.pipelinesRequested = true;
    this.api.listPipelines().subscribe({
      next: (response) => {
        const items = response?.data?.items ?? [];
        const pipelines = items
          .map((item) => pipelineFromRaw(item))
          .filter((item): item is CrmPipeline => item !== null);
        if (pipelines.length) {
          this.pipelines.set(pipelines);
        }
      },
      error: () => {
        /* context options stay as loaded; pickers degrade gracefully */
      },
    });
  }

  private hasPipelineStages(): boolean {
    return this.pipelines().some((pipeline) => (pipeline.stages?.length ?? 0) > 0);
  }

  private applyContextDto(dto: CrmContextDto): void {
    const branchesRaw = (dto.branches ?? dto.branch_options ?? []) as unknown[];
    const employeesRaw = (dto.employees ?? dto.employee_options ?? dto.owners ?? dto.owner_options ?? []) as unknown[];
    const pipelinesRaw = (dto.pipelines ?? dto.pipeline_options ?? []) as unknown[];
    this.branches.set(
      branchesRaw.map((item) => optionFromRaw(item, 'branch')).filter((item): item is CrmOptionItem => item !== null),
    );
    this.employees.set(
      employeesRaw.map((item) => optionFromRaw(item, 'employee')).filter((item): item is CrmOptionItem => item !== null),
    );
    const pipelines = pipelinesRaw
      .map((item) => pipelineFromRaw(item))
      .filter((item): item is CrmPipeline => item !== null);
    if (pipelines.length && (!this.hasPipelineStages() || pipelines.some((item) => (item.stages?.length ?? 0) > 0))) {
      this.pipelines.set(pipelines);
    }
    this.serverDefaults.set({
      branch_id: safeToken((dto.default_branch_id ?? dto.branch_id) as string | undefined) || undefined,
      pipeline_id: safeToken((dto.default_pipeline_id ?? dto.pipeline_id) as string | undefined) || undefined,
      price_list_id: safeToken((dto.default_price_list_id ?? dto.price_list_id) as string | undefined) || undefined,
    });
  }

  /** Reloads the remembered context when the effective identity changes. */
  refreshContext(): void {
    const identity = this.identity();
    const key = identity ? `${identity.tenantId}.${identity.userId}` : '';
    if (!identity) {
      this.context.set({});
      this.contextLoadedFor = '';
      return;
    }
    if (key === this.contextLoadedFor) {
      return;
    }
    this.contextLoadedFor = key;
    this.context.set(readCrmContextValues(identity));
  }

  setContext(patch: { branch_id?: string | null; pipeline_id?: string | null }): void {
    const identity = this.identity();
    if (!identity) {
      return;
    }
    const contextPatch: Record<string, string | null> = {};
    const filtersPatch: Record<string, string | null> = {};
    if ('branch_id' in patch) {
      contextPatch['branch_id'] = patch.branch_id ?? null;
      filtersPatch['branch_id'] = patch.branch_id ?? null;
    }
    if ('pipeline_id' in patch) {
      contextPatch['pipeline_id'] = patch.pipeline_id ?? null;
      filtersPatch['pipeline_id'] = patch.pipeline_id ?? null;
    }
    patchCrmSection(identity, 'context', contextPatch, sanitizeCrmContextValues);
    patchCrmSection(identity, 'filters', filtersPatch, sanitizeCrmFilters);
    this.contextLoadedFor = `${identity.tenantId}.${identity.userId}`;
    this.context.set(readCrmContextValues(identity));
  }

  forgetContext(): void {
    const identity = this.identity();
    if (!identity) {
      this.context.set({});
      return;
    }
    // BUG-816: clear both the context section and the remembered list filters
    // so the forgotten branch/pipeline is never re-applied on the next screen.
    patchCrmSection(
      identity,
      'context',
      { branch_id: null, pipeline_id: null },
      sanitizeCrmContextValues,
    );
    patchCrmSection(
      identity,
      'filters',
      { branch_id: null, pipeline_id: null },
      sanitizeCrmFilters,
    );
    this.context.set({});
    this.contextLoadedFor = `${identity.tenantId}.${identity.userId}`;
  }

  readFilters(): CrmFiltersState {
    const identity = this.identity();
    return identity ? readCrmFilters(identity) : {};
  }

  readView(): CrmViewState {
    const identity = this.identity();
    return identity ? readCrmView(identity) : {};
  }

  readTable(): CrmTableState {
    const identity = this.identity();
    return identity ? readCrmTable(identity) : {};
  }

  readDefaults(): CrmDefaultsState {
    const identity = this.identity();
    return identity ? readCrmDefaults(identity) : {};
  }

  /** Effective defaults for create forms: stored defaults then server defaults. */
  effectiveDefaults(): CrmDefaultsState {
    return { ...this.serverDefaults(), ...this.readDefaults() };
  }

  writeDefaults(patch: Partial<CrmDefaultsState>): void {
    const identity = this.identity();
    if (!identity) {
      return;
    }
    patchCrmSection(identity, 'defaults', patch as Record<string, string | null | undefined>, sanitizeCrmDefaults);
  }

  writeView(patch: Record<string, string | null | undefined>): void {
    const identity = this.identity();
    if (!identity) {
      return;
    }
    patchCrmSection(identity, 'view', patch, sanitizeCrmView);
  }

  writeTable(patch: Record<string, string | number | string[] | null | undefined>): void {
    const identity = this.identity();
    if (!identity) {
      return;
    }
    patchCrmSection(identity, 'table', patch, sanitizeCrmTable);
  }

  writeFilters(patch: Record<string, string | null | undefined>): void {
    const identity = this.identity();
    if (!identity) {
      return;
    }
    patchCrmSection(identity, 'filters', patch, sanitizeCrmFilters);
  }

  /**
   * Computes URL additions for missing keys from the remembered context.
   * URL values always win; invalid or unknown values are ignored silently.
   */
  hydrateList(config: CrmListHydrationConfig): CrmListHydrationResult {
    const identity = this.identity();
    if (!identity) {
      return { additions: {}, memoryApplied: [] };
    }
    const url = config.urlParams;
    const filters = readCrmFilters(identity);
    const view = readCrmView(identity);
    const table = readCrmTable(identity);
    const ctx = readCrmContextValues(identity);
    const additions: Record<string, string> = {};
    const memoryApplied: string[] = [];

    const add = (key: string, value: string): void => {
      additions[key] = value;
      memoryApplied.push(key);
    };

    if (config.useContextBranch && !url['branch']) {
      const fromFilters = safeToken(filters.branch_id);
      const fromContext = safeToken(ctx.branch_id);
      if (this.optionsUsable()) {
        const value = this.resolveRememberedValue(
          identity,
          'branch_id',
          [fromFilters, fromContext],
          (id) => this.isBranchAvailable(id),
        );
        if (value) {
          add('branch', value);
        }
      }
    }
    if (config.useContextPipeline && !url['pipelineId']) {
      const fromFilters = safeToken(filters.pipeline_id);
      const fromContext = safeToken(ctx.pipeline_id);
      if (this.optionsUsable()) {
        const value = this.resolveRememberedValue(
          identity,
          'pipeline_id',
          [fromFilters, fromContext],
          (id) => this.isPipelineAvailable(id),
        );
        if (value) {
          add('pipelineId', value);
        }
      }
    }

    for (const binding of config.filterBindings) {
      if (binding.urlKey === 'branch' || binding.urlKey === 'pipelineId') {
        continue;
      }
      if (url[binding.urlKey]) {
        continue;
      }
      const raw = (filters as Record<string, string | undefined>)[binding.contextKey];
      const value = raw?.trim();
      if (!value) {
        continue;
      }
      const valid = binding.validate
        ? binding.validate(value)
        : binding.contextKey === 'from' || binding.contextKey === 'to'
          ? isIsoDateOnly(value)
          : Boolean(safeToken(value));
      if (valid) {
        add(binding.urlKey, value);
      }
    }

    if (config.allowView) {
      if (!url['view'] && view.view && VIEW_VALUES.includes(view.view)) {
        add('view', view.view);
      }
      if (!url['tab'] && view.tab && config.tabValues?.includes(view.tab)) {
        add('tab', view.tab);
      }
    } else if (config.tabValues?.length) {
      if (!url['tab'] && view.tab && config.tabValues.includes(view.tab)) {
        add('tab', view.tab);
      }
    }

    if (!url['page'] && typeof table.page === 'number' && Number.isInteger(table.page) && table.page > 0) {
      add('page', String(table.page));
    }
    if (!url['size'] && typeof table.size === 'number' && SIZE_VALUES.includes(table.size) && table.size !== 100) {
      add('size', String(table.size));
    }
    if (!url['sort']) {
      const sort = safeSort(table.sort, config.sortAllowlist);
      if (sort) {
        add('sort', sort);
      }
    }
    if (!url['direction'] && (table.direction === 'asc' || table.direction === 'desc')) {
      add('direction', table.direction);
    }
    if (!url['columns'] && Array.isArray(table.columns) && table.columns.length) {
      const columns = table.columns.filter((key) => COLUMN_TOKEN.test(key) && config.columnKeys.includes(key));
      if (columns.length) {
        add('columns', [...new Set(columns)].join(','));
      }
    }

    return { additions, memoryApplied };
  }

  /** Persists URL-declared whitelisted state into the context (deep links win). */
  syncListFromUrl(config: CrmListHydrationConfig): void {
    const identity = this.identity();
    if (!identity) {
      return;
    }
    const url = config.urlParams;
    const viewPatch: Record<string, string> = {};
    const tablePatch: Record<string, string | number | string[]> = {};
    const filtersPatch: Record<string, string> = {};
    const contextPatch: Record<string, string> = {};

    if (config.allowView && url['view'] && VIEW_VALUES.includes(url['view'])) {
      viewPatch['view'] = url['view'];
    }
    if (config.tabValues?.length && url['tab'] && config.tabValues.includes(url['tab'])) {
      viewPatch['tab'] = url['tab'];
    }
    if (Object.keys(viewPatch).length) {
      patchCrmSection(identity, 'view', viewPatch, sanitizeCrmView);
    }

    const page = Number(url['page']);
    if (url['page'] && Number.isInteger(page) && page >= 0) {
      tablePatch['page'] = page;
    }
    const size = Number(url['size']);
    if (url['size'] && Number.isInteger(size) && SIZE_VALUES.includes(size)) {
      tablePatch['size'] = size;
    }
    const sort = safeSort(url['sort'], config.sortAllowlist);
    if (sort) {
      tablePatch['sort'] = sort;
    }
    if (url['direction'] === 'asc' || url['direction'] === 'desc') {
      tablePatch['direction'] = url['direction'];
    }
    if (url['columns']) {
      const columns = safeColumns(url['columns'], config.columnKeys);
      if (columns.length) {
        tablePatch['columns'] = columns;
      }
    }
    if (Object.keys(tablePatch).length) {
      patchCrmSection(identity, 'table', tablePatch, sanitizeCrmTable);
    }

    if (config.useContextBranch && url['branch']) {
      const branch = safeToken(url['branch']);
      if (branch) {
        filtersPatch['branch_id'] = branch;
        contextPatch['branch_id'] = branch;
      }
    }
    if (config.useContextPipeline && url['pipelineId']) {
      const pipeline = safeToken(url['pipelineId']);
      if (pipeline) {
        filtersPatch['pipeline_id'] = pipeline;
        contextPatch['pipeline_id'] = pipeline;
      }
    }
    for (const binding of config.filterBindings) {
      if (binding.urlKey === 'branch' || binding.urlKey === 'pipelineId') {
        continue;
      }
      const value = (url[binding.urlKey] ?? '').trim();
      if (!value) {
        continue;
      }
      const valid = binding.validate
        ? binding.validate(value)
        : binding.contextKey === 'from' || binding.contextKey === 'to'
          ? isIsoDateOnly(value)
          : Boolean(safeToken(value));
      if (valid) {
        filtersPatch[binding.contextKey] = value;
      }
    }
    if (Object.keys(filtersPatch).length) {
      patchCrmSection(identity, 'filters', filtersPatch, sanitizeCrmFilters);
    }
    if (Object.keys(contextPatch).length) {
      patchCrmSection(identity, 'context', contextPatch, sanitizeCrmContextValues);
      this.contextLoadedFor = `${identity.tenantId}.${identity.userId}`;
      this.context.set(readCrmContextValues(identity));
    }
  }

  /**
   * Applies a user-initiated URL patch to memory: explicit clears delete the
   * remembered key so it is never silently restored on the next visit.
   */
  applyUrlPatch(
    patch: Record<string, string | number | boolean | null | undefined>,
    config: CrmListHydrationConfig,
  ): void {
    const identity = this.identity();
    if (!identity) {
      return;
    }
    const viewPatch: Record<string, string | null> = {};
    const tablePatch: Record<string, string | number | string[] | null> = {};
    const filtersPatch: Record<string, string | null> = {};
    const contextPatch: Record<string, string | null> = {};

    const normalize = (value: unknown): string | null => {
      if (value === null || value === undefined) {
        return null;
      }
      const text = String(value).trim();
      return text === '' ? null : text;
    };

    for (const [key, rawValue] of Object.entries(patch)) {
      const value = normalize(rawValue);
      if (key === 'q') {
        continue;
      }
      if (key === 'branch') {
        if (!config.useContextBranch) {
          continue;
        }
        const token = value ? safeToken(value) : '';
        filtersPatch['branch_id'] = value ? token || null : null;
        contextPatch['branch_id'] = value ? token || null : null;
        continue;
      }
      if (key === 'pipelineId') {
        if (!config.useContextPipeline) {
          continue;
        }
        const token = value ? safeToken(value) : '';
        filtersPatch['pipeline_id'] = value ? token || null : null;
        contextPatch['pipeline_id'] = value ? token || null : null;
        continue;
      }
      if (key === 'view' && config.allowView) {
        viewPatch['view'] = value && VIEW_VALUES.includes(value) ? value : null;
        continue;
      }
      if (key === 'tab' && config.tabValues?.length) {
        viewPatch['tab'] = value && config.tabValues.includes(value) ? value : null;
        continue;
      }
      if (key === 'page') {
        const page = Number(value);
        tablePatch['page'] = value !== null && Number.isInteger(page) && page >= 0 ? page : null;
        continue;
      }
      if (key === 'size') {
        const size = Number(value);
        tablePatch['size'] = value !== null && SIZE_VALUES.includes(size) ? size : null;
        continue;
      }
      if (key === 'sort') {
        tablePatch['sort'] = value ? safeSort(value, config.sortAllowlist) || null : null;
        continue;
      }
      if (key === 'direction') {
        tablePatch['direction'] = value === 'asc' || value === 'desc' ? value : null;
        continue;
      }
      if (key === 'columns') {
        const columns = value ? safeColumns(value, config.columnKeys) : [];
        tablePatch['columns'] = columns.length ? columns : null;
        continue;
      }
      const binding = config.filterBindings.find((item) => item.urlKey === key);
      if (binding) {
        const valid = value
          ? binding.validate
            ? binding.validate(value)
            : binding.contextKey === 'from' || binding.contextKey === 'to'
              ? isIsoDateOnly(value)
              : Boolean(safeToken(value))
          : false;
        filtersPatch[binding.contextKey] = valid && value ? value : null;
      }
    }

    if (Object.keys(viewPatch).length) {
      patchCrmSection(identity, 'view', viewPatch, sanitizeCrmView);
    }
    if (Object.keys(tablePatch).length) {
      patchCrmSection(identity, 'table', tablePatch, sanitizeCrmTable);
    }
    if (Object.keys(filtersPatch).length) {
      patchCrmSection(identity, 'filters', filtersPatch, sanitizeCrmFilters);
    }
    if (Object.keys(contextPatch).length) {
      patchCrmSection(identity, 'context', contextPatch, sanitizeCrmContextValues);
      this.contextLoadedFor = `${identity.tenantId}.${identity.userId}`;
      this.context.set(readCrmContextValues(identity));
    }
  }

  /** Removes remembered context/filter state after a forbidden-memory fallback. */
  clearMemoryForFallback(): void {
    const identity = this.identity();
    if (!identity) {
      return;
    }
    clearCrmSections(identity, ['context', 'filters']);
    this.contextLoadedFor = `${identity.tenantId}.${identity.userId}`;
    this.context.set({});
  }

  private optionsUsable(): boolean {
    return this.optionsReady() && !this.optionsFailed();
  }

  private isBranchAvailable(branchId: string): boolean {
    return this.branches().some((item) => item.id === branchId && !item.inactive);
  }

  private isPipelineAvailable(pipelineId: string): boolean {
    return this.pipelines().some((pipeline) => pipeline.id === pipelineId && pipeline.is_active !== false);
  }

  /**
   * Picks the first remembered value that still exists in the loaded options.
   * Invalid remembered values are ignored silently and removed from memory so
   * they never trigger a data request (BUG-817).
   */
  private resolveRememberedValue(
    identity: CrmWorkingContextIdentity,
    key: 'branch_id' | 'pipeline_id',
    candidates: readonly string[],
    available: (value: string) => boolean,
  ): string {
    for (const candidate of candidates) {
      if (candidate && available(candidate)) {
        return candidate;
      }
    }
    if (candidates.some((candidate) => Boolean(candidate))) {
      patchCrmSection(identity, 'filters', { [key]: null }, sanitizeCrmFilters);
      patchCrmSection(identity, 'context', { [key]: null }, sanitizeCrmContextValues);
      this.context.set(readCrmContextValues(identity));
    }
    return '';
  }

  clearAllMemory(): void {
    const identity = this.identity();
    if (!identity) {
      return;
    }
    clearCrmSections(identity, ['context', 'filters', 'view', 'table', 'defaults']);
    this.context.set({});
  }

  employeeOptions(): CrmOptionItem[] {
    return this.employees();
  }

  branchOptions(): CrmOptionItem[] {
    return this.branches();
  }

  pipelineOptions(): CrmPipeline[] {
    return this.pipelines();
  }

  findEmployee(id: string | null | undefined): CrmOptionItem | null {
    if (!id) {
      return null;
    }
    return this.employees().find((item) => item.id === id) ?? null;
  }

  findBranch(id: string | null | undefined): CrmOptionItem | null {
    if (!id) {
      return null;
    }
    return this.branches().find((item) => item.id === id) ?? null;
  }

  findPipeline(id: string | null | undefined): CrmPipeline | null {
    if (!id) {
      return null;
    }
    return this.pipelines().find((item) => item.id === id) ?? null;
  }

  findStage(pipelineId: string | null | undefined, stageId: string | null | undefined): CrmPipelineStage | null {
    const pipeline = this.findPipeline(pipelineId);
    if (!pipeline || !stageId) {
      return null;
    }
    return (pipeline.stages ?? []).find((stage) => stage.id === stageId) ?? null;
  }

  /** Async context fetch used by the shell on first mount (best effort). */
  async preloadContext(): Promise<void> {
    if (this.optionsRequested) {
      return;
    }
    try {
      this.ensureOptions();
    } catch {
      /* degrade silently */
    }
  }

  /** Async variant for callers that need the context payload before rendering. */
  async loadContextOnce(): Promise<CrmContextDto | null> {
    if (this.optionsRequested) {
      return null;
    }
    this.optionsRequested = true;
    try {
      const response = await firstValueFrom(this.api.context());
      const dto = response?.data ?? {};
      this.applyContextDto(dto);
      this.markOptionsReady(false);
      if (!this.hasPipelineStages()) {
        this.loadPipelines();
      }
      return dto;
    } catch {
      this.markOptionsReady(true);
      return null;
    }
  }
}
