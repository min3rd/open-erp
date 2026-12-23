import {
  ChangeDetectionStrategy,
  Component,
  OnInit,
  computed,
  inject,
  input,
  output,
  signal,
} from '@angular/core';
import { CommonModule } from '@angular/common';
import { HttpErrorResponse } from '@angular/common/http';
import {
  ApiErrorResponse,
  BadgeComponent,
  DrawerComponent,
  FormActionsComponent,
  FormGridComponent,
  I18nService,
  SelectOption,
  SharpButtonComponent,
  SharpInputComponent,
  SharpSelectComponent,
  SkeletonComponent,
  TranslatePipe,
} from '@shared';
import { DocumentFormat } from '@shared/enums/crm.enum';
import { CrmApiService } from '../core/crm-api.service';
import { CrmErrorMapper } from '../core/crm-error.mapper';
import {
  CrmDocumentLink,
  CrmDocumentRenderResult,
  CrmEmailLog,
  CrmEmailSendResult,
} from '../core/crm.model';
import { CrmPermissionService } from '../core/crm-permission.service';
import { formatCrmDate, hasUuid, crmEnumLabel } from '../core/crm-display.util';
import { crmIdempotencyKey, downloadCrmBlob, focusFirstCrmError } from '../core/crm-ui.util';

const FORMATS = [DocumentFormat.PDF, DocumentFormat.DOCX, DocumentFormat.XLSX] as string[];
const EMAIL_PATTERN = /^[^\s@]+@[^\s@]+\.[^\s@]+$/;

/**
 * Document output / email drawer (DES-API §5.16, DES-UI §3 #17).
 * Opened via `?drawer=doc-output` / `?subDrawer=doc-output`. Tokens (session or
 * verify) are never written into the URL, history or storage.
 */
@Component({
  selector: 'app-crm-doc-output-drawer',
  standalone: true,
  imports: [
    CommonModule,
    DrawerComponent,
    FormGridComponent,
    FormActionsComponent,
    SharpInputComponent,
    SharpSelectComponent,
    SharpButtonComponent,
    BadgeComponent,
    SkeletonComponent,
    TranslatePipe,
  ],
  changeDetection: ChangeDetectionStrategy.OnPush,
  templateUrl: './crm-doc-output-drawer.component.html',
  host: { id: 'crm-doc-output-drawer-root', class: 'contents' },
})
export class CrmDocOutputDrawerComponent implements OnInit {
  private api = inject(CrmApiService);
  private errors = inject(CrmErrorMapper);
  private i18n = inject(I18nService);
  readonly permissions = inject(CrmPermissionService);

  entityType = input<string>('');
  entityId = input<string>('');
  templateId = input<string>('');
  format = input<string>('');

  closed = output<void>();
  notified = output<{ messageKey: string; params?: Record<string, unknown> }>();

  readonly loading = signal(true);
  readonly busy = signal(false);
  readonly errorText = signal('');
  readonly fieldErrors = signal<Record<string, string>>({});
  readonly documents = signal<CrmDocumentLink[]>([]);
  readonly emails = signal<CrmEmailLog[]>([]);
  readonly rendered = signal<CrmDocumentRenderResult | null>(null);
  readonly documentLinkId = signal('');
  readonly emailResult = signal<CrmEmailSendResult | null>(null);

  readonly templateCode = signal('');
  readonly formatValue = signal(DocumentFormat.PDF);
  readonly language = signal('vi');
  readonly recipient = signal('');

  readonly canOutput = computed(() => this.permissions.has('crm:document:output'));
  readonly canRead = computed(() => this.permissions.has('crm:document:read'));

  readonly templateOptions = computed<SelectOption[]>(() => {
    const seen = new Set<string>();
    const options: SelectOption[] = [
      { value: '', labelKey: 'crm.doc_output.field.template_default' },
    ];
    const hiddenLabel = this.i18n.t('crm.common.hidden_value');
    const addOption = (value: string): void => {
      if (!value || seen.has(value)) {
        return;
      }
      seen.add(value);
      options.push({ value, label: hasUuid(value) ? hiddenLabel : value });
    };
    for (const doc of this.documents()) {
      const code = (doc.template_code ?? '').trim();
      // Skip legacy history links that stored a template UUID in template_code:
      // they are never suggested as a code option (default resolution handles
      // them); only real template codes are offered.
      if (code && !hasUuid(code)) {
        addOption(code);
      }
    }
    const current = this.templateCode().trim();
    if (current) {
      addOption(current);
    }
    return options;
  });

  readonly formatOptions: SelectOption[] = FORMATS.map((value) => ({
    value,
    labelKey: `enum.crm.document_format.${value.toLowerCase()}`,
  }));

  readonly languageOptions: SelectOption[] = [
    { value: 'vi', labelKey: 'crm.doc_output.language.vi' },
    { value: 'en', labelKey: 'crm.doc_output.language.en' },
  ];

