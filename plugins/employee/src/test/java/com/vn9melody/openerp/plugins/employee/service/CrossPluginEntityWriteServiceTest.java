package com.vn9melody.openerp.plugins.employee.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.vn9melody.openerp.plugin.sdk.api.ApiException;
import com.vn9melody.openerp.plugin.sdk.data.PluginDataClient;
import com.vn9melody.openerp.plugin.sdk.data.PluginQueryResult;
import com.vn9melody.openerp.plugin.sdk.data.PluginSqlQuery;
import com.vn9melody.openerp.plugin.sdk.runtime.TenantContext;
import com.vn9melody.openerp.plugins.employee.dto.CrossPluginEntityWriteDtos.LegacyProxyRequest;
import com.vn9melody.openerp.plugins.employee.dto.CrossPluginEntityWriteDtos.Request;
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
 * TASK-623 plugin-scope integration test: real PostgreSQL employee schema with
 * the V1.2.1 inbox migration applied. Proves idempotent apply, tenant/entity
 * validation and the all-or-nothing inbox + profile transaction. No H2/mock DB.
 */
@TestInstance(TestInstance.Lifecycle.PER_CLASS)
class CrossPluginEntityWriteServiceTest {

    private static final String DB_URL = env("EMPLOYEE_IT_DB_URL",
            "jdbc:postgresql://localhost:5432/openerp_dev");
    private static final String DB_USER = env("EMPLOYEE_IT_DB_USER", "openerp");
    private static final String DB_PASSWORD = env("EMPLOYEE_IT_DB_PASSWORD", "openerp_dev_password");
    private static final UUID TENANT_A = UUID.randomUUID();
    private static final UUID TENANT_B = UUID.randomUUID();

    private Connection connection;
    private String schema;
    private MutableTenantContext context;
    private CrossPluginEntityWriteService service;
    private JdbcEmployeeDataClient client;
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
        schema = "employee_it_" + UUID.randomUUID().toString().replace("-", "").substring(0, 10);
        try (Statement statement = connection.createStatement()) {
            statement.execute("CREATE SCHEMA " + schema);
            statement.execute("SET search_path TO " + schema + ", public");
        }
        applyMigration("V1.0.0__employee_schema.sql");
        applyMigration("V1.2.1__employee_cross_plugin_write_inbox.sql");

