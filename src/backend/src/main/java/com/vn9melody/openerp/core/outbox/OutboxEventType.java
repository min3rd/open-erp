package com.vn9melody.openerp.core.outbox;

/**
 * Auth email event types written to the legacy {@code event_outbox} table.
 * The monolith has no message broker; when {@code openerp.outbox.enabled} is
 * false (default) the auth flows dispatch email after commit directly.
 */
public enum OutboxEventType {

    EMAIL_VERIFICATION_OTP("email.otp"),
    EMAIL_BUSINESS_WELCOME("email.welcome"),
    EMAIL_PASSWORD_RESET("email.password-reset");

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
