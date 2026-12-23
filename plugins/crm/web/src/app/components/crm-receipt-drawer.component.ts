import {
  ChangeDetectionStrategy,
  Component,
  OnInit,
  computed,
  inject,
  input,
  output,
  signal,
} from '@angular/core';
import { CommonModule } from '@angular/common';
import { Observable, of } from 'rxjs';
import { catchError, map } from 'rxjs/operators';
import {
  ApiErrorResponse,
  BadgeComponent,
  DrawerComponent,
  EntityPickerComponent,
  EntityPickerOption,
  FormActionsComponent,
  FormGridComponent,
  I18nService,
  SelectOption,
  SharpButtonComponent,
  SharpInputComponent,
  SharpSelectComponent,
  SharpTextareaComponent,
  SkeletonComponent,
  TranslatePipe,
} from '@shared';
import { PaymentAllocationType, PaymentMethod } from '@shared/enums/crm.enum';
import { CrmApiService } from '../core/crm-api.service';
import { CrmDrawerSaved } from '../core/crm-drawer.model';
import { CrmErrorMapper } from '../core/crm-error.mapper';
import { CrmAccount, CrmPaymentReceipt } from '../core/crm.model';
import { CrmPermissionService } from '../core/crm-permission.service';
import {
  crmBadgeVariant,
  crmEnumLabel,
  formatCrmDateOnly,
  formatCrmNumber,
  todayIso,
} from '../core/crm-display.util';
import {
  crmIdempotencyKey,
  focusFirstCrmError,
  nullIfEmpty,
  parseCrmNumberInput,
} from '../core/crm-ui.util';

const PAYMENT_METHODS = Object.values(PaymentMethod) as string[];
const ALLOCATION_TYPES = Object.values(PaymentAllocationType) as string[];

export interface CrmReceiptAllocationRow {
  key: string;
  allocationType: string;
  targetId: string;
  amount: string;
}

/**
 * Payment receipt drawer (DES-UI §3 #10, §6.2): record receipt with optional
 * allocations, view detail and request reversal (workflow).
 */
@Component({
  selector: 'app-crm-receipt-drawer',
  standalone: true,
  imports: [
    CommonModule,
    DrawerComponent,
    FormGridComponent,
    FormActionsComponent,
    SharpInputComponent,
    SharpSelectComponent,
    SharpTextareaComponent,
    SharpButtonComponent,
    EntityPickerComponent,
    BadgeComponent,
    SkeletonComponent,
    TranslatePipe,
  ],
  changeDetection: ChangeDetectionStrategy.OnPush,
  templateUrl: './crm-receipt-drawer.component.html',
})
export class CrmReceiptDrawerComponent implements OnInit {
  private api = inject(CrmApiService);
  private i18n = inject(I18nService);
  private errors = inject(CrmErrorMapper);
  private permissions = inject(CrmPermissionService);

  receiptId = input<string>('');
  initialAccountId = input<string>('');
  canRecord = input<boolean>(true);
  canReverse = input<boolean>(true);

  closed = output<void>();
  saved = output<CrmDrawerSaved>();

  readonly loading = signal(false);
  readonly busy = signal(false);
  readonly errorText = signal('');
  readonly loadErrorText = signal('');
  readonly fieldErrors = signal<Record<string, string>>({});
  readonly loaded = signal<CrmPaymentReceipt | null>(null);
  readonly account = signal<EntityPickerOption | null>(null);
  readonly receiptDate = signal(todayIso());
  readonly amount = signal('');
  readonly paymentMethod = signal<string>(PaymentMethod.BANK_TRANSFER);
  readonly bankReference = signal('');
  readonly note = signal('');
  readonly allocations = signal<CrmReceiptAllocationRow[]>([]);
  readonly reverseArmed = signal(false);
  readonly reverseReason = signal('');
  private seq = 0;

  readonly isEdit = computed(() => this.receiptId().trim().length > 0);
  readonly formDisabled = computed(() => this.busy() || !this.canRecord());
  readonly canSubmit = computed(() => this.canRecord() && !this.loading() && !this.loadErrorText());
  readonly titleKey = computed(() =>
    this.isEdit() ? 'crm.receipt.drawer.title' : 'crm.receipt.drawer.title_create',
  );
  readonly status = computed(() => (this.loaded()?.status ?? '').toUpperCase());
  readonly canReverseNow = computed(() =>
    this.isEdit() && this.canReverse() && this.status() === 'POSTED' && !this.busy(),
  );

  readonly methodOptions: SelectOption[] = PAYMENT_METHODS.map((value) => ({
    value,
    labelKey: `enum.crm.payment_method.${value.toLowerCase()}`,
  }));

  readonly allocationTypeOptions: SelectOption[] = ALLOCATION_TYPES.map((value) => ({
    value,
    labelKey: `enum.crm.payment_allocation_type.${value.toLowerCase()}`,
  }));

