import { CommonModule } from '@angular/common';
import { Component, EventEmitter, Input, OnChanges, OnInit, Output, computed, inject, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { firstValueFrom } from 'rxjs';
import {
  BadgeComponent,
  ColorVariant,
  DrawerComponent,
  FormActionsComponent,
  FormGridComponent,
  I18nService,
  IconComponent,
  InputGroupComponent,
  SelectOption,
  SharpButtonComponent,
  SharpInputComponent,
  SharpSelectComponent,
  SharpToggleComponent,
  TranslatePipe
} from '@shared';
import {
  DataSourceCatalogItem,
  DataSourcePreview,
  MergeCardinality,
  MergeDataSourceDescriptor,
  MergeFieldDescriptor,
  MergeJoinType,
  MergeMissingPolicy,
} from '../models/doctpl.model';
import { DoctplErrorPipe, DoctplLabelPipe } from '../pipes/doctpl-label.pipe';
import { DoctplService } from '../services/doctpl.service';
import { DoctplUiService } from '../services/doctpl-ui.service';
import { safeIdPart } from '../services/doctpl-display.util';

interface SourceForm {
  source_key: string;
  source_kind: string;
  plugin_key: string;
  entity_type: string;
  named_query_id: string;
  query_version: number;
  schema_hash: string;
  cardinality: MergeCardinality;
  join_type: MergeJoinType;
  join_from: string;
  join_to: string;
  max_rows: number;
  timeout_ms: number;
  required: boolean;
  on_missing: MergeMissingPolicy;
  field_aliases: Record<string, string>;
  field_schema: MergeFieldDescriptor[];
}

@Component({
  selector: 'app-doctpl-source-editor',
  standalone: true,
  imports: [
    CommonModule,
    FormsModule,
    TranslatePipe,
    DoctplLabelPipe,
    DoctplErrorPipe,
    BadgeComponent,
    DrawerComponent,
    IconComponent,
    SharpButtonComponent,
    SharpSelectComponent,
    SharpInputComponent,
    SharpToggleComponent,
    FormActionsComponent,
    FormGridComponent,
    InputGroupComponent,
  ],
  templateUrl: './source-editor.component.html',
})
export class SourceEditorComponent implements OnInit, OnChanges {
  private api = inject(DoctplService);
  readonly ui = inject(DoctplUiService);
  private i18n = inject(I18nService);

  @Input() open = false;
  @Input() templateId = '';
  @Input() versionId = '';
  @Input() source: MergeDataSourceDescriptor | null = null;
  @Input() step = 1;
  @Output() closed = new EventEmitter<void>();
  @Output() stepChange = new EventEmitter<number>();
  @Output() saved = new EventEmitter<MergeDataSourceDescriptor>();

  readonly catalog = signal<DataSourceCatalogItem[]>([]);
  readonly catalogLoading = signal(false);
  readonly search = signal('');
  readonly selectedCatalog = signal<DataSourceCatalogItem | null>(null);
  readonly form = signal<SourceForm | null>(null);
  readonly saving = signal(false);
  readonly errors = signal<string[]>([]);
  readonly preview = signal<DataSourcePreview | null>(null);
  readonly previewLoading = signal(false);

  readonly steps = [1, 2, 3, 4, 5];
  /** Exposed so dotted `field_id` values become selector-safe DOM ids. */
  readonly safeIdPart = safeIdPart;

  readonly formatterOptions: SelectOption[] = [
    { value: '', labelKey: 'doctpl.formatter.none' },
    { value: 'num2words_vi', labelKey: 'doctpl.formatter.num2words_vi' },
    { value: 'formatCurrency', labelKey: 'doctpl.formatter.currency' },
    { value: 'formatDate', labelKey: 'doctpl.formatter.date' },
    { value: 'formatDateTime', labelKey: 'doctpl.formatter.datetime' },
    { value: 'formatBytes', labelKey: 'doctpl.formatter.bytes' },
    { value: 'vietQr', labelKey: 'doctpl.formatter.vietqr' },
  ];

  readonly joinOptions: SelectOption[] = [
    { value: 'LEFT', labelKey: 'enum.doctpl_join.LEFT' },
    { value: 'INNER', labelKey: 'enum.doctpl_join.INNER' },
  ];

  readonly missingOptions: SelectOption[] = [
    { value: 'EMPTY', labelKey: 'enum.doctpl_missing.EMPTY' },
    { value: 'FAIL', labelKey: 'enum.doctpl_missing.FAIL' },
  ];

  readonly filteredCatalog = computed(() => {
    const term = this.search().trim().toLowerCase();
    return this.catalog().filter((item) =>
      !term
      || item.display_name.toLowerCase().includes(term)
      || item.named_query_id.toLowerCase().includes(term)
      || item.entity_type.toLowerCase().includes(term)
      || item.plugin_key.toLowerCase().includes(term));
  });

  ngOnInit(): void {
    this.loadCatalog();
    if (this.source) {
      this.prefillFromSource(this.source);
    }
  }

  ngOnChanges(): void {
    if (this.source) {
      this.prefillFromSource(this.source);
      return;
    }
    if (this.open) {
      this.selectedCatalog.set(null);
      this.form.set(null);
      this.preview.set(null);
      this.errors.set([]);
      if (!this.catalog().length) {
        this.loadCatalog();
      }
    }
  }

  loadCatalog(): void {
    void this.loadAllCatalog();
  }

  /** Pages through the catalog until every source is loaded (no fixed size). */
  private async loadAllCatalog(): Promise<void> {
    this.catalogLoading.set(true);
    const pageSize = 100;
    const collected: DataSourceCatalogItem[] = [];
    let page = 0;
    try {
      while (true) {
        const response = await firstValueFrom(this.api.dataSourceCatalog({ page, size: pageSize }));
        const items = response.data?.items ?? [];
        collected.push(...items);
        const totalPages = response.data?.total_pages ?? 0;
        if (!items.length || items.length < pageSize || (totalPages > 0 && page + 1 >= totalPages)) {
          break;
        }
        page += 1;
      }
      this.catalog.set(collected);
      this.catalogLoading.set(false);
    } catch {
      this.catalogLoading.set(false);
      this.catalog.set([]);
      this.ui.error('doctpl.error.load');
    }
  }

  private prefillFromSource(source: MergeDataSourceDescriptor): void {
    this.selectedCatalog.set({
      plugin_key: source.plugin_key, entity_type: source.entity_type, display_name: source.source_key,
      named_query_id: source.named_query_id, query_version: source.query_version,
      schema_hash: source.schema_hash, cardinality_hint: source.cardinality, source_kind: source.source_kind,
      required_permissions: [], available: true, fields: source.field_schema,
    });
    this.form.set({
      source_key: source.source_key,
      source_kind: source.source_kind,
      plugin_key: source.plugin_key,
      entity_type: source.entity_type,
      named_query_id: source.named_query_id,
      query_version: source.query_version,
      schema_hash: source.schema_hash,
      cardinality: source.cardinality,
      join_type: (source.join_type ?? 'LEFT') as MergeJoinType,
      join_from: source.join_path?.[0]?.from ?? `${source.source_key}.source_ref`,
      join_to: source.join_path?.[0]?.to ?? 'doc.record_id',
      max_rows: source.max_rows,
      timeout_ms: source.timeout_ms,
      required: source.required,
      on_missing: source.on_missing,
      field_aliases: { ...source.field_aliases },
      field_schema: source.field_schema.map((field) => ({ ...field })),
    });
  }

  selectCatalog(item: DataSourceCatalogItem): void {
    if (!item.available) {
      this.ui.error(item.unavailable_reason || 'DOCTPL_DATA_SOURCE_QUERY_NOT_ALLOWED');
      return;
    }
    this.selectedCatalog.set(item);
    const baseKey = item.entity_type.replace(/([a-z])([A-Z])/g, '$1_$2').toLowerCase();
    const key = baseKey.replace(/[^a-z0-9_]/g, '_').slice(0, 60) || 'source';
    this.form.set({
      source_key: key,
      source_kind: item.source_kind,
      plugin_key: item.plugin_key,
      entity_type: item.entity_type,
      named_query_id: item.named_query_id,
      query_version: item.query_version,
      schema_hash: item.schema_hash,
      cardinality: item.cardinality_hint,
      join_type: 'LEFT',
      join_from: `${key}.source_ref`,
      join_to: 'doc.record_id',
      max_rows: 1000,
      timeout_ms: 5000,
      required: item.source_kind !== 'WORKFLOW',
      on_missing: 'EMPTY',
      field_aliases: {},
      field_schema: item.fields.map((field) => ({ ...field })),
    });
  }

  patch(patch: Partial<SourceForm>): void {
    this.form.update((form) => form ? { ...form, ...patch } : form);
  }

  patchField(index: number, patch: Partial<MergeFieldDescriptor>): void {
    const form = this.form();
    if (!form) return;
    const fields = form.field_schema.map((field, current) => current === index ? { ...field, ...patch } : field);
    this.patch({ field_schema: fields });
  }

  setFormatter(index: number, formatter: string): void {
    this.patchField(index, { formatter: formatter || null });
  }

  setAlias(index: number, alias: string): void {
    const form = this.form();
    if (!form) return;
    const field = form.field_schema[index];
    if (!field) return;
    const fieldAliases = { ...form.field_aliases };
    if (alias && alias !== field.field_path) {
      fieldAliases[alias] = field.field_path;
    } else {
      delete fieldAliases[field.alias];
    }
    this.patchField(index, { alias: alias || field.field_path });
    this.patch({ field_aliases: fieldAliases });
  }

  next(): void {
    if (this.step < 5) {
      this.stepChange.emit(this.step + 1);
    }
  }

  prev(): void {
    if (this.step > 1) {
      this.stepChange.emit(this.step - 1);
    }
  }

  save(): void {
    const form = this.form();
    if (!form) return;
    if (!form.source_key.trim() || !form.named_query_id.trim()) {
      this.errors.set(['doctpl.error.required']);
      return;
    }
    this.saving.set(true);
    this.errors.set([]);
    const payload: Record<string, unknown> = {
      source_key: form.source_key.trim(),
      source_kind: form.source_kind,
      plugin_key: form.plugin_key,
      entity_type: form.entity_type,
      named_query_id: form.named_query_id,
      query_version: form.query_version,
      schema_hash: form.schema_hash,
      cardinality: form.cardinality,
      join_type: form.cardinality === 'MANY' ? form.join_type : null,
      join_path: form.cardinality === 'MANY'
        ? [{ from: form.join_from || `${form.source_key}.source_ref`, to: form.join_to || 'doc.record_id' }]
        : [],
      field_aliases: form.field_aliases,
      field_schema: form.field_schema,
      default_sort: form.cardinality === 'MANY' && form.field_schema.length
        ? [{ field: form.field_schema[0].field_path, direction: 'ASC' }] : [],
      max_rows: form.max_rows,
      timeout_ms: form.timeout_ms,
      required: form.required,
      on_missing: form.on_missing,
      provenance_policy: { include_record_ids: true, include_row_counts: true, fingerprint_fields: [] },
      row_version: this.source?.row_version ?? 0,
    };
    const request = this.source
      ? this.api.updateDataSource(this.templateId, this.versionId, this.source.source_key, payload)
      : this.api.createDataSource(this.templateId, this.versionId, payload);
    request.subscribe({
      next: (response) => {
        this.saving.set(false);
        const descriptor = response.data;
        if (descriptor) {
          this.saved.emit(descriptor);
          this.validateAndPreview(descriptor.source_key);
        }
      },
      error: (error) => {
        this.saving.set(false);
        this.errors.set([error?.code ?? 'doctpl.error.save']);
        this.ui.error(error?.code ?? 'doctpl.error.save');
      },
    });
  }

  validateAndPreview(sourceKey: string): void {
    this.previewLoading.set(true);
    this.api.validateDataSources(this.templateId, this.versionId).subscribe({
      next: (response) => {
        const invalid = (response.data?.diagnostics ?? []).filter((item) => item.severity === 'FAIL');
        this.errors.set(invalid.map((item) => item.code));
        this.api.previewDataSource(this.templateId, this.versionId, { source_key: sourceKey }).subscribe({
          next: (preview) => {
            this.previewLoading.set(false);
            this.preview.set(preview.data ?? null);
            if (!invalid.length) {
              this.ui.success('doctpl.toast.sourceValidated');
            }
          },
          error: () => {
            this.previewLoading.set(false);
            this.preview.set(null);
          },
        });
      },
      error: () => {
        this.previewLoading.set(false);
        this.errors.set(['doctpl.error.validate']);
      },
    });
  }

  finish(): void {
    if (!this.preview() && this.source) {
      this.validateAndPreview(this.source.source_key);
      return;
    }
    this.closed.emit();
  }

  statusVariant(status: string): ColorVariant {
    switch (status) {
      case 'VALIDATED':
        return ColorVariant.SUCCESS;
      case 'STALE':
        return ColorVariant.WARNING;
      case 'DRAFT':
        return ColorVariant.DEFAULT;
      default:
        return ColorVariant.DEFAULT;
    }
  }

  previewColumns(): string[] {
    const preview = this.preview();
    if (!preview?.sample_rows?.length) return [];
    return Object.keys(preview.sample_rows[0]).slice(0, 8);
  }

  previewValue(row: Record<string, unknown>, key: string): string {
    const value = row[key];
    if (value == null) return this.i18n.t('doctpl.common.none');
    if (typeof value === 'object') return JSON.stringify(value);
    return String(value);
  }

  schemaHashShort(): string {
    const hash = this.form()?.schema_hash ?? '';
    return hash ? `${hash.slice(0, 12)}…` : this.i18n.t('doctpl.common.none');
  }

  copySchemaHash(): void {
    const hash = this.form()?.schema_hash;
    if (hash) {
      void this.ui.copy(hash, 'doctpl.toast.copyTechnical');
    }
  }

  sourceKindLabel(kind: string): string {
    return `enum.doctpl_source_kind.${kind}`;
  }
}
