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
  DateFieldComponent,
  DrawerComponent,
  EntityPickerComponent,
  EntityPickerOption,
  FormActionsComponent,
  FormGridComponent,
  I18nService,
  IconComponent,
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
import { QuotationStatus } from '@shared/enums/crm.enum';
import { CrmApiService } from '../core/crm-api.service';
import { CrmDrawerSaved } from '../core/crm-drawer.model';
import { CrmErrorMapper } from '../core/crm-error.mapper';
import {
  CrmAccount,
  CrmOpportunity,
  CrmOptionItem,
  CrmPriceList,
  CrmQuotation,
  CrmQuotationLine,
  CrmQuotationVersion,
} from '../core/crm.model';
import { CrmPermissionService } from '../core/crm-permission.service';
import {
  crmBadgeVariant,
  crmEnumLabel,
  formatCrmDate,
  formatCrmDateOnly,
  formatCrmNumber,
} from '../core/crm-display.util';
import {
  crmIdempotencyKey,
  focusFirstCrmError,
  nullIfEmpty,
  parseCrmNumberInput,
} from '../core/crm-ui.util';
import { CrmFormSchemaComponent } from './crm-form-schema.component';

export interface CrmQuotationLineRow {
  key: string;
  lineNo: number;
  skuId: string;
  skuCode: string;
  description: string;
  uomCode: string;
  qty: string;
  unitPrice: string;
  discountPct: string;
  taxRate: string;
}

const QUOTATION_STATUSES = Object.values(QuotationStatus) as string[];
const QUOTATION_TABS = ['lines', 'versions', 'approval'];

function addDaysIso(days: number): string {
  const date = new Date();
  date.setDate(date.getDate() + days);
  const pad = (num: number): string => String(num).padStart(2, '0');
  return `${date.getFullYear()}-${pad(date.getMonth() + 1)}-${pad(date.getDate())}`;
}

/**
 * Quotation create/edit drawer with versioned lines and approval actions
 * (DES-UI-S14-001 §3 #7, §6.2). Totals are always displayed from server
 * values (the UI never recomputes totals).
 */
@Component({
  selector: 'app-crm-quotation-drawer',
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
    IconComponent,
    DateFieldComponent,
    EntityPickerComponent,
    BadgeComponent,
    TabStripComponent,
    SkeletonComponent,
    CrmFormSchemaComponent,
    TranslatePipe,
  ],
  changeDetection: ChangeDetectionStrategy.OnPush,
  templateUrl: './crm-quotation-drawer.component.html',
})
export class CrmQuotationDrawerComponent implements OnInit {
  private api = inject(CrmApiService);
  private i18n = inject(I18nService);
  private errors = inject(CrmErrorMapper);
  private permissions = inject(CrmPermissionService);

  /** Empty string = create mode. */
  quotationId = input<string>('');
  /** `lines` | `versions` | `approval`. */
  tab = input<string>('lines');
  /** Route-driven confirmation dialog: `submit` | `accept`. */
  step = input<string>('');
  employees = input<CrmOptionItem[]>([]);
  canManage = input<boolean>(true);
  canRevise = input<boolean>(true);
  canApprove = input<boolean>(true);
  defaultBranchId = input<string>('');
  defaultPriceListId = input<string>('');
  /** Prefill account when created from a customer quick action. */
  initialAccountId = input<string>('');

  closed = output<void>();
  saved = output<CrmDrawerSaved>();
  tabChange = output<string>();
  stepChange = output<string>();

  readonly loading = signal(false);
  readonly busy = signal(false);
  readonly loadErrorText = signal('');
  readonly errorText = signal('');
  readonly fieldErrors = signal<Record<string, string>>({});
  readonly loaded = signal<CrmQuotation | null>(null);
  readonly versions = signal<CrmQuotationVersion[]>([]);
  readonly priceLists = signal<CrmPriceList[]>([]);
  readonly lines = signal<CrmQuotationLineRow[]>([]);

