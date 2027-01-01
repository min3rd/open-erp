import { CommonModule, DatePipe } from '@angular/common';
import {
  Component,
  ElementRef,
  Input,
  OnInit,
  computed,
  inject,
  signal,
} from '@angular/core';
import {
  BadgeComponent,
  ColorVariant,
  ContextMenuComponent,
  ContextMenuItem,
  DrawerComponent,
  FormGridComponent,
  I18nService,
  IconComponent,
  PageHeaderComponent,
  SelectOption,
  SharpButtonComponent,
  SharpInputComponent,
  SharpSelectComponent,
  SharpToggleComponent,
  SkeletonComponent,
  TabItem,
  TabStripComponent,
  TranslatePipe,
  emitModuleRouteChange,
} from '@shared';
import { PurchasingApiService, ListData, PagedData } from './core/purchasing-api.service';
import {
  PURCHASING_SCREENS,
  PurchasingScreenDef,
} from './core/purchasing-screen-configs';
import {
  extractApiError,
  formatMoney,
  statusBadgeVariant,
  statusLabel,
} from './core/purchasing-display.util';
import { PurchasingNavComponent } from './components/purchasing-nav.component';
import { PurchasingDataViewComponent } from './components/purchasing-data-view.component';

const VALID_SCREENS = [
  'home',
  'suppliers',
  'avl',
  'budgets',
  'requisitions',
  'rfqs',
  'blanket-orders',
  'orders',
  'ses',
  'landed-costs',
  'bills',
  'ap',
  'returns',
  'reports',
  'settings',
] as const;

interface HomeKpi {
  key: string;
  labelKey: string;
  hintKey: string;
  icon: string;
  value: string;
  route: string;
}

interface HomeQueueItem {
  key: string;
  labelKey: string;
  count: number;
  route: string;
}

@Component({
  selector: 'app-purchasing-shell',
  standalone: true,
  imports: [
    CommonModule,
    DatePipe,
    TranslatePipe,
    PurchasingNavComponent,
    PurchasingDataViewComponent,
    PageHeaderComponent,
    SharpButtonComponent,
    SharpInputComponent,
    SharpSelectComponent,
    SharpToggleComponent,
    BadgeComponent,
    IconComponent,
    SkeletonComponent,
    DrawerComponent,
    FormGridComponent,
    TabStripComponent,
    ContextMenuComponent,
  ],
  host: { id: 'purchasing-root', class: 'pur-embed flex h-full min-h-0 min-w-0 flex-1 flex-col bg-surface text-ink' },
  templateUrl: './purchasing-plugin-shell.component.html',
})
export class PurchasingPluginShellComponent implements OnInit {
  private api = inject(PurchasingApiService);
  private i18n = inject(I18nService);
  private host = inject(ElementRef<HTMLElement>);

  readonly activeScreen = signal<string>('home');
  readonly activeTab = signal<string>('');
  readonly loading = signal<boolean>(false);
  readonly errorMessage = signal<string>('');
  readonly toastMessage = signal<string>('');

  // List state
  readonly searchQ = signal<string>('');
  readonly statusFilter = signal<string>('');
  readonly page = signal<number>(0);
  readonly pageSize = signal<number>(100);
  readonly totalItems = signal<number>(0);
  readonly sortField = signal<string | null>(null);
  readonly sortDirection = signal<'asc' | 'desc'>('asc');
  readonly rows = signal<any[]>([]);

  // Workspace data
  readonly overview = signal<any | null>(null);
  readonly supplierLookup = signal<any[]>([]);
  readonly selectedSupplier = signal<any | null>(null);
  readonly bidMatrix = signal<any | null>(null);
  readonly selectedMatch = signal<any | null>(null);
  readonly policy = signal<any | null>(null);
  readonly readiness = signal<any | null>(null);
  readonly auditData = signal<any | null>(null);
  readonly auditTab = signal<string>('approvals');

  // Drawer state
  readonly drawer = signal<string>('');
  readonly resetConfirmText = signal<string>('');

