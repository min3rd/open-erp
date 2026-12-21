import { CommonModule } from '@angular/common';
import {
  Component,
  DestroyRef,
  OnInit,
  computed,
  inject,
  signal
} from '@angular/core';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { ActivatedRoute, ParamMap, Router } from '@angular/router';
import {
  ApiErrorResponse,
  BadgeComponent,
  ColorVariant,
  ContextMenuItem,
  ContextMenuService,
  DrawerComponent,
  I18nService,
  IconComponent,
  IconName,
  ModuleHostService,
  PaginationComponent,
  SelectOption,
  SharpButtonComponent,
  SharpInputComponent,
  SharpSelectComponent,
  SizeVariant,
  SkeletonTableComponent,
  TableColumn,
  TableColumnsComponent,
  TableComponent,
  TenantModuleStatus,
  TranslatePipe,
  formatDateTime
,
  FilterFieldComponent,
  FilterToolbarComponent,
  FormActionsComponent,
  FormGridComponent,
  PageHeaderComponent,
  SkeletonComponent,
  isSafeWorkingToken,
  isValidWorkingContextId,
  readWorkingContextSection,
  writeWorkingContextSection
} from '@shared';

import { AuthService } from '../../../core/services/auth.service';
import { ModuleAdminService, TenantModuleAdmin } from '../../../core/services/module-admin.service';
import {
  MODULE_ADMIN_MAX_QUERY_LENGTH,
  MODULE_ADMIN_PAGE_SIZES,
  ModuleAdminDrawerMode,
  ModuleAdminQueryOptions,
  ModuleAdminQueryState,
  hiddenColumnsFromVisible,
  normalizeModuleAdminColumnOrder,
  normalizeModuleAdminVisibleColumns,
  parseModuleAdminQuery
} from './module-admin-query';

interface ModuleAdminColumnDef {
  key: string;
  labelKey: string;
  sortable: boolean;
  align?: 'right' | 'center';
}

const COLUMN_DEFS: readonly ModuleAdminColumnDef[] = [
  { key: 'module', labelKey: 'MODULE_ADMIN_COL_MODULE', sortable: true },
  { key: 'status', labelKey: 'MODULE_ADMIN_COL_STATUS', sortable: true },
  { key: 'dependencies', labelKey: 'MODULE_ADMIN_COL_DEPENDENCIES', sortable: true },
  { key: 'dependents', labelKey: 'MODULE_ADMIN_COL_DEPENDENTS', sortable: true },
  { key: 'platforms', labelKey: 'MODULE_ADMIN_COL_PLATFORMS', sortable: true },
  { key: 'order', labelKey: 'MODULE_ADMIN_COL_ORDER', sortable: true, align: 'right' },
  { key: 'updated', labelKey: 'MODULE_ADMIN_COL_UPDATED', sortable: true },
  { key: 'actions', labelKey: 'MODULE_ADMIN_COL_ACTIONS', sortable: false, align: 'right' }
];

const QUERY_OPTIONS: ModuleAdminQueryOptions = {
  columns: COLUMN_DEFS.map((column) => column.key),
  defaultVisible: ['module', 'status', 'dependencies', 'platforms', 'updated', 'actions'],
  sortFields: ['module', 'status', 'dependencies', 'dependents', 'platforms', 'order', 'updated'],
  defaultSortField: 'order',
  allowedDrawers: ['toggle', 'detail', 'filters', 'toggle.detail'],
  pinnedColumns: ['actions']
};

const DEFAULT_QUERY: ModuleAdminQueryState = {
  q: '',
  status: 'ALL',
  platform: 'ALL',
  sortField: 'order',
  sortDirection: 'asc',
  page: 0,
  size: 100,
  visibleColumns: normalizeModuleAdminVisibleColumns(null, COLUMN_DEFS.map((column) => column.key), QUERY_OPTIONS),
  columnOrder: normalizeModuleAdminColumnOrder(null, QUERY_OPTIONS),
  drawer: null,
  moduleKey: null
};

const MOBILE_COLUMNS = ['module', 'status', 'actions'];

/** DES-UI-S13-005 §5.6 — core-settings modules working-context memory. */
interface SettingsModulesMemory {
  status?: string;
  platform?: string;
  size?: number;
  visibleColumns?: string[];
  columnOrder?: string[];
}

const MODULE_ADMIN_DEFAULT_ORDER = normalizeModuleAdminColumnOrder(null, QUERY_OPTIONS);
const MODULE_ADMIN_DEFAULT_VISIBLE = normalizeModuleAdminVisibleColumns(
  null,
  MODULE_ADMIN_DEFAULT_ORDER,
  QUERY_OPTIONS,
);

