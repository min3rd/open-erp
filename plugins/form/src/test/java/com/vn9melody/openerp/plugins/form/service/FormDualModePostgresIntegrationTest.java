package com.vn9melody.openerp.plugins.form.service;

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
import com.vn9melody.openerp.plugin.sdk.event.PluginEventPublisher;
import com.vn9melody.openerp.plugin.sdk.runtime.TenantContext;
import com.vn9melody.openerp.plugins.form.dto.FormDefinitionDto;
import com.vn9melody.openerp.plugins.form.dto.FormResponseDto;
import com.vn9melody.openerp.plugins.form.dto.SaveFormRequest;
import com.vn9melody.openerp.plugins.form.resource.FormPublicResource;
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
import java.util.Optional;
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
 * TASK-625 / TASK-626 real PostgreSQL 16 integration test for {@code form}
 * (Tranche T2): applies real form migrations ({@code V1.0.0}, {@code V1.1.0})
 * and real catalog contract views ({@code api_catalog_type_v},
 * {@code api_catalog_item_v}) on disposable tenant schemas.
 *
 * <p>Proves DIRECT own-schema read/write, cross-plugin contract view reads
 * ({@code form -> catalog}) with base-table denial (403), {@code pageThrough}
 * multi-page catalog reads, SHADOW_READ parity ({@code fallback=0},
 * {@code mismatch=0}), GATEWAY rollback, and Tenant A/B isolation.</p>
 */
@TestInstance(TestInstance.Lifecycle.PER_CLASS)
class FormDualModePostgresIntegrationTest {

    private static final String HOST = env("OPENERP_PG_HOST", "localhost");
    private static final int PORT = Integer.parseInt(env("OPENERP_PG_PORT", "5432"));
    private static final String ADMIN_DB = env("OPENERP_PG_ADMIN_DB", "openerp_dev");
    private static final String ADMIN_USER = env("OPENERP_PG_USER", "openerp");
    private static final String ADMIN_PASSWORD = env("OPENERP_PG_PASSWORD", "openerp_dev_password");
    private static final String PLUGIN_KEY = "form";

    private String suffix;
    private String testDb;
    private UUID tenantA;
    private UUID tenantB;
    private String formSchemaA;
    private String formSchemaB;
    private String catalogSchemaA;
    private String catalogSchemaB;
    private String appRoleA;
    private String appRoleB;
    private String loginRoleA;
    private String loginRoleB;
    private String password;
    private Path tempStorageDir;

    private PluginDataSettings settings;
    private MutableTenantContext tenantContext;
    private PluginDbConnectionManager manager;
    private PluginDbClient dbClient;
    private DirectPluginDataAccess direct;
    private RealPostgresFormGateway gwAccess;
    private ShadowPluginDataAccess shadow;
    private PluginDataAccessRouter router;
    private PluginDataClient facade;

    private FormDefinitionService definitionService;
    private FormResponseService responseService;
    private FormFileService fileService;
    private FormCatalogService catalogService;
    private FormPublicResource publicResource;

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
        tenantA = UUID.fromString("a7777777-1111-4111-8111-" + tail);
        tenantB = UUID.fromString("b8888888-2222-4222-8222-" + tail);
        formSchemaA = FormSqlBuilder.producerSchema(tenantA, "form");
        formSchemaB = FormSqlBuilder.producerSchema(tenantB, "form");
        catalogSchemaA = FormSqlBuilder.producerSchema(tenantA, "catalog");
        catalogSchemaB = FormSqlBuilder.producerSchema(tenantB, "catalog");
        appRoleA = formSchemaA + "_app";
        appRoleB = formSchemaB + "_app";
        loginRoleA = "pdb_frm_a_" + suffix;
        loginRoleB = "pdb_frm_b_" + suffix;
        password = "FrmTest-" + suffix + "!";
        testDb = "frm_s21_" + suffix;
        tempStorageDir = Files.createTempDirectory("form-it-files-");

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

        String formV1 = readFormMigration("V1.0.0__form_schema.sql");
        String formV11 = readFormMigration("V1.1.0__form_entity_write_async.sql");
        String catV1 = readCatalogMigration("V1.0.0__initial_schema.sql");
        String catV101 = readCatalogMigration("V1.0.1__type_relations.sql");
        String catV11 = readCatalogMigration("V1.1.0__type_clone_sync.sql");

