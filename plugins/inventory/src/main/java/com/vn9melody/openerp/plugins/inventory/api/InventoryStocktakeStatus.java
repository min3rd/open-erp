package com.vn9melody.openerp.plugins.inventory.api;

/** DES-API-S13-001 §5 — domain enum, 1-1 with @shared/enums/inventory.enum.ts. */
public enum InventoryStocktakeStatus {
    DRAFT,
    COUNTING,
    REVIEWING,
    PENDING_APPROVAL,
    POSTED,
    RECONCILED,
    CANCELLED
}
