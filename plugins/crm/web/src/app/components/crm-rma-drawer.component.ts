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
  TabItem,
  TabStripComponent,
  TranslatePipe,
} from '@shared';
import { ReturnCondition, RmaMethod, RmaStatus } from '@shared/enums/crm.enum';
import { CrmApiService } from '../core/crm-api.service';
import { CrmDrawerSaved } from '../core/crm-drawer.model';
import { CrmErrorMapper } from '../core/crm-error.mapper';
import {
  CrmReturnSettlement,
  CrmSalesOrder,
  CrmSalesOrderLine,
  CrmSalesReturn,
  CrmSalesReturnLine,
} from '../core/crm.model';
import { CrmPermissionService } from '../core/crm-permission.service';
import {
  crmBadgeVariant,
  crmEnumLabel,
  formatCrmDate,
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

const RMA_TABS = ['info', 'lines', 'settlements', 'audit'];
const RMA_ACTION_STEPS = ['submit', 'approve', 'reject', 'cancel', 'settle'];
const RMA_METHODS = Object.values(RmaMethod) as string[];
const RETURN_CONDITIONS = Object.values(ReturnCondition) as string[];

export interface CrmRmaLineRow {
  key: string;
  orderLineId: string;
  qty: string;
  condition: string;
  restockingFee: string;
  acceptedAmount?: string;
  display?: string;
}

/**
 * Sales return / RMA drawer (DES-UI §3 #11, §6.2): 3 settlement methods
 * (CREDIT_NOTE / REFUND / EXCHANGE), restocking fee, info/lines/settlements/audit
 * tabs, submit/approve/reject/cancel/settle workflow actions.
 */
@Component({
  selector: 'app-crm-rma-drawer',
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
    TabStripComponent,
    SkeletonComponent,
    CrmAuditPanelComponent,
    CrmFormSchemaComponent,
    TranslatePipe,
  ],
  changeDetection: ChangeDetectionStrategy.OnPush,
  templateUrl: './crm-rma-drawer.component.html',
})
export class CrmRmaDrawerComponent implements OnInit {
  private api = inject(CrmApiService);
  private i18n = inject(I18nService);
  private errors = inject(CrmErrorMapper);
  private permissions = inject(CrmPermissionService);

  returnId = input<string>('');
  tab = input<string>('info');
  step = input<string>('');
  auditTab = input<string>('approval');
  canManage = input<boolean>(true);
  canApprove = input<boolean>(true);
  canSettle = input<boolean>(true);
  canCancel = input<boolean>(true);
  initialOrderId = input<string>('');
  initialAccountId = input<string>('');
  defaultBranchId = input<string>('');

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
  readonly subError = signal('');
  readonly subLoading = signal(false);
  readonly fieldErrors = signal<Record<string, string>>({});
  readonly loaded = signal<CrmSalesReturn | null>(null);
  readonly lines = signal<CrmRmaLineRow[]>([]);
  readonly settlements = signal<CrmReturnSettlement[]>([]);
  readonly orderLines = signal<CrmSalesOrderLine[]>([]);
  readonly order = signal<EntityPickerOption | null>(null);
  readonly method = signal<string>(RmaMethod.CREDIT_NOTE);
  readonly reasonCode = signal('');
  readonly reasonNote = signal('');
  readonly restockingFee = signal('');
  readonly submitNote = signal('');
  readonly approvalComment = signal('');
  readonly cancelReason = signal('');
  readonly localAuditTab = signal('approval');
  readonly formPayload = signal<{ custom_fields_data: Record<string, unknown>; form_version: string }>({
    custom_fields_data: {},
    form_version: '',
  });
  private seq = 0;

