import { ChangeDetectionStrategy, Component, computed, DestroyRef, effect, inject, input, output, signal } from '@angular/core';
import { CommonModule } from '@angular/common';
import {
  ApiErrorResponse,
  DetailItemComponent,
  DetailListComponent,
  DrawerComponent,
  I18nService,
  SelectOption,
  SharpButtonComponent,
  SharpInputComponent,
  SharpSelectComponent,
  TranslatePipe,

  FormActionsComponent,
  FormGridComponent,
  FormSectionComponent,
  InputGroupComponent
} from '@shared';
import {
  InventoryApiService,
  SkuDto,
  SkuUomDto,
} from '../core/inventory-api.service';
import { InventoryListStateService } from '../core/inventory-list-state.service';
import { InventoryWorkingContextService } from '../core/inventory-working-context.service';
import { sanitizeBaseUomCode } from '../core/inventory-working-context';
import { InventoryErrorMapper } from '../core/inventory-error.mapper';
import { InventoryToastService } from '../core/inventory-toast.service';
import { formatQty } from '../core/inventory-display.util';
import { bindConfirmEscape, focusInventoryElement } from '../core/inventory-confirm-escape';
import { ConfirmLine, InventoryConfirmSummaryComponent } from './inventory-confirm-summary.component';
import { InventoryToastStackComponent } from './inventory-toast-stack.component';

interface ExtraUomRow {
  key: number;
  uomCode: string;
  factor: string;
  barcode: string;
}

/** SKU detail / create / edit / UoM / status drawer (F3). */
@Component({
  selector: 'app-inventory-sku-drawer',
  standalone: true,
  imports: [
    CommonModule,
    DrawerComponent,
    DetailListComponent,
    DetailItemComponent,
    SharpButtonComponent,
    SharpInputComponent,
    SharpSelectComponent,
    TranslatePipe,
    InventoryConfirmSummaryComponent,
    InventoryToastStackComponent,

    FormActionsComponent,
    FormGridComponent,
    FormSectionComponent,
    InputGroupComponent
  ],
  changeDetection: ChangeDetectionStrategy.OnPush,
  templateUrl: './inventory-sku-drawer.component.html',
})
export class InventorySkuDrawerComponent {
  private api = inject(InventoryApiService);
  private i18n = inject(I18nService);
  private errors = inject(InventoryErrorMapper);
  private toast = inject(InventoryToastService);
  private state = inject(InventoryListStateService);
  private ctx = inject(InventoryWorkingContextService);
  private destroyRef = inject(DestroyRef);

  readonly mode = input<'create' | 'detail'>('detail');
  readonly sku = input<SkuDto | null>(null);
  readonly canManage = input(false);

  readonly close = output<void>();
  readonly saved = output<void>();
  readonly created = output<string>();

  readonly busy = signal(false);
  readonly errorText = signal('');
  readonly fieldErrors = signal<Record<string, string>>({});
  readonly extraErrors = signal<Record<number, string>>({});
  readonly uoms = signal<SkuUomDto[]>([]);
  readonly uomsLoading = signal(false);

  // create/edit form signals
  readonly skuCode = signal('');
  readonly name = signal('');
  readonly nameEn = signal('');
  readonly barcode = signal('');
  readonly trackingMode = signal('NONE');
  readonly minQty = signal('0');
  readonly maxQty = signal('');
  readonly safetyStock = signal('0');
  readonly baseUomCode = signal('');
  readonly extraRows = signal<ExtraUomRow[]>([]);
  private rowCounter = 0;

  // add UoM (detail) signals
  readonly newUomCode = signal('');
  readonly newUomFactor = signal('');
  readonly uomError = signal('');

  readonly editMode = computed(() => this.state.get('edit') === '1' && this.mode() === 'detail');
  readonly confirmStatus = computed(() => this.state.get('confirm') === 'status');
  readonly isActive = computed(() => {
    const sku = this.sku();
    if (!sku) {
      return true;
    }
    return sku.status === 'ACTIVE' || sku.is_active === true;
  });
  readonly nextStatus = computed(() => (this.isActive() ? 'INACTIVE' : 'ACTIVE'));

  readonly trackingOptions: SelectOption[] = [
    { value: 'NONE', labelKey: 'enum.inventory.tracking_mode.NONE' },
    { value: 'LOT_EXPIRY', labelKey: 'enum.inventory.tracking_mode.LOT_EXPIRY' },
    { value: 'SERIAL', labelKey: 'enum.inventory.tracking_mode.SERIAL' },
  ];

