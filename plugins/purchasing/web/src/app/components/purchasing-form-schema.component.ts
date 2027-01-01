import {
  ChangeDetectionStrategy,
  Component,
  OnInit,
  computed,
  effect,
  inject,
  input,
  output,
  signal,
} from '@angular/core';
import { CommonModule } from '@angular/common';
import {
  FormGridComponent,
  SelectOption,
  SharpInputComponent,
  SharpSelectComponent,
  SharpToggleComponent,
  TranslatePipe,
} from '@shared';
import { PurchasingApiService } from '../core/purchasing-api.service';

export interface PurFormFieldDef {
  key: string;
  label: string;
  type: 'text' | 'number' | 'select' | 'date' | 'toggle' | 'email';
  required: boolean;
  placeholder: string;
  options: SelectOption[];
}

export interface PurFormPayload {
  custom_fields_data: Record<string, unknown>;
  form_version: number;
}

function asObj(v: unknown): Record<string, unknown> {
  return v && typeof v === 'object' && !Array.isArray(v) ? (v as Record<string, unknown>) : {};
}

function normalizeType(raw: unknown): PurFormFieldDef['type'] {
  const t = String(raw ?? 'text').toLowerCase();
  if (t === 'number' || t === 'integer' || t === 'decimal' || t === 'money') return 'number';
  if (t === 'select' || t === 'enum' || t === 'dropdown') return 'select';
  if (t === 'date' || t === 'datetime') return 'date';
  if (t === 'boolean' || t === 'toggle' || t === 'checkbox') return 'toggle';
  if (t === 'email') return 'email';
  return 'text';
}

function parseFields(schemaJson: unknown, lockedList: string[]): PurFormFieldDef[] {
  const locked = new Set(lockedList ?? []);
  const root = asObj(schemaJson);
  const rawList: Array<Record<string, unknown>> = [];
  if (Array.isArray(root['fields'])) {
    for (const f of root['fields']) rawList.push(asObj(f));
  } else if (Array.isArray(root['items'])) {
    for (const f of root['items']) rawList.push(asObj(f));
  } else if (root['properties'] && typeof root['properties'] === 'object') {
    const reqSet = new Set(Array.isArray(root['required']) ? root['required'].map(String) : []);
    for (const [k, v] of Object.entries(asObj(root['properties']))) {
      rawList.push({ key: k, ...asObj(v), required: reqSet.has(k) });
    }
  }
  const seen = new Set<string>();
  const out: PurFormFieldDef[] = [];
  for (const raw of rawList) {
    const key = String(raw['key'] ?? raw['name'] ?? '').trim();
    if (!key || seen.has(key) || locked.has(key)) continue;
    seen.add(key);
    const optionsRaw = Array.isArray(raw['options']) ? raw['options'] : [];
    const options: SelectOption[] = optionsRaw
      .map((o) => {
        if (typeof o === 'string' || typeof o === 'number') {
          return { value: String(o), label: String(o) };
        }
        const rec = asObj(o);
        const value = String(rec['value'] ?? rec['code'] ?? '');
        const label = String(rec['label'] ?? rec['name'] ?? value);
        return { value, label };
      })
      .filter((o) => o.value !== '');
    out.push({
      key,
      label: String(raw['label'] ?? raw['title'] ?? key),
      type: normalizeType(raw['type'] ?? raw['field_type']),
      required: raw['required'] === true,
      placeholder: String(raw['placeholder'] ?? ''),
      options,
    });
  }
  return out;
}

@Component({
  selector: 'app-purchasing-form-schema',
  standalone: true,
  imports: [
    CommonModule,
    FormGridComponent,
    SharpInputComponent,
    SharpSelectComponent,
    SharpToggleComponent,
    TranslatePipe,
  ],
  changeDetection: ChangeDetectionStrategy.OnPush,
  templateUrl: './purchasing-form-schema.component.html',
  host: { class: 'block min-w-0 w-full' },
})
export class PurchasingFormSchemaComponent implements OnInit {
  private api = inject(PurchasingApiService);

  readonly entityType = input.required<string>();
  readonly prefix = input.required<string>();
  readonly disabled = input<boolean>(false);
  readonly formChange = output<PurFormPayload>();

  readonly fields = signal<PurFormFieldDef[]>([]);
  readonly version = signal<number>(0);
  readonly values = signal<Record<string, unknown>>({});
  readonly hasFields = computed(() => this.fields().length > 0);

  private lastEntity = '';

  constructor() {
    effect(() => {
      const next = this.entityType();
      if (next && next !== this.lastEntity) {
        this.lastEntity = next;
        this.load(next);
      }
    });
  }

  ngOnInit(): void {
    const et = this.entityType();
    if (et && et !== this.lastEntity) {
      this.lastEntity = et;
      this.load(et);
    }
  }

  private load(entityType: string): void {
    this.api.get<any>(`/forms/${entityType}/schema`).subscribe({
      next: (res) => {
        const data = res?.data;
        const ver = Number(data?.form_version ?? 0);
        this.version.set(ver);
        this.fields.set(parseFields(data?.schema_json, data?.system_locked_fields ?? []));
        this.formChange.emit({ custom_fields_data: this.values(), form_version: ver });
      },
      error: () => {
        this.fields.set([]);
        this.version.set(0);
      },
    });
  }

  inputId(f: PurFormFieldDef): string {
    return `${this.prefix()}-form-field-${f.key.toLowerCase().replace(/[^a-z0-9_-]+/g, '-')}`;
  }

  textVal(f: PurFormFieldDef): string {
    const v = this.values()[f.key];
    return v == null ? '' : String(v);
  }

  boolVal(f: PurFormFieldDef): boolean {
    const v = this.values()[f.key];
    return v === true || v === 'true';
  }

  setVal(key: string, value: unknown): void {
    const next = { ...this.values(), [key]: value };
    this.values.set(next);
    this.formChange.emit({ custom_fields_data: next, form_version: this.version() });
  }
}
