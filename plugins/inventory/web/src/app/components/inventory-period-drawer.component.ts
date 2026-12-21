import { ChangeDetectionStrategy, Component, computed, DestroyRef, inject, input, output, signal } from '@angular/core';
import { CommonModule } from '@angular/common';
import {
  ApiErrorResponse,
  DateFieldComponent,
  DetailItemComponent,
  DetailListComponent,
  DrawerComponent,
  I18nService,
  MonthFieldComponent,
  SharpButtonComponent,
  SharpTextareaComponent,
  TranslatePipe,

  FormActionsComponent,
  FormGridComponent,
  FormSectionComponent,
  SharpInputComponent
} from '@shared';
import { InventoryApiService, PeriodDto } from '../core/inventory-api.service';
import { InventoryListStateService } from '../core/inventory-list-state.service';
import { InventoryErrorMapper } from '../core/inventory-error.mapper';
import { InventoryToastService } from '../core/inventory-toast.service';
import {
  dateRangeInvalid,
  formatDate,
  formatDateOnly,
  formatMonth,
  isUuid,
  toEndOfDayInstant,
  toPeriodMonthDate,
} from '../core/inventory-display.util';
import { bindConfirmEscape, focusFirstInventoryField, focusInventoryElement } from '../core/inventory-confirm-escape';
import { ConfirmLine, InventoryConfirmSummaryComponent } from './inventory-confirm-summary.component';
import { InventoryToastStackComponent } from './inventory-toast-stack.component';

/** F10 — create period lock (month/date picker) and unlock with checker (SoD). */
@Component({
  selector: 'app-inventory-period-drawer',
  standalone: true,
  imports: [
    CommonModule,
    DrawerComponent,
    DetailListComponent,
    DetailItemComponent,
    SharpButtonComponent,
    SharpTextareaComponent,
    DateFieldComponent,
    MonthFieldComponent,
    TranslatePipe,
    InventoryConfirmSummaryComponent,
    InventoryToastStackComponent,

    FormActionsComponent,
    FormGridComponent,
    FormSectionComponent,
    SharpInputComponent
  ],
  changeDetection: ChangeDetectionStrategy.OnPush,
  templateUrl: './inventory-period-drawer.component.html',
})
export class InventoryPeriodDrawerComponent {
  private api = inject(InventoryApiService);
  private i18n = inject(I18nService);
  private errors = inject(InventoryErrorMapper);
  private toast = inject(InventoryToastService);
  private state = inject(InventoryListStateService);
  private destroyRef = inject(DestroyRef);

  readonly mode = input<'create' | 'detail'>('detail');
  readonly period = input<PeriodDto | null>(null);
  readonly canManage = input(true);
  readonly busyExternal = input(false);

  readonly close = output<void>();
  readonly saved = output<void>();

  readonly busy = signal(false);
  readonly month = signal('');
  readonly closedUntil = signal('');
  readonly unlockReason = signal('');
  readonly checkerUserId = signal('');
  readonly errorText = signal('');
  readonly fieldErrors = signal<Record<string, string>>({});
  readonly toastPrefix = computed(() => 'inventory-period');

  readonly confirmMode = computed(() => this.state.get('confirm'));
  readonly unlockFormOpen = computed(() => this.state.getBool('unlock') || this.state.get('unlock') === '1');
  readonly periodMonthText = computed(() => formatMonth(this.period()?.period_month));
  readonly closedUntilText = computed(() => formatDate(this.period()?.closed_until));
  readonly closedAtText = computed(() => formatDate(this.period()?.closed_at));
  readonly unlockedAtText = computed(() => formatDate(this.period()?.unlocked_at));
  readonly makerText = computed(() => this.period()?.closed_by_name || this.i18n.t('inventory.period.maker_unknown'));
  readonly approverText = computed(() =>
    this.period()?.unlock_approver_name || this.i18n.t('inventory.period.unlock.approver_unknown'));
  readonly isUnlocked = computed(() => this.period()?.status === 'UNLOCKED');

  readonly closeConfirmLines = computed<ConfirmLine[]>(() => [
    { labelKey: 'inventory.period.field.period_month', value: formatMonth(this.month()) },
    { labelKey: 'inventory.period.field.closed_until', value: formatDateOnly(this.closedUntil()) },
  ]);
  readonly unlockConfirmLines = computed<ConfirmLine[]>(() => [
    { labelKey: 'inventory.period.field.period_month', value: this.periodMonthText() },
    { labelKey: 'inventory.period.unlock.reason', value: this.unlockReason().trim() },
  ]);

  constructor() {
    bindConfirmEscape(
      () => this.confirmMode() === 'close' || this.confirmMode() === 'unlock',
      () => this.cancelConfirm(),
      this.destroyRef,
    );
  }

  fieldError(field: string): string {
    return this.fieldErrors()[field] ?? '';
  }

