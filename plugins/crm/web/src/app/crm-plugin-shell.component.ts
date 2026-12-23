import {
  AfterViewInit,
  Component,
  ElementRef,
  Input,
  OnDestroy,
  computed,
  inject,
  signal,
} from '@angular/core';
import { NavigationEnd, Router, RouterOutlet } from '@angular/router';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { filter } from 'rxjs';
import {
  ContextMenuComponent,
  I18nService,
  TranslatePipe,
  emitModuleRouteChange,
  isValidWorkingContextId,
} from '@shared';
import { CrmRuntimeService } from './core/crm-runtime.service';
import { CrmNavigationService } from './core/crm-navigation.service';
import { CrmWorkingContextService } from './core/crm-working-context.service';
import { CrmPermissionService } from './core/crm-permission.service';
import { CrmNavComponent } from './components/crm-nav.component';
import { CrmContextBarComponent } from './components/crm-context-bar.component';
import { CrmAuditDrawerComponent } from './components/crm-audit-drawer.component';
import { CrmDocOutputDrawerComponent } from './components/crm-doc-output-drawer.component';

const DEFAULT_ROUTE = '/home';
const HOST_PREFIX = '/apps/crm';
const SETTINGS_PREFIX = '/settings/apps/crm';

/** Canonical CRM screens (DES-UI-S14-001 §2.1 / §3). */
export const CRM_SCREEN_KEYS = [
  'home',
  'leads',
  'customers',
  'opportunities',
  'quotations',
  'price-lists',
  'orders',
  'contracts',
  'receivables',
  'returns',
  'tickets',
  'activities',
  'reports',
  'settings',
] as const;

const ROUTE_ALIASES: Record<string, string> = {
  overview: 'home',
  lead: 'leads',
  customer: 'customers',
  opportunity: 'opportunities',
  quotation: 'quotations',
  'price-list': 'price-lists',
  order: 'orders',
  contract: 'contracts',
  receivable: 'receivables',
  return: 'returns',
  ticket: 'tickets',
  activity: 'activities',
  task: 'activities',
  report: 'reports',
};

const DRAWER_ENTITY_TYPES: Record<string, string> = {
  order: 'SALES_ORDER',
  contract: 'CONTRACT',
  rma: 'RMA',
  ticket: 'TICKET',
  quotation: 'QUOTATION',
  account: 'ACCOUNT',
  lead: 'LEAD',
  opportunity: 'OPPORTUNITY',
  contact: 'CONTACT',
};

const AUDIT_ENTITY_TYPES = [
  'LEAD',
  'ACCOUNT',
  'CONTACT',
  'OPPORTUNITY',
  'QUOTATION',
  'SALES_ORDER',
  'CONTRACT',
  'RMA',
  'TICKET',
];

const AUDIT_TABS = ['approval', 'diff', 'lineage'];

const CUSTOMER_TABS = ['overview', 'orders', 'debt', 'tickets', 'contacts', 'activities'] as const;

export function canonicalCrmSegment(segment: string): string {
  return ROUTE_ALIASES[segment] ?? segment;
}

/** First canonical screen segment of a plugin-relative URL (e.g. `/leads?q=a`). */
export function crmScreenFromUrl(url: string): string {
  const path = (url ?? '').split('?')[0];
  const first = canonicalCrmSegment(path.split('/').filter(Boolean)[0] ?? '');
  return (CRM_SCREEN_KEYS as readonly string[]).includes(first) ? first : 'home';
}

interface NormalizedRoute {
  target: string;
  canonicalized: boolean;
}

/** True when the host route is the bare module root (no screen segment). */
export function isCrmRootRoute(rawValue: string): boolean {
  const raw = rawValue ?? '';
  const queryIndex = raw.indexOf('?');
  const pathOnly = queryIndex >= 0 ? raw.slice(0, queryIndex) : raw;
  if (!pathOnly || pathOnly === '/') {
    return true;
  }
  for (const prefix of [SETTINGS_PREFIX, HOST_PREFIX]) {
    if (pathOnly === prefix || pathOnly === `${prefix}/`) {
      return true;
    }
  }
  return false;
}

