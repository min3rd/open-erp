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
  BadgeComponent,
  DateFieldComponent,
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
import { OpportunityStatus, PipelineStageType } from '@shared/enums/crm.enum';
import { CrmApiService } from '../core/crm-api.service';
import { CrmDrawerSaved } from '../core/crm-drawer.model';
import { CrmErrorMapper } from '../core/crm-error.mapper';
import { CrmAccount, CrmOpportunity, CrmOptionItem, CrmPipeline } from '../core/crm.model';
import { CrmPermissionService } from '../core/crm-permission.service';
import { crmEnumLabel } from '../core/crm-display.util';
import {
  crmIdempotencyKey,
  focusFirstCrmError,
  nullIfEmpty,
  parseCrmNumberInput,
} from '../core/crm-ui.util';
import { CrmFormSchemaComponent } from './crm-form-schema.component';

const OPPORTUNITY_STATUSES = Object.values(OpportunityStatus) as string[];

/**
 * Opportunity create/edit/close drawer (DES-UI-S14-001 §4.4).
 * Stage changes go through `/opportunities/{id}/stage` so backend guardrails
 * (including lost reason) stay authoritative; guardrail errors are shown in
 * the single form error area or under the lost reason field.
 */
@Component({
  selector: 'app-crm-opportunity-drawer',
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
    DateFieldComponent,
    EntityPickerComponent,
    BadgeComponent,
    SkeletonComponent,
    CrmFormSchemaComponent,
    TranslatePipe,
  ],
  changeDetection: ChangeDetectionStrategy.OnPush,
  templateUrl: './crm-opportunity-drawer.component.html',
})
export class CrmOpportunityDrawerComponent implements OnInit {
  private api = inject(CrmApiService);
  private i18n = inject(I18nService);
  private errors = inject(CrmErrorMapper);
  private permissions = inject(CrmPermissionService);

  /** Empty string = create mode. */
  opportunityId = input<string>('');
  /** `close-lost` or `move` (from Kanban guardrail). */
  step = input<string>('');
  /** Destination stage for the Kanban guardrail retry. */
  targetStageId = input<string>('');
  employees = input<CrmOptionItem[]>([]);
  branches = input<CrmOptionItem[]>([]);
  pipelines = input<CrmPipeline[]>([]);
  canManage = input<boolean>(true);
  canMoveStage = input<boolean>(true);
  defaultBranchId = input<string>('');
  defaultPipelineId = input<string>('');
  /** Prefill account when created from a customer quick action. */
  initialAccountId = input<string>('');

  closed = output<void>();
  saved = output<CrmDrawerSaved>();
  stepChange = output<string>();

  readonly loading = signal(false);
  readonly busy = signal(false);
  readonly loadErrorText = signal('');
  readonly errorText = signal('');
  readonly fieldErrors = signal<Record<string, string>>({});
  readonly loaded = signal<CrmOpportunity | null>(null);
  readonly formPayload = signal<{ custom_fields_data: Record<string, unknown>; form_version: string }>({
    custom_fields_data: {},
    form_version: '',
  });

  readonly name = signal('');
  readonly account = signal<EntityPickerOption | null>(null);
  readonly expectedAmount = signal('');
  readonly probability = signal('');
  readonly expectedCloseDate = signal('');
  readonly pipelineId = signal('');
  readonly stageId = signal('');
  readonly lostReason = signal('');
  readonly lostNote = signal('');
  readonly ownerId = signal('');
  readonly branchId = signal('');

  private defaultsApplied = false;
  private forcedMove = false;

  readonly isEdit = computed(() => this.opportunityId().trim().length > 0);
  readonly status = computed(() => (this.loaded()?.status ?? OpportunityStatus.OPEN).toUpperCase());
  readonly isClosed = computed(() => this.status() !== OpportunityStatus.OPEN);
  readonly isCloseLost = computed(() => this.step() === 'close-lost');
  readonly formDisabled = computed(() => this.busy() || !this.canManage() || this.isClosed());
  readonly canSubmit = computed(() => this.canManage() && !this.isClosed() && !this.loading());

  readonly titleKey = computed(() => {
    if (this.isCloseLost()) {
      return 'crm.opportunity.drawer.title_close_lost';
    }
    return this.isEdit() ? 'crm.opportunity.drawer.title' : 'crm.opportunity.drawer.title_create';
  });