  toggleUnlockForm(): void {
    if (this.isUnlocked()) {
      return;
    }
    this.errorText.set('');
    this.fieldErrors.set({});
    this.state.patch({ unlock: this.unlockFormOpen() ? null : '1', confirm: null }, true);
  }

  /** Step 1 of create: validate + open confirm (route state). */
  openCloseConfirm(): void {
    const errors: Record<string, string> = {};
    if (!this.month().trim()) {
      errors['period_month'] = this.i18n.t('inventory.field.required');
    }
    if (!this.closedUntil().trim()) {
      errors['closed_until'] = this.i18n.t('inventory.field.required');
    }
    this.fieldErrors.set(errors);
    if (Object.keys(errors).length) {
      focusFirstInventoryField(errors, [
        ['period_month', 'inventory-period-input-month'],
        ['closed_until', 'inventory-period-input-closed-until'],
      ]);
      return;
    }
    this.errorText.set('');
    this.state.patch({ confirm: 'close' });
  }

  submitClose(): void {
    if (this.busy()) {
      return;
    }
    this.busy.set(true);
    this.errorText.set('');
    this.api.closePeriod({
      period_month: toPeriodMonthDate(this.month()),
      closed_until: toEndOfDayInstant(this.closedUntil()),
    }).subscribe({
      next: () => {
        this.busy.set(false);
        this.toast.notify('success', 'inventory.toast.period_closed', {
          period_month: formatMonth(this.month()),
        });
        this.state.patch({ confirm: null });
        this.saved.emit();
        this.close.emit();
      },
      error: (err: ApiErrorResponse) => {
        this.busy.set(false);
        this.applyError(err);
      },
    });
  }

  openUnlockConfirm(): void {
    const errors: Record<string, string> = {};
    const reason = this.unlockReason().trim();
    const checker = this.checkerUserId().trim();
    if (!reason) {
      errors['reason'] = this.i18n.t('inventory.error.INV_PERIOD_UNLOCK_REASON_REQUIRED');
    }
    if (!checker) {
      errors['checker_user_id'] = this.i18n.t('inventory.field.required');
    } else if (!isUuid(checker)) {
      errors['checker_user_id'] = this.i18n.t('inventory.field.invalid_uuid');
    } else if (this.period()?.closed_by && checker.toLowerCase() === String(this.period()?.closed_by).toLowerCase()) {
      errors['checker_user_id'] = this.i18n.t('inventory.error.SOD_VIOLATION');
    }
    this.fieldErrors.set(errors);
    if (Object.keys(errors).length) {
      focusFirstInventoryField(errors, [
        ['reason', 'inventory-period-input-unlock-reason'],
        ['checker_user_id', 'inventory-period-input-checker-user-id'],
      ]);
      return;
    }
    this.errorText.set('');
    this.state.patch({ confirm: 'unlock' });
  }

  submitUnlock(): void {
    const period = this.period();
    if (!period || this.busy()) {
      return;
    }
    this.busy.set(true);
    this.errorText.set('');
    this.api.unlockPeriod(period.id, {
      reason: this.unlockReason().trim(),
      checker_user_id: this.checkerUserId().trim(),
    }).subscribe({
      next: () => {
        this.busy.set(false);
        this.toast.notify('success', 'inventory.toast.period_unlocked');
        // Clear form values (the checker id is never kept on screen after submit).
        this.unlockReason.set('');
        this.checkerUserId.set('');
        this.fieldErrors.set({});
        this.state.patch({ confirm: null, unlock: null });
        this.saved.emit();
      },
      error: (err: ApiErrorResponse) => {
        this.busy.set(false);
        this.applyError(err);
      },
    });
  }

  cancelConfirm(): void {
    const mode = this.confirmMode();
    this.state.patch({ confirm: null });
    focusInventoryElement(
      mode === 'close' ? 'inventory-period-btn-close' : 'inventory-period-btn-unlock',
    );
  }

  private applyError(err: ApiErrorResponse): void {
    const mapped = this.errors.map(err);
    const fields: Record<string, string> = {};
    for (const item of mapped.fields) {
      if (!item.field) {
        continue;
      }
      const target = item.field === 'checker_user_id' || item.field === 'reason' || item.field === 'period_month' || item.field === 'closed_until'
        ? item.field
        : item.field;
      fields[target] = item.message;
    }
    if (err?.code === 'INV_PERIOD_OVERLAP' && !fields['period_month']) {
      fields['period_month'] = mapped.message;
    }
    this.fieldErrors.set(fields);
    if (Object.keys(fields).length) {
      this.errorText.set('');
      focusFirstInventoryField(fields, [
        ['period_month', 'inventory-period-input-month'],
        ['closed_until', 'inventory-period-input-closed-until'],
        ['reason', 'inventory-period-input-unlock-reason'],
        ['checker_user_id', 'inventory-period-input-checker-user-id'],
      ]);
    } else {
      this.errorText.set(mapped.message);
    }
  }

  requestClose(): void {
    this.close.emit();
  }
}
