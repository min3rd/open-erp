import { I18nService } from '@shared';
import { formatDate, formatDateOnly, hasUuid } from './inventory-display.util';

const UUID_PATTERN = /[0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12}/gi;
const ISO_INSTANT_PATTERN = /\b\d{4}-\d{2}-\d{2}T\d{2}:\d{2}(?::\d{2}(?:\.\d+)?)?(?:Z|[+-]\d{2}:?\d{2})?\b/g;
const ISO_INSTANT_ANY = /\b\d{4}-\d{2}-\d{2}T\d{2}:\d{2}(?::\d{2}(?:\.\d+)?)?(?:Z|[+-]\d{2}:?\d{2})?\b/;
const ISO_DATE_FULL = /^\d{4}-\d{2}-\d{2}$/;

const ENUM_PREFIXES = [
  'enum.inventory.voucher_status.',
  'enum.inventory.voucher_type.',
  'enum.inventory.tracking_mode.',
  'enum.inventory.lot_qc_status.',
  'enum.inventory.stocktake_status.',
  'enum.inventory.period_status.',
  'enum.inventory.active_status.',
  'enum.inventory.audit_event.',
  'enum.inventory.discrepancy.',
  'enum.inventory.movement_type.',
  'enum.inventory.bin_mode.',
  'enum.inventory.warehouse_type.',
  'enum.inventory.scope_type.',
  'enum.inventory.serial_status.',
];

/**
 * BUG-731: audit before/after values must never expose raw UUIDs or ISO
 * timestamps. UUIDs are masked with `inventory.audit.id_hidden`; datetimes use
 * the shared deterministic `dd/MM/yyyy HH:mm` display format.
 */
export function formatAuditText(text: string, i18n: I18nService): string {
  let out = text.replace(UUID_PATTERN, i18n.t('inventory.audit.id_hidden'));
  out = out.replace(ISO_INSTANT_PATTERN, (match) => {
    const parsed = Date.parse(match);
    return Number.isNaN(parsed) ? match : formatDate(match);
  });
  return out;
}

/** Format a single scalar value for the audit drawer/detail screens. */
export function formatAuditScalar(value: unknown, i18n: I18nService): string {
  if (value === null || value === undefined || value === '') {
    return i18n.t('inventory.value.none');
  }
  if (typeof value === 'boolean') {
    return i18n.t(value ? 'COMMON_YES' : 'COMMON_NO');
  }
  if (typeof value === 'number') {
    return String(value);
  }
  if (typeof value === 'object') {
    return formatAuditValue(value, i18n);
  }
  const text = String(value);
  if (hasUuid(text) || ISO_INSTANT_ANY.test(text)) {
    return formatAuditText(text, i18n);
  }
  if (ISO_DATE_FULL.test(text)) {
    return formatDateOnly(text);
  }
  if (/^(true|false)$/i.test(text)) {
    return i18n.t(text.toLowerCase() === 'true' ? 'COMMON_YES' : 'COMMON_NO');
  }
  const enumKey = `enum.inventory.value.${text}`;
  const translated = i18n.t(enumKey);
  if (translated && translated !== enumKey) {
    return translated;
  }
  for (const prefix of ENUM_PREFIXES) {
    const candidate = `${prefix}${text}`;
    const label = i18n.t(candidate);
    if (label && label !== candidate) {
      return label;
    }
  }
  return text;
}

/** Format any audit value: JSON string, object/array, enum, date, boolean or scalar. */
export function formatAuditValue(value: unknown, i18n: I18nService): string {
  if (typeof value === 'string') {
    const trimmed = value.trim();
    if (
      (trimmed.startsWith('{') && trimmed.endsWith('}'))
      || (trimmed.startsWith('[') && trimmed.endsWith(']'))
    ) {
      try {
        return formatAuditJson(JSON.parse(trimmed), i18n);
      } catch {
        return formatAuditScalar(value, i18n);
      }
    }
    return formatAuditScalar(value, i18n);
  }
  if (value !== null && typeof value === 'object') {
    return formatAuditJson(value, i18n);
  }
  return formatAuditScalar(value, i18n);
}

function formatAuditJson(value: unknown, i18n: I18nService): string {
  if (Array.isArray(value)) {
    return `[${value.map((item) => formatAuditJson(item, i18n)).join(', ')}]`;
  }
  if (value !== null && typeof value === 'object') {
    const entries = Object.entries(value as Record<string, unknown>)
      .map(([key, item]) => `${key}: ${formatAuditJson(item, i18n)}`);
    return `{ ${entries.join('; ')} }`;
  }
  return formatAuditScalar(value, i18n);
}
