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
  SharpToggleComponent,
  SkeletonComponent,
  TranslatePipe,
} from '@shared';
import { PriceListAppliesTo } from '@shared/enums/crm.enum';
import { CrmApiService } from '../core/crm-api.service';
import { CrmDrawerSaved } from '../core/crm-drawer.model';
import { CrmErrorMapper } from '../core/crm-error.mapper';
import { CrmAccount, CrmOptionItem, CrmPriceList, CrmPriceListItem } from '../core/crm.model';
import { CrmPermissionService } from '../core/crm-permission.service';
import { formatCrmNumber, hasUuid } from '../core/crm-display.util';
import {
  focusFirstCrmError,
  nullIfEmpty,
  parseCrmNumberInput,
} from '../core/crm-ui.util';

const APPLIES_VALUES = Object.values(PriceListAppliesTo) as string[];

/**
 * Price List drawer (DES-UI §3 #6): header fields + item grid showing
 * `sku_code` and `sku_name` (gap 808↔810 (c)).
 */
@Component({
  selector: 'app-crm-price-list-drawer',
  standalone: true,
  imports: [
    CommonModule,
    DrawerComponent,
    FormGridComponent,
    FormActionsComponent,
    SharpInputComponent,
    SharpSelectComponent,
    SharpToggleComponent,
    SharpButtonComponent,
    EntityPickerComponent,
    SkeletonComponent,
    TranslatePipe,
  ],
  changeDetection: ChangeDetectionStrategy.OnPush,
  templateUrl: './crm-price-list-drawer.component.html',
})
export class CrmPriceListDrawerComponent implements OnInit {
  private api = inject(CrmApiService);
  private i18n = inject(I18nService);
  private errors = inject(CrmErrorMapper);
  private permissions = inject(CrmPermissionService);

  priceListId = input<string>('');
  canManage = input<boolean>(true);
  branches = input<CrmOptionItem[]>([]);
  defaultBranchId = input<string>('');

  closed = output<void>();
  saved = output<CrmDrawerSaved>();

  readonly loading = signal(false);
  readonly busy = signal(false);
  readonly errorText = signal('');
  readonly loadErrorText = signal('');
  readonly fieldErrors = signal<Record<string, string>>({});
  readonly loaded = signal<CrmPriceList | null>(null);

  readonly code = signal('');
  readonly name = signal('');
  readonly appliesTo = signal(PriceListAppliesTo.STANDARD);
  readonly customer = signal<EntityPickerOption | null>(null);
  readonly tier = signal('');
  readonly branchId = signal('');
  readonly currencyCode = signal('VND');
  readonly validFrom = signal('');
  readonly validTo = signal('');
  readonly priority = signal('100');
  readonly isActive = signal(true);

  readonly items = signal<CrmPriceListItem[]>([]);
  readonly itemsLoading = signal(false);
  readonly itemsError = signal('');
  readonly itemBusy = signal(false);
  readonly editingItemId = signal('');
  readonly editPrice = signal('');
  readonly editMinQty = signal('');
  readonly editDiscount = signal('');

  readonly newSkuId = signal('');
  readonly newUom = signal('');
  readonly newPrice = signal('');
  readonly newMinQty = signal('1');
  readonly newDiscount = signal('');

  readonly isEdit = computed(() => this.priceListId().trim().length > 0);
  readonly formDisabled = computed(() => this.busy() || !this.canManage());
  readonly canSubmit = computed(() => this.canManage() && !this.loading() && !this.loadErrorText());

  readonly titleKey = computed(() =>
    this.isEdit() ? 'crm.price_list.drawer.title' : 'crm.price_list.drawer.title_create',
  );

  readonly appliesOptions: SelectOption[] = APPLIES_VALUES.map((value) => ({
    value,
    labelKey: `enum.crm.price_list_applies_to.${value.toLowerCase()}`,
  }));

