import {
  ChangeDetectionStrategy,
  Component,
  DestroyRef,
  OnInit,
  computed,
  inject,
  signal,
} from '@angular/core';
import { CommonModule } from '@angular/common';
import { Router } from '@angular/router';
import {
  ApiErrorResponse,
  BadgeComponent,
  DrawerComponent,
  FormActionsComponent,
  FormGridComponent,
  FormSectionComponent,
  I18nService,
  PageHeaderComponent,
  SelectOption,
  SharpButtonComponent,
  SharpInputComponent,
  SharpSelectComponent,
  SharpTextareaComponent,
  SharpToggleComponent,
  SkeletonComponent,
  TranslatePipe,
} from '@shared';
import {
  AssignmentStrategy,
  DuplicateField,
  DuplicateMode,
  DuplicateScope,
  SettingsSection,
  TicketPriority,
} from '@shared/enums/crm.enum';
import { CrmApiService } from '../core/crm-api.service';
import { CrmErrorMapper } from '../core/crm-error.mapper';
import { CrmListStateService, CrmStatePatch } from '../core/crm-list-state.service';
import {
  CrmDuplicateRule,
  CrmFieldDiff,
  CrmLeadAssignmentRule,
  CrmSlaPolicy,
  CrmTenantSettings,
} from '../core/crm.model';
import { CrmPermissionService } from '../core/crm-permission.service';
import { CrmWorkingContextService } from '../core/crm-working-context.service';
import {
  crmBadgeVariant,
  crmEnumLabel,
  formatCrmDateTime,
  formatCrmNumber,
  hasUuid,
} from '../core/crm-display.util';
import {
  focusFirstCrmError,
  nullIfEmpty,
  parseCrmNumberInput,
} from '../core/crm-ui.util';

const SECTIONS = Object.values(SettingsSection) as string[];
const RULE_TYPES = ['lead-routing', 'duplicate', 'sla'];
const STRATEGIES = Object.values(AssignmentStrategy) as string[];
const DUPLICATE_FIELDS = Object.values(DuplicateField) as string[];
const DUPLICATE_MODES = Object.values(DuplicateMode) as string[];
const DUPLICATE_SCOPES = Object.values(DuplicateScope) as string[];
const PRIORITIES = Object.values(TicketPriority) as string[];
const CURRENCY_PATTERN = /^[A-Z]{3}$/;
const TIMEZONE_PATTERN = /^[A-Za-z0-9_+\-/]{1,64}$/;

interface CrmSettingsPayloadResult {
  errors: Record<string, string>;
  payload: Record<string, unknown> | null;
}

/**
 * CRM tenant settings screen (US-24, DES-UI §3 #15, §6.2): general /
 * lead-routing / duplicate / sla / workflow sections, validation, save with
 * version bump and audit trail. Desktop-only; mobile redirects to `/home`.
 */
@Component({
  selector: 'app-crm-settings-screen',
  standalone: true,
  imports: [
    CommonModule,
    PageHeaderComponent,
    FormSectionComponent,
    FormGridComponent,
    FormActionsComponent,
    SharpInputComponent,
    SharpSelectComponent,
    SharpTextareaComponent,
    SharpToggleComponent,
    SharpButtonComponent,
    BadgeComponent,
    DrawerComponent,
    SkeletonComponent,
    TranslatePipe,
  ],
  providers: [CrmListStateService],
  changeDetection: ChangeDetectionStrategy.OnPush,
  templateUrl: './crm-settings-screen.component.html',
  host: { class: 'flex min-h-0 min-w-0 flex-1 flex-col' },
})
export class CrmSettingsScreenComponent implements OnInit {
  private router = inject(Router);
  private destroyRef = inject(DestroyRef);
  private api = inject(CrmApiService);
  private errors = inject(CrmErrorMapper);
  private i18n = inject(I18nService);
  readonly permissions = inject(CrmPermissionService);
  readonly state = inject(CrmListStateService);
  readonly workingContext = inject(CrmWorkingContextService);

  readonly forbidden = signal(false);
  readonly loading = signal(false);
  readonly loadError = signal('');
  readonly saving = signal(false);
  readonly saveError = signal('');
  readonly saveSuccess = signal('');
  readonly validationMessage = signal('');
  readonly fieldErrors = signal<Record<string, string>>({});
  readonly settings = signal<CrmTenantSettings | null>(null);
  readonly auditDiffs = signal<CrmFieldDiff[]>([]);
  readonly auditLoading = signal(false);
  readonly auditError = signal('');

  readonly leadLayerEnabled = signal(true);
  readonly discountPct = signal('');
  readonly discountAmount = signal('');
  readonly preorderBackorderEnabled = signal(false);
  readonly csatEnabled = signal(true);
  readonly creditOverrideEnabled = signal(true);
  readonly leadSlaHours = signal('');
  readonly slaWorkHoursJson = signal('{}');
  readonly workflowMapJson = signal('{}');
  readonly currencyCode = signal('VND');
  readonly timezone = signal('');

  readonly assignmentRules = signal<CrmLeadAssignmentRule[]>([]);
  readonly duplicateRules = signal<CrmDuplicateRule[]>([]);
  readonly slaPolicies = signal<CrmSlaPolicy[]>([]);
  readonly rulesLoading = signal(false);
  readonly rulesError = signal('');
  readonly ruleBusy = signal(false);
  readonly ruleError = signal('');
  readonly ruleFieldErrors = signal<Record<string, string>>({});
  readonly ruleToastKey = signal('');
  readonly deleteTarget = signal<{ type: string; id: string } | null>(null);

