package com.vn9melody.openerp.plugins.attendance.service;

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
import com.vn9melody.openerp.plugins.attendance.dto.AttendanceDtos.CheckInRequest;
import com.vn9melody.openerp.plugins.attendance.dto.AttendanceDtos.CheckInResponse;
import com.vn9melody.openerp.plugins.attendance.dto.LeaveDtos.LeaveBalanceDto;
import com.vn9melody.openerp.plugins.attendance.dto.LeaveDtos.LeaveGrantRequest;
import com.vn9melody.openerp.plugins.attendance.dto.LeaveDtos.LeaveTypeCreateRequest;
import com.vn9melody.openerp.plugins.attendance.dto.LeaveDtos.LeaveTypeDto;
import com.vn9melody.openerp.plugins.attendance.dto.RequestDtos.FallbackActionRequest;
import com.vn9melody.openerp.plugins.attendance.dto.RequestDtos.RequestDto;
import com.vn9melody.openerp.plugins.attendance.dto.RequestDtos.RequestSubmitRequest;
import com.vn9melody.openerp.plugins.attendance.dto.TimesheetDtos.ExportTemplateColumn;
import com.vn9melody.openerp.plugins.attendance.dto.TimesheetDtos.ExportTemplateCreateRequest;
import com.vn9melody.openerp.plugins.attendance.dto.TimesheetDtos.TimesheetCreateRequest;
import com.vn9melody.openerp.plugins.attendance.dto.TimesheetDtos.TimesheetDto;
import com.vn9melody.openerp.plugins.attendance.dto.TimesheetDtos.TimesheetStepRequest;
import com.vn9melody.openerp.plugins.attendance.model.LogSource;
import com.vn9melody.openerp.plugins.attendance.model.RequestStatus;
import com.vn9melody.openerp.plugins.attendance.model.TimesheetScopeType;
import com.vn9melody.openerp.plugins.attendance.model.TimesheetStep;
import com.vn9melody.openerp.plugins.attendance.model.WageCalcMode;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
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
 * TASK-625 / TASK-626 real PostgreSQL 16 integration test for {@code attendance}
 * (Tranche T3): applies real attendance migrations ({@code V1.0.0}..{@code V1.6.0}),
 * real employee migrations + contract views ({@code api_employee_identity_v},
 * {@code api_employee_assignment_v}), and real org-structure migrations + contract
 * views ({@code api_org_branch_v}, {@code api_org_department_v}) on disposable
 * tenant schemas with least-privilege roles.
 *
 * <p>Proves DIRECT own-schema read/write/{@code queryPage} {@code totalRows},
 * cross-plugin contract view reads ({@code attendance -> employee, org-structure})
 * with base-table 403 denial, SHADOW_READ parity ({@code fallback=0},
 * {@code mismatch=0}), GATEWAY rollback, and Tenant A/B isolation.</p>
 */
@TestInstance(TestInstance.Lifecycle.PER_CLASS)
class AttendanceDualModePostgresIntegrationTest {

    private static final String HOST = env("OPENERP_PG_HOST", "localhost");
    private static final int PORT = Integer.parseInt(env("OPENERP_PG_PORT", "5432"));
    private static final String ADMIN_DB = env("OPENERP_PG_ADMIN_DB", "openerp_dev");
    private static final String ADMIN_USER = env("OPENERP_PG_USER", "openerp");
    private static final String ADMIN_PASSWORD = env("OPENERP_PG_PASSWORD", "openerp_dev_password");
    private static final String PLUGIN_KEY = "attendance";

    private String suffix;
    private String testDb;
    private UUID tenantA;
    private UUID tenantB;
    private UUID userA;
    private String attSchemaA;
    private String attSchemaB;
    private String empSchemaA;
    private String empSchemaB;
    private String orgSchemaA;
    private String orgSchemaB;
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
    private RealPostgresAttendanceGateway gwAccess;
    private ShadowPluginDataAccess shadow;
    private PluginDataAccessRouter router;
    private PluginDataClient facade;

