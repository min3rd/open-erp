import { ChangeDetectionStrategy, Component, computed, DestroyRef, effect, inject, signal } from '@angular/core';
import { CommonModule } from '@angular/common';
import { Router } from '@angular/router';
import {
  ApiErrorResponse,
  IconComponent,
  I18nService,
  SharpButtonComponent,
  SharpInputComponent,
  SharpToggleComponent,
  SkeletonComponent,
  TranslatePipe,

  FormActionsComponent,
  FormFieldComponent,
  FormGridComponent,
  PageHeaderComponent
} from '@shared';
import {
  ConfigDto,
  ConfigUpdateRequest,
  InventoryApiService,
  WarehouseDto,
} from '../core/inventory-api.service';
import { InventoryListStateService } from '../core/inventory-list-state.service';
import { InventoryWorkingContextService } from '../core/inventory-working-context.service';
import { InventoryContextBarComponent } from '../components/inventory-context-bar.component';
import { InventoryPermissionService } from '../core/inventory-permission.service';
import { InventoryErrorMapper } from '../core/inventory-error.mapper';
import { InventoryToastService } from '../core/inventory-toast.service';
import { bindConfirmEscape, focusFirstInventoryField, focusInventoryElement } from '../core/inventory-confirm-escape';
import { InventoryAuditDrawerComponent } from '../components/inventory-audit-drawer.component';
import {
  ConfirmLine,
  InventoryConfirmSummaryComponent,
} from '../components/inventory-confirm-summary.component';
import { InventoryToastStackComponent } from '../components/inventory-toast-stack.component';

interface ConfigChange {
  field: 'allow_negative_default' | 'require_qc_default' | 'near_expiry_days' | 'stale_transit_days';
  labelKey: string;
  fromText: string;
  toText: string;
}

/** DES-UI 0.2 §4.11 — tenant warehouse policy (F9/F12 policy read-only costing + SoD). */
@Component({
  selector: 'app-inventory-policy-screen',
  standalone: true,
  imports: [
    CommonModule,
    SharpButtonComponent,
    SharpInputComponent,
    SharpToggleComponent,
    IconComponent,
    SkeletonComponent,
    TranslatePipe,
    InventoryAuditDrawerComponent,
    InventoryConfirmSummaryComponent,
    InventoryToastStackComponent,
    InventoryContextBarComponent,

    FormActionsComponent,
    FormFieldComponent,
    FormGridComponent,
    PageHeaderComponent
  ],
  providers: [InventoryListStateService],
  changeDetection: ChangeDetectionStrategy.OnPush,
  templateUrl: './inventory-policy-screen.component.html',
})
export class InventoryPolicyScreenComponent {
  private api = inject(InventoryApiService);
  private router = inject(Router);
  private i18n = inject(I18nService);
  private errors = inject(InventoryErrorMapper);
  private toast = inject(InventoryToastService);
  private perms = inject(InventoryPermissionService);
  private destroyRef = inject(DestroyRef);
  readonly state = inject(InventoryListStateService);
  readonly ctx = inject(InventoryWorkingContextService);

  readonly config = signal<ConfigDto | null>(null);
  readonly warehouses = signal<WarehouseDto[]>([]);
  readonly loading = signal(false);
  readonly warehousesLoading = signal(false);
  readonly busy = signal(false);
  readonly errorText = signal('');
  readonly saveError = signal('');
  readonly fieldErrors = signal<Record<string, string>>({});
  readonly serverForbidden = signal(false);

  readonly allowNegative = signal(false);
  readonly requireQc = signal(false);
  readonly nearExpiryDays = signal('');
  readonly staleTransitDays = signal('');

  readonly forbidden = computed(
    () => !this.perms.has('inventory:config:manage') || this.serverForbidden(),
  );
  readonly canAudit = computed(() => this.perms.has('inventory:audit:read'));
  readonly canReadWarehouses = computed(() => this.perms.has('inventory:warehouse:read'));
  readonly contextValueText = computed(() => {
    const warehouse = this.ctx.effectiveWarehouse();
    return warehouse
      ? `${warehouse.code} - ${warehouse.name}`
      : this.i18n.t('inventory.context.warehouse.all');
  });
  readonly showForgetWarehouse = computed(
    () => this.ctx.hasStoredWarehouse() || Boolean(this.state.params()['warehouse']),
  );
  readonly confirmParam = computed(() => this.state.get('confirm'));
  readonly drawerParam = computed(() => this.state.get('drawer'));
  readonly auditTab = computed(() => this.state.get('auditTab') || 'approval');

  readonly costingMethod = computed(() => this.config()?.costing_method ?? 'AVCO');

  readonly nearExpiryValid = computed(() => {
    const raw = this.nearExpiryDays().trim();
    if (!/^\d+$/.test(raw)) {
      return false;
    }
    const value = Number(raw);
    return Number.isInteger(value) && value >= 0 && value <= 365;
  });

