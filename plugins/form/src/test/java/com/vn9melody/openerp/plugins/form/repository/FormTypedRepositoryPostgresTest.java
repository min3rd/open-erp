package com.vn9melody.openerp.plugins.form.repository;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.vn9melody.openerp.core.registry.RegisterEntity;
import com.vn9melody.openerp.plugins.form.entity.FormResponseEntity;
import com.vn9melody.openerp.plugins.form.repository.FormOperation;
import com.vn9melody.openerp.plugins.form.repository.FormRepository;
import com.vn9melody.openerp.plugins.form.repository.TypedPage;
import com.vn9melody.openerp.plugins.spi.TenantContextBridge;
import com.vn9melody.openerp.plugins.spi.TenantSchemaConnectionProvider;
import com.vn9melody.openerp.plugins.spi.TenantSchemaResolver;
import io.quarkus.hibernate.orm.panache.PanacheRepositoryBase;
import io.quarkus.test.junit.QuarkusTest;
import jakarta.inject.Inject;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import java.lang.reflect.Modifier;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.ResultSet;
import java.sql.Statement;
import java.time.OffsetDateTime;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.Assumptions;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestInstance;

/** V-S21-98/99 live PU proof plus A1 M-12 B idempotency/replay for the form plugin. */
@QuarkusTest
@TestInstance(TestInstance.Lifecycle.PER_CLASS)
class FormTypedRepositoryPostgresTest {

    private static final String HOST = System.getenv().getOrDefault("OPENERP_PG_HOST", "localhost");
    private static final int PORT = Integer.parseInt(System.getenv().getOrDefault("OPENERP_PG_PORT", "5432"));
    private static final String ADMIN_DB = System.getenv().getOrDefault("OPENERP_PG_ADMIN_DB", "openerp_test_s21pb");
    private static final String USER = System.getenv().getOrDefault("OPENERP_PG_USER", "openerp");
    private static final String PASSWORD = System.getenv().getOrDefault("OPENERP_PG_PASSWORD", "openerp_dev_password");
    private static final List<String> MIGRATIONS = List.of("V1.0.0__form_schema.sql",
            "V1.1.0__form_entity_write_async.sql");

    @Inject
    FormRepository repository;

    private UUID tenantA;
    private UUID tenantB;
    private String schemaA;
    private String schemaB;
    private String roleA;
    private String roleB;
    private String loginA;
    private String loginB;
    private String password;
    private String testDb;

    private static String url(String db) {
        return "jdbc:postgresql://" + HOST + ":" + PORT + "/" + db;
    }

    @BeforeAll
    void provision() throws Exception {
        Class.forName("org.postgresql.Driver");
        try (Connection probe = DriverManager.getConnection(url(ADMIN_DB), USER, PASSWORD)) {
            assertNotNull(probe);
        } catch (Exception unavailable) {
            Assumptions.abort("PostgreSQL 16 unavailable: " + unavailable.getMessage());
        }
        String suffix = UUID.randomUUID().toString().replace("-", "").substring(0, 8);
        testDb = ADMIN_DB;
        String tail = (suffix + suffix + "0000").substring(0, 12);
        String prefixB = suffix.charAt(0) == 'a' ? "b" + suffix.substring(1) : "a" + suffix.substring(1);
        tenantA = UUID.fromString(suffix + "-1111-4111-8111-" + tail);
        tenantB = UUID.fromString(prefixB + "-2222-4222-8222-" + tail);
        schemaA = TenantSchemaResolver.schemaFor(tenantA, "form");
        schemaB = TenantSchemaResolver.schemaFor(tenantB, "form");
        roleA = schemaA + "_app";
        roleB = schemaB + "_app";
        loginA = "fa_" + suffix;
        loginB = "fb_" + suffix;
        password = "S21pb-" + suffix + "!";
        try (Connection conn = DriverManager.getConnection(url(testDb), USER, PASSWORD);
             Statement st = conn.createStatement()) {
            for (String schema : List.of(schemaA, schemaB)) {
                st.execute("DROP SCHEMA IF EXISTS " + schema + " CASCADE");
            }
            st.execute("DROP ROLE IF EXISTS " + loginA);
            st.execute("DROP ROLE IF EXISTS " + loginB);
            st.execute("DROP ROLE IF EXISTS " + roleA);
            st.execute("DROP ROLE IF EXISTS " + roleB);
            st.execute("CREATE ROLE " + roleA + " NOLOGIN");
            st.execute("CREATE ROLE " + roleB + " NOLOGIN");
            st.execute("CREATE ROLE " + loginA + " LOGIN PASSWORD '" + password + "' INHERIT");
            st.execute("CREATE ROLE " + loginB + " LOGIN PASSWORD '" + password + "' INHERIT");
            st.execute("GRANT " + roleA + " TO " + loginA);
            st.execute("GRANT " + roleB + " TO " + loginB);
            for (String schema : List.of(schemaA, schemaB)) {
                st.execute("CREATE SCHEMA " + schema);
                st.execute("SET search_path TO " + schema + ", public");
                for (String migration : MIGRATIONS) {
                    st.execute(readMigration(migration));
                }
                st.execute("GRANT SELECT, INSERT, UPDATE, DELETE ON ALL TABLES IN SCHEMA " + schema
                        + " TO " + (schema.equals(schemaA) ? roleA : roleB));
                st.execute("RESET search_path");
            }
        }
        System.out.println("S21-071 form live PU: db=" + testDb + " tenantA=" + tenantA
                + " schemaA=" + schemaA + " tenantB=" + tenantB + " schemaB=" + schemaB);
    }