    private AttendanceLogService logService;
    private AttendanceAuditService auditService;
    private AttendanceCalculationService calcService;
    private LeaveLedgerService leaveLedgerService;
    private RequestTypeService requestTypeService;
    private RequestMappingExecutor mappingExecutor;
    private RequestService requestService;
    private ExportTemplateService exportTemplateService;
    private TimesheetService timesheetService;
    private OrgDirectoryService orgDirectoryService;
    private AttendanceReportService reportService;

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
        tenantA = UUID.fromString("a8111111-1111-4111-8111-" + tail);
        tenantB = UUID.fromString("b8222222-2222-4222-8222-" + tail);
        userA = UUID.fromString("11111111-8111-4111-8111-" + tail);
        attSchemaA = AttendanceSqlBuilder.producerSchema(tenantA, "attendance");
        attSchemaB = AttendanceSqlBuilder.producerSchema(tenantB, "attendance");
        empSchemaA = AttendanceSqlBuilder.producerSchema(tenantA, "employee");
        empSchemaB = AttendanceSqlBuilder.producerSchema(tenantB, "employee");
        orgSchemaA = AttendanceSqlBuilder.producerSchema(tenantA, "org-structure");
        orgSchemaB = AttendanceSqlBuilder.producerSchema(tenantB, "org-structure");
        appRoleA = attSchemaA + "_app";
        appRoleB = attSchemaB + "_app";
        loginRoleA = "pdb_att_a_" + suffix;
        loginRoleB = "pdb_att_b_" + suffix;
        password = "AttTest-" + suffix + "!";
        testDb = "att_s21_" + suffix;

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

        List<String> attMigrations = List.of(
                readPluginMigration("attendance", "V1.0.0__attendance_schema.sql"),
                readPluginMigration("attendance", "V1.1.0__attendance_timesheet_and_leave_schema.sql"),
                readPluginMigration("attendance", "V1.2.0__widen_attendance_approval_mode.sql"),
                readPluginMigration("attendance", "V1.4.0__attendance_audit_logs.sql"),
                readPluginMigration("attendance", "V1.5.0__attendance_kiosk_pin.sql"),
                readPluginMigration("attendance", "V1.6.0__attendance_device_public_token.sql"));
        List<String> empMigrations = List.of(
                readPluginMigration("employee", "V1.0.0__employee_schema.sql"),
                readPluginMigration("employee", "V1.0.1__employee_offboarding.sql"));
        List<String> orgMigrations = List.of(
                readPluginMigration("organization", "V1.0.0__initial_schema.sql"));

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

