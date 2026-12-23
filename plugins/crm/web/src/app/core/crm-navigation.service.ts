import { Injectable } from '@angular/core';

export type CrmRouteHistory = 'push' | 'replace';

/**
 * Tracks the history strategy of the next module-host route change emitted by
 * the CRM shell. URL hydration/normalisation uses `replace` so the Core
 * browser URL gains no extra history entry.
 */
@Injectable({ providedIn: 'root' })
export class CrmNavigationService {
  private pending: CrmRouteHistory | null = null;

  markNext(history: CrmRouteHistory): void {
    this.pending = history;
  }

  consume(): CrmRouteHistory {
    const history = this.pending ?? 'push';
    this.pending = null;
    return history;
  }

  clear(): void {
    this.pending = null;
  }
}
