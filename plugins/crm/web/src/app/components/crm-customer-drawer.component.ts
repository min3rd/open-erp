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
  SharpToggleComponent,
  SkeletonComponent,
  TranslatePipe,
} from '@shared';
import { AccountStatus, CustomerType, ReferrerType } from '@shared/enums/crm.enum';
import { CrmApiService } from '../core/crm-api.service';
import { CrmDrawerSaved } from '../core/crm-drawer.model';
import { CrmErrorMapper } from '../core/crm-error.mapper';
import { CrmAccount, CrmOptionItem } from '../core/crm.model';
import { CrmPermissionService } from '../core/crm-permission.service';
import { referrerIsInactive } from '../core/crm-display.util';
import {
  CrmReferrerFormValue,
  changeReferrerType,
  emptyReferrerFormValue,
  referrerFormFromRecord,
  validateCrmReferral,
} from '../core/crm-referral.util';
import {
  crmIdempotencyKey,
  focusFirstCrmError,
  nullIfEmpty,
  parseCrmNumberInput,
} from '../core/crm-ui.util';
import { CrmReferrerFieldsComponent } from './crm-referrer-fields.component';
import { CrmFormSchemaComponent } from './crm-form-schema.component';

const CUSTOMER_TYPES = Object.values(CustomerType) as string[];
const ACCOUNT_STATUSES = Object.values(AccountStatus) as string[];

/**
 * Customer (Account) create/edit drawer (DES-UI-S14-001 §4.4).
 * Includes the shared referral block with self-reference guard and never
 * renders a commission area.
 */
@Component({
  selector: 'app-crm-customer-drawer',
  standalone: true,
  imports: [
    CommonModule,
    DrawerComponent,
    FormGridComponent,
    FormActionsComponent,
    SharpInputComponent,
    SharpSelectComponent,
    SharpToggleComponent,
    SharpButtonComponent,
    EntityPickerComponent,
    SkeletonComponent,
    CrmReferrerFieldsComponent,
    CrmFormSchemaComponent,
    TranslatePipe,
  ],
  changeDetection: ChangeDetectionStrategy.OnPush,
  templateUrl: './crm-customer-drawer.component.html',
})
export class CrmCustomerDrawerComponent implements OnInit {
  private api = inject(CrmApiService);
  private i18n = inject(I18nService);
  private errors = inject(CrmErrorMapper);
  private permissions = inject(CrmPermissionService);

  /** Empty string = create mode. */
  accountId = input<string>('');
  employees = input<CrmOptionItem[]>([]);
  branches = input<CrmOptionItem[]>([]);
  canManage = input<boolean>(true);
  canManageCredit = input<boolean>(true);
  defaultBranchId = input<string>('');

  closed = output<void>();
  saved = output<CrmDrawerSaved>();

  readonly loading = signal(false);
  readonly busy = signal(false);
  readonly loadErrorText = signal('');
  readonly errorText = signal('');
  readonly fieldErrors = signal<Record<string, string>>({});
  readonly loaded = signal<CrmAccount | null>(null);

  readonly name = signal('');
  readonly customerType = signal(CustomerType.B2B);
  readonly status = signal(AccountStatus.ACTIVE);
  readonly taxCode = signal('');
  readonly phone = signal('');
  readonly email = signal('');
  readonly tier = signal('');
  readonly paymentTerm = signal('');
  readonly creditLimit = signal('');
  readonly creditUnlimited = signal(false);
  readonly blacklistReason = signal('');
  readonly ownerId = signal('');
  readonly branchId = signal('');
  readonly parentAccount = signal<EntityPickerOption | null>(null);
  readonly referrer = signal<CrmReferrerFormValue>(emptyReferrerFormValue());
  readonly referrerAccount = signal<EntityPickerOption | null>(null);
  readonly formPayload = signal<{ custom_fields_data: Record<string, unknown>; form_version: string }>({
    custom_fields_data: {},
    form_version: '',
  });

  readonly isEdit = computed(() => this.accountId().trim().length > 0);
  readonly formDisabled = computed(() => this.busy() || !this.canManage());
  readonly creditDisabled = computed(() => this.formDisabled() || !this.canManageCredit() || this.creditUnlimited());
  readonly canSubmit = computed(() => this.canManage() && !this.loading());

