import { Injectable, signal } from '@angular/core';

/**
 * Route-driven state for the plugin. Every tab/filter/drawer/step lives on the
 * URL; `navigate` mirrors the path into the Core browser URL through the
 * `op:route-change` custom event understood by the plugin host.
 */
@Injectable({ providedIn: 'root' })
export class DoctplRouteService {
  private host: HTMLElement | null = null;
  readonly path = signal('');

  attach(host: HTMLElement): void {
    this.host = host;
  }

  setFromHost(value: string | null | undefined): void {
    const next = (value ?? '').startsWith('/') ? (value as string) : `/${value ?? ''}`;
    this.path.set(next);
  }

  navigate(pathWithQuery: string): void {
    const raw = pathWithQuery.startsWith('/') ? pathWithQuery : `/${pathWithQuery}`;
    // A bare `?` tells the Core host that the query is intentionally empty;
    // otherwise it preserves the previous query (bookmark-boot fallback) and
    // hidden panels/filters would leak into the next screen.
    const next = raw.includes('?') ? raw : `${raw}?`;
    this.path.set(next);
    this.host?.dispatchEvent(new CustomEvent('op:route-change', { detail: { path: next } }));
  }

  /** Update only query params while keeping the current plugin path. */
  patchQuery(patch: Record<string, string | number | null | undefined>, basePath?: string): string {
    const current = basePath ?? this.path().split('?')[0] ?? '';
    const query = new URLSearchParams(this.queryString());
    for (const [key, value] of Object.entries(patch)) {
      if (value === null || value === undefined || `${value}` === '') {
        query.delete(key);
      } else {
        query.set(key, String(value));
      }
    }
    const queryString = query.toString();
    const next = `${current}${queryString ? `?${queryString}` : ''}`;
    this.navigate(next);
    return next;
  }

  queryString(): string {
    const index = this.path().indexOf('?');
    return index >= 0 ? this.path().slice(index + 1) : '';
  }

  query(): URLSearchParams {
    return new URLSearchParams(this.queryString());
  }

  get(key: string): string {
    return this.query().get(key) ?? '';
  }

  routePath(): string {
    return this.path().split('?')[0] || '/';
  }

  /** Base path without the Core plugin prefix variations. */
  normalizedPath(): string {
    const path = this.routePath();
    if (path === '/apps/document-template' || path === '/') {
      return '/apps/document-template';
    }
    if (path.startsWith('/apps/document-template/')) {
      return path;
    }
    const injected = path.indexOf('/apps/document-template');
    return injected >= 0 ? path.slice(injected) : path;
  }
}
