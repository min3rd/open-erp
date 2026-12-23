package com.vn9melody.openerp.plugins.crm.entity;

import com.fasterxml.jackson.databind.JsonNode;
import com.vn9melody.openerp.core.registry.RegisterEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.lang.Integer;
import java.lang.String;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

/** CRM entity CrmSalesOrderLine -> crm_sales_order_lines. Registered in Entity Registry (moduleKey="crm"). */
@Entity
@Table(name = "crm_sales_order_lines")
@RegisterEntity(
    entityName = "CrmSalesOrderLine",
    moduleKey = "crm",
    table = "crm_sales_order_lines",
    schema = "public",
    repositorySignature = "com.vn9melody.openerp.plugins.crm.repository.CrmSalesOrderLineRepository",
    fields = {"id", "tenantId", "orderId", "lineNo", "skuId", "skuCode", "description", "uomCode", "qty", "deliveredQty", "closedRemainingQty", "reservedQty", "stockReservationIds", "unitPrice", "discountPct", "discountAmount", "taxRate", "lineSubtotal", "lineTotal", "customFieldsData", "formVersion", "createdBy", "createdAt", "updatedBy", "updatedAt"}
)
public class CrmSalesOrderLine {

    @Id
    @Column(name = "id", nullable = false)
    public UUID id;
    @Column(name = "tenant_id")
    public UUID tenantId;
    @Column(name = "order_id")
    public UUID orderId;
    @Column(name = "line_no")
    public Integer lineNo;
    @Column(name = "sku_id")
    public UUID skuId;
    @Column(name = "sku_code")
    public String skuCode;
    @Column(name = "description")
    public String description;
    @Column(name = "uom_code")
    public String uomCode;
    @Column(name = "qty")
    public BigDecimal qty;
    @Column(name = "delivered_qty")
    public BigDecimal deliveredQty;
    @Column(name = "closed_remaining_qty")
    public BigDecimal closedRemainingQty;
    @Column(name = "reserved_qty")
    public BigDecimal reservedQty;
    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "stock_reservation_ids")
    public JsonNode stockReservationIds;
    @Column(name = "unit_price")
    public BigDecimal unitPrice;
    @Column(name = "discount_pct")
    public BigDecimal discountPct;
    @Column(name = "discount_amount")
    public BigDecimal discountAmount;
    @Column(name = "tax_rate")
    public BigDecimal taxRate;
    @Column(name = "line_subtotal")
    public BigDecimal lineSubtotal;
    @Column(name = "line_total")
    public BigDecimal lineTotal;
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

    public CrmSalesOrderLine() {
    }
}
