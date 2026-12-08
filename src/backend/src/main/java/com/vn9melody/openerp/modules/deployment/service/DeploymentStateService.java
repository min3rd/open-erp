package com.vn9melody.openerp.modules.deployment.service;

import com.vn9melody.openerp.core.audit.AuditRecorder;
import com.vn9melody.openerp.core.enums.AuditResult;
import com.vn9melody.openerp.core.enums.DeploymentMode;
import com.vn9melody.openerp.core.enums.PlatformAction;
import com.vn9melody.openerp.core.enums.SetupState;
import com.vn9melody.openerp.core.enums.TenantPluginStatus;
import com.vn9melody.openerp.core.enums.TenantType;
import com.vn9melody.openerp.modules.deployment.dto.DeploymentContextData;
import com.vn9melody.openerp.modules.deployment.dto.SetupStatusData;
import com.vn9melody.openerp.modules.deployment.model.DeploymentSettings;
import com.vn9melody.openerp.modules.deployment.model.SupportSession;
import com.vn9melody.openerp.modules.iam.model.Tenant;
import com.vn9melody.openerp.modules.plugin.model.TenantPlugin;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import jakarta.persistence.EntityManager;
import jakarta.transaction.Transactional;
import java.time.Instant;
import java.util.Optional;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.eclipse.microprofile.config.inject.ConfigProperty;
import org.jboss.logging.Logger;

/**
 * Sprint 20 / BUG-316: authoritative deployment mode/state for on-premise.
 *
 * <p>The configured mode is authoritative for enforcement; the database row is
 * the durable state (first-run completion, company identity, bundle pin). A
 * fresh SINGLE_COMPANY database is reconciled at startup from the migration's
 * SAAS seed, but an already-installed SAAS database is never silently switched
 * (that would orphan tenants).</p>
 */
@ApplicationScoped
public class DeploymentStateService {

    private static final Logger LOG = Logger.getLogger(DeploymentStateService.class);

    @Inject
    EntityManager entityManager;

    @Inject
    AuditRecorder auditRecorder;

    @ConfigProperty(name = "openerp.deployment.mode", defaultValue = "SAAS")
    String configuredMode;

    @ConfigProperty(name = "openerp.bootstrap.app-version", defaultValue = "1.0.0")
    String appVersion;

    @ConfigProperty(name = "openerp.bootstrap.bundle-version", defaultValue = "1.0.0")
    String bundleVersion;

    @ConfigProperty(name = "openerp.bootstrap.bundle-digest")
    Optional<String> bundleDigest;

    @ConfigProperty(name = "openerp.tls.mode")
    Optional<String> tlsMode;

    @ConfigProperty(name = "openerp.tls.domain")
    Optional<String> tlsDomain;

    public DeploymentMode configuredMode() {
        return DeploymentMode.fromConfig(configuredMode);
    }

    @Transactional
    public boolean isSingleCompany() {
        DeploymentMode mode = configuredMode();
        if (mode == DeploymentMode.SINGLE_COMPANY) {
            return true;
        }
        DeploymentSettings settings = DeploymentSettings.current();
        return settings != null && settings.mode == DeploymentMode.SINGLE_COMPANY;
    }

    @Transactional
    public boolean firstRunCompleted() {
        DeploymentSettings settings = DeploymentSettings.current();
        return settings != null && settings.firstRunCompletedAt != null;
    }

    @Transactional
    public String companyName() {
        DeploymentSettings settings = DeploymentSettings.current();
        return settings != null && settings.companyName != null && !settings.companyName.isBlank()
                ? settings.companyName : "Open-ERP";
    }

