package com.vn9melody.openerp.plugins.employee.service;

import com.vn9melody.openerp.plugin.sdk.crossplugin.v1.NotificationCommandServiceGrpc;
import com.vn9melody.openerp.plugin.sdk.crossplugin.v1.NotifyLevel;
import com.vn9melody.openerp.plugin.sdk.crossplugin.v1.OnboardingNotifyRequest;
import com.vn9melody.openerp.plugin.sdk.crossplugin.v1.OnboardingNotifyResult;
import io.grpc.stub.MetadataUtils;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import java.time.Instant;

/** Onboarding notification via canonical gRPC (ADR-S21-004 X10), not REST. */
@ApplicationScoped
public class OnboardingNotificationClient {

    @Inject
    EmployeeGrpcSupport transport;

    public record Result(boolean notified, String reason) {
    }

    public Result notify(String email, String inviteLink, Instant expiresAt) {
        OnboardingNotifyResult result = transport.call(
                channel -> NotificationCommandServiceGrpc.newBlockingStub(channel)
                        .withInterceptors(MetadataUtils.newAttachHeadersInterceptor(
                                transport.metadata()))
                        .withDeadlineAfter(Math.max(1, transport.deadlineSeconds),
                                java.util.concurrent.TimeUnit.SECONDS),
                stub -> stub.notifyOnboarding(OnboardingNotifyRequest.newBuilder()
                        .setRecipientEmail(email == null ? "" : email)
                        .setInviteLink(inviteLink == null ? "" : inviteLink)
                        .setTitle("onboarding.invite.title")
                        .setBody("onboarding.invite.body")
                        .setExpiresAt(expiresAt == null ? "" : expiresAt.toString())
                        .setLevel(NotifyLevel.INFO)
                        .build()));
        if (result == null) {
            return new Result(false, "NOTIFICATION_UNAVAILABLE");
        }
        return new Result(result.getNotified(),
                result.getReason() == null || result.getReason().isBlank()
                        ? null : result.getReason());
    }
}
