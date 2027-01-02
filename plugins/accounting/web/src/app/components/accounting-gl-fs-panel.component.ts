import { CommonModule, DatePipe } from '@angular/common';
import { ChangeDetectionStrategy, Component, OnChanges, SimpleChanges, computed, inject, input, output, signal } from '@angular/core';
import {
  BadgeComponent,
  ColorVariant,
  DrawerComponent,
  FormGridComponent,
  I18nService,
  IconComponent,
  SelectOption,
  SharpButtonComponent,
  SharpInputComponent,
  SharpSelectComponent,
  TabItem,
  TabStripComponent,
  TranslatePipe,
} from '@shared';
import { AccountingApiService, ListData } from '../core/accounting-api.service';
import { extractApiError, formatMoney, statusBadgeVariant, statusLabel } from '../core/accounting-display.util';
import { openInOfficeWebApp } from '../core/accounting-office-helper';

interface JournalLineInput {
  account_code: string;
  debit_base: string;
  credit_base: string;
  memo: string;
}

@Component({
  selector: 'app-accounting-gl-fs-panel',
  standalone: true,
  imports: [
    CommonModule,
    DatePipe,
    TranslatePipe,
    BadgeComponent,
    IconComponent,
    SharpButtonComponent,
    SharpInputComponent,
    SharpSelectComponent,
    FormGridComponent,
    DrawerComponent,
    TabStripComponent,
  ],
  changeDetection: ChangeDetectionStrategy.OnPush,
  templateUrl: './accounting-gl-fs-panel.component.html',
})
export class AccountingGlFsPanelComponent implements OnChanges {
  private api = inject(AccountingApiService);
  private i18n = inject(I18nService);

  readonly screenKey = input.required<string>();
  readonly notified = output<string>();
  readonly error = output<string>();
  readonly dataChanged = output<void>();

  readonly subTab = signal('');
  readonly periodKey = signal(new Date().toISOString().slice(0, 7));

  // Posting Matrix + Outbox Inbox
  readonly inboxEvents = signal<any[]>([]);

  // GL: Manual Journal + Trial Balance + P&L + Cost 154
  readonly trialBalance = signal<any[]>([]);
  readonly pnlReport = signal<any>(null);
  readonly journalOpen = signal(false);
  readonly jeDate = signal(new Date().toISOString().slice(0, 10));
  readonly jeDesc = signal('');
  readonly jeLines = signal<JournalLineInput[]>([
    { account_code: '642', debit_base: '0', credit_base: '0', memo: '' },
    { account_code: '1111', debit_base: '0', credit_base: '0', memo: '' },
  ]);

  // Assets
  readonly assetEventOpen = signal(false);
  readonly assetTargetId = signal('');
  readonly assetEventType = signal('UPGRADE');
  readonly assetUpgradeAmt = signal('0');
  readonly assetReason = signal('');

  // Closing 8 steps
  readonly checklist = signal<any>(null);

  // Equity & EPS & IPO
  readonly equityEvents = signal<any[]>([]);
  readonly epsList = signal<any[]>([]);
  readonly epsProfit = signal('5000000000');
  readonly epsBonus = signal('200000000');
  readonly epsPref = signal('0');
  readonly epsShares = signal('10000000');
  readonly epsDilutive = signal('500000');
  readonly ipoOpen = signal(false);
  readonly ipoCode = signal('');
  readonly ipoName = signal('');
  readonly ipoLimit = signal('');
  readonly ipoDisb = signal('0');

  // RPT & TT96
  readonly relatedParties = signal<any[]>([]);
  readonly rptSummary = signal<any>(null);
  readonly rptOpen = signal(false);
  readonly rptCode = signal('');
  readonly rptName = signal('');
  readonly rptThresh = signal('500000000');
  readonly tt96Open = signal(false);
  readonly tt96Cur = signal('1200000000');
  readonly tt96Prior = signal('900000000');
  readonly tt96Audited = signal('1050000000');

