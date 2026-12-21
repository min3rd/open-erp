import { ChangeDetectionStrategy, Component, computed, DestroyRef, effect, inject, input, output, signal } from '@angular/core';
import { CommonModule } from '@angular/common';
import {
  ApiErrorResponse,
  DetailItemComponent,
  DetailListComponent,
  DrawerComponent,
  I18nService,
  SharpButtonComponent,
  SharpInputComponent,
  SharpToggleComponent,
  SkeletonComponent,
  TranslatePipe,

  FormActionsComponent
} from '@shared';
import {
  InventoryApiService,
  StocktakeDto,
  StocktakeLineDto,
  VoucherDto,
} from '../core/inventory-api.service';
import { InventoryListStateService } from '../core/inventory-list-state.service';
import { InventoryErrorMapper } from '../core/inventory-error.mapper';
import { InventoryToastService } from '../core/inventory-toast.service';
import { InventoryWorkingContextService } from '../core/inventory-working-context.service';
import { formatDate, formatQty } from '../core/inventory-display.util';
import { bindConfirmEscape, focusInventoryElement } from '../core/inventory-confirm-escape';
import {
  ConfirmLine,
  InventoryConfirmSummaryComponent,
} from './inventory-confirm-summary.component';
import { InventoryStepDef, InventoryStepperComponent } from './inventory-stepper.component';
import { InventoryToastStackComponent } from './inventory-toast-stack.component';

/** F8 — stocktake blind counting, review, threshold approve, vouchers. */
@Component({
  selector: 'app-inventory-stocktake-drawer',
  standalone: true,
  imports: [
    CommonModule,
    DrawerComponent,
    DetailListComponent,
    DetailItemComponent,
    SharpButtonComponent,
    SharpInputComponent,
    SharpToggleComponent,
    SkeletonComponent,
    TranslatePipe,
    InventoryStepperComponent,
    InventoryConfirmSummaryComponent,
    InventoryToastStackComponent,

    FormActionsComponent
  ],
  changeDetection: ChangeDetectionStrategy.OnPush,
  templateUrl: './inventory-stocktake-drawer.component.html',
})
export class InventoryStocktakeDrawerComponent {
  private api = inject(InventoryApiService);
  private i18n = inject(I18nService);
  private errors = inject(InventoryErrorMapper);
  private toast = inject(InventoryToastService);
  private ctx = inject(InventoryWorkingContextService);
  private state = inject(InventoryListStateService);
  private destroyRef = inject(DestroyRef);

  readonly session = input<StocktakeDto | null>(null);
  readonly canManage = input(false);
  readonly canApprove = input(false);
  readonly canAudit = input(false);
  readonly canCreate = input(false);

  readonly close = output<void>();
  readonly saved = output<void>();
  readonly openAudit = output<string>();
  readonly voucherOpen = output<{ voucherType: string; id: string }>();
  readonly createNext = output<{ kind: 'stocktake'; warehouseCode: string }>();

  readonly sessionState = signal<StocktakeDto | null>(null);
  readonly lines = signal<StocktakeLineDto[]>([]);
  readonly vouchers = signal<VoucherDto[]>([]);
  readonly loading = signal(false);
  readonly vouchersLoading = signal(false);
  readonly busy = signal(false);
  readonly errorText = signal('');
  readonly bannerError = signal('');
  readonly confirmError = signal('');
  readonly countError = signal('');
  readonly rowErrors = signal<Record<string, string>>({});
  readonly countValues = signal<Record<string, string>>({});

  private loadedId = '';
  private defaultsPatched = false;

  readonly status = computed(() => String(this.sessionState()?.status ?? ''));
  readonly blind = computed(() => Boolean(this.sessionState()?.blind_count));
  readonly isBlindCounting = computed(() => this.blind() && this.status() === 'COUNTING');
  readonly thresholdCheck = computed(() => this.state.get('threshold_check') !== '0');
  readonly confirmParam = computed(() => this.state.get('confirm'));
  readonly step = computed(() => {
    const raw = this.state.getNumber('step', 0);
    if (raw >= 1 && raw <= 3) {
      return raw;
    }
    const st = this.status();
    if (st === 'REVIEWING') {
      return 2;
    }
    if (st === 'POSTED') {
      return 3;
    }
    return 1;
  });

