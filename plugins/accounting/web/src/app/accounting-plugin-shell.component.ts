import { CommonModule } from '@angular/common';
import {
  Component,
  ElementRef,
  HostListener,
  Input,
  OnChanges,
  OnInit,
  SimpleChanges,
  computed,
  inject,
  signal,
} from '@angular/core';
import {
  ColorVariant,
  ContextMenuComponent,
  ContextMenuItem,
  ContextMenuService,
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
  TabItem,
  TabStripComponent,
  TranslatePipe,
  emitModuleRouteChange,
} from '@shared';
import { AccountingApiService, ListData, PagedData } from './core/accounting-api.service';
import { ACCOUNTING_SCREENS, AccScreenDef } from './core/accounting-screen-configs';
import { extractApiError, formatMoney, statusBadgeVariant, statusLabel } from './core/accounting-display.util';
import { AccountingNavComponent } from './components/accounting-nav.component';
import { AccountingDataViewComponent } from './components/accounting-data-view.component';
import { AccountingDocOutputDrawerComponent } from './components/accounting-doc-output-drawer.component';
import { AccountingAuditDrawerComponent } from './components/accounting-audit-drawer.component';
import { AccountingFormSchemaComponent, AccFormPayload } from './components/accounting-form-schema.component';
import { AccountingProofCaptureComponent, AccProofPayload } from './components/accounting-proof-capture.component';
import { AccountingHomeComponent } from './components/accounting-home.component';
import { AccountingTreasuryOpsPanelComponent } from './components/accounting-treasury-ops-panel.component';
import { AccountingGlFsPanelComponent } from './components/accounting-gl-fs-panel.component';
import { moduleAppUrl, openInOfficeWebApp } from './core/accounting-office-helper';

const VALID_SCREENS = new Set([
  'home', 'setup', 'treasury-setup', 'requests', 'cashbook', 'advances',
  'bank-recon', 'ar-ap', 'payment-runs', 'posting-matrix', 'gl', 'assets',
  'vat', 'closing', 'fs-dossiers', 'equity-ipo', 'rpt-disclosure',
  'consolidation', 'settings',
]);

@Component({
  selector: 'app-accounting-shell',
  standalone: true,
  imports: [
    CommonModule,
    TranslatePipe,
    AccountingNavComponent,
    AccountingDataViewComponent,
    AccountingDocOutputDrawerComponent,
    AccountingAuditDrawerComponent,
    AccountingFormSchemaComponent,
    AccountingProofCaptureComponent,
    AccountingHomeComponent,
    AccountingTreasuryOpsPanelComponent,
    AccountingGlFsPanelComponent,
    PageHeaderComponent,
    SharpButtonComponent,
    SharpInputComponent,
    SharpSelectComponent,
    SharpToggleComponent,
    IconComponent,
    DrawerComponent,
    FormGridComponent,
    TabStripComponent,
    ContextMenuComponent,
  ],
  host: { id: 'accounting-root', class: 'acc-embed flex h-full min-h-0 min-w-0 flex-1 flex-col bg-surface text-ink' },
  templateUrl: './accounting-plugin-shell.component.html',
})
export class AccountingPluginShellComponent implements OnInit, OnChanges {
  private api = inject(AccountingApiService);
  private i18n = inject(I18nService);
  private host = inject(ElementRef<HTMLElement>);
  private contextMenu = inject(ContextMenuService);

  @Input() routePath = '';
  @Input() tenantId = '';
  @Input() userId = '';

  readonly isMobile = signal(false);
  readonly activeScreen = signal<string>('home');
  readonly loading = signal(false);
  readonly toast = signal('');
  readonly errorText = signal('');

  // Overview
  readonly overview = signal<any>(null);
  readonly readiness = signal<any>(null);
  readonly policy = signal<any>(null);

  // Table state (URL synced)
  readonly rows = signal<Record<string, any>[]>([]);
  readonly totalItems = signal(0);
  readonly page = signal(0);
  readonly size = signal(100);
  readonly statusFilter = signal('');
  readonly searchQuery = signal('');

  // Drawers
  readonly createOpen = signal(false);
  readonly createBusy = signal(false);
  readonly createError = signal('');
  readonly formState = signal<Record<string, string>>({});
  readonly formPayload = signal<AccFormPayload>({ formId: null, formVersion: null, customFields: {} });
  readonly proofPayload = signal<AccProofPayload>({ photoDataUrl: null, signatureDataUrl: null });