  readonly dRuleBranchId = signal('');
  readonly dRuleTeamId = signal('');
  readonly dRuleSourceCode = signal('');
  readonly dRuleStrategy = signal<string>(AssignmentStrategy.ROUND_ROBIN);
  readonly dRuleTargetEmployees = signal<string[]>([]);
  readonly dRulePriority = signal('0');
  readonly dRuleSlaHours = signal('');
  readonly dRuleAutoReclaim = signal(false);
  readonly dRuleActive = signal(true);

  readonly dRuleFieldCode = signal<string>(DuplicateField.PHONE);
  readonly dRuleMode = signal<string>(DuplicateMode.WARN);
  readonly dRuleAppliesTo = signal<string>(DuplicateScope.BOTH);

  readonly dPolicyCode = signal('');
  readonly dPolicyName = signal('');
  readonly dPolicyPriority = signal<string>(TicketPriority.MEDIUM);
  readonly dPolicyFirstResponse = signal('');
  readonly dPolicyResolution = signal('');
  readonly dPolicyWarningPct = signal('75');
  readonly dPolicyPause = signal(true);
  readonly dPolicyWorkHours = signal('');
  readonly dPolicyActive = signal(true);

  private rulesLoadedFor = '';
  private settingsLoaded = false;

  readonly sectionOptions: SelectOption[] = SECTIONS.map((value) => ({
    value,
    labelKey: `crm.settings.section.${value.replace(/-/g, '_')}`,
  }));

  readonly strategyOptions: SelectOption[] = STRATEGIES.map((value) => ({
    value,
    labelKey: `enum.crm.assignment_strategy.${value.toLowerCase()}`,
  }));

  readonly duplicateFieldOptions: SelectOption[] = DUPLICATE_FIELDS.map((value) => ({
    value,
    labelKey: `enum.crm.duplicate_field.${value.toLowerCase()}`,
  }));

  readonly duplicateModeOptions: SelectOption[] = DUPLICATE_MODES.map((value) => ({
    value,
    labelKey: `enum.crm.duplicate_mode.${value.toLowerCase()}`,
  }));

  readonly duplicateScopeOptions: SelectOption[] = DUPLICATE_SCOPES.map((value) => ({
    value,
    labelKey: `enum.crm.duplicate_scope.${value.toLowerCase()}`,
  }));

  readonly priorityOptions: SelectOption[] = PRIORITIES.map((value) => ({
    value,
    labelKey: `enum.crm.ticket_priority.${value.toLowerCase()}`,
  }));

  readonly section = computed<string>(() => {
    const raw = this.state.get('section');
    return SECTIONS.includes(raw) ? raw : SettingsSection.GENERAL;
  });
  readonly drawerOpen = computed(() => this.state.get('drawer') === 'rule');
  readonly drawerType = computed<string>(() => {
    const raw = this.state.get('ruleType');
    if (RULE_TYPES.includes(raw)) {
      return raw;
    }
    return ['lead-routing', 'duplicate', 'sla'].includes(this.section()) ? this.section() : '';
  });
  readonly drawerRuleId = computed(() => this.state.get('ruleId'));
  readonly isDrawerEdit = computed(() => this.drawerRuleId().trim().length > 0);
  readonly canManageSettings = computed(() => this.permissions.has('crm:settings:manage'));
  readonly canManageRules = computed(() => {
    if (this.section() === 'sla' || this.drawerType() === 'sla') {
      return this.permissions.has('crm:sla:manage');
    }
    return this.canManageSettings();
  });
  readonly canReadAudit = computed(() => this.permissions.has('crm:audit:read'));
  readonly isSettingsSection = computed(() =>
    [SettingsSection.GENERAL, SettingsSection.WORKFLOW].includes(this.section() as SettingsSection),
  );

  readonly branchOptions = computed<SelectOption[]>(() => [
    { value: '', labelKey: 'COMMON_ALL' },
    ...this.workingContext.branches().map((branch) => ({
      value: branch.id,
      label: branch.code && branch.name ? `${branch.code} - ${branch.name}` : branch.name || branch.code,
    })),
  ]);

  readonly drawerTitleKey = computed(() => {
    const type = this.drawerType();
    const edit = this.isDrawerEdit();
    if (type === 'lead-routing') {
      return edit ? 'crm.settings.drawer.title_edit_assignment' : 'crm.settings.drawer.title_create_assignment';
    }
    if (type === 'duplicate') {
      return edit ? 'crm.settings.drawer.title_edit_duplicate' : 'crm.settings.drawer.title_create_duplicate';
    }
    return edit ? 'crm.settings.drawer.title_edit_sla' : 'crm.settings.drawer.title_create_sla';
  });

  readonly ruleToastMessage = computed(() => {
    const key = this.ruleToastKey();
    return key ? this.i18n.t(key) : '';
  });

  readonly rulesColspan = computed(() =>
    this.section() === 'lead-routing' ? 10 : this.section() === 'duplicate' ? 5 : 9,
  );
  readonly rulesEmpty = computed(() => {
    if (this.section() === 'lead-routing') {
      return this.assignmentRules().length === 0;
    }
    if (this.section() === 'duplicate') {
      return this.duplicateRules().length === 0;
    }
    return this.slaPolicies().length === 0;
  });
  readonly ruleSectionTitleKey = computed(() => {
    const section = this.section();
    return `crm.settings.section.${section === 'lead-routing' ? 'lead_routing' : section}`;
  });

