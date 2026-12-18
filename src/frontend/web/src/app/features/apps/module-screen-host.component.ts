import { CommonModule } from '@angular/common';
import { Component, DestroyRef, OnInit, inject, signal } from '@angular/core';
import { ActivatedRoute, NavigationEnd, Router } from '@angular/router';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { filter, firstValueFrom } from 'rxjs';
import {
  ApiResponse,
  ApiService,
  ListData,
  MODULE_PERMISSION_CHECKER,
  ModuleHostScreen,
  ModuleHostService,
  ModuleRouteChangePayload,
  ModuleSummary,
  ModuleWebComponentLoaderComponent,
  TranslatePipe,
  buildModuleRouteUrl,
  isModuleKey,
  validateModuleRoute,
} from '@shared';
import { ModuleContextService } from '../../core/services/module-context.service';

/**
 * Fixed host for module screens. The screen itself (route, title, permission,
 * render mode) comes from `/api/v1/modules/ui-manifest`; the core never imports
 * module UI source and never hardcodes a module route.
 */
@Component({
  selector: 'app-module-screen-host',
  standalone: true,
  imports: [
    CommonModule,
    TranslatePipe,
    ModuleWebComponentLoaderComponent,
  ],
  templateUrl: './module-screen-host.component.html',
})
export class ModuleScreenHostComponent implements OnInit {
  private route = inject(ActivatedRoute);
  private router = inject(Router);
  private destroyRef = inject(DestroyRef);
  private hostService = inject(ModuleHostService);
  private api = inject(ApiService);
  private permissionChecker = inject(MODULE_PERMISSION_CHECKER);
  readonly moduleContext = inject(ModuleContextService);

  moduleKey = signal<string>('');
  screenId = signal<string>('');
  screen = signal<ModuleHostScreen | null>(null);
  /** Module-internal route kept in sync with the Core browser URL. */
  initialRoute = signal<string>('');
  loading = signal<boolean>(true);
  failed = signal<boolean>(false);
  forbidden = signal<boolean>(false);
  disabled = signal<boolean>(false);
  notFound = signal<boolean>(false);
  /** Last `op:route-change` validation error (i18n code); never navigates. */
  routeError = signal<string | null>(null);

  private lastSyncedUrl = '';

  ngOnInit(): void {
    this.lastSyncedUrl = this.router.url;
    this.router.events
      .pipe(filter((event): event is NavigationEnd => event instanceof NavigationEnd))
      .pipe(takeUntilDestroyed(this.destroyRef))
      .subscribe((event) => {
        if (this.sameUrl(event.urlAfterRedirects, this.lastSyncedUrl)) {
          return;
        }
        this.lastSyncedUrl = event.urlAfterRedirects;
        this.initialRoute.set(this.routeFromUrl(event.urlAfterRedirects));
      });

    this.route.params.subscribe((params) => {
      const key = (params['moduleKey'] ?? params['pluginKey'] ?? '').toString();
      this.moduleKey.set(key);
      this.initialRoute.set(this.routeFromUrl(this.router.url));
      void this.resolveScreen(key);
    });
  }

  /** Mirror a validated module-internal route into the Core browser URL. */
  onRouteChange(payload: ModuleRouteChangePayload): void {
    const result = validateModuleRoute(payload, this.moduleKey());
    if (!result.ok) {
      this.routeError.set(result.code);
      return;
    }
    this.routeError.set(null);
    const [, currentSearch] = this.router.url.split('?');
    const query = new URLSearchParams(currentSearch ?? '');
    const target = buildModuleRouteUrl(this.basePath(), result.target, query);
    if (this.sameUrl(target, this.router.url)) {
      return;
    }
    this.lastSyncedUrl = target;
    void this.router.navigateByUrl(target, {
      replaceUrl: result.target.history !== 'push',
    });
  }

  /** True when the screen/entry manifest asks for an Open Shadow DOM mount. */
  screenIsolation(): 'shadow' | 'light' {
    if (!this.hostService.shadowDomEnabled()) {
      return 'light';
    }
    const screen = this.screen();
    if (screen?.isolation === 'shadow') {
      return 'shadow';
    }
    const entry = screen?.entry ?? this.entryUrl();
    if (entry.includes('isolation=shadow')) {
      return 'shadow';
    }
    return 'light';
  }

  /** Cross-module navigation requested by a module (`op:navigate`). */
  onNavigate(path: string): void {
    if (!path) {
      return;
    }
    const target = path.startsWith('/') ? path : `/${path}`;
    void this.router.navigateByUrl(target);
  }

  private basePath(): string {
    const key = this.moduleKey();
    const path = this.router.url.split('?')[0];
    const candidates = [
      `/settings/apps/${key}`,
      `/platform/apps/${key}`,
      `/apps/${key}`,
    ];
    return candidates.find((prefix) => path === prefix || path.startsWith(`${prefix}/`))
      ?? `/settings/apps/${key}`;
  }

  private routeFromUrl(url: string): string {
    const base = this.basePath();
    const [path, query] = url.split('?');
    const subPath = path.startsWith(base) ? path.slice(base.length) : '';
    return `${subPath}${query ? `?${query}` : ''}`;
  }

  private sameUrl(left: string, right: string): boolean {
    return left === right;
  }

  private async resolveScreen(key: string): Promise<void> {
    this.loading.set(true);
    this.failed.set(false);
    this.forbidden.set(false);
    this.disabled.set(false);
    this.notFound.set(false);
    this.screen.set(null);
    this.screenId.set('');

    const manifest = await this.hostService.loadManifest(true);
    if (!manifest) {
      this.failed.set(true);
      this.loading.set(false);
      return;
    }
    const path = this.currentPath();
    const candidates = this.hostService.screensForRoute(key, path);
    const screens = manifest.screens.filter((item) => item.module_key === key);
    const match = candidates[0] ?? screens[0] ?? null;

    if (!match) {
      await this.resolveMissingState(key);
      this.loading.set(false);
      return;
    }
    if (!this.permissionChecker(match.permission ?? undefined)) {
      this.forbidden.set(true);
      this.loading.set(false);
      return;
    }
    this.screenId.set(match.route);
    this.screen.set(match);
    this.loading.set(false);
  }

  private async resolveMissingState(key: string): Promise<void> {
    try {
      const response = await this._modulesDiscovery();
      const module = response?.data?.items?.find((item) => item.module_key === key);
      if (!module) {
        this.notFound.set(true);
        return;
      }
      if (module.enabled === false || module.status === 'INACTIVE') {
        this.disabled.set(true);
      } else {
        // Module is active for the tenant but no screen is exposed to this
        // caller: the manifest filtered it out by permission.
        this.forbidden.set(true);
      }
    } catch {
      if (isModuleKey(key)) {
        this.disabled.set(true);
      } else {
        this.notFound.set(true);
      }
    }
  }

  private async _modulesDiscovery(): Promise<ApiResponse<ListData<ModuleSummary>>> {
    return firstValueFrom(this.api.get<ListData<ModuleSummary>>('/api/v1/modules'));
  }

  private currentPath(): string {
    return this.router.url.split('?')[0];
  }

  entryUrl(): string {
    const key = this.moduleKey();
    const screen = this.screen();
    const defined = screen?.entry || `/modules/${key}/main.js`;
    return this.hostService.entryUrl(defined);
  }

  onFailed(code?: string): void {
    this.failed.set(true);
    if (code) {
      this.routeError.set(null);
    }
  }
}
