import { Injectable, inject } from '@angular/core';
import { ApiErrorResponse, ApiFieldError, I18nService } from '@shared';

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

/** `CRM_LEAD_NOT_FOUND` → `crm.error.lead_not_found` (DES-API §3 error catalog). */
export function crmErrorI18nKey(code: string | null | undefined): string {
  const clean = (code ?? '').trim().toUpperCase() || 'INTERNAL_SERVER_ERROR';
  const normalized = clean.startsWith('CRM_') ? clean.slice(4) : clean;
  return `crm.error.${normalized.toLowerCase()}`;
}

export function translateCrmKey(
  i18n: I18nService,
  key: string,
  params?: Record<string, unknown>,
  fallbackKey = 'crm.error.internal_server_error',
): string {
  const translated = i18n.t(key, params);
  if (translated && translated !== key) {
    return translated;
  }
  const fallback = i18n.t(fallbackKey, params);
  return fallback && fallback !== fallbackKey ? fallback : i18n.t('COMMON_ERROR');
}

/**
 * Maps typed API error codes to CRM i18n keys (never shows raw technical
 * messages, UUIDs or English backend text to the user).
 */
@Injectable({ providedIn: 'root' })
export class CrmErrorMapper {
  private i18n = inject(I18nService);

  messageFor(code: string | null | undefined, params?: Record<string, unknown>): string {
    return translateCrmKey(this.i18n, crmErrorI18nKey(code), params);
  }

  map(err: ApiErrorResponse | null | undefined): MappedError {
    const code = (err?.code ?? '').trim() || 'INTERNAL_SERVER_ERROR';
    const params = (err?.params ?? {}) as Record<string, unknown>;
    const fields: MappedFieldError[] = (err?.errors ?? []).map((item: ApiFieldError) => {
      const fieldCode = (item?.code ?? code).trim() || code;
      const fieldParams = (item?.params ?? {}) as Record<string, unknown>;
      const key = crmErrorI18nKey(fieldCode);
      return {
        field: item?.field ?? '',
        code: fieldCode,
        params: fieldParams,
        key,
        message: translateCrmKey(this.i18n, key, fieldParams),
      };
    });
    const key = crmErrorI18nKey(code);
    return {
      code,
      key,
      message: translateCrmKey(this.i18n, key, params),
      params,
      fields,
    };
  }

  text(err: ApiErrorResponse | null | undefined): string {
    return this.map(err).message;
  }

  /** Field error text for a specific field, or null when the field is valid. */
  fieldMessage(mapped: MappedError | null, field: string): string | null {
    if (!mapped) {
      return null;
    }
    const match = mapped.fields.find((item) => item.field === field);
    if (match) {
      return match.message;
    }
    if (mapped.code === 'CRM_REFERRER_INVALID' && field.startsWith('referrer_')) {
      return mapped.message;
    }
    return null;
  }
}