  constructor() {
    this.destroyRef.onDestroy(() => undefined);
  }

  ngOnInit(): void {
    if (typeof window !== 'undefined' && window.matchMedia('(max-width: 767px)').matches) {
      void this.router.navigate(['/home'], { replaceUrl: true }).catch(() => undefined);
      return;
    }
    this.state.bind('settings');
    if (!this.permissions.canReadScreen('settings')) {
      this.forbidden.set(true);
      return;
    }
    this.workingContext.ensureOptions();
    this.loadSettings();
    this.ensureRulesLoaded();
  }

  /* ------------------------------ loading -------------------------------- */

  private loadSettings(): void {
    this.loading.set(true);
    this.loadError.set('');
    this.api.getSettings().subscribe({
      next: (response) => {
        this.settingsLoaded = true;
        this.applySettings(response?.data ?? null);
        this.loading.set(false);
        this.loadAudit();
      },
      error: (error: ApiErrorResponse) => {
        this.loadError.set(this.errors.map(error).message);
        this.loading.set(false);
      },
    });
  }

  onRetryLoad(): void {
    this.loadSettings();
  }

  private applySettings(settings: CrmTenantSettings | null): void {
    this.settings.set(settings);
    this.leadLayerEnabled.set(settings?.lead_layer_enabled !== false);
    this.discountPct.set(
      settings?.discount_approval_threshold_pct === null || settings?.discount_approval_threshold_pct === undefined
        ? ''
        : String(settings.discount_approval_threshold_pct),
    );
    this.discountAmount.set(
      settings?.discount_approval_threshold_amount === null || settings?.discount_approval_threshold_amount === undefined
        ? ''
        : String(settings.discount_approval_threshold_amount),
    );
    this.preorderBackorderEnabled.set(settings?.preorder_backorder_enabled === true);
    this.csatEnabled.set(settings?.csat_enabled !== false);
    this.creditOverrideEnabled.set(settings?.credit_override_enabled !== false);
    this.leadSlaHours.set(
      settings?.lead_sla_hours === null || settings?.lead_sla_hours === undefined ? '' : String(settings.lead_sla_hours),
    );
    this.slaWorkHoursJson.set(this.prettyJson(settings?.sla_work_hours));
    this.workflowMapJson.set(this.prettyJson(settings?.workflow_definition_map));
    this.currencyCode.set(settings?.currency_code ?? 'VND');
    this.timezone.set(settings?.timezone ?? '');
  }

  private prettyJson(value: unknown): string {
    if (value === null || value === undefined) {
      return '{}';
    }
    if (typeof value === 'string') {
      return value;
    }
    try {
      return JSON.stringify(value, null, 2);
    } catch {
      return '{}';
    }
  }

  private loadAudit(): void {
    if (!this.canReadAudit()) {
      return;
    }
    const id = this.settings()?.settings_id;
    if (!id) {
      this.auditDiffs.set([]);
      return;
    }
    this.auditLoading.set(true);
    this.auditError.set('');
    this.api
      .auditFieldDiffs({
        entity_type: 'SETTINGS',
        entity_id: id,
        page: 0,
        size: 20,
        sort: 'changed_at',
        direction: 'desc',
      })
      .subscribe({
        next: (response) => {
          this.auditDiffs.set(response?.data?.items ?? []);
          this.auditLoading.set(false);
        },
        error: (error: ApiErrorResponse) => {
          this.auditDiffs.set([]);
          this.auditError.set(this.errors.map(error).message);
          this.auditLoading.set(false);
        },
      });
  }

  private ensureRulesLoaded(): void {
    const section = this.section();
    if (!['lead-routing', 'duplicate', 'sla'].includes(section)) {
      return;
    }
    if (this.rulesLoadedFor === section) {
      return;
    }
    this.rulesLoadedFor = section;
    this.loadRules(section);
  }

  private loadRules(section: string): void {
    this.rulesLoading.set(true);
    this.rulesError.set('');
    if (section === 'lead-routing') {
      this.api.listAssignmentRules().subscribe({
        next: (response) => {
          this.assignmentRules.set(response?.data?.items ?? []);
          this.rulesLoading.set(false);
        },
        error: (error: ApiErrorResponse) => {
          this.assignmentRules.set([]);
          this.rulesError.set(this.errors.map(error).message);
          this.rulesLoading.set(false);
        },
      });
      return;
    }
    if (section === 'duplicate') {
      this.api.listDuplicateRules().subscribe({
        next: (response) => {
          this.duplicateRules.set(response?.data?.items ?? []);
          this.rulesLoading.set(false);
        },
        error: (error: ApiErrorResponse) => {
          this.duplicateRules.set([]);
          this.rulesError.set(this.errors.map(error).message);
          this.rulesLoading.set(false);
        },
      });
      return;
    }
    if (section === 'sla') {
      this.api.listSlaPolicies().subscribe({
        next: (response) => {
          this.slaPolicies.set(response?.data?.items ?? []);
          this.rulesLoading.set(false);
        },
        error: (error: ApiErrorResponse) => {
          this.slaPolicies.set([]);
          this.rulesError.set(this.errors.map(error).message);
          this.rulesLoading.set(false);
        },
      });
      return;
    }
    this.rulesLoading.set(false);
  }

