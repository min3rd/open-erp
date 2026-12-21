import { Injectable } from '@angular/core';

export type ModuleRouteHistory = 'push' | 'replace';

/**
 * Tracks the history strategy of the next module-host route change emitted by
 * a module shell. Used so URL hydration (`replaceUrl` in the in-memory router)
 * is mirrored to the Core browser URL without adding a history entry.
 */
@Injectable({ providedIn: 'root' })
export class ModuleNavigationService {
  private pending: ModuleRouteHistory | null = null;

  markNext(history: ModuleRouteHistory): void {
    this.pending = history;
  }

  consume(): ModuleRouteHistory {
    const history = this.pending ?? 'push';
    this.pending = null;
    return history;
  }

  clear(): void {
    this.pending = null;
  }
}
