import { ChangeDetectionStrategy, Component, computed, effect, inject, input, output, signal } from '@angular/core';
import { CommonModule } from '@angular/common';
import { forkJoin } from 'rxjs';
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
  SharpTextareaComponent,
  SkeletonComponent,
  TranslatePipe,

  FormActionsComponent,
  FormGridComponent
} from '@shared';
import {
  InventoryApiService,
  TransferDiscrepancyDto,
  TransferDto,
  VoucherLineDto,
} from '../core/inventory-api.service';
import { InventoryListStateService } from '../core/inventory-list-state.service';
import { InventoryErrorMapper } from '../core/inventory-error.mapper';
import { InventoryToastService } from '../core/inventory-toast.service';
import { InventoryWorkingContextService } from '../core/inventory-working-context.service';
import {
  codeNameLabel,
  formatDate,
  formatDateOnly,
  formatQty,
  hasUuid,
} from '../core/inventory-display.util';
import { InventoryBinPickerComponent } from './inventory-bin-picker.component';
import { InventoryLotPickerComponent } from './inventory-lot-picker.component';
import { InventorySerialInputComponent } from './inventory-serial-input.component';
import { InventoryStepDef, InventoryStepperComponent } from './inventory-stepper.component';
import { InventoryToastStackComponent } from './inventory-toast-stack.component';

/** F7 — transfer 2-step (dispatch/receive mandatory lines), discrepancies & resolve (V3). */
@Component({
  selector: 'app-inventory-transfer-drawer',
  standalone: true,
  imports: [
    CommonModule,
    DrawerComponent,
    DetailListComponent,
    DetailItemComponent,
    SharpButtonComponent,
    SharpInputComponent,
    SharpSelectComponent,
    SharpTextareaComponent,
    SkeletonComponent,
    TranslatePipe,
    InventoryBinPickerComponent,
    InventoryLotPickerComponent,
    InventorySerialInputComponent,
    InventoryStepperComponent,
    InventoryToastStackComponent,

    FormActionsComponent,
    FormGridComponent
  ],
  changeDetection: ChangeDetectionStrategy.OnPush,
  templateUrl: './inventory-transfer-drawer.component.html',
})
export class InventoryTransferDrawerComponent {
  private api = inject(InventoryApiService);
  private i18n = inject(I18nService);
  private errors = inject(InventoryErrorMapper);
  private toast = inject(InventoryToastService);
  private ctx = inject(InventoryWorkingContextService);
  private state = inject(InventoryListStateService);

  readonly voucherId = input('');
  readonly canManage = input(false);
  readonly canPost = input(false);
  readonly canApprove = input(false);
  readonly canAudit = input(false);
  readonly canCreate = input(false);

  readonly close = output<void>();
  readonly saved = output<void>();
  readonly openAudit = output<string>();
  readonly openReverse = output<{ kind: string; id: string }>();
  readonly createNext = output<{ kind: 'transfer'; warehouseCode: string }>();

  readonly voucher = signal<TransferDto | null>(null);
  readonly lines = signal<VoucherLineDto[]>([]);
  readonly discrepancies = signal<TransferDiscrepancyDto[]>([]);
  readonly loading = signal(false);
  readonly busy = signal(false);
  readonly errorText = signal('');
  readonly confirmError = signal('');
  readonly resolveError = signal('');
  readonly fieldErrors = signal<Record<string, string>>({});
  readonly lineErrors = signal<Record<string, string>>({});
  readonly trackingMap = signal<Record<string, string>>({});
  readonly fromBinMode = signal('NONE');
  readonly toBinMode = signal('NONE');

  readonly lotIds = signal<Record<string, string>>({});
  readonly serialIds = signal<Record<string, string[]>>({});
  readonly binIds = signal<Record<string, string>>({});
  readonly receivedQty = signal<Record<string, string>>({});
  readonly damagedQty = signal<Record<string, string>>({});
  readonly reasonCode = signal<Record<string, string>>({});
  readonly receiveBinIds = signal<Record<string, string>>({});

