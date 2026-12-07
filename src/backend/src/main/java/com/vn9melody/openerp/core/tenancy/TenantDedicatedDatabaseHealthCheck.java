package com.vn9melody.openerp.core.tenancy;

import com.vn9melody.openerp.core.enums.TenantDatabaseStatus;
import io.smallrye.health.api.HealthGroup;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;
import org.eclipse.microprofile.health.HealthCheck;
import org.eclipse.microprofile.health.HealthCheckResponse;
import org.eclipse.microprofile.health.HealthCheckResponseBuilder;

/**
 * Dedicated-tenant database health (TASK-560).
 *
 * <p>Exposed as a separate health group ({@code /q/health/tenant-databases}) so a
 * single tenant's database outage does not mark every application instance
 * unready and remove capacity from other tenants. Platform monitoring alerts on
 * the group result. Only ACTIVE DEDICATED tenants are probed.</p>
 */
@HealthGroup("tenant-databases")
@ApplicationScoped
public class TenantDedicatedDatabaseHealthCheck implements HealthCheck {

    @Inject
    TenantDatabaseRegistryReader registryReader;

    @Inject
    DedicatedTenantDatasourceFactory datasourceFactory;

    @Override
    public HealthCheckResponse call() {
        HealthCheckResponseBuilder builder = HealthCheckResponse.named("tenant-dedicated-databases");
        Map<String, String> statuses = new LinkedHashMap<>();
        boolean up = true;
        for (TenantDatabaseRegistryReader.TenantDatabaseRoute route : registryReader.listDedicated()) {
            if (route.status() != TenantDatabaseStatus.ACTIVE) {
                statuses.put(shortId(route.tenantId()), route.status().name());
                continue;
            }
            boolean healthy;
            try {
                datasourceFactory.pool(route.tenantId(), route.jdbcUrl(), route.usernameSecretRef());
                healthy = datasourceFactory.isHealthy(route.tenantId());
            } catch (Exception e) {
                healthy = false;
            }
            statuses.put(shortId(route.tenantId()), healthy ? "UP" : "DOWN");
            up = up && healthy;
        }
        builder.status(up);
        builder.withData("tenants", statuses.toString());
        builder.withData("dedicated_count", String.valueOf(statuses.size()));
        return builder.build();
    }

    private static String shortId(UUID tenantId) {
        String value = String.valueOf(tenantId);
        return value.length() <= 8 ? value : value.substring(0, 8);
    }
}
