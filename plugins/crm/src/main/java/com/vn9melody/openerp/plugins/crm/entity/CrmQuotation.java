package com.vn9melody.openerp.plugins.crm.entity;

import com.fasterxml.jackson.databind.JsonNode;
import com.vn9melody.openerp.core.registry.RegisterEntity;
import com.vn9melody.openerp.plugins.crm.enums.QuotationSourceType;
import com.vn9melody.openerp.plugins.crm.enums.QuotationStatus;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.lang.String;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

/** CRM entity CrmQuotation -> crm_quotations. Registered in Entity Registry (moduleKey="crm"). */
@Entity
@Table(name = "crm_quotations")
@RegisterEntity(
    entityName = "CrmQuotation",
    moduleKey = "crm",
    table = "crm_quotations",
    schema = "public",
    repositorySignature = "com.vn9melody.openerp.plugins.crm.repository.CrmQuotationRepository",
    fields = {"id", "tenantId", "quotationNo", "accountId", "opportunityId", "contactId", "priceListId", "currencyCode", "status", "currentVersionId", "validUntil", "subtotal", "discountTotal", "taxTotal", "grandTotal", "ownerEmployeeId", "branchId", "teamId", "sourceType", "sourceRefId", "customFieldsData", "formVersion", "archivedAt", "createdBy", "createdAt", "updatedBy", "updatedAt"}
)
public class CrmQuotation {

    @Id
    @Column(name = "id", nullable = false)
    public UUID id;
    @Column(name = "tenant_id")
    public UUID tenantId;
    @Column(name = "quotation_no")
    public String quotationNo;
    @Column(name = "account_id")
    public UUID accountId;
    @Column(name = "opportunity_id")
    public UUID opportunityId;
    @Column(name = "contact_id")
    public UUID contactId;
    @Column(name = "price_list_id")
    public UUID priceListId;
    @Column(name = "currency_code")
    public String currencyCode;
    @Enumerated(EnumType.STRING)
    @Column(name = "status")
    public QuotationStatus status;
    @Column(name = "current_version_id")
    public UUID currentVersionId;
    @Column(name = "valid_until")
    public LocalDate validUntil;
    @Column(name = "subtotal")
    public BigDecimal subtotal;
    @Column(name = "discount_total")
    public BigDecimal discountTotal;
    @Column(name = "tax_total")
    public BigDecimal taxTotal;
    @Column(name = "grand_total")
    public BigDecimal grandTotal;
    @Column(name = "owner_employee_id")
    public UUID ownerEmployeeId;
    @Column(name = "branch_id")
    public UUID branchId;
    @Column(name = "team_id")
    public UUID teamId;
    @Enumerated(EnumType.STRING)
    @Column(name = "source_type")
    public QuotationSourceType sourceType;
    @Column(name = "source_ref_id")
    public UUID sourceRefId;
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

    public CrmQuotation() {
    }
}
