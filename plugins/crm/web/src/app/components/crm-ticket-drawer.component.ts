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
import {
  CsatChannel,
  CsatStatus,
  TicketPriority,
  TicketStatus,
} from '@shared/enums/crm.enum';
import { CrmApiService } from '../core/crm-api.service';
import { CrmDrawerSaved } from '../core/crm-drawer.model';
import { CrmErrorMapper } from '../core/crm-error.mapper';
import {
  CrmAccount,
  CrmCsatResponse,
  CrmTicket,
  CrmTicketSlaEvent,
} from '../core/crm.model';
import { CrmPermissionService } from '../core/crm-permission.service';
import { CrmWorkingContextService } from '../core/crm-working-context.service';
import {
  crmBadgeVariant,
  crmEnumLabel,
  formatCrmDateTime,
  formatCrmNumber,
} from '../core/crm-display.util';
import {
  crmIdempotencyKey,
  focusFirstCrmError,
  nullIfEmpty,
} from '../core/crm-ui.util';
import { CrmAuditPanelComponent } from './crm-audit-panel.component';
import { CrmFormSchemaComponent } from './crm-form-schema.component';

const TICKET_TABS = ['info', 'sla', 'csat', 'audit'];
const TICKET_STEPS = ['assign', 'status', 'close', 'send-csat', 'csat-response'];
const TICKET_PRIORITIES = Object.values(TicketPriority) as string[];
const TICKET_STATUSES = (Object.values(TicketStatus) as string[]).filter((value) => value !== TicketStatus.CLOSED);
const CSAT_CHANNELS = Object.values(CsatChannel) as string[];
const CSAT_SCORES = ['5', '4', '3', '2', '1'];

/**
 * Support ticket drawer (DES-UI §3 #12, §6.2): info/sla/csat/audit tabs,
 * assign/status/close actions, CSAT send and response capture.
 */
@Component({
  selector: 'app-crm-ticket-drawer',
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
  templateUrl: './crm-ticket-drawer.component.html',
})
export class CrmTicketDrawerComponent implements OnInit {
  private api = inject(CrmApiService);
  private i18n = inject(I18nService);
  private errors = inject(CrmErrorMapper);
  private permissions = inject(CrmPermissionService);
  private workingContext = inject(CrmWorkingContextService);

  ticketId = input<string>('');
  tab = input<string>('info');
  step = input<string>('');
  auditTab = input<string>('approval');
  canManage = input<boolean>(true);
  canAssign = input<boolean>(true);
  canClose = input<boolean>(true);
  canCsat = input<boolean>(true);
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
  readonly loaded = signal<CrmTicket | null>(null);
  readonly slaEvents = signal<CrmTicketSlaEvent[]>([]);
  readonly csatResponses = signal<CrmCsatResponse[]>([]);
  readonly localAuditTab = signal('approval');
  readonly account = signal<EntityPickerOption | null>(null);
  readonly assignee = signal<EntityPickerOption | null>(null);
  readonly subject = signal('');
  readonly description = signal('');
  readonly priority = signal<string>(TicketPriority.MEDIUM);
  readonly categoryCode = signal('');
  readonly serialNo = signal('');
  readonly assignDialogAssignee = signal<EntityPickerOption | null>(null);
  readonly assignNote = signal('');
  readonly statusTarget = signal<string>(TicketStatus.IN_PROGRESS);
  readonly statusNote = signal('');
  readonly resolutionNote = signal('');
  readonly csatChannel = signal<string>(CsatChannel.IN_APP);
  readonly csatTargetId = signal('');
  readonly csatScore = signal('5');
  readonly csatComment = signal('');
  readonly formPayload = signal<{ custom_fields_data: Record<string, unknown>; form_version: string }>({
    custom_fields_data: {},
    form_version: '',
  });

