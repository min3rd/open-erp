package com.vn9melody.openerp.plugins.crm.entity;

import com.vn9melody.openerp.core.registry.RegisterEntity;
import com.vn9melody.openerp.plugins.crm.enums.DuplicateField;
import com.vn9melody.openerp.plugins.crm.enums.DuplicateMode;
import com.vn9melody.openerp.plugins.crm.enums.DuplicateScope;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.lang.Boolean;
import java.time.Instant;
import java.util.UUID;

/** CRM entity CrmDuplicateRule -> crm_duplicate_rules. Registered in Entity Registry (moduleKey="crm"). */
@Entity
@Table(name = "crm_duplicate_rules")
@RegisterEntity(
    entityName = "CrmDuplicateRule",
    moduleKey = "crm",
    table = "crm_duplicate_rules",
    schema = "public",
    repositorySignature = "com.vn9melody.openerp.plugins.crm.repository.CrmDuplicateRuleRepository",
    fields = {"id", "tenantId", "fieldCode", "mode", "appliesTo", "isActive", "createdBy", "createdAt", "updatedBy", "updatedAt"}
)
public class CrmDuplicateRule {

    @Id
    @Column(name = "id", nullable = false)
    public UUID id;
    @Column(name = "tenant_id")
    public UUID tenantId;
    @Enumerated(EnumType.STRING)
    @Column(name = "field_code")
    public DuplicateField fieldCode;
    @Enumerated(EnumType.STRING)
    @Column(name = "mode")
    public DuplicateMode mode;
    @Enumerated(EnumType.STRING)
    @Column(name = "applies_to")
    public DuplicateScope appliesTo;
    @Column(name = "is_active")
    public Boolean isActive;
    @Column(name = "created_by")
    public UUID createdBy;
    @Column(name = "created_at")
    public Instant createdAt;
    @Column(name = "updated_by")
    public UUID updatedBy;
    @Column(name = "updated_at")
    public Instant updatedAt;

    public CrmDuplicateRule() {
    }
}