function splitRouteQuery(url: string): { path: string; query: Record<string, string> } {
  const queryIndex = url.indexOf('?');
  const path = queryIndex >= 0 ? url.slice(0, queryIndex) : url;
  const query: Record<string, string> = {};
  if (queryIndex >= 0) {
    new URLSearchParams(url.slice(queryIndex + 1)).forEach((value, key) => {
      query[key] = value;
    });
  }
  return { path, query };
}

/**
 * Normalizes a host-provided CRM route: strips host prefixes and trailing
 * slashes, applies singular aliases, defaults the Customer 360 tab and maps
 * empty/unknown entries to `/home`. Query string is preserved.
 */
export function normalizeCrmRoute(rawValue: string): NormalizedRoute {
  const raw = rawValue ?? '';
  const queryIndex = raw.indexOf('?');
  let pathOnly = queryIndex >= 0 ? raw.slice(0, queryIndex) : raw;
  const queryString = queryIndex >= 0 ? raw.slice(queryIndex) : '';
  const hadTrailingSlash = pathOnly.length > 1 && pathOnly.endsWith('/');
  if (!pathOnly.startsWith('/')) {
    pathOnly = `/${pathOnly}`;
  }
  for (const prefix of [SETTINGS_PREFIX, HOST_PREFIX]) {
    if (pathOnly === prefix) {
      pathOnly = '/';
      break;
    }
    if (pathOnly.startsWith(`${prefix}/`)) {
      pathOnly = pathOnly.slice(prefix.length);
      break;
    }
  }
  const segments = pathOnly.split('/').filter(Boolean);
  const first = segments[0] ?? '';
  const canonical = canonicalCrmSegment(first);
  const known = (CRM_SCREEN_KEYS as readonly string[]).includes(canonical);
  let canonicalized = hadTrailingSlash;
  if (!first || !known) {
    return { target: `${DEFAULT_ROUTE}${queryString}`, canonicalized: true };
  }
  if (canonical !== first) {
    canonicalized = true;
  }
  const rest = segments.slice(1);
  if (canonical === 'customers' && rest.length > 0) {
    const id = rest[0];
    const tab = rest[1] ?? '';
    if (tab && (CUSTOMER_TABS as readonly string[]).includes(tab)) {
      return {
        target: `/customers/${encodeURIComponent(id)}/${tab}${queryString}`,
        canonicalized,
      };
    }
    canonicalized = true;
    return {
      target: `/customers/${encodeURIComponent(id)}/overview${queryString}`,
      canonicalized,
    };
  }
  if (rest.length > 0 && canonical !== 'customers') {
    // Unknown extra segments under a top-level screen normalize to the screen.
    canonicalized = true;
  }
  return {
    target: `/${[canonical, ...(canonical === 'customers' ? rest : [])].join('/')}${queryString}`,
    canonicalized,
  };
}

/**
 * CRM web-component shell mounted by the Core module host at `/apps/crm`
 * (Core rewrites legacy `/apps/*` into `/settings/apps/*`). The Core owns the
 * browser URL; this shell mirrors the host route into the module router and
 * publishes route changes back as `op:route-change` events.
 */
@Component({
  selector: 'app-crm-plugin-shell',
  standalone: true,
  imports: [
    RouterOutlet,
    ContextMenuComponent,
    CrmNavComponent,
    CrmContextBarComponent,
    CrmAuditDrawerComponent,
    CrmDocOutputDrawerComponent,
    TranslatePipe,
  ],
  host: { id: 'crm-root' },
  templateUrl: './crm-plugin-shell.component.html',
})
export class CrmPluginShellComponent implements AfterViewInit, OnDestroy {
  private router = inject(Router);
  private host = inject(ElementRef<HTMLElement>);
  private i18n = inject(I18nService);
  readonly runtime = inject(CrmRuntimeService);
  private navigation = inject(CrmNavigationService);
  readonly workingContext = inject(CrmWorkingContextService);
  readonly permissionService = inject(CrmPermissionService);

  private readonly currentUrl = signal(this.router.url || '/');
  readonly activeScreen = computed(() => crmScreenFromUrl(this.currentUrl()));
  readonly queryParams = computed<Record<string, string>>(() => {
    const url = this.currentUrl();
    const index = url.indexOf('?');
    const params: Record<string, string> = {};
    if (index >= 0) {
      new URLSearchParams(url.slice(index + 1)).forEach((value, key) => {
        params[key] = value;
      });
    }
    return params;
  });
  readonly shellToast = signal('');