  readonly branchOptions = computed<SelectOption[]>(() => [
    { value: '', labelKey: 'crm.price_list.drawer.field.branch_placeholder' },
    ...this.branches().map((branch) => ({
      value: branch.id,
      label: branch.code && branch.name ? `${branch.code} - ${branch.name}` : branch.name || branch.code,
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

  ngOnInit(): void {
    if (this.isEdit()) {
      this.loadPriceList();
      this.loadItems();
    } else {
      const branch = this.defaultBranchId().trim();
      if (branch) {
        this.branchId.set(branch);
      }
    }
  }

  private loadPriceList(): void {
    this.loading.set(true);
    this.loadErrorText.set('');
    this.api.getPriceList(this.priceListId()).subscribe({
      next: (response) => {
        const priceList = response?.data ?? null;
        if (!priceList) {
          this.loadErrorText.set(this.i18n.t('crm.error.not_found'));
          this.loading.set(false);
          return;
        }
        this.applyPriceList(priceList);
        this.loading.set(false);
      },
      error: (error: ApiErrorResponse) => {
        this.loadErrorText.set(this.errors.map(error).message);
        this.loading.set(false);
      },
    });
  }

  loadItems(): void {
    this.itemsLoading.set(true);
    this.itemsError.set('');
    this.api
      .listPriceListItems(this.priceListId(), { page: 0, size: 200, sort: 'sku_code', direction: 'asc' })
      .subscribe({
        next: (response) => {
          this.items.set(response?.data?.items ?? []);
          this.itemsLoading.set(false);
        },
        error: (error: ApiErrorResponse) => {
          this.items.set([]);
          this.itemsError.set(this.errors.map(error).message);
          this.itemsLoading.set(false);
        },
      });
  }

  private applyPriceList(priceList: CrmPriceList): void {
    this.loaded.set(priceList);
    this.code.set(priceList.code ?? '');
    this.name.set(priceList.name ?? '');
    const applies = (priceList.applies_to ?? PriceListAppliesTo.STANDARD).toUpperCase();
    this.appliesTo.set((APPLIES_VALUES.includes(applies) ? applies : PriceListAppliesTo.STANDARD) as PriceListAppliesTo);
    this.tier.set(priceList.tier ?? '');
    this.branchId.set(priceList.branch_id ?? '');
    this.currencyCode.set(priceList.currency_code ?? 'VND');
    this.validFrom.set(priceList.valid_from ?? '');
    this.validTo.set(priceList.valid_to ?? '');
    this.priority.set(priceList.priority === null || priceList.priority === undefined ? '100' : String(priceList.priority));
    this.isActive.set(priceList.is_active !== false);
    if (priceList.customer_id) {
      this.customer.set({
        id: priceList.customer_id,
        code: '',
        name: priceList.customer_display || this.i18n.t('crm.common.unavailable_option'),
      });
    } else {
      this.customer.set(null);
    }
  }

  retryLoad(): void {
    this.loadPriceList();
    this.loadItems();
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

  onAppliesChange(value: string): void {
    if (APPLIES_VALUES.includes(value)) {
      this.appliesTo.set(value as PriceListAppliesTo);
    }
    this.clearError('applies_to');
  }

  onCustomerChange(option: EntityPickerOption | null): void {
    this.customer.set(option);
    this.clearError('customer_id');
  }

  onBranchChange(value: string): void {
    this.branchId.set(value);
    this.clearError('branch_id');
  }

  save(): void {
    if (this.busy() || !this.canSubmit()) {
      return;
    }
    const errors: Record<string, string> = {};
    const name = this.name().trim();
    if (!this.isEdit() && !this.code().trim()) {
      errors['code'] = this.i18n.t('crm.price_list.drawer.error.code_required');
    }
    if (!name) {
      errors['name'] = this.i18n.t('crm.price_list.drawer.error.name_required');
    }
    if (this.appliesTo() === PriceListAppliesTo.CUSTOMER && !this.customer()?.id) {
      errors['customer_id'] = this.i18n.t('crm.price_list.drawer.error.customer_required');
    }
    if (this.appliesTo() === PriceListAppliesTo.TIER && !this.tier().trim()) {
      errors['tier'] = this.i18n.t('crm.price_list.drawer.error.tier_required');
    }
    const priority = parseCrmNumberInput(this.priority());
    if (this.priority().trim() && (priority === null || priority < 0)) {
      errors['priority'] = this.i18n.t('crm.price_list.drawer.error.priority_invalid');
    }
    if (this.validFrom().trim() && this.validTo().trim() && this.validTo() < this.validFrom()) {
      errors['valid_to'] = this.i18n.t('crm.price_list.drawer.error.valid_range_invalid');
    }
    this.fieldErrors.set(errors);
    if (Object.keys(errors).length) {
      focusFirstCrmError(errors, [
        ['code', 'crm-price-list-drawer-field-code'],
        ['name', 'crm-price-list-drawer-field-name'],
        ['applies_to', 'crm-price-list-drawer-field-applies-to'],
        ['customer_id', 'crm-price-list-drawer-field-customer'],
        ['tier', 'crm-price-list-drawer-field-tier'],
        ['valid_to', 'crm-price-list-drawer-field-valid-to'],
        ['priority', 'crm-price-list-drawer-field-priority'],
      ]);
      return;
    }
    const payload: Record<string, unknown> = {
      name,
      applies_to: this.appliesTo(),
      customer_id: this.appliesTo() === PriceListAppliesTo.CUSTOMER ? this.customer()?.id ?? null : null,
      tier: this.appliesTo() === PriceListAppliesTo.TIER ? nullIfEmpty(this.tier()) : null,
      branch_id: this.appliesTo() === PriceListAppliesTo.BRANCH ? nullIfEmpty(this.branchId()) : null,
      currency_code: nullIfEmpty(this.currencyCode()),
      valid_from: nullIfEmpty(this.validFrom()),
      valid_to: nullIfEmpty(this.validTo()),
      priority: priority ?? 100,
      is_active: this.isActive(),
    };
    this.busy.set(true);
    this.errorText.set('');
    if (this.isEdit()) {
      this.api.updatePriceList(this.priceListId(), payload).subscribe({
        next: () => {
          this.busy.set(false);
          this.saved.emit({ messageKey: 'crm.success.price_list_updated', created: false, id: this.priceListId() });
        },
        error: (error: ApiErrorResponse) => this.applyApiError(error),
      });
      return;
    }
    payload['code'] = this.code().trim();
    this.api.createPriceList(payload).subscribe({
      next: (response) => {
        this.busy.set(false);
        this.saved.emit({
          messageKey: 'crm.success.price_list_created',
          created: true,
          createDrawer: 'price-list',
          id: response?.data?.id,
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
        ['code', 'crm-price-list-drawer-field-code'],
        ['name', 'crm-price-list-drawer-field-name'],
        ['applies_to', 'crm-price-list-drawer-field-applies-to'],
        ['customer_id', 'crm-price-list-drawer-field-customer'],
        ['tier', 'crm-price-list-drawer-field-tier'],
        ['valid_to', 'crm-price-list-drawer-field-valid-to'],
        ['priority', 'crm-price-list-drawer-field-priority'],
      ]);
      return;
    }
    this.errorText.set(mapped.message);
  }

  /* -------------------------------- items -------------------------------- */

  skuDisplay(item: CrmPriceListItem): string {
    const code = (item.sku_code ?? '').trim();
    const name = (item.sku_name ?? '').trim();
    if (name && code) {
      return `${name} - ${code}`;
    }
    if (name) {
      return name;
    }
    if (code) {
      return code;
    }
    return hasUuid(item.sku_id) ? this.i18n.t('crm.common.hidden_value') : (item.sku_id ?? '');
  }

  skuCodeText(item: CrmPriceListItem): string {
    const code = (item.sku_code ?? '').trim();
    if (code) {
      return code;
    }
    return item.sku_id && hasUuid(item.sku_id) ? this.i18n.t('crm.common.hidden_value') : (item.sku_id ?? '—');
  }

  skuNameText(item: CrmPriceListItem): string {
    return (item.sku_name ?? '').trim() || '—';
  }

  moneyText(value: unknown): string {
    return formatCrmNumber(value) || '—';
  }

  itemRowId(item: CrmPriceListItem, index: number): string {
    return `crm-price-list-item-row-${item.id || `new-${index + 1}`}`;
  }

  itemCellId(item: CrmPriceListItem, index: number, column: string): string {
    return `crm-price-list-item-cell-${item.id || `new-${index + 1}`}-${column}`;
  }

  startEditItem(item: CrmPriceListItem): void {
    if (!this.canManage() || !item.id) {
      return;
    }
    this.editingItemId.set(item.id);
    this.editPrice.set(item.unit_price === null || item.unit_price === undefined ? '' : String(item.unit_price));
    this.editMinQty.set(item.min_qty === null || item.min_qty === undefined ? '' : String(item.min_qty));
    this.editDiscount.set(item.discount_pct === null || item.discount_pct === undefined ? '' : String(item.discount_pct));
    this.itemsError.set('');
  }

  cancelEditItem(): void {
    this.editingItemId.set('');
    this.itemsError.set('');
  }

  saveEditItem(item: CrmPriceListItem): void {
    if (!item.id || this.itemBusy() || !this.canManage()) {
      return;
    }
    const price = parseCrmNumberInput(this.editPrice());
    if (price === null || price < 0) {
      this.itemsError.set(this.i18n.t('crm.price_list.item.error.price_invalid'));
      return;
    }
    const minQty = parseCrmNumberInput(this.editMinQty());
    if (minQty !== null && minQty <= 0) {
      this.itemsError.set(this.i18n.t('crm.price_list.item.error.min_qty_invalid'));
      return;
    }
    const discount = parseCrmNumberInput(this.editDiscount());
    if (discount !== null && (discount < 0 || discount > 100)) {
      this.itemsError.set(this.i18n.t('crm.price_list.item.error.discount_invalid'));
      return;
    }
    this.itemBusy.set(true);
    this.itemsError.set('');
    this.api.updatePriceListItem(this.priceListId(), item.id, {
      uom_code: item.uom_code ?? null,
      unit_price: price,
      min_qty: minQty ?? 1,
      discount_pct: discount ?? 0,
    }).subscribe({
      next: () => {
        this.itemBusy.set(false);
        this.editingItemId.set('');
        this.loadItems();
      },
      error: (error: ApiErrorResponse) => {
        this.itemBusy.set(false);
        this.itemsError.set(this.errors.map(error).message);
      },
    });
  }

  deleteItem(item: CrmPriceListItem): void {
    if (!item.id || this.itemBusy() || !this.canManage()) {
      return;
    }
    this.itemBusy.set(true);
    this.itemsError.set('');
    this.api.deletePriceListItem(this.priceListId(), item.id).subscribe({
      next: () => {
        this.itemBusy.set(false);
        this.loadItems();
      },
      error: (error: ApiErrorResponse) => {
        this.itemBusy.set(false);
        this.itemsError.set(this.errors.map(error).message);
      },
    });
  }

  addItem(): void {
    if (!this.isEdit() || this.itemBusy() || !this.canManage()) {
      return;
    }
    const skuId = this.newSkuId().trim();
    if (!skuId) {
      this.itemsError.set(this.i18n.t('crm.price_list.item.error.sku_required'));
      return;
    }
    const price = parseCrmNumberInput(this.newPrice());
    if (price === null || price < 0) {
      this.itemsError.set(this.i18n.t('crm.price_list.item.error.price_invalid'));
      return;
    }
    const minQty = parseCrmNumberInput(this.newMinQty());
    if (minQty === null || minQty <= 0) {
      this.itemsError.set(this.i18n.t('crm.price_list.item.error.min_qty_invalid'));
      return;
    }
    const discount = parseCrmNumberInput(this.newDiscount());
    if (discount !== null && (discount < 0 || discount > 100)) {
      this.itemsError.set(this.i18n.t('crm.price_list.item.error.discount_invalid'));
      return;
    }
    this.itemBusy.set(true);
    this.itemsError.set('');
    this.api.createPriceListItem(this.priceListId(), {
      sku_id: skuId,
      uom_code: nullIfEmpty(this.newUom()),
      unit_price: price,
      min_qty: minQty,
      discount_pct: discount ?? 0,
    }).subscribe({
      next: () => {
        this.itemBusy.set(false);
        this.newSkuId.set('');
        this.newUom.set('');
        this.newPrice.set('');
        this.newMinQty.set('1');
        this.newDiscount.set('');
        this.loadItems();
      },
      error: (error: ApiErrorResponse) => {
        this.itemBusy.set(false);
        this.itemsError.set(this.errors.map(error).message);
      },
    });
  }
}
