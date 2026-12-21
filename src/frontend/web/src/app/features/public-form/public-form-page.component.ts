import { Component, ElementRef, OnDestroy, OnInit, inject, signal, viewChild } from '@angular/core';
import { CommonModule } from '@angular/common';
import { HttpClient, HttpErrorResponse } from '@angular/common/http';
import { ActivatedRoute } from '@angular/router';
import { firstValueFrom } from 'rxjs';
import { TranslatePipe, versionModuleAssetUrl } from '@shared';

interface PublicSessionResponse {
  data?: { token?: string };
}

/**
 * Public form route (`/public/forms/:tenantSlug/:formSlug`). Mints a short-lived
 * public surface Bearer session, then loads the static form module bundle and
 * mounts `op-form-fill` with the token passed through the `public-token`
 * attribute. The token never appears in the URL, history or logs.
 */
@Component({
  selector: 'app-public-form-page',
  standalone: true,
  imports: [CommonModule, TranslatePipe],
  templateUrl: './public-form-page.component.html',
})
export class PublicFormPageComponent implements OnInit, OnDestroy {
  private route = inject(ActivatedRoute);
  private http = inject(HttpClient);
  private host = viewChild<ElementRef<HTMLElement>>('host');

  readonly loading = signal(true);
  readonly errorCode = signal<string | null>(null);
  private mounted: HTMLElement | null = null;

  private tenantSlug = '';
  private formSlug = '';

  async ngOnInit(): Promise<void> {
    this.tenantSlug = this.route.snapshot.paramMap.get('tenantSlug') ?? '';
    this.formSlug = this.route.snapshot.paramMap.get('formSlug') ?? '';
    if (!this.tenantSlug || !this.formSlug) {
      this.errorCode.set('PUBLIC_MODULE_TARGET_NOT_AVAILABLE');
      this.loading.set(false);
      return;
    }
    try {
      const token = await this.issueSession();
      await this.loadAssets();
      await customElements.whenDefined('op-form-fill');
      const element = document.createElement('op-form-fill');
      element.id = 'public-form-element';
      element.setAttribute('form-slug', this.formSlug);
      element.setAttribute('tenant-slug', this.tenantSlug);
      element.setAttribute('public-token', token);
      (element as unknown as Record<string, unknown>)['publicToken'] = token;
      element.style.display = 'block';
      element.style.width = '100%';
      const hostElement = this.host()?.nativeElement
        ?? document.querySelector<HTMLElement>('#public-form-fill');
      if (!hostElement) {
        throw { code: 'MODULE_HOST_UNAVAILABLE' };
      }
      hostElement.appendChild(element);
      this.mounted = element;
      this.loading.set(false);
    } catch (error) {
      this.errorCode.set(this.errorCodeFrom(error));
      this.loading.set(false);
    }
  }

  ngOnDestroy(): void {
    this.mounted?.remove();
    this.mounted = null;
  }

  private async issueSession(): Promise<string> {
    const response = await firstValueFrom(
      this.http.post<PublicSessionResponse>('/api/v1/public/session/form', {
        tenant_slug: this.tenantSlug,
        form_slug: this.formSlug,
      }),
    );
    const token = response?.data?.token;
    if (!token) {
      throw { code: 'PUBLIC_MODULE_TARGET_NOT_AVAILABLE' };
    }
    return token;
  }

  private async loadAssets(): Promise<void> {
    if (!document.querySelector('link[data-op-public-form-style]')) {
      const style = document.createElement('link');
      style.rel = 'stylesheet';
      style.href = versionModuleAssetUrl('/modules/form/styles.css');
      style.setAttribute('data-op-public-form-style', '');
      document.head.appendChild(style);
    }
    if (customElements.get('op-form-fill')) {
      return;
    }
    await new Promise<void>((resolve, reject) => {
      const script = document.createElement('script');
      script.type = 'module';
      script.src = '/modules/form/main.js';
      script.setAttribute('data-op-public-form-script', '');
      script.onload = () => resolve();
      script.onerror = () => reject({ code: 'MODULE_HOST_UNAVAILABLE' });
      document.head.appendChild(script);
    });
  }

  private errorCodeFrom(error: unknown): string {
    if (error instanceof HttpErrorResponse) {
      const envelope = error.error as { code?: unknown } | null;
      if (typeof envelope?.code === 'string' && envelope.code.trim()) {
        return envelope.code;
      }
      if (error.status === 429) {
        return 'PUBLIC_RATE_LIMITED';
      }
      if (error.status === 404) {
        return 'PUBLIC_TENANT_NOT_FOUND';
      }
    }
    const rawCode = (error as { code?: unknown } | null)?.code;
    return typeof rawCode === 'string' && rawCode.trim() ? rawCode : 'MODULE_HOST_UNAVAILABLE';
  }
}
