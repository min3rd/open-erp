import {
  ChangeDetectionStrategy,
  Component,
  ElementRef,
  OnDestroy,
  OnInit,
  inject,
  signal,
  viewChild,
} from '@angular/core';
import { firstValueFrom } from 'rxjs';
import {
  IonHeader,
  IonToolbar,
  IonTitle,
  IonContent,
  IonButtons,
  IonBackButton,
  IonMenuButton,
} from '@ionic/angular/standalone';
import { TranslatePipe } from '@shared';
import { ModuleService } from '../../../core/module.service';
import { environment } from '../../../../environments/environment';

/**
 * Mobile host for the catalog Web Component (ADR-S05-001 A10): the module UI
 * renders read-only with the Core mobile token injected by the interceptor and
 * the static same-origin module bundle loaded from `/modules/catalog/main.js`
 * (prefixed by `environment.moduleAssetsBaseUrl` when configured).
 */
@Component({
  selector: 'app-catalog-browse',
  standalone: true,
  imports: [IonHeader, IonToolbar, IonTitle, IonContent, IonButtons, IonBackButton, IonMenuButton, TranslatePipe],
  templateUrl: './catalog.page.html',
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class CatalogBrowsePage implements OnInit, OnDestroy {
  private static loadedScriptUrl = '';

  private modules = inject(ModuleService);
  private host = viewChild.required<ElementRef<HTMLElement>>('host');

  readonly loading = signal(true);
  readonly failed = signal(false);
  private element: HTMLElement | null = null;

  ngOnInit(): void {
    void this.load();
  }

  ngOnDestroy(): void {
    this.element?.remove();
    this.element = null;
  }

  private async load(): Promise<void> {
    this.loading.set(true);
    this.failed.set(false);
    try {
      const response = await firstValueFrom(this.modules.uiManifest('mobile'));
      const screen = (response?.data?.screens ?? []).find((item) => item.module_key === 'catalog');
      if (!screen) {
        throw new Error('catalog module unavailable');
      }
      const entry = screen.entry || '/modules/catalog/main.js';
      await this.loadScript(this.resolveAssetUrl(entry));
      await customElements.whenDefined('op-catalog-app');
      this.mount();
      this.loading.set(false);
    } catch {
      this.failed.set(true);
      this.loading.set(false);
    }
  }

  private mount(): void {
    this.element?.remove();
    const element = document.createElement('op-catalog-app') as HTMLElement & {
      route: string;
      scope: string;
      readonly: boolean;
      apiBaseUrl: string;
    };
    element.route = '/';
    element.scope = 'tenant';
    element.readonly = true;
    element.apiBaseUrl = environment.apiBaseUrl;
    element.style.display = 'block';
    element.style.height = '100%';
    this.host().nativeElement.appendChild(element);
    this.element = element;
  }

  private resolveAssetUrl(entry: string): string {
    if (/^https?:\/\//i.test(entry)) {
      return entry;
    }
    const base = (environment.moduleAssetsBaseUrl ?? '').replace(/\/$/, '');
    const path = entry.startsWith('/') ? entry : `/${entry}`;
    return `${base}${path}`;
  }

  private loadScript(url: string): Promise<void> {
    if (CatalogBrowsePage.loadedScriptUrl === url) {
      return Promise.resolve();
    }
    return new Promise((resolve, reject) => {
      const script = document.createElement('script');
      script.type = 'module';
      script.src = url;
      script.onload = () => {
        CatalogBrowsePage.loadedScriptUrl = url;
        resolve();
      };
      script.onerror = () => reject(new Error('catalog module bundle failed to load'));
      document.head.appendChild(script);
    });
  }
}
