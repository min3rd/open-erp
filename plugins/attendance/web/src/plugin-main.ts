import { provideBrowserGlobalErrorListeners } from '@angular/core';
import { createCustomElement } from '@angular/elements';
import { createApplication } from '@angular/platform-browser';
import { HttpClient, provideHttpClient, withInterceptors } from '@angular/common/http';
import { firstValueFrom } from 'rxjs';
import { API_BASE_URL, I18nService, LangCode, authHeaderInterceptor } from '@shared';
import { AttendanceScreenComponent } from './app/attendance-screen.component';
import { AttendanceMenuItemComponent } from './app/attendance-menu-item.component';

async function preloadDictionaries(app: Awaited<ReturnType<typeof createApplication>>): Promise<void> {
  const http = app.injector.get(HttpClient);
  const i18n = app.injector.get(I18nService);
  for (const lang of [LangCode.VI, LangCode.EN]) {
    // Module output ships its dictionary beside main.js; the Core host also
    // serves /i18n for authenticated screens. The anonymous kiosk page uses the
    // same-origin static module dictionary.
    const urls = [
      `/modules/attendance/i18n/${lang}.json?_t=${Date.now()}`,
      `/i18n/${lang}.json?_t=${Date.now()}`,
    ];
    for (const url of urls) {
      try {
        const dictionary = await firstValueFrom(http.get<Record<string, string>>(url));
        if (dictionary) {
          i18n.setDictionary(lang, dictionary);
          break;
        }
      } catch {
        // Try the next source; I18nService still retries lazily.
      }
    }
  }
}

async function bootstrap(): Promise<void> {
  const app = await createApplication({
    providers: [
      provideBrowserGlobalErrorListeners(),
      provideHttpClient(withInterceptors([authHeaderInterceptor])),
      { provide: API_BASE_URL, useValue: '' },
    ],
  });
  await preloadDictionaries(app);
  customElements.define(
    'op-attendance-app',
    createCustomElement(AttendanceScreenComponent, { injector: app.injector }),
  );
  customElements.define(
    'op-attendance-menu-item',
    createCustomElement(AttendanceMenuItemComponent, { injector: app.injector }),
  );
}

void bootstrap();

