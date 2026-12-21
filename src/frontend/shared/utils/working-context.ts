/**
 * DES-UI-S13-005 §2 — Working Context Store dùng chung (`@shared`).
 *
 * Lưu ngữ cảnh UI an toàn theo scope tenant + user trong localStorage:
 * key `openerp.ctx.v1.<scope>.<tenantId>.<userId>`, envelope `{ v: 1, sections }`.
 * Không import Angular (dùng được cho Web/Mobile); mọi lỗi storage/JSON đều
 * degrade im lặng (null/false/no-op), không throw, không console.error.
 */
export type WorkingContextScopeKey =
  | 'inventory'
  | 'attendance'
  | 'catalog'
  | 'doctpl'
  | 'employee'
  | 'core-settings';

export interface WorkingContextIdentity {
  scope: WorkingContextScopeKey;
  tenantId: string;
  userId: string;
}

export const WORKING_CONTEXT_PREFIX = 'openerp.ctx.v1';
export const WORKING_CONTEXT_SCHEMA_VERSION = 1;
export const WORKING_CONTEXT_MAX_BYTES = 2048;
export const WORKING_CONTEXT_MAX_STRING = 64;
export const WORKING_CONTEXT_MAX_SECTIONS = 12;
export const WORKING_CONTEXT_MAX_SECTION_KEYS = 24;

const SCOPES: readonly WorkingContextScopeKey[] = [
  'inventory',
  'attendance',
  'catalog',
  'doctpl',
  'employee',
  'core-settings',
];

/**
 * DES-UI-S13-005 §2.4 — section + field whitelist per scope. Anything outside
 * this table is dropped on read and never carried over on write.
 */
const SCOPE_WHITELIST: Record<WorkingContextScopeKey, Record<string, readonly string[]>> = {
  inventory: {
    context: ['warehouseCode'],
    defaults: [
      'receiptType',
      'issueType',
      'toWarehouseCode',
      'stocktakeScopeType',
      'stocktakeBlindCount',
      'warehouseType',
      'binMode',
      'branchCode',
      'baseUomCode',
      'reportPeriod',
    ],
  },
  attendance: {
    state: [
      'tab',
      'myPeriodYear',
      'myPeriodMonth',
      'adminTimesheetYear',
      'adminTimesheetStatus',
    ],
  },
  catalog: {
    tenant: ['filter', 'status', 'asOf', 'relationType', 'view'],
    system: ['filter', 'status', 'asOf', 'relationType', 'view'],
  },
  doctpl: {
    templates: ['status', 'scope', 'module'],
  },
  employee: {
    state: ['tab', 'status', 'type'],
  },
  'core-settings': {
    modules: ['status', 'platform', 'size', 'visibleColumns', 'columnOrder'],
    sampleRecords: ['pageSize'],
  },
};

function allowedFields(scope: WorkingContextScopeKey, section: string): readonly string[] | null {
  const byScope = SCOPE_WHITELIST[scope];
  if (!byScope || !Object.prototype.hasOwnProperty.call(byScope, section)) {
    return null;
  }
  return byScope[section];
}

const ID_PATTERN = /^[A-Za-z0-9_-]{1,64}$/;
const TOKEN_PATTERN = /^[A-Za-z0-9][A-Za-z0-9_.-]{0,63}$/;
const ISO_DATE_PATTERN = /^\d{4}-\d{2}-\d{2}$/;
const CONTROL_CHARACTER_PATTERN = /[\u0000-\u001f\u007f]/;

export function isValidWorkingContextId(value: unknown): value is string {
  return typeof value === 'string' && ID_PATTERN.test(value);
}

export function isSafeWorkingToken(value: unknown, maxLength = WORKING_CONTEXT_MAX_STRING): value is string {
  if (typeof value !== 'string') {
    return false;
  }
  if (value.length === 0 || value.length > maxLength) {
    return false;
  }
  return TOKEN_PATTERN.test(value) && !CONTROL_CHARACTER_PATTERN.test(value);
}