  // Forms (signals for OnPush + shared sharp-input bindings)
  readonly supName = signal('');
  readonly supTaxCode = signal('');
  readonly supGroup = signal('NVL');
  readonly supAddress = signal('');
  readonly supBankName = signal('');
  readonly supBankNo = signal('');
  readonly supContactName = signal('');
  readonly supContactEmail = signal('');

  readonly bankChangeName = signal('');
  readonly bankChangeNo = signal('');
  readonly bankChangeReason = signal('');

  readonly prItemName = signal('');
  readonly prQty = signal('10');
  readonly prPrice = signal('100000');
  readonly prNote = signal('');

  readonly poSupplierId = signal('');
  readonly poItemName = signal('');
  readonly poQty = signal('10');
  readonly poPrice = signal('100000');

  readonly activeScreenDef = computed<PurchasingScreenDef | null>(
    () => PURCHASING_SCREENS[this.activeScreen()] ?? null,
  );

  readonly sortedRows = computed<any[]>(() => {
    const items = [...this.rows()];
    const field = this.sortField();
    if (!field) {
      return items;
    }
    const dir = this.sortDirection() === 'desc' ? -1 : 1;
    return items.sort((a, b) => {
      const av = a?.[field];
      const bv = b?.[field];
      if (av == null && bv == null) return 0;
      if (av == null) return 1;
      if (bv == null) return -1;
      if (typeof av === 'number' && typeof bv === 'number') {
        return (av - bv) * dir;
      }
      return String(av).localeCompare(String(bv)) * dir;
    });
  });

  readonly primaryActionLabelKey = computed<string>(() => {
    const screen = this.activeScreen();
    if (screen === 'suppliers') return 'PUR_SUP_OPEN_360';
    if (screen === 'bills') return 'PUR_BILL_ACT_MATCH';
    if (screen === 'rfqs') return 'PUR_RFQ_ACT_MATRIX';
    return '';
  });

  readonly homeKpis = computed<HomeKpi[]>(() => {
    const ov = this.overview();
    if (!ov) return [];
    return [
      {
        key: 'pending-pr',
        labelKey: 'PUR_HOME_KPI_PENDING_PR',
        hintKey: 'PUR_HOME_KPI_PENDING_PR_HINT',
        icon: 'file-plus',
        value: String(ov.pending_prs ?? 0),
        route: 'requisitions',
      },
      {
        key: 'overdue-po',
        labelKey: 'PUR_HOME_KPI_OVERDUE_PO',
        hintKey: 'PUR_HOME_KPI_OVERDUE_PO_HINT',
        icon: 'clock',
        value: String(ov.overdue_pos ?? 0),
        route: 'orders',
      },
      {
        key: 'blocked-bill',
        labelKey: 'PUR_HOME_KPI_BLOCKED_BILL',
        hintKey: 'PUR_HOME_KPI_BLOCKED_BILL_HINT',
        icon: 'alert-triangle',
        value: String(ov.blocked_bills ?? 0),
        route: 'bills',
      },
      {
        key: 'expiring-bpa',
        labelKey: 'PUR_HOME_KPI_EXPIRING_BPA',
        hintKey: 'PUR_HOME_KPI_EXPIRING_BPA_HINT',
        icon: 'layers',
        value: String(ov.expiring_blankets ?? 0),
        route: 'blanket-orders',
      },
      {
        key: 'active-sup',
        labelKey: 'PUR_HOME_KPI_ACTIVE_SUP',
        hintKey: 'PUR_HOME_KPI_ACTIVE_SUP_HINT',
        icon: 'check-circle',
        value: String(ov.active_suppliers ?? 0),
        route: 'suppliers',
      },
      {
        key: 'bank-hold',
        labelKey: 'PUR_HOME_KPI_BANK_HOLD',
        hintKey: 'PUR_HOME_KPI_BANK_HOLD_HINT',
        icon: 'shield',
        value: String(ov.pending_bank_changes ?? 0),
        route: 'suppliers',
      },
      {
        key: 'total-ap',
        labelKey: 'PUR_HOME_KPI_TOTAL_AP',
        hintKey: 'PUR_HOME_KPI_TOTAL_AP_HINT',
        icon: 'dollar-sign',
        value: formatMoney(ov.total_ap_outstanding),
        route: 'ap',
      },
    ];
  });

