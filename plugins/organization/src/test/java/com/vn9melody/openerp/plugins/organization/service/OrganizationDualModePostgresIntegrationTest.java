package com.vn9melody.openerp.plugins.organization.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.vn9melody.openerp.plugin.sdk.api.ApiException;
import com.vn9melody.openerp.plugin.sdk.data.DirectPluginDataAccess;
import com.vn9melody.openerp.plugin.sdk.data.GatewayPluginDataAccess;
import com.vn9melody.openerp.plugin.sdk.data.PluginDataAccessMode;
import com.vn9melody.openerp.plugin.sdk.data.PluginDataAccessRouter;
import com.vn9melody.openerp.plugin.sdk.data.PluginDataClient;
import com.vn9melody.openerp.plugin.sdk.data.PluginDataSettings;
import com.vn9melody.openerp.plugin.sdk.data.PluginDbClient;
import com.vn9melody.openerp.plugin.sdk.data.PluginDbConnectionDescriptor;
import com.vn9melody.openerp.plugin.sdk.data.PluginDbConnectionManager;
import com.vn9melody.openerp.plugin.sdk.data.PluginDbCredentialProvider;
import com.vn9melody.openerp.plugin.sdk.data.PluginDbCredentialPurpose;
import com.vn9melody.openerp.plugin.sdk.data.PluginDbEndpoint;
import com.vn9melody.openerp.plugin.sdk.data.PluginDbErrorCode;
import com.vn9melody.openerp.plugin.sdk.data.PluginDbLimits;
import com.vn9melody.openerp.plugin.sdk.data.PluginDbSessionSettings;
import com.vn9melody.openerp.plugin.sdk.data.PluginDbSettingsStatus;
import com.vn9melody.openerp.plugin.sdk.data.PluginQueryRegistry;
import com.vn9melody.openerp.plugin.sdk.data.PluginQueryResult;
import com.vn9melody.openerp.plugin.sdk.data.PluginSqlQuery;
import com.vn9melody.openerp.plugin.sdk.data.SecretString;
import com.vn9melody.openerp.plugin.sdk.data.ShadowPluginDataAccess;
import com.vn9melody.openerp.plugin.sdk.runtime.TenantContext;
import com.vn9melody.openerp.plugins.organization.dto.OrganizationDtos.BootstrapResult;
import com.vn9melody.openerp.plugins.organization.dto.OrganizationDtos.BranchAccessRequest;
import com.vn9melody.openerp.plugins.organization.dto.OrganizationDtos.BranchAccessResponse;
import com.vn9melody.openerp.plugins.organization.dto.OrganizationDtos.BranchRequest;
import com.vn9melody.openerp.plugins.organization.dto.OrganizationDtos.BranchResponse;
import com.vn9melody.openerp.plugins.organization.dto.OrganizationDtos.DepartmentRequest;
import com.vn9melody.openerp.plugins.organization.dto.OrganizationDtos.DepartmentResponse;
import com.vn9melody.openerp.plugins.organization.dto.OrganizationDtos.MembershipRequest;
import com.vn9melody.openerp.plugins.organization.dto.OrganizationDtos.MembershipResponse;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.Date;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.ResultSetMetaData;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Timestamp;
import java.time.Instant;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Assumptions;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestInstance;

/**
 * TASK-625 / TASK-626 real PostgreSQL 16 integration test for
 * {@code organization} (Tranche T1): proves DIRECT read/write across all 10 read
 * and 11 write IDs, SHADOW_READ parity (fallback=0, mismatch=0), GATEWAY rollback,
 * and Tenant A/B isolation against real migration {@code V1.0.0__initial_schema.sql}.
 */
@TestInstance(TestInstance.Lifecycle.PER_CLASS)
class OrganizationDualModePostgresIntegrationTest {

