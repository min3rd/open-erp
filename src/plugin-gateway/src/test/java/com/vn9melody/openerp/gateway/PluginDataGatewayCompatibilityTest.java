package com.vn9melody.openerp.gateway;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.protobuf.CodedOutputStream;
import com.google.protobuf.Value;
import com.google.protobuf.WireFormat;
import com.vn9melody.openerp.plugin.data.v1.ExecuteRequest;
import com.vn9melody.openerp.plugin.data.v1.ExecuteResponse;
import com.vn9melody.openerp.plugin.data.v1.PluginDataServiceGrpc;
import io.grpc.CallOptions;
import io.grpc.Channel;
import io.grpc.ClientInterceptors;
import io.grpc.ManagedChannel;
import io.grpc.ManagedChannelBuilder;
import io.grpc.Metadata;
import io.grpc.MethodDescriptor;
import io.grpc.Server;
import io.grpc.ServerBuilder;
import io.grpc.ServerCall;
import io.grpc.ServerCallHandler;
import io.grpc.ServerInterceptor;
import io.grpc.ServerInterceptors;
import io.grpc.ServerServiceDefinition;
import io.grpc.stub.ClientCalls;
import io.grpc.stub.MetadataUtils;
import io.grpc.stub.ServerCalls;
import io.quarkus.grpc.GrpcClient;
import io.quarkus.test.junit.QuarkusTest;
import io.smallrye.jwt.build.Jwt;
import jakarta.inject.Inject;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.time.Duration;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicReference;
import javax.sql.DataSource;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/**
 * Wire-level backward-compatibility contract for AC-S19-12, exercised against the
 * real Quarkus gateway, PostgreSQL and Redis.
 *
 * <p>Compatibility rule within one major version: the proto package, service name
 * and existing field numbers never change; evolution is additive only. A legacy
 * client omits newer fields (proto3 defaults apply) and may send fields the peer
 * does not know; parsers on both sides ignore unknown fields. Renumbering or
 * removing a field requires a new major package (for example {@code
 * openerp.plugin.data.v2}) plus its own migration guide.</p>
 *
 * <p>Limitation: the "legacy gateway" is simulated in-process by a gRPC server that
 * speaks the v1 wire shape. It is not a released historical container binary, so
 * old transport/TLS packaging differences are out of scope for this test.</p>
 */
@QuarkusTest
class PluginDataGatewayCompatibilityTest {

    private static final UUID TENANT = UUID.fromString("5b111111-1111-4111-8111-111111111111");
    private static final String PLUGIN = "gateway-demo";
    private static final String SCHEMA = "tenant_gatewaydemo_test";
    private static final String SERVICE_NAME = "openerp.plugin.data.v1.PluginDataService";
    private static final String EXECUTE_METHOD_NAME = SERVICE_NAME + "/Execute";

    private static final Metadata.Key<String> SERVICE_TOKEN =
            Metadata.Key.of("x-service-token", Metadata.ASCII_STRING_MARSHALLER);

    private static final MethodDescriptor.Marshaller<byte[]> BYTE_MARSHALLER =
            new MethodDescriptor.Marshaller<>() {
                @Override
                public InputStream stream(byte[] value) {
                    return new ByteArrayInputStream(value);
                }

                @Override
                public byte[] parse(InputStream stream) {
                    try {
                        return stream.readAllBytes();
                    } catch (IOException e) {
                        throw new UncheckedIOException(e);
                    }
                }
            };

    /** Wire descriptor matching the generated method exactly; used by the legacy peers. */
    private static final MethodDescriptor<byte[], byte[]> EXECUTE_METHOD =
            MethodDescriptor.<byte[], byte[]>newBuilder()
                    .setType(MethodDescriptor.MethodType.UNARY)
                    .setFullMethodName(EXECUTE_METHOD_NAME)
                    .setRequestMarshaller(BYTE_MARSHALLER)
                    .setResponseMarshaller(BYTE_MARSHALLER)
                    .build();

    @Inject
    DataSource dataSource;

    @GrpcClient("gateway")
    PluginDataServiceGrpc.PluginDataServiceBlockingStub stub;

    private final AtomicReference<Metadata> receivedMetadata = new AtomicReference<>();
    private Server legacyServer;
    private ManagedChannel legacyChannel;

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

