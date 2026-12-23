import {
  ChangeDetectionStrategy,
  Component,
  OnInit,
  computed,
  effect,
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
  DateFieldComponent,
  DrawerComponent,
  EntityPickerComponent,
  EntityPickerOption,
  FormActionsComponent,
  FormGridComponent,
  FormSectionComponent,
  I18nService,
  SelectOption,
  SharpButtonComponent,
  SharpInputComponent,
  SharpSelectComponent,
  SharpToggleComponent,
  SkeletonComponent,
  TranslatePipe,
} from '@shared';
import { ContactRole, LeadStatus } from '@shared/enums/crm.enum';
import { CrmApiService } from '../core/crm-api.service';
import { CrmDrawerSaved } from '../core/crm-drawer.model';
import { CrmErrorMapper } from '../core/crm-error.mapper';
import { CrmAccount, CrmLead, CrmOptionItem, CrmPipeline } from '../core/crm.model';
import { CrmPermissionService } from '../core/crm-permission.service';
import { formatCrmNumber } from '../core/crm-display.util';
import {
  crmIdempotencyKey,
  focusFirstCrmError,
  nullIfEmpty,
  parseCrmNumberInput,
} from '../core/crm-ui.util';

const CONTACT_ROLES = Object.values(ContactRole) as string[];

/**
 * Lead conversion drawer (DES-API §5.2 POST /leads/{id}/convert):
 * CREATE_ACCOUNT or MERGE_ACCOUNT, optional opportunity and contact in one
 * transaction. All validation messages stay in the field error rows.
 */
@Component({
  selector: 'app-crm-lead-convert-drawer',
  standalone: true,
  imports: [
    CommonModule,
    DrawerComponent,
    FormGridComponent,
    FormSectionComponent,
    FormActionsComponent,
    SharpInputComponent,
    SharpSelectComponent,
    SharpToggleComponent,
    SharpButtonComponent,
    DateFieldComponent,
    EntityPickerComponent,
    SkeletonComponent,
    TranslatePipe,
  ],
  changeDetection: ChangeDetectionStrategy.OnPush,
  templateUrl: './crm-lead-convert-drawer.component.html',
})
export class CrmLeadConvertDrawerComponent implements OnInit {
  private api = inject(CrmApiService);
  private i18n = inject(I18nService);
  private errors = inject(CrmErrorMapper);
  private permissions = inject(CrmPermissionService);

  leadId = input.required<string>();
  employees = input<CrmOptionItem[]>([]);
  pipelines = input<CrmPipeline[]>([]);
  defaultPipelineId = input<string>('');
  canConvert = input<boolean>(true);

  closed = output<void>();
  saved = output<CrmDrawerSaved>();

  readonly loading = signal(false);
  readonly busy = signal(false);
  readonly loadErrorText = signal('');
  readonly errorText = signal('');
  readonly fieldErrors = signal<Record<string, string>>({});
  readonly lead = signal<CrmLead | null>(null);

  readonly mode = signal('CREATE_ACCOUNT');
  readonly account = signal<EntityPickerOption | null>(null);
  readonly createOpportunity = signal(true);
  readonly opportunityName = signal('');
  readonly expectedAmount = signal('');
  readonly probability = signal('');
  readonly expectedCloseDate = signal('');
  readonly pipelineId = signal('');
  readonly stageId = signal('');
  readonly opportunityOwnerId = signal('');
  readonly contactName = signal('');
  readonly contactTitle = signal('');
  readonly contactPhone = signal('');
  readonly contactEmail = signal('');
  readonly contactRole = signal('');

  private defaultsApplied = false;

  readonly isConverted = computed(() => (this.lead()?.status ?? '').toUpperCase() === LeadStatus.CONVERTED);
  readonly disabled = computed(() => this.busy() || this.isConverted() || !this.canConvert());
  readonly canSubmit = computed(() => this.canConvert() && !this.isConverted() && !this.loading());

  readonly modeOptions = computed<SelectOption[]>(() => [
    { value: 'CREATE_ACCOUNT', labelKey: 'crm.lead.convert.mode.create_account' },
    { value: 'MERGE_ACCOUNT', labelKey: 'crm.lead.convert.mode.merge_account' },
  ]);

  readonly contactRoleOptions = computed<SelectOption[]>(() => [
    { value: '', labelKey: 'crm.lead.convert.field.contact_role_placeholder' },
    ...CONTACT_ROLES.map((role) => ({
      value: role,
      labelKey: `enum.crm.contact_role.${role.toLowerCase()}`,
    })),
  ]);

  readonly pipelineOptions = computed<SelectOption[]>(() => [
    { value: '', labelKey: 'crm.lead.convert.field.pipeline_placeholder' },
    ...this.pipelines().map((pipeline) => ({
      value: pipeline.id,
      label: pipeline.code && pipeline.name ? `${pipeline.code} - ${pipeline.name}` : pipeline.name || pipeline.code || '',
    })),
  ]);