  readonly resolution = signal('DISPOSED');
  readonly resolveReason = signal('');

  private loadedId = '';

  readonly status = computed(() => String(this.voucher()?.status ?? ''));
  readonly step = computed(() => {
    const raw = this.state.getNumber('step', 1);
    return Number.isInteger(raw) && raw >= 1 && raw <= 3 ? raw : 1;
  });
  readonly resolveLine = computed(() => this.state.get('resolveLine'));
  readonly openDiscrepancies = computed(() =>
    this.discrepancies().filter((item) => item.resolution_status === 'OPEN'));
  readonly resolveTarget = computed(() =>
    this.discrepancies().find((item) => item.line_id === this.resolveLine() && item.resolution_status === 'OPEN')
    ?? this.discrepancies().find((item) => item.line_id === this.resolveLine())
    ?? null);
  readonly showFromBin = computed(() => this.fromBinMode() !== 'NONE');
  readonly showToBin = computed(() => this.toBinMode() !== 'NONE');

  readonly steps: InventoryStepDef[] = [
    { n: 1, labelKey: 'inventory.step.transfer.1' },
    { n: 2, labelKey: 'inventory.step.transfer.2' },
    { n: 3, labelKey: 'inventory.step.transfer.3' },
  ];
  readonly resolutionOptions: SelectOption[] = [
    { value: 'DISPOSED', labelKey: 'enum.inventory.discrepancy.DISPOSED' },
    { value: 'COMPENSATED', labelKey: 'enum.inventory.discrepancy.COMPENSATED' },
    { value: 'CLEARED', labelKey: 'enum.inventory.discrepancy.CLEARED' },
  ];

  constructor() {
    effect(() => {
      const id = this.voucherId();
      if (id && id !== this.loadedId) {
        this.loadedId = id;
        this.load(id);
      }
    });
  }

  private load(id: string): void {
    this.loading.set(true);
    forkJoin({
      voucher: this.api.getTransfer(id),
      lines: this.api.getTransferLines(id),
      discrepancies: this.api.getTransferDiscrepancies(id),
    }).subscribe({
      next: ({ voucher, lines, discrepancies }) => {
        const data = voucher.data ?? null;
        this.voucher.set(data);
        this.loadLines(lines.data?.items ?? []);
        this.discrepancies.set(discrepancies.data?.items ?? []);
        this.loading.set(false);
        if (data?.from_warehouse_id) {
          this.api.getWarehouse(data.from_warehouse_id).subscribe({
            next: (res) => this.fromBinMode.set(String(res.data?.bin_mode ?? 'NONE')),
            error: () => this.fromBinMode.set('NONE'),
          });
        }
        if (data?.to_warehouse_id) {
          this.api.getWarehouse(data.to_warehouse_id).subscribe({
            next: (res) => this.toBinMode.set(String(res.data?.bin_mode ?? 'NONE')),
            error: () => this.toBinMode.set('NONE'),
          });
        }
      },
      error: (err: ApiErrorResponse) => {
        this.loading.set(false);
        this.errorText.set(this.errors.text(err));
      },
    });
  }

  private loadLines(items: VoucherLineDto[]): void {
    this.lines.set(items);
    const lots: Record<string, string> = {};
    const serials: Record<string, string[]> = {};
    const bins: Record<string, string> = {};
    const received: Record<string, string> = {};
    const damaged: Record<string, string> = {};
    const reasons: Record<string, string> = {};
    const receiveBins: Record<string, string> = {};
    for (const line of items) {
      if (line.lot_id) {
        lots[line.id] = line.lot_id;
      }
      if (line.serial_ids?.length) {
        serials[line.id] = [...line.serial_ids];
      }
      if (line.bin_id) {
        bins[line.id] = line.bin_id;
      }
      // received_qty intentionally not prefilled (never default full receipt).
      damaged[line.id] = '0';
      reasons[line.id] = '';
    }
    this.lotIds.set(lots);
    this.serialIds.set(serials);
    this.binIds.set(bins);
    this.receivedQty.set(received);
    this.damagedQty.set(damaged);
    this.reasonCode.set(reasons);
    this.receiveBinIds.set(receiveBins);
    this.resolveTracking(items);
  }

