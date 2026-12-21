import { Component, computed, inject, input, output } from '@angular/core';
import { CommonModule } from '@angular/common';
import { AuthService } from '../../../core/services/auth.service';
import {
  BadgeComponent,
  ColorVariant,
  IconComponent,
  PlatformAdminRole,
  TranslatePipe,
  UserMenuComponent
} from '@shared';

@Component({
  selector: 'app-platform-topbar',
  standalone: true,
  imports: [
    CommonModule,
    BadgeComponent,
    IconComponent,
    TranslatePipe,
    UserMenuComponent
  ],
  templateUrl: './platform-topbar.component.html'
})
export class PlatformTopbarComponent {
  private auth = inject(AuthService);

  /** Route-driven state of the mobile navigation drawer (`?nav=1`). */
  mobileMenuOpen = input(false);
  mobileMenu = output<void>();

  readonly badgeVariantInfo = ColorVariant.INFO;
  readonly userEmail = computed(() => this.auth.user()?.email || '');

  readonly platformRole = this.auth.platformRole;
  readonly isSuperAdmin = this.auth.isPlatformSuperAdmin;
  readonly roleBadgeKey = computed(() =>
    this.platformRole() === PlatformAdminRole.SUPPORT_ENGINEER
      ? 'PLATFORM_ROLE_BADGE_SUPPORT_ENGINEER'
      : 'PLATFORM_ROLE_BADGE_SUPER_ADMIN'
  );

  openMobileMenu(): void {
    this.mobileMenu.emit();
  }

  logout() {
    this.auth.logout();
  }
}