  readonly shellDrawer = computed(() => (this.queryParams()['drawer'] ?? '').trim());
  readonly shellSubDrawer = computed(() => (this.queryParams()['subDrawer'] ?? '').trim());
  readonly shellDrawerId = computed(() => (this.queryParams()['id'] ?? '').trim());
  readonly auditEntityType = computed(() => {
    if (this.shellDrawer() === 'audit') {
      const raw = (this.queryParams()['entity'] ?? '').toUpperCase();
      return AUDIT_ENTITY_TYPES.includes(raw) ? raw : '';
    }
    return DRAWER_ENTITY_TYPES[this.shellDrawer()] ?? '';
  });
  readonly auditOpen = computed(() => {
    const entity = this.auditEntityType();
    return (
      (this.shellDrawer() === 'audit' || this.shellSubDrawer() === 'audit') &&
      Boolean(entity) &&
      Boolean(this.shellDrawerId())
    );
  });
  readonly auditTab = computed(() => {
    const raw = (this.queryParams()['auditTab'] ?? '').toLowerCase();
    return AUDIT_TABS.includes(raw) ? raw : 'approval';
  });
  readonly docOutputEntityType = computed(() => {
    if (this.shellDrawer() === 'doc-output') {
      const raw = (this.queryParams()['entity'] ?? '').toUpperCase();
      return AUDIT_ENTITY_TYPES.includes(raw) ? raw : '';
    }
    return DRAWER_ENTITY_TYPES[this.shellDrawer()] ?? '';
  });
  readonly docOutputOpen = computed(() => {
    const entity = this.docOutputEntityType();
    return (
      (this.shellDrawer() === 'doc-output' || this.shellSubDrawer() === 'doc-output') &&
      Boolean(entity) &&
      Boolean(this.shellDrawerId())
    );
  });
  readonly docOutputTemplateId = computed(() => (this.queryParams()['templateId'] ?? '').trim());
  readonly docOutputFormat = computed(() => {
    const raw = (this.queryParams()['format'] ?? '').toLowerCase();
    return ['pdf', 'docx', 'xlsx', 'html'].includes(raw) ? raw : 'pdf';
  });

  private readonly resizeHandler = () => this.emitResize();
  private readonly browserPopStateHandler = () => this.syncFromBrowserLocation();
  private hostRoute: string | null = null;
  private hostRouteApplied = true;
  private navigating = false;
  private browserSyncPending = false;
  private defaultRedirectReplace = false;
  /** Set once a route change was emitted; avoids a duplicate initial emit. */
  private initialRouteEmitted = false;

  @Input()
  set route(value: string) {
    this.applyHostRoute(value);
  }

  @Input()
  set context(value: { tenant?: { id?: string } | null; user?: { id?: string } | null; permissions?: string[] } | null | undefined) {
    const nextTenant = isValidWorkingContextId(value?.tenant?.id) ? value!.tenant!.id! : '';
    const nextUser = isValidWorkingContextId(value?.user?.id) ? value!.user!.id! : '';
    this.runtime.tenantId.set(nextTenant);
    this.runtime.userId.set(nextUser);
    if (Array.isArray(value?.permissions)) {
      this.runtime.hostPermissions.set(value!.permissions!);
    }
    this.workingContext.refreshContext();
  }

  @Input()
  set permissions(value: string[] | null | undefined) {
    if (Array.isArray(value)) {
      this.runtime.hostPermissions.set(value);
    }
  }

  @Input()
  set tenant(value: { id?: string } | null | undefined) {
    if (isValidWorkingContextId(value?.id)) {
      this.runtime.tenantId.set(value!.id!);
      this.workingContext.refreshContext();
    }
  }

  @Input()
  set user(value: { id?: string } | null | undefined) {
    if (isValidWorkingContextId(value?.id)) {
      this.runtime.userId.set(value!.id!);
      this.workingContext.refreshContext();
    }
  }

  @Input()
  set readonly(value: boolean | string) {
    const readOnly = value === true || value === 'true' || value === '1';
    this.runtime.readOnly.set(readOnly);
    this.host.nativeElement.classList.toggle('crm-readonly', readOnly);
  }

  @Input()
  set apiBaseUrl(value: string) {
    this.runtime.apiBaseUrl.set((value ?? '').replace(/\/$/, ''));
  }

