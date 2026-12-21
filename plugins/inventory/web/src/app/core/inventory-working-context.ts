import {
  WorkingContextIdentity,
  clearWorkingContextSection,
  isIsoDateOnly,
  isOneOf,
  isSafeWorkingToken,
  isValidWorkingContextId,
  readWorkingContext,
  readWorkingContextSection,
  writeWorkingContextSection,
} from '@shared';

/** DES-UI-S13-005 §2.4 / §4.3 — inventory working-context whitelist. */
export type InventoryWorkingContextIdentity = WorkingContextIdentity & { scope: 'inventory' };

export const INVENTORY_SCOPE = 'inventory' as const;
export const INVENTORY_CONTEXT_SECTION = 'context';
export const INVENTORY_DEFAULTS_SECTION = 'defaults';

export const APPROVED_RECEIPT_TYPES = [
  'PURCHASE_IN',
  'RETURN_IN',
  'OPENING_BALANCE',
  'OTHER_IN',
] as const;

export const APPROVED_ISSUE_TYPES = [
  'DELIVERY_OUT',
  'INTERNAL_ISSUE',
  'SUPPLIER_RETURN',
  'DISPOSAL_OUT',
  'OTHER_OUT',
] as const;

export const APPROVED_WAREHOUSE_TYPES = [
  'PHYSICAL',
  'QUARANTINE',
  'VIRTUAL_TRANSIT',
  'CONSIGNMENT',
] as const;

export const APPROVED_BIN_MODES = ['NONE', 'SIMPLE', 'FULL_TREE'] as const;
export const APPROVED_SCOPE_TYPES = ['FULL', 'CYCLE'] as const;

export interface InventoryContextState {
  warehouseCode?: string;
}

export interface InventoryReportPeriod {
  from: string;
  to: string;
}

export interface InventoryDefaults {
  receiptType?: string;
  issueType?: string;
  toWarehouseCode?: string;
  stocktakeScopeType?: string;
  stocktakeBlindCount?: boolean;
  warehouseType?: string;
  binMode?: string;
  branchCode?: string;
  baseUomCode?: string;
  reportPeriod?: InventoryReportPeriod;
}

export function makeInventoryIdentity(tenantId: string, userId: string): InventoryWorkingContextIdentity | null {
  if (!isValidWorkingContextId(tenantId) || !isValidWorkingContextId(userId)) {
    return null;
  }
  return { scope: INVENTORY_SCOPE, tenantId, userId };
}

export function sanitizeReceiptType(value: unknown): string | null {
  return isOneOf(value, APPROVED_RECEIPT_TYPES) ? value : null;
}

export function sanitizeIssueType(value: unknown): string | null {
  return isOneOf(value, APPROVED_ISSUE_TYPES) ? value : null;
}

export function sanitizeWarehouseType(value: unknown): string | null {
  return isOneOf(value, APPROVED_WAREHOUSE_TYPES) ? value : null;
}

export function sanitizeBinMode(value: unknown): string | null {
  return isOneOf(value, APPROVED_BIN_MODES) ? value : null;
}

export function sanitizeScopeType(value: unknown): string | null {
  return isOneOf(value, APPROVED_SCOPE_TYPES) ? value : null;
}

export function sanitizeWarehouseCode(value: unknown): string | null {
  if (typeof value !== 'string') {
    return null;
  }
  return value === 'ALL' || isSafeWorkingToken(value) ? value : null;
}

export function sanitizeBranchCode(value: unknown): string | null {
  return isSafeWorkingToken(value) ? value : null;
}

export function sanitizeBaseUomCode(value: unknown): string | null {
  if (typeof value !== 'string') {
    return null;
  }
  const trimmed = value.trim();
  return /^[A-Za-z0-9][A-Za-z0-9_.-]{0,31}$/.test(trimmed) ? trimmed : null;
}

export function sanitizeReportPeriod(raw: unknown): InventoryReportPeriod | null {
  if (!raw || typeof raw !== 'object' || Array.isArray(raw)) {
    return null;
  }
  const record = raw as Record<string, unknown>;
  const from = record['from'];
  const to = record['to'];
  if (!isIsoDateOnly(from) || !isIsoDateOnly(to) || from > to) {
    return null;
  }
  return { from, to };
}

export function sanitizeInventoryContext(raw: unknown): InventoryContextState | null {
  if (!raw || typeof raw !== 'object' || Array.isArray(raw)) {
    return null;
  }
  const record = raw as Record<string, unknown>;
  const result: InventoryContextState = {};
  const code = sanitizeWarehouseCode(record['warehouseCode']);
  if (code) {
    result.warehouseCode = code;
  }
  return result;
}

