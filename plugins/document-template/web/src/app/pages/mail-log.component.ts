import { CommonModule } from '@angular/common';
import { Component, OnInit, computed, inject, signal } from '@angular/core';
import {
  BadgeComponent,
  ColorVariant,
  ContextMenuComponent,
  ContextMenuItem,
  DrawerComponent,
  IconComponent,
  PaginationComponent,
  SelectOption,
  SharpButtonComponent,
  SharpSelectComponent,
  TableColumn,
  TableComponent,
  TableColumnsComponent,
  TranslatePipe,
} from '@shared';
import { EMAIL_DELIVERY_STATUSES, EmailLog } from '../models/doctpl.model';
import { DoctplRouteService } from '../services/doctpl-route.service';
import { DoctplService } from '../services/doctpl.service';
import { DoctplUiService } from '../services/doctpl-ui.service';

const PREFS_KEY = 'doctpl.table.emails.prefs';

@Component({
  selector: 'app-doctpl-mail-log',
  standalone: true,
  imports: [
    CommonModule, TranslatePipe, BadgeComponent, DrawerComponent, IconComponent,
    PaginationComponent, SharpButtonComponent, SharpSelectComponent, TableComponent,
    TableColumnsComponent, ContextMenuComponent,
  ],
  templateUrl: './mail-log.component.html',
})
export class MailLogComponent implements OnInit {
  private api = inject(DoctplService);
  private nav = inject(DoctplRouteService);
  private ui = inject(DoctplUiService);

  readonly columns: TableColumn[] = [
    { key: 'to_addresses', labelKey: 'doctpl.table.recipients', width: '20%' },
    { key: 'subject', labelKey: 'doctpl.table.subject', width: '26%' },
    { key: 'trigger_mode', labelKey: 'doctpl.table.trigger', width: '9%' },
    { key: 'status', labelKey: 'doctpl.table.status', width: '10%' },
    { key: 'retry_count', labelKey: 'doctpl.table.retry', width: '7%' },
    { key: 'provider_message_id', labelKey: 'doctpl.table.providerId', width: '14%', mono: true },
    { key: 'sent_at', labelKey: 'doctpl.table.sentAt', width: '14%' },
  ];

  readonly rows = signal<EmailLog[]>([]);
  readonly total = signal(0);
  readonly loading = signal(false);
  readonly page = signal(0);
  readonly size = signal(20);
  readonly status = signal('');
  readonly triggerMode = signal('');
  readonly order = signal<string[]>([]);
  readonly hidden = signal<string[]>([]);
  readonly selected = signal<EmailLog | null>(null);
  readonly detailOpen = signal(false);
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
  readonly totalPages = computed(() => this.size() > 0 ? Math.ceil(this.total() / this.size()) : 0);
  readonly columnOptions = this.columns.map((column) => ({ key: column.key, labelKey: column.labelKey }));
  readonly visibleColumns = computed(() => {
    const order = this.order().length ? this.order() : this.columns.map((column) => column.key);
    return order.map((key) => this.columns.find((column) => column.key === key))
      .filter((column): column is TableColumn => !!column && !this.hidden().includes(column.key));
  });

  ngOnInit(): void {
    try {
      const raw = localStorage.getItem(PREFS_KEY);
      if (raw) {
        const prefs = JSON.parse(raw);
        this.order.set(prefs.order ?? []);
        this.hidden.set(prefs.hidden ?? []);
      }
    } catch {
      // ignore malformed prefs
    }
    const query = this.nav.query();
    this.page.set(Number(query.get('page') ?? 0) || 0);
    this.size.set(Number(query.get('size') ?? 20) || 20);
    this.status.set(query.get('status') ?? '');
    this.triggerMode.set(query.get('triggerMode') ?? '');
    this.load();
  }

  load(): void {
    this.loading.set(true);
    this.api.listEmails({ page: this.page(), size: this.size(), status: this.status(), trigger_mode: this.triggerMode() })
      .subscribe({
        next: (response) => {
          this.loading.set(false);
          this.rows.set(response.data?.items ?? []);
          this.total.set(response.data?.total_items ?? 0);
        },
        error: (error) => {
          this.loading.set(false);
          this.error.set(error?.code ?? 'doctpl.error.load');
        },
      });
  }

  patchQuery(): void {
    this.nav.patchQuery({
      page: this.page(), size: this.size(), status: this.status() || null,
      triggerMode: this.triggerMode() || null,
    }, '/apps/document-template/emails');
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

  onOrder(order: string[]): void {
    this.order.set(order);
    this.persist();
  }

  onHidden(hidden: string[]): void {
    this.hidden.set(hidden);
    this.persist();
  }

  private persist(): void {
    localStorage.setItem(PREFS_KEY, JSON.stringify({ order: this.order(), hidden: this.hidden() }));
  }

  openDetail(row: EmailLog): void {
    this.selected.set(row);
    this.detailOpen.set(true);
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

  contextItems = (row: EmailLog): ContextMenuItem[] => [
    { id: 'detail', labelKey: 'doctpl.context.viewEmail', icon: 'mail', action: () => this.openDetail(row) },
    { id: 'resend', labelKey: 'doctpl.context.resend', icon: 'send', action: () => this.resend(row) },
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
    return (row.to_addresses ?? []).join(', ');
  }

  cellValue(row: EmailLog, key: string): string {
    const value = (row as unknown as Record<string, unknown>)[key];
    if (value == null || value === '') return '—';
    if (key === 'sent_at') return new Date(String(value)).toLocaleString();
    return String(value);
  }

  formatDate(value: string | null | undefined): string {
    return value ? new Date(value).toLocaleString() : '—';
  }
}
