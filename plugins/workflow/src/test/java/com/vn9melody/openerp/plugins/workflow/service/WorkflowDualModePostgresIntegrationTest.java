package com.vn9melody.openerp.plugins.workflow.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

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
import com.vn9melody.openerp.plugin.sdk.event.PluginEventPublisher;
import com.vn9melody.openerp.plugin.sdk.runtime.TenantContext;
import com.vn9melody.openerp.plugins.workflow.dto.WorkflowDefinitionDto;
import com.vn9melody.openerp.plugins.workflow.model.WorkflowInstance;
import com.vn9melody.openerp.plugins.workflow.model.WorkflowTask;
import com.vn9melody.openerp.plugins.workflow.resource.WorkflowInternalResource;
import com.vn9melody.openerp.plugins.workflow.resource.WorkflowResource;
import java.lang.reflect.Field;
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
 * TASK-625 / TASK-626 real PostgreSQL 16 integration test for {@code workflow}
 * (Tranche T2): applies {@code V1.0.0__workflow_schema.sql} on disposable tenant
 * schemas and proves DIRECT read/write across all descriptors, SHADOW_READ
 * parity ({@code fallback=0}, {@code mismatch=0}), GATEWAY rollback, and
 * Tenant A/B isolation + 403 cross-schema denial.
 */
@TestInstance(TestInstance.Lifecycle.PER_CLASS)
class WorkflowDualModePostgresIntegrationTest {

    private static final String HOST = env("OPENERP_PG_HOST", "localhost");
    private static final int PORT = Integer.parseInt(env("OPENERP_PG_PORT", "5432"));
    private static final String ADMIN_DB = env("OPENERP_PG_ADMIN_DB", "openerp_dev");
    private static final String ADMIN_USER = env("OPENERP_PG_USER", "openerp");
    private static final String ADMIN_PASSWORD = env("OPENERP_PG_PASSWORD", "openerp_dev_password");
    private static final String PLUGIN_KEY = "workflow";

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
    private RealPostgresWorkflowGateway gwAccess;
    private ShadowPluginDataAccess shadow;
    private PluginDataAccessRouter router;
    private PluginDataClient facade;

    private WorkflowDefinitionService definitionService;
    private WorkflowEngineService engineService;
    private WorkflowTriggerService triggerService;
    private WorkflowResource workflowResource;
    private WorkflowInternalResource internalResource;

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
        tenantA = UUID.fromString("a5555555-1111-4111-8111-" + tail);
        tenantB = UUID.fromString("b6666666-2222-4222-8222-" + tail);
        schemaA = "tenant_" + tenantA.toString().substring(0, 8) + "_workflow";
        schemaB = "tenant_" + tenantB.toString().substring(0, 8) + "_workflow";
        appRoleA = schemaA + "_app";
        appRoleB = schemaB + "_app";
        loginRoleA = "pdb_wf_a_" + suffix;
        loginRoleB = "pdb_wf_b_" + suffix;
        password = "WfTest-" + suffix + "!";
        testDb = "wf_s21_" + suffix;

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

