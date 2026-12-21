import { ChangeDetectionStrategy, Component, computed, inject, input } from '@angular/core';
import { I18nService } from '../../i18n/i18n.service';
import { InfoTooltipComponent } from '../info-tooltip/info-tooltip.component';

/**
 * Shared screen header (DES-UI-S13-004 §2.1, ui_ux_standards §9).
 * One <h1> per screen; at most one subtitle OR one business info tooltip.
 */
@Component({
  selector: 'app-page-header',
  standalone: true,
  imports: [InfoTooltipComponent],
  templateUrl: './page-header.component.html',
  changeDetection: ChangeDetectionStrategy.OnPush,
  host: { class: 'block shrink-0' }
})
export class PageHeaderComponent {
  private i18n = inject(I18nService);

  hostId = input<string>('');
  titleId = input.required<string>();
  titleKey = input<string>('');
  titleText = input<string>('');
  titleParams = input<Record<string, string | number>>({});
  subtitleId = input<string>('');
  subtitleKey = input<string>('');
  subtitleText = input<string>('');
  subtitleParams = input<Record<string, string | number>>({});
  infoTooltipId = input<string>('');
  infoTooltipKey = input<string>('');
  infoTooltipParams = input<Record<string, string | number>>({});

  readonly resolvedTitle = computed(() => {
    const key = this.titleKey();
    return key ? this.i18n.t(key, this.titleParams()) : this.titleText();
  });

  readonly resolvedSubtitle = computed(() => {
    const key = this.subtitleKey();
    return key ? this.i18n.t(key, this.subtitleParams()) : this.subtitleText();
  });

  readonly showSubtitle = computed(() => this.resolvedSubtitle().trim().length > 0);

  /** One subtitle OR one info tooltip next to the title, never both. */
  readonly showInfo = computed(() => !this.showSubtitle() && this.infoTooltipKey().trim().length > 0);

  readonly titleDescribedBy = computed(() =>
    this.showSubtitle() && this.subtitleId() ? this.subtitleId() : null
  );
}
