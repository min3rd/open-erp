import { ChangeDetectionStrategy, Component, computed, inject, input, output } from '@angular/core';
import { CommonModule } from '@angular/common';
import { Observable } from 'rxjs';
import {
  BadgeComponent,
  EntityPickerComponent,
  EntityPickerOption,
  FormGridComponent,
  FormSectionComponent,
  I18nService,
  SelectOption,
  SharpInputComponent,
  SharpSelectComponent,
  SharpTextareaComponent,
  TranslatePipe,
} from '@shared';
import { ReferrerType } from '@shared/enums/crm.enum';
import { CrmOptionItem } from '../core/crm.model';

/**
 * Referral block shared by Lead and Customer drawers (DES-UI-S14-001 §4.4).
 * Stores referrer information only — there is no commission area, formula,
 * voucher or ledger. Conditional fields follow `referrer_type`:
 * NONE (hidden), EMPLOYEE (employee picker), CUSTOMER (customer picker),
 * OTHER (name required + phone + note).
 */
@Component({
  selector: 'app-crm-referrer-fields',
  standalone: true,
  imports: [
    CommonModule,
    FormSectionComponent,
    FormGridComponent,
    SharpSelectComponent,
    SharpInputComponent,
    SharpTextareaComponent,
    EntityPickerComponent,
    BadgeComponent,
    TranslatePipe,
  ],
  changeDetection: ChangeDetectionStrategy.OnPush,
  templateUrl: './crm-referrer-fields.component.html',
  host: { class: 'block min-w-0' },
})
export class CrmReferrerFieldsComponent {
  private i18n = inject(I18nService);

  /** Stable prefix, e.g. `crm-lead-drawer` or `crm-customer-drawer`. */
  prefix = input.required<string>();
  referrerType = input<string>('NONE');
  employeeId = input<string>('');
  account = input<EntityPickerOption | null>(null);
  name = input<string>('');
  phone = input<string>('');
  note = input<string>('');

  /** Active employees available for selection (from CRM context). */
  employees = input<CrmOptionItem[]>([]);
  /** Snapshot display for the current employee referrer (may be inactive). */
  employeeDisplay = input<string>('');
  employeeInactive = input<boolean>(false);
  accountInactive = input<boolean>(false);
  accountLoader = input<((query: string) => Observable<EntityPickerOption[]>) | null>(null);

  errors = input<Record<string, string>>({});
  disabled = input<boolean>(false);

  referrerTypeChange = output<string>();
  employeeIdChange = output<string>();
  accountChange = output<EntityPickerOption | null>();
  nameChange = output<string>();
  phoneChange = output<string>();
  noteChange = output<string>();

  readonly isNone = computed(() => this.referrerType() === ReferrerType.NONE);
  readonly isEmployee = computed(() => this.referrerType() === ReferrerType.EMPLOYEE);
  readonly isCustomer = computed(() => this.referrerType() === ReferrerType.CUSTOMER);
  readonly isOther = computed(() => this.referrerType() === ReferrerType.OTHER);

  readonly typeOptions = computed<SelectOption[]>(() => [
    { value: ReferrerType.NONE, labelKey: 'enum.crm.referrer_type.none' },
    { value: ReferrerType.EMPLOYEE, labelKey: 'enum.crm.referrer_type.employee' },
    { value: ReferrerType.CUSTOMER, labelKey: 'enum.crm.referrer_type.customer' },
    { value: ReferrerType.OTHER, labelKey: 'enum.crm.referrer_type.other' },
  ]);

  readonly employeeOptions = computed<SelectOption[]>(() => {
    const currentId = this.employeeId();
    const options: SelectOption[] = [
      { value: '', labelKey: 'crm.referrer.field.employee_placeholder' },
    ];
    const seen = new Set<string>();
    for (const employee of this.employees()) {
      if (!employee.id || seen.has(employee.id)) {
        continue;
      }
      seen.add(employee.id);
      const label = employee.code && employee.name
        ? `${employee.name} - ${employee.code}`
        : employee.name || employee.code;
      options.push({ value: employee.id, label: label || employee.id });
    }
    if (currentId && !seen.has(currentId)) {
      const display = this.employeeDisplay().trim()
        || this.i18n.t('crm.referrer.inactive');
      options.splice(1, 0, {
        value: currentId,
        label: `${display} - ${this.i18n.t('crm.referrer.inactive')}`,
      });
    }
    return options;
  });

  readonly employeeHint = computed(() =>
    this.isEmployee() && this.employees().length === 0
      ? this.i18n.t('crm.referrer.employee_empty')
      : '',
  );

  readonly summaryText = computed(() => {
    if (this.isNone()) {
      return '';
    }
    if (this.isEmployee()) {
      return (this.employeeDisplay() || '').trim();
    }
    if (this.isCustomer()) {
      const selected = this.account();
      if (selected) {
        return selected.code && selected.name ? `${selected.name} - ${selected.code}` : selected.name || selected.code;
      }
      return '';
    }
    return this.name().trim();
  });

  readonly showSummary = computed(() => !this.isNone() && this.summaryText().length > 0);

  readonly summaryInactive = computed(
    () => (this.isEmployee() && this.employeeInactive())
      || (this.isCustomer() && (this.accountInactive() || this.account()?.inactive === true)),
  );

  fieldId(suffix: string): string {
    return `${this.prefix()}-field-${suffix}`;
  }

  panelId(suffix: string): string {
    return `${this.prefix()}-${suffix}-panel`;
  }

  summaryId(): string {
    return `${this.prefix()}-referrer-summary`;
  }

  error(field: string): string {
    return this.errors()[field] ?? '';
  }

  onTypeChange(value: string): void {
    this.referrerTypeChange.emit(value);
  }

  onEmployeeChange(value: string): void {
    this.employeeIdChange.emit(value);
  }

  onAccountChange(value: EntityPickerOption | null): void {
    this.accountChange.emit(value);
  }

  onNameChange(value: string): void {
    this.nameChange.emit(value);
  }

  onPhoneChange(value: string): void {
    this.phoneChange.emit(value);
  }

  onNoteChange(value: string): void {
    this.noteChange.emit(value);
  }
}
