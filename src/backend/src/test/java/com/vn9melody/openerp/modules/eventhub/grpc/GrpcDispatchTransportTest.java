package com.vn9melody.openerp.modules.eventhub.grpc;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.vn9melody.openerp.modules.eventhub.crossplugin.CrossPluginWriteCode;
import com.vn9melody.openerp.modules.eventhub.crossplugin.CrossPluginWriteTargetDispatcher.DispatchAck;
import com.vn9melody.openerp.modules.eventhub.crossplugin.CrossPluginWriteTargetDispatcher.DispatchCommand;
import com.vn9melody.openerp.modules.plugin.data.PluginServiceIdentityResolver;
import com.vn9melody.openerp.plugin.sdk.crossplugin.v1.CrossPluginCommandServiceGrpc;
import com.vn9melody.openerp.plugin.sdk.crossplugin.v1.DispatchAckStatus;
import com.vn9melody.openerp.plugin.sdk.crossplugin.v1.DispatchRequest;
import io.grpc.ManagedChannel;
import io.grpc.ManagedChannelBuilder;
import io.grpc.Server;
import io.grpc.ServerBuilder;
import io.grpc.Status;
import io.grpc.stub.StreamObserver;
import io.quarkus.test.junit.QuarkusTest;
import io.quarkus.test.junit.QuarkusTestProfile;
import io.quarkus.test.junit.TestProfile;
import jakarta.inject.Inject;
import java.io.IOException;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.TimeUnit;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * TASK-644: verifies the real generated gRPC blocking stub round trip of the
 * production transport bean. The test server listens on an ephemeral port
 * ({@code 0}), so no 9001/8081 contention. No REST call-site and no H2.
 */
@QuarkusTest
@TestProfile(GrpcDispatchTransportTest.Profile.class)
class GrpcDispatchTransportTest {

    public static class Profile implements QuarkusTestProfile {
        @Override
        public Map<String, String> getConfigOverrides() {
            return Map.of(CrossPluginGrpcCredentials.CONFIG_KEY, TEST_TOKEN);
        }
    }

    private static final UUID TENANT = UUID.fromString("aaaaaaaa-1111-4111-8111-111111111111");
    private static final UUID EVENT = UUID.fromString("cccccccc-3333-4333-8333-333333333333");
    private static final String APPLY_FAILED = "CROSS_PLUGIN_WRITE_TARGET_APPLY_FAILED";
    /** Fixed test-only credential; never printed or stored in evidence. */
    private static final String TEST_TOKEN = "S21-076-core-dispatch-token-test-only";

    @Inject
    GrpcDispatchTransport transport;

    @Inject
    ObjectMapper objectMapper;

    private Server server;
    private ManagedChannel channel;
    private FakeDispatchService fake;

    @BeforeEach
    void setUp() throws IOException {
        fake = new FakeDispatchService();
        io.grpc.ServerInterceptor capture = new io.grpc.ServerInterceptor() {
            @Override
            public <ReqT, RespT> io.grpc.ServerCall.Listener<ReqT> interceptCall(
                    io.grpc.ServerCall<ReqT, RespT> call, io.grpc.Metadata headers,
                    io.grpc.ServerCallHandler<ReqT, RespT> next) {
                fake.serviceToken = headers.get(PluginServiceIdentityResolver.SERVICE_TOKEN);
                return next.startCall(call, headers);
            }
        };
        server = ServerBuilder.forPort(0)
                .addService(io.grpc.ServerInterceptors.intercept(
                        new CrossPluginCommandServiceGrpc.CrossPluginCommandServiceImplBase() {
                            @Override
                            public void dispatch(DispatchRequest request,
                                                 StreamObserver<com.vn9melody.openerp.plugin.sdk.crossplugin.v1.DispatchAck> observer) {
                                fake.handle(request, observer);
                            }
                        }, capture))
                .build()
                .start();
        channel = ManagedChannelBuilder.forAddress("localhost", server.getPort())
                .usePlaintext()
                .build();
        transport.setStubOverride(CrossPluginCommandServiceGrpc.newBlockingStub(channel)
                .withDeadlineAfter(5, TimeUnit.SECONDS));
    }

    @AfterEach
    void tearDown() {
        transport.setStubOverride(null);
        if (channel != null) {
            channel.shutdownNow();
        }
        if (server != null) {
            server.shutdownNow();
        }
    }

