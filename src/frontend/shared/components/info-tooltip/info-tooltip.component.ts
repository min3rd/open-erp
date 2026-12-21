import { ChangeDetectionStrategy, Component, computed, inject, input } from '@angular/core';
import { I18nService } from '../../i18n/i18n.service';
import { IconComponent } from '../icon/icon.component';

/**
 * Passive information icon with a business tooltip (DES-UI-S13-004 §2.2).
 * Never a control: no focus target, no popover, no 40px hit area required.
 */
@Component({
  selector: 'app-info-tooltip',
  standalone: true,
  imports: [IconComponent],
  templateUrl: './info-tooltip.component.html',
  changeDetection: ChangeDetectionStrategy.OnPush,
  host: { class: 'inline-flex shrink-0' }
})
export class InfoTooltipComponent {
  private i18n = inject(I18nService);

  /** Stable id forwarded to the host span. */
  infoId = input<string>('');
  tooltipKey = input.required<string>();
  tooltipParams = input<Record<string, string | number>>({});

  readonly tooltipText = computed(() => this.i18n.t(this.tooltipKey(), this.tooltipParams()));
}