  readonly steps: InventoryStepDef[] = [
    { n: 1, labelKey: 'inventory.step.stocktake.1' },
    { n: 2, labelKey: 'inventory.step.stocktake.2' },
    { n: 3, labelKey: 'inventory.step.stocktake.3' },
  ];

  readonly varianceCount = computed(
    () => this.lines().filter((line) => Number(line.variance_qty ?? 0) !== 0).length,
  );
  readonly absVarianceTotal = computed(() =>
    this.lines().reduce((sum, line) => sum + Math.abs(Number(line.variance_qty ?? 0)), 0),
  );

  readonly reviewSummaryLines = computed<ConfirmLine[]>(() => {
    const session = this.sessionState();
    return [
      { labelKey: 'inventory.field.warehouse', valueKey: this.scopeLabel() },
      { labelKey: 'inventory.stocktake.line_count', value: String(this.lines().length) },
      { labelKey: 'inventory.stocktake.summary.counted', value: String(this.countedFilled()) },
      {
        labelKey: 'inventory.stocktake.field.snapshot_at',
        value: formatDate(session?.snapshot_at),
      },
    ];
  });

  readonly approveSummaryLines = computed<ConfirmLine[]>(() => {
    const session = this.sessionState();
    return [
      {
        labelKey: 'inventory.stocktake.summary.lines',
        value: String(this.lines().length),
      },
      {
        labelKey: 'inventory.stocktake.summary.variance_lines',
        value: String(this.varianceCount()),
      },
      {
        labelKey: 'inventory.stocktake.summary.abs_variance',
        value: formatQty(this.absVarianceTotal()),
      },
      {
        labelKey: 'inventory.stocktake.threshold.field',
        valueKey: this.thresholdCheck()
          ? 'inventory.stocktake.threshold.on'
          : 'inventory.stocktake.threshold.off',
      },
      {
        labelKey: 'inventory.field.snapshot_at',
        value: formatDate(session?.snapshot_at),
      },
    ];
  });

  constructor() {
    effect(() => {
      const input = this.session();
      if (!input || input.id === this.loadedId) {
        return;
      }
      this.loadedId = input.id;
      this.sessionState.set(input);
      this.errorText.set('');
      this.bannerError.set('');
      this.confirmError.set('');
      this.countError.set('');
      this.rowErrors.set({});
      this.vouchers.set([]);
      this.patchDefaults();
      this.loadLines(input.id, true);
      if (String(input.status) === 'POSTED') {
        this.loadVouchers(input.id);
      }
    });
    bindConfirmEscape(
      () => this.confirmParam() === 'review' || this.confirmParam() === 'approve',
      () => this.cancelConfirm(),
      this.destroyRef,
    );
  }

  private patchDefaults(): void {
    if (this.defaultsPatched) {
      return;
    }
    this.defaultsPatched = true;
    const patch: Record<string, string | number> = {};
    if (!this.state.has('lineSize')) {
      patch['lineSize'] = 20;
    }
    if (!this.state.has('linePage')) {
      patch['linePage'] = 0;
    }
    if (!this.state.has('step')) {
      const st = String(this.sessionState()?.status ?? 'DRAFT');
      patch['step'] = st === 'POSTED' ? 3 : st === 'REVIEWING' ? 2 : 1;
    }
    if (Object.keys(patch).length) {
      this.state.patch(patch, true);
    }
  }

  private lineSize(): number {
    const raw = this.state.getNumber('lineSize', 20);
    if (!Number.isFinite(raw)) {
      return 20;
    }
    return Math.min(200, Math.max(1, Math.trunc(raw)));
  }

  private loadLines(id: string, initial: boolean): void {
    if (initial) {
      this.loading.set(true);
    }
    const size = this.lineSize();
    const collected: StocktakeLineDto[] = [];
    const fetchPage = (page: number): void => {
      this.api.stocktakeLines(id, { page, size }).subscribe({
        next: (res) => {
          if (id !== this.loadedId) {
            return;
          }
          const data = res.data;
          const items = data?.items ?? [];
          collected.push(...items);
          const totalItems = Number(data?.total_items ?? 0);
          const totalPages = Number(data?.total_pages ?? 0);
          const hasMorePages = totalPages > 0 && page + 1 < totalPages;
          const hasMoreItems = totalItems > 0 && collected.length < totalItems && items.length > 0;
          const hasMoreBySize = items.length >= size && totalPages === 0 && totalItems === 0;
          if (hasMorePages || hasMoreItems || hasMoreBySize) {
            fetchPage(page + 1);
            return;
          }
          this.lines.set(collected);
          this.seedCountValues(collected);
          this.loading.set(false);
        },
        error: (err: ApiErrorResponse) => {
          if (id !== this.loadedId) {
            return;
          }
          this.loading.set(false);
          this.lines.set([]);
          this.errorText.set(this.errors.text(err));
        },
      });
    };
    fetchPage(0);
  }

