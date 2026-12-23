import { DestroyRef, Injectable, inject, signal } from '@angular/core';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { ActivatedRoute, ParamMap, Router } from '@angular/router';
import { CrmNavigationService } from './crm-navigation.service';

export type CrmStatePatchValue = string | number | boolean | null | undefined;
export type CrmStatePatch = Record<string, CrmStatePatchValue>;

export interface CrmListStateOptions {
  /** Called synchronously with the user patch and the resulting URL params. */
  onPatch?: (patch: CrmStatePatch, next: Record<string, string>) => void;
}

/**
 * Route-driven list state for CRM screens (DES-UI-S14-001 §2.3).
 * Filter/sort/page/size/columns/view/drawer are read from the URL and written
 * back through the Angular Router; F5/Back/Forward restore the same state.
 */
@Injectable()
export class CrmListStateService {
  private route = inject(ActivatedRoute);
  private router = inject(Router);
  private destroyRef = inject(DestroyRef);
  private navigation = inject(CrmNavigationService);

  readonly params = signal<Record<string, string>>({});
  private storageKey = 'crm';
  private bound = false;
  private onPatch?: (patch: CrmStatePatch, next: Record<string, string>) => void;

  bind(storageKey: string, options: CrmListStateOptions = {}): void {
    this.storageKey = storageKey;
    this.onPatch = options.onPatch;
    if (this.bound) {
      return;
    }
    this.bound = true;
    this.params.set(this.readQuery(this.route.snapshot.queryParamMap));
    this.route.queryParamMap
      .pipe(takeUntilDestroyed(this.destroyRef))
      .subscribe((query) => {
        this.params.set(this.readQuery(query));
      });
  }

  private readQuery(query: ParamMap): Record<string, string> {
    const next: Record<string, string> = {};
    for (const key of query.keys) {
      const value = query.get(key);
      if (value !== null) {
        next[key] = value;
      }
    }
    return next;
  }

  get(key: string, fallback = ''): string {
    const value = this.params()[key];
    return value !== undefined ? value : fallback;
  }

  getNumber(key: string, fallback: number): number {
    const raw = this.get(key);
    if (raw === '') {
      return fallback;
    }
    const value = Number(raw);
    return Number.isFinite(value) ? value : fallback;
  }

  getBool(key: string): boolean {
    return this.get(key) === 'true' || this.get(key) === '1';
  }

  has(key: string): boolean {
    return this.get(key) !== '';
  }

  /** Merge a patch into the URL (null/empty removes the param). */
  patch(patch: CrmStatePatch, replace = false): Promise<boolean> {
    const queryParams: Record<string, string | null> = {};
    const next: Record<string, string> = { ...this.params() };
    for (const [key, value] of Object.entries(patch)) {
      if (value === null || value === undefined || value === '') {
        queryParams[key] = null;
        delete next[key];
      } else {
        queryParams[key] = String(value);
        next[key] = String(value);
      }
    }
    if (!Object.keys(queryParams).length) {
      return Promise.resolve(true);
    }
    this.onPatch?.(patch, next);
    if (replace) {
      this.navigation.markNext('replace');
    }
    return this.router
      .navigate([], {
        relativeTo: this.route,
        queryParams,
        queryParamsHandling: 'merge',
        replaceUrl: replace,
      })
      .then((navigated) => {
        if (!navigated) {
          this.navigation.clear();
        }
        return navigated;
      })
      .catch(() => {
        this.navigation.clear();
        return false;
      });
  }

  private prefKey(): string {
    return `openerp.crm.pref.v1.${this.storageKey}`;
  }

  /**
   * Column order/visibility: URL `columns` (visible keys in order) wins, then
   * the scoped local preference, then the screen defaults.
   */
  readColumns(defaultKeys: string[]): { order: string[]; hidden: string[] } {
    const fromUrl = this.parseVisible(this.get('columns'), defaultKeys);
    if (fromUrl.length) {
      return this.toOrderHidden(defaultKeys, fromUrl);
    }
    try {
      const stored = localStorage.getItem(this.prefKey());
      if (!stored) {
        return { order: [...defaultKeys], hidden: [] };
      }
      const parsed = JSON.parse(stored) as { order?: unknown; hidden?: unknown };
      const orderRaw = Array.isArray(parsed?.order)
        ? parsed.order.filter((item): item is string => typeof item === 'string' && defaultKeys.includes(item))
        : [];
      const hiddenRaw = Array.isArray(parsed?.hidden)
        ? parsed.hidden.filter((item): item is string => typeof item === 'string' && defaultKeys.includes(item))
        : [];
      const order = [...new Set([...orderRaw, ...defaultKeys])];
      return { order, hidden: [...new Set(hiddenRaw)] };
    } catch {
      return { order: [...defaultKeys], hidden: [] };
    }
  }

  private parseVisible(raw: string, defaultKeys: string[]): string[] {
    if (!raw) {
      return [];
    }
    const keys = raw
      .split(',')
      .map((item) => item.trim())
      .filter((item) => item && defaultKeys.includes(item));
    return [...new Set(keys)];
  }

  private toOrderHidden(defaultKeys: string[], visible: string[]): { order: string[]; hidden: string[] } {
    const order = [...new Set([...visible, ...defaultKeys])];
    const hidden = defaultKeys.filter((key) => !visible.includes(key));
    return { order, hidden };
  }

  setColumns(order: string[], hidden: string[]): void {
    const visible = order.filter((key) => !hidden.includes(key));
    try {
      localStorage.setItem(this.prefKey(), JSON.stringify({ order, hidden }));
    } catch {
      /* storage disabled — URL still carries the state */
    }
    void this.patch({ columns: visible.length ? visible.join(',') : null }, true);
  }

  resetColumns(defaultKeys: string[]): void {
    try {
      localStorage.removeItem(this.prefKey());
    } catch {
      /* storage disabled */
    }
    void this.patch({ columns: defaultKeys.length ? defaultKeys.join(',') : null }, true);
  }
}