  readonly auditTarget = signal<{ entityType: string; entityId: string } | null>(null);
  readonly docTarget = signal<{ entityType: string; entityId: string } | null>(null);
  readonly detailDossier = signal<any>(null);
  readonly dossierTab = signal('b01');
  readonly executeTarget = signal<Record<string, any> | null>(null);
  readonly resetOpen = signal(false);
  readonly resetConfirm = signal('');

  // Context menu handled via shared ContextMenuService
  readonly treasuryOpsScreens = new Set(['setup', 'treasury-setup', 'requests', 'cashbook', 'advances', 'bank-recon', 'ar-ap', 'payment-runs']);
  readonly glFsScreens = new Set(['posting-matrix', 'gl', 'assets', 'vat', 'closing', 'equity-ipo', 'rpt-disclosure', 'consolidation']);
  readonly stornoTarget = signal<Record<string, any> | null>(null);
  readonly stornoReason = signal('');
  readonly ajeType = signal('AJE');
  readonly ajeDr = signal('642');
  readonly ajeCr = signal('335');
  readonly ajeAmt = signal('');
  readonly ajeReason = signal('');

  // Policy editable fields
  readonly polMode = signal('VAS_TT133');
  readonly polCashLiq = signal('STRICT_BLOCK');
  readonly polBankLiq = signal('WARN_WITH_APPROVAL');
  readonly polMaxAdv = signal('50000000');
  readonly polAdvDays = signal('15');
  readonly polBlockOverdue = signal(false);
  readonly polFourEyes = signal('5000000');
  readonly polCitRate = signal('20');
  readonly polPublicListed = signal(false);
  readonly polSodRelaxed = signal(false);
  readonly polSodReason = signal('');

  // Extra data
  readonly closingChecklist = signal<any>(null);
  readonly ifrsRecon = signal<any>(null);
  readonly pnlReport = signal<any>(null);

  readonly currentDef = computed<AccScreenDef | null>(() => ACCOUNTING_SCREENS[this.activeScreen()] ?? null);

  readonly isPublicListed = computed<boolean>(() =>
    Boolean(this.overview()?.is_public_listed_company ?? this.policy()?.is_public_listed_company ?? true));

  readonly headerTitleKey = computed<string>(() => {
    const s = this.activeScreen();
    if (s === 'home') return 'ACC_HOME_TITLE';
    if (s === 'settings') return 'ACC_SETTINGS_TITLE';
    return this.currentDef()?.titleKey ?? 'ACC_SCREEN_TITLE';
  });

  readonly headerInfoKey = computed<string>(() => {
    const s = this.activeScreen();
    if (s === 'home') return 'ACC_HOME_INFO';
    if (s === 'settings') return 'ACC_SETTINGS_INFO';
    return this.currentDef()?.infoKey ?? 'ACC_HOME_INFO';
  });

  readonly modeOptions = computed<SelectOption[]>(() => [
    { value: 'CASHBOOK_ONLY', label: this.i18n.t('ACC_MODE_CASHBOOK_ONLY') },
    { value: 'VAS_TT133', label: this.i18n.t('ACC_MODE_VAS_TT133') },
    { value: 'VAS_TT200', label: this.i18n.t('ACC_MODE_VAS_TT200') },
  ]);

  readonly liqOptions = computed<SelectOption[]>(() => [
    { value: 'STRICT_BLOCK', label: this.i18n.t('ACC_LIQ_STRICT_BLOCK') },
    { value: 'WARN_WITH_APPROVAL', label: this.i18n.t('ACC_LIQ_WARN_WITH_APPROVAL') },
  ]);

  readonly dossierTabs: TabItem[] = [
    { id: 'b01', labelKey: 'ACC_FS_TAB_B01' },
    { id: 'b02', labelKey: 'ACC_FS_TAB_B02' },
    { id: 'b03_direct', labelKey: 'ACC_FS_TAB_B03_DIRECT' },
    { id: 'b03_indirect', labelKey: 'ACC_FS_TAB_B03_INDIRECT' },
    { id: 'notes', labelKey: 'ACC_FS_TAB_NOTES' },
    { id: 'aje', labelKey: 'ACC_FS_TAB_AJE' },
  ];

