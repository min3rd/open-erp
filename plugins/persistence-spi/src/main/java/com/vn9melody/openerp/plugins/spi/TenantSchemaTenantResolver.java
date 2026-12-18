package com.vn9melody.openerp.plugins.spi;

import com.vn9melody.openerp.plugins.spi.TenantContextBridge;
import io.quarkus.hibernate.orm.runtime.tenant.TenantResolver;
import java.util.UUID;

/**
 * Hibernate tenant identifier resolver for module persistence units.
 *
 * <p>The tenant comes from the CDI request context populated by the
 * authenticated request filter (or {@code TenantJpaContext.withTenant} for jobs),
 * never from a header or body. When no tenant is bound the shared sentinel is
 * returned; the connection provider rejects it fail-closed before issuing any
 * query.</p>
 */
public class TenantSchemaTenantResolver implements TenantResolver {

    @Override
    public String getDefaultTenantId() {
        return TenantContextBridge.SHARED_TENANT_IDENTIFIER;
    }

    @Override
    public String resolveTenantId() {
        UUID tenant = TenantContextBridge.currentTenantId();
        return tenant == null ? getDefaultTenantId() : tenant.toString();
    }

    @Override
    public boolean isRoot(String tenantId) {
        return false;
    }
}
