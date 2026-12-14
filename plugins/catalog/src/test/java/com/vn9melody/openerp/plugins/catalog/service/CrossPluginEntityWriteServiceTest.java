package com.vn9melody.openerp.plugins.catalog.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.vn9melody.openerp.plugin.sdk.api.ApiException;
import com.vn9melody.openerp.plugin.sdk.data.PluginDataClient;
import com.vn9melody.openerp.plugin.sdk.data.PluginQueryResult;
import com.vn9melody.openerp.plugin.sdk.runtime.TenantContext;
import com.vn9melody.openerp.plugins.catalog.dto.CrossPluginEntityWriteDtos.LegacyProxyRequest;
import com.vn9melody.openerp.plugins.catalog.dto.CrossPluginEntityWriteDtos.Request;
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
import java.util.ArrayList;
import java.util.Base64;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.Assumptions;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestInstance;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * TASK-623 plugin-scope integration test: real PostgreSQL catalog schema with
 * the V1.1.1 inbox migration applied. Proves idempotent apply, tenant/entity
 * validation and the all-or-nothing inbox + catalog item transaction.
 */
@TestInstance(TestInstance.Lifecycle.PER_CLASS)
class CrossPluginEntityWriteServiceTest {

    private static final String DB_URL = env("CATALOG_IT_DB_URL",
            "jdbc:postgresql://localhost:5432/openerp_dev");
    private static final String DB_USER = env("CATALOG_IT_DB_USER", "openerp");
    private static final String DB_PASSWORD = env("CATALOG_IT_DB_PASSWORD", "openerp_dev_password");
    private static final UUID TENANT_A = UUID.randomUUID();
    private static final UUID TENANT_B = UUID.randomUUID();

    private Connection connection;
    private String schema;
    private MutableTenantContext context;
    private CrossPluginEntityWriteService service;
    private JdbcCatalogDataClient client;
    private UUID typeId;
    private static KeyPair keyPair;
    private static Path publicKeyFile;

    @BeforeAll
    void setUp() throws Exception {
        Class.forName("org.postgresql.Driver");
        try {
            connection = DriverManager.getConnection(DB_URL, DB_USER, DB_PASSWORD);
        } catch (SQLException unavailable) {
            Assumptions.abort("PostgreSQL is not available at " + DB_URL
                    + ": " + unavailable.getMessage());
        }
        schema = "catalog_it_" + UUID.randomUUID().toString().replace("-", "").substring(0, 10);
        try (Statement statement = connection.createStatement()) {
            statement.execute("CREATE EXTENSION IF NOT EXISTS btree_gist");
            statement.execute("CREATE EXTENSION IF NOT EXISTS pg_trgm");
            statement.execute("CREATE SCHEMA " + schema);
            statement.execute("SET search_path TO " + schema + ", public");
        }
        applyMigration("V1.0.0__initial_schema.sql");
        applyMigration("V1.1.1__catalog_cross_plugin_write_inbox.sql");
        try (PreparedStatement statement = connection.prepareStatement("""
                INSERT INTO %s.catalog_types (tenant_id, code, name_key)
                VALUES (?, 'DEPARTMENT', 'department')
                RETURNING id
                """.formatted(schema))) {
            statement.setObject(1, TENANT_A);
            try (ResultSet resultSet = statement.executeQuery()) {
                resultSet.next();
                typeId = resultSet.getObject(1, UUID.class);
            }
        }

        keyPair = KeyPairGenerator.getInstance("RSA").generateKeyPair();
        publicKeyFile = Files.createTempFile("catalog-dispatch-key-", ".pem");
        Files.writeString(publicKeyFile, pem(keyPair.getPublic()), StandardCharsets.UTF_8);
        context = new MutableTenantContext(TENANT_A, null);
        client = new JdbcCatalogDataClient(connection, schema, context);
        service = new CrossPluginEntityWriteService(client, context, new ObjectMapper());
        service.pluginKey = "catalog";
        service.dispatchPublicKeyLocation = java.util.Optional.of(publicKeyFile.toString());
    }

    @AfterAll
    void tearDown() throws Exception {
        if (publicKeyFile != null) {
            Files.deleteIfExists(publicKeyFile);
        }
        if (connection != null) {
            try (Statement statement = connection.createStatement()) {
                statement.execute("DROP SCHEMA IF EXISTS " + schema + " CASCADE");
            }
            connection.close();
        }
    }

