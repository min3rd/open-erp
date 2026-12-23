package com.vn9melody.openerp.plugins.inventory.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.vn9melody.openerp.plugin.sdk.api.ApiException;
import com.vn9melody.openerp.plugin.sdk.event.ModuleEventPublisher;
import com.vn9melody.openerp.plugins.inventory.api.InventoryErrorCode;
import com.vn9melody.openerp.plugins.inventory.api.InventoryResponseKey;
import com.vn9melody.openerp.plugins.inventory.api.InventorySupport;
import com.vn9melody.openerp.plugins.inventory.api.InventoryVoucherStatus;
import com.vn9melody.openerp.plugins.inventory.entity.InventoryOutbox;
import com.vn9melody.openerp.plugins.inventory.entity.InventoryVoucher;
import com.vn9melody.openerp.plugins.inventory.entity.InventoryVoucherLine;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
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

    /**
     * Sprint 14 / ADR-S14-002 §2.4 — additive payload for
     * {@code inventory.voucher.posted}. Keeps the legacy keys
     * {@code tenant_id}/{@code warehouse_id}/{@code sku_id} and adds voucher,
     * reference, posted_at and line-level fields. {@code source_line_no} stays
     * null because inventory does not persist the source document line number
     * (CRM allocates FIFO per SKU).
     */
    public static Map<String, Object> voucherPostedPayload(UUID tenantId,
                                                           InventoryPostingService.PostInput in,
                                                           InventoryVoucher voucher,
                                                           List<InventoryVoucherLine> lines) {
        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put(InventoryResponseKey.TENANT_ID.getKey(), tenantId.toString());
        payload.put(InventoryResponseKey.WAREHOUSE_ID.getKey(), String.valueOf(in.warehouseId()));
        payload.put(InventoryResponseKey.SKU_ID.getKey(), String.valueOf(in.skuId()));
        payload.put(InventoryResponseKey.VOUCHER_ID.getKey(), String.valueOf(in.voucherId()));
        payload.put(InventoryResponseKey.VOUCHER_NO.getKey(), voucher == null ? null : voucher.voucherNo);
        payload.put(InventoryResponseKey.VOUCHER_TYPE.getKey(),
            voucher != null && voucher.voucherType != null ? voucher.voucherType.name()
                : (in.voucherType() == null ? null : in.voucherType().name()));
        payload.put(InventoryResponseKey.VOUCHER_STATUS.getKey(), InventoryVoucherStatus.POSTED.name());
        payload.put(InventoryResponseKey.REFERENCE_TYPE.getKey(),
            voucher != null ? voucher.referenceType : in.referenceType());
        UUID referenceId = voucher != null ? voucher.referenceId : in.referenceId();
        payload.put(InventoryResponseKey.REFERENCE_ID.getKey(),
            referenceId == null ? null : referenceId.toString());
        payload.put(InventoryResponseKey.REFERENCE_CODE.getKey(),
            voucher != null ? voucher.referenceCode : in.referenceCode());
        Instant postedAt = in.postingAt() == null ? Instant.now() : in.postingAt();
        payload.put(InventoryResponseKey.POSTED_AT.getKey(), postedAt.toString());
        payload.put(InventoryResponseKey.LINES.getKey(), voucherLinePayloads(in, lines));
        return payload;
    }

    /**
     * Sprint 14 / ADR-S14-002 §2.4 — additive payload for
     * {@code inventory.voucher.reversed}. Keeps the legacy keys and describes the
     * reversal voucher plus the original voucher reference
     * ({@code reversal_of_id}).
     */
    public static Map<String, Object> voucherReversedPayload(UUID tenantId,
                                                             InventoryVoucher reversal,
                                                             InventoryVoucher original,
                                                             List<InventoryVoucherLine> originalLines,
                                                             Instant reversedAt) {
        UUID warehouseId = original != null
            ? (original.toWarehouseId != null ? original.toWarehouseId : original.fromWarehouseId)
            : (reversal.fromWarehouseId != null ? reversal.fromWarehouseId : reversal.toWarehouseId);
        UUID skuId = originalLines == null || originalLines.isEmpty()
            ? null : originalLines.get(0).skuId;
        UUID reversalOfId = original != null && original.id != null
            ? original.id : reversal.reversalOfId;
        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put(InventoryResponseKey.TENANT_ID.getKey(), tenantId.toString());
        payload.put(InventoryResponseKey.WAREHOUSE_ID.getKey(), String.valueOf(warehouseId));
        payload.put(InventoryResponseKey.SKU_ID.getKey(), String.valueOf(skuId));
        payload.put(InventoryResponseKey.VOUCHER_ID.getKey(), String.valueOf(reversal.id));
        payload.put(InventoryResponseKey.VOUCHER_NO.getKey(), reversal.voucherNo);
        payload.put(InventoryResponseKey.VOUCHER_TYPE.getKey(),
            reversal.voucherType == null ? null : reversal.voucherType.name());
        payload.put(InventoryResponseKey.REFERENCE_TYPE.getKey(),
            original == null ? null : original.referenceType);
        payload.put(InventoryResponseKey.REFERENCE_ID.getKey(),
            original == null || original.referenceId == null ? null : original.referenceId.toString());
        payload.put(InventoryResponseKey.REVERSAL_OF_ID.getKey(),
            reversalOfId == null ? null : reversalOfId.toString());
        Instant when = reversedAt == null ? Instant.now() : reversedAt;
        payload.put(InventoryResponseKey.REVERSED_AT.getKey(), when.toString());
        return payload;
    }

    private static List<Map<String, Object>> voucherLinePayloads(
            InventoryPostingService.PostInput in, List<InventoryVoucherLine> lines) {
        List<Map<String, Object>> out = new ArrayList<>();
        if (lines != null && !lines.isEmpty()) {
            for (InventoryVoucherLine line : lines) {
                Map<String, Object> item = new LinkedHashMap<>();
                item.put(InventoryResponseKey.SKU_ID.getKey(),
                    line.skuId == null ? null : line.skuId.toString());
                item.put(InventoryResponseKey.UOM_ID.getKey(),
                    line.uomId == null ? null : line.uomId.toString());
                BigDecimal baseQty = line.baseQty != null ? line.baseQty : line.qty;
                item.put(InventoryResponseKey.BASE_QTY_NAME.getKey(),
                    baseQty == null ? null : baseQty.toPlainString());
                item.put(InventoryResponseKey.LOT_ID.getKey(),
                    line.lotId == null ? null : line.lotId.toString());
                item.put(InventoryResponseKey.SERIAL_IDS.getKey(),
                    InventorySupport.uuidList(line.serialIds).stream().map(UUID::toString).toList());
                item.put(InventoryResponseKey.SOURCE_LINE_NO.getKey(), null);
                out.add(item);
            }
            return out;
        }
        Map<String, Object> item = new LinkedHashMap<>();
        item.put(InventoryResponseKey.SKU_ID.getKey(),
            in == null || in.skuId() == null ? null : in.skuId().toString());
        item.put(InventoryResponseKey.UOM_ID.getKey(), null);
        item.put(InventoryResponseKey.BASE_QTY_NAME.getKey(),
            in == null || in.qtyDelta() == null ? null : in.qtyDelta().abs().toPlainString());
        item.put(InventoryResponseKey.LOT_ID.getKey(),
            in == null || in.lotId() == null ? null : in.lotId().toString());
        item.put(InventoryResponseKey.SERIAL_IDS.getKey(), List.of());
        item.put(InventoryResponseKey.SOURCE_LINE_NO.getKey(), null);
        out.add(item);
        return out;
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
