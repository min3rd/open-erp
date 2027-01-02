import { CommonModule, DatePipe } from '@angular/common';
import { HttpClient } from '@angular/common/http';
import { ChangeDetectionStrategy, Component, OnInit, computed, inject, input, output, signal } from '@angular/core';
import {
  BadgeComponent,
  DrawerComponent,
  FormGridComponent,
  I18nService,
  IconComponent,
  LANGUAGES,
  SelectOption,
  SharpButtonComponent,
  SharpInputComponent,
  SharpSelectComponent,
  TranslatePipe,
} from '@shared';
import { AccountingApiService, ListData } from '../core/accounting-api.service';
import { extractApiError } from '../core/accounting-display.util';
import { buildOfficePreviewHref, openInOfficeWebApp, toAbsoluteSameOriginUrl } from '../core/accounting-office-helper';

const EMAIL_RE = /^[^\s@]+@[^\s@]+\.[^\s@]+$/;

interface RenderedDoc {
  snapshot_id: string;
  document_code: string;
  format: string;
  watermarked: boolean;
  download_url?: string;
  file_name?: string;
}

interface DocHistoryItem {
  snapshot_id: string;
  document_code: string;
  format: string;
  file_name: string;
  download_url?: string;
  created_at?: string;
}

@Component({
  selector: 'app-accounting-doc-output-drawer',
  standalone: true,
  imports: [
    CommonModule,
    DatePipe,
    DrawerComponent,
    FormGridComponent,
    SharpInputComponent,
    SharpSelectComponent,
    SharpButtonComponent,
    BadgeComponent,
    IconComponent,
    TranslatePipe,
  ],
  changeDetection: ChangeDetectionStrategy.OnPush,
  templateUrl: './accounting-doc-output-drawer.component.html',
})
export class AccountingDocOutputDrawerComponent implements OnInit {
  private api = inject(AccountingApiService);
  private http = inject(HttpClient);
  private i18n = inject(I18nService);

  readonly entityType = input.required<string>();
  readonly entityId = input.required<string>();
  readonly closed = output<void>();
  readonly notified = output<string>();

  readonly busy = signal(false);
  readonly errorText = signal('');
  readonly recipientError = signal('');
  readonly templateCode = signal('');
  readonly format = signal('PDF');
  readonly language = signal<string>(this.i18n.currentLang());
  readonly recipient = signal('');
  readonly rendered = signal<RenderedDoc | null>(null);
  readonly history = signal<DocHistoryItem[]>([]);
  readonly officeFallbackUrl = signal<string | null>(null);
  readonly emailStatus = signal('');

  readonly templateOptions = computed<SelectOption[]>(() => [
    { value: '', label: this.i18n.t('ACC_DOC_TEMPLATE_DEFAULT') },
    { value: `ACC_TPL_${this.entityType().toUpperCase()}`, label: `ACC_TPL_${this.entityType().toUpperCase()}` },
  ]);

  readonly formatOptions: SelectOption[] = [
    { value: 'PDF', label: 'PDF' },
    { value: 'DOCX', label: 'DOCX' },
    { value: 'XLSX', label: 'XLSX' },
  ];

  readonly langOptions: SelectOption[] = LANGUAGES.map((l) => ({
    value: l.code,
    label: l.nativeName,
  }));

  ngOnInit(): void {
    this.loadHistory();
  }

  loadHistory(): void {
    this.api.get<ListData<DocHistoryItem>>(`/documents/${this.entityType()}/${this.entityId()}/history`).subscribe({
      next: (res) => this.history.set(res?.data?.items ?? []),
      error: () => this.history.set([]),
    });
  }

  render(): void {
    this.busy.set(true);
    this.errorText.set('');
    this.officeFallbackUrl.set(null);
    const tpl = this.templateCode().trim();
    const qs = tpl
      ? `?format=${encodeURIComponent(this.format())}&template_code=${encodeURIComponent(tpl)}`
      : `?format=${encodeURIComponent(this.format())}`;
    this.api.post<RenderedDoc>(`/documents/${this.entityType()}/${this.entityId()}/render${qs}`, {}).subscribe({
      next: (res) => {
        this.busy.set(false);
        this.rendered.set(res?.data ?? null);
        this.notified.emit('ACC_COMMON_TOAST_RENDERED');
        this.loadHistory();
      },
      error: (err) => {
        this.busy.set(false);
        this.errorText.set(extractApiError(this.i18n, err));
      },
    });
  }

  fileNameFor(doc: { document_code: string; format: string; file_name?: string }): string {
    if (doc.file_name && /\.[a-z0-9]+$/i.test(doc.file_name)) return doc.file_name;
    return `${doc.document_code || 'document'}.${(doc.format || 'pdf').toLowerCase()}`;
  }

  openOffice(downloadUrl: string | undefined, fileName: string): void {
    if (!downloadUrl) return;
    const result = openInOfficeWebApp(downloadUrl, fileName);
    if (!result.opened && result.url) {
      this.officeFallbackUrl.set(result.url);
    }
  }

  officeHref(downloadUrl: string | undefined, fileName: string): string | null {
    return downloadUrl ? buildOfficePreviewHref(downloadUrl, fileName) : null;
  }

  download(downloadUrl: string | undefined, fileName: string): void {
    if (!downloadUrl) return;
    const abs = toAbsoluteSameOriginUrl(downloadUrl);
    if (!abs) return;
    this.http.get(abs, { responseType: 'blob' }).subscribe({
      next: (blob) => {
        const objUrl = URL.createObjectURL(blob);
        const a = document.createElement('a');
        a.href = objUrl;
        a.download = fileName || 'document';
        document.body.appendChild(a);
        a.click();
        document.body.removeChild(a);
        setTimeout(() => URL.revokeObjectURL(objUrl), 5000);
      },
      error: (err) => this.errorText.set(extractApiError(this.i18n, err)),
    });
  }

  sendEmail(): void {
    const email = this.recipient().trim();
    if (!EMAIL_RE.test(email)) {
      this.recipientError.set(this.i18n.t('ACC_DOC_EMAIL_INVALID'));
      return;
    }
    this.busy.set(true);
    this.errorText.set('');
    this.api.post<any>(`/documents/${this.entityType()}/${this.entityId()}/email`, {
      recipient: email,
      language: this.language(),
      template_code: this.templateCode() || undefined,
    }).subscribe({
      next: () => {
        this.busy.set(false);
        this.emailStatus.set(email);
        this.notified.emit('ACC_DOC_EMAIL_SENT');
      },
      error: (err) => {
        this.busy.set(false);
        this.errorText.set(extractApiError(this.i18n, err));
      },
    });
  }
}
