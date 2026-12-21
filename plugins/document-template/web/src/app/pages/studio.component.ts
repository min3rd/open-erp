import { CommonModule } from '@angular/common';
import { Component, Input, OnInit, computed, effect, inject, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { firstValueFrom } from 'rxjs';
import {
  BadgeComponent,
  ColorVariant,
  FormActionsComponent,
  FormGridComponent,
  FormSectionComponent,
  I18nService,
  IconComponent,
  PageHeaderComponent,
  SelectOption,
  SharpButtonComponent,
  SharpInputComponent,
  SharpSelectComponent,
  SharpTextareaComponent,
  SharpToggleComponent,
  TableColumn,
  TableComponent,
  TranslatePipe
} from '@shared';
import {
  DataSourcePreview,
  Diagnostic,
  EmailTemplateConfig,
  MergeDataSourceDescriptor,
  MergeFieldDescriptor,
  MergeFieldGroup,
  MergeFieldTree,
  PAPER_DIMENSIONS,
  PaperPreset,
  RuntimeParamBinding,
  TemplateDetail,
  TemplateSummary,
  TemplateVersion,
  VisualBand,
  VisualElement,
  VisualElementType,
  VisualLayout,
  VisualPageConfig,
} from '../models/doctpl.model';
import { DoctplErrorPipe, DoctplLabelPipe } from '../pipes/doctpl-label.pipe';
import { DoctplRouteService } from '../services/doctpl-route.service';
import { DoctplService } from '../services/doctpl.service';
import { DoctplUiService } from '../services/doctpl-ui.service';
import { maskId, safeIdPart } from '../services/doctpl-display.util';
import { VisualCanvasComponent } from '../components/visual-canvas.component';
import { PreviewRendererComponent } from '../components/preview-renderer.component';
import { SourceEditorComponent } from '../studio/source-editor.component';

type StudioTab = 'design' | 'sources' | 'email' | 'params';

interface PaletteItem {
  type: VisualElementType;
  icon: string;
  labelKey: string;
}

@Component({
  selector: 'app-doctpl-studio',
  standalone: true,
  imports: [
    CommonModule,
    FormsModule,
    TranslatePipe,
    DoctplLabelPipe,
    DoctplErrorPipe,
    BadgeComponent,
    IconComponent,
    FormActionsComponent,
    FormGridComponent,
    FormSectionComponent,
    PageHeaderComponent,
    SharpButtonComponent,
    SharpInputComponent,
    SharpSelectComponent,
    SharpTextareaComponent,
    SharpToggleComponent,
    TableComponent,
    VisualCanvasComponent,
    PreviewRendererComponent,
    SourceEditorComponent,
  ],
  templateUrl: './studio.component.html',
})
export class StudioComponent implements OnInit {
  private api = inject(DoctplService);
  private nav = inject(DoctplRouteService);
  private i18n = inject(I18nService);
  readonly ui = inject(DoctplUiService);

  @Input() templateId = '';
  @Input() isMobile = false;

  readonly detail = signal<TemplateDetail | null>(null);
  readonly summary = computed<TemplateSummary | null>(() => this.detail()?.summary ?? null);
  readonly versions = computed<TemplateVersion[]>(() => this.detail()?.versions ?? []);
  readonly selectedVersionId = signal('');
  readonly version = computed<TemplateVersion | null>(() =>
    this.versions().find((item) => item.version_id === this.selectedVersionId())
    ?? this.versions()[0] ?? null);
  readonly versionStatus = computed(() => this.version()?.version_status ?? 'DRAFT');

  readonly studioTab = signal<StudioTab>('design');
  readonly sources = signal<MergeDataSourceDescriptor[]>([]);
  readonly mergeTree = signal<MergeFieldTree | null>(null);
  readonly layout = signal<VisualLayout | null>(null);
  readonly paperConfig = signal<VisualPageConfig | null>(null);
  readonly emailConfig = signal<EmailTemplateConfig>({ subject: '', bodyHtml: '' });
  readonly selectedElementId = signal<string | null>(null);
  readonly selectedSourceKey = signal('');
  readonly sourceTab = signal<'fields' | 'join' | 'limits' | 'errors'>('fields');
  readonly sourceSearch = signal('');
  readonly fieldSearch = signal('');
  readonly dirty = signal(false);
  readonly saving = signal(false);
  readonly validating = signal(false);
  readonly submitting = signal(false);
  readonly uploading = signal(false);
  readonly loading = signal(false);
  readonly error = signal('');
  readonly diagnostics = signal<Diagnostic[]>([]);
  readonly previewContext = signal<Record<string, unknown>>({});
  readonly previewLoading = signal(false);
  readonly previewZoom = signal(40);
  readonly canvasZoom = signal(50);
  readonly previewRecordId = signal('');
  readonly uploadingName = signal('');
  readonly params = signal<RuntimeParamBinding[]>([]);

  readonly drawerOpen = signal(false);
  readonly drawerStep = signal(1);
  readonly sourceEditorSource = signal<MergeDataSourceDescriptor | null>(null);
  readonly leftPanel = signal<'blocks' | 'data'>('blocks');
  readonly rightPanel = signal<'preview' | 'properties'>('preview');
  readonly leftOpen = signal(true);
  readonly rightOpen = signal(true);
  readonly focusMode = computed(() => !this.leftOpen() && !this.rightOpen());
  private zoomBeforeFocus: number | null = null;

  readonly palette: PaletteItem[] = [
    { type: 'TEXT', icon: 'type', labelKey: 'doctpl.palette.text' },
    { type: 'FIELD', icon: 'hash', labelKey: 'doctpl.palette.field' },
    { type: 'TABLE', icon: 'table', labelKey: 'doctpl.palette.table' },
    { type: 'IMAGE', icon: 'image', labelKey: 'doctpl.palette.image' },
    { type: 'SIGNATURE', icon: 'edit-3', labelKey: 'doctpl.palette.signature' },
    { type: 'BARCODE', icon: 'grid', labelKey: 'doctpl.palette.barcode' },
    { type: 'LINE', icon: 'minus', labelKey: 'doctpl.palette.line' },
    { type: 'PAGE_BREAK', icon: 'corner-up-right', labelKey: 'doctpl.palette.pageBreak' },
  ];

  readonly sourceTabs: Array<{ id: 'fields' | 'join' | 'limits' | 'errors'; labelKey: string }> = [
    { id: 'fields', labelKey: 'doctpl.sources.tabFields' },
    { id: 'join', labelKey: 'doctpl.sources.tabJoin' },
    { id: 'limits', labelKey: 'doctpl.sources.tabLimits' },
    { id: 'errors', labelKey: 'doctpl.sources.tabErrors' },
  ];

  readonly sourceColumns: TableColumn[] = [
    { key: 'field_path', labelKey: 'doctpl.sources.fieldPath', sortable: false },
    { key: 'alias', labelKey: 'doctpl.sources.alias' },
    { key: 'field_type', labelKey: 'doctpl.sources.type' },
    { key: 'sensitivity', labelKey: 'doctpl.sources.sensitivity' },
    { key: 'formatter', labelKey: 'doctpl.sources.formatter' },
    { key: 'actions', labelKey: 'COMMON_ACTIONS', align: 'right' },
  ];

  readonly paperOptions: SelectOption[] = (Object.keys(PAPER_DIMENSIONS) as PaperPreset[]).map((preset) => ({
    value: preset, labelKey: `enum.doctpl_paper.${preset}`,
  }));

  readonly zoomOptions = [40, 50, 60, 75, 100, 125, 150];
  readonly alignOptions: SelectOption[] = [
    { value: 'left', labelKey: 'doctpl.align.left' },
    { value: 'center', labelKey: 'doctpl.align.center' },
    { value: 'right', labelKey: 'doctpl.align.right' }
  ];
  readonly zoomSelectOptions = computed<SelectOption[]>(() =>
    this.zoomOptions.map((zoom) => ({ value: String(zoom), label: `${zoom}%` }))
  );
  readonly versionSelectOptions = computed<SelectOption[]>(() =>
    this.versions().map((item) => ({
      value: item.version_id,
      label: `v${item.version_number} · ${this.i18n.t('enum.doctpl_status.' + item.version_status)}`
    }))
  );

  readonly selectedSource = computed<MergeDataSourceDescriptor | null>(() =>
    this.sources().find((source) => source.source_key === this.selectedSourceKey()) ?? this.sources()[0] ?? null);

  readonly fieldGroups = computed<MergeFieldGroup[]>(() => this.mergeTree()?.sources ?? []);

  readonly filteredGroups = computed<MergeFieldGroup[]>(() => {
    const term = this.fieldSearch().trim().toLowerCase();
    if (!term) return this.fieldGroups();
    return this.fieldGroups()
      .map((group) => ({
        ...group,
        fields: group.fields.filter((field) =>
          field.alias.toLowerCase().includes(term)
          || field.field_path.toLowerCase().includes(term)
          || group.source_key.toLowerCase().includes(term)),
      }))
      .filter((group) => group.fields.length > 0);
  });

  readonly selectedSourceFields = computed(() => {
    const source = this.selectedSource();
    if (!source) return [];
    const term = this.sourceSearch().trim().toLowerCase();
    return source.field_schema.filter((field) =>
      !term || field.alias.toLowerCase().includes(term) || field.field_path.toLowerCase().includes(term));
  });

  readonly selectedElement = computed<VisualElement | null>(() => {
    const id = this.selectedElementId();
    if (!id || !this.layout()) return null;
    for (const band of this.layout()!.bands) {
      const found = band.elements.find((element) => element.id === id);
      if (found) return found;
    }
    return null;
  });

  readonly layerBands = computed(() => (this.layout()?.bands ?? []).map((band) => ({
    ...band,
    labelKey: `doctpl.canvas.${band.type.toLowerCase()}`,
  })));

  readonly sourceDiagnostics = computed(() => {
    const key = this.selectedSourceKey();
    return this.diagnostics().filter((item) => !key || item.source_key === key);
  });

  readonly capabilities = computed(() => this.detail()?.capabilities ?? []);

  constructor() {
    effect(() => {
      const path = this.nav.path();
      if (this.nav.normalizedPath().includes('/studio/')) {
        this.applyQuery(path);
      }
    });
  }

  ngOnInit(): void {
    this.applyQuery(this.nav.path());
    this.load();
  }

  ngOnChanges(): void {
    if (this.templateId) {
      this.load();
    }
  }

  private applyQuery(path: string): void {
    const query = new URLSearchParams(path.includes('?') ? path.slice(path.indexOf('?') + 1) : '');
    const tab = (query.get('studioTab') as StudioTab) || 'design';
    if (['design', 'sources', 'email', 'params'].includes(tab) && this.studioTab() !== tab) {
      this.studioTab.set(tab);
    }
    const left = query.get('left') !== '0';
    if (this.leftOpen() !== left) this.leftOpen.set(left);
    const right = query.get('right') !== '0';
    if (this.rightOpen() !== right) this.rightOpen.set(right);
    const leftPanel = query.get('leftPanel');
    if ((leftPanel === 'blocks' || leftPanel === 'data') && this.leftPanel() !== leftPanel) {
      this.leftPanel.set(leftPanel);
    }
    const rightPanel = query.get('rightPanel');
    if ((rightPanel === 'preview' || rightPanel === 'properties') && this.rightPanel() !== rightPanel) {
      this.rightPanel.set(rightPanel);
    }
    const sourceKey = query.get('sourceKey') ?? '';
    if (this.selectedSourceKey() !== sourceKey) {
      this.selectedSourceKey.set(sourceKey);
    }
    const sourceTab = (query.get('sourceTab') as 'fields' | 'join' | 'limits' | 'errors') || 'fields';
    if (this.sourceTab() !== sourceTab) {
      this.sourceTab.set(sourceTab);
    }
    const drawer = query.get('drawer') === 'source-editor';
    if (this.drawerOpen() !== drawer) {
      this.drawerOpen.set(drawer);
    }
    const step = Number(query.get('step') ?? 1) || 1;
    if (this.drawerStep() !== step) {
      this.drawerStep.set(step);
    }
    if (drawer && step >= 2) {
      const source = this.sources().find((item) => item.source_key === sourceKey);
      if (source && this.sourceEditorSource()?.source_key !== source.source_key) {
        this.sourceEditorSource.set(source);
      }
    } else if (drawer) {
      this.sourceEditorSource.set(null);
    }
    const zoom = Number(query.get('zoom') ?? 40) || 40;
    if (this.previewZoom() !== zoom) {
      this.previewZoom.set(zoom);
    }
    const recordId = query.get('previewRecordId') ?? '';
    if (this.previewRecordId() !== recordId) {
      this.previewRecordId.set(recordId);
    }
    const versionId = query.get('versionId') ?? '';
    if (versionId && this.selectedVersionId() !== versionId) {
      this.selectedVersionId.set(versionId);
      this.loadVersion(versionId);
    }
  }

  load(): void {
    if (!this.templateId) return;
    this.loading.set(true);
    this.api.getTemplate(this.templateId).subscribe({
      next: (response) => {
        this.loading.set(false);
        const detail = response.data;
        if (!detail) return;
        this.detail.set(detail);
        const queryVersion = this.nav.get('versionId');
        const versionId = queryVersion
          || detail.summary.active_version_id
          || detail.versions[0]?.version_id
          || '';
        this.selectedVersionId.set(versionId);
        this.loadVersion(versionId);
      },
      error: (error) => {
        this.loading.set(false);
        this.error.set(error?.code ?? 'doctpl.error.load');
        this.ui.error(error?.code ?? 'doctpl.error.load');
      },
    });
  }

  loadVersion(versionId: string): void {
    const version = this.versions().find((item) => item.version_id === versionId)
      ?? this.versions()[0]
      ?? null;
    if (!version) return;
    this.layout.set(version.visual_layout ?? this.defaultLayout(version));
    this.paperConfig.set(version.paper_config ?? this.layout()?.page ?? null);
    this.emailConfig.set({
      subject: version.email_template_config?.subject
        ?? this.i18n.t('doctpl.email.defaultSubject'),
      bodyHtml: version.email_template_config?.bodyHtml
        ?? this.i18n.t('doctpl.email.defaultBody'),
    });
    this.dirty.set(false);
    this.selectedElementId.set(null);
    this.loadSources(versionId);
  }

  private loadSources(versionId: string): void {
    this.api.listDataSources(this.templateId, versionId).subscribe({
      next: (response) => {
        const sources = response.data?.items ?? [];
        this.sources.set(sources);
        if (!this.selectedSourceKey() && sources.length) {
          this.selectedSourceKey.set(sources[0].source_key);
        }
        this.restoreSourceEditor(sources);
        this.loadMergeFields(versionId);
        this.loadPreview();
      },
      error: (error) => this.ui.error(error?.code ?? 'doctpl.error.load'),
    });
  }

  /**
   * Rehydrate the edit drawer after an F5 once sources arrive: the URL
   * `sourceKey` must resolve to the source being edited (BUG-296).
   */
  private restoreSourceEditor(sources: MergeDataSourceDescriptor[]): void {
    const query = this.nav.query();
    if (query.get('drawer') !== 'source-editor') {
      return;
    }
    const step = Number(query.get('step') ?? 1) || 1;
    if (step < 2) {
      return;
    }
    const sourceKey = query.get('sourceKey') ?? this.selectedSourceKey();
    const source = sources.find((item) => item.source_key === sourceKey);
    if (source) {
      this.selectedSourceKey.set(source.source_key);
      if (this.sourceEditorSource()?.source_key !== source.source_key) {
        this.sourceEditorSource.set(source);
      }
    }
  }

  private loadMergeFields(versionId: string): void {
    this.api.mergeFields(versionId).subscribe({
      next: (response) => this.mergeTree.set(response.data ?? null),
      error: () => this.mergeTree.set(null),
    });
  }

  selectVersion(versionId: string): void {
    this.selectedVersionId.set(versionId);
    this.nav.patchQuery({ versionId, previewRecordId: this.previewRecordId() || null });
    this.loadVersion(versionId);
  }

  createVersion(): void {
    this.api.createVersion(this.templateId, {
      based_on_version_id: this.version()?.version_id ?? null,
      change_note: this.i18n.t('doctpl.studio.changeNote.default'),
    }).subscribe({
      next: (response) => {
        const versionId = response.data?.version_id;
        this.ui.success('doctpl.toast.versionCreated');
        this.api.getTemplate(this.templateId).subscribe((detail) => {
          this.detail.set(detail.data);
          if (versionId) {
            this.selectedVersionId.set(versionId);
            this.nav.patchQuery({ versionId });
            this.loadVersion(versionId);
          }
        });
      },
      error: (error) => this.ui.error(error?.code ?? 'doctpl.error.save'),
    });
  }

  toggleLeft(): void {
    const wasFocus = this.focusMode();
    const open = !this.leftOpen();
    this.leftOpen.set(open);
    this.nav.patchQuery({ left: open ? null : '0' });
    this.syncFocusZoom(wasFocus);
  }

  toggleRight(): void {
    const wasFocus = this.focusMode();
    const open = !this.rightOpen();
    this.rightOpen.set(open);
    this.nav.patchQuery({ right: open ? null : '0' });
    this.syncFocusZoom(wasFocus);
  }

  toggleFocus(): void {
    const wasFocus = this.focusMode();
    const hide = this.leftOpen() || this.rightOpen();
    this.leftOpen.set(!hide);
    this.rightOpen.set(!hide);
    this.nav.patchQuery({ left: hide ? '0' : null, right: hide ? '0' : null });
    this.syncFocusZoom(wasFocus);
  }

  /** Give the canvas the freed space when both side panels are hidden. */
  private syncFocusZoom(wasFocus: boolean): void {
    const isFocus = this.focusMode();
    if (!wasFocus && isFocus) {
      this.zoomBeforeFocus = this.canvasZoom();
      this.canvasZoom.set(75);
      return;
    }
    if (wasFocus && !isFocus) {
      this.canvasZoom.set(this.zoomBeforeFocus ?? 50);
      this.zoomBeforeFocus = null;
    }
  }

  setStudioTab(tab: StudioTab): void {
    this.studioTab.set(tab);
    this.nav.patchQuery({ studioTab: tab });
    if (tab === 'params') {
      this.loadParams();
    }
  }

  setLeftPanel(panel: 'blocks' | 'data'): void {
    this.leftPanel.set(panel);
    this.nav.patchQuery({ leftPanel: panel });
  }

  setRightPanel(panel: 'preview' | 'properties'): void {
    this.rightPanel.set(panel);
    this.nav.patchQuery({ rightPanel: panel });
  }

  selectSource(sourceKey: string): void {
    this.selectedSourceKey.set(sourceKey);
    this.sourceTab.set('fields');
    this.nav.patchQuery({ sourceKey, sourceTab: 'fields' });
  }

  setSourceTab(tab: 'fields' | 'join' | 'limits' | 'errors'): void {
    this.sourceTab.set(tab);
    this.nav.patchQuery({ sourceTab: tab });
  }

  openSourceEditor(step = 1, source: MergeDataSourceDescriptor | null = null): void {
    // Always derive the key from the source being edited; the shortcut path can
    // run before a source card is clicked (BUG-296).
    const sourceKey = source?.source_key ?? this.selectedSourceKey() ?? '';
    if (sourceKey) {
      this.selectedSourceKey.set(sourceKey);
    }
    this.sourceEditorSource.set(
      source ?? (step >= 2 ? this.sources().find((item) => item.source_key === sourceKey) ?? null : null),
    );
    this.drawerStep.set(step);
    this.drawerOpen.set(true);
    this.nav.patchQuery({ drawer: 'source-editor', step, sourceKey: sourceKey || null });
  }

  closeSourceEditor(): void {
    this.drawerOpen.set(false);
    this.nav.patchQuery({ drawer: null, step: null });
  }

  setDrawerStep(step: number): void {
    this.drawerStep.set(step);
    this.nav.patchQuery({ step, drawer: 'source-editor' });
  }

  onSourceSaved(source: MergeDataSourceDescriptor): void {
    this.selectedSourceKey.set(source.source_key);
    this.nav.patchQuery({ sourceKey: source.source_key });
    this.loadSources(this.selectedVersionId());
  }

  onLayoutChange(layout: VisualLayout): void {
    this.layout.set(layout);
    this.dirty.set(true);
    this.loadPreview();
  }

  onZoom(value: number): void {
    this.previewZoom.set(value);
    this.nav.patchQuery({ zoom: value === 100 ? null : value });
  }

  onCanvasZoom(value: number): void {
    this.canvasZoom.set(value);
  }

  onPreviewRecordId(value: string): void {
    this.previewRecordId.set(value);
    this.nav.patchQuery({ previewRecordId: value || null });
  }

  patchSelected(patch: Partial<VisualElement>): void {
    const layout = this.layout();
    const id = this.selectedElementId();
    if (!layout || !id) return;
    for (const band of layout.bands) {
      const element = band.elements.find((item) => item.id === id);
      if (element) {
        Object.assign(element, patch);
        break;
      }
    }
    this.layout.set({ ...layout, bands: [...layout.bands] });
    this.dirty.set(true);
    this.loadPreview();
  }

  deleteSelected(): void {
    const layout = this.layout();
    const id = this.selectedElementId();
    if (!layout || !id) return;
    for (const band of layout.bands) {
      band.elements = band.elements.filter((element) => element.id !== id);
    }
    this.layout.set({ ...layout, bands: [...layout.bands] });
    this.selectedElementId.set(null);
    this.dirty.set(true);
    this.loadPreview();
  }

  changePaper(preset: string): void {
    const layout = this.layout();
    if (!layout) return;
    const dimensions = PAPER_DIMENSIONS[preset as PaperPreset] ?? PAPER_DIMENSIONS.A4;
    const page: VisualPageConfig = {
      ...layout.page,
      preset: preset as PaperPreset,
      widthMm: dimensions.widthMm,
      heightMm: dimensions.heightMm,
      orientation: dimensions.widthMm > dimensions.heightMm ? 'landscape' : 'portrait',
    };
    this.layout.set({ ...layout, page });
    this.paperConfig.set(page);
    this.dirty.set(true);
  }

  saveDraft(): void {
    const version = this.version();
    if (!version) return;
    if (version.version_status === 'PUBLISHED' || version.version_status === 'ARCHIVED') {
      this.ui.error('doctpl.error.versionImmutable');
      return;
    }
    this.saving.set(true);
    this.api.updateVersion(this.templateId, version.version_id, {
      visual_layout: this.layout(),
      paper_config: this.layout()?.page,
      email_template_config: this.emailConfig(),
    }).subscribe({
      next: (response) => {
        this.saving.set(false);
        this.dirty.set(false);
        this.ui.success('doctpl.toast.saved');
        const updated = response.data;
        if (updated) {
          this.detail.update((detail) => {
            if (!detail) return detail;
            return {
              ...detail,
              versions: detail.versions.map((item) => item.version_id === updated.version_id ? updated : item),
            };
          });
        }
      },
      error: (error) => {
        this.saving.set(false);
        this.ui.error(error?.code ?? 'doctpl.error.save');
      },
    });
  }

  validate(): void {
    const version = this.version();
    if (!version) return;
    this.validating.set(true);
    this.api.validateDataSources(this.templateId, version.version_id).subscribe({
      next: (plan) => {
        this.diagnostics.set(plan.data?.diagnostics ?? []);
        this.api.validateVersion(this.templateId, version.version_id).subscribe({
          next: (validation) => {
            this.validating.set(false);
            const extra = (validation.data?.unresolved_tags ?? []).map((tag) => ({
              code: 'DOCTPL_TEMPLATE_SYNTAX_ERROR', source_key: tag, severity: 'FAIL',
            })) as Diagnostic[];
            this.diagnostics.update((items) => [...items, ...extra]);
            if (validation.data?.valid && (plan.data?.valid ?? true)) {
              this.ui.success('doctpl.toast.validated');
            } else {
              this.ui.error('doctpl.toast.validationFailed');
            }
          },
          error: (error) => {
            this.validating.set(false);
            this.ui.error(error?.code ?? 'doctpl.error.validate');
          },
        });
      },
      error: (error) => {
        this.validating.set(false);
        this.ui.error(error?.code ?? 'doctpl.error.validate');
      },
    });
  }

  submit(): void {
    const version = this.version();
    if (!version) return;
    this.submitting.set(true);
    this.api.submitVersion(this.templateId, version.version_id).subscribe({
      next: () => {
        this.submitting.set(false);
        this.ui.success('doctpl.toast.submitted');
        this.load();
      },
      error: (error) => {
        this.submitting.set(false);
        this.ui.error(error?.code ?? 'doctpl.error.save');
      },
    });
  }

  uploadOffice(event: Event): void {
    const input = event.target as HTMLInputElement;
    const file = input.files?.[0];
    const version = this.version();
    if (!file || !version) return;
    this.uploading.set(true);
    this.uploadingName.set(file.name);
    this.api.uploadOffice(this.templateId, version.version_id, file).subscribe({
      next: (response) => {
        this.uploading.set(false);
        this.ui.success('doctpl.toast.uploaded');
        const result = response.data as { validation_errors?: Diagnostic[] } | null;
        if (result?.validation_errors) {
          this.diagnostics.set(result.validation_errors);
        }
        this.api.getTemplate(this.templateId).subscribe((detail) => {
          this.detail.set(detail.data);
          this.loadVersion(version.version_id);
        });
      },
      error: (error) => {
        this.uploading.set(false);
        this.ui.error(error?.code ?? 'doctpl.error.upload');
      },
    });
    input.value = '';
  }

  async loadPreview(): Promise<void> {
    const version = this.version();
    if (!version) return;
    this.previewLoading.set(true);
    const context: Record<string, unknown> = {};
    const diagnostics: Diagnostic[] = [];
    for (const source of this.sources()) {
      try {
        const response = await firstValueFrom(this.api.previewDataSource(this.templateId, version.version_id, {
          source_key: source.source_key,
          record_id: this.previewRecordId() || null,
        }));
        const preview = response.data as DataSourcePreview | null;
        if (!preview) continue;
        if (source.cardinality === 'MANY') {
          context[source.source_key] = preview.sample_rows ?? [];
        } else {
          context[source.source_key] = preview.sample_rows?.[0] ?? {};
        }
        diagnostics.push(...(preview.diagnostics ?? []));
      } catch {
        // Preview keeps the last known sample for this source.
      }
    }
    const formResponse = context['form_response'] as Record<string, unknown> | undefined;
    if (formResponse && !context['form_answers']) {
      const answers = formResponse['answers'];
      if (answers && typeof answers === 'object') {
        context['form_answers'] = Object.entries(answers as Record<string, unknown>).map(([key, value]) => ({
          key,
          label: key,
          value: typeof value === 'object' ? JSON.stringify(value) : String(value),
        }));
      }
    }
    const branch = context['branch'] as Record<string, unknown> | undefined;
    context['org'] = branch ?? {
      name: this.i18n.t('doctpl.sample.orgName'), code: 'OPENERP', phone: '024 7300 1234',
      address: this.i18n.t('doctpl.sample.orgAddress'), logo_url: '',
    };
    context['doc'] = {
      code: `${this.summary()?.template_code ?? 'DOC'}-${this.previewRecordId() ? this.previewRecordId().slice(0, 8).toUpperCase() : 'SAMPLE'}`,
      template_name: this.summary()?.name ?? '',
      entity_type: this.summary()?.entity_type ?? '',
      record_id: this.previewRecordId(),
      issued_date: new Date().toISOString().slice(0, 10),
      template_version: version.version_number,
      salary: 25000000,
      verify_code: 'DTV-SAMPLE',
      verify_url: '',
    };
    this.previewContext.set(context);
    if (diagnostics.length) {
      this.diagnostics.set(diagnostics);
    }
    this.previewLoading.set(false);
  }

  async downloadPdf(): Promise<void> {
    const version = this.version();
    if (!version) return;
    try {
      const blob = await firstValueFrom(this.api.previewDocument(this.templateId, version.version_id, {
        entity_type: this.summary()?.entity_type,
        record_id: this.previewRecordId() || null,
        runtime_params: {},
        format: 'PDF',
      }));
      const url = URL.createObjectURL(blob);
      const anchor = document.createElement('a');
      anchor.href = url;
      anchor.download = `${this.summary()?.template_code ?? 'document'}-preview.pdf`;
      anchor.click();
      URL.revokeObjectURL(url);
    } catch (error) {
      this.ui.error((error as { code?: string })?.code ?? 'doctpl.error.preview');
    }
  }

  saveEmailConfig(): void {
    const version = this.version();
    if (!version) return;
    this.api.updateVersion(this.templateId, version.version_id, {
      email_template_config: this.emailConfig(),
      visual_layout: this.layout(),
      paper_config: this.layout()?.page,
    }).subscribe({
      next: () => {
        this.ui.success('doctpl.toast.saved');
        this.dirty.set(false);
      },
      error: (error) => this.ui.error(error?.code ?? 'doctpl.error.save'),
    });
  }

  previewEmail(): void {
    const version = this.version();
    if (!version) return;
    this.api.previewEmail({
      entity_type: this.summary()?.entity_type,
      record_id: this.previewRecordId() || null,
      template_id: this.templateId,
      runtime_params: {},
    }).subscribe({
      next: (response) => {
        if (response.data) {
          this.emailConfig.set({
            subject: response.data.subject,
            bodyHtml: response.data.body_html,
          });
        }
      },
      error: (error) => this.ui.error(error?.code ?? 'doctpl.error.preview'),
    });
  }

  private loadParams(): void {
    this.api.paramBindings().subscribe({
      next: (response) => this.params.set(response.data?.items ?? []),
      error: () => this.params.set([]),
    });
  }

  copyTag(field: MergeFieldDescriptor): void {
    const tag = `{{${field.source_key}.${field.alias}}}`;
    void this.ui.copy(tag);
  }

  copyBlock(group: MergeFieldGroup): void {
    const tag = `{{#each ${group.source_key}}}\n  {{this.${group.fields[0]?.alias ?? 'id'}}}\n{{/each}}`;
    void this.ui.copy(tag);
  }

  back(): void {
    this.nav.navigate('/templates');
  }

  watermarkText(): string {
    switch (this.versionStatus()) {
      case 'DRAFT':
        return this.i18n.t('enum.doctpl_watermark.DRAFT');
      case 'PENDING_APPROVAL':
        return this.i18n.t('enum.doctpl_watermark.PENDING_APPROVAL');
      case 'REJECTED':
        return this.i18n.t('enum.doctpl_watermark.CANCELLED');
      case 'ARCHIVED':
        return this.i18n.t('doctpl.status.archived');
      default:
        return '';
    }
  }

  sourceFieldCount(source: MergeDataSourceDescriptor): number {
    return source.field_schema?.length ?? 0;
  }

  patchEmail(patch: Partial<EmailTemplateConfig>): void {
    this.emailConfig.update((config) => ({ ...config, ...patch }));
  }

  deleteSelectedSource(): void {
    const source = this.selectedSource();
    if (source) {
      this.deleteSource(source);
    }
  }

  deleteSource(source: MergeDataSourceDescriptor): void {
    this.api.deleteDataSource(this.templateId, this.selectedVersionId(), source.source_key).subscribe({
      next: () => {
        this.ui.success('doctpl.toast.sourceDeleted');
        this.selectedSourceKey.set('');
        this.loadSources(this.selectedVersionId());
      },
      error: (error) => this.ui.error(error?.code ?? 'doctpl.error.delete'),
    });
  }

  fieldValue(row: MergeFieldDescriptor, key: string): string {
    const value = (row as unknown as Record<string, unknown>)[key];
    return value == null || value === '' ? this.i18n.t('doctpl.common.none') : String(value);
  }

  onCanvasSelection(id: string | null): void {
    this.selectedElementId.set(id);
    if (id) {
      this.rightPanel.set('properties');
    }
  }

  selectLayer(id: string): void {
    this.selectedElementId.set(id);
    this.rightPanel.set('properties');
  }

  elementSummary(element: VisualElement): string {
    return element.label || element.text || element.binding || this.elementTypeLabel(element.type);
  }

  elementTypeLabel(type: string): string {
    const key = `doctpl.element.${type}`;
    return this.i18n.t(key) === key ? this.i18n.t('doctpl.common.unknown') : this.i18n.t(key);
  }

  elementDomId(element: VisualElement): string {
    return maskId(element.id, 14);
  }

  /** Exposed for templates that build ids from persisted business keys. */
  readonly safeIdPart = safeIdPart;

  /** Exposed so templates can shorten technical UUIDs in tooltips (R6). */
  readonly maskId = maskId;

  formatterLabel(code: string | null | undefined): string {
    const map: Record<string, string> = {
      formatCurrency: 'doctpl.formatter.currency',
      formatDate: 'doctpl.formatter.date',
      formatDateTime: 'doctpl.formatter.datetime',
      formatBytes: 'doctpl.formatter.bytes',
      num2words_vi: 'doctpl.formatter.num2words_vi',
      vietQr: 'doctpl.formatter.vietqr',
    };
    return code ? this.i18n.t(map[code] ?? 'doctpl.formatter.none') : this.i18n.t('doctpl.formatter.none');
  }

  /** Deterministic `${band}-${type}-${seq}` ids (no Date.now()/random). */
  private nextElementId(band: VisualBand, type: VisualElementType): string {
    const prefix = `${band.type.toLowerCase()}-${type.toLowerCase()}-`;
    let seq = 1;
    const used = new Set(band.elements.map((element) => element.id));
    while (used.has(`${prefix}${seq}`)) {
      seq += 1;
    }
    return `${prefix}${seq}`;
  }

  addElement(type: VisualElementType): void {
    const layout = this.layout();
    if (!layout || this.isMobile) return;
    const body = layout.bands.find((band) => band.type === 'BODY');
    if (!body) return;
    const id = this.nextElementId(body, type);
    const yMm = body.elements.reduce((max, element) => Math.max(max, (Number(element.yMm) || 0) + (Number(element.heightMm) || 0)), 0) + 2;
    const manySource = this.sources().find((source) => source.cardinality === 'MANY');
    const firstGroup = this.fieldGroups()[0];
    const firstField = firstGroup?.fields[0];
    const fieldBinding = firstField ? `{{${firstField.source_key}.${firstField.alias}}}` : '{{field}}';
    let element: VisualElement = {
      id, type, xMm: 0, yMm, widthMm: 100, heightMm: 10, fontSizePt: 11, align: 'left',
    };
    switch (type) {
      case 'TEXT':
        element = { ...element, text: this.i18n.t('doctpl.studio.elementDefault.text') };
        break;
      case 'FIELD':
        element = { ...element, widthMm: 80, label: this.i18n.t('doctpl.studio.elementDefault.fieldLabel'), binding: fieldBinding };
        break;
      case 'TABLE':
        element = {
          ...element, widthMm: 182, heightMm: 28, binding: manySource?.source_key ?? firstGroup?.source_key ?? 'table',
          rowHeightMm: 7, showHeader: true, headerRepeat: true,
          columns: [
            { field: 'name', label: this.i18n.t('doctpl.studio.elementDefault.tableColumnName'), widthMm: 60, align: 'left' },
            { field: 'value', label: this.i18n.t('doctpl.studio.elementDefault.tableColumnValue'), widthMm: 60, align: 'left' },
          ],
        };
        break;
      case 'IMAGE':
        element = { ...element, widthMm: 36, heightMm: 24, binding: this.fieldGroups().some((group) => group.source_key === 'branch') ? '{{branch.logo_url}}' : fieldBinding };
        break;
      case 'SIGNATURE':
        element = {
          ...element, widthMm: 182, heightMm: 32, keepTogether: true,
          columns: [
            { title: this.i18n.t('doctpl.studio.signature.partyA'), subtitle: this.i18n.t('doctpl.studio.signature.signHint') },
            { title: this.i18n.t('doctpl.studio.signature.partyB'), subtitle: this.i18n.t('doctpl.studio.signature.signHint') },
          ],
        };
        break;
      case 'BARCODE':
        element = { ...element, widthMm: 24, heightMm: 24, binding: '{{doc.verify_url}}', symbology: 'QR' };
        break;
      case 'LINE':
        element = { ...element, widthMm: 182, heightMm: 0.5 };
        break;
      case 'PAGE_BREAK':
        element = { ...element, widthMm: 182, heightMm: 4 };
        break;
    }
    body.elements.push(element);
    this.layout.set(structuredClone(layout));
    this.selectedElementId.set(element.id);
    this.rightPanel.set('properties');
    this.dirty.set(true);
    this.loadPreview();
  }

  zoomBy(delta: number): void {
    const options = [30, 40, 50, 60, 75, 100, 125, 150];
    const current = this.canvasZoom();
    const index = options.findIndex((value) => value >= current);
    const next = options[Math.max(0, Math.min(options.length - 1, (index < 0 ? 0 : index) + delta))];
    this.canvasZoom.set(next);
  }

  fitCanvas(): void {
    this.canvasZoom.set(50);
  }

  titleFor(type: string): string {
    return `doctpl.element.${type}`;
  }

  iconFor(type: string): string {
    switch (type) {
      case 'TEXT': return 'type';
      case 'FIELD': return 'hash';
      case 'TABLE': return 'table';
      case 'IMAGE': return 'image';
      case 'SIGNATURE': return 'edit-3';
      case 'BARCODE': return 'grid';
      case 'LINE': return 'minus';
      case 'PAGE_BREAK': return 'corner-up-right';
      default: return 'file-text';
    }
  }

  statusVariant(status: string | null | undefined): ColorVariant {
    switch (status) {
      case 'PUBLISHED': return ColorVariant.SUCCESS;
      case 'PENDING_APPROVAL': return ColorVariant.WARNING;
      case 'REJECTED': return ColorVariant.DANGER;
      default: return ColorVariant.DEFAULT;
    }
  }

  sourceStatusVariant(status: string | null | undefined): ColorVariant {
    switch (status) {
      case 'VALIDATED': return ColorVariant.SUCCESS;
      case 'STALE': return ColorVariant.WARNING;
      case 'DISABLED': return ColorVariant.DANGER;
      default: return ColorVariant.DEFAULT;
    }
  }

  scopeVariant(scope: string): ColorVariant {
    switch (scope) {
      case 'SYSTEM': return ColorVariant.INFO;
      case 'BRANCH': return ColorVariant.WARNING;
      default: return ColorVariant.DEFAULT;
    }
  }

  formatDate(value: string | null | undefined): string {
    if (!value) return this.i18n.t('doctpl.common.none');
    const date = new Date(value);
    return Number.isNaN(date.getTime()) ? String(value) : date.toLocaleString();
  }

  elementBands(): VisualBand[] {
    return this.layout()?.bands ?? [];
  }

  private defaultLayout(version: TemplateVersion): VisualLayout {
    const preset = (version.paper_config?.preset ?? this.summary()?.paper_preset ?? 'A4') as PaperPreset;
    const dimensions = PAPER_DIMENSIONS[preset] ?? PAPER_DIMENSIONS.A4;
    const page: VisualPageConfig = version.paper_config ?? {
      preset,
      widthMm: dimensions.widthMm,
      heightMm: dimensions.heightMm,
      orientation: dimensions.widthMm > dimensions.heightMm ? 'landscape' : 'portrait',
      marginMm: { top: 14, right: 14, bottom: 14, left: 14 },
    };
    return {
      version: 1,
      page,
      bands: [
        {
          id: 'header', type: 'HEADER', heightMm: 28, repeatOnEveryPage: true,
          elements: [
            { id: 'h-org', type: 'TEXT', xMm: 0, yMm: 0, widthMm: 120, heightMm: 8, text: '{{org.name}}', fontSizePt: 13, bold: true, align: 'left' },
            { id: 'h-code', type: 'TEXT', xMm: 122, yMm: 0, widthMm: 60, heightMm: 7, text: this.i18n.t('doctpl.studio.default.docNumber', { code: '{{doc.code}}' }), fontSizePt: 9, align: 'right' },
            { id: 'h-line', type: 'LINE', xMm: 0, yMm: 22, widthMm: page.widthMm - page.marginMm.left - page.marginMm.right, heightMm: 1 },
          ],
        },
        {
          id: 'body', type: 'BODY', heightMm: 0, repeatOnEveryPage: false,
          elements: [
            { id: 'b-title', type: 'TEXT', xMm: 0, yMm: 0, widthMm: page.widthMm - page.marginMm.left - page.marginMm.right, heightMm: 12, text: (this.summary()?.name ?? this.i18n.t('doctpl.studio.elementDefault.fallbackTitle')).toUpperCase(), fontSizePt: 18, bold: true, align: 'center' },
            { id: 'b-intro', type: 'TEXT', xMm: 0, yMm: 18, widthMm: 120, heightMm: 12, text: this.i18n.t('doctpl.studio.default.issuedDate', { date: '{{doc.issued_date | formatDate}}' }), fontSizePt: 10 },
            { id: 'b-sign', type: 'SIGNATURE', xMm: 0, yMm: 40, widthMm: 182, heightMm: 34, keepTogether: true, columns: [
              { title: this.i18n.t('doctpl.studio.signature.createdBy'), subtitle: this.i18n.t('doctpl.studio.signature.signHint') },
              { title: this.i18n.t('doctpl.studio.signature.approvedBy'), subtitle: this.i18n.t('doctpl.studio.signature.signHint') },
            ] },
          ],
        },
        {
          id: 'footer', type: 'FOOTER', heightMm: 10, repeatOnEveryPage: true,
          elements: [
            { id: 'f-page', type: 'PAGE_NUMBER', xMm: 0, yMm: 0, widthMm: 60, heightMm: 6, text: this.i18n.t('doctpl.studio.default.pageNumber', { page: '{{page}}', pages: '{{pages}}' }), fontSizePt: 8, align: 'left' },
          ],
        },
      ],
    };
  }
}