  private resolveTracking(items: VoucherLineDto[]): void {
    const map = { ...this.trackingMap() };
    const missing = [...new Set(items.filter((line) => !line.tracking_mode && !map[line.sku_id]).map((line) => line.sku_id))];
    for (const skuId of missing) {
      this.api.getSku(skuId).subscribe({
        next: (res) => {
          map[skuId] = String(res.data?.tracking_mode ?? 'NONE');
          this.trackingMap.set({ ...map });
        },
        error: () => {
          map[skuId] = 'LOT_EXPIRY';
          this.trackingMap.set({ ...map });
        },
      });
    }
  }

  trackingMode(line: VoucherLineDto): string {
    return String(line.tracking_mode || this.trackingMap()[line.sku_id] || '');
  }

  isLotTracking(line: VoucherLineDto): boolean {
    const mode = this.trackingMode(line);
    return mode === 'LOT_EXPIRY' || mode === '';
  }

  isSerialTracking(line: VoucherLineDto): boolean {
    return this.trackingMode(line) === 'SERIAL';
  }

  qtyText(value: unknown): string {
    return formatQty(value);
  }

  dateText(value: unknown): string {
    return formatDate(value);
  }

  expiryText(value: unknown): string {
    return formatDateOnly(value);
  }

  fieldError(field: string): string {
    return this.fieldErrors()[field] ?? '';
  }

  lineError(lineId: string, field?: string): string {
    if (field) {
      return this.lineErrors()[`${lineId}:${field}`] ?? '';
    }
    return this.lineErrors()[`${lineId}:general`] ?? '';
  }

  /** BUG-735: line-level summary id `inventory-transfer-receive-error-<lineId>`
   *  always reflects the first validation error of that line. */
  lineErrorSummary(lineId: string): string {
    return this.lineError(lineId, 'received_qty')
      || this.lineError(lineId, 'damaged_qty')
      || this.lineError(lineId, 'reason_code')
      || this.lineError(lineId, 'bin_id')
      || this.lineError(lineId);
  }

  private clearLineErrors(lineId: string): void {
    const current = this.lineErrors();
    const next: Record<string, string> = {};
    let changed = false;
    for (const [key, value] of Object.entries(current)) {
      if (key.startsWith(`${lineId}:`)) {
        changed = true;
        continue;
      }
      next[key] = value;
    }
    if (changed) {
      this.lineErrors.set(next);
    }
  }

  receivedValue(line: VoucherLineDto): string {
    return this.receivedQty()[line.id] ?? '';
  }

  damagedValue(line: VoucherLineDto): string {
    return this.damagedQty()[line.id] ?? '0';
  }

  reasonValue(line: VoucherLineDto): string {
    return this.reasonCode()[line.id] ?? '';
  }

  setLotId(lineId: string, lotId: string): void {
    this.lotIds.set({ ...this.lotIds(), [lineId]: lotId });
  }

  setSerialIds(lineId: string, ids: string[]): void {
    this.serialIds.set({ ...this.serialIds(), [lineId]: ids });
  }

  setBinId(lineId: string, binId: string): void {
    this.binIds.set({ ...this.binIds(), [lineId]: binId });
  }

  setReceived(lineId: string, value: string): void {
    this.receivedQty.set({ ...this.receivedQty(), [lineId]: value });
    this.clearLineErrors(lineId);
  }

  setDamaged(lineId: string, value: string): void {
    this.damagedQty.set({ ...this.damagedQty(), [lineId]: value });
    this.clearLineErrors(lineId);
  }

  setReason(lineId: string, value: string): void {
    this.reasonCode.set({ ...this.reasonCode(), [lineId]: value });
    this.clearLineErrors(lineId);
  }

  setReceiveBin(lineId: string, binId: string): void {
    this.receiveBinIds.set({ ...this.receiveBinIds(), [lineId]: binId });
  }

  serialInputInit(line: VoucherLineDto): string[] | null {
    return this.serialIds()[line.id] ?? line.serial_ids ?? null;
  }