    private static final String HOST = env("OPENERP_PG_HOST", "localhost");
    private static final int PORT = Integer.parseInt(env("OPENERP_PG_PORT", "5432"));
    private static final String ADMIN_DB = env("OPENERP_PG_ADMIN_DB", "openerp_dev");
    private static final String ADMIN_USER = env("OPENERP_PG_USER", "openerp");
    private static final String ADMIN_PASSWORD = env("OPENERP_PG_PASSWORD", "openerp_dev_password");
    private static final String PLUGIN_KEY = "org-structure";

    private String suffix;
    private String testDb;
    private UUID tenantA;
    private UUID tenantB;
    private String schemaA;
    private String schemaB;
    private String appRoleA;
    private String appRoleB;
    private String loginRoleA;
    private String loginRoleB;
    private String password;

    private PluginDataSettings settings;
    private MutableTenantContext tenantContext;
    private PluginDbConnectionManager manager;
    private PluginDbClient dbClient;
    private DirectPluginDataAccess direct;
    private RealPostgresGateway gateway;
    private ShadowPluginDataAccess shadow;
    private PluginDataAccessRouter router;
    private OrganizationService service;

    @BeforeAll
    void provision() throws Exception {
        Class.forName("org.postgresql.Driver");
        try (Connection probe = DriverManager.getConnection(jdbcUrl(ADMIN_DB), ADMIN_USER, ADMIN_PASSWORD)) {
            assertNotNull(probe);
        } catch (SQLException unavailable) {
            Assumptions.abort("PostgreSQL 16 is not available: " + unavailable.getMessage());
        }

        suffix = UUID.randomUUID().toString().replace("-", "").substring(0, 8);
        String tail = (suffix + suffix + "0000").substring(0, 12);
        tenantA = UUID.fromString("a2222222-1111-4111-8111-" + tail);
        tenantB = UUID.fromString("b3333333-2222-4222-8222-" + tail);
        schemaA = "tenant_" + tenantA.toString().substring(0, 8) + "_org";
        schemaB = "tenant_" + tenantB.toString().substring(0, 8) + "_org";
        appRoleA = schemaA + "_app";
        appRoleB = schemaB + "_app";
        loginRoleA = "pdb_org_a_" + suffix;
        loginRoleB = "pdb_org_b_" + suffix;
        password = "OrgTest-" + suffix + "!";
        testDb = "org_s21_" + suffix;

        try (Connection admin = DriverManager.getConnection(jdbcUrl(ADMIN_DB), ADMIN_USER, ADMIN_PASSWORD);
             Statement st = admin.createStatement()) {
            st.execute("CREATE DATABASE " + testDb);
            st.execute("CREATE ROLE " + appRoleA + " NOLOGIN");
            st.execute("CREATE ROLE " + appRoleB + " NOLOGIN");
            st.execute("CREATE ROLE " + loginRoleA + " LOGIN PASSWORD '" + password + "' INHERIT");
            st.execute("CREATE ROLE " + loginRoleB + " LOGIN PASSWORD '" + password + "' INHERIT");
            st.execute("GRANT " + appRoleA + " TO " + loginRoleA);
            st.execute("GRANT " + appRoleB + " TO " + loginRoleB);
        }

        try (Connection conn = DriverManager.getConnection(jdbcUrl(testDb), ADMIN_USER, ADMIN_PASSWORD);
             Statement st = conn.createStatement()) {
            st.execute("GRANT CONNECT ON DATABASE " + testDb + " TO " + loginRoleA + ", " + loginRoleB);
            st.execute("CREATE TABLE public.test_role_binding (role_name text PRIMARY KEY, tenant_id uuid NOT NULL)");
            st.executeUpdate("INSERT INTO public.test_role_binding VALUES ('" + loginRoleA + "', '" + tenantA + "')");
            st.executeUpdate("INSERT INTO public.test_role_binding VALUES ('" + loginRoleB + "', '" + tenantB + "')");
            st.execute("CREATE OR REPLACE FUNCTION public.op_plugin_tenant() RETURNS uuid "
                    + "LANGUAGE sql STABLE SECURITY DEFINER SET search_path = pg_catalog, public AS $$ "
                    + "SELECT b.tenant_id FROM public.test_role_binding b WHERE b.role_name = session_user::text $$");
            st.execute("GRANT EXECUTE ON FUNCTION public.op_plugin_tenant() TO " + loginRoleA + ", " + loginRoleB);

            setupSchema(conn, schemaA, appRoleA);
            setupSchema(conn, schemaB, appRoleB);
        }
    }

