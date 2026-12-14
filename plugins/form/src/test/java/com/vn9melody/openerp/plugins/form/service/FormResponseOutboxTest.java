package com.vn9melody.openerp.plugins.form.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.sun.net.httpserver.HttpServer;
import com.vn9melody.openerp.plugin.sdk.api.ApiException;
import com.vn9melody.openerp.plugin.sdk.data.PluginDataClient;
import com.vn9melody.openerp.plugin.sdk.data.PluginQueryResult;
import com.vn9melody.openerp.plugin.sdk.data.PluginSqlQuery;
import com.vn9melody.openerp.plugin.sdk.event.PluginEventPublisher;
import com.vn9melody.openerp.plugin.sdk.runtime.TenantContext;
import com.vn9melody.openerp.plugins.form.dto.FormResponseDto;
import java.io.IOException;
import java.net.InetSocketAddress;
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
import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.Base64;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.Assumptions;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestInstance;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * TASK-621 plugin-scope integration test: real PostgreSQL (form schema with
 * V1.0.0 + V1.1.0 applied) plus a local Core command-plane stub. The Core
 * companion (TASK-622) is tested separately; this test proves the producer
 * contract (commit-first PENDING, idempotency key, status read-repair, PROXY
 * rollback) without H2 or a mocked database.
 */
@TestInstance(TestInstance.Lifecycle.PER_CLASS)
class FormResponseOutboxTest {

    private static final String DB_URL = env("FORM_IT_DB_URL",
            "jdbc:postgresql://localhost:5432/openerp_dev");
    private static final String DB_USER = env("FORM_IT_DB_USER", "openerp");
    private static final String DB_PASSWORD = env("FORM_IT_DB_PASSWORD", "openerp_dev_password");
    private static final UUID TENANT_A = UUID.randomUUID();
    private static final UUID TENANT_B = UUID.randomUUID();

    private Connection connection;
    private String schema;
    private HttpServer core;
    private String coreUrl;
    private MutableTenantContext context;
    private FormResponseService service;
    private JdbcFormDataClient dataClient;
    private FormEntityWriteClient entityWriteClient;

    private final ObjectMapper mapper = new ObjectMapper();
    private final List<String> enqueueBodies = Collections.synchronizedList(new ArrayList<>());
    private final List<String> enqueueTokens = Collections.synchronizedList(new ArrayList<>());
    private final List<String> enqueueFanoutHeaders = Collections.synchronizedList(new ArrayList<>());
    private final AtomicInteger proxyCalls = new AtomicInteger();
    private volatile StubResponse enqueueResponse;
    private volatile StubResponse statusResponse;
    private volatile StubResponse proxyResponse;

    private record StubResponse(int status, String body) {
    }

