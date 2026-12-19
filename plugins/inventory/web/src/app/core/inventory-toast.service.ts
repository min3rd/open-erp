import { Injectable, inject, signal } from '@angular/core';
import { ApiErrorResponse, I18nService } from '@shared';
import { InventoryErrorMapper, translateWithFallback } from './inventory-error.mapper';

export type InventoryToastType = 'success' | 'warning' | 'error';

/**
 * One plugin-owned toast slot per type (stable IDs stay unique). TTL:
 * success 3500ms / warning 5000ms / error 6000ms; manual close always works.
 */
@Injectable({ providedIn: 'root' })
export class InventoryToastService {
  private i18n = inject(I18nService);
  private errors = inject(InventoryErrorMapper);

  readonly successText = signal('');
  readonly warningText = signal('');
  readonly errorText = signal('');

  private readonly ttl: Record<InventoryToastType, number> = {
    success: 3500,
    warning: 5000,
    error: 6000,
  };
  private timers: Partial<Record<InventoryToastType, ReturnType<typeof setTimeout>>> = {};

  notify(type: InventoryToastType, key: string, params?: Record<string, unknown>, fallbackKey?: string): void {
    const text = translateWithFallback(
      this.i18n,
      key,
      params,
      fallbackKey ?? (type === 'error' ? 'inventory.error.INTERNAL_SERVER_ERROR' : 'inventory.action.save_success'),
    );
    this.setText(type, text);
  }

  notifyText(type: InventoryToastType, text: string): void {
    this.setText(type, text);
  }

  error(err: ApiErrorResponse | null | undefined): void {
    this.setText('error', this.errors.text(err));
  }

  clear(type: InventoryToastType): void {
    const timer = this.timers[type];
    if (timer) {
      clearTimeout(timer);
      delete this.timers[type];
    }
    this.setTextRaw(type, '');
  }

  dismiss(type: InventoryToastType): void {
    this.clear(type);
  }

  private setText(type: InventoryToastType, text: string): void {
    const timer = this.timers[type];
    if (timer) {
      clearTimeout(timer);
      delete this.timers[type];
    }
    this.setTextRaw(type, text);
    if (text) {
      this.timers[type] = setTimeout(() => this.clear(type), this.ttl[type]);
    }
  }

  private setTextRaw(type: InventoryToastType, text: string): void {
    if (type === 'success') {
      this.successText.set(text);
    } else if (type === 'warning') {
      this.warningText.set(text);
    } else {
      this.errorText.set(text);
    }
  }
}
