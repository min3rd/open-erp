package com.vn9melody.openerp.plugins.crm.entity;

import com.fasterxml.jackson.databind.JsonNode;
import com.vn9melody.openerp.core.registry.RegisterEntity;
import com.vn9melody.openerp.plugins.crm.enums.RmaMethod;
import com.vn9melody.openerp.plugins.crm.enums.RmaStatus;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.lang.String;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

/** CRM entity CrmSalesReturn -> crm_sales_returns. Registered in Entity Registry (moduleKey="crm"). */
@Entity
@Table(name = "crm_sales_returns")
@RegisterEntity(
    entityName = "CrmSalesReturn",
    moduleKey = "crm",
    table = "crm_sales_returns",
    schema = "public",
    repositorySignature = "com.vn9melody.openerp.plugins.crm.repository.CrmSalesReturnRepository",
    fields = {"id", "tenantId", "rmaNo", "orderId", "accountId", "status", "method", "reasonCode", "reasonNote", "requestedBy", "approvedBy", "approvedAt", "inventoryVoucherId", "inventoryVoucherNo", "stockReceivedAt", "restockingFee", "acceptedReturnAmount", "currencyCode", "exchangeOrderId", "customFieldsData", "formVersion", "idempotencyKey", "archivedAt", "createdBy", "createdAt", "updatedBy", "updatedAt"}
)
public class CrmSalesReturn {

    @Id
    @Column(name = "id", nullable = false)
    public UUID id;
    @Column(name = "tenant_id")
    public UUID tenantId;
    @Column(name = "rma_no")
    public String rmaNo;
    @Column(name = "order_id")
    public UUID orderId;
    @Column(name = "account_id")
    public UUID accountId;
    @Enumerated(EnumType.STRING)
    @Column(name = "status")
    public RmaStatus status;
    @Enumerated(EnumType.STRING)
    @Column(name = "method")
    public RmaMethod method;
    @Column(name = "reason_code")
    public String reasonCode;
    @Column(name = "reason_note")
    public String reasonNote;
    @Column(name = "requested_by")
    public UUID requestedBy;
    @Column(name = "approved_by")
    public UUID approvedBy;
    @Column(name = "approved_at")
    public Instant approvedAt;
    @Column(name = "inventory_voucher_id")
    public UUID inventoryVoucherId;
    @Column(name = "inventory_voucher_no")
    public String inventoryVoucherNo;
    @Column(name = "stock_received_at")
    public Instant stockReceivedAt;
    @Column(name = "restocking_fee")
    public BigDecimal restockingFee;
    @Column(name = "accepted_return_amount")
    public BigDecimal acceptedReturnAmount;
    @Column(name = "currency_code")
    public String currencyCode;
    @Column(name = "exchange_order_id")
    public UUID exchangeOrderId;
    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "custom_fields_data")
    public JsonNode customFieldsData;
    @Column(name = "form_version")
    public String formVersion;
    @Column(name = "idempotency_key")
    public String idempotencyKey;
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

    public CrmSalesReturn() {
    }
}
