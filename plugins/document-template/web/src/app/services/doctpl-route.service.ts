import { Injectable, signal } from '@angular/core';
import { emitModuleRouteChange } from '@shared';

/**
 * Route-driven state for the plugin. The plugin only emits *relative* segments
 * (`/outputs`, `/studio/:id`, …); the Core host prepends
 * `/settings/apps/document-template` exactly once. `navigate` is idempotent so a
 * legacy absolute path can never produce a duplicated plugin prefix (BUG-290).
 */
@Injectable({ providedIn: 'root' })
export class DoctplRouteService {
  private host: HTMLElement | null = null;
  readonly path = signal('/');
  /** Effective session identity for the doctpl working-context store. */
  readonly tenantId = signal('');
  readonly userId = signal('');

  setIdentity(tenantId: string, userId: string): void {
    this.tenantId.set(tenantId);
    this.userId.set(userId);
  }

  attach(host: HTMLElement): void {
    this.host = host;
  }

  setFromHost(value: string | null | undefined): void {
    this.path.set(this.normalizeInput(value ?? ''));
  }

  navigate(pathWithQuery: string, options?: { history?: 'push' | 'replace' }): void {
    const next = this.normalizeInput(pathWithQuery);
    const withQuery = next.includes('?') ? next : `${next}?`;
    this.path.set(withQuery);
    if (!this.host) {
      return;
    }
    const hostElement = this.host as HTMLElement & { moduleKey?: string };
    emitModuleRouteChange(hostElement, {
      moduleKey: hostElement.moduleKey ?? 'document-template',
      path: withQuery,
      source: 'web-component',
      history: options?.history ?? 'push',
    });
  }

  /** Update only query params while keeping the current plugin path. */
  patchQuery(
    patch: Record<string, string | number | null | undefined>,
    basePath?: string,
    options?: { history?: 'push' | 'replace' },
  ): string {
    const current = basePath ? this.normalizeInput(basePath).split('?')[0] : this.routePath();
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
    this.navigate(next, options);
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
    const path = this.path().split('?')[0] || '/';
    return path.startsWith('/') ? path : `/${path}`;
  }

  /** Plugin-relative path (strips the Core prefix if a legacy URL still has it). */
  normalizedPath(): string {
    return this.normalizeInput(this.routePath());
  }

  private normalizeInput(value: string): string {
    let path = value.trim();
    if (!path.startsWith('/')) {
      path = `/${path}`;
    }
    path = path.replace(/^\/apps\/document-template(?=\/|$|\?)/, '');
    if (path === '' || path === '/') {
      return '/';
    }
    return path;
  }
}
