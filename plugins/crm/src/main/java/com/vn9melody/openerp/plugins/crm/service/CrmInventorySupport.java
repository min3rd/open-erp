package com.vn9melody.openerp.plugins.crm.service;

import com.vn9melody.openerp.plugin.sdk.api.ApiException;
import com.vn9melody.openerp.plugin.sdk.port.PageResult;
import com.vn9melody.openerp.plugins.crm.api.CrmErrorCode;
import com.vn9melody.openerp.plugins.crm.api.CrmSupport;
import com.vn9melody.openerp.plugins.inventory.api.InventoryAvailabilityApi;
import com.vn9melody.openerp.plugins.inventory.api.InventoryAvailabilityApi.AvailabilityItem;
import com.vn9melody.openerp.plugins.inventory.api.InventoryAvailabilityApi.AvailabilityQuery;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.enterprise.inject.Instance;
import jakarta.inject.Inject;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Adapter over the published in-process {@link InventoryAvailabilityApi}
 * (TASK-806 contract). Read-only availability for quotation display; never
 * caches stock as a source of truth. Pages through with an explicit allowed
 * page size (no hard-coded {@code size = 100}).
 */
@ApplicationScoped
public class CrmInventorySupport {

    private static final int PAGE_SIZE = 200;
    private static final int MAX_SKU_IDS = 100;
    private static final int MAX_PAGES = 1000;

    @Inject Instance<InventoryAvailabilityApi> availabilityApi;

    public Map<UUID, BigDecimal> availableBySku(UUID tenantId, List<UUID> skuIds) {
        if (skuIds == null || skuIds.isEmpty()) {
            return Map.of();
        }
        if (availabilityApi == null || availabilityApi.isUnsatisfied()) {
            throw new ApiException(503, CrmErrorCode.CRM_INVENTORY_UNAVAILABLE,
                "Inventory availability is unavailable",
                Map.of("module", "inventory"));
        }
        LinkedHashSet<UUID> distinct = new LinkedHashSet<>();
        for (UUID skuId : skuIds) {
            if (skuId != null) {
                distinct.add(skuId);
            }
        }
        if (distinct.isEmpty()) {
            return Map.of();
        }
        List<UUID> all = List.copyOf(distinct);
        Map<UUID, BigDecimal> totals = new LinkedHashMap<>();
        for (int from = 0; from < all.size(); from += MAX_SKU_IDS) {
            List<UUID> chunk = all.subList(from, Math.min(from + MAX_SKU_IDS, all.size()));
            accumulate(tenantId, chunk, totals);
        }
        return totals;
    }

    private void accumulate(UUID tenantId, List<UUID> chunk, Map<UUID, BigDecimal> totals) {
        int page = 0;
        while (page < MAX_PAGES) {
            PageResult<AvailabilityItem> result = availabilityApi.get()
                .checkAvailability(new AvailabilityQuery(chunk, null, null, page, PAGE_SIZE));
            for (AvailabilityItem item : result.items()) {
                if (item.skuId() == null) {
                    continue;
                }
                BigDecimal qty = item.availableQty() == null ? BigDecimal.ZERO : item.availableQty();
                totals.merge(item.skuId(), qty, BigDecimal::add);
            }
            if (!result.hasNext()) {
                return;
            }
            page++;
        }
    }

    public BigDecimal availableForSku(Map<UUID, BigDecimal> availability, UUID skuId) {
        if (skuId == null || availability == null) {
            return null;
        }
        return availability.getOrDefault(skuId, BigDecimal.ZERO);
    }

    public static List<UUID> skuIds(List<UUID> skuIds) {
        List<UUID> out = new ArrayList<>();
        for (UUID skuId : skuIds) {
            if (skuId != null && !out.contains(skuId)) {
                out.add(skuId);
            }
        }
        return out;
    }

    /** SKU code/name resolved through the published inventory availability contract. */
    public record SkuInfo(String skuCode, String skuName) {}

    /** Availability per SKU x warehouse (ordered by warehouse code, SKU code). */
    public record WarehouseAvailability(UUID warehouseId, String warehouseCode,
                                        BigDecimal availableQty) {}

    public Map<UUID, SkuInfo> skuInfoByIds(UUID tenantId, List<UUID> skuIds) {
        Map<UUID, SkuInfo> out = new LinkedHashMap<>();
        if (skuIds == null || skuIds.isEmpty()) {
            return out;
        }
        if (availabilityApi == null || availabilityApi.isUnsatisfied()) {
            throw new ApiException(503, CrmErrorCode.CRM_INVENTORY_UNAVAILABLE,
                "Inventory availability is unavailable", Map.of("module", "inventory"));
        }
        LinkedHashSet<UUID> distinct = new LinkedHashSet<>();
        for (UUID skuId : skuIds) {
            if (skuId != null) {
                distinct.add(skuId);
            }
        }
        if (distinct.isEmpty()) {
            return out;
        }
        List<UUID> all = List.copyOf(distinct);
        for (int from = 0; from < all.size(); from += MAX_SKU_IDS) {
            List<UUID> chunk = all.subList(from, Math.min(from + MAX_SKU_IDS, all.size()));
            int page = 0;
            while (page < MAX_PAGES) {
                PageResult<AvailabilityItem> result = availabilityApi.get()
                    .checkAvailability(new AvailabilityQuery(chunk, null, null, page, PAGE_SIZE));
                for (AvailabilityItem item : result.items()) {
                    if (item.skuId() == null) {
                        continue;
                    }
                    out.putIfAbsent(item.skuId(), new SkuInfo(item.skuCode(), item.skuName()));
                }
                if (!result.hasNext()) {
                    break;
                }
                page++;
            }
        }
        return out;
    }

    public Map<UUID, List<WarehouseAvailability>> availabilityBySku(UUID tenantId,
                                                                    List<UUID> skuIds) {
        Map<UUID, List<WarehouseAvailability>> out = new LinkedHashMap<>();
        if (skuIds == null || skuIds.isEmpty()) {
            return out;
        }
        if (availabilityApi == null || availabilityApi.isUnsatisfied()) {
            throw new ApiException(503, CrmErrorCode.CRM_INVENTORY_UNAVAILABLE,
                "Inventory availability is unavailable", Map.of("module", "inventory"));
        }
        LinkedHashSet<UUID> distinct = new LinkedHashSet<>();
        for (UUID skuId : skuIds) {
            if (skuId != null) {
                distinct.add(skuId);
            }
        }
        if (distinct.isEmpty()) {
            return out;
        }
        List<UUID> all = List.copyOf(distinct);
        for (int from = 0; from < all.size(); from += MAX_SKU_IDS) {
            List<UUID> chunk = all.subList(from, Math.min(from + MAX_SKU_IDS, all.size()));
            int page = 0;
            while (page < MAX_PAGES) {
                PageResult<AvailabilityItem> result = availabilityApi.get()
                    .checkAvailability(new AvailabilityQuery(chunk, null, null, page, PAGE_SIZE));
                for (AvailabilityItem item : result.items()) {
                    if (item.skuId() == null || item.warehouseId() == null) {
                        continue;
                    }
                    out.computeIfAbsent(item.skuId(), k -> new ArrayList<>())
                        .add(new WarehouseAvailability(item.warehouseId(), item.warehouseCode(),
                            item.availableQty() == null ? BigDecimal.ZERO : item.availableQty()));
                }
                if (!result.hasNext()) {
                    break;
                }
                page++;
            }
        }
        return out;
    }
}
