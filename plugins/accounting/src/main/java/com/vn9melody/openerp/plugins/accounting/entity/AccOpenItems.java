package com.vn9melody.openerp.plugins.accounting.entity;

import com.vn9melody.openerp.core.registry.RegisterEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

/** Accounting entity AccOpenItems -> acc_open_items. Registered in Entity Registry (moduleKey="accounting"). */
@Entity
@Table(name = "acc_open_items")
@RegisterEntity(
    entityName = "AccOpenItems",
    moduleKey = "accounting",
    table = "acc_open_items",
    schema = "public",
    repositorySignature = "com.vn9melody.openerp.plugins.accounting.repository.AccOpenItemsRepository",
    fields = {"id", "tenantId", "itemType", "sourceModule", "sourceDocId", "sourceDocCode", "partnerType", "partnerId", "partnerName", "partnerTaxCode", "isRelatedParty", "isIntercompany", "currencyCode", "fxRate", "originalAmount", "openAmount", "issueDate", "dueDate", "status", "isDemoData", "createdAt"}
)
public class AccOpenItems {

    @Id
    @Column(name = "id", nullable = false)
    public UUID id;
    @Column(name = "tenant_id")
    public UUID tenantId;
    @Column(name = "item_type")
    public String itemType;
    @Column(name = "source_module")
    public String sourceModule;
    @Column(name = "source_doc_id")
    public UUID sourceDocId;
    @Column(name = "source_doc_code")
    public String sourceDocCode;
    @Column(name = "partner_type")
    public String partnerType;
    @Column(name = "partner_id")
    public UUID partnerId;
    @Column(name = "partner_name")
    public String partnerName;
    @Column(name = "partner_tax_code")
    public String partnerTaxCode;
    @Column(name = "is_related_party")
    public Boolean isRelatedParty;
    @Column(name = "is_intercompany")
    public Boolean isIntercompany;
    @Column(name = "currency_code")
    public String currencyCode;
    @Column(name = "fx_rate")
    public BigDecimal fxRate;
    @Column(name = "original_amount")
    public BigDecimal originalAmount;
    @Column(name = "open_amount")
    public BigDecimal openAmount;
    @Column(name = "issue_date")
    public LocalDate issueDate;
    @Column(name = "due_date")
    public LocalDate dueDate;
    @Column(name = "status")
    public String status;
    @Column(name = "is_demo_data")
    public Boolean isDemoData;
    @Column(name = "created_at")
    public Instant createdAt;

    public AccOpenItems() {
    }
}
