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
import { LeadStatus, ReferrerType } from '@shared/enums/crm.enum';
import { CrmApiService } from '../core/crm-api.service';
import { CrmDrawerSaved } from '../core/crm-drawer.model';
import { CrmErrorMapper } from '../core/crm-error.mapper';
import { CrmAccount, CrmLead, CrmOptionItem } from '../core/crm.model';
import { CrmPermissionService } from '../core/crm-permission.service';
import { crmBadgeVariant, referrerIsInactive } from '../core/crm-display.util';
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
} from '../core/crm-ui.util';
import { CrmReferrerFieldsComponent } from './crm-referrer-fields.component';
import { CrmFormSchemaComponent } from './crm-form-schema.component';

const LEAD_STATUSES = Object.values(LeadStatus) as string[];

/**
 * Lead create/edit drawer (DES-UI-S14-001 §4.4).
 * Referral block is embedded; validation messages appear in ONE place per
 * field with reserved error rows (no layout shift) and focus moves to the
 * first invalid field.
 */
@Component({
  selector: 'app-crm-lead-drawer',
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
    SkeletonComponent,
    BadgeComponent,
    CrmReferrerFieldsComponent,
    CrmFormSchemaComponent,
    TranslatePipe,
  ],
  changeDetection: ChangeDetectionStrategy.OnPush,
  templateUrl: './crm-lead-drawer.component.html',
})
export class CrmLeadDrawerComponent implements OnInit {
  private api = inject(CrmApiService);
  private i18n = inject(I18nService);
  private errors = inject(CrmErrorMapper);
  private permissions = inject(CrmPermissionService);

  /** Empty string = create mode. */
  leadId = input<string>('');
  /** `disqualify` opens the disqualify step for an existing lead. */
  step = input<string>('');
  employees = input<CrmOptionItem[]>([]);
  branches = input<CrmOptionItem[]>([]);
  canManage = input<boolean>(true);
  canConvert = input<boolean>(true);
  canAssign = input<boolean>(true);
  defaultBranchId = input<string>('');

  closed = output<void>();
  saved = output<CrmDrawerSaved>();
  convertRequested = output<string>();
  stepChange = output<string>();

  readonly loading = signal(false);
  readonly busy = signal(false);
  readonly loadErrorText = signal('');
  readonly errorText = signal('');
  readonly fieldErrors = signal<Record<string, string>>({});
  readonly loaded = signal<CrmLead | null>(null);

  readonly name = signal('');
  readonly companyName = signal('');
  readonly phone = signal('');
  readonly email = signal('');
  readonly taxCode = signal('');
  readonly sourceCode = signal('');
  readonly ownerId = signal('');
  readonly branchId = signal('');
  readonly lostReason = signal('');
  readonly disqualifyNote = signal('');
  readonly assignReason = signal('');
  readonly referrer = signal<CrmReferrerFormValue>(emptyReferrerFormValue());
  readonly referrerAccount = signal<EntityPickerOption | null>(null);
  readonly formPayload = signal<{ custom_fields_data: Record<string, unknown>; form_version: string }>({
    custom_fields_data: {},
    form_version: '',
  });

  readonly isEdit = computed(() => this.leadId().trim().length > 0);
  readonly isDisqualify = computed(() => this.step() === 'disqualify' && this.isEdit());
  readonly isAssign = computed(() => this.step() === 'assign' && this.isEdit());
  readonly status = computed(() => (this.loaded()?.status ?? LeadStatus.NEW).toUpperCase());
  readonly isConverted = computed(() => this.status() === LeadStatus.CONVERTED);
  readonly formDisabled = computed(() => this.busy() || this.isConverted() || !this.canManage());
  readonly canSubmit = computed(() => !this.isConverted() && this.canManage() && !this.loading());

  readonly titleKey = computed(() => {
    if (this.isDisqualify()) {
      return 'crm.lead.drawer.title_disqualify';
    }
    if (this.isAssign()) {
      return 'crm.lead.drawer.title_assign';
    }
    return this.isEdit() ? 'crm.lead.drawer.title' : 'crm.lead.drawer.title_create';
  });

