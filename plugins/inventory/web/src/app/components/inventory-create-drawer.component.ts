import { ChangeDetectionStrategy, Component, computed, DestroyRef, effect, inject, input, output, signal } from '@angular/core';
import { CommonModule } from '@angular/common';
import {
  ApiErrorResponse,
  DrawerComponent,
  I18nService,
  SelectOption,
  SharpButtonComponent,
  SharpInputComponent,
  SharpSelectComponent,
  SharpToggleComponent,
  TranslatePipe,

  FormActionsComponent,
  FormGridComponent
} from '@shared';
import {
  BinDto,
  InventoryApiService,
  SkuUomDto,
} from '../core/inventory-api.service';
import { InventoryListStateService } from '../core/inventory-list-state.service';
import { InventoryWorkingContextService } from '../core/inventory-working-context.service';
import {
  sanitizeIssueType,
  sanitizeReceiptType,
  sanitizeScopeType,
} from '../core/inventory-working-context';
import { InventoryErrorMapper } from '../core/inventory-error.mapper';
import { InventoryToastService } from '../core/inventory-toast.service';
import { bindConfirmEscape, focusFirstInventoryField, focusInventoryElement } from '../core/inventory-confirm-escape';
import { InventorySkuPickerComponent, SkuSelection } from './inventory-sku-picker.component';
import { InventoryToastStackComponent } from './inventory-toast-stack.component';
import { InventoryWarehousePickerComponent, WarehouseSelection } from './inventory-warehouse-picker.component';

export type CreateKind = 'receipt' | 'issue' | 'transfer' | 'stocktake';

interface CreateLine {
  key: string;
  sku: SkuSelection | null;
  uoms: SkuUomDto[];
  uomId: string;
  qty: string;
  error: string;
}

/** F4 — create/submit the 4 voucher kinds from one route-driven drawer. */
@Component({
  selector: 'app-inventory-create-drawer',
  standalone: true,
  imports: [
    CommonModule,
    DrawerComponent,
    SharpButtonComponent,
    SharpInputComponent,
    SharpSelectComponent,
    SharpToggleComponent,
    TranslatePipe,
    InventorySkuPickerComponent,
    InventoryWarehousePickerComponent,
    InventoryToastStackComponent,

    FormActionsComponent,
    FormGridComponent
  ],
  changeDetection: ChangeDetectionStrategy.OnPush,
  templateUrl: './inventory-create-drawer.component.html',
})
export class InventoryCreateDrawerComponent {
  private api = inject(InventoryApiService);
  private i18n = inject(I18nService);
  private errors = inject(InventoryErrorMapper);
  private toast = inject(InventoryToastService);
  private state = inject(InventoryListStateService);
  private ctx = inject(InventoryWorkingContextService);
  private destroyRef = inject(DestroyRef);

  readonly kind = input<CreateKind>('receipt');
  readonly canCreate = input(false);

  readonly close = output<void>();
  readonly saved = output<void>();

  readonly busy = signal(false);
  readonly errorText = signal('');
  readonly fieldErrors = signal<Record<string, string>>({});
  readonly warehouseCode = signal('');
  readonly warehouseId = signal('');
  readonly toWarehouseCode = signal('');
  readonly toWarehouseId = signal('');
  readonly voucherType = signal('PURCHASE_IN');
  readonly referenceCode = signal('');
  readonly lines = signal<CreateLine[]>([]);
  readonly scopeType = signal('FULL');
  readonly blindCount = signal(true);
  readonly bins = signal<BinDto[]>([]);
  readonly selectedBinIds = signal<string[]>([]);
  readonly binsLoading = signal(false);

  private lineCounter = 0;
  private prefilled = false;
  private lastKind: CreateKind | null = null;

  private readonly baseline = signal({
    warehouseId: '',
    toWarehouseId: '',
    voucherType: 'PURCHASE_IN',
    scopeType: 'FULL',
    blindCount: true,
  });

  readonly dirty = computed(() => {
    const base = this.baseline();
    return this.referenceCode().trim() !== ''
      || this.lines().some((line) => line.sku !== null || line.qty.trim() !== '')
      || this.selectedBinIds().length > 0
      || this.warehouseId() !== base.warehouseId
      || this.toWarehouseId() !== base.toWarehouseId
      || this.voucherType() !== base.voucherType
      || (this.kind() === 'stocktake'
        && (this.scopeType() !== base.scopeType || this.blindCount() !== base.blindCount));
  });

