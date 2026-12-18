package com.vn9melody.openerp.core.module;

import com.vn9melody.openerp.core.registry.RegisterEntity;
import io.quarkus.hibernate.orm.panache.PanacheEntityBase;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.Version;
import java.time.Instant;
import java.util.UUID;

/**
 * Per-tenant module enablement row ({@code tenant_modules}, DES-DB-S22-001
 * §6 / ADR-S22-005 D-041). Lives in the unified {@code public} schema and is
 * protected by tenant RLS; reads/writes always run inside a tenant GUC
 * transaction (request transaction or {@code TenantGucTransaction}).
 */
@Entity
@Table(name = "tenant_modules")
@RegisterEntity(
        entityName = "TenantModule",
        moduleKey = "core",
        table = "tenant_modules",
        publicFields = {
                "id", "tenant_id", "module_key", "status", "source",
                "enabled_at", "disabled_at", "enabled_by", "disabled_by",
                "row_version", "created_at", "updated_at"
        })
public class TenantModule extends PanacheEntityBase {

    @Id
    @GeneratedValue
    @Column(name = "id", nullable = false)
    public UUID id;

    @Column(name = "tenant_id", nullable = false)
    public UUID tenantId;

    @Column(name = "module_key", nullable = false, length = 100)
    public String moduleKey;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 16)
    public TenantModuleStatus status = TenantModuleStatus.INACTIVE;

    @Enumerated(EnumType.STRING)
    @Column(name = "source", nullable = false, length = 24)
    public ModuleSource source = ModuleSource.DEFAULT;

    @Column(name = "enabled_at")
    public Instant enabledAt;

    @Column(name = "disabled_at")
    public Instant disabledAt;

    @Column(name = "enabled_by")
    public UUID enabledBy;

    @Column(name = "disabled_by")
    public UUID disabledBy;

    /** Optimistic version incremented by Hibernate on every state change. */
    @Version
    @Column(name = "row_version", nullable = false)
    public int rowVersion;

    @Column(name = "created_at", nullable = false, updatable = false)
    public Instant createdAt = Instant.now();

    @Column(name = "updated_at", nullable = false)
    public Instant updatedAt = Instant.now();
}
