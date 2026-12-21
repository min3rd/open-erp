import { CommonModule } from '@angular/common';
import { Component, OnInit, computed, inject, signal } from '@angular/core';
import {
  BadgeComponent,
  ColorVariant,
  ContextMenuComponent,
  ContextMenuItem,
  DrawerComponent,
  FilterFieldComponent,
  FilterToolbarComponent,
  FormActionsComponent,
  I18nService,
  IconComponent,
  PageHeaderComponent,
  PaginationComponent,
  SelectOption,
  SharpButtonComponent,
  SharpInputComponent,
  SharpSelectComponent,
  TableColumn,
  TableComponent,
  TableColumnsComponent,
  TranslatePipe
} from '@shared';
import { EMAIL_DELIVERY_STATUSES, EmailLog } from '../models/doctpl.model';
import { DoctplErrorPipe, DoctplLabelPipe } from '../pipes/doctpl-label.pipe';
import { DoctplRouteService } from '../services/doctpl-route.service';
import { DoctplService } from '../services/doctpl.service';
import { DoctplUiService } from '../services/doctpl-ui.service';
import { maskId } from '../services/doctpl-display.util';

const PREFS_KEY = 'openerp.doctpl.table.emails.prefs';

@Component({
  selector: 'app-doctpl-mail-log',
  standalone: true,
  imports: [
    CommonModule, TranslatePipe, DoctplLabelPipe, DoctplErrorPipe, BadgeComponent,
    DrawerComponent, FilterFieldComponent, FilterToolbarComponent, FormActionsComponent,
    IconComponent, PageHeaderComponent, PaginationComponent, SharpButtonComponent,
    SharpInputComponent, SharpSelectComponent, TableComponent, TableColumnsComponent, ContextMenuComponent,
  ],
  templateUrl: './mail-log.component.html',
})
export class MailLogComponent implements OnInit {
  private api = inject(DoctplService);
  private nav = inject(DoctplRouteService);
  readonly ui = inject(DoctplUiService);
  private i18n = inject(I18nService);

  readonly columns: TableColumn[] = [
    { key: 'to_addresses', labelKey: 'doctpl.table.recipients', width: '20%' },
    { key: 'subject', labelKey: 'doctpl.table.subject', width: '26%' },
    { key: 'trigger_mode', labelKey: 'doctpl.table.trigger', width: '9%' },
    { key: 'status', labelKey: 'doctpl.table.status', width: '10%' },
    { key: 'retry_count', labelKey: 'doctpl.table.retry', width: '7%' },
    { key: 'provider_message_id', labelKey: 'doctpl.table.providerId', width: '14%', mono: true },
    { key: 'sent_at', labelKey: 'doctpl.table.sentAt', width: '14%', sortable: true },
    { key: 'actions', labelKey: 'COMMON_ACTIONS', align: 'right', width: '6%' },
  ];

  readonly rows = signal<EmailLog[]>([]);
  readonly total = signal(0);
  readonly loading = signal(false);
  readonly page = signal(0);
  readonly size = signal(100);
  readonly status = signal('');
  readonly triggerMode = signal('');
  readonly search = signal('');
  readonly sortField = signal('sent_at');
  readonly sortDirection = signal<'asc' | 'desc'>('desc');
  readonly order = signal<string[]>([]);
  readonly hidden = signal<string[]>([]);
  readonly selected = signal<EmailLog | null>(null);
  readonly error = signal('');

  readonly statusOptions: SelectOption[] = [
    { value: '', labelKey: 'COMMON_ALL' },
    ...EMAIL_DELIVERY_STATUSES.map((status) => ({ value: status, labelKey: `enum.doctpl_email_status.${status}` })),
  ];
  readonly triggerOptions: SelectOption[] = [
    { value: '', labelKey: 'COMMON_ALL' },
    { value: 'MANUAL', labelKey: 'enum.doctpl_trigger.MANUAL' },
    { value: 'WORKFLOW_AUTO', labelKey: 'enum.doctpl_trigger.WORKFLOW_AUTO' },
    { value: 'RESEND', labelKey: 'enum.doctpl_trigger.RESEND' },
  ];

