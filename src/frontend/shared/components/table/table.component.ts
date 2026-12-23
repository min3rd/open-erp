import { Component, TemplateRef, contentChild, inject, input, output } from '@angular/core';
import { CommonModule } from '@angular/common';
import { TranslatePipe } from '../../i18n/translate.pipe';
import { ContextMenuItem } from '../../models/context-menu.model';
import { TableColumn } from '../../models/ui.model';
import { ContextMenuService } from '../context-menu/context-menu.service';
import { IconComponent } from '../icon/icon.component';

/**
 * Shared data table (ADR-S13-010 D1 / BUG-762).
 * Root is a flex column: only the internal scroll region (tbody) scrolls,
 * thead stays sticky and the projected `[table-footer]` slot sits outside the
 * scroll region so pagination/totals never disappear.
 */
@Component({
  selector: 'app-table',
  standalone: true,
  imports: [CommonModule, TranslatePipe, IconComponent],
  host: { class: 'flex min-h-0 min-w-0 flex-1 flex-col' },
  templateUrl: './table.component.html'
})
export class TableComponent {
  private contextMenu = inject(ContextMenuService);

  /** Stable table id; header cells derive `<columnIdPrefix|tableId>-col-<key>`. */
  tableId = input<string>('');
  /**
   * Optional prefix for header-cell ids (`<prefix>-col-<key>`). Defaults to
   * `tableId`, so existing screens keep their ids unchanged.
   */
  columnIdPrefix = input<string>('');
  /** Optional explicit loading-row id; defaults to `<tableId>-loading`. */
  loadingId = input<string>('');
  /** Optional explicit empty-row id; defaults to `<tableId>-empty`. */
  emptyId = input<string>('');
  /** Stable id forwarded to the projected footer wrapper (never an input named `id`). */
  footerId = input<string>('');
  /** Extra class applied to the internal scroll region (e.g. `inventory-table-scroll`). */
  scrollClass = input<string>('');
  /** Stable id forwarded to the internal scroll region (never an input named `id`). */
  scrollId = input<string>('');
  columns = input<TableColumn[]>([]);
  rows = input<any[]>([]);
  loading = input<boolean>(false);
  emptyKey = input<string>('COMMON_NO_DATA');
  /** Opt-in: resolve context-menu items for a row, or leave null to disable. */
  contextMenuItems = input<((row: any, index: number) => ContextMenuItem[]) | null>(null);
  /** Stable id for the shared context-menu panel when opened from this table. */
  contextMenuPanelId = input<string>('');
  /** Translated aria-label key for the shared context-menu panel. */
  contextMenuAriaLabelKey = input<string>('COMMON_CONTEXT_MENU');
  sortField = input<string | null>(null);
  sortDirection = input<'asc' | 'desc'>('asc');
  sortChange = output<{ field: string; direction: 'asc' | 'desc' }>();

  rowTemplate = contentChild.required(TemplateRef);

  headerClasses(column: TableColumn): string {
    const base = 'px-2 py-1.5 text-[10px] font-semibold uppercase tracking-wider text-muted whitespace-nowrap border-b border-default';
    const align = column.align === 'right' ? 'text-end' : column.align === 'center' ? 'text-center' : 'text-start';
    const mono = column.mono ? ' font-mono' : '';
    return `${base} ${align}${mono}`;
  }

  /** Sort direction for the icon (no text arrows inside templates). */
  sortIndicator(column: TableColumn): 'asc' | 'desc' | '' {
    if (!column.sortable || this.sortField() !== column.key) {
      return '';
    }
    return this.sortDirection() === 'asc' ? 'asc' : 'desc';
  }

  columnId(key: string): string | null {
    const base = this.columnIdPrefix() || this.tableId();
    return base ? `${base}-col-${key}` : null;
  }

  sortColumn(column: TableColumn): void {
    if (!column.sortable) {
      return;
    }
    const direction = this.sortField() === column.key && this.sortDirection() === 'asc' ? 'desc' : 'asc';
    this.sortChange.emit({ field: column.key, direction });
  }

  onRowContextMenu(event: MouseEvent): void {
    const resolver = this.contextMenuItems();
    if (!resolver) {
      return;
    }
    const rowEl = (event.target as HTMLElement).closest('tr');
    if (!rowEl?.parentElement) {
      return;
    }
    const index = Array.from(rowEl.parentElement.children).indexOf(rowEl);
    const row = this.rows()[index];
    if (row === undefined) {
      return;
    }
    event.preventDefault();
    this.contextMenu.open({
      x: event.clientX,
      y: event.clientY,
      items: resolver(row, index),
      panelId: this.contextMenuPanelId() || null,
      ariaLabelKey: this.contextMenuAriaLabelKey() || 'COMMON_CONTEXT_MENU'
    });
  }
}
