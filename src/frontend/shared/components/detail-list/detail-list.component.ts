import { Component, computed, input } from '@angular/core';
import { CommonModule } from '@angular/common';

/**
 * Shared detail-list container (BUG-761 / ADR-S13-010 D4).
 * Hosts `app-detail-item` rows with the canonical label/value spacing.
 */
@Component({
  selector: 'app-detail-list',
  standalone: true,
  imports: [CommonModule],
  templateUrl: './detail-list.component.html',
  host: { class: 'block min-w-0' },
})
export class DetailListComponent {
  /** Stable id forwarded to the single `<dl>` root. */
  listId = input<string>('');
  /** 2 columns on desktop by default; 1 column keeps every item full width. */
  columns = input<1 | 2>(2);

  readonly rootClass = computed(() =>
    `grid grid-cols-1 gap-x-4 gap-y-1.5 text-xs ${this.columns() === 2 ? 'sm:grid-cols-2' : ''}`.trim(),
  );
}