    private void setupSchema(Connection conn, String schema, String appRole) throws Exception {
        try (Statement st = conn.createStatement()) {
            st.execute("CREATE SCHEMA " + schema);
            st.execute("REVOKE ALL ON SCHEMA " + schema + " FROM PUBLIC");
            st.execute("GRANT USAGE ON SCHEMA " + schema + " TO " + appRole);
            st.execute("SET search_path TO " + schema + ", public");
            st.execute(readMigration("V1.0.0__initial_schema.sql"));
            st.execute("GRANT SELECT, INSERT, UPDATE, DELETE ON ALL TABLES IN SCHEMA " + schema + " TO " + appRole);
        }
    }

    @AfterAll
    void cleanup() {
        if (testDb == null) {
            return;
        }
        try (Connection admin = DriverManager.getConnection(jdbcUrl(ADMIN_DB), ADMIN_USER, ADMIN_PASSWORD);
             Statement st = admin.createStatement()) {
            st.execute("DROP DATABASE IF EXISTS " + testDb + " WITH (FORCE)");
            st.execute("DROP ROLE IF EXISTS " + loginRoleA);
            st.execute("DROP ROLE IF EXISTS " + loginRoleB);
            st.execute("DROP ROLE IF EXISTS " + appRoleA);
            st.execute("DROP ROLE IF EXISTS " + appRoleB);
        } catch (SQLException ignored) {
            // Best-effort cleanup of disposable test DB.
        }
    }

    @BeforeEach
    void setUp() throws Exception {
        try (Connection conn = DriverManager.getConnection(jdbcUrl(testDb), ADMIN_USER, ADMIN_PASSWORD);
             Statement st = conn.createStatement()) {
            for (String s : List.of(schemaA, schemaB)) {
                st.executeUpdate("DELETE FROM " + s + ".plg_organization_outbox");
                st.executeUpdate("DELETE FROM " + s + ".plg_organization_branch_access");
                st.executeUpdate("DELETE FROM " + s + ".plg_organization_memberships");
                st.executeUpdate("DELETE FROM " + s + ".plg_organization_departments");
                st.executeUpdate("DELETE FROM " + s + ".plg_organization_branches");
            }
        }
        tenantContext = new MutableTenantContext(tenantA, UUID.randomUUID());
        settings = PluginDataSettings.defaults()
                .mode(PluginDataAccessMode.DIRECT)
                .directEnabled(true)
                .pluginKey(PLUGIN_KEY)
                .tenantId(tenantA)
                .connectionTimeoutMs(3000)
                .poolIdleTimeoutMs(10_000)
                .poolMaxLifetimeMs(60_000)
                .credentialExpirySkewMs(1000);
        PluginDbCredentialProvider provider = new PluginDbCredentialProvider() {
            @Override
            public PluginDbConnectionDescriptor issue(UUID tenantId, String pluginKey,
                                                      PluginDbCredentialPurpose purpose) {
                boolean isA = tenantA.equals(tenantId);
                String role = isA ? loginRoleA : loginRoleB;
                String schema = isA ? schemaA : schemaB;
                return new PluginDbConnectionDescriptor(
                        "1.0", UUID.randomUUID(), tenantId, PLUGIN_KEY, schema, role, 1,
                        PluginDbSettingsStatus.APPLIED, Instant.now().plusSeconds(3600),
                        new PluginDbEndpoint(HOST, PORT, testDb, "disable", role, SecretString.of(password), null),
                        null,
                        new PluginDbSessionSettings(schema + ", pg_catalog", 3000, 10000, 2000, "openerp:org-it"),
                        new PluginDbLimits(2, 1000, 2000));
            }

            @Override
            public void revoke(UUID tenantId, String pluginKey, UUID credentialId, String reason) {
            }
        };
        manager = new PluginDbConnectionManager(settings, provider);
        dbClient = new PluginDbClient(manager, settings, tenantContext);
        direct = new DirectPluginDataAccess(dbClient, (PluginQueryRegistry) null);
        gateway = new RealPostgresGateway(jdbcUrl(testDb), schemaA, schemaB, tenantA, tenantContext, settings);
        shadow = new ShadowPluginDataAccess(gateway, direct, settings, tenantContext);
        router = new PluginDataAccessRouter(settings, gateway, direct, shadow, tenantContext);
        service = new OrganizationService();
        service.client = new PluginDataClient(router);
        service.context = tenantContext;
        service.objectMapper = new ObjectMapper();
    }