    @BeforeAll
    void setUp() throws Exception {
        Class.forName("org.postgresql.Driver");
        try {
            connection = DriverManager.getConnection(DB_URL, DB_USER, DB_PASSWORD);
        } catch (SQLException unavailable) {
            Assumptions.abort("PostgreSQL is not available at " + DB_URL
                    + ": " + unavailable.getMessage());
        }
        schema = "form_it_" + UUID.randomUUID().toString().replace("-", "").substring(0, 10);
        try (Statement statement = connection.createStatement()) {
            statement.execute("CREATE SCHEMA " + schema);
            statement.execute("SET search_path TO " + schema);
        }
        applyMigration("V1.0.0__form_schema.sql");
        applyMigration("V1.1.0__form_entity_write_async.sql");

        core = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        core.createContext("/", exchange -> {
            String path = exchange.getRequestURI().getPath();
            byte[] body = exchange.getRequestBody().readAllBytes();
            String text = new String(body, StandardCharsets.UTF_8);
            StubResponse response;
            if (path.endsWith("/internal/entity-write/employee")) {
                proxyCalls.incrementAndGet();
                response = proxyResponse == null
                        ? new StubResponse(200, "{\"success\":true,\"code\":\"ENTITY_WRITE_OK\",\"data\":{}}")
                        : proxyResponse;
            } else if (path.endsWith("/cross-plugin-writes/status")) {
                response = statusResponse == null
                        ? new StubResponse(200,
                                "{\"success\":true,\"code\":\"CROSS_PLUGIN_WRITE_STATUS_SUCCESS\","
                                        + "\"data\":{\"items\":[]}}")
                        : statusResponse;
            } else if (path.endsWith("/cross-plugin-writes")) {
                enqueueBodies.add(text);
                enqueueTokens.add(exchange.getRequestHeaders().getFirst("X-Plugin-Service-Token"));
                enqueueFanoutHeaders.add(exchange.getRequestHeaders().getFirst("X-Plugin-Fanout-Token"));
                response = enqueueResponse == null
                        ? acceptedResponse(UUID.randomUUID().toString())
                        : enqueueResponse;
            } else {
                response = new StubResponse(404, "{\"success\":false,\"code\":\"NOT_FOUND\"}");
            }
            byte[] out = response.body().getBytes(StandardCharsets.UTF_8);
            exchange.getResponseHeaders().add("Content-Type", "application/json");
            exchange.sendResponseHeaders(response.status(), out.length);
            exchange.getResponseBody().write(out);
            exchange.close();
        });
        core.start();
        coreUrl = "http://127.0.0.1:" + core.getAddress().getPort();

        context = new MutableTenantContext(TENANT_A, token(TENANT_A, "form"));
        dataClient = new JdbcFormDataClient(connection, schema, context);
        entityWriteClient = new FormEntityWriteClient();
        entityWriteClient.objectMapper = mapper;
        entityWriteClient.tenantContext = context;
        entityWriteClient.coreInternalUrl = coreUrl;

        EntityWriteProxyClient proxyClient = new EntityWriteProxyClient();
        proxyClient.objectMapper = mapper;
        proxyClient.tenantContext = context;
        proxyClient.coreInternalUrl = coreUrl;

        service = new FormResponseService();
        service.client = dataClient;
        service.context = context;
        service.entityWriteClient = entityWriteClient;
        service.entityWriteProxyClient = proxyClient;
        service.eventPublisher = new NoopEventPublisher();
        service.entityWriteMode = "OUTBOX";
        service.statusRefreshMaxKeys = 100;
        service.enqueueTimeoutSeconds = 300;

        seedForm();
    }

    @AfterAll
    void tearDown() throws Exception {
        if (core != null) {
            core.stop(0);
        }
        if (connection != null) {
            try (Statement statement = connection.createStatement()) {
                statement.execute("DROP SCHEMA IF EXISTS " + schema + " CASCADE");
            }
        }
        if (connection != null) {
            connection.close();
        }
    }

    @BeforeEach
    void resetStubs() throws Exception {
        enqueueBodies.clear();
        enqueueTokens.clear();
        enqueueFanoutHeaders.clear();
        proxyCalls.set(0);
        enqueueResponse = null;
        statusResponse = null;
        proxyResponse = null;
        context.use(TENANT_A, token(TENANT_A, "form"));
        service.entityWriteMode = "OUTBOX";
        try (Statement statement = connection.createStatement()) {
            statement.execute("SET search_path TO " + schema);
            statement.executeUpdate("DELETE FROM plg_form_responses");
        }
    }

    @Test
    void outboxSubmitCommitsPendingThenStatusRefreshApplies() throws Exception {
        String eventId = UUID.randomUUID().toString();
        enqueueResponse = acceptedResponse(eventId);

        FormResponseDto submitted = submit("outbox-1");
        assertEquals("PENDING", submitted.entityWriteStatus());
        assertEquals(UUID.fromString(eventId), submitted.entityWriteEventId());
        assertNotNull(submitted.id());
        assertEquals(1, enqueueBodies.size());
        assertEquals(context.serviceToken(), enqueueTokens.get(0));
        assertNull(enqueueFanoutHeaders.get(0));

        JsonNode request = mapper.readTree(enqueueBodies.get(0));
        assertEquals("employee", request.path("target_plugin").asText());
        assertEquals("Employee", request.path("target_entity").asText());
        assertEquals("E-outbox-1", request.path("record").path("employee_code").asText());
        assertEquals("Nguyen Van A", request.path("record").path("full_name").asText());
        assertEquals("form:" + submitted.id(), request.path("idempotency_key").asText());

        Map<String, Object> row = row(submitted.id());
        assertEquals("PENDING", row.get("entity_write_status"));
        assertEquals(UUID.fromString(eventId), row.get("entity_write_event_id"));

        statusResponse = statusResponse("APPLIED", null, "employee-1001");
        FormResponseDto refreshed = service.get(submitted.id());
        assertEquals("OK", refreshed.entityWriteStatus());
        assertNull(refreshed.entityWriteError());
        assertEquals("OK", row(submitted.id()).get("entity_write_status"));
    }

