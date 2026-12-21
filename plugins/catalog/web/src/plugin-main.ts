import { provideBrowserGlobalErrorListeners } from '@angular/core';
import { createCustomElement } from '@angular/elements';
import { createApplication } from '@angular/platform-browser';
import { provideRouter, withDisabledInitialNavigation } from '@angular/router';
import { PlatformLocation } from '@angular/common';
import { provideHttpClient, withInterceptors } from '@angular/common/http';
import { MemoryPlatformLocation } from './app/core/memory-platform-location';

import { CatalogPluginShellComponent } from './app/catalog-plugin-shell.component';
import { CatalogAdminComponent } from './app/features/catalog/catalog-admin.component';
import { CatalogScope } from './app/core/services/catalog-admin.service';
import { authHeaderInterceptor, MODULE_PERMISSION_CHECKER, API_BASE_URL } from '@shared';
import { pluginPermissionChecker } from './app/core/plugin-permission-checker';

async function bootstrap(): Promise<void> {
  const app = await createApplication({
    providers: [
      provideBrowserGlobalErrorListeners(),
      // The Core host owns the initial route: it mounts the web component with
      // the deep-linked list state (filter/sort/page). The plugin router must
      // not run its own `/` -> default redirect first, otherwise the default
      // state overwrites the host route on F5/deep links (BUG-309).
      provideRouter(
        [
          {
            path: '',
            pathMatch: 'full',
            redirectTo: 'all/-/100/1/-/list',
          },
          {
            path: ':filter/:sort/:pageSize/:page/:id/:mode',
            component: CatalogAdminComponent,
            data: { catalogScope: CatalogScope.TENANT },
          },
          {
            path: '**',
            component: CatalogAdminComponent,
            data: { catalogScope: CatalogScope.TENANT },
          },
        ],
        withDisabledInitialNavigation(),
      ),
      provideHttpClient(withInterceptors([authHeaderInterceptor])),
      { provide: PlatformLocation, useClass: MemoryPlatformLocation },
      {
        provide: API_BASE_URL,
        useValue: '',
      },
      {
        provide: MODULE_PERMISSION_CHECKER,
        useValue: pluginPermissionChecker,
      },
    ],
  });
  customElements.define(
    'op-catalog-app',
    createCustomElement(CatalogPluginShellComponent, { injector: app.injector }),
  );
}

void bootstrap();
