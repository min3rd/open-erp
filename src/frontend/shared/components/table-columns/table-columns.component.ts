import { Component, HostListener, computed, input, output, signal } from '@angular/core';
import { CommonModule } from '@angular/common';
import { TranslatePipe } from '../../i18n/translate.pipe';
import { IconComponent } from '../icon/icon.component';

export interface TableColumnOption {
  key: string;
  labelKey: string;
}

/**
 * Compact column chooser: toggle visibility and move columns left/right.
 * Callers own the persisted order/hidden arrays.
 */
@Component({
  selector: 'app-table-columns',
  standalone: true,
  imports: [CommonModule, TranslatePipe, IconComponent],
  templateUrl: './table-columns.component.html',
})
export class TableColumnsComponent {
  columns = input<TableColumnOption[]>([]);
  order = input<string[]>([]);
  hidden = input<string[]>([]);
  /** Stable ids for the trigger, the panel and each column row. */
  buttonId = input<string>('');
  panelId = input<string>('');
  itemIdPrefix = input<string>('');
  /** Preferred explicit per-column id prefixes: `<prefix>-<column>`. */
  toggleIdPrefix = input<string>('');
  moveUpIdPrefix = input<string>('');
  moveDownIdPrefix = input<string>('');
  /** Pinned columns that can never be hidden or reordered. */
  lockedColumns = input<string[]>([]);
  /** Translatable labels for the trigger, panel and row controls. */
  buttonLabelKey = input<string>('COMMON_COLUMNS');
  /** Popover edge alignment (use `start` inside narrow drawers). */
  panelAlign = input<'end' | 'start'>('end');
  panelTitleKey = input<string>('');
  orderLabelKey = input<string>('');
  moveUpLabelKey = input<string>('COMMON_UP');
  moveDownLabelKey = input<string>('COMMON_DOWN');
  orderChange = output<string[]>();
  hiddenChange = output<string[]>();

  readonly open = signal(false);

  /** Additive accessibility: close the popover with Escape (consumer-compatible). */
  @HostListener('document:keydown.escape')
  onEscape(): void {
    if (this.open()) {
      this.open.set(false);
    }
  }

  readonly ordered = computed(() => {
    const keys = this.order().length ? [...this.order()] : this.columns().map((c) => c.key);
    for (const column of this.columns()) {
      if (!keys.includes(column.key)) {
        keys.push(column.key);
      }
    }
    const resolved = keys
      .map((key) => this.columns().find((c) => c.key === key))
      .filter((column): column is TableColumnOption => Boolean(column));
    if (!this.lockedColumns().length) {
      return resolved;
    }
    const locked = new Set(this.lockedColumns());
    return [
      ...resolved.filter((column) => !locked.has(column.key)),
      ...resolved.filter((column) => locked.has(column.key))
    ];
  });

  isHidden(key: string): boolean {
    return this.hidden().includes(key);
  }

  isLocked(key: string): boolean {
    return this.lockedColumns().includes(key);
  }

  toggle(key: string): void {
    if (this.isLocked(key)) {
      return;
    }
    const next = this.hidden().includes(key)
      ? this.hidden().filter((item) => item !== key)
      : [...this.hidden(), key];
    this.hiddenChange.emit(next);
  }

  move(key: string, delta: number): void {
    if (this.isLocked(key)) {
      return;
    }
    const keys = this.ordered().map((c) => c.key);
    const index = keys.indexOf(key);
    const target = index + delta;
    if (index < 0 || target < 0 || target >= keys.length) {
      return;
    }
    if (this.isLocked(keys[target])) {
      return;
    }
    const next = [...keys];
    [next[index], next[target]] = [next[target], next[index]];
    this.orderChange.emit(next);
  }

  moveDisabled(key: string, delta: number): boolean {
    if (this.isLocked(key)) {
      return true;
    }
    const keys = this.ordered().map((c) => c.key);
    const index = keys.indexOf(key);
    const target = index + delta;
    if (index < 0 || target < 0 || target >= keys.length) {
      return true;
    }
    return this.isLocked(keys[target]);
  }

  toggleId(key: string): string | null {
    return this.toggleIdPrefix() ? `${this.toggleIdPrefix()}-${key}` : this.itemId(key, 'toggle');
  }

  moveUpId(key: string): string | null {
    return this.moveUpIdPrefix() ? `${this.moveUpIdPrefix()}-${key}` : this.itemId(key, 'up');
  }

  moveDownId(key: string): string | null {
    return this.moveDownIdPrefix() ? `${this.moveDownIdPrefix()}-${key}` : this.itemId(key, 'down');
  }

  itemId(key: string, role: string): string | null {
    return this.itemIdPrefix() ? `${this.itemIdPrefix()}-${key}-${role}` : null;
  }
}