  lineWarehouseFrom(): string {
    const v = this.voucher();
    return [v?.from_warehouse_code, v?.from_warehouse_name].filter(Boolean).join(' - ');
  }

  lineWarehouseTo(): string {
    const v = this.voucher();
    return [v?.to_warehouse_code, v?.to_warehouse_name].filter(Boolean).join(' - ');
  }

  discrepancyLabel(value: string | null | undefined): string {
    return value ? this.i18n.t(`enum.inventory.discrepancy.${value}`) : '';
  }

  resolvedByText(value: string | null | undefined): string {
    return value && !hasUuid(value) ? value : this.i18n.t('inventory.actor.unknown');
  }

  onStepChange(next: number): void {
    if (next === this.step()) {
      return;
    }
    if (next > this.step() && this.step() === 1) {
      if (this.status() === 'READY_TO_DISPATCH' && !this.validateDispatchLines()) {
        return;
      }
      if (this.status() === 'IN_TRANSIT' && !this.validateReceiveLines()) {
        return;
      }
    }
    this.state.patch({ step: next, confirm: null });
  }

  private validateDispatchLines(): boolean {
    const errors: Record<string, string> = {};
    for (const line of this.lines()) {
      if (this.isSerialTracking(line) && !(this.serialIds()[line.id]?.length ?? line.serial_ids?.length)) {
        errors[`${line.id}:serial_ids`] = this.i18n.t('inventory.field.required');
      }
      if (this.isLotTracking(line) && !(this.lotIds()[line.id] || line.lot_id)) {
        errors[`${line.id}:lot_id`] = this.i18n.t('inventory.field.required');
      }
    }
    this.lineErrors.set(errors);
    if (Object.keys(errors).length) {
      this.focusFirstError(errors);
    }
    return Object.keys(errors).length === 0;
  }

  private validateReceiveLines(): boolean {
    const errors: Record<string, string> = {};
    for (const line of this.lines()) {
      const dispatched = Number(line.base_qty ?? line.qty ?? 0);
      const receivedRaw = (this.receivedQty()[line.id] ?? '').trim();
      const received = Number(receivedRaw);
      const damagedRaw = (this.damagedQty()[line.id] ?? '0').trim();
      const damaged = Number(damagedRaw);
      if (!receivedRaw) {
        errors[`${line.id}:received_qty`] = this.i18n.t('inventory.field.required');
      } else if (!Number.isFinite(received) || received < 0) {
        errors[`${line.id}:received_qty`] = this.i18n.t('inventory.field.non_negative');
      }
      if (!Number.isFinite(damaged) || damaged < 0) {
        errors[`${line.id}:damaged_qty`] = this.i18n.t('inventory.field.non_negative');
      } else if (Number.isFinite(received) && received >= 0 && received + damaged > dispatched) {
        errors[`${line.id}:damaged_qty`] = this.i18n.t('inventory.transfer.receive.error_sum');
        errors[`${line.id}:general`] = this.i18n.t('inventory.transfer.receive.error_sum');
      }
      if (
        receivedRaw
        && Number.isFinite(received)
        && received >= 0
        && received < dispatched
        && !(this.reasonCode()[line.id] ?? '').trim()
      ) {
        errors[`${line.id}:reason_code`] = this.i18n.t('inventory.error.INV_DISCREPANCY_REASON_REQUIRED');
      }
    }
    this.lineErrors.set(errors);
    if (Object.keys(errors).length) {
      this.focusFirstError(errors);
      return false;
    }
    return true;
  }

  private errorInputId(lineId: string, field: string): string {
    switch (field) {
      case 'received_qty':
        return `inventory-transfer-receive-input-received-${lineId}`;
      case 'damaged_qty':
        return `inventory-transfer-receive-input-damaged-${lineId}`;
      case 'reason_code':
        return `inventory-transfer-receive-input-reason-${lineId}`;
      case 'bin_id':
        return this.status() === 'IN_TRANSIT'
          ? `inventory-transfer-receive-input-bin-${lineId}`
          : `inventory-transfer-input-bin-${lineId}`;
      case 'lot_id':
        return `inventory-transfer-input-lot-${lineId}`;
      case 'serial_ids':
        return `inventory-transfer-input-serial-${lineId}`;
      default:
        return '';
    }
  }