  private seedCountValues(items: StocktakeLineDto[]): void {
    const values = { ...this.countValues() };
    for (const line of items) {
      if (values[line.id] !== undefined) {
        continue;
      }
      if (line.counted_qty !== null && line.counted_qty !== undefined && Number(line.counted_qty) >= 0) {
        values[line.id] = String(line.counted_qty);
      }
    }
    this.countValues.set(values);
  }

  private loadVouchers(id: string): void {
    this.vouchersLoading.set(true);
    this.api.stocktakeVouchers(id).subscribe({
      next: (res) => {
        if (id !== this.loadedId) {
          return;
        }
        this.vouchers.set(res.data?.items ?? []);
        this.vouchersLoading.set(false);
      },
      error: () => {
        if (id !== this.loadedId) {
          return;
        }
        this.vouchers.set([]);
        this.vouchersLoading.set(false);
      },
    });
  }

  reload(): void {
    const id = this.loadedId;
    if (!id) {
      return;
    }
    this.errorText.set('');
    this.loadLines(id, true);
  }

  reloadAll(): void {
    const id = this.loadedId;
    if (!id) {
      return;
    }
    this.loadLines(id, true);
    if (this.status() === 'POSTED') {
      this.loadVouchers(id);
    }
  }

  /* ------------------------------ display ------------------------------ */

  scopeLabel(): string {
    // BUG-741: reuse the existing scope_type enum keys (FULL/CYCLE) instead of
    // emitting a non-existent `inventory.stocktake.scope.*` key.
    const raw = String(this.sessionState()?.scope_type || 'FULL').trim().toUpperCase();
    const scope = raw === 'CYCLE' ? 'CYCLE' : 'FULL';
    return `enum.inventory.scope_type.${scope}`;
  }

  qtyText(value: unknown): string {
    return formatQty(value);
  }

  dateText(value: unknown): string {
    return formatDate(value);
  }

  signedQty(value: unknown): string {
    const num = Number(value ?? 0);
    if (!Number.isFinite(num) || num === 0) {
      return '0';
    }
    return num > 0 ? `+${formatQty(num)}` : `-${formatQty(Math.abs(num))}`;
  }

  varianceIsDanger(value: unknown): boolean {
    return Math.abs(Number(value ?? 0)) > 1;
  }

  countValue(lineId: string): string {
    return this.countValues()[lineId] ?? '';
  }

  rowError(lineId: string): string {
    return this.rowErrors()[lineId] ?? '';
  }

  signedVariance(line: StocktakeLineDto): number {
    const variance = line.variance_qty;
    if (variance !== null && variance !== undefined) {
      return Number(variance);
    }
    const system = Number(line.system_qty ?? 0);
    const counted = Number(line.counted_qty ?? 0);
    return counted - system;
  }

  countedFilled(): number {
    return this.countValues() ? Object.values(this.countValues()).filter((v) => (v ?? '').trim() !== '').length : 0;
  }

  voucherTypeLabel(value: string): string {
    return this.i18n.t(`enum.inventory.voucher_type.${value}`);
  }

  voucherStatusLabel(value: string): string {
    return this.i18n.t(`enum.inventory.voucher_status.${value}`);
  }

  /* ------------------------------ actions ------------------------------ */

  setCount(lineId: string, value: string): void {
    this.countValues.set({ ...this.countValues(), [lineId]: value });
    if (this.countError()) {
      this.countError.set('');
    }
  }

  start(): void {
    const session = this.sessionState();
    if (!session || this.busy() || !this.canManage()) {
      return;
    }
    this.busy.set(true);
    this.bannerError.set('');
    this.api.startStocktake(session.id).subscribe({
      next: (res) => {
        this.busy.set(false);
        this.applyStatus(res.data?.status ?? 'COUNTING');
        this.toast.notify('success', 'inventory.stocktake.toast.started', {
          session_no: session.session_no,
        });
        this.state.patch({ step: 1, confirm: null });
        this.reload();
        this.saved.emit();
      },
      error: (err: ApiErrorResponse) => {
        this.busy.set(false);
        this.handleActionError(err, 'banner');
      },
    });
  }

