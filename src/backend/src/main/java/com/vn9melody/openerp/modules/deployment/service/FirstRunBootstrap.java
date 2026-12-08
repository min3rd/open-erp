package com.vn9melody.openerp.modules.deployment.service;

import com.vn9melody.openerp.core.enums.DeploymentMode;
import com.vn9melody.openerp.modules.deployment.dto.FirstRunRequest;
import com.vn9melody.openerp.modules.plugin.runtime.OnpremPluginCatalogSeeder;
import io.quarkus.runtime.StartupEvent;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.enterprise.event.Observes;
import jakarta.inject.Inject;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Optional;
import org.eclipse.microprofile.config.inject.ConfigProperty;
import org.jboss.logging.Logger;

/**
 * Sprint 20 / BUG-316: one-command install. When compose supplies the company
 * identity and the installer-generated admin password file, the bundle performs
 * first-run automatically after Flyway. Without those inputs it stays idle and
 * the public {@code /api/v1/setup/first-run} endpoint (bootstrap secret) or the
 * optional web wizard can complete it.
 */
@ApplicationScoped
public class FirstRunBootstrap {

    private static final Logger LOG = Logger.getLogger(FirstRunBootstrap.class);

    @Inject
    DeploymentStateService deploymentStateService;

    @Inject
    FirstRunService firstRunService;

    @Inject
    OnpremPluginCatalogSeeder catalogSeeder;

    @ConfigProperty(name = "openerp.bootstrap.business-name")
    Optional<String> businessName;

    @ConfigProperty(name = "openerp.bootstrap.company-slug")
    Optional<String> companySlug;

    @ConfigProperty(name = "openerp.bootstrap.admin-email")
    Optional<String> adminEmail;

    @ConfigProperty(name = "openerp.bootstrap.admin-full-name", defaultValue = "Administrator")
    String adminFullName;

    @ConfigProperty(name = "openerp.bootstrap.admin-password-file")
    Optional<String> adminPasswordFile;

    @ConfigProperty(name = "openerp.bootstrap.secret")
    Optional<String> bootstrapSecret;

    @ConfigProperty(name = "openerp.bootstrap.secret-file")
    Optional<String> bootstrapSecretFile;

    @ConfigProperty(name = "openerp.bootstrap.setup-token-file")
    Optional<String> setupTokenFile;

    void onStart(@Observes StartupEvent event) {
        try {
            deploymentStateService.reconcile();
        } catch (RuntimeException e) {
            LOG.errorf(e, "DEPLOYMENT_MODE_RECONCILE_FAILED");
        }
        if (deploymentStateService.configuredMode() != DeploymentMode.SINGLE_COMPANY
                || deploymentStateService.firstRunCompleted()) {
            return;
        }
        // The bundle catalog must exist before provisioning installs the locked
        // defaults; otherwise Flyway's older plugin_versions rows win.
        try {
            catalogSeeder.ensureSeeded();
        } catch (RuntimeException e) {
            LOG.errorf(e, "FIRST_RUN_DEFERRED: PLUGIN_CATALOG_SEED_FAILED %s", e.getMessage());
            return;
        }
        armSetupToken();
        String name = businessName.orElse("");
        String email = adminEmail.orElse("");
        String passwordFile = adminPasswordFile.orElse("");
        if (isBlank(name) || isBlank(email) || isBlank(passwordFile)) {
            LOG.info("FIRST_RUN_DEFERRED: bootstrap company/admin inputs are not configured");
            return;
        }
        String secret = resolveSecret();
        if (isBlank(secret)) {
            LOG.warn("FIRST_RUN_DEFERRED: no bootstrap secret configured");
            return;
        }
        String password;
        try {
            password = Files.readString(Path.of(passwordFile), StandardCharsets.UTF_8).trim();
        } catch (Exception e) {
            LOG.warnf("FIRST_RUN_DEFERRED: cannot read admin password file: %s", e.getMessage());
            return;
        }
        if (password.isBlank()) {
            LOG.warn("FIRST_RUN_DEFERRED: admin password file is empty");
            return;
        }
        // BUG-320: fail with an explicit code instead of letting first-run throw
        // a generic validation error. Never log or rewrite the secret value.
        if (!FirstRunService.isPasswordPolicyCompliant(password)) {
            LOG.error("FIRST_RUN_BOOTSTRAP_PASSWORD_POLICY_INVALID: admin password file does not "
                    + "satisfy the policy (min 12, upper, lower, digit, special); first-run was not "
                    + "started. Rotate the password file deliberately and rerun.");
            return;
        }
        FirstRunRequest request = new FirstRunRequest();
        request.companyName = name;
        request.companySlug = companySlug.orElse("").isBlank() ? slugify(name) : companySlug.orElse("");
        request.adminEmail = email;
        request.adminFullName = isBlank(adminFullName) ? "Administrator" : adminFullName;
        request.adminPassword = password;
        try {
            firstRunService.firstRun(request, secret);
            LOG.info("FIRST_RUN_COMPLETED_BY_BOOTSTRAP");
        } catch (RuntimeException e) {
            String code = e instanceof com.vn9melody.openerp.core.api.ApiException api
                    ? api.getCode() : e.getClass().getSimpleName();
            LOG.errorf(e, "FIRST_RUN_BOOTSTRAP_FAILED code=%s; the setup API remains available", code);
        }
    }

    private void armSetupToken() {
        String file = setupTokenFile.orElse("");
        if (file.isBlank()) {
            return;
        }
        try {
            String token = Files.readString(Path.of(file), StandardCharsets.UTF_8).trim();
            if (!token.isBlank()) {
                deploymentStateService.armSetupToken(sha256Hex(token));
                LOG.info("SETUP_WIZARD_TOKEN_ARMED");
            }
        } catch (Exception e) {
            LOG.warnf("SETUP_WIZARD_TOKEN_ARM_FAILED: %s", e.getMessage());
        }
    }

    private String sha256Hex(String value) {
        try {
            java.security.MessageDigest digest = java.security.MessageDigest.getInstance("SHA-256");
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

    private String resolveSecret() {
        String secret = bootstrapSecret.orElse("");
        String secretFile = bootstrapSecretFile.orElse("");
        if (!isBlank(secret)) {
            return secret.trim();
        }
        if (!isBlank(secretFile)) {
            try {
                return Files.readString(Path.of(secretFile), StandardCharsets.UTF_8).trim();
            } catch (Exception e) {
                LOG.warnf("Cannot read bootstrap secret file: %s", e.getMessage());
            }
        }
        return null;
    }

    private static boolean isBlank(String value) {
        return value == null || value.isBlank();
    }

    static String slugify(String value) {
        String slug = String.valueOf(value).toLowerCase().trim()
                .replace('đ', 'd')
                .replaceAll("[^a-z0-9]+", "-")
                .replaceAll("^-+|-+$", "");
        if (slug.length() < 2) {
            slug = "openerp";
        }
        return slug.length() > 60 ? slug.substring(0, 60) : slug;
    }
}
