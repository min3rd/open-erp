package com.vn9melody.openerp.modules.notification.resource;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.vn9melody.openerp.modules.eventhub.grpc.CrossPluginGrpcCredentials;
import com.vn9melody.openerp.modules.plugin.data.PluginServiceIdentityResolver;
import com.vn9melody.openerp.plugin.sdk.crossplugin.v1.NotificationCommandServiceGrpc;
import com.vn9melody.openerp.plugin.sdk.crossplugin.v1.NotifyLevel;
import com.vn9melody.openerp.plugin.sdk.crossplugin.v1.OnboardingNotifyRequest;
import com.vn9melody.openerp.plugin.sdk.crossplugin.v1.OnboardingNotifyResult;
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
 * TASK-645 D3/X10: the PII-bearing onboarding command travels as typed gRPC on
 * the canonical contract, not as an HTTP forward. Real in-process gRPC server
 * on an ephemeral port; no REST call-site, no H2.
 */
@QuarkusTest
@TestProfile(InternalNotificationGrpcTest.Profile.class)
class InternalNotificationGrpcTest {

    public static class Profile implements QuarkusTestProfile {
        @Override
        public Map<String, String> getConfigOverrides() {
            return Map.of(CrossPluginGrpcCredentials.CONFIG_KEY, TEST_TOKEN);
        }
    }

    private static final UUID TENANT = UUID.fromString("ccccaaaa-9999-4111-8111-111111111111");
    private static final UUID USER = UUID.fromString("ddddaaaa-9999-4111-8111-111111111111");
    /** Fixed test-only credential; never printed or stored in evidence. */
    private static final String TEST_TOKEN = "S21-076-core-notify-token-test-only";

    @Inject
    InternalNotificationResource resource;

    private Server server;
    private ManagedChannel channel;
    private FakeNotifyService fake;

    @BeforeEach
    void setUp() throws IOException {
        fake = new FakeNotifyService();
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
                        new NotificationCommandServiceGrpc.NotificationCommandServiceImplBase() {
                            @Override
                            public void notifyOnboarding(OnboardingNotifyRequest request,
                                                         StreamObserver<OnboardingNotifyResult> observer) {
                                fake.handle(request, observer);
                            }
                        }, capture))
                .build()
                .start();
        channel = ManagedChannelBuilder.forAddress("localhost", server.getPort())
                .usePlaintext()
                .build();
        resource.setStubOverride(NotificationCommandServiceGrpc.newBlockingStub(channel)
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
    @DisplayName("typed onboarding command carries PII fields and verified tenant metadata")
    void typedCommandIsForwarded() {
        fake.result = OnboardingNotifyResult.newBuilder()
                .setNotified(true)
                .setCode("NOTIFICATION_SENT")
                .setUserId(USER.toString())
                .build();
        InternalNotificationResource.OnboardingInviteNotification request =
                new InternalNotificationResource.OnboardingInviteNotification(
                        "user645@example.test", "https://invite.example.test/645",
                        "2026-12-15T00:00:00Z", "title", "body");

        InternalNotificationResource.NotifyResult result = resource.send(
                TENANT, USER, request, "title", "body");

        assertTrue(result.notified());
        assertEquals(USER.toString(), result.userId());
        OnboardingNotifyRequest sent = fake.lastRequest;
        assertNotNull(sent);
        assertEquals("user645@example.test", sent.getRecipientEmail());
        assertEquals("https://invite.example.test/645", sent.getInviteLink());
        assertEquals("title", sent.getTitle());
        assertEquals("body", sent.getBody());
        assertEquals(NotifyLevel.INFO, sent.getLevel());
        assertEquals(TENANT.toString(), fake.tenant);
        assertEquals("core", fake.pluginKey);
        assertEquals(TEST_TOKEN, fake.serviceToken, "service token must be attached to every notify call");
    }

    @Test
    @DisplayName("blank service token fails closed at Core before any notification leaves")
    void blankServiceTokenFailsClosed() {
        resource.setServiceTokenForTest(java.util.Optional.empty());
        try {
            assertThrows(IllegalStateException.class, () -> resource.send(
                    TENANT, USER,
                    new InternalNotificationResource.OnboardingInviteNotification(
                            "user645@example.test", "link", null, "t", "b"),
                    "t", "b"));
            assertNull(fake.lastRequest);
        } finally {
            resource.setServiceTokenForTest(java.util.Optional.of(TEST_TOKEN));
        }
    }

    @Test
    @DisplayName("terminal not-notified result is preserved as a typed result")
    void notNotifiedResultIsMapped() {
        fake.result = OnboardingNotifyResult.newBuilder()
                .setNotified(false)
                .setCode("NOTIFICATION_SKIPPED")
                .setReason("USER_NOT_IN_TENANT")
                .build();

        InternalNotificationResource.NotifyResult result = resource.send(
                TENANT, USER,
                new InternalNotificationResource.OnboardingInviteNotification(
                        "user645@example.test", "link", null, "t", "b"),
                "t", "b");

        assertFalse(result.notified());
        assertEquals("USER_NOT_IN_TENANT", result.reason());
        assertEquals(USER.toString(), result.userId());
    }

    @Test
    @DisplayName("gRPC unavailability propagates as a channel error, never a sent notification")
    void grpcUnavailableFailsClosed() {
        fake.unavailable = true;

        assertThrows(StatusRuntimeException.class, () -> resource.send(
                TENANT, USER,
                new InternalNotificationResource.OnboardingInviteNotification(
                        "user645@example.test", "link", null, "t", "b"),
                "t", "b"));
    }

    private static final class FakeNotifyService {
        volatile OnboardingNotifyResult result;
        volatile OnboardingNotifyRequest lastRequest;
        volatile boolean unavailable;
        volatile String tenant;
        volatile String pluginKey;
        volatile String serviceToken;

        void handle(OnboardingNotifyRequest request, StreamObserver<OnboardingNotifyResult> observer) {
            lastRequest = request;
            if (unavailable) {
                observer.onError(Status.UNAVAILABLE.withDescription("test notification service down")
                        .asRuntimeException());
                return;
            }
            observer.onNext(result);
            observer.onCompleted();
        }
    }
}