@Component({
  selector: 'app-module-admin',
  standalone: true,
  imports: [
    CommonModule,
    TranslatePipe,
    TableComponent,
    TableColumnsComponent,
    PaginationComponent,
    BadgeComponent,
    DrawerComponent,
    SharpButtonComponent,
    SharpInputComponent,
    SharpSelectComponent,
    SkeletonTableComponent,
    IconComponent
  ,
    FilterFieldComponent,
    FilterToolbarComponent,
    FormActionsComponent,
    FormGridComponent,
    PageHeaderComponent,
    SkeletonComponent
  ],
  templateUrl: './module-admin.component.html'
})
export class ModuleAdminComponent implements OnInit {
  private service = inject(ModuleAdminService);
  private moduleHost = inject(ModuleHostService);
  private i18n = inject(I18nService);
  private auth = inject(AuthService);
  private contextMenu = inject(ContextMenuService);
  private route = inject(ActivatedRoute);
  private router = inject(Router);
  private destroyRef = inject(DestroyRef);

  readonly sizeSm = SizeVariant.SM;
  readonly variantPrimary = ColorVariant.PRIMARY;
  readonly variantSecondary = ColorVariant.SECONDARY;
  readonly variantDanger = ColorVariant.DANGER;

  readonly loading = signal<boolean>(true);
  readonly loadError = signal<string>('');
  readonly forbidden = signal<boolean>(false);
  readonly moduleList = signal<TenantModuleAdmin[]>([]);
  readonly query = signal<ModuleAdminQueryState>({ ...DEFAULT_QUERY, visibleColumns: [...DEFAULT_QUERY.visibleColumns], columnOrder: [...DEFAULT_QUERY.columnOrder] });
  readonly searchInput = signal<string>('');
  readonly saving = signal<boolean>(false);
  readonly drawerError = signal<string>('');
  readonly toastMessage = signal<string>('');
  readonly toastKind = signal<'success' | 'error'>('success');
  readonly isMobile = signal<boolean>(false);

  private searchTimer: ReturnType<typeof setTimeout> | null = null;
  private loaded = false;
  private hydratedFromMemory = false;
  private readonly mediaQuery = typeof window !== 'undefined' && typeof window.matchMedia === 'function'
    ? window.matchMedia('(max-width: 767px)')
    : null;

  readonly columnDefs = COLUMN_DEFS;
  readonly statusActive = TenantModuleStatus.ACTIVE;
  readonly pageSizeNumbers: number[] = [...MODULE_ADMIN_PAGE_SIZES];
  readonly pageSizeOptions: SelectOption[] = MODULE_ADMIN_PAGE_SIZES.map((size) => ({
    value: String(size),
    label: String(size)
  }));

  readonly statusOptions: SelectOption[] = [
    { value: 'ALL', labelKey: 'MODULE_ADMIN_FILTER_STATUS_ALL' },
    { value: TenantModuleStatus.ACTIVE, labelKey: 'MODULE_ADMIN_STATUS_ACTIVE' },
    { value: TenantModuleStatus.INACTIVE, labelKey: 'MODULE_ADMIN_STATUS_INACTIVE' }
  ];

  readonly platformOptions: SelectOption[] = [
    { value: 'ALL', labelKey: 'MODULE_ADMIN_FILTER_PLATFORM_ALL' },
    { value: 'desktop', labelKey: 'MODULE_ADMIN_PLATFORM_DESKTOP' },
    { value: 'mobile', labelKey: 'MODULE_ADMIN_PLATFORM_MOBILE' }
  ];

  readonly canManage = computed(() => this.auth.hasPermission('core:module:manage') !== false);
  readonly lockedColumns = ['actions'];

  constructor() {
    this.isMobile.set(this.mediaQuery?.matches ?? false);
    const onChange = (event: MediaQueryListEvent) => this.isMobile.set(event.matches);
    this.mediaQuery?.addEventListener('change', onChange);
    this.destroyRef.onDestroy(() => {
      this.mediaQuery?.removeEventListener('change', onChange);
      if (this.searchTimer) {
        clearTimeout(this.searchTimer);
      }
    });
  }

  ngOnInit(): void {
    this.route.queryParamMap
      .pipe(takeUntilDestroyed(this.destroyRef))
      .subscribe((params) => {
        if (!this.hydratedFromMemory) {
          this.hydratedFromMemory = true;
          const hydratePatch = this.buildHydrationPatch(params);
          if (Object.keys(hydratePatch).length) {
            // Apply the remembered safe defaults with replace (no history entry)
            // before the first load; the subscription then parses the merged URL.
            this.updateQuery(hydratePatch, true);
            return;
          }
        }
        const parsed = parseModuleAdminQuery(params, QUERY_OPTIONS);
        const previous = this.query();
        const drawerChanged = previous.drawer !== parsed.drawer || previous.moduleKey !== parsed.moduleKey;
        this.query.set(parsed);
        this.searchInput.set(parsed.q);
        if (drawerChanged) {
          this.drawerError.set('');
        }
        this.syncMemoryFromQuery(params, parsed);
        if (!this.loaded) {
          this.loaded = true;
          this.load();
        }
      });
  }

  // ---------------------- working-context memory ----------------------

  private settingsIdentity(): { scope: 'core-settings'; tenantId: string; userId: string } | null {
    const user = this.auth.user();
    const tenantId = user?.tenant_id;
    const userId = user?.user_id ?? user?.id;
    if (!isValidWorkingContextId(tenantId) || !isValidWorkingContextId(userId)) {
      return null;
    }
    return { scope: 'core-settings', tenantId, userId };
  }

