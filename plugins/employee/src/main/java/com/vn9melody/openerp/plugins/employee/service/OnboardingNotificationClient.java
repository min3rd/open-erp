package com.vn9melody.openerp.plugins.employee.service;

import com.vn9melody.openerp.plugin.sdk.port.OnboardingNotificationPort;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.enterprise.inject.Instance;
import jakarta.inject.Inject;
import java.time.Instant;

/**
 * Onboarding notification via the in-process notification port
 * (Sprint 22 / ADR-S22-002 §2.5.1 X9). Replaces the former
 * {@code NotificationCommandService.NotifyOnboarding} gRPC client.
 */
@ApplicationScoped
public class OnboardingNotificationClient {

    @Inject
    Instance<OnboardingNotificationPort> notifications;

    public record Result(boolean notified, String reason) {
    }

    public Result notify(String email, String inviteLink, Instant expiresAt) {
        if (notifications == null || notifications.isUnsatisfied()) {
            return new Result(false, "NOTIFICATION_UNAVAILABLE");
        }
        try {
            OnboardingNotificationPort.Outcome outcome = notifications.get().notifyOnboarding(
                    email, "onboarding.invite.title", "onboarding.invite.body",
                    inviteLink, expiresAt == null ? null : expiresAt.toString());
            if (outcome == null) {
                return new Result(false, "NOTIFICATION_UNAVAILABLE");
            }
            String reason = outcome.reason() == null || outcome.reason().isBlank()
                    ? null : outcome.reason();
            return new Result(outcome.notified(), reason);
        } catch (RuntimeException e) {
            return new Result(false, "NOTIFICATION_UNAVAILABLE");
        }
    }
}