  readonly pageSizeOptions = [20, 50, 100, 200];
  readonly pageSizeSelectOptions: SelectOption[] = this.pageSizeOptions.map((option) => ({ value: String(option), label: String(option) }));
  readonly totalPages = computed(() => this.size() > 0 ? Math.ceil(this.total() / this.size()) : 0);
  readonly columnOptions = this.columns.map((column) => ({ key: column.key, labelKey: column.labelKey }));
  readonly visibleColumns = computed(() => {
    const order = this.order().length ? this.order() : this.columns.map((column) => column.key);
    return order.map((key) => this.columns.find((column) => column.key === key))
      .filter((column): column is TableColumn => !!column && !this.hidden().includes(column.key));
  });
  readonly filteredRows = computed(() => {
    const term = this.search().trim().toLowerCase();
    if (!term) return this.rows();
    return this.rows().filter((row) =>
      (row.to_addresses ?? []).join(' ').toLowerCase().includes(term)
      || (row.subject ?? '').toLowerCase().includes(term));
  });
  readonly detailOpen = computed(() => this.nav.query().get('drawer') === 'email');

  ngOnInit(): void {
    try {
      const raw = localStorage.getItem(PREFS_KEY);
      if (raw) {
        const prefs = JSON.parse(raw);
        this.order.set(prefs.order ?? []);
        this.hidden.set(prefs.hidden ?? this.defaultHidden());
      }
    } catch {
      // ignore malformed prefs
    }
    const query = this.nav.query();
    this.page.set(Number(query.get('page') ?? 0) || 0);
    this.size.set(Number(query.get('size') ?? 100) || 100);
    this.status.set(query.get('status') ?? '');
    this.triggerMode.set(query.get('triggerMode') ?? '');
    this.search.set(query.get('q') ?? '');
    this.sortField.set(query.get('sort') ?? 'sent_at');
    this.sortDirection.set((query.get('dir') as 'asc' | 'desc') ?? 'desc');
    this.load();
  }

  load(): void {
    this.loading.set(true);
    this.api.listEmails({ page: this.page(), size: this.size(), status: this.status(), trigger_mode: this.triggerMode(), q: this.search() })
      .subscribe({
        next: (response) => {
          this.loading.set(false);
          this.rows.set(this.sortRows(response.data?.items ?? []));
          this.total.set(response.data?.total_items ?? 0);
          this.restoreDrawer();
        },
        error: (error) => {
          this.loading.set(false);
          this.error.set(error?.code ?? 'doctpl.error.load');
        },
      });
  }

  private sortRows(items: EmailLog[]): EmailLog[] {
    const field = this.sortField();
    const direction = this.sortDirection();
    return [...items].sort((left, right) => {
      const a = (left as unknown as Record<string, unknown>)[field];
      const b = (right as unknown as Record<string, unknown>)[field];
      const compare = String(a ?? '').localeCompare(String(b ?? ''), undefined, { numeric: true });
      return direction === 'asc' ? compare : -compare;
    });
  }

  private restoreDrawer(): void {
    const emailLogId = this.nav.query().get('emailLogId');
    if (!this.detailOpen() || !emailLogId) {
      return;
    }
    const row = this.rows().find((item) => item.email_log_id === emailLogId);
    if (row) {
      this.selected.set(row);
    }
  }

  patchQuery(patch: Record<string, string | number | null> = {}): void {
    this.nav.patchQuery({
      page: this.page(), size: this.size(), status: this.status() || null,
      triggerMode: this.triggerMode() || null, q: this.search() || null,
      sort: this.sortField(), dir: this.sortDirection(),
      ...patch,
    }, '/emails');
  }

  onStatus(value: string): void {
    this.status.set(value);
    this.page.set(0);
    this.patchQuery();
    this.load();
  }

  onTrigger(value: string): void {
    this.triggerMode.set(value);
    this.page.set(0);
    this.patchQuery();
    this.load();
  }