  readonly statusConfirmLines = computed<ConfirmLine[]>(() => [
    { labelKey: 'inventory.col.sku_code', value: this.sku()?.sku_code ?? '' },
    { labelKey: 'inventory.col.status', valueKey: `enum.inventory.active_status.${this.nextStatus()}` },
  ]);

  constructor() {
    effect(() => {
      const mode = this.mode();
      const sku = this.sku();
      if (mode === 'create') {
        this.resetCreate();
        return;
      }
      if (!sku) {
        return;
      }
      this.name.set(sku.name ?? '');
      this.nameEn.set(sku.name_en ?? '');
      this.barcode.set(sku.barcode ?? '');
      this.trackingMode.set(String(sku.tracking_mode ?? 'NONE'));
      this.minQty.set(sku.min_qty !== null && sku.min_qty !== undefined ? String(sku.min_qty) : '0');
      this.maxQty.set(sku.max_qty !== null && sku.max_qty !== undefined ? String(sku.max_qty) : '');
      this.safetyStock.set(sku.safety_stock !== null && sku.safety_stock !== undefined ? String(sku.safety_stock) : '0');
      this.loadUoms(sku.id);
    });
    bindConfirmEscape(
      () => this.confirmStatus(),
      () => this.cancelStatusConfirm(),
      this.destroyRef,
    );
  }

  private resetCreate(): void {
    if (this.skuCode() || this.name() || this.baseUomCode() || this.extraRows().length) {
      return;
    }
    this.trackingMode.set('NONE');
    this.minQty.set('0');
    this.maxQty.set('');
    this.safetyStock.set('0');
    const remembered = sanitizeBaseUomCode(this.ctx.readDefaults().baseUomCode);
    if (remembered) {
      this.baseUomCode.set(remembered);
    }
  }

  private loadUoms(skuId: string): void {
    this.uomsLoading.set(true);
    this.api.listSkuUoms(skuId).subscribe({
      next: (res) => {
        this.uoms.set(res.data?.items ?? []);
        this.uomsLoading.set(false);
      },
      error: () => {
        this.uoms.set([]);
        this.uomsLoading.set(false);
      },
    });
  }

  fieldError(field: string): string {
    return this.fieldErrors()[field] ?? '';
  }

  setSkuCode(value: string): void {
    this.skuCode.set(value);
    this.clearFieldError('sku_code');
  }

  private clearFieldError(field: string): void {
    if (!this.fieldErrors()[field]) {
      return;
    }
    const next = { ...this.fieldErrors() };
    delete next[field];
    this.fieldErrors.set(next);
  }

  private focusFirstFieldError(fields: Record<string, string>): void {
    if (typeof document === 'undefined') {
      return;
    }
    let target = '';
    if (fields['sku_code']) {
      target = 'inventory-sku-drawer-input-code';
    } else if (fields['name']) {
      target = 'inventory-sku-drawer-input-name';
    } else if (fields['base_uom']) {
      target = 'inventory-sku-drawer-input-base-uom-code';
    } else if (fields['tracking_mode']) {
      target = 'inventory-sku-drawer-input-tracking';
    } else if (fields['min_qty']) {
      target = 'inventory-sku-drawer-input-min-qty';
    } else if (fields['max_qty']) {
      target = 'inventory-sku-drawer-input-max-qty';
    } else if (fields['safety_stock']) {
      target = 'inventory-sku-drawer-input-safety-stock';
    }
    if (!target) {
      return;
    }
    setTimeout(() => {
      const element = document.getElementById(target) as HTMLElement | null;
      if (!element) {
        return;
      }
      element.scrollIntoView({ block: 'nearest' });
      element.focus();
    }, 0);
  }

  qtyText(value: unknown): string {
    return formatQty(value);
  }

  addExtraRow(): void {
    this.rowCounter += 1;
    const key = this.rowCounter;
    this.extraRows.set([...this.extraRows(), { key, uomCode: '', factor: '', barcode: '' }]);
  }

  removeExtraRow(key: number): void {
    this.extraRows.set(this.extraRows().filter((row) => row.key !== key));
  }

  updateExtraRow(key: number, field: 'uomCode' | 'factor' | 'barcode', value: string): void {
    this.extraRows.set(this.extraRows().map((row) => (row.key === key ? { ...row, [field]: value } : row)));
  }

  extraError(key: number): string {
    return this.extraErrors()[key] ?? '';
  }

  openEdit(): void {
    this.errorText.set('');
    this.fieldErrors.set({});
    this.state.patch({ edit: '1', confirm: null });
  }

