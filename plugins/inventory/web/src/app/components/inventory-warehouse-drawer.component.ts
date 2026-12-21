import { ChangeDetectionStrategy, Component, computed, DestroyRef, effect, inject, input, output, signal } from '@angular/core';
import { CommonModule } from '@angular/common';
import {
  ApiErrorResponse,
  BadgeComponent,
  DetailItemComponent,
  DetailListComponent,
  DrawerComponent,
  I18nService,
  SelectOption,
  SharpButtonComponent,
  SharpInputComponent,
  SharpSelectComponent,
  SharpToggleComponent,
  SkeletonComponent,
  TabGroup,
  TabItem,
  TabStripComponent,
  TranslatePipe,

  FormActionsComponent,
  FormGridComponent,
  InfoTooltipComponent
} from '@shared';
import {
  BinDto,
  BranchOptionDto,
  BulkLocationResultDto,
  InventoryApiService,
  RackDto,
  WarehouseDto,
  ZoneDto,
} from '../core/inventory-api.service';
import { InventoryListStateService } from '../core/inventory-list-state.service';
import { Router } from '@angular/router';
import { InventoryPermissionService } from '../core/inventory-permission.service';
import { InventoryWorkingContextService } from '../core/inventory-working-context.service';
import { sanitizeBinMode, sanitizeWarehouseType } from '../core/inventory-working-context';
import { InventoryErrorMapper } from '../core/inventory-error.mapper';
import { InventoryToastService } from '../core/inventory-toast.service';
import {
  codeNameLabel,
  formatCoordinate,
  formatDate,
  validateLocationFields,
  validCoordinatePair,
} from '../core/inventory-display.util';
import {
  bindConfirmEscape,
  focusFirstInventoryField,
  focusInventoryElement,
} from '../core/inventory-confirm-escape';
import { ConfirmLine, InventoryConfirmSummaryComponent } from './inventory-confirm-summary.component';
import { InventoryToastStackComponent } from './inventory-toast-stack.component';
import { InventoryWarehouseMapComponent } from './inventory-warehouse-map.component';
import { InventoryLocationGridComponent } from './inventory-location-grid.component';
import { InventoryLocationGridWizardComponent } from './inventory-location-grid-wizard.component';
import { BinFreezeEventLike } from './inventory-location-grid.util';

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

const MAX_GRID_BINS = 10000;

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
    DetailListComponent,
    DetailItemComponent,
    InventoryConfirmSummaryComponent,
    InventoryToastStackComponent,
    InventoryWarehouseMapComponent,
    InventoryLocationGridComponent,
    InventoryLocationGridWizardComponent,
    TranslatePipe,

    FormActionsComponent,
    FormGridComponent,
    InfoTooltipComponent
  ],
  changeDetection: ChangeDetectionStrategy.OnPush,
  templateUrl: './inventory-warehouse-drawer.component.html',
})
export class InventoryWarehouseDrawerComponent {
  private api = inject(InventoryApiService);
  private i18n = inject(I18nService);
  private errors = inject(InventoryErrorMapper);
  private toast = inject(InventoryToastService);
  readonly state = inject(InventoryListStateService);
  private destroyRef = inject(DestroyRef);
  private router = inject(Router);
  private perms = inject(InventoryPermissionService);
  private ctx = inject(InventoryWorkingContextService);

  readonly canQuickReceipt = computed(() => this.perms.has('inventory:voucher:manage'));
  readonly canQuickStocktake = computed(() => this.perms.has('inventory:stocktake:manage'));
  readonly canQuickStock = computed(() => this.perms.has('inventory:stock:read'));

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
  readonly gridError = signal('');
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
  readonly latitude = signal('');
  readonly longitude = signal('');
  readonly address = signal('');
  readonly locationCleared = signal(false);

  // reference data
  readonly branchesAvailable = signal(false);
  readonly branches = signal<BranchOptionDto[]>([]);
  readonly zones = signal<ZoneDto[]>([]);
  readonly racks = signal<RackDto[]>([]);
  readonly bins = signal<BinDto[]>([]);

  readonly editMode = computed(() => this.state.get('edit') === '1' && this.mode() === 'detail');
  readonly confirmMode = computed(() => this.state.get('confirm'));
  readonly tab = computed(() => (this.state.get('tab') === 'locations' ? 'locations' : 'info'));
  readonly locationsView = computed(() => (this.state.get('view') === 'list' ? 'list' : 'grid'));
  readonly gridWizardOpen = computed(() => this.state.get('gridWizard') === '1');
  readonly selectedGridBinId = computed(() => this.state.get('gridBin'));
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
  readonly mapEditable = computed(() =>
    this.canManage() && (this.mode() === 'create' || this.editMode()));

