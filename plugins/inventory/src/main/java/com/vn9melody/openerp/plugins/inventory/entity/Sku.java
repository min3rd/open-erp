package com.vn9melody.openerp.plugins.inventory.entity;

import com.fasterxml.jackson.databind.JsonNode;
import com.vn9melody.openerp.core.registry.RegisterEntity;
import com.vn9melody.openerp.plugins.inventory.api.InventoryTrackingMode;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

/** Sprint 13 entity: Sku -> skus. Registered in Entity Registry. */
@Entity
@Table(name = "skus")
@RegisterEntity(
    entityName = "Sku",
    pluginId = "inventory",
    table = "skus",
    schemaPattern = "^tenant_[0-9a-f]{8}_inventory$",
    repositorySignature = "com.vn9melody.openerp.plugins.inventory.repository.SkuRepository",
    fields = {"tenantId", "skuCode", "barcode", "name", "nameEn", "categoryId", "trackingMode", "baseUomId", "minQty", "maxQty", "safetyStock", "isActive", "customFieldsData", "formVersion", "createdBy", "createdAt", "updatedBy", "updatedAt"}
)
public class Sku {

    @Id
    @Column(name = "id", nullable = false)
    public UUID id;

    @Column(name = "tenant_id")
    public UUID tenantId;

    @Column(name = "sku_code")
    public String skuCode;

    @Column(name = "barcode")
    public String barcode;

    @Column(name = "name")
    public String name;

    @Column(name = "name_en")
    public String nameEn;

    @Column(name = "category_id")
    public UUID categoryId;

    @Enumerated(EnumType.STRING)
        @Column(name = "tracking_mode")
    public InventoryTrackingMode trackingMode;

    @Column(name = "base_uom_id")
    public UUID baseUomId;

    @Column(name = "min_qty")
    public BigDecimal minQty;

    @Column(name = "max_qty")
    public BigDecimal maxQty;

    @Column(name = "safety_stock")
    public BigDecimal safetyStock;

    @Column(name = "is_active")
    public boolean isActive;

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

    public Sku() {
    }
}
