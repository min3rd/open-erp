import {
  ChangeDetectionStrategy,
  Component,
  computed,
  effect,
  inject,
  input,
  output,
  untracked,
} from '@angular/core';
import { CommonModule } from '@angular/common';
import { I18nService, SelectOption, SharpButtonComponent, SharpSelectComponent, TranslatePipe, entityLabel ,
  FilterFieldComponent,
  FilterToolbarComponent
} from '@shared';
import { BinDto, RackDto, ZoneDto } from '../core/inventory-api.service';
import { InventoryListStateService } from '../core/inventory-list-state.service';
import { BinFreezeEventLike } from './inventory-location-grid.util';

/**
 * Zone/rack/bin grid (DES-UI-S13-003 §5 / TASK-778).
 * CSS grid (no library): rows = grid_row, columns = grid_col. Legacy bins with
 * null grid coordinates stay listed below the grid and remain editable through
 * the flat list view. View/zone/selection/wizard live in the URL query.
 */
@Component({
  selector: 'app-inventory-location-grid',
  standalone: true,
  imports: [CommonModule, SharpButtonComponent, SharpSelectComponent, TranslatePipe,
    FilterFieldComponent,
    FilterToolbarComponent
  ],
  changeDetection: ChangeDetectionStrategy.OnPush,
  templateUrl: './inventory-location-grid.component.html',
})
export class InventoryLocationGridComponent {
  private i18n = inject(I18nService);
  private state = inject(InventoryListStateService);

  readonly bins = input<BinDto[]>([]);
  readonly racks = input<RackDto[]>([]);
  readonly zones = input<ZoneDto[]>([]);
  readonly canManage = input(false);
  readonly loading = input(false);
  readonly errorText = input('');
  readonly selectedBinId = input('');

  readonly freeze = output<BinFreezeEventLike>();
  readonly setDefault = output<BinDto>();
  readonly detail = output<BinDto>();
  readonly retry = output<void>();

  readonly view = computed<'grid' | 'list'>(() => (this.state.get('view') === 'list' ? 'list' : 'grid'));

  readonly zoneOptions = computed<SelectOption[]>(() => this.zones().map((zone) => ({
    id: 'inventory-location-grid-filter-zone-option-' + zone.id,
    value: zone.id,
    label: `${zone.code}${zone.name && zone.name !== zone.code ? ' - ' + zone.name : ''}`,
  })));

  readonly activeZone = computed<ZoneDto | null>(() => {
    const zones = this.zones();
    if (!zones.length) {
      return null;
    }
    const param = this.state.get('zone');
    const selected = zones.find((zone) => zone.id === param);
    if (selected) {
      return selected;
    }
    const withGrid = zones.find((zone) =>
      this.bins().some((bin) => bin.zone_id === zone.id && bin.grid_row != null && bin.grid_col != null),
    );
    return withGrid ?? zones[0];
  });

  readonly zoneBins = computed<BinDto[]>(() => {
    const zone = this.activeZone();
    if (!zone) {
      return [];
    }
    return this.bins().filter((bin) => bin.zone_id === zone.id);
  });

  readonly gridBins = computed<BinDto[]>(() =>
    this.zoneBins().filter((bin) => bin.grid_row != null && bin.grid_col != null && bin.grid_row > 0 && bin.grid_col > 0),
  );

  readonly legacyBins = computed<BinDto[]>(() =>
    this.zoneBins().filter((bin) => bin.grid_row == null || bin.grid_col == null),
  );

  readonly gridRows = computed<number[]>(() => {
    const set = new Set<number>();
    for (const bin of this.gridBins()) {
      if (bin.grid_row != null) {
        set.add(bin.grid_row);
      }
    }
    return [...set].sort((a, b) => a - b);
  });

  readonly gridCols = computed<number[]>(() => {
    let max = 0;
    for (const bin of this.gridBins()) {
      if (bin.grid_col != null && bin.grid_col > max) {
        max = bin.grid_col;
      }
    }
    return Array.from({ length: Math.max(max, 1) }, (_, index) => index + 1);
  });

  private readonly cellMap = computed<Map<string, BinDto>>(() => {
    const map = new Map<string, BinDto>();
    for (const bin of this.gridBins()) {
      if (bin.grid_row == null || bin.grid_col == null) {
        continue;
      }
      const key = `${bin.grid_row}:${bin.grid_col}`;
      const existing = map.get(key);
      if (!existing || (bin.grid_level ?? 0) < (existing.grid_level ?? 0)) {
        map.set(key, bin);
      }
    }
    return map;
  });

