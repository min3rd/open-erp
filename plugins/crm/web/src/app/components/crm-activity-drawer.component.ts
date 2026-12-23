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
import {
  ActivityType,
  CrmEntityType,
  TaskPriority,
  TaskStatus,
} from '@shared/enums/crm.enum';
import { CrmApiService } from '../core/crm-api.service';
import { CrmDrawerSaved } from '../core/crm-drawer.model';
import { CrmErrorMapper } from '../core/crm-error.mapper';
import {
  CrmAccount,
  CrmActivity,
  CrmLead,
  CrmOpportunity,
  CrmOptionItem,
  CrmQuotation,
  CrmTask,
} from '../core/crm.model';
import { CrmPermissionService } from '../core/crm-permission.service';
import { crmEnumLabel, entityDisplayText } from '../core/crm-display.util';
import {
  focusFirstCrmError,
  fromLocalDateTimeInput,
  nullIfEmpty,
  toLocalDateTimeInput,
} from '../core/crm-ui.util';

const ACTIVITY_TYPES = Object.values(ActivityType) as string[];
const TASK_PRIORITIES = Object.values(TaskPriority) as string[];
const TASK_STATUSES = Object.values(TaskStatus) as string[];
const SUPPORTED_ENTITY_TYPES = [
  CrmEntityType.LEAD,
  CrmEntityType.ACCOUNT,
  CrmEntityType.OPPORTUNITY,
  CrmEntityType.QUOTATION,
] as string[];

export type CrmActivityDrawerKind = 'activity' | 'task';

function nowLocalDateTime(): string {
  const date = new Date();
  const pad = (num: number): string => String(num).padStart(2, '0');
  return `${date.getFullYear()}-${pad(date.getMonth() + 1)}-${pad(date.getDate())}T${pad(date.getHours())}:${pad(date.getMinutes())}`;
}

/**
 * Activity/Task create-edit drawer (DES-UI-S14-001 §6.2 Activities/Tasks).
 * One component serves both kinds (`crm-activity-drawer-*` / `crm-task-drawer-*`)
 * so the stable ID prefixes stay exact while fields stay consistent.
 */
@Component({
  selector: 'app-crm-activity-drawer',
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
    SkeletonComponent,
    TranslatePipe,
  ],
  changeDetection: ChangeDetectionStrategy.OnPush,
  templateUrl: './crm-activity-drawer.component.html',
})
export class CrmActivityDrawerComponent implements OnInit {
  private api = inject(CrmApiService);
  private i18n = inject(I18nService);
  private errors = inject(CrmErrorMapper);
  private permissions = inject(CrmPermissionService);

  kind = input<CrmActivityDrawerKind>('activity');
  /** Empty string = create mode. */
  recordId = input<string>('');
  /** `delete` arms the delete confirmation when opened from the context menu. */
  step = input<string>('');
  employees = input<CrmOptionItem[]>([]);
  canManage = input<boolean>(true);
  /** Row already loaded by the list (used for Activity edit — no GET single endpoint). */
  initialRecord = input<CrmActivity | CrmTask | null>(null);
  /** True once the list finished loading (for missing-record detection). */
  recordSearched = input<boolean>(false);
  /** Prefill entity when created from Customer 360 quick action. */
  initialEntityType = input<string>('');
  initialEntityId = input<string>('');
  initialEntityDisplay = input<string>('');

  closed = output<void>();
  saved = output<CrmDrawerSaved>();

  readonly loading = signal(false);
  readonly busy = signal(false);
  readonly loadErrorText = signal('');
  readonly errorText = signal('');
  readonly fieldErrors = signal<Record<string, string>>({});
  readonly loadedActivity = signal<CrmActivity | null>(null);
  readonly loadedTask = signal<CrmTask | null>(null);
  readonly deleteArmed = signal(false);

  // Activity fields
  readonly activityType = signal(ActivityType.CALL);
  readonly subject = signal('');
  readonly content = signal('');
  readonly happenedAt = signal(nowLocalDateTime());

