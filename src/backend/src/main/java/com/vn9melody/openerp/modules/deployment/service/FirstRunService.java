package com.vn9melody.openerp.modules.deployment.service;

import com.vn9melody.openerp.core.api.ApiException;
import com.vn9melody.openerp.core.api.ApiFieldError;
import com.vn9melody.openerp.core.api.ErrorCode;
import com.vn9melody.openerp.core.enums.DeploymentMode;
import com.vn9melody.openerp.core.enums.PlatformAction;
import com.vn9melody.openerp.core.enums.ResponseKey;
import com.vn9melody.openerp.core.enums.SetupState;
import com.vn9melody.openerp.modules.deployment.dto.FirstRunRequest;
import com.vn9melody.openerp.modules.deployment.dto.FirstRunResponse;
import com.vn9melody.openerp.modules.deployment.model.DeploymentSettings;
import com.vn9melody.openerp.modules.iam.dto.BusinessRegisterRequest;
import com.vn9melody.openerp.modules.iam.dto.response.BusinessRegisterResponse;
import com.vn9melody.openerp.modules.iam.model.User;
import com.vn9melody.openerp.modules.iam.service.TenantOnboardingService;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import jakarta.transaction.Transactional;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.time.Duration;
import java.time.Instant;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import org.eclipse.microprofile.config.inject.ConfigProperty;
import org.jboss.logging.Logger;

/**
 * Sprint 20 / BUG-316 + DES-DB-S20-001 §4: idempotent first-run.
 *
 * <p>Creates exactly one BUSINESS tenant and one TENANT_ADMIN in a single
 * transaction serialized on the deployment_settings row. Public registration is
 * blocked independently by the deployment-mode guard, so this is the only path
 * that may create a business tenant in SINGLE_COMPANY mode.</p>
 */
@ApplicationScoped
public class FirstRunService {

    private static final Logger LOG = Logger.getLogger(FirstRunService.class);
    private static final Duration SETUP_TOKEN_TTL = Duration.ofMinutes(60);

    @Inject
    DeploymentStateService deploymentStateService;

    @Inject
    TenantOnboardingService tenantOnboardingService;

    @ConfigProperty(name = "openerp.bootstrap.secret")
    Optional<String> bootstrapSecret;

    @ConfigProperty(name = "openerp.bootstrap.secret-file")
    Optional<String> bootstrapSecretFile;

    @Transactional
    public FirstRunResponse firstRun(FirstRunRequest request, String providedBootstrapSecret) {
        if (deploymentStateService.configuredMode() != DeploymentMode.SINGLE_COMPANY) {
            throw new ApiException(403, ErrorCode.SETUP_MODE_NOT_SINGLE_COMPANY,
                    "First run is only available in SINGLE_COMPANY mode",
                    Map.of(ResponseKey.MODE.getKey(), DeploymentMode.SAAS.name()));
        }

        DeploymentSettings settings = deploymentStateService.findSettingsForUpdate();
        if (settings == null) {
            settings = new DeploymentSettings();
            settings.mode = DeploymentMode.SINGLE_COMPANY;
            settings.installedAt = Instant.now();
            settings.persist();
        }

        String bootstrap = providedBootstrapSecret != null && !providedBootstrapSecret.isBlank()
                ? providedBootstrapSecret.trim() : null;
        String setupToken = request.setupToken != null && !request.setupToken.isBlank()
                ? request.setupToken.trim() : null;
        if (bootstrap != null) {
            validateBootstrapSecret(bootstrap);
        } else if (setupToken != null) {
            validateSetupToken(settings, setupToken);
        } else {
            throw new ApiException(401, ErrorCode.SETUP_BOOTSTRAP_SECRET_INVALID,
                    "A bootstrap secret or setup token is required");
        }

        validatePassword(request.adminPassword);

        String slug = request.companySlug.toLowerCase().trim();
        String adminEmail = request.adminEmail.toLowerCase().trim();
        if (settings.firstRunCompletedAt != null) {
            boolean same = slug.equals(settings.companySlug)
                    && adminEmail.equals(settings.adminEmail);
            if (!same) {
                Map<String, Object> params = new HashMap<>();
                params.put(ResponseKey.COMPANY_SLUG.getKey(), settings.companySlug);
                params.put(ResponseKey.ADMIN_EMAIL_MASKED.getKey(), maskEmail(settings.adminEmail));
                throw new ApiException(409, ErrorCode.SETUP_CONFLICT,
                        "First run already completed with a different company", params,
                        List.of());
            }
            User admin = User.findByEmail(settings.adminEmail);
            FirstRunResponse existing = new FirstRunResponse(
                deploymentStateService.businessTenant() != null
                    ? deploymentStateService.businessTenant().id.toString() : null,
                settings.companySlug,
                admin != null ? admin.id.toString() : null,
                settings.adminEmail,
                SetupState.TENANT_READY.name(),
                true,
                true,
                "POLL_SETUP_STATUS");
            deploymentStateService.audit(PlatformAction.DEPLOYMENT_FIRST_RUN_COMPLETED,
                Map.of("already_completed", true, "company_slug", settings.companySlug));
            return existing;
        }

        BusinessRegisterRequest registration = new BusinessRegisterRequest();
        registration.admin = new BusinessRegisterRequest.AdminInfo();
        registration.admin.email = adminEmail;
        registration.admin.fullName = request.adminFullName.trim();
        registration.admin.password = request.adminPassword;
        registration.tenant = new BusinessRegisterRequest.TenantInfo();
        registration.tenant.name = request.companyName.trim();
        registration.tenant.slug = slug;

        BusinessRegisterResponse created;
        try {
            created = tenantOnboardingService.createBusinessTenant(registration);
        } catch (ApiException e) {
            throw e;
        } catch (RuntimeException e) {
            LOG.errorf(e, "First run tenant creation failed for slug=%s", slug);
            throw new ApiException(500, ErrorCode.SETUP_TENANT_CREATION_FAILED,
                    "Tenant creation failed");
        }

        deploymentStateService.markFirstRunCompleted(request.companyName.trim(), slug, adminEmail,
            null, null);
        deploymentStateService.audit(PlatformAction.DEPLOYMENT_FIRST_RUN_COMPLETED,
            Map.of("tenant_id", created.tenantId(), "company_slug", slug));

        return new FirstRunResponse(
            created.tenantId(),
            created.tenantSlug(),
            created.userId(),
            adminEmail,
            SetupState.TENANT_READY.name(),
            true,
            false,
            "POLL_SETUP_STATUS");
    }

