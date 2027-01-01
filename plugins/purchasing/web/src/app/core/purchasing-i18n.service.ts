import { I18nService, LangCode } from '@shared';

type Dict = Record<string, string>;
let bundledVi: Dict = {};
let bundledEn: Dict = {};

export function seedPurchasingDictionaries(vi: Dict, en: Dict): void {
  bundledVi = vi;
  bundledEn = en;
}

export class PurchasingI18nService extends I18nService {
  override t(code: string, params?: Record<string, unknown>): string {
    const lang = this.currentLang();
    const dict = lang === LangCode.EN ? bundledEn : bundledVi;
    let text = dict?.[code];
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