    @AfterEach
    void tearDown() {
        if (manager != null) {
            manager.close();
        }
    }

    @Test
    void directCrudBootstrapShadowParityAndGatewayRollback() throws Exception {
        UUID ownerId = tenantContext.userId();
        UUID memberUserId = UUID.randomUUID();
        settings.mode(PluginDataAccessMode.DIRECT);

        // 1. Idempotent bootstrap in DIRECT mode.
        BootstrapResult boot1 = service.bootstrap();
        assertTrue(boot1.created());
        assertNotNull(boot1.branchId());
        assertNotNull(boot1.departmentId());
        assertNotNull(boot1.membershipId());
        BootstrapResult boot2 = service.bootstrap();
        assertFalse(boot2.created());
        assertEquals(boot1.branchId(), boot2.branchId());

        // 2. Branch CRUD + archive.
        BranchResponse branch = service.createBranch(new BranchRequest(
                "HN", "Hanoi Branch", "0241234567", "123 Cau Giay", false, "ACTIVE"));
        UUID branchId = UUID.fromString(branch.id());
        BranchResponse updatedBranch = service.updateBranch(branchId, new BranchRequest(
                "HN", "Hanoi HQ", "0247654321", "456 Ba Dinh", false, "ACTIVE"));
        assertEquals("Hanoi HQ", updatedBranch.name());

        // 3. Department CRUD + archive.
        DepartmentResponse dept = service.createDepartment(new DepartmentRequest(
                branchId, null, "ENG", "Engineering", ownerId, "ACTIVE"));
        UUID deptId = UUID.fromString(dept.id());
        DepartmentResponse updatedDept = service.updateDepartment(deptId, new DepartmentRequest(
                branchId, null, "ENG", "Platform Engineering", ownerId, "ACTIVE"));
        assertEquals("Platform Engineering", updatedDept.name());

        // 4. Membership CRUD.
        MembershipResponse mem = service.createMembership(new MembershipRequest(
                memberUserId, branchId, deptId, ownerId, true, LocalDate.of(2026, 1, 1), null, "ACTIVE"));
        UUID memId = UUID.fromString(mem.id());
        MembershipResponse memUpdated = service.updateMembership(memId, new MembershipRequest(
                memberUserId, branchId, deptId, ownerId, true, LocalDate.of(2026, 1, 1),
                LocalDate.of(2027, 12, 31), "ACTIVE"));
        assertEquals("2027-12-31", String.valueOf(memUpdated.validTo()));

        // 5. Branch access CRUD.
        BranchAccessResponse access = service.createBranchAccess(new BranchAccessRequest(
                memberUserId, branchId, true, true, LocalDate.of(2026, 1, 1), null, "ACTIVE"));
        UUID accessId = UUID.fromString(access.id());
        BranchAccessResponse accessUpdated = service.updateBranchAccess(accessId, new BranchAccessRequest(
                memberUserId, branchId, true, false, LocalDate.of(2026, 1, 1), null, "ACTIVE"));
        assertFalse(accessUpdated.canManage());

        // 6. Verify outbox rows were persisted in DIRECT mode.
        assertTrue(countOutbox(schemaA) >= 6);
        assertEquals(0, gateway.calls.get());

        // 7. SHADOW_READ parity across all read paths: fallback=0, mismatch=0.
        settings.mode(PluginDataAccessMode.SHADOW_READ);
        assertEquals(2, service.listBranches().size());
        assertEquals(9, service.listDepartments().size());
        assertEquals(1, service.listMemberships(memberUserId).size());
        assertEquals(2, service.listAllMemberships().size());
        assertEquals(1, service.listBranchAccess(memberUserId).size());
        assertEquals(1, service.listAllBranchAccess().size());
        // Archive check triggers department.get + department.list + membership.list_by_department in SHADOW_READ!
        ApiException deptInUse = assertThrows(ApiException.class,
                () -> service.archiveDepartment(deptId, null));
        assertEquals(409, deptInUse.getStatusCode());
        assertEquals(0L, shadow.fallbackCount(), "SHADOW_READ fallback must be 0");
        assertEquals(0L, shadow.mismatchCount(), "SHADOW_READ mismatch must be 0");

        // 8. Delete membership/access + archive dept/branch in DIRECT mode.
        settings.mode(PluginDataAccessMode.DIRECT);
        service.deleteMembership(memId);
        service.deleteBranchAccess(accessId);
        assertEquals("INACTIVE", service.archiveDepartment(deptId, null).status());
        assertEquals("INACTIVE", service.archiveBranch(branchId, null).status());

        // 9. Rollback to GATEWAY continues working cleanly.
        int gwBefore = gateway.calls.get();
        settings.mode(PluginDataAccessMode.GATEWAY);
        assertEquals(2, service.listBranches().size());
        assertEquals(9, service.listDepartments().size());
        assertEquals(gwBefore + 2, gateway.calls.get());
    }

