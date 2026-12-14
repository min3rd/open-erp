package com.vn9melody.openerp.plugins.inappnotification.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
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
import com.vn9melody.openerp.plugin.sdk.runtime.TenantContext;
import com.vn9melody.openerp.plugins.inappnotification.dto.CreateNotificationRequest;
import com.vn9melody.openerp.plugins.inappnotification.dto.NotificationDto;
import com.vn9melody.openerp.plugins.inappnotification.dto.NotificationPreferenceDto;
import com.vn9melody.openerp.plugins.inappnotification.dto.NotificationSettingsDto;
import com.vn9melody.openerp.plugins.inappnotification.dto.PreferenceRequest;
import com.vn9melody.openerp.plugins.inappnotification.dto.SaveNotificationSettingsRequest;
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
 * {@code in-app-notification} (Tranche T1): proves DIRECT read/write,
 * SHADOW_READ parity (fallback=0, mismatch=0), GATEWAY rollback, and Tenant A/B
 * isolation against real migrations {@code V1.0.0..V1.0.2}.
 */
@TestInstance(TestInstance.Lifecycle.PER_CLASS)
class NotificationDualModePostgresIntegrationTest {

    private static final String HOST = env("OPENERP_PG_HOST", "localhost");
    private static final int PORT = Integer.parseInt(env("OPENERP_PG_PORT", "5432"));
    private static final String ADMIN_DB = env("OPENERP_PG_ADMIN_DB", "openerp_dev");
    private static final String ADMIN_USER = env("OPENERP_PG_USER", "openerp");
    private static final String ADMIN_PASSWORD = env("OPENERP_PG_PASSWORD", "openerp_dev_password");
    private static final String PLUGIN_KEY = "in-app-notification";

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
    private NotificationService service;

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
        tenantA = UUID.fromString("a1111111-1111-4111-8111-" + tail);
        tenantB = UUID.fromString("b2222222-2222-4222-8222-" + tail);
        schemaA = "tenant_" + tenantA.toString().substring(0, 8) + "_notif";
        schemaB = "tenant_" + tenantB.toString().substring(0, 8) + "_notif";
        appRoleA = schemaA + "_app";
        appRoleB = schemaB + "_app";
        loginRoleA = "pdb_notif_a_" + suffix;
        loginRoleB = "pdb_notif_b_" + suffix;
        password = "NotifTest-" + suffix + "!";
        testDb = "notif_s21_" + suffix;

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
                    "V1.0.0__initial_schema.sql",
                    "V1.0.1__tenant_notification_settings.sql",
                    "V1.0.2__nullable_tenant_overrides.sql")) {
                st.execute(readMigration(file));
            }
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
                st.executeUpdate("DELETE FROM " + s + ".plg_in_app_notification_notifications");
                st.executeUpdate("DELETE FROM " + s + ".plg_in_app_notification_preferences");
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
                        new PluginDbSessionSettings(schema + ", pg_catalog", 3000, 10000, 2000, "openerp:notif-it"),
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
        service = new NotificationService();
        service.client = new PluginDataClient(router);
        service.context = tenantContext;
    }

    @AfterEach
    void tearDown() {
        if (manager != null) {
            manager.close();
        }
    }

    @Test
    void directReadWriteShadowParityAndGatewayRollback() {
        UUID userId = tenantContext.userId();

        // 1. DIRECT writes & reads across all 10 descriptors.
        settings.mode(PluginDataAccessMode.DIRECT);
        NotificationDto n1 = service.create(new CreateNotificationRequest(
                userId, "User One", "Title 1", "Body 1", "INFO"));
        NotificationDto n2 = service.create(new CreateNotificationRequest(
                userId, "User One", "Title 2", "Body 2", "WARN"));
        assertNotNull(n1.id());
        assertNotNull(n2.id());
        assertEquals(0, gateway.calls.get());

        List<NotificationDto> mine = service.listMine();
        assertEquals(2, mine.size());
        assertEquals(1, service.markRead(n1.id()));
        assertEquals(1, service.markAllRead());

        NotificationPreferenceDto prefCreated = service.savePreferences(new PreferenceRequest(true, true, "WARN"));
        assertTrue(prefCreated.channelEmail());
        assertEquals("WARN", prefCreated.levelMin());
        NotificationPreferenceDto prefUpdated = service.savePreferences(new PreferenceRequest(false, true, "ERROR"));
        assertFalse(prefUpdated.channelEmail());
        assertEquals("ERROR", prefUpdated.levelMin());
        assertEquals("ERROR", service.preferences().levelMin());

        NotificationSettingsDto settingsCreated = service.saveSettings(
                new SaveNotificationSettingsRequest("Acme Alerts", "support@acme.test", true, true, "INFO"));
        assertEquals("Acme Alerts", settingsCreated.displayName());
        NotificationSettingsDto settingsUpdated = service.saveSettings(
                new SaveNotificationSettingsRequest("Acme Alerts v2", "ops@acme.test", false, true, "WARN"));
        assertEquals("Acme Alerts v2", settingsUpdated.displayName());
        assertEquals("Acme Alerts v2", service.settings().displayName());
        assertEquals(0, gateway.calls.get());

        // 2. SHADOW_READ parity: fallback=0, mismatch=0 across all 3 read queries.
        settings.mode(PluginDataAccessMode.SHADOW_READ);
        assertEquals(2, service.listMine().size());
        assertEquals("ERROR", service.preferences().levelMin());
        assertEquals("Acme Alerts v2", service.settings().displayName());
        assertEquals(0L, shadow.fallbackCount(), "SHADOW_READ fallback must be 0");
        assertEquals(0L, shadow.mismatchCount(), "SHADOW_READ mismatch must be 0");
        assertTrue(gateway.calls.get() >= 3);

        // 3. Rollback to GATEWAY: reads continue seamlessly via gateway.
        int callsBeforeRollback = gateway.calls.get();
        settings.mode(PluginDataAccessMode.GATEWAY);
        assertEquals(2, service.listMine().size());
        assertEquals("Acme Alerts v2", service.settings().displayName());
        assertEquals(callsBeforeRollback + 2, gateway.calls.get());
    }

    @Test
    void tenantIsolationPreventsCrossTenantReadWriteAndSchemaAccess() {
        UUID userA = tenantContext.userId();
        settings.mode(PluginDataAccessMode.DIRECT);
        NotificationDto createdA = service.create(new CreateNotificationRequest(
                userA, "User A", "Secret A", "Confidential", "ERROR"));
        service.saveSettings(new SaveNotificationSettingsRequest("Tenant A Org", "a@test", true, true, "WARN"));

        // Switch to Tenant B (even reusing the same user UUID) -> 0 rows visible and markRead returns 404.
        tenantContext.use(tenantB, userA);
        assertTrue(service.listMine().isEmpty());
        assertEquals(null, service.settings().displayName());
        ApiException notFound = assertThrows(ApiException.class, () -> service.markRead(createdA.id()));
        assertEquals(404, notFound.getStatusCode());

        // Direct SQL attempt from Tenant B role against Tenant A schema fails with 403 permission denied.
        ApiException denied = assertThrows(ApiException.class, () -> direct.query(
                "cross.schema.probe",
                PluginSqlQuery.read("SELECT id FROM " + schemaA + ".plg_in_app_notification_notifications"),
                Map.of()));
        assertEquals(403, denied.getStatusCode());
        assertEquals(PluginDbErrorCode.PLUGIN_DB_PERMISSION_DENIED, denied.getCode());
    }

    private static String readMigration(String file) throws Exception {
        Path p = Path.of("migrations", file);
        if (!Files.exists(p)) {
            p = Path.of("plugins", "in-app-notification", "migrations", file);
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
            String schema = tenantA.equals(ctx.tenantId()) ? schemaA : schemaB;
            try (Connection conn = DriverManager.getConnection(jdbcUrl, ADMIN_USER, ADMIN_PASSWORD)) {
                return switch (queryId) {
                    case "notification.list" -> runPaged(conn,
                            "SELECT id, recipient_id, recipient_text, title, body, level, read_at, created_at "
                                    + "FROM " + schema + ".plg_in_app_notification_notifications "
                                    + "WHERE tenant_id = ? AND recipient_id = ? ORDER BY created_at DESC LIMIT 20 OFFSET 0",
                            "SELECT count(*) FROM " + schema + ".plg_in_app_notification_notifications "
                                    + "WHERE tenant_id = ? AND recipient_id = ?",
                            ctx.tenantId(), params.get("recipient_id"));
                    case "preference.get" -> runPaged(conn,
                            "SELECT id, user_id, channel_email, channel_in_app, level_min, updated_at "
                                    + "FROM " + schema + ".plg_in_app_notification_preferences "
                                    + "WHERE tenant_id = ? AND user_id = ? ORDER BY id ASC LIMIT 1 OFFSET 0",
                            "SELECT count(*) FROM " + schema + ".plg_in_app_notification_preferences "
                                    + "WHERE tenant_id = ? AND user_id = ?",
                            ctx.tenantId(), params.get("user_id"));
                    case "settings.get" -> runPaged(conn,
                            "SELECT id, display_name, support_email, channel_email, channel_in_app, level_min, updated_at "
                                    + "FROM " + schema + ".plg_in_app_notification_preferences "
                                    + "WHERE tenant_id = ? AND scope = ? ORDER BY id ASC LIMIT 1 OFFSET 0",
                            "SELECT count(*) FROM " + schema + ".plg_in_app_notification_preferences "
                                    + "WHERE tenant_id = ? AND scope = ?",
                            ctx.tenantId(), params.get("scope"));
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
            if (v instanceof Number || v instanceof Boolean || v instanceof String) {
                return v;
            }
            return String.valueOf(v);
        }
    }
}
