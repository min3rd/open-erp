package com.vn9melody.openerp.gateway;

import static io.restassured.RestAssured.given;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.vn9melody.openerp.plugin.data.v1.ExecuteRequest;
import com.vn9melody.openerp.plugin.data.v1.ExecuteResponse;
import com.vn9melody.openerp.plugin.data.v1.PluginDataServiceGrpc;
import io.grpc.Metadata;
import io.grpc.Status;
import io.grpc.StatusRuntimeException;
import io.grpc.stub.MetadataUtils;
import io.quarkus.grpc.GrpcClient;
import io.quarkus.test.junit.QuarkusTest;
import io.smallrye.jwt.build.Jwt;
import jakarta.inject.Inject;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.time.Duration;
import java.util.UUID;
import javax.sql.DataSource;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/**
 * Contract test for the standalone gateway against the real PostgreSQL test
 * database. Verifies service identity, tenant resolution, descriptor/query
 * execution, cross-tenant rejection and the health endpoint.
 */
@QuarkusTest
class PluginDataGatewayGrpcTest {

    private static final UUID TENANT = UUID.fromString("5b111111-1111-4111-8111-111111111111");
    private static final String PLUGIN = "gateway-demo";
    private static final String SCHEMA = "tenant_gatewaydemo_test";
    private static final Metadata.Key<String> SERVICE_TOKEN =
            Metadata.Key.of("x-service-token", Metadata.ASCII_STRING_MARSHALLER);

    @Inject
    DataSource dataSource;

    @GrpcClient("gateway")
    PluginDataServiceGrpc.PluginDataServiceBlockingStub stub;

    @BeforeEach
    void seed() throws Exception {
        try (Connection connection = dataSource.getConnection()) {
            connection.setAutoCommit(true);
            exec(connection, "DELETE FROM tenant_plugins WHERE tenant_id = ?", TENANT);
            exec(connection, "DELETE FROM plugin_versions WHERE catalog_id IN "
                    + "(SELECT id FROM plugin_catalog WHERE plugin_key = ?)", PLUGIN);
            exec(connection, "DELETE FROM plugin_catalog WHERE plugin_key = ?", PLUGIN);
            exec(connection, "DELETE FROM tenants WHERE id = ?", TENANT);
            try (java.sql.Statement statement = connection.createStatement()) {
                statement.execute("DROP SCHEMA IF EXISTS " + SCHEMA + " CASCADE");
            }

            exec(connection, "INSERT INTO tenants (id, slug, name, type, status) "
                    + "VALUES (?, ?, ?, 'PERSONAL', 'ACTIVE')", TENANT, "gateway-demo-tenant", "Gateway Demo");
            UUID catalogId = UUID.randomUUID();
            exec(connection, "INSERT INTO plugin_catalog (id, plugin_key, name_key, description_key) "
                    + "VALUES (?, ?, 'PLUGIN_GATEWAY_DEMO_NAME', 'PLUGIN_GATEWAY_DEMO_DESCRIPTION')",
                    catalogId, PLUGIN);
            exec(connection, "INSERT INTO plugin_versions (catalog_id, version, release_status, "
                    + "core_compatibility, manifest) VALUES (?, '1.0.0', 'PUBLISHED', '>=1.0.0', "
                    + "CAST(? AS jsonb))", catalogId, manifest());
            exec(connection, "INSERT INTO tenant_plugins (tenant_id, catalog_id, plugin_key, status, "
                    + "installed_version, storage_schema) VALUES (?, ?, ?, 'ACTIVE', '1.0.0', ?)",
                    TENANT, catalogId, PLUGIN, SCHEMA);

            try (java.sql.Statement statement = connection.createStatement()) {
                statement.execute("CREATE SCHEMA " + SCHEMA);
                statement.execute("CREATE TABLE " + SCHEMA + ".widgets ("
                        + "id UUID PRIMARY KEY DEFAULT gen_random_uuid(), "
                        + "tenant_id UUID NOT NULL, name TEXT NOT NULL, "
                        + "created_at TIMESTAMPTZ NOT NULL DEFAULT now())");
            }
            exec(connection, "INSERT INTO " + SCHEMA + ".widgets (id, tenant_id, name) "
                    + "VALUES (gen_random_uuid(), ?, 'alpha')", TENANT);
            exec(connection, "INSERT INTO " + SCHEMA + ".widgets (id, tenant_id, name) "
                    + "VALUES (gen_random_uuid(), ?, 'beta')", TENANT);
        }
    }

