import { Component, OnInit, computed, inject, signal } from '@angular/core';
import { Router, RouterOutlet } from '@angular/router';
import { AuthService } from '../../core/services/auth.service';
import { ModuleContextService } from '../../core/services/module-context.service';
import {
  DrawerComponent,
  IconComponent,
  IconName,
  IconNameValue,
  LayoutId,
  ModuleHostService,
  SectionNavComponent,
  SectionNavVariant,
  ThemeService,
  TopbarComponent,
  TranslatePipe
} from '@shared';

/** Vertical rail display state (the in-menu collapse action). */
const MENU_STORAGE_KEY = 'openerp_menu_collapsed';

/** A settings menu entry: a leaf (path) or a group with children. */
interface SettingsMenuNode {
  path?: string;
  labelKey: string;
  icon?: IconNameValue;
  permission?: string;
  /** Stable id declared by the owning module (DES-UI §15.3.4). */
  itemId?: string;
  children?: ReadonlyArray<SettingsMenuNode>;
}

/** Minimal shape from the module UI manifest used by the settings menu. */
interface ModuleMenuChild {
  route?: string;
  title_key?: string;
  icon?: IconNameValue;
  permission?: string;
  itemId?: string;
  order?: number;
}

interface ModuleMenuScreen {
  module_key: string;
  title_key: string;
  route?: string;
  order?: number;
  permission?: string;
  itemId?: string;
  /** Additive manifest field; currently ignored by the Core manifest DTO. */
  children?: ReadonlyArray<ModuleMenuChild>;
}

@Component({
  selector: 'app-settings-layout',
  standalone: true,
  imports: [
    RouterOutlet,
    TopbarComponent,
    SectionNavComponent,
    DrawerComponent,
    IconComponent,
    TranslatePipe
  ],
  templateUrl: './settings-layout.component.html'
})
export class SettingsLayoutComponent implements OnInit {
  auth = inject(AuthService);
  theme = inject(ThemeService);
  moduleContext = inject(ModuleContextService);
  private moduleHost = inject(ModuleHostService);
  private router = inject(Router);

  /** Drawer layout: whether the section menu drawer is open. */
  readonly menuOpen = signal(false);

  /** Resolved menu placement (per-user preference, else the theme default). */
  readonly navTop = computed(() => this.theme.navLayout() === LayoutId.TOP);
  readonly navRight = computed(() => this.theme.navLayout() === LayoutId.RIGHT);
  readonly navDrawer = computed(() => this.theme.navLayout() === LayoutId.DRAWER);
  /** Side rail (left/right edge) instead of the bar/drawer. */
  readonly navRail = computed(() => !this.navTop() && !this.navDrawer());

  /** Vertical rail display state, toggled by the action icon inside the menu. */
  readonly railCollapsed = signal(localStorage.getItem(MENU_STORAGE_KEY) === '1');

  /** Menu markup for the current placement: vertical rail or horizontal bar. */
  readonly navVariant = computed<SectionNavVariant>(() => this.navTop() ? 'bar' : 'rail');

  /** Rail width: full labels or the icon-only strip. */
  readonly railWidth = computed(() => this.railCollapsed() ? 'lg:w-12' : 'lg:w-64');

  ngOnInit(): void {
    void this.moduleHost.loadManifest(true);
  }

