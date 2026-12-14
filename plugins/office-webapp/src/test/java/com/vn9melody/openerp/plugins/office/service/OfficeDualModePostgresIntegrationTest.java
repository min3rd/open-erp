package com.vn9melody.openerp.plugins.office.service;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.vn9melody.openerp.plugin.sdk.api.ApiException;
import com.vn9melody.openerp.plugin.sdk.data.DirectPluginDataAccess;
import com.vn9melody.openerp.plugin.sdk.data.GatewayPluginDataAccess;
import com.vn9melody.openerp.plugin.sdk.data.PluginDataAccessMode;
import com.vn9melody.openerp.plugin.sdk.data.PluginDataAccessRouter;
import com.vn9melody.openerp.plugin.sdk.data.PluginDataBatchStatement;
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
import com.vn9melody.openerp.plugins.office.dto.CreateOfficeDocumentRequest;
import com.vn9melody.openerp.plugins.office.dto.OfficeDocumentDto;
import com.vn9melody.openerp.plugins.office.dto.OfficeDocumentPermissionDto;
import com.vn9melody.openerp.plugins.office.dto.ShareOfficeDocumentRequest;
import com.vn9melody.openerp.plugins.office.dto.UpdateOfficeDocumentRequest;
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
 * TASK-625 / TASK-626 real PostgreSQL 16 integration test for {@code office-webapp}
 * (Tranche T3): applies real migrations ({@code V1.0.0}..{@code V1.0.3}) on disposable
 * tenant schemas with least-privilege roles.
 *
 * <p>Proves DIRECT read/write/{@code queryPage} {@code totalRows}/atomic upload
 * transaction + conflict rollback, SHADOW_READ parity ({@code fallback=0},
 * {@code mismatch=0}), GATEWAY rollback, and Tenant A/B isolation + 403 cross-schema
 * denial.</p>
 */
@TestInstance(TestInstance.Lifecycle.PER_CLASS)
class OfficeDualModePostgresIntegrationTest {

    private static final String HOST = env("OPENERP_PG_HOST", "localhost");
    private static final int PORT = Integer.parseInt(env("OPENERP_PG_PORT", "5432"));
    private static final String ADMIN_DB = env("OPENERP_PG_ADMIN_DB", "openerp_dev");
    private static final String ADMIN_USER = env("OPENERP_PG_USER", "openerp");
    private static final String ADMIN_PASSWORD = env("OPENERP_PG_PASSWORD", "openerp_dev_password");
    private static final String PLUGIN_KEY = "office-webapp";

    private String suffix;
    private String testDb;
    private UUID tenantA;
    private UUID tenantB;
    private UUID ownerId;
    private UUID readerId;
    private String schemaA;
    private String schemaB;
    private String appRoleA;
    private String appRoleB;
    private String loginRoleA;
    private String loginRoleB;
    private String password;
    private Path blobDir;

    private PluginDataSettings settings;
    private MutableTenantContext tenantContext;
    private PluginDbConnectionManager manager;
    private PluginDbClient dbClient;
    private DirectPluginDataAccess direct;
    private RealPostgresOfficeGateway gwAccess;
    private ShadowPluginDataAccess shadow;
    private PluginDataAccessRouter router;
    private PluginDataClient facade;
    private OfficeDocumentService service;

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
        tenantA = UUID.fromString("a9111111-1111-4111-8111-" + tail);
        tenantB = UUID.fromString("b9222222-2222-4222-8222-" + tail);
        ownerId = UUID.fromString("11111111-9111-4111-8111-" + tail);
        readerId = UUID.fromString("22222222-9222-4222-8222-" + tail);
        schemaA = OfficeSqlBuilder.producerSchema(tenantA, PLUGIN_KEY);
        schemaB = OfficeSqlBuilder.producerSchema(tenantB, PLUGIN_KEY);
        appRoleA = schemaA + "_app";
        appRoleB = schemaB + "_app";
        loginRoleA = "pdb_off_a_" + suffix;
        loginRoleB = "pdb_off_b_" + suffix;
        password = "OffTest-" + suffix + "!";
        testDb = "off_s21_" + suffix;
        blobDir = Files.createTempDirectory("office-dual-it-blobs-");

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

