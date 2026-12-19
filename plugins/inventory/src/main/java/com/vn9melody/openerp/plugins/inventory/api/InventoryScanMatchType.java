package com.vn9melody.openerp.plugins.inventory.api;

/** DES-API-S13-003 0.3 §4.1 — scan match priority/type, 1-1 with frontend enum. */
public enum InventoryScanMatchType {
    SKU_CODE,
    BARCODE,
    LOT_NO,
    SERIAL_NO,
    BIN_CODE
}
