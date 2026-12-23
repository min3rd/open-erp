import { I18nService } from '@shared';
import { crmEnumKey } from '@shared/enums/crm.enum';

export interface CrmReferralLike {
  referrer_type?: string | null;
  referrer_employee_id?: string | null;
  referrer_account_id?: string | null;
  referrer_name?: string | null;
  referrer_phone?: string | null;
  referrer_note?: string | null;
  referrer_display?: string | null;
  referrer_inactive?: boolean | null;
  referrer_active?: boolean | null;
  referrer_status?: string | null;
}

/** ASCII kebab-case key for a stable DOM id (never uses display text). */
export function slugKey(value: string): string {
  return value.replace(/[^A-Za-z0-9_-]+/g, '-').replace(/^-+|-+$/g, '') || 'unknown';
}

export function formatCrmDate(value: unknown): string {
  if (!value) {
    return '';
  }
  const date = new Date(String(value));
  if (Number.isNaN(date.getTime())) {
    return '';
  }
  const day = String(date.getDate()).padStart(2, '0');
  const month = String(date.getMonth() + 1).padStart(2, '0');
  return `${day}/${month}/${date.getFullYear()}`;
}

export function formatCrmDateOnly(value: unknown): string {
  if (!value) {
    return '';
  }
  const match = /^(\d{4})-(\d{2})-(\d{2})/.exec(String(value));
  if (!match) {
    return formatCrmDate(value);
  }
  return `${match[3]}/${match[2]}/${match[1]}`;
}

export function formatCrmDateTime(value: unknown): string {
  if (!value) {
    return '';
  }
  const date = new Date(String(value));
  if (Number.isNaN(date.getTime())) {
    return '';
  }
  const time = `${String(date.getHours()).padStart(2, '0')}:${String(date.getMinutes()).padStart(2, '0')}`;
  return `${formatCrmDate(value)} ${time}`;
}

export function formatCrmNumber(value: unknown): string {
  if (value === null || value === undefined || String(value).trim() === '') {
    return '';
  }
  const number = Number(value);
  if (!Number.isFinite(number)) {
    return String(value);
  }
  return number.toLocaleString('vi-VN', { maximumFractionDigits: 2 });
}

export function todayIso(): string {
  const now = new Date();
  return `${now.getFullYear()}-${String(now.getMonth() + 1).padStart(2, '0')}-${String(now.getDate()).padStart(2, '0')}`;
}

export function isIsoDate(value: string | null | undefined): boolean {
  return !!value && /^\d{4}-\d{2}-\d{2}$/.test(value);
}

export function hasUuid(value: unknown): boolean {
  return typeof value === 'string'
    && /^[0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12}$/i.test(value);
}

/** True when the backend reports the referrer employee/account is no longer active. */
export function referrerIsInactive(row: CrmReferralLike | null | undefined): boolean {
  if (!row) {
    return false;
  }
  if (row.referrer_inactive === true || row.referrer_active === false) {
    return true;
  }
  const status = (row.referrer_status ?? '').toUpperCase();
  return status === 'INACTIVE' || status === 'TERMINATED' || status === 'OFFBOARDED';
}

/**
 * Referrer display text: prefers the server `referrer_display` (name + code),
 * falls back to the snapshot name for `OTHER` or inactive referrers.
 */
export function referrerDisplay(row: CrmReferralLike | null | undefined, emptyText = ''): string {
  if (!row) {
    return emptyText;
  }
  const display = (row.referrer_display ?? '').trim();
  if (display) {
    return display;
  }
  const name = (row.referrer_name ?? '').trim();
  if (name) {
    return name;
  }
  return emptyText;
}

export function crmEnumLabel(i18n: I18nService, enumSnake: string, value: unknown): string {
  if (value === null || value === undefined || String(value).trim() === '') {
    return '';
  }
  const key = crmEnumKey(enumSnake, String(value));
  const translated = i18n.t(key);
  return translated === key ? String(value) : translated;
}

export interface CrmAgingBucketRow {
  key: string;
  labelKey: string;
  amount: string;
  count: number;
}

const CRM_AGING_BUCKET_KEYS = ['CURRENT', 'DAYS_1_30', 'DAYS_31_60', 'DAYS_61_90', 'OVER_90'] as const;

