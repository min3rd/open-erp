import { Injectable, signal } from '@angular/core';

export interface DoctplToast {
  id: number;
  kind: 'success' | 'error' | 'info';
  code: string;
  params?: Record<string, unknown>;
}

@Injectable({ providedIn: 'root' })
export class DoctplUiService {
  private counter = 0;
  readonly toast = signal<DoctplToast | null>(null);
  readonly copying = signal<string>('');

  success(code: string, params?: Record<string, unknown>): void {
    this.show({ kind: 'success', code, params });
  }

  error(code: string, params?: Record<string, unknown>): void {
    this.show({ kind: 'error', code, params });
  }

  info(code: string, params?: Record<string, unknown>): void {
    this.show({ kind: 'info', code, params });
  }

  clear(): void {
    this.toast.set(null);
  }

  async copy(text: string, code = 'doctpl.toast.copied'): Promise<void> {
    this.copying.set(text);
    try {
      await navigator.clipboard.writeText(text);
    } catch {
      const area = document.createElement('textarea');
      area.value = text;
      area.style.position = 'fixed';
      area.style.opacity = '0';
      document.body.appendChild(area);
      area.select();
      document.execCommand('copy');
      area.remove();
    } finally {
      this.copying.set('');
      this.success(code, { value: text });
    }
  }

  private show(toast: Omit<DoctplToast, 'id'>): void {
    const id = ++this.counter;
    this.toast.set({ ...toast, id });
    setTimeout(() => {
      if (this.toast()?.id === id) {
        this.toast.set(null);
      }
    }, 3200);
  }
}
