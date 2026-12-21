import { CommonModule } from '@angular/common';
import {
  Component,
  DestroyRef,
  OnChanges,
  OnInit,
  SimpleChanges,
  computed,
  inject,
  input,
  signal
} from '@angular/core';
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
  ModuleKey,
  SelectOption,
  SharpButtonComponent,
  SharpSelectComponent,
  SizeVariant,
  TableColumn,
  TableComponent,
  TenantModuleStatus,
  TranslatePipe,
  isModuleKey
,
  FilterFieldComponent,
  FilterToolbarComponent,
  FormActionsComponent
} from '@shared';

import { AuthService } from '../../../core/services/auth.service';
import { ModuleAdminService, TenantModuleAdmin } from '../../../core/services/module-admin.service';

type SwitchStatusFilter = 'ALL' | 'ACTIVE' | 'INACTIVE';
type SwitchDrawerMode = 'toggle' | 'detail' | null;

@Component({
  selector: 'app-module-switch-list',
  standalone: true,
  imports: [
    CommonModule,
    TranslatePipe,
    TableComponent,
    BadgeComponent,
    DrawerComponent,
    SharpButtonComponent,
    SharpSelectComponent,
    IconComponent
  ,
    FilterFieldComponent,
    FilterToolbarComponent,
    FormActionsComponent
  ],
  templateUrl: './module-switch-list.component.html'
})
export class PlatformTenantModuleSwitchListComponent implements OnInit, OnChanges {
  private service = inject(ModuleAdminService);
  private i18n = inject(I18nService);
  private auth = inject(AuthService);
  private contextMenu = inject(ContextMenuService);
  private route = inject(ActivatedRoute);
  private router = inject(Router);
  private destroyRef = inject(DestroyRef);

  readonly sizeSm = SizeVariant.SM;
  readonly variantPrimary = ColorVariant.PRIMARY;
  readonly variantSecondary = ColorVariant.SECONDARY;

  tenantId = input<string>('');

  readonly loading = signal<boolean>(true);
  readonly loadError = signal<string>('');
  readonly modules = signal<TenantModuleAdmin[]>([]);
  readonly statusFilter = signal<SwitchStatusFilter>('ALL');
  readonly drawerMode = signal<SwitchDrawerMode>(null);
  readonly moduleKey = signal<ModuleKey | null>(null);
  readonly saving = signal<boolean>(false);
  readonly drawerError = signal<string>('');
  readonly toastMessage = signal<string>('');
  readonly isMobile = signal<boolean>(false);

  readonly columns: TableColumn[] = [
    { key: 'module', labelKey: 'MODULE_ADMIN_COL_MODULE' },
    { key: 'status', labelKey: 'MODULE_ADMIN_COL_STATUS' },
    { key: 'actions', labelKey: 'MODULE_ADMIN_COL_ACTIONS', align: 'right' }
  ];

  readonly statusOptions: SelectOption[] = [
    { value: 'ALL', labelKey: 'MODULE_ADMIN_FILTER_STATUS_ALL' },
    { value: TenantModuleStatus.ACTIVE, labelKey: 'MODULE_ADMIN_STATUS_ACTIVE' },
    { value: TenantModuleStatus.INACTIVE, labelKey: 'MODULE_ADMIN_STATUS_INACTIVE' }
  ];

  readonly canManage = computed(() => this.auth.isPlatformSuperAdmin());

  private loadedTenantId = '';
  private readonly mediaQuery = typeof window !== 'undefined' && typeof window.matchMedia === 'function'
    ? window.matchMedia('(max-width: 767px)')
    : null;

  constructor() {
    this.isMobile.set(this.mediaQuery?.matches ?? false);
    const onChange = (event: MediaQueryListEvent) => this.isMobile.set(event.matches);
    this.mediaQuery?.addEventListener('change', onChange);
    this.destroyRef.onDestroy(() => {
      this.mediaQuery?.removeEventListener('change', onChange);
    });
  }

  ngOnChanges(changes: SimpleChanges): void {
    if (changes['tenantId']) {
      this.maybeLoad();
    }
  }