  /* ----------------------------- settings form --------------------------- */

  fieldError(field: string): string {
    return this.fieldErrors()[field] ?? '';
  }

  clearError(field: string): void {
    this.validationMessage.set('');
    if (!this.fieldErrors()[field]) {
      return;
    }
    this.fieldErrors.update((current) => {
      const next = { ...current };
      delete next[field];
      return next;
    });
  }

  onSectionChange(section: string): void {
    if (!SECTIONS.includes(section)) {
      return;
    }
    const patch: CrmStatePatch = {
      section: section === SettingsSection.GENERAL ? null : section,
      drawer: null,
      ruleType: null,
      ruleId: null,
    };
    this.ruleToastKey.set('');
    this.rulesLoadedFor = '';
    void this.state.patch(patch, false);
    this.ensureRulesLoaded();
  }

  private buildSettingsPayload(): CrmSettingsPayloadResult {
    const errors: Record<string, string> = {};
    let discountPct: number | null = null;
    if (this.discountPct().trim()) {
      discountPct = parseCrmNumberInput(this.discountPct());
      if (discountPct === null || discountPct < 0 || discountPct > 100) {
        errors['discount_approval_threshold_pct'] = this.i18n.t('crm.settings.error.discount_pct_invalid');
      }
    }
    let discountAmount: number | null = null;
    if (this.discountAmount().trim()) {
      discountAmount = parseCrmNumberInput(this.discountAmount());
      if (discountAmount === null || discountAmount < 0) {
        errors['discount_approval_threshold_amount'] = this.i18n.t('crm.settings.error.discount_amount_invalid');
      }
    }
    let leadSlaHours: number | null = null;
    if (this.leadSlaHours().trim()) {
      const parsed = parseCrmNumberInput(this.leadSlaHours());
      if (parsed === null || !Number.isInteger(parsed) || parsed < 1) {
        errors['lead_sla_hours'] = this.i18n.t('crm.settings.error.lead_sla_hours_invalid');
      } else {
        leadSlaHours = parsed;
      }
    }
    let currency: string | null = null;
    if (this.currencyCode().trim()) {
      currency = this.currencyCode().trim().toUpperCase();
      if (!CURRENCY_PATTERN.test(currency)) {
        errors['currency_code'] = this.i18n.t('crm.settings.error.currency_invalid');
      }
    }
    let timezone: string | null = null;
    if (this.timezone().trim()) {
      timezone = this.timezone().trim();
      if (!TIMEZONE_PATTERN.test(timezone)) {
        errors['timezone'] = this.i18n.t('crm.settings.error.timezone_invalid');
      }
    }
    let slaWorkHours: Record<string, unknown> | null = null;
    if (this.slaWorkHoursJson().trim()) {
      try {
        const parsed = JSON.parse(this.slaWorkHoursJson());
        if (!parsed || typeof parsed !== 'object' || Array.isArray(parsed)) {
          errors['sla_work_hours'] = this.i18n.t('crm.settings.error.sla_work_hours_invalid');
        } else {
          slaWorkHours = parsed as Record<string, unknown>;
        }
      } catch {
        errors['sla_work_hours'] = this.i18n.t('crm.settings.error.sla_work_hours_invalid');
      }
    }
    let workflowMap: Record<string, string> | null = null;
    if (this.workflowMapJson().trim()) {
      try {
        const parsed = JSON.parse(this.workflowMapJson());
        if (!parsed || typeof parsed !== 'object' || Array.isArray(parsed)) {
          errors['workflow_definition_map'] = this.i18n.t('crm.settings.error.workflow_map_invalid');
        } else {
          const entries = Object.entries(parsed as Record<string, unknown>);
          const invalid = entries.some(
            ([, value]) => typeof value !== 'string' || value.trim().length === 0,
          );
          if (invalid) {
            errors['workflow_definition_map'] = this.i18n.t('crm.settings.error.workflow_map_invalid');
          } else {
            workflowMap = Object.fromEntries(entries.map(([key, value]) => [key, String(value).trim()]));
          }
        }
      } catch {
        errors['workflow_definition_map'] = this.i18n.t('crm.settings.error.workflow_map_invalid');
      }
    }
    if (Object.keys(errors).length) {
      return { errors, payload: null };
    }
    return {
      errors,
      payload: {
        lead_layer_enabled: this.leadLayerEnabled(),
        discount_approval_threshold_pct: discountPct,
        discount_approval_threshold_amount: discountAmount,
        preorder_backorder_enabled: this.preorderBackorderEnabled(),
        csat_enabled: this.csatEnabled(),
        credit_override_enabled: this.creditOverrideEnabled(),
        lead_sla_hours: leadSlaHours,
        sla_work_hours: slaWorkHours,
        workflow_definition_map: workflowMap,
        currency_code: currency,
        timezone,
      },
    };
  }

  onValidate(): void {
    this.saveSuccess.set('');
    const result = this.buildSettingsPayload();
    this.fieldErrors.set(result.errors);
    if (Object.keys(result.errors).length) {
      this.validationMessage.set(this.i18n.t('crm.settings.validation.failed'));
      this.focusSettingsErrors(result.errors);
      return;
    }
    this.validationMessage.set(this.i18n.t('crm.settings.validation.passed'));
  }

