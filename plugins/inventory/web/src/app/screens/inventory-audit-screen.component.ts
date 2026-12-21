import { ChangeDetectionStrategy, Component, computed, effect, inject, signal } from '@angular/core';
import { CommonModule } from '@angular/common';
import { Router } from '@angular/router';
import {
  ApiErrorResponse,
  ContextMenuItem,
  DetailItemComponent,
  DetailListComponent,
  DrawerComponent,
  IconComponent,
  IconName,
  I18nService,
  SharpButtonComponent,
  TranslatePipe,

  FormActionsComponent
} from '@shared';
import {
  AuditEventDto,
  InventoryApiService,
} from '../core/inventory-api.service';
import { InventoryListStateService } from '../core/inventory-list-state.service';
import { InventoryWorkingContextService } from '../core/inventory-working-context.service';
import { InventoryContextBarComponent } from '../components/inventory-context-bar.component';
import { InventoryPermissionService } from '../core/inventory-permission.service';
import { InventoryErrorMapper } from '../core/inventory-error.mapper';
import { InventoryToastService } from '../core/inventory-toast.service';
import {
  INVENTORY_SCREEN_CONFIGS,
  InventoryColumn,
  InventoryScreenConfig,
} from '../core/inventory-screen-configs';
import {
  dateRangeInvalid,
  formatDate,
  hasUuid,
  toInstantRange,
} from '../core/inventory-display.util';
import { formatAuditValue } from '../core/inventory-audit-format.util';
import {
  InventoryFilterChange,
  InventoryDataViewComponent,
} from '../components/inventory-data-view.component';
import { InventoryAuditJsonComponent } from '../components/inventory-audit-json.component';
import { InventoryToastStackComponent } from '../components/inventory-toast-stack.component';

const ENTITY_TYPES = [
  'WAREHOUSE', 'WAREHOUSE_ZONE', 'WAREHOUSE_RACK', 'WAREHOUSE_BIN', 'SKU', 'LOT', 'CONFIG',
  'PERIOD_LOCK', 'VOUCHER', 'STOCKTAKE_SESSION', 'TRANSFER_DISCREPANCY', 'RESERVATION',
];
const DATE_PATTERN = /^\d{4}-\d{2}-\d{2}$/;
const SIZES = [20, 50, 100, 200];
const SORTABLE_FIELDS = ['created_at', 'action', 'entity_type', 'actor', 'reason', 'field'];
const UUID_REGEX = /[0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12}/gi;

function safeDate(value: string | undefined): string {
  const raw = (value ?? '').trim();
  return DATE_PATTERN.test(raw) ? raw : '';
}

/** DES-UI 0.2 §4.13 — audit trail list + route-driven detail drawer (F13). */
@Component({
  selector: 'app-inventory-audit-screen',
  standalone: true,
  imports: [
    CommonModule,
    DrawerComponent,
    DetailListComponent,
    DetailItemComponent,
    SharpButtonComponent,
    IconComponent,
    TranslatePipe,
    InventoryDataViewComponent,
    InventoryAuditJsonComponent,
    InventoryToastStackComponent,
    InventoryContextBarComponent,

    FormActionsComponent
  ],
  providers: [InventoryListStateService],
  changeDetection: ChangeDetectionStrategy.OnPush,
  templateUrl: './inventory-audit-screen.component.html',
})
export class InventoryAuditScreenComponent {
  private api = inject(InventoryApiService);
  private router = inject(Router);
  private i18n = inject(I18nService);
  private errors = inject(InventoryErrorMapper);
  private toast = inject(InventoryToastService);
  private perms = inject(InventoryPermissionService);
  readonly state = inject(InventoryListStateService);
  readonly ctx = inject(InventoryWorkingContextService);

  readonly config: InventoryScreenConfig = INVENTORY_SCREEN_CONFIGS['audit'];

  readonly rows = signal<AuditEventDto[]>([]);
  readonly loading = signal(false);
  readonly errorText = signal('');
  readonly totalItems = signal(0);
  readonly totalPages = signal(0);
  readonly refreshTick = signal(0);

  private lastKey = '';

