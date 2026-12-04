import { Injectable, computed, inject } from '@angular/core';
import { NavController } from '@ionic/angular/standalone';
import { PluginContext, I18nService, ThemeService } from '@shared';
import { firstValueFrom } from 'rxjs';
import { environment } from '../../environments/environment';
import { AuthService } from './auth.service';
import { getJwtPermissions } from './jwt.util';

/**
 * Builds the context handed to plugin contributions on Mobile. Core owns this
 * shape; plugin components never read the Ionic stores directly.
 */
@Injectable({ providedIn: 'root' })
export class PluginContextService {
  private auth = inject(AuthService);
  private navCtrl = inject(NavController);
  private i18n = inject(I18nService);
  private theme = inject(ThemeService);

  readonly context = computed<PluginContext>(() => {
    const user = this.auth.user();
    return {
      // Reactive so a mounted plugin follows a live light/dark switch.
      theme: this.theme.isDark() ? 'dark' : 'light',
      language: this.i18n.currentLang(),
      direction: document.documentElement.getAttribute('dir') === 'rtl' ? 'rtl' : 'ltr',
      tenant: user ? { id: user.tenant_id, name: user.tenant_name } : null,
      user: user
        ? { id: user.user_id, name: user.full_name, email: user.email }
        : null,
      permissions: getJwtPermissions(localStorage.getItem('openerp_token')) ?? [],
      apiBaseUrl: environment.apiBaseUrl,
      tenants: this.auth.tenants().map((item) => ({
        id: item.tenant_id,
        name: item.tenant_name,
        slug: item.tenant_slug,
        role: item.role,
        is_default: item.is_default,
      })),
      switchTenant: async (tenantId: string) => {
        await firstValueFrom(this.auth.switchTenant(tenantId));
        window.location.reload();
      },
      navigate: (path: string) => this.navigate(path),
      notify: (payload) => {
        window.dispatchEvent(new CustomEvent('openerp:plugin-notify', { detail: payload }));
      },
    };
  });

  navigate(path: string): void {
    const target = path.startsWith('/') ? path : `/settings/${path}`;
    void this.navCtrl.navigateForward(target);
  }
}