  readonly confirmDiscardOpen = computed(() => this.state.get('confirm') === 'discard');

  readonly titleKey = computed(() => {
    switch (this.kind()) {
      case 'issue': return 'inventory.create.title.issue';
      case 'transfer': return 'inventory.create.title.transfer';
      case 'stocktake': return 'inventory.create.title.stocktake';
      default: return 'inventory.create.title.receipt';
    }
  });

  readonly receiptTypeOptions: SelectOption[] = [
    { value: 'PURCHASE_IN', labelKey: 'enum.inventory.voucher_type.PURCHASE_IN' },
    { value: 'RETURN_IN', labelKey: 'enum.inventory.voucher_type.RETURN_IN' },
    { value: 'OPENING_BALANCE', labelKey: 'enum.inventory.voucher_type.OPENING_BALANCE' },
    { value: 'OTHER_IN', labelKey: 'enum.inventory.voucher_type.OTHER_IN' },
  ];
  readonly issueTypeOptions: SelectOption[] = [
    { value: 'DELIVERY_OUT', labelKey: 'enum.inventory.voucher_type.DELIVERY_OUT' },
    { value: 'INTERNAL_ISSUE', labelKey: 'enum.inventory.voucher_type.INTERNAL_ISSUE' },
    { value: 'SUPPLIER_RETURN', labelKey: 'enum.inventory.voucher_type.SUPPLIER_RETURN' },
    { value: 'DISPOSAL_OUT', labelKey: 'enum.inventory.voucher_type.DISPOSAL_OUT' },
    { value: 'OTHER_OUT', labelKey: 'enum.inventory.voucher_type.OTHER_OUT' },
  ];
  readonly scopeOptions: SelectOption[] = [
    { value: 'FULL', labelKey: 'enum.inventory.scope_type.FULL' },
    { value: 'CYCLE', labelKey: 'enum.inventory.scope_type.CYCLE' },
  ];
  readonly voucherTypeOptions = computed<SelectOption[]>(() =>
    this.kind() === 'issue' ? this.issueTypeOptions : this.receiptTypeOptions);
  readonly uomPlaceholder = computed<SelectOption[]>(() => [
    { value: '', labelKey: 'inventory.field.uom_select' },
  ]);

  constructor() {
    this.addLine();
    this.ctx.ensureWarehouses();
    effect(() => {
      const kind = this.kind();
      if (this.lastKind === kind) {
        return;
      }
      this.lastKind = kind;
      this.applyVoucherTypeDefault(kind);
    });
    effect(() => {
      if (this.prefilled) {
        return;
      }
      if (!this.ctx.warehousesReady()) {
        return;
      }
      this.prefilled = true;
      this.resolvePrefills();
    });
    bindConfirmEscape(
      () => this.confirmDiscardOpen(),
      () => this.cancelDiscard(),
      this.destroyRef,
    );
  }

  private applyVoucherTypeDefault(kind: CreateKind): void {
    if (kind === 'issue') {
      const remembered = sanitizeIssueType(this.ctx.readDefaults().issueType);
      this.voucherType.set(remembered ?? 'DELIVERY_OUT');
    } else if (kind === 'receipt') {
      const remembered = sanitizeReceiptType(this.ctx.readDefaults().receiptType);
      this.voucherType.set(remembered ?? 'PURCHASE_IN');
    }
  }

  private captureBaseline(): void {
    this.baseline.set({
      warehouseId: this.warehouseId(),
      toWarehouseId: this.toWarehouseId(),
      voucherType: this.voucherType(),
      scopeType: this.scopeType(),
      blindCount: this.blindCount(),
    });
  }

