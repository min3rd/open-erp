import { CommonModule } from '@angular/common';
import { ChangeDetectionStrategy, Component, OnChanges, SimpleChanges, computed, inject, input, output, signal } from '@angular/core';
import { Observable, map } from 'rxjs';
import {
  BadgeComponent,
  ColorVariant,
  DrawerComponent,
  EntityPickerComponent,
  EntityPickerOption,
  FormGridComponent,
  I18nService,
  IconComponent,
  SelectOption,
  SharpButtonComponent,
  SharpInputComponent,
  SharpSelectComponent,
  SharpToggleComponent,
  TabItem,
  TabStripComponent,
  TranslatePipe,
} from '@shared';
import { AccountingApiService, ListData, PagedData } from '../core/accounting-api.service';
import { extractApiError, formatMoney, statusBadgeVariant, statusLabel } from '../core/accounting-display.util';
import { moduleAppUrl, openInOfficeWebApp } from '../core/accounting-office-helper';
import { AccountingFormSchemaComponent, AccFormPayload } from './accounting-form-schema.component';

interface CashLineRow {
  cashflow_category_code: string;
  amount: string;
  note: string;
}

interface OpeningLineRow {
  account_code: string;
  debit: string;
  credit: string;
  note: string;
}

interface ClaimLineRow {
  expense_group_code: string;
  invoice_series: string;
  invoice_no: string;
  supplier_tax_code: string;
  amount_before_tax: string;
  vat_rate: string;
  description: string;
}

@Component({
  selector: 'app-accounting-treasury-ops-panel',
  standalone: true,
  imports: [
    CommonModule,
    TranslatePipe,
    BadgeComponent,
    IconComponent,
    SharpButtonComponent,
    SharpInputComponent,
    SharpSelectComponent,
    SharpToggleComponent,
    FormGridComponent,
    DrawerComponent,
    TabStripComponent,
    EntityPickerComponent,
    AccountingFormSchemaComponent,
  ],
  changeDetection: ChangeDetectionStrategy.OnPush,
  templateUrl: './accounting-treasury-ops-panel.component.html',
})
export class AccountingTreasuryOpsPanelComponent implements OnChanges {
  private api = inject(AccountingApiService);
  private i18n = inject(I18nService);

  readonly screenKey = input.required<string>();
  readonly notified = output<string>();
  readonly error = output<string>();
  readonly dataChanged = output<void>();
  readonly openDoc = output<{ entityType: string; entityId: string }>();

  // Sub-tab state
  readonly subTab = signal('');

  // Shared lookups from other modules
  readonly cashAccounts = signal<any[]>([]);
  readonly categories = signal<any[]>([]);
  readonly branches = signal<SelectOption[]>([]);
  readonly departments = signal<SelectOption[]>([]);
  readonly currencyOptions = signal<SelectOption[]>([
    { value: 'VND', label: 'VND' },
    { value: 'USD', label: 'USD' },
    { value: 'EUR', label: 'EUR' },
  ]);

  // Setup: Periods & Opening Balance
  readonly periods = signal<any[]>([]);
  readonly initYearVal = signal(String(new Date().getFullYear()));
  readonly openingDate = signal(new Date().toISOString().slice(0, 10));
  readonly openingStatus = signal('DRAFT');
  readonly openingLines = signal<OpeningLineRow[]>([
    { account_code: '1111', debit: '0', credit: '0', note: '' },
    { account_code: '4111', debit: '0', credit: '0', note: '' },
  ]);

  // Treasury Setup: Transfers
  readonly transfers = signal<any[]>([]);
  readonly transferOpen = signal(false);
  readonly trSrc = signal('');
  readonly trDst = signal('');
  readonly trAmt = signal('');
  readonly trDesc = signal('');

  // Rich Payment Request Drawer
  readonly reqDrawerOpen = signal(false);
  readonly reqDirection = signal('PAYMENT');
  readonly reqPartner = signal<EntityPickerOption | null>(null);
  readonly reqBranchId = signal('');
  readonly reqDeptId = signal('');
  readonly reqCurrency = signal('VND');
  readonly reqIsRpt = signal(false);
  readonly reqRptRes = signal('');
  readonly reqReason = signal('');
  readonly reqLines = signal<CashLineRow[]>([{ cashflow_category_code: 'OPERATING_EXP', amount: '', note: '' }]);
  readonly reqFormPayload = signal<AccFormPayload>({ formId: null, formVersion: null, customFields: {} });

