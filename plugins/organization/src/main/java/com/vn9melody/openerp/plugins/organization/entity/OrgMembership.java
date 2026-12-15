package com.vn9melody.openerp.plugins.organization.entity;

import com.vn9melody.openerp.core.registry.RegisterEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

/** Real framework entity for a user's branch/department membership. */
@Entity
@Table(name = "plg_organization_memberships")
@RegisterEntity(
    entityName = "OrgMembership",
    pluginId = "org-structure",
    table = "plg_organization_memberships",
    schemaPattern = "^tenant_[0-9a-f]{8}_org-structure$",
    repositorySignature = "com.vn9melody.openerp.plugins.organization.repository.OrgMembershipRepository",
    fields = {"id", "tenantId", "userId", "branchId", "departmentId", "directManagerUserId", "isPrimary", "joinedAt", "validFrom", "validTo", "status", "createdAt", "updatedAt"},
    publicFields = {"id", "userId", "branchId", "departmentId", "directManagerUserId", "isPrimary", "joinedAt", "validFrom", "validTo", "status"}
)
public class OrgMembership {

    @Id
    @Column(name = "id", nullable = false)
    public UUID id;

    @Column(name = "tenant_id", nullable = false)
    public UUID tenantId;

    @Column(name = "user_id", nullable = false)
    public UUID userId;

    @Column(name = "branch_id", nullable = false)
    public UUID branchId;

    @Column(name = "department_id", nullable = false)
    public UUID departmentId;

    @Column(name = "direct_manager_user_id")
    public UUID directManagerUserId;

    @Column(name = "is_primary", nullable = false)
    public boolean isPrimary;

    @Column(name = "joined_at", nullable = false)
    public Instant joinedAt;

    @Column(name = "valid_from", nullable = false)
    public LocalDate validFrom;

    @Column(name = "valid_to")
    public LocalDate validTo;

    @Column(name = "status", nullable = false)
    public String status;

    @Column(name = "created_at", nullable = false)
    public Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    public Instant updatedAt;

    public OrgMembership() {
    }
}