  private buildCtxItems(row: Record<string, any>): ContextMenuItem[] {
    const def = this.currentDef();
    if (!def || !row) return [];
    const items: ContextMenuItem[] = [];
    if (def.auditEntityType) {
      items.push({ id: 'audit', labelKey: 'ACC_ACT_AUDIT', icon: 'clock', action: () => this.onCtxSelectId('audit', row) });
    }
    if (def.docEntityType) {
      items.push({ id: 'doc', labelKey: 'ACC_ACT_PRINT', icon: 'printer', action: () => this.onCtxSelectId('doc', row) });
    }
    if (def.key === 'cashbook' && row['status'] === 'APPROVED') {
      items.push({ id: 'execute', labelKey: 'ACC_ACT_EXECUTE', icon: 'check-circle', action: () => this.onCtxSelectId('execute', row) });
    }
    if (def.key === 'cashbook' && row['status'] === 'DRAFT') {
      items.push({ id: 'approve', labelKey: 'ACC_ACT_APPROVE', icon: 'check-square', action: () => this.onCtxSelectId('approve', row) });
    }
    if (def.key === 'requests' && row['status'] === 'DRAFT') {
      items.push({ id: 'submit', labelKey: 'ACC_ACT_SUBMIT', icon: 'send', action: () => this.onCtxSelectId('submit', row) });
    }
    if (def.key === 'requests' && row['status'] === 'PENDING_APPROVAL') {
      items.push({ id: 'approve', labelKey: 'ACC_ACT_APPROVE', icon: 'check-square', action: () => this.onCtxSelectId('approve', row) });
    }
    if (def.key === 'requests' && row['workflow_instance_id']) {
      items.push({ id: 'open_wf', labelKey: 'ACC_LINK_WORKFLOW_OPEN', icon: 'external-link', action: () => this.onCtxSelectId('open_wf', row) });
    }
    if (def.key === 'cashbook' && row['status'] === 'EXECUTED') {
      items.push({ id: 'reverse', labelKey: 'ACC_ACT_REVERSE', icon: 'rotate-ccw', action: () => this.onCtxSelectId('reverse', row) });
    }
    if (def.key === 'payment-runs' && (row['status'] === 'APPROVED' || row['status'] === 'EXPORTED')) {
      items.push({ id: 'export_office', labelKey: 'ACC_DOC_BTN_OPEN_OFFICE', icon: 'external-link', action: () => this.onCtxSelectId('export_office', row) });
    }
    if (def.key === 'fs-dossiers') {
      items.push({ id: 'view_fs', labelKey: 'ACC_ACT_VIEW', icon: 'eye', action: () => this.onCtxSelectId('view_fs', row) });
      items.push({ id: 'fs_office_csv', labelKey: 'ACC_DOC_BTN_OPEN_OFFICE', icon: 'external-link', action: () => this.onCtxSelectId('fs_office_csv', row) });
      if (row['status'] !== 'AUDITED_PUBLISHED') {
        items.push({ id: 'publish_fs', labelKey: 'ACC_ACT_PUBLISH', icon: 'check-circle', action: () => this.onCtxSelectId('publish_fs', row) });
      }
    }
    if (def.key === 'setup' && row['status'] === 'PENDING_APPROVAL') {
      items.push({ id: 'approve_coa', labelKey: 'ACC_ACT_APPROVE', icon: 'check-square', action: () => this.onCtxSelectId('approve_coa', row) });
    }
    if (def.key === 'posting-matrix' && row['status'] === 'PENDING_APPROVAL') {
      items.push({ id: 'approve_rule', labelKey: 'ACC_ACT_APPROVE', icon: 'check-square', action: () => this.onCtxSelectId('approve_rule', row) });
    }
    return items;
  }

  readonly currentOfficeExport = computed<{ url: string; file: string } | null>(() => {
    switch (this.activeScreen()) {
      case 'gl': return { url: '/api/v1/accounting/exports/trial-balance.csv', file: 'trial-balance.csv' };
      case 'ar-ap': return { url: '/api/v1/accounting/exports/ar-ap-aging.csv?item_type=AR', file: 'aging-AR.csv' };
      case 'vat': return { url: '/api/v1/accounting/exports/vat-register.csv', file: 'vat-register.csv' };
      default: return null;
    }
  });

