import { I18nService, LangCode } from '@shared';

type Dict = Record<string, string>;
const bundled = new Map<LangCode, Dict>();

export function seedPurchasingDictionaries(dicts: Partial<Record<LangCode, Dict>>): void {
  bundled.clear();
  for (const [lang, dict] of Object.entries(dicts)) {
    if (dict) {
      bundled.set(lang as LangCode, dict);
    }
  }
}

export class PurchasingI18nService extends I18nService {
  override t(code: string, params?: Record<string, unknown>): string {
    const lang = this.currentLang();
    const dict = bundled.get(lang) ?? bundled.get(LangCode.EN);
    let text = dict?.[code] ?? bundled.get(LangCode.EN)?.[code];
    if (!text) {
      return super.t(code, params as Record<string, any> | undefined);
    }
    if (params) {
      for (const [k, v] of Object.entries(params)) {
        text = text.replace(new RegExp(`\\{${k}\\}`, 'g'), String(v));
      }
    }
    return text;
  }
}
