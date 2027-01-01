import { ColorVariant, I18nService } from '@shared';

/** Map any backend purchasing status/enum code to its i18n label. */
export function statusLabel(i18n: I18nService, code: string | null | undefined): string {
  if (!code) {
    return '—';
  }
  const normalized = String(code).trim().toUpperCase();
  const key = `PUR_STATUS_${normalized}`;
  const translated = i18n.t(key);
  return translated && translated !== key ? translated : String(code);
}

/** Semantic ColorVariant for shared <app-badge>. */
export function statusBadgeVariant(code: string | null | undefined): ColorVariant {
  const s = String(code ?? '').trim().toUpperCase();
  if (
    [
      'ACTIVE',
      'APPROVED',
      'CONFIRMED',
      'MATCHED',
      'PAID',
      'POSTED',
      'RETURNED',
      'AWARDED',
      'FULLY_RECEIVED',
      'APPLIED',
      'READY_FOR_PAYMENT',
    ].includes(s)
  ) {
    return ColorVariant.SUCCESS;
  }
  if (
    [
      'BLACKLISTED',
      'REJECTED',
      'BLOCKED_MISMATCH',
      'BLOCKED_BOTH',
      'BLOCKED_PRICE',
      'BLOCKED_QTY',
      'BOTH_EXCEEDED',
      'PRICE_EXCEEDED',
      'QTY_EXCEEDED',
      'CANCELLED',
      'REVERSED',
      'EXHAUSTED',
      'OVER_90',
    ].includes(s)
  ) {
    return ColorVariant.DANGER;
  }
  if (
    [
      'PENDING_APPROVAL',
      'PENDING',
      'WATCH',
      'WAITING_WAREHOUSE',
      'WAITING_RECEIPT',
      'PARTIALLY_RECEIVED',
      'PARTIALLY_PAID',
      'PARTIALLY_APPLIED',
      'EVALUATING',
      'QUOTING',
      'OVERRIDE_APPROVED',
      'DAYS_31_60',
      'DAYS_61_90',
    ].includes(s)
  ) {
    return ColorVariant.WARNING;
  }
  if (['ORDERED', 'SENT', 'PROBATION', 'DAYS_1_30'].includes(s)) {
    return ColorVariant.INFO;
  }
  return ColorVariant.DEFAULT;
}

export function formatMoney(value: unknown, locale = 'vi-VN'): string {
  const num = Number(value ?? 0);
  if (!Number.isFinite(num)) {
    return '0';
  }
  return new Intl.NumberFormat(locale, { maximumFractionDigits: 0 }).format(num);
}

export function formatDate(value: unknown): string {
  if (!value) {
    return '—';
  }
  const s = String(value);
  return s.length >= 10 ? s.slice(0, 10) : s;
}

export function formatPct(value: unknown): string {
  const num = Number(value ?? 0);
  if (!Number.isFinite(num)) {
    return '0%';
  }
  return `${num.toFixed(1)}%`;
}

export function extractApiError(i18n: I18nService, err: any): string {
  const code = err?.error?.code;
  if (code) {
    const translated = i18n.t(String(code), err?.error?.params);
    if (translated && translated !== code) {
      return translated;
    }
  }
  const message = err?.error?.message;
  if (message && typeof message === 'string') {
    return message;
  }
  return i18n.t('PUR_COMMON_ERROR_ACTION');
}