  saveCounts(): void {
    const session = this.sessionState();
    if (!session || this.busy() || !this.canManage()) {
      return;
    }
    this.countError.set('');
    this.bannerError.set('');
    const errors: Record<string, string> = {};
    const payload: { line_id: string; counted_qty: number }[] = [];
    for (const line of this.lines()) {
      const raw = (this.countValues()[line.id] ?? '').trim();
      if (raw === '') {
        continue;
      }
      const value = Number(raw);
      if (!Number.isFinite(value) || value < 0) {
        errors[line.id] = this.i18n.t('inventory.field.non_negative');
        continue;
      }
      payload.push({ line_id: line.id, counted_qty: value });
    }
    this.rowErrors.set(errors);
    if (Object.keys(errors).length) {
      return;
    }
    if (!payload.length) {
      this.countError.set(this.i18n.t('inventory.stocktake.error.no_counts'));
      return;
    }
    this.busy.set(true);
    this.api.saveCounts(session.id, { lines: payload }).subscribe({
      next: () => {
        this.busy.set(false);
        this.toast.notify('success', 'inventory.stocktake.toast.count_saved', {
          count: payload.length,
        });
        this.reload();
        this.saved.emit();
      },
      error: (err: ApiErrorResponse) => {
        this.busy.set(false);
        this.handleActionError(err, 'count');
      },
    });
  }

  openReviewConfirm(): void {
    if (!this.canManage() || this.status() !== 'COUNTING') {
      return;
    }
    this.confirmError.set('');
    this.state.patch({ confirm: 'review' });
  }

  confirmReview(): void {
    const session = this.sessionState();
    if (!session || this.busy() || !this.canManage()) {
      return;
    }
    this.busy.set(true);
    this.confirmError.set('');
    this.api.reviewStocktake(session.id).subscribe({
      next: (res) => {
        this.busy.set(false);
        this.applyStatus(res.data?.status ?? 'REVIEWING');
        this.toast.notify('success', 'inventory.stocktake.toast.reviewed', {
          session_no: session.session_no,
        });
        this.state.patch({ confirm: null, step: 2 });
        this.reload();
        this.saved.emit();
      },
      error: (err: ApiErrorResponse) => {
        this.busy.set(false);
        this.handleActionError(err, 'confirm');
      },
    });
  }

  setThresholdCheck(checked: boolean): void {
    this.state.patch({ threshold_check: checked ? null : '0', confirm: null });
  }

  openApproveConfirm(): void {
    if (!this.canApprove() || this.status() !== 'REVIEWING') {
      return;
    }
    this.confirmError.set('');
    this.rowErrors.set({});
    this.state.patch({ confirm: 'approve' });
  }

  confirmApprove(): void {
    const session = this.sessionState();
    if (!session || this.busy() || !this.canApprove()) {
      return;
    }
    this.busy.set(true);
    this.confirmError.set('');
    this.rowErrors.set({});
    this.bannerError.set('');
    this.api.approveStocktake(session.id, this.thresholdCheck()).subscribe({
      next: (res) => {
        this.busy.set(false);
        this.applyStatus(res.data?.status ?? 'POSTED');
        this.toast.notify('success', 'inventory.stocktake.toast.posted', {
          session_no: session.session_no,
        });
        this.state.patch({ confirm: null, step: 3 });
        this.loadLines(session.id, false);
        this.loadVouchers(session.id);
        this.saved.emit();
      },
      error: (err: ApiErrorResponse) => {
        this.busy.set(false);
        this.handleApproveError(err);
      },
    });
  }

  cancelConfirm(): void {
    const mode = this.state.get('confirm');
    this.confirmError.set('');
    this.state.patch({ confirm: null });
    focusInventoryElement(mode === 'approve' ? 'inventory-stocktake-btn-approve' : 'inventory-stocktake-btn-review');
  }

  openVoucher(voucher: VoucherDto): void {
    this.voucherOpen.emit({ voucherType: String(voucher.voucher_type), id: voucher.id });
  }

  audit(): void {
    const session = this.sessionState();
    if (session) {
      this.openAudit.emit(session.id);
    }
  }

