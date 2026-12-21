import { Route, Routes } from '@angular/router';
import { authGuard } from './core/guards/auth.guard';
import { platformRoleGuard, platformSuperAdminGuard } from './core/guards/platform-role.guard';
import { permissionGuard } from './core/guards/permission.guard';
import { legacyModuleRedirectGuard } from './core/guards/legacy-module-redirect.guard';
import { mustChangePasswordGuard } from './core/guards/must-change-password.guard';
import { registrationEnabledGuard } from './core/guards/registration-enabled.guard';
import { singleCompanyGuard } from './core/guards/single-company.guard';

/**
 * Path-segment list state: /:filter/:sort/:pageSize/:page/:id/:mode
 * Progressive URLs are supported; short URLs redirect to the canonical form.
 */
const listState = (loadComponent: Route['loadComponent'], data: Route['data'] = {}): Route[] => [
  { path: '', pathMatch: 'full', redirectTo: 'all/-/100/1/-/list' },
  {
    path: ':filter',
    children: [
      { path: '', pathMatch: 'full', redirectTo: '-/100/1/-/list' },
      {
        path: ':sort',
        children: [
          { path: '', pathMatch: 'full', redirectTo: '100/1/-/list' },
          {
            path: ':pageSize',
            children: [
              { path: '', pathMatch: 'full', redirectTo: '1/-/list' },
              {
                path: ':page',
                children: [
                  { path: '', pathMatch: 'full', redirectTo: '-/list' },
                  {
                    path: ':id',
                    children: [
                      { path: '', pathMatch: 'full', redirectTo: 'list' },
                      { path: ':mode', loadComponent, data },
                    ],
                  },
                ],
              },
            ],
          },
        ],
      },
    ],
  },
];

