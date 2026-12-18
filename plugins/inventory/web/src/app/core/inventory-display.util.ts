import { ColorVariant } from '@shared';

/** Display helpers — values stay raw in DTOs; only presentation is formatted. */
export function formatQty(value: unknown): string {
  if (value === null || value === undefined || value === '') {
    return '';
  }
  const n = Number(value);
  if (!Number.isFinite(n)) {
    return String(value);
  }
  return new Intl.NumberFormat(undefined, { maximumFractionDigits: 6 }).format(n);
}

/**
 * DES-UI 0.6 §14.3.2 — one deterministic format for BOTH vi and en:
 * `dd/MM/yyyy HH:mm` (24h). No Intl default (which produced ISO/AM-PM variants),
 * no raw ISO fallback: invalid or empty input renders an empty cell.
 */
export function formatDate(value: unknown, _lang?: string): string {
  if (value === null || value === undefined || value === '') {
    return '';
  }
  const date = new Date(String(value));
  if (Number.isNaN(date.getTime())) {
    return '';
  }
  const pad = (n: number): string => String(n).padStart(2, '0');
  return `${pad(date.getDate())}/${pad(date.getMonth() + 1)}/${date.getFullYear()} `
    + `${pad(date.getHours())}:${pad(date.getMinutes())}`;
}

export function enumKey(prefix: string, value: unknown): string {
  return value === null || value === undefined || value === '' ? '' : `${prefix}${String(value)}`;
}

const POSITIVE = new Set(['ACTIVE', 'PASS', 'POSTED', 'RECONCILED', 'IN_STOCK', 'FINAL', 'RELEASED', 'COMPLETED']);
const WARNING = new Set([
  'PENDING', 'PENDING_APPROVAL', 'IN_QC', 'RECEIVING', 'PARTIAL_POSTED', 'READY_TO_DISPATCH',
  'IN_TRANSIT', 'REVIEWING', 'COUNTING', 'PROVISIONAL', 'PARTIAL', 'OPEN', 'RESERVED',
]);
const DANGER = new Set([
  'REJECTED', 'FAIL', 'BLOCKED', 'EXPIRED', 'CANCELLED', 'REVERSED', 'DISPOSED', 'ISSUED',
  'RECEIVED_WITH_DISCREPANCY', 'SOD_VIOLATION',
]);

/** Badge token from the shared ColorVariant set (no component-local variants). */
export function statusVariant(value: unknown): ColorVariant {
  const key = String(value ?? '').toUpperCase();
  if (POSITIVE.has(key)) return ColorVariant.SUCCESS;
  if (WARNING.has(key)) return ColorVariant.WARNING;
  if (DANGER.has(key)) return ColorVariant.DANGER;
  return ColorVariant.DEFAULT;
}