  // Task fields
  readonly title = signal('');
  readonly description = signal('');
  readonly dueAt = signal('');
  readonly priority = signal(TaskPriority.MEDIUM);
  readonly status = signal(TaskStatus.OPEN);
  readonly assigneeId = signal('');

  // Shared owner/entity fields (create only for entity; owner for activity)
  readonly ownerId = signal('');
  readonly entityType = signal('');
  readonly entity = signal<EntityPickerOption | null>(null);

  private activityApplied = false;

  readonly isTask = computed(() => this.kind() === 'task');
  readonly isEdit = computed(() => this.recordId().trim().length > 0);
  readonly prefix = computed(() => (this.isTask() ? 'crm-task-drawer' : 'crm-activity-drawer'));
  readonly formDisabled = computed(() => this.busy() || !this.canManage() || this.loading());
  readonly canSubmit = computed(() => this.canManage() && !this.loading() && !this.loadErrorText());
  readonly showLoading = computed(
    () => this.loading() || (this.isEdit() && !this.isTask() && !this.loadedActivity() && !this.loadErrorText()),
  );

  readonly titleKey = computed(() => {
    if (this.isTask()) {
      return this.isEdit() ? 'crm.task.drawer.title' : 'crm.task.drawer.title_create';
    }
    return this.isEdit() ? 'crm.activity.drawer.title' : 'crm.activity.drawer.title_create';
  });

  readonly activityTypeOptions = computed<SelectOption[]>(() =>
    ACTIVITY_TYPES.map((value) => ({
      value,
      labelKey: `enum.crm.activity_type.${value.toLowerCase()}`,
    })),
  );

  readonly priorityOptions = computed<SelectOption[]>(() =>
    TASK_PRIORITIES.map((value) => ({
      value,
      labelKey: `enum.crm.task_priority.${value.toLowerCase()}`,
    })),
  );

  readonly statusOptions = computed<SelectOption[]>(() =>
    TASK_STATUSES.map((value) => ({
      value,
      labelKey: `enum.crm.task_status.${value.toLowerCase()}`,
    })),
  );

  readonly entityTypeOptions = computed<SelectOption[]>(() => [
    { value: '', labelKey: 'crm.activity.drawer.field.entity_type_placeholder' },
    ...SUPPORTED_ENTITY_TYPES.map((value) => ({
      value,
      labelKey: `enum.crm.crm_entity_type.${value.toLowerCase()}`,
    })),
  ]);

  readonly ownerOptions = computed<SelectOption[]>(() => this.employeeSelectOptions('crm.activity.drawer.field.owner_placeholder'));
  readonly assigneeOptions = computed<SelectOption[]>(() => this.employeeSelectOptions('crm.task.drawer.field.assignee_placeholder'));

  readonly loadedActivityTypeLabel = computed(() => {
    const raw = (this.loadedActivity()?.activity_type ?? '').toUpperCase();
    return ACTIVITY_TYPES.includes(raw) ? crmEnumLabel(this.i18n, 'activity_type', raw) : raw;
  });

  readonly loadedEntityLabel = computed(() => {
    const source = this.isTask() ? this.loadedTask() : this.loadedActivity();
    const raw = (source?.entity_type ?? '').toUpperCase();
    return raw ? crmEnumLabel(this.i18n, 'crm_entity_type', raw) : '';
  });

  readonly loadedEntityDisplay = computed(() => {
    const source = this.isTask() ? this.loadedTask() : this.loadedActivity();
    return entityDisplayText(source, this.i18n);
  });

  readonly taskCompleted = computed(() => {
    const status = (this.loadedTask()?.status ?? '').toUpperCase();
    return status === TaskStatus.DONE || status === TaskStatus.CANCELLED;
  });