    @BeforeEach
    void reset() throws Exception {
        service.dispatchPublicKeyLocation = java.util.Optional.of(publicKeyFile.toString());
        service.cachedPublicKey = null;
        service.entityWriteProxyRetired = false;
        context.use(TENANT_A, null);
        try (Statement statement = connection.createStatement()) {
            statement.execute("SET search_path TO " + schema + ", public");
            statement.executeUpdate("DELETE FROM plg_catalog_cross_plugin_inbox");
            statement.executeUpdate("DELETE FROM catalog_item_edges");
            statement.executeUpdate("DELETE FROM catalog_items");
        }
    }

    @Test
    void appliesCatalogItemAndInboxOnceWithDuplicateNoOp() throws Exception {
        Request request = request(UUID.randomUUID(), "form:" + UUID.randomUUID(), "D-001", "Phong ban");
        CrossPluginEntityWriteService.Outcome first = apply(request);
        assertFalse(first.duplicate());
        assertNotNull(first.aggregateId());
        assertEquals(1, count("catalog_items"));
        assertEquals(1, count("plg_catalog_cross_plugin_inbox"));
        Map<String, Object> item = one("SELECT * FROM catalog_items");
        assertEquals("D-001", item.get("code"));
        assertEquals(typeId, item.get("type_id"));
        assertEquals("{\"color\":\"blue\"}", String.valueOf(item.get("attributes")).replace(" ", ""));

        CrossPluginEntityWriteService.Outcome duplicate = apply(request);
        assertTrue(duplicate.duplicate());
        assertEquals(first.aggregateId(), duplicate.aggregateId());
        assertEquals(1, count("catalog_items"));
        assertEquals(1, count("plg_catalog_cross_plugin_inbox"));
    }

    @Test
    void duplicateIdempotencyKeyWithAnotherEventReturnsExisting() throws Exception {
        String key = "form:" + UUID.randomUUID();
        CrossPluginEntityWriteService.Outcome first =
                apply(request(UUID.randomUUID(), key, "D-002", "A"));
        CrossPluginEntityWriteService.Outcome second =
                apply(request(UUID.randomUUID(), key, "D-003", "B"));
        assertTrue(second.duplicate());
        assertEquals(first.aggregateId(), second.aggregateId());
        assertEquals(1, count("catalog_items"));
    }

    @Test
    void entityOutsidePluginIsForbidden() {
        Request request = new Request("1.0", UUID.randomUUID(), TENANT_A, "form", "catalog",
                "Employee", Map.of("employee_code", "X"), "form:" + UUID.randomUUID(), null);
        ApiException error = assertThrows(ApiException.class, () -> apply(request));
        assertEquals(403, error.getStatusCode());
        assertEquals("CROSS_PLUGIN_WRITE_TARGET_ENTITY_FORBIDDEN", error.getCode());
    }

    @Test
    void tenantMismatchIsForbidden() {
        Request request = new Request("1.0", UUID.randomUUID(), TENANT_B, "form", "catalog",
                "CatalogItem", Map.of("type_id", typeId.toString(), "code", "X", "name", "Y"),
                "form:" + UUID.randomUUID(), null);
        ApiException error = assertThrows(ApiException.class, () -> apply(request));
        assertEquals(403, error.getStatusCode());
        assertEquals("CROSS_PLUGIN_WRITE_TARGET_TENANT_MISMATCH", error.getCode());
    }

    @Test
    void missingRequiredFieldReturns422AndWritesNothing() throws Exception {
        Request request = new Request("1.0", UUID.randomUUID(), TENANT_A, "form", "catalog",
                "CatalogItem", Map.of("type_id", typeId.toString(), "name", "No code"),
                "form:" + UUID.randomUUID(), null);
        ApiException error = assertThrows(ApiException.class, () -> apply(request));
        assertEquals(422, error.getStatusCode());
        assertEquals(0, count("catalog_items"));
        assertEquals(0, count("plg_catalog_cross_plugin_inbox"));
    }

