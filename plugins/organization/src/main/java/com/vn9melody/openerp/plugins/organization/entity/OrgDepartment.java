package com.vn9melody.openerp.plugins.organization.entity;

import com.vn9melody.openerp.core.registry.RegisterEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.UUID;

/** Real framework entity for a tenant department. */
@Entity
@Table(name = "plg_organization_departments")
@RegisterEntity(
    entityName = "OrgDepartment",
    pluginId = "org-structure",
    table = "plg_organization_departments",
    schemaPattern = "^tenant_[0-9a-f]{8}_org-structure$",
    repositorySignature = "com.vn9melody.openerp.plugins.organization.repository.OrgDepartmentRepository",
    fields = {"id", "tenantId", "branchId", "parentId", "code", "name", "managerUserId", "status", "createdAt", "updatedAt"},
    publicFields = {"id", "branchId", "parentId", "code", "name", "managerUserId", "status", "createdAt"}
)
public class OrgDepartment {

    @Id
    @Column(name = "id", nullable = false)
    public UUID id;

    @Column(name = "tenant_id", nullable = false)
    public UUID tenantId;

    @Column(name = "branch_id", nullable = false)
    public UUID branchId;

    @Column(name = "parent_id")
    public UUID parentId;

    @Column(name = "code", nullable = false)
    public String code;

    @Column(name = "name", nullable = false)
    public String name;

    @Column(name = "manager_user_id")
    public UUID managerUserId;

    @Column(name = "status", nullable = false)
    public String status;

    @Column(name = "created_at", nullable = false)
    public Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    public Instant updatedAt;

    public OrgDepartment() {
    }
}
