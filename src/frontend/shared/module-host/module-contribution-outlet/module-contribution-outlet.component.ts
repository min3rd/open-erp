import { CommonModule } from '@angular/common';
import { Component, computed, inject, input, output, signal } from '@angular/core';
import { TranslatePipe } from '../../i18n/translate.pipe';
import { MODULE_PERMISSION_CHECKER } from '../module-host.tokens';
import {
  ModuleContext,
  ModuleHostContribution,
  ModuleNotifyPayload,
  ModuleRouteChangePayload,
} from '../module-host.model';
import { ModuleWebComponentLoaderComponent } from '../module-web-component-loader/module-web-component-loader.component';

const MOBILE_BREAKPOINT = 768;

/**
 * Renders exactly one module contribution. Contract/permission/platform checks
 * happen here so a broken contribution is skipped without taking down the slot.
 */
@Component({
  selector: 'app-module-contribution-outlet',
  standalone: true,
  imports: [
    CommonModule,
    TranslatePipe,
    ModuleWebComponentLoaderComponent,
  ],
  templateUrl: './module-contribution-outlet.component.html',
})
export class ModuleContributionOutletComponent {
  private permissionChecker = inject(MODULE_PERMISSION_CHECKER);

  contribution = input.required<ModuleHostContribution>();
  context = input<ModuleContext | null>(null);
  hostContractVersion = input<string>('1.0');

  failed = output<string>();
  routeChange = output<ModuleRouteChangePayload>();
  navigate = output<string>();
  notify = output<ModuleNotifyPayload>();

  readonly errorCode = signal<string | null>(null);
  readonly renderModes = { WEB_COMPONENT: 'WEB_COMPONENT' } as const;

  readonly renderMode = computed(() =>
    (this.contribution().render_mode ?? 'WEB_COMPONENT').toUpperCase()
  );

  readonly contractMatches = computed(() => {
    const version = this.contribution().contract_version;
    return !version || major(version) === major(this.hostContractVersion());
  });

  readonly platformMatches = computed(() => {
    const platforms = this.contribution().platforms;
    if (!platforms || platforms.length === 0) {
      return true;
    }
    return platforms.includes(isMobileViewport() ? 'mobile' : 'desktop');
  });

  readonly permitted = computed(() => {
    const permission = this.contribution().permission;
    return !permission || this.permissionChecker(permission);
  });

  readonly canRender = computed(() =>
    this.contractMatches() && this.platformMatches() && this.permitted()
  );

  readonly contributionHostId = computed(() => {
    const contribution = this.contribution();
    const key = contribution.contribution_id
      || contribution.id
      || contribution.tag_name
      || contribution.module_key;
    return `${key}-root`;
  });

  onFailed(code: string): void {
    this.errorCode.set(code || 'MODULE_HOST_RENDER_ERROR');
    this.failed.emit(this.errorCode() ?? 'MODULE_HOST_RENDER_ERROR');
  }
}

function major(version: string | undefined): string {
  return (version ?? '1').split('.')[0];
}

function isMobileViewport(): boolean {
  return typeof window !== 'undefined' && window.innerWidth < MOBILE_BREAKPOINT;
}
