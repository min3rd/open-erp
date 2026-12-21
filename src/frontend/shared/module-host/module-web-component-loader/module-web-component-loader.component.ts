import { CommonModule } from '@angular/common';
import {
  AfterViewInit,
  Component,
  ElementRef,
  OnDestroy,
  effect,
  inject,
  input,
  output,
  viewChild,
} from '@angular/core';
import {
  ModuleContext,
  ModuleNotifyPayload,
  ModuleRouteChangePayload,
} from '../module-host.model';
import { ModuleHostService } from '../module-host.service';
import { versionModuleAssetUrl } from '../module-build-token';
import { appendModuleShadowBaseStyle, copyModuleThemeTokens } from '../module-theme-tokens';

@Component({
  selector: 'app-module-web-component-loader',
  standalone: true,
  imports: [CommonModule],
  host: { class: 'flex min-h-0 min-w-0 flex-1 flex-col overflow-hidden' },
  templateUrl: './module-web-component-loader.component.html',
})
export class ModuleWebComponentLoaderComponent implements AfterViewInit, OnDestroy {
  private static loadedScripts = new Set<string>();
  private static loadingScripts = new Map<string, Promise<void>>();
  private static loadedStyles = new Set<string>();
  private hostService = inject(ModuleHostService);

  entry = input.required<string>();
  moduleKey = input.required<string>();
  tagName = input<string>('');
  context = input<ModuleContext | null>(null);
  /** `shadow` mounts an Open Shadow DOM; `light` keeps the legacy mount. */
  isolation = input<'shadow' | 'light'>('light');
  /** Feature flag: false forces Light DOM for rollback without changing modules. */
  shadowDomEnabled = input<boolean>(true);
  /** Stable root id; defaults to `<moduleKey>-root`. */
  hostId = input<string>('');
  route = input<string>('');
  failed = output<string>();
  routeChange = output<ModuleRouteChangePayload>();
  navigate = output<string>();
  notify = output<ModuleNotifyPayload>();
  resized = output<number>();

  private host = viewChild.required<ElementRef<HTMLElement>>('host');
  private mounted: HTMLElement | null = null;
  private shadowRoot: ShadowRoot | null = null;
  private readonly listeners: Array<[string, EventListener]> = [];

  constructor() {
    effect(() => {
      const route = this.route();
      if (this.mounted && route !== undefined && route !== null) {
        (this.mounted as unknown as { route?: string }).route = route;
      }
    });

    effect(() => {
      const context = this.context();
      if (this.mounted && context) {
        this.applyProperties(this.mounted);
        this.applyThemeTokens(this.mounted);
      }
    });
  }

  async ngAfterViewInit(): Promise<void> {
    try {
      const entry = this.entry();
      const scriptUrl = this.hostService.entryUrl(entry);
      if (!ModuleWebComponentLoaderComponent.loadedScripts.has(scriptUrl)) {
        await withTimeout(this.loadScript(scriptUrl, scriptUrl), 10_000);
        ModuleWebComponentLoaderComponent.loadedScripts.add(scriptUrl);
      }
      const tag = this.tagName() || `op-${this.moduleKey()}-app`;
      await withTimeout(customElements.whenDefined(tag), 5_000).catch(() => {
        throw new Error(`Module custom element was not defined: ${tag}`);
      });
      if (!customElements.get(tag)) {
        this.failed.emit('MODULE_HOST_RENDER_ERROR');
        return;
      }
      const element = document.createElement(tag);
      element.id = this.stableHostId();
      element.style.display = 'block';
      element.style.height = '100%';
      element.style.width = '100%';
      element.style.minHeight = '0';
      element.style.flex = '1 1 0%';
      this.applyProperties(element);
      this.bindEvents(element);

      const container = this.host().nativeElement;
      const isolation = this.effectiveIsolation();
      container.dataset['moduleIsolation'] = isolation;
      if (isolation === 'shadow') {
        this.shadowRoot = container.shadowRoot ?? container.attachShadow({ mode: 'open' });
        this.shadowRoot.innerHTML = '';
        this.appendShadowBaseStyle(this.shadowRoot);
        this.applyThemeTokens(element);
        this.shadowRoot.appendChild(element);
      } else {
        container.appendChild(element);
      }
      this.mounted = element;

      try {
        await this.loadModuleStyles(entry, this.shadowRoot);
      } catch {
        // Styles are best-effort: a failed stylesheet must not unmount the UI.
      }
    } catch {
      this.failed.emit('MODULE_HOST_RENDER_ERROR');
    }
  }

  ngOnDestroy(): void {
    for (const [name, listener] of this.listeners) {
      this.mounted?.removeEventListener(name, listener);
    }
    this.listeners.length = 0;
    this.mounted?.remove();
    this.mounted = null;
    if (this.shadowRoot) {
      this.shadowRoot.innerHTML = '';
      this.shadowRoot = null;
    }
  }

  private effectiveIsolation(): 'shadow' | 'light' {
    return this.isolation() === 'shadow'
      && this.shadowDomEnabled()
      && this.hostService.shadowDomEnabled()
      ? 'shadow'
      : 'light';
  }

  private stableHostId(): string {
    const explicit = this.hostId().trim();
    if (explicit) {
      return explicit;
    }
    return `${this.moduleKey()}-root`;
  }

