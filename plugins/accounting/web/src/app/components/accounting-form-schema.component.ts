import { CommonModule } from '@angular/common';
import { ChangeDetectionStrategy, Component, effect, inject, input, output, signal } from '@angular/core';
import { BadgeComponent, FormGridComponent, SharpInputComponent, TranslatePipe } from '@shared';
import { AccountingApiService } from '../core/accounting-api.service';

export interface AccFormPayload {
  formId: string | null;
  formVersion: number | null;
  customFields: Record<string, string>;
}

@Component({
  selector: 'app-accounting-form-schema',
  standalone: true,
  imports: [CommonModule, FormGridComponent, SharpInputComponent, BadgeComponent, TranslatePipe],
  changeDetection: ChangeDetectionStrategy.OnPush,
  templateUrl: './accounting-form-schema.component.html',
})
export class AccountingFormSchemaComponent {
  private api = inject(AccountingApiService);

  readonly entityType = input.required<string>();
  readonly schemaChange = output<AccFormPayload>();

  readonly loading = signal(false);
  readonly scope = signal('NONE');
  readonly formVersion = signal<number | null>(null);
  readonly formId = signal<string | null>(null);
  readonly extraFields = signal<{ ref: string; label: string }[]>([]);
  readonly values = signal<Record<string, string>>({});

  constructor() {
    effect(() => {
      const et = this.entityType();
      this.loading.set(true);
      this.api.get<any>(`/forms/${et}/schema`).subscribe({
        next: (res) => {
          this.loading.set(false);
          const d = res?.data;
          this.scope.set(d?.scope ?? 'NONE');
          this.formId.set(d?.form_id ?? null);
          this.formVersion.set(d?.form_version ?? null);
          this.extraFields.set([]);
          this.schemaChange.emit({ formId: this.formId(), formVersion: this.formVersion(), customFields: {} });
        },
        error: () => {
          this.loading.set(false);
          this.scope.set('NONE');
        },
      });
    });
  }

  setField(ref: string, val: string): void {
    const next = { ...this.values(), [ref]: val };
    this.values.set(next);
    this.schemaChange.emit({ formId: this.formId(), formVersion: this.formVersion(), customFields: next });
  }
}
