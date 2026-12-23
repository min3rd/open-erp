import {
  ChangeDetectionStrategy,
  Component,
  DestroyRef,
  OnInit,
  computed,
  effect,
  inject,
  signal,
} from '@angular/core';
import { CommonModule } from '@angular/common';
import { ActivatedRoute } from '@angular/router';
import { Observable } from 'rxjs';
import {
  ApiErrorResponse,
  ApiResponse,
  ContextMenuItem,
  PagedData,
  SelectOption,
  SharpButtonComponent,
  SkeletonComponent,
  TranslatePipe,
} from '@shared';
import {
  ActivityType,
  ReceivableEntryType,
  SalesOrderStatus,
  TicketPriority,
  TicketStatus,
} from '@shared/enums/crm.enum';
import { CrmApiService, CrmQueryValue } from '../core/crm-api.service';
import { CrmDataViewComponent } from '../components/crm-data-view.component';
import { CrmErrorMapper } from '../core/crm-error.mapper';
import { CrmColumn, CrmFilterDef, CrmFilterValues } from '../core/crm-list-config';
import { CrmListStateService, CrmStatePatch } from '../core/crm-list-state.service';
import { enumOptions } from '../core/crm-screen-configs';
import { CrmCustomerDetailService } from '../core/crm-customer-detail.service';
import {
  CrmActivity,
  CrmContact,
  CrmOrderSummary,
  CrmReceivableLedgerEntry,
  CrmReceivableSummary,
  CrmTicketSummary,
} from '../core/crm.model';
import {
  crmAgingBucketRows,
  formatCrmDateOnly,
  formatCrmNumber,
} from '../core/crm-display.util';
import { copyCrmText } from '../core/crm-ui.util';

export type CrmCustomerSubKind = 'orders' | 'tickets' | 'contacts' | 'activities' | 'debt';

const SUB_KINDS: CrmCustomerSubKind[] = ['orders', 'tickets', 'contacts', 'activities', 'debt'];
const SIZE_VALUES = [20, 50, 100, 200];

const COLUMNS: Record<CrmCustomerSubKind, CrmColumn[]> = {
  orders: [
    { key: 'order_no', labelKey: 'crm.order.table.col.no', cellType: 'code', sortable: true, width: '8rem' },
    { key: 'status', labelKey: 'crm.order.table.col.status', cellType: 'badge', enumPrefix: 'sales_order_status', width: '9rem' },
    { key: 'grand_total', labelKey: 'crm.order.table.col.grand_total', cellType: 'number', align: 'right', sortable: true, width: '8rem' },
    { key: 'currency_code', labelKey: 'crm.order.table.col.currency', width: '5rem' },
    { key: 'expected_delivery_date', labelKey: 'crm.order.table.col.expected_delivery', cellType: 'dateOnly', sortable: true, width: '7rem' },
    { key: 'created_at', labelKey: 'crm.order.table.col.created_at', cellType: 'date', sortable: true, width: '8rem' },
  ],
  tickets: [
    { key: 'ticket_code', labelKey: 'crm.ticket.table.col.code', cellType: 'code', sortable: true, width: '8rem' },
    { key: 'subject', labelKey: 'crm.ticket.table.col.subject' },
    { key: 'priority', labelKey: 'crm.ticket.table.col.priority', cellType: 'badge', enumPrefix: 'ticket_priority', width: '6rem' },
    { key: 'status', labelKey: 'crm.ticket.table.col.status', cellType: 'badge', enumPrefix: 'ticket_status', width: '8rem' },
    { key: 'sla_state', labelKey: 'crm.ticket.table.col.sla_state', cellType: 'badge', enumPrefix: 'sla_state', width: '7rem' },
    { key: 'assignee_display', labelKey: 'crm.ticket.table.col.assignee' },
    { key: 'created_at', labelKey: 'crm.ticket.table.col.created_at', cellType: 'date', sortable: true, width: '8rem' },
  ],
  contacts: [
    { key: 'full_name', labelKey: 'crm.contact.table.col.name', sortable: true },
    { key: 'title', labelKey: 'crm.contact.table.col.title' },
    { key: 'phone', labelKey: 'crm.contact.table.col.phone' },
    { key: 'email', labelKey: 'crm.contact.table.col.email' },
    { key: 'role', labelKey: 'crm.contact.table.col.role', cellType: 'enum', enumPrefix: 'contact_role', width: '7rem' },
    { key: 'is_active', labelKey: 'crm.contact.table.col.active', cellType: 'bool', width: '5rem' },
    { key: 'created_at', labelKey: 'crm.contact.table.col.created_at', cellType: 'date', sortable: true, width: '8rem' },
  ],
  activities: [
    { key: 'happened_at', labelKey: 'crm.activity.table.col.happened_at', cellType: 'date', sortable: true, width: '8rem' },
    { key: 'activity_type', labelKey: 'crm.activity.table.col.type', cellType: 'badge', enumPrefix: 'activity_type', width: '7rem' },
    { key: 'subject', labelKey: 'crm.activity.table.col.subject' },
    { key: 'owner_display', labelKey: 'crm.activity.table.col.owner' },
    { key: 'content', labelKey: 'crm.activity.table.col.content' },
  ],
  debt: [
    { key: 'entry_date', labelKey: 'crm.receivable.table.col.entry_date', cellType: 'dateOnly', sortable: true, width: '7rem' },
    { key: 'entry_type', labelKey: 'crm.receivable.table.col.entry_type', cellType: 'badge', enumPrefix: 'receivable_entry_type', width: '9rem' },
    { key: 'due_date', labelKey: 'crm.receivable.table.col.due_date', cellType: 'dateOnly', width: '7rem' },
    { key: 'debit_amount', labelKey: 'crm.receivable.table.col.debit', cellType: 'number', align: 'right', width: '8rem' },
    { key: 'credit_amount', labelKey: 'crm.receivable.table.col.credit', cellType: 'number', align: 'right', width: '8rem' },
    { key: 'description', labelKey: 'crm.receivable.table.col.description' },
    { key: 'created_at', labelKey: 'crm.receivable.table.col.created_at', cellType: 'date', width: '8rem' },
  ],
};

