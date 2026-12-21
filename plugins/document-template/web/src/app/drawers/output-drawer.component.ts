import { CommonModule } from '@angular/common';
import { Component, HostListener, Input, OnInit, computed, inject, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { DomSanitizer, SafeResourceUrl } from '@angular/platform-browser';
import { firstValueFrom } from 'rxjs';
import {
  BadgeComponent,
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
  SharpTextareaComponent,
  TranslatePipe
} from '@shared';
import { DOCUMENT_FORMATS, DocumentFormat, TemplateSummary } from '../models/doctpl.model';
import { DoctplLabelPipe } from '../pipes/doctpl-label.pipe';
import { DoctplService } from '../services/doctpl.service';
import { DoctplUiService } from '../services/doctpl-ui.service';
import { maskId } from '../services/doctpl-display.util';

const QUERY_KEYS = ['doctplDrawer', 'doctplStep', 'doctplRecordId', 'doctplTemplateId', 'doctplFormat'];

/**
 * Reusable cross-plugin drawer: mounted on document screens through the
 * `core.document.print-actions` slot. Accepts entityType/recordId/branchId and
 * exposes preview, PDF download and email actions without cross-plugin REST.
 * Route state is namespaced (`doctplDrawer`) so it never overrides the host
 * screen's own `drawer` query (AC-19).
 */
@Component({
  selector: 'app-doctpl-output-drawer',
  standalone: true,
  imports: [
    CommonModule, FormsModule, TranslatePipe, DoctplLabelPipe, BadgeComponent, DrawerComponent,
    IconComponent, SharpButtonComponent, SharpSelectComponent, SharpInputComponent, SharpTextareaComponent,
    FormActionsComponent, FormGridComponent, InputGroupComponent,
  ],
  templateUrl: './output-drawer.component.html',
})
export class OutputDrawerComponent implements OnInit {
  private api = inject(DoctplService);
  private sanitizer = inject(DomSanitizer);
  readonly ui = inject(DoctplUiService);
  private i18n = inject(I18nService);

  @Input() entityType = '';
  @Input() recordId = '';
  @Input() branchId = '';
  @Input() templateId = '';
  @Input() format: DocumentFormat = 'PDF';
  @Input() step: 'preview' | 'email' = 'preview';
  @Input() open = false;

  readonly drawerOpen = signal(false);
  readonly templates = signal<TemplateSummary[]>([]);
  readonly selectedTemplateId = signal('');
  readonly selectedFormat = signal<DocumentFormat>('PDF');
  readonly previewUrl = signal<SafeResourceUrl | null>(null);
  readonly previewBlobUrl = signal('');
  readonly previewing = signal(false);
  readonly stepSignal = signal<'preview' | 'email'>('preview');
  readonly emailTo = signal('');
  readonly emailSubject = signal('');
  readonly emailBody = signal('');
  readonly sending = signal(false);

  readonly formatOptions: SelectOption[] = DOCUMENT_FORMATS.map((format) => ({ value: format, labelKey: `enum.doctpl_format.${format}` }));
  readonly selectedTemplate = computed(() =>
    this.templates().find((template) => template.template_id === this.selectedTemplateId()) ?? null);
  readonly selectedVersionId = computed(() => this.selectedTemplate()?.active_version_id ?? '');
  readonly templateOptions = computed<SelectOption[]>(() => this.templates().map((template) => ({
    value: template.template_id,
    label: `${template.name} · ${template.template_code}`,
  })));
  readonly recordLabel = computed(() => maskId(this.recordId));

  ngOnInit(): void {
    this.stepSignal.set(this.step);
    this.selectedFormat.set(this.format);
    if (this.templateId) {
      this.selectedTemplateId.set(this.templateId);
    }
    this.readQuery();
    this.drawerOpen.set(this.open || this.drawerOpen());
    this.loadTemplates();
  }

  @HostListener('window:popstate')
  onPopState(): void {
    const wasOpen = this.drawerOpen();
    this.readQuery();
    if (this.drawerOpen() && !wasOpen) {
      void this.preview();
    }
  }

  loadTemplates(): void {
    void this.loadAllTemplates();
  }

  private async loadAllTemplates(): Promise<void> {
    const pageSize = 100;
    const collected: TemplateSummary[] = [];
    let page = 0;
    try {
      while (true) {
        const response = await firstValueFrom(this.api.listTemplates({
          entity_type: this.entityType,
          status: 'ACTIVE',
          page,
          size: pageSize,
        }));
        const items = response.data?.items ?? [];
        collected.push(...items);
        const totalPages = response.data?.total_pages ?? 0;
        if (!items.length || items.length < pageSize || (totalPages > 0 && page + 1 >= totalPages)) {
          break;
        }
        page += 1;
      }
      this.templates.set(collected);
      if (!this.selectedTemplateId() && collected.length) {
        this.selectedTemplateId.set(collected[0].template_id);
      }
      this.syncQuery();
      if (this.drawerOpen()) {
        void this.preview();
      }
    } catch {
      this.templates.set([]);
    }
  }

  openDrawer(): void {
    this.drawerOpen.set(true);
    this.syncQuery();
    if (!this.templates().length) {
      this.loadTemplates();
    } else {
      void this.preview();
    }
  }

  closeDrawer(): void {
    this.drawerOpen.set(false);
    this.releasePreview();
    this.syncQuery();
  }

  onTemplateChange(templateId: string): void {
    this.selectedTemplateId.set(templateId);
    this.syncQuery();
    void this.preview();
  }

  onFormatChange(format: DocumentFormat): void {
    this.selectedFormat.set(format);
    this.syncQuery();
    void this.preview();
  }

  setStep(step: 'preview' | 'email'): void {
    this.stepSignal.set(step);
    this.syncQuery();
  }

  async preview(): Promise<void> {
    const versionId = this.selectedVersionId();
    if (!this.selectedTemplateId() || !versionId) {
      return;
    }
    this.previewing.set(true);
    this.releasePreview();
    try {
      const blob = await firstValueFrom(this.api.previewDocument(this.selectedTemplateId(), versionId, {
        entity_type: this.entityType,
        record_id: this.recordId || null,
        runtime_params: { branch_id: this.branchId || null },
        format: this.selectedFormat(),
      }));
      if (this.selectedFormat() === 'HTML') {
        const text = await blob.text();
        const url = URL.createObjectURL(new Blob([text], { type: 'text/html' }));
        this.previewBlobUrl.set(url);
        this.previewUrl.set(this.sanitizer.bypassSecurityTrustResourceUrl(url));
      } else if (this.selectedFormat() === 'PDF') {
        const url = URL.createObjectURL(blob);
        this.previewBlobUrl.set(url);
        this.previewUrl.set(this.sanitizer.bypassSecurityTrustResourceUrl(url));
      } else {
        this.downloadBlob(blob, this.selectedFormat());
      }
    } catch (error) {
      this.ui.error((error as { code?: string })?.code ?? 'doctpl.error.preview');
    } finally {
      this.previewing.set(false);
    }
  }

  async download(): Promise<void> {
    const versionId = this.selectedVersionId();
    if (!versionId) return;
    try {
      const blob = await firstValueFrom(this.api.previewDocument(this.selectedTemplateId(), versionId, {
        entity_type: this.entityType,
        record_id: this.recordId || null,
        runtime_params: { branch_id: this.branchId || null },
        format: this.selectedFormat(),
      }));
      this.downloadBlob(blob, this.selectedFormat());
    } catch (error) {
      this.ui.error((error as { code?: string })?.code ?? 'doctpl.error.download');
    }
  }

  sendEmail(): void {
    const to = this.emailTo().split(/[\s,;]+/).map((value) => value.trim()).filter(Boolean);
    if (!to.length) {
      this.ui.error('DOCTPL_EMAIL_RECIPIENT_INVALID');
      return;
    }
    this.sending.set(true);
    this.api.sendEmail({
      entity_type: this.entityType,
      record_id: this.recordId,
      template_id: this.selectedTemplateId() || null,
      to,
      cc: [],
      bcc: [],
      subject: this.emailSubject() || this.selectedTemplate()?.name || this.i18n.t('doctpl.email.defaultSubject'),
      body_html: this.emailBody() || this.i18n.t('doctpl.email.defaultBody'),
      extra_attachment_keys: [],
      idempotency_key: crypto.randomUUID(),
      runtime_params: { branch_id: this.branchId || null },
    }).subscribe({
      next: () => {
        this.sending.set(false);
        this.ui.success('doctpl.toast.emailQueued');
        this.setStep('preview');
      },
      error: (error) => {
        this.sending.set(false);
        this.ui.error(error?.code ?? 'doctpl.error.email');
      },
    });
  }

  private downloadBlob(blob: Blob, format: string): void {
    const url = URL.createObjectURL(blob);
    const anchor = document.createElement('a');
    anchor.href = url;
    anchor.download = `document.${format.toLowerCase()}`;
    anchor.click();
    URL.revokeObjectURL(url);
  }

  private releasePreview(): void {
    const url = this.previewBlobUrl();
    if (url) {
      URL.revokeObjectURL(url);
    }
    this.previewBlobUrl.set('');
    this.previewUrl.set(null);
  }

  // --------------------------------------------------------- route state
  private readQuery(): void {
    if (typeof window === 'undefined') {
      return;
    }
    const query = new URLSearchParams(window.location.search);
    if (query.get('doctplDrawer') !== 'doc-output') {
      return;
    }
    this.drawerOpen.set(true);
    this.stepSignal.set(query.get('doctplStep') === 'email' ? 'email' : 'preview');
    const template = query.get('doctplTemplateId');
    if (template) {
      this.selectedTemplateId.set(template);
    }
    const format = query.get('doctplFormat') as DocumentFormat | null;
    if (format && DOCUMENT_FORMATS.includes(format)) {
      this.selectedFormat.set(format);
    }
    const record = query.get('doctplRecordId');
    if (record && !this.recordId) {
      this.recordId = record;
    }
  }

  private syncQuery(): void {
    if (typeof window === 'undefined') {
      return;
    }
    const url = new URL(window.location.href);
    if (this.drawerOpen()) {
      url.searchParams.set('doctplDrawer', 'doc-output');
      url.searchParams.set('doctplStep', this.stepSignal());
      if (this.recordId) url.searchParams.set('doctplRecordId', this.recordId); else url.searchParams.delete('doctplRecordId');
      if (this.selectedTemplateId()) url.searchParams.set('doctplTemplateId', this.selectedTemplateId()); else url.searchParams.delete('doctplTemplateId');
      url.searchParams.set('doctplFormat', this.selectedFormat());
    } else {
      for (const key of QUERY_KEYS) {
        url.searchParams.delete(key);
      }
    }
    window.history.replaceState(window.history.state, '', url.toString());
  }
}