  readonly pipelineOptions = computed<SelectOption[]>(() => [
    { value: '', labelKey: 'crm.opportunity.drawer.field.pipeline_placeholder' },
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
      { value: '', labelKey: 'crm.opportunity.drawer.field.stage_placeholder' },
      ...stages.map((stage) => ({
        value: stage.id,
        label: stage.stage_name ?? stage.name ?? stage.code ?? '',
      })),
    ];
  });

  readonly selectedStage = computed(() =>
    (this.selectedPipeline()?.stages ?? []).find((stage) => stage.id === this.stageId()) ?? null,
  );

  readonly selectedStageIsLost = computed(
    () => (this.selectedStage()?.stage_type ?? '').toUpperCase() === PipelineStageType.LOST,
  );

  readonly lostReasonRequired = computed(() => this.isCloseLost() || this.selectedStageIsLost());

  readonly ownerOptions = computed<SelectOption[]>(() => {
    const options: SelectOption[] = [{ value: '', labelKey: 'crm.opportunity.drawer.field.owner_placeholder' }];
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
    const options: SelectOption[] = [{ value: '', labelKey: 'crm.opportunity.drawer.field.branch_placeholder' }];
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

  constructor() {
    effect(() => {
      if (this.defaultsApplied || this.isEdit()) {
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
      const first = (preferred.stages ?? [])[0];
      if (first) {
        this.stageId.set(first.id);
      }
    });
  }

  ngOnInit(): void {
    if (this.isEdit()) {
      this.loadOpportunity();
      return;
    }
    const branch = this.defaultBranchId().trim();
    if (branch) {
      this.branchId.set(branch);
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
        if (!account) {
          return;
        }
        this.account.set({
          id: account.id,
          code: account.account_code ?? '',
          name: account.name ?? '',
          inactive: (account.status ?? 'ACTIVE').toUpperCase() !== 'ACTIVE',
        });
      },
      error: () => {
        /* account stays empty; user can pick manually */
      },
    });
  }

  private loadOpportunity(): void {
    this.loading.set(true);
    this.loadErrorText.set('');
    this.api.getOpportunity(this.opportunityId()).subscribe({
      next: (response) => {
        const opportunity = response?.data ?? null;
        if (!opportunity) {
          this.loadErrorText.set(this.i18n.t('crm.error.opportunity_not_found'));
          this.loading.set(false);
          return;
        }
        this.applyOpportunity(opportunity);
        this.loading.set(false);
      },
      error: (error: ApiErrorResponse) => {
        this.loadErrorText.set(this.errors.map(error).message);
        this.loading.set(false);
      },
    });
  }

  retryLoad(): void {
    this.loadOpportunity();
  }

  private applyOpportunity(opportunity: CrmOpportunity): void {
    this.loaded.set(opportunity);
    this.name.set(opportunity.name ?? '');
    this.expectedAmount.set(
      opportunity.expected_amount === null || opportunity.expected_amount === undefined
        ? ''
        : String(opportunity.expected_amount),
    );
    this.probability.set(
      opportunity.probability === null || opportunity.probability === undefined
        ? ''
        : String(opportunity.probability),
    );
    this.expectedCloseDate.set(opportunity.expected_close_date ?? '');
    this.ownerId.set(opportunity.owner_employee_id ?? '');
    this.branchId.set(opportunity.branch_id ?? '');
    this.lostReason.set(opportunity.lost_reason_code ?? '');
    this.stageId.set(opportunity.stage_id ?? '');
    if (opportunity.account_id) {
      this.account.set({
        id: opportunity.account_id,
        code: '',
        name: (opportunity.account_display ?? '').trim() || this.i18n.t('crm.common.unavailable_option'),
      });
    } else {
      this.account.set(null);
    }
    const targetStage = this.targetStageId().trim();
    if (targetStage && (this.step() === 'move' || this.step() === 'close-lost')) {
      this.stageId.set(targetStage);
      const pipeline = this.pipelines().find((item) => (item.stages ?? []).some((stage) => stage.id === targetStage));
      if (pipeline) {
        this.pipelineId.set(pipeline.id);
      }
      this.forcedMove = true;
    } else {
      const pipeline = this.pipelines().find((item) => item.id === opportunity.pipeline_id)
        ?? this.pipelines().find((item) => (item.stages ?? []).some((stage) => stage.id === opportunity.stage_id))
        ?? null;
      if (pipeline) {
        this.pipelineId.set(pipeline.id);
      } else if (opportunity.pipeline_id) {
        this.pipelineId.set(opportunity.pipeline_id);
      }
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
    this.clearError('lost_reason_code');
  }

  onOwnerChange(value: string): void {
    this.ownerId.set(value);
    this.clearError('owner_employee_id');
  }

  onBranchChange(value: string): void {
    this.branchId.set(value);
    this.clearError('branch_id');
  }

  requestCloseLost(): void {
    if (!this.isEdit() || this.isClosed()) {
      return;
    }
    this.stepChange.emit('close-lost');
  }

  closeWon(): void {
    if (this.busy() || !this.canSubmit()) {
      return;
    }
    this.busy.set(true);
    this.errorText.set('');
    this.api.closeOpportunity(this.opportunityId(), { outcome: 'WON', note: null }).subscribe({
      next: () => {
        this.busy.set(false);
        this.saved.emit({
          messageKey: 'crm.success.opportunity_closed_won',
          created: false,
          id: this.opportunityId(),
        });
      },
      error: (error: ApiErrorResponse) => this.applyApiError(error),
    });
  }

  save(): void {
    if (this.busy() || !this.canSubmit()) {
      return;
    }
    if (this.isCloseLost()) {
      this.submitCloseLost();
      return;
    }
    this.submitOpportunity();
  }

  onFormPayload(payload: { custom_fields_data: Record<string, unknown>; form_version: string }): void {
    this.formPayload.set(payload);
  }

  private submitCloseLost(): void {
    const errors: Record<string, string> = {};
    const reason = this.lostReason().trim();
    if (!reason) {
      errors['lost_reason_code'] = this.i18n.t('crm.error.lost_reason_required');
    } else if (reason.length > 64) {
      errors['lost_reason_code'] = this.i18n.t('crm.opportunity.drawer.error.lost_reason_invalid');
    }
    if (this.lostNote().trim().length > 500) {
      errors['note'] = this.i18n.t('crm.opportunity.drawer.error.note_too_long');
    }
    this.fieldErrors.set(errors);
    if (Object.keys(errors).length) {
      focusFirstCrmError(errors, [
        ['lost_reason_code', 'crm-opportunity-drawer-field-lost-reason'],
        ['note', 'crm-opportunity-drawer-field-lost-note'],
      ]);
      return;
    }
    this.busy.set(true);
    this.errorText.set('');
    this.api.closeOpportunity(this.opportunityId(), {
      outcome: 'LOST',
      lost_reason_code: reason,
      note: nullIfEmpty(this.lostNote()),
    }).subscribe({
      next: () => {
        this.busy.set(false);
        this.saved.emit({
          messageKey: 'crm.success.opportunity_closed_lost',
          created: false,
          id: this.opportunityId(),
        });
      },
      error: (error: ApiErrorResponse) => this.applyApiError(error),
    });
  }

  private submitOpportunity(): void {
    const errors: Record<string, string> = {};
    const name = this.name().trim();
    const amount = this.expectedAmount().trim();
    const probability = this.probability().trim();
    if (!name) {
      errors['name'] = this.i18n.t('crm.opportunity.drawer.error.name_required');
    } else if (name.length > 255) {
      errors['name'] = this.i18n.t('crm.opportunity.drawer.error.name_too_long');
    }
    let amountValue: number | null = null;
    if (amount) {
      amountValue = parseCrmNumberInput(amount);
      if (amountValue === null || amountValue < 0) {
        errors['expected_amount'] = this.i18n.t('crm.opportunity.drawer.error.amount_invalid');
      }
    }
    let probabilityValue: number | null = null;
    if (probability) {
      probabilityValue = parseCrmNumberInput(probability);
      if (probabilityValue === null || probabilityValue < 0 || probabilityValue > 100) {
        errors['probability'] = this.i18n.t('crm.opportunity.drawer.error.probability_invalid');
      }
    }
    const lostReasonRequired = this.lostReasonRequired();
    if (lostReasonRequired && !this.lostReason().trim()) {
      errors['lost_reason_code'] = this.i18n.t('crm.error.lost_reason_required');
    }
    if (!this.isEdit() && !this.account()) {
      errors['account_id'] = this.i18n.t('crm.opportunity.drawer.error.account_required');
    }
    if (!this.isEdit() && this.pipelines().length) {
      if (!this.pipelineId()) {
        errors['pipeline_id'] = this.i18n.t('crm.opportunity.drawer.error.pipeline_required');
      }
      if (!this.stageId()) {
        errors['stage_id'] = this.i18n.t('crm.opportunity.drawer.error.stage_required');
      }
    }
    this.fieldErrors.set(errors);
    if (Object.keys(errors).length) {
      focusFirstCrmError(errors, [
        ['account_id', 'crm-opportunity-drawer-field-account'],
        ['name', 'crm-opportunity-drawer-field-name'],
        ['expected_amount', 'crm-opportunity-drawer-field-amount'],
        ['probability', 'crm-opportunity-drawer-field-probability'],
        ['pipeline_id', 'crm-opportunity-drawer-field-pipeline'],
        ['stage_id', 'crm-opportunity-drawer-field-stage'],
        ['lost_reason_code', 'crm-opportunity-drawer-field-lost-reason'],
      ]);
      return;
    }
    this.busy.set(true);
    this.errorText.set('');
    if (!this.isEdit()) {
      const payload: Record<string, unknown> = {
        account_id: this.account()?.id ?? null,
        pipeline_id: nullIfEmpty(this.pipelineId()),
        stage_id: nullIfEmpty(this.stageId()),
        name,
        expected_amount: amountValue,
        probability: probabilityValue,
        expected_close_date: nullIfEmpty(this.expectedCloseDate()),
        owner_employee_id: nullIfEmpty(this.ownerId()),
        branch_id: nullIfEmpty(this.branchId()),
        custom_fields_data: this.formPayload().custom_fields_data,
        form_version: nullIfEmpty(this.formPayload().form_version),
      };
      this.api.createOpportunity(payload).subscribe({
        next: (response) => {
          this.busy.set(false);
          this.saved.emit({
            messageKey: 'crm.success.opportunity_created',
            created: true,
            createDrawer: 'opportunity',
            id: response?.data?.id,
          });
        },
        error: (error: ApiErrorResponse) => this.applyApiError(error),
      });
      return;
    }

    const loaded = this.loaded();
    const stageChanged = this.stageId() !== (loaded?.stage_id ?? '') || this.forcedMove;
    const updatePayload: Record<string, unknown> = {
      name,
      expected_amount: amountValue,
      probability: probabilityValue,
      expected_close_date: nullIfEmpty(this.expectedCloseDate()),
      owner_employee_id: nullIfEmpty(this.ownerId()),
      branch_id: nullIfEmpty(this.branchId()),
      custom_fields_data: this.formPayload().custom_fields_data,
      form_version: nullIfEmpty(this.formPayload().form_version),
    };
    const finishUpdate = (): void => {
      this.api.updateOpportunity(this.opportunityId(), updatePayload).subscribe({
        next: () => {
          this.busy.set(false);
          this.saved.emit({
            messageKey: stageChanged ? 'crm.success.opportunity_stage_moved' : 'crm.success.opportunity_updated',
            created: false,
            id: this.opportunityId(),
          });
        },
        error: (error: ApiErrorResponse) => this.applyApiError(error),
      });
    };
    if (stageChanged) {
      const movePayload: Record<string, unknown> = {
        stage_id: this.stageId() || null,
        lost_reason_code: nullIfEmpty(this.lostReason()),
        note: nullIfEmpty(this.lostNote()),
        idempotency_key: crmIdempotencyKey('crm-opportunity-move'),
      };
      this.api.moveOpportunityStage(this.opportunityId(), movePayload).subscribe({
        next: () => finishUpdate(),
        error: (error: ApiErrorResponse) => this.applyApiError(error),
      });
      return;
    }
    finishUpdate();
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
    if (
      (mapped.code === 'CRM_LOST_REASON_REQUIRED' || mapped.code === 'CRM_STAGE_GUARDRAIL_VIOLATION')
      && !fields['lost_reason_code']
    ) {
      fields['lost_reason_code'] = mapped.message;
    }
    this.fieldErrors.set(fields);
    if (Object.keys(fields).length) {
      this.errorText.set('');
      focusFirstCrmError(fields, [
        ['account_id', 'crm-opportunity-drawer-field-account'],
        ['name', 'crm-opportunity-drawer-field-name'],
        ['expected_amount', 'crm-opportunity-drawer-field-amount'],
        ['probability', 'crm-opportunity-drawer-field-probability'],
        ['stage_id', 'crm-opportunity-drawer-field-stage'],
        ['lost_reason_code', 'crm-opportunity-drawer-field-lost-reason'],
        ['note', 'crm-opportunity-drawer-field-lost-note'],
      ]);
      return;
    }
    this.errorText.set(mapped.message);
  }

  statusLabel(): string {
    const status = this.status();
    return OPPORTUNITY_STATUSES.includes(status) ? crmEnumLabel(this.i18n, 'opportunity_status', status) : status;
  }

  isStatusKnown(): boolean {
    return OPPORTUNITY_STATUSES.includes(this.status());
  }
}
