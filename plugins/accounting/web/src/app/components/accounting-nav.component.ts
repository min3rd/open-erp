import { CommonModule } from '@angular/common';
import { ChangeDetectionStrategy, Component, computed, input, output, signal } from '@angular/core';
import { IconComponent, SharpButtonComponent, TranslatePipe } from '@shared';

export interface AccNavItem {
  screenKey: string;
  labelKey: string;
  icon: string;
  ipoOnly?: boolean;
}

export interface AccNavGroup {
  key: string;
  labelKey: string;
  icon: string;
  items: AccNavItem[];
}

export const ACC_NAV_GROUPS: AccNavGroup[] = [
  {
    key: 'treasury',
    labelKey: 'ACC_NAV_TREASURY',
    icon: 'dollar-sign',
    items: [
      { screenKey: 'home', labelKey: 'ACC_MENU_HOME', icon: 'home' },
      { screenKey: 'requests', labelKey: 'ACC_MENU_REQUESTS', icon: 'file-plus' },
      { screenKey: 'cashbook', labelKey: 'ACC_MENU_CASHBOOK', icon: 'dollar-sign' },
      { screenKey: 'advances', labelKey: 'ACC_MENU_ADVANCES', icon: 'user' },
      { screenKey: 'bank-recon', labelKey: 'ACC_MENU_BANK_RECON', icon: 'columns' },
    ],
  },
  {
    key: 'arap',
    labelKey: 'ACC_NAV_ARAP',
    icon: 'table',
    items: [
      { screenKey: 'ar-ap', labelKey: 'ACC_MENU_AR_AP', icon: 'table' },
      { screenKey: 'payment-runs', labelKey: 'ACC_MENU_PAYMENT_RUNS', icon: 'send' },
    ],
  },
  {
    key: 'gl',
    labelKey: 'ACC_NAV_GL',
    icon: 'list',
    items: [
      { screenKey: 'posting-matrix', labelKey: 'ACC_MENU_POSTING_MATRIX', icon: 'grid' },
      { screenKey: 'gl', labelKey: 'ACC_MENU_GL', icon: 'list' },
      { screenKey: 'assets', labelKey: 'ACC_MENU_ASSETS', icon: 'package' },
      { screenKey: 'vat', labelKey: 'ACC_MENU_VAT', icon: 'tag' },
      { screenKey: 'closing', labelKey: 'ACC_MENU_CLOSING', icon: 'lock' },
    ],
  },
  {
    key: 'reporting',
    labelKey: 'ACC_NAV_REPORTING',
    icon: 'archive',
    items: [
      { screenKey: 'fs-dossiers', labelKey: 'ACC_MENU_FS_DOSSIERS', icon: 'archive' },
      { screenKey: 'equity-ipo', labelKey: 'ACC_MENU_EQUITY_IPO', icon: 'shield', ipoOnly: true },
      { screenKey: 'rpt-disclosure', labelKey: 'ACC_MENU_RPT', icon: 'alert-circle', ipoOnly: true },
      { screenKey: 'consolidation', labelKey: 'ACC_MENU_CONSOLIDATION', icon: 'git-branch' },
    ],
  },
  {
    key: 'setup',
    labelKey: 'ACC_NAV_SETUP',
    icon: 'settings',
    items: [
      { screenKey: 'setup', labelKey: 'ACC_MENU_SETUP', icon: 'layers' },
      { screenKey: 'treasury-setup', labelKey: 'ACC_MENU_TREASURY_SETUP', icon: 'database' },
      { screenKey: 'settings', labelKey: 'ACC_MENU_SETTINGS', icon: 'settings' },
    ],
  },
];

@Component({
  selector: 'app-accounting-nav',
  standalone: true,
  imports: [CommonModule, SharpButtonComponent, IconComponent, TranslatePipe],
  changeDetection: ChangeDetectionStrategy.OnPush,
  templateUrl: './accounting-nav.component.html',
})
export class AccountingNavComponent {
  readonly activeScreen = input.required<string>();
  readonly isMobile = input<boolean>(false);
  readonly isPublicListed = input<boolean>(true);
  readonly navigate = output<string>();

  readonly navOpen = signal(false);

  readonly visibleGroups = computed<AccNavGroup[]>(() =>
    ACC_NAV_GROUPS.map((g) => ({
      ...g,
      items: g.items.filter((i) => !i.ipoOnly || this.isPublicListed()),
    })).filter((g) => g.items.length > 0),
  );

  readonly activeGroupKey = computed<string>(() => {
    const screen = this.activeScreen();
    const match = this.visibleGroups().find((g) => g.items.some((i) => i.screenKey === screen));
    return match?.key ?? 'treasury';
  });

  readonly activeGroupItems = computed<AccNavItem[]>(() => {
    const match = this.visibleGroups().find((g) => g.key === this.activeGroupKey());
    return match?.items ?? [];
  });

  selectGroup(group: AccNavGroup): void {
    const first = group.items[0];
    if (first) this.navigate.emit(first.screenKey);
  }

  select(screenKey: string): void {
    this.navOpen.set(false);
    this.navigate.emit(screenKey);
  }
}