    /**
     * Reconciles the migration seed with the configured mode. Safe to call on
     * every startup: it only changes a row that has never completed first-run.
     */
    @Transactional
    public void reconcile() {
        DeploymentMode mode = configuredMode();
        DeploymentSettings settings = findSettingsForUpdate();
        if (settings == null) {
            settings = new DeploymentSettings();
            settings.mode = mode;
            settings.installedAt = Instant.now();
            settings.persist();
            return;
        }
        if (mode == DeploymentMode.SINGLE_COMPANY && settings.mode != DeploymentMode.SINGLE_COMPANY) {
            if (settings.firstRunCompletedAt == null) {
                settings.mode = DeploymentMode.SINGLE_COMPANY;
                settings.updatedAt = Instant.now();
                LOG.infof("DEPLOYMENT_MODE_RECONCILED db=%s configured=%s", DeploymentMode.SAAS, mode);
            } else {
                LOG.errorf("DEPLOYMENT_MODE_CONFIG_MISMATCH db=%s configured=%s; keeping installed mode",
                        settings.mode, mode);
                return;
            }
        }
        if (settings.bundleVersion == null) {
            settings.bundleVersion = bundleVersion;
        }
        if (settings.appVersion == null) {
            settings.appVersion = appVersion;
        }
        String digest = bundleDigest.orElse("");
        if (settings.bundleDigest == null && !digest.isBlank()) {
            settings.bundleDigest = digest.startsWith("sha256:") ? digest : "sha256:" + digest;
        }
        settings.updatedAt = Instant.now();
    }

    @Transactional
    public SetupStatusData status() {
        DeploymentSettings settings = DeploymentSettings.current();
        boolean completed = settings != null && settings.firstRunCompletedAt != null;
        Tenant tenant = businessTenant();
        long total = 0;
        long active = 0;
        long failed = 0;
        if (tenant != null) {
            total = TenantPlugin.count("tenantId", tenant.id);
            active = TenantPlugin.count("tenantId = ?1 and status = ?2", tenant.id, TenantPluginStatus.ACTIVE);
            failed = TenantPlugin.count("tenantId = ?1 and (status = ?2 or status = ?3)", tenant.id,
                    TenantPluginStatus.INSTALL_FAILED, TenantPluginStatus.ROLLBACK_FAILED);
        }
        long pending = Math.max(0, total - active - failed);
        SupportSession session = SupportSession.findActive();
        String masked = settings != null ? maskEmail(settings.adminEmail) : null;
        String mode = (settings != null ? settings.mode : configuredMode()).name();
        SetupState state;
        if (!completed) {
            state = SetupState.NOT_INSTALLED;
        } else if (failed > 0) {
            state = SetupState.FAILED;
        } else if (total > 0 && active == total) {
            state = SetupState.READY;
        } else {
            state = SetupState.TENANT_READY;
        }
        return new SetupStatusData(
            mode,
            state.name(),
            completed,
            completed,
            settings != null ? settings.companyName : null,
            settings != null ? settings.companySlug : null,
            masked,
            settings != null ? settings.appVersion : appVersion,
            settings != null ? settings.bundleVersion : bundleVersion,
            settings != null ? settings.bundleDigest : bundleDigest.orElse(null),
            settings != null ? settings.schemaVersion : null,
            new SetupStatusData.PluginSummary(total, active, pending, failed),
            new SetupStatusData.SupportModeSummary(session != null, session != null ? session.expiresAt : null)
        );
    }

    @Transactional
    public DeploymentContextData context() {
        DeploymentSettings settings = DeploymentSettings.current();
        boolean single = isSingleCompany();
        boolean completed = settings != null && settings.firstRunCompletedAt != null;
        boolean support = SupportSession.findActive() != null;
        String company = settings != null && settings.companyName != null && !settings.companyName.isBlank()
                ? settings.companyName : "Open-ERP";
        return new DeploymentContextData(
            single ? DeploymentMode.SINGLE_COMPANY.name() : DeploymentMode.SAAS.name(),
            single,
            !single,
            !single,
            support,
            support,
            completed,
            company,
            "Open-ERP"
        );
    }