  readonly account = signal<EntityPickerOption | null>(null);
  readonly opportunity = signal<EntityPickerOption | null>(null);
  readonly priceListId = signal('');
  readonly validUntil = signal(addDaysIso(30));
  readonly globalDiscount = signal('');
  readonly note = signal('');
  readonly approvalComment = signal('');

  private lineSeq = 0;

  readonly isEdit = computed(() => this.quotationId().trim().length > 0);
  readonly status = computed(() => (this.loaded()?.status ?? QuotationStatus.DRAFT).toUpperCase());
  readonly isDraft = computed(() => this.status() === QuotationStatus.DRAFT);
  readonly isPendingApproval = computed(() => this.status() === QuotationStatus.PENDING_APPROVAL);
  readonly isApproved = computed(() => this.status() === QuotationStatus.APPROVED);
  readonly isSent = computed(() => this.status() === QuotationStatus.SENT);
  readonly isAccepted = computed(() => this.status() === QuotationStatus.ACCEPTED);
  readonly editable = computed(() => this.canManage() && !this.busy() && !this.loading() && (!this.isEdit() || this.isDraft()));
  readonly canSubmit = computed(() => this.editable());
  readonly canAccept = computed(() => this.isEdit() && this.canManage() && (this.isApproved() || this.isSent()) && !this.busy());
  readonly canReviseNow = computed(() => this.isEdit() && this.canRevise() && !this.isDraft() && !this.isAccepted() && !this.busy());
  readonly canApproveNow = computed(() => this.isEdit() && this.canApprove() && this.isPendingApproval() && !this.busy());

  readonly approvalTaskId = computed(() => {
    const quotation = this.loaded();
    const nested = (quotation as unknown as { approval?: { task_id?: string }; pending_approval?: { task_id?: string } } | null)?.approval?.task_id
      ?? (quotation as unknown as { pending_approval?: { task_id?: string } } | null)?.pending_approval?.task_id
      ?? '';
    return (quotation?.approval_task_id ?? quotation?.pending_task_id ?? quotation?.task_id ?? nested ?? '').trim();
  });

  readonly actionStep = computed(() => {
    const raw = (this.step() || '').toLowerCase();
    return raw === 'submit' || raw === 'accept' ? raw : '';
  });

  readonly formPayload = signal<{ custom_fields_data: Record<string, unknown>; form_version: string }>({
    custom_fields_data: {},
    form_version: '',
  });

  readonly activeTab = computed(() => {
    const requested = this.tab();
    return QUOTATION_TABS.includes(requested) ? requested : 'lines';
  });

  readonly tabs = computed<TabItem[]>(() => {
    if (!this.isEdit()) {
      return [];
    }
    return [
      { id: 'lines', labelKey: 'crm.quotation.drawer.tab.lines' },
      { id: 'versions', labelKey: 'crm.quotation.drawer.tab.versions' },
      { id: 'approval', labelKey: 'crm.quotation.drawer.tab.approval' },
    ];
  });

  readonly titleKey = computed(() =>
    this.isEdit() ? 'crm.quotation.drawer.title' : 'crm.quotation.drawer.title_create',
  );

  readonly statusLabel = computed(() => {
    const status = this.status();
    return QUOTATION_STATUSES.includes(status) ? crmEnumLabel(this.i18n, 'quotation_status', status) : status;
  });

  readonly statusVariant = computed(() => crmBadgeVariant(this.status()));

  readonly priceListOptions = computed<SelectOption[]>(() => [
    { value: '', labelKey: 'crm.quotation.drawer.field.price_list_placeholder' },
    ...this.priceLists().map((priceList) => ({
      value: priceList.id,
      label: priceList.code && priceList.name
        ? `${priceList.code} - ${priceList.name}`
        : priceList.name || priceList.code || '',
    })),
  ]);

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

