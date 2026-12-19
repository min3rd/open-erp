package com.vn9melody.openerp.plugins.inventory.service;

import com.vn9melody.openerp.plugin.sdk.api.ApiException;
import com.vn9melody.openerp.plugin.sdk.runtime.TenantContext;
import com.vn9melody.openerp.plugin.sdk.runtime.UserContext;
import com.vn9melody.openerp.plugins.inventory.api.InventoryBinMode;
import com.vn9melody.openerp.plugins.inventory.api.InventoryErrorCode;
import com.vn9melody.openerp.plugins.inventory.api.InventoryResponseKey;
import com.vn9melody.openerp.plugins.inventory.api.InventorySupport;
import com.vn9melody.openerp.plugins.inventory.entity.Warehouse;
import com.vn9melody.openerp.plugins.inventory.entity.WarehouseBin;
import com.vn9melody.openerp.plugins.inventory.repository.WarehouseBinRepository;
import com.vn9melody.openerp.plugins.inventory.repository.WarehouseRepository;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * Tenant / warehouse scope guard. Tenant comes exclusively from the authenticated
 * SDK {@link TenantContext}; no endpoint accepts a tenantId parameter. Warehouse
 * scope is projected by the Core gateway into the caller's branch scope.
 */
@ApplicationScoped
public class InventoryPermissionGuard {

    @Inject
    TenantContext tenantContext;

    @Inject
    @io.quarkus.hibernate.orm.PersistenceUnit("pu-inventory")
    WarehouseRepository warehouseRepository;

    @Inject
    @io.quarkus.hibernate.orm.PersistenceUnit("pu-inventory")
    WarehouseBinRepository binRepository;

    public UserContext context() {
        return tenantContext.user();
    }

    public UUID tenantId() {
        UUID tenant = tenantContext.tenantId();
        if (tenant == null) {
            throw new ApiException(401, InventoryErrorCode.INV_UNAUTHENTICATED, "A valid gateway tenant context is required");
        }
        return tenant;
    }

    public UUID actorId() {
        UUID actor = tenantContext.userId();
        if (actor == null) {
            throw new ApiException(401, InventoryErrorCode.INV_UNAUTHENTICATED, "A valid gateway user context is required");
        }
        return actor;
    }

    public boolean hasPermission(String permission) {
        return context().permissions().contains(permission);
    }

    public boolean canViewCost() {
        return hasPermission("inventory:cost:view");
    }

    /** Warehouse must belong to the tenant and fall inside the caller's branch scope. */
    public Warehouse requireWarehouse(UUID tenantId, UUID warehouseId) {
        Warehouse warehouse = warehouseId == null ? null
            : warehouseRepository.findById(warehouseId);
        if (warehouse == null || !tenantId.equals(warehouse.tenantId)) {
            throw InventorySupport.notFound(InventoryErrorCode.INV_WAREHOUSE_NOT_FOUND,
                Map.of(InventoryResponseKey.WAREHOUSE_ID.getKey(), String.valueOf(warehouseId)));
        }
        Set<UUID> branchScope = tenantContext.branchIds();
        if (branchScope != null && !branchScope.isEmpty()
            && warehouse.branchId != null && !branchScope.contains(warehouse.branchId)) {
            throw InventorySupport.forbidden(InventoryErrorCode.INV_WAREHOUSE_FORBIDDEN,
                Map.of(InventoryResponseKey.WAREHOUSE_ID.getKey(), warehouseId.toString(),
                    InventoryResponseKey.SCOPE_NAME.getKey(), "branch_ids"));
        }
        return warehouse;
    }

    /** Fail-closed scope assertion used by reservation/issue paths. */
    public void requireWarehouseScope(UUID tenantId, UUID warehouseId) {
        requireWarehouse(tenantId, warehouseId);
    }