    /** Arms the one-time web-wizard setup token (SHA-256 hex) before first-run. */
    @Transactional
    public void armSetupToken(String tokenHash) {
        DeploymentSettings settings = findSettingsForUpdate();
        if (settings == null) {
            settings = new DeploymentSettings();
            settings.mode = configuredMode();
            settings.installedAt = Instant.now();
            settings.persist();
        }
        settings.setupTokenHash = tokenHash;
        settings.setupTokenIssuedAt = Instant.now();
        settings.updatedAt = Instant.now();
    }

    @Transactional
    public void markFirstRunCompleted(String companyName, String companySlug, String adminEmail,
                                      String schemaVersion, String bundleDigestValue) {
        DeploymentSettings settings = findSettingsForUpdate();
        if (settings == null) {
            settings = new DeploymentSettings();
            settings.mode = DeploymentMode.SINGLE_COMPANY;
            settings.persist();
        }
        settings.mode = DeploymentMode.SINGLE_COMPANY;
        settings.companyName = companyName;
        settings.companySlug = companySlug;
        settings.adminEmail = adminEmail != null ? adminEmail.toLowerCase().trim() : null;
        settings.firstRunCompletedAt = Instant.now();
        settings.setupTokenHash = null;
        settings.setupTokenIssuedAt = null;
        settings.schemaVersion = schemaVersion;
        settings.bundleVersion = bundleVersion;
        if (bundleDigestValue != null && !bundleDigestValue.isBlank()) {
            settings.bundleDigest = bundleDigestValue.startsWith("sha256:")
                    ? bundleDigestValue : "sha256:" + bundleDigestValue;
        }
        settings.updatedAt = Instant.now();
    }

    @Transactional
    public Tenant businessTenant() {
        return Tenant.find("type = ?1 order by createdAt asc", TenantType.BUSINESS).firstResult();
    }

    public DeploymentSettings findSettingsForUpdate() {
        return entityManager.find(DeploymentSettings.class, DeploymentSettings.SINGLETON_ID,
                jakarta.persistence.LockModeType.PESSIMISTIC_WRITE);
    }

    private String maskEmail(String email) {
        if (email == null || email.isBlank()) {
            return null;
        }
        int at = email.indexOf('@');
        if (at <= 0) {
            return "***";
        }
        return email.charAt(0) + "***" + email.substring(at);
    }

    /**
     * Audit helper for deployment lifecycle events that have no tenant scope.
     * The audit writer requires a concrete actor; the installed tenant admin is
     * the accountable actor for first-run/mode events when no platform admin
     * exists yet.
     */
    public void audit(PlatformAction action, Map<String, Object> details) {
        audit(action, details, AuditResult.SUCCESS);
    }

    /** DENIED events commit in their own transaction before the business 4xx rolls back. */
    public void auditDenied(PlatformAction action, Map<String, Object> details) {
        audit(action, details, AuditResult.DENIED);
    }

    private void audit(PlatformAction action, Map<String, Object> details, AuditResult result) {
        try {
            // BUG-323: before first-run there is no tenant admin. Use the seeded
            // platform system actor instead of skipping the denial record.
            UUID actor = firstTenantAdmin();
            if (actor == null) {
                actor = AuditRecorder.SYSTEM_ACTOR_ID;
            }
            auditRecorder.record(new AuditRecorder.AuditEvent(
                null, actor, action.name(), "DEPLOYMENT", null, result, details, null));
        } catch (RuntimeException e) {
            // Auditing must never block first-run/mode enforcement; log and go on.
            LOG.warnf("DEPLOYMENT_AUDIT_FAILED action=%s %s", action.name(), e.getMessage());
        }
    }

    private UUID firstTenantAdmin() {
        try {
            List<?> rows = entityManager.createNativeQuery("""
                    select user_id from user_tenants
                    order by case when role in ('TENANT_ADMIN','ADMIN','OWNER') then 0 else 1 end,
                             joined_at asc
                    limit 1
                    """).getResultList();
            return rows.isEmpty() || rows.get(0) == null ? null : UUID.fromString(rows.get(0).toString());
        } catch (RuntimeException e) {
            return null;
        }
    }
}
