package com.vn9melody.openerp.plugins.inventory.api;

import com.vn9melody.openerp.plugin.sdk.port.PageResult;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

/**
 * In-process purchasing integration contract published by {@code inventory}
 * (Sprint 15 / TASK-831; SOL-S15-001 §2). DTO records only; zero JPA entities.
 */
public interface InventoryPurchasingApi {

    PageResult<BelowMinSkuItem> listBelowMinSkus(UUID warehouseId, int page, int size);

    IncomingSyncResult syncPurchaseIncoming(PurchaseIncomingCommand command);

    void cancelPurchaseIncoming(UUID poId, String reason);

    SupplierReturnVoucherResult createSupplierReturn(SupplierReturnCommand command);

    LandedCostApplyResult applyLandedCost(LandedCostApplyCommand command);

    record BelowMinSkuItem(UUID skuId, String skuCode, String skuName, String baseUomCode,
                           UUID warehouseId, String warehouseCode, BigDecimal availableQty,
                           BigDecimal incomingQty, BigDecimal minQty, BigDecimal maxQty,
                           BigDecimal suggestedQty) {}

    record PurchaseIncomingCommand(UUID poId, String poCode, UUID warehouseId,
                                   LocalDate expectedDate, String idempotencyKey,
                                   List<IncomingLine> lines) {}

    record IncomingLine(UUID skuId, BigDecimal qty, String uomCode) {}

    record IncomingSyncResult(UUID incomingSyncId, String status) {}

    record SupplierReturnCommand(UUID returnId, String returnCode, UUID poId,
                                 UUID grVoucherId, UUID warehouseId, String idempotencyKey,
                                 List<SupplierReturnLine> lines) {}

    record SupplierReturnLine(UUID skuId, BigDecimal qty, String uomCode, String conditionCode) {}

    record SupplierReturnVoucherResult(UUID voucherId, String voucherNo, String status) {}

    record LandedCostApplyCommand(UUID lcvId, String lcvCode, List<LandedCostLine> lines) {}

    record LandedCostLine(UUID grVoucherId, UUID skuId, BigDecimal allocatedAmount) {}

    record LandedCostApplyResult(boolean applied, int linesUpdated,
                                 BigDecimal totalStockPortion, BigDecimal totalCogsPortion) {}
}
