import { CommonModule } from '@angular/common';
import { ChangeDetectionStrategy, Component, ElementRef, ViewChild, input, output, signal } from '@angular/core';
import { BadgeComponent, IconComponent, SharpButtonComponent, TranslatePipe } from '@shared';

export interface AccProofPayload {
  photoDataUrl: string | null;
  signatureDataUrl: string | null;
}

@Component({
  selector: 'app-accounting-proof-capture',
  standalone: true,
  imports: [CommonModule, BadgeComponent, IconComponent, SharpButtonComponent, TranslatePipe],
  changeDetection: ChangeDetectionStrategy.OnPush,
  templateUrl: './accounting-proof-capture.component.html',
})
export class AccountingProofCaptureComponent {
  readonly prefix = input<string>('accounting');
  readonly proofChange = output<AccProofPayload>();

  @ViewChild('sigCanvas') sigCanvas?: ElementRef<HTMLCanvasElement>;

  readonly photoDataUrl = signal<string | null>(null);
  readonly signatureDataUrl = signal<string | null>(null);
  private drawing = false;

  onPhotoSelected(event: Event): void {
    const inputEl = event.target as HTMLInputElement;
    const file = inputEl.files?.[0];
    if (!file) return;
    const reader = new FileReader();
    reader.onload = () => {
      this.photoDataUrl.set(typeof reader.result === 'string' ? reader.result : null);
      this.emit();
    };
    reader.readAsDataURL(file);
  }

  clearPhoto(): void {
    this.photoDataUrl.set(null);
    this.emit();
  }

  startDraw(ev: PointerEvent): void {
    const canvas = this.sigCanvas?.nativeElement;
    if (!canvas) return;
    const rect = canvas.getBoundingClientRect();
    canvas.width = rect.width || 300;
    canvas.height = rect.height || 120;
    const ctx = canvas.getContext('2d');
    if (!ctx) return;
    this.drawing = true;
    ctx.strokeStyle = '#111827';
    ctx.lineWidth = 2;
    ctx.beginPath();
    ctx.moveTo(ev.clientX - rect.left, ev.clientY - rect.top);
  }

  draw(ev: PointerEvent): void {
    if (!this.drawing) return;
    const canvas = this.sigCanvas?.nativeElement;
    const ctx = canvas?.getContext('2d');
    if (!canvas || !ctx) return;
    const rect = canvas.getBoundingClientRect();
    ctx.lineTo(ev.clientX - rect.left, ev.clientY - rect.top);
    ctx.stroke();
  }

  endDraw(): void {
    if (!this.drawing) return;
    this.drawing = false;
    const canvas = this.sigCanvas?.nativeElement;
    if (canvas) {
      this.signatureDataUrl.set(canvas.toDataURL('image/png'));
      this.emit();
    }
  }

  clearSignature(): void {
    const canvas = this.sigCanvas?.nativeElement;
    const ctx = canvas?.getContext('2d');
    if (canvas && ctx) ctx.clearRect(0, 0, canvas.width, canvas.height);
    this.signatureDataUrl.set(null);
    this.emit();
  }

  private emit(): void {
    this.proofChange.emit({ photoDataUrl: this.photoDataUrl(), signatureDataUrl: this.signatureDataUrl() });
  }
}
