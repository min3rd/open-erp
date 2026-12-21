import { TableColumn } from '@shared';
import {
  InventoryActiveStatus,
  InventoryLotQcStatus,
  InventorySerialStatus,
  InventoryStocktakeStatus,
  InventoryTrackingMode,
  InventoryVoucherStatus,
} from './inventory.enum';

export type InventoryCellType = 'text' | 'code' | 'number' | 'enum' | 'date' | 'dateOnly' | 'bool' | 'badge' | 'code_name';

export interface InventoryColumn extends TableColumn {
  /** Presentation hint; raw value remains untouched in the DTO. */
  cellType?: InventoryCellType;
  /** Field holding the display name for `cellType: 'code_name'` (BUG-763). */
  nameKey?: string;
  /** i18n prefix for enum values, e.g. `enum.inventory.voucher_status.`. */
  enumPrefix?: string;
  /** Optional alternate field to read from the row. */
  valueKey?: string;
  /** Shown when the raw value is null/empty (i18n key). */
  emptyKey?: string;
  /** Column is removed entirely when the permission is missing. */
  requiresPermission?: string;
}

export interface InventoryFilterOption {
  value: string;
  labelKey: string;
}

export interface InventoryFilterVisibleWhen {
  param: string;
  values: string[];
}

export interface InventoryFilter {
  key: string;
  type: 'text' | 'select' | 'toggle' | 'date' | 'warehouse' | 'sku';
  labelKey: string;
  options?: InventoryFilterOption[];
  placeholderKey?: string;
  /** Render only when another URL param matches one of the values. */
  visibleWhen?: InventoryFilterVisibleWhen;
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
  /** Toolbar action ignored when permission is missing (no disabled dead button). */
  requiresPermission?: string;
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
  /** Alternate column sets keyed by a route param value (default param `report`). */
  alternateColumns?: Record<string, InventoryColumn[]>;
  alternateColumnsParam?: string;
  /** Drawer kind used by generic row click (per-screen drawers override). */
  drawerKind?: string;
  /** Audited entity_type used for the in-drawer audit trail. */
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
  ...Object.values(InventoryTrackingMode).map((value) => ({
    value,
    labelKey: `enum.inventory.tracking_mode.${value}`,
  })),
];

const lotQcOptions: InventoryFilterOption[] = [
  { value: '', labelKey: 'COMMON_ALL' },
  ...Object.values(InventoryLotQcStatus).map((value) => ({
    value,
    labelKey: `enum.inventory.lot_qc_status.${value}`,
  })),
];

const serialStatusOptions: InventoryFilterOption[] = [
  { value: '', labelKey: 'COMMON_ALL' },
  ...Object.values(InventorySerialStatus).map((value) => ({
    value,
    labelKey: `enum.inventory.serial_status.${value}`,
  })),
];

const bucketOptions: InventoryFilterOption[] = [
  { value: '', labelKey: 'COMMON_ALL' },
  ...['NO_EXPIRY', 'EXPIRED', '0_30', '31_90', 'OVER_90'].map((value) => ({
    value,
    labelKey: `enum.inventory.aging_bucket.${value}`,
  })),
];

const auditEntityOptions: InventoryFilterOption[] = [
  { value: '', labelKey: 'COMMON_ALL' },
  ...['WAREHOUSE', 'WAREHOUSE_ZONE', 'WAREHOUSE_RACK', 'WAREHOUSE_BIN', 'SKU', 'LOT', 'CONFIG',
    'PERIOD_LOCK', 'VOUCHER', 'STOCKTAKE_SESSION', 'TRANSFER_DISCREPANCY', 'RESERVATION'].map((value) => ({
    value,
    labelKey: `inventory.audit.entity.${value}`,
  })),
];

const VOUCHER_STATUS = 'enum.inventory.voucher_status.';

const VIEW_DETAIL: InventoryActionDef = {
  key: 'view_detail', idSuffix: 'view-detail', labelKey: 'inventory.context.view_detail',
};
const EDIT: InventoryActionDef = {
  key: 'edit', idSuffix: 'edit', labelKey: 'COMMON_EDIT', requiresPermission: 'inventory:warehouse:manage',
};
const FILTER_VALUE: InventoryActionDef = {
  key: 'filter_value', idSuffix: 'filter-value', labelKey: 'inventory.context.filter_value',
};
const COLUMNS: InventoryActionDef = {
  key: 'columns', idSuffix: 'columns', labelKey: 'COMMON_COLUMNS',
};

