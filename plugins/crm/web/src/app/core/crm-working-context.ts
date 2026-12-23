import { isValidWorkingContextId, isIsoDateOnly } from '@shared';

/**
 * DES-UI-S14-001 §5 — CRM working context store.
 *
 * Key `openerp.ctx.v1.crm.<tenantId>.<userId>`, envelope
 * `{ v: 1, schema: 'crm.context.v1', updated_at, sections }`, UTF-8 ≤ 2048
 * bytes. Only whitelisted UI state is persisted; no `q`, PII, referrer data,
 * record IDs, tokens or prices. Storage/JSON errors degrade silently.
 */
export interface CrmWorkingContextIdentity {
  tenantId: string;
  userId: string;
}

export interface CrmContextValues {
  branch_id?: string;
  pipeline_id?: string;
}

export interface CrmViewState {
  view?: string;
  tab?: string;
  section?: string;
  auditTab?: string;
}

export interface CrmTableState {
  page?: number;
  size?: number;
  sort?: string;
  direction?: 'asc' | 'desc';
  columns?: string[];
}

export interface CrmFiltersState {
  status?: string;
  owner_employee_id?: string;
  branch_id?: string;
  pipeline_id?: string;
  stage_id?: string;
  aging_bucket?: string;
  priority?: string;
  sla_state?: string;
  customer_type?: string;
  method?: string;
  applies_to?: string;
  active?: string;
  referrer_type?: string;
  from?: string;
  to?: string;
}

export interface CrmDefaultsState {
  branch_id?: string;
  pipeline_id?: string;
  price_list_id?: string;
  source_type?: string;
  document_type?: string;
  template_code?: string;
}

export const CRM_CONTEXT_PREFIX = 'openerp.ctx.v1';
export const CRM_CONTEXT_SCOPE = 'crm';
export const CRM_CONTEXT_VERSION = 1;
export const CRM_CONTEXT_SCHEMA = 'crm.context.v1';
export const CRM_CONTEXT_MAX_BYTES = 2048;
export const CRM_CONTEXT_MAX_SECTIONS = 5;
export const CRM_CONTEXT_MAX_KEYS = 24;

const SECTION_KEYS: Record<string, readonly string[]> = {
  view: ['view', 'tab', 'section', 'auditTab'],
  table: ['page', 'size', 'sort', 'direction', 'columns'],
  filters: [
    'status',
    'owner_employee_id',
    'branch_id',
    'pipeline_id',
    'stage_id',
    'aging_bucket',
    'priority',
    'sla_state',
    'customer_type',
    'method',
    'applies_to',
    'active',
    'referrer_type',
    'from',
    'to',
  ],
  defaults: ['branch_id', 'pipeline_id', 'price_list_id', 'source_type', 'document_type', 'template_code'],
  context: ['branch_id', 'pipeline_id'],
};

const SECTION_DROP_ORDER = ['defaults', 'view', 'table', 'filters'];

const ID_TOKEN = /^[A-Za-z0-9_-]{1,64}$/;
const CODE_TOKEN = /^[A-Za-z0-9_.:-]{1,64}$/;
const SORT_TOKEN = /^[a-z][a-z0-9_]{0,48}$/;
const COLUMN_TOKEN = /^[a-z][a-z0-9_]{0,40}$/;
const VIEW_VALUES = ['table', 'kanban'];
const SIZE_VALUES = [20, 50, 100, 200];

export function makeCrmIdentity(tenantId: string, userId: string): CrmWorkingContextIdentity | null {
  if (!isValidWorkingContextId(tenantId) || !isValidWorkingContextId(userId)) {
    return null;
  }
  return { tenantId, userId };
}

export function crmContextStorageKey(identity: CrmWorkingContextIdentity): string {
  return `${CRM_CONTEXT_PREFIX}.${CRM_CONTEXT_SCOPE}.${identity.tenantId}.${identity.userId}`;
}