  cancelEdit(): void {
    const sku = this.sku();
    if (sku) {
      this.name.set(sku.name ?? '');
      this.nameEn.set(sku.name_en ?? '');
      this.barcode.set(sku.barcode ?? '');
      this.minQty.set(sku.min_qty !== null && sku.min_qty !== undefined ? String(sku.min_qty) : '0');
      this.maxQty.set(sku.max_qty !== null && sku.max_qty !== undefined ? String(sku.max_qty) : '');
      this.safetyStock.set(sku.safety_stock !== null && sku.safety_stock !== undefined ? String(sku.safety_stock) : '0');
    }
    this.fieldErrors.set({});
    this.errorText.set('');
    this.state.patch({ edit: null });
  }

  save(): void {
    if (this.busy()) {
      return;
    }
    if (this.mode() === 'create') {
      this.createSku();
    } else if (this.editMode()) {
      this.updateSku();
    } else {
      this.openEdit();
    }
  }

  private parseNumber(raw: string): number | null {
    const trimmed = (raw ?? '').trim();
    if (!trimmed) {
      return null;
    }
    const value = Number(trimmed);
    return Number.isFinite(value) ? value : NaN;
  }

  private validateCommon(): { errors: Record<string, string>; min: number | null; max: number | null; safety: number | null } {
    const errors: Record<string, string> = {};
    if (this.mode() === 'create' && !this.skuCode().trim()) {
      errors['sku_code'] = this.i18n.t('inventory.field.required');
    }
    if (!this.name().trim()) {
      errors['name'] = this.i18n.t('inventory.field.required');
    }
    const min = this.parseNumber(this.minQty());
    const max = this.parseNumber(this.maxQty());
    const safety = this.parseNumber(this.safetyStock());
    if (min === null || Number.isNaN(min) || min < 0) {
      errors['min_qty'] = this.i18n.t('inventory.field.non_negative');
    }
    if (Number.isNaN(max) || (max !== null && max < 0)) {
      errors['max_qty'] = this.i18n.t('inventory.field.non_negative');
    }
    if (safety === null || Number.isNaN(safety) || safety < 0) {
      errors['safety_stock'] = this.i18n.t('inventory.field.non_negative');
    }
    if (max !== null && min !== null && !Number.isNaN(max) && !Number.isNaN(min) && max < min) {
      errors['max_qty'] = this.i18n.t('inventory.field.max_gte_min');
    }
    return { errors, min, max, safety };
  }

  private createSku(): void {
    const base = this.validateCommon();
    const errors: Record<string, string> = { ...base.errors };
    if (!this.baseUomCode().trim()) {
      errors['base_uom'] = this.i18n.t('inventory.field.required');
    }
    const extraRowErrors: Record<number, string> = {};
    for (const row of this.extraRows()) {
      if (!row.uomCode.trim()) {
        extraRowErrors[row.key] = this.i18n.t('inventory.field.required');
        continue;
      }
      const factor = Number(row.factor);
      if (!row.factor.trim() || !Number.isFinite(factor) || factor <= 0) {
        extraRowErrors[row.key] = this.i18n.t('inventory.field.positive');
      }
    }
    this.fieldErrors.set(errors);
    this.extraErrors.set(extraRowErrors);
    if (Object.keys(errors).length || Object.keys(extraRowErrors).length) {
      this.focusFirstFieldError(errors);
      return;
    }
    const min = base.min ?? 0;
    const max = base.max;
    const safety = base.safety ?? 0;
    const uoms = [
      { uom_code: this.baseUomCode().trim(), conversion_factor: 1, is_base: true },
      ...this.extraRows().map((row) => ({
        uom_code: row.uomCode.trim(),
        conversion_factor: Number(row.factor),
        is_base: false,
        ...(row.barcode.trim() ? { barcode: row.barcode.trim() } : {}),
      })),
    ];
    this.busy.set(true);
    this.errorText.set('');
    this.api.createSku({
      sku_code: this.skuCode().trim(),
      name: this.name().trim(),
      name_en: this.nameEn().trim() || null,
      barcode: this.barcode().trim() || null,
      tracking_mode: this.trackingMode(),
      min_qty: min,
      max_qty: max,
      safety_stock: safety,
      uoms,
    }).subscribe({
      next: (res) => {
        this.busy.set(false);
        this.ctx.recordSkuCreated(this.baseUomCode().trim());
        this.toast.notify('success', 'inventory.toast.sku_saved');
        this.saved.emit();
        const id = res.data?.id;
        if (id) {
          this.created.emit(id);
        } else {
          this.close.emit();
        }
      },
      error: (err: ApiErrorResponse) => {
        this.busy.set(false);
        this.applyError(err);
      },
    });
  }