  readonly accountLoader = (query: string): Observable<EntityPickerOption[]> => {
    if (!this.permissions.has('crm:account:read')) {
      return of([]);
    }
    return this.api
      .listAccounts({ q: query.trim() || undefined, page: 0, size: 20, sort: 'name', direction: 'asc' })
      .pipe(
        map((response) =>
          (response?.data?.items ?? []).map((account: CrmAccount) => ({
            id: account.id,
            code: account.account_code ?? '',
            name: account.name ?? '',
            inactive: (account.status ?? 'ACTIVE').toUpperCase() !== 'ACTIVE',
          })),
        ),
        catchError(() => of([])),
      );
  };

  ngOnInit(): void {
    if (this.isEdit()) {
      this.loadReceipt();
      return;
    }
    const accountId = this.initialAccountId().trim();
    if (accountId) {
      this.prefillAccount(accountId);
    }
  }

  private prefillAccount(accountId: string): void {
    if (!this.permissions.has('crm:account:read')) {
      return;
    }
    this.api.getAccount(accountId).subscribe({
      next: (response) => {
        const account = response?.data ?? null;
        if (account) {
          this.account.set({
            id: account.id,
            code: account.account_code ?? '',
            name: account.name ?? '',
            inactive: (account.status ?? 'ACTIVE').toUpperCase() !== 'ACTIVE',
          });
        }
      },
      error: () => undefined,
    });
  }

  private loadReceipt(): void {
    this.loading.set(true);
    this.loadErrorText.set('');
    this.api.getPaymentReceipt(this.receiptId()).subscribe({
      next: (response) => {
        const receipt = response?.data ?? null;
        if (!receipt) {
          this.loadErrorText.set(this.i18n.t('crm.error.payment_receipt_not_found'));
          this.loading.set(false);
          return;
        }
        this.loaded.set(receipt);
        if (receipt.account_id) {
          this.account.set({
            id: receipt.account_id,
            code: '',
            name: (receipt.account_display ?? '').trim() || this.i18n.t('crm.common.unavailable_option'),
          });
        }
        this.receiptDate.set(receipt.receipt_date ?? todayIso());
        this.amount.set(receipt.amount === null || receipt.amount === undefined ? '' : String(receipt.amount));
        this.paymentMethod.set((receipt.payment_method ?? PaymentMethod.BANK_TRANSFER) as PaymentMethod);
        this.bankReference.set(receipt.bank_reference ?? '');
        this.note.set(receipt.note ?? '');
        this.loading.set(false);
      },
      error: (error: ApiErrorResponse) => {
        this.loadErrorText.set(this.errors.map(error).message);
        this.loading.set(false);
      },
    });
  }

  retryLoad(): void {
    this.loadReceipt();
  }

  fieldError(field: string): string {
    return this.fieldErrors()[field] ?? '';
  }

  clearError(field: string): void {
    if (!this.fieldErrors()[field]) {
      return;
    }
    this.fieldErrors.update((current) => {
      const next = { ...current };
      delete next[field];
      return next;
    });
  }

  onAccountChange(option: EntityPickerOption | null): void {
    this.account.set(option);
    this.clearError('account_id');
  }

  addAllocation(): void {
    this.seq += 1;
    this.allocations.update((rows) => [
      ...rows,
      { key: `alloc-${this.seq}`, allocationType: PaymentAllocationType.ORDER, targetId: '', amount: '' },
    ]);
  }

  removeAllocation(index: number): void {
    this.allocations.update((rows) => rows.filter((_, idx) => idx !== index));
  }

  updateAllocation(index: number, field: keyof CrmReceiptAllocationRow, value: string): void {
    this.allocations.update((rows) =>
      rows.map((row, idx) => (idx === index ? { ...row, [field]: value } : row)),
    );
  }

  allocationRowId(index: number): string {
    return `crm-receipt-allocation-row-${index + 1}`;
  }

  allocationInputId(index: number, suffix: string): string {
    return `crm-receipt-allocation-${index + 1}-${suffix}`;
  }

  trackAllocation(index: number, row: CrmReceiptAllocationRow): string {
    return row.key || `alloc-${index}`;
  }

  moneyText(value: unknown): string {
    return formatCrmNumber(value) || '—';
  }

  dateOnlyText(value: unknown): string {
    return formatCrmDateOnly(value) || '—';
  }

  methodLabel(value: unknown): string {
    const raw = String(value ?? '').toUpperCase();
    return raw ? crmEnumLabel(this.i18n, 'payment_method', raw) : '—';
  }

  statusLabel(value: unknown): string {
    const raw = String(value ?? '').toUpperCase();
    return raw ? crmEnumLabel(this.i18n, 'payment_receipt_status', raw) : '—';
  }

  statusVariant(): 'success' | 'warning' | 'danger' | 'info' | 'default' {
    return crmBadgeVariant(this.status());
  }

