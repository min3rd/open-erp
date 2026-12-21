import {
  ChangeDetectionStrategy,
  Component,
  OnDestroy,
  computed,
  effect,
  inject,
  input,
  output,
  signal,
} from '@angular/core';
import { CommonModule } from '@angular/common';
import { Subject, Subscription, debounceTime, distinctUntilChanged, switchMap } from 'rxjs';
import {
  SharpButtonComponent,
  SkeletonComponent,
  TranslatePipe
} from '@shared';
import { InventoryApiService, SkuDto } from '../core/inventory-api.service';

export interface SkuSelection {
  skuId: string;
  skuCode: string;
  name: string;
  baseUom: string | null;
  trackingMode: string;
}

/**
 * Plugin-owned SKU autocomplete (DES-UI §4.2 / §3.2). Data comes from this
 * plugin's typed `listSkus({q,page,size})` (matches code/barcode/name):
 * no SQL strings, no cross-plugin REST, no fixed page-size shortcut (loadMore
 * walks the filtered result). `inputId` is forwarded to exactly one native
 * `<input>`; there is no `id` input.
 */
@Component({
  selector: 'app-inventory-sku-picker',
  standalone: true,
  imports: [CommonModule, SharpButtonComponent, SkeletonComponent, TranslatePipe],
  changeDetection: ChangeDetectionStrategy.OnPush,
  templateUrl: './inventory-sku-picker.component.html',
  host: { class: 'block min-w-0' },
})
export class InventorySkuPickerComponent implements OnDestroy {
  private api = inject(InventoryApiService);

  /** Full stable id of the single native input, e.g. `inventory-receipt-sku-picker-<lineId>`. */
  readonly inputId = input.required<string>();
  readonly labelKey = input('inventory.col.sku');
  readonly placeholderKey = input('inventory.sku.picker.placeholder');
  readonly ariaLabel = input('');
  readonly disabled = input(false);
  /** Existing line's catalog code/id, shown on first render (never free text). */
  readonly initialCode = input('');
  readonly initialSkuId = input('');
  readonly reserveErrorSpace = input(true);

  readonly selected = output<SkuSelection>();
  /** Free text that did not match a catalog code — rejected, never used as a key. */
  readonly rejected = output<string>();
  readonly error = output<string>();

  readonly query = signal('');
  readonly options = signal<SkuDto[]>([]);
  readonly open = signal(false);
  readonly loading = signal(false);
  readonly highlighted = signal(0);
  readonly page = signal(0);
  readonly totalPages = signal(0);
  readonly errorKey = signal('');
  private chosen = signal<SkuSelection | null>(null);

  private readonly pageSize = 20;
  private readonly search$ = new Subject<string>();
  private readonly subscription: Subscription;
  private blurTimer: ReturnType<typeof setTimeout> | null = null;

  readonly listId = computed(() => `${this.inputId()}-list`);
  readonly moreId = computed(() => `${this.inputId()}-more`);
  readonly loadingId = computed(() => `${this.inputId()}-loading`);
  readonly emptyId = computed(() => `${this.inputId()}-empty`);
  readonly errorId = computed(() => `${this.inputId()}-error`);

  constructor() {
    effect(() => {
      const code = this.initialCode();
      const id = this.initialSkuId();
      if (code && !this.query()) {
        this.query.set(code);
        this.chosen.set({
          skuId: id, skuCode: code, name: '', baseUom: null, trackingMode: '',
        });
      }
    });
    this.subscription = this.search$.pipe(
      debounceTime(250),
      distinctUntilChanged(),
      switchMap((q) => {
        this.loading.set(true);
        this.errorKey.set('');
        this.page.set(0);
        return this.api.listSkus({ q, page: 0, size: this.pageSize });
      }),
    ).subscribe({
      next: (res) => {
        this.options.set(res.data?.items ?? []);
        this.totalPages.set(res.data?.total_pages ?? 0);
        this.highlighted.set(0);
        this.loading.set(false);
      },
      error: () => {
        this.options.set([]);
        this.totalPages.set(0);
        this.loading.set(false);
        this.errorKey.set('inventory.error.INTERNAL_SERVER_ERROR');
        this.error.emit('inventory.error.INTERNAL_SERVER_ERROR');
      },
    });
  }

