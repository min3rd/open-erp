import { ChangeDetectionStrategy, Component, computed, DestroyRef, effect, inject, input, output, signal } from '@angular/core';
import { CommonModule } from '@angular/common';
import {
  ApiErrorResponse,
  BadgeComponent,
  DrawerComponent,
  I18nService,
  SelectOption,
  SharpButtonComponent,
  SharpInputComponent,
  SharpSelectComponent,
  SharpToggleComponent,
  SkeletonComponent,
  TabItem,
  TabStripComponent,
  TranslatePipe,
} from '@shared';
import {
  BinDto,
  BranchOptionDto,
  InventoryApiService,
  RackDto,
  WarehouseDto,
  ZoneDto,
} from '../core/inventory-api.service';
import { InventoryListStateService } from '../core/inventory-list-state.service';
import { InventoryErrorMapper } from '../core/inventory-error.mapper';
import { InventoryToastService } from '../core/inventory-toast.service';
import { formatDate } from '../core/inventory-display.util';
import {
  bindConfirmEscape,
  focusFirstInventoryField,
  focusInventoryElement,
} from '../core/inventory-confirm-escape';
import { ConfirmLine, InventoryConfirmSummaryComponent } from './inventory-confirm-summary.component';
import { InventoryFieldErrorComponent } from './inventory-field-error.component';
import { InventoryToastStackComponent } from './inventory-toast-stack.component';

export interface LocationRequest {
  kind: 'zone' | 'rack' | 'bin';
  zoneId?: string;
  rackId?: string;
}

export interface FreezeRequestEvent {
  binId: string;
  binCode: string;
  freeze: boolean;
}

/** Warehouse detail / create / edit / status + locations (zones, racks, bins) (F2). */
@Component({
  selector: 'app-inventory-warehouse-drawer',
  standalone: true,
  imports: [
    CommonModule,
    DrawerComponent,
    BadgeComponent,
    SharpButtonComponent,
    SharpInputComponent,
    SharpSelectComponent,
    SharpToggleComponent,
    SkeletonComponent,
    TabStripComponent,
    TranslatePipe,
    InventoryConfirmSummaryComponent,
    InventoryFieldErrorComponent,
    InventoryToastStackComponent,
  ],
  changeDetection: ChangeDetectionStrategy.OnPush,
  templateUrl: './inventory-warehouse-drawer.component.html',
})
export class InventoryWarehouseDrawerComponent {
  private api = inject(InventoryApiService);
  private i18n = inject(I18nService);
  private errors = inject(InventoryErrorMapper);
  private toast = inject(InventoryToastService);
  private state = inject(InventoryListStateService);
  private destroyRef = inject(DestroyRef);

  readonly mode = input<'create' | 'detail'>('detail');
  readonly warehouse = input<WarehouseDto | null>(null);
  readonly canManage = input(false);
  readonly canReadAudit = input(false);

  readonly close = output<void>();
  readonly saved = output<void>();
  readonly created = output<string>();
  readonly openLocation = output<LocationRequest>();
  readonly openFreeze = output<FreezeRequestEvent>();
  readonly openAudit = output<string>();

  readonly busy = signal(false);
  readonly loadingLocations = signal(false);
  readonly errorText = signal('');
  readonly fieldErrors = signal<Record<string, string>>({});

  // create/edit form
  readonly code = signal('');
  readonly name = signal('');
  readonly nameEn = signal('');
  readonly branchId = signal('');
  readonly warehouseType = signal('PHYSICAL');
  readonly binMode = signal('NONE');
  readonly allowNegative = signal(false);
  readonly requireQc = signal(false);

  // reference data
  readonly branchesAvailable = signal(false);
  readonly branches = signal<BranchOptionDto[]>([]);
  readonly zones = signal<ZoneDto[]>([]);
  readonly racks = signal<RackDto[]>([]);
  readonly bins = signal<BinDto[]>([]);

