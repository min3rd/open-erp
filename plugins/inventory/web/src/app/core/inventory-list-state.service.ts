import { DestroyRef, Injectable, inject, signal } from '@angular/core';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { ActivatedRoute, Router } from '@angular/router';

export type StatePatchValue = string | number | boolean | null | undefined;

/** Legacy/alias URL params accepted on read (normalized to the canonical key). */
const PARAM_ALIASES: Record<string, string> = {
  bo: 'parent',
  line_size: 'lineSize',
  line_page: 'linePage',
  'line-size': 'lineSize',
  'line-page': 'linePage',
  lineSize: 'lineSize',
  linePage: 'linePage',
};

/**
 * Route-driven list state for every inventory screen.
 *
 * Filter/sort/page/drawer and column preferences are read from query params on
 * F5/deep-link/Back-Forward and written back through the Router (two-way sync).
 * Column order/hidden are additionally persisted to localStorage so a fresh
 * URL without `order`/`hidden` still restores the user's layout.
 */
@Injectable()
export class InventoryListStateService {
  private route = inject(ActivatedRoute);
  private router = inject(Router);
  private destroyRef = inject(DestroyRef);

  readonly params = signal<Record<string, string>>({});
  private storageKey = 'inventory';
  private bound = false;

  bind(storageKey: string): void {
    if (this.bound) {
      return;
    }
    this.bound = true;
    this.storageKey = storageKey;
    this.route.queryParamMap
      .pipe(takeUntilDestroyed(this.destroyRef))
      .subscribe((query) => {
        const next: Record<string, string> = {};
        for (const key of query.keys) {
          const value = query.get(key);
          if (value !== null) {
            next[key] = value;
          }
        }
        // Normalize aliases without dropping the canonical value.
        for (const [alias, canonical] of Object.entries(PARAM_ALIASES)) {
          if (alias === canonical) {
            continue;
          }
          if (next[alias] !== undefined && next[canonical] === undefined) {
            next[canonical] = next[alias];
          }
        }
        this.params.set(next);
      });
  }

  get(key: string, fallback = ''): string {
    const params = this.params();
    if (params[key] !== undefined) {
      return params[key];
    }
    for (const [alias, canonical] of Object.entries(PARAM_ALIASES)) {
      if (canonical === key && params[alias] !== undefined) {
        return params[alias];
      }
    }
    return fallback;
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
  patch(patch: Record<string, StatePatchValue>, replace = false): void {
    const queryParams: Record<string, string | null> = {};
    for (const [key, value] of Object.entries(patch)) {
      if (value === null || value === undefined || value === '') {
        queryParams[key] = null;
      } else {
        queryParams[key] = String(value);
      }
    }
    if (!Object.keys(queryParams).length) {
      return;
    }
    void this.router.navigate([], {
      relativeTo: this.route,
      queryParams,
      queryParamsHandling: 'merge',
      replaceUrl: replace,
    });
  }

  /** Column order: URL `order` wins, then localStorage, then caller defaults. */
  columnOrder(defaults: string[]): string[] {
    const fromUrl = this.readPreference('order');
    return fromUrl.length ? fromUrl : defaults;
  }

  hiddenColumns(): string[] {
    return this.readPreference('hidden');
  }

  setColumnOrder(keys: string[]): void {
    this.persistPreference('order', keys);
    this.patch({ order: keys.join(',') || null });
  }

  setHiddenColumns(keys: string[]): void {
    this.persistPreference('hidden', keys);
    this.patch({ hidden: keys.join(',') || null });
  }

  resetColumns(defaults: string[]): void {
    this.persistPreference('order', defaults);
    this.persistPreference('hidden', []);
    this.patch({ order: null, hidden: null });
  }

  private readPreference(field: 'order' | 'hidden'): string[] {
    const fromUrl = this.get(field);
    if (fromUrl) {
      return fromUrl.split(',').filter((key) => key.length > 0);
    }
    try {
      const stored = localStorage.getItem(`${this.storageKey}-${field}`);
      if (!stored) {
        return [];
      }
      const parsed: unknown = JSON.parse(stored);
      return Array.isArray(parsed) ? parsed.filter((item): item is string => typeof item === 'string') : [];
    } catch {
      return [];
    }
  }

  private persistPreference(field: 'order' | 'hidden', keys: string[]): void {
    try {
      localStorage.setItem(`${this.storageKey}-${field}`, JSON.stringify(keys));
    } catch {
      /* storage disabled — URL still carries the state */
    }
  }
}