    @Test
    void listReadPathAlsoRefreshesPendingRows() throws Exception {
        enqueueResponse = acceptedResponse(UUID.randomUUID().toString());
        FormResponseDto submitted = submit("list-1");
        assertEquals("PENDING", submitted.entityWriteStatus());
        statusResponse = statusResponse("APPLIED", null, "employee-1002");

        List<FormResponseDto> rows = service.list(submitted.formId());
        assertEquals(1, rows.size());
        assertEquals("OK", rows.get(0).entityWriteStatus());
    }

    @Test
    void transientEnqueueFailureKeepsPendingAndIsRetriedOnDuplicateSubmit() throws Exception {
        enqueueResponse = new StubResponse(503,
                "{\"success\":false,\"code\":\"CROSS_PLUGIN_WRITE_DISABLED\"}");
        FormResponseDto first = submit("retry-1");
        assertEquals("PENDING", first.entityWriteStatus());
        assertNull(first.entityWriteError());
        assertEquals(1, rowCount());

        enqueueResponse = acceptedResponse(UUID.randomUUID().toString());
        Map<String, Object> answers = answers("retry-1");
        FormResponseDto retried = service.submit("employee-intake", answers, "a@example.com",
                "retry-1", null, null, null);
        assertEquals(first.id(), retried.id());
        assertEquals("PENDING", retried.entityWriteStatus());
        assertEquals(2, enqueueBodies.size());
        assertEquals(1, rowCount());
    }

    @Test
    void terminalEnqueueFailureMarksFailedWithCoreCode() throws Exception {
        enqueueResponse = new StubResponse(422,
                "{\"success\":false,\"code\":\"CROSS_PLUGIN_WRITE_TARGET_APPLY_FAILED\","
                        + "\"message\":\"invalid\"}");
        FormResponseDto submitted = submit("terminal-1");
        assertEquals("FAILED", submitted.entityWriteStatus());
        assertEquals("CROSS_PLUGIN_WRITE_TARGET_APPLY_FAILED", submitted.entityWriteError());
        assertEquals("FAILED", row(submitted.id()).get("entity_write_status"));
    }

    @Test
    void missingServiceTokenFailsClosedWithoutEnqueue() throws Exception {
        context.use(TENANT_A, null);
        FormResponseDto submitted = submit("no-token-1");
        assertEquals("FAILED", submitted.entityWriteStatus());
        assertEquals("UNAUTHORIZED", submitted.entityWriteError());
        assertEquals(0, enqueueBodies.size());
    }

    @Test
    void notFoundAfterEnqueueTimeoutMarksNotEnqueued() throws Exception {
        UUID responseId = UUID.randomUUID();
        insertPendingRow(responseId, "stale-1", OffsetDateTime.now().minusMinutes(10));
        statusResponse = itemsResponse("NOT_FOUND", null, null, "form:" + responseId);

        FormResponseDto refreshed = service.get(responseId);
        assertEquals("FAILED", refreshed.entityWriteStatus());
        assertEquals("CROSS_PLUGIN_WRITE_NOT_ENQUEUED", refreshed.entityWriteError());
    }

    @Test
    void statusApiFailureKeepsPending() throws Exception {
        UUID responseId = UUID.randomUUID();
        insertPendingRow(responseId, "status-fail-1", OffsetDateTime.now());
        statusResponse = new StubResponse(503,
                "{\"success\":false,\"code\":\"CROSS_PLUGIN_WRITE_DISABLED\"}");
        FormResponseDto refreshed = service.get(responseId);
        assertEquals("PENDING", refreshed.entityWriteStatus());
    }

