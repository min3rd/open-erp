import { ChangeDetectionStrategy, Component, effect, inject, input, output, signal } from '@angular/core';
import { CommonModule } from '@angular/common';
import { TranslatePipe } from '@shared';
import { BinDto, InventoryApiService } from '../core/inventory-api.service';

export interface BinSelection {
  binId: string;
  binCode: string;
  isFrozen: boolean;
}

/**
 * Bin picker scoped to one warehouse (pageThrough `GET /warehouses/{id}/bins`).
 * Frozen bins are disabled with an i18n explanation; server still enforces.
 * Option IDs: `<inputId>-option-<binId>`.
 */
@Component({
  selector: 'app-inventory-bin-picker',
  standalone: true,
  imports: [CommonModule, TranslatePipe],
  changeDetection: ChangeDetectionStrategy.OnPush,
  templateUrl: './inventory-bin-picker.component.html',
  host: { class: 'block min-w-0' },
})
export class InventoryBinPickerComponent {
  private api = inject(InventoryApiService);

  readonly inputId = input.required<string>();
  readonly warehouseId = input('');
  readonly value = input('');
  readonly labelKey = input('inventory.col.bin');
  readonly placeholderKey = input('inventory.field.bin_select');
  readonly disabled = input(false);
  readonly error = input('');
  readonly errorId = input('');
  readonly reserveErrorSpace = input(true);
  readonly valueChange = output<BinSelection>();

  readonly bins = signal<BinDto[]>([]);
  readonly loading = signal(false);
  readonly loaded = signal(false);
  private lastWarehouseId = '';

  constructor() {
    effect(() => {
      const warehouseId = this.warehouseId();
      if (warehouseId === this.lastWarehouseId) {
        return;
      }
      this.lastWarehouseId = warehouseId;
      if (!warehouseId) {
        this.bins.set([]);
        this.loaded.set(false);
        return;
      }
      this.loadAll(warehouseId);
    });
  }

  private loadAll(warehouseId: string): void {
    this.loading.set(true);
    const collected: BinDto[] = [];
    const size = 50;
    const fetchPage = (page: number): void => {
      this.api.listBins(warehouseId, { page, size }).subscribe({
        next: (res) => {
          collected.push(...(res.data?.items ?? []));
          const totalPages = res.data?.total_pages ?? 0;
          if (page + 1 < totalPages && page < 50) {
            fetchPage(page + 1);
            return;
          }
          this.bins.set(collected);
          this.loading.set(false);
          this.loaded.set(true);
        },
        error: () => {
          this.bins.set([]);
          this.loading.set(false);
          this.loaded.set(true);
        },
      });
    };
    fetchPage(0);
  }

  optionId(bin: BinDto): string {
    return `${this.inputId()}-option-${bin.id}`;
  }

  resolvedErrorId(): string {
    return this.errorId() || `${this.inputId()}-error`;
  }

  onChange(event: Event): void {
    const binId = (event.target as HTMLSelectElement).value;
    const match = this.bins().find((bin) => bin.id === binId);
    if (match) {
      this.valueChange.emit({ binId: match.id, binCode: match.code, isFrozen: match.is_frozen });
    } else {
      this.valueChange.emit({ binId: '', binCode: '', isFrozen: false });
    }
  }
}
