package com.vn9melody.openerp.modules.notification.resource;

import com.fasterxml.jackson.databind.PropertyNamingStrategies;
import com.fasterxml.jackson.databind.annotation.JsonNaming;
import com.vn9melody.openerp.core.api.ApiException;
import com.vn9melody.openerp.core.api.ErrorCode;
import com.vn9melody.openerp.modules.eventhub.grpc.CrossPluginGrpcCredentials;
import com.vn9melody.openerp.modules.plugin.data.PluginServiceIdentityResolver;
import com.vn9melody.openerp.plugin.sdk.crossplugin.v1.NotifyLevel;
import com.vn9melody.openerp.plugin.sdk.crossplugin.v1.NotificationCommandServiceGrpc;
import com.vn9melody.openerp.plugin.sdk.crossplugin.v1.OnboardingNotifyRequest;
import com.vn9melody.openerp.plugin.sdk.crossplugin.v1.OnboardingNotifyResult;
import io.grpc.ManagedChannel;
import io.grpc.ManagedChannelBuilder;
import io.grpc.Metadata;
import io.grpc.StatusRuntimeException;
import io.grpc.stub.MetadataUtils;
import jakarta.annotation.PreDestroy;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import jakarta.persistence.EntityManager;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.TimeUnit;
import org.eclipse.microprofile.config.inject.ConfigProperty;
import org.jboss.logging.Logger;

/**
 * Typed Core-side producer for onboarding notifications (ADR-S21-004 1.4
 * §4.2.2 X10, §4.4). The old HTTP entry/forward carrying PII is removed:
 * Core resolves the target user from its own tenant data, then emits the
 * canonical {@code NotificationCommandService.NotifyOnboarding} command.
 * Identity travels in verified gRPC metadata, never in a request header/body.
 */
@ApplicationScoped
public class InternalNotificationResource {

    private static final Logger LOG = Logger.getLogger(InternalNotificationResource.class);

    @Inject
    EntityManager entityManager;

    @ConfigProperty(name = "openerp.crossplugin.in-app-notification.grpc-host", defaultValue = "localhost")
    String notificationHost;

    @ConfigProperty(name = "openerp.crossplugin.in-app-notification.grpc-port", defaultValue = "9094")
    int notificationPort;

    @ConfigProperty(name = "openerp.crossplugin.in-app-notification.grpc-timeout-seconds", defaultValue = "10")
    int timeoutSeconds;

    /** B4: mandatory outbound service token; absent/blank fails closed. */
    @ConfigProperty(name = CrossPluginGrpcCredentials.CONFIG_KEY)
    java.util.Optional<String> configuredServiceToken;

    String serviceToken() {
        return configuredServiceToken.orElse("");
    }

    /** Test seam: a method call reaches the contextual instance behind the CDI proxy. */
    void setServiceTokenForTest(java.util.Optional<String> token) {
        this.configuredServiceToken = token;
    }

    /** Test seam: a real blocking stub bound to a random-port in-process server. */
    volatile NotificationCommandServiceGrpc.NotificationCommandServiceBlockingStub stubOverride;

    private volatile ManagedChannel channel;
    private volatile NotificationCommandServiceGrpc.NotificationCommandServiceBlockingStub channelStub;

    public void setStubOverride(
            NotificationCommandServiceGrpc.NotificationCommandServiceBlockingStub stubOverride) {
        this.stubOverride = stubOverride;
    }

    @JsonNaming(PropertyNamingStrategies.SnakeCaseStrategy.class)
    public record OnboardingInviteNotification(
        String email,
        String inviteLink,
        String expiresAt,
        String title,
        String body
    ) {}

    public record NotifyResult(boolean notified, String reason, String userId) {
        static NotifyResult skipped(String reason) {
            return new NotifyResult(false, reason, null);
        }
    }