  private sanitizeModuleTokens(raw: unknown): string[] | undefined {
    if (!Array.isArray(raw)) {
      return undefined;
    }
    const allowed = new Set(QUERY_OPTIONS.columns);
    const tokens: string[] = [];
    for (const value of raw) {
      if (typeof value !== 'string') {
        continue;
      }
      if (isSafeWorkingToken(value, 32) && /^[a-z0-9_]{1,32}$/.test(value) && allowed.has(value) && !tokens.includes(value)) {
        tokens.push(value);
      }
      if (tokens.length >= 32) {
        break;
      }
    }
    return tokens.length ? tokens : undefined;
  }

  private sanitizeModulesMemory(raw: unknown): SettingsModulesMemory | null {
    if (!raw || typeof raw !== 'object' || Array.isArray(raw)) {
      return null;
    }
    const record = raw as Record<string, unknown>;
    const result: SettingsModulesMemory = {};
    const status = record['status'];
    if (status === TenantModuleStatus.ACTIVE || status === TenantModuleStatus.INACTIVE) {
      result.status = String(status);
    }
    const platform = record['platform'];
    if (platform === 'desktop' || platform === 'mobile') {
      result.platform = platform;
    }
    const size = record['size'];
    if (typeof size === 'number' && (MODULE_ADMIN_PAGE_SIZES as readonly number[]).includes(size) && size !== 100) {
      result.size = size;
    }
    const visibleColumns = this.sanitizeModuleTokens(record['visibleColumns']);
    if (visibleColumns) {
      result.visibleColumns = visibleColumns;
    }
    const columnOrder = this.sanitizeModuleTokens(record['columnOrder']);
    if (columnOrder) {
      result.columnOrder = columnOrder;
    }
    return result;
  }

  private readModulesMemory(): SettingsModulesMemory {
    const identity = this.settingsIdentity();
    if (!identity) {
      return {};
    }
    return readWorkingContextSection(identity, 'modules', (raw) => this.sanitizeModulesMemory(raw)) ?? {};
  }

  private updateModulesMemory(mutator: (state: SettingsModulesMemory) => SettingsModulesMemory): void {
    const identity = this.settingsIdentity();
    if (!identity) {
      return;
    }
    const current = this.readModulesMemory();
    const next = this.sanitizeModulesMemory(mutator({ ...current })) ?? {};
    writeWorkingContextSection(identity, 'modules', next, (raw) => this.sanitizeModulesMemory(raw));
  }

  private clearModulesMemory(field: keyof SettingsModulesMemory): void {
    this.updateModulesMemory((state) => {
      delete state[field];
      return state;
    });
  }

  private buildHydrationPatch(params: ParamMap): Record<string, string | null> {
    const memory = this.readModulesMemory();
    const patch: Record<string, string | null> = {};
    if (!params.has('status') && memory.status) {
      patch['status'] = memory.status;
    }
    if (!params.has('platform') && memory.platform) {
      patch['platform'] = memory.platform;
    }
    if (!params.has('size') && memory.size && memory.size !== 100) {
      patch['size'] = String(memory.size);
    }
    if (!params.has('cols') && memory.visibleColumns?.length) {
      const normalizedOrder = normalizeModuleAdminColumnOrder(
        memory.columnOrder?.join(',') ?? params.get('colOrder'),
        QUERY_OPTIONS,
      );
      const visible = normalizeModuleAdminVisibleColumns(
        memory.visibleColumns.join(','),
        normalizedOrder,
        QUERY_OPTIONS,
      );
      if (visible.join(',') !== MODULE_ADMIN_DEFAULT_VISIBLE.join(',')) {
        patch['cols'] = visible.join(',');
      }
    }
    if (!params.has('colOrder') && memory.columnOrder?.length) {
      const order = normalizeModuleAdminColumnOrder(memory.columnOrder.join(','), QUERY_OPTIONS);
      if (order.join(',') !== MODULE_ADMIN_DEFAULT_ORDER.join(',')) {
        patch['colOrder'] = order.join(',');
      }
    }
    return patch;
  }

  private syncMemoryFromQuery(
    params: ParamMap,
    parsed: ModuleAdminQueryState,
  ): void {
    if (parsed.status !== 'ALL') {
      this.updateModulesMemory((state) => ({ ...state, status: parsed.status }));
    } else {
      this.clearModulesMemory('status');
    }
    if (parsed.platform !== 'ALL') {
      this.updateModulesMemory((state) => ({ ...state, platform: parsed.platform }));
    } else {
      this.clearModulesMemory('platform');
    }
    if (parsed.size !== 100) {
      this.updateModulesMemory((state) => ({ ...state, size: parsed.size }));
    } else {
      this.clearModulesMemory('size');
    }
    const isDefaultVisible = parsed.visibleColumns.join(',') === MODULE_ADMIN_DEFAULT_VISIBLE.join(',');
    if (params.has('cols') && !isDefaultVisible) {
      this.updateModulesMemory((state) => ({ ...state, visibleColumns: [...parsed.visibleColumns] }));
    } else {
      this.clearModulesMemory('visibleColumns');
    }
    const isDefaultOrder = parsed.columnOrder.join(',') === MODULE_ADMIN_DEFAULT_ORDER.join(',');
    if (params.has('colOrder') && !isDefaultOrder) {
      this.updateModulesMemory((state) => ({ ...state, columnOrder: [...parsed.columnOrder] }));
    } else {
      this.clearModulesMemory('columnOrder');
    }
  }