  readonly opportunityLoader = (query: string): Observable<EntityPickerOption[]> => {
    const accountId = this.account()?.id;
    if (!accountId || !this.permissions.has('crm:opportunity:read')) {
      return of([]);
    }
    return this.api
      .listOpportunities({
        account_id: accountId,
        q: query.trim() || undefined,
        page: 0,
        size: 20,
        sort: 'expected_close_date',
        direction: 'desc',
      })
      .pipe(
        map((response) =>
          (response?.data?.items ?? []).map((opportunity: CrmOpportunity) => ({
            id: opportunity.id,
            code: opportunity.opportunity_code ?? '',
            name: opportunity.name ?? '',
          })),
        ),
        catchError(() => of([])),
      );
  };

  ngOnInit(): void {
    if (this.isEdit()) {
      this.loadQuotation();
    } else {
      const defaultPriceList = this.defaultPriceListId().trim();
      if (defaultPriceList) {
        this.priceListId.set(defaultPriceList);
      }
      const accountId = this.initialAccountId().trim();
      if (accountId) {
        this.prefillAccount(accountId);
      }
    }
    this.loadPriceLists();
  }

  private prefillAccount(accountId: string): void {
    if (!this.permissions.has('crm:account:read')) {
      return;
    }
    this.api.getAccount(accountId).subscribe({
      next: (response) => {
        const account = response?.data ?? null;
        if (!account) {
          return;
        }
        this.account.set({
          id: account.id,
          code: account.account_code ?? '',
          name: account.name ?? '',
          inactive: (account.status ?? 'ACTIVE').toUpperCase() !== 'ACTIVE',
        });
      },
      error: () => {
        /* account stays empty; user can pick manually */
      },
    });
  }

  private loadPriceLists(): void {
    if (!this.permissions.has('crm:price-list:read')) {
      return;
    }
    this.api.listPriceLists({ page: 0, size: 100, sort: 'code', direction: 'asc' }).subscribe({
      next: (response) => this.priceLists.set(response?.data?.items ?? []),
      error: () => this.priceLists.set([]),
    });
  }

  private loadQuotation(): void {
    this.loading.set(true);
    this.loadErrorText.set('');
    this.api.getQuotation(this.quotationId()).subscribe({
      next: (response) => {
        const quotation = response?.data ?? null;
        if (!quotation) {
          this.loadErrorText.set(this.i18n.t('crm.error.quotation_not_found'));
          this.loading.set(false);
          return;
        }
        this.applyQuotation(quotation);
        this.loadVersions();
        this.loading.set(false);
      },
      error: (error: ApiErrorResponse) => {
        this.loadErrorText.set(this.errors.map(error).message);
        this.loading.set(false);
      },
    });
  }

  private loadVersions(): void {
    this.api.listQuotationVersions(this.quotationId()).subscribe({
      next: (response) => {
        const items = response?.data?.items ?? [];
        if (items.length) {
          this.versions.set(items);
        }
      },
      error: () => {
        /* detail versions remain visible */
      },
    });
  }

  retryLoad(): void {
    this.loadQuotation();
  }

  private applyQuotation(quotation: CrmQuotation): void {
    this.loaded.set(quotation);
    if (quotation.account_id) {
      this.account.set({
        id: quotation.account_id,
        code: '',
        name: (quotation.account_display ?? '').trim() || this.i18n.t('crm.common.unavailable_option'),
      });
    } else {
      this.account.set(null);
    }
    if (quotation.opportunity_id) {
      this.opportunity.set({
        id: quotation.opportunity_id,
        code: '',
        name: (quotation.opportunity_display ?? '').trim() || this.i18n.t('crm.common.unavailable_option'),
      });
    } else {
      this.opportunity.set(null);
    }
    this.priceListId.set(quotation.price_list_id ?? '');
    this.validUntil.set(quotation.valid_until ?? '');
    this.versions.set(quotation.versions ?? []);
    this.lines.set(this.mapLines(quotation.lines ?? []));
    const discounts = this.lines()
      .map((line) => line.discountPct.trim())
      .filter((value) => value.length > 0);
    const uniform = discounts.length > 0 && discounts.every((value) => value === discounts[0]);
    this.globalDiscount.set(uniform ? discounts[0] : '');
  }

