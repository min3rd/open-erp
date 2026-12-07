package com.vn9melody.openerp.core.tenancy;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.quarkus.test.junit.QuarkusTest;
import jakarta.inject.Inject;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.Statement;
import java.util.UUID;
import org.eclipse.microprofile.config.inject.ConfigProperty;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

/**
 * AC-S19-08 / TASK-559: create a physical PostgreSQL database, run the real
 * Flyway migration set and verify the result, idempotently.
 */
@QuarkusTest
class TenantDatabaseProvisioningTest {

    private static final String PROBE_DATABASE = "openerp_tenant_jpa_probe";
    private static final String PROBE_URL = "jdbc:postgresql://localhost:5432/" + PROBE_DATABASE;

    @Inject
    TenantDatabaseProvisioner provisioner;

    @Inject
    DedicatedTenantDatasourceFactory datasourceFactory;

    @Inject
    TenantDatabaseRegistryReader registryReader;

    @ConfigProperty(name = "openerp.datasource.dedicated.admin-url")
    String adminUrl;

    @ConfigProperty(name = "openerp.datasource.dedicated.admin-username")
    String adminUsername;

    @ConfigProperty(name = "openerp.datasource.dedicated.admin-password")
    String adminPassword;

    @AfterEach
    void dropProbeDatabase() throws Exception {
        datasourceFactory.invalidateAll();
        registryReader.invalidateAll();
        try (Connection connection = DriverManager.getConnection(adminUrl, adminUsername, adminPassword);
             Statement statement = connection.createStatement()) {
            statement.execute(
                "SELECT pg_terminate_backend(pid) FROM pg_stat_activity WHERE datname = '"
                    + PROBE_DATABASE + "' AND pid <> pg_backend_pid()");
            statement.execute("DROP DATABASE IF EXISTS \"" + PROBE_DATABASE + "\"");
        }
    }

    @Test
    void provisionsDatabaseRunsFlywayAndIsIdempotent() throws Exception {
        UUID tenantId = UUID.randomUUID();
        String secretRef = "secret://openerp/dedicated/" + tenantId;

        TenantDatabaseProvisioner.ProvisioningResult first =
            provisioner.provision(tenantId, PROBE_DATABASE, PROBE_URL, secretRef);

        assertTrue(first.databaseCreated(), "first provisioning must create the database");
        assertTrue(first.migrationsExecuted() > 0, "Flyway must apply the Core migrations");
        assertNotNull(first.schemaVersion(), "Flyway must report the schema version");
        assertTrue(first.healthy(), "provisioned database must pass the health check");

        try (Connection connection = DriverManager.getConnection(PROBE_URL, adminUsername, adminPassword);
             PreparedStatement statement = connection.prepareStatement(
                 "SELECT count(*) FROM flyway_schema_history WHERE success = true");
             ResultSet result = statement.executeQuery()) {
            assertTrue(result.next());
            assertTrue(result.getInt(1) > 0, "Flyway history must contain successful migrations");
        }
        try (Connection connection = DriverManager.getConnection(PROBE_URL, adminUsername, adminPassword);
             PreparedStatement statement = connection.prepareStatement(
                 "SELECT to_regclass('public.tenant_database_registry') IS NOT NULL");
             ResultSet result = statement.executeQuery()) {
            assertTrue(result.next());
            assertTrue(result.getBoolean(1), "the dedicated database must contain the Core schema");
        }

        TenantDatabaseProvisioner.ProvisioningResult second =
            provisioner.provision(tenantId, PROBE_DATABASE, PROBE_URL, secretRef);

        assertFalse(second.databaseCreated(), "second provisioning must reuse the database");
        assertEquals(0, second.migrationsExecuted(), "second provisioning must not re-apply migrations");
        assertEquals(first.schemaVersion(), second.schemaVersion());
        assertTrue(second.healthy());
    }
}
