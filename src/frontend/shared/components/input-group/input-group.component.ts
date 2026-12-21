import { ChangeDetectionStrategy, Component, computed, input } from '@angular/core';

/**
 * Input + inline action button row (DES-UI-S13-004 §2.8).
 * Default slot holds controls; `[input-group-action]` holds the button(s).
 * `labelRowOffset` shifts actions by 20px (16px label row + 4px gap) so the
 * button aligns with the sibling control row on desktop.
 */
@Component({
  selector: 'app-input-group',
  standalone: true,
  templateUrl: './input-group.component.html',
  changeDetection: ChangeDetectionStrategy.OnPush,
  host: { class: 'block min-w-0' }
})
export class InputGroupComponent {
  hostId = input<string>('');
  labelRowOffset = input<boolean>(true);

  readonly actionsClasses = computed(() => {
    const base =
      'flex min-w-0 shrink-0 flex-col items-stretch gap-1.5 max-sm:w-full sm:flex-row sm:items-center max-sm:[&_button]:w-full [&_button]:min-h-10 sm:[&_button]:min-h-0 sm:[&_button]:h-8';
    return this.labelRowOffset() ? `${base} sm:pt-5` : base;
  });
}
