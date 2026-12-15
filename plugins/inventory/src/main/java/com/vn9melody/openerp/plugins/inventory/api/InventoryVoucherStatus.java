package com.vn9melody.openerp.plugins.inventory.api;

/** DES-API-S13-001 §5 — domain enum, 1-1 with @shared/enums/inventory.enum.ts. */
public enum InventoryVoucherStatus {
    DRAFT,
    PENDING_APPROVAL,
    REJECTED,
    READY_TO_RECEIVE,
    IN_QC,
    RECEIVING,
    PARTIAL_POSTED,
    READY_TO_DISPATCH,
    IN_TRANSIT,
    RECEIVED_WITH_DISCREPANCY,
    POSTED,
    REVERSED,
    CANCELLED
}