const SORT_ALLOWLIST: Record<CrmCustomerSubKind, string[]> = {
  orders: ['created_at', 'order_no', 'grand_total', 'expected_delivery_date'],
  tickets: ['created_at', 'ticket_code', 'priority', 'resolution_due_at'],
  contacts: ['full_name', 'created_at'],
  activities: ['happened_at', 'created_at'],
  debt: ['entry_date', 'created_at'],
};

const DEFAULT_SORT: Record<CrmCustomerSubKind, { field: string; direction: 'asc' | 'desc' }> = {
  orders: { field: 'created_at', direction: 'desc' },
  tickets: { field: 'created_at', direction: 'desc' },
  contacts: { field: 'full_name', direction: 'asc' },
  activities: { field: 'happened_at', direction: 'desc' },
  debt: { field: 'entry_date', direction: 'desc' },
};

function buildFilters(kind: CrmCustomerSubKind): CrmFilterDef[] {
  const q: CrmFilterDef = {
    key: 'q',
    type: 'text',
    labelKey: 'COMMON_SEARCH',
    placeholderKey: 'crm.common.search_placeholder',
    controlId: `crm-customer-${kind}-filter-search`,
  };
  switch (kind) {
    case 'orders':
      return [
        q,
        {
          key: 'status',
          type: 'select',
          labelKey: 'crm.order.filter.status',
          options: enumOptions(Object.values(SalesOrderStatus), 'sales_order_status'),
          controlId: 'crm-customer-orders-filter-status',
        },
      ];
    case 'tickets':
      return [
        q,
        {
          key: 'status',
          type: 'select',
          labelKey: 'crm.ticket.filter.status',
          options: enumOptions(Object.values(TicketStatus), 'ticket_status'),
          controlId: 'crm-customer-tickets-filter-status',
        },
        {
          key: 'priority',
          type: 'select',
          labelKey: 'crm.ticket.filter.priority',
          options: enumOptions(Object.values(TicketPriority), 'ticket_priority'),
          controlId: 'crm-customer-tickets-filter-priority',
        },
      ];
    case 'contacts':
      return [q];
    case 'activities':
      return [
        {
          key: 'activityType',
          type: 'select',
          labelKey: 'crm.activity.filter.type',
          options: enumOptions(Object.values(ActivityType), 'activity_type'),
          controlId: 'crm-customer-activities-filter-type',
        },
        {
          key: 'from',
          type: 'date',
          labelKey: 'crm.activity.filter.from',
          controlId: 'crm-customer-activities-filter-date',
        },
        {
          key: 'to',
          type: 'date',
          labelKey: 'crm.activity.filter.to',
          controlId: 'crm-customer-activities-filter-to',
        },
      ];
    case 'debt':
      return [
        {
          key: 'entryType',
          type: 'select',
          labelKey: 'crm.receivable.filter.entry_type',
          options: enumOptions(Object.values(ReceivableEntryType), 'receivable_entry_type'),
          controlId: 'crm-customer-debt-filter-entry-type',
        },
        {
          key: 'from',
          type: 'date',
          labelKey: 'crm.receivable.filter.from',
          controlId: 'crm-customer-debt-filter-date',
        },
        {
          key: 'to',
          type: 'date',
          labelKey: 'crm.receivable.filter.to',
          controlId: 'crm-customer-debt-filter-to',
        },
      ];
    default:
      return [q];
  }
}

