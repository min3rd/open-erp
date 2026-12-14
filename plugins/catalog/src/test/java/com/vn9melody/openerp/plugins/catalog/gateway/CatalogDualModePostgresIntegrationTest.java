package com.vn9melody.openerp.plugins.catalog.gateway;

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
import com.vn9melody.openerp.plugins.catalog.api.CatalogRelationType;
import com.vn9melody.openerp.plugins.catalog.api.CatalogStatus;
import com.vn9melody.openerp.plugins.catalog.cache.CatalogCache;
import com.vn9melody.openerp.plugins.catalog.dto.CrossPluginEntityWriteDtos;
import com.vn9melody.openerp.plugins.catalog.model.CatalogItem;
import com.vn9melody.openerp.plugins.catalog.model.CatalogItemEdge;
import com.vn9melody.openerp.plugins.catalog.model.CatalogType;
import com.vn9melody.openerp.plugins.catalog.model.CatalogTypeGrant;
import com.vn9melody.openerp.plugins.catalog.service.CrossPluginEntityWriteService;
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
 * {@code catalog} (Tranche T1): applies all 4 real catalog migrations
 * ({@code V1.0.0..V1.1.1}) on disposable tenant schemas and proves DIRECT
 * read/write/batch/MERGED_LIST/TREE, SHADOW_READ parity (fallback=0, mismatch=0),
 * GATEWAY rollback, Tenant A/B isolation, and DIRECT atomic inbox+item cross-plugin write.
 */
@TestInstance(TestInstance.Lifecycle.PER_CLASS)
class CatalogDualModePostgresIntegrationTest {

    private static final String HOST = env("OPENERP_PG_HOST", "localhost");
    private static final int PORT = Integer.parseInt(env("OPENERP_PG_PORT", "5432"));
    private static final String ADMIN_DB = env("OPENERP_PG_ADMIN_DB", "openerp_dev");
    private static final String ADMIN_USER = env("OPENERP_PG_USER", "openerp");
    private static final String ADMIN_PASSWORD = env("OPENERP_PG_PASSWORD", "openerp_dev_password");
    private static final String PLUGIN_KEY = "catalog";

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
    private RealPostgresCatalogGateway gwAccess;
    private ShadowPluginDataAccess shadow;
    private PluginDataAccessRouter router;
    private PluginDataClient facade;
    private CatalogGateway catalogGateway;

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
        tenantA = UUID.fromString("a3333333-1111-4111-8111-" + tail);
        tenantB = UUID.fromString("b4444444-2222-4222-8222-" + tail);
        schemaA = "tenant_" + tenantA.toString().substring(0, 8) + "_catalog";
        schemaB = "tenant_" + tenantB.toString().substring(0, 8) + "_catalog";
        appRoleA = schemaA + "_app";
        appRoleB = schemaB + "_app";
        loginRoleA = "pdb_cat_a_" + suffix;
        loginRoleB = "pdb_cat_b_" + suffix;
        password = "CatTest-" + suffix + "!";
        testDb = "cat_s21_" + suffix;