  readonly editMode = computed(() => this.state.get('edit') === '1' && this.mode() === 'detail');
  readonly confirmMode = computed(() => this.state.get('confirm'));
  readonly tab = computed(() => (this.state.get('tab') === 'locations' ? 'locations' : 'info'));
  readonly highlightBinId = computed(() => this.state.get('highlight'));
  readonly confirmBinId = computed(() => this.state.get('bin'));
  readonly selectedConfirmBin = computed(() =>
    this.bins().find((bin) => bin.id === this.confirmBinId()) ?? null);
  readonly isActive = computed(() => {
    const warehouse = this.warehouse();
    if (!warehouse) {
      return true;
    }
    return warehouse.status === 'ACTIVE' || warehouse.is_active === true;
  });
  readonly nextStatus = computed(() => (this.isActive() ? 'INACTIVE' : 'ACTIVE'));
  readonly binModeNone = computed(() =>
    this.mode() === 'create' ? this.binMode() === 'NONE' : String(this.warehouse()?.bin_mode ?? 'NONE') === 'NONE');

  readonly tabs: ReadonlyArray<TabItem> = [
    { id: 'info', labelKey: 'inventory.warehouse.tab.info' },
    { id: 'locations', labelKey: 'inventory.warehouse.tab.locations' },
  ];

  /** BUG-745: form order used to focus the first invalid field after validation. */
  private readonly fieldFocusOrder: ReadonlyArray<[string, string]> = [
    ['code', 'inventory-warehouse-drawer-input-code'],
    ['name', 'inventory-warehouse-drawer-input-name'],
    ['name_en', 'inventory-warehouse-drawer-input-name-en'],
    ['branch_id', 'inventory-warehouse-drawer-input-branch'],
    ['warehouse_type', 'inventory-warehouse-drawer-input-type'],
    ['bin_mode', 'inventory-warehouse-drawer-input-bin-mode'],
  ];

  readonly warehouseTypeOptions: SelectOption[] = [
    { value: 'PHYSICAL', labelKey: 'enum.inventory.warehouse_type.PHYSICAL' },
    { value: 'QUARANTINE', labelKey: 'enum.inventory.warehouse_type.QUARANTINE' },
    { value: 'VIRTUAL_TRANSIT', labelKey: 'enum.inventory.warehouse_type.VIRTUAL_TRANSIT' },
    { value: 'CONSIGNMENT', labelKey: 'enum.inventory.warehouse_type.CONSIGNMENT' },
  ];
  readonly binModeOptions: SelectOption[] = [
    { value: 'NONE', labelKey: 'enum.inventory.bin_mode.NONE' },
    { value: 'SIMPLE', labelKey: 'enum.inventory.bin_mode.SIMPLE' },
    { value: 'FULL_TREE', labelKey: 'enum.inventory.bin_mode.FULL_TREE' },
  ];
  readonly branchOptions = computed<SelectOption[]>(() => {
    if (!this.branchesAvailable()) {
      return [{ value: '', labelKey: 'inventory.branch.unavailable' }];
    }
    return [
      { value: '', labelKey: 'inventory.field.branch_select' },
      ...this.branches().map((branch) => ({ value: branch.id, label: `${branch.code} - ${branch.name}` })),
    ];
  });

  readonly statusConfirmLines = computed<ConfirmLine[]>(() => [
    { labelKey: 'inventory.col.code', value: this.warehouse()?.code ?? '' },
    { labelKey: 'inventory.col.status', valueKey: `enum.inventory.active_status.${this.nextStatus()}` },
  ]);
  readonly defaultBinConfirmLines = computed<ConfirmLine[]>(() => [
    { labelKey: 'inventory.col.bin', value: this.selectedConfirmBin()?.code ?? '' },
  ]);

  constructor() {
    this.loadBranches();
    effect(() => {
      const warehouse = this.warehouse();
      if (this.mode() === 'detail' && warehouse) {
        this.name.set(warehouse.name ?? '');
        this.nameEn.set(warehouse.name_en ?? '');
        this.branchId.set(warehouse.branch_id ?? '');
        this.allowNegative.set(warehouse.allow_negative_stock === true);
        this.requireQc.set(warehouse.require_qc === true);
      }
    });
    effect(() => {
      if (this.tab() === 'locations' && this.warehouse()?.id) {
        this.loadLocations(this.warehouse()!.id);
      }
    });
    bindConfirmEscape(
      () => this.confirmMode() === 'status' || this.confirmMode() === 'default-bin',
      () => this.cancelConfirm(),
      this.destroyRef,
    );
  }