  readonly entityLoader = (query: string): Observable<EntityPickerOption[]> => {
    const type = this.entityType();
    const search = query.trim() || undefined;
    try {
      switch (type) {
        case CrmEntityType.LEAD:
          if (!this.permissions.has('crm:lead:read')) {
            return of([]);
          }
          return this.api.listLeads({ q: search, page: 0, size: 20, sort: 'created_at', direction: 'desc' }).pipe(
            map((response) =>
              (response?.data?.items ?? []).map((lead: CrmLead) => ({
                id: lead.id,
                code: lead.lead_code ?? '',
                name: lead.name ?? '',
              })),
            ),
            catchError(() => of([])),
          );
        case CrmEntityType.ACCOUNT:
          if (!this.permissions.has('crm:account:read')) {
            return of([]);
          }
          return this.api.listAccounts({ q: search, page: 0, size: 20, sort: 'name', direction: 'asc' }).pipe(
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
        case CrmEntityType.OPPORTUNITY:
          if (!this.permissions.has('crm:opportunity:read')) {
            return of([]);
          }
          return this.api.listOpportunities({ q: search, page: 0, size: 20, sort: 'expected_close_date', direction: 'desc' }).pipe(
            map((response) =>
              (response?.data?.items ?? []).map((opportunity: CrmOpportunity) => ({
                id: opportunity.id,
                code: opportunity.opportunity_code ?? '',
                name: opportunity.name ?? '',
              })),
            ),
            catchError(() => of([])),
          );
        case CrmEntityType.QUOTATION:
          if (!this.permissions.has('crm:quotation:read')) {
            return of([]);
          }
          return this.api.listQuotations({ q: search, page: 0, size: 20, sort: 'created_at', direction: 'desc' }).pipe(
            map((response) =>
              (response?.data?.items ?? []).map((quotation: CrmQuotation) => ({
                id: quotation.id,
                code: quotation.quotation_no ?? '',
                name: quotation.account_display ?? '',
              })),
            ),
            catchError(() => of([])),
          );
        default:
          return of([]);
      }
    } catch {
      return of([]);
    }
  };

  constructor() {
    effect(() => {
      if (this.isTask() || !this.isEdit() || this.activityApplied) {
        return;
      }
      const record = this.initialRecord();
      if (record && record.id === this.recordId() && 'activity_type' in record) {
        this.applyActivity(record as CrmActivity);
      }
    });
  }

  ngOnInit(): void {
    if (this.step() === 'delete' && this.isEdit()) {
      this.deleteArmed.set(true);
    }
    if (this.isTask()) {
      if (this.isEdit()) {
        this.loadTask();
      } else {
        this.applyInitialEntity();
      }
      return;
    }
    if (this.isEdit()) {
      const record = this.initialRecord();
      if (record && record.id === this.recordId() && 'activity_type' in record) {
        this.applyActivity(record as CrmActivity);
      } else {
        // Gap 808↔810 (d): deep link / edit activity outside the current list page.
        this.loadActivity();
      }
    } else {
      this.applyInitialEntity();
    }
  }

  private loadActivity(): void {
    if (this.loading() || this.activityApplied) {
      return;
    }
    this.loading.set(true);
    this.loadErrorText.set('');
    this.api.getActivity(this.recordId()).subscribe({
      next: (response) => {
        const activity = response?.data ?? null;
        if (!activity) {
          this.loading.set(false);
          this.loadErrorText.set(this.i18n.t('crm.error.activity_not_found'));
          return;
        }
        this.applyActivity(activity);
        this.loading.set(false);
      },
      error: (error: ApiErrorResponse) => {
        const fallback = this.initialRecord();
        if (fallback && fallback.id === this.recordId() && 'activity_type' in fallback) {
          this.applyActivity(fallback as CrmActivity);
          this.loading.set(false);
          return;
        }
        this.loadErrorText.set(this.errors.map(error).message);
        this.loading.set(false);
      },
    });
  }

  private applyInitialEntity(): void {
    const type = this.initialEntityType().trim().toUpperCase();
    const id = this.initialEntityId().trim();
    if (!type || !id) {
      return;
    }
    this.entityType.set(type);
    this.entity.set({
      id,
      code: '',
      name: this.initialEntityDisplay().trim() || this.i18n.t('crm.common.unavailable_option'),
    });
  }

  private applyActivity(activity: CrmActivity): void {
    this.activityApplied = true;
    this.loadedActivity.set(activity);
    this.activityType.set(
      (ACTIVITY_TYPES.includes(String(activity.activity_type ?? '').toUpperCase())
        ? String(activity.activity_type).toUpperCase()
        : ActivityType.CALL) as ActivityType,
    );
    this.subject.set(activity.subject ?? '');
    this.content.set(activity.content ?? '');
    this.happenedAt.set(toLocalDateTimeInput(activity.happened_at) || nowLocalDateTime());
    this.ownerId.set(activity.owner_employee_id ?? '');
    this.entityType.set((activity.entity_type ?? '').toUpperCase());
  }

  private loadTask(): void {
    this.loading.set(true);
    this.loadErrorText.set('');
    this.api.getTask(this.recordId()).subscribe({
      next: (response) => {
        const task = response?.data ?? null;
        if (!task) {
          this.loadErrorText.set(this.i18n.t('crm.error.task_not_found'));
          this.loading.set(false);
          return;
        }
        this.applyTask(task);
        this.loading.set(false);
      },
      error: (error: ApiErrorResponse) => {
        const fallback = this.initialRecord();
        if (fallback && fallback.id === this.recordId() && 'title' in fallback) {
          this.applyTask(fallback as CrmTask);
          this.loading.set(false);
          return;
        }
        this.loadErrorText.set(this.errors.map(error).message);
        this.loading.set(false);
      },
    });
  }

  private applyTask(task: CrmTask): void {
    this.loadedTask.set(task);
    this.title.set(task.title ?? task.name ?? task.subject ?? '');
    this.description.set(task.description ?? '');
    this.dueAt.set(toLocalDateTimeInput(task.due_at));
    this.priority.set(
      (TASK_PRIORITIES.includes(String(task.priority ?? '').toUpperCase())
        ? String(task.priority).toUpperCase()
        : TaskPriority.MEDIUM) as TaskPriority,
    );
    this.status.set(
      (TASK_STATUSES.includes(String(task.status ?? '').toUpperCase())
        ? String(task.status).toUpperCase()
        : TaskStatus.OPEN) as TaskStatus,
    );
    this.assigneeId.set(task.assignee_employee_id ?? '');
    this.entityType.set((task.entity_type ?? '').toUpperCase());
  }

  private employeeSelectOptions(placeholderKey: string): SelectOption[] {
    const options: SelectOption[] = [{ value: '', labelKey: placeholderKey }];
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
    const current = this.isTask() ? this.assigneeId() : this.ownerId();
    if (current && !seen.has(current)) {
      const display = (
        this.isTask() ? (this.loadedTask()?.assignee_display ?? '') : (this.loadedActivity()?.owner_display ?? '')
      ).trim() || this.i18n.t('crm.common.unavailable_option');
      options.splice(1, 0, { value: current, label: display });
    }
    return options;
  }

  retryLoad(): void {
    if (this.isTask()) {
      this.loadTask();
    } else {
      this.loadErrorText.set('');
      this.loadActivity();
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

  onActivityTypeChange(value: string): void {
    this.activityType.set(value as ActivityType);
    this.clearError('activity_type');
  }

  onPriorityChange(value: string): void {
    this.priority.set(value as TaskPriority);
    this.clearError('priority');
  }

  onStatusChange(value: string): void {
    this.status.set(value as TaskStatus);
    this.clearError('status');
  }

  onAssigneeChange(value: string): void {
    this.assigneeId.set(value);
    this.clearError('assignee_employee_id');
  }

  onOwnerChange(value: string): void {
    this.ownerId.set(value);
    this.clearError('owner_employee_id');
  }

  onEntityTypeChange(value: string): void {
    this.entityType.set(value);
    this.entity.set(null);
    this.clearError('entity_type');
    this.clearError('entity_id');
  }

  onEntityChange(option: EntityPickerOption | null): void {
    this.entity.set(option);
    this.clearError('entity_id');
  }

  armDelete(): void {
    if (!this.isEdit() || !this.canManage()) {
      return;
    }
    if (!this.deleteArmed()) {
      this.deleteArmed.set(true);
      return;
    }
    this.deleteRecord();
  }

  private deleteRecord(): void {
    if (this.busy()) {
      return;
    }
    this.busy.set(true);
    this.errorText.set('');
    const request = this.isTask()
      ? this.api.deleteTask(this.recordId())
      : this.api.deleteActivity(this.recordId());
    request.subscribe({
      next: () => {
        this.busy.set(false);
        this.saved.emit({
          messageKey: this.isTask() ? 'crm.success.task_deleted' : 'crm.success.activity_deleted',
          created: false,
        });
      },
      error: (error: ApiErrorResponse) => this.applyApiError(error),
    });
  }

  completeTask(): void {
    if (!this.isTask() || !this.isEdit() || this.busy() || this.taskCompleted() || !this.canManage()) {
      return;
    }
    this.busy.set(true);
    this.errorText.set('');
    this.api.completeTask(this.recordId(), { note: null }).subscribe({
      next: () => {
        this.busy.set(false);
        this.saved.emit({
          messageKey: 'crm.success.task_completed',
          created: false,
          id: this.recordId(),
        });
      },
      error: (error: ApiErrorResponse) => this.applyApiError(error),
    });
  }

  save(): void {
    if (this.busy() || !this.canSubmit()) {
      return;
    }
    if (this.isTask()) {
      this.submitTask();
      return;
    }
    this.submitActivity();
  }

  private validateEntity(errors: Record<string, string>): void {
    if (!this.isEdit()) {
      if (this.entityType() && !this.entity()) {
        errors['entity_id'] = this.i18n.t('crm.activity.drawer.error.entity_required');
      }
    }
  }

  private submitActivity(): void {
    const errors: Record<string, string> = {};
    const subject = this.subject().trim();
    if (!subject) {
      errors['subject'] = this.i18n.t('crm.activity.drawer.error.subject_required');
    } else if (subject.length > 255) {
      errors['subject'] = this.i18n.t('crm.activity.drawer.error.subject_too_long');
    }
    if (this.content().trim().length > 5000) {
      errors['content'] = this.i18n.t('crm.activity.drawer.error.content_too_long');
    }
    if (!this.isEdit() && !ACTIVITY_TYPES.includes(this.activityType())) {
      errors['activity_type'] = this.i18n.t('crm.activity.drawer.error.type_required');
    }
    const happenedIso = fromLocalDateTimeInput(this.happenedAt());
    if (this.happenedAt().trim() && !happenedIso) {
      errors['happened_at'] = this.i18n.t('crm.activity.drawer.error.happened_at_invalid');
    }
    this.validateEntity(errors);
    this.fieldErrors.set(errors);
    if (Object.keys(errors).length) {
      focusFirstCrmError(errors, [
        ['activity_type', `${this.prefix()}-field-type`],
        ['subject', `${this.prefix()}-field-subject`],
        ['content', `${this.prefix()}-field-content`],
        ['happened_at', `${this.prefix()}-field-happened-at`],
        ['entity_type', `${this.prefix()}-field-entity-type`],
        ['entity_id', `${this.prefix()}-field-entity`],
        ['owner_employee_id', `${this.prefix()}-field-owner`],
      ]);
      return;
    }
    this.busy.set(true);
    this.errorText.set('');
    if (this.isEdit()) {
      this.api.updateActivity(this.recordId(), {
        subject,
        content: nullIfEmpty(this.content()),
        happened_at: happenedIso,
      }).subscribe({
        next: () => {
          this.busy.set(false);
          this.saved.emit({
            messageKey: 'crm.success.activity_updated',
            created: false,
            id: this.recordId(),
          });
        },
        error: (error: ApiErrorResponse) => this.applyApiError(error),
      });
      return;
    }
    this.api.createActivity({
      activity_type: this.activityType(),
      subject,
      content: nullIfEmpty(this.content()),
      happened_at: happenedIso,
      entity_type: nullIfEmpty(this.entityType()),
      entity_id: this.entity()?.id ?? null,
      owner_employee_id: nullIfEmpty(this.ownerId()),
    }).subscribe({
      next: (response) => {
        this.busy.set(false);
        this.saved.emit({
          messageKey: 'crm.success.activity_created',
          created: true,
          createDrawer: 'activity',
          id: response?.data?.id,
        });
      },
      error: (error: ApiErrorResponse) => this.applyApiError(error),
    });
  }

  private submitTask(): void {
    const errors: Record<string, string> = {};
    const title = this.title().trim();
    if (!title) {
      errors['title'] = this.i18n.t('crm.task.drawer.error.title_required');
    } else if (title.length > 255) {
      errors['title'] = this.i18n.t('crm.task.drawer.error.title_too_long');
    }
    if (this.description().trim().length > 5000) {
      errors['description'] = this.i18n.t('crm.task.drawer.error.description_too_long');
    }
    const dueIso = fromLocalDateTimeInput(this.dueAt());
    if (this.dueAt().trim() && !dueIso) {
      errors['due_at'] = this.i18n.t('crm.task.drawer.error.due_at_invalid');
    }
    if (!TASK_PRIORITIES.includes(this.priority())) {
      errors['priority'] = this.i18n.t('crm.task.drawer.error.priority_invalid');
    }
    if (!TASK_STATUSES.includes(this.status())) {
      errors['status'] = this.i18n.t('crm.task.drawer.error.status_invalid');
    }
    this.validateEntity(errors);
    this.fieldErrors.set(errors);
    if (Object.keys(errors).length) {
      focusFirstCrmError(errors, [
        ['title', `${this.prefix()}-field-title`],
        ['description', `${this.prefix()}-field-description`],
        ['due_at', `${this.prefix()}-field-due-at`],
        ['priority', `${this.prefix()}-field-priority`],
        ['status', `${this.prefix()}-field-status`],
        ['assignee_employee_id', `${this.prefix()}-field-assignee`],
        ['entity_type', `${this.prefix()}-field-entity-type`],
        ['entity_id', `${this.prefix()}-field-entity`],
      ]);
      return;
    }
    this.busy.set(true);
    this.errorText.set('');
    if (this.isEdit()) {
      this.api.updateTask(this.recordId(), {
        title,
        description: nullIfEmpty(this.description()),
        due_at: dueIso,
        assignee_employee_id: nullIfEmpty(this.assigneeId()),
        priority: this.priority(),
        status: this.status(),
      }).subscribe({
        next: () => {
          this.busy.set(false);
          this.saved.emit({
            messageKey: 'crm.success.task_updated',
            created: false,
            id: this.recordId(),
          });
        },
        error: (error: ApiErrorResponse) => this.applyApiError(error),
      });
      return;
    }
    this.api.createTask({
      title,
      description: nullIfEmpty(this.description()),
      due_at: dueIso,
      assignee_employee_id: nullIfEmpty(this.assigneeId()),
      priority: this.priority(),
      status: this.status(),
      entity_type: nullIfEmpty(this.entityType()),
      entity_id: this.entity()?.id ?? null,
    }).subscribe({
      next: (response) => {
        this.busy.set(false);
        this.saved.emit({
          messageKey: 'crm.success.task_created',
          created: true,
          createDrawer: 'task',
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
        ['activity_type', `${this.prefix()}-field-type`],
        ['subject', `${this.prefix()}-field-subject`],
        ['title', `${this.prefix()}-field-title`],
        ['content', `${this.prefix()}-field-content`],
        ['description', `${this.prefix()}-field-description`],
        ['happened_at', `${this.prefix()}-field-happened-at`],
        ['due_at', `${this.prefix()}-field-due-at`],
        ['priority', `${this.prefix()}-field-priority`],
        ['status', `${this.prefix()}-field-status`],
        ['entity_type', `${this.prefix()}-field-entity-type`],
        ['entity_id', `${this.prefix()}-field-entity`],
        ['owner_employee_id', `${this.prefix()}-field-owner`],
        ['assignee_employee_id', `${this.prefix()}-field-assignee`],
      ]);
      return;
    }
    this.errorText.set(mapped.message);
  }
}
