package com.vn9melody.openerp.plugins.inventory.service;

import com.vn9melody.openerp.plugin.sdk.port.PageResult;
import com.vn9melody.openerp.plugins.inventory.api.InventoryAvailabilityApi;
import com.vn9melody.openerp.plugins.inventory.api.InventoryErrorCode;
import com.vn9melody.openerp.plugins.inventory.api.InventoryResponseKey;
import com.vn9melody.openerp.plugins.inventory.api.InventorySupport;
import com.vn9melody.openerp.plugins.inventory.entity.Sku;
import com.vn9melody.openerp.plugins.inventory.entity.SkuUom;
import com.vn9melody.openerp.plugins.inventory.entity.Warehouse;
import com.vn9melody.openerp.plugins.spi.TenantContextBridge;
import io.quarkus.hibernate.orm.PersistenceUnit;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import jakarta.persistence.EntityManager;
import jakarta.transaction.Transactional;
import jakarta.transaction.Transactional.TxType;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * In-process {@link InventoryAvailabilityApi} implementation (Sprint 14 /
 * ADR-S14-002 §2.1). Reads the caller's current JTA transaction and tenant GUC
 * through typed {@code pu-inventory} repositories; never caches balances.
 */
@ApplicationScoped
public class InventoryAvailabilityApiImpl implements InventoryAvailabilityApi {

    private static final Set<Integer> ALLOWED_SIZES = Set.of(20, 50, 100, 200);
    private static final int MAX_SKU_IDS = 100;

    @Inject InventoryInProcessSupport support;

    @Inject
    @PersistenceUnit("pu-inventory")
    EntityManager em;

    @Override
    @Transactional(TxType.MANDATORY)
    public PageResult<AvailabilityItem> checkAvailability(AvailabilityQuery query) {
        support.requireActive();
        UUID tenantId = support.tenantId();
        return TenantContextBridge.withTenant(tenantId, () -> check(tenantId, query));
    }

