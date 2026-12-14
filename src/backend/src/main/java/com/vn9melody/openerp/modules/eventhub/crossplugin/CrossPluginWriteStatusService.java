package com.vn9melody.openerp.modules.eventhub.crossplugin;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.vn9melody.openerp.core.api.ApiException;
import com.vn9melody.openerp.core.api.ErrorCode;
import com.vn9melody.openerp.modules.eventhub.outbox.EventOutbox;
import com.vn9melody.openerp.modules.eventhub.outbox.OutboxEventType;
import io.micrometer.core.instrument.MeterRegistry;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import jakarta.persistence.EntityManager;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import org.eclipse.microprofile.config.inject.ConfigProperty;
import org.jboss.logging.Logger;

/**
 * Read-only settlement view for the producer (DES-API 1.2 §3.2 / TASK-622).
 *
 * <p>Only the producer identified by the signed service JWT can see its own
 * request events: the tenant is part of every query and the payload
 * {@code producer} must match the JWT plugin key. A key owned by another
 * tenant or plugin is indistinguishable from a missing one ({@code NOT_FOUND}),
 * so the endpoint never leaks existence across tenants.</p>
 *
 * <p>The response intentionally contains no {@code record}/answers and no
 * target business data; logging/metrics use only event ids and codes.</p>
 */
@ApplicationScoped
public class CrossPluginWriteStatusService {

    private static final Logger LOG = Logger.getLogger(CrossPluginWriteStatusService.class);
    private static final int MAX_IDEMPOTENCY_KEY_LENGTH = 160;
    private static final String FIELD_IDEMPOTENCY_KEYS = "idempotency_keys";

    @Inject
    EntityManager entityManager;

    @Inject
    ObjectMapper objectMapper;

    @Inject
    CrossPluginWriteService writeService;

    @Inject
    MeterRegistry meterRegistry;

    @ConfigProperty(name = "openerp.cross-plugin-write.status.max-keys", defaultValue = "200")
    int maxKeys;

    /**
     * Resolves the requested keys in request order. Duplicate keys within one
     * request are answered once.
     */
    public List<CrossPluginWriteStatusItem> status(UUID tenantId, String producerPlugin,
            List<String> idempotencyKeys) {
        if (tenantId == null) {
            throw new ApiException(400, ErrorCode.TENANT_CONTEXT_REQUIRED,
                    "An authenticated tenant is required for cross-plugin write status");
        }
        if (producerPlugin == null || producerPlugin.isBlank()) {
            throw new ApiException(401, CrossPluginWriteCode.CROSS_PLUGIN_WRITE_SOURCE_REQUIRED,
                    "Service token plugin key is missing");
        }
        writeService.requireEnabled();
        List<String> keys = validate(idempotencyKeys);
        applyTenantGuc(tenantId);

        return keys.stream()
                .map(key -> item(tenantId, producerPlugin, key))
                .toList();
    }

    private List<String> validate(List<String> idempotencyKeys) {
        if (idempotencyKeys == null || idempotencyKeys.isEmpty()) {
            throw new ApiException(400, CrossPluginWriteCode.CROSS_PLUGIN_WRITE_STATUS_INVALID,
                    "idempotency_keys is required", Map.of("field", FIELD_IDEMPOTENCY_KEYS));
        }
        if (idempotencyKeys.size() > maxKeys) {
            throw new ApiException(400, CrossPluginWriteCode.CROSS_PLUGIN_WRITE_STATUS_TOO_MANY,
                    "Too many idempotency keys in one request",
                    Map.of("max_keys", maxKeys, "received", idempotencyKeys.size()));
        }
        LinkedHashSet<String> unique = new LinkedHashSet<>();
        for (String key : idempotencyKeys) {
            if (key == null || key.isBlank()) {
                throw new ApiException(400, CrossPluginWriteCode.CROSS_PLUGIN_WRITE_STATUS_INVALID,
                        "idempotency_keys must not contain blank keys",
                        Map.of("field", FIELD_IDEMPOTENCY_KEYS));
            }
            if (key.length() > MAX_IDEMPOTENCY_KEY_LENGTH) {
                throw new ApiException(400, CrossPluginWriteCode.CROSS_PLUGIN_WRITE_STATUS_INVALID,
                        "idempotency key is too long", Map.of("field", FIELD_IDEMPOTENCY_KEYS));
            }
            unique.add(key);
        }
        return List.copyOf(unique);
    }