  save(): void {
    if (this.busy() || !this.canSubmit()) {
      return;
    }
    const errors: Record<string, string> = {};
    if (!this.account()) {
      errors['account_id'] = this.i18n.t('crm.receipt.drawer.error.account_required');
    }
    const amount = parseCrmNumberInput(this.amount());
    if (amount === null || amount <= 0) {
      errors['amount'] = this.i18n.t('crm.receipt.drawer.error.amount_invalid');
    }
    if (!this.receiptDate().trim()) {
      errors['receipt_date'] = this.i18n.t('crm.receipt.drawer.error.date_required');
    }
    this.fieldErrors.set(errors);
    if (Object.keys(errors).length) {
      focusFirstCrmError(errors, [
        ['account_id', 'crm-receipt-drawer-field-account'],
        ['amount', 'crm-receipt-drawer-field-amount'],
        ['receipt_date', 'crm-receipt-drawer-field-date'],
      ]);
      return;
    }
    const allocationsPayload: Array<Record<string, unknown>> = [];
    for (const row of this.allocations()) {
      const rowAmount = parseCrmNumberInput(row.amount);
      if (rowAmount === null || rowAmount <= 0) {
        this.fieldErrors.set({ allocations: this.i18n.t('crm.receipt.drawer.error.allocation_amount_invalid') });
        return;
      }
      if (row.allocationType !== PaymentAllocationType.ON_ACCOUNT && !row.targetId.trim()) {
        this.fieldErrors.set({ allocations: this.i18n.t('crm.receipt.drawer.error.allocation_target_required') });
        return;
      }
      allocationsPayload.push({
        allocation_type: row.allocationType,
        order_id: row.allocationType === PaymentAllocationType.ORDER ? nullIfEmpty(row.targetId) : null,
        milestone_id: row.allocationType === PaymentAllocationType.MILESTONE ? nullIfEmpty(row.targetId) : null,
        amount: rowAmount,
      });
    }
    this.busy.set(true);
    this.errorText.set('');
    this.api.createPaymentReceipt({
      account_id: this.account()?.id ?? null,
      receipt_date: nullIfEmpty(this.receiptDate()),
      amount,
      payment_method: this.paymentMethod(),
      bank_reference: nullIfEmpty(this.bankReference()),
      note: nullIfEmpty(this.note()),
      allocations: allocationsPayload,
      idempotency_key: crmIdempotencyKey('crm-payment-receipt'),
    }).subscribe({
      next: (response) => {
        this.busy.set(false);
        this.saved.emit({
          messageKey: 'crm.success.payment_receipt_created',
          created: true,
          createDrawer: 'receipt',
          id: response?.data?.id,
        });
      },
      error: (error: ApiErrorResponse) => this.applyApiError(error),
    });
  }

  armReverse(): void {
    if (!this.canReverseNow()) {
      return;
    }
    this.reverseArmed.set(true);
    this.reverseReason.set('');
    this.errorText.set('');
  }

  cancelReverse(): void {
    this.reverseArmed.set(false);
    this.reverseReason.set('');
  }

  reverseReceipt(): void {
    if (!this.canReverseNow()) {
      return;
    }
    const reason = this.reverseReason().trim();
    if (!reason) {
      this.fieldErrors.set({ reverse_reason: this.i18n.t('crm.receipt.drawer.error.reason_required') });
      focusFirstCrmError({ reverse_reason: '1' }, [['reverse_reason', 'crm-receipt-drawer-field-reverse-reason']]);
      return;
    }
    this.busy.set(true);
    this.errorText.set('');
    this.api.reversePaymentReceipt(this.receiptId(), {
      reason,
      idempotency_key: crmIdempotencyKey('crm-payment-reverse'),
    }).subscribe({
      next: () => {
        this.busy.set(false);
        this.reverseArmed.set(false);
        this.saved.emit({ messageKey: 'crm.success.payment_receipt_reversed', created: false, id: this.receiptId() });
      },
      error: (error: ApiErrorResponse) => {
        this.busy.set(false);
        this.applyApiError(error);
      },
    });
  }

  private applyApiError(error: ApiErrorResponse): void {
    this.busy.set(false);
    const mapped = this.errors.map(error);
    const fields: Record<string, string> = {};
    for (const item of mapped.fields) {
      if (item.field) {
        fields[item.field] = item.message;
      }
    }
    this.fieldErrors.set(fields);
    if (Object.keys(fields).length) {
      this.errorText.set('');
      focusFirstCrmError(fields, [
        ['account_id', 'crm-receipt-drawer-field-account'],
        ['amount', 'crm-receipt-drawer-field-amount'],
        ['receipt_date', 'crm-receipt-drawer-field-date'],
        ['reverse_reason', 'crm-receipt-drawer-field-reverse-reason'],
      ]);
      return;
    }
    this.errorText.set(mapped.message);
  }
}