  readonly staleTransitValid = computed(() => {
    const raw = this.staleTransitDays().trim();
    if (!/^\d+$/.test(raw)) {
      return false;
    }
    const value = Number(raw);
    return Number.isInteger(value) && value >= 1 && value <= 365;
  });

  readonly changes = computed<ConfigChange[]>(() => {
    const cfg = this.config();
    if (!cfg) {
      return [];
    }
    const list: ConfigChange[] = [];
    const yesNo = (value: boolean): string =>
      value ? this.i18n.t('COMMON_YES') : this.i18n.t('COMMON_NO');
    if (this.allowNegative() !== cfg.allow_negative_default) {
      list.push({
        field: 'allow_negative_default',
        labelKey: 'inventory.policy.field.allow_negative_default',
        fromText: yesNo(cfg.allow_negative_default),
        toText: yesNo(this.allowNegative()),
      });
    }
    if (this.requireQc() !== cfg.require_qc_default) {
      list.push({
        field: 'require_qc_default',
        labelKey: 'inventory.policy.field.require_qc_default',
        fromText: yesNo(cfg.require_qc_default),
        toText: yesNo(this.requireQc()),
      });
    }
    if (this.nearExpiryDays().trim() !== String(cfg.near_expiry_days)) {
      list.push({
        field: 'near_expiry_days',
        labelKey: 'inventory.policy.field.near_expiry_days',
        fromText: String(cfg.near_expiry_days),
        toText: this.nearExpiryDays().trim(),
      });
    }
    if (this.staleTransitDays().trim() !== String(cfg.stale_transit_days)) {
      list.push({
        field: 'stale_transit_days',
        labelKey: 'inventory.policy.field.stale_transit_days',
        fromText: String(cfg.stale_transit_days),
        toText: this.staleTransitDays().trim(),
      });
    }
    return list;
  });

  readonly dirty = computed(() => this.changes().length > 0);

  readonly changeLines = computed<ConfirmLine[]>(() =>
    this.changes().map((change) => ({
      labelKey: change.labelKey,
      value: `${change.fromText} -> ${change.toText}`,
    })),
  );

  constructor() {
    this.state.bind('inventory-policy');
    this.ctx.ensureWarehouses();
    effect(() => {
      this.ctx.resolveScreen({
        screenKey: 'policy',
        urlCode: (this.state.params()['warehouse'] ?? '').trim(),
        usesWarehouseFilter: false,
        hydrateUrl: false,
        onHydrate: () => undefined,
      });
      if (this.canReadWarehouses() && this.ctx.warehousesReady()) {
        this.warehouses.set(this.ctx.warehouses());
        this.warehousesLoading.set(false);
      }
    });
    bindConfirmEscape(
      () => this.confirmParam() === 'save',
      () => this.cancelConfirm(),
      this.destroyRef,
    );
    if (!this.forbidden()) {
      this.load();
    }
  }

  load(): void {
    if (this.forbidden()) {
      return;
    }
    this.loading.set(true);
    this.errorText.set('');
    this.serverForbidden.set(false);
    this.api.getConfig().subscribe({
      next: (res) => {
        this.loading.set(false);
        const cfg = res.data ?? null;
        this.config.set(cfg);
        this.populate(cfg);
        if (this.canReadWarehouses() && this.ctx.warehousesReady()) {
          this.warehouses.set(this.ctx.warehouses());
          this.warehousesLoading.set(false);
        } else {
          this.warehousesLoading.set(true);
        }
      },
      error: (err: ApiErrorResponse) => {
        this.loading.set(false);
        if (err?.code === 'INV_FORBIDDEN' || err?.code === 'FORBIDDEN' || err?.code === 'INV_PERMISSION_DENIED') {
          this.serverForbidden.set(true);
          return;
        }
        this.errorText.set(this.errors.text(err));
      },
    });
  }

  private populate(cfg: ConfigDto | null): void {
    if (!cfg) {
      return;
    }
    this.allowNegative.set(Boolean(cfg.allow_negative_default));
    this.requireQc.set(Boolean(cfg.require_qc_default));
    this.nearExpiryDays.set(String(cfg.near_expiry_days ?? 7));
    this.staleTransitDays.set(String(cfg.stale_transit_days ?? 3));
    this.fieldErrors.set({});
    this.saveError.set('');
  }

  retry(): void {
    this.load();
  }

  setNearExpiry(value: string): void {
    this.nearExpiryDays.set(value);
    this.clearFieldError('near_expiry_days');
  }

  setStaleTransit(value: string): void {
    this.staleTransitDays.set(value);
    this.clearFieldError('stale_transit_days');
  }

  resetForm(): void {
    this.populate(this.config());
    this.state.patch({ confirm: null });
  }

  validate(): boolean {
    const fieldErrors: Record<string, string> = {};
    if (!this.nearExpiryValid()) {
      fieldErrors['near_expiry_days'] = this.i18n.t('inventory.policy.error.near_expiry');
    }
    if (!this.staleTransitValid()) {
      fieldErrors['stale_transit_days'] = this.i18n.t('inventory.policy.error.stale_transit');
    }
    this.fieldErrors.set(fieldErrors);
    if (Object.keys(fieldErrors).length) {
      this.focusFirstFieldError(fieldErrors);
    }
    return Object.keys(fieldErrors).length === 0;
  }

