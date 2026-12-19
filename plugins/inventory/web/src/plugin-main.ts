import { provideBrowserGlobalErrorListeners } from '@angular/core';
import { createCustomElement } from '@angular/elements';
import { createApplication } from '@angular/platform-browser';
import { provideRouter, withDisabledInitialNavigation } from '@angular/router';
import { PlatformLocation } from '@angular/common';
import { provideHttpClient, withInterceptors } from '@angular/common/http';
import { API_BASE_URL, I18nService, LangCode, authHeaderInterceptor } from '@shared';

import { InventoryPluginShellComponent } from './app/inventory-plugin-shell.component';
import { InventoryListScreenComponent } from './app/screens/inventory-list-screen.component';
import { InventoryHomeScreenComponent } from './app/screens/inventory-home-screen.component';
import { InventoryPolicyScreenComponent } from './app/screens/inventory-policy-screen.component';
import { InventoryAuditScreenComponent } from './app/screens/inventory-audit-screen.component';
import { MemoryPlatformLocation } from './app/core/memory-platform-location';
import { MODULE_PERMISSION_CHECKER } from '@shared';
import { pluginPermissionChecker } from './app/core/plugin-permission-checker';
import { InventoryI18nService, seedInventoryDictionaries } from './app/core/inventory-i18n.service';
import viDictionary from './i18n/vi.json';
import enDictionary from './i18n/en.json';

seedInventoryDictionaries(
  viDictionary as Record<string, string>,
  enDictionary as Record<string, string>,
);

/** 10 list/data screens rendered by the generic list coordinator. */
const LIST_SCREEN_ROUTES = [
  'warehouses',
  'skus',
  'lots',
  'stock',
  'receipts',
  'issues',
  'transfers',
  'stocktakes',
  'stock-card',
  'reports',
  'period-locks',
];

/** Legacy/singular segments normalized to the canonical 14 screens. */
const ALIAS_ROUTES: Array<{ path: string; canonical: string }> = [
  { path: 'overview', canonical: 'home' },
  { path: 'start', canonical: 'home' },
  { path: 'warehouse', canonical: 'warehouses' },
  { path: 'sku', canonical: 'skus' },
  { path: 'lot', canonical: 'lots' },
  { path: 'stocks', canonical: 'stock' },
  { path: 'stockcard', canonical: 'stock-card' },
  { path: 'receipt', canonical: 'receipts' },
  { path: 'issue', canonical: 'issues' },
  { path: 'transfer', canonical: 'transfers' },
  { path: 'stocktake', canonical: 'stocktakes' },
  { path: 'report', canonical: 'reports' },
  { path: 'period', canonical: 'period-locks' },
  { path: 'period-lock', canonical: 'period-locks' },
  { path: 'config', canonical: 'policy' },
  { path: 'policies', canonical: 'policy' },
  { path: 'audit-log', canonical: 'audit' },
];

async function bootstrap(): Promise<void> {
  const app = await createApplication({
    providers: [
      provideBrowserGlobalErrorListeners(),
      provideRouter(
        [
          { path: '', pathMatch: 'full', redirectTo: 'home' },
          { path: 'home', component: InventoryHomeScreenComponent },
          { path: 'policy', component: InventoryPolicyScreenComponent },
          { path: 'audit', component: InventoryAuditScreenComponent },
          ...LIST_SCREEN_ROUTES.map((key) => ({
            path: key,
            component: InventoryListScreenComponent,
            data: { screenKey: key },
          })),
          ...ALIAS_ROUTES.map((alias) => ({
            path: alias.path,
            redirectTo: alias.canonical,
            pathMatch: 'full' as const,
          })),
          { path: '**', redirectTo: 'home' },
        ],
        withDisabledInitialNavigation(),
      ),
      provideHttpClient(withInterceptors([authHeaderInterceptor])),
      { provide: PlatformLocation, useClass: MemoryPlatformLocation },
      { provide: API_BASE_URL, useValue: '' },
      { provide: MODULE_PERMISSION_CHECKER, useValue: pluginPermissionChecker },
      { provide: I18nService, useClass: InventoryI18nService },
    ],
  });

  // The plugin owns its dictionaries (DES-UI §6). Registering them into the
  // plugin-local I18nService keeps vi/en complete without touching Core assets.
  const i18n = app.injector.get(I18nService);
  await i18n.loadDictionaries();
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
