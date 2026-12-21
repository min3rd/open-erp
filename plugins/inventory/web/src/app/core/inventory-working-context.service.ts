import { Injectable, computed, inject, signal } from '@angular/core';
import { InventoryApiService, WarehouseDto } from './inventory-api.service';
import { InventoryRuntimeService } from './inventory-runtime.service';
import { InventoryPermissionService } from './inventory-permission.service';
import {
  InventoryDefaults,
  InventoryReportPeriod,
  InventoryWorkingContextIdentity,
  clearInventoryContextField,
  makeInventoryIdentity,
  readInventoryContext,
  readInventoryDefaults,
  sanitizeBaseUomCode,
  sanitizeBinMode,
  sanitizeBranchCode,
  sanitizeIssueType,
  sanitizeReceiptType,
  sanitizeReportPeriod,
  sanitizeScopeType,
  sanitizeWarehouseCode,
  sanitizeWarehouseType,
  writeInventoryDefaults,
  writeInventoryWarehouseCode,
} from './inventory-working-context';
import { isIsoDateOnly, isSafeWorkingToken } from '@shared';

export type InventoryProvenance = 'none' | 'url' | 'memory' | 'user';

export interface InventoryResolveOptions {
  screenKey: string;
  urlCode: string;
  usesWarehouseFilter: boolean;
  hydrateUrl: boolean;
  onHydrate: (code: string) => void;
}

export interface InventoryMemoryForbiddenCallbacks {
  resetUrl: () => void;
  retry: () => void;
}

export interface InventoryFormPrefill {
  code: string;
  warehouse: WarehouseDto | null;
  source: 'url' | 'context' | 'single' | 'none';
}

export interface InventoryVoucherCreatedInput {
  kind: 'receipt' | 'issue' | 'transfer' | 'stocktake';
  warehouseCode: string;
  voucherType?: string;
  toWarehouseCode?: string;
  stocktakeScopeType?: string;
  stocktakeBlindCount?: boolean;
}

/** DES-UI-S13-005 §4.1.1 — inventory working-context coordinator. */
@Injectable({ providedIn: 'root' })
export class InventoryWorkingContextService {
  private api = inject(InventoryApiService);
  private runtime = inject(InventoryRuntimeService);
  private perms = inject(InventoryPermissionService);

  readonly warehouses = signal<WarehouseDto[]>([]);
  readonly warehousesReady = signal(false);
  readonly warehousesFailed = signal(false);

  readonly resolved = signal(false);
  readonly effectiveCode = signal('');
  readonly effectiveWarehouse = signal<WarehouseDto | null>(null);
  readonly urlForbidden = signal(false);
  readonly provenance = signal<InventoryProvenance>('none');
  readonly hasStoredWarehouse = signal(false);

  readonly canReadWarehouse = computed(() => this.perms.has('inventory:warehouse:read'));
  readonly identityReady = computed(() => this.identity() !== null);
  readonly canUseContext = computed(() => this.canReadWarehouse() && this.identityReady());

  private warehousesRequested = false;
  private lastResolveKey = '';
  private lastScreenKey = '';
  private memoryAppliedCode = '';
  private userPendingCode = '';
  private hydratedKeys = new Set<string>();
  private fallbackUsed = false;
  private suppressed = false;

  private identity(): InventoryWorkingContextIdentity | null {
    return makeInventoryIdentity(this.runtime.tenantId(), this.runtime.userId());
  }

  /**
   * BUG-803: the Core host may remount the module shell while the URL is being
   * normalized to the default screen. The fresh screen instance must be allowed
   * to hydrate `?warehouse` again instead of treating the previous mount's
   * attempt as final.
   */
  resetForShellMount(): void {
    this.lastResolveKey = '';
    this.hydratedKeys.clear();
  }

  private isActive(warehouse: WarehouseDto): boolean {
    if (warehouse.status !== undefined && warehouse.status !== null) {
      return warehouse.status === 'ACTIVE';
    }
    return warehouse.is_active !== false;
  }