    @Test
    void foreignKeyFailureRollsBackTheInboxRow() throws Exception {
        Request request = new Request("1.0", UUID.randomUUID(), TENANT_A, "form", "catalog",
                "CatalogItem", Map.of("type_id", UUID.randomUUID().toString(),
                        "code", "D-404", "name", "Missing type"),
                "form:" + UUID.randomUUID(), null);
        ApiException error = assertThrows(ApiException.class, () -> apply(request));
        assertEquals(422, error.getStatusCode());
        assertEquals(0, count("catalog_items"));
        assertEquals(0, count("plg_catalog_cross_plugin_inbox"));
    }

    @Test
    void missingServiceTokenReturns401() {
        context.use(TENANT_A, null);
        Request request = request(UUID.randomUUID(), "form:" + UUID.randomUUID(), "D-005", "A");
        ApiException error = assertThrows(ApiException.class, () -> service.apply(request));
        assertEquals(401, error.getStatusCode());
    }

    @Test
    void tokenSignedWithAnotherKeyIsRejected() throws Exception {
        KeyPair other = KeyPairGenerator.getInstance("RSA").generateKeyPair();
        Request request = request(UUID.randomUUID(), "form:" + UUID.randomUUID(), "D-006", "A");
        context.use(TENANT_A, token(TENANT_A, "catalog", request.eventId(),
                "plugin-dispatch", "CROSS_PLUGIN_WRITE", other.getPrivate()));
        ApiException error = assertThrows(ApiException.class, () -> service.apply(request));
        assertEquals(401, error.getStatusCode());
        assertEquals("CROSS_PLUGIN_WRITE_TARGET_UNAUTHORIZED", error.getCode());
    }

    @Test
    void tokenWithDataPlaneAudienceIsForbidden() {
        Request request = request(UUID.randomUUID(), "form:" + UUID.randomUUID(), "D-007", "A");
        context.use(TENANT_A, token(TENANT_A, "catalog", request.eventId(),
                "plugin-data", "CROSS_PLUGIN_WRITE"));
        ApiException error = assertThrows(ApiException.class, () -> service.apply(request));
        assertEquals(403, error.getStatusCode());
        assertEquals("CROSS_PLUGIN_WRITE_TARGET_DISPATCH_FORBIDDEN", error.getCode());
    }

    @Test
    void tokenBoundToAnotherEventIsForbidden() {
        Request request = request(UUID.randomUUID(), "form:" + UUID.randomUUID(), "D-008", "A");
        context.use(TENANT_A, token(TENANT_A, "catalog", UUID.randomUUID(),
                "plugin-dispatch", "CROSS_PLUGIN_WRITE"));
        ApiException error = assertThrows(ApiException.class, () -> service.apply(request));
        assertEquals(403, error.getStatusCode());
        assertEquals("CROSS_PLUGIN_WRITE_TARGET_DISPATCH_FORBIDDEN", error.getCode());
    }

    @Test
    void missingDispatchVerificationKeyFailsClosed() {
        service.dispatchPublicKeyLocation = java.util.Optional.empty();
        service.cachedPublicKey = null;
        Request request = request(UUID.randomUUID(), "form:" + UUID.randomUUID(), "D-009", "A");
        context.use(TENANT_A, token(TENANT_A, "catalog", request.eventId(),
                "plugin-dispatch", "CROSS_PLUGIN_WRITE"));
        ApiException error = assertThrows(ApiException.class, () -> service.apply(request));
        assertEquals(401, error.getStatusCode());
        assertEquals("CROSS_PLUGIN_WRITE_TARGET_UNAUTHORIZED", error.getCode());
    }

    @Test
    void producerWithoutManifestGrantIsForbidden() throws Exception {
        Request request = new Request("1.0", UUID.randomUUID(), TENANT_A, "crm", "catalog",
                "CatalogItem", Map.of("type_id", typeId.toString(), "code", "D-010", "name", "A"),
                "form:" + UUID.randomUUID(), null);
        ApiException error = assertThrows(ApiException.class, () -> apply(request));
        assertEquals(403, error.getStatusCode());
        assertEquals("CROSS_PLUGIN_WRITE_TARGET_PRODUCER_FORBIDDEN", error.getCode());
        assertEquals(0, count("catalog_items"));
        assertEquals(0, count("plg_catalog_cross_plugin_inbox"));
    }

