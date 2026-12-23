package com.vn9melody.openerp.plugins.crm.enums;

/** CRM domain enum (DES-API-S14-001 1.1 §1.4; 1-1 with TypeScript @shared/enums/crm.enum.ts). */
public enum LineageRelation {
    CONVERTED_TO,
    REVISED_FROM,
    QUOTED_TO,
    ORDERED_FROM,
    RESERVED_BY,
    DELIVERED_BY,
    INVOICED_BY,
    PAID_BY,
    RETURNED_BY,
    SETTLED_BY,
    DOCUMENTED_BY,
    TICKET_FOR,
    CSAT_FOR;
}
