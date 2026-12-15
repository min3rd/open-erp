package com.vn9melody.openerp.modules.eventhub.resource;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.vn9melody.openerp.modules.eventhub.grpc.CrossPluginGrpcCredentials;
import com.vn9melody.openerp.modules.plugin.data.PluginServiceIdentityResolver;
import com.vn9melody.openerp.plugin.sdk.crossplugin.v1.DocumentVerifyRequest;
import com.vn9melody.openerp.plugin.sdk.crossplugin.v1.DocumentVerifyResult;
import com.vn9melody.openerp.plugin.sdk.crossplugin.v1.DocumentVerifyServiceGrpc;
import io.grpc.ManagedChannel;
import io.grpc.ManagedChannelBuilder;
import io.grpc.Metadata;
import io.grpc.Server;
import io.grpc.ServerBuilder;
import io.grpc.ServerCall;
import io.grpc.ServerCallHandler;
import io.grpc.ServerInterceptor;
import io.grpc.ServerInterceptors;
import io.grpc.Status;
import io.grpc.StatusRuntimeException;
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
 * TASK-645 D1/X8: the Core -> document-template verification hop is a typed
 * gRPC call on the canonical contract. The test server uses an ephemeral port
 * (no 9001/8081 contention); there is no REST call-site and no H2.
 */
@QuarkusTest
@TestProfile(PublicDocumentVerifyGrpcTest.Profile.class)
class PublicDocumentVerifyGrpcTest {

    public static class Profile implements QuarkusTestProfile {
        @Override
        public Map<String, String> getConfigOverrides() {
            return Map.of(CrossPluginGrpcCredentials.CONFIG_KEY, TEST_TOKEN);
        }
    }

    private static final UUID TENANT = UUID.fromString("aaaaaaaa-8888-4111-8111-111111111111");
    private static final String TOKEN = "dtv1.payload.signature";
    /** Fixed test-only credential; never printed or stored in evidence. */
    private static final String TEST_TOKEN = "S21-076-core-verify-token-test-only";

    @Inject
    PublicDocumentVerifyResource resource;

    private Server server;
    private ManagedChannel channel;
    private FakeVerifyService fake;

    @BeforeEach
    void setUp() throws IOException {
        fake = new FakeVerifyService();
        ServerInterceptor capture = new ServerInterceptor() {
            @Override
            public <ReqT, RespT> ServerCall.Listener<ReqT> interceptCall(
                    ServerCall<ReqT, RespT> call, Metadata headers, ServerCallHandler<ReqT, RespT> next) {
                fake.tenant = headers.get(PluginServiceIdentityResolver.TENANT_ID);
                fake.pluginKey = headers.get(PluginServiceIdentityResolver.PLUGIN_KEY);
                fake.serviceToken = headers.get(PluginServiceIdentityResolver.SERVICE_TOKEN);
                return next.startCall(call, headers);
            }
        };
        server = ServerBuilder.forPort(0)
                .addService(ServerInterceptors.intercept(
                        new DocumentVerifyServiceGrpc.DocumentVerifyServiceImplBase() {
                            @Override
                            public void verify(DocumentVerifyRequest request,
                                               StreamObserver<DocumentVerifyResult> observer) {
                                fake.handle(request, observer);
                            }
                        }, capture))
                .build()
                .start();
        channel = ManagedChannelBuilder.forAddress("localhost", server.getPort())
                .usePlaintext()
                .build();
        resource.setStubOverride(DocumentVerifyServiceGrpc.newBlockingStub(channel)
                .withDeadlineAfter(5, TimeUnit.SECONDS));
    }

    @AfterEach
    void tearDown() {
        resource.setStubOverride(null);
        if (channel != null) {
            channel.shutdownNow();
        }
        if (server != null) {
            server.shutdownNow();
        }
    }

