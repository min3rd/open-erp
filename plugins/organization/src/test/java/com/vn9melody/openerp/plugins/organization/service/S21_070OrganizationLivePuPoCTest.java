package com.vn9melody.openerp.plugins.organization.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.vn9melody.openerp.plugins.organization.entity.OrgBranch;
import com.vn9melody.openerp.plugins.organization.repository.OrgBranchRepository;
import com.vn9melody.openerp.plugins.spi.TenantContextBridge;
import com.vn9melody.openerp.plugins.spi.TenantSchemaConnectionResolver;
import com.vn9melody.openerp.plugins.spi.TenantSchemaResolver;
import io.agroal.api.AgroalDataSource;
import io.quarkus.hibernate.orm.PersistenceUnit;
import io.quarkus.narayana.jta.QuarkusTransaction;
import io.quarkus.test.junit.QuarkusTest;
import io.quarkus.test.junit.QuarkusTestProfile;
import io.quarkus.test.junit.TestProfile;
import jakarta.inject.Inject;
import jakarta.persistence.EntityManager;
import jakarta.transaction.TransactionManager;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.Instant;
import java.time.ZoneOffset;
import java.time.ZonedDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.hibernate.Session;
import org.hibernate.engine.jdbc.connections.spi.ConnectionProvider;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestInstance;

/** V-S21-98/99 live PU interleave proof for the organization plugin (HANDOFF-S21-070). */
@QuarkusTest
@TestProfile(S21_070OrganizationLivePuPoCTest.Profile.class)
@TestInstance(TestInstance.Lifecycle.PER_CLASS)
class S21_070OrganizationLivePuPoCTest {

    public static class Profile implements QuarkusTestProfile {
        @Override
        public Map<String, String> getConfigOverrides() {
            return Map.of(
                "PLUGIN_PERSISTENCE_DATASOURCE", "<default>",
                "quarkus.http.test-port", "0",
                "quarkus.datasource.db-kind", "postgresql",
                "quarkus.datasource.jdbc.url", "jdbc:postgresql://localhost:5432/openerp_test_s21pa",
                "quarkus.datasource.username", "openerp",
                "quarkus.datasource.password", "openerp_dev_password",
                "quarkus.index-dependency.plugin-persistence-spi.group-id", "com.vn9melody.openerp.plugins",
                "quarkus.index-dependency.plugin-persistence-spi.artifact-id", "plugin-persistence-spi",
                "quarkus.hibernate-orm.\"pu-org-structure\".schema-management.strategy", "none"
            );
        }
    }

    private static final String URL = "jdbc:postgresql://localhost:5432/openerp_test_s21pa";
    private static final String PLUGIN = "org-structure";
    private static final UUID TENANT_A = UUID.fromString("a3000003-0000-4000-8000-000000000003");
    private static final UUID TENANT_B = UUID.fromString("b4000004-0000-4000-8000-000000000004");
    private static final String SCHEMA_A = TenantSchemaResolver.schemaFor(TENANT_A, PLUGIN);
    private static final String SCHEMA_B = TenantSchemaResolver.schemaFor(TENANT_B, PLUGIN);

    @Inject
    @PersistenceUnit("pu-org-structure")
    EntityManager entityManager;

    @Inject
    @PersistenceUnit("pu-org-structure")
    OrgBranchRepository branches;

    @Inject
    TenantSchemaResolver schemaResolver;

    @Inject
    AgroalDataSource dataSource;

    @Inject
    TransactionManager transactionManager;

    private final StringBuilder evidence = new StringBuilder();

    @BeforeAll
    void provision() throws Exception {
        try (Connection c = DriverManager.getConnection(URL, "openerp", "openerp_dev_password");
             Statement s = c.createStatement()) {
            for (String schema : List.of(SCHEMA_A, SCHEMA_B)) {
                s.execute("DROP SCHEMA IF EXISTS \"" + schema + "\" CASCADE");
                s.execute("CREATE SCHEMA \"" + schema + "\"");
                s.execute("SET search_path TO \"" + schema + "\"");
                s.execute(readMigration("V1.0.0__initial_schema.sql"));
                s.execute("RESET search_path");
            }
            s.execute("DO $$ BEGIN IF NOT EXISTS (SELECT 1 FROM pg_roles WHERE rolname='openerp_poc_ro') "
                    + "THEN CREATE ROLE openerp_poc_ro LOGIN PASSWORD 'poc_only'; END IF; END $$");
            for (String schema : List.of(SCHEMA_A, SCHEMA_B)) {
                s.execute("GRANT USAGE ON SCHEMA \"" + schema + "\" TO openerp_poc_ro");
            }
        }
        TenantContextBridge.clear();
        line("provision schemas=" + List.of(SCHEMA_A, SCHEMA_B));
    }

