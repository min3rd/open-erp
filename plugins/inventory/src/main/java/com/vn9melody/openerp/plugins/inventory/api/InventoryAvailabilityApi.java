package com.vn9melody.openerp.plugins.inventory.api;

import com.vn9melody.openerp.plugin.sdk.port.PageResult;
import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

/**
 * In-process availability contract for module consumers (Sprint 14 /
 * ADR-S14-002 §2.1). Reads stock balances inside the caller's current JTA
 * transaction with the caller's tenant GUC; no cache is written.
 *
 * <p>Callers that need every row must page through using
 * {@link PageResult#hasNext()} with an explicit {@code size} in
 * {@code {20, 50, 100, 200}} (never hard-code {@code size = 100}).</p>
 */
public interface InventoryAvailabilityApi {

    /**
     * Returns available quantities per SKU x warehouse. When
     * {@code warehouseId} is null every warehouse in the caller's branch scope
     * is included. Throws {@code 403 MODULE_DISABLED_FOR_TENANT} when the
     * inventory module is disabled for the tenant.
     */
    PageResult<AvailabilityItem> checkAvailability(AvailabilityQuery query);

    /**
     * @param skuIds      requested SKUs (required, non-empty, at most 100 per call)
     * @param warehouseId optional warehouse filter (null = all warehouses in caller scope)
     * @param uomCode     optional output UoM code; base UoM when null
     * @param page        zero-based page index
     * @param size        page size, one of 20 / 50 / 100 / 200
     */
    record AvailabilityQuery(List<UUID> skuIds, UUID warehouseId, String uomCode, int page, int size) {}

    record AvailabilityItem(UUID skuId, String skuCode, UUID warehouseId, String warehouseCode,
                            String warehouseName, BigDecimal onHandQty, BigDecimal reservedQty,
                            BigDecimal availableQty, String uomCode, String skuName) {}
}
