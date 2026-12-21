package com.vn9melody.openerp.plugins.inventory.entity;

import com.fasterxml.jackson.databind.JsonNode;
import com.vn9melody.openerp.core.registry.RegisterEntity;
import com.vn9melody.openerp.plugins.inventory.api.InventoryBinMode;
import com.vn9melody.openerp.plugins.inventory.api.InventoryWarehouseType;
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

/** Sprint 13 entity: Warehouse -> warehouses. Registered in Entity Registry. */
@Entity
@Table(name = "warehouses")
@RegisterEntity(
    entityName = "Warehouse",
    moduleKey = "inventory",
    table = "warehouses",
    repositorySignature = "com.vn9melody.openerp.plugins.inventory.repository.WarehouseRepository",
    fields = {"tenantId", "branchId", "code", "name", "nameEn", "warehouseType", "binMode", "isActive", "allowNegativeStock", "requireQc", "inboundPrefix", "outboundPrefix", "transferPrefix", "stocktakePrefix", "customFieldsData", "formVersion", "latitude", "longitude", "address", "createdBy", "createdAt", "updatedBy", "updatedAt"}
)
public class Warehouse {

    @Id
    @Column(name = "id", nullable = false)
    public UUID id;

    @Column(name = "tenant_id")
    public UUID tenantId;

    @Column(name = "branch_id")
    public UUID branchId;

    @Column(name = "code")
    public String code;

    @Column(name = "name")
    public String name;

    @Column(name = "name_en")
    public String nameEn;

    @Enumerated(EnumType.STRING)
        @Column(name = "warehouse_type")
    public InventoryWarehouseType warehouseType;

    @Enumerated(EnumType.STRING)
        @Column(name = "bin_mode")
    public InventoryBinMode binMode;

    @Column(name = "is_active")
    public boolean isActive;

    @Column(name = "allow_negative_stock")
    public boolean allowNegativeStock;

    @Column(name = "require_qc")
    public boolean requireQc;

    @Column(name = "inbound_prefix")
    public String inboundPrefix;

    @Column(name = "outbound_prefix")
    public String outboundPrefix;

    @Column(name = "transfer_prefix")
    public String transferPrefix;

    @Column(name = "stocktake_prefix")
    public String stocktakePrefix;

    @JdbcTypeCode(SqlTypes.JSON)
        @Column(name = "custom_fields_data")
    public JsonNode customFieldsData;

    @Column(name = "form_version")
    public String formVersion;

    /** Rework 5 / DES-DB-S13-004: map location (nullable, paired latitude/longitude). */
    @Column(name = "latitude")
    public BigDecimal latitude;

    @Column(name = "longitude")
    public BigDecimal longitude;

    @Column(name = "address")
    public String address;

    @Column(name = "created_by")
    public UUID createdBy;

    @Column(name = "created_at")
    public Instant createdAt;

    @Column(name = "updated_by")
    public UUID updatedBy;

    @Column(name = "updated_at")
    public Instant updatedAt;

    public Warehouse() {
    }
}