  readonly forbidden = computed(() => !this.perms.has('inventory:audit:read'));
  readonly canReadWarehouse = computed(() => this.perms.has('inventory:warehouse:read'));
  readonly contextValueText = computed(() => {
    const warehouse = this.ctx.effectiveWarehouse();
    return warehouse
      ? `${warehouse.code} - ${warehouse.name}`
      : this.i18n.t('inventory.context.warehouse.all');
  });
  readonly showForgetWarehouse = computed(
    () => this.ctx.hasStoredWarehouse() || Boolean(this.state.params()['warehouse']),
  );

  readonly entityType = computed(() => {
    const raw = this.state.params()['entity_type'] ?? '';
    return ENTITY_TYPES.includes(raw) ? raw : '';
  });
  readonly entityId = computed(() => this.state.params()['entity_id'] ?? '');
  readonly actorId = computed(() => this.state.params()['actor_id'] ?? '');
  readonly fromDate = computed(() => safeDate(this.state.params()['from']));
  readonly toDate = computed(() => safeDate(this.state.params()['to']));
  readonly page = computed(() => {
    const value = this.state.getNumber('page', 0);
    return Number.isInteger(value) && value >= 0 ? value : 0;
  });
  readonly size = computed(() => {
    const value = this.state.getNumber('size', 100);
    return SIZES.includes(value) ? value : 100;
  });
  readonly sortField = computed(() => {
    const raw = this.state.params()['sort'] ?? '';
    return SORTABLE_FIELDS.includes(raw) ? raw : 'created_at';
  });
  readonly sortDirection = computed<'asc' | 'desc'>(() =>
    this.state.params()['direction'] === 'asc' ? 'asc' : 'desc',
  );
  readonly rangeInvalid = computed(() => dateRangeInvalid(this.fromDate(), this.toDate()));
  readonly rangeError = computed(() =>
    this.rangeInvalid() ? this.i18n.t('inventory.error.INV_DATE_RANGE_INVALID') : '',
  );

  readonly columns = computed<InventoryColumn[]>(() =>
    this.config.columns.filter(
      (column) => !column.requiresPermission || this.perms.has(column.requiresPermission),
    ),
  );
  readonly defaultColumnKeys = computed(() => this.columns().map((column) => column.key));
  readonly columnOrder = computed(() => this.state.columnOrder(this.defaultColumnKeys()));
  readonly hiddenColumns = computed(() => this.state.hiddenColumns());

  readonly filterValues = computed<Record<string, string>>(() => ({
    entity_type: this.entityType(),
    from: this.fromDate(),
    to: this.toDate(),
  }));

  readonly sortedRows = computed(() =>
    this.sortRows(this.rows(), this.sortField(), this.sortDirection()),
  );

  readonly emptyHintVisible = computed(
    () =>
      !this.loading() &&
      !this.errorText() &&
      !this.rangeInvalid() &&
      this.sortedRows().length === 0,
  );

  readonly detailOpen = computed(() => this.state.get('drawer') === 'detail');
  /** Mobile filter disclosure is route-backed (`?filters=1`) so F5/Back keep the panel open. */
  readonly filtersOpen = computed(() => this.state.get('filters') === '1');
  readonly detailId = computed(() => (this.detailOpen() ? this.state.get('id') : ''));
  readonly detailEvent = computed<AuditEventDto | null>(() => {
    const id = this.detailId();
    if (!id) {
      return null;
    }
    return (
      this.rows().find((event) => String(event.event_id ?? event.id ?? '') === id) ?? null
    );
  });

  readonly entityChipVisible = computed(() => this.entityId() !== '');
  readonly actorChipVisible = computed(() => this.actorId() !== '');

  readonly contextMenuResolver = (row: AuditEventDto, _index: number): ContextMenuItem[] => [
    {
      id: 'inventory-audit-context-menu-view-detail',
      labelKey: 'inventory.context.view_detail',
      icon: IconName.LIST,
      action: () => this.openDetail(row),
    },
    {
      id: 'inventory-audit-context-menu-columns',
      labelKey: 'COMMON_COLUMNS',
      icon: IconName.COLUMNS,
      action: () => this.clickColumns(),
    },
  ];

  private readonly queryKey = computed(() =>
    JSON.stringify({
      entityType: this.entityType(),
      entityId: this.entityId(),
      actorId: this.actorId(),
      from: this.fromDate(),
      to: this.toDate(),
      page: this.page(),
      size: this.size(),
      sort: this.sortField(),
      direction: this.sortDirection(),
      tick: this.refreshTick(),
    }),
  );