    @Test
    void tenantIsolationBlocksCrossTenantAccessAndSchemaLeakage() {
        settings.mode(PluginDataAccessMode.DIRECT);
        BranchResponse branchA = service.createBranch(new BranchRequest(
                "TA", "Tenant A Branch", null, null, true, "ACTIVE"));
        UUID branchAId = UUID.fromString(branchA.id());

        tenantContext.use(tenantB, UUID.randomUUID());
        assertTrue(service.listBranches().isEmpty());
        ApiException notFound = assertThrows(ApiException.class, () -> service.updateBranch(
                branchAId, new BranchRequest("TA", "Hijack", null, null, false, "ACTIVE")));
        assertEquals(404, notFound.getStatusCode());

        ApiException denied = assertThrows(ApiException.class, () -> direct.query(
                "org.cross.schema.probe",
                PluginSqlQuery.read("SELECT id FROM " + schemaA + ".plg_organization_branches"),
                Map.of()));
        assertEquals(403, denied.getStatusCode());
        assertEquals(PluginDbErrorCode.PLUGIN_DB_PERMISSION_DENIED, denied.getCode());
    }

    private long countOutbox(String schema) throws SQLException {
        try (Connection conn = DriverManager.getConnection(jdbcUrl(testDb), ADMIN_USER, ADMIN_PASSWORD);
             Statement st = conn.createStatement();
             ResultSet rs = st.executeQuery("SELECT count(*) FROM " + schema + ".plg_organization_outbox")) {
            rs.next();
            return rs.getLong(1);
        }
    }

    private static String readMigration(String file) throws Exception {
        Path p = Path.of("migrations", file);
        if (!Files.exists(p)) {
            p = Path.of("plugins", "organization", "migrations", file);
        }
        return Files.readString(p, StandardCharsets.UTF_8);
    }

    private static String jdbcUrl(String db) {
        return "jdbc:postgresql://" + HOST + ":" + PORT + "/" + db;
    }

    private static String env(String key, String fallback) {
        String v = System.getenv(key);
        return v == null || v.isBlank() ? fallback : v;
    }