  saveSettings(): void {
    if (this.saving() || !this.canManageSettings()) {
      return;
    }
    this.saveSuccess.set('');
    this.saveError.set('');
    const result = this.buildSettingsPayload();
    this.fieldErrors.set(result.errors);
    if (!result.payload || Object.keys(result.errors).length) {
      this.validationMessage.set(this.i18n.t('crm.settings.validation.failed'));
      this.focusSettingsErrors(result.errors);
      return;
    }
    this.validationMessage.set('');
    this.saving.set(true);
    this.api.updateSettings(result.payload).subscribe({
      next: (response) => {
        this.saving.set(false);
        this.applySettings(response?.data ?? null);
        this.saveSuccess.set(this.i18n.t('crm.success.settings_updated'));
        this.loadAudit();
      },
      error: (error: ApiErrorResponse) => {
        this.saving.set(false);
        const mapped = this.errors.map(error);
        const fields: Record<string, string> = {};
        for (const item of mapped.fields) {
          if (item.field) {
            fields[item.field] = item.message;
          }
        }
        this.fieldErrors.set(fields);
        if (Object.keys(fields).length) {
          this.focusSettingsErrors(fields);
          return;
        }
        this.saveError.set(mapped.message);
      },
    });
  }

  private focusSettingsErrors(errors: Record<string, string>): void {
    focusFirstCrmError(errors, [
      ['lead_layer_enabled', 'crm-settings-field-lead-layer-enabled'],
      ['discount_approval_threshold_pct', 'crm-settings-field-discount-threshold-pct'],
      ['discount_approval_threshold_amount', 'crm-settings-field-discount-threshold-amount'],
      ['preorder_backorder_enabled', 'crm-settings-field-preorder-backorder'],
      ['csat_enabled', 'crm-settings-field-csat-enabled'],
      ['credit_override_enabled', 'crm-settings-field-credit-override'],
      ['lead_sla_hours', 'crm-settings-field-lead-sla-hours'],
      ['sla_work_hours', 'crm-settings-field-sla-work-hours'],
      ['workflow_definition_map', 'crm-settings-field-workflow-map'],
      ['currency_code', 'crm-settings-field-currency'],
      ['timezone', 'crm-settings-field-timezone'],
    ]);
  }

  /* ----------------------------- rule drawer ----------------------------- */

  openCreateRule(): void {
    const type = this.drawerType();
    if (!type || !this.canManageRules()) {
      return;
    }
    this.ruleFieldErrors.set({});
    this.ruleError.set('');
    this.resetDrawerForm(type);
    void this.state.patch({ drawer: 'rule', ruleType: type, ruleId: null }, false);
  }

  openEditRule(id: string): void {
    const type = this.drawerType();
    if (!type || !this.canManageRules()) {
      return;
    }
    this.ruleFieldErrors.set({});
    this.ruleError.set('');
    this.resetDrawerForm(type);
    if (type === 'lead-routing') {
      const rule = this.assignmentRules().find((item) => item.id === id);
      if (rule) {
        this.dRuleBranchId.set(rule.branch_id ?? '');
        this.dRuleTeamId.set(rule.team_id ?? '');
        this.dRuleSourceCode.set(rule.source_code ?? '');
        this.dRuleStrategy.set((rule.strategy ?? AssignmentStrategy.ROUND_ROBIN) as AssignmentStrategy);
        this.dRuleTargetEmployees.set([...(rule.target_employee_ids ?? [])]);
        this.dRulePriority.set(rule.priority === null || rule.priority === undefined ? '0' : String(rule.priority));
        this.dRuleSlaHours.set(
          rule.sla_first_contact_hours === null || rule.sla_first_contact_hours === undefined
            ? ''
            : String(rule.sla_first_contact_hours),
        );
        this.dRuleAutoReclaim.set(rule.auto_reclaim === true);
        this.dRuleActive.set(rule.is_active !== false);
      }
    } else if (type === 'duplicate') {
      const rule = this.duplicateRules().find((item) => item.id === id);
      if (rule) {
        this.dRuleFieldCode.set((rule.field_code ?? DuplicateField.PHONE) as DuplicateField);
        this.dRuleMode.set((rule.mode ?? DuplicateMode.WARN) as DuplicateMode);
        this.dRuleAppliesTo.set((rule.applies_to ?? DuplicateScope.BOTH) as DuplicateScope);
        this.dRuleActive.set(rule.is_active !== false);
      }
    } else if (type === 'sla') {
      const policy = this.slaPolicies().find((item) => item.id === id);
      if (policy) {
        this.dPolicyCode.set(policy.code ?? '');
        this.dPolicyName.set(policy.name ?? '');
        this.dPolicyPriority.set((policy.priority ?? TicketPriority.MEDIUM) as TicketPriority);
        this.dPolicyFirstResponse.set(
          policy.first_response_hours === null || policy.first_response_hours === undefined
            ? ''
            : String(policy.first_response_hours),
        );
        this.dPolicyResolution.set(
          policy.resolution_hours === null || policy.resolution_hours === undefined
            ? ''
            : String(policy.resolution_hours),
        );
        this.dPolicyWarningPct.set(
          policy.warning_pct === null || policy.warning_pct === undefined ? '75' : String(policy.warning_pct),
        );
        this.dPolicyPause.set(policy.pause_on_waiting_customer !== false);
        this.dPolicyWorkHours.set(
          policy.work_hours === null || policy.work_hours === undefined ? '' : JSON.stringify(policy.work_hours),
        );
        this.dPolicyActive.set(policy.is_active !== false);
      }
    }
    void this.state.patch({ drawer: 'rule', ruleType: type, ruleId: id }, false);
  }