  requestClose(): void {
    this.state.patch({
      drawer: null,
      id: null,
      step: null,
      confirm: null,
      threshold_check: null,
    });
    this.close.emit();
  }

  private applyStatus(next: string): void {
    const current = this.sessionState();
    if (current) {
      this.sessionState.set({ ...current, status: next });
    }
  }

  private handleActionError(err: ApiErrorResponse, context: 'banner' | 'count' | 'confirm'): void {
    const mapped = this.errors.map(err);
    const rowErrors: Record<string, string> = { ...this.rowErrors() };
    for (const item of mapped.fields) {
      const field = item.field ?? '';
      const lineMatch = /^lines\[([^\]]+)\]\.(.+)$/.exec(field);
      if (lineMatch) {
        rowErrors[lineMatch[1]] = item.message;
      }
    }
    this.rowErrors.set(rowErrors);
    const hasRowErrors = Object.keys(rowErrors).length > 0;
    if (context === 'count') {
      this.countError.set(hasRowErrors ? '' : mapped.message);
    } else if (context === 'confirm') {
      this.confirmError.set(hasRowErrors ? '' : mapped.message);
    } else {
      this.bannerError.set(hasRowErrors ? '' : mapped.message);
    }
    if (err?.code === 'INV_STOCKTAKE_INVALID_STATE' || err?.code === 'ERR_VOUCHER_INVALID_STATE') {
      this.reloadAll();
    }
  }

  private handleApproveError(err: ApiErrorResponse): void {
    const mapped = this.errors.map(err);
    const rowErrors: Record<string, string> = {};
    const lines = this.lines();
    let fieldMatched = false;
    const rawParams = this.rawParams(err);
    for (const item of mapped.fields) {
      const field = item.field ?? '';
      const lineMatch = /^lines\[([^\]]+)\]\./.exec(field);
      if (lineMatch) {
        let lineId = lineMatch[1];
        if (/^\d+$/.test(lineId)) {
          lineId = lines[Number(lineId)]?.id ?? lineId;
        }
        rowErrors[lineId] = item.message;
        fieldMatched = true;
        continue;
      }
      if (field === 'line_id') {
        const lineId = typeof rawParams['line_id'] === 'string' ? rawParams['line_id'] : '';
        if (lineId) {
          rowErrors[lineId] = item.message;
          fieldMatched = true;
        }
        continue;
      }
      if (field === 'variance_qty') {
        fieldMatched = true;
      }
    }
    if (!fieldMatched && err?.code === 'INV_VARIANCE_THRESHOLD') {
      const lineId = typeof rawParams['line_id'] === 'string' ? rawParams['line_id'] : '';
      const message = mapped.message;
      if (lineId) {
        rowErrors[lineId] = message;
      } else if (lines.length) {
        for (const line of lines) {
          if (this.varianceIsDanger(this.signedVariance(line))) {
            rowErrors[line.id] = message;
          }
        }
      }
      fieldMatched = true;
    }
    this.rowErrors.set(rowErrors);
    this.bannerError.set('');
    if (err?.code === 'SOD_VIOLATION') {
      this.confirmError.set(
        `${mapped.message} ${this.i18n.t('inventory.stocktake.sod.hint')}`,
      );
      return;
    }
    if (err?.code === 'ERR_PERIOD_CLOSED') {
      this.confirmError.set(mapped.message);
      return;
    }
    if (err?.code === 'INV_STOCKTAKE_INVALID_STATE' || err?.code === 'ERR_VOUCHER_INVALID_STATE') {
      this.bannerError.set(mapped.message);
      this.confirmError.set('');
      this.reloadAll();
      return;
    }
    if (fieldMatched) {
      this.confirmError.set('');
      return;
    }
    this.confirmError.set(mapped.message);
  }

  private rawParams(err: ApiErrorResponse): Record<string, unknown> {
    const params = err?.params;
    return params && typeof params === 'object' ? (params as Record<string, unknown>) : {};
  }

  private createNextEmitted = false;

  /** DES-UI-S13-005 §4.4 — warehouse code for "new voucher for the same warehouse". */
  createNextWarehouseCode(): string {
    const data = this.sessionState() ?? this.session();
    const raw = String((data as any)?.warehouse_code || this.ctx.effectiveCode() || '').trim();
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
    this.createNext.emit({ kind: 'stocktake', warehouseCode: this.createNextWarehouseCode() });
  }
}