  // Rich Cash Voucher Drawer
  readonly voucherDrawerOpen = signal(false);
  readonly vType = signal('PAYMENT_02TT');
  readonly vAcctId = signal('');
  readonly vPartner = signal<EntityPickerOption | null>(null);
  readonly vAmount = signal('');
  readonly vDate = signal(new Date().toISOString().slice(0, 10));
  readonly vDesc = signal('');
  readonly vFormPayload = signal<AccFormPayload>({ formId: null, formVersion: null, customFields: {} });

  // Advances & Claims
  readonly advancesList = signal<any[]>([]);
  readonly claimsList = signal<any[]>([]);
  readonly advDrawerOpen = signal(false);
  readonly advEmp = signal<EntityPickerOption | null>(null);
  readonly advAmount = signal('');
  readonly advDue = signal(new Date(Date.now() + 14 * 86400000).toISOString().slice(0, 10));
  readonly advReason = signal('');
  readonly claimDrawerOpen = signal(false);
  readonly claimEmp = signal<EntityPickerOption | null>(null);
  readonly claimAdvId = signal('');
  readonly claimLines = signal<ClaimLineRow[]>([
    { expense_group_code: 'TRAVEL', invoice_series: '', invoice_no: '', supplier_tax_code: '', amount_before_tax: '', vat_rate: '10', description: '' },
  ]);

  // Bank Recon Split-View
  readonly bankLines = signal<any[]>([]);
  readonly selectedBankLine = signal<any>(null);
  readonly candidates = signal<any[]>([]);
  readonly importOpen = signal(false);
  readonly impAcctId = signal('');
  readonly impTemplate = signal('VIETCOMBANK_CSV');
  readonly impCsv = signal('');
  readonly fxOpen = signal(false);
  readonly fxPeriod = signal(new Date().toISOString().slice(0, 7));
  readonly fxRate = signal('25400');

  // AR/AP: Aging, Offsets, Allocation, Sync
  readonly openItems = signal<any[]>([]);
  readonly agingSummary = signal<any>(null);
  readonly agingType = signal('AR');
  readonly offsets = signal<any[]>([]);
  readonly syncingSources = signal(false);
  readonly allocOpen = signal(false);
  readonly allocItemId = signal('');
  readonly allocAmount = signal('');
  readonly allocPartner = signal('');
  readonly offsetOpen = signal(false);
  readonly offPartner = signal('');
  readonly offArId = signal('');
  readonly offApId = signal('');
  readonly offAmt = signal('');

  // Payment Runs
  readonly payRunOpen = signal(false);
  readonly prBankId = signal('');
  readonly prTemplate = signal('VIETCOMBANK_CSV');
  readonly prSelectedIds = signal<Set<string>>(new Set());

  readonly busy = signal(false);

  // Pickers backed by real cross-module APIs
  readonly partnerLoader = (q: string): Observable<EntityPickerOption[]> =>
    this.api.get<ListData<any>>('/lookups/partners', { type: 'ALL', q }).pipe(
      map((res) => (res?.data?.items ?? []).map((p: any) => ({
        id: p.id,
        code: `${p.source_module}:${p.code}`,
        name: p.name,
      }))),
    );

  readonly employeeLoader = (q: string): Observable<EntityPickerOption[]> =>
    this.api.get<ListData<any>>('/lookups/employees', { q }).pipe(
      map((res) => (res?.data?.items ?? []).map((e: any) => ({
        id: e.id,
        code: e.code || '',
        name: e.name,
      }))),
    );

  readonly tabs = computed<TabItem[]>(() => {
    switch (this.screenKey()) {
      case 'setup':
        return [
          { id: 'periods', labelKey: 'ACC_SETUP_TAB_PERIODS' },
          { id: 'opening', labelKey: 'ACC_SETUP_TAB_OPENING' },
        ];
      case 'treasury-setup':
        return [{ id: 'transfers', labelKey: 'ACC_TSETUP_TAB_TRANSFERS' }];
      case 'advances':
        return [
          { id: 'advances', labelKey: 'ACC_ADV_TAB_LIST' },
          { id: 'claims', labelKey: 'ACC_ADV_TAB_CLAIMS' },
        ];
      case 'ar-ap':
        return [
          { id: 'aging', labelKey: 'ACC_ARAP_TAB_AGING' },
          { id: 'offsets', labelKey: 'ACC_ARAP_TAB_OFFSETS' },
        ];
      default:
        return [];
    }
  });