    @Test
    void fieldOutsideManifestAllowlistIsForbidden() throws Exception {
        Map<String, Object> record = new LinkedHashMap<>();
        record.put("type_id", typeId.toString());
        record.put("code", "D-011");
        record.put("name", "A");
        record.put("system_item_id", UUID.randomUUID().toString());
        Request request = new Request("1.0", UUID.randomUUID(), TENANT_A, "form", "catalog",
                "CatalogItem", record, "form:" + UUID.randomUUID(), null);
        ApiException error = assertThrows(ApiException.class, () -> apply(request));
        assertEquals(403, error.getStatusCode());
        assertEquals("CROSS_PLUGIN_WRITE_TARGET_FIELD_FORBIDDEN", error.getCode());
        assertEquals(0, count("catalog_items"));
        assertEquals(0, count("plg_catalog_cross_plugin_inbox"));
    }

    // ------------------------------------------------------------------
    // S-30 legacy proxy rollback endpoint tests (CONF 1.3 A3 / T21-08)
    // ------------------------------------------------------------------

    @Test
    void legacyProxyAppliesWhenNotRetiredAndIsIdempotentWithOutbox() throws Exception {
        String key = "form:" + UUID.randomUUID();
        Map<String, Object> record = new LinkedHashMap<>();
        record.put("type_id", typeId.toString());
        record.put("code", "S30-001");
        record.put("name", "Proxy Created");
        record.put("attributes", Map.of("via", "proxy"));

        // 1. Legacy PROXY writes CatalogItem + inbox when retired=false.
        context.use(TENANT_A, serviceToken(TENANT_A, "catalog", "plugin-data"));
        CrossPluginEntityWriteService.Outcome viaProxy = service.applyLegacyProxy(
                new LegacyProxyRequest("CatalogItem", record, key, null));
        assertFalse(viaProxy.duplicate());
        assertNotNull(viaProxy.aggregateId());
        assertEquals(1, count("catalog_items"));
        assertEquals(1, count("plg_catalog_cross_plugin_inbox"));

        // 2. Switching to OUTBOX with the same (tenant_id, idempotency_key) returns the same aggregate_id.
        Request outboxReq = new Request("1.0", UUID.randomUUID(), TENANT_A, "form", "catalog",
                "CatalogItem", record, key, null);
        CrossPluginEntityWriteService.Outcome viaOutbox = apply(outboxReq);
        assertTrue(viaOutbox.duplicate());
        assertEquals(viaProxy.aggregateId(), viaOutbox.aggregateId());
        assertEquals(1, count("catalog_items"));
        assertEquals(1, count("plg_catalog_cross_plugin_inbox"));
    }

    @Test
    void outboxFirstThenLegacyProxyReturnsSameAggregateIdWithoutDuplicate() throws Exception {
        String key = "form:" + UUID.randomUUID();
        Request outboxReq = request(UUID.randomUUID(), key, "S30-002", "Outbox First");
        CrossPluginEntityWriteService.Outcome viaOutbox = apply(outboxReq);
        assertFalse(viaOutbox.duplicate());
        assertEquals(1, count("catalog_items"));

        context.use(TENANT_A, serviceToken(TENANT_A, "catalog", "plugin-data"));
        CrossPluginEntityWriteService.Outcome viaProxy = service.applyLegacyProxy(
                new LegacyProxyRequest("CatalogItem", outboxReq.record(), key, null));
        assertTrue(viaProxy.duplicate());
        assertEquals(viaOutbox.aggregateId(), viaProxy.aggregateId());
        assertEquals(1, count("catalog_items"));
        assertEquals(1, count("plg_catalog_cross_plugin_inbox"));
    }

    @Test
    void legacyProxyReturns410WhenRetiredFlagEnabled() throws Exception {
        service.entityWriteProxyRetired = true;
        context.use(TENANT_A, serviceToken(TENANT_A, "catalog", "plugin-data"));
        ApiException error = assertThrows(ApiException.class, () -> service.applyLegacyProxy(
                new LegacyProxyRequest("CatalogItem",
                        Map.of("type_id", typeId.toString(), "code", "S30-410", "name", "Retired"),
                        "form:" + UUID.randomUUID(), null)));
        assertEquals(410, error.getStatusCode());
        assertEquals("ENTITY_WRITE_PROXY_RETIRED", error.getCode());
        assertEquals(0, count("catalog_items"));
        assertEquals(0, count("plg_catalog_cross_plugin_inbox"));
    }

