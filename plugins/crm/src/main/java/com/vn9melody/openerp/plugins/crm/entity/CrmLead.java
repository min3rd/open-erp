package com.vn9melody.openerp.plugins.crm.entity;

import com.fasterxml.jackson.databind.JsonNode;
import com.vn9melody.openerp.core.registry.RegisterEntity;
import com.vn9melody.openerp.plugins.crm.enums.LeadStatus;
import com.vn9melody.openerp.plugins.crm.enums.ReferrerType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.lang.String;
import java.time.Instant;
import java.util.UUID;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

/** CRM entity CrmLead -> crm_leads. Registered in Entity Registry (moduleKey="crm"). */
@Entity
@Table(name = "crm_leads")
@RegisterEntity(
    entityName = "CrmLead",
    moduleKey = "crm",
    table = "crm_leads",
    schema = "public",
    repositorySignature = "com.vn9melody.openerp.plugins.crm.repository.CrmLeadRepository",
    fields = {"id", "tenantId", "leadCode", "name", "companyName", "taxCode", "phone", "phoneNormalized", "email", "emailNormalized", "sourceCode", "industryCode", "referrerType", "referrerEmployeeId", "referrerAccountId", "referrerName", "referrerPhone", "referrerNote", "ownerEmployeeId", "branchId", "teamId", "status", "firstContactAt", "slaDeadlineAt", "reclaimAt", "lostReasonCode", "convertedAccountId", "convertedContactId", "convertedOpportunityId", "convertedAt", "customFieldsData", "formVersion", "archivedAt", "createdBy", "createdAt", "updatedBy", "updatedAt"}
)
public class CrmLead {

    @Id
    @Column(name = "id", nullable = false)
    public UUID id;
    @Column(name = "tenant_id")
    public UUID tenantId;
    @Column(name = "lead_code")
    public String leadCode;
    @Column(name = "name")
    public String name;
    @Column(name = "company_name")
    public String companyName;
    @Column(name = "tax_code")
    public String taxCode;
    @Column(name = "phone")
    public String phone;
    @Column(name = "phone_normalized")
    public String phoneNormalized;
    @Column(name = "email")
    public String email;
    @Column(name = "email_normalized")
    public String emailNormalized;
    @Column(name = "source_code")
    public String sourceCode;
    @Column(name = "industry_code")
    public String industryCode;
    @Enumerated(EnumType.STRING)
    @Column(name = "referrer_type")
    public ReferrerType referrerType;
    @Column(name = "referrer_employee_id")
    public UUID referrerEmployeeId;
    @Column(name = "referrer_account_id")
    public UUID referrerAccountId;
    @Column(name = "referrer_name")
    public String referrerName;
    @Column(name = "referrer_phone")
    public String referrerPhone;
    @Column(name = "referrer_note")
    public String referrerNote;
    @Column(name = "owner_employee_id")
    public UUID ownerEmployeeId;
    @Column(name = "branch_id")
    public UUID branchId;
    @Column(name = "team_id")
    public UUID teamId;
    @Enumerated(EnumType.STRING)
    @Column(name = "status")
    public LeadStatus status;
    @Column(name = "first_contact_at")
    public Instant firstContactAt;
    @Column(name = "sla_deadline_at")
    public Instant slaDeadlineAt;
    @Column(name = "reclaim_at")
    public Instant reclaimAt;
    @Column(name = "lost_reason_code")
    public String lostReasonCode;
    @Column(name = "converted_account_id")
    public UUID convertedAccountId;
    @Column(name = "converted_contact_id")
    public UUID convertedContactId;
    @Column(name = "converted_opportunity_id")
    public UUID convertedOpportunityId;
    @Column(name = "converted_at")
    public Instant convertedAt;
    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "custom_fields_data")
    public JsonNode customFieldsData;
    @Column(name = "form_version")
    public String formVersion;
    @Column(name = "archived_at")
    public Instant archivedAt;
    @Column(name = "created_by")
    public UUID createdBy;
    @Column(name = "created_at")
    public Instant createdAt;
    @Column(name = "updated_by")
    public UUID updatedBy;
    @Column(name = "updated_at")
    public Instant updatedAt;

    public CrmLead() {
    }
}