  readonly tabs: ReadonlyArray<TabItem> = [
    { id: 'info', labelKey: 'inventory.warehouse.tab.info' },
    { id: 'locations', labelKey: 'inventory.warehouse.tab.locations' },
  ];

  readonly tabGroups: ReadonlyArray<TabGroup> = [
    {
      id: 'general',
      labelKey: 'inventory.warehouse.tab.group_general',
      tabs: [{ id: 'info', labelKey: 'inventory.warehouse.tab.info' }],
    },
    {
      id: 'space',
      labelKey: 'inventory.warehouse.tab.group_space',
      tabs: [{ id: 'locations', labelKey: 'inventory.warehouse.tab.locations' }],
    },
  ];

  /** BUG-745: form order used to focus the first invalid field after validation. */
  private readonly fieldFocusOrder: ReadonlyArray<[string, string]> = [
    ['code', 'inventory-warehouse-drawer-input-code'],
    ['name', 'inventory-warehouse-drawer-input-name'],
    ['name_en', 'inventory-warehouse-drawer-input-name-en'],
    ['branch_id', 'inventory-warehouse-drawer-input-branch'],
    ['warehouse_type', 'inventory-warehouse-drawer-input-type'],
    ['bin_mode', 'inventory-warehouse-drawer-input-bin-mode'],
    ['latitude', 'inventory-warehouse-drawer-input-latitude'],
    ['longitude', 'inventory-warehouse-drawer-input-longitude'],
    ['address', 'inventory-warehouse-drawer-input-address'],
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

  zoneLabel(zone: ZoneDto): string {
    return codeNameLabel(zone.code, zone.name) || zone.code;
  }

  rackLabel(rack: RackDto): string {
    return codeNameLabel(rack.code, rack.name) || rack.code;
  }

  binName(bin: BinDto): string {
    return bin.name && bin.name !== bin.code ? bin.name : '';
  }

  binZoneLabel(bin: BinDto): string {
    return codeNameLabel(bin.zone_code, bin.zone_name)
      || this.i18n.t('inventory.warehouse.unassigned');
  }

  binRackLabel(bin: BinDto): string {
    return codeNameLabel(bin.rack_code, bin.rack_name)
      || this.i18n.t('inventory.warehouse.unassigned');
  }

  private createPrefilled = false;
  private branchPrefilled = false;

  constructor() {
    this.ctx.ensureWarehouses();
    this.loadBranches();
    effect(() => {
      if (this.mode() !== 'create') {
        return;
      }
      const defaults = this.ctx.readDefaults();
      if (!this.createPrefilled) {
        this.createPrefilled = true;
        this.warehouseType.set(sanitizeWarehouseType(defaults.warehouseType) ?? 'PHYSICAL');
        this.binMode.set(sanitizeBinMode(defaults.binMode) ?? 'NONE');
      }
      if (this.branchesAvailable() && !this.branchPrefilled) {
        this.branchPrefilled = true;
        const remembered = defaults.branchCode
          ? this.branches().find((branch) => branch.code === defaults.branchCode)
          : undefined;
        if (remembered) {
          this.branchId.set(remembered.id);
        } else {
          const contextBranch = this.ctx.effectiveWarehouse()?.branch_code;
          const contextMatch = contextBranch
            ? this.branches().find((branch) => branch.code === contextBranch)
            : undefined;
          if (contextMatch) {
            this.branchId.set(contextMatch.id);
          }
        }
      }
    });
    effect(() => {
      const warehouse = this.warehouse();
      if (this.mode() === 'detail' && warehouse) {
        this.name.set(warehouse.name ?? '');
        this.nameEn.set(warehouse.name_en ?? '');
        this.branchId.set(warehouse.branch_id ?? '');
        this.allowNegative.set(warehouse.allow_negative_stock === true);
        this.requireQc.set(warehouse.require_qc === true);
        this.latitude.set(warehouse.latitude != null ? formatCoordinate(warehouse.latitude) : '');
        this.longitude.set(warehouse.longitude != null ? formatCoordinate(warehouse.longitude) : '');
        this.address.set(warehouse.address ?? '');
        this.locationCleared.set(false);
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

  retryLocations(): void {
    const warehouse = this.warehouse();
    if (warehouse?.id) {
      this.loadLocations(warehouse.id);
    }
  }

  private loadLocations(warehouseId: string): void {
    this.loadingLocations.set(true);
    this.gridError.set('');
    this.api.listZones(warehouseId).subscribe({
      next: (res) => this.zones.set(res.data?.items ?? []),
      error: () => this.zones.set([]),
    });
    this.api.listRacks(warehouseId).subscribe({
      next: (res) => this.racks.set(res.data?.items ?? []),
      error: () => this.racks.set([]),
    });
    const collected: BinDto[] = [];
    const size = 200;
    const fetchBins = (page: number): void => {
      this.api.listBins(warehouseId, { page, size }).subscribe({
        next: (res) => {
          const data = res.data;
          const totalItems = Number(data?.total_items ?? 0);
          if (totalItems > MAX_GRID_BINS) {
            this.bins.set([]);
            this.gridError.set(this.i18n.t('inventory.location.grid.too_large', { max: MAX_GRID_BINS }));
            this.loadingLocations.set(false);
            return;
          }
          collected.push(...(data?.items ?? []));
          const totalPages = data?.total_pages ?? 0;
          if (page + 1 < totalPages && page < 1000) {
            fetchBins(page + 1);
            return;
          }
          this.bins.set(collected);
          this.loadingLocations.set(false);
        },
        error: (err: ApiErrorResponse) => {
          this.bins.set([]);
          this.loadingLocations.set(false);
          this.gridError.set(this.errors.text(err));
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

  onLatitudeChange(value: string): void {
    this.latitude.set(value);
    this.clearFieldError('latitude');
    if (value || this.longitude() || this.address()) {
      this.locationCleared.set(false);
    }
  }

  onLongitudeChange(value: string): void {
    this.longitude.set(value);
    this.clearFieldError('longitude');
    if (this.latitude() || value || this.address()) {
      this.locationCleared.set(false);
    }
  }

  onAddressChange(value: string): void {
    this.address.set(value);
    this.clearFieldError('address');
    if (this.latitude() || this.longitude() || value) {
      this.locationCleared.set(false);
    }
  }

  onLocationCleared(): void {
    this.locationCleared.set(true);
  }

  private clearFieldError(field: string): void {
    const current = this.fieldErrors();
    if (current[field]) {
      const next = { ...current };
      delete next[field];
      this.fieldErrors.set(next);
    }
  }

  openEdit(): void {
    this.errorText.set('');
    this.fieldErrors.set({});
    const warehouse = this.warehouse();
    if (warehouse) {
      this.latitude.set(warehouse.latitude != null ? formatCoordinate(warehouse.latitude) : '');
      this.longitude.set(warehouse.longitude != null ? formatCoordinate(warehouse.longitude) : '');
      this.address.set(warehouse.address ?? '');
      this.locationCleared.set(false);
    }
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
      this.latitude.set(warehouse.latitude != null ? formatCoordinate(warehouse.latitude) : '');
      this.longitude.set(warehouse.longitude != null ? formatCoordinate(warehouse.longitude) : '');
      this.address.set(warehouse.address ?? '');
      this.locationCleared.set(false);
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

  private mergeLocationErrors(errors: Record<string, string>): void {
    const locationErrors = validateLocationFields(
      this.latitude(),
      this.longitude(),
      this.address(),
      (key, params) => this.i18n.t(key, params),
    );
    for (const [field, message] of Object.entries(locationErrors)) {
      if (message) {
        errors[field] = message;
      }
    }
  }

  private locationPayload(): { latitude: number | null; longitude: number | null; address: string | null } {
    const pair = validCoordinatePair(this.latitude(), this.longitude());
    const address = this.address().trim();
    return {
      latitude: pair ? Number(pair.lat.toFixed(6)) : null,
      longitude: pair ? Number(pair.lng.toFixed(6)) : null,
      address: address || null,
    };
  }

  private createWarehouse(): void {
    const errors: Record<string, string> = {};
    if (!this.code().trim()) {
      errors['code'] = this.i18n.t('inventory.field.required');
    }
    if (!this.name().trim()) {
      errors['name'] = this.i18n.t('inventory.field.required');
    }
    this.mergeLocationErrors(errors);
    this.fieldErrors.set(errors);
    if (Object.keys(errors).length) {
      focusFirstInventoryField(errors, this.fieldFocusOrder);
      return;
    }
    this.busy.set(true);
    this.errorText.set('');
    const location = this.locationPayload();
    this.api.createWarehouse({
      code: this.code().trim(),
      name: this.name().trim(),
      name_en: this.nameEn().trim() || null,
      branch_id: this.branchId() || null,
      warehouse_type: this.warehouseType(),
      bin_mode: this.binMode(),
      allow_negative_stock: this.allowNegative(),
      require_qc: this.requireQc(),
      latitude: location.latitude,
      longitude: location.longitude,
      address: location.address,
    }).subscribe({
      next: (res) => {
        this.busy.set(false);
        const branchCode = this.branches().find((branch) => branch.id === this.branchId())?.code ?? null;
        this.ctx.recordWarehouseCreated({
          warehouseType: this.warehouseType(),
          binMode: this.binMode(),
          branchCode,
        });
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
    this.mergeLocationErrors(errors);
    this.fieldErrors.set(errors);
    if (Object.keys(errors).length) {
      focusFirstInventoryField(errors, this.fieldFocusOrder);
      return;
    }
    this.busy.set(true);
    this.errorText.set('');
    const location = this.locationPayload();
    const originalLat = warehouse.latitude != null ? formatCoordinate(warehouse.latitude) : '';
    const originalLng = warehouse.longitude != null ? formatCoordinate(warehouse.longitude) : '';
    const originalAddress = warehouse.address ?? '';
    const changed = this.latitude().trim() !== originalLat
      || this.longitude().trim() !== originalLng
      || this.address().trim() !== originalAddress.trim();
    const clearAll = this.latitude().trim() === '' && this.longitude().trim() === '' && this.address().trim() === '';
    let clearLocation: boolean | null = null;
    if (this.locationCleared() || (changed && clearAll)) {
      clearLocation = true;
    }
    const payload = {
      name: this.name().trim(),
      name_en: this.nameEn().trim() || null,
      branch_id: this.branchId() || null,
      require_qc: this.requireQc(),
      allow_negative_stock: this.allowNegative(),
      ...(clearLocation
        ? { clear_location: true }
        : changed
          ? { latitude: location.latitude, longitude: location.longitude, address: location.address }
          : {}),
    };
    this.api.updateWarehouse(warehouse.id, payload).subscribe({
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
        this.errorText.set(this.errors.text(err));
      },
    });
  }

  requestDefaultBin(bin: BinDto): void {
    this.errorText.set('');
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

  onGridFreeze(event: BinFreezeEventLike): void {
    this.openFreeze.emit({ binId: event.binId, binCode: event.binCode, freeze: event.freeze });
  }

  onGridDefault(bin: BinDto): void {
    this.requestDefaultBin(bin);
  }

  onGridDetail(bin: BinDto): void {
    this.state.patch({ view: 'list', highlight: bin.id, gridBin: bin.id });
    focusInventoryElement(`inventory-bin-list-row-${bin.id}`);
  }

  onWizardSaved(event: { zoneId: string; result: BulkLocationResultDto | null }): void {
    this.state.patch({
      gridWizard: null,
      zone: event.zoneId || this.state.get('zone') || null,
      view: null,
      gridBin: null,
    });
    const warehouse = this.warehouse();
    if (warehouse) {
      this.loadLocations(warehouse.id);
    }
    this.saved.emit();
  }

  closeWizard(): void {
    this.state.patch({ gridWizard: null });
  }

  auditWarehouse(): void {
    if (this.warehouse()?.id) {
      this.openAudit.emit(this.warehouse()!.id);
    }
  }

  /** DES-UI-S13-005 §4.5 — quick actions from warehouse detail (permission gated). */
  quickReceipt(): void {
    this.quickNavigate('/receipts', { drawer: 'create', kind: 'receipt' });
  }

  quickIssue(): void {
    this.quickNavigate('/issues', { drawer: 'create', kind: 'issue' });
  }

  quickStocktake(): void {
    this.quickNavigate('/stocktakes', { drawer: 'create', kind: 'stocktake' });
  }

  quickStock(): void {
    this.quickNavigate('/stock', {});
  }

  private quickNavigate(path: string, query: Record<string, string>): void {
    const warehouse = this.warehouse();
    const code = String(warehouse?.code ?? '').trim();
    if (!code) {
      return;
    }
    this.ctx.selectWarehouse(code);
    void this.router.navigate([path], {
      queryParams: { warehouse: code, ...query },
    });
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
    if (Object.keys(fields).length) {
      this.errorText.set('');
      focusFirstInventoryField(fields, this.fieldFocusOrder);
    } else {
      this.errorText.set(mapped.message);
    }
  }

  requestClose(): void {
    this.state.patch({
      drawer: null, id: null, edit: null, confirm: null, tab: null, bin: null, highlight: null,
      gridWizard: null, gridBin: null, view: null, zone: null, rack: null,
    });
  }
}
