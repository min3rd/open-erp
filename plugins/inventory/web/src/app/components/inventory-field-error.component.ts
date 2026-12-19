import { ChangeDetectionStrategy, Component, input } from '@angular/core';
import { CommonModule } from '@angular/common';

/** Inline accessible field error with a stable id (`<inputId>-error`). */
@Component({
  selector: 'app-inventory-field-error',
  standalone: true,
  imports: [CommonModule],
  changeDetection: ChangeDetectionStrategy.OnPush,
  templateUrl: './inventory-field-error.component.html',
})
export class InventoryFieldErrorComponent {
  readonly errorId = input.required<string>();
  readonly message = input<string>('');
  readonly field = input<string>('');
}
