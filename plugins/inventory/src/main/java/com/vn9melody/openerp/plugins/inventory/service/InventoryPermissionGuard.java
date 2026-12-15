package com.vn9melody.openerp.plugins.inventory.service;

import com.vn9melody.openerp.plugin.sdk.api.ApiException;
import com.vn9melody.openerp.plugin.sdk.runtime.TenantContext;
import com.vn9melody.openerp.plugin.sdk.runtime.UserContext;
import com.vn9melody.openerp.plugins.inventory.api.InventoryErrorCode;
import com.vn9melody.openerp.plugins.inventory.api.InventoryResponseKey;
import com.vn9melody.openerp.plugins.inventory.api.InventorySupport;
import com.vn9melody.openerp.plugins.inventory.entity.Warehouse;
import com.vn9melody.openerp.plugins.inventory.repository.WarehouseRepository;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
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
}
