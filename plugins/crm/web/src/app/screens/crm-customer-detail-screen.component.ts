import {
  ChangeDetectionStrategy,
  Component,
  DestroyRef,
  OnInit,
  computed,
  inject,
  signal,
} from '@angular/core';
import { CommonModule } from '@angular/common';
import { ActivatedRoute, NavigationEnd, Router, RouterOutlet } from '@angular/router';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { filter } from 'rxjs';
import {
  BadgeComponent,
  DetailItemComponent,
  DetailListComponent,
  IconComponent,
  I18nService,
  PageHeaderComponent,
  SharpButtonComponent,
  SkeletonComponent,
  TabItem,
  TabStripComponent,
  TranslatePipe,
} from '@shared';
import { CrmActivityDrawerComponent } from '../components/crm-activity-drawer.component';
import { CrmCustomerDrawerComponent } from '../components/crm-customer-drawer.component';
import { CrmCustomerDetailService } from '../core/crm-customer-detail.service';
import { CrmDrawerSaved } from '../core/crm-drawer.model';
import { CrmPermissionService } from '../core/crm-permission.service';
import { CrmWorkingContextService } from '../core/crm-working-context.service';
import {
  crmBadgeVariant,
  crmEnumLabel,
  formatCrmNumber,
  referrerDisplay,
  referrerIsInactive,
} from '../core/crm-display.util';

const CUSTOMER_TABS = ['overview', 'orders', 'debt', 'tickets', 'contacts', 'activities'];

/** Customer 360 shell (DES-UI-S14-001 §3 #4): nested child routes + profile. */
@Component({
  selector: 'app-crm-customer-detail-screen',
  standalone: true,
  imports: [
    CommonModule,
    RouterOutlet,
    PageHeaderComponent,
    TabStripComponent,
    DetailListComponent,
    DetailItemComponent,
    BadgeComponent,
    SharpButtonComponent,
    SkeletonComponent,
    IconComponent,
    CrmCustomerDrawerComponent,
    CrmActivityDrawerComponent,
    TranslatePipe,
  ],
  changeDetection: ChangeDetectionStrategy.OnPush,
  templateUrl: './crm-customer-detail-screen.component.html',
  host: { class: 'flex min-h-0 min-w-0 flex-1 flex-col' },
})
export class CrmCustomerDetailScreenComponent implements OnInit {
  private route = inject(ActivatedRoute);
  private router = inject(Router);
  private destroyRef = inject(DestroyRef);
  private i18n = inject(I18nService);
  readonly detail = inject(CrmCustomerDetailService);
  readonly permissions = inject(CrmPermissionService);
  readonly workingContext = inject(CrmWorkingContextService);

  readonly accountId = signal('');
  readonly currentUrl = signal('');
  readonly drawer = signal('');
  readonly toastKey = signal('');
  readonly toastParams = signal<Record<string, unknown>>({});

  readonly tabs: TabItem[] = [
    { id: 'overview', labelKey: 'crm.customer.detail.tab.overview' },
    { id: 'orders', labelKey: 'crm.customer.detail.tab.orders' },
    { id: 'debt', labelKey: 'crm.customer.detail.tab.debt' },
    { id: 'tickets', labelKey: 'crm.customer.detail.tab.tickets' },
    { id: 'contacts', labelKey: 'crm.customer.detail.tab.contacts' },
    { id: 'activities', labelKey: 'crm.customer.detail.tab.activities' },
  ];

  readonly profile = this.detail.profile;

  readonly activeTab = computed(() => {
    const path = (this.currentUrl() || '').split('?')[0];
    const segments = path.split('/').filter(Boolean);
    const tab = segments[2] ?? 'overview';
    return CUSTOMER_TABS.includes(tab) ? tab : 'overview';
  });

  readonly canEdit = computed(() => this.permissions.has('crm:account:manage'));
  readonly canCreateOpportunity = computed(() => this.permissions.has('crm:opportunity:manage'));
  readonly canCreateQuotation = computed(() => this.permissions.has('crm:quotation:manage'));
  readonly canAddActivity = computed(() => this.permissions.has('crm:activity:manage'));
  readonly showCredit = computed(
    () => this.permissions.has('crm:credit-limit:read') && Boolean(this.profile()),
  );

  readonly accountDisplay = computed(() => {
    const profile = this.profile();
    if (!profile) {
      return '';
    }
    return [profile.account_code, profile.name].filter((part) => Boolean(part && part.trim())).join(' - ');
  });