    @Test
    void tenantIsolationHidesAnotherTenantResponse() throws Exception {
        UUID responseId = UUID.randomUUID();
        insertPendingRow(responseId, "tenant-a-1", OffsetDateTime.now());
        context.use(TENANT_B, token(TENANT_B, "form"));
        ApiException error = assertThrows(ApiException.class, () -> service.get(responseId));
        assertEquals(404, error.getStatusCode());
    }

    @Test
    void proxyModeUsesLegacyProxyAndDoesNotEnqueue() throws Exception {
        service.entityWriteMode = "PROXY";
        FormResponseDto submitted = submit("proxy-1");
        assertEquals("OK", submitted.entityWriteStatus());
        assertEquals(0, enqueueBodies.size());
        assertEquals(1, proxyCalls.get());
    }

    private FormResponseDto submit(String key) {
        return service.submit("employee-intake", answers(key), "a@example.com",
                key, null, null, null);
    }

    private Map<String, Object> answers(String key) {
        Map<String, Object> answers = new LinkedHashMap<>();
        answers.put("employee_code", "E-" + key);
        answers.put("full_name", "Nguyen Van A");
        return answers;
    }

    private String token(UUID tenantId, String pluginKey) {
        try {
            String header = base64("{\"alg\":\"none\"}");
            String payload = base64(mapper.writeValueAsString(Map.of(
                    "type", "PLUGIN_SERVICE",
                    "tenant_id", tenantId.toString(),
                    "plugin_key", pluginKey,
                    "exp", System.currentTimeMillis() / 1000 + 3600)));
            return header + "." + payload + ".sig";
        } catch (Exception e) {
            throw new IllegalStateException(e);
        }
    }

    private static String base64(String value) {
        return Base64.getUrlEncoder().withoutPadding()
                .encodeToString(value.getBytes(StandardCharsets.UTF_8));
    }

    private StubResponse acceptedResponse(String eventId) {
        return new StubResponse(200,
                "{\"success\":true,\"code\":\"CROSS_PLUGIN_WRITE_ACCEPTED\","
                        + "\"message\":\"accepted\",\"params\":{},"
                        + "\"data\":{\"event_id\":\"" + eventId + "\",\"created\":true}}");
    }

    private StubResponse statusResponse(String status, String errorCode, String aggregateId) {
        String key = "form:" + lastResponseId();
        return itemsResponse(status, errorCode, aggregateId, key);
    }

    private StubResponse itemsResponse(String status, String errorCode, String aggregateId,
                                       String key) {
        String error = errorCode == null ? "null" : "\"" + errorCode + "\"";
        String aggregate = aggregateId == null ? "null" : "\"" + aggregateId + "\"";
        return new StubResponse(200,
                "{\"success\":true,\"code\":\"CROSS_PLUGIN_WRITE_STATUS_SUCCESS\","
                        + "\"message\":\"status\",\"params\":{},"
                        + "\"data\":{\"items\":[{\"idempotency_key\":\"" + key + "\","
                        + "\"event_id\":null,\"target_plugin\":\"employee\","
                        + "\"target_entity\":\"Employee\",\"status\":\"" + status + "\","
                        + "\"error_code\":" + error + ",\"aggregate_id\":" + aggregate + ","
                        + "\"created_at\":\"2026-12-09T00:00:00Z\",\"settled_at\":null}]}}");
    }

    private String lastResponseId() {
        try (Statement statement = connection.createStatement();
             ResultSet resultSet = statement.executeQuery(
                     "SELECT id FROM " + schema + ".plg_form_responses ORDER BY submitted_at DESC LIMIT 1")) {
            return resultSet.next() ? resultSet.getString(1) : "";
        } catch (SQLException e) {
            throw new IllegalStateException(e);
        }
    }

