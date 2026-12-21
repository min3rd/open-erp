import {
  ChangeDetectionStrategy,
  Component,
  DestroyRef,
  computed,
  effect,
  inject,
  input,
  output,
  signal,
} from '@angular/core';
import { CommonModule } from '@angular/common';
import { ActivatedRoute, NavigationEnd, Router } from '@angular/router';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { filter } from 'rxjs';
import {
  IconComponent,
  SharpButtonComponent,
  TranslatePipe,
  focusFirstElement,
  trapTabKey
} from '@shared';
import { InventoryPermissionService } from '../core/inventory-permission.service';
import { focusInventoryElement } from '../core/inventory-confirm-escape';

interface NavItemDef {
  screenKey: string;
  labelKey: string;
  permission: string;
  icon: string;
}

interface NavGroupDef {
  key: string;
  labelKey: string;
  icon: string;
  items: NavItemDef[];
}

const NAV_GROUPS: ReadonlyArray<NavGroupDef> = [
  {
    key: 'overview',
    labelKey: 'inventory.nav.group.overview',
    icon: 'home',
    items: [
      { screenKey: 'home', labelKey: 'inventory.nav.item.home', permission: 'inventory:stock:read', icon: 'home' },
    ],
  },
  {
    key: 'catalog',
    labelKey: 'inventory.nav.group.catalog',
    icon: 'grid',
    items: [
      { screenKey: 'warehouses', labelKey: 'inventory.nav.item.warehouses', permission: 'inventory:warehouse:read', icon: 'grid' },
      { screenKey: 'skus', labelKey: 'inventory.nav.item.skus', permission: 'inventory:sku:read', icon: 'tag' },
      { screenKey: 'lots', labelKey: 'inventory.nav.item.lots', permission: 'inventory:sku:read', icon: 'layers' },
    ],
  },
  {
    key: 'documents',
    labelKey: 'inventory.nav.group.documents',
    icon: 'file-text',
    items: [
      { screenKey: 'receipts', labelKey: 'inventory.nav.item.receipts', permission: 'inventory:voucher:read', icon: 'download' },
      { screenKey: 'issues', labelKey: 'inventory.nav.item.issues', permission: 'inventory:voucher:read', icon: 'upload' },
      { screenKey: 'transfers', labelKey: 'inventory.nav.item.transfers', permission: 'inventory:voucher:read', icon: 'send' },
      { screenKey: 'stocktakes', labelKey: 'inventory.nav.item.stocktakes', permission: 'inventory:voucher:read', icon: 'check-square' },
    ],
  },
  {
    key: 'stock-reports',
    labelKey: 'inventory.nav.group.stock_reports',
    icon: 'database',
    items: [
      { screenKey: 'stock', labelKey: 'inventory.nav.item.stock', permission: 'inventory:stock:read', icon: 'database' },
      { screenKey: 'stock-card', labelKey: 'inventory.nav.item.stock-card', permission: 'inventory:stock:read', icon: 'table' },
      { screenKey: 'reports', labelKey: 'inventory.nav.item.reports', permission: 'inventory:stock:read', icon: 'file-text' },
    ],
  },
  {
    key: 'control',
    labelKey: 'inventory.nav.group.control',
    icon: 'shield',
    items: [
      { screenKey: 'policy', labelKey: 'inventory.nav.item.policy', permission: 'inventory:config:manage', icon: 'settings' },
      { screenKey: 'period-locks', labelKey: 'inventory.nav.item.period-locks', permission: 'inventory:period:manage', icon: 'lock' },
      { screenKey: 'audit', labelKey: 'inventory.nav.item.audit', permission: 'inventory:audit:read', icon: 'shield' },
    ],
  },
];

/**
 * DES-UI-S13-003 §2.1 — two-level task navigation.
 * Desktop: 5 group buttons (`inventory-nav-group-btn-<group>`) switch the
 * single active item row (`inventory-navbar-items`); the active group is
 * derived from the route (no detached open-group signal). Mobile: route-driven
 * (`?nav=1`) left panel with accordion groups, focus trap and stable IDs.
 */
@Component({
  selector: 'app-inventory-nav',
  standalone: true,
  imports: [CommonModule, SharpButtonComponent, IconComponent, TranslatePipe],
  changeDetection: ChangeDetectionStrategy.OnPush,
  templateUrl: './inventory-nav.component.html',
})
export class InventoryNavComponent {
  private router = inject(Router);
  private route = inject(ActivatedRoute);
  private perms = inject(InventoryPermissionService);
  private destroyRef = inject(DestroyRef);

