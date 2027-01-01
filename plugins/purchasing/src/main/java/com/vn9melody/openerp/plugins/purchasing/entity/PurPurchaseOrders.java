package com.vn9melody.openerp.plugins.purchasing.entity;

import com.fasterxml.jackson.databind.JsonNode;
import com.vn9melody.openerp.core.registry.RegisterEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

/** Purchasing entity PurPurchaseOrders -> pur_purchase_orders. Registered in Entity Registry (moduleKey="purchasing"). */
@Entity
@Table(name = "pur_purchase_orders")
@RegisterEntity(
    entityName = "PurPurchaseOrders",
    moduleKey = "purchasing",
    table = "pur_purchase_orders",
    schema = "public",
    repositorySignature = "com.vn9melody.openerp.plugins.purchasing.repository.PurPurchaseOrdersRepository",
    fields = {"id", "tenantId", "poCode", "poType", "blanketOrderId", "sourceRfqId", "supplierId", "branchId", "departmentId", "warehouseId", "buyerUserId", "currencyCode", "paymentTermCode", "prepaymentPct", "expectedDate", "subtotal", "taxTotal", "grandTotal", "currentRevision", "status", "incomingSyncId", "workflowInstanceId", "lastSentAt", "note", "isDemoData", "formId", "formVersion", "customFieldsData", "createdBy", "createdAt", "updatedBy", "updatedAt"}
)
public class PurPurchaseOrders {

    @Id
    @Column(name = "id", nullable = false)
    public UUID id;
    @Column(name = "tenant_id")
    public UUID tenantId;
    @Column(name = "po_code")
    public String poCode;
    @Column(name = "po_type")
    public String poType;
    @Column(name = "blanket_order_id")
    public UUID blanketOrderId;
    @Column(name = "source_rfq_id")
    public UUID sourceRfqId;
    @Column(name = "supplier_id")
    public UUID supplierId;
    @Column(name = "branch_id")
    public UUID branchId;
    @Column(name = "department_id")
    public UUID departmentId;
    @Column(name = "warehouse_id")
    public UUID warehouseId;
    @Column(name = "buyer_user_id")
    public UUID buyerUserId;
    @Column(name = "currency_code")
    public String currencyCode;
    @Column(name = "payment_term_code")
    public String paymentTermCode;
    @Column(name = "prepayment_pct")
    public BigDecimal prepaymentPct;
    @Column(name = "expected_date")
    public LocalDate expectedDate;
    @Column(name = "subtotal")
    public BigDecimal subtotal;
    @Column(name = "tax_total")
    public BigDecimal taxTotal;
    @Column(name = "grand_total")
    public BigDecimal grandTotal;
    @Column(name = "current_revision")
    public Integer currentRevision;
    @Column(name = "status")
    public String status;
    @Column(name = "incoming_sync_id")
    public UUID incomingSyncId;
    @Column(name = "workflow_instance_id")
    public UUID workflowInstanceId;
    @Column(name = "last_sent_at")
    public Instant lastSentAt;
    @Column(name = "note")
    public String note;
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

    public PurPurchaseOrders() {
    }
}