  readonly titleKey = computed(() =>
    this.isEdit() ? 'crm.customer.drawer.title' : 'crm.customer.drawer.title_create',
  );

  readonly typeOptions = computed<SelectOption[]>(() =>
    CUSTOMER_TYPES.map((value) => ({
      value,
      labelKey: `enum.crm.customer_type.${value.toLowerCase()}`,
    })),
  );

  readonly statusOptions = computed<SelectOption[]>(() =>
    ACCOUNT_STATUSES.map((value) => ({
      value,
      labelKey: `enum.crm.account_status.${value.toLowerCase()}`,
    })),
  );

  readonly ownerOptions = computed<SelectOption[]>(() => {
    const options: SelectOption[] = [{ value: '', labelKey: 'crm.customer.drawer.field.owner_placeholder' }];
    const seen = new Set<string>();
    for (const employee of this.employees()) {
      if (!employee.id || seen.has(employee.id)) {
        continue;
      }
      seen.add(employee.id);
      options.push({
        value: employee.id,
        label: employee.code && employee.name ? `${employee.name} - ${employee.code}` : employee.name || employee.code,
      });
    }
    const current = this.ownerId();
    if (current && !seen.has(current)) {
      const display = (this.loaded()?.owner_display ?? '').trim() || this.i18n.t('crm.common.unavailable_option');
      options.splice(1, 0, { value: current, label: display });
    }
    return options;
  });

  readonly branchOptions = computed<SelectOption[]>(() => {
    const options: SelectOption[] = [{ value: '', labelKey: 'crm.customer.drawer.field.branch_placeholder' }];
    const seen = new Set<string>();
    for (const branch of this.branches()) {
      if (!branch.id || seen.has(branch.id)) {
        continue;
      }
      seen.add(branch.id);
      options.push({
        value: branch.id,
        label: branch.code && branch.name ? `${branch.code} - ${branch.name}` : branch.name || branch.code,
      });
    }
    const current = this.branchId();
    if (current && !seen.has(current)) {
      const display = (this.loaded()?.branch_name ?? this.loaded()?.branch_display ?? '').trim()
        || this.i18n.t('crm.common.unavailable_option');
      options.splice(1, 0, { value: current, label: display });
    }
    return options;
  });

  readonly employeeReferrerDisplay = computed(() => {
    const account = this.loaded();
    if (!account) {
      return '';
    }
    return (account.referrer_display ?? account.referrer_name ?? '').trim();
  });

  readonly employeeReferrerInactive = computed(() => {
    const account = this.loaded();
    if (!account) {
      return false;
    }
    if (referrerIsInactive(account)) {
      return true;
    }
    const id = account.referrer_employee_id;
    const list = this.employees();
    return Boolean(id) && list.length > 0 && !list.some((item) => item.id === id);
  });

  readonly accountReferrerInactive = computed(() => referrerIsInactive(this.loaded()));

  readonly parentLoader = (query: string): Observable<EntityPickerOption[]> =>
    this.accountLoaderInternal(query, this.accountId());

  readonly accountLoader = (query: string): Observable<EntityPickerOption[]> =>
    this.accountLoaderInternal(query, this.accountId());

  ngOnInit(): void {
    if (this.isEdit()) {
      this.loadAccount();
      return;
    }
    const branch = this.defaultBranchId().trim();
    if (branch) {
      this.branchId.set(branch);
    }
  }

  private accountLoaderInternal(query: string, excludeId: string): Observable<EntityPickerOption[]> {
    if (!this.permissions.has('crm:account:read')) {
      return of([]);
    }
    return this.api
      .listAccounts({ q: query.trim() || undefined, page: 0, size: 20, sort: 'name', direction: 'asc' })
      .pipe(
        map((response) =>
          (response?.data?.items ?? [])
            .filter((account: CrmAccount) => !excludeId || account.id !== excludeId)
            .map((account: CrmAccount) => ({
              id: account.id,
              code: account.account_code ?? '',
              name: account.name ?? '',
              inactive: (account.status ?? 'ACTIVE').toUpperCase() !== 'ACTIVE',
            })),
        ),
        catchError(() => of([])),
      );
  }