        String migration = Files.readString(Path.of("migrations", "V1.0.0__workflow_schema.sql"),
                StandardCharsets.UTF_8);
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
            setupSchema(conn, schemaA, appRoleA, migration);
            setupSchema(conn, schemaB, appRoleB, migration);
        }
    }

    private void setupSchema(Connection conn, String schema, String appRole, String migration) throws Exception {
        try (Statement st = conn.createStatement()) {
            st.execute("CREATE SCHEMA " + schema);
            st.execute("REVOKE ALL ON SCHEMA " + schema + " FROM PUBLIC");
            st.execute("GRANT USAGE ON SCHEMA " + schema + " TO " + appRole);
            st.execute("SET search_path TO " + schema + ", public");
            st.execute(migration);
            st.execute("GRANT SELECT, INSERT, UPDATE, DELETE ON ALL TABLES IN SCHEMA " + schema + " TO " + appRole);
        }
    }

    @AfterAll
    void cleanup() throws Exception {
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
                st.executeUpdate("DELETE FROM " + s + ".plg_workflow_events");
                st.executeUpdate("DELETE FROM " + s + ".plg_workflow_tasks");
                st.executeUpdate("DELETE FROM " + s + ".plg_workflow_triggers");
                st.executeUpdate("DELETE FROM " + s + ".plg_workflow_instances");
                st.executeUpdate("DELETE FROM " + s + ".plg_workflow_definitions");
                st.executeUpdate("DELETE FROM " + s + ".plg_workflow_webhook_endpoints");
            }
        }
        UUID actorUser = UUID.fromString("11111111-aaaa-4aaa-8aaa-111111111111");
        tenantContext = new MutableTenantContext(tenantA, actorUser);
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
                        new PluginDbSessionSettings(schema + ", pg_catalog", 3000, 10000, 2000, "openerp:wf-it"),
                        new PluginDbLimits(2, 1000, 2000));
            }

            @Override
            public void revoke(UUID tenantId, String pluginKey, UUID credentialId, String reason) {
            }
        };
        manager = new PluginDbConnectionManager(settings, provider);
        dbClient = new PluginDbClient(manager, settings, tenantContext);
        direct = new DirectPluginDataAccess(dbClient, (PluginQueryRegistry) null);
        gwAccess = new RealPostgresWorkflowGateway(jdbcUrl(testDb), schemaA, schemaB, tenantA, tenantContext, settings);
        shadow = new ShadowPluginDataAccess(gwAccess, direct, settings, tenantContext);
        router = new PluginDataAccessRouter(settings, gwAccess, direct, shadow, tenantContext);
        facade = new PluginDataClient(router);

        PluginEventPublisher noopPublisher = new PluginEventPublisher() {
            @Override
            public boolean publish(String eventType, String entity, String aggregateId,
                                   Object payload, String idempotencyKey) {
                return false;
            }
        };

        definitionService = new WorkflowDefinitionService();
        definitionService.client = facade;
        definitionService.context = tenantContext;

        engineService = new WorkflowEngineService();
        engineService.client = facade;
        engineService.context = tenantContext;
        engineService.eventPublisher = noopPublisher;

        triggerService = new WorkflowTriggerService();
        triggerService.client = facade;
        triggerService.context = tenantContext;
        triggerService.engineService = engineService;

        workflowResource = new WorkflowResource();
        setField(workflowResource, "service", definitionService);
        setField(workflowResource, "engineService", engineService);
        setField(workflowResource, "client", facade);
        setField(workflowResource, "context", tenantContext);

        internalResource = new WorkflowInternalResource();
        setField(internalResource, "engineService", engineService);
        setField(internalResource, "triggerService", triggerService);
        setField(internalResource, "client", facade);
        setField(internalResource, "context", tenantContext);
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
        UUID approver1 = UUID.fromString("22222222-aaaa-4aaa-8aaa-222222222222");
        UUID approver2 = UUID.fromString("33333333-aaaa-4aaa-8aaa-333333333333");
        UUID initiator = UUID.fromString("44444444-aaaa-4aaa-8aaa-444444444444");

        // 1. Bootstrap default employee-profile-change definition + create & publish custom definition.
        internalResource.bootstrapTenant();
        Map<String, Object> doc = Map.of("nodes", List.of(
                Map.of("id", "start", "type", "START", "next", "step_1"),
                Map.of("id", "step_1", "type", "APPROVAL",
                        "approval_mode", "ANY_ONE",
                        "assignment", Map.of("kind", "USER", "user_id", approver1.toString()),
                        "sla", Map.of("due_hours", -1),
                        "next", "end"),
                Map.of("id", "end", "type", "END", "outcome", "APPROVED")));
        WorkflowDefinitionDto draft = definitionService.create("leave-approval", doc);
        WorkflowDefinitionDto published = definitionService.publish(draft.id());
        assertEquals("PUBLISHED", published.status());
        assertEquals(2, definitionService.list().size());

        // 2. Trigger insert + Event Hub trigger delivery -> opens instance idempotently.
        var triggerResp = workflowResource.createTrigger(
                new WorkflowResource.SaveTriggerRequest(published.id().toString(), "employee", "Leave", "leave.created"));
        UUID triggerId = UUID.fromString(String.valueOf(triggerResp.getData().get("id")));
        assertEquals(1, workflowResource.triggers().getData().getItems().size());

        int opened = triggerService.handle("evt-1", "leave.created", "employee", "Leave", "agg-1",
                Map.of("entity", Map.of("days", 2)));
        assertEquals(1, opened);

        // 3. Open explicit API instance + idempotent replay + SLA scan + task actions (CLAIM -> REASSIGN -> APPROVE).
        WorkflowInstance inst = engineService.open("leave-approval",
                Map.of("vars", Map.of("amount", 100)), "API", "idem-001",
                Map.of("plugin", "form"), initiator);
        WorkflowInstance replay = engineService.open("leave-approval",
                Map.of("vars", Map.of("amount", 100)), "API", "idem-001",
                Map.of("plugin", "form"), initiator);
        assertEquals(inst.id(), replay.id());

        // SLA scan marks past-due tasks overdue.
        assertTrue(engineService.scanSla() >= 1);

        // Inbox & progress reads.
        tenantContext.userId = approver1;
        List<WorkflowTask> inbox = workflowResource.inbox("MINE").getData().getItems();
        assertTrue(inbox.size() >= 1);
        WorkflowTask targetTask = inbox.stream()
                .filter(t -> inst.id().equals(t.instanceId()))
                .findFirst().orElseThrow();
        engineService.act(targetTask.id(), approver1, "CLAIM", null, null, null);
        engineService.act(targetTask.id(), approver1, "REASSIGN", "delegate", null, approver2);
        WorkflowTask done = engineService.act(targetTask.id(), approver2, "APPROVE", "looks good", null, null);
        assertEquals("COMPLETED", done.status());

        Map<String, Object> progress = workflowResource.progress(inst.id()).getData();
        assertNotNull(progress.get("instance"));
        assertEquals(2, workflowResource.instances().getData().getItems().size());

        // Webhook & trigger.delete descriptors.
        var wh = facade.write("webhook.insert",
                WorkflowSqlBuilder.build("webhook.insert",
                        Map.of("name", "Hook A", "path_token", "tok-abc", "secret_hash", "hash-1", "enabled", true),
                        tenantA),
                Map.of("name", "Hook A", "path_token", "tok-abc", "secret_hash", "hash-1", "enabled", true));
        UUID webhookId = UUID.fromString(String.valueOf(wh.first().get("id")));
        facade.write("webhook.rotate",
                WorkflowSqlBuilder.build("webhook.rotate",
                        Map.of("id", webhookId, "secret_hash", "hash-2", "rotated_at", OffsetDateTime.now()),
                        tenantA),
                Map.of("id", webhookId, "secret_hash", "hash-2", "rotated_at", OffsetDateTime.now()));
        assertEquals(1, facade.query("webhook.get_by_path",
                WorkflowSqlBuilder.build("webhook.get_by_path", Map.of("path_token", "tok-abc"), tenantA),
                Map.of("path_token", "tok-abc")).rows().size());
        assertEquals(1, facade.query("webhook.list",
                WorkflowSqlBuilder.build("webhook.list", Map.of(), tenantA),
                Map.of()).rows().size());
        assertEquals(0, gwAccess.calls.get());

        // 4. SHADOW_READ parity across all 13 READ descriptors: fallback=0, mismatch=0!
        settings.mode(PluginDataAccessMode.SHADOW_READ);
        assertEquals(2, definitionService.list().size());
        assertNotNull(definitionService.get(published.id()));
        assertNotNull(internalResource.progress(inst.id()).getData());
        assertEquals(2, workflowResource.instances().getData().getItems().size());
        assertEquals(1, workflowResource.triggers().getData().getItems().size());
        workflowResource.inbox("ALL");
        facade.query("instance.by_idem",
                WorkflowSqlBuilder.build("instance.by_idem", Map.of("idempotency_key", "idem-001"), tenantA),
                Map.of("idempotency_key", "idem-001"));
        facade.query("definition.latest",
                WorkflowSqlBuilder.build("definition.latest",
                        Map.of("key", "leave-approval", "status", "PUBLISHED"), tenantA),
                Map.of("key", "leave-approval", "status", "PUBLISHED"));
        facade.query("task.get",
                WorkflowSqlBuilder.build("task.get", Map.of("id", targetTask.id()), tenantA),
                Map.of("id", targetTask.id()));
        facade.query("webhook.get_by_path",
                WorkflowSqlBuilder.build("webhook.get_by_path", Map.of("path_token", "tok-abc"), tenantA),
                Map.of("path_token", "tok-abc"));
        facade.query("webhook.list",
                WorkflowSqlBuilder.build("webhook.list", Map.of(), tenantA),
                Map.of());
        assertEquals(0L, shadow.fallbackCount(), "SHADOW_READ fallback must be 0");
        assertEquals(0L, shadow.mismatchCount(), "SHADOW_READ mismatch must be 0");

        // Trigger delete in DIRECT.
        settings.mode(PluginDataAccessMode.DIRECT);
        var del = facade.write("trigger.delete",
                WorkflowSqlBuilder.build("trigger.delete", Map.of("id", triggerId), tenantA),
                Map.of("id", triggerId));
        assertEquals(triggerId.toString(), String.valueOf(del.first().get("id")));

        // 5. Rollback to GATEWAY continues cleanly.
        int gwBefore = gwAccess.calls.get();
        settings.mode(PluginDataAccessMode.GATEWAY);
        assertEquals(2, definitionService.list().size());
        assertEquals(2, workflowResource.instances().getData().getItems().size());
        assertEquals(gwBefore + 2, gwAccess.calls.get());
    }

    @Test
    void tenantIsolationAndCrossSchemaDenied() {
        settings.mode(PluginDataAccessMode.DIRECT);
        Map<String, Object> doc = Map.of("nodes", List.of(
                Map.of("id", "start", "type", "START", "next", "end"),
                Map.of("id", "end", "type", "END", "outcome", "APPROVED")));

        tenantContext.tenantId = tenantA;
        settings.tenantId(tenantA);
        definitionService.create("only-a", doc);
        assertEquals(1, definitionService.list().size());

        tenantContext.tenantId = tenantB;
        settings.tenantId(tenantB);
        assertEquals(0, definitionService.list().size());
        definitionService.create("only-b", doc);
        assertEquals(1, definitionService.list().size());

        // Role A attempting to read Tenant B schema -> PostgreSQL permission denied -> 403 PLUGIN_DB_PERMISSION_DENIED.
        tenantContext.tenantId = tenantA;
        settings.tenantId(tenantA);
        ApiException denied = assertThrows(ApiException.class, () ->
                dbClient.queryMaps("SELECT id FROM " + schemaB + ".plg_workflow_definitions"));
        assertEquals(403, denied.getStatusCode());
        assertEquals(PluginDbErrorCode.PLUGIN_DB_PERMISSION_DENIED, denied.getCode());
    }

    private static void setField(Object target, String name, Object value) throws Exception {
        Field f = target.getClass().getDeclaredField(name);
        f.setAccessible(true);
        f.set(target, value);
    }

    private static String jdbcUrl(String db) {
        return "jdbc:postgresql://" + HOST + ":" + PORT + "/" + db;
    }

    private static String env(String key, String fallback) {
        String value = System.getenv(key);
        return value == null || value.isBlank() ? fallback : value;
    }

    private static final class MutableTenantContext extends TenantContext {
        UUID tenantId;
        UUID userId;

        MutableTenantContext(UUID tenantId, UUID userId) {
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

    private static final class RealPostgresWorkflowGateway extends GatewayPluginDataAccess {
        private final String jdbcUrl;
        private final String schemaA;
        private final String schemaB;
        private final UUID tenantA;
        private final TenantContext context;
        final AtomicInteger calls = new AtomicInteger();

        RealPostgresWorkflowGateway(String jdbcUrl, String schemaA, String schemaB, UUID tenantA,
                                    TenantContext context, PluginDataSettings settings) {
            super(null, settings);
            this.jdbcUrl = jdbcUrl;
            this.schemaA = schemaA;
            this.schemaB = schemaB;
            this.tenantA = tenantA;
            this.context = context;
        }

        @Override
        public PluginQueryResult query(String queryId, Map<String, ?> params, boolean primary, String idempotencyKey) {
            calls.incrementAndGet();
            return runSql(WorkflowSqlBuilder.build(queryId, params, context.tenantId()));
        }

        @Override
        public PluginQueryResult query(String queryId, PluginSqlQuery sql, Map<String, ?> gatewayParams,
                                       boolean primary) {
            return query(queryId, gatewayParams, primary, null);
        }

        @Override
        public PluginQueryResult write(String queryId, PluginSqlQuery sql, Map<String, ?> gatewayParams) {
            calls.incrementAndGet();
            return runSql(WorkflowSqlBuilder.build(queryId, gatewayParams, context.tenantId()));
        }

        private PluginQueryResult runSql(PluginSqlQuery sql) {
            String schema = tenantA.equals(context.tenantId()) ? schemaA : schemaB;
            try (Connection conn = DriverManager.getConnection(jdbcUrl, ADMIN_USER, ADMIN_PASSWORD)) {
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
