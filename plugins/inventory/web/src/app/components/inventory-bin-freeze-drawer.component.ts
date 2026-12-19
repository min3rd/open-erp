import { ChangeDetectionStrategy, Component, inject, input, output, signal } from '@angular/core';
import { CommonModule } from '@angular/common';
import {
  ApiErrorResponse,
  DrawerComponent,
  I18nService,
  SharpButtonComponent,
  SharpTextareaComponent,
  TranslatePipe,
} from '@shared';
import { InventoryApiService } from '../core/inventory-api.service';
import { InventoryErrorMapper } from '../core/inventory-error.mapper';
import { InventoryToastService } from '../core/inventory-toast.service';
import { focusInventoryElement } from '../core/inventory-confirm-escape';
import { InventoryFieldErrorComponent } from './inventory-field-error.component';
import { InventoryToastStackComponent } from './inventory-toast-stack.component';

/** Freeze/unfreeze a bin with a mandatory reason (audit written by backend). */
@Component({
  selector: 'app-inventory-bin-freeze-drawer',
  standalone: true,
  imports: [
    CommonModule,
    DrawerComponent,
    SharpButtonComponent,
    SharpTextareaComponent,
    TranslatePipe,
    InventoryFieldErrorComponent,
    InventoryToastStackComponent,
  ],
  changeDetection: ChangeDetectionStrategy.OnPush,
  templateUrl: './inventory-bin-freeze-drawer.component.html',
})
export class InventoryBinFreezeDrawerComponent {
  private api = inject(InventoryApiService);
  private i18n = inject(I18nService);
  private errors = inject(InventoryErrorMapper);
  private toast = inject(InventoryToastService);

  readonly binId = input('');
  readonly binCode = input('');
  readonly freeze = input(true);

  readonly close = output<void>();
  readonly saved = output<void>();

  readonly reason = signal('');
  readonly busy = signal(false);
  readonly errorText = signal('');
  readonly fieldErrors = signal<Record<string, string>>({});

  fieldError(field: string): string {
    return this.fieldErrors()[field] ?? '';
  }

  submit(): void {
    if (!this.binId() || this.busy()) {
      return;
    }
    const reason = this.reason().trim();
    if (!reason) {
      this.fieldErrors.set({ reason: this.i18n.t('inventory.field.required') });
      focusInventoryElement('inventory-bin-freeze-input-reason');
      return;
    }
    this.fieldErrors.set({});
    this.busy.set(true);
    this.errorText.set('');
    this.api.freezeBin(this.binId(), { frozen: this.freeze(), reason }).subscribe({
      next: () => {
        this.busy.set(false);
        this.toast.notify('success', this.freeze() ? 'inventory.toast.bin_frozen' : 'inventory.toast.bin_unfrozen', {
          bin_code: this.binCode(),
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
          focusInventoryElement('inventory-bin-freeze-input-reason');
        }
        this.errorText.set(mapped.message);
        this.toast.error(err);
      },
    });
  }
}