  readonly phone = computed(() => (this.profile()?.phone ?? '').trim());
  readonly email = computed(() => (this.profile()?.email ?? '').trim());
  readonly branchDisplay = computed(() => {
    const profile = this.profile();
    return (profile?.branch_name ?? profile?.branch_display ?? '').trim();
  });
  readonly ownerDisplay = computed(() => (this.profile()?.owner_display ?? '').trim());
  readonly statusLabel = computed(() => {
    const raw = (this.profile()?.status ?? '').toUpperCase();
    return raw ? crmEnumLabel(this.i18n, 'account_status', raw) : '';
  });
  readonly statusVariant = computed(() => crmBadgeVariant(this.profile()?.status));
  readonly typeLabel = computed(() => {
    const raw = (this.profile()?.customer_type ?? '').toUpperCase();
    return raw ? crmEnumLabel(this.i18n, 'customer_type', raw) : '';
  });
  readonly creditDisplay = computed(() => {
    const profile = this.profile();
    if (!profile) {
      return '';
    }
    if (profile.credit_limit_unlimited === true) {
      return this.i18n.t('crm.customer.credit_unlimited');
    }
    return formatCrmNumber(profile.credit_limit) || '';
  });

  readonly referrerTypeLabel = computed(() =>
    crmEnumLabel(this.i18n, 'referrer_type', this.profile()?.referrer_type ?? 'NONE'),
  );
  readonly referrerDisplayText = computed(() =>
    referrerDisplay(this.profile(), this.i18n.t('COMMON_EMPTY_VALUE')),
  );
  readonly referrerPhone = computed(
    () => (this.profile()?.referrer_phone ?? '').trim() || this.i18n.t('COMMON_EMPTY_VALUE'),
  );
  readonly referrerNote = computed(
    () => (this.profile()?.referrer_note ?? '').trim() || this.i18n.t('COMMON_EMPTY_VALUE'),
  );
  readonly referrerInactive = computed(() => referrerIsInactive(this.profile()));

  readonly defaultBranchId = computed(() => {
    const context = this.workingContext.context();
    return this.workingContext.effectiveDefaults().branch_id || context.branch_id || '';
  });

  readonly toastMessage = computed(() => {
    const key = this.toastKey();
    return key ? this.i18n.t(key, this.toastParams()) : '';
  });

  ngOnInit(): void {
    this.currentUrl.set(this.router.url);
    this.router.events
      .pipe(
        filter((event): event is NavigationEnd => event instanceof NavigationEnd),
        takeUntilDestroyed(this.destroyRef),
      )
      .subscribe((event) => this.currentUrl.set(event.urlAfterRedirects));

    this.route.paramMap.pipe(takeUntilDestroyed(this.destroyRef)).subscribe((params) => {
      const id = (params.get('id') ?? '').trim();
      this.accountId.set(id);
      this.detail.load(id, true);
    });

    this.route.queryParamMap.pipe(takeUntilDestroyed(this.destroyRef)).subscribe((query) => {
      this.drawer.set(query.get('drawer') ?? '');
    });

    this.destroyRef.onDestroy(() => this.detail.reset());
  }

  retry(): void {
    this.detail.refresh();
  }

  openTab(tab: string): void {
    if (!CUSTOMER_TABS.includes(tab)) {
      return;
    }
    const branch = this.route.snapshot.queryParamMap.get('branch');
    void this.router
      .navigate(['/customers', this.accountId(), tab], {
        queryParams: branch ? { branch } : {},
      })
      .catch(() => undefined);
  }

  backToList(): void {
    const branch = this.route.snapshot.queryParamMap.get('branch');
    void this.router
      .navigate(['/customers'], { queryParams: branch ? { branch } : {} })
      .catch(() => undefined);
  }

  callPhone(): void {
    const phone = this.phone();
    if (!phone || typeof window === 'undefined') {
      return;
    }
    window.location.href = `tel:${phone.replace(/[^\d+]/g, '')}`;
  }

  editAccount(): void {
    this.openDrawer('account');
  }

  addActivity(): void {
    this.openDrawer('activity');
  }

  createOpportunity(): void {
    void this.router
      .navigateByUrl(`/opportunities?drawer=opportunity&account_id=${encodeURIComponent(this.accountId())}`)
      .catch(() => undefined);
  }

  createQuotation(): void {
    void this.router
      .navigateByUrl(
        `/quotations?drawer=quotation&tab=lines&account_id=${encodeURIComponent(this.accountId())}`,
      )
      .catch(() => undefined);
  }

  private openDrawer(name: string): void {
    this.patchQuery({ drawer: name }, false);
  }

  private closeDrawer(): void {
    this.patchQuery({ drawer: null }, true);
  }

  private patchQuery(patch: Record<string, string | null>, replace: boolean): void {
    void this.router
      .navigate([], {
        relativeTo: this.route,
        queryParams: patch,
        queryParamsHandling: 'merge',
        replaceUrl: replace,
      })
      .catch(() => undefined);
  }

  onDrawerClosed(): void {
    this.closeDrawer();
  }

  onSaved(event: CrmDrawerSaved): void {
    this.closeDrawer();
    this.detail.refresh();
    this.detail.bumpReload();
    this.toastKey.set(event.messageKey);
    this.toastParams.set(event.params ?? {});
  }

  clearToast(): void {
    this.toastKey.set('');
    this.toastParams.set({});
  }
}
