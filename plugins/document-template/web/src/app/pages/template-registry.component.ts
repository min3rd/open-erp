import { CommonModule } from '@angular/common';
import { Component, OnInit, computed, effect, inject, signal } from '@angular/core';
import { firstValueFrom } from 'rxjs';
import { FormsModule } from '@angular/forms';
import {
  BadgeComponent,
  ColorVariant,
  ContextMenuComponent,
  ContextMenuItem,
  DrawerComponent,
  FilterItem,
  FilterStripComponent,
  I18nService,
  IconComponent,
  PaginationComponent,
  SelectOption,
  SharpButtonComponent,
  SharpSelectComponent,
  TableColumn,
  TableComponent,
  TranslatePipe,
  FilterFieldComponent,
  FilterToolbarComponent,
  FormActionsComponent,
  FormGridComponent,
  FormSectionComponent,
  PageHeaderComponent,
  SharpInputComponent,
  SharpToggleComponent,
  isSafeWorkingToken,
  isValidWorkingContextId,
  readWorkingContextSection,
  writeWorkingContextSection
} from '@shared';
import { DoctplErrorPipe, DoctplLabelPipe } from '../pipes/doctpl-label.pipe';
import { isUuid, maskId } from '../services/doctpl-display.util';
import {
  AuditLineageItem,
  PAPER_PRESETS,
  TEMPLATE_DESIGNER_MODES,
  TEMPLATE_SCOPE_LEVELS,
  TemplateScopeLevel,
  TemplateSummary,
} from '../models/doctpl.model';
import { DoctplRouteService } from '../services/doctpl-route.service';
import { DoctplService } from '../services/doctpl.service';
import { DoctplUiService } from '../services/doctpl-ui.service';

interface Prefs {
  order: string[];
  hidden: string[];
}

interface CreateForm {
  template_code: string;
  name: string;
  module_code: string;
  entity_type: string;
  designer_mode: string;
  paper_preset: string;
  scope_level: string;
  branch_id: string;
  lang: string;
}

interface CloneForm {
  name: string;
  target_scope: string;
  branch_id: string;
  lang: string;
}

const PREFS_KEY = 'openerp.doctpl.table.templates.prefs.v2';

/** DES-UI-S13-005 §5.4 — document-template registry working-context memory. */
interface DoctplTemplatesMemory {
  status?: string;
  scope?: string;
  module?: string;
}

const DOCTPL_TEMPLATE_STATUSES: readonly string[] = ['ALL', 'ACTIVE', 'ARCHIVED'];
const DOCTPL_TEMPLATE_SCOPES: readonly string[] = ['ALL', 'SYSTEM', 'TENANT', 'BRANCH'];
const DOCTPL_MODULE_PATTERN = /^[a-z0-9_-]{1,64}$/;

@Component({
  selector: 'app-doctpl-template-registry',
  standalone: true,
  imports: [
    CommonModule,
    FormsModule,
    TranslatePipe,
    DoctplLabelPipe,
    DoctplErrorPipe,
    BadgeComponent,
    DrawerComponent,
    FilterStripComponent,
    IconComponent,
    PaginationComponent,
    SharpButtonComponent,
    SharpSelectComponent,
      TableComponent,
    ContextMenuComponent,

    FilterFieldComponent,
    FilterToolbarComponent,
    PageHeaderComponent,
    FormActionsComponent,
    FormGridComponent,
    FormSectionComponent,
    SharpInputComponent,
    SharpToggleComponent
  ],
  templateUrl: './template-registry.component.html',
})
export class TemplateRegistryComponent implements OnInit {
  private api = inject(DoctplService);
  private nav = inject(DoctplRouteService);
  private ui = inject(DoctplUiService);
  private i18n = inject(I18nService);

