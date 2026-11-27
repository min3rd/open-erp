import { provideBrowserGlobalErrorListeners } from '@angular/core';
import { createCustomElement } from '@angular/elements';
import { createApplication } from '@angular/platform-browser';
import { provideHttpClient, withInterceptors } from '@angular/common/http';
import { API_BASE_URL, authHeaderInterceptor } from '@shared';
import { OfficeWebappComponent } from './app/office-webapp.component';

async function bootstrap(): Promise<void> {
  const app = await createApplication({
    providers: [
      provideBrowserGlobalErrorListeners(),
      provideHttpClient(withInterceptors([authHeaderInterceptor])),
      { provide: API_BASE_URL, useValue: '' },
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
