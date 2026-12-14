package com.vn9melody.openerp.modules.eventhub.outbox;

/**
 * Event types written to the transactional outbox. The wire value is
 * {@code lower.dot.case} so consumers do not depend on Java enum names.
 */
public enum OutboxEventType {

    EMAIL_VERIFICATION_OTP("email.otp"),
    EMAIL_BUSINESS_WELCOME("email.welcome"),
    EMAIL_PASSWORD_RESET("email.password-reset"),
    PLUGIN_DATA_CHANGED("plugin.data.changed"),
    CACHE_INVALIDATE("cache.invalidate"),
    /** Asynchronous cross-plugin write request (ADR-S21-003 §2.2.3). */
    FORM_ENTITY_WRITE_REQUESTED("form.entity.write.requested"),
    /** Target plugin applied a cross-plugin write request. */
    FORM_ENTITY_WRITE_APPLIED("form.entity.write.applied"),
    /** Target plugin rejected a cross-plugin write request. */
    FORM_ENTITY_WRITE_FAILED("form.entity.write.failed");

    private final String wireName;

    OutboxEventType(String wireName) {
        this.wireName = wireName;
    }

    public String wireName() {
        return wireName;
    }

    public static OutboxEventType fromWireName(String wireName) {
        for (OutboxEventType type : values()) {
            if (type.wireName.equals(wireName)) {
                return type;
            }
        }
        return null;
    }
}
