package com.vn9melody.openerp.core.tenancy;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.vn9melody.openerp.core.api.ApiException;
import com.vn9melody.openerp.core.api.ErrorCode;
import com.vn9melody.openerp.core.datasource.TenantDatasourceResolver;
import com.vn9melody.openerp.core.enums.TenantDatabaseTier;
import com.vn9melody.openerp.modules.iam.model.Role;
import io.quarkus.hibernate.orm.PersistenceUnitExtension;
import io.quarkus.narayana.jta.QuarkusTransaction;
import io.quarkus.test.junit.QuarkusTest;
import io.quarkus.test.junit.QuarkusTestProfile;
import io.quarkus.test.junit.TestProfile;
import jakarta.inject.Inject;
import jakarta.persistence.EntityManager;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.Map;
import java.util.UUID;
import org.eclipse.microprofile.config.inject.ConfigProperty;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestInstance;

/**
 * AC-S19-08: Hibernate/EntityManager routing between the shared database and a
 * real second PostgreSQL database ({@code openerp_tenant_jpa}).
 *
 * <p>Proves that a DEDICATED tenant writes and reads through Panache in its own
 * database, a SHARED tenant keeps the default database, the DEDICATED data is
 * physically absent from the shared database, and missing/invalid tenant
 * context fails closed.</p>
 */
@QuarkusTest
@TestProfile(TenantJpaRoutingTest.DedicatedJpaProfile.class)
@TestInstance(TestInstance.Lifecycle.PER_CLASS)
class TenantJpaRoutingTest {

    private static final String DEDICATED_DATABASE = "openerp_tenant_jpa";
    private static final String DEDICATED_URL = "jdbc:postgresql://localhost:5432/" + DEDICATED_DATABASE;

    @Inject
    EntityManager entityManager;

    @Inject
    TenantDatabaseProvisioner provisioner;

    @Inject
    TenantDatabaseRoutingService routingService;

    @Inject
    @PersistenceUnitExtension
    HibernateTenantConnectionResolver connectionResolver;

    @Inject
    TenantDatasourceResolver datasourceResolver;

    @Inject
    DedicatedTenantDatasourceFactory datasourceFactory;

    @Inject
    TenantDatabaseRegistryReader registryReader;

    @ConfigProperty(name = "quarkus.datasource.jdbc.url")
    String sharedUrl;

    @ConfigProperty(name = "quarkus.datasource.username")
    String databaseUsername;

    @ConfigProperty(name = "quarkus.datasource.password")
    String databasePassword;

    private UUID dedicatedTenantId;
    private UUID sharedTenantId;
    private UUID dedicatedRoleId;
    private UUID sharedRoleId;

    @BeforeAll
    void seedRealDatabases() throws Exception {
        dedicatedTenantId = UUID.randomUUID();
        sharedTenantId = UUID.randomUUID();

        provisioner.provision(dedicatedTenantId, DEDICATED_DATABASE, DEDICATED_URL,
            "secret://openerp/dedicated/" + dedicatedTenantId);

        insertTenant(sharedUrl, sharedTenantId, "jpa-shared-" + shortId(sharedTenantId));
        insertTenant(sharedUrl, dedicatedTenantId, "jpa-dedicated-" + shortId(dedicatedTenantId));
        insertTenant(DEDICATED_URL, dedicatedTenantId, "jpa-dedicated-" + shortId(dedicatedTenantId));
        insertRegistry(dedicatedTenantId, "ACTIVE");
        registryReader.invalidate(dedicatedTenantId);

        Role dedicatedRole = TenantJpaContext.withTenant(dedicatedTenantId,
            () -> QuarkusTransaction.requiringNew().call(() -> {
                Role role = new Role();
                role.tenantId = dedicatedTenantId;
                role.code = "dedicated-" + shortId(dedicatedTenantId);
                role.name = "Dedicated tenant role";
                role.persist();
                return role;
            }));
        dedicatedRoleId = dedicatedRole.id;

        Role sharedRole = TenantJpaContext.withTenant(sharedTenantId,
            () -> QuarkusTransaction.requiringNew().call(() -> {
                bindSharedTenantGuc(sharedTenantId);
                Role role = new Role();
                role.tenantId = sharedTenantId;
                role.code = "shared-" + shortId(sharedTenantId);
                role.name = "Shared tenant role";
                role.persist();
                return role;
            }));
        sharedRoleId = sharedRole.id;
    }