        keyPair = KeyPairGenerator.getInstance("RSA").generateKeyPair();
        publicKeyFile = Files.createTempFile("employee-dispatch-key-", ".pem");
        Files.writeString(publicKeyFile, pem(keyPair.getPublic()), StandardCharsets.UTF_8);
        context = new MutableTenantContext(TENANT_A, null);
        client = new JdbcEmployeeDataClient(connection, schema, context);
        service = new CrossPluginEntityWriteService(client, context);
        service.pluginKey = "employee";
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
            statement.executeUpdate("DELETE FROM plg_employee_cross_plugin_inbox");
            statement.executeUpdate("DELETE FROM plg_employee_profiles");
        }
    }

    @Test
    void appliesProfileAndInboxOnceWithDuplicateNoOp() throws Exception {
        UUID eventId = UUID.randomUUID();
        Request request = request(eventId, "form:" + UUID.randomUUID(), "NV-001", "Nguyen Van A");

        CrossPluginEntityWriteService.Outcome first = apply(request);
        assertFalse(first.duplicate());
        assertNotNull(first.aggregateId());
        assertEquals(1, count("plg_employee_profiles"));
        assertEquals(1, count("plg_employee_cross_plugin_inbox"));
        Map<String, Object> inbox = one("SELECT * FROM plg_employee_cross_plugin_inbox");
        assertEquals(first.aggregateId(), inbox.get("aggregate_id"));

        CrossPluginEntityWriteService.Outcome duplicate = apply(request);
        assertTrue(duplicate.duplicate());
        assertEquals(first.aggregateId(), duplicate.aggregateId());
        assertEquals(1, count("plg_employee_profiles"));
        assertEquals(1, count("plg_employee_cross_plugin_inbox"));
    }

    @Test
    void duplicateIdempotencyKeyWithAnotherEventReturnsExisting() throws Exception {
        String key = "form:" + UUID.randomUUID();
        CrossPluginEntityWriteService.Outcome first =
                apply(request(UUID.randomUUID(), key, "NV-002", "Tran B"));
        CrossPluginEntityWriteService.Outcome second =
                apply(request(UUID.randomUUID(), key, "NV-003", "Le C"));
        assertTrue(second.duplicate());
        assertEquals(first.aggregateId(), second.aggregateId());
        assertEquals(1, count("plg_employee_profiles"));
        assertEquals(1, count("plg_employee_cross_plugin_inbox"));
    }

    @Test
    void entityOutsidePluginIsForbidden() {
        Request request = new Request("1.0", UUID.randomUUID(), TENANT_A, "form", "employee",
                "CatalogItem", Map.of("code", "X"), "form:" + UUID.randomUUID(), null);
        ApiException error = assertThrows(ApiException.class, () -> apply(request));
        assertEquals(403, error.getStatusCode());
        assertEquals("CROSS_PLUGIN_WRITE_TARGET_ENTITY_FORBIDDEN", error.getCode());
    }

    @Test
    void tenantMismatchIsForbidden() {
        Request request = new Request("1.0", UUID.randomUUID(), TENANT_B, "form", "employee",
                "Employee", Map.of("employee_code", "X", "full_name", "Y"),
                "form:" + UUID.randomUUID(), null);
        ApiException error = assertThrows(ApiException.class, () -> apply(request));
        assertEquals(403, error.getStatusCode());
        assertEquals("CROSS_PLUGIN_WRITE_TARGET_TENANT_MISMATCH", error.getCode());
    }

    @Test
    void missingRequiredFieldReturns422AndWritesNothing() throws Exception {
        Request request = new Request("1.0", UUID.randomUUID(), TENANT_A, "form", "employee",
                "Employee", Map.of("employee_code", "NV-004"),
                "form:" + UUID.randomUUID(), null);
        ApiException error = assertThrows(ApiException.class, () -> apply(request));
        assertEquals(422, error.getStatusCode());
        assertEquals(0, count("plg_employee_profiles"));
        assertEquals(0, count("plg_employee_cross_plugin_inbox"));
    }

    @Test
    void emptyRecordReturns400() {
        Request request = new Request("1.0", UUID.randomUUID(), TENANT_A, "form", "employee",
                "Employee", Map.of(), "form:" + UUID.randomUUID(), null);
        ApiException error = assertThrows(ApiException.class, () -> apply(request));
        assertEquals(400, error.getStatusCode());
    }

    @Test
    void missingServiceTokenReturns401() {
        context.use(TENANT_A, null);
        Request request = request(UUID.randomUUID(), "form:" + UUID.randomUUID(), "NV-005", "A");
        ApiException error = assertThrows(ApiException.class, () -> service.apply(request));
        assertEquals(401, error.getStatusCode());
    }

    @Test
    void tokenForAnotherPluginIsForbidden() {
        Request request = request(UUID.randomUUID(), "form:" + UUID.randomUUID(), "NV-006", "A");
        context.use(TENANT_A, token(TENANT_A, "catalog", request.eventId(),
                "plugin-dispatch", "CROSS_PLUGIN_WRITE"));
        ApiException error = assertThrows(ApiException.class, () -> service.apply(request));
        assertEquals(403, error.getStatusCode());
    }

    @Test
    void tokenSignedWithAnotherKeyIsRejected() throws Exception {
        KeyPair other = KeyPairGenerator.getInstance("RSA").generateKeyPair();
        Request request = request(UUID.randomUUID(), "form:" + UUID.randomUUID(), "NV-008", "A");
        context.use(TENANT_A, token(TENANT_A, "employee", request.eventId(),
                "plugin-dispatch", "CROSS_PLUGIN_WRITE", other.getPrivate()));
        ApiException error = assertThrows(ApiException.class, () -> service.apply(request));
        assertEquals(401, error.getStatusCode());
        assertEquals("CROSS_PLUGIN_WRITE_TARGET_UNAUTHORIZED", error.getCode());
    }

    @Test
    void tokenWithDataPlaneAudienceIsForbidden() {
        Request request = request(UUID.randomUUID(), "form:" + UUID.randomUUID(), "NV-009", "A");
        context.use(TENANT_A, token(TENANT_A, "employee", request.eventId(),
                "plugin-data", "CROSS_PLUGIN_WRITE"));
        ApiException error = assertThrows(ApiException.class, () -> service.apply(request));
        assertEquals(403, error.getStatusCode());
        assertEquals("CROSS_PLUGIN_WRITE_TARGET_DISPATCH_FORBIDDEN", error.getCode());
    }

    @Test
    void tokenWithWrongDispatchScopeIsForbidden() {
        Request request = request(UUID.randomUUID(), "form:" + UUID.randomUUID(), "NV-010", "A");
        context.use(TENANT_A, token(TENANT_A, "employee", request.eventId(),
                "plugin-dispatch", "OTHER_SCOPE"));
        ApiException error = assertThrows(ApiException.class, () -> service.apply(request));
        assertEquals(403, error.getStatusCode());
        assertEquals("CROSS_PLUGIN_WRITE_TARGET_DISPATCH_FORBIDDEN", error.getCode());
    }

    @Test
    void tokenBoundToAnotherEventIsForbidden() {
        Request request = request(UUID.randomUUID(), "form:" + UUID.randomUUID(), "NV-011", "A");
        context.use(TENANT_A, token(TENANT_A, "employee", UUID.randomUUID(),
                "plugin-dispatch", "CROSS_PLUGIN_WRITE"));
        ApiException error = assertThrows(ApiException.class, () -> service.apply(request));
        assertEquals(403, error.getStatusCode());
        assertEquals("CROSS_PLUGIN_WRITE_TARGET_DISPATCH_FORBIDDEN", error.getCode());
    }

    @Test
    void missingDispatchVerificationKeyFailsClosed() {
        service.dispatchPublicKeyLocation = java.util.Optional.empty();
        service.cachedPublicKey = null;
        Request request = request(UUID.randomUUID(), "form:" + UUID.randomUUID(), "NV-012", "A");
        context.use(TENANT_A, token(TENANT_A, "employee", request.eventId(),
                "plugin-dispatch", "CROSS_PLUGIN_WRITE"));
        ApiException error = assertThrows(ApiException.class, () -> service.apply(request));
        assertEquals(401, error.getStatusCode());
        assertEquals("CROSS_PLUGIN_WRITE_TARGET_UNAUTHORIZED", error.getCode());
    }

    @Test
    void producerWithoutManifestGrantIsForbidden() throws Exception {
        Request request = new Request("1.0", UUID.randomUUID(), TENANT_A, "crm", "employee",
                "Employee", Map.of("employee_code", "NV-013", "full_name", "A"),
                "form:" + UUID.randomUUID(), null);
        ApiException error = assertThrows(ApiException.class, () -> apply(request));
        assertEquals(403, error.getStatusCode());
        assertEquals("CROSS_PLUGIN_WRITE_TARGET_PRODUCER_FORBIDDEN", error.getCode());
        assertEquals(0, count("plg_employee_profiles"));
        assertEquals(0, count("plg_employee_cross_plugin_inbox"));
    }

    @Test
    void fieldOutsideManifestAllowlistIsForbidden() throws Exception {
        Map<String, Object> record = new LinkedHashMap<>();
        record.put("employee_code", "NV-014");
        record.put("full_name", "A");
        record.put("archived_at", "2026-12-09T00:00:00Z");
        Request request = new Request("1.0", UUID.randomUUID(), TENANT_A, "form", "employee",
                "Employee", record, "form:" + UUID.randomUUID(), null);
        ApiException error = assertThrows(ApiException.class, () -> apply(request));
        assertEquals(403, error.getStatusCode());
        assertEquals("CROSS_PLUGIN_WRITE_TARGET_FIELD_FORBIDDEN", error.getCode());
        assertEquals(0, count("plg_employee_profiles"));
        assertEquals(0, count("plg_employee_cross_plugin_inbox"));
    }

    @Test
    void failedEntityInsertRollsBackTheInboxRow() throws Exception {
        try (PreparedStatement statement = connection.prepareStatement("""
                INSERT INTO plg_employee_profiles
                    (tenant_id, employee_code, full_name)
                VALUES (?, ?, ?)
                """)) {
            statement.setObject(1, TENANT_A);
            statement.setString(2, "NV-007");
            statement.setString(3, "Existing");
            statement.executeUpdate();
        }
        UUID eventId = UUID.randomUUID();
        Request request = request(eventId, "form:" + UUID.randomUUID(), "NV-007", "Duplicate code");
        ApiException error = assertThrows(ApiException.class, () -> apply(request));
        assertEquals(422, error.getStatusCode());
        assertEquals(1, count("plg_employee_profiles"));
        assertEquals(0, count("plg_employee_cross_plugin_inbox"));
    }

    // ------------------------------------------------------------------
    // S-30 legacy proxy rollback endpoint tests (CONF 1.3 A3 / T21-08)
    // ------------------------------------------------------------------

    @Test
    void legacyProxyAppliesWhenNotRetiredAndIsIdempotentWithOutbox() throws Exception {
        String key = "form:" + UUID.randomUUID();
        Map<String, Object> record = new LinkedHashMap<>();
        record.put("employee_code", "S30-001");
        record.put("full_name", "Proxy Created");
        record.put("work_email", "s30-001@example.com");

        // 1. Legacy PROXY writes Employee + inbox when retired=false.
        context.use(TENANT_A, serviceToken(TENANT_A, "employee", "plugin-data"));
        CrossPluginEntityWriteService.Outcome viaProxy = service.applyLegacyProxy(
                new LegacyProxyRequest("Employee", record, key, null));
        assertFalse(viaProxy.duplicate());
        assertNotNull(viaProxy.aggregateId());
        assertEquals(1, count("plg_employee_profiles"));
        assertEquals(1, count("plg_employee_cross_plugin_inbox"));

        // 2. Switching to OUTBOX with the same (tenant_id, idempotency_key) returns the same aggregate_id.
        Request outboxReq = new Request("1.0", UUID.randomUUID(), TENANT_A, "form", "employee",
                "Employee", record, key, null);
        CrossPluginEntityWriteService.Outcome viaOutbox = apply(outboxReq);
        assertTrue(viaOutbox.duplicate());
        assertEquals(viaProxy.aggregateId(), viaOutbox.aggregateId());
        assertEquals(1, count("plg_employee_profiles"));
        assertEquals(1, count("plg_employee_cross_plugin_inbox"));
    }

    @Test
    void outboxFirstThenLegacyProxyReturnsSameAggregateIdWithoutDuplicate() throws Exception {
        String key = "form:" + UUID.randomUUID();
        Request outboxReq = request(UUID.randomUUID(), key, "S30-002", "Outbox First");
        CrossPluginEntityWriteService.Outcome viaOutbox = apply(outboxReq);
        assertFalse(viaOutbox.duplicate());
        assertEquals(1, count("plg_employee_profiles"));

        context.use(TENANT_A, serviceToken(TENANT_A, "employee", "plugin-data"));
        CrossPluginEntityWriteService.Outcome viaProxy = service.applyLegacyProxy(
                new LegacyProxyRequest("Employee", outboxReq.record(), key, null));
        assertTrue(viaProxy.duplicate());
        assertEquals(viaOutbox.aggregateId(), viaProxy.aggregateId());
        assertEquals(1, count("plg_employee_profiles"));
        assertEquals(1, count("plg_employee_cross_plugin_inbox"));
    }

    @Test
    void legacyProxyReturns410WhenRetiredFlagEnabled() throws Exception {
        service.entityWriteProxyRetired = true;
        context.use(TENANT_A, serviceToken(TENANT_A, "employee", "plugin-data"));
        ApiException error = assertThrows(ApiException.class, () -> service.applyLegacyProxy(
                new LegacyProxyRequest("Employee",
                        Map.of("employee_code", "S30-410", "full_name", "Retired"),
                        "form:" + UUID.randomUUID(), null)));
        assertEquals(410, error.getStatusCode());
        assertEquals("ENTITY_WRITE_PROXY_RETIRED", error.getCode());
        assertEquals(0, count("plg_employee_profiles"));
        assertEquals(0, count("plg_employee_cross_plugin_inbox"));
    }

    @Test
    void legacyProxyRejectsFieldOutsideM11AllowlistAndTenantId() throws Exception {
        Map<String, Object> record = new LinkedHashMap<>();
        record.put("employee_code", "S30-403");
        record.put("full_name", "Forbidden Field");
        record.put("archived_at", "2026-12-12T00:00:00Z");
        context.use(TENANT_A, serviceToken(TENANT_A, "employee", "plugin-data"));
        ApiException error = assertThrows(ApiException.class, () -> service.applyLegacyProxy(
                new LegacyProxyRequest("Employee", record, "form:" + UUID.randomUUID(), null)));
        assertEquals(403, error.getStatusCode());
        assertEquals("CROSS_PLUGIN_WRITE_TARGET_FIELD_FORBIDDEN", error.getCode());
        assertEquals(0, count("plg_employee_profiles"));
        assertEquals(0, count("plg_employee_cross_plugin_inbox"));

        Map<String, Object> withTenant = new LinkedHashMap<>();
        withTenant.put("employee_code", "S30-403B");
        withTenant.put("full_name", "Spoof Tenant");
        withTenant.put("tenant_id", TENANT_B.toString());
        ApiException tenantErr = assertThrows(ApiException.class, () -> service.applyLegacyProxy(
                new LegacyProxyRequest("Employee", withTenant, "form:" + UUID.randomUUID(), null)));
        assertEquals(403, tenantErr.getStatusCode());
        assertEquals("CROSS_PLUGIN_WRITE_TARGET_FIELD_FORBIDDEN", tenantErr.getCode());
    }

    @Test
    void legacyProxyRejectsInvalidAudienceWrongSigningKeyAndUnknownProducer() throws Exception {
        Map<String, Object> record = Map.of("employee_code", "S30-AUTH", "full_name", "Auth");
        LegacyProxyRequest req = new LegacyProxyRequest("Employee", record, "form:" + UUID.randomUUID(), null);

        context.use(TENANT_A, serviceToken(TENANT_A, "employee", "unknown-aud"));
        ApiException badAud = assertThrows(ApiException.class, () -> service.applyLegacyProxy(req));
        assertEquals(403, badAud.getStatusCode());
        assertEquals("CROSS_PLUGIN_WRITE_TARGET_DISPATCH_FORBIDDEN", badAud.getCode());

        KeyPair other = KeyPairGenerator.getInstance("RSA").generateKeyPair();
        context.use(TENANT_A, serviceToken(TENANT_A, "employee", "plugin-data", other.getPrivate()));
        ApiException badSig = assertThrows(ApiException.class, () -> service.applyLegacyProxy(req));
        assertEquals(401, badSig.getStatusCode());
        assertEquals("CROSS_PLUGIN_WRITE_TARGET_UNAUTHORIZED", badSig.getCode());

        context.use(TENANT_A, serviceToken(TENANT_A, "employee", "plugin-data"));
        ApiException badProd = assertThrows(ApiException.class, () -> service.applyLegacyProxy(
                new LegacyProxyRequest("Employee", record, "form:" + UUID.randomUUID(), "crm")));
        assertEquals(403, badProd.getStatusCode());
        assertEquals("CROSS_PLUGIN_WRITE_TARGET_PRODUCER_FORBIDDEN", badProd.getCode());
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

    private Request request(UUID eventId, String key, String employeeCode, String fullName) {
        Map<String, Object> record = new LinkedHashMap<>();
        record.put("employee_code", employeeCode);
        record.put("full_name", fullName);
        record.put("work_email", employeeCode.toLowerCase() + "@example.com");
        return new Request("1.0", eventId, TENANT_A, "form", "employee", "Employee",
                record, key, null);
    }

    private CrossPluginEntityWriteService.Outcome apply(Request request) {
        context.use(TENANT_A, token(TENANT_A, "employee", request.eventId(),
                "plugin-dispatch", "CROSS_PLUGIN_WRITE"));
        return service.apply(request);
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
            path = Path.of("plugins", "employee", "migrations", file);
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
    static final class JdbcEmployeeDataClient extends PluginDataClient {

        private final Connection connection;
        private final String schema;
        private final MutableTenantContext context;

        JdbcEmployeeDataClient(Connection connection, String schema, MutableTenantContext context) {
            this.connection = connection;
            this.schema = schema;
            this.context = context;
        }

        @Override
        public PluginQueryResult query(String queryId, PluginSqlQuery sql, Map<String, ?> params) {
            return query(queryId, params);
        }

        @Override
        public PluginQueryResult query(String queryId, PluginSqlQuery sql, Map<String, ?> params,
                                       boolean primary) {
            return query(queryId, params);
        }

        @Override
        public PluginQueryResult query(String queryId, Map<String, ?> params) {
            try {
                return switch (queryId) {
                    case "employee.cross_plugin_inbox.get" -> select("""
                            SELECT * FROM %s.plg_employee_cross_plugin_inbox
                            WHERE tenant_id = ? AND event_id = ?
                            """, context.tenantId(), uuid(params.get("event_id")));
                    case "employee.cross_plugin_inbox.by_key" -> select("""
                            SELECT * FROM %s.plg_employee_cross_plugin_inbox
                            WHERE tenant_id = ? AND idempotency_key = ?
                            """, context.tenantId(), params.get("idempotency_key"));
                    default -> throw new IllegalStateException("Unsupported query " + queryId);
                };
            } catch (SQLException e) {
                throw new IllegalStateException(e);
            }
        }

        @Override
        public PluginQueryResult write(String queryId, PluginSqlQuery sql, Map<String, ?> params) {
            return write(queryId, params);
        }

        @Override
        public PluginQueryResult write(String queryId, Map<String, ?> params) {
            try {
                return switch (queryId) {
                    case "employee.cross_plugin_inbox.insert" -> insertInbox(params);
                    case "employee.cross_plugin_write.insert" -> insertEmployee(params);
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
                    INSERT INTO %s.plg_employee_cross_plugin_inbox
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

        private PluginQueryResult insertEmployee(Map<String, ?> params) throws SQLException {
            Map<String, Object> values = new LinkedHashMap<>();
            values.put("id", uuid(params.get("aggregate_id")));
            values.put("tenant_id", context.tenantId());
            for (String field : List.of("employee_code", "full_name", "work_email", "phone")) {
                if (params.get(field) != null) {
                    values.put(field, params.get(field));
                }
            }
            String columns = String.join(", ", values.keySet());
            String marks = String.join(", ", values.keySet().stream().map(key -> "?").toList());
            try (PreparedStatement statement = connection.prepareStatement("""
                    INSERT INTO %s.plg_employee_profiles (%s)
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