  private mapLines(lines: CrmQuotationLine[]): CrmQuotationLineRow[] {
    return lines.map((line, index) => {
      const lineNo = Number(line.line_no ?? line.lineNo ?? index + 1) || index + 1;
      return {
        key: `line-${lineNo}-${index}`,
        lineNo,
        skuId: line.sku_id ?? '',
        skuCode: line.sku_code ?? '',
        description: line.description ?? line.sku_name ?? '',
        uomCode: line.uom_code ?? line.uom_name ?? '',
        qty: line.qty === null || line.qty === undefined ? String(line.quantity ?? '') : String(line.qty),
        unitPrice: line.unit_price === null || line.unit_price === undefined ? '' : String(line.unit_price),
        discountPct:
          line.discount_pct === null || line.discount_pct === undefined
            ? String(line.discount_percent ?? '')
            : String(line.discount_pct),
        taxRate: line.tax_rate === null || line.tax_rate === undefined ? '' : String(line.tax_rate),
      };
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

  setText(field: string, signalRef: { set: (value: string) => void }, value: string): void {
    signalRef.set(value);
    this.clearError(field);
  }

  onAccountChange(option: EntityPickerOption | null): void {
    this.account.set(option);
    this.opportunity.set(null);
    this.clearError('account_id');
  }

  onOpportunityChange(option: EntityPickerOption | null): void {
    this.opportunity.set(option);
  }

  onPriceListChange(value: string): void {
    this.priceListId.set(value);
  }

  onValidUntilChange(value: string): void {
    this.validUntil.set(value);
    this.clearError('valid_until');
  }

  onGlobalDiscountChange(value: string): void {
    this.globalDiscount.set(value);
    const text = value.trim();
    this.lines.update((rows) => rows.map((row) => ({ ...row, discountPct: text })));
  }

  onTabChange(tabId: string): void {
    this.tabChange.emit(tabId);
  }

  onFormPayload(payload: { custom_fields_data: Record<string, unknown>; form_version: string }): void {
    this.formPayload.set(payload);
  }

  requestAction(step: 'submit' | 'accept'): void {
    if (this.busy()) {
      return;
    }
    this.errorText.set('');
    this.stepChange.emit(step);
  }

  cancelAction(): void {
    this.stepChange.emit('');
  }

  addLine(): void {
    if (!this.editable()) {
      return;
    }
    this.lineSeq += 1;
    const nextNo = this.lines().length + 1;
    this.lines.update((rows) => [
      ...rows,
      {
        key: `new-${this.lineSeq}`,
        lineNo: nextNo,
        skuId: '',
        skuCode: '',
        description: '',
        uomCode: '',
        qty: '1',
        unitPrice: '',
        discountPct: this.globalDiscount().trim(),
        taxRate: '',
      },
    ]);
    this.errorText.set('');
  }

  removeLine(index: number): void {
    if (!this.editable()) {
      return;
    }
    this.lines.update((rows) => rows.filter((_, idx) => idx !== index).map((row, idx) => ({ ...row, lineNo: idx + 1 })));
    this.errorText.set('');
  }

  updateLine(index: number, field: keyof CrmQuotationLineRow, value: string): void {
    if (!this.editable()) {
      return;
    }
    this.lines.update((rows) =>
      rows.map((row, idx) => (idx === index ? { ...row, [field]: value } : row)),
    );
    this.errorText.set('');
  }

  lineRowId(row: CrmQuotationLineRow, index: number): string {
    return `crm-quotation-line-row-${index + 1}`;
  }

  lineInputId(index: number, suffix: string): string {
    return `crm-quotation-line-${index + 1}-${suffix}`;
  }

  trackLine(index: number, row: CrmQuotationLineRow): string {
    return row.key || `line-${index}`;
  }

  totalText(value: unknown): string {
    return formatCrmNumber(value);
  }

  versionNo(version: CrmQuotationVersion): string {
    const no = version.version_no ?? version.version;
    return no === null || no === undefined ? '' : String(no);
  }

  versionStatus(version: CrmQuotationVersion): string {
    const status = (version.status ?? '').toUpperCase();
    return QUOTATION_STATUSES.includes(status) ? crmEnumLabel(this.i18n, 'quotation_status', status) : status;
  }

  versionStatusVariant(version: CrmQuotationVersion): 'success' | 'warning' | 'danger' | 'info' | 'default' {
    return crmBadgeVariant(version.status);
  }

  versionDate(value: unknown): string {
    return formatCrmDate(value);
  }

  versionValidUntil(value: unknown): string {
    return formatCrmDateOnly(value);
  }

  private validateLines(): string {
    for (let index = 0; index < this.lines().length; index += 1) {
      const row = this.lines()[index];
      const description = row.description.trim();
      if (!description) {
        focusFirstCrmError({ description: '1' }, [['description', this.lineInputId(index, 'description')]]);
        return this.i18n.t('crm.quotation.drawer.error.line_description_required', { line: index + 1 });
      }
      const qty = parseCrmNumberInput(row.qty);
      if (qty === null || qty <= 0) {
        focusFirstCrmError({ qty: '1' }, [['qty', this.lineInputId(index, 'qty')]]);
        return this.i18n.t('crm.quotation.drawer.error.line_qty_invalid', { line: index + 1 });
      }
      const price = parseCrmNumberInput(row.unitPrice);
      if (price === null || price < 0) {
        focusFirstCrmError({ price: '1' }, [['price', this.lineInputId(index, 'unit-price')]]);
        return this.i18n.t('crm.quotation.drawer.error.line_price_invalid', { line: index + 1 });
      }
      if (row.discountPct.trim()) {
        const discount = parseCrmNumberInput(row.discountPct);
        if (discount === null || discount < 0 || discount > 100) {
          focusFirstCrmError({ discount: '1' }, [['discount', this.lineInputId(index, 'discount')]]);
          return this.i18n.t('crm.quotation.drawer.error.line_discount_invalid', { line: index + 1 });
        }
      }
      if (row.taxRate.trim()) {
        const tax = parseCrmNumberInput(row.taxRate);
        if (tax === null || tax < 0 || tax > 100) {
          focusFirstCrmError({ tax: '1' }, [['tax', this.lineInputId(index, 'tax')]]);
          return this.i18n.t('crm.quotation.drawer.error.line_tax_invalid', { line: index + 1 });
        }
      }
    }
    return '';
  }

  private linePayload(): Array<Record<string, unknown>> {
    return this.lines().map((row) => ({
      sku_id: nullIfEmpty(row.skuId),
      sku_code: nullIfEmpty(row.skuCode),
      description: nullIfEmpty(row.description),
      uom_code: nullIfEmpty(row.uomCode),
      qty: parseCrmNumberInput(row.qty),
      unit_price: parseCrmNumberInput(row.unitPrice),
      discount_pct: parseCrmNumberInput(row.discountPct),
      tax_rate: parseCrmNumberInput(row.taxRate),
    }));
  }

  save(): void {
    if (this.busy() || !this.editable()) {
      return;
    }
    const errors: Record<string, string> = {};
    if (!this.isEdit() && !this.account()) {
      errors['account_id'] = this.i18n.t('crm.quotation.drawer.error.account_required');
    }
    if (!this.validUntil().trim()) {
      errors['valid_until'] = this.i18n.t('crm.quotation.drawer.error.valid_until_required');
    }
    this.fieldErrors.set(errors);
    if (Object.keys(errors).length) {
      focusFirstCrmError(errors, [
        ['account_id', 'crm-quotation-drawer-field-account'],
        ['valid_until', 'crm-quotation-drawer-field-valid-until'],
      ]);
      return;
    }
    const lineError = this.validateLines();
    if (lineError) {
      this.errorText.set(lineError);
      return;
    }
    this.busy.set(true);
    this.errorText.set('');
    const formPayload = this.formPayload();
    const payload: Record<string, unknown> = {
      price_list_id: nullIfEmpty(this.priceListId()),
      valid_until: nullIfEmpty(this.validUntil()),
      lines: this.linePayload(),
      custom_fields_data: formPayload.custom_fields_data,
      form_version: nullIfEmpty(formPayload.form_version),
    };
    if (this.isEdit()) {
      this.api.updateQuotation(this.quotationId(), payload).subscribe({
        next: () => {
          this.busy.set(false);
          this.saved.emit({
            messageKey: 'crm.success.quotation_updated',
            created: false,
            id: this.quotationId(),
          });
        },
        error: (error: ApiErrorResponse) => this.applyApiError(error),
      });
      return;
    }
    payload['account_id'] = this.account()?.id ?? null;
    payload['opportunity_id'] = this.opportunity()?.id ?? null;
    payload['branch_id'] = nullIfEmpty(this.defaultBranchId());
    payload['idempotency_key'] = crmIdempotencyKey('crm-quotation-create');
    this.api.createQuotation(payload).subscribe({
      next: (response) => {
        this.busy.set(false);
        this.saved.emit({
          messageKey: 'crm.success.quotation_created',
          created: true,
          createDrawer: 'quotation',
          id: response?.data?.id,
        });
      },
      error: (error: ApiErrorResponse) => this.applyApiError(error),
    });
  }

  submitForApproval(): void {
    if (this.busy() || !this.isEdit() || !this.isDraft() || !this.canManage()) {
      return;
    }
    this.runAction(
      this.api.submitQuotation(this.quotationId(), {
        note: nullIfEmpty(this.note()),
        idempotency_key: crmIdempotencyKey('crm-quotation-submit'),
      }),
      'crm.success.quotation_submitted',
    );
  }

  accept(): void {
    if (!this.canAccept()) {
      return;
    }
    this.runAction(
      this.api.acceptQuotation(this.quotationId(), {
        note: nullIfEmpty(this.note()),
        idempotency_key: crmIdempotencyKey('crm-quotation-accept'),
      }),
      'crm.success.quotation_accepted',
    );
  }

  approve(): void {
    this.approvalAction('APPROVE', 'crm.success.quotation_approved');
  }

  reject(): void {
    this.approvalAction('REJECT', 'crm.success.quotation_rejected');
  }

  private approvalAction(action: 'APPROVE' | 'REJECT', messageKey: string): void {
    if (this.busy() || !this.canApproveNow() || !this.approvalTaskId()) {
      return;
    }
    this.runAction(
      this.api.quotationApprovalAction(this.quotationId(), {
        task_id: this.approvalTaskId(),
        action,
        comment: nullIfEmpty(this.approvalComment()),
        idempotency_key: crmIdempotencyKey('crm-quotation-approval'),
      }),
      messageKey,
    );
  }

  createRevision(): void {
    if (this.busy() || !this.canReviseNow()) {
      return;
    }
    this.runAction(
      this.api.createQuotationRevision(this.quotationId(), {
        idempotency_key: crmIdempotencyKey('crm-quotation-revision'),
      }),
      'crm.success.quotation_revised',
    );
  }

  private runAction(observable: Observable<unknown>, messageKey: string): void {
    this.busy.set(true);
    this.errorText.set('');
    observable.subscribe({
      next: () => {
        this.busy.set(false);
        this.saved.emit({
          messageKey,
          created: false,
          id: this.quotationId(),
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
        ['account_id', 'crm-quotation-drawer-field-account'],
        ['valid_until', 'crm-quotation-drawer-field-valid-until'],
        ['price_list_id', 'crm-quotation-drawer-field-price-list'],
      ]);
      return;
    }
    this.errorText.set(mapped.message);
  }
}
