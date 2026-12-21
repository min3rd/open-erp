import { AfterViewInit, Component, ElementRef, Input, OnDestroy, computed, inject, signal } from '@angular/core';
import { NavigationEnd, Router, RouterOutlet } from '@angular/router';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { filter } from 'rxjs';
import {
  ContextMenuComponent,
  emitModuleRouteChange
} from '@shared';
import { InventoryRuntimeService } from './core/inventory-runtime.service';
import { InventoryNavigationService } from './core/inventory-navigation.service';
import { InventoryWorkingContextService } from './core/inventory-working-context.service';
import { InventoryNavComponent } from './components/inventory-nav.component';
import { isValidWorkingContextId } from '@shared';

const DEFAULT_ROUTE = '/home';
const HOST_PREFIX = '/apps/inventory';

/** DES-UI 0.2 §1.3 — canonical URL segments are normalized (aliases redirect
 *  in-place through the router config; unknown segments land on `/home`). */
export const SCREEN_KEYS = [
  'home',
  'warehouses',
  'skus',
  'lots',
  'stock',
  'receipts',
  'issues',
  'transfers',
  'stocktakes',
  'stock-card',
  'reports',
  'policy',
  'period-locks',
  'audit',
] as const;

const ROUTE_ALIASES: Record<string, string> = {
  warehouse: 'warehouses',
  sku: 'skus',
  lot: 'lots',
  stocks: 'stock',
  stockcard: 'stock-card',
  receipt: 'receipts',
  issue: 'issues',
  transfer: 'transfers',
  stocktake: 'stocktakes',
  report: 'reports',
  period: 'period-locks',
  'period-lock': 'period-locks',
  config: 'policy',
  policies: 'policy',
  'audit-log': 'audit',
  overview: 'home',
  start: 'home',
};

/** DES-UI-S13-005 §3.1 — every inventory screen keeps `?warehouse=<code>` when it is on the URL. */
const KEEP_WAREHOUSE_SCREENS = new Set<string>(SCREEN_KEYS);

export function canonicalSegment(segment: string): string {
  return ROUTE_ALIASES[segment] ?? segment;
}

export function screenFromUrl(url: string): string {
  const path = (url ?? '').split('?')[0];
  const first = canonicalSegment(path.split('/').filter(Boolean)[0] ?? '');
  return (SCREEN_KEYS as readonly string[]).includes(first) ? first : 'home';
}

/**
 * Web-component shell mounted by Core at `/apps/inventory`.
 * The Core owns the browser URL; this shell mirrors the host route into the
 * plugin router and publishes route changes back as `op:route-change` events.
 */
@Component({
  selector: 'app-inventory-plugin-shell',
  standalone: true,
  imports: [RouterOutlet, ContextMenuComponent, InventoryNavComponent],
  host: { id: 'inventory-root' },
  templateUrl: './inventory-plugin-shell.component.html',
})
export class InventoryPluginShellComponent implements AfterViewInit, OnDestroy {
  private router = inject(Router);
  private host = inject(ElementRef<HTMLElement>);
  private runtime = inject(InventoryRuntimeService);
  private navigation = inject(InventoryNavigationService);
  private workingContext = inject(InventoryWorkingContextService);

  private readonly currentUrl = signal(this.router.url || '/');
  readonly activeScreen = computed(() => screenFromUrl(this.currentUrl()));

  private readonly resizeHandler = () => this.emitResize();
  /**
   * BUG-737: the Core module host only re-sends `route` when its
   * `initialRoute` signal changes. A browser Back/Forward to a URL equal to
   * the last applied host route (for example removing a filter or column
   * preference query param) leaves the signal unchanged, so the plugin router
   * would keep stale query state. The plugin owns this listener to stay in
   * sync with the browser URL on popstate; the host remains the URL owner.
   */
  private readonly browserPopStateHandler = () => this.syncFromBrowserLocation();
  private hostRoute: string | null = null;
  private hostRouteApplied = true;
  private navigating = false;
  private browserSyncPending = false;
  /** BUG-803: default/unknown segment redirects are URL normalizations (replace). */
  private defaultRedirectReplace = false;