    @AfterAll
    void cleanUp() throws Exception {
        datasourceFactory.evict(dedicatedTenantId);
        registryReader.invalidateAll();
        deleteRegistry(dedicatedTenantId);
        deleteTenantRows(DEDICATED_URL, dedicatedTenantId);
        deleteTenantRows(sharedUrl, sharedTenantId);
        deleteTenantRows(sharedUrl, dedicatedTenantId);
    }

    @Test
    void dedicatedTenantWritesAndReadsItsOwnDatabase() throws Exception {
        TenantJpaContext.runAsTenant(dedicatedTenantId, () -> QuarkusTransaction.requiringNew().run(() -> {
            assertEquals(dedicatedTenantId,
                entityManager.createNativeQuery("SELECT public.op_current_tenant()").getSingleResult(),
                "the dedicated connection must carry the transaction-local tenant GUC");
            assertEquals("openerp_app",
                entityManager.createNativeQuery("SELECT current_user").getSingleResult(),
                "the dedicated connection must run as the non-owner runtime role");
            Role loaded = Role.findById(dedicatedRoleId);
            assertNotNull(loaded, "the dedicated tenant must read its role through Panache");
            assertEquals(dedicatedTenantId, loaded.tenantId);
            assertEquals("Dedicated tenant role", loaded.name);
        }));

        assertEquals(1, countRoles(DEDICATED_URL, dedicatedTenantId),
            "the dedicated database must physically contain the role");
        assertEquals(0, countRoles(sharedUrl, dedicatedTenantId),
            "the shared database must not contain the dedicated tenant's role");
    }

    @Test
    void sharedTenantKeepsUsingSharedDatabaseAndCannotSeeDedicatedData() throws Exception {
        TenantJpaContext.runAsTenant(sharedTenantId, () -> QuarkusTransaction.requiringNew().run(() -> {
            bindSharedTenantGuc(sharedTenantId);
            Role loaded = Role.findById(sharedRoleId);
            assertNotNull(loaded, "the shared tenant must keep reading the default datasource");
            assertEquals(sharedTenantId, loaded.tenantId);
            assertNull(Role.findById(dedicatedRoleId),
                "the shared tenant must not see the DEDICATED tenant's data");
        }));

        assertEquals(1, countRoles(sharedUrl, sharedTenantId));
        assertEquals(0, countRoles(DEDICATED_URL, sharedTenantId));
        assertEquals(0, countRoles(sharedUrl, dedicatedTenantId));
    }

    @Test
    void missingOrInvalidTenantContextFailsClosed() {
        ApiException noContext = assertThrows(ApiException.class, TenantJpaContext::requireTenantId);
        assertEquals(ErrorCode.TENANT_CONTEXT_REQUIRED.name(), noContext.getCode());

        ApiException nullTenant = assertThrows(ApiException.class, () -> datasourceResolver.resolve(null));
        assertEquals(ErrorCode.TENANT_CONTEXT_REQUIRED.name(), nullTenant.getCode());

        assertThrows(SQLException.class, () -> connectionResolver.resolve("not-a-uuid").getConnection(),
            "Hibernate routing must reject a non-UUID tenant identifier");
        assertThrows(SQLException.class, () -> routingService.openConnection("not-a-uuid"));
    }

    @Test
    void inactiveDedicatedRegistrationFailsClosed() throws Exception {
        UUID disabledTenant = UUID.randomUUID();
        try {
            insertTenant(sharedUrl, disabledTenant, "jpa-disabled-" + shortId(disabledTenant));
            insertRegistryRow(disabledTenant, "DISABLED");
            registryReader.invalidate(disabledTenant);
            SQLException failure = assertThrows(SQLException.class,
                () -> routingService.openConnection(disabledTenant.toString()));
            assertTrue(failure.getMessage().contains("DISABLED"),
                "a disabled dedicated database must not silently fall back to the shared database");
        } finally {
            deleteRegistry(disabledTenant);
            deleteTenantRows(sharedUrl, disabledTenant);
            registryReader.invalidate(disabledTenant);
        }
    }

    @Test
    void resolverStillReportsDedicatedTierForRegisteredTenant() {
        TenantDatasourceResolver.ResolvedDatasource resolved = datasourceResolver.resolve(dedicatedTenantId);
        assertEquals(TenantDatabaseTier.DEDICATED, resolved.tier());
        assertEquals(DEDICATED_URL, resolved.jdbcUrl());
        assertTrue(resolved.usernameSecretRef().startsWith("secret://"));
    }

