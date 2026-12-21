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
  I18nService,
  IconComponent,
  PageHeaderComponent,
  PaginationComponent,
  SelectOption,
  SharpButtonComponent,
  SharpInputComponent,
  SharpSelectComponent,
  TableColumn,
  TableComponent,
  TableColumnsComponent,
  TranslatePipe
} from '@shared';
import { DOCUMENT_FORMATS, OutputSnapshot } from '../models/doctpl.model';
import { DoctplErrorPipe, DoctplLabelPipe } from '../pipes/doctpl-label.pipe';
import { DoctplRouteService } from '../services/doctpl-route.service';
import { DoctplService } from '../services/doctpl.service';
import { DoctplUiService } from '../services/doctpl-ui.service';
import { readablePairs } from '../services/doctpl-display.util';

const PREFS_KEY = 'openerp.doctpl.table.outputs.prefs';

@Component({
  selector: 'app-doctpl-output-history',
  standalone: true,
  imports: [
    CommonModule, FormsModule, TranslatePipe, DoctplLabelPipe, DoctplErrorPipe,
    BadgeComponent, DrawerComponent, FilterFieldComponent, FilterToolbarComponent, FormActionsComponent,
    IconComponent, PageHeaderComponent, PaginationComponent,
    SharpButtonComponent, SharpInputComponent, SharpSelectComponent, TableComponent, TableColumnsComponent,
    ContextMenuComponent,
  ],
  templateUrl: './output-history.component.html',
})
export class OutputHistoryComponent implements OnInit {
  private api = inject(DoctplService);
  private nav = inject(DoctplRouteService);
  private ui = inject(DoctplUiService);
  private i18n = inject(I18nService);

  readonly columns: TableColumn[] = [
    { key: 'source_doc_code', labelKey: 'doctpl.table.documentCode', width: '16%', sortable: true },
    { key: 'source_entity_type', labelKey: 'doctpl.table.entityType', width: '11%' },
    { key: 'template_code', labelKey: 'doctpl.table.template', width: '14%', sortable: true },
    { key: 'template_version_number', labelKey: 'doctpl.table.version', width: '6%' },
    { key: 'output_format', labelKey: 'doctpl.table.format', width: '6%' },
    { key: 'action_mode', labelKey: 'doctpl.table.action', width: '9%' },
    { key: 'watermark_applied', labelKey: 'doctpl.table.watermark', width: '9%' },
    { key: 'copy_number', labelKey: 'doctpl.table.copy', width: '6%' },
    { key: 'sha256_hash', labelKey: 'doctpl.table.sha256', width: '12%', mono: true },
    { key: 'created_at', labelKey: 'doctpl.table.createdAt', width: '11%', sortable: true },
    { key: 'actions', labelKey: 'COMMON_ACTIONS', align: 'right', width: '6%' },
  ];

  readonly rows = signal<OutputSnapshot[]>([]);
  readonly total = signal(0);
  readonly loading = signal(false);
  readonly page = signal(0);
  readonly size = signal(100);
  readonly format = signal('');
  readonly actionMode = signal('');
  readonly search = signal('');
  readonly sortField = signal('created_at');
  readonly sortDirection = signal<'asc' | 'desc'>('desc');
  readonly order = signal<string[]>([]);
  readonly hidden = signal<string[]>([]);
  readonly selected = signal<OutputSnapshot | null>(null);
  readonly detailLoading = signal(false);
  readonly error = signal('');

  readonly formatOptions: SelectOption[] = [
    { value: '', labelKey: 'COMMON_ALL' },
    ...DOCUMENT_FORMATS.map((format) => ({ value: format, labelKey: `enum.doctpl_format.${format}` })),
  ];

