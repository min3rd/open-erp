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
  InfoTooltipComponent,
  SelectOption,
  SharpButtonComponent,
  SharpInputComponent,
  SharpSelectComponent,
  SharpTextareaComponent,
  SkeletonComponent,
  TabItem,
  TabStripComponent,
  TranslatePipe,
} from '@shared';
import {
  ConfirmationMode,
  SalesOrderStatus,
} from '@shared/enums/crm.enum';
import { CrmApiService } from '../core/crm-api.service';
import { CrmDrawerSaved } from '../core/crm-drawer.model';
import { CrmErrorMapper } from '../core/crm-error.mapper';
import {
  CrmAccount,
  CrmCreditCheckResult,
  CrmDeliveryProgress,
  CrmOptionItem,
  CrmPriceList,
  CrmReservationRef,
  CrmSalesOrder,
  CrmSalesOrderLine,
} from '../core/crm.model';
import { CrmPermissionService } from '../core/crm-permission.service';
import { CrmRuntimeService } from '../core/crm-runtime.service';
import {
  crmBadgeVariant,
  crmEnumLabel,
  formatCrmDate,
  formatCrmDateOnly,
  formatCrmNumber,
} from '../core/crm-display.util';
import {
  crmIdempotencyKey,
  focusFirstCrmError,
  nullIfEmpty,
  parseCrmNumberInput,
} from '../core/crm-ui.util';
import { CrmAuditPanelComponent } from './crm-audit-panel.component';
import { CrmFormSchemaComponent } from './crm-form-schema.component';

const ORDER_STATUSES = Object.values(SalesOrderStatus) as string[];
const ORDER_TABS = ['lines', 'deliveries', 'reservations', 'approval', 'audit'];
const CONFIRMABLE = [
  SalesOrderStatus.DRAFT,
  SalesOrderStatus.PENDING_APPROVAL,
  SalesOrderStatus.APPROVED,
] as string[];
const CANCELLABLE = [
  SalesOrderStatus.DRAFT,
  SalesOrderStatus.PENDING_APPROVAL,
  SalesOrderStatus.APPROVED,
  SalesOrderStatus.CONFIRMED,
  SalesOrderStatus.CONFIRMED_BACKORDER,
  SalesOrderStatus.PARTIAL_DELIVERED,
] as string[];
const CLOSE_REMAINING = [
  SalesOrderStatus.CONFIRMED,
  SalesOrderStatus.CONFIRMED_BACKORDER,
  SalesOrderStatus.PARTIAL_DELIVERED,
] as string[];

export interface CrmOrderLineRow {
  key: string;
  lineNo: number;
  skuId: string;
  skuCode: string;
  skuName: string;
  description: string;
  uomCode: string;
  qty: string;
  unitPrice: string;
  discountPct: string;
  taxRate: string;
  deliveredQty: string;
  reservedQty: string;
  closedRemainingQty: string;
}

function defaultExpectedDate(): string {
  const date = new Date();
  date.setDate(date.getDate() + 7);
  const pad = (num: number): string => String(num).padStart(2, '0');
  return `${date.getFullYear()}-${pad(date.getMonth() + 1)}-${pad(date.getDate())}`;
}

/**
 * Sales Order drawer (DES-UI §3 #8, §6.2): lines/deliveries/reservations/
 * approval/audit tabs, credit check panel, BACKORDER/pre-order status,
 * confirm/cancel/close-remaining and reserve actions.
 */
@Component({
  selector: 'app-crm-order-drawer',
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
    InfoTooltipComponent,
    TabStripComponent,
    SkeletonComponent,
    CrmAuditPanelComponent,
    CrmFormSchemaComponent,
    TranslatePipe,
  ],
  changeDetection: ChangeDetectionStrategy.OnPush,
  templateUrl: './crm-order-drawer.component.html',
})
export class CrmOrderDrawerComponent implements OnInit {
  private api = inject(CrmApiService);
  private i18n = inject(I18nService);
  private errors = inject(CrmErrorMapper);
  private permissions = inject(CrmPermissionService);
  private runtime = inject(CrmRuntimeService);