const slugFilters = { key: 'q', type: 'text' as const, labelKey: 'COMMON_SEARCH', placeholderKey: 'COMMON_SEARCH' };

export const INVENTORY_SCREEN_CONFIGS: Record<string, InventoryScreenConfig> = {
  home: {
    key: 'home', idPrefix: 'home', titleKey: 'inventory.home.title', rowIdKey: 'id',
    columns: [], filters: [], actions: [], contextActions: [],
  },
  warehouses: {
    key: 'warehouses',
    idPrefix: 'warehouse',
    titleKey: 'inventory.warehouse.title',
    rowIdKey: 'id',
    columns: [
      { key: 'code', labelKey: 'inventory.col.code', cellType: 'code', sortable: true, width: '8rem' },
      { key: 'name', labelKey: 'inventory.col.name', sortable: true },
      { key: 'warehouse_type', labelKey: 'inventory.col.type', cellType: 'enum', enumPrefix: 'enum.inventory.warehouse_type.', width: '9rem' },
      { key: 'bin_mode', labelKey: 'inventory.filter.bin_mode', cellType: 'enum', enumPrefix: 'enum.inventory.bin_mode.', width: '9rem' },
      { key: 'branch_name', labelKey: 'inventory.col.branch', width: '9rem', emptyKey: 'inventory.branch.unavailable' },
      { key: 'status', labelKey: 'inventory.col.status', cellType: 'badge', enumPrefix: 'enum.inventory.active_status.', width: '6rem' },
      { key: 'allow_negative_stock', labelKey: 'inventory.warehouse.field.allow_negative', cellType: 'bool', width: '8rem' },
      { key: 'require_qc', labelKey: 'inventory.warehouse.field.require_qc', cellType: 'bool', width: '7rem' },
      { key: 'form_version', labelKey: 'inventory.col.form_version', width: '7rem' },
    ],
    filters: [
      slugFilters,
      { key: 'status', type: 'select', labelKey: 'inventory.filter.status', options: statusOptions },
      { key: 'branch', type: 'select', labelKey: 'inventory.filter.branch', options: [{ value: '', labelKey: 'COMMON_ALL' }] },
      { key: 'missing_bins', type: 'toggle', labelKey: 'inventory.filter.missing_bins' },
      { key: 'has_frozen_bins', type: 'toggle', labelKey: 'inventory.filter.has_frozen_bins' },
    ],
    defaultSort: { field: 'code', direction: 'asc' },
    actions: [{ key: 'create', idSuffix: 'create', labelKey: 'inventory.warehouse.btn.create', requiresPermission: 'inventory:warehouse:manage' }],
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
      { key: 'base_uom', labelKey: 'inventory.col.base_uom', width: '7rem', emptyKey: 'inventory.uom.unavailable' },
      { key: 'tracking_mode', labelKey: 'inventory.sku.tracking.mode', cellType: 'enum', enumPrefix: 'enum.inventory.tracking_mode.', width: '9rem' },
      { key: 'barcode', labelKey: 'inventory.sku.field.barcode', cellType: 'code', width: '8rem' },
      { key: 'category_name', labelKey: 'inventory.col.category', width: '9rem', emptyKey: 'inventory.category.unavailable' },
      { key: 'status', labelKey: 'inventory.col.status', cellType: 'badge', enumPrefix: 'enum.inventory.active_status.', width: '6rem' },
      { key: 'min_qty', labelKey: 'inventory.sku.field.min_qty', cellType: 'number', align: 'right', width: '7rem' },
      { key: 'max_qty', labelKey: 'inventory.sku.field.max_qty', cellType: 'number', align: 'right', width: '7rem' },
      { key: 'safety_stock', labelKey: 'inventory.sku.field.safety_stock', cellType: 'number', align: 'right', width: '7rem' },
    ],
    filters: [
      slugFilters,
      { key: 'tracking_mode', type: 'select', labelKey: 'inventory.sku.tracking.mode', options: trackingOptions },
      { key: 'status', type: 'select', labelKey: 'inventory.filter.status', options: statusOptions },
    ],
    defaultSort: { field: 'sku_code', direction: 'asc' },
    actions: [{ key: 'create', idSuffix: 'create', labelKey: 'COMMON_CREATE', requiresPermission: 'inventory:sku:manage' }],
    contextActions: [VIEW_DETAIL, EDIT, FILTER_VALUE, COLUMNS],
    drawerKind: 'sku',
    auditEntityType: 'SKU',
  },
  lots: {
    key: 'lots',
    idPrefix: 'lot',
    titleKey: 'inventory.lot.title',
    rowIdKey: 'id',
    columns: [
      { key: 'sku_code', labelKey: 'inventory.col.sku_code', cellType: 'code', sortable: true, width: '9rem' },
      { key: 'sku_name', labelKey: 'inventory.col.name', sortable: true },
      { key: 'lot_no', labelKey: 'inventory.col.lot_no', cellType: 'code', sortable: true, width: '9rem' },
      { key: 'expiry_date', labelKey: 'inventory.col.expiry_date', cellType: 'dateOnly', width: '9rem', emptyKey: 'inventory.lot.no_expiry' },
      { key: 'qc_status', labelKey: 'inventory.col.qc_status', cellType: 'badge', enumPrefix: 'enum.inventory.lot_qc_status.', width: '8rem' },
      { key: 'unit_cost', labelKey: 'inventory.col.unit_cost', cellType: 'number', align: 'right', width: '8rem', requiresPermission: 'inventory:cost:view' },
    ],
    alternateColumns: {
      serials: [
        { key: 'serial_no', labelKey: 'inventory.col.serial_no', cellType: 'code', sortable: true, width: '10rem' },
        { key: 'sku_code', labelKey: 'inventory.col.sku_code', cellType: 'code', width: '9rem' },
        { key: 'sku_name', labelKey: 'inventory.col.name', width: '10rem' },
        { key: 'status', labelKey: 'inventory.col.status', cellType: 'badge', enumPrefix: 'enum.inventory.serial_status.', width: '8rem' },
        { key: 'current_warehouse_code', labelKey: 'inventory.col.warehouse', cellType: 'code_name', nameKey: 'current_warehouse_name', width: '9rem', emptyKey: 'inventory.warehouse.unavailable' },
      ],
    },
    alternateColumnsParam: 'tab',
    tabs: [
      { key: 'lots', value: 'lots', labelKey: 'inventory.lot.tab.lots' },
      { key: 'serials', value: 'serials', labelKey: 'inventory.lot.tab.serials' },
    ],
    tabParam: 'tab',
    filters: [
      { key: 'q', type: 'text', labelKey: 'COMMON_SEARCH', placeholderKey: 'inventory.lot.filter.q_placeholder', visibleWhen: { param: 'tab', values: ['', 'lots'] } },
      { key: 'sku', type: 'sku', labelKey: 'inventory.col.sku', placeholderKey: 'inventory.sku.picker.placeholder' },
      { key: 'qc_status', type: 'select', labelKey: 'inventory.filter.qc_status', options: lotQcOptions, visibleWhen: { param: 'tab', values: ['', 'lots'] } },
      { key: 'serial_no', type: 'text', labelKey: 'inventory.lot.filter.serial_no', placeholderKey: 'inventory.lot.filter.serial_no', visibleWhen: { param: 'tab', values: ['serials'] } },
      { key: 'status', type: 'select', labelKey: 'inventory.filter.status', options: serialStatusOptions, visibleWhen: { param: 'tab', values: ['serials'] } },
    ],
    defaultSort: { field: 'lot_no', direction: 'asc' },
    actions: [],
    contextActions: [VIEW_DETAIL, FILTER_VALUE, COLUMNS],
  },
  stock: {
    key: 'stock',
    idPrefix: 'stock',
    titleKey: 'inventory.stock.title',
    rowIdKey: 'id',
    rowKeyFields: ['warehouse_id', 'bin_id', 'sku_id', 'lot_id'],
    columns: [
      { key: 'sku_code', labelKey: 'inventory.col.sku_code', cellType: 'code', sortable: true, width: '9rem' },
      { key: 'sku_name', labelKey: 'inventory.col.name', sortable: true },
      { key: 'warehouse_code', labelKey: 'inventory.col.warehouse', cellType: 'code_name', nameKey: 'warehouse_name', width: '10rem' },
      { key: 'bin_code', labelKey: 'inventory.col.bin', cellType: 'code_name', nameKey: 'bin_name', width: '9rem', emptyKey: 'inventory.bin.unassigned' },
      { key: 'lot_no', labelKey: 'inventory.col.lot', width: '8rem', emptyKey: 'inventory.lot.no_lot' },
      { key: 'on_hand_qty', labelKey: 'inventory.stock.col.on_hand', cellType: 'number', align: 'right', sortable: true, width: '7rem' },
      { key: 'reserved_qty', labelKey: 'inventory.stock.col.reserved', cellType: 'number', align: 'right', sortable: true, width: '7rem' },
      { key: 'available_qty', labelKey: 'inventory.stock.col.available', cellType: 'number', align: 'right', sortable: true, width: '7rem' },
      { key: 'in_transit_qty', labelKey: 'inventory.stock.col.in_transit', cellType: 'number', align: 'right', sortable: true, width: '7rem' },
      { key: 'incoming_qty', labelKey: 'inventory.stock.col.incoming', cellType: 'number', align: 'right', sortable: true, width: '7rem' },
      { key: 'unit_cost', labelKey: 'inventory.col.unit_cost', cellType: 'number', align: 'right', width: '8rem', requiresPermission: 'inventory:cost:view' },
      { key: 'stock_value', labelKey: 'inventory.col.stock_value', cellType: 'number', align: 'right', width: '9rem', requiresPermission: 'inventory:cost:view' },
    ],
    filters: [
      slugFilters,
      { key: 'sku', type: 'sku', labelKey: 'inventory.col.sku', placeholderKey: 'inventory.sku.picker.placeholder' },
      { key: 'below_min', type: 'toggle', labelKey: 'inventory.filter.below_min' },
      { key: 'near_expiry', type: 'toggle', labelKey: 'inventory.filter.near_expiry' },
    ],
    defaultSort: { field: 'available_qty', direction: 'asc' },
    actions: [],
    contextActions: [VIEW_DETAIL, FILTER_VALUE, COLUMNS],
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
      { key: 'warehouse_code', labelKey: 'inventory.col.warehouse', cellType: 'code_name', nameKey: 'warehouse_name', width: '10rem' },
      { key: 'reference_code', labelKey: 'inventory.col.reference_code', width: '9rem' },
      { key: 'posting_at', labelKey: 'inventory.col.posting_at', cellType: 'date', sortable: true, width: '10rem' },
      { key: 'form_version', labelKey: 'inventory.col.form_version', width: '7rem' },
    ],
    filters: [
      { key: 'status', type: 'select', labelKey: 'inventory.filter.status', options: voucherStatusOptions },
      { key: 'voucher_type', type: 'select', labelKey: 'inventory.filter.voucher_type', options: [
        { value: '', labelKey: 'COMMON_ALL' },
        { value: 'PURCHASE_IN', labelKey: 'enum.inventory.voucher_type.PURCHASE_IN' },
        { value: 'RETURN_IN', labelKey: 'enum.inventory.voucher_type.RETURN_IN' },
        { value: 'OPENING_BALANCE', labelKey: 'enum.inventory.voucher_type.OPENING_BALANCE' },
        { value: 'OTHER_IN', labelKey: 'enum.inventory.voucher_type.OTHER_IN' },
        { value: 'STOCKTAKE_GAIN', labelKey: 'enum.inventory.voucher_type.STOCKTAKE_GAIN' },
      ] },
    ],
    defaultSort: { field: 'posting_at', direction: 'desc' },
    actions: [{ key: 'create', idSuffix: 'create', labelKey: 'inventory.receipt.btn.create', requiresPermission: 'inventory:voucher:manage' }],
    contextActions: [VIEW_DETAIL, COLUMNS],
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
      { key: 'from_warehouse_code', labelKey: 'inventory.col.from_warehouse', cellType: 'code_name', nameKey: 'from_warehouse_name', width: '10rem' },
      { key: 'reference_code', labelKey: 'inventory.col.reference_code', width: '9rem' },
      { key: 'posting_at', labelKey: 'inventory.col.posting_at', cellType: 'date', sortable: true, width: '10rem' },
    ],
    filters: [
      { key: 'status', type: 'select', labelKey: 'inventory.filter.status', options: voucherStatusOptions },
      { key: 'voucher_type', type: 'select', labelKey: 'inventory.filter.voucher_type', options: [
        { value: '', labelKey: 'COMMON_ALL' },
        { value: 'DELIVERY_OUT', labelKey: 'enum.inventory.voucher_type.DELIVERY_OUT' },
        { value: 'INTERNAL_ISSUE', labelKey: 'enum.inventory.voucher_type.INTERNAL_ISSUE' },
        { value: 'SUPPLIER_RETURN', labelKey: 'enum.inventory.voucher_type.SUPPLIER_RETURN' },
        { value: 'DISPOSAL_OUT', labelKey: 'enum.inventory.voucher_type.DISPOSAL_OUT' },
        { value: 'OTHER_OUT', labelKey: 'enum.inventory.voucher_type.OTHER_OUT' },
      ] },
    ],
    defaultSort: { field: 'posting_at', direction: 'desc' },
    actions: [{ key: 'create', idSuffix: 'create', labelKey: 'inventory.issue.btn.create', requiresPermission: 'inventory:voucher:manage' }],
    contextActions: [VIEW_DETAIL, COLUMNS],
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
      { key: 'from_warehouse_code', labelKey: 'inventory.col.from_warehouse', cellType: 'code_name', nameKey: 'from_warehouse_name', width: '11rem' },
      { key: 'to_warehouse_code', labelKey: 'inventory.col.to_warehouse', cellType: 'code_name', nameKey: 'to_warehouse_name', width: '11rem' },
      { key: 'status', labelKey: 'inventory.col.status', cellType: 'badge', enumPrefix: VOUCHER_STATUS, width: '11rem' },
      { key: 'in_transit_qty', labelKey: 'inventory.col.in_transit', cellType: 'number', align: 'right', width: '7rem' },
      { key: 'posting_at', labelKey: 'inventory.col.posting_at', cellType: 'date', width: '10rem' },
      { key: 'reference_code', labelKey: 'inventory.col.reference_code', width: '9rem' },
    ],
    filters: [
      { key: 'status', type: 'select', labelKey: 'inventory.filter.status', options: voucherStatusOptions },
    ],
    defaultSort: { field: 'posting_at', direction: 'desc' },
    actions: [{ key: 'create', idSuffix: 'create', labelKey: 'inventory.transfer.btn.create', requiresPermission: 'inventory:voucher:manage' }],
    contextActions: [VIEW_DETAIL, COLUMNS],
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
      { key: 'warehouse_name', labelKey: 'inventory.col.warehouse', width: '11rem', emptyKey: 'inventory.warehouse.unavailable' },
      { key: 'scope_type', labelKey: 'inventory.stocktake.field.scope_type', cellType: 'enum', enumPrefix: 'enum.inventory.scope_type.', width: '7rem' },
      { key: 'status', labelKey: 'inventory.col.status', cellType: 'badge', enumPrefix: 'enum.inventory.stocktake_status.', width: '9rem' },
      { key: 'blind_count', labelKey: 'inventory.stocktake.blind.short', cellType: 'bool', width: '7rem' },
      { key: 'snapshot_at', labelKey: 'inventory.col.created_at', cellType: 'date', width: '10rem' },
      { key: 'warehouse_code', labelKey: 'inventory.col.warehouse_code', cellType: 'code', width: '8rem' },
    ],
    filters: [
      { key: 'status', type: 'select', labelKey: 'inventory.filter.status', options: stocktakeStatusOptions },
    ],
    defaultSort: { field: 'session_no', direction: 'desc' },
    actions: [{ key: 'create', idSuffix: 'create', labelKey: 'inventory.stocktake.btn.create', requiresPermission: 'inventory:stocktake:manage' }],
    contextActions: [VIEW_DETAIL, COLUMNS],
    drawerKind: 'stocktake',
    auditEntityType: 'STOCKTAKE_SESSION',
  },
  'stock-card': {
    key: 'stock-card',
    idPrefix: 'stock-card',
    titleKey: 'inventory.context.view_card',
    rowIdKey: 'id',
    columns: [
      { key: 'posting_at', labelKey: 'inventory.col.posting_at', cellType: 'date', sortable: true, width: '11rem' },
      { key: 'movement_type', labelKey: 'inventory.col.movement_type', cellType: 'enum', enumPrefix: 'enum.inventory.movement_type.', width: '10rem' },
      { key: 'voucher_no', labelKey: 'inventory.col.voucher_no', cellType: 'code', width: '9rem', emptyKey: 'inventory.voucher.no_code' },
      { key: 'sku_code', labelKey: 'inventory.col.sku_code', cellType: 'code_name', nameKey: 'sku_name', width: '10rem' },
      { key: 'warehouse_code', labelKey: 'inventory.col.warehouse', cellType: 'code_name', nameKey: 'warehouse_name', width: '10rem' },
      { key: 'bin_code', labelKey: 'inventory.col.bin', cellType: 'code_name', nameKey: 'bin_name', width: '9rem' },
      { key: 'lot_no', labelKey: 'inventory.col.lot', cellType: 'code', width: '8rem' },
      { key: 'qty_delta', labelKey: 'inventory.col.qty_delta', cellType: 'number', align: 'right', width: '8rem' },
      { key: 'balance_before', labelKey: 'inventory.col.balance_before', cellType: 'number', align: 'right', width: '8rem' },
      { key: 'balance_after', labelKey: 'inventory.col.balance_after', cellType: 'number', align: 'right', width: '8rem' },
      { key: 'unit_cost', labelKey: 'inventory.col.unit_cost', cellType: 'number', align: 'right', width: '8rem', requiresPermission: 'inventory:cost:view' },
    ],
    filters: [
      { key: 'sku', type: 'sku', labelKey: 'inventory.col.sku', placeholderKey: 'inventory.stock_card.pick_sku' },
      { key: 'warehouse', type: 'warehouse', labelKey: 'inventory.filter.warehouse', placeholderKey: 'inventory.warehouse.picker.prompt' },
      { key: 'from', type: 'date', labelKey: 'inventory.filter.from', placeholderKey: 'inventory.filter.date_placeholder' },
      { key: 'to', type: 'date', labelKey: 'inventory.filter.to', placeholderKey: 'inventory.filter.date_placeholder' },
    ],
    defaultSort: { field: 'posting_at', direction: 'desc' },
    actions: [],
    contextActions: [VIEW_DETAIL, COLUMNS],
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
      { key: 'sku_name', labelKey: 'inventory.col.name', sortable: true, width: '11rem' },
      { key: 'opening_qty', labelKey: 'inventory.report.col.opening', cellType: 'number', align: 'right', sortable: true, width: '8rem' },
      { key: 'received_qty', labelKey: 'inventory.report.col.received', cellType: 'number', align: 'right', sortable: true, width: '8rem' },
      { key: 'issued_qty', labelKey: 'inventory.report.col.issued', cellType: 'number', align: 'right', sortable: true, width: '8rem' },
      { key: 'closing_qty', labelKey: 'inventory.report.col.closing', cellType: 'number', align: 'right', sortable: true, width: '8rem' },
    ],
    alternateColumns: {
      aging: [
        { key: 'sku_code', labelKey: 'inventory.col.sku_code', cellType: 'code_name', nameKey: 'sku_name', sortable: true, width: '11rem' },
        { key: 'lot_no', labelKey: 'inventory.col.lot', cellType: 'code', sortable: true, width: '10rem', emptyKey: 'inventory.lot.no_lot' },
        { key: 'on_hand_qty', labelKey: 'inventory.stock.col.on_hand', cellType: 'number', align: 'right', sortable: true, width: '9rem' },
        { key: 'bucket', labelKey: 'inventory.report.aging.bucket', cellType: 'enum', enumPrefix: 'enum.inventory.aging_bucket.', sortable: true, width: '10rem' },
      ],
    },
    alternateColumnsParam: 'report',
    tabs: [
      { key: 'xnt', value: 'xnt', labelKey: 'inventory.report.tab.xnt' },
      { key: 'aging', value: 'aging', labelKey: 'inventory.report.tab.aging' },
    ],
    tabParam: 'report',
    filters: [
      { key: 'report', type: 'select', labelKey: 'inventory.filter.report', options: [
        { value: '', labelKey: 'inventory.report.tab.xnt' },
        { value: 'xnt', labelKey: 'inventory.report.tab.xnt' },
        { value: 'aging', labelKey: 'inventory.report.tab.aging' },
      ] },
      { key: 'from', type: 'date', labelKey: 'inventory.filter.from', placeholderKey: 'inventory.filter.date_placeholder', visibleWhen: { param: 'report', values: ['', 'xnt'] } },
      { key: 'to', type: 'date', labelKey: 'inventory.filter.to', placeholderKey: 'inventory.filter.date_placeholder', visibleWhen: { param: 'report', values: ['', 'xnt'] } },
      { key: 'warehouse', type: 'warehouse', labelKey: 'inventory.filter.warehouse', placeholderKey: 'inventory.warehouse.picker.prompt' },
      { key: 'sku', type: 'sku', labelKey: 'inventory.col.sku', placeholderKey: 'inventory.sku.picker.placeholder', visibleWhen: { param: 'report', values: ['', 'xnt'] } },
      { key: 'bucket', type: 'select', labelKey: 'inventory.report.aging.bucket', options: bucketOptions, visibleWhen: { param: 'report', values: ['aging'] } },
    ],
    defaultSort: { field: 'sku_code', direction: 'asc' },
    actions: [{ key: 'export', idSuffix: 'export', labelKey: 'inventory.report.export.btn', requiresPermission: 'inventory:stock:read' }],
    contextActions: [COLUMNS],
  },
  policy: {
    key: 'policy', idPrefix: 'policy', titleKey: 'inventory.policy.title', rowIdKey: 'id',
    columns: [], filters: [], actions: [], contextActions: [],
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
      { key: 'closed_by_name', labelKey: 'inventory.period.col.maker', width: '10rem', emptyKey: 'inventory.period.maker_unknown' },
      { key: 'closed_at', labelKey: 'inventory.col.created_at', cellType: 'date', width: '10rem' },
      { key: 'unlocked_at', labelKey: 'inventory.period.col.unlocked_at', cellType: 'date', width: '10rem' },
      { key: 'unlock_approver_name', labelKey: 'inventory.period.col.approver', width: '10rem', emptyKey: 'inventory.period.unlock.approver_unknown' },
      { key: 'unlock_reason', labelKey: 'inventory.period.col.unlock_reason', width: '10rem', emptyKey: 'inventory.value.none' },
    ],
    filters: [],
    defaultSort: { field: 'period_month', direction: 'desc' },
    actions: [{ key: 'close', idSuffix: 'close', labelKey: 'inventory.action.close', requiresPermission: 'inventory:period:manage' }],
    contextActions: [VIEW_DETAIL, EDIT, COLUMNS],
    drawerKind: 'period',
    auditEntityType: 'PERIOD_LOCK',
  },
  audit: {
    key: 'audit',
    idPrefix: 'audit',
    titleKey: 'inventory.audit.title',
    rowIdKey: 'event_id',
    columns: [
      { key: 'created_at', labelKey: 'inventory.col.created_at', cellType: 'date', sortable: true, width: '11rem' },
      { key: 'action', labelKey: 'inventory.col.action', cellType: 'badge', enumPrefix: 'enum.inventory.audit_event.', width: '8rem' },
      { key: 'entity_type', labelKey: 'inventory.audit.col.entity_type', cellType: 'enum', enumPrefix: 'inventory.audit.entity.', width: '10rem' },
      { key: 'actor', labelKey: 'inventory.audit.col.actor', width: '10rem', emptyKey: 'inventory.actor.unknown' },
      { key: 'reason', labelKey: 'inventory.audit.col.reason', width: '12rem', emptyKey: 'inventory.value.none' },
      { key: 'field', labelKey: 'inventory.audit.col.field', width: '8rem', emptyKey: 'inventory.value.none' },
    ],
    filters: [
      { key: 'entity_type', type: 'select', labelKey: 'inventory.audit.col.entity_type', options: auditEntityOptions },
      { key: 'from', type: 'date', labelKey: 'inventory.filter.from', placeholderKey: 'inventory.filter.date_placeholder' },
      { key: 'to', type: 'date', labelKey: 'inventory.filter.to', placeholderKey: 'inventory.filter.date_placeholder' },
    ],
    defaultSort: { field: 'created_at', direction: 'desc' },
    actions: [],
    contextActions: [COLUMNS],
  },
};

export const DEFAULT_SCREEN_KEY = 'home';