  readonly cashAcctOptions = computed<SelectOption[]>(() =>
    this.cashAccounts().map((a) => ({ value: a.id, label: `${a.code} — ${a.name} (${formatMoney(a.available_liquidity)})` })));

  readonly bankAcctOptions = computed<SelectOption[]>(() =>
    this.cashAccounts().filter((a) => a.account_type === 'BANK')
      .map((a) => ({ value: a.id, label: `${a.code} — ${a.name}` })));

  readonly categoryOptions = computed<SelectOption[]>(() =>
    this.categories().map((c) => ({ value: c.code, label: `${c.code} — ${c.name}` })));

  readonly openArOptions = computed<SelectOption[]>(() =>
    this.openItems().filter((i) => i.item_type === 'AR' && i.status !== 'SETTLED')
      .map((i) => ({ value: i.id, label: `${i.source_doc_code} — ${i.partner_name} (${formatMoney(i.open_amount)})` })));

  readonly openApOptions = computed<SelectOption[]>(() =>
    this.openItems().filter((i) => i.item_type === 'AP' && i.status !== 'SETTLED')
      .map((i) => ({ value: i.id, label: `${i.source_doc_code} — ${i.partner_name} (${formatMoney(i.open_amount)})` })));

  readonly openingTotals = computed(() => {
    let dr = 0;
    let cr = 0;
    for (const l of this.openingLines()) {
      dr += Number(l.debit || 0);
      cr += Number(l.credit || 0);
    }
    return { dr, cr, balanced: dr > 0 && Math.abs(dr - cr) < 0.01 };
  });

  readonly reqTotal = computed(() =>
    this.reqLines().reduce((acc, l) => acc + Number(l.amount || 0), 0));

  readonly claimTotal = computed(() =>
    this.claimLines().reduce((acc, l) => {
      const net = Number(l.amount_before_tax || 0);
      const vat = (net * Number(l.vat_rate || 0)) / 100;
      return acc + net + vat;
    }, 0));

  readonly voucherTypeOptions = computed<SelectOption[]>(() => [
    { value: 'RECEIPT_01TT', label: this.i18n.t('ACC_VTYPE_01TT') },
    { value: 'PAYMENT_02TT', label: this.i18n.t('ACC_VTYPE_02TT') },
    { value: 'BANK_ORDER_UNC', label: this.i18n.t('ACC_VTYPE_UNC') },
  ]);

  readonly directionOptions: SelectOption[] = [
    { value: 'PAYMENT', label: 'PAYMENT' },
    { value: 'RECEIPT', label: 'RECEIPT' },
  ];

  readonly bankTemplateOptions: SelectOption[] = [
    { value: 'VIETCOMBANK_CSV', label: 'Vietcombank CSV' },
    { value: 'TECHCOMBANK_CSV', label: 'Techcombank CSV' },
    { value: 'BIDV_CSV', label: 'BIDV CSV' },
    { value: 'GENERIC_CSV', label: 'Generic CSV' },
  ];

  ngOnChanges(changes: SimpleChanges): void {
    if (changes['screenKey']) {
      const tabs = this.tabs();
      this.subTab.set(tabs[0]?.id ?? '');
      this.loadLookups();
      this.loadContextData();
    }
  }

  private loadLookups(): void {
    this.api.get<PagedData<any>>('/cash-accounts', { page: 0, size: 100 }).subscribe({
      next: (r) => {
        const items = r?.data?.items ?? [];
        this.cashAccounts.set(items);
        if (!this.vAcctId() && items[0]) this.vAcctId.set(items[0].id);
        const bank = items.find((a: any) => a.account_type === 'BANK');
        if (!this.impAcctId() && bank) this.impAcctId.set(bank.id);
        if (!this.prBankId() && bank) this.prBankId.set(bank.id);
      },
    });
    this.api.get<ListData<any>>('/categories').subscribe({ next: (r) => this.categories.set(r?.data?.items ?? []) });
    this.api.get<ListData<any>>('/lookups/branches').subscribe({
      next: (r) => this.branches.set((r?.data?.items ?? []).map((b: any) => ({ value: b.id, label: `${b.code} — ${b.name}` }))),
    });
    this.api.get<ListData<any>>('/lookups/departments').subscribe({
      next: (r) => this.departments.set((r?.data?.items ?? []).map((d: any) => ({ value: d.id, label: `${d.code} — ${d.name}` }))),
    });
    this.api.get<ListData<any>>('/lookups/catalog/CURRENCY').subscribe({
      next: (r) => {
        const items = r?.data?.items ?? [];
        if (items.length) this.currencyOptions.set(items.map((c: any) => ({ value: c.code, label: `${c.code} — ${c.name}` })));
      },
    });
  }

