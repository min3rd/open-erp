import { CommonModule } from '@angular/common';
import { Component, DestroyRef, OnInit, computed, inject, signal } from '@angular/core';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { ActivatedRoute, Router } from '@angular/router';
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
  TranslatePipe,
  formatDateTime
,
  FilterFieldComponent,
  FilterToolbarComponent,
  FormActionsComponent,
  FormGridComponent,
  PageHeaderComponent,
  SkeletonComponent
} from '@shared';

import { ModuleAdminService, PlatformModuleSummary } from '../../../core/services/module-admin.service';
import {
  MODULE_ADMIN_MAX_QUERY_LENGTH,
  MODULE_ADMIN_PAGE_SIZES,
  ModuleAdminQueryOptions,
  ModuleAdminQueryState,
  hiddenColumnsFromVisible,
  normalizeModuleAdminColumnOrder,
  normalizeModuleAdminVisibleColumns,
  parseModuleAdminQuery
} from '../../settings/modules/module-admin-query';

interface PlatformModuleColumnDef {
  key: string;
  labelKey: string;
  sortable: boolean;
  align?: 'right' | 'center';
}

const COLUMN_DEFS: readonly PlatformModuleColumnDef[] = [
  { key: 'module', labelKey: 'MODULE_ADMIN_COL_MODULE', sortable: true },
  { key: 'version', labelKey: 'MODULE_ADMIN_COL_VERSION', sortable: true },
  { key: 'dependencies', labelKey: 'MODULE_ADMIN_COL_DEPENDENCIES', sortable: true },
  { key: 'platforms', labelKey: 'MODULE_ADMIN_COL_PLATFORMS', sortable: true },
  { key: 'order', labelKey: 'MODULE_ADMIN_COL_ORDER', sortable: true, align: 'right' },
  { key: 'default_enabled', labelKey: 'MODULE_ADMIN_DEFAULT_ENABLED', sortable: true },
  { key: 'actions', labelKey: 'MODULE_ADMIN_COL_ACTIONS', sortable: false, align: 'right' }
];

const ALL_COLUMNS = COLUMN_DEFS.map((column) => column.key);

const QUERY_OPTIONS: ModuleAdminQueryOptions = {
  columns: ALL_COLUMNS,
  defaultVisible: ALL_COLUMNS,
  sortFields: ['module', 'version', 'dependencies', 'platforms', 'order', 'default_enabled'],
  defaultSortField: 'order',
  allowedDrawers: ['detail', 'filters'],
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
  visibleColumns: [...ALL_COLUMNS],
  columnOrder: [...ALL_COLUMNS],
  drawer: null,
  moduleKey: null
};

const MOBILE_COLUMNS = ['module', 'platforms', 'actions'];

@Component({
  selector: 'app-platform-module-admin',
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
  templateUrl: './platform-module-admin.component.html'
})
export class PlatformModuleAdminComponent implements OnInit {
  private service = inject(ModuleAdminService);
  private i18n = inject(I18nService);
  private contextMenu = inject(ContextMenuService);
  private route = inject(ActivatedRoute);
  private router = inject(Router);
  private destroyRef = inject(DestroyRef);

  readonly sizeSm = SizeVariant.SM;
  readonly variantPrimary = ColorVariant.PRIMARY;
  readonly variantSecondary = ColorVariant.SECONDARY;
  readonly variantSuccess = ColorVariant.SUCCESS;
  readonly variantDefault = ColorVariant.DEFAULT;

  readonly loading = signal<boolean>(true);
  readonly loadError = signal<string>('');
  readonly modules = signal<PlatformModuleSummary[]>([]);
  readonly query = signal<ModuleAdminQueryState>({
    ...DEFAULT_QUERY,
    visibleColumns: [...DEFAULT_QUERY.visibleColumns],
    columnOrder: [...DEFAULT_QUERY.columnOrder]
  });
  readonly searchInput = signal<string>('');
  readonly toastMessage = signal<string>('');
  readonly isMobile = signal<boolean>(false);