    private static final class MutableTenantContext extends TenantContext {
        private UUID tenantId;
        private UUID userId;

        MutableTenantContext(UUID tenantId, UUID userId) {
            this.tenantId = tenantId;
            this.userId = userId;
        }

        void use(UUID tenantId, UUID userId) {
            this.tenantId = tenantId;
            this.userId = userId;
        }

        @Override
        public UUID tenantId() {
            return tenantId;
        }

        @Override
        public UUID userId() {
            return userId;
        }
    }

    private static final class RealPostgresGateway extends GatewayPluginDataAccess {
        private final String jdbcUrl;
        private final String schemaA;
        private final String schemaB;
        private final UUID tenantA;
        private final MutableTenantContext ctx;
        private final AtomicInteger calls = new AtomicInteger();

        RealPostgresGateway(String jdbcUrl, String schemaA, String schemaB, UUID tenantA,
                            MutableTenantContext ctx, PluginDataSettings settings) {
            super(null, settings);
            this.jdbcUrl = jdbcUrl;
            this.schemaA = schemaA;
            this.schemaB = schemaB;
            this.tenantA = tenantA;
            this.ctx = ctx;
        }

        @Override
        public PluginQueryResult query(String queryId, Map<String, ?> params, boolean primary) {
            calls.incrementAndGet();
            String s = tenantA.equals(ctx.tenantId()) ? schemaA : schemaB;
            UUID tid = ctx.tenantId();
            try (Connection conn = DriverManager.getConnection(jdbcUrl, ADMIN_USER, ADMIN_PASSWORD)) {
                return switch (queryId) {
                    case "branch.list" -> runPaged(conn,
                            "SELECT id, code, name, phone, address, is_default, status, created_at FROM "
                                    + s + ".plg_organization_branches WHERE tenant_id = ? ORDER BY code ASC LIMIT 20 OFFSET 0",
                            "SELECT count(*) FROM " + s + ".plg_organization_branches WHERE tenant_id = ?", tid);
                    case "branch.get" -> runPaged(conn,
                            "SELECT id, code, name, phone, address, is_default, status, created_at FROM "
                                    + s + ".plg_organization_branches WHERE tenant_id = ? AND id = ? ORDER BY id ASC LIMIT 1 OFFSET 0",
                            "SELECT count(*) FROM " + s + ".plg_organization_branches WHERE tenant_id = ? AND id = ?",
                            tid, params.get("id"));
                    case "department.list" -> runPaged(conn,
                            "SELECT id, branch_id, parent_id, code, name, manager_user_id, status, created_at FROM "
                                    + s + ".plg_organization_departments WHERE tenant_id = ? ORDER BY code ASC LIMIT 20 OFFSET 0",
                            "SELECT count(*) FROM " + s + ".plg_organization_departments WHERE tenant_id = ?", tid);
                    case "department.get" -> runPaged(conn,
                            "SELECT id, branch_id, parent_id, code, name, manager_user_id, status, created_at FROM "
                                    + s + ".plg_organization_departments WHERE tenant_id = ? AND id = ? ORDER BY id ASC LIMIT 1 OFFSET 0",
                            "SELECT count(*) FROM " + s + ".plg_organization_departments WHERE tenant_id = ? AND id = ?",
                            tid, params.get("id"));
                    case "membership.list" -> runPaged(conn,
                            "SELECT id, user_id, branch_id, department_id, direct_manager_user_id, is_primary, valid_from, valid_to, status FROM "
                                    + s + ".plg_organization_memberships WHERE tenant_id = ? AND user_id = ? ORDER BY id ASC LIMIT 20 OFFSET 0",
                            "SELECT count(*) FROM " + s + ".plg_organization_memberships WHERE tenant_id = ? AND user_id = ?",
                            tid, params.get("user_id"));
                    case "membership.list_all" -> runPaged(conn,
                            "SELECT id, user_id, branch_id, department_id, direct_manager_user_id, is_primary, valid_from, valid_to, status, joined_at FROM "
                                    + s + ".plg_organization_memberships WHERE tenant_id = ? ORDER BY id ASC LIMIT 20 OFFSET 0",
                            "SELECT count(*) FROM " + s + ".plg_organization_memberships WHERE tenant_id = ?", tid);
                    case "membership.list_by_department" -> runPaged(conn,
                            "SELECT id, user_id, department_id, status FROM "
                                    + s + ".plg_organization_memberships WHERE tenant_id = ? AND department_id = ? ORDER BY id ASC LIMIT 20 OFFSET 0",
                            "SELECT count(*) FROM " + s + ".plg_organization_memberships WHERE tenant_id = ? AND department_id = ?",
                            tid, params.get("department_id"));
                    case "membership.get" -> runPaged(conn,
                            "SELECT id, user_id, branch_id, department_id, direct_manager_user_id, is_primary, joined_at, valid_from, valid_to, status FROM "
                                    + s + ".plg_organization_memberships WHERE tenant_id = ? AND id = ? ORDER BY id ASC LIMIT 1 OFFSET 0",
                            "SELECT count(*) FROM " + s + ".plg_organization_memberships WHERE tenant_id = ? AND id = ?",
                            tid, params.get("id"));
                    case "branch_access.list" -> runPaged(conn,
                            "SELECT id, user_id, branch_id, is_primary, can_manage, assigned_at, valid_from, valid_to, status FROM "
                                    + s + ".plg_organization_branch_access WHERE tenant_id = ? AND user_id = ? ORDER BY id ASC LIMIT 20 OFFSET 0",
                            "SELECT count(*) FROM " + s + ".plg_organization_branch_access WHERE tenant_id = ? AND user_id = ?",
                            tid, params.get("user_id"));
                    case "branch_access.list_all" -> runPaged(conn,
                            "SELECT id, user_id, branch_id, is_primary, can_manage, assigned_at, valid_from, valid_to, status FROM "
                                    + s + ".plg_organization_branch_access WHERE tenant_id = ? ORDER BY id ASC LIMIT 20 OFFSET 0",
                            "SELECT count(*) FROM " + s + ".plg_organization_branch_access WHERE tenant_id = ?", tid);
                    default -> throw new IllegalArgumentException("Unexpected gateway query: " + queryId);
                };
            } catch (SQLException e) {
                throw new IllegalStateException(e);
            }
        }