  private loadBranches(): void {
    this.api.getWorkspaceBranches().subscribe({
      next: (res) => {
        const data = res.data;
        this.branchesAvailable.set(Boolean(data?.available));
        this.branches.set(data?.items ?? []);
      },
      error: () => {
        this.branchesAvailable.set(false);
        this.branches.set([]);
      },
    });
  }

  private loadLocations(warehouseId: string): void {
    this.loadingLocations.set(true);
    this.api.listZones(warehouseId).subscribe({
      next: (res) => this.zones.set(res.data?.items ?? []),
      error: () => this.zones.set([]),
    });
    this.api.listRacks(warehouseId).subscribe({
      next: (res) => this.racks.set(res.data?.items ?? []),
      error: () => this.racks.set([]),
    });
    const collected: BinDto[] = [];
    const size = 50;
    const fetchBins = (page: number): void => {
      this.api.listBins(warehouseId, { page, size }).subscribe({
        next: (res) => {
          collected.push(...(res.data?.items ?? []));
          const totalPages = res.data?.total_pages ?? 0;
          if (page + 1 < totalPages && page < 50) {
            fetchBins(page + 1);
            return;
          }
          this.bins.set(collected);
          this.loadingLocations.set(false);
        },
        error: () => {
          this.loadingLocations.set(false);
        },
      });
    };
    fetchBins(0);
  }

  fieldError(field: string): string {
    return this.fieldErrors()[field] ?? '';
  }

  dateText(value: unknown): string {
    return formatDate(value);
  }

  branchText(warehouse: WarehouseDto): string {
    if (warehouse.branch_code || warehouse.branch_name) {
      return [warehouse.branch_code, warehouse.branch_name].filter(Boolean).join(' - ');
    }
    return this.i18n.t('inventory.branch.unavailable');
  }

  changeTab(tab: string): void {
    this.state.patch({ tab: tab === 'info' ? null : tab, confirm: null, bin: null });
  }

  openEdit(): void {
    this.errorText.set('');
    this.fieldErrors.set({});
    this.state.patch({ edit: '1', confirm: null });
  }

  cancelEdit(): void {
    const warehouse = this.warehouse();
    if (warehouse) {
      this.name.set(warehouse.name ?? '');
      this.nameEn.set(warehouse.name_en ?? '');
      this.branchId.set(warehouse.branch_id ?? '');
      this.allowNegative.set(warehouse.allow_negative_stock === true);
      this.requireQc.set(warehouse.require_qc === true);
    }
    this.fieldErrors.set({});
    this.errorText.set('');
    this.state.patch({ edit: null });
  }

  save(): void {
    if (this.busy()) {
      return;
    }
    if (this.mode() === 'create') {
      this.createWarehouse();
    } else if (this.editMode()) {
      this.updateWarehouse();
    } else {
      this.openEdit();
    }
  }

  private createWarehouse(): void {
    const errors: Record<string, string> = {};
    if (!this.code().trim()) {
      errors['code'] = this.i18n.t('inventory.field.required');
    }
    if (!this.name().trim()) {
      errors['name'] = this.i18n.t('inventory.field.required');
    }
    this.fieldErrors.set(errors);
    if (Object.keys(errors).length) {
      focusFirstInventoryField(errors, this.fieldFocusOrder);
      return;
    }
    this.busy.set(true);
    this.errorText.set('');
    this.api.createWarehouse({
      code: this.code().trim(),
      name: this.name().trim(),
      name_en: this.nameEn().trim() || null,
      branch_id: this.branchId() || null,
      warehouse_type: this.warehouseType(),
      bin_mode: this.binMode(),
      allow_negative_stock: this.allowNegative(),
      require_qc: this.requireQc(),
    }).subscribe({
      next: (res) => {
        this.busy.set(false);
        this.toast.notify('success', 'inventory.toast.warehouse_created', { code: this.code().trim() });
        this.saved.emit();
        const id = res.data?.id;
        if (id) {
          this.created.emit(id);
        } else {
          this.close.emit();
        }
      },
      error: (err: ApiErrorResponse) => {
        this.busy.set(false);
        this.applyError(err);
      },
    });
  }

