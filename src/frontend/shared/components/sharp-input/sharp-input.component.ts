import { Component, computed, input, model, output } from '@angular/core';
import { CommonModule } from '@angular/common';
import { FormsModule } from '@angular/forms';
import { InfoTooltipComponent } from '../info-tooltip/info-tooltip.component';

@Component({
  selector: 'app-sharp-input',
  standalone: true,
  imports: [CommonModule, FormsModule, InfoTooltipComponent],
  templateUrl: './sharp-input.component.html',
  host: { class: 'block' }
})
export class SharpInputComponent {
  /** Explicit stable id forwarded to the single native `<input>` (preferred). */
  inputId = input<string>('');
  /** Legacy alias kept for backwards compatibility; new code must use `inputId`. */
  id = input<string>('');
  label = input<string>('');
  type = input<string>('text');
  placeholder = input<string>('');
  hint = input<string>('');
  /** Optional native tooltip forwarded to the single native `<input>`. */
  title = input<string>('');
  /** Optional accessible name for label-less inputs (compact/filter/table contexts). */
  ariaLabel = input<string>('');
  /** Optional stable QA hook forwarded to the single native `<input>`. */
  dataTestId = input<string>('');
  infoTooltipKey = input<string>('');
  infoTooltipId = input<string>('');
  list = input<string>('');
  maxlength = input<number | null>(null);
  step = input<string>('');
  min = input<string | number | null>(null);
  max = input<string | number | null>(null);
  inputmode = input<string>('');
  error = input<string | null>(null);
  /** Stable id for the single error slot; defaults to `<inputId>-error`. */
  errorId = input<string>('');
  /** Reserve the 18px error row even when empty (prevents layout shift, BUG-764). */
  reserveErrorSpace = input<boolean>(true);
  disabled = input<boolean>(false);
  required = input<boolean>(false);

  value = model<string>('');
  keydownEnter = output<void>();
  blurred = output<void>();

  readonly controlId = computed(() => this.inputId() || this.id() || null);
  readonly errorElementId = computed(() => {
    const explicit = this.errorId();
    if (explicit) {
      return explicit;
    }
    const control = this.controlId();
    return control ? `${control}-error` : null;
  });
  readonly errorText = computed(() => (this.error() ?? '').trim());
  readonly hasError = computed(() => this.errorText().length > 0);
}