  orderId = input<string>('');
  tab = input<string>('lines');
  step = input<string>('');
  auditTab = input<string>('approval');
  canManage = input<boolean>(true);
  canConfirm = input<boolean>(true);
  canCancel = input<boolean>(true);
  canCloseRemaining = input<boolean>(true);
  canApprove = input<boolean>(true);
  defaultBranchId = input<string>('');
  defaultPriceListId = input<string>('');
  initialAccountId = input<string>('');
  initialQuotationId = input<string>('');

  closed = output<void>();
  saved = output<CrmDrawerSaved>();
  tabChange = output<string>();
  stepChange = output<string>();
  auditTabChange = output<string>();
  openSubDrawer = output<'doc-output' | 'audit'>();

  readonly loading = signal(false);
  readonly busy = signal(false);
  readonly errorText = signal('');
  readonly loadErrorText = signal('');
  readonly fieldErrors = signal<Record<string, string>>({});
  readonly loaded = signal<CrmSalesOrder | null>(null);
  readonly lines = signal<CrmOrderLineRow[]>([]);
  readonly deliveries = signal<CrmDeliveryProgress[]>([]);
  readonly reservations = signal<CrmReservationRef[]>([]);
  readonly subLoading = signal(false);
  readonly subError = signal('');
  readonly creditCheck = signal<CrmCreditCheckResult | null>(null);
  readonly creditLoading = signal(false);
  readonly priceLists = signal<CrmPriceList[]>([]);

  readonly account = signal<EntityPickerOption | null>(null);
  readonly priceListId = signal('');
  readonly expectedDeliveryDate = signal(defaultExpectedDate());
  readonly actionReason = signal('');
  readonly actionNote = signal('');
  readonly approvalComment = signal('');
  readonly localAuditTab = signal('approval');

  readonly formPayload = signal<{ custom_fields_data: Record<string, unknown>; form_version: string }>({
    custom_fields_data: {},
    form_version: '',
  });

  private lineSeq = 0;

  readonly isEdit = computed(() => this.orderId().trim().length > 0);
  readonly status = computed(() => (this.loaded()?.status ?? SalesOrderStatus.DRAFT).toUpperCase());
  readonly isDraft = computed(() => this.status() === SalesOrderStatus.DRAFT);
  readonly isPendingApproval = computed(() => this.status() === SalesOrderStatus.PENDING_APPROVAL);
  readonly canApproveNow = computed(() =>
    this.isEdit() && this.canApprove() && this.isPendingApproval() && !this.busy(),
  );
  readonly approvalTaskId = computed(() => {
    const order = this.loaded() as unknown as {
      approval_task_id?: string;
      pending_task_id?: string;
      task_id?: string;
    } | null;
    return (order?.approval_task_id ?? order?.pending_task_id ?? order?.task_id ?? '').trim();
  });
  readonly isBackorder = computed(() =>
    this.status() === SalesOrderStatus.CONFIRMED_BACKORDER
    || (this.loaded()?.confirmation_mode ?? '').toUpperCase() === ConfirmationMode.BACKORDER,
  );
  readonly editable = computed(() => this.canManage() && !this.busy() && !this.loading() && (!this.isEdit() || this.isDraft()));
  readonly canSubmit = computed(() => this.editable());
  readonly canConfirmNow = computed(() =>
    this.isEdit() && this.canConfirm() && CONFIRMABLE.includes(this.status()) && !this.busy(),
  );
  readonly canCancelNow = computed(() =>
    this.isEdit() && this.canCancel() && CANCELLABLE.includes(this.status()) && !this.busy(),
  );
  readonly canCloseRemainingNow = computed(() =>
    this.isEdit() && this.canCloseRemaining() && CLOSE_REMAINING.includes(this.status()) && !this.busy(),
  );
  readonly canReserveNow = computed(() =>
    this.isEdit()
      && this.canConfirm()
      && this.status() === SalesOrderStatus.CONFIRMED_BACKORDER
      && !this.busy(),
  );

