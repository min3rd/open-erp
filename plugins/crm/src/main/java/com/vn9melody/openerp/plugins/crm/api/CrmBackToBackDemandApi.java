package com.vn9melody.openerp.plugins.crm.api;

import com.vn9melody.openerp.plugin.sdk.port.PageResult;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;

/**
 * In-process back-to-back sales demand contract published by {@code crm}
 * for {@code purchasing} (Sprint 15 / TASK-831; SOL-S15-001 §2).
 */
public interface CrmBackToBackDemandApi {

    PageResult<PendingPurchaseDemand> listPendingPurchaseDemands(int page, int size);

    record PendingPurchaseDemand(UUID salesOrderId, String salesOrderNo, UUID salesOrderLineId,
                                 UUID skuId, String skuCode, String skuName, String uomCode,
                                 BigDecimal qty, LocalDate neededDate, UUID branchId,
                                 String customerName) {}
}
