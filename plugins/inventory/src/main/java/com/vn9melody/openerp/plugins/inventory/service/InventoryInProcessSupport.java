package com.vn9melody.openerp.plugins.inventory.service;

import com.vn9melody.openerp.plugin.sdk.api.ApiException;
import com.vn9melody.openerp.plugin.sdk.api.ErrorCode;
import com.vn9melody.openerp.plugin.sdk.api.ResponseKey;
import com.vn9melody.openerp.plugin.sdk.port.ModuleStatusPort;
import com.vn9melody.openerp.plugin.sdk.runtime.TenantContext;
import com.vn9melody.openerp.plugins.inventory.api.InventoryErrorCode;
import com.vn9melody.openerp.plugins.inventory.api.InventoryResponseKey;
import com.vn9melody.openerp.plugins.inventory.api.InventorySupport;
import com.vn9melody.openerp.plugins.inventory.entity.Lot;
import com.vn9melody.openerp.plugins.inventory.entity.Sku;
import com.vn9melody.openerp.plugins.inventory.entity.SkuUom;
import com.vn9melody.openerp.plugins.inventory.entity.Warehouse;
import com.vn9melody.openerp.plugins.inventory.repository.LotRepository;
import com.vn9melody.openerp.plugins.inventory.repository.SkuRepository;
import com.vn9melody.openerp.plugins.inventory.repository.SkuUomRepository;
import com.vn9melody.openerp.plugins.inventory.repository.WarehouseRepository;
import com.vn9melody.openerp.plugins.spi.TenantContextBridge;
import io.quarkus.hibernate.orm.PersistenceUnit;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.enterprise.context.ContextNotActiveException;
import jakarta.enterprise.inject.Instance;
import jakarta.inject.Inject;
import jakarta.persistence.EntityManager;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * Shared context/validation helpers for the Sprint 14 in-process inventory
 * contracts (ADR-S14-002 §2): fail-closed module check, tenant/actor
 * resolution, branch-scope warehouse lookup, UoM conversion and shortage
 * alternatives. All database access goes through the typed
 * {@code pu-inventory} repositories inside the caller's JTA transaction.
 */
@ApplicationScoped
public class InventoryInProcessSupport {

    public static final String MODULE_KEY = "inventory";
    /** Deterministic placeholder actor for system-initiated (dispatcher) calls without a user id. */
    public static final UUID SYSTEM_ACTOR_ID = new UUID(0L, 0L);

    @Inject Instance<ModuleStatusPort> moduleStatus;
    @Inject TenantContext tenantContext;

    @Inject
    @PersistenceUnit("pu-inventory")
    WarehouseRepository warehouses;
    @Inject
    @PersistenceUnit("pu-inventory")
    SkuRepository skus;
    @Inject
    @PersistenceUnit("pu-inventory")
    SkuUomRepository skuUoms;
    @Inject
    @PersistenceUnit("pu-inventory")
    LotRepository lots;
    @Inject
    @PersistenceUnit("pu-inventory")
    EntityManager em;

    public record UomInfo(UUID uomId, String uomCode, BigDecimal factor, boolean base) {}

    /** Fail-closed: when the Core port reports the module disabled, reject with 403. */
    public void requireActive() {
        if (moduleStatus != null && !moduleStatus.isUnsatisfied()
            && !moduleStatus.get().isActive(MODULE_KEY)) {
            throw new ApiException(403, ErrorCode.MODULE_DISABLED_FOR_TENANT,
                "Module is disabled for this tenant.",
                Map.of(ResponseKey.MODULE.getKey(), MODULE_KEY));
        }
    }

    /** Authenticated tenant from the request context, falling back to the JPA tenant bridge. */
    public UUID tenantId() {
        UUID tenant = null;
        try {
            tenant = tenantContext.tenantId();
        } catch (ContextNotActiveException ignored) {
            // background/job caller: resolve through the persistence tenant bridge
        }
        if (tenant == null) {
            tenant = TenantContextBridge.currentTenantId();
        }
        if (tenant == null) {
            throw new ApiException(401, InventoryErrorCode.INV_UNAUTHENTICATED,
                "Authenticated tenant context is required");
        }
        return tenant;
    }