  onSearch(value: string): void {
    this.search.set(value);
  }

  onSearchCommit(): void {
    this.page.set(0);
    this.patchQuery();
    this.load();
  }

  onPage(page: number): void {
    this.page.set(page);
    this.patchQuery();
    this.load();
  }

  onSize(size: number): void {
    this.size.set(size);
    this.page.set(0);
    this.patchQuery();
    this.load();
  }

  onSort(change: { field: string; direction: 'asc' | 'desc' }): void {
    this.sortField.set(change.field);
    this.sortDirection.set(change.direction);
    this.rows.set(this.sortRows(this.rows()));
    this.patchQuery();
  }

  onOrder(order: string[]): void {
    this.order.set(order);
    this.persist();
  }

  onHidden(hidden: string[]): void {
    this.hidden.set(hidden);
    this.persist();
  }

  private defaultHidden(): string[] {
    return typeof window !== 'undefined' && window.innerWidth < 768
      ? ['provider_message_id', 'retry_count', 'sent_at']
      : [];
  }

  private persist(): void {
    localStorage.setItem(PREFS_KEY, JSON.stringify({ order: this.order(), hidden: this.hidden() }));
  }

  openDetail(row: EmailLog): void {
    this.selected.set(row);
    this.nav.patchQuery({ drawer: 'email', emailLogId: row.email_log_id }, '/emails');
  }

  closeDrawer(): void {
    this.nav.patchQuery({ drawer: null, emailLogId: null }, '/emails');
  }

  resend(row: EmailLog): void {
    this.api.resendEmail(row.email_log_id).subscribe({
      next: () => {
        this.ui.success('doctpl.toast.resent');
        this.load();
      },
      error: (error) => this.ui.error(error?.code ?? 'doctpl.error.save'),
    });
  }

  filterByCell(row: EmailLog): void {
    this.onSearch(row.subject ?? '');
    this.onSearchCommit();
  }

  contextItems = (row: EmailLog): ContextMenuItem[] => [
    { id: 'doctpl-emails-context-detail', labelKey: 'doctpl.context.viewEmail', icon: 'mail', action: () => this.openDetail(row) },
    { id: 'doctpl-emails-context-resend', labelKey: 'doctpl.context.resend', icon: 'send', action: () => this.resend(row) },
    { id: 'doctpl-emails-context-filter', labelKey: 'doctpl.context.filterByCell', icon: 'filter', action: () => this.filterByCell(row) },
    { id: 'doctpl-emails-context-sort', labelKey: 'doctpl.context.sortByColumn', icon: 'columns', action: () => this.onSort({ field: 'sent_at', direction: this.sortDirection() === 'asc' ? 'desc' : 'asc' }) },
  ];

  rowActions(row: EmailLog): void {
    this.openDetail(row);
  }

  statusVariant(status: string): ColorVariant {
    switch (status) {
      case 'DELIVERED': return ColorVariant.SUCCESS;
      case 'SENT': return ColorVariant.INFO;
      case 'FAILED':
      case 'BOUNCED':
      case 'COMPLAINT': return ColorVariant.DANGER;
      case 'QUEUED':
      case 'SENDING': return ColorVariant.WARNING;
      default: return ColorVariant.DEFAULT;
    }
  }

  recipients(row: EmailLog): string {
    const values = row.to_addresses ?? [];
    return values.length ? values.join(', ') : this.i18n.t('doctpl.common.none');
  }

  providerMessage(row: EmailLog): string {
    return maskId(row.provider_message_id ?? '', 10);
  }

  cellValue(row: EmailLog, key: string): string {
    const value = (row as unknown as Record<string, unknown>)[key];
    if (value == null || value === '') return this.i18n.t('doctpl.common.none');
    if (key === 'sent_at') return this.formatDate(String(value));
    return String(value);
  }

  formatDate(value: string | null | undefined): string {
    return value ? new Date(value).toLocaleString() : this.i18n.t('doctpl.common.none');
  }
}
