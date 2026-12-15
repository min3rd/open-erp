package com.vn9melody.openerp.plugins.organization.entity;

import com.vn9melody.openerp.core.registry.RegisterEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

/** Real framework entity for branch-level access grant. */
@Entity
@Table(name = "plg_organization_branch_access")
@RegisterEntity(
    entityName = "OrgBranchAccess",
    pluginId = "org-structure",
    table = "plg_organization_branch_access",
    schemaPattern = "^tenant_[0-9a-f]{8}_org-structure$",
    repositorySignature = "com.vn9melody.openerp.plugins.organization.repository.OrgBranchAccessRepository",
    fields = {"id", "tenantId", "userId", "branchId", "isPrimary", "canManage", "assignedAt", "validFrom", "validTo", "status"},
    publicFields = {"id", "userId", "branchId", "isPrimary", "canManage", "assignedAt", "validFrom", "validTo", "status"}
)
public class OrgBranchAccess {

    @Id
    @Column(name = "id", nullable = false)
    public UUID id;

    @Column(name = "tenant_id", nullable = false)
    public UUID tenantId;

    @Column(name = "user_id", nullable = false)
    public UUID userId;

    @Column(name = "branch_id", nullable = false)
    public UUID branchId;

    @Column(name = "is_primary", nullable = false)
    public boolean isPrimary;

    @Column(name = "can_manage", nullable = false)
    public boolean canManage;

    @Column(name = "assigned_at", nullable = false)
    public Instant assignedAt;

    @Column(name = "valid_from", nullable = false)
    public LocalDate validFrom;

    @Column(name = "valid_to")
    public LocalDate validTo;

    @Column(name = "status", nullable = false)
    public String status;

    public OrgBranchAccess() {
    }
}