  readonly isEdit = computed(() => this.returnId().trim().length > 0);
  readonly status = computed(() => (this.loaded()?.status ?? RmaStatus.DRAFT).toUpperCase());
  readonly isDraft = computed(() => this.status() === RmaStatus.DRAFT);
  readonly isRejected = computed(() => this.status() === RmaStatus.REJECTED);
  readonly isPendingApproval = computed(() => this.status() === RmaStatus.PENDING_APPROVAL);
  readonly isStockReceived = computed(() => this.status() === RmaStatus.STOCK_RECEIVED);
  readonly isEditableStatus = computed(() => this.isDraft() || this.isRejected());
  readonly editable = computed(
    () => this.canManage() && !this.busy() && !this.loading() && (!this.isEdit() || this.isEditableStatus()),
  );
  readonly formDisabled = computed(() => this.busy() || !this.editable());
  readonly canSubmitWorkflow = computed(
    () => this.isEdit() && this.canManage() && this.isEditableStatus() && !this.busy(),
  );
  readonly canApproveNow = computed(
    () => this.isEdit() && this.canApprove() && this.isPendingApproval() && !this.busy(),
  );
  readonly canCancelNow = computed(
    () =>
      this.isEdit() &&
      this.canCancel() &&
      [RmaStatus.DRAFT, RmaStatus.PENDING_APPROVAL].includes(this.status() as RmaStatus) &&
      !this.busy(),
  );
  readonly canSettleNow = computed(
    () =>
      this.isEdit() &&
      this.canSettle() &&
      this.isStockReceived() &&
      this.settlements().length === 0 &&
      !this.busy(),
  );

  readonly activeTab = computed(() => {
    const requested = this.tab();
    return RMA_TABS.includes(requested) ? requested : 'info';
  });

  readonly actionStep = computed(() => {
    const raw = (this.step() || '').toLowerCase();
    return RMA_ACTION_STEPS.includes(raw) ? raw : '';
  });

  readonly approvalTaskId = computed(() => {
    const rma = this.loaded() as unknown as {
      approval_task_id?: string;
      pending_task_id?: string;
      task_id?: string;
    } | null;
    return (rma?.approval_task_id ?? rma?.pending_task_id ?? rma?.task_id ?? '').trim();
  });

  readonly tabs = computed<TabItem[]>(() => {
    if (!this.isEdit()) {
      return [];
    }
    return [
      { id: 'info', labelKey: 'crm.rma.drawer.tab.info' },
      { id: 'lines', labelKey: 'crm.rma.drawer.tab.lines' },
      { id: 'settlements', labelKey: 'crm.rma.drawer.tab.settlements' },
      { id: 'audit', labelKey: 'crm.rma.drawer.tab.audit' },
    ];
  });

  readonly titleKey = computed(() =>
    this.isEdit() ? 'crm.rma.drawer.title' : 'crm.rma.drawer.title_create',
  );

  readonly activeAuditTab = computed(() => this.auditTab() || this.localAuditTab());

  readonly methodOptions: SelectOption[] = RMA_METHODS.map((value) => ({
    value,
    labelKey: `enum.crm.rma_method.${value.toLowerCase()}`,
  }));

  readonly conditionOptions: SelectOption[] = RETURN_CONDITIONS.map((value) => ({
    value,
    labelKey: `enum.crm.return_condition.${value.toLowerCase()}`,
  }));

  readonly orderLoader = (query: string): Observable<EntityPickerOption[]> => {
    if (!this.permissions.has('crm:sales-order:read')) {
      return of([]);
    }
    return this.api
      .listSalesOrders({ q: query.trim() || undefined, page: 0, size: 20, sort: 'created_at', direction: 'desc' })
      .pipe(
        map((response) =>
          (response?.data?.items ?? []).map((order: CrmSalesOrder) => ({
            id: order.id,
            code: order.order_no ?? '',
            name: order.account_display ?? order.order_no ?? '',
            inactive: !['PARTIAL_DELIVERED', 'DELIVERED'].includes((order.status ?? '').toUpperCase()),
          })),
        ),
        catchError(() => of([])),
      );
  };

  ngOnInit(): void {
    if (this.isEdit()) {
      this.loadReturn();
      return;
    }
    const orderId = this.initialOrderId().trim();
    if (orderId) {
      this.prefillOrder(orderId);
    }
  }

