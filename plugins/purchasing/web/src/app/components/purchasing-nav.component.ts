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
import {
  IconComponent,
  SharpButtonComponent,
  TranslatePipe,
  focusFirstElement,
  trapTabKey,
} from '@shared';

export interface PurNavItemDef {
  screenKey: string;
  labelKey: string;
  icon: string;
}

export interface PurNavGroupDef {
  key: string;
  labelKey: string;
  icon: string;
  items: PurNavItemDef[];
}

export const PURCHASING_NAV_GROUPS: ReadonlyArray<PurNavGroupDef> = [
  {
    key: 'overview',
    labelKey: 'PUR_NAV_GROUP_OVERVIEW',
    icon: 'home',
    items: [{ screenKey: 'home', labelKey: 'PUR_MENU_HOME', icon: 'home' }],
  },
  {
    key: 'suppliers',
    labelKey: 'PUR_NAV_GROUP_SUPPLIERS',
    icon: 'user',
    items: [
      { screenKey: 'suppliers', labelKey: 'PUR_MENU_SUPPLIERS', icon: 'user' },
      { screenKey: 'avl', labelKey: 'PUR_MENU_AVL', icon: 'check-circle' },
      { screenKey: 'budgets', labelKey: 'PUR_MENU_BUDGETS', icon: 'dollar-sign' },
    ],
  },
  {
    key: 'sourcing',
    labelKey: 'PUR_NAV_GROUP_SOURCING',
    icon: 'list',
    items: [
      { screenKey: 'requisitions', labelKey: 'PUR_MENU_PR', icon: 'file-plus' },
      { screenKey: 'rfqs', labelKey: 'PUR_MENU_RFQ', icon: 'mail' },
      { screenKey: 'blanket-orders', labelKey: 'PUR_MENU_BLANKET', icon: 'layers' },
      { screenKey: 'orders', labelKey: 'PUR_MENU_PO', icon: 'package' },
    ],
  },
  {
    key: 'execution',
    labelKey: 'PUR_NAV_GROUP_EXECUTION',
    icon: 'check-square',
    items: [
      { screenKey: 'ses', labelKey: 'PUR_MENU_SES', icon: 'check-square' },
      { screenKey: 'landed-costs', labelKey: 'PUR_MENU_LANDED_COST', icon: 'grid' },
      { screenKey: 'bills', labelKey: 'PUR_MENU_BILLS', icon: 'file-text' },
    ],
  },
  {
    key: 'finance',
    labelKey: 'PUR_NAV_GROUP_FINANCE',
    icon: 'dollar-sign',
    items: [
      { screenKey: 'ap', labelKey: 'PUR_MENU_AP', icon: 'dollar-sign' },
      { screenKey: 'returns', labelKey: 'PUR_MENU_RETURNS', icon: 'rotate-ccw' },
    ],
  },
  {
    key: 'admin',
    labelKey: 'PUR_NAV_GROUP_ADMIN',
    icon: 'settings',
    items: [
      { screenKey: 'reports', labelKey: 'PUR_MENU_REPORTS', icon: 'table' },
      { screenKey: 'settings', labelKey: 'PUR_MENU_SETTINGS', icon: 'settings' },
    ],
  },
];

@Component({
  selector: 'app-purchasing-nav',
  standalone: true,
  imports: [CommonModule, SharpButtonComponent, IconComponent, TranslatePipe],
  changeDetection: ChangeDetectionStrategy.OnPush,
  templateUrl: './purchasing-nav.component.html',
})
export class PurchasingNavComponent {
  private destroyRef = inject(DestroyRef);

  readonly activeScreen = input('home');
  readonly navigate = output<string>();

  readonly groups = PURCHASING_NAV_GROUPS;
  readonly isMobile = signal(false);
  readonly navOpen = signal(false);
  readonly collapsed = signal<Record<string, boolean>>({});

  readonly activeGroup = computed<PurNavGroupDef>(() => {
    const screen = this.activeScreen();
    return (
      this.groups.find((group) => group.items.some((item) => item.screenKey === screen)) ??
      this.groups[0]
    );
  });

  readonly activeGroupKey = computed(() => this.activeGroup().key);
  readonly activeGroupItems = computed<PurNavItemDef[]>(() => this.activeGroup().items);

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
          const panel = document.getElementById('purchasing-navbar-mobile-panel');
          if (panel) {
            trapTabKey(event, panel);
          }
        }
      };
      document.addEventListener('keydown', onKeydown);
      this.destroyRef.onDestroy(() => document.removeEventListener('keydown', onKeydown));
    }
  }

  isCollapsed(groupKey: string): boolean {
    return this.collapsed()[groupKey] === true;
  }

  toggleGroup(groupKey: string): void {
    this.collapsed.set({ ...this.collapsed(), [groupKey]: !this.isCollapsed(groupKey) });
  }

  selectGroup(group: PurNavGroupDef): void {
    if (this.activeGroupKey() === group.key) {
      return;
    }
    if (group.items.length) {
      this.select(group.items[0].screenKey);
    }
  }

  select(screenKey: string): void {
    if (this.navOpen()) {
      this.closeMobileNav(false);
    }
    this.navigate.emit(screenKey);
  }

  openMobileNav(): void {
    this.navOpen.set(true);
    if (typeof document !== 'undefined') {
      setTimeout(() => focusFirstElement(document.getElementById('purchasing-navbar-mobile-panel')), 0);
    }
  }

  closeMobileNav(restoreFocus = false): void {
    this.navOpen.set(false);
    if (restoreFocus && typeof document !== 'undefined') {
      setTimeout(() => document.getElementById('purchasing-navbar-btn-mobile-menu')?.focus(), 0);
    }
  }
}
