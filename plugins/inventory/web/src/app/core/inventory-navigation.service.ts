import { Injectable } from '@angular/core';

export type InventoryRouteHistory = 'push' | 'replace';

/**
 * Marks the history strategy for the next inventory shell `op:route-change`
 * emission (DES-UI-S13-005 §4.1). Hydration from the working context uses
 * `replace` so no extra browser history entry is created.
 */
@Injectable({ providedIn: 'root' })
export class InventoryNavigationService {
  private pending: InventoryRouteHistory | null = null;

  markNext(history: InventoryRouteHistory): void {
    this.pending = history;
  }

  consume(): InventoryRouteHistory {
    const history = this.pending ?? 'push';
    this.pending = null;
    return history;
  }

  clear(): void {
    this.pending = null;
  }
}