  private focusFirstError(errors: Record<string, string>): void {
    if (typeof document === 'undefined') {
      return;
    }
    const fields = ['received_qty', 'damaged_qty', 'reason_code', 'lot_id', 'serial_ids', 'bin_id'];
    let targetId = '';
    for (const line of this.lines()) {
      for (const field of fields) {
        if (!errors[`${line.id}:${field}`]) {
          continue;
        }
        targetId = this.errorInputId(line.id, field);
        if (targetId) {
          break;
        }
      }
      if (targetId) {
        break;
      }
    }
    if (!targetId) {
      return;
    }
    setTimeout(() => {
      const element = document.getElementById(targetId) as HTMLElement | null;
      if (!element) {
        return;
      }
      element.scrollIntoView({ block: 'nearest' });
      element.focus();
    }, 0);
  }

  dispatch(): void {
    const voucher = this.voucher();
    if (!voucher || this.busy()) {
      return;
    }
    if (!this.validateDispatchLines()) {
      this.state.patch({ step: 1 });
      return;
    }
    this.busy.set(true);
    this.confirmError.set('');
    const lines = this.lines().map((line) => ({
      line_id: line.id,
      lot_id: this.isLotTracking(line) ? (this.lotIds()[line.id] || line.lot_id || null) : null,
      serial_ids: this.isSerialTracking(line) ? (this.serialIds()[line.id] ?? line.serial_ids ?? null) : null,
      bin_id: this.showFromBin() ? (this.binIds()[line.id] || line.bin_id || null) : null,
    }));
    this.api.dispatchTransfer(voucher.id, { lines }).subscribe({
      next: () => {
        this.busy.set(false);
        this.toast.notify('success', 'inventory.toast.transfer_dispatched', { voucher_no: voucher.voucher_no });
        this.state.patch({ step: 1 });
        this.reload();
      },
      error: (err: ApiErrorResponse) => {
        this.busy.set(false);
        this.applyError(err, true);
      },
    });
  }

  receive(): void {
    const voucher = this.voucher();
    if (!voucher || this.busy()) {
      return;
    }
    if (!this.validateReceiveLines()) {
      this.state.patch({ step: 1 });
      return;
    }
    this.busy.set(true);
    this.confirmError.set('');
    const lines = this.lines().map((line) => {
      const received = Number(this.receivedQty()[line.id] ?? 0);
      const damaged = Number(this.damagedQty()[line.id] ?? 0);
      const dispatched = Number(line.base_qty ?? line.qty ?? 0);
      const gap = dispatched - received;
      return {
        line_id: line.id,
        received_qty: received,
        damaged_qty: damaged,
        reason_code: gap > 0 ? (this.reasonCode()[line.id] ?? '').trim() : null,
        bin_id: this.showToBin() ? (this.receiveBinIds()[line.id] || null) : null,
      };
    });
    this.api.receiveTransfer(voucher.id, { lines }).subscribe({
      next: (res) => {
        this.busy.set(false);
        const status = String(res.data?.status ?? '');
        if (status === 'RECEIVED_WITH_DISCREPANCY') {
          this.toast.notify('success', 'inventory.toast.transfer_received_discrepancy', {
            voucher_no: voucher.voucher_no,
          });
        } else {
          this.toast.notify('success', 'inventory.toast.transfer_posted', { voucher_no: voucher.voucher_no });
        }
        this.state.patch({ step: 3 });
        this.reload();
      },
      error: (err: ApiErrorResponse) => {
        this.busy.set(false);
        this.applyError(err, false);
      },
    });
  }

  openResolve(lineId: string): void {
    this.resolveError.set('');
    this.resolution.set('DISPOSED');
    this.resolveReason.set('');
    this.state.patch({ resolveLine: lineId });
  }

  closeResolve(): void {
    this.state.patch({ resolveLine: null });
  }

