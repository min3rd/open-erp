package com.vn9melody.openerp.plugins.employee.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.vn9melody.openerp.plugin.sdk.api.ApiException;
import com.vn9melody.openerp.plugin.sdk.api.PagedData;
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
import com.vn9melody.openerp.plugins.employee.dto.CrossPluginEntityWriteDtos;
import com.vn9melody.openerp.plugins.employee.dto.EmployeeDtos;
import java.lang.reflect.Field;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.KeyPair;
import java.security.KeyPairGenerator;
import java.security.PrivateKey;
import java.security.PublicKey;
import java.security.Signature;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.ResultSetMetaData;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Timestamp;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.Base64;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Assumptions;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestInstance;
import org.postgresql.util.PGobject;

/**
 * TASK-625 / TASK-626 / TASK-623 real PostgreSQL 16 integration test for
 * {@code employee} (Tranche T2): applies all 5 real employee migrations
 * ({@code V1.0.0..V1.2.1}) on disposable tenant schemas and proves DIRECT
 * read/write/pagination/EXISTS, SHADOW_READ parity ({@code fallback=0},
 * {@code mismatch=0}), GATEWAY rollback, Tenant A/B isolation + 403 cross-schema
 * denial, and DIRECT atomic inbox+employee cross-plugin writes + S-30 PROXY <-> OUTBOX.
 */
@TestInstance(TestInstance.Lifecycle.PER_CLASS)
class EmployeeDualModePostgresIntegrationTest {

    private static final String HOST = env("OPENERP_PG_HOST", "localhost");
    private static final int PORT = Integer.parseInt(env("OPENERP_PG_PORT", "5432"));
    private static final String ADMIN_DB = env("OPENERP_PG_ADMIN_DB", "openerp_dev");
    private static final String ADMIN_USER = env("OPENERP_PG_USER", "openerp");
    private static final String ADMIN_PASSWORD = env("OPENERP_PG_PASSWORD", "openerp_dev_password");
    private static final String PLUGIN_KEY = "employee";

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
    private KeyPair keyPair;
    private Path publicKeyFile;

    private PluginDataSettings settings;
    private MutableTenantContext tenantContext;
    private PluginDbConnectionManager manager;
    private PluginDbClient dbClient;
    private DirectPluginDataAccess direct;
    private RealPostgresEmployeeGateway gwAccess;
    private ShadowPluginDataAccess shadow;
    private PluginDataAccessRouter router;
    private PluginDataClient facade;
    private EmployeeService employeeService;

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
        tenantA = UUID.fromString("a9999999-1111-4111-8111-" + tail);
        tenantB = UUID.fromString("b9999999-2222-4222-8222-" + tail);
        schemaA = "tenant_" + tenantA.toString().substring(0, 8) + "_employee";
        schemaB = "tenant_" + tenantB.toString().substring(0, 8) + "_employee";
        appRoleA = schemaA + "_app";
        appRoleB = schemaB + "_app";
        loginRoleA = "pdb_emp_a_" + suffix;
        loginRoleB = "pdb_emp_b_" + suffix;
        password = "EmpTest-" + suffix + "!";
        testDb = "emp_s21_" + suffix;

