import { Component, input, output } from '@angular/core';
import { CommonModule } from '@angular/common';
import { ColorVariant, SizeVariant, ShapeVariant, ButtonType } from '../../enums';
import { IconComponent } from '../icon/icon.component';

@Component({
  selector: 'app-sharp-button',
  standalone: true,
  imports: [CommonModule, IconComponent],
  templateUrl: './sharp-button.component.html'
})
export class SharpButtonComponent {
  /** Stable id forwarded to the single native `<button>`. */
  buttonId = input<string>('');
  /** TASK-684: translated accessible name for icon-only buttons; empty by default. */
  ariaLabel = input<string>('');
  /** Optional stable QA hook forwarded to the single native `<button>`. */
  dataTestId = input<string>('');
  /** Optional translated tooltip forwarded to the native button (e.g. disabled reason). */
  title = input<string>('');
  /** ARIA disclosure state forwarded to the native `<button>`. */
  ariaExpanded = input<boolean | null>(null);
  /** ARIA controlled region id forwarded to the native `<button>`. */
  ariaControls = input<string>('');
  /** ARIA current token (`page`, `step`, ...) forwarded to the native `<button>`. */
  ariaCurrent = input<string>('');
  type = input<ButtonType | 'button' | 'submit' | 'reset'>(ButtonType.BUTTON);
  variant = input<ColorVariant | 'primary' | 'secondary' | 'danger' | 'ghost' | 'outline'>(ColorVariant.PRIMARY);
  size = input<SizeVariant | 'sm' | 'md' | 'lg'>(SizeVariant.MD);
  /** Explicit override; the default follows the theme control radius token. */
  shape = input<ShapeVariant | 'sharp' | 'soft'>(ShapeVariant.SOFT);
  disabled = input<boolean>(false);
  loading = input<boolean>(false);
  fullWidth = input<boolean>(false);

  clicked = output<MouseEvent>();

  onClick(event: MouseEvent) {
    if (!this.disabled() && !this.loading()) {
      this.clicked.emit(event);
    }
  }

  buttonClasses(): string {
    const base = 'op-press inline-flex items-center justify-center whitespace-nowrap font-medium transition-colors select-none focus:outline-none focus:ring-1 focus:ring-muted disabled:opacity-50 disabled:cursor-not-allowed cursor-pointer min-h-10 sm:min-h-0';

    const shape = this.shape() as string;
    const shapeCls = shape === ShapeVariant.SHARP || shape === 'sharp' ? 'rounded-none' : 'rounded-control';

    let sizeCls = 'px-3 py-1.5 text-xs';
    if (this.size() === SizeVariant.SM || (this.size() as string) === 'sm') {
      sizeCls = 'px-2 py-1 text-[11px]';
    } else if (this.size() === SizeVariant.LG || (this.size() as string) === 'lg') {
      sizeCls = 'px-4 py-2 text-sm';
    }

    let variantCls = '';
    const v = this.variant() as string;
    switch (v) {
      case ColorVariant.PRIMARY:
      case 'primary':
        variantCls = 'bg-accent text-accent-contrast hover:bg-accent/90 border border-transparent';
        break;
      case ColorVariant.SECONDARY:
      case 'secondary':
        variantCls = 'bg-surface-muted text-ink hover:bg-default border border-default';
        break;
      case ColorVariant.OUTLINE:
      case 'outline':
        variantCls = 'bg-transparent text-ink hover:bg-surface-muted border border-default';
        break;
      case ColorVariant.DANGER:
      case 'danger':
        variantCls = 'bg-red-600 text-white hover:bg-red-700 border border-transparent';
        break;
      case ColorVariant.GHOST:
      case 'ghost':
        variantCls = 'bg-transparent text-ink hover:bg-surface-muted border border-transparent';
        break;
    }

    const widthCls = this.fullWidth() ? 'w-full' : '';

    return `${base} ${shapeCls} ${sizeCls} ${variantCls} ${widthCls}`.trim();
  }
}
