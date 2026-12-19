import { Injectable, inject } from '@angular/core';
import { ApiErrorResponse, ApiFieldError, I18nService } from '@shared';
import { formatDate, formatDateOnly } from './inventory-display.util';

export interface MappedFieldError {
  field: string;
  code: string;
  params: Record<string, unknown>;
  key: string;
  message: string;
}

export interface MappedError {
  code: string;
  key: string;
  message: string;
  params: Record<string, unknown>;
  fields: MappedFieldError[];
}

/**
 * Translates a dictionary key with a safe fallback. Missing keys never leak to
 * screen: callers always get the fallback text (AC-18, 100% i18n).
 */
export function translateWithFallback(
  i18n: I18nService,
  key: string,
  params?: Record<string, unknown>,
  fallbackKey = 'inventory.error.INTERNAL_SERVER_ERROR',
): string {
  const translated = i18n.t(key, params);
  if (translated && translated !== key) {
    return translated;
  }
  const fallback = i18n.t(fallbackKey, params);
  return fallback && fallback !== fallbackKey ? fallback : i18n.t('inventory.error.INTERNAL_SERVER_ERROR');
}

const ISO_DATE_KEYS = new Set(['closed_until', 'posting_at', 'created_at', 'unlocked_at', 'resolved_at', 'frozen_at']);
const DATE_ONLY_KEYS = new Set(['from', 'to', 'expiry_date', 'period_month']);

/** Formats ISO params for display (never show raw ISO/UUID through error text). */
export function formatErrorParams(params?: Record<string, unknown>): Record<string, unknown> {
  const out: Record<string, unknown> = {};
  if (!params) {
    return out;
  }
  for (const [key, value] of Object.entries(params)) {
    if (value === null || value === undefined) {
      continue;
    }
    if (typeof value === 'string') {
      if (ISO_DATE_KEYS.has(key) && !Number.isNaN(Date.parse(value))) {
        out[key] = formatDate(value);
        continue;
      }
      if (DATE_ONLY_KEYS.has(key) && /^\d{4}-\d{2}-\d{2}/.test(value)) {
        out[key] = key === 'period_month' && /^\d{4}-\d{2}$/.test(value)
          ? value.split('-').reverse().join('/')
          : formatDateOnly(value);
        continue;
      }
    }
    out[key] = value;
  }
  return out;
}

@Injectable({ providedIn: 'root' })
export class InventoryErrorMapper {
  private i18n = inject(I18nService);

  messageFor(code: string | null | undefined, params?: Record<string, unknown>): string {
    const clean = (code ?? '').trim() || 'INTERNAL_SERVER_ERROR';
    const key = `inventory.error.${clean}`;
    return translateWithFallback(this.i18n, key, formatErrorParams(params));
  }

  /** Map a typed ApiErrorResponse (never uses the raw English `message`). */
  map(err: ApiErrorResponse | null | undefined): MappedError {
    const code = (err?.code ?? '').trim() || 'INTERNAL_SERVER_ERROR';
    const key = `inventory.error.${code}`;
    const params = formatErrorParams(err?.params);
    const fields: MappedFieldError[] = (err?.errors ?? []).map((item: ApiFieldError) => {
      const fieldCode = (item?.code ?? code).trim() || code;
      const fieldParams = formatErrorParams(item?.params);
      return {
        field: item?.field ?? '',
        code: fieldCode,
        params: fieldParams,
        key: `inventory.error.${fieldCode}`,
        message: translateWithFallback(this.i18n, `inventory.error.${fieldCode}`, fieldParams),
      };
    });
    return {
      code,
      key,
      message: translateWithFallback(this.i18n, key, params),
      params,
      fields,
    };
  }

  /** Safe one-line error text for toasts / banners. */
  text(err: ApiErrorResponse | null | undefined): string {
    return this.map(err).message;
  }
}