        keyPair = KeyPairGenerator.getInstance("RSA").generateKeyPair();
        publicKeyFile = Files.createTempFile("employee-direct-it-", ".pem");
        Files.writeString(publicKeyFile, pem(keyPair.getPublic()), StandardCharsets.UTF_8);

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
            for (String file : List.of(
                    "V1.0.0__employee_schema.sql",
                    "V1.0.1__employee_offboarding.sql",
                    "V1.0.2__employee_onboarding_campaign_privacy.sql",
                    "V1.2.0__employee_workflow_runtime.sql",
                    "V1.2.1__employee_cross_plugin_write_inbox.sql")) {
                st.execute(readMigration(file));
            }
            st.execute("GRANT SELECT, INSERT, UPDATE, DELETE ON ALL TABLES IN SCHEMA " + schema + " TO " + appRole);
        }
    }

    @AfterAll
    void cleanup() throws Exception {
        if (publicKeyFile != null) {
            Files.deleteIfExists(publicKeyFile);
        }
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
                st.executeUpdate("DELETE FROM " + s + ".plg_employee_cross_plugin_inbox");
                st.executeUpdate("DELETE FROM " + s + ".plg_employee_outbox");
                st.executeUpdate("DELETE FROM " + s + ".plg_employee_consents");
                st.executeUpdate("DELETE FROM " + s + ".plg_employee_privacy_requests");
                st.executeUpdate("DELETE FROM " + s + ".plg_employee_update_campaign_recipients");
                st.executeUpdate("DELETE FROM " + s + ".plg_employee_update_campaigns");
                st.executeUpdate("DELETE FROM " + s + ".plg_employee_onboarding_invites");
                st.executeUpdate("DELETE FROM " + s + ".plg_employee_approval_config");
                st.executeUpdate("DELETE FROM " + s + ".plg_employee_reporting_relationships");
                st.executeUpdate("DELETE FROM " + s + ".plg_employee_contracts");
                st.executeUpdate("DELETE FROM " + s + ".plg_employee_documents");
                st.executeUpdate("DELETE FROM " + s + ".plg_employee_change_request_steps");
                st.executeUpdate("DELETE FROM " + s + ".plg_employee_change_requests");
                st.executeUpdate("DELETE FROM " + s + ".plg_employee_assignments");
                st.executeUpdate("DELETE FROM " + s + ".plg_employee_field_config");
                st.executeUpdate("DELETE FROM " + s + ".plg_employee_profiles");
            }
        }

        UUID actorUser = UUID.fromString("11111111-cccc-4ccc-8ccc-111111111111");
        tenantContext = new MutableTenantContext(tenantA, actorUser, null,
                Set.of("employee:sensitive:read", "employee:privacy:manage"));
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
                        new PluginDbSessionSettings(schema + ", pg_catalog", 3000, 10000, 2000, "openerp:emp-it"),
                        new PluginDbLimits(2, 1000, 2000));
            }

            @Override
            public void revoke(UUID tenantId, String pluginKey, UUID credentialId, String reason) {
            }
        };
        manager = new PluginDbConnectionManager(settings, provider);
        dbClient = new PluginDbClient(manager, settings, tenantContext);
        direct = new DirectPluginDataAccess(dbClient, (PluginQueryRegistry) null);
        gwAccess = new RealPostgresEmployeeGateway(jdbcUrl(testDb), schemaA, schemaB, tenantA, tenantContext, settings);
        shadow = new ShadowPluginDataAccess(gwAccess, direct, settings, tenantContext);
        router = new PluginDataAccessRouter(settings, gwAccess, direct, shadow, tenantContext);
        facade = new PluginDataClient(router);

        employeeService = new EmployeeService();
        employeeService.client = facade;
        employeeService.context = tenantContext;
        employeeService.objectMapper = new ObjectMapper().findAndRegisterModules();
        employeeService.onboardingExpiryHours = 168;
        employeeService.documentStorageDir = Optional.empty();
        employeeService.documentMaxBytes = 1024 * 1024;
        employeeService.signedUrlTtlSeconds = 300;
        employeeService.signedUrlSecret = "test-secret";
        employeeService.signedUrlGatewayPrefix = "/api/v1/plugins/runtime/employee/api/v1/employee";
        employeeService.frontendUrl = "https://openerp.9ms.io.vn";
    }

    @AfterEach
    void tearDown() {
        if (manager != null) {
            manager.close();
        }
    }

    @Test
    void directLifecycleShadowParityAndGatewayRollback() {
        settings.mode(PluginDataAccessMode.DIRECT);

        // 1. Employee create, update, get, linkUser, list (with pagination + EXISTS branch/dept + search q).
        EmployeeDtos.EmployeeResponse mgr = employeeService.createEmployee(basicReq("EMP-001", "Manager One", "ACTIVE"));
        EmployeeDtos.EmployeeResponse staff = employeeService.createEmployee(basicReq("EMP-002", "Staff Two", "ACTIVE"));
        EmployeeDtos.EmployeeResponse staff3 = employeeService.createEmployee(basicReq("EMP-003", "Staff Three", "PROBATION"));
        UUID mgrId = UUID.fromString(mgr.id());
        UUID staffId = UUID.fromString(staff.id());
        assertNotNull(mgrId);
        assertEquals("EMP-001", mgr.employeeCode());

        EmployeeDtos.EmployeeResponse updated = employeeService.updateEmployee(staffId,
                basicReq("EMP-002", "Staff Two Updated", "ACTIVE"));
        assertEquals("Staff Two Updated", updated.fullName());

        UUID linkedUser = UUID.randomUUID();
        EmployeeDtos.EmployeeResponse linked = employeeService.linkUser(staffId, linkedUser);
        assertEquals(linkedUser.toString(), linked.userId());

        // 2. Assignment + EXISTS branch_id / branch_ids / department_id filtering.
        UUID branch1 = UUID.randomUUID();
        UUID dept1 = UUID.randomUUID();
        EmployeeDtos.AssignmentResponse assign = employeeService.createAssignment(staffId,
                new EmployeeDtos.AssignmentRequest(branch1, dept1, "Engineer", null,
                        mgrId, true, LocalDate.of(2026, 1, 1), null, "ACTIVE"));
        assertNotNull(assign.id());
        assertEquals(1, employeeService.listAssignments(staffId).size());

        PagedData<EmployeeDtos.EmployeeResponse> page1 = employeeService.listEmployees(
                null, null, null, null, null, 0, 2);
        assertEquals(2, page1.getItems().size());
        assertEquals(3L, page1.getTotalItems());

        PagedData<EmployeeDtos.EmployeeResponse> byBranch = employeeService.listEmployees(
                "Staff", branch1, dept1, "ACTIVE", null, 0, 10, Set.of(branch1));
        assertEquals(1, byBranch.getItems().size());
        assertEquals(1L, byBranch.getTotalItems());
        assertEquals("EMP-002", byBranch.getItems().get(0).employeeCode());

        // 3. Contracts, reporting relationships, directory, org-chart, approval config, consents.
        EmployeeDtos.ContractResponse contract = employeeService.createContract(staffId,
                new EmployeeDtos.ContractRequest("INDEFINITE", "HD-001", LocalDate.of(2026, 1, 1),
                        null, "ACTIVE", null));
        employeeService.updateContract(UUID.fromString(contract.id()),
                new EmployeeDtos.ContractRequest("INDEFINITE", "HD-001-R1", LocalDate.of(2026, 1, 1),
                        null, "ACTIVE", null));
        assertEquals(1, employeeService.listContracts(staffId).size());

        EmployeeDtos.ReportingResponse rep = employeeService.createReporting(staffId,
                new EmployeeDtos.ReportingRequest(mgrId, "DOTTED", LocalDate.of(2026, 1, 1), null));
        assertEquals(1, employeeService.listReporting(staffId).size());
        assertEquals(2, employeeService.orgChart().size());
        employeeService.deleteReporting(UUID.fromString(rep.id()));
        assertEquals(0, employeeService.listReporting(staffId).size());

        List<EmployeeDtos.ApprovalConfigResponse> savedCfgs = employeeService.upsertApprovalConfigs(List.of(
                new EmployeeDtos.ApprovalConfigRequest(null, "TENANT", null, "PERSONAL", 1, "MANAGER", null)));
        assertEquals(1, savedCfgs.size());
        assertEquals(1, employeeService.listApprovalConfigs().size());
        employeeService.deleteApprovalConfig(UUID.fromString(savedCfgs.get(0).id()));

        employeeService.upsertConsent(new EmployeeDtos.ConsentRequest(staffId, "HR_PROCESSING", "GRANTED"));
        assertEquals(1, employeeService.listConsents(staffId, null).size());

        PagedData<EmployeeDtos.DirectoryResponse> dir = employeeService.directory("Staff", "ACTIVE", null, 0, 10);
        assertEquals(1, dir.getItems().size());
        assertEquals(1L, dir.getTotalItems());
        assertEquals(0, gwAccess.calls.get());

        // 4. SHADOW_READ parity across GET, LIST, EXISTS, search, LOWER_EQ: fallback=0, mismatch=0!
        settings.mode(PluginDataAccessMode.SHADOW_READ);
        assertEquals(3L, employeeService.listEmployees(null, null, null, null, null, 0, 2).getTotalItems());
        assertEquals(1L, employeeService.listEmployees("Staff", branch1, dept1, "ACTIVE", null, 0, 10, Set.of(branch1))
                .getTotalItems());
        assertNotNull(employeeService.getEmployee(staffId));
        assertEquals(1, employeeService.listAssignments(staffId).size());
        assertEquals(1, employeeService.listContracts(staffId).size());
        assertEquals(1, employeeService.listConsents(staffId, null).size());
        assertEquals(1L, employeeService.directory("Staff", "ACTIVE", null, 0, 10).getTotalItems());
        assertEquals(1, facade.query("employee.get_by_code",
                EmployeeSqlBuilder.build("employee.get_by_code", Map.of("employee_code", "emp-002"), tenantA),
                Map.of("employee_code", "emp-002")).rows().size());
        assertEquals(1, facade.query("employee.get_by_user",
                EmployeeSqlBuilder.build("employee.get_by_user", Map.of("user_id", linkedUser), tenantA),
                Map.of("user_id", linkedUser)).rows().size());
        assertEquals(1, facade.query("assignment.list_by_manager",
                EmployeeSqlBuilder.build("assignment.list_by_manager", Map.of("manager_employee_id", mgrId), tenantA),
                Map.of("manager_employee_id", mgrId)).rows().size());
        assertEquals(0L, shadow.fallbackCount(), "SHADOW_READ fallback must be 0");
        assertEquals(0L, shadow.mismatchCount(), "SHADOW_READ mismatch must be 0");
        assertNotNull(staff3.id());

        // 5. Rollback to GATEWAY continues cleanly.
        int gwBefore = gwAccess.calls.get();
        settings.mode(PluginDataAccessMode.GATEWAY);
        assertEquals(3L, employeeService.listEmployees(null, null, null, null, null, 0, 2).getTotalItems());
        assertNotNull(employeeService.getEmployee(mgrId));
        assertEquals(gwBefore + 2, gwAccess.calls.get());
    }

    @Test
    void tenantIsolationAndDirectCrossPluginAtomicTransactionAndS30() throws Exception {
        settings.mode(PluginDataAccessMode.DIRECT);

        // Tenant A creates an employee.
        employeeService.createEmployee(basicReq("ISO-001", "Tenant A Emp", "ACTIVE"));
        assertEquals(1L, employeeService.listEmployees(null, null, null, null, null, 0, 10).getTotalItems());

        // Tenant B sees 0 employees and receives 403 PLUGIN_DB_PERMISSION_DENIED on Tenant A schema.
        tenantContext.use(tenantB, tenantContext.userId(), null);
        settings.tenantId(tenantB);
        assertEquals(0L, employeeService.listEmployees(null, null, null, null, null, 0, 10).getTotalItems());
        ApiException denied = assertThrows(ApiException.class, () ->
                dbClient.queryMaps("SELECT id FROM " + schemaA + ".plg_employee_profiles"));
        assertEquals(403, denied.getStatusCode());
        assertEquals(PluginDbErrorCode.PLUGIN_DB_PERMISSION_DENIED, denied.getCode());

        // CrossPluginEntityWriteService in DIRECT mode: atomic inbox + employee commit, duplicate code rollback,
        // and S-30 legacy PROXY <-> OUTBOX idempotency + 410 retirement.
        tenantContext.use(tenantA, tenantContext.userId(), null);
        settings.tenantId(tenantA);
        CrossPluginEntityWriteService cpService = new CrossPluginEntityWriteService(facade, tenantContext);
        setField(cpService, "directRouterOverride", router);
        setField(cpService, "directDbClientOverride", dbClient);
        setField(cpService, "dispatchPublicKeyLocation", Optional.of(publicKeyFile.toString()));

        // 1. DIRECT S-30 PROXY write -> commits inbox + employee atomically.
        String sharedKey = "form:" + UUID.randomUUID();
        tenantContext.use(tenantA, tenantContext.userId(), serviceToken(tenantA, "employee", "plugin-data"));
        CrossPluginEntityWriteService.Outcome viaProxy = cpService.applyLegacyProxy(
                new CrossPluginEntityWriteDtos.LegacyProxyRequest("Employee",
                        Map.of("employee_code", "DIR-S30-1", "full_name", "Direct S30"),
                        sharedKey, null));
        assertFalse(viaProxy.duplicate());
        assertEquals(1, countTable(schemaA, "plg_employee_cross_plugin_inbox"));
        assertEquals(2, countTable(schemaA, "plg_employee_profiles"));

        // 2. DIRECT OUTBOX with same idempotency_key returns same aggregate_id, 0 duplicate rows.
        UUID outboxEventId = UUID.randomUUID();
        tenantContext.use(tenantA, tenantContext.userId(), dispatchToken(tenantA, "employee", outboxEventId));
        CrossPluginEntityWriteService.Outcome viaOutbox = cpService.apply(
                new CrossPluginEntityWriteDtos.Request("1.0", outboxEventId, tenantA, "form", "employee", "Employee",
                        Map.of("employee_code", "DIR-S30-1", "full_name", "Direct S30"),
                        sharedKey, null));
        assertTrue(viaOutbox.duplicate());
        assertEquals(viaProxy.aggregateId(), viaOutbox.aggregateId());
        assertEquals(1, countTable(schemaA, "plg_employee_cross_plugin_inbox"));
        assertEquals(2, countTable(schemaA, "plg_employee_profiles"));

        // 3. Duplicate employee_code under new idempotency_key fails unique constraint -> atomic rollback of inbox!
        UUID failEvent = UUID.randomUUID();
        tenantContext.use(tenantA, tenantContext.userId(), dispatchToken(tenantA, "employee", failEvent));
        ApiException dupCode = assertThrows(ApiException.class, () -> cpService.apply(
                new CrossPluginEntityWriteDtos.Request("1.0", failEvent, tenantA, "form", "employee", "Employee",
                        Map.of("employee_code", "ISO-001", "full_name", "Duplicate Code"),
                        "form:" + UUID.randomUUID(), null)));
        assertEquals(422, dupCode.getStatusCode());
        assertEquals(1, countTable(schemaA, "plg_employee_cross_plugin_inbox"));
        assertEquals(2, countTable(schemaA, "plg_employee_profiles"));

        // 4. entity-write-proxy-retired=true returns 410 ENTITY_WRITE_PROXY_RETIRED.
        setField(cpService, "entityWriteProxyRetired", true);
        tenantContext.use(tenantA, tenantContext.userId(), serviceToken(tenantA, "employee", "plugin-data"));
        ApiException retired = assertThrows(ApiException.class, () -> cpService.applyLegacyProxy(
                new CrossPluginEntityWriteDtos.LegacyProxyRequest("Employee",
                        Map.of("employee_code", "DIR-410", "full_name", "Retired"),
                        "form:" + UUID.randomUUID(), null)));
        assertEquals(410, retired.getStatusCode());
        assertEquals("ENTITY_WRITE_PROXY_RETIRED", retired.getCode());
    }

    private static EmployeeDtos.EmployeeRequest basicReq(String code, String name, String status) {
        return new EmployeeDtos.EmployeeRequest(
                code, null, status, "EMPLOYEE", name, null, null, null, null, null,
                null, null, null, null, null, code.toLowerCase() + "@example.com", null,
                null, null, null, null, null, null, null, null, null, null);
    }

    private long countTable(String schema, String table) throws SQLException {
        try (Connection conn = DriverManager.getConnection(jdbcUrl(testDb), ADMIN_USER, ADMIN_PASSWORD);
             Statement st = conn.createStatement();
             ResultSet rs = st.executeQuery("SELECT count(*) FROM " + schema + "." + table)) {
            rs.next();
            return rs.getLong(1);
        }
    }

    private String dispatchToken(UUID tenantId, String pluginKey, UUID eventId) throws Exception {
        ObjectMapper mapper = new ObjectMapper();
        String header = base64Url("{\"alg\":\"RS256\"}");
        Map<String, Object> claims = new LinkedHashMap<>();
        claims.put("iss", "https://openerp.9ms.io.vn/auth");
        claims.put("sub", "core:cross-plugin-dispatcher");
        claims.put("type", "PLUGIN_SERVICE");
        claims.put("tenant_id", tenantId.toString());
        claims.put("plugin_key", pluginKey);
        claims.put("scope", "TENANT");
        claims.put("aud", "plugin-dispatch");
        claims.put("dispatch_scope", "CROSS_PLUGIN_WRITE");
        claims.put("event_id", eventId.toString());
        claims.put("jti", UUID.randomUUID().toString());
        claims.put("exp", System.currentTimeMillis() / 1000 + 30);
        return sign(header, base64Url(mapper.writeValueAsString(claims)), keyPair.getPrivate());
    }

    private String serviceToken(UUID tenantId, String pluginKey, String audience) throws Exception {
        ObjectMapper mapper = new ObjectMapper();
        String header = base64Url("{\"alg\":\"RS256\"}");
        Map<String, Object> claims = new LinkedHashMap<>();
        claims.put("iss", "https://openerp.9ms.io.vn/auth");
        claims.put("sub", "plugin:" + pluginKey);
        claims.put("type", "PLUGIN_SERVICE");
        claims.put("tenant_id", tenantId.toString());
        claims.put("plugin_key", pluginKey);
        claims.put("scope", "TENANT");
        claims.put("aud", audience);
        claims.put("jti", UUID.randomUUID().toString());
        claims.put("exp", System.currentTimeMillis() / 1000 + 300);
        return sign(header, base64Url(mapper.writeValueAsString(claims)), keyPair.getPrivate());
    }

    private static String sign(String header, String payload, PrivateKey key) throws Exception {
        Signature sig = Signature.getInstance("SHA256withRSA");
        sig.initSign(key);
        sig.update((header + "." + payload).getBytes(StandardCharsets.US_ASCII));
        return header + "." + payload + "." + Base64.getUrlEncoder().withoutPadding().encodeToString(sig.sign());
    }

    private static void setField(Object target, String name, Object value) throws Exception {
        Field field = target.getClass().getDeclaredField(name);
        field.setAccessible(true);
        field.set(target, value);
    }

    private static String pem(PublicKey key) {
        return "-----BEGIN PUBLIC KEY-----\n"
                + Base64.getMimeEncoder(64, "\n".getBytes(StandardCharsets.US_ASCII))
                        .encodeToString(key.getEncoded())
                + "\n-----END PUBLIC KEY-----\n";
    }

    private static String base64Url(String v) {
        return Base64.getUrlEncoder().withoutPadding().encodeToString(v.getBytes(StandardCharsets.UTF_8));
    }

    private static String readMigration(String file) throws Exception {
        Path p = Path.of("migrations", file);
        if (!Files.exists(p)) {
            p = Path.of("plugins", "employee", "migrations", file);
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
        private String serviceToken;
        private final Set<String> permissions;

        MutableTenantContext(UUID tenantId, UUID userId, String serviceToken, Set<String> permissions) {
            this.tenantId = tenantId;
            this.userId = userId;
            this.serviceToken = serviceToken;
            this.permissions = permissions;
        }

        void use(UUID tenantId, UUID userId, String serviceToken) {
            this.tenantId = tenantId;
            this.userId = userId;
            this.serviceToken = serviceToken;
        }

        @Override
        public UUID tenantId() {
            return tenantId;
        }

        @Override
        public UUID userId() {
            return userId;
        }

        @Override
        public String serviceToken() {
            return serviceToken;
        }

        @Override
        public Set<String> permissions() {
            return permissions;
        }
    }

    private static final class RealPostgresEmployeeGateway extends GatewayPluginDataAccess {
        private final String jdbcUrl;
        private final String schemaA;
        private final String schemaB;
        private final UUID tenantA;
        private final MutableTenantContext ctx;
        final AtomicInteger calls = new AtomicInteger();

        RealPostgresEmployeeGateway(String jdbcUrl, String schemaA, String schemaB, UUID tenantA,
                                    MutableTenantContext ctx, PluginDataSettings settings) {
            super(null, settings);
            this.jdbcUrl = jdbcUrl;
            this.schemaA = schemaA;
            this.schemaB = schemaB;
            this.tenantA = tenantA;
            this.ctx = ctx;
        }

        @Override
        public PluginQueryResult query(String queryId, Map<String, ?> params, boolean primary,
                                       String idempotencyKey) {
            calls.incrementAndGet();
            return runSql(EmployeeSqlBuilder.build(queryId, params, ctx.tenantId()));
        }

        @Override
        public PluginQueryResult query(String queryId, PluginSqlQuery sql, Map<String, ?> gatewayParams,
                                       boolean primary) {
            return query(queryId, gatewayParams, primary, null);
        }

        @Override
        public PluginQueryResult write(String queryId, PluginSqlQuery sql, Map<String, ?> gatewayParams) {
            calls.incrementAndGet();
            return runSql(EmployeeSqlBuilder.build(queryId, gatewayParams, ctx.tenantId()));
        }

        private PluginQueryResult runSql(PluginSqlQuery sql) {
            String schema = tenantA.equals(ctx.tenantId()) ? schemaA : schemaB;
            try (Connection conn = DriverManager.getConnection(jdbcUrl, ADMIN_USER, ADMIN_PASSWORD)) {
                try (Statement st = conn.createStatement()) {
                    st.execute("SET search_path TO " + schema + ", pg_catalog");
                }
                List<Map<String, Object>> rows = executeRows(conn, sql.sql(), sql.args());
                long total = 0L;
                if (sql.hasCountSql()) {
                    List<Map<String, Object>> countRows = executeRows(conn, sql.countSql(), sql.countArgs());
                    if (!countRows.isEmpty()) {
                        total = ((Number) countRows.get(0).values().iterator().next()).longValue();
                    }
                }
                return new PluginQueryResult(rows, total, rows.size());
            } catch (SQLException e) {
                throw new RuntimeException("Gateway PG error: " + e.getMessage(), e);
            }
        }

        private static List<Map<String, Object>> executeRows(Connection conn, String sql, List<Object> args)
                throws SQLException {
            try (PreparedStatement ps = conn.prepareStatement(sql)) {
                for (int i = 0; i < args.size(); i++) {
                    Object value = args.get(i);
                    if (value == null) {
                        ps.setNull(i + 1, java.sql.Types.NULL);
                    } else if (value instanceof Instant inst) {
                        ps.setTimestamp(i + 1, Timestamp.from(inst));
                    } else if (value instanceof List<?> list) {
                        String sqlType = list.stream().anyMatch(UUID.class::isInstance) ? "uuid" : "text";
                        ps.setArray(i + 1, conn.createArrayOf(sqlType, list.toArray()));
                    } else {
                        ps.setObject(i + 1, value);
                    }
                }
                try (ResultSet rs = ps.executeQuery()) {
                    ResultSetMetaData meta = rs.getMetaData();
                    List<Map<String, Object>> rows = new ArrayList<>();
                    while (rs.next()) {
                        Map<String, Object> row = new LinkedHashMap<>();
                        for (int c = 1; c <= meta.getColumnCount(); c++) {
                            row.put(meta.getColumnLabel(c), normalize(rs.getObject(c)));
                        }
                        rows.add(row);
                    }
                    return rows;
                }
            }
        }

        private static Object normalize(Object v) throws SQLException {
            if (v == null) {
                return null;
            }
            if (v instanceof Timestamp ts) {
                return ts.toInstant().toString();
            }
            if (v instanceof OffsetDateTime odt) {
                return odt.toInstant().toString();
            }
            if (v instanceof LocalDateTime ldt) {
                return ldt.toInstant(ZoneOffset.UTC).toString();
            }
            if (v instanceof LocalDate ld) {
                return ld.toString();
            }
            if (v instanceof java.sql.Date d) {
                return d.toLocalDate().toString();
            }
            if (v instanceof UUID u) {
                return u.toString();
            }
            if (v instanceof byte[] b) {
                return Base64.getEncoder().encodeToString(b);
            }
            if (v instanceof PGobject pg) {
                return pg.getValue();
            }
            if (v instanceof java.sql.Array arr) {
                Object[] items = (Object[]) arr.getArray();
                List<String> out = new ArrayList<>(items.length);
                for (Object item : items) {
                    out.add(item == null ? null : String.valueOf(item));
                }
                return out;
            }
            return v;
        }
    }
}
