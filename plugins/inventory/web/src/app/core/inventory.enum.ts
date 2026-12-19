/**
 * Domain enums 1-1 with DES-API-S13-001 §5 (Java `com.vn9melody.openerp.plugins.inventory.api`).
 *
 * NOTE: the work package's write scope did not grant `src/frontend/shared/enums/`,
 * so the contract is mirrored here inside the plugin. Promote to
 * `@shared/enums/inventory.enum.ts` only after PM extends the write scope.
 */

export enum InventoryWarehouseType {
  PHYSICAL = 'PHYSICAL',
  QUARANTINE = 'QUARANTINE',
  VIRTUAL_TRANSIT = 'VIRTUAL_TRANSIT',
  CONSIGNMENT = 'CONSIGNMENT',
}

export enum InventoryBinMode {
  NONE = 'NONE',
  SIMPLE = 'SIMPLE',
  FULL_TREE = 'FULL_TREE',
}

export enum InventoryTrackingMode {
  NONE = 'NONE',
  LOT_EXPIRY = 'LOT_EXPIRY',
  SERIAL = 'SERIAL',
}

export enum InventoryLotQcStatus {
  PENDING = 'PENDING',
  PASS = 'PASS',
  FAIL = 'FAIL',
  BLOCKED = 'BLOCKED',
  EXPIRED = 'EXPIRED',
}

export enum InventorySerialStatus {
  IN_STOCK = 'IN_STOCK',
  RESERVED = 'RESERVED',
  IN_TRANSIT = 'IN_TRANSIT',
  ISSUED = 'ISSUED',
  DISPOSED = 'DISPOSED',
  RETURNED = 'RETURNED',
}

export enum InventoryVoucherType {
  PURCHASE_IN = 'PURCHASE_IN',
  RETURN_IN = 'RETURN_IN',
  TRANSFER_IN = 'TRANSFER_IN',
  OPENING_BALANCE = 'OPENING_BALANCE',
  OTHER_IN = 'OTHER_IN',
  STOCKTAKE_GAIN = 'STOCKTAKE_GAIN',
  DELIVERY_OUT = 'DELIVERY_OUT',
  INTERNAL_ISSUE = 'INTERNAL_ISSUE',
  SUPPLIER_RETURN = 'SUPPLIER_RETURN',
  DISPOSAL_OUT = 'DISPOSAL_OUT',
  TRANSFER_OUT = 'TRANSFER_OUT',
  STOCKTAKE_LOSS = 'STOCKTAKE_LOSS',
  OTHER_OUT = 'OTHER_OUT',
  REVERSAL = 'REVERSAL',
}

export enum InventoryVoucherStatus {
  DRAFT = 'DRAFT',
  PENDING_APPROVAL = 'PENDING_APPROVAL',
  REJECTED = 'REJECTED',
  READY_TO_RECEIVE = 'READY_TO_RECEIVE',
  IN_QC = 'IN_QC',
  RECEIVING = 'RECEIVING',
  PARTIAL_POSTED = 'PARTIAL_POSTED',
  READY_TO_DISPATCH = 'READY_TO_DISPATCH',
  IN_TRANSIT = 'IN_TRANSIT',
  RECEIVED_WITH_DISCREPANCY = 'RECEIVED_WITH_DISCREPANCY',
  POSTED = 'POSTED',
  REVERSED = 'REVERSED',
  CANCELLED = 'CANCELLED',
}

export enum InventoryMovementType {
  RECEIPT = 'RECEIPT',
  ISSUE = 'ISSUE',
  TRANSFER_OUT = 'TRANSFER_OUT',
  TRANSFER_IN = 'TRANSFER_IN',
  RESERVATION = 'RESERVATION',
  RESERVATION_RELEASE = 'RESERVATION_RELEASE',
  STOCKTAKE_GAIN = 'STOCKTAKE_GAIN',
  STOCKTAKE_LOSS = 'STOCKTAKE_LOSS',
  REVERSAL = 'REVERSAL',
  ADJUSTMENT = 'ADJUSTMENT',
}

export enum InventoryReservationStatus {
  ACTIVE = 'ACTIVE',
  PARTIAL = 'PARTIAL',
  RELEASED = 'RELEASED',
  EXPIRED = 'EXPIRED',
  CONSUMED = 'CONSUMED',
}

export enum InventoryStocktakeStatus {
  DRAFT = 'DRAFT',
  COUNTING = 'COUNTING',
  REVIEWING = 'REVIEWING',
  PENDING_APPROVAL = 'PENDING_APPROVAL',
  POSTED = 'POSTED',
  RECONCILED = 'RECONCILED',
  CANCELLED = 'CANCELLED',
}

export enum InventoryCostStatus {
  PROVISIONAL = 'PROVISIONAL',
  FINAL = 'FINAL',
}

export enum InventoryDiscrepancyResolution {
  OPEN = 'OPEN',
  DISPOSED = 'DISPOSED',
  COMPENSATED = 'COMPENSATED',
  CLEARED = 'CLEARED',
}

export enum InventoryAuditEvent {
  CREATE = 'CREATE',
  UPDATE = 'UPDATE',
  STATUS_CHANGE = 'STATUS_CHANGE',
  POST = 'POST',
  REVERSE = 'REVERSE',
  PERIOD_CLOSE = 'PERIOD_CLOSE',
  PERIOD_UNLOCK = 'PERIOD_UNLOCK',
  QC = 'QC',
  RESERVE = 'RESERVE',
  RELEASE = 'RELEASE',
}

/** DES-UI 0.5 §11.7: picking strategies accepted by `pickingSuggestions(id, strategy)`. */
export enum PickingStrategy {
  FEFO = 'FEFO',
  FIFO = 'FIFO',
  SERIAL = 'SERIAL',
}

/** DES-API-S13-003 0.3 §4.1 — 1-1 with Java `InventoryScanMatchType`. */
export enum InventoryScanMatchType {
  SKU_CODE = 'SKU_CODE',
  BARCODE = 'BARCODE',
  LOT_NO = 'LOT_NO',
  SERIAL_NO = 'SERIAL_NO',
  BIN_CODE = 'BIN_CODE',
}

/** DES-API §5.3 resolve-discrepancy accepted values (non-OPEN). */
export enum InventoryTransferResolution {
  DISPOSED = 'DISPOSED',
  COMPENSATED = 'COMPENSATED',
  CLEARED = 'CLEARED',
}

/** DES-API §5.1 receive partial behaviour. */
export enum InventoryPartialAction {
  COMPLETE_SHORT = 'COMPLETE_SHORT',
  BACKORDER = 'BACKORDER',
}

/** DES-API §5.4 stocktake scope. */
export enum InventoryStocktakeScopeType {
  FULL = 'FULL',
  CYCLE = 'CYCLE',
}

/** DES-API 0.3 enums (1-1 with Java InventoryActiveStatus / InventoryPeriodStatus). */
export enum InventoryActiveStatus {
  ACTIVE = 'ACTIVE',
  INACTIVE = 'INACTIVE',
}

export enum InventoryPeriodStatus {
  ACTIVE = 'ACTIVE',
  UNLOCKED = 'UNLOCKED',
}