    @AfterAll
    void writeEvidence() throws Exception {
        TenantContextBridge.clear();
        line("tenant_context_after_finally=" + TenantContextBridge.currentTenantId());
        String stamp = DateTimeFormatter.ofPattern("yyyyMMdd'T'HHmmss'Z'")
                .format(ZonedDateTime.now(ZoneOffset.UTC));
        Path out = Path.of("..", "..", "docs", "sprints", "sprint_21_plugin_direct_db",
                "08_testing", "evidence", "logs",
                "S21-070_" + stamp + "_organization_live_pu_poc.log");
        Files.createDirectories(out.getParent());
        Files.writeString(out, evidence.toString(), StandardCharsets.UTF_8);
    }

    @Test
    void livePuInterleaveAndDenial() {
        UUID idA = inTenant(TENANT_A, () -> insert("ORG_A").id);
        UUID idB = inTenant(TENANT_B, () -> insert("ORG_B").id);
        String pathA = inTenant(TENANT_A, () -> searchPath());
        String pathB = inTenant(TENANT_B, () -> searchPath());
        line("SET_LOCAL pu-org-structure tenantA=" + pathA);
        line("SET_LOCAL pu-org-structure tenantB=" + pathB);
        assertTrue(pathA.contains(SCHEMA_A), pathA);
        assertTrue(pathB.contains(SCHEMA_B), pathB);
        assertNotNull(idA);
        assertNotNull(idB);

        inTenant(TENANT_A, () -> {
            List<OrgBranch> rows = branches.listAll(TENANT_A);
            assertTrue(rows.stream().anyMatch(b -> idA.equals(b.id)));
            assertFalse(rows.stream().anyMatch(b -> idB.equals(b.id)));
            line("entity_interleave tenantA rows=" + rows.size());
            return null;
        });
        inTenant(TENANT_B, () -> {
            List<OrgBranch> rows = branches.listAll(TENANT_B);
            assertTrue(rows.stream().anyMatch(b -> idB.equals(b.id)));
            assertFalse(rows.stream().anyMatch(b -> idA.equals(b.id)));
            line("entity_interleave tenantB rows=" + rows.size());
            return null;
        });

        inTenant(TENANT_A, () -> {
            SQLException denied = assertThrows(SQLException.class, () -> searchPathViaProvider(TENANT_B));
            line("cross_tenant_denial=" + denied.getMessage());
            assertTrue(denied.getMessage().contains("does not match"), denied.getMessage());
            return null;
        });

        String ddl = assertThrows(SQLException.class, () -> {
            try (Connection c = DriverManager.getConnection(URL, "openerp_poc_ro", "poc_only");
                 Statement s = c.createStatement()) {
                s.execute("SET search_path TO \"" + SCHEMA_A + "\"");
                s.execute("CREATE TABLE organization_ddl_probe(id uuid)");
            }
        }).getMessage();
        line("ddl_denial=" + ddl);
        assertTrue(ddl.toLowerCase(java.util.Locale.ROOT).contains("denied"), ddl);
        assertNull(TenantContextBridge.currentTenantId());
        assertEquals(PLUGIN, "org-structure");
    }

    private OrgBranch insert(String code) {
        OrgBranch branch = new OrgBranch();
        branch.id = UUID.randomUUID();
        branch.tenantId = code.endsWith("A") ? TENANT_A : TENANT_B;
        branch.code = code;
        branch.name = code;
        branch.status = "ACTIVE";
        branch.createdAt = Instant.now();
        branch.updatedAt = Instant.now();
        branches.persist(branch);
        return branch;
    }

    private String searchPath() {
        return entityManager.unwrap(Session.class).doReturningWork(connection -> {
            try (Statement statement = connection.createStatement();
                 ResultSet rs = statement.executeQuery("SELECT current_setting('search_path')")) {
                return rs.next() ? rs.getString(1) : "";
            }
        });
    }

    private String searchPathViaProvider(UUID tenant) throws SQLException {
        ConnectionProvider provider = new TenantSchemaConnectionResolver(
                PLUGIN, schemaResolver, dataSource, transactionManager).resolve(tenant.toString());
        Connection connection = provider.getConnection();
        try {
            try (Statement statement = connection.createStatement();
                 ResultSet rs = statement.executeQuery("SELECT current_setting('search_path')")) {
                return rs.next() ? rs.getString(1) : "";
            }
        } finally {
            provider.closeConnection(connection);
        }
    }

    private <T> T inTenant(UUID tenant, java.util.function.Supplier<T> work) {
        return QuarkusTransaction.requiringNew().call(() -> TenantContextBridge.withTenant(tenant, work));
    }

    private void line(String text) {
        evidence.append(text).append('\n');
    }

    private static String readMigration(String file) throws Exception {
        Path p = Path.of("migrations", file);
        if (!Files.exists(p)) {
            p = Path.of("plugins", "organization", "migrations", file);
        }
        return Files.readString(p, StandardCharsets.UTF_8);
    }
}
