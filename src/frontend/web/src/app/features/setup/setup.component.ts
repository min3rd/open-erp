import { Component, OnDestroy, OnInit, inject, signal } from '@angular/core';
import { CommonModule } from '@angular/common';
import { FormsModule } from '@angular/forms';
import { ActivatedRoute, Router, RouterModule } from '@angular/router';
import {
  DeploymentService,
  SetupStatus,
  FirstRunResult,
  I18nService,
  TranslateDirective,
  TranslatePipe,
  SharpButtonComponent,
  SharpInputComponent,
  IconComponent,
  BadgeComponent,
  ButtonType
,
  FormActionsComponent,
  FormGridComponent,
  PageHeaderComponent
} from '@shared';
import { Subscription, interval } from 'rxjs';

type SetupStep = 1 | 2 | 3;

/**
 * Sprint 20 / DES-UI-S20-001 §4: optional 3-step first-run wizard.
 * Route-driven via `?step=`; no modal, no password in the URL/storage.
 */
@Component({
  selector: 'app-setup',
  standalone: true,
  imports: [
    CommonModule,
    FormsModule,
    RouterModule,
    TranslatePipe,
    SharpButtonComponent,
    SharpInputComponent,
    IconComponent,
    BadgeComponent
  ,
    FormActionsComponent,
    FormGridComponent,
    PageHeaderComponent
  ],
  templateUrl: './setup.component.html'
})
export class SetupComponent implements OnInit, OnDestroy {
  private deployment = inject(DeploymentService);
  private i18n = inject(I18nService);
  private route = inject(ActivatedRoute);
  private router = inject(Router);

  readonly buttonTypeSubmit = ButtonType.SUBMIT;
  readonly step = signal<SetupStep>(1);
  readonly status = signal<SetupStatus | null>(null);
  readonly loading = signal(false);
  readonly errorCode = signal<string | null>(null);
  readonly fieldErrors = signal<Record<string, string>>({});
  readonly success = signal<FirstRunResult | null>(null);
  readonly alreadyCompleted = signal(false);
  readonly pluginsPending = signal(false);
  readonly showCli = signal(false);
  readonly copied = signal(false);

  companyName = '';
  companySlug = '';
  adminEmail = '';
  adminFullName = '';
  adminPassword = '';
  adminPasswordConfirm = '';
  setupToken = '';
  slugEdited = false;
  showPassword = false;

  private querySub?: Subscription;
  private pollSub?: Subscription;

  ngOnInit(): void {
    this.deployment.load().subscribe(() => {
      if (!this.deployment.isSingleCompany()) {
        this.router.navigate(['/login']);
      }
    });
    this.deployment.loadStatus().subscribe((status) => {
      this.status.set(status);
      if (status?.first_run_completed) {
        this.router.navigate(['/login'], { queryParams: { notice: 'setup_complete' } });
      }
    });
    this.querySub = this.route.queryParamMap.subscribe((params) => {
      const requested = Number(params.get('step'));
      const next: SetupStep = requested === 2 || requested === 3 ? requested as SetupStep : 1;
      if (next === 3 && !this.isAdminValid()) {
        this.goToStep(2);
        return;
      }
      this.step.set(next);
    });
  }

  ngOnDestroy(): void {
    this.querySub?.unsubscribe();
    this.pollSub?.unsubscribe();
  }

  companyValid(): boolean {
    return this.companyName.trim().length >= 2
      && /^[a-z0-9][a-z0-9-]{0,78}[a-z0-9]$/.test(this.companySlug);
  }

  isAdminValid(): boolean {
    return /^[^@\s]+@[^@\s]+\.[^@\s]+$/.test(this.adminEmail)
      && this.adminFullName.trim().length >= 2
      && this.adminPassword.length >= 12
      && this.adminPassword === this.adminPasswordConfirm;
  }