  private prefillOrder(orderId: string): void {
    this.order.set({ id: orderId, code: '', name: this.i18n.t('crm.common.unavailable_option') });
    this.loadOrderLines(orderId);
  }

  private loadReturn(): void {
    this.loading.set(true);
    this.loadErrorText.set('');
    this.api.getSalesReturn(this.returnId()).subscribe({
      next: (response) => {
        const rma = response?.data ?? null;
        if (!rma) {
          this.loadErrorText.set(this.i18n.t('crm.error.sales_return_not_found'));
          this.loading.set(false);
          return;
        }
        this.applyReturn(rma);
        this.loading.set(false);
        this.loadTabData();
      },
      error: (error: ApiErrorResponse) => {
        this.loadErrorText.set(this.errors.map(error).message);
        this.loading.set(false);
      },
    });
  }

  retryLoad(): void {
    this.loadReturn();
  }

  private applyReturn(rma: CrmSalesReturn): void {
    this.loaded.set(rma);
    if (rma.order_id) {
      this.order.set({
        id: rma.order_id,
        code: rma.order_no ?? '',
        name: rma.order_display ?? rma.account_display ?? rma.order_no ?? this.i18n.t('crm.common.unavailable_option'),
      });
      this.loadOrderLines(rma.order_id, true);
    } else {
      this.order.set(null);
    }
    this.method.set((rma.method ?? RmaMethod.CREDIT_NOTE) as RmaMethod);
    this.reasonCode.set(rma.reason_code ?? '');
    this.reasonNote.set(rma.reason_note ?? '');
    this.restockingFee.set(
      rma.restocking_fee === null || rma.restocking_fee === undefined ? '' : String(rma.restocking_fee),
    );
    this.formPayload.set({
      custom_fields_data: (rma.custom_fields_data ?? {}) as Record<string, unknown>,
      form_version: rma.form_version ?? '',
    });
    if (rma.lines?.length) {
      this.lines.set(rma.lines.map((line, index) => this.mapLine(line, index)));
    }
  }

  private mapLine(line: CrmSalesReturnLine, index: number): CrmRmaLineRow {
    const name = [line.sku_code, line.sku_name || line.description].filter(Boolean).join(' — ');
    return {
      key: `line-${line.id ?? index + 1}`,
      orderLineId: line.order_line_id ?? '',
      qty: line.qty === null || line.qty === undefined ? '' : String(line.qty),
      condition: (line.condition ?? ReturnCondition.GOOD).toUpperCase(),
      restockingFee:
        line.restocking_fee === null || line.restocking_fee === undefined ? '' : String(line.restocking_fee),
      acceptedAmount:
        line.accepted_amount === null || line.accepted_amount === undefined ? '' : String(line.accepted_amount),
      display: name || undefined,
    };
  }

  private loadOrderLines(orderId: string, silent = false): void {
    if (!orderId || !this.permissions.has('crm:sales-order:read')) {
      return;
    }
    if (!silent) {
      this.subLoading.set(true);
    }
    this.api
      .salesOrderLines(orderId, { page: 0, size: 200, sort: 'line_no', direction: 'asc' })
      .subscribe({
        next: (response) => {
          this.orderLines.set(response?.data?.items ?? []);
          this.subLoading.set(false);
        },
        error: () => {
          this.subLoading.set(false);
        },
      });
  }

  private loadTabData(tabOverride?: string): void {
    if (!this.isEdit()) {
      return;
    }
    const tab = tabOverride ?? this.activeTab();
    if (tab === 'lines' && this.lines().length === 0) {
      this.loadLinesFromApi();
      return;
    }
    if (tab === 'settlements') {
      this.loadSettlements();
    }
  }

  private loadLinesFromApi(): void {
    this.subLoading.set(true);
    this.subError.set('');
    this.api.salesReturnLines(this.returnId(), { page: 0, size: 200, sort: 'line_no', direction: 'asc' }).subscribe({
      next: (response) => {
        const items = response?.data?.items ?? [];
        this.lines.set(items.map((line, index) => this.mapLine(line, index)));
        this.subLoading.set(false);
      },
      error: (error: ApiErrorResponse) => {
        this.subError.set(this.errors.map(error).message);
        this.subLoading.set(false);
      },
    });
  }

