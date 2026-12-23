import { provideBrowserGlobalErrorListeners } from '@angular/core';
import { createCustomElement } from '@angular/elements';
import { createApplication } from '@angular/platform-browser';
import { provideRouter, withDisabledInitialNavigation } from '@angular/router';
import { PlatformLocation } from '@angular/common';
import { provideHttpClient, withInterceptors } from '@angular/common/http';
import { API_BASE_URL, I18nService, LangCode, MODULE_PERMISSION_CHECKER, authHeaderInterceptor } from '@shared';

import { CrmPluginShellComponent } from './app/crm-plugin-shell.component';
import { CrmHomeScreenComponent } from './app/screens/crm-home-screen.component';
import { MemoryPlatformLocation } from './app/core/memory-platform-location';
import { crmPermissionChecker } from './app/core/plugin-permission-checker';
import { CrmI18nService, seedCrmDictionaries } from './app/core/crm-i18n.service';
import viDictionary from './i18n/vi.json';
import enDictionary from './i18n/en.json';

seedCrmDictionaries(
  viDictionary as Record<string, string>,
  enDictionary as Record<string, string>,
);

async function bootstrap(): Promise<void> {
  const app = await createApplication({
    providers: [
      provideBrowserGlobalErrorListeners(),
      provideRouter(
        [
          { path: '', pathMatch: 'full', redirectTo: 'home' },
          { path: 'home', component: CrmHomeScreenComponent },
          {
            path: 'leads',
            loadComponent: () =>
              import('./app/screens/crm-list-screen.component').then(
                (m) => m.CrmListScreenComponent,
              ),
            data: { screenKey: 'leads' },
          },
          {
            path: 'customers',
            loadComponent: () =>
              import('./app/screens/crm-list-screen.component').then(
                (m) => m.CrmListScreenComponent,
              ),
            data: { screenKey: 'customers' },
          },
          {
            path: 'customers/:id',
            loadComponent: () =>
              import('./app/screens/crm-customer-detail-screen.component').then(
                (m) => m.CrmCustomerDetailScreenComponent,
              ),
            children: [
              { path: '', pathMatch: 'full', redirectTo: 'overview' },
              {
                path: 'overview',
                loadComponent: () =>
                  import('./app/screens/crm-customer-overview-tab.component').then(
                    (m) => m.CrmCustomerOverviewTabComponent,
                  ),
                data: { tab: 'overview' },
              },
              {
                path: 'orders',
                loadComponent: () =>
                  import('./app/screens/crm-customer-sublist-tab.component').then(
                    (m) => m.CrmCustomerSublistTabComponent,
                  ),
                data: { tab: 'orders' },
              },
              {
                path: 'debt',
                loadComponent: () =>
                  import('./app/screens/crm-customer-sublist-tab.component').then(
                    (m) => m.CrmCustomerSublistTabComponent,
                  ),
                data: { tab: 'debt' },
              },
              {
                path: 'tickets',
                loadComponent: () =>
                  import('./app/screens/crm-customer-sublist-tab.component').then(
                    (m) => m.CrmCustomerSublistTabComponent,
                  ),
                data: { tab: 'tickets' },
              },
              {
                path: 'contacts',
                loadComponent: () =>
                  import('./app/screens/crm-customer-sublist-tab.component').then(
                    (m) => m.CrmCustomerSublistTabComponent,
                  ),
                data: { tab: 'contacts' },
              },
              {
                path: 'activities',
                loadComponent: () =>
                  import('./app/screens/crm-customer-sublist-tab.component').then(
                    (m) => m.CrmCustomerSublistTabComponent,
                  ),
                data: { tab: 'activities' },
              },
            ],
          },
          {
            path: 'opportunities',
            loadComponent: () =>
              import('./app/screens/crm-list-screen.component').then(
                (m) => m.CrmListScreenComponent,
              ),
            data: { screenKey: 'opportunities' },
          },
          {
            path: 'quotations',
            loadComponent: () =>
              import('./app/screens/crm-list-screen.component').then(
                (m) => m.CrmListScreenComponent,
              ),
            data: { screenKey: 'quotations' },
          },
          {
            path: 'price-lists',
            loadComponent: () =>
              import('./app/screens/crm-entity-list-screen.component').then(
                (m) => m.CrmEntityListScreenComponent,
              ),
            data: { screenKey: 'price-lists' },
          },
          {
            path: 'orders',
            loadComponent: () =>
              import('./app/screens/crm-entity-list-screen.component').then(
                (m) => m.CrmEntityListScreenComponent,
              ),
            data: { screenKey: 'orders' },
          },
          {
            path: 'contracts',
            loadComponent: () =>
              import('./app/screens/crm-entity-list-screen.component').then(
                (m) => m.CrmEntityListScreenComponent,
              ),
            data: { screenKey: 'contracts' },
          },
          {
            path: 'receivables',
            loadComponent: () =>
              import('./app/screens/crm-receivable-screen.component').then(
                (m) => m.CrmReceivableScreenComponent,
              ),
          },
          {
            path: 'returns',
            loadComponent: () =>
              import('./app/screens/crm-entity-list-screen.component').then(
                (m) => m.CrmEntityListScreenComponent,
              ),
            data: { screenKey: 'returns' },
          },
          {
            path: 'tickets',
            loadComponent: () =>
              import('./app/screens/crm-entity-list-screen.component').then(
                (m) => m.CrmEntityListScreenComponent,
              ),
            data: { screenKey: 'tickets' },
          },
          {
            path: 'activities',
            loadComponent: () =>
              import('./app/screens/crm-list-screen.component').then(
                (m) => m.CrmListScreenComponent,
              ),
            data: { screenKey: 'activities' },
          },
          {
            path: 'reports',
            loadComponent: () =>
              import('./app/screens/crm-report-screen.component').then(
                (m) => m.CrmReportScreenComponent,
              ),
          },
          {
            path: 'settings',
            loadComponent: () =>
              import('./app/screens/crm-settings-screen.component').then(
                (m) => m.CrmSettingsScreenComponent,
              ),
          },
          // Singular aliases (the shell also normalizes these before routing).
          { path: 'overview', pathMatch: 'full', redirectTo: 'home' },
          { path: 'lead', pathMatch: 'full', redirectTo: 'leads' },
          { path: 'customer', pathMatch: 'full', redirectTo: 'customers' },
          { path: 'opportunity', pathMatch: 'full', redirectTo: 'opportunities' },
          { path: 'quotation', pathMatch: 'full', redirectTo: 'quotations' },
          { path: 'price-list', pathMatch: 'full', redirectTo: 'price-lists' },
          { path: 'order', pathMatch: 'full', redirectTo: 'orders' },
          { path: 'contract', pathMatch: 'full', redirectTo: 'contracts' },
          { path: 'receivable', pathMatch: 'full', redirectTo: 'receivables' },
          { path: 'return', pathMatch: 'full', redirectTo: 'returns' },
          { path: 'ticket', pathMatch: 'full', redirectTo: 'tickets' },
          { path: 'activity', pathMatch: 'full', redirectTo: 'activities' },
          { path: 'task', pathMatch: 'full', redirectTo: 'activities' },
          { path: 'report', pathMatch: 'full', redirectTo: 'reports' },
          { path: '**', redirectTo: 'home' },
        ],
        withDisabledInitialNavigation(),
      ),
      provideHttpClient(withInterceptors([authHeaderInterceptor])),
      { provide: PlatformLocation, useClass: MemoryPlatformLocation },
      { provide: API_BASE_URL, useValue: '' },
      { provide: MODULE_PERMISSION_CHECKER, useValue: crmPermissionChecker },
      { provide: I18nService, useClass: CrmI18nService },
    ],
  });

  const i18n = app.injector.get(I18nService);
  await i18n.loadDictionaries();
  i18n.setDictionary(LangCode.VI, viDictionary as Record<string, string>);
  i18n.setDictionary(LangCode.EN, enDictionary as Record<string, string>);

  if (!customElements.get('op-crm-app')) {
    customElements.define(
      'op-crm-app',
      createCustomElement(CrmPluginShellComponent, { injector: app.injector }),
    );
  }
}

void bootstrap();
