import { TableColumn } from '@shared';
import {
  InventoryActiveStatus,
  InventoryStocktakeStatus,
  InventoryVoucherStatus,
} from './inventory.enum';

export type InventoryCellType = 'text' | 'code' | 'number' | 'enum' | 'date' | 'bool' | 'badge';

export interface InventoryColumn extends TableColumn {
  /** Presentation hint; raw value remains untouched in the DTO. */
  cellType?: InventoryCellType;
  /** i18n prefix for enum values, e.g. `enum.inventory.voucher_status.`. */
  enumPrefix?: string;
  /** Optional alternate field to read from the row. */
  valueKey?: string;
}

export interface InventoryFilterOption {
  value: string;
  labelKey: string;
}

export interface InventoryFilter {
  key: string;
  type: 'text' | 'select' | 'toggle';
  labelKey: string;
  options?: InventoryFilterOption[];
  placeholderKey?: string;
}

export interface InventoryTab {
  key: string;
  value: string;
  labelKey: string;
}

export interface InventoryActionDef {
  key: string;
  idSuffix: string;
  labelKey: string;
  /** Disabled actions still render with an i18n explanation (P1 items). */
  unavailable?: boolean;
}

export interface InventoryScreenConfig {
  key: string;
  /** Stable-ID prefix from DES-UI §4 (singular screen name). */
  idPrefix: string;
  titleKey: string;
  rowIdKey: string;
  /**
   * Optional composite business key for stable row/cell/badge/action IDs.
   * Parts are read in order, empty parts are skipped, each is slug-normalized
   * and joined with '-' (BUG-383: aging rows share sku_id but differ by
   * lot_id/bucket). Falls back to `rowIdKey` when absent.
   */
  rowKeyFields?: string[];
  columns: InventoryColumn[];
  filters: InventoryFilter[];
  tabs?: InventoryTab[];
  tabParam?: string;
  defaultSort?: { field: string; direction: 'asc' | 'desc' };
  actions: InventoryActionDef[];
  contextActions: InventoryActionDef[];
  /** Alternative column set keyed by a route param value (e.g. `report=aging`). */
  alternateColumns?: Record<string, InventoryColumn[]>;
  /** Drawer kind opened by `?drawer=` on this screen. */
  drawerKind?: 'receipt' | 'issue' | 'transfer' | 'warehouse' | 'sku' | 'period' | 'stock-card' | 'stocktake';
  blindCapable?: boolean;
  /** DES-UI 0.3 §8.6(c) canonical audit entity_type; undefined = global audit (no filter). */
  auditEntityType?: string;
}

const statusOptions: InventoryFilterOption[] = [
  { value: '', labelKey: 'COMMON_ALL' },
  { value: InventoryActiveStatus.ACTIVE, labelKey: 'enum.inventory.active_status.ACTIVE' },
  { value: InventoryActiveStatus.INACTIVE, labelKey: 'enum.inventory.active_status.INACTIVE' },
];

/** All Java enum values are selectable (DES-API §5), not only a sampled subset. */
const voucherStatusOptions: InventoryFilterOption[] = [
  { value: '', labelKey: 'COMMON_ALL' },
  ...Object.values(InventoryVoucherStatus).map((value) => ({
    value,
    labelKey: `enum.inventory.voucher_status.${value}`,
  })),
];

const stocktakeStatusOptions: InventoryFilterOption[] = [
  { value: '', labelKey: 'COMMON_ALL' },
  ...Object.values(InventoryStocktakeStatus).map((value) => ({
    value,
    labelKey: `enum.inventory.stocktake_status.${value}`,
  })),
];

const trackingOptions: InventoryFilterOption[] = [
  { value: '', labelKey: 'COMMON_ALL' },
  { value: 'NONE', labelKey: 'enum.inventory.tracking_mode.NONE' },
  { value: 'LOT_EXPIRY', labelKey: 'enum.inventory.tracking_mode.LOT_EXPIRY' },
  { value: 'SERIAL', labelKey: 'enum.inventory.tracking_mode.SERIAL' },
];

