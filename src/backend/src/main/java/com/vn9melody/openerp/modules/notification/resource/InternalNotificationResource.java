package com.vn9melody.openerp.modules.notification.resource;

import com.fasterxml.jackson.databind.PropertyNamingStrategies;
import com.fasterxml.jackson.databind.annotation.JsonNaming;
import com.vn9melody.openerp.core.api.ApiException;
import com.vn9melody.openerp.core.api.ErrorCode;
import com.vn9melody.openerp.core.security.TenantGucTransaction;
import com.vn9melody.openerp.core.tenancy.TenantJpaContext;
import com.vn9melody.openerp.plugin.sdk.port.OnboardingNotificationPort;
import com.vn9melody.openerp.plugin.sdk.runtime.TenantContext;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.enterprise.inject.Instance;
import jakarta.inject.Inject;
import jakarta.persistence.EntityManager;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import org.jboss.logging.Logger;

/**
 * Core-side onboarding notification helper (Sprint 22 / ADR-S22-002 §2.5.1
 * X10). Core resolves the target user from its own tenant data and then calls
 * the in-process {@link OnboardingNotificationPort} implemented by the
 * {@code in-app-notification} module inside a tenant GUC transaction. The
 * former gRPC receiver/client pair is removed.
 */
@ApplicationScoped
public class InternalNotificationResource {

    private static final Logger LOG = Logger.getLogger(InternalNotificationResource.class);

    @Inject
    EntityManager entityManager;

    @Inject
    Instance<OnboardingNotificationPort> notificationPort;

    @Inject
    TenantContext tenantContext;

    @Inject
    TenantGucTransaction tenantGucTransaction;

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
            throw new ApiException(401, ErrorCode.UNAUTHORIZED, "Tenant context is missing");
        }
        if (request == null || request.email() == null || request.email().isBlank()) {
            throw new ApiException(400, ErrorCode.VALIDATION_FAILED, "email is required");
        }
        return TenantJpaContext.withTenant(tenantId, () -> {
            try {
                return tenantGucTransaction.execute(tenantId, () -> doNotify(tenantId, request));
            } catch (RuntimeException e) {
                throw e;
            } catch (Exception e) {
                throw new IllegalStateException("Onboarding notification failed", e);
            }
        });
    }

    private NotifyResult doNotify(UUID tenantId, OnboardingInviteNotification request) {
        @SuppressWarnings("unchecked")
        List<Object> userIds = entityManager.createNativeQuery("""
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
        if (notificationPort == null || notificationPort.isUnsatisfied()) {
            return NotifyResult.skipped("NOTIFICATION_UNAVAILABLE");
        }
        tenantContext.set(tenantId, null, Set.of(), Set.of(), Set.of(), Set.of(), false);
        try {
            OnboardingNotificationPort.Outcome outcome = notificationPort.get().notifyOnboarding(
                    request.email(),
                    request.title(),
                    request.body(),
                    request.inviteLink(),
                    request.expiresAt());
            if (outcome == null) {
                return NotifyResult.skipped("NOTIFICATION_UNAVAILABLE");
            }
            String reason = outcome.reason() == null || outcome.reason().isBlank() ? null : outcome.reason();
            String resolvedUserId = outcome.userId() != null && !outcome.userId().isBlank()
                    ? outcome.userId() : userId.toString();
            return new NotifyResult(outcome.notified(), reason, resolvedUserId);
        } catch (RuntimeException e) {
            LOG.warnf("Onboarding notification failed tenant=%s: %s", tenantId, e.getClass().getSimpleName());
            return new NotifyResult(false, "NOTIFICATION_UNAVAILABLE", userId.toString());
        }
    }
}
