package com.vn9melody.openerp.plugins.inappnotification.api;

import com.vn9melody.openerp.plugin.sdk.port.OnboardingNotificationPort;
import com.vn9melody.openerp.plugin.sdk.runtime.TenantContext;
import com.vn9melody.openerp.plugins.inappnotification.repository.NotificationRepository;
import io.quarkus.hibernate.orm.PersistenceUnit;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import jakarta.transaction.Transactional;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.Locale;
import java.util.UUID;

/**
 * In-process implementation of {@link OnboardingNotificationPort} (Sprint 22 /
 * W3). Replaces the former {@code NotificationCommandService.NotifyOnboarding}
 * gRPC receiver; both Core onboarding and the employee module call this bean
 * directly in the current transaction (no network hop, tenant from the
 * authenticated request context).
 */
@ApplicationScoped
public class OnboardingNotificationPortImpl implements OnboardingNotificationPort {

    @Inject
    @PersistenceUnit("pu-in-app-notification")
    NotificationRepository notifications;

    @Inject
    TenantContext context;

    @Override
    @Transactional
    public Outcome notifyOnboarding(String recipientEmail, String title, String body,
                                    String inviteLink, String expiresAt) {
        UUID tenantId = context == null ? null : context.tenantId();
        if (tenantId == null) {
            return Outcome.skipped("TENANT_CONTEXT_REQUIRED");
        }
        String email = recipientEmail == null ? "" : recipientEmail.trim();
        if (email.isEmpty()) {
            return new Outcome(false, NotificationErrorCode.NOTIFICATION_RECIPIENT_REQUIRED, null);
        }
        String effectiveTitle = title == null || title.isBlank()
                ? "Onboarding invitation" : title;
        String effectiveBody = body == null || body.isBlank()
                ? "You have been invited to complete your profile. Open: "
                    + (inviteLink == null ? "" : inviteLink)
                : body;
        Instant now = Instant.now();
        UUID recipientId = UUID.nameUUIDFromBytes(
                ("onboarding:" + email.toLowerCase(Locale.ROOT)).getBytes(StandardCharsets.UTF_8));
        notifications.create(tenantId, recipientId, email, effectiveTitle, effectiveBody,
                "INFO", now);
        return new Outcome(true, "NOTIFICATION_ONBOARDED", recipientId.toString());
    }
}
