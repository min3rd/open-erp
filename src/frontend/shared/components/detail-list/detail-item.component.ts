import { Component, computed, inject, input } from '@angular/core';
import { I18nService } from '../../i18n/i18n.service';
import { TranslatePipe } from '../../i18n/translate.pipe';

/**
 * One label/value row of `app-detail-list` (BUG-761 / ADR-S13-010 D4).
 * Label 11px muted, value 12px ink; gutter 12px mobile / 16px desktop;
 * empty values render the shared `COMMON_EMPTY_VALUE` dash.
 */
@Component({
  selector: 'app-detail-item',
  standalone: true,
  imports: [TranslatePipe],
  templateUrl: './detail-item.component.html',
  host: { class: 'contents' },
})
export class DetailItemComponent {
  private i18n = inject(I18nService);

  labelKey = input.required<string>();
  /** Pre-formatted display value; null/empty renders the empty placeholder. */
  value = input<string | null | undefined>('');
  /** Stable id for the value element (QA selector). */
  valueId = input<string>('');
  /** Stable id for the whole row wrapper. */
  itemId = input<string>('');
  /** Render the value in monospace (codes, numbers). */
  mono = input<boolean>(false);
  /** Optional tooltip; defaults to the full value when set explicitly. */
  valueTitle = input<string | null>(null);
  emptyKey = input<string>('COMMON_EMPTY_VALUE');

  readonly displayValue = computed(() => {
    const raw = this.value();
    if (raw === null || raw === undefined || String(raw).trim() === '') {
      return this.i18n.t(this.emptyKey());
    }
    return String(raw);
  });

  readonly resolvedTitle = computed(() => {
    const explicit = this.valueTitle();
    if (explicit) {
      return explicit;
    }
    const raw = this.value();
    return raw === null || raw === undefined || String(raw).trim() === '' ? null : String(raw);
  });
}
