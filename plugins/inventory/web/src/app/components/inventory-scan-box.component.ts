import { ChangeDetectionStrategy, Component, computed, inject, input, signal } from '@angular/core';
import { CommonModule } from '@angular/common';
import { Router } from '@angular/router';
import {
  ApiErrorResponse,
  IconComponent,
  I18nService,
  SharpButtonComponent,
  SharpInputComponent,
  TranslatePipe,
} from '@shared';
import { InventoryApiService, ScanMatchDto } from '../core/inventory-api.service';
import { InventoryErrorMapper } from '../core/inventory-error.mapper';
import { InventoryToastService } from '../core/inventory-toast.service';
import { slugKey } from '../core/inventory-display.util';

const SCAN_MAX_LENGTH = 128;
const SCAN_MAX_RESULTS = 20;

/**
 * DES-UI 0.2 §2.3 — scan & quick lookup box (keyboard-wedge friendly, no camera).
 * IDs: `<hostId>-scan-box` (root), `<hostId>-scan` (inner), `-scan-input`,
 * `-scan-submit`, `-scan-btn` (icon inside submit), `-scan-clear`, `-scan-loading`,
 * `-scan-error`, `-scan-empty`, `-scan-results`, `-scan-result-<type>-<key>`.
 */
@Component({
  selector: 'app-inventory-scan-box',
  standalone: true,
  imports: [CommonModule, SharpButtonComponent, SharpInputComponent, IconComponent, TranslatePipe],
  changeDetection: ChangeDetectionStrategy.OnPush,
  templateUrl: './inventory-scan-box.component.html',
})
export class InventoryScanBoxComponent {
  private api = inject(InventoryApiService);
  private errors = inject(InventoryErrorMapper);
  private toast = inject(InventoryToastService);
  private router = inject(Router);
  private i18n = inject(I18nService);

  /** Prefix: `inventory-home` -> `inventory-home-scan-input` ... */
  readonly hostId = input.required<string>();
  readonly warehouseId = input('');
  readonly warehouseCode = input('');

  readonly query = signal('');
  readonly loading = signal(false);
  readonly errorText = signal('');
  readonly results = signal<ScanMatchDto[]>([]);
  readonly searched = signal(false);
  readonly searchedAll = signal(false);
  readonly submittedQuery = signal('');

  readonly hiddenEmptyContext = computed(
    () => this.searched() && !this.loading() && !this.errorText() && !this.results().length
      && Boolean(this.warehouseCode()) && !this.searchedAll(),
  );

  readonly shownResults = computed(() => this.results().slice(0, SCAN_MAX_RESULTS));

  inputId(): string {
    return `${this.hostId()}-scan-input`;
  }

  submitId(): string {
    return `${this.hostId()}-scan-submit`;
  }

  matchLabel(type: string): string {
    return this.i18n.t(`inventory.scan.match.${type}`);
  }

  resultRowId(item: ScanMatchDto): string {
    return `${this.hostId()}-scan-result-${item.match_type}-${this.resultKey(item)}`;
  }

  private resultKey(item: ScanMatchDto): string {
    const type = String(item.match_type ?? '');
    if (type === 'BIN_CODE') {
      const base = item.bin_code || item.bin_id || 'bin';
      const warehouse = item.warehouse_code || item.warehouse_id || '';
      return warehouse
        ? `${slugKey(String(base))}-${slugKey(String(warehouse))}`
        : slugKey(String(base));
    }
    if (type === 'LOT_NO') {
      const base = item.lot_no || item.lot_id || 'lot';
      return item.lot_id
        ? `${slugKey(String(base))}-${slugKey(String(item.lot_id))}`
        : slugKey(String(base));
    }
    if (type === 'SERIAL_NO') {
      const base = item.serial_no || item.serial_id || 'serial';
      return item.serial_id
        ? `${slugKey(String(base))}-${slugKey(String(item.serial_id))}`
        : slugKey(String(base));
    }
    const raw =
      item.sku_code ||
      item.bin_code ||
      item.serial_no ||
      item.lot_no ||
      item.sku_id ||
      item.lot_id ||
      item.serial_id ||
      item.bin_id ||
      'item';
    return slugKey(String(raw));
  }

  setQuery(value: string): void {
    this.query.set(value);
  }