        try (Connection conn = DriverManager.getConnection(jdbcUrl(testDb), ADMIN_USER, ADMIN_PASSWORD);
             Statement st = conn.createStatement()) {
            st.execute("CREATE EXTENSION IF NOT EXISTS btree_gist");
            st.execute("CREATE EXTENSION IF NOT EXISTS pg_trgm");
            st.execute("GRANT CONNECT ON DATABASE " + testDb + " TO " + loginRoleA + ", " + loginRoleB);
            st.execute("CREATE TABLE public.test_role_binding (role_name text PRIMARY KEY, tenant_id uuid NOT NULL)");
            st.executeUpdate("INSERT INTO public.test_role_binding VALUES ('" + loginRoleA + "', '" + tenantA + "')");
            st.executeUpdate("INSERT INTO public.test_role_binding VALUES ('" + loginRoleB + "', '" + tenantB + "')");
            st.execute("CREATE OR REPLACE FUNCTION public.op_plugin_tenant() RETURNS uuid "
                    + "LANGUAGE sql STABLE SECURITY DEFINER SET search_path = pg_catalog, public AS $$ "
                    + "SELECT b.tenant_id FROM public.test_role_binding b WHERE b.role_name = session_user::text $$");
            st.execute("GRANT EXECUTE ON FUNCTION public.op_plugin_tenant() TO " + loginRoleA + ", " + loginRoleB);

            setupFormSchema(conn, formSchemaA, appRoleA, formV1, formV11);
            setupFormSchema(conn, formSchemaB, appRoleB, formV1, formV11);
            setupCatalogContractViews(conn, catalogSchemaA, appRoleA, catV1, catV101, catV11);
            setupCatalogContractViews(conn, catalogSchemaB, appRoleB, catV1, catV101, catV11);
        }
    }

    private void setupFormSchema(Connection conn, String schema, String appRole,
                                 String v1, String v11) throws Exception {
        try (Statement st = conn.createStatement()) {
            st.execute("CREATE SCHEMA " + schema);
            st.execute("REVOKE ALL ON SCHEMA " + schema + " FROM PUBLIC");
            st.execute("GRANT USAGE ON SCHEMA " + schema + " TO " + appRole);
            st.execute("SET search_path TO " + schema + ", public");
            st.execute(v1);
            st.execute(v11);
            st.execute("GRANT SELECT, INSERT, UPDATE, DELETE ON ALL TABLES IN SCHEMA " + schema + " TO " + appRole);
        }
    }

    /**
     * Provisions real catalog tables and the Core-managed contract views
     * ({@code api_catalog_type_v}, {@code api_catalog_item_v}), granting SELECT
     * ONLY on the two views to the form role (never on base tables).
     */
    private void setupCatalogContractViews(Connection conn, String catalogSchema, String formAppRole,
                                           String catV1, String catV101, String catV11) throws Exception {
        try (Statement st = conn.createStatement()) {
            st.execute("CREATE SCHEMA " + catalogSchema);
            st.execute("REVOKE ALL ON SCHEMA " + catalogSchema + " FROM PUBLIC");
            st.execute("SET search_path TO " + catalogSchema + ", public");
            st.execute(catV1);
            st.execute(catV101);
            st.execute(catV11);
            st.execute("CREATE OR REPLACE VIEW " + catalogSchema + ".api_catalog_type_v AS "
                    + "SELECT s.id, s.tenant_id, s.code, s.name_key, s.description_key, "
                    + "s.hierarchy_mode, s.allowed_relations, s.allowed_parent_types, "
                    + "s.max_depth, s.min_parents, s.allow_free_text, s.versioned, "
                    + "s.effective_dated, s.attributes_schema, s.status, s.created_at, "
                    + "s.updated_at, s.system_type_id "
                    + "FROM " + catalogSchema + ".catalog_types s "
                    + "WHERE public.op_plugin_tenant() IS NOT NULL "
                    + "AND (s.tenant_id IS NULL OR s.tenant_id = public.op_plugin_tenant())");
            st.execute("CREATE OR REPLACE VIEW " + catalogSchema + ".api_catalog_item_v AS "
                    + "SELECT s.id, s.tenant_id, s.type_id, s.version_group_id, s.version, "
                    + "s.code, s.name, s.name_en, s.description, s.attributes, s.sort_order, "
                    + "s.status, s.valid_from, s.valid_to, s.supersedes_item_id, "
                    + "s.system_item_id, s.created_at, s.updated_at "
                    + "FROM " + catalogSchema + ".catalog_items s "
                    + "WHERE public.op_plugin_tenant() IS NOT NULL "
                    + "AND (s.tenant_id IS NULL OR s.tenant_id = public.op_plugin_tenant())");
            st.execute("REVOKE ALL ON ALL TABLES IN SCHEMA " + catalogSchema + " FROM PUBLIC");
            st.execute("GRANT USAGE ON SCHEMA " + catalogSchema + " TO " + formAppRole);
            st.execute("GRANT SELECT ON " + catalogSchema + ".api_catalog_type_v TO " + formAppRole);
            st.execute("GRANT SELECT ON " + catalogSchema + ".api_catalog_item_v TO " + formAppRole);
        }
    }

    @AfterAll
    void cleanup() throws Exception {
        if (tempStorageDir != null && Files.exists(tempStorageDir)) {
            try (var walk = Files.walk(tempStorageDir)) {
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
            // Best-effort cleanup of disposable test DB.
        }
    }

    @BeforeEach
    void setUp() throws Exception {
        try (Connection conn = DriverManager.getConnection(jdbcUrl(testDb), ADMIN_USER, ADMIN_PASSWORD);
             Statement st = conn.createStatement()) {
            for (String s : List.of(formSchemaA, formSchemaB)) {
                st.executeUpdate("DELETE FROM " + s + ".plg_form_files");
                st.executeUpdate("DELETE FROM " + s + ".plg_form_responses");
                st.executeUpdate("DELETE FROM " + s + ".plg_form_definitions_versions");
                st.executeUpdate("DELETE FROM " + s + ".plg_form_definitions");
            }
            for (String cs : List.of(catalogSchemaA, catalogSchemaB)) {
                st.executeUpdate("DELETE FROM " + cs + ".catalog_items");
                st.executeUpdate("DELETE FROM " + cs + ".catalog_types WHERE tenant_id IS NOT NULL");
            }
        }

        UUID userId = UUID.fromString("11111111-bbbb-4bbb-8bbb-111111111111");
        tenantContext = new MutableTenantContext(tenantA, userId, "svc-tok");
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
                String schema = isA ? formSchemaA : formSchemaB;
                return new PluginDbConnectionDescriptor(
                        "1.0", UUID.randomUUID(), tenantId, PLUGIN_KEY, schema, role, 1,
                        PluginDbSettingsStatus.APPLIED, Instant.now().plusSeconds(3600),
                        new PluginDbEndpoint(HOST, PORT, testDb, "disable", role, SecretString.of(password), null),
                        null,
                        new PluginDbSessionSettings(schema + ", pg_catalog", 3000, 10000, 2000, "openerp:frm-it"),
                        new PluginDbLimits(2, 1000, 2000));
            }

            @Override
            public void revoke(UUID tenantId, String pluginKey, UUID credentialId, String reason) {
            }
        };
        manager = new PluginDbConnectionManager(settings, provider);
        dbClient = new PluginDbClient(manager, settings, tenantContext);
        direct = new DirectPluginDataAccess(dbClient, (PluginQueryRegistry) null);
        gwAccess = new RealPostgresFormGateway(jdbcUrl(testDb), formSchemaA, formSchemaB,
                tenantA, loginRoleA, loginRoleB, password, tenantContext, settings);
        shadow = new ShadowPluginDataAccess(gwAccess, direct, settings, tenantContext);
        router = new PluginDataAccessRouter(settings, gwAccess, direct, shadow, tenantContext);
        facade = new PluginDataClient(router);

        definitionService = new FormDefinitionService();
        definitionService.client = facade;
        definitionService.context = tenantContext;

        responseService = new FormResponseService();
        responseService.client = facade;
        responseService.context = tenantContext;
        responseService.entityWriteMode = "OUTBOX";
        responseService.statusRefreshMaxKeys = 100;
        responseService.enqueueTimeoutSeconds = 300;
        responseService.eventPublisher = new PluginEventPublisher() {
            @Override
            public boolean publish(String eventType, String entity, String aggregateId,
                                   Object payload, String idempotencyKey) {
                return false;
            }
        };

        fileService = new FormFileService();
        fileService.client = facade;
        fileService.context = tenantContext;
        fileService.storageDir = tempStorageDir.toString();
        fileService.signingSecret = "test-signing-secret";
        fileService.ttlSeconds = 300;
        fileService.maxBytes = 1024 * 1024;
        fileService.clamavHost = Optional.empty();
        fileService.clamavPort = 3310;

        catalogService = new FormCatalogService();
        catalogService.client = facade;
        catalogService.context = tenantContext;

        publicResource = new FormPublicResource();
        setField(publicResource, "responseService", responseService);
        setField(publicResource, "fileService", fileService);
        setField(publicResource, "client", facade);
        setField(publicResource, "context", tenantContext);
        setField(publicResource, "catalogService", catalogService);
    }

    @AfterEach
    void tearDown() {
        if (manager != null) {
            manager.close();
        }
    }

    @Test
    void directOwnSchemaAndCrossPluginCatalogViewsShadowParityAndGatewayRollback() throws Exception {
        settings.mode(PluginDataAccessMode.DIRECT);

        // 1. Seed a custom tenant CatalogType + 205 items (> PAGE_SIZE=200) to prove pageThrough over api_catalog_item_v.
        UUID customTypeId = seedCatalogTypeAndItems(catalogSchemaA, tenantA, "CUSTOM_SKILL", 205);

        // 2. Cross-plugin contract view reads via FormCatalogService in DIRECT mode.
        List<Map<String, Object>> types = catalogService.getTypes();
        assertTrue(types.size() >= 6, "Expected 5 system types + 1 tenant type via api_catalog_type_v");
        assertTrue(types.stream().anyMatch(m -> "CUSTOM_SKILL".equals(m.get("code"))));
        List<Map<String, Object>> options = catalogService.getOptions("CUSTOM_SKILL");
        assertEquals(205, options.size(), "pageThrough must fetch all 205 items without truncation");
        assertEquals("SK-001", options.get(0).get("code"));
        assertEquals("SK-205", options.get(204).get("code"));

        // 3. Own-schema form definition lifecycle: create -> publish -> update (creates version) -> list -> get.
        Map<String, Object> docV1 = Map.of("items", List.of(
                Map.of("type", "SHORT_TEXT", "ref", "full_name", "label", "Full name", "required", true),
                Map.of("type", "NUMBER", "ref", "score", "label", "Score", "required", false)));
        FormDefinitionDto created = definitionService.create(
                new SaveFormRequest("candidate-intake", "Candidate Intake", "Desc", docV1, null));
        assertNotNull(created.id());
        assertEquals("DRAFT", created.publishStatus());
        assertEquals(1, definitionService.list().size());

        FormDefinitionDto published = definitionService.publish(created.id(), "none", null, 5);
        assertEquals("PUBLISHED", published.publishStatus());

        FormDefinitionDto updated = definitionService.update(created.id(),
                new SaveFormRequest("candidate-intake", "Candidate Intake v2", "Desc v2", docV1, null));
        assertEquals(2, updated.latestVersion());

        // Verify public view uses form.get_by_slug in DIRECT mode.
        Map<String, Object> publicView = publicResource.view("candidate-intake").getData();
        assertEquals("candidate-intake", publicView.get("slug"));
        assertEquals(2, publicView.get("form_version"));

        // 4. File store + load in DIRECT mode.
        FormFileService.StoredFile stored = fileService.store(created.id(), "cv.pdf", "application/pdf",
                "hello-pdf".getBytes(StandardCharsets.UTF_8));
        assertNotNull(stored.fileId());
        Map<String, Object> loadedFile = fileService.loadFile(stored.fileId());
        assertEquals("cv.pdf", loadedFile.get("original_name"));

        // 5. Response submit, idempotency, get, list, summary, CSV export, conditional entity_write_update.
        FormResponseDto r1 = responseService.submit("candidate-intake",
                Map.of("full_name", "Alice", "score", 9), "alice@example.com", "idem-1",
                "hash1", null, tenantContext.userId());
        FormResponseDto r1Dup = responseService.submit("candidate-intake",
                Map.of("full_name", "Alice", "score", 9), "alice@example.com", "idem-1",
                "hash1", null, tenantContext.userId());
        assertEquals(r1.id(), r1Dup.id());
        FormResponseDto r2 = responseService.submit("candidate-intake",
                Map.of("full_name", "Bob", "score", 7), "bob@example.com", "idem-2",
                "hash2", null, tenantContext.userId());
        assertEquals(2, responseService.list(created.id()).size());
        assertEquals(2, responseService.summary(created.id()).get("total_responses"));
        assertTrue(responseService.exportCsv(created.id()).contains("alice@example.com"));
        assertNotNull(responseService.get(r2.id()));

        // Close form (form.publish).
        FormDefinitionDto closed = definitionService.close(created.id());
        assertEquals("CLOSED", closed.publishStatus());
        assertEquals(0, gwAccess.calls.get());

        // 6. SHADOW_READ parity across own-schema + cross-plugin catalog views: fallback=0, mismatch=0!
        settings.mode(PluginDataAccessMode.SHADOW_READ);
        assertEquals(1, definitionService.list().size());
        assertNotNull(definitionService.get(created.id()));
        assertEquals(2, responseService.list(created.id()).size());
        assertNotNull(responseService.get(r1.id()));
        assertNotNull(fileService.loadFile(stored.fileId()));
        assertEquals(1, facade.query("form.get_by_slug",
                FormSqlBuilder.build("form.get_by_slug", Map.of("slug", "candidate-intake"), tenantA),
                Map.of("slug", "candidate-intake")).rows().size());
        assertEquals(1, facade.query("form.version.list",
                FormSqlBuilder.build("form.version.list", Map.of("definition_id", created.id()), tenantA),
                Map.of("definition_id", created.id())).rows().size());
        assertEquals(1, facade.query("form.response.by_key",
                FormSqlBuilder.build("form.response.by_key", Map.of("idempotency_key", "idem-1"), tenantA),
                Map.of("idempotency_key", "idem-1")).rows().size());
        assertEquals(2L, facade.query("form.response.count",
                FormSqlBuilder.build("form.response.count", Map.of("form_id", created.id()), tenantA),
                Map.of("form_id", created.id())).totalRows());
        assertEquals(6, catalogService.getTypes().size());
        assertEquals(205, catalogService.getOptions("CUSTOM_SKILL").size());
        assertEquals(0L, shadow.fallbackCount(), "SHADOW_READ fallback must be 0");
        assertEquals(0L, shadow.mismatchCount(), "SHADOW_READ mismatch must be 0");
        assertNotNull(customTypeId);

        // 7. Rollback to GATEWAY continues cleanly.
        int gwBefore = gwAccess.calls.get();
        settings.mode(PluginDataAccessMode.GATEWAY);
        assertEquals(1, definitionService.list().size());
        assertEquals(2, responseService.list(created.id()).size());
        assertEquals(gwBefore + 2, gwAccess.calls.get());
    }

    @Test
    void tenantIsolationAndCatalogBaseTableDenied() throws Exception {
        settings.mode(PluginDataAccessMode.DIRECT);
        Map<String, Object> doc = Map.of("items", List.of(
                Map.of("type", "SHORT_TEXT", "ref", "q1", "label", "Q1", "required", true)));

        tenantContext.use(tenantA, tenantContext.userId(), "tok-a");
        settings.tenantId(tenantA);
        definitionService.create(new SaveFormRequest("form-a", "Form A", null, doc, null));
        seedCatalogTypeAndItems(catalogSchemaA, tenantA, "TENANT_A_ONLY", 2);
        assertEquals(1, definitionService.list().size());
        assertEquals(2, catalogService.getOptions("TENANT_A_ONLY").size());

        // Tenant A role MUST be denied direct access to catalog base tables (only contract views are granted).
        ApiException baseDenied = assertThrows(ApiException.class, () ->
                dbClient.queryMaps("SELECT id FROM " + catalogSchemaA + ".catalog_items"));
        assertEquals(403, baseDenied.getStatusCode());
        assertEquals(PluginDbErrorCode.PLUGIN_DB_PERMISSION_DENIED, baseDenied.getCode());

        // Tenant B cannot see Tenant A's form, cannot see Tenant A's catalog type, and is denied cross-schema read.
        tenantContext.use(tenantB, tenantContext.userId(), "tok-b");
        settings.tenantId(tenantB);
        assertEquals(0, definitionService.list().size());
        assertFalse(catalogService.getTypes().stream().anyMatch(t -> "TENANT_A_ONLY".equals(t.get("code"))));
        ApiException crossTenantDenied = assertThrows(ApiException.class, () ->
                dbClient.queryMaps("SELECT id FROM " + formSchemaA + ".plg_form_definitions"));
        assertEquals(403, crossTenantDenied.getStatusCode());
        assertEquals(PluginDbErrorCode.PLUGIN_DB_PERMISSION_DENIED, crossTenantDenied.getCode());
    }

    private UUID seedCatalogTypeAndItems(String catalogSchema, UUID tenantId, String code, int itemCount)
            throws SQLException {
        try (Connection conn = DriverManager.getConnection(jdbcUrl(testDb), ADMIN_USER, ADMIN_PASSWORD)) {
            UUID typeId;
            try (PreparedStatement ps = conn.prepareStatement(
                    "INSERT INTO " + catalogSchema + ".catalog_types (tenant_id, code, name_key, status) "
                            + "VALUES (?, ?, ?, 'ACTIVE') RETURNING id")) {
                ps.setObject(1, tenantId);
                ps.setString(2, code);
                ps.setString(3, "TYPE_" + code);
                try (ResultSet rs = ps.executeQuery()) {
                    rs.next();
                    typeId = rs.getObject(1, UUID.class);
                }
            }
            try (PreparedStatement ps = conn.prepareStatement(
                    "INSERT INTO " + catalogSchema + ".catalog_items "
                            + "(tenant_id, type_id, version_group_id, version, code, name, sort_order, status, valid_from) "
                            + "VALUES (?, ?, ?, 1, ?, ?, ?, 'ACTIVE', now() - interval '1 hour')")) {
                for (int i = 1; i <= itemCount; i++) {
                    String itemCode = String.format("SK-%03d", i);
                    ps.setObject(1, tenantId);
                    ps.setObject(2, typeId);
                    ps.setObject(3, UUID.randomUUID());
                    ps.setString(4, itemCode);
                    ps.setString(5, "Skill " + i);
                    ps.setInt(6, i);
                    ps.addBatch();
                }
                ps.executeBatch();
            }
            return typeId;
        }
    }

    private static void setField(Object target, String name, Object value) throws Exception {
        Field f = target.getClass().getDeclaredField(name);
        f.setAccessible(true);
        f.set(target, value);
    }

    private static String readFormMigration(String file) throws Exception {
        Path p = Path.of("migrations", file);
        if (!Files.exists(p)) {
            p = Path.of("plugins", "form", "migrations", file);
        }
        return Files.readString(p, StandardCharsets.UTF_8);
    }

    private static String readCatalogMigration(String file) throws Exception {
        Path p = Path.of("..", "catalog", "migrations", file);
        if (!Files.exists(p)) {
            p = Path.of("plugins", "catalog", "migrations", file);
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

        MutableTenantContext(UUID tenantId, UUID userId, String serviceToken) {
            this.tenantId = tenantId;
            this.userId = userId;
            this.serviceToken = serviceToken;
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
    }

    private static final class RealPostgresFormGateway extends GatewayPluginDataAccess {
        private final String jdbcUrl;
        private final String formSchemaA;
        private final String formSchemaB;
        private final UUID tenantA;
        private final String loginRoleA;
        private final String loginRoleB;
        private final String password;
        private final MutableTenantContext ctx;
        final AtomicInteger calls = new AtomicInteger();

        RealPostgresFormGateway(String jdbcUrl, String formSchemaA, String formSchemaB,
                                UUID tenantA, String loginRoleA, String loginRoleB, String password,
                                MutableTenantContext ctx, PluginDataSettings settings) {
            super(null, settings);
            this.jdbcUrl = jdbcUrl;
            this.formSchemaA = formSchemaA;
            this.formSchemaB = formSchemaB;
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
            return runSql(FormSqlBuilder.build(queryId, params, ctx.tenantId()));
        }

        @Override
        public PluginQueryResult query(String queryId, PluginSqlQuery sql, Map<String, ?> gatewayParams,
                                       boolean primary) {
            return query(queryId, gatewayParams, primary, null);
        }

        @Override
        public PluginQueryResult write(String queryId, PluginSqlQuery sql, Map<String, ?> gatewayParams) {
            calls.incrementAndGet();
            return runSql(FormSqlBuilder.build(queryId, gatewayParams, ctx.tenantId()));
        }

        private PluginQueryResult runSql(PluginSqlQuery sql) {
            boolean isA = tenantA.equals(ctx.tenantId());
            String schema = isA ? formSchemaA : formSchemaB;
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