  readonly currentStatusOptions = computed<SelectOption[]>(() => {
    const def = this.currentDef();
    if (!def?.statusField) return [];
    const base: SelectOption[] = [{ value: '', label: this.i18n.t('ACC_FILTER_ALL_STATUS') }];
    const codes = def.key === 'bank-recon'
      ? ['UNMATCHED', 'MATCHED']
      : def.key === 'fs-dossiers'
        ? ['SELF_PREPARED', 'PUBLISHED_PRE_AUDIT', 'UNDER_AUDIT_REVIEW', 'AUDITED_PUBLISHED']
        : ['DRAFT', 'PENDING_APPROVAL', 'APPROVED', 'EXECUTED', 'POSTED', 'REJECTED', 'REVERSED', 'OPEN', 'SETTLED'];
    return [...base, ...codes.map((c) => ({ value: c, label: this.label(c) }))];
  });

  readonly kpiCards = computed(() => {
    const ov = this.overview();
    if (!ov) return [];
    return [
      { key: 'physical', labelKey: 'ACC_KPI_PHYSICAL', icon: 'dollar-sign', value: formatMoney(ov.physical_balance), route: 'cashbook' },
      { key: 'pending_in', labelKey: 'ACC_KPI_PENDING_IN', icon: 'arrow-down', value: formatMoney(ov.pending_inflow), route: 'requests' },
      { key: 'committed_out', labelKey: 'ACC_KPI_COMMITTED_OUT', icon: 'arrow-up', value: formatMoney(ov.committed_outflow), route: 'cashbook' },
      { key: 'available', labelKey: 'ACC_KPI_AVAILABLE', icon: 'check-circle', value: formatMoney(ov.available_liquidity), route: 'treasury-setup' },
      { key: 'nwc', labelKey: 'ACC_KPI_NWC', icon: 'layers', value: formatMoney(ov.net_working_capital), route: 'ar-ap' },
    ];
  });

  ngOnInit(): void {
    this.updateViewport();
    const initial = this.parseInitialScreen();
    this.activeScreen.set(initial);
    if (typeof window !== 'undefined') {
      const sp = new URLSearchParams(window.location.search);
      const q = sp.get('q');
      const p = Number(sp.get('page'));
      const s = Number(sp.get('size'));
      if (q) this.searchQuery.set(q);
      if (!Number.isNaN(p) && p >= 0) this.page.set(p);
      if ([20, 50, 100, 200].includes(s)) this.size.set(s);
    }
    this.loadOverview();
    this.loadScreenData();
  }

  private urlBasePrefix(): string {
    if (typeof window !== 'undefined' && window.location.pathname.includes('/settings/apps/accounting')) {
      return '/settings/apps/accounting';
    }
    return '/apps/accounting';
  }

  private parseScreenFrom(raw: string): string {
    const clean = (raw || '').split('?')[0].split('#')[0].trim();
    const afterApps = clean.match(/\/apps\/accounting(?:\/([a-z0-9-]+))?/i);
    if (afterApps) {
      const c = afterApps[1] || 'home';
      return VALID_SCREENS.has(c) ? c : 'home';
    }
    const bare = clean.replace(/^\/+/, '').split('/')[0];
    return VALID_SCREENS.has(bare) ? bare : 'home';
  }

  ngOnChanges(changes: SimpleChanges): void {
    if (changes['routePath'] && !changes['routePath'].firstChange) {
      const next = this.parseInitialScreen();
      if (next !== this.activeScreen()) {
        this.activeScreen.set(next);
        this.page.set(0);
        this.errorText.set('');
        this.loadScreenData();
      }
    }
  }

  private syncUrlQuery(): void {
    if (typeof window === 'undefined') return;
    const url = new URL(window.location.href);
    url.pathname = `${this.urlBasePrefix()}/${this.activeScreen()}`;
    if (this.searchQuery().trim()) url.searchParams.set('q', this.searchQuery().trim());
    else url.searchParams.delete('q');
    if (this.page() > 0) url.searchParams.set('page', String(this.page()));
    else url.searchParams.delete('page');
    if (this.size() !== 100) url.searchParams.set('size', String(this.size()));
    else url.searchParams.delete('size');
    window.history.replaceState(null, '', url.pathname + url.search);
  }

  @HostListener('window:resize')
  updateViewport(): void {
    this.isMobile.set(typeof window !== 'undefined' && window.innerWidth < 640);
  }

  private parseInitialScreen(): string {
    const loc = typeof window !== 'undefined' ? window.location.pathname : '';
    const fromInput = this.routePath ? this.parseScreenFrom(this.routePath) : '';
    if (this.routePath && this.routePath.replace(/^\/+/, '').length > 0 && fromInput !== 'home') {
      return fromInput;
    }
    return this.parseScreenFrom(loc);
  }

