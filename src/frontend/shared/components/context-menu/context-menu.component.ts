import {
  Component,
  DestroyRef,
  ElementRef,
  HostListener,
  afterRenderEffect,
  inject,
  input,
  signal,
  viewChild
} from '@angular/core';
import { TranslatePipe } from '../../i18n/translate.pipe';
import { ContextMenuItem } from '../../models/context-menu.model';
import { IconComponent } from '../icon/icon.component';
import { ContextMenuService, ContextMenuState } from './context-menu.service';

const VIEWPORT_MARGIN = 8;

/**
 * Overlay host for the shared context menu. Mount once per app shell
 * (`<app-context-menu />`) so the panel renders in the fixed overlay layer and
 * is never clipped by a table's `overflow-x-auto`. Desktop-only by design.
 */
@Component({
  selector: 'app-context-menu',
  standalone: true,
  imports: [TranslatePipe, IconComponent],
  templateUrl: './context-menu.component.html',
  host: { class: 'contents' }
})
export class ContextMenuComponent {
  /** Stable id forwarded to the single menu panel. */
  panelId = input<string>('context-menu-panel');
  private service = inject(ContextMenuService);
  private panel = viewChild<ElementRef<HTMLElement>>('panel');

  readonly state = this.service.state;
  readonly activeIndex = signal(0);
  private lastMenu: ContextMenuState | null = null;

  constructor() {
    const close = () => {
      if (this.state()) {
        this.service.close();
      }
    };
    // Capture phase catches scrolls inside nested containers too. Scrolls inside
    // the menu panel itself (mobile bottom sheet) must not close the menu.
    const onScroll = (event: Event) => {
      if (!this.state()) {
        return;
      }
      const panel = this.panel()?.nativeElement;
      const target = event.target;
      if (panel && target instanceof Node && panel.contains(target)) {
        return;
      }
      this.service.close();
    };
    document.addEventListener('scroll', onScroll, true);
    window.addEventListener('resize', close);
    window.addEventListener('blur', close);
    inject(DestroyRef).onDestroy(() => {
      document.removeEventListener('scroll', onScroll, true);
      window.removeEventListener('resize', close);
      window.removeEventListener('blur', close);
    });

    afterRenderEffect(() => {
      const menu = this.state();
      if (!menu) {
        this.lastMenu = null;
        return;
      }
      const el = this.panel()?.nativeElement;
      if (!el) {
        return;
      }
      if (menu.sheet) {
        el.style.left = '';
        el.style.top = '';
      } else {
        const rect = el.getBoundingClientRect();
        let x = menu.x;
        let y = menu.y;
        if (x + rect.width > window.innerWidth - VIEWPORT_MARGIN) {
          x = Math.max(VIEWPORT_MARGIN, menu.x - rect.width);
        }
        if (y + rect.height > window.innerHeight - VIEWPORT_MARGIN) {
          y = Math.max(VIEWPORT_MARGIN, menu.y - rect.height);
        }
        // `position: fixed` resolves against the nearest transformed ancestor
        // (module screens keep an identity transform from the route enter
        // animation), so convert viewport coordinates to that containing block.
        const origin = this.fixedContainingBlockOrigin(el);
        el.style.left = `${x - origin.x}px`;
        el.style.top = `${y - origin.y}px`;
      }

      if (menu !== this.lastMenu) {
        this.lastMenu = menu;
        this.activeIndex.set(this.firstEnabledIndex(menu.items));
        this.focusActive();
      }
    });
  }

  @HostListener('document:click', ['$event'])
  onDocumentClick(event: MouseEvent): void {
    const el = this.panel()?.nativeElement;
    if (el && !el.contains(event.target as Node)) {
      this.service.close();
    }
  }

