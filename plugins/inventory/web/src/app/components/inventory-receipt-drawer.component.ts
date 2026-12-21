import { ChangeDetectionStrategy, Component, computed, effect, inject, input, output, signal } from '@angular/core';
import { CommonModule } from '@angular/common';
import { forkJoin } from 'rxjs';
import {
  ApiErrorResponse,
  DateFieldComponent,
  DetailItemComponent,
  DetailListComponent,
  DrawerComponent,
  I18nService,
  SharpButtonComponent,
  SharpInputComponent,
  SkeletonComponent,
  TranslatePipe,

  FormActionsComponent,
  FormGridComponent
} from '@shared';
import {
  InventoryApiService,
  VoucherDto,
  VoucherLineDto,
} from '../core/inventory-api.service';
import { InventoryListStateService } from '../core/inventory-list-state.service';
import { InventoryErrorMapper } from '../core/inventory-error.mapper';
import { InventoryToastService } from '../core/inventory-toast.service';
import { InventoryWorkingContextService } from '../core/inventory-working-context.service';
import { focusInventoryElement } from '../core/inventory-confirm-escape';
import { codeNameLabel, formatDate, formatQty } from '../core/inventory-display.util';
import { InventoryBinPickerComponent } from './inventory-bin-picker.component';
import { InventorySerialInputComponent } from './inventory-serial-input.component';
import { InventoryStepDef, InventoryStepperComponent } from './inventory-stepper.component';
import { InventoryToastStackComponent } from './inventory-toast-stack.component';

interface MissingLineSummary {
  lineId: string;
  label: string;
  expected: string;
  actual: string;
}

/** F5 — receipt detail: submit, receive (partial/backorder), QC pass/fail, reverse links. */
@Component({
  selector: 'app-inventory-receipt-drawer',
  standalone: true,
  imports: [
    CommonModule,
    DrawerComponent,
    DetailListComponent,
    DetailItemComponent,
    SharpButtonComponent,
    SharpInputComponent,
    DateFieldComponent,
    SkeletonComponent,
    TranslatePipe,
    InventoryBinPickerComponent,
    InventorySerialInputComponent,
    InventoryStepperComponent,
    InventoryToastStackComponent,

    FormActionsComponent,
    FormGridComponent
  ],
  changeDetection: ChangeDetectionStrategy.OnPush,
  templateUrl: './inventory-receipt-drawer.component.html',
})
export class InventoryReceiptDrawerComponent {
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
  readonly createNext = output<{ kind: 'receipt'; warehouseCode: string }>();

  readonly voucher = signal<VoucherDto | null>(null);
  readonly lines = signal<VoucherLineDto[]>([]);
  readonly loading = signal(false);
  readonly busy = signal(false);
  readonly errorText = signal('');
  readonly fieldErrors = signal<Record<string, string>>({});
  readonly lineErrors = signal<Record<string, string>>({});
  readonly trackingMap = signal<Record<string, string>>({});
  readonly binMode = signal('NONE');

  readonly actualQty = signal<Record<string, string>>({});
  readonly lotNo = signal<Record<string, string>>({});
  readonly expiryDate = signal<Record<string, string>>({});
  readonly serialIds = signal<Record<string, string[]>>({});
  readonly binIds = signal<Record<string, string>>({});
  readonly qcPass = signal<Record<string, string>>({});
  readonly qcFail = signal<Record<string, string>>({});
  readonly qcLineError = signal<Record<string, string>>({});
  readonly partialActionError = signal('');
  readonly lastPartialAction = signal('');

  private loadedId = '';
  readonly step = computed(() => {
    const raw = this.state.getNumber('step', 1);
    return Number.isInteger(raw) && raw >= 1 && raw <= 3 ? raw : 1;
  });

  readonly status = computed(() => String(this.voucher()?.status ?? ''));
  readonly showBinPicker = computed(() => this.binMode() !== 'NONE');
  readonly steps: InventoryStepDef[] = [
    { n: 1, labelKey: 'inventory.step.receipt.1' },
    { n: 2, labelKey: 'inventory.step.receipt.2' },
    { n: 3, labelKey: 'inventory.step.receipt.3' },
  ];

