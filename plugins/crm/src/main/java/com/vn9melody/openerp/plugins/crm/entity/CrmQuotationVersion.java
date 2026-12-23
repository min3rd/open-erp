package com.vn9melody.openerp.plugins.crm.entity;

import com.vn9melody.openerp.core.registry.RegisterEntity;
import com.vn9melody.openerp.plugins.crm.enums.QuotationStatus;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.lang.Boolean;
import java.lang.Integer;
import java.lang.String;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

/** CRM entity CrmQuotationVersion -> crm_quotation_versions. Registered in Entity Registry (moduleKey="crm"). */
@Entity
@Table(name = "crm_quotation_versions")
@RegisterEntity(
    entityName = "CrmQuotationVersion",
    moduleKey = "crm",
    table = "crm_quotation_versions",
    schema = "public",
    repositorySignature = "com.vn9melody.openerp.plugins.crm.repository.CrmQuotationVersionRepository",
    fields = {"id", "tenantId", "quotationId", "versionNo", "status", "subtotal", "discountTotal", "taxTotal", "grandTotal", "currencyCode", "validUntil", "revisionReason", "isCurrent", "approvedAt", "approvedBy", "createdBy", "createdAt"}
)
public class CrmQuotationVersion {

    @Id
    @Column(name = "id", nullable = false)
    public UUID id;
    @Column(name = "tenant_id")
    public UUID tenantId;
    @Column(name = "quotation_id")
    public UUID quotationId;
    @Column(name = "version_no")
    public Integer versionNo;
    @Enumerated(EnumType.STRING)
    @Column(name = "status")
    public QuotationStatus status;
    @Column(name = "subtotal")
    public BigDecimal subtotal;
    @Column(name = "discount_total")
    public BigDecimal discountTotal;
    @Column(name = "tax_total")
    public BigDecimal taxTotal;
    @Column(name = "grand_total")
    public BigDecimal grandTotal;
    @Column(name = "currency_code")
    public String currencyCode;
    @Column(name = "valid_until")
    public LocalDate validUntil;
    @Column(name = "revision_reason")
    public String revisionReason;
    @Column(name = "is_current")
    public Boolean isCurrent;
    @Column(name = "approved_at")
    public Instant approvedAt;
    @Column(name = "approved_by")
    public UUID approvedBy;
    @Column(name = "created_by")
    public UUID createdBy;
    @Column(name = "created_at")
    public Instant createdAt;

    public CrmQuotationVersion() {
    }
}