  readonly lockedColumns = ['actions'];
  readonly pageSizeNumbers: number[] = [...MODULE_ADMIN_PAGE_SIZES];
  readonly pageSizeOptions: SelectOption[] = MODULE_ADMIN_PAGE_SIZES.map((size) => ({
    value: String(size),
    label: String(size)
  }));
  readonly platformOptions: SelectOption[] = [
    { value: 'ALL', labelKey: 'MODULE_ADMIN_FILTER_PLATFORM_ALL' },
    { value: 'desktop', labelKey: 'MODULE_ADMIN_PLATFORM_DESKTOP' },
    { value: 'mobile', labelKey: 'MODULE_ADMIN_PLATFORM_MOBILE' }
  ];

  private searchTimer: ReturnType<typeof setTimeout> | null = null;
  private loaded = false;
  private readonly mediaQuery = typeof window !== 'undefined' && typeof window.matchMedia === 'function'
    ? window.matchMedia('(max-width: 767px)')
    : null;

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
        const parsed = parseModuleAdminQuery(params, QUERY_OPTIONS);
        this.query.set(parsed);
        this.searchInput.set(parsed.q);
        if (!this.loaded) {
          this.loaded = true;
          this.load();
        }
      });
  }

  load(): void {
    this.loading.set(true);
    this.loadError.set('');
    this.service.getPlatformModules().subscribe({
      next: (res) => {
        this.modules.set(res.data?.items ?? []);
        this.loading.set(false);
      },
      error: (err) => {
        this.loading.set(false);
        this.loadError.set(this.errorMessage(err));
      }
    });
  }

  refresh(): void {
    this.load();
  }

  private readonly moduleIndexMap = computed(() => {
    const map = new Map<string, number>();
    this.modules().forEach((item, index) => map.set(item.module_key, index));
    return map;
  });

  private readonly filteredAndSorted = computed<PlatformModuleSummary[]>(() => {
    const state = this.query();
    const term = state.q.trim().toLowerCase();
    const filtered = this.modules().filter((item) => {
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
        case 'version':
          result = String(left.version ?? '').localeCompare(String(right.version ?? ''));
          break;
        case 'dependencies':
          result = (left.dependencies?.length ?? 0) - (right.dependencies?.length ?? 0);
          break;
        case 'platforms':
          result = this.platformSortKey(left).localeCompare(this.platformSortKey(right));
          break;
        case 'order':
          result = (left.order ?? 0) - (right.order ?? 0);
          break;
        case 'default_enabled':
          result = Number(Boolean(left.default_enabled)) - Number(Boolean(right.default_enabled));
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
  readonly platformFilter = computed(() => this.query().platform);
  readonly pageSizeValue = computed(() => String(this.query().size));
  readonly pageIndex = computed(() => this.effectivePage());
  readonly drawerOpen = computed(() => this.query().drawer === 'detail' && this.drawerModule() !== null);
  readonly filtersDrawerOpen = computed(() => this.isMobile() && this.query().drawer === 'filters');

  readonly drawerModule = computed<PlatformModuleSummary | null>(() => {
    const key = this.query().moduleKey;
    if (!key) {
      return null;
    }
    return this.modules().find((item) => item.module_key === key) ?? null;
  });

  dependenciesOf(module: PlatformModuleSummary): string[] {
    return module.dependencies ?? [];
  }

  platformsOf(module: PlatformModuleSummary): string[] {
    return (module.platforms ?? []).map((platform) => String(platform));
  }

  nameKey(module: PlatformModuleSummary): string {
    return module.name_key || this.fallbackKey(module.module_key, 'NAME');
  }

  descriptionKey(module: PlatformModuleSummary): string {
    return module.description_key || this.fallbackKey(module.module_key, 'DESCRIPTION');
  }

  moduleName(module: PlatformModuleSummary): string {
    return this.i18n.t(this.nameKey(module));
  }

  moduleDescription(module: PlatformModuleSummary): string {
    return this.i18n.t(this.descriptionKey(module));
  }

  moduleNameByKey(key: string): string {
    const found = this.modules().find((item) => item.module_key === key);
    return found ? this.moduleName(found) : this.i18n.t(this.fallbackKey(key, 'NAME'));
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

  platformsSummary(module: PlatformModuleSummary): string {
    const platforms = this.platformsOf(module);
    if (!platforms.length) {
      return this.i18n.t('MODULE_ADMIN_NONE');
    }
    return platforms.map((platform) => this.platformLabel(platform)).join(', ');
  }

  dependenciesSummary(module: PlatformModuleSummary): string {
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

  dependenciesTooltip(module: PlatformModuleSummary): string {
    const keys = this.dependenciesOf(module);
    if (!keys.length) {
      return '';
    }
    return this.i18n.t('MODULE_ADMIN_DEPENDENCIES_TOOLTIP', {
      modules: keys.map((key) => this.moduleNameByKey(key)).join(', ')
    });
  }

  formatUpdated(value: string | null | undefined): string {
    return formatDateTime(value, this.i18n.currentLang());
  }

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
    this.updateQuery({ q: null, platform: null, page: null }, true);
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

  openDetailDrawer(module: PlatformModuleSummary): void {
    this.updateQuery({ drawer: 'detail', module: module.module_key });
  }

  closeDetailDrawer(): void {
    this.updateQuery({ drawer: null, module: null });
  }

  openFiltersDrawer(): void {
    this.updateQuery({ drawer: 'filters', module: null });
  }

  closeFiltersDrawer(): void {
    this.updateQuery({ drawer: null });
  }

  dismissToast(): void {
    this.toastMessage.set('');
  }

  readonly rowContextMenu = (module: PlatformModuleSummary): ContextMenuItem[] => [
    {
      id: 'platform-modules-context-menu-detail',
      labelKey: 'MODULE_ADMIN_CTX_VIEW_DETAIL',
      icon: IconName.EYE,
      action: () => this.openDetailDrawer(module)
    },
    {
      id: 'platform-modules-context-menu-copy',
      labelKey: 'MODULE_ADMIN_CTX_COPY_KEY',
      icon: IconName.COPY,
      action: () => this.copyModuleKey(module.module_key)
    },
    {
      id: 'platform-modules-context-menu-refresh',
      labelKey: 'MODULE_ADMIN_CTX_REFRESH',
      icon: IconName.REFRESH,
      action: () => this.refresh()
    }
  ];

  openRowMenu(event: Event, module: PlatformModuleSummary): void {
    const trigger = event.currentTarget instanceof HTMLElement ? event.currentTarget : null;
    const rect = trigger?.getBoundingClientRect();
    this.contextMenu.open({
      x: rect ? rect.left : 0,
      y: rect ? rect.bottom : 0,
      items: this.rowContextMenu(module),
      ariaLabelKey: 'MODULE_ADMIN_CTX_MENU',
      panelId: 'platform-modules-context-menu',
      trigger,
      sheet: this.isMobile()
    });
  }

  copyModuleKey(moduleKey: string): void {
    const showCopied = () => {
      this.toastMessage.set(this.i18n.t('MODULE_ADMIN_COPIED', { module: moduleKey }));
    };
    const showFailed = () => {
      this.toastMessage.set(this.i18n.t('MODULE_ADMIN_COPY_FAILED'));
    };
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
      params['missing'] = this.formatModuleKeyList(params['missing'] as string[]);
    }
    if (Array.isArray(params['dependents'])) {
      params['dependents'] = this.formatModuleKeyList(params['dependents'] as string[]);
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

  private formatModuleKeyList(keys: string[]): string {
    return keys.map((key) => this.moduleNameByKey(key)).join(', ');
  }

  private fallbackKey(moduleKey: string, suffix: 'NAME' | 'DESCRIPTION'): string {
    return `MODULE_${moduleKey.toUpperCase().replace(/-/g, '_')}_${suffix}`;
  }

  private platformSortKey(module: PlatformModuleSummary): string {
    return this.platformsOf(module).join(',');
  }
}
