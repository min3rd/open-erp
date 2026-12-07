import { provideBrowserGlobalErrorListeners } from '@angular/core';
import { createCustomElement } from '@angular/elements';
import { createApplication } from '@angular/platform-browser';
import { provideHttpClient, withInterceptors } from '@angular/common/http';
import { API_BASE_URL, I18nService, authHeaderInterceptor } from '@shared';
import { OfficeI18nService } from './app/core/i18n/office-i18n.service';
import { OfficeWebappComponent } from './app/office-webapp.component';

async function bootstrap(): Promise<void> {
  const app = await createApplication({
    providers: [
      provideBrowserGlobalErrorListeners(),
      provideHttpClient(withInterceptors([authHeaderInterceptor])),
      { provide: API_BASE_URL, useValue: '' },
      { provide: I18nService, useClass: OfficeI18nService },
    ],
  });
  if (!customElements.get('op-office-webapp-app')) {
    customElements.define(
      'op-office-webapp-app',
      createCustomElement(OfficeWebappComponent, { injector: app.injector }),
    );
  }
}

void bootstrap();