    @AfterEach
    void stopLegacyGateway() throws InterruptedException {
        if (legacyChannel != null) {
            legacyChannel.shutdownNow();
            legacyChannel.awaitTermination(5, TimeUnit.SECONDS);
            legacyChannel = null;
        }
        if (legacyServer != null) {
            legacyServer.shutdownNow();
            legacyServer.awaitTermination(5, TimeUnit.SECONDS);
            legacyServer = null;
        }
    }

    /**
     * Direction 1: a v1 plugin payload (only query_id, request_id and the v1 params
     * map) plus additive unknown fields is accepted by the current gateway.
     */
    @Test
    void legacyV1ClientPayloadIsAcceptedByCurrentGateway() throws IOException {
        byte[] legacyPayload = legacyV1ExecuteRequest("widgets.list", "legacy-v1-request",
                Map.of("page", "0", "size", "1"));

        Metadata metadata = new Metadata();
        metadata.put(SERVICE_TOKEN, token(TENANT));
        Channel channel = ClientInterceptors.intercept(stub.getChannel(),
                MetadataUtils.newAttachHeadersInterceptor(metadata));

        // Fails with INVALID_ARGUMENT/UNKNOWN if the current gateway rejects either the
        // legacy shape or the unknown additive fields instead of ignoring them.
        byte[] responseBytes = ClientCalls.blockingUnaryCall(
                channel, EXECUTE_METHOD, CallOptions.DEFAULT, legacyPayload);
        ExecuteResponse response = ExecuteResponse.parseFrom(responseBytes);

        assertTrue(response.getSuccess(), "legacy v1 payload must execute on the current gateway");
        assertEquals("PLUGIN_DATA_SUCCESS", response.getCode());
        assertEquals("legacy-v1-request", response.getRequestId());
        // size=1 proves the v1 params map decoded: the default page size would return both rows.
        assertEquals(1, response.getRowsCount());
        assertEquals("alpha", response.getRows(0).getValuesMap().get("name").getStringValue());
        assertEquals(0, response.getAffectedRows(), "READ must report no affected rows");
        assertEquals(2, response.getTotalRows(), "current gateway still reports total_rows");
        assertEquals(0, response.getSchemaVersion(), "newer response field keeps its proto3 default");
    }

    /**
     * Direction 2: the current generated v2 client (including idempotency_key and
     * primary, which a v1 gateway does not know) works against a v1-shaped gateway
     * that answers with only the original response fields plus an unknown field.
     */
    @Test
    void currentV2ClientAcceptsLegacyV1GatewayResponse() throws Exception {
        byte[] legacyResponse = legacyV1ExecuteResponse();
        AtomicReference<byte[]> receivedPayload = new AtomicReference<>();
        receivedMetadata.set(null);

        ServerInterceptor capture = this::captureMetadata;

        ServerServiceDefinition service = ServerServiceDefinition.builder(SERVICE_NAME)
                .addMethod(EXECUTE_METHOD, ServerCalls.<byte[], byte[]>asyncUnaryCall(
                        (request, observer) -> {
                            receivedPayload.set(request);
                            observer.onNext(legacyResponse);
                            observer.onCompleted();
                        }))
                .build();

        legacyServer = ServerBuilder.forPort(0)
                .addService(ServerInterceptors.intercept(service, capture))
                .build()
                .start();
        legacyChannel = ManagedChannelBuilder.forAddress("localhost", legacyServer.getPort())
                .usePlaintext()
                .build();

        String serviceToken = token(TENANT);
        Metadata metadata = new Metadata();
        metadata.put(SERVICE_TOKEN, serviceToken);
        ExecuteRequest request = ExecuteRequest.newBuilder()
                .setQueryId("widgets.list")
                .setRequestId("current-v2-request")
                .setIdempotencyKey("idempotency-v2")
                .setPrimary(true)
                .build();

        ExecuteResponse response = PluginDataServiceGrpc.newBlockingStub(legacyChannel)
                .withInterceptors(MetadataUtils.newAttachHeadersInterceptor(metadata))
                .execute(request);

        ExecuteRequest received = ExecuteRequest.parseFrom(receivedPayload.get());
        assertEquals("widgets.list", received.getQueryId());
        assertEquals("current-v2-request", received.getRequestId());
        assertEquals("idempotency-v2", received.getIdempotencyKey());
        assertTrue(received.getPrimary());
        assertEquals(serviceToken, receivedMetadata.get().get(SERVICE_TOKEN),
                "current client still sends the x-service-token metadata expected by v1");

        assertTrue(response.getSuccess());
        assertEquals("PLUGIN_DATA_SUCCESS", response.getCode());
        assertEquals("legacy-v1-response", response.getRequestId());
        assertEquals(1, response.getRowsCount());
        assertEquals("alpha", response.getRows(0).getValuesMap().get("name").getStringValue());
        assertEquals(0, response.getAffectedRows());
        assertEquals(0, response.getSchemaVersion(),
                "field 6 absent from the v1 gateway must default to 0, not fail deserialization");
        assertEquals(0, response.getTotalRows(),
                "field 7 absent from the v1 gateway must default to 0, not fail deserialization");
    }

