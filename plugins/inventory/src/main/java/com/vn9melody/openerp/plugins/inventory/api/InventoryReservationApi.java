package com.vn9melody.openerp.plugins.inventory.api;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

/**
 * In-process stock reservation contract for module consumers (Sprint 14 /
 * ADR-S14-002 §2.2).
 *
 * <p><strong>Transaction:</strong> every call must run inside the caller's
 * existing JTA transaction (MANDATORY). The implementation never opens a new
 * transaction, so an insufficient-stock error rolls back the whole caller
 * transaction (e.g. a CRM sales-order confirmation).</p>
 *
 * <p><strong>Idempotency:</strong> callers pass a stable {@code idempotencyKey};
 * repeating the same key with the same payload returns the previous result,
 * while the same key with a different payload fails with {@code 409
 * INV_IDEMPOTENCY_CONFLICT}.</p>
 */
public interface InventoryReservationApi {

    ReservationResult reserve(ReserveRequest request);

    ReleaseResult release(ReleaseRequest request);

    /**
     * @param referenceType   source document type (CRM uses {@code SALES_ORDER})
     * @param referenceId     source document id
     * @param referenceCode   source document code (optional)
     * @param idempotencyKey  stable key (required), e.g. {@code so-reserve:<orderId>:<attemptKey>}
     * @param holdExpiresAt   optional hold expiry
     * @param lines           one or more lines (SKU x warehouse); one reservation row per line
     */
    record ReserveRequest(String referenceType, UUID referenceId, String referenceCode,
                          String idempotencyKey, Instant holdExpiresAt, List<ReserveLine> lines) {}

    record ReserveLine(UUID skuId, UUID warehouseId, BigDecimal qty, String uomCode, UUID lotId) {}

    record ReservedLine(UUID reservationId, UUID skuId, UUID warehouseId, BigDecimal qty,
                        String uomCode, String status) {}

    record ReservationResult(String status, List<ReservedLine> lines) {}

    /**
     * Releases remaining held quantity. Provide {@code reservationId} for one
     * reservation, or {@code referenceType} + {@code referenceId} to release all
     * active reservations of a source document.
     */
    record ReleaseRequest(UUID reservationId, String referenceType, UUID referenceId,
                          String idempotencyKey) {}

    record ReleaseResult(String status, List<UUID> releasedReservationIds, BigDecimal releasedQty) {}
}