    @Test
    @DisplayName("typed command reaches the stub as a typed request and an applied ack is mapped back")
    void typedCommandIsCarriedOverGrpc() {
        fake.nextAck = com.vn9melody.openerp.plugin.sdk.crossplugin.v1.DispatchAck.newBuilder()
                .setStatus(DispatchAckStatus.DISPATCH_ACK_APPLIED)
                .setCode(CrossPluginWriteCode.CROSS_PLUGIN_WRITE_TARGET_APPLIED)
                .setAggregateId("employee-1001")
                .build();

        DispatchAck ack = transport.dispatch(command());

        assertEquals(CrossPluginWriteCode.CROSS_PLUGIN_WRITE_TARGET_APPLIED, ack.code());
        assertEquals("employee-1001", ack.aggregateId());
        assertFalse(ack.failed());
        assertFalse(ack.unavailable());
        DispatchRequest request = fake.lastRequest;
        assertNotNull(request);
        assertEquals(TENANT.toString(), request.getTenantId());
        assertEquals("form", request.getProducerPlugin());
        assertEquals("s21write", request.getTargetPlugin());
        assertEquals("S21WriteTarget", request.getTargetEntity());
        assertEquals(EVENT.toString(), request.getEventId());
        assertEquals("idem-644", request.getIdempotencyKey());
        assertEquals("trace-644", request.getTraceId());
        assertEquals("S21WriteTarget", request.getCommand().getRecordType());
        assertTrue(request.getCommand().getTypedDto().toStringUtf8().contains("S21-001"));
        assertEquals(TEST_TOKEN, fake.serviceToken, "service token must be attached to every dispatch call");
    }

    @Test
    @DisplayName("blank service token fails closed at Core before any dispatch leaves")
    void blankServiceTokenFailsClosed() {
        transport.setServiceTokenForTest(java.util.Optional.empty());
        try {
            DispatchAck ack = transport.dispatch(command());
            assertTrue(ack.unavailable());
            assertNull(fake.lastRequest);
        } finally {
            transport.setServiceTokenForTest(java.util.Optional.of(TEST_TOKEN));
        }
    }

    @Test
    @DisplayName("a structured DISPATCH_ACK_FAILED is mapped to a terminal failed ack")
    void businessRejectionAckIsMapped() {
        fake.nextAck = com.vn9melody.openerp.plugin.sdk.crossplugin.v1.DispatchAck.newBuilder()
                .setStatus(DispatchAckStatus.DISPATCH_ACK_FAILED)
                .setCode(APPLY_FAILED)
                .build();

        DispatchAck ack = transport.dispatch(command());

        assertTrue(ack.failed());
        assertFalse(ack.unavailable());
        assertEquals(APPLY_FAILED, ack.code());
    }

    @Test
    @DisplayName("duplicate and retryable statuses keep their typed classification")
    void duplicateAndRetryableAcksAreMapped() {
        fake.nextAck = com.vn9melody.openerp.plugin.sdk.crossplugin.v1.DispatchAck.newBuilder()
                .setStatus(DispatchAckStatus.DISPATCH_ACK_DUPLICATE)
                .setAggregateId("employee-1001")
                .build();
        assertTrue(transport.dispatch(command()).duplicate());

        fake.nextAck = com.vn9melody.openerp.plugin.sdk.crossplugin.v1.DispatchAck.newBuilder()
                .setStatus(DispatchAckStatus.DISPATCH_ACK_RETRYABLE)
                .setCode(CrossPluginWriteCode.CROSS_PLUGIN_WRITE_TARGET_UNAVAILABLE)
                .build();
        assertTrue(transport.dispatch(command()).retryable());
    }

    @Test
    @DisplayName("a gRPC transport error fails closed to unavailable, never to applied")
    void grpcUnavailableFailsClosed() {
        fake.unavailable = true;

        DispatchAck ack = transport.dispatch(command());

        assertTrue(ack.unavailable());
        assertFalse(ack.failed());
        assertEquals(CrossPluginWriteCode.CROSS_PLUGIN_WRITE_TARGET_UNAVAILABLE, ack.code());
    }

    private DispatchCommand command() {
        return new DispatchCommand(TENANT, "form", "s21write", "S21WriteTarget", EVENT,
                objectMapper.createObjectNode().put("code", "S21-001"), "idem-644", "trace-644");
    }

    /** Minimal typed server side; only the mapping is under test here. */
    private static final class FakeDispatchService {
        volatile com.vn9melody.openerp.plugin.sdk.crossplugin.v1.DispatchAck nextAck;
        volatile DispatchRequest lastRequest;
        volatile boolean unavailable;
        volatile String serviceToken;

        void handle(DispatchRequest request,
                    StreamObserver<com.vn9melody.openerp.plugin.sdk.crossplugin.v1.DispatchAck> observer) {
            lastRequest = request;
            if (unavailable) {
                observer.onError(Status.UNAVAILABLE.withDescription("test target down")
                        .asRuntimeException());
                return;
            }
            observer.onNext(nextAck);
            observer.onCompleted();
        }
    }
}