  constructor() {
    this.state.bind('inventory-audit');
    this.ctx.ensureWarehouses();
    effect(() => {
      this.ctx.resolveScreen({
        screenKey: 'audit',
        urlCode: (this.state.params()['warehouse'] ?? '').trim(),
        usesWarehouseFilter: false,
        hydrateUrl: false,
        onHydrate: () => undefined,
      });
    });
    effect(() => {
      const key = this.queryKey();
      if (this.forbidden()) {
        return;
      }
      if (key === this.lastKey) {
        return;
      }
      this.lastKey = key;
      this.load();
    });
  }

  private load(): void {
    if (this.rangeInvalid()) {
      this.rows.set([]);
      this.totalItems.set(0);
      this.totalPages.set(0);
      this.errorText.set('');
      this.loading.set(false);
      return;
    }
    this.loading.set(true);
    this.errorText.set('');
    const fromTo = toInstantRange(this.fromDate(), this.toDate());
    const query: Record<string, string | number | undefined> = {
      page: this.page(),
      size: this.size(),
      sort: this.sortField(),
      direction: this.sortDirection(),
      entity_type: this.entityType() || undefined,
      entity_id: this.entityId() || undefined,
      actor_id: this.actorId() || undefined,
      from: fromTo.from,
      to: fromTo.to,
    };
    this.api.audit(query).subscribe({
      next: (res) => {
        this.loading.set(false);
        const data = res.data;
        this.rows.set(data?.items ?? []);
        this.totalItems.set(Number(data?.total_items ?? 0));
        this.totalPages.set(Number(data?.total_pages ?? 0));
      },
      error: (err: ApiErrorResponse) => {
        this.loading.set(false);
        this.rows.set([]);
        this.totalItems.set(0);
        this.totalPages.set(0);
        this.errorText.set(this.errors.text(err));
      },
    });
  }

  retry(): void {
    this.lastKey = '';
    this.refreshTick.update((value) => value + 1);
  }

  refresh(): void {
    if (this.loading()) {
      return;
    }
    this.lastKey = '';
    this.refreshTick.update((value) => value + 1);
  }

  private sortRows(rows: AuditEventDto[], field: string, direction: 'asc' | 'desc'): AuditEventDto[] {
    const factor = direction === 'asc' ? 1 : -1;
    const list = [...rows];
    list.sort((left, right) => {
      const a = (left as unknown as Record<string, unknown>)[field];
      const b = (right as unknown as Record<string, unknown>)[field];
      const aEmpty = a === null || a === undefined || a === '';
      const bEmpty = b === null || b === undefined || b === '';
      if (aEmpty && bEmpty) {
        return this.tieBreak(left, right);
      }
      if (aEmpty) {
        return 1;
      }
      if (bEmpty) {
        return -1;
      }
      let comparison: number;
      if (field === 'created_at') {
        comparison = this.time(a) - this.time(b);
      } else {
        comparison = String(a).localeCompare(String(b), undefined, { sensitivity: 'base' });
      }
      if (comparison !== 0) {
        return comparison * factor;
      }
      return this.tieBreak(left, right);
    });
    return list;
  }

  private time(value: unknown): number {
    const parsed = new Date(String(value)).getTime();
    return Number.isNaN(parsed) ? 0 : parsed;
  }

  private tieBreak(left: AuditEventDto, right: AuditEventDto): number {
    return String(left.event_id ?? left.id ?? '').localeCompare(
      String(right.event_id ?? right.id ?? ''),
    );
  }

  onContextWarehouseChange(code: string): void {
    if (code) {
      this.ctx.selectWarehouse(code);
    } else {
      this.ctx.selectAll();
    }
    this.state.patch({ warehouse: code || null, warehouse_id: null });
  }

  onForgetWarehouse(): void {
    this.ctx.forgetWarehouse();
    this.state.patch({ warehouse: null, warehouse_id: null });
  }

  /* ------------------------------ filters/table ------------------------------ */

  onFilterChange(change: InventoryFilterChange): void {
    let value = change.value ?? '';
    if (change.key === 'entity_type' && value && !ENTITY_TYPES.includes(value)) {
      value = '';
    }
    if ((change.key === 'from' || change.key === 'to') && value) {
      value = safeDate(value);
    }
    this.state.patch({ [change.key]: value || null, page: null });
  }

