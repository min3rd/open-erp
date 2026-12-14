package com.vn9melody.openerp.plugin.sdk.data;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;
import com.vn9melody.openerp.plugin.sdk.api.ApiException;
import java.io.IOException;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicReference;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

/** HTTP control-plane adapter contract (DES-API-S21-001 section 4). */
class HttpPluginDbCredentialProviderTest {

    private final ObjectMapper mapper = new ObjectMapper().findAndRegisterModules();
    private HttpServer server;
    private final AtomicReference<String> authorization = new AtomicReference<>();

    @AfterEach
    void stopServer() {
        if (server != null) {
            server.stop(0);
            server = null;
        }
    }

    @Test
    void issuesDescriptorFromCoreEnvelope() throws Exception {
        PluginDbConnectionDescriptor expected = descriptor();
        server = server(exchange -> {
            authorization.set(exchange.getRequestHeaders().getFirst("Authorization"));
            assertEquals("1.0", exchange.getRequestHeaders().getFirst("X-Plugin-DB-Contract"));
            respond(exchange, 200, mapper.writeValueAsString(java.util.Map.of(
                    "success", true,
                    "code", "PLUGIN_DB_CONNECTION_ISSUED",
                    "message", "Database connection issued.",
                    "params", java.util.Map.of(),
                    "data", expected)));
        });
        PluginDataSettings settings = settings();
        HttpPluginDbCredentialProvider provider = new HttpPluginDbCredentialProvider(settings);

        PluginDbConnectionDescriptor actual = provider.issue(expected.tenantId(), expected.pluginKey(),
                PluginDbCredentialPurpose.READ_WRITE);

        assertEquals(expected.credentialId(), actual.credentialId());
        assertEquals(expected.primary().host(), actual.primary().host());
        assertEquals("tenant:secret", actual.primary().password().value());
        assertEquals("Bearer service-token", authorization.get());
    }

    @Test
    void propagatesCoreErrorEnvelope() throws Exception {
        server = server(exchange -> respond(exchange, 403, """
                {
                  "success": false,
                  "code": "PLUGIN_DB_PLUGIN_NOT_ACTIVE",
                  "message": "Plugin is not active for this tenant.",
                  "params": {"plugin_key": "sdk_test", "status": "DISABLED"},
                  "errors": [],
                  "timestamp": "2026-12-08T09:45:00Z"
                }
                """));
        PluginDataSettings settings = settings();
        HttpPluginDbCredentialProvider provider = new HttpPluginDbCredentialProvider(settings);

        ApiException error = assertThrows(ApiException.class,
                () -> provider.issue(UUID.randomUUID(), "sdk_test", PluginDbCredentialPurpose.READ_WRITE));
        assertEquals(403, error.getStatusCode());
        assertEquals("PLUGIN_DB_PLUGIN_NOT_ACTIVE", error.getCode());
        assertEquals("DISABLED", error.getParams().get("status"));
    }

    @Test
    void requiresServiceTokenWithoutCallingTheNetwork() {
        PluginDataSettings settings = PluginDataSettings.defaults()
                .pluginKey("sdk_test")
                .controlUrl("http://127.0.0.1:1")
                .contractVersion("1.0")
                .requestTimeoutMs(200);
        HttpPluginDbCredentialProvider provider = new HttpPluginDbCredentialProvider(settings);

        ApiException error = assertThrows(ApiException.class,
                () -> provider.issue(UUID.randomUUID(), "sdk_test", PluginDbCredentialPurpose.READ_WRITE));
        assertEquals(PluginDbErrorCode.PLUGIN_DB_SERVICE_TOKEN_REQUIRED, error.getCode());
    }

    private PluginDataSettings settings() {
        return PluginDataSettings.defaults()
                .pluginKey("sdk_test")
                .controlUrl("http://localhost:" + server.getAddress().getPort())
                .serviceToken("service-token")
                .contractVersion("1.0")
                .requestTimeoutMs(2000);
    }

    private HttpServer server(ExchangeHandler handler) throws IOException {
        HttpServer created = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        created.createContext("/api/v1/internal/plugin-db/sdk_test/connections", exchange -> {
            exchange.getRequestBody().readAllBytes();
            try {
                handler.handle(exchange);
            } finally {
                exchange.close();
            }
        });
        created.start();
        return created;
    }

    private static void respond(HttpExchange exchange, int status, String body) throws IOException {
        byte[] bytes = body.getBytes(StandardCharsets.UTF_8);
        exchange.getResponseHeaders().set("Content-Type", "application/json");
        exchange.sendResponseHeaders(status, bytes.length);
        exchange.getResponseBody().write(bytes);
    }

    private static PluginDbConnectionDescriptor descriptor() {
        return new PluginDbConnectionDescriptor(
                "1.0",
                UUID.fromString("3f6b0d1e-8a2c-4f7b-9d10-5e6f7a8b9c0d"),
                UUID.fromString("11111111-1111-4111-8111-111111111111"),
                "sdk_test",
                "tenant_11111111_sdk_test",
                "pdb_11111111_1a2b3c4d_g0000001",
                1,
                PluginDbSettingsStatus.APPLIED,
                Instant.now().plusSeconds(900),
                new PluginDbEndpoint("postgres.internal", 5432, "openerp", "verify-full",
                        "pdb_11111111_1a2b3c4d_g0000001", SecretString.of("tenant:secret"), null),
                null,
                new PluginDbSessionSettings("tenant_11111111_sdk_test, pg_catalog",
                        3000, 10000, 2000, "openerp:11111111:sdk_test"),
                new PluginDbLimits(5, 1000, 2000));
    }

    @FunctionalInterface
    private interface ExchangeHandler {
        void handle(HttpExchange exchange) throws IOException;
    }
}
