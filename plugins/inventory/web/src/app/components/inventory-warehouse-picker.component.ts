import { ChangeDetectionStrategy, Component, effect, inject, input, output, signal } from '@angular/core';
import { CommonModule } from '@angular/common';
import { TranslatePipe } from '@shared';
import { InventoryApiService, WarehouseDto } from '../core/inventory-api.service';

export interface WarehouseSelection {
  id: string;
  code: string;
  name: string;
}

/**
 * Plugin-owned warehouse picker (pageThrough `GET /warehouses`). Never accepts
 * free text: the emitted value always comes from the loaded catalog.
 * Option IDs: `<inputId>-option-<warehouseId>`.
 */
@Component({
  selector: 'app-inventory-warehouse-picker',
  standalone: true,
  imports: [CommonModule, TranslatePipe],
  changeDetection: ChangeDetectionStrategy.OnPush,
  templateUrl: './inventory-warehouse-picker.component.html',
  host: { class: 'block min-w-0' },
})
export class InventoryWarehousePickerComponent {
  private api = inject(InventoryApiService);

  readonly inputId = input.required<string>();
  readonly labelKey = input('inventory.filter.warehouse');
  readonly placeholderKey = input('inventory.warehouse.picker.prompt');
  readonly value = input('');
  readonly disabled = input(false);
  readonly ariaLabel = input('');
  readonly error = input('');
  readonly errorId = input('');
  readonly reserveErrorSpace = input(true);
  readonly valueChange = output<WarehouseSelection>();

  readonly warehouses = signal<WarehouseDto[]>([]);
  readonly loading = signal(false);
  readonly loaded = signal(false);

  constructor() {
    this.loadAll();
  }

  private loadAll(): void {
    this.loading.set(true);
    const collected: WarehouseDto[] = [];
    const size = 50;
    const fetchPage = (page: number): void => {
      this.api.listWarehouses({ page, size }).subscribe({
        next: (res) => {
          collected.push(...(res.data?.items ?? []));
          const totalPages = res.data?.total_pages ?? 0;
          if (page + 1 < totalPages && page < 50) {
            fetchPage(page + 1);
            return;
          }
          this.warehouses.set(collected);
          this.loading.set(false);
          this.loaded.set(true);
        },
        error: () => {
          this.loading.set(false);
          this.loaded.set(true);
        },
      });
    };
    fetchPage(0);
  }

  resolvedErrorId(): string {
    return this.errorId() || `${this.inputId()}-error`;
  }

  optionId(warehouse: WarehouseDto): string {
    return `${this.inputId()}-option-${warehouse.id}`;
  }

  onChange(event: Event): void {
    const code = (event.target as HTMLSelectElement).value;
    const match = this.warehouses().find((item) => item.code === code);
    if (match) {
      this.valueChange.emit({ id: match.id, code: match.code, name: match.name });
    } else {
      this.valueChange.emit({ id: '', code: '', name: '' });
    }
  }
}