  readonly homeQueue = computed<HomeQueueItem[]>(() => {
    const ov = this.overview();
    if (!ov) return [];
    const list: HomeQueueItem[] = [
      { key: 'pr', labelKey: 'PUR_HOME_QUEUE_PR', count: Number(ov.pending_prs ?? 0), route: 'requisitions' },
      { key: 'po', labelKey: 'PUR_HOME_QUEUE_PO', count: Number(ov.overdue_pos ?? 0), route: 'orders' },
      { key: 'bill', labelKey: 'PUR_HOME_QUEUE_BILL', count: Number(ov.blocked_bills ?? 0), route: 'bills' },
      { key: 'bank', labelKey: 'PUR_HOME_QUEUE_BANK', count: Number(ov.pending_bank_changes ?? 0), route: 'suppliers' },
    ];
    return list.filter((item) => item.count > 0);
  });

  readonly supplierSelectOptions = computed<SelectOption[]>(() => [
    { value: '', label: this.i18n.t('PUR_PO_FIELD_SUPPLIER_PH') },
    ...this.supplierLookup().map((s) => ({
      value: s.id,
      label: `${s.supplier_code} — ${s.name}`,
    })),
  ]);

  readonly auditTabItems: TabItem[] = [
    { id: 'approvals', labelKey: 'PUR_AUDIT_TAB_APPROVALS' },
    { id: 'diffs', labelKey: 'PUR_AUDIT_TAB_DIFFS' },
    { id: 'lineage', labelKey: 'PUR_AUDIT_TAB_LINEAGE' },
  ];

  readonly drawerTitle = computed<string>(() => {
    switch (this.drawer()) {
      case 'supplier-create':
        return this.i18n.t('PUR_SUP_DRAWER_CREATE');
      case 'supplier-360': {
        const sup = this.selectedSupplier()?.supplier;
        return sup ? `${sup.supplier_code} — ${sup.name}` : this.i18n.t('PUR_SUP_DRAWER_360');
      }
      case 'pr-create':
        return this.i18n.t('PUR_PR_DRAWER_CREATE');
      case 'po-create':
        return this.i18n.t('PUR_PO_DRAWER_CREATE');
      case 'bid-matrix':
        return this.i18n.t('PUR_RFQ_DRAWER_MATRIX');
      case 'match': {
        const m = this.selectedMatch();
        return m ? `${this.i18n.t('PUR_BILL_DRAWER_MATCH')} — ${m.bill_code}` : this.i18n.t('PUR_BILL_DRAWER_MATCH');
      }
      case 'audit':
        return this.i18n.t('PUR_AUDIT_DRAWER_TITLE');
      default:
        return '';
    }
  });

