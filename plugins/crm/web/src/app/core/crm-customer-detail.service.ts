import { Injectable, computed, inject, signal } from '@angular/core';
import { ApiErrorResponse, I18nService } from '@shared';
import { CrmApiService } from './crm-api.service';
import { CrmErrorMapper } from './crm-error.mapper';
import { CrmCustomer360Overview } from './crm.model';

/**
 * Shared state for the Customer 360 route tree. The parent screen performs the
 * single `GET /accounts/{id}/overview` request; child tabs read the loaded
 * overview or call their own subresource endpoints.
 */
@Injectable({ providedIn: 'root' })
export class CrmCustomerDetailService {
  private api = inject(CrmApiService);
  private i18n = inject(I18nService);
  private errors = inject(CrmErrorMapper);

  readonly accountId = signal('');
  readonly overview = signal<CrmCustomer360Overview | null>(null);
  readonly loading = signal(false);
  readonly errorText = signal('');
  readonly reloadTick = signal(0);

  readonly profile = computed(() => this.overview()?.profile ?? this.overview()?.account ?? null);

  private loadedFor = '';
  private requestSeq = 0;

  load(accountId: string, force = false): void {
    const id = (accountId ?? '').trim();
    this.accountId.set(id);
    if (!id) {
      this.requestSeq += 1;
      this.overview.set(null);
      this.loading.set(false);
      this.errorText.set(this.i18n.t('crm.error.account_not_found'));
      return;
    }
    if (!force && id === this.loadedFor && this.overview()) {
      return;
    }
    const seq = ++this.requestSeq;
    this.loading.set(true);
    this.errorText.set('');
    this.api.accountOverview(id).subscribe({
      next: (response) => {
        if (seq !== this.requestSeq) {
          return;
        }
        this.loadedFor = id;
        this.overview.set(response?.data ?? null);
        this.loading.set(false);
      },
      error: (error: ApiErrorResponse) => {
        if (seq !== this.requestSeq) {
          return;
        }
        this.overview.set(null);
        this.loading.set(false);
        this.errorText.set(this.errors.map(error).message);
      },
    });
  }

  refresh(): void {
    this.load(this.accountId(), true);
  }

  bumpReload(): void {
    this.reloadTick.update((value) => value + 1);
  }

  reset(): void {
    this.requestSeq += 1;
    this.accountId.set('');
    this.overview.set(null);
    this.loading.set(false);
    this.errorText.set('');
    this.loadedFor = '';
  }
}