/**
 * Customer 360 child-tab data view (orders / debt / tickets / contacts /
 * activities). Reuses the shared CRM data view without its page header so the
 * screen keeps exactly one `<h1>`.
 */
@Component({
  selector: 'app-crm-customer-sublist-tab',
  standalone: true,
  imports: [CommonModule, CrmDataViewComponent, SharpButtonComponent, SkeletonComponent, TranslatePipe],
  providers: [CrmListStateService],
  changeDetection: ChangeDetectionStrategy.OnPush,
  templateUrl: './crm-customer-sublist-tab.component.html',
  host: { class: 'flex min-h-0 min-w-0 flex-1 flex-col' },
})
export class CrmCustomerSublistTabComponent implements OnInit {
  private route = inject(ActivatedRoute);
  private destroyRef = inject(DestroyRef);
  private api = inject(CrmApiService);
  private errors = inject(CrmErrorMapper);
  readonly state = inject(CrmListStateService);
  readonly detail = inject(CrmCustomerDetailService);

  readonly kind = signal<CrmCustomerSubKind>('orders');
  readonly rows = signal<unknown[]>([]);
  readonly loading = signal(false);
  readonly errorText = signal('');
  readonly totalItems = signal(0);
  readonly totalPages = signal(0);
  readonly refreshTick = signal(0);

  readonly summary = signal<CrmReceivableSummary | null>(null);
  readonly summaryLoading = signal(false);
  readonly summaryError = signal('');

  private lastLoadKey = '';
  private filterTimer?: ReturnType<typeof setTimeout>;

  readonly accountId = computed(() => this.detail.accountId());
  readonly entityPrefix = computed(() => `crm-customer-${this.kind()}`);
  readonly headerPrefix = computed(() => `crm-customer-${this.kind()}`);
  readonly rootId = computed(() => `crm-customer-detail-${this.kind()}`);
  readonly titleKey = computed(() => `crm.customer.detail.tab.${this.kind()}`);
  readonly emptyKey = computed(() => `crm.customer.detail.${this.kind()}.empty`);
  readonly columns = computed<CrmColumn[]>(() => COLUMNS[this.kind()]);
  readonly filters = computed<CrmFilterDef[]>(() => buildFilters(this.kind()));
  readonly sortAllowlist = computed(() => SORT_ALLOWLIST[this.kind()]);
  readonly defaultSort = computed(() => DEFAULT_SORT[this.kind()]);

  readonly columnDefaults = computed(() => this.columns().map((column) => column.key));
  readonly columnPrefs = computed(() => this.state.readColumns(this.columnDefaults()));
  readonly columnOrder = computed(() => this.columnPrefs().order);
  readonly hiddenColumns = computed(() => this.columnPrefs().hidden);

  readonly page = computed(() => {
    const value = this.state.getNumber('page', 0);
    return Number.isInteger(value) && value >= 0 ? value : 0;
  });
  readonly size = computed(() => {
    const value = this.state.getNumber('size', 100);
    return SIZE_VALUES.includes(value) ? value : 100;
  });
  readonly sortField = computed(() => {
    const raw = this.state.get('sort');
    return raw && this.sortAllowlist().includes(raw) ? raw : this.defaultSort().field;
  });
  readonly sortDirection = computed<'asc' | 'desc'>(() => {
    const raw = this.state.get('direction');
    return raw === 'asc' || raw === 'desc' ? raw : this.defaultSort().direction;
  });
  readonly filtersOpen = computed(() => this.state.get('filters') === '1');

