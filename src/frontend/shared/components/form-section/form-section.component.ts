import { ChangeDetectionStrategy, Component, input } from '@angular/core';
import { TranslatePipe } from '../../i18n/translate.pipe';
import { InfoTooltipComponent } from '../info-tooltip/info-tooltip.component';

/**
 * Standard form section group (DES-UI-S13-004 §2.7).
 * Always renders its heading as <h3>; never used as the screen title.
 */
@Component({
  selector: 'app-form-section',
  standalone: true,
  imports: [TranslatePipe, InfoTooltipComponent],
  templateUrl: './form-section.component.html',
  changeDetection: ChangeDetectionStrategy.OnPush,
  host: { class: 'block min-w-0' }
})
export class FormSectionComponent {
  sectionId = input<string>('');
  titleKey = input<string>('');
  titleId = input<string>('');
  infoTooltipKey = input<string>('');
  infoTooltipId = input<string>('');
}
