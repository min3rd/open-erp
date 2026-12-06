import { CommonModule } from '@angular/common';
import { Component, OnInit, computed, inject, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import {
  BadgeComponent,
  ColorVariant,
  ContextMenuComponent,
  ContextMenuItem,
  DrawerComponent,
  IconComponent,
  PaginationComponent,
  SelectOption,
  SharpButtonComponent,
  SharpSelectComponent,
  TableColumn,
  TableComponent,
  TableColumnsComponent,
  TranslatePipe,
} from '@shared';
import { BATCH_JOB_STATUSES, BATCH_JOB_TYPES, BatchJob, DOCUMENT_FORMATS } from '../models/doctpl.model';
import { DoctplRouteService } from '../services/doctpl-route.service';
import { DoctplService } from '../services/doctpl.service';
import { DoctplUiService } from '../services/doctpl-ui.service';

interface CreateBatchForm {
  job_type: string;
  entity_type: string;
  template_code: string;
  output_format: string;
  duplex_padding: boolean;
  record_ids: string;
}

@Component({
  selector: 'app-doctpl-batch-jobs',
  standalone: true,
  imports: [
    CommonModule, FormsModule, TranslatePipe, BadgeComponent, DrawerComponent, IconComponent,
    PaginationComponent, SharpButtonComponent, SharpSelectComponent, TableComponent,
    TableColumnsComponent, ContextMenuComponent,
  ],
  templateUrl: './batch-jobs.component.html',
})
export class BatchJobsComponent implements OnInit {
  private api = inject(DoctplService);
  private nav = inject(DoctplRouteService);
  private ui = inject(DoctplUiService);

  readonly columns: TableColumn[] = [
    { key: 'job_id', labelKey: 'doctpl.table.jobId', width: '12%', mono: true },
    { key: 'job_type', labelKey: 'doctpl.table.jobType', width: '11%' },
    { key: 'entity_type', labelKey: 'doctpl.table.entityType', width: '11%' },
    { key: 'template_code', labelKey: 'doctpl.table.template', width: '13%' },
    { key: 'total_count', labelKey: 'doctpl.table.total', width: '6%' },
    { key: 'processed_count', labelKey: 'doctpl.table.processed', width: '7%' },
    { key: 'failed_count', labelKey: 'doctpl.table.failed', width: '6%' },
    { key: 'status', labelKey: 'doctpl.table.status', width: '10%' },
    { key: 'duplex_padding', labelKey: 'doctpl.table.duplex', width: '7%' },
    { key: 'created_at', labelKey: 'doctpl.table.createdAt', width: '12%' },
  ];

  readonly rows = signal<BatchJob[]>([]);
  readonly total = signal(0);
  readonly loading = signal(false);
  readonly page = signal(0);
  readonly size = signal(20);
  readonly status = signal('');
  readonly jobType = signal('');
  readonly order = signal(['job_id', 'job_type', 'entity_type', 'template_code', 'total_count',
    'processed_count', 'failed_count', 'status', 'duplex_padding', 'created_at']);
  readonly hidden = signal<string[]>([]);
  readonly createOpen = signal(false);
  readonly errorsOpen = signal(false);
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
  readonly formatOptions: SelectOption[] = DOCUMENT_FORMATS.map((format) => ({ value: format, label: format }));
  readonly pageSizeOptions = [20, 50, 100, 200];
  readonly totalPages = computed(() => this.size() > 0 ? Math.ceil(this.total() / this.size()) : 0);
  readonly columnOptions = this.columns.map((column) => ({ key: column.key, labelKey: column.labelKey }));
  readonly visibleColumns = computed(() => {
    const order = this.order().length ? this.order() : this.columns.map((column) => column.key);
    return order.map((key) => this.columns.find((column) => column.key === key))
      .filter((column): column is TableColumn => !!column && !this.hidden().includes(column.key));
  });

  ngOnInit(): void {
    const query = this.nav.query();
    this.page.set(Number(query.get('page') ?? 0) || 0);
    this.size.set(Number(query.get('size') ?? 20) || 20);
    this.status.set(query.get('status') ?? '');
    this.jobType.set(query.get('jobType') ?? '');
    this.load();
  }

  load(): void {
    this.loading.set(true);
    this.api.listBatches({ page: this.page(), size: this.size(), status: this.status(), job_type: this.jobType() })
      .subscribe({
        next: (response) => {
          this.loading.set(false);
          this.rows.set(response.data?.items ?? []);
          this.total.set(response.data?.total_items ?? 0);
        },
        error: (error) => {
          this.loading.set(false);
          this.error.set(error?.code ?? 'doctpl.error.load');
        },
      });
  }

  patchQuery(): void {
    this.nav.patchQuery({ page: this.page(), size: this.size(), status: this.status() || null,
      jobType: this.jobType() || null }, '/apps/document-template/batch-jobs');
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

  onOrder(order: string[]): void {
    this.order.set(order);
  }

  onHidden(hidden: string[]): void {
    this.hidden.set(hidden);
  }

  openCreate(): void {
    this.createForm.set({
      job_type: 'MERGED_PDF', entity_type: 'employee', template_code: '',
      output_format: 'PDF', duplex_padding: false, record_ids: '',
    });
    this.createOpen.set(true);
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
        this.createOpen.set(false);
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
    this.errorsOpen.set(true);
  }

  contextItems = (row: BatchJob): ContextMenuItem[] => [
    { id: 'download', labelKey: 'doctpl.context.downloadResult', icon: 'download', action: () => this.download(row) },
    { id: 'errors', labelKey: 'doctpl.context.viewErrors', icon: 'alert-triangle', action: () => this.showErrors(row) },
    { id: 'retry', labelKey: 'doctpl.context.retryFailed', icon: 'refresh-cw', action: () => this.retry(row) },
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
    return row.job_id.slice(0, 8);
  }

  formatDate(value: string | null | undefined): string {
    return value ? new Date(value).toLocaleString() : '—';
  }
}
