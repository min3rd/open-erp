import { CommonModule } from '@angular/common';
import {
  Component,
  ElementRef,
  HostListener,
  Input,
  OnInit,
  computed,
  inject,
  signal,
} from '@angular/core';
import {
  I18nService,
  IconComponent,
  TranslatePipe,
  isValidWorkingContextId,
} from '@shared';
import { DoctplRouteService } from './services/doctpl-route.service';
import { DoctplUiService } from './services/doctpl-ui.service';
import { DoctplService } from './services/doctpl.service';
import { TemplateRegistryComponent } from './pages/template-registry.component';
import { StudioComponent } from './pages/studio.component';
import { OutputHistoryComponent } from './pages/output-history.component';
import { MailLogComponent } from './pages/mail-log.component';
import { BatchJobsComponent } from './pages/batch-jobs.component';
import { SettingsComponent } from './pages/settings.component';
import { VerifyComponent } from './pages/verify.component';

interface PluginContext {
  theme?: string;
  language?: string;
  permissions?: string[];
  tenant?: { id: string; name: string } | null;
  user?: { id: string; name: string; email: string } | null;
  navigate?: (path: string) => void;
  notify?: (payload: unknown) => void;
}

type DoctplTab = 'templates' | 'outputs' | 'emails' | 'batch-jobs' | 'settings';

@Component({
  selector: 'app-document-template-app',
  standalone: true,
  imports: [
    CommonModule,
    TranslatePipe,
    IconComponent,
    TemplateRegistryComponent,
    StudioComponent,
    OutputHistoryComponent,
    MailLogComponent,
    BatchJobsComponent,
    SettingsComponent,
    VerifyComponent,
  ],
  templateUrl: './document-template-app.component.html',
})
export class DocumentTemplateAppComponent implements OnInit {
  private host = inject<ElementRef<HTMLElement>>(ElementRef);
  private i18n = inject(I18nService);
  private api = inject(DoctplService);
  readonly nav = inject(DoctplRouteService);
  readonly ui = inject(DoctplUiService);

  private _context: PluginContext | null = null;
  private _routeAssigned = false;

  @Input()
  get context(): PluginContext | null {
    return this._context;
  }
  set context(value: PluginContext | null) {
    this._context = value;
    if (value?.language) {
      this.i18n.setLanguage(value.language as never);
    }
    const tenantId = value?.tenant?.id;
    const userId = value?.user?.id;
    this.nav.setIdentity(
      isValidWorkingContextId(tenantId) ? tenantId : '',
      isValidWorkingContextId(userId) ? userId : '',
    );
  }

  @Input()
  set language(lang: string | undefined) {
    if (lang) {
      this.i18n.setLanguage(lang as never);
    }
  }

  @Input()
  set route(value: string | undefined) {
    if (value !== undefined && value !== null) {
      this._routeAssigned = true;
      this.applyRoute(value);
    }
  }

  readonly isMobile = signal(typeof window !== 'undefined' ? window.innerWidth < 768 : false);

  readonly tab = computed<DoctplTab>(() => {
    const path = this.nav.normalizedPath();
    if (path.includes('/outputs')) return 'outputs';
    if (path.includes('/emails')) return 'emails';
    if (path.includes('/batch-jobs')) return 'batch-jobs';
    if (path.includes('/settings')) return 'settings';
    return 'templates';
  });

  readonly isMobileNav = computed(() => this.isMobile());

  readonly view = computed<'registry' | 'studio' | 'outputs' | 'emails' | 'batch-jobs' | 'settings' | 'verify'>(() => {
    const path = this.nav.normalizedPath();
    if (path.includes('/studio/')) return 'studio';
    if (path.includes('/verify/')) return 'verify';
    if (path.includes('/outputs')) return 'outputs';
    if (path.includes('/emails')) return 'emails';
    if (path.includes('/batch-jobs')) return 'batch-jobs';
    if (path.includes('/settings')) return 'settings';
    return 'registry';
  });

  readonly studioTemplateId = computed(() => {
    const match = this.nav.normalizedPath().match(/\/studio\/([^/?#]+)/);
    return match ? match[1] : '';
  });

  readonly verifyToken = computed(() => {
    const match = this.nav.normalizedPath().match(/\/verify\/([^/?#]+)/);
    return match ? decodeURIComponent(match[1]) : '';
  });

  get permissions(): string[] {
    return this.context?.permissions ?? [];
  }

  can(permission: string): boolean {
    const permissions = this.permissions;
    if (!permissions.length) {
      return true;
    }
    return permissions.includes('*') || permissions.includes(permission);
  }

  ngOnInit(): void {
    this.nav.attach(this.host.nativeElement);
    const routeAttribute = this.host.nativeElement.getAttribute('route');
    if (!this._routeAssigned && routeAttribute !== null) {
      this.applyRoute(routeAttribute);
    }
    const origin = this.host.nativeElement.getAttribute('runtime-origin');
    if (origin) {
      this.api.setRuntimeOrigin(origin);
    }
  }

  @HostListener('window:resize')
  onResize(): void {
    this.isMobile.set(window.innerWidth < 768);
  }

  applyRoute(value: string | undefined): void {
    if (value !== undefined && value !== null) {
      this.nav.setFromHost(value);
    }
  }

  setTab(tab: DoctplTab): void {
    this.nav.navigate(`/${tab}`);
  }

  go(path: string): void {
    this.nav.navigate(path);
  }

  toastMessage(code: string, params?: Record<string, unknown>): string {
    const key = this.resolveErrorKey(code);
    return this.i18n.t(key, params);
  }

  /** Toast codes may arrive bare from the API; map them to `doctpl.error.*`. */
  private resolveErrorKey(code: string): string {
    if (!code) {
      return 'doctpl.error.unexpected';
    }
    if (this.i18n.t(code) !== code) {
      return code;
    }
    const prefixed = `doctpl.error.${code}`;
    return this.i18n.t(prefixed) !== prefixed ? prefixed : 'doctpl.error.unexpected';
  }
}
