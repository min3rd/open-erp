package com.vn9melody.openerp.plugins.inventory.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;
import com.vn9melody.openerp.plugin.sdk.api.ApiException;
import com.vn9melody.openerp.plugins.inventory.api.InventoryErrorCode;
import com.vn9melody.openerp.plugins.inventory.api.InventoryResponseKey;
import com.vn9melody.openerp.plugins.inventory.api.InventorySupport;
import com.vn9melody.openerp.plugins.inventory.entity.InventoryOutbox;
import com.vn9melody.openerp.plugins.inventory.repository.InventoryOutboxRepository;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import java.time.Instant;
import java.util.Map;
import java.util.UUID;

/**
 * Transactional outbox (ADR-S13-003). The event row is committed in the same
 * transaction as the ledger mutation; a Kafka publisher drains PENDING rows.
 * Payload contains codes and typed values only — no localised text.
 */
@ApplicationScoped
public class InventoryOutboxPublisher {

    public static final String RESERVATION_CREATED = "inventory.reservation.created";
    public static final String RESERVATION_RELEASED = "inventory.reservation.released";
    public static final String VOUCHER_POSTED = "inventory.voucher.posted";
    public static final String VOUCHER_REVERSED = "inventory.voucher.reversed";
    public static final String TRANSFER_IN_TRANSIT = "inventory.transfer.in_transit";
    public static final String PERIOD_CLOSED = "inventory.period.closed";
    public static final String LOW_STOCK = "inventory.low_stock";
    public static final String LOT_NEAR_EXPIRY = "inventory.lot_near_expiry";
    public static final String TRANSIT_STALE = "inventory.transit_stale";

    @Inject
    @io.quarkus.hibernate.orm.PersistenceUnit("pu-inventory")
    InventoryOutboxRepository outboxRepository;

    @Inject
    ObjectMapper objectMapper;

    /** Idempotent: duplicate idempotency_key is a no-op, never a double event. */
    public void publish(UUID tenantId, String eventType, String aggregateType, UUID aggregateId,
                        String idempotencyKey, Map<String, Object> payload) {
        if (outboxRepository.find("tenantId = ?1 and idempotencyKey = ?2", tenantId, idempotencyKey).firstResult() != null) {
            return;
        }
        ObjectNode node = objectMapper.createObjectNode();
        payload.forEach((key, value) -> node.set(key, objectMapper.valueToTree(value)));
        InventoryOutbox out = new InventoryOutbox();
        out.tenantId = tenantId;
        out.eventId = UUID.randomUUID();
        out.eventType = eventType;
        out.aggregateType = aggregateType;
        out.aggregateId = aggregateId;
        out.idempotencyKey = idempotencyKey;
        out.payload = node;
        out.status = "PENDING";
        out.attempts = 0;
        out.availableAt = Instant.now();
        out.createdAt = out.availableAt;
        outboxRepository.persist(out);
    }

    public static Map<String, Object> payload(UUID tenantId, UUID warehouseId, UUID skuId) {
        return Map.of(
            InventoryResponseKey.TENANT_ID.getKey(), tenantId.toString(),
            InventoryResponseKey.WAREHOUSE_ID.getKey(), String.valueOf(warehouseId),
            InventoryResponseKey.SKU_ID.getKey(), String.valueOf(skuId));
    }

    /** Raised when an outbound integration is unavailable — fail-closed, no silent fallback. */
    public ApiException unavailable(String plugin, int retryAfter) {
        return new ApiException(503, InventoryErrorCode.INV_CROSS_PLUGIN_UNAVAILABLE,
            "Cross-plugin integration unavailable", Map.of(
                InventoryResponseKey.PLUGIN.getKey(), plugin,
                InventoryResponseKey.RETRY_AFTER.getKey(), retryAfter));
    }

    public static String eventHash(String operation, UUID aggregateId, String idempotencyKey) {
        return InventorySupport.hash(operation, aggregateId, idempotencyKey);
    }

    public JsonNode payloadOf(InventoryOutbox row) {
        return row.payload;
    }
}