  loadContextData(): void {
    const s = this.screenKey();
    if (s === 'setup') {
      this.api.get<ListData<any>>('/fiscal-periods').subscribe({ next: (r) => this.periods.set(r?.data?.items ?? []) });
      this.api.get<any>('/opening-balances').subscribe({
        next: (r) => {
          const d = r?.data;
          if (d) {
            this.openingStatus.set(d.status ?? 'DRAFT');
            if (d.as_of_date) this.openingDate.set(d.as_of_date);
            if (Array.isArray(d.lines) && d.lines.length) {
              this.openingLines.set(d.lines.map((l: any) => ({
                account_code: l.account_code ?? '',
                debit: String(l.debit ?? 0),
                credit: String(l.credit ?? 0),
                note: l.note ?? '',
              })));
            }
          }
        },
      });
    } else if (s === 'treasury-setup') {
      this.api.get<ListData<any>>('/fund-transfers').subscribe({ next: (r) => this.transfers.set(r?.data?.items ?? []) });
    } else if (s === 'advances') {
      this.api.get<PagedData<any>>('/advances', { page: 0, size: 100 }).subscribe({ next: (r) => this.advancesList.set(r?.data?.items ?? []) });
      this.api.get<PagedData<any>>('/expense-claims', { page: 0, size: 100 }).subscribe({ next: (r) => this.claimsList.set(r?.data?.items ?? []) });
    } else if (s === 'bank-recon') {
      this.api.get<PagedData<any>>('/bank-statements/lines', { page: 0, size: 100 }).subscribe({
        next: (r) => {
          const items = r?.data?.items ?? [];
          this.bankLines.set(items);
          if (!this.selectedBankLine() && items[0]) this.selectBankLine(items[0]);
        },
      });
    } else if (s === 'ar-ap' || s === 'payment-runs') {
      this.api.get<PagedData<any>>('/open-items', { page: 0, size: 200 }).subscribe({ next: (r) => this.openItems.set(r?.data?.items ?? []) });
      if (s === 'ar-ap') {
        this.loadAging(this.agingType());
        this.api.get<ListData<any>>('/offsets').subscribe({ next: (r) => this.offsets.set(r?.data?.items ?? []) });
      }
    }
  }

  // --- Setup Actions ---
  initYear(): void {
    this.api.post('/fiscal-periods/init-year', { fiscal_year: Number(this.initYearVal() || new Date().getFullYear()) }).subscribe({
      next: () => { this.notified.emit('ACC_COMMON_SAVED'); this.loadContextData(); },
      error: (e) => this.error.emit(extractApiError(this.i18n, e)),
    });
  }

  lockPeriod(id: string, target: string): void {
    this.api.post(`/fiscal-periods/${id}/lock`, { target_status: target }).subscribe({
      next: () => { this.notified.emit('ACC_COMMON_SAVED'); this.loadContextData(); },
      error: (e) => this.error.emit(extractApiError(this.i18n, e)),
    });
  }

  addOpeningLine(): void {
    this.openingLines.set([...this.openingLines(), { account_code: '', debit: '0', credit: '0', note: '' }]);
  }
  removeOpeningLine(idx: number): void {
    if (this.openingLines().length <= 2) return;
    this.openingLines.set(this.openingLines().filter((_, i) => i !== idx));
  }
  patchOpeningLine(idx: number, key: keyof OpeningLineRow, val: string): void {
    this.openingLines.set(this.openingLines().map((l, i) => i === idx ? { ...l, [key]: val } : l));
  }
  saveOpening(): void {
    const lines = this.openingLines().map((l) => ({
      account_code: l.account_code.trim(),
      debit: Number(l.debit || 0),
      credit: Number(l.credit || 0),
      note: l.note,
    }));
    this.api.put('/opening-balances', { as_of_date: this.openingDate(), lines }).subscribe({
      next: () => { this.notified.emit('ACC_COMMON_SAVED'); this.loadContextData(); },
      error: (e) => this.error.emit(extractApiError(this.i18n, e)),
    });
  }
  postOpening(): void {
    this.api.post('/opening-balances/post', {}).subscribe({
      next: () => { this.notified.emit('ACC_COMMON_SAVED'); this.loadContextData(); this.dataChanged.emit(); },
      error: (e) => this.error.emit(extractApiError(this.i18n, e)),
    });
  }

