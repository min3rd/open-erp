import {
  ChangeDetectionStrategy,
  Component,
  computed,
  inject,
  input,
  output,
  signal,
} from '@angular/core';
import { CommonModule } from '@angular/common';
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
import { PurchasingApiService } from '../core/purchasing-api.service';
import { extractApiError } from '../core/purchasing-display.util';

const EMAIL_RE = /^[^\s@]+@[^\s@]+\.[^\s@]+$/;

@Component({
  selector: 'app-purchasing-doc-output-drawer',
  standalone: true,
  imports: [
    CommonModule,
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
  templateUrl: './purchasing-doc-output-drawer.component.html',
})
export class PurchasingDocOutputDrawerComponent {
  private api = inject(PurchasingApiService);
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
  readonly rendered = signal<{ snapshot_id: string; document_code: string; format: string; watermarked: boolean } | null>(null);
  readonly emailStatus = signal('');

  readonly templateOptions = computed<SelectOption[]>(() => [
    { value: '', label: this.i18n.t('PUR_DOC_TEMPLATE_DEFAULT') },
    { value: `PUR_TPL_${this.entityType().toUpperCase()}`, label: `PUR_TPL_${this.entityType().toUpperCase()}` },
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

  render(): void {
    this.busy.set(true);
    this.errorText.set('');
    this.api.post<any>(
      `/documents/${this.entityType()}/${this.entityId()}/render?format=${this.format()}`,
      {},
    ).subscribe({
      next: (res) => {
        this.busy.set(false);
        this.rendered.set(res?.data ?? null);
        this.notified.emit('PUR_COMMON_TOAST_RENDERED');
      },
      error: (err) => {
        this.busy.set(false);
        this.errorText.set(extractApiError(this.i18n, err));
      },
    });
  }

  download(): void {
    const snap = this.rendered()?.snapshot_id;
    if (!snap) return;
    this.busy.set(true);
    this.errorText.set('');
    this.api.get<any>(`/documents/${snap}/download-url`).subscribe({
      next: (res) => {
        this.busy.set(false);
        const url = res?.data?.url;
        if (url && typeof window !== 'undefined') {
          window.open(url, '_blank', 'noopener,noreferrer');
        }
      },
      error: (err) => {
        this.busy.set(false);
        this.errorText.set(extractApiError(this.i18n, err));
      },
    });
  }

  sendEmail(): void {
    const raw = this.recipient().trim();
    const list = raw.split(/[,;]+/).map((s) => s.trim()).filter(Boolean);
    if (!list.length) {
      this.recipientError.set(this.i18n.t('PUR_COMMON_REQUIRED'));
      return;
    }
    if (list.some((a) => !EMAIL_RE.test(a))) {
      this.recipientError.set(this.i18n.t('PUR_COMMON_INVALID_EMAIL'));
      return;
    }
    this.recipientError.set('');
    this.busy.set(true);
    this.errorText.set('');
    this.api.post<any>(`/documents/${this.entityType()}/${this.entityId()}/email`, {
      to: list,
      language: this.language(),
      format: this.format(),
      template_code: this.templateCode() || null,
      snapshot_id: this.rendered()?.snapshot_id ?? null,
    }).subscribe({
      next: (res) => {
        this.busy.set(false);
        this.emailStatus.set(String(res?.data?.status ?? 'QUEUED'));
        this.notified.emit('PUR_COMMON_TOAST_EMAIL_SENT');
      },
      error: (err) => {
        this.busy.set(false);
        this.errorText.set(extractApiError(this.i18n, err));
      },
    });
  }
}