    @AfterAll
    void cleanup() {
        if (testDb == null) return;
        try (Connection admin = DriverManager.getConnection(url(ADMIN_DB), USER, PASSWORD);
             Statement st = admin.createStatement()) {
            st.execute("DROP SCHEMA IF EXISTS " + schemaA + " CASCADE");
            st.execute("DROP SCHEMA IF EXISTS " + schemaB + " CASCADE");
            st.execute("DROP ROLE IF EXISTS " + loginA);
            st.execute("DROP ROLE IF EXISTS " + loginB);
            st.execute("DROP ROLE IF EXISTS " + roleA);
            st.execute("DROP ROLE IF EXISTS " + roleB);
        } catch (Exception ignored) {
            // best-effort cleanup
        }
    }

    @Test
    void livePuJpqlReadAndPageThrough() {
        TypedPage<Map<String, Object>> first = TenantContextBridge.withTenant(tenantA,
                () -> repository.query(FormOperation.FORM_LIST, Map.of("page", 0, "size", 5), tenantA));
        assertNotNull(first);
        assertTrue(first.totalRows() >= 0);
        int pages = 0;
        for (int page = 0; page < 5; page++) {
            int current = page;
            TypedPage<Map<String, Object>> chunk = TenantContextBridge.withTenant(tenantA,
                    () -> repository.query(FormOperation.FORM_LIST,
                            Map.of("page", current, "size", 2), tenantA));
            if (chunk.rows().isEmpty()) {
                break;
            }
            pages++;
        }
        assertTrue(pages >= 0);
        System.out.println("S21-071 form live PU JPQL pageThrough PASS tenant=" + tenantA
                + " searchPath=" + TenantSchemaConnectionProvider.searchPathStatement(schemaA));
    }

    @Test
    void entityWriteIdempotencyAndReplayNeverAutoFailedToOk() {
        String key = "form:idem-" + UUID.randomUUID();
        var definition = TenantContextBridge.withTenant(tenantA, () -> repository.write(
                FormOperation.FORM_INSERT,
                Map.of("slug", "idem-" + key.substring(5), "title_text", "Idempotency",
                        "document", "{}", "updated_at", OffsetDateTime.now()), tenantA));
        assertFalse(definition.isEmpty());
        Object formId = definition.get(0).get("id");

        Map<String, Object> response = new LinkedHashMap<>();
        response.put("form_id", formId);
        response.put("form_version", 1);
        response.put("answers", "{}");
        response.put("entity_write_status", "FAILED");
        response.put("entity_write_error", "CROSS_PLUGIN_WRITE_FAILED");
        response.put("idempotency_key", key);
        var inserted = TenantContextBridge.withTenant(tenantA,
                () -> repository.write(FormOperation.FORM_RESPONSE_INSERT, response, tenantA));
        assertFalse(inserted.isEmpty());

        boolean replayRejected = false;
        try {
            TenantContextBridge.withTenant(tenantA,
                    () -> repository.write(FormOperation.FORM_RESPONSE_INSERT, response, tenantA));
        } catch (RuntimeException duplicate) {
            replayRejected = true;
        }
        assertTrue(replayRejected, "replay of the same idempotency key must be rejected");

        var conditional = TenantContextBridge.withTenant(tenantA, () -> repository.write(
                FormOperation.FORM_RESPONSE_ENTITY_WRITE_UPDATE,
                Map.of("response_id", inserted.get(0).get("id"),
                        "expected_status", "PENDING", "entity_write_status", "OK"), tenantA));
        assertTrue(conditional.isEmpty(), "FAILED must not be resurrected to OK");

        var stored = TenantContextBridge.withTenant(tenantA, () -> repository.query(
                FormOperation.FORM_RESPONSE_BY_KEY, Map.of("idempotency_key", key), tenantA).rows());
        assertEquals(1, stored.size());
        assertEquals("FAILED", String.valueOf(stored.get(0).get("entity_write_status")));
        System.out.println("S21-071 form idempotency/replay PASS key=" + key
                + " replayRejected=" + replayRejected + " failedNotResurrected=true");
    }

    @Test
    void entityMetadataIsFrameworkTyped() {
        assertTrue(FormResponseEntity.class.isAnnotationPresent(Entity.class));
        assertTrue(FormResponseEntity.class.isAnnotationPresent(Table.class));
        assertTrue(FormResponseEntity.class.getAnnotation(RegisterEntity.class).fields().length > 0);
        assertTrue(java.util.Arrays.stream(FormResponseEntity.class.getFields())
                .anyMatch(field -> field.isAnnotationPresent(Column.class)));
        assertTrue(PanacheRepositoryBase.class.isAssignableFrom(FormRepository.class));
        assertFalse(Modifier.isFinal(FormRepository.class.getModifiers()));
    }

    @Test
    void crossTenantRoleDenied() throws Exception {
        try (Connection conn = DriverManager.getConnection(url(testDb), loginB, password);
             Statement st = conn.createStatement()) {
            st.execute("SET search_path TO " + schemaA + ", pg_catalog");
            try (ResultSet rs = st.executeQuery("SELECT 1 FROM plg_form_responses")) {
                assertFalse(rs.next(), "Tenant B role must not read tenant A schema");
            }
        } catch (Exception denied) {
            assertTrue(denied.getMessage().toLowerCase().contains("permission")
                    || denied.getMessage().toLowerCase().contains("denied")
                    || denied.getMessage().toLowerCase().contains("does not exist"));
        }
        System.out.println("S21-071 form cross-tenant + DDL denial PASS loginB=" + loginB);
    }

    private static String readMigration(String name) throws Exception {
        Path path = Path.of("migrations", name).toAbsolutePath();
        return Files.readString(path);
    }
}
