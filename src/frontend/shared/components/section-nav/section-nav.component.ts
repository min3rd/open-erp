import { Component, ElementRef, HostListener, computed, inject, input, output, signal } from '@angular/core';
import { NavigationEnd, Router, RouterLink, RouterLinkActive } from '@angular/router';
import { toSignal } from '@angular/core/rxjs-interop';
import { filter, map } from 'rxjs';
import { IconName, IconNameValue, SizeVariant } from '../../enums';
import { TranslatePipe } from '../../i18n/translate.pipe';
import { IconComponent } from '../icon/icon.component';

export interface SectionNavItem {
  /** Router path; omitted for a group header (only meaningful with children). */
  path?: string;
  labelKey: string;
  /** Feather icon id; shown by every variant that has room for it. */
  icon?: IconNameValue;
  /** Stable element id for the link; the label span derives `<itemId>-label`. */
  itemId?: string;
  /** Second level — an expandable group in the rail, a dropdown in `bar`. */
  children?: ReadonlyArray<SectionNavItem>;
}

/**
 * Menu placement only: a vertical rail (`rail`) or a horizontal bar (`bar`).
 * How the rail is *displayed* (expanded vs icon-only) is not a layout — it is the
 * collapse action inside the menu itself.
 */
export type SectionNavVariant = 'rail' | 'bar';

/**
 * Section navigation shared by the tenant settings area and the platform portal.
 * Groups (items with `children`) are expanded by default and can be collapsed
 * one by one; the group holding the current page is always shown expanded.
 */
@Component({
  selector: 'app-section-nav',
  standalone: true,
  imports: [RouterLink, RouterLinkActive, TranslatePipe, IconComponent],
  templateUrl: './section-nav.component.html'
})
export class SectionNavComponent {
  /** Stable id forwarded to the active `<nav>` root. */
  hostId = input<string>('');
  private host = inject(ElementRef<HTMLElement>);
  private router = inject(Router);

  /** Current URL, so the group holding the active page can stay expanded. */
  private currentUrl = toSignal(
    this.router.events.pipe(
      filter((event): event is NavigationEnd => event instanceof NavigationEnd),
      map((event) => event.urlAfterRedirects)
    ),
    { initialValue: this.router.url }
  );

  items = input<ReadonlyArray<SectionNavItem>>([]);
  titleKey = input<string>('');
  variant = input<SectionNavVariant>('rail');
  /** Icon-only rail (controlled by the collapse action in the menu header). */
  collapsed = input<boolean>(false);
  /**
   * Which way the rail's flyouts/tooltips open: `start` when the rail sits at
   * the inline start (left rail), `end` for a right-hand rail.
   */
  flyoutAlign = input<'start' | 'end'>('start');
  /**
   * Prefix used when the same menu is rendered a second time (e.g. the mobile
   * off-canvas panel) so every rendered element keeps a unique stable id.
   */
  idPrefix = input<string>('');
  /** Hide the menu header (title + collapse action) — mobile off-canvas panel. */
  hideHeader = input<boolean>(false);

  /** Emitted by the collapse action in the menu header. */
  toggleCollapse = output<void>();

  /** Group whose flyout is pinned open on the icon rail (click, not hover). */
  private readonly openFlyoutKey = signal<string | null>(null);

  readonly chevronsLeft = IconName.CHEVRONS_LEFT;
  readonly chevronsRight = IconName.CHEVRONS_RIGHT;

  /** Icon size: the collapsed rail shows a single, slightly larger icon. */
  readonly iconSize = computed(() => this.collapsed() ? SizeVariant.MD : SizeVariant.SM);

  /**
   * Stable DOM id for an item/summary. Desktop renders the canonical itemId;
   * a second rendering (mobile panel) swaps `-nav-` for `-nav-mobile-` (or
   * prepends the prefix for ids without that marker) so ids never collide.
   */
  itemDomId(item: SectionNavItem): string | null {
    const base = item.itemId || '';
    if (!base) {
      return null;
    }
    const prefix = this.idPrefix();
    if (!prefix) {
      return base;
    }
    const marker = '-nav-';
    const index = base.indexOf(marker);
    if (index > 0) {
      return `${base.slice(0, index)}-nav-mobile-${base.slice(index + marker.length)}`;
    }
    return `${prefix}${base}`;
  }

  labelDomId(item: SectionNavItem): string | null {
    const id = this.itemDomId(item);
    return id ? `${id}-label` : null;
  }

  /** True when one of the group's children is the page currently open. */
  groupActive(item: SectionNavItem): boolean {
    const url = this.currentUrl();
    return !!item.children?.some((child) => !!child.path && url.startsWith(child.path));
  }

  /** Keeps at most one dropdown open at a time (bar variant). */
  onBarToggle(target: EventTarget | null): void {
    const details = target as HTMLDetailsElement | null;
    if (details?.open) {
      this.closeOpenMenus(details);
    }
  }

  /** Icon rail: click pins a group's flyout open (hover works without JS). */
  isFlyoutOpen(item: SectionNavItem): boolean {
    return this.openFlyoutKey() === item.labelKey;
  }

  toggleFlyout(item: SectionNavItem): void {
    this.openFlyoutKey.set(this.isFlyoutOpen(item) ? null : item.labelKey);
  }

  /** Closes every open dropdown/flyout; `except` keeps the one being opened. */
  closeOpenMenus(except?: Element | null): void {
    this.openFlyoutKey.set(null);
    this.host.nativeElement
      .querySelectorAll('details[open]')
      .forEach((details: Element) => {
        if (details !== except) {
          details.removeAttribute('open');
        }
      });
  }

  @HostListener('document:click', ['$event'])
  onDocumentClick(event: MouseEvent): void {
    // Dropdowns/flyouts close on an outside click; the expanded rail is an
    // accordion and keeps its groups open.
    if (this.variant() !== 'bar' && !this.collapsed()) {
      return;
    }
    const target = event.target as Node | null;
    if (!target || !this.host.nativeElement.contains(target)) {
      this.closeOpenMenus();
    }
  }

  @HostListener('document:keydown.escape')
  onEscape(): void {
    if (this.variant() === 'bar' || this.collapsed()) {
      this.closeOpenMenus();
    }
  }
}