  private resetDrawerForm(type: string): void {
    if (type === 'lead-routing') {
      this.dRuleBranchId.set('');
      this.dRuleTeamId.set('');
      this.dRuleSourceCode.set('');
      this.dRuleStrategy.set(AssignmentStrategy.ROUND_ROBIN);
      this.dRuleTargetEmployees.set([]);
      this.dRulePriority.set('0');
      this.dRuleSlaHours.set('');
      this.dRuleAutoReclaim.set(false);
      this.dRuleActive.set(true);
    } else if (type === 'duplicate') {
      this.dRuleFieldCode.set(DuplicateField.PHONE);
      this.dRuleMode.set(DuplicateMode.WARN);
      this.dRuleAppliesTo.set(DuplicateScope.BOTH);
      this.dRuleActive.set(true);
    } else {
      this.dPolicyCode.set('');
      this.dPolicyName.set('');
      this.dPolicyPriority.set(TicketPriority.MEDIUM);
      this.dPolicyFirstResponse.set('');
      this.dPolicyResolution.set('');
      this.dPolicyWarningPct.set('75');
      this.dPolicyPause.set(true);
      this.dPolicyWorkHours.set('');
      this.dPolicyActive.set(true);
    }
  }

  closeDrawer(): void {
    void this.state.patch({ drawer: null, ruleType: null, ruleId: null }, false);
  }

  ruleFieldError(field: string): string {
    return this.ruleFieldErrors()[field] ?? '';
  }

  clearRuleError(field: string): void {
    if (!this.ruleFieldErrors()[field]) {
      return;
    }
    this.ruleFieldErrors.update((current) => {
      const next = { ...current };
      delete next[field];
      return next;
    });
  }

  toggleTargetEmployee(id: string, checked: boolean): void {
    this.dRuleTargetEmployees.update((current) => {
      if (checked) {
        return current.includes(id) ? current : [...current, id];
      }
      return current.filter((item) => item !== id);
    });
  }

  isTargetEmployee(id: string): boolean {
    return this.dRuleTargetEmployees().includes(id);
  }

  employeeLabel(employee: { id: string; code: string; name: string }): string {
    return employee.code && employee.name ? `${employee.name} - ${employee.code}` : employee.name || employee.code || employee.id;
  }

  saveRule(): void {
    if (this.ruleBusy() || !this.canManageRules()) {
      return;
    }
    const type = this.drawerType();
    if (type === 'lead-routing') {
      this.saveAssignmentRule();
      return;
    }
    if (type === 'duplicate') {
      this.saveDuplicateRule();
      return;
    }
    if (type === 'sla') {
      this.saveSlaPolicy();
    }
  }

  private saveAssignmentRule(): void {
    const errors: Record<string, string> = {};
    if (!this.dRuleStrategy()) {
      errors['strategy'] = this.i18n.t('crm.settings.error.strategy_required');
    }
    const priority = parseCrmNumberInput(this.dRulePriority());
    if (this.dRulePriority().trim() && (priority === null || !Number.isInteger(priority) || priority < 0)) {
      errors['priority'] = this.i18n.t('crm.settings.error.priority_invalid');
    }
    let slaHours: number | null = null;
    if (this.dRuleSlaHours().trim()) {
      const parsed = parseCrmNumberInput(this.dRuleSlaHours());
      if (parsed === null || !Number.isInteger(parsed) || parsed < 1) {
        errors['sla_first_contact_hours'] = this.i18n.t('crm.settings.error.sla_hours_invalid');
      } else {
        slaHours = parsed;
      }
    }
    this.ruleFieldErrors.set(errors);
    if (Object.keys(errors).length) {
      this.focusRuleErrors(errors);
      return;
    }
    const payload: Record<string, unknown> = {
      branch_id: nullIfEmpty(this.dRuleBranchId()),
      team_id: nullIfEmpty(this.dRuleTeamId()),
      source_code: nullIfEmpty(this.dRuleSourceCode()),
      strategy: this.dRuleStrategy(),
      target_employee_ids: this.dRuleTargetEmployees(),
      priority: priority ?? 0,
      sla_first_contact_hours: slaHours,
      auto_reclaim: this.dRuleAutoReclaim(),
      is_active: this.dRuleActive(),
    };
    const id = this.drawerRuleId();
    const request = id
      ? this.api.updateAssignmentRule(id, payload)
      : this.api.createAssignmentRule(payload);
    this.ruleBusy.set(true);
    this.ruleError.set('');
    request.subscribe({
      next: () => {
        this.ruleBusy.set(false);
        this.closeDrawer();
        this.ruleToastKey.set(id ? 'crm.success.assignment_rule_updated' : 'crm.success.assignment_rule_created');
        this.rulesLoadedFor = '';
        this.ensureRulesLoaded();
      },
      error: (error: ApiErrorResponse) => {
        this.ruleBusy.set(false);
        this.applyRuleError(error);
      },
    });
  }

