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
  PluginContext,
  PluginNotifyPayload,
  PluginRouteChangePayload,
} from '../plugin-host.model';
import { PluginHostService } from '../plugin-host.service';
import { appendPluginShadowBaseStyle, copyPluginThemeTokens } from '../plugin-theme-tokens';

interface RemoteContainer {
  init(sharedScope: Record<string, unknown>): Promise<void> | void;
  get(module: string): Promise<() => unknown>;
}

interface RemoteInstance {
  mount?(target: HTMLElement, context: PluginContext): void | Promise<void>;
  unmount?(): void;
  navigate?(path: string): void;
}

@Component({
  selector: 'app-plugin-module-federation-loader',
  standalone: true,
  imports: [CommonModule],
  templateUrl: './module-federation-loader.component.html',
})
export class PluginModuleFederationLoaderComponent implements AfterViewInit, OnDestroy {
  private static loadedScripts = new Set<string>();
  private static loadingScripts = new Map<string, Promise<void>>();
  private static initialized = new Map<string, Promise<void>>();
  private hostService = inject(PluginHostService);

  entry = input.required<string>();
  pluginKey = input.required<string>();
  exposedModule = input<string>('./mount');
  context = input<PluginContext | null>(null);
  route = input<string>('');
  /** `shadow` mounts the remote into an Open Shadow DOM wrapper. */
  isolation = input<'shadow' | 'light'>('light');
  /** Feature flag: false forces Light DOM for rollback. */
  shadowDomEnabled = input<boolean>(true);
  /** Host-provided shared singleton scope; can be disabled for legacy remotes. */
  sharedRuntimeEnabled = input<boolean>(true);
  /** Plugin-declared framework requirements, e.g. `{ '@angular/core': '^22.0.0' }`. */
  requiredVersions = input<Record<string, string>>({});
  /** Stable root id for the mounted wrapper. */
  hostId = input<string>('');
  failed = output<string>();
  routeChange = output<PluginRouteChangePayload>();
  notify = output<PluginNotifyPayload>();
  resized = output<number>();

  private host = viewChild.required<ElementRef<HTMLElement>>('host');
  private mounted: RemoteInstance | null = null;
  private wrapper: HTMLElement | null = null;
  private shadowRoot: ShadowRoot | null = null;

  constructor() {
    effect(() => {
      const route = this.route();
      if (this.mounted && route) {
        this.mounted.navigate?.(route);
      }
    });
  }

  async ngAfterViewInit(): Promise<void> {
    try {
      await this.loadRemoteEntry(this.entry());
      const container = (window as unknown as Record<string, RemoteContainer>)[this.scopeName()];
      if (!container) {
        this.failed.emit('PLUGIN_HOST_RENDER_ERROR');
        return;
      }
      const scope = await this.initializeContainer(container);
      if (!scope) {
        return;
      }
      const factory = await container.get(this.exposedModule());
      const instance = factory() as RemoteInstance | undefined;
      if (!instance || typeof instance.mount !== 'function') {
        this.failed.emit('PLUGIN_HOST_RENDER_ERROR');
        return;
      }
      const target = this.mountTarget();
      await instance.mount(target, this.buildContext());
      this.mounted = instance;
      if (this.route()) {
        instance.navigate?.(this.route());
      }
    } catch {
      this.failed.emit('PLUGIN_HOST_RENDER_ERROR');
    }
  }

  ngOnDestroy(): void {
    this.mounted?.unmount?.();
    this.mounted = null;
    this.wrapper?.remove();
    this.wrapper = null;
    if (this.shadowRoot) {
      this.shadowRoot.innerHTML = '';
      this.shadowRoot = null;
    }
  }

