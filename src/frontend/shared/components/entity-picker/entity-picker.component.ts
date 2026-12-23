import {
  ChangeDetectionStrategy,
  Component,
  DestroyRef,
  ElementRef,
  HostListener,
  computed,
  inject,
  input,
  model,
  signal,
} from '@angular/core';
import { CommonModule } from '@angular/common';
import { Observable } from 'rxjs';
import { TranslatePipe } from '../../i18n/translate.pipe';
import { IconComponent } from '../icon/icon.component';
import { InfoTooltipComponent } from '../info-tooltip/info-tooltip.component';

export interface EntityPickerOption {
  id: string;
  code: string;
  name: string;
  inactive?: boolean;
}

function slug(value: string): string {
  return value.replace(/[^A-Za-z0-9_-]+/g, '-').replace(/^-+|-+$/g, '') || 'unknown';
}

/**
 * Shared async entity picker (name + code) with the standard field anatomy
 * (label row, 32px/40px control, 18px message row). The option list is an
 * inline dropdown anchored to the field — never a modal.
 *
 * Used for cross-entity references (employee/customer referrer, owner,
 * account/opportunity selection) so modules never build ad-hoc dropdowns.
 */
@Component({
  selector: 'app-entity-picker',
  standalone: true,
  imports: [CommonModule, TranslatePipe, IconComponent, InfoTooltipComponent],
  templateUrl: './entity-picker.component.html',
  changeDetection: ChangeDetectionStrategy.OnPush,
  host: { class: 'block min-w-0' },
})
export class EntityPickerComponent {
  private host = inject(ElementRef<HTMLElement>);
  private destroyRef = inject(DestroyRef);

  /** Stable id forwarded to the single native `<input>`. */
  inputId = input<string>('');
  /** Stable id for the dropdown panel; defaults to `<inputId>-panel`. */
  panelId = input<string>('');
  label = input<string>('');
  placeholderKey = input<string>('COMMON_SEARCH');
  required = input<boolean>(false);
  hint = input<string>('');
  infoTooltipKey = input<string>('');
  infoTooltipId = input<string>('');
  error = input<string | null>(null);
  errorId = input<string>('');
  reserveErrorSpace = input<boolean>(true);
  disabled = input<boolean>(false);
  ariaLabel = input<string>('');
  /** i18n key rendered as a badge when the selected option is inactive. */
  inactiveLabelKey = input<string>('');
  emptyKey = input<string>('COMMON_NO_DATA');
  errorKey = input<string>('COMMON_ERROR');
  /** Loads options for the typed query (debounced). */
  loader = input<((query: string) => Observable<EntityPickerOption[]>) | null>(null);
  selected = model<EntityPickerOption | null>(null);

  readonly open = signal(false);
  readonly query = signal('');
  readonly options = signal<EntityPickerOption[]>([]);
  readonly loading = signal(false);
  readonly loadFailed = signal(false);
  readonly activeIndex = signal(-1);

  private searchTimer?: ReturnType<typeof setTimeout>;
  private requestSeq = 0;

  readonly resolvedPanelId = computed(() => {
    if (this.panelId()) {
      return this.panelId();
    }
    return this.inputId() ? `${this.inputId()}-panel` : null;
  });

  readonly errorText = computed(() => (this.error() ?? '').trim());
  readonly hasError = computed(() => this.errorText().length > 0);
  readonly errorElementId = computed(() => {
    const explicit = this.errorId();
    if (explicit) {
      return explicit;
    }
    return this.inputId() ? `${this.inputId()}-error` : null;
  });

  readonly displayText = computed(() => {
    if (this.open()) {
      return this.query();
    }
    const selected = this.selected();
    return selected ? this.formatOption(selected) : '';
  });

  readonly listboxId = computed(() => {
    const panel = this.resolvedPanelId();
    return panel ? `${panel}-list` : null;
  });

  constructor() {
    this.destroyRef.onDestroy(() => {
      if (this.searchTimer) {
        clearTimeout(this.searchTimer);
      }
    });
  }

  formatOption(option: EntityPickerOption): string {
    if (option.code && option.name) {
      return `${option.code} - ${option.name}`;
    }
    return option.name || option.code || '';
  }

  optionId(option: EntityPickerOption): string | null {
    const panel = this.resolvedPanelId();
    return panel ? `${panel}-option-${slug(option.id)}` : null;
  }

  onFocus(): void {
    if (this.disabled()) {
      return;
    }
    this.openDropdown();
  }

  openDropdown(): void {
    if (this.open()) {
      return;
    }
    this.open.set(true);
    this.activeIndex.set(-1);
    this.load(this.query());
  }

  closeDropdown(): void {
    if (!this.open()) {
      return;
    }
    this.open.set(false);
    this.activeIndex.set(-1);
    this.query.set('');
  }

  onInput(event: Event): void {
    const value = (event.target as HTMLInputElement).value;
    this.query.set(value);
    this.activeIndex.set(-1);
    if (!this.open()) {
      this.open.set(true);
    }
    if (this.searchTimer) {
      clearTimeout(this.searchTimer);
    }
    this.searchTimer = setTimeout(() => this.load(value), 250);
  }

  onKeydown(event: KeyboardEvent): void {
    if (this.disabled()) {
      return;
    }
    switch (event.key) {
      case 'ArrowDown':
        event.preventDefault();
        if (!this.open()) {
          this.openDropdown();
        } else {
          this.move(1);
        }
        break;
      case 'ArrowUp':
        event.preventDefault();
        if (this.open()) {
          this.move(-1);
        }
        break;
      case 'Enter':
        if (this.open()) {
          event.preventDefault();
          this.activateCurrent();
        }
        break;
      case 'Escape':
        if (this.open()) {
          event.preventDefault();
          event.stopPropagation();
          this.closeDropdown();
        }
        break;
      default:
        break;
    }
  }

  select(option: EntityPickerOption): void {
    this.selected.set(option);
    this.query.set('');
    this.open.set(false);
    this.activeIndex.set(-1);
  }

  clear(event: Event): void {
    event.stopPropagation();
    this.selected.set(null);
    this.query.set('');
    this.activeIndex.set(-1);
    this.options.set([]);
    this.loadFailed.set(false);
  }

  @HostListener('document:click', ['$event'])
  onDocumentClick(event: MouseEvent): void {
    if (this.open() && !this.host.nativeElement.contains(event.target as Node)) {
      this.closeDropdown();
    }
  }

  private load(query: string): void {
    const loader = this.loader();
    if (!loader) {
      this.options.set([]);
      this.loadFailed.set(false);
      this.loading.set(false);
      return;
    }
    const seq = ++this.requestSeq;
    this.loading.set(true);
    this.loadFailed.set(false);
    loader(query.trim()).subscribe({
      next: (items) => {
        if (seq !== this.requestSeq) {
          return;
        }
        this.options.set(items ?? []);
        this.loading.set(false);
        this.activeIndex.set(-1);
      },
      error: () => {
        if (seq !== this.requestSeq) {
          return;
        }
        this.options.set([]);
        this.loading.set(false);
        this.loadFailed.set(true);
      },
    });
  }

  private activateCurrent(): void {
    const options = this.options();
    if (!options.length) {
      return;
    }
    const index = this.activeIndex() >= 0 ? this.activeIndex() : 0;
    this.select(options[index]);
  }

  private move(step: number): void {
    const total = this.options().length;
    if (!total) {
      return;
    }
    const current = this.activeIndex();
    const next = current < 0 ? (step > 0 ? 0 : total - 1) : (current + step + total) % total;
    this.activeIndex.set(next);
  }
}