    @Test
    @DisplayName("typed token reaches the gRPC service with verified tenant metadata")
    void typedVerifyRequestIsForwarded() {
        fake.result = DocumentVerifyResult.newBuilder()
                .setValid(true)
                .setDocumentId("DOC-645")
                .setStatus("VALID")
                .setCode("DOCTPL_QR_VERIFY_SUCCESS")
                .setVerifiedAtEpochMs(1_700_000_000_000L)
                .build();

        DocumentVerifyResult result = resource.verifyOverGrpc(TENANT, TOKEN);

        assertEquals("DOC-645", result.getDocumentId());
        assertTrue(result.getValid());
        assertEquals(TOKEN, fake.lastRequest.getToken());
        assertEquals(TENANT.toString(), fake.tenant);
        assertEquals("document-template", fake.pluginKey);
        assertEquals(TEST_TOKEN, fake.serviceToken, "service token must be attached to every call");
        assertFalse(fake.serviceToken == null || fake.serviceToken.isBlank());
    }

    @Test
    @DisplayName("blank service token fails closed at Core before any gRPC call")
    void blankServiceTokenFailsClosed() {
        resource.configuredServiceToken = java.util.Optional.empty();
        try {
            assertThrows(IllegalStateException.class, () -> resource.verifyOverGrpc(TENANT, TOKEN));
            assertFalse(fake.tenant != null, "no unauthenticated call may leave Core");
        } finally {
            resource.configuredServiceToken = java.util.Optional.of(TEST_TOKEN);
        }
    }

    @Test
    @DisplayName("typed result maps to the public edge JSON view")
    void typedResultMapsToView() {
        fake.result = DocumentVerifyResult.newBuilder()
                .setValid(false)
                .setDocumentId("DOC-645")
                .setStatus("REVOKED")
                .setCode("DOCTPL_QR_VERIFY_SUCCESS")
                .setVerifiedAtEpochMs(1_700_000_000_000L)
                // B3: four restored fields must reach the public JSON view.
                .setSourceStatus("CANCELLED")
                .setIssuedAtEpochMs(1_699_000_000_000L)
                .addMaskedFields("document_code=DOC-645")
                .addMaskedFields("source_status=CANCELLED")
                .addWarnings("DOCTPL_QR_SOURCE_CANCELLED")
                .build();

        PublicDocumentVerifyResource.VerifyView view = resource.view(resource.verifyOverGrpc(TENANT, TOKEN));

        assertFalse(view.valid());
        assertEquals("DOC-645", view.documentId());
        assertEquals("REVOKED", view.status());
        assertEquals(1_700_000_000_000L, view.verifiedAtEpochMs());
        assertEquals("CANCELLED", view.sourceStatus());
        assertEquals(1_699_000_000_000L, java.time.Instant.parse(view.issuedAt()).toEpochMilli());
        assertEquals("DOC-645", view.maskedFields().get("document_code"));
        assertEquals("CANCELLED", view.maskedFields().get("source_status"));
        assertEquals(java.util.List.of("DOCTPL_QR_SOURCE_CANCELLED"), view.warnings());
    }

    @Test
    @DisplayName("gRPC unavailability fails closed instead of returning a fabricated result")
    void grpcUnavailableFailsClosed() {
        fake.unavailable = true;

        assertThrows(StatusRuntimeException.class, () -> resource.verifyOverGrpc(TENANT, TOKEN));
    }

    private static final class FakeVerifyService {
        volatile DocumentVerifyResult result;
        volatile DocumentVerifyRequest lastRequest;
        volatile boolean unavailable;
        volatile String tenant;
        volatile String pluginKey;
        volatile String serviceToken;

        void handle(DocumentVerifyRequest request, StreamObserver<DocumentVerifyResult> observer) {
            lastRequest = request;
            if (unavailable) {
                observer.onError(Status.UNAVAILABLE.withDescription("test plugin down").asRuntimeException());
                return;
            }
            observer.onNext(result);
            observer.onCompleted();
        }
    }
}
