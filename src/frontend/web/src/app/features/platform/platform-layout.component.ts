import { Component, computed, inject } from '@angular/core';
import { toSignal } from '@angular/core/rxjs-interop';
import { ActivatedRoute, NavigationEnd, Router, RouterOutlet } from '@angular/router';
import { filter, map } from 'rxjs';
import { AuthService } from '../../core/services/auth.service';
import {
  DrawerComponent,
  IconName,
  SectionNavComponent,
  SectionNavItem,
  TranslatePipe,
} from '@shared';
import { PlatformTopbarComponent } from './platform-topbar/platform-topbar.component';

@Component({
  selector: 'app-platform-layout',
  standalone: true,
  imports: [RouterOutlet, SectionNavComponent, PlatformTopbarComponent, DrawerComponent, TranslatePipe],
  templateUrl: './platform-layout.component.html'
})
export class PlatformLayoutComponent {
  private auth = inject(AuthService);
  private router = inject(Router);
  private route = inject(ActivatedRoute);

  private readonly queryParams = toSignal(this.route.queryParamMap, {
    initialValue: this.route.snapshot.queryParamMap,
  });
  private readonly currentPath = toSignal(
    this.router.events.pipe(
      filter((event): event is NavigationEnd => event instanceof NavigationEnd),
      map((event) => event.urlAfterRedirects.split('?')[0]),
    ),
    { initialValue: this.router.url.split('?')[0] },
  );
  /** Module routes on `/platform/apps/:moduleKey/**` own `?nav=1` (BUG-767). */
  private readonly isModuleAppRoute = computed(() =>
    /^\/platform\/apps\/[^/]+(?:\/|$)/.test(this.currentPath()),
  );
  private mobileNavParam(): 'platformNav' | 'nav' {
    return this.isModuleAppRoute() ? 'platformNav' : 'nav';
  }
  /** Route-driven mobile off-canvas state (F5/Back/Forward safe). */
  readonly mobileNavOpen = computed(() => this.queryParams().get(this.mobileNavParam()) === '1');

  private readonly allMenuItems: ReadonlyArray<SectionNavItem> = [
    { path: '/platform/tenants', labelKey: 'PLATFORM_TENANT_MANAGEMENT', icon: IconName.HOME, itemId: 'platform-nav-item-tenants' },
    { path: '/platform/notification-settings', labelKey: 'PLATFORM_NOTIFICATION_SETTINGS_TITLE', icon: IconName.BELL, itemId: 'platform-nav-item-notification-settings' },
    { path: '/platform/modules', labelKey: 'MODULE_ADMIN_PLATFORM_TITLE', icon: IconName.GRID, itemId: 'platform-nav-item-modules' },
    { path: '/platform/users', labelKey: 'PLATFORM_GLOBAL_USERS', icon: IconName.USER, itemId: 'platform-nav-item-users' },
    { path: '/platform/health', labelKey: 'PLATFORM_SYSTEM_HEALTH', icon: IconName.MONITOR, itemId: 'platform-nav-item-health' },
    { path: '/platform/audit-logs', labelKey: 'PLATFORM_AUDIT_TRAIL', icon: IconName.FILE_TEXT, itemId: 'platform-nav-item-audit-logs' },
    { path: '/platform/admins', labelKey: 'PLATFORM_ADMINS_TITLE', icon: IconName.SHIELD, itemId: 'platform-nav-item-admins' }
  ];

  private readonly superAdminOnlyPaths = new Set<string>([
    '/platform/admins'
  ]);

  readonly menuItems = computed(() =>
    this.auth.isPlatformSuperAdmin()
      ? this.allMenuItems
      : this.allMenuItems.filter((item) => !this.superAdminOnlyPaths.has(item.path ?? ''))
  );

  openMobileNav(): void {
    const param = this.mobileNavParam();
    const queryParams: Record<string, string | null> = param === 'platformNav'
      ? { platformNav: '1', nav: null }
      : { nav: '1' };
    void this.router.navigate([], {
      relativeTo: this.route,
      queryParams,
      queryParamsHandling: 'merge',
    });
  }

  closeMobileNav(): void {
    void this.router.navigate([], {
      relativeTo: this.route,
      queryParams: { nav: null, platformNav: null },
      queryParamsHandling: 'merge',
      replaceUrl: true,
    });
  }
}