  readonly actionOptions: SelectOption[] = [
    { value: '', labelKey: 'COMMON_ALL' },
    { value: 'EXPORT', labelKey: 'enum.doctpl_action.EXPORT' },
    { value: 'PRINT', labelKey: 'enum.doctpl_action.PRINT' },
    { value: 'EMAIL_ATTACHMENT', labelKey: 'enum.doctpl_action.EMAIL_ATTACHMENT' },
    { value: 'BATCH', labelKey: 'enum.doctpl_action.BATCH' },
  ];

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
      (row.source_doc_code ?? '').toLowerCase().includes(term)
      || (row.template_code ?? '').toLowerCase().includes(term)
      || row.source_entity_type.toLowerCase().includes(term));
  });
  readonly detailOpen = computed(() => this.nav.query().get('drawer') === 'output');
  readonly provenancePairs = computed(() => readablePairs(this.selected()?.provenance_manifest ?? null));

  ngOnInit(): void {
    const prefs = this.loadPrefs();
    this.order.set(prefs.order);
    this.hidden.set(prefs.hidden);
    const query = this.nav.query();
    this.page.set(Number(query.get('page') ?? 0) || 0);
    this.size.set(Number(query.get('size') ?? 100) || 100);
    this.format.set(query.get('format') ?? '');
    this.actionMode.set(query.get('actionMode') ?? '');
    this.search.set(query.get('q') ?? '');
    this.sortField.set(query.get('sort') ?? 'created_at');
    this.sortDirection.set((query.get('dir') as 'asc' | 'desc') ?? 'desc');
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
        const items = response.data?.items ?? [];
        this.rows.set(this.sortRows(items));
        this.total.set(response.data?.total_items ?? 0);
        this.restoreDrawer();
      },
      error: (error) => {
        this.loading.set(false);
        this.error.set(error?.code ?? 'doctpl.error.load');
      },
    });
  }

  private sortRows(items: OutputSnapshot[]): OutputSnapshot[] {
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
    const snapshotId = this.nav.query().get('snapshotId');
    if (!this.detailOpen() || !snapshotId) {
      return;
    }
    const row = this.rows().find((item) => item.snapshot_id === snapshotId);
    if (row) {
      this.selected.set(row);
      return;
    }
    this.detailLoading.set(true);
    this.api.getOutput(snapshotId).subscribe({
      next: (response) => {
        this.detailLoading.set(false);
        this.selected.set(response.data ?? null);
      },
      error: () => this.detailLoading.set(false),
    });
  }

  patchQuery(patch: Record<string, string | number | null> = {}): void {
    this.nav.patchQuery({
      page: this.page(), size: this.size(), format: this.format() || null,
      actionMode: this.actionMode() || null, q: this.search() || null,
      sort: this.sortField(), dir: this.sortDirection(),
      ...patch,
    }, '/outputs');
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

  private persist(): void {
    localStorage.setItem(PREFS_KEY, JSON.stringify({ order: this.order(), hidden: this.hidden() }));
  }

  private defaultHidden(): string[] {
    return typeof window !== 'undefined' && window.innerWidth < 768
      ? ['source_entity_type', 'template_version_number', 'sha256_hash', 'created_at']
      : [];
  }

  private loadPrefs(): { order: string[]; hidden: string[] } {
    try {
      const raw = localStorage.getItem(PREFS_KEY);
      return raw ? JSON.parse(raw) : { order: [], hidden: this.defaultHidden() };
    } catch {
      return { order: [], hidden: [] };
    }
  }

  openDetail(row: OutputSnapshot): void {
    this.selected.set(row);
    this.nav.patchQuery({ drawer: 'output', snapshotId: row.snapshot_id }, '/outputs');
  }

  closeDrawer(): void {
    this.nav.patchQuery({ drawer: null, snapshotId: null }, '/outputs');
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
    void this.ui.copy(row.sha256_hash, 'doctpl.toast.copyTechnical');
  }

  revoke(row: OutputSnapshot): void {
    const reason = this.i18n.t('doctpl.revoke.reason', { code: row.source_doc_code ?? row.snapshot_id });
    this.api.revokeOutput(row.snapshot_id, reason).subscribe({
      next: () => {
        this.ui.success('doctpl.toast.revoked');
        this.load();
      },
      error: (error) => this.ui.error(error?.code ?? 'doctpl.error.save'),
    });
  }

  filterByCell(row: OutputSnapshot): void {
    this.onSearch(row.source_doc_code ?? '');
    this.onSearchCommit();
  }

  contextItems = (row: OutputSnapshot): ContextMenuItem[] => [
    { id: 'doctpl-outputs-context-detail', labelKey: 'doctpl.context.viewOutput', icon: 'eye', action: () => this.openDetail(row) },
    { id: 'doctpl-outputs-context-download', labelKey: 'doctpl.context.download', icon: 'download', action: () => this.download(row) },
    { id: 'doctpl-outputs-context-sha', labelKey: 'doctpl.context.copySha', icon: 'copy', action: () => this.copySha(row) },
    { id: 'doctpl-outputs-context-filter', labelKey: 'doctpl.context.filterByCell', icon: 'filter', action: () => this.filterByCell(row) },
    { id: 'doctpl-outputs-context-sort', labelKey: 'doctpl.context.sortByColumn', icon: 'columns', action: () => this.onSort({ field: 'created_at', direction: this.sortDirection() === 'asc' ? 'desc' : 'asc' }) },
    { id: 'doctpl-outputs-context-revoke', labelKey: 'doctpl.context.revoke', icon: 'lock', danger: true, action: () => this.revoke(row) },
  ];

  rowActions(row: OutputSnapshot): void {
    this.openDetail(row);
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

  shaShort(value: string | null | undefined): string {
    return value ? `${value.slice(0, 12)}…` : '';
  }

  cellValue(row: OutputSnapshot, key: string): string {
    const value = (row as unknown as Record<string, unknown>)[key];
    if (value == null || value === '') return this.i18n.t('doctpl.common.none');
    if (key === 'created_at') return this.formatDate(String(value));
    if (key === 'template_version_number') return `v${value}`;
    return String(value);
  }

  formatDate(value: string | null | undefined): string {
    return value ? new Date(value).toLocaleString() : this.i18n.t('doctpl.common.none');
  }
}