  private loadSettlements(): void {
    this.subLoading.set(true);
    this.subError.set('');
    this.api.salesReturnSettlements(this.returnId()).subscribe({
      next: (response) => {
        this.settlements.set(response?.data?.items ?? []);
        this.subLoading.set(false);
      },
      error: (error: ApiErrorResponse) => {
        this.settlements.set([]);
        this.subError.set(this.errors.map(error).message);
        this.subLoading.set(false);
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

  onOrderChange(option: EntityPickerOption | null): void {
    const previous = this.order()?.id ?? '';
    this.order.set(option);
    this.clearError('order_id');
    if (option && option.id !== previous) {
      this.lines.set([]);
      this.loadOrderLines(option.id);
    }
  }

  onFormPayload(payload: { custom_fields_data: Record<string, unknown>; form_version: string }): void {
    this.formPayload.set(payload);
  }

  onTabChange(tabId: string): void {
    if (!RMA_TABS.includes(tabId)) {
      return;
    }
    this.subError.set('');
    this.tabChange.emit(tabId);
    this.loadTabData(tabId);
  }

  onAuditTabChange(tabId: string): void {
    this.localAuditTab.set(tabId);
    this.auditTabChange.emit(tabId);
  }

  lineRowId(index: number): string {
    return `crm-rma-line-row-${index + 1}`;
  }

  lineInputId(index: number, suffix: string): string {
    return `crm-rma-line-${index + 1}-${suffix}`;
  }

  trackLine(index: number, row: CrmRmaLineRow): string {
    return row.key || `line-${index}`;
  }

  lineOptions(row: CrmRmaLineRow): SelectOption[] {
    const options: SelectOption[] = [];
    for (const line of this.orderLines()) {
      if (!line.id) {
        continue;
      }
      options.push({
        value: line.id,
        label: this.orderLineText(line),
      });
    }
    if (row.orderLineId && !options.some((option) => option.value === row.orderLineId)) {
      options.unshift({
        value: row.orderLineId,
        label: row.display || row.orderLineId,
      });
    }
    return options;
  }

  orderLineText(line: CrmSalesOrderLine): string {
    const name = [line.sku_code, line.sku_name || line.description].filter(Boolean).join(' — ');
    const qty = formatCrmNumber(line.delivered_qty) || formatCrmNumber(line.qty) || '0';
    const prefix = line.line_no !== null && line.line_no !== undefined ? `#${line.line_no} ` : '';
    return `${prefix}${name || this.i18n.t('crm.common.unavailable_option')} (${qty})`;
  }

  addLine(): void {
    if (this.busy() || !this.editable()) {
      return;
    }
    if (!this.order()?.id) {
      this.fieldErrors.set({ order_id: this.i18n.t('crm.rma.drawer.error.order_required') });
      return;
    }
    const first = this.orderLines()[0]?.id ?? '';
    this.seq += 1;
    this.lines.update((rows) => [
      ...rows,
      { key: `new-${this.seq}`, orderLineId: first, qty: '', condition: ReturnCondition.GOOD, restockingFee: '' },
    ]);
  }

  removeLine(index: number): void {
    if (this.busy() || !this.editable()) {
      return;
    }
    this.lines.update((rows) => rows.filter((_, idx) => idx !== index));
  }

  updateLine(index: number, field: keyof CrmRmaLineRow, value: string): void {
    this.lines.update((rows) => rows.map((row, idx) => (idx === index ? { ...row, [field]: value } : row)));
    this.clearError('lines');
  }

  methodLabel(value: unknown): string {
    const raw = String(value ?? '').toUpperCase();
    return raw ? crmEnumLabel(this.i18n, 'rma_method', raw) : '—';
  }

  statusLabel(value: unknown): string {
    const raw = String(value ?? '').toUpperCase();
    return raw ? crmEnumLabel(this.i18n, 'rma_status', raw) : '—';
  }

  conditionLabel(value: unknown): string {
    const raw = String(value ?? '').toUpperCase();
    return raw ? crmEnumLabel(this.i18n, 'return_condition', raw) : '—';
  }

  settlementStatusLabel(value: unknown): string {
    const raw = String(value ?? '').toUpperCase();
    return raw ? crmEnumLabel(this.i18n, 'return_settlement_status', raw) : '—';
  }

  statusVariant(): 'success' | 'warning' | 'danger' | 'info' | 'default' {
    return crmBadgeVariant(this.status());
  }

  moneyText(value: unknown): string {
    return formatCrmNumber(value) || '—';
  }

  dateText(value: unknown): string {
    return formatCrmDate(value) || '—';
  }

  save(): void {
    if (this.busy() || !this.editable()) {
      return;
    }
    const errors: Record<string, string> = {};
    if (!this.order()?.id) {
      errors['order_id'] = this.i18n.t('crm.rma.drawer.error.order_required');
    }
    if (!this.reasonCode().trim()) {
      errors['reason_code'] = this.i18n.t('crm.rma.drawer.error.reason_code_required');
    }
    const headerFee = this.restockingFee().trim() ? parseCrmNumberInput(this.restockingFee()) : null;
    if (this.restockingFee().trim() && (headerFee === null || headerFee < 0)) {
      errors['restocking_fee'] = this.i18n.t('crm.rma.drawer.error.restocking_fee_invalid');
    }
    const rows = this.lines();
    if (!this.isEdit() && rows.length === 0) {
      errors['lines'] = this.i18n.t('crm.rma.drawer.error.lines_required');
    }
    const linePayload: Array<Record<string, unknown>> = [];
    for (const row of rows) {
      if (!row.orderLineId.trim()) {
        errors['lines'] = this.i18n.t('crm.rma.drawer.error.line_order_line_required');
        break;
      }
      const qty = parseCrmNumberInput(row.qty);
      if (qty === null || qty <= 0) {
        errors['lines'] = this.i18n.t('crm.rma.drawer.error.line_qty_invalid');
        break;
      }
      const fee = row.restockingFee.trim() ? parseCrmNumberInput(row.restockingFee) : null;
      if (row.restockingFee.trim() && (fee === null || fee < 0)) {
        errors['lines'] = this.i18n.t('crm.rma.drawer.error.restocking_fee_invalid');
        break;
      }
      linePayload.push({
        order_line_id: row.orderLineId,
        qty,
        condition: row.condition,
        restocking_fee: fee,
      });
    }
    this.fieldErrors.set(errors);
    if (Object.keys(errors).length) {
      focusFirstCrmError(errors, [
        ['order_id', 'crm-rma-drawer-field-order'],
        ['reason_code', 'crm-rma-drawer-field-reason'],
        ['restocking_fee', 'crm-rma-drawer-field-restocking-fee'],
      ]);
      return;
    }
    const payload: Record<string, unknown> = {
      method: this.method(),
      reason_code: this.reasonCode().trim(),
      reason_note: nullIfEmpty(this.reasonNote()),
      restocking_fee: headerFee,
      lines: linePayload,
    };
    this.busy.set(true);
    this.errorText.set('');
    if (this.isEdit()) {
      this.api.updateSalesReturn(this.returnId(), payload).subscribe({
        next: () => {
          this.busy.set(false);
          this.saved.emit({ messageKey: 'crm.success.rma_updated', created: false, id: this.returnId() });
        },
        error: (error: ApiErrorResponse) => this.applyApiError(error),
      });
      return;
    }
    const formPayload = this.formPayload();
    payload['order_id'] = this.order()?.id ?? null;
    payload['warehouse_id'] = null;
    payload['custom_fields_data'] = formPayload.custom_fields_data;
    payload['form_version'] = nullIfEmpty(formPayload.form_version);
    payload['idempotency_key'] = crmIdempotencyKey('crm-rma-create');
    this.api.createSalesReturn(payload).subscribe({
      next: (response) => {
        this.busy.set(false);
        this.saved.emit({
          messageKey: 'crm.success.rma_created',
          created: true,
          createDrawer: 'rma',
          id: response?.data?.id,
        });
      },
      error: (error: ApiErrorResponse) => this.applyApiError(error),
    });
  }

  requestAction(step: 'submit' | 'approve' | 'reject' | 'cancel' | 'settle'): void {
    if (this.busy()) {
      return;
    }
    this.errorText.set('');
    this.submitNote.set('');
    this.approvalComment.set('');
    this.cancelReason.set('');
    this.stepChange.emit(step);
  }

  cancelAction(): void {
    this.stepChange.emit('');
  }

  submitRma(): void {
    if (!this.canSubmitWorkflow()) {
      return;
    }
    this.runAction(
      this.api.submitSalesReturn(this.returnId(), {
        note: nullIfEmpty(this.submitNote()),
        idempotency_key: crmIdempotencyKey('crm-rma-submit'),
      }),
      'crm.success.rma_submitted',
    );
  }

  approveRma(): void {
    this.approvalAction('APPROVE', 'crm.success.rma_approved');
  }

  rejectRma(): void {
    this.approvalAction('REJECT', 'crm.success.rma_rejected');
  }

  private approvalAction(action: 'APPROVE' | 'REJECT', messageKey: string): void {
    if (!this.canApproveNow() || !this.approvalTaskId()) {
      return;
    }
    if (action === 'REJECT' && !this.approvalComment().trim()) {
      this.fieldErrors.set({ comment: this.i18n.t('crm.rma.drawer.error.comment_required') });
      focusFirstCrmError({ comment: '1' }, [['comment', 'crm-rma-drawer-field-approval-comment']]);
      return;
    }
    this.runAction(
      this.api.salesReturnApprovalAction(this.returnId(), {
        task_id: this.approvalTaskId(),
        action,
        comment: nullIfEmpty(this.approvalComment()),
        idempotency_key: crmIdempotencyKey('crm-rma-approval'),
      }),
      messageKey,
    );
  }

  cancelRma(): void {
    if (!this.canCancelNow()) {
      return;
    }
    const reason = this.cancelReason().trim();
    if (!reason) {
      this.fieldErrors.set({ cancel_reason: this.i18n.t('crm.rma.drawer.error.reason_required') });
      focusFirstCrmError({ cancel_reason: '1' }, [['cancel_reason', 'crm-rma-drawer-field-cancel-reason']]);
      return;
    }
    this.runAction(this.api.cancelSalesReturn(this.returnId(), { reason }), 'crm.success.rma_cancelled');
  }

  settleRma(): void {
    if (!this.canSettleNow()) {
      return;
    }
    this.busy.set(true);
    this.errorText.set('');
    this.api
      .settleSalesReturn(this.returnId(), { idempotency_key: crmIdempotencyKey('crm-rma-settle') })
      .subscribe({
        next: () => {
          this.busy.set(false);
          this.stepChange.emit('');
          this.saved.emit({
            messageKey: 'crm.success.rma_settled',
            created: false,
            id: this.returnId(),
          });
        },
        error: (error: ApiErrorResponse) => {
          this.busy.set(false);
          this.applyApiError(error);
        },
      });
  }

  private runAction(observable: Observable<unknown>, messageKey: string): void {
    this.busy.set(true);
    this.errorText.set('');
    observable.subscribe({
      next: () => {
        this.busy.set(false);
        this.stepChange.emit('');
        this.saved.emit({ messageKey, created: false, id: this.returnId() });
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
        ['order_id', 'crm-rma-drawer-field-order'],
        ['reason_code', 'crm-rma-drawer-field-reason'],
        ['restocking_fee', 'crm-rma-drawer-field-restocking-fee'],
        ['comment', 'crm-rma-drawer-field-approval-comment'],
        ['cancel_reason', 'crm-rma-drawer-field-cancel-reason'],
      ]);
      return;
    }
    this.errorText.set(mapped.message);
  }
}
