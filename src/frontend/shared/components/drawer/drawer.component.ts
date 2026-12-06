import { Component, DestroyRef, ElementRef, HostListener, effect, inject, input, output, signal, viewChild } from '@angular/core';
import { CommonModule } from '@angular/common';
import { TranslatePipe } from '../../i18n';
import { IconComponent } from '../icon/icon.component';

const FOCUSABLE_SELECTOR = [
  'a[href]',
  'button:not([disabled])',
  'textarea:not([disabled])',
  'input:not([disabled]):not([type="hidden"])',
  'select:not([disabled])',
  '[tabindex]:not([tabindex="-1"])'
].join(', ');

@Component({
  selector: 'app-drawer',
  standalone: true,
  imports: [CommonModule, TranslatePipe, IconComponent],
  templateUrl: './drawer.component.html'
})
export class DrawerComponent {
  private static openStack: DrawerComponent[] = [];

  isOpen = input<boolean>(false);
  /** Stable panel id; when provided, title and close ids derive from it. */
  panelId = input<string>('');
  title = input<string>('');
  subtitle = input<string>('');
  width = input<string>('w-screen max-w-md');
  zIndex = input<number>(50);
  closeOnEscape = input<boolean>(true);
  shiftLeft = input<boolean>(false);
  /** Which edge the panel slides from. Defaults to the inline end (right in LTR). */
  side = input<'start' | 'end'>('end');

  close = output<void>();

  /** Legacy fallback for consumers that have not migrated to `panelId` yet. */
  private readonly fallbackTitleId = `drawer-title-${Math.random().toString(36).substring(2, 9)}`;

  get titleId(): string {
    return this.panelId() ? `${this.panelId()}-title` : this.fallbackTitleId;
  }

  get closeId(): string | null {
    return this.panelId() ? `${this.panelId()}-close` : null;
  }

  private panel = viewChild<ElementRef<HTMLElement>>('panel');
  private previouslyFocused: HTMLElement | null = null;
  private wasOpen = false;
  /** Bumped whenever the open stack changes so `panelClasses()` re-evaluates. */
  private readonly stackTick = signal(0);

  constructor() {
    inject(DestroyRef).onDestroy(() => {
      DrawerComponent.openStack = DrawerComponent.openStack.filter(drawer => drawer !== this);
    });

    effect(() => {
      const open = this.isOpen();
      if (open === this.wasOpen) {
        return;
      }
      this.wasOpen = open;

      if (open) {
        this.previouslyFocused = document.activeElement instanceof HTMLElement ? document.activeElement : null;
        DrawerComponent.openStack = DrawerComponent.openStack.filter(drawer => drawer !== this);
        DrawerComponent.openStack.push(this);
        this.stackTick.update(value => value + 1);
        queueMicrotask(() => this.focusFirstElement());
      } else {
        DrawerComponent.openStack = DrawerComponent.openStack.filter(drawer => drawer !== this);
        this.stackTick.update(value => value + 1);
        this.restoreFocus();
      }
    });
  }

  private get isTopMost(): boolean {
    return DrawerComponent.openStack[DrawerComponent.openStack.length - 1] === this;
  }

  panelClasses(): string {
    const base = 'rounded-container bg-surface border-default shadow-2xl flex flex-col transform transition-transform ease-in-out duration-300';
    // Shift towards the inline-start only when another drawer is stacked ON TOP
    // (so the lower drawer peeks out). A top-most drawer stays flush to its edge.
    const hasDrawerAbove = this.stackTick() >= 0
      && DrawerComponent.openStack[DrawerComponent.openStack.length - 1] !== this;
    const shift = this.shiftLeft() && hasDrawerAbove
      ? (this.side() === 'start'
          ? 'translate-x-[30px] rtl:-translate-x-[30px]'
          : '-translate-x-[30px] rtl:translate-x-[30px]')
      : 'translate-x-0';
    const border = this.side() === 'start' ? 'border-e' : 'border-s';
    return `${base} ${border} ${this.width()} ${shift}`.trim();
  }

  onClose() {
    this.close.emit();
  }

  onBackdropClick() {
    this.close.emit();
  }

  @HostListener('document:keydown', ['$event'])
  handleDocumentKeydown(event: KeyboardEvent) {
    if (!this.isOpen() || !this.isTopMost) {
      return;
    }

    if (event.key === 'Escape') {
      if (this.closeOnEscape()) {
        event.preventDefault();
        this.close.emit();
      }
      return;
    }

    if (event.key === 'Tab') {
      this.trapTab(event);
    }
  }

  private getFocusableElements(): HTMLElement[] {
    const panel = this.panel()?.nativeElement;
    if (!panel) {
      return [];
    }
    return Array.from(panel.querySelectorAll<HTMLElement>(FOCUSABLE_SELECTOR))
      .filter(element => !element.hasAttribute('disabled') && element.tabIndex !== -1);
  }

  private focusFirstElement() {
    if (!this.isOpen()) {
      return;
    }
    const [first] = this.getFocusableElements();
    first?.focus();
  }

  private trapTab(event: KeyboardEvent) {
    const panel = this.panel()?.nativeElement;
    if (!panel) {
      return;
    }

    const focusables = this.getFocusableElements();
    if (focusables.length === 0) {
      event.preventDefault();
      panel.focus();
      return;
    }

    const first = focusables[0];
    const last = focusables[focusables.length - 1];
    const active = document.activeElement as HTMLElement | null;
    const inside = !!active && panel.contains(active);

    if (event.shiftKey) {
      if (!inside || active === first) {
        event.preventDefault();
        last.focus();
      }
    } else if (!inside || active === last) {
      event.preventDefault();
      first.focus();
    }
  }

  private restoreFocus() {
    const target = this.previouslyFocused;
    this.previouslyFocused = null;
    if (target && document.contains(target)) {
      queueMicrotask(() => target.focus());
    }
  }
}