  @Input()
  set route(value: string) {
    this.applyHostRoute(value);
  }

  private applyHostRoute(value: string, fromBrowser = false): void {
    const raw = value ?? '';
    const queryIndex = raw.indexOf('?');
    let pathOnly = queryIndex >= 0 ? raw.slice(0, queryIndex) : raw;
    const queryString = queryIndex >= 0 ? raw.slice(queryIndex) : '';
    if (!pathOnly.startsWith('/')) {
      pathOnly = `/${pathOnly}`;
    }
    if (pathOnly.startsWith(HOST_PREFIX)) {
      pathOnly = pathOnly.slice(HOST_PREFIX.length) || '/';
    }
    const segments = pathOnly.split('/').filter(Boolean);
    const first = segments[0] ?? '';
    const canonical = canonicalSegment(first);
    const known = (SCREEN_KEYS as readonly string[]).includes(canonical);
    const screen = known ? canonical : 'home';
    this.runtime.screenKey.set(screen);
    let target: string;
    if (!first) {
      target = `${DEFAULT_ROUTE}${queryString}`;
    } else if (!known) {
      target = `${DEFAULT_ROUTE}${queryString}`;
    } else {
      const canonicalPath = canonical === first
        ? pathOnly
        : `/${[canonical, ...segments.slice(1)].join('/')}`;
      target = `${canonicalPath}${queryString}`;
    }
    const defaultRedirect = !first || !known;
    this.hostRoute = target;
    this.hostRouteApplied = false;
    if (this.router.url !== target) {
      this.browserSyncPending = fromBrowser;
      this.defaultRedirectReplace = defaultRedirect && !fromBrowser;
      this.navigate(target);
    } else {
      this.hostRouteApplied = true;
      this.defaultRedirectReplace = false;
      if (fromBrowser) {
        this.browserSyncPending = false;
      }
    }
  }

  /** Mirror a browser Back/Forward URL into the embedded (memory) plugin router. */
  private syncFromBrowserLocation(): void {
    if (typeof window === 'undefined') {
      return;
    }
    const pathname = window.location.pathname || '';
    const marker = '/apps/inventory';
    const markerIndex = pathname.indexOf(marker);
    if (markerIndex < 0) {
      // Browser navigated away from the inventory module; Core unmounts the shell.
      return;
    }
    const subPath = pathname.slice(markerIndex + marker.length) || '/';
    this.applyHostRoute(`${subPath}${window.location.search || ''}`, true);
  }

  @Input()
  set readonly(value: boolean | string) {
    const readOnly = value === true || value === 'true' || value === '1';
    this.runtime.readOnly.set(readOnly);
    this.host.nativeElement.classList.toggle('inventory-embed', readOnly);
  }

  /** Effective session context provided by the Core module host. */
  @Input()
  set context(value: { tenant?: { id?: string } | null; user?: { id?: string } | null } | null | undefined) {
    const nextTenant = isValidWorkingContextId(value?.tenant?.id) ? value!.tenant!.id! : '';
    const nextUser = isValidWorkingContextId(value?.user?.id) ? value!.user!.id! : '';
    this.runtime.tenantId.set(nextTenant);
    this.runtime.userId.set(nextUser);
  }

  @Input()
  set tenant(value: { id?: string } | null | undefined) {
    this.applyIdentity(value?.id, this.runtime.userId());
  }

  @Input()
  set user(value: { id?: string } | null | undefined) {
    this.applyIdentity(this.runtime.tenantId(), value?.id);
  }

  private applyIdentity(tenantId: string | undefined | null, userId: string | undefined | null): void {
    const nextTenant = isValidWorkingContextId(tenantId) ? tenantId : '';
    const nextUser = isValidWorkingContextId(userId) ? userId : '';
    if (nextTenant) {
      this.runtime.tenantId.set(nextTenant);
    }
    if (nextUser) {
      this.runtime.userId.set(nextUser);
    }
  }

  @Input()
  set apiBaseUrl(value: string) {
    this.runtime.apiBaseUrl.set((value ?? '').replace(/\/$/, ''));
  }