  ensureWarehouses(): void {
    if (this.warehousesRequested) {
      return;
    }
    this.warehousesRequested = true;
    if (!this.canReadWarehouse()) {
      this.warehouses.set([]);
      this.warehousesFailed.set(false);
      this.warehousesReady.set(true);
      return;
    }
    const collected: WarehouseDto[] = [];
    const fetchPage = (page: number): void => {
      this.api.listWarehouses({ page, size: 200 }).subscribe({
        next: (res) => {
          collected.push(...(res.data?.items ?? []));
          const totalPages = res.data?.total_pages ?? 0;
          if (page + 1 < totalPages && page < 100) {
            fetchPage(page + 1);
            return;
          }
          this.warehouses.set(collected);
          this.warehousesFailed.set(false);
          this.warehousesReady.set(true);
        },
        error: () => {
          this.warehouses.set(collected);
          this.warehousesFailed.set(true);
          this.warehousesReady.set(true);
        },
      });
    };
    fetchPage(0);
  }

  resolveScreen(options: InventoryResolveOptions): void {
    const screenKey = options.screenKey || '';
    if (screenKey !== this.lastScreenKey) {
      this.lastScreenKey = screenKey;
      this.fallbackUsed = false;
      this.suppressed = false;
      this.memoryAppliedCode = '';
      this.urlForbidden.set(false);
    }
    const urlCode = (options.urlCode ?? '').trim();
    const identity = this.identity();
    const key = [
      screenKey,
      urlCode,
      this.runtime.tenantId(),
      this.runtime.userId(),
      this.warehousesReady() ? '1' : '0',
      this.canReadWarehouse() ? '1' : '0',
      this.suppressed ? '1' : '0',
      this.fallbackUsed ? '1' : '0',
      this.memoryAppliedCode,
    ].join('|');
    if (key === this.lastResolveKey) {
      return;
    }
    this.lastResolveKey = key;

    // 1. No warehouse:read permission — never read/apply memory.
    if (!this.canReadWarehouse()) {
      this.urlForbidden.set(options.usesWarehouseFilter && Boolean(urlCode));
      this.resolved.set(true);
      this.effectiveCode.set('');
      this.effectiveWarehouse.set(null);
      this.provenance.set('none');
      this.hasStoredWarehouse.set(false);
      return;
    }

    // 2. Wait for the effective session identity and the warehouse catalog
    // before resolving so the list is fetched exactly once with the right code.
    if (!identity || !this.warehousesReady()) {
      this.resolved.set(false);
      return;
    }

    const stored = readInventoryContext(identity).warehouseCode;
    this.hasStoredWarehouse.set(Boolean(stored));

    // 3. URL wins over memory.
    if (urlCode) {
      const found = this.warehouses().find((item) => item.code === urlCode) ?? null;
      const fromMemory = urlCode === this.memoryAppliedCode;
      const fromUser = urlCode === this.userPendingCode;
      if (fromUser) {
        this.userPendingCode = '';
      }
      this.provenance.set(fromUser ? 'user' : fromMemory ? 'memory' : 'url');
      if (!found) {
        this.effectiveCode.set('');
        this.effectiveWarehouse.set(null);
        this.resolved.set(true);
        this.urlForbidden.set(options.usesWarehouseFilter);
        return;
      }
      this.effectiveCode.set(urlCode);
      this.effectiveWarehouse.set(found);
      this.urlForbidden.set(false);
      this.resolved.set(true);
      if (this.isActive(found)) {
        if (identity && stored !== urlCode) {
          writeInventoryWarehouseCode(identity, urlCode);
        }
        this.hasStoredWarehouse.set(true);
      }
      return;
    }

    // 4. No URL warehouse — restore from the working context.
    if (this.suppressed) {
      this.resolved.set(true);
      this.effectiveCode.set('');
      this.effectiveWarehouse.set(null);
      this.provenance.set('none');
      this.urlForbidden.set(false);
      return;
    }
    this.urlForbidden.set(false);
    if (stored === 'ALL') {
      this.resolved.set(true);
      this.effectiveCode.set('');
      this.effectiveWarehouse.set(null);
      this.provenance.set('none');
      return;
    }
    if (stored) {
      const found = this.warehouses().find((item) => item.code === stored) ?? null;
      if (found && this.isActive(found) && identity) {
        this.resolved.set(true);
        this.effectiveCode.set(stored);
        this.effectiveWarehouse.set(found);
        this.provenance.set(stored === this.userPendingCode ? 'user' : 'memory');
        if (options.hydrateUrl && stored !== this.userPendingCode) {
          const hydrateKey = `${screenKey}|${stored}`;
          this.memoryAppliedCode = stored;
          if (!this.hydratedKeys.has(hydrateKey)) {
            this.hydratedKeys.add(hydrateKey);
            // Hold the screen on its loading state until the URL carries the
            // hydrated warehouse (replace), so the list is fetched exactly once.
            this.resolved.set(false);
            // The URL update re-triggers resolveScreen with urlCode=stored;
            // memoryAppliedCode keeps provenance='memory' for the fallback.
            options.onHydrate(stored);
          }
        }
        return;
      }
      // Missing/inactive stored warehouse — drop it silently and use ALL.
      if (identity) {
        writeInventoryWarehouseCode(identity, null);
      }
      this.hasStoredWarehouse.set(false);
      this.effectiveCode.set('');
      this.effectiveWarehouse.set(null);
      this.provenance.set('none');
      this.resolved.set(true);
      return;
    }
    this.resolved.set(true);
    this.effectiveCode.set('');
    this.effectiveWarehouse.set(null);
    this.provenance.set('none');
  }