        List<String> migrations = List.of(
                readMigration("V1.0.0__office_documents.sql"),
                readMigration("V1.0.1__office_document_versions.sql"),
                readMigration("V1.0.2__office_document_permissions.sql"),
                readMigration("V1.0.3__office_document_constraints_and_indexes.sql"));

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
            setupSchema(conn, schemaA, appRoleA, migrations);
            setupSchema(conn, schemaB, appRoleB, migrations);
        }
    }

    private void setupSchema(Connection conn, String schema, String appRole, List<String> migrations)
            throws Exception {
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

    @AfterAll
    void cleanup() throws Exception {
        if (blobDir != null && Files.exists(blobDir)) {
            try (var walk = Files.walk(blobDir)) {
                walk.sorted(java.util.Comparator.reverseOrder()).forEach(p -> {
                    try {
                        Files.deleteIfExists(p);
                    } catch (Exception ignored) {
                    }
                });
            }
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
        }
    }

    @BeforeEach
    void setUp() throws Exception {
        try (Connection conn = DriverManager.getConnection(jdbcUrl(testDb), ADMIN_USER, ADMIN_PASSWORD);
             Statement st = conn.createStatement()) {
            for (String s : List.of(schemaA, schemaB)) {
                st.executeUpdate("DELETE FROM " + s + ".plg_office_document_permissions");
                st.executeUpdate("DELETE FROM " + s + ".plg_office_document_versions");
                st.executeUpdate("DELETE FROM " + s + ".plg_office_documents");
            }
        }

        tenantContext = new MutableTenantContext(tenantA, ownerId);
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
                        new PluginDbSessionSettings(schema + ", pg_catalog", 3000, 10000, 2000, "openerp:off-it"),
                        new PluginDbLimits(2, 1000, 2000));
            }

            @Override
            public void revoke(UUID tenantId, String pluginKey, UUID credentialId, String reason) {
            }
        };
        manager = new PluginDbConnectionManager(settings, provider);
        dbClient = new PluginDbClient(manager, settings, tenantContext);
        direct = new DirectPluginDataAccess(dbClient, (PluginQueryRegistry) null);
        gwAccess = new RealPostgresOfficeGateway(jdbcUrl(testDb), schemaA, schemaB,
                tenantA, loginRoleA, loginRoleB, password, tenantContext, settings);
        shadow = new ShadowPluginDataAccess(gwAccess, direct, settings, tenantContext);
        router = new PluginDataAccessRouter(settings, gwAccess, direct, shadow, tenantContext);
        facade = new PluginDataClient(router);

        OfficeBlobStore blobStore = new OfficeBlobStore();
        blobStore.storageDir = Optional.of(blobDir.toString());
        blobStore.minioEndpoint = Optional.empty();

        service = new OfficeDocumentService();
        service.client = facade;
        service.context = tenantContext;
        service.blobStore = blobStore;
        service.directRouterOverride = router;
        service.directDbClientOverride = dbClient;
    }

    @AfterEach
    void tearDown() {
        if (manager != null) {
            manager.close();
        }
    }

    @Test
    void directLifecycleShadowParityAndGatewayRollback() throws Exception {
        settings.mode(PluginDataAccessMode.DIRECT);

        OfficeDocumentDto doc1 = service.create(new CreateOfficeDocumentRequest(
                "Q4 Financial Plan", "plan.docx", "docx", "WORD", null, 0L));
        OfficeDocumentDto doc2 = service.create(new CreateOfficeDocumentRequest(
                "Payroll Export", "payroll.xlsx", "xlsx", "EXCEL", null, 0L));
        assertNotNull(doc1.id());
        assertEquals(2, service.list().size());

        // Verify queryPage totalRows via DIRECT facade with search & doc_type filter.
        Map<String, Object> listParams = Map.of("exclude_status", "DELETED", "doc_type", "WORD",
                "search", "plan", "page", 0, "size", 10);
        PluginQueryResult pageRes = facade.query("office.document.list",
                OfficeSqlBuilder.build("office.document.list", listParams, tenantA), listParams);
        assertEquals(1, pageRes.rows().size());
        assertEquals(1L, pageRes.totalRows());

        OfficeDocumentDto renamed = service.update(doc1.id(),
                new UpdateOfficeDocumentRequest("Q4 Plan Final", "ARCHIVED"));
        assertEquals("Q4 Plan Final", renamed.title());
        assertEquals("ARCHIVED", renamed.status());

        // Atomic uploadContent in DIRECT mode (PluginDbClient.transaction) + optimistic lock conflict.
        byte[] contentV2 = OfficeDocumentValidationTest.minimalZip(
                "word/document.xml", "<w:document>direct-v2</w:document>".getBytes(StandardCharsets.UTF_8));
        OfficeDocumentDto uploaded = service.uploadContent(doc1.id(), contentV2, "plan.docx", "v2 upload", 1);
        assertEquals(2, uploaded.currentVersion());
        assertEquals(1, service.versions(doc1.id()).size());
        assertArrayEquals(contentV2, service.downloadContent(doc1.id(), 2).bytes());

        ApiException stale = assertThrows(ApiException.class,
                () -> service.uploadContent(doc1.id(), contentV2, "plan.docx", "stale", 1));
        assertEquals(409, stale.getStatusCode());
        assertEquals(1, service.versions(doc1.id()).size(), "Failed conflict must not insert orphan version");

        // Share + revoke in DIRECT mode.
        OfficeDocumentPermissionDto perm = service.share(doc1.id(),
                new ShareOfficeDocumentRequest("USER", readerId, "READ"));
        assertEquals(1, service.permissions(doc1.id()).size());
        assertEquals(0, gwAccess.calls.get());

        // SHADOW_READ parity across all 5 read descriptors: fallback=0, mismatch=0.
        settings.mode(PluginDataAccessMode.SHADOW_READ);
        assertEquals(2, service.list().size());
        assertEquals("Q4 Plan Final", service.get(doc1.id()).title());
        assertEquals(1, service.versions(doc1.id()).size());
        assertArrayEquals(contentV2, service.downloadContent(doc1.id(), 2).bytes());
        assertEquals(1, service.permissions(doc1.id()).size());
        assertEquals(0L, shadow.fallbackCount(), "SHADOW_READ fallback must be 0");
        assertEquals(0L, shadow.mismatchCount(), "SHADOW_READ mismatch must be 0");

        // Revoke + soft delete in DIRECT mode.
        settings.mode(PluginDataAccessMode.DIRECT);
        assertTrue(service.revoke(doc1.id(), perm.id()).revoked());
        assertEquals(0, service.permissions(doc1.id()).size());
        assertEquals("DELETED", service.delete(doc2.id()).status());
        assertEquals(1, service.list().size());

        // Rollback to GATEWAY continues cleanly (including uploadContent batch via gateway).
        int gwBefore = gwAccess.calls.get();
        settings.mode(PluginDataAccessMode.GATEWAY);
        assertEquals(1, service.list().size());
        byte[] contentV3 = OfficeDocumentValidationTest.minimalZip(
                "word/document.xml", "<w:document>gw-v3</w:document>".getBytes(StandardCharsets.UTF_8));
        assertEquals(3, service.uploadContent(doc1.id(), contentV3, "plan.docx", "gw v3", 2).currentVersion());
        assertTrue(gwAccess.calls.get() > gwBefore);
    }

    @Test
    void tenantIsolationAndCrossSchemaDenied() {
        settings.mode(PluginDataAccessMode.DIRECT);
        tenantContext.use(tenantA, ownerId);
        settings.tenantId(tenantA);
        OfficeDocumentDto docA = service.create(new CreateOfficeDocumentRequest(
                "Tenant A Secret", "secret.docx", "docx", "WORD", null, 0L));
        assertEquals(1, service.list().size());

        tenantContext.use(tenantB, ownerId);
        settings.tenantId(tenantB);
        assertEquals(0, service.list().size());
        ApiException notFound = assertThrows(ApiException.class, () -> service.get(docA.id()));
        assertEquals(404, notFound.getStatusCode());

        ApiException crossSchemaDenied = assertThrows(ApiException.class, () ->
                dbClient.queryMaps("SELECT id FROM " + schemaA + ".plg_office_documents"));
        assertEquals(403, crossSchemaDenied.getStatusCode());
        assertEquals(PluginDbErrorCode.PLUGIN_DB_PERMISSION_DENIED, crossSchemaDenied.getCode());
    }

    private static String readMigration(String file) throws Exception {
        Path p = Path.of("migrations", file);
        if (!Files.exists(p)) {
            p = Path.of("plugins", "office-webapp", "migrations", file);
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

        @Override
        public Set<UUID> roleIds() {
            return Set.of();
        }
    }

    private static final class RealPostgresOfficeGateway extends GatewayPluginDataAccess {
        private final String jdbcUrl;
        private final String schemaA;
        private final String schemaB;
        private final UUID tenantA;
        private final String loginRoleA;
        private final String loginRoleB;
        private final String password;
        private final MutableTenantContext ctx;
        final AtomicInteger calls = new AtomicInteger();

        RealPostgresOfficeGateway(String jdbcUrl, String schemaA, String schemaB,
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
            return runSql(OfficeSqlBuilder.build(queryId, params, ctx.tenantId()));
        }

        @Override
        public PluginQueryResult query(String queryId, PluginSqlQuery sql, Map<String, ?> gatewayParams,
                                       boolean primary) {
            return query(queryId, gatewayParams, primary, null);
        }

        @Override
        public PluginQueryResult write(String queryId, PluginSqlQuery sql, Map<String, ?> gatewayParams) {
            calls.incrementAndGet();
            return runSql(OfficeSqlBuilder.build(queryId, gatewayParams, ctx.tenantId()));
        }

        @Override
        public List<PluginQueryResult> executeBatch(List<PluginDataBatchStatement> statements,
                                                    String idempotencyKey) {
            calls.incrementAndGet();
            boolean isA = tenantA.equals(ctx.tenantId());
            String schema = isA ? schemaA : schemaB;
            String role = isA ? loginRoleA : loginRoleB;
            try (Connection conn = DriverManager.getConnection(jdbcUrl, role, password)) {
                conn.setAutoCommit(false);
                try (Statement st = conn.createStatement()) {
                    st.execute("SET search_path TO " + schema + ", pg_catalog");
                }
                List<PluginQueryResult> out = new ArrayList<>();
                for (PluginDataBatchStatement s : statements) {
                    out.add(runStatement(conn, OfficeSqlBuilder.build(s.queryId(), s.params(), ctx.tenantId())));
                }
                conn.commit();
                return out;
            } catch (SQLException e) {
                throw new RuntimeException("Gateway PG batch error: " + e.getMessage(), e);
            }
        }

        private PluginQueryResult runSql(PluginSqlQuery sql) {
            boolean isA = tenantA.equals(ctx.tenantId());
            String schema = isA ? schemaA : schemaB;
            String role = isA ? loginRoleA : loginRoleB;
            try (Connection conn = DriverManager.getConnection(jdbcUrl, role, password)) {
                try (Statement st = conn.createStatement()) {
                    st.execute("SET search_path TO " + schema + ", pg_catalog");
                }
                return runStatement(conn, sql);
            } catch (SQLException e) {
                throw new RuntimeException("Gateway PG error: " + e.getMessage(), e);
            }
        }

        private PluginQueryResult runStatement(Connection conn, PluginSqlQuery sql) throws SQLException {
            List<Map<String, Object>> rows = executeRows(conn, sql.sql(), sql.args());
            long total = rows.size();
            if (sql.hasCountSql()) {
                List<Map<String, Object>> countRows = executeRows(conn, sql.countSql(), sql.countArgs());
                if (!countRows.isEmpty()) {
                    total = ((Number) countRows.get(0).values().iterator().next()).longValue();
                }
            }
            return new PluginQueryResult(rows, total, rows.size());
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
            if (v instanceof UUID u) return u.toString();
            if (v instanceof byte[] b) return Base64.getEncoder().encodeToString(b);
            if (v instanceof PGobject pg) return pg.getValue();
            return v;
        }
    }
}