    /** Authenticated actor; system-initiated dispatcher calls use a deterministic placeholder. */
    public UUID actorId() {
        try {
            UUID actor = tenantContext.userId();
            if (actor != null) {
                return actor;
            }
        } catch (ContextNotActiveException ignored) {
            // no request context
        }
        return SYSTEM_ACTOR_ID;
    }

    public Set<UUID> branchIds() {
        try {
            Set<UUID> scope = tenantContext.branchIds();
            return scope == null ? Set.of() : scope;
        } catch (ContextNotActiveException ignored) {
            return Set.of();
        }
    }

    public Warehouse requireWarehouse(UUID tenantId, UUID warehouseId) {
        Warehouse warehouse = warehouseId == null ? null : warehouses.findById(warehouseId);
        if (warehouse == null || !tenantId.equals(warehouse.tenantId)) {
            throw InventorySupport.notFound(InventoryErrorCode.INV_WAREHOUSE_NOT_FOUND,
                Map.of(InventoryResponseKey.WAREHOUSE_ID.getKey(), String.valueOf(warehouseId)));
        }
        Set<UUID> branchScope = branchIds();
        if (!branchScope.isEmpty() && warehouse.branchId != null
            && !branchScope.contains(warehouse.branchId)) {
            throw InventorySupport.forbidden(InventoryErrorCode.INV_WAREHOUSE_FORBIDDEN,
                Map.of(InventoryResponseKey.WAREHOUSE_ID.getKey(), warehouseId.toString(),
                    InventoryResponseKey.SCOPE_NAME.getKey(), "branch_ids"));
        }
        return warehouse;
    }

    /** Tenant warehouses inside the caller's branch scope, ordered by code. */
    public List<Warehouse> scopeWarehouses(UUID tenantId) {
        List<Warehouse> all = warehouses.find("tenantId = ?1 order by code", tenantId).list();
        Set<UUID> branchScope = branchIds();
        if (branchScope.isEmpty()) {
            return all;
        }
        return all.stream()
            .filter(w -> w.branchId == null || branchScope.contains(w.branchId))
            .toList();
    }

    public Sku requireSku(UUID tenantId, UUID skuId) {
        Sku sku = skuId == null ? null : skus.findById(skuId);
        if (sku == null || !tenantId.equals(sku.tenantId)) {
            throw InventorySupport.notFound(InventoryErrorCode.INV_SKU_NOT_FOUND,
                Map.of(InventoryResponseKey.SKU_ID.getKey(), String.valueOf(skuId)));
        }
        return sku;
    }

    public Lot requireLot(UUID tenantId, UUID lotId, UUID skuId) {
        Lot lot = lotId == null ? null : lots.findById(lotId);
        if (lot == null || !tenantId.equals(lot.tenantId)
            || (skuId != null && !skuId.equals(lot.skuId))) {
            throw InventorySupport.notFound(InventoryErrorCode.INV_LOT_NOT_FOUND,
                Map.of(InventoryResponseKey.LOT_ID.getKey(), String.valueOf(lotId)));
        }
        return lot;
    }