  private loadAccount(): void {
    this.loading.set(true);
    this.loadErrorText.set('');
    this.api.getAccount(this.accountId()).subscribe({
      next: (response) => {
        const account = response?.data ?? null;
        if (!account) {
          this.loadErrorText.set(this.i18n.t('crm.error.account_not_found'));
          this.loading.set(false);
          return;
        }
        this.applyAccount(account);
        this.loading.set(false);
      },
      error: (error: ApiErrorResponse) => {
        this.loadErrorText.set(this.errors.map(error).message);
        this.loading.set(false);
      },
    });
  }

  retryLoad(): void {
    this.loadAccount();
  }

  private applyAccount(account: CrmAccount): void {
    this.loaded.set(account);
    this.name.set(account.name ?? '');
    this.customerType.set(
      (CUSTOMER_TYPES.includes(String(account.customer_type ?? '').toUpperCase())
        ? String(account.customer_type).toUpperCase()
        : CustomerType.B2B) as CustomerType,
    );
    this.status.set(
      (ACCOUNT_STATUSES.includes(String(account.status ?? '').toUpperCase())
        ? String(account.status).toUpperCase()
        : AccountStatus.ACTIVE) as AccountStatus,
    );
    this.taxCode.set(account.tax_code ?? '');
    this.phone.set(account.phone ?? '');
    this.email.set(account.email ?? '');
    this.tier.set(account.tier ?? '');
    this.paymentTerm.set(account.payment_term_code ?? '');
    this.creditUnlimited.set(account.credit_limit_unlimited === true);
    this.creditLimit.set(
      account.credit_limit === null || account.credit_limit === undefined ? '' : String(account.credit_limit),
    );
    this.blacklistReason.set(account.blacklist_reason ?? '');
    this.ownerId.set(account.owner_employee_id ?? '');
    this.branchId.set(account.branch_id ?? '');
    if (account.parent_account_id) {
      const display = (account.parent_display ?? '').trim();
      this.parentAccount.set({
        id: account.parent_account_id,
        code: '',
        name: display || this.i18n.t('crm.common.unavailable_option'),
      });
    } else {
      this.parentAccount.set(null);
    }
    const referral = referrerFormFromRecord(account);
    this.referrer.set(referral);
    if (referral.referrerType === ReferrerType.CUSTOMER && referral.referrerAccountId) {
      const display = (account.referrer_display ?? account.referrer_name ?? '').trim()
        || this.i18n.t('crm.referrer.inactive');
      this.referrerAccount.set({
        id: referral.referrerAccountId,
        code: '',
        name: display,
        inactive: referrerIsInactive(account),
      });
    } else {
      this.referrerAccount.set(null);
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

  setText(field: string, signalRef: { set: (value: string) => void }, value: string): void {
    signalRef.set(value);
    this.clearError(field);
  }

  onCustomerTypeChange(value: string): void {
    this.customerType.set(value as CustomerType);
    this.clearError('customer_type');
  }

  onStatusChange(value: string): void {
    this.status.set(value as AccountStatus);
    if (value !== AccountStatus.BLACKLISTED) {
      this.blacklistReason.set('');
      this.clearError('blacklist_reason');
    }
    this.clearError('status');
  }

  onCreditUnlimitedChange(checked: boolean): void {
    this.creditUnlimited.set(checked);
    if (checked) {
      this.creditLimit.set('');
      this.clearError('credit_limit');
    }
  }

  onOwnerChange(value: string): void {
    this.ownerId.set(value);
    this.clearError('owner_employee_id');
  }

  onBranchChange(value: string): void {
    this.branchId.set(value);
    this.clearError('branch_id');
  }

  onParentChange(option: EntityPickerOption | null): void {
    this.parentAccount.set(option);
    this.clearError('parent_account_id');
  }

  onReferrerTypeChange(value: string): void {
    this.referrer.update((current) => changeReferrerType(current, value));
    this.referrerAccount.set(null);
    this.clearError('referrer_type');
    this.clearError('referrer_employee_id');
    this.clearError('referrer_account_id');
    this.clearError('referrer_name');
    this.clearError('referrer_phone');
    this.clearError('referrer_note');
  }

  onFormPayload(payload: { custom_fields_data: Record<string, unknown>; form_version: string }): void {
    this.formPayload.set(payload);
  }

  onReferrerEmployeeChange(value: string): void {
    this.referrer.update((current) => ({ ...current, referrerEmployeeId: value }));
    this.clearError('referrer_employee_id');
  }

  onReferrerAccountChange(option: EntityPickerOption | null): void {
    this.referrerAccount.set(option);
    this.referrer.update((current) => ({ ...current, referrerAccountId: option?.id ?? '' }));
    this.clearError('referrer_account_id');
  }

  onReferrerNameChange(value: string): void {
    this.referrer.update((current) => ({ ...current, referrerName: value }));
    this.clearError('referrer_name');
  }

  onReferrerPhoneChange(value: string): void {
    this.referrer.update((current) => ({ ...current, referrerPhone: value }));
    this.clearError('referrer_phone');
  }

  onReferrerNoteChange(value: string): void {
    this.referrer.update((current) => ({ ...current, referrerNote: value }));
    this.clearError('referrer_note');
  }

  save(): void {
    if (this.busy() || !this.canSubmit()) {
      return;
    }
    const errors: Record<string, string> = {};
    const name = this.name().trim();
    const phone = this.phone().trim();
    const email = this.email().trim();
    const taxCode = this.taxCode().trim();
    const tier = this.tier().trim();
    const paymentTerm = this.paymentTerm().trim();
    if (!name) {
      errors['name'] = this.i18n.t('crm.customer.drawer.error.name_required');
    } else if (name.length > 255) {
      errors['name'] = this.i18n.t('crm.customer.drawer.error.name_too_long');
    }
    if (phone.length > 32) {
      errors['phone'] = this.i18n.t('crm.customer.drawer.error.phone_invalid');
    }
    if (email && !/^[^\s@]+@[^\s@]+\.[^\s@]+$/.test(email)) {
      errors['email'] = this.i18n.t('crm.customer.drawer.error.email_invalid');
    }
    if (taxCode.length > 64) {
      errors['tax_code'] = this.i18n.t('crm.customer.drawer.error.tax_code_invalid');
    }
    if (tier.length > 32) {
      errors['tier'] = this.i18n.t('crm.customer.drawer.error.tier_invalid');
    }
    if (paymentTerm.length > 32) {
      errors['payment_term_code'] = this.i18n.t('crm.customer.drawer.error.payment_term_invalid');
    }
    let creditValue: number | null = null;
    if (!this.creditUnlimited() && this.creditLimit().trim()) {
      creditValue = parseCrmNumberInput(this.creditLimit());
      if (this.canManageCredit() && (creditValue === null || creditValue < 0)) {
        errors['credit_limit'] = this.i18n.t('crm.customer.drawer.error.credit_limit_invalid');
      }
    }
    if (this.status() === AccountStatus.BLACKLISTED && this.blacklistReason().trim().length > 500) {
      errors['blacklist_reason'] = this.i18n.t('crm.customer.drawer.error.blacklist_reason_too_long');
    }
    const referralResult = validateCrmReferral(this.referrer(), {
      selfAccountId: this.accountId() || null,
      translate: (key) => this.i18n.t(key),
    });
    Object.assign(errors, referralResult.errors);
    this.fieldErrors.set(errors);
    if (Object.keys(errors).length) {
      focusFirstCrmError(errors, [
        ['name', 'crm-customer-drawer-field-name'],
        ['phone', 'crm-customer-drawer-field-phone'],
        ['email', 'crm-customer-drawer-field-email'],
        ['tax_code', 'crm-customer-drawer-field-tax-code'],
        ['tier', 'crm-customer-drawer-field-tier'],
        ['payment_term_code', 'crm-customer-drawer-field-payment-term'],
        ['credit_limit', 'crm-customer-drawer-field-credit-limit'],
        ['blacklist_reason', 'crm-customer-drawer-field-blacklist-reason'],
        ['parent_account_id', 'crm-customer-drawer-field-parent'],
        ['owner_employee_id', 'crm-customer-drawer-field-owner'],
        ['branch_id', 'crm-customer-drawer-field-branch'],
        ['referrer_type', 'crm-customer-drawer-field-referrer-type'],
        ['referrer_employee_id', 'crm-customer-drawer-field-referrer-employee'],
        ['referrer_account_id', 'crm-customer-drawer-field-referrer-account'],
        ['referrer_name', 'crm-customer-drawer-field-referrer-name'],
        ['referrer_phone', 'crm-customer-drawer-field-referrer-phone'],
        ['referrer_note', 'crm-customer-drawer-field-referrer-note'],
      ]);
      return;
    }
    const payload: Record<string, unknown> = {
      name,
      customer_type: this.customerType(),
      status: this.status(),
      tax_code: nullIfEmpty(taxCode),
      phone: nullIfEmpty(phone),
      email: nullIfEmpty(email),
      tier: nullIfEmpty(tier),
      payment_term_code: nullIfEmpty(paymentTerm),
      parent_account_id: this.parentAccount()?.id ?? null,
      owner_employee_id: nullIfEmpty(this.ownerId()),
      branch_id: nullIfEmpty(this.branchId()),
      custom_fields_data: this.formPayload().custom_fields_data,
      form_version: nullIfEmpty(this.formPayload().form_version),
      ...(this.status() === AccountStatus.BLACKLISTED
        ? { blacklist_reason: nullIfEmpty(this.blacklistReason()) }
        : {}),
      ...referralResult.payload,
    };
    if (this.isEdit() || this.canManageCredit()) {
      payload['credit_limit_unlimited'] = this.creditUnlimited();
      payload['credit_limit'] = this.creditUnlimited() ? null : creditValue;
    }
    this.busy.set(true);
    this.errorText.set('');
    if (this.isEdit()) {
      this.api.updateAccount(this.accountId(), payload).subscribe({
        next: () => {
          this.busy.set(false);
          this.saved.emit({
            messageKey: 'crm.success.customer_updated',
            created: false,
            id: this.accountId(),
          });
        },
        error: (error: ApiErrorResponse) => this.applyApiError(error),
      });
      return;
    }
    payload['idempotency_key'] = crmIdempotencyKey('crm-account-create');
    this.api.createAccount(payload).subscribe({
      next: (response) => {
        this.busy.set(false);
        this.saved.emit({
          messageKey: 'crm.success.customer_created',
          created: true,
          createDrawer: 'account',
          id: response?.data?.id,
        });
      },
      error: (error: ApiErrorResponse) => this.applyApiError(error),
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
        ['name', 'crm-customer-drawer-field-name'],
        ['phone', 'crm-customer-drawer-field-phone'],
        ['email', 'crm-customer-drawer-field-email'],
        ['tax_code', 'crm-customer-drawer-field-tax-code'],
        ['tier', 'crm-customer-drawer-field-tier'],
        ['payment_term_code', 'crm-customer-drawer-field-payment-term'],
        ['credit_limit', 'crm-customer-drawer-field-credit-limit'],
        ['blacklist_reason', 'crm-customer-drawer-field-blacklist-reason'],
        ['parent_account_id', 'crm-customer-drawer-field-parent'],
        ['owner_employee_id', 'crm-customer-drawer-field-owner'],
        ['branch_id', 'crm-customer-drawer-field-branch'],
        ['referrer_type', 'crm-customer-drawer-field-referrer-type'],
        ['referrer_employee_id', 'crm-customer-drawer-field-referrer-employee'],
        ['referrer_account_id', 'crm-customer-drawer-field-referrer-account'],
        ['referrer_name', 'crm-customer-drawer-field-referrer-name'],
        ['referrer_phone', 'crm-customer-drawer-field-referrer-phone'],
        ['referrer_note', 'crm-customer-drawer-field-referrer-note'],
      ]);
      return;
    }
    this.errorText.set(mapped.message);
  }
}