  readonly gridTemplateColumns = computed(() =>
    `minmax(5.5rem, auto) repeat(${this.gridCols().length}, minmax(2.5rem, 1fr))`,
  );

  readonly selectedBin = computed<BinDto | null>(() => {
    const id = this.selectedBinId();
    if (!id) {
      return null;
    }
    return this.zoneBins().find((bin) => bin.id === id) ?? null;
  });

  constructor() {
    effect(() => {
      const zones = this.zones();
      if (!zones.length) {
        return;
      }
      const param = this.state.get('zone');
      // Only derive a fallback when the URL has no zone yet. Do not overwrite an
      // explicit zone (e.g. a freshly created zone from the wizard) while the
      // refreshed zone list is still in flight — otherwise the grid snaps back
      // to the old zone (BUG-770).
      if (param) {
        return;
      }
      const fallback = untracked(() => this.activeZone());
      if (fallback) {
        untracked(() => this.state.patch({ zone: fallback.id }, true));
      }
    });
  }

  updateView(view: 'grid' | 'list'): void {
    this.state.patch({ view: view === 'list' ? 'list' : null });
  }

  onZoneChange(event: Event): void {
    const value = (event.target as HTMLSelectElement).value;
    this.state.patch({ zone: value || null, gridBin: null });
  }

  onZoneSelect(value: string): void {
    this.state.patch({ zone: value || null, gridBin: null });
  }

  openWizard(): void {
    if (!this.canManage()) {
      return;
    }
    this.state.patch({ gridWizard: '1' });
  }

  selectBin(bin: BinDto): void {
    this.state.patch({ gridBin: bin.id === this.selectedBinId() ? null : bin.id });
  }

  cellAt(row: number, col: number): BinDto | null {
    return this.cellMap().get(`${row}:${col}`) ?? null;
  }

  rackLabel(row: number): string {
    const zone = this.activeZone();
    const rack = this.racks().find(
      (item) => item.zone_id === zone?.id && item.grid_row === row,
    );
    if (rack) {
      const label = entityLabel(rack.code, rack.name);
      if (label) {
        return label;
      }
    }
    return this.i18n.t('inventory.location.grid.row_aria', { row });
  }

  binStatusKey(bin: BinDto): string | null {
    if (bin.is_active === false) {
      return 'inventory.location.grid.status.inactive';
    }
    if (bin.is_frozen) {
      return 'inventory.location.grid.status.frozen';
    }
    if (bin.is_default) {
      return 'inventory.location.grid.status.default';
    }
    return null;
  }

  binStatusText(bin: BinDto): string {
    const key = this.binStatusKey(bin);
    return key ? this.i18n.t(key) : this.i18n.t('enum.inventory.active_status.ACTIVE');
  }

  cellAria(bin: BinDto): string {
    return this.i18n.t('inventory.location.grid.cell_aria', {
      code: bin.code,
      status: this.binStatusText(bin),
    });
  }

  binTitle(bin: BinDto): string {
    return entityLabel(bin.code, bin.name) || bin.code;
  }

  onCellKeydown(event: KeyboardEvent, rowIndex: number, colIndex: number): void {
    const rows = this.gridRows();
    const cols = this.gridCols();
    let nextRow = rowIndex;
    let nextCol = colIndex;
    switch (event.key) {
      case 'ArrowRight':
        nextCol = colIndex + 1;
        break;
      case 'ArrowLeft':
        nextCol = colIndex - 1;
        break;
      case 'ArrowDown':
        nextRow = rowIndex + 1;
        break;
      case 'ArrowUp':
        nextRow = rowIndex - 1;
        break;
      case 'Home':
        nextCol = 0;
        break;
      case 'End':
        nextCol = cols.length - 1;
        break;
      default:
        return;
    }
    if (nextRow < 0 || nextRow >= rows.length || nextCol < 0 || nextCol >= cols.length) {
      event.preventDefault();
      return;
    }
    event.preventDefault();
    const target = this.cellAt(rows[nextRow], cols[nextCol]);
    if (target && typeof document !== 'undefined') {
      const element = document.getElementById(`inventory-location-grid-cell-${target.id}`);
      element?.focus();
    }
  }

  requestFreeze(bin: BinDto, freeze: boolean): void {
    this.freeze.emit({ binId: bin.id, binCode: bin.code, freeze });
  }

  selectDetailForList(bin: BinDto): void {
    this.detail.emit(bin);
  }
}