  readonly filterValues = computed<CrmFilterValues>(() => {
    const values: CrmFilterValues = {};
    for (const filter of this.filters()) {
      values[filter.key] = this.state.get(filter.key) ?? '';
    }
    return values;
  });

  readonly filterOptions = computed<Record<string, SelectOption[]>>(() => ({}));

  readonly contextMenuResolver = computed(
    () => (row: any, _index: number): ContextMenuItem[] => this.buildContextMenu(row),
  );

  readonly rowKeyFn = (row: any): string => String(row?.id ?? '');

  readonly summaryBuckets = computed(() => {
    const summary = this.summary();
    if (!summary) {
      return [];
    }
    return crmAgingBucketRows(summary as unknown as Record<string, unknown>);
  });

  readonly listLoadKey = computed(() => {
    const filterPart = this.filters()
      .map((filter) => `${filter.key}=${this.state.get(filter.key)}`)
      .join('&');
    return [
      this.kind(),
      this.accountId(),
      this.page(),
      this.size(),
      this.sortField(),
      this.sortDirection(),
      filterPart,
      this.refreshTick(),
      this.detail.reloadTick(),
    ].join('|');
  });

  constructor() {
    effect(() => {
      const key = this.listLoadKey();
      if (!this.accountId()) {
        return;
      }
      if (key === this.lastLoadKey) {
        return;
      }
      this.loadList(key);
    });

    effect(() => {
      const kind = this.kind();
      const id = this.accountId();
      const tick = this.detail.reloadTick();
      if (kind !== 'debt' || !id) {
        return;
      }
      void tick;
      this.loadSummary(id);
    });
  }

  ngOnInit(): void {
    const fromData = String(this.route.snapshot.data?.['tab'] ?? '').trim() as CrmCustomerSubKind;
    const segments = this.route.snapshot.url.map((segment) => segment.path);
    const fallback = (segments[segments.length - 1] ?? 'orders') as CrmCustomerSubKind;
    const kind = SUB_KINDS.includes(fromData) ? fromData : SUB_KINDS.includes(fallback) ? fallback : 'orders';
    this.kind.set(kind);
    const id = this.detail.accountId() || 'anon';
    this.state.bind(`${id}.customer-${kind}`, {
      onPatch: (patch) => {
        void patch;
      },
    });
    this.destroyRef.onDestroy(() => {
      if (this.filterTimer) {
        clearTimeout(this.filterTimer);
      }
    });
  }

  private loadSummary(accountId: string): void {
    this.summaryLoading.set(true);
    this.summaryError.set('');
    this.api.accountReceivableSummary(accountId).subscribe({
      next: (response) => {
        this.summary.set(response?.data ?? null);
        this.summaryLoading.set(false);
      },
      error: (error: ApiErrorResponse) => {
        this.summary.set(null);
        this.summaryLoading.set(false);
        this.summaryError.set(this.errors.map(error).message);
      },
    });
  }