  ngOnInit(): void {
    this.route.queryParamMap
      .pipe(takeUntilDestroyed(this.destroyRef))
      .subscribe((params) => {
        const statusRaw = (params.get('moduleStatus') ?? 'ALL').toUpperCase();
        this.statusFilter.set(
          statusRaw === 'ACTIVE' || statusRaw === 'INACTIVE' ? statusRaw : 'ALL'
        );
        const drawerRaw = (params.get('moduleDrawer') ?? '').trim().toLowerCase();
        let drawer: SwitchDrawerMode =
          drawerRaw === 'toggle' || drawerRaw === 'detail' ? drawerRaw : null;
        const keyRaw = (params.get('moduleKey') ?? '').trim();
        const key: ModuleKey | null = isModuleKey(keyRaw) ? keyRaw : null;
        if (!key) {
          drawer = null;
        }
        const previous = `${this.drawerMode()}|${this.moduleKey() ?? ''}`;
        const next = `${drawer ?? ''}|${drawer && key ? key : ''}`;
        this.drawerMode.set(drawer);
        this.moduleKey.set(drawer ? key : null);
        if (previous !== next) {
          this.drawerError.set('');
        }
      });
    this.maybeLoad();
  }

  private maybeLoad(): void {
    const id = this.tenantId();
    if (!id || id === this.loadedTenantId) {
      return;
    }
    this.loadedTenantId = id;
    this.load();
  }

