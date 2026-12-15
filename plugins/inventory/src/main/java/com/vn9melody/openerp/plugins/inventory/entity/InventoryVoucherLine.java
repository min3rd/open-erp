package com.vn9melody.openerp.plugins.inventory.entity;

import com.fasterxml.jackson.databind.JsonNode;
import com.vn9melody.openerp.core.registry.RegisterEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

/** Sprint 13 entity: InventoryVoucherLine -> inventory_voucher_lines. Registered in Entity Registry. */
@Entity
@Table(name = "inventory_voucher_lines")
@RegisterEntity(
    entityName = "InventoryVoucherLine",
    pluginId = "inventory",
    table = "inventory_voucher_lines",
    schemaPattern = "^tenant_[0-9a-f]{8}_inventory$",
    repositorySignature = "com.vn9melody.openerp.plugins.inventory.repository.InventoryVoucherLineRepository",
    fields = {"tenantId", "voucherId", "lineNo", "skuId", "uomId", "qty", "baseQty", "unitCost", "lotId", "lotNo", "expiryDate", "serialIds", "binId", "toBinId", "expectedQty", "actualQty", "receivedQty", "qcStatus", "costStatus", "backorderVoucherId", "customFieldsData", "note"}
)
public class InventoryVoucherLine {

    @Id
    @Column(name = "id", nullable = false)
    public UUID id;

    @Column(name = "tenant_id")
    public UUID tenantId;

    @Column(name = "voucher_id")
    public UUID voucherId;

    @Column(name = "line_no")
    public int lineNo;

    @Column(name = "sku_id")
    public UUID skuId;

    @Column(name = "uom_id")
    public UUID uomId;

    @Column(name = "qty")
    public BigDecimal qty;

    @Column(name = "base_qty")
    public BigDecimal baseQty;

    @Column(name = "unit_cost")
    public BigDecimal unitCost;

    @Column(name = "lot_id")
    public UUID lotId;

    @Column(name = "lot_no")
    public String lotNo;

    @Column(name = "expiry_date")
    public LocalDate expiryDate;

    @JdbcTypeCode(SqlTypes.JSON)
        @Column(name = "serial_ids")
    public JsonNode serialIds;

    @Column(name = "bin_id")
    public UUID binId;

    @Column(name = "to_bin_id")
    public UUID toBinId;

    @Column(name = "expected_qty")
    public BigDecimal expectedQty;

    @Column(name = "actual_qty")
    public BigDecimal actualQty;

    @Column(name = "received_qty")
    public BigDecimal receivedQty;

    @Column(name = "qc_status")
    public String qcStatus;

    @Column(name = "cost_status")
    public String costStatus;

    @Column(name = "backorder_voucher_id")
    public UUID backorderVoucherId;

    @JdbcTypeCode(SqlTypes.JSON)
        @Column(name = "custom_fields_data")
    public JsonNode customFieldsData;

    @Column(name = "note")
    public String note;

    public InventoryVoucherLine() {
    }
}