  private resolvePrefills(): void {
    const kind = this.kind();
    const defaults = this.ctx.readDefaults();

    // Voucher type remembered per kind (validated against the enum).
    this.applyVoucherTypeDefault(kind);

    // Stocktake scope/blind defaults must be applied before warehouse bins load.
    if (kind === 'stocktake') {
      const scope = sanitizeScopeType(defaults.stocktakeScopeType);
      if (scope) {
        this.scopeType.set(scope);
      }
      if (typeof defaults.stocktakeBlindCount === 'boolean') {
        this.blindCount.set(defaults.stocktakeBlindCount);
      }
    }

    const prefill = this.ctx.resolveFormPrefill(this.state.get('warehouse'));
    if (prefill.warehouse) {
      this.warehouseCode.set(prefill.code);
      this.warehouseId.set(prefill.warehouse.id);
      this.onWarehouseChanged(prefill.warehouse.id);
    }

    if (kind === 'transfer' && defaults.toWarehouseCode && defaults.toWarehouseCode !== this.warehouseCode()) {
      const target = this.ctx.warehouses().find((item) => item.code === defaults.toWarehouseCode);
      if (target) {
        this.toWarehouseId.set(target.id);
        this.toWarehouseCode.set(target.code);
      }
    }

    this.captureBaseline();

    const skuCode = this.state.get('sku');
    if (skuCode && (kind === 'receipt' || kind === 'issue' || kind === 'transfer')) {
      this.api.listSkus({ q: skuCode, page: 0, size: 20 }).subscribe({
        next: (res) => {
          const match = (res.data?.items ?? []).find((s) => s.sku_code === skuCode);
          if (!match) {
            return;
          }
          const first = this.lines()[0];
          if (!first) {
            return;
          }
          const selection: SkuSelection = {
            skuId: match.id,
            skuCode: match.sku_code,
            name: match.name,
            baseUom: match.base_uom ?? null,
            trackingMode: String(match.tracking_mode ?? 'NONE'),
          };
          this.onSkuSelected(first.key, selection);
        },
        error: () => undefined,
      });
    }
  }

  fieldError(field: string): string {
    return this.fieldErrors()[field] ?? '';
  }

  addLine(): void {
    this.lineCounter += 1;
    const key = `l${this.lineCounter}`;
    this.lines.set([...this.lines(), { key, sku: null, uoms: [], uomId: '', qty: '', error: '' }]);
  }

  removeLine(key: string): void {
    if (this.lines().length <= 1) {
      return;
    }
    this.lines.set(this.lines().filter((line) => line.key !== key));
  }

  updateLine(key: string, patch: Partial<CreateLine>): void {
    this.lines.set(this.lines().map((line) => (line.key === key ? { ...line, ...patch } : line)));
  }

  onSkuSelected(key: string, selection: SkuSelection): void {
    this.updateLine(key, { sku: selection, uoms: [], uomId: '', error: '' });
    this.api.listSkuUoms(selection.skuId).subscribe({
      next: (res) => {
        const uoms = res.data?.items ?? [];
        const base = uoms.find((uom) => uom.is_base) ?? uoms[0];
        this.updateLine(key, {
          uoms,
          uomId: base?.uom_id ?? '',
        });
      },
      error: () => {
        this.updateLine(key, { uoms: [], uomId: '' });
      },
    });
  }

  onSkuRejected(key: string): void {
    this.updateLine(key, { error: this.i18n.t('inventory.error.INV_SKU_NOT_FOUND') });
  }

  uomOptionsFor(line: CreateLine): SelectOption[] {
    return [
      { value: '', labelKey: 'inventory.field.uom_select' },
      ...line.uoms.map((uom) => ({
        value: uom.uom_id ?? '',
        label: `${uom.uom_code}${uom.is_base ? ' (base)' : ` x${uom.conversion_factor}`}`,
      })),
    ];
  }

  onWarehouseChanged(warehouseId: string, selection?: WarehouseSelection): void {
    this.warehouseId.set(warehouseId);
    if (selection?.code) {
      this.warehouseCode.set(selection.code);
    }
    if (this.kind() === 'stocktake') {
      this.selectedBinIds.set([]);
      if (this.scopeType() === 'CYCLE' && warehouseId) {
        this.loadBins(warehouseId);
      }
    }
  }

  onToWarehouseChanged(selection: WarehouseSelection): void {
    this.toWarehouseId.set(selection.id);
    this.toWarehouseCode.set(selection.code);
  }