  readonly isEdit = computed(() => this.ticketId().trim().length > 0);
  readonly status = computed(() => (this.loaded()?.status ?? TicketStatus.NEW).toUpperCase());
  readonly isClosed = computed(() => this.status() === TicketStatus.CLOSED || this.status() === TicketStatus.CANCELLED);
  readonly editable = computed(
    () => this.canManage() && !this.busy() && !this.loading() && (!this.isEdit() || !this.isClosed()),
  );
  readonly formDisabled = computed(() => this.busy() || !this.editable());
  readonly canAssignNow = computed(() => this.isEdit() && this.canAssign() && !this.isClosed() && !this.busy());
  readonly canStatusNow = computed(() => this.isEdit() && this.canManage() && !this.isClosed() && !this.busy());
  readonly canCloseNow = computed(() => this.isEdit() && this.canClose() && !this.isClosed() && !this.busy());
  readonly canSendCsatNow = computed(() => this.isEdit() && this.canCsat() && !this.busy());
  readonly activeTab = computed(() => {
    const requested = this.tab();
    return TICKET_TABS.includes(requested) ? requested : 'info';
  });
  readonly actionStep = computed(() => {
    const raw = (this.step() || '').toLowerCase();
    return TICKET_STEPS.includes(raw) ? raw : '';
  });
  readonly activeAuditTab = computed(() => this.auditTab() || this.localAuditTab());
  readonly titleKey = computed(() =>
    this.isEdit() ? 'crm.ticket.drawer.title' : 'crm.ticket.drawer.title_create',
  );
  readonly tabs = computed<TabItem[]>(() => {
    if (!this.isEdit()) {
      return [];
    }
    return [
      { id: 'info', labelKey: 'crm.ticket.drawer.tab.info' },
      { id: 'sla', labelKey: 'crm.ticket.drawer.tab.sla' },
      { id: 'csat', labelKey: 'crm.ticket.drawer.tab.csat' },
      { id: 'audit', labelKey: 'crm.ticket.drawer.tab.audit' },
    ];
  });

  readonly priorityOptions: SelectOption[] = TICKET_PRIORITIES.map((value) => ({
    value,
    labelKey: `enum.crm.ticket_priority.${value.toLowerCase()}`,
  }));

  readonly statusOptions: SelectOption[] = TICKET_STATUSES.map((value) => ({
    value,
    labelKey: `enum.crm.ticket_status.${value.toLowerCase()}`,
  }));

  readonly channelOptions: SelectOption[] = CSAT_CHANNELS.map((value) => ({
    value,
    labelKey: `enum.crm.csat_channel.${value.toLowerCase()}`,
  }));

