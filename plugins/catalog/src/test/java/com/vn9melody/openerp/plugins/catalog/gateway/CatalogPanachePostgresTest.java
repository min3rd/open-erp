package com.vn9melody.openerp.plugins.catalog.gateway;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.vn9melody.openerp.plugin.sdk.runtime.TenantContext;
import com.vn9melody.openerp.plugins.catalog.api.CatalogRelationType;
import com.vn9melody.openerp.plugins.catalog.api.CatalogStatus;
import com.vn9melody.openerp.plugins.catalog.cache.CatalogCache;
import com.vn9melody.openerp.plugins.catalog.model.CatalogItem;
import com.vn9melody.openerp.plugins.catalog.model.CatalogItemEdge;
import com.vn9melody.openerp.plugins.catalog.model.CatalogType;
import com.vn9melody.openerp.plugins.catalog.repository.CatalogSyncInboxRepository;
import com.vn9melody.openerp.plugins.spi.TenantContextBridge;
import com.vn9melody.openerp.plugins.spi.TenantSchemaResolver;
import io.quarkus.hibernate.orm.PersistenceUnit;
import io.quarkus.narayana.jta.QuarkusTransaction;
import io.quarkus.test.junit.QuarkusTest;
import io.quarkus.test.junit.QuarkusTestProfile;
import io.quarkus.test.junit.TestProfile;
import jakarta.inject.Inject;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.Statement;
import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.Supplier;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestInstance;

/**
 * TASK-634 rework: real PostgreSQL proof for the framework Panache data layer
 * of the catalog plugin. The compile-time statement catalogue executes through
 * {@code pu-catalog}'s tenant-aware EntityManager; two tenants are interleaved
 * and each sees only its own schema. No H2, no mock DB, no descriptor string.
 */
@QuarkusTest
@TestProfile(CatalogPanachePostgresTest.Profile.class)
@TestInstance(TestInstance.Lifecycle.PER_CLASS)
class CatalogPanachePostgresTest {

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
    private static final String SCHEMA_A = TenantSchemaResolver.schemaFor(TENANT_A, "catalog");
    private static final String SCHEMA_B = TenantSchemaResolver.schemaFor(TENANT_B, "catalog");

    @Inject
    CatalogGateway gateway;

    @Inject
    @PersistenceUnit("pu-catalog")
    CatalogSyncInboxRepository inbox;

    @BeforeAll
    void provisionSchemas() throws Exception {
        assertEquals("tenant_a5000005_catalog", SCHEMA_A);
        assertEquals("tenant_b6000006_catalog", SCHEMA_B);
        try (Connection c = DriverManager.getConnection(URL, USER, PASSWORD);
             Statement s = c.createStatement()) {
            for (String schema : List.of(SCHEMA_A, SCHEMA_B)) {
                s.execute("DROP SCHEMA IF EXISTS \"" + schema + "\" CASCADE");
                s.execute("CREATE SCHEMA \"" + schema + "\"");
                s.execute("SET search_path TO \"" + schema + "\"");
                for (String file : List.of(
                        "V1.0.0__initial_schema.sql", "V1.0.1__type_relations.sql",
                        "V1.1.0__type_clone_sync.sql", "V1.1.1__catalog_cross_plugin_write_inbox.sql",
                        "V1.1.2__catalog_inbox_system_columns.sql", "V1.2.0__catalog_sync_inbox.sql")) {
                    s.execute(readMigration(file));
                }
                s.execute("RESET search_path");
            }
        }
    }

    @AfterAll
    void dropSchemas() throws Exception {
        try (Connection c = DriverManager.getConnection(URL, USER, PASSWORD);
             Statement s = c.createStatement()) {
            s.execute("DROP SCHEMA IF EXISTS \"" + SCHEMA_A + "\" CASCADE");
            s.execute("DROP SCHEMA IF EXISTS \"" + SCHEMA_B + "\" CASCADE");
        }
    }

    @BeforeEach
    void resetState() throws Exception {
        gateway.setCache(new CatalogCache());
        gateway.setObjectMapper(new ObjectMapper());
        try (Connection c = DriverManager.getConnection(URL, USER, PASSWORD);
             Statement s = c.createStatement()) {
            for (String schema : List.of(SCHEMA_A, SCHEMA_B)) {
                s.execute("DELETE FROM \"" + schema + "\".plg_catalog_catalog_sync_inbox");
                s.execute("DELETE FROM \"" + schema + "\".plg_catalog_cross_plugin_inbox");
                s.execute("DELETE FROM \"" + schema + "\".catalog_item_edges");
                s.execute("DELETE FROM \"" + schema + "\".catalog_items");
                s.execute("DELETE FROM \"" + schema + "\".catalog_type_grants");
                s.execute("DELETE FROM \"" + schema + "\".catalog_type_relations WHERE tenant_id IS NOT NULL");
                s.execute("DELETE FROM \"" + schema + "\".catalog_types WHERE tenant_id IS NOT NULL");
            }
        }
    }