  // --- Transfers ---
  createTransfer(): void {
    this.api.post('/fund-transfers', {
      source_account_id: this.trSrc(),
      target_account_id: this.trDst(),
      amount: Number(this.trAmt() || 0),
      description: this.trDesc(),
    }).subscribe({
      next: () => {
        this.transferOpen.set(false);
        this.trAmt.set(''); this.trDesc.set('');
        this.notified.emit('ACC_COMMON_SAVED');
        this.loadContextData(); this.dataChanged.emit();
      },
      error: (e) => this.error.emit(extractApiError(this.i18n, e)),
    });
  }

  // --- Rich Payment Request ---
  addReqLine(): void {
    this.reqLines.set([...this.reqLines(), { cashflow_category_code: 'OPERATING_EXP', amount: '', note: '' }]);
  }
  removeReqLine(idx: number): void {
    if (this.reqLines().length <= 1) return;
    this.reqLines.set(this.reqLines().filter((_, i) => i !== idx));
  }
  patchReqLine(idx: number, key: keyof CashLineRow, val: string): void {
    this.reqLines.set(this.reqLines().map((l, i) => i === idx ? { ...l, [key]: val } : l));
  }
  submitRichRequest(): void {
    const partner = this.reqPartner();
    const lines = this.reqLines().map((l, i) => ({
      line_no: i + 1,
      cashflow_category_code: l.cashflow_category_code || 'OPERATING_EXP',
      amount: Number(l.amount || 0),
      allocation_pct: 100,
      note: l.note || null,
    }));
    const customFields: Record<string, any> = {
      ...this.reqFormPayload().customFields,
      branch_id: this.reqBranchId() || undefined,
      department_id: this.reqDeptId() || undefined,
    };
    this.busy.set(true);
    this.api.post('/payment-requests', {
      direction: this.reqDirection(),
      partner_type: partner?.code.startsWith('crm:') ? 'CUSTOMER' : 'SUPPLIER',
      partner_id: partner?.id ?? null,
      partner_name: partner?.name ?? null,
      currency_code: this.reqCurrency(),
      is_related_party: this.reqIsRpt(),
      rpt_resolution_no: this.reqRptRes() || null,
      reason: this.reqReason(),
      lines,
      form_id: this.reqFormPayload().formId,
      form_version: this.reqFormPayload().formVersion,
      custom_fields_data: customFields,
    }).subscribe({
      next: () => {
        this.busy.set(false);
        this.reqDrawerOpen.set(false);
        this.notified.emit('ACC_COMMON_SAVED');
        this.dataChanged.emit();
      },
      error: (e) => {
        this.busy.set(false);
        this.error.emit(extractApiError(this.i18n, e));
      },
    });
  }

  // --- Rich Cash Voucher ---
  submitRichVoucher(): void {
    const partner = this.vPartner();
    this.busy.set(true);
    this.api.post('/vouchers', {
      voucher_type: this.vType(),
      cash_account_id: this.vAcctId(),
      partner_type: partner?.code.startsWith('crm:') ? 'CUSTOMER' : 'SUPPLIER',
      partner_name: partner?.name ?? null,
      currency_code: 'VND',
      amount: Number(this.vAmount() || 0),
      voucher_date: this.vDate(),
      description: this.vDesc(),
      form_id: this.vFormPayload().formId,
      form_version: this.vFormPayload().formVersion,
      custom_fields_data: this.vFormPayload().customFields,
    }).subscribe({
      next: () => {
        this.busy.set(false);
        this.voucherDrawerOpen.set(false);
        this.notified.emit('ACC_COMMON_SAVED');
        this.dataChanged.emit();
      },
      error: (e) => {
        this.busy.set(false);
        this.error.emit(extractApiError(this.i18n, e));
      },
    });
  }