    /**
     * Encodes the request exactly as a v1 SDK would: field 1 query_id, field 2
     * request_id and field 5 params. Fields 3 (idempotency_key) and 4 (primary) did
     * not exist in v1 and are omitted. Two unknown additive fields (varint 999 and
     * length-delimited 1000) model a newer minor client talking to this schema.
     */
    private static byte[] legacyV1ExecuteRequest(String queryId, String requestId,
                                                 Map<String, String> params) throws IOException {
        ByteArrayOutputStream buffer = new ByteArrayOutputStream();
        CodedOutputStream out = CodedOutputStream.newInstance(buffer);
        out.writeString(1, queryId);
        out.writeString(2, requestId);
        for (Map.Entry<String, String> entry : params.entrySet()) {
            Value value = Value.newBuilder().setStringValue(entry.getValue()).build();
            int entrySize = CodedOutputStream.computeStringSize(1, entry.getKey())
                    + CodedOutputStream.computeMessageSize(2, value);
            out.writeTag(5, WireFormat.WIRETYPE_LENGTH_DELIMITED);
            out.writeUInt32NoTag(entrySize);
            out.writeString(1, entry.getKey());
            out.writeMessage(2, value);
        }
        out.writeUInt64(999, 42L);
        out.writeByteArray(1000, new byte[] {1, 2, 3});
        out.flush();
        return buffer.toByteArray();
    }

    /**
     * Encodes the response exactly as a v1 gateway would: success, code, rows,
     * affected_rows and request_id only. Fields 6 (schema_version) and 7
     * (total_rows) did not exist in v1, and an unknown field 999 is appended.
     */
    private static byte[] legacyV1ExecuteResponse() throws IOException {
        ByteArrayOutputStream buffer = new ByteArrayOutputStream();
        CodedOutputStream out = CodedOutputStream.newInstance(buffer);
        out.writeBool(1, true);
        out.writeString(2, "PLUGIN_DATA_SUCCESS");
        out.writeByteArray(3, legacyV1Row("name", "alpha"));
        out.writeInt64(4, 0L);
        out.writeString(5, "legacy-v1-response");
        out.writeUInt64(999, 7L);
        out.flush();
        return buffer.toByteArray();
    }

    /** A single Row message: repeated field 3, containing one map entry in field 1. */
    private static byte[] legacyV1Row(String key, String value) throws IOException {
        ByteArrayOutputStream buffer = new ByteArrayOutputStream();
        CodedOutputStream out = CodedOutputStream.newInstance(buffer);
        Value protoValue = Value.newBuilder().setStringValue(value).build();
        int entrySize = CodedOutputStream.computeStringSize(1, key)
                + CodedOutputStream.computeMessageSize(2, protoValue);
        out.writeTag(1, WireFormat.WIRETYPE_LENGTH_DELIMITED);
        out.writeUInt32NoTag(entrySize);
        out.writeString(1, key);
        out.writeMessage(2, protoValue);
        out.flush();
        return buffer.toByteArray();
    }

    /** Method reference target for the in-process legacy server's metadata capture. */
    private <ReqT, RespT> ServerCall.Listener<ReqT> captureMetadata(
            ServerCall<ReqT, RespT> call, Metadata headers, ServerCallHandler<ReqT, RespT> next) {
        receivedMetadata.set(headers);
        return next.startCall(call, headers);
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