        private static PluginQueryResult runPaged(Connection conn, String sql, String countSql, Object... args)
                throws SQLException {
            long total;
            try (PreparedStatement cs = conn.prepareStatement(countSql)) {
                for (int i = 0; i < args.length; i++) {
                    cs.setObject(i + 1, args[i]);
                }
                try (ResultSet rs = cs.executeQuery()) {
                    total = rs.next() ? rs.getLong(1) : 0L;
                }
            }
            List<Map<String, Object>> rows = new ArrayList<>();
            try (PreparedStatement ps = conn.prepareStatement(sql)) {
                for (int i = 0; i < args.length; i++) {
                    ps.setObject(i + 1, args[i]);
                }
                try (ResultSet rs = ps.executeQuery()) {
                    ResultSetMetaData meta = rs.getMetaData();
                    while (rs.next()) {
                        Map<String, Object> row = new LinkedHashMap<>();
                        for (int c = 1; c <= meta.getColumnCount(); c++) {
                            row.put(meta.getColumnLabel(c), normalize(rs.getObject(c)));
                        }
                        rows.add(row);
                    }
                }
            }
            return new PluginQueryResult(rows, total, 0);
        }

        private static Object normalize(Object v) {
            if (v == null) {
                return null;
            }
            if (v instanceof Timestamp ts) {
                return ts.toInstant().toString();
            }
            if (v instanceof Date d) {
                return d.toLocalDate().toString();
            }
            if (v instanceof Number || v instanceof Boolean || v instanceof String) {
                return v;
            }
            return String.valueOf(v);
        }
    }
}
