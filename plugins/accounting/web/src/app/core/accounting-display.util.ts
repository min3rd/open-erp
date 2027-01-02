import { ColorVariant, I18nService } from '@shared';

export function formatMoney(value: unknown, currency = 'VND'): string {
  const num = Number(value ?? 0);
  if (Number.isNaN(num)) return '0';
  const digits = currency === 'VND' ? 0 : 2;
  return new Intl.NumberFormat('vi-VN', {
    minimumFractionDigits: digits,
    maximumFractionDigits: digits,
  }).format(num);
}

export function statusBadgeVariant(status: unknown): ColorVariant {
  const s = String(status ?? '').toUpperCase();
  if (['ACTIVE', 'APPROVED', 'EXECUTED', 'POSTED', 'SETTLED', 'MATCHED', 'AUDITED_PUBLISHED', 'FILED', 'CLOSED', 'OPEN'].includes(s)) {
    return ColorVariant.SUCCESS;
  }
  if (['PENDING_APPROVAL', 'PARTIAL', 'PARTIALLY_SETTLED', 'SELF_PREPARED', 'DRAFTING', 'SOFT_LOCKED', 'UNDER_AUDIT_REVIEW', 'UNMATCHED', 'IN_PROGRESS'].includes(s)) {
    return ColorVariant.WARNING;
  }
  if (['REJECTED', 'REVERSED', 'HARD_LOCKED', 'CANCELLED', 'DISPOSED', 'FAILED_MAPPING'].includes(s)) {
    return ColorVariant.DANGER;
  }
  return ColorVariant.DEFAULT;
}

export function statusLabel(i18n: I18nService, status: unknown): string {
  const s = String(status ?? '').toUpperCase();
  if (!s) return '-';
  const key = `ACC_STATUS_${s}`;
  const t = i18n.t(key);
  return t === key ? s : t;
}

export function extractApiError(i18n: I18nService, err: any): string {
  const code = err?.error?.code;
  if (code) {
    const key = `ACC_ERR_${code}`;
    const localized = i18n.t(key);
    if (localized !== key) return localized;
  }
  return err?.error?.message || i18n.t('ACC_COMMON_ERROR');
}