  navigate(screen: string): void {
    if (!VALID_SCREENS.has(screen)) return;
    this.activeScreen.set(screen);
    this.page.set(0);
    this.errorText.set('');
    this.saveContext();
    this.syncUrlQuery();
    const el = this.host.nativeElement as HTMLElement & { moduleKey?: string };
    emitModuleRouteChange(el, {
      moduleKey: el.moduleKey ?? 'accounting',
      path: `/${screen}`,
      query: {},
      source: 'web-component',
    });
    this.loadScreenData();
  }

  private saveContext(): void {
    try {
      const key = `openerp.ctx.v1.accounting.${this.tenantId || 'default'}.${this.userId || 'anon'}`;
      localStorage.setItem(key, JSON.stringify({ activeScreen: this.activeScreen() }));
    } catch { /* ignore storage errors */ }
  }

  loadOverview(): void {
    this.api.get<any>('/overview').subscribe({
      next: (res) => this.overview.set(res?.data ?? null),
      error: (err) => this.errorText.set(extractApiError(this.i18n, err)),
    });
  }

  loadScreenData(): void {
    const screen = this.activeScreen();
    if (screen === 'home') {
      this.loadOverview();
      this.api.get<any>('/reports/pnl').subscribe({ next: (r) => this.pnlReport.set(r?.data ?? null) });
      return;
    }
    if (screen === 'settings') {
      this.loadSettings();
      return;
    }
    const def = ACCOUNTING_SCREENS[screen];
    if (!def) return;
    this.loading.set(true);
    this.errorText.set('');
    const query: Record<string, string | number | undefined> = def.isPaged
      ? { page: this.page(), size: this.size(), status: this.statusFilter() || undefined }
      : {};
    this.api.get<PagedData<any> | ListData<any>>(def.endpoint, query).subscribe({
      next: (res) => {
        this.loading.set(false);
        const d: any = res?.data;
        this.rows.set(d?.items ?? []);
        this.totalItems.set(d?.total_items ?? (d?.items?.length ?? 0));
      },
      error: (err) => {
        this.loading.set(false);
        this.errorText.set(extractApiError(this.i18n, err));
      },
    });
    if (screen === 'closing') {
      const pk = new Date().toISOString().slice(0, 7);
      this.api.get<any>(`/closing/${pk}/checklist`).subscribe({
        next: (r) => this.closingChecklist.set(r?.data ?? null),
      });
    }
    if (screen === 'consolidation') {
      this.api.get<any>('/ifrs-adjustments/reconciliation').subscribe({
        next: (r) => this.ifrsRecon.set(r?.data ?? null),
      });
    }
  }

  loadSettings(): void {
    this.loading.set(true);
    this.api.get<any>('/settings/policy').subscribe({
      next: (res) => {
        this.loading.set(false);
        const p = res?.data;
        this.policy.set(p);
        if (p) {
          this.polMode.set(p.accounting_mode ?? 'VAS_TT133');
          this.polCashLiq.set(p.cash_liquidity_policy ?? 'STRICT_BLOCK');
          this.polBankLiq.set(p.bank_liquidity_policy ?? 'WARN_WITH_APPROVAL');
          this.polMaxAdv.set(String(p.max_advance_per_employee ?? 50000000));
          this.polAdvDays.set(String(p.advance_overdue_days_alert ?? 15));
          this.polBlockOverdue.set(Boolean(p.block_new_advance_if_overdue));
          this.polFourEyes.set(String(p.four_eyes_cash_threshold ?? 5000000));
          this.polCitRate.set(String(p.cit_rate_default ?? 20));
          this.polPublicListed.set(Boolean(p.is_public_listed_company));
          this.polSodRelaxed.set(Boolean(p.sod_relaxed_small_team));
          this.polSodReason.set(p.sod_relaxed_reason ?? '');
        }
      },
      error: (err) => {
        this.loading.set(false);
        this.errorText.set(extractApiError(this.i18n, err));
      },
    });
    this.api.get<any>('/settings/readiness').subscribe({
      next: (res) => this.readiness.set(res?.data ?? null),
    });
  }

