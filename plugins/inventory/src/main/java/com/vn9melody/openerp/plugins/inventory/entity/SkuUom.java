package com.vn9melody.openerp.plugins.inventory.entity;

import com.vn9melody.openerp.core.registry.RegisterEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.util.UUID;

/** Sprint 13 entity: SkuUom -> sku_uoms. Registered in Entity Registry. */
@Entity
@Table(name = "sku_uoms")
@RegisterEntity(
    entityName = "SkuUom",
    pluginId = "inventory",
    table = "sku_uoms",
    schemaPattern = "^tenant_[0-9a-f]{8}_inventory$",
    repositorySignature = "com.vn9melody.openerp.plugins.inventory.repository.SkuUomRepository",
    fields = {"tenantId", "skuId", "uomId", "uomCode", "conversionFactor", "barcode", "isBase"}
)
public class SkuUom {

    @Id
    @Column(name = "id", nullable = false)
    public UUID id;

    @Column(name = "tenant_id")
    public UUID tenantId;

    @Column(name = "sku_id")
    public UUID skuId;

    @Column(name = "uom_id")
    public UUID uomId;

    @Column(name = "uom_code")
    public String uomCode;

    @Column(name = "conversion_factor")
    public BigDecimal conversionFactor;

    @Column(name = "barcode")
    public String barcode;

    @Column(name = "is_base")
    public boolean isBase;

    public SkuUom() {
    }
}