  readonly ownerOptions = computed<SelectOption[]>(() => {
    const options: SelectOption[] = [{ value: '', labelKey: 'crm.lead.drawer.field.owner_placeholder' }];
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
    const options: SelectOption[] = [{ value: '', labelKey: 'crm.lead.drawer.field.branch_placeholder' }];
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
      const display = (this.loaded()?.branch_display ?? '').trim()
        || this.i18n.t('crm.common.unavailable_option');
      options.splice(1, 0, { value: current, label: display });
    }
    return options;
  });

  readonly employeeReferrerDisplay = computed(() => {
    const lead = this.loaded();
    if (!lead) {
      return '';
    }
    return (lead.referrer_display ?? lead.referrer_name ?? '').trim();
  });

  readonly employeeReferrerInactive = computed(() => {
    const lead = this.loaded();
    if (!lead) {
      return false;
    }
    if (referrerIsInactive(lead)) {
      return true;
    }
    const id = lead.referrer_employee_id;
    const list = this.employees();
    return Boolean(id) && list.length > 0 && !list.some((item) => item.id === id);
  });

  readonly accountReferrerInactive = computed(() => referrerIsInactive(this.loaded()));

  readonly accountLoader = (query: string): Observable<EntityPickerOption[]> => {
    if (!this.permissions.has('crm:account:read')) {
      return of([]);
    }
    return this.api
      .listAccounts({ q: query.trim() || undefined, page: 0, size: 20, sort: 'name', direction: 'asc' })
      .pipe(
        map((response) => (response?.data?.items ?? []).map((account: CrmAccount) => this.toAccountOption(account))),
        catchError(() => of([])),
      );
  };

  ngOnInit(): void {
    if (this.isEdit()) {
      this.loadLead();
      return;
    }
    const branch = this.defaultBranchId().trim();
    if (branch) {
      this.branchId.set(branch);
    }
  }

  private loadLead(): void {
    this.loading.set(true);
    this.loadErrorText.set('');
    this.api.getLead(this.leadId()).subscribe({
      next: (response) => {
        const lead = response?.data ?? null;
        if (!lead) {
          this.loadErrorText.set(this.i18n.t('crm.error.lead_not_found'));
          this.loading.set(false);
          return;
        }
        this.applyLead(lead);
        this.loading.set(false);
      },
      error: (error: ApiErrorResponse) => {
        this.loadErrorText.set(this.errors.map(error).message);
        this.loading.set(false);
      },
    });
  }

  retryLoad(): void {
    this.loadLead();
  }

  private applyLead(lead: CrmLead): void {
    this.loaded.set(lead);
    this.name.set(lead.name ?? '');
    this.companyName.set(lead.company_name ?? '');
    this.phone.set(lead.phone ?? '');
    this.email.set(lead.email ?? '');
    this.taxCode.set(lead.tax_code ?? '');
    this.sourceCode.set(lead.source_code ?? '');
    this.ownerId.set(lead.owner_employee_id ?? '');
    this.branchId.set(lead.branch_id ?? '');
    const referral = referrerFormFromRecord(lead);
    this.referrer.set(referral);
    if (referral.referrerType === ReferrerType.CUSTOMER && referral.referrerAccountId) {
      const display = (lead.referrer_display ?? lead.referrer_name ?? '').trim()
        || this.i18n.t('crm.referrer.inactive');
      this.referrerAccount.set({
        id: referral.referrerAccountId,
        code: '',
        name: display,
        inactive: referrerIsInactive(lead),
      });
    } else {
      this.referrerAccount.set(null);
    }
  }

  private toAccountOption(account: CrmAccount): EntityPickerOption {
    return {
      id: account.id,
      code: account.account_code ?? '',
      name: account.name ?? '',
      inactive: (account.status ?? 'ACTIVE').toUpperCase() !== 'ACTIVE',
    };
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

  onOwnerChange(value: string): void {
    this.ownerId.set(value);
    this.clearError('owner_employee_id');
  }

  onBranchChange(value: string): void {
    this.branchId.set(value);
    this.clearError('branch_id');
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

  requestConvert(): void {
    if (this.isEdit()) {
      this.convertRequested.emit(this.leadId());
    }
  }

  requestStep(step: 'assign' | 'disqualify'): void {
    if (!this.isEdit() || this.busy()) {
      return;
    }
    this.stepChange.emit(step);
  }

  onFormPayload(payload: { custom_fields_data: Record<string, unknown>; form_version: string }): void {
    this.formPayload.set(payload);
  }

  save(): void {
    if (this.busy() || !this.canSubmit()) {
      return;
    }
    if (this.isDisqualify()) {
      this.submitDisqualify();
      return;
    }
    if (this.isAssign()) {
      this.submitAssign();
      return;
    }
    this.submitLead();
  }

  private submitAssign(): void {
    const errors: Record<string, string> = {};
    if (!this.ownerId().trim()) {
      errors['owner_employee_id'] = this.i18n.t('crm.lead.drawer.error.owner_required');
    }
    if (this.assignReason().trim().length > 255) {
      errors['assign_reason'] = this.i18n.t('crm.lead.drawer.error.note_too_long');
    }
    this.fieldErrors.set(errors);
    if (Object.keys(errors).length) {
      focusFirstCrmError(errors, [
        ['owner_employee_id', 'crm-lead-drawer-field-owner'],
        ['assign_reason', 'crm-lead-drawer-field-assign-reason'],
      ]);
      return;
    }
    this.busy.set(true);
    this.errorText.set('');
    this.api.assignLead(this.leadId(), {
      owner_employee_id: this.ownerId().trim(),
      branch_id: nullIfEmpty(this.branchId()),
      reason: nullIfEmpty(this.assignReason()),
    }).subscribe({
      next: () => {
        this.busy.set(false);
        this.saved.emit({
          messageKey: 'crm.success.lead_assigned',
          created: false,
          id: this.leadId(),
        });
      },
      error: (error: ApiErrorResponse) => this.applyApiError(error),
    });
  }

  private submitDisqualify(): void {
    const errors: Record<string, string> = {};
    const reason = this.lostReason().trim();
    if (!reason) {
      errors['lost_reason_code'] = this.i18n.t('crm.lead.drawer.error.lost_reason_required');
    } else if (reason.length > 64) {
      errors['lost_reason_code'] = this.i18n.t('crm.lead.drawer.error.lost_reason_invalid');
    }
    const note = this.disqualifyNote().trim();
    if (note.length > 500) {
      errors['disqualify_note'] = this.i18n.t('crm.lead.drawer.error.note_too_long');
    }
    this.fieldErrors.set(errors);
    if (Object.keys(errors).length) {
      focusFirstCrmError(errors, [
        ['lost_reason_code', 'crm-lead-drawer-field-lost-reason'],
        ['disqualify_note', 'crm-lead-drawer-field-disqualify-note'],
      ]);
      return;
    }
    this.busy.set(true);
    this.errorText.set('');
    this.api.disqualifyLead(this.leadId(), { lost_reason_code: reason, note: nullIfEmpty(note) }).subscribe({
      next: () => {
        this.busy.set(false);
        this.saved.emit({
          messageKey: 'crm.success.lead_disqualified',
          created: false,
          id: this.leadId(),
        });
      },
      error: (error: ApiErrorResponse) => this.applyApiError(error),
    });
  }

  private submitLead(): void {
    const errors: Record<string, string> = {};
    const name = this.name().trim();
    const phone = this.phone().trim();
    const email = this.email().trim();
    const taxCode = this.taxCode().trim();
    const sourceCode = this.sourceCode().trim();
    if (!name) {
      errors['name'] = this.i18n.t('crm.lead.drawer.error.name_required');
    } else if (name.length > 255) {
      errors['name'] = this.i18n.t('crm.lead.drawer.error.name_too_long');
    }
    if (phone && phone.length > 32) {
      errors['phone'] = this.i18n.t('crm.lead.drawer.error.phone_invalid');
    }
    if (email && !/^[^\s@]+@[^\s@]+\.[^\s@]+$/.test(email)) {
      errors['email'] = this.i18n.t('crm.lead.drawer.error.email_invalid');
    }
    if (taxCode.length > 64) {
      errors['tax_code'] = this.i18n.t('crm.lead.drawer.error.tax_code_invalid');
    }
    if (sourceCode.length > 64) {
      errors['source_code'] = this.i18n.t('crm.lead.drawer.error.source_invalid');
    }
    const referralResult = validateCrmReferral(this.referrer(), {
      selfAccountId: null,
      translate: (key) => this.i18n.t(key),
    });
    Object.assign(errors, referralResult.errors);
    this.fieldErrors.set(errors);
    if (Object.keys(errors).length) {
      focusFirstCrmError(errors, [
        ['name', 'crm-lead-drawer-field-name'],
        ['phone', 'crm-lead-drawer-field-phone'],
        ['email', 'crm-lead-drawer-field-email'],
        ['tax_code', 'crm-lead-drawer-field-tax-code'],
        ['source_code', 'crm-lead-drawer-field-source'],
        ['owner_employee_id', 'crm-lead-drawer-field-owner'],
        ['branch_id', 'crm-lead-drawer-field-branch'],
        ['referrer_type', 'crm-lead-drawer-field-referrer-type'],
        ['referrer_employee_id', 'crm-lead-drawer-field-referrer-employee'],
        ['referrer_account_id', 'crm-lead-drawer-field-referrer-account'],
        ['referrer_name', 'crm-lead-drawer-field-referrer-name'],
        ['referrer_phone', 'crm-lead-drawer-field-referrer-phone'],
        ['referrer_note', 'crm-lead-drawer-field-referrer-note'],
      ]);
      return;
    }
    const payload: Record<string, unknown> = {
      name,
      company_name: nullIfEmpty(this.companyName()),
      tax_code: nullIfEmpty(taxCode),
      phone: nullIfEmpty(phone),
      email: nullIfEmpty(email),
      source_code: nullIfEmpty(sourceCode),
      owner_employee_id: nullIfEmpty(this.ownerId()),
      branch_id: nullIfEmpty(this.branchId()),
      custom_fields_data: this.formPayload().custom_fields_data,
      form_version: nullIfEmpty(this.formPayload().form_version),
      ...referralResult.payload,
    };
    this.busy.set(true);
    this.errorText.set('');
    if (this.isEdit()) {
      this.api.updateLead(this.leadId(), payload).subscribe({
        next: () => {
          this.busy.set(false);
          this.saved.emit({
            messageKey: 'crm.success.lead_updated',
            created: false,
            id: this.leadId(),
          });
        },
        error: (error: ApiErrorResponse) => this.applyApiError(error),
      });
      return;
    }
    payload['status'] = LeadStatus.NEW;
    payload['idempotency_key'] = crmIdempotencyKey('crm-lead-create');
    this.api.createLead(payload).subscribe({
      next: (response) => {
        this.busy.set(false);
        this.saved.emit({
          messageKey: 'crm.success.lead_created',
          created: true,
          createDrawer: 'lead',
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
        ['name', 'crm-lead-drawer-field-name'],
        ['phone', 'crm-lead-drawer-field-phone'],
        ['email', 'crm-lead-drawer-field-email'],
        ['tax_code', 'crm-lead-drawer-field-tax-code'],
        ['source_code', 'crm-lead-drawer-field-source'],
        ['owner_employee_id', 'crm-lead-drawer-field-owner'],
        ['branch_id', 'crm-lead-drawer-field-branch'],
        ['lost_reason_code', 'crm-lead-drawer-field-lost-reason'],
        ['disqualify_note', 'crm-lead-drawer-field-disqualify-note'],
        ['assign_reason', 'crm-lead-drawer-field-assign-reason'],
        ['referrer_type', 'crm-lead-drawer-field-referrer-type'],
        ['referrer_employee_id', 'crm-lead-drawer-field-referrer-employee'],
        ['referrer_account_id', 'crm-lead-drawer-field-referrer-account'],
        ['referrer_name', 'crm-lead-drawer-field-referrer-name'],
        ['referrer_phone', 'crm-lead-drawer-field-referrer-phone'],
        ['referrer_note', 'crm-lead-drawer-field-referrer-note'],
      ]);
      return;
    }
    this.errorText.set(mapped.message);
  }

  statusLabelKey(): string {
    const status = this.status();
    return LEAD_STATUSES.includes(status) ? `enum.crm.lead_status.${status.toLowerCase()}` : '';
  }

  isStatusKnown(): boolean {
    return LEAD_STATUSES.includes(this.status());
  }

  statusVariant(): 'success' | 'warning' | 'danger' | 'info' | 'default' {
    return crmBadgeVariant(this.status());
  }
}