    private void bindSharedTenantGuc(UUID tenantId) {
        entityManager.createNativeQuery(
                "SELECT set_config('app.current_tenant_id', ?1, true), set_config('app.tenant_id', ?1, true)")
            .setParameter(1, tenantId.toString())
            .getSingleResult();
        entityManager.createNativeQuery("SET LOCAL ROLE openerp_app").executeUpdate();
    }

    private void insertTenant(String url, UUID tenantId, String slug) throws SQLException {
        try (Connection connection = DriverManager.getConnection(url, databaseUsername, databasePassword);
             PreparedStatement statement = connection.prepareStatement(
                 "INSERT INTO tenants (id, slug, name, type) VALUES (?, ?, ?, 'BUSINESS') "
                     + "ON CONFLICT (id) DO NOTHING")) {
            statement.setObject(1, tenantId);
            statement.setString(2, slug);
            statement.setString(3, "JPA " + slug);
            statement.executeUpdate();
        }
    }

    private void insertRegistry(UUID tenantId, String status) throws SQLException {
        insertRegistryRow(tenantId, status);
    }

    private void insertRegistryRow(UUID tenantId, String status) throws SQLException {
        try (Connection connection = DriverManager.getConnection(sharedUrl, databaseUsername, databasePassword);
             PreparedStatement statement = connection.prepareStatement(
                 "INSERT INTO tenant_database_registry "
                     + "(id, tenant_id, tier, jdbc_url, username_secret_ref, status) "
                     + "VALUES (?, ?, 'DEDICATED', ?, ?, ?) "
                     + "ON CONFLICT (tenant_id) DO UPDATE SET tier = 'DEDICATED', "
                     + "jdbc_url = EXCLUDED.jdbc_url, username_secret_ref = EXCLUDED.username_secret_ref, "
                     + "status = EXCLUDED.status")) {
            statement.setObject(1, UUID.randomUUID());
            statement.setObject(2, tenantId);
            statement.setString(3, DEDICATED_URL);
            statement.setString(4, "secret://openerp/dedicated/" + tenantId);
            statement.setString(5, status);
            statement.executeUpdate();
        }
    }

    private void deleteRegistry(UUID tenantId) throws SQLException {
        try (Connection connection = DriverManager.getConnection(sharedUrl, databaseUsername, databasePassword);
             PreparedStatement statement = connection.prepareStatement(
                 "DELETE FROM tenant_database_registry WHERE tenant_id = ?")) {
            statement.setObject(1, tenantId);
            statement.executeUpdate();
        }
    }

    private void deleteTenantRows(String url, UUID tenantId) throws SQLException {
        try (Connection connection = DriverManager.getConnection(url, databaseUsername, databasePassword)) {
            try (PreparedStatement roles = connection.prepareStatement(
                "DELETE FROM roles WHERE tenant_id = ?")) {
                roles.setObject(1, tenantId);
                roles.executeUpdate();
            }
            try (PreparedStatement tenants = connection.prepareStatement(
                "DELETE FROM tenants WHERE id = ?")) {
                tenants.setObject(1, tenantId);
                tenants.executeUpdate();
            }
        }
    }

    private int countRoles(String url, UUID tenantId) throws SQLException {
        try (Connection connection = DriverManager.getConnection(url, databaseUsername, databasePassword);
             PreparedStatement statement = connection.prepareStatement(
                 "SELECT count(*) FROM roles WHERE tenant_id = ?")) {
            statement.setObject(1, tenantId);
            try (ResultSet result = statement.executeQuery()) {
                result.next();
                return result.getInt(1);
            }
        }
    }

    private static String shortId(UUID tenantId) {
        return tenantId.toString().substring(0, 8);
    }

    /**
     * DATABASE multitenancy is opt-in (`%dedicated-jpa`). The test profile
     * enables the build-time flag so the routing path is exercised on a real
     * second PostgreSQL database without changing the default application.
     */
    public static class DedicatedJpaProfile implements QuarkusTestProfile {
        @Override
        public Map<String, String> getConfigOverrides() {
            return Map.of("quarkus.hibernate-orm.multitenant", "DATABASE");
        }
    }
}
