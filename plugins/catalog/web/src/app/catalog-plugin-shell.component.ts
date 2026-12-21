import { AfterViewInit, Component, ElementRef, Input, OnDestroy, inject } from '@angular/core';
import { NavigationEnd, Router, RouterOutlet } from '@angular/router';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { filter } from 'rxjs';
import {
  ContextMenuComponent,
  ModuleNavigationService,
  emitModuleRouteChange,
  isValidWorkingContextId
} from '@shared';
import { CatalogRuntimeService } from './core/catalog-runtime.service';
import { CatalogScope } from './core/services/catalog-admin.service';

/** Default list state used when the host URL has no plugin sub-route. */
const DEFAULT_ROUTE = '/all/-/100/1/-/list';

/**
 * Catalog web component shell. The core host sets `route`, `scope`, `readonly`
 * as properties and listens to `op:route-change`/`op:resize` events; the plugin
 * never uses postMessage or reads the host URL.
 *
 * The Core host owns the browser URL. On F5/deep links it mounts the plugin
 * with the full list state (`filter/sort/page`), so the plugin router must
 * converge to that host route instead of its own default redirect. The router
 * starts with initial navigation disabled (plugin-main.ts); this shell applies
 * the host route and only falls back to the default list state when the host
 * supplies none.
 */
@Component({
  selector: 'app-catalog-plugin-shell',
  standalone: true,
  imports: [RouterOutlet, ContextMenuComponent],
  templateUrl: './catalog-plugin-shell.component.html',
})
export class CatalogPluginShellComponent implements AfterViewInit, OnDestroy {
  private router = inject(Router);
  private host = inject(ElementRef<HTMLElement>);
  private runtime = inject(CatalogRuntimeService);
  private navigation = inject(ModuleNavigationService);

  private readonly resizeHandler = () => this.emitResize();
  /** Last host-provided route (`/` when the host has no plugin sub-route). */
  private hostRoute: string | null = null;
  /** True once the plugin router URL matches the host route. */
  private hostRouteApplied = true;
  /** Prevents overlapping host-route corrections. */
  private navigatingToHostRoute = false;
  /** BUG-808: the default list redirect is a URL normalization (replace). */
  private defaultRedirectReplace = false;
  /** BUG-808: skips duplicate consecutive emits (plugin NavigationEnd + view-init hook). */
  private lastEmittedRoute: string | null = null;

  @Input()
  set route(value: string) {
    const path = value?.startsWith('/') ? value : `/${value ?? ''}`;
    const queryIndex = path.indexOf('?');
    const pathOnly = queryIndex >= 0 ? path.slice(0, queryIndex) : path;
    const queryString = queryIndex >= 0 ? path.slice(queryIndex) : '';
    const query = queryIndex >= 0 ? new URLSearchParams(path.slice(queryIndex + 1)) : null;
    this.runtime.viewMode.set(query?.get('view') ?? '');
    this.runtime.hostRouteReady.set(false);
    if (!pathOnly || pathOnly === '/') {
      // No plugin sub-route: the default list state is the addressable view.
      this.hostRoute = '/';
      this.hostRouteApplied = false;
      const defaultRoute = `${DEFAULT_ROUTE}${queryString}`;
      if (this.router.url !== defaultRoute) {
        this.defaultRedirectReplace = true;
        this.navigateToHostRoute(defaultRoute);
      } else {
        this.hostRouteApplied = true;
        this.defaultRedirectReplace = false;
        this.runtime.hostRouteReady.set(true);
      }
      return;
    }
    this.hostRoute = path;
    this.hostRouteApplied = false;
    if (this.router.url !== this.hostRoute) {
      this.navigateToHostRoute(this.hostRoute);
    } else {
      this.hostRouteApplied = true;
      this.runtime.hostRouteReady.set(true);
    }
  }

  @Input()
  set context(value: { tenant?: { id?: string } | null; user?: { id?: string } | null } | null | undefined) {
    const nextTenant = isValidWorkingContextId(value?.tenant?.id) ? value!.tenant!.id! : '';
    const nextUser = isValidWorkingContextId(value?.user?.id) ? value!.user!.id! : '';
    this.runtime.tenantId.set(nextTenant);
    this.runtime.userId.set(nextUser);
  }

