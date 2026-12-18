package com.vn9melody.openerp.core.module;

import com.vn9melody.openerp.core.tenancy.TenantJpaContext;
import com.vn9melody.openerp.plugin.sdk.port.ModuleStatusPort;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import java.util.Optional;
import java.util.UUID;

/**
 * Core implementation of the SDK {@link ModuleStatusPort} used by module-owned
 * cross-module ports to fail closed with {@code MODULE_DISABLED_FOR_TENANT}
 * when the target module is disabled for the current tenant (ADR-S22-002
 * §2.5.1). Must be called inside an active tenant GUC transaction.
 */
@ApplicationScoped
public class ModuleStatusPortImpl implements ModuleStatusPort {

    @Inject
    TenantModuleService tenantModuleService;

    @Override
    public boolean isActive(String moduleKey) {
        UUID tenantId = TenantJpaContext.currentTenantId();
        if (tenantId == null) {
            return false;
        }
        Optional<ModuleKey> key = ModuleKey.fromString(moduleKey);
        if (key.isEmpty()) {
            return false;
        }
        return tenantModuleService.isEnabledInCurrentTransaction(tenantId, key.get());
    }
}
