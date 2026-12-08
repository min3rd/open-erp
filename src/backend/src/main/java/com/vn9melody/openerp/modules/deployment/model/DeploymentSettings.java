package com.vn9melody.openerp.modules.deployment.model;

import com.vn9melody.openerp.core.enums.DeploymentMode;
import io.quarkus.hibernate.orm.panache.PanacheEntityBase;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;

/**
 * Singleton deployment state (DES-DB-S20-001 §3.1). Global table: it carries no
 * tenant data and therefore is not part of the RLS loop.
 */
@Entity
@Table(name = "deployment_settings")
public class DeploymentSettings extends PanacheEntityBase {

    public static final short SINGLETON_ID = 1;

    @Id
    @Column(name = "id", nullable = false)
    public Short id = SINGLETON_ID;

    @Enumerated(EnumType.STRING)
    @Column(name = "mode", nullable = false, length = 20)
    public DeploymentMode mode = DeploymentMode.SAAS;

    @Column(name = "company_name", length = 200)
    public String companyName;

    @Column(name = "company_slug", length = 80)
    public String companySlug;

    @Column(name = "admin_email", length = 320)
    public String adminEmail;

    @Column(name = "installed_at")
    public Instant installedAt;

    @Column(name = "first_run_completed_at")
    public Instant firstRunCompletedAt;

    @Column(name = "schema_version", length = 32)
    public String schemaVersion;

    @Column(name = "app_version", length = 32)
    public String appVersion;

    @Column(name = "bundle_version", length = 64)
    public String bundleVersion;

    @Column(name = "bundle_digest", length = 80)
    public String bundleDigest;

    @Column(name = "setup_token_hash", length = 128)
    public String setupTokenHash;

    @Column(name = "setup_token_issued_at")
    public Instant setupTokenIssuedAt;

    @Column(name = "created_at", nullable = false)
    public Instant createdAt = Instant.now();

    @Column(name = "updated_at", nullable = false)
    public Instant updatedAt = Instant.now();

    public static DeploymentSettings current() {
        return findById(SINGLETON_ID);
    }
}