  onScopeChange(scope: string): void {
    this.scopeType.set(scope);
    if (scope === 'CYCLE' && this.warehouseId()) {
      this.loadBins(this.warehouseId());
    }
  }

  private loadBins(warehouseId: string): void {
    this.binsLoading.set(true);
    const collected: BinDto[] = [];
    const size = 50;
    const fetchPage = (page: number): void => {
      this.api.listBins(warehouseId, { page, size }).subscribe({
        next: (res) => {
          collected.push(...(res.data?.items ?? []));
          const totalPages = res.data?.total_pages ?? 0;
          if (page + 1 < totalPages && page < 50) {
            fetchPage(page + 1);
            return;
          }
          this.bins.set(collected);
          this.binsLoading.set(false);
        },
        error: () => {
          this.bins.set([]);
          this.binsLoading.set(false);
        },
      });
    };
    fetchPage(0);
  }

  toggleBin(binId: string, checked: boolean): void {
    const current = this.selectedBinIds();
    this.selectedBinIds.set(checked ? [...current.filter((id) => id !== binId), binId] : current.filter((id) => id !== binId));
  }

  isBinSelected(binId: string): boolean {
    return this.selectedBinIds().includes(binId);
  }

  requestCancel(): void {
    if (this.dirty()) {
      this.state.patch({ confirm: 'discard' });
    } else {
      this.requestClose();
    }
  }

  confirmDiscardAction(): void {
    this.state.patch({ confirm: null });
    this.requestClose();
  }

  cancelDiscard(): void {
    this.state.patch({ confirm: null });
    focusInventoryElement('inventory-create-btn-cancel');
  }

  requestClose(): void {
    this.state.patch({ drawer: null, kind: null, step: null, confirm: null });
    this.close.emit();
  }

  saveDraft(): void {
    this.persist(false);
  }

  saveAndSubmit(): void {
    this.persist(true);
  }

  private persist(submit: boolean): void {
    if (this.busy() || !this.canCreate()) {
      return;
    }
    const errors: Record<string, string> = {};
    let lineError = '';
    let firstLineFocus = '';
    if (!this.warehouseId()) {
      errors['warehouse_id'] = this.i18n.t('inventory.field.required');
      if (this.kind() === 'transfer') {
        errors['from_warehouse_id'] = errors['warehouse_id'];
      }
    }
    if (this.kind() === 'transfer') {
      if (!this.toWarehouseId()) {
        errors['to_warehouse_id'] = this.i18n.t('inventory.field.required');
      } else if (this.toWarehouseId() === this.warehouseId()) {
        errors['to_warehouse_id'] = this.i18n.t('inventory.transfer.error.same_warehouse');
      }
    }
    if (this.kind() === 'stocktake') {
      // no lines; scope validated by enum select
    } else {
      const lines = this.lines();
      if (!lines.length) {
        lineError = this.i18n.t('inventory.create.error.empty_lines');
      }
      for (const line of lines) {
        if (!line.sku) {
          this.updateLine(line.key, { error: this.i18n.t('inventory.create.sku_required') });
          lineError = lineError || this.i18n.t('inventory.create.error.empty_lines');
          firstLineFocus = firstLineFocus || `inventory-create-sku-picker-${line.key}`;
          continue;
        }
        const qty = Number(line.qty);
        if (!line.qty.trim() || !Number.isFinite(qty) || qty <= 0) {
          this.updateLine(line.key, { error: this.i18n.t('inventory.create.qty_required') });
          lineError = lineError || this.i18n.t('inventory.create.error.empty_lines');
          firstLineFocus = firstLineFocus || `inventory-create-input-qty-${line.key}`;
          continue;
        }
      }
    }
    this.fieldErrors.set(errors);
    if (lineError) {
      this.errorText.set(lineError);
    } else if (Object.keys(errors).length) {
      this.errorText.set(Object.values(errors)[0]);
    } else {
      this.errorText.set('');
    }
    if (Object.keys(errors).length || lineError) {
      this.focusFormError(errors, firstLineFocus);
      return;
    }
    this.busy.set(true);
    if (this.kind() === 'stocktake') {
      this.submitStocktake();
    } else if (this.kind() === 'transfer') {
      this.submitTransfer();
    } else if (this.kind() === 'issue') {
      this.submitIssue();
    } else {
      this.submitReceipt(submit);
    }
  }

