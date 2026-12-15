package com.vn9melody.openerp.plugins.inventory.api;

/** DES-API-S13-001 §5 — domain enum, 1-1 with @shared/enums/inventory.enum.ts. */
public enum InventoryMovementType {
    RECEIPT,
    ISSUE,
    TRANSFER_OUT,
    TRANSFER_IN,
    RESERVATION,
    RESERVATION_RELEASE,
    STOCKTAKE_GAIN,
    STOCKTAKE_LOSS,
    REVERSAL,
    ADJUSTMENT
}