  private saveDuplicateRule(): void {
    const errors: Record<string, string> = {};
    if (!this.isDrawerEdit() && !this.dRuleFieldCode()) {
      errors['field_code'] = this.i18n.t('crm.settings.error.field_code_required');
    }
    if (!this.dRuleMode()) {
      errors['mode'] = this.i18n.t('crm.settings.error.mode_required');
    }
    if (!this.dRuleAppliesTo()) {
      errors['applies_to'] = this.i18n.t('crm.settings.error.scope_required');
    }
    this.ruleFieldErrors.set(errors);
    if (Object.keys(errors).length) {
      this.focusRuleErrors(errors);
      return;
    }
    const id = this.drawerRuleId();
    const payload: Record<string, unknown> = {
      mode: this.dRuleMode(),
      applies_to: this.dRuleAppliesTo(),
      is_active: this.dRuleActive(),
    };
    if (!id) {
      payload['field_code'] = this.dRuleFieldCode();
    }
    const request = id ? this.api.updateDuplicateRule(id, payload) : this.api.createDuplicateRule(payload);
    this.ruleBusy.set(true);
    this.ruleError.set('');
    request.subscribe({
      next: () => {
        this.ruleBusy.set(false);
        this.closeDrawer();
        this.ruleToastKey.set(id ? 'crm.success.duplicate_rule_updated' : 'crm.success.duplicate_rule_created');
        this.rulesLoadedFor = '';
        this.ensureRulesLoaded();
      },
      error: (error: ApiErrorResponse) => {
        this.ruleBusy.set(false);
        this.applyRuleError(error);
      },
    });
  }

  private saveSlaPolicy(): void {
    const errors: Record<string, string> = {};
    if (!this.isDrawerEdit() && !this.dPolicyCode().trim()) {
      errors['code'] = this.i18n.t('crm.settings.error.code_required');
    }
    if (!this.dPolicyName().trim()) {
      errors['name'] = this.i18n.t('crm.settings.error.name_required');
    }
    if (!this.dPolicyPriority()) {
      errors['priority'] = this.i18n.t('crm.settings.error.priority_required');
    }
    const firstResponse = parseCrmNumberInput(this.dPolicyFirstResponse());
    if (firstResponse === null || firstResponse <= 0) {
      errors['first_response_hours'] = this.i18n.t('crm.settings.error.hours_invalid');
    }
    const resolution = parseCrmNumberInput(this.dPolicyResolution());
    if (resolution === null || resolution <= 0) {
      errors['resolution_hours'] = this.i18n.t('crm.settings.error.hours_invalid');
    }
    let warningPct: number | null = null;
    if (this.dPolicyWarningPct().trim()) {
      const parsed = parseCrmNumberInput(this.dPolicyWarningPct());
      if (parsed === null || !Number.isInteger(parsed) || parsed < 0 || parsed > 100) {
        errors['warning_pct'] = this.i18n.t('crm.settings.error.warning_pct_invalid');
      } else {
        warningPct = parsed;
      }
    }
    let workHours: Record<string, unknown> | null = null;
    if (this.dPolicyWorkHours().trim()) {
      try {
        const parsed = JSON.parse(this.dPolicyWorkHours());
        if (!parsed || typeof parsed !== 'object' || Array.isArray(parsed)) {
          errors['work_hours'] = this.i18n.t('crm.settings.error.work_hours_invalid');
        } else {
          workHours = parsed as Record<string, unknown>;
        }
      } catch {
        errors['work_hours'] = this.i18n.t('crm.settings.error.work_hours_invalid');
      }
    }
    this.ruleFieldErrors.set(errors);
    if (Object.keys(errors).length) {
      this.focusRuleErrors(errors);
      return;
    }
    const id = this.drawerRuleId();
    const payload: Record<string, unknown> = {
      name: this.dPolicyName().trim(),
      priority: this.dPolicyPriority(),
      first_response_hours: firstResponse,
      resolution_hours: resolution,
      work_hours: workHours,
      pause_on_waiting_customer: this.dPolicyPause(),
      warning_pct: warningPct,
      is_active: this.dPolicyActive(),
    };
    if (!id) {
      payload['code'] = this.dPolicyCode().trim();
      payload['escalation_user_ids'] = [];
    }
    const request = id ? this.api.updateSlaPolicy(id, payload) : this.api.createSlaPolicy(payload);
    this.ruleBusy.set(true);
    this.ruleError.set('');
    request.subscribe({
      next: () => {
        this.ruleBusy.set(false);
        this.closeDrawer();
        this.ruleToastKey.set(id ? 'crm.success.sla_policy_updated' : 'crm.success.sla_policy_created');
        this.rulesLoadedFor = '';
        this.ensureRulesLoaded();
      },
      error: (error: ApiErrorResponse) => {
        this.ruleBusy.set(false);
        this.applyRuleError(error);
      },
    });
  }

  private focusRuleErrors(errors: Record<string, string>): void {
    focusFirstCrmError(errors, [
      ['strategy', 'crm-settings-field-rule-strategy'],
      ['priority', 'crm-settings-field-rule-priority'],
      ['sla_first_contact_hours', 'crm-settings-field-rule-sla-hours'],
      ['field_code', 'crm-settings-field-rule-field-code'],
      ['mode', 'crm-settings-field-rule-mode'],
      ['applies_to', 'crm-settings-field-rule-applies-to'],
      ['code', 'crm-settings-field-policy-code'],
      ['name', 'crm-settings-field-policy-name'],
      ['first_response_hours', 'crm-settings-field-policy-first-response'],
      ['resolution_hours', 'crm-settings-field-policy-resolution'],
      ['warning_pct', 'crm-settings-field-policy-warning-pct'],
      ['work_hours', 'crm-settings-field-policy-work-hours'],
    ]);
  }