  savePolicy(): void {
    this.errorText.set('');
    this.api.put<any>('/settings/policy', {
      accounting_mode: this.polMode(),
      cash_liquidity_policy: this.polCashLiq(),
      bank_liquidity_policy: this.polBankLiq(),
      max_advance_per_employee: Number(this.polMaxAdv() || 0),
      advance_overdue_days_alert: Number(this.polAdvDays() || 15),
      block_new_advance_if_overdue: this.polBlockOverdue(),
      four_eyes_cash_threshold: Number(this.polFourEyes() || 5000000),
      cit_rate_default: Number(this.polCitRate() || 20),
      is_public_listed_company: this.polPublicListed(),
      sod_relaxed_small_team: this.polSodRelaxed(),
      sod_relaxed_reason: this.polSodReason() || null,
    }).subscribe({
      next: () => {
        this.showToast('ACC_COMMON_SAVED');
        this.loadSettings();
        this.loadOverview();
      },
      error: (err) => this.errorText.set(extractApiError(this.i18n, err)),
    });
  }

  bootstrapDefaults(): void {
    this.api.post<any>('/settings/bootstrap-defaults', {}).subscribe({
      next: () => { this.showToast('ACC_COMMON_SAVED'); this.loadSettings(); },
      error: (err) => this.errorText.set(extractApiError(this.i18n, err)),
    });
  }

  seedDemo(): void {
    this.api.post<any>('/settings/demo-data/seed', {}).subscribe({
      next: () => { this.showToast('ACC_DEMO_SEEDED'); this.loadSettings(); this.loadOverview(); },
      error: (err) => this.errorText.set(extractApiError(this.i18n, err)),
    });
  }

  resetDemo(): void {
    this.api.post<any>('/settings/demo-data/reset', { confirm: this.resetConfirm() }).subscribe({
      next: () => {
        this.resetOpen.set(false);
        this.resetConfirm.set('');
        this.showToast('ACC_DEMO_RESET');
        this.loadSettings();
        this.loadOverview();
      },
      error: (err) => this.errorText.set(extractApiError(this.i18n, err)),
    });
  }

  // Create drawer
  openCreate(): void {
    this.formState.set({ currency_code: 'VND', account_type: 'CASH', direction: 'PAYMENT', normal_side: 'DEBIT' });
    this.createError.set('');
    this.createOpen.set(true);
  }

  setForm(key: string, val: string): void {
    this.formState.set({ ...this.formState(), [key]: val });
  }

  submitCreate(): void {
    const s = this.activeScreen();
    const f = this.formState();
    this.createBusy.set(true);
    this.createError.set('');
    let path = '';
    let body: unknown = {};
    if (s === 'setup') {
      path = '/accounts';
      body = { account_code: f['code'], name: f['name'], parent_code: f['parent_code'] || null, normal_side: f['normal_side'] || 'DEBIT' };
    } else if (s === 'treasury-setup') {
      path = '/cash-accounts';
      body = { code: f['code'], name: f['name'], account_type: f['account_type'] || 'CASH', currency_code: f['currency_code'] || 'VND', bank_name: f['bank_name'] || null, bank_bin: f['bank_bin'] || null, bank_account_no: f['bank_account_no'] || null, opening_balance: Number(f['amount'] || 0) };
    } else if (s === 'requests') {
      path = '/payment-requests';
      body = { direction: f['direction'] || 'PAYMENT', partner_name: f['partner_name'], currency_code: 'VND', reason: f['desc'], lines: [{ line_no: 1, cashflow_category_code: 'OPERATING_EXP', amount: Number(f['amount'] || 0), allocation_pct: 100 }] };
    } else if (s === 'ar-ap') {
      path = '/open-items';
      body = { item_type: f['item_type'] || 'AR', partner_name: f['partner_name'], source_doc_code: f['code'], original_amount: Number(f['amount'] || 0) };
    } else if (s === 'assets') {
      path = '/fixed-assets';
      body = { asset_code: f['code'], name: f['name'], asset_type: 'FIXED_TANGIBLE', original_cost: Number(f['amount'] || 0), useful_life_months: Number(f['months'] || 36) };
    } else if (s === 'vat') {
      path = '/vat-invoices';
      body = { direction: 'INPUT', partner_tax_code: f['tax_code'], partner_name: f['partner_name'], invoice_series: f['series'], invoice_number: f['code'], amount_before_tax: Number(f['amount'] || 0), vat_amount: Number(f['vat_amount'] || 0) };
    } else if (s === 'fs-dossiers') {
      path = '/fs-dossiers';
      body = { period_type: 'ANNUAL', period_key: f['period_key'] || String(new Date().getFullYear()) };
    } else {
      this.createBusy.set(false);
      return;
    }
    this.api.post<any>(path, body).subscribe({
      next: () => {
        this.createBusy.set(false);
        this.createOpen.set(false);
        this.showToast('ACC_COMMON_SAVED');
        this.loadScreenData();
      },
      error: (err) => {
        this.createBusy.set(false);
        this.createError.set(extractApiError(this.i18n, err));
      },
    });
  }