  load(): void {
    this.loading.set(true);
    this.loadError.set('');
    this.forbidden.set(false);
    this.service.getTenantModules().subscribe({
      next: (res) => {
        this.moduleList.set(res.data?.items ?? []);
        this.loading.set(false);
      },
      error: (err) => {
        this.loading.set(false);
        const apiError = err as ApiErrorResponse | null;
        if (apiError?.code === 'IAM_PERMISSION_DENIED_FUNCTIONAL' || apiError?.code === 'FORBIDDEN') {
          this.forbidden.set(true);
        } else {
          this.loadError.set(this.errorMessage(err));
        }
      }
    });
  }

  refresh(): void {
    this.load();
  }

  private readonly moduleIndexMap = computed(() => {
    const map = new Map<string, number>();
    this.moduleList().forEach((item, index) => map.set(item.module_key, index));
    return map;
  });

  private readonly filteredAndSorted = computed<TenantModuleAdmin[]>(() => {
    const state = this.query();
    const term = state.q.trim().toLowerCase();
    const filtered = this.moduleList().filter((item) => {
      if (state.status !== 'ALL' && item.status !== state.status) {
        return false;
      }
      if (state.platform !== 'ALL' && !(item.platforms ?? []).includes(state.platform)) {
        return false;
      }
      if (!term) {
        return true;
      }
      const name = this.moduleName(item).toLowerCase();
      const description = this.i18n.t(this.descriptionKey(item)).toLowerCase();
      return item.module_key.toLowerCase().includes(term) || name.includes(term) || description.includes(term);
    });

    const direction = state.sortDirection === 'desc' ? -1 : 1;
    return [...filtered].sort((left, right) => {
      let result = 0;
      switch (state.sortField) {
        case 'module':
          result = this.moduleName(left).localeCompare(this.moduleName(right));
          break;
        case 'status':
          result = String(left.status).localeCompare(String(right.status));
          break;
        case 'dependencies':
          result = (left.dependencies?.length ?? 0) - (right.dependencies?.length ?? 0);
          break;
        case 'dependents':
          result = (left.dependents?.length ?? 0) - (right.dependents?.length ?? 0);
          break;
        case 'platforms':
          result = this.platformSortKey(left).localeCompare(this.platformSortKey(right));
          break;
        case 'order':
          result = this.orderSortValue(left) - this.orderSortValue(right);
          break;
        case 'updated':
          result = this.timeValue(left.updated_at) - this.timeValue(right.updated_at);
          break;
        default:
          result = 0;
          break;
      }
      if (result === 0) {
        result = left.module_key.localeCompare(right.module_key);
      }
      return result * direction;
    });
  });

  readonly totalItems = computed(() => this.filteredAndSorted().length);
  readonly totalPages = computed(() => Math.max(1, Math.ceil(this.totalItems() / this.query().size)));
  readonly effectivePage = computed(() => Math.min(this.query().page, Math.max(this.totalPages() - 1, 0)));
  readonly pageRows = computed(() => {
    const state = this.query();
    const start = this.effectivePage() * state.size;
    return this.filteredAndSorted().slice(start, start + state.size);
  });

  readonly desktopVisibleKeys = computed(() => this.query().visibleColumns);
  readonly effectiveVisibleKeys = computed(() => this.isMobile() ? MOBILE_COLUMNS : this.query().visibleColumns);

  readonly tableColumns = computed<TableColumn[]>(() => {
    const visible = new Set(this.effectiveVisibleKeys());
    return this.query().columnOrder
      .filter((key) => visible.has(key))
      .map((key) => {
        const definition = COLUMN_DEFS.find((column) => column.key === key);
        return {
          key,
          labelKey: definition?.labelKey ?? key,
          sortable: definition?.sortable ?? false,
          align: definition?.align
        } as TableColumn;
      });
  });

  readonly columnOptions = computed(() =>
    COLUMN_DEFS.map((column) => ({ key: column.key, labelKey: column.labelKey }))
  );
  readonly hiddenColumns = computed(() =>
    hiddenColumnsFromVisible(this.query().columnOrder, this.query().visibleColumns)
  );
  readonly sortField = computed(() => this.query().sortField);
  readonly sortDirection = computed(() => this.query().sortDirection);
  readonly statusFilter = computed(() => this.query().status);
  readonly platformFilter = computed(() => this.query().platform);
  readonly pageSizeValue = computed(() => String(this.query().size));
  readonly pageIndex = computed(() => this.effectivePage());

