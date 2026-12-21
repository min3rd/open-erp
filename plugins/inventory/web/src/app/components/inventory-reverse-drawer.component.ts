import { ChangeDetectionStrategy, Component, computed, DestroyRef, effect, inject, input, signal } from '@angular/core';
import { CommonModule } from '@angular/common';
import { ActivatedRoute, Router } from '@angular/router';
import {
  ApiErrorResponse,
  DateFieldComponent,
  DetailItemComponent,
  DetailListComponent,
  DrawerComponent,
  I18nService,
  SharpButtonComponent,
  SharpTextareaComponent,
  SkeletonComponent,
  TranslatePipe,

  FormActionsComponent,
  FormGridComponent
} from '@shared';
import {
  InventoryApiService,
  VoucherDto,
} from '../core/inventory-api.service';
import { InventoryListStateService } from '../core/inventory-list-state.service';
import { InventoryErrorMapper } from '../core/inventory-error.mapper';
import { InventoryToastService } from '../core/inventory-toast.service';
import { codeNameLabel, formatDateOnly, toEndOfDayInstant, todayIso } from '../core/inventory-display.util';
import { bindConfirmEscape, focusFirstInventoryField, focusInventoryElement } from '../core/inventory-confirm-escape';
import { ConfirmLine, InventoryConfirmSummaryComponent } from './inventory-confirm-summary.component';
import { InventoryToastStackComponent } from './inventory-toast-stack.component';

/** F9 — reverse a POSTED voucher (reason + posting date + explicit confirm). */
@Component({
  selector: 'app-inventory-reverse-drawer',
  standalone: true,
  imports: [
    CommonModule,
    DrawerComponent,
    DetailListComponent,
    DetailItemComponent,
    SharpButtonComponent,
    SharpTextareaComponent,
    DateFieldComponent,
    SkeletonComponent,
    TranslatePipe,
    InventoryConfirmSummaryComponent,
    InventoryToastStackComponent,

    FormActionsComponent,
    FormGridComponent
  ],
  changeDetection: ChangeDetectionStrategy.OnPush,
  templateUrl: './inventory-reverse-drawer.component.html',
})
export class InventoryReverseDrawerComponent {
  private api = inject(InventoryApiService);
  private i18n = inject(I18nService);
  private errors = inject(InventoryErrorMapper);
  private toast = inject(InventoryToastService);
  private state = inject(InventoryListStateService);
  private router = inject(Router);
  private route = inject(ActivatedRoute);
  private destroyRef = inject(DestroyRef);

  readonly voucherId = input('');
  readonly kind = input<'receipt' | 'issue' | 'transfer'>('receipt');

  readonly voucher = signal<VoucherDto | null>(null);
  readonly loading = signal(false);
  readonly busy = signal(false);
  readonly reason = signal('');
  readonly postingAt = signal(todayIso());
  readonly errorText = signal('');
  readonly fieldErrors = signal<Record<string, string>>({});

  readonly confirmOpen = computed(() => this.state.get('confirm') === 'reverse');
  readonly confirmLines = computed<ConfirmLine[]>(() => {
    const voucher = this.voucher();
    if (!voucher) {
      return [];
    }
    return [
      { labelKey: 'inventory.col.voucher_no', value: voucher.voucher_no },
      { labelKey: 'inventory.col.status', value: this.i18n.t(`enum.inventory.voucher_status.${voucher.status}`) },
      {
        labelKey: 'inventory.reverse.field.posting_at',
        value: formatDateOnly(this.postingAt()),
      },
    ];
  });

  constructor() {
    let loadedId = '';
    effect(() => {
      const id = this.voucherId();
      if (id && id !== loadedId) {
        loadedId = id;
        this.load(id);
      }
    });
    bindConfirmEscape(
      () => this.confirmOpen(),
      () => this.cancelConfirm(),
      this.destroyRef,
    );
  }

  private load(id: string): void {
    this.loading.set(true);
    const call = this.kind() === 'issue'
      ? this.api.getIssue(id)
      : this.kind() === 'transfer'
        ? this.api.getTransfer(id)
        : this.api.getReceipt(id);
    call.subscribe({
      next: (res) => {
        this.voucher.set(res.data ?? null);
        this.loading.set(false);
      },
      error: (err: ApiErrorResponse) => {
        this.loading.set(false);
        this.errorText.set(this.errors.text(err));
      },
    });
  }

  fieldError(field: string): string {
    return this.fieldErrors()[field] ?? '';
  }

  voucherWarehouseText(v: VoucherDto): string {
    if (v.from_warehouse_code || v.to_warehouse_code) {
      const from = codeNameLabel(v.from_warehouse_code, v.from_warehouse_name);
      const to = codeNameLabel(v.to_warehouse_code, v.to_warehouse_name);
      return [from, to].filter(Boolean).join(' -> ');
    }
    return codeNameLabel(v.warehouse_code, v.warehouse_name);
  }

  openConfirm(): void {
    const errors: Record<string, string> = {};
    if (!this.reason().trim()) {
      errors['reason'] = this.i18n.t('inventory.error.INV_VALIDATION_REQUIRED');
    }
    this.fieldErrors.set(errors);
    if (Object.keys(errors).length) {
      this.focusFirstFieldError(errors);
      return;
    }
    this.errorText.set('');
    this.state.patch({ confirm: 'reverse' });
  }

  cancelConfirm(): void {
    this.state.patch({ confirm: null });
    focusInventoryElement('inventory-reverse-btn-confirm');
  }

  submit(): void {
    const id = this.voucherId();
    if (!id || this.busy()) {
      return;
    }
    this.busy.set(true);
    this.errorText.set('');
    const posting = this.postingAt().trim();
    this.api.reverseVoucher(id, {
      reason: this.reason().trim(),
      posting_at: posting ? toEndOfDayInstant(posting) : null,
    }).subscribe({
      next: (res) => {
        this.busy.set(false);
        const reversal = res.data;
        this.toast.notify('success', 'inventory.toast.voucher_reversed', {
          voucher_no: reversal?.voucher_no ?? this.voucher()?.voucher_no ?? '',
        });
        this.state.patch({ confirm: null });
        if (reversal?.id) {
          const route = this.routeFor(this.kind());
          void this.router.navigate([`/${route}`], {
            relativeTo: this.route,
            queryParams: { drawer: this.kind(), id: reversal.id, step: 1 },
          });
        } else {
          this.state.patch({ drawer: this.kind(), confirm: null });
        }
      },
      error: (err: ApiErrorResponse) => {
        this.busy.set(false);
        this.applyError(err);
      },
    });
  }

  private routeFor(kind: string): string {
    return kind === 'issue' ? 'issues' : kind === 'transfer' ? 'transfers' : 'receipts';
  }

  private applyError(err: ApiErrorResponse): void {
    const mapped = this.errors.map(err);
    const fields: Record<string, string> = {};
    for (const item of mapped.fields) {
      if (item.field === 'reason' || item.field === 'posting_at') {
        fields[item.field] = item.message;
      }
    }
    this.fieldErrors.set(fields);
    if (Object.keys(fields).length) {
      this.errorText.set('');
      this.focusFirstFieldError(fields);
    } else {
      this.errorText.set(mapped.message);
    }
  }

  private focusFirstFieldError(fields: Record<string, string>): void {
    focusFirstInventoryField(fields, [
      ['reason', 'inventory-reverse-input-reason'],
      ['posting_at', 'inventory-reverse-input-posting-at'],
    ]);
  }

  close(): void {
    this.state.patch({
      drawer: this.kind(),
      confirm: null,
      step: null,
    });
  }
}
