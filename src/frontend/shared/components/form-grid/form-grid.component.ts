import { ChangeDetectionStrategy, Component, computed, input } from '@angular/core';

export type FormGridColumns = 1 | 2 | 3 | 4 | '1' | '2' | '3' | '4';

/**
 * Standard form grid (DES-UI-S13-004 §2.5): 1/2/3 columns, gap-1.5 both axes,
 * items-start; consumers declare spans on direct children.
 */
@Component({
  selector: 'app-form-grid',
  standalone: true,
  templateUrl: './form-grid.component.html',
  changeDetection: ChangeDetectionStrategy.OnPush,
  host: { class: 'block min-w-0' }
})
export class FormGridComponent {
  gridId = input<string>('');
  columns = input<FormGridColumns>('2');

  readonly gridClasses = computed(() => {
    const columns = String(this.columns());
    const base = 'grid min-w-0 items-start gap-1.5';
    if (columns === '1') {
      return `${base} grid-cols-1`;
    }
    if (columns === '4') {
      return `${base} grid-cols-1 sm:grid-cols-2 lg:grid-cols-4`;
    }
    if (columns === '3') {
      return `${base} grid-cols-1 sm:grid-cols-2 lg:grid-cols-3`;
    }
    return `${base} grid-cols-1 sm:grid-cols-2`;
  });
}