  readonly drawerModule = computed<TenantModuleAdmin | null>(() => {
    const key = this.query().moduleKey;
    if (!key) {
      return null;
    }
    return this.moduleList().find((item) => item.module_key === key) ?? null;
  });
  readonly toggleDrawerOpen = computed(() => {
    const drawer = this.query().drawer;
    return (drawer === 'toggle' || drawer === 'toggle.detail') && this.drawerModule() !== null;
  });
  readonly detailDrawerOpen = computed(() => {
    const drawer = this.query().drawer;
    return (drawer === 'detail' || drawer === 'toggle.detail') && this.drawerModule() !== null;
  });
  readonly stackedDetailOpen = computed(
    () => this.query().drawer === 'toggle.detail' && this.toggleDrawerOpen() && this.detailDrawerOpen()
  );
  readonly filtersDrawerOpen = computed(() => this.isMobile() && this.query().drawer === 'filters');
  readonly detailPanelId = computed(() =>
    this.toggleDrawerOpen() ? 'module-admin-drawer-detail' : 'module-admin-drawer'
  );
  readonly targetStatus = computed<TenantModuleStatus>(() =>
    this.drawerModule()?.status === TenantModuleStatus.ACTIVE
      ? TenantModuleStatus.INACTIVE
      : TenantModuleStatus.ACTIVE
  );
  readonly toggleDrawerTitle = computed(() =>
    this.i18n.t(
      this.targetStatus() === TenantModuleStatus.INACTIVE
        ? 'MODULE_ADMIN_DRAWER_TITLE_DISABLE'
        : 'MODULE_ADMIN_DRAWER_TITLE'
    )
  );
  readonly toggleDrawerDescription = computed(() => {
    const module = this.drawerModule();
    if (!module) {
      return '';
    }
    const target = this.targetStatus();
    return this.i18n.t(
      target === TenantModuleStatus.ACTIVE
        ? 'MODULE_ADMIN_DRAWER_DESC'
        : 'MODULE_ADMIN_DRAWER_DESC_DISABLE',
      { module: this.moduleName(module), status: this.statusLabel(target) }
    );
  });

  // ---------------------------------------------------------------- derived text

  dependenciesOf(module: TenantModuleAdmin): string[] {
    return module.dependencies ?? [];
  }

  dependentsOf(module: TenantModuleAdmin): string[] {
    return module.dependents ?? [];
  }

  platformsOf(module: TenantModuleAdmin): string[] {
    return (module.platforms ?? []).map((platform) => String(platform));
  }

  nameKey(module: TenantModuleAdmin): string {
    return module.name_key || this.fallbackKey(module.module_key, 'NAME');
  }

  descriptionKey(module: TenantModuleAdmin): string {
    return module.description_key || this.fallbackKey(module.module_key, 'DESCRIPTION');
  }

  moduleName(module: TenantModuleAdmin): string {
    return this.i18n.t(this.nameKey(module));
  }

  moduleDescription(module: TenantModuleAdmin): string {
    return this.i18n.t(this.descriptionKey(module));
  }

  moduleNameByKey(key: string): string {
    const found = this.moduleList().find((item) => item.module_key === key);
    return found ? this.moduleName(found) : this.i18n.t(this.fallbackKey(key, 'NAME'));
  }

  statusLabelKey(status: string): string {
    return status === TenantModuleStatus.ACTIVE
      ? 'MODULE_ADMIN_STATUS_ACTIVE'
      : 'MODULE_ADMIN_STATUS_INACTIVE';
  }

  statusLabel(status: string): string {
    return this.i18n.t(this.statusLabelKey(status));
  }

  statusVariant(status: string): ColorVariant {
    return status === TenantModuleStatus.ACTIVE ? ColorVariant.SUCCESS : ColorVariant.WARNING;
  }

  platformLabel(platform: string): string {
    if (platform === 'desktop') {
      return this.i18n.t('MODULE_ADMIN_PLATFORM_DESKTOP');
    }
    if (platform === 'mobile') {
      return this.i18n.t('MODULE_ADMIN_PLATFORM_MOBILE');
    }
    return platform;
  }

  platformsSummary(module: TenantModuleAdmin): string {
    const platforms = this.platformsOf(module);
    if (!platforms.length) {
      return this.i18n.t('MODULE_ADMIN_NONE');
    }
    return platforms.map((platform) => this.platformLabel(platform)).join(', ');
  }

  dependenciesSummary(module: TenantModuleAdmin): string {
    const keys = this.dependenciesOf(module);
    if (!keys.length) {
      return this.i18n.t('MODULE_ADMIN_NONE');
    }
    const names = keys.map((key) => this.moduleNameByKey(key));
    if (names.length <= 2) {
      return names.join(', ');
    }
    return `${names.slice(0, 2).join(', ')} ${this.i18n.t('MODULE_ADMIN_MORE_ITEMS', { count: names.length - 2 })}`;
  }

  dependenciesTooltip(module: TenantModuleAdmin): string {
    const keys = this.dependenciesOf(module);
    if (!keys.length) {
      return '';
    }
    return this.i18n.t('MODULE_ADMIN_DEPENDENCIES_TOOLTIP', {
      modules: keys.map((key) => this.moduleNameByKey(key)).join(', ')
    });
  }

