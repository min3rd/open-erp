import { CommonModule } from '@angular/common';
import { Component, OnInit, computed, inject, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import {
  BadgeComponent,
  ColorVariant,
  ContextMenuComponent,
  ContextMenuItem,
  DrawerComponent,
  FilterFieldComponent,
  FilterToolbarComponent,
  FormActionsComponent,
  FormGridComponent,
  I18nService,
  IconComponent,
  PageHeaderComponent,
  PaginationComponent,
  SelectOption,
  SharpButtonComponent,
  SharpInputComponent,
  SharpSelectComponent,
  SharpTextareaComponent,
  SharpToggleComponent,
  TableColumn,
  TableComponent,
  TableColumnsComponent,
  TranslatePipe
} from '@shared';
import { BATCH_JOB_STATUSES, BATCH_JOB_TYPES, BatchJob, DOCUMENT_FORMATS } from '../models/doctpl.model';
import { DoctplErrorPipe, DoctplLabelPipe } from '../pipes/doctpl-label.pipe';
import { DoctplRouteService } from '../services/doctpl-route.service';
import { DoctplService } from '../services/doctpl.service';
import { DoctplUiService } from '../services/doctpl-ui.service';
import { isUuid, maskId } from '../services/doctpl-display.util';

interface CreateBatchForm {
  job_type: string;
  entity_type: string;
  template_code: string;
  output_format: string;
  duplex_padding: boolean;
  record_ids: string;
}

interface BatchErrorRow {
  /** Fallback ordinal when the payload has no readable record reference. */
  key: string;
  /** Readable record code when the API exposes one. */
  label: string;
  /** Raw record id, only ever shown masked and copied on demand. */
  recordId: string;
  code: string;
  detail: string;
}

const PREFS_KEY = 'openerp.doctpl.table.batch.prefs';

@Component({
  selector: 'app-doctpl-batch-jobs',
  standalone: true,
  imports: [
    CommonModule, FormsModule, TranslatePipe, DoctplLabelPipe, DoctplErrorPipe,
    BadgeComponent, DrawerComponent, IconComponent, PaginationComponent,
    SharpButtonComponent, SharpSelectComponent, SharpInputComponent, SharpTextareaComponent, SharpToggleComponent,
    TableComponent, TableColumnsComponent,
    ContextMenuComponent,
    FilterFieldComponent, FilterToolbarComponent, FormActionsComponent, FormGridComponent, PageHeaderComponent,
  ],
  templateUrl: './batch-jobs.component.html',
})
export class BatchJobsComponent implements OnInit {
  private api = inject(DoctplService);
  private nav = inject(DoctplRouteService);
  private ui = inject(DoctplUiService);
  private i18n = inject(I18nService);

  readonly columns: TableColumn[] = [
    { key: 'job_id', labelKey: 'doctpl.table.jobId', width: '12%', mono: true },
    { key: 'job_type', labelKey: 'doctpl.table.jobType', width: '11%' },
    { key: 'entity_type', labelKey: 'doctpl.table.entityType', width: '11%' },
    { key: 'template_code', labelKey: 'doctpl.table.template', width: '13%' },
    { key: 'total_count', labelKey: 'doctpl.table.total', width: '6%', sortable: true },
    { key: 'processed_count', labelKey: 'doctpl.table.processed', width: '7%' },
    { key: 'failed_count', labelKey: 'doctpl.table.failed', width: '6%' },
    { key: 'status', labelKey: 'doctpl.table.status', width: '10%' },
    { key: 'duplex_padding', labelKey: 'doctpl.table.duplex', width: '7%' },
    { key: 'created_at', labelKey: 'doctpl.table.createdAt', width: '12%', sortable: true },
    { key: 'actions', labelKey: 'COMMON_ACTIONS', align: 'right', width: '6%' },
  ];

  readonly rows = signal<BatchJob[]>([]);
  readonly total = signal(0);
  readonly loading = signal(false);
  readonly page = signal(0);
  readonly size = signal(100);
  readonly status = signal('');
  readonly jobType = signal('');
  readonly search = signal('');
  readonly sortField = signal('created_at');
  readonly sortDirection = signal<'asc' | 'desc'>('desc');
  readonly order = signal<string[]>([]);
  readonly hidden = signal<string[]>([]);
  readonly selected = signal<BatchJob | null>(null);
  readonly creating = signal(false);
  readonly error = signal('');

  readonly createForm = signal<CreateBatchForm>({
    job_type: 'MERGED_PDF', entity_type: 'employee', template_code: '',
    output_format: 'PDF', duplex_padding: false, record_ids: '',
  });

  readonly statusOptions: SelectOption[] = [
    { value: '', labelKey: 'COMMON_ALL' },
    ...BATCH_JOB_STATUSES.map((status) => ({ value: status, labelKey: `enum.doctpl_batch_status.${status}` })),
  ];
  readonly jobTypeOptions: SelectOption[] = [
    { value: '', labelKey: 'COMMON_ALL' },
    ...BATCH_JOB_TYPES.map((type) => ({ value: type, labelKey: `enum.doctpl_batch_type.${type}` })),
  ];
  readonly createJobTypeOptions: SelectOption[] = BATCH_JOB_TYPES.map((type) => ({ value: type, labelKey: `enum.doctpl_batch_type.${type}` }));
  readonly formatOptions: SelectOption[] = DOCUMENT_FORMATS.map((format) => ({ value: format, labelKey: `enum.doctpl_format.${format}` }));
  readonly pageSizeOptions = [20, 50, 100, 200];
  readonly pageSizeSelectOptions: SelectOption[] = this.pageSizeOptions.map((option) => ({ value: String(option), label: String(option) }));
  readonly totalPages = computed(() => this.size() > 0 ? Math.ceil(this.total() / this.size()) : 0);
  readonly columnOptions = this.columns.map((column) => ({ key: column.key, labelKey: column.labelKey }));
  readonly visibleColumns = computed(() => {
    const order = this.order().length ? this.order() : this.columns.map((column) => column.key);
    return order.map((key) => this.columns.find((column) => column.key === key))
      .filter((column): column is TableColumn => !!column && !this.hidden().includes(column.key));
  });
  readonly filteredRows = computed(() => {
    const term = this.search().trim().toLowerCase();
    if (!term) return this.rows();
    return this.rows().filter((row) =>
      row.job_id.toLowerCase().includes(term)
      || (row.template_code ?? '').toLowerCase().includes(term)
      || row.entity_type.toLowerCase().includes(term));
  });
  readonly createOpen = computed(() => this.nav.query().get('drawer') === 'create');
  readonly errorsOpen = computed(() => this.nav.query().get('drawer') === 'job');
  readonly errorRows = computed<BatchErrorRow[]>(() => {
    const items = this.selected()?.error_items ?? [];
    return items.map((item, index) => {
      if (item && typeof item === 'object' && !Array.isArray(item)) {
        const record = item as Record<string, unknown>;
        // "CHỨNG TỪ" only uses business/document codes. `code`/`error_code` are error
        // codes and belong exclusively to the "CHI TIẾT LỖI" column (R8).
        const firstText = (keys: string[]): string => {
          for (const key of keys) {
            const value = record[key];
            if (value != null && String(value).trim() !== '') return String(value).trim();
          }
          return '';
        };
        const labelCandidate = firstText(['record_code', 'source_doc_code', 'document_code', 'label']);
        const idCandidate = firstText(['record_id', 'recordId']);
        const readable = labelCandidate && !isUuid(labelCandidate) ? labelCandidate : '';
        const recordId = readable
          ? ''
          : (idCandidate || (isUuid(labelCandidate) ? labelCandidate : ''));
        return {
          key: String(index + 1),
          label: readable,
          recordId,
          code: String(record['error_code'] ?? record['code'] ?? '').trim(),
          detail: String(record['message'] ?? record['detail'] ?? ''),
        };
      }
      return { key: String(index + 1), label: '', recordId: '', code: '', detail: String(item) };
    });
  });

  ngOnInit(): void {
    try {
      const raw = localStorage.getItem(PREFS_KEY);
      if (raw) {
        const prefs = JSON.parse(raw);
        this.order.set(prefs.order ?? []);
        this.hidden.set(prefs.hidden ?? this.defaultHidden());
      }
    } catch {
      // ignore malformed prefs
    }
    const query = this.nav.query();
    this.page.set(Number(query.get('page') ?? 0) || 0);
    this.size.set(Number(query.get('size') ?? 100) || 100);
    this.status.set(query.get('status') ?? '');
    this.jobType.set(query.get('jobType') ?? '');
    this.search.set(query.get('q') ?? '');
    this.sortField.set(query.get('sort') ?? 'created_at');
    this.sortDirection.set((query.get('dir') as 'asc' | 'desc') ?? 'desc');
    this.load();
  }

  load(): void {
    this.loading.set(true);
    this.api.listBatches({ page: this.page(), size: this.size(), status: this.status(), job_type: this.jobType(), q: this.search() })
      .subscribe({
        next: (response) => {
          this.loading.set(false);
          this.rows.set(this.sortRows(response.data?.items ?? []));
          this.total.set(response.data?.total_items ?? 0);
          this.restoreDrawer();
        },
        error: (error) => {
          this.loading.set(false);
          this.error.set(error?.code ?? 'doctpl.error.load');
        },
      });
  }

  private sortRows(items: BatchJob[]): BatchJob[] {
    const field = this.sortField();
    const direction = this.sortDirection();
    return [...items].sort((left, right) => {
      const a = (left as unknown as Record<string, unknown>)[field];
      const b = (right as unknown as Record<string, unknown>)[field];
      const compare = String(a ?? '').localeCompare(String(b ?? ''), undefined, { numeric: true });
      return direction === 'asc' ? compare : -compare;
    });
  }

  private restoreDrawer(): void {
    const jobId = this.nav.query().get('jobId');
    if (!this.errorsOpen() || !jobId) {
      return;
    }
    const row = this.rows().find((item) => item.job_id === jobId);
    if (row) {
      this.selected.set(row);
    }
  }

  patchQuery(patch: Record<string, string | number | null> = {}): void {
    this.nav.patchQuery({
      page: this.page(), size: this.size(), status: this.status() || null,
      jobType: this.jobType() || null, q: this.search() || null,
      sort: this.sortField(), dir: this.sortDirection(),
      ...patch,
    }, '/batch-jobs');
  }

  onStatus(value: string): void {
    this.status.set(value);
    this.page.set(0);
    this.patchQuery();
    this.load();
  }

  onJobType(value: string): void {
    this.jobType.set(value);
    this.page.set(0);
    this.patchQuery();
    this.load();
  }

  onSearch(value: string): void {
    this.search.set(value);
  }

  onSearchCommit(): void {
    this.page.set(0);
    this.patchQuery();
    this.load();
  }

  onPage(page: number): void {
    this.page.set(page);
    this.patchQuery();
    this.load();
  }

  onSize(size: number): void {
    this.size.set(size);
    this.page.set(0);
    this.patchQuery();
    this.load();
  }

  onSort(change: { field: string; direction: 'asc' | 'desc' }): void {
    this.sortField.set(change.field);
    this.sortDirection.set(change.direction);
    this.rows.set(this.sortRows(this.rows()));
    this.patchQuery();
  }

  onOrder(order: string[]): void {
    this.order.set(order);
    this.persist();
  }

  onHidden(hidden: string[]): void {
    this.hidden.set(hidden);
    this.persist();
  }

  private defaultHidden(): string[] {
    return typeof window !== 'undefined' && window.innerWidth < 768
      ? ['entity_type', 'total_count', 'processed_count', 'failed_count', 'duplex_padding']
      : [];
  }

  private persist(): void {
    localStorage.setItem(PREFS_KEY, JSON.stringify({ order: this.order(), hidden: this.hidden() }));
  }

  openCreate(): void {
    this.createForm.set({
      job_type: 'MERGED_PDF', entity_type: 'employee', template_code: '',
      output_format: 'PDF', duplex_padding: false, record_ids: '',
    });
    this.nav.patchQuery({ drawer: 'create', jobId: null }, '/batch-jobs');
  }

  closeCreate(): void {
    this.nav.patchQuery({ drawer: null }, '/batch-jobs');
  }

  patchCreate(patch: Partial<CreateBatchForm>): void {
    this.createForm.update((form) => ({ ...form, ...patch }));
  }

  saveCreate(): void {
    const form = this.createForm();
    const ids = form.record_ids.split(/[\s,;]+/).map((item) => item.trim()).filter(Boolean);
    if (!ids.length) {
      this.ui.error('doctpl.error.batchEmpty');
      return;
    }
    const uuid = /^[0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12}$/i;
    if (ids.some((id) => !uuid.test(id))) {
      this.ui.error('doctpl.error.recordIdInvalid');
      return;
    }
    this.creating.set(true);
    this.api.createBatch({
      job_type: form.job_type,
      entity_type: form.entity_type,
      template_code: form.template_code || null,
      output_format: form.output_format,
      duplex_padding: form.duplex_padding,
      record_ids: ids,
      idempotency_key: crypto.randomUUID(),
    }).subscribe({
      next: () => {
        this.creating.set(false);
        this.closeCreate();
        this.ui.success('doctpl.toast.batchQueued');
        this.load();
      },
      error: (error) => {
        this.creating.set(false);
        this.ui.error(error?.code ?? 'doctpl.error.save');
      },
    });
  }

  download(row: BatchJob): void {
    if (row.signed_download_url) {
      window.open(row.signed_download_url, '_blank', 'noopener');
    } else {
      this.ui.error('doctpl.error.resultMissing');
    }
  }

  rowActions(row: BatchJob): void {
    this.showErrors(row);
  }

  retry(row: BatchJob): void {
    this.api.retryBatch(row.job_id).subscribe({
      next: () => {
        this.ui.success('doctpl.toast.retried');
        this.load();
      },
      error: (error) => this.ui.error(error?.code ?? 'doctpl.error.save'),
    });
  }

  showErrors(row: BatchJob): void {
    this.selected.set(row);
    this.nav.patchQuery({ drawer: 'job', jobId: row.job_id }, '/batch-jobs');
  }

  closeErrors(): void {
    this.nav.patchQuery({ drawer: null, jobId: null }, '/batch-jobs');
  }

  filterByCell(row: BatchJob): void {
    this.onSearch(row.template_code ?? '');
    this.onSearchCommit();
  }

  contextItems = (row: BatchJob): ContextMenuItem[] => [
    { id: 'doctpl-batch-context-download', labelKey: 'doctpl.context.downloadResult', icon: 'download', action: () => this.download(row) },
    { id: 'doctpl-batch-context-errors', labelKey: 'doctpl.context.viewErrors', icon: 'alert-triangle', action: () => this.showErrors(row) },
    { id: 'doctpl-batch-context-retry', labelKey: 'doctpl.context.retryFailed', icon: 'refresh-cw', action: () => this.retry(row) },
    { id: 'doctpl-batch-context-filter', labelKey: 'doctpl.context.filterByCell', icon: 'filter', action: () => this.filterByCell(row) },
    { id: 'doctpl-batch-context-sort', labelKey: 'doctpl.context.sortByColumn', icon: 'columns', action: () => this.onSort({ field: 'created_at', direction: this.sortDirection() === 'asc' ? 'desc' : 'asc' }) },
  ];

  statusVariant(status: string): ColorVariant {
    switch (status) {
      case 'COMPLETED': return ColorVariant.SUCCESS;
      case 'PARTIAL_FAILED': return ColorVariant.WARNING;
      case 'FAILED': return ColorVariant.DANGER;
      case 'PROCESSING': return ColorVariant.INFO;
      default: return ColorVariant.DEFAULT;
    }
  }

  jobIdShort(row: BatchJob): string {
    return maskId(row.job_id);
  }

  errorRecordTitle(item: BatchErrorRow): string {
    return item.recordId ? maskId(item.recordId) : '';
  }

  copyErrorRecord(item: BatchErrorRow): void {
    if (item.recordId) {
      void this.ui.copy(item.recordId, 'doctpl.toast.copyTechnical');
    }
  }

  cellValue(row: BatchJob, key: string): string {
    const value = (row as unknown as Record<string, unknown>)[key];
    if (value == null || value === '') return this.i18n.t('doctpl.common.none');
    if (key === 'created_at') return this.formatDate(String(value));
    return String(value);
  }

  formatDate(value: string | null | undefined): string {
    return value ? new Date(value).toLocaleString() : this.i18n.t('doctpl.common.none');
  }
}
