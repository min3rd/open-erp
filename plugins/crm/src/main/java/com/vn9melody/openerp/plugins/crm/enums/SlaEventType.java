package com.vn9melody.openerp.plugins.crm.enums;

/** CRM domain enum (DES-API-S14-001 1.1 §1.4; 1-1 with TypeScript @shared/enums/crm.enum.ts). */
public enum SlaEventType {
    FIRST_RESPONSE_DUE_SET,
    RESPONSE_LOG,
    PAUSE,
    RESUME,
    WARNING_75,
    BREACH_100,
    ESCALATE,
    CLOSE,
    REOPEN;
}