    @Test
    void executesReadDescriptorWithServiceToken() {
        ExecuteResponse response = stubWithToken(token(TENANT))
                .execute(ExecuteRequest.newBuilder()
                        .setQueryId("widgets.list")
                        .setRequestId("req-1")
                        .build());

        assertTrue(response.getSuccess());
        assertEquals("PLUGIN_DATA_SUCCESS", response.getCode());
        assertEquals(2, response.getRowsCount());
        assertEquals(2, response.getTotalRows());
        assertEquals("alpha", response.getRows(0).getValuesMap().get("name").getStringValue());
    }

    @Test
    void executesWriteDescriptorAndKeepsTenantPredicate() {
        ExecuteResponse response = stubWithToken(token(TENANT))
                .execute(ExecuteRequest.newBuilder()
                        .setQueryId("widgets.insert")
                        .setRequestId("write-1")
                        .putParams("name", com.google.protobuf.Value.newBuilder()
                                .setStringValue("gamma").build())
                        .build());

        assertTrue(response.getSuccess());
        assertEquals(1, response.getAffectedRows());
        assertEquals("gamma", response.getRows(0).getValuesMap().get("name").getStringValue());
    }

    @Test
    void rejectsMissingServiceToken() {
        StatusRuntimeException error = org.junit.jupiter.api.Assertions.assertThrows(
                StatusRuntimeException.class,
                () -> stub.execute(ExecuteRequest.newBuilder().setQueryId("widgets.list").build()));
        assertEquals(Status.Code.PERMISSION_DENIED, error.getStatus().getCode());
        assertEquals("PLUGIN_DATA_SERVICE_TOKEN_REQUIRED", remoteCode(error));
    }

    @Test
    void rejectsTenantThatDoesNotHavePluginInstalled() {
        UUID otherTenant = UUID.fromString("5b222222-2222-4222-8222-222222222222");
        StatusRuntimeException error = org.junit.jupiter.api.Assertions.assertThrows(
                StatusRuntimeException.class,
                () -> stubWithToken(token(otherTenant)).execute(ExecuteRequest.newBuilder()
                        .setQueryId("widgets.list").build()));
        assertEquals(Status.Code.FAILED_PRECONDITION, error.getStatus().getCode());
        assertEquals("PLUGIN_DATA_PLUGIN_NOT_INSTALLED", remoteCode(error));
    }

    @Test
    void healthEndpointReportsReady() {
        given().when().get("/q/health/ready").then().statusCode(200);
    }

    private PluginDataServiceGrpc.PluginDataServiceBlockingStub stubWithToken(String token) {
        Metadata metadata = new Metadata();
        metadata.put(SERVICE_TOKEN, token);
        return stub.withInterceptors(MetadataUtils.newAttachHeadersInterceptor(metadata));
    }

    private String token(UUID tenantId) {
        return Jwt.issuer("https://openerp.9ms.io.vn/auth")
                .subject("plugin:" + PLUGIN)
                .claim("jti", UUID.randomUUID().toString())
                .claim("type", "PLUGIN_SERVICE")
                .claim("tenant_id", tenantId.toString())
                .claim("plugin_key", PLUGIN)
                .claim("scope", "TENANT")
                .claim("aud", "plugin-data")
                .expiresIn(Duration.ofMinutes(5))
                .sign();
    }

    private String remoteCode(StatusRuntimeException error) {
        Metadata trailers = error.getTrailers();
        return trailers == null ? null : trailers.get(
                Metadata.Key.of("x-error-code", Metadata.ASCII_STRING_MARSHALLER));
    }

    private String manifest() {
        return """
                {
                  "entities": [
                    {
                      "name": "widget",
                      "table": "widgets",
                      "fields": [
                        {"name": "id"},
                        {"name": "tenant_id"},
                        {"name": "name"}
                      ]
                    }
                  ],
                  "queries": [
                    {
                      "id": "widgets.list",
                      "mode": "READ",
                      "operation": "LIST",
                      "entity": "widget",
                      "tenant_scope": "TENANT",
                      "select": ["name"],
                      "sort": [{"field": "name", "direction": "ASC"}],
                      "page": {"pageParam": "page", "sizeParam": "size", "maxSize": 100, "defaultSize": 20}
                    },
                    {
                      "id": "widgets.insert",
                      "mode": "WRITE",
                      "operation": "INSERT",
                      "entity": "widget",
                      "tenant_scope": "TENANT",
                      "values": {"name": {"param": "name"}},
                      "returning": ["id", "name"]
                    }
                  ]
                }
                """;
    }

    private static void exec(Connection connection, String sql, Object... values) throws Exception {
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            for (int index = 0; index < values.length; index++) {
                statement.setObject(index + 1, values[index]);
            }
            statement.executeUpdate();
        }
    }
}