  onRowAction(ev: { row: Record<string, any>; action: string }): void {
    const def = this.currentDef();
    if (!def) return;
    if (ev.action === 'audit' && def.auditEntityType) {
      this.auditTarget.set({ entityType: def.auditEntityType, entityId: ev.row['id'] });
    } else if (ev.action === 'doc' && def.docEntityType) {
      this.docTarget.set({ entityType: def.docEntityType, entityId: ev.row['id'] });
    } else if (ev.action === 'more') {
      const items = this.buildCtxItems(ev.row);
      if (items.length) {
        const x = typeof window !== 'undefined' ? Math.max(16, window.innerWidth / 2 - 90) : 100;
        this.contextMenu.open({
          x,
          y: 180,
          items,
          ariaLabelKey: 'ACC_COL_ACTIONS',
          panelId: 'accounting-context-menu',
        });
      }
    }
  }

  onRowContext(ev: { event: MouseEvent; row: Record<string, any> }): void {
    const items = this.buildCtxItems(ev.row);
    if (!items.length) return;
    this.contextMenu.open({
      x: ev.event.clientX,
      y: ev.event.clientY,
      items,
      ariaLabelKey: 'ACC_COL_ACTIONS',
      panelId: 'accounting-context-menu',
    });
  }

  onCtxSelectId(itemId: string, row: Record<string, any>): void {
    const def = this.currentDef();
    if (!row || !def) return;
    if (itemId === 'audit' && def.auditEntityType) {
      this.auditTarget.set({ entityType: def.auditEntityType, entityId: row['id'] });
    } else if (itemId === 'doc' && def.docEntityType) {
      this.docTarget.set({ entityType: def.docEntityType, entityId: row['id'] });
    } else if (itemId === 'execute') {
      this.proofPayload.set({ photoDataUrl: null, signatureDataUrl: null });
      this.executeTarget.set(row);
    } else if (itemId === 'view_fs') {
      this.api.get<any>(`/fs-dossiers/${row['id']}`).subscribe({ next: (r) => this.detailDossier.set(r?.data ?? null) });
    } else if (itemId === 'submit') {
      this.api.post<any>(`/payment-requests/${row['id']}/submit`, {}).subscribe({ next: () => this.loadScreenData() });
    } else if (itemId === 'approve') {
      const ep = def.key === 'requests' ? `/payment-requests/${row['id']}/decide` : `/vouchers/${row['id']}/decide`;
      this.api.post<any>(ep, { decision: 'APPROVE' }).subscribe({
        next: () => { this.showToast('ACC_COMMON_SAVED'); this.loadScreenData(); },
        error: (err) => this.errorText.set(extractApiError(this.i18n, err)),
      });
    } else if (itemId === 'reverse') {
      this.stornoReason.set('');
      this.stornoTarget.set(row);
    } else if (itemId === 'open_wf') {
      if (typeof window !== 'undefined') window.open(moduleAppUrl('workflow'), '_blank');
    } else if (itemId === 'export_office') {
      openInOfficeWebApp(`/api/v1/accounting/exports/payment-runs/${row['id']}/bank.csv`, `${row['run_code'] || 'payment-run'}.csv`);
    } else if (itemId === 'fs_office_csv') {
      openInOfficeWebApp(`/api/v1/accounting/exports/fs-dossier/${row['id']}.csv`, `${row['dossier_code'] || 'fs-dossier'}.csv`);
    } else if (itemId === 'publish_fs') {
      this.api.post<any>(`/fs-dossiers/${row['id']}/approve`, {}).subscribe({
        next: () => { this.showToast('ACC_COMMON_SAVED'); this.loadScreenData(); },
        error: (err) => this.errorText.set(extractApiError(this.i18n, err)),
      });
    } else if (itemId === 'approve_coa') {
      this.api.post<any>(`/accounts/${row['id']}/decide`, { decision: 'APPROVE' }).subscribe({
        next: () => { this.showToast('ACC_COMMON_SAVED'); this.loadScreenData(); },
        error: (err) => this.errorText.set(extractApiError(this.i18n, err)),
      });
    } else if (itemId === 'approve_rule') {
      this.api.post<any>(`/posting-rules/${row['id']}/decide`, { decision: 'APPROVE' }).subscribe({
        next: () => { this.showToast('ACC_COMMON_SAVED'); this.loadScreenData(); },
        error: (err) => this.errorText.set(extractApiError(this.i18n, err)),
      });
    }
  }

