package com.vn9melody.openerp.plugins.inventory.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.vn9melody.openerp.plugin.sdk.api.ApiException;
import com.vn9melody.openerp.plugin.sdk.event.ModuleEventPublisher;
import com.vn9melody.openerp.plugins.inventory.api.InventoryErrorCode;
import com.vn9melody.openerp.plugins.inventory.api.InventoryResponseKey;
import com.vn9melody.openerp.plugins.inventory.api.InventorySupport;
import com.vn9melody.openerp.plugins.inventory.entity.InventoryOutbox;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import java.util.Map;
import java.util.UUID;

/**
 * Domain event publisher for inventory (Sprint 13 ADR-S13-003 originally wrote
 * its own {@code inventory_outbox} table). Sprint 22 / ADR-S22-002 §2.5.1 X8,
 * X14 routes events through Core's {@link ModuleEventPublisher} so rows land in
 * Core's {@code module_outbox_events} inside the caller's transaction and are
 * drained by the in-process outbox dispatcher. The legacy entity/table remain
 * untouched (V12 migration freeze). Payload contains codes and typed values
 * only — no localised text.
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
    ModuleEventPublisher moduleEvents;

    /** Idempotent: duplicate idempotency_key maps to the same Core event_id (no double event). */
    public void publish(UUID tenantId, String eventType, String aggregateType, UUID aggregateId,
                        String idempotencyKey, Map<String, Object> payload) {
        if (moduleEvents == null) {
            return;
        }
        moduleEvents.publish(tenantId, eventType, aggregateType,
                aggregateId == null ? null : aggregateId.toString(),
                payload == null ? Map.of() : payload, idempotencyKey);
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