    /**
     * Resolves an optional UoM code for a SKU. Blank/null means the SKU base UoM
     * (factor 1). A missing conversion row fails with the inventory validation
     * envelope (top-level {@code INV_VALIDATION_REQUIRED}, field code
     * {@code INV_UOM_CONVERSION_MISSING}).
     */
    public UomInfo resolveUom(UUID tenantId, Sku sku, String uomCode, String field) {
        SkuUom baseRow = skuUoms.find(
                "tenantId = ?1 and skuId = ?2 and (isBase = true or uomId = ?3)",
                tenantId, sku.id, sku.baseUomId)
            .firstResult();
        String baseCode = baseRow == null ? null : baseRow.uomCode;
        if (uomCode == null || uomCode.isBlank()) {
            return new UomInfo(sku.baseUomId, baseCode, BigDecimal.ONE, true);
        }
        String trimmed = uomCode.trim();
        if (baseCode != null && baseCode.equalsIgnoreCase(trimmed)) {
            return new UomInfo(sku.baseUomId, baseCode, BigDecimal.ONE, true);
        }
        SkuUom row = skuUoms.find(
                "tenantId = ?1 and skuId = ?2 and lower(uomCode) = ?3",
                tenantId, sku.id, trimmed.toLowerCase(Locale.ROOT))
            .firstResult();
        if (row == null || row.conversionFactor == null) {
            throw InventorySupport.validation(field, InventoryErrorCode.INV_UOM_CONVERSION_MISSING,
                Map.of(InventoryResponseKey.SKU_ID.getKey(), sku.id.toString()));
        }
        return new UomInfo(row.uomId, row.uomCode, row.conversionFactor, row.isBase);
    }

    public BigDecimal toBase(BigDecimal qty, BigDecimal factor) {
        return qty.multiply(factor).setScale(6, RoundingMode.HALF_UP);
    }

    public BigDecimal fromBase(BigDecimal baseQty, BigDecimal factor) {
        if (baseQty == null) {
            return BigDecimal.ZERO;
        }
        if (factor == null || factor.compareTo(BigDecimal.ONE) == 0) {
            return baseQty;
        }
        return baseQty.divide(factor, 6, RoundingMode.HALF_UP);
    }

    /**
     * Other warehouses in the caller's scope that hold available stock for the
     * requested SKU (same lot basis as the reservation check) — used in the
     * 422 {@code ERR_INSUFFICIENT_AVAILABLE_STOCK} params.
     */
    public List<Map<String, Object>> alternatives(UUID tenantId, UUID skuId,
                                                  UUID excludeWarehouseId, UUID lotId) {
        List<Warehouse> scope = scopeWarehouses(tenantId);
        if (scope.isEmpty()) {
            return List.of();
        }
        List<Object[]> rows = em.createQuery(
                "select b.warehouseId, sum(b.availableQty) from StockBalance b "
                    + "where b.tenantId = :t and b.binId is null and b.skuId = :s "
                    + "and ((:lot is null and b.lotId is null) or b.lotId = :lot) "
                    + "group by b.warehouseId",
                Object[].class)
            .setParameter("t", tenantId)
            .setParameter("s", skuId)
            .setParameter("lot", lotId)
            .getResultList();
        Map<UUID, BigDecimal> availableByWarehouse = new HashMap<>();
        for (Object[] row : rows) {
            UUID warehouseId = (UUID) row[0];
            BigDecimal qty = row[1] instanceof BigDecimal value ? value : BigDecimal.ZERO;
            availableByWarehouse.put(warehouseId, qty);
        }
        List<Map<String, Object>> out = new ArrayList<>();
        for (Warehouse warehouse : scope) {
            if (excludeWarehouseId != null && excludeWarehouseId.equals(warehouse.id)) {
                continue;
            }
            BigDecimal available = availableByWarehouse.getOrDefault(warehouse.id, BigDecimal.ZERO);
            if (available.signum() <= 0) {
                continue;
            }
            Map<String, Object> alt = new LinkedHashMap<>();
            alt.put(InventoryResponseKey.WAREHOUSE_ID.getKey(), warehouse.id.toString());
            alt.put(InventoryResponseKey.WAREHOUSE_CODE.getKey(), warehouse.code);
            alt.put(InventoryResponseKey.AVAILABLE_QTY.getKey(), available.toPlainString());
            out.add(alt);
        }
        out.sort(Comparator
            .comparing((Map<String, Object> m) -> new BigDecimal(
                String.valueOf(m.get(InventoryResponseKey.AVAILABLE_QTY.getKey())))).reversed()
            .thenComparing(m -> String.valueOf(m.get(InventoryResponseKey.WAREHOUSE_CODE.getKey()))));
        return out;
    }

}
