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
  SharpTextareaComponent,
  SharpToggleComponent,
  TranslatePipe,
} from '@shared';
import { CrmApiService } from '../core/crm-api.service';
import { CrmFormSchema } from '../core/crm.model';

export interface CrmFormFieldDef {
  key: string;
  label: string;
  labelKey: string;
  type: 'text' | 'textarea' | 'number' | 'select' | 'date' | 'toggle' | 'email';
  required: boolean;
  maxLength: number | null;
  placeholder: string;
  options: SelectOption[];
  section: string;
}

export interface CrmFormPayload {
  custom_fields_data: Record<string, unknown>;
  form_version: string;
}

function slug(value: string): string {
  return value.replace(/[^A-Za-z0-9_-]+/g, '-').replace(/^-+|-+$/g, '').toLowerCase() || 'field';
}

function asRecord(value: unknown): Record<string, unknown> {
  return value && typeof value === 'object' && !Array.isArray(value)
    ? (value as Record<string, unknown>)
    : {};
}

function normalizeType(raw: unknown): CrmFormFieldDef['type'] {
  const type = String(raw ?? 'text').toLowerCase();
  if (type === 'textarea' || type === 'multiline' || type === 'longtext' || type === 'long_text') {
    return 'textarea';
  }
  if (type === 'number' || type === 'integer' || type === 'decimal' || type === 'money') {
    return 'number';
  }
  if (type === 'select' || type === 'enum' || type === 'dropdown') {
    return 'select';
  }
  if (type === 'date' || type === 'datetime' || type === 'datetime-local') {
    return 'date';
  }
  if (type === 'boolean' || type === 'toggle' || type === 'checkbox') {
    return 'toggle';
  }
  if (type === 'email') {
    return 'email';
  }
  return 'text';
}

function normalizeOptions(raw: unknown): SelectOption[] {
  if (!Array.isArray(raw)) {
    return [];
  }
  return raw
    .map((item) => {
      if (typeof item === 'string' || typeof item === 'number') {
        return { value: String(item), label: String(item) };
      }
      const record = asRecord(item);
      const value = String(record['value'] ?? record['code'] ?? record['id'] ?? '');
      const label = typeof record['label'] === 'string'
        ? record['label']
        : typeof record['name'] === 'string'
          ? record['name']
          : value;
      const labelKey = typeof record['label_key'] === 'string' ? record['label_key'] : undefined;
      return { value, ...(labelKey ? { labelKey } : { label }) };
    })
    .filter((option) => option.value !== '');
}

function normalizeFields(schema: CrmFormSchema | null): CrmFormFieldDef[] {
  if (!schema) {
    return [];
  }
  const locked = new Set(schema.system_locked_fields ?? []);
  const root = asRecord(schema.schema_json);
  const rawFields: Array<{ raw: Record<string, unknown>; section: string }> = [];
  const pushList = (list: unknown, section: string): void => {
    if (!Array.isArray(list)) {
      return;
    }
    for (const item of list) {
      rawFields.push({ raw: asRecord(item), section });
    }
  };
  if (Array.isArray(root['items'])) {
    pushList(root['items'], '');
  } else if (Array.isArray(root['fields'])) {
    pushList(root['fields'], '');
  } else if (Array.isArray(root['sections'])) {
    for (const sectionRaw of root['sections']) {
      const section = asRecord(sectionRaw);
      const sectionName = String(section['key'] ?? section['title'] ?? section['name'] ?? '');
      if (Array.isArray(section['fields'])) {
        pushList(section['fields'], sectionName);
      } else if (section['properties'] && typeof section['properties'] === 'object') {
        const required = Array.isArray(section['required']) ? section['required'].map(String) : [];
        for (const [key, prop] of Object.entries(asRecord(section['properties']))) {
          rawFields.push({ raw: { key, ...asRecord(prop), required: required.includes(key) }, section: sectionName });
        }
      }
    }
  } else if (root['properties'] && typeof root['properties'] === 'object') {
    const required = Array.isArray(root['required']) ? root['required'].map(String) : [];
    for (const [key, prop] of Object.entries(asRecord(root['properties']))) {
      rawFields.push({ raw: { key, ...asRecord(prop), required: required.includes(key) }, section: '' });
    }
  }
  const result: CrmFormFieldDef[] = [];
  const seen = new Set<string>();
  for (const { raw, section } of rawFields) {
    const key = String(raw['key'] ?? raw['ref'] ?? raw['name'] ?? raw['field'] ?? '').trim();
    if (!key || seen.has(key) || locked.has(key)) {
      continue;
    }
    seen.add(key);
    const labelKey = typeof raw['label_key'] === 'string' ? raw['label_key'] : '';
    const label = typeof raw['label'] === 'string'
      ? raw['label']
      : typeof raw['title'] === 'string'
        ? raw['title']
        : '';
    const maxRaw = raw['max_length'] ?? raw['maxLength'] ?? raw['maxlength'];
    const maxLength = typeof maxRaw === 'number' && maxRaw > 0 ? maxRaw : null;
    result.push({
      key,
      labelKey,
      label,
      type: normalizeType(raw['type'] ?? raw['field_type'] ?? raw['widget']),
      required: raw['required'] === true,
      maxLength,
      placeholder: typeof raw['placeholder'] === 'string' ? raw['placeholder'] : '',
      options: normalizeOptions(raw['options'] ?? raw['enum'] ?? raw['choices']),
      section: typeof raw['section'] === 'string' && raw['section'] ? raw['section'] : section,
    });
  }
  return result;
}

