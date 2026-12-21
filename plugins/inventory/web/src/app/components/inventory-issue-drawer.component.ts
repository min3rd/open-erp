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
  SkeletonComponent,
  TranslatePipe,

  FormActionsComponent,
  FormGridComponent
} from '@shared';
import {
  InventoryApiService,
  PickingSuggestionDto,
  VoucherDto,
  VoucherLineDto,
} from '../core/inventory-api.service';
import { InventoryListStateService } from '../core/inventory-list-state.service';
import { InventoryErrorMapper } from '../core/inventory-error.mapper';
import { InventoryToastService } from '../core/inventory-toast.service';
import { InventoryWorkingContextService } from '../core/inventory-working-context.service';
import { focusInventoryElement } from '../core/inventory-confirm-escape';
import { codeNameLabel, formatDate, formatDateOnly, formatQty, slugKey } from '../core/inventory-display.util';
import { InventoryBinPickerComponent } from './inventory-bin-picker.component';
import { InventoryLotPickerComponent } from './inventory-lot-picker.component';
import { InventorySerialInputComponent } from './inventory-serial-input.component';
import { InventoryStepDef, InventoryStepperComponent } from './inventory-stepper.component';
import { InventoryToastStackComponent } from './inventory-toast-stack.component';

/** F6 — issue detail: picking strategy, suggestions, pick, post, reverse links. */
@Component({
  selector: 'app-inventory-issue-drawer',
  standalone: true,
  imports: [
    CommonModule,
    DrawerComponent,
    DetailListComponent,
    DetailItemComponent,
    SharpButtonComponent,
    SharpInputComponent,
    SharpSelectComponent,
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
  templateUrl: './inventory-issue-drawer.component.html',
})
export class InventoryIssueDrawerComponent {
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
  readonly createNext = output<{ kind: 'issue'; warehouseCode: string }>();

  readonly voucher = signal<VoucherDto | null>(null);
  readonly lines = signal<VoucherLineDto[]>([]);
  readonly suggestions = signal<PickingSuggestionDto[]>([]);
  readonly loading = signal(false);
  readonly suggestionsLoading = signal(false);
  readonly busy = signal(false);
  readonly errorText = signal('');
  readonly confirmError = signal('');
  readonly fieldErrors = signal<Record<string, string>>({});
  readonly lineErrors = signal<Record<string, string>>({});
  readonly trackingMap = signal<Record<string, string>>({});
  readonly binMode = signal('NONE');

  readonly pickedQty = signal<Record<string, string>>({});
  readonly lotIds = signal<Record<string, string>>({});
  readonly serialIds = signal<Record<string, string[]>>({});
  readonly binIds = signal<Record<string, string>>({});

  private loadedId = '';
  private lastSuggestionKey = '';

  readonly status = computed(() => String(this.voucher()?.status ?? ''));
  readonly step = computed(() => {
    const raw = this.state.getNumber('step', 0);
    return Number.isInteger(raw) && raw >= 1 && raw <= 3 ? raw : 1;
  });
  readonly showBinPicker = computed(() => this.binMode() !== 'NONE');
  readonly canPick = computed(() => this.canPost() && this.status() === 'DRAFT');
  readonly steps: InventoryStepDef[] = [
    { n: 1, labelKey: 'inventory.step.issue.1' },
    { n: 2, labelKey: 'inventory.step.issue.2' },
    { n: 3, labelKey: 'inventory.step.issue.3' },
  ];

  readonly pickingStrategy = computed<'FEFO' | 'FIFO' | 'SERIAL'>(() => {
    const raw = this.state.get('strategy');
    if (raw === 'FIFO' || raw === 'SERIAL') {
      return raw;
    }
    return 'FEFO';
  });

  readonly strategyOptions: SelectOption[] = [
    { value: 'FEFO', labelKey: 'inventory.enum.strategy.FEFO' },
    { value: 'FIFO', labelKey: 'inventory.enum.strategy.FIFO' },
    { value: 'SERIAL', labelKey: 'enum.inventory.tracking_mode.SERIAL' },
  ];

  constructor() {
    effect(() => {
      const id = this.voucherId();
      if (id && id !== this.loadedId) {
        this.loadedId = id;
        this.load(id);
      }
    });
    effect(() => {
      const voucher = this.voucher();
      const strategy = this.pickingStrategy();
      if (!voucher || this.status() !== 'DRAFT') {
        return;
      }
      const key = `${voucher.id}|${strategy}`;
      if (key === this.lastSuggestionKey) {
        return;
      }
      this.lastSuggestionKey = key;
      this.loadSuggestions(voucher.id, strategy);
    });
  }

  private load(id: string): void {
    this.loading.set(true);
    forkJoin({
      voucher: this.api.getIssue(id),
      lines: this.api.issueLines(id),
    }).subscribe({
      next: ({ voucher, lines }) => {
        const data = voucher.data ?? null;
        this.voucher.set(data);
        this.loadLines(lines.data?.items ?? []);
        this.loading.set(false);
        if (data?.status === 'READY_TO_DISPATCH' && !this.state.has('step')) {
          this.state.patch({ step: 3 }, true);
        }
        if (data?.from_warehouse_id) {
          this.api.getWarehouse(data.from_warehouse_id).subscribe({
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
    const picked: Record<string, string> = {};
    const serials: Record<string, string[]> = {};
    const bins: Record<string, string> = {};
    const lots: Record<string, string> = {};
    for (const line of items) {
      const value = line.actual_qty ?? line.qty ?? line.base_qty;
      if (value !== null && value !== undefined) {
        picked[line.id] = String(value);
      }
      if (line.serial_ids?.length) {
        serials[line.id] = [...line.serial_ids];
      }
      if (line.bin_id) {
        bins[line.id] = line.bin_id;
      }
      if (line.lot_id) {
        lots[line.id] = line.lot_id;
      }
    }
    this.pickedQty.set(picked);
    this.serialIds.set(serials);
    this.binIds.set(bins);
    this.lotIds.set(lots);
    this.resolveTracking(items);
  }

  private resolveTracking(items: VoucherLineDto[]): void {
    const map = { ...this.trackingMap() };
    const missing = [...new Set(items.filter((line) => !line.tracking_mode && !map[line.sku_id]).map((line) => line.sku_id))];
    for (const skuId of uniqueList(missing)) {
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

  private loadSuggestions(id: string, strategy: string): void {
    this.suggestionsLoading.set(true);
    this.api.pickingSuggestions(id, strategy).subscribe({
      next: (res) => {
        this.suggestions.set(res.data?.items ?? []);
        this.suggestionsLoading.set(false);
      },
      error: (err: ApiErrorResponse) => {
        this.suggestions.set([]);
        this.suggestionsLoading.set(false);
        const mapped = this.errors.map(err);
        this.confirmError.set(mapped.message);
      },
    });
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

  suggestionKey(suggestion: PickingSuggestionDto): string {
    return slugKey(suggestion.lot_id ?? suggestion.sku_id ?? 'unknown');
  }

  suggestionSkuText(suggestion: PickingSuggestionDto): string {
    return [suggestion.sku_code, suggestion.sku_name].filter(Boolean).join(' - ')
      || this.i18n.t('inventory.sku.unavailable');
  }

  setPicked(lineId: string, value: string): void {
    this.pickedQty.set({ ...this.pickedQty(), [lineId]: value });
  }

  setSerialIds(lineId: string, ids: string[]): void {
    this.serialIds.set({ ...this.serialIds(), [lineId]: ids });
  }

  setBinId(lineId: string, binId: string): void {
    this.binIds.set({ ...this.binIds(), [lineId]: binId });
  }

  setLotId(lineId: string, lotId: string): void {
    this.lotIds.set({ ...this.lotIds(), [lineId]: lotId });
  }

  serialInputInit(line: VoucherLineDto): string[] | null {
    return this.serialIds()[line.id] ?? line.serial_ids ?? null;
  }

  lineWarehouseText(line: VoucherLineDto): string {
    const v = this.voucher();
    return [v?.from_warehouse_code, v?.from_warehouse_name].filter(Boolean).join(' - ')
      || line.bin_code || '';
  }

  changeStrategy(strategy: string): void {
    if (!['FEFO', 'FIFO', 'SERIAL'].includes(strategy)) {
      return;
    }
    this.state.patch({ strategy });
  }

  applySuggestion(suggestion: PickingSuggestionDto): void {
    if (this.status() !== 'DRAFT') {
      return;
    }
    const line = this.lines().find((item) => item.sku_id === suggestion.sku_id)
      ?? this.lines()[0];
    if (!line) {
      return;
    }
    const lineQty = Number(line.qty ?? line.base_qty ?? 0);
    const suggested = Number(suggestion.suggested_qty);
    const qty = Number.isFinite(suggested) && suggested > 0
      ? (lineQty > 0 ? Math.min(suggested, Math.max(lineQty - 0, 0) || suggested) : suggested)
      : lineQty;
    this.setPicked(line.id, String(qty > 0 ? qty : suggested));
    if (suggestion.lot_id && this.isLotTracking(line)) {
      this.setLotId(line.id, suggestion.lot_id);
    }
    if (suggestion.bin_id && this.showBinPicker()) {
      this.setBinId(line.id, suggestion.bin_id);
    }
  }

  onStepChange(next: number): void {
    if (next === this.step()) {
      return;
    }
    if (next > this.step() && this.status() === 'DRAFT' && this.step() === 1) {
      if (!this.validatePickLines()) {
        return;
      }
    }
    this.state.patch({ step: next, confirm: null });
  }

  validatePickLines(): boolean {
    const errors: Record<string, string> = {};
    for (const line of this.lines()) {
      const raw = (this.pickedQty()[line.id] ?? '').trim();
      const value = Number(raw);
      if (!raw || !Number.isFinite(value) || value <= 0) {
        errors[`${line.id}:picked_qty`] = this.i18n.t('inventory.field.positive');
      }
      if (this.isSerialTracking(line) && !(this.serialIds()[line.id]?.length)) {
        errors[`${line.id}:serial_ids`] = this.i18n.t('inventory.field.required');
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
    const fields = ['picked_qty', 'lot_id', 'serial_ids', 'bin_id'];
    for (const line of this.lines()) {
      for (const field of fields) {
        if (!errors[`${line.id}:${field}`]) {
          continue;
        }
        const target = this.lineInputId(line.id, field);
        if (target) {
          focusInventoryElement(target);
          return;
        }
      }
    }
  }

  private lineInputId(lineId: string, field: string): string {
    switch (field) {
      case 'picked_qty':
        return `inventory-issue-input-picked-qty-${lineId}`;
      case 'lot_id':
        return `inventory-issue-input-lot-${lineId}`;
      case 'serial_ids':
        return `inventory-issue-input-serial-${lineId}`;
      case 'bin_id':
        return `inventory-issue-input-bin-${lineId}`;
      default:
        return '';
    }
  }

  pick(): void {
    const voucher = this.voucher();
    if (!voucher || this.busy()) {
      return;
    }
    if (this.status() !== 'DRAFT') {
      this.confirmError.set(this.i18n.t('inventory.error.ERR_VOUCHER_INVALID_STATE'));
      this.reload();
      return;
    }
    if (!this.validatePickLines()) {
      this.state.patch({ step: 1 });
      return;
    }
    this.busy.set(true);
    this.errorText.set('');
    this.confirmError.set('');
    const lines = this.lines().map((line) => ({
      line_id: line.id,
      picked_qty: Number(this.pickedQty()[line.id] ?? 0),
      lot_id: this.isLotTracking(line) ? (this.lotIds()[line.id] || null) : null,
      serial_ids: this.isSerialTracking(line) ? (this.serialIds()[line.id] ?? line.serial_ids ?? null) : null,
      bin_id: this.showBinPicker() ? (this.binIds()[line.id] || null) : null,
    }));
    this.api.pick(voucher.id, { lines }).subscribe({
      next: () => {
        this.busy.set(false);
        this.toast.notify('success', 'inventory.toast.pick_saved', { voucher_no: voucher.voucher_no });
        this.state.patch({ step: 3 });
        this.reload();
      },
      error: (err: ApiErrorResponse) => {
        this.busy.set(false);
        this.applyError(err, true);
      },
    });
  }

  post(): void {
    const voucher = this.voucher();
    if (!voucher || this.busy()) {
      return;
    }
    this.busy.set(true);
    this.errorText.set('');
    this.confirmError.set('');
    this.api.postIssue(voucher.id).subscribe({
      next: () => {
        this.busy.set(false);
        this.toast.notify('success', 'inventory.toast.issue_posted', { voucher_no: voucher.voucher_no });
        this.reload();
      },
      error: (err: ApiErrorResponse) => {
        this.busy.set(false);
        this.applyError(err, false);
        if (err?.code === 'ERR_VOUCHER_INVALID_STATE') {
          this.reload();
        }
      },
    });
  }

  reload(): void {
    const id = this.voucherId();
    if (!id) {
      return;
    }
    this.loadedId = '';
    this.lastSuggestionKey = '';
    this.load(id);
  }

  goToReverse(): void {
    const voucher = this.voucher();
    if (voucher) {
      this.openReverse.emit({ kind: 'issue', id: voucher.id });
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
    this.state.patch({ drawer: 'issue', id: targetId, step: 1, confirm: null });
  }

  private applyError(err: ApiErrorResponse, pickContext: boolean): void {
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
    if (this.step() === 1) {
      this.focusFirstLineError(lineErrors);
    }
    const hasInline = Object.keys(lineErrors).length > 0 || Object.keys(fields).length > 0;
    if (pickContext) {
      this.confirmError.set(hasInline ? '' : mapped.message);
    } else {
      this.confirmError.set(hasInline ? '' : mapped.message);
    }
    this.errorText.set(hasInline ? '' : mapped.message);
  }

  warehouseText(code: string | null | undefined, name: string | null | undefined): string {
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
    this.createNext.emit({ kind: 'issue', warehouseCode: this.createNextWarehouseCode() });
  }
}

function uniqueList(values: string[]): string[] {
  return [...new Set(values)];
}