    @Test
    void panacheCrudTreeAndPageThrough() {
        inTenant(TENANT_A, () -> {
            Instant now = Instant.now();
            assertEquals(5, gateway.systemTypesFresh().size());
            assertNotNull(gateway.visibleTypeByCode(TENANT_A, "PROVINCE"));

            Map<String, Object> typeParams = new LinkedHashMap<>();
            typeParams.put("code", "CUSTOM_DEPT");
            typeParams.put("name_key", "CATALOG_TYPE_CUSTOM_DEPT");
            typeParams.put("hierarchy_mode", "TREE");
            typeParams.put("allowed_relations", List.of("HIERARCHY"));
            typeParams.put("attributes_schema", "{\"type\":\"object\"}");
            typeParams.put("status", "ACTIVE");
            CatalogType customType = gateway.insertType(TENANT_A, typeParams, false);
            assertNotNull(customType.id);
            assertEquals(TENANT_A, customType.tenantId);

            typeParams.put("id", customType.id);
            typeParams.put("name_key", "CATALOG_TYPE_CUSTOM_DEPT_V2");
            typeParams.put("updated_at", now);
            CatalogType updated = gateway.updateType(TENANT_A, typeParams, false);
            assertEquals("CATALOG_TYPE_CUSTOM_DEPT_V2", updated.nameKey);
            assertEquals(6, gateway.visibleTypes(TENANT_A).size());

            CatalogItem root = gateway.insertItem(TENANT_A, buildItem(customType.id, "ROOT", "Root Unit", 1, now), false);
            CatalogItem child = gateway.insertItem(TENANT_A, buildItem(customType.id, "C1", "Child One", 2, now), false);
            CatalogItemEdge edge = new CatalogItemEdge();
            edge.parentItemId = root.id;
            edge.childItemId = child.id;
            edge.relationType = CatalogRelationType.HIERARCHY;
            edge.sortOrder = 1;
            edge.status = CatalogStatus.ACTIVE;
            edge.validFrom = now.plusSeconds(1);
            edge.createdAt = now.plusSeconds(1);
            assertNotNull(gateway.insertEdge(TENANT_A, edge, false).id);

            Instant at = now.plusSeconds(2);
            assertEquals(1, gateway.descendants(TENANT_A, root.id, at, 10).size());
            assertEquals(2L, gateway.adminPage(TENANT_A, customType.id, at, null, null, null, null,
                    0, 2, "code", "asc").total());

            // pageThrough: more than one 500-row page must all be returned.
            for (int i = 0; i < 12; i++) {
                gateway.insertItem(TENANT_A, buildItem(customType.id, "BULK-" + i, "Bulk " + i, i + 10, now), false);
            }
            assertEquals(14, gateway.exportItems(TENANT_A, customType.id, at, null, null, null, null).size());
            return null;
        });
    }

    @Test
    void twoTenantSchemaIsolation() {
        UUID onlyA = inTenant(TENANT_A, () -> {
            Map<String, Object> params = new LinkedHashMap<>();
            params.put("code", "ONLY_A");
            params.put("name_key", "ONLY_A");
            params.put("hierarchy_mode", "TREE");
            params.put("allowed_relations", List.of("HIERARCHY"));
            params.put("status", "ACTIVE");
            return gateway.insertType(TENANT_A, params, false).id;
        });
        inTenant(TENANT_B, () -> {
            assertFalse(gateway.visibleTypes(TENANT_B).stream().anyMatch(t -> onlyA.equals(t.id)));
            assertFalse(gateway.visibleTypes(TENANT_B).stream().anyMatch(t -> "ONLY_A".equals(t.code)));
            return null;
        });
        inTenant(TENANT_A, () -> {
            assertTrue(gateway.visibleTypes(TENANT_A).stream().anyMatch(t -> onlyA.equals(t.id)));
            return null;
        });
    }

    @Test
    void catalogSyncInboxIdempotent() {
        inTenant(TENANT_A, () -> {
            UUID eventId = UUID.randomUUID();
            String version = "snapshot-v1";
            assertFalse(inbox.alreadyApplied(TENANT_A, eventId));
            assertFalse(inbox.versionApplied(TENANT_A, version));
            assertEquals(1, inbox.record(TENANT_A, eventId, "CATALOG_SNAPSHOT_PUBLISHED", version, "{}").size());
            assertTrue(inbox.alreadyApplied(TENANT_A, eventId));
            assertTrue(inbox.versionApplied(TENANT_A, version));
            assertEquals(0, inbox.record(TENANT_A, eventId, "CATALOG_SNAPSHOT_PUBLISHED", version, "{}").size());
            return null;
        });
    }

    private <T> T inTenant(UUID tenant, Supplier<T> work) {
        gateway.setTenantContext(new MutableTenantContext(tenant));
        return QuarkusTransaction.requiringNew().call(
                () -> TenantContextBridge.withTenant(tenant, work));
    }

    private static CatalogItem buildItem(UUID typeId, String code, String name, int order, Instant now) {
        CatalogItem item = new CatalogItem();
        item.typeId = typeId;
        item.versionGroupId = UUID.randomUUID();
        item.version = 1;
        item.code = code;
        item.name = name;
        item.sortOrder = order;
        item.status = CatalogStatus.ACTIVE;
        item.validFrom = now;
        item.createdAt = now;
        item.updatedAt = now;
        return item;
    }

    private static String readMigration(String file) throws Exception {
        Path p = Path.of("migrations", file);
        if (!Files.exists(p)) {
            p = Path.of("plugins", "catalog", "migrations", file);
        }
        return Files.readString(p, StandardCharsets.UTF_8);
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
}
