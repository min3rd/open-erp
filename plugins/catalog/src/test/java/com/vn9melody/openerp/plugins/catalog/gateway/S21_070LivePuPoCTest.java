package com.vn9melody.openerp.plugins.catalog.gateway;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.vn9melody.openerp.plugin.sdk.runtime.TenantContext;
import com.vn9melody.openerp.plugins.catalog.api.CatalogStatus;
import com.vn9melody.openerp.plugins.catalog.cache.CatalogCache;
import com.vn9melody.openerp.plugins.catalog.model.CatalogType;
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
import java.time.ZonedDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.hibernate.Session;
import org.hibernate.engine.jdbc.connections.spi.ConnectionProvider;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestInstance;

/**
 * V-S21-98/99 live persistence-unit proof (HANDOFF-S21-070, tranche A).
 *
 * <p>Exercises the real {@code pu-catalog} EntityManager through
 * {@code TenantContextBridge.withTenant} inside a JTA transaction, interleaves
 * two authenticated tenants and two plugin keys through the same connection
 * provider the PUs use, and proves cross-tenant and DDL denial. The evidence
 * log is written to {@code 08_testing/evidence/logs/S21-070_*}.</p>
 */
@QuarkusTest
@TestProfile(S21_070LivePuPoCTest.Profile.class)
@TestInstance(TestInstance.Lifecycle.PER_CLASS)
class S21_070LivePuPoCTest {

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
                "quarkus.hibernate-orm.\"pu-catalog\".schema-management.strategy", "none"
            );
        }
    }

    private static final String URL = "jdbc:postgresql://localhost:5432/openerp_test_s21pa";
    private static final String USER = "openerp";
    private static final String PASSWORD = "openerp_dev_password";
    private static final UUID TENANT_A = UUID.fromString("a5000005-0000-4000-8000-000000000005");
    private static final UUID TENANT_B = UUID.fromString("b6000006-0000-4000-8000-000000000006");
    private static final String CATALOG_A = TenantSchemaResolver.schemaFor(TENANT_A, "catalog");
    private static final String CATALOG_B = TenantSchemaResolver.schemaFor(TENANT_B, "catalog");
    private static final String ORG_A = TenantSchemaResolver.schemaFor(TENANT_A, "org-structure");
    private static final String ORG_B = TenantSchemaResolver.schemaFor(TENANT_B, "org-structure");

    @Inject
    @PersistenceUnit("pu-catalog")
    EntityManager entityManager;

    @Inject
    CatalogGateway gateway;

    @Inject
    TenantSchemaResolver schemaResolver;

    @Inject
    AgroalDataSource dataSource;

    @Inject
    TransactionManager transactionManager;

    private final StringBuilder evidence = new StringBuilder();

    @BeforeAll
    void provision() throws Exception {
        gateway.setCache(new CatalogCache());
        try (Connection c = DriverManager.getConnection(URL, USER, PASSWORD);
             Statement s = c.createStatement()) {
            for (String schema : List.of(CATALOG_A, CATALOG_B, ORG_A, ORG_B)) {
                s.execute("DROP SCHEMA IF EXISTS \"" + schema + "\" CASCADE");
                s.execute("CREATE SCHEMA \"" + schema + "\"");
            }
            for (String schema : List.of(CATALOG_A, CATALOG_B)) {
                s.execute("SET search_path TO \"" + schema + "\"");
                for (String file : List.of(
                        "V1.0.0__initial_schema.sql", "V1.0.1__type_relations.sql",
                        "V1.1.0__type_clone_sync.sql", "V1.1.1__catalog_cross_plugin_write_inbox.sql",
                        "V1.1.2__catalog_inbox_system_columns.sql", "V1.2.0__catalog_sync_inbox.sql")) {
                    s.execute(readMigration(file));
                }
                s.execute("RESET search_path");
            }
            for (String schema : List.of(ORG_A, ORG_B)) {
                s.execute("CREATE TABLE \"" + schema + "\".poc_marker(id uuid primary key, note text)");
            }
            s.execute("DO $$ BEGIN IF NOT EXISTS (SELECT 1 FROM pg_roles WHERE rolname='openerp_poc_ro') "
                    + "THEN CREATE ROLE openerp_poc_ro LOGIN PASSWORD 'poc_only'; END IF; END $$");
            for (String schema : List.of(CATALOG_A, CATALOG_B, ORG_A, ORG_B)) {
                s.execute("GRANT USAGE ON SCHEMA \"" + schema + "\" TO openerp_poc_ro");
            }
        }
        TenantContextBridge.clear();
        line("provision schemas=" + List.of(CATALOG_A, CATALOG_B, ORG_A, ORG_B));
    }

    @AfterAll
    void writeEvidence() throws Exception {
        TenantContextBridge.clear();
        line("tenant_context_after_finally=" + TenantContextBridge.currentTenantId());
        String stamp = DateTimeFormatter.ofPattern("yyyyMMdd'T'HHmmss'Z'")
                .format(ZonedDateTime.now(java.time.ZoneOffset.UTC));
        Path out = evidencePath(stamp);
        Files.createDirectories(out.getParent());
        Files.writeString(out, evidence.toString(), StandardCharsets.UTF_8);
    }

    @Test
    void livePuInterleaveAndDenial() throws Exception {
        String aPath = inTenant(TENANT_A, () -> searchPath(entityManager));
        String bPath = inTenant(TENANT_B, () -> searchPath(entityManager));
        line("SET_LOCAL pu-catalog tenantA=" + aPath);
        line("SET_LOCAL pu-catalog tenantB=" + bPath);
        assertTrue(aPath.contains(CATALOG_A), aPath);
        assertTrue(bPath.contains(CATALOG_B), bPath);

        UUID idA = inTenant(TENANT_A, () -> insertType("POC_A"));
        UUID idB = inTenant(TENANT_B, () -> insertType("POC_B"));
        assertNotNull(idA);
        assertNotNull(idB);
        assertFalse(idA.equals(idB));

        // 2 tenants x 2 plugin keys interleaved through the real PU connection provider.
        for (UUID tenant : List.of(TENANT_A, TENANT_B, TENANT_A, TENANT_B)) {
            for (String plugin : List.of("catalog", "org-structure")) {
                String observed = inTenant(tenant, () -> {
                    try {
                        return providerSearchPath(plugin, tenant);
                    } catch (Exception e) {
                        throw new IllegalStateException(e);
                    }
                });
                String expected = TenantSchemaResolver.schemaFor(tenant, plugin);
                line("interleave plugin=" + plugin + " tenant=" + tenant + " search_path=" + observed);
                assertTrue(observed.contains(expected), observed);
            }
        }

        // Cross-tenant denial: a provider pinned to B refuses work authenticated as A.
        inTenant(TENANT_A, () -> {
            SQLException denied = assertThrows(SQLException.class, () -> providerSearchPath("catalog", TENANT_B));
            line("cross_tenant_denial=" + denied.getMessage());
            assertTrue(denied.getMessage().contains("does not match"), denied.getMessage());
            return null;
        });

        // Scoped entity reads see only the owning tenant's row.
        inTenant(TENANT_A, () -> {
            assertTrue(gateway.visibleTypes(TENANT_A).stream().anyMatch(t -> idA.equals(t.id)));
            assertFalse(gateway.visibleTypes(TENANT_A).stream().anyMatch(t -> idB.equals(t.id)));
            return null;
        });
        inTenant(TENANT_B, () -> {
            assertTrue(gateway.visibleTypes(TENANT_B).stream().anyMatch(t -> idB.equals(t.id)));
            assertFalse(gateway.visibleTypes(TENANT_B).stream().anyMatch(t -> idA.equals(t.id)));
            return null;
        });
        line("entity_read_interleave=PASS");

        // DDL denial with the restricted plugin credential (no CREATE privilege).
        String ddl = assertThrows(SQLException.class, () -> {
            try (Connection c = DriverManager.getConnection(URL, "openerp_poc_ro", "poc_only");
                 Statement s = c.createStatement()) {
                s.execute("SET search_path TO \"" + CATALOG_A + "\"");
                s.execute("CREATE TABLE ddl_denied_probe(id uuid)");
            }
        }).getMessage();
        line("ddl_denial=" + ddl);
        assertTrue(ddl.toLowerCase(java.util.Locale.ROOT).contains("denied"), ddl);

        // SET LOCAL is transaction-scoped: a fresh connection sees the default path.
        try (Connection c = DriverManager.getConnection(URL, USER, PASSWORD);
             Statement s = c.createStatement();
             ResultSet rs = s.executeQuery("SELECT current_setting('search_path')")) {
            assertTrue(rs.next());
            String after = rs.getString(1);
            line("search_path_after_commit=" + after);
            assertFalse(after.contains(CATALOG_A), after);
            assertFalse(after.contains(CATALOG_B), after);
        }
        assertNull(TenantContextBridge.currentTenantId());
    }

    private UUID insertType(String code) {
        Map<String, Object> params = new LinkedHashMap<>();
        params.put("code", code);
        params.put("name_key", "POC_" + code);
        params.put("hierarchy_mode", "TREE");
        params.put("allowed_relations", List.of("HIERARCHY"));
        params.put("status", CatalogStatus.ACTIVE.name());
        params.put("created_at", Instant.now());
        params.put("updated_at", Instant.now());
        CatalogType type = gateway.insertType(null, params, false);
        return type.id;
    }

    private String searchPath(EntityManager em) {
        return em.unwrap(Session.class).doReturningWork(connection -> {
            try (Statement statement = connection.createStatement();
                 ResultSet rs = statement.executeQuery("SELECT current_setting('search_path')")) {
                return rs.next() ? rs.getString(1) : "";
            }
        });
    }

    private String providerSearchPath(String plugin, UUID tenant) throws Exception {
        ConnectionProvider provider = new TenantSchemaConnectionResolver(
                plugin, schemaResolver, dataSource, transactionManager).resolve(tenant.toString());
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
        gateway.setTenantContext(new MutableTenantContext(tenant));
        return QuarkusTransaction.requiringNew().call(() -> TenantContextBridge.withTenant(tenant, work));
    }

    private static final class MutableTenantContext extends TenantContext {
        private final UUID tenantId;

        MutableTenantContext(UUID tenantId) {
            this.tenantId = tenantId;
        }

        @Override
        public UUID tenantId() {
            return tenantId;
        }
    }

    private void line(String text) {
        evidence.append(text).append('\n');
    }

    private static Path evidencePath(String stamp) {
        List<Path> candidates = new ArrayList<>();
        candidates.add(Path.of("..", "..", "docs", "sprints", "sprint_21_plugin_direct_db",
                "08_testing", "evidence", "logs", "S21-070_" + stamp + "_catalog_live_pu_poc.log"));
        candidates.add(Path.of("docs", "sprints", "sprint_21_plugin_direct_db",
                "08_testing", "evidence", "logs", "S21-070_" + stamp + "_catalog_live_pu_poc.log"));
        for (Path candidate : candidates) {
            if (Files.exists(candidate.getParent())) {
                return candidate;
            }
        }
        return candidates.get(0);
    }

    private static String readMigration(String file) throws Exception {
        Path p = Path.of("migrations", file);
        if (!Files.exists(p)) {
            p = Path.of("plugins", "catalog", "migrations", file);
        }
        return Files.readString(p, StandardCharsets.UTF_8);
    }
}