  ngOnDestroy(): void {
    this.subscription.unsubscribe();
    if (this.blurTimer !== null) {
      clearTimeout(this.blurTimer);
    }
  }

  optionId(sku: SkuDto): string {
    return `${this.inputId()}-option-${sku.id}`;
  }

  trackingKey(mode: string | null | undefined): string {
    return `enum.inventory.tracking_mode.${mode || 'NONE'}`;
  }

  isChosen(sku: SkuDto): boolean {
    return this.chosen()?.skuId === sku.id;
  }

  onInput(event: Event): void {
    const value = (event.target as HTMLInputElement).value;
    this.query.set(value);
    this.chosen.set(null);
    this.open.set(true);
    this.errorKey.set('');
    this.search$.next(value);
  }

  onKeydown(event: KeyboardEvent): void {
    switch (event.key) {
      case 'ArrowDown':
        event.preventDefault();
        this.open.set(true);
        if (this.options().length) {
          this.highlighted.set(Math.min(this.highlighted() + 1, this.options().length - 1));
        }
        break;
      case 'ArrowUp':
        event.preventDefault();
        if (this.options().length) {
          this.highlighted.set(Math.max(this.highlighted() - 1, 0));
        }
        break;
      case 'Enter':
        event.preventDefault();
        if (this.open() && this.options().length) {
          this.select(this.options()[this.highlighted()]);
        } else {
          this.reject();
        }
        break;
      case 'Escape':
        event.preventDefault();
        this.open.set(false);
        break;
      case 'Tab':
        if (this.open() && this.options().length) {
          this.select(this.options()[this.highlighted()]);
        }
        this.open.set(false);
        break;
      default:
        break;
    }
  }

  onBlur(): void {
    this.blurTimer = setTimeout(() => {
      const current = this.chosen();
      if (current && this.query().trim() === current.skuCode) {
        return;
      }
      if (this.query().trim()) {
        this.reject();
      } else {
        this.open.set(false);
      }
    }, 150);
  }

  select(sku: SkuDto): void {
    if (this.blurTimer !== null) {
      clearTimeout(this.blurTimer);
      this.blurTimer = null;
    }
    const selection: SkuSelection = {
      skuId: sku.id,
      skuCode: sku.sku_code,
      name: sku.name,
      baseUom: sku.base_uom ?? null,
      trackingMode: sku.tracking_mode ?? 'NONE',
    };
    this.chosen.set(selection);
    this.query.set(sku.sku_code);
    this.options.set([]);
    this.open.set(false);
    this.errorKey.set('');
    this.selected.emit(selection);
  }

  /** pageThrough the filtered result instead of fixing one page size / reading only page 1. */
  loadMore(): void {
    const next = this.page() + 1;
    if (next >= this.totalPages() || this.loading()) {
      return;
    }
    this.loading.set(true);
    this.api.listSkus({ q: this.query(), page: next, size: this.pageSize }).subscribe({
      next: (res) => {
        this.options.set([...this.options(), ...(res.data?.items ?? [])]);
        this.page.set(next);
        this.totalPages.set(res.data?.total_pages ?? next);
        this.loading.set(false);
      },
      error: () => {
        this.loading.set(false);
        this.errorKey.set('inventory.error.INTERNAL_SERVER_ERROR');
        this.error.emit('inventory.error.INTERNAL_SERVER_ERROR');
      },
    });
  }

  private reject(): void {
    const raw = this.query().trim();
    this.open.set(false);
    this.query.set('');
    this.chosen.set(null);
    if (raw) {
      this.rejected.emit(raw);
    }
  }
}
