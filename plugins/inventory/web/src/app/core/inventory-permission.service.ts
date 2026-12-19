import { Injectable, inject, signal } from '@angular/core';
import { PLUGIN_PERMISSION_CHECKER } from '@shared';

/**
 * The 15 effective inventory permissions (ADR-S13-005 0.2 D3 / DES-API §3).
 * `inventory:stock:write` (F-01) is a legacy declaration that is NEVER an
 * effective permission: `has()` returns false for it so UI never gates on it.
 */
export const EFFECTIVE_INVENTORY_PERMISSIONS: ReadonlyArray<string> = [
  'inventory:warehouse:read',
  'inventory:warehouse:manage',
  'inventory:sku:read',
  'inventory:sku:manage',
  'inventory:stock:read',
  'inventory:reservation:manage',
  'inventory:voucher:read',
  'inventory:voucher:manage',
  'inventory:voucher:post',
  'inventory:voucher:approve',
  'inventory:stocktake:manage',
  'inventory:period:manage',
  'inventory:cost:view',
  'inventory:audit:read',
  'inventory:config:manage',
];

const LEGACY_IGNORED = 'inventory:stock:write';

@Injectable({ providedIn: 'root' })
export class InventoryPermissionService {
  private checker = inject(PLUGIN_PERMISSION_CHECKER, { optional: true });
  private readonly tick = signal(0);

  constructor() {
    if (typeof window !== 'undefined') {
      const refresh = (): void => this.tick.update((value) => value + 1);
      window.addEventListener('storage', refresh);
      window.addEventListener('openerp:session-refresh', refresh);
    }
  }

  /** Re-reads the current token (e.g. after a permission change). */
  refresh(): void {
    this.tick.update((value) => value + 1);
  }

  /** Permission check driven by the host token; legacy `stock:write` never passes. */
  has(permission: string | null | undefined): boolean {
    this.tick();
    if (!permission || permission === LEGACY_IGNORED) {
      return false;
    }
    if (!EFFECTIVE_INVENTORY_PERMISSIONS.includes(permission)) {
      return false;
    }
    return this.checker ? this.checker(permission) : false;
  }

  /** All effective permissions held by the current user. */
  granted(): string[] {
    return EFFECTIVE_INVENTORY_PERMISSIONS.filter((permission) => this.has(permission));
  }

  /** Route read gate per DES-UI §1.3 (single source for nav + deep links). */
  canReadScreen(screenKey: string): boolean {
    switch (screenKey) {
      case 'home':
      case 'stock':
      case 'stock-card':
      case 'reports':
        return this.has('inventory:stock:read');
      case 'warehouses':
        return this.has('inventory:warehouse:read');
      case 'skus':
      case 'lots':
        return this.has('inventory:sku:read');
      case 'receipts':
      case 'issues':
      case 'transfers':
      case 'stocktakes':
        return this.has('inventory:voucher:read');
      case 'policy':
        return this.has('inventory:config:manage');
      case 'period-locks':
        return this.has('inventory:period:manage');
      case 'audit':
        return this.has('inventory:audit:read');
      default:
        return true;
    }
  }

  /** First screen this user can open (used for safe redirects). */
  firstAllowedScreen(): string {
    const order = ['home', 'stock', 'warehouses', 'skus', 'lots', 'receipts', 'issues', 'transfers', 'stocktakes', 'reports', 'policy', 'period-locks', 'audit'];
    return order.find((key) => this.canReadScreen(key)) ?? 'home';
  }
}
