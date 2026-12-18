import { HttpClient } from '@angular/common/http';
import { Injectable, computed, inject, signal } from '@angular/core';
import { firstValueFrom } from 'rxjs';
import { ApiResponse } from '../models';
import { I18nService } from '../i18n/i18n.service';
import { API_BASE_URL } from '../services/api.service';
import { TraceContextService } from '../services/trace-context.service';
import { ModuleFeatureFlag, readModuleFeatureFlag } from './module-feature-flags';
import {
  ModuleHostScreen,
  ModuleHostSlot,
  ModuleUiManifest,
} from './module-host.model';
import { ModulePlatform } from './module-key';

const MANIFEST_PATH = '/api/v1/modules/ui-manifest';
const MOBILE_BREAKPOINT = 768;

const EMPTY_MANIFEST: ModuleUiManifest = {
  contract_version: '1.0',
  modules: [],
  screens: [],
  slots: [],
};

@Injectable({ providedIn: 'root' })
export class ModuleHostService {
  private http = inject(HttpClient);
  private i18n = inject(I18nService);
  private trace = inject(TraceContextService);
  /** Empty when the host proxies `/api` on the same origin (web); absolute on mobile. */
  private apiBaseUrl = (inject(API_BASE_URL) ?? '').replace(/\/$/, '');

  private manifestSignal = signal<ModuleUiManifest | null>(null);
  private loadingSignal = signal<boolean>(false);
  private errorSignal = signal<string | null>(null);
  private manifestRequest: Promise<ModuleUiManifest | null> | null = null;

  readonly manifest = this.manifestSignal.asReadonly();
  readonly modules = computed(() => this.manifestSignal()?.modules ?? []);
  readonly screens = computed(() => this.manifestSignal()?.screens ?? []);
  readonly slots = computed(() => this.manifestSignal()?.slots ?? []);
  readonly loading = this.loadingSignal.asReadonly();
  readonly error = this.errorSignal.asReadonly();

  slot(slotCode: string): ModuleHostSlot | null {
    return this.slots().find((slot) => slot.slot_code === slotCode) ?? null;
  }

  /**
   * Screens of one module, optionally filtered to those matching the current
   * Core URL (longest route first).
   */
  screensForRoute(moduleKey: string, path?: string): ModuleHostScreen[] {
    const screens = this.screens().filter((screen) => screen.module_key === moduleKey);
    if (!path) {
      return screens;
    }
    return screens
      .filter((screen) => this.routeMatches(screen.route ?? '', path))
      .sort((left, right) => (right.route?.length ?? 0) - (left.route?.length ?? 0));
  }

  async loadManifest(force = false): Promise<ModuleUiManifest | null> {
    if (!force && this.manifestSignal()) {
      return this.manifestSignal();
    }
    if (!force && this.manifestRequest) {
      return this.manifestRequest;
    }
    this.loadingSignal.set(true);
    this.errorSignal.set(null);
    this.manifestRequest = this.fetchManifest();
    const manifest = await this.manifestRequest;
    this.manifestRequest = null;
    return manifest;
  }

  /** Reloads the tenant/permission-filtered manifest (call after a module toggle). */
  async refreshManifest(force = true): Promise<ModuleUiManifest | null> {
    return this.loadManifest(force);
  }

  /**
   * Returns the same-origin static bundle URL (e.g. `/modules/<key>/main.js`).
   * Never prefixes a gateway or appends a token.
   */
  entryUrl(entry: string): string {
    if (!entry) {
      return entry;
    }
    if (entry.startsWith('/modules/')) {
      return entry;
    }
    if (entry.startsWith('modules/')) {
      return `/${entry}`;
    }
    return entry;
  }

  /**
   * Runtime feature flag with a localStorage override:
   * `openerp.feature.shadowDom=off` and `openerp.feature.sharedRuntime=off`
   * roll back to Light DOM / legacy shared runtime without a deploy.
   */
  featureFlag(name: ModuleFeatureFlag, fallback = true): boolean {
    return readModuleFeatureFlag(name, fallback);
  }

  shadowDomEnabled(): boolean {
    return this.featureFlag('shadowDom', true);
  }

  sharedRuntimeEnabled(): boolean {
    return this.featureFlag('sharedRuntime', true);
  }

  themeMode(): string {
    return document.documentElement.classList.contains('dark') ? 'dark' : 'light';
  }

  language(): string {
    return this.i18n.currentLang();
  }

  private async fetchManifest(): Promise<ModuleUiManifest | null> {
    try {
      const platform = this.currentPlatform();
      const query = platform ? `?platform=${platform}` : '';
      const url = `${this.apiBaseUrl}${MANIFEST_PATH}${query}`;
      const response = await firstValueFrom(
        this.http.get<ApiResponse<ModuleUiManifest>>(url, {
          headers: this.trace.headersFor(url),
        })
      );
      const manifest = response?.data ?? EMPTY_MANIFEST;
      this.manifestSignal.set({
        contract_version: manifest.contract_version ?? '1.0',
        modules: manifest.modules ?? [],
        screens: manifest.screens ?? [],
        slots: manifest.slots ?? [],
      });
      return this.manifestSignal();
    } catch {
      this.errorSignal.set('MODULE_HOST_UNAVAILABLE');
      return null;
    } finally {
      this.loadingSignal.set(false);
    }
  }

  private currentPlatform(): ModulePlatform | null {
    if (typeof window === 'undefined' || typeof window.innerWidth !== 'number') {
      return null;
    }
    return window.innerWidth < MOBILE_BREAKPOINT ? 'mobile' : 'desktop';
  }

  private routeMatches(route: string, path: string): boolean {
    if (!route) {
      return false;
    }
    const candidates = new Set<string>([route]);
    if (route.startsWith('/apps/')) {
      candidates.add(`/settings${route}`);
    }
    for (const candidate of candidates) {
      const clean = candidate.replace(/\/$/, '');
      if (path === clean || path.startsWith(`${clean}/`)) {
        return true;
      }
    }
    return false;
  }
}
