import { Injectable, inject, signal } from '@angular/core';
import { MODULE_PERMISSION_CHECKER } from '@shared';
import { CrmRuntimeService } from './crm-runtime.service';

/** All 63 CRM permission codes (ADR-S14-001 §4). */
export const CRM_PERMISSIONS: ReadonlyArray<string> = [
  'crm:workspace:read',
  'crm:lead:read',
  'crm:lead:manage',
  'crm:lead:assign',
  'crm:lead:convert',
  'crm:lead:import',
  'crm:account:read',
  'crm:account:manage',
  'crm:account:merge',
  'crm:account:reassign',
  'crm:contact:read',
  'crm:contact:manage',
  'crm:opportunity:read',
  'crm:opportunity:manage',
  'crm:opportunity:stage-move',
  'crm:pipeline:read',
  'crm:pipeline:manage',
  'crm:price-list:read',
  'crm:price-list:manage',
  'crm:quotation:read',
  'crm:quotation:manage',
  'crm:quotation:revise',
  'crm:quotation:approve',
  'crm:sales-order:read',
  'crm:sales-order:manage',
  'crm:sales-order:confirm',
  'crm:sales-order:cancel',
  'crm:sales-order:close-remaining',
  'crm:contract:read',
  'crm:contract:manage',
  'crm:contract:approve',
  'crm:payment:read',
  'crm:payment:record',
  'crm:payment:allocate',
  'crm:payment:reverse',
  'crm:receivable:read',
  'crm:receivable:export',
  'crm:credit-limit:read',
  'crm:credit-limit:manage',
  'crm:credit-override:approve',
  'crm:rma:read',
  'crm:rma:manage',
  'crm:rma:approve',
  'crm:rma:settle',
  'crm:ticket:read',
  'crm:ticket:manage',
  'crm:ticket:assign',
  'crm:ticket:close',
  'crm:sla:read',
  'crm:sla:manage',
  'crm:csat:read',
  'crm:csat:manage',
  'crm:activity:read',
  'crm:activity:manage',
  'crm:task:read',
  'crm:task:manage',
  'crm:report:read',
  'crm:report:export',
  'crm:settings:read',
  'crm:settings:manage',
  'crm:audit:read',
  'crm:document:read',
  'crm:document:output',
];

@Injectable({ providedIn: 'root' })
export class CrmPermissionService {
  private checker = inject(MODULE_PERMISSION_CHECKER, { optional: true });
  private runtime = inject(CrmRuntimeService);
  private readonly tick = signal(0);

  constructor() {
    if (typeof window !== 'undefined') {
      const refresh = (): void => this.tick.update((value) => value + 1);
      window.addEventListener('storage', refresh);
      window.addEventListener('openerp:session-refresh', refresh);
    }
  }

  /** Re-reads the current session permissions (e.g. after a role change). */
  refresh(): void {
    this.tick.update((value) => value + 1);
  }

  has(permission: string | null | undefined): boolean {
    this.tick();
    if (!permission) {
      return false;
    }
    const hostPermissions = this.runtime.hostPermissions();
    if (hostPermissions && hostPermissions.length) {
      return hostPermissions.includes(permission);
    }
    if (!CRM_PERMISSIONS.includes(permission)) {
      return false;
    }
    return this.checker ? this.checker(permission) : false;
  }

  hasAny(permissions: ReadonlyArray<string>): boolean {
    return permissions.some((permission) => this.has(permission));
  }

  /** Route read gate (single source for nav + deep links). */
  canReadScreen(screenKey: string): boolean {
    switch (screenKey) {
      case 'home':
        return this.has('crm:workspace:read');
      case 'leads':
        return this.has('crm:lead:read');
      case 'customers':
        return this.has('crm:account:read');
      case 'opportunities':
        return this.has('crm:opportunity:read');
      case 'quotations':
        return this.has('crm:quotation:read');
      case 'price-lists':
        return this.has('crm:price-list:read');
      case 'orders':
        return this.has('crm:sales-order:read');
      case 'contracts':
        return this.has('crm:contract:read');
      case 'receivables':
        return this.hasAny(['crm:receivable:read', 'crm:payment:read']);
      case 'returns':
        return this.has('crm:rma:read');
      case 'tickets':
        return this.has('crm:ticket:read');
      case 'reports':
        return this.has('crm:report:read');
      case 'activities':
        return this.hasAny(['crm:activity:read', 'crm:task:read']);
      case 'settings':
        return this.has('crm:settings:read');
      default:
        return true;
    }
  }

  /** First screen this user can open (safe fallback for forbidden deep links). */
  firstAllowedScreen(): string {
    const order = [
      'home',
      'leads',
      'customers',
      'opportunities',
      'quotations',
      'price-lists',
      'orders',
      'contracts',
      'receivables',
      'returns',
      'tickets',
      'activities',
      'reports',
      'settings',
    ];
    return order.find((key) => this.canReadScreen(key)) ?? 'home';
  }
}