  readonly columns: TableColumn[] = [
    { key: 'name', labelKey: 'doctpl.table.template', sortable: true, width: '30%' },
    { key: 'module_code', labelKey: 'doctpl.table.module', sortable: true, width: '10%' },
    { key: 'scope_level', labelKey: 'doctpl.table.scope', sortable: true, width: '10%' },
    { key: 'designer_mode', labelKey: 'doctpl.table.designerMode', width: '12%' },
    { key: 'active_version_number', labelKey: 'doctpl.table.version', width: '7%' },
    { key: 'version_status', labelKey: 'doctpl.table.status', sortable: true, width: '10%' },
    { key: 'updated_at', labelKey: 'doctpl.table.updatedAt', sortable: true, width: '12%' },
    { key: 'actions', labelKey: 'COMMON_ACTIONS', align: 'right', width: '14%' },
    { key: 'template_code', labelKey: 'doctpl.table.templateCode', sortable: true, width: '15%' },
    { key: 'paper_preset', labelKey: 'doctpl.table.paper', width: '7%' },
    { key: 'lang', labelKey: 'doctpl.table.lang', width: '5%' },
  ];

  readonly order = signal<string[]>(this.loadPrefs().order);
  readonly hidden = signal<string[]>(this.loadPrefs().hidden);
  readonly visibleColumns = computed(() => {
    const ordered = this.order().length ? this.order() : this.columns.map((column) => column.key);
    return ordered
      .map((key) => this.columns.find((column) => column.key === key))
      .filter((column): column is TableColumn => !!column && !this.hidden().includes(column.key));
  });

  readonly rows = signal<TemplateSummary[]>([]);
  readonly total = signal(0);
  readonly loading = signal(false);
  readonly error = signal('');

  readonly search = signal('');
  readonly statusFilter = signal('ALL');
  readonly scopeFilter = signal('ALL');
  readonly moduleFilter = signal('ALL');
  readonly page = signal(0);
  readonly size = signal(100);
  readonly sortField = signal('updated_at');
  readonly sortDirection = signal<'asc' | 'desc'>('desc');

  readonly statusOptions: SelectOption[] = [
    { value: 'ALL', labelKey: 'COMMON_ALL' },
    { value: 'ACTIVE', labelKey: 'doctpl.status.active' },
    { value: 'ARCHIVED', labelKey: 'doctpl.status.archived' },
  ];

  readonly scopeOptions: SelectOption[] = [
    { value: 'ALL', labelKey: 'COMMON_ALL' },
    ...TEMPLATE_SCOPE_LEVELS.map((scope) => ({ value: scope, labelKey: `enum.doctpl_scope.${scope}` })),
  ];

  readonly moduleOptions = computed<SelectOption[]>(() => {
    const modules = [...new Set(this.rows().map((row) => row.module_code).filter(Boolean))].sort();
    return [{ value: 'ALL', labelKey: 'COMMON_ALL' },
      ...modules.map((module) => ({ value: module, label: module }))];
  });

  readonly statusItems = computed<FilterItem<string>[]>(() => this.statusOptions.map((option) => ({
    id: option.value,
    labelKey: option.labelKey,
    count: option.value === 'ALL' ? this.rows().length : undefined,
  })));

  readonly scopeItems = computed<FilterItem<string>[]>(() => this.scopeOptions.map((option) => ({
    id: option.value,
    labelKey: option.labelKey,
  })));

  readonly pageSizeOptions = [20, 50, 100, 200];
  readonly pageSizeSelectOptions: SelectOption[] = this.pageSizeOptions.map((option) => ({ value: String(option), label: String(option) }));
  readonly columnOptions = this.columns.map((column) => ({ key: column.key, labelKey: column.labelKey }));
  readonly orderedColumnOptions = computed(() => {
    const keys = this.order().length ? this.order() : this.columns.map((column) => column.key);
    return keys
      .map((key) => this.columnOptions.find((column) => column.key === key))
      .filter((column): column is { key: string; labelKey: string } => !!column);
  });
  readonly totalPages = computed(() => this.size() > 0 ? Math.ceil(this.total() / this.size()) : 0);

  readonly drawer = computed(() => this.nav.query().get('drawer') ?? '');
  readonly createOpen = computed(() => this.drawer() === 'create');
  readonly cloneOpen = computed(() => this.drawer() === 'clone');
  readonly auditOpen = computed(() => this.drawer() === 'audit');
  readonly columnsOpen = computed(() => this.drawer() === 'columns');
  readonly detailOpen = computed(() => this.drawer() === 'detail');
  readonly detailRow = computed<TemplateSummary | null>(() => {
    const id = this.nav.query().get('templateId');
    return (id ? this.rows().find((row) => row.template_id === id) : null) ?? this.selected();
  });
  readonly creating = signal(false);
  readonly cloning = signal(false);
  readonly selected = signal<TemplateSummary | null>(null);
  readonly auditTab = signal('lineage');
  readonly auditItems = signal<AuditLineageItem[]>([]);
  readonly auditLoading = signal(false);
  readonly isMobile = signal(typeof window !== 'undefined' && window.innerWidth < 768);
  readonly mobileActionsOpen = signal(false);
  readonly mobileActions = signal<ContextMenuItem[]>([]);