  @HostListener('document:keydown', ['$event'])
  onDocumentKeydown(event: KeyboardEvent): void {
    const menu = this.state();
    if (!menu) {
      return;
    }
    switch (event.key) {
      case 'Escape':
        event.preventDefault();
        this.service.close();
        break;
      case 'ArrowDown':
        event.preventDefault();
        this.move(1);
        break;
      case 'ArrowUp':
        event.preventDefault();
        this.move(-1);
        break;
      case 'Home':
        event.preventDefault();
        this.activeIndex.set(this.firstEnabledIndex(menu.items));
        this.focusActive();
        break;
      case 'End':
        event.preventDefault();
        this.activeIndex.set(this.lastEnabledIndex(menu.items));
        this.focusActive();
        break;
      case 'Tab':
        this.service.close();
        break;
      default:
        break;
    }
  }

  onItemClick(item: ContextMenuItem): void {
    if (item.disabled) {
      return;
    }
    // Close first so focus returns to the trigger before the drawer opens.
    this.service.close();
    item.action();
  }

  onItemHover(index: number): void {
    const item = this.state()?.items[index];
    if (item && !item.disabled) {
      this.activeIndex.set(index);
    }
  }

  /** Mobile renders a bottom sheet; desktop keeps the anchored popover. */
  panelClasses(sheet: boolean): string {
    const base = 'op-pop fixed z-[90] bg-surface-raised shadow-panel';
    return sheet
      ? `${base} inset-x-0 bottom-0 max-h-[70vh] w-full overflow-y-auto rounded-t-container border-t border-default pt-1 pb-[calc(0.25rem+env(safe-area-inset-bottom))]`
      : `${base} min-w-[160px] max-w-[280px] rounded-container border border-default py-1`;
  }

  itemClasses(item: ContextMenuItem): string {
    const base = 'flex min-h-10 sm:min-h-0 w-full items-start gap-2 rounded-control px-2 py-1 text-start text-xs transition-colors';
    if (item.disabled) {
      return `${base} cursor-not-allowed text-muted opacity-60`;
    }
    if (item.danger) {
      return `${base} text-danger hover:bg-danger/10`;
    }
    return `${base} text-ink hover:bg-surface-muted`;
  }

  private move(step: number): void {
    const items = this.state()?.items ?? [];
    if (!items.length) {
      return;
    }
    let index = this.activeIndex();
    for (let i = 0; i < items.length; i++) {
      index = (index + step + items.length) % items.length;
      if (!items[index].disabled) {
        this.activeIndex.set(index);
        this.focusActive();
        return;
      }
    }
  }

  private firstEnabledIndex(items: ContextMenuItem[]): number {
    const index = items.findIndex((item) => !item.disabled);
    return index < 0 ? 0 : index;
  }

  private lastEnabledIndex(items: ContextMenuItem[]): number {
    for (let i = items.length - 1; i >= 0; i--) {
      if (!items[i].disabled) {
        return i;
      }
    }
    return 0;
  }

  private focusActive(): void {
    queueMicrotask(() => {
      const buttons = this.panel()?.nativeElement.querySelectorAll<HTMLButtonElement>('[role="menuitem"]');
      buttons?.[this.activeIndex()]?.focus({ preventScroll: true });
    });
  }

  /**
   * Origin of the containing block used by `position: fixed` for `el`. CSS
   * makes the nearest transformed/filtered/contained ancestor the containing
   * block, so anchored coordinates must be relative to it, not the viewport.
   */
  private fixedContainingBlockOrigin(el: HTMLElement): { x: number; y: number } {
    let ancestor = el.parentElement;
    while (ancestor && ancestor !== document.documentElement) {
      const style = getComputedStyle(ancestor);
      const isContainingBlock =
        (style.transform && style.transform !== 'none') ||
        (style.perspective && style.perspective !== 'none') ||
        (style.filter && style.filter !== 'none') ||
        (style.getPropertyValue('backdrop-filter') || 'none') !== 'none' ||
        /(paint|layout|strict|content)/.test(style.contain || '') ||
        /(transform|perspective|filter)/.test(style.willChange || '');
      if (isContainingBlock) {
        const rect = ancestor.getBoundingClientRect();
        return { x: rect.left + ancestor.clientLeft, y: rect.top + ancestor.clientTop };
      }
      ancestor = ancestor.parentElement;
    }
    return { x: 0, y: 0 };
  }
}