  // --- Advances & Expense Claims ---
  createAdvance(): void {
    const emp = this.advEmp();
    this.api.post('/advances', {
      employee_id: emp?.id ?? null,
      employee_name: emp?.name ?? '',
      requested_amount: Number(this.advAmount() || 0),
      due_date: this.advDue(),
      reason: this.advReason(),
    }).subscribe({
      next: () => { this.advDrawerOpen.set(false); this.notified.emit('ACC_COMMON_SAVED'); this.loadContextData(); this.dataChanged.emit(); },
      error: (e) => this.error.emit(extractApiError(this.i18n, e)),
    });
  }
  decideAdvance(id: string): void {
    this.api.post(`/advances/${id}/decide`, { decision: 'APPROVE' }).subscribe({
      next: () => { this.notified.emit('ACC_COMMON_SAVED'); this.loadContextData(); this.dataChanged.emit(); },
      error: (e) => this.error.emit(extractApiError(this.i18n, e)),
    });
  }
  disburseAdvance(id: string): void {
    const acctId = this.cashAccounts()[0]?.id;
    if (!acctId) return;
    this.api.post(`/advances/${id}/disburse`, { cash_account_id: acctId }).subscribe({
      next: () => { this.notified.emit('ACC_COMMON_SAVED'); this.loadContextData(); this.dataChanged.emit(); },
      error: (e) => this.error.emit(extractApiError(this.i18n, e)),
    });
  }
  addClaimLine(): void {
    this.claimLines.set([...this.claimLines(), { expense_group_code: 'TRAVEL', invoice_series: '', invoice_no: '', supplier_tax_code: '', amount_before_tax: '', vat_rate: '10', description: '' }]);
  }
  patchClaimLine(idx: number, key: keyof ClaimLineRow, val: string): void {
    this.claimLines.set(this.claimLines().map((l, i) => i === idx ? { ...l, [key]: val } : l));
  }
  createClaim(): void {
    const emp = this.claimEmp();
    const lines = this.claimLines().map((l, i) => {
      const net = Number(l.amount_before_tax || 0);
      const rate = Number(l.vat_rate || 0);
      return {
        line_no: i + 1,
        expense_group_code: l.expense_group_code || 'GENERAL',
        amount_before_tax: net,
        vat_rate: rate,
        vat_amount: Math.round((net * rate) / 100),
        invoice_no: l.invoice_no,
        invoice_series: l.invoice_series,
        supplier_tax_code: l.supplier_tax_code,
        description: l.description,
      };
    });
    this.api.post('/expense-claims', {
      employee_id: emp?.id ?? null,
      employee_name: emp?.name ?? '',
      advance_id: this.claimAdvId() || null,
      lines,
    }).subscribe({
      next: () => { this.claimDrawerOpen.set(false); this.notified.emit('ACC_COMMON_SAVED'); this.loadContextData(); },
      error: (e) => this.error.emit(extractApiError(this.i18n, e)),
    });
  }
  settleClaim(id: string): void {
    const acctId = this.cashAccounts()[0]?.id;
    this.api.post(`/expense-claims/${id}/settle`, { settlement_mode: 'OFFSET_ADVANCE', cash_account_id: acctId }).subscribe({
      next: () => { this.notified.emit('ACC_COMMON_SAVED'); this.loadContextData(); this.dataChanged.emit(); },
      error: (e) => this.error.emit(extractApiError(this.i18n, e)),
    });
  }