  /**
   * Menu tree: the top layout renders level 1 as dropdowns, every other layout
   * flattens it. Icons come from the shared IconName set (menu items must be
   * recognisable in the icon-only rail).
   */
  private readonly menuTree: ReadonlyArray<SettingsMenuNode> = [
    { path: '/settings/roles', labelKey: 'IAM_ROLE_MANAGEMENT', icon: IconName.SHIELD, permission: 'core:role:manage' },
    {
      labelKey: 'SETTINGS_GROUP_DATA',
      icon: IconName.FILE_TEXT,
      children: [
        { path: '/settings/sample-records', labelKey: 'SAMPLE_RECORDS_TITLE', icon: IconName.FILE_TEXT, permission: 'core:sample-record:read' }
      ]
    },
    {
      labelKey: 'SETTINGS_GROUP_SYSTEM',
      icon: IconName.PACKAGE,
      children: [
        { path: '/settings/system', labelKey: 'SETTINGS_SYSTEM_TITLE', icon: IconName.SETTINGS, permission: 'core:tenant:settings-manage' },
        {
          path: '/settings/modules',
          labelKey: 'MODULE_ADMIN_MENU',
          icon: IconName.GRID,
          permission: 'core:module:read',
          itemId: 'module-admin-menu-item'
        }
      ]
    }
  ];

  // Fallback: when the Sprint 02 `permissions` claim is absent from the JWT,
  // `hasPermission()` returns `null` and every menu item stays visible.
  readonly menuItems = computed(() => [
    ...this.filterNodes(this.menuTree),
    ...this.moduleMenuScreens()
  ]);

  /**
   * Module screens come from `/api/v1/modules/ui-manifest`, which only returns
   * screens of ACTIVE tenant modules the caller may use. The core never
   * hardcodes a module menu entry.
   */
  private readonly moduleMenuScreens = computed<ReadonlyArray<SettingsMenuNode>>(() => {
    const screens = this.moduleHost.screens() as ReadonlyArray<ModuleMenuScreen>;
    // Group by module_key: one group node with the module's declared children.
    const groups = new Map<string, ModuleMenuScreen[]>();
    for (const screen of screens) {
      if (!screen.route?.startsWith('/apps/') || !this.canSee(screen.permission)) {
        continue;
      }
      const entries = groups.get(screen.module_key) ?? [];
      entries.push(screen);
      groups.set(screen.module_key, entries);
    }
    return [...groups.entries()]
      .sort(([left], [right]) => left.localeCompare(right))
      .map(([moduleKey, entries]): SettingsMenuNode => {
        const entry = [...entries].sort((a, b) => (a.order ?? 0) - (b.order ?? 0))[0];
        const children = [...(entry.children ?? [])]
          .filter((child) => this.canSee(child.permission))
          .sort((a, b) => (a.order ?? 0) - (b.order ?? 0))
          .map((child): SettingsMenuNode => ({
            path: child.route?.replace(/^\/apps\/[^/]+/, `/settings/apps/${moduleKey}`)
              ?? `/settings/apps/${moduleKey}`,
            labelKey: child.title_key ?? '',
            icon: child.icon,
            permission: child.permission,
            itemId: child.itemId,
          }));
        const group: SettingsMenuNode = {
          labelKey: entry.title_key,
          icon: IconName.GRID,
          permission: entry.permission,
          itemId: entry.itemId,
        };
        // Until the Core manifest DTO forwards `children`, keep the previous
        // single-link behaviour instead of dropping the menu entry entirely.
        return children.length ? { ...group, children } : { ...group, path: `/settings/apps/${moduleKey}` };
      });
  });

  private filterNodes(nodes: ReadonlyArray<SettingsMenuNode>): ReadonlyArray<SettingsMenuNode> {
    return nodes
      .map((node) => node.children
        ? { ...node, children: [...this.filterNodes(node.children)] }
        : node)
      .filter((node) => node.children
        ? node.children.length > 0
        : this.canSee(node.permission));
  }

  /** No permission on the node = visible to everyone (claim-absent fallback). */
  private canSee(permission?: string): boolean {
    return !permission || this.auth.hasPermission(permission) !== false;
  }

  /** Toggles the vertical rail between labels and icons only. */
  toggleRail(): void {
    this.railCollapsed.update((collapsed) => !collapsed);
    localStorage.setItem(MENU_STORAGE_KEY, this.railCollapsed() ? '1' : '0');
  }

  openAccount() {
    this.router.navigate(['/account/detail']);
  }

  logout() {
    this.auth.logout();
  }
}
