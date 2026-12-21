import { ChangeDetectionStrategy, Component, computed, inject, input } from '@angular/core';
import { I18nService } from '../../i18n/i18n.service';
import { TranslatePipe } from '../../i18n/translate.pipe';
import { InfoTooltipComponent } from '../info-tooltip/info-tooltip.component';

/**
 * Standard field wrapper for composite/custom content (DES-UI-S13-004 §2.6).
 * Do not wrap controls that already render their own label/error slot
 * (sharp-input/select/textarea, date-field, month-field, toggle, catalog-picker).
 */
@Component({
  selector: 'app-form-field',
  standalone: true,
  imports: [TranslatePipe, InfoTooltipComponent],
  templateUrl: './form-field.component.html',
  changeDetection: ChangeDetectionStrategy.OnPush,
  host: { class: 'block min-w-0' }
})
export class FormFieldComponent {
  private i18n = inject(I18nService);

  fieldId = input<string>('');
  labelKey = input<string>('');
  labelId = input<string>('');
  forId = input<string>('');
  required = input<boolean>(false);
  infoTooltipKey = input<string>('');
  infoTooltipId = input<string>('');
  hintKey = input<string>('');
  error = input<string | null>(null);
  errorId = input<string>('');
  reserveErrorSpace = input<boolean>(true);

  readonly errorText = computed(() => (this.error() ?? '').trim());
  readonly hasError = computed(() => this.errorText().length > 0);
  readonly messageText = computed(() => {
    if (this.hasError()) {
      return this.errorText();
    }
    const hintKey = this.hintKey();
    return hintKey ? this.i18n.t(hintKey) : '';
  });
  readonly hasMessage = computed(() => this.messageText().length > 0);
  readonly messageElementId = computed(() => {
    const explicit = this.errorId();
    if (explicit) {
      return explicit;
    }
    const field = this.fieldId();
    return field ? `${field}-error` : null;
  });
}
