import { Component, ElementRef, HostListener, OnInit, computed, inject, input, output, signal } from '@angular/core';
import { RouterLink } from '@angular/router';
import { LanguageSwitcherComponent } from '../language-switcher/language-switcher.component';
import { ThemeSwitcherComponent } from '../theme-switcher/theme-switcher.component';
import { TenantSwitcherComponent, TenantSwitcherItem } from '../tenant-switcher/tenant-switcher.component';
import { IconComponent } from '../icon/icon.component';
import { TranslatePipe } from '../../i18n/translate.pipe';
import { ModuleContext, ModuleRouteChangePayload } from '../../module-host/module-host.model';
import { moduleRouteHref } from '../../module-host/module-route';
import { ModuleSlotComponent } from '../../module-host/module-slot/module-slot.component';
import { ModuleHostService } from '../../module-host/module-host.service';

/**
 * Account menu: the user name is the only topbar control, and theme/language
 * selectors plus account/logout live in the popup. Keeps the topbar compact
 * instead of showing three separate inline control groups.
 */
@Component({
  selector: 'app-user-menu',
  standalone: true,
  imports: [RouterLink, LanguageSwitcherComponent, ThemeSwitcherComponent, TenantSwitcherComponent, IconComponent, TranslatePipe, ModuleSlotComponent],
  templateUrl: './user-menu.component.html'
})
export class UserMenuComponent implements OnInit {
  private host = inject(ElementRef<HTMLElement>);
  private moduleHost = inject(ModuleHostService);

  /** Stable id forwarded to the account-menu trigger. */
  buttonId = input<string>('');
  /** Stable id forwarded to the account-menu panel. */
  panelId = input<string>('');
  userName = input<string>('');
  userEmail = input<string>('');
  showAccount = input<boolean>(true);
  settingsPath = input<string | null>(null);
  platformPath = input<string | null>(null);
  tenants = input<TenantSwitcherItem[]>([]);
  currentTenantId = input<string | null>(null);
  moduleContext = input<ModuleContext | null>(null);

  openAccount = output<void>();
  logout = output<void>();
  switchTenant = output<string>();
  moduleNavigate = output<string>();

  readonly open = signal(false);
  readonly displayName = computed(() => this.userName() || this.userEmail());
  readonly initial = computed(() => (this.displayName() || 'U').charAt(0).toUpperCase());

  ngOnInit(): void {
    if (!this.moduleHost.manifest()) {
      void this.moduleHost.loadManifest();
    }
  }

  @HostListener('document:click', ['$event'])
  onDocumentClick(event: MouseEvent): void {
    if (this.open() && !this.host.nativeElement.contains(event.target as Node)) {
      this.open.set(false);
    }
  }

  @HostListener('document:keydown.escape')
  onEscape(): void {
    this.open.set(false);
  }

  toggle(): void {
    this.open.update((value) => !value);
  }

  onAccount(): void {
    this.open.set(false);
    this.openAccount.emit();
  }

  onSwitchTenant(tenantId: string): void {
    this.open.set(false);
    this.switchTenant.emit(tenantId);
  }

  onModuleNavigate(path: string): void {
    this.open.set(false);
    this.moduleNavigate.emit(path);
  }

  onModuleRouteChange(payload: ModuleRouteChangePayload): void {
    this.onModuleNavigate(moduleRouteHref(payload));
  }

  onLogout(): void {
    this.open.set(false);
    this.logout.emit();
  }
}