  readonly scoreOptions: SelectOption[] = CSAT_SCORES.map((value) => ({
    value,
    label: value,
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

  readonly employeeLoader = (query: string): Observable<EntityPickerOption[]> => {
    const q = query.trim().toLowerCase();
    const options = this.workingContext
      .employees()
      .filter((item) => !q || item.name.toLowerCase().includes(q) || item.code.toLowerCase().includes(q))
      .map((item) => ({
        id: item.id,
        code: item.code,
        name: item.name,
        inactive: item.inactive,
      }));
    return of(options);
  };

  ngOnInit(): void {
    this.workingContext.ensureOptions();
    if (this.isEdit()) {
      this.loadTicket();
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

  private loadTicket(): void {
    this.loading.set(true);
    this.loadErrorText.set('');
    this.api.getTicket(this.ticketId()).subscribe({
      next: (response) => {
        const ticket = response?.data ?? null;
        if (!ticket) {
          this.loadErrorText.set(this.i18n.t('crm.error.ticket_not_found'));
          this.loading.set(false);
          return;
        }
        this.applyTicket(ticket);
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
    this.loadTicket();
  }

  private applyTicket(ticket: CrmTicket): void {
    this.loaded.set(ticket);
    if (ticket.account_id) {
      this.account.set({
        id: ticket.account_id,
        code: '',
        name: ticket.account_display ?? this.i18n.t('crm.common.unavailable_option'),
      });
    } else {
      this.account.set(null);
    }
    if (ticket.assignee_employee_id) {
      this.assignee.set({
        id: ticket.assignee_employee_id,
        code: '',
        name: ticket.assignee_display ?? this.i18n.t('crm.common.unavailable_option'),
      });
    } else {
      this.assignee.set(null);
    }
    this.subject.set(ticket.subject ?? '');
    this.description.set(ticket.description ?? '');
    this.priority.set((ticket.priority ?? TicketPriority.MEDIUM) as TicketPriority);
    this.categoryCode.set(ticket.category_code ?? '');
    this.serialNo.set(ticket.serial_no ?? '');
    this.formPayload.set({
      custom_fields_data: (ticket.custom_fields_data ?? {}) as Record<string, unknown>,
      form_version: ticket.form_version ?? '',
    });
  }

  private loadTabData(tabOverride?: string): void {
    if (!this.isEdit()) {
      return;
    }
    const tab = tabOverride ?? this.activeTab();
    if (tab === 'sla') {
      this.subLoading.set(true);
      this.subError.set('');
      this.api.ticketSlaEvents(this.ticketId(), { page: 0, size: 100, sort: 'occurred_at', direction: 'desc' }).subscribe({
        next: (response) => {
          this.slaEvents.set(response?.data?.items ?? []);
          this.subLoading.set(false);
        },
        error: (error: ApiErrorResponse) => {
          this.slaEvents.set([]);
          this.subError.set(this.errors.map(error).message);
          this.subLoading.set(false);
        },
      });
      return;
    }
    if (tab === 'csat') {
      this.loadCsat();
    }
  }

  private loadCsat(): void {
    if (!this.isEdit()) {
      return;
    }
    this.subLoading.set(true);
    this.subError.set('');
    this.api.ticketCsat(this.ticketId()).subscribe({
      next: (response) => {
        this.csatResponses.set(response?.data?.items ?? []);
        this.subLoading.set(false);
      },
      error: (error: ApiErrorResponse) => {
        this.csatResponses.set([]);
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

  onAccountChange(option: EntityPickerOption | null): void {
    this.account.set(option);
    this.clearError('account_id');
  }

  onAssigneeChange(option: EntityPickerOption | null): void {
    this.assignee.set(option);
    this.clearError('assignee_employee_id');
  }

  onAssignDialogAssignee(option: EntityPickerOption | null): void {
    this.assignDialogAssignee.set(option);
    this.clearError('assignee_employee_id');
  }

  onFormPayload(payload: { custom_fields_data: Record<string, unknown>; form_version: string }): void {
    this.formPayload.set(payload);
  }

  onTabChange(tabId: string): void {
    if (!TICKET_TABS.includes(tabId)) {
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

  priorityLabel(value: unknown): string {
    const raw = String(value ?? '').toUpperCase();
    return raw ? crmEnumLabel(this.i18n, 'ticket_priority', raw) : '—';
  }

  statusLabel(value: unknown): string {
    const raw = String(value ?? '').toUpperCase();
    return raw ? crmEnumLabel(this.i18n, 'ticket_status', raw) : '—';
  }

  slaStateLabel(value: unknown): string {
    const raw = String(value ?? '').toUpperCase();
    return raw ? crmEnumLabel(this.i18n, 'sla_state', raw) : '—';
  }

  slaEventLabel(value: unknown): string {
    const raw = String(value ?? '').toUpperCase();
    return raw ? crmEnumLabel(this.i18n, 'sla_event_type', raw) : '—';
  }

  csatStatusLabel(value: unknown): string {
    const raw = String(value ?? '').toUpperCase();
    return raw ? crmEnumLabel(this.i18n, 'csat_status', raw) : '—';
  }

  csatChannelLabel(value: unknown): string {
    const raw = String(value ?? '').toUpperCase();
    return raw ? crmEnumLabel(this.i18n, 'csat_channel', raw) : '—';
  }

  statusVariant(): 'success' | 'warning' | 'danger' | 'info' | 'default' {
    return crmBadgeVariant(this.status());
  }

  slaVariant(value: unknown): 'success' | 'warning' | 'danger' | 'info' | 'default' {
    return crmBadgeVariant(value);
  }

  dateTimeText(value: unknown): string {
    return formatCrmDateTime(value) || '—';
  }

  pausedText(value: unknown): string {
    const seconds = Number(value ?? 0);
    if (!Number.isFinite(seconds) || seconds <= 0) {
      return '—';
    }
    return formatCrmNumber(Math.round(seconds / 60));
  }

  eventOccurredAt(event: CrmTicketSlaEvent): unknown {
    return event.occurred_at ?? event.happened_at ?? event.created_at;
  }

  eventNote(event: CrmTicketSlaEvent): string {
    if (event.note) {
      return event.note;
    }
    const detail = event.detail;
    if (detail && typeof detail === 'object') {
      const record = detail as Record<string, unknown>;
      const note = record['note'] ?? record['reason'] ?? record['message'];
      if (typeof note === 'string' && note.trim()) {
        return note.trim();
      }
    }
    return '';
  }

  csatOpen(item: CrmCsatResponse): boolean {
    const status = (item.status ?? '').toUpperCase();
    return status === CsatStatus.SENT || status === CsatStatus.PENDING;
  }

  save(): void {
    if (this.busy() || !this.editable()) {
      return;
    }
    const errors: Record<string, string> = {};
    if (!this.isEdit() && !this.account()) {
      errors['account_id'] = this.i18n.t('crm.ticket.drawer.error.account_required');
    }
    if (!this.subject().trim()) {
      errors['subject'] = this.i18n.t('crm.ticket.drawer.error.subject_required');
    }
    this.fieldErrors.set(errors);
    if (Object.keys(errors).length) {
      focusFirstCrmError(errors, [
        ['account_id', 'crm-ticket-drawer-field-account'],
        ['subject', 'crm-ticket-drawer-field-subject'],
      ]);
      return;
    }
    const formPayload = this.formPayload();
    const payload: Record<string, unknown> = {
      subject: this.subject().trim(),
      description: nullIfEmpty(this.description()),
      priority: this.priority(),
      category_code: nullIfEmpty(this.categoryCode()),
      serial_no: nullIfEmpty(this.serialNo()),
      custom_fields_data: formPayload.custom_fields_data,
      form_version: nullIfEmpty(formPayload.form_version),
    };
    this.busy.set(true);
    this.errorText.set('');
    if (this.isEdit()) {
      this.api.updateTicket(this.ticketId(), payload).subscribe({
        next: () => {
          this.busy.set(false);
          this.saved.emit({ messageKey: 'crm.success.ticket_updated', created: false, id: this.ticketId() });
        },
        error: (error: ApiErrorResponse) => this.applyApiError(error),
      });
      return;
    }
    payload['account_id'] = this.account()?.id ?? null;
    payload['assignee_employee_id'] = this.assignee()?.id ?? null;
    payload['idempotency_key'] = crmIdempotencyKey('crm-ticket-create');
    this.api.createTicket(payload).subscribe({
      next: (response) => {
        this.busy.set(false);
        this.saved.emit({
          messageKey: 'crm.success.ticket_created',
          created: true,
          createDrawer: 'ticket',
          id: response?.data?.id,
        });
      },
      error: (error: ApiErrorResponse) => this.applyApiError(error),
    });
  }

  requestAction(step: 'assign' | 'status' | 'close' | 'send-csat'): void {
    if (this.busy()) {
      return;
    }
    this.errorText.set('');
    this.fieldErrors.set({});
    if (step === 'assign') {
      this.assignDialogAssignee.set(this.assignee());
      this.assignNote.set('');
    }
    if (step === 'status') {
      this.statusTarget.set((this.status() === TicketStatus.NEW ? TicketStatus.OPEN : TicketStatus.IN_PROGRESS) as TicketStatus);
      this.statusNote.set('');
    }
    if (step === 'close') {
      this.resolutionNote.set('');
    }
    if (step === 'send-csat') {
      this.csatChannel.set(CsatChannel.IN_APP);
    }
    this.stepChange.emit(step);
  }

  startCsatResponse(item: CrmCsatResponse): void {
    if (!item.id || this.busy()) {
      return;
    }
    this.csatTargetId.set(item.id);
    this.csatScore.set('5');
    this.csatComment.set('');
    this.csatChannel.set((item.channel ?? CsatChannel.PHONE) as CsatChannel);
    this.stepChange.emit('csat-response');
  }

  cancelAction(): void {
    this.stepChange.emit('');
  }

  assignTicket(): void {
    if (!this.canAssignNow()) {
      return;
    }
    const target = this.assignDialogAssignee();
    if (!target) {
      this.fieldErrors.set({ assignee_employee_id: this.i18n.t('crm.ticket.drawer.error.assignee_required') });
      focusFirstCrmError({ assignee_employee_id: '1' }, [['assignee_employee_id', 'crm-ticket-drawer-field-assign-assignee']]);
      return;
    }
    this.runAction(
      this.api.assignTicket(this.ticketId(), {
        assignee_employee_id: target.id,
        note: nullIfEmpty(this.assignNote()),
      }),
      'crm.success.ticket_assigned',
    );
  }

  changeStatus(): void {
    if (!this.canStatusNow()) {
      return;
    }
    if (!this.statusTarget()) {
      this.fieldErrors.set({ status: this.i18n.t('crm.ticket.drawer.error.status_required') });
      return;
    }
    this.runAction(
      this.api.changeTicketStatus(this.ticketId(), {
        status: this.statusTarget(),
        note: nullIfEmpty(this.statusNote()),
      }),
      'crm.success.ticket_status_changed',
    );
  }

  closeTicket(): void {
    if (!this.canCloseNow()) {
      return;
    }
    const note = this.resolutionNote().trim();
    if (!note) {
      this.fieldErrors.set({ resolution_note: this.i18n.t('crm.ticket.drawer.error.resolution_required') });
      focusFirstCrmError({ resolution_note: '1' }, [['resolution_note', 'crm-ticket-drawer-field-resolution-note']]);
      return;
    }
    this.runAction(
      this.api.closeTicket(this.ticketId(), { resolution_note: note }),
      'crm.success.ticket_closed',
    );
  }

  sendCsat(): void {
    if (!this.canSendCsatNow()) {
      return;
    }
    this.runAction(
      this.api.sendTicketCsat(this.ticketId(), { channel: this.csatChannel() }),
      'crm.success.csat_sent',
      'csat',
    );
  }

  submitCsat(): void {
    if (!this.canCsat() || this.busy() || !this.csatTargetId()) {
      return;
    }
    const score = Number(this.csatScore());
    if (!Number.isInteger(score) || score < 1 || score > 5) {
      this.fieldErrors.set({ score: this.i18n.t('crm.ticket.drawer.error.csat_score_invalid') });
      return;
    }
    this.busy.set(true);
    this.errorText.set('');
    this.api
      .submitCsatResponse(this.csatTargetId(), {
        score,
        comment: nullIfEmpty(this.csatComment()),
        channel: this.csatChannel(),
      })
      .subscribe({
        next: () => {
          this.busy.set(false);
          this.stepChange.emit('');
          this.csatTargetId.set('');
          this.toast('crm.success.csat_recorded');
          this.loadTicket();
          this.loadCsat();
        },
        error: (error: ApiErrorResponse) => {
          this.busy.set(false);
          this.applyApiError(error);
        },
      });
  }

  private runAction(observable: Observable<unknown>, messageKey: string, reloadTab?: string): void {
    this.busy.set(true);
    this.errorText.set('');
    observable.subscribe({
      next: () => {
        this.busy.set(false);
        this.stepChange.emit('');
        this.toast(messageKey);
        this.loadTicket();
        if (reloadTab) {
          this.loadTabData(reloadTab);
        }
      },
      error: (error: ApiErrorResponse) => {
        this.busy.set(false);
        this.applyApiError(error);
      },
    });
  }

  private toast(messageKey: string): void {
    this.saved.emit({ messageKey, created: false, id: this.ticketId(), keepOpen: true });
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
        ['account_id', 'crm-ticket-drawer-field-account'],
        ['subject', 'crm-ticket-drawer-field-subject'],
        ['assignee_employee_id', 'crm-ticket-drawer-field-assign-assignee'],
        ['resolution_note', 'crm-ticket-drawer-field-resolution-note'],
      ]);
      return;
    }
    this.errorText.set(mapped.message);
  }
}