    private void validateBootstrapSecret(String provided) {
        String expected = bootstrapSecret.orElse("");
        String secretFile = bootstrapSecretFile.orElse("");
        if (expected.isBlank() && !secretFile.isBlank()) {
            try {
                expected = Files.readString(Path.of(secretFile), StandardCharsets.UTF_8).trim();
            } catch (Exception e) {
                LOG.warnf("Cannot read bootstrap secret file: %s", e.getMessage());
                expected = "";
            }
        }
        if (expected == null || expected.isBlank()
                || !MessageDigest.isEqual(expected.trim().getBytes(StandardCharsets.UTF_8),
                provided.getBytes(StandardCharsets.UTF_8))) {
            throw new ApiException(401, ErrorCode.SETUP_BOOTSTRAP_SECRET_INVALID,
                    "Bootstrap secret is invalid");
        }
    }

    private void validateSetupToken(DeploymentSettings settings, String token) {
        if (settings.setupTokenHash == null || settings.setupTokenIssuedAt == null) {
            throw new ApiException(401, ErrorCode.SETUP_SETUP_TOKEN_INVALID,
                    "Setup token is invalid or expired");
        }
        if (settings.setupTokenIssuedAt.plus(SETUP_TOKEN_TTL).isBefore(Instant.now())) {
            throw new ApiException(401, ErrorCode.SETUP_SETUP_TOKEN_INVALID,
                    "Setup token is invalid or expired");
        }
        String hash = sha256Hex(token);
        if (!MessageDigest.isEqual(hash.getBytes(StandardCharsets.UTF_8),
                settings.setupTokenHash.getBytes(StandardCharsets.UTF_8))) {
            throw new ApiException(401, ErrorCode.SETUP_SETUP_TOKEN_INVALID,
                    "Setup token is invalid or expired");
        }
    }

    /**
     * Single source of truth for the first-run admin password policy. The
     * installer generates and the startup bootstrap validates against this
     * exact predicate (BUG-320).
     */
    public static boolean isPasswordPolicyCompliant(String password) {
        return password != null && password.length() >= 12
                && password.matches(".*[a-z].*") && password.matches(".*[A-Z].*")
                && password.matches(".*\\d.*") && password.matches(".*[^A-Za-z0-9].*");
    }

    private void validatePassword(String password) {
        if (!isPasswordPolicyCompliant(password)) {
            Map<String, Object> params = Map.of(ResponseKey.MIN.getKey(), 12);
            List<ApiFieldError> errors = List.of(
                new ApiFieldError("admin_password", ErrorCode.VALIDATION_PASSWORD_TOO_WEAK, params));
            throw new ApiException(422, ErrorCode.VALIDATION_FAILED,
                    "Password does not meet the policy", Map.of(), errors);
        }
    }

    private String maskEmail(String email) {
        if (email == null) {
            return null;
        }
        int at = email.indexOf('@');
        return at > 0 ? email.charAt(0) + "***" + email.substring(at) : "***";
    }

    private String sha256Hex(String value) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] bytes = digest.digest(value.getBytes(StandardCharsets.UTF_8));
            StringBuilder builder = new StringBuilder(bytes.length * 2);
            for (byte b : bytes) {
                builder.append(String.format("%02x", b));
            }
            return builder.toString();
        } catch (Exception e) {
            throw new IllegalStateException("SHA-256 unavailable", e);
        }
    }
}
