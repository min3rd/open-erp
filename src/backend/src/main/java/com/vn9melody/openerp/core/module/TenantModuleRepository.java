package com.vn9melody.openerp.core.module;

import io.quarkus.hibernate.orm.panache.PanacheRepositoryBase;
import jakarta.enterprise.context.ApplicationScoped;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * Typed Panache access to {@code tenant_modules} (default persistence unit).
 * Every query carries the explicit {@code tenantId} predicate in addition to
 * the database RLS policy (defense in depth).
 */
@ApplicationScoped
public class TenantModuleRepository implements PanacheRepositoryBase<TenantModule, UUID> {

    public List<TenantModule> listByTenant(UUID tenantId) {
        return list("tenantId = ?1 order by moduleKey asc", tenantId);
    }

    public Optional<TenantModule> findByTenantAndKey(UUID tenantId, String moduleKey) {
        return find("tenantId = ?1 and moduleKey = ?2", tenantId, moduleKey).firstResultOptional();
    }

    public boolean isActive(UUID tenantId, String moduleKey) {
        return count("tenantId = ?1 and moduleKey = ?2 and status = ?3",
                tenantId, moduleKey, TenantModuleStatus.ACTIVE) > 0;
    }

    public long countByTenantAndStatus(UUID tenantId, TenantModuleStatus status) {
        return count("tenantId = ?1 and status = ?2", tenantId, status);
    }
}
