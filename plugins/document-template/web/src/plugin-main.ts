import { provideBrowserGlobalErrorListeners } from '@angular/core';
import { createCustomElement } from '@angular/elements';
import { createApplication } from '@angular/platform-browser';
import { provideHttpClient, withInterceptors } from '@angular/common/http';
import { API_BASE_URL, authHeaderInterceptor } from '@shared';
import { DocumentTemplateAppComponent } from './app/document-template-app.component';
import { OutputDrawerComponent } from './app/drawers/output-drawer.component';

async function bootstrap(): Promise<void> {
  const app = await createApplication({
    providers: [
      provideBrowserGlobalErrorListeners(),
      provideHttpClient(withInterceptors([authHeaderInterceptor])),
      { provide: API_BASE_URL, useValue: '' },
    ],
  });
  if (!customElements.get('op-document-template-app')) {
    customElements.define(
      'op-document-template-app',
      createCustomElement(DocumentTemplateAppComponent, { injector: app.injector }),
    );
  }
  if (!customElements.get('op-doctpl-output-drawer')) {
    customElements.define(
      'op-doctpl-output-drawer',
      createCustomElement(OutputDrawerComponent, { injector: app.injector }),
    );
  }
}

void bootstrap();