  private loadList(key: string): void {
    this.lastLoadKey = key;
    this.loading.set(true);
    this.errorText.set('');
    const id = this.accountId();
    const query: Record<string, CrmQueryValue> = {
      page: this.page(),
      size: this.size(),
      sort: this.sortField(),
      direction: this.sortDirection(),
    };
    const value = (filterKey: string): string => this.state.get(filterKey).trim();
    let request: Observable<ApiResponse<PagedData<unknown>>>;
    switch (this.kind()) {
      case 'orders':
        if (value('status')) query['status'] = value('status');
        if (value('q')) query['q'] = value('q');
        request = this.api.accountOrders(id, query);
        break;
      case 'tickets':
        if (value('status')) query['status'] = value('status');
        if (value('priority')) query['priority'] = value('priority');
        if (value('q')) query['q'] = value('q');
        request = this.api.accountTickets(id, query);
        break;
      case 'contacts':
        if (value('q')) query['q'] = value('q');
        request = this.api.accountContacts(id, query);
        break;
      case 'activities':
        if (value('activityType')) query['activity_type'] = value('activityType');
        if (value('from')) query['date_from'] = value('from');
        if (value('to')) query['date_to'] = value('to');
        request = this.api.accountActivities(id, query);
        break;
      case 'debt':
        if (value('entryType')) query['entry_type'] = value('entryType');
        if (value('from')) query['date_from'] = value('from');
        if (value('to')) query['date_to'] = value('to');
        request = this.api.accountReceivableLedger(id, query);
        break;
      default:
        this.loading.set(false);
        return;
    }
    request.subscribe({
      next: (response) => {
        const data = response?.data;
        this.rows.set(data?.items ?? []);
        this.totalItems.set(Number(data?.total_items ?? 0));
        this.totalPages.set(Number(data?.total_pages ?? 0));
        this.loading.set(false);
      },
      error: (error: ApiErrorResponse) => {
        this.rows.set([]);
        this.totalItems.set(0);
        this.totalPages.set(0);
        this.loading.set(false);
        this.errorText.set(this.errors.map(error).message);
      },
    });
  }

  onFilterChange(event: { key: string; value: string }): void {
    if (event.key === 'q') {
      if (this.filterTimer) {
        clearTimeout(this.filterTimer);
      }
      this.filterTimer = setTimeout(() => this.applyFilterChange(event.key, event.value), 300);
      return;
    }
    this.applyFilterChange(event.key, event.value);
  }

  private applyFilterChange(key: string, value: string): void {
    void this.state.patch({ [key]: value || null, page: null }, false);
  }

  onClearFilters(): void {
    const patch: CrmStatePatch = { page: null };
    for (const filter of this.filters()) {
      patch[filter.key] = null;
    }
    void this.state.patch(patch, false);
  }

  onFiltersToggle(): void {
    void this.state.patch({ filters: this.filtersOpen() ? null : '1' }, true);
  }

  onSortChange(event: { field: string; direction: 'asc' | 'desc' }): void {
    void this.state.patch({ sort: event.field, direction: event.direction, page: null }, false);
  }

  onPageChange(page: number): void {
    void this.state.patch({ page: page > 0 ? page : null }, false);
  }

  onSizeChange(size: number): void {
    void this.state.patch({ size: size === 100 ? null : size, page: null }, false);
  }

  onOrderChange(order: string[]): void {
    this.state.setColumns(order, this.hiddenColumns());
  }

  onHiddenChange(hidden: string[]): void {
    this.state.setColumns(this.columnOrder(), hidden);
  }

  onColumnsReset(): void {
    this.state.resetColumns(this.columnDefaults());
  }

  onRefreshClick(): void {
    this.refreshTick.update((value) => value + 1);
    if (this.kind() === 'debt' && this.accountId()) {
      this.loadSummary(this.accountId());
    }
  }

  onRetry(): void {
    this.lastLoadKey = '';
    if (this.accountId()) {
      this.loadList(this.listLoadKey());
      if (this.kind() === 'debt') {
        this.loadSummary(this.accountId());
      }
    }
  }

  onErrorReset(): void {
    this.onClearFilters();
  }

  retrySummary(): void {
    if (this.kind() === 'debt' && this.accountId()) {
      this.loadSummary(this.accountId());
    }
  }

  summaryAmount(value: unknown): string {
    return formatCrmNumber(value) || '0';
  }

  summaryCount(value: unknown): number {
    return Number(value ?? 0) || 0;
  }

  /* --------------------------- context menu ------------------------------ */

  private menuItem(
    suffix: string,
    labelKey: string,
    icon: string,
    action: () => void,
    extra?: Partial<ContextMenuItem>,
  ): ContextMenuItem {
    return {
      id: `${this.entityPrefix()}-context-menu-${suffix}`,
      labelKey,
      icon: icon as ContextMenuItem['icon'],
      action,
      ...(extra ?? {}),
    };
  }

