package com.vn9melody.openerp.plugins.employee.dto;

import com.fasterxml.jackson.databind.PropertyNamingStrategies;
import com.fasterxml.jackson.databind.annotation.JsonNaming;
import java.util.Map;
import java.util.UUID;

/**
 * TASK-623 / DES-API-S21-001 1.2 section 3.3 event envelope request and
 * response payloads (snake_case wire format).
 */
public final class CrossPluginEntityWriteDtos {

    private CrossPluginEntityWriteDtos() {
    }

    @JsonNaming(PropertyNamingStrategies.SnakeCaseStrategy.class)
    public record Request(
            String eventVersion,
            UUID eventId,
            UUID tenantId,
            String producer,
            String targetPlugin,
            String targetEntity,
            Map<String, Object> record,
            String idempotencyKey,
            String traceId) {
    }

    @JsonNaming(PropertyNamingStrategies.SnakeCaseStrategy.class)
    public record LegacyProxyRequest(
            String entityName,
            Map<String, Object> record,
            String idempotencyKey,
            String producer) {
    }

    @JsonNaming(PropertyNamingStrategies.SnakeCaseStrategy.class)
    public record Result(String aggregateId) {
    }
}