/**
 * Normalises the receivable aging buckets of `ar_summary` / receivable summary.
 * `CrmAccountDtos.AgingBucketAmountDto` serialises the bucket name under
 * `buckets` (the array itself is `aging_buckets`); accept the singular legacy
 * key as a fallback and always return the 5 canonical rows in stable order so
 * labels and element ids stay unique (BUG-820).
 */
export function crmAgingBucketRows(summary: Record<string, unknown> | null | undefined): CrmAgingBucketRow[] {
  const source = summary ?? {};
  const raw = Array.isArray(source['aging_buckets'])
    ? (source['aging_buckets'] as unknown[])
    : Array.isArray(source['buckets'])
      ? (source['buckets'] as unknown[])
      : [];
  const byKey = new Map<string, { amount: unknown; count: unknown }>();
  for (const item of raw) {
    if (!item || typeof item !== 'object') {
      continue;
    }
    const record = item as Record<string, unknown>;
    const rawKey = record['buckets'] ?? record['bucket'];
    const key = typeof rawKey === 'string' ? rawKey.trim().toUpperCase() : '';
    if (!key) {
      continue;
    }
    byKey.set(key, { amount: record['amount'], count: record['count'] });
  }
  return CRM_AGING_BUCKET_KEYS.map((key) => {
    const found = byKey.get(key);
    const amount = found ? found.amount : source[key.toLowerCase()];
    return {
      key,
      labelKey: crmEnumKey('aging_bucket', key),
      amount: formatCrmNumber(amount) || '0',
      count: Number(found?.count ?? 0),
    };
  });
}

export function crmBadgeVariant(value: unknown): 'success' | 'warning' | 'danger' | 'info' | 'default' {
  const raw = String(value ?? '').toUpperCase();
  if (['ACTIVE', 'APPROVED', 'ACCEPTED', 'CONFIRMED', 'DELIVERED', 'WON', 'DONE', 'POSTED', 'PAID', 'COMPLETED', 'QUALIFIED', 'CONVERTED', 'CLOSED', 'ON_TRACK', 'RESPONDED', 'GOOD'].includes(raw)) {
    return 'success';
  }
  if (['PENDING_APPROVAL', 'IN_PROGRESS', 'SENT', 'WARNING', 'DRAFT', 'NEW', 'OPEN', 'PLANNED', 'RECLAIMED', 'CONFIRMED_BACKORDER', 'APPROVED_WAIT_INVENTORY', 'REVERSAL_PENDING', 'QUARANTINE', 'PAUSED'].includes(raw)) {
    return 'info';
  }
  if (['BREACHED', 'LOST', 'REJECTED', 'CANCELLED', 'UNQUALIFIED', 'BLACKLISTED', 'OVERDUE', 'EXPIRED', 'TERMINATED', 'URGENT', 'HIGH', 'FAILED', 'BOUNCED', 'REVERSED'].includes(raw)) {
    return 'danger';
  }
  if (['CONTACTED', 'PARTIAL_DELIVERED', 'WAITING_CUSTOMER', 'MEDIUM', 'DUE', 'EXPIRING_SOON', 'CLOSED_REMAINING', 'PARTIALLY_PAID', 'REJECTED'].includes(raw)) {
    return 'warning';
  }
  return 'default';
}

/**
 * Gap 808↔810 (e): related-record display for Activity/Task rows.
 * Prefers `entity_display`, then `entity_code`/`entity_no`, then the entity type
 * label. Never renders a raw UUID.
 */
export function entityDisplayText(
  row: { entity_display?: string | null; entity_code?: string | null; entity_no?: string | null; entity_type?: string | null } | null | undefined,
  i18n: I18nService,
  enumPrefix = 'crm_entity_type',
): string {
  if (!row) {
    return '';
  }
  const display = (row.entity_display ?? '').trim();
  if (display && !hasUuid(display)) {
    return display;
  }
  const code = (row.entity_code ?? row.entity_no ?? '').trim();
  if (code && !hasUuid(code)) {
    return code;
  }
  const type = (row.entity_type ?? '').trim();
  if (type) {
    return crmEnumLabel(i18n, enumPrefix, type);
  }
  return '';
}
