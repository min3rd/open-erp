import { Component, OnInit, computed, inject, signal } from '@angular/core';
import { CommonModule } from '@angular/common';
import { FormsModule } from '@angular/forms';
import { forkJoin, of } from 'rxjs';
import {
  ApiErrorResponse,
  ApiResponse,
  BadgeComponent,
  Branch,
  ColorVariant,
  ContextMenuItem,
  FlatDepartmentNode,
  I18nService,
  IconName,
  ListData,
  Membership,
  PaginationComponent,
  RequirePermissionDirective,
  SampleRecord,
  SampleRecordStatus,
  SkeletonTableComponent,
  TableColumn,
  TableComponent,
  TranslatePipe,
  flattenDepartments,
  formatDateTime
,
  PageHeaderComponent,
  SharpButtonComponent,
  SkeletonComponent
} from '@shared';

import { AuthService } from '../../../core/services/auth.service';
import { OrganizationService } from '../../../core/services/organization.service';
import { SampleRecordService } from '../../../core/services/sample-record.service';
import {
  PathListState,
  PathListStateService,
  isValidWorkingContextId,
  readWorkingContextSection,
  writeWorkingContextSection
} from '@shared';
import { SampleRecordFormDrawerComponent } from './sample-record-form-drawer.component';

@Component({
  selector: 'app-sample-record-list',
  standalone: true,
  imports: [
    CommonModule,
    FormsModule,
    TableComponent,
    SkeletonTableComponent,
    PaginationComponent,
    BadgeComponent,
    TranslatePipe,
    SampleRecordFormDrawerComponent,
    RequirePermissionDirective
  ,
    PageHeaderComponent,
    SharpButtonComponent,
    SkeletonComponent
  ],
  providers: [PathListStateService],
  templateUrl: './sample-record-list.component.html'
})
export class SampleRecordListComponent implements OnInit {
  private sampleRecords = inject(SampleRecordService);
  private organization = inject(OrganizationService);
  private i18n = inject(I18nService);
  private listState = inject(PathListStateService);
  private auth = inject(AuthService);

  /** Export is denied up-front when the permission claim says so, not after a 403. */
  readonly canExport = computed(() => this.auth.hasPermission('core:sample-record:export') !== false);

  readonly records = signal<SampleRecord[]>([]);
  readonly formatDateTime = formatDateTime;
  readonly branches = signal<Branch[]>([]);
  readonly departments = signal<FlatDepartmentNode[]>([]);
  readonly members = signal<Membership[]>([]);
  readonly loading = signal<boolean>(false);
  readonly listError = signal<boolean>(false);
  readonly lookupsError = signal<boolean>(false);
  readonly page = signal<number>(0);
  readonly size = signal<number>(100);
  readonly totalItems = signal<number>(0);
  readonly totalPages = signal<number>(0);
  readonly errorText = signal<string>('');
  readonly successText = signal<string>('');
  readonly exportUrl = signal<string>('');
  readonly exportDenied = signal<boolean>(false);
  readonly exportDeniedKey = signal<string>('IAM_PERMISSION_DENIED_EXPORT');
  readonly exporting = signal<boolean>(false);

  readonly drawerOpen = signal<boolean>(false);
  readonly editingRecord = signal<SampleRecord | null>(null);

  readonly confirmDelete = signal<SampleRecord | null>(null);
  readonly deleting = signal<boolean>(false);

  private loadedListKey = '';
  private currentState: PathListState | null = null;
  private hydratedPageSize = false;
  readonly pageSizeOptions = [20, 50, 100, 200];

  readonly columns: TableColumn[] = [
    { key: 'title', labelKey: 'SAMPLE_RECORD_COL_TITLE' },
    { key: 'amount', labelKey: 'SAMPLE_RECORD_COL_AMOUNT', align: 'right' },
    { key: 'status', labelKey: 'SAMPLE_RECORD_COL_STATUS' },
    { key: 'branch', labelKey: 'SAMPLE_RECORD_COL_BRANCH' },
    { key: 'department', labelKey: 'SAMPLE_RECORD_COL_DEPARTMENT' },
    { key: 'assignee', labelKey: 'SAMPLE_RECORD_COL_ASSIGNEE' },
    { key: 'created_at', labelKey: 'SAMPLE_RECORD_COL_CREATED_AT' },
    { key: 'actions', labelKey: 'COMMON_ACTIONS', align: 'right' }
  ];