  dependentsSummary(module: TenantModuleAdmin): string {
    const keys = this.dependentsOf(module);
    if (!keys.length) {
      return this.i18n.t('MODULE_ADMIN_NONE');
    }
    const names = keys.map((key) => this.moduleNameByKey(key));
    if (names.length <= 2) {
      return names.join(', ');
    }
    return `${names.slice(0, 2).join(', ')} ${this.i18n.t('MODULE_ADMIN_MORE_ITEMS', { count: names.length - 2 })}`;
  }

  dependentsTooltip(module: TenantModuleAdmin): string {
    const keys = this.dependentsOf(module);
    if (!keys.length) {
      return '';
    }
    return this.i18n.t('MODULE_ADMIN_DEPENDENTS_TOOLTIP', {
      modules: keys.map((key) => this.moduleNameByKey(key)).join(', ')
    });
  }

  orderDisplay(module: TenantModuleAdmin): number {
    if (typeof module.order === 'number') {
      return module.order;
    }
    return (this.moduleIndexMap().get(module.module_key) ?? 0) + 1;
  }

  formatUpdated(value: string | null | undefined): string {
    return formatDateTime(value, this.i18n.currentLang());
  }

  toggleActionLabelKey(module: TenantModuleAdmin): string {
    return module.status === TenantModuleStatus.ACTIVE
      ? 'MODULE_ADMIN_ACTION_DISABLE'
      : 'MODULE_ADMIN_ACTION_ENABLE';
  }

  toggleVariant(module: TenantModuleAdmin): ColorVariant {
    return module.status === TenantModuleStatus.ACTIVE ? ColorVariant.DANGER : ColorVariant.PRIMARY;
  }

  toggleDisabled(module: TenantModuleAdmin): boolean {
    if (!this.canManage()) {
      return true;
    }
    return module.status === TenantModuleStatus.ACTIVE ? !module.can_disable : !module.can_enable;
  }

  toggleTooltipKey(module: TenantModuleAdmin): string {
    if (!this.canManage()) {
      return 'MODULE_ADMIN_NO_PERMISSION';
    }
    if (module.status === TenantModuleStatus.ACTIVE) {
      return module.can_disable ? '' : 'MODULE_ADMIN_DEPENDENTS_BLOCKED';
    }
    return module.can_enable ? '' : 'MODULE_ADMIN_DEPENDENCY_BLOCKED';
  }

  toggleAriaLabel(module: TenantModuleAdmin): string {
    return `${this.i18n.t(this.toggleActionLabelKey(module))} ${this.moduleName(module)}`;
  }

  // ---------------------------------------------------------------- query updates

  private updateQuery(patch: Record<string, string | null>, replace = false): void {
    void this.router.navigate([], {
      relativeTo: this.route,
      queryParams: patch,
      queryParamsHandling: 'merge',
      replaceUrl: replace
    });
  }

  onSearchInput(value: string): void {
    this.searchInput.set(value);
    if (this.searchTimer) {
      clearTimeout(this.searchTimer);
    }
    this.searchTimer = setTimeout(() => this.commitSearch(this.searchInput()), 250);
  }

  commitSearchOnEnter(): void {
    if (this.searchTimer) {
      clearTimeout(this.searchTimer);
      this.searchTimer = null;
    }
    this.commitSearch(this.searchInput());
  }

  private commitSearch(value: string): void {
    const trimmed = value.trim().slice(0, MODULE_ADMIN_MAX_QUERY_LENGTH);
    this.searchInput.set(trimmed);
    if (trimmed === this.query().q) {
      return;
    }
    this.updateQuery({ q: trimmed || null, page: null }, true);
  }

  setStatusFilter(value: string): void {
    const next = value === TenantModuleStatus.ACTIVE || value === TenantModuleStatus.INACTIVE ? value : 'ALL';
    this.updateQuery({ status: next === 'ALL' ? null : next, page: null });
  }

  setPlatformFilter(value: string): void {
    const next = value === 'desktop' || value === 'mobile' ? value : 'ALL';
    this.updateQuery({ platform: next === 'ALL' ? null : next, page: null });
  }

  setPageSize(value: string | number): void {
    const size = Number(value);
    if (!(MODULE_ADMIN_PAGE_SIZES as readonly number[]).includes(size) || size === this.query().size) {
      return;
    }
    this.updateQuery({ size: size === 100 ? null : String(size), page: null });
  }

  onPageChange(page: number): void {
    this.updateQuery({ page: page > 0 ? String(page) : null });
  }

  onSort(event: { field: string; direction: 'asc' | 'desc' }): void {
    if (!QUERY_OPTIONS.sortFields.includes(event.field)) {
      return;
    }
    this.updateQuery({ sort: `${event.field}:${event.direction}`, page: null });
  }

  clearFilters(): void {
    this.searchInput.set('');
    this.updateQuery({ q: null, status: null, platform: null, page: null }, true);
  }

  onColumnOrderChange(order: string[]): void {
    const normalized = normalizeModuleAdminColumnOrder(order, QUERY_OPTIONS);
    const visible = normalizeModuleAdminVisibleColumns(this.query().visibleColumns, normalized, QUERY_OPTIONS);
    this.updateQuery({ colOrder: normalized.join(','), cols: visible.join(',') }, true);
  }

