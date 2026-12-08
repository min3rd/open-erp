import { Component, OnInit, inject, signal } from '@angular/core';
import { CommonModule } from '@angular/common';
import { ActivatedRoute, Router, RouterModule } from '@angular/router';
import {
  TranslateDirective,
  TranslatePipe,
  SharpButtonComponent,
  IconComponent,
  ButtonType,
  I18nService
} from '@shared';

/**
 * Sprint 20 / DES-UI-S20-001 §6: reason-driven 403 page.
 * The raw code is exposed only as a `data-reason` attribute for automation.
 */
@Component({
  selector: 'app-forbidden',
  standalone: true,
  imports: [CommonModule, RouterModule, TranslatePipe, SharpButtonComponent, IconComponent],
  templateUrl: './forbidden.component.html'
})
export class ForbiddenComponent implements OnInit {
  private route = inject(ActivatedRoute);
  private router = inject(Router);
  private i18n = inject(I18nService);

  readonly buttonTypeButton = ButtonType.BUTTON;
  readonly reason = signal<string>('permission_denied');

  ngOnInit(): void {
    this.route.queryParamMap.subscribe((params) => {
      const value = params.get('reason');
      this.reason.set(value && /^[a-z_]+$/.test(value) ? value : 'permission_denied');
    });
  }

  private static readonly KEY_PREFIX: Record<string, string> = {
    platform_disabled: 'DEPLOYMENT_PLATFORM_DISABLED',
    tenant_switch_disabled: 'DEPLOYMENT_TENANT_SWITCH_DISABLED',
    second_tenant: 'DEPLOYMENT_SECOND_TENANT_FORBIDDEN',
    support_expired: 'SUPPORT_SESSION_EXPIRED',
    permission_denied: 'IAM_PERMISSION_DENIED'
  };

  titleKey(): string {
    return `${ForbiddenComponent.KEY_PREFIX[this.reason()] ?? 'IAM_PERMISSION_DENIED'}_TITLE`;
  }

  messageKey(): string {
    return `${ForbiddenComponent.KEY_PREFIX[this.reason()] ?? 'IAM_PERMISSION_DENIED'}_MESSAGE`;
  }

  back(): void {
    if (typeof window !== 'undefined' && window.history.length > 1) {
      window.history.back();
    } else {
      this.router.navigate(['/dashboard']);
    }
  }

  logout(): void {
    this.router.navigate(['/login']);
  }
}