  readonly createForm = signal<CreateForm>({
    template_code: '', name: '', module_code: 'custom', entity_type: 'custom_record',
    designer_mode: 'VISUAL_PRINT', paper_preset: 'A4', scope_level: 'TENANT',
    branch_id: '', lang: 'vi',
  });
  readonly cloneForm = signal<CloneForm>({
    name: '', target_scope: 'TENANT', branch_id: '', lang: 'vi',
  });

  readonly permissionManage = signal(true);
  readonly permissionApprove = signal(true);
  private lastLoadKey = '';

  constructor() {
    effect(() => {
      const path = this.nav.path();
      if (this.nav.normalizedPath().includes('/studio/')) {
        return;
      }
      this.applyRouteState(path);
      const key = this.stateKey();
      if (key !== this.lastLoadKey) {
        this.load();
      }
    });

    // Rehydrate drawers that are opened directly from a URL (F5/Back) once rows exist.
    effect(() => {
      const rows = this.rows();
      const drawer = this.drawer();
      const id = this.nav.query().get('templateId');
      if (!id || !rows.length) return;
      const row = rows.find((item) => item.template_id === id);
      if (!row) return;
      if (drawer === 'clone' && !this.cloneForm().name) {
        this.selected.set(row);
        this.cloneForm.set({
          name: this.i18n.t('doctpl.template.overrideName', { name: row.name }),
          target_scope: 'TENANT', branch_id: '', lang: row.lang,
        });
      }
      if (drawer === 'audit' && this.selected()?.template_id !== id) {
        this.selected.set(row);
        this.loadAudit(row, this.auditTab());
      }
    });
  }

  ngOnInit(): void {
    this.applyRouteState(this.nav.path());
    this.load();
  }

  private doctplIdentity(): { scope: 'doctpl'; tenantId: string; userId: string } | null {
    const tenantId = this.nav.tenantId();
    const userId = this.nav.userId();
    if (!isValidWorkingContextId(tenantId) || !isValidWorkingContextId(userId)) {
      return null;
    }
    return { scope: 'doctpl', tenantId, userId };
  }

  private sanitizeTemplatesMemory(raw: unknown): DoctplTemplatesMemory | null {
    if (!raw || typeof raw !== 'object' || Array.isArray(raw)) {
      return null;
    }
    const record = raw as Record<string, unknown>;
    const result: DoctplTemplatesMemory = {};
    const status = record['status'];
    if (typeof status === 'string' && DOCTPL_TEMPLATE_STATUSES.includes(status) && status !== 'ALL') {
      result.status = status;
    }
    const scope = record['scope'];
    if (typeof scope === 'string' && DOCTPL_TEMPLATE_SCOPES.includes(scope) && scope !== 'ALL') {
      result.scope = scope;
    }
    const module = record['module'];
    if (typeof module === 'string' && module !== 'ALL' && DOCTPL_MODULE_PATTERN.test(module)) {
      result.module = module;
    }
    return result;
  }

  private readTemplatesMemory(): DoctplTemplatesMemory {
    const identity = this.doctplIdentity();
    if (!identity) {
      return {};
    }
    return readWorkingContextSection(
      identity,
      'templates',
      (raw) => this.sanitizeTemplatesMemory(raw),
    ) ?? {};
  }

  private updateTemplatesMemory(mutator: (state: DoctplTemplatesMemory) => DoctplTemplatesMemory): void {
    const identity = this.doctplIdentity();
    if (!identity) {
      return;
    }
    const current = this.readTemplatesMemory();
    const next = this.sanitizeTemplatesMemory(mutator({ ...current })) ?? {};
    writeWorkingContextSection(identity, 'templates', next, (raw) => this.sanitizeTemplatesMemory(raw));
  }

  private writeTemplatesMemory(patch: Partial<DoctplTemplatesMemory>): void {
    this.updateTemplatesMemory((state) => ({ ...state, ...patch }));
  }

