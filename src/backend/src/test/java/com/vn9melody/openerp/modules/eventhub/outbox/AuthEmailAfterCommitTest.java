package com.vn9melody.openerp.modules.eventhub.outbox;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;

import io.quarkus.narayana.jta.QuarkusTransaction;
import io.quarkus.test.InjectMock;
import io.quarkus.test.junit.QuarkusTest;
import jakarta.inject.Inject;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;
import com.vn9melody.openerp.modules.iam.dto.PersonalRegisterRequest;
import com.vn9melody.openerp.modules.iam.service.AuthService;
import com.vn9melody.openerp.modules.iam.service.EmailNotificationService;

/**
 * AC-S19-15: OTP email is not sent when the business transaction rolls back and
 * is sent exactly once after commit (outbox disabled path).
 */
@QuarkusTest
class AuthEmailAfterCommitTest {

    @Inject
    AuthService authService;

    @InjectMock
    EmailNotificationService emailNotificationService;

    @BeforeEach
    void clearMailMock() {
        Mockito.clearInvocations(emailNotificationService);
    }

    @Test
    void rollbackDoesNotSendOtpEmail() {
        PersonalRegisterRequest request = request();

        assertThrows(IllegalStateException.class, () ->
                QuarkusTransaction.requiringNew().run(() -> {
                    authService.registerPersonal(request);
                    throw new IllegalStateException("simulated rollback");
                }));

        verifyNoInteractions(emailNotificationService);
    }

    @Test
    void commitSendsOtpEmailExactlyOnce() {
        PersonalRegisterRequest request = request();

        authService.registerPersonal(request);

        verify(emailNotificationService, times(1))
                .sendVerificationOtp(eq(request.email), anyString());
    }

    private PersonalRegisterRequest request() {
        PersonalRegisterRequest request = new PersonalRegisterRequest();
        request.email = "after-commit-" + UUID.randomUUID() + "@example.com";
        request.password = "P@ssw0rd-123";
        request.fullName = "After Commit";
        request.phone = "0900000000";
        return request;
    }
}
