import { provideBrowserGlobalErrorListeners } from '@angular/core';
import { createCustomElement } from '@angular/elements';
import { createApplication } from '@angular/platform-browser';
import { provideRouter, withDisabledInitialNavigation } from '@angular/router';
import { PlatformLocation } from '@angular/common';
import { provideHttpClient, withInterceptors } from '@angular/common/http';
import { API_BASE_URL, I18nService, LangCode, authHeaderInterceptor } from '@shared';

import { InventoryPluginShellComponent } from './app/inventory-plugin-shell.component';
import { InventoryListScreenComponent } from './app/screens/inventory-list-screen.component';
import { MemoryPlatformLocation } from './app/core/memory-platform-location';
import { PLUGIN_PERMISSION_CHECKER } from '@shared';
import { pluginPermissionChecker } from './app/core/plugin-permission-checker';
import viDictionary from './i18n/vi.json';
import enDictionary from './i18n/en.json';

const SCREEN_ROUTES = [
  'warehouses',
  'skus',
  'stock',
  'receipts',
  'issues',
  'transfers',
  'stocktakes',
  'stock-card',
  'reports',
  'period-locks',
];

async function bootstrap(): Promise<void> {
  const app = await createApplication({
    providers: [
      provideBrowserGlobalErrorListeners(),
      provideRouter(
        [
          { path: '', pathMatch: 'full', redirectTo: 'stock' },
          ...SCREEN_ROUTES.map((key) => ({
            path: key,
            component: InventoryListScreenComponent,
            data: { screenKey: key },
          })),
          { path: '**', component: InventoryListScreenComponent, data: { screenKey: 'stock' } },
        ],
        withDisabledInitialNavigation(),
      ),
      provideHttpClient(withInterceptors([authHeaderInterceptor])),
      { provide: PlatformLocation, useClass: MemoryPlatformLocation },
      { provide: API_BASE_URL, useValue: '' },
      { provide: PLUGIN_PERMISSION_CHECKER, useValue: pluginPermissionChecker },
    ],
  });

  // The plugin owns its dictionaries (DES-UI §6). Registering them into the
  // plugin-local I18nService keeps vi/en complete without touching Core assets.
  const i18n = app.injector.get(I18nService);
  i18n.setDictionary(LangCode.VI, viDictionary as Record<string, string>);
  i18n.setDictionary(LangCode.EN, enDictionary as Record<string, string>);

  if (!customElements.get('op-inventory-app')) {
    customElements.define(
      'op-inventory-app',
      createCustomElement(InventoryPluginShellComponent, { injector: app.injector }),
    );
  }
}

void bootstrap();
