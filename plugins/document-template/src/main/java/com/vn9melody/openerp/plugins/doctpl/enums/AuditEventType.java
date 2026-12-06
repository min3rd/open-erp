package com.vn9melody.openerp.plugins.doctpl.enums;

/** Sprint 16 enum: mirrors the TypeScript union 1:1. */
public enum AuditEventType {
    PREVIEW_EXPORT,
    DOWNLOAD,
    PRINT_ORIGINAL,
    PRINT_COPY,
    EMAIL_QUEUED,
    EMAIL_SENT,
    EMAIL_DELIVERED,
    EMAIL_FAILED,
    EMAIL_BOUNCED,
    EMAIL_COMPLAINT,
    QR_VERIFIED,
    BATCH_GENERATED
}