    private PageResult<AvailabilityItem> check(UUID tenantId, AvailabilityQuery query) {
        if (query == null) {
            throw InventorySupport.validation("sku_ids", InventoryErrorCode.INV_VALIDATION_REQUIRED, Map.of());
        }
        List<UUID> rawSkuIds = query.skuIds();
        if (rawSkuIds == null || rawSkuIds.isEmpty()) {
            throw InventorySupport.validation("sku_ids", InventoryErrorCode.INV_VALIDATION_REQUIRED, Map.of());
        }
        if (rawSkuIds.size() > MAX_SKU_IDS) {
            throw InventorySupport.validation("sku_ids", InventoryErrorCode.INV_VALIDATION_REQUIRED,
                Map.of(InventoryResponseKey.MAX.getKey(), MAX_SKU_IDS));
        }
        LinkedHashSet<UUID> distinctSkuIds = new LinkedHashSet<>();
        for (UUID skuId : rawSkuIds) {
            if (skuId == null) {
                throw InventorySupport.validation("sku_ids", InventoryErrorCode.INV_VALIDATION_REQUIRED, Map.of());
            }
            distinctSkuIds.add(skuId);
        }
        int page = query.page();
        if (page < 0) {
            throw InventorySupport.validation("page", InventoryErrorCode.INV_VALIDATION_REQUIRED, Map.of());
        }
        int size = query.size();
        if (!ALLOWED_SIZES.contains(size)) {
            throw InventorySupport.validation("size", InventoryErrorCode.INV_VALIDATION_REQUIRED,
                Map.of(InventoryResponseKey.SIZE.getKey(), size));
        }

        List<Warehouse> scopedWarehouses;
        if (query.warehouseId() != null) {
            scopedWarehouses = List.of(support.requireWarehouse(tenantId, query.warehouseId()));
        } else {
            scopedWarehouses = support.scopeWarehouses(tenantId);
        }
        if (scopedWarehouses.isEmpty()) {
            return PageResult.empty(page, size);
        }

        List<UUID> skuIds = List.copyOf(distinctSkuIds);
        Map<UUID, Sku> skuById = new HashMap<>();
        for (Sku sku : em.createQuery(
                "select s from Sku s where s.tenantId = :t and s.id in :ids", Sku.class)
            .setParameter("t", tenantId)
            .setParameter("ids", skuIds)
            .getResultList()) {
            skuById.put(sku.id, sku);
        }
        Map<UUID, List<SkuUom>> uomsBySku = new HashMap<>();
        for (SkuUom uom : em.createQuery(
                "select u from SkuUom u where u.tenantId = :t and u.skuId in :ids", SkuUom.class)
            .setParameter("t", tenantId)
            .setParameter("ids", skuIds)
            .getResultList()) {
            uomsBySku.computeIfAbsent(uom.skuId, k -> new ArrayList<>()).add(uom);
        }

        String requestedUom = query.uomCode() == null || query.uomCode().isBlank()
            ? null : query.uomCode().trim();
        Map<UUID, UomResolution> uomBySku = new HashMap<>();
        for (UUID skuId : skuIds) {
            Sku sku = skuById.get(skuId);
            if (sku == null) {
                uomBySku.put(skuId, new UomResolution(requestedUom, BigDecimal.ONE));
                continue;
            }
            List<SkuUom> rows = uomsBySku.getOrDefault(skuId, List.of());
            SkuUom baseRow = rows.stream()
                .filter(u -> u.isBase || (u.uomId != null && u.uomId.equals(sku.baseUomId)))
                .findFirst().orElse(null);
            if (requestedUom == null) {
                uomBySku.put(skuId, new UomResolution(
                    baseRow == null ? null : baseRow.uomCode, BigDecimal.ONE));
            } else {
                SkuUom match = rows.stream()
                    .filter(u -> u.uomCode != null && u.uomCode.equalsIgnoreCase(requestedUom))
                    .findFirst().orElse(null);
                if (match == null || match.conversionFactor == null) {
                    throw InventorySupport.validation("uom_code",
                        InventoryErrorCode.INV_UOM_CONVERSION_MISSING,
                        Map.of(InventoryResponseKey.SKU_ID.getKey(), skuId.toString()));
                }
                uomBySku.put(skuId, new UomResolution(match.uomCode, match.conversionFactor));
            }
        }

        List<UUID> warehouseIds = scopedWarehouses.stream().map(w -> w.id).toList();
        Map<String, BalanceAgg> balances = new HashMap<>();
        List<Object[]> balanceRows = em.createQuery(
                "select b.warehouseId, b.skuId, sum(b.onHandQty), sum(b.reservedQty), sum(b.availableQty) "
                    + "from StockBalance b where b.tenantId = :t and b.warehouseId in :whs "
                    + "and b.skuId in :skus group by b.warehouseId, b.skuId",
                Object[].class)
            .setParameter("t", tenantId)
            .setParameter("whs", warehouseIds)
            .setParameter("skus", skuIds)
            .getResultList();
        for (Object[] row : balanceRows) {
            UUID warehouseId = (UUID) row[0];
            UUID skuId = (UUID) row[1];
            balances.put(balanceKey(warehouseId, skuId), new BalanceAgg(
                decimal(row[2]), decimal(row[3]), decimal(row[4])));
        }

        List<Pair> pairs = new ArrayList<>();
        for (Warehouse warehouse : scopedWarehouses) {
            for (UUID skuId : skuIds) {
                pairs.add(new Pair(warehouse, skuId));
            }
        }
        pairs.sort(Comparator
            .comparing((Pair p) -> p.warehouse.code == null ? "" : p.warehouse.code)
            .thenComparing(p -> {
                Sku sku = skuById.get(p.skuId);
                return sku == null || sku.skuCode == null ? "" : sku.skuCode;
            })
            .thenComparing(p -> p.warehouse.id.toString())
            .thenComparing(p -> p.skuId.toString()));

        long total = pairs.size();
        int from = Math.min(page * size, pairs.size());
        int to = Math.min(from + size, pairs.size());
        List<AvailabilityItem> items = new ArrayList<>();
        for (Pair pair : pairs.subList(from, to)) {
            Sku sku = skuById.get(pair.skuId);
            BalanceAgg balance = balances.getOrDefault(balanceKey(pair.warehouse.id, pair.skuId),
                BalanceAgg.ZERO);
            UomResolution uom = uomBySku.getOrDefault(pair.skuId,
                new UomResolution(requestedUom, BigDecimal.ONE));
            BigDecimal onHand = support.fromBase(balance.onHand, uom.factor);
            BigDecimal reserved = support.fromBase(balance.reserved, uom.factor);
            BigDecimal available = support.fromBase(balance.available, uom.factor);
            items.add(new AvailabilityItem(
                pair.skuId,
                sku == null ? null : sku.skuCode,
                pair.warehouse.id,
                pair.warehouse.code,
                pair.warehouse.name,
                onHand,
                reserved,
                available,
                uom.outputCode,
                sku == null ? null : sku.name));
        }
        return PageResult.of(items, page, size, total);
    }

    private static String balanceKey(UUID warehouseId, UUID skuId) {
        return warehouseId + "|" + skuId;
    }

    private static BigDecimal decimal(Object value) {
        return value instanceof BigDecimal bd ? bd : BigDecimal.ZERO;
    }

    private record UomResolution(String outputCode, BigDecimal factor) {}

    private record BalanceAgg(BigDecimal onHand, BigDecimal reserved, BigDecimal available) {
        static final BalanceAgg ZERO = new BalanceAgg(BigDecimal.ZERO, BigDecimal.ZERO, BigDecimal.ZERO);
    }

    private record Pair(Warehouse warehouse, UUID skuId) {}
}
