package com.vn9melody.openerp.plugin.sdk.port;

/**
 * In-process port implemented by the {@code in-app-notification} module and
 * consumed by Core onboarding / the employee module (Sprint 22 / ADR-S22-002
 * §2.5.1 X9). The tenant always comes from the authenticated {@code TenantContext}.
 */
public interface OnboardingNotificationPort {

    Outcome notifyOnboarding(String recipientEmail, String title, String body,
                             String inviteLink, String expiresAt);

    record Outcome(boolean notified, String reason, String userId) {
        public static Outcome skipped(String reason) {
            return new Outcome(false, reason, null);
        }
    }
}