  private updateWarehouse(): void {
    const warehouse = this.warehouse();
    if (!warehouse) {
      return;
    }
    const errors: Record<string, string> = {};
    if (!this.name().trim()) {
      errors['name'] = this.i18n.t('inventory.field.required');
    }
    this.fieldErrors.set(errors);
    if (Object.keys(errors).length) {
      focusFirstInventoryField(errors, this.fieldFocusOrder);
      return;
    }
    this.busy.set(true);
    this.errorText.set('');
    this.api.updateWarehouse(warehouse.id, {
      name: this.name().trim(),
      name_en: this.nameEn().trim() || null,
      branch_id: this.branchId() || null,
      require_qc: this.requireQc(),
      allow_negative_stock: this.allowNegative(),
    }).subscribe({
      next: () => {
        this.busy.set(false);
        this.toast.notify('success', 'inventory.toast.warehouse_saved');
        this.state.patch({ edit: null });
        this.saved.emit();
      },
      error: (err: ApiErrorResponse) => {
        this.busy.set(false);
        this.applyError(err);
      },
    });
  }

  openStatusConfirm(): void {
    this.errorText.set('');
    this.state.patch({ confirm: 'status', edit: null });
  }

  submitStatus(): void {
    const warehouse = this.warehouse();
    if (!warehouse || this.busy()) {
      return;
    }
    this.busy.set(true);
    this.errorText.set('');
    this.api.patchWarehouseStatus(warehouse.id, { status: this.nextStatus() }).subscribe({
      next: () => {
        this.busy.set(false);
        this.toast.notify('success', 'inventory.toast.warehouse_status_changed');
        this.state.patch({ confirm: null });
        this.saved.emit();
      },
      error: (err: ApiErrorResponse) => {
        this.busy.set(false);
        const message = this.errors.text(err);
        this.errorText.set(message);
        this.toast.error(err);
      },
    });
  }

  requestDefaultBin(bin: BinDto): void {
    this.state.patch({ confirm: 'default-bin', bin: bin.id });
  }

  submitDefaultBin(): void {
    const bin = this.selectedConfirmBin();
    if (!bin || this.busy()) {
      return;
    }
    this.busy.set(true);
    this.errorText.set('');
    this.api.patchBinDefault(bin.id).subscribe({
      next: () => {
        this.busy.set(false);
        this.toast.notify('success', 'inventory.toast.bin_default_set', { bin_code: bin.code });
        this.state.patch({ confirm: null, bin: null });
        this.saved.emit();
        const warehouse = this.warehouse();
        if (warehouse) {
          this.loadLocations(warehouse.id);
        }
      },
      error: (err: ApiErrorResponse) => {
        this.busy.set(false);
        this.errorText.set(this.errors.text(err));
        this.toast.error(err);
      },
    });
  }

  cancelConfirm(): void {
    const mode = this.confirmMode();
    const binId = this.confirmBinId();
    this.state.patch({ confirm: null, bin: null });
    if (mode === 'default-bin' && binId) {
      focusInventoryElement(`inventory-bin-btn-default-${binId}`);
    } else {
      focusInventoryElement('inventory-warehouse-btn-status-toggle');
    }
  }

  addZone(): void {
    this.openLocation.emit({ kind: 'zone' });
  }

  addBinRoot(zoneId?: string): void {
    this.openLocation.emit({ kind: 'bin', zoneId });
  }

  addRack(zoneId: string): void {
    this.openLocation.emit({ kind: 'rack', zoneId });
  }

  addBin(rackId: string, zoneId?: string): void {
    this.openLocation.emit({ kind: 'bin', zoneId, rackId });
  }

  freezeBin(bin: BinDto, freeze: boolean): void {
    this.openFreeze.emit({ binId: bin.id, binCode: bin.code, freeze });
  }

  auditWarehouse(): void {
    if (this.warehouse()?.id) {
      this.openAudit.emit(this.warehouse()!.id);
    }
  }

  private applyError(err: ApiErrorResponse): void {
    const mapped = this.errors.map(err);
    const fields: Record<string, string> = {};
    for (const item of mapped.fields) {
      if (item.field) {
        fields[item.field] = item.message;
      }
    }
    this.fieldErrors.set(fields);
    this.errorText.set(mapped.message);
    focusFirstInventoryField(fields, this.fieldFocusOrder);
    this.toast.error(err);
  }

  requestClose(): void {
    this.state.patch({ drawer: null, id: null, edit: null, confirm: null, tab: null, bin: null, highlight: null });
  }
}
