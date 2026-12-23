package com.vn9melody.openerp.plugins.crm.entity;

import com.vn9melody.openerp.core.registry.RegisterEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.lang.String;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

/** CRM entity CrmPriceListItem -> crm_price_list_items. Registered in Entity Registry (moduleKey="crm"). */
@Entity
@Table(name = "crm_price_list_items")
@RegisterEntity(
    entityName = "CrmPriceListItem",
    moduleKey = "crm",
    table = "crm_price_list_items",
    schema = "public",
    repositorySignature = "com.vn9melody.openerp.plugins.crm.repository.CrmPriceListItemRepository",
    fields = {"id", "tenantId", "priceListId", "skuId", "uomCode", "unitPrice", "minQty", "discountPct", "createdBy", "createdAt", "updatedBy", "updatedAt"}
)
public class CrmPriceListItem {

    @Id
    @Column(name = "id", nullable = false)
    public UUID id;
    @Column(name = "tenant_id")
    public UUID tenantId;
    @Column(name = "price_list_id")
    public UUID priceListId;
    @Column(name = "sku_id")
    public UUID skuId;
    @Column(name = "uom_code")
    public String uomCode;
    @Column(name = "unit_price")
    public BigDecimal unitPrice;
    @Column(name = "min_qty")
    public BigDecimal minQty;
    @Column(name = "discount_pct")
    public BigDecimal discountPct;
    @Column(name = "created_by")
    public UUID createdBy;
    @Column(name = "created_at")
    public Instant createdAt;
    @Column(name = "updated_by")
    public UUID updatedBy;
    @Column(name = "updated_at")
    public Instant updatedAt;

    public CrmPriceListItem() {
    }
}