  readonly rowMenuBuilder = (row: any): ContextMenuItem[] => {
    const def = this.activeScreenDef();
    if (!def) return [];
    const items: ContextMenuItem[] = [];
    const code = row?.[def.codeField];

    if (def.key === 'suppliers') {
      items.push({
        id: 'open-360',
        labelKey: 'PUR_SUP_OPEN_360',
        icon: 'eye',
        action: () => this.openSupplier360(row.id),
      });
    }
    if (def.key === 'requisitions') {
      if (row.status === 'DRAFT') {
        items.push({
          id: 'submit-pr',
          labelKey: 'PUR_COMMON_SUBMIT',
          icon: 'send',
          action: () => this.submitPr(row.id),
        });
      }
      if (row.status === 'PENDING_APPROVAL') {
        items.push(
          {
            id: 'approve-pr',
            labelKey: 'PUR_COMMON_APPROVE',
            icon: 'check',
            action: () => this.decidePr(row.id, 'APPROVE'),
          },
          {
            id: 'reject-pr',
            labelKey: 'PUR_COMMON_REJECT',
            icon: 'x',
            danger: true,
            action: () => this.decidePr(row.id, 'REJECT'),
          },
        );
      }
    }
    if (def.key === 'rfqs') {
      items.push(
        {
          id: 'send-rfq',
          labelKey: 'PUR_RFQ_ACT_SEND',
          icon: 'mail',
          action: () => this.sendRfqInvites(row.id),
        },
        {
          id: 'bid-matrix',
          labelKey: 'PUR_RFQ_ACT_MATRIX',
          icon: 'table',
          action: () => this.openBidMatrix(row.id),
        },
      );
    }
    if (def.key === 'orders') {
      if (row.status === 'DRAFT') {
        items.push({
          id: 'submit-po',
          labelKey: 'PUR_COMMON_SUBMIT',
          icon: 'send',
          action: () => this.submitPo(row.id),
        });
      }
      if (row.status === 'PENDING_APPROVAL') {
        items.push(
          {
            id: 'approve-po',
            labelKey: 'PUR_COMMON_APPROVE',
            icon: 'check',
            action: () => this.decidePo(row.id, 'APPROVE'),
          },
          {
            id: 'reject-po',
            labelKey: 'PUR_COMMON_REJECT',
            icon: 'x',
            danger: true,
            action: () => this.decidePo(row.id, 'REJECT'),
          },
        );
      }
    }
    if (def.key === 'bills') {
      items.push({
        id: 'match-bill',
        labelKey: 'PUR_BILL_ACT_MATCH',
        icon: 'check-square',
        action: () => this.openMatch(row.id),
      });
      if (row.match_status === 'MATCHED' && row.status !== 'POSTED') {
        items.push({
          id: 'post-bill',
          labelKey: 'PUR_BILL_ACT_POST',
          icon: 'check-circle',
          action: () => this.postBill(row.id),
        });
      }
    }
    if (def.auditEntityType && row.id) {
      items.push({
        id: 'audit',
        labelKey: 'PUR_COMMON_VIEW_AUDIT',
        icon: 'clock',
        action: () => this.openAudit(def.auditEntityType!, row.id),
      });
    }
    if (code) {
      items.push({
        id: 'copy-code',
        labelKey: 'PUR_COMMON_COPY_CODE',
        icon: 'copy',
        action: () => this.copyCode(String(code)),
      });
    }
    if (def.statusField && row?.[def.statusField] && def.statusOptions?.length) {
      items.push({
        id: 'filter-status',
        labelKey: 'PUR_COMMON_FILTER_BY_STATUS',
        icon: 'filter',
        action: () => this.onStatusChange(String(row[def.statusField!])),
      });
    }
    items.push({
      id: 'sort-code',
      labelKey: 'PUR_COMMON_SORT_BY_CODE',
      icon: 'list',
      action: () => this.onSortChange({ field: def.codeField, direction: this.sortDirection() === 'asc' ? 'desc' : 'asc' }),
    });
    return items;
  };

  @Input()
  set route(value: string) {
    this.applyHostRoute(value);
  }

  @Input()
  set context(_value: any) {}

  @Input()
  set permissions(_value: string[] | null | undefined) {}

  ngOnInit(): void {
    this.loadCurrentScreen();
  }

  private applyHostRoute(raw: string): void {
    const path = (raw || '/home').split('?')[0];
    const clean = path.replace(/^\/?(settings\/)?apps\/purchasing\/?/, '').replace(/^\/+/, '');
    const first = clean.split('/')[0] || 'home';
    const next = (VALID_SCREENS as readonly string[]).includes(first) ? first : 'home';
    if (next !== this.activeScreen()) {
      this.selectScreen(next, false);
    }
  }

  navigateTo(screen: string): void {
    this.selectScreen(screen, true);
  }

