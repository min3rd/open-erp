import { AfterViewInit, Component, ElementRef, Input, OnDestroy, computed, inject, signal } from '@angular/core';
import { NavigationEnd, Router, RouterOutlet } from '@angular/router';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { filter } from 'rxjs';
import {
  ContextMenuComponent,
  TabItem,
  TabStripComponent,
  TranslatePipe,
  emitPluginRouteChange,
} from '@shared';
import { InventoryRuntimeService } from './core/inventory-runtime.service';

const DEFAULT_ROUTE = '/stock';
const HOST_PREFIX = '/apps/inventory';
const SCREEN_KEYS = [
  'warehouses',
  'skus',
  'stock',
  'receipts',
  'issues',
  'transfers',
  'stocktakes',
  'stock-card',
  'reports',
  'period-locks',
] as const;

/** Active nav screen is derived from the Router URL, never local-only state. */
function screenFromUrl(url: string): string {
  const path = (url ?? '').split('?')[0];
  const first = path.split('/').filter(Boolean)[0] ?? '';
  return (SCREEN_KEYS as readonly string[]).includes(first) ? first : 'stock';
}

/**
 * Web-component shell mounted by Core at `/apps/inventory`.
 * The Core owns the browser URL; this shell mirrors the host route into the
 * plugin router and publishes route changes back as `op:route-change` events.
 * Core owns topbar/language/theme/user chrome; the plugin only renders its
 * internal 10-screen navigation and route content.
 */
@Component({
  selector: 'app-inventory-plugin-shell',
  standalone: true,
  imports: [RouterOutlet, ContextMenuComponent, TabStripComponent, TranslatePipe],
  host: { id: 'inventory-root' },
  templateUrl: './inventory-plugin-shell.component.html',
})
export class InventoryPluginShellComponent implements AfterViewInit, OnDestroy {
  private router = inject(Router);
  private host = inject(ElementRef<HTMLElement>);
  private runtime = inject(InventoryRuntimeService);

  /** Route-backed nav items (DES-UI 0.2 §3.1). */
  readonly navTabs: ReadonlyArray<TabItem> = [
    { id: 'warehouses', labelKey: 'inventory.warehouse.title' },
    { id: 'skus', labelKey: 'inventory.sku.title' },
    { id: 'stock', labelKey: 'inventory.stock.title' },
    { id: 'receipts', labelKey: 'inventory.receipt.title' },
    { id: 'issues', labelKey: 'inventory.issue.title' },
    { id: 'transfers', labelKey: 'inventory.transfer.title' },
    { id: 'stocktakes', labelKey: 'inventory.stocktake.title' },
    { id: 'stock-card', labelKey: 'inventory.context.view_card' },
    { id: 'reports', labelKey: 'inventory.report.xnt.title' },
    { id: 'period-locks', labelKey: 'inventory.period.title' },
  ];

  private readonly currentUrl = signal(this.router.url || '/');
  readonly activeScreen = computed(() => screenFromUrl(this.currentUrl()));

  private readonly resizeHandler = () => this.emitResize();
  private hostRoute: string | null = null;
  private hostRouteApplied = true;
  private navigating = false;

  @Input()
  set route(value: string) {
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
    const screen = pathOnly.split('/').filter(Boolean)[0] ?? '';
    this.runtime.screenKey.set(screen);
    const target = (!screen ? DEFAULT_ROUTE : pathOnly) + queryString;
    this.hostRoute = target;
    this.hostRouteApplied = false;
    if (this.router.url !== target) {
      this.navigate(target);
    } else {
      this.hostRouteApplied = true;
    }
  }

  @Input()
  set readonly(value: boolean | string) {
    const readOnly = value === true || value === 'true' || value === '1';
    this.runtime.readOnly.set(readOnly);
    this.host.nativeElement.classList.toggle('inventory-embed', readOnly);
  }

  @Input()
  set apiBaseUrl(value: string) {
    this.runtime.apiBaseUrl.set((value ?? '').replace(/\/$/, ''));
  }

  constructor() {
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
        this.emitRoute(url);
      });
  }

  ngAfterViewInit(): void {
    window.addEventListener('resize', this.resizeHandler);
    setTimeout(() => {
      this.emitResize();
      if (!this.hostRoute) {
        this.hostRoute = DEFAULT_ROUTE;
        this.hostRouteApplied = true;
        if (this.router.url === '/' || this.router.url === '') {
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
  }

  /** Internal nav click writes the child route; NavigationEnd emits host route. */
  onScreenChange(screenKey: string): void {
    if (!(SCREEN_KEYS as readonly string[]).includes(screenKey)) {
      return;
    }
    if (this.router.url.split('?')[0] === `/${screenKey}`) {
      return;
    }
    void this.router.navigateByUrl(`/${screenKey}`).catch(() => undefined);
  }

  private navigate(path: string): void {
    if (this.navigating) {
      return;
    }
    this.navigating = true;
    this.router.navigateByUrl(path)
      .then((navigated) => {
        this.navigating = false;
        if (navigated && this.router.url === path) {
          this.hostRouteApplied = true;
        }
      })
      .catch(() => {
        this.navigating = false;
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
    const hostElement = this.host.nativeElement as HTMLElement & { pluginKey?: string };
    emitPluginRouteChange(hostElement, {
      pluginKey: hostElement.pluginKey ?? 'inventory',
      path: `${HOST_PREFIX}${path.startsWith('/') ? path : `/${path}`}`,
      query,
      source: 'web-component',
      history: 'push',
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