  // Consolidation / Segment / IFRS
  readonly segments = signal<any[]>([]);
  readonly ifrsAdjs = signal<any[]>([]);
  readonly ifrsRecon = signal<any>(null);
  readonly ifrsOpen = signal(false);
  readonly ifrsStd = signal('IFRS16');
  readonly ifrsDr = signal('211');
  readonly ifrsCr = signal('341');
  readonly ifrsAmt = signal('');
  readonly ifrsDesc = signal('');
  readonly entOpen = signal(false);
  readonly entCode = signal('');
  readonly entName = signal('');
  readonly entOwn = signal('80');
  readonly entNci = signal('20');

  readonly tabs = computed<TabItem[]>(() => {
    switch (this.screenKey()) {
      case 'posting-matrix':
        return [{ id: 'inbox', labelKey: 'ACC_MATRIX_TAB_INBOX' }];
      case 'gl':
        return [
          { id: 'tb', labelKey: 'ACC_GL_TAB_TB' },
          { id: 'pnl', labelKey: 'ACC_GL_TAB_PNL' },
        ];
      case 'equity-ipo':
        return [
          { id: 'eps', labelKey: 'ACC_EQ_TAB_EPS' },
          { id: 'equity', labelKey: 'ACC_EQ_TAB_EVENTS' },
        ];
      case 'rpt-disclosure':
        return [{ id: 'parties', labelKey: 'ACC_RPT_TAB_PARTIES' }];
      case 'consolidation':
        return [
          { id: 'segments', labelKey: 'ACC_CONS_TAB_SEGMENTS' },
          { id: 'ifrs', labelKey: 'ACC_CONS_TAB_IFRS' },
        ];
      default:
        return [];
    }
  });

  readonly jeTotals = computed(() => {
    let dr = 0;
    let cr = 0;
    for (const l of this.jeLines()) {
      dr += Number(l.debit_base || 0);
      cr += Number(l.credit_base || 0);
    }
    return { dr, cr, balanced: dr > 0 && Math.abs(dr - cr) < 0.01 };
  });

  readonly ifrsStdOptions: SelectOption[] = [
    { value: 'IFRS9', label: 'IFRS 9' },
    { value: 'IFRS15', label: 'IFRS 15' },
    { value: 'IFRS16', label: 'IFRS 16' },
  ];

  readonly assetEvtOptions: SelectOption[] = [
    { value: 'TRANSFER', label: 'TRANSFER' },
    { value: 'UPGRADE', label: 'UPGRADE' },
    { value: 'DISPOSE', label: 'DISPOSE' },
  ];

  ngOnChanges(changes: SimpleChanges): void {
    if (changes['screenKey']) {
      this.subTab.set(this.tabs()[0]?.id ?? '');
      this.loadContextData();
    }
  }

  loadContextData(): void {
    const s = this.screenKey();
    if (s === 'posting-matrix') {
      this.api.get<ListData<any>>('/inbox-events').subscribe({ next: (r) => this.inboxEvents.set(r?.data?.items ?? []) });
    } else if (s === 'gl') {
      this.api.get<ListData<any>>('/ledgers/trial-balance', { period_key: this.periodKey() }).subscribe({
        next: (r) => this.trialBalance.set(r?.data?.items ?? []),
      });
      this.api.get<any>('/reports/pnl', { period_key: this.periodKey() }).subscribe({
        next: (r) => this.pnlReport.set(r?.data ?? null),
      });
    } else if (s === 'closing') {
      this.api.get<any>(`/closing/${this.periodKey()}/checklist`).subscribe({
        next: (r) => this.checklist.set(r?.data ?? null),
      });
    } else if (s === 'equity-ipo') {
      this.api.get<ListData<any>>('/equity-events').subscribe({ next: (r) => this.equityEvents.set(r?.data?.items ?? []) });
      this.api.get<ListData<any>>('/eps').subscribe({ next: (r) => this.epsList.set(r?.data?.items ?? []) });
    } else if (s === 'rpt-disclosure') {
      this.api.get<ListData<any>>('/related-parties').subscribe({ next: (r) => this.relatedParties.set(r?.data?.items ?? []) });
      this.api.get<any>('/related-parties/summary').subscribe({ next: (r) => this.rptSummary.set(r?.data ?? null) });
    } else if (s === 'consolidation') {
      this.api.get<ListData<any>>('/consolidation/segments').subscribe({ next: (r) => this.segments.set(r?.data?.items ?? []) });
      this.api.get<ListData<any>>('/ifrs-adjustments').subscribe({ next: (r) => this.ifrsAdjs.set(r?.data?.items ?? []) });
      this.api.get<any>('/ifrs-adjustments/reconciliation', { period_key: this.periodKey() }).subscribe({
        next: (r) => this.ifrsRecon.set(r?.data ?? null),
      });
    }
  }

