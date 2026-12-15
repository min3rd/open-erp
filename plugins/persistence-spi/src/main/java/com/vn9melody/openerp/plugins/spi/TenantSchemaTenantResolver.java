package com.vn9melody.openerp.plugins.spi;

import com.vn9melody.openerp.plugins.spi.TenantContextBridge;
import io.quarkus.hibernate.orm.runtime.tenant.TenantResolver;
import java.util.UUID;

/**
 * Hibernate tenant identifier resolver for plugin persistence units.
 *
 * <p>The tenant comes from the CDI request context populated by the
 * authenticated request filter, never from a header or body. Platform work
 * without a tenant resolves to the shared sentinel, which the connection
 * provider rejects for plugin schemas.</p>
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
