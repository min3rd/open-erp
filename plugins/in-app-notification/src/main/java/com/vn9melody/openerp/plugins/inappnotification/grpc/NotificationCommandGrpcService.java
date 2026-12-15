package com.vn9melody.openerp.plugins.inappnotification.grpc;

import com.vn9melody.openerp.plugin.sdk.crossplugin.v1.NotificationCommandServiceGrpc;
import com.vn9melody.openerp.plugin.sdk.crossplugin.v1.NotifyLevel;
import com.vn9melody.openerp.plugin.sdk.crossplugin.v1.OnboardingNotifyRequest;
import com.vn9melody.openerp.plugin.sdk.crossplugin.v1.OnboardingNotifyResult;
import com.vn9melody.openerp.plugins.inappnotification.api.NotificationErrorCode;
import com.vn9melody.openerp.plugins.inappnotification.repository.NotificationRepository;
import com.vn9melody.openerp.plugins.spi.TenantContextBridge;
import io.grpc.Status;
import io.grpc.StatusRuntimeException;
import io.grpc.stub.StreamObserver;
import io.quarkus.grpc.GrpcService;
import io.quarkus.narayana.jta.QuarkusTransaction;
import io.smallrye.common.annotation.Blocking;
import io.quarkus.hibernate.orm.PersistenceUnit;
import jakarta.enterprise.context.control.ActivateRequestContext;
import jakarta.inject.Inject;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.Locale;
import java.util.Set;
import java.util.UUID;
import org.eclipse.microprofile.config.inject.ConfigProperty;
import org.jboss.logging.Logger;

/**
 * TASK-646 / B2 — production receiver for the canonical
 * {@code NotificationCommandService.NotifyOnboarding} RPC (ADR-S21-004 1.4
 * §4.2.2 X10 maps this data command to gRPC; the proto rpc already exists).
 * No REST data hop and no in-process-only test server: the bean is hosted by
 * the Quarkus gRPC server via {@code @GrpcService}.
 *
 * <p>The notification is written with the plugin's own typed Panache repository
 * ({@link NotificationRepository}) bound to {@code pu-in-app-notification}. The
 * tenant is bound from validated gRPC metadata via the SPI bridge, so the
 * Core-owned schema connection provider routes the write to the caller's own
 * tenant schema. The recipient is identified by e-mail in the canonical proto;
 * a stable UUID is derived from it so later in-app reads by the same recipient
 * remain deterministic. No PII is logged.</p>
 */
@GrpcService
@Blocking
@ActivateRequestContext
public class NotificationCommandGrpcService
        extends NotificationCommandServiceGrpc.NotificationCommandServiceImplBase {

    private static final Logger LOG = Logger.getLogger(NotificationCommandGrpcService.class);
    private static final String NOTIFIED = "NOTIFICATION_ONBOARDED";
    private static final Set<String> ALLOWED_CALLERS = Set.of("core", "in-app-notification", "employee");

    @Inject
    @PersistenceUnit("pu-in-app-notification")
    NotificationRepository notifications;

    /**
     * B4 / HANDOFF-S21-076: mandatory shared service token (empty = fail-closed).
     * Env-driven in application.properties; no literal secret is stored here.
     */
    @ConfigProperty(name = "openerp.crossplugin.notification.grpc.service-token")
    java.util.Optional<String> expectedServiceToken;

    @Override
    public void notifyOnboarding(OnboardingNotifyRequest request,
                                 StreamObserver<OnboardingNotifyResult> responseObserver) {
        try {
            GrpcCallerMetadata.Caller caller = GrpcCallerMetadata.read(expectedServiceToken.orElse(""));
            GrpcCallerMetadata.requirePluginKey(caller, ALLOWED_CALLERS.toArray(String[]::new));
            String email = request == null ? "" : request.getRecipientEmail().trim();
            if (email.isEmpty()) {
                throw GrpcCallerMetadata.status(Status.Code.INVALID_ARGUMENT,
                        NotificationErrorCode.NOTIFICATION_RECIPIENT_REQUIRED);
            }
            String title = request.getTitle().isBlank() ? "Onboarding invitation" : request.getTitle();
            String body = request.getBody();
            String level = level(request.getLevel());
            Instant now = Instant.now();
            UUID recipientId = UUID.nameUUIDFromBytes(
                    ("onboarding:" + email.toLowerCase(Locale.ROOT)).getBytes(StandardCharsets.UTF_8));

            // Bind the tenant BEFORE the transaction starts: the PU tenant
            // resolver is consulted while the JTA transaction enlists its
            // connection, not only when the Panache write executes.
            TenantContextBridge.withTenant(caller.tenantId(), () ->
                    QuarkusTransaction.requiringNew().call(() -> notifications.create(
                            caller.tenantId(), recipientId, email, title, body, level, now)));

            responseObserver.onNext(OnboardingNotifyResult.newBuilder()
                    .setCode(NOTIFIED)
                    .setNotified(true)
                    .setReason("")
                    .setUserId(recipientId.toString())
                    .build());
            responseObserver.onCompleted();
        } catch (StatusRuntimeException e) {
            responseObserver.onError(e);
        } catch (RuntimeException e) {
            LOG.debugf("onboarding notification gRPC failure code=%s", e.getMessage());
            responseObserver.onError(GrpcCallerMetadata.status(Status.Code.INTERNAL,
                    "NOTIFICATION_UNAVAILABLE"));
        }
    }

    private static String level(NotifyLevel level) {
        return level == NotifyLevel.WARN ? "WARN" : "INFO";
    }
}
