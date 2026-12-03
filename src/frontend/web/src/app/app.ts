import { Component, HostListener, effect, inject, signal } from '@angular/core';
import { RouterOutlet } from '@angular/router';
import {
  ThemeService, TopProgressBarComponent, ContextMenuComponent,
  PluginHostService, officeTargetFromLink, openOfficeTarget,
} from '@shared';
import { AuthService } from './core/services/auth.service';
import { ImpersonationBannerComponent } from './features/platform/impersonation-banner/impersonation-banner.component';

@Component({
  selector: 'app-root',
  imports: [RouterOutlet, ImpersonationBannerComponent, TopProgressBarComponent, ContextMenuComponent],
  templateUrl: './app.html'
})
export class App {
  protected readonly title = signal('web');

  private theme = inject(ThemeService);
  private auth = inject(AuthService);
  private pluginHost = inject(PluginHostService);

  constructor() {
    this.theme.init();
    // Apply the saved appearance (user prefs + tenant default) once per auth transition.
    effect(() => {
      if (this.auth.isAuthenticated()) {
        this.theme.loadPreferences();
        void this.pluginHost.loadManifest();
      }
    });
  }

  /**
   * System-wide file links: when the Office plugin is active, clicking any
   * same-origin link whose file name/extension belongs to Office opens the file
   * in a new Office tab instead of downloading it. Plugin-internal anchors are
   * left alone (their own actions are already explicit).
   */
  @HostListener('document:click', ['$event'])
  onFileLinkClick(event: MouseEvent): void {
    if (event.defaultPrevented || event.button !== 0 || event.ctrlKey || event.metaKey || event.shiftKey || event.altKey) return;
    const origin = event.target as HTMLElement | null;
    const anchor = origin?.closest?.('a[href]') as HTMLAnchorElement | null;
    if (!anchor || anchor.hasAttribute('download') || anchor.dataset['officeIgnore'] !== undefined) return;
    const insidePlugin = event.composedPath().some((node) => node instanceof HTMLElement && node.tagName.toLowerCase().startsWith('op-'));
    if (insidePlugin) return;
    if (!this.pluginHost.screens().some((screen) => screen.plugin_key === 'office-webapp')) return;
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