  private selectScreen(screen: string, pushHistory: boolean): void {
    this.activeScreen.set(screen);
    this.drawer.set('');
    this.errorMessage.set('');
    this.searchQ.set('');
    this.statusFilter.set('');
    this.page.set(0);
    this.sortField.set(null);
    const def = PURCHASING_SCREENS[screen];
    this.activeTab.set(def?.tabs?.[0]?.id ?? '');
    if (pushHistory) {
      const el = this.host.nativeElement as HTMLElement & { moduleKey?: string };
      emitModuleRouteChange(el, {
        moduleKey: el.moduleKey ?? 'purchasing',
        path: `/${screen}`,
        query: {},
        source: 'web-component',
        history: 'push',
      });
    }
    this.loadCurrentScreen();
  }

  notify(key: string, params?: Record<string, unknown>): void {
    this.toastMessage.set(this.i18n.t(key, params));
    setTimeout(() => this.toastMessage.set(''), 4000);
  }

  statusText(code: string | null | undefined): string {
    return statusLabel(this.i18n, code);
  }

  statusVariant(code: string | null | undefined): ColorVariant {
    return statusBadgeVariant(code);
  }

  money(v: unknown): string {
    return formatMoney(v);
  }

  str(v: unknown): string {
    return String(v ?? 0);
  }

  private handleError(err: any): void {
    this.errorMessage.set(extractApiError(this.i18n, err));
    this.loading.set(false);
  }

  private params(extra: Record<string, string | number | undefined> = {}): Record<string, string | number | undefined> {
    return {
      q: this.searchQ().trim() || undefined,
      status: this.statusFilter().trim() || undefined,
      page: this.page(),
      size: this.pageSize(),
      ...extra,
    };
  }

  onSearchChange(q: string): void {
    this.searchQ.set(q);
    this.page.set(0);
    this.loadCurrentScreen();
  }

  onStatusChange(status: string): void {
    this.statusFilter.set(status);
    this.page.set(0);
    this.loadCurrentScreen();
  }

  onClearFilters(): void {
    this.searchQ.set('');
    this.statusFilter.set('');
    this.page.set(0);
    this.loadCurrentScreen();
  }

  onTabChange(tab: string): void {
    this.activeTab.set(tab);
    this.page.set(0);
    this.loadCurrentScreen();
  }

  onPageChange(p: number): void {
    this.page.set(p);
    this.loadCurrentScreen();
  }

  onSizeChange(s: number): void {
    this.pageSize.set(s);
    this.page.set(0);
    this.loadCurrentScreen();
  }

  onSortChange(ev: { field: string; direction: 'asc' | 'desc' }): void {
    this.sortField.set(ev.field);
    this.sortDirection.set(ev.direction);
  }

  onCreateClick(): void {
    const s = this.activeScreen();
    if (s === 'suppliers') {
      this.drawer.set('supplier-create');
    } else if (s === 'requisitions') {
      this.drawer.set('pr-create');
    } else if (s === 'orders') {
      this.ensureSuppliersForPo();
      this.drawer.set('po-create');
    }
  }

  onRowClick(row: any): void {
    const s = this.activeScreen();
    if (s === 'suppliers') {
      this.openSupplier360(row.id);
    } else if (s === 'bills') {
      this.openMatch(row.id);
    } else if (s === 'rfqs') {
      this.openBidMatrix(row.id);
    }
  }