  readonly activeScreen = input('');
  readonly navigate = output<string>();

  readonly isMobile = signal(false);
  readonly navOpen = signal(false);
  readonly collapsed = signal<Record<string, boolean>>({});

  readonly groups = computed<NavGroupDef[]>(() =>
    NAV_GROUPS.map((group) => ({
      ...group,
      items: group.items.filter((item) => this.perms.has(item.permission)),
    })).filter((group) => group.items.length > 0),
  );

  readonly activeGroup = computed<NavGroupDef | null>(() => {
    const groups = this.groups();
    if (!groups.length) {
      return null;
    }
    const screen = this.activeScreen();
    return groups.find((group) => group.items.some((item) => item.screenKey === screen)) ?? groups[0];
  });

  readonly activeGroupKey = computed(() => this.activeGroup()?.key ?? '');
  readonly activeGroupItems = computed<NavItemDef[]>(() => this.activeGroup()?.items ?? []);

  constructor() {
    if (typeof window !== 'undefined' && typeof window.matchMedia === 'function') {
      const media = window.matchMedia('(max-width: 767px)');
      this.isMobile.set(media.matches);
      const onChange = (event: MediaQueryListEvent): void => this.isMobile.set(event.matches);
      if (typeof media.addEventListener === 'function') {
        media.addEventListener('change', onChange);
        this.destroyRef.onDestroy(() => media.removeEventListener('change', onChange));
      }
    }

    this.syncNavFromUrl(this.router.url);
    this.router.events
      .pipe(
        filter((event): event is NavigationEnd => event instanceof NavigationEnd),
        takeUntilDestroyed(this.destroyRef),
      )
      .subscribe((event) => this.syncNavFromUrl(event.urlAfterRedirects));

    effect(() => {
      if (this.navOpen() && this.isMobile() && typeof document !== 'undefined') {
        setTimeout(() => {
          const panel = document.getElementById('inventory-navbar-mobile-panel');
          focusFirstElement(panel);
        }, 0);
      }
    });

    if (typeof document !== 'undefined') {
      const onKeydown = (event: KeyboardEvent): void => {
        if (!this.navOpen()) {
          return;
        }
        if (event.key === 'Escape') {
          this.closeMobileNav();
          return;
        }
        if (event.key === 'Tab') {
          const panel = document.getElementById('inventory-navbar-mobile-panel');
          if (panel) {
            trapTabKey(event, panel);
          }
        }
      };
      document.addEventListener('keydown', onKeydown);
      this.destroyRef.onDestroy(() => document.removeEventListener('keydown', onKeydown));
    }
  }

  private syncNavFromUrl(url: string): void {
    const queryIndex = url.indexOf('?');
    const params = new URLSearchParams(queryIndex >= 0 ? url.slice(queryIndex + 1) : '');
    this.navOpen.set(params.get('nav') === '1');
  }

  isCollapsed(groupKey: string): boolean {
    return this.collapsed()[groupKey] === true;
  }

  toggleGroup(groupKey: string): void {
    this.collapsed.set({ ...this.collapsed(), [groupKey]: !this.isCollapsed(groupKey) });
  }

  /** Desktop: clicking a group routes to its first permitted item (route-driven). */
  selectGroup(group: NavGroupDef): void {
    if (this.activeGroupKey() === group.key) {
      return;
    }
    const first = group.items[0];
    if (first) {
      this.select(first.screenKey);
    }
  }

  select(screenKey: string): void {
    if (this.navOpen()) {
      this.closeMobileNav();
    }
    this.navigate.emit(screenKey);
  }

  openMobileNav(): void {
    void this.router.navigate([], {
      relativeTo: this.route,
      queryParams: { nav: '1', settingsNav: null },
      queryParamsHandling: 'merge',
    });
  }

  closeMobileNav(restoreFocus = false): void {
    void this.router.navigate([], {
      relativeTo: this.route,
      queryParams: { nav: null },
      queryParamsHandling: 'merge',
      replaceUrl: true,
    });
    if (restoreFocus) {
      focusInventoryElement('inventory-navbar-btn-mobile-menu');
    }
  }

  groupAriaLabel(group: NavGroupDef): string {
    return group.labelKey;
  }
}
