package com.vn9melody.openerp.plugins.crm.entity;

import com.fasterxml.jackson.databind.JsonNode;
import com.vn9melody.openerp.core.registry.RegisterEntity;
import com.vn9melody.openerp.plugins.crm.enums.ReturnCondition;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.lang.Integer;
import java.lang.String;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

/** CRM entity CrmSalesReturnLine -> crm_sales_return_lines. Registered in Entity Registry (moduleKey="crm"). */
@Entity
@Table(name = "crm_sales_return_lines")
@RegisterEntity(
    entityName = "CrmSalesReturnLine",
    moduleKey = "crm",
    table = "crm_sales_return_lines",
    schema = "public",
    repositorySignature = "com.vn9melody.openerp.plugins.crm.repository.CrmSalesReturnLineRepository",
    fields = {"id", "tenantId", "rmaId", "orderLineId", "lineNo", "skuId", "uomCode", "qty", "unitPrice", "acceptedAmount", "restockingFee", "lotId", "serialNos", "condition", "createdBy", "createdAt", "updatedBy", "updatedAt"}
)
public class CrmSalesReturnLine {

    @Id
    @Column(name = "id", nullable = false)
    public UUID id;
    @Column(name = "tenant_id")
    public UUID tenantId;
    @Column(name = "rma_id")
    public UUID rmaId;
    @Column(name = "order_line_id")
    public UUID orderLineId;
    @Column(name = "line_no")
    public Integer lineNo;
    @Column(name = "sku_id")
    public UUID skuId;
    @Column(name = "uom_code")
    public String uomCode;
    @Column(name = "qty")
    public BigDecimal qty;
    @Column(name = "unit_price")
    public BigDecimal unitPrice;
    @Column(name = "accepted_amount")
    public BigDecimal acceptedAmount;
    @Column(name = "restocking_fee")
    public BigDecimal restockingFee;
    @Column(name = "lot_id")
    public UUID lotId;
    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "serial_nos")
    public JsonNode serialNos;
    @Enumerated(EnumType.STRING)
    @Column(name = "condition")
    public ReturnCondition condition;
    @Column(name = "created_by")
    public UUID createdBy;
    @Column(name = "created_at")
    public Instant createdAt;
    @Column(name = "updated_by")
    public UUID updatedBy;
    @Column(name = "updated_at")
    public Instant updatedAt;

    public CrmSalesReturnLine() {
    }
}
