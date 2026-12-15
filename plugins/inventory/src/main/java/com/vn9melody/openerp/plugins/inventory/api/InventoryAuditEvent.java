package com.vn9melody.openerp.plugins.inventory.api;

/** DES-API-S13-001 §5 — domain enum, 1-1 with @shared/enums/inventory.enum.ts. */
public enum InventoryAuditEvent {
    CREATE,
    UPDATE,
    STATUS_CHANGE,
    POST,
    REVERSE,
    PERIOD_CLOSE,
    PERIOD_UNLOCK,
    QC,
    RESERVE,
    RELEASE
}