  @Input()
  set tenant(value: { id?: string } | null | undefined) {
    if (isValidWorkingContextId(value?.id)) {
      this.runtime.tenantId.set(value!.id!);
    }
  }

  @Input()
  set user(value: { id?: string } | null | undefined) {
    if (isValidWorkingContextId(value?.id)) {
      this.runtime.userId.set(value!.id!);
    }
  }

  @Input()
  set scope(value: string) {
    this.runtime.scope.set(value === 'system' ? CatalogScope.SYSTEM : CatalogScope.TENANT);
  }

  @Input()
  set readonly(value: boolean | string) {
    const readOnly = value === true || value === 'true' || value === '1';
    this.runtime.readOnly.set(readOnly);
    this.host.nativeElement.classList.toggle('catalog-readonly', readOnly);
  }

  @Input()
  set apiBaseUrl(value: string) {
    this.runtime.apiBaseUrl.set((value ?? '').replace(/\/$/, ''));
  }

  constructor() {
    this.router.events
      .pipe(filter((event): event is NavigationEnd => event instanceof NavigationEnd))
      .pipe(takeUntilDestroyed())
      .subscribe((event) => {
        const url = event.urlAfterRedirects;
        if (!this.hostRouteApplied && this.hostRoute && this.hostRoute !== '/') {
          if (url !== this.hostRoute) {
            // A plugin-local redirect won the race against the host route.
            // Never mirror that wrong state into the Core URL; re-apply the
            // host route and let its NavigationEnd do the emitting.
            this.navigateToHostRoute(this.hostRoute);
            return;
          }
          this.hostRouteApplied = true;
        }
        this.emitRoute(url);
      });
  }

  ngAfterViewInit(): void {
    window.addEventListener('resize', this.resizeHandler);
    // The host may set `route` after this hook (custom-element input timing).
    // Defer one turn: if no route arrived, fall back to the default list state;
    // never emit `/` while a host route is still being applied (BUG-309).
    setTimeout(() => {
      this.emitResize();
      if (!this.hostRoute) {
        this.hostRoute = '/';
        this.hostRouteApplied = true;
        if (this.router.url === '/' || this.router.url === '') {
          this.defaultRedirectReplace = true;
          void this.router.navigateByUrl(DEFAULT_ROUTE).then(() => this.runtime.hostRouteReady.set(true)).catch(() => {
            this.defaultRedirectReplace = false;
            this.runtime.hostRouteReady.set(true);
          });
        } else {
          this.runtime.hostRouteReady.set(true);
        }
        return;
      }
      if (this.hostRouteApplied) {
        this.runtime.hostRouteReady.set(true);
        this.emitRoute(this.router.url);
      }
    }, 0);
  }

  ngOnDestroy(): void {
    window.removeEventListener('resize', this.resizeHandler);
  }

  /** Navigates to a host-provided route, tracking when it has been applied. */
  private navigateToHostRoute(path: string): void {
    if (this.navigatingToHostRoute) {
      return;
    }
    this.navigatingToHostRoute = true;
    this.router
      .navigateByUrl(path)
      .then((navigated) => {
        this.navigatingToHostRoute = false;
        if (navigated && this.router.url === path) {
          this.hostRouteApplied = true;
        }
        if (!navigated) {
          this.defaultRedirectReplace = false;
        }
        this.runtime.hostRouteReady.set(true);
      })
      .catch(() => {
        this.navigatingToHostRoute = false;
        this.defaultRedirectReplace = false;
        this.runtime.hostRouteReady.set(true);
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
    const queryKey = Object.keys(query).sort().map((key) => `${key}=${query[key]}`).join('&');
    const routeKey = `${path}${queryKey ? `?${queryKey}` : ''}`;
    if (routeKey === this.lastEmittedRoute) {
      this.navigation.clear();
      return;
    }
    this.lastEmittedRoute = routeKey;
    const hostElement = this.host.nativeElement as HTMLElement & { moduleKey?: string };
    let history = this.navigation.consume();
    if (this.defaultRedirectReplace) {
      history = 'replace';
      this.defaultRedirectReplace = false;
    }
    emitModuleRouteChange(hostElement, {
      moduleKey: hostElement.moduleKey ?? 'catalog',
      path: path || '/',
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
