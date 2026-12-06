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
import { DOCUMENT_FORMATS, OutputSnapshot } from '../models/doctpl.model';
import { DoctplRouteService } from '../services/doctpl-route.service';
import { DoctplService } from '../services/doctpl.service';
import { DoctplUiService } from '../services/doctpl-ui.service';

const PREFS_KEY = 'doctpl.table.outputs.prefs';

@Component({
  selector: 'app-doctpl-output-history',
  standalone: true,
  imports: [
    CommonModule, FormsModule, TranslatePipe, BadgeComponent, DrawerComponent,
    IconComponent, PaginationComponent, SharpButtonComponent, SharpSelectComponent,
    TableComponent, TableColumnsComponent, ContextMenuComponent,
  ],
  templateUrl: './output-history.component.html',
})
export class OutputHistoryComponent implements OnInit {
  private api = inject(DoctplService);
  private nav = inject(DoctplRouteService);
  private ui = inject(DoctplUiService);

  readonly columns: TableColumn[] = [
    { key: 'source_doc_code', labelKey: 'doctpl.table.documentCode', width: '16%' },
    { key: 'source_entity_type', labelKey: 'doctpl.table.entityType', width: '11%' },
    { key: 'template_code', labelKey: 'doctpl.table.template', width: '14%' },
    { key: 'template_version_number', labelKey: 'doctpl.table.version', width: '6%' },
    { key: 'output_format', labelKey: 'doctpl.table.format', width: '6%' },
    { key: 'action_mode', labelKey: 'doctpl.table.action', width: '9%' },
    { key: 'watermark_applied', labelKey: 'doctpl.table.watermark', width: '9%' },
    { key: 'copy_number', labelKey: 'doctpl.table.copy', width: '6%' },
    { key: 'sha256_hash', labelKey: 'doctpl.table.sha256', width: '12%', mono: true },
    { key: 'created_at', labelKey: 'doctpl.table.createdAt', width: '11%' },
  ];

  readonly rows = signal<OutputSnapshot[]>([]);
  readonly total = signal(0);
  readonly loading = signal(false);
  readonly page = signal(0);
  readonly size = signal(20);
  readonly format = signal('');
  readonly actionMode = signal('');
  readonly search = signal('');
  readonly sortField = signal('created_at');
  readonly sortDirection = signal<'asc' | 'desc'>('desc');
  readonly order = signal<string[]>([]);
  readonly hidden = signal<string[]>([]);
  readonly selected = signal<OutputSnapshot | null>(null);
  readonly detailOpen = signal(false);
  readonly detailLoading = signal(false);
  readonly error = signal('');

  readonly formatOptions: SelectOption[] = [
    { value: '', labelKey: 'COMMON_ALL' },
    ...DOCUMENT_FORMATS.map((format) => ({ value: format, label: format })),
  ];

  readonly actionOptions: SelectOption[] = [
    { value: '', labelKey: 'COMMON_ALL' },
    { value: 'EXPORT', labelKey: 'enum.doctpl_action.EXPORT' },
    { value: 'PRINT', labelKey: 'enum.doctpl_action.PRINT' },
    { value: 'EMAIL_ATTACHMENT', labelKey: 'enum.doctpl_action.EMAIL_ATTACHMENT' },
    { value: 'BATCH', labelKey: 'enum.doctpl_action.BATCH' },
  ];