  submitResolve(): void {
    const voucher = this.voucher();
    const target = this.resolveTarget();
    if (!voucher || !target || this.busy()) {
      return;
    }
    if (!this.resolveReason().trim()) {
      this.resolveError.set(this.i18n.t('inventory.error.INV_DISCREPANCY_REASON_REQUIRED'));
      return;
    }
    this.busy.set(true);
    this.resolveError.set('');
    this.api.resolveDiscrepancy(voucher.id, {
      line_id: target.line_id,
      resolution: this.resolution(),
      reason: this.resolveReason().trim(),
    }).subscribe({
      next: () => {
        this.busy.set(false);
        this.toast.notify('success', 'inventory.toast.discrepancy_resolved', {
          voucher_no: voucher.voucher_no,
        });
        this.state.patch({ resolveLine: null });
        this.reload();
      },
      error: (err: ApiErrorResponse) => {
        this.busy.set(false);
        const mapped = this.errors.map(err);
        this.resolveError.set(mapped.message);
      },
    });
  }

  reload(): void {
    const id = this.voucherId();
    if (!id) {
      return;
    }
    this.loadedId = '';
    this.load(id);
  }

  goToReverse(): void {
    const voucher = this.voucher();
    if (voucher) {
      this.openReverse.emit({ kind: 'transfer', id: voucher.id });
    }
  }

  audit(): void {
    const voucher = this.voucher();
    if (voucher) {
      this.openAudit.emit(voucher.id);
    }
  }

  openLinkedVoucher(targetId: string): void {
    if (!targetId) {
      return;
    }
    this.loadedId = '';
    this.state.patch({ drawer: 'transfer', id: targetId, step: 1, confirm: null, resolveLine: null });
  }

  private applyError(err: ApiErrorResponse, dispatchContext: boolean): void {
    const mapped = this.errors.map(err);
    const fields: Record<string, string> = {};
    const lineErrors: Record<string, string> = { ...this.lineErrors() };
    const lines = this.lines();
    for (const item of mapped.fields) {
      const field = item.field;
      if (!field) {
        continue;
      }
      const lineMatch = /^lines\[([^\]]+)\]\.(.+)$/.exec(field);
      if (lineMatch) {
        let lineId = lineMatch[1];
        if (/^\d+$/.test(lineId)) {
          lineId = lines[Number(lineId)]?.id ?? lineId;
        }
        lineErrors[`${lineId}:${lineMatch[2]}`] = item.message;
        lineErrors[`${lineId}:general`] = item.message;
        continue;
      }
      fields[field] = item.message;
    }
    this.fieldErrors.set(fields);
    this.lineErrors.set(lineErrors);
    const hasInline = Object.keys(lineErrors).length > 0 || Object.keys(fields).length > 0;
    this.confirmError.set(hasInline ? '' : mapped.message);
    this.errorText.set(hasInline ? '' : mapped.message);
    if (err?.code === 'ERR_VOUCHER_INVALID_STATE') {
      this.reload();
    }
  }

  warehouseText(code: string | null | undefined, name: string | null | undefined): string {
    return codeNameLabel(code, name);
  }

  requestClose(): void {
    this.state.patch({ drawer: null, id: null, step: null, confirm: null, resolveLine: null });
    this.close.emit();
  }

  private createNextEmitted = false;

  /** DES-UI-S13-005 §4.4 — warehouse code for "new voucher for the same warehouse". */
  createNextWarehouseCode(): string {
    const v = this.voucher();
    const raw = String((v as any)?.from_warehouse_code || (v as any)?.warehouse_code || this.ctx.effectiveCode() || '').trim();
    return raw;
  }

  canCreateNext(): boolean {
    return this.canCreate() && Boolean(this.createNextWarehouseCode());
  }

  emitCreateNext(): void {
    if (this.createNextEmitted || !this.canCreateNext()) {
      return;
    }
    this.createNextEmitted = true;
    this.createNext.emit({ kind: 'transfer', warehouseCode: this.createNextWarehouseCode() });
  }
}