  readonly activeTab = computed(() => {
    const requested = this.tab();
    return ORDER_TABS.includes(requested) ? requested : 'lines';
  });

  readonly tabs = computed<TabItem[]>(() => {
    if (!this.isEdit()) {
      return [];
    }
    return [
      { id: 'lines', labelKey: 'crm.order.drawer.tab.lines' },
      { id: 'deliveries', labelKey: 'crm.order.drawer.tab.deliveries' },
      { id: 'reservations', labelKey: 'crm.order.drawer.tab.reservations' },
      { id: 'approval', labelKey: 'crm.order.drawer.tab.approval' },
      { id: 'audit', labelKey: 'crm.order.drawer.tab.audit' },
    ];
  });

  readonly titleKey = computed(() =>
    this.isEdit() ? 'crm.order.drawer.title' : 'crm.order.drawer.title_create',
  );

  readonly actionStep = computed(() => {
    const raw = (this.step() || '').toLowerCase();
    return ['confirm', 'cancel', 'close-remaining', 'reserve'].includes(raw) ? raw : '';
  });

  readonly statusLabel = computed(() => {
    const status = this.status();
    return ORDER_STATUSES.includes(status) ? crmEnumLabel(this.i18n, 'sales_order_status', status) : status;
  });

  readonly statusVariant = computed(() => crmBadgeVariant(this.status()));

  readonly confirmationModeLabel = computed(() => {
    const mode = (this.loaded()?.confirmation_mode ?? '').toUpperCase();
    return mode ? crmEnumLabel(this.i18n, 'confirmation_mode', mode) : '';
  });

  readonly activeAuditTab = computed(() => this.auditTab() || this.localAuditTab());

