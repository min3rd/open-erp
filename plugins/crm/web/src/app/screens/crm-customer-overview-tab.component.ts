import { ChangeDetectionStrategy, Component, computed, inject } from '@angular/core';
import { CommonModule } from '@angular/common';
import { Router } from '@angular/router';
import {
  BadgeComponent,
  I18nService,
  SharpButtonComponent,
  TranslatePipe,
} from '@shared';
import { CrmCustomerDetailService } from '../core/crm-customer-detail.service';
import {
  CrmActivity,
  CrmContact,
  CrmOpportunity,
} from '../core/crm.model';
import {
  crmAgingBucketRows,
  crmBadgeVariant,
  crmEnumLabel,
  formatCrmDate,
  formatCrmDateOnly,
  formatCrmNumber,
} from '../core/crm-display.util';

/** Customer 360 overview tab — renders from the single parent overview request. */
@Component({
  selector: 'app-crm-customer-overview-tab',
  standalone: true,
  imports: [CommonModule, BadgeComponent, SharpButtonComponent, TranslatePipe],
  changeDetection: ChangeDetectionStrategy.OnPush,
  templateUrl: './crm-customer-overview-tab.component.html',
  host: { class: 'flex min-h-0 min-w-0 flex-1 flex-col' },
})
export class CrmCustomerOverviewTabComponent {
  private router = inject(Router);
  private i18n = inject(I18nService);
  readonly detail = inject(CrmCustomerDetailService);

  readonly overview = this.detail.overview;

  readonly contacts = computed<CrmContact[]>(() => {
    const raw = this.overview()?.contacts;
    if (Array.isArray(raw)) {
      return raw;
    }
    if (raw && typeof raw === 'object' && Array.isArray((raw as { items?: unknown[] }).items)) {
      return ((raw as { items?: CrmContact[] }).items ?? []);
    }
    return [];
  });

  readonly contactsPreview = computed(() => this.contacts().slice(0, 5));

  readonly openOpportunities = computed<CrmOpportunity[]>(() => {
    const raw = this.overview()?.open_opportunities;
    return Array.isArray(raw) ? (raw as CrmOpportunity[]) : [];
  });

  readonly openOpportunityCount = computed(() => {
    const raw = this.overview()?.open_opportunities;
    if (Array.isArray(raw)) {
      return raw.length;
    }
    return typeof raw === 'number' ? raw : 0;
  });

  readonly recentActivities = computed<CrmActivity[]>(() => {
    const raw = this.overview()?.recent_activities ?? this.overview()?.activities;
    return Array.isArray(raw) ? (raw as CrmActivity[]) : [];
  });

  readonly recentActivitiesPreview = computed(() => this.recentActivities().slice(0, 5));

  readonly ordersSummary = computed<Record<string, unknown>>(() => {
    const raw = this.overview()?.orders_summary ?? this.overview()?.orders;
    return this.asRecord(raw);
  });

  readonly arSummary = computed<Record<string, unknown>>(() => {
    const overview = this.overview();
    return this.asRecord(overview?.ar_summary ?? overview?.receivable_summary ?? overview?.receivable);
  });

  readonly ticketsSummary = computed<Record<string, unknown>>(() => {
    const raw = this.overview()?.tickets_summary ?? this.overview()?.tickets;
    return this.asRecord(raw);
  });

  readonly totalOrders = computed(() => this.readNumber(this.ordersSummary(), ['total_orders', 'count', 'total']) ?? 0);
  readonly pendingOrders = computed(() => this.readNumber(this.ordersSummary(), ['pending_count', 'pending']) ?? 0);
  readonly totalOrdersAmount = computed(() =>
    formatCrmNumber(this.readNumber(this.ordersSummary(), ['total_amount', 'amount'])) || '0',
  );
  readonly arOpen = computed(() =>
    formatCrmNumber(this.readNumber(this.arSummary(), ['open_amount', 'open', 'balance'])) || '0',
  );
  readonly arOverdue = computed(() =>
    formatCrmNumber(this.readNumber(this.arSummary(), ['overdue_amount', 'overdue'])) || '0',
  );
  readonly arOverdueCount = computed(() => this.readNumber(this.arSummary(), ['overdue_count']) ?? 0);
  readonly totalTickets = computed(() => this.readNumber(this.ticketsSummary(), ['total_tickets', 'total', 'count']) ?? 0);
  readonly openTickets = computed(() => this.readNumber(this.ticketsSummary(), ['open_tickets', 'open']) ?? 0);

  readonly buckets = computed(() => crmAgingBucketRows(this.arSummary()));

  private asRecord(raw: unknown): Record<string, unknown> {
    if (raw && typeof raw === 'object' && !Array.isArray(raw)) {
      return raw as Record<string, unknown>;
    }
    if (typeof raw === 'number') {
      return { count: raw };
    }
    return {};
  }

  private readNumber(source: Record<string, unknown>, keys: string[]): number | null {
    for (const key of keys) {
      const raw = source[key];
      if (raw !== null && raw !== undefined && raw !== '' && Number.isFinite(Number(raw))) {
        return Number(raw);
      }
    }
    return null;
  }

  goTab(tab: string): void {
    const id = this.detail.accountId();
    if (!id) {
      return;
    }
    void this.router.navigate(['/customers', id, tab]).catch(() => undefined);
  }

  enumLabel(enumSnake: string, value: unknown): string {
    return crmEnumLabel(this.i18n, enumSnake, value) || String(value ?? '');
  }

  badgeVariant(value: unknown): 'success' | 'warning' | 'danger' | 'info' | 'default' {
    return crmBadgeVariant(value);
  }

  dateText(value: unknown): string {
    return formatCrmDate(value) || '—';
  }

  dateOnlyText(value: unknown): string {
    return formatCrmDateOnly(value) || '—';
  }

  amountText(value: unknown): string {
    return formatCrmNumber(value) || '—';
  }
}