        keyPair = KeyPairGenerator.getInstance("RSA").generateKeyPair();
        publicKeyFile = Files.createTempFile("catalog-direct-it-", ".pem");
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
                    "V1.0.1__type_relations.sql",
                    "V1.1.0__type_clone_sync.sql",
                    "V1.1.1__catalog_cross_plugin_write_inbox.sql")) {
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
                st.executeUpdate("DELETE FROM " + s + ".plg_catalog_cross_plugin_inbox");
                st.executeUpdate("DELETE FROM " + s + ".catalog_item_edges");
                st.executeUpdate("DELETE FROM " + s + ".catalog_items");
                st.executeUpdate("DELETE FROM " + s + ".catalog_type_grants");
                st.executeUpdate("DELETE FROM " + s + ".catalog_type_relations WHERE tenant_id IS NOT NULL");
                st.executeUpdate("DELETE FROM " + s + ".catalog_types WHERE tenant_id IS NOT NULL");
            }
        }
        tenantContext = new MutableTenantContext(tenantA, null);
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
                        new PluginDbSessionSettings(schema + ", pg_catalog", 3000, 10000, 2000, "openerp:cat-it"),
                        new PluginDbLimits(2, 1000, 2000));
            }

            @Override
            public void revoke(UUID tenantId, String pluginKey, UUID credentialId, String reason) {
            }
        };
        manager = new PluginDbConnectionManager(settings, provider);
        dbClient = new PluginDbClient(manager, settings, tenantContext);
        direct = new DirectPluginDataAccess(dbClient, (PluginQueryRegistry) null);
        gwAccess = new RealPostgresCatalogGateway(jdbcUrl(testDb), schemaA, schemaB, tenantA, tenantContext, settings);
        shadow = new ShadowPluginDataAccess(gwAccess, direct, settings, tenantContext);
        router = new PluginDataAccessRouter(settings, gwAccess, direct, shadow, tenantContext);
        facade = new PluginDataClient(router);

        catalogGateway = new CatalogGateway();
        catalogGateway.client = facade;
        catalogGateway.tenantContext = tenantContext;
        catalogGateway.cache = new CatalogCache();
        catalogGateway.objectMapper = new ObjectMapper();
        catalogGateway.directRouterOverride = router;
        catalogGateway.directDbClientOverride = dbClient;
    }

    @AfterEach
    void tearDown() {
        if (manager != null) {
            manager.close();
        }
    }

    @Test
    void directReadWriteBatchMergedListTreeShadowParityAndGatewayRollback() {
        Instant now = Instant.now();
        settings.mode(PluginDataAccessMode.DIRECT);

        // 1. Seeded system types visible in TENANT_OR_SYSTEM scope (5 seeded in V1.0.0).
        List<CatalogType> seededSystem = catalogGateway.systemTypesFresh();
        assertEquals(5, seededSystem.size());
        CatalogType provinceType = catalogGateway.visibleTypeByCode(tenantA, "PROVINCE");
        assertNotNull(provinceType);

        // 2. Insert & update tenant CatalogType (with varchar[] + jsonb).
        Map<String, Object> typeParams = new LinkedHashMap<>();
        typeParams.put("code", "CUSTOM_DEPT");
        typeParams.put("name_key", "CATALOG_TYPE_CUSTOM_DEPT");
        typeParams.put("hierarchy_mode", "TREE");
        typeParams.put("allowed_relations", List.of("HIERARCHY"));
        typeParams.put("attributes_schema", "{\"type\":\"object\"}");
        typeParams.put("status", "ACTIVE");
        CatalogType customType = catalogGateway.insertType(tenantA, typeParams, false);
        assertNotNull(customType.id);
        assertEquals(tenantA, customType.tenantId);

        // Update type.
        typeParams.put("id", customType.id);
        typeParams.put("name_key", "CATALOG_TYPE_CUSTOM_DEPT_V2");
        typeParams.put("updated_at", now);
        CatalogType updatedType = catalogGateway.updateType(tenantA, typeParams, false);
        assertEquals("CATALOG_TYPE_CUSTOM_DEPT_V2", updatedType.nameKey);
        assertEquals(6, catalogGateway.visibleTypes(tenantA).size());

        // 3. Grants atomic batch replace + reads.
        List<CatalogTypeGrant> grants = catalogGateway.replaceGrants(tenantA, customType.id, List.of(
                Map.of("type_id", customType.id, "role_code", "TENANT_ADMIN",
                        "can_read", true, "can_write", true, "created_at", now, "updated_at", now)));
        assertEquals(1, grants.size());
        assertEquals(1, catalogGateway.grantsByType(tenantA, customType.id).size());
        assertNotNull(catalogGateway.grantById(tenantA, grants.get(0).id));
        assertNotNull(catalogGateway.grantByRole(tenantA, customType.id, "TENANT_ADMIN"));

        // 4. Type relations atomic batch replace + reads.
        catalogGateway.replaceTypeRelations(tenantA, customType.id, "HIERARCHY",
                List.of(provinceType.id), List.of(), false);
        assertEquals(1, catalogGateway.typeRelationsParentsFresh(tenantA, customType.id).size());

        // 5. Items: insert (with jsonb), batch insert, versioned update (atomic batch), edges + TREE descendants.
        CatalogItem root = buildItem(customType.id, "ROOT", "Root Unit", 1, now);
        CatalogItem savedRoot = catalogGateway.insertItem(tenantA, root, false);
        CatalogItem child1 = buildItem(customType.id, "C1", "Child One", 2, now);
        CatalogItem child2 = buildItem(customType.id, "C2", "Child Two", 3, now);
        List<CatalogItem> savedChildren = catalogGateway.insertItems(tenantA, List.of(child1, child2));
        assertEquals(2, savedChildren.size());

        // Versioned update (close v1 + insert v2 atomically in DIRECT transaction).
        Instant v2Time = now.plusSeconds(1);
        CatalogItem v2 = buildItem(customType.id, "C1", "Child One v2", 2, v2Time);
        v2.versionGroupId = savedChildren.get(0).versionGroupId;
        v2.version = 2;
        v2.supersedesItemId = savedChildren.get(0).id;
        CatalogItem savedV2 = catalogGateway.updateItemVersioned(tenantA, savedChildren.get(0), v2, v2Time, null);
        assertEquals(2, savedV2.version);
        assertEquals(2, catalogGateway.itemVersions(tenantA, savedV2.versionGroupId).size());

        // Edges + TREE descendants + DISTINCT parentsWithChildren.
        Instant edgeTime = v2Time.plusSeconds(1);
        CatalogItemEdge e1 = new CatalogItemEdge();
        e1.parentItemId = savedRoot.id;
        e1.childItemId = savedV2.id;
        e1.relationType = CatalogRelationType.HIERARCHY;
        e1.sortOrder = 1;
        e1.status = CatalogStatus.ACTIVE;
        e1.validFrom = edgeTime;
        e1.createdAt = edgeTime;
        CatalogItemEdge savedEdge1 = catalogGateway.insertEdge(tenantA, e1, false);
        assertNotNull(savedEdge1.id);

        CatalogItemEdge e2 = new CatalogItemEdge();
        e2.parentItemId = savedV2.id;
        e2.childItemId = savedChildren.get(1).id;
        e2.relationType = CatalogRelationType.HIERARCHY;
        e2.sortOrder = 1;
        e2.status = CatalogStatus.ACTIVE;
        e2.validFrom = edgeTime;
        e2.createdAt = edgeTime;
        catalogGateway.insertEdge(tenantA, e2, false);

        Instant queryAt = edgeTime.plusSeconds(1);
        List<CatalogItem> desc = catalogGateway.descendants(tenantA, savedRoot.id, queryAt, 10);
        assertEquals(2, desc.size());
        List<UUID> parentsWithKids = catalogGateway.parentIdsWithChildren(
                tenantA, List.of(savedRoot.id, savedV2.id, savedChildren.get(1).id), queryAt);
        assertEquals(2, parentsWithKids.size());

        // MERGED_LIST adminPage + mergedOptions with totalRows parity.
        CatalogGateway.Page<CatalogItem> adminPage = catalogGateway.adminPage(
                tenantA, customType.id, queryAt, null, null, null, null, 0, 2, "code", "asc");
        assertEquals(2, adminPage.items().size());
        assertEquals(3L, adminPage.total());

        CatalogGateway.Page<CatalogItem> merged = catalogGateway.mergedOptions(
                tenantA, customType.id, queryAt, null, savedRoot.id, 0, 10);
        assertEquals(1, merged.items().size());
        assertEquals(1L, merged.total());
        assertEquals("C1", merged.items().get(0).code);

        // Bulk export via pageThrough.
        assertEquals(3, catalogGateway.exportItems(tenantA, customType.id, queryAt, null, null, null, null).size());
        assertEquals(0, gwAccess.calls.get());

        // 6. SHADOW_READ parity across READ, GET, LIST, MERGED_LIST, TREE, DISTINCT: fallback=0, mismatch=0!
        settings.mode(PluginDataAccessMode.SHADOW_READ);
        assertEquals(6, catalogGateway.visibleTypes(tenantA).size());
        assertEquals(5, catalogGateway.systemTypesFresh().size());
        assertNotNull(catalogGateway.typeById(tenantA, customType.id));
        assertNotNull(catalogGateway.itemById(tenantA, savedV2.id));
        assertEquals(2, catalogGateway.itemsByIds(tenantA, List.of(savedRoot.id, savedV2.id)).size());
        CatalogGateway.Page<CatalogItem> shadowAdmin = catalogGateway.adminPage(
                tenantA, customType.id, queryAt, null, null, null, null, 0, 2, "code", "asc");
        assertEquals(3L, shadowAdmin.total());
        CatalogGateway.Page<CatalogItem> shadowMerged = catalogGateway.mergedOptions(
                tenantA, customType.id, queryAt, null, savedRoot.id, 0, 10);
        assertEquals(1L, shadowMerged.total());
        assertEquals(2, catalogGateway.descendants(tenantA, savedRoot.id, queryAt, 10).size());
        assertEquals(2, catalogGateway.parentIdsWithChildren(
                tenantA, List.of(savedRoot.id, savedV2.id), queryAt).size());
        assertEquals(1, catalogGateway.grantsByType(tenantA, customType.id).size());
        assertEquals(1, catalogGateway.typeRelationsParentsFresh(tenantA, customType.id).size());
        assertEquals(0L, shadow.fallbackCount(), "SHADOW_READ fallback must be 0");
        assertEquals(0L, shadow.mismatchCount(), "SHADOW_READ mismatch must be 0");

        // 7. Rollback to GATEWAY continues cleanly.
        int gwBefore = gwAccess.calls.get();
        settings.mode(PluginDataAccessMode.GATEWAY);
        assertEquals(6, catalogGateway.visibleTypes(tenantA).size());
        assertEquals(3L, catalogGateway.adminPage(
                tenantA, customType.id, queryAt, null, null, null, null, 0, 2, "code", "asc").total());
        assertEquals(gwBefore + 2, gwAccess.calls.get());
    }

    @Test
    void tenantIsolationAndDirectCrossPluginAtomicTransaction() throws Exception {
        settings.mode(PluginDataAccessMode.DIRECT);
        Map<String, Object> typeParams = new LinkedHashMap<>();
        typeParams.put("code", "ISOLATED_TYPE");
        typeParams.put("name_key", "ISOLATED");
        CatalogType typeA = catalogGateway.insertType(tenantA, typeParams, false);

        // Tenant B cannot see Tenant A's custom type and cannot query schema A directly.
        tenantContext.use(tenantB, null);
        assertEquals(5, catalogGateway.visibleTypes(tenantB).size());
        ApiException denied = assertThrows(ApiException.class, () -> direct.query(
                "catalog.cross.schema.probe",
                PluginSqlQuery.read("SELECT id FROM " + schemaA + ".catalog_types"),
                Map.of()));
        assertEquals(403, denied.getStatusCode());
        assertEquals(PluginDbErrorCode.PLUGIN_DB_PERMISSION_DENIED, denied.getCode());

        // CrossPluginEntityWriteService in DIRECT mode: atomic inbox + item insert & FK rollback.
        CrossPluginEntityWriteService cpService = new CrossPluginEntityWriteService(
                facade, tenantContext, new ObjectMapper());
        setField(cpService, "directRouterOverride", router);
        setField(cpService, "directDbClientOverride", dbClient);
        setField(cpService, "dispatchPublicKeyLocation", Optional.of(publicKeyFile.toString()));

        UUID eventOk = UUID.randomUUID();
        String keyOk = "form:" + UUID.randomUUID();
        tenantContext.use(tenantA, dispatchToken(tenantA, "catalog", eventOk));
        CrossPluginEntityWriteService.Outcome ok = cpService.apply(new CrossPluginEntityWriteDtos.Request(
                "1.0", eventOk, tenantA, "form", "catalog", "CatalogItem",
                Map.of("type_id", typeA.id.toString(), "code", "DIRECT-1", "name", "Direct Item",
                        "attributes", Map.of("mode", "direct")),
                keyOk, null));
        assertFalse(ok.duplicate());
        assertEquals(1, countTable(schemaA, "plg_catalog_cross_plugin_inbox"));
        assertEquals(1, countTable(schemaA, "catalog_items"));

        // FK failure on unknown type_id must roll back the inbox insert atomically in DIRECT mode!
        UUID eventBad = UUID.randomUUID();
        tenantContext.use(tenantA, dispatchToken(tenantA, "catalog", eventBad));
        ApiException fkFail = assertThrows(ApiException.class, () -> cpService.apply(
                new CrossPluginEntityWriteDtos.Request(
                        "1.0", eventBad, tenantA, "form", "catalog", "CatalogItem",
                        Map.of("type_id", UUID.randomUUID().toString(), "code", "DIRECT-BAD", "name", "Bad FK"),
                        "form:" + UUID.randomUUID(), null)));
        assertEquals(422, fkFail.getStatusCode());
        assertEquals(1, countTable(schemaA, "plg_catalog_cross_plugin_inbox"));
        assertEquals(1, countTable(schemaA, "catalog_items"));
    }

    private CatalogItem buildItem(UUID typeId, String code, String name, int sortOrder, Instant now) {
        CatalogItem item = new CatalogItem();
        item.typeId = typeId;
        item.versionGroupId = UUID.randomUUID();
        item.version = 1;
        item.code = code;
        item.name = name;
        item.sortOrder = sortOrder;
        item.status = CatalogStatus.ACTIVE;
        item.validFrom = now;
        item.createdAt = now;
        item.updatedAt = now;
        return item;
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
        String payload = base64Url(mapper.writeValueAsString(claims));
        Signature sig = Signature.getInstance("SHA256withRSA");
        sig.initSign(keyPair.getPrivate());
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
        private String serviceToken;

        MutableTenantContext(UUID tenantId, String serviceToken) {
            this.tenantId = tenantId;
            this.serviceToken = serviceToken;
        }

        void use(UUID tenantId, String serviceToken) {
            this.tenantId = tenantId;
            this.serviceToken = serviceToken;
        }

        @Override
        public UUID tenantId() {
            return tenantId;
        }

        @Override
        public String serviceToken() {
            return serviceToken;
        }
    }

    /**
     * Real PostgreSQL gateway mirror running the compiled query descriptors
     * inside the tenant's schema with {@code search_path} set, used to verify
     * 100% SHADOW_READ hash & totalRows parity and GATEWAY rollback.
     */
    private static final class RealPostgresCatalogGateway extends GatewayPluginDataAccess {
        private final String jdbcUrl;
        private final String schemaA;
        private final String schemaB;
        private final UUID tenantA;
        private final MutableTenantContext ctx;
        private final AtomicInteger calls = new AtomicInteger();

        RealPostgresCatalogGateway(String jdbcUrl, String schemaA, String schemaB, UUID tenantA,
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
            UUID tid = ctx.tenantId();
            try (Connection conn = DriverManager.getConnection(jdbcUrl, ADMIN_USER, ADMIN_PASSWORD)) {
                try (Statement st = conn.createStatement()) {
                    st.execute("SET search_path TO " + schema + ", public");
                }
                return switch (queryId) {
                    case "catalog.types.visible" -> run(conn,
                            "SELECT id, tenant_id, code, name_key, description_key, hierarchy_mode, "
                                    + "allowed_relations, allowed_parent_types, max_depth, min_parents, "
                                    + "allow_free_text, versioned, effective_dated, status, created_at, "
                                    + "updated_at, attributes_schema, system_type_id "
                                    + "FROM catalog_types WHERE (tenant_id IS NULL OR tenant_id = ?) "
                                    + "ORDER BY code ASC LIMIT 500 OFFSET 0",
                            "SELECT count(*) FROM catalog_types WHERE (tenant_id IS NULL OR tenant_id = ?)",
                            List.of(tid), List.of(tid));
                    case "catalog.types.system" -> run(conn,
                            "SELECT id, tenant_id, code, name_key, description_key, hierarchy_mode, "
                                    + "allowed_relations, allowed_parent_types, max_depth, min_parents, "
                                    + "allow_free_text, versioned, effective_dated, status, created_at, "
                                    + "updated_at, attributes_schema, system_type_id "
                                    + "FROM catalog_types WHERE tenant_id IS NULL "
                                    + "ORDER BY code ASC LIMIT 500 OFFSET 0",
                            "SELECT count(*) FROM catalog_types WHERE tenant_id IS NULL",
                            List.of(), List.of());
                    case "catalog.types.by.id" -> run(conn,
                            "SELECT id, tenant_id, code, name_key, description_key, hierarchy_mode, "
                                    + "allowed_relations, allowed_parent_types, max_depth, min_parents, "
                                    + "allow_free_text, versioned, effective_dated, status, created_at, "
                                    + "updated_at, attributes_schema, system_type_id "
                                    + "FROM catalog_types WHERE (tenant_id IS NULL OR tenant_id = ?) AND id = ? LIMIT 1",
                            null, List.of(tid, params.get("id")), List.of());
                    case "catalog.items.by.id" -> run(conn,
                            "SELECT id, tenant_id, type_id, version_group_id, version, code, name, name_en, "
                                    + "description, sort_order, status, valid_from, valid_to, supersedes_item_id, "
                                    + "created_at, updated_at, attributes, created_by, updated_by "
                                    + "FROM catalog_items WHERE (tenant_id IS NULL OR tenant_id = ?) AND id = ? LIMIT 1",
                            null, List.of(tid, params.get("id")), List.of());
                    case "catalog.items.by.ids" -> run(conn,
                            "SELECT id, tenant_id, type_id, version_group_id, version, code, name, name_en, "
                                    + "description, sort_order, status, valid_from, valid_to, supersedes_item_id, "
                                    + "created_at, updated_at, attributes, created_by, updated_by "
                                    + "FROM catalog_items WHERE (tenant_id IS NULL OR tenant_id = ?) AND id = ANY(?) "
                                    + "ORDER BY id ASC LIMIT 500 OFFSET 0",
                            "SELECT count(*) FROM catalog_items WHERE (tenant_id IS NULL OR tenant_id = ?) AND id = ANY(?)",
                            List.of(tid, params.get("ids")), List.of(tid, params.get("ids")));
                    case "catalog.items.admin" -> {
                        int size = ((Number) params.get("size")).intValue();
                        int offset = ((Number) params.get("page")).intValue() * size;
                        Instant asOf = (Instant) params.get("as_of");
                        String inner = "SELECT DISTINCT ON (t.code) t.* FROM catalog_items t "
                                + "WHERE (t.tenant_id IS NULL OR t.tenant_id = ?) AND t.type_id = ? "
                                + "AND (t.valid_from <= ? AND (t.valid_to IS NULL OR t.valid_to > ?)) "
                                + "ORDER BY t.code ASC, (t.tenant_id IS NULL) ASC";
                        List<Object> base = List.of(tid, params.get("type_id"), asOf, asOf);
                        List<Object> pageArgs = new ArrayList<>(base);
                        pageArgs.add(size);
                        pageArgs.add(offset);
                        yield run(conn,
                                "SELECT merged.id, merged.tenant_id, merged.type_id, merged.version_group_id, "
                                        + "merged.version, merged.code, merged.name, merged.name_en, merged.description, "
                                        + "merged.sort_order, merged.status, merged.valid_from, merged.valid_to, "
                                        + "merged.supersedes_item_id, merged.created_at, merged.updated_at, "
                                        + "merged.attributes, merged.created_by, merged.updated_by "
                                        + "FROM (" + inner + ") merged ORDER BY merged.code ASC, merged.id ASC LIMIT ? OFFSET ?",
                                "SELECT count(*) FROM (" + inner + ") merged",
                                pageArgs, base);
                    }
                    case "catalog.items.merged.options" -> {
                        int size = ((Number) params.get("size")).intValue();
                        int offset = ((Number) params.get("page")).intValue() * size;
                        Instant asOf = (Instant) params.get("as_of");
                        String inner = "SELECT DISTINCT ON (t.code) t.* FROM catalog_items t "
                                + "WHERE (t.tenant_id IS NULL OR t.tenant_id = ?) AND t.type_id = ? "
                                + "AND (t.valid_from <= ? AND (t.valid_to IS NULL OR t.valid_to > ?)) "
                                + "ORDER BY t.code ASC, (t.tenant_id IS NULL) ASC";
                        String outerWhere = " WHERE merged.status = 'ACTIVE' AND EXISTS ("
                                + "SELECT 1 FROM catalog_item_edges e WHERE e.child_item_id = merged.id "
                                + "AND e.parent_item_id = ? AND e.valid_from <= ? "
                                + "AND (e.valid_to IS NULL OR e.valid_to > ?) AND e.status = 'ACTIVE' "
                                + "AND (e.tenant_id IS NULL OR e.tenant_id = ?))";
                        List<Object> base = List.of(tid, params.get("type_id"), asOf, asOf,
                                params.get("parent_id"), asOf, asOf, tid);
                        List<Object> pageArgs = new ArrayList<>(base);
                        pageArgs.add(size);
                        pageArgs.add(offset);
                        yield run(conn,
                                "SELECT merged.id, merged.tenant_id, merged.type_id, merged.version_group_id, "
                                        + "merged.version, merged.code, merged.name, merged.name_en, merged.description, "
                                        + "merged.sort_order, merged.status, merged.valid_from, merged.valid_to, "
                                        + "merged.supersedes_item_id, merged.created_at, merged.updated_at, "
                                        + "merged.attributes, merged.created_by, merged.updated_by "
                                        + "FROM (" + inner + ") merged" + outerWhere
                                        + " ORDER BY merged.code ASC LIMIT ? OFFSET ?",
                                "SELECT count(*) FROM (" + inner + ") merged" + outerWhere,
                                pageArgs, base);
                    }
                    case "catalog.items.descendants" -> {
                        Instant asOf = (Instant) params.get("as_of");
                        int maxDepth = ((Number) params.get("max_depth")).intValue();
                        yield run(conn,
                                "WITH RECURSIVE subtree AS ("
                                        + "SELECT e.child_item_id AS id, 1 AS depth FROM catalog_item_edges e "
                                        + "WHERE e.parent_item_id = ? AND e.valid_from <= ? "
                                        + "AND (e.valid_to IS NULL OR e.valid_to > ?) AND e.status = 'ACTIVE' "
                                        + "AND (e.tenant_id IS NULL OR e.tenant_id = ?) "
                                        + "UNION ALL "
                                        + "SELECT e.child_item_id, s.depth + 1 FROM catalog_item_edges e "
                                        + "JOIN subtree s ON e.parent_item_id = s.id "
                                        + "WHERE e.valid_from <= ? AND (e.valid_to IS NULL OR e.valid_to > ?) "
                                        + "AND e.status = 'ACTIVE' AND (e.tenant_id IS NULL OR e.tenant_id = ?) "
                                        + "AND s.depth < ?"
                                        + ") SELECT t.id, t.tenant_id, t.type_id, t.version_group_id, t.version, "
                                        + "t.code, t.name, t.name_en, t.description, t.sort_order, t.status, "
                                        + "t.valid_from, t.valid_to, t.supersedes_item_id, t.created_at, "
                                        + "t.updated_at, t.attributes, t.created_by, t.updated_by "
                                        + "FROM catalog_items t JOIN subtree s ON s.id = t.id "
                                        + "WHERE (t.tenant_id IS NULL OR t.tenant_id = ?) ORDER BY t.id ASC",
                                null,
                                List.of(params.get("root_id"), asOf, asOf, tid, asOf, asOf, tid, maxDepth, tid),
                                List.of());
                    }
                    case "catalog.edges.parents.with.children" -> {
                        Instant asOf = (Instant) params.get("as_of");
                        List<Object> base = List.of(tid, params.get("parent_item_ids"), params.get("status"), asOf, asOf);
                        yield run(conn,
                                "SELECT DISTINCT parent_item_id FROM catalog_item_edges "
                                        + "WHERE (tenant_id IS NULL OR tenant_id = ?) AND parent_item_id = ANY(?) "
                                        + "AND status = ? AND (valid_from <= ? AND (valid_to IS NULL OR valid_to > ?)) "
                                        + "LIMIT 1000 OFFSET 0",
                                "SELECT count(*) FROM (SELECT DISTINCT parent_item_id FROM catalog_item_edges "
                                        + "WHERE (tenant_id IS NULL OR tenant_id = ?) AND parent_item_id = ANY(?) "
                                        + "AND status = ? AND (valid_from <= ? AND (valid_to IS NULL OR valid_to > ?))) d",
                                base, base);
                    }
                    case "catalog.grants.by.type" -> run(conn,
                            "SELECT id, tenant_id, type_id, role_code, can_read, can_write, created_at, updated_at "
                                    + "FROM catalog_type_grants WHERE tenant_id = ? AND type_id = ? "
                                    + "ORDER BY role_code ASC LIMIT 100 OFFSET 0",
                            "SELECT count(*) FROM catalog_type_grants WHERE tenant_id = ? AND type_id = ?",
                            List.of(tid, params.get("type_id")), List.of(tid, params.get("type_id")));
                    case "catalog.type.relations.parents" -> run(conn,
                            "SELECT id, tenant_id, parent_type_id, child_type_id, relation_type, sort_order, "
                                    + "status, created_at, updated_at, system_relation_id "
                                    + "FROM catalog_type_relations WHERE (tenant_id IS NULL OR tenant_id = ?) "
                                    + "AND child_type_id = ? ORDER BY relation_type ASC, sort_order ASC, created_at ASC "
                                    + "LIMIT 20 OFFSET 0",
                            "SELECT count(*) FROM catalog_type_relations WHERE (tenant_id IS NULL OR tenant_id = ?) "
                                    + "AND child_type_id = ?",
                            List.of(tid, params.get("type_id")), List.of(tid, params.get("type_id")));
                    default -> throw new IllegalArgumentException("Unexpected gateway query: " + queryId);
                };
            } catch (SQLException e) {
                throw new IllegalStateException("Gateway mirror failed for " + queryId, e);
            }
        }

        private static PluginQueryResult run(Connection conn, String sql, String countSql,
                                             List<Object> args, List<Object> countArgs) throws SQLException {
            long total = 0L;
            if (countSql != null) {
                try (PreparedStatement cs = conn.prepareStatement(countSql)) {
                    bindArgs(cs, countArgs);
                    try (ResultSet rs = cs.executeQuery()) {
                        total = rs.next() ? rs.getLong(1) : 0L;
                    }
                }
            }
            List<Map<String, Object>> rows = new ArrayList<>();
            try (PreparedStatement ps = conn.prepareStatement(sql)) {
                bindArgs(ps, args);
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

        private static void bindArgs(PreparedStatement ps, List<Object> args) throws SQLException {
            for (int i = 0; i < args.size(); i++) {
                Object v = args.get(i);
                int idx = i + 1;
                if (v == null) {
                    ps.setNull(idx, java.sql.Types.NULL);
                } else if (v instanceof Instant instant) {
                    ps.setTimestamp(idx, Timestamp.from(instant));
                } else if (v instanceof List<?> list) {
                    String type = !list.isEmpty() && list.get(0) instanceof UUID ? "uuid" : "text";
                    ps.setArray(idx, ps.getConnection().createArrayOf(type, list.toArray()));
                } else {
                    ps.setObject(idx, v);
                }
            }
        }

        private static Object normalize(Object v) throws SQLException {
            if (v == null) {
                return null;
            }
            if (v instanceof java.sql.Array arr) {
                Object[] items = (Object[]) arr.getArray();
                List<String> out = new ArrayList<>(items.length);
                for (Object item : items) {
                    out.add(item == null ? null : String.valueOf(item));
                }
                return out;
            }
            if (v instanceof Timestamp ts) {
                return ts.toInstant().toString();
            }
            if (v instanceof PGobject pg) {
                return pg.getValue();
            }
            if (v instanceof Number || v instanceof Boolean || v instanceof String) {
                return v;
            }
            return String.valueOf(v);
        }
    }
}