  onColumnHiddenChange(hidden: string[]): void {
    const order = this.query().columnOrder;
    const visibleRaw = order.filter((key) => !hidden.includes(key));
    const visible = normalizeModuleAdminVisibleColumns(visibleRaw.join(','), order, QUERY_OPTIONS);
    this.updateQuery({ cols: visible.join(','), colOrder: order.join(',') }, true);
  }

  // ------------------------------------------------------------------- drawers

  openToggleDrawer(module: TenantModuleAdmin): void {
    this.drawerError.set('');
    this.updateQuery({ drawer: 'toggle', module: module.module_key });
  }

  openDetailDrawer(module: TenantModuleAdmin): void {
    this.drawerError.set('');
    const drawer: ModuleAdminDrawerMode = this.toggleDrawerOpen() ? 'toggle.detail' : 'detail';
    this.updateQuery({ drawer, module: module.module_key });
  }

  closeToggleDrawer(): void {
    this.drawerError.set('');
    this.updateQuery({ drawer: null, module: null });
  }

  closeDetailDrawer(): void {
    this.drawerError.set('');
    if (this.stackedDetailOpen()) {
      this.updateQuery({ drawer: 'toggle' });
      return;
    }
    this.updateQuery({ drawer: null, module: null });
  }

  openFiltersDrawer(): void {
    this.updateQuery({ drawer: 'filters', module: null });
  }

  closeFiltersDrawer(): void {
    this.updateQuery({ drawer: null });
  }

  confirmToggle(): void {
    const module = this.drawerModule();
    if (!module || this.saving()) {
      return;
    }
    if (!this.canManage()) {
      this.drawerError.set(this.i18n.t('MODULE_ADMIN_NO_PERMISSION'));
      return;
    }
    const target = this.targetStatus();
    this.saving.set(true);
    this.drawerError.set('');
    this.service
      .updateTenantModule(module.module_key, { status: target, expected_version: module.row_version })
      .subscribe({
        next: (res) => {
          this.saving.set(false);
          const successKey = target === TenantModuleStatus.ACTIVE
            ? 'MODULE_ADMIN_SUCCESS_ENABLED'
            : 'MODULE_ADMIN_SUCCESS_DISABLED';
          this.showToast(this.i18n.t(successKey, { module: this.moduleName(module) }), 'success');
          this.patchModuleInList(module.module_key, res.data, target);
          this.updateQuery({ drawer: null, module: null });
          this.load();
          void this.moduleHost.refreshManifest(true);
        },
        error: (err) => {
          this.saving.set(false);
          const apiError = err as ApiErrorResponse | null;
          if (apiError?.code === 'MODULE_STATUS_CONFLICT') {
            this.load();
          }
          this.drawerError.set(this.errorMessage(err));
        }
      });
  }

  private patchModuleInList(
    moduleKey: string,
    response: { status?: TenantModuleStatus | string; row_version?: number; updated_at?: string | null } | undefined,
    target: TenantModuleStatus
  ): void {
    const nextStatus = target;
    this.moduleList.update((list) =>
      list.map((item) =>
        item.module_key === moduleKey
          ? {
              ...item,
              status: nextStatus,
              enabled: nextStatus === TenantModuleStatus.ACTIVE,
              row_version: response?.row_version ?? item.row_version,
              updated_at: response?.updated_at ?? item.updated_at
            }
          : item
      )
    );
  }

  dismissToast(): void {
    this.toastMessage.set('');
  }

  private showToast(message: string, kind: 'success' | 'error'): void {
    this.toastKind.set(kind);
    this.toastMessage.set(message);
  }

  // -------------------------------------------------------------- context menu

  readonly rowContextMenu = (module: TenantModuleAdmin): ContextMenuItem[] => {
    const manage = this.canManage();
    const active = module.status === TenantModuleStatus.ACTIVE;
    const enableDisabled = !manage || active || !module.can_enable;
    const disableDisabled = !manage || !active || !module.can_disable;
    return [
      {
        id: 'module-admin-context-menu-enable',
        labelKey: 'MODULE_ADMIN_CTX_ENABLE',
        icon: IconName.CHECK_CIRCLE,
        disabled: enableDisabled,
        disabledReasonKey: this.enableDisabledReason(module, manage),
        action: () => this.openToggleDrawer(module)
      },
      {
        id: 'module-admin-context-menu-disable',
        labelKey: 'MODULE_ADMIN_CTX_DISABLE',
        icon: IconName.MINUS,
        disabled: disableDisabled,
        disabledReasonKey: this.disableDisabledReason(module, manage),
        danger: active && !disableDisabled,
        action: () => this.openToggleDrawer(module)
      },
      {
        id: 'module-admin-context-menu-detail',
        labelKey: 'MODULE_ADMIN_CTX_VIEW_DETAIL',
        icon: IconName.EYE,
        action: () => this.openDetailDrawer(module)
      },
      {
        id: 'module-admin-context-menu-copy',
        labelKey: 'MODULE_ADMIN_CTX_COPY_KEY',
        icon: IconName.COPY,
        action: () => this.copyModuleKey(module.module_key)
      },
      {
        id: 'module-admin-context-menu-refresh',
        labelKey: 'MODULE_ADMIN_CTX_REFRESH',
        icon: IconName.REFRESH,
        action: () => this.refresh()
      }
    ];
  };

