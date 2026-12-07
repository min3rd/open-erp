package com.vn9melody.openerp.core.persistence;

import io.quarkus.hibernate.orm.panache.PanacheEntityBase;
import jakarta.persistence.Column;
import jakarta.persistence.MappedSuperclass;
import jakarta.persistence.PrePersist;
import java.util.UUID;

/**
 * Base class for tenant-scoped entities (ADR-S19-001 / DES-DB-S19-001).
 *
 * <p>Every entity mapped to a table with a non-null {@code tenant_id} must
 * extend this class. Platform-global entities (for example {@code tenants},
 * {@code users}, plugin catalog metadata) must not extend it. Entities whose
 * table is tenant-scoped but supports shared/system rows ({@code tenant_id}
 * nullable, e.g. {@code roles}) extend the class and override
 * {@link #allowsNullTenantId()}.</p>
 *
 * <p>The field is intentionally public to match the existing Panache style;
 * typed getters/setters remain available for new code and reflection-based
 * tooling.</p>
 */
@MappedSuperclass
public abstract class TenantBaseEntity extends PanacheEntityBase {

    @Column(name = "tenant_id", nullable = false, updatable = false)
    public UUID tenantId;

    @PrePersist
    void requireTenantId() {
        if (tenantId == null && !allowsNullTenantId()) {
            throw new IllegalStateException(
                "tenant_id is required for tenant-scoped entity " + getClass().getSimpleName());
        }
    }

    /**
     * Tenant-scoped tables with shared/system rows (for example global role
     * templates) override this to permit {@code tenant_id IS NULL}. Such rows
     * are read-only for tenant sessions through the RLS policy.
     */
    protected boolean allowsNullTenantId() {
        return false;
    }

    public UUID getTenantId() {
        return tenantId;
    }

    public void setTenantId(UUID tenantId) {
        this.tenantId = tenantId;
    }
}