export const routes: Routes = [
  {
    path: '',
    redirectTo: 'login',
    pathMatch: 'full'
  },
  {
    path: 'login',
    loadComponent: () => import('./features/auth/login/login.component').then(m => m.LoginComponent)
  },
  {
    // Sprint 20 / DES-UI-S20-001: optional first-run wizard (?step=1|2|3).
    path: 'setup',
    loadComponent: () => import('./features/setup/setup.component').then(m => m.SetupComponent)
  },
  {
    path: 'forbidden',
    loadComponent: () => import('./features/forbidden/forbidden.component').then(m => m.ForbiddenComponent)
  },
  {
    path: 'public/kiosk/:tenantSlug/:deviceCode',
    loadComponent: () => import('./features/public-kiosk/public-kiosk.component').then(m => m.PublicKioskComponent)
  },
  {
    path: 'public/forms/:tenantSlug/:formSlug',
    loadComponent: () => import('./features/public-form/public-form-page.component').then(m => m.PublicFormPageComponent)
  },
  {
    path: 'register/personal',
    canActivate: [registrationEnabledGuard],
    loadComponent: () => import('./features/auth/register-personal/register-personal.component').then(m => m.RegisterPersonalComponent)
  },
  {
    path: 'register/business',
    canActivate: [registrationEnabledGuard],
    loadComponent: () => import('./features/auth/register-business/register-business.component').then(m => m.RegisterBusinessComponent)
  },
  {
    path: 'verify-email',
    loadComponent: () => import('./features/auth/verify-email/verify-email.component').then(m => m.VerifyEmailComponent)
  },
  {
    path: 'select-tenant',
    canActivate: [singleCompanyGuard],
    loadComponent: () => import('./features/auth/select-tenant/select-tenant.component').then(m => m.SelectTenantComponent)
  },
  {
    path: 'auth/2fa',
    loadComponent: () => import('./features/auth/verify-2fa/verify-2fa.component').then(m => m.Verify2FaComponent)
  },
  {
    path: 'forgot-password',
    loadComponent: () => import('./features/auth/forgot-password/forgot-password.component').then(m => m.ForgotPasswordComponent)
  },
  {
    path: 'reset-password',
    loadComponent: () => import('./features/auth/reset-password/reset-password.component').then(m => m.ResetPasswordComponent)
  },
  {
    path: 'dashboard',
    canActivate: [authGuard],
    loadComponent: () => import('./features/dashboard/dashboard.component').then(m => m.DashboardComponent)
  },
  {
    path: 'account',
    canActivate: [authGuard],
    loadComponent: () => import('./features/dashboard/dashboard.component').then(m => m.DashboardComponent),
    children: [
      {
        path: '',
        pathMatch: 'full',
        redirectTo: 'detail'
      },
      {
        path: 'detail',
        loadComponent: () => import('./features/dashboard/account-drawer/account-detail-tab.component').then(m => m.AccountDetailTabComponent)
      },
      {
        path: 'security',
        loadComponent: () => import('./features/dashboard/account-drawer/account-security-tab.component').then(m => m.AccountSecurityTabComponent),
        children: [
          {
            path: '2fa/setup',
            loadComponent: () => import('./features/dashboard/account-drawer/setup-2fa-drawer.component').then(m => m.Setup2FaDrawerComponent)
          },
          {
            path: '2fa/disable',
            loadComponent: () => import('./features/dashboard/account-drawer/disable-2fa-drawer.component').then(m => m.Disable2FaDrawerComponent)
          }
        ]
      },
      {
        path: 'sessions',
        loadComponent: () => import('./features/dashboard/account-drawer/account-sessions-tab.component').then(m => m.AccountSessionsTabComponent)
      }
    ]
  },
  {
    // Legacy `/apps/*` bookmarks/deep links redirect into the settings host.
    path: 'apps/:moduleKey',
    canActivate: [authGuard],
    children: [
      {
        path: '**',
        canActivate: [legacyModuleRedirectGuard],
        children: []
      }
    ]
  },
  {
    path: 'platform/change-password',
    canActivate: [authGuard, platformRoleGuard],
    loadComponent: () =>
      import('./features/platform/change-password/change-password.component').then(m => m.PlatformChangePasswordComponent)
  },
  {
    path: 'platform',
    canActivate: [authGuard, platformRoleGuard, mustChangePasswordGuard],
    loadComponent: () => import('./features/platform/platform-layout.component').then(m => m.PlatformLayoutComponent),
    children: [
      {
        path: '',
        pathMatch: 'full',
        redirectTo: 'tenants'
      },
      {
        path: 'tenants',
        children: listState(() => import('./features/platform/tenants/tenant-list.component').then(m => m.TenantListComponent))
      },
      {
        path: 'modules',
        loadComponent: () => import('./features/platform/modules/platform-module-admin.component').then(m => m.PlatformModuleAdminComponent),
        data: { titleKey: 'MODULE_ADMIN_PLATFORM_TITLE' }
      },
      {
        path: 'apps/:moduleKey',
        children: [
          {
            path: '',
            loadComponent: () => import('./features/apps/module-screen-host.component').then(m => m.ModuleScreenHostComponent)
          },
          {
            path: '**',
            loadComponent: () => import('./features/apps/module-screen-host.component').then(m => m.ModuleScreenHostComponent)
          }
        ]
      },
      // Bookmark compatibility for the retired plugin lifecycle screens.
      { path: 'plugins', redirectTo: 'modules' },
      { path: 'plugin-credentials', redirectTo: 'modules' },
      { path: 'tenant-private-plugins', redirectTo: 'modules' },
      {
        path: 'notification-settings',
        loadComponent: () =>
          import('./features/platform/notification-settings/platform-notification-settings.component').then(
            (m) => m.PlatformNotificationSettingsComponent
          )
      },
      {
        path: 'users',
        children: listState(() => import('./features/platform/users/platform-user-list.component').then(m => m.PlatformUserListComponent))
      },
      {
        path: 'health',
        loadComponent: () => import('./features/platform/health/platform-health.component').then(m => m.PlatformHealthComponent)
      },
      {
        path: 'audit-logs',
        children: listState(() => import('./features/platform/audit-logs/audit-log-list.component').then(m => m.AuditLogListComponent))
      },
      {
        path: 'admins',
        canActivate: [platformSuperAdminGuard],
        children: listState(() => import('./features/platform/admins/platform-admin-list.component').then(m => m.PlatformAdminListComponent))
      }
    ]
  },
  {
    path: 'settings',
    canActivate: [authGuard],
    loadComponent: () => import('./features/settings/settings-layout.component').then(m => m.SettingsLayoutComponent),
    children: [
      {
        path: '',
        pathMatch: 'full',
        redirectTo: 'roles'
      },
      {
        path: 'roles',
        canActivate: [permissionGuard('core:role:manage')],
        children: listState(() => import('./features/settings/roles/role-matrix.component').then(m => m.RoleMatrixComponent))
      },
      { path: 'organization', pathMatch: 'full', redirectTo: 'apps/org-structure' },
      { path: 'members', pathMatch: 'full', redirectTo: 'apps/org-structure' },
      { path: 'branch-assignments', pathMatch: 'full', redirectTo: 'apps/org-structure' },
      {
        path: 'modules',
        canActivate: [permissionGuard('core:module:read')],
        loadComponent: () => import('./features/settings/modules/module-admin.component').then(m => m.ModuleAdminComponent),
        data: { titleKey: 'MODULE_ADMIN_TITLE' }
      },
      {
        path: 'sample-records',
        canActivate: [permissionGuard('core:sample-record:read')],
        children: listState(() => import('./features/settings/sample-records/sample-record-list.component').then(m => m.SampleRecordListComponent))
      },
      {
        path: 'system',
        canActivate: [permissionGuard('core:tenant:settings-manage')],
        loadComponent: () => import('./features/settings/system/system-settings.component').then(m => m.SystemSettingsComponent)
      },
      // Bookmark compatibility for the retired plugin lifecycle screens.
      { path: 'plugins', redirectTo: 'modules' },
      { path: 'plugin-credentials', redirectTo: 'modules' },
      {
        path: 'apps/:moduleKey',
        children: [
          {
            path: '',
            loadComponent: () => import('./features/apps/module-screen-host.component').then(m => m.ModuleScreenHostComponent)
          },
          {
            path: '**',
            loadComponent: () => import('./features/apps/module-screen-host.component').then(m => m.ModuleScreenHostComponent)
          }
        ]
      }
    ]
  },
  {
    path: '**',
    redirectTo: 'login'
  }
];