  // --- GL Manual Journal & Reports ---
  addJeLine(): void {
    this.jeLines.set([...this.jeLines(), { account_code: '', debit_base: '0', credit_base: '0', memo: '' }]);
  }
  removeJeLine(i: number): void {
    if (this.jeLines().length <= 2) return;
    this.jeLines.set(this.jeLines().filter((_, idx) => idx !== i));
  }
  patchJeLine(i: number, key: keyof JournalLineInput, val: string): void {
    this.jeLines.set(this.jeLines().map((l, idx) => idx === i ? { ...l, [key]: val } : l));
  }
  submitJournal(): void {
    const lines = this.jeLines().map((l, i) => ({
      line_no: i + 1,
      account_code: l.account_code.trim(),
      debit_base: Number(l.debit_base || 0),
      credit_base: Number(l.credit_base || 0),
      memo: l.memo || this.jeDesc(),
    }));
    this.api.post('/journals', { posting_date: this.jeDate(), currency_code: 'VND', description: this.jeDesc(), lines }).subscribe({
      next: () => { this.journalOpen.set(false); this.notified.emit('ACC_COMMON_SAVED'); this.loadContextData(); this.dataChanged.emit(); },
      error: (e) => this.error.emit(extractApiError(this.i18n, e)),
    });
  }
  runCost154(): void {
    this.api.post('/cost-allocations/154', { period_key: this.periodKey(), allocation_basis: 'DIRECT_LABOR' }).subscribe({
      next: () => { this.notified.emit('ACC_COMMON_SAVED'); this.loadContextData(); this.dataChanged.emit(); },
      error: (e) => this.error.emit(extractApiError(this.i18n, e)),
    });
  }
  openTbOffice(): void {
    openInOfficeWebApp(`/api/v1/accounting/exports/trial-balance.csv?period_key=${this.periodKey()}`, `trial-balance-${this.periodKey()}.csv`);
  }
  openPnlOffice(): void {
    openInOfficeWebApp(`/api/v1/accounting/exports/pnl.csv?period_key=${this.periodKey()}`, `pnl-${this.periodKey()}.csv`);
  }

  // --- Assets & VAT ---
  runDepreciation(): void {
    this.api.post('/fixed-assets/depreciation/run', { period_key: this.periodKey() }).subscribe({
      next: () => { this.notified.emit('ACC_COMMON_SAVED'); this.dataChanged.emit(); },
      error: (e) => this.error.emit(extractApiError(this.i18n, e)),
    });
  }
  runVatDeduction(): void {
    this.api.post('/vat/deduction/run', { period_key: this.periodKey() }).subscribe({
      next: () => { this.notified.emit('ACC_COMMON_SAVED'); this.dataChanged.emit(); },
      error: (e) => this.error.emit(extractApiError(this.i18n, e)),
    });
  }
  openVatOffice(): void {
    openInOfficeWebApp(`/api/v1/accounting/exports/vat-register.csv?period_key=${this.periodKey()}`, `vat-register-${this.periodKey()}.csv`);
  }

  // --- Closing 8 Steps ---
  postProvision(): void {
    this.api.post(`/closing/${this.periodKey()}/provisions`, { provision_type: 'BAD_DEBT_229' }).subscribe({
      next: () => { this.notified.emit('ACC_COMMON_SAVED'); this.loadContextData(); },
      error: (e) => this.error.emit(extractApiError(this.i18n, e)),
    });
  }
  postCit(): void {
    this.api.post(`/closing/${this.periodKey()}/cit`, { perm_adj: 0, temp_diff: 0, cit_rate: 20 }).subscribe({
      next: () => { this.notified.emit('ACC_COMMON_SAVED'); this.loadContextData(); },
      error: (e) => this.error.emit(extractApiError(this.i18n, e)),
    });
  }
  close911(): void {
    this.api.post(`/closing/${this.periodKey()}/close-911`, {}).subscribe({
      next: () => { this.notified.emit('ACC_COMMON_SAVED'); this.loadContextData(); this.dataChanged.emit(); },
      error: (e) => this.error.emit(extractApiError(this.i18n, e)),
    });
  }

