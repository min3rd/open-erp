import { ChangeDetectionStrategy, Component, computed, inject, input } from '@angular/core';
import { CommonModule } from '@angular/common';
import { I18nService, TranslatePipe } from '@shared';
import { formatAuditValue } from '../core/inventory-audit-format.util';

interface JsonRow {
  key: string;
  label: string;
  value: string;
}

/** Formats JSON payloads for the audit detail: translated keys, never raw UUID/ISO. */
@Component({
  selector: 'app-inventory-audit-json',
  standalone: true,
  imports: [CommonModule, TranslatePipe],
  changeDetection: ChangeDetectionStrategy.OnPush,
  templateUrl: './inventory-audit-json.component.html',
})
export class InventoryAuditJsonComponent {
  private i18n = inject(I18nService);

  readonly hostId = input.required<string>();
  readonly data = input<unknown>(null);
  readonly titleKey = input('inventory.audit.diff.before');

  readonly rows = computed<JsonRow[]>(() => {
    const data = this.data();
    if (data === null || data === undefined) {
      return [];
    }
    if (typeof data !== 'object' || Array.isArray(data)) {
      return [{ key: 'value', label: this.i18n.t('inventory.audit.key.value'), value: this.format(data) }];
    }
    return Object.entries(data as Record<string, unknown>).map(([key, value]) => ({
      key,
      label: this.labelFor(key),
      value: this.format(value),
    }));
  });

  private labelFor(key: string): string {
    const i18nKey = `inventory.audit.key.${key}`;
    const translated = this.i18n.t(i18nKey);
    return translated && translated !== i18nKey ? translated : key;
  }

  private format(value: unknown): string {
    return formatAuditValue(value, this.i18n);
  }
}
