import { Component, input, output, signal } from '@angular/core';
import { CommonModule } from '@angular/common';
import { ColorVariant } from '../../enums';
import { PluginContext, PluginRouteChangePayload } from '../../plugin-host/plugin-host.model';
import { pluginRouteHref } from '../../plugin-host/plugin-route';
import { PluginSlotComponent } from '../../plugin-host/plugin-slot/plugin-slot.component';
import { BadgeComponent } from '../badge/badge.component';
import { IconComponent } from '../icon/icon.component';
import { UserMenuComponent } from '../user-menu/user-menu.component';
import { MobileNavDrawerComponent } from '../mobile-nav-drawer/mobile-nav-drawer.component';
import { TranslatePipe } from '../../i18n/translate.pipe';

@Component({
  selector: 'app-topbar',
  standalone: true,
  imports: [
    CommonModule,
    BadgeComponent,
    IconComponent,
    UserMenuComponent,
    MobileNavDrawerComponent,
    PluginSlotComponent,
    TranslatePipe
  ],
  templateUrl: './topbar.component.html'
})
export class TopbarComponent {
  /** Stable id forwarded to the header root. */
  hostId = input<string>('');
  tenantName = input<string>('');
  role = input<string>('MEMBER');
  userName = input<string>('');
  userEmail = input<string>('');
  settingsPath = input<string | null>(null);
  platformPath = input<string | null>(null);
  pluginContext = input<PluginContext | null>(null);
  /** Sprint 20: false in SINGLE_COMPANY; children never render a tenant list. */
  showTenantSwitcher = input<boolean>(true);

  openAccount = output<void>();
  logout = output<void>();
  pluginNavigate = output<string>();

  readonly colorInfo = ColorVariant.INFO;

  readonly mobileMenuOpen = signal<boolean>(false);

  toggleMobileMenu() {
    this.mobileMenuOpen.update(open => !open);
  }

  closeMobileMenu() {
    this.mobileMenuOpen.set(false);
  }

  onSwitchTenant(tenantId: string): void {
    void this.pluginContext()?.switchTenant?.(tenantId);
  }

  /** Slot contributions keep the legacy string navigation contract. */
  onPluginRouteChange(payload: PluginRouteChangePayload): void {
    const href = pluginRouteHref(payload);
    if (href) {
      this.pluginNavigate.emit(href);
    }
  }
}