/**
 * Dynamic CRM form schema renderer (AC-22, DES-API §5.14).
 * Resolves the 3-tier schema through `GET /api/v1/crm/forms/{entityType}/schema`,
 * renders custom fields with stable ids and emits `custom_fields_data` +
 * `form_version` for create/update payloads. Degrades silently when no schema
 * exists or the form module is unavailable.
 */
@Component({
  selector: 'app-crm-form-schema',
  standalone: true,
  imports: [
    CommonModule,
    FormGridComponent,
    SharpInputComponent,
    SharpSelectComponent,
    SharpTextareaComponent,
    SharpToggleComponent,
    TranslatePipe,
  ],
  changeDetection: ChangeDetectionStrategy.OnPush,
  templateUrl: './crm-form-schema.component.html',
  host: { class: 'block min-w-0' },
})
export class CrmFormSchemaComponent implements OnInit {
  private api = inject(CrmApiService);

  entityType = input.required<string>();
  /** Stable id prefix, e.g. `crm-lead-drawer`. */
  prefix = input.required<string>();
  branchId = input<string>('');
  initialData = input<Record<string, unknown> | null>(null);
  formVersion = input<string>('');
  disabled = input<boolean>(false);

  formChange = output<CrmFormPayload>();

  readonly loading = signal(false);
  readonly schemaVersion = signal('');
  readonly fields = signal<CrmFormFieldDef[]>([]);
  readonly values = signal<Record<string, unknown>>({});
  readonly sections = computed(() => {
    const groups: Array<{ key: string; fields: CrmFormFieldDef[] }> = [];
    for (const field of this.fields()) {
      const key = field.section || 'general';
      let group = groups.find((item) => item.key === key);
      if (!group) {
        group = { key, fields: [] };
        groups.push(group);
      }
      group.fields.push(field);
    }
    return groups;
  });

  private loadedFor = '';
  private appliedInitial: Record<string, unknown> | null = null;

  constructor() {
    effect(() => {
      const data = this.initialData();
      if (data && data !== this.appliedInitial) {
        this.appliedInitial = data;
        this.values.update((current) => ({ ...data, ...current }));
        this.emitChange();
      }
    });
  }

  ngOnInit(): void {
    const initial = this.initialData();
    if (initial) {
      this.appliedInitial = initial;
      this.values.set({ ...initial });
    }
    this.loadSchema();
  }

  private loadSchema(): void {
    const entityType = this.entityType().trim();
    if (!entityType) {
      return;
    }
    const key = `${entityType}|${this.branchId()}`;
    if (key === this.loadedFor) {
      return;
    }
    this.loadedFor = key;
    this.loading.set(true);
    this.api.formSchema(entityType, this.branchId() || undefined).subscribe({
      next: (response) => {
        this.loading.set(false);
        const schema = response?.data ?? null;
        this.fields.set(normalizeFields(schema));
        const version = schema?.form_version;
        this.schemaVersion.set(version === null || version === undefined ? '' : String(version));
        if (this.schemaVersion() === '' && this.formVersion()) {
          this.schemaVersion.set(this.formVersion());
        }
        this.emitChange();
      },
      error: () => {
        this.loading.set(false);
        this.fields.set([]);
      },
    });
  }

  fieldInputId(field: CrmFormFieldDef): string {
    return `${this.prefix()}-form-field-${slug(field.key)}`;
  }

  fieldLabelId(field: CrmFormFieldDef): string {
    return `${this.fieldInputId(field)}-label`;
  }

  fieldErrorId(field: CrmFormFieldDef): string {
    return `${this.fieldInputId(field)}-error`;
  }

  fieldLabel(field: CrmFormFieldDef): string {
    return field.label;
  }

  isTextValue(field: CrmFormFieldDef): string {
    const raw = this.values()[field.key];
    if (raw === null || raw === undefined) {
      return '';
    }
    return typeof raw === 'object' ? JSON.stringify(raw) : String(raw);
  }

  isBoolValue(field: CrmFormFieldDef): boolean {
    const raw = this.values()[field.key];
    return raw === true || raw === 'true' || raw === '1' || raw === 1;
  }

  setValue(key: string, value: unknown): void {
    this.values.update((current) => ({ ...current, [key]: value }));
    this.emitChange();
  }

  private emitChange(): void {
    this.formChange.emit(this.payload());
  }

  /** Current payload for parent save handlers (`custom_fields_data` + `form_version`). */
  payload(): CrmFormPayload {
    const fields = this.fields();
    if (!fields.length) {
      const existing = this.values();
      return {
        custom_fields_data: Object.keys(existing).length ? { ...existing } : {},
        form_version: this.schemaVersion() || this.formVersion() || '',
      };
    }
    const data: Record<string, unknown> = {};
    for (const field of fields) {
      const raw = this.values()[field.key];
      if (raw === undefined) {
        data[field.key] = null;
      } else if (typeof raw === 'string') {
        const trimmed = raw.trim();
        data[field.key] = trimmed === '' ? null : trimmed;
      } else {
        data[field.key] = raw;
      }
    }
    return {
      custom_fields_data: data,
      form_version: this.schemaVersion() || this.formVersion() || '',
    };
  }
}
