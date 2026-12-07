package com.vn9melody.openerp.core.readwrite;

import com.vn9melody.openerp.core.datasource.TenantDatabaseRegistry;
import com.vn9melody.openerp.core.datasource.TenantDatasourceResolver;
import com.vn9melody.openerp.core.enums.TenantDatabaseStatus;
import com.vn9melody.openerp.core.enums.TenantDatabaseTier;
import com.vn9melody.openerp.modules.iam.model.Tenant;
import io.quarkus.narayana.jta.QuarkusTransaction;
import io.quarkus.test.junit.QuarkusTest;
import jakarta.inject.Inject;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.Statement;
import java.util.UUID;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * AC-S19-08 (tranche 3 slice): SHARED/DEDICATED registry resolution and a real
 * connection/write/read smoke test against the dedicated sample database.
 */
@QuarkusTest
class TenantDatasourceResolverTest {

    private static final String DEDICATED_URL = "jdbc:postgresql://localhost:5432/openerp_tenant_dedicated";

    @Inject
    TenantDatasourceResolver resolver;

    @Test
    @DisplayName("AC-S19-08: resolver returns SHARED by default and DEDICATED when registered")
    void resolvesTiers() {
        UUID sharedTenant = UUID.randomUUID();
        UUID dedicatedTenant = UUID.randomUUID();
        seedTenant(sharedTenant, "dbt-shared-" + sharedTenant.toString().substring(0, 8));
        seedTenant(dedicatedTenant, "dbt-dedicated-" + dedicatedTenant.toString().substring(0, 8));
        try {
            QuarkusTransaction.requiringNew().run(() -> {
                insertRegistry(sharedTenant, TenantDatabaseTier.SHARED, null, null);
                insertRegistry(dedicatedTenant, TenantDatabaseTier.DEDICATED, DEDICATED_URL,
                    "secret://openerp/dedicated/" + dedicatedTenant);
            });

            TenantDatasourceResolver.ResolvedDatasource shared =
                QuarkusTransaction.requiringNew().call(() -> resolver.resolve(sharedTenant));
            TenantDatasourceResolver.ResolvedDatasource dedicated =
                QuarkusTransaction.requiringNew().call(() -> resolver.resolve(dedicatedTenant));

            Assertions.assertEquals(TenantDatabaseTier.SHARED, shared.tier());
            Assertions.assertNull(shared.jdbcUrl());
            Assertions.assertEquals(TenantDatabaseTier.DEDICATED, dedicated.tier());
            Assertions.assertEquals(DEDICATED_URL, dedicated.jdbcUrl());
            Assertions.assertTrue(dedicated.usernameSecretRef().startsWith("secret://"));
        } finally {
            QuarkusTransaction.requiringNew().run(() -> {
                TenantDatabaseRegistry.delete("tenantId", sharedTenant);
                TenantDatabaseRegistry.delete("tenantId", dedicatedTenant);
                deleteTenant(sharedTenant);
                deleteTenant(dedicatedTenant);
            });
        }
    }

    @Test
    @DisplayName("AC-S19-08: dedicated sample database accepts a write and read")
    void dedicatedDatabaseIsReachable() throws Exception {
        try (Connection connection = DriverManager.getConnection(
            DEDICATED_URL, "openerp", "openerp_dev_password");
             Statement statement = connection.createStatement()) {
            statement.execute("""
                CREATE TABLE IF NOT EXISTS sprint19_dedicated_probe (
                    id integer PRIMARY KEY,
                    value text NOT NULL
                )
                """);
            statement.execute("""
                INSERT INTO sprint19_dedicated_probe (id, value) VALUES (1, 'dedicated-ok')
                ON CONFLICT (id) DO UPDATE SET value = EXCLUDED.value
                """);
            try (var result = statement.executeQuery("SELECT value FROM sprint19_dedicated_probe WHERE id = 1")) {
                result.next();
                Assertions.assertEquals("dedicated-ok", result.getString(1));
            }
        }
    }

    private void seedTenant(UUID id, String slug) {
        QuarkusTransaction.requiringNew().run(() -> Tenant.getEntityManager().createNativeQuery(
                "INSERT INTO tenants (id, slug, name, type) VALUES (?1, ?2, ?3, 'BUSINESS')")
            .setParameter(1, id)
            .setParameter(2, slug)
            .setParameter(3, "DBT " + slug)
            .executeUpdate());
    }

    private void insertRegistry(UUID tenantId, TenantDatabaseTier tier, String jdbcUrl, String secretRef) {
        TenantDatabaseRegistry registry = new TenantDatabaseRegistry();
        registry.tenantId = tenantId;
        registry.tier = tier;
        registry.jdbcUrl = jdbcUrl;
        registry.usernameSecretRef = secretRef;
        registry.status = TenantDatabaseStatus.ACTIVE;
        registry.persist();
    }

    private void deleteTenant(UUID tenantId) {
        Tenant.getEntityManager().createNativeQuery("DELETE FROM tenants WHERE id = ?1")
            .setParameter(1, tenantId)
            .executeUpdate();
    }
}
