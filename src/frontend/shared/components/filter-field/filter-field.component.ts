import { ChangeDetectionStrategy, Component, computed, inject, input } from '@angular/core';
import { I18nService } from '../../i18n/i18n.service';
import { TranslatePipe } from '../../i18n/translate.pipe';
import { InfoTooltipComponent } from '../info-tooltip/info-tooltip.component';

/**
 * Standard filter/search field (DES-UI-S13-004 §2.4).
 * The wrapper owns label row, control slot and a fixed 18px message row so
 * every toolbar field keeps the same height whether or not a hint/error shows.
 */
@Component({
  selector: 'app-filter-field',
  standalone: true,
  imports: [TranslatePipe, InfoTooltipComponent],
  templateUrl: './filter-field.component.html',
  changeDetection: ChangeDetectionStrategy.OnPush,
  host: { class: 'block min-w-0' }
})
export class FilterFieldComponent {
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

  readonly errorText = computed(() => (this.error() ?? '').trim());
  readonly hasError = computed(() => this.errorText().length > 0);
  readonly messageText = computed(() => {
    if (this.hasError()) {
      return this.errorText();
    }
    const hintKey = this.hintKey();
    return hintKey ? this.i18n.t(hintKey) : '';
  });
  readonly messageElementId = computed(() => {
    const explicit = this.errorId();
    if (explicit) {
      return explicit;
    }
    const field = this.fieldId();
    if (field) {
      return `${field}-error`;
    }
    const forId = this.forId();
    return forId ? `${forId}-filter-error` : null;
  });
}