  readonly statusOptions = computed(() => [
    { value: SampleRecordStatus.ACTIVE, labelKey: 'SAMPLE_RECORD_STATUS_ACTIVE' },
    { value: SampleRecordStatus.ARCHIVED, labelKey: 'SAMPLE_RECORD_STATUS_ARCHIVED' }
  ]);

  ngOnInit() {
    this.loadReferenceData();
    this.listState.bind('/settings/sample-records', (state) => this.applyState(state));
  }

  private settingsIdentity(): { scope: 'core-settings'; tenantId: string; userId: string } | null {
    const user = this.auth.user();
    const tenantId = user?.tenant_id;
    const userId = user?.user_id ?? user?.id;
    if (!isValidWorkingContextId(tenantId) || !isValidWorkingContextId(userId)) {
      return null;
    }
    return { scope: 'core-settings', tenantId, userId };
  }

  private sanitizeSampleRecordsMemory(raw: unknown): { pageSize?: number } | null {
    if (!raw || typeof raw !== 'object' || Array.isArray(raw)) {
      return null;
    }
    const record = raw as Record<string, unknown>;
    const pageSize = record['pageSize'];
    if (typeof pageSize === 'number' && this.pageSizeOptions.includes(pageSize) && pageSize !== 100) {
      return { pageSize };
    }
    return {};
  }

  private readSampleRecordsMemory(): { pageSize?: number } {
    const identity = this.settingsIdentity();
    if (!identity) {
      return {};
    }
    return readWorkingContextSection(
      identity,
      'sampleRecords',
      (raw) => this.sanitizeSampleRecordsMemory(raw),
    ) ?? {};
  }

  private writeSampleRecordsMemory(pageSize: number): void {
    const identity = this.settingsIdentity();
    if (!identity) {
      return;
    }
    const next = pageSize !== 100 && this.pageSizeOptions.includes(pageSize) ? { pageSize } : {};
    writeWorkingContextSection(
      identity,
      'sampleRecords',
      next,
      (raw) => this.sanitizeSampleRecordsMemory(raw),
    );
  }

  private applyState(state: PathListState): void {
    if (!this.hydratedPageSize) {
      this.hydratedPageSize = true;
      const isDefaultPath = state.filter === 'all'
        && state.sort === '-'
        && state.pageSize === 100
        && state.page === 1
        && !state.id
        && state.mode === 'list';
      if (isDefaultPath) {
        const memory = this.readSampleRecordsMemory();
        if (memory.pageSize && memory.pageSize !== 100) {
          // DES-UI-S13-005 §5.7 — hydrate the remembered page size with replace
          // before the first list request.
          void this.listState.set(
            { pageSize: memory.pageSize, page: 1 },
            undefined,
            undefined,
            { history: 'replace' },
          );
          return;
        }
      }
    }
    this.writeSampleRecordsMemory(state.pageSize);
    this.page.set(state.page - 1);
    this.size.set(state.pageSize);
    this.currentState = state;
    const listKey = this.listState.listKey(state);
    if (listKey !== this.loadedListKey) {
      this.loadedListKey = listKey;
      this.load();
    }
    this.applySelection(state);
  }

  private applySelection(state: PathListState): void {
    const record = state.id ? this.records().find((item) => item.id === state.id) ?? null : null;
    this.editingRecord.set(state.mode === 'edit' ? record : null);
    this.confirmDelete.set(state.mode === 'delete' ? record : null);
    this.drawerOpen.set(state.mode === 'create' || (state.mode === 'edit' && !!record));
  }

  private updateState(patch: Partial<PathListState>): void {
    this.listState.set(patch);
  }

  load() {
    this.loading.set(true);
    this.listError.set(false);
    this.sampleRecords.getSampleRecords({ page: this.page(), size: this.size() }).subscribe({
      next: (res) => {
        this.records.set(res.data.items);
        this.totalItems.set(res.data.total_items);
        this.totalPages.set(res.data.total_pages);
        this.loading.set(false);
        this.errorText.set('');
        if (this.currentState) {
          this.applySelection(this.currentState);
        }
      },
      error: (err) => {
        this.loading.set(false);
        this.listError.set(true);
        this.showError(err);
      }
    });
  }

  changePage(nextPage: number) {
    this.updateState({ page: nextPage + 1 });
  }

  changePageSize(size: number) {
    const next = this.pageSizeOptions.includes(size) ? size : 100;
    this.updateState({ pageSize: next, page: 1 });
  }

  statusVariant(status: string): ColorVariant {
    return status === SampleRecordStatus.ACTIVE ? ColorVariant.SUCCESS : ColorVariant.DEFAULT;
  }

