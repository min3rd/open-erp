package com.vn9melody.openerp.plugins.inventory.api;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

/**
 * In-process voucher contract for module consumers (Sprint 14 / ADR-S14-002
 * §2.3). Creates a DRAFT {@code RETURN_IN} voucher for an approved RMA inside
 * the caller's existing JTA transaction; it never posts the voucher.
 */
public interface InventoryVoucherApi {

    /**
     * Creates (or returns the existing) DRAFT {@code RETURN_IN} voucher with
     * {@code reference_type = SALES_RETURN}, {@code reference_code = <rma_no>}
     * and {@code reference_id = <rma_id>}. Idempotency key is
     * {@code rma-return-in:<rmaId>}.
     */
    ReturnInResult createReturnIn(CreateReturnInRequest request);

    record CreateReturnInRequest(String referenceType, UUID referenceId, String referenceCode,
                                 UUID warehouseId, String idempotencyKey, List<ReturnInLine> lines) {}

    record ReturnInLine(UUID skuId, BigDecimal qty, String uomCode, UUID lotId,
                        List<String> serialNos, String condition) {}

    record ReturnInResult(UUID voucherId, String voucherNo, String voucherType, String status) {}
}