  private applyHostRoute(value: string, fromBrowser = false): void {
    const normalized = normalizeCrmRoute(value);
    const target = normalized.target;
    this.hostRoute = target;
    this.hostRouteApplied = false;
    this.runtime.screenKey.set(crmScreenFromUrl(target));
    if (isCrmRootRoute(value) && !fromBrowser) {
      // BUG-818: on the bare module root/alias the Core URL still has no
      // screen segment. Emit the canonical `/home` route with replace before
      // mounting the embedded screen; the Core then re-creates the host at
      // `/home` and only that instance mounts the home screen once.
      this.hostRouteApplied = true;
      this.browserSyncPending = false;
      this.defaultRedirectReplace = false;
      const { path, query } = splitRouteQuery(target);
      this.emitRoutePayload(path || DEFAULT_ROUTE, query, 'replace');
      return;
    }
    if (this.router.url !== target) {
      this.browserSyncPending = fromBrowser;
      this.defaultRedirectReplace = normalized.canonicalized && !fromBrowser;
      this.navigate(target);
    } else {
      this.hostRouteApplied = true;
      this.defaultRedirectReplace = false;
      if (fromBrowser) {
        this.browserSyncPending = false;
      }
    }
  }

  /** Mirrors a browser Back/Forward URL into the embedded in-memory router. */
  private syncFromBrowserLocation(): void {
    if (typeof window === 'undefined') {
      return;
    }
    const pathname = window.location.pathname || '';
    const bases = [SETTINGS_PREFIX, HOST_PREFIX];
    for (const base of bases) {
      if (pathname === base || pathname.startsWith(`${base}/`)) {
        const subPath = pathname.slice(base.length) || '/';
        this.applyHostRoute(`${subPath}${window.location.search || ''}`, true);
        return;
      }
    }
  }

  constructor() {
    this.workingContext.refreshContext();
    this.router.events
      .pipe(
        filter((event): event is NavigationEnd => event instanceof NavigationEnd),
        takeUntilDestroyed(),
      )
      .subscribe((event) => {
        const url = event.urlAfterRedirects;
        this.currentUrl.set(url);
        this.shellToast.set('');
        if (!this.hostRouteApplied && this.hostRoute && this.hostRoute !== '/') {
          if (url !== this.hostRoute) {
            this.navigate(this.hostRoute);
            return;
          }
          this.hostRouteApplied = true;
        }
        if (this.browserSyncPending) {
          this.browserSyncPending = false;
          return;
        }
        this.emitRoute(url);
      });
  }