  private buildContextMenu(raw: any): ContextMenuItem[] {
    const kind = this.kind();
    const items: ContextMenuItem[] = [];
    switch (kind) {
      case 'orders': {
        const row = raw as CrmOrderSummary;
        items.push(
          this.menuItem('copy', 'crm.common.copy_code', 'copy', () => copyCrmText(row.order_no), {
            disabled: !row.order_no,
            disabledReasonKey: 'crm.common.no_value',
          }),
        );
        items.push(
          this.menuItem('filter', 'crm.common.filter_by_status', 'filter', () =>
            void this.state.patch({ status: row.status || null, page: null }, false),
          {
            disabled: !row.status,
            disabledReasonKey: 'crm.common.no_value',
          }),
        );
        items.push(
          this.menuItem('sort', 'crm.common.sort_by_created', 'sliders', () => this.toggleSort('created_at')),
        );
        break;
      }
      case 'tickets': {
        const row = raw as CrmTicketSummary;
        items.push(
          this.menuItem('copy', 'crm.common.copy_code', 'copy', () => copyCrmText(row.ticket_code), {
            disabled: !row.ticket_code,
            disabledReasonKey: 'crm.common.no_value',
          }),
        );
        items.push(
          this.menuItem('filter', 'crm.common.filter_by_status', 'filter', () =>
            void this.state.patch({ status: row.status || null, page: null }, false),
          {
            disabled: !row.status,
            disabledReasonKey: 'crm.common.no_value',
          }),
        );
        items.push(
          this.menuItem('sort', 'crm.common.sort_by_created', 'sliders', () => this.toggleSort('created_at')),
        );
        break;
      }
      case 'contacts': {
        const row = raw as CrmContact;
        items.push(
          this.menuItem('copy', 'crm.common.copy_email', 'copy', () => copyCrmText(row.email), {
            disabled: !row.email,
            disabledReasonKey: 'crm.common.no_value',
          }),
        );
        items.push(
          this.menuItem('copy-phone', 'crm.common.copy_phone', 'phone', () => copyCrmText(row.phone), {
            disabled: !row.phone,
            disabledReasonKey: 'crm.common.no_value',
          }),
        );
        items.push(
          this.menuItem('sort', 'crm.common.sort_by_name', 'sliders', () => this.toggleSort('full_name')),
        );
        break;
      }
      case 'activities': {
        const row = raw as CrmActivity;
        items.push(
          this.menuItem('copy', 'crm.common.copy_subject', 'copy', () => copyCrmText(row.subject), {
            disabled: !row.subject,
            disabledReasonKey: 'crm.common.no_value',
          }),
        );
        items.push(
          this.menuItem('filter', 'crm.common.filter_by_type', 'filter', () =>
            void this.state.patch({ activityType: row.activity_type || null, page: null }, false),
          {
            disabled: !row.activity_type,
            disabledReasonKey: 'crm.common.no_value',
          }),
        );
        items.push(
          this.menuItem('sort', 'crm.common.sort_by_happened_at', 'sliders', () =>
            this.toggleSort('happened_at'),
          ),
        );
        break;
      }
      case 'debt': {
        const row = raw as CrmReceivableLedgerEntry;
        items.push(
          this.menuItem('copy', 'crm.common.copy_description', 'copy', () => copyCrmText(row.description), {
            disabled: !row.description,
            disabledReasonKey: 'crm.common.no_value',
          }),
        );
        items.push(
          this.menuItem('filter', 'crm.common.filter_by_type', 'filter', () =>
            void this.state.patch({ entryType: row.entry_type || null, page: null }, false),
          {
            disabled: !row.entry_type,
            disabledReasonKey: 'crm.common.no_value',
          }),
        );
        items.push(
          this.menuItem('sort', 'crm.common.sort_by_entry_date', 'sliders', () => this.toggleSort('entry_date')),
        );
        break;
      }
      default:
        break;
    }
    items.push(
      this.menuItem('columns', 'COMMON_COLUMNS', 'columns', () => {
        const button = document.getElementById(`${this.headerPrefix()}-columns-btn`);
        if (button instanceof HTMLElement) {
          button.click();
        }
      }),
    );
    return items;
  }

  private toggleSort(field: string): void {
    const direction: 'asc' | 'desc' =
      this.sortField() === field && this.sortDirection() === 'asc' ? 'desc' : 'asc';
    void this.state.patch({ sort: field, direction, page: null }, false);
  }

  debtDate(value: unknown): string {
    return formatCrmDateOnly(value) || '—';
  }
}
