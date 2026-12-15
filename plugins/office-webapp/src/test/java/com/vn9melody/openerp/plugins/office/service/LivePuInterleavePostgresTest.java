package com.vn9melody.openerp.plugins.office.service;

import com.vn9melody.openerp.plugins.office.data.PluginQueryResult;
import com.vn9melody.openerp.plugins.office.data.TypedQueryExecutor;
import com.vn9melody.openerp.plugins.office.data.TypedStatement;
import com.vn9melody.openerp.plugins.spi.TenantContextBridge;
import com.vn9melody.openerp.plugins.spi.TenantSchemaConnectionProvider;
import com.vn9melody.openerp.plugins.spi.TenantSchemaResolver;
import io.quarkus.test.junit.QuarkusTest;
import jakarta.inject.Inject;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.Assumptions;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestInstance;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * V-S21-98/99 live persistence-unit proof for tranche C (office-webapp).
 *
 * <p>Two authenticated tenants are interleaved on the real {@code pu-office-webapp}
 * EntityManager. Tenant routing goes through {@link TenantContextBridge#withTenant}
 * and the SPI connection provider's {@code SET LOCAL search_path}, which is
 * transaction-scoped and restored in {@code finally}. Reads/writes are typed JPQL
 * and managed-entity operations through {@link TypedQueryExecutor}; cross-tenant
 * reads return empty and DDL is impossible through the typed statement layer.</p>
 */
@QuarkusTest
@TestInstance(TestInstance.Lifecycle.PER_CLASS)
class LivePuInterleavePostgresTest {

    private static final String HOST = env("OPENERP_PG_HOST", "localhost");
    private static final String PORT = env("OPENERP_PG_PORT", "5432");
    private static final String ADMIN_DB = env("OPENERP_PG_ADMIN_DB", "openerp_test_s21pc");
    private static final String USER = env("OPENERP_PG_USER", "openerp");
    private static final String PASSWORD = env("OPENERP_PG_PASSWORD", "openerp_dev_password");

    @Inject
    TypedQueryExecutor executor;

    private final UUID tenantA = UUID.fromString("a1000000-0000-4000-8000-000000000001");
    private final UUID tenantB = UUID.fromString("b2000000-0000-4000-8000-000000000002");
    private String schemaA;
    private String schemaB;

    @BeforeAll
    void provision() throws Exception {
        Class.forName("org.postgresql.Driver");
        schemaA = TenantSchemaResolver.schemaFor(tenantA, "office-webapp");
        schemaB = TenantSchemaResolver.schemaFor(tenantB, "office-webapp");
        try (Connection c = DriverManager.getConnection(jdbc(ADMIN_DB), USER, PASSWORD);
             Statement st = c.createStatement()) {
            for (String schema : List.of(schemaA, schemaB)) {
                st.execute("DROP SCHEMA IF EXISTS \"" + schema + "\" CASCADE");
                st.execute("CREATE SCHEMA \"" + schema + "\"");
                st.execute("SET search_path TO \"" + schema + "\"");
                st.execute("CREATE TABLE plg_office_documents ("
                        + "id UUID PRIMARY KEY DEFAULT gen_random_uuid(), tenant_id UUID NOT NULL,"
                        + "title VARCHAR(255) NOT NULL, original_filename VARCHAR(255) NOT NULL,"
                        + "file_extension VARCHAR(16) NOT NULL, doc_type VARCHAR(24) NOT NULL,"
                        + "mime_type VARCHAR(128) NOT NULL DEFAULT 'application/octet-stream',"
                        + "size_bytes BIGINT NOT NULL DEFAULT 0, storage_key VARCHAR(512) NOT NULL DEFAULT '',"
                        + "checksum_sha256 VARCHAR(64) NOT NULL DEFAULT '', current_version INTEGER NOT NULL DEFAULT 1,"
                        + "status VARCHAR(24) NOT NULL DEFAULT 'ACTIVE', created_by UUID NOT NULL,"
                        + "updated_by UUID NOT NULL, created_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT NOW(),"
                        + "updated_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT NOW(), deleted_at TIMESTAMP WITH TIME ZONE)");
                st.execute("RESET search_path");
            }
        } catch (SQLException unavailable) {
            Assumptions.abort("PostgreSQL 16 unavailable: " + unavailable.getMessage());
        }
        System.out.println("[S21-072] PU=pu-office-webapp schemaA=" + schemaA + " schemaB=" + schemaB);
        System.out.println("[S21-072] provider search_path=" + TenantSchemaConnectionProvider.searchPathStatement(schemaA));
    }

    @AfterAll
    void tearDown() throws Exception {
        try (Connection c = DriverManager.getConnection(jdbc(ADMIN_DB), USER, PASSWORD);
             Statement st = c.createStatement()) {
            st.execute("DROP SCHEMA IF EXISTS \"" + schemaA + "\" CASCADE");
            st.execute("DROP SCHEMA IF EXISTS \"" + schemaB + "\" CASCADE");
        } catch (SQLException ignored) {
            // best effort
        }
        TenantContextBridge.clear();
    }

    @Test
    void twoTenantsInterleaveOnRealPersistenceUnit() {
        UUID docA = UUID.randomUUID();
        UUID docB = UUID.randomUUID();

        // A insert -> B insert -> A read -> B read: same PU, different bound tenant.
        write(tenantA, insert(docA, tenantA, "tenant-A-doc"));
        write(tenantB, insert(docB, tenantB, "tenant-B-doc"));

        PluginQueryResult aRead = read(tenantA, "SELECT t FROM OfficeDocumentsEntity t WHERE t.tenantId = :tid AND t.id = :id",
                Map.of("tid", tenantA, "id", docA));
        PluginQueryResult bRead = read(tenantB, "SELECT t FROM OfficeDocumentsEntity t WHERE t.tenantId = :tid AND t.id = :id",
                Map.of("tid", tenantB, "id", docB));
        assertEquals(1, aRead.rows().size(), "tenant A sees its own typed-entity row");
        assertEquals(1, bRead.rows().size(), "tenant B sees its own typed-entity row");
        assertEquals("tenant-A-doc", aRead.first().get("title"));
        assertEquals("tenant-B-doc", bRead.first().get("title"));

        // Cross-tenant read: B's search_path cannot see A's row.
        PluginQueryResult cross = read(tenantB, "SELECT t FROM OfficeDocumentsEntity t WHERE t.tenantId = :tid AND t.id = :id",
                Map.of("tid", tenantA, "id", docA));
        assertEquals(0, cross.rows().size(), "cross-tenant read is fail-closed");

        // DDL is impossible through the typed statement layer: JPQL has no DDL.
        assertThrows(RuntimeException.class, () -> read(tenantA,
                "CREATE TABLE plg_attacker (id uuid)", Map.of()),
                "typed JPQL layer denies DDL");
        assertTrue(TenantContextBridge.currentTenantId() == null,
                "withTenant restores the previous (unbound) context in finally");
        System.out.println("[S21-072] PASS interleave 2 tenants x pu-office-webapp; "
                + "cross-tenant=0; DDL denied; context restored");
    }

    private PluginQueryResult write(UUID tenant, TypedStatement statement) {
        return TenantContextBridge.withTenant(tenant, () -> executor.execute(tenant, statement));
    }

    private PluginQueryResult read(UUID tenant, String jpql, Map<String, Object> params) {
        return TenantContextBridge.withTenant(tenant, () -> executor.execute(tenant, TypedStatement.read(jpql, params)));
    }

    private static TypedStatement insert(UUID id, UUID tenant, String title) {
        Instant now = Instant.now();
        Map<String, Object> fields = new LinkedHashMap<>();
        fields.put("id", id);
        fields.put("tenantId", tenant);
        fields.put("title", title);
        fields.put("originalFilename", title + ".docx");
        fields.put("fileExtension", "docx");
        fields.put("docType", "WORD");
        fields.put("mimeType", "application/vnd.openxmlformats-officedocument.wordprocessingml.document");
        fields.put("sizeBytes", 0L);
        fields.put("storageKey", "");
        fields.put("checksumSha256", "");
        fields.put("currentVersion", 1);
        fields.put("status", "ACTIVE");
        fields.put("createdBy", UUID.randomUUID());
        fields.put("updatedBy", UUID.randomUUID());
        fields.put("createdAt", now);
        fields.put("updatedAt", now);
        return TypedStatement.insert(com.vn9melody.openerp.plugins.office.entity.OfficeDocumentsEntity.class, fields);
    }

    private static String jdbc(String db) {
        return "jdbc:postgresql://" + HOST + ":" + PORT + "/" + db;
    }

    private static String env(String key, String fallback) {
        String value = System.getenv(key);
        return value == null || value.isBlank() ? fallback : value.trim();
    }
}