  loadCurrentScreen(): void {
    const s = this.activeScreen();
    this.errorMessage.set('');
    this.loading.set(true);

    if (s === 'home') {
      this.api.get<any>('/overview').subscribe({
        next: (r) => {
          this.overview.set(r.data);
          this.loading.set(false);
        },
        error: (e) => this.handleError(e),
      });
      return;
    }

    if (s === 'settings') {
      this.api.get<any>('/settings/policy').subscribe({
        next: (r) => this.policy.set(r.data),
        error: (e) => this.handleError(e),
      });
      this.api.get<any>('/settings/readiness').subscribe({
        next: (r) => {
          this.readiness.set(r.data);
          this.loading.set(false);
        },
        error: (e) => this.handleError(e),
      });
      return;
    }

    const tab = this.activeTab();
    if (s === 'avl') {
      if (tab === 'pricelists') {
        this.loadPaged('/pricelists');
      } else {
        this.loadPaged('/avl');
      }
      return;
    }
    if (s === 'ap') {
      if (tab === 'ledger') {
        this.loadPaged('/ap/ledger');
      } else if (tab === 'aging') {
        this.api.get<any>('/ap/aging').subscribe({
          next: (r) => {
            const items = r.data?.rows ?? [];
            this.rows.set(items);
            this.totalItems.set(items.length);
            this.loading.set(false);
          },
          error: (e) => this.handleError(e),
        });
      } else {
        this.loadPaged('/payments');
      }
      return;
    }
    if (s === 'returns') {
      if (tab === 'debit-notes') {
        this.loadPaged('/debit-notes');
      } else {
        this.loadPaged('/returns');
      }
      return;
    }
    if (s === 'reports') {
      this.loadList('/reports/spend');
      return;
    }

    const endpointMap: Record<string, string> = {
      suppliers: '/suppliers',
      budgets: '/budgets',
      requisitions: '/requisitions',
      rfqs: '/rfqs',
      'blanket-orders': '/blanket-orders',
      orders: '/orders',
      ses: '/ses',
      'landed-costs': '/landed-costs',
      bills: '/bills',
    };
    const path = endpointMap[s];
    if (path) {
      const extra: Record<string, string | number | undefined> = {};
      if (s === 'bills' && this.statusFilter()) {
        extra['match_status'] = this.statusFilter();
        extra['status'] = undefined;
      }
      this.loadPaged(path, extra);
    } else {
      this.loading.set(false);
    }
  }

  private loadPaged(path: string, extra: Record<string, string | number | undefined> = {}): void {
    this.api.get<PagedData<any>>(path, this.params(extra)).subscribe({
      next: (r) => {
        const items = r.data?.items ?? [];
        this.rows.set(items);
        this.totalItems.set(r.data?.total_items ?? items.length);
        if (path === '/suppliers') {
          this.supplierLookup.set(items);
        }
        this.loading.set(false);
      },
      error: (e) => this.handleError(e),
    });
  }

  private loadList(path: string): void {
    this.api.get<ListData<any>>(path, this.params({ page: undefined, size: undefined })).subscribe({
      next: (r) => {
        const items = r.data?.items ?? [];
        this.rows.set(items);
        this.totalItems.set(items.length);
        this.loading.set(false);
      },
      error: (e) => this.handleError(e),
    });
  }

  private ensureSuppliersForPo(): void {
    if (this.supplierLookup().length > 0) return;
    this.api.get<PagedData<any>>('/suppliers', { page: 0, size: 100 }).subscribe({
      next: (r) => this.supplierLookup.set(r.data?.items ?? []),
    });
  }

  openQuickCreate(kind: 'pr' | 'po' | 'supplier'): void {
    if (kind === 'supplier') {
      this.selectScreen('suppliers', true);
      this.drawer.set('supplier-create');
    } else if (kind === 'pr') {
      this.selectScreen('requisitions', true);
      this.drawer.set('pr-create');
    } else {
      this.ensureSuppliersForPo();
      this.selectScreen('orders', true);
      this.drawer.set('po-create');
    }
  }

  openSupplier360(id: string): void {
    this.api.get<any>(`/suppliers/${id}`).subscribe({
      next: (r) => {
        this.selectedSupplier.set(r.data);
        this.drawer.set('supplier-360');
      },
      error: (e) => this.handleError(e),
    });
  }

  saveSupplier(): void {
    this.api.post<any>('/suppliers', {
      name: this.supName(),
      tax_code: this.supTaxCode(),
      group_code: this.supGroup(),
      payment_term_code: 'NET30',
      address: this.supAddress(),
      bank_name: this.supBankName(),
      account_number: this.supBankNo(),
      contact_name: this.supContactName(),
      contact_email: this.supContactEmail(),
    }).subscribe({
      next: () => {
        this.drawer.set('');
        this.supName.set('');
        this.supTaxCode.set('');
        this.supAddress.set('');
        this.supBankName.set('');
        this.supBankNo.set('');
        this.supContactName.set('');
        this.supContactEmail.set('');
        this.notify('PUR_COMMON_TOAST_SAVED');
        this.loadCurrentScreen();
      },
      error: (e) => this.handleError(e),
    });
  }

