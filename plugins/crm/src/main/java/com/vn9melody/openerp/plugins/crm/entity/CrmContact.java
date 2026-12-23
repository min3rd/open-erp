package com.vn9melody.openerp.plugins.crm.entity;

import com.fasterxml.jackson.databind.JsonNode;
import com.vn9melody.openerp.core.registry.RegisterEntity;
import com.vn9melody.openerp.plugins.crm.enums.ContactRole;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.lang.Boolean;
import java.lang.String;
import java.time.Instant;
import java.util.UUID;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

/** CRM entity CrmContact -> crm_contacts. Registered in Entity Registry (moduleKey="crm"). */
@Entity
@Table(name = "crm_contacts")
@RegisterEntity(
    entityName = "CrmContact",
    moduleKey = "crm",
    table = "crm_contacts",
    schema = "public",
    repositorySignature = "com.vn9melody.openerp.plugins.crm.repository.CrmContactRepository",
    fields = {"id", "tenantId", "accountId", "fullName", "title", "email", "phone", "role", "isPrimary", "isActive", "customFieldsData", "formVersion", "createdBy", "createdAt", "updatedBy", "updatedAt"}
)
public class CrmContact {

    @Id
    @Column(name = "id", nullable = false)
    public UUID id;
    @Column(name = "tenant_id")
    public UUID tenantId;
    @Column(name = "account_id")
    public UUID accountId;
    @Column(name = "full_name")
    public String fullName;
    @Column(name = "title")
    public String title;
    @Column(name = "email")
    public String email;
    @Column(name = "phone")
    public String phone;
    @Enumerated(EnumType.STRING)
    @Column(name = "role")
    public ContactRole role;
    @Column(name = "is_primary")
    public Boolean isPrimary;
    @Column(name = "is_active")
    public Boolean isActive;
    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "custom_fields_data")
    public JsonNode customFieldsData;
    @Column(name = "form_version")
    public String formVersion;
    @Column(name = "created_by")
    public UUID createdBy;
    @Column(name = "created_at")
    public Instant createdAt;
    @Column(name = "updated_by")
    public UUID updatedBy;
    @Column(name = "updated_at")
    public Instant updatedAt;

    public CrmContact() {
    }
}