  private clearTemplatesMemory(field: keyof DoctplTemplatesMemory): void {
    this.updateTemplatesMemory((state) => {
      delete state[field];
      return state;
    });
  }

  private stateKey(): string {
    return JSON.stringify({
      q: this.search(),
      status: this.statusFilter(),
      scope: this.scopeFilter(),
      module: this.moduleFilter(),
      page: this.page(),
      size: this.size(),
      sort: this.sortField(),
      dir: this.sortDirection(),
    });
  }

  private applyRouteState(path: string): void {
    const query = new URLSearchParams(path.includes('?') ? path.slice(path.indexOf('?') + 1) : '');
    const auditTab = query.get('auditTab');
    if (auditTab && this.auditTab() !== auditTab) this.auditTab.set(auditTab);
    if (this.drawer() === 'clone' && !this.cloneForm().name) {
      const id = query.get('templateId');
      const row = this.rows().find((item) => item.template_id === id);
      if (row) {
        this.selected.set(row);
        this.cloneForm.set({
          name: this.i18n.t('doctpl.template.overrideName', { name: row.name }),
          target_scope: 'TENANT', branch_id: '', lang: row.lang,
        });
      }
    }
    const search = query.get('q') ?? '';
    if (this.search() !== search) this.search.set(search);
    const hasStatus = query.has('status');
    const hasScope = query.has('scope');
    const hasModule = query.has('module');
    const memory = this.readTemplatesMemory();

    const urlStatusRaw = query.get('status') ?? '';
    const urlStatus = DOCTPL_TEMPLATE_STATUSES.includes(urlStatusRaw) ? urlStatusRaw : 'ALL';
    const urlScopeRaw = query.get('scope') ?? '';
    const urlScope = DOCTPL_TEMPLATE_SCOPES.includes(urlScopeRaw) ? urlScopeRaw : 'ALL';
    const urlModuleRaw = query.get('module') ?? '';
    const urlModule = urlModuleRaw === 'ALL' || DOCTPL_MODULE_PATTERN.test(urlModuleRaw)
      ? urlModuleRaw
      : 'ALL';

    const status = hasStatus ? urlStatus : (memory.status ?? 'ALL');
    const scope = hasScope ? urlScope : (memory.scope ?? 'ALL');
    const module = hasModule ? urlModule : (memory.module ?? 'ALL');
    if (this.statusFilter() !== status) this.statusFilter.set(status);
    if (this.scopeFilter() !== scope) this.scopeFilter.set(scope);
    if (this.moduleFilter() !== module) this.moduleFilter.set(module);

    const page = Number(query.get('page') ?? 0) || 0;
    if (this.page() !== page) this.page.set(page);
    const size = Number(query.get('size') ?? 100) || 100;
    if (this.size() !== size) this.size.set(size);
    const sortField = query.get('sort') ?? query.get('sortField') ?? 'updated_at';
    if (this.sortField() !== sortField) this.sortField.set(sortField);
    const sortDir = (query.get('dir') ?? query.get('sortDir') ?? 'desc') as 'asc' | 'desc';
    if (this.sortDirection() !== sortDir) this.sortDirection.set(sortDir);

    const hydratePatch: Record<string, string> = {};
    if (!hasStatus && status !== 'ALL') hydratePatch['status'] = status;
    if (!hasScope && scope !== 'ALL') hydratePatch['scope'] = scope;
    if (!hasModule && module !== 'ALL') hydratePatch['module'] = module;
    if (Object.keys(hydratePatch).length) {
      this.patchQuery(hydratePatch, { history: 'replace' });
      return;
    }

    if (hasStatus) {
      if (urlStatus !== 'ALL') this.writeTemplatesMemory({ status: urlStatus });
      else this.clearTemplatesMemory('status');
    }
    if (hasScope) {
      if (urlScope !== 'ALL') this.writeTemplatesMemory({ scope: urlScope });
      else this.clearTemplatesMemory('scope');
    }
    if (hasModule) {
      if (urlModule !== 'ALL' && DOCTPL_MODULE_PATTERN.test(urlModule)) this.writeTemplatesMemory({ module: urlModule });
      else this.clearTemplatesMemory('module');
    }
  }

  patchQuery(
    patch: Record<string, string | number | null>,
    options?: { history?: 'push' | 'replace' },
  ): void {
    this.nav.patchQuery(patch, '/templates', options);
  }

