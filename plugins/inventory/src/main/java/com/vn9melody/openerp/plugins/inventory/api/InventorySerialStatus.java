package com.vn9melody.openerp.plugins.inventory.api;

/** DES-API-S13-001 §5 — domain enum, 1-1 with @shared/enums/inventory.enum.ts. */
public enum InventorySerialStatus {
    IN_STOCK,
    RESERVED,
    IN_TRANSIT,
    ISSUED,
    DISPOSED,
    RETURNED
}
