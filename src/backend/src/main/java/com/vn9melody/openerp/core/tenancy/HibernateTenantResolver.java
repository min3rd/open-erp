package com.vn9melody.openerp.core.tenancy;

import io.quarkus.hibernate.orm.PersistenceUnitExtension;
import io.quarkus.hibernate.orm.runtime.tenant.TenantResolver;
import jakarta.enterprise.context.ApplicationScoped;
import java.util.UUID;

/**
 * Hibernate ORM tenant identifier resolver (ADR-S19-005).
 *
 * <p>Returns the tenant bound by the HTTP filter / job context, or the
 * {@link TenantJpaContext#SHARED_TENANT_IDENTIFIER shared sentinel} when the
 * operation is platform-global. The sentinel is never a UUID, so a tenant
 * identifier coming from user input can never resolve to it by accident.</p>
 */
@ApplicationScoped
@PersistenceUnitExtension
public class HibernateTenantResolver implements TenantResolver {

    @Override
    public String getDefaultTenantId() {
        return TenantJpaContext.SHARED_TENANT_IDENTIFIER;
    }

    @Override
    public String resolveTenantId() {
        UUID tenantId = TenantJpaContext.currentTenantId();
        return tenantId == null ? TenantJpaContext.SHARED_TENANT_IDENTIFIER : tenantId.toString();
    }

    @Override
    public boolean isRoot(String tenantId) {
        return false;
    }
}