    private Map<String, Object> row(UUID id) throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement(
                "SELECT * FROM " + schema + ".plg_form_responses WHERE id = ?")) {
            statement.setObject(1, id);
            try (ResultSet resultSet = statement.executeQuery()) {
                return resultSet.next() ? row(resultSet) : Map.of();
            }
        }
    }

    private long rowCount() throws SQLException {
        try (Statement statement = connection.createStatement();
             ResultSet resultSet = statement.executeQuery(
                     "SELECT count(*) FROM " + schema + ".plg_form_responses")) {
            resultSet.next();
            return resultSet.getLong(1);
        }
    }

    private void seedForm() throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement(
                "INSERT INTO " + schema + ".plg_form_definitions "
                        + "(tenant_id, slug, title_text, document, entity_mapping, publish_status, "
                        + "latest_version, accept_responses) VALUES (?,?,?,?::jsonb,?::jsonb,?,?,?)")) {
            statement.setObject(1, TENANT_A);
            statement.setString(2, "employee-intake");
            statement.setString(3, "Employee intake");
            statement.setString(4, """
                    {"items":[{"type":"text","ref":"employee_code","required":true},
                    {"type":"text","ref":"full_name","required":true}]}
                    """);
            statement.setString(5, """
                    {"employee_code":{"target_plugin":"employee","target_entity":"Employee",
                    "target_field":"employee_code"},
                    "full_name":{"target_plugin":"employee","target_entity":"Employee",
                    "target_field":"full_name"}}
                    """);
            statement.setString(6, "PUBLISHED");
            statement.setInt(7, 1);
            statement.setBoolean(8, true);
            statement.executeUpdate();
        }
    }

    private void insertPendingRow(UUID id, String idempotencyKey, OffsetDateTime submittedAt)
            throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement(
                "INSERT INTO " + schema + ".plg_form_responses "
                        + "(id, tenant_id, form_id, form_version, answers, entity_write_status, "
                        + "idempotency_key, submitted_at) "
                        + "VALUES (?, ?, (SELECT id FROM " + schema + ".plg_form_definitions "
                        + "WHERE slug='employee-intake' AND tenant_id=?), 1, '{}'::jsonb, "
                        + "'PENDING', ?, ?)")) {
            statement.setObject(1, id);
            statement.setObject(2, TENANT_A);
            statement.setObject(3, TENANT_A);
            statement.setString(4, idempotencyKey);
            statement.setObject(5, submittedAt);
            statement.executeUpdate();
        }
    }

    private void applyMigration(String file) throws IOException, SQLException {
        Path path = Path.of("migrations", file);
        if (!Files.exists(path)) {
            path = Path.of("plugins", "form", "migrations", file);
        }
        String sql = Files.readString(path, StandardCharsets.UTF_8);
        try (Statement statement = connection.createStatement()) {
            statement.execute("SET search_path TO " + schema);
            statement.execute(sql);
        }
    }

    private static Map<String, Object> row(ResultSet resultSet) throws SQLException {
        Map<String, Object> row = new LinkedHashMap<>();
        ResultSetMetaData meta = resultSet.getMetaData();
        for (int index = 1; index <= meta.getColumnCount(); index++) {
            String label = meta.getColumnLabel(index);
            Object value;
            int type = meta.getColumnType(index);
            if ("answers".equals(label) || "document".equals(label)
                    || "entity_mapping".equals(label)) {
                value = resultSet.getString(index);
            } else if (type == java.sql.Types.TIMESTAMP
                    || type == java.sql.Types.TIMESTAMP_WITH_TIMEZONE) {
                value = resultSet.getObject(index, OffsetDateTime.class);
            } else {
                value = resultSet.getObject(index);
            }
            row.put(label, value);
        }
        return row;
    }

    private static String env(String name, String fallback) {
        String value = System.getenv(name);
        return value == null || value.isBlank() ? fallback : value;
    }

    /** No-op event publisher: this test only asserts the entity-write projection. */
    static final class NoopEventPublisher extends PluginEventPublisher {
        @Override
        public boolean publish(String eventType, String entity, String aggregateId,
                               Object payload, String idempotencyKey) {
            return false;
        }
    }

    /** Mutable request context (the SDK setters are package-private). */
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

    /**
     * JDBC implementation of the named queries used by FormResponseService.
     * It keeps the same tenant filter and JSONB semantics as the Core data
     * gateway, without mocking a database.
     */
    static final class JdbcFormDataClient extends PluginDataClient {

        private final Connection connection;
        private final String schema;
        private final MutableTenantContext context;

        JdbcFormDataClient(Connection connection, String schema, MutableTenantContext context) {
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
                    case "form.get_by_slug" -> list("""
                            SELECT * FROM %s.plg_form_definitions
                            WHERE tenant_id = ? AND slug = ?
                            """, context.tenantId(), params.get("slug"));
                    case "form.response.by_key" -> list("""
                            SELECT * FROM %s.plg_form_responses
                            WHERE tenant_id = ? AND idempotency_key = ?
                            """, context.tenantId(), params.get("idempotency_key"));
                    case "form.response.get" -> list("""
                            SELECT * FROM %s.plg_form_responses
                            WHERE tenant_id = ? AND id = ?
                            """, context.tenantId(), uuid(params.get("id")));
                    case "form.response.list" -> list("""
                            SELECT * FROM %s.plg_form_responses
                            WHERE tenant_id = ? AND form_id = ?
                            ORDER BY submitted_at DESC
                            """, context.tenantId(), uuid(params.get("form_id")));
                    case "form.response.count" -> list("""
                            SELECT id FROM %s.plg_form_responses
                            WHERE tenant_id = ? AND form_id = ?
                            """, context.tenantId(), uuid(params.get("form_id")));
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
                    case "form.response.insert" -> insertResponse(params);
                    case "form.response.entity_write_update" -> updateEntityWrite(params);
                    default -> throw new IllegalStateException("Unsupported write " + queryId);
                };
            } catch (SQLException e) {
                throw new IllegalStateException(e);
            }
        }

        private PluginQueryResult insertResponse(Map<String, ?> params) throws SQLException {
            try (PreparedStatement statement = connection.prepareStatement("""
                    INSERT INTO %s.plg_form_responses
                        (tenant_id, form_id, form_version, answers, responder_email,
                         submitted_by_user_id, entity_write_status, entity_write_error,
                         entity_write_event_id, ip_hash, idempotency_key)
                    VALUES (?, ?, ?, ?::jsonb, ?, ?, ?, ?, ?, ?, ?)
                    RETURNING *
                    """.formatted(schema))) {
                statement.setObject(1, context.tenantId());
                statement.setObject(2, uuid(params.get("form_id")));
                statement.setObject(3, params.get("form_version"));
                statement.setString(4, String.valueOf(params.get("answers")));
                statement.setString(5, (String) params.get("responder_email"));
                statement.setObject(6, uuid(params.get("submitted_by_user_id")));
                statement.setString(7, (String) params.get("entity_write_status"));
                statement.setString(8, (String) params.get("entity_write_error"));
                statement.setObject(9, uuid(params.get("entity_write_event_id")));
                statement.setString(10, (String) params.get("ip_hash"));
                statement.setString(11, (String) params.get("idempotency_key"));
                return rows(statement);
            }
        }

        private PluginQueryResult updateEntityWrite(Map<String, ?> params) throws SQLException {
            try (PreparedStatement statement = connection.prepareStatement("""
                    UPDATE %s.plg_form_responses
                       SET entity_write_status = ?, entity_write_error = ?,
                           entity_write_event_id = ?
                     WHERE id = ? AND tenant_id = ? AND entity_write_status = ?
                    RETURNING *
                    """.formatted(schema))) {
                statement.setString(1, (String) params.get("entity_write_status"));
                statement.setString(2, (String) params.get("entity_write_error"));
                statement.setObject(3, uuid(params.get("entity_write_event_id")));
                statement.setObject(4, uuid(params.get("response_id")));
                statement.setObject(5, context.tenantId());
                statement.setString(6, (String) params.get("expected_status"));
                return rows(statement);
            }
        }

        private PluginQueryResult list(String template, Object... params) throws SQLException {
            try (PreparedStatement statement = connection.prepareStatement(template.formatted(schema))) {
                bind(statement, params);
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

        private static void bind(PreparedStatement statement, Object... params) throws SQLException {
            for (int index = 0; index < params.length; index++) {
                statement.setObject(index + 1, params[index]);
            }
        }

        private static UUID uuid(Object value) {
            return value == null ? null : UUID.fromString(value.toString());
        }
    }
}
