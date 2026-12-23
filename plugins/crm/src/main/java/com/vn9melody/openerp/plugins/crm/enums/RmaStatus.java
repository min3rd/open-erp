package com.vn9melody.openerp.plugins.crm.enums;

/** CRM domain enum (DES-API-S14-001 1.1 §1.4; 1-1 with TypeScript @shared/enums/crm.enum.ts). */
public enum RmaStatus {
    DRAFT,
    PENDING_APPROVAL,
    REJECTED,
    APPROVED_WAIT_INVENTORY,
    STOCK_RECEIVED,
    COMPLETED,
    CANCELLED;
}
