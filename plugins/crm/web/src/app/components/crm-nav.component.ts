import {
  ChangeDetectionStrategy,
  Component,
  DestroyRef,
  computed,
  inject,
  input,
  output,
  signal,
} from '@angular/core';
import { CommonModule } from '@angular/common';
import { ActivatedRoute, NavigationEnd, Router } from '@angular/router';
import { filter } from 'rxjs';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import {
  IconComponent,
  SharpButtonComponent,
  TranslatePipe,
  focusFirstElement,
  trapTabKey,
} from '@shared';
import { CrmPermissionService } from '../core/crm-permission.service';

interface NavItemDef {
  screenKey: string;
  labelKey: string;
  permissions: string[];
  icon: string;
  /** Desktop-only entries (e.g. tenant settings). */
  desktopOnly?: boolean;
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
    labelKey: 'crm.nav.group.overview',
    icon: 'home',
    items: [
      { screenKey: 'home', labelKey: 'crm.nav.item.home', permissions: ['crm:workspace:read'], icon: 'home' },
    ],
  },
  {
    key: 'sales',
    labelKey: 'crm.nav.group.sales',
    icon: 'list',
    items: [
      { screenKey: 'leads', labelKey: 'crm.nav.item.leads', permissions: ['crm:lead:read'], icon: 'tag' },
      { screenKey: 'customers', labelKey: 'crm.nav.item.customers', permissions: ['crm:account:read'], icon: 'user' },
      { screenKey: 'opportunities', labelKey: 'crm.nav.item.opportunities', permissions: ['crm:opportunity:read'], icon: 'layers' },
      { screenKey: 'quotations', labelKey: 'crm.nav.item.quotations', permissions: ['crm:quotation:read'], icon: 'file-text' },
    ],
  },
  {
    key: 'commerce',
    labelKey: 'crm.nav.group.commerce',
    icon: 'dollar-sign',
    items: [
      { screenKey: 'price-lists', labelKey: 'crm.nav.item.price_lists', permissions: ['crm:price-list:read'], icon: 'tag' },
      { screenKey: 'orders', labelKey: 'crm.nav.item.orders', permissions: ['crm:sales-order:read'], icon: 'package' },
      { screenKey: 'contracts', labelKey: 'crm.nav.item.contracts', permissions: ['crm:contract:read'], icon: 'file-text' },
      { screenKey: 'receivables', labelKey: 'crm.nav.item.receivables', permissions: ['crm:receivable:read', 'crm:payment:read'], icon: 'dollar-sign' },
      { screenKey: 'returns', labelKey: 'crm.nav.item.returns', permissions: ['crm:rma:read'], icon: 'rotate-ccw' },
    ],
  },
  {
    key: 'service',
    labelKey: 'crm.nav.group.service',
    icon: 'help-circle',
    items: [
      { screenKey: 'tickets', labelKey: 'crm.nav.item.tickets', permissions: ['crm:ticket:read'], icon: 'help-circle' },
      { screenKey: 'reports', labelKey: 'crm.nav.item.reports', permissions: ['crm:report:read'], icon: 'table' },
    ],
  },
  {
    key: 'work',
    labelKey: 'crm.nav.group.work',
    icon: 'check-square',
    items: [
      { screenKey: 'activities', labelKey: 'crm.nav.item.activities', permissions: ['crm:activity:read', 'crm:task:read'], icon: 'check-square' },
    ],
  },
  {
    key: 'admin',
    labelKey: 'crm.nav.group.admin',
    icon: 'settings',
    items: [
      { screenKey: 'settings', labelKey: 'crm.nav.item.settings', permissions: ['crm:settings:read'], icon: 'settings', desktopOnly: true },
    ],
  },
];

/**
 * CRM two-level task navigation. Desktop: group buttons switch the active item
 * row; mobile: route-driven (`?nav=1`) off-canvas panel with accordion groups,
 * focus trap and >=40px touch targets.
 */
@Component({
  selector: 'app-crm-nav',
  standalone: true,
  imports: [CommonModule, SharpButtonComponent, IconComponent, TranslatePipe],
  changeDetection: ChangeDetectionStrategy.OnPush,
  templateUrl: './crm-nav.component.html',
})
export class CrmNavComponent {
  private router = inject(Router);
  private route = inject(ActivatedRoute);
  private perms = inject(CrmPermissionService);
  private destroyRef = inject(DestroyRef);

  readonly activeScreen = input('');
  readonly navigate = output<string>();

  readonly isMobile = signal(false);
  readonly navOpen = signal(false);
  readonly collapsed = signal<Record<string, boolean>>({});

  readonly groups = computed<NavGroupDef[]>(() =>
    NAV_GROUPS.map((group) => ({
      ...group,
      items: group.items.filter(
        (item) => !(item.desktopOnly && this.isMobile()) && this.perms.hasAny(item.permissions),
      ),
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

    if (typeof document !== 'undefined') {
      const onKeydown = (event: KeyboardEvent): void => {
        if (!this.navOpen()) {
          return;
        }
        if (event.key === 'Escape') {
          this.closeMobileNav(true);
          return;
        }
        if (event.key === 'Tab') {
          const panel = document.getElementById('crm-navbar-mobile-panel');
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
    const open = params.get('nav') === '1';
    this.navOpen.set(open);
    if (open && this.isMobile() && typeof document !== 'undefined') {
      setTimeout(() => focusFirstElement(document.getElementById('crm-navbar-mobile-panel')), 0);
    }
  }

  isCollapsed(groupKey: string): boolean {
    return this.collapsed()[groupKey] === true;
  }

  toggleGroup(groupKey: string): void {
    this.collapsed.set({ ...this.collapsed(), [groupKey]: !this.isCollapsed(groupKey) });
  }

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
      queryParams: { nav: '1' },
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
    if (restoreFocus && typeof document !== 'undefined') {
      setTimeout(() => document.getElementById('crm-navbar-btn-mobile-menu')?.focus(), 0);
    }
  }
}