  load(): void {
    this.lastLoadKey = this.stateKey();
    this.loading.set(true);
    this.error.set('');
    this.api.listTemplates({
      q: this.search(),
      status: this.statusFilter() === 'ALL' ? '' : this.statusFilter(),
      scope_level: this.scopeFilter() === 'ALL' ? '' : this.scopeFilter(),
      module: this.moduleFilter() === 'ALL' ? '' : this.moduleFilter(),
      page: this.page(),
      size: this.size(),
    }).subscribe({
      next: (response) => {
        this.loading.set(false);
        const data = response.data;
        let items = data?.items ?? [];
        items = this.sortRows(items);
        this.rows.set(items);
        this.total.set(data?.total_items ?? items.length);
        const activeModule = this.moduleFilter();
        if (activeModule !== 'ALL' && items.length) {
          const known = new Set(items.map((item) => item.module_code).filter(Boolean));
          if (!known.has(activeModule)) {
            this.moduleFilter.set('ALL');
            this.clearTemplatesMemory('module');
            this.patchQuery({ module: null, page: 0 }, { history: 'replace' });
          }
        }
      },
      error: (error) => {
        this.loading.set(false);
        this.error.set(error?.code ?? 'doctpl.error.load');
        this.ui.error(error?.code ?? 'doctpl.error.load');
      },
    });
  }

  private sortRows(items: TemplateSummary[]): TemplateSummary[] {
    const field = this.sortField();
    const direction = this.sortDirection();
    return [...items].sort((left, right) => {
      const a = (left as unknown as Record<string, unknown>)[field];
      const b = (right as unknown as Record<string, unknown>)[field];
      const compare = String(a ?? '').localeCompare(String(b ?? ''), undefined, { numeric: true });
      return direction === 'asc' ? compare : -compare;
    });
  }

  onSort(change: { field: string; direction: 'asc' | 'desc' }): void {
    this.sortField.set(change.field);
    this.sortDirection.set(change.direction);
    this.patchQuery({ sort: change.field, dir: change.direction });
    this.load();
  }

  onSearch(value: string): void {
    this.search.set(value);
    this.page.set(0);
    this.patchQuery({ q: value, page: 0 });
    this.load();
  }

  onStatus(value: string): void {
    if (!DOCTPL_TEMPLATE_STATUSES.includes(value)) {
      value = 'ALL';
    }
    this.statusFilter.set(value);
    this.page.set(0);
    if (value === 'ALL') this.clearTemplatesMemory('status');
    else this.writeTemplatesMemory({ status: value });
    this.patchQuery({ status: value === 'ALL' ? '' : value, page: 0 });
    this.load();
  }

  onScope(value: string): void {
    if (!DOCTPL_TEMPLATE_SCOPES.includes(value)) {
      value = 'ALL';
    }
    this.scopeFilter.set(value);
    this.page.set(0);
    if (value === 'ALL') this.clearTemplatesMemory('scope');
    else this.writeTemplatesMemory({ scope: value });
    this.patchQuery({ scope: value === 'ALL' ? '' : value, page: 0 });
    this.load();
  }

  onModule(value: string): void {
    const valid = value === 'ALL' || DOCTPL_MODULE_PATTERN.test(value);
    if (!valid) {
      value = 'ALL';
    }
    this.moduleFilter.set(value);
    this.page.set(0);
    if (value === 'ALL') this.clearTemplatesMemory('module');
    else this.writeTemplatesMemory({ module: value });
    this.patchQuery({ module: value === 'ALL' ? '' : value, page: 0 });
    this.load();
  }

  onPage(page: number): void {
    this.page.set(page);
    this.patchQuery({ page });
    this.load();
  }

  onSize(size: number): void {
    this.size.set(size);
    this.page.set(0);
    this.patchQuery({ size, page: 0 });
    this.load();
  }

  onColumnOrder(order: string[]): void {
    this.order.set(order);
    this.persistPrefs();
  }

  onColumnHidden(hidden: string[]): void {
    this.hidden.set(hidden);
    this.persistPrefs();
  }

  private persistPrefs(): void {
    const prefs: Prefs = { order: this.order(), hidden: this.hidden() };
    localStorage.setItem(PREFS_KEY, JSON.stringify(prefs));
  }