  load(): void {
    const id = this.tenantId();
    if (!id) {
      this.loading.set(false);
      return;
    }
    this.loading.set(true);
    this.loadError.set('');
    this.service.getPlatformTenantModules(id).subscribe({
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

  readonly filteredModules = computed<TenantModuleAdmin[]>(() => {
    const status = this.statusFilter();
    if (status === 'ALL') {
      return this.modules();
    }
    return this.modules().filter((module) => module.status === status);
  });

  readonly drawerModule = computed<TenantModuleAdmin | null>(() => {
    const key = this.moduleKey();
    if (!key) {
      return null;
    }
    return this.modules().find((module) => module.module_key === key) ?? null;
  });

  readonly toggleDrawerOpen = computed(
    () => this.drawerMode() === 'toggle' && this.drawerModule() !== null
  );
  readonly detailDrawerOpen = computed(
    () => this.drawerMode() === 'detail' && this.drawerModule() !== null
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

  dependenciesOf(module: TenantModuleAdmin): string[] {
    return module.dependencies ?? [];
  }

  dependentsOf(module: TenantModuleAdmin): string[] {
    return module.dependents ?? [];
  }

  moduleName(module: TenantModuleAdmin): string {
    const key = module.name_key || this.fallbackKey(module.module_key, 'NAME');
    return this.i18n.t(key);
  }

  moduleDescription(module: TenantModuleAdmin): string {
    const key = module.description_key || this.fallbackKey(module.module_key, 'DESCRIPTION');
    return this.i18n.t(key);
  }

  moduleNameByKey(key: string): string {
    const found = this.modules().find((module) => module.module_key === key);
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

  private updateModuleQuery(
    patch: { moduleStatus?: string | null; moduleDrawer?: string | null; moduleKey?: string | null },
    replace = false
  ): void {
    void this.router.navigate([], {
      relativeTo: this.route,
      queryParams: patch,
      queryParamsHandling: 'merge',
      replaceUrl: replace
    });
  }

  setStatusFilter(value: string): void {
    const next = value === TenantModuleStatus.ACTIVE || value === TenantModuleStatus.INACTIVE
      ? value
      : 'ALL';
    this.updateModuleQuery({ moduleStatus: next === 'ALL' ? null : next });
  }

  openToggleDrawer(module: TenantModuleAdmin): void {
    this.drawerError.set('');
    this.updateModuleQuery({ moduleDrawer: 'toggle', moduleKey: module.module_key });
  }

  closeToggleDrawer(): void {
    this.drawerError.set('');
    this.updateModuleQuery({ moduleDrawer: null, moduleKey: null });
  }

  openDetailDrawer(module: TenantModuleAdmin): void {
    this.drawerError.set('');
    this.updateModuleQuery({ moduleDrawer: 'detail', moduleKey: module.module_key });
  }

  closeDetailDrawer(): void {
    this.drawerError.set('');
    this.updateModuleQuery({ moduleDrawer: null, moduleKey: null });
  }

  confirmToggle(): void {
    const module = this.drawerModule();
    const tenantId = this.tenantId();
    if (!module || !tenantId || this.saving()) {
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
      .updatePlatformTenantModule(tenantId, module.module_key, {
        status: target,
        expected_version: module.row_version
      })
      .subscribe({
        next: (res) => {
          this.saving.set(false);
          const successKey = target === TenantModuleStatus.ACTIVE
            ? 'MODULE_ADMIN_SUCCESS_ENABLED'
            : 'MODULE_ADMIN_SUCCESS_DISABLED';
          this.toastMessage.set(this.i18n.t(successKey, { module: this.moduleName(module) }));
          this.patchModuleInList(module.module_key, res.data, target);
          this.updateModuleQuery({ moduleDrawer: null, moduleKey: null });
          this.load();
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
    response: { row_version?: number; updated_at?: string | null } | undefined,
    target: TenantModuleStatus
  ): void {
    this.modules.update((list) =>
      list.map((item) =>
        item.module_key === moduleKey
          ? {
              ...item,
              status: target,
              enabled: target === TenantModuleStatus.ACTIVE,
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

  readonly rowContextMenu = (module: TenantModuleAdmin): ContextMenuItem[] => {
    const manage = this.canManage();
    const active = module.status === TenantModuleStatus.ACTIVE;
    const enableDisabled = !manage || active || !module.can_enable;
    const disableDisabled = !manage || !active || !module.can_disable;
    return [
      {
        id: 'platform-tenant-modules-context-menu-enable',
        labelKey: 'MODULE_ADMIN_CTX_ENABLE',
        icon: IconName.CHECK_CIRCLE,
        disabled: enableDisabled,
        disabledReasonKey: this.enableDisabledReason(module, manage),
        action: () => this.openToggleDrawer(module)
      },
      {
        id: 'platform-tenant-modules-context-menu-disable',
        labelKey: 'MODULE_ADMIN_CTX_DISABLE',
        icon: IconName.MINUS,
        disabled: disableDisabled,
        disabledReasonKey: this.disableDisabledReason(module, manage),
        danger: active && !disableDisabled,
        action: () => this.openToggleDrawer(module)
      },
      {
        id: 'platform-tenant-modules-context-menu-detail',
        labelKey: 'MODULE_ADMIN_CTX_VIEW_DETAIL',
        icon: IconName.EYE,
        action: () => this.openDetailDrawer(module)
      },
      {
        id: 'platform-tenant-modules-context-menu-copy',
        labelKey: 'MODULE_ADMIN_CTX_COPY_KEY',
        icon: IconName.COPY,
        action: () => this.copyModuleKey(module.module_key)
      },
      {
        id: 'platform-tenant-modules-context-menu-refresh',
        labelKey: 'MODULE_ADMIN_CTX_REFRESH',
        icon: IconName.REFRESH,
        action: () => this.load()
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
      panelId: 'platform-tenant-modules-context-menu',
      trigger,
      sheet: this.isMobile()
    });
  }

  copyModuleKey(moduleKey: string): void {
    const showCopied = () =>
      this.toastMessage.set(this.i18n.t('MODULE_ADMIN_COPIED', { module: moduleKey }));
    const showFailed = () =>
      this.toastMessage.set(this.i18n.t('MODULE_ADMIN_COPY_FAILED'));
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
    const params: Record<string, unknown> = { ...rawParams };
    if (Array.isArray(params['missing'])) {
      params['missing'] = (params['missing'] as string[]).map((key) => this.moduleNameByKey(key)).join(', ');
    }
    if (Array.isArray(params['dependents'])) {
      params['dependents'] = (params['dependents'] as string[]).map((key) => this.moduleNameByKey(key)).join(', ');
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

  private fallbackKey(moduleKey: string, suffix: 'NAME' | 'DESCRIPTION'): string {
    return `MODULE_${moduleKey.toUpperCase().replace(/-/g, '_')}_${suffix}`;
  }
}
