import { CommonModule } from '@angular/common';
import { ChangeDetectionStrategy, Component, computed, inject, input, output, signal } from '@angular/core';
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
import { AccountingApiService } from '../core/accounting-api.service';
import { extractApiError } from '../core/accounting-display.util';

const EMAIL_RE = /^[^\s@]+@[^\s@]+\.[^\s@]+$/;

@Component({
  selector: 'app-accounting-doc-output-drawer',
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
  templateUrl: './accounting-doc-output-drawer.component.html',
})
export class AccountingDocOutputDrawerComponent {
  private api = inject(AccountingApiService);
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
  readonly rendered = signal<{ snapshot_id: string; document_code: string; format: string; watermarked: boolean; download_url?: string } | null>(null);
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

  render(): void {
    this.busy.set(true);
    this.errorText.set('');
    this.api.post<any>(`/documents/${this.entityType()}/${this.entityId()}/render?format=${this.format()}`, {}).subscribe({
      next: (res) => {
        this.busy.set(false);
        this.rendered.set(res?.data ?? null);
        this.notified.emit('ACC_COMMON_TOAST_RENDERED');
      },
      error: (err) => {
        this.busy.set(false);
        this.errorText.set(extractApiError(this.i18n, err));
      },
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