const VOUCHER_STATUS = 'enum.inventory.voucher_status.';

const VIEW_DETAIL: InventoryActionDef = {
  key: 'view_detail', idSuffix: 'view-detail', labelKey: 'inventory.context.view_detail',
};
const EDIT: InventoryActionDef = { key: 'edit', idSuffix: 'edit', labelKey: 'COMMON_EDIT' };
const FILTER_VALUE: InventoryActionDef = {
  key: 'filter_value', idSuffix: 'filter-value', labelKey: 'inventory.context.filter_value',
};
const COLUMNS: InventoryActionDef = {
  key: 'columns', idSuffix: 'columns', labelKey: 'COMMON_COLUMNS',
};

// BUG-385 / AC-32: the three `unavailable` placeholders are hidden at the
// config source (single source for contextMenuResolver) and never rendered.
// No business behaviour is implemented for them in this change.
const stockContext: InventoryActionDef[] = [
  { key: 'view_card', idSuffix: 'view-card', labelKey: 'inventory.context.view_card' },
  VIEW_DETAIL, FILTER_VALUE, COLUMNS,
];

export const INVENTORY_SCREEN_CONFIGS: Record<string, InventoryScreenConfig> = {
  warehouses: {
    key: 'warehouses',
    idPrefix: 'warehouse',
    titleKey: 'inventory.warehouse.title',
    rowIdKey: 'id',
    columns: [
      { key: 'code', labelKey: 'inventory.col.code', cellType: 'code', sortable: true, width: '8rem' },
      { key: 'name', labelKey: 'inventory.col.name', sortable: true },
      { key: 'warehouse_type', labelKey: 'inventory.col.type', cellType: 'enum', enumPrefix: 'enum.inventory.warehouse_type.', width: '9rem' },
      { key: 'bin_mode', labelKey: 'inventory.filter.tracking', cellType: 'enum', enumPrefix: 'enum.inventory.bin_mode.', width: '9rem' },
      { key: 'branch_name', labelKey: 'inventory.col.branch', width: '9rem' },
      { key: 'status', labelKey: 'inventory.col.status', cellType: 'badge', enumPrefix: 'enum.inventory.active_status.', width: '6rem' },
    ],
    filters: [
      { key: 'q', type: 'text', labelKey: 'COMMON_SEARCH', placeholderKey: 'COMMON_SEARCH' },
      { key: 'status', type: 'select', labelKey: 'inventory.filter.status', options: statusOptions },
    ],
    defaultSort: { field: 'code', direction: 'asc' },
    actions: [{ key: 'create', idSuffix: 'create', labelKey: 'inventory.warehouse.btn.create' }],
    contextActions: [VIEW_DETAIL, EDIT, FILTER_VALUE, COLUMNS],
    drawerKind: 'warehouse',
    auditEntityType: 'WAREHOUSE',
  },
  skus: {
    key: 'skus',
    idPrefix: 'sku',
    titleKey: 'inventory.sku.title',
    rowIdKey: 'id',
    columns: [
      { key: 'sku_code', labelKey: 'inventory.col.sku_code', cellType: 'code', sortable: true, width: '9rem' },
      { key: 'name', labelKey: 'inventory.col.name', sortable: true },
      { key: 'base_uom', labelKey: 'inventory.col.base_uom', width: '7rem' },
      { key: 'tracking_mode', labelKey: 'inventory.sku.tracking.mode', cellType: 'enum', enumPrefix: 'enum.inventory.tracking_mode.', width: '9rem' },
      { key: 'category_name', labelKey: 'inventory.col.category', width: '9rem' },
      { key: 'status', labelKey: 'inventory.col.status', cellType: 'badge', enumPrefix: 'enum.inventory.active_status.', width: '6rem' },
    ],
    filters: [
      { key: 'q', type: 'text', labelKey: 'COMMON_SEARCH', placeholderKey: 'COMMON_SEARCH' },
      { key: 'tracking_mode', type: 'select', labelKey: 'inventory.sku.tracking.mode', options: trackingOptions },
    ],
    defaultSort: { field: 'sku_code', direction: 'asc' },
    actions: [{ key: 'create', idSuffix: 'create', labelKey: 'COMMON_CREATE' }],
    contextActions: [
      { key: 'view_card', idSuffix: 'stock-card', labelKey: 'inventory.context.view_card' },
      VIEW_DETAIL, EDIT, FILTER_VALUE, COLUMNS,
    ],
    drawerKind: 'sku',
    auditEntityType: 'SKU',
  },
  stock: {
    key: 'stock',
    idPrefix: 'stock',
    titleKey: 'inventory.stock.title',
    rowIdKey: 'id',
    columns: [
      { key: 'sku_code', labelKey: 'inventory.col.sku_code', cellType: 'code', sortable: true, width: '9rem' },
      { key: 'sku_name', labelKey: 'inventory.col.name', sortable: true },
      { key: 'warehouse_code', labelKey: 'inventory.col.warehouse', width: '8rem' },
      { key: 'on_hand_qty', labelKey: 'inventory.stock.col.on_hand', cellType: 'number', align: 'right', sortable: true, width: '7rem' },
      { key: 'reserved_qty', labelKey: 'inventory.stock.col.reserved', cellType: 'number', align: 'right', sortable: true, width: '7rem' },
      { key: 'available_qty', labelKey: 'inventory.stock.col.available', cellType: 'number', align: 'right', sortable: true, width: '7rem' },
      { key: 'in_transit_qty', labelKey: 'inventory.stock.col.in_transit', cellType: 'number', align: 'right', sortable: true, width: '7rem' },
      { key: 'incoming_qty', labelKey: 'inventory.stock.col.incoming', cellType: 'number', align: 'right', sortable: true, width: '7rem' },
    ],
    filters: [
      { key: 'q', type: 'text', labelKey: 'COMMON_SEARCH', placeholderKey: 'COMMON_SEARCH' },
      { key: 'warehouse_id', type: 'text', labelKey: 'inventory.filter.warehouse', placeholderKey: 'inventory.filter.warehouse' },
      { key: 'below_min', type: 'toggle', labelKey: 'inventory.filter.below_min' },
      { key: 'near_expiry', type: 'toggle', labelKey: 'inventory.filter.near_expiry' },
    ],
    tabs: [
      { key: 'by-sku', value: 'by-sku', labelKey: 'inventory.view.by-sku' },
      { key: 'by-lot', value: 'by-lot', labelKey: 'inventory.view.by-lot' },
      { key: 'by-serial', value: 'by-serial', labelKey: 'inventory.view.by-serial' },
    ],
    tabParam: 'view',
    defaultSort: { field: 'available_qty', direction: 'asc' },
    actions: [{ key: 'audit', idSuffix: 'audit', labelKey: 'inventory.action.audit' }],
    contextActions: stockContext,
    drawerKind: 'stock-card',
  },
  receipts: {
    key: 'receipts',
    idPrefix: 'receipt',
    titleKey: 'inventory.receipt.title',
    rowIdKey: 'id',
    columns: [
      { key: 'voucher_no', labelKey: 'inventory.col.voucher_no', cellType: 'code', sortable: true, width: '9rem' },
      { key: 'voucher_type', labelKey: 'inventory.col.voucher_type', cellType: 'enum', enumPrefix: 'enum.inventory.voucher_type.', width: '10rem' },
      { key: 'status', labelKey: 'inventory.col.status', cellType: 'badge', enumPrefix: VOUCHER_STATUS, width: '9rem' },
      { key: 'warehouse_code', labelKey: 'inventory.col.warehouse', width: '8rem' },
      { key: 'reference_code', labelKey: 'inventory.col.reference_code', width: '9rem' },
      { key: 'posting_at', labelKey: 'inventory.col.posting_at', cellType: 'date', sortable: true, width: '10rem' },
    ],
    filters: [
      { key: 'status', type: 'select', labelKey: 'inventory.filter.status', options: voucherStatusOptions },
      { key: 'voucher_type', type: 'select', labelKey: 'inventory.col.voucher_type', options: [
        { value: '', labelKey: 'COMMON_ALL' },
        { value: 'PURCHASE_IN', labelKey: 'enum.inventory.voucher_type.PURCHASE_IN' },
        { value: 'RETURN_IN', labelKey: 'enum.inventory.voucher_type.RETURN_IN' },
        { value: 'OPENING_BALANCE', labelKey: 'enum.inventory.voucher_type.OPENING_BALANCE' },
      ] },
      { key: 'warehouse_id', type: 'text', labelKey: 'inventory.filter.warehouse', placeholderKey: 'inventory.filter.warehouse' },
    ],
    defaultSort: { field: 'posting_at', direction: 'desc' },
    actions: [],
    contextActions: [VIEW_DETAIL, EDIT, FILTER_VALUE, COLUMNS],
    drawerKind: 'receipt',
    auditEntityType: 'VOUCHER',
  },
  issues: {
    key: 'issues',
    idPrefix: 'issue',
    titleKey: 'inventory.issue.title',
    rowIdKey: 'id',
    columns: [
      { key: 'voucher_no', labelKey: 'inventory.col.voucher_no', cellType: 'code', sortable: true, width: '9rem' },
      { key: 'voucher_type', labelKey: 'inventory.col.voucher_type', cellType: 'enum', enumPrefix: 'enum.inventory.voucher_type.', width: '10rem' },
      { key: 'status', labelKey: 'inventory.col.status', cellType: 'badge', enumPrefix: VOUCHER_STATUS, width: '9rem' },
      { key: 'warehouse_code', labelKey: 'inventory.col.warehouse', width: '8rem' },
      { key: 'reference_code', labelKey: 'inventory.col.reference_code', width: '9rem' },
      { key: 'posting_at', labelKey: 'inventory.col.posting_at', cellType: 'date', sortable: true, width: '10rem' },
    ],
    filters: [
      { key: 'status', type: 'select', labelKey: 'inventory.filter.status', options: voucherStatusOptions },
      { key: 'voucher_type', type: 'select', labelKey: 'inventory.filter.type', options: [
        { value: '', labelKey: 'COMMON_ALL' },
        { value: 'DELIVERY_OUT', labelKey: 'enum.inventory.voucher_type.DELIVERY_OUT' },
        { value: 'INTERNAL_ISSUE', labelKey: 'enum.inventory.voucher_type.INTERNAL_ISSUE' },
        { value: 'DISPOSAL_OUT', labelKey: 'enum.inventory.voucher_type.DISPOSAL_OUT' },
      ] },
    ],
    defaultSort: { field: 'posting_at', direction: 'desc' },
    actions: [],
    contextActions: [VIEW_DETAIL, EDIT, FILTER_VALUE, COLUMNS],
    drawerKind: 'issue',
    auditEntityType: 'VOUCHER',
  },
  transfers: {
    key: 'transfers',
    idPrefix: 'transfer',
    titleKey: 'inventory.transfer.title',
    rowIdKey: 'id',
    columns: [
      { key: 'voucher_no', labelKey: 'inventory.col.voucher_no', cellType: 'code', sortable: true, width: '9rem' },
      { key: 'from_warehouse_code', labelKey: 'inventory.col.from_warehouse', width: '9rem' },
      { key: 'to_warehouse_code', labelKey: 'inventory.col.to_warehouse', width: '9rem' },
      { key: 'status', labelKey: 'inventory.col.status', cellType: 'badge', enumPrefix: VOUCHER_STATUS, width: '9rem' },
      { key: 'in_transit_qty', labelKey: 'inventory.col.in_transit', cellType: 'number', align: 'right', width: '7rem' },
      { key: 'posting_at', labelKey: 'inventory.col.posting_at', cellType: 'date', width: '10rem' },
    ],
    filters: [
      { key: 'direction', type: 'select', labelKey: 'inventory.filter.direction', options: [
        { value: '', labelKey: 'COMMON_ALL' },
        { value: 'incoming', labelKey: 'inventory.action.receive' },
        { value: 'outgoing', labelKey: 'inventory.action.dispatch' },
      ] },
      { key: 'status', type: 'select', labelKey: 'inventory.filter.status', options: voucherStatusOptions },
    ],
    defaultSort: { field: 'posting_at', direction: 'desc' },
    actions: [],
    contextActions: [VIEW_DETAIL, FILTER_VALUE, COLUMNS],
    drawerKind: 'transfer',
    auditEntityType: 'VOUCHER',
  },
  stocktakes: {
    key: 'stocktakes',
    idPrefix: 'stocktake',
    titleKey: 'inventory.stocktake.title',
    rowIdKey: 'id',
    columns: [
      { key: 'session_no', labelKey: 'inventory.col.session_no', cellType: 'code', sortable: true, width: '10rem' },
      { key: 'warehouse_name', labelKey: 'inventory.col.warehouse', width: '10rem' },
      { key: 'status', labelKey: 'inventory.col.status', cellType: 'badge', enumPrefix: 'enum.inventory.stocktake_status.', width: '9rem' },
      { key: 'blind_count', labelKey: 'inventory.stocktake.blind.notice', cellType: 'bool', width: '8rem' },
      { key: 'snapshot_at', labelKey: 'inventory.col.created_at', cellType: 'date', width: '10rem' },
    ],
    filters: [
      { key: 'status', type: 'select', labelKey: 'inventory.filter.status', options: stocktakeStatusOptions },
      { key: 'warehouse_id', type: 'text', labelKey: 'inventory.filter.warehouse', placeholderKey: 'inventory.filter.warehouse' },
      { key: 'blind', type: 'toggle', labelKey: 'inventory.stocktake.blind.notice' },
    ],
    defaultSort: { field: 'session_no', direction: 'desc' },
    actions: [],
    contextActions: [VIEW_DETAIL, FILTER_VALUE, COLUMNS],
    drawerKind: 'stocktake',
    blindCapable: true,
    auditEntityType: 'STOCKTAKE',
  },
  'stock-card': {
    key: 'stock-card',
    idPrefix: 'stock-card',
    titleKey: 'inventory.context.view_card',
    rowIdKey: 'id',
    columns: [
      { key: 'posting_at', labelKey: 'inventory.col.posting_at', cellType: 'date', sortable: true, width: '11rem' },
      { key: 'movement_type', labelKey: 'inventory.col.movement_type', cellType: 'enum', enumPrefix: 'enum.inventory.movement_type.', width: '10rem' },
      { key: 'voucher_no', labelKey: 'inventory.col.voucher_no', cellType: 'code', width: '9rem' },
      { key: 'qty_delta', labelKey: 'inventory.col.qty', cellType: 'number', align: 'right', width: '8rem' },
      { key: 'balance_before', labelKey: 'inventory.col.balance_before', cellType: 'number', align: 'right', width: '8rem' },
      { key: 'balance_after', labelKey: 'inventory.col.balance_after', cellType: 'number', align: 'right', width: '8rem' },
    ],
    filters: [
      { key: 'from', type: 'text', labelKey: 'inventory.filter.from', placeholderKey: 'inventory.filter.from' },
      { key: 'to', type: 'text', labelKey: 'inventory.filter.to', placeholderKey: 'inventory.filter.to' },
      { key: 'sku_id', type: 'text', labelKey: 'inventory.col.sku', placeholderKey: 'inventory.col.sku' },
      { key: 'warehouse_id', type: 'text', labelKey: 'inventory.filter.warehouse', placeholderKey: 'inventory.filter.warehouse' },
    ],
    defaultSort: { field: 'posting_at', direction: 'desc' },
    actions: [],
    contextActions: [VIEW_DETAIL, FILTER_VALUE, COLUMNS],
  },
  reports: {
    key: 'reports',
    idPrefix: 'report',
    titleKey: 'inventory.report.xnt.title',
    rowIdKey: 'sku_id',
    // BUG-383: aging has many rows per SKU (different lot/bucket). Composite
    // business key keeps every row ID unique; XNT rows have no lot/bucket, so
    // empty parts are skipped and their IDs stay exactly `<sku_id>`.
    rowKeyFields: ['sku_id', 'lot_id', 'bucket'],
    columns: [
      { key: 'sku_code', labelKey: 'inventory.col.sku_code', cellType: 'code', sortable: true, width: '9rem' },
      { key: 'opening_qty', labelKey: 'inventory.col.balance_before', cellType: 'number', align: 'right', width: '8rem' },
      { key: 'received_qty', labelKey: 'inventory.col.actual_qty', cellType: 'number', align: 'right', width: '8rem' },
      { key: 'issued_qty', labelKey: 'inventory.col.picked_qty', cellType: 'number', align: 'right', width: '8rem' },
      { key: 'closing_qty', labelKey: 'inventory.col.balance_after', cellType: 'number', align: 'right', width: '8rem' },
    ],
    // Aging rows ship different fields from XNT; use matching columns (BUG rework).
    alternateColumns: {
      aging: [
        { key: 'sku_code', labelKey: 'inventory.col.sku_code', cellType: 'code', sortable: true, width: '9rem' },
        { key: 'lot_no', labelKey: 'inventory.col.lot', cellType: 'code', width: '10rem' },
        { key: 'on_hand_qty', labelKey: 'inventory.col.qty', cellType: 'number', align: 'right', width: '9rem' },
        { key: 'bucket', labelKey: 'inventory.report.aging.bucket', cellType: 'enum', enumPrefix: 'enum.inventory.aging_bucket.', width: '10rem' },
      ],
    },
    filters: [
      { key: 'report', type: 'select', labelKey: 'inventory.filter.report', options: [
        { value: 'xnt', labelKey: 'inventory.report.xnt.title' },
        { value: 'aging', labelKey: 'inventory.col.lot' },
      ] },
      { key: 'from', type: 'text', labelKey: 'inventory.filter.from', placeholderKey: 'inventory.filter.from' },
      { key: 'to', type: 'text', labelKey: 'inventory.filter.to', placeholderKey: 'inventory.filter.to' },
      { key: 'warehouse_id', type: 'text', labelKey: 'inventory.filter.warehouse', placeholderKey: 'inventory.filter.warehouse' },
    ],
    defaultSort: { field: 'sku_code', direction: 'asc' },
    actions: [{ key: 'export', idSuffix: 'export', labelKey: 'inventory.action.export' }],
    contextActions: [FILTER_VALUE, COLUMNS],
  },
  'period-locks': {
    key: 'period-locks',
    idPrefix: 'period',
    titleKey: 'inventory.period.title',
    rowIdKey: 'id',
    columns: [
      { key: 'period_month', labelKey: 'inventory.col.month', cellType: 'code', sortable: true, width: '9rem' },
      { key: 'closed_until', labelKey: 'inventory.col.closed_until', cellType: 'date', width: '11rem' },
      { key: 'status', labelKey: 'inventory.col.status', cellType: 'badge', enumPrefix: 'enum.inventory.period_status.', width: '8rem' },
    ],
    filters: [],
    defaultSort: { field: 'period_month', direction: 'desc' },
    actions: [
      { key: 'close', idSuffix: 'close', labelKey: 'inventory.action.close' },
      { key: 'unlock', idSuffix: 'unlock', labelKey: 'inventory.action.unlock' },
    ],
    contextActions: [VIEW_DETAIL, FILTER_VALUE, COLUMNS],
    drawerKind: 'period',
    auditEntityType: 'PERIOD',
  },
};

export const DEFAULT_SCREEN_KEY = 'stock';
