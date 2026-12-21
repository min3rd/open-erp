import { Component, computed, input, model } from '@angular/core';
import { CommonModule } from '@angular/common';
import { InfoTooltipComponent } from '../info-tooltip/info-tooltip.component';

export type ToggleSize = 'sm' | 'touch';

@Component({
  selector: 'app-sharp-toggle',
  standalone: true,
  imports: [CommonModule, InfoTooltipComponent],
  templateUrl: './sharp-toggle.component.html',
  host: { class: 'block' }
})
export class SharpToggleComponent {
  /** Stable id forwarded to the single native `<button role="switch">`. */
  buttonId = input<string>('');
  checked = model<boolean>(false);
  disabled = input<boolean>(false);
  ariaLabel = input<string>('');
  /** Optional stable QA hook forwarded to the single native switch button. */
  dataTestId = input<string>('');
  title = input<string>('');
  /** Kept for backwards compatibility; hit area is always >=40px mobile / 32px desktop. */
  size = input<ToggleSize>('sm');
  /** When non-empty renders the standard field anatomy (label row + control row + error slot). */
  label = input<string>('');
  labelId = input<string>('');
  required = input<boolean>(false);
  hint = input<string>('');
  infoTooltipKey = input<string>('');
  infoTooltipId = input<string>('');
  error = input<string | null>(null);
  errorId = input<string>('');
  reserveErrorSpace = input<boolean>(true);

  readonly showField = computed(() => this.label().trim().length > 0);
  readonly errorText = computed(() => (this.error() ?? '').trim());
  readonly hasError = computed(() => this.errorText().length > 0);
  readonly errorElementId = computed(() => {
    const explicit = this.errorId();
    if (explicit) {
      return explicit;
    }
    const id = this.buttonId();
    return id ? `${id}-error` : null;
  });
  readonly labelledBy = computed(() => this.labelId() || null);

  toggle() {
    if (!this.disabled()) {
      this.checked.set(!this.checked());
    }
  }
}
