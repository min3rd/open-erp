import { Component, DestroyRef, ElementRef, HostListener, effect, inject, input, output, signal, viewChild } from '@angular/core';
import { CommonModule } from '@angular/common';
import { TranslatePipe } from '../../i18n';
import { focusFirstElement, getFocusableElements, trapTabKey } from '../../utils/focus-trap';
import { IconComponent } from '../icon/icon.component';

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
  /** Optional explicit close-button id; defaults to `<panelId>-close`. */
  closeButtonId = input<string>('');
  title = input<string>('');
  subtitle = input<string>('');
  width = input<string>('w-screen max-w-md');
  zIndex = input<number>(50);
  closeOnEscape = input<boolean>(true);
  shiftLeft = input<boolean>(false);
  /** Which edge the panel slides from. Defaults to the inline end (right in LTR). */
  side = input<'start' | 'end'>('end');

  close = output<void>();

  get titleId(): string | null {
    return this.panelId() ? `${this.panelId()}-title` : null;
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
    const base = 'rounded-container bg-surface border-default shadow-2xl flex min-w-0 flex-col transform transition-transform ease-in-out duration-300 pb-[env(safe-area-inset-bottom)]';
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
    return getFocusableElements(this.panel()?.nativeElement);
  }

  private focusFirstElement() {
    if (!this.isOpen()) {
      return;
    }
    focusFirstElement(this.panel()?.nativeElement);
  }

  private trapTab(event: KeyboardEvent) {
    const panel = this.panel()?.nativeElement;
    if (!panel) {
      return;
    }
    trapTabKey(event, panel);
  }

  private restoreFocus() {
    const target = this.previouslyFocused;
    this.previouslyFocused = null;
    if (target && document.contains(target)) {
      queueMicrotask(() => target.focus());
    }
  }
}