            setupAttendanceSchema(conn, attSchemaA, appRoleA, attMigrations);
            setupAttendanceSchema(conn, attSchemaB, appRoleB, attMigrations);
            setupEmployeeContractViews(conn, empSchemaA, appRoleA, empMigrations);
            setupEmployeeContractViews(conn, empSchemaB, appRoleB, empMigrations);
            setupOrgContractViews(conn, orgSchemaA, appRoleA, orgMigrations);
            setupOrgContractViews(conn, orgSchemaB, appRoleB, orgMigrations);
        }
    }

    private void setupAttendanceSchema(Connection conn, String schema, String appRole,
                                       List<String> migrations) throws Exception {
        try (Statement st = conn.createStatement()) {
            st.execute("CREATE SCHEMA " + schema);
            st.execute("REVOKE ALL ON SCHEMA " + schema + " FROM PUBLIC");
            st.execute("GRANT USAGE ON SCHEMA " + schema + " TO " + appRole);
            st.execute("SET search_path TO " + schema + ", public");
            for (String sql : migrations) {
                st.execute(sql);
            }
            st.execute("GRANT SELECT, INSERT, UPDATE, DELETE ON ALL TABLES IN SCHEMA " + schema + " TO " + appRole);
        }
    }

    private void setupEmployeeContractViews(Connection conn, String empSchema, String attAppRole,
                                            List<String> migrations) throws Exception {
        try (Statement st = conn.createStatement()) {
            st.execute("CREATE SCHEMA " + empSchema);
            st.execute("REVOKE ALL ON SCHEMA " + empSchema + " FROM PUBLIC");
            st.execute("SET search_path TO " + empSchema + ", public");
            for (String sql : migrations) {
                st.execute(sql);
            }
            st.execute("CREATE OR REPLACE VIEW " + empSchema + ".api_employee_identity_v "
                    + "WITH (security_barrier = true) AS "
                    + "SELECT s.id AS employee_id, s.employee_code, s.full_name, s.user_id, s.status, "
                    + "s.employee_type, s.exit_date, s.updated_at "
                    + "FROM " + empSchema + ".plg_employee_profiles s "
                    + "WHERE s.tenant_id = public.op_plugin_tenant()");
            st.execute("CREATE OR REPLACE VIEW " + empSchema + ".api_employee_assignment_v "
                    + "WITH (security_barrier = true) AS "
                    + "SELECT s.id, s.employee_id, s.branch_id, s.department_id, s.job_title, "
                    + "s.manager_employee_id, s.is_primary, s.valid_from, s.valid_to, s.status, s.updated_at "
                    + "FROM " + empSchema + ".plg_employee_assignments s "
                    + "WHERE s.tenant_id = public.op_plugin_tenant()");
            st.execute("REVOKE ALL ON ALL TABLES IN SCHEMA " + empSchema + " FROM PUBLIC");
            st.execute("GRANT USAGE ON SCHEMA " + empSchema + " TO " + attAppRole);
            st.execute("GRANT SELECT ON " + empSchema + ".api_employee_identity_v TO " + attAppRole);
            st.execute("GRANT SELECT ON " + empSchema + ".api_employee_assignment_v TO " + attAppRole);
        }
    }

    private void setupOrgContractViews(Connection conn, String orgSchema, String attAppRole,
                                       List<String> migrations) throws Exception {
        try (Statement st = conn.createStatement()) {
            st.execute("CREATE SCHEMA " + orgSchema);
            st.execute("REVOKE ALL ON SCHEMA " + orgSchema + " FROM PUBLIC");
            st.execute("SET search_path TO " + orgSchema + ", public");
            for (String sql : migrations) {
                st.execute(sql);
            }
            st.execute("CREATE OR REPLACE VIEW " + orgSchema + ".api_org_branch_v "
                    + "WITH (security_barrier = true) AS "
                    + "SELECT s.id, s.code, s.name, s.phone, s.address, s.is_default, s.status, "
                    + "s.created_at, s.updated_at "
                    + "FROM " + orgSchema + ".plg_organization_branches s "
                    + "WHERE s.tenant_id = public.op_plugin_tenant()");
            st.execute("CREATE OR REPLACE VIEW " + orgSchema + ".api_org_department_v "
                    + "WITH (security_barrier = true) AS "
                    + "SELECT s.id, s.branch_id, s.parent_id, s.code, s.name, s.manager_user_id, s.status, "
                    + "s.created_at, s.updated_at "
                    + "FROM " + orgSchema + ".plg_organization_departments s "
                    + "WHERE s.tenant_id = public.op_plugin_tenant()");
            st.execute("REVOKE ALL ON ALL TABLES IN SCHEMA " + orgSchema + " FROM PUBLIC");
            st.execute("GRANT USAGE ON SCHEMA " + orgSchema + " TO " + attAppRole);
            st.execute("GRANT SELECT ON " + orgSchema + ".api_org_branch_v TO " + attAppRole);
            st.execute("GRANT SELECT ON " + orgSchema + ".api_org_department_v TO " + attAppRole);
        }
    }

    @AfterAll
    void cleanup() {
        if (testDb == null) return;
        try (Connection admin = DriverManager.getConnection(jdbcUrl(ADMIN_DB), ADMIN_USER, ADMIN_PASSWORD);
             Statement st = admin.createStatement()) {
            st.execute("DROP DATABASE IF EXISTS " + testDb + " WITH (FORCE)");
            st.execute("DROP ROLE IF EXISTS " + loginRoleA);
            st.execute("DROP ROLE IF EXISTS " + loginRoleB);
            st.execute("DROP ROLE IF EXISTS " + appRoleA);
            st.execute("DROP ROLE IF EXISTS " + appRoleB);
        } catch (SQLException ignored) {
        }
    }

    @BeforeEach
    void setUp() throws Exception {
        try (Connection conn = DriverManager.getConnection(jdbcUrl(testDb), ADMIN_USER, ADMIN_PASSWORD);
             Statement st = conn.createStatement()) {
            for (String s : List.of(attSchemaA, attSchemaB)) {
                for (String t : List.of(
                        "plg_attendance_audit_logs", "plg_attendance_ot_windows",
                        "plg_attendance_leave_balances", "plg_attendance_leave_ledger",
                        "plg_attendance_leave_types", "plg_attendance_requests",
                        "plg_attendance_request_types", "plg_attendance_export_templates",
                        "plg_attendance_timesheet_confirmations", "plg_attendance_timesheets",
                        "plg_attendance_outbox", "plg_attendance_employee_refs",
                        "plg_attendance_records", "plg_attendance_logs",
                        "plg_attendance_shift_assignments", "plg_attendance_shift_definitions",
                        "plg_attendance_devices", "plg_attendance_settings")) {
                    st.executeUpdate("DELETE FROM " + s + "." + t);
                }
            }
            for (String s : List.of(empSchemaA, empSchemaB)) {
                st.executeUpdate("DELETE FROM " + s + ".plg_employee_assignments");
                st.executeUpdate("DELETE FROM " + s + ".plg_employee_profiles");
            }
            for (String s : List.of(orgSchemaA, orgSchemaB)) {
                st.executeUpdate("DELETE FROM " + s + ".plg_organization_departments");
                st.executeUpdate("DELETE FROM " + s + ".plg_organization_branches");
            }
        }

        tenantContext = new MutableTenantContext(tenantA, userA);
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
                String schema = isA ? attSchemaA : attSchemaB;
                return new PluginDbConnectionDescriptor(
                        "1.0", UUID.randomUUID(), tenantId, PLUGIN_KEY, schema, role, 1,
                        PluginDbSettingsStatus.APPLIED, Instant.now().plusSeconds(3600),
                        new PluginDbEndpoint(HOST, PORT, testDb, "disable", role, SecretString.of(password), null),
                        null,
                        new PluginDbSessionSettings(schema + ", pg_catalog", 3000, 10000, 2000, "openerp:att-it"),
                        new PluginDbLimits(2, 1000, 2000));
            }

            @Override
            public void revoke(UUID tenantId, String pluginKey, UUID credentialId, String reason) {
            }
        };
        manager = new PluginDbConnectionManager(settings, provider);
        dbClient = new PluginDbClient(manager, settings, tenantContext);
        direct = new DirectPluginDataAccess(dbClient, (PluginQueryRegistry) null);
        gwAccess = new RealPostgresAttendanceGateway(jdbcUrl(testDb), attSchemaA, attSchemaB,
                tenantA, loginRoleA, loginRoleB, password, tenantContext, settings);
        shadow = new ShadowPluginDataAccess(gwAccess, direct, settings, tenantContext);
        router = new PluginDataAccessRouter(settings, gwAccess, direct, shadow, tenantContext);
        facade = new PluginDataClient(router);

        ObjectMapper mapper = new ObjectMapper();

        auditService = new AttendanceAuditService();
        auditService.client = facade;
        auditService.tenantContext = tenantContext;
        auditService.objectMapper = mapper;

        logService = new AttendanceLogService();
        logService.client = facade;
        logService.tenantContext = tenantContext;
        logService.objectMapper = mapper;

        calcService = new AttendanceCalculationService();
        calcService.client = facade;
        calcService.tenantContext = tenantContext;
        calcService.objectMapper = mapper;

        leaveLedgerService = new LeaveLedgerService();
        leaveLedgerService.client = facade;
        leaveLedgerService.tenantContext = tenantContext;

        requestTypeService = new RequestTypeService();
        requestTypeService.client = facade;
        requestTypeService.tenantContext = tenantContext;
        requestTypeService.objectMapper = mapper;

        mappingExecutor = new RequestMappingExecutor();
        mappingExecutor.client = facade;
        mappingExecutor.tenantContext = tenantContext;
        mappingExecutor.leaveLedgerService = leaveLedgerService;
        mappingExecutor.calculationService = calcService;
        mappingExecutor.objectMapper = mapper;

        requestService = new RequestService();
        requestService.client = facade;
        requestService.tenantContext = tenantContext;
        requestService.requestTypeService = requestTypeService;
        requestService.leaveLedgerService = leaveLedgerService;
        requestService.mappingExecutor = mappingExecutor;
        requestService.objectMapper = mapper;
        requestService.auditService = auditService;

        exportTemplateService = new ExportTemplateService();
        exportTemplateService.client = facade;
        exportTemplateService.tenantContext = tenantContext;
        exportTemplateService.objectMapper = mapper;

        timesheetService = new TimesheetService();
        timesheetService.client = facade;
        timesheetService.tenantContext = tenantContext;
        timesheetService.objectMapper = mapper;
        timesheetService.exportTemplateService = exportTemplateService;
        timesheetService.auditService = auditService;
        timesheetService.calculationService = calcService;

        orgDirectoryService = new OrgDirectoryService();
        orgDirectoryService.client = facade;
        orgDirectoryService.tenantContext = tenantContext;

        reportService = new AttendanceReportService();
        reportService.client = facade;
        reportService.tenantContext = tenantContext;
        reportService.orgDirectory = orgDirectoryService;
    }

    @AfterEach
    void tearDown() {
        if (manager != null) {
            manager.close();
        }
    }

    @Test
    void directOwnSchemaCrossPluginContractViewsShadowParityAndGatewayRollback() throws Exception {
        settings.mode(PluginDataAccessMode.DIRECT);

        // 1. Seed cross-plugin employee & org-structure records in Tenant A (verify api_*_v contract views).
        UUID branchId = seedOrgBranch(orgSchemaA, tenantA, "BR-HN", "Hanoi HQ", true);
        UUID deptId = seedOrgDepartment(orgSchemaA, tenantA, branchId, "DEP-ENG", "Engineering");
        UUID empId = seedEmployeeAndAssignment(empSchemaA, tenantA, "EMP-001", "Nguyen Van A", userA,
                branchId, deptId);
        seedAttendanceEmployeeRef(attSchemaA, tenantA, empId, "EMP-001", "Nguyen Van A", userA,
                branchId, deptId);

        // Cross-plugin read via OrgDirectoryService (api_org_branch_v, api_org_department_v, api_employee_assignment_v).
        Map<UUID, OrgDirectoryService.EmployeeOrg> orgMap = orgDirectoryService.employeeOrg();
        assertTrue(orgMap.containsKey(empId));
        assertEquals("Hanoi HQ", orgMap.get(empId).branchName());
        assertEquals("Engineering", orgMap.get(empId).departmentName());

        // Cross-plugin read via api_employee_identity_v (8 allowlisted columns).
        PluginQueryResult identityRes = facade.query("employee.identity.get",
                AttendanceSqlBuilder.build("employee.identity.get", Map.of("employee_id", empId), tenantA),
                Map.of("employee_id", empId));
        assertEquals(1, identityRes.rows().size());
        assertEquals("EMP-001", identityRes.first().get("employee_code"));
        assertEquals("Nguyen Van A", identityRes.first().get("full_name"));

        // 2. Own-schema attendance lifecycle in DIRECT mode: check-in -> check-out -> leave grant/usage -> request -> timesheet -> export template -> audit.
        CheckInResponse in = logService.checkIn(empId, new CheckInRequest(null), LogSource.WEB, null, null);
        assertNotNull(in.logId());
        assertNotNull(logService.checkOut(empId, LogSource.WEB, null).logId());
        assertEquals(2, logService.listEmployeeLogs(empId, LocalDate.now(), LocalDate.now()).size());

        LeaveTypeDto annualLeave = leaveLedgerService.createLeaveType(new LeaveTypeCreateRequest(
                "ANNUAL", "Annual Leave", true, false, true, false, 5, 12, 12.0, true));
        assertEquals(1, leaveLedgerService.grantLeave(userA,
                new LeaveGrantRequest(List.of(empId), annualLeave.id(), 12.0, null, "Initial grant")));
        LeaveBalanceDto bal = leaveLedgerService.deriveBalance(empId, annualLeave.id());
        assertEquals(12.0, bal.remaining(), 0.01);

        // Submit + approve LEAVE request (executes mapping -> leave usage + attendance.record.upsert).
        RequestDto req = requestService.submitRequest(empId, userA, new RequestSubmitRequest(
                "LEAVE",
                Map.of("leave_type_id", annualLeave.id().toString(),
                        "start_date", LocalDate.now().toString(),
                        "end_date", LocalDate.now().toString(),
                        "days", 1.0),
                Map.of("days", 1.0)));
        RequestDto approved = requestService.fallbackAction(req.id(), userA,
                new FallbackActionRequest(RequestStatus.APPROVED, "OK"));
        assertEquals(RequestStatus.APPROVED, approved.status());
        assertEquals(11.0, leaveLedgerService.deriveBalance(empId, annualLeave.id()).remaining(), 0.01);

        // Timesheet lifecycle + export template.
        LocalDate now = LocalDate.now();
        TimesheetDto ts = timesheetService.createTimesheet(userA,
                new TimesheetCreateRequest(now.getYear(), now.getMonthValue(),
                        TimesheetScopeType.TENANT, null, WageCalcMode.STANDARD_MINUS_UNPAID));
        ts = timesheetService.transitionStep(ts.id(), userA, new TimesheetStepRequest(TimesheetStep.DONE, false));
        ts = timesheetService.lockTimesheet(ts.id(), userA);
        assertNotNull(ts.lockedAt());
        ts = timesheetService.unlockTimesheet(ts.id(), userA, "Correction");
        assertNotNull(ts.unlockedAt());

        exportTemplateService.createTemplate(new ExportTemplateCreateRequest(
                "Payroll CSV",
                List.of(new ExportTemplateColumn("EMPLOYEE_CODE", "Code", 1, true)),
                true));
        assertEquals(1, exportTemplateService.listTemplates().size());
        assertTrue(auditService.list(null, null, 1, 50).getTotalItems() >= 3);
        assertEquals(0, gwAccess.calls.get(), "DIRECT mode must not call gateway");

        // 3. SHADOW_READ parity across own-schema + cross-plugin contract views: fallback=0, mismatch=0.
        settings.mode(PluginDataAccessMode.SHADOW_READ);
        assertEquals(2, logService.listEmployeeLogs(empId, LocalDate.now(), LocalDate.now()).size());
        assertEquals(1, leaveLedgerService.listLeaveTypes(true).size());
        assertEquals(1, exportTemplateService.listTemplates().size());
        assertEquals(1, timesheetService.listTimesheets(now.getYear(), now.getMonthValue(),
                "TENANT", null, 1, 20).getTotalItems());
        assertEquals(1, facade.query("org-structure.branch.list",
                AttendanceSqlBuilder.build("org-structure.branch.list", Map.of("page", 0, "size", 50), tenantA),
                Map.of("page", 0, "size", 50)).totalRows());
        assertEquals(1, facade.query("org-structure.department.list",
                AttendanceSqlBuilder.build("org-structure.department.list", Map.of("page", 0, "size", 50), tenantA),
                Map.of("page", 0, "size", 50)).totalRows());
        assertEquals(1, facade.query("employee.assignment.list",
                AttendanceSqlBuilder.build("employee.assignment.list", Map.of("page", 0, "size", 50), tenantA),
                Map.of("page", 0, "size", 50)).totalRows());
        assertEquals(1, facade.query("employee.identity.list",
                AttendanceSqlBuilder.build("employee.identity.list", Map.of("page", 0, "size", 50), tenantA),
                Map.of("page", 0, "size", 50)).totalRows());
        assertEquals(0L, shadow.fallbackCount(), "SHADOW_READ fallback must be 0");
        assertEquals(0L, shadow.mismatchCount(), "SHADOW_READ mismatch must be 0");

        // 4. Rollback to GATEWAY continues cleanly.
        int gwBefore = gwAccess.calls.get();
        settings.mode(PluginDataAccessMode.GATEWAY);
        assertEquals(1, exportTemplateService.listTemplates().size());
        assertEquals(gwBefore + 1, gwAccess.calls.get());
    }

    @Test
    void tenantIsolationAndBaseTablesDenied403() throws Exception {
        settings.mode(PluginDataAccessMode.DIRECT);
        tenantContext.use(tenantA, userA);
        settings.tenantId(tenantA);

        UUID branchA = seedOrgBranch(orgSchemaA, tenantA, "BR-A", "Branch A", true);
        UUID deptA = seedOrgDepartment(orgSchemaA, tenantA, branchA, "DEP-A", "Dept A");
        seedEmployeeAndAssignment(empSchemaA, tenantA, "EMP-A", "Alice A", userA, branchA, deptA);
        leaveLedgerService.createLeaveType(new LeaveTypeCreateRequest(
                "AL-A", "Annual A", true, false, true, false, 0, null, 12.0, true));
        assertEquals(1, leaveLedgerService.listLeaveTypes(true).size());

        // Base tables in producer schemas MUST return 403 PLUGIN_DB_PERMISSION_DENIED.
        for (String forbiddenTable : List.of(
                empSchemaA + ".plg_employee_profiles",
                empSchemaA + ".plg_employee_assignments",
                orgSchemaA + ".plg_organization_branches",
                orgSchemaA + ".plg_organization_departments")) {
            ApiException denied = assertThrows(ApiException.class, () ->
                    dbClient.queryMaps("SELECT id FROM " + forbiddenTable));
            assertEquals(403, denied.getStatusCode(), "Expected 403 for " + forbiddenTable);
            assertEquals(PluginDbErrorCode.PLUGIN_DB_PERMISSION_DENIED, denied.getCode());
        }

        // Tenant B cannot see Tenant A's rows and is denied direct access to Tenant A's schemas.
        tenantContext.use(tenantB, userA);
        settings.tenantId(tenantB);
        assertEquals(0, leaveLedgerService.listLeaveTypes(true).size());
        assertTrue(orgDirectoryService.employeeOrg().isEmpty());

        ApiException crossTenantDenied = assertThrows(ApiException.class, () ->
                dbClient.queryMaps("SELECT id FROM " + attSchemaA + ".plg_attendance_leave_types"));
        assertEquals(403, crossTenantDenied.getStatusCode());
        assertEquals(PluginDbErrorCode.PLUGIN_DB_PERMISSION_DENIED, crossTenantDenied.getCode());
    }

    private UUID seedOrgBranch(String schema, UUID tenantId, String code, String name, boolean isDefault)
            throws SQLException {
        try (Connection conn = DriverManager.getConnection(jdbcUrl(testDb), ADMIN_USER, ADMIN_PASSWORD);
             PreparedStatement ps = conn.prepareStatement(
                     "INSERT INTO " + schema + ".plg_organization_branches (tenant_id, code, name, is_default, status) "
                             + "VALUES (?, ?, ?, ?, 'ACTIVE') RETURNING id")) {
            ps.setObject(1, tenantId);
            ps.setString(2, code);
            ps.setString(3, name);
            ps.setBoolean(4, isDefault);
            try (ResultSet rs = ps.executeQuery()) {
                rs.next();
                return rs.getObject(1, UUID.class);
            }
        }
    }

    private UUID seedOrgDepartment(String schema, UUID tenantId, UUID branchId, String code, String name)
            throws SQLException {
        try (Connection conn = DriverManager.getConnection(jdbcUrl(testDb), ADMIN_USER, ADMIN_PASSWORD);
             PreparedStatement ps = conn.prepareStatement(
                     "INSERT INTO " + schema + ".plg_organization_departments (tenant_id, branch_id, code, name, status) "
                             + "VALUES (?, ?, ?, ?, 'ACTIVE') RETURNING id")) {
            ps.setObject(1, tenantId);
            ps.setObject(2, branchId);
            ps.setString(3, code);
            ps.setString(4, name);
            try (ResultSet rs = ps.executeQuery()) {
                rs.next();
                return rs.getObject(1, UUID.class);
            }
        }
    }

    private UUID seedEmployeeAndAssignment(String schema, UUID tenantId, String code, String fullName,
                                           UUID userId, UUID branchId, UUID deptId) throws SQLException {
        try (Connection conn = DriverManager.getConnection(jdbcUrl(testDb), ADMIN_USER, ADMIN_PASSWORD)) {
            UUID empId;
            try (PreparedStatement ps = conn.prepareStatement(
                    "INSERT INTO " + schema + ".plg_employee_profiles "
                            + "(tenant_id, employee_code, full_name, user_id, status, employee_type) "
                            + "VALUES (?, ?, ?, ?, 'ACTIVE', 'EMPLOYEE') RETURNING id")) {
                ps.setObject(1, tenantId);
                ps.setString(2, code);
                ps.setString(3, fullName);
                ps.setObject(4, userId);
                try (ResultSet rs = ps.executeQuery()) {
                    rs.next();
                    empId = rs.getObject(1, UUID.class);
                }
            }
            try (PreparedStatement ps = conn.prepareStatement(
                    "INSERT INTO " + schema + ".plg_employee_assignments "
                            + "(tenant_id, employee_id, branch_id, department_id, job_title, is_primary, valid_from, status) "
                            + "VALUES (?, ?, ?, ?, 'Engineer', true, CURRENT_DATE, 'ACTIVE')")) {
                ps.setObject(1, tenantId);
                ps.setObject(2, empId);
                ps.setObject(3, branchId);
                ps.setObject(4, deptId);
                ps.executeUpdate();
            }
            return empId;
        }
    }

    private void seedAttendanceEmployeeRef(String schema, UUID tenantId, UUID empId, String code, String name,
                                           UUID userId, UUID branchId, UUID deptId) throws SQLException {
        try (Connection conn = DriverManager.getConnection(jdbcUrl(testDb), ADMIN_USER, ADMIN_PASSWORD);
             PreparedStatement ps = conn.prepareStatement(
                     "INSERT INTO " + schema + ".plg_attendance_employee_refs "
                             + "(tenant_id, employee_id, employee_code, full_name, user_id, primary_branch_id, "
                             + "primary_department_id, employment_status) VALUES (?, ?, ?, ?, ?, ?, ?, 'ACTIVE')")) {
            ps.setObject(1, tenantId);
            ps.setObject(2, empId);
            ps.setString(3, code);
            ps.setString(4, name);
            ps.setObject(5, userId);
            ps.setObject(6, branchId);
            ps.setObject(7, deptId);
            ps.executeUpdate();
        }
    }

    private static String readPluginMigration(String plugin, String file) throws Exception {
        Path p = "attendance".equals(plugin) ? Path.of("migrations", file) : Path.of("..", plugin, "migrations", file);
        if (!Files.exists(p)) {
            p = Path.of("plugins", plugin, "migrations", file);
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

    private static final class RealPostgresAttendanceGateway extends GatewayPluginDataAccess {
        private final String jdbcUrl;
        private final String schemaA;
        private final String schemaB;
        private final UUID tenantA;
        private final String loginRoleA;
        private final String loginRoleB;
        private final String password;
        private final MutableTenantContext ctx;
        final AtomicInteger calls = new AtomicInteger();

        RealPostgresAttendanceGateway(String jdbcUrl, String schemaA, String schemaB,
                                      UUID tenantA, String loginRoleA, String loginRoleB, String password,
                                      MutableTenantContext ctx, PluginDataSettings settings) {
            super(null, settings);
            this.jdbcUrl = jdbcUrl;
            this.schemaA = schemaA;
            this.schemaB = schemaB;
            this.tenantA = tenantA;
            this.loginRoleA = loginRoleA;
            this.loginRoleB = loginRoleB;
            this.password = password;
            this.ctx = ctx;
        }

        @Override
        public PluginQueryResult query(String queryId, Map<String, ?> params, boolean primary,
                                       String idempotencyKey) {
            calls.incrementAndGet();
            return runSql(AttendanceSqlBuilder.build(queryId, params, ctx.tenantId()));
        }

        @Override
        public PluginQueryResult query(String queryId, PluginSqlQuery sql, Map<String, ?> gatewayParams,
                                       boolean primary) {
            return query(queryId, gatewayParams, primary, null);
        }

        @Override
        public PluginQueryResult write(String queryId, PluginSqlQuery sql, Map<String, ?> gatewayParams) {
            calls.incrementAndGet();
            return runSql(AttendanceSqlBuilder.build(queryId, gatewayParams, ctx.tenantId()));
        }

        private PluginQueryResult runSql(PluginSqlQuery sql) {
            boolean isA = tenantA.equals(ctx.tenantId());
            String schema = isA ? schemaA : schemaB;
            String role = isA ? loginRoleA : loginRoleB;
            try (Connection conn = DriverManager.getConnection(jdbcUrl, role, password)) {
                try (Statement st = conn.createStatement()) {
                    st.execute("SET search_path TO " + schema + ", pg_catalog");
                }
                List<Map<String, Object>> rows = executeRows(conn, sql.sql(), sql.args());
                long total = rows.size();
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
            if (v == null) return null;
            if (v instanceof Timestamp ts) return ts.toInstant().toString();
            if (v instanceof OffsetDateTime odt) return odt.toInstant().toString();
            if (v instanceof LocalDateTime ldt) return ldt.toInstant(ZoneOffset.UTC).toString();
            if (v instanceof LocalDate ld) return ld.toString();
            if (v instanceof java.sql.Date d) return d.toLocalDate().toString();
            if (v instanceof java.sql.Time t) return t.toLocalTime().toString();
            if (v instanceof UUID u) return u.toString();
            if (v instanceof byte[] b) return Base64.getEncoder().encodeToString(b);
            if (v instanceof PGobject pg) return pg.getValue();
            return v;
        }
    }
}