  private applyProperties(element: HTMLElement): void {
    const context = this.context();
    const target = element as unknown as Record<string, unknown>;
    target['moduleKey'] = this.moduleKey();
    target['context'] = context;
    target['route'] = this.route();
    if (context) {
      target['theme'] = context.theme;
      target['language'] = context.language;
      target['direction'] = context.direction;
      target['tenant'] = context.tenant;
      target['user'] = context.user;
      target['permissions'] = context.permissions;
      target['apiBaseUrl'] = context.apiBaseUrl;
      if (context.token) {
        target['token'] = context.token;
        target['publicToken'] = context.token;
      }
    }
  }

  /**
   * Open Shadow DOM inherits custom properties from its host, but the module
   * stylesheet may be loaded before the host repaints after a theme switch.
   * Copying the live `--op-*` tokens onto the mounted element makes the theme
   * deterministic for both themes and stacked drawers.
   */
  private applyThemeTokens(element: HTMLElement): void {
    if (!this.shadowRoot) {
      return;
    }
    copyModuleThemeTokens(element);
  }

  private appendShadowBaseStyle(root: ShadowRoot): void {
    appendModuleShadowBaseStyle(root);
  }

  private bindEvents(element: HTMLElement): void {
    this.listen('op:route-change', (event) => {
      const detail = (event as CustomEvent<unknown>).detail;
      if (detail && typeof detail === 'object' && typeof (detail as { path?: unknown }).path === 'string') {
        this.routeChange.emit(detail as ModuleRouteChangePayload);
      }
    }, element);
    this.listen('op:navigate', (event) => {
      const detail = (event as CustomEvent<unknown>).detail;
      const path = (detail as { path?: string } | undefined)?.path;
      if (path) {
        this.navigate.emit(path);
      }
    }, element);
    this.listen('op:notify', (event) => {
      const detail = (event as CustomEvent<ModuleNotifyPayload>).detail;
      if (detail?.code) {
        this.notify.emit(detail);
      }
    }, element);
    this.listen('op:resize', (event) => {
      const height = Number((event as CustomEvent<{ height?: number }>).detail?.height);
      if (Number.isFinite(height) && height > 0) {
        this.resized.emit(height);
      }
    }, element);
  }

  private listen(name: string, handler: EventListener, element: HTMLElement): void {
    element.addEventListener(name, handler);
    this.listeners.push([name, handler]);
  }

  /** Angular emits the module Tailwind entry beside `main.js`. */
  private async loadModuleStyles(
    entry: string,
    shadowRoot: ShadowRoot | null,
  ): Promise<void> {
    const queryIndex = entry.indexOf('?');
    const cleanEntry = queryIndex >= 0 ? entry.slice(0, queryIndex) : entry;
    const slash = cleanEntry.lastIndexOf('/');
    if (slash < 0) {
      return;
    }
    const stylesEntry = `${cleanEntry.slice(0, slash + 1)}styles.css`;
    // BUG-789: version un-hashed module styles with the build token so browsers
    // holding an older cached stylesheet URL fetch the new build.
    const stylesKey = versionModuleAssetUrl(this.hostService.entryUrl(stylesEntry));
    if (!shadowRoot && ModuleWebComponentLoaderComponent.loadedStyles.has(stylesKey)) {
      return;
    }
    const loaded = await this.appendStylesheet(stylesKey, shadowRoot ?? document.head);
    if (loaded && !shadowRoot) {
      ModuleWebComponentLoaderComponent.loadedStyles.add(stylesKey);
    }
  }

  private appendStylesheet(url: string, target: ParentNode): Promise<boolean> {
    return new Promise<boolean>((resolve) => {
      const link = document.createElement('link');
      link.rel = 'stylesheet';
      link.href = url;
      link.setAttribute('data-op-module-style', '');
      let settled = false;
      const timer = setTimeout(() => done(false), 5_000);
      const done = (ok: boolean) => {
        if (settled) {
          return;
        }
        settled = true;
        clearTimeout(timer);
        link.onload = null;
        link.onerror = null;
        if (!ok) {
          link.remove();
        }
        resolve(ok);
      };
      link.onload = () => done(true);
      link.onerror = () => done(false);
      target.appendChild(link);
    });
  }

  private loadScript(scriptKey: string, url: string): Promise<void> {
    // The module entry may bootstrap Angular asynchronously; the caller waits
    // for `customElements.whenDefined` before mounting.
    const existing = ModuleWebComponentLoaderComponent.loadingScripts.get(scriptKey);
    if (existing) {
      return existing;
    }
    const request = new Promise<void>((resolve, reject) => {
      const script = document.createElement('script');
      script.type = 'module';
      script.src = url;
      script.onload = () => resolve();
      script.onerror = () => reject(new Error(`Failed to load module web component: ${url}`));
      document.head.appendChild(script);
    }).finally(() => {
      ModuleWebComponentLoaderComponent.loadingScripts.delete(scriptKey);
    });
    ModuleWebComponentLoaderComponent.loadingScripts.set(scriptKey, request);
    return request;
  }
}

function withTimeout<T>(promise: Promise<T>, ms: number): Promise<T> {
  return new Promise<T>((resolve, reject) => {
    const timer = setTimeout(() => reject(new Error('Module element registration timed out')), ms);
    promise.then(
      (value) => {
        clearTimeout(timer);
        resolve(value);
      },
      (error) => {
        clearTimeout(timer);
        reject(error);
      },
    );
  });
}