  // --- Bank Recon Split-View ---
  selectBankLine(line: any): void {
    this.selectedBankLine.set(line);
    if (!line?.id) return;
    this.api.get<ListData<any>>(`/bank-statements/lines/${line.id}/candidates`).subscribe({
      next: (r) => this.candidates.set(r?.data?.items ?? []),
      error: () => this.candidates.set([]),
    });
  }
  matchCandidate(lineId: string, refType: string, refId: string): void {
    this.api.post(`/bank-statements/lines/${lineId}/match`, { ref_type: refType, ref_ids: [refId] }).subscribe({
      next: () => { this.notified.emit('ACC_COMMON_SAVED'); this.loadContextData(); this.dataChanged.emit(); },
      error: (e) => this.error.emit(extractApiError(this.i18n, e)),
    });
  }
  quickCreateFee(line: any): void {
    const isOut = Number(line.amount) < 0;
    this.api.post(`/bank-statements/lines/${line.id}/quick-create`, {
      rule_type: isOut ? 'BANK_FEE' : 'BANK_INTEREST',
      target_gl_account: isOut ? '6425' : '515',
      description: line.description || (isOut ? 'Phí ngân hàng' : 'Lãi tiền gửi'),
    }).subscribe({
      next: () => { this.notified.emit('ACC_COMMON_SAVED'); this.loadContextData(); this.dataChanged.emit(); },
      error: (e) => this.error.emit(extractApiError(this.i18n, e)),
    });
  }
  importBankCsv(): void {
    const rows = this.impCsv().split(/\r?\n/).map((r) => r.trim()).filter(Boolean).map((line) => {
      const [dt, amt, ref, ...rest] = line.split(',');
      return { tx_date: dt?.trim(), amount: Number(amt || 0), bank_ref_no: ref?.trim() || '', description: rest.join(',').trim() };
    });
    this.api.post('/bank-statements/import', {
      bank_account_id: this.impAcctId(),
      bank_template_code: this.impTemplate(),
      file_name: 'statement.csv',
      rows,
    }).subscribe({
      next: () => { this.importOpen.set(false); this.impCsv.set(''); this.notified.emit('ACC_COMMON_SAVED'); this.loadContextData(); this.dataChanged.emit(); },
      error: (e) => this.error.emit(extractApiError(this.i18n, e)),
    });
  }
  runFxReval(): void {
    this.api.post('/bank-recon/fx-revaluation', { period_key: this.fxPeriod(), usd_rate: Number(this.fxRate() || 25400) }).subscribe({
      next: () => { this.fxOpen.set(false); this.notified.emit('ACC_COMMON_SAVED'); this.dataChanged.emit(); },
      error: (e) => this.error.emit(extractApiError(this.i18n, e)),
    });
  }

  // --- AR/AP Sync, Aging, Allocate, Offset ---
  syncFromSources(): void {
    this.syncingSources.set(true);
    this.api.post<any>('/ar-ap/sync-sources', {}).subscribe({
      next: () => {
        this.syncingSources.set(false);
        this.notified.emit('ACC_ARAP_SYNCED');
        this.loadContextData(); this.dataChanged.emit();
      },
      error: (e) => {
        this.syncingSources.set(false);
        this.error.emit(extractApiError(this.i18n, e));
      },
    });
  }
  loadAging(t: string): void {
    this.agingType.set(t);
    this.api.get<any>('/open-items/aging', { item_type: t }).subscribe({
      next: (r) => this.agingSummary.set(r?.data ?? null),
    });
  }
  openAgingInOffice(): void {
    openInOfficeWebApp(`/api/v1/accounting/exports/ar-ap-aging.csv?item_type=${this.agingType()}`, `aging-${this.agingType()}.csv`);
  }
  submitOffset(): void {
    this.api.post('/offsets', {
      partner_name: this.offPartner(),
      ar_item_ids: this.offArId() ? [this.offArId()] : [],
      ap_item_ids: this.offApId() ? [this.offApId()] : [],
      amount: Number(this.offAmt() || 0),
    }).subscribe({
      next: () => { this.offsetOpen.set(false); this.notified.emit('ACC_COMMON_SAVED'); this.loadContextData(); this.dataChanged.emit(); },
      error: (e) => this.error.emit(extractApiError(this.i18n, e)),
    });
  }
  approveOffset(id: string): void {
    this.api.post(`/offsets/${id}/decide`, { decision: 'APPROVE' }).subscribe({
      next: () => { this.notified.emit('ACC_COMMON_SAVED'); this.loadContextData(); this.dataChanged.emit(); },
      error: (e) => this.error.emit(extractApiError(this.i18n, e)),
    });
  }

  // --- Payment Run ---
  togglePrItem(id: string): void {
    const next = new Set(this.prSelectedIds());
    if (next.has(id)) next.delete(id);
    else next.add(id);
    this.prSelectedIds.set(next);
  }
  createPaymentRun(): void {
    this.api.post('/payment-runs', {
      bank_account_id: this.prBankId(),
      bank_export_template: this.prTemplate(),
      open_item_ids: Array.from(this.prSelectedIds()),
    }).subscribe({
      next: () => {
        this.payRunOpen.set(false);
        this.prSelectedIds.set(new Set());
        this.notified.emit('ACC_COMMON_SAVED');
        this.dataChanged.emit();
      },
      error: (e) => this.error.emit(extractApiError(this.i18n, e)),
    });
  }

  workflowHref(): string { return moduleAppUrl('workflow'); }
  money(v: unknown): string { return formatMoney(v); }
  badgeVariant(v: unknown): ColorVariant { return statusBadgeVariant(v); }
  label(v: unknown): string { return statusLabel(this.i18n, v); }
}
