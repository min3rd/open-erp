import { CommonModule } from '@angular/common';
import { Component, Input, OnInit, computed, inject, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { DomSanitizer, SafeResourceUrl } from '@angular/platform-browser';
import { firstValueFrom } from 'rxjs';
import {
  BadgeComponent,
  DrawerComponent,
  IconComponent,
  SelectOption,
  SharpButtonComponent,
  SharpSelectComponent,
  TranslatePipe,
} from '@shared';
import { DOCUMENT_FORMATS, DocumentFormat, TemplateSummary } from '../models/doctpl.model';
import { DoctplService } from '../services/doctpl.service';
import { DoctplUiService } from '../services/doctpl-ui.service';

/**
 * Reusable cross-plugin drawer: mounted on document screens through the
 * `core.document.print-actions` slot. Accepts entityType/recordId/branchId and
 * exposes preview, PDF download and email actions without cross-plugin REST.
 */
@Component({
  selector: 'app-doctpl-output-drawer',
  standalone: true,
  imports: [
    CommonModule, FormsModule, TranslatePipe, BadgeComponent, DrawerComponent,
    IconComponent, SharpButtonComponent, SharpSelectComponent,
  ],
  templateUrl: './output-drawer.component.html',
})
export class OutputDrawerComponent implements OnInit {
  private api = inject(DoctplService);
  private sanitizer = inject(DomSanitizer);
  private ui = inject(DoctplUiService);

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

  readonly formatOptions: SelectOption[] = DOCUMENT_FORMATS.map((format) => ({ value: format, label: format }));
  readonly selectedTemplate = computed(() =>
    this.templates().find((template) => template.template_id === this.selectedTemplateId()) ?? null);
  readonly selectedVersionId = computed(() => this.selectedTemplate()?.active_version_id ?? '');
  readonly templateOptions = computed<SelectOption[]>(() => this.templates().map((template) => ({
    value: template.template_id,
    label: `${template.name} · ${template.template_code}`,
  })));

  ngOnInit(): void {
    this.stepSignal.set(this.step);
    this.selectedFormat.set(this.format);
    if (this.templateId) {
      this.selectedTemplateId.set(this.templateId);
    }
    this.drawerOpen.set(this.open);
    this.loadTemplates();
  }

  loadTemplates(): void {
    this.api.listTemplates({
      entity_type: this.entityType,
      status: 'ACTIVE',
      size: 100,
    }).subscribe({
      next: (response) => {
        const items = response.data?.items ?? [];
        this.templates.set(items);
        if (!this.selectedTemplateId() && items.length) {
          this.selectedTemplateId.set(items[0].template_id);
        }
        if (this.drawerOpen()) {
          void this.preview();
        }
      },
      error: () => this.templates.set([]),
    });
  }

  openDrawer(): void {
    this.drawerOpen.set(true);
    if (!this.templates().length) {
      this.loadTemplates();
    } else {
      void this.preview();
    }
  }

  closeDrawer(): void {
    this.drawerOpen.set(false);
    this.releasePreview();
  }

  setStep(step: 'preview' | 'email'): void {
    this.stepSignal.set(step);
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
      subject: this.emailSubject() || this.selectedTemplate()?.name || 'Document',
      body_html: this.emailBody() || '<p>Vui lòng xem tệp đính kèm.</p>',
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
}
