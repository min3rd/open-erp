package com.vn9melody.openerp.plugins.doctpl.support;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.vn9melody.openerp.plugin.sdk.event.ModuleEventPublisher;
import com.vn9melody.openerp.plugin.sdk.runtime.TenantContext;
import com.vn9melody.openerp.plugins.spi.TenantContextBridge;
import io.agroal.api.AgroalDataSource;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import jakarta.transaction.Transactional;
import java.nio.charset.StandardCharsets;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.Types;
import java.util.List;
import java.util.UUID;

/**
 * Test-only {@link ModuleEventPublisher} that writes real
 * {@code module_outbox_events} rows in the caller's JTA transaction, mirroring
 * Core's {@code ModuleEventPublisherImpl} (same event-id derivation and
 * {@code ON CONFLICT (tenant_id, event_id) DO NOTHING} semantics).
 */
@ApplicationScoped
public class TestOutboxPublisher implements ModuleEventPublisher {

    private static final ObjectMapper MAPPER = new ObjectMapper();
    private static final List<String> MODULE_KEYS = List.of(
            "catalog", "org-structure", "employee", "form", "workflow", "attendance",
            "document-template", "in-app-notification", "office-webapp", "inventory", "crm");

    @Inject
    AgroalDataSource dataSource;

    @Inject
    TenantContext context;

    @Override
    public boolean publish(String eventType, String entity, String aggregateId, Object payload,
                           String idempotencyKey) {
        return publish(null, eventType, entity, aggregateId, payload, idempotencyKey);
    }

    @Override
    @Transactional
    public boolean publish(UUID explicitTenantId, String eventType, String entity, String aggregateId,
                           Object payload, String idempotencyKey) {
        if (eventType == null || eventType.isBlank()) {
            return false;
        }
        UUID tenantId = explicitTenantId != null ? explicitTenantId
                : (context != null && context.tenantId() != null
                ? context.tenantId() : TenantContextBridge.currentTenantId());
        if (tenantId == null) {
            return false;
        }
        UUID eventId = eventIdFor(eventType, idempotencyKey);
        String jsonPayload;
        try {
            jsonPayload = payload == null ? "{}" : MAPPER.writeValueAsString(payload);
        } catch (Exception e) {
            return false;
        }
        try (Connection connection = dataSource.getConnection()) {
            try (PreparedStatement guc = connection.prepareStatement(
                    "SELECT set_config('app.current_tenant_id', ?, true), "
                            + "set_config('app.tenant_id', ?, true)")) {
                guc.setString(1, tenantId.toString());
                guc.setString(2, tenantId.toString());
                guc.execute();
            }
            try (PreparedStatement insert = connection.prepareStatement("""
                    INSERT INTO public.module_outbox_events
                        (tenant_id, event_id, event_type, source_module, aggregate_type, aggregate_id,
                         payload, status, attempts, available_at, created_at)
                    VALUES (?, ?, ?, ?, ?, ?, CAST(? AS jsonb), 'PENDING', 0, NOW(), NOW())
                    ON CONFLICT (tenant_id, event_id) DO NOTHING
                    """)) {
                insert.setObject(1, tenantId);
                insert.setObject(2, eventId);
                insert.setString(3, eventType);
                insert.setString(4, sourceModule(eventType));
                if (entity == null) {
                    insert.setNull(5, Types.VARCHAR);
                } else {
                    insert.setString(5, entity);
                }
                if (aggregateId == null) {
                    insert.setNull(6, Types.VARCHAR);
                } else {
                    insert.setString(6, aggregateId);
                }
                insert.setString(7, jsonPayload);
                return insert.executeUpdate() > 0;
            }
        } catch (Exception e) {
            throw new IllegalStateException("Test outbox insert failed for " + eventType, e);
        }
    }

    private static UUID eventIdFor(String eventType, String idempotencyKey) {
        if (idempotencyKey == null || idempotencyKey.isBlank()) {
            return UUID.randomUUID();
        }
        String trimmed = idempotencyKey.trim();
        try {
            return UUID.fromString(trimmed);
        } catch (IllegalArgumentException e) {
            return UUID.nameUUIDFromBytes((eventType + ":" + trimmed).getBytes(StandardCharsets.UTF_8));
        }
    }

    private static String sourceModule(String eventType) {
        for (String key : MODULE_KEYS) {
            if (eventType.startsWith(key + ".")) {
                return key;
            }
        }
        return "core";
    }
}