    @Test
    void legacyProxyRejectsFieldOutsideM11Allowlist() throws Exception {
        Map<String, Object> record = new LinkedHashMap<>();
        record.put("type_id", typeId.toString());
        record.put("code", "S30-403");
        record.put("name", "Forbidden Field");
        record.put("system_item_id", UUID.randomUUID().toString());
        context.use(TENANT_A, serviceToken(TENANT_A, "catalog", "plugin-data"));
        ApiException error = assertThrows(ApiException.class, () -> service.applyLegacyProxy(
                new LegacyProxyRequest("CatalogItem", record, "form:" + UUID.randomUUID(), null)));
        assertEquals(403, error.getStatusCode());
        assertEquals("CROSS_PLUGIN_WRITE_TARGET_FIELD_FORBIDDEN", error.getCode());
        assertEquals(0, count("catalog_items"));
        assertEquals(0, count("plg_catalog_cross_plugin_inbox"));
    }

    @Test
    void legacyProxyRejectsInvalidAudienceAndWrongSigningKey() throws Exception {
        Map<String, Object> record = Map.of("type_id", typeId.toString(), "code", "S30-AUTH", "name", "Auth");
        LegacyProxyRequest req = new LegacyProxyRequest("CatalogItem", record, "form:" + UUID.randomUUID(), null);

        context.use(TENANT_A, serviceToken(TENANT_A, "catalog", "unknown-aud"));
        ApiException badAud = assertThrows(ApiException.class, () -> service.applyLegacyProxy(req));
        assertEquals(403, badAud.getStatusCode());
        assertEquals("CROSS_PLUGIN_WRITE_TARGET_DISPATCH_FORBIDDEN", badAud.getCode());

        KeyPair other = KeyPairGenerator.getInstance("RSA").generateKeyPair();
        context.use(TENANT_A, serviceToken(TENANT_A, "catalog", "plugin-data", other.getPrivate()));
        ApiException badSig = assertThrows(ApiException.class, () -> service.applyLegacyProxy(req));
        assertEquals(401, badSig.getStatusCode());
        assertEquals("CROSS_PLUGIN_WRITE_TARGET_UNAUTHORIZED", badSig.getCode());
    }

    private static String serviceToken(UUID tenantId, String pluginKey, String audience) {
        return serviceToken(tenantId, pluginKey, audience, keyPair.getPrivate());
    }

    private static String serviceToken(UUID tenantId, String pluginKey, String audience, PrivateKey signingKey) {
        try {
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
            String payload = base64Url(mapper.writeValueAsString(claims));
            Signature signature = Signature.getInstance("SHA256withRSA");
            signature.initSign(signingKey);
            signature.update((header + "." + payload).getBytes(StandardCharsets.US_ASCII));
            return header + "." + payload + "." + Base64.getUrlEncoder().withoutPadding()
                    .encodeToString(signature.sign());
        } catch (Exception e) {
            throw new IllegalStateException(e);
        }
    }

    private CrossPluginEntityWriteService.Outcome apply(Request request) {
        context.use(TENANT_A, token(TENANT_A, "catalog", request.eventId(),
                "plugin-dispatch", "CROSS_PLUGIN_WRITE"));
        return service.apply(request);
    }

    private Request request(UUID eventId, String key, String code, String name) {
        Map<String, Object> record = new LinkedHashMap<>();
        record.put("type_id", typeId.toString());
        record.put("code", code);
        record.put("name", name);
        record.put("attributes", Map.of("color", "blue"));
        return new Request("1.0", eventId, TENANT_A, "form", "catalog", "CatalogItem",
                record, key, null);
    }

    private static String token(UUID tenantId, String pluginKey, UUID eventId, String audience,
                                String dispatchScope) {
        return token(tenantId, pluginKey, eventId, audience, dispatchScope, keyPair.getPrivate());
    }