  private focusFirstFieldError(fields: Record<string, string>): void {
    focusFirstInventoryField(fields, [
      ['near_expiry_days', 'inventory-policy-input-near-expiry-days'],
      ['stale_transit_days', 'inventory-policy-input-stale-transit-days'],
    ]);
  }

  fieldError(field: string): string {
    return this.fieldErrors()[field] ?? '';
  }

  private clearFieldError(field: string): void {
    if (this.fieldErrors()[field]) {
      const next = { ...this.fieldErrors() };
      delete next[field];
      this.fieldErrors.set(next);
    }
  }

  openConfirmSave(): void {
    this.saveError.set('');
    if (!this.validate() || !this.dirty()) {
      return;
    }
    this.state.patch({ confirm: 'save' });
  }

  cancelConfirm(): void {
    this.saveError.set('');
    this.state.patch({ confirm: null });
    focusInventoryElement('inventory-policy-btn-save');
  }

  submitSave(): void {
    const cfg = this.config();
    if (!cfg || this.busy()) {
      return;
    }
    if (!this.validate()) {
      this.state.patch({ confirm: null });
      return;
    }
    const changes = this.changes();
    if (!changes.length) {
      this.state.patch({ confirm: null });
      return;
    }
    const body: ConfigUpdateRequest = {};
    for (const change of changes) {
      switch (change.field) {
        case 'allow_negative_default':
          body.allow_negative_default = this.allowNegative();
          break;
        case 'require_qc_default':
          body.require_qc_default = this.requireQc();
          break;
        case 'near_expiry_days':
          body.near_expiry_days = Number(this.nearExpiryDays().trim());
          break;
        case 'stale_transit_days':
          body.stale_transit_days = Number(this.staleTransitDays().trim());
          break;
      }
    }
    this.busy.set(true);
    this.saveError.set('');
    this.fieldErrors.set({});
    this.api.updateConfig(body).subscribe({
      next: (res) => {
        this.busy.set(false);
        const updated = res.data ?? null;
        if (updated) {
          this.config.set(updated);
          this.populate(updated);
        }
        this.state.patch({ confirm: null });
        this.toast.notify('success', 'inventory.policy.toast.saved');
      },
      error: (err: ApiErrorResponse) => {
        this.busy.set(false);
        this.applySaveError(err);
      },
    });
  }

  private applySaveError(err: ApiErrorResponse): void {
    const mapped = this.errors.map(err);
    const fields: Record<string, string> = {};
    for (const item of mapped.fields) {
      const field = item.field ?? '';
      if (field === 'near_expiry_days' || field === 'stale_transit_days') {
        fields[field] = item.message;
      }
    }
    this.fieldErrors.set(fields);
    if (Object.keys(fields).length) {
      this.saveError.set('');
      this.focusFirstFieldError(fields);
    } else {
      this.saveError.set(mapped.message);
    }
  }

  openAudit(): void {
    this.state.patch({ drawer: 'audit', auditTab: 'approval' });
  }

  closeAudit(): void {
    this.state.patch({ drawer: null, auditTab: null });
  }

  changeAuditTab(tab: string): void {
    this.state.patch({ auditTab: tab });
  }

  goHome(): void {
    void this.router.navigate(['/home']);
  }

  openWarehouse(id: string): void {
    void this.router.navigate(['/warehouses'], {
      queryParams: { drawer: 'warehouse', id, tab: 'info' },
    });
  }

  onContextWarehouseChange(code: string): void {
    if (code) {
      this.ctx.selectWarehouse(code);
    } else {
      this.ctx.selectAll();
    }
    this.state.patch({ warehouse: code || null, warehouse_id: null });
  }

  onForgetWarehouse(): void {
    this.ctx.forgetWarehouse();
    this.state.patch({ warehouse: null, warehouse_id: null });
  }

  /* ------------------------------ display ------------------------------ */

  costingLabel(): string {
    return this.costingMethod() === 'AVCO'
      ? this.i18n.t('inventory.costing.AVCO')
      : this.i18n.t('inventory.value.unknown');
  }

  binModeLabel(value: string | null | undefined): string {
    const key = `enum.inventory.bin_mode.${value ?? 'NONE'}`;
    const text = this.i18n.t(key);
    return text === key ? String(value ?? '') : text;
  }

  yesNo(value: unknown): string {
    return value ? this.i18n.t('COMMON_YES') : this.i18n.t('COMMON_NO');
  }

  warehouseRowId(warehouse: WarehouseDto): string {
    return `inventory-policy-warehouse-row-${warehouse.id}`;
  }

  warehouseLinkId(warehouse: WarehouseDto): string {
    return `inventory-policy-warehouse-link-${warehouse.id}`;
  }
}