    private CrossPluginWriteStatusItem item(UUID tenantId, String producerPlugin, String key) {
        EventOutbox requestRow = EventOutbox.find("idempotencyKey = ?1 and tenantId = ?2", key, tenantId)
                .firstResult();
        if (requestRow == null || !OutboxEventType.FORM_ENTITY_WRITE_REQUESTED.wireName()
                .equals(requestRow.eventType)) {
            return found(producerPlugin, CrossPluginWriteStatusItem.notFound(key));
        }
        Optional<CrossPluginWriteEvent.Request> parsed = CrossPluginWriteEvent
                .parseRequest(objectMapper, requestRow.payload)
                .filter(request -> tenantId.equals(request.tenantId()))
                .filter(request -> producerPlugin.equals(request.producer()));
        if (parsed.isEmpty()) {
            return found(producerPlugin, CrossPluginWriteStatusItem.notFound(key));
        }
        CrossPluginWriteEvent.Request request = parsed.get();
        EventOutbox settlement = settlement(tenantId, request.eventId());
        CrossPluginWriteStatusItem item;
        if (settlement == null) {
            // A request the relay could not publish is terminal for the
            // producer before the ack-timeout sweep runs (DES-ARCH §16.6).
            item = EventOutbox.STATUS_DLQ.equals(requestRow.status)
                    ? CrossPluginWriteStatusItem.failed(key, request.eventId(), request,
                            CrossPluginWriteCode.CROSS_PLUGIN_WRITE_OUTBOX_DLQ,
                            requestRow.createdAt.toInstant(), null)
                    : CrossPluginWriteStatusItem.pending(key, request.eventId(), request,
                            requestRow.createdAt.toInstant());
        } else if (OutboxEventType.FORM_ENTITY_WRITE_APPLIED.wireName().equals(settlement.eventType)) {
            CrossPluginWriteEvent.Applied applied = CrossPluginWriteEvent
                    .parseApplied(objectMapper, settlement.payload).orElse(null);
            item = CrossPluginWriteStatusItem.applied(key, request.eventId(), request, applied,
                    requestRow.createdAt.toInstant(), settlement.createdAt.toInstant());
        } else {
            CrossPluginWriteEvent.Failed failed = CrossPluginWriteEvent
                    .parseFailed(objectMapper, settlement.payload).orElse(null);
            item = CrossPluginWriteStatusItem.failed(key, request.eventId(), request, failed,
                    requestRow.createdAt.toInstant(), settlement.createdAt.toInstant());
        }
        return found(producerPlugin, item);
    }

    private EventOutbox settlement(UUID tenantId, UUID requestEventId) {
        return EventOutbox.find("tenantId = ?1 and aggregateId = ?2 and (eventType = ?3 or eventType = ?4)",
                        tenantId, requestEventId.toString(),
                        OutboxEventType.FORM_ENTITY_WRITE_APPLIED.wireName(),
                        OutboxEventType.FORM_ENTITY_WRITE_FAILED.wireName())
                .firstResult();
    }

    private CrossPluginWriteStatusItem found(String producerPlugin, CrossPluginWriteStatusItem item) {
        try {
            String producer = producerPlugin == null || producerPlugin.isBlank()
                    ? "unknown" : producerPlugin;
            meterRegistry.counter("openerp.cross_plugin_write.status_refresh",
                    "producer", producer,
                    "status", item.status().name().toLowerCase()).increment();
        } catch (RuntimeException e) {
            LOG.debugf("Cross-plugin write status metric skipped: %s", e.getMessage());
        }
        return item;
    }

    private void applyTenantGuc(UUID tenantId) {
        entityManager.createNativeQuery(
                        "SELECT set_config('app.current_tenant_id', ?1, true), "
                                + "set_config('app.tenant_id', ?1, true)")
                .setParameter(1, tenantId.toString())
                .getSingleResult();
    }
}