    private static String token(UUID tenantId, String pluginKey, UUID eventId, String audience,
                                String dispatchScope, PrivateKey signingKey) {
        try {
            ObjectMapper mapper = new ObjectMapper();
            String header = base64Url("{\"alg\":\"RS256\"}");
            Map<String, Object> claims = new LinkedHashMap<>();
            claims.put("iss", "https://openerp.9ms.io.vn/auth");
            claims.put("sub", "core:cross-plugin-dispatcher");
            claims.put("type", "PLUGIN_SERVICE");
            claims.put("tenant_id", tenantId.toString());
            claims.put("plugin_key", pluginKey);
            claims.put("scope", "TENANT");
            claims.put("aud", audience);
            claims.put("dispatch_scope", dispatchScope);
            claims.put("event_id", eventId.toString());
            claims.put("jti", UUID.randomUUID().toString());
            claims.put("exp", System.currentTimeMillis() / 1000 + 30);
            String payload = base64Url(mapper.writeValueAsString(claims));
            Signature signature = Signature.getInstance("SHA256withRSA");
            signature.initSign(signingKey);
            signature.update((header + "." + payload).getBytes(StandardCharsets.US_ASCII));
            return header + "." + payload + "." + Base64.getUrlEncoder().withoutPadding()
                    .encodeToString(signature.sign());
        } catch (Exception e) {
            throw new IllegalStateException(e);
        }
    }

    private static String pem(PublicKey key) {
        return "-----BEGIN PUBLIC KEY-----\n"
                + Base64.getMimeEncoder(64, "\n".getBytes(StandardCharsets.US_ASCII))
                        .encodeToString(key.getEncoded())
                + "\n-----END PUBLIC KEY-----\n";
    }

    private static String base64Url(String value) {
        return Base64.getUrlEncoder().withoutPadding()
                .encodeToString(value.getBytes(StandardCharsets.UTF_8));
    }

    private long count(String table) throws SQLException {
        try (Statement statement = connection.createStatement();
             ResultSet resultSet = statement.executeQuery("SELECT count(*) FROM " + table)) {
            resultSet.next();
            return resultSet.getLong(1);
        }
    }

    private Map<String, Object> one(String sql) throws SQLException {
        try (Statement statement = connection.createStatement();
             ResultSet resultSet = statement.executeQuery(sql)) {
            return resultSet.next() ? row(resultSet) : Map.of();
        }
    }

    private void applyMigration(String file) throws Exception {
        Path path = Path.of("migrations", file);
        if (!Files.exists(path)) {
            path = Path.of("plugins", "catalog", "migrations", file);
        }
        String sql = Files.readString(path, StandardCharsets.UTF_8);
        try (Statement statement = connection.createStatement()) {
            statement.execute("SET search_path TO " + schema + ", public");
            statement.execute(sql);
        }
    }

    private static Map<String, Object> row(ResultSet resultSet) throws SQLException {
        Map<String, Object> row = new LinkedHashMap<>();
        ResultSetMetaData meta = resultSet.getMetaData();
        for (int index = 1; index <= meta.getColumnCount(); index++) {
            row.put(meta.getColumnLabel(index), resultSet.getObject(index));
        }
        return row;
    }

    private static String env(String name, String fallback) {
        String value = System.getenv(name);
        return value == null || value.isBlank() ? fallback : value;
    }

    static final class MutableTenantContext extends TenantContext {
        private UUID tenantId;
        private String serviceToken;