  readonly previewSummary = computed(() => {
    const result = this.rendered();
    if (!result) {
      return '';
    }
    return result.document_code || this.i18n.t('crm.doc_output.preview.generated');
  });

  ngOnInit(): void {
    const requestedTemplate = this.templateId().trim();
    if (requestedTemplate) {
      this.templateCode.set(requestedTemplate);
    }
    const requestedFormat = this.format().trim().toUpperCase();
    if (FORMATS.includes(requestedFormat)) {
      this.formatValue.set(requestedFormat as DocumentFormat);
    }
    this.loadHistory();
  }

  private loadHistory(): void {
    const entityType = (this.entityType() || '').trim().toUpperCase();
    const entityId = (this.entityId() || '').trim();
    if (!entityType || !entityId || !this.canRead()) {
      this.loading.set(false);
      return;
    }
    this.loading.set(true);
    this.api.listDocuments({
      entity_type: entityType,
      entity_id: entityId,
      page: 0,
      size: 20,
      sort: 'created_at',
      direction: 'desc',
    }).subscribe({
      next: (response) => {
        const items = response?.data?.items ?? [];
        this.documents.set(items);
        this.loading.set(false);
        if (!this.templateCode().trim()) {
          // Only suggest a real template code from history; legacy UUID values
          // stay unselected so the default (document_type) resolution is used.
          const firstCode = items
            .map((doc) => (doc.template_code ?? '').trim())
            .find((code) => code.length > 0 && !hasUuid(code));
          if (firstCode) {
            this.templateCode.set(firstCode);
          }
        }
        if (!this.documentLinkId()) {
          const rendered = this.rendered();
          const snapshot = (rendered?.snapshot_id ?? '').trim();
          const code = (rendered?.document_code ?? '').trim();
          const matched = items.find(
            (doc) =>
              Boolean(doc.id) &&
              ((snapshot && (doc.doctpl_snapshot_id === snapshot || doc.snapshot_id === snapshot)) ||
                (code && doc.document_code === code)),
          );
          const first = matched ?? items.find((doc) => Boolean(doc.id));
          if (first?.id) {
            this.documentLinkId.set(first.id);
          }
        }
      },
      error: () => {
        this.documents.set([]);
        this.loading.set(false);
      },
    });
    this.api.listEmails({
      entity_type: entityType,
      entity_id: entityId,
      page: 0,
      size: 20,
      sort: 'created_at',
      direction: 'desc',
    }).subscribe({
      next: (response) => this.emails.set(response?.data?.items ?? []),
      error: () => this.emails.set([]),
    });
  }

  fieldError(field: string): string {
    return this.fieldErrors()[field] ?? '';
  }

  clearError(field: string): void {
    if (!this.fieldErrors()[field]) {
      return;
    }
    this.fieldErrors.update((current) => {
      const next = { ...current };
      delete next[field];
      return next;
    });
  }

  onTemplateChange(value: string): void {
    this.templateCode.set(value);
    this.rendered.set(null);
    this.clearError('template');
  }

  onFormatChange(value: string): void {
    if (FORMATS.includes(value)) {
      this.formatValue.set(value as DocumentFormat);
    }
    this.rendered.set(null);
  }

  onLanguageChange(value: string): void {
    this.language.set(value === 'en' ? 'en' : 'vi');
  }

  onRecipientChange(value: string): void {
    this.recipient.set(value);
    this.clearError('recipient');
  }

  private entityKey(): { entity_type: string; entity_id: string } | null {
    const entityType = (this.entityType() || '').trim().toUpperCase();
    const entityId = (this.entityId() || '').trim();
    if (!entityType || !entityId) {
      return null;
    }
    return { entity_type: entityType, entity_id: entityId };
  }

  /** Sends a real template code via `template_code`, or a UUID via
   * `template_id` only (never a UUID inside `template_code`). */
  private templatePayload(): { template_code: string | null; template_id: string | null } {
    const template = this.templateCode().trim();
    if (!template) {
      return { template_code: null, template_id: null };
    }
    if (hasUuid(template)) {
      return { template_code: null, template_id: template };
    }
    return { template_code: template, template_id: null };
  }

  preview(): void {
    if (this.busy() || !this.canOutput()) {
      return;
    }
    const key = this.entityKey();
    if (!key) {
      this.errorText.set(this.i18n.t('crm.doc_output.error.entity_required'));
      return;
    }
    const template = this.templatePayload();
    this.busy.set(true);
    this.errorText.set('');
    this.rendered.set(null);
    this.api.renderDocument({
      ...key,
      template_code: template.template_code,
      template_id: template.template_id,
      format: this.formatValue(),
      runtime_params: {},
      idempotency_key: crmIdempotencyKey('crm-document-render'),
    }).subscribe({
      next: (response) => {
        this.busy.set(false);
        const result = response?.data ?? null;
        this.rendered.set(result);
        const linkId = result?.document_id || result?.id || '';
        this.documentLinkId.set(linkId ? String(linkId) : '');
        this.loadHistory();
      },
      error: (error: ApiErrorResponse) => {
        this.busy.set(false);
        this.errorText.set(this.errors.map(error).message);
      },
    });
  }