export function isIsoDateOnly(value: unknown): value is string {
  if (typeof value !== 'string' || !ISO_DATE_PATTERN.test(value)) {
    return false;
  }
  const year = Number(value.slice(0, 4));
  const month = Number(value.slice(5, 7));
  const day = Number(value.slice(8, 10));
  if (year < 2000 || year > 2100 || month < 1 || month > 12 || day < 1) {
    return false;
  }
  const daysInMonth = new Date(year, month, 0).getDate();
  return day <= daysInMonth;
}

export function isOneOf<T extends string>(value: unknown, allowed: readonly T[]): value is T {
  return typeof value === 'string' && (allowed as readonly string[]).includes(value);
}

function isPlainObject(value: unknown): value is Record<string, unknown> {
  return typeof value === 'object' && value !== null && !Array.isArray(value);
}

export function workingContextStorageKey(identity: WorkingContextIdentity): string | null {
  if (!identity || !SCOPES.includes(identity.scope)) {
    return null;
  }
  if (!isValidWorkingContextId(identity.tenantId) || !isValidWorkingContextId(identity.userId)) {
    return null;
  }
  return `${WORKING_CONTEXT_PREFIX}.${identity.scope}.${identity.tenantId}.${identity.userId}`;
}

function getStorage(): Storage | null {
  try {
    if (typeof localStorage === 'undefined' || !localStorage) {
      return null;
    }
    return localStorage;
  } catch {
    return null;
  }
}

function parseEnvelope(
  raw: string | null,
  scope: WorkingContextScopeKey,
): Record<string, Record<string, unknown>> | null {
  if (!raw || typeof raw !== 'string') {
    return null;
  }
  // A tampered/oversized envelope is treated as corrupt: never applied, and the
  // next write overwrites it with a clean v1 envelope.
  if (utf8ByteLength(raw) > WORKING_CONTEXT_MAX_BYTES) {
    return null;
  }
  try {
    const parsed: unknown = JSON.parse(raw);
    if (!isPlainObject(parsed)) {
      return null;
    }
    if (parsed['v'] !== WORKING_CONTEXT_SCHEMA_VERSION) {
      return null;
    }
    const sections = parsed['sections'];
    if (!isPlainObject(sections)) {
      return null;
    }
    const result: Record<string, Record<string, unknown>> = {};
    let count = 0;
    for (const [name, value] of Object.entries(sections)) {
      const fields = allowedFields(scope, name);
      if (!fields) {
        // Unknown sections are schema noise (for example an injected `evil`
        // section) and are dropped instead of carried forward on rewrite.
        continue;
      }
      if (!isPlainObject(value)) {
        return null;
      }
      const sanitized: Record<string, unknown> = {};
      let keys = 0;
      for (const [field, fieldValue] of Object.entries(value)) {
        if (!fields.includes(field) || fieldValue === undefined) {
          continue;
        }
        if (keys >= WORKING_CONTEXT_MAX_SECTION_KEYS) {
          break;
        }
        sanitized[field] = fieldValue;
        keys += 1;
      }
      if (!keys) {
        continue;
      }
      count += 1;
      if (count > WORKING_CONTEXT_MAX_SECTIONS) {
        break;
      }
      result[name] = sanitized;
    }
    return result;
  } catch {
    return null;
  }
}

export function readWorkingContext(identity: WorkingContextIdentity): Record<string, unknown> | null {
  const key = workingContextStorageKey(identity);
  const storage = getStorage();
  if (!key || !storage) {
    return null;
  }
  try {
    const sections = parseEnvelope(storage.getItem(key), identity.scope);
    return sections ? { ...sections } : null;
  } catch {
    return null;
  }
}