  private applyRuleError(error: ApiErrorResponse): void {
    const mapped = this.errors.map(error);
    const fields: Record<string, string> = {};
    for (const item of mapped.fields) {
      if (item.field) {
        fields[item.field] = item.message;
      }
    }
    this.ruleFieldErrors.set(fields);
    if (Object.keys(fields).length) {
      this.focusRuleErrors(fields);
      return;
    }
    this.ruleError.set(mapped.message);
  }

  requestDelete(type: string, id: string): void {
    if (!this.canManageRules()) {
      return;
    }
    this.deleteTarget.set({ type, id });
  }

  cancelDelete(): void {
    this.deleteTarget.set(null);
  }

  confirmDelete(): void {
    const target = this.deleteTarget();
    if (!target || this.ruleBusy()) {
      return;
    }
    this.ruleBusy.set(true);
    this.ruleError.set('');
    const request =
      target.type === 'sla'
        ? this.api.deleteSlaPolicy(target.id)
        : this.api.deleteAssignmentRule(target.id);
    request.subscribe({
      next: () => {
        this.ruleBusy.set(false);
        this.deleteTarget.set(null);
        this.ruleToastKey.set(
          target.type === 'sla' ? 'crm.success.sla_policy_deleted' : 'crm.success.assignment_rule_deleted',
        );
        this.rulesLoadedFor = '';
        this.ensureRulesLoaded();
      },
      error: (error: ApiErrorResponse) => {
        this.ruleBusy.set(false);
        this.deleteTarget.set(null);
        this.applyRuleError(error);
      },
    });
  }

  /* ------------------------------- display ------------------------------- */

  strategyLabel(value: unknown): string {
    const raw = String(value ?? '').toUpperCase();
    return raw ? crmEnumLabel(this.i18n, 'assignment_strategy', raw) : '—';
  }

  duplicateFieldLabel(value: unknown): string {
    const raw = String(value ?? '').toUpperCase();
    return raw ? crmEnumLabel(this.i18n, 'duplicate_field', raw) : '—';
  }

  duplicateModeLabel(value: unknown): string {
    const raw = String(value ?? '').toUpperCase();
    return raw ? crmEnumLabel(this.i18n, 'duplicate_mode', raw) : '—';
  }

  duplicateScopeLabel(value: unknown): string {
    const raw = String(value ?? '').toUpperCase();
    return raw ? crmEnumLabel(this.i18n, 'duplicate_scope', raw) : '—';
  }

  ticketPriorityLabel(value: unknown): string {
    const raw = String(value ?? '').toUpperCase();
    return raw ? crmEnumLabel(this.i18n, 'ticket_priority', raw) : '—';
  }

  activeLabel(value: unknown): string {
    const active = value !== false && String(value).toUpperCase() !== 'FALSE';
    return this.i18n.t(active ? 'crm.common.active' : 'crm.common.inactive');
  }

  activeVariant(value: unknown): 'success' | 'warning' | 'danger' | 'info' | 'default' {
    const active = value !== false && String(value).toUpperCase() !== 'FALSE';
    return crmBadgeVariant(active ? 'ACTIVE' : 'INACTIVE');
  }

  branchName(id: unknown): string {
    const value = String(id ?? '');
    if (!value) {
      return '—';
    }
    const found = this.workingContext.findBranch(value);
    return found ? found.code && found.name ? `${found.code} - ${found.name}` : found.name || found.code : this.i18n.t('crm.common.hidden_value');
  }

  employeeNames(ids: unknown): string {
    if (!Array.isArray(ids) || ids.length === 0) {
      return '—';
    }
    const names = ids
      .map((id) => this.workingContext.findEmployee(String(id)))
      .filter((item): item is NonNullable<typeof item> => Boolean(item))
      .map((item) => item.name || item.code);
    return names.length ? names.join(', ') : this.i18n.t('crm.common.hidden_value');
  }

  numberText(value: unknown): string {
    return formatCrmNumber(value) || '—';
  }

  dateTimeText(value: unknown): string {
    return formatCrmDateTime(value) || '—';
  }

  jsonText(value: unknown): string {
    if (value === null || value === undefined) {
      return '—';
    }
    if (typeof value === 'string') {
      return value || '—';
    }
    try {
      const text = JSON.stringify(value);
      return hasUuid(text) ? this.i18n.t('crm.common.hidden_value') : text;
    } catch {
      return '—';
    }
  }

  diffValueText(value: unknown): string {
    if (value === null || value === undefined) {
      return '—';
    }
    if (typeof value === 'string') {
      return value || '—';
    }
    if (typeof value === 'object') {
      try {
        const text = JSON.stringify(value);
        return text.length > 120 ? `${text.slice(0, 117)}...` : text;
      } catch {
        return '—';
      }
    }
    return String(value);
  }

  diffReasonLabel(reason: unknown): string {
    const raw = String(reason ?? '').trim();
    if (!raw) {
      return '—';
    }
    const key = `crm.settings.audit.reason.${raw.toLowerCase()}`;
    const translated = this.i18n.t(key);
    return translated === key ? raw : translated;
  }

  goHome(): void {
    void this.router.navigate(['/home']).catch(() => undefined);
  }
}