        MutableTenantContext(UUID tenantId, String serviceToken) {
            use(tenantId, serviceToken);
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

    /** JDBC implementation of the real named queries; the batch is transactional. */
    static final class JdbcCatalogDataClient extends PluginDataClient {

        private final Connection connection;
        private final String schema;
        private final MutableTenantContext context;

        JdbcCatalogDataClient(Connection connection, String schema, MutableTenantContext context) {
            this.connection = connection;
            this.schema = schema;
            this.context = context;
        }

        @Override
        public PluginQueryResult query(String queryId, Map<String, ?> params) {
            try {
                return switch (queryId) {
                    case "catalog.cross_plugin_inbox.get" -> select("""
                            SELECT * FROM %s.plg_catalog_cross_plugin_inbox
                            WHERE tenant_id = ? AND event_id = ?
                            """, context.tenantId(), uuid(params.get("event_id")));
                    case "catalog.cross_plugin_inbox.by_key" -> select("""
                            SELECT * FROM %s.plg_catalog_cross_plugin_inbox
                            WHERE tenant_id = ? AND idempotency_key = ?
                            """, context.tenantId(), params.get("idempotency_key"));
                    default -> throw new IllegalStateException("Unsupported query " + queryId);
                };
            } catch (SQLException e) {
                throw new IllegalStateException(e);
            }
        }

        @Override
        public PluginQueryResult write(String queryId, Map<String, ?> params) {
            try {
                return switch (queryId) {
                    case "catalog.cross_plugin_inbox.insert" -> insertInbox(params);
                    case "catalog.cross_plugin_write.insert" -> insertCatalogItem(params);
                    default -> throw new IllegalStateException("Unsupported write " + queryId);
                };
            } catch (SQLException e) {
                throw new IllegalStateException(e);
            }
        }

        @Override
        public List<PluginQueryResult> executeBatch(List<BatchStatement> statements) {
            try {
                connection.setAutoCommit(false);
                List<PluginQueryResult> results = new ArrayList<>();
                for (BatchStatement statement : statements) {
                    results.add(write(statement.queryId(), statement.params()));
                }
                connection.commit();
                return results;
            } catch (RuntimeException e) {
                try {
                    connection.rollback();
                } catch (SQLException ignored) {
                    // Preserve the original failure.
                }
                throw e;
            } catch (SQLException e) {
                try {
                    connection.rollback();
                } catch (SQLException ignored) {
                    // Preserve the original failure.
                }
                throw new IllegalStateException(e);
            } finally {
                try {
                    connection.setAutoCommit(true);
                } catch (SQLException ignored) {
                    // Connection is closed by the fixture.
                }
            }
        }

        private PluginQueryResult insertInbox(Map<String, ?> params) throws SQLException {
            try (PreparedStatement statement = connection.prepareStatement("""
                    INSERT INTO %s.plg_catalog_cross_plugin_inbox
                        (event_id, tenant_id, idempotency_key, target_entity, aggregate_id)
                    VALUES (?, ?, ?, ?, ?)
                    RETURNING *
                    """.formatted(schema))) {
                statement.setObject(1, uuid(params.get("event_id")));
                statement.setObject(2, context.tenantId());
                statement.setString(3, (String) params.get("idempotency_key"));
                statement.setString(4, (String) params.get("target_entity"));
                statement.setString(5, (String) params.get("aggregate_id"));
                return rows(statement);
            }
        }

        private PluginQueryResult insertCatalogItem(Map<String, ?> params) throws SQLException {
            Map<String, Object> values = new LinkedHashMap<>();
            values.put("id", uuid(params.get("aggregate_id")));
            values.put("tenant_id", context.tenantId());
            values.put("type_id", uuid(params.get("type_id")));
            values.put("version_group_id", uuid(params.get("version_group_id")));
            values.put("version", params.get("version"));
            values.put("code", params.get("code"));
            values.put("name", params.get("name"));
            if (params.get("attributes") != null) {
                values.put("attributes", params.get("attributes"));
            }
            String columns = String.join(", ", values.keySet());
            String marks = String.join(", ", values.keySet().stream()
                    .map(key -> "attributes".equals(key) ? "?::jsonb" : "?").toList());
            try (PreparedStatement statement = connection.prepareStatement("""
                    INSERT INTO %s.catalog_items (%s)
                    VALUES (%s)
                    RETURNING *
                    """.formatted(schema, columns, marks))) {
                int index = 1;
                for (Object value : values.values()) {
                    statement.setObject(index++, value);
                }
                return rows(statement);
            }
        }

        private PluginQueryResult select(String template, Object... params) throws SQLException {
            try (PreparedStatement statement = connection.prepareStatement(template.formatted(schema))) {
                for (int index = 0; index < params.length; index++) {
                    statement.setObject(index + 1, params[index]);
                }
                return rows(statement);
            }
        }

        private PluginQueryResult rows(PreparedStatement statement) throws SQLException {
            List<Map<String, Object>> rows = new ArrayList<>();
            try (ResultSet resultSet = statement.executeQuery()) {
                while (resultSet.next()) {
                    rows.add(row(resultSet));
                }
            }
            return new PluginQueryResult(rows, rows.size(), rows.size());
        }

        private static UUID uuid(Object value) {
            return value == null ? null : UUID.fromString(value.toString());
        }
    }
}
