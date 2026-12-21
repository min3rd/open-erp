import { ChangeDetectionStrategy, Component, inject, input, output, signal } from '@angular/core';
import { CommonModule } from '@angular/common';
import {
  SharpButtonComponent,
  TranslatePipe
} from '@shared';
import { InventoryApiService } from '../core/inventory-api.service';
import { slugKey } from '../core/inventory-display.util';

interface SerialEntry {
  id: string;
  serialNo: string;
}

/**
 * Serial input (keyboard-wedge friendly): type/scan `serial_no` then Enter to
 * resolve through `GET /serials?serial_no=&sku_id=`. The emitted value is
 * always a list of resolved serial IDs; free text is never sent as an id.
 */
@Component({
  selector: 'app-inventory-serial-input',
  standalone: true,
  imports: [CommonModule, SharpButtonComponent, TranslatePipe],
  changeDetection: ChangeDetectionStrategy.OnPush,
  templateUrl: './inventory-serial-input.component.html',
})
export class InventorySerialInputComponent {
  private api = inject(InventoryApiService);

  readonly inputId = input.required<string>();
  readonly skuId = input('');
  readonly ariaLabel = input('');
  readonly disabled = input(false);
  readonly error = input<string | null>(null);
  readonly valueChange = output<string[]>();

  readonly entries = signal<SerialEntry[]>([]);
  readonly query = signal('');
  readonly busy = signal(false);
  readonly internalError = signal('');

  private readonly initialApplied = signal(false);

  /** Seed already-selected serial IDs from a persisted line (labels stay hidden count). */
  init(ids: string[] | null | undefined): void {
    if (this.initialApplied()) {
      return;
    }
    this.initialApplied.set(true);
    if (ids?.length) {
      this.entries.set(ids.map((id) => ({ id, serialNo: '' })));
    }
  }

  onInput(event: Event): void {
    this.query.set((event.target as HTMLInputElement).value);
  }

  onKeydown(event: KeyboardEvent): void {
    if (event.key === 'Enter') {
      event.preventDefault();
      this.add();
    }
  }

  add(): void {
    const raw = this.query().trim();
    if (!raw || this.busy()) {
      return;
    }
    if (this.entries().some((entry) => entry.serialNo && entry.serialNo.toLowerCase() === raw.toLowerCase())) {
      this.internalError.set('inventory.error.INV_SERIAL_DUPLICATE');
      return;
    }
    this.busy.set(true);
    this.internalError.set('');
    this.api.listSerials({ serial_no: raw, sku_id: this.skuId() || undefined, page: 0, size: 20 }).subscribe({
      next: (res) => {
        const items = res.data?.items ?? [];
        const match = items.find((item) => item.serial_no && item.serial_no.toLowerCase() === raw.toLowerCase())
          ?? (items.length === 1 ? items[0] : undefined);
        this.busy.set(false);
        if (!match) {
          this.internalError.set('inventory.error.ERR_SERIAL_NOT_IN_STOCK');
          return;
        }
        if (this.entries().some((entry) => entry.id === match.id)) {
          this.internalError.set('inventory.error.INV_SERIAL_DUPLICATE');
          return;
        }
        const next = [...this.entries(), { id: match.id, serialNo: match.serial_no }];
        this.entries.set(next);
        this.query.set('');
        this.emit();
      },
      error: () => {
        this.busy.set(false);
        this.internalError.set('inventory.error.ERR_SERIAL_NOT_IN_STOCK');
      },
    });
  }

  remove(id: string): void {
    this.entries.set(this.entries().filter((entry) => entry.id !== id));
    this.emit();
  }

  chipId(entry: SerialEntry): string {
    return `${this.inputId()}-chip-${slugKey(entry.serialNo || entry.id)}`;
  }

  private emit(): void {
    this.valueChange.emit(this.entries().map((entry) => entry.id));
  }
}