export function readWorkingContextSection<T>(
  identity: WorkingContextIdentity,
  section: string,
  sanitize: (raw: unknown) => T | null,
): T | null {
  try {
    if (!allowedFields(identity.scope, section)) {
      return null;
    }
    const sections = readWorkingContext(identity);
    if (!sections) {
      return null;
    }
    const raw = sections[section];
    if (raw === undefined) {
      return null;
    }
    return sanitize(raw);
  } catch {
    return null;
  }
}

function utf8ByteLength(text: string): number {
  try {
    if (typeof TextEncoder !== 'undefined') {
      return new TextEncoder().encode(text).length;
    }
  } catch {
    /* fall back to character count approximation */
  }
  return text.length;
}

export function writeWorkingContextSection<T>(
  identity: WorkingContextIdentity,
  section: string,
  value: T,
  sanitize: (raw: unknown) => T | null,
): boolean {
  const key = workingContextStorageKey(identity);
  const storage = getStorage();
  if (!key || !storage || !section || CONTROL_CHARACTER_PATTERN.test(section)) {
    return false;
  }
  if (!allowedFields(identity.scope, section)) {
    return false;
  }
  try {
    const sanitized = sanitize(value);
    if (sanitized === null || sanitized === undefined) {
      return false;
    }
    const sectionObject = isPlainObject(sanitized)
      ? sanitized
      : null;
    if (!sectionObject) {
      return false;
    }
    const entries = Object.entries(sectionObject);
    if (entries.length > WORKING_CONTEXT_MAX_SECTION_KEYS) {
      return false;
    }
    const fields = allowedFields(identity.scope, section) ?? [];
    const cleanSection: Record<string, unknown> = {};
    for (const [field, fieldValue] of entries) {
      if (fields.includes(field) && fieldValue !== undefined) {
        cleanSection[field] = fieldValue;
      }
    }
    // A corrupt/oversized existing envelope parses as `null` here, so the next
    // write replaces it with a clean v1 envelope instead of merging junk.
    const existing = parseEnvelope(storage.getItem(key), identity.scope) ?? {};
    const nextSections: Record<string, Record<string, unknown>> = { ...existing };
    if (Object.keys(cleanSection).length) {
      nextSections[section] = cleanSection;
    } else {
      delete nextSections[section];
    }
    const names = Object.keys(nextSections);
    if (names.length > WORKING_CONTEXT_MAX_SECTIONS) {
      return false;
    }
    const envelope = {
      v: WORKING_CONTEXT_SCHEMA_VERSION,
      sections: nextSections,
    };
    const serialized = JSON.stringify(envelope);
    if (utf8ByteLength(serialized) > WORKING_CONTEXT_MAX_BYTES) {
      return false;
    }
    if (!names.length) {
      storage.removeItem(key);
      return true;
    }
    storage.setItem(key, serialized);
    return true;
  } catch {
    return false;
  }
}

export function clearWorkingContextSection(identity: WorkingContextIdentity, section: string): void {
  const key = workingContextStorageKey(identity);
  const storage = getStorage();
  if (!key || !storage || !section || !allowedFields(identity.scope, section)) {
    return;
  }
  try {
    const sections = parseEnvelope(storage.getItem(key), identity.scope);
    if (!sections || !(section in sections)) {
      return;
    }
    delete sections[section];
    if (!Object.keys(sections).length) {
      storage.removeItem(key);
      return;
    }
    const envelope = {
      v: WORKING_CONTEXT_SCHEMA_VERSION,
      sections,
    };
    const serialized = JSON.stringify(envelope);
    if (utf8ByteLength(serialized) > WORKING_CONTEXT_MAX_BYTES) {
      return;
    }
    storage.setItem(key, serialized);
  } catch {
    /* storage disabled — ignore */
  }
}

export function clearWorkingContext(identity: WorkingContextIdentity): void {
  const key = workingContextStorageKey(identity);
  const storage = getStorage();
  if (!key || !storage) {
    return;
  }
  try {
    storage.removeItem(key);
  } catch {
    /* storage disabled — ignore */
  }
}
