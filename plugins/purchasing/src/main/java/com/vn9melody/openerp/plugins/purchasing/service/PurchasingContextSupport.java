package com.vn9melody.openerp.plugins.purchasing.service;

import com.vn9melody.openerp.plugin.sdk.api.ApiException;
import com.vn9melody.openerp.plugin.sdk.api.ErrorCode;
import com.vn9melody.openerp.plugin.sdk.port.EmployeeDirectoryPort;
import com.vn9melody.openerp.plugin.sdk.port.ModuleStatusPort;
import com.vn9melody.openerp.plugin.sdk.runtime.TenantContext;
import com.vn9melody.openerp.plugins.spi.TenantContextBridge;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.enterprise.context.ContextNotActiveException;
import jakarta.enterprise.inject.Instance;
import jakarta.inject.Inject;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

/** Authenticated caller context helper for Purchasing. */
@ApplicationScoped
public class PurchasingContextSupport {

    public static final UUID SYSTEM_ACTOR_ID = new UUID(0L, 0L);

    @Inject TenantContext tenantContext;
    @Inject Instance<ModuleStatusPort> moduleStatus;
    @Inject Instance<EmployeeDirectoryPort> employees;

    public UUID tenantId() {
        UUID tenant = null;
        try {
            tenant = tenantContext.tenantId();
        } catch (ContextNotActiveException ignored) {}
        if (tenant == null) {
            tenant = TenantContextBridge.currentTenantId();
        }
        if (tenant == null) {
            throw new ApiException(401, ErrorCode.TENANT_CONTEXT_REQUIRED,
                    "Tenant context is required");
        }
        return tenant;
    }

    public UUID actorId() {
        try {
            UUID actor = tenantContext.userId();
            if (actor != null) return actor;
        } catch (ContextNotActiveException ignored) {}
        return SYSTEM_ACTOR_ID;
    }

    public Set<String> roles() {
        try {
            Set<String> r = tenantContext.roleCodes();
            return r == null ? Set.of() : r;
        } catch (ContextNotActiveException ignored) {
            return Set.of();
        }
    }

    public String primaryRole() {
        return roles().stream().findFirst().orElse("UNKNOWN");
    }

    public boolean isModuleActive(String moduleKey) {
        return moduleStatus != null && !moduleStatus.isUnsatisfied()
                && moduleStatus.get().isActive(moduleKey);
    }

    public void requireModuleActive(String moduleKey) {
        if (!isModuleActive(moduleKey)) {
            throw new ApiException(403, ErrorCode.MODULE_DISABLED_FOR_TENANT,
                    "Module is disabled for this tenant.", Map.of("module", moduleKey));
        }
    }

    public Optional<UUID> resolveEmployeeIdForUser(UUID userId) {
        if (userId == null || employees == null || employees.isUnsatisfied()) {
            return Optional.empty();
        }
        try {
            return employees.get().findIdentityByUserId(userId)
                    .map(EmployeeDirectoryPort.EmployeeIdentityView::employeeId);
        } catch (RuntimeException e) {
            return Optional.empty();
        }
    }
}