  private loadPrefs(): Prefs {
    try {
      const raw = localStorage.getItem(PREFS_KEY);
      if (!raw) {
        return { order: [], hidden: this.defaultHidden() };
      }
      const parsed = JSON.parse(raw) as Prefs;
      return { order: parsed.order ?? [], hidden: parsed.hidden ?? [] };
    } catch {
      return { order: [], hidden: [] };
    }
  }

  private defaultHidden(): string[] {
    const base = ['template_code', 'paper_preset', 'lang'];
    if (typeof window !== 'undefined' && window.innerWidth < 768) {
      return [...base, 'module_code', 'designer_mode', 'active_version_number', 'updated_at'];
    }
    return base;
  }

  openStudio(row: TemplateSummary, preview = false): void {
    const query = preview ? '?studioTab=design&preview=1' : '';
    this.nav.navigate(`/studio/${row.template_id}${query}`);
  }

  openCreate(): void {
    this.createForm.set({
      template_code: '', name: '', module_code: 'custom', entity_type: 'custom_record',
      designer_mode: 'VISUAL_PRINT', paper_preset: 'A4', scope_level: 'TENANT',
      branch_id: '', lang: 'vi',
    });
    this.nav.patchQuery({ drawer: 'create', templateId: null });
  }

  openDetail(row: TemplateSummary): void {
    this.selected.set(row);
    this.nav.patchQuery({ drawer: 'detail', templateId: row.template_id });
  }

  openColumns(): void {
    this.nav.patchQuery({ drawer: 'columns', templateId: null });
  }

  closeDrawer(): void {
    const closingAudit = this.drawer() === 'audit';
    this.nav.patchQuery({
      drawer: null,
      templateId: null,
      ...(closingAudit ? { auditTab: null } : {}),
    });
    if (closingAudit) this.auditTab.set('lineage');
  }

  toggleColumn(key: string): void {
    const hidden = this.hidden();
    this.onColumnHidden(hidden.includes(key) ? hidden.filter((item) => item !== key) : [...hidden, key]);
  }

  moveColumn(key: string, delta: number): void {
    const keys = this.orderedColumnOptions().map((column) => column.key);
    const index = keys.indexOf(key);
    const target = index + delta;
    if (index < 0 || target < 0 || target >= keys.length) return;
    const next = [...keys];
    [next[index], next[target]] = [next[target], next[index]];
    this.onColumnOrder(next);
  }

  resetColumns(): void {
    this.onColumnOrder([]);
    this.onColumnHidden(this.defaultHidden());
  }

  patchCreate(patch: Partial<CreateForm>): void {
    this.createForm.update((form) => ({ ...form, ...patch }));
  }

  saveCreate(): void {
    const form = this.createForm();
    if (!form.template_code.trim() || !form.name.trim()) {
      this.ui.error('doctpl.error.required');
      return;
    }
    if (form.scope_level === 'BRANCH' && !form.branch_id.trim()) {
      this.ui.error('doctpl.error.branchRequired');
      return;
    }
    this.creating.set(true);
    this.api.createTemplate({
      template_code: form.template_code.trim().toUpperCase(),
      name: form.name.trim(),
      module_code: form.module_code.trim() || 'custom',
      entity_type: form.entity_type.trim() || 'custom_record',
      designer_mode: form.designer_mode,
      paper_preset: form.paper_preset,
      scope_level: form.scope_level,
      branch_id: form.branch_id || null,
      lang: form.lang || 'vi',
    }).subscribe({
      next: (response) => {
        this.creating.set(false);
        this.closeDrawer();
        this.ui.success('doctpl.toast.saved');
        this.load();
        const id = response.data?.summary?.template_id;
        if (id) this.openStudio(response.data!.summary);
      },
      error: (error) => {
        this.creating.set(false);
        this.ui.error(error?.code ?? 'doctpl.error.save');
      },
    });
  }

  openClone(row: TemplateSummary): void {
    this.selected.set(row);
    this.cloneForm.set({
      name: this.i18n.t('doctpl.template.overrideName', { name: row.name }),
      target_scope: 'TENANT',
      branch_id: '',
      lang: row.lang,
    });
    this.nav.patchQuery({ drawer: 'clone', templateId: row.template_id });
  }

