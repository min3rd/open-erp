import { Component, computed, input, model } from '@angular/core';
import { CommonModule } from '@angular/common';
import { FormsModule } from '@angular/forms';
import { TranslatePipe } from '../../i18n/translate.pipe';
import { SelectOption } from '../../models/ui.model';
import { InfoTooltipComponent } from '../info-tooltip/info-tooltip.component';

@Component({
  selector: 'app-sharp-select',
  standalone: true,
  imports: [CommonModule, FormsModule, TranslatePipe, InfoTooltipComponent],
  templateUrl: './sharp-select.component.html',
  host: { class: 'block' }
})
export class SharpSelectComponent {
  /** Explicit stable id forwarded to the single native `<select>` (preferred). */
  inputId = input<string>('');
  /** Legacy alias kept for backwards compatibility; new code must use `inputId`. */
  id = input<string>('');
  label = input<string>('');
  options = input<SelectOption[]>([]);
  hint = input<string>('');
  /** Optional accessible name for label-less selects (e.g. table cell/filter compact contexts). */
  ariaLabel = input<string>('');
  /** Optional stable QA hook forwarded to the single native `<select>`. */
  dataTestId = input<string>('');
  infoTooltipKey = input<string>('');
  infoTooltipId = input<string>('');
  error = input<string | null>(null);
  /** Stable id for the single error slot; defaults to `<inputId>-error`. */
  errorId = input<string>('');
  /** Reserve the 18px error row even when empty (prevents layout shift, BUG-764). */
  reserveErrorSpace = input<boolean>(true);
  disabled = input<boolean>(false);
  required = input<boolean>(false);

  value = model<string>('');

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
