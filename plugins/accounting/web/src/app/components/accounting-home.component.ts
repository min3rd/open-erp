import { CommonModule } from '@angular/common';
import { ChangeDetectionStrategy, Component, OnInit, computed, inject, input, output, signal } from '@angular/core';
import { BadgeComponent, IconComponent, SharpButtonComponent, SkeletonComponent, TranslatePipe } from '@shared';
import { AccountingApiService, ListData } from '../core/accounting-api.service';
import { formatMoney } from '../core/accounting-display.util';
import { moduleAppUrl, openInOfficeWebApp } from '../core/accounting-office-helper';

interface ModuleLink {
  module_key: string;
  active: boolean;
  route_path: string;
}

@Component({
  selector: 'app-accounting-home',
  standalone: true,
  imports: [CommonModule, BadgeComponent, IconComponent, SharpButtonComponent, SkeletonComponent, TranslatePipe],
  changeDetection: ChangeDetectionStrategy.OnPush,
  templateUrl: './accounting-home.component.html',
})
export class AccountingHomeComponent implements OnInit {
  private api = inject(AccountingApiService);

  readonly overview = input<any>(null);
  readonly pnlReport = input<any>(null);
  readonly navigate = output<string>();
  readonly notified = output<string>();

  readonly moduleLinks = signal<ModuleLink[]>([]);
  readonly syncing = signal(false);

  readonly kpiCards = computed(() => {
    const ov = this.overview();
    if (!ov) return [];
    return [
      { key: 'physical', labelKey: 'ACC_KPI_PHYSICAL', icon: 'dollar-sign', value: formatMoney(ov.physical_balance), route: 'cashbook' },
      { key: 'pending_in', labelKey: 'ACC_KPI_PENDING_IN', icon: 'arrow-down', value: formatMoney(ov.pending_inflow), route: 'requests' },
      { key: 'committed_out', labelKey: 'ACC_KPI_COMMITTED_OUT', icon: 'arrow-up', value: formatMoney(ov.committed_outflow), route: 'cashbook' },
      { key: 'available', labelKey: 'ACC_KPI_AVAILABLE', icon: 'check-circle', value: formatMoney(ov.available_liquidity), route: 'treasury-setup' },
      { key: 'nwc', labelKey: 'ACC_KPI_NWC', icon: 'layers', value: formatMoney(ov.net_working_capital), route: 'ar-ap' },
    ];
  });

  readonly quickReports = [
    { id: 'tb', labelKey: 'ACC_RPT_OPEN_TB_OFFICE', url: '/api/v1/accounting/exports/trial-balance.csv', file: 'trial-balance.csv' },
    { id: 'pnl', labelKey: 'ACC_RPT_OPEN_PNL_OFFICE', url: '/api/v1/accounting/exports/pnl.csv', file: 'pnl-report.csv' },
    { id: 'ar', labelKey: 'ACC_RPT_OPEN_AR_OFFICE', url: '/api/v1/accounting/exports/ar-ap-aging.csv?item_type=AR', file: 'aging-AR.csv' },
    { id: 'ap', labelKey: 'ACC_RPT_OPEN_AP_OFFICE', url: '/api/v1/accounting/exports/ar-ap-aging.csv?item_type=AP', file: 'aging-AP.csv' },
    { id: 'vat', labelKey: 'ACC_RPT_OPEN_VAT_OFFICE', url: '/api/v1/accounting/exports/vat-register.csv', file: 'vat-register.csv' },
  ];

  ngOnInit(): void {
    this.api.get<ListData<ModuleLink>>('/lookups/module-links').subscribe({
      next: (res) => this.moduleLinks.set(res?.data?.items ?? []),
      error: () => this.moduleLinks.set([]),
    });
  }

  linkHref(key: string): string {
    return moduleAppUrl(key);
  }

  openReportInOffice(url: string, file: string): void {
    openInOfficeWebApp(url, file);
  }

  syncSources(): void {
    this.syncing.set(true);
    this.api.post<any>('/ar-ap/sync-sources', {}).subscribe({
      next: () => {
        this.syncing.set(false);
        this.notified.emit('ACC_ARAP_SYNCED');
      },
      error: () => this.syncing.set(false),
    });
  }

  money(v: unknown): string { return formatMoney(v); }
}
