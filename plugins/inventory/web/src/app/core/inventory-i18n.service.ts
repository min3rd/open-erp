import { I18nService, LangCode } from '@shared';

type Dictionary = Record<string, string>;

let bundledVi: Dictionary = {};
let bundledEn: Dictionary = {};

/** Seed the plugin-owned dictionaries before Angular instantiates the service. */
export function seedInventoryDictionaries(vi: Dictionary, en: Dictionary): void {
  bundledVi = vi;
  bundledEn = en;
}

/**
 * Plugin-local i18n service (DES-UI §6 / AC-19).
 *
 * The shared `I18nService` loads the HOST document's `i18n/<lang>.json` in its
 * constructor and may overwrite `setDictionary()` later (initial load, stale
 * uppercase-key self-heal, language refresh). The host dictionary is the Core
 * dictionary and has no `inventory.*` keys, so `t()` then falls back to `en`
 * or returns the raw key on screen.
 *
 * Resolving the plugin's own bundled keys first makes inventory labels
 * language-correct and raw-key-free regardless of host dictionary timing.
 * Shared/Core keys still go through the base service.
 */
export class InventoryI18nService extends I18nService {
  override t(code: string, params?: Record<string, unknown>): string {
    // Read the language signal so effects/pipes re-evaluate on language change.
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