  patchClone(patch: Partial<CloneForm>): void {
    this.cloneForm.update((form) => ({ ...form, ...patch }));
  }

  saveClone(): void {
    const row = this.selected();
    if (!row) return;
    const form = this.cloneForm();
    if (form.target_scope === 'BRANCH' && !form.branch_id.trim()) {
      this.ui.error('doctpl.error.branchRequired');
      return;
    }
    this.cloning.set(true);
    this.api.cloneOverride(row.template_id, {
      target_scope: form.target_scope,
      branch_id: form.branch_id || null,
      lang: form.lang,
      name: form.name,
    }).subscribe({
      next: (response) => {
        this.cloning.set(false);
        this.closeDrawer();
        this.ui.success('doctpl.toast.cloned');
        this.load();
        if (response.data?.summary) this.openStudio(response.data.summary);
      },
      error: (error) => {
        this.cloning.set(false);
        this.ui.error(error?.code ?? 'doctpl.error.save');
      },
    });
  }

  submitForApproval(row: TemplateSummary): void {
    if (!row.active_version_id) return;
    this.api.submitVersion(row.template_id, row.active_version_id).subscribe({
      next: () => {
        this.ui.success('doctpl.toast.submitted');
        this.load();
      },
      error: (error) => this.ui.error(error?.code ?? 'doctpl.error.save'),
    });
  }

  approve(row: TemplateSummary): void {
    if (!row.active_version_id) return;
    this.api.decideVersion(row.active_version_id, 'APPROVE').subscribe({
      next: () => {
        this.ui.success('doctpl.toast.approved');
        this.load();
      },
      error: (error) => this.ui.error(error?.code ?? 'doctpl.error.save'),
    });
  }

  archive(row: TemplateSummary): void {
    const reason = this.i18n.t('doctpl.archive.reason', { code: row.template_code });
    this.api.archiveTemplate(row.template_id, reason).subscribe({
      next: () => {
        this.ui.success('doctpl.toast.archived');
        this.load();
      },
      error: (error) => this.ui.error(error?.code ?? 'doctpl.error.save'),
    });
  }

  openAudit(row: TemplateSummary): void {
    this.selected.set(row);
    this.auditTab.set('lineage');
    this.nav.patchQuery({ drawer: 'audit', templateId: row.template_id, auditTab: 'lineage' });
    this.loadAudit(row, 'lineage');
  }

  setAuditTab(tab: string): void {
    const row = this.selected();
    if (!row) return;
    this.auditTab.set(tab);
    this.nav.patchQuery({ auditTab: tab });
    this.loadAudit(row, tab);
  }

  private loadAudit(row: TemplateSummary, tab: string): void {
    void this.loadAllAudit(row, tab);
  }

  /** Pages through the audit feed instead of a fixed first page of 100. */
  private async loadAllAudit(row: TemplateSummary, tab: string): Promise<void> {
    this.auditLoading.set(true);
    const pageSize = 100;
    const items: AuditLineageItem[] = [];
    let page = 0;
    try {
      while (true) {
        const response = await firstValueFrom(this.api.auditLineage({ template_id: row.template_id, tab, page, size: pageSize }));
        const batch = response.data?.items ?? [];
        items.push(...batch);
        const totalPages = response.data?.total_pages ?? 0;
        if (!batch.length || batch.length < pageSize || (totalPages > 0 && page + 1 >= totalPages)) {
          break;
        }
        page += 1;
      }
      this.auditItems.set(items);
    } catch {
      this.auditItems.set([]);
    } finally {
      this.auditLoading.set(false);
    }
  }

