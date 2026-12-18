import { Component, HostListener, effect, inject, signal } from '@angular/core';
import { RouterOutlet } from '@angular/router';
import {
  ThemeService, TopProgressBarComponent, ContextMenuComponent,
  ModuleHostService, officeTargetFromLink, openOfficeTarget,
} from '@shared';
import { AuthService } from './core/services/auth.service';
import { ImpersonationBannerComponent } from './features/platform/impersonation-banner/impersonation-banner.component';

/** Hosts that render a module surface; file links inside them own their flow. */
const MODULE_HOST_SELECTOR = [
  'app-module-web-component-loader',
  'app-module-contribution-outlet',
  'app-module-slot',
].join(',');

@Component({
  selector: 'app-root',
  imports: [RouterOutlet, ImpersonationBannerComponent, TopProgressBarComponent, ContextMenuComponent],
  templateUrl: './app.html'
})
export class App {
  protected readonly title = signal('web');

  private theme = inject(ThemeService);
  private auth = inject(AuthService);
  private moduleHost = inject(ModuleHostService);

  constructor() {
    this.theme.init();
    // Apply the saved appearance (user prefs + tenant default) once per auth transition.
    effect(() => {
      if (this.auth.isAuthenticated()) {
        this.theme.loadPreferences();
        void this.moduleHost.loadManifest();
      }
    });
  }

  /**
   * System-wide file links: when the Office module is active, clicking any
   * same-origin link whose file name/extension belongs to Office opens the file
   * in a new Office tab instead of downloading it. Module-internal anchors are
   * left alone (their own actions are already explicit).
   */
  @HostListener('document:click', ['$event'])
  onFileLinkClick(event: MouseEvent): void {
    if (event.defaultPrevented || event.button !== 0 || event.ctrlKey || event.metaKey || event.shiftKey || event.altKey) return;
    const origin = event.target as HTMLElement | null;
    const anchor = origin?.closest?.('a[href]') as HTMLAnchorElement | null;
    if (!anchor || anchor.hasAttribute('download') || anchor.dataset['officeIgnore'] !== undefined) return;
    // Module-owned links keep their own behaviour. Match the host containers
    // too: modules render plain DOM or custom elements inside the host.
    const insideModule = Boolean(origin?.closest?.(MODULE_HOST_SELECTOR))
      || event.composedPath().some((node) => node instanceof HTMLElement && node.tagName.toLowerCase().startsWith('op-'));
    if (insideModule) return;
    if (!this.moduleHost.screens().some((screen) => screen.module_key === 'office-webapp')) return;
    const target = officeTargetFromLink(
      anchor.getAttribute('href') ?? '',
      anchor.getAttribute('download'),
      anchor.textContent,
    );
    if (!target) return;
    const opened = openOfficeTarget(target);
    if (opened) event.preventDefault();
  }
}
