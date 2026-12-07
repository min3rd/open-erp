package com.vn9melody.openerp.core.datasource;

import com.vn9melody.openerp.core.enums.TenantDatabaseStatus;
import com.vn9melody.openerp.core.enums.TenantDatabaseTier;
import io.quarkus.hibernate.orm.panache.PanacheEntityBase;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.UUID;

/**
 * Platform-global registry of tenant datasource tiers (Sprint 19 / FEAT-56).
 * Deliberately does not extend {@code TenantBaseEntity}: platform operators
 * must resolve every tenant before a tenant GUC exists.
 */
@Entity
@Table(name = "tenant_database_registry")
public class TenantDatabaseRegistry extends PanacheEntityBase {

    @Id
    @GeneratedValue
    @Column(name = "id", nullable = false)
    public UUID id;

    @Column(name = "tenant_id", nullable = false, updatable = false)
    public UUID tenantId;

    @Enumerated(EnumType.STRING)
    @Column(name = "tier", nullable = false, length = 16)
    public TenantDatabaseTier tier = TenantDatabaseTier.SHARED;

    @Column(name = "jdbc_url", columnDefinition = "text")
    public String jdbcUrl;

    @Column(name = "username_secret_ref", length = 255)
    public String usernameSecretRef;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 16)
    public TenantDatabaseStatus status = TenantDatabaseStatus.ACTIVE;

    @Column(name = "created_at")
    public Instant createdAt = Instant.now();

    @Column(name = "updated_at")
    public Instant updatedAt = Instant.now();

    public static TenantDatabaseRegistry finderByTenant(UUID tenantId) {
        return find("tenantId", tenantId).firstResult();
    }
}