  /** Focus the first invalid header field, otherwise the first invalid line input. */
  private focusFormError(fields: Record<string, string>, firstLineFocus = ''): void {
    if (Object.keys(fields).length) {
      focusFirstInventoryField(fields, [
        ['warehouse_id', 'inventory-create-input-warehouse'],
        ['from_warehouse_id', 'inventory-create-input-warehouse'],
        ['to_warehouse_id', 'inventory-create-input-to-warehouse'],
        ['voucher_type', 'inventory-create-select-voucher-type'],
        ['reference_code', 'inventory-create-input-reference-code'],
        ['scope_type', 'inventory-create-select-scope'],
        ['bin_ids', 'inventory-create-bins'],
      ]);
      return;
    }
    if (firstLineFocus) {
      focusInventoryElement(firstLineFocus);
    }
  }

  private lineRequests(): { sku_id: string; uom_id?: string | null; qty: number }[] {
    return this.lines()
      .filter((line) => line.sku && Number(line.qty) > 0)
      .map((line) => ({
        sku_id: line.sku!.skuId,
        uom_id: line.uomId || null,
        qty: Number(line.qty),
      }));
  }

  private submitReceipt(submit: boolean): void {
    const reference = this.referenceCode().trim() || null;
    this.api.createReceipt({
      voucher_type: this.voucherType(),
      warehouse_id: this.warehouseId(),
      reference_code: reference,
      lines: this.lineRequests().map((line) => ({
        sku_id: line.sku_id,
        uom_id: line.uom_id ?? null,
        expected_qty: line.qty,
      })),
    }).subscribe({
      next: (res) => {
        const id = res.data?.id;
        if (!id) {
          this.busy.set(false);
          this.requestClose();
          return;
        }
        this.ctx.recordVoucherCreated({
          kind: 'receipt',
          warehouseCode: this.warehouseCode() || this.ctx.effectiveCode(),
          voucherType: this.voucherType(),
        });
        if (!submit) {
          this.busy.set(false);
          this.toast.notify('success', 'inventory.toast.draft_saved', { voucher_no: res.data?.voucher_no ?? '' });
          this.state.patch({ drawer: 'receipt', id, kind: null, confirm: null, step: 1 });
          this.saved.emit();
          return;
        }
        this.api.submitReceipt(id).subscribe({
          next: (submitted) => {
            this.busy.set(false);
            this.toast.notify('success', 'inventory.toast.receipt_submitted', {
              voucher_no: submitted.data?.voucher_no ?? res.data?.voucher_no ?? '',
            });
            this.state.patch({ drawer: 'receipt', id, kind: null, confirm: null, step: 1 });
            this.saved.emit();
          },
          error: (err: ApiErrorResponse) => {
            this.busy.set(false);
            this.applyError(err);
            this.ctx.recordVoucherCreated({
              kind: 'receipt',
              warehouseCode: this.warehouseCode() || this.ctx.effectiveCode(),
              voucherType: this.voucherType(),
            });
            this.state.patch({ drawer: 'receipt', id, kind: null, confirm: null, step: 1 });
            this.saved.emit();
          },
        });
      },
      error: (err: ApiErrorResponse) => {
        this.busy.set(false);
        this.applyError(err);
      },
    });
  }

  private submitIssue(): void {
    this.api.createIssue({
      voucher_type: this.voucherType(),
      from_warehouse_id: this.warehouseId(),
      reference_code: this.referenceCode().trim() || null,
      lines: this.lineRequests(),
    }).subscribe({
      next: (res) => {
        this.busy.set(false);
        const id = res.data?.id;
        this.toast.notify('success', 'inventory.toast.draft_saved', { voucher_no: res.data?.voucher_no ?? '' });
        if (id) {
          this.ctx.recordVoucherCreated({
            kind: 'issue',
            warehouseCode: this.warehouseCode() || this.ctx.effectiveCode(),
            voucherType: this.voucherType(),
          });
          this.state.patch({ drawer: 'issue', id, kind: null, confirm: null, step: 1 });
        } else {
          this.requestClose();
        }
        this.saved.emit();
      },
      error: (err: ApiErrorResponse) => {
        this.busy.set(false);
        this.applyError(err);
      },
    });
  }

