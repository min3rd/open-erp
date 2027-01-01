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

seedPurchasingDictionaries(
  viDictionary as Record<string, string>,
  enDictionary as Record<string, string>,
);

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
  i18n.setDictionary(LangCode.VI, viDictionary as Record<string, string>);
  i18n.setDictionary(LangCode.EN, enDictionary as Record<string, string>);

  if (!customElements.get('op-purchasing-app')) {
    customElements.define(
      'op-purchasing-app',
      createCustomElement(PurchasingPluginShellComponent, { injector: app.injector }),
    );
  }
}

void bootstrap();
