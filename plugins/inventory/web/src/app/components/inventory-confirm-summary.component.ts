import { ChangeDetectionStrategy, Component, input, output } from '@angular/core';
import { CommonModule } from '@angular/common';
import {
  SharpButtonComponent,
  TranslatePipe
} from '@shared';

export interface ConfirmLine {
  labelKey: string;
  /** Already translated/format value. */
  value?: string;
  valueKey?: string;
  params?: Record<string, unknown>;
}

/**
 * Inline confirmation block (never a modal). Shown at `?confirm=<action>`.
 * IDs: `<summaryId>`, `<confirmButtonId>`, `<cancelButtonId>`.
 */
@Component({
  selector: 'app-inventory-confirm-summary',
  standalone: true,
  imports: [CommonModule, SharpButtonComponent, TranslatePipe],
  changeDetection: ChangeDetectionStrategy.OnPush,
  templateUrl: './inventory-confirm-summary.component.html',
})
export class InventoryConfirmSummaryComponent {
  readonly summaryId = input.required<string>();
  readonly titleKey = input('inventory.confirm.title');
  readonly hintKey = input('');
  readonly lines = input<ConfirmLine[]>([]);
  readonly confirmButtonId = input.required<string>();
  readonly confirmLabelKey = input('COMMON_CONFIRM');
  readonly confirmVariant = input<'primary' | 'danger' | 'outline'>('primary');
  readonly cancelButtonId = input.required<string>();
  readonly busy = input(false);
  readonly error = input('');

  readonly confirm = output<void>();
  readonly cancel = output<void>();
}
