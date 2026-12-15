package com.vn9melody.openerp.plugins.organization.entity;

import com.vn9melody.openerp.core.registry.RegisterEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.UUID;

/** Real framework entity for a tenant branch (ADR-S21-004 1.3 §14.1.4 step 3). */
@Entity
@Table(name = "plg_organization_branches")
@RegisterEntity(
    entityName = "OrgBranch",
    pluginId = "org-structure",
    table = "plg_organization_branches",
    schemaPattern = "^tenant_[0-9a-f]{8}_org-structure$",
    repositorySignature = "com.vn9melody.openerp.plugins.organization.repository.OrgBranchRepository",
    fields = {"id", "tenantId", "code", "name", "phone", "address", "isDefault", "status", "createdAt", "updatedAt"},
    publicFields = {"id", "code", "name", "phone", "address", "isDefault", "status", "createdAt"}
)
public class OrgBranch {

    @Id
    @Column(name = "id", nullable = false)
    public UUID id;

    @Column(name = "tenant_id", nullable = false)
    public UUID tenantId;

    @Column(name = "code", nullable = false)
    public String code;

    @Column(name = "name", nullable = false)
    public String name;

    @Column(name = "phone")
    public String phone;

    @Column(name = "address")
    public String address;

    @Column(name = "is_default", nullable = false)
    public boolean isDefault;

    @Column(name = "status", nullable = false)
    public String status;

    @Column(name = "created_at", nullable = false)
    public Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    public Instant updatedAt;

    public OrgBranch() {
    }
}
