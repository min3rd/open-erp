import { ChangeDetectionStrategy, Component, inject, input } from '@angular/core';
import { CommonModule } from '@angular/common';
import {
  IconComponent,
  SharpButtonComponent,
  TranslatePipe
} from '@shared';
import { InventoryToastService, InventoryToastType } from '../core/inventory-toast.service';

/**
 * Plugin-owned toast stack. Global: fixed top-right (`z-40`, ids
 * `inventory-toast-*`). Inline drawer: `inlinePrefix="inventory-receipt"` →
 * ids `inventory-receipt-drawer-toast-*` rendered inside the drawer.
 */
@Component({
  selector: 'app-inventory-toast-stack',
  standalone: true,
  imports: [CommonModule, SharpButtonComponent, IconComponent, TranslatePipe],
  changeDetection: ChangeDetectionStrategy.OnPush,
  templateUrl: './inventory-toast-stack.component.html',
})
export class InventoryToastStackComponent {
  readonly toast = inject(InventoryToastService);
  /** Empty = global fixed stack; otherwise inline drawer prefix. */
  readonly inlinePrefix = input('');

  isInline(): boolean {
    return Boolean(this.inlinePrefix());
  }

  stackId(): string {
    return this.isInline()
      ? `${this.inlinePrefix()}-drawer-toast-stack`
      : 'inventory-toast-stack';
  }

  blockId(type: InventoryToastType): string {
    return this.isInline()
      ? `${this.inlinePrefix()}-drawer-toast-${type}`
      : `inventory-toast-${type}`;
  }

  closeId(type: InventoryToastType): string {
    return `${this.blockId(type)}-close`;
  }

  dismiss(type: InventoryToastType): void {
    this.toast.dismiss(type);
  }

  stackClass(): string {
    return this.isInline()
      ? 'space-y-1.5'
      : 'inventory-toast-stack fixed end-2 top-2 z-40 flex w-[min(24rem,calc(100vw-1rem))] flex-col gap-1';
  }
}
