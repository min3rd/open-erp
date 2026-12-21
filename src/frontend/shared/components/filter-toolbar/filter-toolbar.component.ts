import { ChangeDetectionStrategy, Component, computed, input } from '@angular/core';
import { TranslatePipe } from '../../i18n/translate.pipe';

export type FilterToolbarColumns = 'auto' | 1 | 2 | 3 | 4 | '1' | '2' | '3' | '4';

/**
 * Shared filter/search toolbar (DES-UI-S13-004 §2.3).
 * Holds a responsive grid of `app-filter-field` controls and the actions slot;
 * action buttons align with the control row (20px label row + 4px gap = pt-5).
 */
@Component({
  selector: 'app-filter-toolbar',
  standalone: true,
  imports: [TranslatePipe],
  templateUrl: './filter-toolbar.component.html',
  changeDetection: ChangeDetectionStrategy.OnPush,
  host: { class: 'block shrink-0' }
})
export class FilterToolbarComponent {
  hostId = input.required<string>();
  ariaLabelKey = input<string>('COMMON_FILTERS');
  columns = input<FilterToolbarColumns>('auto');

  readonly gridClasses = computed(() => {
    const columns = String(this.columns());
    let cols: string;
    switch (columns) {
      case '1':
        cols = 'grid-cols-1';
        break;
      case '2':
        cols = 'grid-cols-1 sm:grid-cols-2';
        break;
      case '3':
        cols = 'grid-cols-1 sm:grid-cols-2 lg:grid-cols-3';
        break;
      case '4':
        cols = 'grid-cols-1 sm:grid-cols-2 lg:grid-cols-4';
        break;
      default:
        cols = 'grid-cols-1 sm:grid-cols-2 lg:grid-cols-3 xl:grid-cols-4';
        break;
    }
    return `grid min-w-0 flex-1 items-start gap-1.5 ${cols}`;
  });

  readonly actionsId = computed(() => `${this.hostId()}-actions`);
}