  openCreate() {
    this.updateState({ mode: 'create', id: null });
  }

  openEdit(record: SampleRecord) {
    this.updateState({ mode: 'edit', id: record.id });
  }

  closeDrawer() {
    this.updateState({ mode: 'list', id: null });
  }

  onSaved(code: string) {
    this.updateState({ mode: 'list', id: null });
    this.successText.set(this.i18n.t(code));
    this.errorText.set('');
    this.load();
  }

  askDelete(record: SampleRecord) {
    this.updateState({ mode: 'delete', id: record.id });
  }

  cancelDelete() {
    this.updateState({ mode: 'list', id: null });
  }

  confirmDeleteRecord() {
    const target = this.confirmDelete();
    if (!target) {
      return;
    }
    this.deleting.set(true);
    this.sampleRecords.deleteSampleRecord(target.id).subscribe({
      next: (res) => {
        this.deleting.set(false);
        this.updateState({ mode: 'list', id: null });
        this.successText.set(this.i18n.t(res.code, res.params));
        this.errorText.set('');
        this.load();
      },
      error: (err) => {
        this.deleting.set(false);
        this.showError(err);
      }
    });
  }

  exportRecords() {
    this.exporting.set(true);
    this.exportUrl.set('');
    this.sampleRecords.exportSampleRecords().subscribe({
      next: (res) => {
        this.exporting.set(false);
        this.successText.set(this.i18n.t(res.code, res.params));
        this.exportUrl.set(res.data?.download_url || res.data?.file_url || '');
        this.errorText.set('');
      },
      error: (err) => {
        this.exporting.set(false);
        const apiError = err as ApiErrorResponse;
        if (apiError?.code === 'IAM_PERMISSION_DENIED_EXPORT' || apiError?.code === 'SUPERADMIN_IMPERSONATION_SECRET_EXPORT_FORBIDDEN') {
          this.exportDenied.set(true);
          this.exportDeniedKey.set(apiError.code);
        }
        this.showError(err);
      }
    });
  }

  /** Departments/branches/assignees only feed the form drawer, never the table. */
  loadReferenceData() {
    this.lookupsError.set(false);
    const emptyList = <T,>(): ApiResponse<ListData<T>> => ({
      success: true,
      code: 'OK',
      data: { items: [] }
    });
    const canReadBranches = this.auth.hasPermission('organization:branch:read') !== false;
    const canReadDepartments = this.auth.hasPermission('organization:department:read') !== false;
    const canReadMemberships = this.auth.hasPermission('organization:membership:read') !== false;
    forkJoin({
      branches: canReadBranches ? this.organization.getBranches() : of(emptyList<Branch>()),
      departments: canReadDepartments ? this.organization.getDepartmentTree() : of(emptyList<FlatDepartmentNode>()),
      members: canReadMemberships ? this.organization.getMemberships() : of(emptyList<Membership>())
    }).subscribe({
      next: ({ branches, departments, members }) => {
        this.branches.set(branches.data.items);
        this.departments.set(flattenDepartments(departments.data.items));
        this.members.set(members.data.items);
      },
      error: () => {
        this.branches.set([]);
        this.departments.set([]);
        this.members.set([]);
        this.lookupsError.set(true);
      }
    });
  }

  /** Right-click shortcut for a record row; each action reuses the inline handler. */
  readonly recordContextMenu = (record: SampleRecord): ContextMenuItem[] => {
    const canUpdate = this.auth.hasPermission('core:sample-record:update') !== false;
    const canDelete = this.auth.hasPermission('core:sample-record:delete') !== false;
    return [
      {
        id: 'edit',
        labelKey: 'COMMON_EDIT',
        icon: IconName.EDIT,
        disabled: !canUpdate,
        disabledReasonKey: canUpdate ? undefined : 'COMMON_PERMISSION_REQUIRED',
        action: () => this.openEdit(record)
      },
      {
        id: 'delete',
        labelKey: 'COMMON_DELETE',
        icon: IconName.TRASH,
        danger: true,
        disabled: !canDelete,
        disabledReasonKey: canDelete ? undefined : 'COMMON_PERMISSION_REQUIRED',
        action: () => this.askDelete(record)
      }
    ];
  };

  private showError(err: unknown) {
    const apiError = err as ApiErrorResponse;
    this.errorText.set(this.i18n.t(apiError?.code || 'INTERNAL_SERVER_ERROR', apiError?.params));
    this.successText.set('');
  }
}
