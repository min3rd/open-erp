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
import { PURCHASING_SCREENS, PurchasingScreenDef } from './core/purchasing-screen-configs';
import {
  extractApiError,
  formatMoney,
  statusBadgeVariant,
  statusLabel,
} from './core/purchasing-display.util';
import { PurchasingNavComponent } from './components/purchasing-nav.component';
import { PurchasingDataViewComponent } from './components/purchasing-data-view.component';
import { PurchasingFormSchemaComponent, PurFormPayload } from './components/purchasing-form-schema.component';
import { PurchasingDocOutputDrawerComponent } from './components/purchasing-doc-output-drawer.component';
import { PurchasingProofCaptureComponent, ProofPayload } from './components/purchasing-proof-capture.component';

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

const DOC_OUTPUT_ENTITY_MAP: Record<string, string> = {
  requisitions: 'PR',
  rfqs: 'RFQ',
  orders: 'PO',
  ses: 'SES',
  bills: 'BILL',
  returns: 'RETURN',
};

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
    PurchasingFormSchemaComponent,
    PurchasingDocOutputDrawerComponent,
    PurchasingProofCaptureComponent,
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

  // Workspace data & lookups
  readonly overview = signal<any | null>(null);
  readonly supplierLookup = signal<any[]>([]);
  readonly poLookup = signal<any[]>([]);
  readonly selectedSupplier = signal<any | null>(null);
  readonly selectedRow = signal<any | null>(null);
  readonly bidMatrix = signal<any | null>(null);
  readonly selectedMatch = signal<any | null>(null);
  readonly policy = signal<any | null>(null);
  readonly readiness = signal<any | null>(null);
  readonly auditData = signal<any | null>(null);
  readonly auditTab = signal<string>('approvals');
  readonly lcvPreview = signal<any[]>([]);

  // Drawer & doc-output state
  readonly drawer = signal<string>('');
  readonly drawerError = signal<string>('');
  readonly fieldErrors = signal<Record<string, string>>({});
  readonly docOutputOpen = signal<boolean>(false);
  readonly docOutputEntityType = signal<string>('');
  readonly docOutputEntityId = signal<string>('');
  readonly resetConfirmText = signal<string>('');
  readonly proofState = signal<ProofPayload>({ photoDataUrl: null, signatureDataUrl: null });
  readonly customFormState = signal<PurFormPayload>({ custom_fields_data: {}, form_version: 0 });

  // Forms (signals for OnPush + uniform sharp-* bindings)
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

  readonly budgetDeptCode = signal('SX');
  readonly budgetExpenseCat = signal('GENERAL');
  readonly budgetPeriod = signal(new Date().toISOString().slice(0, 7));
  readonly budgetLimit = signal('50000000');
  readonly budgetPolicy = signal('WARN_ESCALATE');
  readonly budgetNewLimit = signal('60000000');
  readonly budgetAdjustReason = signal('');

  readonly prItemName = signal('');
  readonly prQty = signal('10');
  readonly prPrice = signal('100000');
  readonly prNote = signal('');

  readonly rfqTitle = signal('');
  readonly rfqDeadline = signal(new Date(Date.now() + 7 * 86400000).toISOString().slice(0, 10));
  readonly rfqItemName = signal('');
  readonly rfqQty = signal('10');
  readonly rfqTerms = signal('DAP');

  readonly quoteSupplierId = signal('');
  readonly quoteNo = signal('');
  readonly quoteLeadDays = signal('5');
  readonly quoteShipping = signal('0');
  readonly quotePrice = signal('100000');

  readonly blanketSupplierId = signal('');
  readonly blanketCap = signal('100000000');
  readonly blanketValidFrom = signal(new Date().toISOString().slice(0, 10));
  readonly blanketValidTo = signal(new Date(Date.now() + 90 * 86400000).toISOString().slice(0, 10));
  readonly blanketItemName = signal('');
  readonly blanketPrice = signal('100000');

  readonly poSupplierId = signal('');
  readonly poItemName = signal('');
  readonly poQty = signal('10');
  readonly poPrice = signal('100000');

  readonly sesPoId = signal('');
  readonly sesDate = signal(new Date().toISOString().slice(0, 10));
  readonly sesAcceptedQty = signal('1');
  readonly sesNote = signal('');

  readonly lcvMethod = signal('BY_VALUE');
  readonly lcvCharge = signal('1000000');
  readonly lcvGrCode = signal('GR-001');
  readonly lcvBaseValue = signal('10000000');
  readonly lcvNote = signal('');

  readonly billSupplierId = signal('');
  readonly billPoId = signal('');
  readonly billSeries = signal('1C27T');
  readonly billNumber = signal('');
  readonly billDate = signal(new Date().toISOString().slice(0, 10));
  readonly billDueDate = signal(new Date(Date.now() + 30 * 86400000).toISOString().slice(0, 10));
  readonly billItemName = signal('');
  readonly billQty = signal('1');
  readonly billPrice = signal('100000');

  readonly overrideDecision = signal('APPROVE');
  readonly overrideReason = signal('');

  readonly paySupplierId = signal('');
  readonly payType = signal('BILL_PAYMENT');
  readonly payMethod = signal('BANK_TRANSFER');
  readonly payAmount = signal('1000000');
  readonly payDate = signal(new Date().toISOString().slice(0, 10));
  readonly payNote = signal('');

  readonly retPoId = signal('');
  readonly retSource = signal('QC_FAIL');
  readonly retQty = signal('1');
  readonly retReason = signal('');

  readonly refundAmount = signal('100000');
  readonly refundNote = signal('');

  readonly activeScreenDef = computed<PurchasingScreenDef | null>(
    () => PURCHASING_SCREENS[this.activeScreen()] ?? null,
  );

  readonly sortedRows = computed<any[]>(() => {
    const items = [...this.rows()];
    const field = this.sortField();
    if (!field) return items;
    const dir = this.sortDirection() === 'desc' ? -1 : 1;
    return items.sort((a, b) => {
      const av = a?.[field];
      const bv = b?.[field];
      if (av == null && bv == null) return 0;
      if (av == null) return 1;
      if (bv == null) return -1;
      if (typeof av === 'number' && typeof bv === 'number') return (av - bv) * dir;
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
      { key: 'pending-pr', labelKey: 'PUR_HOME_KPI_PENDING_PR', hintKey: 'PUR_HOME_KPI_PENDING_PR_HINT', icon: 'file-plus', value: String(ov.pending_prs ?? 0), route: 'requisitions' },
      { key: 'overdue-po', labelKey: 'PUR_HOME_KPI_OVERDUE_PO', hintKey: 'PUR_HOME_KPI_OVERDUE_PO_HINT', icon: 'clock', value: String(ov.overdue_pos ?? 0), route: 'orders' },
      { key: 'blocked-bill', labelKey: 'PUR_HOME_KPI_BLOCKED_BILL', hintKey: 'PUR_HOME_KPI_BLOCKED_BILL_HINT', icon: 'alert-triangle', value: String(ov.blocked_bills ?? 0), route: 'bills' },
      { key: 'expiring-bpa', labelKey: 'PUR_HOME_KPI_EXPIRING_BPA', hintKey: 'PUR_HOME_KPI_EXPIRING_BPA_HINT', icon: 'layers', value: String(ov.expiring_blankets ?? 0), route: 'blanket-orders' },
      { key: 'active-sup', labelKey: 'PUR_HOME_KPI_ACTIVE_SUP', hintKey: 'PUR_HOME_KPI_ACTIVE_SUP_HINT', icon: 'check-circle', value: String(ov.active_suppliers ?? 0), route: 'suppliers' },
      { key: 'bank-hold', labelKey: 'PUR_HOME_KPI_BANK_HOLD', hintKey: 'PUR_HOME_KPI_BANK_HOLD_HINT', icon: 'shield', value: String(ov.pending_bank_changes ?? 0), route: 'suppliers' },
      { key: 'total-ap', labelKey: 'PUR_HOME_KPI_TOTAL_AP', hintKey: 'PUR_HOME_KPI_TOTAL_AP_HINT', icon: 'dollar-sign', value: formatMoney(ov.total_ap_outstanding), route: 'ap' },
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
    { value: '', label: this.i18n.t('PUR_COMMON_SELECT_PLACEHOLDER') },
    ...this.supplierLookup().map((s) => ({
      value: s.id,
      label: `${s.supplier_code} — ${s.name}`,
    })),
  ]);

  readonly poSelectOptions = computed<SelectOption[]>(() => [
    { value: '', label: this.i18n.t('PUR_COMMON_SELECT_PLACEHOLDER') },
    ...this.poLookup().map((p) => ({
      value: p.id,
      label: `${p.po_code} — ${p.supplier_name || ''}`.trim(),
    })),
  ]);

  readonly budgetPolicyOptions = computed<SelectOption[]>(() => [
    { value: 'WARN_ESCALATE', label: this.i18n.t('PUR_POLICY_WARN_ESCALATE') },
    { value: 'STRICT_BLOCK', label: this.i18n.t('PUR_POLICY_STRICT_BLOCK') },
  ]);

  readonly lcvMethodOptions = computed<SelectOption[]>(() => [
    { value: 'BY_VALUE', label: this.i18n.t('PUR_STATUS_BY_VALUE') },
    { value: 'BY_QUANTITY', label: this.i18n.t('PUR_STATUS_BY_QUANTITY') },
    { value: 'BY_WEIGHT_VOLUME', label: this.i18n.t('PUR_STATUS_BY_WEIGHT_VOLUME') },
  ]);

  readonly payTypeOptions = computed<SelectOption[]>(() => [
    { value: 'BILL_PAYMENT', label: this.i18n.t('PUR_STATUS_BILL_PAYMENT') },
    { value: 'PREPAYMENT', label: this.i18n.t('PUR_STATUS_PREPAYMENT') },
  ]);

  readonly payMethodOptions = computed<SelectOption[]>(() => [
    { value: 'BANK_TRANSFER', label: this.i18n.t('PUR_PAY_METHOD_BANK') },
    { value: 'CASH', label: this.i18n.t('PUR_PAY_METHOD_CASH') },
  ]);

  readonly retSourceOptions = computed<SelectOption[]>(() => [
    { value: 'QC_FAIL', label: this.i18n.t('PUR_RET_SOURCE_QC_FAIL') },
    { value: 'POST_RECEIPT', label: this.i18n.t('PUR_RET_SOURCE_POST_RECEIPT') },
  ]);

  readonly decisionOptions = computed<SelectOption[]>(() => [
    { value: 'APPROVE', label: this.i18n.t('PUR_COMMON_APPROVE') },
    { value: 'REJECT', label: this.i18n.t('PUR_COMMON_REJECT') },
  ]);

  readonly auditTabItems: TabItem[] = [
    { id: 'approvals', labelKey: 'PUR_AUDIT_TAB_APPROVALS' },
    { id: 'diffs', labelKey: 'PUR_AUDIT_TAB_DIFFS' },
    { id: 'lineage', labelKey: 'PUR_AUDIT_TAB_LINEAGE' },
  ];

  readonly drawerTitle = computed<string>(() => {
    switch (this.drawer()) {
      case 'supplier-create': return this.i18n.t('PUR_SUP_DRAWER_CREATE');
      case 'supplier-360': {
        const sup = this.selectedSupplier()?.supplier;
        return sup ? `${sup.supplier_code} — ${sup.name}` : this.i18n.t('PUR_SUP_DRAWER_360');
      }
      case 'budget-create': return this.i18n.t('PUR_BUD_DRAWER_CREATE');
      case 'budget-adjust': return this.i18n.t('PUR_BUD_DRAWER_ADJUST');
      case 'pr-create': return this.i18n.t('PUR_PR_DRAWER_CREATE');
      case 'rfq-create': return this.i18n.t('PUR_RFQ_DRAWER_CREATE');
      case 'rfq-quote': return this.i18n.t('PUR_RFQ_DRAWER_QUOTE');
      case 'bid-matrix': return this.i18n.t('PUR_RFQ_DRAWER_MATRIX');
      case 'blanket-create': return this.i18n.t('PUR_BPA_DRAWER_CREATE');
      case 'blanket-release': return this.i18n.t('PUR_BPA_DRAWER_RELEASE');
      case 'po-create': return this.i18n.t('PUR_PO_DRAWER_CREATE');
      case 'ses-create': return this.i18n.t('PUR_SES_DRAWER_CREATE');
      case 'landed-cost-create': return this.i18n.t('PUR_LC_DRAWER_CREATE');
      case 'bill-create': return this.i18n.t('PUR_BILL_DRAWER_CREATE');
      case 'bill-override': return this.i18n.t('PUR_BILL_DRAWER_OVERRIDE');
      case 'match': {
        const m = this.selectedMatch();
        return m ? `${this.i18n.t('PUR_BILL_DRAWER_MATCH')} — ${m.bill_code}` : this.i18n.t('PUR_BILL_DRAWER_MATCH');
      }
      case 'payment-create': return this.i18n.t('PUR_PAY_DRAWER_CREATE');
      case 'return-create': return this.i18n.t('PUR_RET_DRAWER_CREATE');
      case 'debit-refund': return this.i18n.t('PUR_RET_DRAWER_REFUND');
      case 'audit': return this.i18n.t('PUR_AUDIT_DRAWER_TITLE');
      default: return '';
    }
  });

  readonly rowMenuBuilder = (row: any): ContextMenuItem[] => {
    const def = this.activeScreenDef();
    if (!def) return [];
    const items: ContextMenuItem[] = [];
    const code = row?.[def.codeField];

    if (def.key === 'suppliers') {
      items.push({ id: 'open-360', labelKey: 'PUR_SUP_OPEN_360', icon: 'eye', action: () => this.openSupplier360(row.id) });
    }
    if (def.key === 'budgets') {
      items.push({
        id: 'adjust-budget',
        labelKey: 'PUR_BUD_ACT_ADJUST',
        icon: 'edit-2',
        action: () => {
          this.selectedRow.set(row);
          this.budgetNewLimit.set(String(row.budget_limit ?? 0));
          this.budgetAdjustReason.set('');
          this.openDrawer('budget-adjust');
        },
      });
    }
    if (def.key === 'requisitions') {
      if (row.status === 'DRAFT') {
        items.push({ id: 'submit-pr', labelKey: 'PUR_COMMON_SUBMIT', icon: 'send', action: () => this.submitPr(row.id) });
      }
      if (row.status === 'PENDING_APPROVAL') {
        items.push(
          { id: 'approve-pr', labelKey: 'PUR_COMMON_APPROVE', icon: 'check', action: () => this.decidePr(row.id, 'APPROVE') },
          { id: 'reject-pr', labelKey: 'PUR_COMMON_REJECT', icon: 'x', danger: true, action: () => this.decidePr(row.id, 'REJECT') },
        );
      }
    }
    if (def.key === 'rfqs') {
      items.push(
        { id: 'send-rfq', labelKey: 'PUR_RFQ_ACT_SEND', icon: 'mail', action: () => this.sendRfqInvites(row.id) },
        {
          id: 'enter-quote',
          labelKey: 'PUR_RFQ_ACT_QUOTE',
          icon: 'file-plus',
          action: () => {
            this.ensureSuppliers();
            this.selectedRow.set(row);
            this.openDrawer('rfq-quote');
          },
        },
        { id: 'bid-matrix', labelKey: 'PUR_RFQ_ACT_MATRIX', icon: 'table', action: () => this.openBidMatrix(row.id) },
        { id: 'bafo', labelKey: 'PUR_RFQ_ACT_BAFO', icon: 'rotate-cw', action: () => this.requoteRfq(row.id) },
      );
    }
    if (def.key === 'blanket-orders' && row.status === 'ACTIVE') {
      items.push(
        {
          id: 'release-po',
          labelKey: 'PUR_BPA_ACT_RELEASE',
          icon: 'file-plus',
          action: () => {
            this.selectedRow.set(row);
            this.openDrawer('blanket-release');
          },
        },
        { id: 'close-bpa', labelKey: 'PUR_BPA_ACT_CLOSE', icon: 'lock', danger: true, action: () => this.closeBlanket(row.id) },
      );
    }
    if (def.key === 'orders') {
      if (row.status === 'DRAFT') {
        items.push({ id: 'submit-po', labelKey: 'PUR_COMMON_SUBMIT', icon: 'send', action: () => this.submitPo(row.id) });
      }
      if (row.status === 'PENDING_APPROVAL') {
        items.push(
          { id: 'approve-po', labelKey: 'PUR_COMMON_APPROVE', icon: 'check', action: () => this.decidePo(row.id, 'APPROVE') },
          { id: 'reject-po', labelKey: 'PUR_COMMON_REJECT', icon: 'x', danger: true, action: () => this.decidePo(row.id, 'REJECT') },
        );
      }
    }
    if (def.key === 'ses' && row.status === 'PENDING_APPROVAL') {
      items.push(
        { id: 'approve-ses', labelKey: 'PUR_COMMON_APPROVE', icon: 'check', action: () => this.decideSes(row.id, 'APPROVE') },
        { id: 'reject-ses', labelKey: 'PUR_COMMON_REJECT', icon: 'x', danger: true, action: () => this.decideSes(row.id, 'REJECT') },
      );
    }
    if (def.key === 'landed-costs' && row.status === 'DRAFT') {
      items.push({ id: 'post-lcv', labelKey: 'PUR_BILL_ACT_POST', icon: 'check-circle', action: () => this.postLcv(row.id) });
    }
    if (def.key === 'bills') {
      items.push({ id: 'match-bill', labelKey: 'PUR_BILL_ACT_MATCH', icon: 'check-square', action: () => this.openMatch(row.id) });
      if (row.match_status === 'BLOCKED_MISMATCH') {
        items.push({
          id: 'override-bill',
          labelKey: 'PUR_BILL_ACT_OVERRIDE',
          icon: 'shield',
          action: () => {
            this.selectedRow.set(row);
            this.overrideReason.set('');
            this.openDrawer('bill-override');
          },
        });
      }
      if ((row.match_status === 'MATCHED' || row.match_status === 'OVERRIDE_APPROVED') && row.status !== 'POSTED') {
        items.push({ id: 'post-bill', labelKey: 'PUR_BILL_ACT_POST', icon: 'check-circle', action: () => this.postBill(row.id) });
      }
    }
    if (def.key === 'ap' && this.activeTab() === 'payments' && row.status !== 'REVERSED') {
      items.push({ id: 'reverse-pay', labelKey: 'PUR_PAY_ACT_REVERSE', icon: 'rotate-ccw', danger: true, action: () => this.reversePayment(row.id) });
    }
    if (def.key === 'returns') {
      if (this.activeTab() === 'debit-notes' && row.status !== 'APPLIED') {
        items.push({
          id: 'refund-dn',
          labelKey: 'PUR_RET_ACT_REFUND',
          icon: 'dollar-sign',
          action: () => {
            this.selectedRow.set(row);
            this.refundAmount.set(String(row.amount ?? 0));
            this.openDrawer('debit-refund');
          },
        });
      } else if (row.status === 'DRAFT') {
        items.push({ id: 'submit-ret', labelKey: 'PUR_RET_ACT_SUBMIT', icon: 'send', action: () => this.submitReturn(row.id) });
      }
    }
    if (DOC_OUTPUT_ENTITY_MAP[def.key] && row.id) {
      items.push({
        id: 'doc-output',
        labelKey: 'PUR_COMMON_DOC_OUTPUT',
        icon: 'printer',
        action: () => this.openDocOutput(DOC_OUTPUT_ENTITY_MAP[def.key], row.id),
      });
    }
    if (def.auditEntityType && row.id) {
      items.push({ id: 'audit', labelKey: 'PUR_COMMON_VIEW_AUDIT', icon: 'clock', action: () => this.openAudit(def.auditEntityType!, row.id) });
    }
    if (code) {
      items.push({ id: 'copy-code', labelKey: 'PUR_COMMON_COPY_CODE', icon: 'copy', action: () => this.copyCode(String(code)) });
    }
    if (def.statusField && row?.[def.statusField] && def.statusOptions?.length) {
      items.push({ id: 'filter-status', labelKey: 'PUR_COMMON_FILTER_BY_STATUS', icon: 'filter', action: () => this.onStatusChange(String(row[def.statusField!])) });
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
    this.closeDrawer();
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

  openDrawer(name: string): void {
    this.drawerError.set('');
    this.fieldErrors.set({});
    this.proofState.set({ photoDataUrl: null, signatureDataUrl: null });
    this.customFormState.set({ custom_fields_data: {}, form_version: 0 });
    this.lcvPreview.set([]);
    this.drawer.set(name);
  }

  closeDrawer(): void {
    this.drawer.set('');
    this.drawerError.set('');
    this.fieldErrors.set({});
  }

  fieldError(name: string): string {
    return this.fieldErrors()[name] ?? '';
  }

  clearFieldError(name: string): void {
    if (!this.fieldErrors()[name]) return;
    const next = { ...this.fieldErrors() };
    delete next[name];
    this.fieldErrors.set(next);
  }

  openDocOutput(entityType: string, entityId: string): void {
    this.docOutputEntityType.set(entityType);
    this.docOutputEntityId.set(entityId);
    this.docOutputOpen.set(true);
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

  private handleError(err: any, inDrawer = false): void {
    const msg = extractApiError(this.i18n, err);
    if (inDrawer) {
      this.drawerError.set(msg);
    } else {
      this.errorMessage.set(msg);
    }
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
      this.openDrawer('supplier-create');
    } else if (s === 'budgets') {
      this.openDrawer('budget-create');
    } else if (s === 'requisitions') {
      this.openDrawer('pr-create');
    } else if (s === 'rfqs') {
      this.ensureSuppliers();
      this.openDrawer('rfq-create');
    } else if (s === 'blanket-orders') {
      this.ensureSuppliers();
      this.openDrawer('blanket-create');
    } else if (s === 'orders') {
      this.ensureSuppliers();
      this.openDrawer('po-create');
    } else if (s === 'ses') {
      this.ensurePos();
      this.openDrawer('ses-create');
    } else if (s === 'landed-costs') {
      this.openDrawer('landed-cost-create');
    } else if (s === 'bills') {
      this.ensureSuppliers();
      this.ensurePos();
      this.openDrawer('bill-create');
    } else if (s === 'ap') {
      this.ensureSuppliers();
      this.openDrawer('payment-create');
    } else if (s === 'returns') {
      this.ensurePos();
      this.openDrawer('return-create');
    }
  }

  onRowClick(row: any): void {
    const s = this.activeScreen();
    if (s === 'suppliers') this.openSupplier360(row.id);
    else if (s === 'bills') this.openMatch(row.id);
    else if (s === 'rfqs') this.openBidMatrix(row.id);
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
      this.loadPaged(tab === 'pricelists' ? '/pricelists' : '/avl');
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
      this.loadPaged(tab === 'debit-notes' ? '/debit-notes' : '/returns');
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
        if (path === '/suppliers') this.supplierLookup.set(items);
        if (path === '/orders') this.poLookup.set(items);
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

  private ensureSuppliers(): void {
    if (this.supplierLookup().length > 0) return;
    this.api.get<PagedData<any>>('/suppliers', { page: 0, size: 100 }).subscribe({
      next: (r) => this.supplierLookup.set(r.data?.items ?? []),
    });
  }

  private ensurePos(): void {
    if (this.poLookup().length > 0) return;
    this.api.get<PagedData<any>>('/orders', { page: 0, size: 100 }).subscribe({
      next: (r) => this.poLookup.set(r.data?.items ?? []),
    });
  }

  openQuickCreate(kind: 'pr' | 'po' | 'supplier'): void {
    if (kind === 'supplier') {
      this.selectScreen('suppliers', true);
      this.openDrawer('supplier-create');
    } else if (kind === 'pr') {
      this.selectScreen('requisitions', true);
      this.openDrawer('pr-create');
    } else {
      this.ensureSuppliers();
      this.selectScreen('orders', true);
      this.openDrawer('po-create');
    }
  }

  openSupplier360(id: string): void {
    this.api.get<any>(`/suppliers/${id}`).subscribe({
      next: (r) => {
        this.selectedSupplier.set(r.data);
        this.openDrawer('supplier-360');
      },
      error: (e) => this.handleError(e),
    });
  }

  saveSupplier(): void {
    if (!this.supName().trim()) {
      this.fieldErrors.set({ supName: this.i18n.t('PUR_COMMON_REQUIRED') });
      return;
    }
    this.api.post<any>('/suppliers', {
      name: this.supName().trim(),
      tax_code: this.supTaxCode().trim() || null,
      group_code: this.supGroup().trim() || 'NVL',
      payment_term_code: 'NET30',
      address: this.supAddress().trim() || null,
      bank_name: this.supBankName().trim() || null,
      account_number: this.supBankNo().trim() || null,
      contact_name: this.supContactName().trim() || null,
      contact_email: this.supContactEmail().trim() || null,
    }).subscribe({
      next: () => {
        this.closeDrawer();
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
      error: (e) => this.handleError(e, true),
    });
  }

  submitBankChange(): void {
    const sup = this.selectedSupplier();
    if (!sup) return;
    if (!this.bankChangeName().trim() || !this.bankChangeNo().trim()) {
      this.fieldErrors.set({
        bankChangeName: !this.bankChangeName().trim() ? this.i18n.t('PUR_COMMON_REQUIRED') : '',
        bankChangeNo: !this.bankChangeNo().trim() ? this.i18n.t('PUR_COMMON_REQUIRED') : '',
      });
      return;
    }
    this.api.post<any>(`/suppliers/${sup.supplier.id}/change-requests`, {
      change_type: 'BANK_ACCOUNT',
      bank_name: this.bankChangeName().trim(),
      account_number: this.bankChangeNo().trim(),
      reason: this.bankChangeReason().trim() || 'Bank update',
    }).subscribe({
      next: () => {
        this.bankChangeName.set('');
        this.bankChangeNo.set('');
        this.bankChangeReason.set('');
        this.notify('PUR_COMMON_TOAST_SUBMITTED');
        this.openSupplier360(sup.supplier.id);
        this.loadCurrentScreen();
      },
      error: (e) => this.handleError(e, true),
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
      error: (e) => this.handleError(e, true),
    });
  }

  saveBudget(): void {
    const limit = Number(this.budgetLimit());
    if (!this.budgetDeptCode().trim() || !(limit > 0)) {
      this.fieldErrors.set({
        budgetDeptCode: !this.budgetDeptCode().trim() ? this.i18n.t('PUR_COMMON_REQUIRED') : '',
        budgetLimit: !(limit > 0) ? this.i18n.t('PUR_COMMON_INVALID_NUMBER') : '',
      });
      return;
    }
    this.api.post<any>('/budgets', {
      cost_center_code: this.budgetDeptCode().trim(),
      expense_category_code: this.budgetExpenseCat().trim() || 'GENERAL',
      period_type: 'MONTH',
      period_key: this.budgetPeriod().trim(),
      budget_limit: limit,
      over_budget_policy: this.budgetPolicy(),
    }).subscribe({
      next: () => {
        this.closeDrawer();
        this.notify('PUR_COMMON_TOAST_SAVED');
        this.loadCurrentScreen();
      },
      error: (e) => this.handleError(e, true),
    });
  }

  saveBudgetAdjust(): void {
    const row = this.selectedRow();
    const limit = Number(this.budgetNewLimit());
    if (!row || !(limit > 0)) {
      this.fieldErrors.set({ budgetNewLimit: this.i18n.t('PUR_COMMON_INVALID_NUMBER') });
      return;
    }
    this.api.post<any>(`/budgets/${row.id}/adjust`, {
      new_limit: limit,
      reason: this.budgetAdjustReason().trim() || 'Adjusted',
    }).subscribe({
      next: () => {
        this.closeDrawer();
        this.notify('PUR_COMMON_TOAST_SAVED');
        this.loadCurrentScreen();
      },
      error: (e) => this.handleError(e, true),
    });
  }

  savePr(): void {
    if (!this.prItemName().trim()) {
      this.fieldErrors.set({ prItemName: this.i18n.t('PUR_COMMON_REQUIRED') });
      return;
    }
    this.api.post<any>('/requisitions', {
      source_type: 'DEPARTMENT_PR',
      note: this.prNote(),
      lines: [{ item_type: 'STOCKABLE', item_name: this.prItemName().trim(), qty: Number(this.prQty()), estimated_unit_price: Number(this.prPrice()) }],
    }).subscribe({
      next: () => {
        this.closeDrawer();
        this.prItemName.set('');
        this.prNote.set('');
        this.notify('PUR_COMMON_TOAST_SAVED');
        this.loadCurrentScreen();
      },
      error: (e) => this.handleError(e, true),
    });
  }

  submitPr(id: string): void {
    this.api.post<any>(`/requisitions/${id}/submit`).subscribe({
      next: () => { this.notify('PUR_COMMON_TOAST_SUBMITTED'); this.loadCurrentScreen(); },
      error: (e) => this.handleError(e),
    });
  }

  decidePr(id: string, decision: string): void {
    this.api.post<any>(`/requisitions/${id}/decide`, { decision, comment: decision }).subscribe({
      next: () => { this.notify(decision === 'APPROVE' ? 'PUR_COMMON_TOAST_APPROVED' : 'PUR_COMMON_TOAST_REJECTED'); this.loadCurrentScreen(); },
      error: (e) => this.handleError(e),
    });
  }

  saveRfq(): void {
    if (!this.rfqTitle().trim() || !this.rfqItemName().trim()) {
      this.fieldErrors.set({
        rfqTitle: !this.rfqTitle().trim() ? this.i18n.t('PUR_COMMON_REQUIRED') : '',
        rfqItemName: !this.rfqItemName().trim() ? this.i18n.t('PUR_COMMON_REQUIRED') : '',
      });
      return;
    }
    this.api.post<any>('/rfqs', {
      title: this.rfqTitle().trim(),
      quote_deadline: this.rfqDeadline(),
      delivery_terms: this.rfqTerms(),
      supplier_ids: this.supplierLookup().slice(0, 2).map((s) => s.id),
      lines: [{ item_type: 'STOCKABLE', item_name: this.rfqItemName().trim(), base_uom_code: 'CAI', qty: Number(this.rfqQty()) }],
    }).subscribe({
      next: () => {
        this.closeDrawer();
        this.rfqTitle.set('');
        this.rfqItemName.set('');
        this.notify('PUR_COMMON_TOAST_SAVED');
        this.loadCurrentScreen();
      },
      error: (e) => this.handleError(e, true),
    });
  }

  saveRfqQuote(): void {
    const rfq = this.selectedRow();
    const firstLine = rfq?.lines?.[0];
    if (!rfq || !this.quoteSupplierId() || !firstLine) {
      this.fieldErrors.set({ quoteSupplierId: this.i18n.t('PUR_COMMON_REQUIRED') });
      return;
    }
    this.api.post<any>(`/rfqs/${rfq.id}/quotations`, {
      supplier_id: this.quoteSupplierId(),
      quote_no: this.quoteNo().trim() || 'Q-1',
      currency_code: 'VND',
      lead_time_days: Number(this.quoteLeadDays()),
      shipping_fee: Number(this.quoteShipping()),
      lines: [{ rfq_line_id: firstLine.id, quoted_uom_code: 'CAI', uom_factor: 1, quoted_unit_price: Number(this.quotePrice()), discount_pct: 0, tax_rate: 10 }],
    }).subscribe({
      next: (r) => {
        this.bidMatrix.set(r.data);
        this.openDrawer('bid-matrix');
        this.notify('PUR_COMMON_TOAST_SAVED');
      },
      error: (e) => this.handleError(e, true),
    });
  }

  requoteRfq(id: string): void {
    this.api.post<any>(`/rfqs/${id}/requote`, {
      new_deadline: new Date(Date.now() + 5 * 86400000).toISOString().slice(0, 10),
      note: 'BAFO',
    }).subscribe({
      next: () => { this.notify('PUR_COMMON_TOAST_BAFO'); this.loadCurrentScreen(); },
      error: (e) => this.handleError(e),
    });
  }

  saveBlanket(): void {
    if (!this.blanketSupplierId() || !this.blanketItemName().trim()) {
      this.fieldErrors.set({
        blanketSupplierId: !this.blanketSupplierId() ? this.i18n.t('PUR_COMMON_REQUIRED') : '',
        blanketItemName: !this.blanketItemName().trim() ? this.i18n.t('PUR_COMMON_REQUIRED') : '',
      });
      return;
    }
    this.api.post<any>('/blanket-orders', {
      supplier_id: this.blanketSupplierId(),
      cap_type: 'AMOUNT',
      max_amount: Number(this.blanketCap()),
      valid_from: this.blanketValidFrom(),
      valid_to: this.blanketValidTo(),
      lines: [{ item_type: 'STOCKABLE', item_name: this.blanketItemName().trim(), uom_code: 'CAI', agreed_unit_price: Number(this.blanketPrice()), max_qty: 1000 }],
    }).subscribe({
      next: () => {
        this.closeDrawer();
        this.blanketItemName.set('');
        this.notify('PUR_COMMON_TOAST_SAVED');
        this.loadCurrentScreen();
      },
      error: (e) => this.handleError(e, true),
    });
  }

  saveReleasePo(): void {
    const bpa = this.selectedRow();
    if (!bpa || !this.poItemName().trim()) {
      this.fieldErrors.set({ poItemName: this.i18n.t('PUR_COMMON_REQUIRED') });
      return;
    }
    this.api.post<any>(`/blanket-orders/${bpa.id}/release-po`, {
      supplier_id: bpa.supplier_id,
      lines: [{ item_type: 'STOCKABLE', item_name: this.poItemName().trim(), ordered_qty: Number(this.poQty()), unit_price: Number(this.poPrice()), tax_rate: 10 }],
    }).subscribe({
      next: () => {
        this.closeDrawer();
        this.poItemName.set('');
        this.notify('PUR_COMMON_TOAST_SAVED');
        this.loadCurrentScreen();
      },
      error: (e) => this.handleError(e, true),
    });
  }

  closeBlanket(id: string): void {
    this.api.post<any>(`/blanket-orders/${id}/close`).subscribe({
      next: () => { this.notify('PUR_COMMON_TOAST_CLOSED'); this.loadCurrentScreen(); },
      error: (e) => this.handleError(e),
    });
  }

  savePo(): void {
    if (!this.poSupplierId() || !this.poItemName().trim()) {
      this.fieldErrors.set({
        poSupplierId: !this.poSupplierId() ? this.i18n.t('PUR_COMMON_REQUIRED') : '',
        poItemName: !this.poItemName().trim() ? this.i18n.t('PUR_COMMON_REQUIRED') : '',
      });
      return;
    }
    this.api.post<any>('/orders', {
      supplier_id: this.poSupplierId(),
      lines: [{ item_type: 'STOCKABLE', item_name: this.poItemName().trim(), ordered_qty: Number(this.poQty()), unit_price: Number(this.poPrice()), tax_rate: 10 }],
    }).subscribe({
      next: () => {
        this.closeDrawer();
        this.poItemName.set('');
        this.notify('PUR_COMMON_TOAST_SAVED');
        this.loadCurrentScreen();
      },
      error: (e) => this.handleError(e, true),
    });
  }

  submitPo(id: string): void {
    this.api.post<any>(`/orders/${id}/submit`).subscribe({
      next: () => { this.notify('PUR_COMMON_TOAST_SUBMITTED'); this.loadCurrentScreen(); },
      error: (e) => this.handleError(e),
    });
  }

  decidePo(id: string, decision: string): void {
    this.api.post<any>(`/orders/${id}/decide`, { decision, comment: decision }).subscribe({
      next: () => { this.notify(decision === 'APPROVE' ? 'PUR_COMMON_TOAST_APPROVED' : 'PUR_COMMON_TOAST_REJECTED'); this.loadCurrentScreen(); },
      error: (e) => this.handleError(e),
    });
  }

  saveSes(): void {
    const po = this.poLookup().find((p) => p.id === this.sesPoId());
    const firstLine = po?.lines?.[0];
    if (!this.sesPoId()) {
      this.fieldErrors.set({ sesPoId: this.i18n.t('PUR_COMMON_REQUIRED') });
      return;
    }
    this.api.post<any>('/ses', {
      po_id: this.sesPoId(),
      acceptance_date: this.sesDate(),
      note: this.sesNote(),
      lines: firstLine ? [{ po_line_id: firstLine.id, accepted_qty: Number(this.sesAcceptedQty()), completion_pct: 100, unit_price: firstLine.unit_price }] : [],
    }).subscribe({
      next: () => {
        this.closeDrawer();
        this.sesNote.set('');
        this.notify('PUR_COMMON_TOAST_SAVED');
        this.loadCurrentScreen();
      },
      error: (e) => this.handleError(e, true),
    });
  }

  decideSes(id: string, decision: string): void {
    this.api.post<any>(`/ses/${id}/decide`, { decision, comment: decision }).subscribe({
      next: () => { this.notify(decision === 'APPROVE' ? 'PUR_COMMON_TOAST_APPROVED' : 'PUR_COMMON_TOAST_REJECTED'); this.loadCurrentScreen(); },
      error: (e) => this.handleError(e),
    });
  }

  previewLcv(): void {
    this.api.post<any>('/landed-costs/preview', {
      allocation_method: this.lcvMethod(),
      total_charge_amount: Number(this.lcvCharge()),
      note: this.lcvNote(),
      items: [{ gr_voucher_code: this.lcvGrCode(), base_value: Number(this.lcvBaseValue()), weight: 1 }],
    }).subscribe({
      next: (r) => this.lcvPreview.set(r.data?.items ?? []),
      error: (e) => this.handleError(e, true),
    });
  }

  saveLcv(): void {
    const charge = Number(this.lcvCharge());
    if (!(charge > 0)) {
      this.fieldErrors.set({ lcvCharge: this.i18n.t('PUR_COMMON_INVALID_NUMBER') });
      return;
    }
    this.api.post<any>('/landed-costs', {
      allocation_method: this.lcvMethod(),
      total_charge_amount: charge,
      note: this.lcvNote(),
      items: [{ gr_voucher_code: this.lcvGrCode(), base_value: Number(this.lcvBaseValue()), weight: 1 }],
    }).subscribe({
      next: () => {
        this.closeDrawer();
        this.notify('PUR_COMMON_TOAST_SAVED');
        this.loadCurrentScreen();
      },
      error: (e) => this.handleError(e, true),
    });
  }

  postLcv(id: string): void {
    this.api.post<any>(`/landed-costs/${id}/post`).subscribe({
      next: () => { this.notify('PUR_COMMON_TOAST_POSTED'); this.loadCurrentScreen(); },
      error: (e) => this.handleError(e),
    });
  }

  saveBill(): void {
    if (!this.billSupplierId() || !this.billNumber().trim() || !this.billItemName().trim()) {
      this.fieldErrors.set({
        billSupplierId: !this.billSupplierId() ? this.i18n.t('PUR_COMMON_REQUIRED') : '',
        billNumber: !this.billNumber().trim() ? this.i18n.t('PUR_COMMON_REQUIRED') : '',
        billItemName: !this.billItemName().trim() ? this.i18n.t('PUR_COMMON_REQUIRED') : '',
      });
      return;
    }
    this.api.post<any>('/bills', {
      supplier_id: this.billSupplierId(),
      po_id: this.billPoId() || null,
      invoice_series: this.billSeries().trim(),
      invoice_number: this.billNumber().trim(),
      invoice_date: this.billDate(),
      due_date: this.billDueDate(),
      lines: [{ item_name: this.billItemName().trim(), billed_uom_code: 'CAI', uom_factor: 1, billed_qty: Number(this.billQty()), billed_unit_price: Number(this.billPrice()), tax_rate: 10 }],
    }).subscribe({
      next: () => {
        this.closeDrawer();
        this.billNumber.set('');
        this.billItemName.set('');
        this.notify('PUR_COMMON_TOAST_SAVED');
        this.loadCurrentScreen();
      },
      error: (e) => this.handleError(e, true),
    });
  }

  saveBillOverride(): void {
    const row = this.selectedRow();
    if (!row || !this.overrideReason().trim()) {
      this.fieldErrors.set({ overrideReason: this.i18n.t('PUR_COMMON_REQUIRED') });
      return;
    }
    this.api.post<any>(`/bills/${row.id}/variance-override/decide`, {
      decision: this.overrideDecision(),
      reason: this.overrideReason().trim(),
    }).subscribe({
      next: () => {
        this.closeDrawer();
        this.notify('PUR_COMMON_TOAST_OVERRIDE');
        this.loadCurrentScreen();
      },
      error: (e) => this.handleError(e, true),
    });
  }

  savePayment(): void {
    const amount = Number(this.payAmount());
    if (!this.paySupplierId() || !(amount > 0)) {
      this.fieldErrors.set({
        paySupplierId: !this.paySupplierId() ? this.i18n.t('PUR_COMMON_REQUIRED') : '',
        payAmount: !(amount > 0) ? this.i18n.t('PUR_COMMON_INVALID_NUMBER') : '',
      });
      return;
    }
    this.api.post<any>('/payments', {
      supplier_id: this.paySupplierId(),
      payment_type: this.payType(),
      method_code: this.payMethod(),
      payment_date: this.payDate(),
      amount,
      note: this.payNote(),
    }).subscribe({
      next: () => {
        this.closeDrawer();
        this.payNote.set('');
        this.notify('PUR_COMMON_TOAST_SAVED');
        this.loadCurrentScreen();
      },
      error: (e) => this.handleError(e, true),
    });
  }

  reversePayment(id: string): void {
    this.api.post<any>(`/payments/${id}/reverse`, { reason: 'Reversed' }).subscribe({
      next: () => { this.notify('PUR_COMMON_TOAST_REVERSED'); this.loadCurrentScreen(); },
      error: (e) => this.handleError(e),
    });
  }

  saveReturn(): void {
    if (!this.retPoId() || !this.retReason().trim()) {
      this.fieldErrors.set({
        retPoId: !this.retPoId() ? this.i18n.t('PUR_COMMON_REQUIRED') : '',
        retReason: !this.retReason().trim() ? this.i18n.t('PUR_COMMON_REQUIRED') : '',
      });
      return;
    }
    this.api.post<any>('/returns', {
      po_id: this.retPoId(),
      return_source_type: this.retSource(),
      return_reason: this.retReason().trim(),
      lines: [{ return_qty: Number(this.retQty()), condition_code: 'DEFECTIVE' }],
    }).subscribe({
      next: () => {
        this.closeDrawer();
        this.retReason.set('');
        this.notify('PUR_COMMON_TOAST_SAVED');
        this.loadCurrentScreen();
      },
      error: (e) => this.handleError(e, true),
    });
  }

  submitReturn(id: string): void {
    this.api.post<any>(`/returns/${id}/submit`).subscribe({
      next: () => { this.notify('PUR_COMMON_TOAST_SUBMITTED'); this.loadCurrentScreen(); },
      error: (e) => this.handleError(e),
    });
  }

  saveRefund(): void {
    const row = this.selectedRow();
    const amount = Number(this.refundAmount());
    if (!row || !(amount > 0)) {
      this.fieldErrors.set({ refundAmount: this.i18n.t('PUR_COMMON_INVALID_NUMBER') });
      return;
    }
    this.api.post<any>(`/debit-notes/${row.id}/refund-receipt`, {
      amount,
      note: this.refundNote(),
    }).subscribe({
      next: () => {
        this.closeDrawer();
        this.notify('PUR_COMMON_TOAST_REFUNDED');
        this.loadCurrentScreen();
      },
      error: (e) => this.handleError(e, true),
    });
  }

  openBidMatrix(rfqId: string): void {
    this.api.get<any>(`/rfqs/${rfqId}/comparison`).subscribe({
      next: (r) => { this.bidMatrix.set(r.data); this.openDrawer('bid-matrix'); },
      error: (e) => this.handleError(e),
    });
  }

  sendRfqInvites(rfqId: string): void {
    this.api.post<any>(`/rfqs/${rfqId}/send-invitations`).subscribe({
      next: () => { this.notify('PUR_COMMON_TOAST_SENT'); this.loadCurrentScreen(); },
      error: (e) => this.handleError(e),
    });
  }

  openMatch(billId: string): void {
    this.api.get<any>(`/bills/${billId}/three-way-match`).subscribe({
      next: (r) => { this.selectedMatch.set(r.data); this.openDrawer('match'); },
      error: (e) => this.handleError(e),
    });
  }

  rerunMatch(billId: string): void {
    this.api.post<any>(`/bills/${billId}/rerun-match`).subscribe({
      next: (r) => { this.selectedMatch.set(r.data); this.notify('PUR_COMMON_TOAST_MATCHED'); this.loadCurrentScreen(); },
      error: (e) => this.handleError(e, true),
    });
  }

  postBill(billId: string): void {
    this.api.post<any>(`/bills/${billId}/post`).subscribe({
      next: () => { this.closeDrawer(); this.notify('PUR_COMMON_TOAST_POSTED'); this.loadCurrentScreen(); },
      error: (e) => this.handleError(e, true),
    });
  }

  openAudit(entityType: string, id: string): void {
    this.api.get<any>(`/audit/${entityType}/${id}`).subscribe({
      next: (r) => { this.auditData.set(r.data); this.auditTab.set('approvals'); this.openDrawer('audit'); },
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
      next: (r) => { this.policy.set(r.data); this.notify('PUR_COMMON_TOAST_SAVED'); this.loadCurrentScreen(); },
      error: (e) => this.handleError(e),
    });
  }

  bootstrapDefaults(): void {
    this.api.post<any>('/settings/bootstrap-defaults').subscribe({
      next: () => { this.notify('PUR_COMMON_TOAST_SYNCED'); this.loadCurrentScreen(); },
      error: (e) => this.handleError(e),
    });
  }

  seedDemoData(): void {
    this.api.post<any>('/settings/demo-data/seed').subscribe({
      next: () => { this.notify('PUR_COMMON_TOAST_DEMO_SEEDED'); this.loadCurrentScreen(); },
      error: (e) => this.handleError(e),
    });
  }

  resetDemoData(): void {
    this.api.post<any>('/settings/demo-data/reset', { confirm: this.resetConfirmText() }).subscribe({
      next: () => { this.resetConfirmText.set(''); this.notify('PUR_COMMON_TOAST_DEMO_RESET'); this.loadCurrentScreen(); },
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
