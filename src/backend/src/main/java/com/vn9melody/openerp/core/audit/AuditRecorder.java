package com.vn9melody.openerp.core.audit;

import com.vn9melody.openerp.core.enums.AuditResult;
import java.util.Map;
import java.util.UUID;

/**
 * Audit recording contract of the Data Permission Enforcement Engine
 * (SOL-02, TASK-267/284).
 *
 * <p>The single CDI implementation is the platform {@code AuditLogService}
 * bridge; callers inject {@link AuditRecorder} directly.</p>
 */
public interface AuditRecorder {

    /**
     * Seed identity for platform lifecycle events that happen before the first
     * tenant admin exists (for example a blocked second-tenant registration on
     * a fresh SINGLE_COMPANY database, BUG-323). V10.3.4 seeds the users row;
     * it has no credentials and cannot log in.
     */
    UUID SYSTEM_ACTOR_ID = UUID.fromString("00000000-0000-0000-0000-0000000000a1");

    /**
     * Immutable audit event payload. Keys of {@code details} must use
     * {@link com.vn9melody.openerp.core.enums.ResponseKey} constants.
     */
    record AuditEvent(
        UUID tenantId,
        UUID actorUserId,
        String action,
        String resourceType,
        UUID resourceId,
        AuditResult result,
        Map<String, Object> details,
        String ipAddress
    ) {
        public AuditEvent {
            Map<String, Object> safe = new java.util.LinkedHashMap<>();
            if (details != null) {
                details.forEach((key, value) -> {
                    if (key != null && value != null) {
                        safe.put(key, value);
                    }
                });
            }
            details = Map.copyOf(safe);
            result = result != null ? result : AuditResult.SUCCESS;
        }
    }

    void record(AuditEvent event);
}
