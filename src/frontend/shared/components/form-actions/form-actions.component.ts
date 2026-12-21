import { ChangeDetectionStrategy, Component, computed, input } from '@angular/core';

export type FormActionsAlign = 'end' | 'start' | 'between';

/**
 * Standard footer action row (DES-UI-S13-004 §2.9).
 * Deliberately carries no bg/border/padding so it stays transparent inside
 * `[drawer-footer]` (Drawer Footer Invariant).
 */
@Component({
  selector: 'app-form-actions',
  standalone: true,
  templateUrl: './form-actions.component.html',
  changeDetection: ChangeDetectionStrategy.OnPush,
  host: { class: 'block min-w-0' }
})
export class FormActionsComponent {
  actionsId = input<string>('');
  align = input<FormActionsAlign>('end');

  readonly classes = computed(() => {
    const justify =
      this.align() === 'start'
        ? 'justify-start'
        : this.align() === 'between'
          ? 'justify-between'
          : 'justify-end';
    return `flex min-w-0 w-full flex-wrap items-center gap-1.5 [&_button]:min-h-10 sm:[&_button]:min-h-0 sm:[&_button]:h-8 ${justify}`;
  });
}