  readonly missingLines = computed<MissingLineSummary[]>(() => {
    return this.lines()
      .filter((line) => {
        const actual = Number(this.actualQty()[line.id] ?? line.actual_qty ?? line.expected_qty ?? 0);
        const expected = Number(line.expected_qty ?? 0);
        return Number.isFinite(actual) && Number.isFinite(expected) && actual < expected;
      })
      .map((line) => ({
        lineId: line.id,
        label: `${line.sku_code || ''} ${line.sku_name || ''}`.trim(),
        expected: formatQty(line.expected_qty),
        actual: formatQty(this.actualQty()[line.id] ?? line.actual_qty ?? ''),
      }));
  });

  /**
   * BUG-734 contract (BE §3.2): only lines explicitly waiting for QC
   * (`qc_status === "PENDING"`) belong to the QC queue. Lines without QC
   * (`qc_status` null/"") were already posted at receive and are never sent
   * to POST /qc.
   */
  readonly qcPendingLines = computed(() =>
    this.lines().filter((line) => String(line.qc_status ?? '').toUpperCase() === 'PENDING'));

  readonly backorderVoucherId = computed(() => {
    const line = this.lines().find((item) => Boolean(item.backorder_voucher_id));
    return line?.backorder_voucher_id ?? '';
  });

