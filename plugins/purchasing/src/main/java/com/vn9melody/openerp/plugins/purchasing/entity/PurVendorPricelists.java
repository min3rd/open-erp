package com.vn9melody.openerp.plugins.purchasing.entity;

import com.vn9melody.openerp.core.registry.RegisterEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

/** Purchasing entity PurVendorPricelists -> pur_vendor_pricelists. Registered in Entity Registry (moduleKey="purchasing"). */
@Entity
@Table(name = "pur_vendor_pricelists")
@RegisterEntity(
    entityName = "PurVendorPricelists",
    moduleKey = "purchasing",
    table = "pur_vendor_pricelists",
    schema = "public",
    repositorySignature = "com.vn9melody.openerp.plugins.purchasing.repository.PurVendorPricelistsRepository",
    fields = {"id", "tenantId", "avlItemId", "currencyCode", "taxRate", "validFrom", "validTo", "versionNo", "status", "isDemoData", "createdBy", "createdAt", "updatedBy", "updatedAt"}
)
public class PurVendorPricelists {

    @Id
    @Column(name = "id", nullable = false)
    public UUID id;
    @Column(name = "tenant_id")
    public UUID tenantId;
    @Column(name = "avl_item_id")
    public UUID avlItemId;
    @Column(name = "currency_code")
    public String currencyCode;
    @Column(name = "tax_rate")
    public BigDecimal taxRate;
    @Column(name = "valid_from")
    public LocalDate validFrom;
    @Column(name = "valid_to")
    public LocalDate validTo;
    @Column(name = "version_no")
    public Integer versionNo;
    @Column(name = "status")
    public String status;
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

    public PurVendorPricelists() {
    }
}
