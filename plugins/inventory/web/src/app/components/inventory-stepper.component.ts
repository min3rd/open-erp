import { ChangeDetectionStrategy, Component, computed, input, output } from '@angular/core';
import { CommonModule } from '@angular/common';
import { ColorVariant, SharpButtonComponent, TranslatePipe } from '@shared';

export interface InventoryStepDef {
  /** 1-based step number (the URL ?step= value). */
  n: number;
  labelKey: string;
}

/**
 * DES-UI 0.6 §14.3.3 — plugin-owned 1-2-3 stepper.
 * Not the shared `app-period-stepper` (hard-coded 5 attendance steps): this one
 * is generic, route-driven and stays inside plugins/inventory/web.
 * Stable IDs: root `inventory-<prefix>-stepper`, steps `inventory-<prefix>-step-<n>`,
 * navigation `<root>-prev` / `<root>-next` (DES-UI §14.7 / PM reading guide §9).
 */
@Component({
  selector: 'app-inventory-stepper',
  standalone: true,
  imports: [CommonModule, SharpButtonComponent, TranslatePipe],
  changeDetection: ChangeDetectionStrategy.OnPush,
  templateUrl: './inventory-stepper.component.html',
})
export class InventoryStepperComponent {
  /** Single native root id, e.g. `inventory-receipt-stepper`. */
  readonly hostId = input.required<string>();
  readonly steps = input<ReadonlyArray<InventoryStepDef>>([]);
  readonly step = input(1);

  readonly stepChange = output<number>();

  readonly activeVariant = ColorVariant.PRIMARY;
  readonly idleVariant = ColorVariant.DEFAULT;

  /** `inventory-receipt-stepper` -> `inventory-receipt-step-2`. */
  readonly stepIdPrefix = computed(() => this.hostId().replace(/-stepper$/, ''));

  stepId(n: number): string {
    return `${this.stepIdPrefix()}-step-${n}`;
  }

  /** Shared token classes on a native step button so #id and aria-current land
   *  on the same interactive element (the shared button forwards only its id). */
  stepClasses(n: number): string {
    const base = 'op-press inline-flex items-center gap-1 rounded-none border px-2 py-1 text-xs min-h-10 sm:min-h-0';
    const variant = n === this.step() ? this.activeVariant : this.idleVariant;
    const token = variant === ColorVariant.PRIMARY
      ? 'border-transparent bg-accent text-accent-contrast'
      : 'border-default bg-transparent text-ink hover:bg-surface-muted';
    return `${base} ${token}`;
  }

  prevId(): string {
    return `${this.hostId()}-prev`;
  }

  nextId(): string {
    return `${this.hostId()}-next`;
  }

  canGoPrev(): boolean {
    return this.step() > 1;
  }

  canGoNext(): boolean {
    return this.step() < this.steps().length;
  }
}
