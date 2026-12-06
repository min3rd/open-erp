package com.vn9melody.openerp.plugins.doctpl.enums;

/** Sprint 16 enum: mirrors the TypeScript union 1:1. */
public enum EmailDeliveryStatus {
    QUEUED,
    SENDING,
    SENT,
    DELIVERED,
    FAILED,
    BOUNCED,
    COMPLAINT
}