  constructor() {
    this.workingContext.resetForShellMount();
    this.router.events
      .pipe(
        filter((event): event is NavigationEnd => event instanceof NavigationEnd),
        takeUntilDestroyed(),
      )
      .subscribe((event) => {
        const url = event.urlAfterRedirects;
        this.currentUrl.set(url);
        if (!this.hostRouteApplied && this.hostRoute && this.hostRoute !== '/') {
          if (url !== this.hostRoute) {
            this.navigate(this.hostRoute);
            return;
          }
          this.hostRouteApplied = true;
        }
        if (this.browserSyncPending) {
          // The browser URL already changed (Back/Forward); do not echo the
          // same route back to the host and risk an extra history entry.
          this.browserSyncPending = false;
          return;
        }
        this.emitRoute(url);
      });
  }

  ngAfterViewInit(): void {
    window.addEventListener('resize', this.resizeHandler);
    window.addEventListener('popstate', this.browserPopStateHandler);
    setTimeout(() => {
      this.emitResize();
      if (!this.hostRoute) {
        this.hostRoute = DEFAULT_ROUTE;
        this.hostRouteApplied = true;
        if (this.router.url === '/' || this.router.url === '') {
          this.navigation.markNext('replace');
          void this.router.navigateByUrl(DEFAULT_ROUTE);
        }
        return;
      }
      if (this.hostRouteApplied) {
        this.emitRoute(this.router.url);
      }
    }, 0);
  }

  ngOnDestroy(): void {
    window.removeEventListener('resize', this.resizeHandler);
    window.removeEventListener('popstate', this.browserPopStateHandler);
  }

  /** Internal nav click writes the child route; NavigationEnd emits host route. */
  onScreenChange(screenKey: string): void {
    if (!(SCREEN_KEYS as readonly string[]).includes(screenKey)) {
      return;
    }
    const currentUrl = this.router.url;
    const queryIndex = currentUrl.indexOf('?');
    const currentQuery = new URLSearchParams(queryIndex >= 0 ? currentUrl.slice(queryIndex + 1) : '');
    const params = new URLSearchParams();
    const warehouse = currentQuery.get('warehouse');
    if (warehouse && KEEP_WAREHOUSE_SCREENS.has(screenKey)) {
      params.set('warehouse', warehouse);
    }
    const search = params.toString();
    const target = `/${screenKey}${search ? `?${search}` : ''}`;
    if (currentUrl === target) {
      return;
    }
    void this.router.navigateByUrl(target).catch(() => undefined);
  }

  private navigate(path: string): void {
    if (this.navigating) {
      this.browserSyncPending = false;
      return;
    }
    this.navigating = true;
    this.router.navigateByUrl(path)
      .then((navigated) => {
        this.navigating = false;
        if (navigated && this.router.url === path) {
          this.hostRouteApplied = true;
        }
        if (!navigated) {
          this.browserSyncPending = false;
          this.defaultRedirectReplace = false;
        }
      })
      .catch(() => {
        this.navigating = false;
        this.browserSyncPending = false;
        this.defaultRedirectReplace = false;
      });
  }

  private emitRoute(url: string): void {
    const queryIndex = url.indexOf('?');
    const path = queryIndex >= 0 ? url.slice(0, queryIndex) : url;
    const query: Record<string, string> = {};
    if (queryIndex >= 0) {
      new URLSearchParams(url.slice(queryIndex + 1)).forEach((value, key) => {
        query[key] = value;
      });
    }
    const hostElement = this.host.nativeElement as HTMLElement & { moduleKey?: string };
    let history = this.navigation.consume();
    if (this.defaultRedirectReplace) {
      history = 'replace';
      this.defaultRedirectReplace = false;
    }
    emitModuleRouteChange(hostElement, {
      moduleKey: hostElement.moduleKey ?? 'inventory',
      path: path.startsWith('/') ? path : `/${path}`,
      query,
      source: 'web-component',
      history,
    });
  }

  private emitResize(): void {
    const height = Math.max(document.documentElement.scrollHeight, document.body.scrollHeight);
    this.host.nativeElement.dispatchEvent(new CustomEvent('op:resize', {
      bubbles: true,
      composed: true,
      detail: { height },
    }));
  }
}