  private async initializeContainer(container: RemoteContainer): Promise<boolean> {
    const key = this.scopeName();
    // Lazy import keeps the shared-runtime descriptors and their framework
    // chunks out of the initial host bundle; only an MF plugin pays for them.
    const { PluginSharedRuntimeService } = await import('../plugin-shared-runtime.service');
    const sharedRuntime = new PluginSharedRuntimeService();
    const cached = PluginModuleFederationLoaderComponent.initialized.get(key);
    if (cached) {
      await cached;
      return true;
    }
    const sharedRuntimeEnabled = this.sharedRuntimeEnabled() && this.hostService.sharedRuntimeEnabled();
    const sharedScope: Record<string, unknown> = sharedRuntimeEnabled
      ? sharedRuntime.negotiate(this.requiredVersions()).scope
      : {};
    if (sharedRuntimeEnabled) {
      const negotiation = sharedRuntime.negotiate(this.requiredVersions());
      if (!negotiation.ok) {
        console.warn('[plugin-host] shared runtime major mismatch', {
          plugin: this.pluginKey(),
          rejected: negotiation.rejected,
          hostMajor: sharedRuntime.hostMajor,
        });
        this.failed.emit('PLUGIN_RUNTIME_VERSION_MISMATCH');
        return false;
      }
    }
    const request = Promise.resolve(container.init(sharedScope)).catch((error) => {
      PluginModuleFederationLoaderComponent.initialized.delete(key);
      throw error;
    });
    PluginModuleFederationLoaderComponent.initialized.set(key, request);
    try {
      await request;
      return true;
    } catch {
      if (!sharedRuntimeEnabled) {
        this.failed.emit('PLUGIN_HOST_RENDER_ERROR');
        return false;
      }
      // A remote built without the share-scope contract may still accept the
      // empty legacy scope; degrade explicitly instead of crashing the slot.
      try {
        await container.init({});
        return true;
      } catch {
        this.failed.emit('PLUGIN_RUNTIME_VERSION_MISMATCH');
        return false;
      }
    }
  }

  private mountTarget(): HTMLElement {
    const container = this.host().nativeElement;
    const wrapper = document.createElement('div');
    wrapper.id = this.hostId().trim() || `${this.pluginKey()}-root`;
    wrapper.style.display = 'block';
    wrapper.style.width = '100%';
    wrapper.style.height = '100%';
    this.wrapper = wrapper;
    const isolation = this.isolation() === 'shadow'
      && this.shadowDomEnabled()
      && this.hostService.shadowDomEnabled()
      ? 'shadow'
      : 'light';
    container.dataset['pluginIsolation'] = isolation;
    if (isolation === 'shadow') {
      this.shadowRoot = container.shadowRoot ?? container.attachShadow({ mode: 'open' });
      this.shadowRoot.innerHTML = '';
      appendPluginShadowBaseStyle(this.shadowRoot);
      copyPluginThemeTokens(wrapper);
      this.shadowRoot.appendChild(wrapper);
    } else {
      container.appendChild(wrapper);
    }
    return wrapper;
  }

  private buildContext(): PluginContext {
    const context = this.context();
    return {
      ...(context ?? {
        theme: 'light',
        language: 'vi',
        direction: 'ltr',
        tenant: null,
        user: null,
        permissions: [],
        apiBaseUrl: '',
      }),
      navigate: (path: string) => this.routeChange.emit({
        version: 2,
        pluginKey: this.pluginKey(),
        path,
        source: 'module-federation',
        history: 'push',
      }),
      notify: (payload: PluginNotifyPayload) => this.notify.emit(payload),
      resize: () => this.resized.emit(this.host().nativeElement.scrollHeight),
    };
  }

  private scopeName(): string {
    return this.pluginKey().replace(/[^a-zA-Z0-9_]/g, '_');
  }

  private async loadRemoteEntry(entry: string): Promise<void> {
    const entryKey = this.hostService.runtimeEntryUrl(entry);
    if (PluginModuleFederationLoaderComponent.loadedScripts.has(entryKey)) {
      return Promise.resolve();
    }
    const existing = PluginModuleFederationLoaderComponent.loadingScripts.get(entryKey);
    if (existing) {
      return existing;
    }
    const url = await this.hostService.runtimeUrlWithToken(entry, this.pluginKey());
    const request = new Promise<void>((resolve, reject) => {
      const script = document.createElement('script');
      script.src = url;
      script.onload = () => {
        PluginModuleFederationLoaderComponent.loadedScripts.add(entryKey);
        resolve();
      };
      script.onerror = () => reject(new Error(`Failed to load module federation remote: ${url}`));
      document.head.appendChild(script);
    }).finally(() => {
      PluginModuleFederationLoaderComponent.loadingScripts.delete(entryKey);
    });
    PluginModuleFederationLoaderComponent.loadingScripts.set(entryKey, request);
    return request;
  }
}
