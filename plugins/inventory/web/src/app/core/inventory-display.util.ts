import { ColorVariant } from '@shared';
import { entityLabel } from '@shared';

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

function pad(n: number): string {
  return String(n).padStart(2, '0');
}

function parseDate(value: unknown): Date | null {
  if (value === null || value === undefined || value === '') {
    return null;
  }
  // Date-only values stay local (avoid UTC midnight shifting the day).
  const text = String(value);
  if (/^\d{4}-\d{2}-\d{2}$/.test(text)) {
    const [y, m, d] = text.split('-').map(Number);
    const date = new Date(y, m - 1, d);
    return Number.isNaN(date.getTime()) ? null : date;
  }
  const date = new Date(text);
  return Number.isNaN(date.getTime()) ? null : date;
}

/**
 * One deterministic format for BOTH vi and en: `dd/MM/yyyy HH:mm` (24h).
 * Invalid or empty input renders an empty cell (never raw ISO).
 */
export function formatDate(value: unknown, _lang?: string): string {
  const date = parseDate(value);
  if (!date) {
    return '';
  }
  return `${pad(date.getDate())}/${pad(date.getMonth() + 1)}/${date.getFullYear()} `
    + `${pad(date.getHours())}:${pad(date.getMinutes())}`;
}

/** Date-only display `dd/MM/yyyy` (date values never show a fake time). */
export function formatDateOnly(value: unknown): string {
  if (value === null || value === undefined || value === '') {
    return '';
  }
  const text = String(value);
  const match = /^(\d{4})-(\d{2})-(\d{2})/.exec(text);
  if (match) {
    return `${match[3]}/${match[2]}/${match[1]}`;
  }
  const date = parseDate(value);
  return date ? `${pad(date.getDate())}/${pad(date.getMonth() + 1)}/${date.getFullYear()}` : '';
}

/** `yyyy-MM`/`yyyy-MM-01` → `MM/yyyy`. */
export function formatMonth(value: unknown): string {
  if (value === null || value === undefined || value === '') {
    return '';
  }
  const match = /^(\d{4})-(\d{2})/.exec(String(value));
  return match ? `${match[2]}/${match[1]}` : formatDateOnly(value);
}

/** Local date as `yyyy-MM-dd` (date inputs / URL state). */
export function todayIso(): string {
  const now = new Date();
  return `${now.getFullYear()}-${pad(now.getMonth() + 1)}-${pad(now.getDate())}`;
}

export function firstOfMonthIso(): string {
  const now = new Date();
  return `${now.getFullYear()}-${pad(now.getMonth() + 1)}-01`;
}

/** `yyyy-MM-dd` → ISO instant at 00:00:00Z (start of day) or 23:59:59Z (end of day). */
export function toStartOfDayInstant(date: string): string {
  const raw = (date ?? '').trim();
  if (!raw) {
    return '';
  }
  if (/^\d{4}-\d{2}-\d{2}$/.test(raw)) {
    return new Date(`${raw}T00:00:00Z`).toISOString();
  }
  const parsed = new Date(raw);
  return Number.isNaN(parsed.getTime()) ? '' : parsed.toISOString();
}

export function toEndOfDayInstant(date: string): string {
  const raw = (date ?? '').trim();
  if (!raw) {
    return '';
  }
  if (/^\d{4}-\d{2}-\d{2}$/.test(raw)) {
    return new Date(`${raw}T23:59:59.999Z`).toISOString();
  }
  if (/^\d{4}-\d{2}$/.test(raw)) {
    return new Date(`${raw}-01T23:59:59.999Z`).toISOString();
  }
  const parsed = new Date(raw);
  return Number.isNaN(parsed.getTime()) ? '' : parsed.toISOString();
}

export function toInstantRange(from: string, to: string): { from?: string; to?: string } {
  const out: { from?: string; to?: string } = {};
  if (from?.trim()) {
    out.from = toStartOfDayInstant(from.trim());
  }
  if (to?.trim()) {
    out.to = toEndOfDayInstant(to.trim());
  }
  return out;
}

