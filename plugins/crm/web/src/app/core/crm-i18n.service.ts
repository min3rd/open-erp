import { I18nService, LangCode } from '@shared';

type Dictionary = Record<string, string>;

let bundledVi: Dictionary = {};
let bundledEn: Dictionary = {};

/** Seed the CRM-owned dictionaries before Angular instantiates the service. */
export function seedCrmDictionaries(vi: Dictionary, en: Dictionary): void {
  bundledVi = vi;
  bundledEn = en;
}

/**
 * Module-local i18n service (DES-UI-S14-001 §7 / TASK-804 shell).
 * Resolves the CRM bundle keys first and falls back to the host dictionary for
 * shared/Core keys, mirroring the other module shells.
 */
export class CrmI18nService extends I18nService {
  override t(code: string, params?: Record<string, unknown>): string {
    const lang = this.currentLang();
    const bundled = lang === LangCode.EN ? bundledEn : bundledVi;
    let text = bundled?.[code];
    if (!text) {
      return super.t(code, params as Record<string, any> | undefined);
    }
    if (params) {
      for (const [key, value] of Object.entries(params)) {
        text = text.replace(new RegExp(`\\{${key}\\}`, 'g'), String(value));
      }
    }
    return text;
  }
}