  submit(): void {
    if (this.loading()) {
      return;
    }
    const q = this.query().trim();
    if (!q || q.length > SCAN_MAX_LENGTH) {
      this.results.set([]);
      this.searched.set(false);
      this.errorText.set(
        `${this.i18n.t('inventory.error.INV_VALIDATION_REQUIRED')} ${this.i18n.t('inventory.scan.help')}`,
      );
      this.focusInput();
      return;
    }
    this.loading.set(true);
    this.errorText.set('');
    this.searchedAll.set(false);
    this.submittedQuery.set(q);
    this.api.scan(q, this.warehouseId() || null).subscribe({
      next: (res) => {
        this.loading.set(false);
        this.results.set(res.data?.items ?? []);
        this.searched.set(true);
      },
      error: (err: ApiErrorResponse) => {
        this.loading.set(false);
        this.results.set([]);
        this.searched.set(true);
        this.errorText.set(this.errors.text(err));
        this.toast.error(err);
        if (err?.code === 'ERR_VALIDATION' || err?.code === 'INV_VALIDATION_REQUIRED' || this.errors.map(err).fields.some((f) => f.field === 'q')) {
          this.focusInput();
        }
      },
    });
  }

  /** DES-UI-S13-005 §4.7 — retry the query across all warehouses. */
  searchAll(): void {
    if (this.loading()) {
      return;
    }
    const q = (this.submittedQuery() || this.query()).trim();
    if (!q) {
      return;
    }
    this.loading.set(true);
    this.errorText.set('');
    this.searchedAll.set(true);
    this.api.scan(q, null).subscribe({
      next: (res) => {
        this.loading.set(false);
        this.results.set(res.data?.items ?? []);
        this.searched.set(true);
      },
      error: (err: ApiErrorResponse) => {
        this.loading.set(false);
        this.results.set([]);
        this.searched.set(true);
        this.errorText.set(this.errors.text(err));
        this.toast.error(err);
      },
    });
  }

  onEnter(event: Event): void {
    event.preventDefault();
    this.submit();
  }

  clear(): void {
    this.query.set('');
    this.results.set([]);
    this.errorText.set('');
    this.searched.set(false);
    this.searchedAll.set(false);
    this.submittedQuery.set('');
    this.focusInput();
  }

  focusInput(): void {
    if (typeof document === 'undefined') {
      return;
    }
    setTimeout(() => {
      const el = document.getElementById(this.inputId()) as HTMLInputElement | null;
      el?.focus();
    }, 0);
  }

  resultLine(item: ScanMatchDto): string {
    const parts: string[] = [];
    const code = item.sku_code || item.bin_code || item.serial_no || item.lot_no || '';
    const name = item.sku_name || '';
    if (code && name) {
      parts.push(`${code} - ${name}`);
    } else if (code || name) {
      parts.push(code || name);
    }
    if (item.lot_no && item.match_type !== 'LOT_NO') {
      parts.push(`${this.i18n.t('inventory.col.lot')}: ${item.lot_no}`);
    }
    if (item.serial_no && item.match_type !== 'SERIAL_NO') {
      parts.push(`${this.i18n.t('inventory.col.serial')}: ${item.serial_no}`);
    }
    if (item.bin_code && item.match_type !== 'BIN_CODE') {
      parts.push(`${this.i18n.t('inventory.col.bin')}: ${item.bin_code}`);
    }
    if (item.warehouse_code) {
      parts.push(`${this.i18n.t('inventory.col.warehouse')}: ${item.warehouse_code}`);
    }
    return parts.join(' · ');
  }

  onResult(item: ScanMatchDto): void {
    const all = this.searchedAll();
    const whCode = all
      ? (item.warehouse_code || this.warehouseCode() || '')
      : (this.warehouseCode() || item.warehouse_code || '');
    const whId = all
      ? (item.warehouse_id || this.warehouseId() || '')
      : (this.warehouseId() || item.warehouse_id || '');
    switch (item.match_type) {
      case 'SKU_CODE':
      case 'BARCODE': {
        const params: Record<string, string> = {};
        if (item.sku_code) {
          params['sku'] = item.sku_code;
        }
        if (whCode) {
          params['warehouse'] = whCode;
        }
        void this.router.navigate(['/stock'], { queryParams: params });
        return;
      }
      case 'LOT_NO': {
        const params: Record<string, string> = {};
        if (item.lot_no) {
          params['q'] = item.lot_no;
        }
        if (whCode) {
          params['warehouse'] = whCode;
        }
        void this.router.navigate(['/stock'], { queryParams: params });
        return;
      }
      case 'SERIAL_NO': {
        const params: Record<string, string> = { tab: 'serials' };
        if (item.serial_no) {
          params['serial_no'] = item.serial_no;
        }
        if (whCode) {
          params['warehouse'] = whCode;
        }
        void this.router.navigate(['/lots'], { queryParams: params });
        return;
      }
      case 'BIN_CODE': {
        const params: Record<string, string> = {
          drawer: 'warehouse',
          tab: 'locations',
        };
        if (whId) {
          params['id'] = whId;
        }
        if (item.bin_id) {
          params['highlight'] = item.bin_id;
        }
        if (whCode) {
          params['warehouse'] = whCode;
        }
        void this.router.navigate(['/warehouses'], { queryParams: params });
        return;
      }
      default:
        return;
    }
  }
}