  selectWarehouse(code: string): boolean {
    const sanitized = sanitizeWarehouseCode(code);
    if (!sanitized || sanitized === 'ALL') {
      return false;
    }
    const found = this.warehouses().find((item) => item.code === sanitized) ?? null;
    if (!found) {
      return false;
    }
    const identity = this.identity();
    if (identity) {
      writeInventoryWarehouseCode(identity, sanitized);
    }
    this.suppressed = false;
    this.fallbackUsed = false;
    this.userPendingCode = sanitized;
    this.effectiveCode.set(sanitized);
    this.effectiveWarehouse.set(found);
    this.provenance.set('user');
    this.hasStoredWarehouse.set(Boolean(identity));
    this.lastResolveKey = '';
    return true;
  }

  selectAll(): void {
    const identity = this.identity();
    if (identity) {
      writeInventoryWarehouseCode(identity, 'ALL');
    }
    this.suppressed = false;
    this.fallbackUsed = false;
    this.userPendingCode = 'ALL';
    this.effectiveCode.set('');
    this.effectiveWarehouse.set(null);
    this.provenance.set('user');
    this.hasStoredWarehouse.set(Boolean(identity));
    this.lastResolveKey = '';
  }

  forgetWarehouse(): void {
    const identity = this.identity();
    if (identity) {
      writeInventoryWarehouseCode(identity, null);
    }
    this.suppressed = false;
    this.fallbackUsed = false;
    this.userPendingCode = '';
    this.effectiveCode.set('');
    this.effectiveWarehouse.set(null);
    this.provenance.set('none');
    this.hasStoredWarehouse.set(false);
    this.lastResolveKey = '';
  }

  clearStoredWarehouseForForbiddenReset(): void {
    this.forgetWarehouse();
    this.urlForbidden.set(false);
  }

  handleMemoryForbidden(
    errorCode: string | undefined,
    callbacks: InventoryMemoryForbiddenCallbacks,
  ): boolean {
    if (errorCode !== 'INV_WAREHOUSE_FORBIDDEN') {
      return false;
    }
    if (this.provenance() !== 'memory' || this.fallbackUsed) {
      return false;
    }
    this.fallbackUsed = true;
    this.suppressed = true;
    const identity = this.identity();
    if (identity) {
      writeInventoryWarehouseCode(identity, null);
    }
    this.effectiveCode.set('');
    this.effectiveWarehouse.set(null);
    this.provenance.set('none');
    this.hasStoredWarehouse.set(false);
    this.urlForbidden.set(false);
    this.resolved.set(true);
    this.lastResolveKey = '';
    callbacks.resetUrl();
    callbacks.retry();
    return true;
  }