  confirmStorno(): void {
    const row = this.stornoTarget();
    if (!row) return;
    this.api.post<any>(`/vouchers/${row['id']}/reverse`, { reason: this.stornoReason() || 'Reversal' }).subscribe({
      next: () => { this.stornoTarget.set(null); this.showToast('ACC_COMMON_SAVED'); this.loadScreenData(); this.loadOverview(); },
      error: (err) => this.errorText.set(extractApiError(this.i18n, err)),
    });
  }

  saveFsNote(dossierId: string, noteCode: string, text: string): void {
    this.api.put<any>(`/fs-dossiers/${dossierId}/notes/${noteCode}`, { narrative_text: text }).subscribe({
      next: () => this.showToast('ACC_COMMON_SAVED'),
      error: (err) => this.errorText.set(extractApiError(this.i18n, err)),
    });
  }

  createAuditAdj(dossierId: string): void {
    this.api.post<any>(`/fs-dossiers/${dossierId}/audit-adjustments`, {
      adj_type: this.ajeType(),
      debit_account: this.ajeDr(),
      credit_account: this.ajeCr(),
      amount: Number(this.ajeAmt() || 0),
      profit_impact: Number(this.ajeAmt() || 0),
      reason: this.ajeReason(),
    }).subscribe({
      next: () => {
        this.ajeAmt.set(''); this.ajeReason.set('');
        this.api.get<any>(`/fs-dossiers/${dossierId}`).subscribe({ next: (r) => this.detailDossier.set(r?.data ?? null) });
        this.showToast('ACC_COMMON_SAVED');
      },
      error: (err) => this.errorText.set(extractApiError(this.i18n, err)),
    });
  }

  openDossierOfficeDoc(dossierId: string): void {
    this.docTarget.set({ entityType: 'FS_DOSSIER', entityId: dossierId });
  }

  openDossierOfficeCsv(d: any): void {
    openInOfficeWebApp(`/api/v1/accounting/exports/fs-dossier/${d.id}.csv`, `${d.dossier_code || 'fs-dossier'}.csv`);
  }

  onStatusChange(st: string): void {
    this.statusFilter.set(st);
    this.page.set(0);
    this.loadScreenData();
  }

  onErrorMsg(msg: string): void {
    this.errorText.set(msg);
  }

  upgradeMode(): void {
    this.api.post<any>('/settings/mode/upgrade', { target_mode: this.polMode() }).subscribe({
      next: () => { this.showToast('ACC_COMMON_SAVED'); this.loadSettings(); this.loadOverview(); },
      error: (err) => this.errorText.set(extractApiError(this.i18n, err)),
    });
  }

  confirmExecuteVoucher(): void {
    const row = this.executeTarget();
    if (!row) return;
    this.api.post<any>(`/vouchers/${row['id']}/execute`, {
      proof_photo_data: this.proofPayload().photoDataUrl,
      signature_data: this.proofPayload().signatureDataUrl,
    }).subscribe({
      next: () => {
        this.executeTarget.set(null);
        this.showToast('ACC_COMMON_SAVED');
        this.loadScreenData();
        this.loadOverview();
      },
      error: (err) => this.errorText.set(extractApiError(this.i18n, err)),
    });
  }

  onPageChange(p: number): void { this.page.set(p); this.syncUrlQuery(); this.loadScreenData(); }
  onSizeChange(s: number): void { this.size.set(s); this.page.set(0); this.syncUrlQuery(); this.loadScreenData(); }
  onSearchChange(q: string): void { this.searchQuery.set(q); this.page.set(0); this.syncUrlQuery(); }

  money(v: unknown): string { return formatMoney(v); }
  badgeVariant(v: unknown): ColorVariant { return statusBadgeVariant(v); }
  label(v: unknown): string { return statusLabel(this.i18n, v); }

  showToast(key: string): void {
    this.toast.set(this.i18n.t(key));
    setTimeout(() => this.toast.set(''), 3000);
  }
}
