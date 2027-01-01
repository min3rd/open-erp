import {
  AfterViewInit,
  ChangeDetectionStrategy,
  Component,
  ElementRef,
  ViewChild,
  input,
  output,
  signal,
} from '@angular/core';
import { CommonModule } from '@angular/common';
import { BadgeComponent, IconComponent, SharpButtonComponent, TranslatePipe } from '@shared';

export interface ProofPayload {
  photoDataUrl: string | null;
  signatureDataUrl: string | null;
}

@Component({
  selector: 'app-purchasing-proof-capture',
  standalone: true,
  imports: [CommonModule, SharpButtonComponent, BadgeComponent, IconComponent, TranslatePipe],
  changeDetection: ChangeDetectionStrategy.OnPush,
  templateUrl: './purchasing-proof-capture.component.html',
  host: { class: 'block min-w-0 w-full' },
})
export class PurchasingProofCaptureComponent implements AfterViewInit {
  @ViewChild('sigCanvas') sigCanvas?: ElementRef<HTMLCanvasElement>;

  readonly prefix = input.required<string>();
  readonly proofChange = output<ProofPayload>();

  readonly photoDataUrl = signal<string | null>(null);
  readonly signatureDataUrl = signal<string | null>(null);
  private drawing = false;
  private ctx: CanvasRenderingContext2D | null = null;

  ngAfterViewInit(): void {
    const canvas = this.sigCanvas?.nativeElement;
    if (!canvas) return;
    canvas.width = canvas.offsetWidth || 400;
    canvas.height = 120;
    this.ctx = canvas.getContext('2d');
    if (this.ctx) {
      this.ctx.strokeStyle = '#171717';
      this.ctx.lineWidth = 2;
      this.ctx.lineCap = 'round';
    }
  }

  onPhotoSelected(event: Event): void {
    const inputEl = event.target as HTMLInputElement;
    const file = inputEl.files?.[0];
    if (!file) return;
    const reader = new FileReader();
    reader.onload = () => {
      const result = typeof reader.result === 'string' ? reader.result : null;
      this.photoDataUrl.set(result);
      this.emit();
    };
    reader.readAsDataURL(file);
  }

  clearPhoto(): void {
    this.photoDataUrl.set(null);
    this.emit();
  }

  startDraw(event: PointerEvent): void {
    const canvas = this.sigCanvas?.nativeElement;
    if (!canvas || !this.ctx) return;
    this.drawing = true;
    const rect = canvas.getBoundingClientRect();
    this.ctx.beginPath();
    this.ctx.moveTo(event.clientX - rect.left, event.clientY - rect.top);
    canvas.setPointerCapture?.(event.pointerId);
  }

  draw(event: PointerEvent): void {
    if (!this.drawing || !this.ctx || !this.sigCanvas) return;
    const rect = this.sigCanvas.nativeElement.getBoundingClientRect();
    this.ctx.lineTo(event.clientX - rect.left, event.clientY - rect.top);
    this.ctx.stroke();
  }

  endDraw(): void {
    if (!this.drawing || !this.sigCanvas) return;
    this.drawing = false;
    this.signatureDataUrl.set(this.sigCanvas.nativeElement.toDataURL('image/png'));
    this.emit();
  }

  clearSignature(): void {
    const canvas = this.sigCanvas?.nativeElement;
    if (canvas && this.ctx) {
      this.ctx.clearRect(0, 0, canvas.width, canvas.height);
    }
    this.signatureDataUrl.set(null);
    this.emit();
  }

  private emit(): void {
    this.proofChange.emit({
      photoDataUrl: this.photoDataUrl(),
      signatureDataUrl: this.signatureDataUrl(),
    });
  }
}