  readonly selectedPipeline = computed(() =>
    this.pipelines().find((pipeline) => pipeline.id === this.pipelineId()) ?? null,
  );

  readonly stageOptions = computed<SelectOption[]>(() => {
    const stages = this.selectedPipeline()?.stages ?? [];
    return [
      { value: '', labelKey: 'crm.lead.convert.field.stage_placeholder' },
      ...stages.map((stage) => ({
        value: stage.id,
        label: stage.stage_name ?? stage.name ?? stage.code ?? '',
      })),
    ];
  });

  readonly ownerOptions = computed<SelectOption[]>(() => [
    { value: '', labelKey: 'crm.lead.convert.field.owner_placeholder' },
    ...this.employees().map((employee) => ({
      value: employee.id,
      label: employee.code && employee.name ? `${employee.name} - ${employee.code}` : employee.name || employee.code,
    })),
  ]);

  readonly accountLoader = (query: string): Observable<EntityPickerOption[]> => {
    if (!this.permissions.has('crm:account:read')) {
      return of([]);
    }
    return this.api
      .listAccounts({ q: query.trim() || undefined, page: 0, size: 20, sort: 'name', direction: 'asc' })
      .pipe(
        map((response) => (response?.data?.items ?? []).map((account: CrmAccount) => ({
          id: account.id,
          code: account.account_code ?? '',
          name: account.name ?? '',
          inactive: (account.status ?? 'ACTIVE').toUpperCase() !== 'ACTIVE',
        }))),
        catchError(() => of([])),
      );
  };

  constructor() {
    effect(() => {
      if (this.defaultsApplied) {
        return;
      }
      const pipelines = this.pipelines();
      if (!pipelines.length) {
        return;
      }
      this.defaultsApplied = true;
      const preferred = pipelines.find((item) => item.id === this.defaultPipelineId())
        ?? pipelines.find((item) => item.is_default)
        ?? pipelines[0];
      this.pipelineId.set(preferred.id);
      const firstStage = (preferred.stages ?? [])[0];
      if (firstStage) {
        this.stageId.set(firstStage.id);
      }
    });
  }