export function sanitizeInventoryDefaults(raw: unknown): InventoryDefaults | null {
  if (!raw || typeof raw !== 'object' || Array.isArray(raw)) {
    return null;
  }
  const record = raw as Record<string, unknown>;
  const result: InventoryDefaults = {};
  const receiptType = sanitizeReceiptType(record['receiptType']);
  if (receiptType) {
    result.receiptType = receiptType;
  }
  const issueType = sanitizeIssueType(record['issueType']);
  if (issueType) {
    result.issueType = issueType;
  }
  const toWarehouseCode = record['toWarehouseCode'];
  if (isSafeWorkingToken(toWarehouseCode) && toWarehouseCode !== 'ALL') {
    result.toWarehouseCode = toWarehouseCode;
  }
  const scopeType = sanitizeScopeType(record['stocktakeScopeType']);
  if (scopeType) {
    result.stocktakeScopeType = scopeType;
  }
  if (typeof record['stocktakeBlindCount'] === 'boolean') {
    result.stocktakeBlindCount = record['stocktakeBlindCount'];
  }
  const warehouseType = sanitizeWarehouseType(record['warehouseType']);
  if (warehouseType) {
    result.warehouseType = warehouseType;
  }
  const binMode = sanitizeBinMode(record['binMode']);
  if (binMode) {
    result.binMode = binMode;
  }
  const branchCode = sanitizeBranchCode(record['branchCode']);
  if (branchCode) {
    result.branchCode = branchCode;
  }
  const baseUomCode = sanitizeBaseUomCode(record['baseUomCode']);
  if (baseUomCode) {
    result.baseUomCode = baseUomCode;
  }
  const reportPeriod = sanitizeReportPeriod(record['reportPeriod']);
  if (reportPeriod) {
    result.reportPeriod = reportPeriod;
  }
  return result;
}

export function readInventoryContext(identity: InventoryWorkingContextIdentity): InventoryContextState {
  const section = readWorkingContextSection(identity, INVENTORY_CONTEXT_SECTION, sanitizeInventoryContext);
  return section ?? {};
}

export function readInventoryDefaults(identity: InventoryWorkingContextIdentity): InventoryDefaults {
  const section = readWorkingContextSection(identity, INVENTORY_DEFAULTS_SECTION, sanitizeInventoryDefaults);
  return section ?? {};
}

/** Writes/removes `context.warehouseCode`. `null` removes the field. */
export function writeInventoryWarehouseCode(identity: InventoryWorkingContextIdentity, code: string | null): boolean {
  if (code === null) {
    const existing = readInventoryContext(identity);
    const next: InventoryContextState = { ...existing };
    delete next.warehouseCode;
    if (!Object.keys(next).length) {
      clearWorkingContextSection(identity, INVENTORY_CONTEXT_SECTION);
      return true;
    }
    return writeWorkingContextSection(identity, INVENTORY_CONTEXT_SECTION, next, sanitizeInventoryContext);
  }
  const sanitized = sanitizeWarehouseCode(code);
  if (!sanitized) {
    return false;
  }
  return writeWorkingContextSection(
    identity,
    INVENTORY_CONTEXT_SECTION,
    { warehouseCode: sanitized },
    sanitizeInventoryContext,
  );
}

/** Merge-patch `defaults`; `undefined` fields and invalid values are dropped. */
export function writeInventoryDefaults(identity: InventoryWorkingContextIdentity, patch: InventoryDefaults): boolean {
  const current = readInventoryDefaults(identity);
  const merged: InventoryDefaults = { ...current };
  for (const [key, value] of Object.entries(patch) as Array<[keyof InventoryDefaults, unknown]>) {
    if (value === undefined) {
      continue;
    }
    (merged as Record<string, unknown>)[key] = value;
  }
  const sanitized = sanitizeInventoryDefaults(merged);
  if (!sanitized) {
    return false;
  }
  return writeWorkingContextSection(identity, INVENTORY_DEFAULTS_SECTION, sanitized, sanitizeInventoryDefaults);
}

export function clearInventoryContextField(identity: InventoryWorkingContextIdentity, field: keyof InventoryDefaults): void {
  const current = readInventoryDefaults(identity);
  if (!(field in current)) {
    return;
  }
  delete current[field];
  if (!Object.keys(current).length) {
    clearWorkingContextSection(identity, INVENTORY_DEFAULTS_SECTION);
    return;
  }
  writeWorkingContextSection(identity, INVENTORY_DEFAULTS_SECTION, current, sanitizeInventoryDefaults);
}

/** Raw envelope read (used by tests/diagnostics; never mutated). */
export function readInventoryEnvelope(identity: InventoryWorkingContextIdentity): Record<string, unknown> | null {
  return readWorkingContext(identity);
}