  passwordStrength(): string {
    const value = this.adminPassword;
    let score = 0;
    if (value.length >= 12) score += 1;
    if (/[a-z]/.test(value) && /[A-Z]/.test(value)) score += 1;
    if (/\d/.test(value)) score += 1;
    if (/[^A-Za-z0-9]/.test(value)) score += 1;
    if (score <= 1) return 'SETUP_PASSWORD_STRENGTH_WEAK';
    if (score === 2) return 'SETUP_PASSWORD_STRENGTH_FAIR';
    if (score === 3) return 'SETUP_PASSWORD_STRENGTH_GOOD';
    return 'SETUP_PASSWORD_STRENGTH_STRONG';
  }

  onCompanyNameChange(value: string): void {
    this.companyName = value;
    if (!this.slugEdited) {
      this.companySlug = this.slugify(value);
    }
  }

  onSlugChange(value: string): void {
    this.slugEdited = true;
    this.companySlug = value.toLowerCase().replace(/[^a-z0-9-]/g, '-');
  }

  togglePassword(): void {
    this.showPassword = !this.showPassword;
  }

  nextFromCompany(): void {
    if (!this.companyValid()) {
      return;
    }
    this.goToStep(2);
  }

  nextFromAdmin(): void {
    if (!this.isAdminValid()) {
      return;
    }
    this.goToStep(3);
  }

  backTo(target: SetupStep): void {
    this.goToStep(target);
  }

  submit(): void {
    if (this.loading() || !this.companyValid() || !this.isAdminValid()) {
      return;
    }
    this.loading.set(true);
    this.errorCode.set(null);
    this.fieldErrors.set({});
    this.deployment.firstRun({
      company_name: this.companyName.trim(),
      company_slug: this.companySlug,
      admin_email: this.adminEmail.trim().toLowerCase(),
      admin_full_name: this.adminFullName.trim(),
      admin_password: this.adminPassword,
      setup_token: this.setupToken.trim() || undefined
    }).subscribe({
      next: (result) => {
        this.loading.set(false);
        this.success.set(result);
        this.alreadyCompleted.set(result.already_completed);
        this.pluginsPending.set(result.plugins_pending);
        // The password never leaves memory.
        this.adminPassword = '';
        this.adminPasswordConfirm = '';
        if (result.plugins_pending) {
          this.startPolling();
        }
      },
      error: (err) => {
        this.loading.set(false);
        this.errorCode.set(err?.code ?? 'INTERNAL_SERVER_ERROR');
        const fields: Record<string, string> = {};
        for (const item of err?.errors ?? []) {
          if (item?.field) {
            fields[item.field] = item.code;
          }
        }
        this.fieldErrors.set(fields);
      }
    });
  }

  retryPlugins(): void {
    this.deployment.retryPlugins().subscribe({
      next: () => this.startPolling(),
      error: () => this.pluginsPending.set(true)
    });
  }

  copyCli(): void {
    const command = './openerp-onprem install --domain erp.example.com --admin-email admin@example.com';
    if (typeof navigator !== 'undefined' && navigator.clipboard) {
      navigator.clipboard.writeText(command).then(() => this.copied.set(true)).catch(() => undefined);
    }
  }

  refreshStatus(): void {
    this.deployment.loadStatus().subscribe((status) => this.status.set(status));
  }

  goLogin(): void {
    this.router.navigate(['/login'], { queryParams: { notice: 'setup_complete' } });
  }

  t(key: string): string {
    return key ? this.i18n.t(key) : '';
  }

  private goToStep(step: SetupStep): void {
    this.router.navigate([], { queryParams: { step }, queryParamsHandling: 'merge' });
  }

  private startPolling(): void {
    this.pollSub?.unsubscribe();
    this.pollSub = interval(3000).subscribe(() => {
      this.deployment.loadStatus().subscribe((status) => {
        this.status.set(status);
        if (status && status.plugins.pending === 0) {
          this.pluginsPending.set(false);
          this.pollSub?.unsubscribe();
        }
      });
    });
  }

  private slugify(value: string): string {
    return value
      .normalize('NFD').replace(/[̀-ͯ]/g, '')
      .toLowerCase().trim()
      .replace(/đ/g, 'd')
      .replace(/[^a-z0-9]+/g, '-')
      .replace(/^-+|-+$/g, '')
      .slice(0, 60);
  }

  message(errorCode: string | null): string {
    return errorCode ? this.i18n.t(errorCode) : '';
  }
}