function isPlainObject(value: unknown): value is Record<string, unknown> {
  return typeof value === 'object' && value !== null && !Array.isArray(value);
}

function utf8ByteLength(text: string): number {
  try {
    if (typeof TextEncoder !== 'undefined') {
      return new TextEncoder().encode(text).length;
    }
  } catch {
    /* approximate */
  }
  return text.length;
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

function isSafeId(value: unknown): value is string {
  return typeof value === 'string' && ID_TOKEN.test(value);
}

function isSafeCode(value: unknown): value is string {
  return typeof value === 'string' && CODE_TOKEN.test(value);
}

export function sanitizeCrmContextValues(raw: unknown): CrmContextValues | null {
  if (!isPlainObject(raw)) {
    return null;
  }
  const out: CrmContextValues = {};
  if (isSafeId(raw['branch_id'])) {
    out.branch_id = raw['branch_id'];
  }
  if (isSafeId(raw['pipeline_id'])) {
    out.pipeline_id = raw['pipeline_id'];
  }
  return Object.keys(out).length ? out : {};
}

export function sanitizeCrmView(raw: unknown): CrmViewState | null {
  if (!isPlainObject(raw)) {
    return null;
  }
  const out: CrmViewState = {};
  if (typeof raw['view'] === 'string' && VIEW_VALUES.includes(raw['view'])) {
    out.view = raw['view'];
  }
  if (typeof raw['tab'] === 'string' && /^[a-z0-9_-]{1,32}$/.test(raw['tab'])) {
    out.tab = raw['tab'];
  }
  if (typeof raw['section'] === 'string' && /^[a-z0-9_-]{1,32}$/.test(raw['section'])) {
    out.section = raw['section'];
  }
  if (typeof raw['auditTab'] === 'string' && /^[a-z0-9_-]{1,24}$/.test(raw['auditTab'])) {
    out.auditTab = raw['auditTab'];
  }
  return Object.keys(out).length ? out : {};
}

export function sanitizeCrmTable(raw: unknown): CrmTableState | null {
  if (!isPlainObject(raw)) {
    return null;
  }
  const out: CrmTableState = {};
  const page = Number(raw['page']);
  if (Number.isInteger(page) && page >= 0 && page <= 100000) {
    out.page = page;
  }
  const size = Number(raw['size']);
  if (Number.isInteger(size) && SIZE_VALUES.includes(size)) {
    out.size = size;
  }
  if (typeof raw['sort'] === 'string' && SORT_TOKEN.test(raw['sort'])) {
    out.sort = raw['sort'];
  }
  if (raw['direction'] === 'asc' || raw['direction'] === 'desc') {
    out.direction = raw['direction'];
  }
  if (Array.isArray(raw['columns'])) {
    const columns = raw['columns']
      .filter((item): item is string => typeof item === 'string' && COLUMN_TOKEN.test(item))
      .slice(0, 40);
    if (columns.length) {
      out.columns = [...new Set(columns)];
    }
  }
  return Object.keys(out).length ? out : {};
}

export function sanitizeCrmFilters(raw: unknown): CrmFiltersState | null {
  if (!isPlainObject(raw)) {
    return null;
  }
  const allowed = SECTION_KEYS['filters'];
  const out: Record<string, string> = {};
  let count = 0;
  for (const [key, value] of Object.entries(raw)) {
    if (!allowed.includes(key) || typeof value !== 'string' || !value) {
      continue;
    }
    if (key === 'from' || key === 'to') {
      if (!isIsoDateOnly(value)) {
        continue;
      }
    } else if (!CODE_TOKEN.test(value)) {
      continue;
    }
    out[key] = value;
    count += 1;
    if (count >= CRM_CONTEXT_MAX_KEYS) {
      break;
    }
  }
  return Object.keys(out).length ? (out as CrmFiltersState) : {};
}

export function sanitizeCrmDefaults(raw: unknown): CrmDefaultsState | null {
  if (!isPlainObject(raw)) {
    return null;
  }
  const out: CrmDefaultsState = {};
  if (isSafeId(raw['branch_id'])) {
    out.branch_id = raw['branch_id'];
  }
  if (isSafeId(raw['pipeline_id'])) {
    out.pipeline_id = raw['pipeline_id'];
  }
  if (isSafeId(raw['price_list_id'])) {
    out.price_list_id = raw['price_list_id'];
  }
  if (raw['source_type'] === 'LEAD' || raw['source_type'] === 'OPPORTUNITY' || raw['source_type'] === 'CUSTOMER') {
    out.source_type = raw['source_type'];
  }
  if (isSafeCode(raw['document_type'])) {
    out.document_type = raw['document_type'];
  }
  if (isSafeCode(raw['template_code'])) {
    out.template_code = raw['template_code'];
  }
  return Object.keys(out).length ? out : {};
}

const SANITIZERS: Record<string, (raw: unknown) => Record<string, unknown> | null> = {
  view: (raw) => sanitizeCrmView(raw) as Record<string, unknown> | null,
  table: (raw) => sanitizeCrmTable(raw) as Record<string, unknown> | null,
  filters: (raw) => sanitizeCrmFilters(raw) as Record<string, unknown> | null,
  defaults: (raw) => sanitizeCrmDefaults(raw) as Record<string, unknown> | null,
  context: (raw) => sanitizeCrmContextValues(raw) as Record<string, unknown> | null,
};

type CrmSections = Record<string, Record<string, unknown>>;

function parseEnvelope(raw: string | null): CrmSections | null {
  if (!raw || typeof raw !== 'string' || utf8ByteLength(raw) > CRM_CONTEXT_MAX_BYTES) {
    return null;
  }
  try {
    const parsed: unknown = JSON.parse(raw);
    if (!isPlainObject(parsed) || parsed['v'] !== CRM_CONTEXT_VERSION) {
      return null;
    }
    if (parsed['schema'] !== CRM_CONTEXT_SCHEMA) {
      return null;
    }
    const sections = parsed['sections'];
    if (!isPlainObject(sections)) {
      return null;
    }
    const result: CrmSections = {};
    let count = 0;
    for (const [name, value] of Object.entries(sections)) {
      const sanitizer = SANITIZERS[name];
      if (!sanitizer) {
        continue;
      }
      const clean = sanitizer(value);
      if (!clean || !Object.keys(clean).length) {
        continue;
      }
      result[name] = clean;
      count += 1;
      if (count > CRM_CONTEXT_MAX_SECTIONS) {
        break;
      }
    }
    return result;
  } catch {
    return null;
  }
}

export function readCrmSections(identity: CrmWorkingContextIdentity): CrmSections | null {
  const storage = getStorage();
  if (!storage) {
    return null;
  }
  try {
    return parseEnvelope(storage.getItem(crmContextStorageKey(identity)));
  } catch {
    return null;
  }
}

export function readCrmContextValues(identity: CrmWorkingContextIdentity): CrmContextValues {
  const sections = readCrmSections(identity);
  return sanitizeCrmContextValues(sections?.['context']) ?? {};
}

export function readCrmView(identity: CrmWorkingContextIdentity): CrmViewState {
  const sections = readCrmSections(identity);
  return sanitizeCrmView(sections?.['view']) ?? {};
}

export function readCrmTable(identity: CrmWorkingContextIdentity): CrmTableState {
  const sections = readCrmSections(identity);
  return sanitizeCrmTable(sections?.['table']) ?? {};
}

export function readCrmFilters(identity: CrmWorkingContextIdentity): CrmFiltersState {
  const sections = readCrmSections(identity);
  return sanitizeCrmFilters(sections?.['filters']) ?? {};
}

export function readCrmDefaults(identity: CrmWorkingContextIdentity): CrmDefaultsState {
  const sections = readCrmSections(identity);
  return sanitizeCrmDefaults(sections?.['defaults']) ?? {};
}

function persistSections(identity: CrmWorkingContextIdentity, sections: CrmSections): boolean {
  const storage = getStorage();
  if (!storage) {
    return false;
  }
  try {
    if (!Object.keys(sections).length) {
      storage.removeItem(crmContextStorageKey(identity));
      return true;
    }
    const envelope = {
      v: CRM_CONTEXT_VERSION,
      schema: CRM_CONTEXT_SCHEMA,
      updated_at: new Date().toISOString(),
      sections,
    };
    const serialized = JSON.stringify(envelope);
    if (utf8ByteLength(serialized) > CRM_CONTEXT_MAX_BYTES) {
      return false;
    }
    storage.setItem(crmContextStorageKey(identity), serialized);
    return true;
  } catch {
    return false;
  }
}

/**
 * Writes one sanitized section. When the envelope would exceed 2048 bytes the
 * least important sections are dropped first (defaults → view → table →
 * filters); if it still does not fit, nothing is written and the screen keeps
 * working from the URL.
 */
export function writeCrmSection<T>(
  identity: CrmWorkingContextIdentity,
  section: string,
  value: T,
  sanitize: (raw: unknown) => T | null = SANITIZERS[section] as (raw: unknown) => T | null,
): boolean {
  if (!SANITIZERS[section] || !sanitize) {
    return false;
  }
  const clean = sanitize(value);
  if (!clean || !isPlainObject(clean)) {
    return false;
  }
  const existing = parseEnvelope((getStorage()?.getItem(crmContextStorageKey(identity))) ?? null) ?? {};
  const next: CrmSections = { ...existing };
  if (Object.keys(clean).length) {
    next[section] = clean as Record<string, unknown>;
  } else {
    delete next[section];
  }
  if (persistSections(identity, next)) {
    return true;
  }
  for (const drop of SECTION_DROP_ORDER) {
    if (drop === section || !(drop in next)) {
      continue;
    }
    delete next[drop];
    if (persistSections(identity, next)) {
      return true;
    }
  }
  return false;
}

export function patchCrmSection<T extends object>(
  identity: CrmWorkingContextIdentity,
  section: string,
  patch: Record<string, string | number | string[] | null | undefined>,
  sanitize: (raw: unknown) => T | null = SANITIZERS[section] as (raw: unknown) => T | null,
): boolean {
  if (!SANITIZERS[section]) {
    return false;
  }
  const current = (readCrmSections(identity)?.[section] ?? {}) as Record<string, unknown>;
  const merged: Record<string, unknown> = { ...current };
  for (const [key, value] of Object.entries(patch)) {
    if (value === null || value === undefined || value === '' || (Array.isArray(value) && value.length === 0)) {
      delete merged[key];
    } else {
      merged[key] = value;
    }
  }
  return writeCrmSection(
    identity,
    section,
    merged,
    sanitize as (raw: unknown) => Record<string, unknown> | null,
  );
}

export function clearCrmSection(identity: CrmWorkingContextIdentity, section: string): void {
  if (!SANITIZERS[section]) {
    return;
  }
  const existing = parseEnvelope((getStorage()?.getItem(crmContextStorageKey(identity))) ?? null);
  if (!existing || !(section in existing)) {
    return;
  }
  const next = { ...existing };
  delete next[section];
  persistSections(identity, next);
}

export function clearCrmSections(identity: CrmWorkingContextIdentity, sections: readonly string[]): void {
  const existing = parseEnvelope((getStorage()?.getItem(crmContextStorageKey(identity))) ?? null);
  if (!existing) {
    return;
  }
  const next = { ...existing };
  for (const section of sections) {
    delete next[section];
  }
  persistSections(identity, next);
}

export function clearCrmContext(identity: CrmWorkingContextIdentity): void {
  try {
    getStorage()?.removeItem(crmContextStorageKey(identity));
  } catch {
    /* storage disabled */
  }
}
