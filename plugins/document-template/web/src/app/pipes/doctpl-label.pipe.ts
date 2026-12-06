import { Pipe, PipeTransform, inject } from '@angular/core';
import { I18nService } from '@shared';

const ENUM_GROUPS: Record<string, string> = {
  scope: 'doctpl_scope',
  designer: 'doctpl_designer',
  status: 'doctpl_status',
  action: 'doctpl_action',
  batch_status: 'doctpl_batch_status',
  batch_type: 'doctpl_batch_type',
  email_status: 'doctpl_email_status',
  trigger: 'doctpl_trigger',
  verify: 'doctpl_verify',
  provider: 'doctpl_mail_provider',
  source_kind: 'doctpl_source_kind',
  cardinality: 'doctpl_cardinality',
  watermark: 'doctpl_watermark',
  format: 'doctpl_format',
  paper: 'doctpl_paper',
  lang: 'doctpl_lang',
  field_type: 'doctpl_field_type',
  join: 'doctpl_join',
  missing: 'doctpl_missing',
  asset_type: 'doctpl_asset_type',
  bounce: 'doctpl_bounce',
  sod_mode: 'doctpl_sod_mode',
  sort_dir: 'doctpl_sort',
};

const BARE_GROUPS: Record<string, string> = {
  source_type: 'doctpl.source.type.',
  element: 'doctpl.element.',
  source_status: 'doctpl.source.status.',
  sensitivity: 'doctpl.sensitivity.',
  severity: 'doctpl.severity.',
  audit_event: 'doctpl.audit.event.',
  verify_source: 'doctpl.verify.sourceStatus.',
  verify_warning: 'doctpl.verify.warning.',
};

/**
 * Translates a closed enum value through the dictionary. When a key is missing
 * the dictionary fallback (`doctpl.common.unknown`) is shown instead of the raw
 * code, so no raw enum ever reaches the screen.
 */
@Pipe({ name: 'doctplLabel', standalone: true, pure: false })
export class DoctplLabelPipe implements PipeTransform {
  private i18n = inject(I18nService);

  transform(value: unknown, kind: string, params?: Record<string, unknown>): string {
    if (value === null || value === undefined || value === '') {
      return this.lookup('doctpl.common.none', params);
    }
    const raw = String(value);
    if (kind === 'yesno') {
      return this.lookup(raw === 'true' || raw === '1' ? 'doctpl.common.yes' : 'doctpl.common.no', params);
    }
    if (kind === 'active') {
      return this.lookup(raw === 'true' ? 'doctpl.status.active' : 'doctpl.status.inactive', params);
    }
    if (kind === 'copy') {
      const number = Number(value);
      return this.lookup(number > 0 ? 'doctpl.copy.nth' : 'doctpl.copy.original', { n: number });
    }
    let normalized = raw;
    if (kind === 'lang') {
      normalized = raw.toUpperCase();
    } else if (kind === 'bounce') {
      const lower = raw.toLowerCase();
      normalized = lower === 'permanent' || lower === 'hard' ? 'HARD'
        : lower === 'transient' || lower === 'soft' ? 'SOFT' : 'UNKNOWN';
    }
    const key = this.keyFor(kind, normalized);
    if (!key) {
      return this.lookup('doctpl.common.unknown', params);
    }
    const text = this.i18n.t(key, params);
    return text === key ? this.lookup('doctpl.common.unknown', params) : text;
  }

  private keyFor(kind: string, value: string): string {
    if (ENUM_GROUPS[kind]) {
      return `enum.${ENUM_GROUPS[kind]}.${value}`;
    }
    if (BARE_GROUPS[kind]) {
      return `${BARE_GROUPS[kind]}${value}`;
    }
    return '';
  }

  private lookup(key: string, params?: Record<string, unknown>): string {
    const text = this.i18n.t(key, params);
    if (text !== key) {
      return text;
    }
    if (key !== 'doctpl.common.unknown') {
      return this.i18n.t('doctpl.common.unknown', params);
    }
    return text;
  }
}

/** Normalises any API/diagnostic code into `doctpl.error.<CODE>` with fallback. */
@Pipe({ name: 'doctplError', standalone: true, pure: false })
export class DoctplErrorPipe implements PipeTransform {
  private i18n = inject(I18nService);

  transform(code: string | null | undefined, params?: Record<string, unknown>): string {
    const key = this.resolveKey(code);
    const text = this.i18n.t(key, params);
    if (text !== key) {
      return text;
    }
    const fallbackKey = 'doctpl.error.unexpected';
    const fallback = this.i18n.t(fallbackKey, params);
    return fallback !== fallbackKey ? fallback : this.i18n.t('doctpl.error.generic', params);
  }

  resolveKey(code: string | null | undefined): string {
    if (!code) {
      return 'doctpl.error.unexpected';
    }
    const candidate = code.startsWith('doctpl.') ? code : `doctpl.error.${code}`;
    return this.i18n.t(candidate) !== candidate ? candidate : 'doctpl.error.unexpected';
  }
}