  readonly qcResultLines = computed(() =>
    this.lines().filter((line) => Boolean(line.qc_status)));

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
      voucher: this.api.getReceipt(id),
      lines: this.api.receiptLines(id),
    }).subscribe({
      next: ({ voucher, lines }) => {
        const data = voucher.data ?? null;
        this.voucher.set(data);
        this.loadLines(lines.data?.items ?? []);
        this.loading.set(false);
        if (data?.warehouse_id) {
          this.api.getWarehouse(data.warehouse_id).subscribe({
            next: (res) => this.binMode.set(String(res.data?.bin_mode ?? 'NONE')),
            error: () => this.binMode.set('NONE'),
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
    // BUG-732: a new record snapshot invalidates any cached per-line QC error.
    this.qcLineError.set({});
    const actual: Record<string, string> = {};
    const lot: Record<string, string> = {};
    const expiry: Record<string, string> = {};
    const serials: Record<string, string[]> = {};
    const bins: Record<string, string> = {};
    const pass: Record<string, string> = {};
    const fail: Record<string, string> = {};
    for (const line of items) {
      const preferredActual = line.actual_qty ?? line.expected_qty ?? line.qty;
      if (preferredActual !== null && preferredActual !== undefined) {
        actual[line.id] = String(preferredActual);
        pass[line.id] = String(line.actual_qty ?? preferredActual);
      }
      if (line.lot_no) {
        lot[line.id] = line.lot_no;
      }
      if (line.expiry_date) {
        expiry[line.id] = String(line.expiry_date).slice(0, 10);
      }
      if (line.serial_ids?.length) {
        serials[line.id] = [...line.serial_ids];
      }
      if (line.bin_id) {
        bins[line.id] = line.bin_id;
      }
      fail[line.id] = '0';
    }
    this.actualQty.set(actual);
    this.lotNo.set(lot);
    this.expiryDate.set(expiry);
    this.serialIds.set(serials);
    this.binIds.set(bins);
    this.qcPass.set(pass);
    this.qcFail.set(fail);
    this.resolveTracking(items);
  }

  private resolveTracking(items: VoucherLineDto[]): void {
    const map = { ...this.trackingMap() };
    const missing = items
      .filter((line) => !line.tracking_mode && !map[line.sku_id])
      .map((line) => line.sku_id);
    const unique = [...new Set(missing)];
    for (const skuId of unique) {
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

  fieldError(field: string): string {
    return this.fieldErrors()[field] ?? '';
  }

  lineError(lineId: string, field?: string): string {
    const errors = this.lineErrors();
    if (field) {
      return errors[`${lineId}:${field}`] ?? '';
    }
    return errors[`${lineId}:general`] ?? '';
  }

  /**
   * Live QC validation computed from the current record values. Never prefers
   * a stale cached message over the values on screen (BUG-732).
   */
  private liveQcError(lineId: string): string {
    const line = this.lines().find((item) => item.id === lineId);
    if (!line) {
      return '';
    }
    const actual = Number(line.actual_qty ?? this.actualQty()[lineId] ?? 0);
    const pass = Number(this.qcPass()[lineId] ?? '');
    const fail = Number(this.qcFail()[lineId] ?? '');
    if (!Number.isFinite(pass) || !Number.isFinite(fail) || pass < 0 || fail < 0) {
      return this.i18n.t('inventory.error.INV_QC_SUM_MISMATCH');
    }
    if (Math.abs(pass + fail - actual) > 0.0000001) {
      return this.i18n.t('inventory.error.INV_QC_SUM_MISMATCH');
    }
    if (this.isSerialTracking(line) && fail > 0) {
      return this.i18n.t('inventory.receipt.qc.serial_fail_hint');
    }
    return '';
  }

  qcError(lineId: string): string {
    const live = this.liveQcError(lineId);
    if (live) {
      return live;
    }
    return this.qcLineError()[lineId] ?? '';
  }

  setRecord(target: 'actual' | 'lot' | 'expiry' | 'bin' | 'pass' | 'fail', lineId: string, value: string): void {
    switch (target) {
      case 'actual': this.actualQty.set({ ...this.actualQty(), [lineId]: value }); break;
      case 'lot': this.lotNo.set({ ...this.lotNo(), [lineId]: value }); break;
      case 'expiry': this.expiryDate.set({ ...this.expiryDate(), [lineId]: value }); break;
      case 'bin': this.binIds.set({ ...this.binIds(), [lineId]: value }); break;
      case 'pass': this.qcPass.set({ ...this.qcPass(), [lineId]: value }); break;
      case 'fail': this.qcFail.set({ ...this.qcFail(), [lineId]: value }); break;
    }
    if (target === 'pass' || target === 'fail') {
      // BUG-732: editing the QC values invalidates the cached line error.
      this.clearQcLineError(lineId);
      if (this.errorText()) {
        this.errorText.set('');
      }
    }
  }

  private clearQcLineError(lineId: string): void {
    if (!this.qcLineError()[lineId]) {
      return;
    }
    const next = { ...this.qcLineError() };
    delete next[lineId];
    this.qcLineError.set(next);
  }

  setSerialIds(lineId: string, ids: string[]): void {
    this.serialIds.set({ ...this.serialIds(), [lineId]: ids });
  }

  serialInputInit(line: VoucherLineDto): string[] | null {
    return this.serialIds()[line.id] ?? line.serial_ids ?? null;
  }

  onStepChange(next: number): void {
    if (next === this.step()) {
      return;
    }
    if (next > this.step() && this.status() === 'READY_TO_RECEIVE' && this.step() === 1) {
      if (!this.validateReceiveLines()) {
        return;
      }
    }
    if (next > this.step() && this.status() === 'IN_QC' && this.step() === 1) {
      // BUG-732: evaluate live values only; never block on a stale cached error.
      const errors: Record<string, string> = {};
      for (const line of this.qcPendingLines()) {
        const message = this.liveQcError(line.id);
        if (message) {
          errors[line.id] = message;
        }
      }
      if (Object.keys(errors).length) {
        const firstId = Object.keys(errors)[0];
        this.clearQcLineError(firstId);
        this.focusElement(`inventory-receipt-qc-input-pass-${firstId}`);
        return;
      }
      this.qcLineError.set({});
    }
    this.state.patch({ step: next });
  }

  private validateReceiveLines(): boolean {
    const errors: Record<string, string> = {};
    for (const line of this.lines()) {
      const raw = (this.actualQty()[line.id] ?? '').trim();
      const value = Number(raw);
      if (!raw || !Number.isFinite(value) || value <= 0) {
        errors[`${line.id}:actual_qty`] = this.i18n.t('inventory.field.positive');
      }
    }
    this.lineErrors.set(errors);
    if (Object.keys(errors).length) {
      this.focusFirstLineError(errors);
      return false;
    }
    return true;
  }

  private focusFirstLineError(errors: Record<string, string>): void {
    const fields = ['actual_qty', 'lot_no', 'expiry_date', 'serial_ids', 'bin_id'];
    for (const line of this.lines()) {
      for (const field of fields) {
        if (!errors[`${line.id}:${field}`]) {
          continue;
        }
        const target = this.receiptLineInputId(line.id, field);
        if (target) {
          focusInventoryElement(target);
          return;
        }
      }
    }
  }

  private receiptLineInputId(lineId: string, field: string): string {
    switch (field) {
      case 'actual_qty':
        return `inventory-receipt-input-actual-qty-${lineId}`;
      case 'lot_no':
        return `inventory-receipt-input-lot-no-${lineId}`;
      case 'expiry_date':
        return `inventory-receipt-input-expiry-date-${lineId}`;
      case 'serial_ids':
        return `inventory-receipt-input-serial-${lineId}`;
      case 'bin_id':
        return `inventory-receipt-input-bin-${lineId}`;
      default:
        return '';
    }
  }

  submitReceipt(): void {
    const voucher = this.voucher();
    if (!voucher || this.busy()) {
      return;
    }
    this.busy.set(true);
    this.errorText.set('');
    this.api.submitReceipt(voucher.id).subscribe({
      next: () => {
        this.busy.set(false);
        this.toast.notify('success', 'inventory.toast.submitted', { voucher_no: voucher.voucher_no });
        this.state.patch({ step: 1 });
        this.reload();
      },
      error: (err: ApiErrorResponse) => {
        this.busy.set(false);
        this.applyError(err);
      },
    });
  }

  receive(partialAction: '' | 'COMPLETE_SHORT' | 'BACKORDER'): void {
    const voucher = this.voucher();
    if (!voucher || this.busy()) {
      return;
    }
    if (!this.validateReceiveLines()) {
      this.state.patch({ step: 1 });
      return;
    }
    const missing = this.missingLines();
    if (missing.length && !partialAction) {
      this.partialActionError.set(this.i18n.t('inventory.error.INV_PARTIAL_ACTION_REQUIRED'));
      return;
    }
    this.busy.set(true);
    this.errorText.set('');
    this.partialActionError.set('');
    this.lastPartialAction.set(partialAction);
    const lines = this.lines().map((line) => ({
      line_id: line.id,
      actual_qty: Number(this.actualQty()[line.id] ?? 0),
      lot_no: this.isLotTracking(line) ? (this.lotNo()[line.id]?.trim() || null) : null,
      expiry_date: this.isLotTracking(line) ? (this.expiryDate()[line.id]?.trim() || null) : null,
      serial_ids: this.isSerialTracking(line) ? (this.serialIds()[line.id] ?? line.serial_ids ?? null) : null,
      bin_id: this.showBinPicker() ? (this.binIds()[line.id] || null) : null,
    }));
    this.api.receive(voucher.id, {
      lines,
      partial_action: partialAction || null,
    }).subscribe({
      next: (res) => {
        this.busy.set(false);
        const status = String(res.data?.status ?? '');
        if (status === 'IN_QC') {
          this.toast.notify('success', 'inventory.toast.receipt_in_qc', { voucher_no: voucher.voucher_no });
          this.state.patch({ step: 1 });
        } else {
          this.toast.notify('success', 'inventory.toast.receipt_posted', { voucher_no: voucher.voucher_no });
          this.state.patch({ step: 3 });
        }
        this.reload();
      },
      error: (err: ApiErrorResponse) => {
        this.busy.set(false);
        this.applyError(err);
      },
    });
  }

  submitQc(): void {
    const voucher = this.voucher();
    if (!voucher || this.busy()) {
      return;
    }
    // BUG-734: the confirm loop only ever posts lines still waiting for QC.
    const pending = this.qcPendingLines();
    if (!pending.length) {
      this.state.patch({ step: 3 });
      return;
    }
    for (const line of pending) {
      const live = this.liveQcError(line.id);
      if (live) {
        this.qcLineError.set({ ...this.qcLineError(), [line.id]: live });
        this.focusElement(`inventory-receipt-qc-input-pass-${line.id}`);
        return;
      }
    }
    this.busy.set(true);
    this.errorText.set('');
    this.qcLineError.set({});
    const queue = [...pending];
    let finalStatus = '';
    const next = (): void => {
      const line = queue.shift();
      if (!line) {
        this.busy.set(false);
        if (finalStatus === 'POSTED') {
          this.toast.notify('success', 'inventory.toast.receipt_posted', { voucher_no: voucher.voucher_no });
          this.state.patch({ step: 3 });
        }
        this.reload();
        return;
      }
      const pass = Number(this.qcPass()[line.id] ?? 0);
      const fail = Number(this.qcFail()[line.id] ?? 0);
      this.api.recordQc(voucher.id, { line_id: line.id, pass_qty: pass, fail_qty: fail }).subscribe({
        next: (res) => {
          // Read the voucher state after every QC call; stop as soon as it is POSTED.
          finalStatus = String(res.data?.status ?? finalStatus);
          if (finalStatus === 'POSTED') {
            queue.length = 0;
          }
          next();
        },
        error: (err: ApiErrorResponse) => {
          this.busy.set(false);
          if (this.isStaleQcLineError(err)) {
            // Contract §3.2: the line is no longer waiting for QC (already
            // inspected or non-QC). Reload quietly; never retry or toast.
            this.qcLineError.set({});
            this.errorText.set('');
            this.reload();
            return;
          }
          const mapped = this.errors.map(err);
          const message = mapped.message;
          this.qcLineError.set({ ...this.qcLineError(), [line.id]: message });
          this.reload();
        },
      });
    };
    next();
  }

  /** 409 ERR_VOUCHER_INVALID_STATE carrying line_id/qc_status means the line is no longer PENDING. */
  private isStaleQcLineError(err: ApiErrorResponse): boolean {
    if (err?.code !== 'ERR_VOUCHER_INVALID_STATE') {
      return false;
    }
    const params = err?.params;
    if (!params || typeof params !== 'object') {
      return false;
    }
    return Object.prototype.hasOwnProperty.call(params, 'line_id')
      || Object.prototype.hasOwnProperty.call(params, 'qc_status');
  }

  private focusElement(id: string): void {
    if (typeof document === 'undefined' || !id) {
      return;
    }
    setTimeout(() => {
      const element = document.getElementById(id) as HTMLElement | null;
      if (!element) {
        return;
      }
      element.scrollIntoView({ block: 'nearest' });
      element.focus();
    }, 0);
  }

  private reload(): void {
    const id = this.voucherId();
    if (!id) {
      return;
    }
    this.loadedId = '';
    this.load(id);
  }

  goToReverse(): void {
    const voucher = this.voucher();
    if (!voucher) {
      return;
    }
    this.openReverse.emit({ kind: 'receipt', id: voucher.id });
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
    this.state.patch({ drawer: 'receipt', id: targetId, step: 1, confirm: null });
  }

  openBackorderList(): void {
    this.state.patch({ drawer: null, id: null, step: null, status: 'DRAFT', parent: '1', page: null });
  }

  private applyError(err: ApiErrorResponse): void {
    const mapped = this.errors.map(err);
    const fields: Record<string, string> = {};
    const lineErrors: Record<string, string> = {};
    const qcErrors: Record<string, string> = {};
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
        const subField = lineMatch[2];
        lineErrors[`${lineId}:${subField}`] = item.message;
        lineErrors[`${lineId}:general`] = item.message;
        continue;
      }
      if (field === 'partial_action') {
        this.partialActionError.set(item.message);
        continue;
      }
      if (field === 'pass_qty' || field === 'fail_qty' || field === 'line_id') {
        const lineId = String(mapped.params['line_id'] ?? '');
        if (lineId) {
          qcErrors[lineId] = item.message;
        }
        continue;
      }
      fields[field] = item.message;
    }
    if (err?.code === 'INV_PARTIAL_ACTION_REQUIRED' && !this.partialActionError()) {
      this.partialActionError.set(mapped.message);
    }
    if (err?.code === 'INV_QC_SUM_MISMATCH') {
      const lineId = String(err?.params?.['line_id'] ?? mapped.params['line_id'] ?? '');
      if (lineId) {
        qcErrors[lineId] = mapped.message;
      }
    }
    this.fieldErrors.set(fields);
    this.lineErrors.set(lineErrors);
    if (Object.keys(qcErrors).length) {
      this.qcLineError.set(qcErrors);
    }
    if (this.step() === 1 && Object.keys(lineErrors).length) {
      this.focusFirstLineError(lineErrors);
    }
    const hasInline = Object.keys(fields).length > 0
      || Object.keys(lineErrors).length > 0
      || Object.keys(qcErrors).length > 0
      || Boolean(this.partialActionError());
    this.errorText.set(hasInline ? '' : mapped.message);
  }

  warehouseText(v: VoucherDto): string {
    const code = v.to_warehouse_code || v.warehouse_code || v.from_warehouse_code || '';
    const name = v.to_warehouse_name || v.warehouse_name || v.from_warehouse_name || '';
    return codeNameLabel(code, name);
  }

  requestClose(): void {
    this.state.patch({ drawer: null, id: null, step: null, confirm: null });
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
    this.createNext.emit({ kind: 'receipt', warehouseCode: this.createNextWarehouseCode() });
  }
}
