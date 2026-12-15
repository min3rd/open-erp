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
    FORM_ENTITY_WRITE_FAILED("form.entity.write.failed"),

    /** X13 catalog fan-out: request a system-tenant catalog snapshot. */
    CATALOG_SNAPSHOT_REQUESTED("catalog.snapshot.requested"),
    /** X13 catalog fan-out: typed catalog snapshot published by the owning plugin. */
    CATALOG_SNAPSHOT_PUBLISHED("catalog.snapshot.published"),
    /** X13 catalog fan-out: a tenant applied a published snapshot. */
    CATALOG_SNAPSHOT_APPLIED("catalog.snapshot.applied"),
    /** X13 catalog fan-out: request a single-tenant catalog sync. */
    CATALOG_TENANT_SYNC_REQUESTED("catalog.tenant.sync.requested"),
    /** X13 catalog fan-out: a tenant applied a targeted catalog sync. */
    CATALOG_TENANT_SYNC_APPLIED("catalog.tenant.sync.applied"),

    /** X11: typed plugin business event published to openerp.events (no HTTP fan-in). */
    PLUGIN_BUSINESS_EVENT("plugin.business.event");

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