  ngAfterViewInit(): void {
    window.addEventListener('resize', this.resizeHandler);
    window.addEventListener('popstate', this.browserPopStateHandler);
    this.workingContext.ensureOptions();
    setTimeout(() => {
      this.emitResize();
      if (!this.hostRoute) {
        this.hostRoute = DEFAULT_ROUTE;
        this.hostRouteApplied = true;
        if (this.router.url === '/' || this.router.url === '') {
          this.navigation.markNext('replace');
          this.defaultRedirectReplace = true;
          void this.router.navigateByUrl(DEFAULT_ROUTE).catch(() => undefined);
        }
        return;
      }
      if (this.hostRouteApplied && !this.initialRouteEmitted) {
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
    if (!(CRM_SCREEN_KEYS as readonly string[]).includes(screenKey)) {
      return;
    }
    const currentUrl = this.router.url;
    const queryIndex = currentUrl.indexOf('?');
    const currentQuery = new URLSearchParams(queryIndex >= 0 ? currentUrl.slice(queryIndex + 1) : '');
    const params = new URLSearchParams();
    for (const key of ['branch', 'pipelineId']) {
      const value = currentQuery.get(key);
      if (value) {
        params.set(key, value);
      }
    }
    const search = params.toString();
    const target = `/${screenKey}${search ? `?${search}` : ''}`;
    if (currentUrl === target) {
      return;
    }
    void this.router.navigateByUrl(target).catch(() => undefined);
  }

  /** Context bar: updates the remembered context and the URL query params. */
  onBranchChange(branchId: string): void {
    this.workingContext.setContext({ branch_id: branchId || null });
    this.patchUrlContext({ branch: branchId || null });
  }

  onPipelineChange(pipelineId: string): void {
    this.workingContext.setContext({ pipeline_id: pipelineId || null });
    this.patchUrlContext({ pipelineId: pipelineId || null });
  }

  onForgetContext(): void {
    this.workingContext.forgetContext();
    this.patchUrlContext({ branch: null, pipelineId: null }, true);
  }

  /* --------------------- global stacked drawers (O/P) -------------------- */

  onShellAuditTabChange(tab: string): void {
    if (!AUDIT_TABS.includes(tab)) {
      return;
    }
    this.patchShellQuery({ auditTab: tab }, true);
  }

  onShellSubDrawerClosed(): void {
    const direct = this.shellDrawer() === 'audit' || this.shellDrawer() === 'doc-output';
    const patch: Record<string, string | null> = {
      subDrawer: null,
      entity: null,
      auditTab: null,
      templateId: null,
      format: null,
    };
    if (direct) {
      patch['drawer'] = null;
      patch['id'] = null;
      patch['tab'] = null;
      patch['step'] = null;
    }
    this.patchShellQuery(patch, true);
  }

  onShellNotified(event: { messageKey: string; params?: Record<string, unknown> }): void {
    this.shellToast.set(this.i18n.t(event.messageKey, event.params ?? {}));
  }

  dismissShellToast(): void {
    this.shellToast.set('');
  }

  private patchShellQuery(patch: Record<string, string | null>, replace = true): void {
    const currentUrl = this.router.url || '/';
    const queryIndex = currentUrl.indexOf('?');
    const path = queryIndex >= 0 ? currentUrl.slice(0, queryIndex) : currentUrl;
    const params = new URLSearchParams(queryIndex >= 0 ? currentUrl.slice(queryIndex + 1) : '');
    for (const [key, value] of Object.entries(patch)) {
      if (value === null || value === undefined || value === '') {
        params.delete(key);
      } else {
        params.set(key, value);
      }
    }
    const search = params.toString();
    const target = `${path}${search ? `?${search}` : ''}`;
    if (target === currentUrl) {
      return;
    }
    if (replace) {
      this.navigation.markNext('replace');
    }
    void this.router.navigateByUrl(target, { replaceUrl: replace }).catch(() => this.navigation.clear());
  }

  private patchUrlContext(patch: { branch?: string | null; pipelineId?: string | null }, replace = false): void {
    const currentUrl = this.router.url || '/';
    const queryIndex = currentUrl.indexOf('?');
    const path = queryIndex >= 0 ? currentUrl.slice(0, queryIndex) : currentUrl;
    const params = new URLSearchParams(queryIndex >= 0 ? currentUrl.slice(queryIndex + 1) : '');
    for (const [key, value] of Object.entries(patch)) {
      if (value === null || value === undefined || value === '') {
        params.delete(key);
      } else {
        params.set(key, value);
      }
    }
    const search = params.toString();
    const target = `${path}${search ? `?${search}` : ''}`;
    if (target === currentUrl) {
      return;
    }
    if (replace) {
      this.navigation.markNext('replace');
    }
    void this.router.navigateByUrl(target, { replaceUrl: replace }).catch(() => this.navigation.clear());
  }

  private navigate(path: string): void {
    if (this.navigating) {
      this.browserSyncPending = false;
      return;
    }
    this.navigating = true;
    this.router
      .navigateByUrl(path)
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
    const { path, query } = splitRouteQuery(url);
    let history = this.navigation.consume();
    if (this.defaultRedirectReplace) {
      history = 'replace';
      this.defaultRedirectReplace = false;
    }
    this.emitRoutePayload(path, query, history);
  }

  private emitRoutePayload(
    path: string,
    query: Record<string, string>,
    history: 'push' | 'replace',
  ): void {
    this.initialRouteEmitted = true;
    const hostElement = this.host.nativeElement as HTMLElement & { moduleKey?: string };
    emitModuleRouteChange(hostElement, {
      moduleKey: hostElement.moduleKey ?? 'crm',
      path: path.startsWith('/') ? path : `/${path}`,
      query,
      source: 'web-component',
      history,
    });
  }

  private emitResize(): void {
    const height = Math.max(document.documentElement.scrollHeight, document.body.scrollHeight);
    this.host.nativeElement.dispatchEvent(
      new CustomEvent('op:resize', {
        bubbles: true,
        composed: true,
        detail: { height },
      }),
    );
  }
}
