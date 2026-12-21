import { Component, computed, input, model, signal } from '@angular/core';
import { CommonModule } from '@angular/common';
import { IconComponent } from '../icon/icon.component';
import { InfoTooltipComponent } from '../info-tooltip/info-tooltip.component';

/** Month input displayed as `mm/yyyy`; model stays `yyyy-MM`. */
@Component({
  selector: 'app-month-field',
  standalone: true,
  imports: [CommonModule, IconComponent, InfoTooltipComponent],
  templateUrl: './month-field.component.html',
  host: { class: 'block' },
})
export class MonthFieldComponent {
  /** Stable id forwarded to the visible text input; picker derives `<inputId>-picker`. */
  inputId = input<string>('');
  value = model<string>('');
  placeholder = input<string>('mm/yyyy');
  disabled = input<boolean>(false);
  ariaLabel = input<string>('');
  /** Optional stable QA hook forwarded to the visible text input. */
  dataTestId = input<string>('');
  label = input<string>('');
  required = input<boolean>(false);
  hint = input<string>('');
  infoTooltipKey = input<string>('');
  infoTooltipId = input<string>('');
  error = input<string>('');
  errorId = input<string>('');
  /** Reserve the 18px error row even when empty (prevents layout shift). */
  reserveErrorSpace = input<boolean>(true);

  readonly invalid = signal(false);
  readonly resolvedErrorId = computed(() => this.errorId() || (this.inputId() ? `${this.inputId()}-error` : ''));
  readonly hasError = computed(() => this.error().trim().length > 0);
  readonly describedBy = computed(() =>
    this.hasError() || this.invalid() ? this.resolvedErrorId() || null : null
  );
  readonly display = computed(() => {
    const value = this.value();
    const match = /^(\d{4})-(\d{2})$/.exec(value || '');
    return match ? `${match[2]}/${match[1]}` : '';
  });

  onInput(event: Event): void {
    const text = (event.target as HTMLInputElement).value.trim();
    if (!text) {
      this.invalid.set(false);
      this.value.set('');
      return;
    }
    const match = /^(\d{1,2})[/-](\d{4})$/.exec(text);
    if (!match) {
      this.invalid.set(true);
      return;
    }
    const month = Number(match[1]);
    const year = Number(match[2]);
    if (month < 1 || month > 12) {
      this.invalid.set(true);
      return;
    }
    this.invalid.set(false);
    this.value.set(`${year}-${String(month).padStart(2, '0')}`);
  }

  onBlur(event: Event): void {
    if (this.invalid()) {
      (event.target as HTMLInputElement).value = this.display();
      this.invalid.set(false);
    }
  }

  openPicker(native: HTMLInputElement): void {
    if (this.disabled()) {
      return;
    }
    if (typeof native.showPicker === 'function') {
      native.showPicker();
    } else {
      native.click();
    }
  }

  onNativeChange(event: Event): void {
    const value = (event.target as HTMLInputElement).value;
    if (value) {
      this.value.set(value);
    }
  }
}
