import { CommonModule } from '@angular/common';
import { Component, Input, OnInit, inject, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import {
  BadgeComponent,
  ColorVariant,
  FormActionsComponent,
  FormGridComponent,
  I18nService,
  IconComponent,
  PageHeaderComponent,
  SharpButtonComponent,
  SharpTextareaComponent,
  TranslatePipe
} from '@shared';
import { QrVerifyResult } from '../models/doctpl.model';
import { DoctplErrorPipe, DoctplLabelPipe } from '../pipes/doctpl-label.pipe';
import { DoctplService } from '../services/doctpl.service';

@Component({
  selector: 'app-doctpl-verify',
  standalone: true,
  imports: [CommonModule, FormsModule, TranslatePipe, DoctplLabelPipe, DoctplErrorPipe, BadgeComponent, IconComponent, SharpButtonComponent, PageHeaderComponent, FormGridComponent, FormActionsComponent, SharpTextareaComponent],
  templateUrl: './verify.component.html',
})
export class VerifyComponent implements OnInit {
  private api = inject(DoctplService);
  private i18n = inject(I18nService);

  @Input() token = '';

  readonly input = signal('');
  readonly result = signal<QrVerifyResult | null>(null);
  readonly loading = signal(false);
  readonly error = signal('');

  ngOnInit(): void {
    this.input.set(this.token);
    if (this.token) {
      this.verify();
    }
  }

  verify(): void {
    const token = this.input().trim();
    if (!token) {
      this.error.set('doctpl.error.tokenRequired');
      return;
    }
    this.loading.set(true);
    this.error.set('');
    this.api.verifyToken(token).subscribe({
      next: (response) => {
        this.loading.set(false);
        this.result.set(response.data ?? null);
      },
      error: (error) => {
        this.loading.set(false);
        this.error.set(error?.code ?? 'doctpl.error.invalidToken');
      },
    });
  }

  variant(status: string | undefined): ColorVariant {
    switch (status) {
      case 'VALID': return ColorVariant.SUCCESS;
      case 'STALE_MODIFIED':
      case 'SOURCE_CANCELLED': return ColorVariant.DANGER;
      case 'REVOKED': return ColorVariant.WARNING;
      default: return ColorVariant.DEFAULT;
    }
  }

  formatDate(value: string | null | undefined): string {
    return value ? new Date(value).toLocaleString() : this.i18n.t('doctpl.common.none');
  }
}