  private updateSku(): void {
    const sku = this.sku();
    if (!sku) {
      return;
    }
    const base = this.validateCommon();
    const errors: Record<string, string> = { ...base.errors };
    this.fieldErrors.set(errors);
    if (Object.keys(errors).length) {
      this.focusFirstFieldError(errors);
      return;
    }
    this.busy.set(true);
    this.errorText.set('');
    this.api.updateSku(sku.id, {
      name: this.name().trim(),
      name_en: this.nameEn().trim() || null,
      barcode: this.barcode().trim() || null,
      min_qty: base.min ?? 0,
      max_qty: base.max,
      safety_stock: base.safety ?? 0,
    }).subscribe({
      next: () => {
        this.busy.set(false);
        this.toast.notify('success', 'inventory.toast.sku_saved');
        this.state.patch({ edit: null });
        this.saved.emit();
      },
      error: (err: ApiErrorResponse) => {
        this.busy.set(false);
        this.applyError(err);
      },
    });
  }

  addUom(): void {
    const sku = this.sku();
    if (!sku || this.busy()) {
      return;
    }
    const code = this.newUomCode().trim();
    const factor = Number(this.newUomFactor());
    if (!code) {
      this.uomError.set(this.i18n.t('inventory.field.required'));
      return;
    }
    if (!this.newUomFactor().trim() || !Number.isFinite(factor) || factor <= 0) {
      this.uomError.set(this.i18n.t('inventory.field.positive'));
      return;
    }
    this.uomError.set('');
    this.busy.set(true);
    this.api.createSkuUom(sku.id, { uom_code: code, conversion_factor: factor, is_base: false }).subscribe({
      next: () => {
        this.busy.set(false);
        this.newUomCode.set('');
        this.newUomFactor.set('');
        this.toast.notify('success', 'inventory.toast.uom_added');
        this.loadUoms(sku.id);
        this.saved.emit();
      },
      error: (err: ApiErrorResponse) => {
        this.busy.set(false);
        const mapped = this.errors.map(err);
        this.uomError.set(mapped.message);
      },
    });
  }

  openStatusConfirm(): void {
    this.errorText.set('');
    this.state.patch({ confirm: 'status', edit: null });
  }

  cancelStatusConfirm(): void {
    this.state.patch({ confirm: null });
    focusInventoryElement('inventory-sku-btn-status-toggle');
  }

  submitStatus(): void {
    const sku = this.sku();
    if (!sku || this.busy()) {
      return;
    }
    this.busy.set(true);
    this.errorText.set('');
    this.api.patchSkuStatus(sku.id, { status: this.nextStatus() }).subscribe({
      next: () => {
        this.busy.set(false);
        this.toast.notify('success', 'inventory.toast.sku_status_changed');
        this.state.patch({ confirm: null });
        this.saved.emit();
      },
      error: (err: ApiErrorResponse) => {
        this.busy.set(false);
        this.errorText.set(this.errors.text(err));
      },
    });
  }

  private applyError(err: ApiErrorResponse): void {
    const mapped = this.errors.map(err);
    const fields: Record<string, string> = {};
    const rowErrors: Record<number, string> = {};
    const extras = this.extraRows();
    for (const item of mapped.fields) {
      if (!item.field) {
        continue;
      }
      const uomMatch = /^uoms\[(\d+)\]\.(.+)$/.exec(item.field);
      if (uomMatch) {
        const index = Number(uomMatch[1]);
        if (index === 0) {
          fields['base_uom'] = item.message;
        } else {
          const row = extras[index - 1];
          if (row) {
            rowErrors[row.key] = item.message;
          } else {
            fields['base_uom'] = item.message;
          }
        }
        continue;
      }
      if (item.field === 'uoms' || item.field === 'base_uom_id') {
        fields['base_uom'] = item.message;
        continue;
      }
      if (item.field === 'uom_code') {
        this.uomError.set(item.message);
        continue;
      }
      fields[item.field] = item.message;
    }
    // BUG-738: 409 INV_SKU_CODE_EXISTS may arrive as a top-level code with
    // params.sku_code (no errors[] entry). Surface it inline at sku_code.
    if (err?.code === 'INV_SKU_CODE_EXISTS' && !fields['sku_code']) {
      fields['sku_code'] = mapped.message;
    }
    this.fieldErrors.set(fields);
    this.extraErrors.set(rowErrors);
    const hasInline = Object.keys(fields).length > 0 || Object.keys(rowErrors).length > 0 || Boolean(this.uomError());
    if (hasInline) {
      this.errorText.set('');
      this.focusFirstFieldError(fields);
    } else {
      this.errorText.set(mapped.message);
    }
  }

  requestClose(): void {
    this.state.patch({ drawer: null, id: null, edit: null, confirm: null });
  }
}
