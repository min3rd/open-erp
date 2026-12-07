package com.vn9melody.openerp.core.datasource;

import com.vn9melody.openerp.core.api.ApiException;
import com.vn9melody.openerp.core.api.ErrorCode;
import com.vn9melody.openerp.core.enums.TenantDatabaseStatus;
import com.vn9melody.openerp.core.enums.TenantDatabaseTier;
import com.vn9melody.openerp.core.tenancy.TenantDatabaseRegistryReader;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import java.util.UUID;
import org.eclipse.microprofile.config.inject.ConfigProperty;

/**
 * Resolves the datasource tier for a tenant (ADR-S19-002 / ADR-S19-005 / FEAT-56).
 *
 * <p>SHARED is the default and keeps using the Quarkus write/read datasources.
 * DEDICATED returns the registry coordinates; the actual pool is created by
 * {@code DedicatedTenantDatasourceFactory} on first connection. This resolver
 * never holds or logs a plaintext password.</p>
 *
 * <p>The registry is read through {@link TenantDatabaseRegistryReader} (an
 * independent metadata pool) instead of the Hibernate {@code EntityManager}:
 * the registry is platform-global and must stay readable even when the current
 * tenant is routed to its own database.</p>
 */
@ApplicationScoped
public class TenantDatasourceResolver {

    @Inject
    TenantDatabaseRegistryReader registryReader;

    @ConfigProperty(name = "openerp.datasource.dedicated.enabled", defaultValue = "false")
    boolean dedicatedEnabled;

    public ResolvedDatasource resolve(UUID tenantId) {
        if (tenantId == null) {
            throw new ApiException(400, ErrorCode.TENANT_CONTEXT_REQUIRED, "Tenant is required to resolve a datasource");
        }
        TenantDatabaseRegistryReader.TenantDatabaseRoute registry = registryReader.find(tenantId);
        if (registry == null) {
            return new ResolvedDatasource(tenantId, TenantDatabaseTier.SHARED, null, null,
                "tenant_datasource_default");
        }
        if (registry.status() == TenantDatabaseStatus.DISABLED) {
            throw new ApiException(403, ErrorCode.FORBIDDEN, "Tenant datasource is disabled");
        }
        if (registry.tier() == TenantDatabaseTier.DEDICATED && dedicatedEnabled) {
            if (registry.status() != TenantDatabaseStatus.ACTIVE) {
                throw new ApiException(503, ErrorCode.INTERNAL_SERVER_ERROR,
                    "Tenant datasource is not active");
            }
            return new ResolvedDatasource(tenantId, TenantDatabaseTier.DEDICATED,
                registry.jdbcUrl(), registry.usernameSecretRef(), "tenant_datasource_registry");
        }
        return new ResolvedDatasource(tenantId, TenantDatabaseTier.SHARED, null, null,
            dedicatedEnabled ? "tenant_datasource_shared" : "tenant_datasource_shared_dedicated_disabled");
    }

    public record ResolvedDatasource(UUID tenantId, TenantDatabaseTier tier, String jdbcUrl,
                                     String usernameSecretRef, String reason) {
        public boolean isDedicated() {
            return tier == TenantDatabaseTier.DEDICATED;
        }
    }
}
