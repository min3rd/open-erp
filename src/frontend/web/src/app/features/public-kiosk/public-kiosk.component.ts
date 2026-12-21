import {
  Component,
  ElementRef,
  OnDestroy,
  OnInit,
  inject,
  signal,
  viewChild,
} from '@angular/core';
import { CommonModule } from '@angular/common';
import { HttpClient } from '@angular/common/http';
import { ActivatedRoute } from '@angular/router';
import { firstValueFrom } from 'rxjs';
import { TranslatePipe, versionModuleAssetUrl } from '@shared';

interface KioskSessionResponse {
  data?: { token?: string };
}

/**
 * Anonymous kiosk route (`/public/kiosk/:tenantSlug/:deviceCode`). It mints a
 * short-lived public surface session via `POST /api/v1/public/session/kiosk`,
 * then mounts the attendance module web component loaded from the same-origin
 * static bundle `/modules/attendance/main.js`. The public surface token is
 * passed through the `public-token` property (never in a URL); the device token
 * stays in the route contract baseline and is verified by the attendance API.
 */
@Component({
  selector: 'app-public-kiosk',
  standalone: true,
  imports: [CommonModule, TranslatePipe],
  templateUrl: './public-kiosk.component.html',
})
export class PublicKioskComponent implements OnInit, OnDestroy {
  private route = inject(ActivatedRoute);
  private http = inject(HttpClient);
  private host = viewChild.required<ElementRef<HTMLElement>>('host');

  readonly status = signal<'connecting' | 'failed'>('connecting');

  private timer?: ReturnType<typeof setInterval>;
  private mounted?: HTMLElement & { publicToken?: string };
  private tenantSlug = '';
  private deviceCode = '';
  private deviceToken = '';

  async ngOnInit(): Promise<void> {
    this.tenantSlug = this.route.snapshot.paramMap.get('tenantSlug') ?? '';
    this.deviceCode = this.route.snapshot.paramMap.get('deviceCode') ?? '';
    this.deviceToken = this.route.snapshot.queryParamMap.get('token') ?? '';
    this.applyTheme();
    if (!this.tenantSlug || !this.deviceCode || !this.deviceToken) {
      this.status.set('failed');
      return;
    }
    try {
      const token = await this.issueSession();
      await this.loadAssets();
      await customElements.whenDefined('op-attendance-app');
      const element = document.createElement('op-attendance-app') as HTMLElement & {
        isStandaloneKiosk?: boolean;
        language?: string;
        route?: string;
        publicToken?: string;
      };
      element.style.display = 'block';
      element.style.height = '100%';
      element.style.width = '100%';
      element.isStandaloneKiosk = true;
      element.language = 'vi';
      element.route = `kiosk?device=${encodeURIComponent(this.deviceCode)}&token=${encodeURIComponent(this.deviceToken)}`;
      element.publicToken = token;
      this.host().nativeElement.appendChild(element);
      this.mounted = element;
      this.status.set('connecting');
      this.timer = setInterval(() => {
        void this.refreshSession();
      }, 10 * 60 * 1000);
    } catch {
      this.status.set('failed');
    }
  }

  ngOnDestroy(): void {
    if (this.timer) {
      clearInterval(this.timer);
    }
    this.mounted?.remove();
    this.mounted = undefined;
    if (typeof document !== 'undefined') {
      document.documentElement.classList.remove('dark');
      document.documentElement.removeAttribute('data-theme');
    }
  }

  private applyTheme(): void {
    const mode = this.route.snapshot.queryParamMap.get('mode');
    const theme = this.route.snapshot.queryParamMap.get('theme');
    const root = document.documentElement;
    if (mode === 'light') {
      root.classList.remove('dark');
    } else {
      root.classList.add('dark');
    }
    if (theme) {
      root.setAttribute('data-theme', theme.replace(/[^a-z0-9-]/gi, ''));
    }
  }

  private async refreshSession(): Promise<void> {
    try {
      const token = await this.issueSession();
      if (this.mounted) {
        this.mounted.publicToken = token;
      }
    } catch {
      // Keep the current session; the kiosk UI handles expiry without console errors.
    }
  }

  private async issueSession(): Promise<string> {
    const response = await firstValueFrom(
      this.http.post<KioskSessionResponse>('/api/v1/public/session/kiosk', {
        tenant_slug: this.tenantSlug,
        device_code: this.deviceCode,
        device_token: this.deviceToken,
      }),
    );
    const token = response.data?.token;
    if (!token) {
      throw new Error('KIOSK_SESSION_FAILED');
    }
    return token;
  }

  private async loadAssets(): Promise<void> {
    if (!document.querySelector('link[data-op-public-kiosk-style]')) {
      const style = document.createElement('link');
      style.rel = 'stylesheet';
      style.href = versionModuleAssetUrl('/modules/attendance/styles.css');
      style.setAttribute('data-op-public-kiosk-style', '');
      document.head.appendChild(style);
    }
    if (customElements.get('op-attendance-app')) {
      return;
    }
    await new Promise<void>((resolve, reject) => {
      const script = document.createElement('script');
      script.type = 'module';
      script.src = '/modules/attendance/main.js';
      script.setAttribute('data-op-public-kiosk-script', '');
      script.onload = () => resolve();
      script.onerror = () => reject(new Error('KIOSK_ASSETS_FAILED'));
      document.head.appendChild(script);
    });
  }
}
