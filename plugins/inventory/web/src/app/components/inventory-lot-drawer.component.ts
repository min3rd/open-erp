import { ChangeDetectionStrategy, Component, computed, inject, input, output, signal } from '@angular/core';
import { CommonModule } from '@angular/common';
import {
  ApiErrorResponse,
  DetailItemComponent,
  DetailListComponent,
  DrawerComponent,
  I18nService,
  SharpButtonComponent,
  SharpTextareaComponent,
  TranslatePipe,

  FormActionsComponent
} from '@shared';
import { InventoryApiService, LotDto, SerialDto } from '../core/inventory-api.service';
import { InventoryErrorMapper } from '../core/inventory-error.mapper';
import { InventoryToastService } from '../core/inventory-toast.service';
import { formatDate, formatDateOnly, formatQty } from '../core/inventory-display.util';
import { focusInventoryElement } from '../core/inventory-confirm-escape';
import { InventoryToastStackComponent } from './inventory-toast-stack.component';

/** Lot/serial detail (read-only) and QC hold/unhold drawer (F3). */
@Component({
  selector: 'app-inventory-lot-drawer',
  standalone: true,
  imports: [
    CommonModule,
    DrawerComponent,
    DetailListComponent,
    DetailItemComponent,
    SharpButtonComponent,
    SharpTextareaComponent,
    TranslatePipe,
    InventoryToastStackComponent,

    FormActionsComponent
  ],
  changeDetection: ChangeDetectionStrategy.OnPush,
  templateUrl: './inventory-lot-drawer.component.html',
})
export class InventoryLotDrawerComponent {
  private api = inject(InventoryApiService);
  private i18n = inject(I18nService);
  private errors = inject(InventoryErrorMapper);
  private toast = inject(InventoryToastService);

  readonly mode = input<'detail' | 'hold'>('detail');
  readonly lot = input<LotDto | null>(null);
  readonly serial = input<SerialDto | null>(null);
  readonly hold = input(true);
  readonly canManage = input(false);
  readonly canViewCost = input(false);

  readonly close = output<void>();
  readonly saved = output<void>();
  readonly requestHold = output<boolean>();

  readonly reason = signal('');
  readonly busy = signal(false);
  readonly errorText = signal('');
  readonly fieldErrors = signal<Record<string, string>>({});

  readonly panelId = computed(() =>
    this.mode() === 'hold' ? 'inventory-lot-hold-drawer-panel' : 'inventory-lot-drawer-panel');
  readonly skuText = computed(() => {
    const lot = this.lot();
    const serial = this.serial();
    const code = lot?.sku_code ?? serial?.sku_code ?? '';
    const name = lot?.sku_name ?? serial?.sku_name ?? '';
    if (!code && !name) {
      return this.i18n.t('inventory.sku.unavailable');
    }
    return [code, name].filter(Boolean).join(' - ');
  });
  readonly expiryText = computed(() =>
    this.lot()?.expiry_date ? formatDateOnly(this.lot()?.expiry_date) : this.i18n.t('inventory.lot.no_expiry'));
  readonly qcText = computed(() => {
    const status = this.lot()?.qc_status;
    return status ? this.i18n.t(`enum.inventory.lot_qc_status.${status}`) : '';
  });
  readonly serialStatusText = computed(() => {
    const status = this.serial()?.status;
    return status ? this.i18n.t(`enum.inventory.serial_status.${status}`) : '';
  });
  readonly warehouseText = computed(() => {
    const serial = this.serial();
    const code = serial?.current_warehouse_code ?? '';
    const name = serial?.current_warehouse_name ?? '';
    if (code || name) {
      return [code, name && name !== code ? name : ''].filter(Boolean).join(' - ');
    }
    return this.i18n.t('inventory.warehouse.unavailable');
  });

  qtyText(value: unknown): string {
    return formatQty(value);
  }

  dateText(value: unknown): string {
    return formatDate(value);
  }

  fieldError(field: string): string {
    return this.fieldErrors()[field] ?? '';
  }

  submitHold(): void {
    const lot = this.lot();
    if (!lot || this.busy()) {
      return;
    }
    const reason = this.reason().trim();
    if (!reason) {
      this.fieldErrors.set({ reason: this.i18n.t('inventory.field.required') });
      focusInventoryElement('inventory-lot-hold-input-reason');
      return;
    }
    this.fieldErrors.set({});
    this.busy.set(true);
    this.errorText.set('');
    this.api.qcHoldLot(lot.id, { hold: this.hold(), reason }).subscribe({
      next: () => {
        this.busy.set(false);
        this.reason.set('');
        this.toast.notify('success', this.hold() ? 'inventory.toast.lot_held' : 'inventory.toast.lot_unheld', {
          lot_no: lot.lot_no,
        });
        this.saved.emit();
        this.close.emit();
      },
      error: (err: ApiErrorResponse) => {
        this.busy.set(false);
        const mapped = this.errors.map(err);
        const fields: Record<string, string> = {};
        for (const item of mapped.fields) {
          if (item.field) {
            fields[item.field] = item.message;
          }
        }
        this.fieldErrors.set(fields);
        if (fields['reason']) {
          this.errorText.set('');
          focusInventoryElement('inventory-lot-hold-input-reason');
        } else {
          this.errorText.set(mapped.message);
        }
      },
    });
  }
}
