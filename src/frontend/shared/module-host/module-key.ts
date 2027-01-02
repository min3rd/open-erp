/**
 * Module keys and module platform/status enums (DES-API-S22-001 §8.3).
 *
 * Mirror 1-1 the Java enums:
 * - `com.vn9melody.openerp.core.module.ModuleKey`
 * - `TenantModuleStatus`
 * - `ModuleSource`
 * - `ModulePlatform` (`@JsonValue` lowercase)
 */

export const ModuleKey = {
  CATALOG: 'catalog',
  ORG_STRUCTURE: 'org-structure',
  EMPLOYEE: 'employee',
  FORM: 'form',
  WORKFLOW: 'workflow',
  ATTENDANCE: 'attendance',
  DOCUMENT_TEMPLATE: 'document-template',
  IN_APP_NOTIFICATION: 'in-app-notification',
  OFFICE_WEBAPP: 'office-webapp',
  INVENTORY: 'inventory',
  CRM: 'crm',
  PURCHASING: 'purchasing',
  ACCOUNTING: 'accounting',
} as const;

export type ModuleKey = (typeof ModuleKey)[keyof typeof ModuleKey];

export const MODULE_KEYS: readonly ModuleKey[] = [
  ModuleKey.CATALOG,
  ModuleKey.ORG_STRUCTURE,
  ModuleKey.EMPLOYEE,
  ModuleKey.FORM,
  ModuleKey.WORKFLOW,
  ModuleKey.ATTENDANCE,
  ModuleKey.DOCUMENT_TEMPLATE,
  ModuleKey.IN_APP_NOTIFICATION,
  ModuleKey.OFFICE_WEBAPP,
  ModuleKey.INVENTORY,
  ModuleKey.CRM,
  ModuleKey.PURCHASING,
  ModuleKey.ACCOUNTING,
];

export function isModuleKey(value: string): value is ModuleKey {
  return (MODULE_KEYS as readonly string[]).includes(value);
}

export type ModulePlatform = 'desktop' | 'mobile';

export enum TenantModuleStatus {
  ACTIVE = 'ACTIVE',
  INACTIVE = 'INACTIVE',
}

export enum ModuleSource {
  DEFAULT = 'DEFAULT',
  TENANT_ADMIN = 'TENANT_ADMIN',
  PLATFORM = 'PLATFORM',
}