  download(): void {
    if (this.busy() || !this.canRead()) {
      return;
    }
    const id = this.documentLinkId().trim();
    if (!id) {
      this.errorText.set(this.i18n.t('crm.doc_output.error.document_required'));
      return;
    }
    this.busy.set(true);
    this.errorText.set('');
    this.api.documentDownloadUrl(id).subscribe({
      next: (response) => {
        const url = response?.data?.url ?? '';
        if (!url) {
          this.busy.set(false);
          this.errorText.set(this.i18n.t('crm.error.document_not_found'));
          return;
        }
        this.api.downloadSignedDocument(url).subscribe({
          next: (blob) => {
            this.busy.set(false);
            downloadCrmBlob(blob, this.downloadFileName());
          },
          error: (error: HttpErrorResponse) => {
            this.busy.set(false);
            this.errorText.set(this.downloadErrorText(error));
          },
        });
      },
      error: (error: ApiErrorResponse) => {
        this.busy.set(false);
        this.errorText.set(this.errors.map(error).message);
      },
    });
  }

  private downloadFileName(): string {
    const current = this.documents().find((doc) => doc.id === this.documentLinkId());
    const code = (current?.document_code ?? '').trim();
    const base = code && !hasUuid(code) ? code : 'crm-document';
    const format = (current?.format || this.formatValue() || 'pdf').toString().toLowerCase();
    return `${base}.${format}`;
  }

  private downloadErrorText(error: HttpErrorResponse): string {
    const status = error?.status ?? 0;
    if (status === 401) {
      return this.i18n.t('crm.error.unauthorized');
    }
    if (status === 403) {
      return this.i18n.t('crm.error.forbidden');
    }
    if (status === 404) {
      return this.i18n.t('crm.error.document_not_found');
    }
    if (status === 410) {
      return this.i18n.t('crm.error.signed_url_expired');
    }
    return this.i18n.t('crm.error.internal_server_error');
  }

  sendEmail(): void {
    if (this.busy() || !this.canOutput()) {
      return;
    }
    const key = this.entityKey();
    if (!key) {
      this.errorText.set(this.i18n.t('crm.doc_output.error.entity_required'));
      return;
    }
    const raw = this.recipient().trim();
    const recipients = raw
      .split(/[,;]+/)
      .map((item) => item.trim())
      .filter((item) => item.length > 0);
    const errors: Record<string, string> = {};
    if (recipients.length === 0) {
      errors['recipient'] = this.i18n.t('crm.doc_output.error.recipient_required');
    } else if (recipients.some((item) => !EMAIL_PATTERN.test(item))) {
      errors['recipient'] = this.i18n.t('crm.doc_output.error.recipient_invalid');
    }
    this.fieldErrors.set(errors);
    if (Object.keys(errors).length) {
      focusFirstCrmError(errors, [['recipient', 'crm-doc-output-drawer-field-recipient']]);
      return;
    }
    const template = this.templatePayload();
    this.busy.set(true);
    this.errorText.set('');
    this.emailResult.set(null);
    this.api.sendDocumentEmail({
      ...key,
      template_code: template.template_code,
      template_id: template.template_id,
      snapshot_id: this.rendered()?.snapshot_id ?? null,
      language: this.language(),
      to: recipients,
      cc: [],
      bcc: [],
      runtime_params: {},
      idempotency_key: crmIdempotencyKey('crm-document-email'),
    }).subscribe({
      next: (response) => {
        this.busy.set(false);
        this.emailResult.set(response?.data ?? null);
        this.notified.emit({ messageKey: 'crm.success.document_email_sent' });
        this.loadHistory();
      },
      error: (error: ApiErrorResponse) => {
        this.busy.set(false);
        this.errorText.set(this.errors.map(error).message);
      },
    });
  }

  dateText(value: unknown): string {
    return formatCrmDate(value) || '—';
  }

  documentLabel(doc: CrmDocumentLink): string {
    const code = doc.document_code || doc.doctpl_snapshot_id || doc.snapshot_id || '';
    if (code && hasUuid(code)) {
      return this.i18n.t('crm.common.hidden_value');
    }
    if (code) {
      return code;
    }
    const templateCode = (doc.template_code ?? '').trim();
    if (templateCode && !hasUuid(templateCode)) {
      return templateCode;
    }
    return this.i18n.t('crm.common.hidden_value');
  }

  emailLabel(email: CrmEmailLog): string {
    const subject = (email.subject ?? '').trim();
    if (subject) {
      return subject;
    }
    const templateCode = (email.template_code ?? '').trim();
    return templateCode && !hasUuid(templateCode) ? templateCode : '—';
  }

  emailStatusLabel(email: CrmEmailLog): string {
    const raw = (email.status ?? '').toString().toUpperCase();
    return raw ? crmEnumLabel(this.i18n, 'email_log_status', raw) : '—';
  }
}