    /**
     * DES-ARCH-S13-002 §3/§4 — tenant warehouses inside the caller's branch scope.
     * Empty/null branchIds means all tenant warehouses (documented fail-open until
     * the Core warehouse_ids projection exists). Must run inside InventoryTx.run.
     */
    public List<Warehouse> scopeWarehouses(UUID tenantId) {
        List<Warehouse> all = warehouseRepository.find("tenantId = ?1 order by code", tenantId).list();
        Set<UUID> branchScope = tenantContext.branchIds();
        if (branchScope == null || branchScope.isEmpty()) {
            return all;
        }
        return all.stream()
            .filter(w -> w.branchId == null || branchScope.contains(w.branchId))
            .toList();
    }

    public Set<UUID> warehouseScopeIds(UUID tenantId) {
        return scopeWarehouses(tenantId).stream().map(w -> w.id)
            .collect(java.util.stream.Collectors.toSet());
    }

    /** Load a bin by id for the authenticated tenant (404 INV_BIN_NOT_FOUND). */
    public WarehouseBin requireBin(UUID tenantId, UUID binId) {
        WarehouseBin bin = binId == null ? null : binRepository.findById(binId);
        if (bin == null || !tenantId.equals(bin.tenantId)) {
            throw InventorySupport.notFound(InventoryErrorCode.INV_BIN_NOT_FOUND,
                Map.of(InventoryResponseKey.BIN_ID.getKey(), String.valueOf(binId)));
        }
        return bin;
    }

    /**
     * Validate an explicit bin for a warehouse and reject frozen bins
     * (400 INV_BIN_WAREHOUSE_MISMATCH / 409 INV_BIN_FROZEN).
     */
    public WarehouseBin validateBin(UUID tenantId, UUID warehouseId, UUID binId, String field) {
        WarehouseBin bin = requireBin(tenantId, binId);
        if (!warehouseId.equals(bin.warehouseId)) {
            throw InventorySupport.fieldError(400, InventoryErrorCode.INV_BIN_WAREHOUSE_MISMATCH,
                "Bin does not belong to the warehouse", field,
                Map.of(InventoryResponseKey.BIN_ID.getKey(), bin.id.toString(),
                    InventoryResponseKey.WAREHOUSE_ID.getKey(), warehouseId.toString()));
        }
        requireNotFrozen(bin, field);
        return bin;
    }

    /**
     * Resolve the effective bin for a warehouse-bound write: explicit bin must
     * belong to the warehouse and not be frozen; when omitted and
     * bin_mode != NONE the warehouse default bin is used (else 400 INV_BIN_REQUIRED).
     */
    public WarehouseBin resolveBin(UUID tenantId, Warehouse warehouse, UUID binId, String field) {
        if (binId != null) {
            return validateBin(tenantId, warehouse.id, binId, field);
        }
        if (warehouse.binMode == null || warehouse.binMode == InventoryBinMode.NONE) {
            return null;
        }
        WarehouseBin defaultBin = binRepository.find(
                "tenantId = ?1 and warehouseId = ?2 and isDefault = true order by createdAt asc, id asc",
                tenantId, warehouse.id).firstResult();
        if (defaultBin == null) {
            throw InventorySupport.fieldError(400, InventoryErrorCode.INV_BIN_REQUIRED,
                "A bin is required for this warehouse", field,
                Map.of(InventoryResponseKey.WAREHOUSE_ID.getKey(), warehouse.id.toString(),
                    InventoryResponseKey.BIN_MODE.getKey(), warehouse.binMode.name()));
        }
        requireNotFrozen(defaultBin, field);
        return defaultBin;
    }

    public void requireNotFrozen(WarehouseBin bin, String field) {
        if (bin.isFrozen) {
            throw InventorySupport.fieldError(409, InventoryErrorCode.INV_BIN_FROZEN,
                "The bin is frozen and cannot be used", field,
                Map.of(InventoryResponseKey.BIN_ID.getKey(), bin.id.toString(),
                    InventoryResponseKey.BIN_CODE.getKey(), bin.code == null ? "" : bin.code,
                    InventoryResponseKey.WAREHOUSE_ID.getKey(), bin.warehouseId.toString()));
        }
    }
}
