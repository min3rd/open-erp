import { Component, OnInit, computed, inject } from '@angular/core';
import {
  IonHeader,
  IonToolbar,
  IonTitle,
  IonContent,
  IonButtons,
  IonMenuButton,
  NavController,
} from '@ionic/angular/standalone';
import { AuthService } from '../../core/auth.service';
import { ModuleContextService } from '../../core/module-context.service';
import {
  TranslateDirective,
  TranslatePipe,
  SharpButtonComponent,
  BadgeComponent,
  ModuleSlotComponent,
  ColorVariant,
} from '@shared';

@Component({
  selector: 'app-dashboard',
  standalone: true,
  imports: [
    IonHeader,
    IonToolbar,
    IonTitle,
    IonContent,
    IonButtons,
    IonMenuButton,
    TranslateDirective,
    TranslatePipe,
    SharpButtonComponent,
    BadgeComponent,
    ModuleSlotComponent
  ],
  templateUrl: './dashboard.page.html'
})
export class DashboardPage implements OnInit {
  auth = inject(AuthService);
  navCtrl = inject(NavController);
  moduleContext = inject(ModuleContextService);

  readonly badgeInfo = ColorVariant.INFO;
  readonly buttonSecondary = ColorVariant.SECONDARY;
  readonly canBrowseCatalog = computed(() => this.auth.hasPermission('catalog:item:read') !== false);

  ngOnInit(): void {
    // Notification contributions are rendered by the plugin slot in the header.
  }

  openModulePath(path: string) {
    this.moduleContext.navigate(path);
  }

  openCatalog() {
    this.navCtrl.navigateForward(['/settings/catalog']);
  }

  openAccount() {
    this.navCtrl.navigateForward(['/account']);
  }
}