    /** Called by Core onboarding flows with an already authenticated tenant id. */
    public NotifyResult notifyOnboarding(UUID tenantId, OnboardingInviteNotification request) {
        if (tenantId == null) {
            throw new ApiException(401, ErrorCode.UNAUTHORIZED, "Service token tenant is missing");
        }
        if (request == null || request.email() == null || request.email().isBlank()) {
            throw new ApiException(400, ErrorCode.VALIDATION_FAILED, "email is required");
        }
        List<?> userIds = entityManager.createNativeQuery("""
                select u.id from users u
                join user_tenants ut on ut.user_id = u.id
                where lower(u.email) = lower(?1) and ut.tenant_id = ?2 and u.status = 'ACTIVE'
                """)
            .setParameter(1, request.email().trim())
            .setParameter(2, tenantId)
            .getResultList();
        if (userIds.isEmpty()) {
            return NotifyResult.skipped("USER_NOT_IN_TENANT");
        }
        UUID userId = (UUID) userIds.get(0);
        String title = request.title() != null && !request.title().isBlank()
            ? request.title()
            : "Lời mời hoàn thiện hồ sơ nhân viên";
        String body = request.body() != null && !request.body().isBlank()
            ? request.body()
            : "Bạn được mời hoàn thiện hồ sơ nhân viên. Mở liên kết sau: " + request.inviteLink();
        try {
            return send(tenantId, userId, request, title, body);
        } catch (StatusRuntimeException e) {
            LOG.warnf("Onboarding notification gRPC unavailable tenant=%s status=%s",
                    tenantId, e.getStatus().getCode());
            return NotifyResult.skipped("NOTIFICATION_UNAVAILABLE");
        } catch (RuntimeException e) {
            LOG.warnf("Onboarding notification gRPC failed tenant=%s: %s", tenantId, e.getMessage());
            return new NotifyResult(false, "NOTIFICATION_UNAVAILABLE", userId.toString());
        }
    }

    /** Typed cross-plugin hop; testable against an in-process gRPC service. */
    NotifyResult send(UUID tenantId, UUID userId, OnboardingInviteNotification request,
                      String title, String body) {
        Metadata metadata = new Metadata();
        metadata.put(PluginServiceIdentityResolver.TENANT_ID, tenantId.toString());
        metadata.put(PluginServiceIdentityResolver.PLUGIN_KEY, "core");
        CrossPluginGrpcCredentials.attach(metadata, serviceToken());
        NotificationCommandServiceGrpc.NotificationCommandServiceBlockingStub callStub = stub()
                .withInterceptors(MetadataUtils.newAttachHeadersInterceptor(metadata))
                .withDeadlineAfter(Math.max(1, timeoutSeconds), TimeUnit.SECONDS);
        OnboardingNotifyResult result = callStub.notifyOnboarding(OnboardingNotifyRequest.newBuilder()
                .setRecipientEmail(request.email() == null ? "" : request.email())
                .setInviteLink(request.inviteLink() == null ? "" : request.inviteLink())
                .setTitle(title == null ? "" : title)
                .setBody(body == null ? "" : body)
                .setExpiresAt(request.expiresAt() == null ? "" : request.expiresAt())
                .setLevel(NotifyLevel.INFO)
                .build());
        return fromResult(result, userId);
    }

    private static NotifyResult fromResult(OnboardingNotifyResult result, UUID fallbackUserId) {
        if (result == null) {
            return NotifyResult.skipped("NOTIFICATION_UNAVAILABLE");
        }
        String reason = result.getReason() == null || result.getReason().isBlank()
                ? null : result.getReason();
        String userId = result.getUserId() == null || result.getUserId().isBlank()
                ? (fallbackUserId == null ? null : fallbackUserId.toString()) : result.getUserId();
        return new NotifyResult(result.getNotified(), reason, userId);
    }

    private NotificationCommandServiceGrpc.NotificationCommandServiceBlockingStub stub() {
        NotificationCommandServiceGrpc.NotificationCommandServiceBlockingStub override = stubOverride;
        if (override != null) {
            return override;
        }
        NotificationCommandServiceGrpc.NotificationCommandServiceBlockingStub cached = channelStub;
        if (cached != null) {
            return cached;
        }
        synchronized (this) {
            if (channelStub == null) {
                channel = ManagedChannelBuilder.forAddress(notificationHost, Math.max(1, notificationPort))
                        .usePlaintext()
                        .build();
                channelStub = NotificationCommandServiceGrpc.newBlockingStub(channel);
            }
            return channelStub;
        }
    }

    @PreDestroy
    void closeChannel() {
        ManagedChannel active = channel;
        if (active != null) {
            active.shutdownNow();
        }
    }
}
