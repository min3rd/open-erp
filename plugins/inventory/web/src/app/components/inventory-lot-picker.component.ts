import { ChangeDetectionStrategy, Component, effect, inject, input, output, signal } from '@angular/core';
import { CommonModule } from '@angular/common';
import { TranslatePipe } from '@shared';
import { InventoryApiService, LotDto } from '../core/inventory-api.service';
import { formatDateOnly } from '../core/inventory-display.util';

export interface LotSelection {
  lotId: string;
  lotNo: string;
  expiryDate: string | null;
}

/**
 * Lot picker (only PASS lots): pageThrough `GET /lots?sku_id=&qc_status=PASS`.
 * Option IDs: `<inputId>-option-<lotId>`.
 */
@Component({
  selector: 'app-inventory-lot-picker',
  standalone: true,
  imports: [CommonModule, TranslatePipe],
  changeDetection: ChangeDetectionStrategy.OnPush,
  templateUrl: './inventory-lot-picker.component.html',
  host: { class: 'block min-w-0' },
})
export class InventoryLotPickerComponent {
  private api = inject(InventoryApiService);

  readonly inputId = input.required<string>();
  readonly skuId = input('');
  readonly value = input('');
  readonly labelKey = input('inventory.col.lot');
  readonly placeholderKey = input('inventory.issue.field.lot_auto_hint');
  readonly disabled = input(false);
  readonly error = input('');
  readonly errorId = input('');
  readonly reserveErrorSpace = input(true);
  readonly valueChange = output<LotSelection>();

  readonly lots = signal<LotDto[]>([]);
  readonly loading = signal(false);
  private lastSkuId = '';

  constructor() {
    effect(() => {
      const skuId = this.skuId();
      if (skuId === this.lastSkuId) {
        return;
      }
      this.lastSkuId = skuId;
      if (!skuId) {
        this.lots.set([]);
        return;
      }
      this.loadAll(skuId);
    });
  }

  private loadAll(skuId: string): void {
    this.loading.set(true);
    const collected: LotDto[] = [];
    const size = 50;
    const fetchPage = (page: number): void => {
      this.api.listLots({ sku_id: skuId, qc_status: 'PASS', page, size }).subscribe({
        next: (res) => {
          collected.push(...(res.data?.items ?? []));
          const totalPages = res.data?.total_pages ?? 0;
          if (page + 1 < totalPages && page < 50) {
            fetchPage(page + 1);
            return;
          }
          this.lots.set(collected);
          this.loading.set(false);
        },
        error: () => {
          this.lots.set([]);
          this.loading.set(false);
        },
      });
    };
    fetchPage(0);
  }

  optionId(lot: LotDto): string {
    return `${this.inputId()}-option-${lot.id}`;
  }

  displayLot(lot: LotDto): string {
    const expiry = lot.expiry_date ? formatDateOnly(lot.expiry_date) : '';
    const parts = [lot.lot_no];
    if (lot.sku_name && lot.sku_name !== lot.lot_no) {
      parts.push(lot.sku_name);
    }
    if (expiry) {
      parts.push(expiry);
    }
    return parts.join(' · ');
  }

  resolvedErrorId(): string {
    return this.errorId() || `${this.inputId()}-error`;
  }

  onChange(event: Event): void {
    const lotId = (event.target as HTMLSelectElement).value;
    const match = this.lots().find((lot) => lot.id === lotId);
    if (match) {
      this.valueChange.emit({
        lotId: match.id,
        lotNo: match.lot_no,
        expiryDate: match.expiry_date ?? null,
      });
    } else {
      this.valueChange.emit({ lotId: '', lotNo: '', expiryDate: null });
    }
  }
}