  private enableDisabledReason(module: TenantModuleAdmin, manage: boolean): string | undefined {
    if (!manage) {
      return 'MODULE_ADMIN_NO_PERMISSION';
    }
    if (module.status === TenantModuleStatus.ACTIVE) {
      return undefined;
    }
    return module.can_enable ? undefined : 'MODULE_ADMIN_DEPENDENCY_BLOCKED';
  }

  private disableDisabledReason(module: TenantModuleAdmin, manage: boolean): string | undefined {
    if (!manage) {
      return 'MODULE_ADMIN_NO_PERMISSION';
    }
    if (module.status !== TenantModuleStatus.ACTIVE) {
      return undefined;
    }
    return module.can_disable ? undefined : 'MODULE_ADMIN_DEPENDENTS_BLOCKED';
  }

  openRowMenu(event: Event, module: TenantModuleAdmin): void {
    const trigger = event.currentTarget instanceof HTMLElement ? event.currentTarget : null;
    const rect = trigger?.getBoundingClientRect();
    this.contextMenu.open({
      x: rect ? rect.left : 0,
      y: rect ? rect.bottom : 0,
      items: this.rowContextMenu(module),
      ariaLabelKey: 'MODULE_ADMIN_CTX_MENU',
      panelId: 'module-admin-context-menu',
      trigger,
      sheet: this.isMobile()
    });
  }

  copyModuleKey(moduleKey: string): void {
    const showCopied = () => this.showToast(this.i18n.t('MODULE_ADMIN_COPIED', { module: moduleKey }), 'success');
    const showFailed = () => this.showToast(this.i18n.t('MODULE_ADMIN_COPY_FAILED'), 'error');
    if (typeof navigator !== 'undefined' && navigator.clipboard?.writeText) {
      navigator.clipboard.writeText(moduleKey).then(showCopied, () => this.fallbackCopy(moduleKey, showCopied, showFailed));
      return;
    }
    this.fallbackCopy(moduleKey, showCopied, showFailed);
  }

  private fallbackCopy(moduleKey: string, onSuccess: () => void, onFailure: () => void): void {
    if (typeof document === 'undefined') {
      onFailure();
      return;
    }
    try {
      const textarea = document.createElement('textarea');
      textarea.value = moduleKey;
      textarea.setAttribute('readonly', '');
      textarea.style.position = 'fixed';
      textarea.style.opacity = '0';
      document.body.appendChild(textarea);
      textarea.select();
      const copied = typeof document.execCommand === 'function' ? document.execCommand('copy') : false;
      document.body.removeChild(textarea);
      if (copied) {
        onSuccess();
      } else {
        onFailure();
      }
    } catch {
      onFailure();
    }
  }

  // ------------------------------------------------------------------ helpers

  private errorMessage(err: unknown): string {
    const apiError = err as ApiErrorResponse | null;
    const code = apiError?.code || 'INTERNAL_SERVER_ERROR';
    const rawParams = (apiError?.params ?? {}) as Record<string, unknown>;
    const fieldParams = (apiError?.errors?.[0]?.params ?? {}) as Record<string, unknown>;
    const params: Record<string, unknown> = { ...fieldParams, ...rawParams };
    if (typeof params['module'] !== 'string' && typeof params['module_key'] === 'string') {
      params['module'] = params['module_key'];
    }
    if (Array.isArray(params['missing'])) {
      params['missing'] = this.formatModuleKeys(params['missing'] as string[]);
    }
    if (Array.isArray(params['dependents'])) {
      params['dependents'] = this.formatModuleKeys(params['dependents'] as string[]);
    }
    if (typeof params['module'] === 'string') {
      params['module'] = this.moduleNameByKey(params['module']);
    }
    const message = this.i18n.t(code, params);
    if (message === code) {
      return this.i18n.t('INTERNAL_SERVER_ERROR');
    }
    return message;
  }

  private formatModuleKeys(keys: string[]): string {
    return keys.map((key) => this.moduleNameByKey(key)).join(', ');
  }

  private fallbackKey(moduleKey: string, suffix: 'NAME' | 'DESCRIPTION'): string {
    return `MODULE_${moduleKey.toUpperCase().replace(/-/g, '_')}_${suffix}`;
  }

  private platformSortKey(module: TenantModuleAdmin): string {
    return this.platformsOf(module).join(',');
  }

  private orderSortValue(module: TenantModuleAdmin): number {
    if (typeof module.order === 'number') {
      return module.order;
    }
    return this.moduleIndexMap().get(module.module_key) ?? 0;
  }

  private timeValue(value: string | null | undefined): number {
    if (!value) {
      return 0;
    }
    const parsed = Date.parse(value);
    return Number.isFinite(parsed) ? parsed : 0;
  }
}
