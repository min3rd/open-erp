import { Component, effect, inject, input, output, signal } from '@angular/core';
import { CommonModule } from '@angular/common';
import { FormsModule } from '@angular/forms';
import {
  ApiErrorResponse,
  DrawerComponent,
  I18nService,
  PlatformTenant,
  SelectOption,
  SharpButtonComponent,
  SharpInputComponent,
  SharpSelectComponent,
  TenantPlanTier,
  TranslatePipe
,
  FormActionsComponent,
  FormGridComponent
} from '@shared';

import { PlatformService } from '../../../core/services/platform.service';
import { PlatformTenantModuleSwitchListComponent } from './module-switch-list.component';

const CORE_PLUGIN_KEY = 'core';

@Component({
  selector: 'app-tenant-quota-drawer',
  standalone: true,
  imports: [
    CommonModule,
    FormsModule,
    DrawerComponent,
    SharpInputComponent,
    SharpSelectComponent,
    SharpButtonComponent,
    TranslatePipe,
    PlatformTenantModuleSwitchListComponent
  ,
    FormActionsComponent,
    FormGridComponent
  ],
  templateUrl: './tenant-quota-drawer.component.html'
})
export class TenantQuotaDrawerComponent {
  /** Stable id forwarded to the drawer panel. */
  panelId = input<string>('');
  private platform = inject(PlatformService);
  private i18n = inject(I18nService);

  isOpen = input<boolean>(false);
  tenant = input<PlatformTenant | null>(null);

  close = output<void>();
  saved = output<string>();

  readonly planTier = signal<string>(TenantPlanTier.STANDARD);
  readonly maxUsers = signal<string>('0');
  readonly maxStorageMb = signal<string>('0');
  readonly plugins = signal<string[]>([CORE_PLUGIN_KEY]);
  readonly saving = signal<boolean>(false);
  readonly errorText = signal<string>('');
  readonly warningText = signal<string>('');

  readonly planOptions: SelectOption[] = [
    { value: TenantPlanTier.COMMUNITY, labelKey: 'PLATFORM_PLAN_COMMUNITY' },
    { value: TenantPlanTier.STANDARD, labelKey: 'PLATFORM_PLAN_STANDARD' },
    { value: TenantPlanTier.ENTERPRISE, labelKey: 'PLATFORM_PLAN_ENTERPRISE' }
  ];

  constructor() {
    effect(() => {
      const current = this.tenant();
      if (current) {
        this.planTier.set(current.plan_tier);
        this.maxUsers.set(String(current.max_users));
        this.maxStorageMb.set(String(current.max_storage_mb));
        if (current.allowed_plugins) {
          this.plugins.set(this.normalizeSelection(current.allowed_plugins));
        } else {
          // BUG-74 fallback: list payload might omit allowed_plugins; use the detail endpoint.
          this.plugins.set([CORE_PLUGIN_KEY]);
          this.loadTenantDetail(current.tenant_id);
        }
      }
    });
    effect(() => {
      if (!this.isOpen()) {
        this.errorText.set('');
        this.warningText.set('');
      }
    });
  }

  userPercent(): number {
    const current = this.tenant();
    const max = Number(this.maxUsers());
    if (!current || !max) {
      return 0;
    }
    return Math.min(100, Math.round((current.active_users_count / max) * 100));
  }

  storagePercent(): number {
    const current = this.tenant();
    const max = Number(this.maxStorageMb());
    if (!current || !max) {
      return 0;
    }
    return Math.min(100, Math.round((current.used_storage_mb / max) * 100));
  }

  onClose() {
    this.close.emit();
  }

  save() {
    const current = this.tenant();
    if (!current) {
      return;
    }
    const maxUsers = Number(this.maxUsers());
    const maxStorage = Number(this.maxStorageMb());
    if (!Number.isFinite(maxUsers) || maxUsers < 1) {
      this.errorText.set(this.i18n.t('PLATFORM_TENANT_QUOTA_INVALID_USERS'));
      return;
    }
    if (!Number.isFinite(maxStorage) || maxStorage < 1) {
      this.errorText.set(this.i18n.t('PLATFORM_TENANT_QUOTA_INVALID_STORAGE'));
      return;
    }
    this.saving.set(true);
    this.platform
      .updateTenantQuotas(current.tenant_id, {
        plan_tier: this.planTier() as TenantPlanTier,
        max_users: Math.floor(maxUsers),
        max_storage_mb: Math.floor(maxStorage),
        allowed_plugins: this.normalizeSelection(this.plugins())
      })
      .subscribe({
        next: (res) => {
          this.saving.set(false);
          this.saved.emit(res.code);
          this.onClose();
        },
        error: (err) => {
          this.saving.set(false);
          this.showError(err);
        }
      });
  }

  private loadTenantDetail(tenantId: string) {
    this.platform.getTenant(tenantId).subscribe({
      next: (res) => {
        const detail = res.data;
        if (!detail) {
          return;
        }
        this.planTier.set(detail.plan_tier);
        this.maxUsers.set(String(detail.max_users));
        this.maxStorageMb.set(String(detail.max_storage_mb));
        this.plugins.set(this.normalizeSelection(detail.allowed_plugins));
      },
      error: () => {
        // Keep the current selection; save always re-adds the mandatory core plugin.
      }
    });
  }

  private normalizeSelection(plugins: Array<string | null | undefined> | null | undefined): string[] {
    const selected = new Set(
      (plugins || [])
        .map((item) => (item || '').trim().toLowerCase())
        .filter((item) => !!item)
    );
    selected.add(CORE_PLUGIN_KEY);
    return Array.from(selected);
  }

  private showError(err: unknown) {
    const apiError = err as ApiErrorResponse;
    this.errorText.set(this.i18n.t(apiError?.code || 'INTERNAL_SERVER_ERROR', apiError?.params));
  }
}
