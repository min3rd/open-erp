import { ChangeDetectionStrategy, Component, computed, input, output } from '@angular/core';
import { CommonModule } from '@angular/common';
import {
  SelectOption,
  SharpButtonComponent,
  SharpSelectComponent,
  TranslatePipe,
} from '@shared';
import { WarehouseDto } from '../core/inventory-api.service';

/**
 * DES-UI-S13-005 §4.2 — shared warehouse context bar inside the inventory
 * plugin (list screens, policy and audit). IDs are derived from `hostId`:
 * `<hostId>-warehouse-context`, `-warehouse-context-label`,
 * `-warehouse-context-value`, `-warehouse-picker` (+ option IDs) and
 * `-btn-forget-warehouse`.
 */
@Component({
  selector: 'app-inventory-context-bar',
  standalone: true,
  imports: [CommonModule, SharpButtonComponent, SharpSelectComponent, TranslatePipe],
  changeDetection: ChangeDetectionStrategy.OnPush,
  templateUrl: './inventory-context-bar.component.html',
})
export class InventoryContextBarComponent {
  readonly hostId = input.required<string>();
  readonly warehouses = input<WarehouseDto[]>([]);
  readonly valueCode = input('');
  readonly valueText = input('');
  readonly showPicker = input(true);
  readonly showForget = input(false);
  readonly canReadWarehouse = input(false);

  readonly warehouseChange = output<string>();
  readonly forget = output<void>();

  readonly contextId = computed(() => `${this.hostId()}-warehouse-context`);
  readonly labelId = computed(() => `${this.hostId()}-warehouse-context-label`);
  readonly valueId = computed(() => `${this.hostId()}-warehouse-context-value`);
  readonly pickerId = computed(() => `${this.hostId()}-warehouse-picker`);
  readonly forgetId = computed(() => `${this.hostId()}-btn-forget-warehouse`);

  readonly options = computed<SelectOption[]>(() => [
    {
      value: '',
      id: `${this.hostId()}-warehouse-picker-option-all`,
      labelKey: 'inventory.context.warehouse.all',
    },
    ...this.warehouses().map((warehouse) => ({
      value: warehouse.code,
      id: `${this.hostId()}-warehouse-picker-option-${warehouse.id}`,
      label: `${warehouse.code} - ${warehouse.name}`,
    })),
  ]);

  onSelect(value: string): void {
    this.warehouseChange.emit(value || '');
  }

  onForget(): void {
    if (!this.showForget()) {
      return;
    }
    this.forget.emit();
  }
}