  submitBankChange(): void {
    const sup = this.selectedSupplier();
    if (!sup) return;
    this.api.post<any>(`/suppliers/${sup.supplier.id}/change-requests`, {
      change_type: 'BANK_ACCOUNT',
      bank_name: this.bankChangeName(),
      account_number: this.bankChangeNo(),
      reason: this.bankChangeReason(),
    }).subscribe({
      next: () => {
        this.bankChangeName.set('');
        this.bankChangeNo.set('');
        this.bankChangeReason.set('');
        this.notify('PUR_COMMON_TOAST_SUBMITTED');
        this.openSupplier360(sup.supplier.id);
        this.loadCurrentScreen();
      },
      error: (e) => this.handleError(e),
    });
  }

  decideChange(reqId: string, decision: string): void {
    const sup = this.selectedSupplier();
    if (!sup) return;
    this.api.post<any>(`/suppliers/${sup.supplier.id}/change-requests/${reqId}/decide`, {
      decision,
      comment: decision,
    }).subscribe({
      next: () => {
        this.notify(decision === 'APPROVE' ? 'PUR_COMMON_TOAST_APPROVED' : 'PUR_COMMON_TOAST_REJECTED');
        this.openSupplier360(sup.supplier.id);
        this.loadCurrentScreen();
      },
      error: (e) => this.handleError(e),
    });
  }

  savePr(): void {
    this.api.post<any>('/requisitions', {
      source_type: 'DEPARTMENT_PR',
      note: this.prNote(),
      lines: [
        {
          item_type: 'STOCKABLE',
          item_name: this.prItemName(),
          qty: Number(this.prQty()),
          estimated_unit_price: Number(this.prPrice()),
        },
      ],
    }).subscribe({
      next: () => {
        this.drawer.set('');
        this.prItemName.set('');
        this.prQty.set('10');
        this.prPrice.set('100000');
        this.prNote.set('');
        this.notify('PUR_COMMON_TOAST_SAVED');
        this.loadCurrentScreen();
      },
      error: (e) => this.handleError(e),
    });
  }

  submitPr(id: string): void {
    this.api.post<any>(`/requisitions/${id}/submit`).subscribe({
      next: () => {
        this.notify('PUR_COMMON_TOAST_SUBMITTED');
        this.loadCurrentScreen();
      },
      error: (e) => this.handleError(e),
    });
  }

  decidePr(id: string, decision: string): void {
    this.api.post<any>(`/requisitions/${id}/decide`, { decision, comment: decision }).subscribe({
      next: () => {
        this.notify(decision === 'APPROVE' ? 'PUR_COMMON_TOAST_APPROVED' : 'PUR_COMMON_TOAST_REJECTED');
        this.loadCurrentScreen();
      },
      error: (e) => this.handleError(e),
    });
  }

  savePo(): void {
    this.api.post<any>('/orders', {
      supplier_id: this.poSupplierId(),
      lines: [
        {
          item_type: 'STOCKABLE',
          item_name: this.poItemName(),
          ordered_qty: Number(this.poQty()),
          unit_price: Number(this.poPrice()),
          tax_rate: 10,
        },
      ],
    }).subscribe({
      next: () => {
        this.drawer.set('');
        this.poItemName.set('');
        this.notify('PUR_COMMON_TOAST_SAVED');
        this.loadCurrentScreen();
      },
      error: (e) => this.handleError(e),
    });
  }

  submitPo(id: string): void {
    this.api.post<any>(`/orders/${id}/submit`).subscribe({
      next: () => {
        this.notify('PUR_COMMON_TOAST_SUBMITTED');
        this.loadCurrentScreen();
      },
      error: (e) => this.handleError(e),
    });
  }