  readonly pageSizeOptions = [20, 50, 100, 200];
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
      (row.source_doc_code ?? '').toLowerCase().includes(term)
      || (row.template_code ?? '').toLowerCase().includes(term)
      || row.source_entity_type.toLowerCase().includes(term));
  });

  ngOnInit(): void {
    const prefs = this.loadPrefs();
    this.order.set(prefs.order);
    this.hidden.set(prefs.hidden);
    const query = this.nav.query();
    this.page.set(Number(query.get('page') ?? 0) || 0);
    this.size.set(Number(query.get('size') ?? 20) || 20);
    this.format.set(query.get('format') ?? '');
    this.actionMode.set(query.get('actionMode') ?? '');
    this.search.set(query.get('q') ?? '');
    this.load();
  }

  load(): void {
    this.loading.set(true);
    this.api.listOutputs({
      page: this.page(), size: this.size(), format: this.format(),
      action_mode: this.actionMode(), q: this.search(),
    }).subscribe({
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
    this.nav.patchQuery({
      page: this.page(), size: this.size(), format: this.format() || null,
      actionMode: this.actionMode() || null, q: this.search() || null,
    }, '/apps/document-template/outputs');
  }

  onFormat(value: string): void {
    this.format.set(value);
    this.page.set(0);
    this.patchQuery();
    this.load();
  }

  onAction(value: string): void {
    this.actionMode.set(value);
    this.page.set(0);
    this.patchQuery();
    this.load();
  }

  onSearch(value: string): void {
    this.search.set(value);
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
  }

  onOrder(order: string[]): void {
    this.order.set(order);
    this.persist();
  }

  onHidden(hidden: string[]): void {
    this.hidden.set(hidden);
    this.persist();
  }

  private persist(): void {
    localStorage.setItem(PREFS_KEY, JSON.stringify({ order: this.order(), hidden: this.hidden() }));
  }

  private loadPrefs(): { order: string[]; hidden: string[] } {
    try {
      const raw = localStorage.getItem(PREFS_KEY);
      return raw ? JSON.parse(raw) : { order: [], hidden: [] };
    } catch {
      return { order: [], hidden: [] };
    }
  }

  openDetail(row: OutputSnapshot): void {
    this.selected.set(row);
    this.detailLoading.set(true);
    this.api.getOutput(row.snapshot_id).subscribe({
      next: (response) => {
        this.detailLoading.set(false);
        this.selected.set(response.data ?? row);
        this.detailOpen.set(true);
      },
      error: () => {
        this.detailLoading.set(false);
        this.detailOpen.set(true);
      },
    });
  }

  download(row: OutputSnapshot): void {
    this.api.downloadUrl(row.snapshot_id).subscribe({
      next: (response) => {
        const url = response.data?.url;
        if (url) {
          window.open(url, '_blank', 'noopener');
        }
      },
      error: (error) => this.ui.error(error?.code ?? 'doctpl.error.download'),
    });
  }

  copySha(row: OutputSnapshot): void {
    void this.ui.copy(row.sha256_hash);
  }

  revoke(row: OutputSnapshot): void {
    const reason = `Revoked ${row.source_doc_code ?? row.snapshot_id}`;
    this.api.revokeOutput(row.snapshot_id, reason).subscribe({
      next: () => {
        this.ui.success('doctpl.toast.revoked');
        this.load();
      },
      error: (error) => this.ui.error(error?.code ?? 'doctpl.error.save'),
    });
  }

  contextItems = (row: OutputSnapshot): ContextMenuItem[] => [
    { id: 'detail', labelKey: 'doctpl.context.viewOutput', icon: 'eye', action: () => this.openDetail(row) },
    { id: 'download', labelKey: 'doctpl.context.download', icon: 'download', action: () => this.download(row) },
    { id: 'sha', labelKey: 'doctpl.context.copySha', icon: 'copy', action: () => this.copySha(row) },
    { id: 'revoke', labelKey: 'doctpl.context.revoke', icon: 'lock', danger: true, action: () => this.revoke(row) },
  ];

  rowActions(row: OutputSnapshot): void {
    this.contextItems(row)[0]?.action();
  }

  statusVariant(status: string): ColorVariant {
    switch (status) {
      case 'PRINT': return ColorVariant.SUCCESS;
      case 'EXPORT': return ColorVariant.INFO;
      case 'BATCH': return ColorVariant.WARNING;
      default: return ColorVariant.DEFAULT;
    }
  }

  watermarkVariant(value: string): ColorVariant {
    return value === 'NONE' ? ColorVariant.SUCCESS : ColorVariant.WARNING;
  }

  cellValue(row: OutputSnapshot, key: string): string {
    const value = (row as unknown as Record<string, unknown>)[key];
    if (value == null || value === '') return '—';
    if (key === 'created_at') return new Date(String(value)).toLocaleString();
    if (key === 'sha256_hash') return String(value).slice(0, 16) + '…';
    return String(value);
  }

  formatDate(value: string | null | undefined): string {
    return value ? new Date(value).toLocaleString() : '—';
  }
}
