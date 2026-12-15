package com.vn9melody.openerp.plugins.inventory.api;

/** DES-API-S13-001 §5 — domain enum, 1-1 with @shared/enums/inventory.enum.ts. */
public enum InventoryVoucherType {
    PURCHASE_IN,
    RETURN_IN,
    TRANSFER_IN,
    OPENING_BALANCE,
    OTHER_IN,
    STOCKTAKE_GAIN,
    DELIVERY_OUT,
    INTERNAL_ISSUE,
    SUPPLIER_RETURN,
    DISPOSAL_OUT,
    TRANSFER_OUT,
    STOCKTAKE_LOSS,
    OTHER_OUT,
    REVERSAL
}
