import { Component, input, output, signal } from '@angular/core';
import { CommonModule } from '@angular/common';
import { ColorVariant } from '../../enums';
import { ModuleContext, ModuleRouteChangePayload } from '../../module-host/module-host.model';
import { moduleRouteHref } from '../../module-host/module-route';
import { ModuleSlotComponent } from '../../module-host/module-slot/module-slot.component';
import { BadgeComponent } from '../badge/badge.component';
import { IconComponent } from '../icon/icon.component';
import { UserMenuComponent } from '../user-menu/user-menu.component';
import { MobileNavDrawerComponent } from '../mobile-nav-drawer/mobile-nav-drawer.component';
import { TranslatePipe } from '../../i18n/translate.pipe';
import { RoleLabelPipe } from '../../i18n/role-label.pipe';

@Component({
  selector: 'app-topbar',
  standalone: true,
  imports: [
    CommonModule,
    BadgeComponent,
    IconComponent,
    UserMenuComponent,
    MobileNavDrawerComponent,
    ModuleSlotComponent,
    TranslatePipe,
    RoleLabelPipe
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
  moduleContext = input<ModuleContext | null>(null);
  /** Sprint 20: false in SINGLE_COMPANY; children never render a tenant list. */
  showTenantSwitcher = input<boolean>(true);

  openAccount = output<void>();
  logout = output<void>();
  moduleNavigate = output<string>();

  readonly colorInfo = ColorVariant.INFO;

  readonly mobileMenuOpen = signal<boolean>(false);

  toggleMobileMenu() {
    this.mobileMenuOpen.update(open => !open);
  }

  closeMobileMenu() {
    this.mobileMenuOpen.set(false);
  }

  onSwitchTenant(tenantId: string): void {
    void this.moduleContext()?.switchTenant?.(tenantId);
  }

  /** Slot contributions keep the legacy string navigation contract. */
  onModuleRouteChange(payload: ModuleRouteChangePayload): void {
    const href = moduleRouteHref(payload);
    if (href) {
      this.moduleNavigate.emit(href);
    }
  }
}