  contextItems = (row: TemplateSummary): ContextMenuItem[] => {
    const items: ContextMenuItem[] = [
      { id: 'doctpl-templates-context-open', labelKey: 'doctpl.context.openStudio', icon: 'edit-2', action: () => this.openStudio(row) },
      { id: 'doctpl-templates-context-preview', labelKey: 'doctpl.context.preview', icon: 'eye', action: () => this.openStudio(row, true) },
      { id: 'doctpl-templates-context-clone', labelKey: 'doctpl.context.clone', icon: 'copy', action: () => this.openClone(row) },
      { id: 'doctpl-templates-context-audit', labelKey: 'doctpl.context.audit', icon: 'shield', action: () => this.openAudit(row) },
      { id: 'doctpl-templates-context-filter', labelKey: 'doctpl.context.filterByCell', icon: 'filter', action: () => this.onSearch(row.template_code) },
      { id: 'doctpl-templates-context-columns', labelKey: 'doctpl.context.configureColumns', icon: 'columns', action: () => this.openColumns() },
    ];
    if (row.version_status === 'DRAFT' || row.version_status === 'REJECTED') {
      items.push({ id: 'doctpl-templates-context-submit', labelKey: 'doctpl.context.submit', icon: 'send', action: () => this.submitForApproval(row) });
    }
    if (row.version_status === 'PENDING_APPROVAL') {
      items.push({ id: 'doctpl-templates-context-approve', labelKey: 'doctpl.context.approve', icon: 'check-circle', action: () => this.approve(row) });
    }
    items.push({ id: 'doctpl-templates-context-archive', labelKey: 'doctpl.context.archive', icon: 'archive', danger: true, action: () => this.archive(row) });
    return items;
  };

  rowActions(row: TemplateSummary): void {
    if (this.isMobile()) {
      this.mobileActions.set(this.contextItems(row));
      this.mobileActionsOpen.set(true);
      return;
    }
    this.openDetail(row);
  }

  runMobileAction(item: ContextMenuItem): void {
    this.mobileActionsOpen.set(false);
    item.action();
  }

  statusVariant(status: string | null | undefined): ColorVariant {
    switch (status) {
      case 'PUBLISHED':
        return ColorVariant.SUCCESS;
      case 'PENDING_APPROVAL':
        return ColorVariant.WARNING;
      case 'REJECTED':
        return ColorVariant.DANGER;
      default:
        return ColorVariant.DEFAULT;
    }
  }

  scopeVariant(scope: TemplateScopeLevel): ColorVariant {
    switch (scope) {
      case 'SYSTEM':
        return ColorVariant.INFO;
      case 'BRANCH':
        return ColorVariant.WARNING;
      default:
        return ColorVariant.DEFAULT;
    }
  }

  formatDate(value: string | null | undefined): string {
    if (!value) return this.i18n.t('doctpl.common.none');
    const date = new Date(value);
    return Number.isNaN(date.getTime()) ? String(value) : date.toLocaleString();
  }

  cellValue(row: TemplateSummary, key: string): string {
    const value = (row as unknown as Record<string, unknown>)[key];
    if (value == null || value === '') return this.i18n.t('doctpl.common.none');
    if (key === 'updated_at') return this.formatDate(String(value));
    return String(value);
  }

  readonly paperOptions: SelectOption[] = PAPER_PRESETS.map((preset) => ({
    value: preset, labelKey: `enum.doctpl_paper.${preset}`,
  }));

  readonly designerModeOptions: SelectOption[] = TEMPLATE_DESIGNER_MODES.map((mode) => ({
    value: mode, labelKey: `enum.doctpl_designer.${mode}`,
  }));

  readonly templateScopeOptions: SelectOption[] = TEMPLATE_SCOPE_LEVELS
    .filter((scope) => scope !== 'SYSTEM')
    .map((scope) => ({ value: scope, labelKey: `enum.doctpl_scope.${scope}` }));

  readonly langOptions: SelectOption[] = [
    { value: 'vi', labelKey: 'enum.doctpl_lang.VI' },
    { value: 'en', labelKey: 'enum.doctpl_lang.EN' },
  ];

  maskedTemplateId(row: TemplateSummary): string {
    return maskId(row.template_id);
  }

  /** Audit actors are UUIDs today; show the neutral fallback and mask the tooltip. */
  auditActorLabel(value: string): string {
    return isUuid(value) ? this.i18n.t('doctpl.common.none') : value;
  }

  auditActorTitle(value: string): string {
    return isUuid(value) ? maskId(value) : value;
  }

  copyAuditActor(value: string): void {
    void this.ui.copy(value, 'doctpl.toast.copyTechnical');
  }

  copyTechnicalId(row: TemplateSummary): void {
    void this.ui.copy(row.template_id, 'doctpl.toast.copied');
  }

  auditEventLabel(value: string): string {
    const key = `doctpl.audit.event.${value}`;
    return this.i18n.t(key) === key ? this.i18n.t('doctpl.audit.event.OTHER') : this.i18n.t(key);
  }
}
