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
  SharpButtonComponent,
  SharpInputComponent,
  SharpTextareaComponent,
  SkeletonComponent,
  TabItem,
  TabStripComponent,
  TranslatePipe,
} from '@shared';
import { ContractStatus } from '@shared/enums/crm.enum';
import { CrmApiService } from '../core/crm-api.service';
import { CrmDrawerSaved } from '../core/crm-drawer.model';
import { CrmErrorMapper } from '../core/crm-error.mapper';
import {
  CrmAccount,
  CrmContract,
  CrmOptionItem,
  CrmPaymentMilestone,
  CrmSalesOrder,
} from '../core/crm.model';
import { CrmPermissionService } from '../core/crm-permission.service';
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

const CONTRACT_STATUSES = Object.values(ContractStatus) as string[];
const CONTRACT_TABS = ['info', 'milestones', 'orders', 'audit'];

/**
 * Contract drawer (DES-UI §3 #9, §6.2): info/milestones/orders/audit tabs,
 * submit/approve/reject/terminate and renewal visibility.
 */
@Component({
  selector: 'app-crm-contract-drawer',
  standalone: true,
  imports: [
    CommonModule,
    DrawerComponent,
    FormGridComponent,
    FormActionsComponent,
    SharpInputComponent,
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
  templateUrl: './crm-contract-drawer.component.html',
})
export class CrmContractDrawerComponent implements OnInit {
  private api = inject(CrmApiService);
  private i18n = inject(I18nService);
  private errors = inject(CrmErrorMapper);
  private permissions = inject(CrmPermissionService);

  contractId = input<string>('');
  tab = input<string>('info');
  step = input<string>('');
  auditTab = input<string>('approval');
  canManage = input<boolean>(true);
  canApprove = input<boolean>(true);
  defaultBranchId = input<string>('');
  initialAccountId = input<string>('');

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
  readonly loaded = signal<CrmContract | null>(null);
  readonly milestones = signal<CrmPaymentMilestone[]>([]);
  readonly orders = signal<CrmSalesOrder[]>([]);
  readonly subLoading = signal(false);
  readonly subError = signal('');
  readonly localAuditTab = signal('approval');

  readonly account = signal<EntityPickerOption | null>(null);
  readonly title = signal('');
  readonly startDate = signal('');
  readonly endDate = signal('');
  readonly contractValue = signal('');
  readonly currencyCode = signal('VND');
  readonly renewalNoticeDays = signal('30');
  readonly terminateReason = signal('');
  readonly approvalComment = signal('');
  readonly milestoneName = signal('');
  readonly milestoneDueDate = signal('');
  readonly milestoneAmount = signal('');
  readonly formPayload = signal<{ custom_fields_data: Record<string, unknown>; form_version: string }>({
    custom_fields_data: {},
    form_version: '',
  });

  readonly isEdit = computed(() => this.contractId().trim().length > 0);
  readonly status = computed(() => (this.loaded()?.status ?? ContractStatus.DRAFT).toUpperCase());
  readonly isDraft = computed(() => this.status() === ContractStatus.DRAFT);
  readonly isPendingApproval = computed(() => this.status() === ContractStatus.PENDING_APPROVAL);
  readonly isActive = computed(() => [ContractStatus.ACTIVE, ContractStatus.EXPIRING_SOON].includes(this.status() as ContractStatus));
  readonly editable = computed(() => this.canManage() && !this.busy() && !this.loading() && (!this.isEdit() || this.isDraft()));
  readonly canSubmit = computed(() => this.editable());
  readonly canSubmitWorkflow = computed(() => this.isEdit() && this.canManage() && this.isDraft() && !this.busy());
  readonly canApproveNow = computed(() => this.isEdit() && this.canApprove() && this.isPendingApproval() && !this.busy());
  readonly canTerminateNow = computed(() => this.isEdit() && this.canManage() && this.isActive() && !this.busy());
  readonly actionStep = computed(() => {
    const raw = (this.step() || '').toLowerCase();
    return ['terminate', 'approve', 'reject'].includes(raw) ? raw : '';
  });
  readonly approvalTaskId = computed(() => {
    const contract = this.loaded() as unknown as { approval_task_id?: string; pending_task_id?: string; task_id?: string } | null;
    return (contract?.approval_task_id ?? contract?.pending_task_id ?? contract?.task_id ?? '').trim();
  });

  readonly activeTab = computed(() => {
    const requested = this.tab();
    return CONTRACT_TABS.includes(requested) ? requested : 'info';
  });

  readonly tabs = computed<TabItem[]>(() => {
    if (!this.isEdit()) {
      return [];
    }
    return [
      { id: 'info', labelKey: 'crm.contract.drawer.tab.info' },
      { id: 'milestones', labelKey: 'crm.contract.drawer.tab.milestones' },
      { id: 'orders', labelKey: 'crm.contract.drawer.tab.orders' },
      { id: 'audit', labelKey: 'crm.contract.drawer.tab.audit' },
    ];
  });

  readonly titleKey = computed(() =>
    this.isEdit() ? 'crm.contract.drawer.title' : 'crm.contract.drawer.title_create',
  );

  readonly statusLabel = computed(() => {
    const status = this.status();
    return CONTRACT_STATUSES.includes(status) ? crmEnumLabel(this.i18n, 'contract_status', status) : status;
  });

  readonly statusVariant = computed(() => crmBadgeVariant(this.status()));
  readonly activeAuditTab = computed(() => this.auditTab() || this.localAuditTab());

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
      this.loadContract();
    } else {
      const accountId = this.initialAccountId().trim();
      if (accountId) {
        this.prefillAccount(accountId);
      }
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

  private loadContract(): void {
    this.loading.set(true);
    this.loadErrorText.set('');
    this.api.getContract(this.contractId()).subscribe({
      next: (response) => {
        const contract = response?.data ?? null;
        if (!contract) {
          this.loadErrorText.set(this.i18n.t('crm.error.contract_not_found'));
          this.loading.set(false);
          return;
        }
        this.applyContract(contract);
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
    this.loadContract();
  }

  private applyContract(contract: CrmContract): void {
    this.loaded.set(contract);
    if (contract.account_id) {
      this.account.set({
        id: contract.account_id,
        code: '',
        name: (contract.account_display ?? '').trim() || this.i18n.t('crm.common.unavailable_option'),
      });
    } else {
      this.account.set(null);
    }
    this.title.set(contract.title ?? '');
    this.startDate.set(contract.start_date ?? '');
    this.endDate.set(contract.end_date ?? '');
    this.contractValue.set(
      contract.contract_value === null || contract.contract_value === undefined ? '' : String(contract.contract_value),
    );
    this.currencyCode.set(contract.currency_code ?? 'VND');
    this.renewalNoticeDays.set(
      contract.renewal_notice_days === null || contract.renewal_notice_days === undefined
        ? '30'
        : String(contract.renewal_notice_days),
    );
  }

  private loadTabData(tabOverride?: string): void {
    if (!this.isEdit()) {
      return;
    }
    const tab = tabOverride ?? this.activeTab();
    if (tab === 'milestones') {
      this.subLoading.set(true);
      this.subError.set('');
      this.api.contractMilestones(this.contractId()).subscribe({
        next: (response) => {
          this.milestones.set(response?.data?.items ?? []);
          this.subLoading.set(false);
        },
        error: (error: ApiErrorResponse) => {
          this.milestones.set([]);
          this.subError.set(this.errors.map(error).message);
          this.subLoading.set(false);
        },
      });
      return;
    }
    if (tab === 'orders') {
      this.subLoading.set(true);
      this.subError.set('');
      this.api.contractOrders(this.contractId(), { page: 0, size: 100, sort: 'created_at', direction: 'desc' }).subscribe({
        next: (response) => {
          this.orders.set(response?.data?.items ?? []);
          this.subLoading.set(false);
        },
        error: (error: ApiErrorResponse) => {
          this.orders.set([]);
          this.subError.set(this.errors.map(error).message);
          this.subLoading.set(false);
        },
      });
    }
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

  onFormPayload(payload: { custom_fields_data: Record<string, unknown>; form_version: string }): void {
    this.formPayload.set(payload);
  }

  onTabChange(tabId: string): void {
    if (!CONTRACT_TABS.includes(tabId)) {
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

  moneyText(value: unknown): string {
    return formatCrmNumber(value) || '—';
  }

  dateText(value: unknown): string {
    return formatCrmDate(value) || '—';
  }

  dateOnlyText(value: unknown): string {
    return formatCrmDateOnly(value) || '—';
  }

  milestoneStatusLabel(value: unknown): string {
    const raw = String(value ?? '').toUpperCase();
    return raw ? crmEnumLabel(this.i18n, 'milestone_status', raw) : '—';
  }

  milestoneStatusVariant(value: unknown): 'success' | 'warning' | 'danger' | 'info' | 'default' {
    return crmBadgeVariant(value);
  }

  orderStatusLabel(value: unknown): string {
    const raw = String(value ?? '').toUpperCase();
    return raw ? crmEnumLabel(this.i18n, 'sales_order_status', raw) : '—';
  }

  save(): void {
    if (this.busy() || !this.editable()) {
      return;
    }
    const errors: Record<string, string> = {};
    if (!this.isEdit() && !this.account()) {
      errors['account_id'] = this.i18n.t('crm.contract.drawer.error.account_required');
    }
    const value = this.contractValue().trim();
    let valueNumber: number | null = null;
    if (value) {
      valueNumber = parseCrmNumberInput(value);
      if (valueNumber === null || valueNumber < 0) {
        errors['contract_value'] = this.i18n.t('crm.contract.drawer.error.value_invalid');
      }
    }
    if (this.startDate().trim() && this.endDate().trim() && this.endDate() < this.startDate()) {
      errors['end_date'] = this.i18n.t('crm.contract.drawer.error.date_range_invalid');
    }
    const notice = parseCrmNumberInput(this.renewalNoticeDays());
    if (this.renewalNoticeDays().trim() && (notice === null || notice < 0)) {
      errors['renewal_notice_days'] = this.i18n.t('crm.contract.drawer.error.renewal_invalid');
    }
    this.fieldErrors.set(errors);
    if (Object.keys(errors).length) {
      focusFirstCrmError(errors, [
        ['account_id', 'crm-contract-drawer-field-account'],
        ['title', 'crm-contract-drawer-field-title'],
        ['end_date', 'crm-contract-drawer-field-end-date'],
        ['contract_value', 'crm-contract-drawer-field-value'],
      ]);
      return;
    }
    const formPayload = this.formPayload();
    const payload: Record<string, unknown> = {
      title: nullIfEmpty(this.title()),
      start_date: nullIfEmpty(this.startDate()),
      end_date: nullIfEmpty(this.endDate()),
      contract_value: valueNumber,
      currency_code: nullIfEmpty(this.currencyCode()),
      renewal_notice_days: notice ?? 30,
      custom_fields_data: formPayload.custom_fields_data,
      form_version: nullIfEmpty(formPayload.form_version),
    };
    this.busy.set(true);
    this.errorText.set('');
    if (this.isEdit()) {
      this.api.updateContract(this.contractId(), payload).subscribe({
        next: () => {
          this.busy.set(false);
          this.saved.emit({ messageKey: 'crm.success.contract_updated', created: false, id: this.contractId() });
        },
        error: (error: ApiErrorResponse) => this.applyApiError(error),
      });
      return;
    }
    payload['account_id'] = this.account()?.id ?? null;
    payload['branch_id'] = nullIfEmpty(this.defaultBranchId());
    payload['idempotency_key'] = crmIdempotencyKey('crm-contract-create');
    this.api.createContract(payload).subscribe({
      next: (response) => {
        this.busy.set(false);
        this.saved.emit({
          messageKey: 'crm.success.contract_created',
          created: true,
          createDrawer: 'contract',
          id: response?.data?.id,
        });
      },
      error: (error: ApiErrorResponse) => this.applyApiError(error),
    });
  }

  submitContract(): void {
    if (!this.canSubmitWorkflow()) {
      return;
    }
    this.runAction(
      this.api.submitContract(this.contractId(), {
        idempotency_key: crmIdempotencyKey('crm-contract-submit'),
      }),
      'crm.success.contract_submitted',
    );
  }

  requestAction(step: 'terminate' | 'approve' | 'reject'): void {
    if (this.busy()) {
      return;
    }
    this.errorText.set('');
    this.terminateReason.set('');
    this.approvalComment.set('');
    this.stepChange.emit(step);
  }

  cancelAction(): void {
    this.stepChange.emit('');
  }

  approveContract(): void {
    this.contractApproval('APPROVE', 'crm.success.contract_approved');
  }

  rejectContract(): void {
    this.contractApproval('REJECT', 'crm.success.contract_rejected');
  }

  private contractApproval(action: 'APPROVE' | 'REJECT', messageKey: string): void {
    if (!this.canApproveNow() || !this.approvalTaskId()) {
      return;
    }
    if (action === 'REJECT' && !this.approvalComment().trim()) {
      this.fieldErrors.set({ comment: this.i18n.t('crm.contract.drawer.error.comment_required') });
      focusFirstCrmError({ comment: '1' }, [['comment', 'crm-contract-drawer-field-approval-comment']]);
      return;
    }
    this.runAction(
      this.api.contractApprovalAction(this.contractId(), {
        task_id: this.approvalTaskId(),
        action,
        comment: nullIfEmpty(this.approvalComment()),
        idempotency_key: crmIdempotencyKey('crm-contract-approval'),
      }),
      messageKey,
    );
  }

  terminateContract(): void {
    if (!this.canTerminateNow()) {
      return;
    }
    const reason = this.terminateReason().trim();
    if (!reason) {
      this.fieldErrors.set({ reason: this.i18n.t('crm.contract.drawer.error.reason_required') });
      focusFirstCrmError({ reason: '1' }, [['reason', 'crm-contract-drawer-field-terminate-reason']]);
      return;
    }
    this.runAction(
      this.api.terminateContract(this.contractId(), { reason }),
      'crm.success.contract_terminated',
    );
  }

  private runAction(observable: Observable<unknown>, messageKey: string): void {
    this.busy.set(true);
    this.errorText.set('');
    observable.subscribe({
      next: () => {
        this.busy.set(false);
        this.stepChange.emit('');
        this.saved.emit({ messageKey, created: false, id: this.contractId() });
      },
      error: (error: ApiErrorResponse) => {
        this.busy.set(false);
        this.applyApiError(error);
      },
    });
  }

  addMilestone(): void {
    if (!this.isEdit() || this.busy() || !this.canManage()) {
      return;
    }
    const amount = parseCrmNumberInput(this.milestoneAmount());
    if (!this.milestoneName().trim() || amount === null || amount <= 0) {
      this.subError.set(this.i18n.t('crm.contract.drawer.error.milestone_invalid'));
      return;
    }
    this.busy.set(true);
    this.subError.set('');
    this.api.createContractMilestone(this.contractId(), {
      name: this.milestoneName().trim(),
      due_date: nullIfEmpty(this.milestoneDueDate()),
      amount,
    }).subscribe({
      next: () => {
        this.busy.set(false);
        this.milestoneName.set('');
        this.milestoneDueDate.set('');
        this.milestoneAmount.set('');
        this.loadTabData('milestones');
      },
      error: (error: ApiErrorResponse) => {
        this.busy.set(false);
        this.subError.set(this.errors.map(error).message);
      },
    });
  }

  deleteMilestone(milestone: CrmPaymentMilestone): void {
    if (!milestone.id || this.busy() || !this.canManage()) {
      return;
    }
    this.busy.set(true);
    this.subError.set('');
    this.api.deleteContractMilestone(this.contractId(), milestone.id).subscribe({
      next: () => {
        this.busy.set(false);
        this.loadTabData('milestones');
      },
      error: (error: ApiErrorResponse) => {
        this.busy.set(false);
        this.subError.set(this.errors.map(error).message);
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
        ['account_id', 'crm-contract-drawer-field-account'],
        ['title', 'crm-contract-drawer-field-title'],
        ['end_date', 'crm-contract-drawer-field-end-date'],
        ['contract_value', 'crm-contract-drawer-field-value'],
        ['reason', 'crm-contract-drawer-field-terminate-reason'],
        ['comment', 'crm-contract-drawer-field-approval-comment'],
      ]);
      return;
    }
    this.errorText.set(mapped.message);
  }

  requestSubDrawer(kind: 'doc-output' | 'audit'): void {
    this.openSubDrawer.emit(kind);
  }
}