  toggleFilters(): void {
    this.state.patch({ filters: this.filtersOpen() ? null : '1' });
  }

  onSortChange(event: { field: string; direction: 'asc' | 'desc' }): void {
    const field = SORTABLE_FIELDS.includes(event.field) ? event.field : 'created_at';
    const direction = event.direction === 'asc' ? 'asc' : 'desc';
    const isDefault = field === 'created_at' && direction === 'desc';
    this.state.patch({
      sort: isDefault ? null : field,
      direction: isDefault ? null : direction,
      page: null,
    });
  }

  onPageChange(page: number): void {
    this.state.patch({ page: page > 0 ? page : null });
  }

  onSizeChange(size: number): void {
    const next = SIZES.includes(size) ? size : 100;
    this.state.patch({ size: next === 100 ? null : next, page: null });
  }

  onOrderChange(keys: string[]): void {
    this.state.setColumnOrder(keys);
  }

  onHiddenChange(keys: string[]): void {
    this.state.setHiddenColumns(keys);
  }

  onColumnsReset(): void {
    this.state.resetColumns(this.defaultColumnKeys());
  }

  onRowAction(payload: { action: string; row: AuditEventDto }): void {
    if (payload.action === 'view_detail') {
      this.openDetail(payload.row);
    }
  }

  /* ------------------------------ detail drawer ------------------------------ */

  openDetail(event: AuditEventDto): void {
    const id = String(event.event_id ?? event.id ?? '');
    if (!id) {
      return;
    }
    this.state.patch({ drawer: 'detail', id });
  }

  closeDetail(): void {
    this.state.patch({ drawer: null, id: null });
  }

  clearEntityChip(): void {
    this.state.patch({ entity_id: null, page: null });
  }

  clearActorChip(): void {
    this.state.patch({ actor_id: null, page: null });
  }

  goHome(): void {
    void this.router.navigate(['/home']);
  }

  private clickColumns(): void {
    if (typeof document === 'undefined') {
      return;
    }
    const button = document.getElementById('inventory-audit-columns-btn') as HTMLButtonElement | null;
    button?.click();
  }

  /* ------------------------------ display ------------------------------ */

  entityTypeLabel(value: string | null | undefined): string {
    const raw = String(value ?? '');
    if (!raw) {
      return '';
    }
    const key = `inventory.audit.entity.${raw}`;
    const text = this.i18n.t(key);
    return text === key ? raw : text;
  }

  actionLabel(value: string | null | undefined): string {
    const raw = String(value ?? '');
    if (!raw) {
      return '';
    }
    const key = `enum.inventory.audit_event.${raw}`;
    const text = this.i18n.t(key);
    return text === key ? raw : text;
  }

  actorText(value: string | null | undefined): string {
    const raw = String(value ?? '').trim();
    if (!raw || hasUuid(raw)) {
      return this.i18n.t('inventory.audit.actor_unknown');
    }
    return raw;
  }

  reasonText(value: string | null | undefined): string {
    const raw = (value ?? '').trim();
    return raw || this.i18n.t('inventory.value.none');
  }

  fieldText(value: string | null | undefined): string {
    const raw = (value ?? '').trim();
    return raw ? formatAuditValue(raw, this.i18n) : this.i18n.t('inventory.value.none');
  }

  timeText(value: string | null | undefined): string {
    return value ? formatDate(value) : '';
  }

  /** BUG-731: detail before_value/after_value formatted (UUID masked, date/JSON/enum). */
  auditValueText(value: unknown): string {
    return formatAuditValue(value, this.i18n);
  }

  lineageText(value: string | null | undefined): string {
    const raw = (value ?? '').trim();
    if (!raw) {
      return '';
    }
    const masked = raw.replace(UUID_REGEX, this.i18n.t('inventory.audit.uuid_hidden'));
    return masked.replace(/:/g, ': ');
  }

  detailSummaryLines(event: AuditEventDto): string {
    return [event.entity_type, event.entity_id ? this.i18n.t('inventory.audit.chip.context') : '']
      .filter(Boolean)
      .join(' - ');
  }
}