/** `yyyy-MM` → `yyyy-MM-01` (PeriodLockRequest.period_month is LocalDate). */
export function toPeriodMonthDate(month: string): string {
  const raw = (month ?? '').trim();
  if (/^\d{4}-\d{2}$/.test(raw)) {
    return `${raw}-01`;
  }
  return raw;
}

export function isUuid(value: unknown): boolean {
  return typeof value === 'string'
    && /^[0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12}$/i.test(value.trim());
}

export function hasUuid(value: unknown): boolean {
  return typeof value === 'string'
    && /[0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12}/i.test(value);
}

/** ASCII kebab-safe slug for stable DOM ids (business key only). */
export function slugKey(value: unknown): string {
  const raw = value === null || value === undefined ? '' : String(value);
  return raw.replace(/[^A-Za-z0-9_-]+/g, '-').replace(/^-+|-+$/g, '') || 'unknown';
}

export function dateRangeInvalid(from: string, to: string): boolean {
  return Boolean(from) && Boolean(to) && from > to;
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

export function errorMessageKey(code: string | null | undefined, fallback = 'inventory.error.INTERNAL_SERVER_ERROR'): string {
  const clean = (code ?? '').trim();
  return clean ? `inventory.error.${clean}` : fallback;
}

/** Canonical "mã - tên" display for a code/name pair (BUG-763). */
export function codeNameLabel(code?: string | null, name?: string | null): string {
  return entityLabel(code, name);
}

/** Format a latitude/longitude number to at most 6 decimals for inputs/status. */
export function formatCoordinate(value: number | string | null | undefined): string {
  if (value === null || value === undefined || value === '') {
    return '';
  }
  const n = Number(value);
  if (!Number.isFinite(n)) {
    return '';
  }
  return String(Number(n.toFixed(6)));
}

export interface LocationFieldErrors {
  latitude?: string;
  longitude?: string;
  address?: string;
}

/**
 * Client-side mirror of the backend warehouse location rules (DES-API-S13-004
 * §3.1): coordinates come as a complete pair, range-checked, address <= 512.
 */
export function validateLocationFields(
  latitudeRaw: string | null | undefined,
  longitudeRaw: string | null | undefined,
  addressRaw: string | null | undefined,
  t: (key: string, params?: Record<string, unknown>) => string,
): LocationFieldErrors {
  const latText = String(latitudeRaw ?? '').trim();
  const lngText = String(longitudeRaw ?? '').trim();
  const addressText = String(addressRaw ?? '').trim();
  const errors: LocationFieldErrors = {};
  const pairMessage = t('inventory.error.INV_COORDINATES_PAIR_REQUIRED');
  const hasLat = latText !== '';
  const hasLng = lngText !== '';
  if (hasLat !== hasLng) {
    if (hasLat) {
      errors.longitude = pairMessage;
    } else {
      errors.latitude = pairMessage;
    }
  } else if (!hasLat && !hasLng && addressText !== '') {
    errors.latitude = pairMessage;
  }
  if (hasLat) {
    const lat = Number(latText);
    if (!Number.isFinite(lat) || lat < -90 || lat > 90) {
      errors.latitude = t('inventory.error.INV_COORDINATES_OUT_OF_RANGE', { min: -90, max: 90 });
    }
  }
  if (hasLng) {
    const lng = Number(lngText);
    if (!Number.isFinite(lng) || lng < -180 || lng > 180) {
      errors.longitude = t('inventory.error.INV_COORDINATES_OUT_OF_RANGE', { min: -180, max: 180 });
    }
  }
  if (addressText.length > 512) {
    errors.address = t('inventory.error.INV_ADDRESS_TOO_LONG', { max: 512 });
  }
  return errors;
}

/** True when both coordinate strings parse to a valid WGS84 pair. */
export function validCoordinatePair(latitudeRaw: string | null | undefined, longitudeRaw: string | null | undefined): { lat: number; lng: number } | null {
  const latText = String(latitudeRaw ?? '').trim();
  const lngText = String(longitudeRaw ?? '').trim();
  if (!latText || !lngText) {
    return null;
  }
  const lat = Number(latText);
  const lng = Number(lngText);
  if (!Number.isFinite(lat) || !Number.isFinite(lng) || lat < -90 || lat > 90 || lng < -180 || lng > 180) {
    return null;
  }
  return { lat, lng };
}
