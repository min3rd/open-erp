import { provideBrowserGlobalErrorListeners } from '@angular/core';
import { createCustomElement } from '@angular/elements';
import { createApplication } from '@angular/platform-browser';
import { PlatformLocation } from '@angular/common';
import { provideHttpClient, withInterceptors } from '@angular/common/http';
import { API_BASE_URL, I18nService, LangCode, authHeaderInterceptor } from '@shared';

import { PurchasingPluginShellComponent } from './app/purchasing-plugin-shell.component';
import { MemoryPlatformLocation } from './app/core/memory-platform-location';
import { PurchasingI18nService, seedPurchasingDictionaries } from './app/core/purchasing-i18n.service';

import viDictionary from './i18n/vi.json';
import enDictionary from './i18n/en.json';
import zhCnDictionary from './i18n/zh-CN.json';
import jaDictionary from './i18n/ja.json';
import koDictionary from './i18n/ko.json';
import esDictionary from './i18n/es.json';
import frDictionary from './i18n/fr.json';
import deDictionary from './i18n/de.json';
import ptBrDictionary from './i18n/pt-BR.json';
import ruDictionary from './i18n/ru.json';
import arDictionary from './i18n/ar.json';
import thDictionary from './i18n/th.json';
import idDictionary from './i18n/id.json';

const ALL_DICTIONARIES: Record<LangCode, Record<string, string>> = {
  [LangCode.VI]: viDictionary as Record<string, string>,
  [LangCode.EN]: enDictionary as Record<string, string>,
  [LangCode.ZH_CN]: zhCnDictionary as Record<string, string>,
  [LangCode.JA]: jaDictionary as Record<string, string>,
  [LangCode.KO]: koDictionary as Record<string, string>,
  [LangCode.ES]: esDictionary as Record<string, string>,
  [LangCode.FR]: frDictionary as Record<string, string>,
  [LangCode.DE]: deDictionary as Record<string, string>,
  [LangCode.PT_BR]: ptBrDictionary as Record<string, string>,
  [LangCode.RU]: ruDictionary as Record<string, string>,
  [LangCode.AR]: arDictionary as Record<string, string>,
  [LangCode.TH]: thDictionary as Record<string, string>,
  [LangCode.ID]: idDictionary as Record<string, string>,
};

seedPurchasingDictionaries(ALL_DICTIONARIES);

async function bootstrap(): Promise<void> {
  const app = await createApplication({
    providers: [
      provideBrowserGlobalErrorListeners(),
      provideHttpClient(withInterceptors([authHeaderInterceptor])),
      { provide: PlatformLocation, useClass: MemoryPlatformLocation },
      { provide: API_BASE_URL, useValue: '' },
      { provide: I18nService, useClass: PurchasingI18nService },
    ],
  });

  const i18n = app.injector.get(I18nService);
  await i18n.loadDictionaries();
  for (const [lang, dict] of Object.entries(ALL_DICTIONARIES)) {
    i18n.setDictionary(lang as LangCode, dict);
  }

  if (!customElements.get('op-purchasing-app')) {
    customElements.define(
      'op-purchasing-app',
      createCustomElement(PurchasingPluginShellComponent, { injector: app.injector }),
    );
  }
}

void bootstrap();