  readonly priceListOptions = computed<SelectOption[]>(() => [
    { value: '', labelKey: 'crm.order.drawer.field.price_list_placeholder' },
    ...this.priceLists().map((priceList) => ({
      value: priceList.id,
      label: priceList.code && priceList.name
        ? `${priceList.code} - ${priceList.name}`
        : priceList.name || priceList.code || '',
    })),
  ]);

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
      this.loadOrder();
      this.loadPriceLists();
    } else {
      const priceList = this.defaultPriceListId().trim();
      if (priceList) {
        this.priceListId.set(priceList);
      }
      const accountId = this.initialAccountId().trim();
      if (accountId) {
        this.prefillAccount(accountId);
      }
      this.loadPriceLists();
    }
  }

  private loadPriceLists(): void {
    if (!this.permissions.has('crm:price-list:read')) {
      return;
    }
    this.api.listPriceLists({ page: 0, size: 100, sort: 'code', direction: 'asc' }).subscribe({
      next: (response) => this.priceLists.set(response?.data?.items ?? []),
      error: () => this.priceLists.set([]),
    });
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

  private loadOrder(): void {
    this.loading.set(true);
    this.loadErrorText.set('');
    this.api.getSalesOrder(this.orderId()).subscribe({
      next: (response) => {
        const order = response?.data ?? null;
        if (!order) {
          this.loadErrorText.set(this.i18n.t('crm.error.sales_order_not_found'));
          this.loading.set(false);
          return;
        }
        this.applyOrder(order);
        this.loading.set(false);
        this.loadCreditCheck();
        this.loadTabData();
      },
      error: (error: ApiErrorResponse) => {
        this.loadErrorText.set(this.errors.map(error).message);
        this.loading.set(false);
      },
    });
  }

  retryLoad(): void {
    this.loadOrder();
  }

  private applyOrder(order: CrmSalesOrder): void {
    this.loaded.set(order);
    if (order.account_id) {
      this.account.set({
        id: order.account_id,
        code: '',
        name: (order.account_display ?? '').trim() || this.i18n.t('crm.common.unavailable_option'),
      });
    } else {
      this.account.set(null);
    }
    this.priceListId.set(order.price_list_id ?? '');
    this.expectedDeliveryDate.set(order.expected_delivery_date ?? '');
    this.lines.set(this.mapLines(order.lines ?? []));
    if (this.activeTab() === 'lines') {
      this.loadOrderLines();
    }
  }

  private loadOrderLines(): void {
    if (!this.isEdit()) {
      return;
    }
    this.subLoading.set(true);
    this.api.salesOrderLines(this.orderId(), { page: 0, size: 200, sort: 'line_no', direction: 'asc' }).subscribe({
      next: (response) => {
        const items = response?.data?.items ?? [];
        if (items.length) {
          this.lines.set(this.mapLines(items));
        }
        this.subLoading.set(false);
      },
      error: () => {
        this.subLoading.set(false);
      },
    });
  }

  private mapLines(lines: CrmSalesOrderLine[]): CrmOrderLineRow[] {
    return lines.map((line, index) => {
      const lineNo = Number(line.line_no ?? index + 1) || index + 1;
      return {
        key: `line-${lineNo}-${index}`,
        lineNo,
        skuId: line.sku_id ?? '',
        skuCode: line.sku_code ?? '',
        skuName: line.sku_name ?? '',
        description: line.description ?? line.sku_name ?? '',
        uomCode: line.uom_code ?? '',
        qty: line.qty === null || line.qty === undefined ? '' : String(line.qty),
        unitPrice: line.unit_price === null || line.unit_price === undefined ? '' : String(line.unit_price),
        discountPct: line.discount_pct === null || line.discount_pct === undefined ? '' : String(line.discount_pct),
        taxRate: line.tax_rate === null || line.tax_rate === undefined ? '' : String(line.tax_rate),
        deliveredQty: line.delivered_qty === null || line.delivered_qty === undefined ? '' : String(line.delivered_qty),
        reservedQty: line.reserved_qty === null || line.reserved_qty === undefined ? '' : String(line.reserved_qty),
        closedRemainingQty: line.closed_remaining_qty === null || line.closed_remaining_qty === undefined ? '' : String(line.closed_remaining_qty),
      };
    });
  }

  private loadTabData(tabOverride?: string): void {
    if (!this.isEdit()) {
      return;
    }
    const tab = tabOverride ?? this.activeTab();
    if (tab === 'lines') {
      this.loadOrderLines();
      return;
    }
    if (tab === 'deliveries') {
      this.subLoading.set(true);
      this.subError.set('');
      this.api.salesOrderDeliveries(this.orderId(), { page: 0, size: 100, sort: 'created_at', direction: 'desc' }).subscribe({
        next: (response) => {
          this.deliveries.set(response?.data?.items ?? []);
          this.subLoading.set(false);
        },
        error: (error: ApiErrorResponse) => {
          this.deliveries.set([]);
          this.subError.set(this.errors.map(error).message);
          this.subLoading.set(false);
        },
      });
      return;
    }
    if (tab === 'reservations') {
      this.subLoading.set(true);
      this.subError.set('');
      this.api.salesOrderReservations(this.orderId(), { page: 0, size: 100, sort: 'created_at', direction: 'desc' }).subscribe({
        next: (response) => {
          this.reservations.set(response?.data?.items ?? []);
          this.subLoading.set(false);
        },
        error: (error: ApiErrorResponse) => {
          this.reservations.set([]);
          this.subError.set(this.errors.map(error).message);
          this.subLoading.set(false);
        },
      });
    }
  }

  private loadCreditCheck(): void {
    if (!this.isEdit() || !this.permissions.has('crm:sales-order:read')) {
      return;
    }
    this.creditLoading.set(true);
    this.api.salesOrderCreditCheck(this.orderId()).subscribe({
      next: (response) => {
        this.creditCheck.set(response?.data ?? null);
        this.creditLoading.set(false);
      },
      error: () => {
        this.creditCheck.set(null);
        this.creditLoading.set(false);
      },
    });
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

  onPriceListChange(value: string): void {
    this.priceListId.set(value);
  }

  onExpectedDateChange(value: string): void {
    this.expectedDeliveryDate.set(value);
  }

  onFormPayload(payload: { custom_fields_data: Record<string, unknown>; form_version: string }): void {
    this.formPayload.set(payload);
  }

  onTabChange(tabId: string): void {
    if (!ORDER_TABS.includes(tabId)) {
      return;
    }
    this.subError.set('');
    this.tabChange.emit(tabId);
    if (tabId === 'deliveries' || tabId === 'reservations' || tabId === 'lines') {
      this.loadTabData(tabId);
    }
  }

  onAuditTabChange(tabId: string): void {
    this.localAuditTab.set(tabId);
    this.auditTabChange.emit(tabId);
  }

  addLine(): void {
    if (!this.editable()) {
      return;
    }
    this.lineSeq += 1;
    const nextNo = this.lines().length + 1;
    this.lines.update((rows) => [
      ...rows,
      {
        key: `new-${this.lineSeq}`,
        lineNo: nextNo,
        skuId: '',
        skuCode: '',
        skuName: '',
        description: '',
        uomCode: '',
        qty: '1',
        unitPrice: '',
        discountPct: '',
        taxRate: '',
        deliveredQty: '0',
        reservedQty: '0',
        closedRemainingQty: '0',
      },
    ]);
  }

  removeLine(index: number): void {
    if (!this.editable()) {
      return;
    }
    this.lines.update((rows) => rows.filter((_, idx) => idx !== index).map((row, idx) => ({ ...row, lineNo: idx + 1 })));
  }

  updateLine(index: number, field: keyof CrmOrderLineRow, value: string): void {
    if (!this.editable()) {
      return;
    }
    this.lines.update((rows) => rows.map((row, idx) => (idx === index ? { ...row, [field]: value } : row)));
  }

  lineRowId(row: CrmOrderLineRow, index: number): string {
    return `crm-order-line-row-${index + 1}`;
  }

  lineInputId(index: number, suffix: string): string {
    return `crm-order-line-${index + 1}-${suffix}`;
  }

  trackLine(index: number, row: CrmOrderLineRow): string {
    return row.key || `line-${index}`;
  }

  moneyText(value: unknown): string {
    return formatCrmNumber(value) || '—';
  }

  dateText(value: unknown): string {
    return formatCrmDate(value) || '—';
  }

  dateOnlyText(value: unknown): string {
    return formatCrmDateOnly(value) || '—';
  }

  creditValue(key: keyof CrmCreditCheckResult): string {
    const value = this.creditCheck()?.[key];
    if (value === null || value === undefined || value === '') {
      return '—';
    }
    if (typeof value === 'boolean') {
      return this.i18n.t(value ? 'COMMON_YES' : 'COMMON_NO');
    }
    return formatCrmNumber(value) || String(value);
  }

  creditOverrideNeeded(): boolean {
    return this.creditCheck()?.override_needed === true;
  }

  requestAction(step: 'confirm' | 'cancel' | 'close-remaining' | 'reserve'): void {
    if (this.busy()) {
      return;
    }
    this.errorText.set('');
    this.actionReason.set('');
    this.actionNote.set('');
    this.stepChange.emit(step);
  }

  cancelAction(): void {
    this.stepChange.emit('');
  }

  private linePayload(): Array<Record<string, unknown>> {
    return this.lines().map((row) => ({
      sku_id: nullIfEmpty(row.skuId),
      sku_code: nullIfEmpty(row.skuCode),
      description: nullIfEmpty(row.description),
      uom_code: nullIfEmpty(row.uomCode),
      qty: parseCrmNumberInput(row.qty),
      unit_price: parseCrmNumberInput(row.unitPrice),
      discount_pct: parseCrmNumberInput(row.discountPct),
      tax_rate: parseCrmNumberInput(row.taxRate),
    }));
  }

  save(): void {
    if (this.busy() || !this.editable()) {
      return;
    }
    const errors: Record<string, string> = {};
    if (!this.isEdit() && !this.account()) {
      errors['account_id'] = this.i18n.t('crm.order.drawer.error.account_required');
    }
    if (this.lines().length === 0) {
      errors['lines'] = this.i18n.t('crm.order.drawer.error.lines_required');
    }
    this.fieldErrors.set(errors);
    if (Object.keys(errors).length) {
      focusFirstCrmError(errors, [
        ['account_id', 'crm-order-drawer-field-account'],
        ['lines', 'crm-order-drawer-btn-add-line'],
      ]);
      return;
    }
    const formPayload = this.formPayload();
    const payload: Record<string, unknown> = {
      expected_delivery_date: nullIfEmpty(this.expectedDeliveryDate()),
      lines: this.linePayload(),
      custom_fields_data: formPayload.custom_fields_data,
      form_version: nullIfEmpty(formPayload.form_version),
    };
    this.busy.set(true);
    this.errorText.set('');
    if (this.isEdit()) {
      this.api.updateSalesOrder(this.orderId(), payload).subscribe({
        next: () => {
          this.busy.set(false);
          this.saved.emit({ messageKey: 'crm.success.sales_order_updated', created: false, id: this.orderId() });
        },
        error: (error: ApiErrorResponse) => this.applyApiError(error),
      });
      return;
    }
    payload['account_id'] = this.account()?.id ?? null;
    payload['branch_id'] = nullIfEmpty(this.defaultBranchId());
    payload['quotation_id'] = nullIfEmpty(this.initialQuotationId());
    payload['price_list_id'] = nullIfEmpty(this.priceListId());
    payload['idempotency_key'] = crmIdempotencyKey('crm-sales-order-create');
    this.api.createSalesOrder(payload).subscribe({
      next: (response) => {
        this.busy.set(false);
        this.saved.emit({
          messageKey: 'crm.success.sales_order_created',
          created: true,
          createDrawer: 'order',
          id: response?.data?.id,
        });
      },
      error: (error: ApiErrorResponse) => this.applyApiError(error),
    });
  }

  confirmOrder(): void {
    if (!this.canConfirmNow()) {
      return;
    }
    this.runAction(
      this.api.confirmSalesOrder(this.orderId(), {
        idempotency_key: crmIdempotencyKey('crm-sales-order-confirm'),
        note: nullIfEmpty(this.actionNote()),
      }),
      'crm.success.sales_order_confirmed',
    );
  }

  reserveBackorder(): void {
    if (!this.canReserveNow()) {
      return;
    }
    this.runAction(
      this.api.reserveSalesOrder(this.orderId(), {
        idempotency_key: crmIdempotencyKey('crm-sales-order-reserve'),
      }),
      'crm.success.sales_order_reserved',
    );
  }

  cancelOrder(): void {
    if (!this.canCancelNow()) {
      return;
    }
    const reason = this.actionReason().trim();
    if (!reason) {
      this.fieldErrors.set({ reason: this.i18n.t('crm.order.drawer.error.reason_required') });
      focusFirstCrmError({ reason: '1' }, [['reason', 'crm-order-drawer-field-cancel-reason']]);
      return;
    }
    this.runAction(
      this.api.cancelSalesOrder(this.orderId(), {
        reason,
        idempotency_key: crmIdempotencyKey('crm-sales-order-cancel'),
      }),
      'crm.success.sales_order_cancelled',
    );
  }

  closeRemaining(): void {
    if (!this.canCloseRemainingNow()) {
      return;
    }
    const reason = this.actionReason().trim();
    if (!reason) {
      this.fieldErrors.set({ reason: this.i18n.t('crm.order.drawer.error.reason_required') });
      focusFirstCrmError({ reason: '1' }, [['reason', 'crm-order-drawer-field-close-reason']]);
      return;
    }
    this.runAction(
      this.api.closeRemainingSalesOrder(this.orderId(), { reason }),
      'crm.success.sales_order_closed_remaining',
    );
  }

  private runAction(observable: Observable<unknown>, messageKey: string): void {
    this.busy.set(true);
    this.errorText.set('');
    observable.subscribe({
      next: () => {
        this.busy.set(false);
        this.stepChange.emit('');
        this.saved.emit({ messageKey, created: false, id: this.orderId() });
      },
      error: (error: ApiErrorResponse) => {
        this.busy.set(false);
        this.applyApiError(error);
        this.loadCreditCheck();
      },
    });
  }

  approve(): void {
    this.approvalAction('APPROVE', 'crm.success.sales_order_credit_override_approved');
  }

  reject(): void {
    this.approvalAction('REJECT', 'crm.success.sales_order_credit_override_rejected');
  }

  /**
   * Credit override approval (BUG-828 / Finding A): acts on the assigned
   * workflow task through the workflow API, then polls the order until the
   * outbox callback applies the final status (CONFIRMED / DRAFT or backorder).
   */
  private approvalAction(action: 'APPROVE' | 'REJECT', messageKey: string): void {
    if (this.busy() || !this.canApproveNow() || !this.approvalTaskId()) {
      return;
    }
    const actorId = this.runtime.userId().trim();
    if (!actorId) {
      this.errorText.set(this.i18n.t('crm.order.drawer.error.approval_unavailable'));
      return;
    }
    if (action === 'REJECT' && !this.approvalComment().trim()) {
      this.fieldErrors.set({ comment: this.i18n.t('crm.order.drawer.error.comment_required') });
      focusFirstCrmError({ comment: '1' }, [['comment', 'crm-order-drawer-field-approval-comment']]);
      return;
    }
    this.busy.set(true);
    this.errorText.set('');
    this.fieldErrors.set({});
    this.api
      .workflowTaskAction(this.approvalTaskId(), {
        actor_user_id: actorId,
        action,
        comment: nullIfEmpty(this.approvalComment()),
      })
      .subscribe({
        next: () => this.waitForApprovalResult(messageKey),
        error: (error: ApiErrorResponse) => this.applyApiError(error),
      });
  }

  private waitForApprovalResult(messageKey: string, attempt = 0): void {
    const maxAttempts = 15;
    this.api.getSalesOrder(this.orderId()).subscribe({
      next: (response) => {
        const order = response?.data ?? null;
        if (order) {
          this.applyOrder(order);
          if ((order.status ?? '').toUpperCase() !== SalesOrderStatus.PENDING_APPROVAL) {
            this.finishApproval(messageKey);
            return;
          }
        }
        if (attempt + 1 >= maxAttempts) {
          this.finishApproval(messageKey);
          return;
        }
        setTimeout(() => this.waitForApprovalResult(messageKey, attempt + 1), 700);
      },
      error: () => {
        if (attempt + 1 >= maxAttempts) {
          this.finishApproval(messageKey);
          return;
        }
        setTimeout(() => this.waitForApprovalResult(messageKey, attempt + 1), 700);
      },
    });
  }

  private finishApproval(messageKey: string): void {
    this.busy.set(false);
    this.saved.emit({ messageKey, created: false, id: this.orderId() });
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
        ['account_id', 'crm-order-drawer-field-account'],
        ['comment', 'crm-order-drawer-field-approval-comment'],
        ['reason', this.actionStep() === 'cancel' ? 'crm-order-drawer-field-cancel-reason' : 'crm-order-drawer-field-close-reason'],
      ]);
      return;
    }
    this.errorText.set(mapped.message);
  }

  requestSubDrawer(kind: 'doc-output' | 'audit'): void {
    this.openSubDrawer.emit(kind);
  }
}
