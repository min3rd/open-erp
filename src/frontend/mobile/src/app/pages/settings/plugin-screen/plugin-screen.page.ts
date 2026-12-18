import { Component, OnInit, inject, signal } from '@angular/core';
import { ActivatedRoute } from '@angular/router';
import {
  IonBackButton,
  IonButtons,
  IonContent,
  IonHeader,
  IonTitle,
  IonToolbar,
} from '@ionic/angular/standalone';
import {
  ModuleHostScreen,
  ModuleHostService,
  ModuleRouteChangePayload,
  moduleRouteHref,
  ModuleWebComponentLoaderComponent,
  TranslatePipe,
} from '@shared';
import { ModuleContextService } from '../../../core/module-context.service';

@Component({
  selector: 'app-module-screen',
  standalone: true,
  imports: [
    IonHeader,
    IonToolbar,
    IonTitle,
    IonContent,
    IonButtons,
    IonBackButton,
    TranslatePipe,
    ModuleWebComponentLoaderComponent,
  ],
  templateUrl: './plugin-screen.page.html',
})
export class PluginScreenPage implements OnInit {
  private route = inject(ActivatedRoute);
  private host = inject(ModuleHostService);
  moduleContext = inject(ModuleContextService);

  readonly screen = signal<ModuleHostScreen | null>(null);
  readonly loading = signal(true);
  readonly failed = signal(false);
  /** Module-internal route kept in sync through `op:route-change`. */
  readonly moduleRoute = signal<string>('');

  async ngOnInit(): Promise<void> {
    const moduleKey = this.route.snapshot.paramMap.get('moduleKey')
      ?? this.route.snapshot.paramMap.get('pluginKey')
      ?? '';
    await this.host.loadManifest();
    const screen = this.host.screens().find(
      (item) => item.module_key === moduleKey && (item.platforms ?? ['desktop']).includes('mobile')
    ) ?? this.host.screens().find((item) => item.module_key === moduleKey);
    this.screen.set(screen ?? null);
    this.failed.set(!screen);
    this.loading.set(false);
  }

  onNavigate(path: string): void {
    this.moduleContext.navigate(path);
  }

  onRouteChange(payload: ModuleRouteChangePayload): void {
    const href = moduleRouteHref(payload);
    if (href) {
      this.moduleRoute.set(href.startsWith('/') ? href : `/${href}`);
    }
  }

  /** Shadow isolation declared by the manifest or the entry query fallback. */
  screenIsolation(): 'shadow' | 'light' {
    if (!this.host.shadowDomEnabled()) {
      return 'light';
    }
    const screen = this.screen();
    if (screen?.isolation === 'shadow') {
      return 'shadow';
    }
    const entry = screen?.entry ?? '';
    return entry.includes('isolation=shadow') ? 'shadow' : 'light';
  }

  entryUrl(): string {
    const screen = this.screen();
    const key = screen?.module_key ?? '';
    return this.host.entryUrl(screen?.entry || `/modules/${key}/main.js`);
  }

  retry(): void {
    void this.host.loadManifest(true).then(() => this.ngOnInit());
  }
}
