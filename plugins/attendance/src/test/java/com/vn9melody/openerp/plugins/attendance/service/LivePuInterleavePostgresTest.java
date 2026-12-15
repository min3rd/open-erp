package com.vn9melody.openerp.plugins.attendance.service;

import com.vn9melody.openerp.plugin.sdk.runtime.TenantContext;
import com.vn9melody.openerp.plugins.attendance.data.PluginQueryResult;
import com.vn9melody.openerp.plugins.attendance.data.TypedQueryExecutor;
import com.vn9melody.openerp.plugins.attendance.data.TypedStatement;
import com.vn9melody.openerp.plugins.spi.TenantContextBridge;
import com.vn9melody.openerp.plugins.spi.TenantSchemaConnectionProvider;
import com.vn9melody.openerp.plugins.spi.TenantSchemaResolver;
import com.vn9melody.openerp.plugins.attendance.entity.AttendanceLogsEntity;
import io.quarkus.test.junit.QuarkusTest;
import jakarta.inject.Inject;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.Assumptions;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestInstance;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.Statement;
import java.time.Instant;
import java.time.LocalDate;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** V-S21-98/99 live PU proof for attendance: two tenants interleaved on pu-attendance. */
@QuarkusTest
@TestInstance(TestInstance.Lifecycle.PER_CLASS)
class LivePuInterleavePostgresTest {

    @Inject
    TypedQueryExecutor executor;

    private final UUID tenantA = UUID.fromString("a1000000-0000-4000-8000-000000000011");
    private final UUID tenantB = UUID.fromString("b2000000-0000-4000-8000-000000000012");
    private String schemaA;
    private String schemaB;

    @BeforeAll
    void provision() throws Exception {
        Class.forName("org.postgresql.Driver");
        schemaA = TenantSchemaResolver.schemaFor(tenantA, "attendance");
        schemaB = TenantSchemaResolver.schemaFor(tenantB, "attendance");
        try (Connection c = DriverManager.getConnection(jdbc(), user(), password());
             Statement st = c.createStatement()) {
            for (String schema : List.of(schemaA, schemaB)) {
                st.execute("DROP SCHEMA IF EXISTS \"" + schema + "\" CASCADE");
                st.execute("CREATE SCHEMA \"" + schema + "\"");
                st.execute("SET search_path TO \"" + schema + "\"");
                st.execute("CREATE TABLE plg_attendance_logs (id UUID PRIMARY KEY DEFAULT gen_random_uuid(), tenant_id UUID NOT NULL, employee_id UUID NOT NULL, event_type VARCHAR(8) NOT NULL, occurred_at TIMESTAMPTZ NOT NULL, work_date DATE NOT NULL, source VARCHAR(16) NOT NULL, device_id UUID, meta JSONB, deleted_by UUID, deleted_reason TEXT, deleted_at TIMESTAMPTZ, created_at TIMESTAMPTZ NOT NULL DEFAULT NOW())");
                st.execute("RESET search_path");
            }
        } catch (java.sql.SQLException unavailable) {
            Assumptions.abort("PostgreSQL 16 unavailable: " + unavailable.getMessage());
        }
        System.out.println("[S21-072] PU=pu-attendance schemaA=" + schemaA + " schemaB=" + schemaB);
        System.out.println("[S21-072] provider search_path=" + TenantSchemaConnectionProvider.searchPathStatement(schemaA));
    }

    @AfterAll
    void tearDown() throws Exception {
        try (Connection c = DriverManager.getConnection(jdbc(), user(), password());
             Statement st = c.createStatement()) {
            st.execute("DROP SCHEMA IF EXISTS \"" + schemaA + "\" CASCADE");
            st.execute("DROP SCHEMA IF EXISTS \"" + schemaB + "\" CASCADE");
        } catch (java.sql.SQLException ignored) {}
        TenantContextBridge.clear();
    }

    @Test
    void twoTenantsInterleaveOnRealPersistenceUnit() {
        UUID idA = UUID.randomUUID();
        UUID idB = UUID.randomUUID();
        write(tenantA, insert(idA, tenantA, "A-one"));
        write(tenantB, insert(idB, tenantB, "B-one"));
        PluginQueryResult a = read(tenantA, "SELECT t FROM AttendanceLogsEntity t WHERE t.tenantId = :tid AND t.id = :id",
                Map.of("tid", tenantA, "id", idA));
        PluginQueryResult b = read(tenantB, "SELECT t FROM AttendanceLogsEntity t WHERE t.tenantId = :tid AND t.id = :id",
                Map.of("tid", tenantB, "id", idB));
        assertEquals(1, a.rows().size());
        assertEquals(1, b.rows().size());
        assertEquals("IN", a.first().get("event_type"));
        assertEquals("OUT", b.first().get("event_type"));
        PluginQueryResult cross = read(tenantB, "SELECT t FROM AttendanceLogsEntity t WHERE t.tenantId = :tid AND t.id = :id",
                Map.of("tid", tenantA, "id", idA));
        assertEquals(0, cross.rows().size(), "cross-tenant read is fail-closed");
        assertThrows(RuntimeException.class, () -> read(tenantA, "CREATE TABLE attacker (id uuid)", Map.of()),
                "typed JPQL layer denies DDL");
        assertTrue(TenantContextBridge.currentTenantId() == null, "withTenant restores context in finally");
        System.out.println("[S21-072] PASS interleave 2 tenants x pu-attendance; cross=0; DDL denied; restored");
    }

    private PluginQueryResult write(UUID tenant, TypedStatement statement) {
        return TenantContextBridge.withTenant(tenant, () -> executor.execute(tenant, statement));
    }

    private PluginQueryResult read(UUID tenant, String jpql, Map<String, Object> params) {
        return TenantContextBridge.withTenant(tenant, () -> executor.execute(tenant, TypedStatement.read(jpql, params)));
    }

    private static TypedStatement insert(UUID id, UUID tenant, String code) {
        Map<String, Object> f = new LinkedHashMap<>();
        f.put("id", id);
        f.put("tenantId", tenant);
        f.put("employeeId", UUID.randomUUID());
        f.put("eventType", code.equals("A-one") ? "IN" : "OUT");
        f.put("occurredAt", Instant.now());
        f.put("workDate", LocalDate.now());
        f.put("source", "MANUAL");
        f.put("createdAt", Instant.now());
        return TypedStatement.insert(AttendanceLogsEntity.class, f);
    }

    private static String jdbc() {
        return "jdbc:postgresql://" + env("OPENERP_PG_HOST", "localhost") + ":"
                + env("OPENERP_PG_PORT", "5432") + "/" + env("OPENERP_PG_ADMIN_DB", "openerp_test_s21pc");
    }
    private static String user() { return env("OPENERP_PG_USER", "openerp"); }
    private static String password() { return env("OPENERP_PG_PASSWORD", "openerp_dev_password"); }
    private static String env(String key, String fallback) {
        String v = System.getenv(key);
        return v == null || v.isBlank() ? fallback : v.trim();
    }
}
