package com.vn9melody.openerp.plugins.purchasing.entity;

import com.fasterxml.jackson.databind.JsonNode;
import com.vn9melody.openerp.core.registry.RegisterEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.UUID;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

/** Purchasing entity PurPurchaseReturns -> pur_purchase_returns. Registered in Entity Registry (moduleKey="purchasing"). */
@Entity
@Table(name = "pur_purchase_returns")
@RegisterEntity(
    entityName = "PurPurchaseReturns",
    moduleKey = "purchasing",
    table = "pur_purchase_returns",
    schema = "public",
    repositorySignature = "com.vn9melody.openerp.plugins.purchasing.repository.PurPurchaseReturnsRepository",
    fields = {"id", "tenantId", "returnCode", "poId", "grVoucherId", "supplierId", "returnSourceType", "returnReason", "status", "inventoryVoucherId", "debitNoteId", "isDemoData", "formId", "formVersion", "customFieldsData", "createdBy", "createdAt", "updatedBy", "updatedAt"}
)
public class PurPurchaseReturns {

    @Id
    @Column(name = "id", nullable = false)
    public UUID id;
    @Column(name = "tenant_id")
    public UUID tenantId;
    @Column(name = "return_code")
    public String returnCode;
    @Column(name = "po_id")
    public UUID poId;
    @Column(name = "gr_voucher_id")
    public UUID grVoucherId;
    @Column(name = "supplier_id")
    public UUID supplierId;
    @Column(name = "return_source_type")
    public String returnSourceType;
    @Column(name = "return_reason")
    public String returnReason;
    @Column(name = "status")
    public String status;
    @Column(name = "inventory_voucher_id")
    public UUID inventoryVoucherId;
    @Column(name = "debit_note_id")
    public UUID debitNoteId;
    @Column(name = "is_demo_data")
    public Boolean isDemoData;
    @Column(name = "form_id")
    public UUID formId;
    @Column(name = "form_version")
    public Integer formVersion;
    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "custom_fields_data")
    public JsonNode customFieldsData;
    @Column(name = "created_by")
    public UUID createdBy;
    @Column(name = "created_at")
    public Instant createdAt;
    @Column(name = "updated_by")
    public UUID updatedBy;
    @Column(name = "updated_at")
    public Instant updatedAt;

    public PurPurchaseReturns() {
    }
}
