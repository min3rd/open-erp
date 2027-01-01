package com.vn9melody.openerp.plugins.purchasing.entity;

import com.vn9melody.openerp.core.registry.RegisterEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

/** Purchasing entity PurAvlItems -> pur_avl_items. Registered in Entity Registry (moduleKey="purchasing"). */
@Entity
@Table(name = "pur_avl_items")
@RegisterEntity(
    entityName = "PurAvlItems",
    moduleKey = "purchasing",
    table = "pur_avl_items",
    schema = "public",
    repositorySignature = "com.vn9melody.openerp.plugins.purchasing.repository.PurAvlItemsRepository",
    fields = {"id", "tenantId", "supplierId", "skuId", "skuCode", "skuNameSnapshot", "vendorSkuCode", "purchaseUomCode", "uomFactor", "moq", "leadTimeDays", "isPreferred", "approvalStatus", "approvedBy", "isDemoData", "createdBy", "createdAt", "updatedBy", "updatedAt"}
)
public class PurAvlItems {

    @Id
    @Column(name = "id", nullable = false)
    public UUID id;
    @Column(name = "tenant_id")
    public UUID tenantId;
    @Column(name = "supplier_id")
    public UUID supplierId;
    @Column(name = "sku_id")
    public UUID skuId;
    @Column(name = "sku_code")
    public String skuCode;
    @Column(name = "sku_name_snapshot")
    public String skuNameSnapshot;
    @Column(name = "vendor_sku_code")
    public String vendorSkuCode;
    @Column(name = "purchase_uom_code")
    public String purchaseUomCode;
    @Column(name = "uom_factor")
    public BigDecimal uomFactor;
    @Column(name = "moq")
    public BigDecimal moq;
    @Column(name = "lead_time_days")
    public Integer leadTimeDays;
    @Column(name = "is_preferred")
    public Boolean isPreferred;
    @Column(name = "approval_status")
    public String approvalStatus;
    @Column(name = "approved_by")
    public UUID approvedBy;
    @Column(name = "is_demo_data")
    public Boolean isDemoData;
    @Column(name = "created_by")
    public UUID createdBy;
    @Column(name = "created_at")
    public Instant createdAt;
    @Column(name = "updated_by")
    public UUID updatedBy;
    @Column(name = "updated_at")
    public Instant updatedAt;

    public PurAvlItems() {
    }
}