  ngOnInit(): void {
    this.loadLead();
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
        this.lead.set(lead);
        this.opportunityName.set(lead.name ?? lead.company_name ?? '');
        this.contactName.set(lead.name ?? '');
        this.contactPhone.set(lead.phone ?? '');
        this.contactEmail.set(lead.email ?? '');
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

  onModeChange(value: string): void {
    this.mode.set(value);
    if (value === 'CREATE_ACCOUNT') {
      this.account.set(null);
      this.clearError('account_id');
    }
    this.clearError('mode');
  }

  onAccountChange(option: EntityPickerOption | null): void {
    this.account.set(option);
    this.clearError('account_id');
  }

  onPipelineChange(value: string): void {
    this.pipelineId.set(value);
    const first = (this.pipelines().find((item) => item.id === value)?.stages ?? [])[0];
    this.stageId.set(first?.id ?? '');
    this.clearError('pipeline_id');
    this.clearError('stage_id');
  }

  onStageChange(value: string): void {
    this.stageId.set(value);
    this.clearError('stage_id');
  }

  onCreateOpportunityChange(checked: boolean): void {
    this.createOpportunity.set(checked);
  }

  submit(): void {
    if (this.busy() || !this.canSubmit()) {
      return;
    }
    const errors: Record<string, string> = {};
    const mode = this.mode();
    if (mode === 'MERGE_ACCOUNT' && !this.account()) {
      errors['account_id'] = this.i18n.t('crm.lead.convert.error.account_required');
    }
    if (this.createOpportunity()) {
      if (!this.opportunityName().trim()) {
        errors['opportunity.name'] = this.i18n.t('crm.lead.convert.error.opportunity_name_required');
      }
      if (this.expectedAmount().trim() && parseCrmNumberInput(this.expectedAmount()) === null) {
        errors['opportunity.expected_amount'] = this.i18n.t('crm.lead.convert.error.amount_invalid');
      }
      if (this.probability().trim()) {
        const probability = parseCrmNumberInput(this.probability());
        if (probability === null || probability < 0 || probability > 100) {
          errors['opportunity.probability'] = this.i18n.t('crm.lead.convert.error.probability_invalid');
        }
      }
      if (this.pipelines().length) {
        if (!this.pipelineId()) {
          errors['opportunity.pipeline_id'] = this.i18n.t('crm.lead.convert.error.pipeline_required');
        }
        if (!this.stageId()) {
          errors['opportunity.stage_id'] = this.i18n.t('crm.lead.convert.error.stage_required');
        }
      }
    }
    const contactName = this.contactName().trim();
    const contactPhone = this.contactPhone().trim();
    const contactEmail = this.contactEmail().trim();
    if (contactName.length > 255) {
      errors['contact.full_name'] = this.i18n.t('crm.lead.convert.error.contact_name_too_long');
    }
    if (contactPhone.length > 32) {
      errors['contact.phone'] = this.i18n.t('crm.lead.convert.error.phone_invalid');
    }
    if (contactEmail && !/^[^\s@]+@[^\s@]+\.[^\s@]+$/.test(contactEmail)) {
      errors['contact.email'] = this.i18n.t('crm.lead.convert.error.email_invalid');
    }
    this.fieldErrors.set(errors);
    if (Object.keys(errors).length) {
      focusFirstCrmError(errors, [
        ['account_id', 'crm-lead-convert-drawer-field-account'],
        ['opportunity.name', 'crm-lead-convert-drawer-field-opportunity-name'],
        ['opportunity.expected_amount', 'crm-lead-convert-drawer-field-opportunity-amount'],
        ['opportunity.probability', 'crm-lead-convert-drawer-field-opportunity-probability'],
        ['opportunity.pipeline_id', 'crm-lead-convert-drawer-field-pipeline'],
        ['opportunity.stage_id', 'crm-lead-convert-drawer-field-stage'],
        ['contact.full_name', 'crm-lead-convert-drawer-field-contact-name'],
        ['contact.phone', 'crm-lead-convert-drawer-field-contact-phone'],
        ['contact.email', 'crm-lead-convert-drawer-field-contact-email'],
      ]);
      return;
    }

    const contact = contactName || contactPhone || contactEmail || this.contactTitle().trim() || this.contactRole()
      ? {
          full_name: contactName || null,
          title: nullIfEmpty(this.contactTitle()),
          email: nullIfEmpty(contactEmail),
          phone: nullIfEmpty(contactPhone),
          role: nullIfEmpty(this.contactRole()),
          is_primary: true,
        }
      : null;

    const opportunity = this.createOpportunity()
      ? {
          name: this.opportunityName().trim(),
          pipeline_id: nullIfEmpty(this.pipelineId()),
          stage_id: nullIfEmpty(this.stageId()),
          expected_amount: parseCrmNumberInput(this.expectedAmount()),
          probability: parseCrmNumberInput(this.probability()),
          expected_close_date: nullIfEmpty(this.expectedCloseDate()),
          owner_employee_id: nullIfEmpty(this.opportunityOwnerId()),
        }
      : null;

    const payload: Record<string, unknown> = {
      mode,
      account_id: mode === 'MERGE_ACCOUNT' ? (this.account()?.id ?? null) : null,
      create_opportunity: this.createOpportunity(),
      contact,
      opportunity,
      idempotency_key: crmIdempotencyKey('crm-lead-convert'),
    };
    this.busy.set(true);
    this.errorText.set('');
    this.api.convertLead(this.leadId(), payload).subscribe({
      next: (response) => {
        this.busy.set(false);
        const accountId = response?.data?.account_id;
        this.saved.emit({
          messageKey: 'crm.success.lead_converted',
          created: false,
          id: accountId ?? this.leadId(),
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
        const field = item.field === 'referrer_account_id' ? 'account_id' : item.field;
        fields[field] = item.message;
      }
    }
    this.fieldErrors.set(fields);
    if (Object.keys(fields).length) {
      this.errorText.set('');
      focusFirstCrmError(fields, [
        ['account_id', 'crm-lead-convert-drawer-field-account'],
        ['opportunity.name', 'crm-lead-convert-drawer-field-opportunity-name'],
        ['opportunity.expected_amount', 'crm-lead-convert-drawer-field-opportunity-amount'],
        ['opportunity.probability', 'crm-lead-convert-drawer-field-opportunity-probability'],
        ['opportunity.pipeline_id', 'crm-lead-convert-drawer-field-pipeline'],
        ['opportunity.stage_id', 'crm-lead-convert-drawer-field-stage'],
        ['contact.full_name', 'crm-lead-convert-drawer-field-contact-name'],
        ['contact.phone', 'crm-lead-convert-drawer-field-contact-phone'],
        ['contact.email', 'crm-lead-convert-drawer-field-contact-email'],
      ]);
      return;
    }
    this.errorText.set(mapped.message);
  }

  leadSummary(): string {
    const lead = this.lead();
    if (!lead) {
      return '';
    }
    const parts = [lead.lead_code, lead.name, lead.company_name].filter((part) => Boolean(part && String(part).trim()));
    return parts.join(' - ');
  }

  formattedAmount(): string {
    return formatCrmNumber(this.expectedAmount());
  }
}