  decidePo(id: string, decision: string): void {
    this.api.post<any>(`/orders/${id}/decide`, { decision, comment: decision }).subscribe({
      next: () => {
        this.notify(decision === 'APPROVE' ? 'PUR_COMMON_TOAST_APPROVED' : 'PUR_COMMON_TOAST_REJECTED');
        this.loadCurrentScreen();
      },
      error: (e) => this.handleError(e),
    });
  }

  openBidMatrix(rfqId: string): void {
    this.api.get<any>(`/rfqs/${rfqId}/comparison`).subscribe({
      next: (r) => {
        this.bidMatrix.set(r.data);
        this.drawer.set('bid-matrix');
      },
      error: (e) => this.handleError(e),
    });
  }

  sendRfqInvites(rfqId: string): void {
    this.api.post<any>(`/rfqs/${rfqId}/send-invitations`).subscribe({
      next: () => {
        this.notify('PUR_COMMON_TOAST_SENT');
        this.loadCurrentScreen();
      },
      error: (e) => this.handleError(e),
    });
  }

  openMatch(billId: string): void {
    this.api.get<any>(`/bills/${billId}/three-way-match`).subscribe({
      next: (r) => {
        this.selectedMatch.set(r.data);
        this.drawer.set('match');
      },
      error: (e) => this.handleError(e),
    });
  }

  rerunMatch(billId: string): void {
    this.api.post<any>(`/bills/${billId}/rerun-match`).subscribe({
      next: (r) => {
        this.selectedMatch.set(r.data);
        this.notify('PUR_COMMON_TOAST_MATCHED');
        this.loadCurrentScreen();
      },
      error: (e) => this.handleError(e),
    });
  }

  postBill(billId: string): void {
    this.api.post<any>(`/bills/${billId}/post`).subscribe({
      next: () => {
        this.drawer.set('');
        this.notify('PUR_COMMON_TOAST_POSTED');
        this.loadCurrentScreen();
      },
      error: (e) => this.handleError(e),
    });
  }

  openAudit(entityType: string, id: string): void {
    this.api.get<any>(`/audit/${entityType}/${id}`).subscribe({
      next: (r) => {
        this.auditData.set(r.data);
        this.auditTab.set('approvals');
        this.drawer.set('audit');
      },
      error: (e) => this.handleError(e),
    });
  }

  updatePolicyField(field: string, value: any): void {
    const cur = this.policy();
    if (!cur) return;
    this.policy.set({ ...cur, [field]: value });
  }

  savePolicy(): void {
    const cur = this.policy();
    if (!cur) return;
    this.api.put<any>('/settings/policy', cur).subscribe({
      next: (r) => {
        this.policy.set(r.data);
        this.notify('PUR_COMMON_TOAST_SAVED');
        this.loadCurrentScreen();
      },
      error: (e) => this.handleError(e),
    });
  }

  bootstrapDefaults(): void {
    this.api.post<any>('/settings/bootstrap-defaults').subscribe({
      next: () => {
        this.notify('PUR_COMMON_TOAST_SYNCED');
        this.loadCurrentScreen();
      },
      error: (e) => this.handleError(e),
    });
  }

  seedDemoData(): void {
    this.api.post<any>('/settings/demo-data/seed').subscribe({
      next: () => {
        this.notify('PUR_COMMON_TOAST_DEMO_SEEDED');
        this.loadCurrentScreen();
      },
      error: (e) => this.handleError(e),
    });
  }

  resetDemoData(): void {
    this.api.post<any>('/settings/demo-data/reset', { confirm: this.resetConfirmText() }).subscribe({
      next: () => {
        this.resetConfirmText.set('');
        this.notify('PUR_COMMON_TOAST_DEMO_RESET');
        this.loadCurrentScreen();
      },
      error: (e) => this.handleError(e),
    });
  }

  private copyCode(code: string): void {
    if (typeof navigator !== 'undefined' && navigator.clipboard) {
      void navigator.clipboard.writeText(code).catch(() => undefined);
    }
    this.notify('PUR_COMMON_TOAST_COPIED', { code });
  }
}