  // --- Equity / EPS / IPO ---
  calcEps(): void {
    this.api.post('/eps/calculate', {
      period_key: this.periodKey(),
      net_profit_parent: Number(this.epsProfit() || 0),
      bonus_welfare_353: Number(this.epsBonus() || 0),
      preferred_dividends: Number(this.epsPref() || 0),
      weighted_avg_shares: Number(this.epsShares() || 1),
      dilutive_shares: Number(this.epsDilutive() || 0),
    }).subscribe({
      next: () => { this.notified.emit('ACC_COMMON_SAVED'); this.loadContextData(); },
      error: (e) => this.error.emit(extractApiError(this.i18n, e)),
    });
  }
  createIpoItem(): void {
    this.api.post('/ipo-proceeds', {
      item_code: this.ipoCode(),
      name: this.ipoName(),
      prospectus_limit: Number(this.ipoLimit() || 0),
      disbursed_amount: Number(this.ipoDisb() || 0),
    }).subscribe({
      next: () => { this.ipoOpen.set(false); this.notified.emit('ACC_COMMON_SAVED'); this.dataChanged.emit(); },
      error: (e) => this.error.emit(extractApiError(this.i18n, e)),
    });
  }

  // --- RPT & TT96 ---
  createRpt(): void {
    this.api.post('/related-parties', {
      party_code: this.rptCode(),
      party_name: this.rptName(),
      relationship_type: 'AFFILIATE',
      board_approval_threshold: Number(this.rptThresh() || 0),
    }).subscribe({
      next: () => { this.rptOpen.set(false); this.notified.emit('ACC_COMMON_SAVED'); this.loadContextData(); },
      error: (e) => this.error.emit(extractApiError(this.i18n, e)),
    });
  }
  runTt96Check(): void {
    this.api.post('/disclosures/check-tt96', {
      period_key: this.periodKey(),
      net_profit_current: Number(this.tt96Cur() || 0),
      net_profit_prior_year: Number(this.tt96Prior() || 0),
      net_profit_audited: Number(this.tt96Audited() || 0),
    }).subscribe({
      next: () => { this.tt96Open.set(false); this.notified.emit('ACC_COMMON_SAVED'); this.dataChanged.emit(); },
      error: (e) => this.error.emit(extractApiError(this.i18n, e)),
    });
  }

  // --- Consolidation / IFRS ---
  createEntity(): void {
    this.api.post('/consolidation/entities', {
      entity_code: this.entCode(),
      name: this.entName(),
      entity_role: 'SUBSIDIARY',
      ownership_pct: Number(this.entOwn() || 0),
      voting_pct: Number(this.entOwn() || 0),
      nci_pct: Number(this.entNci() || 0),
    }).subscribe({
      next: () => { this.entOpen.set(false); this.notified.emit('ACC_COMMON_SAVED'); this.dataChanged.emit(); },
      error: (e) => this.error.emit(extractApiError(this.i18n, e)),
    });
  }
  runConsol(): void {
    this.api.post('/consolidation/run', { period_key: this.periodKey() }).subscribe({
      next: () => { this.notified.emit('ACC_COMMON_SAVED'); this.loadContextData(); },
      error: (e) => this.error.emit(extractApiError(this.i18n, e)),
    });
  }
  createIfrs(): void {
    this.api.post('/ifrs-adjustments', {
      period_key: this.periodKey(),
      standard_code: this.ifrsStd(),
      debit_account: this.ifrsDr(),
      credit_account: this.ifrsCr(),
      total_amount: Number(this.ifrsAmt() || 0),
      description: this.ifrsDesc(),
    }).subscribe({
      next: () => { this.ifrsOpen.set(false); this.notified.emit('ACC_COMMON_SAVED'); this.loadContextData(); },
      error: (e) => this.error.emit(extractApiError(this.i18n, e)),
    });
  }

  money(v: unknown): string { return formatMoney(v); }
  badgeVariant(v: unknown): ColorVariant { return statusBadgeVariant(v); }
  label(v: unknown): string { return statusLabel(this.i18n, v); }
}