  private submitTransfer(): void {
    this.api.createTransfer({
      from_warehouse_id: this.warehouseId(),
      to_warehouse_id: this.toWarehouseId(),
      mode: 'TWO_STEP',
      lines: this.lineRequests(),
    }).subscribe({
      next: (res) => {
        this.busy.set(false);
        const id = res.data?.id;
        this.toast.notify('success', 'inventory.toast.draft_saved', { voucher_no: res.data?.voucher_no ?? '' });
        if (id) {
          this.ctx.recordVoucherCreated({
            kind: 'transfer',
            warehouseCode: this.warehouseCode() || this.ctx.effectiveCode(),
            toWarehouseCode: this.toWarehouseCode(),
          });
          this.state.patch({ drawer: 'transfer', id, kind: null, confirm: null, step: 1 });
        } else {
          this.requestClose();
        }
        this.saved.emit();
      },
      error: (err: ApiErrorResponse) => {
        this.busy.set(false);
        this.applyError(err);
      },
    });
  }

  private submitStocktake(): void {
    this.api.createStocktake({
      warehouse_id: this.warehouseId(),
      scope_type: this.scopeType(),
      blind_count: this.blindCount(),
      bin_ids: this.scopeType() === 'CYCLE' && this.selectedBinIds().length ? this.selectedBinIds() : null,
    }).subscribe({
      next: (res) => {
        this.busy.set(false);
        const id = res.data?.id;
        this.toast.notify('success', 'inventory.toast.stocktake_created', {
          session_no: res.data?.session_no ?? '',
        });
        if (id) {
          this.ctx.recordVoucherCreated({
            kind: 'stocktake',
            warehouseCode: this.warehouseCode() || this.ctx.effectiveCode(),
            stocktakeScopeType: this.scopeType(),
            stocktakeBlindCount: this.blindCount(),
          });
          this.state.patch({ drawer: 'stocktake', id, kind: null, confirm: null, step: 1 });
        } else {
          this.requestClose();
        }
        this.saved.emit();
      },
      error: (err: ApiErrorResponse) => {
        this.busy.set(false);
        this.applyError(err);
      },
    });
  }

  private applyError(err: ApiErrorResponse): void {
    const mapped = this.errors.map(err);
    const fields: Record<string, string> = {};
    const lines = this.lines();
    const sentKeys = lines.map((line) => line.key);
    let firstLineFocus = '';
    for (const item of mapped.fields) {
      const field = item.field;
      if (!field) {
        continue;
      }
      const lineMatch = /^lines\[(\d+)\]\.(.+)$/.exec(field);
      if (lineMatch) {
        const index = Number(lineMatch[1]);
        const key = sentKeys[index] ?? sentKeys[0];
        if (key) {
          const existing = lines.find((line) => line.key === key);
          const combined = [existing?.error, item.message].filter(Boolean).join(' · ');
          this.updateLine(key, { error: combined });
          if (!firstLineFocus) {
            firstLineFocus = lineMatch[2].includes('sku')
              ? `inventory-create-sku-picker-${key}`
              : `inventory-create-input-qty-${key}`;
          }
        }
        continue;
      }
      if (field === 'to_warehouse_id' || field === 'from_warehouse_id' || field === 'warehouse_id'
        || field === 'voucher_type' || field === 'reference_code' || field === 'scope_type'
        || field === 'blind_count' || field === 'bin_ids' || field === 'mode') {
        fields[field] = item.message;
        continue;
      }
      if (field === 'lines') {
        this.errorText.set(item.message);
        continue;
      }
      fields[field] = item.message;
    }
    if (err?.code === 'INV_SAME_WAREHOUSE_ONE_STEP') {
      fields['to_warehouse_id'] = mapped.message;
    }
    if (err?.code === 'INV_BIN_FROZEN') {
      fields['bin_ids'] = mapped.message;
    }
    this.fieldErrors.set(fields);
    const hasLineErrors = this.lines().some((line) => Boolean(line.error));
    if (!hasLineErrors) {
      this.errorText.set(mapped.message);
    } else {
      this.errorText.set('');
    }
    this.focusFormError(fields, firstLineFocus);
  }
}
