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
    CACHE_INVALIDATE("cache.invalidate");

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