  resolveFormPrefill(urlCode: string | undefined): InventoryFormPrefill {
    const identity = this.identity();
    const activeWarehouses = this.warehouses().filter((item) => this.isActive(item));
    const urlToken = sanitizeWarehouseCode((urlCode ?? '').trim());
    if (urlToken && urlToken !== 'ALL') {
      const found = this.warehouses().find((item) => item.code === urlToken) ?? null;
      if (found) {
        return { code: found.code, warehouse: found, source: 'url' };
      }
    }
    const effective = this.effectiveWarehouse();
    if (effective && this.isActive(effective)) {
      return { code: effective.code, warehouse: effective, source: 'context' };
    }
    const stored = identity ? readInventoryContext(identity).warehouseCode : undefined;
    if (stored === undefined && activeWarehouses.length === 1) {
      const only = activeWarehouses[0];
      return { code: only.code, warehouse: only, source: 'single' };
    }
    return { code: '', warehouse: null, source: 'none' };
  }

  readDefaults(): InventoryDefaults {
    const identity = this.identity();
    return identity ? readInventoryDefaults(identity) : {};
  }

  recordVoucherCreated(input: InventoryVoucherCreatedInput): void {
    const identity = this.identity();
    if (!identity) {
      return;
    }
    const code = sanitizeWarehouseCode(input.warehouseCode);
    if (code && code !== 'ALL') {
      writeInventoryWarehouseCode(identity, code);
      this.hasStoredWarehouse.set(true);
    }
    const patch: InventoryDefaults = {};
    if (input.kind === 'receipt') {
      const type = sanitizeReceiptType(input.voucherType);
      if (type) {
        patch.receiptType = type;
      }
    } else if (input.kind === 'issue') {
      const type = sanitizeIssueType(input.voucherType);
      if (type) {
        patch.issueType = type;
      }
    } else if (input.kind === 'transfer') {
      const target = input.toWarehouseCode;
      if (target && target !== code && isSafeWorkingToken(target)) {
        const found = this.warehouses().find((item) => item.code === target);
        if (found) {
          patch.toWarehouseCode = target;
        }
      }
    } else if (input.kind === 'stocktake') {
      const scope = sanitizeScopeType(input.stocktakeScopeType);
      if (scope) {
        patch.stocktakeScopeType = scope;
      }
      if (typeof input.stocktakeBlindCount === 'boolean') {
        patch.stocktakeBlindCount = input.stocktakeBlindCount;
      }
    }
    if (Object.keys(patch).length) {
      writeInventoryDefaults(identity, patch);
    }
  }

  recordWarehouseCreated(input: { warehouseType?: string; binMode?: string; branchCode?: string | null }): void {
    const identity = this.identity();
    if (!identity) {
      return;
    }
    const patch: InventoryDefaults = {};
    const warehouseType = sanitizeWarehouseType(input.warehouseType);
    if (warehouseType) {
      patch.warehouseType = warehouseType;
    }
    const binMode = sanitizeBinMode(input.binMode);
    if (binMode) {
      patch.binMode = binMode;
    }
    const branchCode = sanitizeBranchCode(input.branchCode);
    if (branchCode) {
      patch.branchCode = branchCode;
    }
    if (Object.keys(patch).length) {
      writeInventoryDefaults(identity, patch);
    }
  }

  recordSkuCreated(baseUomCode: string): void {
    const identity = this.identity();
    if (!identity) {
      return;
    }
    const code = sanitizeBaseUomCode(baseUomCode);
    if (code) {
      writeInventoryDefaults(identity, { baseUomCode: code });
    }
  }

  recordReportPeriod(from: string, to: string): boolean {
    if (!isIsoDateOnly(from) || !isIsoDateOnly(to) || from > to) {
      return false;
    }
    const identity = this.identity();
    if (!identity) {
      return false;
    }
    const period = sanitizeReportPeriod({ from, to });
    if (!period) {
      return false;
    }
    const current = readInventoryDefaults(identity).reportPeriod;
    if (current && current.from === period.from && current.to === period.to) {
      return true;
    }
    return writeInventoryDefaults(identity, { reportPeriod: period });
  }

  readReportPeriod(): InventoryReportPeriod | null {
    const identity = this.identity();
    if (!identity) {
      return null;
    }
    return sanitizeReportPeriod(readInventoryDefaults(identity).reportPeriod);
  }

  /** Clears one stored default (used by forms when the user picks a new value). */
  clearDefault(field: keyof InventoryDefaults): void {
    const identity = this.identity();
    if (identity) {
      clearInventoryContextField(identity, field);
    }
  }
}
